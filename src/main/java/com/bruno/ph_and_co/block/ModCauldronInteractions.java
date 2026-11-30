package com.bruno.ph_and_co.block;

import com.bruno.ph_and_co.item.ModItems;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.Map;

public final class ModCauldronInteractions {

    public static final CauldronInteraction.InteractionMap OIL = CauldronInteraction.newInteractionMap("ph_and_co_oil");
    public static final CauldronInteraction.InteractionMap BRINE = CauldronInteraction.newInteractionMap("ph_and_co_brine");

    private ModCauldronInteractions() {}

    public static void bootstrap() {
        Map<Item, CauldronInteraction> emptyMap = CauldronInteraction.EMPTY.map();
        Map<Item, CauldronInteraction> waterMap = CauldronInteraction.WATER.map();
        Map<Item, CauldronInteraction> oilMap = OIL.map();
        Map<Item, CauldronInteraction> brineMap = BRINE.map();

        // -----------------------------------------------------------------
        // Empty Cauldron interactions
        // -----------------------------------------------------------------
        emptyMap.put(ModItems.WATER_JAR.get(), (state, level, pos, player, hand, stack) ->
                fillCauldronFromJar(level, pos, player, hand, stack,
                        Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1)));

        emptyMap.put(ModItems.SUNFLOWER_OIL_JAR.get(), (state, level, pos, player, hand, stack) ->
                fillCauldronFromJar(level, pos, player, hand, stack,
                        ModBlocks.OIL_CAULDRON.get().defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1)));

        emptyMap.put(ModItems.BRINE_JAR.get(), (state, level, pos, player, hand, stack) ->
                fillCauldronFromJar(level, pos, player, hand, stack,
                        ModBlocks.BRINE_CAULDRON.get().defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1)));

        emptyMap.put(ModItems.SUNFLOWER_OIL_BUCKET.get(), (state, level, pos, player, hand, stack) ->
                CauldronInteraction.emptyBucket(
                        level, pos, player, hand, stack,
                        ModBlocks.OIL_CAULDRON.get().defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3),
                        SoundEvents.BUCKET_EMPTY
                ));

        emptyMap.put(ModItems.BRINE_BUCKET.get(), (state, level, pos, player, hand, stack) ->
                CauldronInteraction.emptyBucket(
                        level, pos, player, hand, stack,
                        ModBlocks.BRINE_CAULDRON.get().defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3),
                        SoundEvents.BUCKET_EMPTY
                ));

        // -----------------------------------------------------------------
        // Water Cauldron interactions
        // -----------------------------------------------------------------
        waterMap.put(ModItems.GLASS_JAR.get(), (state, level, pos, player, hand, stack) ->
                scoopCauldronWithJar(state, level, pos, player, hand, stack, ModItems.WATER_JAR.get()));

        waterMap.put(ModItems.WATER_JAR.get(), (state, level, pos, player, hand, stack) ->
                addJarLayerToCauldron(state, level, pos, player, hand, stack));

        // Mixing Salt directly into a Water Cauldron turns it into a Brine Cauldron
        waterMap.put(ModItems.SALT.get(), (state, level, pos, player, hand, stack) -> {
            int currentLevel = state.getValue(LayeredCauldronBlock.LEVEL);
            if (!level.isClientSide()) {
                Item item = stack.getItem();
                if (!player.getAbilities().instabuild) {
                    int toConsume = Math.min(currentLevel, stack.getCount());
                    stack.shrink(toConsume);
                }
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(item));
                BlockState brineState = ModBlocks.BRINE_CAULDRON.get()
                        .defaultBlockState()
                        .setValue(LayeredCauldronBlock.LEVEL, currentLevel);
                level.setBlockAndUpdate(pos, brineState);
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 1.0f, 1.2f);
                level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, 12, 0.25, 0.1, 0.25, 0.05);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        });

        // -----------------------------------------------------------------
        // Sunflower Oil Cauldron interactions
        // -----------------------------------------------------------------
        oilMap.put(ModItems.GLASS_JAR.get(), (state, level, pos, player, hand, stack) ->
                scoopCauldronWithJar(state, level, pos, player, hand, stack, ModItems.SUNFLOWER_OIL_JAR.get()));

        oilMap.put(ModItems.SUNFLOWER_OIL_JAR.get(), (state, level, pos, player, hand, stack) ->
                addJarLayerToCauldron(state, level, pos, player, hand, stack));

        oilMap.put(ModItems.SUNFLOWER_OIL_BUCKET.get(), (state, level, pos, player, hand, stack) ->
                fillExistingCauldronWithBucket(state, level, pos, player, hand, stack, ModBlocks.OIL_CAULDRON.get()));

        oilMap.put(Items.BUCKET, (state, level, pos, player, hand, stack) ->
                CauldronInteraction.fillBucket(
                        state, level, pos, player, hand, stack,
                        new ItemStack(ModItems.SUNFLOWER_OIL_BUCKET.get()),
                        s -> s.getValue(LayeredCauldronBlock.LEVEL) == 3,
                        SoundEvents.BUCKET_FILL
                ));

        // -----------------------------------------------------------------
        // Brine Cauldron interactions
        // -----------------------------------------------------------------
        brineMap.put(ModItems.GLASS_JAR.get(), (state, level, pos, player, hand, stack) ->
                scoopCauldronWithJar(state, level, pos, player, hand, stack, ModItems.BRINE_JAR.get()));

        brineMap.put(ModItems.BRINE_JAR.get(), (state, level, pos, player, hand, stack) ->
                addJarLayerToCauldron(state, level, pos, player, hand, stack));

        brineMap.put(ModItems.BRINE_BUCKET.get(), (state, level, pos, player, hand, stack) ->
                fillExistingCauldronWithBucket(state, level, pos, player, hand, stack, ModBlocks.BRINE_CAULDRON.get()));

        brineMap.put(Items.BUCKET, (state, level, pos, player, hand, stack) ->
                CauldronInteraction.fillBucket(
                        state, level, pos, player, hand, stack,
                        new ItemStack(ModItems.BRINE_BUCKET.get()),
                        s -> s.getValue(LayeredCauldronBlock.LEVEL) == 3,
                        SoundEvents.BUCKET_FILL
                ));
    }

    private static ItemInteractionResult fillCauldronFromJar(
            net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos,
            net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand,
            ItemStack stack,
            BlockState newCauldronState
    ) {
        if (!level.isClientSide()) {
            Item item = stack.getItem();
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.GLASS_JAR.get())));
            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(item));
            level.setBlockAndUpdate(pos, newCauldronState);
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
            level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    private static ItemInteractionResult addJarLayerToCauldron(
            BlockState state,
            net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos,
            net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand,
            ItemStack stack
    ) {
        if (state.getValue(LayeredCauldronBlock.LEVEL) == 3) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            Item item = stack.getItem();
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.GLASS_JAR.get())));
            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(item));
            level.setBlockAndUpdate(pos, state.cycle(LayeredCauldronBlock.LEVEL));
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
            level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    private static ItemInteractionResult scoopCauldronWithJar(
            BlockState state,
            net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos,
            net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand,
            ItemStack stack,
            Item filledJarItem
    ) {
        if (!level.isClientSide()) {
            Item item = stack.getItem();
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(filledJarItem)));
            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(item));
            LayeredCauldronBlock.lowerFillLevel(state, level, pos);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0f, 1.0f);
            level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    private static ItemInteractionResult fillExistingCauldronWithBucket(
            BlockState state,
            net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos,
            net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand,
            ItemStack stack,
            Block cauldronBlock
    ) {
        if (state.getValue(LayeredCauldronBlock.LEVEL) == 3) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return CauldronInteraction.emptyBucket(
                level, pos, player, hand, stack,
                cauldronBlock.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3),
                SoundEvents.BUCKET_EMPTY
        );
    }
}
