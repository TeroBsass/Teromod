package com.tero.teromod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.common.data.SoundDefinition;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TeroMod.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TeroMod.MODID);

    //PLAYER DETECTOR RAIL
    public static final DeferredBlock<PlayerDetectorRailBlock> PLAYER_DETECTOR_RAIL =
            BLOCKS.register("player_detector_rail", id -> new PlayerDetectorRailBlock(
                    BlockBehaviour.Properties.of()
                            .noCollision()
                            .strength(0.7F)
                            .sound(SoundType.METAL)
                            .setId(ResourceKey.create(Registries.BLOCK, id))));

    public static final DeferredItem<BlockItem> PLAYER_DETECTOR_RAIL_ITEM =
            ITEMS.registerSimpleBlockItem(PLAYER_DETECTOR_RAIL);


    // POWERED RAILS WITH HIGHER SPEED LEVELS (level 1 is the vanilla powered rail)
    public static final DeferredBlock<BoostedPoweredRailBlock> POWERED_RAIL_FAST =
            BLOCKS.register("powered_rail_fast", id -> new BoostedPoweredRailBlock(2,
                    BlockBehaviour.Properties.of()
                            .noCollision()
                            .strength(0.7F)
                            .sound(SoundType.METAL)
                            .setId(ResourceKey.create(Registries.BLOCK, id))));
    public static final DeferredItem<BlockItem> POWERED_RAIL_FAST_ITEM =
            ITEMS.registerSimpleBlockItem(POWERED_RAIL_FAST);

    public static final DeferredBlock<BoostedPoweredRailBlock> POWERED_RAIL_TURBO =
            BLOCKS.register("powered_rail_turbo", id -> new BoostedPoweredRailBlock(3,
                    BlockBehaviour.Properties.of()
                            .noCollision()
                            .strength(0.7F)
                            .sound(SoundType.METAL)
                            .setId(ResourceKey.create(Registries.BLOCK, id))));
    public static final DeferredItem<BlockItem> POWERED_RAIL_TURBO_ITEM =
            ITEMS.registerSimpleBlockItem(POWERED_RAIL_TURBO);

    //RAIL_CREATOR
    public static final DeferredBlock<RailCreatorBlock> RAIL_CREATOR =
            BLOCKS.registerBlock(
                    "rail_creator",
                    RailCreatorBlock::new,
                    props -> props
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(2.5F)
                            .sound(SoundType.ANVIL)
                            .lightLevel(state -> state.getValue(RailCreatorBlock.LIT) ? 13 : 0));

    public static final DeferredItem<BlockItem> RAIL_CREATOR_ITEM = ITEMS.registerItem(
            "rail_creator", props -> new BlockItem(RAIL_CREATOR.get(), props)
    );

    // STOPPER
    public static final DeferredBlock<StopperBlock> STOPPER =
            BLOCKS.register("stopper", id -> new StopperBlock(
                    BlockBehaviour.Properties.of()
                            .noOcclusion()
                            .strength(4F)
                            .sound(SoundType.METAL)
                            .setId(ResourceKey.create(Registries.BLOCK, id))));

    public static final DeferredItem<BlockItem> STOPPER_ITEM =
            ITEMS.registerSimpleBlockItem(STOPPER);

    //ENDER DISPENSER
    public static final DeferredBlock<EnderDispenserBlock> ENDER_DISPENSER =
            BLOCKS.register("ender_dispenser", id -> new EnderDispenserBlock(
                    BlockBehaviour.Properties.of()
                            .requiresCorrectToolForDrops()
                            .strength(3.5F)
                            .sound(SoundType.STONE)
                            .setId(ResourceKey.create(Registries.BLOCK, id))
            ));

    public static final DeferredItem<BlockItem> ENDER_DISPENSER_ITEM =
            ITEMS.registerSimpleBlockItem(ENDER_DISPENSER);

    public static final DeferredBlock<BookTableBlock> BOOK_TABLE =
            BLOCKS.register("book_table", id -> new BookTableBlock(
                    BlockBehaviour.Properties.of()
                            .requiresCorrectToolForDrops()
                            .strength(2.5F)
                            .sound(SoundType.CHISELED_BOOKSHELF)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(BookTableBlock.LIT) ? 5 : 0)
                            .setId(ResourceKey.create(Registries.BLOCK, id))
            ));

    public static final DeferredItem<BlockItem> BOOK_TABLE_ITEM =
            ITEMS.registerSimpleBlockItem(BOOK_TABLE);

    // ---- abyssal temple
    public static final DeferredBlock<Block> ABYSSAL_BRICKS =
            BLOCKS.register("abyssal_bricks", id -> new Block(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .requiresCorrectToolForDrops()
                            .strength(6.0F, 1200.0F)
                            .sound(SoundType.DEEPSLATE_BRICKS)
                            .setId(ResourceKey.create(Registries.BLOCK, id))));
    public static final DeferredItem<BlockItem> ABYSSAL_BRICKS_ITEM =
            ITEMS.registerSimpleBlockItem(ABYSSAL_BRICKS);

    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> ABYSSAL_PILLAR =
            BLOCKS.register("abyssal_pillar", id -> new net.minecraft.world.level.block.RotatedPillarBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .requiresCorrectToolForDrops()
                            .strength(6.0F, 1200.0F)
                            .sound(SoundType.DEEPSLATE_BRICKS)
                            .setId(ResourceKey.create(Registries.BLOCK, id))));
    public static final DeferredItem<BlockItem> ABYSSAL_PILLAR_ITEM =
            ITEMS.registerSimpleBlockItem(ABYSSAL_PILLAR);

    public static final DeferredBlock<DragonAltarBlock> DRAGON_ALTAR =
            BLOCKS.register("dragon_altar", id -> new DragonAltarBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .requiresCorrectToolForDrops()
                            .strength(50.0F, 1200.0F)
                            .sound(SoundType.DEEPSLATE_BRICKS)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DragonAltarBlock.ACTIVE) ? 15 : 8)
                            .setId(ResourceKey.create(Registries.BLOCK, id))));
    public static final DeferredItem<BlockItem> DRAGON_ALTAR_ITEM =
            ITEMS.registerSimpleBlockItem(DRAGON_ALTAR);
}
