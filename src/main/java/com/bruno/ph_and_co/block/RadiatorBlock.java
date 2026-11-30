package com.bruno.ph_and_co.block;

import com.bruno.ph_and_co.blockentity.ModBlockEntities;
import com.bruno.ph_and_co.blockentity.RadiatorBlockEntity;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RadiatorBlock extends Block implements EntityBlock, IWrenchable {

    public enum Tier implements StringRepresentable {
        COPPER("copper", 1, 80, 8000, 0xFFE07348),
        SILVER("silver", 2, 200, 16000, 0xFFD8E2EA),
        GOLD("gold", 3, 480, 32000, 0xFFFFD700);

        private final String name;
        private final int tierLevel;
        private final int baseCoolingMbPerTick;
        private final int bufferCapacityMb;
        private final int tintColor;

        Tier(String name, int tierLevel, int baseCoolingMbPerTick, int bufferCapacityMb, int tintColor) {
            this.name = name;
            this.tierLevel = tierLevel;
            this.baseCoolingMbPerTick = baseCoolingMbPerTick;
            this.bufferCapacityMb = bufferCapacityMb;
            this.tintColor = tintColor;
        }

        @Override
        public @NotNull String getSerializedName() {
            return name;
        }

        public int getTierLevel() {
            return tierLevel;
        }

        public int getBaseCoolingMbPerTick() {
            return baseCoolingMbPerTick;
        }

        public int getBufferCapacityMb() {
            return bufferCapacityMb;
        }

        public int getTintColor() {
            return tintColor;
        }
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final Tier tier;

    public RadiatorBlock(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public Tier getTier() {
        return tier;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected @NotNull BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected @NotNull BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new RadiatorBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        if (type == ModBlockEntities.RADIATOR_BE.get()) {
            return (lvl, pos, st, be) -> ((RadiatorBlockEntity) be).tick();
        }
        return null;
    }
}
