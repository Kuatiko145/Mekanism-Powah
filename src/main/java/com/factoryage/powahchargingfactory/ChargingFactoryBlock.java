package com.factoryage.powahchargingfactory;

import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.Machine;
import net.minecraft.world.level.material.MapColor;

public class ChargingFactoryBlock extends BlockTile<ChargingFactoryTile, Machine<ChargingFactoryTile>> {

    public ChargingFactoryBlock(Machine<ChargingFactoryTile> type) {
        super(type, properties -> properties.mapColor(MapColor.METAL));
    }
}
