package com.example.hell_yeah_stuff.mixin;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MultiNoiseBiomeSourceParameterList.class)
public abstract class MultiNoiseBiomeSourceParameterListMixin {
    // Vanilla bootstrap uses a HolderLookup and has no mod datapack biomes.
    // Registry decoding uses a registration getter that permits forward references.
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static HolderGetter<Biome> hys$replaceOldGrowthTaiga(HolderGetter<Biome> biomes) {
        if (biomes instanceof HolderLookup<?>) {
            return biomes;
        }
        ResourceKey<Biome> forest = ResourceKey.create(Registries.BIOME,
                ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "coniferous_forest"));
        return new HolderGetter<>() {
            @Override
            public Optional<Holder.Reference<Biome>> get(ResourceKey<Biome> key) {
                return biomes.get(key.equals(Biomes.OLD_GROWTH_SPRUCE_TAIGA)
                        || key.equals(Biomes.OLD_GROWTH_PINE_TAIGA) ? forest : key);
            }

            @Override
            public Optional<HolderSet.Named<Biome>> get(TagKey<Biome> tag) {
                return biomes.get(tag);
            }
        };
    }
}