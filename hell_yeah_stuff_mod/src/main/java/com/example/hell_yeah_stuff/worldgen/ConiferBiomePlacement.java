package com.example.hell_yeah_stuff.worldgen;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

/** Gives the forest its own humid part of the taiga climate, preserving old-growth biomes. */
public final class ConiferBiomePlacement {
    private ConiferBiomePlacement() {}

    public static Climate.ParameterList<Holder<Biome>> add(
            Climate.ParameterList<Holder<Biome>> original, Holder<Biome> forest) {
        var entries = new ArrayList<Pair<Climate.ParameterPoint, Holder<Biome>>>();
        for (var entry : original.values()) {
            var point = entry.getFirst();
            var humidity = point.humidity();
            if (!entry.getSecond().is(Biomes.TAIGA) || humidity.max() - humidity.min() < 3) {
                entries.add(entry);
                continue;
            }
            // Partition rather than duplicate identical points: each climate has one owner.
            long split = humidity.min() + (humidity.max() - humidity.min()) * 2 / 3;
            entries.add(Pair.of(withHumidity(point, new Climate.Parameter(humidity.min(), split)), entry.getSecond()));
            entries.add(Pair.of(withHumidity(point, new Climate.Parameter(split + 1, humidity.max())), forest));
        }
        return new Climate.ParameterList<>(entries);
    }

    private static Climate.ParameterPoint withHumidity(Climate.ParameterPoint point, Climate.Parameter humidity) {
        return new Climate.ParameterPoint(point.temperature(), humidity, point.continentalness(),
                point.erosion(), point.depth(), point.weirdness(), point.offset());
    }
}