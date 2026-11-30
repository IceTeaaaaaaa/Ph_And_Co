package com.bruno.ph_and_co.integration.emi;

import com.bruno.ph_and_co.recipe.ChanceResult;
import com.bruno.ph_and_co.recipe.ForgingPressRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;

public class ForgingPressEmiRecipe implements EmiRecipe {

    private final ResourceLocation id;
    private final EmiIngredient plateInput;
    private final EmiIngredient moldInput;
    private final List<EmiIngredient> inputs;
    private final List<EmiStack> outputs;

    public ForgingPressEmiRecipe(RecipeHolder<ForgingPressRecipe> holder) {
        this.id = holder.id();
        ForgingPressRecipe recipe = holder.value();
        this.plateInput = EmiIngredient.of(recipe.ingredient());
        this.moldInput = EmiIngredient.of(recipe.mold());
        this.inputs = List.of(plateInput, moldInput);

        this.outputs = new ArrayList<>();
        for (ChanceResult chanceResult : recipe.results()) {
            EmiStack stack = EmiStack.of(chanceResult.stack());
            if (chanceResult.chance() < 1.0f) {
                stack.setChance(chanceResult.chance());
            }
            this.outputs.add(stack);
        }
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return PhAndCoEmiPlugin.FORGING_PRESS_CATEGORY;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiIngredient> getCatalysts() {
        return List.of(moldInput);
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 134;
    }

    @Override
    public int getDisplayHeight() {
        return 52;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // Heated Plate input slot (on depot/belt)
        widgets.addSlot(plateInput, 14, 26);

        // Attached 3D Mold slot (above the press arrow)
        widgets.addSlot(moldInput, 48, 4)
                .appendTooltip(Component.translatable("tooltip.ph_and_co.forging_press.mold_kept"));

        // Pressing arrow
        widgets.addFillingArrow(45, 26, 1500);

        // Outputs
        for (int i = 0; i < outputs.size(); i++) {
            int x = 86 + (i * 18);
            widgets.addSlot(outputs.get(i), x, 26).recipeContext(this);
        }
    }
}
