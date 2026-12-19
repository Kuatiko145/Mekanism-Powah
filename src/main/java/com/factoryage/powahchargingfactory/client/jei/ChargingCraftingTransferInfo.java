package com.factoryage.powahchargingfactory.client.jei;

import com.factoryage.powahchargingfactory.ChargingFactoryTile;
import com.factoryage.powahchargingfactory.ChargingMachineKind;
import com.factoryage.powahchargingfactory.ModRegistry;
import java.util.List;
import java.util.Optional;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

/**
 * JEI "+" recipe transfer into the Charging Crafting Factory. Each recipe
 * ingredient maps to its own active input slot in order, so duplicate
 * ingredients (such as two Redstone Blocks) are transferred into separate
 * slots; the machine also accepts them stacked in one slot, and the recipe
 * matcher supports both layouts. The default 4x4 layout has 16 active input
 * slots (4x12 = 48 with Capacity Expansion 4), so every recipe up to 12
 * ingredients can always be transferred.
 */
public final class ChargingCraftingTransferInfo
        implements IRecipeTransferInfo<MekanismTileContainer<ChargingFactoryTile>, ChargingCraftingJeiRecipe> {

    @Override
    @SuppressWarnings("rawtypes")
    public Class<? extends MekanismTileContainer<ChargingFactoryTile>> getContainerClass() {
        return (Class) MekanismTileContainer.class;
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public Optional<MenuType<MekanismTileContainer<ChargingFactoryTile>>> getMenuType() {
        return Optional.of((MenuType) ModRegistry.CRAFTING_MENU.get());
    }

    @Override
    public RecipeType<ChargingCraftingJeiRecipe> getRecipeType() {
        return ChargingCraftingRecipeCategory.TYPE;
    }

    @Override
    public boolean canHandle(MekanismTileContainer<ChargingFactoryTile> container,
                             ChargingCraftingJeiRecipe recipe) {
        ChargingFactoryTile tile = container.getTileEntity();
        return tile.getKind() == ChargingMachineKind.CRAFTING
                && tile.getActiveInputCount() >= recipe.ingredients().size();
    }

    @Override
    public List<Slot> getRecipeSlots(MekanismTileContainer<ChargingFactoryTile> container,
                                     ChargingCraftingJeiRecipe recipe) {
        return ChargingTransferSupport.activeInputSlots(container, recipe.ingredients().size());
    }

    @Override
    public List<Slot> getInventorySlots(MekanismTileContainer<ChargingFactoryTile> container,
                                        ChargingCraftingJeiRecipe recipe) {
        return ChargingTransferSupport.playerInventorySlots(container);
    }
}
