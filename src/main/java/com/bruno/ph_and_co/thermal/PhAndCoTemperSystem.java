package com.bruno.ph_and_co.thermal;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.block.ModBlocks;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class PhAndCoTemperSystem {

    private PhAndCoTemperSystem() {}

    // Identificadores de Meios de Têmpera (Quenching Mediums)
    public static final String MEDIUM_WATER = "minecraft:water";
    public static final String MEDIUM_OIL = "#c:oil";
    public static final String MEDIUM_BRINE = "#c:brine";
    public static final String MEDIUM_FORCED_AIR = "ph_and_co:forced_air";

    public static final TagKey<Fluid> FLUID_TAG_OIL = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "oil"));
    public static final TagKey<Fluid> FLUID_TAG_BRINE = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "brine"));

    private static final ResourceLocation ATTR_TEMPER_DAMAGE = ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "temper_damage");
    private static final ResourceLocation ATTR_TEMPER_SPEED = ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "temper_speed");

    // ============================================================================================
    // 1. DATA COMPONENT DA TÊMPERA (ItemTemperData)
    // ============================================================================================

    public record ItemTemperData(
            String stateId,           // Ex: "martensitic", "surface_hardened", "water_cracked"
            String mediumUsed,        // Ex: "#c:oil", "minecraft:water"
            float quenchTemperature,  // Temperatura exata em que sofreu o choque térmico
            float qualityMultiplier,  // 1.0f a 1.15f (precisão do Sweet Spot)
            float damageBonus,        // Multiplicador de Dano (ex: 0.25f = +25%)
            float speedBonus,         // Multiplicador de Vel. Ataque e Mineração (ex: 0.15f = +15%)
            float maxDurabilityBonus, // Multiplicador de Durabilidade Máxima (ex: 0.35f = +35%, -(0.30f) = -(30%))
            int colorHex              // Cor da tooltip para o estado metalúrgico
    ) {
        public static final Codec<ItemTemperData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("state_id").forGetter(ItemTemperData::stateId),
                Codec.STRING.fieldOf("medium_used").forGetter(ItemTemperData::mediumUsed),
                Codec.FLOAT.fieldOf("quench_temperature").forGetter(ItemTemperData::quenchTemperature),
                Codec.FLOAT.fieldOf("quality_multiplier").forGetter(ItemTemperData::qualityMultiplier),
                Codec.FLOAT.fieldOf("damage_bonus").forGetter(ItemTemperData::damageBonus),
                Codec.FLOAT.fieldOf("speed_bonus").forGetter(ItemTemperData::speedBonus),
                Codec.FLOAT.fieldOf("max_durability_bonus").forGetter(ItemTemperData::maxDurabilityBonus),
                Codec.INT.fieldOf("color_hex").forGetter(ItemTemperData::colorHex)
        ).apply(inst, ItemTemperData::new));

        public static final StreamCodec<ByteBuf, ItemTemperData> STREAM_CODEC = StreamCodec.of(
                (buf, d) -> {
                    ByteBufCodecs.STRING_UTF8.encode(buf, d.stateId());
                    ByteBufCodecs.STRING_UTF8.encode(buf, d.mediumUsed());
                    ByteBufCodecs.FLOAT.encode(buf, d.quenchTemperature());
                    ByteBufCodecs.FLOAT.encode(buf, d.qualityMultiplier());
                    ByteBufCodecs.FLOAT.encode(buf, d.damageBonus());
                    ByteBufCodecs.FLOAT.encode(buf, d.speedBonus());
                    ByteBufCodecs.FLOAT.encode(buf, d.maxDurabilityBonus());
                    ByteBufCodecs.VAR_INT.encode(buf, d.colorHex());
                },
                buf -> new ItemTemperData(
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf)
                )
        );
    }

    // ============================================================================================
    // 2. ESTRUTURA JSON DE PERFIS DE TÊMPERA (TemperOutcome & TemperProfile)
    // ============================================================================================

    public record TemperOutcome(
            String stateId,
            float damageBonus,
            float speedBonus,
            float maxDurabilityBonus,
            float instantDurabilityLossPct,
            int colorHex
    ) {
        public static final Codec<TemperOutcome> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("state_id").forGetter(TemperOutcome::stateId),
                Codec.FLOAT.optionalFieldOf("damage_bonus", 0.0f).forGetter(TemperOutcome::damageBonus),
                Codec.FLOAT.optionalFieldOf("speed_bonus", 0.0f).forGetter(TemperOutcome::speedBonus),
                Codec.FLOAT.optionalFieldOf("max_durability_bonus", 0.0f).forGetter(TemperOutcome::maxDurabilityBonus),
                Codec.FLOAT.optionalFieldOf("instant_durability_loss_pct", 0.0f).forGetter(TemperOutcome::instantDurabilityLossPct),
                Codec.INT.optionalFieldOf("color_hex", 0x55FFFF).forGetter(TemperOutcome::colorHex)
        ).apply(inst, TemperOutcome::new));

        public ItemTemperData toComponent(float quenchTemp, String mediumId, TemperProfile profile) {
            float mid = (profile.minQuenchTemp() + profile.maxQuenchTemp()) * 0.5f;
            float halfSpan = Math.max(1.0f, (profile.maxQuenchTemp() - profile.minQuenchTemp()) * 0.5f);
            float quality = 1.0f;
            String finalState = stateId;
            int finalColor = colorHex;

            if (quenchTemp >= profile.minQuenchTemp() && quenchTemp <= profile.maxQuenchTemp()) {
                float distRatio = Mth.clamp(Math.abs(quenchTemp - mid) / halfSpan, 0.0f, 1.0f);
                quality = 1.0f + (1.0f - distRatio) * 0.15f;

                // Se era um acerto ("optimal") e acertou bem no centro da faixa (distRatio ≤ 0.20f)
                if ("optimal".equals(stateId) && distRatio <= 0.20f) {
                    finalState = "perfect";
                    finalColor = 0xFFB703; // Dourado de Perfeição
                }
            }

            float finalDmg = damageBonus > 0 ? damageBonus * quality : damageBonus;
            float finalSpd = speedBonus > 0 ? speedBonus * quality : speedBonus;

            return new ItemTemperData(finalState, mediumId, quenchTemp, quality, finalDmg, finalSpd, maxDurabilityBonus, finalColor);
        }
    }

    public record MediumRule(
            TemperOutcome inRange,
            TemperOutcome underTemp,
            TemperOutcome overTemp
    ) {
        public static final Codec<MediumRule> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                TemperOutcome.CODEC.fieldOf("in_range").forGetter(MediumRule::inRange),
                TemperOutcome.CODEC.fieldOf("under_temp").forGetter(MediumRule::underTemp),
                TemperOutcome.CODEC.fieldOf("over_temp").forGetter(MediumRule::overTemp)
        ).apply(inst, MediumRule::new));
    }

    public record TemperProfile(
            List<ResourceLocation> items,
            List<ResourceLocation> tags,
            float minQuenchTemp,
            float maxQuenchTemp,
            float overheatTemp,
            Map<String, MediumRule> mediums
    ) {
        public static final Codec<TemperProfile> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ResourceLocation.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(TemperProfile::items),
                ResourceLocation.CODEC.listOf().optionalFieldOf("tags", List.of()).forGetter(TemperProfile::tags),
                Codec.FLOAT.fieldOf("min_quench_temp").forGetter(TemperProfile::minQuenchTemp),
                Codec.FLOAT.fieldOf("max_quench_temp").forGetter(TemperProfile::maxQuenchTemp),
                Codec.FLOAT.fieldOf("overheat_temp").forGetter(TemperProfile::overheatTemp),
                Codec.unboundedMap(Codec.STRING, MediumRule.CODEC).fieldOf("mediums").forGetter(TemperProfile::mediums)
        ).apply(inst, TemperProfile::new));

        public boolean matches(ItemStack stack) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (items.contains(id)) return true;
            for (ResourceLocation tagId : tags) {
                if (stack.is(ItemTags.create(tagId))) return true;
            }
            return false;
        }

        public Optional<TemperOutcome> evaluate(float temp, String mediumId) {
            MediumRule rule = mediums.get(mediumId);
            if (rule == null) {

                rule = mediums.get(MEDIUM_WATER);
            }
            if (rule == null && !mediums.isEmpty()) {
                rule = mediums.values().iterator().next();
            }
            if (rule == null) return Optional.empty();

            if (temp > overheatTemp || temp > maxQuenchTemp) return Optional.of(rule.overTemp());
            if (temp < minQuenchTemp) return Optional.of(rule.underTemp());
            return Optional.of(rule.inRange());
        }
    }

    // ============================================================================================
    // 3. RELOAD LISTENER + PERFIS HARDCODED DE GARANTIA (FALLBACKS)
    // ============================================================================================

    public static final class TemperProfileReloadListener extends SimpleJsonResourceReloadListener {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        private static final Map<ResourceLocation, TemperProfile> PROFILES = new ConcurrentHashMap<>();

        private static final TemperProfile BUILTIN_IRON_FALLBACK = createBuiltinProfile(650.0f, 900.0f, 1100.0f, "martensitic_iron", 0.15f, 0.10f, 0.20f);
        private static final TemperProfile BUILTIN_STEEL_FALLBACK = createBuiltinProfile(720.0f, 950.0f, 1150.0f, "martensitic_steel", 0.25f, 0.15f, 0.30f);
        private static final TemperProfile BUILTIN_COPPER_FALLBACK = createBuiltinProfile(450.0f, 680.0f, 850.0f, "annealed_copper", 0.10f, 0.12f, 0.15f);

        private static TemperProfile createBuiltinProfile(float min, float max, float overheat, String goodState, float dmg, float spd, float dur) {
            MediumRule defaultRule = new MediumRule(
                    new TemperOutcome(goodState, dmg, spd, dur, 0.0f, 0x55FFFF),
                    new TemperOutcome("slack_quenched", -0.05f, -0.05f, -0.10f, 0.0f, 0xAAAAAA),
                    new TemperOutcome("thermal_cracked", -0.15f, -0.10f, -0.30f, 0.25f, 0xFF5555)
            );
            Map<String, MediumRule> map = Map.of(
                    MEDIUM_WATER, defaultRule,
                    MEDIUM_OIL, defaultRule,
                    MEDIUM_BRINE, defaultRule,
                    MEDIUM_FORCED_AIR, defaultRule
            );
            return new TemperProfile(List.of(), List.of(), min, max, overheat, map);
        }

        public TemperProfileReloadListener() {
            super(GSON, "ph_and_co/tempering_profiles");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> objectMap, @NotNull ResourceManager rm, @NotNull ProfilerFiller profiler) {
            PROFILES.clear();
            objectMap.forEach((id, json) ->
                    TemperProfile.CODEC.parse(JsonOps.INSTANCE, json)
                            .resultOrPartial(err -> {})
                            .ifPresent(profile -> PROFILES.put(id, profile))
            );
        }

        public static Optional<TemperProfile> findForStack(ItemStack stack) {
            if (stack.isEmpty()) return Optional.empty();

            // 1. Procura nos perfis carregados via JSON
            for (TemperProfile profile : PROFILES.values()) {
                if (profile.matches(stack)) {
                    return Optional.of(profile);
                }
            }

            // 2. Procura por palavra-chave no nome do 'item' (ex: iron_sword_blade, steel_pickaxe_head, copper_axe_head)
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
            for (Map.Entry<ResourceLocation, TemperProfile> entry : PROFILES.entrySet()) {
                String profileKey = entry.getKey().getPath().toLowerCase(Locale.ROOT);
                if ((path.contains("copper") || path.contains("bronze") || path.contains("brass")) && profileKey.contains("copper")) {
                    return Optional.of(entry.getValue());
                }
                if (path.contains("steel") && (profileKey.contains("steel") || profileKey.contains("high_carbon"))) {
                    return Optional.of(entry.getValue());
                }
                if (path.contains("iron") && (profileKey.contains("iron") || profileKey.contains("low_carbon"))) {
                    return Optional.of(entry.getValue());
                }
            }

            // 3. Fallback garantido para peças de ferramentas, metais aquecidos ou armas/ferramentas
            boolean isTemperableCandidate = stack.is(PhAndCoThermalSystem.OVG_TOOL_PARTS)
                    || stack.is(PhAndCoThermalSystem.OVG_HEATED_METALS)
                    || stack.is(PhAndCoThermalSystem.OVG_HOT_ITEMS)
                    || stack.is(ItemTags.SWORDS)
                    || stack.is(ItemTags.PICKAXES)
                    || stack.is(ItemTags.AXES)
                    || stack.is(ItemTags.SHOVELS)
                    || stack.is(ItemTags.HOES)
                    || path.contains("blade")
                    || path.contains("head")
                    || path.contains("guard");

            if (isTemperableCandidate) {
                if (!PROFILES.isEmpty()) {
                    return Optional.of(PROFILES.values().iterator().next());
                }
                if (path.contains("copper") || path.contains("bronze")) return Optional.of(BUILTIN_COPPER_FALLBACK);
                if (path.contains("steel")) return Optional.of(BUILTIN_STEEL_FALLBACK);
                return Optional.of(BUILTIN_IRON_FALLBACK);
            }

            return Optional.empty();
        }
    }

    // ============================================================================================
    // 4. LÓGICA DE CHOQUE TÉRMICO E DETEÇÃO DE LÍQUIDOS / AR FORÇADO
    // ============================================================================================

    public static void init(IEventBus gameBus) {
        gameBus.addListener((AddReloadListenerEvent e) -> e.addListener(new TemperProfileReloadListener()));
        gameBus.addListener(PhAndCoTemperSystem::onItemAttributes);
        gameBus.addListener(PhAndCoTemperSystem::onBreakSpeed);
        gameBus.addListener(PhAndCoTemperSystem::onTooltip);
    }

    public static Optional<String> detectWorldQuenchMedium(ServerLevel level, BlockPos pos, ItemEntity entity, BlockState stateAtPos) {
        FluidState fluidState = level.getFluidState(pos);

        if (!fluidState.isEmpty()) {
            String fluidPath = BuiltInRegistries.FLUID.getKey(fluidState.getType()).getPath().toLowerCase(Locale.ROOT);
            if (fluidState.is(FLUID_TAG_OIL) || fluidPath.contains("oil") || fluidPath.contains("sunflower") || fluidPath.contains("mineral")) {
                return Optional.of(MEDIUM_OIL);
            }
            if (fluidState.is(FLUID_TAG_BRINE) || fluidPath.contains("brine") || fluidPath.contains("salt")) {
                return Optional.of(MEDIUM_BRINE);
            }
            if (fluidState.is(FluidTags.WATER)) {
                return Optional.of(MEDIUM_WATER);
            }
        }

        if (stateAtPos.is(ModBlocks.OIL_CAULDRON.get())) {
            return Optional.of(MEDIUM_OIL);
        }
        if (stateAtPos.is(ModBlocks.BRINE_CAULDRON.get())) {
            return Optional.of(MEDIUM_BRINE);
        }
        if (stateAtPos.is(Blocks.WATER_CAULDRON) || (entity != null && entity.isInWaterOrBubble())) {
            return Optional.of(MEDIUM_WATER);
        }

        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(stateAtPos.getBlock());
        if (blockId.getNamespace().equals("overgeared") && blockId.getPath().contains("barrel")) {
            return Optional.of(MEDIUM_WATER);
        }

        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            ResourceLocation nearId = BuiltInRegistries.BLOCK.getKey(level.getBlockState(near).getBlock());
            if ((nearId.getNamespace().equals("create") && nearId.getPath().contains("encased_fan"))
                    || nearId.getPath().contains("bellows") || nearId.getPath().contains("air_blower")) {
                return Optional.of(MEDIUM_FORCED_AIR);
            }
        }

        return Optional.empty();
    }

    public static boolean isPrematurelyPolished(ItemStack stack) {

        var patch = stack.getComponentsPatch();
        for (var entry : patch.entrySet()) {
            DataComponentType<?> type = entry.getKey();
            Optional<?> valOpt = entry.getValue();
            if (valOpt.isEmpty()) continue;

            ResourceLocation key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (key == null) continue;

            String path = key.getPath().toLowerCase(Locale.ROOT);
            if ((path.contains("polish") || path.contains("grind")) && !path.contains("unpolish")) {
                Object val = valOpt.get();
                if (val instanceof Boolean b) {
                    if (b) return true;
                } else if (val instanceof String s) {
                    String sLower = s.toLowerCase(Locale.ROOT);
                    if (sLower.equals("polished") || sLower.equals("true")) {
                        return true;
                    }
                }
            }
        }

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && !customData.isEmpty()) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains("Polished") && tag.getBoolean("Polished")) return true;
            return tag.contains("polished") && tag.getBoolean("polished");
        }

        return false;
    }

    public static void processQuenching(ItemStack stack, float currentTemp, String mediumId, ServerLevel level, BlockPos pos) {
        if (stack.isEmpty() || currentTemp < 250.0f) return;


        ItemTemperData existing = stack.get(PhAndCoThermalSystem.temperComponentType());
        if (existing != null && !existing.stateId().equals("untempered")) {
            return;
        }

        // 1. Primeiro checa se houve erro de polimento prematuro ANTES da têmpera
        if (isPrematurelyPolished(stack)) {
            ItemTemperData penaltyData = new ItemTemperData(
                    "premature_polished",
                    mediumId,
                    currentTemp,
                    1.0f,
                    -0.20f,
                    -0.15f,
                    -0.40f,
                    0xD62828
            );
            stack.set(PhAndCoThermalSystem.temperComponentType(), penaltyData);
            applyTemperDurabilityChanges(stack, penaltyData, 0.20f);
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.7f, 0.5f);
            return;
        }

        // 2. Executa a têmpera normal baseada no perfil metalúrgico
        Optional<TemperProfile> profileOpt = TemperProfileReloadListener.findForStack(stack);
        if (profileOpt.isEmpty()) return;

        TemperProfile profile = profileOpt.get();
        Optional<TemperOutcome> outcomeOpt = profile.evaluate(currentTemp, mediumId);
        if (outcomeOpt.isEmpty()) return;

        TemperOutcome outcome = outcomeOpt.get();
        ItemTemperData newTemper = outcome.toComponent(currentTemp, mediumId, profile);
        stack.set(PhAndCoThermalSystem.temperComponentType(), newTemper);

        applyTemperDurabilityChanges(stack, newTemper, outcome.instantDurabilityLossPct());

        if (outcome.instantDurabilityLossPct() >= 0.25f || outcome.maxDurabilityBonus() < -0.15f) {
            level.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.9f, 0.65f);
            level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.1);
        } else {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 1.1f);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.15, 0.2, 0.15, 0.02);
        }
    }

    public static void applyTemperDurabilityChanges(ItemStack stack, ItemTemperData temper, float instantLossPct) {
        if (!stack.isDamageableItem()) return;

        int baseMax = stack.getPrototype().getOrDefault(DataComponents.MAX_DAMAGE, stack.getMaxDamage());
        int adjustedMax = Math.max(10, Math.round(baseMax * (1.0f + temper.maxDurabilityBonus())));
        stack.set(DataComponents.MAX_DAMAGE, adjustedMax);

        if (instantLossPct > 0.0f) {
            int penalty = Math.round(adjustedMax * instantLossPct);
            stack.setDamageValue(Math.min(adjustedMax - 1, stack.getDamageValue() + penalty));
        }
    }

    public static void transferTemperOnCraft(Container craftingMatrix, ItemStack resultStack) {
        for (int i = 0; i < craftingMatrix.getContainerSize(); i++) {
            ItemStack ingredient = craftingMatrix.getItem(i);
            if (ingredient.isEmpty()) continue;

            ItemTemperData temper = ingredient.get(PhAndCoThermalSystem.temperComponentType());
            if (temper != null) {
                resultStack.set(PhAndCoThermalSystem.temperComponentType(), temper);
                applyTemperDurabilityChanges(resultStack, temper, 0.0f);
                break;
            }
        }
    }

    // ============================================================================================
    // 5. EVENTOS DE ATRIBUTOS, VELOCIDADE DE MINERAÇÃO E TOOLTIP
    // ============================================================================================

    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        ItemTemperData temper = stack.get(PhAndCoThermalSystem.temperComponentType());
        if (temper == null) return;

        if (Math.abs(temper.damageBonus()) > 0.001f) {
            event.addModifier(
                    Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(ATTR_TEMPER_DAMAGE, temper.damageBonus(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.MAINHAND
            );
        }

        if (Math.abs(temper.speedBonus()) > 0.001f) {
            event.addModifier(
                    Attributes.ATTACK_SPEED,
                    new AttributeModifier(ATTR_TEMPER_SPEED, temper.speedBonus(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.MAINHAND
            );
        }
    }

    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack held = event.getEntity().getMainHandItem();
        ItemTemperData temper = held.get(PhAndCoThermalSystem.temperComponentType());
        if (temper != null && Math.abs(temper.speedBonus()) > 0.001f) {
            event.setNewSpeed(Math.max(0.1f, event.getNewSpeed() * (1.0f + temper.speedBonus())));
        }
    }

    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        ItemTemperData temper = stack.get(PhAndCoThermalSystem.temperComponentType());

        if (temper == null || temper.stateId().equals("untempered")) {
            boolean isMetalTool = stack.is(ItemTags.SWORDS)
                    || stack.is(ItemTags.PICKAXES)
                    || stack.is(ItemTags.AXES)
                    || stack.is(PhAndCoThermalSystem.OVG_HEATED_METALS)
                    || stack.is(PhAndCoThermalSystem.OVG_TOOL_PARTS);
            if (isMetalTool) {
                event.getToolTip().add(Component.literal("Untempered").withStyle(ChatFormatting.DARK_GRAY));
            }
            return;
        }

        if (!Screen.hasShiftDown()) {
            event.getToolTip().add(
                    Component.translatable("tooltip.ph_and_co.temper." + temper.stateId())
                            .withStyle(Style.EMPTY.withColor(temper.colorHex()))
            );
            event.getToolTip().add(Component.literal("[Press Shift for details]").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        event.getToolTip().add(
                Component.translatable("tooltip.ph_and_co.temper." + temper.stateId())
                        .append(Component.literal(String.format(Locale.ROOT, " (Quenched at %.0f C)", temper.quenchTemperature())))
                        .withStyle(Style.EMPTY.withColor(temper.colorHex()).withBold(true))
        );

        event.getToolTip().add(
                Component.literal(String.format(Locale.ROOT, " Medium: %s", temper.mediumUsed()))
                        .withStyle(ChatFormatting.GRAY)
        );

        if (temper.damageBonus() != 0.0f) {
            String sign = temper.damageBonus() > 0 ? "+" : "";
            event.getToolTip().add(Component.literal(String.format(Locale.ROOT, " Attack Damage: %s%.0f%%", sign, temper.damageBonus() * 100.0f)).withStyle(ChatFormatting.GOLD));
        }

        if (temper.speedBonus() != 0.0f) {
            String sign = temper.speedBonus() > 0 ? "+" : "";
            event.getToolTip().add(Component.literal(String.format(Locale.ROOT, " Speed/Attack Rate: %s%.0f%%", sign, temper.speedBonus() * 100.0f)).withStyle(ChatFormatting.YELLOW));
        }

        if (temper.maxDurabilityBonus() != 0.0f) {
            String sign = temper.maxDurabilityBonus() > 0 ? "+" : "";
            ChatFormatting fmt = temper.maxDurabilityBonus() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED;
            event.getToolTip().add(Component.literal(String.format(Locale.ROOT, " Durability Modifier: %s%.0f%%", sign, temper.maxDurabilityBonus() * 100.0f)).withStyle(fmt));
        }
    }
}
