package com.factoryage.powahchargingfactory.client.jei;

import com.factoryage.powahchargingfactory.ChargingFactoryTile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.inventory.Slot;

/** Shared slot mapping for JEI recipe-transfer handlers. */
final class ChargingTransferSupport {

    private ChargingTransferSupport() {
    }

    /**
     * Returns the machine's input slots in menu order, limited to the number
     * of recipe input slots and the currently unlocked prefix (crafting:
     * 16 default, up to 48 with Capacity Expansion; charging: 1 line untiered
     * or 3–17 lines on BASIC+).
     */
    static List<Slot> activeInputSlots(MekanismTileContainer<ChargingFactoryTile> container, int limit) {
        ChargingFactoryTile tile = container.getTileEntity();
        int needed = Math.min(limit, tile.getActiveInputCount());
        Map<Integer, Slot> byInputIndex = new HashMap<>();
        for (InventoryContainerSlot slot : container.getInventoryContainerSlots()) {
            int index = tile.getInputSlots().indexOf(slot.getInventorySlot());
            if (index >= 0 && index < needed) {
                byInputIndex.put(index, slot);
            }
        }
        List<Slot> result = new ArrayList<>(needed);
        for (int i = 0; i < needed; i++) {
            Slot slot = byInputIndex.get(i);
            if (slot != null) {
                result.add(slot);
            }
        }
        return result;
    }

    static List<Slot> playerInventorySlots(MekanismTileContainer<ChargingFactoryTile> container) {
        List<Slot> result = new ArrayList<>();
        result.addAll(container.getMainInventorySlots());
        result.addAll(container.getHotBarSlots());
        return result;
    }
}
