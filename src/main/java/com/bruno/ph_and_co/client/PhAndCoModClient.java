package com.bruno.ph_and_co.client;

import com.bruno.ph_and_co.block.ModBlocks;
import com.bruno.ph_and_co.block.ModFluids;
import com.bruno.ph_and_co.blockentity.ModBlockEntities;
import com.bruno.ph_and_co.client.ponder.PhAndCoPonderPlugin;
import com.bruno.ph_and_co.item.ModItems;
import com.bruno.ph_and_co.PhAndCoMod;
import com.mojang.logging.LogUtils;
import com.simibubi.create.content.fluids.pump.PumpRenderer;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

@Mod(value = PhAndCoMod.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = PhAndCoMod.MOD_ID, value = Dist.CLIENT)
public class PhAndCoModClient {

    private static final Logger LOGGER = LogUtils.getLogger();

    static {
        // Ensure PartialModels & CTSpriteShiftEntries are registered before model baking
        var ignoredHead = ForgingPressRenderer.FORGING_PRESS_HEAD;
        var ignoredSide = HeavyTankModel.SIDE;
        var ignoredTop = HeavyTankModel.TOP;
        var ignoredInner = HeavyTankModel.INNER;
    }

    public PhAndCoModClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SuppressWarnings("deprecation")
    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        LOGGER.info(">>> Phleguethon & Cocytus CLIENT INITIALIZED <<<");
        LOGGER.info("Welcome, {}", Minecraft.getInstance().getUser().getName());
        event.enqueueWork(() -> {
            PonderIndex.addPlugin(new PhAndCoPonderPlugin());

            ItemBlockRenderTypes.setRenderLayer(ModBlocks.HEAVY_TANK.get(), RenderType.cutoutMipped());

            // Set translucent render layers for semi-transparent acid fluids and hot water
            ItemBlockRenderTypes.setRenderLayer(ModFluids.SULFURIC_ACID.source().get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.SULFURIC_ACID.flowing().get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.HYDROCHLORIC_ACID.source().get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.HYDROCHLORIC_ACID.flowing().get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.HOT_WATER.source().get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.HOT_WATER.flowing().get(), RenderType.translucent());

            Item forgingPressItem = ModBlocks.FORGING_PRESS.get().asItem();
            TooltipModifier.REGISTRY.register(
                    forgingPressItem,
                    new ItemDescription.Modifier(forgingPressItem, FontHelper.Palette.STANDARD_CREATE)
                            .andThen(TooltipModifier.mapNull(KineticStats.create(forgingPressItem)))
            );

            Item heavyPumpItem = ModBlocks.HEAVY_PUMP.get().asItem();
            TooltipModifier.REGISTRY.register(
                    heavyPumpItem,
                    new ItemDescription.Modifier(heavyPumpItem, FontHelper.Palette.STANDARD_CREATE)
                            .andThen(TooltipModifier.mapNull(KineticStats.create(heavyPumpItem)))
            );

            Item[] describedBlockItems = {
                    ModBlocks.HEAVY_TANK.get().asItem(),
                    ModBlocks.COPPER_RADIATOR.get().asItem(),
                    ModBlocks.SILVER_RADIATOR.get().asItem(),
                    ModBlocks.GOLD_RADIATOR.get().asItem(),
                    ModBlocks.HEAVY_FLUID_PIPE.get().asItem()
            };
            for (Item descItem : describedBlockItems) {
                TooltipModifier.REGISTRY.register(
                        descItem,
                        new ItemDescription.Modifier(descItem, FontHelper.Palette.STANDARD_CREATE)
                );
            }

            Item[] moldItems = {
                    ModItems.COMPONENT_MOLD.get(),
                    ModItems.SWORD_BLADE_MOLD.get(),
                    ModItems.PICKAXE_HEAD_MOLD.get(),
                    ModItems.AXE_HEAD_MOLD.get(),
                    ModItems.SHOVEL_HEAD_MOLD.get(),
                    ModItems.HOE_HEAD_MOLD.get(),
                    ModItems.NAIL_MOLD.get(),
                    ModItems.SCREW_MOLD.get(),
                    ModItems.PIPING_MOLD.get()
            };
            for (Item moldItem : moldItems) {
                TooltipModifier.REGISTRY.register(
                        moldItem,
                        new ItemDescription.Modifier(moldItem, FontHelper.Palette.STANDARD_CREATE)
                );
            }
        });
    }

    @SubscribeEvent
    static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register(
                (state, level, pos, tintIndex) -> level != null && pos != null ? BiomeColors.getAverageWaterColor(level, pos) : 0x3F76E4,
                ModBlocks.WATER_JAR.get()
        );
        event.register(
                (state, level, pos, tintIndex) -> 0xE5B526,
                ModBlocks.SUNFLOWER_OIL_JAR.get(),
                ModBlocks.OIL_CAULDRON.get()
        );
        event.register(
                (state, level, pos, tintIndex) -> 0x76D4D0,
                ModBlocks.BRINE_JAR.get(),
                ModBlocks.BRINE_CAULDRON.get()
        );
    }

    @SubscribeEvent
    static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(
                (stack, tintIndex) -> tintIndex == 0 ? 0xFF3F76E4 : 0xFFFFFFFF,
                ModItems.WATER_JAR.get()
        );
        event.register(
                (stack, tintIndex) -> tintIndex == 0 ? 0xFFE5B526 : 0xFFFFFFFF,
                ModItems.SUNFLOWER_OIL_JAR.get()
        );
        event.register(
                (stack, tintIndex) -> tintIndex == 0 ? 0xFF76D4D0 : 0xFFFFFFFF,
                ModItems.BRINE_JAR.get()
        );
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {

        event.registerBlockEntityRenderer(BlockEntityType.FURNACE, ColdFurnaceRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityType.BLAST_FURNACE, ColdFurnaceRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityType.SMOKER, ColdFurnaceRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FORGING_PRESS_BE.get(), ForgingPressRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HEAVY_TANK_BE.get(), HeavyTankRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HEAVY_PUMP_BE.get(), PumpRenderer::new);
    }

    @SubscribeEvent
    static void onRegisterClientExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {

        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public @NotNull ResourceLocation getStillTexture() {
                return ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/molten_glass_still");
            }
            @Override
            public @NotNull ResourceLocation getFlowingTexture() {
                return ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/molten_glass_flow");
            }
        }, ModFluids.MOLTEN_GLASS.type().get());

        registerTintedMoltenFluid(event, ModFluids.MOLTEN_BRASS, 0xFFE8B138);
        registerTintedMoltenFluid(event, ModFluids.MOLTEN_GOLD, 0xFFFFD700);
        registerTintedMoltenFluid(event, ModFluids.MOLTEN_COPPER, 0xFFE07348);
        registerTintedMoltenFluid(event, ModFluids.MOLTEN_IRON, 0xFFE35A36);
        registerTintedMoltenFluid(event, ModFluids.MOLTEN_STEEL, 0xFFB0BAC4);
        registerTintedMoltenFluid(event, ModFluids.MOLTEN_SILVER, 0xFFD8E2EA);

        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public @NotNull ResourceLocation getStillTexture() {
                return ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/sulfuric_acid_still");
            }
            @Override
            public @NotNull ResourceLocation getFlowingTexture() {
                return ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/sulfuric_acid_flow");
            }
        }, ModFluids.SULFURIC_ACID.type().get());


        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public @NotNull ResourceLocation getStillTexture() {
                return ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/hydrochloric_acid_still");
            }
            @Override
            public @NotNull ResourceLocation getFlowingTexture() {
                return ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/hydrochloric_acid_flow");
            }
        }, ModFluids.HYDROCHLORIC_ACID.type().get());

        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public @NotNull ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }
            @Override
            public @NotNull ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }
            @Override
            public int getTintColor() {
                return 0xFFE87A5A;
            }
        }, ModFluids.HOT_WATER.type().get());
    }

    private static void registerTintedMoltenFluid(
            net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event,
            ModFluids.FluidRegistryObject fluidObj,
            int tintArgb
    ) {
        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public @NotNull ResourceLocation getStillTexture() {
                return ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/molten_glass_still");
            }
            @Override
            public @NotNull ResourceLocation getFlowingTexture() {
                return ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/molten_glass_flow");
            }
            @Override
            public int getTintColor() {
                return tintArgb;
            }
        }, fluidObj.type().get());
    }
}
