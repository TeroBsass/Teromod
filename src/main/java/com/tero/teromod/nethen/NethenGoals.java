package com.tero.teromod.nethen;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class NethenGoals {
    // имя анимации, длина в тиках, дальность, сектор в градусах, урон, тики урона
    record Attack(String name, int duration, double range, double arc, float damage, int... hits) {
        boolean hitsAt(int tick) {
            for (int hit : hits) {
                if (hit == tick) return true;
            }
            return false;
        }
    }

    private static final Attack[] SWORD = {
            new Attack("slash", 22, 4.0, 140, 10, 7),
            new Attack("slash_back", 18, 4.0, 140, 9, 6),
            new Attack("overhead_cut", 27, 4.5, 70, 14, 10),
            new Attack("rising_cut", 20, 4.0, 100, 10, 8),
            new Attack("spin_slash", 32, 4.0, 360, 6, 8, 12, 16),
            new Attack("kick_front", 20, 3.0, 60, 8, 8)
    };
    private static final Attack[] CLOSE = {
            new Attack("punch_jab_l", 13, 2.5, 80, 5, 4),
            new Attack("punch_hook_l", 18, 2.5, 100, 7, 6),
            new Attack("kick_spin_hook", 40, 2.5, 90, 14, 22),
            new Attack("kick_front", 20, 3.0, 60, 8, 8)
    };

    /** Фаза 1: сидит, не машет мечом. Телепортируется и оставляет облако разрезов. */
    static class Sitting extends Goal {
        private static final double NEAR = 6.0;          // подошли ближе: уходит и режет
        private static final int FAR_LIMIT = 200;        // 10 с вдали: сам приходит к игроку
        private static final int VISIT_TICKS = 15;       // сколько стоит рядом перед возвратом
        private static final int WARNING_TICKS = 16;     // время, чтобы выбежать из облака
        private static final int CLOUD_END = 40;
        private static final double CLOUD_RADIUS = 3.0;
        private static final float CLOUD_DAMAGE = 5.0F;  // три удара

        private final Nethen boss;
        private Vec3 cloud;
        private boolean visiting;
        private int tick;
        private int pause = 40;
        private int farTicks;

        Sitting(Nethen boss) {
            this.boss = boss;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return boss.getBossState() == Nethen.BossState.SITTING
                    && boss.getTarget() != null && boss.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            if (visiting && boss.getBossState() == Nethen.BossState.SITTING
                    && boss.level() instanceof ServerLevel level) {
                boss.returnHome(level);
            }
            cloud = null;
            visiting = false;
            farTicks = 0;
            pause = 40;
        }

        @Override
        public void tick() {
            LivingEntity target = boss.getTarget();
            if (target == null || !(boss.level() instanceof ServerLevel level)) return;
            if (cloud != null) {
                tickCloud(level);
                return;
            }
            boss.faceTarget(target);
            double dist = boss.distanceTo(target);
            if (dist > 24) {
                farTicks = 0;
                return;
            }
            farTicks = dist > NEAR ? farTicks + 1 : 0;
            if (pause > 0) {
                pause--;
                return;
            }
            if (dist <= NEAR) {
                startCloud(target);
                boss.blinkAroundHome(level);
            } else if (farTicks >= FAR_LIMIT) {
                startCloud(target);
                visiting = boss.teleportAround(level, target.position(), 3, 5);
                boss.faceTarget(target);
            }
        }

        private void startCloud(LivingEntity target) {
            cloud = target.position();
            tick = 0;
            farTicks = 0;
        }

        private void tickCloud(ServerLevel level) {
            tick++;
            if (visiting && tick == VISIT_TICKS) {
                boss.returnHome(level);
                visiting = false;
            }
            if (tick < WARNING_TICKS) {
                for (int i = 0; i < 16; i++) {
                    double angle = Math.PI * 2 * i / 16;
                    level.sendParticles(ParticleTypes.CRIT,
                            cloud.x + Math.cos(angle) * CLOUD_RADIUS, cloud.y + 0.2,
                            cloud.z + Math.sin(angle) * CLOUD_RADIUS, 1, 0, 0, 0, 0);
                }
            } else if (tick <= WARNING_TICKS + 20) {
                if (tick % 2 == 0) {
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                            cloud.x, cloud.y + 1, cloud.z, 5, 1.5, 0.8, 1.5, 0);
                }
                if ((tick - WARNING_TICKS) % 10 == 0) {
                    boss.hitCircle(level, cloud, CLOUD_RADIUS, CLOUD_DAMAGE);
                    level.playSound(null, cloud.x, cloud.y, cloud.z,
                            SoundEvents.PLAYER_ATTACK_SWEEP, boss.getSoundSource(), 1.0F, 1.2F);
                }
            }
            if (tick >= CLOUD_END) {
                cloud = null;
                pause = 60 + boss.getRandom().nextInt(41); // 3-5 секунд на атаку игрока
            }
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
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return boss.getBossState() == Nethen.BossState.FIGHTING
                    && boss.getTarget() != null && boss.getTarget().isAlive();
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
            if (target == null || !(boss.level() instanceof ServerLevel level)) return;
            if (boss.isParrying()) { // во время блока не атакует
                attack = null;
                boss.getNavigation().stop();
                return;
            }
            if (attack != null) {
                tick++;
                if (attack.hitsAt(tick)) {
                    boss.hitArea(level, attack.range(), attack.arc(), attack.damage());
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
            if (next.name().equals(last)) return; // не повторяться
            attack = next;
            last = next.name();
            tick = 0;
            boss.getNavigation().stop();
            boss.faceTarget(target);
            boss.triggerAnim("action", next.name());
        }
    }
}
