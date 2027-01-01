package com.tero.teromod.nethen;

import com.tero.teromod.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

final class BossDialogue {
    private static final class Queued {
        final BossLine line;
        int delay;
        Queued(BossLine line, int delay) { this.line = line; this.delay = delay; }
    }

    private final Nethen boss;
    private final List<Queued> queue = new ArrayList<>();

    BossDialogue(Nethen boss) { this.boss = boss; }

    void say(ServerLevel level, BossLine line, int delay) {
        // вместо этих двух реплик теперь идёт ролик
        if (line == BossLine.TALK_1 || line == BossLine.TALK_2) return;
        if (delay <= 0) send(level, line);
        else queue.add(new Queued(line, delay));
    }

    boolean busy() { return !queue.isEmpty(); }

    void clear() { queue.clear(); }

    void tick(ServerLevel level) {
        for (Queued q : queue) {
            if (--q.delay == 0) send(level, q.line);
        }
        queue.removeIf(q -> q.delay <= 0);
    }

    private void send(ServerLevel level, BossLine line) {
        boolean plural = boss.speaksPlural(level);
        String key = "dialog.nethen." + line.id + (plural ? ".plural" : "");
        Component message = Component.literal("<")
                .append(boss.getDisplayName())
                .append("> ")
                .append(Component.translatable(key));
        for (ServerPlayer player : boss.nearbyPlayers(level, 32)) {
            player.sendSystemMessage(message);
        }
        level.playSound(null, boss.getX(), boss.getY(), boss.getZ(),
                (plural ? ModSounds.PLURAL : ModSounds.SINGLE).get(line).get(),
                boss.getSoundSource(), 1.0F, 1.0F);
    }
}
