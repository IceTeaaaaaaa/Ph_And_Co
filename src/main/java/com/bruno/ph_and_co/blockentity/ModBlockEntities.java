package com.bruno.ph_and_co.blockentity;

import com.bruno.ph_and_co.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlockEntities {
    public static final String MOD_ID = "ph_and_co";

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);

    public static final Supplier<BlockEntityType<HeavyTankBlockEntity>> HEAVY_TANK_BE =
            BLOCK_ENTITIES.register("fluid_tank", () ->
                    BlockEntityType.Builder.of(HeavyTankBlockEntity::new, ModBlocks.HEAVY_TANK.get()).build(null));

    public static final Supplier<BlockEntityType<ForgingPressBlockEntity>> FORGING_PRESS_BE =
            BLOCK_ENTITIES.register("forging_press", () ->
                    BlockEntityType.Builder.of(ForgingPressBlockEntity::new, ModBlocks.FORGING_PRESS.get()).build(null));

    public static final Supplier<BlockEntityType<RadiatorBlockEntity>> RADIATOR_BE =
            BLOCK_ENTITIES.register("radiator", () ->
                    BlockEntityType.Builder.of(
                            RadiatorBlockEntity::new,
                            ModBlocks.COPPER_RADIATOR.get(),
                            ModBlocks.SILVER_RADIATOR.get(),
                            ModBlocks.GOLD_RADIATOR.get()
                    ).build(null));

    public static final Supplier<BlockEntityType<HeavyFluidPipeBlockEntity>> HEAVY_FLUID_PIPE_BE =
            BLOCK_ENTITIES.register("heavy_fluid_pipe", () ->
                    BlockEntityType.Builder.of(HeavyFluidPipeBlockEntity::new, ModBlocks.HEAVY_FLUID_PIPE.get()).build(null));

    public static final Supplier<BlockEntityType<HeavyPumpBlockEntity>> HEAVY_PUMP_BE =
            BLOCK_ENTITIES.register("heavy_pump", () ->
                    BlockEntityType.Builder.of(HeavyPumpBlockEntity::new, ModBlocks.HEAVY_PUMP.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
