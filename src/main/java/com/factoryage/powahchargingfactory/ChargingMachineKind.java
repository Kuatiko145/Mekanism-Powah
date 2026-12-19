package com.factoryage.powahchargingfactory;

/**
 * The two kinds of machines added by this mod. Every kind exists in all
 * {@link ChargingMachineTier} tiers.
 */
public enum ChargingMachineKind {
    /** Runs single-input Powah energizing recipes (1 line untiered, 3..17 lines BASIC+). */
    CHARGING("charging_factory", "charging"),
    /** Runs multi-input (2..12 ingredient) Powah energizing recipes on a fixed 12/4 grid. */
    CRAFTING("charging_crafting_factory", "crafting");

    private final String suffix;
    private final String descriptionKey;

    ChargingMachineKind(String suffix, String descriptionKey) {
        this.suffix = suffix;
        this.descriptionKey = descriptionKey;
    }

    public String suffix() {
        return suffix;
    }

    public String descriptionKey() {
        return "description." + ModRegistry.MODID + "." + descriptionKey;
    }

    public String registryName(ChargingMachineTier tier) {
        return tier.id() + "_" + suffix;
    }

    public String menuName() {
        return suffix;
    }
}
