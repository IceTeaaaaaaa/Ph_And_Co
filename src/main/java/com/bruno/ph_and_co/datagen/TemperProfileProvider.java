package com.bruno.ph_and_co.datagen;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.thermal.PhAndCoTemperSystem;
import com.bruno.ph_and_co.thermal.PhAndCoTemperSystem.MediumRule;
import com.bruno.ph_and_co.thermal.PhAndCoTemperSystem.TemperOutcome;
import com.bruno.ph_and_co.thermal.PhAndCoTemperSystem.TemperProfile;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class TemperProfileProvider implements DataProvider {

    private final PackOutput.PathProvider pathProvider;
    private final CompletableFuture<HolderLookup.Provider> registries;
    private final Map<ResourceLocation, TemperProfile> profiles = new LinkedHashMap<>();

    // Cores padronizadas para os 7 estados
    public static final int COLOR_OPTIMAL   = 0x4EA8DE; // Azul
    public static final int COLOR_PERFECT   = 0xFFB703; // Dourado
    public static final int COLOR_UNDER     = 0x8D99AE; // Cinza azulado
    public static final int COLOR_BRITTLE   = 0xE76F51; // Laranja
    public static final int COLOR_SHATTERED = 0xD62828; // Vermelho
    public static final int COLOR_SOFT      = 0xF4A261; // Amarelo
    public static final int COLOR_NEUTRAL   = 0xADB5BD; // Cinza neutro

    public TemperProfileProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        this.pathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, "ph_and_co/tempering_profiles");
        this.registries = registries;
    }

    protected void buildProfiles() {

        add("iron", new TemperProfile(
                List.of(),
                List.of(
                        ResourceLocation.fromNamespaceAndPath("overgeared", "tool_parts/iron")
                ),
                850.0f, 920.0f, 960.0f,
                Map.of(
                        PhAndCoTemperSystem.MEDIUM_WATER, new MediumRule(
                                new TemperOutcome("optimal", 0.10f, 0.10f, 0.15f, 0.0f, COLOR_OPTIMAL),
                                new TemperOutcome("under_temp", 0.0f, 0.0f, 0.0f, 0.0f, COLOR_UNDER),
                                new TemperOutcome("brittle", -0.05f, -0.05f, -0.15f, 0.10f, COLOR_BRITTLE)
                        ),
                        PhAndCoTemperSystem.MEDIUM_BRINE, new MediumRule(
                                new TemperOutcome("optimal", 0.20f, 0.12f, 0.20f, 0.0f, COLOR_OPTIMAL),
                                new TemperOutcome("under_temp", 0.0f, 0.0f, 0.0f, 0.0f, COLOR_UNDER),
                                new TemperOutcome("brittle", -0.10f, -0.05f, -0.20f, 0.15f, COLOR_BRITTLE)
                        )
                )
        ));

        add("steel", new TemperProfile(
                List.of(),
                List.of(
                        ResourceLocation.fromNamespaceAndPath("overgeared", "tool_parts/steel")
                ),
                760.0f, 850.0f, 950.0f,
                Map.of(
                        PhAndCoTemperSystem.MEDIUM_OIL, new MediumRule(
                                new TemperOutcome("optimal", 0.25f, 0.15f, 0.20f, 0.0f, COLOR_OPTIMAL),
                                new TemperOutcome("soft", 0.05f, 0.0f, 0.0f, 0.0f, COLOR_SOFT),
                                new TemperOutcome("brittle", 0.10f, 0.0f, -0.45f, 0.15f, COLOR_BRITTLE)
                        ),
                        PhAndCoTemperSystem.MEDIUM_WATER, new MediumRule(
                                new TemperOutcome("brittle", -0.15f, -0.10f, -0.50f, 0.60f, COLOR_SHATTERED),
                                new TemperOutcome("brittle", -0.05f, 0.0f, -0.25f, 0.20f, COLOR_BRITTLE),
                                new TemperOutcome("brittle", -0.30f, -0.20f, -0.70f, 0.85f, COLOR_SHATTERED)
                        )
                )
        ));

        add("copper", new TemperProfile(
                List.of(),
                List.of(
                        ResourceLocation.fromNamespaceAndPath("overgeared", "tool_parts/copper")
                ),
                500.0f, 700.0f, 750.0f,
                Map.of(
                        PhAndCoTemperSystem.MEDIUM_WATER, new MediumRule(
                                new TemperOutcome("soft", -0.05f, 0.12f, 0.30f, 0.0f, COLOR_SOFT),
                                new TemperOutcome("brittle", 0.05f, -0.05f, -0.35f, 0.10f, COLOR_BRITTLE),
                                new TemperOutcome("brittle", -0.25f, -0.25f, -0.50f, 0.50f, COLOR_SHATTERED)
                        )
                )
        ));

        add("silver", new TemperProfile(
                List.of(),
                List.of(
                        ResourceLocation.fromNamespaceAndPath("overgeared", "tool_parts/silver")
                ),
                520.0f, 740.0f, 820.0f,
                Map.of(
                        PhAndCoTemperSystem.MEDIUM_WATER, new MediumRule(
                                new TemperOutcome("optimal", 0.12f, 0.15f, 0.18f, 0.0f, COLOR_OPTIMAL),
                                new TemperOutcome("under_temp", 0.0f, 0.0f, 0.0f, 0.0f, COLOR_UNDER),
                                new TemperOutcome("brittle", -0.10f, -0.10f, -0.25f, 0.15f, COLOR_BRITTLE)
                        ),
                        PhAndCoTemperSystem.MEDIUM_OIL, new MediumRule(
                                new TemperOutcome("optimal", 0.15f, 0.18f, 0.22f, 0.0f, COLOR_OPTIMAL),
                                new TemperOutcome("soft", 0.0f, 0.05f, 0.05f, 0.0f, COLOR_SOFT),
                                new TemperOutcome("brittle", -0.05f, -0.05f, -0.20f, 0.10f, COLOR_BRITTLE)
                        )
                )
        ));

    }

    private void add(String id, TemperProfile profile) {
        profiles.put(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, id), profile);
    }

    @Override
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput output) {
        return registries.thenCompose(lookup -> {
            profiles.clear();
            buildProfiles();
            List<CompletableFuture<?>> futures = new ArrayList<>();
            for (Map.Entry<ResourceLocation, TemperProfile> entry : profiles.entrySet()) {
                Path path = pathProvider.json(entry.getKey());
                JsonElement json = TemperProfile.CODEC.encodeStart(JsonOps.INSTANCE, entry.getValue()).getOrThrow();
                futures.add(DataProvider.saveStable(output, json, path));
            }
            return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
        });
    }

    @Override
    public @NotNull String getName() {
        return "PH&CO Tempering Profiles";
    }
}
