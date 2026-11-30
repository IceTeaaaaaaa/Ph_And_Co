package com.bruno.ph_and_co.client.ponder;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.block.ModBlocks;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.NotNull;

public class PhAndCoPonderPlugin implements PonderPlugin {

    @Override
    public @NotNull String getModId() {
        return PhAndCoMod.MOD_ID;
    }

    @Override
    public void registerScenes(@NotNull PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderSceneRegistrationHelper<ItemLike> itemHelper = helper.withKeyFunction(
                item -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.asItem())
        );

        // 3-Tier Heavy Tank Multiblock Ponder Scenes:
        // Scene 1: Tier 1 — 1x1 Greenhouse Vaporizer (Burner + Top Fluid Valve + Glass Roof)
        // Scene 2: Tier 2 — 2x1 / 2x2 Pressure Chamber (Cooling Loop with Radiators & High-Temp Melting)
        // Scene 3: Tier 3 — 3x3x(1..6) Heater Core (Area Thermal Conditioning & Snow Melting)
        itemHelper.forComponents(ModBlocks.HEAVY_TANK.get())
                .addStoryBoard("heavy_tank_tier1_greenhouse", HeavyTankPonderScenes::tier1Greenhouse)
                .addStoryBoard("heavy_tank_tier2_pressure_chamber", HeavyTankPonderScenes::tier2PressureChamber)
                .addStoryBoard("heavy_tank_tier3_heater_core", HeavyTankPonderScenes::tier3HeaterCore);

        // Also attach the Pressure Chamber & Radiator Cooling Loop scene to Radiators, Heavy Pump, and Heavy Pipe
        itemHelper.forComponents(
                        ModBlocks.COPPER_RADIATOR.get(),
                        ModBlocks.SILVER_RADIATOR.get(),
                        ModBlocks.GOLD_RADIATOR.get(),
                        ModBlocks.HEAVY_PUMP.get(),
                        ModBlocks.HEAVY_FLUID_PIPE.get()
                )
                .addStoryBoard("heavy_tank_tier2_pressure_chamber", HeavyTankPonderScenes::tier2PressureChamber);
    }
}
