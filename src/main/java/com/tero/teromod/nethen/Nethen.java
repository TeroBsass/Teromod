package com.tero.teromod.nethen;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Nethen extends Monster implements GeoEntity {
    public enum BossState { SITTING, TRANSITION, FIGHTING }

    private static final double MAX_HEALTH = 400.0;
    private static final float PARRY_CHANCE = 0.25F;
    private static final float PARRY_DAMAGE_LEFT = 0.4F; // при блоке проходит 40% урона
    private static final int TRANSITION_TICKS = 147;     // standup + unwrapped + stace_center
    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(Nethen.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CLOTH_GONE =
            SynchedEntityData.defineId(Nethen.class, EntityDataSerializers.BOOLEAN);

    private static final String[] ONE_SHOT = {
            "slash", "slash_back", "overhead_cut", "rising_cut", "spin_slash",
            "punch_jab_l", "punch_hook_l", "kick_front", "kick_spin_hook", "pair"
    };

    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");
    private static final RawAnimation STAND_SEQUENCE = RawAnimation.begin().thenPlay("standup")
            .thenPlay("unwrapped").thenPlay("stace_center").thenLoop("combat_idle");
    private static final RawAnimation STANCE = RawAnimation.begin().thenLoop("combat_idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar;
    private int transitionTick;
    private int blockTicks; // сколько ещё длится блок
    private Vec3 home;      // место, где босс сидит в первой фазе

    public Nethen(EntityType<? extends Nethen> type, Level level) {
        super(type, level);
        this.bossBar = new ServerBossEvent(Mth.createInsecureUUID(this.random), getDisplayName(),
                BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
        this.xpReward = 100;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.22) // ноги скользят: меняйте это
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new NethenGoals.Sitting(this));
        goalSelector.addGoal(2, new NethenGoals.Fighting(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ---------- состояние ----------
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, 0);
        builder.define(DATA_CLOTH_GONE, false);
    }

    public BossState getBossState() {
        return BossState.values()[entityData.get(DATA_STATE)];
    }

    private void setBossState(BossState state) {
        entityData.set(DATA_STATE, state.ordinal());
        refreshDimensions();
    }

    public boolean isClothGone() {
        return entityData.get(DATA_CLOTH_GONE);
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
        if (getBossState() == BossState.SITTING) {
            return EntityDimensions.scalable(1.4F, 2.0F).withEyeHeight(1.6F);
        }
        return super.getDefaultDimensions(pose);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("BossState", getBossState().ordinal());
        if (home != null) {
            output.putBoolean("HasHome", true);
            output.putDouble("HomeX", home.x);
            output.putDouble("HomeY", home.y);
            output.putDouble("HomeZ", home.z);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (input.getBooleanOr("HasHome", false)) {
            home = new Vec3(input.getDoubleOr("HomeX", 0), input.getDoubleOr("HomeY", 0),
                    input.getDoubleOr("HomeZ", 0));
        }
        if (input.getIntOr("BossState", 0) != 0) { // переход после перезахода пропускается
            setBossState(BossState.FIGHTING);
            entityData.set(DATA_CLOTH_GONE, true);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ---------- каждый тик на сервере ----------
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (home == null && onGround()) {
            home = position();
        }
        if (blockTicks > 0 && --blockTicks == 0) {
            stopTriggeredAnim("action", null);
        }
        if (getBossState() == BossState.TRANSITION) {
            transitionTick++;
            if (transitionTick == 94) { // бросок ткани
                level.sendParticles(ParticleTypes.POOF, getX(), getY() + 2.5, getZ(),
                        30, 0.6, 0.6, 0.6, 0.05);
                playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.6F);
            }
            if (transitionTick == 120) {
                entityData.set(DATA_CLOTH_GONE, true);
            }
            if (transitionTick >= TRANSITION_TICKS) {
                setBossState(BossState.FIGHTING);
            }
        }
    }

    private void startTransition() {
        transitionTick = 0;
        stopTriggeredAnim("action", null);
        getNavigation().stop();
        setBossState(BossState.TRANSITION);
        bossBar.setColor(BossEvent.BossBarColor.PURPLE);
        playSound(SoundEvents.WITHER_SPAWN, 1.0F, 1.4F);
    }

    // ---------- получение урона ----------
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { // /kill и пустота
            return super.hurtServer(level, source, damage);
        }
        BossState state = getBossState();
        if (state == BossState.TRANSITION) {
            return false;
        }
        if (state == BossState.SITTING) {
            float half = getMaxHealth() / 2.0F;
            boolean hurt = super.hurtServer(level, source, Math.min(damage, getHealth() - half));
            if (getHealth() <= half + 0.01F) {
                startTransition();
            }
            return hurt;
        }
        Entity attacker = source.getEntity();
        if (attacker != null && blockTicks == 0 && isInArc(attacker, 120)
                && random.nextFloat() < PARRY_CHANCE) {
            parry();
            damage *= PARRY_DAMAGE_LEFT;
        }
        return super.hurtServer(level, source, damage);
    }

    private void parry() {
        int pick = random.nextInt(3);
        String anim = pick == 0 ? "pair" : pick == 1 ? "block_1h" : "block_2h";
        blockTicks = pick == 0 ? 13 : 30;
        triggerAnim("action", anim);
        playSound(SoundEvents.ANVIL_LAND, 0.4F, 1.8F);
    }

    public boolean isParrying() {
        return blockTicks > 0;
    }

    // ---------- помощники для ударов ----------
    /** Находится ли цель в секторе перед боссом. arc = 360 значит со всех сторон. */
    private boolean isInArc(Entity target, double arc) {
        if (arc >= 360) {
            return true;
        }
        Vec3 look = Vec3.directionFromRotation(0, yBodyRot);
        Vec3 to = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
        return look.dot(to) >= Math.cos(Math.toRadians(arc / 2));
    }

    public void hitArea(ServerLevel level, double range, double arc, float damage) {
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(range),
                e -> e != this && e.isAlive() && (e instanceof Player || e == getTarget()))) {
            if (distanceTo(victim) <= range && isInArc(victim, arc)) {
                DamageSource source = damageSources().mobAttack(this);
                if (victim.hurtServer(level, source, damage)) {
                    victim.knockback(0.6, getX() - victim.getX(), getZ() - victim.getZ(),
                            source, damage, false);
                }
            }
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
    }

    /** Урон по кругу вокруг точки (облако разрезов). */
    public void hitCircle(ServerLevel level, Vec3 center, double radius, float damage) {
        for (Player victim : level.getEntitiesOfClass(Player.class,
                getDimensions(getPose()).makeBoundingBox(center.x, center.y, center.z).inflate(radius),
                e -> e.isAlive() && e.position().distanceTo(center) <= radius)) {
            victim.hurtServer(level, damageSources().mobAttack(this), damage);
        }
    }

    public void faceTarget(Entity target) {
        float yaw = (float) Math.toDegrees(Math.atan2(
                target.getZ() - getZ(), target.getX() - getX())) - 90.0F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    // ---------- телепорты ----------
    private void teleportWithEffect(ServerLevel level, double x, double y, double z) {
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 20, 0.5, 0.8, 0.5, 0.02);
        teleportTo(x, y, z);
        playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
    }

    /** Телепорт на min..max блоков от точки в свободное место с опорой под ногами. */
    public boolean teleportAround(ServerLevel level, Vec3 center, double min, double max) {
        for (int i = 0; i < 16; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = min + random.nextDouble() * (max - min);
            double x = center.x + Math.cos(angle) * dist;
            double y = center.y;
            double z = center.z + Math.sin(angle) * dist;
            boolean free = level.noCollision(this, getDimensions(getPose()).makeBoundingBox(x, y, z));
            boolean ground = !level.getBlockState(BlockPos.containing(x, y - 0.5, z)).isAir();
            if (free && ground) {
                teleportWithEffect(level, x, y, z);
                return true;
            }
        }
        return false;
    }

    public void blinkAroundHome(ServerLevel level) {
        teleportAround(level, home != null ? home : position(), 4, 7);
    }

    public void returnHome(ServerLevel level) {
        if (home != null) {
            teleportWithEffect(level, home.x, home.y, home.z);
        }
    }

    // ---------- смерть ----------
    @Override
    public void die(DamageSource source) {
        stopTriggeredAnim("action", null);
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= 60 && !level().isClientSide() && !isRemoved()) { // 3 с
            level().broadcastEntityEvent(this, (byte) 60);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    // ---------- полоска босса ----------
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
            return switch (boss.getBossState()) {
                case SITTING -> test.setAndContinue(SIT);
                case TRANSITION -> test.setAndContinue(STAND_SEQUENCE);
                case FIGHTING -> test.setAndContinue(test.isMoving() ? WALK : STANCE);
            };
        }));
        // Разовые действия. Добавлен вторым, поэтому перекрывает move.
        AnimationController<Nethen> action =
                new AnimationController<Nethen>("action", 3, test -> PlayState.STOP);
        for (String name : ONE_SHOT) {
            action.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        }
        action.triggerableAnim("block_1h", RawAnimation.begin().thenPlayAndHold("block_1h"));
        action.triggerableAnim("block_2h", RawAnimation.begin().thenPlayAndHold("block_2h"));
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
