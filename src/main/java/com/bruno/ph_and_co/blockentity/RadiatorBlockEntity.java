package com.bruno.ph_and_co.blockentity;

import com.bruno.ph_and_co.block.ModFluids;
import com.bruno.ph_and_co.block.RadiatorBlock;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public class RadiatorBlockEntity extends BlockEntity implements IHaveGoggleInformation {

    private final FluidTank hotWaterTank;
    private final FluidTank coldWaterTank;
    private float fanMultiplier = 1.0f;
    private int lastCooledMbPerTick = 0;

    private final IFluidHandler fluidHandler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? coldWaterTank.getFluid() : hotWaterTank.getFluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            return getBufferCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            if (tank == 0) {
                return stack.getFluid().isSame(Fluids.WATER);
            }
            return isHotWater(stack.getFluid());
        }

        @Override
        public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
            if (resource.isEmpty() || !isHotWater(resource.getFluid())) {
                return 0;
            }
            int remainingShared = Math.max(0, getBufferCapacity() - (hotWaterTank.getFluidAmount() + coldWaterTank.getFluidAmount()));
            if (remainingShared <= 0) {
                return 0;
            }
            FluidStack toFill = resource.copyWithCount(Math.min(resource.getAmount(), remainingShared));
            return hotWaterTank.fill(toFill, action);
        }

        @Override
        public @NotNull FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
            if (resource.isEmpty() || !resource.getFluid().isSame(Fluids.WATER)) {
                return FluidStack.EMPTY;
            }
            return coldWaterTank.drain(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, @NotNull FluidAction action) {
            return coldWaterTank.drain(maxDrain, action);
        }
    };

    public RadiatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIATOR_BE.get(), pos, state);
        int cap = getTierFromState(state).getBufferCapacityMb();
        this.hotWaterTank = new FluidTank(cap, stack -> isHotWater(stack.getFluid())) {
            @Override
            protected void onContentsChanged() {
                setChanged();
                syncToClient();
            }
        };
        this.coldWaterTank = new FluidTank(cap, stack -> stack.getFluid().isSame(Fluids.WATER)) {
            @Override
            protected void onContentsChanged() {
                setChanged();
                syncToClient();
            }
        };
    }

    private static boolean isHotWater(Fluid fluid) {
        return fluid.isSame(ModFluids.HOT_WATER.source().get())
                || fluid.isSame(ModFluids.HOT_WATER.flowing().get());
    }

    private static RadiatorBlock.Tier getTierFromState(BlockState state) {
        if (state.getBlock() instanceof RadiatorBlock rb) {
            return rb.getTier();
        }
        return RadiatorBlock.Tier.COPPER;
    }

    public RadiatorBlock.Tier getTier() {
        return getTierFromState(getBlockState());
    }

    public int getBufferCapacity() {
        return getTier().getBufferCapacityMb();
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return fluidHandler;
    }

    public void tick() {
        if (level == null) return;

        int cap = getBufferCapacity();
        if (hotWaterTank.getCapacity() != cap) {
            hotWaterTank.setCapacity(cap);
            coldWaterTank.setCapacity(cap);
        }

        if (level.getGameTime() % 20 == 0) {
            this.fanMultiplier = detectEnvironmentCoolingBoost();
        }

        if (level.isClientSide()) {
            if (lastCooledMbPerTick > 0 && level.random.nextInt(4) == 0) {
                level.addParticle(
                        ParticleTypes.CLOUD,
                        worldPosition.getX() + 0.25 + level.random.nextDouble() * 0.5,
                        worldPosition.getY() + 1.02,
                        worldPosition.getZ() + 0.25 + level.random.nextDouble() * 0.5,
                        0.0, 0.03, 0.0
                );
            }
            return;
        }

        int hotAmount = hotWaterTank.getFluidAmount();
        int coldSpace = Math.max(0, cap - coldWaterTank.getFluidAmount());
        if (hotAmount > 0 && coldSpace > 0) {
            int maxRate = Math.max(1, Math.round(getTier().getBaseCoolingMbPerTick() * fanMultiplier));
            int toConvert = Math.min(maxRate, Math.min(hotAmount, coldSpace));
            if (toConvert > 0) {
                hotWaterTank.drain(toConvert, IFluidHandler.FluidAction.EXECUTE);
                coldWaterTank.fill(new FluidStack(Fluids.WATER, toConvert), IFluidHandler.FluidAction.EXECUTE);
                if (lastCooledMbPerTick != toConvert) {
                    lastCooledMbPerTick = toConvert;
                    setChanged();
                    syncToClient();
                }
                return;
            }
        }

        if (lastCooledMbPerTick != 0) {
            lastCooledMbPerTick = 0;
            setChanged();
            syncToClient();
        }
    }

    private float detectEnvironmentCoolingBoost() {
        if (level == null) return 1.0f;
        float mult = 1.0f;

        for (Direction dir : Direction.values()) {
            BlockState adj = level.getBlockState(worldPosition.relative(dir));
            if (adj.is(Blocks.BLUE_ICE)) {
                mult += 0.35f;
            } else if (adj.is(Blocks.PACKED_ICE) || adj.is(Blocks.ICE) || adj.is(Blocks.SNOW_BLOCK) || adj.is(Blocks.POWDER_SNOW)) {
                mult += 0.20f;
            }

            // Check up to 5 blocks away in each direction for a Create Encased Fan blowing towards this radiator
            for (int dist = 1; dist <= 5; dist++) {
                BlockPos checkPos = worldPosition.relative(dir, dist);
                BlockState checkState = level.getBlockState(checkPos);
                ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(checkState.getBlock());
                if (blockId.getNamespace().equals("create") && blockId.getPath().contains("encased_fan")) {
                    if (checkState.hasProperty(BlockStateProperties.FACING)) {
                        Direction fanFacing = checkState.getValue(BlockStateProperties.FACING);
                        if (fanFacing == dir.getOpposite() || fanFacing == dir) {
                            BlockEntity be = level.getBlockEntity(checkPos);
                            if (be instanceof KineticBlockEntity kbe && Math.abs(kbe.getSpeed()) >= 16.0f) {
                                float speedBoost = Math.min(1.5f, Math.abs(kbe.getSpeed()) / 128.0f);
                                mult += 0.5f + speedBoost;
                            }
                        }
                    }
                    break;
                }
                if (checkState.isSolidRender(level, checkPos)) {
                    break;
                }
            }
        }

        return Math.min(3.0f, mult);
    }

    public void syncToClient() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("HotWaterTank", hotWaterTank.writeToNBT(registries, new CompoundTag()));
        tag.put("ColdWaterTank", coldWaterTank.writeToNBT(registries, new CompoundTag()));
        tag.putFloat("FanMultiplier", fanMultiplier);
        tag.putInt("LastCooledMbPerTick", lastCooledMbPerTick);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int cap = getBufferCapacity();
        hotWaterTank.setCapacity(cap);
        coldWaterTank.setCapacity(cap);
        if (tag.contains("HotWaterTank")) {
            hotWaterTank.readFromNBT(registries, tag.getCompound("HotWaterTank"));
        }
        if (tag.contains("ColdWaterTank")) {
            coldWaterTank.readFromNBT(registries, tag.getCompound("ColdWaterTank"));
        }
        fanMultiplier = tag.contains("FanMultiplier") ? tag.getFloat("FanMultiplier") : 1.0f;
        lastCooledMbPerTick = tag.getInt("LastCooledMbPerTick");
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        RadiatorBlock.Tier tier = getTier();
        int maxRate = Math.max(1, Math.round(tier.getBaseCoolingMbPerTick() * fanMultiplier));

        tooltip.add(Component.literal("    ")
                .append(Component.translatable("tooltip.ph_and_co.radiator.header", tier.getTierLevel())
                        .withStyle(ChatFormatting.AQUA)));

        tooltip.add(Component.literal("    ")
                .append(Component.literal(String.format(Locale.ROOT, "Cooling Rate: %d mB/t (%d mB/s)",
                        maxRate, maxRate * 20)).withStyle(ChatFormatting.GREEN)));

        if (fanMultiplier > 1.01f) {
            tooltip.add(Component.literal("    ")
                    .append(Component.literal(String.format(Locale.ROOT, "Airflow Boost: %.1fx", fanMultiplier))
                            .withStyle(ChatFormatting.GOLD)));
        }

        tooltip.add(Component.literal("    ")
                .append(Component.literal(String.format(Locale.ROOT, "Hot Water In: %,d / %,d mB",
                        hotWaterTank.getFluidAmount(), getBufferCapacity())).withStyle(ChatFormatting.RED)));

        tooltip.add(Component.literal("    ")
                .append(Component.literal(String.format(Locale.ROOT, "Cold Water Out: %,d / %,d mB",
                        coldWaterTank.getFluidAmount(), getBufferCapacity())).withStyle(ChatFormatting.BLUE)));

        return true;
    }
}
