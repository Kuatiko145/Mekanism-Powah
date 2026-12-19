package com.factoryage.powahchargingfactory.client.jei;

import com.factoryage.powahchargingfactory.ChargingMachineKind;
import com.factoryage.powahchargingfactory.ChargingMachineTier;
import com.factoryage.powahchargingfactory.ModRegistry;
import java.util.Locale;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI category for the Charging Factory: single-input energizing recipes. */
public final class ChargingRecipeCategory implements IRecipeCategory<ChargingJeiRecipe> {

    public static final RecipeType<ChargingJeiRecipe> TYPE =
            RecipeType.create(ModRegistry.MODID, "charging", ChargingJeiRecipe.class);
    private static final int WIDTH = 180;
    private static final int HEIGHT = 72;
    private static final int INPUT_X = 30;
    private static final int INPUT_Y = 16;
    private static final int OUTPUT_X = 110;
    private static final int OUTPUT_Y = 16;
    private static final int ARROW_X = 68;
    private static final int ARROW_Y = 20;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable arrow;

    public ChargingRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.arrow = guiHelper.getRecipeArrow();
        this.icon = guiHelper.createDrawableItemStack(
                new ItemStack(ModRegistry.entry(ChargingMachineKind.CHARGING, ChargingMachineTier.UNIVERSAL).block().get()));
    }

    @Override
    public RecipeType<ChargingJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.mekanism_powah.charging_category");
    }

    @Override
    public IDrawable getBackground() {
        return this.background;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ChargingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X, INPUT_Y)
                .addIngredients(recipe.ingredient()).setStandardSlotBackground().setSlotName("input");
        builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, OUTPUT_Y)
                .addItemStack(recipe.result()).setOutputSlotBackground().setSlotName("output");
    }

    @Override
    public void draw(ChargingJeiRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics,
                     double mouseX, double mouseY) {
        this.arrow.draw(graphics, ARROW_X, ARROW_Y);
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("jei.mekanism_powah.charge_note"),
                6, 44, 0x404040, false);
        graphics.drawString(font, Component.translatable("jei.mekanism_powah.charge_energy",
                formatFe(recipe.energyFe())), 6, 56, 0x404040, false);
    }

    static String formatFe(long fe) {
        if (fe >= 1_000_000_000L) {
            return String.format(Locale.ROOT, "%.1fG", fe / 1_000_000_000.0D);
        }
        if (fe >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.1fM", fe / 1_000_000.0D);
        }
        if (fe >= 1_000L) {
            return String.format(Locale.ROOT, "%.1fk", fe / 1_000.0D);
        }
        return Long.toString(fe);
    }
}
