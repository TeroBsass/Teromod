package com.tero.teromod;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = TeroMod.MODID, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.RAIL_CREATOR.get(), RailCreatorScreen::new);
        event.register(ModMenus.ENDER_DISPENSER.get(), EnderDispenserScreen::new);
        event.register(ModMenus.BOOK_TABLE.get(), BookTableScreen::new);
        event.register(ModMenus.DRAGON_ALTAR.get(), DragonAltarScreen::new);
    }
}
