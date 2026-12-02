package com.tero.teromod;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Buffs of the enderite armor (on top of the higher defense and durability):
 * <ul>
 *   <li>helmet: Night Vision;</li>
 *   <li>chestplate: 25% chance that whoever hits you is thrown a few blocks away by an ender blink;</li>
 *   <li>leggings: Speed I;</li>
 *   <li>boots: no damage from ender pearls, no fall damage;</li>
 *   <li>full set: Jump Boost I, and thrown ender pearls are not used up.</li>
 * </ul>
 */
@EventBusSubscriber(modid = TeroMod.MODID)
public class EnderiteArmorHandler {
    private static final float REPEL_CHANCE = 0.25F;
    private static final Map<ServerPlayer, Integer> PEARL_REFUNDS = new WeakHashMap<>();

    private static boolean wears(LivingEntity entity, EquipmentSlot slot, Item item) {
        return entity.getItemBySlot(slot).is(item);
    }

    private static boolean fullSet(LivingEntity e) {
        return wears(e, EquipmentSlot.HEAD, ModItems.ENDERITE_HELMET.get())
                && wears(e, EquipmentSlot.CHEST, ModItems.ENDERITE_CHESTPLATE.get())
                && wears(e, EquipmentSlot.LEGS, ModItems.ENDERITE_LEGGINGS.get())
                && wears(e, EquipmentSlot.FEET, ModItems.ENDERITE_BOOTS.get());
    }

    /** Queue the refund until after EnderpearlItem.use has consumed its input stack. */
    @SubscribeEvent
    public static void onPearlThrown(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel) || event.loadedFromDisk()
                || !(event.getEntity() instanceof ThrownEnderpearl pearl)
                || !(pearl.getOwner() instanceof ServerPlayer player)
                || player.hasInfiniteMaterials() || !fullSet(player)) {
            return;
        }
        PEARL_REFUNDS.merge(player, 1, Integer::sum);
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
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Integer refundCount = PEARL_REFUNDS.remove(serverPlayer);
        if (refundCount != null) {
            ItemStack pearls = new ItemStack(Items.ENDER_PEARL, refundCount);
            if (!serverPlayer.getInventory().add(pearls)) {
                serverPlayer.spawnAtLocation(serverLevel, pearls);
            }
        }
        if (player.tickCount % 20 != 0) {
            return;
        }
        if (wears(player, EquipmentSlot.HEAD, ModItems.ENDERITE_HELMET.get())) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false, false));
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
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == entity
                || !(attacker.level() instanceof ServerLevel level)
                || !wears(entity, EquipmentSlot.CHEST, ModItems.ENDERITE_CHESTPLATE.get())
                || entity.getRandom().nextFloat() >= REPEL_CHANCE) {
            return;
        }
        double ox = attacker.getX(), oy = attacker.getY(), oz = attacker.getZ();
        for (int i = 0; i < 8; i++) {
            double angle = attacker.getRandom().nextDouble() * Math.PI * 2;
            double dist = 3 + attacker.getRandom().nextDouble() * 3;
            if (attacker.randomTeleport(ox + Math.cos(angle) * dist, oy, oz + Math.sin(angle) * dist, true, state -> true)) {
                level.sendParticles(ParticleTypes.PORTAL, ox, oy + 1, oz, 24, 0.3, 0.6, 0.3, 0.3);
                level.playSound(null, ox, oy, oz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.0F);
                return;
            }
        }
    }
}
