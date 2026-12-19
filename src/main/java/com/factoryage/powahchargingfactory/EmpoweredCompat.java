package com.factoryage.powahchargingfactory;

import dev.lapis256.mekanism_empowered.api.MekEmpUpgrade;
import dev.lapis256.mekanism_empowered.common.tile.interfaces.ISideInserterConfiguration;
import java.util.LinkedHashSet;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;

/**
 * Optional Mekanism: Empowered Unleashed integration. Only class-loaded when
 * {@code mekanism_empowered_unleashed} is installed (see
 * {@link ModUpgrades#initOptional()}).
 */
final class EmpoweredCompat {

    private EmpoweredCompat() {
    }

    /** The six Empowered upgrades previously always added to both machines. */
    static void addSupportedUpgrades(LinkedHashSet<Upgrade> upgrades) {
        upgrades.add(MekEmpUpgrade.getEMPOWERED_SPEED());
        upgrades.add(MekEmpUpgrade.getEMPOWERED_ENERGY());
        upgrades.add(MekEmpUpgrade.getFAST_ITEM_INSERT());
        upgrades.add(MekEmpUpgrade.getFAST_ITEM_EJECT());
        upgrades.add(MekEmpUpgrade.getIO_CAPACITY());
        upgrades.add(MekEmpUpgrade.getAUTO_INSERTER());
    }

    /**
     * Auto Inserter defaults every per-side toggle to off on native machines.
     * Enable all sides for new factories so the upgrade works out of the box;
     * saved side configuration is loaded afterwards and still overrides this.
     */
    static void enableAllInserterSides(ChargingFactoryTile tile) {
        if (tile instanceof ISideInserterConfiguration sideInserter) {
            var inserterConfig = sideInserter.mekanismEmpowered$getInserterConfig().getConfigInfo();
            for (RelativeSide side : RelativeSide.values()) {
                inserterConfig.getConfig().put(side, Boolean.TRUE);
            }
        }
    }
}
