package com.factoryage.powahchargingfactory;

import com.jerry.mekextras.api.ExtraUpgrade;
import com.jerry.mekextras.common.block.attribute.ExtraAttributeTier;
import com.jerry.mekextras.common.block.attribute.ExtraAttributeUpgradeSupport;
import com.jerry.mekextras.common.block.attribute.ExtraAttributeUpgradeable;
import com.jerry.mekextras.common.tier.ExtraFactoryTier;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.function.Supplier;
import mekanism.api.Upgrade;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.network.chat.TextColor;

/**
 * Optional Mekanism Extras integration. This class is only class-loaded when
 * {@code mekanism_extras} is installed (see {@link ModUpgrades#initOptional()}),
 * so the mod still loads and runs with only Powah + Mekanism.
 */
final class ExtrasCompat {

    private static final MethodHandle EXTRA_RECALC_HANDLE = resolveExtraRecalculateUpgrades();

    private ExtrasCompat() {
    }

    private static MethodHandle resolveExtraRecalculateUpgrades() {
        // Mekanism Extras mixes IMixinMachineEnergyContainer into MachineEnergyContainer,
        // and renamed the mixin-prefixed method between versions:
        //   1.4.1 -> mekanism_Extras$extraRecalculateUpgrades(Upgrade)
        //   1.4.2 -> mekextras$extraRecalculateUpgrades(Upgrade)
        // Resolve once dynamically so both versions (and any future prefix change) work.
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        for (String name : new String[]{"mekextras$extraRecalculateUpgrades", "mekanism_Extras$extraRecalculateUpgrades"}) {
            try {
                return lookup.findVirtual(MachineEnergyContainer.class, name,
                        MethodType.methodType(void.class, Upgrade.class));
            } catch (ReflectiveOperationException ignored) {
                // Try the next candidate name.
            }
        }
        for (Method method : MachineEnergyContainer.class.getMethods()) {
            if (method.getParameterCount() == 1
                    && method.getParameterTypes()[0] == Upgrade.class
                    && method.getReturnType() == void.class) {
                String name = method.getName();
                if ("extraRecalculateUpgrades".equals(name) || name.endsWith("$extraRecalculateUpgrades")) {
                    try {
                        return lookup.unreflect(method);
                    } catch (IllegalAccessException ignored) {
                        // Fall through to the direct public Mekanism API fallback below.
                    }
                }
            }
        }
        return null;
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

    /**
     * Extras' Creative upgrade updates the energy container through its own mixin
     * helper. Because Extras renamed that helper between 1.4.1 and 1.4.2, invoke
     * the resolved handle dynamically and fall back to Mekanism's public energy
     * container API if the mixin method is unavailable.
     */
    static void recalculateCreativeEnergy(TileEntityMekanism tile, MachineEnergyContainer<?> container,
                                          Upgrade upgrade) {
        if (EXTRA_RECALC_HANDLE != null) {
            try {
                EXTRA_RECALC_HANDLE.invoke(container, upgrade);
            } catch (Throwable ignored) {
                applyCreativeEnergyFallback(tile, container, upgrade);
            }
        } else {
            applyCreativeEnergyFallback(tile, container, upgrade);
        }
        // TileEntityMekanism.recalculateUpgrades(Upgrade.ENERGY) calls
        // container.updateMaxEnergy() right before us; keep Creative's infinite
        // capacity/stored energy intact if a Creative upgrade is installed.
        if (ModUpgrades.CREATIVE != null && tile.supportsUpgrade(ModUpgrades.CREATIVE)
                && tile.getComponent() != null
                && tile.getComponent().isUpgradeInstalled(ModUpgrades.CREATIVE)) {
            if (container.getMaxEnergy() != Long.MAX_VALUE) {
                container.setMaxEnergy(Long.MAX_VALUE);
            }
            if (container.getEnergy() != Long.MAX_VALUE) {
                container.setEnergy(Long.MAX_VALUE);
            }
        }
    }

    private static void applyCreativeEnergyFallback(TileEntityMekanism tile, MachineEnergyContainer<?> container,
                                                    Upgrade upgrade) {
        if (upgrade == ModUpgrades.CREATIVE) {
            if (tile.supportsUpgrade(ModUpgrades.CREATIVE)
                    && tile.getComponent() != null
                    && tile.getComponent().isUpgradeInstalled(ModUpgrades.CREATIVE)) {
                container.setMaxEnergy(Long.MAX_VALUE);
                container.setEnergy(Long.MAX_VALUE);
            } else {
                container.updateMaxEnergy();
            }
        } else if (upgrade == Upgrade.ENERGY && container.getMaxEnergy() != Long.MAX_VALUE) {
            container.updateMaxEnergy();
            container.updateEnergyPerTick();
        }
    }
}
