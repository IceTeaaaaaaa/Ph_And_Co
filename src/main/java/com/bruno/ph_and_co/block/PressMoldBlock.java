package com.bruno.ph_and_co.block;

import com.bruno.ph_and_co.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class PressMoldBlock extends Block implements SimpleWaterloggedBlock {

    public enum MoldType implements StringRepresentable {
        NONE("none"),
        COMPONENT("component"),
        SWORD_BLADE("sword_blade"),
        PICKAXE_HEAD("pickaxe_head"),
        AXE_HEAD("axe_head"),
        SHOVEL_HEAD("shovel_head"),
        HOE_HEAD("hoe_head"),
        NAIL("nail"),
        SCREW("screw"),
        PIPING("piping");

        private final String serializedName;

        MoldType(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public @NotNull String getSerializedName() {
            return serializedName;
        }

        public static MoldType fromStack(ItemStack stack) {
            if (stack.isEmpty()) return NONE;
            Item item = stack.getItem();
            if (item == ModItems.COMPONENT_MOLD.get()) return COMPONENT;
            if (item == ModItems.SWORD_BLADE_MOLD.get()) return SWORD_BLADE;
            if (item == ModItems.PICKAXE_HEAD_MOLD.get()) return PICKAXE_HEAD;
            if (item == ModItems.AXE_HEAD_MOLD.get()) return AXE_HEAD;
            if (item == ModItems.SHOVEL_HEAD_MOLD.get()) return SHOVEL_HEAD;
            if (item == ModItems.HOE_HEAD_MOLD.get()) return HOE_HEAD;
            if (item == ModItems.NAIL_MOLD.get()) return NAIL;
            if (item == ModItems.SCREW_MOLD.get()) return SCREW;
            if (item == ModItems.PIPING_MOLD.get()) return PIPING;
            if (item instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock() instanceof PressMoldBlock pmb) {
                return pmb.getMoldType();
            }
            return NONE;
        }

        public ItemStack toItemStack() {
            return switch (this) {
                case COMPONENT -> new ItemStack(ModItems.COMPONENT_MOLD.get());
                case SWORD_BLADE -> new ItemStack(ModItems.SWORD_BLADE_MOLD.get());
                case PICKAXE_HEAD -> new ItemStack(ModItems.PICKAXE_HEAD_MOLD.get());
                case AXE_HEAD -> new ItemStack(ModItems.AXE_HEAD_MOLD.get());
                case SHOVEL_HEAD -> new ItemStack(ModItems.SHOVEL_HEAD_MOLD.get());
                case HOE_HEAD -> new ItemStack(ModItems.HOE_HEAD_MOLD.get());
                case NAIL -> new ItemStack(ModItems.NAIL_MOLD.get());
                case SCREW -> new ItemStack(ModItems.SCREW_MOLD.get());
                case PIPING -> new ItemStack(ModItems.PIPING_MOLD.get());
                default -> ItemStack.EMPTY;
            };
        }

        public static MoldType byName(String name) {
            if (name == null || name.isEmpty()) return NONE;
            String clean = name.toLowerCase(Locale.ROOT);
            for (MoldType type : values()) {
                if (type.serializedName.equals(clean)) {
                    return type;
                }
            }
            return NONE;
        }
    }

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2.0, 0.0, 2.0, 14.0, 3.0, 14.0),
            Block.box(3.0, 3.0, 3.0, 13.0, 4.0, 13.0)
    );

    private final MoldType moldType;

    public PressMoldBlock(MoldType moldType, Properties properties) {
        super(properties);
        this.moldType = moldType;
        this.registerDefaultState(this.stateDefinition.any().setValue(WATERLOGGED, false));
    }

    public MoldType getMoldType() {
        return moldType;
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
        return this.defaultBlockState().setValue(WATERLOGGED, fluidState.getType() == Fluids.WATER);
    }

    @Override
    protected @NotNull BlockState updateShape(
            BlockState state,
            @NotNull Direction direction,
            @NotNull BlockState neighborState,
            @NotNull LevelAccessor level,
            @NotNull BlockPos pos,
            @NotNull BlockPos neighborPos
    ) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected @NotNull FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }
}
