package com.bruno.ph_and_co.client;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.block.ModBlocks;
import com.bruno.ph_and_co.block.PressMoldBlock;
import com.bruno.ph_and_co.blockentity.ForgingPressBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.data.ModelData;

public class ForgingPressRenderer extends KineticBlockEntityRenderer<ForgingPressBlockEntity> {

    public static final PartialModel FORGING_PRESS_HEAD =
            PartialModel.of(ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/forging_press_head"));

    public ForgingPressRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRenderOffScreen(ForgingPressBlockEntity be) {
        return true;
    }

    @Override
    protected void renderSafe(
            ForgingPressBlockEntity be,
            float partialTicks,
            PoseStack ms,
            MultiBufferSource buffer,
            int light,
            int overlay
    ) {
        // Always render the rotating kinetic shaft, even when Flywheel visualization is active,
        // because ForgingPressBlockEntity does not register a separate Flywheel BlockEntityVisual.
        BlockState shaftState = getRenderedBlockState(be);
        RenderType shaftType = getRenderType(be, shaftState);
        renderRotatingBuffer(be, getRotatedModel(be, shaftState), ms, buffer.getBuffer(shaftType), light);

        BlockState blockState = be.getBlockState();
        PressingBehaviour pressingBehaviour = be.getPressingBehaviour();
        float renderedHeadOffset = pressingBehaviour.getRenderedHeadOffset(partialTicks) * pressingBehaviour.mode.headOffset;

        Direction facing = blockState.getValue(BlockStateProperties.HORIZONTAL_FACING);
        SuperByteBuffer headRender = CachedBuffers.partialFacing(FORGING_PRESS_HEAD, blockState, facing);
        headRender.translate(0, -renderedHeadOffset, 0)
                .light(light)
                .renderInto(ms, buffer.getBuffer(RenderType.solid()));

        // Render the attached 3D mold die block moving together with the press head/ram
        PressMoldBlock.MoldType moldType = be.getMoldType();
        BlockState moldBlockState = getMoldBlockState(moldType);
        if (moldBlockState != null) {
            BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
            ms.pushPose();
            // Position the 3D mold block right under the moving press head face
            ms.translate(0.0f, -renderedHeadOffset - 0.125f, 0.0f);
            dispatcher.renderSingleBlock(
                    moldBlockState,
                    ms,
                    buffer,
                    light,
                    overlay,
                    ModelData.EMPTY,
                    RenderType.cutout()
            );
            ms.popPose();
        }
    }

    private static BlockState getMoldBlockState(PressMoldBlock.MoldType moldType) {
        return switch (moldType) {
            case COMPONENT -> ModBlocks.COMPONENT_MOLD.get().defaultBlockState();
            case SWORD_BLADE -> ModBlocks.SWORD_BLADE_MOLD.get().defaultBlockState();
            case PICKAXE_HEAD -> ModBlocks.PICKAXE_HEAD_MOLD.get().defaultBlockState();
            case AXE_HEAD -> ModBlocks.AXE_HEAD_MOLD.get().defaultBlockState();
            case SHOVEL_HEAD -> ModBlocks.SHOVEL_HEAD_MOLD.get().defaultBlockState();
            case HOE_HEAD -> ModBlocks.HOE_HEAD_MOLD.get().defaultBlockState();
            case NAIL -> ModBlocks.NAIL_MOLD.get().defaultBlockState();
            case SCREW -> ModBlocks.SCREW_MOLD.get().defaultBlockState();
            case PIPING -> ModBlocks.PIPING_MOLD.get().defaultBlockState();
            default -> null;
        };
    }

    @Override
    protected BlockState getRenderedBlockState(ForgingPressBlockEntity be) {
        return shaft(getRotationAxisOf(be));
    }
}
