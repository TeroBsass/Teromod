package com.tero.teromod.boss;

import java.util.ArrayList;
import java.util.List;

import com.tero.teromod.Config;
import com.tero.teromod.ModEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Abyssal Sovereign: three-phase boss summoned at the dragon altar.
 * <ul>
 *   <li>Phase 1: katana duelist on the ground. Heavy armor (damage reduction) that enchanted weapons pierce, parries, blinks.</li>
 *   <li>Phase 2: breaks the temple roof, takes to the air, dives, sky lasers, kneels to heal behind a shield.</li>
 *   <li>Phase 3: grows into a half-dragon: flame breath, violet fireballs, stomps, everything faster.</li>
 * </ul>
 * Health: vanilla caps max health at 1024, so each phase is its own health bar of up to 1024 HP.
 * All the numbers live in {@link Config} (teromod-common.toml).
 */
public class AbyssalSovereign extends Monster {
    /** The temple's roof starts this many blocks above the altar block. */
    public static final int ROOF_REL_Y = 10;
    public static final String CINEMATIC_CAMERA_NAME = "teromod:sovereign_camera";
    private static final int[] ROOF_SLASH_OFFSETS = {-14, -5, 5, 14};
    private static final int ROOF_SLASH_FIRST_TICK = 10;
    private static final int ROOF_SLASH_INTERVAL = 15;
    private static final int ROOF_SLASH_TRAIL_TICKS = 2;
    private static final int ROOF_SLASH_DASH_PREP_TICKS = 6;
    private static final int ROOF_SLASH_DEPTH = 3;
    private static final int ROOF_ROAR_TICK = 60;
    private static final int MAX_PHASE_FLIGHT_TICKS = 120;
    private static final int GROUNDED_RECOVERY_TICKS = 100;
    private static final double MAX_FLIGHT_DISTANCE = 24.0;
    private static final double MAX_FLIGHT_HEIGHT = 18.0;

    private static final EntityDataAccessor<Integer> DATA_ACTION =
            SynchedEntityData.defineId(AbyssalSovereign.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(AbyssalSovereign.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLYING =
            SynchedEntityData.defineId(AbyssalSovereign.class, EntityDataSerializers.BOOLEAN);

    // ---- client side animation states (read by the renderer)
    public final AnimationState idleState = new AnimationState();
    public final AnimationState flyState = new AnimationState();
    public final AnimationState[] actionStates = new AnimationState[SovereignAction.values().length];

    // ---- server side state
    private final ServerBossEvent bossEvent = new ServerBossEvent(java.util.UUID.randomUUID(),
            Component.translatable("entity.teromod.abyssal_sovereign"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    private SovereignAction action = SovereignAction.NONE;
    private int actionTicks;
    private int cooldown = 40;
    private int parryCooldown;
    private int blinkCooldown;
    private int kneelCooldown = 400;
    private int spawnTicks;
    private int transitionTicks;
    private int rescueTicks;
    private int phaseFlightTicks;
    private int groundedRecoveryTicks;
    private int staggerBonusTicks;
    private int attacksSinceLaser;
    private float shield;
    private boolean blinkQueued;
    private boolean returningToGround;
    private boolean roofLongAxisZ = true;
    private @Nullable ArmorStand cinematicCamera;
    private final List<ServerPlayer> cinematicViewers = new ArrayList<>();
    private @Nullable BlockPos arena;
    private @Nullable LivingEntity parryAttacker;
    private int roofBlocksCut;
    private final List<Fireball> fireballs = new ArrayList<>();
    private final List<Zone> zones = new ArrayList<>();
    private final List<Strike> strikes = new ArrayList<>();

    private static final class Fireball { Vec3 pos; Vec3 vel; int life = 120; Fireball(Vec3 p, Vec3 v) { pos = p; vel = v; } }
    private static final class Zone { final Vec3 pos; int ttl = 120; Zone(Vec3 p) { pos = p; } }
    private static final class Strike { final Vec3 pos; int delay; final int total; Strike(Vec3 p, int d) { pos = p; delay = d; total = d; } }

    public AbyssalSovereign(EntityType<? extends AbyssalSovereign> type, Level level) {
        super(type, level);
        for (int i = 0; i < actionStates.length; i++) {
            actionStates[i] = new AnimationState();
        }
        setPersistenceRequired();
        bossEvent.setPlayBossMusic(true);
        bossEvent.setDarkenScreen(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 100.0)
                .add(Attributes.FOLLOW_RANGE, 80.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 0.0)
                .add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.0);
    }

    /** Spawns the boss on top of the altar. Returns null when spawning failed. */
    public static @Nullable AbyssalSovereign summon(ServerLevel level, BlockPos altar) {
        AbyssalSovereign boss = new AbyssalSovereign(ModEntities.ABYSSAL_SOVEREIGN.get(), level);
        boss.setPos(altar.getX() + 0.5, altar.getY() + 1.0, altar.getZ() + 0.5);
        boss.arena = altar.immutable();
        boss.spawnTicks = SovereignAction.SPAWN.length;
        boss.setAction(SovereignAction.SPAWN);
        boss.applyPhaseStats(1);
        boss.setHealth(boss.getMaxHealth());
        return level.addFreshEntity(boss) ? boss : null;
    }

    // ------------------------------------------------------------------ data

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACTION, 0);
        builder.define(DATA_PHASE, 1);
        builder.define(DATA_FLYING, false);
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    public SovereignAction getAction() {
        return SovereignAction.byId(this.entityData.get(DATA_ACTION));
    }

    public boolean isFlyingPose() {
        return this.entityData.get(DATA_FLYING);
    }

    private void setAction(SovereignAction next) {
        this.action = next;
        this.actionTicks = 0;
        this.entityData.set(DATA_ACTION, next.ordinal());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_ACTION.equals(key) && level().isClientSide()) {
            for (AnimationState state : actionStates) {
                state.stop();
            }
            int id = this.entityData.get(DATA_ACTION);
            if (id > 0 && id < actionStates.length) {
                actionStates[id].start(this.tickCount);
            }
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Phase", getPhase());
        if (arena != null) {
            output.putInt("ArenaX", arena.getX());
            output.putInt("ArenaY", arena.getY());
            output.putInt("ArenaZ", arena.getZ());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        int phase = Mth.clamp(input.getIntOr("Phase", 1), 1, 3);
        this.entityData.set(DATA_PHASE, phase);
        applyPhaseStats(phase);
        if (input.getIntOr("ArenaY", Integer.MIN_VALUE) != Integer.MIN_VALUE) {
            arena = new BlockPos(input.getIntOr("ArenaX", 0), input.getIntOr("ArenaY", 0), input.getIntOr("ArenaZ", 0));
        }
    }

    // ------------------------------------------------------------------ misc entity setup

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        // Unlike wither skeletons or spiders, the boss has no intended potion immunities.
        return true;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            endCinematicCamera(level);
        }
        bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    private double phaseMaxHealth() {
        return Mth.clamp(Config.BOSS_HEALTH_PER_PHASE.get(), 1, 1024);
    }

    private void applyPhaseStats(int phase) {
        this.entityData.set(DATA_PHASE, phase);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(phaseMaxHealth());
        getAttribute(Attributes.SCALE).setBaseValue(phase >= 3 ? 1.55 : 1.0);
    }

    private double phaseDamageMult() {
        return switch (getPhase()) {
            case 1 -> 1.0;
            case 2 -> 1.35;
            default -> 1.8;
        };
    }

    // ------------------------------------------------------------------ taking damage

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        if (spawnTicks > 0 || transitionTicks > 0 || source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return true;
        }
        return super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isInvulnerableTo(level, source) || isDeadOrDying()) {
            return false;
        }
        Entity attacker = source.getEntity();
        int phase = getPhase();

        // Phase 1-2: sometimes parry a melee hit
        if (phase < 3 && parryCooldown <= 0 && attacker instanceof LivingEntity living
                && source.getDirectEntity() == attacker
                && (action == SovereignAction.NONE || action == SovereignAction.LUNGE)
                && staggerBonusTicks <= 0 && random.nextFloat() < 0.22F) {
            parryCooldown = 70;
            parryAttacker = living;
            setAction(SovereignAction.PARRY);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 2.0F, 0.6F);
            return false;
        }

        float dealt = amount;
        // Phase 1-2: heavy armor, pierced by weapon enchantments
        if (phase < 3) {
            float reduction = Config.BOSS_ARMOR_REDUCTION.get().floatValue();
            dealt *= (1.0F - reduction) + reduction * piercing(source);
        }
        if (staggerBonusTicks > 0) {
            dealt *= 1.5F;
        }
        dealt = Math.min(dealt, Config.BOSS_MAX_DAMAGE_PER_HIT.get().floatValue());

        // Kneeling: a shield soaks everything
        if (action == SovereignAction.KNEEL && onGround() && shield > 0) {
            shield -= dealt;
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 10, 0.8, 1.0, 0.8, 0.05);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 2.0F, 0.8F);
            if (shield <= 0) {
                shield = 0;
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
                level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.5, getZ(), 6, 1.0, 1.0, 1.0, 0.0);
                staggerBonusTicks = SovereignAction.STAGGER.length + 40;
                kneelCooldown = 500;
                setAction(SovereignAction.STAGGER);
            }
            return true;
        }

        if (phase < 3 && getHealth() - dealt <= 1.0F) {
            // health bar emptied: go to the next phase instead of dying
            setHealth(1.0F);
            beginTransition();
            return true;
        }
        boolean hurt = super.hurtServer(level, source, dealt);
        if (hurt && phase < 3 && blinkCooldown <= 0 && random.nextFloat() < 0.12F) {
            blinkQueued = true;
        }
        return hurt;
    }

    /** 0..1: how well the attacker's weapon enchantments pierce the boss' armor. */
    private float piercing(DamageSource source) {
        Entity attacker = source.getEntity();
        if (!(attacker instanceof LivingEntity living)) {
            return 0.0F;
        }
        ItemStack weapon = living.getMainHandItem();
        if (weapon.isEmpty()) {
            return 0.0F;
        }
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(weapon);
        float score = 0.0F;
        for (var entry : enchantments.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            int level = entry.getIntValue();
            if (holder.is(Enchantments.BREACH)) {
                score += 0.25F * level;
            } else if (holder.is(Enchantments.SHARPNESS) || holder.is(Enchantments.SMITE)
                    || holder.is(Enchantments.BANE_OF_ARTHROPODS) || holder.is(Enchantments.DENSITY)
                    || holder.is(Enchantments.POWER) || holder.is(Enchantments.IMPALING)) {
                score += 0.015F * level;
            } else {
                score += 0.05F * level;
            }
        }
        return Mth.clamp(score, 0.0F, 1.0F);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide()) {
            if (level() instanceof ServerLevel level) {
                endCinematicCamera(level);
            }
            setAction(SovereignAction.DEATH);
            fireballs.clear();
            strikes.clear();
            zones.clear();
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (level() instanceof ServerLevel level) {
            if (this.deathTime % 3 == 0) {
                level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.5, getZ(), 40, 1.0, 1.6, 1.0, 0.8);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 6, 0.8, 1.2, 0.8, 0.02);
            }
            if (this.deathTime >= SovereignAction.DEATH.length && !isRemoved()) {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 3, 1.0, 1.0, 1.0, 0.0);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 4.0F, 0.7F);
                ExperienceOrb.award(level, position(), Config.BOSS_XP.get());
                remove(Entity.RemovalReason.KILLED);
            }
        }
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel serverLevel) {
            serverTick(serverLevel);
        } else {
            clientTick();
        }
    }

    private void clientTick() {
        idleState.startIfStopped(this.tickCount);
        if (isFlyingPose()) {
            flyState.startIfStopped(this.tickCount);
        } else {
            flyState.stop();
        }
        if (random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.PORTAL, getRandomX(0.6), getRandomY(), getRandomZ(0.6),
                    (random.nextDouble() - 0.5) * 0.4, -random.nextDouble() * 0.4, (random.nextDouble() - 0.5) * 0.4);
        }
    }

    private BlockPos arenaPos() {
        return arena != null ? arena : blockPosition();
    }

    private void serverTick(ServerLevel level) {
        updateBossBar();
        tickFireballs(level);
        tickZones(level);
        tickStrikes(level);
        if (isDeadOrDying()) {
            return;
        }
        if (parryCooldown > 0) parryCooldown--;
        if (blinkCooldown > 0) blinkCooldown--;
        if (kneelCooldown > 0) kneelCooldown--;
        if (staggerBonusTicks > 0) staggerBonusTicks--;
        tickVoidRescue(level);

        if (spawnTicks > 0) {
            tickSpawn(level);
            return;
        }
        if (transitionTicks > 0) {
            tickTransition(level);
            return;
        }

        LivingEntity target = getTarget();
        if (target != null && (!target.isAlive() || (target instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            setTarget(null);
            target = null;
        }
        if (getPhase() >= 2) {
            if (returningToGround) {
                returnToGround(level, target);
                return;
            }
            if (onGround()) {
                phaseFlightTicks = 0;
                if (groundedRecoveryTicks > 0) {
                    groundedRecoveryTicks--;
                }
            } else {
                phaseFlightTicks++;
                boolean tooFar = target != null && distanceTo(target) > MAX_FLIGHT_DISTANCE;
                boolean tooHigh = getY() > arenaPos().getY() + MAX_FLIGHT_HEIGHT;
                if (phaseFlightTicks >= MAX_PHASE_FLIGHT_TICKS || tooFar || tooHigh) {
                    returningToGround = true;
                    returnToGround(level, target);
                    return;
                }
            }
        }
        boolean wantsFlight = getPhase() >= 2 && groundedRecoveryTicks <= 0
                && action != SovereignAction.KNEEL && action != SovereignAction.STAGGER
                && action != SovereignAction.DEATH;
        setNoGravity(wantsFlight || rescueTicks > 0);
        this.entityData.set(DATA_FLYING, wantsFlight && !onGround());

        if (action != SovereignAction.NONE) {
            tickAction(level, target);
            return;
        }
        if (target == null) {
            idleBehaviour(level);
            return;
        }
        faceTowards(target, 25.0F);
        approach(target);
        if (cooldown > 0) {
            cooldown--;
        } else {
            chooseAttack(level, target);
        }
    }

    private void idleBehaviour(ServerLevel level) {
        Player nearest = level.getNearestPlayer(this, 60.0);
        if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
            setTarget(nearest);
        } else if (getPhase() >= 2 && groundedRecoveryTicks <= 0) {
            Vec3 home = Vec3.atCenterOf(arenaPos()).add(0, 4, 0);
            flyToward(home, 0.4);
        }
    }

    private void updateBossBar() {
        float progress = getHealth() / Math.max(1.0F, getMaxHealth());
        bossEvent.setProgress(Mth.clamp(progress, 0.0F, 1.0F));
        Component name = Component.translatable("entity.teromod.abyssal_sovereign")
                .append(Component.literal("  [" + getPhase() + "/3]"));
        bossEvent.setName(name);
        bossEvent.setOverlay(getPhase() >= 3 ? BossEvent.BossBarOverlay.NOTCHED_20 : BossEvent.BossBarOverlay.NOTCHED_10);
    }

    // ------------------------------------------------------------------ movement helpers

    private void faceTowards(Entity target, float maxStep) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float next = Mth.approachDegrees(getYRot(), yaw, maxStep);
        setYRot(next);
        setYBodyRot(next);
        setYHeadRot(next);
    }

    private Vec3 forward() {
        float yaw = getYRot() * ((float) Math.PI / 180F);
        return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
    }

    private void approach(LivingEntity target) {
        double dist = distanceTo(target);
        if (getPhase() >= 2 && groundedRecoveryTicks <= 0) {
            Vec3 goal = new Vec3(target.getX(), target.getY() + 2.5, target.getZ());
            Vec3 away = position().subtract(goal).multiply(1, 0, 1);
            if (dist < 5.5 && away.lengthSqr() > 0.01) {
                goal = goal.add(away.normalize().scale(6.0));
            }
            flyToward(goal, 0.55);
        } else if (dist > 3.5) {
            getNavigation().moveTo(target, 1.25);
        } else {
            getNavigation().stop();
        }
    }

    private void flyToward(Vec3 goal, double speed) {
        Vec3 delta = goal.subtract(position());
        double len = delta.length();
        if (len > 0.6) {
            setDeltaMovement(getDeltaMovement().scale(0.6).add(delta.scale(speed / len * 0.4)));
        } else {
            setDeltaMovement(getDeltaMovement().scale(0.5));
        }
    }

    private void returnToGround(ServerLevel level, @Nullable LivingEntity target) {
        setNoGravity(false);
        getNavigation().stop();
        this.entityData.set(DATA_FLYING, false);
        if (action != SovereignAction.NONE) {
            setAction(SovereignAction.NONE);
            shield = 0;
            cooldown = 15;
        }

        double landingX = target != null ? target.getX() : arenaPos().getX() + 0.5;
        double landingZ = target != null ? target.getZ() : arenaPos().getZ() + 0.5;
        if (target != null) {
            double awayX = getX() - target.getX();
            double awayZ = getZ() - target.getZ();
            double horizontalDistance = Math.sqrt(awayX * awayX + awayZ * awayZ);
            if (horizontalDistance > 1.0E-4) {
                landingX += awayX / horizontalDistance * 3.0;
                landingZ += awayZ / horizontalDistance * 3.0;
            }
        }
        BlockPos landing = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                BlockPos.containing(landingX, getY(), landingZ));
        double dx = landingX - getX();
        double dz = landingZ - getZ();
        double dy = landing.getY() - getY();
        setDeltaMovement(Mth.clamp(dx * 0.12, -1.2, 1.2),
                Mth.clamp(dy * 0.12, -1.2, -0.18),
                Mth.clamp(dz * 0.12, -1.2, 1.2));
        fallDistance = 0;
        if (target != null) {
            faceTowards(target, 25.0F);
        }
        if (onGround()) {
            setDeltaMovement(Vec3.ZERO);
            returningToGround = false;
            phaseFlightTicks = 0;
            groundedRecoveryTicks = GROUNDED_RECOVERY_TICKS;
            cooldown = 15;
        }
    }

    private void stopMoving() {
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0.2, getPhase() >= 2 ? 0.3 : 1.0, 0.2));
    }

    private boolean blinkNear(ServerLevel level, LivingEntity target, double minR, double maxR) {
        for (int i = 0; i < 12; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double r = minR + random.nextDouble() * (maxR - minR);
            double x = target.getX() + Math.cos(angle) * r;
            double z = target.getZ() + Math.sin(angle) * r;
            double y = target.getY() + (getPhase() >= 2 ? 1.5 + random.nextDouble() * 2.0 : 0.0);
            AABB box = getDimensions(getPose()).makeBoundingBox(x, y, z);
            if (level.noCollision(this, box)) {
                level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.5, getZ(), 60, 0.5, 1.2, 0.5, 0.6);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 0.6F);
                setPos(x, y, z);
                setDeltaMovement(Vec3.ZERO);
                level.sendParticles(ParticleTypes.PORTAL, x, y + 1.5, z, 60, 0.5, 1.2, 0.5, 0.6);
                level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 0.6F);
                faceTowards(target, 360.0F);
                return true;
            }
        }
        return false;
    }

    private void tickVoidRescue(ServerLevel level) {
        BlockPos home = arenaPos();
        if (rescueTicks <= 0 && getY() < home.getY() - 10) {
            rescueTicks = 60;
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 3.0F, 0.8F);
        }
        if (rescueTicks > 0) {
            rescueTicks--;
            Vec3 goal = Vec3.atCenterOf(home).add(0, 5, 0);
            Vec3 delta = goal.subtract(position());
            setNoGravity(true);
            fallDistance = 0;
            setDeltaMovement(delta.normalize().scale(Math.min(1.4, 0.4 + delta.length() * 0.1)));
            level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0, getZ(), 12, 0.6, 0.6, 0.6, 0.3);
            if (delta.length() < 2.5) {
                rescueTicks = 0;
            }
        }
    }

    // ------------------------------------------------------------------ attack selection

    private void chooseAttack(ServerLevel level, LivingEntity target) {
        double dist = distanceTo(target);
        int phase = getPhase();
        boolean canUseAirAttacks = phase >= 2 && groundedRecoveryTicks <= 0;
        SovereignAction next;
        if (blinkQueued) {
            blinkQueued = false;
            blinkCooldown = 100;
            next = SovereignAction.BLINK;
        } else if (phase >= 2 && onGround() && groundedRecoveryTicks > 0 && kneelCooldown <= 0
                && getHealth() < getMaxHealth() * 0.7F && random.nextFloat() < 0.3F) {
            next = SovereignAction.KNEEL;
        } else if (phase >= 2 && attacksSinceLaser >= 3 && random.nextFloat() < 0.6F) {
            attacksSinceLaser = 0;
            next = SovereignAction.LASER;
        } else if (phase == 3 && dist > 7 && random.nextFloat() < 0.35F) {
            next = random.nextBoolean() ? SovereignAction.CAST : SovereignAction.BREATH;
        } else if (phase == 3 && dist < 6 && random.nextFloat() < 0.3F) {
            next = SovereignAction.STOMP;
        } else if (dist > 10) {
            next = canUseAirAttacks ? SovereignAction.DIVE
                    : (random.nextFloat() < 0.35F ? SovereignAction.BLINK : SovereignAction.LUNGE);
        } else {
            int roll = random.nextInt(phase >= 2 ? 5 : 4);
            next = switch (roll) {
                case 0 -> SovereignAction.SLASH_A;
                case 1 -> SovereignAction.SLASH_B;
                case 2 -> SovereignAction.CROSS;
                case 3 -> canUseAirAttacks ? SovereignAction.DIVE : SovereignAction.LUNGE;
                default -> canUseAirAttacks ? SovereignAction.DIVE : SovereignAction.LUNGE;
            };
        }
        attacksSinceLaser++;
        if (next == SovereignAction.KNEEL) {
            shield = Config.BOSS_SHIELD_HEALTH.get().floatValue();
        }
        setAction(next);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 2.5F, 0.5F + random.nextFloat() * 0.2F);
    }

    private void endAction() {
        int base = switch (getPhase()) {
            case 1 -> 22;
            case 2 -> 14;
            default -> 8;
        };
        cooldown = base + random.nextInt(8);
        setAction(SovereignAction.NONE);
    }

    // ------------------------------------------------------------------ actions

    private void tickAction(ServerLevel level, @Nullable LivingEntity target) {
        actionTicks++;
        int t = actionTicks;
        switch (action) {
            case SLASH_A, SLASH_B -> {
                trackTarget(target, 18.0F);
                stopMoving();
                if (t == 8) {
                    slashEffects(level, action == SovereignAction.SLASH_A ? 1 : 0);
                    meleeHit(level, 7.5, action == SovereignAction.SLASH_A ? 55 : 80, 1.0, 1.4);
                }
                if (t >= action.length) endAction();
            }
            case CROSS -> {
                trackTarget(target, 22.0F);
                stopMoving();
                if (t == 9 || t == 17) {
                    slashEffects(level, t == 9 ? 1 : 0);
                    meleeHit(level, 7.5, 70, 0.75, 1.1);
                }
                if (t >= action.length) endAction();
            }
            case LUNGE -> {
                if (target != null && t < 6) {
                    faceTowards(target, 40.0F);
                }
                if (t >= 5 && t <= 8) {
                    Vec3 f = forward();
                    setDeltaMovement(f.x * 1.7, getPhase() >= 2 ? 0.0 : getDeltaMovement().y, f.z * 1.7);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.2, getZ(), 12, 0.3, 0.8, 0.3, 0.1);
                }
                if (t == 8) {
                    slashEffects(level, 2);
                    meleeHit(level, 6.5, 45, 1.15, 1.8);
                }
                if (t >= action.length) endAction();
            }
            case DIVE -> {
                if (target != null && t < 10) {
                    faceTowards(target, 40.0F);
                    flyToward(new Vec3(target.getX(), target.getY() + 7.0, target.getZ()), 0.7);
                } else if (target != null && t < 18) {
                    Vec3 dir = target.position().add(0, 1, 0).subtract(position().add(0, 1.5, 0));
                    setDeltaMovement(dir.normalize().scale(1.7));
                    level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.5, getZ(), 14, 0.4, 0.8, 0.4, 0.2);
                    if (t >= 12 && distanceTo(target) < 5.0) {
                        slashEffects(level, 1);
                        meleeHit(level, 7.0, 90, 1.3, 2.0);
                        t = 99;
                        actionTicks = 99;
                    }
                }
                if (actionTicks >= action.length) {
                    setDeltaMovement(getDeltaMovement().scale(0.2));
                    endAction();
                }
            }
            case PARRY -> {
                stopMoving();
                if (t == 4) {
                    level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.5, getZ(), 30, 1.0, 1.0, 1.0, 0.5);
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5F, 1.4F);
                    if (parryAttacker != null && parryAttacker.isAlive() && distanceTo(parryAttacker) < 7.0) {
                        hurtVictim(level, parryAttacker, 0.5, 2.0);
                    }
                    parryAttacker = null;
                }
                if (t >= action.length) {
                    endAction();
                    cooldown = 6;
                }
            }
            case BLINK -> {
                if (t == 3 && target != null) {
                    blinkNear(level, target, 3.0, 5.0);
                }
                if (t >= action.length) {
                    endAction();
                    cooldown = 3;
                }
            }
            case KNEEL -> tickKneel(level);
            case STAGGER -> {
                stopMoving();
                if (t % 6 == 0) {
                    level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.0, getZ(), 12, 0.6, 0.8, 0.6, 0.2);
                }
                if (t >= action.length) endAction();
            }
            case LASER -> {
                trackTarget(target, 8.0F);
                if (getPhase() >= 2 && groundedRecoveryTicks <= 0) {
                    flyToward(Vec3.atCenterOf(arenaPos().above(7)), 0.35);
                }
                if (t == 18) {
                    scheduleLasers(level);
                }
                if (t % 3 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 3.2, getZ(), 6, 0.4, 0.4, 0.4, 0.1);
                }
                if (t >= action.length) endAction();
            }
            case CAST -> {
                trackTarget(target, 30.0F);
                stopMoving();
                if (t == 12) {
                    launchFireballs(level);
                }
                if (t >= action.length) endAction();
            }
            case BREATH -> {
                trackTarget(target, 6.0F);
                stopMoving();
                if (t >= 14 && t <= 42 && target != null) {
                    breathTick(level, target, t);
                }
                if (t >= action.length) endAction();
            }
            case STOMP -> {
                stopMoving();
                if (t == 12) {
                    stompWave(level);
                }
                if (t >= action.length) endAction();
            }
            case ROAR, ROOF_SLASH, SPAWN, DEATH, NONE -> {
            }
        }
    }

    private void trackTarget(@Nullable LivingEntity target, float step) {
        if (target != null) {
            faceTowards(target, step);
        }
    }

    private void slashEffects(ServerLevel level, int style) {
        Vec3 f = forward();
        double cx = getX() + f.x * 3.2 * getScale();
        double cy = getY() + 1.6 * getScale();
        double cz = getZ() + f.z * 3.2 * getScale();
        for (int i = -3; i <= 3; i++) {
            double ox = -f.z * i * 0.9 * (style == 0 ? 1 : 0.5);
            double oz = f.x * i * 0.9 * (style == 0 ? 1 : 0.5);
            double oy = style == 1 ? i * 0.45 : (style == 2 ? 0 : -i * 0.25);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, cx + ox, cy + oy, cz + oz, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, cx + ox, cy + oy, cz + oz, 6, 0.2, 0.2, 0.2, 0.05);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 3.0F, 0.55F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE, 1.0F, 1.6F);
    }

    // ---- helpers for the 26.3 API (invulnerableTime is private there and hurtMarked is gone)

    private static java.lang.reflect.Field invulnerableTimeField;
    private static boolean invulnerableTimeFailed;

    /** Lets the next hit through the invulnerability window that follows a hit. */
    private static void resetInvulnerability(LivingEntity entity) {
        if (invulnerableTimeFailed) {
            return;
        }
        try {
            if (invulnerableTimeField == null) {
                invulnerableTimeField = Entity.class.getDeclaredField("invulnerableTime");
                invulnerableTimeField.setAccessible(true);
            }
            invulnerableTimeField.setInt(entity, 0);
        } catch (ReflectiveOperationException | RuntimeException e) {
            invulnerableTimeFailed = true; // the two half-hits then simply share one invulnerability window
        }
    }

    /** Players decide their own movement, so a knockback has to be sent to them; other entities sync by themselves. */
    private static void syncMotion(Entity entity) {
        if (entity instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), player.getDeltaMovement()));
        }
    }

    // ---- damage dealing

    private boolean canHit(LivingEntity entity) {
        return entity != this && entity.isAlive() && !(entity instanceof AbyssalSovereign)
                && !(entity instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    private void meleeHit(ServerLevel level, double reach, double halfAngle, double mult, double knock) {
        Vec3 f = forward();
        double cos = Math.cos(Math.toRadians(halfAngle));
        double scaled = reach * getScale();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(scaled, 3.0, scaled), this::canHit)) {
            Vec3 to = new Vec3(e.getX() - getX(), 0, e.getZ() - getZ());
            double dist = to.length() - e.getBbWidth() * 0.5 - getBbWidth() * 0.5;
            if (dist > scaled) continue;
            if (to.lengthSqr() > 1.0E-4 && f.dot(to.normalize()) < cos) continue;
            hurtVictim(level, e, mult, knock);
        }
    }

    /** Half of the hit is normal mob damage (armor applies), half is magic damage that ignores armor. */
    private void hurtVictim(ServerLevel level, LivingEntity victim, double mult, double knock) {
        float base = (float) (Config.BOSS_DAMAGE.get() * phaseDamageMult() * mult);
        resetInvulnerability(victim);
        victim.hurtServer(level, damageSources().mobAttack(this), base * 0.5F);
        resetInvulnerability(victim);
        victim.hurtServer(level, damageSources().indirectMagic(this, this), base * 0.5F);
        Vec3 dir = new Vec3(victim.getX() - getX(), 0, victim.getZ() - getZ());
        dir = dir.lengthSqr() > 1.0E-4 ? dir.normalize() : forward();
        victim.setDeltaMovement(dir.x * knock, 0.45 + knock * 0.12, dir.z * knock);
        syncMotion(victim);
        applyEffects(victim);
    }

    /** On-hit effects; an enchanted chestplate protects from them. */
    private void applyEffects(LivingEntity victim) {
        if (!Config.BOSS_EFFECTS.get() || !victim.isAlive()) {
            return;
        }
        ItemStack chest = victim.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.isEmpty() && EnchantmentHelper.hasAnyEnchantments(chest)) {
            return;
        }
        int phase = getPhase();
        victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 120 + phase * 40, phase));
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80 + phase * 20, 1));
        if (phase >= 2) {
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
        }
        if (phase >= 3) {
            victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
            victim.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 200, 1));
        }
    }

    // ---- kneel / healing field

    private void tickKneel(ServerLevel level) {
        stopMoving();
        setNoGravity(false);
        int t = actionTicks;
        double radius = 9.0;
        if (t > 30 && onGround()) {
            for (int i = 0; i < 14; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double r = radius * Math.sqrt(random.nextDouble());
                level.sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(a) * r, getY() + 0.1, getZ() + Math.sin(a) * r,
                        0, 0, 0.12, 0, 1.0);
            }
            for (int i = 0; i < 24; i++) {
                double a = i / 24.0 * Math.PI * 2;
                level.sendParticles(ParticleTypes.WITCH, getX() + Math.cos(a) * radius, getY() + 0.2, getZ() + Math.sin(a) * radius,
                        1, 0, 0.05, 0, 0.0);
            }
            // shield sphere
            for (int i = 0; i < 10; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double b = random.nextDouble() * Math.PI - Math.PI / 2;
                level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                        getX() + Math.cos(a) * Math.cos(b) * 2.2, getY() + 1.8 + Math.sin(b) * 2.2, getZ() + Math.sin(a) * Math.cos(b) * 2.2,
                        0, 0, 0, 0, 0.0);
            }
            if (t % 10 == 0) {
                heal(Config.BOSS_HEAL_PER_PULSE.get().floatValue());
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.6F);
            }
        }
        if (t >= action.length) {
            kneelCooldown = 600;
            shield = 0;
            endAction();
        }
    }

    // ---- sky lasers

    private void scheduleLasers(ServerLevel level) {
        List<Player> players = level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(48.0), this::canHit);
        for (Player p : players) {
            Vec3 motion = p.getDeltaMovement();
            strikes.add(new Strike(p.position().add(motion.x * 12, 0, motion.z * 12), 32));
            for (int i = 0; i < 3; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double r = 2.0 + random.nextDouble() * 5.0;
                strikes.add(new Strike(p.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 42 + i * 12));
            }
        }
        Vec3 c = Vec3.atCenterOf(arenaPos());
        for (int i = 0; i < 4; i++) {
            strikes.add(new Strike(new Vec3(c.x + (random.nextDouble() - 0.5) * 24, c.y, c.z + (random.nextDouble() - 0.5) * 30), 30 + i * 8));
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 4.0F, 0.5F);
    }

    private void tickStrikes(ServerLevel level) {
        for (int i = strikes.size() - 1; i >= 0; i--) {
            Strike s = strikes.get(i);
            s.delay--;
            double groundY = groundAt(level, s.pos);
            if (s.delay % 2 == 0) {
                double progress = 1.0 - (double) s.delay / s.total;
                for (int k = 0; k < 16; k++) {
                    double a = k / 16.0 * Math.PI * 2;
                    double r = 3.0 * (1.0 - progress * 0.3);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, s.pos.x + Math.cos(a) * r, groundY + 0.15, s.pos.z + Math.sin(a) * r,
                            0, 0, 0.05, 0, 1.0);
                }
                level.sendParticles(ParticleTypes.WITCH, s.pos.x, groundY + 0.2, s.pos.z, 3, 1.2, 0.05, 1.2, 0.0);
            }
            if (s.delay <= 0) {
                strikes.remove(i);
                for (double y = groundY; y < groundY + 45; y += 0.7) {
                    level.sendParticles(ParticleTypes.END_ROD, s.pos.x, y, s.pos.z, 2, 0.12, 0.0, 0.12, 0.0);
                    level.sendParticles(ParticleTypes.PORTAL, s.pos.x, y, s.pos.z, 2, 0.4, 0.0, 0.4, 0.3);
                }
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, s.pos.x, groundY + 0.5, s.pos.z, 1, 0, 0, 0, 0);
                level.playSound(null, s.pos.x, groundY, s.pos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 4.0F, 1.4F);
                level.playSound(null, s.pos.x, groundY, s.pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.8F);
                AABB zone = new AABB(s.pos.x - 3.2, groundY - 2, s.pos.z - 3.2, s.pos.x + 3.2, groundY + 6, s.pos.z + 3.2);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, zone, this::canHit)) {
                    hurtVictim(level, e, 1.1, 0.8);
                }
            }
        }
    }

    private double groundAt(ServerLevel level, Vec3 pos) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(Mth.floor(pos.x), Mth.floor(arenaPos().getY() + 8), Mth.floor(pos.z));
        for (int i = 0; i < 30; i++) {
            BlockState state = level.getBlockState(cursor);
            if (!state.getCollisionShape(level, cursor).isEmpty()) {
                return cursor.getY() + 1.0;
            }
            cursor.move(0, -1, 0);
        }
        return arenaPos().getY() + 1.0;
    }

    // ---- fireballs (phase 3)

    private void launchFireballs(ServerLevel level) {
        List<Player> players = level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(50.0), this::canHit);
        int count = 5 + random.nextInt(3);
        Vec3 origin = position().add(0, 3.2 * getScale(), 0);
        for (int i = 0; i < count; i++) {
            double a = (i / (double) count) * Math.PI * 2 + random.nextDouble() * 0.4;
            Vec3 vel = new Vec3(Math.cos(a) * 0.5, 0.35 + random.nextDouble() * 0.3, Math.sin(a) * 0.5);
            fireballs.add(new Fireball(origin, vel));
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 4.0F, 0.8F);
        if (players.isEmpty()) {
            fireballs.clear();
        }
    }

    private void tickFireballs(ServerLevel level) {
        for (int i = fireballs.size() - 1; i >= 0; i--) {
            Fireball b = fireballs.get(i);
            b.life--;
            Player nearest = level.getNearestPlayer(b.pos.x, b.pos.y, b.pos.z, 60.0, e -> e instanceof LivingEntity living && canHit(living));
            if (nearest != null && b.life < 110) {
                Vec3 toward = nearest.getEyePosition().subtract(b.pos).normalize().scale(1.05);
                b.vel = b.vel.lerp(toward, 0.12);
            }
            b.pos = b.pos.add(b.vel);
            level.sendParticles(ParticleTypes.PORTAL, b.pos.x, b.pos.y, b.pos.z, 8, 0.25, 0.25, 0.25, 0.3);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, b.pos.x, b.pos.y, b.pos.z, 4, 0.15, 0.15, 0.15, 0.05);
            level.sendParticles(ParticleTypes.WITCH, b.pos.x, b.pos.y, b.pos.z, 3, 0.2, 0.2, 0.2, 0.0);
            BlockPos bp = BlockPos.containing(b.pos);
            boolean hitBlock = b.life < 112 && !level.getBlockState(bp).getCollisionShape(level, bp).isEmpty();
            boolean hitEntity = !level.getEntitiesOfClass(LivingEntity.class, new AABB(b.pos, b.pos).inflate(1.3), this::canHit).isEmpty();
            if (hitBlock || hitEntity || b.life <= 0) {
                fireballs.remove(i);
                explodeFireball(level, b.pos);
            }
        }
    }

    private void explodeFireball(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y, pos.z, 80, 1.5, 1.5, 1.5, 0.9);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.7F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(4.5), this::canHit)) {
            hurtVictim(level, e, 0.8, 1.2);
        }
        zones.add(new Zone(pos));
    }

    private void tickZones(ServerLevel level) {
        for (int i = zones.size() - 1; i >= 0; i--) {
            Zone z = zones.get(i);
            z.ttl--;
            if (z.ttl % 2 == 0) {
                level.sendParticles(ParticleTypes.WITCH, z.pos.x, z.pos.y + 0.3, z.pos.z, 6, 1.8, 0.2, 1.8, 0.0);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, z.pos.x, z.pos.y + 0.3, z.pos.z, 4, 1.8, 0.4, 1.8, 0.05);
            }
            if (z.ttl % 20 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(z.pos, z.pos).inflate(3.0, 2.0, 3.0), this::canHit)) {
                    hurtVictim(level, e, 0.18, 0.2);
                }
            }
            if (z.ttl <= 0) zones.remove(i);
        }
    }

    // ---- breath / stomp (phase 3)

    private void breathTick(ServerLevel level, LivingEntity target, int t) {
        Vec3 mouth = position().add(forward().scale(2.2 * getScale())).add(0, 3.0 * getScale(), 0);
        Vec3 dir = target.getEyePosition().subtract(mouth).normalize();
        for (int i = 0; i < 10; i++) {
            Vec3 spread = dir.add((random.nextDouble() - 0.5) * 0.22, (random.nextDouble() - 0.5) * 0.22, (random.nextDouble() - 0.5) * 0.22);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, mouth.x, mouth.y, mouth.z, 0, spread.x, spread.y, spread.z, 1.1);
            level.sendParticles(ParticleTypes.PORTAL, mouth.x, mouth.y, mouth.z, 0, spread.x, spread.y, spread.z, 1.4);
        }
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mouth.x, mouth.y, mouth.z, 0, dir.x, dir.y, dir.z, 0.9);
        if (t % 3 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 2.5F, 0.8F);
        }
        if (t % 4 == 0) {
            double range = 17.0;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), this::canHit)) {
                Vec3 to = e.getEyePosition().subtract(mouth);
                double len = to.length();
                if (len < range && len > 0.5 && dir.dot(to.normalize()) > Math.cos(Math.toRadians(26))) {
                    e.igniteForSeconds(5.0F);
                    hurtVictim(level, e, 0.3, 0.5);
                }
            }
        }
    }

    private void stompWave(ServerLevel level) {
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.5F);
        for (int ring = 1; ring <= 4; ring++) {
            double r = ring * 3.0;
            for (int i = 0; i < 36; i++) {
                double a = i / 36.0 * Math.PI * 2;
                level.sendParticles(ParticleTypes.LARGE_SMOKE, getX() + Math.cos(a) * r, getY() + 0.3, getZ() + Math.sin(a) * r,
                        1, 0, 0.1, 0, 0.02);
                level.sendParticles(ParticleTypes.PORTAL, getX() + Math.cos(a) * r, getY() + 0.5, getZ() + Math.sin(a) * r,
                        2, 0.2, 0.3, 0.2, 0.2);
            }
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12.0, 3.0, 12.0), this::canHit)) {
            if (e.getY() - getY() < 3.0) {
                hurtVictim(level, e, 1.0, 2.2);
            }
        }
    }

    // ------------------------------------------------------------------ spawn / phase transitions

    private void tickSpawn(ServerLevel level) {
        spawnTicks--;
        stopMoving();
        setNoGravity(false);
        if (spawnTicks % 2 == 0) {
            level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.5, getZ(), 30, 0.8, 1.6, 0.8, 0.9);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.2, getZ(), 4, 1.0, 0.1, 1.0, 0.02);
        }
        if (spawnTicks == 30) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0F, 0.6F);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 2, 1, 1, 1, 0);
        }
        if (spawnTicks <= 0) {
            setAction(SovereignAction.NONE);
            cooldown = 30;
        }
    }

    private void beginTransition() {
        SovereignAction transitionAction = getPhase() == 1 ? SovereignAction.ROOF_SLASH : SovereignAction.ROAR;
        transitionTicks = transitionAction.length;
        fireballs.clear();
        strikes.clear();
        shield = 0;
        if (transitionAction == SovereignAction.ROOF_SLASH) {
            roofBlocksCut = 0;
        }
        setAction(transitionAction);
        if (level() instanceof ServerLevel level) {
            if (transitionAction == SovereignAction.ROOF_SLASH) {
                roofLongAxisZ = findRoofLongAxisZ(level, arenaPos());
                startCinematicCamera(level);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 3.0F, 0.65F);
            } else {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.5F);
            }
        }
    }

    private void tickTransition(ServerLevel level) {
        transitionTicks--;
        int t = action.length - transitionTicks;
        stopMoving();
        int nextPhase = getPhase() + 1;
        if (nextPhase == 2) {
            setNoGravity(true);
            float slashYaw = roofLongAxisZ ? 0.0F : -90.0F;
            if (t < ROOF_SLASH_FIRST_TICK - 4) {
                BlockPos center = arenaPos();
                Vec3 roofPosition = Vec3.atCenterOf(center).add(0, ROOF_REL_Y - 3.0, 0);
                flyToward(roofPosition, 2.8);
                setYRot(slashYaw);
                setYBodyRot(slashYaw);
                setYHeadRot(slashYaw);
            }
            for (int slash = 0; slash < ROOF_SLASH_OFFSETS.length; slash++) {
                int impactTick = ROOF_SLASH_FIRST_TICK + slash * ROOF_SLASH_INTERVAL;
                int teleportTick = impactTick - ROOF_SLASH_DASH_PREP_TICKS;
                if (t == teleportTick) {
                    teleportOverRoof(level, slash);
                } else if (t > teleportTick && t < impactTick) {
                    dashAcrossRoof(level, slash, t - teleportTick);
                }
                int trailStart = impactTick - ROOF_SLASH_TRAIL_TICKS;
                if (t >= trailStart && t <= impactTick) {
                    int progress = t - trailStart + 1;
                    roofSlashEffects(level, slash, progress);
                    if (t == impactTick) {
                        cutRoofSlice(level, slash);
                    }
                    break;
                }
            }
            if (t == ROOF_ROAR_TICK) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL,
                        SoundSource.HOSTILE, 7.0F, 0.65F);
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 2, 0.5, 0.5, 0.5, 0);
                level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.5, getZ(), 60, 1.1, 1.5, 1.1, 0.6);
            }
            updateCinematicCamera(level, t >= ROOF_ROAR_TICK);
        } else if (t < 40) {
            setNoGravity(true);
            setDeltaMovement(0, 0.06, 0);
        }
        int transitionParticleCount = nextPhase == 2 ? 14 : 40;
        level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.5, getZ(), transitionParticleCount, 1.2, 1.8, 1.2, 1.0);
        if (nextPhase == 3 && t % 4 == 0) {
            getAttribute(Attributes.SCALE).setBaseValue(1.0 + 0.55 * t / 60.0);
        }
        if (nextPhase == 3 && t == 24) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0F, 0.5F);
            gust(level);
        }
        if (transitionTicks <= 0) {
            endCinematicCamera(level);
            applyPhaseStats(nextPhase);
            setHealth(getMaxHealth());
            setAction(SovereignAction.NONE);
            cooldown = 20;
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 3, 1, 1, 1, 0);
        }
    }

    private void gust(ServerLevel level) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(30.0), this::canHit)) {
            Vec3 dir = new Vec3(e.getX() - getX(), 0, e.getZ() - getZ());
            dir = dir.lengthSqr() > 1.0E-4 ? dir.normalize() : new Vec3(1, 0, 0);
            e.setDeltaMovement(dir.x * 2.2, 0.9, dir.z * 2.2);
            syncMotion(e);
        }
    }

    private void startCinematicCamera(ServerLevel level) {
        BlockPos center = arenaPos();
        ArmorStand camera = new ArmorStand(level, getX(), getY() + 2.5, getZ() - 6.0);
        camera.setInvisible(true);
        camera.setNoGravity(true);
        camera.setSilent(true);
        camera.setCustomName(Component.literal(CINEMATIC_CAMERA_NAME));
        camera.setCustomNameVisible(false);
        if (!level.addFreshEntity(camera)) {
            return;
        }
        cinematicCamera = camera;
        updateCinematicCamera(level, false);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(getX(), getY(), getZ()) <= 64.0 * 64.0) {
                cinematicViewers.add(player);
                player.connection.send(new ClientboundSetCameraPacket(camera));
            }
        }
    }

    private void updateCinematicCamera(ServerLevel level, boolean closeUp) {
        if (cinematicCamera == null || cinematicCamera.isRemoved()) {
            return;
        }
        float yawRadians = getYRot() * ((float) Math.PI / 180F);
        double forwardX = -Mth.sin(yawRadians);
        double forwardZ = Mth.cos(yawRadians);
        double sideX = Mth.cos(yawRadians);
        double sideZ = Mth.sin(yawRadians);
        double sideDistance = closeUp ? 2.8 : 5.2;
        double backDistance = closeUp ? 1.8 : 3.2;
        double targetX = getX();
        double targetY = getY() + (closeUp ? 2.1 : 1.5);
        double targetZ = getZ();
        Vec3 desired = new Vec3(
                targetX + sideX * sideDistance - forwardX * backDistance,
                getY() + (closeUp ? 3.0 : 3.4),
                targetZ + sideZ * sideDistance - forwardZ * backDistance);
        Vec3 cameraPosition = cinematicCamera.position().lerp(desired, closeUp ? 0.65 : 0.55);
        cinematicCamera.setPos(cameraPosition);
        double dx = targetX - cameraPosition.x;
        double dy = targetY - (cameraPosition.y + 1.6);
        double dz = targetZ - cameraPosition.z;
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0 / Math.PI));
        cinematicCamera.setYRot(yaw);
        cinematicCamera.setYBodyRot(yaw);
        cinematicCamera.setYHeadRot(yaw);
        cinematicCamera.setXRot(pitch);
    }

    private void endCinematicCamera(ServerLevel level) {
        for (ServerPlayer player : cinematicViewers) {
            if (!player.isRemoved() && player.level() == level) {
                player.connection.send(new ClientboundSetCameraPacket(player));
            }
        }
        cinematicViewers.clear();
        if (cinematicCamera != null) {
            cinematicCamera.discard();
            cinematicCamera = null;
        }
    }

    // ---- roof slashes

    private void teleportOverRoof(ServerLevel level, int slash) {
        level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.5, getZ(), 36, 0.6, 1.0, 0.6, 0.4);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.5F, 0.7F);
        BlockPos center = arenaPos();
        int offset = ROOF_SLASH_OFFSETS[slash];
        double side = slash % 2 == 0 ? -6.0 : 6.0;
        double x = roofLongAxisZ ? center.getX() + side : center.getX() + offset - 2.5;
        double z = roofLongAxisZ ? center.getZ() + offset - 2.5 : center.getZ() + side;
        double y = center.getY() + ROOF_REL_Y + 1.5;
        setPos(x, y, z);
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        clearBlocksAlongFlightPath(level);
        float yaw = roofLongAxisZ ? 0.0F : -90.0F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        level.sendParticles(ParticleTypes.PORTAL, x, y + 1.5, z, 48, 0.7, 1.0, 0.7, 0.5);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y + 1.5, z, 20, 0.45, 0.8, 0.45, 0.1);
        level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.5F, 0.85F + slash * 0.05F);
    }

    private void dashAcrossRoof(ServerLevel level, int slash, int dashTick) {
        BlockPos center = arenaPos();
        int offset = ROOF_SLASH_OFFSETS[slash];
        double startSide = slash % 2 == 0 ? -6.0 : 6.0;
        double endSide = -startSide;
        double progress = dashTick / (double) (ROOF_SLASH_DASH_PREP_TICKS - 1);
        double across = Mth.lerp(progress, startSide, endSide);
        double targetX = roofLongAxisZ ? center.getX() + across : center.getX() + offset - 2.5;
        double targetZ = roofLongAxisZ ? center.getZ() + offset - 2.5 : center.getZ() + across;
        double targetY = center.getY() + ROOF_REL_Y + 1.5 + Math.sin(progress * Math.PI) * 0.8;
        Vec3 start = position();
        Vec3 target = new Vec3(targetX, targetY, targetZ);
        int samples = Math.max(1, Mth.ceil(start.distanceTo(target) * 2.0));
        for (int sample = 1; sample <= samples; sample++) {
            setPos(start.lerp(target, sample / (double) samples));
            fallDistance = 0;
            clearBlocksAlongFlightPath(level);
        }
        float yaw = roofLongAxisZ
                ? (endSide > startSide ? -90.0F : 90.0F)
                : (endSide > startSide ? 0.0F : 180.0F);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.2, getZ(), 6, 0.3, 0.35, 0.3, 0.08);
    }

    private void clearBlocksAlongFlightPath(ServerLevel level) {
        AABB path = getBoundingBox().deflate(0.05);
        int minX = Mth.floor(path.minX);
        int minY = Mth.floor(path.minY);
        int minZ = Mth.floor(path.minZ);
        int maxX = Mth.floor(path.maxX);
        int maxY = Mth.floor(path.maxY);
        int maxZ = Mth.floor(path.maxZ);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.getDestroySpeed(level, pos) < 0
                            || level.getBlockEntity(pos) != null) {
                        continue;
                    }
                    level.levelEvent(2001, pos, Block.getId(state));
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private boolean findRoofLongAxisZ(ServerLevel level, BlockPos center) {
        int minX = center.getX() + 24;
        int maxX = center.getX() - 24;
        int minZ = center.getZ() + 24;
        int maxZ = center.getZ() - 24;
        int y = center.getY() + ROOF_REL_Y;
        for (int x = center.getX() - 24; x <= center.getX() + 24; x++) {
            for (int z = center.getZ() - 24; z <= center.getZ() + 24; z++) {
                if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minZ = Math.min(minZ, z);
                    maxZ = Math.max(maxZ, z);
                }
            }
        }
        return maxZ - minZ >= maxX - minX;
    }

    private void cutRoofSlice(ServerLevel level, int slash) {
        BlockPos center = arenaPos();
        int slice = (roofLongAxisZ ? center.getZ() : center.getX()) + ROOF_SLASH_OFFSETS[slash];
        int limit = Config.BOSS_DEBRIS_LIMIT.get();
        for (int y = center.getY() + ROOF_REL_Y; y <= center.getY() + ROOF_REL_Y + 8; y++) {
            for (int across = -17; across <= 17; across++) {
                for (int depth = -ROOF_SLASH_DEPTH; depth <= ROOF_SLASH_DEPTH; depth++) {
                    if (roofBlocksCut >= limit) {
                        return;
                    }
                    BlockPos pos = roofLongAxisZ
                            ? new BlockPos(center.getX() + across, y, slice + depth)
                            : new BlockPos(slice + depth, y, center.getZ() + across);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null) {
                        continue;
                    }
                    if (random.nextFloat() < 0.4F) {
                        level.levelEvent(2001, pos, Block.getId(state));
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        roofBlocksCut++;
                        continue;
                    }
                    FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
                    block.dropItem = false;
                    double outwardX = pos.getX() + 0.5 - (center.getX() + 0.5);
                    double outwardZ = pos.getZ() + 0.5 - (center.getZ() + 0.5);
                    double outwardLength = Math.sqrt(outwardX * outwardX + outwardZ * outwardZ);
                    if (outwardLength < 0.1) {
                        outwardZ = roofLongAxisZ ? (slash % 2 == 0 ? 1.0 : -1.0) : 0.0;
                        outwardX = roofLongAxisZ ? 0.0 : (slash % 2 == 0 ? 1.0 : -1.0);
                        outwardLength = 1.0;
                    }
                    double debrisSpeed = 1.7 + random.nextDouble() * 0.7;
                    block.setDeltaMovement(outwardX / outwardLength * debrisSpeed + (random.nextDouble() - 0.5) * 0.2,
                            0.35 + random.nextDouble() * 0.55,
                            outwardZ / outwardLength * debrisSpeed + (random.nextDouble() - 0.5) * 0.2);
                    syncMotion(block);
                    roofBlocksCut++;
                }
            }
        }
    }

    private void roofSlashEffects(ServerLevel level, int slash, int progress) {
        BlockPos center = arenaPos();
        int slice = (roofLongAxisZ ? center.getZ() : center.getX()) + ROOF_SLASH_OFFSETS[slash];
        int acrossDirection = roofLongAxisZ ? -1 : 1;
        int firstAcross = acrossDirection < 0 ? 16 : -16;
        int visibleWidth = 32 * progress / (ROOF_SLASH_TRAIL_TICKS + 1);
        int lastAcross = firstAcross + acrossDirection * visibleWidth;
        for (int depth : new int[] {-ROOF_SLASH_DEPTH, 0, ROOF_SLASH_DEPTH}) {
            for (int across = firstAcross; acrossDirection < 0 ? across >= lastAcross : across <= lastAcross;
                    across += acrossDirection * 2) {
                int x = roofLongAxisZ ? center.getX() + across : slice + depth;
                int z = roofLongAxisZ ? slice + depth : center.getZ() + across;
                int roofHeight = ROOF_REL_Y + 8 - Math.abs(across) / 2;
                double y = center.getY() + roofHeight + 0.7;
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, x + 0.5, y, z + 0.5, 1, 0, 0, 0, 0);
                if (across % 4 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, x + 0.5, y, z + 0.5, 5, 0.15, 0.15, 0.5, 0.04);
                    level.sendParticles(ParticleTypes.CRIT, x + 0.5, y, z + 0.5, 4, 0.2, 0.1, 0.4, 0.12);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, x + 0.5, y, z + 0.5, 3, 0.12, 0.1, 0.35, 0.08);
                }
            }
        }
        int tipX = roofLongAxisZ ? center.getX() + lastAcross : slice;
        int tipZ = roofLongAxisZ ? slice : center.getZ() + lastAcross;
        double tipY = center.getY() + ROOF_REL_Y + 8.0 - Math.abs(lastAcross) / 2.0 + 0.7;
        for (int depth : new int[] {-ROOF_SLASH_DEPTH, 0, ROOF_SLASH_DEPTH}) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    (roofLongAxisZ ? tipX : tipX + depth) + 0.5, tipY,
                    (roofLongAxisZ ? tipZ + depth : tipZ) + 0.5, 10, 0.2, 0.2, 0.3, 0.08);
        }
        if (progress == ROOF_SLASH_TRAIL_TICKS + 1) {
            double soundX = roofLongAxisZ ? center.getX() + 0.5 : slice + 0.5;
            double soundZ = roofLongAxisZ ? slice + 0.5 : center.getZ() + 0.5;
            level.playSound(null, soundX, center.getY() + ROOF_REL_Y + 8.0, soundZ,
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 5.0F, 0.8F + slash * 0.03F);
            level.playSound(null, soundX, center.getY() + ROOF_REL_Y + 8.0, soundZ,
                    SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.4F, 1.4F);
        }
    }
}
