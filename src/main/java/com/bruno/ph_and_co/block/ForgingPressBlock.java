package com.bruno.ph_and_co.block;

import com.bruno.ph_and_co.blockentity.ForgingPressBlockEntity;
import com.bruno.ph_and_co.blockentity.ModBlockEntities;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

public class ForgingPressBlock extends HorizontalKineticBlock implements IBE<ForgingPressBlockEntity> {

    public static final EnumProperty<PressMoldBlock.MoldType> MOLD =
            EnumProperty.create("mold", PressMoldBlock.MoldType.class);

    public ForgingPressBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(MOLD, PressMoldBlock.MoldType.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MOLD);
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter worldIn, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        if (context instanceof EntityCollisionContext ecc && ecc.getEntity() instanceof Player) {
            return AllShapes.CASING_14PX.get(Direction.DOWN);
        }
        return AllShapes.MECHANICAL_PROCESSOR_SHAPE;
    }

    @Override
    public boolean canSurvive(@NotNull BlockState state, @NotNull LevelReader worldIn, @NotNull BlockPos pos) {
        return !BasinBlock.isBasin(worldIn, pos.below());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction prefferedSide = getPreferredHorizontalFacing(context);
        if (prefferedSide != null) {
            return defaultBlockState().setValue(HORIZONTAL_FACING, prefferedSide);
        }
        return super.getStateForPlacement(context);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
            @NotNull ItemStack stack,
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull BlockHitResult hitResult
    ) {
        PressMoldBlock.MoldType heldMoldType = PressMoldBlock.MoldType.fromStack(stack);
        if (heldMoldType != PressMoldBlock.MoldType.NONE) {
            if (level.getBlockEntity(pos) instanceof ForgingPressBlockEntity pressBe) {
                if (!level.isClientSide()) {
                    ItemStack oldMold = pressBe.getMoldStack();
                    ItemStack newMold = stack.copyWithCount(1);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    if (!oldMold.isEmpty()) {
                        Inventory inv = player.getInventory();
                        if (!inv.add(oldMold)) {
                            player.drop(oldMold, false);
                        }
                    }
                    pressBe.setMoldStack(newMold);
                    level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.5f, 1.35f);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull BlockHitResult hitResult
    ) {
        if (player.getMainHandItem().isEmpty() && level.getBlockEntity(pos) instanceof ForgingPressBlockEntity pressBe) {
            ItemStack currentMold = pressBe.getMoldStack();
            if (!currentMold.isEmpty()) {
                if (!level.isClientSide()) {
                    ItemStack extracted = currentMold.copy();
                    pressBe.setMoldStack(ItemStack.EMPTY);
                    if (!player.getInventory().add(extracted)) {
                        player.drop(extracted, false);
                    }
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8f, 1.0f);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
    }

    @Override
    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            if (world.getBlockEntity(pos) instanceof ForgingPressBlockEntity pressBe) {
                ItemStack mold = pressBe.getMoldStack();
                if (!mold.isEmpty()) {
                    Block.popResource(world, pos, mold.copy());
                    pressBe.setMoldStack(ItemStack.EMPTY);
                }
            }
        }
        super.onRemove(state, world, pos, newState, isMoving);
    }

    @Override
    public Class<ForgingPressBlockEntity> getBlockEntityClass() {
        return ForgingPressBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ForgingPressBlockEntity> getBlockEntityType() {
        return ModBlockEntities.FORGING_PRESS_BE.get();
    }

    @Override
    protected boolean isPathfindable(@NotNull BlockState state, @NotNull PathComputationType pathComputationType) {
        return false;
    }
}
