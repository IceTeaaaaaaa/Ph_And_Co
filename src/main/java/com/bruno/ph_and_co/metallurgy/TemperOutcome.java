package com.bruno.ph_and_co.metallurgy;

import com.bruno.ph_and_co.component.ItemTemperData;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record TemperOutcome(
        String stateId,
        float damageBonus,
        float speedBonus,
        float durabilityFactor
) {
    public static final Codec<TemperOutcome> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("state_id").forGetter(TemperOutcome::stateId),
            Codec.FLOAT.optionalFieldOf("damage_bonus", 0.0f).forGetter(TemperOutcome::damageBonus),
            Codec.FLOAT.optionalFieldOf("speed_bonus", 0.0f).forGetter(TemperOutcome::speedBonus),
            Codec.FLOAT.optionalFieldOf("durability_factor", 1.0f).forGetter(TemperOutcome::durabilityFactor)
    ).apply(inst, TemperOutcome::new));

    public ItemTemperData toComponent(float currentTemp, TemperProfile profile) {

        float midTemp = (profile.minQuenchTemp() + profile.maxQuenchTemp()) / 2.0f;
        float halfSpan = (profile.maxQuenchTemp() - profile.minQuenchTemp()) / 2.0f;
        float quality = 1.0f;
        float bonus = 1.0f;
        if (currentTemp >= profile.minQuenchTemp() && currentTemp <= profile.maxQuenchTemp() && halfSpan > 0) {
            float dist = Math.abs(currentTemp - midTemp) / halfSpan;
            quality = 1.0f + (1.0f - dist) * 0.15f;
            if (quality >= 1.12f) {
                bonus = 1.20f;
            }
        }

        return new ItemTemperData(stateId, quality, damageBonus * quality * 1.15f * bonus, speedBonus * quality, durabilityFactor * 1.05f * bonus);
    }
}