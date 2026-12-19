package com.factoryage.powahchargingfactory;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModRegistry.MODID);

    public static final Supplier<CreativeModeTab> CHARGING_FACTORY_TAB = TABS.register("charging_factory", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + ModRegistry.MODID))
                    .icon(() -> new ItemStack(ModRegistry.entry(ChargingMachineKind.CHARGING, ChargingMachineTier.UNIVERSAL).block().asItem()))
                    .displayItems((parameters, output) -> {
                        for (ChargingMachineKind kind : ChargingMachineKind.values()) {
                            for (ChargingMachineTier tier : ChargingMachineTier.values()) {
                                if (!ModRegistry.isTierRegistered(tier)) {
                                    // Extras tiers are only registered when Extras is installed.
                                    continue;
                                }
                                output.accept(ModRegistry.entry(kind, tier).block().asItem());
                            }
                        }
                        output.accept(ModRegistry.ENERGY_SAVING_UPGRADE);
                        output.accept(ModRegistry.CAPACITY_EXPANSION_UPGRADE);
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        // Trigger ModRegistry static initialization before the tab displays items.
        ModRegistry.MACHINES.size();
        TABS.register(modBus);
    }
}
