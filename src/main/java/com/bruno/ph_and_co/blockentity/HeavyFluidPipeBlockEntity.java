package com.bruno.ph_and_co.blockentity;

import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class HeavyFluidPipeBlockEntity extends FluidPipeBlockEntity {

    public HeavyFluidPipeBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.HEAVY_FLUID_PIPE_BE.get(), pos, state);
    }

    public HeavyFluidPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }
}
