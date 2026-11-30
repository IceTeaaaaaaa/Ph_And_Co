package com.bruno.ph_and_co.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.CompletableFuture;

public class DataGenerators {

    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput packOutput = generator.getPackOutput();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        Path projectRoot = packOutput.getOutputFolder().toAbsolutePath().getParent().getParent();
        Path assetsRoot = projectRoot.resolve(Paths.get("main", "resources", "assets", "ph_and_co"));
        PhAndCoAssetGenerator.generateMissingAssets(assetsRoot);

        generator.addProvider(event.includeServer(), new ModRecipeProvider(packOutput, lookupProvider));
        generator.addProvider(event.includeServer(), new TemperProfileProvider(packOutput, lookupProvider));
    }
}
