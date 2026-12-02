package com.tero.teromod;

import java.util.List;

import com.tero.teromod.boss.AbyssalSovereign;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Runs the summoning cinematic after the sigil is placed in the altar. */
public class DragonAltarBlockEntity extends BlockEntity {
    public static final int SUMMON_LENGTH = 130;
    private int summonTicks;

    public DragonAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRAGON_ALTAR.get(), pos, state);
    }

    /** Starts the ritual. Returns false (and tells the player) if a boss already lives nearby. */
    public boolean beginSummon(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel) || summonTicks > 0) {
            return false;
        }
        if (!serverLevel.getEntitiesOfClass(AbyssalSovereign.class, new AABB(worldPosition).inflate(150.0)).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.teromod.altar_boss_exists"), true);
            return false;
        }
        summonTicks = 1;
        serverLevel.setBlock(worldPosition, getBlockState().setValue(DragonAltarBlock.ACTIVE, true), Block_UPDATE_ALL);
        return true;
    }

    private static final int Block_UPDATE_ALL = 3;

    public static void serverTick(Level level, BlockPos pos, BlockState state, DragonAltarBlockEntity altar) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (altar.summonTicks <= 0) {
            if (state.getValue(DragonAltarBlock.ACTIVE)
                    && serverLevel.getEntitiesOfClass(AbyssalSovereign.class, new AABB(pos).inflate(150.0)).isEmpty()) {
                serverLevel.setBlock(pos, state.setValue(DragonAltarBlock.ACTIVE, false), Block_UPDATE_ALL);
            }
            return;
        }
        altar.runSummon(serverLevel, pos);
    }

    private void runSummon(ServerLevel level, BlockPos pos) {
        int t = summonTicks++;
        double cx = pos.getX() + 0.5, cy = pos.getY() + 1.0, cz = pos.getZ() + 0.5;
        List<ServerPlayer> players = level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(40.0));

        if (t == 1) {
            level.playSound(null, pos, SoundEvents.ENDER_DRAGON_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.5F);
            for (ServerPlayer p : players) {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 30));
                p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.teromod.summon")));
                p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("subtitle.teromod.summon")));
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, SUMMON_LENGTH + 60, 0, false, false));
            }
        }
        // spiral of dark energy converging on the altar
        double radius = Math.max(0.4, 4.5 - t * 0.035);
        for (int i = 0; i < 4; i++) {
            double a = t * 0.28 + i * Math.PI / 2;
            double y = cy + 0.2 + (t % 40) * 0.09;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, cx + Math.cos(a) * radius, y, cz + Math.sin(a) * radius, 2, 0.05, 0.05, 0.05, 0.02);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx + Math.cos(a + 1.6) * radius, cy + 0.1, cz + Math.sin(a + 1.6) * radius, 1, 0, 0.1, 0, 0.02);
        }
        level.sendParticles(ParticleTypes.PORTAL, cx, cy + 1.2, cz, 6 + t / 8, 0.6, 0.9, 0.6, 0.8);
        if (t % 30 == 10) {
            level.playSound(null, pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 4.0F, 0.6F);
        }
        if (t == 60) {
            level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 6.0F, 0.6F);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy + 0.5, cz, 1, 0, 0, 0, 0);
        }
        if (t == 95) {
            for (int i = 0; i < 48; i++) {
                double a = i / 48.0 * Math.PI * 2;
                level.sendParticles(ParticleTypes.END_ROD, cx + Math.cos(a) * 3.0, cy + 0.2, cz + Math.sin(a) * 3.0, 0, Math.cos(a) * 0.1, 0.35, Math.sin(a) * 0.1, 1.0);
            }
            level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 5.0F, 0.7F);
        }
        if (t >= SUMMON_LENGTH - 5) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy + 1.5, cz, 2, 0.5, 0.5, 0.5, 0);
        }
        if (t >= SUMMON_LENGTH) {
            summonTicks = 0;
            AbyssalSovereign.summon(level, pos);
            setChanged();
        }
    }
}
