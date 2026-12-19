package com.factoryage.powahchargingfactory.mixin;

import com.factoryage.powahchargingfactory.ChargingFactoryTile;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.tile.base.TileEntityMekanism;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the custom Energy-Saving Upgrade to the cached FE/t that Mekanism
 * recalculates for SPEED/ENERGY upgrades and exposes through the energy bar /
 * tooltip. We scale {@code currentEnergyPerTick} after Mekanism's own update
 * (rather than only overriding getEnergyPerTick) so it also composes correctly
 * with Mekanism Extras' Creative mixin, which returns currentEnergyPerTick for
 * non-creative and 0 for creative machines.
 *
 * <p>{@link ChargingFactoryTile#recalculateUpgrades} calls
 * {@code updateEnergyPerTick()} when the energy-saving upgrade itself changes,
 * so adding/removing that upgrade immediately refreshes the displayed rate.
 */
@Mixin(value = MachineEnergyContainer.class, remap = false, priority = 1100)
public abstract class MachineEnergyContainerMixin {

    @Shadow
    @Final
    protected TileEntityMekanism tile;

    @Shadow
    protected long currentEnergyPerTick;

    @Inject(method = "updateEnergyPerTick", at = @At("RETURN"))
    private void mekanismPowah$scaleEnergyPerTick(CallbackInfo ci) {
        if (this.currentEnergyPerTick > 0L && this.tile instanceof ChargingFactoryTile factory) {
            this.currentEnergyPerTick = factory.applyEnergySavingToCost(this.currentEnergyPerTick);
        }
    }
}
