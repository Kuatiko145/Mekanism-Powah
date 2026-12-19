package com.factoryage.powahchargingfactory.client;

import com.factoryage.powahchargingfactory.ChargingFactoryTile;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * BASIC and above charging factories: a native-factory style multi-line GUI.
 * Each line is an input slot, a downward progress arrow and an output slot;
 * the energy slot sits top-left, the power bar on the right, and the native
 * Auto-sort / "自动平分" side tab toggles balancing of input stacks across
 * idle lines. The whole lane group, title and player inventory are centred
 * for every lane count (3, 5, 7, 9, 11, 13, 15, 17). All slots and widgets
 * are stock Mekanism elements; no custom slot frames are drawn.
 */
public class MultiLineChargingScreen extends GuiConfigurableTile<ChargingFactoryTile, MekanismTileContainer<ChargingFactoryTile>> {

    private final int lines;
    private final int guiWidth;

    public MultiLineChargingScreen(MekanismTileContainer<ChargingFactoryTile> menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.lines = menu.getTileEntity().getChargeLineCount();
        this.guiWidth = ChargingFactoryTile.guiWidthForLines(this.lines);
        this.imageWidth = this.guiWidth;
        this.imageHeight = ChargingFactoryTile.CHARGER_GUI_HEIGHT;
        this.titleLabelX = 8;
        this.titleLabelY = 4;
        this.inventoryLabelX = ChargingFactoryTile.chargerInventoryX(this.guiWidth);
        this.inventoryLabelY = ChargingFactoryTile.CHARGER_INVENTORY_LABEL_Y;
        this.dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        int laneStart = ChargingFactoryTile.laneStartXFor(this.lines);
        for (int i = 0; i < this.lines; i++) {
            final int lane = i;
            this.addRenderableWidget(new GuiProgress(() -> this.tile.getLaneProgressFraction(lane),
                    ProgressType.DOWN, this, laneStart + i * ChargingFactoryTile.CHARGER_LANE_PITCH
                            + ChargingFactoryTile.CHARGER_ARROW_X_OFFSET,
                    ChargingFactoryTile.CHARGER_ARROW_Y));
        }
        this.addRenderableWidget(new GuiVerticalPowerBar(this, this.tile.getEnergyContainer(),
                this.guiWidth - 12, ChargingFactoryTile.CHARGER_ENERGY_BAR_Y));
        this.addRenderableWidget(new GuiEnergyTab(this, this.tile.getEnergyContainer(), this.tile::getActive));
        this.addRenderableWidget(new ChargingAutoSplitTab(this, this.tile));
    }

    public int getChargeLines() {
        return this.lines;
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
