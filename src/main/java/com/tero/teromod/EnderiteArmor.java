package com.tero.teromod;

import java.util.EnumMap;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** Armor material of the End tier (netherite-diamond armor upgraded with an enderite ingot). */
public final class EnderiteArmor {
    public static final TagKey<Item> REPAIRS = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(TeroMod.MODID, "repairs_enderite_armor"));
    public static final ResourceKey<EquipmentAsset> ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID,
            Identifier.fromNamespaceAndPath(TeroMod.MODID, "enderite"));

    // Netherite-diamond (Advanced Netherite) is 5/7/9/5, toughness 4, durability 37 -> enderite is above it.
    public static final ArmorMaterial MATERIAL = new ArmorMaterial(42, defense(), 25,
            SoundEvents.ARMOR_EQUIP_NETHERITE, 5.0F, 0.15F, REPAIRS, ASSET);

    private static EnumMap<ArmorType, Integer> defense() {
        EnumMap<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
        map.put(ArmorType.BOOTS, 6);
        map.put(ArmorType.LEGGINGS, 8);
        map.put(ArmorType.CHESTPLATE, 10);
        map.put(ArmorType.HELMET, 6);
        map.put(ArmorType.BODY, 13);
        return map;
    }

    private EnderiteArmor() {
    }
}
