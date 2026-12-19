package com.factoryage.powahchargingfactory.client.jei;

import com.factoryage.powahchargingfactory.ChargingMachineKind;
import com.factoryage.powahchargingfactory.ChargingMachineTier;
import com.factoryage.powahchargingfactory.ModRegistry;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * JEI category for the Charging Crafting Factory. It mirrors the machine's
 * rule set: only multi-input Powah energizing recipes are shown, each
 * ingredient has its own slot (duplicates require separate slots), and the
 * category is centred and aligned for 2-12 inputs.
 */
public final class ChargingCraftingRecipeCategory implements IRecipeCategory<ChargingCraftingJeiRecipe> {

    public static final RecipeType<ChargingCraftingJeiRecipe> TYPE =
            RecipeType.create(ModRegistry.MODID, "charging_crafting", ChargingCraftingJeiRecipe.class);
    private static final int WIDTH = 204;
    private static final int HEIGHT = 88;
    private static final int CONTENT_TOP = 6;
    private static final int CONTENT_HEIGHT = 66;
    private static final int INPUT_COLUMNS = 6;
    private static final int SLOT_PITCH = 20;
    private static final int ARROW_WIDTH = 22;
    private static final int ARROW_HEIGHT = 16;

    private final IGuiHelper guiHelper;
    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable arrow;

    public ChargingCraftingRecipeCategory(IGuiHelper guiHelper) {
        this.guiHelper = guiHelper;
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.arrow = guiHelper.getRecipeArrow();
        this.icon = guiHelper.createDrawableItemStack(
                new ItemStack(ModRegistry.entry(ChargingMachineKind.CRAFTING, ChargingMachineTier.UNIVERSAL).block().get()));
    }

    @Override
    public RecipeType<ChargingCraftingJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.mekanism_powah.crafting_category");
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
    public ResourceLocation getRegistryName(ChargingCraftingJeiRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ChargingCraftingJeiRecipe recipe, IFocusGroup focuses) {
        Layout layout = layout(recipe.ingredients().size());
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            Ingredient ingredient = recipe.ingredients().get(i);
            int column = i % INPUT_COLUMNS;
            int row = i / INPUT_COLUMNS;
            builder.addSlot(RecipeIngredientRole.INPUT,
                            layout.inputX() + column * SLOT_PITCH, layout.inputY() + row * SLOT_PITCH)
                    .addIngredients(ingredient).setStandardSlotBackground().setSlotName("input_" + i);
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, layout.outputX(), layout.outputY())
                .addItemStack(recipe.result()).setOutputSlotBackground().setSlotName("output");
    }

    @Override
    public void draw(ChargingCraftingJeiRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics,
                     double mouseX, double mouseY) {
        Layout layout = layout(recipe.ingredients().size());
        this.arrow.draw(graphics, layout.arrowX(), layout.arrowY());
        Font font = Minecraft.getInstance().font;
        Component energy = Component.translatable("jei.mekanism_powah.crafting_energy",
                ChargingRecipeCategory.formatFe(recipe.energyFe()));
        graphics.drawString(font, energy, (WIDTH - font.width(energy)) / 2, 74, 0x404040, false);
    }

    /**
     * Centres the input block + arrow + output block in the 204px category.
     * Inputs wrap at six columns; up to two rows are used for 12 inputs.
     */
    private static Layout layout(int ingredientCount) {
        int count = Math.max(1, Math.min(12, ingredientCount));
        int columns = Math.min(INPUT_COLUMNS, count);
        int rows = (count + INPUT_COLUMNS - 1) / INPUT_COLUMNS;
        int inputWidth = columns * SLOT_PITCH - 2;
        int totalWidth = inputWidth + 10 + ARROW_WIDTH + 10 + 18;
        int startX = (WIDTH - totalWidth) / 2;
        int inputHeight = rows * SLOT_PITCH - 2;
        int inputY = CONTENT_TOP + (CONTENT_HEIGHT - inputHeight) / 2;
        int outputX = startX + inputWidth + 10 + ARROW_WIDTH + 10;
        int outputY = CONTENT_TOP + (CONTENT_HEIGHT - 18) / 2;
        int arrowX = startX + inputWidth + 10;
        int arrowY = CONTENT_TOP + (CONTENT_HEIGHT - ARROW_HEIGHT) / 2;
        return new Layout(startX, inputY, arrowX, arrowY, outputX, outputY);
    }

    private record Layout(int inputX, int inputY, int arrowX, int arrowY, int outputX, int outputY) {
    }
}
