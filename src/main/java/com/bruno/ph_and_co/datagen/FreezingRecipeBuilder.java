package com.bruno.ph_and_co.datagen;

import com.bruno.ph_and_co.recipe.FreezingRecipe;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public class FreezingRecipeBuilder implements RecipeBuilder {
    private final Ingredient ingredient;
    private final ItemStack result;
    private final int cookingTime;
    private final float requiredMaxTemp;
    private final Map<String, Criterion<?>> criteria = new LinkedHashMap<>();

    public FreezingRecipeBuilder(Ingredient ingredient, ItemStack result, int cookingTime, float requiredMaxTemp) {
        this.ingredient = ingredient;
        this.result = result;
        this.cookingTime = cookingTime;
        this.requiredMaxTemp = requiredMaxTemp;
    }

    public static FreezingRecipeBuilder freezing(Ingredient ingredient, ItemStack result, int cookingTime, float requiredMaxTemp) {
        return new FreezingRecipeBuilder(ingredient, result, cookingTime, requiredMaxTemp);
    }

    @Override
    public FreezingRecipeBuilder unlockedBy(String name, Criterion<?> criterion) {
        this.criteria.put(name, criterion);
        return this;
    }

    @Override
    public FreezingRecipeBuilder group(@Nullable String groupName) {
        return this;
    }

    @Override
    public Item getResult() {
        return result.getItem();
    }

    @Override
    public void save(RecipeOutput recipeOutput, ResourceLocation id) {
        Advancement.Builder advancement = recipeOutput.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                .rewards(AdvancementRewards.Builder.recipe(id))
                .requirements(AdvancementRequirements.Strategy.OR);
        this.criteria.forEach(advancement::addCriterion);

        FreezingRecipe recipe = new FreezingRecipe(ingredient, result, cookingTime, requiredMaxTemp);
        // Salva na pasta data/ph_and_co/recipe/freezing/
        recipeOutput.accept(id, recipe, advancement.build(id.withPrefix("recipe/freezing/")));
    }
}