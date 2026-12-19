package com.factoryage.powahchargingfactory.client.jei;

import com.factoryage.powahchargingfactory.ChargingFactoryTile;
import com.factoryage.powahchargingfactory.ChargingMachineKind;
import java.util.List;
import java.util.Optional;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

/**
 * JEI "+" recipe transfer into a Charging Factory's first input line. For
 * multi-line factories, enabling the Auto-split tab will spread the inserted
 * stack over the idle lines.
 */
public final class ChargingTransferInfo
        implements IRecipeTransferInfo<MekanismTileContainer<ChargingFactoryTile>, ChargingJeiRecipe> {

    private final MenuType<MekanismTileContainer<ChargingFactoryTile>> menuType;

    public ChargingTransferInfo(MenuType<MekanismTileContainer<ChargingFactoryTile>> menuType) {
        this.menuType = menuType;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public Class<? extends MekanismTileContainer<ChargingFactoryTile>> getContainerClass() {
        return (Class) MekanismTileContainer.class;
    }

    @Override
    public Optional<MenuType<MekanismTileContainer<ChargingFactoryTile>>> getMenuType() {
        return Optional.of(this.menuType);
    }

    @Override
    public RecipeType<ChargingJeiRecipe> getRecipeType() {
        return ChargingRecipeCategory.TYPE;
    }

    @Override
    public boolean canHandle(MekanismTileContainer<ChargingFactoryTile> container, ChargingJeiRecipe recipe) {
        ChargingFactoryTile tile = container.getTileEntity();
        return tile.getKind() == ChargingMachineKind.CHARGING && !tile.getInputSlots().isEmpty();
    }

    @Override
    public List<Slot> getRecipeSlots(MekanismTileContainer<ChargingFactoryTile> container, ChargingJeiRecipe recipe) {
        return ChargingTransferSupport.activeInputSlots(container, 1);
    }

    @Override
    public List<Slot> getInventorySlots(MekanismTileContainer<ChargingFactoryTile> container,
                                        ChargingJeiRecipe recipe) {
        return ChargingTransferSupport.playerInventorySlots(container);
    }
}
