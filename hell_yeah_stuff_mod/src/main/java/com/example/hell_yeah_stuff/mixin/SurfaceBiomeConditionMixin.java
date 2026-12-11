package com.example.hell_yeah_stuff.mixin;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.levelgen.SurfaceRules$BiomeConditionSource")
public abstract class SurfaceBiomeConditionMixin {
    @Shadow @Final @Mutable
    private Predicate<ResourceKey<Biome>> biomeNameTest;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void hys$includeConiferousSoil(List<ResourceKey<Biome>> biomes, CallbackInfo ci) {
        if (biomes.contains(Biomes.OLD_GROWTH_SPRUCE_TAIGA)
                || biomes.contains(Biomes.OLD_GROWTH_PINE_TAIGA)) {
            ResourceKey<Biome> forest = ResourceKey.create(Registries.BIOME,
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "coniferous_forest"));
            // Extend evaluation only. Adding mod keys to the serialized vanilla rule
            // would introduce unresolved biome references during vanilla bootstrap.
            biomeNameTest = biomeNameTest.or(forest::equals);
        }
    }
}