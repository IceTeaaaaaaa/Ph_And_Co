package com.bruno.ph_and_co.datagen;

import com.bruno.ph_and_co.recipe.ChanceResult;
import com.bruno.ph_and_co.recipe.ForgingPressRecipe;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ForgingPressRecipeBuilder implements RecipeBuilder {

    private Ingredient ingredient = Ingredient.EMPTY;
    private Ingredient mold = Ingredient.EMPTY;
    private final List<ChanceResult> results = new ArrayList<>();
    private final Map<String, Criterion<?>> criteria = new LinkedHashMap<>();

    public static ForgingPressRecipeBuilder builder() {
        return new ForgingPressRecipeBuilder();
    }

    public ForgingPressRecipeBuilder require(Ingredient ingredient) {
        this.ingredient = ingredient;
        return this;
    }

    public ForgingPressRecipeBuilder require(Item item) {
        this.ingredient = Ingredient.of(item);
        return this;
    }

    public ForgingPressRecipeBuilder mold(Ingredient mold) {
        this.mold = mold;
        return this;
    }

    public ForgingPressRecipeBuilder mold(Item moldItem) {
        this.mold = Ingredient.of(moldItem);
        return this;
    }

    public ForgingPressRecipeBuilder output(ItemStack stack, float chance) {
        this.results.add(new ChanceResult(stack, chance));
        return this;
    }

    public ForgingPressRecipeBuilder output(Item item, int count) {
        return output(new ItemStack(item, count), 1.0f);
    }

    @Override
    public @NotNull ForgingPressRecipeBuilder unlockedBy(@NotNull String name, @NotNull Criterion<?> criterion) {
        this.criteria.put(name, criterion);
        return this;
    }

    @Override
    public @NotNull ForgingPressRecipeBuilder group(@Nullable String groupName) {
        return this;
    }

    @Override
    public @NotNull Item getResult() {
        return results.isEmpty() ? Items.AIR : results.getFirst().stack().getItem();
    }

    @Override
    public void save(@NotNull RecipeOutput output, @NotNull ResourceLocation id) {
        Advancement.Builder advancement = output.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                .rewards(AdvancementRewards.Builder.recipe(id))
                .requirements(AdvancementRequirements.Strategy.OR);
        this.criteria.forEach(advancement::addCriterion);

        ForgingPressRecipe recipe = new ForgingPressRecipe(ingredient, mold, List.copyOf(results));
        output.accept(id, recipe, advancement.build(id.withPrefix("recipes/")));
    }
}
