package com.bruno.ph_and_co.metallurgy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;

public record TemperProfile(
        String itemOrTag,           // Ex: "#c:tools/high_carbon_steel" ou "minecraft:iron_sword"
        float minQuenchTemp,        // Ex: 760.0f
        float maxQuenchTemp,        // Ex: 850.0f
        float overheatTemp,         // Ex: 950.0f
        Map<String, MediumRule> mediums // Chave: "#c:oil", "minecraft:water", "ph_and_co:forced_air"
) {
    public record MediumRule(
            TemperOutcome inRange,
            TemperOutcome underTemp,
            TemperOutcome overTemp
    ) {
        public static final Codec<MediumRule> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                TemperOutcome.CODEC.fieldOf("in_range").forGetter(MediumRule::inRange),
                TemperOutcome.CODEC.fieldOf("under_temp").forGetter(MediumRule::underTemp),
                TemperOutcome.CODEC.fieldOf("over_temp").forGetter(MediumRule::overTemp)
        ).apply(inst, MediumRule::new));
    }

    public static final Codec<TemperProfile> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("item_or_tag").forGetter(TemperProfile::itemOrTag),
            Codec.FLOAT.fieldOf("min_quench_temp").forGetter(TemperProfile::minQuenchTemp),
            Codec.FLOAT.fieldOf("max_quench_temp").forGetter(TemperProfile::maxQuenchTemp),
            Codec.FLOAT.fieldOf("overheat_temp").forGetter(TemperProfile::overheatTemp),
            Codec.unboundedMap(Codec.STRING, MediumRule.CODEC).fieldOf("mediums").forGetter(TemperProfile::mediums)
    ).apply(inst, TemperProfile::new));

    public TemperOutcome evaluate(float temp, String mediumId) {
        MediumRule rule = mediums.get(mediumId);
        if (rule == null) return null;

        if (temp > overheatTemp) return rule.overTemp();
        if (temp < minQuenchTemp) return rule.underTemp();
        if (temp <= maxQuenchTemp) return rule.inRange();

        return rule.overTemp();
    }
}