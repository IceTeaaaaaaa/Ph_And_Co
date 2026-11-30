package com.bruno.ph_and_co.datagen;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem.FuelThermalDefinition;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem.MaterialThermalDefinition;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem.WorkingTemperatureRange;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class ThermalMaterialDataProvider implements DataProvider {

    private final PackOutput.PathProvider materialPathProvider;
    private final PackOutput.PathProvider fuelPathProvider;
    private final CompletableFuture<HolderLookup.Provider> lookupProvider;
    private final Map<ResourceLocation, MaterialThermalDefinition> materials = new LinkedHashMap<>();
    private final Map<ResourceLocation, FuelThermalDefinition> fuels = new LinkedHashMap<>();

    public ThermalMaterialDataProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        this.materialPathProvider = packOutput.createPathProvider(PackOutput.Target.DATA_PACK, "ph_and_co/thermal_materials");
        this.fuelPathProvider = packOutput.createPathProvider(PackOutput.Target.DATA_PACK, "ph_and_co/thermal_fuels");
        this.lookupProvider = lookupProvider;
    }

    protected void registerEntries() {
        material("brass")
                .addItemId(PhAndCoMod.MOD_ID, "heated_brass_ingot")
                .addItemId(PhAndCoMod.MOD_ID, "heated_brass_plate")
                .addItemId(PhAndCoMod.MOD_ID, "brass_plate")
                .addItemId("create", "brass_ingot")
                .addTag("c", "ingots/brass")
                .workingRange(400.0f, 930.0f)
                .transitionTemperature(80.0f)
                .conductivity(0.052f)
                .save();

        material("gold")
                .addItemId(PhAndCoMod.MOD_ID, "heated_gold_ingot")
                .addItemId(PhAndCoMod.MOD_ID, "heated_gold_plate")
                .addItemId(PhAndCoMod.MOD_ID, "gold_plate")
                .addItemId(PhAndCoMod.MOD_ID, "gold_piping")
                .addItem(Items.GOLD_INGOT)
                .addItem(Items.RAW_GOLD)
                .addTag("c", "ingots/gold")
                .addTag("overgeared", "tool_parts/gold")
                .addTag("overgeared", "tool_parts/golden")
                .workingRange(420.0f, 1060.0f)
                .transitionTemperature(80.0f)
                .conductivity(0.050f)
                .save();

        material("silver")
                .addItemId("overgeared", "heated_silver_ingot")
                .addItemId(PhAndCoMod.MOD_ID, "heated_silver_plate")
                .addItemId(PhAndCoMod.MOD_ID, "silver_plate")
                .addItemId(PhAndCoMod.MOD_ID, "silver_ingot")
                .addItemId(PhAndCoMod.MOD_ID, "raw_silver")
                .addItemId(PhAndCoMod.MOD_ID, "silver_piping")
                .addTag("c", "ingots/silver")
                .addTag("c", "raw_materials/silver")
                .addTag("overgeared", "tool_parts/silver")
                .workingRange(400.0f, 960.0f)
                .transitionTemperature(80.0f)
                .conductivity(0.058f)
                .save();

        material("copper")
                .addItemId("overgeared", "heated_copper_ingot")
                .addItemId(PhAndCoMod.MOD_ID, "heated_copper_plate")
                .addItemId(PhAndCoMod.MOD_ID, "copper_piping")
                .addTag("c", "ingots/copper")
                .addTag("overgeared", "tool_parts/copper")
                .workingRange(400.0f, 1080.0f)
                .transitionTemperature(80.0f)
                .conductivity(0.055f)
                .save();

        material("iron")
                .addItemId("overgeared", "heated_iron_ingot")
                .addItemId(PhAndCoMod.MOD_ID, "heated_iron_plate")
                .addTag("c", "ingots/iron")
                .addTag("overgeared", "tool_parts/iron")
                .workingRange(650.0f, 1530.0f)
                .transitionTemperature(80.0f)
                .conductivity(0.035f)
                .save();

        material("steel")
                .addItemId("overgeared", "heated_steel_ingot")
                .addItemId("overgeared", "heated_crude_steel")
                .addItemId(PhAndCoMod.MOD_ID, "heated_steel_plate")
                .addTag("c", "ingots/steel")
                .addTag("overgeared", "tool_parts/steel")
                .workingRange(950.0f, 1700.0f)
                .transitionTemperature(80.0f)
                .conductivity(0.028f)
                .save();

        material("glass")
                .addItemId(PhAndCoMod.MOD_ID, "glass_powder")
                .addItemId(PhAndCoMod.MOD_ID, "molten_glass_blob")
                .addItemId(PhAndCoMod.MOD_ID, "heated_glass_panel")
                .addItemId(PhAndCoMod.MOD_ID, "shattered_glass")
                .addItem(Items.GLASS)
                .addItem(Items.GLASS_PANE)
                .addTag("c", "glass_blocks")
                .addTag("c", "glass_panes")
                .workingRange(650.0f, 1400.0f)
                .transitionTemperature(80.0f)
                .conductivity(0.030f)
                .save();

        material("netherite")
                .addItemId("overgeared", "heated_netherite_composite")
                .addTag("c", "ingots/netherite")
                .workingRange(1400.0f, 2800.0f)
                .transitionTemperature(100.0f)
                .conductivity(0.018f)
                .save();

        material("some_material_a")
                .addItemId(PhAndCoMod.MOD_ID, "material_a")
                .addTag(PhAndCoMod.MOD_ID, "material_a")
                .addTag(PhAndCoMod.MOD_ID, "tool_parts/material_a")
                .workingRange(-273.15f, -110.0f)
                .transitionTemperature(-20.0f)
                .conductivity(0.030f)
                .save();

        // --- COMBUSTÍVEIS ---
        fuel("wood")
                .addTag("minecraft", "planks")
                .addTag("minecraft", "logs")
                .maxTemperature(450.0f)
                .speed(0.7f)
                .save();

        fuel("sticks")
                .addItem(Items.STICK)
                .addTag("minecraft", "leaves")
                .maxTemperature(270.0f)
                .speed(1.1f)
                .save();

        fuel("charcoal")
                .addItem(Items.CHARCOAL)
                .maxTemperature(750.0f)
                .speed(0.9f)
                .save();

        fuel("coal")
                .addItem(Items.COAL)
                .maxTemperature(950.0f)
                .speed(1.1f)
                .save();

        fuel("coal_block")
                .addItem(Items.COAL_BLOCK)
                .maxTemperature(1150.0f)
                .speed(1.3f)
                .save();

        fuel("blaze_rod")
                .addItem(Items.BLAZE_ROD)
                .maxTemperature(1350.0f)
                .speed(1.6f)
                .save();

        fuel("breeze_rod")
                .addItem(Items.BREEZE_ROD)
                .maxTemperature(-10.0f)
                .speed(1.6f)
                .burnTicks(1200)
                .save();

        fuel("lava_bucket")
                .addItem(Items.LAVA_BUCKET)
                .maxTemperature(1550.0f)
                .speed(3.0f)
                .save();

        fuel("blaze_cake")
                .addItemId("create", "blaze_cake")
                .addItemId("create", "creative_blaze_cake")
                .maxTemperature(1800.0f)
                .speed(2.2f)
                .save();

        fuel("cardboard")
                .addItemId("create", "cardboard")
                .addItemId("create", "cardboard_sword")
                .addItemId("create", "cardboard_block")
                .addItemId("create", "bound_cardboard_block")
                .addItemId("create", "cardboard_boots")
                .addItemId("create", "cardboard_leggings")
                .addItemId("create", "cardboard_chestplate")
                .addItemId("create", "cardboard_helmet")
                .addItemId("c", "paper")
                .maxTemperature(200.0f)
                .speed(1.5f)
                .save();
    }

    protected MaterialBuilder material(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, name);
        return new MaterialBuilder(def -> materials.put(id, def));
    }

    protected FuelBuilder fuel(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, name);
        return new FuelBuilder(def -> fuels.put(id, def));
    }

    @Override
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput output) {
        materials.clear();
        fuels.clear();
        registerEntries();

        return lookupProvider.thenCompose(registries -> {
            List<CompletableFuture<?>> futures = new ArrayList<>();

            for (Map.Entry<ResourceLocation, MaterialThermalDefinition> entry : materials.entrySet()) {
                Path path = materialPathProvider.json(entry.getKey());
                futures.add(DataProvider.saveStable(output, registries, MaterialThermalDefinition.CODEC, entry.getValue(), path));
            }

            for (Map.Entry<ResourceLocation, FuelThermalDefinition> entry : fuels.entrySet()) {
                Path path = fuelPathProvider.json(entry.getKey());
                futures.add(DataProvider.saveStable(output, registries, FuelThermalDefinition.CODEC, entry.getValue(), path));
            }

            return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
        });
    }

    @Override
    public @NotNull String getName() {
        return "PH&CO Thermal Materials & Fuels Data Provider";
    }

    public static final class MaterialBuilder {
        private final Consumer<MaterialThermalDefinition> registrar;
        private final List<ResourceLocation> items = new ArrayList<>();
        private final List<ResourceLocation> tags = new ArrayList<>();
        private float minWorking = 550.0f;
        private float maxWorking = 3000.0f;
        private float transitionTemp = 80.0f;
        private float conductivity = 0.035f;

        private MaterialBuilder(Consumer<MaterialThermalDefinition> registrar) {
            this.registrar = registrar;
        }

        public MaterialBuilder addItem(Item item) {
            this.items.add(BuiltInRegistries.ITEM.getKey(item));
            return this;
        }

        public MaterialBuilder addItemId(String namespace, String path) {
            this.items.add(ResourceLocation.fromNamespaceAndPath(namespace, path));
            return this;
        }

        public MaterialBuilder addTag(TagKey<Item> tag) {
            this.tags.add(tag.location());
            return this;
        }

        public MaterialBuilder addTag(String namespace, String path) {
            this.tags.add(ResourceLocation.fromNamespaceAndPath(namespace, path));
            return this;
        }

        public MaterialBuilder workingRange(float minCelsius, float maxCelsius) {
            this.minWorking = minCelsius;
            this.maxWorking = maxCelsius;
            return this;
        }

        public MaterialBuilder transitionTemperature(float thresholdCelsius) {
            this.transitionTemp = thresholdCelsius;
            return this;
        }

        public MaterialBuilder conductivity(float k) {
            this.conductivity = k;
            return this;
        }

        public void save() {
            registrar.accept(new MaterialThermalDefinition(
                    List.copyOf(items),
                    List.copyOf(tags),
                    new WorkingTemperatureRange(minWorking, maxWorking),
                    transitionTemp,
                    conductivity
            ));
        }
    }

    public static final class FuelBuilder {
        private final Consumer<FuelThermalDefinition> registrar;
        private final List<ResourceLocation> items = new ArrayList<>();
        private final List<ResourceLocation> tags = new ArrayList<>();
        private float temperaturaDelta = 750.0f;
        private float speed = 1.0f;
        private int burnTicks = 0;

        private FuelBuilder(Consumer<FuelThermalDefinition> registrar) {
            this.registrar = registrar;
        }

        public FuelBuilder addItem(Item item) {
            this.items.add(BuiltInRegistries.ITEM.getKey(item));
            return this;
        }

        public FuelBuilder addItemId(String namespace, String path) {
            this.items.add(ResourceLocation.fromNamespaceAndPath(namespace, path));
            return this;
        }

        public FuelBuilder addTag(String namespace, String path) {
            this.tags.add(ResourceLocation.fromNamespaceAndPath(namespace, path));
            return this;
        }

        public FuelBuilder maxTemperature(float maxCelsius) {
            this.temperaturaDelta = maxCelsius;
            return this;
        }

        public FuelBuilder speed(float multiplier) {
            this.speed = multiplier;
            return this;
        }

        public FuelBuilder burnTicks(int ticks) {
            this.burnTicks = ticks;
            return this;
        }

        public void save() {
            registrar.accept(new FuelThermalDefinition(
                    List.copyOf(items),
                    List.copyOf(tags),
                    temperaturaDelta,
                    speed,
                    burnTicks
            ));
        }
    }

    @EventBusSubscriber(modid = PhAndCoMod.MOD_ID)
    public static final class DataGenRegistrar {
        private DataGenRegistrar() {}

        @SubscribeEvent
        public static void onGatherData(GatherDataEvent event) {
            DataGenerator generator = event.getGenerator();
            PackOutput output = generator.getPackOutput();
            CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

            generator.addProvider(
                    event.includeServer(),
                    new ThermalMaterialDataProvider(output, lookupProvider)
            );
        }
    }
}
