package com.bruno.ph_and_co.block;

import com.bruno.ph_and_co.blockentity.ModBlockEntities;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class HeavyPumpBlock extends PumpBlock {

    public HeavyPumpBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<PumpBlockEntity> getBlockEntityClass() {
        return PumpBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PumpBlockEntity> getBlockEntityType() {
        return ModBlockEntities.HEAVY_PUMP_BE.get();
    }
}
