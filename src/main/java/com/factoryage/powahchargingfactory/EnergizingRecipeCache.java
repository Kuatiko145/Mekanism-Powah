package com.factoryage.powahchargingfactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import owmii.powah.block.energizing.EnergizingRecipe;
import owmii.powah.recipe.Recipes;

/**
 * Immutable, shared snapshot of the Powah energizing recipes for one
 * {@link RecipeManager}.
 *
 * <p>The old per-tick hot paths called {@code getAllRecipesFor} for every
 * lookup: the charging factory did it twice per active lane per tick, the
 * crafting factory scanned every recipe (and allocated an input-count array
 * for each) on every idle tick. This snapshot is built once per recipe reload
 * and then only does map/list lookups. Multi-ingredient recipes keep their
 * original order; single-ingredient recipes are indexed by input item (the
 * standard {@link Ingredient#getItems()} contract) so an idle lane holding an
 * unprocessable item costs one map miss instead of a full recipe scan.
 *
 * <p>Cache lifetime is tied to the {@link RecipeManager} instance. NeoForge
 * creates a new manager for every datapack / KubeJS reload, so a reload
 * automatically rebuilds the snapshot.
 */
final class EnergizingRecipeCache {

    /** Multi-ingredient crafting recipe with all result/energy metadata precomputed. */
    static final class CraftingRecipe {
        final RecipeHolder<EnergizingRecipe> holder;
        final List<Ingredient> ingredients;
        final ItemStack result;
        final int resultCount;
        final long scaledEnergy;

        CraftingRecipe(RecipeHolder<EnergizingRecipe> holder, List<Ingredient> ingredients,
                       ItemStack result, long scaledEnergy) {
            this.holder = holder;
            this.ingredients = ingredients;
            this.result = result;
            this.resultCount = result.getCount();
            this.scaledEnergy = scaledEnergy;
        }
    }

    /** Single-ingredient charging recipe with precomputed result/energy metadata. */
    static final class ChargingRecipe {
        final RecipeHolder<EnergizingRecipe> holder;
        final Ingredient ingredient;
        final ItemStack result;
        final int resultCount;
        final long scaledEnergy;

        ChargingRecipe(RecipeHolder<EnergizingRecipe> holder, Ingredient ingredient,
                       ItemStack result, long scaledEnergy) {
            this.holder = holder;
            this.ingredient = ingredient;
            this.result = result;
            this.resultCount = result.getCount();
            this.scaledEnergy = scaledEnergy;
        }
    }

    private static final Object LOCK = new Object();
    private static volatile EnergizingRecipeCache cached;

    final RecipeManager manager;
    final List<CraftingRecipe> crafting;
    final List<ChargingRecipe> charging;
    final Map<ResourceLocation, CraftingRecipe> craftingById;
    final Map<ResourceLocation, ChargingRecipe> chargingById;
    private final Map<Item, List<ChargingRecipe>> chargingByItem;
    /** Recipes whose Ingredient#getItems is empty (custom ingredients) — scanned as a fallback. */
    private final List<ChargingRecipe> chargingFallback;

    private EnergizingRecipeCache(RecipeManager manager, List<CraftingRecipe> crafting,
                                  List<ChargingRecipe> charging,
                                  Map<ResourceLocation, CraftingRecipe> craftingById,
                                  Map<ResourceLocation, ChargingRecipe> chargingById,
                                  Map<Item, List<ChargingRecipe>> chargingByItem,
                                  List<ChargingRecipe> chargingFallback) {
        this.manager = manager;
        this.crafting = crafting;
        this.charging = charging;
        this.craftingById = craftingById;
        this.chargingById = chargingById;
        this.chargingByItem = chargingByItem;
        this.chargingFallback = chargingFallback;
    }

    /**
     * Returns the snapshot for {@code level}'s current recipe manager. Called on
     * the server tick thread; the volatile fast path is a single identity check.
     */
    static EnergizingRecipeCache get(Level level) {
        RecipeManager manager = level.getRecipeManager();
        EnergizingRecipeCache snapshot = cached;
        if (snapshot != null && snapshot.manager == manager) {
            return snapshot;
        }
        synchronized (LOCK) {
            snapshot = cached;
            if (snapshot != null && snapshot.manager == manager) {
                return snapshot;
            }
            snapshot = build(level, manager);
            cached = snapshot;
            return snapshot;
        }
    }

    private static EnergizingRecipeCache build(Level level, RecipeManager manager) {
        List<CraftingRecipe> crafting = new ArrayList<>();
        List<ChargingRecipe> charging = new ArrayList<>();
        Map<ResourceLocation, CraftingRecipe> craftingById = new LinkedHashMap<>();
        Map<ResourceLocation, ChargingRecipe> chargingById = new LinkedHashMap<>();
        Map<Item, List<ChargingRecipe>> chargingByItem = new LinkedHashMap<>();
        List<ChargingRecipe> chargingFallback = new ArrayList<>();

        Collection<RecipeHolder<EnergizingRecipe>> all = manager.getAllRecipesFor(Recipes.ENERGIZING.get());
        for (RecipeHolder<EnergizingRecipe> holder : all) {
            EnergizingRecipe recipe = holder.value();
            List<Ingredient> ingredients = recipe.getIngredients();
            if (ingredients == null || ingredients.isEmpty()) {
                continue;
            }
            ItemStack result = recipe.getResultItem(level.registryAccess());
            if (result.isEmpty() || result.getCount() <= 0) {
                continue;
            }
            long scaledEnergy = recipe.getScaledEnergy();
            int count = ingredients.size();
            if (count == 1) {
                ChargingRecipe entry = new ChargingRecipe(holder, ingredients.get(0),
                        result.copy(), scaledEnergy);
                charging.add(entry);
                chargingById.put(holder.id(), entry);
                LinkedHashSet<Item> items = new LinkedHashSet<>();
                for (ItemStack candidate : entry.ingredient.getItems()) {
                    if (!candidate.isEmpty()) {
                        items.add(candidate.getItem());
                    }
                }
                if (items.isEmpty()) {
                    chargingFallback.add(entry);
                } else {
                    for (Item item : items) {
                        chargingByItem.computeIfAbsent(item, ignored -> new ArrayList<>(2)).add(entry);
                    }
                }
            } else if (count <= ChargingFactoryTile.MAX_INPUT_SLOTS) {
                CraftingRecipe entry = new CraftingRecipe(holder, List.copyOf(ingredients),
                        result.copy(), scaledEnergy);
                crafting.add(entry);
                craftingById.put(holder.id(), entry);
            }
        }
        return new EnergizingRecipeCache(manager, List.copyOf(crafting), List.copyOf(charging),
                Map.copyOf(craftingById), Map.copyOf(chargingById), chargingByItem, List.copyOf(chargingFallback));
    }

    CraftingRecipe craftingById(ResourceLocation id) {
        return this.craftingById.get(id);
    }

    ChargingRecipe chargingById(ResourceLocation id) {
        return this.chargingById.get(id);
    }

    List<ChargingRecipe> chargingCandidates(ItemStack stack) {
        List<ChargingRecipe> candidates = this.chargingByItem.get(stack.getItem());
        return candidates == null ? List.of() : candidates;
    }

    List<ChargingRecipe> chargingFallback() {
        return this.chargingFallback;
    }
}
