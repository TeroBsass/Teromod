package com.tero.teromod.nethen;

import com.tero.teromod.ModPayloads;
import com.tero.teromod.TeroMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Ролик, реплики после него и бой. Всё это время босса нельзя ни бить, ни выбрать. */
@EventBusSubscriber(modid = TeroMod.MODID)
public final class BossStory {
    private static final int LINE_TICKS = 90;    // 4,5 с на реплику
    private static final int TIMEOUT = 20 * 120; // страховка, если клиент не ответил

    private static final class Session {
        final BossDialogue dialogue;
        final Set<UUID> viewers = new HashSet<>();
        final Set<UUID> watching = new HashSet<>(); // у кого ролик ещё идёт
        int age;
        int fightIn = -1;
        Session(Nethen boss) { this.dialogue = new BossDialogue(boss); }
    }

    private static final Map<Nethen, Session> SESSIONS = new HashMap<>();

    static boolean busy(Nethen boss) {
        return SESSIONS.containsKey(boss);
    }

    static void start(ServerLevel level, Nethen boss, List<ServerPlayer> players) {
        Session session = new Session(boss);
        for (ServerPlayer player : players) {
            session.viewers.add(player.getUUID());
            session.watching.add(player.getUUID());
            PacketDistributor.sendToPlayer(player, new ModPayloads.Cutscene(boss.getId(), 0));
        }
        SESSIONS.put(boss, session);
    }

    /** 2 - у этого игрока ролик закончился. */
    public static void choose(Nethen boss, ServerPlayer player, int choice) {
        Session session = SESSIONS.get(boss);
        if (choice == 2 && session != null) session.watching.remove(player.getUUID());
    }

    private static boolean watching(Object entity) {
        return entity instanceof ServerPlayer player
                && SESSIONS.values().stream().anyMatch(s -> s.watching.contains(player.getUUID()));
    }

    /** Пока идёт ролик, зритель не получает урон и сам никого не ранит. */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (watching(event.getEntity()) || watching(event.getSource().getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        Iterator<Map.Entry<Nethen, Session>> iterator = SESSIONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Nethen, Session> entry = iterator.next();
            Nethen boss = entry.getKey();
            Session session = entry.getValue();
            if (boss.isRemoved() || boss.getState() != BossState.IDLE
                    || !(boss.level() instanceof ServerLevel level)) {
                iterator.remove();
                continue;
            }
            List<ServerPlayer> viewers = level.players().stream()
                    .filter(p -> session.viewers.contains(p.getUUID()) && p.isAlive())
                    .toList();
            if (viewers.isEmpty()) { // все вышли из игры или из мира
                iterator.remove();
                continue;
            }
            if (session.fightIn < 0) {
                session.watching.removeIf(id -> viewers.stream().noneMatch(p -> p.getUUID().equals(id)));
                if (session.watching.isEmpty() || ++session.age > TIMEOUT) {
                    session.watching.clear();
                    session.fightIn = LINE_TICKS * 2;
                    session.dialogue.say(level, BossLine.STORY_1, 0);
                    session.dialogue.say(level, BossLine.STORY_2, LINE_TICKS);
                }
                continue;
            }
            session.dialogue.tick(level);
            if (--session.fightIn <= 0) {
                iterator.remove();
                boss.storyFight(level, viewers);
            }
        }
    }

    private BossStory() {
    }
}
