package javacraft;

import java.util.Random;

/**
 * Deterministic 6-noise 1.21.1 biome, terrain, cave, ore, village, stronghold,
 * Nether (all 5 biomes), and The End generator (thread-safe for background workers).
 */
public final class WorldGen {
    public static final int SEA_LEVEL = 62;
    public static final int NETHER_HEIGHT = 128;
    public static final int LAVA_ZONE_MAX_Y = -55;
    public static final int NETHER_LAVA_LEVEL = 31;

    // Preserve IDs 0..9 for backward compatibility, extended through 32 for 1.21.1 Overworld / Nether / End
    public static final int BIOME_PLAINS = 0;
    public static final int BIOME_FOREST = 1;
    public static final int BIOME_BIRCH = 2;
    public static final int BIOME_TAIGA = 3;
    public static final int BIOME_DESERT = 4;
    public static final int BIOME_MOUNTAINS = 5;
    public static final int BIOME_OCEAN = 6;
    public static final int BIOME_NETHER = 7;
    public static final int BIOME_BADLANDS = 8;
    public static final int BIOME_BASALT_DELTAS = 9;
    public static final int BIOME_DEEP_OCEAN = 10;
    public static final int BIOME_RIVER = 11;
    public static final int BIOME_BEACH = 12;
    public static final int BIOME_SAVANNA = 13;
    public static final int BIOME_JUNGLE = 14;
    public static final int BIOME_DARK_FOREST = 15;
    public static final int BIOME_CHERRY_GROVE = 16;
    public static final int BIOME_SWAMP = 17;
    public static final int BIOME_MANGROVE_SWAMP = 18;
    public static final int BIOME_MUSHROOM_FIELDS = 19;
    public static final int BIOME_SNOWY_PLAINS = 20;
    public static final int BIOME_ICE_SPIKES = 21;
    public static final int BIOME_MEADOW = 22;
    public static final int BIOME_FROZEN_PEAKS = 23;
    public static final int BIOME_STONY_PEAKS = 24;
    public static final int BIOME_OLD_GROWTH_TAIGA = 25;
    public static final int BIOME_CRIMSON_FOREST = 26;
    public static final int BIOME_WARPED_FOREST = 27;
    public static final int BIOME_SOUL_SAND_VALLEY = 28;
    public static final int BIOME_THE_END = 29;
    public static final int BIOME_END_HIGHLANDS = 30;
    public static final int BIOME_END_MIDLANDS = 31;
    public static final int BIOME_SMALL_END_ISLANDS = 32;
    public static final int BIOME_FROZEN_OCEAN = 33;
    public static final int BIOME_DEEP_FROZEN_OCEAN = 34;
    public static final int BIOME_COLD_OCEAN = 35;
    public static final int BIOME_DEEP_COLD_OCEAN = 36;
    public static final int BIOME_LUKEWARM_OCEAN = 37;
    public static final int BIOME_DEEP_LUKEWARM_OCEAN = 38;
    public static final int BIOME_WARM_OCEAN = 39;
    public static final int BIOME_FROZEN_RIVER = 40;
    public static final int BIOME_SNOWY_BEACH = 41;
    public static final int BIOME_STONY_SHORE = 42;
    public static final int BIOME_SNOWY_TAIGA = 43;
    public static final int BIOME_FLOWER_FOREST = 44;
    public static final int BIOME_SPARSE_JUNGLE = 45;
    public static final int BIOME_BAMBOO_JUNGLE = 46;
    public static final int BIOME_ERODED_BADLANDS = 47;
    public static final int BIOME_WOODED_BADLANDS = 48;
    public static final int BIOME_SNOWY_SLOPES = 49;
    public static final int BIOME_GROVE = 50;
    public static final int BIOME_JAGGED_PEAKS = 51;
    public static final int BIOME_WINDSWEPT_HILLS = 52;
    public static final int BIOME_WINDSWEPT_SAVANNA = 53;
    public static final int BIOME_LUSH_CAVES = 54;
    public static final int BIOME_DRIPSTONE_CAVES = 55;
    public static final int BIOME_DEEP_DARK = 56;
    public static final int BIOME_END_BARRENS = 57;

    public static final String[] BIOME_NAMES = {
            "Равнина", "Лес", "Берёзовый лес", "Тайга", "Пустыня", "Горы", "Океан",
            "Нижний мир", "Пустоши", "Базальтовые дельты", "Глубокий океан", "Река", "Пляж",
            "Саванна", "Джунгли", "Тёмный лес", "Вишнёвая роща", "Болото", "Мангровое болото",
            "Грибные поля", "Заснеженные равнины", "Ледяные пики", "Луг",
            "Ледяные вершины", "Каменистые вершины", "Вековая тайга",
            "Багровый лес", "Искажённый лес", "Долина песка душ",
            "Энд", "Возвышенности Энда", "Равнины Энда", "Малые острова Энда",
            "Замёрзший океан", "Глубокий замёрзший океан", "Холодный океан", "Глубокий холодный океан",
            "Тепловатый океан", "Глубокий тепловатый океан", "Тёплый океан",
            "Замёрзшая река", "Заснеженный пляж", "Каменистый берег",
            "Заснеженная тайга", "Цветочный лес", "Редкие джунгли", "Бамбуковые джунгли",
            "Выветренные пустоши", "Лесистые пустоши", "Заснеженные склоны", "Роща",
            "Острые вершины", "Выветренные холмы", "Выветренная саванна",
            "Пышные пещеры", "Карстовые пещеры", "Тёмные глубины", "Окраины Энда"
    };

    public static final String[] BIOME_KEYS = {
            "plains", "forest", "birch_forest", "taiga", "desert", "mountains", "ocean",
            "nether_wastes", "badlands", "basalt_deltas", "deep_ocean", "river", "beach",
            "savanna", "jungle", "dark_forest", "cherry_grove", "swamp", "mangrove_swamp",
            "mushroom_fields", "snowy_plains", "ice_spikes", "meadow",
            "frozen_peaks", "stony_peaks", "old_growth_pine_taiga",
            "crimson_forest", "warped_forest", "soul_sand_valley",
            "the_end", "end_highlands", "end_midlands", "small_end_islands",
            "frozen_ocean", "deep_frozen_ocean", "cold_ocean", "deep_cold_ocean",
            "lukewarm_ocean", "deep_lukewarm_ocean", "warm_ocean",
            "frozen_river", "snowy_beach", "stony_shore",
            "snowy_taiga", "flower_forest", "sparse_jungle", "bamboo_jungle",
            "eroded_badlands", "wooded_badlands", "snowy_slopes", "grove",
            "jagged_peaks", "windswept_hills", "windswept_savanna",
            "lush_caves", "dripstone_caves", "deep_dark", "end_barrens"
    };

    public static final int[] OVERWORLD_SINGLE_BIOME_POOL = java.util.stream.IntStream
            .range(0, BIOME_KEYS.length).filter(WorldGen::isOverworldBiome).toArray();

    private final long seed;
    public long seed() { return seed; }
    public final int worldType; // 0=Default, 1=Superflat, 2=Large Biomes, 3=Amplified, 4=Single Biome
    public final int singleBiome;
    public final boolean generateStructures;
    private final XoroshiroRandom rootRng;
    public final MultiNoiseBiomeSource biomeSource;
    private final SurfaceBuilder surfaceBuilder;
    private final NormalNoise jaggedNN, terrain3dNN, aqBarrierNN, aqFloodNN, aqSpreadNN, aqLavaNN;
    private final Noise contNoise, erosionNoise, weirdNoise, detailNoise, tempNoise, humidNoise;
    private final Noise caveNoiseA, caveNoiseB, ridgeNoise, endNoise;
    private final Noise cheeseNoise, pillarNoise, noodleNoiseA, noodleNoiseB, noodleMaskNoise;
    final Noise sprucePatches;
    private final Noise spaghettiWidthNoise, dripstoneNoise, veinToggleNoise, veinNoiseA, veinNoiseB, netherBiomeNoise;

    public WorldGen(long seed) {
        this(seed, 0, 0, true);
    }

    public WorldGen(long seed, int worldType, int singleBiome, boolean generateStructures) {
        this.seed = seed;
        this.worldType = Math.max(0, Math.min(4, worldType));
        int sb = Math.max(0, Math.min(BIOME_NAMES.length - 1, singleBiome));
        this.singleBiome = isOverworldBiome(sb) ? sb : BIOME_PLAINS;
        this.generateStructures = generateStructures;
        this.rootRng = new XoroshiroRandom(seed);
        this.biomeSource = new MultiNoiseBiomeSource(rootRng.fork("minecraft:overworld_biomes"));
        this.surfaceBuilder = new SurfaceBuilder(rootRng.fork("minecraft:surface_builder"));
        this.jaggedNN = new NormalNoise(rootRng.fork("minecraft:jagged"), -6, 1.0);
        this.terrain3dNN = new NormalNoise(rootRng.fork("minecraft:terrain_3d"), -6, 1.0, 1.0, 1.0);
        this.aqBarrierNN = new NormalNoise(rootRng.fork("minecraft:aquifer_barrier"), -3, 1.0);
        this.aqFloodNN = new NormalNoise(rootRng.fork("minecraft:aquifer_fluid_level_floodedness"), -7, 1.0);
        this.aqSpreadNN = new NormalNoise(rootRng.fork("minecraft:aquifer_fluid_level_spread"), -5, 1.0);
        this.aqLavaNN = new NormalNoise(rootRng.fork("minecraft:aquifer_lava"), -1, 1.0);
        contNoise = new Noise(seed ^ 0x1337BEEFL);
        erosionNoise = new Noise(seed ^ 0xE705109AL);
        weirdNoise = new Noise(seed ^ 0x9E3779B9L);
        detailNoise = new Noise(seed ^ 0xCAFEBABEL);
        tempNoise = new Noise(seed ^ 0x55AA1234L);
        humidNoise = new Noise(seed ^ 0x99887766L);
        caveNoiseA = new Noise(seed ^ 0xDEADBEEFL);
        caveNoiseB = new Noise(seed ^ 0xFEEDFACEL);
        ridgeNoise = new Noise(seed ^ 0x42424242L);
        endNoise = new Noise(seed ^ 0xE9D0C7A1L);
        cheeseNoise = new Noise(seed ^ 0x1A2B3C4DL);
        pillarNoise = new Noise(seed ^ 0x5E6F7A8BL);
        noodleNoiseA = new Noise(seed ^ 0x9C8D7E6FL);
        noodleNoiseB = new Noise(seed ^ 0x31415926L);
        noodleMaskNoise = new Noise(seed ^ 0x27182818L);
        spaghettiWidthNoise = new Noise(seed ^ 0x778899AAL);
        sprucePatches = new Noise(seed ^ 0x7d3509bbL);
        dripstoneNoise = new Noise(seed ^ 0x0F1E2D3CL);
        veinToggleNoise = new Noise(seed ^ 0xBADC0FFEL);
        veinNoiseA = new Noise(seed ^ 0xC001D00DL);
        veinNoiseB = new Noise(seed ^ 0x8BADF00DL);
        netherBiomeNoise = new Noise(seed ^ 0x55119933L);
    }

    public static boolean isOverworldBiome(int b) {
        return (b >= 0 && b <= 6) || b == 8 || (b >= 10 && b <= 25) || (b >= 33 && b <= 56);
    }

    public static boolean isSnowBiome(int b) {
        return b == BIOME_SNOWY_PLAINS || b == BIOME_ICE_SPIKES || b == BIOME_FROZEN_PEAKS
                || b == BIOME_FROZEN_OCEAN || b == BIOME_DEEP_FROZEN_OCEAN || b == BIOME_FROZEN_RIVER
                || b == BIOME_SNOWY_BEACH || b == BIOME_SNOWY_TAIGA || b == BIOME_SNOWY_SLOPES
                || b == BIOME_GROVE || b == BIOME_JAGGED_PEAKS;
    }

    public static int grassTint(int biome) {
        switch (biome) {
            case BIOME_DESERT:
            case BIOME_SAVANNA:
            case BIOME_WINDSWEPT_SAVANNA: return 0xBFB755;
            case BIOME_BADLANDS:
            case BIOME_ERODED_BADLANDS:
            case BIOME_WOODED_BADLANDS: return 0x90814D;
            case BIOME_TAIGA:
            case BIOME_SNOWY_TAIGA:
            case BIOME_GROVE: return 0x86B783;
            case BIOME_OLD_GROWTH_TAIGA: return 0x86B87F;
            case BIOME_SNOWY_PLAINS:
            case BIOME_ICE_SPIKES:
            case BIOME_SNOWY_SLOPES:
            case BIOME_SNOWY_BEACH:
            case BIOME_FROZEN_PEAKS:
            case BIOME_JAGGED_PEAKS: return 0x80B497;
            case BIOME_MOUNTAINS:
            case BIOME_STONY_PEAKS:
            case BIOME_WINDSWEPT_HILLS: return 0x8AB689;
            case BIOME_FOREST:
            case BIOME_FLOWER_FOREST: return 0x79C05A;
            case BIOME_BIRCH: return 0x88BB67;
            case BIOME_DARK_FOREST: return 0x507A32;
            case BIOME_JUNGLE:
            case BIOME_BAMBOO_JUNGLE: return 0x59C93C;
            case BIOME_SPARSE_JUNGLE: return 0x64C73F;
            case BIOME_CHERRY_GROVE: return 0xB6DB61;
            case BIOME_MEADOW: return 0x83BB6D;
            case BIOME_SWAMP:
            case BIOME_MANGROVE_SWAMP: return 0x6A7039;
            case BIOME_MUSHROOM_FIELDS: return 0x55C93F;
            case BIOME_LUSH_CAVES: return 0x72C44B;
            default: return Textures.GRASS;
        }
    }

    public static int foliageTint(int biome) {
        switch (biome) {
            case BIOME_DESERT:
            case BIOME_SAVANNA:
            case BIOME_WINDSWEPT_SAVANNA: return 0xAEA42A;
            case BIOME_BADLANDS:
            case BIOME_ERODED_BADLANDS:
            case BIOME_WOODED_BADLANDS: return 0x9E814D;
            case BIOME_TAIGA:
            case BIOME_SNOWY_TAIGA:
            case BIOME_GROVE:
            case BIOME_OLD_GROWTH_TAIGA: return 0x68A46C;
            case BIOME_FOREST:
            case BIOME_FLOWER_FOREST: return 0x59AE30;
            case BIOME_DARK_FOREST: return 0x507A32;
            case BIOME_JUNGLE:
            case BIOME_SPARSE_JUNGLE:
            case BIOME_BAMBOO_JUNGLE: return 0x30BB0B;
            case BIOME_CHERRY_GROVE: return 0xB6DB61;
            case BIOME_SWAMP: return 0x6A7039;
            case BIOME_MANGROVE_SWAMP: return 0x8DB127;
            default: return Textures.FOLIAGE;
        }
    }

    private static double smoothstep(double e0, double e1, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - e0) / (e1 - e0)));
        return t * t * (3.0 - 2.0 * t);
    }

    private static double sabs(double v) {
        return Math.sqrt(v * v + 0.0025);
    }

    private double sampleCont(int wx, int wz, double bs) {
        double wpx = ridgeNoise.noise2(wx * 0.0014 * bs, wz * 0.0014 * bs) * 28.0;
        double wpz = ridgeNoise.noise2(wx * 0.0014 * bs + 91.3, wz * 0.0014 * bs - 47.1) * 28.0;
        return contNoise.fbm2((wx + wpx) * 0.0020 * bs, (wz + wpz) * 0.0020 * bs, 3, 0.5, 2.0);
    }

    private double sampleErosion(int wx, int wz, double bs) {
        return erosionNoise.fbm2(wx * 0.0026 * bs, wz * 0.0026 * bs, 3, 0.5, 2.0);
    }

    private double sampleWeird(int wx, int wz, double bs) {
        return weirdNoise.fbm2(wx * 0.0030 * bs, wz * 0.0030 * bs, 3, 0.5, 2.0);
    }

    private void adjustSingleBiomeClimate(double[] cl) {
        if (worldType != 4) return;
        if (singleBiome == BIOME_MOUNTAINS || singleBiome == BIOME_FROZEN_PEAKS || singleBiome == BIOME_JAGGED_PEAKS || singleBiome == BIOME_STONY_PEAKS) {
            cl[2] = Math.max(0.28, cl[2]);
            cl[3] = Math.min(-0.48, cl[3]);
            cl[5] = Math.max(0.45, cl[5]);
        } else if (singleBiome == BIOME_OCEAN || singleBiome == BIOME_DEEP_OCEAN || singleBiome == BIOME_COLD_OCEAN
                || singleBiome == BIOME_DEEP_COLD_OCEAN || singleBiome == BIOME_LUKEWARM_OCEAN || singleBiome == BIOME_DEEP_LUKEWARM_OCEAN
                || singleBiome == BIOME_FROZEN_OCEAN || singleBiome == BIOME_DEEP_FROZEN_OCEAN || singleBiome == BIOME_WARM_OCEAN) {
            cl[2] = Math.min(-0.35, cl[2]);
        } else {
            cl[2] = Math.max(0.08, cl[2]);
        }
    }

    public int biomeAt(int wx, int wz) {
        if (worldType == 1) return BIOME_PLAINS;
        if (worldType == 4) return singleBiome;
        double bs = (worldType == 2) ? 0.25 : 1.0;
        return biomeSource.sampleSurfaceBiome(wx, wz, bs);
    }

    public static int biomeDimension(int biome) {
        if (isOverworldBiome(biome)) return 0;
        if (biome == BIOME_NETHER || biome == BIOME_BASALT_DELTAS
                || (biome >= BIOME_CRIMSON_FOREST && biome <= BIOME_SOUL_SAND_VALLEY)) return 1;
        return 2;
    }

    public int undergroundBiome(int x, int y, int z, int surface) {
        if (worldType == 1 || worldType == 4) return surface;
        double[] cl = biomeSource.sampleClimate(x, z, worldType == 2 ? 0.25 : 1);
        double depth = Math.min(1, (heightFromClimate(x, z, cl) - y) / 128.0);
        if (depth < 0.25) return surface;
        int b = biomeSource.sampleBiomeAtDepth(cl, depth, x, y, z, surface);
        return b >= BIOME_LUSH_CAVES && b <= BIOME_DEEP_DARK ? b : surface;
    }

    private int heightFromClimate(int wx, int wz, double[] cl) {
        double c = cl[2], e = cl[3], pv = cl[5];
        double offset = TerrainShaper.offset(c, e, pv, worldType);
        double jag = TerrainShaper.jaggedness(c, e, pv, worldType);
        double jagVal = (jag > 0.0) ? Math.max(0.0, jaggedNN.sample2(wx, wz)) * jag * 28.0 : 0.0;
        double h = 64.0 + offset * 128.0 + jagVal;
        return Math.max(8, Math.min(Chunk.MAX_Y - 24, (int) Math.round(h)));
    }

    /**
     * C1-continuous 1.21.1 CubicSpline TerrainShaper heightmap driven by NormalNoise C/E/PV + jagged ridges.
     */
    public int heightAt(int wx, int wz) {
        if (worldType == 1) return 3;
        double bs = (worldType == 2) ? 0.25 : 1.0;
        double[] cl = biomeSource.sampleClimate(wx, wz, bs);
        adjustSingleBiomeClimate(cl);
        return heightFromClimate(wx, wz, cl);
    }

    public int treeSurfaceY(int wx, int wz) {
        if (worldType == 1) return 3;
        double bs = (worldType == 2) ? 0.25 : 1.0;
        double[] cl = biomeSource.sampleClimate(wx, wz, bs);
        adjustSingleBiomeClimate(cl);
        double c = cl[2], e = cl[3], pv = cl[5];
        double off = TerrainShaper.offset(c, e, pv, worldType);
        double fac = TerrainShaper.factor(c, e, pv, worldType);
        double jag = TerrainShaper.jaggedness(c, e, pv, worldType);
        double jagVal = (jag > 0.0) ? Math.max(0.0, jaggedNN.sample2(wx, wz)) * jag * 28.0 : 0.0;
        int est = Math.max(8, Math.min(Chunk.MAX_Y - 26, (int) Math.round(64.0 + off * 128.0 + jagVal)));
        double d3Scale = Math.min(0.42, 0.34 / Math.max(0.80, fac));
        double jagD = Math.max(0.0, jaggedNN.sample2(wx, wz)) * jag * 0.22;
        for (int y = Math.min(Chunk.MAX_Y - 26, est + 8); y >= Math.max(SEA_LEVEL - 4, est - 8); y--) {
            double d3 = terrain3dNN.sample(wx, y, wz) * d3Scale;
            double dTerr = (off - (y - 64.0) / 128.0) * fac + d3 + jagD;
            if (dTerr > 0.0) return y;
        }
        return est;
    }

    public boolean isTreeGroundSolid(int wx, int wy, int wz, int biome) {
        if (wy >= Chunk.MAX_Y - 26) return false;
        if (biome != BIOME_MANGROVE_SWAMP && wy <= SEA_LEVEL + 1) return false;
        if (biome == BIOME_MANGROVE_SWAMP && wy < SEA_LEVEL - 3) return false;
        return Math.abs(heightAt(wx + 2, wz) - wy) <= 4
                && Math.abs(heightAt(wx - 2, wz) - wy) <= 4
                && Math.abs(heightAt(wx, wz + 2) - wy) <= 4
                && Math.abs(heightAt(wx, wz - 2) - wy) <= 4;
    }

    private boolean freezeSurface(int biome, int wx, int wz) {
        if (biome == BIOME_FROZEN_OCEAN || biome == BIOME_DEEP_FROZEN_OCEAN) {
            // Sample in world space so floes continue across chunk borders.
            double ice = detailNoise.fbm2(wx * 0.027, wz * 0.027, 3, 0.5, 2.0);
            return ice > (biome == BIOME_DEEP_FROZEN_OCEAN ? 0.08 : -0.12);
        }
        return biome == BIOME_FROZEN_PEAKS || biome == BIOME_JAGGED_PEAKS || biome == BIOME_SNOWY_PLAINS
                || biome == BIOME_ICE_SPIKES || biome == BIOME_SNOWY_BEACH
                || biome == BIOME_FROZEN_RIVER || biome == BIOME_SNOWY_TAIGA || biome == BIOME_SNOWY_SLOPES;
    }

    public void generate(Chunk c) {
        if (worldType == 1) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    c.setBiome(x, z, BIOME_PLAINS);
                    c.set(x, 0, z, Block.BEDROCK);
                    c.set(x, 1, z, Block.DIRT);
                    c.set(x, 2, z, Block.DIRT);
                    c.set(x, 3, z, Block.GRASS);
                }
            }
            StructureGen.stampOverworld(this, c);
            c.recomputeBounds();
            c.generated = true;
            return;
        }
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        int[][] heights = new int[16][16];
        double[][] erGrid = new double[16][16];
        double[][][] colClimate = new double[16][16][6];
        XoroshiroRandom chunkRng = rootRng.forkPos(c.cx, 0, c.cz);
        Random rand = new Random(Noise.hash2(seed, c.cx, c.cz));
        double bs = (worldType == 2) ? 0.25 : 1.0;

        // 0. Sample 5x5 quart climate grid & bilinearly interpolate across 16x16 columns
        double[][][] qClim = new double[5][5][6];
        for (int gz = 0; gz <= 4; gz++) {
            for (int gx = 0; gx <= 4; gx++) {
                qClim[gx][gz] = biomeSource.sampleClimate(bx0 + (gx << 2), bz0 + (gz << 2), bs);
                adjustSingleBiomeClimate(qClim[gx][gz]);
            }
        }
        int chunkMaxH = SEA_LEVEL;
        for (int z = 0; z < 16; z++) {
            int gz = z >> 2;
            double fz = (z & 3) * 0.25;
            for (int x = 0; x < 16; x++) {
                int gx = x >> 2;
                double fx = (x & 3) * 0.25;
                int wx = bx0 + x, wz = bz0 + z;
                double[] cl = colClimate[x][z];
                for (int k = 0; k < 5; k++) {
                    double a0 = qClim[gx][gz][k] + (qClim[gx + 1][gz][k] - qClim[gx][gz][k]) * fx;
                    double a1 = qClim[gx][gz + 1][k] + (qClim[gx + 1][gz + 1][k] - qClim[gx][gz + 1][k]) * fx;
                    cl[k] = a0 + (a1 - a0) * fz;
                }
                cl[5] = 1.0 - Math.abs(3.0 * Math.abs(cl[4]) - 2.0);
                int b = (worldType == 4) ? singleBiome : biomeSource.lookup(cl[0], cl[1], cl[2], cl[3], 0.0, cl[4]);
                c.setBiome(x, z, b);
                erGrid[x][z] = cl[3];
                int h = heightFromClimate(wx, wz, cl);
                heights[x][z] = h;
                if (h > chunkMaxH) chunkMaxH = h;
            }
        }

        // 1. Local Aquifers (Voronoi cells + NormalNoise floodedness/spread/barrier/lava)
        Aquifers aquifers = new Aquifers(c.cx, c.cz);

        // 2. Interpolate terrain separately from the cave network.
        int cyCells = Math.min(48, Math.max(1, ((chunkMaxH + 28 - Chunk.MIN_Y) >> 3) + 1));
        int gridTopY = Math.min(Chunk.MAX_Y - 1, Chunk.MIN_Y + (cyCells << 3));
        int gLen = 5 * (cyCells + 1) * 5;
        float[] densityGrid = new float[gLen];
        float[] veinTGrid = new float[gLen], veinAGrid = new float[gLen], veinBGrid = new float[gLen];
        double[] offQ = new double[25], facQ = new double[25], jagQ = new double[25];
        for (int gz = 0; gz <= 4; gz++) {
            int wxZ = bz0 + (gz << 2);
            for (int gx = 0; gx <= 4; gx++) {
                int wxX = bx0 + (gx << 2);
                int pIdx = gz * 5 + gx;
                double[] cl = qClim[gx][gz];
                offQ[pIdx] = TerrainShaper.offset(cl[2], cl[3], cl[5], worldType);
                facQ[pIdx] = TerrainShaper.factor(cl[2], cl[3], cl[5], worldType);
                jagQ[pIdx] = Math.max(0.0, jaggedNN.sample2(wxX, wxZ)) * TerrainShaper.jaggedness(cl[2], cl[3], cl[5], worldType);
            }
        }
        for (int gy = 0; gy <= cyCells; gy++) {
            int wy = Chunk.MIN_Y + (gy << 3);
            int yBase = gy * 25;
            for (int gz = 0; gz <= 4; gz++) {
                int wz = bz0 + (gz << 2);
                for (int gx = 0; gx <= 4; gx++) {
                    int wx = bx0 + (gx << 2);
                    int qIdx = gz * 5 + gx;
                    int idx = yBase + qIdx;
                    double off = offQ[qIdx], fac = facQ[qIdx];
                    double d3 = terrain3dNN.sample(wx, wy, wz) * Math.min(0.42, 0.34 / Math.max(0.80, fac));
                    double dTerr = (off - (wy - 64.0) / 128.0) * fac + d3 + jagQ[qIdx] * 0.22;
                    if (wy >= 240) {
                        double st = smoothstep(240.0, 320.0, wy);
                        dTerr = dTerr * (1.0 - st) - st;
                    } else if (wy <= -48) {
                        double sb = 1.0 - smoothstep(-64.0, -48.0, wy);
                        dTerr = dTerr * (1.0 - sb) + sb * 1.0;
                    }
                    densityGrid[idx] = (float) dTerr;

                    if (wy < 8) {
                        float vt = (float) veinToggleNoise.noise3(wx * 0.008, wy * 0.012, wz * 0.008);
                        veinTGrid[idx] = vt;
                        if (Math.abs(vt) > 0.28f) {
                            veinAGrid[idx] = (float) veinNoiseA.noise3(wx * 0.040, wy * 0.055, wz * 0.040);
                            veinBGrid[idx] = (float) veinNoiseB.noise3(wx * 0.040, wy * 0.055, wz * 0.040);
                        } else {
                            veinAGrid[idx] = 1f; veinBGrid[idx] = 1f;
                        }
                    }
                }
            }
        }

        // 3. Trilinear 4x8x4 Density Fill + Bedrock/Deepslate Xoroshiro Gradients + 3D Aquifers + Mega Ore Veins
        for (int z = 0; z < 16; z++) {
            int gz = z >> 2;
            float fz = (z & 3) * 0.25f;
            for (int x = 0; x < 16; x++) {
                int gx = x >> 2;
                float fx = (x & 3) * 0.25f;
                int wx = bx0 + x, wz = bz0 + z;
                int hEst = heights[x][z];
                int biome = c.getBiome(x, z);
                int topScanY = Math.max(Math.min(gridTopY, Chunk.MAX_Y - 2), SEA_LEVEL);
                int actualTop = 8;

                for (int y = Chunk.MIN_Y; y <= topScanY; y++) {
                    if (y == Chunk.MIN_Y || (y <= Chunk.MIN_Y + 4 && XoroshiroRandom.positionalUnit(seed ^ 0xBED00CL, wx, y, wz) < (-59.0 - y) / 5.0)) {
                        c.set(x, y, z, Block.BEDROCK);
                        if (y > actualTop) actualTop = y;
                        continue;
                    }
                    float dens = -1f;
                    if (y <= gridTopY) {
                        int yOff = y - Chunk.MIN_Y;
                        int gy = Math.min(cyCells - 1, yOff >> 3);
                        float fy = (yOff - (gy << 3)) * 0.125f;
                        int i000 = (gy * 5 + gz) * 5 + gx;
                        int i100 = i000 + 1, i010 = i000 + 5, i110 = i010 + 1;
                        int i001 = i000 + 25, i101 = i001 + 1, i011 = i001 + 5, i111 = i011 + 1;
                        dens = trilerp(densityGrid, i000, i100, i010, i110, i001, i101, i011, i111, fx, fy, fz);

                        boolean preventOceanDrain = (y >= hEst - 6 && (hEst <= SEA_LEVEL + 2 || biome == BIOME_OCEAN || biome == BIOME_DEEP_OCEAN || biome == BIOME_RIVER
                                || biome == BIOME_FROZEN_OCEAN || biome == BIOME_DEEP_FROZEN_OCEAN || biome == BIOME_COLD_OCEAN || biome == BIOME_DEEP_COLD_OCEAN
                                || biome == BIOME_LUKEWARM_OCEAN || biome == BIOME_DEEP_LUKEWARM_OCEAN || biome == BIOME_WARM_OCEAN || biome == BIOME_FROZEN_RIVER));
                        // Apply thin features after terrain interpolation, in world coordinates.
                        if (dens > 0 && !preventOceanDrain && y > Chunk.MIN_Y + 4 && y < hEst
                                && caveAt(wx, y, wz, hEst - y)) dens = -1;
                        if (dens > 0f || (y <= hEst - 1 && preventOceanDrain)) {
                            int block;
                            if (y <= -8 || (y < 0 && XoroshiroRandom.positionalUnit(seed ^ 0xDEE951L, wx, y, wz) < (-y) / 8.0)) {
                                block = Block.DEEPSLATE;
                            } else {
                                block = Block.STONE;
                            }
                            if (y < 0) {
                                float vt = trilerp(veinTGrid, i000, i100, i010, i110, i001, i101, i011, i111, fx, fy, fz);
                                if (y >= -60 && y <= -8 && vt > 0.36f) {
                                    float va = trilerp(veinAGrid, i000, i100, i010, i110, i001, i101, i011, i111, fx, fy, fz);
                                    float vb = trilerp(veinBGrid, i000, i100, i010, i110, i001, i101, i011, i111, fx, fy, fz);
                                    if (Math.abs(va) < 0.058f && Math.abs(vb) < 0.058f) {
                                        int r = (int) Math.floorMod(Noise.hash2(seed ^ (y * 131L), wx, wz), 100);
                                        block = (r < 3) ? Block.RAW_IRON_BLOCK : (r < 48 ? Block.DEEPSLATE_IRON_ORE : Block.TUFF);
                                    }
                                } else if (y >= -56 && y <= -2 && vt < -0.36f) {
                                    float va = trilerp(veinAGrid, i000, i100, i010, i110, i001, i101, i011, i111, fx, fy, fz);
                                    float vb = trilerp(veinBGrid, i000, i100, i010, i110, i001, i101, i011, i111, fx, fy, fz);
                                    if (Math.abs(va) < 0.058f && Math.abs(vb) < 0.058f) {
                                        int r = (int) Math.floorMod(Noise.hash2(seed ^ (y * 137L), wx, wz), 100);
                                        block = (r < 3) ? Block.RAW_COPPER_BLOCK : (r < 48 ? Block.DEEPSLATE_COPPER_ORE : Block.GRANITE);
                                    }
                                }
                            }
                            c.set(x, y, z, block);
                            if (y > actualTop) actualTop = y;
                            continue;
                        } else if (y < hEst) {
                            int fill = aquifers.fill(wx,y,wz);
                            c.set(x,y,z,fill);
                            if (Block.solid[fill] && y > actualTop) actualTop = y;
                            continue;
                        }
                    }
                    if (y <= SEA_LEVEL) {
                        c.set(x, y, z, (y == SEA_LEVEL && freezeSurface(biome, wx, wz)) ? Block.ICE : Block.WATER);
                    }
                }
                heights[x][z] = Math.max(8, actualTop);
            }
        }

        // 4. Water-Protected Classical CaveCarver & CanyonCarver + Top-Down SurfaceBuilder Rules
        runCaveCarver(c, heights, erGrid, aquifers);
        runCanyonCarver(c, heights, aquifers);
        surfaceBuilder.applySurfaceRules(c, biomeSource, colClimate, heights, chunkRng);

        // 5. Underground Rock Pockets (Dirt, Gravel, Granite, Diorite, Andesite, Tuff)
        orePocket(c, rand, Block.DIRT, 7, 20, 0, 160);
        orePocket(c, rand, Block.GRAVEL, 6, 16, Chunk.MIN_Y, 128);
        orePocket(c, rand, Block.GRANITE, 4, 24, 0, 76);
        orePocket(c, rand, Block.DIORITE, 4, 24, 0, 76);
        orePocket(c, rand, Block.ANDESITE, 4, 24, 0, 76);
        orePocket(c, rand, Block.TUFF, 4, 24, Chunk.MIN_Y, 0);

        // 6. All Minecraft 1.21.1 Overworld Ore Distributions (Uniform / Triangle + Air Exposure Discard)
        placeOre(c, rand, Block.COAL_ORE, Block.DEEPSLATE_COAL_ORE, 30, 17, 136, 320, 0, false, 0f, -1, false);
        placeOre(c, rand, Block.COAL_ORE, Block.DEEPSLATE_COAL_ORE, 20, 17, 0, 192, 96, true, 0.5f, -1, false);
        placeOre(c, rand, Block.COPPER_ORE, Block.DEEPSLATE_COPPER_ORE, 16, 10, -16, 112, 48, true, 0f, -1, true);
        if (dripstoneNoise.noise3(bx0 * 0.024, 16 * 0.032, bz0 * 0.024) > 0.25) {
            placeOre(c, rand, Block.COPPER_ORE, Block.DEEPSLATE_COPPER_ORE, 16, 20, -16, 112, 48, true, 0f, -1, false);
        }
        placeOre(c, rand, Block.IRON_ORE, Block.DEEPSLATE_IRON_ORE, 90, 9, 80, 384, 232, true, 0f, -1, false);
        placeOre(c, rand, Block.IRON_ORE, Block.DEEPSLATE_IRON_ORE, 10, 9, -24, 56, 16, true, 0f, -1, false);
        placeOre(c, rand, Block.IRON_ORE, Block.DEEPSLATE_IRON_ORE, 10, 4, -64, 72, 0, false, 0f, -1, false);
        placeOre(c, rand, Block.GOLD_ORE, Block.DEEPSLATE_GOLD_ORE, 4, 9, -64, 32, -16, true, 0.5f, -1, false);
        if (rand.nextBoolean()) {
            placeOre(c, rand, Block.GOLD_ORE, Block.DEEPSLATE_GOLD_ORE, 1, 9, -64, -48, 0, false, 0.5f, -1, false);
        }
        placeOre(c, rand, Block.GOLD_ORE, Block.DEEPSLATE_GOLD_ORE, 50, 9, 32, 256, 0, false, 0f, BIOME_BADLANDS, false);
        placeOre(c, rand, Block.REDSTONE_ORE, Block.DEEPSLATE_REDSTONE_ORE, 4, 8, -64, 15, 0, false, 0f, -1, false);
        placeOre(c, rand, Block.REDSTONE_ORE, Block.DEEPSLATE_REDSTONE_ORE, 8, 8, -64, -32, -59, true, 0f, -1, false);
        placeOre(c, rand, Block.LAPIS_ORE, Block.DEEPSLATE_LAPIS_ORE, 2, 7, -32, 32, 0, true, 0f, -1, false);
        placeOre(c, rand, Block.LAPIS_ORE, Block.DEEPSLATE_LAPIS_ORE, 4, 7, -64, 64, 0, false, 1.0f, -1, false);
        placeOre(c, rand, Block.DIAMOND_ORE, Block.DEEPSLATE_DIAMOND_ORE, 7, 4, -64, 16, -59, true, 0.5f, -1, false);
        placeOre(c, rand, Block.DIAMOND_ORE, Block.DEEPSLATE_DIAMOND_ORE, 4, 8, -64, 16, -59, true, 0.7f, -1, false);
        placeOre(c, rand, Block.DIAMOND_ORE, Block.DEEPSLATE_DIAMOND_ORE, 4, 8, -64, 16, -59, true, 1.0f, -1, false);
        if (rand.nextInt(9) == 0) {
            placeOre(c, rand, Block.DIAMOND_ORE, Block.DEEPSLATE_DIAMOND_ORE, 1, 12, -64, 16, -59, true, 0.5f, -1, false);
        }
        placeOre(c, rand, Block.EMERALD_ORE, Block.DEEPSLATE_EMERALD_ORE, 100, 1, -16, 320, 232, true, 0f, BIOME_MOUNTAINS, false);
        placeOre(c, rand, Block.EMERALD_ORE, Block.DEEPSLATE_EMERALD_ORE, 100, 1, -16, 320, 232, true, 0f, BIOME_MEADOW, false);
        for(var ore:ModContent.ores){
            long salt=seed^(c.cx*341873128712L)^(c.cz*132897987541L)^Item.key[ore.stone()].hashCode();
            placeOre(c,new Random(salt),ore.stone(),ore.deep(),ore.tries(),ore.size(),
                ore.lo(),ore.hi(),(ore.lo()+ore.hi())/2,ore.triangle(),ore.discard(),-1,false);
        }
        placeAmethystGeodes(c);

        // 7. Cross-chunk-safe Trees, Vegetation, Cave Decor & Fluid Springs
        TreeGen.decorateChunk(this, c, heights);

        // 8. Region-grid Structures & Beardifier (Villages, Pyramids, Igloos, Portals, Shipwrecks, Mineshafts, Dungeons, Strongholds)
        StructureGen.stampOverworld(this, c);

        // 9. Prevent any water-directly-over-lava / lava-next-to-ocean columns across the finished chunk
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                boolean waterCol = false;
                for (int y = Chunk.MAX_Y - 2; y >= Chunk.MIN_Y + 2; y--) {
                    int b = c.get(x, y, z);
                    if (b == Block.WATER) {
                        waterCol = true;
                    } else if (b == Block.LAVA) {
                        boolean adjW = waterCol || nearWater(c, x, y, z) || c.get(x, y + 1, z) == Block.WATER;
                        if (adjW) {
                            if (y <= LAVA_ZONE_MAX_Y && y > Chunk.MIN_Y + 2) {
                                c.set(x, y, z, Block.OBSIDIAN);
                            } else {
                                c.set(x, y, z, waterCol ? Block.WATER : (y < 0 ? Block.DEEPSLATE : Block.STONE));
                            }
                        }
                    } else if (b != Block.AIR) {
                        waterCol = false;
                    }
                }
            }
        }

        if (worldType == 4 && World.wetBiome(singleBiome) && c.cx == 0 && c.cz == 0) spawnIsland(c);
        c.recomputeBounds();
        c.generated = true;
    }

    static void spawnIsland(Chunk c) {
        for (int x=1;x<16;x++) for (int z=1;z<16;z++) {
            int d=(x-8)*(x-8)+(z-8)*(z-8);
            if (d>45) continue;
            int top=SEA_LEVEL+(d<=16?2:d<=30?1:0);
            c.setBiome(x,z,BIOME_PLAINS);
            for (int y=c.topY(x,z);y>top;y--) c.set(x,y,z,Block.AIR);
            for (int y=top;y>=Chunk.MIN_Y+5;y--) {
                if (y<top-3 && Block.opaque[c.get(x,y,z)]) break;
                c.set(x,y,z,y<top-2?Block.STONE:d>16?Block.SAND:y==top?Block.GRASS:Block.DIRT);
            }
        }
        c.recomputeBounds();
    }

    private void placeAmethystGeodes(Chunk c) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        long h = Noise.hash2(seed ^ 0xAE74576E0DEL, c.cx, c.cz);
        if (Math.floorMod(h, 24) != 0) return;
        Random r = new Random(h ^ 0x4C55434B59L);
        // Keep the entire footprint in the chunk whose actual rock we inspect.
        float rad = 4.4f+r.nextFloat()*1.25f;
        int maxR = (int)Math.floor(rad+1.9);
        int gx = bx0+maxR+r.nextInt(16-2*maxR);
        int gz = bz0+maxR+r.nextInt(16-2*maxR);
        int gy = -51+r.nextInt(79);
        int rock=0, samples=0;
        for(int dx=-maxR;dx<=maxR;dx++) for(int dz=-maxR;dz<=maxR;dz++)
            for(int dy=-maxR;dy<=maxR;dy++) {
                if(dx*dx+dy*dy+dz*dz > (rad+1)*(rad+1)) continue;
                samples++;
                if(Block.opaque[c.get(gx-bx0+dx,gy+dy,gz-bz0+dz)]) rock++;
            }
        if(rock < samples*.70) return;
        double angle=r.nextDouble()*2*Math.PI;
        double cos=Math.cos(angle), sin=Math.sin(angle);
        boolean cracked=r.nextInt(4)!=0;
        for (int dz = -maxR; dz <= maxR; dz++) {
            int wz = gz + dz, lz = wz - bz0;
            if (lz < 0 || lz >= 16) continue;
            for (int dx = -maxR; dx <= maxR; dx++) {
                int wx = gx + dx, lx = wx - bx0;
                if (lx < 0 || lx >= 16) continue;
                for (int dy = -maxR; dy <= maxR; dy++) {
                    int y = gy + dy;
                    if (y <= Chunk.MIN_Y + 4 || y >= Chunk.MAX_Y - 12) continue;
                    double d = Math.sqrt(dx*dx + dy*dy + dz*dz)
                            + .65*caveNoiseB.noise3(wx*.19,y*.19,wz*.19);
                    if (d > rad+1) continue;
                    double along = dx*cos + dz*sin;
                    double across = dz*cos - dx*sin + dy*.42 + .4*Math.sin(dy+along);
                    if (cracked && along > 0 && Math.abs(dy)<rad*.72
                            && Math.abs(across)<1.25-.18*Math.abs(dy)) {
                        c.set(lx, y, lz, Block.AIR);
                        continue;
                    }
                    if (d <= rad - 2.4f) {
                        c.set(lx, y, lz, Block.AIR);
                    } else if (d <= rad - 1.3f) {
                        boolean bud = (Math.floorMod(Noise.hash2(seed ^ y, wx, wz), 12) == 0);
                        c.set(lx, y, lz, bud ? Block.BUDDING_AMETHYST : Block.AMETHYST_BLOCK);
                    } else if (d <= rad - 0.2f) {
                        c.set(lx, y, lz, Block.CALCITE);
                    } else if (d <= rad + 1.0f) {
                        c.set(lx, y, lz, Block.SMOOTH_BASALT);
                    }
                }
            }
        }
        // Place Amethyst Clusters inside the hollow crystal interior adjacent to Amethyst/Budding
        for (int dz = -maxR + 1; dz <= maxR - 1; dz++) {
            int wz = gz + dz, lz = wz - bz0;
            if (lz < 0 || lz >= 16) continue;
            for (int dx = -maxR + 1; dx <= maxR - 1; dx++) {
                int wx = gx + dx, lx = wx - bx0;
                if (lx < 0 || lx >= 16) continue;
                for (int dy = -maxR + 1; dy <= maxR - 1; dy++) {
                    int y = gy + dy;
                    if (y <= Chunk.MIN_Y + 4 || c.get(lx, y, lz) != Block.AIR) continue;
                    int below = c.get(lx, y - 1, lz), above = c.get(lx, y + 1, lz);
                    if ((below == Block.BUDDING_AMETHYST || below == Block.AMETHYST_BLOCK)
                            && Math.floorMod(Noise.hash2(seed ^ (y * 31L), wx, wz), 5) == 0) {
                        c.set(lx, y, lz, Block.AMETHYST_CLUSTER);
                    } else if ((above == Block.BUDDING_AMETHYST) && Math.floorMod(Noise.hash2(seed ^ (y * 71L), wx, wz), 4) == 0) {
                        c.set(lx, y, lz, Block.AMETHYST_CLUSTER);
                    }
                }
            }
        }
    }

    private static int badlandsStrata(int y, double det) {
        int band = Math.floorMod(y + (int) Math.round(det * 2.5), 7);
        if (band == 0 || band == 3) return Block.ORANGE_TERRACOTTA;
        if (band == 2) return Block.YELLOW_TERRACOTTA;
        if (band == 5) return Block.RED_TERRACOTTA;
        return Block.TERRACOTTA;
    }

    private static int surfaceBlockAt(int biome, int h, int y, int snowLine, double det, Random rand) {
        if (biome == BIOME_FROZEN_PEAKS) {
            if (det > 0.28 && h > 95) return (det > 0.55) ? Block.BLUE_ICE : Block.PACKED_ICE;
            return Block.SNOW_BLOCK;
        }
        if (biome == BIOME_STONY_PEAKS) {
            if (h > 96 && Math.abs(det - 0.36) < 0.05) return Block.CALCITE;
            return Block.STONE;
        }
        if (biome == BIOME_MOUNTAINS) {
            if (h >= snowLine) return Block.SNOW_BLOCK;
            if (h > 88) return Block.STONE;
            return (y == h) ? Block.GRASS : Block.DIRT;
        }
        if (biome == BIOME_SNOWY_PLAINS || biome == BIOME_ICE_SPIKES) {
            return (y >= h - 1) ? Block.SNOW_BLOCK : Block.DIRT;
        }
        if (biome == BIOME_BADLANDS) {
            return (y == h && h < 84) ? Block.RED_SAND : badlandsStrata(y, det);
        }
        if (biome == BIOME_DESERT) {
            return (y >= h - 2) ? Block.SAND : Block.SANDSTONE;
        }
        if (biome == BIOME_OCEAN || biome == BIOME_DEEP_OCEAN || biome == BIOME_RIVER) {
            if (y < h - 1) return Block.DIRT;
            if (biome == BIOME_RIVER && det > 0.35) return Block.CLAY;
            return (h < SEA_LEVEL - 12 && biome == BIOME_DEEP_OCEAN) ? Block.GRAVEL : Block.SAND;
        }
        if (biome == BIOME_BEACH || (h <= SEA_LEVEL + 2 && biome != BIOME_SWAMP && biome != BIOME_MANGROVE_SWAMP && !isSnowBiome(biome))) {
            return (y >= h - 2) ? Block.SAND : Block.DIRT;
        }
        if (biome == BIOME_MUSHROOM_FIELDS) {
            return (y == h) ? Block.MYCELIUM : Block.DIRT;
        }
        if (biome == BIOME_MANGROVE_SWAMP) {
            return (y >= h - 2) ? Block.MUD : Block.DIRT;
        }
        if (biome == BIOME_OLD_GROWTH_TAIGA) {
            return (y == h) ? (det > -0.15 ? Block.PODZOL : Block.GRASS) : Block.DIRT;
        }
        if (biome == BIOME_TAIGA) {
            return (y == h) ? ((h > 78 || det > 0.30) ? Block.SNOWY_GRASS : Block.GRASS) : Block.DIRT;
        }
        return (y == h) ? Block.GRASS : Block.DIRT;
    }

    // ------------------------------------------------------------------ Rare Biome Villages (32x32 chunk regions!)
    private static final int VILLAGE_REGION = 32; // 32x32 chunks = 512x512 blocks

    /** Returns {vx, vy, vz, biome} if region (rx, rz) contains a valid village, else null. */
    public int[] villageInRegion(int rx, int rz) {
        long h = Noise.hash2(seed ^ 0x7711A6E5L, rx, rz);
        if (Math.floorMod(h, 100) >= 38) return null;
        int vcx = rx * VILLAGE_REGION + 8 + (int) Math.floorMod(h >>> 8, 16);
        int vcz = rz * VILLAGE_REGION + 8 + (int) Math.floorMod(h >>> 16, 16);
        int vx = (vcx << 4) + 8, vz = (vcz << 4) + 8;
        int b = biomeAt(vx, vz);
        if (b != BIOME_PLAINS && b != BIOME_DESERT && b != BIOME_TAIGA && b != BIOME_SNOWY_TAIGA
                && b != BIOME_SAVANNA && b != BIOME_MEADOW && b != BIOME_SNOWY_PLAINS) return null;
        int vy = heightAt(vx, vz);
        if (worldType == 1) return new int[]{vx, vy, vz, b};
        if (vy < SEA_LEVEL + 2 || vy > 92) return null;
        int minH = vy, maxH = vy;
        for (int oz = -16; oz <= 16; oz += 8) {
            for (int ox = -16; ox <= 16; ox += 8) {
                int sh = heightAt(vx + ox, vz + oz);
                if (sh < SEA_LEVEL + 1) return null;
                if (sh < minH) minH = sh;
                if (sh > maxH) maxH = sh;
            }
        }
        if (maxH - minH > 12) return null;
        return new int[]{vx, vy, vz, b};
    }

    public int[] findNearestVillage(int wx, int wz) {
        if (!generateStructures) return null;
        return StructureGen.scanGrid(this, wx, wz, VILLAGE_REGION, 12, this::villageInRegion);
    }

    private volatile int[][] cachedStrongholds;

    /** Deterministic 128 Strongholds across 8 concentric rings (with ring 0 starting near 420..547 for reachable Eye travel). */
    public int[][] strongholdLocations() {
        if (cachedStrongholds != null) return cachedStrongholds;
        int[] ringCounts = {3, 6, 10, 15, 21, 28, 36, 9};
        int[][] res = new int[128][3];
        int idx = 0;
        for (int ring = 0; ring < ringCounts.length; ring++) {
            int count = ringCounts[ring];
            double baseDist = 1408.0 + ring * 3072.0;
            double spread = 1280.0;
            for (int i = 0; i < count; i++) {
                long h = Noise.hash2(seed ^ 0x5790460DL, ring * 64 + i, i * 17 + 3);
                double ang = (i * (Math.PI * 2.0 / count)) + (((h & 1023) / 1023.0) - 0.5) * (Math.PI / count);
                double dist = (idx == 0)
                        ? (420.0 + ((h >>> 10) & 127))
                        : (baseDist + ((h >>> 10) & 1023) / 1023.0 * spread);
                res[idx][0] = (int) Math.round(Math.cos(ang) * dist);
                res[idx][1] = 22;
                res[idx][2] = (int) Math.round(Math.sin(ang) * dist);
                idx++;
            }
        }
        cachedStrongholds = res;
        return res;
    }

    public int[] findNearestStronghold(int wx, int wz) {
        if (!generateStructures || worldType == 1) return null;
        int[][] locs = strongholdLocations();
        int[] best = locs[0];
        long bestD2 = Long.MAX_VALUE;
        for (int[] s : locs) {
            long d2 = (long) (s[0] - wx) * (s[0] - wx) + (long) (s[2] - wz) * (s[2] - wz);
            if (d2 < bestD2) { bestD2 = d2; best = s; }
        }
        return best;
    }

    private void stampStrongholdIfNear(Chunk c) {
        if (!generateStructures) return;
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        for (int[] sh : strongholdLocations()) {
            int sx = sh[0], sy = sh[1], sz = sh[2];
            if (Math.abs((bx0 + 8) - sx) > 20 || Math.abs((bz0 + 8) - sz) > 20) continue;
            Random r = new Random(seed ^ 0xE9DF7A3EL);
            for (int oy = -1; oy <= 6; oy++) {
                for (int oz = -5; oz <= 5; oz++) {
                    for (int ox = -5; ox <= 5; ox++) {
                        boolean shell = (ox == -5 || ox == 5 || oz == -5 || oz == 5 || oy == -1 || oy == 6);
                        int mat = r.nextInt(5) == 0 ? Block.MOSSY_COBBLE : Block.STONE_BRICKS;
                        vSet(c, sx + ox, sy + oy, sz + oz, shell ? mat : Block.AIR, 0);
                    }
                }
            }
            // Entrance stone brick stairs
            for (int s = 0; s < 3; s++) vSet(c, sx - 1 + s, sy, sz + 3, Block.STONE_BRICKS, 0);
            // Center 3x3 lava well + 12 End Portal Frames (2 pre-filled with Eyes!)
            for (int oz = -1; oz <= 1; oz++) {
                for (int ox = -1; ox <= 1; ox++) {
                    vSet(c, sx + ox, sy, sz + oz, Block.STONE_BRICKS, 0);
                    vSet(c, sx + ox, sy + 1, sz + oz, Block.LAVA, 0);
                }
            }
            for (int k = -1; k <= 1; k++) {
                vSet(c, sx + k, sy + 2, sz - 2, Block.END_PORTAL_FRAME, (k == 0) ? 4 : 0);
                vSet(c, sx + k, sy + 2, sz + 2, Block.END_PORTAL_FRAME, (k == 1) ? 4 : 0);
                vSet(c, sx - 2, sy + 2, sz + k, Block.END_PORTAL_FRAME, 0);
                vSet(c, sx + 2, sy + 2, sz + k, Block.END_PORTAL_FRAME, 0);
            }
            // Wall torches
            vSet(c, sx - 4, sy + 3, sz - 4, Block.TORCH, 0);
            vSet(c, sx + 4, sy + 3, sz - 4, Block.TORCH, 0);
            vSet(c, sx - 4, sy + 3, sz + 4, Block.TORCH, 0);
            vSet(c, sx + 4, sy + 3, sz + 4, Block.TORCH, 0);
        }
    }

    private void stampVillageIfNear(Chunk c) {
        if (!generateStructures) return;
        int rx = Math.floorDiv(c.cx, VILLAGE_REGION);
        int rz = Math.floorDiv(c.cz, VILLAGE_REGION);
        int[] v = villageInRegion(rx, rz);
        if (v == null) return;
        int vx = v[0], vy = v[1], vz = v[2], biome = v[3];
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        if (Math.abs((bx0 + 8) - vx) > 56 || Math.abs((bz0 + 8) - vz) > 56) return;
        VillageGen.stampVillage(this, c, vx, vy, vz, biome);
    }

    void stampPath(Chunk c, int wx, int wz) {
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        int y = heightAt(wx, wz);
        if (y <= SEA_LEVEL) return;
        c.set(lx, y, lz, Block.DIRT_PATH);
        if (y + 1 < Chunk.MAX_Y && !Block.solid[c.get(lx, y + 1, lz)]) c.set(lx, y + 1, lz, Block.AIR);
    }

    void vSet(Chunk c, int wx, int wy, int wz, int id, int m) {
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16 || wy < Chunk.MIN_Y + 1 || wy >= Chunk.MAX_Y - 1) return;
        c.set(lx, wy, lz, id);
        if (m != 0) c.setMeta(lx, wy, lz, m);
    }

    void vFillDown(Chunk c, int wx, int wy, int wz, int id) {
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        for (int y = wy - 1; y >= Math.max(Chunk.MIN_Y + 4, wy - 10); y--) {
            if (Block.solid[c.get(lx, y, lz)]) break;
            c.set(lx, y, lz, id);
        }
    }

    void vClearUp(Chunk c, int wx, int wy, int wz, int height) {
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        for (int y = wy; y < Math.min(Chunk.MAX_Y - 1, wy + height); y++) c.set(lx, y, lz, Block.AIR);
    }

    void addPendingVillager(Chunk c, int wx, int wy, int wz, int prof, int vBiome, int jx, int jy, int jz) {
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        if (c.pendingVillagers == null) c.pendingVillagers = new java.util.ArrayList<>();
        c.pendingVillagers.add(new int[]{wx, wy, wz, prof, vBiome, jx, jy, jz});
    }

    void addPendingLootChest(Chunk c, int wx, int wy, int wz) {
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        if (c.pendingLootChests == null) c.pendingLootChests = new java.util.ArrayList<>();
        c.pendingLootChests.add(new int[]{wx, wy, wz});
    }

    void addPendingStructureMob(Chunk c, int wx, int wy, int wz, int mobType) {
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        if (c.pendingStructureMobs == null) c.pendingStructureMobs = new java.util.ArrayList<>();
        c.pendingStructureMobs.add(new int[]{wx, wy, wz, mobType});
    }

    // ------------------------------------------------------------------ Nether Dimension (All 5 Biomes!)
    public int netherBiomeAt(int wx, int wz) {
        double t = netherBiomeNoise.fbm2(wx * 0.0032, wz * 0.0032, 2, 0.5, 2.0);
        double h = humidNoise.fbm2(wx * 0.0032 + 123.4, wz * 0.0032 - 89.2, 2, 0.5, 2.0);
        if (t > 0.28 && h < -0.10) return BIOME_BASALT_DELTAS;
        if (t < -0.24 && h < 0.05) return BIOME_SOUL_SAND_VALLEY;
        if (h > 0.24) return (t > 0.0) ? BIOME_CRIMSON_FOREST : BIOME_WARPED_FOREST;
        return BIOME_NETHER;
    }

    public void generateNether(Chunk c) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        Random rand = new Random(Noise.hash2(seed ^ 0x6666CAFEBABEL, c.cx, c.cz));

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                c.setBiome(x, z, netherBiomeAt(bx0 + x, bz0 + z));
            }
        }

        int cyCells = NETHER_HEIGHT / 4; // 32
        float[] dens = new float[5 * (cyCells + 1) * 5];
        for (int gy = 0; gy <= cyCells; gy++) {
            int wy = gy << 2;
            double yBias;
            if (wy < 22) yBias = (22 - wy) * 0.065;
            else if (wy > 102) yBias = (wy - 102) * 0.065;
            else {
                double mid = (wy - 62.0) / 40.0;
                yBias = -0.34 + 0.30 * (mid * mid);
            }
            for (int gz = 0; gz <= 4; gz++) {
                double wz = bz0 + (gz << 2);
                for (int gx = 0; gx <= 4; gx++) {
                    double wx = bx0 + (gx << 2);
                    double n1 = caveNoiseA.noise3(wx * 0.028, wy * 0.044, wz * 0.028);
                    double n2 = caveNoiseB.noise3(wx * 0.068, wy * 0.088, wz * 0.068) * 0.42;
                    dens[(gy * 5 + gz) * 5 + gx] = (float) (n1 + n2 + yBias);
                }
            }
        }

        for (int z = 0; z < 16; z++) {
            int gz = z >> 2;
            float fz = (z & 3) * 0.25f;
            for (int x = 0; x < 16; x++) {
                int gx = x >> 2;
                float fx = (x & 3) * 0.25f;
                int wx = bx0 + x, wz = bz0 + z;
                int biome = c.getBiome(x, z);
                double patch = detailNoise.fbm2(wx * 0.05, wz * 0.05, 2, 0.5, 2.0);

                for (int y = 0; y < NETHER_HEIGHT; y++) {
                    if (y == 0 || (y <= 4 && rand.nextInt(y + 1) == 0)
                            || y == NETHER_HEIGHT - 1 || (y >= NETHER_HEIGHT - 5 && rand.nextInt(NETHER_HEIGHT - y) == 0)) {
                        c.set(x, y, z, Block.BEDROCK);
                        continue;
                    }
                    int gy = y >> 2;
                    float fy = (y & 3) * 0.25f;
                    int b00 = (gy * 5 + gz) * 5 + gx;
                    int b01 = b00 + 5, b10 = ((gy + 1) * 5 + gz) * 5 + gx, b11 = b10 + 5;
                    float c00 = dens[b00] + (dens[b00 + 1] - dens[b00]) * fx;
                    float c01 = dens[b01] + (dens[b01 + 1] - dens[b01]) * fx;
                    float c10 = dens[b10] + (dens[b10 + 1] - dens[b10]) * fx;
                    float c11 = dens[b11] + (dens[b11 + 1] - dens[b11]) * fx;
                    float val = (c00 + (c01 - c00) * fz) + ((c10 + (c11 - c10) * fz) - (c00 + (c01 - c00) * fz)) * fy;

                    if (val > 0.0f) {
                        if (biome == BIOME_BASALT_DELTAS) c.set(x, y, z, patch > 0.1f ? Block.BASALT : Block.BLACKSTONE);
                        else if (biome == BIOME_SOUL_SAND_VALLEY && val < 0.24f) c.set(x, y, z, patch > 0f ? Block.SOUL_SAND : Block.SOUL_SOIL);
                        else c.set(x, y, z, Block.NETHERRACK);
                    } else if (y <= NETHER_LAVA_LEVEL) {
                        c.set(x, y, z, Block.LAVA);
                    }
                }

                // Surface Biome decoration (Nylium + Soul Sand shores + Basalt Delta magma!)
                for (int y = NETHER_HEIGHT - 8; y >= 6; y--) {
                    int cur = c.get(x, y, z);
                    int abv = c.get(x, y + 1, z);
                    if (cur == Block.AIR || cur == Block.LAVA || cur == Block.BEDROCK) continue;
                    if (abv == Block.AIR) {
                        if (biome == BIOME_CRIMSON_FOREST && cur == Block.NETHERRACK && y > NETHER_LAVA_LEVEL) {
                            c.set(x, y, z, Block.CRIMSON_NYLIUM);
                        } else if (biome == BIOME_WARPED_FOREST && cur == Block.NETHERRACK && y > NETHER_LAVA_LEVEL) {
                            c.set(x, y, z, Block.WARPED_NYLIUM);
                        } else if (biome == BIOME_BASALT_DELTAS && y <= NETHER_LAVA_LEVEL + 3 && patch < -0.25) {
                            c.set(x, y, z, Block.MAGMA_BLOCK);
                        } else if (biome == BIOME_NETHER && y >= NETHER_LAVA_LEVEL - 1 && y <= NETHER_LAVA_LEVEL + 7 && patch > 0.16) {
                            c.set(x, y, z, Block.SOUL_SAND);
                        }
                    }
                }
            }
        }

        // Giant Crimson / Warped Fungi & Basalt Columns
        for (int z = 2; z < 14; z++) {
            for (int x = 2; x < 14; x++) {
                int biome = c.getBiome(x, z);
                if (biome == BIOME_CRIMSON_FOREST || biome == BIOME_WARPED_FOREST) {
                    if (rand.nextFloat() < 0.025f) {
                        for (int y = 33; y < 105; y++) {
                            int top = c.get(x, y, z);
                            if ((biome == BIOME_CRIMSON_FOREST && top == Block.CRIMSON_NYLIUM)
                                    || (biome == BIOME_WARPED_FOREST && top == Block.WARPED_NYLIUM)) {
                                if (c.get(x, y + 1, z) == Block.AIR && c.get(x, y + 6, z) == Block.AIR) {
                                    placeHugeNetherFungus(c, x, y + 1, z, rand, biome == BIOME_WARPED_FOREST);
                                    break;
                                }
                            }
                        }
                    } else if (rand.nextFloat() < 0.04f) {
                        for (int y = 33; y < 105; y++) {
                            int top = c.get(x, y, z);
                            if ((top == Block.CRIMSON_NYLIUM || top == Block.WARPED_NYLIUM) && c.get(x, y + 1, z) == Block.AIR) {
                                c.set(x, y + 1, z, top == Block.WARPED_NYLIUM ? Block.WARPED_FUNGUS : Block.CRIMSON_FUNGUS);
                                break;
                            }
                        }
                    }
                } else if ((biome == BIOME_BASALT_DELTAS || biome == BIOME_SOUL_SAND_VALLEY) && rand.nextFloat() < 0.015f) {
                    for (int y = 33; y < 92; y++) {
                        if ((c.get(x, y, z) == Block.BASALT || c.get(x, y, z) == Block.BLACKSTONE || c.get(x, y, z) == Block.SOUL_SOIL)
                                && c.get(x, y + 1, z) == Block.AIR) {
                            int ph = 3 + rand.nextInt(5);
                            for (int k = 1; k <= ph && y + k < 115 && c.get(x, y + k, z) == Block.AIR; k++) {
                                c.set(x, y + k, z, Block.BASALT);
                            }
                            break;
                        }
                    }
                }
            }
        }

        // Nether Ores
        placeNetherOre(c, rand, Block.NETHER_QUARTZ_ORE, 16, 32, 14, 10, 117, 0, false, 0f);
        placeNetherOre(c, rand, Block.NETHER_GOLD_ORE, 10, 20, 10, 10, 117, 0, false, 0f);
        placeNetherOre(c, rand, Block.ANCIENT_DEBRIS, 1, 1, 1 + rand.nextInt(3), 8, 24, 15, true, 1.0f);
        placeNetherOre(c, rand, Block.ANCIENT_DEBRIS, 1, 1, 1 + rand.nextInt(2), 8, 119, 0, false, 1.0f);

        // Hanging Glowstone clusters
        for (int g = 0; g < 6; g++) {
            int gx = 2 + rand.nextInt(12), gz = 2 + rand.nextInt(12);
            for (int y = NETHER_HEIGHT - 12; y >= 52; y--) {
                int abv = c.get(gx, y + 1, gz);
                if (c.get(gx, y, gz) == Block.AIR && (abv == Block.NETHERRACK || abv == Block.BASALT || abv == Block.BLACKSTONE)) {
                    c.set(gx, y, gz, Block.GLOWSTONE);
                    for (int k = 0; k < 24; k++) {
                        int ox = gx + rand.nextInt(5) - 2, oy = y - rand.nextInt(5), oz = gz + rand.nextInt(5) - 2;
                        if (ox < 1 || ox > 14 || oz < 1 || oz > 14 || oy < 42 || oy >= NETHER_HEIGHT - 6) continue;
                        if (c.get(ox, oy, oz) != Block.AIR) continue;
                        int adjGlow = 0;
                        if (c.get(ox, oy + 1, oz) == Block.GLOWSTONE) adjGlow++;
                        if (c.get(ox - 1, oy, oz) == Block.GLOWSTONE) adjGlow++;
                        if (c.get(ox + 1, oy, oz) == Block.GLOWSTONE) adjGlow++;
                        if (c.get(ox, oy, oz - 1) == Block.GLOWSTONE) adjGlow++;
                        if (c.get(ox, oy, oz + 1) == Block.GLOWSTONE) adjGlow++;
                        if (adjGlow >= 1 && (adjGlow == 1 || rand.nextBoolean())) c.set(ox, oy, oz, Block.GLOWSTONE);
                    }
                    break;
                }
            }
        }

        for (int f = 0; f < 3; f++) {
            int fx = rand.nextInt(16), fz = rand.nextInt(16), fy = 35 + rand.nextInt(65);
            int bel = c.get(fx, fy - 1, fz);
            if (c.get(fx, fy, fz) == Block.AIR && (bel == Block.NETHERRACK || bel == Block.SOUL_SAND || bel == Block.SOUL_SOIL)) {
                c.set(fx, fy, fz, Block.FIRE);
            }
        }

        StructureGen.stampNether(this, c);

        c.recomputeBounds();
        c.generated = true;
    }

    // ------------------------------------------------------------------ The End Dimension (Central Island + 10 Obsidian Pillars + Exit Fountain + Outer Islands!)
    public static int[][] endPillars() {
        int[][] p = new int[10][4]; // {px, pz, radius, topY}
        int[] heights = {76, 79, 82, 85, 88, 91, 94, 97, 100, 103};
        for (int i = 0; i < 10; i++) {
            double ang = i * (Math.PI * 2.0 / 10.0);
            p[i][0] = (int) Math.round(Math.cos(ang) * 43.0);
            p[i][1] = (int) Math.round(Math.sin(ang) * 43.0);
            p[i][2] = (i % 3 == 0) ? 3 : 2;
            p[i][3] = heights[i];
        }
        return p;
    }

    private double endDensity(int x, int z) {
        return endNoise.fbm2(x * 0.011, z * 0.011, 3, 0.5, 2.0)
                + detailNoise.noise2(x * 0.03, z * 0.03) * 0.25;
    }

    private static int outerBiome(double density) {
        if (density > 0.34) return BIOME_END_HIGHLANDS;
        if (density > 0.21) return BIOME_END_MIDLANDS;
        if (density > 0.14) return BIOME_END_BARRENS;
        return BIOME_SMALL_END_ISLANDS;
    }

    public int endBiomeAt(int x, int z) {
        return Math.hypot(x, z) < 880 ? BIOME_THE_END : outerBiome(endDensity(x, z));
    }

    public void generateEnd(Chunk c) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        Random rand = new Random(Noise.hash2(seed ^ 0xE9D57A11L, c.cx, c.cz));
        int[][] pillars = endPillars();

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int wx = bx0 + x, wz = bz0 + z;
                double d = Math.hypot(wx, wz);

                if (d < 105.0) {
                    c.setBiome(x, z, BIOME_THE_END);
                    double n = endNoise.fbm2(wx * 0.045, wz * 0.045, 3, 0.5, 2.0);
                    double edge = 1.0 - smoothstep(55.0, 96.0, d + n * 14.0);
                    if (edge > 0.02) {
                        int top = (int) Math.round(58.0 + edge * 6.0 + n * 2.5);
                        int bot = (int) Math.round(56.0 - edge * 24.0 + n * 5.0);
                        if (d < 10.0) {
                            double blend = smoothstep(5.5, 10.5, d);
                            top = (int) Math.round(62.0 * (1.0 - blend) + top * blend);
                            bot = Math.min(bot, 48);
                        }
                        for (int y = Math.max(12, bot); y <= Math.min(72, top); y++) {
                            c.set(x, y, z, Block.END_STONE);
                        }
                    }
                } else if (d >= 880.0) {
                    double isl = endDensity(wx, wz);
                    int b = outerBiome(isl);
                    c.setBiome(x, z, b);
                    if (isl > 0.14) {
                        double thick = Math.min(1.0, (isl - 0.14) * 2.8);
                        int top = (int) Math.round(56.0 + thick * 12.0);
                        int bot = (int) Math.round(54.0 - thick * 18.0);
                        for (int y = bot; y <= top; y++) c.set(x, y, z, Block.END_STONE);
                        if (b == BIOME_END_HIGHLANDS && x >= 2 && x <= 13 && z >= 2 && z <= 13 && rand.nextFloat() < 0.018f) {
                            placeChorusTree(c, x, top + 1, z, rand);
                        }
                    } else if (isl < -0.18) {
                        // One seed-dependent islet per eligible cell. The margin keeps it inside the cell.
                        long hash = Noise.hash2(seed ^ 0x16af0cL, wx >> 5, wz >> 5);
                        int dx = (wx & 31) - 10 - (int) (hash & 11);
                        int dz = (wz & 31) - 10 - (int) ((hash >>> 8) & 11);
                        int radius = 4 + (int) ((hash >>> 16) & 3);
                        int distance = dx * dx + dz * dz;
                        if (distance <= radius * radius) {
                            int top = 43 + (int) ((hash >>> 20) & 15);
                            int depth = (radius * radius - distance) / radius;
                            for (int y = top - depth; y <= top; y++) c.set(x, y, z, Block.END_STONE);
                        }
                    }
                } else {
                    c.setBiome(x, z, BIOME_THE_END);
                }

                // Arrival Obsidian Platform at (98..102, 48, -2..2) + cleared headroom
                if (wx >= 98 && wx <= 102 && wz >= -2 && wz <= 2) {
                    c.set(x, 48, z, Block.OBSIDIAN);
                    for (int y = 49; y <= 52; y++) c.set(x, y, z, Block.AIR);
                }

                // Central Exit Fountain Frame cleanly centered at (0, 62, 0) across all 4 origin chunks
                if (d < 6.2) {
                    for (int y = 63; y <= 76; y++) c.set(x, y, z, Block.AIR);
                    int fy = 62;
                    if (wx == 0 && wz == 0) {
                        for (int y = fy; y <= fy + 4; y++) c.set(x, y, z, Block.BEDROCK);
                    } else if (Math.abs(wx) + Math.abs(wz) == 1) {
                        c.set(x, fy, z, Block.BEDROCK);
                        c.set(x, fy + 1, z, Block.AIR);
                        int tMeta = (wx == 1) ? 1 : (wx == -1 ? 2 : (wz == 1 ? 3 : 4));
                        c.set(x, fy + 3, z, Block.TORCH);
                        c.setMeta(x, fy + 3, z, tMeta);
                    } else if (Math.abs(wx) <= 3 && Math.abs(wz) <= 3 && !(Math.abs(wx) == 3 && Math.abs(wz) == 3)) {
                        boolean rim = (Math.abs(wx) == 3 || Math.abs(wz) == 3 || (Math.abs(wx) == 2 && Math.abs(wz) == 2));
                        c.set(x, fy, z, Block.BEDROCK);
                        c.set(x, fy + 1, z, rim ? Block.BEDROCK : Block.AIR);
                    }
                }
            }
        }

        // 10 Obsidian Pillars in ring r=43 (with full cross-chunk margin and iron bars cages on pillars 0 & 1)
        for (int pi = 0; pi < pillars.length; pi++) {
            int[] pil = pillars[pi];
            int px = pil[0], pz = pil[1], pr = pil[2], pTop = pil[3];
            if (Math.abs((bx0 + 8) - px) > 16 || Math.abs((bz0 + 8) - pz) > 16) continue;
            for (int z = 0; z < 16; z++) {
                int wz = bz0 + z;
                for (int x = 0; x < 16; x++) {
                    int wx = bx0 + x;
                    int dx = wx - px, dz = wz - pz;
                    if (dx * dx + dz * dz <= pr * pr + 1) {
                        for (int y = 38; y <= pTop; y++) c.set(x, y, z, Block.OBSIDIAN);
                        if (dx == 0 && dz == 0) {
                            c.set(x, pTop + 1, z, Block.BEDROCK);
                        }
                    }
                    if ((pi == 0 || pi == 1) && Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                        for (int y = pTop + 1; y <= pTop + 3; y++) {
                            if (Math.abs(dx) == 1 || Math.abs(dz) == 1 || y == pTop + 3) {
                                c.set(x, y, z, Block.IRON_BARS);
                            }
                        }
                    }
                }
            }
        }

        // Outer End City structures on high outer End Islands
        StructureGen.stampEnd(this, c);

        c.recomputeBounds();
        c.generated = true;
    }

    public int endIslandTopAt(int wx, int wz) {
        if (Math.hypot(wx, wz) < 880.0) return -1;
        double isl = endDensity(wx, wz);
        if (isl <= 0.34) return -1;
        double thick = Math.min(1.0, (isl - 0.14) * 2.8);
        return (int) Math.round(56.0 + thick * 12.0);
    }

    private void placeHugeNetherFungus(Chunk c, int x, int y, int z, Random rand, boolean warped) {
        int stem = warped ? Block.WARPED_STEM : Block.CRIMSON_STEM;
        int cap = warped ? Block.WARPED_WART_BLOCK : Block.NETHER_WART_BLOCK;
        int h = 5 + rand.nextInt(4);
        if (y + h + 3 >= NETHER_HEIGHT - 5) return;
        for (int dy = h - 2; dy <= h + 1; dy++) {
            int r = (dy == h + 1) ? 1 : 2;
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2 && rand.nextBoolean()) continue;
                    int lx = x + dx, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && c.get(lx, y + dy, lz) == Block.AIR) {
                        int b = (rand.nextInt(14) == 0 && dy == h - 1) ? Block.SHROOMLIGHT : cap;
                        c.set(lx, y + dy, lz, b);
                    }
                }
            }
        }
        for (int dy = 0; dy <= h; dy++) c.set(x, y + dy, z, stem);
    }

    private static void placeChorusTree(Chunk c, int x, int y, int z, Random rand) {
        int h = 3 + rand.nextInt(3);
        for (int dy = 0; dy < h; dy++) c.set(x, y + dy, z, Block.CHORUS_PLANT);
        int top = y + h;
        c.set(x, top, z, Block.CHORUS_PLANT);
        if (x > 1) { c.set(x - 1, top, z, Block.CHORUS_PLANT); c.set(x - 1, top + 1, z, Block.CHORUS_FLOWER); }
        if (x < 14) { c.set(x + 1, top, z, Block.CHORUS_PLANT); c.set(x + 1, top + 1, z, Block.CHORUS_FLOWER); }
        c.set(x, top + 1, z, Block.CHORUS_FLOWER);
    }

    private static float trilerp(float[] g, int i000, int i100, int i010, int i110,
                                 int i001, int i101, int i011, int i111, float fx, float fy, float fz) {
        float c00 = g[i000] + (g[i100] - g[i000]) * fx;
        float c10 = g[i010] + (g[i110] - g[i010]) * fx;
        float c01 = g[i001] + (g[i101] - g[i001]) * fx;
        float c11 = g[i011] + (g[i111] - g[i011]) * fx;
        float c0 = c00 + (c10 - c00) * fz;
        float c1 = c01 + (c11 - c01) * fz;
        return c0 + (c1 - c0) * fy;
    }

    private boolean caveAt(int x, int y, int z, int depth) {
        double taper = Math.min(1.0, Math.min((y + 60) / 9.0, depth / 16.0));
        double width = spaghettiWidthNoise.noise3(x*.013, y*.018, z*.013);
        double rough = noodleMaskNoise.noise3(x*.076, y*.082, z*.076);
        double a = caveNoiseA.noise3(x*.025 + 17.3, y*.031, z*.025 + 6.7);
        // Sloped galleries follow a slowly moving elevation, with occasional hillside entrances.
        double elevation = 6 + 43 * pillarNoise.noise2(x*.011 + 2.6, z*.011 - 9.3);
        if (depth > 6 && Math.abs(y-elevation) < 6
                && Math.abs(a) + .008*(y-elevation)*(y-elevation) < .15 + width*.075) return true;
        double radius = (.102 + .058*width + .022*rough) * taper;
        if (depth < 14 && y > SEA_LEVEL+3 && width > .18) radius += .13 * (1 - depth/14.0);
        if (Math.abs(a) < radius) {
            double b = caveNoiseB.noise3(x*.021, y*.038 + 5.2, z*.021);
            if (a*a + b*b < radius*radius) return true;
        }
        if (depth < 6) return false;
        // Layered chambers, with rock ribs and occasional supporting columns.
        double hall = cheeseNoise.noise3(x*.015 + 3.2, y*.024, z*.015 - 1.7)
                + .19*rough + .16*width - .75*(1-taper);
        if (hall > .36) {
            double layer = noodleNoiseB.noise3(x*.008, y*.043, z*.008);
            double pillar = pillarNoise.noise3(x*.052, y*.009, z*.052);
            if (hall > .36 + 1.35*layer*layer + Math.max(0, pillar-.32)*1.6) return true;
        }
        // Narrow secondary passages can intersect both chambers and larger tunnels.
        if (width > -.13) {
            double n = noodleNoiseA.noise3(x*.036, y*.045, z*.036);
            double r = (.063 + .021*rough)*taper;
            if (Math.abs(n)<r && Math.abs(noodleNoiseB.noise3(x*.036+7.5,y*.048,z*.036))<r) return true;
        }
        return false;
    }

    // Each chunk uses a shared-coordinate halo of jittered 3D fluid cells.
    // A lake above a dry passage does not flood the whole column beneath it.
    private static final int MAX_AQUIFER_Y = 46;

    private final class Aquifers {
        private record Cell(int x, int y, int z, int level, int fluid) {}
        private final Cell[] cells = new Cell[9 * 10];

        Aquifers(int cx, int cz) {
            int i = 0;
            for (int gy = -5; gy <= 4; gy++) {
                for (int gz = cz-1; gz <= cz+1; gz++) {
                    for (int gx = cx-1; gx <= cx+1; gx++) {
                        XoroshiroRandom rng = rootRng.forkPos(gx, gy+0x4151, gz);
                        int x = gx*16+4+rng.nextInt(8), y = gy*16+4+rng.nextInt(8), z = gz*16+4+rng.nextInt(8);
                        double flooded = aqFloodNN.sample(x*2.3,y*3.1,z*2.3);
                        int fluid = y < -30 && aqLavaNN.sample(x,y,z) > .42 ? Block.LAVA : Block.WATER;
                        // Decide once per aquifer cell so water stays continuous across chunk borders.
                        boolean wet = fluid == Block.LAVA ? flooded > .15 : flooded > .42 && rng.nextInt(3) != 0;
                        int level = wet ? Math.min(MAX_AQUIFER_Y, y + (int)(aqSpreadNN.sample(x,y,z)*12)) : -999;
                        cells[i++] = new Cell(x,y,z,level,fluid);
                    }
                }
            }
        }

        int fill(int x, int y, int z) {
            if (y <= LAVA_ZONE_MAX_Y) return Block.LAVA;
            if (y > MAX_AQUIFER_Y + 1) return Block.AIR;
            int first = Integer.MAX_VALUE, second = Integer.MAX_VALUE;
            Cell a = null, b = null;
            int start = ((y >> 4) + 4)*9;
            for (int i = start; i < start+27; i++) {
                Cell cell = cells[i];
                int dx = x-cell.x, dy = y-cell.y, dz = z-cell.z;
                int dist = dx*dx + dy*dy + dz*dz;
                if (dist < first) {
                    second = first; b = a; first = dist; a = cell;
                } else if (dist < second) {
                    second = dist; b = cell;
                }
            }
            int near = y <= a.level ? a.fluid : Block.AIR;
            int other = y <= b.level ? b.fluid : Block.AIR;
            if (near != other && Math.sqrt(second)-Math.sqrt(first) < 1.6 + .6*aqBarrierNN.sample(x,y,z))
                return y < 0 ? Block.DEEPSLATE : Block.STONE;
            if (y == LAVA_ZONE_MAX_Y+1 && near == Block.WATER) return Block.DEEPSLATE;
            return near;
        }
    }

    // Aquifer water must not veto the next voxel in the same lake.
    // Only check existing surface water above the highest local aquifer (Y=46).
    private static boolean hasAdjacentWater(Chunk c, int lx, int y, int lz) {
        if (c.get(lx, y, lz) == Block.WATER) return true;
        if (y + 1 < Chunk.MAX_Y && c.get(lx, y + 1, lz) == Block.WATER) return true;
        if (lx > 0 && c.get(lx - 1, y, lz) == Block.WATER) return true;
        if (lx < 15 && c.get(lx + 1, y, lz) == Block.WATER) return true;
        if (lz > 0 && c.get(lx, y, lz - 1) == Block.WATER) return true;
        return lz < 15 && c.get(lx, y, lz + 1) == Block.WATER;
    }

    private void carveEllipsoid(Chunk c, int[][] heights, double[][] erGrid, Aquifers aquifers,
                                double cx, double cy, double cz, double rH, double rV, boolean allowOpening) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        if (cx + rH < bx0 || cx - rH > bx0 + 16 || cz + rH < bz0 || cz - rH > bz0 + 16) return;
        int x0 = Math.max(0, (int) Math.floor(cx - rH) - bx0);
        int x1 = Math.min(15, (int) Math.ceil(cx + rH) - bx0);
        int z0 = Math.max(0, (int) Math.floor(cz - rH) - bz0);
        int z1 = Math.min(15, (int) Math.ceil(cz + rH) - bz0);
        int y0 = Math.max(Chunk.MIN_Y + 5, (int) Math.floor(cy - rV));
        int y1 = Math.min(Chunk.MAX_Y - 2, (int) Math.ceil(cy + rV));
        double invRH2 = 1.0 / (rH * rH), invRV2 = 1.0 / (rV * rV);
        for (int lz = z0; lz <= z1; lz++) {
            double dz = (bz0 + lz + 0.5) - cz;
            double dzN = dz * dz * invRH2;
            if (dzN >= 1.0) continue;
            for (int lx = x0; lx <= x1; lx++) {
                double dx = (bx0 + lx + 0.5) - cx;
                double dH = dx * dx * invRH2 + dzN;
                if (dH >= 1.0) continue;
                int h = heights[lx][lz];
                boolean hillOpen = allowOpening && h > SEA_LEVEL + 14 && erGrid[lx][lz] < -0.05;
                int topY = Math.min(y1, (h <= SEA_LEVEL + 2) ? (h - 7) : (hillOpen ? h : h - 8));
                for (int y = y0; y <= topY; y++) {
                    double dy = (y + 0.5) - cy;
                    if (dH + dy * dy * invRV2 >= 1.0) continue;
                    int cur = c.get(lx, y, lz);
                    if (cur == Block.AIR || cur == Block.BEDROCK || cur == Block.WATER || cur == Block.LAVA) continue;
                    if (y > MAX_AQUIFER_Y && hasAdjacentWater(c, lx, y, lz)) continue;
                    c.set(lx, y, lz, aquifers.fill(bx0+lx,y,bz0+lz));
                }
            }
        }
    }

    private void runCaveCarver(Chunk c, int[][] heights, double[][] erGrid, Aquifers aquifers) {
        for (int ocz = c.cz - 7; ocz <= c.cz + 7; ocz++) {
            for (int ocx = c.cx - 7; ocx <= c.cx + 7; ocx++) {
                XoroshiroRandom r = rootRng.forkPos(ocx, 0x434156, ocz);
                if (r.nextInt(7) != 0) continue; // 1/7 CaveCarver per origin chunk (Y in [-53..80])
                boolean allowOpen = (r.nextInt(4) == 0);
                int branches = 1 + r.nextInt(3);
                double sx = (ocx << 4) + r.nextInt(16), sy = -53 + r.nextInt(134), sz = (ocz << 4) + r.nextInt(16);
                if (r.nextInt(4) == 0) {
                    float roomR = 4.2f + r.nextFloat() * 3.8f;
                    carveEllipsoid(c, heights, erGrid, aquifers, sx, sy, sz, roomR, roomR * 0.65, allowOpen);
                }
                for (int b = 0; b < branches; b++) {
                    double px = sx, py = sy, pz = sz;
                    float yaw = r.nextFloat() * (float) (Math.PI * 2.0);
                    float pitch = (r.nextFloat() - 0.5f) * 0.65f;
                    float baseR = 1.6f + r.nextFloat() * 2.1f;
                    int steps = 40 + r.nextInt(41);
                    float yOff = 0, pOff = 0;
                    for (int s = 0; s < steps; s++) {
                        double rad = baseR + Math.sin(s * Math.PI / steps) * 1.4;
                        carveEllipsoid(c, heights, erGrid, aquifers, px, py, pz, rad, rad * 0.85, allowOpen);
                        double cp = Math.cos(pitch);
                        px += Math.cos(yaw) * cp * 1.3;
                        py += Math.sin(pitch) * 1.1;
                        pz += Math.sin(yaw) * cp * 1.3;
                        pitch = (pitch * 0.82f) + pOff * 0.1f;
                        yaw += yOff * 0.12f;
                        pOff = pOff * 0.85f + (r.nextFloat() - r.nextFloat()) * r.nextFloat() * 1.8f;
                        yOff = yOff * 0.85f + (r.nextFloat() - r.nextFloat()) * r.nextFloat() * 3.2f;
                    }
                }
            }
        }
    }

    private void runCanyonCarver(Chunk c, int[][] heights, Aquifers aquifers) {
        
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        for (int ocz = c.cz - 11; ocz <= c.cz + 11; ocz++) {
            for (int ocx = c.cx - 11; ocx <= c.cx + 11; ocx++) {
                XoroshiroRandom r = rootRng.forkPos(ocx, 0x524156, ocz);
                if (r.nextInt(65) != 0) continue;
                double px = (ocx << 4) + r.nextInt(16), py = 10 + r.nextInt(58), pz = (ocz << 4) + r.nextInt(16);
                float yaw = r.nextFloat() * (float) (Math.PI * 2.0), pitch = (r.nextFloat() - 0.5f) * 0.25f;
                // Use a separate roll so ordinary canyon paths remain stable.
                boolean giant = Math.floorMod(Noise.hash2(seed ^ 0x7ca1L, ocx, ocz), 10) == 0;
                if (giant) py = 8 + r.nextInt(24);
                int len = giant ? 102 + r.nextInt(17) : 80 + r.nextInt(41);
                float maxW = 1.6f + r.nextFloat() * 1.6f;
                if (giant) maxW = 8 + 4*r.nextFloat();
                double aspect = giant ? 3.4 + r.nextDouble()*.6 : 2.1 + r.nextDouble()*2.2;
                float yOff = 0, pOff = 0;
                for (int s = 0; s < len; s++) {
                    double rH = 0.6 + Math.sin(s * Math.PI / len) * (maxW + 1.0), rV = rH * aspect;
                    if (px + rH * 1.4 >= bx0 && px - rH * 1.4 <= bx0 + 16 && pz + rH * 1.4 >= bz0 && pz - rH * 1.4 <= bz0 + 16) {
                        int x0 = Math.max(0, (int) Math.floor(px - rH * 1.4) - bx0);
                        int x1 = Math.min(15, (int) Math.ceil(px + rH * 1.4) - bx0);
                        int z0 = Math.max(0, (int) Math.floor(pz - rH * 1.4) - bz0);
                        int z1 = Math.min(15, (int) Math.ceil(pz + rH * 1.4) - bz0);
                        int y0 = Math.max(Chunk.MIN_Y + 5, (int) Math.floor(py - rV));
                        int y1 = Math.min(Chunk.MAX_Y - 2, (int) Math.ceil(py + rV));
                        for (int lz = z0; lz <= z1; lz++) {
                            double dz = (bz0 + lz + 0.5) - pz;
                            for (int lx = x0; lx <= x1; lx++) {
                                double dx = (bx0 + lx + 0.5) - px, distH2 = dx * dx + dz * dz;
                                int h = heights[lx][lz];
                                int topY = Math.min(y1, (h <= SEA_LEVEL + 3) ? (h - 7) : h);
                                for (int y = y0; y <= topY; y++) {
                                    double dy = y + 0.5 - py;
                                    double wallR = rH * (1 + .38 * caveNoiseA.noise3((bx0+lx)*.09, y*.15, (bz0+lz)*.09));
                                    if (distH2 / (wallR * wallR) + (dy * dy) / (rV * rV) >= 1.0) continue;
                                    int cur = c.get(lx, y, lz);
                                    if (cur == Block.AIR || cur == Block.BEDROCK || cur == Block.WATER || cur == Block.LAVA) continue;
                                    if (y > MAX_AQUIFER_Y && hasAdjacentWater(c, lx, y, lz)) continue;
                                    c.set(lx, y, lz, aquifers.fill(bx0+lx,y,bz0+lz));
                                }
                            }
                        }
                    }
                    double cp = Math.cos(pitch);
                    px += Math.cos(yaw) * cp * 1.4;
                    py += Math.sin(pitch) * 0.5;
                    pz += Math.sin(yaw) * cp * 1.4;
                    pitch = (pitch * 0.7f) + pOff * 0.05f;
                    yaw += yOff * (giant ? 0.022f : 0.08f);
                    pOff = pOff * 0.7f + (r.nextFloat() - r.nextFloat()) * 1.2f;
                    yOff = yOff * 0.85f + (r.nextFloat() - r.nextFloat()) * 1.8f;
                }
            }
        }
    }

    private static boolean nearWater(Chunk c, int x, int y, int z) {
        if (x > 0 && c.get(x - 1, y, z) == Block.WATER) return true;
        if (x < 15 && c.get(x + 1, y, z) == Block.WATER) return true;
        if (z > 0 && c.get(x, y, z - 1) == Block.WATER) return true;
        if (z < 15 && c.get(x, y, z + 1) == Block.WATER) return true;
        return false;
    }

    private static boolean noSolidAdj(Chunk c, int x, int y, int z) {
        return !Block.solid[c.get(x - 1, y, z)] && !Block.solid[c.get(x + 1, y, z)]
                && !Block.solid[c.get(x, y, z - 1)] && !Block.solid[c.get(x, y, z + 1)];
    }

    private static int uniformY(Random r, int minY, int maxY) {
        return (maxY <= minY) ? minY : (minY + r.nextInt(maxY - minY + 1));
    }

    private static int triangleY(Random r, int minY, int maxY, int peakY) {
        if (maxY <= minY) return minY;
        double a = minY, b = maxY, c = Math.max(a, Math.min(b, peakY));
        double fc = (c - a) / (b - a), u = r.nextDouble();
        double val = (u < fc) ? (a + Math.sqrt(u * (b - a) * (c - a))) : (b - Math.sqrt((1.0 - u) * (b - a) * (b - c)));
        return Math.max(minY, Math.min(maxY, (int) Math.round(val)));
    }

    private static boolean isAirExposed(Chunk c, int x, int y, int z) {
        if (x > 0 && c.get(x - 1, y, z) == Block.AIR) return true;
        if (x < 15 && c.get(x + 1, y, z) == Block.AIR) return true;
        if (z > 0 && c.get(x, y, z - 1) == Block.AIR) return true;
        if (z < 15 && c.get(x, y, z + 1) == Block.AIR) return true;
        if (y > Chunk.MIN_Y && c.get(x, y - 1, z) == Block.AIR) return true;
        if (y < Chunk.MAX_Y - 1 && c.get(x, y + 1, z) == Block.AIR) return true;
        return false;
    }

    private void orePocket(Chunk c, Random rand, int block, int veins, int size, int minY, int maxY) {
        for (int v = 0; v < veins; v++) {
            int x = rand.nextInt(16), y = uniformY(rand, minY, maxY), z = rand.nextInt(16);
            for (int k = 0; k < size; k++) {
                if (x >= 0 && x < 16 && z >= 0 && z < 16 && y > Chunk.MIN_Y && y < Chunk.MAX_Y - 1) {
                    int cur = c.get(x, y, z);
                    if (cur == Block.STONE || cur == Block.DEEPSLATE) c.set(x, y, z, block);
                }
                int dir = rand.nextInt(6);
                if (dir == 0) x++; else if (dir == 1) x--;
                else if (dir == 2) y++; else if (dir == 3) y--;
                else if (dir == 4) z++; else z--;
            }
        }
    }

    private static boolean matchesBiomeFilter(int biome, int filter) {
        if (filter < 0) return true;
        if (filter == BIOME_MOUNTAINS) {
            return biome == BIOME_MOUNTAINS || biome == BIOME_JAGGED_PEAKS || biome == BIOME_FROZEN_PEAKS
                    || biome == BIOME_STONY_PEAKS || biome == BIOME_WINDSWEPT_HILLS
                    || biome == BIOME_GROVE || biome == BIOME_SNOWY_SLOPES;
        }
        if (filter == BIOME_BADLANDS) {
            return biome == BIOME_BADLANDS || biome == BIOME_ERODED_BADLANDS || biome == BIOME_WOODED_BADLANDS;
        }
        return biome == filter;
    }

    private static boolean isBadlandsTerracotta(int cur) {
        return cur == Block.TERRACOTTA || cur == Block.ORANGE_TERRACOTTA || cur == Block.YELLOW_TERRACOTTA
                || cur == Block.RED_TERRACOTTA || cur == Block.BROWN_TERRACOTTA
                || cur == Block.WHITE_TERRACOTTA || cur == Block.LIGHT_GRAY_TERRACOTTA;
    }

    private void placeOre(Chunk c, Random rand, int stoneOre, int deepOre, int attempts, int baseSize,
                          int minY, int maxY, int peakY, boolean triangle, float airDiscard,
                          int biomeFilter, boolean dripstoneBoost) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        for (int a = 0; a < attempts; a++) {
            int x = rand.nextInt(16), z = rand.nextInt(16);
            if (!matchesBiomeFilter(c.getBiome(x, z), biomeFilter)) continue;
            int y = triangle ? triangleY(rand, minY, maxY, peakY) : uniformY(rand, minY, maxY);
            if (y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) continue;
            int size = baseSize;
            if (dripstoneBoost && y < 48 && dripstoneNoise.noise3((bx0 + x) * 0.024, y * 0.032, (bz0 + z) * 0.024) > 0.35) {
                size = baseSize * 2;
            }
            if (size == 1) {
                if (airDiscard >= 1.0f && (x == 0 || x == 15 || z == 0 || z == 15)) continue;
                int cur = c.get(x, y, z);
                if (!Block.isNaturalStone(cur)) continue;
                if (airDiscard > 0f && isAirExposed(c, x, y, z) && (airDiscard >= 1.0f || rand.nextFloat() < airDiscard)) continue;
                c.set(x, y, z, (y < 0 || cur == Block.DEEPSLATE) ? deepOre : stoneOre);
                continue;
            }
            int px = x, py = y, pz = z;
            for (int k = 0; k < size; k++) {
                if (px >= 0 && px < 16 && pz >= 0 && pz < 16 && py > Chunk.MIN_Y && py < Chunk.MAX_Y - 1) {
                    if (airDiscard < 1.0f || (px > 0 && px < 15 && pz > 0 && pz < 15)) {
                        int cur = c.get(px, py, pz);
                        if (Block.isNaturalStone(cur) || (biomeFilter == BIOME_BADLANDS && isBadlandsTerracotta(cur))) {
                            if (airDiscard <= 0f || !isAirExposed(c, px, py, pz) || (airDiscard < 1.0f && rand.nextFloat() >= airDiscard)) {
                                c.set(px, py, pz, (py < 0 || cur == Block.DEEPSLATE) ? deepOre : stoneOre);
                            }
                        }
                    }
                }
                int dir = rand.nextInt(6);
                if (dir == 0) px++; else if (dir == 1) px--;
                else if (dir == 2) py++; else if (dir == 3) py--;
                else if (dir == 4) pz++; else pz--;
            }
        }
    }

    private void placeNetherOre(Chunk c, Random rand, int ore, int baseAttempts, int basaltAttempts,
                                int size, int minY, int maxY, int peakY, boolean triangle, float airDiscard) {
        int maxAtt = Math.max(baseAttempts, basaltAttempts);
        for (int a = 0; a < maxAtt; a++) {
            int px = rand.nextInt(16), pz = rand.nextInt(16);
            if (a >= baseAttempts && c.getBiome(px, pz) != BIOME_BASALT_DELTAS) continue;
            int py = triangle ? triangleY(rand, minY, maxY, peakY) : uniformY(rand, minY, maxY);
            for (int k = 0; k < size; k++) {
                if (px >= 0 && px < 16 && pz >= 0 && pz < 16 && py > 4 && py < NETHER_HEIGHT - 5) {
                    if (airDiscard < 1.0f || (px > 0 && px < 15 && pz > 0 && pz < 15)) {
                        int host = c.get(px, py, pz);
                        if (host == Block.NETHERRACK || host == Block.BASALT || host == Block.BLACKSTONE) {
                            if (airDiscard <= 0f || !isAirExposed(c, px, py, pz) || (airDiscard < 1.0f && rand.nextFloat() >= airDiscard)) {
                                c.set(px, py, pz, ore);
                            }
                        }
                    }
                }
                int dir = rand.nextInt(6);
                if (dir == 0) px++; else if (dir == 1) px--;
                else if (dir == 2) py++; else if (dir == 3) py--;
                else if (dir == 4) pz++; else pz--;
            }
        }
    }

    public static void placeOakOrBirch(Chunk c, int x, int y, int z, Random rand, boolean birch) {
        int log = birch ? Block.BIRCH_LOG : Block.OAK_LOG;
        int leaf = birch ? Block.BIRCH_LEAVES : Block.OAK_LEAVES;
        int h = (birch ? 5 : 4) + rand.nextInt(3);
        if (y + h + 2 >= Chunk.MAX_Y) return;
        for (int dy = h - 3; dy <= h; dy++) {
            int rad = (dy == h) ? 1 : (dy == h - 1 ? 1 : 2);
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && (dy == h || rand.nextBoolean())) continue;
                    int lx = x + dx, ly = y + dy, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && c.get(lx, ly, lz) == Block.AIR) {
                        c.set(lx, ly, lz, leaf);
                    }
                }
            }
        }
        for (int dy = 0; dy < h; dy++) c.set(x, y + dy, z, log);
        if (y > Chunk.MIN_Y) c.set(x, y - 1, z, Block.DIRT);
    }

    public static void placeSpruce(Chunk c, int x, int y, int z, Random rand) {
        int h = 6 + rand.nextInt(4);
        if (y + h + 2 >= Chunk.MAX_Y) return;
        for (int dy = 2; dy <= h + 1; dy++) {
            int rad = (dy == h + 1) ? 0 : (dy == h ? 1 : ((dy % 2 == 0) ? 2 : 1));
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (rad == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    int lx = x + dx, ly = y + dy, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && c.get(lx, ly, lz) == Block.AIR) {
                        c.set(lx, ly, lz, Block.SPRUCE_LEAVES);
                    }
                }
            }
        }
        for (int dy = 0; dy < h; dy++) c.set(x, y + dy, z, Block.SPRUCE_LOG);
        if (y > Chunk.MIN_Y) c.set(x, y - 1, z, Block.DIRT);
    }

    private static void placeDarkOak(Chunk c, int x, int y, int z, Random rand) {
        if (x >= 13 || z >= 13) return;
        int h = 5 + rand.nextInt(3);
        if (y + h + 3 >= Chunk.MAX_Y) return;
        for (int dy = h - 2; dy <= h + 1; dy++) {
            int r = (dy == h + 1) ? 2 : 3;
            for (int dz = -r + 1; dz <= r; dz++) {
                for (int dx = -r + 1; dx <= r; dx++) {
                    if (dy == h + 1 && (Math.abs(dx) == r || Math.abs(dz) == r) && rand.nextBoolean()) continue;
                    int lx = x + dx, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && c.get(lx, y + dy, lz) == Block.AIR) {
                        c.set(lx, y + dy, lz, Block.DARK_OAK_LEAVES);
                    }
                }
            }
        }
        for (int dy = 0; dy < h; dy++) {
            c.set(x, y + dy, z, Block.DARK_OAK_LOG);
            c.set(x + 1, y + dy, z, Block.DARK_OAK_LOG);
            c.set(x, y + dy, z + 1, Block.DARK_OAK_LOG);
            c.set(x + 1, y + dy, z + 1, Block.DARK_OAK_LOG);
        }
    }

    private static void placeJungleTree(Chunk c, int x, int y, int z, Random rand) {
        int h = 8 + rand.nextInt(6);
        if (y + h + 3 >= Chunk.MAX_Y) return;
        for (int dy = h - 3; dy <= h + 1; dy++) {
            int rad = (dy == h + 1) ? 1 : (dy >= h - 1 ? 2 : 3);
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (dx * dx + dz * dz > rad * rad + 1) continue;
                    int lx = x + dx, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && c.get(lx, y + dy, lz) == Block.AIR) {
                        c.set(lx, y + dy, lz, Block.JUNGLE_LEAVES);
                    }
                }
            }
        }
        for (int dy = 0; dy < h; dy++) c.set(x, y + dy, z, Block.JUNGLE_LOG);
    }

    private static void placeAcaciaTree(Chunk c, int x, int y, int z, Random rand) {
        int h = 5 + rand.nextInt(3);
        if (y + h + 3 >= Chunk.MAX_Y) return;
        int sx = rand.nextBoolean() ? 1 : -1;
        int cx = x, cy = y;
        for (int dy = 0; dy < h; dy++) {
            if (dy >= 2 && dy < h - 1 && cx + sx >= 2 && cx + sx < 14) cx += sx;
            c.set(cx, cy + dy, z, Block.ACACIA_LOG);
        }
        int top = cy + h - 1;
        for (int dz = -3; dz <= 3; dz++) {
            for (int dx = -3; dx <= 3; dx++) {
                if (dx * dx + dz * dz <= 9) {
                    int lx = cx + dx, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && c.get(lx, top, lz) == Block.AIR) {
                        c.set(lx, top, lz, Block.ACACIA_LEAVES);
                    }
                }
                if (dx * dx + dz * dz <= 4) {
                    int lx = cx + dx, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && c.get(lx, top + 1, lz) == Block.AIR) {
                        c.set(lx, top + 1, lz, Block.ACACIA_LEAVES);
                    }
                }
            }
        }
    }

    private static void placeCherryTree(Chunk c, int x, int y, int z, Random rand) {
        int h = 5 + rand.nextInt(3);
        if (y + h + 4 >= Chunk.MAX_Y) return;
        for (int dy = 0; dy < h; dy++) c.set(x, y + dy, z, Block.CHERRY_LOG);
        int bx = Math.max(2, Math.min(13, x + (rand.nextBoolean() ? 2 : -2)));
        c.set((x + bx) / 2, y + h - 1, z, Block.CHERRY_LOG);
        c.set(bx, y + h, z, Block.CHERRY_LOG);
        for (int dy = h - 1; dy <= h + 2; dy++) {
            int r = (dy == h + 2) ? 2 : 3;
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (dx * dx + dz * dz > r * r + 1) continue;
                    int lx = bx + dx, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && c.get(lx, y + dy, lz) == Block.AIR) {
                        c.set(lx, y + dy, lz, Block.CHERRY_LEAVES);
                    }
                }
            }
        }
    }

    private static void placeMangroveTree(Chunk c, int x, int y, int z, Random rand) {
        int h = 6 + rand.nextInt(3);
        if (y + h + 3 >= Chunk.MAX_Y) return;
        c.set(x - 1, y, z, Block.MANGROVE_LOG);
        c.set(x + 1, y, z, Block.MANGROVE_LOG);
        c.set(x, y, z - 1, Block.MANGROVE_LOG);
        c.set(x, y, z + 1, Block.MANGROVE_LOG);
        for (int dy = 1; dy < h; dy++) c.set(x, y + dy, z, Block.MANGROVE_LOG);
        for (int dy = h - 2; dy <= h + 1; dy++) {
            int rad = (dy == h + 1) ? 1 : 2;
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2 && rand.nextBoolean()) continue;
                    int lx = x + dx, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && c.get(lx, y + dy, lz) == Block.AIR) {
                        c.set(lx, y + dy, lz, Block.MANGROVE_LEAVES);
                    }
                }
            }
        }
    }

    private static void placeGiantMushroom(Chunk c, int x, int y, int z, Random rand) {
        boolean red = rand.nextBoolean();
        int h = 4 + rand.nextInt(3);
        if (y + h + 3 >= Chunk.MAX_Y) return;
        for (int dy = 0; dy < h; dy++) c.set(x, y + dy, z, Block.MUSHROOM_STEM);
        int cap = red ? Block.RED_MUSHROOM_BLOCK : Block.BROWN_MUSHROOM_BLOCK;
        if (red) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    int lx = x + dx, lz = z + dz;
                    if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) continue;
                    boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                    if (corner) continue;
                    if (edge) {
                        c.set(lx, y + h - 2, lz, cap);
                        c.set(lx, y + h - 1, lz, cap);
                    } else {
                        c.set(lx, y + h, lz, cap);
                    }
                }
            }
        } else {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    int lx = x + dx, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16) c.set(lx, y + h, lz, cap);
                }
            }
        }
    }

    private static void placeIceSpike(Chunk c, int x, int y, int z, Random rand) {
        int h = 7 + rand.nextInt(12);
        if (y + h + 2 >= Chunk.MAX_Y) return;
        for (int dy = 0; dy < h; dy++) {
            int rad = (dy < h / 3) ? 1 : 0;
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    int lx = x + dx, lz = z + dz;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16) {
                        c.set(lx, y + dy, lz, (dy == h - 1 || rand.nextInt(5) == 0) ? Block.BLUE_ICE : Block.PACKED_ICE);
                    }
                }
            }
        }
    }

    public static void growTreeInWorld(World w, int wx, int wy, int wz, Random rand) {
        int h = 4 + rand.nextInt(3);
        if (wy + h + 2 >= Chunk.MAX_Y) return;
        w.setBlock(wx, wy, wz, Block.AIR, 0);
        for (int dy = h - 3; dy <= h; dy++) {
            int rad = (dy == h) ? 1 : (dy == h - 1 ? 1 : 2);
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && (dy == h || rand.nextBoolean())) continue;
                    if (w.getBlock(wx + dx, wy + dy, wz + dz) == Block.AIR) {
                        w.setBlock(wx + dx, wy + dy, wz + dz, Block.OAK_LEAVES, 0);
                    }
                }
            }
        }
        for (int dy = 0; dy < h; dy++) w.setBlock(wx, wy + dy, wz, Block.OAK_LOG, 0);
    }
}
