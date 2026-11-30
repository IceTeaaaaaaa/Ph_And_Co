package com.bruno.ph_and_co.blockentity;

import com.bruno.ph_and_co.block.ForgingPressBlock;
import com.bruno.ph_and_co.block.PressMoldBlock;
import com.bruno.ph_and_co.recipe.ChanceResult;
import com.bruno.ph_and_co.recipe.ForgingPressRecipe;
import com.bruno.ph_and_co.recipe.ForgingPressRecipeInput;
import com.bruno.ph_and_co.recipe.ModRecipes;
import com.bruno.ph_and_co.thermal.PhAndCoBlueprintMasterySystem;
import com.bruno.ph_and_co.thermal.PhAndCoTemperSystem;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.kinetics.press.PressingBehaviour.PressingBehaviourSpecifics;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ForgingPressBlockEntity extends KineticBlockEntity implements PressingBehaviourSpecifics {

    public PressingBehaviour pressingBehaviour;
    private ItemStack moldStack = ItemStack.EMPTY;

    public ForgingPressBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.FORGING_PRESS_BE.get(), pos, state);
    }

    public ForgingPressBlockEntity(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -1.5, 0).expandTowards(0, 1, 0);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        pressingBehaviour = new PressingBehaviour(this);
        behaviours.add(pressingBehaviour);
    }

    public PressingBehaviour getPressingBehaviour() {
        return pressingBehaviour;
    }

    public ItemStack getMoldStack() {
        if (moldStack.isEmpty()) {
            BlockState state = getBlockState();
            if (state.hasProperty(ForgingPressBlock.MOLD)) {
                PressMoldBlock.MoldType type = state.getValue(ForgingPressBlock.MOLD);
                if (type != PressMoldBlock.MoldType.NONE) {
                    moldStack = type.toItemStack();
                }
            }
        }
        return moldStack;
    }

    public PressMoldBlock.MoldType getMoldType() {
        BlockState state = getBlockState();
        if (state.hasProperty(ForgingPressBlock.MOLD)) {
            PressMoldBlock.MoldType fromState = state.getValue(ForgingPressBlock.MOLD);
            if (fromState != PressMoldBlock.MoldType.NONE) {
                return fromState;
            }
        }
        return PressMoldBlock.MoldType.fromStack(moldStack);
    }

    public void setMoldStack(ItemStack newMold) {
        this.moldStack = newMold.isEmpty() ? ItemStack.EMPTY : newMold.copyWithCount(1);
        PressMoldBlock.MoldType moldType = PressMoldBlock.MoldType.fromStack(this.moldStack);
        if (level != null && !level.isClientSide()) {
            BlockState current = getBlockState();
            if (current.hasProperty(ForgingPressBlock.MOLD) && current.getValue(ForgingPressBlock.MOLD) != moldType) {
                level.setBlock(worldPosition, current.setValue(ForgingPressBlock.MOLD, moldType), 3);
            }
        }
        setChanged();
        sendData();
    }

    public Optional<RecipeHolder<ForgingPressRecipe>> getRecipe(ItemStack inputStack) {
        if (level == null || inputStack.isEmpty()) {
            return Optional.empty();
        }
        ItemStack activeMold = getMoldStack();
        if (activeMold.isEmpty()) {
            return Optional.empty();
        }
        ForgingPressRecipeInput input = new ForgingPressRecipeInput(inputStack, activeMold);
        return level.getRecipeManager().getRecipeFor(ModRecipes.FORGING_PRESS_TYPE.get(), input, level);
    }

    private List<ItemStack> rollRecipeResults(ForgingPressRecipe recipe, ItemStack inputStack) {
        List<ItemStack> generated = new ArrayList<>();
        for (ChanceResult chanceResult : recipe.results()) {
            if (chanceResult.chance() < 1.0f && level != null && level.random.nextFloat() >= chanceResult.chance()) {
                continue;
            }
            ItemStack out = chanceResult.stack().copy();
            if (!out.isEmpty()) {
                inheritThermalTemperature(inputStack, out);
                generated.add(out);
            }
        }
        return generated;
    }

    private static void inheritThermalTemperature(ItemStack inputStack, ItemStack outputStack) {
        var thermalType = PhAndCoThermalSystem.componentType();
        var inputThermal = inputStack.get(thermalType);
        if (inputThermal != null) {
            boolean shouldCarryHeat = outputStack.is(PhAndCoThermalSystem.OVG_TOOL_PARTS)
                    || outputStack.is(PhAndCoThermalSystem.OVG_HEATED_METALS)
                    || outputStack.is(PhAndCoThermalSystem.OVG_HOT_ITEMS)
                    || PhAndCoTemperSystem.TemperProfileReloadListener.findForStack(outputStack).isPresent();
            if (shouldCarryHeat) {
                PhAndCoThermalSystem.applyTemperature(outputStack, inputThermal.temperature());
            }
        }
    }

    @Override
    public boolean tryProcessInBasin(boolean simulate) {
        return PhAndCoBlueprintMasterySystem.tryProcessBlueprintInBasin(level, worldPosition, simulate);
    }

    @Override
    public boolean tryProcessInWorld(ItemEntity itemEntity, boolean simulate) {
        if (level == null) return false;
        ItemStack item = itemEntity.getItem();
        Optional<RecipeHolder<ForgingPressRecipe>> recipeOpt = getRecipe(item);
        if (recipeOpt.isEmpty()) {
            return PhAndCoBlueprintMasterySystem.tryProcessBlueprintInWorld(itemEntity, simulate);
        }
        if (simulate) {
            return true;
        }

        pressingBehaviour.particleItems.add(item.copy());
        List<ItemStack> created = rollRecipeResults(recipeOpt.get().value(), item);
        item.shrink(1);

        if (item.isEmpty()) {
            if (!created.isEmpty()) {
                itemEntity.setItem(created.getFirst().copy());
                for (int i = 1; i < created.size(); i++) {
                    spawnResultEntity(itemEntity, created.get(i));
                }
            } else {
                itemEntity.discard();
            }
        } else {
            for (ItemStack result : created) {
                spawnResultEntity(itemEntity, result);
            }
        }

        sendData();
        return true;
    }

    private void spawnResultEntity(ItemEntity sourceEntity, ItemStack stack) {
        if (level == null || stack.isEmpty()) return;
        ItemEntity createdEntity = new ItemEntity(level, sourceEntity.getX(), sourceEntity.getY(), sourceEntity.getZ(), stack.copy());
        createdEntity.setDefaultPickUpDelay();
        createdEntity.setDeltaMovement(VecHelper.offsetRandomly(Vec3.ZERO, level.random, 0.05f));
        level.addFreshEntity(createdEntity);
    }

    @Override
    public boolean tryProcessOnBelt(TransportedItemStack input, List<ItemStack> outputList, boolean simulate) {
        Optional<RecipeHolder<ForgingPressRecipe>> recipeOpt = getRecipe(input.stack);
        if (recipeOpt.isEmpty()) {
            return false;
        }
        if (simulate) {
            return true;
        }

        pressingBehaviour.particleItems.add(input.stack.copy());
        List<ItemStack> outputs = rollRecipeResults(recipeOpt.get().value(), input.stack);
        outputList.addAll(outputs);
        sendData();
        return true;
    }

    @Override
    public void onPressingCompleted() {
    }

    @Override
    public boolean canProcessInBulk() {
        return false;
    }

    @Override
    public int getParticleAmount() {
        return 15;
    }

    @Override
    public float getKineticSpeed() {
        return getSpeed();
    }

    @Override
    public float calculateStressApplied() {
        // Requires twice as much SU as a normal Create Mechanical Press (8.0 * 2 = 16.0 SU/RPM)
        float impact = 16.0f;
        this.lastStressApplied = impact;
        return impact;
    }

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        if (!moldStack.isEmpty()) {
            compound.put("MoldStack", moldStack.saveOptional(registries));
        }
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        if (compound.contains("MoldStack")) {
            this.moldStack = ItemStack.parseOptional(registries, compound.getCompound("MoldStack"));
        } else {
            this.moldStack = ItemStack.EMPTY;
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        ItemStack currentMold = getMoldStack();
        if (!currentMold.isEmpty()) {
            tooltip.add(Component.literal("    ")
                    .append(Component.translatable("tooltip.ph_and_co.forging_press.mold").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                    .append(currentMold.getHoverName().copy().withStyle(ChatFormatting.GOLD)));
        } else {
            tooltip.add(Component.literal("    ")
                    .append(Component.translatable("tooltip.ph_and_co.forging_press.no_mold").withStyle(ChatFormatting.DARK_GRAY)));
        }
        return true;
    }
}
