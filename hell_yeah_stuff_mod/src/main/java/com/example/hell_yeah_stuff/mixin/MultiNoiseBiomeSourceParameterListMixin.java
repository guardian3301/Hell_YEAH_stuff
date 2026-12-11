package com.example.hell_yeah_stuff.mixin;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.worldgen.ConiferBiomePlacement;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiNoiseBiomeSourceParameterList.class)
public abstract class MultiNoiseBiomeSourceParameterListMixin {
    @Shadow @Final @Mutable
    private Climate.ParameterList<Holder<Biome>> parameters;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void hys$addConiferousForest(MultiNoiseBiomeSourceParameterList.Preset preset,
                                       HolderGetter<Biome> biomes, CallbackInfo ci) {
        // Vanilla bootstrap has no datapack biomes. Decoding permits forward references.
        if (biomes instanceof HolderLookup<?>
                || !preset.equals(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD)) return;
        // RegistrySetBuilder also supplies a plain getter, with unbound vanilla holders.
        // Never ask that bootstrap getter for a custom datapack key.
        if (!biomes.getOrThrow(Biomes.TAIGA).isBound()) return;
        ResourceKey<Biome> forest = ResourceKey.create(Registries.BIOME,
                ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "coniferous_forest"));
        parameters = ConiferBiomePlacement.add(parameters, biomes.getOrThrow(forest));
    }
}