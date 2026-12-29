package com.tero.teromod.nethen;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

final class BossScaling {
    // Сколько секунд непрерывных ударов держит фаза I, II, III. Больше = сложнее
    private static final double[] PHASE_SECONDS = {20, 45, 25};
    private static final double EXTRA_PER_PLAYER = 0.25;

    static float phaseHealth(List<? extends Player> players, int phase) {
        double total = 0;
        for (Player player : players) {
            total += damagePerSecond(player);
        }
        total *= 1 + EXTRA_PER_PLAYER * Math.max(0, players.size() - 1);
        return (float) Math.max(60, total * PHASE_SECONDS[phase]);
    }

    /** Урон в секунду лучшим оружием из всего инвентаря (спрятать меч не поможет). */
    private static double damagePerSecond(Player player) {
        Holder<Enchantment> sharpness = player.level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        double best = 4.0; // даже с голыми руками
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            double[] bonus = {0, 0}; // урон, скорость
            stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
                if (modifier.operation() != AttributeModifier.Operation.ADD_VALUE) return;
                if (attribute.equals(Attributes.ATTACK_DAMAGE)) bonus[0] += modifier.amount();
                if (attribute.equals(Attributes.ATTACK_SPEED)) bonus[1] += modifier.amount();
            });
            if (bonus[0] <= 0) {
                continue;
            }
            double damage = 1 + bonus[0];
            int level = stack.getEnchantmentLevel(sharpness);
            if (level > 0) {
                damage += 0.5 * level + 0.5;
            }
            double speed = Mth.clamp(4 + bonus[1], 0.5, 2.0);
            best = Math.max(best, damage * speed);
        }
        return best;
    }

    /**
     * Какой урон нанести, чтобы ПОСЛЕ брони и Защиты у игрока ушло
     * fraction от максимального здоровья.
     */
    static float rawDamage(Player player, float fraction) {
        float wanted = player.getMaxHealth() * fraction;
        float armor = player.getArmorValue();
        float toughness = (float) player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        Holder<Enchantment> protection = player.level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION);
        int points = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            points += player.getItemBySlot(slot).getEnchantmentLevel(protection);
        }
        float protectionLeft = 1 - Math.min(20, points) / 25.0F;

        float low = 0;
        float high = 500;
        for (int i = 0; i < 30; i++) { // подбор делением пополам
            float mid = (low + high) / 2;
            float defence = Mth.clamp(armor - mid / (2 + toughness / 4), armor * 0.2F, 20.0F);
            if (mid * (1 - defence / 25) * protectionLeft < wanted) low = mid;
            else high = mid;
        }
        // Игра сама меняет урон мобов по сложности - компенсируем
        return switch (player.level().getDifficulty()) {
            case PEACEFUL -> 0;
            case EASY -> Math.max(high, (high - 1) * 2);
            case HARD -> high / 1.5F;
            default -> high;
        };
    }
}
