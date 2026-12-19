package com.factoryage.powahchargingfactory.client;

import com.factoryage.powahchargingfactory.ChargingFactoryTile;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiUpArrow;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Untiered (Universal) Charging Factory screen. Interface unchanged from
 * 1.0.2: native Crusher layout with input (64,17), output (116,35), energy
 * slot (64,53), up arrow (68,38), progress bar (86,38), right-hand power bar
 * (164,16) and energy tab; 176x166. All widgets and slots are stock Mekanism.
 */
public class UniversalChargingScreen extends GuiConfigurableTile<ChargingFactoryTile, MekanismTileContainer<ChargingFactoryTile>> {

    public UniversalChargingScreen(MekanismTileContainer<ChargingFactoryTile> menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 72;
        this.dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        this.addRenderableWidget(new GuiUpArrow(this, 68, 38));
        this.addRenderableWidget(new GuiVerticalPowerBar(this, this.tile.getEnergyContainer(), 164, 16));
        this.addRenderableWidget(new GuiProgress(this.tile::getProgressFraction, ProgressType.BAR, this, 86, 38));
        this.addRenderableWidget(new GuiEnergyTab(this, this.tile.getEnergyContainer(), this.tile::getActive));
    }

    @Override
    protected void renderTitleText(GuiGraphics graphics) {
        this.drawTitleText(graphics, this.tile.getDisplayName(), this.titleLabelY);
    }

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        this.renderTitleText(graphics);
        this.renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }
}
