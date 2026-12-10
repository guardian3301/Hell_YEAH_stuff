package com.example.hell_yeah_stuff.registry;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.worldgen.ConiferTreeFeature;
import com.example.hell_yeah_stuff.worldgen.CustomBushFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, HellYeahStuffMod.MODID);

    static {
        FEATURES.register("conifer_tree", ConiferTreeFeature::new);
        FEATURES.register("conifer_bush", CustomBushFeature::new);
    }

    private ModFeatures() {}
}