package com.bruno.ph_and_co.thermal;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.block.ModBlocks;
import com.bruno.ph_and_co.thermal.PhAndCoTemperSystem.ItemTemperData;
import com.mojang.serialization.Codec;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerRecipeSearchEvent;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.stirdrem.overgeared.BlueprintQuality;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.components.BlueprintData;
import net.stirdrem.overgeared.components.ModComponents;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Overgeared Blueprint Mastery & Study System (Point 5):
 * Consumes forged Tool Parts as Arcane/Mechanical Study XP to level up Overgeared Blueprints,
 * especially beyond the "Perfect" level toward "Masterwork" (MASTER), which Overgeared normally locks
 * behind creative/commands (`if (quality == PERFECT || quality == MASTER) return;`).
 *
 * Supported Methods:
 * 1. Create Mechanical Deployer (`DeployerRecipeSearchEvent`):
 *    - Deployer holding a Tool Part striking a Blueprint on a Depot/Belt (or holding a Blueprint striking a Tool Part).
 * 2. Create Forging Press + Basin (or In-World under Forging Press):
 *    - Pressing a Blueprint together with matching Tool Parts inside a Create Basin or on the ground beneath a Forging Press.
 * 3. Enchanting Table / Blueprint Workbench / Anvil Ritual:
 *    - Right-clicking an Enchanting Table, Overgeared Drafting Table, Smithing Anvil, or Forging Press
 *      while holding a Blueprint in one hand and matching Tool Parts in the other (Shift-Right-Click consumes the full stack).
 * 4. Commands (`/phco blueprint info`, `/phco blueprint consume`, `/phco blueprint add_xp`, `/phco blueprint set_quality`).
 */
public final class PhAndCoBlueprintMasterySystem {

    private PhAndCoBlueprintMasterySystem() {}

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, PhAndCoMod.MOD_ID);

    /**
     * Stores fractional/partial Study XP accumulated toward the next +1 Blueprint Use.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BLUEPRINT_STUDY_XP =
            DATA_COMPONENTS.register("blueprint_study_xp", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    public static void init(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(PhAndCoBlueprintMasterySystem::onDeployerRecipeSearch);
        NeoForge.EVENT_BUS.addListener(PhAndCoBlueprintMasterySystem::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(PhAndCoBlueprintMasterySystem::onItemTooltip);
    }

    public static boolean isOvergearedBlueprint(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.has(ModComponents.BLUEPRINT_DATA)) return true;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("overgeared") && id.getPath().equals("blueprint");
    }

    public static BlueprintData getOrCreateBlueprintData(ItemStack blueprintStack) {
        BlueprintData data = blueprintStack.get(ModComponents.BLUEPRINT_DATA);
        return data != null ? data : BlueprintData.createDefault();
    }

    public static boolean isValidToolPartForBlueprint(ItemStack partStack, BlueprintData bpData) {
        if (partStack.isEmpty()) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(partStack.getItem());
        String path = id.getPath().toLowerCase(Locale.ROOT);

        boolean isToolPart = partStack.is(PhAndCoThermalSystem.OVG_TOOL_PARTS)
                || path.endsWith("_sword_blade")
                || path.endsWith("_pickaxe_head")
                || path.endsWith("_axe_head")
                || path.endsWith("_shovel_head")
                || path.endsWith("_hoe_head");
        if (!isToolPart) return false;

        // Avoid consuming raw unheated/incomplete molds or heated glowing parts still in forging state
        if (path.contains("heated_") || path.contains("mold")) return false;

        String toolType = bpData.toolType() != null ? bpData.toolType().toLowerCase(Locale.ROOT) : "";
        return switch (toolType) {
            case "sword" -> path.contains("sword_blade") || path.contains("blade");
            case "pickaxe" -> path.contains("pickaxe_head") || path.contains("pickaxe");
            case "axe" -> path.contains("axe_head") && !path.contains("pickaxe");
            case "shovel" -> path.contains("shovel_head") || path.contains("shovel");
            case "hoe" -> path.contains("hoe_head") || path.contains("hoe");
            default -> true;
        };
    }

    /**
     * Calculates the Study XP granted by sacrificing a single Tool Part:
     * - Copper / Gold Tool Part: 1 Base XP
     * - Iron Tool Part: 2 Base XP
     * - Steel Tool Part: 4 Base XP
     * - Properly Tempered (Martensitic / Surface Hardened / Toughness) or Perfect/Master Forged: 2x Multiplier
     *   (e.g. a Properly Tempered Steel Tool Part grants 8 Study XP = +1 full Use toward Masterwork!).
     */
    public static int calculateToolPartStudyXp(ItemStack partStack) {
        if (partStack.isEmpty()) return 0;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(partStack.getItem());
        String path = id.getPath().toLowerCase(Locale.ROOT);

        int baseXp = 1;
        if (path.contains("steel")) {
            baseXp = 4;
        } else if (path.contains("iron")) {
            baseXp = 2;
        } else if (path.contains("copper") || path.contains("gold") || path.contains("brass")) {
            baseXp = 1;
        }

        float multiplier = 1.0f;

        // Check Ph&Co Tempering quality
        ItemTemperData temperData = partStack.get(PhAndCoThermalSystem.temperComponentType());
        if (temperData != null && temperData.damageBonus() > 0.0f && temperData.maxDurabilityBonus() >= 0.0f) {
            multiplier *= 2.0f;
        }

        // Check Overgeared ForgingQuality component if present
        ForgingQuality fq = partStack.get(ModComponents.FORGING_QUALITY);
        if (fq == ForgingQuality.MASTER) {
            multiplier *= 2.0f;
        } else if (fq == ForgingQuality.PERFECT) {
            multiplier *= 1.5f;
        } else if (fq == ForgingQuality.EXPERT) {
            multiplier *= 1.25f;
        }

        return Math.max(1, Math.round(baseXp * multiplier));
    }

    /**
     * Study XP required for +1 Blueprint Use at the given BlueprintQuality tier.
     * Becoming a Masterwork ("Master") Blueprint from "Perfect" (which requires 50 uses)
     * costs 8 XP per use = 400 total Study XP (equivalent to 100 Steel Tool Parts or 50 Tempered Steel Tool Parts),
     * making it an expensive end-game investment!
     */
    public static int getXpPerBlueprintUse(BlueprintQuality quality) {
        if (quality == null) return 2;
        return switch (quality) {
            case POOR -> 1;
            case WELL -> 2;
            case EXPERT -> 4;
            case PERFECT -> 8;
            case MASTER -> 12;
            default -> 2;
        };
    }

    public static int getUsesToNextLevel(BlueprintQuality quality, BlueprintData data) {
        if (quality == null) return 10;
        if (quality == BlueprintQuality.PERFECT) {
            // Overgeared sets BlueprintQuality.PERFECT.getUse() to 0 because normal anvils stop at PERFECT;
            // we require 50 uses to ascend from PERFECT -> MASTER ("Masterwork")!
            return 50;
        }
        return Math.max(10, quality.getUse());
    }

    public record StudyOutcome(
            boolean consumed,
            int xpGained,
            int usesGained,
            boolean leveledUp,
            BlueprintQuality oldQuality,
            BlueprintQuality newQuality,
            int currentUses,
            int targetUses
    ) {}

    public static boolean canBlueprintAdvance(ItemStack blueprintStack) {
        if (!isOvergearedBlueprint(blueprintStack)) return false;
        BlueprintData data = getOrCreateBlueprintData(blueprintStack);
        BlueprintQuality q = data.getQualityEnum();
        return q != BlueprintQuality.MASTER;
    }

    /**
     * Infuses Study XP directly into a Blueprint stack, advancing its Uses and upgrading its Quality
     * all the way through PERFECT -> MASTER ("Masterwork").
     */
    public static StudyOutcome applyStudyXpToBlueprint(ItemStack blueprintStack, int addedXp) {
        BlueprintData data = getOrCreateBlueprintData(blueprintStack);
        BlueprintQuality startQuality = data.getQualityEnum();
        if (startQuality == BlueprintQuality.MASTER || addedXp <= 0) {
            return new StudyOutcome(false, 0, 0, false, startQuality, startQuality, data.uses(), getUsesToNextLevel(startQuality, data));
        }

        BlueprintQuality currentQuality = startQuality;
        int currentUses = data.uses();
        int partialXp = blueprintStack.getOrDefault(BLUEPRINT_STUDY_XP.get(), 0) + addedXp;
        int totalUsesAdded = 0;
        boolean leveledUp = false;

        while (currentQuality != BlueprintQuality.MASTER) {
            int xpPerUse = getXpPerBlueprintUse(currentQuality);
            if (partialXp < xpPerUse) {
                break;
            }
            partialXp -= xpPerUse;
            currentUses++;
            totalUsesAdded++;

            int requiredUses = getUsesToNextLevel(currentQuality, data);
            if (currentUses >= requiredUses) {
                BlueprintQuality nextQuality = BlueprintQuality.getNext(currentQuality);
                if (nextQuality != null && nextQuality != currentQuality) {
                    currentQuality = nextQuality;
                    currentUses = 0;
                    leveledUp = true;
                    data = data.withQuality(currentQuality.getId()).withUses(0);
                    if (currentQuality == BlueprintQuality.MASTER) {
                        partialXp = 0;
                        break;
                    }
                } else {
                    currentUses = requiredUses;
                    break;
                }
            }
        }

        int finalRequiredUses = (currentQuality == BlueprintQuality.MASTER) ? 0 : getUsesToNextLevel(currentQuality, data);
        BlueprintData updated = new BlueprintData(
                currentQuality.getId(),
                data.toolType(),
                currentUses
        );
        blueprintStack.set(ModComponents.BLUEPRINT_DATA, updated);

        if (partialXp > 0 && currentQuality != BlueprintQuality.MASTER) {
            blueprintStack.set(BLUEPRINT_STUDY_XP.get(), partialXp);
        } else {
            blueprintStack.remove(BLUEPRINT_STUDY_XP.get());
        }

        // Give Masterwork blueprints an enchantment glint for that arcane/enchanted vibe!
        if (currentQuality == BlueprintQuality.MASTER) {
            blueprintStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        return new StudyOutcome(
                true,
                addedXp,
                totalUsesAdded,
                leveledUp,
                startQuality,
                currentQuality,
                currentUses,
                finalRequiredUses
        );
    }

    public static void playArcaneStudyEffects(Level level, BlockPos pos, boolean leveledUp, boolean isMasterwork) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.65;
        double cz = pos.getZ() + 0.5;

        // Enchanting runes & arcane portal particles
        serverLevel.sendParticles(ParticleTypes.ENCHANT, cx, cy + 0.5, cz, leveledUp ? 45 : 18, 0.45, 0.35, 0.45, 0.85);
        serverLevel.sendParticles(ParticleTypes.PORTAL, cx, cy, cz, leveledUp ? 25 : 10, 0.3, 0.25, 0.3, 0.25);

        if (leveledUp) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.2, cz, isMasterwork ? 35 : 16, 0.35, 0.35, 0.35, 0.08);
            serverLevel.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9f, isMasterwork ? 0.85f : 1.15f);
            serverLevel.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, isMasterwork ? 1.25f : 1.0f);
        } else {
            serverLevel.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.65f, 1.15f + (level.random.nextFloat() * 0.2f));
            serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.1f);
        }
    }

    // =====================================================================
    // 1. CREATE DEPLOYER INTEGRATION (DeployerRecipeSearchEvent)
    // =====================================================================
    public static void onDeployerRecipeSearch(DeployerRecipeSearchEvent event) {
        DeployerBlockEntity deployer = event.getBlockEntity();
        RecipeWrapper inv = event.getInventory();
        if (inv.size() < 2) return;

        ItemStack stack0 = inv.getItem(0);
        ItemStack stack1 = inv.getItem(1);
        if (stack0.isEmpty() || stack1.isEmpty()) return;

        final ItemStack blueprint;
        final ItemStack toolPart;
        if (isOvergearedBlueprint(stack0)) {
            blueprint = stack0;
            toolPart = stack1;
        } else if (isOvergearedBlueprint(stack1)) {
            blueprint = stack1;
            toolPart = stack0;
        } else {
            return;
        }

        if (!canBlueprintAdvance(blueprint)) return;
        BlueprintData bpData = getOrCreateBlueprintData(blueprint);
        if (!isValidToolPartForBlueprint(toolPart, bpData)) return;

        int xp = calculateToolPartStudyXp(toolPart);
        if (xp <= 0) return;

        ItemStack resultBlueprint = blueprint.copyWithCount(1);
        StudyOutcome outcome = applyStudyXpToBlueprint(resultBlueprint, xp);
        if (!outcome.consumed()) return;

        event.addRecipe(() -> {
            DeployerApplicationRecipe recipe = new ItemApplicationRecipe.Builder<>(
                    DeployerApplicationRecipe::new,
                    ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "deployer_blueprint_study")
            )
                    .require(Ingredient.of(stack0.getItem()))
                    .require(Ingredient.of(stack1.getItem()))
                    .output(resultBlueprint)
                    .build();

            if (deployer.getLevel() instanceof ServerLevel serverLevel) {
                playArcaneStudyEffects(serverLevel, deployer.getBlockPos(), outcome.leveledUp(), outcome.newQuality() == BlueprintQuality.MASTER);
            }

            return Optional.of(new RecipeHolder<>(
                    ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "deployer_blueprint_study"),
                    recipe
            ));
        }, 200);
    }

    // =====================================================================
    // 2. CREATE FORGING PRESS + BASIN / IN-WORLD INTEGRATION
    // =====================================================================
    public static boolean tryProcessBlueprintInBasin(Level level, BlockPos pressPos, boolean simulate) {
        if (level == null) return false;
        BlockPos basinPos = pressPos.below(2);
        if (!(level.getBlockEntity(basinPos) instanceof BasinBlockEntity basin)) {
            return false;
        }

        IItemHandler available = level.getCapability(Capabilities.ItemHandler.BLOCK, basinPos, null);
        if (available == null) return false;

        int blueprintSlot = -1;
        ItemStack blueprintStack = ItemStack.EMPTY;
        for (int i = 0; i < available.getSlots(); i++) {
            ItemStack s = available.getStackInSlot(i);
            if (isOvergearedBlueprint(s) && canBlueprintAdvance(s)) {
                blueprintSlot = i;
                blueprintStack = s;
                break;
            }
        }
        if (blueprintSlot < 0 || blueprintStack.isEmpty()) return false;

        BlueprintData bpData = getOrCreateBlueprintData(blueprintStack);
        int partSlot = -1;
        ItemStack partStack = ItemStack.EMPTY;
        for (int i = 0; i < available.getSlots(); i++) {
            if (i == blueprintSlot) continue;
            ItemStack s = available.getStackInSlot(i);
            if (isValidToolPartForBlueprint(s, bpData)) {
                partSlot = i;
                partStack = s;
                break;
            }
        }
        if (partSlot < 0 || partStack.isEmpty()) return false;

        if (simulate) {
            return true;
        }

        int xp = calculateToolPartStudyXp(partStack);
        available.extractItem(partSlot, 1, false);
        StudyOutcome outcome = applyStudyXpToBlueprint(blueprintStack, xp);
        basin.notifyChangeOfContents();
        basin.setChanged();
        basin.sendData();

        if (level instanceof ServerLevel serverLevel) {
            playArcaneStudyEffects(serverLevel, basinPos, outcome.leveledUp(), outcome.newQuality() == BlueprintQuality.MASTER);
        }
        return true;
    }

    public static boolean tryProcessBlueprintInWorld(ItemEntity itemEntity, boolean simulate) {
        Level level = itemEntity.level();
        ItemStack primary = itemEntity.getItem();
        if (primary.isEmpty()) return false;

        AABB searchBox = itemEntity.getBoundingBox().inflate(0.85);
        List<ItemEntity> nearby = level.getEntitiesOfClass(ItemEntity.class, searchBox, e -> e.isAlive() && !e.getItem().isEmpty());

        ItemEntity blueprintEntity = null;
        ItemStack blueprintStack = ItemStack.EMPTY;
        for (ItemEntity ie : nearby) {
            if (isOvergearedBlueprint(ie.getItem()) && canBlueprintAdvance(ie.getItem())) {
                blueprintEntity = ie;
                blueprintStack = ie.getItem();
                break;
            }
        }
        if (blueprintEntity == null || blueprintStack.isEmpty()) return false;

        BlueprintData bpData = getOrCreateBlueprintData(blueprintStack);
        ItemEntity partEntity = null;
        ItemStack partStack = ItemStack.EMPTY;
        for (ItemEntity ie : nearby) {
            if (ie == blueprintEntity) continue;
            if (isValidToolPartForBlueprint(ie.getItem(), bpData)) {
                partEntity = ie;
                partStack = ie.getItem();
                break;
            }
        }
        if (partEntity == null || partStack.isEmpty()) return false;

        if (simulate) {
            return true;
        }

        int xp = calculateToolPartStudyXp(partStack);
        partStack.shrink(1);
        if (partStack.isEmpty()) {
            partEntity.discard();
        } else {
            partEntity.setItem(partStack.copy());
        }

        ItemStack updatedBp = blueprintStack.copy();
        StudyOutcome outcome = applyStudyXpToBlueprint(updatedBp, xp);
        blueprintEntity.setItem(updatedBp);

        if (level instanceof ServerLevel serverLevel) {
            playArcaneStudyEffects(serverLevel, blueprintEntity.blockPosition(), outcome.leveledUp(), outcome.newQuality() == BlueprintQuality.MASTER);
        }
        return true;
    }

    // =====================================================================
    // 3. ENCHANTING TABLE / DRAFTING TABLE / FORGING PRESS RITUAL
    // =====================================================================
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);

        if (!isBlueprintStudyAltarBlock(state)) return;

        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();

        ItemStack blueprint;
        ItemStack toolPart;
        if (isOvergearedBlueprint(mainHand)) {
            blueprint = mainHand;
            toolPart = offHand;
        } else if (isOvergearedBlueprint(offHand)) {
            blueprint = offHand;
            toolPart = mainHand;
        } else {
            return;
        }

        if (toolPart.isEmpty()) return;
        BlueprintData bpData = getOrCreateBlueprintData(blueprint);
        if (!isValidToolPartForBlueprint(toolPart, bpData)) return;

        if (!canBlueprintAdvance(blueprint)) {
            if (!level.isClientSide && event.getHand() == InteractionHand.MAIN_HAND) {
                player.displayClientMessage(
                        Component.literal("✦ This Blueprint has already reached Masterwork perfection!").withStyle(ChatFormatting.LIGHT_PURPLE),
                        true
                );
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        if (level.isClientSide) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        // Shift + Right-Click sacrifices up to the entire held stack; normal Right-Click sacrifices 1 Tool Part
        int maxToConsume = player.isShiftKeyDown() ? toolPart.getCount() : 1;
        int xpPerPart = calculateToolPartStudyXp(toolPart);
        int partsConsumed = 0;
        int totalXp = 0;
        StudyOutcome lastOutcome = null;

        for (int i = 0; i < maxToConsume; i++) {
            if (!canBlueprintAdvance(blueprint) || toolPart.isEmpty()) break;
            lastOutcome = applyStudyXpToBlueprint(blueprint, xpPerPart);
            if (lastOutcome.consumed()) {
                toolPart.shrink(1);
                partsConsumed++;
                totalXp += xpPerPart;
            } else {
                break;
            }
        }

        if (partsConsumed > 0 && lastOutcome != null) {
            playArcaneStudyEffects(level, pos, lastOutcome.leveledUp(), lastOutcome.newQuality() == BlueprintQuality.MASTER);

            BlueprintData finalData = getOrCreateBlueprintData(blueprint);
            BlueprintQuality finalQ = finalData.getQualityEnum();
            if (finalQ == BlueprintQuality.MASTER) {
                player.displayClientMessage(
                        Component.literal("✦ MASTERWORK ACHIEVED! ").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                                .append(Component.literal("Blueprint ascended to Masterwork (+" + totalXp + " Study XP)").withStyle(ChatFormatting.AQUA)),
                        true
                );
            } else {
                int partial = blueprint.getOrDefault(BLUEPRINT_STUDY_XP.get(), 0);
                int xpNeeded = getXpPerBlueprintUse(finalQ);
                int reqUses = getUsesToNextLevel(finalQ, finalData);
                player.displayClientMessage(
                        Component.literal("✦ Blueprint Study (+" + totalXp + " XP): ").withStyle(ChatFormatting.LIGHT_PURPLE)
                                .append(Component.translatable("tooltip.overgeared.blueprint.quality." + finalQ.getDisplayName().toLowerCase(Locale.ROOT)).withStyle(finalQ.getColor()))
                                .append(Component.literal(" [" + finalData.uses() + " / " + reqUses + " Uses | " + partial + "/" + xpNeeded + " XP]").withStyle(ChatFormatting.AQUA)),
                        true
                );
            }
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static boolean isBlueprintStudyAltarBlock(BlockState state) {
        if (state.is(Blocks.ENCHANTING_TABLE) || state.is(ModBlocks.FORGING_PRESS.get())) return true;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id.getNamespace().equals("overgeared")) {
            String path = id.getPath();
            return path.contains("drafting_table") || path.contains("smithing_anvil") || path.contains("blueprint");
        }
        return false;
    }

    // =====================================================================
    // 4. ENCHANTMENT-STYLE BLUEPRINT MASTERY TOOLTIP
    // =====================================================================
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!isOvergearedBlueprint(stack)) return;

        BlueprintData data = getOrCreateBlueprintData(stack);
        BlueprintQuality quality = data.getQualityEnum();
        List<Component> tooltip = event.getToolTip();

        if (quality == BlueprintQuality.MASTER) {
            tooltip.add(Component.literal("✦ Arcane Mastery: ").withStyle(ChatFormatting.DARK_PURPLE)
                    .append(Component.literal("MASTERWORK").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)));
            return;
        }

        int partialXp = stack.getOrDefault(BLUEPRINT_STUDY_XP.get(), 0);
        int xpPerUse = getXpPerBlueprintUse(quality);
        int currentUses = data.uses();
        int targetUses = getUsesToNextLevel(quality, data);

        // If at PERFECT tier, Overgeared's default tooltip hides progress ("0/0"), so show the Masterwork Study Progress Bar!
        if (quality == BlueprintQuality.PERFECT || partialXp > 0) {
            int totalXpEarned = currentUses * xpPerUse + partialXp;
            int totalXpRequired = targetUses * xpPerUse;
            int pct = totalXpRequired > 0 ? Mth.clamp((totalXpEarned * 100) / totalXpRequired, 0, 100) : 0;

            BlueprintQuality nextQ = BlueprintQuality.getNext(quality);
            String nextName = nextQ != null ? nextQ.getDisplayName() : "Master";

            tooltip.add(Component.literal("✦ Study toward " + nextName + ": ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal(totalXpEarned + " / " + totalXpRequired + " XP (" + pct + "%)").withStyle(ChatFormatting.AQUA)));
            tooltip.add(buildArcaneProgressBar(totalXpEarned, totalXpRequired));
        }

        tooltip.add(Component.literal("Sacrifice matching Tool Parts via Create Deployer, Forging Press + Basin, or Enchanting Table")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    private static MutableComponent buildArcaneProgressBar(int current, int max) {
        int bars = 20;
        int filled = max > 0 ? Mth.clamp(Math.round(((float) current / max) * bars), 0, bars) : 0;
        MutableComponent comp = Component.literal("  [").withStyle(ChatFormatting.DARK_GRAY);
        comp.append(Component.literal("█".repeat(filled)).withStyle(ChatFormatting.LIGHT_PURPLE));
        comp.append(Component.literal("░".repeat(bars - filled)).withStyle(ChatFormatting.DARK_PURPLE));
        comp.append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
        return comp;
    }
}
