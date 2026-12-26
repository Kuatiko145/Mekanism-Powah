package com.factoryage.powahchargingfactory;

import mekanism.common.tier.FactoryTier;

/**
 * The nine factory tiers supported by this addon:
 * <ol>
 *   <li>UNIVERSAL — no Mekanism tier (the original untiered machine);</li>
 *   <li>BASIC through ULTIMATE — Mekanism's four base tiers;</li>
 *   <li>ABSOLUTE through INFINITE — Mekanism Extras' four advanced tiers;
 *       registered only when Mekanism Extras is installed (optional integration).</li>
 * </ol>
 *
 * <p>Energy buffers and rates for BASIC..INFINITE are the original 1.0.0
 * values: 1M..20B FE buffers, charging 500..10M FE/t, synthesis 1k..20M FE/t.
 * The new untiered UNIVERSAL machine is half of BASIC (500k FE buffer,
 * 250 FE/t charging, 500 FE/t synthesis, one charging line); every other
 * tier keeps its original numbers. {@code chargeLines} is the number of
 * independent processing lanes in a Charging Factory (1, then 3, 5, ... 17).
 */
public enum ChargingMachineTier {
    UNIVERSAL("universal", null, false, 1, 250L, 500L, 500_000L),
    BASIC("basic", FactoryTier.BASIC, false, 3, 500L, 1_000L, 1_000_000L),
    ADVANCED("advanced", FactoryTier.ADVANCED, false, 5, 2_000L, 4_000L, 4_000_000L),
    ELITE("elite", FactoryTier.ELITE, false, 7, 5_000L, 10_000L, 10_000_000L),
    ULTIMATE("ultimate", FactoryTier.ULTIMATE, false, 9, 20_000L, 40_000L, 40_000_000L),
    ABSOLUTE("absolute", null, true, 11, 50_000L, 100_000L, 100_000_000L),
    SUPREME("supreme", null, true, 13, 200_000L, 400_000L, 400_000_000L),
    COSMIC("cosmic", null, true, 15, 1_000_000L, 2_000_000L, 2_000_000_000L),
    INFINITE("infinite", null, true, 17, 10_000_000L, 20_000_000L, 20_000_000_000L);

    private static final ChargingMachineTier[] VALUES = values();

    private final String id;
    private final FactoryTier baseFactoryTier;
    private final boolean extraTier;
    private final int chargeLines;
    private final long chargeRate;
    private final long synthesisRate;
    private final long energyCapacity;

    ChargingMachineTier(String id, FactoryTier baseFactoryTier, boolean extraTier,
                        int chargeLines, long chargeRate, long synthesisRate, long energyCapacity) {
        this.id = id;
        this.baseFactoryTier = baseFactoryTier;
        this.extraTier = extraTier;
        this.chargeLines = chargeLines;
        this.chargeRate = chargeRate;
        this.synthesisRate = synthesisRate;
        this.energyCapacity = energyCapacity;
    }

    public String id() {
        return id;
    }

    /**
     * Tier parallelism: 1 (untiered), then 3/5/7/9/11/13/15/17.
     * Used as the Charging Factory's independent line count and as the Charging
     * Crafting Factory's base operations per cycle.
     */
    public int chargeLines() {
        return chargeLines;
    }

    /** Alias of {@link #chargeLines()} with a machine-kind-neutral name. */
    public int parallelism() {
        return chargeLines;
    }

    /** Base charging throughput in FE/t per line before speed and stack upgrades. */
    public long chargeRate() {
        return chargeRate;
    }

    /** Progress work per tick for one multi-input energizing operation before upgrades. */
    public long synthesisRate() {
        return synthesisRate;
    }

    public long energyCapacity() {
        return energyCapacity;
    }

    /** Null only for the untiered UNIVERSAL machine. */
    public FactoryTier baseFactoryTier() {
        return baseFactoryTier;
    }

    public boolean isExtraTier() {
        return extraTier;
    }

    public ChargingMachineTier next() {
        int next = ordinal() + 1;
        return next < VALUES.length ? VALUES[next] : null;
    }

    public ChargingMachineTier previous() {
        int prev = ordinal() - 1;
        return prev >= 0 ? VALUES[prev] : null;
    }

    public static ChargingMachineTier byOrdinal(int ordinal) {
        return VALUES[Math.max(0, Math.min(VALUES.length - 1, ordinal))];
    }
}
