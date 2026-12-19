package com.factoryage.powahchargingfactory;

/**
 * Implemented on {@link net.minecraft.world.inventory.Slot} by SlotMixin so
 * the charging crafting factory screen can re-layout menu slots when the
 * Capacity Expansion Upgrade changes columns while the GUI is open. Vanilla
 * Slot.x/y are final; the mixin marks them mutable.
 */
public interface MutableSlotPosition {

    void mekanismPowah$setSlotPosition(int x, int y);
}
