package com.example.hell_yeah_stuff.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;

final class ConiferBiomeCheck {
    private ConiferBiomeCheck() {}

    static boolean isLarge(double field, BiomeManager biomes, BlockPos pos) {
        // These extremes have the same result for every possible biome bias.
        if (field + 0.35 < 0.55) return false;
        if (field - 0.35 >= 0.55) return true;
        boolean taiga = false;
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                var biome = biomes.getBiome(sample.set(pos.getX() + dx * 16, pos.getY(), pos.getZ() + dz * 16));
                if (biome.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA) || biome.is(Biomes.OLD_GROWTH_PINE_TAIGA)) {
                    return field + 0.35 >= 0.55;
                }
                if (biome.is(Biomes.TAIGA)) {
                    taiga = true;
                }
            }
        }
        // Interior bias deliberately makes large spruce the dominant variant.
        return field + (taiga ? -0.35 : 0.25) >= 0.55;
    }
}
