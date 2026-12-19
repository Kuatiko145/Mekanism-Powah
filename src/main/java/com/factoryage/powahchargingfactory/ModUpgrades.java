package com.factoryage.powahchargingfactory;

import mekanism.api.Upgrade;
import net.neoforged.fml.ModList;

/**
 * Custom upgrade types added to Mekanism's {@link Upgrade} enum by
 * {@code UpgradeMixin}. The two custom fields are populated at the end of
 * {@code Upgrade.<clinit>} (after any other mods that append their own
 * constants, so existing ordinal-based save data keeps its meaning).
 *
 * <p>Mekanism Extras and Mekanism: Empowered Unleashed are optional
 * integrations. Their upgrades are resolved only when those mods are present:
 * without Extras, {@link #stackUpgrade()} and {@link #creativeUpgrade()} return
 * {@code null} and the mod uses only its own + vanilla upgrades.
 */
public final class ModUpgrades {

    static {
        // Force Mekanism's Upgrade enum to initialize first: UpgradeMixin fills
        // ENERGY_SAVING/CAPACITY_EXPANSION at the end of Upgrade.<clinit>.
        Upgrade.values();
    }

    /** Energy-saving upgrade: every level divides charging energy cost by 10. Max 4. */
    public static Upgrade ENERGY_SAVING;

    /** Capacity-expansion upgrade: every level adds 2 input columns and 1 output column. Max 4; crafting factory only. */
    public static Upgrade CAPACITY_EXPANSION;

    /** Extras' Stack Upgrade when Extras is installed, otherwise null. */
    public static Upgrade STACK;

    /** Extras' Creative Upgrade when Extras is installed, otherwise null. */
    public static Upgrade CREATIVE;

    private static boolean EXTRAS_LOADED;
    private static boolean EMPOWERED_LOADED;
    private static boolean optionalResolved;

    private ModUpgrades() {
    }

    /**
     * Resolve optional integrations once. Must only be called after FML has
     * initialized the mod list (ModRegistry static init / tile access).
     */
    public static void initOptional() {
        if (optionalResolved) {
            return;
        }
        optionalResolved = true;
        EXTRAS_LOADED = isModLoaded("mekanism_extras");
        if (EXTRAS_LOADED) {
            // ExtrasCompat references Extras classes and is only class-loaded here,
            // when Extras is actually installed.
            ExtrasCompat.initUpgradeConstants();
        }
        EMPOWERED_LOADED = isModLoaded("mekanism_empowered_unleashed");
    }

    private static boolean isModLoaded(String modId) {
        try {
            return ModList.get() != null && ModList.get().isLoaded(modId);
        } catch (Throwable ignored) {
            // Extremely early access before the mod list exists: treat as absent.
            return false;
        }
    }

    public static boolean extrasLoaded() {
        initOptional();
        return EXTRAS_LOADED;
    }

    public static boolean empoweredLoaded() {
        initOptional();
        return EMPOWERED_LOADED;
    }

    /** Null when Mekanism Extras is not installed. */
    public static Upgrade stackUpgrade() {
        initOptional();
        return STACK;
    }

    /** Null when Mekanism Extras is not installed. */
    public static Upgrade creativeUpgrade() {
        initOptional();
        return CREATIVE;
    }
}
