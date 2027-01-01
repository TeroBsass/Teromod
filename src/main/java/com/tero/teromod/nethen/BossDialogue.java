package com.tero.teromod.nethen;

import com.tero.teromod.TeroMod;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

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
            voice(player, line.id + (plural ? ".plural" : ""));
        }
    }

    /** Каждому свой голос: русский язык игры - русская озвучка, любой другой - английская. */
    private void voice(ServerPlayer player, String line) {
        boolean russian = player.clientInformation().language().startsWith("ru");
        SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(
                TeroMod.MODID, (russian ? "dialog." : "dialog_en.") + line));
        player.connection.send(new ClientboundSoundPacket(Holder.direct(sound), boss.getSoundSource(),
                boss.getX(), boss.getY(), boss.getZ(), 1.0F, 1.0F, boss.getRandom().nextLong()));
    }
}
