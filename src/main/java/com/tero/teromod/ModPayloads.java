package com.tero.teromod;

import com.tero.teromod.nethen.BossStory;
import com.tero.teromod.nethen.Nethen;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;


public final class ModPayloads {

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> makeType(String name) {
        return new CustomPacketPayload.Type<>(
                Identifier.fromNamespaceAndPath(TeroMod.MODID, name));
    }

    /** Сервер -> клиент: открыть меню. */
    public record OpenMenu(int entityId) implements CustomPacketPayload {
        public static final Type<OpenMenu> TYPE = makeType("open_menu");
        public static final StreamCodec<ByteBuf, OpenMenu> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, OpenMenu::entityId, OpenMenu::new);
        @Override
        public Type<OpenMenu> type() { return TYPE; }
    }

    /** Клиент -> сервер: что выбрали. */
    public record MenuChoice(int entityId, int choice) implements CustomPacketPayload {
        public static final Type<MenuChoice> TYPE = makeType("menu_choice");
        public static final StreamCodec<ByteBuf, MenuChoice> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, MenuChoice::entityId,
                ByteBufCodecs.VAR_INT, MenuChoice::choice, MenuChoice::new);
        @Override
        public Type<MenuChoice> type() { return TYPE; }
    }

    /** Сервер -> клиент: ticks тиков смотреть на босса. */
    public record Cutscene(int entityId, int ticks) implements CustomPacketPayload {
        public static final Type<Cutscene> TYPE = makeType("cutscene");
        public static final StreamCodec<ByteBuf, Cutscene> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Cutscene::entityId,
                ByteBufCodecs.VAR_INT, Cutscene::ticks, Cutscene::new);
        @Override
        public Type<Cutscene> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(OpenMenu.TYPE, OpenMenu.CODEC);
        registrar.playToClient(Cutscene.TYPE, Cutscene.CODEC);
        registrar.playToServer(MenuChoice.TYPE, MenuChoice.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player
                    && player.level().getEntity(payload.entityId()) instanceof Nethen boss) {
                if (payload.choice() >= 2) {
                    BossStory.choose(boss, player, payload.choice());
                } else {
                    boss.menuChoice(player, payload.choice());
                }
            }
        });
    }
}
