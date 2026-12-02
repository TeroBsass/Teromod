package com.tero.teromod;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Plain (non-block) items of the mod. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TeroMod.MODID);

    /** Smithing template for the chestplate + elytra upgrade. */
    public static final DeferredItem<Item> CREATION_TEMPLATE = ITEMS.registerItem("creation_template",
            props -> new Item(props
                    .rarity(Rarity.UNCOMMON)
                    .component(DataComponents.LORE, new ItemLore(List.of(
                            Component.translatable("item.teromod.creation_template.lore")
                                    .withStyle(ChatFormatting.GRAY))))));

    /** Right-click a powered rail with it to raise the rail to speed level 2. */
    public static final DeferredItem<Item> RAIL_BOOSTER = ITEMS.registerItem("rail_booster",
            props -> new Item(props.rarity(Rarity.UNCOMMON)));

    /** Right-click a powered rail with it to raise the rail to speed level 3 (the maximum). */
    public static final DeferredItem<Item> RAIL_TURBO_BOOSTER = ITEMS.registerItem("rail_turbo_booster",
            props -> new Item(props.rarity(Rarity.RARE)));

    // ---- End tier: enderite ----
    /** Placed in the dragon altar to summon the Abyssal Sovereign. */
    public static final DeferredItem<Item> ABYSSAL_SIGIL = ITEMS.registerItem("abyssal_sigil",
            props -> new Item(props
                    .rarity(Rarity.EPIC)
                    .stacksTo(1)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                    .component(DataComponents.LORE, new ItemLore(List.of(
                            Component.translatable("item.teromod.abyssal_sigil.lore")
                                    .withStyle(ChatFormatting.DARK_PURPLE))))));

    public static final DeferredItem<Item> ENDERITE_CORE = ITEMS.registerItem("enderite_core",
            props -> new Item(props.rarity(Rarity.RARE).fireResistant()));
    public static final DeferredItem<Item> ENDERITE_SHELL = ITEMS.registerItem("enderite_shell",
            props -> new Item(props.rarity(Rarity.RARE).fireResistant()));
    public static final DeferredItem<Item> ENDERITE_INGOT = ITEMS.registerItem("enderite_ingot",
            props -> new Item(props.rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<Item> ENDERITE_HELMET = armor("enderite_helmet", ArmorType.HELMET);
    public static final DeferredItem<Item> ENDERITE_CHESTPLATE = armor("enderite_chestplate", ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> ENDERITE_LEGGINGS = armor("enderite_leggings", ArmorType.LEGGINGS);
    public static final DeferredItem<Item> ENDERITE_BOOTS = armor("enderite_boots", ArmorType.BOOTS);

    private static DeferredItem<Item> armor(String name, ArmorType type) {
        return ITEMS.registerItem(name, props -> new Item(props
                .humanoidArmor(EnderiteArmor.MATERIAL, type)
                .rarity(Rarity.EPIC)
                .fireResistant()));
    }

    private ModItems() {
    }
}
