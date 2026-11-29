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
    public void render(AbstractFurnaceBlockEntity furnace, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = furnace.getLevel();
        if (level == null) return;

        CompoundTag nbt = furnace.getPersistentData();
        float fuelDelta = nbt.getFloat(PhAndCoThermalSystem.NBT_FURNACE_FUEL_DELTA);

        // Só renderiza a textura fria se estiver queimando combustível gelado!
        if (fuelDelta >= -0.01f) return;

        BlockState state = furnace.getBlockState();
        if (!(state.getBlock() instanceof AbstractFurnaceBlock)) return;

        Direction facing = state.getValue(AbstractFurnaceBlock.FACING);
        ResourceLocation texture = (state.getBlock() instanceof BlastFurnaceBlock)
                ? BLAST_FURNACE_COLD_TEX
                : (state.getBlock() instanceof SmokerBlock ? SMOKER_COLD_TEX : FURNACE_COLD_TEX);

        poseStack.pushPose();

        // No BlockEntityRenderer, (0,0,0) JÁ É o canto do bloco!
        poseStack.translate(0.5f, 0.5f, 0.5f);
        float rotY = switch (facing) {
            case SOUTH -> 0.0f;
            case WEST  -> -90.0f;
            case NORTH -> 180.0f;
            case EAST  -> 90.0f;
            default    -> 0.0f;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(rotY));
        // Posiciona 0.001f à frente da face frontal (Z = +0.501f) para substituir a textura original
        poseStack.translate(-0.5f, -0.5f, 0.501f);

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutout(texture));
        Matrix4f mat = poseStack.last().pose();

        // Usa FULL_BRIGHT (ou packedLight se quiser que só a chama brilhe via máscara)
        int light = LightTexture.FULL_BRIGHT;

        // Desenha o PNG 16x16 completo na frente do bloco
        consumer.addVertex(mat, 0.0f, 0.0f, 0.0f).setColor(255, 255, 255, 255).setUv(0.0f, 1.0f).setOverlay(packedOverlay).setLight(light).setNormal(0, 0, 1);
        consumer.addVertex(mat, 1.0f, 0.0f, 0.0f).setColor(255, 255, 255, 255).setUv(1.0f, 1.0f).setOverlay(packedOverlay).setLight(light).setNormal(0, 0, 1);
        consumer.addVertex(mat, 1.0f, 1.0f, 0.0f).setColor(255, 255, 255, 255).setUv(1.0f, 0.0f).setOverlay(packedOverlay).setLight(light).setNormal(0, 0, 1);
        consumer.addVertex(mat, 0.0f, 1.0f, 0.0f).setColor(255, 255, 255, 255).setUv(0.0f, 0.0f).setOverlay(packedOverlay).setLight(light).setNormal(0, 0, 1);

        poseStack.popPose();
    }
}