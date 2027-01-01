package com.tero.teromod.nethen;

import com.tero.teromod.TeroMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Реплики из меню и после ролика. Пока они звучат, босс сидит; потом начинается бой. */
@EventBusSubscriber(modid = TeroMod.MODID)
public final class BossStory {
    private static final int LINE_TICKS = 70; // пауза между репликами, 3,5 с

    private static final class Session {
        final BossDialogue dialogue;
        UUID listener; // кто досмотрел ролик
        int fightIn;
        Session(Nethen boss) { this.dialogue = new BossDialogue(boss); }
    }

    private static final Map<Nethen, Session> SESSIONS = new HashMap<>();

    /** 2 - ролик закончился, 3 - "кто ты?", 4 - "как победить?". */
    public static void choose(Nethen boss, ServerPlayer player, int choice) {
        if (!(boss.level() instanceof ServerLevel level) || boss.getState() != BossState.IDLE
                || boss.distanceTo(player) > 8) {
            return;
        }
        Session session = SESSIONS.computeIfAbsent(boss, Session::new);
        if (session.listener != null || session.dialogue.busy()) return;
        boss.faceTarget(player);
        if (choice == 2) {
            session.listener = player.getUUID();
            session.fightIn = LINE_TICKS * 3;
            session.dialogue.say(level, BossLine.STORY_1, 0);
            session.dialogue.say(level, BossLine.STORY_2, LINE_TICKS);
            session.dialogue.say(level, BossLine.STORY_3, LINE_TICKS * 2);
        } else if (choice == 3) {
            session.dialogue.say(level, BossLine.WHO, 0);
        } else if (choice == 4) {
            session.dialogue.say(level, BossLine.HINT, 0);
        }
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        Iterator<Map.Entry<Nethen, Session>> iterator = SESSIONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Nethen, Session> entry = iterator.next();
            Nethen boss = entry.getKey();
            Session session = entry.getValue();
            // ударили во время рассказа: бой уже идёт, остальные реплики не нужны
            if (boss.isRemoved() || boss.getState() != BossState.IDLE
                    || !(boss.level() instanceof ServerLevel level)) {
                iterator.remove();
                continue;
            }
            session.dialogue.tick(level);
            if (session.listener == null) {
                if (!session.dialogue.busy()) iterator.remove();
            } else if (--session.fightIn <= 0) {
                for (ServerPlayer p : level.players()) {
                    if (p.getUUID().equals(session.listener) && p.isAlive()) {
                        boss.menuChoice(p, 1); // бой, если игрок всё ещё рядом
                        break;
                    }
                }
                iterator.remove();
            }
        }
    }

    private BossStory() {
    }
}
