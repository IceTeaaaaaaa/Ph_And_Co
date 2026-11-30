package com.bruno.ph_and_co.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record ItemTemperData(
        String stateId,           // Ex: "martensitic", "annealed", "cracked", "embrittled", "oxidized"
        float qualityMultiplier,  // 0.0f a 2.0f (calculado pela precisão da temperatura)
        float damageBonus,        // Modificador de dano (ex: +0.25 para +25%)
        float speedBonus,         // Modificador de velocidade de mineração/ataque
        float durabilityFactor    // Multiplicador de gasto de durabilidade (ex: 0.7 = gasta menos, 2.5 = frágil/trincado)
) {
    public static final ItemTemperData NONE = new ItemTemperData("untempered", 1.0f, 0.0f, 0.0f, 1.0f);

    public static final Codec<ItemTemperData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("state_id").forGetter(ItemTemperData::stateId),
            Codec.FLOAT.fieldOf("quality").forGetter(ItemTemperData::qualityMultiplier),
            Codec.FLOAT.fieldOf("damage_bonus").forGetter(ItemTemperData::damageBonus),
            Codec.FLOAT.fieldOf("speed_bonus").forGetter(ItemTemperData::speedBonus),
            Codec.FLOAT.fieldOf("durability_factor").forGetter(ItemTemperData::durabilityFactor)
    ).apply(instance, ItemTemperData::new));

    public static final StreamCodec<ByteBuf, ItemTemperData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ItemTemperData::stateId,
            ByteBufCodecs.FLOAT, ItemTemperData::qualityMultiplier,
            ByteBufCodecs.FLOAT, ItemTemperData::damageBonus,
            ByteBufCodecs.FLOAT, ItemTemperData::speedBonus,
            ByteBufCodecs.FLOAT, ItemTemperData::durabilityFactor,
            ItemTemperData::new
    );
}