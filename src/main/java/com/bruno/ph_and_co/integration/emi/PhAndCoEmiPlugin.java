package com.bruno.ph_and_co.integration.emi;

import com.bruno.ph_and_co.block.ModBlocks;
import com.bruno.ph_and_co.item.ModItems;
import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.recipe.ForgingPressRecipe;
import com.bruno.ph_and_co.recipe.ModRecipes;
import com.bruno.ph_and_co.recipe.MortarRecipe;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

@EmiEntrypoint
public class PhAndCoEmiPlugin implements EmiPlugin {

    public static final ResourceLocation MORTAR_ID = ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "mortar");
    public static final EmiRecipeCategory MORTAR_CATEGORY = new EmiRecipeCategory(MORTAR_ID, EmiStack.of(ModItems.MORTAR.get()));

    public static final ResourceLocation FORGING_PRESS_ID = ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "forging_press");
    public static final EmiRecipeCategory FORGING_PRESS_CATEGORY = new EmiRecipeCategory(FORGING_PRESS_ID, EmiStack.of(ModBlocks.FORGING_PRESS.get()));

    @Override
    public void register(EmiRegistry registry) {

        registry.addCategory(MORTAR_CATEGORY);
        registry.addWorkstation(MORTAR_CATEGORY, EmiStack.of(ModItems.MORTAR.get()));

        registry.addCategory(FORGING_PRESS_CATEGORY);
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModBlocks.FORGING_PRESS.get()));
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModItems.COMPONENT_MOLD.get()));
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModItems.SWORD_BLADE_MOLD.get()));
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModItems.PICKAXE_HEAD_MOLD.get()));
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModItems.AXE_HEAD_MOLD.get()));
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModItems.SHOVEL_HEAD_MOLD.get()));
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModItems.HOE_HEAD_MOLD.get()));
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModItems.NAIL_MOLD.get()));
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModItems.SCREW_MOLD.get()));
        registry.addWorkstation(FORGING_PRESS_CATEGORY, EmiStack.of(ModItems.PIPING_MOLD.get()));

        RecipeManager manager = registry.getRecipeManager();
        for (RecipeHolder<MortarRecipe> recipe : manager.getAllRecipesFor(ModRecipes.MORTAR_TYPE.get())) {
            registry.addRecipe(new MortarEmiRecipe(recipe));
        }

        for (RecipeHolder<ForgingPressRecipe> recipe : manager.getAllRecipesFor(ModRecipes.FORGING_PRESS_TYPE.get())) {
            registry.addRecipe(new ForgingPressEmiRecipe(recipe));
        }
    }
}
