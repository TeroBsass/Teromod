package com.tero.teromod;

import com.tero.teromod.nethen.Nethen;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.tero.teromod.ModEntities.NETHEN;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(TeroMod.MODID)
public class TeroMod {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "teromod";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "teromod" namespace
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "teromod" namespace
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "teromod" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TEROMOD_TAB =
            CREATIVE_MODE_TABS.register("teromod", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.teromod"))
                    .icon(() -> ModBlocks.RAIL_CREATOR_ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModBlocks.PLAYER_DETECTOR_RAIL_ITEM);
                        output.accept(ModBlocks.RAIL_CREATOR_ITEM);
                        output.accept(ModBlocks.STOPPER_ITEM);
                        output.accept(ModBlocks.ENDER_DISPENSER_ITEM);
                        output.accept(ModBlocks.BOOK_TABLE_ITEM);
                        output.accept(ModItems.CREATION_TEMPLATE);
                        output.accept(ModItems.RAIL_BOOSTER);
                        output.accept(ModItems.RAIL_TURBO_BOOSTER);
                        output.accept(ModItems.ENDERITE_CORE);
                        output.accept(ModItems.ENDERITE_SHELL);
                        output.accept(ModItems.ENDERITE_INGOT);
                        output.accept(ModBlocks.ABYSSAL_BRICKS_ITEM);
                        output.accept(ModBlocks.ABYSSAL_PILLAR_ITEM);
                        output.accept(ModBlocks.DRAGON_ALTAR_ITEM);
                        output.accept(ModItems.ABYSSAL_SIGIL);
                        output.accept(ModItems.ENDERITE_HELMET);
                        output.accept(ModItems.ENDERITE_CHESTPLATE);
                        output.accept(ModItems.ENDERITE_LEGGINGS);
                        output.accept(ModItems.ENDERITE_BOOTS);
                        output.accept(ModBlocks.POWERED_RAIL_FAST_ITEM);
                        output.accept(ModBlocks.POWERED_RAIL_TURBO_ITEM);
                    })
                    .build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public TeroMod(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for mod-loading
        modEventBus.addListener(this::commonSetup);

        // Register the Deferred Register to the mod event bus so blocks get registered
        BLOCKS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.ITEMS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModEntities.ITEMS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModRecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        ModAttachments.ATTACHMENTS.register(modEventBus);
        modEventBus.addListener(ModPayloads::register); // пакеты меню и камеры
        // Register the Deferred Register to the mod event bus so items get registered
        ITEMS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (ExampleMod) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ModEntities.NETHEN.get(),
                Nethen.createAttributes().build()));
        modEventBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
                event.accept(ModEntities.NETHEN_SPAWN_EGG);
            }
        });
        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(ModBlocks.PLAYER_DETECTOR_RAIL_ITEM);
        }
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }
}
