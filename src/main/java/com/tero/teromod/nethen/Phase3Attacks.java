package com.tero.teromod.nethen;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** III фаза: бег по кругу внутри купола, рывок к игроку и серия. */
final class Phase3Attacks {
    // длительность и тики урона должны совпадать с анимациями (20 тиков = 1 с)
    private record Attack(String name, int duration, double range, double arc,
                          float damage, boolean dash, int... hits) { }

    private static final Attack CROSS =
            new Attack("fury_cross", 40, 4.5, 200, 0.18F, true, 7, 16, 21);
    private static final Attack SPIN =
            new Attack("fury_spin", 32, 4.0, 360, 0.16F, true, 11, 18, 25);
    private static final Attack LEAP =
            new Attack("fury_leap", 30, 3.5, 360, 0.35F, false, 19);
    private static final Attack EIGHT =
            new Attack("fury_eight", 36, 4.5, 150, 0.15F, true, 8, 16, 24);
    private static final List<Attack> ATTACKS = List.of(CROSS, SPIN, LEAP, EIGHT);

    private static final double ARENA = 14.0;      // купол 16, держимся внутри
    private static final double ORBIT = 6.0;       // радиус бега вокруг игрока
    private static final double RUN_SPEED = 0.6;   // блоков за тик
    private static final double DASH_SPEED = 0.85;

    private enum Mode { RUN, DASH, ATTACK }

    static String[] animationNames() {
        return ATTACKS.stream().map(Attack::name).toArray(String[]::new);
    }

    private final Nethen boss;
    private final List<ServerPlayer> launched = new ArrayList<>();
    private Mode mode = Mode.RUN;
    private Attack current;
    private Attack last;
    private Player target;
    private int time;
    private int runTime = 20;
    private int side = 1;

    Phase3Attacks(Nethen boss) { this.boss = boss; }

    void clear() {
        launched.clear();
        mode = Mode.RUN;
        current = null;
        target = null;
        time = 0;
        runTime = 20;
    }

    void tick(ServerLevel level) {
        boss.getNavigation().stop();
        if (boss.isParrying()) { // блок прерывает рывок и серию
            if (mode != Mode.RUN) {
                mode = Mode.RUN;
                current = null;
                launched.clear();
                runTime = 8;
            }
            halt();
            return;
        }
        if (target == null || !target.isAlive() || target.isRemoved() || target.isCreative()
                || target.isSpectator()) {
            target = boss.randomTarget(level, 48);
        }
        if (target == null) {
            clear();
            halt();
            return;
        }
        switch (mode) {
            case RUN -> run(level);
            case DASH -> dash(level);
            case ATTACK -> attack(level);
        }
    }

    private void run(ServerLevel level) {
        Vec3 out = flat(boss.position().subtract(target.position()));
        if (out.lengthSqr() < 0.01) out = new Vec3(1, 0, 0);
        double distance = out.length();
        Vec3 radial = out.normalize();
        Vec3 along = new Vec3(-radial.z * side, 0, radial.x * side);
        Vec3 direction = along.add(radial.scale((ORBIT - distance) * 0.3)).normalize();
        if (boss.horizontalCollision || outside(boss.position().add(direction.scale(2)))) {
            side = -side;
            direction = flat(boss.home().subtract(boss.position())).normalize()
                    .add(along.scale(-0.5)).normalize();
        }
        move(direction, RUN_SPEED);
        if (boss.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.POOF, boss.getX(), boss.getY() + 0.2, boss.getZ(),
                    3, 0.2, 0.1, 0.2, 0.01);
        }
        if (--runTime <= 0) {
            List<Attack> fit = ATTACKS.stream().filter(a -> a != last).toList();
            current = fit.get(boss.getRandom().nextInt(fit.size()));
            last = current;
            time = 0;
            if (current.dash()) mode = Mode.DASH;
            else begin();
        }
    }

    private void dash(ServerLevel level) {
        Vec3 to = flat(target.position().subtract(boss.position()));
        if (to.length() <= 2.8 || ++time > 24) {
            begin();
            return;
        }
        move(to.normalize(), Math.min(DASH_SPEED, to.length() - 2.0));
        level.sendParticles(ParticleTypes.CRIT, boss.getX(), boss.getY() + 1.5, boss.getZ(),
                4, 0.3, 0.5, 0.3, 0);
    }

    private void begin() {
        mode = Mode.ATTACK;
        time = 0;
        launched.clear();
        halt();
        boss.faceTarget(target);
        boss.triggerAnim("action", current.name());
    }

    private void attack(ServerLevel level) {
        time++;
        // перед ударом доворачивается, после последнего уже нет
        if (time < current.hits()[0]) boss.faceTarget(target);
        Vec3 to = flat(target.position().subtract(boss.position()));

        if (current == LEAP) {
            if (time == 6) { // прыжок: около 13 тиков в воздухе
                Vec3 jump = to.scale(1.0 / 13);
                if (jump.length() > 0.9) jump = jump.normalize().scale(0.9);
                boss.setDeltaMovement(jump.x, 0.55, jump.z);
            } else if (time > 6 && time < current.hits()[0]) {
                Vec3 v = boss.getDeltaMovement();
                double speed = Math.min(0.9, to.length() / Math.max(1, current.hits()[0] - time));
                Vec3 h = to.lengthSqr() < 1 ? Vec3.ZERO : to.normalize().scale(speed);
                if (outside(boss.position().add(h))) h = Vec3.ZERO;
                boss.setDeltaMovement(h.x, v.y, h.z);
            } else {
                halt();
            }
        } else if (current == CROSS && (time == 16 || time == 21) && !launched.isEmpty()) {
            boss.setDeltaMovement(0, 0.2, 0); // зависает рядом с подброшенным
            for (ServerPlayer p : launched) push(p, 0.2);
        } else if (current != CROSS && to.length() > 2.0
                && time < current.hits()[current.hits().length - 1]) {
            move(to.normalize(), 0.22); // серия наступает на игрока
        } else {
            halt();
        }

        if (Arrays.stream(current.hits()).anyMatch(hit -> hit == time)) hit(level);

        if (time >= current.duration()) {
            current = null;
            launched.clear();
            mode = Mode.RUN;
            runTime = (int) ((16 + boss.getRandom().nextInt(16)) / boss.tempo()) + 6;
            side = boss.getRandom().nextBoolean() ? 1 : -1;
            target = null;
        }
    }

    private void hit(ServerLevel level) {
        boolean opener = current == CROSS && time == current.hits()[0];
        for (ServerPlayer p : boss.nearbyPlayers(level, current.range())) {
            if (p.isCreative() || !boss.isInArc(p, current.arc())) continue;
            if (boss.strike(level, p, current.damage()) && opener) {
                launched.add(p);
                push(p, 0.9);
            }
        }
        if (opener && !launched.isEmpty()) boss.setDeltaMovement(0, 0.9, 0);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, boss.getX(), boss.getY() + 1.5, boss.getZ(),
                current == LEAP ? 20 : 6, current.range() / 2, 0.5, current.range() / 2, 0);
        boss.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.9F);
    }

    private static void push(ServerPlayer p, double up) {
        p.setDeltaMovement(0, up, 0);
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
    }

    private void move(Vec3 direction, double speed) {
        Vec3 step = direction.scale(speed);
        if (outside(boss.position().add(step)) && !outside(boss.position())) step = Vec3.ZERO;
        boss.setDeltaMovement(step.x, boss.getDeltaMovement().y, step.z);
        boss.turn((float) Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90.0F);
    }

    private void halt() {
        boss.setDeltaMovement(0, boss.getDeltaMovement().y, 0);
    }

    private boolean outside(Vec3 pos) {
        return flat(pos.subtract(boss.home())).length() > ARENA;
    }

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }
}
