package com.bruno.ph_and_co.datagen;

import com.bruno.ph_and_co.block.ModFluids;
import com.bruno.ph_and_co.item.ModItems;
import com.bruno.ph_and_co.PhAndCoMod;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {

    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, PhAndCoMod.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {

        // Heated Plates and Ingots
        basicItem(ModItems.HEATED_IRON_PLATE.get());
        basicItem(ModItems.HEATED_GOLD_PLATE.get());
        basicItem(ModItems.HEATED_COPPER_PLATE.get());
        basicItem(ModItems.HEATED_BRASS_PLATE.get());
        basicItem(ModItems.HEATED_STEEL_PLATE.get());
        basicItem(ModItems.HEATED_SILVER_PLATE.get());
        basicItem(ModItems.HEATED_GOLD_INGOT.get());
        basicItem(ModItems.HEATED_BRASS_INGOT.get());
        basicItem(ModItems.GOLD_PLATE.get());
        basicItem(ModItems.BRASS_PLATE.get());
        basicItem(ModItems.SILVER_PLATE.get());

        // Silver Material Chain & Piping
        basicItem(ModItems.RAW_SILVER.get());
        basicItem(ModItems.SILVER_INGOT.get());
        basicItem(ModItems.SILVER_NUGGET.get());
        basicItem(ModItems.COPPER_PIPING.get());
        basicItem(ModItems.SILVER_PIPING.get());
        basicItem(ModItems.GOLD_PIPING.get());
        basicItem(ModFluids.MOLTEN_SILVER.bucket().get());

        // Incomplete materials
        basicItem(ModItems.INCOMPLETE_NAILS.get());
        basicItem(ModItems.INCOMPLETE_NAILS_STEEL.get());
        basicItem(ModItems.INCOMPLETE_REINFORCED_STEEL_PLATE.get());
        basicItem(ModItems.REINFORCED_STEEL_PLATE.get());

        // Chemical Powders and Compounds
        basicItem(ModItems.SILICA.get());
        basicItem(ModItems.SALT.get());
        basicItem(ModItems.CALCIUM.get());
        basicItem(ModItems.MAGNESIUM.get());
        basicItem(ModItems.SULFUR.get());

        // Glass & Jars (Jars use 3D block models in inventory)
        basicItem(ModItems.HEATED_GLASS_PANEL.get());
        basicItem(ModItems.REINFORCED_GLASS.get());
        basicItem(ModItems.SHATTERED_GLASS.get());
        basicItem(ModItems.GLASS_POWDER.get());
        basicItem(ModItems.LOOSE_SAND.get());
        withExistingParent("glass_jar", modLoc("block/glass_jar"));
        withExistingParent("water_jar", modLoc("block/water_jar"));
        withExistingParent("brine_jar", modLoc("block/brine_jar"));
        withExistingParent("sunflower_oil_jar", modLoc("block/sunflower_oil_jar"));
        basicItem(ModItems.BRINE_BUCKET.get());

        // Crops and Oils
        basicItem(ModItems.SUNFLOWER_SEEDS.get());
        basicItem(ModItems.SUNFLOWER_OIL_BUCKET.get());
    }
}
