package com.tero.teromod.nethen;

import com.tero.teromod.ModEntities;
import com.tero.teromod.TeroMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = TeroMod.MODID, value = Dist.CLIENT)
public class NethenClient {
    @SubscribeEvent
    public static void registerRenders(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.NETHEN.get(), NethenRenderer::new);
    }
}
