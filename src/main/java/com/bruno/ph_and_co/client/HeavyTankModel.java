package com.bruno.ph_and_co.client;

import com.bruno.ph_and_co.PhAndCoMod;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.fluids.tank.FluidTankCTBehaviour;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import net.createmod.catnip.data.Iterate;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class HeavyTankModel extends CTModel {

    public static final CTSpriteShiftEntry SIDE = CTSpriteShifter.getCT(
            AllCTTypes.RECTANGLE,
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/heavy_tank"),
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/heavy_tank_connected")
    );
    public static final CTSpriteShiftEntry TOP = CTSpriteShifter.getCT(
            AllCTTypes.RECTANGLE,
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/heavy_tank_top"),
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/heavy_tank_top_connected")
    );
    public static final CTSpriteShiftEntry INNER = CTSpriteShifter.getCT(
            AllCTTypes.RECTANGLE,
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/heavy_tank_inner"),
            ResourceLocation.fromNamespaceAndPath(PhAndCoMod.MOD_ID, "block/heavy_tank_inner_connected")
    );

    private static final ModelProperty<CullData> CULL_PROPERTY = new ModelProperty<>();
    private static final ChunkRenderTypeSet CUTOUT_MIPPED_SET = ChunkRenderTypeSet.of(RenderType.cutoutMipped());

    public HeavyTankModel(BakedModel originalModel) {
        super(originalModel, new FluidTankCTBehaviour(SIDE, TOP, INNER));
    }

    @Override
    public @NotNull ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand, @NotNull ModelData data) {
        return CUTOUT_MIPPED_SET;
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData blockEntityData) {
        super.gatherModelData(builder, world, pos, state, blockEntityData);
        CullData cullData = new CullData();
        for (Direction d : Iterate.horizontalDirections) {
            cullData.setCulled(d, ConnectivityHandler.isConnected(world, pos, pos.relative(d)));
        }
        return builder.with(CULL_PROPERTY, cullData);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData extraData, RenderType renderType) {
        if (side != null) {
            return Collections.emptyList();
        }

        List<BakedQuad> quads = new ArrayList<>();
        for (Direction d : Iterate.directions) {
            if (extraData.has(CULL_PROPERTY)) {
                CullData cullData = extraData.get(CULL_PROPERTY);
                if (cullData != null && cullData.isCulled(d)) {
                    continue;
                }
            }
            quads.addAll(super.getQuads(state, d, rand, extraData, renderType));
        }
        quads.addAll(super.getQuads(state, null, rand, extraData, renderType));
        return quads;
    }

    private static class CullData {
        private final boolean[] culledFaces = new boolean[4];

        public CullData() {
            Arrays.fill(culledFaces, false);
        }

        void setCulled(Direction face, boolean cull) {
            if (face.getAxis().isVertical()) return;
            culledFaces[face.get2DDataValue()] = cull;
        }

        boolean isCulled(Direction face) {
            if (face.getAxis().isVertical()) return false;
            return culledFaces[face.get2DDataValue()];
        }
    }
}
