package com.bruno.ph_and_co.item;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

public class GlassJarItem extends BlockItem {

    public GlassJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player != null && !player.isSecondaryUseActive()) {
            BlockHitResult fluidHit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            if (fluidHit.getType() == HitResult.Type.BLOCK) {
                BlockPos fluidPos = fluidHit.getBlockPos();
                if (level.mayInteract(player, fluidPos) && level.getFluidState(fluidPos).is(FluidTags.WATER)) {
                    ItemStack heldStack = context.getItemInHand();
                    level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0f, 1.0f);
                    level.gameEvent(player, GameEvent.FLUID_PICKUP, fluidPos);
                    player.awardStat(Stats.ITEM_USED.get(this));
                    ItemStack filled = ItemUtils.createFilledResult(heldStack, player, new ItemStack(ModItems.WATER_JAR.get()));
                    player.setItemInHand(context.getHand(), filled);
                    return InteractionResult.sidedSuccess(level.isClientSide());
                }
            }
        }
        return super.useOn(context);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand usedHand) {
        ItemStack heldStack = player.getItemInHand(usedHand);
        BlockHitResult fluidHit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (fluidHit.getType() == HitResult.Type.BLOCK) {
            BlockPos fluidPos = fluidHit.getBlockPos();
            if (!level.mayInteract(player, fluidPos)) {
                return InteractionResultHolder.pass(heldStack);
            }
            if (level.getFluidState(fluidPos).is(FluidTags.WATER)) {
                level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0f, 1.0f);
                level.gameEvent(player, GameEvent.FLUID_PICKUP, fluidPos);
                player.awardStat(Stats.ITEM_USED.get(this));
                return InteractionResultHolder.sidedSuccess(
                        ItemUtils.createFilledResult(heldStack, player, new ItemStack(ModItems.WATER_JAR.get())),
                        level.isClientSide()
                );
            }
        }
        return InteractionResultHolder.pass(heldStack);
    }
}
