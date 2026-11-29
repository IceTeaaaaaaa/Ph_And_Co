package com.bruno.ph_and_co.thermal;

import com.bruno.ph_and_co.PhAndCoMod;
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
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * PH&CO (Phleguethon & Cocytus) - Sistema Termodinâmico de Itens (NeoForge 1.21.1 / Java 21)
 *
 * Correções e Recursos:
 * 1. Correção do Unbound ResourceKey (ph_and_co:thermal_data):
 *    - Auto-registro garantido no barramento MOD (@EventBusSubscriber Bus.MOD) + guarda `isBound()`,
 *      evitando NullPointerException mesmo se `PhAndCoThermalSystem.register(modEventBus)` não for chamado
 *      ou se eventos dispararem antes da vinculação.
 * 2. Tooltip Minimalista (Estilo Cold Sweat):
 *    - Mostra exclusivamente a temperatura do item (ex: `1120 °C` ou `-160 °C`) com interpolação
 *      suave de cor RGB de acordo com a faixa térmica.
 * 3. Temperatura de Trabalho Data-Driven via JSON (`data/<namespace>/ph_and_co/thermal_materials/*.json`):
 *    - Permite definir faixa de temperatura de trabalho (`min_working_temp` e `max_working_temp`),
 *      funcionando tanto para materiais que exigem calor (ex: Aço: +800 °C a +1600 °C) quanto para
 *      materiais criogênicos que exigem frio extremo (ex: Cocytus: -273.15 °C a -110 °C).
 *
 * Exemplo de JSON (`data/ph_and_co/ph_and_co/thermal_materials/steel.json`):
 * {
 *   "items": ["overgeared:heated_steel_ingot", "overgeared:heated_crude_steel"],
 *   "tags": ["c:ingots/steel"],
 *   "initial_temperature": 1350.0,
 *   "working_temperature": {
 *     "min": 800.0,
 *     "max": 1650.0
 *   },
 *   "transition_temperature": 80.0,
 *   "thermal_conductivity": 0.028
 * }
 *
 * Exemplo Criogênico (`data/ph_and_co/ph_and_co/thermal_materials/cocytus_alloy.json`):
 * {
 *   "items": ["ph_and_co:cocytus_ingot"],
 *   "initial_temperature": -180.0,
 *   "working_temperature": {
 *     "min": -273.15,
 *     "max": -110.0
 *   },
 *   "transition_temperature": -20.0,
 *   "thermal_conductivity": 0.030
 * }
 */
public final class PhAndCoThermalSystem {

    private PhAndCoThermalSystem() {}

    // ============================================================================================
    // 1. CONSTANTES FÍSICAS E TAGS
    // ============================================================================================

    public static final float ABSOLUTE_ZERO_CELSIUS = -273.15f;
    public static final float DEFAULT_AMBIENT_CELSIUS = 22.0f;
    public static final float OVERGEARED_COOLING_THRESHOLD_CELSIUS = 80.0f;
    public static final float BURN_DAMAGE_THRESHOLD_CELSIUS = 65.0f;
    public static final float FROSTBITE_DAMAGE_THRESHOLD_CELSIUS = -45.0f;

    /** Atualiza a cada 20 ticks (1s) para evitar animação repetida de re-equipar na mão */
    public static final int THERMAL_UPDATE_INTERVAL_TICKS = 20;

    public static final TagKey<Item> OVG_HEATED_METALS = ItemTags.create(
            ResourceLocation.fromNamespaceAndPath("overgeared", "heated_metals"));
    public static final TagKey<Item> OVG_HOT_ITEMS = ItemTags.create(
            ResourceLocation.fromNamespaceAndPath("overgeared", "hot_items"));
    public static final TagKey<Item> OVG_TONGS = ItemTags.create(
            ResourceLocation.fromNamespaceAndPath("overgeared", "tongs"));
    public static final TagKey<Block> OVG_SMITHING_ANVILS = BlockTags.create(
            ResourceLocation.fromNamespaceAndPath("overgeared", "smithing_anvil"));

    public static final ResourceLocation OVG_COOLING_RECIPE_ID =
            ResourceLocation.fromNamespaceAndPath("overgeared", "cooling");

    public static final TagKey<Item> PHCO_CRYO_INSULATED_TOOLS = ItemTags.create(
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "cryo_insulated_tools"));

    // ============================================================================================
    // 2. DATA COMPONENT & REGISTRO SEGURO (Previne Unbound ResourceKey NPE)
    // ============================================================================================

    /**
     * Estado térmico armazenado no ItemStack.
     *
     * @param temperature         Temperatura atual em °C (suporta de -273.15 °C a +3000+ °C).
     * @param minWorkingTemp      Limite inferior da faixa de trabalho na bigorna/máquina (ex: 800 °C p/ aço, -273.15 °C p/ Cocytus).
     * @param maxWorkingTemp      Limite superior da faixa de trabalho (ex: 1600 °C p/ aço, -110 °C p/ Cocytus).
     * @param transitionThreshold Temperatura em que ocorre mudança de estado (`overgeared:cooling` ao esfriar <= 80 °C, ou degelo >= -20 °C).
     * @param thermalConductivity Coeficiente k de troca térmica com o ambiente.
     */
    public record ItemThermalData(
            float temperature,
            float minWorkingTemp,
            float maxWorkingTemp,
            float transitionThreshold,
            float thermalConductivity
    ) {
        public static final Codec<ItemThermalData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.fieldOf("temperature").forGetter(ItemThermalData::temperature),
                Codec.FLOAT.optionalFieldOf("min_working_temp", 450.0f).forGetter(ItemThermalData::minWorkingTemp),
                Codec.FLOAT.optionalFieldOf("max_working_temp", 3500.0f).forGetter(ItemThermalData::maxWorkingTemp),
                Codec.FLOAT.optionalFieldOf("transition_threshold", OVERGEARED_COOLING_THRESHOLD_CELSIUS).forGetter(ItemThermalData::transitionThreshold),
                Codec.FLOAT.optionalFieldOf("thermal_conductivity", 0.035f).forGetter(ItemThermalData::thermalConductivity)
        ).apply(instance, ItemThermalData::new));

        public static final StreamCodec<ByteBuf, ItemThermalData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, ItemThermalData::temperature,
                ByteBufCodecs.FLOAT, ItemThermalData::minWorkingTemp,
                ByteBufCodecs.FLOAT, ItemThermalData::maxWorkingTemp,
                ByteBufCodecs.FLOAT, ItemThermalData::transitionThreshold,
                ByteBufCodecs.FLOAT, ItemThermalData::thermalConductivity,
                ItemThermalData::new
        );

        public ItemThermalData {
            temperature = Math.max(ABSOLUTE_ZERO_CELSIUS, temperature);
            minWorkingTemp = Math.max(ABSOLUTE_ZERO_CELSIUS, minWorkingTemp);
            maxWorkingTemp = Math.max(minWorkingTemp, maxWorkingTemp);
            thermalConductivity = Mth.clamp(thermalConductivity, 0.001f, 1.0f);
        }

        public ItemThermalData withTemperature(float newTemp) {
            return new ItemThermalData(
                    Math.max(ABSOLUTE_ZERO_CELSIUS, newTemp),
                    this.minWorkingTemp,
                    this.maxWorkingTemp,
                    this.transitionThreshold,
                    this.thermalConductivity
            );
        }

        /**
         * Verifica se o item está dentro da janela de temperatura de trabalho [minWorkingTemp, maxWorkingTemp],
         * funcionando tanto para materiais quentes quanto para materiais criogênicos.
         */
        public boolean isWithinWorkingRange() {
            return this.temperature >= this.minWorkingTemp && this.temperature <= this.maxWorkingTemp;
        }
    }

    public static final ResourceLocation THERMAL_DATA_ID =
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "thermal_data");

    private static final DataComponentType<ItemThermalData> DIRECT_COMPONENT_TYPE =
            DataComponentType.<ItemThermalData>builder()
                    .persistent(ItemThermalData.CODEC)
                    .networkSynchronized(ItemThermalData.STREAM_CODEC)
                    .cacheEncoding()
                    .build();

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PhAndCoMod.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemThermalData>> THERMAL_DATA =
            DATA_COMPONENTS.register("thermal_data", () -> DIRECT_COMPONENT_TYPE);

    private static final AtomicBoolean BUS_REGISTERED = new AtomicBoolean(false);

    /**
     * Pode ser chamado opcionalmente no construtor de PhAndCoMod.
     * Caso não seja chamado, o ModBusEvents abaixo registra automaticamente no evento RegisterEvent.
     */
    public static void register(IEventBus modEventBus) {
        if (BUS_REGISTERED.compareAndSet(false, true)) {
            DATA_COMPONENTS.register(modEventBus);
        }
    }

    /**
     * Retorna o DataComponentType com segurança, sem lançar NullPointerException ("Trying to access unbound value")
     * mesmo que `THERMAL_DATA` seja consultado antes ou sem o `DeferredRegister` tradicional.
     */
    public static DataComponentType<ItemThermalData> componentType() {
        return THERMAL_DATA.isBound() ? THERMAL_DATA.get() : DIRECT_COMPONENT_TYPE;
    }

    @EventBusSubscriber(modid = PhAndCoMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent
        public static void onRegister(RegisterEvent event) {
            if (event.getRegistryKey().equals(Registries.DATA_COMPONENT_TYPE) && !THERMAL_DATA.isBound()) {
                if (!BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(THERMAL_DATA_ID)) {
                    event.register(Registries.DATA_COMPONENT_TYPE, THERMAL_DATA_ID, () -> DIRECT_COMPONENT_TYPE);
                }
            }
        }
    }

    // ============================================================================================
    // 3. PERFIS DE FONTES TÉRMICAS (Diferentes formas de aquecer ou congelar)
    // ============================================================================================

    public enum HeatSourceProfile {
        COCYTUS_ABYSSAL_CRYO("cocytus_abyssal_cryo", -240.0f),
        COCYTUS_LIQUID_CRYO("cocytus_liquid_cryo", -160.0f),
        POWDER_SNOW_FREEZE("powder_snow", -35.0f),
        AMBIENT("ambient", DEFAULT_AMBIENT_CELSIUS),
        CAMPFIRE("campfire", 420.0f),
        CREATE_FAN_SMOKING("create_fan_smoking", 550.0f),
        SOUL_CAMPFIRE("soul_campfire", 620.0f),
        FURNACE_SMELTING("furnace_smelting", 850.0f),
        CREATE_FAN_BLASTING("create_fan_blasting", 980.0f),
        OVG_BRICK_ALLOY_FURNACE("ovg_brick_alloy", 1120.0f),
        CREATE_BLAZE_KINDLED("create_blaze_kindled", 1250.0f),
        BLAST_FURNACE("blast_furnace", 1380.0f),
        OVG_NETHER_ALLOY_FURNACE("ovg_nether_alloy", 1680.0f),
        CREATE_BLAZE_SEETHING("create_blaze_seething", 1950.0f),
        PHLEGUETHON_MAGMA_CORE("phleguethon_core", 2450.0f);

        private final String id;
        private final float targetTemperature;

        HeatSourceProfile(String id, float targetTemperature) {
            this.id = id;
            this.targetTemperature = targetTemperature;
        }

        public String id() { return id; }
        public float targetTemperature() { return targetTemperature; }
    }

    // ============================================================================================
    // 4. SISTEMA JSON DATA-DRIVEN PARA TEMPERATURA DE TRABALHO DE CADA MATERIAL
    //    Caminho: data/<namespace>/ph_and_co/thermal_materials/*.json
    // ============================================================================================

    public record WorkingTemperatureRange(float min, float max) {
        public static final Codec<WorkingTemperatureRange> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.FLOAT.optionalFieldOf("min", 450.0f).forGetter(WorkingTemperatureRange::min),
                Codec.FLOAT.optionalFieldOf("max", 3500.0f).forGetter(WorkingTemperatureRange::max)
        ).apply(inst, WorkingTemperatureRange::new));
    }

    /**
     * Definição JSON de propriedades térmicas de um material (quente ou frio/criogênico).
     */
    public record MaterialThermalDefinition(
            List<ResourceLocation> items,
            List<ResourceLocation> tags,
            float initialTemperature,
            WorkingTemperatureRange workingTemperature,
            float transitionTemperature,
            float thermalConductivity
    ) {
        public static final Codec<MaterialThermalDefinition> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ResourceLocation.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(MaterialThermalDefinition::items),
                ResourceLocation.CODEC.listOf().optionalFieldOf("tags", List.of()).forGetter(MaterialThermalDefinition::tags),
                Codec.FLOAT.optionalFieldOf("initial_temperature", 1000.0f).forGetter(MaterialThermalDefinition::initialTemperature),
                WorkingTemperatureRange.CODEC.optionalFieldOf("working_temperature", new WorkingTemperatureRange(550.0f, 3500.0f))
                        .forGetter(MaterialThermalDefinition::workingTemperature),
                Codec.FLOAT.optionalFieldOf("transition_temperature", OVERGEARED_COOLING_THRESHOLD_CELSIUS)
                        .forGetter(MaterialThermalDefinition::transitionTemperature),
                Codec.FLOAT.optionalFieldOf("thermal_conductivity", 0.035f).forGetter(MaterialThermalDefinition::thermalConductivity)
        ).apply(inst, MaterialThermalDefinition::new));

        public boolean matches(ItemStack stack) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (items.contains(itemId)) {
                return true;
            }
            for (ResourceLocation tagId : tags) {
                if (stack.is(ItemTags.create(tagId))) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * Gerenciador de recarregamento de JSONs em `data/<namespace>/ph_and_co/thermal_materials/*.json`.
     */
    public static final class MaterialThermalReloadListener extends SimpleJsonResourceReloadListener {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        private static final Map<ResourceLocation, MaterialThermalDefinition> LOADED_DEFINITIONS = new ConcurrentHashMap<>();

        // Presets de fallback caso nenhum JSON específico bata com o item
        private static final MaterialThermalDefinition FALLBACK_COPPER = new MaterialThermalDefinition(
                List.of(), List.of(), 850.0f, new WorkingTemperatureRange(400.0f, 1080.0f), 80.0f, 0.055f);
        private static final MaterialThermalDefinition FALLBACK_GOLD = new MaterialThermalDefinition(
                List.of(), List.of(), 900.0f, new WorkingTemperatureRange(420.0f, 1060.0f), 80.0f, 0.050f);
        private static final MaterialThermalDefinition FALLBACK_IRON = new MaterialThermalDefinition(
                List.of(), List.of(), 1100.0f, new WorkingTemperatureRange(650.0f, 1530.0f), 80.0f, 0.035f);
        private static final MaterialThermalDefinition FALLBACK_STEEL = new MaterialThermalDefinition(
                List.of(), List.of(), 1350.0f, new WorkingTemperatureRange(800.0f, 1700.0f), 80.0f, 0.028f);
        private static final MaterialThermalDefinition FALLBACK_NETHERITE = new MaterialThermalDefinition(
                List.of(), List.of(), 1680.0f, new WorkingTemperatureRange(1150.0f, 2800.0f), 100.0f, 0.018f);
        private static final MaterialThermalDefinition FALLBACK_CRYO = new MaterialThermalDefinition(
                List.of(), List.of(), -160.0f, new WorkingTemperatureRange(-273.15f, -100.0f), -20.0f, 0.030f);
        private static final MaterialThermalDefinition FALLBACK_DEFAULT = new MaterialThermalDefinition(
                List.of(), List.of(), 1000.0f, new WorkingTemperatureRange(550.0f, 3000.0f), 80.0f, 0.035f);

        public MaterialThermalReloadListener() {
            super(GSON, "ph_and_co/thermal_materials");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> objectMap, ResourceManager resourceManager, ProfilerFiller profiler) {
            LOADED_DEFINITIONS.clear();
            objectMap.forEach((id, json) ->
                    MaterialThermalDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                            .resultOrPartial(err -> {})
                            .ifPresent(def -> LOADED_DEFINITIONS.put(id, def))
            );
        }

        public static Optional<MaterialThermalDefinition> findCustomDefinition(ItemStack stack) {
            for (MaterialThermalDefinition def : LOADED_DEFINITIONS.values()) {
                if (def.matches(stack)) {
                    return Optional.of(def);
                }
            }
            return Optional.empty();
        }

        public static MaterialThermalDefinition resolveForStack(ItemStack stack) {
            Optional<MaterialThermalDefinition> fromJson = findCustomDefinition(stack);
            if (fromJson.isPresent()) {
                return fromJson.get();
            }

            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String path = itemId.getPath().toLowerCase(Locale.ROOT);
            if (path.contains("cocytus") || path.contains("cryo") || path.contains("frost")) return FALLBACK_CRYO;
            if (path.contains("copper") || path.contains("bronze")) return FALLBACK_COPPER;
            if (path.contains("netherite") || path.contains("nether")) return FALLBACK_NETHERITE;
            if (path.contains("steel")) return FALLBACK_STEEL;
            if (path.contains("gold") || path.contains("electrum")) return FALLBACK_GOLD;
            if (path.contains("iron") || path.contains("wrought")) return FALLBACK_IRON;
            return FALLBACK_DEFAULT;
        }
    }

    // ============================================================================================
    // 5. GRADIENTE DE COR ESTILO COLD SWEAT (Interpolação RGB contínua)
    // ============================================================================================

    /**
     * Interpola suavemente a cor do texto da temperatura em função do valor em °C,
     * exatamente no estilo de mods como Cold Sweat.
     */
    public static int getColdSweatTemperatureColor(float tempC) {
        if (tempC <= -180.0f) {
            return 0x5E60CE; // Azul-violeta abissal (Cocytus profundo)
        } else if (tempC < -50.0f) {
            float t = (tempC - (-180.0f)) / 130.0f;
            return lerpRgb(0x5E60CE, 0x00B4D8, t); // Violeta -> Ciano criogênico
        } else if (tempC < 0.0f) {
            float t = (tempC - (-50.0f)) / 50.0f;
            return lerpRgb(0x00B4D8, 0x90E0EF, t); // Ciano -> Azul gelo claro
        } else if (tempC <= 40.0f) {
            float t = tempC / 40.0f;
            return lerpRgb(0x90E0EF, 0xAAAAAA, t); // Azul claro -> Cinza neutro ambiente
        } else if (tempC <= 250.0f) {
            float t = (tempC - 40.0f) / 210.0f;
            return lerpRgb(0xAAAAAA, 0xE9C46A, t); // Cinza -> Amarelo morno
        } else if (tempC <= 750.0f) {
            float t = (tempC - 250.0f) / 500.0f;
            return lerpRgb(0xE9C46A, 0xE76F51, t); // Amarelo -> Laranja avermelhado (Rubro)
        } else if (tempC <= 1350.0f) {
            float t = (tempC - 750.0f) / 600.0f;
            return lerpRgb(0xE76F51, 0xFF9F1C, t); // Rubro -> Laranja incandescente de forja
        } else if (tempC <= 1900.0f) {
            float t = (tempC - 1350.0f) / 550.0f;
            return lerpRgb(0xFF9F1C, 0xFFF3B0, t); // Laranja -> Branco-amarelado incandescente
        } else {
            return 0xFFFFFF; // Branco puro / Plasma
        }
    }

    private static int lerpRgb(int colorA, int colorB, float t) {
        t = Mth.clamp(t, 0.0f, 1.0f);
        int r = Mth.lerpInt(t, FastColor.ARGB32.red(colorA), FastColor.ARGB32.red(colorB));
        int g = Mth.lerpInt(t, FastColor.ARGB32.green(colorA), FastColor.ARGB32.green(colorB));
        int b = Mth.lerpInt(t, FastColor.ARGB32.blue(colorA), FastColor.ARGB32.blue(colorB));
        return FastColor.ARGB32.color(0, r, g, b);
    }

    // ============================================================================================
    // 6. API PÚBLICA DE APLICAÇÃO E PASSO TÉRMICO
    // ============================================================================================

    public static void applyHeatSource(ItemStack stack, HeatSourceProfile source) {
        applyTemperature(stack, source.targetTemperature());
    }

    public static void applyTemperature(ItemStack stack, float targetTempCelsius) {
        if (stack.isEmpty()) return;
        MaterialThermalDefinition def = MaterialThermalReloadListener.resolveForStack(stack);
        DataComponentType<ItemThermalData> type = componentType();
        ItemThermalData existing = stack.get(type);

        float clampedTemp = Math.max(ABSOLUTE_ZERO_CELSIUS, targetTempCelsius);
        if (existing != null) {
            stack.set(type, existing.withTemperature(clampedTemp));
        } else {
            stack.set(type, new ItemThermalData(
                    clampedTemp,
                    def.workingTemperature().min(),
                    def.workingTemperature().max(),
                    def.transitionTemperature(),
                    def.thermalConductivity()
            ));
        }
    }

    /**
     * Obtém ou inicializa os dados térmicos para itens `overgeared:heated_metals`, `overgeared:hot_items`
     * ou materiais configurados via JSON com temperatura inicial fora da ambiente.
     */
    public static Optional<ItemThermalData> getOrInitializeThermalData(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        DataComponentType<ItemThermalData> type = componentType();
        ItemThermalData data = stack.get(type);
        if (data != null) {
            return Optional.of(data);
        }

        Optional<MaterialThermalDefinition> customDef = MaterialThermalReloadListener.findCustomDefinition(stack);
        if (stack.is(OVG_HEATED_METALS) || stack.is(OVG_HOT_ITEMS) || customDef.isPresent()) {
            MaterialThermalDefinition def = customDef.orElseGet(() -> MaterialThermalReloadListener.resolveForStack(stack));
            // Só auto-inicializa se for um heated_metal do Overgeared ou se o JSON definir estado criogênico/quente explícito
            if (stack.is(OVG_HEATED_METALS) || stack.is(OVG_HOT_ITEMS) || def.initialTemperature() < 0.0f) {
                ItemThermalData initialized = new ItemThermalData(
                        def.initialTemperature(),
                        def.workingTemperature().min(),
                        def.workingTemperature().max(),
                        def.transitionTemperature(),
                        def.thermalConductivity()
                );
                stack.set(type, initialized);
                return Optional.of(initialized);
            }
        }
        return Optional.empty();
    }

    public static float calculateAmbientTemperature(Level level, BlockPos pos, boolean inWater, boolean inPowderSnow, boolean inLava) {
        if (inLava) return 1200.0f;
        if (inPowderSnow) return HeatSourceProfile.POWDER_SNOW_FREEZE.targetTemperature();

        Biome biome = level.getBiome(pos).value();
        float ambient = (biome.getBaseTemperature() - 0.15f) * 30.0f;

        if (level.dimension() == Level.NETHER) {
            ambient = 85.0f;
        } else if (level.dimension() == Level.END) {
            ambient = -15.0f;
        }

        if (inWater) {
            return Math.min(ambient, 12.0f);
        }
        return ambient;
    }

    public static float stepTemperature(ItemThermalData data, float ambientTemp, float environmentFactor, float deltaSeconds) {
        float current = data.temperature();
        float diff = current - ambientTemp;
        if (Math.abs(diff) < 0.25f) {
            return ambientTemp;
        }

        float k = data.thermalConductivity() * environmentFactor;
        float exponentialTarget = ambientTemp + diff * (float) Math.exp(-k * deltaSeconds);
        float minLinearStep = 1.5f * environmentFactor * deltaSeconds;

        if (diff > 0) {
            return Math.max(ambientTemp, Math.min(exponentialTarget, current - minLinearStep));
        } else {
            return Math.min(ambientTemp, Math.max(exponentialTarget, current + minLinearStep));
        }
    }

    // ============================================================================================
    // 7. INTEGRAÇÃO COM RECEITAS `overgeared:cooling`
    // ============================================================================================

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional<ItemStack> tryResolveOvergearedCoolingOutput(ServerLevel level, ItemStack stack) {
        RecipeManager recipeManager = level.getRecipeManager();
        HolderLookup.Provider registries = level.registryAccess();

        Optional<RecipeType<?>> coolingTypeOpt = BuiltInRegistries.RECIPE_TYPE.getOptional(OVG_COOLING_RECIPE_ID);
        if (coolingTypeOpt.isEmpty()) {
            return Optional.empty();
        }

        RecipeType recipeType = coolingTypeOpt.get();
        SingleRecipeInput singleInput = new SingleRecipeInput(stack);

        List<RecipeHolder<?>> allCoolingRecipes = recipeManager.getAllRecipesFor(recipeType);
        for (RecipeHolder<?> holder : allCoolingRecipes) {
            var recipe = holder.value();
            boolean matches = false;
            try {
                matches = ((Recipe<RecipeInput>) recipe).matches(singleInput, level);
            } catch (ClassCastException ignored) {
                if (!recipe.getIngredients().isEmpty() && recipe.getIngredients().getFirst().test(stack)) {
                    matches = true;
                }
            }

            if (matches) {
                ItemStack resultPrototype = recipe.getResultItem(registries);
                if (!resultPrototype.isEmpty()) {
                    ItemStack transformed = resultPrototype.copyWithCount(stack.getCount());
                    transformed.applyComponents(stack.getComponentsPatch());
                    return Optional.of(transformed);
                }
            }
        }
        return Optional.empty();
    }

    // ============================================================================================
    // 8. EVENT HANDLERS (Barramento GAME)
    // ============================================================================================

    @EventBusSubscriber(modid = PhAndCoMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
    public static final class ForgeEventHandlers {

        private ForgeEventHandlers() {}

        @SubscribeEvent
        public static void onAddReloadListeners(AddReloadListenerEvent event) {
            event.addListener(new MaterialThermalReloadListener());
        }

        @SubscribeEvent
        public static void onEntityTickPost(EntityTickEvent.Post event) {
            Entity entity = event.getEntity();
            Level level = entity.level();
            if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
                return;
            }

            if ((level.getGameTime() + entity.getId()) % THERMAL_UPDATE_INTERVAL_TICKS != 0) {
                return;
            }

            if (entity instanceof Player player) {
                tickPlayerInventory(serverLevel, player);
            } else if (entity instanceof ItemEntity itemEntity) {
                tickWorldItemEntity(serverLevel, itemEntity);
            }
        }

        private static void tickPlayerInventory(ServerLevel level, Player player) {
            Inventory inv = player.getInventory();
            DataComponentType<ItemThermalData> type = componentType();
            float ambient = calculateAmbientTemperature(
                    level,
                    player.blockPosition(),
                    player.isInWaterRainOrBubble(),
                    player.isInPowderSnow,
                    player.isInLava()
            );
            float envFactor = player.isInWaterRainOrBubble() ? 4.5f : 1.0f;
            boolean hasTongs = hasTongsEquipped(player);
            boolean hasCryoProtection = hasCryoProtection(player);

            for (int slot = 0; slot < inv.getContainerSize(); slot++) {
                ItemStack stack = inv.getItem(slot);
                if (stack.isEmpty()) continue;

                Optional<ItemThermalData> optData = getOrInitializeThermalData(stack);
                if (optData.isEmpty()) continue;

                ItemThermalData data = optData.get();
                float prevTemp = data.temperature();
                float nextTemp = stepTemperature(data, ambient, envFactor, 1.0f);

                if (nextTemp >= BURN_DAMAGE_THRESHOLD_CELSIUS && !hasTongs && !player.isCreative()) {
                    player.hurt(level.damageSources().hotFloor(), 1.0f + (nextTemp - BURN_DAMAGE_THRESHOLD_CELSIUS) / 500.0f);
                } else if (nextTemp <= FROSTBITE_DAMAGE_THRESHOLD_CELSIUS && !hasCryoProtection && !player.isCreative()) {
                    player.setTicksFrozen(Math.min(player.getTicksRequiredToFreeze() + 40, player.getTicksFrozen() + 30));
                    player.hurt(level.damageSources().freeze(), 1.0f + Math.abs(nextTemp - FROSTBITE_DAMAGE_THRESHOLD_CELSIUS) / 100.0f);
                }

                // Verifica transição de estado (resfriamento <= transitionThreshold ou degelo criogênico >= transitionThreshold)
                boolean crossedHotCooling = prevTemp >= data.transitionThreshold() && nextTemp <= data.transitionThreshold() && stack.is(OVG_HEATED_METALS);
                boolean crossedColdThawing = prevTemp < 0.0f && data.transitionThreshold() < 0.0f && nextTemp >= data.transitionThreshold();

                if (crossedHotCooling || crossedColdThawing || (nextTemp <= data.transitionThreshold() && stack.is(OVG_HEATED_METALS))) {
                    Optional<ItemStack> cooledOpt = tryResolveOvergearedCoolingOutput(level, stack);
                    if (cooledOpt.isPresent()) {
                        ItemStack cooledStack = cooledOpt.get();
                        if (Math.abs(nextTemp - ambient) <= 1.5f) {
                            cooledStack.remove(type);
                        } else {
                            cooledStack.set(type, data.withTemperature(nextTemp));
                        }
                        inv.setItem(slot, cooledStack);
                        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.35f, 1.4f);
                        continue;
                    }
                }

                if (!stack.is(OVG_HEATED_METALS) && !stack.is(OVG_HOT_ITEMS) && Math.abs(nextTemp - ambient) <= 1.5f) {
                    stack.remove(type);
                } else {
                    stack.set(type, data.withTemperature(nextTemp));
                }
            }
        }

        private static void tickWorldItemEntity(ServerLevel level, ItemEntity itemEntity) {
            ItemStack stack = itemEntity.getItem();
            if (stack.isEmpty()) return;

            Optional<ItemThermalData> optData = getOrInitializeThermalData(stack);
            if (optData.isEmpty()) return;

            DataComponentType<ItemThermalData> type = componentType();
            BlockPos pos = itemEntity.blockPosition();
            BlockState stateAtPos = level.getBlockState(pos);
            boolean inWater = itemEntity.isInWaterOrBubble() || stateAtPos.is(Blocks.WATER_CAULDRON);
            boolean inPowderSnow = itemEntity.isInPowderSnow || stateAtPos.is(Blocks.POWDER_SNOW_CAULDRON);
            boolean inLava = itemEntity.isInLava() || stateAtPos.is(Blocks.LAVA_CAULDRON);

            float ambient = calculateAmbientTemperature(level, pos, inWater, inPowderSnow, inLava);
            float envFactor = inWater ? 12.0f : (inPowderSnow ? 10.0f : 1.25f);

            ItemThermalData data = optData.get();
            float nextTemp = stepTemperature(data, ambient, envFactor, 1.0f);

            if (nextTemp <= data.transitionThreshold() && stack.is(OVG_HEATED_METALS)) {
                Optional<ItemStack> cooledOpt = tryResolveOvergearedCoolingOutput(level, stack);
                if (cooledOpt.isPresent()) {
                    ItemStack cooledStack = cooledOpt.get();
                    if (Math.abs(nextTemp - ambient) <= 1.5f) {
                        cooledStack.remove(type);
                    } else {
                        cooledStack.set(type, data.withTemperature(nextTemp));
                    }
                    itemEntity.setItem(cooledStack);
                    level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.2f);

                    if (stateAtPos.is(Blocks.WATER_CAULDRON)) {
                        LayeredCauldronBlock.lowerFillLevel(stateAtPos, level, pos);
                    }
                    return;
                }
            }

            ItemStack updated = stack.copy();
            if (!updated.is(OVG_HEATED_METALS) && !updated.is(OVG_HOT_ITEMS) && Math.abs(nextTemp - ambient) <= 1.5f) {
                updated.remove(type);
            } else {
                updated.set(type, data.withTemperature(nextTemp));
            }
            itemEntity.setItem(updated);
        }

        @SubscribeEvent
        public static void onItemSmelted(PlayerEvent.ItemSmeltedEvent event) {
            ItemStack smelted = event.getSmelting();
            if (smelted.isEmpty()) return;

            if (smelted.is(OVG_HEATED_METALS) || smelted.is(OVG_HOT_ITEMS)
                    || MaterialThermalReloadListener.findCustomDefinition(smelted).isPresent()) {
                HeatSourceProfile source = inferHeatSourceFromContext(event.getEntity());
                applyHeatSource(smelted, source);
            }
        }

        private static HeatSourceProfile inferHeatSourceFromContext(Player player) {
            if (player.containerMenu != null) {
                String menuClass = player.containerMenu.getClass().getSimpleName().toLowerCase(Locale.ROOT);
                if (menuClass.contains("netheralloy") || menuClass.contains("nether_alloy")) {
                    return HeatSourceProfile.OVG_NETHER_ALLOY_FURNACE;
                }
                if (menuClass.contains("alloy") || menuClass.contains("cast")) {
                    return HeatSourceProfile.OVG_BRICK_ALLOY_FURNACE;
                }
                if (menuClass.contains("blast")) {
                    return HeatSourceProfile.BLAST_FURNACE;
                }
            }
            return HeatSourceProfile.FURNACE_SMELTING;
        }

        /**
         * Valida a "Temperatura de Trabalho" [minWorkingTemp, maxWorkingTemp] na Bigorna do Overgeared,
         * funcionando independentemente se o material exige calor (forja tradicional) ou frio (criogenia Cocytus).
         */
        @SubscribeEvent
        public static void onRightClickSmithingAnvil(PlayerInteractEvent.RightClickBlock event) {
            Level level = event.getLevel();
            BlockPos pos = event.getPos();
            if (!level.getBlockState(pos).is(OVG_SMITHING_ANVILS)) return;

            ItemStack held = event.getItemStack();
            ItemThermalData data = held.get(componentType());
            if (data != null && !data.isWithinWorkingRange()) {
                if (!level.isClientSide()) {
                    String reason = data.temperature() < data.minWorkingTemp()
                            ? String.format(Locale.ROOT, "Frio demais para trabalhar (%.0f °C / Mín: %.0f °C)", data.temperature(), data.minWorkingTemp())
                            : String.format(Locale.ROOT, "Quente demais para trabalhar (%.0f °C / Máx: %.0f °C)", data.temperature(), data.maxWorkingTemp());
                    event.getEntity().displayClientMessage(
                            Component.literal(reason).withStyle(ChatFormatting.RED),
                            true
                    );
                }
                event.setCanceled(true);
            }
        }

        /**
         * Tooltip Minimalista (Estilo Cold Sweat):
         * Exibe apenas a temperatura do item com cor interpolada suavemente.
         */
        @SubscribeEvent
        public static void onItemTooltip(ItemTooltipEvent event) {
            ItemStack stack = event.getItemStack();
            ItemThermalData data = stack.get(componentType());
            if (data == null) return;

            int rgb = getColdSweatTemperatureColor(data.temperature());
            event.getToolTip().add(
                    Component.literal(String.format(Locale.ROOT, "%.0f °C", data.temperature()))
                            .withStyle(Style.EMPTY.withColor(rgb))
            );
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
}