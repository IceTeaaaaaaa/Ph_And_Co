package com.bruno.ph_and_co.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.NotNull;

public class ForgingPressRecipeSerializer implements RecipeSerializer<ForgingPressRecipe> {

    public static final MapCodec<ForgingPressRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ForgingPressRecipe::ingredient),
            Ingredient.CODEC_NONEMPTY.fieldOf("mold").forGetter(ForgingPressRecipe::mold),
            ChanceResult.CODEC.listOf().fieldOf("results").forGetter(ForgingPressRecipe::results)
    ).apply(inst, ForgingPressRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ForgingPressRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, ForgingPressRecipe::ingredient,
            Ingredient.CONTENTS_STREAM_CODEC, ForgingPressRecipe::mold,
            ChanceResult.STREAM_CODEC.apply(ByteBufCodecs.list()), ForgingPressRecipe::results,
            ForgingPressRecipe::new
    );

    @Override
    public @NotNull MapCodec<ForgingPressRecipe> codec() {
        return CODEC;
    }

    @Override
    public @NotNull StreamCodec<RegistryFriendlyByteBuf, ForgingPressRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
