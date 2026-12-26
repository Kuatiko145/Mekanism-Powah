package com.factoryage.powahchargingfactory;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * Powah Charging Factory — a Powah! Rearchitected addon for Mekanism.
 *
 * <p>Adds two nine-tier Mekanism-style factories:
 * <ul>
 *     <li>Charging Factory: runs single-input Powah energizing recipes (for
 *     example Diamond -> Niotic Crystal or Blaze Rod -> Blazing Crystal). The
 *     untiered machine keeps the Crusher-style single-line GUI; Basic and
 *     above expose 3/5/7/9/11/13/15/17 processing lines with stackable inputs
 *     and Mekanism's Auto-sort / auto-split tab.</li>
 *     <li>Charging Crafting Factory: runs multi-input Powah energizing recipes,
 *     including recipes added by KubeJS or datapacks; 4 rows x 4 columns of
 *     inputs and 4 rows x 2 columns of outputs by default (expandable with
 *     Capacity Expansion), plus an energy slot; duplicate ingredients may come
 *     from one stack; compact centred native GUI with a progress arrow and
 *     left-hand power bar. It processes 1/3/5/7/9/11/13/15/17 operations per
 *     cycle by tier (Universal..Infinite); the optional Extras Stack Upgrade
 *     further multiplies that batch by 2^level.</li>
 * </ul>
 */
@Mod(ModRegistry.MODID)
public final class PowahChargingFactoryMod {

    public PowahChargingFactoryMod(IEventBus modBus, ModContainer modContainer) {
        ModRegistry.register(modBus);
        ModCreativeTabs.register(modBus);
    }
}
