package com.factoryage.powahchargingfactory.client;

import com.factoryage.powahchargingfactory.ModRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = ModRegistry.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEvents {

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModRegistry.CHARGING_MENU.get(), UniversalChargingScreen::new);
        event.register(ModRegistry.CRAFTING_MENU.get(), ChargingFactoryScreen::new);
        ModRegistry.CHARGING_MULTI_MENUS.values().forEach(menu ->
                event.register(menu.get(), MultiLineChargingScreen::new));
    }
}
