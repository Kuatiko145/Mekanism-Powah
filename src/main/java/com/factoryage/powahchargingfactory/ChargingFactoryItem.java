package com.factoryage.powahchargingfactory;

import mekanism.api.text.TextComponentUtil;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.item.block.ItemBlockTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ChargingFactoryItem extends ItemBlockTooltip<ChargingFactoryBlock> {

    public ChargingFactoryItem(ChargingFactoryBlock block, Properties properties) {
        super(block, true, properties);
    }

    /**
     * Matches Mekanism's and Extras' native factory item names: untiered
     * (Universal) items keep the default white name, Basic..Ultimate use
     * {@link mekanism.api.tier.BaseTier#getColor()}, and Absolute..Infinite use
     * {@link com.jerry.mekextras.api.tier.AdvancedTier#getColor()} (including
     * Extras' animated Cosmic/Infinite colours). GUI titles remain the
     * uncoloured container label, as on native factories.
     */
    @Override
    public Component getName(ItemStack stack) {
        Component name = super.getName(stack);
        AttributeChargingMachine attribute = Attribute.get(this.getBlock().defaultBlockState(), AttributeChargingMachine.class);
        if (attribute == null) {
            return name;
        }
        ChargingMachineTier tier = attribute.tier();
        if (tier == ChargingMachineTier.UNIVERSAL) {
            return name;
        }
        if (tier.isExtraTier()) {
            // Present only when Mekanism Extras is installed (those tiers are
            // not registered otherwise); fall back to the plain name defensively.
            net.minecraft.network.chat.TextColor color = ModRegistry.extraTierColor(tier);
            return color == null ? name : TextComponentUtil.build(new Object[]{color, name});
        }
        return TextComponentUtil.build(tier.baseFactoryTier().getBaseTier().getColor(), name);
    }
}
