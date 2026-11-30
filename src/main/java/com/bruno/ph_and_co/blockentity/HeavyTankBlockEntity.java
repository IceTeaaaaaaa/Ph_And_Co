package com.bruno.ph_and_co.blockentity;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.block.HeavyTankBlock;
import com.bruno.ph_and_co.block.HeavyTankBlock.Shape;
import com.bruno.ph_and_co.block.ModBlocks;
import com.bruno.ph_and_co.block.ModFluids;
import com.bruno.ph_and_co.item.ModItems;
import com.bruno.ph_and_co.menu.PressureChamberMenu;
import com.bruno.ph_and_co.recipe.FreezingRecipe;
import com.bruno.ph_and_co.recipe.ModRecipes;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem.ItemThermalData;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem.MaterialThermalDefinition;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem.MaterialThermalReloadListener;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.IFluidTank;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class HeavyTankBlockEntity extends BlockEntity implements IHaveGoggleInformation, IMultiBlockEntityContainer.Fluid, WorldlyContainer, MenuProvider {

    // 4x the capacity of Create's Fluid Tank (8,000 mB * 4 = 32,000 mB per block, shared across all fluids in the tank)
    public static final int CAPACITY_PER_BLOCK = 32000;
    public static final int MAX_WIDTH = 3;
    public static final int MAX_HEIGHT = 6;
    public static final float MIN_PRESSURE_CHAMBER_TEMP = 700.0f;
    public static final float UNCOOLED_PRESSURE_CHAMBER_TEMP = 1350.0f;
    public static final float MAX_PRESSURE_CHAMBER_TEMP = 2500.0f;

    // Molten fluid type IDs for UI synchronization
    public static final int MOLTEN_NONE = 0;
    public static final int MOLTEN_GLASS_ID = 1;
    public static final int MOLTEN_BRASS_ID = 2;
    public static final int MOLTEN_GOLD_ID = 3;
    public static final int MOLTEN_COPPER_ID = 4;
    public static final int MOLTEN_IRON_ID = 5;
    public static final int MOLTEN_STEEL_ID = 6;
    public static final int MOLTEN_SILVER_ID = 7;

    public record MeltingSpec(net.minecraft.world.level.material.Fluid fluid, int amountMb, float meltingPointCelsius, int fluidTypeId) {}

    public enum MachineMode {
        TANK("Heavy Fluid Tank"),
        GREENHOUSE("Greenhouse"),
        PRESSURE_CHAMBER("Pressure Chamber"),
        HEATER_CORE("Heater Core");

        private final String displayName;
        MachineMode(String displayName) { this.displayName = displayName; }
        public String displayName() { return displayName; }
    }

    public enum ChamberPortMode {
        DEFAULT(0, "Auto / Default", 0xFF90A4AE, ChatFormatting.GRAY),
        WATER_INLET(1, "Cold Water & Item Inlet", 0xFF2FA4E7, ChatFormatting.AQUA),
        HOT_WATER_OUTLET(2, "Hot Water Outlet", 0xFFF27D24, ChatFormatting.GOLD),
        MOLTEN_OUTLET(3, "Molten & Item Outlet", 0xFFD977FF, ChatFormatting.LIGHT_PURPLE);

        private final int id;
        private final String displayName;
        private final int colorArgb;
        private final ChatFormatting chatColor;

        ChamberPortMode(int id, String displayName, int colorArgb, ChatFormatting chatColor) {
            this.id = id;
            this.displayName = displayName;
            this.colorArgb = colorArgb;
            this.chatColor = chatColor;
        }

        public int id() { return id; }
        public String displayName() { return displayName; }
        public int colorArgb() { return colorArgb; }
        public ChatFormatting chatColor() { return chatColor; }

        public ChamberPortMode next() {
            ChamberPortMode[] vals = values();
            return vals[(this.ordinal() + 1) % vals.length];
        }

        public static ChamberPortMode byId(int id) {
            for (ChamberPortMode m : values()) {
                if (m.id == id) return m;
            }
            return DEFAULT;
        }
    }

    // Active Heater Cores tracked per dimension for O(1) hostile spawn prevention & ambient warmth
    private static final Map<ResourceLocation, Map<BlockPos, Integer>> ACTIVE_HEATER_CORES = new ConcurrentHashMap<>();

    protected BlockPos controllerPos;
    protected BlockPos lastKnownPos;
    protected int mbWidth = 1;
    protected int mbHeight = 1;
    protected boolean updateConnectivity = false;
    protected boolean window = true;
    protected boolean structureDirty = true;

    // Detected Modular Machine State (stored on Controller)
    protected MachineMode machineMode = MachineMode.TANK;
    protected boolean machineActive = false;
    protected int burnerBlocksCount = 0;
    protected int litBurnersCount = 0;
    protected int seethingBurnersCount = 0;
    protected int requiredBurnersCount = 0;
    protected boolean hasTopFluidValve = false;
    protected boolean hasOpenTopValve = false;
    protected boolean hasGlassRoofAndSky = false;
    protected boolean is2x1Paired = false;
    @Nullable
    protected BlockPos pairedNeighborPos = null;

    // Per-block Inlet/Outlet port mode configuration (keyed by relative BlockPos offset from master controller)
    protected final Map<BlockPos, ChamberPortMode> blockPortModes = new HashMap<>();

    // Heater Core sweeping snow cursor
    private int snowSweepIndex = 0;

    // Pressure Chamber State
    protected float chamberTemp = PhAndCoThermalSystem.DEFAULT_AMBIENT_CELSIUS;
    protected float targetTemp = 800.0f;
    protected int cookProgress = 0;
    protected int maxCookProgress = 100;
    protected final NonNullList<ItemStack> chamberItems = NonNullList.withSize(2, ItemStack.EMPTY);

    // Fluid Tanks (Primary Water/Fluid Tank + Hot Water Outlet Tank + Molten Liquid Output Tank, sharing total capacity)
    public final FluidTank waterTank = new FluidTank(CAPACITY_PER_BLOCK) {
        @Override
        protected void onContentsChanged() {
            onFluidChanged();
        }
    };

    public final FluidTank hotWaterTank = new FluidTank(CAPACITY_PER_BLOCK) {
        @Override
        protected void onContentsChanged() {
            onFluidChanged();
        }
    };

    public final FluidTank moltenTank = new FluidTank(CAPACITY_PER_BLOCK) {
        @Override
        protected void onContentsChanged() {
            onFluidChanged();
        }
    };

    private final LerpedFloat fluidLevel = LerpedFloat.linear().startWithValue(0);

    private final ContainerData chamberData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> cookProgress;
                case 1 -> maxCookProgress;
                case 2 -> Math.round(chamberTemp);
                case 3 -> Math.round(targetTemp);
                case 4 -> Math.round(getSafeAmbientTemp());
                case 5 -> waterTank.getFluidAmount();
                case 6 -> hotWaterTank.getFluidAmount();
                case 7 -> moltenTank.getFluidAmount();
                case 8 -> getMoltenFluidTypeId();
                case 9 -> getTotalSharedCapacity();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> cookProgress = value;
                case 1 -> maxCookProgress = value;
                case 2 -> chamberTemp = value;
                case 3 -> targetTemp = Mth.clamp(value, MIN_PRESSURE_CHAMBER_TEMP, MAX_PRESSURE_CHAMBER_TEMP);
            }
        }

        @Override
        public int getCount() {
            return 10;
        }
    };

    public HeavyTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEAVY_TANK_BE.get(), pos, state);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.HEAVY_TANK_BE.get(),
                (be, side) -> be.getFluidHandler(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.HEAVY_TANK_BE.get(),
                (be, side) -> be.getItemHandler(side)
        );
    }

    public int getTotalSharedCapacity() {
        int blocks = Math.max(1, getTankSize(0));
        return Math.max(CAPACITY_PER_BLOCK, blocks * CAPACITY_PER_BLOCK);
    }

    public int getTotalStoredFluidAmount() {
        return waterTank.getFluidAmount() + hotWaterTank.getFluidAmount() + moltenTank.getFluidAmount();
    }

    public int getRemainingSharedSpace() {
        return Math.max(0, getTotalSharedCapacity() - getTotalStoredFluidAmount());
    }

    public List<BlockPos> getMemberBlockPositions() {
        HeavyTankBlockEntity master = getMasterControllerBE();
        if (master == null) master = this;
        List<BlockPos> list = new ArrayList<>();
        if (master.is2x1Paired && master.pairedNeighborPos != null) {
            for (int dy = 0; dy < master.mbHeight; dy++) {
                list.add(master.worldPosition.above(dy));
                list.add(master.pairedNeighborPos.above(dy));
            }
        } else {
            for (int dy = 0; dy < master.mbHeight; dy++) {
                for (int dz = 0; dz < master.mbWidth; dz++) {
                    for (int dx = 0; dx < master.mbWidth; dx++) {
                        list.add(master.worldPosition.offset(dx, dy, dz));
                    }
                }
            }
        }
        return list;
    }

    public ChamberPortMode getPortMode(BlockPos worldBlockPos) {
        HeavyTankBlockEntity master = getMasterControllerBE();
        if (master == null) master = this;
        BlockPos rel = worldBlockPos.subtract(master.worldPosition);
        return master.blockPortModes.getOrDefault(rel, ChamberPortMode.DEFAULT);
    }

    public void setPortMode(BlockPos worldBlockPos, ChamberPortMode mode) {
        HeavyTankBlockEntity master = getMasterControllerBE();
        if (master == null) master = this;
        BlockPos rel = worldBlockPos.subtract(master.worldPosition);
        if (mode == ChamberPortMode.DEFAULT) {
            master.blockPortModes.remove(rel);
        } else {
            master.blockPortModes.put(rel.immutable(), mode);
        }
        if (level != null) {
            level.invalidateCapabilities(worldBlockPos);
        }
        master.setChanged();
        master.syncToClient();
    }

    public ChamberPortMode cyclePortMode(BlockPos worldBlockPos) {
        ChamberPortMode next = getPortMode(worldBlockPos).next();
        setPortMode(worldBlockPos, next);
        return next;
    }

    public void resetAllPortModes() {
        HeavyTankBlockEntity master = getMasterControllerBE();
        if (master == null) master = this;
        master.blockPortModes.clear();
        if (level != null) {
            for (BlockPos p : master.getMemberBlockPositions()) {
                level.invalidateCapabilities(p);
            }
        }
        master.setChanged();
        master.syncToClient();
    }

    private void onFluidChanged() {
        setChanged();
        if (level != null && !level.isClientSide) {
            syncToClient();
        }
    }

    public void onFluidStackChanged() {
        onFluidChanged();
    }

    public void onBlockRemovedFromMultiblock(Level level, BlockPos removedPos) {
        this.structureDirty = true;
        if (level instanceof ServerLevel sl) {
            unregisterHeaterCore(sl);
        }
    }

    public void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
            if (is2x1Paired && pairedNeighborPos != null && level.isLoaded(pairedNeighborPos)) {
                BlockState partnerState = level.getBlockState(pairedNeighborPos);
                level.sendBlockUpdated(pairedNeighborPos, partnerState, partnerState, Block.UPDATE_ALL);
            }
        }
    }

    public void scheduleConnectivityUpdate() {
        this.updateConnectivity = true;
        this.structureDirty = true;
    }

    public void markStructureDirty() {
        this.structureDirty = true;
    }

    public LerpedFloat getFluidLevel() {
        return fluidLevel;
    }

    public boolean hasWindows() {
        return window;
    }

    public boolean isWindow() {
        return window;
    }

    public FluidTank getFluidTank() {
        return waterTank;
    }

    public FluidTank getHotWaterTank() {
        return hotWaterTank;
    }

    public FluidTank getMoltenTank() {
        return moltenTank;
    }

    public boolean is2x1Paired() {
        return is2x1Paired;
    }

    @Nullable
    public BlockPos getPairedNeighborPos() {
        return pairedNeighborPos;
    }

    public boolean hasAnyBurnerBelow() {
        return burnerBlocksCount > 0 || litBurnersCount > 0;
    }

    /**
     * Returns the canonical master controller for both multiblock tanks and 2x1 horizontally paired Pressure Chambers.
     */
    public HeavyTankBlockEntity getMasterControllerBE() {
        HeavyTankBlockEntity ctrl = getControllerBE();
        if (ctrl == null) ctrl = this;
        if (ctrl.is2x1Paired && ctrl.pairedNeighborPos != null && level != null) {
            if (ctrl.pairedNeighborPos.asLong() < ctrl.worldPosition.asLong()) {
                if (level.getBlockEntity(ctrl.pairedNeighborPos) instanceof HeavyTankBlockEntity neighborBE) {
                    HeavyTankBlockEntity neighborCtrl = neighborBE.getControllerBE();
                    return neighborCtrl != null ? neighborCtrl : neighborBE;
                }
            }
        }
        return ctrl;
    }

    public int getMoltenFluidTypeId() {
        FluidStack fs = moltenTank.getFluid();
        if (fs.isEmpty()) return MOLTEN_NONE;
        return getMoltenFluidTypeId(fs.getFluid());
    }

    public static int getMoltenFluidTypeId(net.minecraft.world.level.material.Fluid fluid) {
        if (fluid.isSame(ModFluids.MOLTEN_GLASS.source().get())) return MOLTEN_GLASS_ID;
        if (fluid.isSame(ModFluids.MOLTEN_BRASS.source().get())) return MOLTEN_BRASS_ID;
        if (fluid.isSame(ModFluids.MOLTEN_GOLD.source().get())) return MOLTEN_GOLD_ID;
        if (fluid.isSame(ModFluids.MOLTEN_COPPER.source().get())) return MOLTEN_COPPER_ID;
        if (fluid.isSame(ModFluids.MOLTEN_IRON.source().get())) return MOLTEN_IRON_ID;
        if (fluid.isSame(ModFluids.MOLTEN_STEEL.source().get())) return MOLTEN_STEEL_ID;
        if (fluid.isSame(ModFluids.MOLTEN_SILVER.source().get())) return MOLTEN_SILVER_ID;
        return MOLTEN_GLASS_ID;
    }

    @Nullable
    public static Item getBucketForMoltenFluidId(int id) {
        return switch (id) {
            case MOLTEN_GLASS_ID -> ModFluids.MOLTEN_GLASS.bucket().get();
            case MOLTEN_BRASS_ID -> ModFluids.MOLTEN_BRASS.bucket().get();
            case MOLTEN_GOLD_ID -> ModFluids.MOLTEN_GOLD.bucket().get();
            case MOLTEN_COPPER_ID -> ModFluids.MOLTEN_COPPER.bucket().get();
            case MOLTEN_IRON_ID -> ModFluids.MOLTEN_IRON.bucket().get();
            case MOLTEN_STEEL_ID -> ModFluids.MOLTEN_STEEL.bucket().get();
            case MOLTEN_SILVER_ID -> ModFluids.MOLTEN_SILVER.bucket().get();
            default -> null;
        };
    }

    public float getFillRatio() {
        int cap = getTotalSharedCapacity();
        if (cap <= 0) return 0f;
        int totalAmt = Math.min(cap, getTotalStoredFluidAmount());
        return (float) totalAmt / cap;
    }

    public float getFillState() {
        return getFillRatio();
    }

    // =====================================================================
    // TICKER
    // =====================================================================
    public static void tick(Level level, BlockPos pos, BlockState state, HeavyTankBlockEntity be) {
        if (level == null) return;

        if (level.isClientSide) {
            if (be.isController()) {
                be.fluidLevel.tickChaser();
            }
            return;
        }

        if (be.lastKnownPos == null) {
            be.lastKnownPos = be.getBlockPos();
        } else if (!be.lastKnownPos.equals(be.worldPosition)) {
            be.removeController(true);
            be.lastKnownPos = be.worldPosition;
            return;
        }

        if (be.updateConnectivity) {
            be.updateConnectivity();
        }

        if (!be.isController()) {
            return;
        }

        // Re-evaluate modular machine mode periodically or when structure changes
        if (be.structureDirty || (level.getGameTime() + pos.asLong()) % 20 == 0) {
            be.evaluateModularMachine((ServerLevel) level);
            be.structureDirty = false;
        }

        if (!(level instanceof ServerLevel serverLevel)) return;

        switch (be.machineMode) {
            case GREENHOUSE -> be.tickGreenhouse(serverLevel);
            case PRESSURE_CHAMBER -> be.tickPressureChamber(serverLevel);
            case HEATER_CORE -> be.tickHeaterCore(serverLevel);
            case TANK -> {
                be.unregisterHeaterCore(serverLevel);
                be.tickCoolingTank(serverLevel);
            }
        }
    }

    private void tickCoolingTank(ServerLevel level) {
        if (litBurnersCount > 0) return;

        // If waterTank accidentally holds HOT_WATER, move it to hotWaterTank
        if (!waterTank.isEmpty() && waterTank.getFluid().getFluid().isSame(ModFluids.HOT_WATER.source().get())) {
            int moved = hotWaterTank.fill(waterTank.getFluid(), IFluidHandler.FluidAction.EXECUTE);
            if (moved > 0) {
                waterTank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
            }
        }

        // Very slow passive cooling in unheated Heavy Tanks (1 mB/tick per block = 20 mB/s, compared to 80/200/480 mB/tick in Radiators)
        if (!hotWaterTank.isEmpty() && (waterTank.isEmpty() || waterTank.getFluid().getFluid().isSame(Fluids.WATER))) {
            int blocks = Math.max(1, mbWidth * mbWidth * mbHeight);
            int coolRate = Math.max(1, blocks);
            int availableHot = Math.min(coolRate, hotWaterTank.getFluidAmount());
            if (availableHot > 0) {
                // Converting hotWater -> cold water is 1:1 in volume, so total shared capacity is preserved
                int drained = hotWaterTank.drain(availableHot, IFluidHandler.FluidAction.EXECUTE).getAmount();
                if (drained > 0) {
                    waterTank.fill(new FluidStack(Fluids.WATER, drained), IFluidHandler.FluidAction.EXECUTE);
                }
            }
        }
    }

    protected void updateConnectivity() {
        updateConnectivity = false;
        if (level == null || level.isClientSide) return;
        if (!isController()) return;
        ConnectivityHandler.formMulti(this);
    }

    // =====================================================================
    // MODULAR MACHINE EVALUATION (Greenhouse, Pressure Chamber, Heater Core)
    // =====================================================================
    public void evaluateModularMachine(ServerLevel level) {
        MachineMode oldMode = this.machineMode;
        boolean oldActive = this.machineActive;
        int oldBurnerBlocks = this.burnerBlocksCount;
        int oldBurners = this.litBurnersCount;
        int oldSeething = this.seethingBurnersCount;
        boolean oldGlass = this.hasGlassRoofAndSky;
        boolean oldValve = this.hasTopFluidValve;
        boolean oldPaired = this.is2x1Paired;
        BlockPos oldPartnerPos = this.pairedNeighborPos;

        this.is2x1Paired = false;
        this.pairedNeighborPos = null;

        // Count total Blaze Burner blocks, lit burners, and superheated (seething) burners beneath the base footprint
        int burnerBlocks = 0;
        int litCount = 0;
        int seethingCount = 0;
        int totalFootprint = mbWidth * mbWidth;

        for (int dx = 0; dx < mbWidth; dx++) {
            for (int dz = 0; dz < mbWidth; dz++) {
                BlockPos belowPos = worldPosition.offset(dx, -1, dz);
                if (isBlazeBurnerBlock(level, belowPos)) {
                    burnerBlocks++;
                    if (isBlazeBurnerLit(level, belowPos)) {
                        litCount++;
                        if (isBlazeBurnerSeething(level, belowPos)) {
                            seethingCount++;
                        }
                    }
                }
            }
        }
        this.burnerBlocksCount = burnerBlocks;
        this.seethingBurnersCount = seethingCount;

        // Check for 1x1xH tank vs 2x1 horizontal/vertical pair vs 2x2 vs 3x3
        if (mbWidth == 1) {
            BlockPos topAbove = worldPosition.above(mbHeight);
            BlockState topAboveState = level.getBlockState(topAbove);
            this.hasTopFluidValve = isCreateFluidValve(topAboveState);
            this.hasOpenTopValve = this.hasTopFluidValve && isFluidValveOpen(topAboveState);

            HeavyTankBlockEntity sidePartner = findAdjacent1x1Partner(level);
            int partnerBurnerBlock = (sidePartner != null && isBlazeBurnerBlock(level, sidePartner.getBlockPos().below())) ? 1 : 0;

            if (burnerBlocks == 0 && partnerBurnerBlock == 0) {
                // No Blaze Burner below: acts strictly as a standard Fluid Tank / Cooling Tank
                this.machineMode = MachineMode.TANK;
                this.requiredBurnersCount = 0;
                this.litBurnersCount = 0;
                this.burnerBlocksCount = 0;
                this.machineActive = false;
                setTankSize(0, mbHeight);
                unregisterHeaterCore(level);
            } else if (this.hasTopFluidValve) {
                // Level 1: 1x1 Greenhouse (Blaze Burner at bottom + Fluid Valve at top)
                this.machineMode = MachineMode.GREENHOUSE;
                this.requiredBurnersCount = 1;
                this.litBurnersCount = litCount;
                this.hasGlassRoofAndSky = checkGreenhouseStructureAndSky(level);
                this.machineActive = (this.litBurnersCount >= 1)
                        && this.hasOpenTopValve
                        && this.hasGlassRoofAndSky
                        && hasWaterInTank(10);
                unregisterHeaterCore(level);
            } else if (sidePartner != null) {
                // 2x1 Horizontal Pressure Chamber!
                this.is2x1Paired = true;
                this.pairedNeighborPos = sidePartner.getBlockPos();
                boolean partnerBurnerLit = isBlazeBurnerLit(level, sidePartner.getBlockPos().below());
                boolean partnerSeething = partnerBurnerLit && isBlazeBurnerSeething(level, sidePartner.getBlockPos().below());
                this.burnerBlocksCount = burnerBlocks + partnerBurnerBlock;
                this.machineMode = MachineMode.PRESSURE_CHAMBER;
                this.requiredBurnersCount = 2;
                this.litBurnersCount = litCount + (partnerBurnerLit ? 1 : 0);
                this.seethingBurnersCount = seethingCount + (partnerSeething ? 1 : 0);
                this.machineActive = (this.litBurnersCount >= 2);
                setTankSize(0, 2 * mbHeight);

                // Synchronize partner pairing immediately so pipes connected to either half use the shared controller!
                if (!sidePartner.is2x1Paired || !worldPosition.equals(sidePartner.pairedNeighborPos)) {
                    sidePartner.is2x1Paired = true;
                    sidePartner.pairedNeighborPos = this.worldPosition;
                    sidePartner.machineMode = MachineMode.PRESSURE_CHAMBER;
                    sidePartner.burnerBlocksCount = this.burnerBlocksCount;
                    sidePartner.requiredBurnersCount = 2;
                    sidePartner.litBurnersCount = this.litBurnersCount;
                    sidePartner.seethingBurnersCount = this.seethingBurnersCount;
                    sidePartner.machineActive = this.machineActive;
                    sidePartner.setTankSize(0, 2 * mbHeight);
                    level.invalidateCapabilities(sidePartner.getBlockPos());
                    sidePartner.setChanged();
                    sidePartner.syncToClient();
                }
                unregisterHeaterCore(level);
            } else if (mbHeight == 2 && burnerBlocks >= 1) {
                // 1x1x2 (2x1 Vertical) Pressure Chamber!
                this.machineMode = MachineMode.PRESSURE_CHAMBER;
                this.requiredBurnersCount = 1;
                this.litBurnersCount = litCount;
                this.machineActive = (litCount >= 1);
                unregisterHeaterCore(level);
            } else {
                // 1x1 with a burner below (building a Greenhouse, missing top valve)
                this.machineMode = MachineMode.GREENHOUSE;
                this.requiredBurnersCount = 1;
                this.litBurnersCount = litCount;
                this.hasGlassRoofAndSky = checkGreenhouseStructureAndSky(level);
                this.machineActive = false; // Needs Fluid Valve on top
                unregisterHeaterCore(level);
            }
        } else if (mbWidth == 2) {
            if (burnerBlocks >= 1) {
                // Level 2: 2x2 Pressure Chamber (requires 4 lit Blaze Burners)
                this.machineMode = MachineMode.PRESSURE_CHAMBER;
                this.requiredBurnersCount = 4;
                this.litBurnersCount = litCount;
                this.machineActive = (litCount >= 4);
            } else {
                // 2x2 Tank without any Blaze Burners below -> Standard Fluid Tank / Cooling Tank
                this.machineMode = MachineMode.TANK;
                this.requiredBurnersCount = 0;
                this.litBurnersCount = 0;
                this.machineActive = false;
            }
            unregisterHeaterCore(level);
        } else if (mbWidth == 3) {
            if (burnerBlocks >= 1) {
                // Level 3: 3x3x(1..6) Heater Core (9 base blocks x 1..6 height, up to 9x6)
                this.machineMode = MachineMode.HEATER_CORE;
                this.requiredBurnersCount = 9;
                this.litBurnersCount = litCount;
                int waterCost = getHeaterCoreWaterCostPerTick();
                this.machineActive = (litCount >= 9) && hasWaterInTank(waterCost);
                if (this.machineActive) {
                    registerHeaterCore(level, getHeaterCoreRadius());
                } else {
                    unregisterHeaterCore(level);
                }
            } else {
                // 3x3 Tank without any Blaze Burners below -> Standard Fluid Tank / Cooling Tank
                this.machineMode = MachineMode.TANK;
                this.requiredBurnersCount = 0;
                this.litBurnersCount = 0;
                this.machineActive = false;
                unregisterHeaterCore(level);
            }
        } else {
            this.machineMode = MachineMode.TANK;
            this.requiredBurnersCount = burnerBlocks > 0 ? totalFootprint : 0;
            this.litBurnersCount = litCount;
            this.machineActive = false;
            unregisterHeaterCore(level);
        }

        if (oldPaired != this.is2x1Paired || !java.util.Objects.equals(oldPartnerPos, this.pairedNeighborPos)) {
            level.invalidateCapabilities(worldPosition);
            if (oldPartnerPos != null && level.isLoaded(oldPartnerPos)) {
                level.invalidateCapabilities(oldPartnerPos);
            }
            if (this.pairedNeighborPos != null && level.isLoaded(this.pairedNeighborPos)) {
                level.invalidateCapabilities(this.pairedNeighborPos);
            }
        }

        if (oldMode != this.machineMode || oldActive != this.machineActive
                || oldBurnerBlocks != this.burnerBlocksCount
                || oldBurners != this.litBurnersCount || oldSeething != this.seethingBurnersCount
                || oldGlass != this.hasGlassRoofAndSky || oldValve != this.hasTopFluidValve
                || oldPaired != this.is2x1Paired) {
            setChanged();
            syncToClient();
        }
    }

    @Nullable
    private HeavyTankBlockEntity findAdjacent1x1Partner(Level level) {
        if (mbWidth != 1) return null;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = worldPosition.relative(dir);
            if (level.getBlockEntity(neighborPos) instanceof HeavyTankBlockEntity neighborBE) {
                HeavyTankBlockEntity neighborCtrl = neighborBE.getControllerBE();
                if (neighborCtrl != null && neighborCtrl != this && neighborCtrl.mbWidth == 1 && neighborCtrl.mbHeight == this.mbHeight) {
                    BlockPos neighborTopAbove = neighborCtrl.getBlockPos().above(neighborCtrl.mbHeight);
                    if (!isCreateFluidValve(level.getBlockState(neighborTopAbove))) {
                        // Pair if at least one of the two has a Blaze Burner block beneath it
                        if (isBlazeBurnerBlock(level, worldPosition.below()) || isBlazeBurnerBlock(level, neighborCtrl.getBlockPos().below())) {
                            return neighborCtrl;
                        }
                    }
                }
            }
        }
        return null;
    }

    public boolean isPressureChamberStructure() {
        if (this.machineMode == MachineMode.PRESSURE_CHAMBER) return true;
        if ((this.mbWidth == 2 || this.is2x1Paired) && this.hasAnyBurnerBelow()) return true;
        return false;
    }

    public static boolean isBlazeBurnerBlock(Level level, BlockPos burnerPos) {
        BlockState state = level.getBlockState(burnerPos);
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("create") && id.getPath().contains("blaze_burner");
    }

    public static boolean isBlazeBurnerLit(Level level, BlockPos burnerPos) {
        BlockState state = level.getBlockState(burnerPos);
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id.getNamespace().equals("create") && id.getPath().contains("blaze_burner")) {
            for (Property<?> prop : state.getProperties()) {
                if (prop.getName().equals("blaze") || prop.getName().equals("heat_level")) {
                    String val = String.valueOf(state.getValue(prop)).toLowerCase(Locale.ROOT);
                    // Must be actively lit (KINDLED, FADING, or SEETHING; not NONE or SMOULDERING)
                    return val.contains("kindled") || val.contains("fading") || val.contains("seething") || val.contains("heated");
                }
            }
        }
        return false;
    }

    public static boolean isBlazeBurnerSeething(Level level, BlockPos burnerPos) {
        BlockState state = level.getBlockState(burnerPos);
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id.getNamespace().equals("create") && id.getPath().contains("blaze_burner")) {
            for (Property<?> prop : state.getProperties()) {
                if (prop.getName().equals("blaze") || prop.getName().equals("heat_level")) {
                    String val = String.valueOf(state.getValue(prop)).toLowerCase(Locale.ROOT);
                    return val.contains("seething") || val.contains("superheated");
                }
            }
        }
        return false;
    }

    public static boolean isCreateFluidValve(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("create") && id.getPath().equals("fluid_valve");
    }

    public static boolean isFluidValveOpen(BlockState state) {
        for (Property<?> prop : state.getProperties()) {
            if (prop.getName().equals("enabled")) {
                Object val = state.getValue(prop);
                if (val instanceof Boolean b) return b;
            }
        }
        return true;
    }

    public static boolean isGlassBlock(BlockState state) {
        if (state.isAir()) return false;
        if (state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES)) return true;
        if (state.getBlock() instanceof TransparentBlock) return true;
        if (state.getSoundType() == SoundType.GLASS) return true;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = id.getPath().toLowerCase(Locale.ROOT);
        if (path.contains("glass") || path.contains("window") || path.contains("framed_glass") || path.contains("clear_glass")) {
            return true;
        }
        if (state.getBlock() instanceof IronBarsBlock && !path.contains("iron_bars") && !path.contains("chain")) {
            return true;
        }
        return false;
    }

    private boolean checkGreenhouseStructureAndSky(ServerLevel level) {
        int baseTopY = worldPosition.getY() + mbHeight;
        int glassColumnsIn9x9 = 0;
        int glassColumnsIn3x3 = 0;

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (hasGlassRoofWithSkyAtColumn(level, worldPosition.getX() + dx, baseTopY, worldPosition.getZ() + dz)) {
                    glassColumnsIn9x9++;
                    if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                        glassColumnsIn3x3++;
                    }
                }
            }
        }

        return (glassColumnsIn3x3 >= 1 && glassColumnsIn9x9 >= 5) || glassColumnsIn9x9 >= 9;
    }

    private boolean hasGlassRoofWithSkyAtColumn(ServerLevel level, int x, int startY, int z) {
        BlockPos foundGlass = null;
        for (int dy = 0; dy <= 16; dy++) {
            BlockPos check = new BlockPos(x, startY + dy, z);
            BlockState st = level.getBlockState(check);
            if (isGlassBlock(st)) {
                foundGlass = check;
                break;
            }
        }
        if (foundGlass == null) return false;

        BlockPos aboveRoof = foundGlass.above();
        for (int step = 0; step < 8; step++) {
            BlockState aboveState = level.getBlockState(aboveRoof);
            if (isGlassBlock(aboveState) || aboveState.is(Blocks.SNOW) || aboveState.is(Blocks.SNOW_BLOCK)) {
                aboveRoof = aboveRoof.above();
            } else {
                break;
            }
        }

        if (level.canSeeSky(aboveRoof)) {
            return true;
        }
        int motionBlockingY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return aboveRoof.getY() >= motionBlockingY;
    }

    private boolean hasWaterInTank(int minAmount) {
        FluidStack fs = waterTank.getFluid();
        return !fs.isEmpty() && fs.getFluid().isSame(Fluids.WATER) && fs.getAmount() >= minAmount;
    }

    // =====================================================================
    // MODE 1: GREENHOUSE TICK (1x1 + Burner + Valve + Glass Roof)
    // =====================================================================
    private void tickGreenhouse(ServerLevel level) {
        if (litBurnersCount < 1 || !hasOpenTopValve || !hasGlassRoofAndSky) {
            this.machineActive = false;
            return;
        }

        // Consume water continuously via pipes (4 mB/tick = 80 mB/second)
        if (!hasWaterInTank(4)) {
            this.machineActive = false;
            return;
        }
        this.machineActive = true;
        waterTank.drain(4, IFluidHandler.FluidAction.EXECUTE);

        // Steam/mist particles from the top fluid valve
        if (level.getGameTime() % 10 == 0) {
            BlockPos valvePos = worldPosition.above(mbHeight);
            level.sendParticles(ParticleTypes.CLOUD,
                    valvePos.getX() + 0.5, valvePos.getY() + 0.7, valvePos.getZ() + 0.5,
                    2, 0.25, 0.15, 0.25, 0.01);
        }

        if ((level.getGameTime() + worldPosition.asLong()) % 60 == 0) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    for (int dy = -2; dy <= mbHeight + 12; dy++) {
                        BlockPos targetPos = worldPosition.offset(dx, dy, dz);
                        BlockState targetState = level.getBlockState(targetPos);

                        if (targetState.getBlock() instanceof FarmBlock && targetState.hasProperty(FarmBlock.MOISTURE)) {
                            int moisture = targetState.getValue(FarmBlock.MOISTURE);
                            if (moisture < 7) {
                                level.setBlock(targetPos, targetState.setValue(FarmBlock.MOISTURE, 7), Block.UPDATE_CLIENTS);
                            }
                        }

                        if (targetState.is(Blocks.SNOW) || targetState.is(Blocks.SNOW_BLOCK) || targetState.is(Blocks.POWDER_SNOW)) {
                            level.removeBlock(targetPos, false);
                            level.sendParticles(ParticleTypes.SPLASH,
                                    targetPos.getX() + 0.5, targetPos.getY() + 0.2, targetPos.getZ() + 0.5,
                                    3, 0.2, 0.1, 0.2, 0.02);
                        }

                        if (dy >= -1 && dy <= 4) {
                            if (targetState.hasProperty(DoublePlantBlock.HALF)
                                    && targetState.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
                                BlockState belowState = level.getBlockState(targetPos.below());
                                if (!belowState.is(targetState.getBlock())
                                        || (belowState.hasProperty(DoublePlantBlock.HALF)
                                            && belowState.getValue(DoublePlantBlock.HALF) != DoubleBlockHalf.LOWER)) {
                                    level.removeBlock(targetPos, false);
                                }
                                continue;
                            }

                            boolean isPlant = targetState.getBlock() instanceof CropBlock
                                    || targetState.getBlock() instanceof BonemealableBlock
                                    || targetState.is(BlockTags.CROPS)
                                    || targetState.is(BlockTags.SAPLINGS);
                            if (isPlant && !targetState.is(Blocks.GRASS_BLOCK)) {
                                if (level.random.nextFloat() < 0.12f) {
                                    targetState.randomTick(level, targetPos, level.random);
                                    if (level.random.nextFloat() < 0.25f) {
                                        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                                targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5,
                                                1, 0.2, 0.2, 0.2, 0.0);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // =====================================================================
    // MODE 2: PRESSURE CHAMBER TICK (2x1 or 2x2 with Burners)
    // =====================================================================
    public float getSafeAmbientTemp() {
        if (level == null) return Math.max(0.0f, PhAndCoThermalSystem.DEFAULT_AMBIENT_CELSIUS);
        float amb = PhAndCoThermalSystem.calculateAmbientTemperature(level, worldPosition, false, false, false);
        return Math.max(0.0f, amb);
    }

    public void adjustTargetTemperature(float delta) {
        this.targetTemp = Mth.clamp(this.targetTemp + delta, MIN_PRESSURE_CHAMBER_TEMP, MAX_PRESSURE_CHAMBER_TEMP);
        setChanged();
        syncToClient();
    }

    public void setTargetTemperature(float value) {
        this.targetTemp = Mth.clamp(value, MIN_PRESSURE_CHAMBER_TEMP, MAX_PRESSURE_CHAMBER_TEMP);
        setChanged();
        syncToClient();
    }

    private void pullFromPairedPartnerIfNeeded(ServerLevel level) {
        if (!is2x1Paired || pairedNeighborPos == null) return;
        if (pairedNeighborPos.asLong() < worldPosition.asLong()) return;
        if (!level.isLoaded(pairedNeighborPos)) return;
        if (!(level.getBlockEntity(pairedNeighborPos) instanceof HeavyTankBlockEntity partner)) return;

        if (!partner.waterTank.isEmpty()) {
            int rem = getRemainingSharedSpace();
            FluidStack toMove = partner.waterTank.getFluid().copyWithCount(Math.min(partner.waterTank.getFluidAmount(), rem));
            int filled = this.waterTank.fill(toMove, IFluidHandler.FluidAction.EXECUTE);
            if (filled > 0) partner.waterTank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
        }
        if (!partner.hotWaterTank.isEmpty()) {
            int rem = getRemainingSharedSpace();
            FluidStack toMove = partner.hotWaterTank.getFluid().copyWithCount(Math.min(partner.hotWaterTank.getFluidAmount(), rem));
            int filled = this.hotWaterTank.fill(toMove, IFluidHandler.FluidAction.EXECUTE);
            if (filled > 0) partner.hotWaterTank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
        }
        if (!partner.moltenTank.isEmpty()) {
            int rem = getRemainingSharedSpace();
            FluidStack toMove = partner.moltenTank.getFluid().copyWithCount(Math.min(partner.moltenTank.getFluidAmount(), rem));
            int filled = this.moltenTank.fill(toMove, IFluidHandler.FluidAction.EXECUTE);
            if (filled > 0) partner.moltenTank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
        }
        if (this.chamberItems.get(0).isEmpty() && !partner.chamberItems.get(0).isEmpty()) {
            this.chamberItems.set(0, partner.chamberItems.get(0).copy());
            partner.chamberItems.set(0, ItemStack.EMPTY);
            partner.setChanged();
        }
    }

    private void tickPressureChamber(ServerLevel level) {
        if (is2x1Paired && pairedNeighborPos != null && pairedNeighborPos.asLong() < worldPosition.asLong()) {
            return;
        }
        pullFromPairedPartnerIfNeeded(level);

        float ambient = getSafeAmbientTemp();
        this.targetTemp = Mth.clamp(this.targetTemp, MIN_PRESSURE_CHAMBER_TEMP, MAX_PRESSURE_CHAMBER_TEMP);

        int blocks = is2x1Paired ? (2 * mbHeight) : Math.max(1, mbWidth * mbWidth * mbHeight);
        if (waterTank.getCapacity() != blocks * CAPACITY_PER_BLOCK) {
            setTankSize(0, blocks);
        }

        boolean burnersLit = (litBurnersCount >= requiredBurnersCount && requiredBurnersCount > 0);
        this.machineActive = burnersLit;

        int maxHotCapacity = Math.max(0, getTotalSharedCapacity() - moltenTank.getFluidAmount());

        if (burnersLit) {
            int seethingCount = this.seethingBurnersCount;
            float heatMult = 1.0f + (seethingCount * 0.35f);

            int baseBoilRate = 22 * Math.max(1, litBurnersCount) + 18 * seethingCount;
            float tempFactor = 1.0f + (chamberTemp / 600.0f);
            float throttleFactor = (chamberTemp >= targetTemp - 5.0f) ? 1.45f : 1.0f;
            int flowRate = Math.max(40, Math.round(baseBoilRate * tempFactor * throttleFactor));

            boolean hasColdWater = hasWaterInTank(10);
            boolean canOutputHotWater = hotWaterTank.getFluidAmount() < maxHotCapacity;
            boolean coolingActive = hasColdWater && canOutputHotWater;

            if (coolingActive) {
                int spaceInHot = Math.max(0, maxHotCapacity - hotWaterTank.getFluidAmount());
                int toConvert = Math.min(flowRate, Math.min(waterTank.getFluidAmount(), spaceInHot));
                if (toConvert > 0) {
                    int drained = waterTank.drain(toConvert, IFluidHandler.FluidAction.EXECUTE).getAmount();
                    if (drained > 0) {
                        hotWaterTank.fill(new FluidStack(ModFluids.HOT_WATER.source().get(), drained), IFluidHandler.FluidAction.EXECUTE);
                    }
                }
                float cooledTarget = Mth.clamp(targetTemp, MIN_PRESSURE_CHAMBER_TEMP, MAX_PRESSURE_CHAMBER_TEMP);
                float step = (chamberTemp < cooledTarget) ? (6.0f * heatMult) : 14.0f;
                chamberTemp = Mth.approach(chamberTemp, cooledTarget, step);
            } else {
                if (hasWaterInTank(1) && canOutputHotWater) {
                    int rem = Math.min(flowRate, Math.min(waterTank.getFluidAmount(), maxHotCapacity - hotWaterTank.getFluidAmount()));
                    int drained = waterTank.drain(rem, IFluidHandler.FluidAction.EXECUTE).getAmount();
                    if (drained > 0) {
                        hotWaterTank.fill(new FluidStack(ModFluids.HOT_WATER.source().get(), drained), IFluidHandler.FluidAction.EXECUTE);
                    }
                }
                float uncooledTarget = MAX_PRESSURE_CHAMBER_TEMP;
                chamberTemp = Mth.approach(chamberTemp, uncooledTarget, 6.5f * heatMult);
            }
        } else {
            boolean hasColdWater = hasWaterInTank(10) && hotWaterTank.getFluidAmount() + 10 <= maxHotCapacity;
            float coolStep = hasColdWater ? 8.0f : 1.5f;
            if (hasColdWater && chamberTemp > ambient + 5.0f) {
                int drained = waterTank.drain(25, IFluidHandler.FluidAction.EXECUTE).getAmount();
                if (drained > 0) {
                    hotWaterTank.fill(new FluidStack(ModFluids.HOT_WATER.source().get(), drained), IFluidHandler.FluidAction.EXECUTE);
                }
            }
            chamberTemp = Mth.approach(chamberTemp, ambient, coolStep);
        }

        chamberTemp = Mth.clamp(chamberTemp, 0.0f, MAX_PRESSURE_CHAMBER_TEMP);

        ItemStack input = chamberItems.get(0);
        if (!input.isEmpty() && burnersLit) {
            processPressureChamberItem(level, input);
        } else {
            cookProgress = 0;
        }

        ItemStack output = chamberItems.get(1);
        if (!output.isEmpty()) {
            PhAndCoThermalSystem.suppressOvergearedInternalTimers(output, level.getGameTime());
            ItemThermalData outData = output.get(PhAndCoThermalSystem.componentType());
            if (outData != null && burnersLit) {
                output.set(PhAndCoThermalSystem.componentType(),
                        outData.withTemperatureAndGrace(chamberTemp, PhAndCoThermalSystem.PERFECT_TEMP_GRACE_TICKS));
            }
        }

        if (level.getGameTime() % 5 == 0) {
            setChanged();
            syncToClient();
        }
    }

    /**
     * Resolves the melted liquid output (Fluid, mB amount, melting point °C) for Glass and Metals:
     * - Glass melts at 1400°C into Molten Glass (`ModFluids.MOLTEN_GLASS`).
     * - Brass melts at 930°C into Molten Brass (`ModFluids.MOLTEN_BRASS`).
     * - Silver melts at 960°C into Molten Silver (`ModFluids.MOLTEN_SILVER`).
     * - Gold melts at 1060°C into Molten Gold (`ModFluids.MOLTEN_GOLD`).
     * - Copper melts at 1080°C into Molten Copper (`ModFluids.MOLTEN_COPPER`).
     * - Iron melts at 1530°C into Molten Iron (`ModFluids.MOLTEN_IRON`).
     * - Steel melts at 1700°C into Molten Steel (`ModFluids.MOLTEN_STEEL`).
     */
    public static Optional<MeltingSpec> resolveMeltingOutput(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        Item item = stack.getItem();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String path = id.getPath().toLowerCase(Locale.ROOT);

        // 1. GLASS MELTING (Melting point: 1400°C -> Molten Glass)
        net.minecraft.world.level.material.Fluid moltenGlass = ModFluids.MOLTEN_GLASS.source().get();
        if (stack.is(ModItems.GLASS_POWDER.get())
                || stack.is(ModItems.MOLTEN_GLASS_BLOB.get())
                || stack.is(ModItems.HEATED_GLASS_PANEL.get())) {
            return Optional.of(new MeltingSpec(moltenGlass, 250, 1400.0f, MOLTEN_GLASS_ID));
        }
        if (stack.is(ModItems.SHATTERED_GLASS.get()) || stack.is(Tags.Items.GLASS_PANES) || path.contains("glass_pane")) {
            return Optional.of(new MeltingSpec(moltenGlass, 200, 1400.0f, MOLTEN_GLASS_ID));
        }
        if (stack.is(ModItems.REINFORCED_GLASS.get())
                || stack.is(Tags.Items.GLASS_BLOCKS)
                || item == Items.GLASS
                || (path.contains("glass") && !path.contains("jar") && !path.contains("bottle") && !path.contains("bucket"))) {
            return Optional.of(new MeltingSpec(moltenGlass, 1000, 1400.0f, MOLTEN_GLASS_ID));
        }
        if (stack.is(ModItems.SILICA.get()) || stack.is(ModItems.LOOSE_SAND.get()) || stack.is(Tags.Items.SANDS)) {
            return Optional.of(new MeltingSpec(moltenGlass, 100, 1400.0f, MOLTEN_GLASS_ID));
        }

        // 2. METAL MELTING (At each metal's respective maxWorkingTemp / melting point)
        MaterialThermalDefinition matDef = MaterialThermalReloadListener.resolveForStack(stack);
        float meltingPoint = matDef.workingTemperature().max();

        boolean isNuggetOrScrap = path.contains("nugget") || path.contains("scrap") || path.contains("nail") || path.contains("screw") || path.contains("crushed");
        boolean isPiping = path.contains("piping");
        boolean isBlock = path.endsWith("_block") && !path.contains("raw_");
        int amountMb = isBlock ? 2250 : (isPiping ? 125 : (isNuggetOrScrap ? 25 : 250));

        if (path.contains("brass")) {
            return Optional.of(new MeltingSpec(ModFluids.MOLTEN_BRASS.source().get(), amountMb, Math.min(meltingPoint, 930.0f), MOLTEN_BRASS_ID));
        }
        if (path.contains("silver")) {
            return Optional.of(new MeltingSpec(ModFluids.MOLTEN_SILVER.source().get(), amountMb, Math.min(meltingPoint, 960.0f), MOLTEN_SILVER_ID));
        }
        if (path.contains("gold") || path.contains("golden")) {
            return Optional.of(new MeltingSpec(ModFluids.MOLTEN_GOLD.source().get(), amountMb, Math.min(meltingPoint, 1060.0f), MOLTEN_GOLD_ID));
        }
        if (path.contains("copper")) {
            return Optional.of(new MeltingSpec(ModFluids.MOLTEN_COPPER.source().get(), amountMb, Math.min(meltingPoint, 1080.0f), MOLTEN_COPPER_ID));
        }
        if (path.contains("steel")) {
            return Optional.of(new MeltingSpec(ModFluids.MOLTEN_STEEL.source().get(), amountMb, Math.min(meltingPoint, 1700.0f), MOLTEN_STEEL_ID));
        }
        if (path.contains("iron")) {
            return Optional.of(new MeltingSpec(ModFluids.MOLTEN_IRON.source().get(), amountMb, Math.min(meltingPoint, 1530.0f), MOLTEN_IRON_ID));
        }

        return Optional.empty();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void processPressureChamberItem(ServerLevel level, ItemStack inputStack) {
        MaterialThermalDefinition matDef = MaterialThermalReloadListener.resolveForStack(inputStack);
        float requiredMin = matDef.workingTemperature().min();

        // 1. Check if item has reached its melting point -> melt into liquid in moltenTank!
        Optional<MeltingSpec> meltingOpt = resolveMeltingOutput(inputStack);
        if (meltingOpt.isPresent()) {
            MeltingSpec spec = meltingOpt.get();
            if (chamberTemp >= spec.meltingPointCelsius()) {
                if (getRemainingSharedSpace() < spec.amountMb()) {
                    cookProgress = 0;
                    return;
                }
                FluidStack toFill = new FluidStack(spec.fluid(), spec.amountMb());
                int simulated = moltenTank.fill(toFill, IFluidHandler.FluidAction.SIMULATE);
                if (simulated < spec.amountMb()) {
                    cookProgress = 0;
                    return;
                }

                this.maxCookProgress = Math.max(15, Math.round(80.0f / (1.0f + (chamberTemp / 900.0f))));
                this.cookProgress++;

                if (this.cookProgress >= this.maxCookProgress) {
                    moltenTank.fill(toFill, IFluidHandler.FluidAction.EXECUTE);
                    inputStack.shrink(1);
                    this.cookProgress = 0;
                    level.playSound(null, worldPosition, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 0.8f, 1.1f);
                    setChanged();
                    syncToClient();
                }
                return;
            }
        }

        // 2. Below melting point: check if there is a Blasting/Smelting recipe or Overgeared heated counterpart
        Optional<Item> heatedCounterpart = PhAndCoThermalSystem.findHeatedCounterpart(level, inputStack);
        Optional<ItemStack> smeltingResult = findChamberCookingOutput(level, inputStack);

        boolean isThermalCandidate = inputStack.is(PhAndCoThermalSystem.OVG_HEATED_METALS)
                || inputStack.is(PhAndCoThermalSystem.OVG_HOT_ITEMS)
                || inputStack.is(PhAndCoThermalSystem.OVG_TOOL_PARTS)
                || inputStack.has(PhAndCoThermalSystem.componentType())
                || MaterialThermalReloadListener.findCustomDefinition(inputStack).isPresent()
                || heatedCounterpart.isPresent()
                || smeltingResult.isPresent();

        if (!isThermalCandidate) {
            cookProgress = 0;
            return;
        }

        if (smeltingResult.isEmpty() && chamberTemp < requiredMin) {
            cookProgress = 0;
            return;
        }
        if (smeltingResult.isPresent() && chamberTemp < Math.min(requiredMin, 200.0f)) {
            cookProgress = 0;
            return;
        }

        Item targetItem = heatedCounterpart
                .or(() -> smeltingResult.map(ItemStack::getItem))
                .orElse(inputStack.getItem());
        int resultCount = smeltingResult.map(ItemStack::getCount).orElse(1);

        if (targetItem == inputStack.getItem() && heatedCounterpart.isEmpty() && smeltingResult.isEmpty()
                && !inputStack.is(PhAndCoThermalSystem.OVG_HEATED_METALS)
                && !inputStack.is(PhAndCoThermalSystem.OVG_HOT_ITEMS)
                && !inputStack.is(PhAndCoThermalSystem.OVG_TOOL_PARTS)) {
            cookProgress = 0;
            return;
        }

        ItemStack currentOutput = chamberItems.get(1);
        if (!currentOutput.isEmpty()) {
            if (!currentOutput.is(targetItem)) {
                cookProgress = 0;
                return;
            }
            if (currentOutput.getCount() + resultCount > currentOutput.getMaxStackSize()) {
                cookProgress = 0;
                return;
            }
        }

        this.maxCookProgress = Math.max(20, Math.round(100.0f / (1.0f + (chamberTemp / 1000.0f))));
        this.cookProgress++;

        if (this.cookProgress >= this.maxCookProgress) {
            ItemStack produced = PhAndCoThermalSystem.buildCleanStackPreservingGameplayComponents(inputStack, targetItem, null);
            produced.setCount(resultCount);
            PhAndCoThermalSystem.applyTemperature(produced, chamberTemp);

            if (currentOutput.isEmpty()) {
                chamberItems.set(1, produced);
            } else {
                currentOutput.grow(resultCount);
                PhAndCoThermalSystem.applyTemperature(currentOutput, chamberTemp);
            }

            inputStack.shrink(1);
            this.cookProgress = 0;
            level.playSound(null, worldPosition, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0f, 1.0f);
            setChanged();
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Optional<ItemStack> findChamberCookingOutput(ServerLevel level, ItemStack inputStack) {
        SingleRecipeInput singleInput = new SingleRecipeInput(inputStack);
        Optional<RecipeHolder<Recipe<SingleRecipeInput>>> blastOpt =
                (Optional) level.getRecipeManager().getRecipeFor(RecipeType.BLASTING, singleInput, level);
        if (blastOpt.isPresent()) {
            ItemStack res = blastOpt.get().value().getResultItem(level.registryAccess());
            if (!res.isEmpty()) return Optional.of(res.copy());
        }
        Optional<RecipeHolder<Recipe<SingleRecipeInput>>> smeltOpt =
                (Optional) level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, singleInput, level);
        if (smeltOpt.isPresent()) {
            ItemStack res = smeltOpt.get().value().getResultItem(level.registryAccess());
            if (!res.isEmpty()) return Optional.of(res.copy());
        }
        return Optional.empty();
    }

    public void dropChamberContents(Level level, BlockPos pos) {
        if (!level.isClientSide) {
            Containers.dropContents(level, pos, this.chamberItems);
        }
    }

    // =====================================================================
    // MODE 3: HEATER CORE TICK (3x3x(1..6) = 9x1..9x6 with 9 Blaze Burners)
    // =====================================================================
    public int getHeaterCoreMaxHeatUnitsForSize() {
        return Mth.clamp(mbHeight, 1, 6) * 3;
    }

    public int getHeaterCoreProvidedHeatUnits() {
        return litBurnersCount + seethingBurnersCount;
    }

    public int getHeaterCoreEffectiveHeatUnits() {
        int provided = Math.max(3, getHeaterCoreProvidedHeatUnits());
        return Mth.clamp(Math.min(getHeaterCoreMaxHeatUnitsForSize(), provided), 3, 18);
    }

    public int getHeaterCoreWaterCostPerTick() {
        return getHeaterCoreEffectiveHeatUnits() * 3;
    }

    public int getHeaterCoreRadius() {
        int effectiveHeat = getHeaterCoreEffectiveHeatUnits();
        return Math.round(20.0f + ((effectiveHeat - 3) / 15.0f) * 80.0f);
    }

    public int getHeaterCoreMaxFalloffRadius() {
        int r = getHeaterCoreRadius();
        return r + Math.max(15, r / 2);
    }

    private void registerHeaterCore(ServerLevel level, int radius) {
        ACTIVE_HEATER_CORES
                .computeIfAbsent(level.dimension().location(), k -> new ConcurrentHashMap<>())
                .put(worldPosition.immutable(), radius);
    }

    private void unregisterHeaterCore(ServerLevel level) {
        Map<BlockPos, Integer> map = ACTIVE_HEATER_CORES.get(level.dimension().location());
        if (map != null) {
            map.remove(worldPosition);
        }
    }

    private void tickHeaterCore(ServerLevel level) {
        int waterCostPerTick = getHeaterCoreWaterCostPerTick();
        if (litBurnersCount < 9 || !hasWaterInTank(waterCostPerTick)) {
            this.machineActive = false;
            unregisterHeaterCore(level);
            return;
        }

        this.machineActive = true;
        waterTank.drain(waterCostPerTick, IFluidHandler.FluidAction.EXECUTE);

        int coreRadius = getHeaterCoreRadius();
        int maxFalloffRadius = getHeaterCoreMaxFalloffRadius();
        registerHeaterCore(level, coreRadius);

        if (level.getGameTime() % 10 == 0) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    worldPosition.getX() + 1.5, worldPosition.getY() + mbHeight + 0.2, worldPosition.getZ() + 1.5,
                    4, 0.8, 0.2, 0.8, 0.02);
        }

        int centerX = worldPosition.getX() + 1;
        int centerZ = worldPosition.getZ() + 1;

        int side = coreRadius * 2 + 1;
        int totalGrid = side * side;
        int sweepSteps = 1200 + getHeaterCoreEffectiveHeatUnits() * 40;
        int coreRadiusSq = coreRadius * coreRadius;

        for (int i = 0; i < sweepSteps; i++) {
            snowSweepIndex = (snowSweepIndex + 1) % totalGrid;
            int dx = (snowSweepIndex % side) - coreRadius;
            int dz = (snowSweepIndex / side) - coreRadius;
            int distSq = dx * dx + dz * dz;
            if (distSq > coreRadiusSq) continue;

            int tx = centerX + dx;
            int tz = centerZ + dz;
            if (!level.hasChunk(tx >> 4, tz >> 4)) continue;

            meltSnowFastAtColumn(level, tx, tz, 1.0f);
        }

        int falloffSamples = 250 + getHeaterCoreEffectiveHeatUnits() * 10;
        for (int i = 0; i < falloffSamples; i++) {
            double angle = level.random.nextDouble() * (Math.PI * 2.0);
            double dist = Math.sqrt(level.random.nextDouble()) * maxFalloffRadius;

            int tx = Mth.floor(centerX + 0.5 + Math.cos(angle) * dist);
            int tz = Mth.floor(centerZ + 0.5 + Math.sin(angle) * dist);
            if (!level.hasChunk(tx >> 4, tz >> 4)) continue;

            float meltPower;
            if (dist <= coreRadius) {
                meltPower = 1.0f;
            } else {
                meltPower = 1.0f - (float) ((dist - coreRadius) / (double) Math.max(1, maxFalloffRadius - coreRadius));
            }

            if (meltPower > 0.0f) {
                meltSnowFastAtColumn(level, tx, tz, meltPower);
            }
        }
    }

    private void meltSnowFastAtColumn(ServerLevel level, int x, int z, float meltPower) {
        int ySurf = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int yMot = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        int yNoLeaves = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

        meltSnowAroundY(level, x, z, ySurf, meltPower);
        if (Math.abs(yMot - ySurf) > 1) {
            meltSnowAroundY(level, x, z, yMot, meltPower);
        }
        if (Math.abs(yNoLeaves - ySurf) > 1 && Math.abs(yNoLeaves - yMot) > 1) {
            meltSnowAroundY(level, x, z, yNoLeaves, meltPower);
        }
        if (Math.abs(worldPosition.getY() - yNoLeaves) > 2) {
            meltSnowAroundY(level, x, z, worldPosition.getY(), meltPower);
        }
    }

    private void meltSnowAroundY(ServerLevel level, int x, int z, int baseY, float meltPower) {
        for (int dy = -2; dy <= 2; dy++) {
            BlockPos pos = new BlockPos(x, baseY + dy, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;

            if (state.is(Blocks.SNOW)) {
                if (meltPower >= 0.99f) {
                    level.removeBlock(pos, false);
                } else if (level.random.nextFloat() < meltPower) {
                    if (state.hasProperty(SnowLayerBlock.LAYERS)) {
                        int layers = state.getValue(SnowLayerBlock.LAYERS);
                        if (layers > 1) {
                            level.setBlock(pos, state.setValue(SnowLayerBlock.LAYERS, layers - 1), Block.UPDATE_CLIENTS);
                        } else {
                            level.removeBlock(pos, false);
                        }
                    } else {
                        level.removeBlock(pos, false);
                    }
                }
            } else if (state.is(Blocks.POWDER_SNOW) || state.is(Blocks.SNOW_BLOCK)) {
                if (meltPower >= 0.99f || level.random.nextFloat() < meltPower * 0.5f) {
                    level.removeBlock(pos, false);
                }
            } else if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
                if (meltPower >= 0.99f || level.random.nextFloat() < meltPower * 0.35f) {
                    level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                }
            } else if (state.is(Blocks.POWDER_SNOW_CAULDRON)) {
                if (meltPower >= 0.99f || level.random.nextFloat() < meltPower * 0.5f) {
                    int lvl = state.hasProperty(LayeredCauldronBlock.LEVEL) ? state.getValue(LayeredCauldronBlock.LEVEL) : 1;
                    level.setBlock(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, lvl), Block.UPDATE_ALL);
                }
            }
        }
    }

    // =====================================================================
    // HOSTILE MOB SPAWN PREVENTION (Heater Core Circular Area)
    // =====================================================================
    public static void onCheckMobSpawn(MobSpawnEvent.PositionCheck event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        boolean isHostile = event.getEntity() instanceof Enemy
                || event.getEntity().getType().getCategory() == MobCategory.MONSTER;
        if (!isHostile) return;

        if (isInsideActiveHeaterCore(serverLevel, event.getX(), event.getZ())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    public static void onFinalizeMobSpawn(FinalizeSpawnEvent event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        boolean isHostile = event.getEntity() instanceof Enemy
                || event.getEntity().getType().getCategory() == MobCategory.MONSTER;
        if (!isHostile) return;

        if (isInsideActiveHeaterCore(serverLevel, event.getX(), event.getZ())) {
            event.setSpawnCancelled(true);
        }
    }

    public static boolean isInsideActiveHeaterCore(ServerLevel level, double x, double z) {
        Map<BlockPos, Integer> cores = ACTIVE_HEATER_CORES.get(level.dimension().location());
        if (cores == null || cores.isEmpty()) return false;

        for (Map.Entry<BlockPos, Integer> entry : cores.entrySet()) {
            BlockPos corePos = entry.getKey();
            int radius = entry.getValue();
            double cx = corePos.getX() + 1.5;
            double cz = corePos.getZ() + 1.5;
            double dx = x - cx;
            double dz = z - cz;
            if ((dx * dx + dz * dz) <= (double) radius * radius) {
                if (level.isLoaded(corePos)) {
                    if (level.getBlockEntity(corePos) instanceof HeavyTankBlockEntity be
                            && be.isController()
                            && be.machineMode == MachineMode.HEATER_CORE
                            && be.machineActive) {
                        return true;
                    } else {
                        cores.remove(corePos);
                    }
                } else {
                    return true;
                }
            }
        }
        return false;
    }

    // =====================================================================
    // CREATE MULTIBLOCK ENGINE (IMultiBlockEntityContainer)
    // =====================================================================
    @Override
    public BlockPos getController() {
        return isController() ? worldPosition : controllerPos;
    }

    @Override
    public BlockPos getLastKnownPos() {
        return this.lastKnownPos == null ? this.getBlockPos() : this.lastKnownPos;
    }

    @Override
    public void setController(BlockPos controller) {
        if (level != null && level.isClientSide) return;
        if (controller.equals(this.controllerPos)) return;
        this.controllerPos = controller;
        this.structureDirty = true;
        if (level != null) {
            level.invalidateCapabilities(worldPosition);
        }
        setChanged();
        syncToClient();
    }

    @Override
    public void removeController(boolean keepContents) {
        if (level == null || level.isClientSide) return;
        if (level instanceof ServerLevel sl) {
            unregisterHeaterCore(sl);
        }
        this.updateConnectivity = true;
        this.structureDirty = true;
        if (!keepContents) {
            setTankSize(0, 1);
        }
        this.controllerPos = null;
        this.mbWidth = 1;
        this.mbHeight = 1;
        this.machineMode = MachineMode.TANK;
        this.machineActive = false;

        BlockState state = getBlockState();
        if (HeavyTankBlock.isTank(state)) {
            state = state.setValue(HeavyTankBlock.BOTTOM, true)
                    .setValue(HeavyTankBlock.TOP, true)
                    .setValue(HeavyTankBlock.SHAPE, window ? Shape.WINDOW : Shape.PLAIN);
            level.setBlock(worldPosition, state, Block.UPDATE_CLIENTS | Block.UPDATE_INVISIBLE | Block.UPDATE_KNOWN_SHAPE);
        }

        level.invalidateCapabilities(worldPosition);
        setChanged();
        syncToClient();
    }

    @Override
    public boolean isController() {
        return controllerPos == null || worldPosition.equals(controllerPos);
    }

    @Override
    public HeavyTankBlockEntity getControllerBE() {
        if (isController()) return this;
        if (level == null) return null;
        BlockEntity be = level.getBlockEntity(controllerPos);
        if (be instanceof HeavyTankBlockEntity tank) return tank;
        return null;
    }

    @Override
    public void notifyMultiUpdated() {
        if (level == null) return;
        BlockState state = getBlockState();
        if (HeavyTankBlock.isTank(state)) {
            boolean isBottom = getController().getY() == getBlockPos().getY();
            boolean isTop = getController().getY() + mbHeight - 1 == getBlockPos().getY();
            state = state.setValue(HeavyTankBlock.BOTTOM, isBottom)
                    .setValue(HeavyTankBlock.TOP, isTop);
            level.setBlock(getBlockPos(), state, Block.UPDATE_CLIENTS | Block.UPDATE_INVISIBLE);
        }
        if (isController()) {
            setWindows(window);
        }
        this.structureDirty = true;
        level.invalidateCapabilities(worldPosition);
        setChanged();
        syncToClient();
    }

    public void toggleWindows() {
        HeavyTankBlockEntity te = getControllerBE();
        if (te == null) return;
        te.setWindows(!te.window);
    }

    public void setWindows(boolean window) {
        this.window = window;
        if (level == null) return;
        for (int yOffset = 0; yOffset < mbHeight; yOffset++) {
            for (int xOffset = 0; xOffset < mbWidth; xOffset++) {
                for (int zOffset = 0; zOffset < mbWidth; zOffset++) {
                    BlockPos pos = this.worldPosition.offset(xOffset, yOffset, zOffset);
                    BlockState blockState = level.getBlockState(pos);
                    if (!HeavyTankBlock.isTank(blockState)) continue;

                    Shape shape = Shape.PLAIN;
                    if (window) {
                        if (mbWidth == 1) {
                            shape = Shape.WINDOW;
                        } else if (mbWidth == 2) {
                            shape = xOffset == 0
                                    ? (zOffset == 0 ? Shape.WINDOW_NW : Shape.WINDOW_SW)
                                    : (zOffset == 0 ? Shape.WINDOW_NE : Shape.WINDOW_SE);
                        } else if (mbWidth == 3 && Math.abs(Math.abs(xOffset) - Math.abs(zOffset)) == 1) {
                            shape = Shape.WINDOW;
                        }
                    }

                    level.setBlock(pos, blockState.setValue(HeavyTankBlock.SHAPE, shape),
                            Block.UPDATE_CLIENTS | Block.UPDATE_INVISIBLE | Block.UPDATE_KNOWN_SHAPE);
                    level.getChunkSource().getLightEngine().checkBlock(pos);
                }
            }
        }
    }

    @Override
    public void setExtraData(@Nullable Object data) {
        if (data instanceof Boolean b) {
            window = b;
        }
    }

    @Override
    @Nullable
    public Object getExtraData() {
        return window;
    }

    @Override
    public Object modifyExtraData(Object data) {
        if (data instanceof Boolean windows) {
            windows |= window;
            return windows;
        }
        return data;
    }

    @Override
    public Direction.Axis getMainConnectionAxis() {
        return Direction.Axis.Y;
    }

    @Override
    public int getMaxWidth() {
        return MAX_WIDTH;
    }

    @Override
    public int getMaxLength(Direction.Axis axis, int width) {
        return axis == Direction.Axis.Y ? MAX_HEIGHT : MAX_WIDTH;
    }

    @Override
    public int getWidth() {
        return mbWidth;
    }

    @Override
    public void setWidth(int width) {
        this.mbWidth = width;
    }

    @Override
    public int getHeight() {
        return mbHeight;
    }

    @Override
    public void setHeight(int height) {
        this.mbHeight = height;
    }

    @Override
    public void preventConnectivityUpdate() {
        this.updateConnectivity = false;
    }

    // =====================================================================
    // FLUID CAPABILITY & MULTI-TANK HANDLER (WITH SHARED CAPACITY & PORT MODES)
    // =====================================================================
    @Override
    public boolean hasTank() {
        return true;
    }

    @Override
    public IFluidTank getTank(int tank) {
        if (tank == 2) return moltenTank;
        return tank == 1 ? hotWaterTank : waterTank;
    }

    @Override
    public FluidStack getFluid(int tank) {
        if (tank == 2) return moltenTank.getFluid().copy();
        return (tank == 1 ? hotWaterTank : waterTank).getFluid().copy();
    }

    @Override
    public int getTankSize(int tank) {
        return is2x1Paired ? (2 * mbHeight) : (mbWidth * mbWidth * mbHeight);
    }

    @Override
    public void setTankSize(int tank, int blocks) {
        int capacity = Math.max(1, blocks) * CAPACITY_PER_BLOCK;
        waterTank.setCapacity(capacity);
        hotWaterTank.setCapacity(capacity);
        moltenTank.setCapacity(capacity);

        // Enforce shared capacity across all 3 tanks if multiblock shrank
        int rem = capacity;
        if (moltenTank.getFluidAmount() > rem) {
            moltenTank.getFluid().setAmount(rem);
        }
        rem = Math.max(0, rem - moltenTank.getFluidAmount());
        if (hotWaterTank.getFluidAmount() > rem) {
            hotWaterTank.getFluid().setAmount(rem);
        }
        rem = Math.max(0, rem - hotWaterTank.getFluidAmount());
        if (waterTank.getFluidAmount() > rem) {
            waterTank.getFluid().setAmount(rem);
        }
    }

    public IFluidHandler getFluidHandler() {
        return getFluidHandler(null);
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        HeavyTankBlockEntity controller = getMasterControllerBE();
        if (controller == null) controller = this;
        return controller.createFluidHandlerForMemberBlock(this.worldPosition);
    }

    private static boolean isMoltenOutputFluid(net.minecraft.world.level.material.Fluid fluid) {
        return fluid.isSame(ModFluids.MOLTEN_GLASS.source().get())
                || fluid.isSame(ModFluids.MOLTEN_BRASS.source().get())
                || fluid.isSame(ModFluids.MOLTEN_GOLD.source().get())
                || fluid.isSame(ModFluids.MOLTEN_COPPER.source().get())
                || fluid.isSame(ModFluids.MOLTEN_SILVER.source().get())
                || fluid.isSame(ModFluids.MOLTEN_IRON.source().get())
                || fluid.isSame(ModFluids.MOLTEN_STEEL.source().get());
    }

    private IFluidHandler createFluidHandlerForMemberBlock(BlockPos memberPos) {
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return 3;
            }

            @Override
            public @NotNull FluidStack getFluidInTank(int tank) {
                ChamberPortMode mode = isPressureChamberStructure() ? getPortMode(memberPos) : ChamberPortMode.DEFAULT;
                if (mode == ChamberPortMode.WATER_INLET) {
                    return tank == 0 ? waterTank.getFluid() : FluidStack.EMPTY;
                }
                if (mode == ChamberPortMode.HOT_WATER_OUTLET) {
                    return tank == 1 ? hotWaterTank.getFluid() : FluidStack.EMPTY;
                }
                if (mode == ChamberPortMode.MOLTEN_OUTLET) {
                    return tank == 2 ? moltenTank.getFluid() : FluidStack.EMPTY;
                }

                // In Pressure Chamber mode with DEFAULT port mode, never expose tank 0 (cold water input)
                // as an extractable fluid to pipes, so unfiltered pipes connected to a Pressure Chamber
                // only ever pull Hot Water or Molten Metal and never deadlock downstream Smart Fluid Pipes!
                if (isPressureChamberStructure() && tank == 0) {
                    return FluidStack.EMPTY;
                }

                if (tank == 2) return moltenTank.getFluid();
                return tank == 1 ? hotWaterTank.getFluid() : waterTank.getFluid();
            }

            @Override
            public int getTankCapacity(int tank) {
                return getTotalSharedCapacity();
            }

            @Override
            public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
                ChamberPortMode mode = isPressureChamberStructure() ? getPortMode(memberPos) : ChamberPortMode.DEFAULT;
                if (mode == ChamberPortMode.HOT_WATER_OUTLET || mode == ChamberPortMode.MOLTEN_OUTLET) {
                    return false;
                }
                if (mode == ChamberPortMode.WATER_INLET) {
                    return tank == 0 && !isMoltenOutputFluid(stack.getFluid())
                            && !stack.getFluid().isSame(ModFluids.HOT_WATER.source().get());
                }
                if (tank == 2) {
                    return isMoltenOutputFluid(stack.getFluid());
                }
                if (tank == 1) {
                    return stack.getFluid().isSame(ModFluids.HOT_WATER.source().get());
                }
                return true;
            }

            @Override
            public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
                if (resource.isEmpty()) return 0;

                ChamberPortMode mode = isPressureChamberStructure() ? getPortMode(memberPos) : ChamberPortMode.DEFAULT;
                if (mode == ChamberPortMode.HOT_WATER_OUTLET || mode == ChamberPortMode.MOLTEN_OUTLET) {
                    return 0;
                }
                if (mode == ChamberPortMode.WATER_INLET) {
                    if (isMoltenOutputFluid(resource.getFluid()) || resource.getFluid().isSame(ModFluids.HOT_WATER.source().get())) {
                        return 0;
                    }
                }

                int remainingShared = getRemainingSharedSpace();
                if (remainingShared <= 0) {
                    return 0;
                }
                FluidStack clamped = resource.copyWithCount(Math.min(resource.getAmount(), remainingShared));

                if (isMoltenOutputFluid(clamped.getFluid())) {
                    return moltenTank.fill(clamped, action);
                }
                if (clamped.getFluid().isSame(ModFluids.HOT_WATER.source().get())) {
                    return hotWaterTank.fill(clamped, action);
                }
                return waterTank.fill(clamped, action);
            }

            @Override
            public @NotNull FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
                if (resource.isEmpty()) return FluidStack.EMPTY;

                ChamberPortMode mode = isPressureChamberStructure() ? getPortMode(memberPos) : ChamberPortMode.DEFAULT;
                if (mode == ChamberPortMode.WATER_INLET) {
                    return FluidStack.EMPTY;
                }
                if (mode == ChamberPortMode.HOT_WATER_OUTLET) {
                    if (!hotWaterTank.isEmpty() && FluidStack.isSameFluidSameComponents(hotWaterTank.getFluid(), resource)) {
                        return hotWaterTank.drain(resource, action);
                    }
                    return FluidStack.EMPTY;
                }
                if (mode == ChamberPortMode.MOLTEN_OUTLET) {
                    if (!moltenTank.isEmpty() && FluidStack.isSameFluidSameComponents(moltenTank.getFluid(), resource)) {
                        return moltenTank.drain(resource, action);
                    }
                    return FluidStack.EMPTY;
                }

                if (!moltenTank.isEmpty() && FluidStack.isSameFluidSameComponents(moltenTank.getFluid(), resource)) {
                    return moltenTank.drain(resource, action);
                }
                if (!hotWaterTank.isEmpty() && FluidStack.isSameFluidSameComponents(hotWaterTank.getFluid(), resource)) {
                    return hotWaterTank.drain(resource, action);
                }
                // In Pressure Chamber mode, cold water is strictly an input coolant and must not be drained out by pipes!
                if (!isPressureChamberStructure() && !waterTank.isEmpty() && FluidStack.isSameFluidSameComponents(waterTank.getFluid(), resource)) {
                    return waterTank.drain(resource, action);
                }
                return FluidStack.EMPTY;
            }

            @Override
            public @NotNull FluidStack drain(int maxDrain, @NotNull FluidAction action) {
                if (maxDrain <= 0) return FluidStack.EMPTY;

                ChamberPortMode mode = isPressureChamberStructure() ? getPortMode(memberPos) : ChamberPortMode.DEFAULT;
                if (mode == ChamberPortMode.WATER_INLET) {
                    return FluidStack.EMPTY;
                }
                if (mode == ChamberPortMode.HOT_WATER_OUTLET) {
                    return hotWaterTank.drain(maxDrain, action);
                }
                if (mode == ChamberPortMode.MOLTEN_OUTLET) {
                    return moltenTank.drain(maxDrain, action);
                }

                if (isPressureChamberStructure()) {
                    if (!hotWaterTank.isEmpty()) {
                        return hotWaterTank.drain(maxDrain, action);
                    }
                    if (!moltenTank.isEmpty()) {
                        return moltenTank.drain(maxDrain, action);
                    }
                    return FluidStack.EMPTY;
                }
                if (!moltenTank.isEmpty()) {
                    return moltenTank.drain(maxDrain, action);
                }
                if (!waterTank.isEmpty()) {
                    return waterTank.drain(maxDrain, action);
                }
                return hotWaterTank.drain(maxDrain, action);
            }
        };
    }

    // =====================================================================
    // WORLDLY CONTAINER & MENU PROVIDER (FOR PRESSURE CHAMBER)
    // =====================================================================
    private static final int[] SLOTS_INPUT = new int[]{0};
    private static final int[] SLOTS_OUTPUT = new int[]{1};
    private static final int[] SLOTS_BOTH = new int[]{0, 1};

    public IItemHandler getItemHandler(@Nullable Direction side) {
        HeavyTankBlockEntity controller = getMasterControllerBE();
        if (controller == null) controller = this;
        final HeavyTankBlockEntity master = controller;
        final BlockPos memberPos = this.worldPosition;
        final IItemHandler baseWrapper = new SidedInvWrapper(master, side);

        return new IItemHandler() {
            @Override
            public int getSlots() {
                return baseWrapper.getSlots();
            }

            @Override
            public @NotNull ItemStack getStackInSlot(int slot) {
                return baseWrapper.getStackInSlot(slot);
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                if (master.isPressureChamberStructure()) {
                    ChamberPortMode mode = master.getPortMode(memberPos);
                    if (mode == ChamberPortMode.HOT_WATER_OUTLET || mode == ChamberPortMode.MOLTEN_OUTLET) {
                        return stack;
                    }
                }
                return baseWrapper.insertItem(slot, stack, simulate);
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (master.isPressureChamberStructure()) {
                    ChamberPortMode mode = master.getPortMode(memberPos);
                    if (mode == ChamberPortMode.WATER_INLET || mode == ChamberPortMode.HOT_WATER_OUTLET) {
                        return ItemStack.EMPTY;
                    }
                }
                return baseWrapper.extractItem(slot, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) {
                return baseWrapper.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                if (master.isPressureChamberStructure()) {
                    ChamberPortMode mode = master.getPortMode(memberPos);
                    if (mode == ChamberPortMode.HOT_WATER_OUTLET || mode == ChamberPortMode.MOLTEN_OUTLET) {
                        return false;
                    }
                }
                return baseWrapper.isItemValid(slot, stack);
            }
        };
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        if (side == Direction.DOWN) return SLOTS_OUTPUT;
        if (side == Direction.UP) return SLOTS_INPUT;
        return SLOTS_BOTH;
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, @NotNull ItemStack itemStack, @Nullable Direction direction) {
        return index == 0;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, @NotNull ItemStack stack, @Nullable Direction direction) {
        return index == 1;
    }

    @Override
    public int getContainerSize() {
        return chamberItems.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : chamberItems) {
            if (!s.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        return chamberItems.get(slot);
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        ItemStack res = ContainerHelper.removeItem(chamberItems, slot, amount);
        if (!res.isEmpty()) setChanged();
        return res;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(chamberItems, slot);
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        chamberItems.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return Container.stillValidBlockEntity(this, player, 8.0F);
    }

    @Override
    public void clearContent() {
        chamberItems.clear();
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("menu.ph_and_co.pressure_chamber");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, net.minecraft.world.entity.player.@NotNull Inventory playerInventory, @NotNull Player player) {
        HeavyTankBlockEntity controller = getMasterControllerBE();
        if (controller == null) controller = this;
        return new PressureChamberMenu(containerId, playerInventory, controller, controller.chamberData);
    }

    // =====================================================================
    // NBT SAVING & CLIENT SYNC
    // =====================================================================
    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("MBWidth", mbWidth);
        tag.putInt("MBHeight", mbHeight);
        tag.putBoolean("Window", window);
        tag.putBoolean("UpdateConnectivity", updateConnectivity);
        if (lastKnownPos != null) {
            tag.put("LastKnownPos", NbtUtils.writeBlockPos(lastKnownPos));
        }
        if (!isController() && controllerPos != null) {
            tag.put("Controller", NbtUtils.writeBlockPos(controllerPos));
        }
        if (isController()) {
            tag.putString("MachineMode", machineMode.name());
            tag.putBoolean("MachineActive", machineActive);
            tag.putInt("BurnerBlocks", burnerBlocksCount);
            tag.putInt("LitBurners", litBurnersCount);
            tag.putInt("SeethingBurners", seethingBurnersCount);
            tag.putInt("ReqBurners", requiredBurnersCount);
            tag.putBoolean("HasTopValve", hasTopFluidValve);
            tag.putBoolean("HasOpenValve", hasOpenTopValve);
            tag.putBoolean("HasGlassSky", hasGlassRoofAndSky);
            tag.putBoolean("Is2x1Paired", is2x1Paired);
            if (pairedNeighborPos != null) {
                tag.put("PairedNeighborPos", NbtUtils.writeBlockPos(pairedNeighborPos));
            }

            if (!blockPortModes.isEmpty()) {
                ListTag portList = new ListTag();
                for (Map.Entry<BlockPos, ChamberPortMode> entry : blockPortModes.entrySet()) {
                    if (entry.getValue() != ChamberPortMode.DEFAULT) {
                        CompoundTag pt = new CompoundTag();
                        pt.putInt("dx", entry.getKey().getX());
                        pt.putInt("dy", entry.getKey().getY());
                        pt.putInt("dz", entry.getKey().getZ());
                        pt.putInt("mode", entry.getValue().id());
                        portList.add(pt);
                    }
                }
                tag.put("PortModes", portList);
            }

            tag.putFloat("ChamberTemp", chamberTemp);
            tag.putFloat("TargetTemp", targetTemp);
            tag.putInt("CookProgress", cookProgress);
            tag.putInt("MaxCookProgress", maxCookProgress);

            CompoundTag waterTag = new CompoundTag();
            waterTank.writeToNBT(registries, waterTag);
            tag.put("WaterTank", waterTag);

            CompoundTag hotTag = new CompoundTag();
            hotWaterTank.writeToNBT(registries, hotTag);
            tag.put("HotWaterTank", hotTag);

            CompoundTag moltenTag = new CompoundTag();
            moltenTank.writeToNBT(registries, moltenTag);
            tag.put("MoltenTank", moltenTag);

            ContainerHelper.saveAllItems(tag, chamberItems, registries);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        BlockPos prevController = controllerPos;
        int prevW = mbWidth;
        int prevH = mbHeight;
        boolean prevWin = window;

        mbWidth = Math.max(1, tag.getInt("MBWidth"));
        mbHeight = Math.max(1, tag.getInt("MBHeight"));
        window = !tag.contains("Window") || tag.getBoolean("Window");
        updateConnectivity = tag.getBoolean("UpdateConnectivity");

        if (tag.contains("LastKnownPos")) {
            lastKnownPos = NbtUtils.readBlockPos(tag, "LastKnownPos").orElse(null);
        }
        if (tag.contains("Controller")) {
            controllerPos = NbtUtils.readBlockPos(tag, "Controller").orElse(null);
        } else {
            controllerPos = null;
        }

        if (isController()) {
            if (tag.contains("MachineMode")) {
                try {
                    machineMode = MachineMode.valueOf(tag.getString("MachineMode"));
                } catch (IllegalArgumentException ignored) {
                    machineMode = MachineMode.TANK;
                }
            }
            machineActive = tag.getBoolean("MachineActive");
            burnerBlocksCount = tag.getInt("BurnerBlocks");
            litBurnersCount = tag.getInt("LitBurners");
            seethingBurnersCount = tag.getInt("SeethingBurners");
            requiredBurnersCount = tag.getInt("ReqBurners");
            hasTopFluidValve = tag.getBoolean("HasTopValve");
            hasOpenTopValve = tag.getBoolean("HasOpenValve");
            hasGlassRoofAndSky = tag.getBoolean("HasGlassSky");
            is2x1Paired = tag.getBoolean("Is2x1Paired");
            if (tag.contains("PairedNeighborPos")) {
                pairedNeighborPos = NbtUtils.readBlockPos(tag, "PairedNeighborPos").orElse(null);
            } else {
                pairedNeighborPos = null;
            }

            blockPortModes.clear();
            if (tag.contains("PortModes", Tag.TAG_LIST)) {
                ListTag portList = tag.getList("PortModes", Tag.TAG_COMPOUND);
                for (int i = 0; i < portList.size(); i++) {
                    CompoundTag pt = portList.getCompound(i);
                    BlockPos rel = new BlockPos(pt.getInt("dx"), pt.getInt("dy"), pt.getInt("dz"));
                    ChamberPortMode mode = ChamberPortMode.byId(pt.getInt("mode"));
                    if (mode != ChamberPortMode.DEFAULT) {
                        blockPortModes.put(rel, mode);
                    }
                }
            }

            int blocks = is2x1Paired ? (2 * mbHeight) : (mbWidth * mbWidth * mbHeight);
            setTankSize(0, blocks);

            if (tag.contains("ChamberTemp")) chamberTemp = tag.getFloat("ChamberTemp");
            if (tag.contains("TargetTemp")) targetTemp = tag.getFloat("TargetTemp");
            cookProgress = tag.getInt("CookProgress");
            maxCookProgress = Math.max(1, tag.getInt("MaxCookProgress"));

            if (tag.contains("WaterTank")) {
                waterTank.readFromNBT(registries, tag.getCompound("WaterTank"));
            } else {
                waterTank.readFromNBT(registries, tag);
            }
            if (tag.contains("HotWaterTank")) {
                hotWaterTank.readFromNBT(registries, tag.getCompound("HotWaterTank"));
            }
            if (tag.contains("MoltenTank")) {
                moltenTank.readFromNBT(registries, tag.getCompound("MoltenTank"));
            }

            chamberItems.clear();
            ContainerHelper.loadAllItems(tag, chamberItems, registries);

            fluidLevel.chase(getFillState(), 0.5f, LerpedFloat.Chaser.EXP);
        }

        if (level != null && level.isClientSide) {
            if (!java.util.Objects.equals(prevController, controllerPos) || prevW != mbWidth || prevH != mbHeight || prevWin != window) {
                requestModelDataUpdate();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 16);
            }
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }

    public AABB getRenderBoundingBox() {
        if (isController()) {
            return new AABB(worldPosition).expandTowards(mbWidth - 1, mbHeight - 1, mbWidth - 1).inflate(1.0);
        }
        return new AABB(worldPosition);
    }

    // =====================================================================
    // CREATE ENGINEER'S GOGGLES TOOLTIP
    // =====================================================================
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        HeavyTankBlockEntity controller = getMasterControllerBE();
        if (controller == null) controller = this;

        int capacity = controller.getTotalSharedCapacity();
        int totalUsed = controller.getTotalStoredFluidAmount();

        if (!controller.hasAnyBurnerBelow()) {
            tooltip.add(Component.literal("    Total Shared Capacity: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(totalUsed + " / " + capacity + " mB").withStyle(ChatFormatting.WHITE)));

            FluidStack primary = controller.waterTank.getFluid();
            if (!primary.isEmpty()) {
                tooltip.add(Component.literal("    " + primary.getHoverName().getString() + ": ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(primary.getAmount() + " mB").withStyle(ChatFormatting.AQUA)));
            }

            FluidStack hot = controller.hotWaterTank.getFluid();
            if (!hot.isEmpty()) {
                tooltip.add(Component.literal("    " + hot.getHoverName().getString() + ": ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(hot.getAmount() + " mB").withStyle(ChatFormatting.GOLD)));
            }

            FluidStack molten = controller.moltenTank.getFluid();
            if (!molten.isEmpty()) {
                tooltip.add(Component.literal("    " + molten.getHoverName().getString() + ": ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(molten.getAmount() + " mB").withStyle(ChatFormatting.LIGHT_PURPLE)));
            }

            return true;
        }

        String dims = controller.is2x1Paired
                ? ("2x1x" + controller.mbHeight)
                : (controller.mbWidth == 3
                        ? ("3x3x" + controller.mbHeight + " [9x" + controller.mbHeight + "]")
                        : (controller.mbWidth + "x" + controller.mbWidth + "x" + controller.mbHeight));

        tooltip.add(Component.literal("    ")
                .append(Component.literal(controller.machineMode.displayName() + " (" + dims + ")").withStyle(ChatFormatting.WHITE)));

        if (controller.machineMode != MachineMode.TANK) {
            Component statusComp = controller.machineActive
                    ? Component.literal("Active").withStyle(ChatFormatting.GREEN)
                    : Component.literal("Inactive").withStyle(ChatFormatting.RED);
            tooltip.add(Component.literal("    Status: ").withStyle(ChatFormatting.GRAY).append(statusComp));

            ChatFormatting burnerColor = controller.litBurnersCount >= controller.requiredBurnersCount
                    ? ChatFormatting.GOLD
                    : ChatFormatting.RED;
            String burnerText = controller.litBurnersCount + " / " + controller.requiredBurnersCount + " Lit";
            if (controller.seethingBurnersCount > 0) {
                burnerText += " (" + controller.seethingBurnersCount + " Superheated)";
            }
            tooltip.add(Component.literal("    Blaze Burners: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(burnerText).withStyle(burnerColor)));
        }

        switch (controller.machineMode) {
            case GREENHOUSE -> {
                Component valveComp = controller.hasOpenTopValve
                        ? Component.literal("Open").withStyle(ChatFormatting.GREEN)
                        : (controller.hasTopFluidValve
                                ? Component.literal("Closed").withStyle(ChatFormatting.YELLOW)
                                : Component.literal("Missing").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("    Top Fluid Valve: ").withStyle(ChatFormatting.GRAY).append(valveComp));

                Component roofComp = controller.hasGlassRoofAndSky
                        ? Component.literal("Valid (Glass Ceiling + Sky View)").withStyle(ChatFormatting.AQUA)
                        : Component.literal("Invalid (Needs Glass Ceiling)").withStyle(ChatFormatting.RED);
                tooltip.add(Component.literal("    Greenhouse Roof: ").withStyle(ChatFormatting.GRAY).append(roofComp));
                tooltip.add(Component.literal("    Effect Area: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal("9x9 (Growth + Hydration + Snow Clear)").withStyle(ChatFormatting.GREEN)));
            }
            case PRESSURE_CHAMBER -> {
                ChamberPortMode thisBlockPort = controller.getPortMode(this.worldPosition);
                tooltip.add(Component.literal("    Block Port Mode: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(thisBlockPort.displayName()).withStyle(thisBlockPort.chatColor())));

                int curColor = PhAndCoThermalSystem.getColdSweatTemperatureColor(controller.chamberTemp);
                tooltip.add(Component.literal("    Temperature: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(String.format(Locale.ROOT, "%.0f °C", controller.chamberTemp))
                                .withStyle(Style.EMPTY.withColor(curColor).withBold(true)))
                        .append(Component.literal(String.format(Locale.ROOT, " / Target: %.0f °C", controller.targetTemp))
                                .withStyle(ChatFormatting.YELLOW)));

                ItemStack inStack = controller.chamberItems.get(0);
                ItemStack outStack = controller.chamberItems.get(1);
                if (!inStack.isEmpty()) {
                    int pct = (controller.maxCookProgress > 0) ? (controller.cookProgress * 100 / controller.maxCookProgress) : 0;
                    Optional<MeltingSpec> meltOpt = resolveMeltingOutput(inStack);
                    boolean isMelting = meltOpt.isPresent() && controller.chamberTemp >= meltOpt.get().meltingPointCelsius();
                    tooltip.add(Component.literal(isMelting ? "    Melting: " : "    Heating: ").withStyle(ChatFormatting.GRAY)
                            .append(inStack.getHoverName().copy().withStyle(ChatFormatting.WHITE))
                            .append(Component.literal(" (" + pct + "%)").withStyle(isMelting ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD)));
                }
                if (!outStack.isEmpty()) {
                    tooltip.add(Component.literal("    Item Output: ").withStyle(ChatFormatting.GRAY)
                            .append(outStack.getHoverName().copy().withStyle(ChatFormatting.GREEN))
                            .append(Component.literal(" x" + outStack.getCount()).withStyle(ChatFormatting.GRAY)));
                }

                tooltip.add(Component.literal("    Shared Fluid Capacity: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(totalUsed + " / " + capacity + " mB").withStyle(ChatFormatting.WHITE)));

                FluidStack molten = controller.moltenTank.getFluid();
                if (!molten.isEmpty()) {
                    tooltip.add(Component.literal("    Molten Output (" + molten.getHoverName().getString() + "): ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(molten.getAmount() + " mB").withStyle(ChatFormatting.LIGHT_PURPLE)));
                }

                int hotAmt = controller.hotWaterTank.getFluidAmount();
                tooltip.add(Component.literal("    Hot Water Outlet: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(hotAmt + " mB").withStyle(ChatFormatting.GOLD)));
            }
            case HEATER_CORE -> {
                int effHeat = controller.getHeaterCoreEffectiveHeatUnits();
                int maxHeat = controller.getHeaterCoreMaxHeatUnitsForSize();
                int coreR = controller.getHeaterCoreRadius();
                int falloffR = controller.getHeaterCoreMaxFalloffRadius();
                int waterRate = controller.getHeaterCoreWaterCostPerTick();
                tooltip.add(Component.literal("    Thermal Power: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(effHeat + " / " + maxHeat + " Heat Units").withStyle(effHeat >= maxHeat ? ChatFormatting.AQUA : ChatFormatting.GOLD)));
                if (controller.mbHeight >= 4 && effHeat < maxHeat) {
                    int neededSeething = Math.max(0, maxHeat - 9);
                    tooltip.add(Component.literal("    Superheat Required: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(controller.seethingBurnersCount + " / " + neededSeething + " Superheated Burners").withStyle(ChatFormatting.LIGHT_PURPLE)));
                }
                tooltip.add(Component.literal("    Core Radius (No Hostiles & 100% Melt): ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(coreR + " Blocks").withStyle(ChatFormatting.GOLD)));
                tooltip.add(Component.literal("    Outer Snow-Melting Falloff: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(coreR + " -> " + falloffR + " Blocks").withStyle(ChatFormatting.YELLOW)));
                tooltip.add(Component.literal("    Water Consumption: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(waterRate + " mB/t").withStyle(ChatFormatting.AQUA)));
            }
            case TANK -> {
                if (!controller.hotWaterTank.isEmpty()) {
                    int hotAmt = controller.hotWaterTank.getFluidAmount();
                    tooltip.add(Component.literal("    Cooling Hot Water: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(hotAmt + " mB").withStyle(ChatFormatting.GOLD)));
                }
                if (!controller.moltenTank.isEmpty()) {
                    FluidStack molten = controller.moltenTank.getFluid();
                    tooltip.add(Component.literal("    " + molten.getHoverName().getString() + ": ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(molten.getAmount() + " mB").withStyle(ChatFormatting.LIGHT_PURPLE)));
                }
            }
        }

        FluidStack fluid = controller.waterTank.getFluid();
        int amount = fluid.getAmount();

        if (fluid.isEmpty()) {
            tooltip.add(Component.literal("    Cold Water / Fluid: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("0 / " + capacity + " mB").withStyle(ChatFormatting.DARK_GRAY)));
        } else {
            String fluidName = fluid.getHoverName().getString();
            tooltip.add(Component.literal("    " + fluidName + ": ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(amount + " / " + capacity + " mB").withStyle(ChatFormatting.AQUA)));
        }

        return true;
    }
}
