package com.factoryage.powahchargingfactory.client.jei;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * A multi-input Powah energizing recipe as displayed for our crafting factory.
 * Built from RecipeManager at JEI reload time so datapack and KubeJS recipes
 * are included exactly like they are on the server.
 */
public record ChargingCraftingJeiRecipe(ResourceLocation id, List<Ingredient> ingredients, ItemStack result,
                                        long energyFe) {
}
