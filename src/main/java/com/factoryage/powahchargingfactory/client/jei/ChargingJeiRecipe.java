package com.factoryage.powahchargingfactory.client.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** A single-input Powah energizing recipe shown in the Charging Factory JEI category. */
public record ChargingJeiRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, long energyFe) {
}
