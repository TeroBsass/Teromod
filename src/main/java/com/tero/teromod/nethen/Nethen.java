package com.tero.teromod.nethen;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import com.tero.teromod.ModPayloads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class Nethen extends Monster implements GeoEntity {
    private static final float PARRY_CHANCE = 0.25F;
    private static final float PARRY_DAMAGE_LEFT = 0.4F;
    private static final double JOIN_RANGE = 16;
    private static final float LATE_HEALTH = 0.3F; // опоздавший даёт 30% от обычной прибавки
    private static final float LATE_FOCUS = 0.65F; // так часто бьёт опоздавших
    // standup 48 + unwrapped 72 + blaze_show 65 + stace_center 27
    private static final int STAND_TICKS = 211;
    private static final int BLIND_HIDE = 60;
    private static final int BLIND_END = 63; // glass_tale_off длится 3,1 с
    private static final int PARRY_REST = 30; // после блока бьётся без защиты

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(Nethen.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CLOTH_GONE =
            SynchedEntityData.defineId(Nethen.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BLINDFOLD_GONE =
            SynchedEntityData.defineId(Nethen.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_SHOW =
            SynchedEntityData.defineId(Nethen.class, EntityDataSerializers.STRING);

    private static final RawAnimation SIT = RawAnimation.begin().thenLoop(BossAnimations.SIT);
    private static final RawAnimation STAND_SEQUENCE = RawAnimation.begin()
            .thenPlay(BossAnimations.STAND_UP).thenPlay(BossAnimations.UNWRAP)
            .thenPlay(BossAnimations.BLAZE_SHOW)
            .thenPlay(BossAnimations.STANCE_ENTER).thenLoop(BossAnimations.COMBAT_IDLE);
    private static final RawAnimation STANCE = RawAnimation.begin().thenLoop(BossAnimations.COMBAT_IDLE);
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop(BossAnimations.WALK);
    private static final RawAnimation FURY_STANCE =
            RawAnimation.begin().thenLoop(BossAnimations.FURY_STANCE);
    private static final RawAnimation FURY_RUN = RawAnimation.begin().thenLoop(BossAnimations.FURY_RUN);
    private static final RawAnimation BLINDFOLD =
            RawAnimation.begin().thenPlayAndHold(BossAnimations.BLINDFOLD_OFF);
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(BossAnimations.DEATH);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar;
    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> official = new HashSet<>(); // были рядом в начале боя
    private boolean storyTold;
    private final Phase1Attacks phase1 = new Phase1Attacks(this);
    private final Phase2Attacks phase2 = new Phase2Attacks(this);
    private final Phase3Attacks phase3 = new Phase3Attacks(this);
    private final BossDialogue dialogue = new BossDialogue(this);
    private final Dome dome = new Dome(this);

    private float phaseHealth;
    private float phaseMaxHealth;
    private int stateTicks;
    private int emptyTicks;
    private int blockTicks;
    private int parryRest;
    private Vec3 home;
    private boolean natural;

    public Nethen(EntityType<? extends Nethen> type, Level level) {
        super(type, level);
        this.bossBar = new ServerBossEvent(Mth.createInsecureUUID(this.random),
                getDisplayName(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
        this.bossBar.setVisible(false);
        this.xpReward = 100;
    }

    public static AttributeSupplier.Builder createAttributes() {
        // Настоящее здоровье фаз считает BossScaling, это число роли не играет
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.25);
    }

    // ---------- состояние ----------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, 0);
        builder.define(DATA_CLOTH_GONE, false);
        builder.define(DATA_BLINDFOLD_GONE, false);
        builder.define(DATA_SHOW, "");
    }

    public BossState getState() {
        return BossState.values()[entityData.get(DATA_STATE)];
    }

    public boolean isClothGone() { return entityData.get(DATA_CLOTH_GONE); }

    public boolean isBlindfoldGone() { return entityData.get(DATA_BLINDFOLD_GONE); }

    private void setState(BossState state) {
        stateTicks = 0;
        entityData.set(DATA_STATE, state.ordinal());
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STATE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        if (getState().sitting()) {
            return EntityDimensions.scalable(1.4F, 2.0F).withEyeHeight(1.6F);
        }
        return super.getDefaultDimensions(pose);
    }

    @Override
    public boolean isPushable() {
        return !getState().sitting();
    }

    /** Начать боевую фазу: новый запас здоровья и новая полоска. */
    private void startPhase(ServerLevel level, BossState state) {
        setState(state);
        phaseMaxHealth = healthFor(level, state.phaseIndex());
        phaseHealth = phaseMaxHealth;
        bossBar.setName(Component.translatable(
                "bar.nethen.phase" + (state.phaseIndex() + 1)));
        bossBar.setColor(switch (state.phaseIndex()) {
            case 0 -> BossEvent.BossBarColor.WHITE;
            case 1 -> BossEvent.BossBarColor.PURPLE;
            default -> BossEvent.BossBarColor.RED;
        });
        bossBar.setProgress(1.0F);
        bossBar.setVisible(true);
    }

    // ---------- участники боя ----------

    public List<ServerPlayer> nearbyPlayers(ServerLevel level, double range) {
        return level.players().stream()
                .filter(p -> p.isAlive() && !p.isSpectator() && distanceTo(p) <= range)
                .toList();
    }

    private List<ServerPlayer> fighters(ServerLevel level) {
        return level.players().stream()
                .filter(p -> participants.contains(p.getUUID()) && !p.isSpectator()
                        && (!dome.active() || dome.isMember(p))) // в куполе только впущенные
                .toList();
    }

    private List<ServerPlayer> officials(ServerLevel level) {
        return fighters(level).stream().filter(p -> official.contains(p.getUUID())).toList();
    }

    /** Здоровье фазы: свои считаются полностью, опоздавшие только немного. */
    private float healthFor(ServerLevel level, int phase) {
        float all = BossScaling.phaseHealth(fighters(level), phase);
        List<ServerPlayer> own = officials(level);
        if (own.isEmpty()) return all;
        float base = BossScaling.phaseHealth(own, phase);
        return base + Math.max(0, all - base) * LATE_HEALTH;
    }

    /** Ближайший участник, которого можно атаковать (не творческий). */
    Player nearestTarget(ServerLevel level, double range) {
        // опоздавшие по очереди: два отрезка из трёх по 3 с
        List<ServerPlayer> late = fighters(level).stream()
                .filter(p -> !official.contains(p.getUUID()) && p.isAlive() && !p.isCreative()
                        && distanceTo(p) <= range)
                .toList();
        int turn = tickCount / 60;
        if (!late.isEmpty() && turn % 3 != 0) return late.get(turn % late.size());
        Player best = null;
        for (ServerPlayer p : fighters(level)) {
            if (p.isAlive() && !p.isCreative() && distanceTo(p) <= range
                    && (best == null || distanceTo(p) < distanceTo(best))) {
                best = p;
            }
        }
        return best;
    }

    public boolean speaksPlural(ServerLevel level) {
        return (getState() != BossState.IDLE && participants.size() >= 2)
                || nearbyPlayers(level, JOIN_RANGE).size() >= 2;
    }

    /** Новые игроки увеличивают здоровье, доля на полоске сохраняется. */
    private void join(ServerLevel level, List<ServerPlayer> players) {
        if (dome.active()) return;
        boolean added = false;
        for (ServerPlayer p : players) {
            added |= participants.add(p.getUUID());
        }
        if (added && getState() != BossState.IDLE && phaseMaxHealth > 0) {
            float ratio = phaseHealth / phaseMaxHealth;
            phaseMaxHealth = healthFor(level, getState().phaseIndex());
            phaseHealth = ratio * phaseMaxHealth;
        }
    }

    // ---------- меню и начало боя ----------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (getState() != BossState.IDLE || hand != InteractionHand.MAIN_HAND || BossStory.busy(this)) {
            return super.mobInteract(player, hand);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, new ModPayloads.OpenMenu(getId()));
        }
        return InteractionResult.SUCCESS;
    }

    /** 0 - поговорить, 1 - атаковать. */
    public void menuChoice(ServerPlayer player, int choice) {
        if (getState() != BossState.IDLE || distanceTo(player) > 8 || BossStory.busy(this)) {
            return;
        }
        if (choice == 0) {
            talk((ServerLevel) level(), player);
        } else if (choice == 1) {
            provoke((ServerLevel) level(), player);
        }
    }

    private void talk(ServerLevel level, ServerPlayer player) {
        if (storyTold) { // ролик показывается один раз
            player.sendOverlayMessage(Component.translatable("menu.nethen.told"));
            return;
        }
        faceTarget(player);
        dialogue.clear();
        BossStory.start(level, this, nearbyPlayers(level, JOIN_RANGE));
    }

    private void provoke(ServerLevel level, Player attacker) {
        participants.clear();
        participants.add(attacker.getUUID());
        join(level, nearbyPlayers(level, JOIN_RANGE));
        startFight(level);
        dialogue.say(level, BossLine.PROVOKED, 0);
        triggerAnim("action", BossAnimations.PROVOKED);
    }

    /** Бой после ролика: свои - это зрители, где бы они сейчас ни были. */
    void storyFight(ServerLevel level, List<ServerPlayer> viewers) {
        storyTold = true;
        participants.clear();
        for (ServerPlayer p : viewers) participants.add(p.getUUID());
        startFight(level);
    }

    private void startFight(ServerLevel level) {
        official.clear();
        official.addAll(participants);
        emptyTicks = 0;
        startPhase(level, BossState.PHASE1);
        phase1.clear();
        dialogue.clear();
        playSound(SoundEvents.WITHER_SPAWN, 0.6F, 1.6F);
    }

    private void resetFight() {
        dome.clear();
        participants.clear();
        official.clear();
        phase1.clear();
        phase2.clear();
        phase3.clear();
        blockTicks = 0;
        parryRest = 0;
        dialogue.clear();
        stopTriggeredAnim("action", null);
        getNavigation().stop();
        entityData.set(DATA_CLOTH_GONE, false);
        entityData.set(DATA_BLINDFOLD_GONE, false);
        setState(BossState.IDLE);
        bossBar.setVisible(false);
        if (home != null) {
            teleportTo(home.x, home.y, home.z);
        }
    }

    // ---------- каждый тик на сервере ----------

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (home == null) {
            home = position();
        }
        if (!getShow().isEmpty()) return;
        dialogue.tick(level);
        if (parryRest > 0) parryRest--;
        if (blockTicks > 0 && --blockTicks == 0) {
            parryRest = PARRY_REST;
            stopTriggeredAnim("action", null);
        }

        BossState state = getState();
        if (state == BossState.IDLE) {
            if (tickCount % 20 == 0) {
                greet(level);
            }
            return;
        }
        if (dome.active() && !dome.tick(level)) {
            resetFight();
            return;
        }

        if (tickCount % 20 == 0) {
            join(level, nearbyPlayers(level, JOIN_RANGE));
            boolean anyone = fighters(level).stream().anyMatch(p -> p.isAlive() && distanceTo(p) <= 48);
            emptyTicks = anyone ? 0 : emptyTicks + 20;
            if (emptyTicks >= 600) { // 30 с никого нет - садится обратно
                resetFight();
                return;
            }
        }

        stateTicks++;
        switch (state) {
            case PHASE1 -> phase1.tick(level);
            case TO_PHASE2 -> {
                if (stateTicks == 94) {
                    level.sendParticles(ParticleTypes.POOF, getX(), getY() + 2.5, getZ(),
                            30, 0.6, 0.6, 0.6, 0.05);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.6F);
                }
                if (stateTicks == 120) entityData.set(DATA_CLOTH_GONE, true);
                if (stateTicks >= STAND_TICKS) startPhase(level, BossState.PHASE2);
            }
            case PHASE2 -> phase2.tick(level);
            case TO_PHASE3 -> {
                if (stateTicks == BLIND_HIDE) entityData.set(DATA_BLINDFOLD_GONE, true);
                if (stateTicks >= BLIND_END) startPhase(level, BossState.PHASE3);
            }
            case PHASE3 -> phase3.tick(level);
            default -> { }
        }
        if (!getState().changing()) {
            bossBar.setProgress(Mth.clamp(phaseHealth / phaseMaxHealth, 0.0F, 1.0F));
        }
    }

    private void greet(ServerLevel level) {
        boolean newcomer = false;
        for (ServerPlayer p : nearbyPlayers(level, 8)) {
            if (participants.add(p.getUUID())) { // здоровается с каждым один раз
                newcomer = true;
                p.sendOverlayMessage(Component.translatable("menu.nethen.hint"));
            }
        }
        if (newcomer) {
            dialogue.say(level, BossLine.GREETING, 0);
        }
    }

    // ---------- получение урона ----------

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { // /kill и пустота
            return super.hurtServer(level, source, damage);
        }
        if (!getShow().isEmpty() || BossStory.busy(this)) return false;
        if (!(source.getEntity() instanceof Player attacker)) {
            return false; // лавой и ловушками его не убить
        }
        if (dome.active() && !dome.isMember(attacker)) return false;
        BossState state = getState();
        if (state == BossState.IDLE) { // ударили без разговора
            provoke(level, attacker);
            phase1.onHit();
            return false;
        }
        if (state.changing()) {
            return false;
        }
        if (attacker instanceof ServerPlayer serverPlayer) {
            join(level, List.of(serverPlayer));
        }
        boolean third = state == BossState.PHASE3;
        if ((state == BossState.PHASE2 || third) && blockTicks == 0
                && parryRest == 0 && isInArc(attacker, third ? 360 : 120)
                && random.nextFloat() < (third ? 0.65F: PARRY_CHANCE)) {
            if (third) {
                furyBlock(attacker);
                repel(source, attacker, damage);
            } else {
                parry();
            }
            damage *= PARRY_DAMAGE_LEFT;
        }

        damageCooldownTime = 0; // чтобы удары нескольких игроков не гасили друг друга
        if (state == BossState.PHASE3 && damage >= phaseHealth) {
            bossBar.setProgress(0);
            return super.hurtServer(level, source, 1_000_000F); // смерть
        }
        if (!super.hurtServer(level, source, 0.01F)) { // только вспышка и звук
            return false;
        }
        setHealth(getMaxHealth());
        phaseHealth -= damage;
        if (state == BossState.PHASE1) {
            phase1.onHit();
        }
        if (phaseHealth <= 0) {
            bossBar.setProgress(0);
            if (state == BossState.PHASE1) beginStandUp(level);
            else if (state == BossState.PHASE2) beginBlindfold(level);
        }
        return true;
    }

    private void beginStandUp(ServerLevel level) {
        phase1.clear();
        stopTriggeredAnim("action", null);
        if (home != null) teleportTo(home.x, home.y, home.z);
        setState(BossState.TO_PHASE2);
        dialogue.say(level, BossLine.PHASE2, 0);
    }

    private void beginBlindfold(ServerLevel level) {
        if (home != null) jumpTo(level, home); // в центр купола
        List<ServerPlayer> own = officials(level); // опоздавших купол выталкивает
        dome.start(level, home(), own.isEmpty() ? fighters(level) : own);
        phase3.clear();
        phase2.clear();
        blockTicks = 0;
        stopTriggeredAnim("action", null);
        getNavigation().stop();
        setState(BossState.TO_PHASE3);
        dialogue.say(level, BossLine.PHASE3, 0);
    }

    private void parry() {
        int pick = random.nextInt(3);
        String anim = pick == 0 ? BossAnimations.PARRY
                : pick == 1 ? BossAnimations.BLOCK_1H : BossAnimations.BLOCK_2H;
        blockTicks = pick == 0 ? 8 : 30;
        triggerAnim("action", anim);
        playSound(SoundEvents.ANVIL_LAND, 0.4F, 1.8F);
    }

    /** III фаза: спереди обычный блок, сзади мечом за спиной. */
    private void furyBlock(Entity attacker) {
        boolean front = isInArc(attacker, 180);
        if (front) faceTarget(attacker);
        blockTicks = 12;
        triggerAnim("action", front ? BossAnimations.FURY_BLOCK : BossAnimations.FURY_BACK_BLOCK);
        playSound(SoundEvents.ANVIL_LAND, 0.4F, 1.8F);
    }

    boolean isParrying() { return blockTicks > 0; }

    // ---------- помощники для ударов ----------

    boolean isInArc(Entity target, double arc) {
        if (arc >= 360) return true;
        Vec3 look = Vec3.directionFromRotation(0, yBodyRot);
        Vec3 to = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
        return look.dot(to) >= Math.cos(Math.toRadians(arc / 2));
    }

    /** Удар по игроку: fraction - доля его максимального здоровья. */
    boolean strike(ServerLevel level, Player victim, float fraction) {
        DamageSource source = damageSources().mobAttack(this);
        float damage = BossScaling.rawDamage(victim, fraction);
        if (victim.hurtServer(level, source, damage)) {
            victim.knockback(0.5, getX() - victim.getX(), getZ() - victim.getZ(),
                    source, damage, false);
            return true;
        }
        return false;
    }

    void faceTarget(Entity target) {
        float yaw = (float) Math.toDegrees(Math.atan2(
                target.getZ() - getZ(), target.getX() - getX())) - 90.0F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void faceNearest(ServerLevel level) {
        List<ServerPlayer> near = nearbyPlayers(level, JOIN_RANGE);
        if (!near.isEmpty()) faceTarget(near.get(0));
    }

    /** Телепорт в свободное место на расстоянии min-max от точки. */
    boolean teleportAround(ServerLevel level, Vec3 center, double min, double max) {
        for (int i = 0; i < 24; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = min + random.nextDouble() * (max - min);
            double x = center.x + Math.cos(angle) * dist;
            double y = center.y;
            double z = center.z + Math.sin(angle) * dist;
            boolean free = level.noCollision(this, getDimensions(getPose()).makeBoundingBox(x, y, z));
            boolean ground = !level.getBlockState(BlockPos.containing(x, y - 0.5, z)).isAir();
            if (free && ground) {
                jumpTo(level, new Vec3(x, y, z));
                return true;
            }
        }
        return false;
    }

    void jumpTo(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 20, 0.5, 0.8, 0.5, 0.02);
        teleportTo(pos.x, pos.y, pos.z);
        playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
    }

    Vec3 home() { return home == null ? position() : home; }

    // ---------- сохранение, смерть, полоска ----------

    public void markNatural() { this.natural = true; }

    // Бой не сохраняется: после перезахода босс снова сидит на своём месте
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Natural", natural);
        output.putBoolean("StoryTold", storyTold);
        Vec3 pos = home();
        output.putDouble("HomeX", pos.x);
        output.putDouble("HomeY", pos.y);
        output.putDouble("HomeZ", pos.z);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        natural = input.getBooleanOr("Natural", false);
        storyTold = input.getBooleanOr("StoryTold", false);
        home = new Vec3(input.getDoubleOr("HomeX", getX()),
                input.getDoubleOr("HomeY", getY()), input.getDoubleOr("HomeZ", getZ()));
        setPos(home.x, home.y, home.z);
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void die(DamageSource source) {
        dome.clear();
        stopTriggeredAnim("action", null);
        if (level() instanceof ServerLevel level) {
            dialogue.clear();
            dialogue.say(level, BossLine.DEATH, 0);
        }
        super.die(source);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (natural && reason.shouldDestroy() && level() instanceof ServerLevel level) {
            NethenNaturalSpawn.onBossGone(level);
        }
        super.remove(reason);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= 60 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    // ---------- GeckoLib ----------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Nethen>("move", 4, test -> {
            Nethen boss = test.animatable();
            if (boss.isDeadOrDying()) {
                return test.setAndContinue(DEATH);
            }
            String show = boss.getShow();
            if (!show.isEmpty()) {
                return test.setAndContinue(RawAnimation.begin().thenPlay(show));
            }
            return switch (boss.getState()) {
                case IDLE, PHASE1 -> test.setAndContinue(SIT);
                case TO_PHASE2 -> test.setAndContinue(STAND_SEQUENCE);
                case PHASE2 -> test.setAndContinue(test.isMoving() ? WALK : STANCE);
                case TO_PHASE3 -> test.setAndContinue(BLINDFOLD);
                case PHASE3 -> test.setAndContinue(test.isMoving() ? FURY_RUN : FURY_STANCE);
            };
        }));

        // Разовые действия. Добавлен вторым, поэтому перекрывает move.
        AnimationController<Nethen> action =
                new AnimationController<Nethen>("action", 3, test -> PlayState.STOP);
        for (String name : Phase2Attacks.animationNames()) {
            action.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        }
        for (String name : Phase3Attacks.animationNames()) {
            action.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        }
        for (String name : new String[]{BossAnimations.PARRY, BossAnimations.PROVOKED,
                BossAnimations.TALK}) {
            action.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        }
        for (String name : new String[]{BossAnimations.BLOCK_1H, BossAnimations.BLOCK_2H,
                BossAnimations.FURY_BLOCK, BossAnimations.FURY_BACK_BLOCK}) {
            action.triggerableAnim(name, RawAnimation.begin().thenPlayAndHold(name));
        }
        controllers.add(action);
    }

    public String getShow() { return entityData.get(DATA_SHOW); }

    public void show(String name) {
        stopTriggeredAnim("action", null);
        entityData.set(DATA_SHOW, name);
    }

    public void walkTo(Vec3 to) {
        show(BossAnimations.WALK);
        getNavigation().moveTo(to.x, to.y, to.z, 1.0);
    }

    public void look(boolean clothOff, boolean blindfoldOff) {
        entityData.set(DATA_CLOTH_GONE, clothOff);
        entityData.set(DATA_BLINDFOLD_GONE, blindfoldOff);
    }

    public void stopShow() {
        getNavigation().stop();
        home = position();
        entityData.set(DATA_SHOW, "");
    }

    public void turn(float angle) {
        setYRot(angle);
        setYBodyRot(angle);
        setYHeadRot(angle);
    }

    void forget(UUID id) { participants.remove(id); }

    Player randomTarget(ServerLevel level, double range) {
        List<ServerPlayer> list = fighters(level).stream()
                .filter(p -> p.isAlive() && !p.isCreative() && distanceTo(p) <= range)
                .toList();
        if (list.isEmpty()) return null;
        List<ServerPlayer> late = list.stream().filter(p -> !official.contains(p.getUUID())).toList();
        List<ServerPlayer> own = list.stream().filter(p -> official.contains(p.getUUID())).toList();
        if (!late.isEmpty() && !own.isEmpty()) {
            list = random.nextFloat() < LATE_FOCUS ? late : own;
        }
        return list.get(random.nextInt(list.size()));
    }

    /** Bigger num - shorter pauses **/
    float tempo() {
        float t = 1 + 0.15F * Math.max(0, Math.min(participants.size() - 1, 4));
        return getState() == BossState.PHASE3 ? t * 1.6F : t;
    }

    private void  repel(DamageSource source, Player p, float damage) {
        p.knockback(1.4, getX() - p.getX(), getZ() - p.getZ(), source, damage, false);
        if (p instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        }
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
        p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 40, 0));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
