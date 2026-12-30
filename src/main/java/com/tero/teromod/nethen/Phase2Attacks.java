package com.tero.teromod.nethen;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

import java.util.Arrays;
import java.util.List;

final class Phase2Attacks {
    private record Attack(String name, int duration, double range, double arc,
                          float damage, int... hits) { }

    private static final List<Attack> ATTACKS = List.of(
            new Attack("slash", 22, 4.0, 140, 0.35F, 7),
            new Attack("slash_back", 18, 4.0, 140, 0.30F, 6),
            new Attack("overhead_cut", 26, 4.5, 70, 0.45F, 10),
            new Attack("rising_cut", 20, 4.0, 100, 0.35F, 8),
            new Attack("spin_slash", 32, 4.0, 360, 0.22F, 8, 16, 24),
            new Attack("punch_jab_l", 12, 2.5, 80, 0.18F, 4),
            new Attack("punch_hook_l", 16, 2.5, 100, 0.25F, 6),
            new Attack("kick_front", 18, 3.0, 60, 0.28F, 8),
            new Attack("kick_spin_hook", 40, 2.5, 90, 0.45F, 22));

    static String[] animationNames() {
        return ATTACKS.stream().map(Attack::name).toArray(String[]::new);
    }

    private final Nethen boss;
    private Attack current;
    private Attack last;
    private int time;
    private int pause = 20;
    private Player target;

    Phase2Attacks(Nethen boss) { this.boss = boss; }

    void clear() {
        current = null;
        pause = 20;
    }

    void tick(ServerLevel level) {
        if (boss.isParrying()) { // блок прерывает начатую атаку
            if (current != null) {
                current = null;
                pause = 8;
            }
            boss.getNavigation().stop();
            return;
        }
        if (current != null) {
            time++;
            if (Arrays.stream(current.hits()).anyMatch(hit -> hit == time)) hit(level);
            if (time >= current.duration()) {
                current = null;
                pause =  (int) ((8 + boss.getRandom().nextInt(16)) / boss.tempo());
                target = null;
            }
            return;
        }
        if (target == null || !target.isAlive() || target.isRemoved() || target.isCreative()) target = boss.randomTarget(level, 48);
        if (target == null) {
            boss.getNavigation().stop();
            return;
        }
        boss.getLookControl().setLookAt(target, 30, 30);
        if (pause > 0) pause--;
        double distance = boss.distanceTo(target);
        if (distance > 3) {
            if (boss.tickCount % 10 == 0) boss.getNavigation().moveTo(target, 1.0);
        } else {
            boss.getNavigation().stop();
            boss.faceTarget(target);
        }
        if (pause == 0) {
            List<Attack> fit = ATTACKS.stream()
                    .filter(a -> a != last && distance <= a.range())
                    .toList();
            if (!fit.isEmpty()) {
                current = fit.get(boss.getRandom().nextInt(fit.size()));
                last = current;
                time = 0;
                boss.getNavigation().stop();
                boss.faceTarget(target);
                boss.triggerAnim("action", current.name());
            }
        }
    }

    private void hit(ServerLevel level) {
        for (ServerPlayer p : boss.nearbyPlayers(level, current.range())) {
            if (!p.isCreative() && boss.isInArc(p, current.arc())) {
                boss.strike(level, p, current.damage());
            }
        }
        boss.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
    }
}
