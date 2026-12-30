package com.tero.teromod.nethen;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class Dome {
    private static final double RADIOS = 16;
    private final Nethen boss;
    private final Set<UUID> inside = new HashSet<>();
    private Vec3 center;

    Dome(Nethen boss) { this.boss = boss; }

    boolean active() { return center != null; }
    boolean isMember(Entity e) { return inside.contains(e.getUUID()); }
    void clear() { center = null; inside.clear(); }

    void start(ServerLevel level, Vec3 at, List<ServerPlayer> fighters) {
        center = at;
        inside.clear();
        int i = 0;
        for (ServerPlayer player : fighters) {
            if (!player.isAlive()) continue;
            inside.add(player.getUUID());
            double a = Math.PI * 2 * i++ / fighters.size();
            player.teleportTo(at.x + Math.cos(a) * 6, at.y + 0.5, at.z + Math.sin(a) * 6);
        }
    }

    /* false - inside is empty. */
    boolean tick(ServerLevel level) {
        boolean anyone = false;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            Vec3 off = p.position().subtract(center);
            Vec3 flat = new Vec3(off.x, 0, off.z);
            double d = flat.length();
            Vec3 dir = d < 0.1 ? new Vec3(1, 0, 0) : flat.scale(1 / d);
            if (inside.contains(p.getUUID())) {
                if (!p.isAlive()) { //dead - cant go back to sphere
                    inside.remove(p.getUUID());
                    boss.forget(p.getUUID());
                    continue;
                }
                anyone = true;
                if (d > RADIOS - 0.7 || off.y > RADIOS) {
                    Vec3 to = center.add(dir.scale(Math.min(d, RADIOS - 2)));
                    double y = off.y > RADIOS ? center.y + 1 : p.getY();
                    p.teleportTo(to.x, y, to.z);
                }
            } else if (!p.isCreative() &&  off.length() < RADIOS + 0.7) {
                Vec3 to = center.add(dir.scale(RADIOS + 3));
                p.teleportTo(to.x, p.getY(), to.z);
            }
        }
        if (boss.tickCount % 10 == 0) draw(level);
        return anyone;
    }
    private void draw(ServerLevel level) {
        for (int ring = 0; ring < 8; ring++) {
            double up = Math.PI / 2 * ring / 8;
            double r = RADIOS * Math.cos(up);
            double y = center.y + RADIOS * Math.sin(up) + 0.2;
            int points = (int) (48* Math.cos(up)) + 1;
            for (int i =0; i < points; i++) {
                double a = Math.PI * 2 * i / points;
                level.sendParticles(ParticleTypes.END_ROD, center.x + Math.cos(a) * r, y,
                        center.z + Math.sin(a) * r,
                        1, 0, 0, 0, 0);
            }
        }
    }
}
