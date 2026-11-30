package com.bruno.ph_and_co.event;

import com.bruno.ph_and_co.block.ModFluids;
import com.bruno.ph_and_co.blockentity.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;

@EventBusSubscriber(modid = "ph_and_co")
public class ModCapabilities {

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {

        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.HEAVY_TANK_BE.get(),
                (blockEntity, side) -> blockEntity.getFluidHandler(side)
        );

        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.HEAVY_TANK_BE.get(),
                (blockEntity, side) -> blockEntity.getItemHandler(side)
        );

        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.RADIATOR_BE.get(),
                (blockEntity, side) -> blockEntity.getFluidHandler(side)
        );

        // Register FluidBucketWrapper item fluid capabilities for all custom fluid buckets
        // so Create Smart Fluid Pipes, Attribute Filters, Item Drains, and Spouts recognize them!
        event.registerItem(
                Capabilities.FluidHandler.ITEM,
                (stack, ctx) -> new FluidBucketWrapper(stack),
                ModFluids.HOT_WATER.bucket().get(),
                ModFluids.MOLTEN_GLASS.bucket().get(),
                ModFluids.MOLTEN_BRASS.bucket().get(),
                ModFluids.MOLTEN_GOLD.bucket().get(),
                ModFluids.MOLTEN_COPPER.bucket().get(),
                ModFluids.MOLTEN_SILVER.bucket().get(),
                ModFluids.MOLTEN_IRON.bucket().get(),
                ModFluids.MOLTEN_STEEL.bucket().get(),
                ModFluids.SULFURIC_ACID.bucket().get(),
                ModFluids.HYDROCHLORIC_ACID.bucket().get()
        );
    }
}
