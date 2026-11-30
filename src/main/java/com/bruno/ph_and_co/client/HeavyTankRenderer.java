package com.bruno.ph_and_co.client;

import com.bruno.ph_and_co.blockentity.HeavyTankBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;

public class HeavyTankRenderer extends SafeBlockEntityRenderer<HeavyTankBlockEntity> {

    public HeavyTankRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(HeavyTankBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (!be.isController()) {
            return;
        }
        if (!be.isWindow()) {
            return;
        }

        // For a 2x1 horizontally paired Pressure Chamber, both 1x1 columns read fluid from the master controller
        HeavyTankBlockEntity source = be.getMasterControllerBE();
        if (source == null) {
            source = be;
        }

        int cap = Math.max(HeavyTankBlockEntity.CAPACITY_PER_BLOCK, source.getFluidTank().getCapacity());
        FluidStack molten = source.getMoltenTank().getFluid();
        FluidStack cold = source.getFluidTank().getFluid();
        FluidStack hot = source.getHotWaterTank().getFluid();

        int moltenAmt = molten.getAmount();
        int coldAmt = cold.getAmount();
        int hotAmt = hot.getAmount();

        if (moltenAmt + coldAmt + hotAmt <= 0) {
            return;
        }

        float capHeight = 1f / 4f;
        float tankHullWidth = 1f / 16f + 1f / 128f;
        float totalHeight = be.getHeight() - 2 * capHeight;
        if (totalHeight <= 0.01f) {
            return;
        }

        float xMin = tankHullWidth;
        float xMax = be.getWidth() - tankHullWidth;
        float zMin = tankHullWidth;
        float zMax = be.getWidth() - tankHullWidth;

        float currentY = capHeight;
        float maxY = capHeight + totalHeight;

        // 1. Render Molten Metal / Glass layer at the bottom
        if (!molten.isEmpty() && moltenAmt > 0 && currentY < maxY) {
            float ratio = Mth.clamp((float) moltenAmt / cap, 0.03f, 1.0f);
            float h = Math.min(maxY - currentY, ratio * totalHeight);
            if (h > 0.002f) {
                NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(
                        molten,
                        xMin, currentY, zMin,
                        xMax, currentY + h, zMax,
                        buffer, ms, light,
                        false, true
                );
                currentY += h;
            }
        }

        // 2. Render Cold Water / Fluid layer
        if (!cold.isEmpty() && coldAmt > 0 && currentY < maxY) {
            float ratio = Mth.clamp((float) coldAmt / cap, 0.02f, 1.0f);
            float h = Math.min(maxY - currentY, ratio * totalHeight);
            if (h > 0.002f) {
                NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(
                        cold,
                        xMin, currentY, zMin,
                        xMax, currentY + h, zMax,
                        buffer, ms, light,
                        false, true
                );
                currentY += h;
            }
        }

        // 3. Render Hot Water layer on top
        if (!hot.isEmpty() && hotAmt > 0 && currentY < maxY) {
            float ratio = Mth.clamp((float) hotAmt / cap, 0.02f, 1.0f);
            float h = Math.min(maxY - currentY, ratio * totalHeight);
            if (h > 0.002f) {
                NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(
                        hot,
                        xMin, currentY, zMin,
                        xMax, currentY + h, zMax,
                        buffer, ms, light,
                        false, true
                );
            }
        }
    }

    @Override
    public @NotNull AABB getRenderBoundingBox(@NotNull HeavyTankBlockEntity be) {
        return be.getRenderBoundingBox();
    }

    @Override
    public boolean shouldRenderOffScreen(HeavyTankBlockEntity be) {
        return be.isController();
    }
}
