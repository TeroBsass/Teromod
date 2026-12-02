package com.tero.teromod;

import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.ModConfigSpec;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Neo's config APIs
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue LOG_DIRT_BLOCK = BUILDER
            .comment("Whether to log the dirt block on common setup")
            .define("logDirtBlock", true);

    public static final ModConfigSpec.IntValue MAGIC_NUMBER = BUILDER
            .comment("A magic number")
            .defineInRange("magicNumber", 42, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.ConfigValue<String> MAGIC_NUMBER_INTRODUCTION = BUILDER
            .comment("What you want the introduction message to be for the magic number")
            .define("magicNumberIntroduction", "The magic number is... ");

    // a list of strings that are treated as resource locations for items
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ITEM_STRINGS = BUILDER
            .comment("A list of items to log on common setup.")
            .defineListAllowEmpty("items", List.of("minecraft:iron_ingot"), () -> "", Config::validateItemName);

    // ---- Abyssal Sovereign boss
    public static final ModConfigSpec.IntValue BOSS_HEALTH_PER_PHASE = BUILDER
            .comment("Health of EACH of the 3 phases (vanilla caps max health at 1024).")
            .defineInRange("boss.healthPerPhase", 1024, 1, 1024);
    public static final ModConfigSpec.DoubleValue BOSS_DAMAGE = BUILDER
            .comment("Base damage of one boss hit in phase 1 (x1.35 phase 2, x1.8 phase 3). Half of it ignores armor.")
            .defineInRange("boss.damage", 110.0, 1.0, 100000.0);
    public static final ModConfigSpec.DoubleValue BOSS_MAX_DAMAGE_PER_HIT = BUILDER
            .comment("The most health the boss can lose from a single hit (stops absurd enchant levels from one-shotting it).")
            .defineInRange("boss.maxDamagePerHit", 45.0, 1.0, 100000.0);
    public static final ModConfigSpec.DoubleValue BOSS_ARMOR_REDUCTION = BUILDER
            .comment("Phase 1-2 damage reduction (0..1). Weapon enchantments (Breach, Sharpness...) pierce it.")
            .defineInRange("boss.armorReduction", 0.65, 0.0, 0.99);
    public static final ModConfigSpec.DoubleValue BOSS_SHIELD_HEALTH = BUILDER
            .comment("Health of the shield the boss raises while kneeling and healing.")
            .defineInRange("boss.shieldHealth", 450.0, 1.0, 100000.0);
    public static final ModConfigSpec.DoubleValue BOSS_HEAL_PER_PULSE = BUILDER
            .comment("Health restored every half second while the healing field is up.")
            .defineInRange("boss.healPerPulse", 20.0, 0.0, 1024.0);
    public static final ModConfigSpec.BooleanValue BOSS_EFFECTS = BUILDER
            .comment("Whether boss hits apply Wither/Weakness/etc. (an enchanted chestplate protects from them).")
            .define("boss.effects", true);
    public static final ModConfigSpec.IntValue BOSS_DEBRIS_LIMIT = BUILDER
            .comment("Maximum number of temple roof blocks that fly apart when the boss enters phase 2.")
            .defineInRange("boss.debrisLimit", 2400, 0, 20000);
    public static final ModConfigSpec.IntValue BOSS_XP = BUILDER
            .comment("Experience dropped when the boss dies.")
            .defineInRange("boss.xp", 6000, 0, 1000000);

    static final ModConfigSpec SPEC = BUILDER.build();

    private static boolean validateItemName(final Object obj) {
        return obj instanceof String itemName && BuiltInRegistries.ITEM.containsKey(Identifier.parse(itemName));
    }
}
