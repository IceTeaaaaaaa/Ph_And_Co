package com.bruno.ph_and_co.client;

import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class PhAndCoThermalClient {

    private static final DustParticleOptions CRYO_MIST_CYAN =
            new DustParticleOptions(new Vector3f(0.35f, 0.90f, 1.0f), 0.65f);
    private static final DustParticleOptions CRYO_MIST_WHITE =
            new DustParticleOptions(new Vector3f(0.88f, 0.97f, 1.0f), 0.75f);

    private static BlockPos lastInteractedFurnacePos = null;


    // '.' = Vazio/Transparente
    // '1' = Sombra
    // '2' = Medios
    // '3' = Brilho

    // Floco 15x15
    private static final String[] SNOWFLAKE_PIXEL_ART = {
            ".......3.......",
            ".....3.3.1.....",
            ".3....321....3.",
            "33.2...2...2.21",
            "..32..121..23..",
            ".223.12321.311.",
            "...1123.3211...",
            "....23...32....",
            "...1123.3211...",
            ".223.12321.322.",
            "..31..121..23..",
            "32.1...1...1.32",
            ".1....211....1.",
            ".....2.1.1.....",
            ".......1......."
    };

    // Seta 24x16
    private static final String[] ARROW_PIXEL_ART = {
            "...............3........",
            "...............33.......",
            "...............333......",
            "...............3333.....",
            "...............33333....",
            "...............333333...",
            "3333333333333333333333..",
            "33333333333333333333333.",
            "33333333333333333333332.",
            "2222222222222223333332..",
            "...............333332...",
            "...............33332....",
            "...............3332.....",
            "...............332......",
            "...............32.......",
            "...............2........"
    };

    private PhAndCoThermalClient() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(PhAndCoThermalClient::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(PhAndCoThermalClient::onScreenRenderPost);
        NeoForge.EVENT_BUS.addListener(PhAndCoThermalClient::onClientTick);
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            lastInteractedFurnacePos = event.getPos().immutable();
        }
    }

    // =========================================================================
    // RENDERIZAÇÃO PRINCIPAL DO HUD DA FORNALHA
    // =========================================================================
    private static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractFurnaceScreen<?> screen)) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        BlockPos pos = lastInteractedFurnacePos;
        if (pos == null && mc.hitResult instanceof BlockHitResult bhr) {
            pos = bhr.getBlockPos();
        }

        float ambientTemp = PhAndCoThermalSystem.DEFAULT_AMBIENT_CELSIUS;
        float currentTemp = ambientTemp;
        float fuelDelta = 0.0f;
        boolean lastFuelWasCold = false;
        float maxCap = 1000.0f;
        float minCap = -80.0f;

        if (pos != null) {
            ambientTemp = PhAndCoThermalSystem.calculateAmbientTemperature(mc.level, pos, false, false, false);
            currentTemp = ambientTemp;
            BlockEntity be = mc.level.getBlockEntity(pos);
            if (be instanceof AbstractFurnaceBlockEntity furnace) {
                PhAndCoThermalSystem.ThermalStationProfile profile = PhAndCoThermalSystem.ThermalStationProfile.fromFurnace(furnace);
                maxCap = profile.maxSupportedTemp();
                minCap = profile.minSupportedTemp();

                CompoundTag nbt = furnace.getPersistentData();
                if (nbt.contains(PhAndCoThermalSystem.NBT_FURNACE_TEMP)) {
                    currentTemp = nbt.getFloat(PhAndCoThermalSystem.NBT_FURNACE_TEMP);
                }
                if (nbt.contains(PhAndCoThermalSystem.NBT_FURNACE_FUEL_DELTA)) {
                    fuelDelta = nbt.getFloat(PhAndCoThermalSystem.NBT_FURNACE_FUEL_DELTA);
                }
                if (nbt.contains(PhAndCoThermalSystem.NBT_LAST_FUEL_WAS_COLD)) {
                    lastFuelWasCold = nbt.getBoolean(PhAndCoThermalSystem.NBT_LAST_FUEL_WAS_COLD);
                }
            }
        }

        boolean isActivelyHeating = fuelDelta > 0.0f;
        boolean showColdSilhouette = !isActivelyHeating && (
                fuelDelta < 0.0f
                        || currentTemp < ambientTemp - 0.5f
                        || ambientTemp <= 0.0f
                        || lastFuelWasCold
        );

        int guiLeft = screen.getGuiLeft();
        int guiTop = screen.getGuiTop();
        GuiGraphics g = event.getGuiGraphics();

        // Salva a configuração atual de Blend do RenderSystem
        RenderSystem.enableBlend();

        if (showColdSilhouette) {
            float litProgress = (fuelDelta < 0.0f) ? Mth.clamp(screen.getMenu().getLitProgress(), 0.0f, 1.0f) : 0.0f;
            int flameX = guiLeft + 56;
            int flameY = guiTop + 36;

            int snowSize = SNOWFLAKE_PIXEL_ART.length;
            g.fill(flameX, flameY, flameX + snowSize, flameY + snowSize, 0xFFC6C6C6);

            int litRows = Math.round(litProgress * snowSize);
            drawPixelArtSnowflake(g, flameX, flameY, litRows);

            float burnProgress = Mth.clamp(screen.getMenu().getBurnProgress(), 0.0f, 1.0f);
            if (burnProgress > 0.0f) {
                int arrowWidth = Mth.ceil(burnProgress * 24.0f);
                drawPixelArtColdArrow(g, guiLeft + 79, guiTop + 34, arrowWidth);
            }
        }

        // BARRA LATERAL
        int barX = guiLeft + 44;
        int barY = guiTop + 18;
        int barWidth = 6;
        int barHeight = 50;

        g.fill(barX - 1, barY - 1, barX + barWidth + 1, barY + barHeight + 1, 0xFF373737);
        g.fill(barX, barY, barX + barWidth, barY + barHeight, 0xFF1A1A1A);

        boolean isColdBar = currentTemp < ambientTemp - 0.25f || (showColdSilhouette && currentTemp <= 0.0f);

        if (isColdBar) {
            float refTopTemp = Math.max(ambientTemp, 0.0f);
            float coldSpan = Math.max(1.0f, refTopTemp - minCap);
            float ratio = Mth.clamp((refTopTemp - currentTemp) / coldSpan, 0.0f, 1.0f);
            int fillHeight = Math.round(ratio * barHeight);
            int rgb = (currentTemp < 0.0f ? PhAndCoThermalSystem.getColdSweatTemperatureColor(currentTemp) : 0x00B4D8) | 0xFF000000;

            if (fillHeight > 0) {
                g.fill(barX, barY, barX + barWidth, barY + fillHeight, rgb);
            }
        } else {
            float hotSpan = Math.max(1.0f, maxCap - ambientTemp);
            float ratio = Mth.clamp((currentTemp - ambientTemp) / hotSpan, 0.0f, 1.0f);
            int fillHeight = Math.round(ratio * barHeight);
            int rgb = PhAndCoThermalSystem.getColdSweatTemperatureColor(currentTemp) | 0xFF000000;

            if (fillHeight > 0) {
                g.fill(barX, barY + (barHeight - fillHeight), barX + barWidth, barY + barHeight, rgb);
            }
        }

        RenderSystem.disableBlend();

        // TOOLTIP
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        if (mouseX >= barX - 1 && mouseX <= barX + barWidth + 1 && mouseY >= barY - 1 && mouseY <= barY + barHeight + 1) {
            int textRgb = isColdBar && currentTemp >= 0.0f ? 0x00E5FF : PhAndCoThermalSystem.getColdSweatTemperatureColor(currentTemp);
            List<Component> lines = List.of(
                    Component.literal(String.format(Locale.ROOT, "%.0f °C (Ambiente: %.0f °C)", currentTemp, ambientTemp))
                            .withStyle(Style.EMPTY.withColor(textRgb).withBold(true)),
                    Component.literal(String.format(Locale.ROOT, "Limites da Estação: %.0f °C a %.0f °C", minCap, maxCap))
                            .withStyle(ChatFormatting.GRAY)
            );
            g.renderTooltip(mc.font, lines, Optional.empty(), mouseX, mouseY);
        }
    }

    private static void drawPixelArtSnowflake(GuiGraphics g, int startX, int startY, int litRowsFromTop) {
        int height = SNOWFLAKE_PIXEL_ART.length;
        for (int row = 0; row < height; row++) {
            String line = SNOWFLAKE_PIXEL_ART[row];
            boolean isRowLit = row < litRowsFromTop;

            for (int col = 0; col < line.length(); col++) {
                char ch = line.charAt(col);
                if (ch == '.') continue;

                int color;
                if (isRowLit) {
                    color = switch (ch) {
                        case '3' -> 0xFFCAF0F8;
                        case '2' -> 0xFF00E5FF;
                        default  -> 0xFF0096C7;
                    };
                } else {
                    boolean isInnerShadow = (row == 0) ||  (SNOWFLAKE_PIXEL_ART[row - 1].charAt(col) == '.');
                    color = isInnerShadow ? 0xFF555555 : 0xFF8B8B8B;
                }
                g.fill(startX + col, startY + row, startX + col + 1, startY + row + 1, color);
            }
        }
    }

    private static void drawPixelArtColdArrow(GuiGraphics g, int startX, int startY, int maxWidth) {
        int clampedWidth = Mth.clamp(maxWidth, 0, 24);
        for (int row = 0; row < ARROW_PIXEL_ART.length; row++) {
            String line = ARROW_PIXEL_ART[row];
            for (int col = 0; col < Math.min(clampedWidth, line.length()); col++) {
                char ch = line.charAt(col);
                if (ch == '.') continue;

                int color = switch (ch) {
                    case '3' -> 0xFFCAF0F8;
                    case '2' -> 0xFF00E5FF;
                    default  -> 0xFF0077B6;
                };
                g.fill(startX + col, startY + row, startX + col + 1, startY + row + 1, color);
            }
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;

        RandomSource rand = mc.level.random;
        BlockPos playerPos = mc.player.blockPosition();
        int radius = 10;

        for (BlockPos pos : BlockPos.betweenClosed(
                playerPos.offset(-radius, -5, -radius),
                playerPos.offset(radius, 5, radius))) {
            BlockState state = mc.level.getBlockState(pos);
            if (!(state.getBlock() instanceof AbstractFurnaceBlock)) continue;

            if (!(mc.level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace)) continue;
            CompoundTag nbt = furnace.getPersistentData();
            float fuelDelta = nbt.getFloat(PhAndCoThermalSystem.NBT_FURNACE_FUEL_DELTA);

            if (fuelDelta >= -0.01f) continue;

            // Taxa igual ao animateTick do Vanilla (8% de chance por tick = ~1.5 vez por segundo)
            if (rand.nextFloat() < 0.08f) {
                Direction dir = state.getValue(AbstractFurnaceBlock.FACING);
                Direction.Axis axis = dir.getAxis();
                double cx = pos.getX() + 0.5D;
                double cy = pos.getY();
                double cz = pos.getZ() + 0.5D;
                double offsetH = rand.nextDouble() * 0.52D - 0.26D;
                double frontX = axis == Direction.Axis.X ? (double) dir.getStepX() * 0.52D : offsetH;
                double frontY = (rand.nextDouble() * 5.0D + 2.0D) / 16.0D;
                double frontZ = axis == Direction.Axis.Z ? (double) dir.getStepZ() * 0.52D : offsetH;

                // Escolhe APENAS UMA partícula sutil na frente por vez (floco OU névoa azul pequena)
                if (rand.nextBoolean()) {
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE,
                            cx + frontX, cy + frontY, cz + frontZ,
                            0.0D, -0.008D, 0.0D);
                } else {
                    mc.level.addParticle(CRYO_MIST_CYAN,
                            cx + frontX, cy + frontY, cz + frontZ,
                            0.0D, -0.005D, 0.0D);
                }

                // Fumaça leve no topo apenas metade das vezes
                if (rand.nextBoolean()) {
                    double topY = (state.getBlock() instanceof SmokerBlock) ? cy + 1.02D : cy + 0.85D;
                    mc.level.addParticle(
                            rand.nextBoolean() ? ParticleTypes.WHITE_SMOKE : CRYO_MIST_WHITE,
                            cx + frontX * 0.3D, topY, cz + frontZ * 0.3D,
                            0.0D, 0.015D, 0.0D);
                }
            }
        }
    }

}