package com.example.hell_yeah_stuff.worldgen;

import java.util.LinkedHashMap;
import java.util.Map;

/** Small, seed-aware LRU. Shared edges depend only on global node coordinates. */
public final class DiamondSquareRegionCache {
    private static final int CELLS = 32;
    private static final int STEP = 16;
    private static final int REGION = CELLS * STEP;
    private final Map<Key, float[][]> regions = new LinkedHashMap<>(64, 0.75F, true);

    public double sample(long seed, int x, int z) {
        float[][] grid = region(new Key(seed, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION)));
        double gx = Math.floorMod(x, REGION) / (double) STEP;
        double gz = Math.floorMod(z, REGION) / (double) STEP;
        int ix = (int) gx;
        int iz = (int) gz;
        return lerp(gz - iz, lerp(gx - ix, grid[ix][iz], grid[ix + 1][iz]),
                lerp(gx - ix, grid[ix][iz + 1], grid[ix + 1][iz + 1]));
    }

    private synchronized float[][] region(Key key) {
        float[][] grid = regions.get(key);
        if (grid == null) {
            grid = generate(key);
            regions.put(key, grid);
            if (regions.size() > 64) {
                regions.remove(regions.keySet().iterator().next());
            }
        }
        return grid;
    }

    private static float[][] generate(Key key) {
        float[][] grid = new float[CELLS + 1][CELLS + 1];
        // Build each edge as a 1D midpoint displacement. Adjacent regions use
        // identical endpoints and midpoint hashes, including negative coordinates.
        for (int side = 0; side <= CELLS; side += CELLS) {
            grid[side][0] = value(key, side, 0);
            grid[side][CELLS] = value(key, side, CELLS);
            grid[0][side] = value(key, 0, side);
            grid[CELLS][side] = value(key, CELLS, side);
        }
        float amplitude = 0.28F;
        for (int size = CELLS; size > 1; size /= 2) {
            int half = size / 2;
            for (int i = half; i < CELLS; i += size) {
                grid[i][0] = displaced(key, i, 0, (grid[i - half][0] + grid[i + half][0]) / 2, amplitude);
                grid[i][CELLS] = displaced(key, i, CELLS, (grid[i - half][CELLS] + grid[i + half][CELLS]) / 2, amplitude);
                grid[0][i] = displaced(key, 0, i, (grid[0][i - half] + grid[0][i + half]) / 2, amplitude);
                grid[CELLS][i] = displaced(key, CELLS, i, (grid[CELLS][i - half] + grid[CELLS][i + half]) / 2, amplitude);
            }
            amplitude *= 0.5F;
        }
        amplitude = 0.28F;
        for (int size = CELLS; size > 1; size /= 2) {
            int half = size / 2;
            for (int x = half; x < CELLS; x += size) {
                for (int z = half; z < CELLS; z += size) {
                    float average = (grid[x - half][z - half] + grid[x + half][z - half]
                            + grid[x - half][z + half] + grid[x + half][z + half]) / 4;
                    grid[x][z] = displaced(key, x, z, average, amplitude);
                }
            }
            for (int x = half; x < CELLS; x += half) {
                for (int z = half; z < CELLS; z += half) {
                    if ((x + z) % size == 0) {
                        continue;
                    }
                    float average = (grid[x - half][z] + grid[x + half][z]
                            + grid[x][z - half] + grid[x][z + half]) / 4;
                    grid[x][z] = displaced(key, x, z, average, amplitude);
                }
            }
            amplitude *= 0.5F;
        }
        return grid;
    }

    private static float displaced(Key key, int x, int z, float average, float amplitude) {
        return Math.max(0, Math.min(1, average + (value(key, x, z) * 2 - 1) * amplitude));
    }

    private static float value(Key key, int x, int z) {
        long hash = key.seed ^ ((long) key.x * CELLS + x) * 0x632BE59BD9B4E019L
                ^ ((long) key.z * CELLS + z) * 0x9E3779B97F4A7C15L;
        hash = (hash ^ (hash >>> 30)) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ (hash >>> 27)) * 0x94D049BB133111EBL;
        return ((hash ^ (hash >>> 31)) >>> 40) / (float) 0xFFFFFF;
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    private record Key(long seed, int x, int z) {}
}