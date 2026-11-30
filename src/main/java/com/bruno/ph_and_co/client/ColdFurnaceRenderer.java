package com.bruno.ph_and_co.client;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.thermal.PhAndCoThermalSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

public class ColdFurnaceRenderer implements BlockEntityRenderer<AbstractFurnaceBlockEntity> {

    private static final ResourceLocation FURNACE_COLD_TEX =
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "textures/block/furnace_front_cold.png");
    private static final ResourceLocation BLAST_FURNACE_COLD_TEX =
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "textures/block/blast_furnace_front_cold.png");
    private static final ResourceLocation SMOKER_COLD_TEX =
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "textures/block/smoker_front_cold.png");

    public ColdFurnaceRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(AbstractFurnaceBlockEntity furnace, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = furnace.getLevel();
        if (level == null) return;

        CompoundTag nbt = furnace.getPersistentData();
        float fuelDelta = nbt.getFloat(PhAndCoThermalSystem.NBT_FURNACE_FUEL_DELTA);

        // Só renderiza a textura fria se estiver queimando combustível gelado!
        if (fuelDelta >= -0.01f) return;

        BlockState state = furnace.getBlockState();
        if (!(state.getBlock() instanceof AbstractFurnaceBlock)) return;

        Direction facing = state.getValue(AbstractFurnaceBlock.FACING);


        // Fornalha = 1 frame (16x16) | Blast Furnace = 2 frames (16x32) | Smoker = 4 frames (16x64)
        ResourceLocation texture;
        int totalFrames;
        if (state.getBlock() instanceof BlastFurnaceBlock) {
            texture = BLAST_FURNACE_COLD_TEX;
            totalFrames = 2;
        } else if (state.getBlock() instanceof SmokerBlock) {
            texture = SMOKER_COLD_TEX;
            totalFrames = 4;
        } else {
            texture = FURNACE_COLD_TEX;
            totalFrames = 1;
        }

        int frame_time = 10; // Ticks por quadro
        int currentFrame = (totalFrames > 1) ? (int) ((level.getGameTime() / frame_time) % totalFrames) : 0;
        float vMin = (float) currentFrame / totalFrames;
        float vMax = (float) (currentFrame + 1) / totalFrames;


        poseStack.pushPose();

        poseStack.translate(0.5f, 0.5f, 0.5f);
        float rotY = switch (facing) {
            case WEST  -> -90.0f;
            case NORTH -> 180.0f;
            case EAST  -> 90.0f;
            default    -> 0.0f;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(rotY));
        // 0.001f à frente da face frontal para cobrir a textura original
        poseStack.translate(-0.5f, -0.5f, 0.501f);

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutout(texture));
        Matrix4f mat = poseStack.last().pose();
        int light = LightTexture.FULL_BRIGHT;

        consumer.addVertex(mat, 0.0f, 0.0f, 0.0f).setColor(255, 255, 255, 255).setUv(0.0f, vMax).setOverlay(packedOverlay).setLight(light).setNormal(0, 0, 1);
        consumer.addVertex(mat, 1.0f, 0.0f, 0.0f).setColor(255, 255, 255, 255).setUv(1.0f, vMax).setOverlay(packedOverlay).setLight(light).setNormal(0, 0, 1);
        consumer.addVertex(mat, 1.0f, 1.0f, 0.0f).setColor(255, 255, 255, 255).setUv(1.0f, vMin).setOverlay(packedOverlay).setLight(light).setNormal(0, 0, 1);
        consumer.addVertex(mat, 0.0f, 1.0f, 0.0f).setColor(255, 255, 255, 255).setUv(0.0f, vMin).setOverlay(packedOverlay).setLight(light).setNormal(0, 0, 1);

        poseStack.popPose();
    }
}