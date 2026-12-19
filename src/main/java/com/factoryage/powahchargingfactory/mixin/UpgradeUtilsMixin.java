package com.factoryage.powahchargingfactory.mixin;

import com.factoryage.powahchargingfactory.ModRegistry;
import com.factoryage.powahchargingfactory.ModUpgrades;
import mekanism.api.Upgrade;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Maps the custom upgrade types back to their registered items. Mekanism uses
 * {@link UpgradeUtils#getItem(Upgrade)} when removing upgrades via wrench/output
 * slot (and when building upgrade item stacks), so without this the custom
 * upgrades could not be extracted from a machine.
 */
@Mixin(value = UpgradeUtils.class, remap = false)
public abstract class UpgradeUtilsMixin {

    @Inject(method = "getItem", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void mekanismPowah$getCustomUpgradeItem(Upgrade upgrade, CallbackInfoReturnable<Holder<Item>> cir) {
        if (upgrade == ModUpgrades.ENERGY_SAVING) {
            cir.setReturnValue((Holder) ModRegistry.ENERGY_SAVING_UPGRADE);
        } else if (upgrade == ModUpgrades.CAPACITY_EXPANSION) {
            cir.setReturnValue((Holder) ModRegistry.CAPACITY_EXPANSION_UPGRADE);
        }
    }
}
