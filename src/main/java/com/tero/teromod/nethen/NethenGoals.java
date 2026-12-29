package com.tero.teromod.nethen;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class NethenGoals {
    // имя анимации, длина в тиках, дальность, сектор в градусах, урон, тики урона
    record Attack(String name, int duration, double range, double arc, float
    damage, int... hits) {
        boolean hitsAt(int tick) {
            for (int hit : hits) {
                if (hit == tick) return true;
            }
            return false;
        }
    }
    private static final Attack[] SWORD = {
            new Attack("iai_slash", 22, 4.0, 140, 10, 7),
            new Attack("slash_back", 18, 4.0, 140, 9, 6),
            new Attack("overhead_cut", 26, 4.5, 70, 14, 10),
            new Attack("rising_cut", 20, 4.0, 100, 10, 8),
            new Attack("spin_slash", 32, 4.0, 360, 6, 8, 12, 16),
            new Attack("kick_front", 18, 3.0, 60, 8, 8)
    };
    private static final Attack[] CLOSE = {
            new Attack("punch_jab_l", 12, 2.5, 80, 5, 4),
            new Attack("punch_hook_l", 16, 2.5, 100, 7, 6),
            new Attack("kick_spin_hook", 40, 2.5, 90, 14, 22),
            new Attack("kick_front", 18, 3.0, 60, 8, 8)
    };
    /** Фаза 1: сидит. */
    static class Sitting extends Goal {
        private final Nethen boss;
        private boolean teleport;
        private int tick = -1; // -1 = сейчас пауза
        private int pause = 40;
        Sitting(Nethen boss) {
            this.boss = boss;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }
        @Override
        public boolean canUse() {
            return boss.getBossState() == Nethen.BossState.SITTING
                    && boss.getTarget() != null &&
                    boss.getTarget().isAlive();
        }
        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
        @Override
        public void stop() {
            tick = -1;
            pause = 40;
        }
        @Override
        public void tick() {
            LivingEntity target = boss.getTarget();
            if (target == null || !(boss.level() instanceof ServerLevel
                    level)) return;
            if (tick < 0) {
                if (--pause > 0) return;
                double dist = boss.distanceTo(target);
                if (dist > 24) return;
                teleport = dist > 4 || boss.getRandom().nextFloat() < 0.3F;
                tick = 0;
                boss.faceTarget(target);
                boss.triggerAnim("action", teleport ? "sit_teleport_out" :
                        "sit_slash");
                return;
            }
            tick++;
            if (teleport) {
                if (tick == 6) {
                    boss.teleportNear(level, target);
                    boss.faceTarget(target);
                    boss.triggerAnim("action", "sit_circle_slash");
                }
                if (tick == 14) boss.hitArea(level, 3.5, 360, 8);
                if (tick >= 30) finish();
            } else {
                if (tick == 8) boss.hitArea(level, 4.0, 120, 8);
                if (tick >= 16) finish();
            }
        }
        private void finish() {
            tick = -1;
            pause = 40 + boss.getRandom().nextInt(41); // 2-4 секунды
        }
    }
    /** Фаза 2: бой стоя. */
    static class Fighting extends Goal {
        private final Nethen boss;
        private Attack attack;
        private String last = "";
        private int tick;
        private int pause;
        Fighting(Nethen boss) {
            this.boss = boss;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Flag.LOOK));
        }
        @Override
        public boolean canUse() {
            return boss.getBossState() == Nethen.BossState.FIGHTING
                    && boss.getTarget() != null &&
                    boss.getTarget().isAlive();
        }
        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
        @Override
        public void stop() {
            attack = null;
            boss.getNavigation().stop();
        }
        @Override
        public void tick() {
            LivingEntity target = boss.getTarget();
            if (target == null || !(boss.level() instanceof ServerLevel
                    level)) return;
            if (boss.isParrying()) { // во время блока не атакует
                attack = null;
                boss.getNavigation().stop();
                return;
            }
            if (attack != null) {
                tick++;
                if (attack.hitsAt(tick)) {
                    boss.hitArea(level, attack.range(), attack.arc(),
                            attack.damage());
                }
                if (tick >= attack.duration()) {
                    attack = null;
                    pause = 10 + boss.getRandom().nextInt(20);
                }
                return;
            }
            boss.getLookControl().setLookAt(target, 30, 30);
            double dist = boss.distanceTo(target);
            if (dist > 3.5) {
                boss.getNavigation().moveTo(target, 1.0);
            } else {
                boss.getNavigation().stop();
            }
            if (pause > 0) {
                pause--;
                return;
            }
            if (dist > 4.0) return;
            Attack[] pool = dist < 2.5 ? CLOSE : SWORD;
            Attack next = pool[boss.getRandom().nextInt(pool.length)];
            if (next.name().equals(last)) return; // не повторяться, выберет на следующем тике
            attack = next;
            last = next.name();
            tick = 0;
            boss.getNavigation().stop();
            boss.faceTarget(target);
            boss.triggerAnim("action", next.name());
        }
    }
}

