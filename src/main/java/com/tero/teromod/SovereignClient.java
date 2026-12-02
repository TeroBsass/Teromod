package com.tero.teromod;

import com.tero.teromod.boss.SovereignLayer;
import com.tero.teromod.boss.SovereignModel;
import com.tero.teromod.boss.SovereignRenderer;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = TeroMod.MODID, value = Dist.CLIENT)
public class SovereignClient {
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SovereignModel.LAYER, SovereignLayer::create);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.ABYSSAL_SOVEREIGN.get(), SovereignRenderer::new);
    }
}
