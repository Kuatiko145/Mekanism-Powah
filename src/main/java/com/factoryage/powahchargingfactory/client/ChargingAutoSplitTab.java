package com.factoryage.powahchargingfactory.client;

import com.factoryage.powahchargingfactory.ChargingFactoryTile;
import com.factoryage.powahchargingfactory.ToggleAutoSplitPayload;
import mekanism.client.SpecialColors;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiInsetElement;
import mekanism.client.render.IFancyFontRenderer;
import mekanism.client.render.MekanismRenderer;
import mekanism.common.MekanismLang;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.text.BooleanStateDisplay;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Native Auto-sort tab ("自动平分" / "Auto-sort") for multi-line charging
 * factories. Uses Mekanism's own sorting.png tab art and special colour; the
 * click sends a small custom payload that toggles {@code autoSplit} on the tile.
 */
public class ChargingAutoSplitTab extends GuiInsetElement<ChargingFactoryTile> {

    public ChargingAutoSplitTab(IGuiWrapper gui, ChargingFactoryTile tile) {
        super(MekanismUtils.getResource(MekanismUtils.ResourceType.GUI, "sorting.png"), gui, tile,
                -26, 62, 35, 18, true);
        this.setTooltip(MekanismLang.AUTO_SORT);
    }

    @Override
    public void drawBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(guiGraphics, mouseX, mouseY, partialTicks);
        this.drawScrollingString(guiGraphics,
                BooleanStateDisplay.OnOff.of(this.dataSource.isAutoSplit()).getTextComponent(),
                0, 24, IFancyFontRenderer.TextAlignment.CENTER, this.titleTextColor(), 3, false);
    }

    @Override
    protected void colorTab(GuiGraphics guiGraphics) {
        MekanismRenderer.color(guiGraphics, SpecialColors.TAB_FACTORY_SORT);
    }

    @Override
    public void onClick(double mouseX, double mouseY, int button) {
        PacketDistributor.sendToServer(new ToggleAutoSplitPayload(this.dataSource.getBlockPos()));
    }
}
