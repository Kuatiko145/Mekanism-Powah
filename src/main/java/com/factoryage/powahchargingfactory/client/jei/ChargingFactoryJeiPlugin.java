package com.factoryage.powahchargingfactory.client.jei;

import com.factoryage.powahchargingfactory.ChargingFactoryTile;
import com.factoryage.powahchargingfactory.ChargingMachineKind;
import com.factoryage.powahchargingfactory.ChargingMachineTier;
import com.factoryage.powahchargingfactory.ModRegistry;
import com.factoryage.powahchargingfactory.client.ChargingFactoryScreen;
import com.factoryage.powahchargingfactory.client.MultiLineChargingScreen;
import com.factoryage.powahchargingfactory.client.UniversalChargingScreen;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import owmii.powah.block.energizing.EnergizingRecipe;
import owmii.powah.recipe.Recipes;

/**
 * JEI integration:
 * <ul>
 *   <li>"Charging (Single Input)" shows every one-ingredient
 *       {@code powah:energizing} recipe (base, datapack and KubeJS alike), with
 *       all nine Charging Factory tiers as catalysts and "+" transfer.</li>
 *   <li>"Charging Crafting (Multi-input)" shows every 2–12 ingredient
 *       {@code powah:energizing} recipe, with all nine Charging Crafting
 *       Factory tiers as catalysts and "+" transfer.</li>
 *   <li>Clicking the progress widgets opens the matching category; item info
 *       explains both machines and their layouts.</li>
 * </ul>
 */
@JeiPlugin
public final class ChargingFactoryJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(ModRegistry.MODID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new ChargingRecipeCategory(guiHelper),
                new ChargingCraftingRecipeCategory(guiHelper));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        List<ChargingJeiRecipe> singleRecipes = new ArrayList<>();
        List<ChargingCraftingJeiRecipe> craftingRecipes = new ArrayList<>();
        for (RecipeHolder<EnergizingRecipe> holder :
                level.getRecipeManager().getAllRecipesFor(Recipes.ENERGIZING.get())) {
            EnergizingRecipe recipe = holder.value();
            ItemStack result = recipe.getResultItem(level.registryAccess());
            if (result.isEmpty() || result.getCount() <= 0) {
                continue;
            }
            if (recipe.getIngredients().size() == 1) {
                singleRecipes.add(new ChargingJeiRecipe(holder.id(), recipe.getIngredients().get(0),
                        result.copy(), recipe.getScaledEnergy()));
            } else if (ChargingFactoryTile.isSupportedCraftingRecipe(recipe)) {
                craftingRecipes.add(new ChargingCraftingJeiRecipe(holder.id(), List.copyOf(recipe.getIngredients()),
                        result.copy(), recipe.getScaledEnergy()));
            }
        }
        singleRecipes.sort(Comparator.comparing(recipe -> recipe.id().toString()));
        craftingRecipes.sort(Comparator.comparing(recipe -> recipe.id().toString()));
        registration.addRecipes(ChargingRecipeCategory.TYPE, singleRecipes);
        registration.addRecipes(ChargingCraftingRecipeCategory.TYPE, craftingRecipes);

        List<ItemStack> chargers = machineStacks(ChargingMachineKind.CHARGING);
        registration.addItemStackInfo(chargers,
                Component.translatable("jei.mekanism_powah.info.charging"));
        List<ItemStack> craftingFactories = machineStacks(ChargingMachineKind.CRAFTING);
        registration.addItemStackInfo(craftingFactories,
                Component.translatable("jei.mekanism_powah.info.crafting"));
    }

    private static List<ItemStack> machineStacks(ChargingMachineKind kind) {
        List<ItemStack> stacks = new ArrayList<>();
        for (ChargingMachineTier tier : ChargingMachineTier.values()) {
            if (!ModRegistry.isTierRegistered(tier)) {
                // Extras tiers are only registered when Extras is installed.
                continue;
            }
            stacks.add(new ItemStack(ModRegistry.entry(kind, tier).block().get()));
        }
        return stacks;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (ItemStack stack : machineStacks(ChargingMachineKind.CHARGING)) {
            registration.addRecipeCatalyst(stack, ChargingRecipeCategory.TYPE);
        }
        for (ItemStack stack : machineStacks(ChargingMachineKind.CRAFTING)) {
            registration.addRecipeCatalyst(stack, ChargingCraftingRecipeCategory.TYPE);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // Recipe click areas are registered as dynamic, exact progress-widget
        // rectangles (never input/output slots). While any Mekanism side window
        // (item configuration, energy tab, etc.) is open, no area is exposed so
        // the window fully covers the recipe-viewer tooltip/click target.
        registration.addGuiContainerHandler(UniversalChargingScreen.class,
                new IGuiContainerHandler<UniversalChargingScreen>() {
                    @Override
                    public Collection<IGuiClickableArea> getGuiClickableAreas(
                            UniversalChargingScreen screen, double mouseX, double mouseY) {
                        if (!screen.getWindows().isEmpty()) {
                            return List.of();
                        }
                        // Progress bar only (25x9 at 86,38); the up arrow is decorative.
                        return List.of(IGuiClickableArea.createBasic(86, 38, 25, 9, ChargingRecipeCategory.TYPE));
                    }
                });
        registration.addGuiContainerHandler(MultiLineChargingScreen.class,
                new IGuiContainerHandler<MultiLineChargingScreen>() {
                    @Override
                    public Collection<IGuiClickableArea> getGuiClickableAreas(
                            MultiLineChargingScreen screen, double mouseX, double mouseY) {
                        if (!screen.getWindows().isEmpty()) {
                            return List.of();
                        }
                        int lines = screen.getChargeLines();
                        int startX = ChargingFactoryTile.laneStartXFor(lines);
                        List<IGuiClickableArea> areas = new ArrayList<>(lines);
                        for (int i = 0; i < lines; i++) {
                            // Exact 8x20 down-arrow progress widget, centred under its lane.
                            areas.add(IGuiClickableArea.createBasic(
                                    startX + i * ChargingFactoryTile.CHARGER_LANE_PITCH
                                            + ChargingFactoryTile.CHARGER_ARROW_X_OFFSET,
                                    ChargingFactoryTile.CHARGER_ARROW_Y, 8, 20,
                                    ChargingRecipeCategory.TYPE));
                        }
                        return areas;
                    }
                });
        registration.addGuiContainerHandler(ChargingFactoryScreen.class,
                new IGuiContainerHandler<ChargingFactoryScreen>() {
                    @Override
                    public Collection<IGuiClickableArea> getGuiClickableAreas(
                            ChargingFactoryScreen screen, double mouseX, double mouseY) {
                        if (!screen.getWindows().isEmpty()) {
                            return List.of();
                        }
                        // Exact 32x8 right-pointing progress arrow; its x moves
                        // with the Capacity Expansion columns (114 default).
                        int expansionLevel = screen.getTileEntity().getDisplayExpansionLevel();
                        return List.of(IGuiClickableArea.createBasic(
                                ChargingFactoryTile.craftArrowX(expansionLevel),
                                ChargingFactoryTile.CRAFT_ARROW_Y,
                                ChargingFactoryTile.CRAFT_ARROW_WIDTH, 8,
                                ChargingCraftingRecipeCategory.TYPE));
                    }
                });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new ChargingTransferInfo(ModRegistry.CHARGING_MENU.get()));
        ModRegistry.CHARGING_MULTI_MENUS.values().forEach(menu ->
                registration.addRecipeTransferHandler(new ChargingTransferInfo(menu.get())));
        registration.addRecipeTransferHandler(new ChargingCraftingTransferInfo());
    }
}
