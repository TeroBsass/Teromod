package com.tero.teromod;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.EndermanAngerEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/**
 * The perks of the Advanced Netherite "netherite-diamond" armor that the enderite armor is upgraded from:
 * endermen, phantoms and piglins leave the wearer alone (piglins are handled by the vanilla tag
 * minecraft:piglin_safe_armor), and the pieces are fire resistant. Like in Advanced Netherite, one worn piece
 * is enough, and an enemy that was hurt by the player keeps its target.
 */
@EventBusSubscriber(modid = TeroMod.MODID)
public class EnderitePacifyHandler {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    /** True for any of the four enderite armor pieces. */
    public static boolean isEnderite(ItemStack stack) {
        return stack.is(ModItems.ENDERITE_HELMET.get())
                || stack.is(ModItems.ENDERITE_CHESTPLATE.get())
                || stack.is(ModItems.ENDERITE_LEGGINGS.get())
                || stack.is(ModItems.ENDERITE_BOOTS.get());
    }

    private static boolean wearsEnderite(Player player) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (isEnderite(player.getItemBySlot(slot))) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onEndermanAnger(EndermanAngerEvent event) {
        Player player = event.getPlayer();
        if (!player.isCreative() && wearsEnderite(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getOriginalAboutToBeSetTarget();
        LivingEntity attacker = event.getEntity();
        if (!(target instanceof Player player) || attacker.getLastHurtByMob() == target) {
            return;
        }
        if (attacker instanceof Phantom && wearsEnderite(player)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }
}
