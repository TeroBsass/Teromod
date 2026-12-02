package com.tero.teromod;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Makes a chestplate that was upgraded with elytra recognisable: a small wings badge in the corner of its
 * icon and an extra line in the tooltip. Nothing about the item itself changes, so the icon, the trim and
 * the dye stay exactly as they were.
 *
 * Armor that has a "hold Shift" list (the enderite armor of this mod and the Advanced Netherite armor) gets
 * the "Has Elytra" line inside that list; other armor shows it all the time.
 */
@EventBusSubscriber(modid = TeroMod.MODID, value = Dist.CLIENT)
public class ElytraChestplateClient {
    private static final Identifier BADGE = Identifier.fromNamespaceAndPath(TeroMod.MODID, "textures/gui/elytra_badge.png");
    private static final int BADGE_SIZE = 8;

    /** A chestplate (or other chest piece) that glides, but is not the elytra item itself. */
    private static boolean hasElytra(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(Items.ELYTRA) && stack.has(DataComponents.GLIDER);
    }

    private static boolean isAdvancedNetherite(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("advancednetherite");
    }

    @SubscribeEvent
    public static void registerDecorations(RegisterItemDecorationsEvent event) {
        IItemDecorator badge = (graphics, font, stack, x, y) -> {
            if (!hasElytra(stack)) {
                return false;
            }
            // Top right corner of the 16x16 slot icon.
            graphics.blit(RenderPipelines.GUI_TEXTURED, BADGE, x + 16 - BADGE_SIZE + 1, y - 1,
                    0, 0, BADGE_SIZE, BADGE_SIZE, BADGE_SIZE, BADGE_SIZE, BADGE_SIZE, BADGE_SIZE);
            return true;
        };
        // The item components are not bound yet while this event fires, so the items cannot be filtered
        // here. The decorator is registered for every item and decides per stack (hasElytra) instead.
        for (Item item : BuiltInRegistries.ITEM) {
            if (item != Items.ELYTRA) {
                event.register(item, badge);
            }
        }
    }

    private static Component elytraLine() {
        return Component.translatable("item.teromod.elytra_upgrade").withStyle(ChatFormatting.AQUA);
    }

    private static Component perk(String key) {
        return Component.translatable("tooltip.teromod." + key).withStyle(ChatFormatting.DARK_AQUA);
    }

    /** Key of the piece-specific enderite buff, or null when the stack is not an enderite piece. */
    private static String enderitePieceKey(ItemStack stack) {
        if (stack.is(ModItems.ENDERITE_HELMET.get())) {
            return "enderite_helmet";
        }
        if (stack.is(ModItems.ENDERITE_CHESTPLATE.get())) {
            return "enderite_chestplate";
        }
        if (stack.is(ModItems.ENDERITE_LEGGINGS.get())) {
            return "enderite_leggings";
        }
        if (stack.is(ModItems.ENDERITE_BOOTS.get())) {
            return "enderite_boots";
        }
        return null;
    }

    @SubscribeEvent
    public static void addTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();
        int at = Math.min(1, tooltip.size());
        boolean shift = Minecraft.getInstance().hasShiftDown();

        String piece = enderitePieceKey(stack);
        if (piece != null) {
            if (!shift) {
                tooltip.add(at, Component.translatable("tooltip.teromod.hold_shift").withStyle(ChatFormatting.GRAY));
                return;
            }
            // Everything inherited from the Advanced Netherite netherite-diamond armor...
            tooltip.add(at++, perk("pacify_endermen"));
            tooltip.add(at++, perk("pacify_piglins"));
            tooltip.add(at++, perk("pacify_phantoms"));
            tooltip.add(at++, perk("fireproof"));
            // ...the buffs of the enderite piece itself...
            tooltip.add(at++, perk(piece));
            tooltip.add(at++, perk("enderite_set"));
            // ...and the wings.
            if (hasElytra(stack)) {
                tooltip.add(at, elytraLine());
            }
            return;
        }

        if (hasElytra(stack)) {
            if (isAdvancedNetherite(stack)) {
                // Advanced Netherite shows its own "hold Shift" hint; the wings go into the list it opens.
                if (shift) {
                    tooltip.add(tooltip.size(), elytraLine());
                }
            } else {
                tooltip.add(at, elytraLine());
            }
        }
    }
}
