package com.example.hell_yeah_stuff.worldgen;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.Climate;

/** Standalone regression check; run main with the Gradle test runtime classpath. */
public final class ConiferBiomeCheckTest {
    private static final HolderOwner<Biome> OWNER = new HolderOwner<>() {};

    public static void main(String[] args) {
        Holder<Biome> interior = holder(ConiferBiomeCheck.FOREST);
        Holder<Biome> taiga = holder(Biomes.TAIGA);
        Holder<Biome> spruce = holder(Biomes.OLD_GROWTH_SPRUCE_TAIGA);
        Holder<Biome> pine = holder(Biomes.OLD_GROWTH_PINE_TAIGA);
        double[] fields = {0, 0.19, 0.2, Math.nextUp(0.2), 0.29, 0.3,
                Math.nextUp(0.3), 0.5, 0.89, 0.9, Math.nextUp(0.9), 1};
        int checked = 0;
        for (int pattern = 0; pattern < 65536; pattern++) {
            @SuppressWarnings("unchecked")
            Holder<Biome>[] neighbors = new Holder[8];
            int digits = pattern;
            int taigas = 0;
            int oldGrowth = 0;
            for (int i = 0; i < 8; i++) {
                int type = digits % 4;
                digits /= 4;
                neighbors[i] = type == 0 ? interior : type == 1 ? taiga
                        : type == 2 ? (i % 2 == 0 ? spruce : pine) : holder(Biomes.PLAINS);
                if (type == 1 || type == 3) taigas++;
                if (type == 2) oldGrowth++;
            }
            for (double field : fields) {
                int[] probes = {0};
                BiomeManager biomes = new BiomeManager((x, y, z) -> {
                    throw new AssertionError("Unexpected chunk biome lookup");
                }, 0) {
                    @Override
                    public Holder<Biome> getBiome(BlockPos pos) {
                        return neighbors[probes[0]++];
                    }
                };
                boolean expected = oldGrowth > 0 || (taigas == 0 && field + 0.25 >= 0.55);
                boolean actual = ConiferBiomeCheck.isLarge(field, biomes, new BlockPos(-17, 80, 15));
                if (actual != expected) throw new AssertionError("Changed selection: " + pattern + ", " + field);
                if (probes[0] > 8) throw new AssertionError("Too many probes");
                checked++;
            }
        }
        int[] samples = {0};
        BiomeManager chunkBacked = new BiomeManager((x, y, z) -> {
            throw new AssertionError("Requested unavailable chunk");
        }, BiomeManager.obfuscateSeed(1234));
        BiomeManager generatorBacked = chunkBacked.withDifferentSource((x, y, z) -> {
            samples[0]++;
            return taiga;
        });
        for (int x : new int[]{-33, -17, -16, -1, 0, 15, 16, 31}) {
            if (ConiferBiomeCheck.isLarge(0.5, generatorBacked, new BlockPos(x, 80, x))) {
                throw new AssertionError("Wrong taiga selection");
            }
        }
        if (samples[0] != 64) throw new AssertionError("Expected eight generator samples per position");
        checkPlacement();
        System.out.println("PASS: " + checked + " selections; 8 chunk-boundary positions without chunk access");
    }

    private static void checkPlacement() {
        var vanilla = MultiNoiseBiomeSourceParameterList.knownPresets()
                .get(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD);
        var original = new Climate.ParameterList<>(vanilla.values().stream()
                .map(entry -> Pair.of(entry.getFirst(), holder(entry.getSecond()))).toList());
        var forest = holder(ConiferBiomeCheck.FOREST);
        var modified = ConiferBiomePlacement.add(original, forest);
        int forests = 0;
        for (var entry : original.values()) {
            if (!entry.getSecond().is(Biomes.TAIGA) && !modified.values().contains(entry)) {
                throw new AssertionError("Changed non-taiga climate: " + entry.getSecond());
            }
        }
        for (var entry : modified.values()) {
            if (!entry.getSecond().is(ConiferBiomeCheck.FOREST)) continue;
            forests++;
            var p = entry.getFirst();
            var sample = new Climate.TargetPoint(mid(p.temperature()), mid(p.humidity()),
                    mid(p.continentalness()), mid(p.erosion()), mid(p.depth()), mid(p.weirdness()));
            if (!modified.findValue(sample).is(ConiferBiomeCheck.FOREST)) {
                throw new AssertionError("Forest climate is unreachable");
            }
        }
        if (forests == 0) throw new AssertionError("No independent forest climates");
        for (var key : java.util.List.of(Biomes.TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA)) {
            if (modified.values().stream().noneMatch(entry -> entry.getSecond().is(key))) {
                throw new AssertionError("Removed vanilla biome: " + key);
            }
        }
        System.out.println("PASS: " + forests + " independent forest climates; vanilla biomes preserved");
    }

    private static long mid(Climate.Parameter p) {
        return p.min() + (p.max() - p.min()) / 2;
    }

    private static Holder<Biome> holder(ResourceKey<Biome> key) {
        return Holder.Reference.createStandAlone(OWNER, key);
    }
}