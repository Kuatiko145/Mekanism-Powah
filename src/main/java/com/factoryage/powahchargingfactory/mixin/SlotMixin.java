package com.factoryage.powahchargingfactory.mixin;

import com.factoryage.powahchargingfactory.MutableSlotPosition;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Vanilla Slot.x/y are final; mark them mutable so the crafting factory screen
 * can re-layout all menu slots when the expansion upgrade level changes. The
 * screen talks to slots through {@link MutableSlotPosition} only.
 */
@Mixin(Slot.class)
public abstract class SlotMixin implements MutableSlotPosition {

    @Shadow
    @Final
    @Mutable
    public int x;

    @Shadow
    @Final
    @Mutable
    public int y;

    @Override
    public void mekanismPowah$setSlotPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }
}
