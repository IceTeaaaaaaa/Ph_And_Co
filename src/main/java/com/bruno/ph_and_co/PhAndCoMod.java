package com.bruno.ph_and_co;

import com.bruno.ph_and_co.block.ModBlocks;
import com.bruno.ph_and_co.block.ModCauldronInteractions;
import com.bruno.ph_and_co.block.ModFluids;
import com.bruno.ph_and_co.blockentity.HeavyTankBlockEntity;
import com.bruno.ph_and_co.blockentity.ModBlockEntities;
import com.bruno.ph_and_co.client.PhAndCoThermalClient;
import com.bruno.ph_and_co.item.ModItems;
import com.bruno.ph_and_co.menu.ModMenus;
import com.bruno.ph_and_co.recipe.ModRecipes;
import com.bruno.ph_and_co.screen.ClientSetup;
import com.bruno.ph_and_co.thermal.PhAndCoBlueprintMasterySystem;
import com.bruno.ph_and_co.thermal.PhAndCoThermalCommands;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem;
import com.mojang.logging.LogUtils;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import com.bruno.ph_and_co.menu.MortarMenu;
import org.slf4j.Logger;


// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(PhAndCoMod.MOD_ID)
public class PhAndCoMod {

    public static final String MOD_ID = "ph_and_co";

    public static final Logger LOGGER = LogUtils.getLogger();




    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public PhAndCoMod(IEventBus modEventBus) {

        modEventBus.addListener(com.bruno.ph_and_co.datagen.DataGenerators::gatherData);
        modEventBus.addListener(this::onCommonSetup);

        ModItems.ITEMS.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);

        ModFluids.FLUID_TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModFluids.BLOCKS.register(modEventBus);

        ModRecipes.SERIALIZERS.register(modEventBus);
        ModRecipes.TYPES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);

        PhAndCoThermalSystem.init(modEventBus);
        PhAndCoBlueprintMasterySystem.init(modEventBus);
        NeoForge.EVENT_BUS.addListener(PhAndCoThermalCommands::onRegisterCommands);
        if (FMLEnvironment.dist.isClient()) {
            PhAndCoThermalClient.init();
        }

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(ClientSetup::onRegisterMenus);
        }
        NeoForge.EVENT_BUS.addListener(PhAndCoThermalSystem::onFurnaceFuelBurnTime);
        NeoForge.EVENT_BUS.addListener(MortarMenu::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(HeavyTankBlockEntity::onCheckMobSpawn);
        NeoForge.EVENT_BUS.addListener(HeavyTankBlockEntity::onFinalizeMobSpawn);


        CREATIVE_TABS.register("tab_principal", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + MOD_ID))
                .withTabsBefore(CreativeModeTabs.COMBAT)
                .icon(() -> ModItems.HEATED_IRON_PLATE.get().getDefaultInstance())
                .displayItems((parameters, output) -> {

                    output.accept(ModItems.HEATED_IRON_PLATE.get());
                    output.accept(ModItems.HEATED_GOLD_PLATE.get());
                    output.accept(ModItems.HEATED_STEEL_PLATE.get());
                    output.accept(ModItems.HEATED_COPPER_PLATE.get());
                    output.accept(ModItems.HEATED_BRASS_PLATE.get());
                    output.accept(ModItems.HEATED_SILVER_PLATE.get());
                    output.accept(ModItems.HEATED_GOLD_INGOT.get());
                    output.accept(ModItems.HEATED_BRASS_INGOT.get());
                    output.accept(ModItems.GOLD_PLATE.get());
                    output.accept(ModItems.BRASS_PLATE.get());
                    output.accept(ModItems.SILVER_PLATE.get());

                    output.accept(ModBlocks.SILVER_ORE.get());
                    output.accept(ModBlocks.DEEPSLATE_SILVER_ORE.get());
                    output.accept(ModBlocks.RAW_SILVER_BLOCK.get());
                    output.accept(ModBlocks.SILVER_BLOCK.get());
                    output.accept(ModItems.RAW_SILVER.get());
                    output.accept(ModItems.SILVER_INGOT.get());
                    output.accept(ModItems.SILVER_NUGGET.get());

                    output.accept(ModItems.COPPER_PIPING.get());
                    output.accept(ModItems.SILVER_PIPING.get());
                    output.accept(ModItems.GOLD_PIPING.get());

                    output.accept(ModItems.INCOMPLETE_NAILS.get());
                    output.accept(ModItems.INCOMPLETE_NAILS_STEEL.get());
                    output.accept(ModItems.INCOMPLETE_REINFORCED_STEEL_PLATE.get());
                    output.accept(ModItems.REINFORCED_STEEL_PLATE.get());

                    output.accept(ModItems.SILICA.get());
                    output.accept(ModItems.SALT.get());
                    output.accept(ModItems.CALCIUM.get());
                    output.accept(ModItems.MAGNESIUM.get());
                    output.accept(ModItems.SULFUR.get());
                    output.accept(ModItems.CRUSHED_ANDESITE.get());

                    output.accept(ModItems.MORTAR.get());
                    output.accept(ModItems.MORTAR_BASE.get());
                    output.accept(ModItems.PESTLE.get());

                    output.accept(ModItems.MOLTEN_GLASS_BLOB.get());
                    output.accept(ModItems.HEATED_GLASS_PANEL.get());
                    output.accept(ModItems.REINFORCED_GLASS.get());
                    output.accept(ModItems.SHATTERED_GLASS.get());
                    output.accept(ModItems.GLASS_POWDER.get());
                    output.accept(ModItems.LOOSE_SAND.get());
                    output.accept(ModItems.GLASS_JAR.get());
                    output.accept(ModItems.WATER_JAR.get());
                    output.accept(ModItems.BRINE_JAR.get());
                    output.accept(ModItems.BRINE_BUCKET.get());

                    output.accept(ModItems.SUNFLOWER_SEEDS.get());
                    output.accept(ModItems.SUNFLOWER_OIL_JAR.get());
                    output.accept(ModItems.SUNFLOWER_OIL_BUCKET.get());

                    output.accept(ModItems.NAIL.get());
                    output.accept(ModItems.NAIL_STEEL.get());
                    output.accept(ModItems.BRASS_SCREW.get());
                    output.accept(ModItems.RUDIMENTARY_COMPONENT.get());
                    output.accept(ModItems.ESSENTIAL_COMPONENT.get());
                    output.accept(ModItems.SOPHISTICATED_COMPONENT.get());
                    output.accept(ModItems.FLAWLESS_COMPONENT.get());

                    output.accept(ModBlocks.FORGING_PRESS.get());
                    output.accept(ModItems.COMPONENT_MOLD.get());
                    output.accept(ModItems.SWORD_BLADE_MOLD.get());
                    output.accept(ModItems.PICKAXE_HEAD_MOLD.get());
                    output.accept(ModItems.AXE_HEAD_MOLD.get());
                    output.accept(ModItems.SHOVEL_HEAD_MOLD.get());
                    output.accept(ModItems.HOE_HEAD_MOLD.get());
                    output.accept(ModItems.NAIL_MOLD.get());
                    output.accept(ModItems.SCREW_MOLD.get());
                    output.accept(ModItems.PIPING_MOLD.get());

                    output.accept(ModItems.IRON_SCRAP.get());
                    output.accept(ModItems.STEEL_SCRAP.get());

                    output.accept(ModFluids.MOLTEN_GLASS.bucket().get());
                    output.accept(ModFluids.MOLTEN_BRASS.bucket().get());
                    output.accept(ModFluids.MOLTEN_GOLD.bucket().get());
                    output.accept(ModFluids.MOLTEN_COPPER.bucket().get());
                    output.accept(ModFluids.MOLTEN_SILVER.bucket().get());
                    output.accept(ModFluids.MOLTEN_IRON.bucket().get());
                    output.accept(ModFluids.MOLTEN_STEEL.bucket().get());
                    output.accept(ModFluids.SULFURIC_ACID.bucket().get());
                    output.accept(ModFluids.HYDROCHLORIC_ACID.bucket().get());
                    output.accept(ModFluids.HOT_WATER.bucket().get());

                    output.accept(ModBlocks.HEAVY_TANK.get());
                    output.accept(ModBlocks.COPPER_RADIATOR.get());
                    output.accept(ModBlocks.SILVER_RADIATOR.get());
                    output.accept(ModBlocks.GOLD_RADIATOR.get());
                    output.accept(ModBlocks.HEAVY_FLUID_PIPE.get());
                    output.accept(ModBlocks.HEAVY_PUMP.get());

                }).build());

        CREATIVE_TABS.register(modEventBus);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModCauldronInteractions.bootstrap();
            BlockStressValues.IMPACTS.register(ModBlocks.FORGING_PRESS.get(), () -> 16.0);
            BlockStressValues.IMPACTS.register(ModBlocks.HEAVY_PUMP.get(), () -> 8.0);
        });
    }

}
