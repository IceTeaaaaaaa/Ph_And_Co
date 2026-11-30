package com.bruno.ph_and_co.thermal;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.block.ModBlocks;
import com.bruno.ph_and_co.block.ModFluids;
import com.bruno.ph_and_co.blockentity.HeavyTankBlockEntity;
import com.bruno.ph_and_co.recipe.FreezingRecipe;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PhAndCoThermalSystem {

    private PhAndCoThermalSystem() {}


        // ============================================================================================
        // 1. CONSTANTES FÍSICAS, FORNECEDOR DINÂMICO E TAGS
        // ============================================================================================

        public static final float ABSOLUTE_ZERO_CELSIUS = -273.15f;
        public static final float DEFAULT_AMBIENT_CELSIUS = 22.0f;
        public static final float DEFAULT_WATER_CELSIUS = -5.0f;

        private static java.util.function.Supplier<Float> ambientTemperatureProvider = () -> DEFAULT_AMBIENT_CELSIUS;

        public static void setAmbientTemperatureProvider(java.util.function.Supplier<Float> provider) {
            if (provider != null) {
                ambientTemperatureProvider = provider;
            }
        }

        public static float getAmbientCelsius() {
            try {
                return ambientTemperatureProvider.get();
            } catch (Exception e) {
                return DEFAULT_AMBIENT_CELSIUS;
            }
        }

        private static java.util.function.Function<net.minecraft.core.BlockPos, Float> waterTemperatureProvider = (pos) -> DEFAULT_WATER_CELSIUS;


        public static void setWaterTemperatureProvider(java.util.function.Function<net.minecraft.core.BlockPos, Float> provider) {
            if (provider != null) {
                waterTemperatureProvider = provider;
            }
        }

        public static float getWaterCelsius(@org.jetbrains.annotations.Nullable net.minecraft.core.BlockPos pos) {
            try {
                return waterTemperatureProvider.apply(pos);
            } catch (Exception e) {
                return DEFAULT_WATER_CELSIUS;
            }
        }


        public static final float POWDER_SNOW_TARGET_CELSIUS = -35.0f;
        public static final float OVERGEARED_COOLING_THRESHOLD_CELSIUS = 80.0f;
        public static final float BURN_DAMAGE_THRESHOLD_CELSIUS = 65.0f;
        public static final float FROSTBITE_DAMAGE_THRESHOLD_CELSIUS = -45.0f;

        public static final int THERMAL_UPDATE_INTERVAL_TICKS = 20;
        public static final int WATER_UPDATE_INTERVAL_TICKS = 5;
        public static final int PERFECT_TEMP_GRACE_TICKS = 400;

        public static final String NBT_FURNACE_TEMP = "PhCoFurnaceTemp";
        public static final String NBT_FURNACE_TARGET = "PhCoFuelTargetTemp";
        public static final String NBT_FURNACE_SPEED = "PhCoFuelSpeed";
        public static final String NBT_FURNACE_MAX_CAP = "PhCoMaxCap";
        public static final String NBT_FURNACE_REHEAT_PROGRESS = "PhCoReheatProgress";
        public static final String NBT_FREEZING_PROGRESS = "ph_and_co.furnace_freezing_progress";
        public static final String NBT_FURNACE_FUEL_DELTA = "ph_and_co.furnace_fuel_delta";
        public static final String NBT_LAST_FUEL_WAS_COLD = "ph_and_co.last_fuel_was_cold";


        public static final TagKey<Item> OVG_HEATED_METALS = ItemTags.create(
                ResourceLocation.fromNamespaceAndPath("overgeared", "heated_metals"));
        public static final TagKey<Item> OVG_HOT_ITEMS = ItemTags.create(
                ResourceLocation.fromNamespaceAndPath("overgeared", "hot_items"));
        public static final TagKey<Item> OVG_TOOL_PARTS = ItemTags.create(
                ResourceLocation.fromNamespaceAndPath("overgeared", "tool_parts"));
        public static final TagKey<Item> OVG_TONGS = ItemTags.create(
                ResourceLocation.fromNamespaceAndPath("overgeared", "tongs"));
        public static final TagKey<Item> OVG_SMITHING_HAMMERS = ItemTags.create(
                ResourceLocation.fromNamespaceAndPath("overgeared", "smithing_hammers"));
        public static final TagKey<Block> OVG_SMITHING_ANVILS = BlockTags.create(
                ResourceLocation.fromNamespaceAndPath("overgeared", "smithing_anvil"));

        public static final ResourceLocation OVG_COOLING_RECIPE_ID =
                ResourceLocation.fromNamespaceAndPath("overgeared", "cooling");

        public static final TagKey<Item> PHCO_CRYO_INSULATED_TOOLS = ItemTags.create(
                ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "cryo_insulated_tools"));

    // ============================================================================================
    // 2. DATA COMPONENT (Java 21 Record + Codec + StreamCodec.of)
    // ============================================================================================

    public record ItemThermalData(
            float temperature,
            float minWorkingTemp,
            float maxWorkingTemp,
            float transitionThreshold,
            float thermalConductivity,
            int gracePeriodTicks
    ) {
        public static final Codec<ItemThermalData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.fieldOf("temperature").forGetter(ItemThermalData::temperature),
                Codec.FLOAT.optionalFieldOf("min_working_temp", 450.0f).forGetter(ItemThermalData::minWorkingTemp),
                Codec.FLOAT.optionalFieldOf("max_working_temp", 3500.0f).forGetter(ItemThermalData::maxWorkingTemp),
                Codec.FLOAT.optionalFieldOf("transition_threshold", OVERGEARED_COOLING_THRESHOLD_CELSIUS).forGetter(ItemThermalData::transitionThreshold),
                Codec.FLOAT.optionalFieldOf("thermal_conductivity", 0.035f).forGetter(ItemThermalData::thermalConductivity),
                Codec.INT.optionalFieldOf("grace_period_ticks", 0).forGetter(ItemThermalData::gracePeriodTicks)
        ).apply(instance, ItemThermalData::new));

        public static final StreamCodec<ByteBuf, ItemThermalData> STREAM_CODEC = StreamCodec.of(
                (buf, data) -> {
                    ByteBufCodecs.FLOAT.encode(buf, data.temperature());
                    ByteBufCodecs.FLOAT.encode(buf, data.minWorkingTemp());
                    ByteBufCodecs.FLOAT.encode(buf, data.maxWorkingTemp());
                    ByteBufCodecs.FLOAT.encode(buf, data.transitionThreshold());
                    ByteBufCodecs.FLOAT.encode(buf, data.thermalConductivity());
                    ByteBufCodecs.VAR_INT.encode(buf, data.gracePeriodTicks());
                },
                buf -> new ItemThermalData(
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf)
                )
        );

        public ItemThermalData {
            temperature = Math.max(ABSOLUTE_ZERO_CELSIUS, temperature);
            minWorkingTemp = Math.max(ABSOLUTE_ZERO_CELSIUS, minWorkingTemp);
            maxWorkingTemp = Math.max(minWorkingTemp, maxWorkingTemp);
            thermalConductivity = Mth.clamp(thermalConductivity, 0.001f, 1.0f);
            gracePeriodTicks = Math.max(0, gracePeriodTicks);
        }

        public ItemThermalData withTemperatureAndGrace(float newTemp, int graceTicks) {
            return new ItemThermalData(
                    Math.max(ABSOLUTE_ZERO_CELSIUS, newTemp),
                    this.minWorkingTemp,
                    this.maxWorkingTemp,
                    this.transitionThreshold,
                    this.thermalConductivity,
                    graceTicks
            );
        }

        public ItemThermalData withTemperature(float newTemp) {
            return withTemperatureAndGrace(newTemp, this.gracePeriodTicks);
        }

        public boolean isWithinWorkingRange() {
            return this.temperature >= this.minWorkingTemp && this.temperature <= this.maxWorkingTemp;
        }

        public boolean isInGracePeriod() {
            return this.gracePeriodTicks > 0;
        }
    }

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PhAndCoMod.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemThermalData>> THERMAL_DATA =
            DATA_COMPONENTS.registerComponentType(
                    "thermal_data",
                    builder -> builder
                            .persistent(ItemThermalData.CODEC)
                            .networkSynchronized(ItemThermalData.STREAM_CODEC)
                            .cacheEncoding()
            );

    public static DataComponentType<ItemThermalData> componentType() {
        return THERMAL_DATA.get();
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PhAndCoTemperSystem.ItemTemperData>> TEMPER_DATA =
            DATA_COMPONENTS.registerComponentType(
                    "temper_data",
                    builder -> builder
                            .persistent(PhAndCoTemperSystem.ItemTemperData.CODEC)
                            .networkSynchronized(PhAndCoTemperSystem.ItemTemperData.STREAM_CODEC)
                            .cacheEncoding()
            );

    public static DataComponentType<PhAndCoTemperSystem.ItemTemperData> temperComponentType() {
        return TEMPER_DATA.get();
    }

    // Cache da última temperatura conhecida de cada Bigorna de Forja para herança perfeita ao criar Tool Parts
    private static final Map<BlockPos, ItemThermalData> ANVIL_THERMAL_CACHE = new ConcurrentHashMap<>();
    // Cache da última temperatura conhecida por jogador quando interage com a bigorna ou menu da bigorna
    private static final Map<UUID, ItemThermalData> PLAYER_LAST_ANVIL_THERMAL = new ConcurrentHashMap<>();
    // Cache temporário do componente thermal_data do Slot 2 da fornalha durante o tick do Vanilla
    private static final Map<BlockPos, ItemThermalData> FURNACE_SLOT2_STASH = new ConcurrentHashMap<>();

    public static void init(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);

        IEventBus gameBus = NeoForge.EVENT_BUS;
        gameBus.addListener(PhAndCoThermalSystem::onAddReloadListeners);
        gameBus.addListener(EventPriority.HIGHEST, PhAndCoThermalSystem::onPlayerTickPre);
        gameBus.addListener(EventPriority.HIGHEST, PhAndCoThermalSystem::onPlayerTickPost);
        gameBus.addListener(EventPriority.HIGHEST, PhAndCoThermalSystem::onEntityTickPre);
        gameBus.addListener(EventPriority.HIGHEST, PhAndCoThermalSystem::onEntityTickPost);
        gameBus.addListener(PhAndCoThermalSystem::onLevelTickPre);
        gameBus.addListener(PhAndCoThermalSystem::onLevelTickPost);
        gameBus.addListener(PhAndCoThermalSystem::onItemSmelted);
        gameBus.addListener(PhAndCoThermalSystem::onItemCrafted);
        gameBus.addListener(EventPriority.HIGHEST, PhAndCoThermalSystem::onRightClickBlock);
        gameBus.addListener(EventPriority.HIGHEST, PhAndCoThermalSystem::onRightClickItem);
        gameBus.addListener(EventPriority.HIGHEST, PhAndCoThermalSystem::onLeftClickSmithingAnvil);
        gameBus.addListener(PhAndCoThermalSystem::onItemTooltip);
        PhAndCoTemperSystem.init(gameBus);
    }

    private static boolean tryHandleManualQuench(Level level, Player player, InteractionHand hand, BlockPos targetPos) {
        ItemStack heldStack = player.getItemInHand(hand);
        if (heldStack.isEmpty()) return false;

        BlockState state = level.getBlockState(targetPos);
        FluidState fluidState = level.getFluidState(targetPos);

        String medium = null;
        if (!fluidState.isEmpty()) {
            String fluidPath = BuiltInRegistries.FLUID.getKey(fluidState.getType()).getPath().toLowerCase(Locale.ROOT);
            if (fluidState.is(PhAndCoTemperSystem.FLUID_TAG_OIL) || fluidPath.contains("oil")) {
                medium = PhAndCoTemperSystem.MEDIUM_OIL;
            } else if (fluidState.is(PhAndCoTemperSystem.FLUID_TAG_BRINE) || fluidPath.contains("brine")) {
                medium = PhAndCoTemperSystem.MEDIUM_BRINE;
            } else if (fluidState.is(FluidTags.WATER)) {
                medium = PhAndCoTemperSystem.MEDIUM_WATER;
            }
        }

        if (medium == null) {
            if (state.is(ModBlocks.OIL_CAULDRON.get())) {
                medium = PhAndCoTemperSystem.MEDIUM_OIL;
            } else if (state.is(ModBlocks.BRINE_CAULDRON.get())) {
                medium = PhAndCoTemperSystem.MEDIUM_BRINE;
            } else {
                ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                boolean isOvergearedBarrel = blockId.getNamespace().equals("overgeared") && blockId.getPath().contains("barrel");
                if (state.is(Blocks.WATER_CAULDRON) || isOvergearedBarrel) {
                    medium = PhAndCoTemperSystem.MEDIUM_WATER;
                }
            }
        }

        if (medium == null) return false;

        Optional<ItemThermalData> thermalDataOpt = getOrInitializeThermalData(heldStack);
        boolean isHeatedOvg = isStackHeatedByOvergeared(heldStack);
        if (thermalDataOpt.isEmpty() && !isHeatedOvg) return false;

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            float currentTemp = thermalDataOpt.map(ItemThermalData::temperature)
                    .orElseGet(() -> MaterialThermalReloadListener.resolveForStack(heldStack).workingTemperature().min());

            if (currentTemp >= 250.0f) {
                PhAndCoTemperSystem.processQuenching(heldStack, currentTemp, medium, serverLevel, targetPos);
            }

            Optional<Item> cooledOpt = findCooledCounterpart(serverLevel, heldStack);
            Item targetItem = cooledOpt.orElse(heldStack.getItem());


            ItemStack cleaned = buildCleanStackPreservingGameplayComponents(heldStack, targetItem, null);
            player.setItemInHand(hand, cleaned);

            serverLevel.playSound(null, targetPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 1.2f);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, targetPos.getX() + 0.5, targetPos.getY() + 0.8, targetPos.getZ() + 0.5, 10, 0.2, 0.2, 0.2, 0.02);

            if (state.is(Blocks.WATER_CAULDRON) || state.is(ModBlocks.OIL_CAULDRON.get()) || state.is(ModBlocks.BRINE_CAULDRON.get())) {
                LayeredCauldronBlock.lowerFillLevel(state, serverLevel, targetPos);
            }
        }

        player.swing(hand, true);
        return true;
    }

    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Level level = event.getLevel();
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();

        // detetar clique direito na água!
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getViewVector(1.0F);
        double reach = player.blockInteractionRange();
        Vec3 endPos = eyePos.add(lookVec.scale(reach));

        BlockHitResult fluidHit = level.clip(new ClipContext(eyePos, endPos, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        if (fluidHit.getType() == HitResult.Type.BLOCK) {
            if (tryHandleManualQuench(level, player, hand, fluidHit.getBlockPos())) {
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
                event.setCanceled(true);
            }
        }
    }

    // ============================================================================================
    // 3. LIMITES ESTRUTURAIS DE ESTAÇÕES TÉRMICAS
    // ============================================================================================

    public enum ThermalStationProfile {
        COCYTUS_ABYSSAL_CHAMBER("cocytus_abyssal_chamber", ABSOLUTE_ZERO_CELSIUS, 0.0f),
        COCYTUS_CRYO_BASIN("cocytus_cryo_basin", -180.0f, DEFAULT_AMBIENT_CELSIUS),
        CAMPFIRE("campfire", DEFAULT_AMBIENT_CELSIUS, 280.0f),
        SMOKER("smoker", DEFAULT_AMBIENT_CELSIUS, 300.0f),
        SOUL_CAMPFIRE("soul_campfire", DEFAULT_AMBIENT_CELSIUS, 550.0f),
        FURNACE("furnace", -50.0f, 900.0f),
        OVG_BRICK_ALLOY_FURNACE("alloy_smelting", -60.0f, 1300.0f),
        CREATE_BLAZE_KINDLED("create_blaze_kindled", DEFAULT_AMBIENT_CELSIUS, 1350.0f),
        BLAST_FURNACE("blast_furnace", -80.0f, 1800.0f),
        CREATE_BLAZE_SEETHING("create_blaze_seething", DEFAULT_AMBIENT_CELSIUS, 2000.0f),
        OVG_NETHER_ALLOY_FURNACE("nether_alloy_smelting", -60.0f, 2200.0f),
        PHLEGUETHON_MAGMA_CORE("phleguethon_core", DEFAULT_AMBIENT_CELSIUS, 3500.0f);

        private final String id;
        private final float minSupportedTemp;
        private final float maxSupportedTemp;

        ThermalStationProfile(String id, float minSupportedTemp, float maxSupportedTemp) {
            this.id = id;
            this.minSupportedTemp = minSupportedTemp;
            this.maxSupportedTemp = maxSupportedTemp;
        }

        public String id() { return id; }
        public float minSupportedTemp() { return minSupportedTemp; }
        public float maxSupportedTemp() { return maxSupportedTemp; }

        public boolean supportsFuelTemperature(float fuelTemp) {
            if (fuelTemp < this.minSupportedTemp) return false;
            return true;
        }

        public static ThermalStationProfile fromFurnace(AbstractFurnaceBlockEntity furnace) {
            if (furnace instanceof SmokerBlockEntity) return SMOKER;
            if (furnace instanceof BlastFurnaceBlockEntity) return BLAST_FURNACE;
            return FURNACE;
        }

        public static ThermalStationProfile fromId(String id) {
            for (ThermalStationProfile p : values()) {
                if (p.id.equalsIgnoreCase(id) || p.name().equalsIgnoreCase(id)) {
                    return p;
                }
            }
            return FURNACE;
        }
    }

    // ============================================================================================
    // 4. DEFINIÇÃO JSON DE MATERIAIS E COMBUSTÍVEIS
    // ============================================================================================

    public record WorkingTemperatureRange(float min, float max) {
        public static final Codec<WorkingTemperatureRange> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.FLOAT.optionalFieldOf("min", 450.0f).forGetter(WorkingTemperatureRange::min),
                Codec.FLOAT.optionalFieldOf("max", 3500.0f).forGetter(WorkingTemperatureRange::max)
        ).apply(inst, WorkingTemperatureRange::new));
    }

    public record MaterialThermalDefinition(
            List<ResourceLocation> items,
            List<ResourceLocation> tags,
            WorkingTemperatureRange workingTemperature,
            float transitionTemperature,
            float thermalConductivity
    ) {
        public static final Codec<MaterialThermalDefinition> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ResourceLocation.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(MaterialThermalDefinition::items),
                ResourceLocation.CODEC.listOf().optionalFieldOf("tags", List.of()).forGetter(MaterialThermalDefinition::tags),
                WorkingTemperatureRange.CODEC.optionalFieldOf("working_temperature", new WorkingTemperatureRange(550.0f, 3500.0f))
                        .forGetter(MaterialThermalDefinition::workingTemperature),
                Codec.FLOAT.optionalFieldOf("transition_temperature", OVERGEARED_COOLING_THRESHOLD_CELSIUS)
                        .forGetter(MaterialThermalDefinition::transitionTemperature),
                Codec.FLOAT.optionalFieldOf("thermal_conductivity", 0.035f).forGetter(MaterialThermalDefinition::thermalConductivity)
        ).apply(inst, MaterialThermalDefinition::new));

        public boolean matches(ItemStack stack) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (items.contains(itemId)) return true;
            for (ResourceLocation tagId : tags) {
                if (stack.is(ItemTags.create(tagId))) return true;
            }
            return false;
        }
    }

    public static final class MaterialThermalReloadListener extends SimpleJsonResourceReloadListener {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        private static final Map<ResourceLocation, MaterialThermalDefinition> LOADED_DEFINITIONS = new ConcurrentHashMap<>();

        private static final MaterialThermalDefinition FALLBACK_BRASS = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(400.0f, 930.0f), 120.0f, 0.052f);
        private static final MaterialThermalDefinition FALLBACK_COPPER = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(400.0f, 1080.0f), 120.0f, 0.055f);
        private static final MaterialThermalDefinition FALLBACK_SILVER = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(400.0f, 960.0f), 120.0f, 0.058f);
        private static final MaterialThermalDefinition FALLBACK_GOLD = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(420.0f, 1060.0f), 120.0f, 0.050f);
        private static final MaterialThermalDefinition FALLBACK_GLASS = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(650.0f, 1400.0f), 100.0f, 0.030f);
        private static final MaterialThermalDefinition FALLBACK_IRON = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(650.0f, 1530.0f), 400.0f, 0.035f);
        private static final MaterialThermalDefinition FALLBACK_STEEL = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(950.0f, 1700.0f), 400.0f, 0.028f);
        private static final MaterialThermalDefinition FALLBACK_NETHERITE = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(1400.0f, 2800.0f), 700.0f, 0.018f);
        private static final MaterialThermalDefinition FALLBACK_CRYO = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(-273.15f, -100.0f), -20.0f, 0.030f);
        private static final MaterialThermalDefinition FALLBACK_DEFAULT = new MaterialThermalDefinition(
                List.of(), List.of(), new WorkingTemperatureRange(650.0f, 1530.0f), 80.0f, 0.035f);

        public MaterialThermalReloadListener() {
            super(GSON, "ph_and_co/thermal_materials");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> objectMap, @NotNull ResourceManager resourceManager, @NotNull ProfilerFiller profiler) {
            LOADED_DEFINITIONS.clear();
            objectMap.forEach((id, json) ->
                    MaterialThermalDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                            .resultOrPartial(err -> {})
                            .ifPresent(def -> LOADED_DEFINITIONS.put(id, def))
            );
        }

        public static Collection<MaterialThermalDefinition> allDefinitions() {
            return LOADED_DEFINITIONS.values();
        }

        public static Optional<MaterialThermalDefinition> findCustomDefinition(ItemStack stack) {
            for (MaterialThermalDefinition def : LOADED_DEFINITIONS.values()) {
                if (def.matches(stack)) return Optional.of(def);
            }
            return Optional.empty();
        }

        public static boolean hasExplicitOrKeywordMaterial(ItemStack stack) {
            if (findCustomDefinition(stack).isPresent()) return true;
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
            return path.contains("brass") || path.contains("copper") || path.contains("bronze")
                    || path.contains("silver") || path.contains("steel") || path.contains("iron")
                    || path.contains("gold") || path.contains("golden") || path.contains("glass")
                    || path.contains("silica") || path.contains("nether") || path.contains("cocytus")
                    || path.contains("cryo") || path.contains("frost");
        }

        public static MaterialThermalDefinition resolveForStack(ItemStack stack) {
            if (stack.getItem() instanceof BucketItem bucket && bucket.content != Fluids.EMPTY) {
                float fluidCelsius = Math.max(95.0f, bucket.content.getFluidType().getTemperature() - 273.15f);
                if (stack.is(ModFluids.HOT_WATER.bucket().get())) {
                    return new MaterialThermalDefinition(
                            List.of(), List.of(), new WorkingTemperatureRange(95.0f, 150.0f), 40.0f, 0.045f);
                }
                return new MaterialThermalDefinition(
                        List.of(), List.of(), new WorkingTemperatureRange(fluidCelsius, fluidCelsius + 500.0f), 80.0f, 0.025f);
            }

            Optional<MaterialThermalDefinition> fromJson = findCustomDefinition(stack);
            if (fromJson.isPresent()) return fromJson.get();

            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String path = itemId.getPath().toLowerCase(Locale.ROOT);

            // Também procura nos JSONs carregados por palavra-chave caso uma tool_part não esteja listada diretamente na tag
            for (Map.Entry<ResourceLocation, MaterialThermalDefinition> entry : LOADED_DEFINITIONS.entrySet()) {
                String defKey = entry.getKey().getPath().toLowerCase(Locale.ROOT);
                if (path.contains("brass") && defKey.contains("brass")) return entry.getValue();
                if (path.contains("copper") && defKey.contains("copper")) return entry.getValue();
                if (path.contains("bronze") && defKey.contains("bronze")) return entry.getValue();
                if (path.contains("silver") && defKey.contains("silver")) return entry.getValue();
                if (path.contains("steel") && defKey.contains("steel")) return entry.getValue();
                if (path.contains("iron") && defKey.contains("iron")) return entry.getValue();
                if ((path.contains("gold") || path.contains("golden")) && defKey.contains("gold")) return entry.getValue();
                if ((path.contains("glass") || path.contains("silica")) && defKey.contains("glass")) return entry.getValue();
                if (path.contains("nether") && defKey.contains("nether")) return entry.getValue();
            }

            if (path.contains("cocytus") || path.contains("cryo") || path.contains("frost")) return FALLBACK_CRYO;
            if (path.contains("glass") || path.contains("silica") || path.contains("sand")) return FALLBACK_GLASS;
            if (path.contains("brass")) return FALLBACK_BRASS;
            if (path.contains("copper") || path.contains("bronze")) return FALLBACK_COPPER;
            if (path.contains("silver")) return FALLBACK_SILVER;
            if (path.contains("netherite") || path.contains("nether")) return FALLBACK_NETHERITE;
            if (path.contains("steel")) return FALLBACK_STEEL;
            if (path.contains("gold") || path.contains("golden") || path.contains("electrum")) return FALLBACK_GOLD;
            if (path.contains("iron") || path.contains("wrought")) return FALLBACK_IRON;
            return FALLBACK_DEFAULT;
        }
    }

    public record FuelThermalDefinition(
            List<ResourceLocation> items,
            List<ResourceLocation> tags,
            float temperatureDelta,
            float heatingSpeedMultiplier,
            int customBurnTicks
    ) {
        public static final Codec<FuelThermalDefinition> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ResourceLocation.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(FuelThermalDefinition::items),
                ResourceLocation.CODEC.listOf().optionalFieldOf("tags", List.of()).forGetter(FuelThermalDefinition::tags),
                Codec.FLOAT.optionalFieldOf("temperature_delta", 0.0f).forGetter(FuelThermalDefinition::temperatureDelta),
                Codec.FLOAT.optionalFieldOf("max_flame_temperature", 0.0f).forGetter(FuelThermalDefinition::temperatureDelta),
                Codec.FLOAT.optionalFieldOf("heating_speed_multiplier", 1.0f).forGetter(FuelThermalDefinition::heatingSpeedMultiplier),
                Codec.INT.optionalFieldOf("burn_ticks", 0).forGetter(FuelThermalDefinition::customBurnTicks)
        ).apply(inst, (items, tags, delta, maxFlame, speed, ticks) ->
                new FuelThermalDefinition(items, tags, delta != 0.0f ? delta : maxFlame, speed, ticks)));

        public boolean matches(ItemStack stack) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (items.contains(id)) return true;
            for (ResourceLocation tagId : tags) {
                if (stack.is(ItemTags.create(tagId))) return true;
            }
            return false;
        }
    }

    public static final class FuelThermalReloadListener extends SimpleJsonResourceReloadListener {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        private static final Map<ResourceLocation, FuelThermalDefinition> FUELS = new ConcurrentHashMap<>();

        public FuelThermalReloadListener() {
            super(GSON, "ph_and_co/thermal_fuels");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> objectMap, @NotNull ResourceManager resourceManager, @NotNull ProfilerFiller profiler) {
            FUELS.clear();
            objectMap.forEach((id, json) ->
                    FuelThermalDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                            .resultOrPartial(err -> {})
                            .ifPresent(def -> FUELS.put(id, def))
            );
        }

        public static Optional<FuelThermalDefinition> findCustomFuel(ItemStack stack) {
            if (stack.isEmpty()) return Optional.empty();
            for (FuelThermalDefinition def : FUELS.values()) {
                if (def.matches(stack)) return Optional.of(def);
            }
            return Optional.empty();
        }

        public static boolean isCryoFuelFallback(ItemStack stack) {
            if (stack.isEmpty()) return false;
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
            return path.contains("blue_ice") || path.contains("packed_ice") || path.equals("ice")
                    || path.contains("powder_snow") || path.equals("snow_block") || path.equals("snowball")
                    || path.equals("breeze_rod") || path.contains("cryo") || path.contains("cocytus");
        }

        public static FuelThermalDefinition resolveFuel(ItemStack fuelStack) {
            if (fuelStack.isEmpty()) {
                return new FuelThermalDefinition(List.of(), List.of(), 0.0f, 1.0f, 0);
            }
            Optional<FuelThermalDefinition> custom = findCustomFuel(fuelStack);
            if (custom.isPresent()) return custom.get();

            ResourceLocation id = BuiltInRegistries.ITEM.getKey(fuelStack.getItem());
            String path = id.getPath().toLowerCase(Locale.ROOT);

            // Combustíveis Frios (Delta Negativo + Tempo de Queima Customizado)
            if (path.contains("blue_ice") || path.contains("cocytus")) return new FuelThermalDefinition(List.of(), List.of(), -100.0f, 1.5f, 1600);
            if (path.contains("packed_ice") || path.contains("cryo")) return new FuelThermalDefinition(List.of(), List.of(), -65.0f, 1.2f, 800);
            if (path.contains("powder_snow")) return new FuelThermalDefinition(List.of(), List.of(), -50.0f, 1.1f, 600);
            if (path.equals("ice")) return new FuelThermalDefinition(List.of(), List.of(), -35.0f, 1.0f, 400);
            if (path.equals("snow_block")) return new FuelThermalDefinition(List.of(), List.of(), -25.0f, 0.9f, 200);
            if (path.equals("snowball")) return new FuelThermalDefinition(List.of(), List.of(), -15.0f, 0.8f, 100);
            if (path.equals("breeze_rod")) return new FuelThermalDefinition(List.of(), List.of(), -10.0f, 1.6f, 1200);

            // Combustíveis Quentes (Delta Positivo)
            if (path.contains("lava")) return new FuelThermalDefinition(List.of(), List.of(), 1550.0f, 2.0f, 20000);
            if (path.contains("blaze")) return new FuelThermalDefinition(List.of(), List.of(), 1350.0f, 1.6f, 2400);
            if (path.contains("coal_block") || path.contains("coke")) return new FuelThermalDefinition(List.of(), List.of(), 1150.0f, 1.3f, 16000);
            if (path.equals("coal")) return new FuelThermalDefinition(List.of(), List.of(), 950.0f, 1.1f, 1600);
            if (path.contains("charcoal")) return new FuelThermalDefinition(List.of(), List.of(), 750.0f, 1.0f, 1600);
            if (fuelStack.is(ItemTags.LOGS) || fuelStack.is(ItemTags.PLANKS) || path.contains("stick") || path.contains("wood")) {
                return new FuelThermalDefinition(List.of(), List.of(), 450.0f, 0.8f, 300);
            }

            int burnTicks = fuelStack.getBurnTime(null);
            if (burnTicks > 0) {
                float estimatedDelta = Mth.clamp(350.0f + (burnTicks * 0.45f), 400.0f, 1600.0f);
                return new FuelThermalDefinition(List.of(), List.of(), estimatedDelta, 1.0f, burnTicks);
            }
            return new FuelThermalDefinition(List.of(), List.of(), 0.0f, 1.0f, 0);
        }
    }

    // ============================================================================================
    // 5. GRADIENTE DE COR ESTILO COLD SWEAT
    // ============================================================================================

    public static int getColdSweatTemperatureColor(float tempC) {
        if (tempC <= -180.0f) {
            return 0x5E60CE;
        } else if (tempC < -50.0f) {
            return Rgb(0x5E60CE, 0x00B4D8, (tempC - (-180.0f)) / 130.0f);
        } else if (tempC < 0.0f) {
            return Rgb(0x00B4D8, 0x90E0EF, (tempC - (-50.0f)) / 50.0f);
        } else if (tempC <= 40.0f) {
            return Rgb(0x90E0EF, 0xAAAAAA, tempC / 40.0f);
        } else if (tempC <= 250.0f) {
            return Rgb(0xAAAAAA, 0xE9C46A, (tempC - 40.0f) / 210.0f);
        } else if (tempC <= 750.0f) {
            return Rgb(0xE9C46A, 0xE76F51, (tempC - 250.0f) / 500.0f);
        } else if (tempC <= 1350.0f) {
            return Rgb(0xE76F51, 0xFF9F1C, (tempC - 750.0f) / 600.0f);
        } else if (tempC <= 1900.0f) {
            return Rgb(0xFF9F1C, 0xFFF3B0, (tempC - 1350.0f) / 550.0f);
        } else {
            return 0xFFFFFF;
        }
    }

    private static int Rgb(int colorA, int colorB, float t) {
        t = Mth.clamp(t, 0.0f, 1.0f);
        int r = Mth.lerpInt(t, FastColor.ARGB32.red(colorA), FastColor.ARGB32.red(colorB));
        int g = Mth.lerpInt(t, FastColor.ARGB32.green(colorA), FastColor.ARGB32.green(colorB));
        int b = Mth.lerpInt(t, FastColor.ARGB32.blue(colorA), FastColor.ARGB32.blue(colorB));
        return FastColor.ARGB32.color(0, r, g, b);
    }

    // ============================================================================================
    // 6. SUPRESSÃO DO OVERGEARED, VERIFICAÇÃO DE HEATED E LIMPEZA DE COMPONENTES
    // ============================================================================================


    public static boolean isStackHeatedByOvergeared(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(OVG_HEATED_METALS) || stack.is(OVG_HOT_ITEMS)) return true;

        for (var typedComponent : stack.getComponents()) {
            DataComponentType<?> type = typedComponent.type();
            ResourceLocation key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (key != null && key.getNamespace().equals("overgeared")) {
                String path = key.getPath().toLowerCase(Locale.ROOT);
                if (path.contains("heated") || path.contains("hot")) {
                    Object val = typedComponent.value();
                    if (val instanceof Boolean b && b) return true;
                }
            }
        }

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && !customData.isEmpty()) {
            CompoundTag tag = customData.copyTag();
            return tag.getBoolean("Heated") || tag.getBoolean("heated");
        }
        return false;
    }

    public static boolean isMoltenBucketStack(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BucketItem bucket)) return false;
        return stack.is(OVG_HOT_ITEMS) && !stack.is(ModFluids.HOT_WATER.bucket().get()) && bucket.content != Fluids.EMPTY;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void suppressOvergearedInternalTimers(ItemStack stack, long currentGameTime) {
        if (stack.isEmpty()) return;

        List<DataComponentType<?>> toRemove = new ArrayList<>();
        Map<DataComponentType, Object> toResetLong = new HashMap<>();

        for (var typedComponent : stack.getComponents()) {
            DataComponentType<?> type = typedComponent.type();
            ResourceLocation key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (key == null || !key.getNamespace().equals("overgeared")) continue;

            String path = key.getPath().toLowerCase(Locale.ROOT);
            Object val = typedComponent.value();

            if (val instanceof Integer || path.contains("time") || path.contains("tick") || path.contains("cool")) {
                if (val instanceof Long) {
                    toResetLong.put(type, currentGameTime);
                } else if (!(val instanceof Boolean) && !(val instanceof String)) {
                    toRemove.add(type);
                }
            } else if (val instanceof Long) {
                toResetLong.put(type, currentGameTime);
            }
        }

        for (DataComponentType<?> type : toRemove) stack.remove(type);
        for (Map.Entry<DataComponentType, Object> entry : toResetLong.entrySet()) stack.set(entry.getKey(), entry.getValue());

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && !customData.isEmpty()) {
            CompoundTag tag = customData.copyTag();
            boolean modified = false;
            for (String k : List.copyOf(tag.getAllKeys())) {
                String lower = k.toLowerCase(Locale.ROOT);
                if (lower.contains("cool") || lower.contains("time") || lower.contains("tick")) {
                    tag.remove(k);
                    modified = true;
                }
            }
            if (modified) {
                if (tag.isEmpty()) {
                    stack.remove(DataComponents.CUSTOM_DATA);
                } else {
                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                }
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ItemStack buildCleanStackPreservingGameplayComponents(ItemStack sourceStack, Item targetItem, ItemThermalData thermalToKeep) {
        ItemStack clean = new ItemStack(targetItem, sourceStack.getCount());

        for (var typed : sourceStack.getComponents()) {
            DataComponentType type = typed.type();
            if (type == componentType()) continue;

            ResourceLocation key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (key == null) continue;

            if (type == DataComponents.CUSTOM_DATA && typed.value() instanceof CustomData cd) {
                if (cd.isEmpty()) continue;
                CompoundTag tag = cd.copyTag();
                tag.remove("Heated");
                tag.remove("heated");
                tag.remove("HeatedTime");
                tag.remove("CoolingTime");
                if (!tag.isEmpty()) {
                    clean.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                }
                continue;
            }

            if (key.getNamespace().equals("overgeared")) {
                String path = key.getPath().toLowerCase(Locale.ROOT);
                if (path.contains("heated") || path.contains("hot") || path.contains("time") || path.contains("tick") || path.contains("cool")) {
                    // Se o protótipo padrão do item tiver booleano, força false; caso contrário, não copia
                    if (typed.value() instanceof Boolean) {
                        clean.set(type, false);
                    }
                    continue;
                }
            }

            Object defaultVal = clean.getPrototype().get(type);
            if (!Objects.equals(defaultVal, typed.value())) {
                clean.set(type, typed.value());
            }
        }

        // Remove explicitamente qualquer componente de heated remanescente
        for (DataComponentType type : List.copyOf(clean.getComponents().keySet())) {
            ResourceLocation key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (key != null && key.getNamespace().equals("overgeared")) {
                String path = key.getPath().toLowerCase(Locale.ROOT);
                if (path.contains("heated") || path.contains("hot")) {
                    Object val = clean.get(type);
                    if (val instanceof Boolean b && b) {
                        clean.set(type, false);
                        clean.remove(type);
                    }
                }
            }
        }

        if (thermalToKeep != null) {
            clean.set(componentType(), thermalToKeep);
        } else {
            clean.remove(componentType());
        }
        return clean;
    }

    public static void applyTemperature(ItemStack stack, float targetTempCelsius) {
        if (stack.isEmpty()) return;
        MaterialThermalDefinition def = MaterialThermalReloadListener.resolveForStack(stack);
        DataComponentType<ItemThermalData> type = componentType();

        float clampedTemp = Math.max(ABSOLUTE_ZERO_CELSIUS, targetTempCelsius);
        stack.set(type, new ItemThermalData(
                clampedTemp,
                def.workingTemperature().min(),
                def.workingTemperature().max(),
                def.transitionTemperature(),
                def.thermalConductivity(),
                PERFECT_TEMP_GRACE_TICKS
        ));
    }

    public static Optional<ItemThermalData> getOrInitializeThermalData(ItemStack stack) {
        return getOrInitializeThermalData(stack, null);
    }

    public static Optional<ItemThermalData> getOrInitializeThermalData(ItemStack stack, Player contextPlayer) {
        if (stack.isEmpty()) return Optional.empty();
        DataComponentType<ItemThermalData> type = componentType();
        ItemThermalData data = stack.get(type);
        if (data != null) return Optional.of(data);

        // Só inicializa se realmente estiver marcado como quente pelo Overgeared
        if (isStackHeatedByOvergeared(stack)) {
            MaterialThermalDefinition def = MaterialThermalReloadListener.resolveForStack(stack);

            // Se for uma Tool Part recém-criada na bigorna, herda a temperatura e condutividade do lingote que estava na bigorna!
            if (contextPlayer != null && stack.is(OVG_TOOL_PARTS)) {
                ItemThermalData inherited = PLAYER_LAST_ANVIL_THERMAL.remove(contextPlayer.getUUID());
                if (inherited != null) {
                    ItemThermalData initializedFromAnvil = new ItemThermalData(
                            inherited.temperature(),
                            def.workingTemperature().min(),
                            def.workingTemperature().max(),
                            def.transitionTemperature(),
                            def.thermalConductivity(),
                            inherited.gracePeriodTicks()
                    );
                    stack.set(type, initializedFromAnvil);
                    return Optional.of(initializedFromAnvil);
                }
            }

            float startTemp = def.workingTemperature().min();
            ItemThermalData initialized = new ItemThermalData(
                    startTemp,
                    def.workingTemperature().min(),
                    def.workingTemperature().max(),
                    def.transitionTemperature(),
                    def.thermalConductivity(),
                    PERFECT_TEMP_GRACE_TICKS
            );
            stack.set(type, initialized);
            return Optional.of(initialized);
        }
        return Optional.empty();
    }

    // ============================================================================================
    // 7. CONVERSÃO BIDIRECIONAL `overgeared:cooling`
    // ============================================================================================

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional<Item> findCooledCounterpart(Level level, ItemStack heatedStack) {
        if (heatedStack.is(ModFluids.HOT_WATER.bucket().get())) {
            return Optional.of(Items.WATER_BUCKET);
        }

        RecipeManager rm = level.getRecipeManager();
        HolderLookup.Provider registries = level.registryAccess();
        Optional<RecipeType<?>> coolingTypeOpt = BuiltInRegistries.RECIPE_TYPE.getOptional(OVG_COOLING_RECIPE_ID);
        if (coolingTypeOpt.isEmpty()) return Optional.empty();

        RecipeType recipeType = coolingTypeOpt.get();
        SingleRecipeInput singleInput = new SingleRecipeInput(heatedStack);

        List<RecipeHolder<?>> recipes = rm.getAllRecipesFor(recipeType);
        for (RecipeHolder<?> holder : recipes) {
            var recipe = holder.value();
            boolean matches = false;
            try {
                matches = ((Recipe<RecipeInput>) recipe).matches(singleInput, level);
            } catch (ClassCastException ignored) {
                if (!recipe.getIngredients().isEmpty() && recipe.getIngredients().getFirst().test(heatedStack)) {
                    matches = true;
                }
            }
            if (matches) {
                ItemStack out = recipe.getResultItem(registries);
                if (!out.isEmpty()) return Optional.of(out.getItem());
            }
        }
        return Optional.empty();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional<Item> findHeatedCounterpart(Level level, ItemStack cooledStack) {
        if (cooledStack.is(OVG_HEATED_METALS)) return Optional.of(cooledStack.getItem());
        RecipeManager rm = level.getRecipeManager();
        HolderLookup.Provider registries = level.registryAccess();
        Optional<RecipeType<?>> coolingTypeOpt = BuiltInRegistries.RECIPE_TYPE.getOptional(OVG_COOLING_RECIPE_ID);
        if (coolingTypeOpt.isEmpty()) return Optional.empty();

        RecipeType recipeType = coolingTypeOpt.get();
        List<RecipeHolder<?>> recipes = rm.getAllRecipesFor(recipeType);
        for (RecipeHolder<?> holder : recipes) {
            var recipe = holder.value();
            ItemStack out = recipe.getResultItem(registries);
            if (!out.isEmpty() && out.is(cooledStack.getItem())) {
                if (!recipe.getIngredients().isEmpty()) {
                    ItemStack[] matchingStacks = recipe.getIngredients().getFirst().getItems();
                    if (matchingStacks.length > 0 && !matchingStacks[0].isEmpty()) {
                        return Optional.of(matchingStacks[0].getItem());
                    }
                }
            }
        }
        return Optional.empty();
    }

    // ============================================================================================
    // 8. CONTROLADOR DE ESTAÇÕES TÉRMICAS
    // ============================================================================================

    private static final String NBT_LAST_LIT_TIME = "PhCoLastLitTime";
    private static final String NBT_CACHED_SLOT1_TEMP = "PhCoCachedSlot1Temp";
    private static final String NBT_CACHED_SLOT1_SPEED = "PhCoCachedSlot1Speed";

    private static final Map<ResourceLocation, Set<BlockPos>> ACTIVE_FURNACES_BY_DIMENSION = new ConcurrentHashMap<>();
    private static final Map<UUID, BlockPos> LAST_INTERACTED_FURNACE = new ConcurrentHashMap<>();
    private static Field cachedDataAccessField = null;

    public static void trackFurnacePos(Level level, BlockPos pos) {
        if (level.isClientSide()) return;
        ACTIVE_FURNACES_BY_DIMENSION
                .computeIfAbsent(level.dimension().location(), k -> ConcurrentHashMap.newKeySet())
                .add(pos.immutable());
    }

    public static float getMaxAllowedFuelTempForFurnace(AbstractFurnaceBlockEntity furnace) {
        return ThermalStationProfile.fromFurnace(furnace).maxSupportedTemp();
    }

    private static ContainerData getFurnaceContainerData(AbstractFurnaceBlockEntity furnace) {
        try {
            if (cachedDataAccessField == null) {
                for (Field f : AbstractFurnaceBlockEntity.class.getDeclaredFields()) {
                    if (ContainerData.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        cachedDataAccessField = f;
                        break;
                    }
                }
            }
            if (cachedDataAccessField != null) {
                return (ContainerData) cachedDataAccessField.get(furnace);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static void onLevelTickPre(LevelTickEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;

        for (ServerPlayer player : serverLevel.players()) {
            BlockPos lastPos = LAST_INTERACTED_FURNACE.get(player.getUUID());
            if (lastPos != null && serverLevel.getBlockEntity(lastPos) instanceof AbstractFurnaceBlockEntity) {
                trackFurnacePos(serverLevel, lastPos);
            }
        }

        Set<BlockPos> tracked = ACTIVE_FURNACES_BY_DIMENSION.get(serverLevel.dimension().location());
        if (tracked == null || tracked.isEmpty()) return;

        for (BlockPos pos : tracked) {
            if (!serverLevel.isLoaded(pos)) continue;
            if (!(serverLevel.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace)) continue;

            ContainerData data = getFurnaceContainerData(furnace);
            if (data == null) continue;

            // Remove temporariamente o componente thermal_data do Slot 2 antes do serverTick do Vanilla
            // para que AbstractFurnaceBlockEntity.canBurn() possa empilhar resultados nativamente sem falha!
            ItemStack slot2 = furnace.getItem(2);
            if (!slot2.isEmpty()) {
                ItemThermalData slot2Thermal = slot2.get(componentType());
                if (slot2Thermal != null) {
                    FURNACE_SLOT2_STASH.put(pos.immutable(), slot2Thermal);
                    slot2.remove(componentType());
                }
            }

            CompoundTag nbt = furnace.getPersistentData();
            int litTimeBeforeVanilla = data.get(0);
            nbt.putInt(NBT_LAST_LIT_TIME, litTimeBeforeVanilla);

            ItemStack fuelStack = furnace.getItem(1);
            if (!fuelStack.isEmpty() && fuelStack.getBurnTime(null) > 0) {
                FuelThermalDefinition fuelDef = FuelThermalReloadListener.resolveFuel(fuelStack);
                nbt.putFloat(NBT_CACHED_SLOT1_TEMP, fuelDef.temperatureDelta());
                nbt.putFloat(NBT_CACHED_SLOT1_SPEED, fuelDef.heatingSpeedMultiplier());

                ThermalStationProfile station = ThermalStationProfile.fromFurnace(furnace);
                float ambientTemp = PhAndCoThermalSystem.calculateAmbientTemperature(serverLevel, pos, false, false, false);
                if (!station.supportsFuelTemperature(ambientTemp + fuelDef.temperatureDelta()) && litTimeBeforeVanilla <= 1) {
                    data.set(2, 0);
                }
            }
        }
    }

    public static void onLevelTickPost(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;

        Set<BlockPos> tracked = ACTIVE_FURNACES_BY_DIMENSION.get(serverLevel.dimension().location());
        if (tracked == null || tracked.isEmpty()) return;

        Iterator<BlockPos> it = tracked.iterator();
        while (it.hasNext()) {
            BlockPos pos = it.next();
            if (!serverLevel.isLoaded(pos)) continue;

            BlockEntity be = serverLevel.getBlockEntity(pos);
            if (!(be instanceof AbstractFurnaceBlockEntity furnace)) {
                FURNACE_SLOT2_STASH.remove(pos);
                it.remove();
                continue;
            }

            tickThermalFurnaceServer(serverLevel, pos, furnace);
        }
    }


    private static void tickThermalFurnaceServer(ServerLevel level, BlockPos pos, AbstractFurnaceBlockEntity furnace) {
        ContainerData data = getFurnaceContainerData(furnace);
        if (data == null) return;

        // Restaura qualquer thermal_data que estava no Slot 2 antes do tick do Vanilla
        ItemThermalData stashedSlot2 = FURNACE_SLOT2_STASH.remove(pos);
        ItemStack slot2AfterVanilla = furnace.getItem(2);
        if (stashedSlot2 != null && !slot2AfterVanilla.isEmpty() && !slot2AfterVanilla.has(componentType())) {
            slot2AfterVanilla.set(componentType(), stashedSlot2);
        }

        ThermalStationProfile station = ThermalStationProfile.fromFurnace(furnace);
        float maxCap = station.maxSupportedTemp();

        CompoundTag nbt = furnace.getPersistentData();
        // 1. Temperatura ambiente dinâmica
        float ambientTemp = PhAndCoThermalSystem.calculateAmbientTemperature(level, pos, false, false, false);

        float currentTemp = nbt.contains(NBT_FURNACE_TEMP) ? nbt.getFloat(NBT_FURNACE_TEMP) : ambientTemp;
        float fuelDelta = nbt.contains(NBT_FURNACE_FUEL_DELTA) ? nbt.getFloat(NBT_FURNACE_FUEL_DELTA) : 0.0f;
        float speed = nbt.contains(NBT_FURNACE_SPEED) ? nbt.getFloat(NBT_FURNACE_SPEED) : 1.0f;
        int lastLitTime = nbt.getInt(NBT_LAST_LIT_TIME);

        nbt.putFloat(NBT_FURNACE_MAX_CAP, maxCap);

        int litTime = data.get(0);
        int vanillaCookingProgress = data.get(2);

        ItemStack inputStack = furnace.getItem(0);
        ItemStack fuelStack = furnace.getItem(1);

        // 2. Caso o Vanilla tenha acabado de consumir um combustível quente nativamente
        if (litTime > lastLitTime) {
            float consumedFuelDelta = nbt.contains(NBT_CACHED_SLOT1_TEMP) ? nbt.getFloat(NBT_CACHED_SLOT1_TEMP) : 750.0f;
            float consumedFuelSpeed = nbt.contains(NBT_CACHED_SLOT1_SPEED) ? nbt.getFloat(NBT_CACHED_SLOT1_SPEED) : 1.0f;

            if (station.supportsFuelTemperature(ambientTemp + consumedFuelDelta)) {
                fuelDelta = consumedFuelDelta;
                speed = consumedFuelSpeed;
            } else {
                data.set(0, 0);
                data.set(1, 0);
                data.set(2, 0);
                litTime = 0;
                fuelDelta = 0.0f;
            }
        }

        // 3. Partida manual da fornalha (para reaquecimento direto de metais ou congelamento quando o Vanilla não inicia sozinho)
        if (litTime <= 0 && !fuelStack.isEmpty() && !inputStack.isEmpty()) {
            FuelThermalDefinition fuelDef = FuelThermalReloadListener.resolveFuel(fuelStack);
            int burnTicks = fuelDef.customBurnTicks() > 0 ? fuelDef.customBurnTicks() : fuelStack.getBurnTime(null);

            if (burnTicks > 0 && fuelDef.temperatureDelta() != 0.0f) {
                float projectedTarget = Mth.clamp(ambientTemp + fuelDef.temperatureDelta(), station.minSupportedTemp(), maxCap);
                boolean wantsCold = fuelDef.temperatureDelta() < 0.0f && findFreezingRecipe(level, furnace, inputStack).isPresent();
                boolean wantsHot = fuelDef.temperatureDelta() > 0.0f && (
                        findVanillaFurnaceRecipeOutput(level, furnace, inputStack).isPresent()
                                || findHeatedCounterpart(level, inputStack).isPresent()
                                || isStackHeatedByOvergeared(inputStack)
                                || inputStack.is(OVG_TOOL_PARTS)
                                || inputStack.has(componentType())
                                || MaterialThermalReloadListener.findCustomDefinition(inputStack).isPresent()
                );

                if ((wantsCold || wantsHot) && station.supportsFuelTemperature(ambientTemp + fuelDef.temperatureDelta())) {
                    data.set(0, burnTicks);
                    data.set(1, burnTicks);
                    litTime = burnTicks;
                    fuelDelta = fuelDef.temperatureDelta();
                    speed = fuelDef.heatingSpeedMultiplier();

                    if (fuelStack.hasCraftingRemainingItem()) {
                        ItemStack remainder = fuelStack.getCraftingRemainingItem();
                        fuelStack.shrink(1);
                        if (fuelStack.isEmpty()) {
                            furnace.setItem(1, remainder);
                        }
                    } else {
                        fuelStack.shrink(1);
                    }

                    BlockState state = level.getBlockState(pos);
                    if (state.hasProperty(AbstractFurnaceBlock.LIT) && !state.getValue(AbstractFurnaceBlock.LIT)) {
                        if (fuelDelta >= 0.0f) {
                            level.setBlock(pos, state.setValue(AbstractFurnaceBlock.LIT, true), Block.UPDATE_ALL);
                        }
                    }
                    furnace.setChanged();
                } else if (vanillaCookingProgress > 0) {
                    data.set(2, 0);
                }
            }
        }

        boolean isLit = litTime > 0;
        if (!isLit) {
            if (fuelDelta < -0.01f) {
                nbt.putBoolean(NBT_LAST_FUEL_WAS_COLD, true);
            } else if (fuelDelta > 0.01f) {
                nbt.putBoolean(NBT_LAST_FUEL_WAS_COLD, false);
            }
            fuelDelta = 0.0f;
        } else if (Math.abs(fuelDelta) < 0.01f) {
            fuelDelta = nbt.contains(NBT_CACHED_SLOT1_TEMP) ? nbt.getFloat(NBT_CACHED_SLOT1_TEMP) : 750.0f;
            speed = nbt.contains(NBT_CACHED_SLOT1_SPEED) ? nbt.getFloat(NBT_CACHED_SLOT1_SPEED) : 1.0f;
        }

        // 4. SOMA COM A TEMPERATURA AMBIENTE (Limitada pela capacidade máxima estrutural da estação)
        float targetTemp = isLit
                ? Mth.clamp(ambientTemp + fuelDelta, station.minSupportedTemp(), maxCap)
                : ambientTemp;

        // 5. Passo bidirecional
        boolean movingTowardsActiveTarget = isLit && (
                (fuelDelta > 0 && currentTemp < targetTemp) ||
                        (fuelDelta < 0 && currentTemp > targetTemp)
        );
        float step = movingTowardsActiveTarget ? (2.0f * speed) : 0.45f;
        currentTemp = Mth.approach(currentTemp, targetTemp, step);

        boolean vanillaLit = isLit && fuelDelta > 0.0f;
        BlockState state = level.getBlockState(pos);

        if (state.hasProperty(AbstractFurnaceBlock.LIT) && state.getValue(AbstractFurnaceBlock.LIT) != vanillaLit) {
            level.setBlock(pos, state.setValue(AbstractFurnaceBlock.LIT, vanillaLit), Block.UPDATE_ALL);
        }

        boolean isFreezingMode = currentTemp < ambientTemp - 1.0f || fuelDelta < 0.0f;

        if (!inputStack.isEmpty()) {
            if (isFreezingMode) {
                nbt.putInt(NBT_FURNACE_REHEAT_PROGRESS, 0);
                if (vanillaCookingProgress > 0 && nbt.getInt(NBT_FREEZING_PROGRESS) == 0) {
                    data.set(2, 0);
                }

                Optional<RecipeHolder<FreezingRecipe>> freezeRecipeOpt = findFreezingRecipe(level, furnace, inputStack);
                if (freezeRecipeOpt.isPresent()) {
                    FreezingRecipe recipe = freezeRecipeOpt.get().value();
                    if (currentTemp <= recipe.getRequiredMaxTemp() && canFitRecipeOutput(furnace, recipe.getResultItem(level.registryAccess()))) {
                        int freezeProgress = nbt.getInt(NBT_FREEZING_PROGRESS) + 1;
                        int totalNeeded = recipe.getCookingTime();
                        data.set(3, totalNeeded);
                        data.set(2, freezeProgress);

                        if (freezeProgress >= totalNeeded) {
                            finishFreezingRecipe(level, furnace, inputStack, recipe);
                            nbt.putInt(NBT_FREEZING_PROGRESS, 0);
                            data.set(2, 0);
                        } else {
                            nbt.putInt(NBT_FREEZING_PROGRESS, freezeProgress);
                        }
                    } else {
                        data.set(2, nbt.getInt(NBT_FREEZING_PROGRESS));
                    }
                } else {
                    nbt.putInt(NBT_FREEZING_PROGRESS, 0);
                    data.set(2, 0);
                }
            } else {
                // MODO QUENTE
                nbt.putInt(NBT_FREEZING_PROGRESS, 0);
                Optional<ItemStack> vanillaRecipeOutput = findVanillaFurnaceRecipeOutputStack(level, furnace, inputStack);
                boolean hasMaterialDef = MaterialThermalReloadListener.hasExplicitOrKeywordMaterial(inputStack);
                MaterialThermalDefinition matDef = MaterialThermalReloadListener.resolveForStack(inputStack);
                float requiredMin = (!hasMaterialDef && vanillaRecipeOutput.isPresent())
                        ? 100.0f
                        : matDef.workingTemperature().min();

                if (currentTemp < requiredMin) {
                    if (vanillaCookingProgress > 0) {
                        data.set(2, 0);
                    }
                    nbt.putInt(NBT_FURNACE_REHEAT_PROGRESS, 0);
                } else if (vanillaRecipeOutput.isPresent()) {
                    // Se o item possui uma receita nativa válida do Vanilla para esta estação (Fornalha, Alto-Forno ou Defumador),
                    // deixamos exclusivamente o AbstractFurnaceBlockEntity.serverTick processar a receita!
                    // Como o thermal_data do Slot 2 é ocultado no Pre e restaurado no Post, o Vanilla nunca trava nem duplica itens!
                    nbt.putInt(NBT_FURNACE_REHEAT_PROGRESS, 0);
                } else {
                    // Apenas itens SEM receita nativa nesta estação (ex: reaquecimento de chapas, tool parts ou lingotes já prontos)
                    // usam o ciclo de reaquecimento térmico direto!
                    boolean isDirectReheatCandidate = inputStack.is(OVG_HEATED_METALS)
                            || inputStack.is(OVG_HOT_ITEMS)
                            || inputStack.is(OVG_TOOL_PARTS)
                            || inputStack.has(componentType())
                            || hasMaterialDef
                            || findHeatedCounterpart(level, inputStack).isPresent();

                    ItemThermalData itemData = inputStack.get(componentType());
                    float itemTemp = itemData != null ? itemData.temperature() : ambientTemp;

                    if (isDirectReheatCandidate && currentTemp > itemTemp + 2.0f) {
                        int reheatProgress = nbt.getInt(NBT_FURNACE_REHEAT_PROGRESS) + 1;
                        int totalNeeded = (furnace instanceof BlastFurnaceBlockEntity) ? 50 : 80;
                        data.set(3, totalNeeded);
                        data.set(2, reheatProgress);

                        if (!isLit) {
                            currentTemp = Math.max(ambientTemp, currentTemp - 0.35f);
                        }

                        if (reheatProgress >= totalNeeded) {
                            finishDirectFurnaceHeating(level, furnace, inputStack, currentTemp);
                            nbt.putInt(NBT_FURNACE_REHEAT_PROGRESS, 0);
                            data.set(2, 0);
                        } else {
                            nbt.putInt(NBT_FURNACE_REHEAT_PROGRESS, reheatProgress);
                        }
                    } else {
                        nbt.putInt(NBT_FURNACE_REHEAT_PROGRESS, 0);
                    }
                }
            }
        } else {
            nbt.putInt(NBT_FURNACE_REHEAT_PROGRESS, 0);
            nbt.putInt(NBT_FREEZING_PROGRESS, 0);
        }

        // 7. Salva estado no NBT
        nbt.putFloat(NBT_FURNACE_TEMP, currentTemp);
        nbt.putFloat(NBT_FURNACE_TARGET, targetTemp);
        nbt.putFloat(NBT_FURNACE_FUEL_DELTA, fuelDelta);
        nbt.putFloat(NBT_FURNACE_SPEED, speed);
        nbt.putInt(NBT_LAST_LIT_TIME, litTime);

        tickFurnaceSlotCoolingOrHeating(level, pos, furnace, 2, currentTemp, isLit);
        if (!isLit) {
            tickFurnaceSlotCoolingOrHeating(level, pos, furnace, 0, currentTemp, false);
        }

        // 8. Sincroniza o NBT com o cliente a cada 5 ticks
        if (level.getGameTime() % 5 == 0) {
            ClientboundBlockEntityDataPacket packet = ClientboundBlockEntityDataPacket.create(furnace, BlockEntity::saveWithoutMetadata);
            for (ServerPlayer player : level.players()) {
                if (player.blockPosition().distSqr(pos) <= 64.0 * 64.0) {
                    player.connection.send(packet);
                }
            }
        }
    }

    private static Optional<RecipeHolder<FreezingRecipe>> findFreezingRecipe(ServerLevel level, AbstractFurnaceBlockEntity furnace, ItemStack input) {
        if (input.isEmpty()) return Optional.empty();
        SingleRecipeInput singleInput = new SingleRecipeInput(input);
        return level.getRecipeManager().getRecipeFor(com.bruno.ph_and_co.recipe.ModRecipes.FREEZING_TYPE.get(), singleInput, level);
    }

    private static void finishFreezingRecipe(ServerLevel level, AbstractFurnaceBlockEntity furnace, ItemStack input, FreezingRecipe recipe) {
        ItemStack result = recipe.getResultItem(level.registryAccess()).copy();
        ItemStack currentOutput = furnace.getItem(2);

        if (currentOutput.isEmpty()) {
            furnace.setItem(2, result);
        } else if (ItemStack.isSameItemSameComponents(currentOutput, result)) {
            currentOutput.grow(result.getCount());
        }

        ItemStack remainder = input.hasCraftingRemainingItem() ? input.getCraftingRemainingItem() : ItemStack.EMPTY;
        input.shrink(1);
        if (input.isEmpty() && !remainder.isEmpty()) {
            furnace.setItem(0, remainder);
        }
        furnace.setChanged();
    }

    private static boolean canFitRecipeOutput(AbstractFurnaceBlockEntity furnace, ItemStack recipeResult) {
        if (recipeResult.isEmpty()) return false;
        ItemStack currentOutput = furnace.getItem(2);
        if (currentOutput.isEmpty()) return true;
        if (!ItemStack.isSameItem(currentOutput, recipeResult)) return false;
        int maxStack = Math.min(furnace.getMaxStackSize(), currentOutput.getMaxStackSize());
        return currentOutput.getCount() + recipeResult.getCount() <= maxStack;
    }

    private static void tickFurnaceSlotCoolingOrHeating(
            ServerLevel level,
            BlockPos pos,
            AbstractFurnaceBlockEntity furnace,
            int slotIndex,
            float furnaceTemp,
            boolean isLit
    ) {
        ItemStack stack = furnace.getItem(slotIndex);
        if (stack.isEmpty()) return;

        boolean isThermalItem = isStackHeatedByOvergeared(stack)
                || stack.is(OVG_TOOL_PARTS)
                || stack.has(componentType())
                || MaterialThermalReloadListener.findCustomDefinition(stack).isPresent();
        if (!isThermalItem) return;

        suppressOvergearedInternalTimers(stack, level.getGameTime());

        DataComponentType<ItemThermalData> type = componentType();
        ItemThermalData data = stack.get(type);

        if (data == null) {
            if (slotIndex == 2 && isStackHeatedByOvergeared(stack)) {
                applyTemperature(stack, Math.max(furnaceTemp, OVERGEARED_COOLING_THRESHOLD_CELSIUS + 10.0f));
            }
            return;
        }

        if (isLit && furnaceTemp >= data.temperature() - 0.5f) {
            if (Math.abs(furnaceTemp - data.temperature()) > 0.5f || data.gracePeriodTicks() < PERFECT_TEMP_GRACE_TICKS) {
                stack.set(type, data.withTemperatureAndGrace(furnaceTemp, PERFECT_TEMP_GRACE_TICKS));
            }
            return;
        }

        if ((level.getGameTime() + pos.asLong()) % THERMAL_UPDATE_INTERVAL_TICKS != 0) {
            return;
        }

        int remainingGrace = Math.max(0, data.gracePeriodTicks() - THERMAL_UPDATE_INTERVAL_TICKS);
        float nextTemp = stepTemperature(data, furnaceTemp, 1.0f, 1.0f, false);

        if (nextTemp <= data.transitionThreshold() && !isMoltenBucketStack(stack) && (isStackHeatedByOvergeared(stack) || stack.is(OVG_TOOL_PARTS))) {
            Optional<Item> cooledItemOpt = findCooledCounterpart(level, stack);
            Item targetItem = cooledItemOpt.orElse(stack.getItem());
            ItemThermalData remainingData = Math.abs(nextTemp - DEFAULT_AMBIENT_CELSIUS) <= 1.5f
                    ? null
                    : data.withTemperatureAndGrace(nextTemp, 0);
            ItemStack cooledStack = buildCleanStackPreservingGameplayComponents(stack, targetItem, remainingData);
            furnace.setItem(slotIndex, cooledStack);
            furnace.setChanged();
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.3f);
            return;
        }

        if (!isStackHeatedByOvergeared(stack)
                && Math.abs(nextTemp - DEFAULT_AMBIENT_CELSIUS) <= 1.5f && remainingGrace == 0) {
            furnace.setItem(slotIndex, buildCleanStackPreservingGameplayComponents(stack, stack.getItem(), null));
            furnace.setChanged();
            return;
        }

        stack.set(type, data.withTemperatureAndGrace(nextTemp, remainingGrace));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Optional<ItemStack> findVanillaFurnaceRecipeOutputStack(ServerLevel level, AbstractFurnaceBlockEntity furnace, ItemStack inputStack) {
        RecipeType recipeType = (furnace instanceof BlastFurnaceBlockEntity)
                ? RecipeType.BLASTING
                : (furnace instanceof SmokerBlockEntity ? RecipeType.SMOKING : RecipeType.SMELTING);

        SingleRecipeInput singleInput = new SingleRecipeInput(inputStack);
        Optional<RecipeHolder<Recipe<SingleRecipeInput>>> holderOpt =
                level.getRecipeManager().getRecipeFor(recipeType, singleInput, level);

        if (holderOpt.isPresent()) {
            ItemStack result = holderOpt.get().value().getResultItem(level.registryAccess());
            if (!result.isEmpty()) {
                return Optional.of(result.copy());
            }
        }
        return Optional.empty();
    }

    private static Optional<Item> findVanillaFurnaceRecipeOutput(ServerLevel level, AbstractFurnaceBlockEntity furnace, ItemStack inputStack) {
        return findVanillaFurnaceRecipeOutputStack(level, furnace, inputStack).map(ItemStack::getItem);
    }

    private static void finishDirectFurnaceHeating(
            ServerLevel level,
            AbstractFurnaceBlockEntity furnace,
            ItemStack inputStack,
            float furnaceTemp
    ) {
        ItemStack outputSlot = furnace.getItem(2);

        Optional<ItemStack> recipeOutOpt = findVanillaFurnaceRecipeOutputStack(level, furnace, inputStack);
        int outCount = recipeOutOpt.map(ItemStack::getCount).orElse(1);
        Item targetItem = findHeatedCounterpart(level, inputStack)
                .or(() -> recipeOutOpt.map(ItemStack::getItem))
                .orElse(inputStack.getItem());

        ItemStack heatedOne = buildCleanStackPreservingGameplayComponents(inputStack, targetItem, null);
        heatedOne.setCount(outCount);
        applyTemperature(heatedOne, furnaceTemp);

        if (outputSlot.isEmpty()) {
            furnace.setItem(2, heatedOne);
            inputStack.shrink(1);
        } else if (ItemStack.isSameItem(outputSlot, heatedOne) && outputSlot.getCount() + outCount <= outputSlot.getMaxStackSize()) {
            outputSlot.grow(outCount);
            applyTemperature(outputSlot, furnaceTemp);
            inputStack.shrink(1);
        } else if (inputStack.getCount() == 1 && outCount == 1) {
            furnace.setItem(0, heatedOne);
        }
        furnace.setChanged();
    }

    // ============================================================================================
    // 9. TERMODINÂMICA NO MUNDO E INSPEÇÃO DA BIGORNA
    // ============================================================================================

    public static float calculateAmbientTemperature(Level level, BlockPos pos, boolean inWater, boolean inPowderSnow, boolean inLava) {
        if (inLava) return 1200.0f;
        if (inPowderSnow) return POWDER_SNOW_TARGET_CELSIUS;
        if (inWater) return DEFAULT_WATER_CELSIUS;

        Optional<ThermalStationProfile> blockStation = detectWorldBlockStation(level, pos);
        if (blockStation.isPresent()) return blockStation.get().maxSupportedTemp();

        Biome biome = level.getBiome(pos).value();
        float ambient = (biome.getBaseTemperature() - 0.15f) * 30.0f;

        if (level.dimension() == Level.NETHER) ambient = 85.0f;
        else if (level.dimension() == Level.END) ambient = -15.0f;

        if (level instanceof ServerLevel serverLevel
                && HeavyTankBlockEntity.isInsideActiveHeaterCore(serverLevel, pos.getX() + 0.5, pos.getZ() + 0.5)) {
            ambient = Math.max(ambient, 25.0f);
        }

        return ambient;
    }

    public static Optional<ThermalStationProfile> detectWorldBlockStation(Level level, BlockPos pos) {
        BlockPos[] checkPositions = new BlockPos[]{pos, pos.below()};
        for (BlockPos checkPos : checkPositions) {
            BlockState state = level.getBlockState(checkPos);
            if (state.is(Blocks.SOUL_CAMPFIRE) && (!state.hasProperty(CampfireBlock.LIT) || state.getValue(CampfireBlock.LIT))) {
                return Optional.of(ThermalStationProfile.SOUL_CAMPFIRE);
            }
            if (state.is(Blocks.CAMPFIRE) && (!state.hasProperty(CampfireBlock.LIT) || state.getValue(CampfireBlock.LIT))) {
                return Optional.of(ThermalStationProfile.CAMPFIRE);
            }
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (blockId.getNamespace().equals("create") && blockId.getPath().contains("blaze_burner")) {
                for (Property<?> prop : state.getProperties()) {
                    if (prop.getName().equals("blaze") || prop.getName().equals("heat_level")) {
                        String val = String.valueOf(state.getValue(prop)).toLowerCase(Locale.ROOT);
                        if (val.contains("seething") || val.contains("superheated")) {
                            return Optional.of(ThermalStationProfile.CREATE_BLAZE_SEETHING);
                        }
                        if (val.contains("kindled") || val.contains("fading") || val.contains("heated")) {
                            return Optional.of(ThermalStationProfile.CREATE_BLAZE_KINDLED);
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    public static float stepTemperature(ItemThermalData data, float ambientTemp, float environmentFactor, float deltaSeconds, boolean inWater) {
        if (data.isInGracePeriod() && !inWater) {
            return data.temperature();
        }

        float current = data.temperature();
        if (Math.abs(current - ambientTemp) < 0.25f) return ambientTemp;

        float k = data.thermalConductivity() * environmentFactor;
        float exponentialTarget = ambientTemp + (current - ambientTemp) * (float) Math.exp(-k * deltaSeconds);
        float step = 3.0f * environmentFactor * deltaSeconds;

        if (current > ambientTemp) {
            float next = Math.max(ambientTemp, current - step);
            return Math.max(ambientTemp, Math.min(current, Math.max(next, exponentialTarget)));
        } else if (current < ambientTemp) {
            float next = Math.min(ambientTemp, current + step);
            return Math.min(ambientTemp, Math.max(current, Math.min(next, exponentialTarget)));
        }
        return ambientTemp;
    }

    public static List<ItemStack> extractStacksFromBlockEntity(Level level, BlockPos pos) {
        List<ItemStack> found = new ArrayList<>();
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return found;

        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler != null) {
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack s = handler.getStackInSlot(i);
                if (!s.isEmpty()) found.add(s);
            }
            if (!found.isEmpty()) return found;
        }

        if (be instanceof Container container) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack s = container.getItem(i);
                if (!s.isEmpty()) found.add(s);
            }
            if (!found.isEmpty()) return found;
        }

        Class<?> clazz = be.getClass();
        while (clazz != null && clazz != BlockEntity.class && clazz != Object.class) {
            for (Field field : clazz.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    Object val = field.get(be);
                    if (val instanceof IItemHandler ih) {
                        for (int i = 0; i < ih.getSlots(); i++) {
                            ItemStack s = ih.getStackInSlot(i);
                            if (!s.isEmpty()) found.add(s);
                        }
                    } else if (val instanceof NonNullList<?> list) {
                        for (Object elem : list) {
                            if (elem instanceof ItemStack s && !s.isEmpty()) found.add(s);
                        }
                    }
                } catch (Throwable ignored) {}
            }
            clazz = clazz.getSuperclass();
        }
        return found;
    }

    // ============================================================================================
    // 10. LISTENERS DE GAMEPLAY
    // ============================================================================================

    private static final Map<UUID, Map<Integer, ItemStack>> PLAYER_PRE_TICK_HEATED_SNAPSHOT = new ConcurrentHashMap<>();
    private static final Map<UUID, ItemStack> CARRIED_PRE_TICK_SNAPSHOT = new ConcurrentHashMap<>();
    private static final Map<Integer, ItemStack> ENTITY_PRE_TICK_HEATED_SNAPSHOT = new ConcurrentHashMap<>();
    private static final Map<UUID, DataComponentPatch> FURNACE_INPUT_PATCH_CACHE = new ConcurrentHashMap<>();

    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new MaterialThermalReloadListener());
        event.addListener(new FuelThermalReloadListener());
    }

    public static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        Level level = player.level();
        if (level.isClientSide()) return;

        long gameTime = level.getGameTime();
        Inventory inv = player.getInventory();
        Map<Integer, ItemStack> slotSnapshots = new HashMap<>();

        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;

            Optional<ItemThermalData> optData = getOrInitializeThermalData(stack, player);
            if (optData.isPresent()) {
                suppressOvergearedInternalTimers(stack, gameTime);
                if (isStackHeatedByOvergeared(stack) && optData.get().temperature() > optData.get().transitionThreshold()) {
                    slotSnapshots.put(i, stack.copy());
                }
            }
        }

        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty()) {
            Optional<ItemThermalData> optCarried = getOrInitializeThermalData(carried, player);
            if (optCarried.isPresent()) {
                suppressOvergearedInternalTimers(carried, gameTime);
                if (isStackHeatedByOvergeared(carried) && optCarried.get().temperature() > optCarried.get().transitionThreshold()) {
                    CARRIED_PRE_TICK_SNAPSHOT.put(player.getUUID(), carried.copy());
                }
            }
        }

        boolean isFurnaceMenu = menu instanceof AbstractFurnaceMenu;

        for (int s = 0; s < menu.slots.size(); s++) {
            Slot slot = menu.slots.get(s);
            if (slot.container == inv) continue;
            ItemStack slotStack = slot.getItem();

            if (isFurnaceMenu) {
                if (s == 0) {
                    if (!slotStack.isEmpty() && !slotStack.getComponentsPatch().isEmpty()) {
                        FURNACE_INPUT_PATCH_CACHE.put(player.getUUID(), slotStack.getComponentsPatch());
                    } else {
                        FURNACE_INPUT_PATCH_CACHE.remove(player.getUUID());
                    }
                }
                continue;
            }

            if (slotStack.isEmpty()) continue;

            Optional<ItemThermalData> optSlot = getOrInitializeThermalData(slotStack, player);
            if (optSlot.isPresent()) {
                if (!slotStack.is(OVG_TOOL_PARTS)) {
                    PLAYER_LAST_ANVIL_THERMAL.put(player.getUUID(), optSlot.get());
                }
                suppressOvergearedInternalTimers(slotStack, gameTime);
                if (isStackHeatedByOvergeared(slotStack) && optSlot.get().temperature() > optSlot.get().transitionThreshold()) {
                    slotSnapshots.put(1000 + s, slotStack.copy());
                }
            }
        }

        if (!slotSnapshots.isEmpty()) PLAYER_PRE_TICK_HEATED_SNAPSHOT.put(player.getUUID(), slotSnapshots);
        else PLAYER_PRE_TICK_HEATED_SNAPSHOT.remove(player.getUUID());
    }

    public static void onFurnaceFuelBurnTime(FurnaceFuelBurnTimeEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        if (event.getBurnTime() == 0) {
            Optional<FuelThermalDefinition> custom = FuelThermalReloadListener.findCustomFuel(stack);
            if (custom.isPresent() && custom.get().customBurnTicks() > 0) {
                event.setBurnTime(custom.get().customBurnTicks());
                return;
            }

            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
            if (path.contains("blue_ice") || path.contains("cocytus")) { event.setBurnTime(1600); return; }
            if (path.contains("packed_ice") || path.contains("cryo")) { event.setBurnTime(800); return; }
            if (path.contains("powder_snow")) { event.setBurnTime(600); return; }
            if (path.equals("ice")) { event.setBurnTime(400); return; }
            if (path.equals("snow_block")) { event.setBurnTime(200); return; }
            if (path.equals("snowball")) { event.setBurnTime(100); return; }
            if (path.equals("breeze_rod")) { event.setBurnTime(1200); return; }
        }
    }

    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        Level level = player.level();
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) return;

        Inventory inv = player.getInventory();
        Map<Integer, ItemStack> snapshots = PLAYER_PRE_TICK_HEATED_SNAPSHOT.remove(player.getUUID());

        if (snapshots != null) {
            for (Map.Entry<Integer, ItemStack> entry : snapshots.entrySet()) {
                int idx = entry.getKey();
                ItemStack before = entry.getValue();
                if (idx < 1000) {
                    ItemStack after = inv.getItem(idx);
                    if (!after.isEmpty() && !after.is(before.getItem())) {
                        Optional<Item> cooledCounterpart = findCooledCounterpart(serverLevel, before);
                        if (cooledCounterpart.isPresent() && after.is(cooledCounterpart.get())) {
                            inv.setItem(idx, before);
                        }
                    }
                } else {
                    int menuSlotIdx = idx - 1000;
                    if (menuSlotIdx < player.containerMenu.slots.size()) {
                        Slot slot = player.containerMenu.slots.get(menuSlotIdx);
                        ItemStack after = slot.getItem();
                        if (!after.isEmpty() && !after.is(before.getItem())) {
                            Optional<Item> cooledCounterpart = findCooledCounterpart(serverLevel, before);
                            if (cooledCounterpart.isPresent() && after.is(cooledCounterpart.get())) {
                                slot.set(before);
                            } else if (after.is(OVG_TOOL_PARTS) && !after.has(componentType())) {
                                ItemThermalData parentThermal = before.get(componentType());
                                if (parentThermal != null) {
                                    MaterialThermalDefinition partDef = MaterialThermalReloadListener.resolveForStack(after);
                                    after.set(componentType(), new ItemThermalData(
                                            parentThermal.temperature(),
                                            partDef.workingTemperature().min(),
                                            partDef.workingTemperature().max(),
                                            partDef.transitionTemperature(),
                                            partDef.thermalConductivity(),
                                            parentThermal.gracePeriodTicks()
                                    ));
                                }
                            }
                        }
                    }
                }
            }
        }

        ItemStack carriedBefore = CARRIED_PRE_TICK_SNAPSHOT.remove(player.getUUID());
        if (carriedBefore != null) {
            ItemStack carriedAfter = player.containerMenu.getCarried();
            if (!carriedAfter.isEmpty() && !carriedAfter.is(carriedBefore.getItem())) {
                Optional<Item> cooledCounterpart = findCooledCounterpart(serverLevel, carriedBefore);
                if (cooledCounterpart.isPresent() && carriedAfter.is(cooledCounterpart.get())) {
                    player.containerMenu.setCarried(carriedBefore);
                }
            }
        }

        boolean inWater = player.isInWaterRainOrBubble();
        int interval = inWater ? WATER_UPDATE_INTERVAL_TICKS : THERMAL_UPDATE_INTERVAL_TICKS;
        if ((level.getGameTime() + player.getId()) % interval != 0) return;

        tickPlayerAndOpenContainerStacks(serverLevel, player, interval / 20.0f, interval);
    }

    private static void tickPlayerAndOpenContainerStacks(ServerLevel level, Player player, float deltaSeconds, int ticksPassed) {
        Inventory inv = player.getInventory();
        boolean inWater = player.isInWaterRainOrBubble();
        float ambient = calculateAmbientTemperature(level, player.blockPosition(), inWater, player.isInPowderSnow, player.isInLava());
        float envFactor = inWater ? 8.0f : 1.0f;
        boolean hasTongs = hasTongsEquipped(player);
        boolean hasCryoProtection = hasCryoProtection(player);

        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack stack = inv.getItem(slot);
            if (stack.isEmpty()) continue;
            ItemStack updated = processSingleStackThermalStep(level, player, stack, ambient, envFactor, deltaSeconds, ticksPassed, inWater, hasTongs, hasCryoProtection);
            if (updated != stack) inv.setItem(slot, updated);
        }

        AbstractContainerMenu menu = player.containerMenu;
        if (!(menu instanceof AbstractFurnaceMenu)) {
            ItemStack carried = menu.getCarried();
            if (!carried.isEmpty()) {
                ItemStack updatedCarried = processSingleStackThermalStep(level, player, carried, ambient, envFactor, deltaSeconds, ticksPassed, inWater, hasTongs, hasCryoProtection);
                if (updatedCarried != carried) menu.setCarried(updatedCarried);
            }

            for (Slot slot : menu.slots) {
                if (slot.container == inv) continue;
                ItemStack slotStack = slot.getItem();
                if (slotStack.isEmpty()) continue;
                ItemStack updatedSlot = processSingleStackThermalStep(level, player, slotStack, ambient, envFactor, deltaSeconds, ticksPassed, inWater, true, true);
                if (updatedSlot != slotStack) slot.set(updatedSlot);
            }
        }
    }

    private static ItemStack processSingleStackThermalStep(
            ServerLevel level,
            Player player,
            ItemStack stack,
            float ambient,
            float envFactor,
            float deltaSeconds,
            int ticksPassed,
            boolean inWater,
            boolean hasTongs,
            boolean hasCryoProtection
    ) {
        Optional<ItemThermalData> optData = getOrInitializeThermalData(stack, player);
        if (optData.isEmpty()) return stack;

        DataComponentType<ItemThermalData> type = componentType();
        ItemThermalData data = optData.get();

        // Baldes de metal/vidro fundido mantêm a temperatura intrínseca do líquido dentro do balde
        if (isMoltenBucketStack(stack)) {
            if (data.temperature() >= BURN_DAMAGE_THRESHOLD_CELSIUS && !hasTongs && !player.isCreative()) {
                player.hurt(level.damageSources().hotFloor(), 1.0f + (data.temperature() - BURN_DAMAGE_THRESHOLD_CELSIUS) / 500.0f);
            }
            return stack;
        }

        if (inWater && data.temperature() >= 50.0f) {
            if (data.temperature() >= 250.0f) {
                PhAndCoTemperSystem.processQuenching(stack, data.temperature(), PhAndCoTemperSystem.MEDIUM_WATER, level, player.blockPosition());
            }
            Optional<Item> cooledItemOpt = findCooledCounterpart(level, stack);
            Item targetItem = cooledItemOpt.orElse(stack.getItem());
            level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5f, 1.2f);
            return buildCleanStackPreservingGameplayComponents(stack, targetItem, null);
        }

        int remainingGrace = inWater ? 0 : Math.max(0, data.gracePeriodTicks() - ticksPassed);
        float nextTemp = stepTemperature(data, ambient, envFactor, deltaSeconds, inWater);

        if (nextTemp >= BURN_DAMAGE_THRESHOLD_CELSIUS && !hasTongs && !player.isCreative()) {
            player.hurt(level.damageSources().hotFloor(), 1.0f + (nextTemp - BURN_DAMAGE_THRESHOLD_CELSIUS) / 500.0f);
        } else if (nextTemp <= FROSTBITE_DAMAGE_THRESHOLD_CELSIUS && !hasCryoProtection && !player.isCreative()) {
            player.setTicksFrozen(Math.min(player.getTicksRequiredToFreeze() + 40, player.getTicksFrozen() + 30));
            player.hurt(level.damageSources().freeze(), 1.0f + Math.abs(nextTemp - FROSTBITE_DAMAGE_THRESHOLD_CELSIUS) / 100.0f);
        }

        if (nextTemp <= data.transitionThreshold() && data.minWorkingTemp() > 0.0f) {
            Optional<Item> cooledItemOpt = findCooledCounterpart(level, stack);
            Item targetItem = cooledItemOpt.orElse(stack.getItem());
            ItemStack cooledStack = buildCleanStackPreservingGameplayComponents(stack, targetItem, null);
            level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.35f, 1.4f);
            return cooledStack;
        }

        if (Math.abs(nextTemp - ambient) <= 3.0f && remainingGrace == 0) {
            return buildCleanStackPreservingGameplayComponents(stack, stack.getItem(), null);
        }

        stack.set(type, data.withTemperatureAndGrace(nextTemp, remainingGrace));
        return stack;
    }

    public static void onEntityTickPre(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ItemEntity itemEntity)) return;
        Level level = itemEntity.level();
        if (level.isClientSide()) return;

        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) return;

        Optional<ItemThermalData> optData = getOrInitializeThermalData(stack);
        if (optData.isPresent()) {
            suppressOvergearedInternalTimers(stack, level.getGameTime());
            if (isStackHeatedByOvergeared(stack) && optData.get().temperature() > optData.get().transitionThreshold()) {
                ENTITY_PRE_TICK_HEATED_SNAPSHOT.put(itemEntity.getId(), stack.copy());
            }
        }
    }

    public static void onEntityTickPost(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity itemEntity)) return;
        Level level = itemEntity.level();
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) return;

        ItemStack snapshot = ENTITY_PRE_TICK_HEATED_SNAPSHOT.remove(itemEntity.getId());
        if (snapshot != null) {
            ItemStack current = itemEntity.getItem();
            if (!current.isEmpty() && !current.is(snapshot.getItem())) {
                Optional<Item> cooledOpt = findCooledCounterpart(serverLevel, snapshot);
                if (cooledOpt.isPresent() && current.is(cooledOpt.get())) {
                    itemEntity.setItem(snapshot);
                }
            }
        }

        BlockPos pos = itemEntity.blockPosition();
        BlockState stateAtPos = serverLevel.getBlockState(pos);
        boolean inWater = itemEntity.isInWaterOrBubble()
                || stateAtPos.is(Blocks.WATER_CAULDRON)
                || stateAtPos.is(ModBlocks.OIL_CAULDRON.get())
                || stateAtPos.is(ModBlocks.BRINE_CAULDRON.get());
        int interval = inWater ? WATER_UPDATE_INTERVAL_TICKS : THERMAL_UPDATE_INTERVAL_TICKS;

        if ((serverLevel.getGameTime() + itemEntity.getId()) % interval != 0) return;

        tickWorldItemEntity(serverLevel, itemEntity, inWater, stateAtPos, interval / 20.0f, interval);
    }

    private static void tickWorldItemEntity(ServerLevel level, ItemEntity itemEntity, boolean inWater, BlockState stateAtPos, float deltaSeconds, int ticksPassed) {
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty() || isMoltenBucketStack(stack)) return;

        BlockPos pos = itemEntity.blockPosition();
        boolean inPowderSnow = itemEntity.isInPowderSnow || stateAtPos.is(Blocks.POWDER_SNOW_CAULDRON);
        boolean inLava = itemEntity.isInLava() || stateAtPos.is(Blocks.LAVA_CAULDRON);

        Optional<ThermalStationProfile> worldStation = detectWorldBlockStation(level, pos);
        Optional<ItemThermalData> optData = getOrInitializeThermalData(stack);

        if (worldStation.isPresent() && optData.isEmpty()) {
            Optional<Item> heatedCounterpart = findHeatedCounterpart(level, stack);
            if (heatedCounterpart.isPresent() || PhAndCoTemperSystem.TemperProfileReloadListener.findForStack(stack).isPresent()) {
                applyTemperature(stack, DEFAULT_AMBIENT_CELSIUS);
                optData = Optional.ofNullable(stack.get(componentType()));
            }
        }

        if (optData.isEmpty()) return;

        DataComponentType<ItemThermalData> type = componentType();
        ItemThermalData data = optData.get();

        // 1. SE FOI DROPADO EM MEIO DE TÊMPERA
        Optional<String> quenchMedium = PhAndCoTemperSystem.detectWorldQuenchMedium(level, pos, itemEntity, stateAtPos);
        if (quenchMedium.isPresent() && !quenchMedium.get().equals(PhAndCoTemperSystem.MEDIUM_FORCED_AIR)) {
            if (data.temperature() >= 250.0f) {
                PhAndCoTemperSystem.processQuenching(stack, data.temperature(), quenchMedium.get(), level, pos);
            }

            Optional<Item> cooledItemOpt = findCooledCounterpart(level, stack);
            Item targetItem = cooledItemOpt.orElse(stack.getItem());

            ItemStack cleanStack = buildCleanStackPreservingGameplayComponents(stack, targetItem, null);
            itemEntity.setItem(cleanStack);

            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 1.2f);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, itemEntity.getX(), itemEntity.getY() + 0.2, itemEntity.getZ(), 8, 0.1, 0.1, 0.1, 0.02);

            if (stateAtPos.is(Blocks.WATER_CAULDRON) || stateAtPos.is(ModBlocks.OIL_CAULDRON.get()) || stateAtPos.is(ModBlocks.BRINE_CAULDRON.get())) {
                LayeredCauldronBlock.lowerFillLevel(stateAtPos, level, pos);
            }
            return;
        }

        if (quenchMedium.isPresent() && PhAndCoTemperSystem.MEDIUM_FORCED_AIR.equals(quenchMedium.get()) && (data.temperature() >= 250.0f)) {
            PhAndCoTemperSystem.processQuenching(stack, data.temperature(), PhAndCoTemperSystem.MEDIUM_FORCED_AIR, level, pos);
        }

        float ambient = calculateAmbientTemperature(level, pos, false, inPowderSnow, inLava);
        float envFactor = inPowderSnow ? 10.0f : (worldStation.isPresent() ? 4.0f : (quenchMedium.isPresent() ? 6.0f : 1.25f));
        int remainingGrace = Math.max(0, data.gracePeriodTicks() - ticksPassed);

        float nextTemp = stepTemperature(data, ambient, envFactor, deltaSeconds, false);

        if (worldStation.isEmpty() && !inLava && nextTemp <= data.transitionThreshold() && data.minWorkingTemp() > 0.0f) {
            Optional<Item> cooledItemOpt = findCooledCounterpart(level, stack);
            Item targetItem = cooledItemOpt.orElse(stack.getItem());

            ItemStack cleanStack = buildCleanStackPreservingGameplayComponents(stack, targetItem, null);
            itemEntity.setItem(cleanStack);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.2f);
            return;
        }

        if (nextTemp > data.transitionThreshold() && !stack.is(OVG_HEATED_METALS)) {
            if (level.isClientSide() || itemEntity.isRemoved()) return;

            Optional<Item> heatedItemOpt = findHeatedCounterpart(level, stack);
            if (heatedItemOpt.isPresent() && heatedItemOpt.get() != stack.getItem()) {
                ItemStack reheated = buildCleanStackPreservingGameplayComponents(
                        stack,
                        heatedItemOpt.get(),
                        data.withTemperatureAndGrace(nextTemp, PERFECT_TEMP_GRACE_TICKS)
                );

                itemEntity.setItem(reheated);
                level.playSound(null, itemEntity.blockPosition(), SoundEvents.FIRE_EXTINGUISH,
                        SoundSource.BLOCKS, 0.5F, 1.0F);
                return;
            }
        }

        if (worldStation.isEmpty() && Math.abs(nextTemp - ambient) <= 3.0f && remainingGrace == 0)
            itemEntity.setItem(buildCleanStackPreservingGameplayComponents(stack, stack.getItem(), null));
        else {
            ItemStack updated = stack.copy();
            updated.set(type, data.withTemperatureAndGrace(nextTemp, remainingGrace));
            itemEntity.setItem(updated);
        }
    }

    public static void onItemSmelted(PlayerEvent.ItemSmeltedEvent event) {
        ItemStack smelted = event.getSmelting();
        if (smelted.isEmpty()) return;

        Player player = event.getEntity();
        DataComponentPatch cachedPatch = FURNACE_INPUT_PATCH_CACHE.remove(player.getUUID());
        if (cachedPatch != null && !cachedPatch.isEmpty()) {
            smelted.applyComponents(cachedPatch);
        }

        if (smelted.has(componentType())) {
            return;
        }

        BlockPos furnacePos = LAST_INTERACTED_FURNACE.get(player.getUUID());
        if (furnacePos != null && player.level().getBlockEntity(furnacePos) instanceof AbstractFurnaceBlockEntity furnace) {
            float furnaceTemp = furnace.getPersistentData().getFloat(NBT_FURNACE_TEMP);
            if (furnaceTemp > DEFAULT_AMBIENT_CELSIUS && (isStackHeatedByOvergeared(smelted) || MaterialThermalReloadListener.hasExplicitOrKeywordMaterial(smelted))) {
                applyTemperature(smelted, furnaceTemp);
            }
        }
    }

    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        ItemStack crafted = event.getCrafting();
        if (crafted.isEmpty()) return;

        Container matrix = event.getInventory();

        // 1. Transfere a Têmpera da peça (lâmina/cabeça) para a ferramenta montada
        PhAndCoTemperSystem.transferTemperOnCraft(matrix, crafted);

        boolean isPart = crafted.is(OVG_TOOL_PARTS)
                || isStackHeatedByOvergeared(crafted)
                || BuiltInRegistries.ITEM.getKey(crafted.getItem()).getPath().contains("head")
                || BuiltInRegistries.ITEM.getKey(crafted.getItem()).getPath().contains("blade");

        if (!isPart) return;

        ItemThermalData hottestData = null;
        for (int i = 0; i < matrix.getContainerSize(); i++) {
            ItemStack ingredient = matrix.getItem(i);
            if (ingredient.isEmpty()) continue;

            Optional<ItemThermalData> dataOpt = getOrInitializeThermalData(ingredient, event.getEntity());
            if (dataOpt.isPresent()) {
                ItemThermalData current = dataOpt.get();
                if (hottestData == null || current.temperature() > hottestData.temperature()) {
                    hottestData = current;
                }
            }
        }

        if (hottestData != null) {
            MaterialThermalDefinition partDef = MaterialThermalReloadListener.resolveForStack(crafted);
            crafted.set(componentType(), new ItemThermalData(
                    hottestData.temperature(),
                    partDef.workingTemperature().min(),
                    partDef.workingTemperature().max(),
                    partDef.transitionTemperature(),
                    partDef.thermalConductivity(),
                    PERFECT_TEMP_GRACE_TICKS
            ));
        }
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        Player player = event.getEntity();

        if (tryHandleManualQuench(level, player, event.getHand(), pos)) {
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
            event.setCanceled(true);
            return;
        }

        if (event.getFace() != null) {
            BlockPos adjacentFluidPos = pos.relative(event.getFace());
            if (!level.getFluidState(adjacentFluidPos).isEmpty() && tryHandleManualQuench(level, player, event.getHand(), adjacentFluidPos)) {
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
                event.setCanceled(true);
                return;
            }
        }

        if (level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace) {
            LAST_INTERACTED_FURNACE.put(player.getUUID(), pos.immutable());
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                trackFurnacePos(serverLevel, pos);
                if (player instanceof ServerPlayer sp) {
                    sp.connection.send(ClientboundBlockEntityDataPacket.create(furnace, BlockEntity::saveWithoutMetadata));
                }
            }
            return;
        }

        checkAndBlockAnvilInteraction(level, pos, player, event.getItemStack(), event);
    }

    public static void onLeftClickSmithingAnvil(PlayerInteractEvent.LeftClickBlock event) {
        checkAndBlockAnvilInteraction(event.getLevel(), event.getPos(), event.getEntity(), event.getItemStack(), event);
    }

    private static void checkAndBlockAnvilInteraction(
            Level level,
            BlockPos pos,
            Player player,
            ItemStack heldStack,
            PlayerInteractEvent event
    ) {
        BlockState state = level.getBlockState(pos);
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        boolean isAnvil = state.is(OVG_SMITHING_ANVILS)
                || (blockId.getNamespace().equals("overgeared") && blockId.getPath().contains("anvil"));
        if (!isAnvil) return;

        Optional<ItemThermalData> heldDataOpt = getOrInitializeThermalData(heldStack, player);
        if (heldDataOpt.isPresent()) {
            if (!heldDataOpt.get().isWithinWorkingRange()) {
                cancelWithThermalWarning(level, player, heldDataOpt.get(), event);
                return;
            }
            ANVIL_THERMAL_CACHE.put(pos.immutable(), heldDataOpt.get());
            PLAYER_LAST_ANVIL_THERMAL.put(player.getUUID(), heldDataOpt.get());
        }

        List<ItemStack> anvilStacks = extractStacksFromBlockEntity(level, pos);
        for (ItemStack insideStack : anvilStacks) {
            if (insideStack.isEmpty()) continue;

            if (!level.isClientSide()) {
                suppressOvergearedInternalTimers(insideStack, level.getGameTime());
            }

            if (insideStack.is(OVG_TOOL_PARTS) && !insideStack.has(componentType())) {
                ItemThermalData cachedAnvilThermal = ANVIL_THERMAL_CACHE.get(pos);
                if (cachedAnvilThermal == null) {
                    cachedAnvilThermal = PLAYER_LAST_ANVIL_THERMAL.get(player.getUUID());
                }
                if (cachedAnvilThermal != null) {
                    MaterialThermalDefinition partDef = MaterialThermalReloadListener.resolveForStack(insideStack);
                    insideStack.set(componentType(), new ItemThermalData(
                            cachedAnvilThermal.temperature(),
                            partDef.workingTemperature().min(),
                            partDef.workingTemperature().max(),
                            partDef.transitionTemperature(),
                            partDef.thermalConductivity(),
                            cachedAnvilThermal.gracePeriodTicks()
                    ));
                }
            }

            Optional<ItemThermalData> insideDataOpt = getOrInitializeThermalData(insideStack, player);
            if (insideDataOpt.isPresent()) {
                if (!insideStack.is(OVG_TOOL_PARTS)) {
                    ANVIL_THERMAL_CACHE.put(pos.immutable(), insideDataOpt.get());
                    PLAYER_LAST_ANVIL_THERMAL.put(player.getUUID(), insideDataOpt.get());
                }
                if (!insideDataOpt.get().isWithinWorkingRange()) {
                    boolean holdingHammer = heldStack.is(OVG_SMITHING_HAMMERS)
                            || BuiltInRegistries.ITEM.getKey(heldStack.getItem()).getPath().contains("hammer");
                    if (holdingHammer || player.isShiftKeyDown()) {
                        cancelWithThermalWarning(level, player, insideDataOpt.get(), event);
                        return;
                    }
                }
            }
        }
    }

    private static void cancelWithThermalWarning(Level level, Player player, ItemThermalData data, PlayerInteractEvent event) {
        if (!level.isClientSide()) {
            String reason = data.temperature() < data.minWorkingTemp()
                    ? String.format(Locale.ROOT, "Material frio demais para forjar (%.0f °C / Mín: %.0f °C)", data.temperature(), data.minWorkingTemp())
                    : String.format(Locale.ROOT, "Material quente demais para forjar (%.0f °C / Máx: %.0f °C)", data.temperature(), data.maxWorkingTemp());
            player.displayClientMessage(Component.literal(reason).withStyle(ChatFormatting.RED), true);
        }
        if (event instanceof PlayerInteractEvent.RightClickBlock rightClick) {
            rightClick.setCancellationResult(InteractionResult.FAIL);
            rightClick.setCanceled(true);
        } else if (event instanceof ICancellableEvent cancellable) {
            cancellable.setCanceled(true);
        }
    }

    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        ItemThermalData data = stack.get(componentType());
        if (data != null) {
            int rgb = getColdSweatTemperatureColor(data.temperature());
            event.getToolTip().add(
                    Component.literal(String.format(Locale.ROOT, "%.0f °C", data.temperature()))
                            .withStyle(Style.EMPTY.withColor(rgb))
            );
            return;
        }

        if (isStackHeatedByOvergeared(stack)) {
            MaterialThermalDefinition def = MaterialThermalReloadListener.resolveForStack(stack);
            float temp = def.workingTemperature().min();
            int rgb = getColdSweatTemperatureColor(temp);
            event.getToolTip().add(
                    Component.literal(String.format(Locale.ROOT, "%.0f °C", temp))
                            .withStyle(Style.EMPTY.withColor(rgb))
            );
            return;
        }

        if (stack.getBurnTime(null) > 0 || FuelThermalReloadListener.findCustomFuel(stack).isPresent() || FuelThermalReloadListener.isCryoFuelFallback(stack)) {
            FuelThermalDefinition fuelDef = FuelThermalReloadListener.resolveFuel(stack);
            int rgb = getColdSweatTemperatureColor(fuelDef.temperatureDelta());
            if (fuelDef.temperatureDelta() > 0) {
                event.getToolTip().add(
                        Component.literal(String.format(Locale.ROOT, "burn at %.0f °C", fuelDef.temperatureDelta()))
                                .withStyle(Style.EMPTY.withColor(rgb))
                );
            }
            if (fuelDef.temperatureDelta() < 0) {
                event.getToolTip().add(
                        Component.literal(String.format(Locale.ROOT, "freeze at %.0f °C", fuelDef.temperatureDelta()))
                                .withStyle(Style.EMPTY.withColor(rgb))
                );
            }
        }
    }

    private static boolean hasTongsEquipped(Player player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND).is(OVG_TONGS)
                || player.getItemInHand(InteractionHand.OFF_HAND).is(OVG_TONGS);
    }

    private static boolean hasCryoProtection(Player player) {
        return hasTongsEquipped(player)
                || player.getItemInHand(InteractionHand.MAIN_HAND).is(PHCO_CRYO_INSULATED_TOOLS)
                || player.getItemInHand(InteractionHand.OFF_HAND).is(PHCO_CRYO_INSULATED_TOOLS);
    }
}
