package com.factoryage.powahchargingfactory.client;

import com.factoryage.powahchargingfactory.ChargingFactoryTile;
import com.factoryage.powahchargingfactory.ChargingMachineKind;
import com.factoryage.powahchargingfactory.MutableSlotPosition;
import java.util.List;
import mekanism.api.inventory.IInventorySlot;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Charging Crafting Factory screen (every tier). All visuals are stock
 * Mekanism slots and widgets; no custom slot frames or overlays are drawn.
 *
 * <p>Default layout: 4 rows x 4 columns of inputs and 4 rows x 2 columns of
 * outputs. The Capacity Expansion Upgrade adds 2 input columns and 1 output
 * column per level (up to 4x12 inputs + 4x6 outputs). The full max inventory
 * always exists in the menu; only the unlocked prefix is laid out on-screen.
 * When the client receives a different expansion level, menu slot positions,
 * player inventory centring, GUI width and progress-arrow position are
 * updated and the widgets are rebuilt. The GUI height stays 186.
 */
public class ChargingFactoryScreen
        extends GuiConfigurableTile<ChargingFactoryTile, MekanismTileContainer<ChargingFactoryTile>> {

    private int appliedExpansion = -1;

    public ChargingFactoryScreen(MekanismTileContainer<ChargingFactoryTile> menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.titleLabelX = 8;
        this.titleLabelY = 4;
        this.dynamicSlots = true;
        int level = ChargingFactoryTile.clampExpansionLevel(this.tile.getDisplayExpansionLevel());
        this.imageHeight = ChargingFactoryTile.CRAFT_GUI_HEIGHT;
        this.imageWidth = ChargingFactoryTile.craftGuiWidth(level);
        this.inventoryLabelX = ChargingFactoryTile.craftInventoryX(this.imageWidth);
        this.inventoryLabelY = ChargingFactoryTile.CRAFT_INVENTORY_LABEL_Y;
    }

    @Override
    protected void addGuiElements() {
        int level = ChargingFactoryTile.clampExpansionLevel(this.tile.getDisplayExpansionLevel());
        this.applyMenuLayout(level);
        super.addGuiElements();
        this.addRenderableWidget(new GuiVerticalPowerBar(this, this.tile.getEnergyContainer(),
                ChargingFactoryTile.CRAFT_ENERGY_BAR_X, ChargingFactoryTile.CRAFT_ENERGY_BAR_Y));
        this.addRenderableWidget(new GuiProgress(this.tile::getProgressFraction, ProgressType.RIGHT, this,
                ChargingFactoryTile.craftArrowX(level), ChargingFactoryTile.CRAFT_ARROW_Y));
        this.addRenderableWidget(new GuiEnergyTab(this, this.tile.getEnergyContainer(), this.tile::getActive));
    }

    @Override
    public void containerTick() {
        super.containerTick();
        int level = ChargingFactoryTile.clampExpansionLevel(this.tile.getDisplayExpansionLevel());
        if (level != this.appliedExpansion) {
            // Upgrade counts arrive through the container tracker; rebuild the
            // widgets with the new slot layout as soon as the level changes.
            // Apply the new geometry BEFORE rebuilding so Screen.init centres
            // the wider/narrower GUI around its final imageWidth.
            this.applyMenuLayout(level);
            this.rebuildWidgets();
        }
    }

    /**
     * Applies the expansion-dependent layout to both the menu's client slots
     * and this screen's geometry. Locked extra slots stay far off-screen; the
     * server rejects inserting into them (input slot validity is dynamic).
     */
    private void applyMenuLayout(int level) {
        int expansion = ChargingFactoryTile.clampExpansionLevel(level);
        int width = ChargingFactoryTile.craftGuiWidth(expansion);
        this.imageWidth = width;
        this.imageHeight = ChargingFactoryTile.CRAFT_GUI_HEIGHT;
        int inventoryX = ChargingFactoryTile.craftInventoryX(width);
        this.inventoryLabelX = inventoryX;
        this.inventoryLabelY = ChargingFactoryTile.CRAFT_INVENTORY_LABEL_Y;

        boolean crafting = this.tile.getKind() == ChargingMachineKind.CRAFTING;
        if (crafting) {
            List<IInventorySlot> inputs = this.tile.getInputSlots();
            List<IInventorySlot> outputs = this.tile.getOutputSlots();
            for (InventoryContainerSlot containerSlot : this.menu.getInventoryContainerSlots()) {
                IInventorySlot inventorySlot = containerSlot.getInventorySlot();
                int inputIndex = inputs.indexOf(inventorySlot);
                if (inputIndex >= 0) {
                    moveSlot(containerSlot, ChargingFactoryTile.craftInputSlotX(inputIndex, expansion),
                            ChargingFactoryTile.craftInputSlotY(inputIndex, expansion));
                    continue;
                }
                int outputIndex = outputs.indexOf(inventorySlot);
                if (outputIndex >= 0) {
                    moveSlot(containerSlot, ChargingFactoryTile.craftOutputSlotX(outputIndex, expansion),
                            ChargingFactoryTile.craftOutputSlotY(outputIndex, expansion));
                }
            }
        }

        // Centre the 9x4 player inventory under the current GUI width. The
        // vertical positions match MekanismContainer's base layout + our
        // CRAFT_GUI_OFFSET_Y (main rows at y=104, hotbar at y=162).
        int mainStartY = ChargingFactoryTile.CRAFT_GUI_OFFSET_Y + 84;
        int hotbarY = mainStartY + 58;
        List<? extends Slot> mainSlots = this.menu.getMainInventorySlots();
        for (int i = 0; i < mainSlots.size(); i++) {
            Slot slot = mainSlots.get(i);
            moveSlot(slot, inventoryX + (i % 9) * 18, mainStartY + (i / 9) * 18);
        }
        List<? extends Slot> hotbarSlots = this.menu.getHotBarSlots();
        for (int i = 0; i < hotbarSlots.size(); i++) {
            Slot slot = hotbarSlots.get(i);
            moveSlot(slot, inventoryX + (i % 9) * 18, hotbarY);
        }
        this.appliedExpansion = expansion;
    }

    private static void moveSlot(Slot slot, int x, int y) {
        if (slot instanceof MutableSlotPosition movable) {
            movable.mekanismPowah$setSlotPosition(x, y);
        }
    }

    @Override
    protected void renderTitleText(GuiGraphics graphics) {
        // Shared menu type needs the tile's own tier-specific display name; this
        // maps to container.<modid>.<block_id>, defined for all 18 machines.
        this.drawTitleText(graphics, this.tile.getDisplayName(), this.titleLabelY);
    }

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        this.renderTitleText(graphics);
        this.renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }
}
