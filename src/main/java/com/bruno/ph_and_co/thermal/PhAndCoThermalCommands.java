package com.bruno.ph_and_co.thermal;

import com.bruno.ph_and_co.thermal.PhAndCoBlueprintMasterySystem.StudyOutcome;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem.ItemThermalData;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem.ThermalStationProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.stirdrem.overgeared.BlueprintQuality;
import net.stirdrem.overgeared.components.BlueprintData;
import net.stirdrem.overgeared.components.ModComponents;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class PhAndCoThermalCommands {

    private PhAndCoThermalCommands() {}

    private static final SuggestionProvider<CommandSourceStack> STATION_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    Arrays.stream(ThermalStationProfile.values()).map(ThermalStationProfile::id),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> MEDIUM_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    List.of("water", "oil", "brine", "forced_air"),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> BLUEPRINT_QUALITY_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    List.of("poor", "well", "expert", "perfect", "master"),
                    builder
            );

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("phco")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("temp")
                                .then(Commands.literal("set")
                                        .then(Commands.argument("celsius", FloatArgumentType.floatArg(PhAndCoThermalSystem.ABSOLUTE_ZERO_CELSIUS, 10000.0f))
                                                .executes(PhAndCoThermalCommands::executeSetTemp)))
                                .then(Commands.literal("add")
                                        .then(Commands.argument("delta", FloatArgumentType.floatArg(-10000.0f, 10000.0f))
                                                .executes(PhAndCoThermalCommands::executeAddTemp)))
                                .then(Commands.literal("station")
                                        .then(Commands.argument("profile", StringArgumentType.word())
                                                .suggests(STATION_SUGGESTIONS)
                                                .executes(PhAndCoThermalCommands::executeApplyStationMax)))
                                .then(Commands.literal("temper")
                                        .then(Commands.argument("celsius", FloatArgumentType.floatArg(0.0f, 5000.0f))
                                                .then(Commands.argument("liquid", StringArgumentType.word())
                                                        .suggests(MEDIUM_SUGGESTIONS)
                                                        .executes(PhAndCoThermalCommands::executeArtificialQuench))))
                                .then(Commands.literal("info")
                                        .executes(PhAndCoThermalCommands::executeInfo))
                                .then(Commands.literal("clear")
                                        .executes(PhAndCoThermalCommands::executeClear))
                        )
                        .then(Commands.literal("blueprint")
                                .then(Commands.literal("info")
                                        .executes(PhAndCoThermalCommands::executeBlueprintInfo))
                                .then(Commands.literal("consume")
                                        .executes(PhAndCoThermalCommands::executeBlueprintConsumeOffhand))
                                .then(Commands.literal("add_xp")
                                        .then(Commands.argument("xp", IntegerArgumentType.integer(1, 100000))
                                                .executes(PhAndCoThermalCommands::executeBlueprintAddXp)))
                                .then(Commands.literal("set_quality")
                                        .then(Commands.argument("quality", StringArgumentType.word())
                                                .suggests(BLUEPRINT_QUALITY_SUGGESTIONS)
                                                .executes(PhAndCoThermalCommands::executeBlueprintSetQuality)))
                        )
        );
    }

    private static int executeBlueprintInfo(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (!PhAndCoBlueprintMasterySystem.isOvergearedBlueprint(stack)) {
            stack = player.getOffhandItem();
        }
        if (!PhAndCoBlueprintMasterySystem.isOvergearedBlueprint(stack)) {
            ctx.getSource().sendFailure(Component.literal("Hold an Overgeared Blueprint in your main hand or off-hand."));
            return 0;
        }

        BlueprintData data = PhAndCoBlueprintMasterySystem.getOrCreateBlueprintData(stack);
        BlueprintQuality q = data.getQualityEnum();
        int partialXp = stack.getOrDefault(PhAndCoBlueprintMasterySystem.BLUEPRINT_STUDY_XP.get(), 0);
        int xpPerUse = PhAndCoBlueprintMasterySystem.getXpPerBlueprintUse(q);
        int reqUses = PhAndCoBlueprintMasterySystem.getUsesToNextLevel(q, data);

        ctx.getSource().sendSuccess(() -> Component.literal("=== Blueprint Arcane Study ===\n").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal("• Tool Type: " + data.toolType() + "\n").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("• Quality: " + q.getDisplayName() + "\n").withStyle(q.getColor()))
                .append(Component.literal("• Uses Progress: " + data.uses() + " / " + reqUses + "\n").withStyle(ChatFormatting.AQUA))
                .append(Component.literal("• Partial Study XP: " + partialXp + " / " + xpPerUse + " XP per Use").withStyle(ChatFormatting.GRAY)), false);
        return 1;
    }

    private static int executeBlueprintConsumeOffhand(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();

        ItemStack blueprint;
        ItemStack toolPart;
        if (PhAndCoBlueprintMasterySystem.isOvergearedBlueprint(mainHand)) {
            blueprint = mainHand;
            toolPart = offHand;
        } else if (PhAndCoBlueprintMasterySystem.isOvergearedBlueprint(offHand)) {
            blueprint = offHand;
            toolPart = mainHand;
        } else {
            ctx.getSource().sendFailure(Component.literal("Hold an Overgeared Blueprint in one hand and matching Tool Parts in the other."));
            return 0;
        }

        BlueprintData bpData = PhAndCoBlueprintMasterySystem.getOrCreateBlueprintData(blueprint);
        if (!PhAndCoBlueprintMasterySystem.isValidToolPartForBlueprint(toolPart, bpData)) {
            ctx.getSource().sendFailure(Component.literal("The held item is not a matching Tool Part for this Blueprint (" + bpData.toolType() + ")."));
            return 0;
        }
        if (!PhAndCoBlueprintMasterySystem.canBlueprintAdvance(blueprint)) {
            ctx.getSource().sendFailure(Component.literal("This Blueprint has already reached Masterwork quality!"));
            return 0;
        }

        int xpPerPart = PhAndCoBlueprintMasterySystem.calculateToolPartStudyXp(toolPart);
        int count = toolPart.getCount();
        int consumed = 0;
        int totalXp = 0;
        StudyOutcome lastOutcome = null;

        for (int i = 0; i < count; i++) {
            if (!PhAndCoBlueprintMasterySystem.canBlueprintAdvance(blueprint)) break;
            lastOutcome = PhAndCoBlueprintMasterySystem.applyStudyXpToBlueprint(blueprint, xpPerPart);
            if (lastOutcome.consumed()) {
                toolPart.shrink(1);
                consumed++;
                totalXp += xpPerPart;
            }
        }

        if (consumed > 0 && lastOutcome != null) {
            PhAndCoBlueprintMasterySystem.playArcaneStudyEffects(player.level(), player.blockPosition(), lastOutcome.leveledUp(), lastOutcome.newQuality() == BlueprintQuality.MASTER);
            int finalConsumed = consumed;
            int finalTotalXp = totalXp;
            BlueprintQuality finalQ = lastOutcome.newQuality();
            ctx.getSource().sendSuccess(() -> Component.literal("✦ Sacrificed " + finalConsumed + " Tool Part(s) for +" + finalTotalXp + " Study XP -> Quality: " + finalQ.getDisplayName())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return 1;
        }
        return 0;
    }

    private static int executeBlueprintAddXp(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (!PhAndCoBlueprintMasterySystem.isOvergearedBlueprint(stack)) {
            stack = player.getOffhandItem();
        }
        if (!PhAndCoBlueprintMasterySystem.isOvergearedBlueprint(stack)) {
            ctx.getSource().sendFailure(Component.literal("Hold an Overgeared Blueprint in your main hand or off-hand."));
            return 0;
        }

        int xp = IntegerArgumentType.getInteger(ctx, "xp");
        StudyOutcome outcome = PhAndCoBlueprintMasterySystem.applyStudyXpToBlueprint(stack, xp);
        PhAndCoBlueprintMasterySystem.playArcaneStudyEffects(player.level(), player.blockPosition(), outcome.leveledUp(), outcome.newQuality() == BlueprintQuality.MASTER);

        ctx.getSource().sendSuccess(() -> Component.literal("✦ Infused +" + xp + " Study XP into Blueprint -> Quality: " + outcome.newQuality().getDisplayName()
                        + " (" + outcome.currentUses() + " / " + outcome.targetUses() + " Uses)")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return 1;
    }

    private static int executeBlueprintSetQuality(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (!PhAndCoBlueprintMasterySystem.isOvergearedBlueprint(stack)) {
            stack = player.getOffhandItem();
        }
        if (!PhAndCoBlueprintMasterySystem.isOvergearedBlueprint(stack)) {
            ctx.getSource().sendFailure(Component.literal("Hold an Overgeared Blueprint in your main hand or off-hand."));
            return 0;
        }

        String qId = StringArgumentType.getString(ctx, "quality").toLowerCase(Locale.ROOT);
        BlueprintQuality targetQ = BlueprintQuality.fromString(qId);
        if (targetQ == null) {
            ctx.getSource().sendFailure(Component.literal("Invalid quality. Choose one of: poor, well, expert, perfect, master"));
            return 0;
        }

        BlueprintData oldData = PhAndCoBlueprintMasterySystem.getOrCreateBlueprintData(stack);
        BlueprintData newData = new BlueprintData(targetQ.getId(), oldData.toolType(), 0);
        stack.set(ModComponents.BLUEPRINT_DATA, newData);
        stack.remove(PhAndCoBlueprintMasterySystem.BLUEPRINT_STUDY_XP.get());
        if (targetQ == BlueprintQuality.MASTER) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        } else {
            stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }

        PhAndCoBlueprintMasterySystem.playArcaneStudyEffects(player.level(), player.blockPosition(), true, targetQ == BlueprintQuality.MASTER);
        ctx.getSource().sendSuccess(() -> Component.literal("✦ Blueprint quality set to " + targetQ.getDisplayName())
                .withStyle(targetQ.getColor()), true);
        return 1;
    }

    private static int executeSetTemp(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("Segure um item na mão principal."));
            return 0;
        }

        float temp = FloatArgumentType.getFloat(ctx, "celsius");
        PhAndCoThermalSystem.applyTemperature(stack, temp);
        int rgb = PhAndCoThermalSystem.getColdSweatTemperatureColor(temp);

        ctx.getSource().sendSuccess(() -> Component.literal("Temperatura definida para ")
                .append(Component.literal(String.format(Locale.ROOT, "%.1f °C", temp))
                        .withStyle(Style.EMPTY.withColor(rgb).withBold(true))), true);
        return 1;
    }

    private static int executeAddTemp(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("Segure um item na mão principal."));
            return 0;
        }

        float delta = FloatArgumentType.getFloat(ctx, "delta");
        ItemThermalData current = stack.get(PhAndCoThermalSystem.componentType());
        float base = current != null ? current.temperature() : PhAndCoThermalSystem.DEFAULT_AMBIENT_CELSIUS;
        float next = Math.max(PhAndCoThermalSystem.ABSOLUTE_ZERO_CELSIUS, base + delta);

        PhAndCoThermalSystem.applyTemperature(stack, next);
        int rgb = PhAndCoThermalSystem.getColdSweatTemperatureColor(next);

        ctx.getSource().sendSuccess(() -> Component.literal("Temperatura ajustada para ")
                .append(Component.literal(String.format(Locale.ROOT, "%.1f °C", next))
                        .withStyle(Style.EMPTY.withColor(rgb).withBold(true))), true);
        return 1;
    }

    private static int executeApplyStationMax(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("Segure um item na mão principal."));
            return 0;
        }

        String profileId = StringArgumentType.getString(ctx, "profile");
        ThermalStationProfile station = ThermalStationProfile.fromId(profileId);
        float target = station.minSupportedTemp() < 0 ? station.minSupportedTemp() : station.maxSupportedTemp();

        PhAndCoThermalSystem.applyTemperature(stack, target);
        int rgb = PhAndCoThermalSystem.getColdSweatTemperatureColor(target);

        ctx.getSource().sendSuccess(() -> Component.literal("Limite da estação [" + station.id() + "] aplicado: ")
                .append(Component.literal(String.format(Locale.ROOT, "%.1f °C", target))
                        .withStyle(Style.EMPTY.withColor(rgb).withBold(true))), true);
        return 1;
    }

    private static int executeArtificialQuench(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("Segure um item na mão principal."));
            return 0;
        }

        float temp = FloatArgumentType.getFloat(ctx, "celsius");
        String liquidArg = StringArgumentType.getString(ctx, "liquid").toLowerCase(Locale.ROOT);

        String mediumId;
        switch (liquidArg) {
            case "oil" -> mediumId = PhAndCoTemperSystem.MEDIUM_OIL;
            case "brine" -> mediumId = PhAndCoTemperSystem.MEDIUM_BRINE;
            case "air", "forced_air" -> mediumId = PhAndCoTemperSystem.MEDIUM_FORCED_AIR;
            default -> mediumId = PhAndCoTemperSystem.MEDIUM_WATER;
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            PhAndCoTemperSystem.processQuenching(stack, temp, mediumId, serverLevel, player.blockPosition());
        }

        ctx.getSource().sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "Têmpera artificial aplicada a %.1f °C no meio [%s].", temp, mediumId))
                .withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int executeInfo(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("Segure um item na mão principal."));
            return 0;
        }

        ItemThermalData data = stack.get(PhAndCoThermalSystem.componentType());
        if (data == null) {
            ctx.getSource().sendSuccess(() -> Component.literal("Este item está em equilíbrio ambiente (sem componente térmico ativo).")
                    .withStyle(ChatFormatting.GRAY), false);
            return 1;
        }

        int rgb = PhAndCoThermalSystem.getColdSweatTemperatureColor(data.temperature());
        ChatFormatting workColor = data.isWithinWorkingRange() ? ChatFormatting.GREEN : ChatFormatting.RED;

        ctx.getSource().sendSuccess(() -> Component.literal("=== Diagnóstico Térmico PH&CO ===\n")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.literal(String.format(Locale.ROOT, "• Temperatura Atual: %.1f °C\n", data.temperature()))
                        .withStyle(Style.EMPTY.withColor(rgb)))
                .append(Component.literal(String.format(Locale.ROOT, "• Janela de Trabalho: [%.1f °C até %.1f °C] (%s)\n",
                                data.minWorkingTemp(), data.maxWorkingTemp(),
                                data.isWithinWorkingRange() ? "APTO" : "FORA DA FAIXA"))
                        .withStyle(workColor))
                .append(Component.literal(String.format(Locale.ROOT, "• Buffer Perfeito (Graça): %d ticks\n",
                        data.gracePeriodTicks())))
                .append(Component.literal(String.format(Locale.ROOT, "• Limiar de Transição: %.1f °C", data.transitionThreshold()))
                        .withStyle(ChatFormatting.GRAY)), false);
        return 1;
    }

    private static int executeClear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("Segure um item na mão principal."));
            return 0;
        }

        stack.remove(PhAndCoThermalSystem.componentType());
        ctx.getSource().sendSuccess(() -> Component.literal("Componente térmico removido do item.").withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }
}
