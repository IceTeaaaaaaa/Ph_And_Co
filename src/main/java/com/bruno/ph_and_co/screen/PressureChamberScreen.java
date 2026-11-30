package com.bruno.ph_and_co.screen;

import com.bruno.ph_and_co.blockentity.HeavyTankBlockEntity;
import com.bruno.ph_and_co.blockentity.HeavyTankBlockEntity.ChamberPortMode;
import com.bruno.ph_and_co.blockentity.HeavyTankBlockEntity.MeltingSpec;
import com.bruno.ph_and_co.menu.PressureChamberMenu;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class PressureChamberScreen extends AbstractContainerScreen<PressureChamberMenu> {

    private static final ResourceLocation FURNACE_GUI =
            ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");

    private static final int SLIDER_OFFSET_X = 42;
    private static final int SLIDER_OFFSET_Y = 56;
    private static final int SLIDER_WIDTH = 100;
    private static final int SLIDER_HEIGHT = 12;

    private static final float MIN_TEMP = HeavyTankBlockEntity.MIN_PRESSURE_CHAMBER_TEMP; // 700 °C
    private static final float MAX_TEMP = HeavyTankBlockEntity.MAX_PRESSURE_CHAMBER_TEMP; // 2500 °C
    private static final float TEMP_SPAN = MAX_TEMP - MIN_TEMP; // 1800 °C
    private static final int MAX_SLIDER_STEPS = 72; // 72 * 25°C = 1800°C (700°C .. 2500°C)

    // Interactive 3D Multiblock Port Configurator Side Panel
    private static final int PANEL_OFFSET_X = 179;
    private static final int PANEL_OFFSET_Y = 0;
    private static final int PANEL_WIDTH = 132;
    private static final int PANEL_HEIGHT = 166;

    private boolean isDraggingSlider = false;
    private int lastSentSliderStep = -1;

    private boolean showPortPanel = true;
    private float viewYawDeg = 42.0f;
    private float viewPitchDeg = 28.0f;
    private boolean isOrbiting3D = false;

    private record ProjectedBlock(
            int memberIndex,
            BlockPos worldPos,
            int relX,
            int relY,
            int relZ,
            boolean isBurner,
            ChamberPortMode mode,
            float screenX,
            float screenY,
            float depth,
            int boxHalfSize
    ) {}

    public PressureChamberScreen(PressureChamberMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 34;
        this.titleLabelY = 5;
        this.inventoryLabelY = 72;
        this.isDraggingSlider = false;
        this.lastSentSliderStep = -1;
        this.isOrbiting3D = false;
    }

    private void updateSliderFromMouse(double mouseX) {
        int x = (this.width - this.imageWidth) / 2;
        int trackLeft = x + SLIDER_OFFSET_X + 3;
        int trackRight = x + SLIDER_OFFSET_X + SLIDER_WIDTH - 3;
        float ratio = Mth.clamp((float) ((mouseX - trackLeft) / (double) Math.max(1, trackRight - trackLeft)), 0.0f, 1.0f);
        int step = Mth.clamp(Math.round(ratio * MAX_SLIDER_STEPS), 0, MAX_SLIDER_STEPS);

        if (step != this.lastSentSliderStep) {
            this.lastSentSliderStep = step;
            sendSliderStep(step);
        }
    }

    private void sendSliderStep(int step) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            int clamped = Mth.clamp(step, 0, MAX_SLIDER_STEPS);
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 10 + clamped);
        }
    }

    private List<ProjectedBlock> computeProjectedBlocks(HeavyTankBlockEntity controller, int panelX, int panelY) {
        List<ProjectedBlock> result = new ArrayList<>();
        if (controller == null) return result;

        List<BlockPos> members = controller.getMemberBlockPositions();
        if (members.isEmpty()) return result;

        BlockPos origin = controller.getBlockPos();
        int maxX = 0, maxY = 0, maxZ = 0;
        for (BlockPos pos : members) {
            maxX = Math.max(maxX, pos.getX() - origin.getX());
            maxY = Math.max(maxY, pos.getY() - origin.getY());
            maxZ = Math.max(maxZ, pos.getZ() - origin.getZ());
        }

        float centerX = maxX * 0.5f;
        float centerY = (maxY - 0.5f) * 0.5f;
        float centerZ = maxZ * 0.5f;

        int maxDim = Math.max(2, Math.max(maxX + 1, Math.max(maxY + 2, maxZ + 1)));
        float scale = Mth.clamp(56.0f / maxDim, 10.0f, 20.0f);
        int boxHalf = Math.max(6, Math.round(scale * 0.44f));

        float viewportCenterX = panelX + PANEL_WIDTH * 0.5f;
        float viewportCenterY = panelY + 78.0f;

        float yawRad = (float) Math.toRadians(this.viewYawDeg);
        float pitchRad = (float) Math.toRadians(this.viewPitchDeg);
        float cosY = Mth.cos(yawRad);
        float sinY = Mth.sin(yawRad);
        float cosP = Mth.cos(pitchRad);
        float sinP = Mth.sin(pitchRad);

        // 1. Project Blaze Burners under the base layer (relY = -1)
        for (int dx = 0; dx <= maxX; dx++) {
            for (int dz = 0; dz <= maxZ; dz++) {
                BlockPos burnerPos = origin.offset(dx, -1, dz);
                float rx = dx - centerX;
                float ry = -1.0f - centerY;
                float rz = dz - centerZ;

                float x1 = rx * cosY - rz * sinY;
                float z1 = rx * sinY + rz * cosY;
                float y2 = ry * cosP - z1 * sinP;
                float depth = ry * sinP + z1 * cosP;

                float sx = viewportCenterX + x1 * scale;
                float sy = viewportCenterY - y2 * scale;
                result.add(new ProjectedBlock(-1, burnerPos, dx, -1, dz, true, ChamberPortMode.DEFAULT, sx, sy, depth, boxHalf - 1));
            }
        }

        // 2. Project Heavy Tank Chamber blocks
        for (int i = 0; i < members.size(); i++) {
            BlockPos pos = members.get(i);
            int dx = pos.getX() - origin.getX();
            int dy = pos.getY() - origin.getY();
            int dz = pos.getZ() - origin.getZ();

            float rx = dx - centerX;
            float ry = dy - centerY;
            float rz = dz - centerZ;

            float x1 = rx * cosY - rz * sinY;
            float z1 = rx * sinY + rz * cosY;
            float y2 = ry * cosP - z1 * sinP;
            float depth = ry * sinP + z1 * cosP;

            float sx = viewportCenterX + x1 * scale;
            float sy = viewportCenterY - y2 * scale;
            ChamberPortMode mode = controller.getPortMode(pos);
            result.add(new ProjectedBlock(i, pos, dx, dy, dz, false, mode, sx, sy, depth, boxHalf));
        }

        // Sort back-to-front by depth for Painter's algorithm rendering
        result.sort(Comparator.comparingDouble(ProjectedBlock::depth));
        return result;
    }

    private ProjectedBlock findHoveredChamberBlock(List<ProjectedBlock> projected, double mouseX, double mouseY) {
        // Iterate front-to-back (reverse of render order) so closest block to camera wins hit-test
        for (int i = projected.size() - 1; i >= 0; i--) {
            ProjectedBlock b = projected.get(i);
            if (b.isBurner()) continue;
            int hs = b.boxHalfSize();
            if (mouseX >= b.screenX() - hs && mouseX <= b.screenX() + hs
                    && mouseY >= b.screenY() - hs && mouseY <= b.screenY() + hs) {
                return b;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        // 0. Check click on "I/O Ports" toggle button at top-right of main GUI (x + 134, y + 4, 35x10)
        int ioBtnX = x + 134;
        int ioBtnY = y + 4;
        int ioBtnW = 35;
        int ioBtnH = 10;
        if (button == 0 && mouseX >= ioBtnX && mouseX <= ioBtnX + ioBtnW
                && mouseY >= ioBtnY && mouseY <= ioBtnY + ioBtnH) {
            this.showPortPanel = !this.showPortPanel;
            return true;
        }

        // 0b. Check click inside 3D Multiblock Port Configurator Panel
        if (this.showPortPanel && this.minecraft != null && this.minecraft.player != null) {
            int panelX = x + PANEL_OFFSET_X;
            int panelY = y + PANEL_OFFSET_Y;
            if (mouseX >= panelX && mouseX <= panelX + PANEL_WIDTH
                    && mouseY >= panelY && mouseY <= panelY + PANEL_HEIGHT) {

                // Check "Reset" button at (panelX + 86, panelY + 148, 40x12)
                int rstX = panelX + 86;
                int rstY = panelY + 148;
                if (button == 0 && mouseX >= rstX && mouseX <= rstX + 40
                        && mouseY >= rstY && mouseY <= rstY + 12) {
                    if (this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 99);
                    }
                    return true;
                }

                // Check click on a 3D projected chamber block
                HeavyTankBlockEntity controller = this.menu.getControllerBE(this.minecraft.player);
                List<ProjectedBlock> projected = computeProjectedBlocks(controller, panelX, panelY);
                ProjectedBlock hovered = findHoveredChamberBlock(projected, mouseX, mouseY);
                if (button == 0 && hovered != null && hovered.memberIndex() >= 0) {
                    if (this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(
                                this.menu.containerId,
                                100 + hovered.memberIndex()
                        );
                    }
                    return true;
                }

                // Otherwise start 3D camera orbit drag inside the viewport
                this.isOrbiting3D = true;
                return true;
            }
        }

        // 1. Check click on Temperature Slider (x + 42, y + 56, 100x12)
        int sliderX = x + SLIDER_OFFSET_X;
        int sliderY = y + SLIDER_OFFSET_Y;
        if (button == 0 && mouseX >= sliderX && mouseX <= sliderX + SLIDER_WIDTH
                && mouseY >= sliderY && mouseY <= sliderY + SLIDER_HEIGHT) {
            this.isDraggingSlider = true;
            this.lastSentSliderStep = -1;
            updateSliderFromMouse(mouseX);
            return true;
        }

        // 2. Also allow clicking directly on the vertical Temperature Bar (x + 30, y + 17, 8x52) to set target temp
        int barX = x + 30;
        int barY = y + 17;
        int barW = 8;
        int barH = 52;
        if (button == 0 && mouseX >= barX - 1 && mouseX <= barX + barW + 1
                && mouseY >= barY - 1 && mouseY <= barY + barH + 1) {
            float ratio = Mth.clamp((float) ((barY + barH - mouseY) / (double) barH), 0.0f, 1.0f);
            float clickedTemp = Mth.clamp(ratio * MAX_TEMP, MIN_TEMP, MAX_TEMP);
            int step = Mth.clamp(Math.round((clickedTemp - MIN_TEMP) / 25.0f), 0, MAX_SLIDER_STEPS);
            sendSliderStep(step);
            return true;
        }

        // 3. Check click on Molten Liquid Output Tank (x + 148, y + 17, 16x52)
        int moltenX = x + 148;
        int moltenY = y + 17;
        int moltenW = 16;
        int moltenH = 52;
        if (mouseX >= moltenX - 1 && mouseX <= moltenX + moltenW + 1
                && mouseY >= moltenY - 1 && mouseY <= moltenY + moltenH + 1) {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                int buttonId = hasShiftDown() ? 7 : 6;
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.isDraggingSlider && button == 0) {
            updateSliderFromMouse(mouseX);
            return true;
        }
        if (this.isOrbiting3D) {
            this.viewYawDeg = (this.viewYawDeg + (float) dragX * 1.35f) % 360.0f;
            this.viewPitchDeg = Mth.clamp(this.viewPitchDeg + (float) dragY * 1.1f, -55.0f, 65.0f);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.isDraggingSlider && button == 0) {
            this.isDraggingSlider = false;
            return true;
        }
        if (this.isOrbiting3D) {
            this.isOrbiting3D = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        int sliderX = x + SLIDER_OFFSET_X;
        int sliderY = y + SLIDER_OFFSET_Y;
        int barX = x + 30;
        int barY = y + 17;

        boolean overSlider = mouseX >= sliderX && mouseX <= sliderX + SLIDER_WIDTH
                && mouseY >= sliderY && mouseY <= sliderY + SLIDER_HEIGHT;
        boolean overTempBar = mouseX >= barX - 1 && mouseX <= barX + 9
                && mouseY >= barY - 1 && mouseY <= barY + 53;

        if ((overSlider || overTempBar) && scrollY != 0) {
            int dir = scrollY > 0 ? 1 : -1;
            int stepDelta = hasShiftDown() ? 4 : 1; // 100°C with Shift, 25°C normal
            int currentStep = Mth.clamp(Math.round((this.menu.getTargetTemp() - MIN_TEMP) / 25.0f), 0, MAX_SLIDER_STEPS);
            int nextStep = Mth.clamp(currentStep + dir * stepDelta, 0, MAX_SLIDER_STEPS);
            sendSliderStep(nextStep);
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);

        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        // "I/O Ports" toggle button tooltip
        int ioBtnX = x + 134;
        int ioBtnY = y + 4;
        if (mouseX >= ioBtnX && mouseX <= ioBtnX + 35 && mouseY >= ioBtnY && mouseY <= ioBtnY + 10) {
            List<Component> lines = List.of(
                    Component.literal("3D Chamber Port Configurator").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal("Click to toggle the interactive 3D I/O panel").withStyle(ChatFormatting.GRAY)
            );
            g.renderTooltip(this.font, lines, Optional.empty(), mouseX, mouseY);
        }

        // 3D Port Panel tooltips
        if (this.showPortPanel && this.minecraft != null && this.minecraft.player != null) {
            int panelX = x + PANEL_OFFSET_X;
            int panelY = y + PANEL_OFFSET_Y;
            HeavyTankBlockEntity controller = this.menu.getControllerBE(this.minecraft.player);
            List<ProjectedBlock> projected = computeProjectedBlocks(controller, panelX, panelY);
            ProjectedBlock hovered = findHoveredChamberBlock(projected, mouseX, mouseY);
            if (hovered != null) {
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal(String.format(Locale.ROOT, "Chamber Block [%d, %d, %d]",
                        hovered.relX(), hovered.relY(), hovered.relZ()))
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
                lines.add(Component.literal("Mode: " + hovered.mode().displayName())
                        .withStyle(Style.EMPTY.withColor(hovered.mode().colorArgb() & 0x00FFFFFF).withBold(true)));
                switch (hovered.mode()) {
                    case DEFAULT -> lines.add(Component.literal("Accepts Cold Water In; drains Hot Water & Molten Out").withStyle(ChatFormatting.GRAY));
                    case WATER_INLET -> lines.add(Component.literal("Dedicated Cold Water Inlet (blocks fluid extraction)").withStyle(ChatFormatting.AQUA));
                    case HOT_WATER_OUTLET -> lines.add(Component.literal("Dedicated Hot Water Outlet (for Radiator loop)").withStyle(ChatFormatting.GOLD));
                    case MOLTEN_OUTLET -> lines.add(Component.literal("Dedicated Molten Liquid & Heated Item Outlet").withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                lines.add(Component.literal("Left-Click to cycle port mode").withStyle(ChatFormatting.YELLOW));
                lines.add(Component.literal("Drag background to rotate 3D view").withStyle(ChatFormatting.DARK_GRAY));
                g.renderTooltip(this.font, lines, Optional.empty(), mouseX, mouseY);
            }
        }

        // Temperature bar & slider tooltip
        int barX = x + 30;
        int barY = y + 17;
        int barW = 8;
        int barH = 52;
        int sliderX = x + SLIDER_OFFSET_X;
        int sliderY = y + SLIDER_OFFSET_Y;

        boolean hoverTempBar = mouseX >= barX - 1 && mouseX <= barX + barW + 1 && mouseY >= barY - 1 && mouseY <= barY + barH + 1;
        boolean hoverSlider = mouseX >= sliderX && mouseX <= sliderX + SLIDER_WIDTH && mouseY >= sliderY && mouseY <= sliderY + SLIDER_HEIGHT;

        if (hoverTempBar || hoverSlider) {
            int cur = this.menu.getCurrentTemp();
            int target = this.menu.getTargetTemp();
            int rgb = PhAndCoThermalSystem.getColdSweatTemperatureColor(cur);
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(String.format(Locale.ROOT, "Chamber: %d °C / Target: %d °C", cur, target))
                    .withStyle(Style.EMPTY.withColor(rgb).withBold(true)));
            lines.add(Component.literal("Cooled Range: 700 °C -> 2500 °C")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("Requires Cold Water cooling to reach below 1350 °C")
                    .withStyle(ChatFormatting.AQUA));
            lines.add(Component.literal("Drag slider or scroll mouse wheel (Shift = ±100 °C)")
                    .withStyle(ChatFormatting.DARK_GRAY));
            g.renderTooltip(this.font, lines, Optional.empty(), mouseX, mouseY);
        }

        // Progress bar tooltip
        int arrowX = x + 73;
        int arrowY = y + 38;
        int arrowW = 30;
        int arrowH = 8;
        if (mouseX >= arrowX - 1 && mouseX <= arrowX + arrowW + 1 && mouseY >= arrowY - 2 && mouseY <= arrowY + arrowH + 2) {
            ItemStack inputStack = this.menu.slots.get(0).getItem();
            if (!inputStack.isEmpty()) {
                Optional<MeltingSpec> meltOpt = HeavyTankBlockEntity.resolveMeltingOutput(inputStack);
                int cur = this.menu.getCurrentTemp();
                int pct = (this.menu.getMaxProgress() > 0) ? (this.menu.getProgress() * 100 / this.menu.getMaxProgress()) : 0;
                List<Component> lines = new ArrayList<>();
                if (meltOpt.isPresent()) {
                    float mp = meltOpt.get().meltingPointCelsius();
                    String fluidName = getMoltenFluidDisplayName(meltOpt.get().fluidTypeId());
                    if (cur >= mp) {
                        lines.add(Component.literal("Melting into " + fluidName + " (" + pct + "%)")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    } else {
                        lines.add(Component.literal("Heating Item (" + pct + "%)")
                                .withStyle(ChatFormatting.YELLOW));
                        lines.add(Component.literal(String.format(Locale.ROOT, "Melts into %s at %.0f °C", fluidName, mp))
                                .withStyle(ChatFormatting.GRAY));
                    }
                } else {
                    lines.add(Component.literal("Heating Item (" + pct + "%)").withStyle(ChatFormatting.YELLOW));
                }
                g.renderTooltip(this.font, lines, Optional.empty(), mouseX, mouseY);
            }
        }

        // Coolant tank bar tooltip (shows shared capacity across the tank)
        int tankX = x + 10;
        int tankY = y + 17;
        int tankW = 16;
        int tankH = 52;
        if (mouseX >= tankX - 1 && mouseX <= tankX + tankW + 1 && mouseY >= tankY - 1 && mouseY <= tankY + tankH + 1) {
            int cold = this.menu.getColdWaterAmount();
            int hot = this.menu.getHotWaterAmount();
            int molten = this.menu.getMoltenAmount();
            int totalUsed = cold + hot + molten;
            int cap = this.menu.getTankCapacity();
            List<Component> lines = List.of(
                    Component.literal("Coolant Circulation (Shared Tank)").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
                    Component.literal("Cold Water (In): " + cold + " mB").withStyle(ChatFormatting.AQUA),
                    Component.literal("Hot Water (Out): " + hot + " mB").withStyle(ChatFormatting.GOLD),
                    Component.literal("Total Volume Used: " + totalUsed + " / " + cap + " mB").withStyle(ChatFormatting.YELLOW),
                    Component.literal("Pump Hot Water through a Radiator to cool & recycle!").withStyle(ChatFormatting.GRAY)
            );
            g.renderTooltip(this.font, lines, Optional.empty(), mouseX, mouseY);
        }

        // Molten Liquid Output Tank tooltip
        int moltenX = x + 148;
        int moltenY = y + 17;
        int moltenW = 16;
        int moltenH = 52;
        if (mouseX >= moltenX - 1 && mouseX <= moltenX + moltenW + 1 && mouseY >= moltenY - 1 && mouseY <= moltenY + moltenH + 1) {
            int moltenAmt = this.menu.getMoltenAmount();
            int moltenId = this.menu.getMoltenFluidTypeId();
            int totalUsed = this.menu.getColdWaterAmount() + this.menu.getHotWaterAmount() + moltenAmt;
            int cap = this.menu.getTankCapacity();
            String fluidName = getMoltenFluidDisplayName(moltenId);
            int color = getMoltenFluidColor(moltenId) & 0x00FFFFFF;

            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("Molten Liquid Output (Shared Tank)").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
            if (moltenAmt > 0 && moltenId != HeavyTankBlockEntity.MOLTEN_NONE) {
                lines.add(Component.literal(fluidName + ": " + moltenAmt + " mB")
                        .withStyle(Style.EMPTY.withColor(color)));
            } else {
                lines.add(Component.literal("Empty (0 mB)").withStyle(ChatFormatting.DARK_GRAY));
            }
            lines.add(Component.literal("Shared Tank Volume: " + totalUsed + " / " + cap + " mB")
                    .withStyle(ChatFormatting.YELLOW));
            lines.add(Component.literal("Melting Points: Brass 930°C | Silver 960°C | Gold 1060°C")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("Copper 1080°C | Glass 1400°C | Iron 1530°C | Steel 1700°C")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("Click with Empty Bucket to fill (1,000 mB) or pipe out")
                    .withStyle(ChatFormatting.YELLOW));
            lines.add(Component.literal("Shift-Click to flush tank")
                    .withStyle(ChatFormatting.DARK_GRAY));
            g.renderTooltip(this.font, lines, Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        // 1. Draw base container frame & player inventory slots from furnace.png
        g.blit(FURNACE_GUI, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // 2. Cleanly cover the vanilla furnace's mismatched upper slots, flame, and arrow area
        g.fill(x + 7, y + 15, x + 169, y + 71, 0xFFC6C6C6);

        // 2b. Draw "I/O" button in the top-right title bar (x + 134, y + 4, 35x10)
        int ioBtnX = x + 134;
        int ioBtnY = y + 4;
        boolean hoverIoBtn = mouseX >= ioBtnX && mouseX <= ioBtnX + 35 && mouseY >= ioBtnY && mouseY <= ioBtnY + 10;
        int ioBg = this.showPortPanel ? 0xFF3E5C76 : (hoverIoBtn ? 0xFF555555 : 0xFF3A3A3A);
        drawRecessedBox(g, ioBtnX, ioBtnY, 35, 10, ioBg);
        g.drawString(this.font, "3D I/O", ioBtnX + 4, ioBtnY + 1, 0xFFFFFFFF, false);

        int curTemp = this.menu.getCurrentTemp();
        int targetTemp = Mth.clamp(this.menu.getTargetTemp(), Math.round(MIN_TEMP), Math.round(MAX_TEMP));
        int tempColor = PhAndCoThermalSystem.getColdSweatTemperatureColor(curTemp) | 0xFF000000;
        int targetColor = PhAndCoThermalSystem.getColdSweatTemperatureColor(targetTemp) | 0xFF000000;

        // 3. Draw Digital Temperature Readout Header Box at (x + 42, y + 16, 100x13)
        int headerX = x + 42;
        int headerY = y + 16;
        int headerW = 100;
        int headerH = 13;
        drawRecessedBox(g, headerX, headerY, headerW, headerH, 0xFF141414);

        String tempText = curTemp + "°C / " + targetTemp + "°C";
        int textW = this.font.width(tempText);
        g.drawString(this.font, tempText, headerX + (headerW - textW) / 2, headerY + 3, tempColor, true);

        // 4. Draw 3D Item Slot Boxes for Input Slot (50, 34) and Output Slot (112, 34)
        drawSlotBox(g, x + 49, y + 33, 18, 18);
        drawSlotBox(g, x + 111, y + 33, 22, 22, true);

        // 5. Draw Clean Progress Bar between Input (50,34) and Output (112,34)
        int arrowX = x + 73;
        int arrowY = y + 38;
        int arrowW = 30;
        int arrowH = 8;
        drawRecessedBox(g, arrowX, arrowY, arrowW, arrowH, 0xFF262626);

        ItemStack inputStack = this.menu.slots.get(0).getItem();
        Optional<MeltingSpec> meltOpt = HeavyTankBlockEntity.resolveMeltingOutput(inputStack);
        boolean isMeltingMode = meltOpt.isPresent() && curTemp >= meltOpt.get().meltingPointCelsius();

        int progress = this.menu.getProgress();
        int maxProgress = this.menu.getMaxProgress();
        if (progress > 0 && maxProgress > 0) {
            int filledW = Mth.clamp((progress * (arrowW - 2)) / maxProgress, 0, arrowW - 2);
            int barColor = isMeltingMode ? getMoltenFluidColor(meltOpt.get().fluidTypeId()) : tempColor;
            if (filledW > 0) {
                g.fill(arrowX + 1, arrowY + 1, arrowX + 1 + filledW, arrowY + arrowH - 1, barColor);
            }
        }

        // 6. Draw Temperature Control Slider at (x + 42, y + 56, 100x12) [700°C .. 2500°C]
        int sliderX = x + SLIDER_OFFSET_X;
        int sliderY = y + SLIDER_OFFSET_Y;
        drawRecessedBox(g, sliderX, sliderY, SLIDER_WIDTH, SLIDER_HEIGHT, 0xFF1A1A1A);

        float sliderRatio = Mth.clamp((targetTemp - MIN_TEMP) / TEMP_SPAN, 0.0f, 1.0f);
        int fillW = Math.round(sliderRatio * (SLIDER_WIDTH - 2));
        if (fillW > 0) {
            g.fill(sliderX + 1, sliderY + 1, sliderX + 1 + fillW, sliderY + SLIDER_HEIGHT - 1, (targetColor & 0x00FFFFFF) | 0x66000000);
        }

        int[] tickTemps = new int[]{1000, 1500, 2000};
        for (int tt : tickTemps) {
            float tr = (tt - MIN_TEMP) / TEMP_SPAN;
            int tickX = sliderX + 1 + Math.round(tr * (SLIDER_WIDTH - 3));
            g.fill(tickX, sliderY + 2, tickX + 1, sliderY + SLIDER_HEIGHT - 2, 0x44FFFFFF);
        }
        float uncooledRatio = (HeavyTankBlockEntity.UNCOOLED_PRESSURE_CHAMBER_TEMP - MIN_TEMP) / TEMP_SPAN;
        int uncooledTickX = sliderX + 1 + Math.round(uncooledRatio * (SLIDER_WIDTH - 3));
        g.fill(uncooledTickX, sliderY + 1, uncooledTickX + 1, sliderY + SLIDER_HEIGHT - 1, 0xAA2FA4E7);

        if (meltOpt.isPresent()) {
            float mpRatio = Mth.clamp((meltOpt.get().meltingPointCelsius() - MIN_TEMP) / TEMP_SPAN, 0.0f, 1.0f);
            int mpX = sliderX + 1 + Math.round(mpRatio * (SLIDER_WIDTH - 3));
            int mpColor = getMoltenFluidColor(meltOpt.get().fluidTypeId());
            g.fill(mpX, sliderY + 1, mpX + 1, sliderY + SLIDER_HEIGHT - 1, mpColor);
        }

        int knobW = 6;
        int knobTrackW = SLIDER_WIDTH - 2 - knobW;
        int knobX = sliderX + 1 + Math.round(sliderRatio * knobTrackW);
        boolean hoverSlider = mouseX >= sliderX && mouseX <= sliderX + SLIDER_WIDTH
                && mouseY >= sliderY && mouseY <= sliderY + SLIDER_HEIGHT;
        int knobFaceColor = (this.isDraggingSlider || hoverSlider) ? 0xFFE0E0E0 : 0xFFC6C6C6;

        g.fill(knobX, sliderY + 1, knobX + knobW, sliderY + SLIDER_HEIGHT - 1, 0xFF373737);
        g.fill(knobX, sliderY + 1, knobX + knobW - 1, sliderY + SLIDER_HEIGHT - 2, 0xFFFFFFFF);
        g.fill(knobX + 1, sliderY + 2, knobX + knobW - 1, sliderY + SLIDER_HEIGHT - 2, knobFaceColor);
        g.fill(knobX + 2, sliderY + 3, knobX + 4, sliderY + SLIDER_HEIGHT - 3, targetColor);

        // 7. Draw Dual Coolant Bar (Cold Water left, Hot Water right) at (x + 10, y + 17, 16x52)
        int tankX = x + 10;
        int tankY = y + 17;
        int tankW = 16;
        int tankH = 52;
        drawRecessedBox(g, tankX - 1, tankY - 1, tankW + 2, tankH + 2, 0xFF1A1A1A);
        g.fill(tankX + 7, tankY, tankX + 9, tankY + tankH, 0xFF2B2B2B);

        int cold = this.menu.getColdWaterAmount();
        int hot = this.menu.getHotWaterAmount();
        float maxVisual = Math.max((float) this.menu.getTankCapacity(), cold + hot);
        int coldH = Math.round(Mth.clamp(cold / maxVisual, 0.0f, 1.0f) * tankH);
        int hotH = Math.round(Mth.clamp(hot / maxVisual, 0.0f, 1.0f) * tankH);

        if (coldH > 0) {
            g.fill(tankX, tankY + (tankH - coldH), tankX + 7, tankY + tankH, 0xFF2FA4E7);
        }
        if (hotH > 0) {
            g.fill(tankX + 9, tankY + (tankH - hotH), tankX + 16, tankY + tankH, 0xFFF27D24);
        }
        drawGaugeTicks(g, tankX, tankY, tankW, tankH);

        // 8. Draw Temperature Bar at (x + 30, y + 17, 8x52)
        int barX = x + 30;
        int barY = y + 17;
        int barW = 8;
        int barH = 52;
        drawRecessedBox(g, barX - 1, barY - 1, barW + 2, barH + 2, 0xFF1A1A1A);

        float ratio = Mth.clamp(curTemp / MAX_TEMP, 0.0f, 1.0f);
        int fillH = Math.round(ratio * barH);
        if (fillH > 0) {
            g.fill(barX, barY + (barH - fillH), barX + barW, barY + barH, tempColor);
        }

        float barTargetRatio = Mth.clamp(targetTemp / MAX_TEMP, 0.0f, 1.0f);
        int markerY = barY + barH - Math.round(barTargetRatio * barH);
        markerY = Mth.clamp(markerY, barY, barY + barH - 1);
        g.fill(barX - 1, markerY, barX + barW + 1, markerY + 1, 0xFFFFFFFF);

        // 9. Draw Molten Liquid Output Tank Bar at (x + 148, y + 17, 16x52)
        int moltenX = x + 148;
        int moltenY = y + 17;
        int moltenW = 16;
        int moltenH = 52;
        drawRecessedBox(g, moltenX - 1, moltenY - 1, moltenW + 2, moltenH + 2, 0xFF1A1A1A);

        int moltenAmt = this.menu.getMoltenAmount();
        int moltenId = this.menu.getMoltenFluidTypeId();
        float moltenCap = Math.max(4000.0f, (float) this.menu.getTankCapacity());
        if (moltenAmt > 0 && moltenId != HeavyTankBlockEntity.MOLTEN_NONE) {
            int mFillH = Math.max(2, Math.round(Mth.clamp(moltenAmt / moltenCap, 0.0f, 1.0f) * moltenH));
            int moltenColor = getMoltenFluidColor(moltenId);
            g.fill(moltenX, moltenY + (moltenH - mFillH), moltenX + moltenW, moltenY + moltenH, moltenColor);
        }
        drawGaugeTicks(g, moltenX, moltenY, moltenW, moltenH);

        // 10. Render Interactive 3D Multiblock Port Configurator Side Panel
        if (this.showPortPanel) {
            render3DPortPanel(g, x + PANEL_OFFSET_X, y + PANEL_OFFSET_Y, mouseX, mouseY);
        }
    }

    private void render3DPortPanel(GuiGraphics g, int panelX, int panelY, int mouseX, int mouseY) {
        // Outer metallic panel frame matching Create / Minecraft UI style
        g.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xFF202020);
        g.fill(panelX + 1, panelY + 1, panelX + PANEL_WIDTH - 1, panelY + PANEL_HEIGHT - 1, 0xFFC6C6C6);

        // Header bar
        drawRecessedBox(g, panelX + 4, panelY + 4, PANEL_WIDTH - 8, 13, 0xFF1E2229);
        g.drawString(this.font, "Chamber 3D Ports", panelX + 9, panelY + 7, 0xFFE8B838, true);

        // 3D Isometric Viewport Box
        int vpX = panelX + 4;
        int vpY = panelY + 19;
        int vpW = PANEL_WIDTH - 8;
        int vpH = 108;
        drawRecessedBox(g, vpX, vpY, vpW, vpH, 0xFF14181E);

        // Subtle grid lines inside viewport
        for (int gx = vpX + 16; gx < vpX + vpW - 4; gx += 16) {
            g.fill(gx, vpY + 1, gx + 1, vpY + vpH - 1, 0x15FFFFFF);
        }
        for (int gy = vpY + 16; gy < vpY + vpH - 4; gy += 16) {
            g.fill(vpX + 1, gy, vpX + vpW - 1, gy + 1, 0x15FFFFFF);
        }

        if (this.minecraft != null && this.minecraft.player != null) {
            HeavyTankBlockEntity controller = this.menu.getControllerBE(this.minecraft.player);
            List<ProjectedBlock> projected = computeProjectedBlocks(controller, panelX, panelY);
            ProjectedBlock hovered = findHoveredChamberBlock(projected, mouseX, mouseY);

            for (ProjectedBlock b : projected) {
                int cx = Math.round(b.screenX());
                int cy = Math.round(b.screenY());
                int hs = b.boxHalfSize();

                if (b.isBurner()) {
                    // Render Blaze Burner base block (dark iron cage + glowing orange core)
                    g.fill(cx - hs, cy - hs, cx + hs, cy + hs, 0xFF282323);
                    g.fill(cx - hs + 1, cy - hs + 1, cx + hs - 1, cy + hs - 1, 0xFF3E3535);
                    g.fill(cx - hs + 3, cy - hs + 3, cx + hs - 3, cy + hs - 3, 0xFFE06A28);
                } else {
                    boolean isHovered = (hovered != null && hovered.memberIndex() == b.memberIndex());
                    int modeColor = b.mode().colorArgb();

                    // 3D shaded isometric cube faces (top bevel, side shadow, mode-tinted inner face)
                    int borderColor = isHovered ? 0xFFFFFFFF : 0xFF242424;
                    g.fill(cx - hs - 1, cy - hs - 1, cx + hs + 1, cy + hs + 1, borderColor);

                    // Top highlight & bottom shadow for 3D depth
                    int topShade = brightenColor(modeColor, 1.22f);
                    int mainShade = isHovered ? brightenColor(modeColor, 1.15f) : modeColor;
                    int bottomShade = brightenColor(modeColor, 0.72f);

                    g.fill(cx - hs, cy - hs, cx + hs, cy - hs + 3, topShade);
                    g.fill(cx - hs, cy - hs + 3, cx + hs, cy + hs - 2, mainShade);
                    g.fill(cx - hs, cy + hs - 2, cx + hs, cy + hs, bottomShade);

                    // Draw short port badge centered on the block
                    String badge = b.mode().shortLabel();
                    int bw = this.font.width(badge);
                    g.drawString(this.font, badge, cx - bw / 2, cy - 3, 0xFFFFFFFF, true);
                }
            }
        }

        // Legend & Reset footer below viewport
        int legY = panelY + 130;
        g.fill(panelX + 5, legY, panelX + 10, legY + 5, ChamberPortMode.WATER_INLET.colorArgb());
        g.drawString(this.font, "Cold In", panelX + 12, legY - 1, 0xFF303030, false);

        g.fill(panelX + 64, legY, panelX + 69, legY + 5, ChamberPortMode.HOT_WATER_OUTLET.colorArgb());
        g.drawString(this.font, "Hot Out", panelX + 71, legY - 1, 0xFF303030, false);

        int legY2 = panelY + 139;
        g.fill(panelX + 5, legY2, panelX + 10, legY2 + 5, ChamberPortMode.MOLTEN_OUTLET.colorArgb());
        g.drawString(this.font, "Molten", panelX + 12, legY2 - 1, 0xFF303030, false);

        g.fill(panelX + 64, legY2, panelX + 69, legY2 + 5, ChamberPortMode.DEFAULT.colorArgb());
        g.drawString(this.font, "Auto", panelX + 71, legY2 - 1, 0xFF303030, false);

        g.drawString(this.font, "Click block to set", panelX + 5, panelY + 150, 0xFF555555, false);

        // Reset button at (panelX + 86, panelY + 148, 40x12)
        int rstX = panelX + 86;
        int rstY = panelY + 148;
        boolean hoverReset = mouseX >= rstX && mouseX <= rstX + 40 && mouseY >= rstY && mouseY <= rstY + 12;
        drawRecessedBox(g, rstX, rstY, 40, 12, hoverReset ? 0xFF6B3A3A : 0xFF4A2C2C);
        g.drawString(this.font, "Reset", rstX + 7, rstY + 2, 0xFFFFFFFF, false);
    }

    private static int brightenColor(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = Mth.clamp(Math.round(((argb >>> 16) & 0xFF) * factor), 0, 255);
        int gr = Mth.clamp(Math.round(((argb >>> 8) & 0xFF) * factor), 0, 255);
        int b = Mth.clamp(Math.round((argb & 0xFF) * factor), 0, 255);
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }

    private void drawRecessedBox(GuiGraphics g, int x, int y, int w, int h, int innerColor) {
        g.fill(x, y, x + w, y + h, 0xFF373737);
        g.fill(x + 1, y + 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, innerColor);
    }

    private void drawSlotBox(GuiGraphics g, int x, int y, int w, int h) {
        drawSlotBox(g, x, y, w, h, false);
    }

    private void drawSlotBox(GuiGraphics g, int x, int y, int w, int h, boolean centered16) {
        int boxX = centered16 ? (x - (w - 18) / 2) : x;
        int boxY = centered16 ? (y - (h - 18) / 2) : y;
        drawRecessedBox(g, boxX, boxY, w, h, 0xFF8B8B8B);
    }

    private void drawGaugeTicks(GuiGraphics g, int x, int y, int w, int h) {
        for (int i = 1; i <= 3; i++) {
            int ty = y + (h * i) / 4;
            int tickLen = (i == 2) ? 5 : 3;
            g.fill(x, ty, x + tickLen, ty + 1, 0x88FFFFFF);
            g.fill(x + w - tickLen, ty, x + w, ty + 1, 0x88FFFFFF);
        }
    }

    private static int getMoltenFluidColor(int id) {
        return switch (id) {
            case HeavyTankBlockEntity.MOLTEN_GLASS_ID -> 0xFFFF9F1C;
            case HeavyTankBlockEntity.MOLTEN_BRASS_ID -> 0xFFE8B838;
            case HeavyTankBlockEntity.MOLTEN_GOLD_ID -> 0xFFFFD700;
            case HeavyTankBlockEntity.MOLTEN_COPPER_ID -> 0xFFE76F51;
            case HeavyTankBlockEntity.MOLTEN_IRON_ID -> 0xFFFF5A1F;
            case HeavyTankBlockEntity.MOLTEN_STEEL_ID -> 0xFFFFB703;
            case HeavyTankBlockEntity.MOLTEN_SILVER_ID -> 0xFFD8E2EA;
            default -> 0xFFFF9F1C;
        };
    }

    private static String getMoltenFluidDisplayName(int id) {
        return switch (id) {
            case HeavyTankBlockEntity.MOLTEN_GLASS_ID -> "Molten Glass";
            case HeavyTankBlockEntity.MOLTEN_BRASS_ID -> "Molten Brass";
            case HeavyTankBlockEntity.MOLTEN_GOLD_ID -> "Molten Gold";
            case HeavyTankBlockEntity.MOLTEN_COPPER_ID -> "Molten Copper";
            case HeavyTankBlockEntity.MOLTEN_IRON_ID -> "Molten Iron";
            case HeavyTankBlockEntity.MOLTEN_STEEL_ID -> "Molten Steel";
            case HeavyTankBlockEntity.MOLTEN_SILVER_ID -> "Molten Silver";
            default -> "Empty";
        };
    }
}
