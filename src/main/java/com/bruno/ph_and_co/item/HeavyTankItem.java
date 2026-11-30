package com.bruno.ph_and_co.item;

import com.bruno.ph_and_co.block.HeavyTankBlock;
import com.bruno.ph_and_co.blockentity.HeavyTankBlockEntity;
import com.bruno.ph_and_co.blockentity.ModBlockEntities;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class HeavyTankItem extends BlockItem {

    public HeavyTankItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public @NotNull InteractionResult place(@NotNull BlockPlaceContext ctx) {
        InteractionResult initialResult = super.place(ctx);
        if (!initialResult.consumesAction()) {
            return initialResult;
        }
        tryMultiPlace(ctx);
        return initialResult;
    }

    private void tryMultiPlace(BlockPlaceContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return;
        if (player.isShiftKeyDown()) return;

        Direction face = ctx.getClickedFace();
        if (!face.getAxis().isVertical()) return;

        ItemStack stack = ctx.getItemInHand();
        Level world = ctx.getLevel();
        BlockPos placedPos = ctx.getClickedPos();
        BlockPos placedOnPos = placedPos.relative(face.getOpposite());
        BlockState placedOnState = world.getBlockState(placedOnPos);

        if (!HeavyTankBlock.isTank(placedOnState)) return;

        HeavyTankBlockEntity tankAt = ConnectivityHandler.partAt(ModBlockEntities.HEAVY_TANK_BE.get(), world, placedOnPos);
        if (tankAt == null) return;
        HeavyTankBlockEntity controllerBE = tankAt.getControllerBE();
        if (controllerBE == null) return;

        int width = controllerBE.getWidth();
        if (width == 1) return;

        int tanksToPlace = 0;
        BlockPos startPos = face == Direction.DOWN
                ? controllerBE.getBlockPos().below()
                : controllerBE.getBlockPos().above(controllerBE.getHeight());

        if (startPos.getY() != placedPos.getY()) return;

        for (int xOffset = 0; xOffset < width; xOffset++) {
            for (int zOffset = 0; zOffset < width; zOffset++) {
                BlockPos offsetPos = startPos.offset(xOffset, 0, zOffset);
                BlockState blockState = world.getBlockState(offsetPos);
                if (HeavyTankBlock.isTank(blockState)) continue;
                if (!blockState.canBeReplaced()) return;
                tanksToPlace++;
            }
        }

        if (!player.isCreative() && stack.getCount() < tanksToPlace) return;

        for (int xOffset = 0; xOffset < width; xOffset++) {
            for (int zOffset = 0; zOffset < width; zOffset++) {
                BlockPos offsetPos = startPos.offset(xOffset, 0, zOffset);
                BlockState blockState = world.getBlockState(offsetPos);
                if (HeavyTankBlock.isTank(blockState)) continue;
                BlockPlaceContext context = BlockPlaceContext.at(ctx, offsetPos, face);
                super.place(context);
            }
        }
    }
}
