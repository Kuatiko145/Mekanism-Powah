package com.factoryage.powahchargingfactory;

import mekanism.common.block.attribute.Attribute;

/**
 * Custom block attribute carrying the addon's machine kind and tier. It is
 * added directly to the {@code Machine} BlockType and looked up by exact class.
 */
public record AttributeChargingMachine(ChargingMachineKind kind, ChargingMachineTier tier) implements Attribute {
}
