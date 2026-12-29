package com.tero.teromod.nethen;

import com.tero.teromod.TeroMod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = TeroMod.MODID, value = Dist.CLIENT)
public class CutSceneCamera {
    private static int entityId;
    private static int ticksLeft;

    public static void start(int id, int ticks) {
        entityId = id;
        ticksLeft = ticks;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (ticksLeft > 0) ticksLeft--;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (ticksLeft <= 0 || minecraft.level == null || minecraft.player == null) return;
        Entity boss = minecraft.level.getEntity(entityId);
        if (boss == null) return;
        Vec3 to = boss.getEyePosition().subtract(minecraft.player.getEyePosition());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        event.setYaw((float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0F);
        event.setPitch((float) -Math.toDegrees(Math.atan2(to.y, flat)));
    }
}