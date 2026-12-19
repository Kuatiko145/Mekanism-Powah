package com.factoryage.powahchargingfactory;

import com.jerry.mekextras.api.ExtraUpgrade;
import com.jerry.mekextras.api.mixin.IMixinMachineEnergyContainer;
import com.jerry.mekextras.common.block.attribute.ExtraAttributeTier;
import com.jerry.mekextras.common.block.attribute.ExtraAttributeUpgradeSupport;
import com.jerry.mekextras.common.block.attribute.ExtraAttributeUpgradeable;
import com.jerry.mekextras.common.tier.ExtraFactoryTier;
import java.util.LinkedHashSet;
import java.util.function.Supplier;
import mekanism.api.Upgrade;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.registration.impl.BlockRegistryObject;
import net.minecraft.network.chat.TextColor;

/**
 * Optional Mekanism Extras integration. This class is only class-loaded when
 * {@code mekanism_extras} is installed (see {@link ModUpgrades#initOptional()}),
 * so the mod still loads and runs with only Powah + Mekanism.
 */
final class ExtrasCompat {

    private ExtrasCompat() {
    }

    /** Copy Extras' upgrade constants into {@link ModUpgrades} during optional init. */
    static void initUpgradeConstants() {
        ModUpgrades.STACK = ExtraUpgrade.STACK;
        ModUpgrades.CREATIVE = ExtraUpgrade.CREATIVE;
    }

    /** Extras' base machine upgrade set (the full set used before 1.5.0). */
    static LinkedHashSet<Upgrade> baseSupportedUpgrades() {
        return new LinkedHashSet<>(ExtraAttributeUpgradeSupport.EXTRA_MACHINE_UPGRADES.supportedUpgrades());
    }

    private static ExtraFactoryTier extraFactoryTier(ChargingMachineTier tier) {
        return switch (tier) {
            case ABSOLUTE -> ExtraFactoryTier.ABSOLUTE;
            case SUPREME -> ExtraFactoryTier.SUPREME;
            case COSMIC -> ExtraFactoryTier.COSMIC;
            case INFINITE -> ExtraFactoryTier.INFINITE;
            default -> throw new IllegalArgumentException("Not an Extras tier: " + tier);
        };
    }

    /** Item name colour previously supplied by {@code ExtraFactoryTier#getAdvanceTier()#getColor()}. */
    static TextColor extraTierColor(ChargingMachineTier tier) {
        return extraFactoryTier(tier).getAdvanceTier().getColor();
    }

    /** Ultimate -> Absolute installer attribute, only when Extras' Absolute installer exists. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void addUltimateToAbsolute(Machine type, Supplier<BlockRegistryObject<?, ?>> absoluteBlock) {
        type.add(new ExtraAttributeUpgradeable(absoluteBlock));
    }

    /**
     * Absolute..Infinite tier attributes: Extras' tier attribute plus an Extras
     * upgradeable to the next extras tier (null for Infinite). Without Extras
     * these tiers are not registered at all.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void addExtraTierAttributes(Machine type, ChargingMachineTier tier,
                                       Supplier<BlockRegistryObject<?, ?>> nextBlock) {
        type.add(new ExtraAttributeTier(extraFactoryTier(tier)));
        if (nextBlock != null) {
            type.add(new ExtraAttributeUpgradeable(nextBlock));
        }
    }

    /** Extras' Creative upgrade updates the energy container through its own mixin helper. */
    static void recalculateCreativeEnergy(MachineEnergyContainer<?> container, Upgrade upgrade) {
        if (container instanceof IMixinMachineEnergyContainer extrasEnergy) {
            extrasEnergy.mekanism_Extras$extraRecalculateUpgrades(upgrade);
        }
    }
}
