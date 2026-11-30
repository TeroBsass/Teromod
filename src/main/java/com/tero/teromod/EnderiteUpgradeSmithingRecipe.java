package com.tero.teromod;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleSmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;

/**
 * Smithing table: Netherite Upgrade Template (vanilla) + a netherite-diamond armor piece (Advanced Netherite, tag
 * teromod:enderite_upgrade_bases) + Enderite Ingot = the matching enderite piece. Everything that was on the
 * old piece (trim, enchantments, name, damage) is kept. If the piece has elytra wings the result keeps the
 * glider and gets the enderite wings model.
 */
public class EnderiteUpgradeSmithingRecipe extends SimpleSmithingRecipe {
    public static final MapCodec<EnderiteUpgradeSmithingRecipe> MAP_CODEC =
            MapCodec.unit(EnderiteUpgradeSmithingRecipe::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, EnderiteUpgradeSmithingRecipe> STREAM_CODEC =
            StreamCodec.of((buf, recipe) -> {
            }, buf -> new EnderiteUpgradeSmithingRecipe());
    public static final RecipeSerializer<EnderiteUpgradeSmithingRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private static final TagKey<Item> BASES = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(TeroMod.MODID, "enderite_upgrade_bases"));

    private Optional<Ingredient> template;
    private Ingredient base;
    private Optional<Ingredient> addition;

    public EnderiteUpgradeSmithingRecipe() {
        super(new Recipe.CommonInfo(false));
    }

    private void init() {
        if (template == null) {
            base = Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(BASES));
            addition = Optional.of(Ingredient.of(ModItems.ENDERITE_INGOT.get()));
            template = Optional.of(Ingredient.of(net.minecraft.world.item.Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        }
    }

    private static Item resultFor(ItemStack base) {
        Equippable equippable = base.get(DataComponents.EQUIPPABLE);
        if (equippable == null) {
            return null;
        }
        EquipmentSlot slot = equippable.slot();
        return switch (slot) {
            case HEAD -> ModItems.ENDERITE_HELMET.get();
            case CHEST -> ModItems.ENDERITE_CHESTPLATE.get();
            case LEGS -> ModItems.ENDERITE_LEGGINGS.get();
            case FEET -> ModItems.ENDERITE_BOOTS.get();
            default -> null;
        };
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return super.matches(input, level) && resultFor(input.base()) != null;
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input) {
        ItemStack old = input.base();
        Item item = resultFor(old);
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = new ItemStack(item);
        // keep trim, enchantments, name, damage... (the component patch of the old piece)
        result.applyComponents(old.getComponentsPatch());
        // the old piece's patch may have carried its own model/equipment: put the enderite ones back
        result.set(DataComponents.EQUIPPABLE, item.components().get(DataComponents.EQUIPPABLE));
        result.set(DataComponents.MAX_DAMAGE, item.components().get(DataComponents.MAX_DAMAGE));
        if (old.has(DataComponents.GLIDER)) {
            result.set(DataComponents.GLIDER, old.get(DataComponents.GLIDER));
            Equippable own = item.components().get(DataComponents.EQUIPPABLE);
            if (own != null) {
                result.set(DataComponents.EQUIPPABLE, Equippable.builder(own.slot())
                        .setEquipSound(own.equipSound())
                        .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID,
                                Identifier.fromNamespaceAndPath(TeroMod.MODID, "teromod_enderite_elytra")))
                        .build());
            }
        }
        return result;
    }

    @Override
    public RecipeSerializer<EnderiteUpgradeSmithingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public Optional<Ingredient> templateIngredient() {
        init();
        return template;
    }

    @Override
    public Ingredient baseIngredient() {
        init();
        return base;
    }

    @Override
    public Optional<Ingredient> additionIngredient() {
        init();
        return addition;
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        init();
        return PlacementInfo.createFromOptionals(List.of(template, Optional.of(base), addition));
    }

    @Override
    public List<RecipeDisplay> display() {
        init();
        return List.of(new SmithingRecipeDisplay(
                Ingredient.optionalIngredientToDisplay(template),
                base.display(),
                Ingredient.optionalIngredientToDisplay(addition),
                new SlotDisplay.ItemSlotDisplay(ModItems.ENDERITE_CHESTPLATE.get()),
                new SlotDisplay.ItemSlotDisplay(net.minecraft.world.item.Items.SMITHING_TABLE)));
    }
}
