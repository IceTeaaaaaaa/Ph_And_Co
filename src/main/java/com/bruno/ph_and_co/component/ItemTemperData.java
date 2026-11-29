package com.bruno.ph_and_co.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record TEMPER_DATA(
        String stateId,           // Ex: "martensitic", "annealed", "cracked", "embrittled", "oxidized"
        float qualityMultiplier,  // 0.0f a 2.0f (calculado pela precisão da temperatura)
        float damageBonus,        // Modificador de dano (ex: +0.25 para +25%)
        float speedBonus,         // Modificador de velocidade de mineração/ataque
        float durabilityFactor    // Multiplicador de gasto de durabilidade (ex: 0.7 = gasta menos, 2.5 = frágil/trincado)
) {
    public static final TEMPER_DATA NONE = new TEMPER_DATA("untempered", 1.0f, 0.0f, 0.0f, 1.0f);

    public static final Codec<TEMPER_DATA> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("state_id").forGetter(TEMPER_DATA::stateId),
            Codec.FLOAT.fieldOf("quality").forGetter(TEMPER_DATA::qualityMultiplier),
            Codec.FLOAT.fieldOf("damage_bonus").forGetter(TEMPER_DATA::damageBonus),
            Codec.FLOAT.fieldOf("speed_bonus").forGetter(TEMPER_DATA::speedBonus),
            Codec.FLOAT.fieldOf("durability_factor").forGetter(TEMPER_DATA::durabilityFactor)
    ).apply(instance, TEMPER_DATA::new));

    public static final StreamCodec<ByteBuf, TEMPER_DATA> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, TEMPER_DATA::stateId,
            ByteBufCodecs.FLOAT, TEMPER_DATA::qualityMultiplier,
            ByteBufCodecs.FLOAT, TEMPER_DATA::damageBonus,
            ByteBufCodecs.FLOAT, TEMPER_DATA::speedBonus,
            ByteBufCodecs.FLOAT, TEMPER_DATA::durabilityFactor,
            TEMPER_DATA::new
    );
}