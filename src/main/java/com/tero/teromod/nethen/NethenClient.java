package com.tero.teromod.nethen;

import com.tero.teromod.ModEntities;
import com.tero.teromod.ModPayloads;
import com.tero.teromod.TeroMod;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = TeroMod.MODID, value = Dist.CLIENT)
public class NethenClient {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.NETHEN.get(), NethenRenderer::new);
    }

    // Что делает клиент, когда сервер прислал пакет
    @SubscribeEvent
    public static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(ModPayloads.OpenMenu.TYPE, (payload, context) ->
                Minecraft.getInstance().gui.setScreen(new BossMenuScreen(payload.entityId())));
        event.register(ModPayloads.Cutscene.TYPE, (payload, context) ->
                Minecraft.getInstance().gui.setScreen(new CutsceneScreen(payload.entityId())));
    }
}
