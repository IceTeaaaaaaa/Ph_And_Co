package com.bruno.ph_and_co.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class ModLayeredCauldronBlock extends LayeredCauldronBlock {

    private final boolean extinguishesFire;

    public ModLayeredCauldronBlock(
            CauldronInteraction.InteractionMap interactions,
            Properties properties,
            boolean extinguishesFire
    ) {
        super(Biome.Precipitation.NONE, interactions, properties);
        this.extinguishesFire = extinguishesFire;
    }

    @Override
    public void handlePrecipitation(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, Biome.@NotNull Precipitation precipitation) {
        // Oil and Brine cauldrons are not affected by rain or snow
    }

    @Override
    protected void entityInside(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Entity entity) {
        if (this.extinguishesFire) {
            super.entityInside(state, level, pos, entity);
        }
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return new ItemStack(Items.CAULDRON);
    }
}
