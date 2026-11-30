package com.bruno.ph_and_co.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class FreezingRecipeSerializer implements RecipeSerializer<FreezingRecipe> {

    public static final MapCodec<FreezingRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(FreezingRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FreezingRecipe::result),
            Codec.INT.optionalFieldOf("cookingtime", 200).forGetter(FreezingRecipe::cookingTime),
            Codec.FLOAT.optionalFieldOf("required_max_temp", -10.0f).forGetter(FreezingRecipe::requiredMaxTemp)
    ).apply(inst, FreezingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FreezingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, FreezingRecipe::ingredient,
            ItemStack.STREAM_CODEC, FreezingRecipe::result,
            ByteBufCodecs.VAR_INT, FreezingRecipe::cookingTime,
            ByteBufCodecs.FLOAT, FreezingRecipe::requiredMaxTemp,
            FreezingRecipe::new
    );

    @Override
    public MapCodec<FreezingRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, FreezingRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}