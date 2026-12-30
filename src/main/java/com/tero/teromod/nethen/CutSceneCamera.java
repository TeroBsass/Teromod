package com.tero.teromod.nethen;

import com.tero.teromod.TeroMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = TeroMod.MODID, value = Dist.CLIENT)
public class CutSceneCamera {
    private static int ticksLeft;

    public static void start(int id, int ticks) {
        ticksLeft = ticks;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Pre event) {
        if (ticksLeft <= 0) return;
        ticksLeft--;
        Options o = Minecraft.getInstance().options;
        for (KeyMapping key : new KeyMapping[]{o.keyUp, o.keyDown, o.keyLeft,
                o.keyRight, o.keyJump, o.keySprint}) {
            key.setDown(false);
        }
    }
}