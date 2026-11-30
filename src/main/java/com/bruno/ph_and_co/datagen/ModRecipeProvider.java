package com.bruno.ph_and_co.datagen;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.block.ModBlocks;
import com.bruno.ph_and_co.block.ModFluids;
import com.bruno.ph_and_co.item.ModItems;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.mixer.CompactingRecipe;
import com.simibubi.create.content.kinetics.mixer.MixingRecipe;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.kinetics.saw.CuttingRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.IConditionBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.NotNull;


import java.util.concurrent.CompletableFuture;


public class ModRecipeProvider extends RecipeProvider implements IConditionBuilder {

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    private Item getExternalItem(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    @Override
    protected void buildRecipes(@NotNull RecipeOutput output) {

        //-------------------------------------------------
        //FREEZING RECIPES
        //-------------------------------------------------

        FreezingRecipeBuilder.freezing(
                        Ingredient.of(Items.WATER_BUCKET),
                        new ItemStack(Items.ICE),
                        100, // Tempo de congelamento em ticks
                        -15.0f // Temperatura máxima exigida (-15 graus ou mais frio)
                )
                .unlockedBy("has_water_bucket", has(Items.WATER_BUCKET))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "ice_from_freezing"));

        FreezingRecipeBuilder.freezing(
                        Ingredient.of(ModFluids.HOT_WATER.bucket().get()),
                        new ItemStack(Items.WATER_BUCKET),
                        60,
                        20.0f
                )
                .unlockedBy("has_hot_water_bucket", has(ModFluids.HOT_WATER.bucket().get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "cool_hot_water_bucket"));


        //-------------------------------------------------
        //MORTAR RECIPES
        //-------------------------------------------------

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.MORTAR.get())
                .requires(ModItems.MORTAR_BASE.get(), 1)
                .requires(ModItems.PESTLE.get(), 1)
                .unlockedBy("has_basalt", has(Items.BASALT))
                .save(output, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/mortar"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("ph_and_co:mortar_base"))
                .pattern("   ").pattern("A A").pattern(" A ")
                .define('A', Items.SMOOTH_BASALT)
                .unlockedBy("has_basalt", has(Items.BASALT))
                .save(output, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/mortar_base"));

        MortarRecipeBuilder.builder()
                // Input
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SILICA.get()), 9))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SALT.get()), 3))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.CALCIUM.get()), 2))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.MAGNESIUM.get()), 1))

                // Output
                .addOutput(new ItemStack(ModItems.GLASS_POWDER.get(), 3), 1.0f)

                // Process Time(Ticks)
                .setTime(20)

                // UnlockedBy
                .unlockedBy("has_silica", has(ModItems.SILICA.get()))

                // Save
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/glass_powder_full_recipe"));

        MortarRecipeBuilder.builder()

                .addInput(new SizedIngredient(Ingredient.of(ModItems.SILICA.get()), 1))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SHATTERED_GLASS.get()), 1))

                .addOutput(new ItemStack(ModItems.GLASS_POWDER.get(), 1), 1.0f)
                .setTime(15)

                .unlockedBy("has_shattered_glass", has(ModItems.SHATTERED_GLASS.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/glass_powder_from_shattered"));

        MortarRecipeBuilder.builder()

                .addInput(new SizedIngredient(Ingredient.of(Tags.Items.SANDS), 3))

                .addOutput(new ItemStack(ModItems.SILICA.get(), 4), 1.0f)
                .setTime(15)

                .unlockedBy("has_sand", has(ItemTags.SAND))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/silica_from_sands"));

        MortarRecipeBuilder.builder()

                .addInput(new SizedIngredient(Ingredient.of(Items.QUARTZ), 1))

                .addOutput(new ItemStack(ModItems.SILICA.get(), 2), 1.0f)
                .addOutput(new ItemStack(ModItems.SILICA.get(), 1), 0.5f)
                .setTime(15)

                .unlockedBy("has_quartz", has(Items.QUARTZ))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/silica_from_quartz"));

        MortarRecipeBuilder.builder()

                .addInput(new SizedIngredient(Ingredient.of(Tags.Items.GLASS_BLOCKS), 1))

                .addOutput(new ItemStack(ModItems.SHATTERED_GLASS.get(), 5), 1.0f)
                .setTime(20)

                .unlockedBy("has_glass", has(Items.GLASS))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/glass_shatter_from_block"));

        MortarRecipeBuilder.builder()

                .addInput(new SizedIngredient(Ingredient.of(Items.BLAZE_ROD), 1))

                .addOutput(new ItemStack(Items.BLAZE_POWDER, 3), 1.0f)
                .addOutput(new ItemStack(Items.BLAZE_POWDER, 1), 0.3f)
                .setTime(15)

                .unlockedBy("has_blaze_rod", has(Items.BLAZE_ROD))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/blaze_powder_from_mortar"));


        net.minecraft.core.registries.BuiltInRegistries.ITEM.holders().forEach(holder -> {
            ResourceLocation id = holder.key().location();

            if (id.getNamespace().equals("minecraft") && (id.getPath().endsWith("flower")
                    || id.getPath().contains("tulip") || id.getPath().contains("lily")
                    || id.getPath().contains("poppy") || id.getPath().contains("allium")
                    || id.getPath().contains("bluet") || id.getPath().contains("dandelion")
                    || id.getPath().contains("oxeye") || id.getPath().contains("rose")
                    || id.getPath().contains("lilac") || id.getPath().contains("orchid")
                    || id.getPath().contains("peony"))) {
                Item flowerItem = holder.value();

                Item correspondingDye = switch (id.getPath()) {
                    case "dandelion", "sunflower" -> Items.YELLOW_DYE;
                    case "poppy", "red_tulip", "rose_bush" -> Items.RED_DYE;
                    case "cornflower" -> Items.BLUE_DYE;
                    case "allium", "lilac" -> Items.MAGENTA_DYE;
                    case "azure_bluet", "white_tulip", "lily_of_the_valley" -> Items.WHITE_DYE;
                    case "orange_tulip", "torchflower" -> Items.ORANGE_DYE;
                    case "blue_orchid" -> Items.LIGHT_BLUE_DYE;
                    case "pink_tulip", "peony" -> Items.PINK_DYE;
                    case "oxeye_daisy" -> Items.LIGHT_GRAY_DYE;
                    case "wither_rose" -> Items.BLACK_DYE;
                    case "chorus_flower" -> Items.PURPLE_DYE;
                    default -> Items.GREEN_DYE;
                };

                MortarRecipeBuilder.builder()
                        .addInput((new SizedIngredient(Ingredient.of(ModItems.SILICA.get()), 1)))
                        .addInput(new SizedIngredient(Ingredient.of(flowerItem), 1))
                        .addOutput(new ItemStack(correspondingDye, 4), 1.0f)
                        .setTime(15)
                        .unlockedBy("has_flower", has(flowerItem))
                        .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/mortar_dye_" + id.getPath()));
            }
        });

        MortarRecipeBuilder.builder()

                .addInput(new SizedIngredient(Ingredient.of(Items.CHARCOAL), 1))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SULFUR), 1))
                .addInput(new SizedIngredient(Ingredient.of(Items.BONE_MEAL), 4))

                .addOutput(new ItemStack(Items.GUNPOWDER, 2), 1.0f)
                .setTime(20)

                .unlockedBy("has_sulfur", has(ModItems.SULFUR))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/gunpowder_from_sulfur"));

        MortarRecipeBuilder.builder()
                .addInput(new SizedIngredient(Ingredient.of(Items.SUNFLOWER), 1))
                .addOutput(new ItemStack(ModItems.SUNFLOWER_SEEDS.get(), 4), 1.0f)
                .setTime(15)
                .unlockedBy("has_sunflower", has(Items.SUNFLOWER))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/sunflower_seeds_from_sunflower"));

        MortarRecipeBuilder.builder()
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SUNFLOWER_SEEDS.get()), 10))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.GLASS_JAR.get()), 1))
                .addOutput(new ItemStack(ModItems.SUNFLOWER_OIL_JAR.get(), 1), 1.0f)
                .setTime(40)
                .unlockedBy("has_sunflower_seeds", has(ModItems.SUNFLOWER_SEEDS.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/sunflower_oil_jar"));

        MortarRecipeBuilder.builder()
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SUNFLOWER_SEEDS.get()), 25))
                .addInput(new SizedIngredient(Ingredient.of(Items.BUCKET), 1))
                .addOutput(new ItemStack(ModItems.SUNFLOWER_OIL_BUCKET.get(), 1), 1.0f)
                .setTime(100)
                .unlockedBy("has_sunflower_seeds", has(ModItems.SUNFLOWER_SEEDS.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/sunflower_oil_bucket"));

        MortarRecipeBuilder.builder()
                .addInput(new SizedIngredient(Ingredient.of(ModItems.WATER_JAR.get()), 1))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SALT.get()), 1))
                .addOutput(new ItemStack(ModItems.BRINE_JAR.get(), 1), 1.0f)
                .setTime(20)
                .unlockedBy("has_salt", has(ModItems.SALT.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/brine_jar"));

        MortarRecipeBuilder.builder()
                .addInput(new SizedIngredient(Ingredient.of(Items.WATER_BUCKET), 1))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SALT.get()), 3))
                .addOutput(new ItemStack(ModItems.BRINE_BUCKET.get(), 1), 1.0f)
                .setTime(50)
                .unlockedBy("has_salt", has(ModItems.SALT.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/brine_bucket"));

        // Sulfur & Acid Mortar Recipes
        MortarRecipeBuilder.builder()
                .addInput(new SizedIngredient(Ingredient.of(Items.NETHERRACK), 2))
                .addInput(new SizedIngredient(Ingredient.of(Items.COAL), 1))
                .addOutput(new ItemStack(ModItems.SULFUR.get(), 2), 1.0f)
                .addOutput(new ItemStack(ModItems.SULFUR.get(), 1), 0.5f)
                .setTime(25)
                .unlockedBy("has_netherrack", has(Items.NETHERRACK))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/sulfur_from_netherrack"));

        MortarRecipeBuilder.builder()
                .addInput(new SizedIngredient(Ingredient.of(Items.WATER_BUCKET), 1))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SULFUR.get()), 3))
                .addInput(new SizedIngredient(Ingredient.of(Items.BLAZE_POWDER), 1))
                .addOutput(new ItemStack(ModFluids.SULFURIC_ACID.bucket().get(), 1), 1.0f)
                .setTime(60)
                .unlockedBy("has_sulfur", has(ModItems.SULFUR.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/sulfuric_acid_bucket"));

        MortarRecipeBuilder.builder()
                .addInput(new SizedIngredient(Ingredient.of(ModFluids.SULFURIC_ACID.bucket().get()), 1))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SALT.get()), 3))
                .addOutput(new ItemStack(ModFluids.HYDROCHLORIC_ACID.bucket().get(), 1), 1.0f)
                .setTime(60)
                .unlockedBy("has_sulfuric_acid", has(ModFluids.SULFURIC_ACID.bucket().get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/hydrochloric_acid_bucket"));

        MortarRecipeBuilder.builder()
                .addInput(new SizedIngredient(Ingredient.of(ModItems.BRINE_BUCKET.get()), 1))
                .addInput(new SizedIngredient(Ingredient.of(ModItems.SULFUR.get()), 2))
                .addInput(new SizedIngredient(Ingredient.of(Items.BLAZE_POWDER), 1))
                .addOutput(new ItemStack(ModFluids.HYDROCHLORIC_ACID.bucket().get(), 1), 1.0f)
                .setTime(60)
                .unlockedBy("has_brine_bucket", has(ModItems.BRINE_BUCKET.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "mortar/hydrochloric_acid_bucket_from_brine"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.BRINE_JAR.get())
                .requires(ModItems.WATER_JAR.get(), 1)
                .requires(ModItems.SALT.get(), 1)
                .unlockedBy("has_salt", has(ModItems.SALT.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/brine_jar"));

        // =====================================================================
        // CREATE KINETICS OVERRIDES
        // =====================================================================

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:mechanical_press"))
                .pattern(" A ").pattern("BCB").pattern(" D ")
                .define('A', getExternalItem("create:shaft"))
                .define('B', ModItems.NAIL.get())
                .define('C', getExternalItem("create:andesite_casing"))
                .define('D', Items.IRON_BLOCK)
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/mechanical_press"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.FORGING_PRESS.get())
                .pattern("EAE").pattern("BCB").pattern(" D ")
                .define('A', getExternalItem("create:shaft"))
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', getExternalItem("create:brass_casing"))
                .define('D', getExternalItem("overgeared:steel_block"))
                .define('E', ModItems.SOPHISTICATED_COMPONENT.get())
                .unlockedBy("has_brass_casing", has(getExternalItem("create:brass_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/forging_press"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.HEAVY_TANK.get())
                .pattern("SBS").pattern("RCR").pattern("SBS")
                .define('B', ModItems.REINFORCED_STEEL_PLATE.get())
                .define('S', ModItems.NAIL_STEEL.get())
                .define('C', Items.BARREL)
                .define('R', ModItems.REINFORCED_GLASS.get())
                .unlockedBy("has_reinforced_steel_plate", has(ModItems.REINFORCED_STEEL_PLATE.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/heavy_tank"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.HEAVY_TANK.get())
                .pattern(" B ").pattern("RTR").pattern(" B ")
                .define('B', ModItems.REINFORCED_STEEL_PLATE.get())
                .define('T', getExternalItem("create:fluid_tank"))
                .define('R', ModItems.REINFORCED_GLASS.get())
                .unlockedBy("has_reinforced_steel_plate", has(ModItems.REINFORCED_STEEL_PLATE.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/heavy_tank_from_fluid_tank"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.COMPONENT_MOLD.get())
                .pattern("B B").pattern("SCS").pattern("SSS")
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', ModItems.RUDIMENTARY_COMPONENT.get())
                .define('S', getExternalItem("overgeared:steel_plate"))
                .unlockedBy("has_steel_plate", has(getExternalItem("overgeared:steel_plate")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/component_mold"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SWORD_BLADE_MOLD.get())
                .pattern("B B").pattern("SCS").pattern("SSS")
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', getExternalItem("overgeared:iron_sword_blade"))
                .define('S', getExternalItem("overgeared:steel_plate"))
                .unlockedBy("has_steel_plate", has(getExternalItem("overgeared:steel_plate")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/sword_blade_mold"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.PICKAXE_HEAD_MOLD.get())
                .pattern("B B").pattern("SCS").pattern("SSS")
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', getExternalItem("overgeared:iron_pickaxe_head"))
                .define('S', getExternalItem("overgeared:steel_plate"))
                .unlockedBy("has_steel_plate", has(getExternalItem("overgeared:steel_plate")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/pickaxe_head_mold"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.AXE_HEAD_MOLD.get())
                .pattern("B B").pattern("SCS").pattern("SSS")
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', getExternalItem("overgeared:iron_axe_head"))
                .define('S', getExternalItem("overgeared:steel_plate"))
                .unlockedBy("has_steel_plate", has(getExternalItem("overgeared:steel_plate")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/axe_head_mold"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SHOVEL_HEAD_MOLD.get())
                .pattern("B B").pattern("SCS").pattern("SSS")
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', getExternalItem("overgeared:iron_shovel_head"))
                .define('S', getExternalItem("overgeared:steel_plate"))
                .unlockedBy("has_steel_plate", has(getExternalItem("overgeared:steel_plate")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/shovel_head_mold"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HOE_HEAD_MOLD.get())
                .pattern("B B").pattern("SCS").pattern("SSS")
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', getExternalItem("overgeared:iron_hoe_head"))
                .define('S', getExternalItem("overgeared:steel_plate"))
                .unlockedBy("has_steel_plate", has(getExternalItem("overgeared:steel_plate")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/hoe_head_mold"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.NAIL_MOLD.get())
                .pattern("B B").pattern("SCS").pattern("SSS")
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', ModItems.NAIL_STEEL.get())
                .define('S', getExternalItem("overgeared:steel_plate"))
                .unlockedBy("has_steel_plate", has(getExternalItem("overgeared:steel_plate")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/nail_mold"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SCREW_MOLD.get())
                .pattern("B B").pattern("SCS").pattern("SSS")
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', ModItems.BRASS_SCREW.get())
                .define('S', getExternalItem("overgeared:steel_plate"))
                .unlockedBy("has_steel_plate", has(getExternalItem("overgeared:steel_plate")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/screw_mold"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.PIPING_MOLD.get())
                .pattern("B B").pattern("SCS").pattern("SSS")
                .define('B', ModItems.BRASS_SCREW.get())
                .define('C', getExternalItem("create:fluid_pipe"))
                .define('S', getExternalItem("overgeared:steel_plate"))
                .unlockedBy("has_steel_plate", has(getExternalItem("overgeared:steel_plate")))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/piping_mold"));

        // =====================================================================
        // SILVER STORAGE BLOCKS, INGOTS & NUGGETS
        // =====================================================================
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RAW_SILVER_BLOCK.get())
                .pattern("RRR").pattern("RRR").pattern("RRR")
                .define('R', ModItems.RAW_SILVER.get())
                .unlockedBy("has_raw_silver", has(ModItems.RAW_SILVER.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/raw_silver_block"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.RAW_SILVER.get(), 9)
                .requires(ModBlocks.RAW_SILVER_BLOCK.get())
                .unlockedBy("has_raw_silver_block", has(ModBlocks.RAW_SILVER_BLOCK.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/raw_silver_from_block"));

        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SILVER_BLOCK.get())
                .pattern("SSS").pattern("SSS").pattern("SSS")
                .define('S', ModItems.SILVER_INGOT.get())
                .unlockedBy("has_silver_ingot", has(ModItems.SILVER_INGOT.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/silver_block"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.SILVER_INGOT.get(), 9)
                .requires(ModBlocks.SILVER_BLOCK.get())
                .unlockedBy("has_silver_block", has(ModBlocks.SILVER_BLOCK.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/silver_ingot_from_block"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SILVER_INGOT.get())
                .pattern("NNN").pattern("NNN").pattern("NNN")
                .define('N', ModItems.SILVER_NUGGET.get())
                .unlockedBy("has_silver_nugget", has(ModItems.SILVER_NUGGET.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/silver_ingot_from_nuggets"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.SILVER_NUGGET.get(), 9)
                .requires(ModItems.SILVER_INGOT.get())
                .unlockedBy("has_silver_ingot", has(ModItems.SILVER_INGOT.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/silver_nuggets_from_ingot"));

        // =====================================================================
        // RADIATORS, HEAVY FLUID PIPES & HEAVY MECHANICAL PUMP
        // =====================================================================
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.COPPER_RADIATOR.get())
                .pattern("NPN").pattern("PIP").pattern("NPN")
                .define('N', ModItems.NAIL.get())
                .define('P', ModItems.COPPER_PIPING.get())
                .define('I', Items.IRON_BARS)
                .unlockedBy("has_copper_piping", has(ModItems.COPPER_PIPING.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/copper_radiator"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.SILVER_RADIATOR.get())
                .pattern("SPS").pattern("PRP").pattern("SPS")
                .define('S', ModItems.BRASS_SCREW.get())
                .define('P', ModItems.SILVER_PIPING.get())
                .define('R', ModBlocks.COPPER_RADIATOR.get())
                .unlockedBy("has_silver_piping", has(ModItems.SILVER_PIPING.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/silver_radiator"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.GOLD_RADIATOR.get())
                .pattern("SPS").pattern("PRP").pattern("SPS")
                .define('S', ModItems.NAIL_STEEL.get())
                .define('P', ModItems.GOLD_PIPING.get())
                .define('R', ModBlocks.SILVER_RADIATOR.get())
                .unlockedBy("has_gold_piping", has(ModItems.GOLD_PIPING.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/gold_radiator"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.HEAVY_FLUID_PIPE.get(), 4)
                .pattern(" S ").pattern("PCP").pattern(" S ")
                .define('S', getExternalItem("overgeared:steel_plate"))
                .define('P', ModItems.COPPER_PIPING.get())
                .define('C', ModItems.BRASS_SCREW.get())
                .unlockedBy("has_copper_piping", has(ModItems.COPPER_PIPING.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/heavy_fluid_pipe"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.HEAVY_PUMP.get())
                .pattern(" C ").pattern("SPS").pattern(" G ")
                .define('C', ModItems.SOPHISTICATED_COMPONENT.get())
                .define('S', ModItems.REINFORCED_STEEL_PLATE.get())
                .define('P', ModBlocks.HEAVY_FLUID_PIPE.get())
                .define('G', getExternalItem("create:cogwheel"))
                .unlockedBy("has_heavy_fluid_pipe", has(ModBlocks.HEAVY_FLUID_PIPE.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "simple_crafting/heavy_pump"));

        // =====================================================================
        // FORGING PRESS RECIPES
        // =====================================================================
        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_COPPER_PLATE.get())
                .mold(ModItems.COMPONENT_MOLD.get())
                .output(ModItems.RUDIMENTARY_COMPONENT.get(), 4)
                .unlockedBy("has_component_mold", has(ModItems.COMPONENT_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/rudimentary_component"));

        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_IRON_PLATE.get())
                .mold(ModItems.COMPONENT_MOLD.get())
                .output(ModItems.ESSENTIAL_COMPONENT.get(), 3)
                .output(new ItemStack(ModItems.IRON_SCRAP.get(), 1), 0.35f)
                .unlockedBy("has_component_mold", has(ModItems.COMPONENT_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/essential_component"));

        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_BRASS_PLATE.get())
                .mold(ModItems.COMPONENT_MOLD.get())
                .output(ModItems.SOPHISTICATED_COMPONENT.get(), 2)
                .unlockedBy("has_component_mold", has(ModItems.COMPONENT_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/sophisticated_component"));

        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_STEEL_PLATE.get())
                .mold(ModItems.COMPONENT_MOLD.get())
                .output(ModItems.FLAWLESS_COMPONENT.get(), 1)
                .output(new ItemStack(ModItems.STEEL_SCRAP.get(), 1), 0.35f)
                .unlockedBy("has_component_mold", has(ModItems.COMPONENT_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/flawless_component"));

        // Hardware Molds (Nails, Screws & Piping)
        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_IRON_PLATE.get())
                .mold(ModItems.NAIL_MOLD.get())
                .output(ModItems.NAIL.get(), 8)
                .unlockedBy("has_nail_mold", has(ModItems.NAIL_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/nails_from_iron_plate"));

        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_STEEL_PLATE.get())
                .mold(ModItems.NAIL_MOLD.get())
                .output(ModItems.NAIL_STEEL.get(), 6)
                .unlockedBy("has_nail_mold", has(ModItems.NAIL_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/steel_nails_from_steel_plate"));

        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_BRASS_PLATE.get())
                .mold(ModItems.SCREW_MOLD.get())
                .output(ModItems.BRASS_SCREW.get(), 4)
                .unlockedBy("has_screw_mold", has(ModItems.SCREW_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/brass_screws_from_brass_plate"));

        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_COPPER_PLATE.get())
                .mold(ModItems.PIPING_MOLD.get())
                .output(ModItems.COPPER_PIPING.get(), 2)
                .unlockedBy("has_piping_mold", has(ModItems.PIPING_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/copper_piping_from_copper_plate"));

        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_SILVER_PLATE.get())
                .mold(ModItems.PIPING_MOLD.get())
                .output(ModItems.SILVER_PIPING.get(), 2)
                .unlockedBy("has_piping_mold", has(ModItems.PIPING_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/silver_piping_from_silver_plate"));

        ForgingPressRecipeBuilder.builder()
                .require(ModItems.HEATED_GOLD_PLATE.get())
                .mold(ModItems.PIPING_MOLD.get())
                .output(ModItems.GOLD_PIPING.get(), 2)
                .unlockedBy("has_piping_mold", has(ModItems.PIPING_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/gold_piping_from_gold_plate"));

        // Tool Part Molds (Copper, Iron, Gold, Steel)
        addToolPartPressRecipes(output, "copper", ModItems.HEATED_COPPER_PLATE.get());
        addToolPartPressRecipes(output, "iron", ModItems.HEATED_IRON_PLATE.get());
        addToolPartPressRecipes(output, "golden", ModItems.HEATED_GOLD_PLATE.get());
        addToolPartPressRecipes(output, "steel", ModItems.HEATED_STEEL_PLATE.get());

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:mechanical_mixer"))
                .pattern(" A ").pattern("BCB").pattern(" D ")
                .define('A', getExternalItem("create:cogwheel"))
                .define('B', ModItems.NAIL.get())
                .define('C', getExternalItem("create:andesite_casing"))
                .define('D', getExternalItem("create:whisk"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/mechanical_mixer"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:water_wheel"))
                .pattern("ABA").pattern("BCB").pattern("ABA")
                .define('A', ModItems.NAIL.get())
                .define('B', ItemTags.PLANKS)
                .define('C', getExternalItem("create:shaft"))
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/water_wheel"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:large_water_wheel"))
                .pattern("ABA").pattern("BCB").pattern("ABA")
                .define('A', ModItems.NAIL_STEEL.get())
                .define('B', ItemTags.PLANKS)
                .define('C', getExternalItem("create:water_wheel"))
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/large_water_wheel"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:encased_fan"))
                .pattern(" A ").pattern("BCB").pattern(" D ")
                .define('A', getExternalItem("create:cogwheel"))
                .define('B', ModItems.NAIL.get())
                .define('C', getExternalItem("create:andesite_casing"))
                .define('D', getExternalItem("create:propeller"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/encased_fan"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:gearbox"))
                .pattern("ABA").pattern("BCB").pattern("ABA")
                .define('A', ModItems.NAIL.get())
                .define('B', getExternalItem("create:cogwheel"))
                .define('C', getExternalItem("create:andesite_casing"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/gearbox"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:vertical_gearbox"))
                .pattern("ABA").pattern("BCB").pattern("ABA")
                .define('A', getExternalItem("create:cogwheel"))
                .define('B', ModItems.NAIL.get())
                .define('C', getExternalItem("create:andesite_casing"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/vertical_gearbox"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:weighted_ejector"))
                .pattern(" A ").pattern("BCB").pattern(" D ")
                .define('A', getExternalItem("overgeared:steel_plate"))
                .define('B', ModItems.NAIL.get())
                .define('C', getExternalItem("create:andesite_casing"))
                .define('D', getExternalItem("create:cogwheel"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/weighted_ejector"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:clutch"))
                .pattern("AB").pattern("CD")
                .define('A', getExternalItem("create:andesite_casing"))
                .define('B', getExternalItem("create:shaft"))
                .define('C', Items.REDSTONE)
                .define('D', ModItems.NAIL.get())
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/clutch"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:gearshift"))
                .pattern("AB").pattern("CD")
                .define('A', getExternalItem("create:andesite_casing"))
                .define('B', getExternalItem("create:cogwheel"))
                .define('C', Items.REDSTONE)
                .define('D', ModItems.NAIL.get())
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/gearshift"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:encased_chain_drive"))
                .pattern("AB").pattern("BC")
                .define('A', getExternalItem("create:andesite_casing"))
                .define('B', Items.IRON_NUGGET)
                .define('C', ModItems.NAIL.get())
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/encased_chain_drive"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:encased_chain_drive"))
                .pattern("AB").pattern("BC")
                .define('A', getExternalItem("create:andesite_casing"))
                .define('B', getExternalItem("create:zinc_nugget"))
                .define('C', ModItems.NAIL.get())
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/encased_chain_drive_from_zinc"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:large_cogwheel"))
                .pattern("AB").pattern("BC")
                .define('A', getExternalItem("create:shaft"))
                .define('B', ItemTags.PLANKS)
                .define('C', ModItems.NAIL.get())
                .unlockedBy("has_shaft", has(getExternalItem("create:shaft")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/large_cogwheel"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:cogwheel"))
                .pattern("AB").pattern("C ")
                .define('A', getExternalItem("create:shaft"))
                .define('B', ItemTags.PLANKS)
                .define('C', ModItems.NAIL.get())
                .unlockedBy("has_shaft", has(getExternalItem("create:shaft")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/cogwheel"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:mechanical_drill"))
                .pattern(" A ").pattern("ABA").pattern("CDC")
                .define('A', getExternalItem("create:andesite_alloy"))
                .define('B', Items.IRON_INGOT)
                .define('C', ModItems.NAIL.get())
                .define('D', getExternalItem("create:andesite_casing"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/mechanical_drill"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:mechanical_saw"))
                .pattern(" A ").pattern("ABA").pattern("CDC")
                .define('A', getExternalItem("overgeared:iron_plate"))
                .define('B', Items.IRON_INGOT)
                .define('C', ModItems.NAIL.get())
                .define('D', getExternalItem("create:andesite_casing"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/mechanical_saw"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:deployer"))
                .pattern(" A ").pattern("BCB").pattern(" D ")
                .define('A', getExternalItem("create:electron_tube"))
                .define('B', ModItems.NAIL_STEEL.get())
                .define('C', getExternalItem("create:andesite_casing"))
                .define('D', getExternalItem("create:brass_hand"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/deployer"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:portable_storage_interface"))
                .pattern("AB").pattern("C ")
                .define('A', getExternalItem("create:andesite_casing"))
                .define('B', getExternalItem("create:chute"))
                .define('C', ModItems.NAIL.get())
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/portable_storage_interface"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:mechanical_harvester"))
                .pattern("BAB").pattern("BAB").pattern("CDC")
                .define('A', getExternalItem("overgeared:iron_plate"))
                .define('B', getExternalItem("create:andesite_alloy"))
                .define('C', ModItems.NAIL.get())
                .define('D', getExternalItem("create:andesite_casing"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/mechanical_harvester"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:mechanical_plough"))
                .pattern("AAA").pattern("BBB").pattern("CDC")
                .define('A', getExternalItem("overgeared:iron_plate"))
                .define('B', getExternalItem("create:andesite_alloy"))
                .define('C', ModItems.NAIL.get())
                .define('D', getExternalItem("create:andesite_casing"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/mechanical_plough"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:mechanical_roller"))
                .pattern(" A ").pattern("BCB").pattern(" D ")
                .define('A', getExternalItem("create:electron_tube"))
                .define('B', ModItems.NAIL_STEEL.get())
                .define('C', getExternalItem("create:andesite_casing"))
                .define('D', getExternalItem("create:crushing_wheel"))
                .unlockedBy("has_casing", has(getExternalItem("create:andesite_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/mechanical_roller"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:mechanical_crafter"), 3)
                .pattern(" A ").pattern("BCB").pattern(" D ")
                .define('A', getExternalItem("create:electron_tube"))
                .define('B', ModItems.NAIL_STEEL.get())
                .define('C', getExternalItem("create:brass_casing"))
                .define('D', Items.CRAFTING_TABLE)
                .unlockedBy("has_casing", has(getExternalItem("create:brass_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/mechanical_crafter"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:sequenced_gearshift"))
                .pattern("AB").pattern("CD")
                .define('A', getExternalItem("create:brass_casing"))
                .define('B', getExternalItem("create:cogwheel"))
                .define('C', getExternalItem("create:electron_tube"))
                .define('D', ModItems.NAIL_STEEL.get())
                .unlockedBy("has_casing", has(getExternalItem("create:brass_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/sequenced_gearshift"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:rotation_speed_controller"))
                .pattern(" A ").pattern("BCB").pattern(" D ")
                .define('A', getExternalItem("create:precision_mechanism"))
                .define('B', ModItems.NAIL_STEEL.get())
                .define('C', getExternalItem("create:brass_casing"))
                .define('D', ModItems.REINFORCED_STEEL_PLATE.get())
                .unlockedBy("has_casing", has(getExternalItem("create:brass_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/rotation_speed_controller"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, getExternalItem("create:mechanical_arm"))
                .pattern("AAB").pattern("ACC").pattern("DEF")
                .define('A', ModItems.BRASS_PLATE.get())
                .define('B', getExternalItem("create:andesite_alloy"))
                .define('C', ModItems.NAIL_STEEL.get())
                .define('D', getExternalItem("create:precision_mechanism"))
                .define('E', getExternalItem("create:brass_casing"))
                .define('F', ModItems.REINFORCED_STEEL_PLATE.get())
                .unlockedBy("has_casing", has(getExternalItem("create:brass_casing")))
                .save(output, ResourceLocation.fromNamespaceAndPath("create", "crafting/kinetics/mechanical_arm"));

        //-----------------------------------------------------
        //PROCESSING RECIPES
        //-----------------------------------------------------


        new ProcessingRecipeBuilder(PressingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "glass_panel_from_blob")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }

                .require(ModItems.MOLTEN_GLASS_BLOB.get())

                .output(ModItems.HEATED_GLASS_PANEL.get())
                .build(output);


        new ProcessingRecipeBuilder(PressingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "glass_pane_from_pressing")) {
            @Override
            protected ProcessingRecipeParams createParams() {

                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require(ModItems.HEATED_GLASS_PANEL.get())
                .output(Items.GLASS_PANE)
                .build(output);

        var builder = new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "glass_from_compacting")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        };

        for (int i = 0; i < 6; i++) {
            builder.require(ModItems.HEATED_GLASS_PANEL.get());
        }

        builder.output(Items.GLASS)
                .build(output);

        // Molten Glass & Molten Metal Casting (Compacting in Basin)
        new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_glass_panel_from_molten_glass")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require((FlowingFluid) ModFluids.MOLTEN_GLASS.source().get(), 100)
                .output(ModItems.HEATED_GLASS_PANEL.get())
                .build(output);

        new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "glass_block_from_molten_glass")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require((FlowingFluid) ModFluids.MOLTEN_GLASS.source().get(), 1000)
                .output(Items.GLASS)
                .build(output);

        new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "glass_jar_from_molten_glass")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require((FlowingFluid) ModFluids.MOLTEN_GLASS.source().get(), 500)
                .output(ModItems.GLASS_JAR.get())
                .build(output);

        new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_brass_ingot_from_molten_brass")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require((FlowingFluid) ModFluids.MOLTEN_BRASS.source().get(), 250)
                .output(ModItems.HEATED_BRASS_INGOT.get())
                .build(output);

        new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_gold_ingot_from_molten_gold")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require((FlowingFluid) ModFluids.MOLTEN_GOLD.source().get(), 250)
                .output(ModItems.HEATED_GOLD_INGOT.get())
                .build(output);

        new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_copper_ingot_from_molten_copper")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require((FlowingFluid) ModFluids.MOLTEN_COPPER.source().get(), 250)
                .output(getExternalItem("overgeared:heated_copper_ingot"))
                .build(output);

        new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_iron_ingot_from_molten_iron")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require((FlowingFluid) ModFluids.MOLTEN_IRON.source().get(), 250)
                .output(getExternalItem("overgeared:heated_iron_ingot"))
                .build(output);

        new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_steel_ingot_from_molten_steel")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require((FlowingFluid) ModFluids.MOLTEN_STEEL.source().get(), 250)
                .output(getExternalItem("overgeared:heated_steel_ingot"))
                .build(output);

        new ProcessingRecipeBuilder(CompactingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_silver_ingot_from_molten_silver")) {
            @Override
            protected ProcessingRecipeParams createParams() {
                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require((FlowingFluid) ModFluids.MOLTEN_SILVER.source().get(), 250)
                .output(getExternalItem("overgeared:heated_silver_ingot"))
                .build(output);

        // Sulfuric Acid & Hydrochloric Acid Create Mixing Recipes
        new StandardProcessingRecipe.Builder<>(MixingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "sulfuric_acid_from_mixing"))
                .require(ModItems.SULFUR.get())
                .require(ModItems.SULFUR.get())
                .require(Fluids.WATER, 1000)
                .requiresHeat(HeatCondition.HEATED)
                .output((FlowingFluid) ModFluids.SULFURIC_ACID.source().get(), 1000)
                .build(output);

        new StandardProcessingRecipe.Builder<>(MixingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "hydrochloric_acid_from_mixing"))
                .require(ModItems.SALT.get())
                .require(ModItems.SALT.get())
                .require((FlowingFluid) ModFluids.SULFURIC_ACID.source().get(), 500)
                .requiresHeat(HeatCondition.HEATED)
                .output((FlowingFluid) ModFluids.HYDROCHLORIC_ACID.source().get(), 500)
                .build(output);

        new ProcessingRecipeBuilder(PressingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_iron_plate_from_pressing")) {
            @Override
            protected ProcessingRecipeParams createParams() {

                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require(getExternalItem("overgeared:heated_iron_ingot"))
                .output(ModItems.HEATED_IRON_PLATE.get())
                .build(output);

        new ProcessingRecipeBuilder(PressingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_steel_plate_from_pressing")) {
            @Override
            protected ProcessingRecipeParams createParams() {

                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require(getExternalItem("overgeared:heated_steel_ingot"))
                .output(ModItems.HEATED_STEEL_PLATE.get())
                .build(output);

        new ProcessingRecipeBuilder(PressingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_gold_plate_from_pressing")) {
            @Override
            protected ProcessingRecipeParams createParams() {

                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require(ModItems.HEATED_GOLD_INGOT.get())
                .output(ModItems.HEATED_GOLD_PLATE.get())
                .build(output);

        new ProcessingRecipeBuilder(PressingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_brass_plate_from_pressing")) {
            @Override
            protected ProcessingRecipeParams createParams() {

                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require(ModItems.HEATED_BRASS_INGOT.get())
                .output(ModItems.HEATED_BRASS_PLATE.get())
                .build(output);

        new ProcessingRecipeBuilder(PressingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_copper_plate_from_pressing")) {
            @Override
            protected ProcessingRecipeParams createParams() {

                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require(getExternalItem("overgeared:heated_copper_ingot"))
                .output(ModItems.HEATED_COPPER_PLATE.get())
                .build(output);

        new ProcessingRecipeBuilder(PressingRecipe::new, ResourceLocation.fromNamespaceAndPath("ph_and_co", "heated_silver_plate_from_pressing")) {
            @Override
            protected ProcessingRecipeParams createParams() {

                return new ProcessingRecipeParams() {};
            }

            @Override
            public ProcessingRecipeBuilder self() {
                return this;
            }
        }
                .require(getExternalItem("overgeared:heated_silver_ingot"))
                .output(ModItems.HEATED_SILVER_PLATE.get())
                .build(output);


        new SequencedAssemblyRecipeBuilder(ResourceLocation.fromNamespaceAndPath("ph_and_co", "nail_sequence"))
                .require(ModItems.HEATED_IRON_PLATE.get())
                .transitionTo(ModItems.INCOMPLETE_NAILS.get())
                .addOutput(new ItemStack(ModItems.NAIL.get(), 12), 1.0f)
                .loops(1)

                .addStep(CuttingRecipe::new, step -> step)
                .addStep(PressingRecipe::new, step -> step)
                .addStep(CuttingRecipe::new, step -> step)
                .addStep(PressingRecipe::new, step -> step)

                .addStep(FillingRecipe::new, step -> step.require(Fluids.WATER, 250))
                .build(output);

        new SequencedAssemblyRecipeBuilder(ResourceLocation.fromNamespaceAndPath("ph_and_co", "nail_steel_sequence"))
                .require(ModItems.HEATED_STEEL_PLATE.get())
                .transitionTo(ModItems.INCOMPLETE_NAILS_STEEL.get())
                .addOutput(new ItemStack(ModItems.NAIL_STEEL.get(), 10), 1.0f)
                .loops(1)

                .addStep(CuttingRecipe::new, step -> step)
                .addStep(PressingRecipe::new, step -> step)
                .addStep(CuttingRecipe::new, step -> step)
                .addStep(PressingRecipe::new, step -> step)

                .addStep(FillingRecipe::new, step -> step.require(Fluids.WATER, 250))
                .build(output);


        new SequencedAssemblyRecipeBuilder(ResourceLocation.fromNamespaceAndPath("ph_and_co", "reinforced_steel_plate_sequence"))
                .require(ModItems.HEATED_STEEL_PLATE.get())
                .transitionTo(ModItems.INCOMPLETE_REINFORCED_STEEL_PLATE.get())
                .addOutput(new ItemStack(ModItems.REINFORCED_STEEL_PLATE.get(), 1), 1.0f)
                .loops(1)

                .addStep(DeployerApplicationRecipe::new, step -> step.require(ModItems.HEATED_IRON_PLATE))
                .addStep(DeployerApplicationRecipe::new, step -> step.require(ModItems.HEATED_STEEL_PLATE))

                .addStep(PressingRecipe::new, step -> step)

                .addStep(DeployerApplicationRecipe::new, step -> step.require(ModItems.NAIL_STEEL))
                .addStep(DeployerApplicationRecipe::new, step -> step.require(ModItems.NAIL_STEEL))
                .addStep(DeployerApplicationRecipe::new, step -> step.require(ModItems.NAIL_STEEL))
                .addStep(DeployerApplicationRecipe::new, step -> step.require(ModItems.NAIL_STEEL))

                .addStep(PressingRecipe::new, step -> step)

                .addStep(FillingRecipe::new, step -> step.require(Fluids.WATER, 250))
                .build(output);


        //-------------------------------------------------------
        //SMELTING/BLASTING/SMOKING
        //-------------------------------------------------------


        BlastingRecipe recycledIron = new BlastingRecipe(
                "",
                CookingBookCategory.MISC,
                Ingredient.of(ModItems.IRON_SCRAP.get()),
                new ItemStack(Items.IRON_NUGGET, 6),
                0.1f,
                100
        );
        output.accept(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "blasting/recycled_iron_from_blasting"), recycledIron, null);

        BlastingRecipe HeatedPlateIronB = new BlastingRecipe(
                "",
                CookingBookCategory.MISC,
                Ingredient.of(getExternalItem("overgeared:iron_plate")),
                new ItemStack(ModItems.HEATED_IRON_PLATE.get(), 1),
                0.0f,
                80
        );
        output.accept(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "blasting/heated_iron_plate_from_blasting"), HeatedPlateIronB, null);
        SmeltingRecipe HeatedPlateIronS = new SmeltingRecipe(
                "",
                CookingBookCategory.MISC,
                Ingredient.of(getExternalItem("overgeared:iron_plate")),
                new ItemStack(ModItems.HEATED_IRON_PLATE.get(), 1),
                0.0f,
                100
        );
        output.accept(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "smelting/heated_iron_plate_from_smelting"), HeatedPlateIronS, null);

        BlastingRecipe HeatedPlateSteelB = new BlastingRecipe(
                "",
                CookingBookCategory.MISC,
                Ingredient.of(getExternalItem("overgeared:steel_plate")),
                new ItemStack(ModItems.HEATED_STEEL_PLATE.get(), 1),
                0.0f,
                120
        );
        output.accept(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "blasting/heated_steel_plate_from_blasting"), HeatedPlateSteelB, null);
        SmeltingRecipe HeatedPlateSteelS = new SmeltingRecipe(
                "",
                CookingBookCategory.MISC,
                Ingredient.of(getExternalItem("overgeared:steel_plate")),
                new ItemStack(ModItems.HEATED_STEEL_PLATE.get(), 1),
                0.0f,
                200
        );
        output.accept(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "smelting/heated_steel_plate_from_smelting"), HeatedPlateSteelS, null);

        // Override Vanilla gold smelting/blasting so Raw Gold & Gold Ores produce Heated Gold Ingot
        SimpleCookingRecipeBuilder.blasting(
                        Ingredient.of(Items.RAW_GOLD),
                        RecipeCategory.MISC,
                        ModItems.HEATED_GOLD_INGOT.get(),
                        0.7f,
                        100
                )
                .unlockedBy("has_raw_gold", has(Items.RAW_GOLD))
                .save(output, ResourceLocation.withDefaultNamespace("gold_ingot_from_blasting_raw_gold"));

        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(Items.RAW_GOLD),
                        RecipeCategory.MISC,
                        ModItems.HEATED_GOLD_INGOT.get(),
                        0.7f,
                        200
                )
                .unlockedBy("has_raw_gold", has(Items.RAW_GOLD))
                .save(output, ResourceLocation.withDefaultNamespace("gold_ingot_from_smelting_raw_gold"));

        // Silver Smelting & Blasting (Raw Silver, Silver Ore, Deepslate Silver Ore, and Silver Plate reheating)
        Item heatedSilverIngot = getExternalItem("overgeared:heated_silver_ingot");

        SimpleCookingRecipeBuilder.blasting(
                        Ingredient.of(ModItems.RAW_SILVER.get(), ModBlocks.SILVER_ORE.get(), ModBlocks.DEEPSLATE_SILVER_ORE.get()),
                        RecipeCategory.MISC,
                        heatedSilverIngot,
                        0.7f,
                        100
                )
                .unlockedBy("has_raw_silver", has(ModItems.RAW_SILVER.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "blasting/heated_silver_ingot_from_blasting"));

        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(ModItems.RAW_SILVER.get(), ModBlocks.SILVER_ORE.get(), ModBlocks.DEEPSLATE_SILVER_ORE.get()),
                        RecipeCategory.MISC,
                        heatedSilverIngot,
                        0.7f,
                        200
                )
                .unlockedBy("has_raw_silver", has(ModItems.RAW_SILVER.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "smelting/heated_silver_ingot_from_smelting"));

        BlastingRecipe heatedSilverPlateB = new BlastingRecipe(
                "",
                CookingBookCategory.MISC,
                Ingredient.of(ModItems.SILVER_PLATE.get()),
                new ItemStack(ModItems.HEATED_SILVER_PLATE.get(), 1),
                0.0f,
                80
        );
        output.accept(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "blasting/heated_silver_plate_from_blasting"), heatedSilverPlateB, null);

        SmeltingRecipe heatedSilverPlateS = new SmeltingRecipe(
                "",
                CookingBookCategory.MISC,
                Ingredient.of(ModItems.SILVER_PLATE.get()),
                new ItemStack(ModItems.HEATED_SILVER_PLATE.get(), 1),
                0.0f,
                100
        );
        output.accept(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "smelting/heated_silver_plate_from_smelting"), heatedSilverPlateS, null);

        BlastingRecipe recycledSteel = new BlastingRecipe(
                "",
                CookingBookCategory.MISC,
                Ingredient.of(ModItems.STEEL_SCRAP.get()),
                new ItemStack(getExternalItem("overgeared:steel_nugget"), 3),
                0.1f,
                150
        );
        output.accept(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "blasting/recycled_steel_from_blasting"), recycledSteel, null);

        SimpleCookingRecipeBuilder.blasting(
                        Ingredient.of(ModItems.GLASS_POWDER.get()),
                        RecipeCategory.MISC,
                        ModItems.MOLTEN_GLASS_BLOB.get(),
                        0.0f,
                        100
                )

                .unlockedBy("has_glass_powder", has(ModItems.GLASS_POWDER.get()))
                .save(output, ResourceLocation.withDefaultNamespace("blasting/molten_glass_from_blasting_glass_powder"));
    }

    private void addToolPartPressRecipes(RecipeOutput output, String materialPrefix, Item heatedPlate) {
        ForgingPressRecipeBuilder.builder()
                .require(heatedPlate)
                .mold(ModItems.SWORD_BLADE_MOLD.get())
                .output(getExternalItem("overgeared:" + materialPrefix + "_sword_blade"), 1)
                .unlockedBy("has_sword_blade_mold", has(ModItems.SWORD_BLADE_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/" + materialPrefix + "_sword_blade"));

        ForgingPressRecipeBuilder.builder()
                .require(heatedPlate)
                .mold(ModItems.PICKAXE_HEAD_MOLD.get())
                .output(getExternalItem("overgeared:" + materialPrefix + "_pickaxe_head"), 1)
                .unlockedBy("has_pickaxe_head_mold", has(ModItems.PICKAXE_HEAD_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/" + materialPrefix + "_pickaxe_head"));

        ForgingPressRecipeBuilder.builder()
                .require(heatedPlate)
                .mold(ModItems.AXE_HEAD_MOLD.get())
                .output(getExternalItem("overgeared:" + materialPrefix + "_axe_head"), 1)
                .unlockedBy("has_axe_head_mold", has(ModItems.AXE_HEAD_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/" + materialPrefix + "_axe_head"));

        ForgingPressRecipeBuilder.builder()
                .require(heatedPlate)
                .mold(ModItems.SHOVEL_HEAD_MOLD.get())
                .output(getExternalItem("overgeared:" + materialPrefix + "_shovel_head"), 1)
                .unlockedBy("has_shovel_head_mold", has(ModItems.SHOVEL_HEAD_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/" + materialPrefix + "_shovel_head"));

        ForgingPressRecipeBuilder.builder()
                .require(heatedPlate)
                .mold(ModItems.HOE_HEAD_MOLD.get())
                .output(getExternalItem("overgeared:" + materialPrefix + "_hoe_head"), 1)
                .unlockedBy("has_hoe_head_mold", has(ModItems.HOE_HEAD_MOLD.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath("ph_and_co", "forging_press/" + materialPrefix + "_hoe_head"));
    }


}
