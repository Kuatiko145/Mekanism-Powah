package com.factoryage.powahchargingfactory;

import mekanism.common.upgrade.IUpgradeData;
import net.minecraft.nbt.CompoundTag;

/**
 * Self-contained snapshot used when a factory is upgraded in place by a
 * Mekanism or Mekanism Extras tier installer. The tag is a full copy of the
 * old block entity's saved state, so upgrades, energy, inventories, config,
 * redstone settings and in-progress work all survive the block swap.
 */
public record FactoryUpgradeData(CompoundTag tag) implements IUpgradeData {
    public FactoryUpgradeData {
        tag = tag.copy();
    }
}
