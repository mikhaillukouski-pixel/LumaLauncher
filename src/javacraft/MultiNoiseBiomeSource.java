package javacraft;

import java.util.ArrayList;
import java.util.List;

/**
 * Minecraft Java 1.21.1 6-parameter Multi-Noise Biome Source using exact NormalNoise samplers:
 * Temperature (T), Vegetation/Humidity (H), Continentalness (C), Erosion (E), Depth (D), Weirdness (W).
 */
public final class MultiNoiseBiomeSource {
    private static final class BiomeBox {
        final float t0, t1, h0, h1, c0, c1, e0, e1, d0, d1, w0, w1;
        final int biome;

        BiomeBox(float t0, float t1, float h0, float h1, float c0, float c1,
                 float e0, float e1, float d0, float d1, float w0, float w1, int biome) {
            this.t0 = t0; this.t1 = t1;
            this.h0 = h0; this.h1 = h1;
            this.c0 = c0; this.c1 = c1;
            this.e0 = e0; this.e1 = e1;
            this.d0 = d0; this.d1 = d1;
            this.w0 = w0; this.w1 = w1;
            this.biome = biome;
        }

        double dist2(double t, double h, double c, double e, double d, double w) {
            double dt = t < t0 ? t0 - t : (t > t1 ? t - t1 : 0.0);
            double dh = h < h0 ? h0 - h : (h > h1 ? h - h1 : 0.0);
            double dc = c < c0 ? c0 - c : (c > c1 ? c - c1 : 0.0);
            double de = e < e0 ? e0 - e : (e > e1 ? e - e1 : 0.0);
            double dd = d < d0 ? d0 - d : (d > d1 ? d - d1 : 0.0);
            double dw = w < w0 ? w0 - w : (w > w1 ? w - w1 : 0.0);
            return dt * dt + dh * dh + dc * dc + de * de + dd * dd + dw * dw;
        }
    }

    private final NormalNoise temperature, humidity, continentalness, erosion, ridge, shiftX, shiftZ;
    private final BiomeBox[] boxes;
    private final Noise lushExtent, dripstoneExtent;

    public MultiNoiseBiomeSource(XoroshiroRandom rng) {
        this.temperature = new NormalNoise(rng.fork("minecraft:temperature"), -10, 1.5, 0.0, 0.75);
        this.humidity = new NormalNoise(rng.fork("minecraft:vegetation"), -9, 1.2, 0.85, 0.0, 0.35);
        this.continentalness = new NormalNoise(rng.fork("minecraft:continentalness"), -9, 1.0, 1.2, 1.8, 1.2, 0.5);
        this.erosion = new NormalNoise(rng.fork("minecraft:erosion"), -9, 1.0, 1.0, 0.0, 0.5);
        this.ridge = new NormalNoise(rng.fork("minecraft:ridge"), -8, 1.0, 1.4, 0.5);
        this.shiftX = new NormalNoise(rng.fork("minecraft:offset_x"), -6, 1.0, 0.5);
        this.shiftZ = new NormalNoise(rng.fork("minecraft:offset_z"), -6, 1.0, 0.5);
        lushExtent = new Noise(rng.fork("lush_extent").nextLong());
        dripstoneExtent = new Noise(rng.fork("dripstone_extent").nextLong());
        this.boxes = buildEntries().toArray(new BiomeBox[0]);
    }

    /** Sample climate parameters {T, H, C, E, W, PV} at block (wx, wz) with biome scale multiplier. */
    public double[] sampleClimate(int wx, int wz, double biomeScale) {
        double qx = (wx * biomeScale) * 0.175;
        double qz = (wz * biomeScale) * 0.175;
        double sx = qx + shiftX.sample2(qx, qz) * 28.0;
        double sz = qz + shiftZ.sample2(qx, qz) * 28.0;
        double t = temperature.sample2(sx, sz) * 1.30;
        double h = humidity.sample2(sx, sz) * 1.30;
        double c = continentalness.sample2(sx, sz) * 1.30;
        double e = erosion.sample2(sx, sz) * 1.30;
        double w = ridge.sample2(sx, sz) * 1.25;
        double pv = 1.0 - Math.abs(3.0 * Math.abs(w) - 2.0);
        return new double[]{t, h, c, e, w, pv};
    }

    public int sampleSurfaceBiome(int wx, int wz, double biomeScale) {
        double[] cl = sampleClimate(wx, wz, biomeScale);
        return lookup(cl[0], cl[1], cl[2], cl[3], 0.0, cl[4]);
    }

    public int sampleBiomeAtDepth(double[] cl, double depth, int x, int y, int z, int surface) {
        int biome = lookup(cl[0], cl[1], cl[2], cl[3], depth, cl[4]);
        // Humidity spans whole regions. Limit growth to local pockets at individual depths.
        if (biome == WorldGen.BIOME_LUSH_CAVES
                && lushExtent.noise3(x*.022 + .37, y*.035 + .53, z*.022 + .71) < .29) return surface;
        // Inland climate is only a prerequisite. Separate clusters horizontally and vertically.
        if (biome == WorldGen.BIOME_DRIPSTONE_CAVES
                && dripstoneExtent.noise3(x*.021 + .61, y*.038 + .27, z*.021 + .43) < .30) return surface;
        return biome;
    }

    public int lookup(double t, double h, double c, double e, double d, double w) {
        int best = WorldGen.BIOME_PLAINS;
        double bestD2 = Double.POSITIVE_INFINITY;
        for (int i = 0; i < boxes.length; i++) {
            // Ordinary terrain competes at both ends of the depth range.
            int id = boxes[i].biome;
            boolean cave = id >= WorldGen.BIOME_LUSH_CAVES && id <= WorldGen.BIOME_DEEP_DARK;
            if ((id == WorldGen.BIOME_LUSH_CAVES && h < .32)
                    || (id == WorldGen.BIOME_DRIPSTONE_CAVES && c < .37)
                    || (id == WorldGen.BIOME_DEEP_DARK && (e > -.35 || d < .8))) continue;
            double d2 = boxes[i].dist2(t, h, c, e, cave ? d : Math.min(d, 1-d), w);
            if (d2 < bestD2 || (id == WorldGen.BIOME_DEEP_DARK && d2 == 0)) {
                bestD2 = d2;
                best = boxes[i].biome;
                if (d2 == 0.0 && d < .8) return best;
            }
        }
        return best;
    }

    private static final float[][] T = {
            {-1.00f, -0.45f}, {-0.45f, -0.15f}, {-0.15f, 0.20f}, {0.20f, 0.55f}, {0.55f, 1.00f}
    };
    private static final float[][] H = {
            {-1.00f, -0.35f}, {-0.35f, -0.10f}, {-0.10f, 0.10f}, {0.10f, 0.30f}, {0.30f, 1.00f}
    };
    private static final float FULL = 1.0f;

    private static void add(List<BiomeBox> l, float t0, float t1, float h0, float h1,
                            float c0, float c1, float e0, float e1, float d0, float d1,
                            float w0, float w1, int b) {
        l.add(new BiomeBox(t0, t1, h0, h1, c0, c1, e0, e1, d0, d1, w0, w1, b));
    }

    private static List<BiomeBox> buildEntries() {
        List<BiomeBox> l = new ArrayList<>(128);
        float dSurf = 0.0f;

        // 1. Oceans & Mushroom Fields (D ~ 0)
        add(l, -1f, 1f, -1f, 1f, -1.20f, -0.78f, -1f, 1f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_MUSHROOM_FIELDS);
        int[] oceans = {WorldGen.BIOME_FROZEN_OCEAN, WorldGen.BIOME_COLD_OCEAN, WorldGen.BIOME_OCEAN,
                WorldGen.BIOME_LUKEWARM_OCEAN, WorldGen.BIOME_WARM_OCEAN};
        int[] deepOceans = {WorldGen.BIOME_DEEP_FROZEN_OCEAN, WorldGen.BIOME_DEEP_COLD_OCEAN, WorldGen.BIOME_DEEP_OCEAN,
                WorldGen.BIOME_DEEP_LUKEWARM_OCEAN, WorldGen.BIOME_WARM_OCEAN};
        for (int ti = 0; ti < 5; ti++) {
            add(l, T[ti][0], T[ti][1], -1f, 1f, -0.455f, -0.19f, -1f, 1f, dSurf, dSurf, -1f, 1f, oceans[ti]);
            add(l, T[ti][0], T[ti][1], -1f, 1f, -0.78f, -0.455f, -1f, 1f, dSurf, dSurf, -1f, 1f, deepOceans[ti]);
        }

        // 2. Rivers (PV < -0.88 -> |W| <= 0.038) across inland C >= -0.08
        add(l, T[0][0], T[0][1], -1f, 1f, -0.08f, FULL, -0.25f, 0.55f, dSurf, dSurf, -0.038f, 0.038f, WorldGen.BIOME_FROZEN_RIVER);
        add(l, T[1][0], T[4][1], -1f, 1f, -0.08f, FULL, -0.25f, 0.55f, dSurf, dSurf, -0.038f, 0.038f, WorldGen.BIOME_RIVER);

        // 3. Coasts / Beaches (C in [-0.19, -0.11])
        add(l, T[0][0], T[0][1], -1f, 1f, -0.19f, -0.11f, -0.2225f, 1f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_SNOWY_BEACH);
        add(l, T[1][0], T[3][1], -1f, 1f, -0.19f, -0.11f, -0.2225f, 1f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_BEACH);
        add(l, T[1][0], T[3][1], -1f, 1f, -0.19f, -0.11f, -1f, -0.2225f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_STONY_SHORE);
        add(l, T[4][0], T[4][1], -1f, 1f, -0.19f, -0.11f, -1f, 1f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_DESERT);

        // 3b. Windswept hills & savanna (must precede Middle Land & Swamps so d2==0 isn't shadowed)
        add(l, T[1][0], T[2][1], -1f, 1f, -0.11f, 1.0f, 0.35f, 0.55f, dSurf, dSurf, 0.45f, 0.85f, WorldGen.BIOME_WINDSWEPT_HILLS);
        add(l, T[1][0], T[2][1], -1f, 1f, -0.11f, 1.0f, 0.35f, 0.55f, dSurf, dSurf, -0.85f, -0.45f, WorldGen.BIOME_WINDSWEPT_HILLS);
        add(l, T[3][0], T[4][1], -1f, 1f, -0.11f, 1.0f, 0.35f, 0.55f, dSurf, dSurf, 0.45f, 0.85f, WorldGen.BIOME_WINDSWEPT_SAVANNA);
        add(l, T[3][0], T[4][1], -1f, 1f, -0.11f, 1.0f, 0.35f, 0.55f, dSurf, dSurf, -0.85f, -0.45f, WorldGen.BIOME_WINDSWEPT_SAVANNA);

        // 4. Middle Land Biomes (E in [-0.2225, 0.45], C in [-0.11, 1.0])
        int[][] midNegW = {
                {WorldGen.BIOME_SNOWY_PLAINS, WorldGen.BIOME_SNOWY_PLAINS, WorldGen.BIOME_SNOWY_TAIGA, WorldGen.BIOME_SNOWY_TAIGA, WorldGen.BIOME_TAIGA},
                {WorldGen.BIOME_PLAINS, WorldGen.BIOME_PLAINS, WorldGen.BIOME_FOREST, WorldGen.BIOME_TAIGA, WorldGen.BIOME_OLD_GROWTH_TAIGA},
                {WorldGen.BIOME_PLAINS, WorldGen.BIOME_PLAINS, WorldGen.BIOME_FOREST, WorldGen.BIOME_BIRCH, WorldGen.BIOME_DARK_FOREST},
                {WorldGen.BIOME_SAVANNA, WorldGen.BIOME_SAVANNA, WorldGen.BIOME_FOREST, WorldGen.BIOME_JUNGLE, WorldGen.BIOME_JUNGLE},
                {WorldGen.BIOME_DESERT, WorldGen.BIOME_DESERT, WorldGen.BIOME_DESERT, WorldGen.BIOME_DESERT, WorldGen.BIOME_DESERT}
        };
        int[][] midPosW = {
                {WorldGen.BIOME_SNOWY_PLAINS, WorldGen.BIOME_ICE_SPIKES, WorldGen.BIOME_SNOWY_TAIGA, WorldGen.BIOME_SNOWY_TAIGA, WorldGen.BIOME_TAIGA},
                {WorldGen.BIOME_PLAINS, WorldGen.BIOME_PLAINS, WorldGen.BIOME_FOREST, WorldGen.BIOME_TAIGA, WorldGen.BIOME_OLD_GROWTH_TAIGA},
                {WorldGen.BIOME_FLOWER_FOREST, WorldGen.BIOME_PLAINS, WorldGen.BIOME_FOREST, WorldGen.BIOME_BIRCH, WorldGen.BIOME_DARK_FOREST},
                {WorldGen.BIOME_SAVANNA, WorldGen.BIOME_SAVANNA, WorldGen.BIOME_PLAINS, WorldGen.BIOME_SPARSE_JUNGLE, WorldGen.BIOME_BAMBOO_JUNGLE},
                {WorldGen.BIOME_DESERT, WorldGen.BIOME_DESERT, WorldGen.BIOME_DESERT, WorldGen.BIOME_DESERT, WorldGen.BIOME_DESERT}
        };
        for (int ti = 0; ti < 5; ti++) {
            for (int hi = 0; hi < 5; hi++) {
                add(l, T[ti][0], T[ti][1], H[hi][0], H[hi][1], -0.11f, 1.0f, -0.2225f, 0.45f, dSurf, dSurf, -1.0f, -0.05f, midNegW[ti][hi]);
                add(l, T[ti][0], T[ti][1], H[hi][0], H[hi][1], -0.11f, 1.0f, -0.2225f, 0.45f, dSurf, dSurf, 0.05f, 1.0f, midPosW[ti][hi]);
            }
        }

        // 5. Swamps & Mangrove Swamps (E6 [0.45, 1.0], low/valley PV)
        add(l, T[1][0], T[2][1], -1f, 1f, -0.11f, 1.0f, 0.45f, 1.0f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_SWAMP);
        add(l, T[3][0], T[4][1], -1f, 1f, -0.11f, 1.0f, 0.45f, 1.0f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_MANGROVE_SWAMP);

        // 6. Badlands & Plateau Biomes (E in [-0.375, -0.2225], C >= 0.03)
        add(l, T[4][0], T[4][1], H[0][0], H[1][1], 0.03f, 1.0f, -0.375f, 0.05f, dSurf, dSurf, -1f, 0f, WorldGen.BIOME_BADLANDS);
        add(l, T[4][0], T[4][1], H[0][0], H[1][1], 0.03f, 1.0f, -0.375f, 0.05f, dSurf, dSurf, 0f, 1f, WorldGen.BIOME_ERODED_BADLANDS);
        add(l, T[4][0], T[4][1], H[2][0], H[4][1], 0.03f, 1.0f, -0.375f, 0.05f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_WOODED_BADLANDS);
        add(l, T[0][0], T[0][1], -1f, 1f, 0.03f, 1.0f, -0.375f, -0.2225f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_SNOWY_SLOPES);
        add(l, T[1][0], T[1][1], -1f, 1f, 0.03f, 1.0f, -0.375f, -0.2225f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_GROVE);
        add(l, T[2][0], T[2][1], H[0][0], H[2][1], 0.03f, 1.0f, -0.375f, -0.2225f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_MEADOW);
        add(l, T[2][0], T[2][1], H[3][0], H[4][1], 0.03f, 1.0f, -0.375f, -0.2225f, dSurf, dSurf, -1f, 0f, WorldGen.BIOME_MEADOW);
        add(l, T[2][0], T[2][1], H[3][0], H[4][1], 0.03f, 1.0f, -0.375f, -0.2225f, dSurf, dSurf, 0f, 1f, WorldGen.BIOME_CHERRY_GROVE);
        add(l, T[3][0], T[3][1], -1f, 1f, 0.03f, 1.0f, -0.375f, -0.2225f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_SAVANNA);

        // 7. High Peaks & Windswept Mountains (E in [-1.0, -0.375], C >= 0.03)
        add(l, T[0][0], T[1][1], -1f, 1f, 0.03f, 1.0f, -1.0f, -0.375f, dSurf, dSurf, -1f, 0f, WorldGen.BIOME_FROZEN_PEAKS);
        add(l, T[0][0], T[1][1], -1f, 1f, 0.03f, 1.0f, -1.0f, -0.375f, dSurf, dSurf, 0f, 1f, WorldGen.BIOME_JAGGED_PEAKS);
        add(l, T[2][0], T[2][1], -1f, 1f, 0.03f, 1.0f, -1.0f, -0.375f, dSurf, dSurf, -1f, 1f, WorldGen.BIOME_MOUNTAINS);
        add(l, T[3][0], T[3][1], -1f, 1f, 0.03f, 1.0f, -1.0f, -0.48f, dSurf, dSurf, -1.0f, -0.42f, WorldGen.BIOME_STONY_PEAKS);
        add(l, T[3][0], T[3][1], -1f, 1f, 0.03f, 1.0f, -1.0f, -0.48f, dSurf, dSurf, 0.42f, 1.0f, WorldGen.BIOME_STONY_PEAKS);
        add(l, T[3][0], T[3][1], -1f, 1f, 0.03f, 1.0f, -1.0f, -0.375f, dSurf, dSurf, -0.42f, 0.42f, WorldGen.BIOME_WINDSWEPT_SAVANNA);
        add(l, T[3][0], T[3][1], -1f, 1f, 0.03f, 1.0f, -0.48f, -0.375f, dSurf, dSurf, -1.0f, -0.42f, WorldGen.BIOME_WINDSWEPT_SAVANNA);
        add(l, T[3][0], T[3][1], -1f, 1f, 0.03f, 1.0f, -0.48f, -0.375f, dSurf, dSurf, 0.42f, 1.0f, WorldGen.BIOME_WINDSWEPT_SAVANNA);
        add(l, T[4][0], T[4][1], -1f, 1f, 0.03f, 1.0f, -1.0f, -0.375f, dSurf, dSurf, -1f, 0f, WorldGen.BIOME_BADLANDS);
        add(l, T[4][0], T[4][1], -1f, 1f, 0.03f, 1.0f, -1.0f, -0.375f, dSurf, dSurf, 0f, 1f, WorldGen.BIOME_ERODED_BADLANDS);

        // 8. Underground 3D Biomes (Depth D >= 0.25)
        add(l, -1f, 1f, 0.35f, 1.0f, -1f, 1f, -1f, 1f, 0.25f, 0.88f, -1f, 1f, WorldGen.BIOME_LUSH_CAVES);
        add(l, -1f, 1f, -1f, 1f, 0.35f, 1.0f, -1f, 1f, 0.25f, 0.88f, -1f, 1f, WorldGen.BIOME_DRIPSTONE_CAVES);
        add(l, -1f, 1f, -1f, 1f, -1f, 1f, -1.0f, -0.35f, 0.85f, 1.2f, -1f, 1f, WorldGen.BIOME_DEEP_DARK);

        return l;
    }
}
