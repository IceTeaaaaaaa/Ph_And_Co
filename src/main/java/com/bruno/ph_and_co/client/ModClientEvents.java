package com.bruno.ph_and_co.client;

import com.bruno.ph_and_co.PhAndCoMod;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

@EventBusSubscriber(modid = PhAndCoMod.MOD_ID, value = Dist.CLIENT)
public class ModClientEvents {

    @SubscribeEvent
    public static void onModelBake(ModelEvent.ModifyBakingResult event) {
        // Ensure CTSpriteShiftEntries are initialized
        var ignoredSide = HeavyTankModel.SIDE;
        var ignoredTop = HeavyTankModel.TOP;
        var ignoredInner = HeavyTankModel.INNER;

        for (var entry : event.getModels().entrySet()) {
            ModelResourceLocation mrl = entry.getKey();
            ResourceLocation id = mrl.id();

            if (id.getNamespace().equals(PhAndCoMod.MOD_ID)
                    && id.getPath().equals("heavy_tank")
                    && !"inventory".equals(mrl.variant())) {
                BakedModel original = entry.getValue();
                event.getModels().put(mrl, new HeavyTankModel(original));
            }
        }
    }
}
