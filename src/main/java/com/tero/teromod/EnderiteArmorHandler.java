package com.tero.teromod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.EndermanAngerEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Buffs of the enderite armor:
 * <ul>
 *   <li>helmet: Endermen never get angry when you look at them;</li>
 *   <li>chestplate: 12% chance to dodge a hit by teleporting a few blocks away;</li>
 *   <li>leggings: Speed I;</li>
 *   <li>boots: no damage from ender pearls, no fall damage;</li>
 *   <li>full set: Jump Boost I.</li>
 * </ul>
 */
@EventBusSubscriber(modid = TeroMod.MODID)
public class EnderiteArmorHandler {
    private static final float DODGE_CHANCE = 0.12F;

    private static boolean wears(LivingEntity entity, EquipmentSlot slot, Item item) {
        return entity.getItemBySlot(slot).is(item);
    }

    private static boolean fullSet(LivingEntity e) {
        return wears(e, EquipmentSlot.HEAD, ModItems.ENDERITE_HELMET.get())
                && wears(e, EquipmentSlot.CHEST, ModItems.ENDERITE_CHESTPLATE.get())
                && wears(e, EquipmentSlot.LEGS, ModItems.ENDERITE_LEGGINGS.get())
                && wears(e, EquipmentSlot.FEET, ModItems.ENDERITE_BOOTS.get());
    }

    @SubscribeEvent
    public static void onEndermanAnger(EndermanAngerEvent event) {
        if (wears(event.getPlayer(), EquipmentSlot.HEAD, ModItems.ENDERITE_HELMET.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPearl(EntityTeleportEvent.EnderPearl event) {
        if (wears(event.getPlayer(), EquipmentSlot.FEET, ModItems.ENDERITE_BOOTS.get())) {
            event.setAttackDamage(0.0F);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (wears(event.getEntity(), EquipmentSlot.FEET, ModItems.ENDERITE_BOOTS.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        if (wears(player, EquipmentSlot.LEGS, ModItems.ENDERITE_LEGGINGS.get())) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, true, false, false));
        }
        if (fullSet(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 60, 0, true, false, false));
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !wears(entity, EquipmentSlot.CHEST, ModItems.ENDERITE_CHESTPLATE.get())
                || entity.getRandom().nextFloat() >= DODGE_CHANCE) {
            return;
        }
        double ox = entity.getX(), oy = entity.getY(), oz = entity.getZ();
        for (int i = 0; i < 8; i++) {
            double x = ox + (entity.getRandom().nextDouble() - 0.5) * 12;
            double y = oy + entity.getRandom().nextInt(5) - 2;
            double z = oz + (entity.getRandom().nextDouble() - 0.5) * 12;
            if (entity.randomTeleport(x, y, z, true)) {
                event.setCanceled(true);
                level.sendParticles(ParticleTypes.PORTAL, ox, oy + 1, oz, 24, 0.3, 0.6, 0.3, 0.3);
                level.playSound(null, ox, oy, oz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                return;
            }
        }
    }
}
