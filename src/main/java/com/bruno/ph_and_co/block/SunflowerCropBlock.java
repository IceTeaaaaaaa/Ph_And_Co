package com.bruno.ph_and_co.block;

import com.bruno.ph_and_co.item.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SunflowerCropBlock extends DoublePlantBlock implements BonemealableBlock {
    public static final MapCodec<SunflowerCropBlock> CODEC = simpleCodec(SunflowerCropBlock::new);

    // 12 total stages: 0..6 (7 stages, 1 block tall) and 7..11 (5 stages, 2 blocks tall)
    public static final int MAX_AGE = 11;
    public static final int DOUBLE_PLANT_AGE_INTERSECTION = 7;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, MAX_AGE);

    private static final VoxelShape[] LOWER_SHAPE_BY_AGE = new VoxelShape[]{
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 2.0D, 14.0D),   // stage 0
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 4.0D, 14.0D),   // stage 1
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 6.0D, 14.0D),   // stage 2
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 8.0D, 14.0D),   // stage 3
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 11.0D, 14.0D),  // stage 4
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 13.0D, 14.0D),  // stage 5
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D),  // stage 6
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D),  // stage 7
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D),  // stage 8
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D),  // stage 9
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D),  // stage 10
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D)   // stage 11
    };

    private static final VoxelShape[] UPPER_SHAPE_BY_AGE = new VoxelShape[]{
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 4.0D, 14.0D),   // stage 7
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 7.0D, 14.0D),   // stage 8
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 10.0D, 14.0D),  // stage 9
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 13.0D, 14.0D),  // stage 10
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D)   // stage 11
    };

    public SunflowerCropBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(AGE, 0));
    }

    @Override
    public @NotNull MapCodec<SunflowerCropBlock> codec() {
        return CODEC;
    }

    public static boolean isDouble(int age) {
        return age >= DOUBLE_PLANT_AGE_INTERSECTION;
    }

    public boolean isMaxAge(BlockState state) {
        return state.getValue(AGE) >= MAX_AGE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        return this.defaultBlockState();
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        // Starts at stage 0 (1 block tall), so do not place an upper half on initial placement
    }

    @Override
    protected boolean canBeReplaced(@NotNull BlockState state, @NotNull BlockPlaceContext useContext) {
        return false;
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        int age = state.getValue(AGE);
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            int upperIndex = Mth.clamp(age - DOUBLE_PLANT_AGE_INTERSECTION, 0, UPPER_SHAPE_BY_AGE.length - 1);
            return UPPER_SHAPE_BY_AGE[upperIndex];
        }
        return LOWER_SHAPE_BY_AGE[age];
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return state.getBlock() instanceof FarmBlock;
    }

    @Override
    protected boolean canSurvive(BlockState state, @NotNull LevelReader level, @NotNull BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            if (!isDouble(state.getValue(AGE))) {
                return false;
            }
            BlockState belowState = level.getBlockState(pos.below());
            return belowState.is(this)
                    && belowState.getValue(HALF) == DoubleBlockHalf.LOWER
                    && isDouble(belowState.getValue(AGE));
        } else {
            if (isDouble(state.getValue(AGE))) {
                BlockState aboveState = level.getBlockState(pos.above());
                if (!aboveState.is(this) || aboveState.getValue(HALF) != DoubleBlockHalf.UPPER) {
                    return false;
                }
            }
            BlockPos belowPos = pos.below();
            BlockState belowState = level.getBlockState(belowPos);
            TriState soilDecision = belowState.canSustainPlant(level, belowPos, Direction.UP, state);
            boolean validSoil = !soilDecision.isDefault() ? soilDecision.isTrue() : this.mayPlaceOn(belowState, level, belowPos);
            return validSoil && sufficientLight(level, pos);
        }
    }

    @Override
    protected @NotNull BlockState updateShape(BlockState state, @NotNull Direction facing, @NotNull BlockState facingState,
                                              @NotNull LevelAccessor level, @NotNull BlockPos currentPos, @NotNull BlockPos facingPos) {
        if (isDouble(state.getValue(AGE))) {
            DoubleBlockHalf half = state.getValue(HALF);
            if (facing.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (facing == Direction.UP)) {
                if (!facingState.is(this) || facingState.getValue(HALF) == half) {
                    return Blocks.AIR.defaultBlockState();
                }
            }
            if (half == DoubleBlockHalf.LOWER && facing == Direction.DOWN && !state.canSurvive(level, currentPos)) {
                return Blocks.AIR.defaultBlockState();
            }
            return state;
        } else {
            return state.canSurvive(level, currentPos) ? state : Blocks.AIR.defaultBlockState();
        }
    }

    @Override
    protected void onRemove(BlockState state, @NotNull Level level, @NotNull BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            DoubleBlockHalf half = state.getValue(HALF);
            BlockPos otherPos = (half == DoubleBlockHalf.LOWER) ? pos.above() : pos.below();
            BlockState otherState = level.getBlockState(otherPos);
            if (otherState.is(this) && otherState.getValue(HALF) != half) {
                // If the upper half was broken by a harvester/machine, ensure the lower half's drops aren't lost
                if (half == DoubleBlockHalf.UPPER) {
                    Block.dropResources(otherState, level, otherPos);
                }
                level.setBlock(otherPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public @NotNull BlockState playerWillDestroy(Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!level.isClientSide) {
            DoubleBlockHalf half = state.getValue(HALF);
            BlockPos otherPos = (half == DoubleBlockHalf.LOWER) ? pos.above() : pos.below();
            BlockState otherState = level.getBlockState(otherPos);
            boolean hasOtherHalf = otherState.is(this) && otherState.getValue(HALF) != half;

            if (hasOtherHalf) {
                level.setBlock(otherPos, Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, otherPos, Block.getId(otherState));
            }

            if (!player.isCreative()) {
                int ageToDrop = (half == DoubleBlockHalf.UPPER && hasOtherHalf)
                        ? otherState.getValue(AGE)
                        : state.getValue(AGE);
                BlockState dropState = state.setValue(HALF, DoubleBlockHalf.LOWER).setValue(AGE, ageToDrop);
                dropResources(dropState, level, pos, null, player, player.getMainHandItem());
            }
        }

        this.spawnDestroyParticles(level, player, pos, state);
        level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(player, state));
        return state;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(@NotNull BlockState state, ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (!level.isAreaLoaded(pos, 1)) return;

        // Clean up any orphaned upper half or lower half missing its upper half
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState below = level.getBlockState(pos.below());
            if (!below.is(this) || below.getValue(HALF) != DoubleBlockHalf.LOWER || !isDouble(below.getValue(AGE))) {
                level.removeBlock(pos, false);
            }
            return;
        }
        if (isDouble(state.getValue(AGE))) {
            BlockState above = level.getBlockState(pos.above());
            if (!above.is(this) || above.getValue(HALF) != DoubleBlockHalf.UPPER) {
                if (above.isAir()) {
                    level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
                } else {
                    level.destroyBlock(pos, true);
                }
                return;
            }
        }

        if (this.isMaxAge(state)) return;

        if (level.getRawBrightness(pos, 0) >= 9) {
            float growthSpeed = getGrowthSpeed(state, level, pos);
            if (CommonHooks.canCropGrow(level, pos, state, random.nextInt((int) (25.0F / growthSpeed) + 1) == 0)) {
                this.grow(level, state, pos, 1);
                CommonHooks.fireCropGrowPost(level, pos, state);
            }
        }
    }

    private void grow(ServerLevel level, BlockState state, BlockPos pos, int ageIncrement) {
        int currentAge = state.getValue(AGE);
        int targetAge = Math.min(currentAge + ageIncrement, MAX_AGE);
        if (isDouble(targetAge) && !canGrowInto(level, pos.above())) {
            targetAge = Math.min(targetAge, DOUBLE_PLANT_AGE_INTERSECTION - 1);
        }
        if (targetAge > currentAge && this.canGrow(level, pos, state, targetAge)) {
            BlockState newLowerState = state.setValue(AGE, targetAge).setValue(HALF, DoubleBlockHalf.LOWER);
            if (isDouble(targetAge)) {
                // Suppress shape updates while placing the lower half so it doesn't break before the upper half is placed!
                level.setBlock(pos, newLowerState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(pos.above(), newLowerState.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
            } else {
                level.setBlock(pos, newLowerState, Block.UPDATE_CLIENTS);
            }
        }
    }

    private boolean canGrowInto(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || (state.is(this) && state.getValue(HALF) == DoubleBlockHalf.UPPER);
    }

    private static boolean sufficientLight(LevelReader level, BlockPos pos) {
        return CropBlock.hasSufficientLight(level, pos);
    }

    private boolean isLower(BlockState state) {
        return state.is(this) && state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    private boolean canGrow(LevelReader reader, BlockPos pos, BlockState state, int targetAge) {
        return !this.isMaxAge(state) && sufficientLight(reader, pos) && (!isDouble(targetAge) || canGrowInto(reader, pos.above()));
    }

    @Nullable
    private PosAndState getLowerHalf(LevelReader level, BlockPos pos, BlockState state) {
        if (this.isLower(state)) {
            return new PosAndState(pos, state);
        } else {
            BlockPos belowPos = pos.below();
            BlockState belowState = level.getBlockState(belowPos);
            return this.isLower(belowState) ? new PosAndState(belowPos, belowState) : null;
        }
    }

    @Override
    public boolean isValidBonemealTarget(@NotNull LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state) {
        PosAndState lower = this.getLowerHalf(level, pos, state);
        return lower != null && this.canGrow(level, lower.pos(), lower.state(), lower.state().getValue(AGE) + 1);
    }

    @Override
    public boolean isBonemealSuccess(@NotNull Level level, @NotNull RandomSource random, @NotNull BlockPos pos, @NotNull BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(@NotNull ServerLevel level, @NotNull RandomSource random, @NotNull BlockPos pos, @NotNull BlockState state) {
        PosAndState lower = this.getLowerHalf(level, pos, state);
        if (lower != null) {
            int increase = Mth.nextInt(random, 1, 3);
            this.grow(level, lower.state(), lower.pos(), increase);
        }
    }

    @Override
    protected void entityInside(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Entity entity) {
        if (entity instanceof Ravager && EventHooks.canEntityGrief(level, entity)) {
            level.destroyBlock(pos, true, entity);
        }
        super.entityInside(state, level, pos, entity);
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return new ItemStack(ModItems.SUNFLOWER_SEEDS.get());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
        super.createBlockStateDefinition(builder);
    }

    protected static float getGrowthSpeed(BlockState blockState, BlockGetter level, BlockPos pos) {
        Block block = blockState.getBlock();
        float speed = 1.0F;
        BlockPos belowPos = pos.below();

        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                float soilBonus = 0.0F;
                BlockPos checkPos = belowPos.offset(dx, 0, dz);
                BlockState soilState = level.getBlockState(checkPos);
                TriState soilDecision = soilState.canSustainPlant(level, checkPos, Direction.UP, blockState);
                boolean canSustain = soilDecision.isDefault() ? (soilState.getBlock() instanceof FarmBlock) : soilDecision.isTrue();

                if (canSustain) {
                    soilBonus = 1.0F;
                    if (soilState.isFertile(level, checkPos)) {
                        soilBonus = 3.0F;
                    }
                }

                if (dx != 0 || dz != 0) {
                    soilBonus /= 4.0F;
                }

                speed += soilBonus;
            }
        }

        BlockPos north = pos.north();
        BlockPos south = pos.south();
        BlockPos west = pos.west();
        BlockPos east = pos.east();
        boolean eastWestSame = level.getBlockState(west).is(block) || level.getBlockState(east).is(block);
        boolean northSouthSame = level.getBlockState(north).is(block) || level.getBlockState(south).is(block);
        if (eastWestSame && northSouthSame) {
            speed /= 2.0F;
        } else {
            boolean diagonalSame = level.getBlockState(west.north()).is(block)
                    || level.getBlockState(east.north()).is(block)
                    || level.getBlockState(east.south()).is(block)
                    || level.getBlockState(west.south()).is(block);
            if (diagonalSame) {
                speed /= 2.0F;
            }
        }

        return speed;
    }

    private record PosAndState(BlockPos pos, BlockState state) {}
}
