package com.example.hell_yeah_stuff.worldgen;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;

final class ConiferBiomeCheck {
    static final ResourceKey<Biome> FOREST = ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "coniferous_forest"));
    private ConiferBiomeCheck() {}

    static boolean isLarge(double field, BiomeManager biomes, BlockPos pos) {
        boolean edge = false;
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                var biome = biomes.getBiome(sample.set(pos.getX() + dx * 16, pos.getY(), pos.getZ() + dz * 16));
                if (biome.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA) || biome.is(Biomes.OLD_GROWTH_PINE_TAIGA)) {
                    return true;
                }
                if (!biome.is(FOREST)) {
                    edge = true;
                }
            }
        }
        // Interior bias deliberately makes large spruce the dominant variant.
        return !edge && field + 0.25 >= 0.55;
    }
}
