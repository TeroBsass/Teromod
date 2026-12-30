package com.tero.teromod.nethen;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class Phase1Attacks {
    private static final int WARNING = 12;       // тиков до урона
    private static final double RADIUS = 3.0;    // радиус облака
    private static final float DAMAGE = 0.22F;   // доля здоровья игрока

    private static final class Cloud {
        final Vec3 center;
        int age;
        Cloud(Vec3 center) { this.center = center; }
    }

    private final Nethen boss;
    private final List<Cloud> clouds = new ArrayList<>();
    private int escapeIn = -1;    // через сколько тиков уйти
    private int awayTicks;        // сколько ещё быть в стороне
    private int strikeTicks = -1; // ход налёта
    private int strikeIn = 80;    // до следующего налёта
    private int calm;             // окно, когда к нему можно подойти

    Phase1Attacks(Nethen boss) { this.boss = boss; }

    void clear() {
        clouds.clear();
        escapeIn = -1;
        strikeTicks = -1;
        awayTicks = 0;
        calm = 0;
        strikeIn = 80;
    }

    void onHit() {
        if (escapeIn < 0 && awayTicks == 0 && strikeTicks < 0) {
            escapeIn = 14; // успеть ударить 1-2 раза
        }
    }

    void tick(ServerLevel level) {
        tickClouds(level);
        if (calm > 0) calm--;
        if (escapeIn > 0) escapeIn--;
        if (escapeIn == 0) {
            escapeIn = -1;
            clouds.add(new Cloud(boss.home()));
            if (boss.teleportAround(level, boss.home(), 6, 10)) awayTicks = 40;
            return;
        }
        if (awayTicks > 0) {
            if (--awayTicks == 0) goHome(level);
            return;
        }
        if (strikeTicks >= 0) {
            strikeTicks++;
            if (strikeTicks == 6) clouds.add(new Cloud(boss.position()));
            if (strikeTicks >= 14) {
                strikeTicks = -1;
                goHome(level);
            }
            return;
        }
        Player target = boss.nearestTarget(level, 32);
        if (target == null) return;
        boss.faceTarget(target);
        if (boss.distanceTo(target) < 3 && calm == 0 && escapeIn < 0) {
            escapeIn = 20;
        }
        if (--strikeIn <= 0) {
            strikeIn = (int) ((80 + boss.getRandom().nextInt(40)) / boss.tempo());
            Player victim = boss.nearestTarget(level, 32);
            if (victim != null && boss.teleportAround(level, target.position(), 1.5, 2.5)) {
                boss.faceTarget(victim);
                strikeTicks = 0;
            }
        }
    }

    private void goHome(ServerLevel level) {
        boss.jumpTo(level, boss.home());
        calm = 40;
    }

    private void tickClouds(ServerLevel level) {
        for (Cloud cloud : clouds) {
            cloud.age++;
            double x = cloud.center.x;
            double y = cloud.center.y + 1;
            double z = cloud.center.z;
            if (cloud.age < WARNING && cloud.age % 2 == 0) {
                level.sendParticles(ParticleTypes.CRIT, x, y, z, 25, RADIUS / 2, 0.5, RADIUS / 2, 0);
            }
            if (cloud.age >= WARNING && cloud.age % 2 == 0) {
                // тот самый взмах меча из Minecraft, много и вразброс
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 8, RADIUS / 2, 0.6, RADIUS / 2, 0);
                level.playSound(null, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP,
                        boss.getSoundSource(), 1.0F, 0.9F + boss.getRandom().nextFloat() * 0.3F);
            }
            if (cloud.age == WARNING) {
                for (ServerPlayer p : boss.nearbyPlayers(level, 64)) {
                    if (!p.isCreative() && p.position().distanceTo(cloud.center) <= RADIUS) {
                        boss.strike(level, p, DAMAGE);
                    }
                }
            }
        }
        clouds.removeIf(cloud -> cloud.age >= WARNING + 8);
    }
}