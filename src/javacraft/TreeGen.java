package javacraft;

import java.util.Random;

/**
 * WorldGen Part 2: Cross-chunk-safe trees (evaluated across 3x3 neighbor cells so no canopy/trunk
 * ever clips at chunk borders), bee nests, 2-block tall grass/ferns/flowers/sweet berries/melons/
 * kelp/seagrass, cave dripstone/lush azalea+cave_vines/deep dark sculk/glow lichen, and wall springs.
 */
public final class TreeGen {
    private TreeGen() {}

    private static void setIfIn(Chunk c, int wx, int y, int wz, int id, int meta) {
        if (y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) return;
        int lx = wx - (c.cx << 4);
        int lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        c.set(lx, y, lz, id);
        if (meta != 0) c.setMeta(lx, y, lz, meta);
    }

    private static boolean setVineIfAir(Chunk c, int wx, int y, int wz, int meta) {
        if (y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) return false;
        int lx = wx - (c.cx << 4);
        int lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return true;
        if (c.get(lx, y, lz) != Block.AIR) return false;
        c.set(lx, y, lz, Block.VINE);
        if (meta != 0) c.setMeta(lx, y, lz, meta);
        return true;
    }

    private static void setLeafIfReplaceable(Chunk c, int wx, int y, int wz, int leafId) {
        if (y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) return;
        int lx = wx - (c.cx << 4);
        int lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        int cur = c.get(lx, y, lz);
        if (cur == Block.AIR || cur == Block.SHORT_GRASS || cur == Block.FERN || cur == Block.TALL_GRASS
                || cur == Block.VINE || cur == Block.PINK_PETALS || cur == Block.SNOW_BLOCK) {
            c.set(lx, y, lz, leafId);
        }
    }

    private static void setLogIfOpen(Chunk c, int wx, int y, int wz, int logId) {
        if (y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) return;
        int lx = wx - (c.cx << 4);
        int lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        int cur = c.get(lx, y, lz);
        if (cur == Block.AIR || Block.isLeaves(cur) || cur == Block.SHORT_GRASS || cur == Block.FERN
                || cur == Block.WATER || cur == Block.VINE || cur == Block.SNOW_BLOCK || cur == Block.SNOW_LAYER) {
            c.set(lx, y, lz, logId);
        }
    }

    private static void groundTrunkRoot(Chunk c, int wx, int startY, int wz, int logId) {
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        for (int dy = 1; dy <= 6; dy++) {
            int yy = startY - dy;
            if (yy <= Chunk.MIN_Y + 1) break;
            int cur = c.get(lx, yy, lz);
            if (cur == Block.AIR || cur == Block.WATER || Block.isLeaves(cur)
                    || cur == Block.SHORT_GRASS || cur == Block.FERN || cur == Block.TALL_GRASS
                    || cur == Block.SNOW_LAYER || cur == Block.VINE || cur == Block.PINK_PETALS) {
                c.set(lx, yy, lz, logId);
            } else {
                break;
            }
        }
    }

    private static float featureProbability(int biome) {
        switch (biome) {
            case WorldGen.BIOME_DARK_FOREST: return 0.044f;
            case WorldGen.BIOME_JUNGLE: return 0.046f;
            case WorldGen.BIOME_BAMBOO_JUNGLE: return 0.036f;
            case WorldGen.BIOME_SPARSE_JUNGLE: return 0.015f;
            case WorldGen.BIOME_FOREST:
            case WorldGen.BIOME_FLOWER_FOREST: return 0.030f;
            case WorldGen.BIOME_TAIGA:
            case WorldGen.BIOME_SNOWY_TAIGA: return 0.028f;
            case WorldGen.BIOME_GROVE: return 0.024f;
            case WorldGen.BIOME_OLD_GROWTH_TAIGA: return 0.032f;
            case WorldGen.BIOME_BIRCH: return 0.026f;
            case WorldGen.BIOME_CHERRY_GROVE: return 0.022f;
            case WorldGen.BIOME_SWAMP: return 0.018f;
            case WorldGen.BIOME_MANGROVE_SWAMP: return 0.018f;
            case WorldGen.BIOME_MUSHROOM_FIELDS: return 0.020f;
            case WorldGen.BIOME_ICE_SPIKES: return 0.018f;
            case WorldGen.BIOME_SAVANNA:
            case WorldGen.BIOME_WINDSWEPT_SAVANNA:
            case WorldGen.BIOME_WOODED_BADLANDS: return 0.0065f;
            case WorldGen.BIOME_MOUNTAINS:
            case WorldGen.BIOME_WINDSWEPT_HILLS: return 0.0045f;
            case WorldGen.BIOME_SNOWY_PLAINS: return 0.004f;
            case WorldGen.BIOME_MEADOW: return 0.0020f;
            case WorldGen.BIOME_PLAINS: return 0.0018f;
            default: return 0f;
        }
    }

    public static void decorateChunk(WorldGen gen, Chunk c, int[][] heights) {
        long seed = gen.seed();
        int bx0 = c.cx << 4, bz0 = c.cz << 4;

        // 1. Cross-chunk-safe Trees, Giant Mushrooms, Ice Spikes & Jungle Bushes (3x3 jittered cells, 100% deterministic across all 9 chunks)
        int minCellX = Math.floorDiv((c.cx - 1) << 4, 3);
        int maxCellX = Math.floorDiv(((c.cx + 1) << 4) + 15, 3);
        int minCellZ = Math.floorDiv((c.cz - 1) << 4, 3);
        int maxCellZ = Math.floorDiv(((c.cz + 1) << 4) + 15, 3);
        int curMinX = (c.cx << 4) - 6, curMaxX = (c.cx << 4) + 21;
        int curMinZ = (c.cz << 4) - 6, curMaxZ = (c.cz << 4) + 21;
        for (int cz = minCellZ; cz <= maxCellZ; cz++) {
            for (int cx = minCellX; cx <= maxCellX; cx++) {
                long h = Noise.hash2(seed ^ 0x77EE6E91A5L, cx, cz);
                int wx = cx * 3 + (int) Math.floorMod(h, 3);
                int wz = cz * 3 + (int) Math.floorMod(h >>> 4, 3);
                if (wx < curMinX || wx > curMaxX || wz < curMinZ || wz > curMaxZ) continue;
                float roll = ((h >>> 16) & 0xFFFF) / 65536.0f;
                if (roll >= 0.45f) continue;

                int biome = gen.biomeAt(wx, wz);
                float prob = Math.min(0.45f, featureProbability(biome) * 6.5f);
                // Shared world coordinates keep the treeline continuous across chunk borders.
                if (biome == WorldGen.BIOME_SNOWY_SLOPES || biome == WorldGen.BIOME_FROZEN_RIVER
                        || biome == WorldGen.BIOME_SNOWY_TAIGA || biome == WorldGen.BIOME_GROVE) {
                    double patch = gen.sprucePatches.noise3(wx*.024, .67, wz*.024);
                    if (biome == WorldGen.BIOME_SNOWY_SLOPES)
                        prob = (float) (.006 + .21 * Math.max(0, patch + .05));
                    else if (biome == WorldGen.BIOME_FROZEN_RIVER)
                        prob = (float) (.012 + .18 * Math.max(0, patch));
                    else prob *= (float) Math.min(1.25, Math.max(.15, .78 + patch * 1.65));
                }
                if (roll >= prob) continue;

                int wy = gen.treeSurfaceY(wx, wz);
                if (biome == WorldGen.BIOME_SNOWY_SLOPES && wy > 114 + 12 * gen.sprucePatches.noise3(wx*.015, .24, wz*.015)) continue;
                if (!gen.isTreeGroundSolid(wx, wy, wz, biome)) continue;

                Random tr = new Random(h ^ 0x9E3779B97F4A7C15L);
                placeBiomeTreeOrFeature(gen, c, wx, wy, wz, biome, tr);
            }
        }

        // 2. Surface & Aquatic Vegetation (1x1 or vertical columns within chunk)
        Random rand = new Random(Noise.hash2(seed ^ 0xF10FE747L, c.cx, c.cz));
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int y = heights[x][z];
                int biome = c.getBiome(x, z);
                int wx = bx0 + x, wz = bz0 + z;

                // Swamp / Mangrove surface Lily Pads
                if ((biome == WorldGen.BIOME_SWAMP || biome == WorldGen.BIOME_MANGROVE_SWAMP)
                        && y < WorldGen.SEA_LEVEL
                        && c.get(x, WorldGen.SEA_LEVEL, z) == Block.WATER
                        && c.get(x, WorldGen.SEA_LEVEL + 1, z) == Block.AIR
                        && rand.nextFloat() < 0.065f) {
                    c.set(x, WorldGen.SEA_LEVEL + 1, z, Block.LILY_PAD);
                    continue;
                }

                // Underwater Ocean / Deep Ocean / River Seagrass & Kelp
                boolean isOceanOrRiver = (biome == WorldGen.BIOME_OCEAN || biome == WorldGen.BIOME_DEEP_OCEAN || biome == WorldGen.BIOME_RIVER
                        || biome == WorldGen.BIOME_COLD_OCEAN || biome == WorldGen.BIOME_DEEP_COLD_OCEAN
                        || biome == WorldGen.BIOME_LUKEWARM_OCEAN || biome == WorldGen.BIOME_DEEP_LUKEWARM_OCEAN
                        || biome == WorldGen.BIOME_WARM_OCEAN || biome == WorldGen.BIOME_FROZEN_OCEAN
                        || biome == WorldGen.BIOME_DEEP_FROZEN_OCEAN || biome == WorldGen.BIOME_FROZEN_RIVER);
                if (isOceanOrRiver && y < WorldGen.SEA_LEVEL - 1) {
                    int abv = c.get(x, y + 1, z);
                    if (abv == Block.WATER && Block.solid[c.get(x, y, z)]) {
                        float r = rand.nextFloat();
                        if (biome != WorldGen.BIOME_RIVER && biome != WorldGen.BIOME_FROZEN_RIVER && y < WorldGen.SEA_LEVEL - 5 && r < 0.09f) {
                            int maxKelp = Math.min(8 + rand.nextInt(7), WorldGen.SEA_LEVEL - y - 1);
                            for (int k = 1; k <= maxKelp; k++) {
                                if (c.get(x, y + k, z) == Block.WATER) c.set(x, y + k, z, Block.KELP);
                                else break;
                            }
                        } else if (r < 0.24f) {
                            c.set(x, y + 1, z, Block.SEAGRASS);
                        }
                    }
                    continue;
                }

                if (y <= WorldGen.SEA_LEVEL || y >= Chunk.MAX_Y - 5) continue;
                int surfAbv = c.get(x, y + 1, z);
                if (surfAbv != Block.AIR && surfAbv != Block.SNOW_LAYER) continue;
                int top = c.get(x, y, z);

                if (top == Block.GRASS || top == Block.PODZOL || top == Block.COARSE_DIRT || top == Block.SNOWY_GRASS) {
                    float r = rand.nextFloat();
                    if (biome == WorldGen.BIOME_CHERRY_GROVE && r < 0.26f) {
                        c.set(x, y + 1, z, Block.PINK_PETALS);
                        continue;
                    }
                    if ((biome == WorldGen.BIOME_TAIGA || biome == WorldGen.BIOME_SNOWY_TAIGA || biome == WorldGen.BIOME_OLD_GROWTH_TAIGA) && r < 0.020f) {
                        c.set(x, y + 1, z, Block.SWEET_BERRY_BUSH);
                        c.setMeta(x, y + 1, z, 2 + rand.nextInt(2));
                        continue;
                    }
                    float grassP = (biome == WorldGen.BIOME_PLAINS || biome == WorldGen.BIOME_SAVANNA || biome == WorldGen.BIOME_WINDSWEPT_SAVANNA || biome == WorldGen.BIOME_JUNGLE || biome == WorldGen.BIOME_SPARSE_JUNGLE) ? 0.21f
                            : (biome == WorldGen.BIOME_MEADOW || biome == WorldGen.BIOME_FLOWER_FOREST ? 0.16f : 0.09f);
                    if (surfAbv == Block.SNOW_LAYER && top == Block.SNOWY_GRASS) continue;
                    if (r < grassP) {
                        if (rand.nextFloat() < 0.22f && y + 2 < Chunk.MAX_Y && c.get(x, y + 2, z) == Block.AIR) {
                            c.set(x, y + 1, z, Block.TALL_GRASS);
                            c.setMeta(x, y + 1, z, 0);
                            c.set(x, y + 2, z, Block.TALL_GRASS);
                            c.setMeta(x, y + 2, z, 1);
                        } else if ((biome == WorldGen.BIOME_TAIGA || biome == WorldGen.BIOME_OLD_GROWTH_TAIGA || biome == WorldGen.BIOME_JUNGLE || biome == WorldGen.BIOME_SPARSE_JUNGLE || biome == WorldGen.BIOME_BAMBOO_JUNGLE)
                                && rand.nextFloat() < 0.45f) {
                            c.set(x, y + 1, z, Block.FERN);
                        } else {
                            c.set(x, y + 1, z, Block.SHORT_GRASS);
                        }
                    } else if (r < grassP + (biome == WorldGen.BIOME_FLOWER_FOREST ? 0.14f : (biome == WorldGen.BIOME_MEADOW || biome == WorldGen.BIOME_CHERRY_GROVE ? 0.075f : 0.022f))) {
                        int fl = rand.nextInt(4);
                        int flowerId = (fl == 0) ? Block.DANDELION : (fl == 1 ? Block.POPPY
                                : ((biome == WorldGen.BIOME_MEADOW || biome == WorldGen.BIOME_PLAINS || biome == WorldGen.BIOME_FLOWER_FOREST) ? Block.CORNFLOWER : Block.OXEYE_DAISY));
                        c.set(x, y + 1, z, flowerId);
                    } else if ((biome == WorldGen.BIOME_JUNGLE || biome == WorldGen.BIOME_SPARSE_JUNGLE) && r < grassP + 0.032f && rand.nextFloat() < 0.35f) {
                        c.set(x, y + 1, z, Block.MELON);
                    } else if (r < grassP + 0.030f && rand.nextFloat() < 0.25f) {
                        c.set(x, y + 1, z, Block.PUMPKIN);
                    }
                } else if (top == Block.SAND || top == Block.RED_SAND) {
                    if (y == WorldGen.SEA_LEVEL + 1 && nearWater(c, x, WorldGen.SEA_LEVEL, z) && rand.nextFloat() < 0.065f) {
                        int sh = 2 + rand.nextInt(3);
                        for (int k = 1; k <= sh && y + k < Chunk.MAX_Y; k++) {
                            if (c.get(x, y + k, z) == Block.AIR) c.set(x, y + k, z, Block.SUGAR_CANE);
                            else break;
                        }
                    } else if (biome == WorldGen.BIOME_DESERT || biome == WorldGen.BIOME_BADLANDS) {
                        float r = rand.nextFloat();
                        if (r < 0.008f && x > 0 && x < 15 && z > 0 && z < 15 && noSolidAdj(c, x, y + 1, z)) {
                            int ch = 2 + rand.nextInt(2);
                            for (int k = 1; k <= ch && y + k < Chunk.MAX_Y; k++) c.set(x, y + k, z, Block.CACTUS);
                        } else if (r < 0.022f) {
                            c.set(x, y + 1, z, Block.DEAD_BUSH);
                        }
                    }
                }
            }
        }

        // 3. Cave Decor (Dripstone Stalactites/Stalagmites, Lush Caves Azalea+CaveVines, Deep Dark Sculk, Glow Lichen) + Fluid Springs
        decorateCavesAndSprings(c, heights, rand, gen.seed());
    }

    private static void placeBiomeTreeOrFeature(WorldGen gen, Chunk c,
                                                int wx, int wy, int wz, int biome, Random rand) {
        if (biome == WorldGen.BIOME_ICE_SPIKES) {
            placeIceSpike(c, wx, wy + 1, wz, rand);
            return;
        }
        if (biome == WorldGen.BIOME_MUSHROOM_FIELDS) {
            placeGiantMushroom(c, wx, wy + 1, wz, rand);
            return;
        }
        if (biome == WorldGen.BIOME_DARK_FOREST) {
            if (rand.nextFloat() < 0.14f) {
                placeGiantMushroom(c, wx, wy + 1, wz, rand);
            } else {
                // Ensure 2x2 base doesn't hang off a sheer cliff
                if (Math.abs(gen.treeSurfaceY(wx + 1, wz + 1) - wy) <= 1) {
                    placeDarkOak(c, wx, wy + 1, wz, rand);
                }
            }
            return;
        }
        if (biome == WorldGen.BIOME_JUNGLE || biome == WorldGen.BIOME_SPARSE_JUNGLE || biome == WorldGen.BIOME_BAMBOO_JUNGLE) {
            float r = rand.nextFloat();
            if (r < 0.22f) {
                placeJungleBush(c, wx, wy + 1, wz, rand);
            } else if (biome == WorldGen.BIOME_JUNGLE && r < 0.34f && Math.abs(gen.treeSurfaceY(wx + 1, wz + 1) - wy) <= 1) {
                placeMegaJungle(c, wx, wy + 1, wz, rand);
            } else {
                placeJungleTree(c, wx, wy + 1, wz, rand);
            }
            return;
        }
        if (biome == WorldGen.BIOME_CHERRY_GROVE) {
            placeCherryTree(c, wx, wy + 1, wz, rand);
            return;
        }
        if (biome == WorldGen.BIOME_SAVANNA || biome == WorldGen.BIOME_WINDSWEPT_SAVANNA) {
            placeAcaciaTree(c, wx, wy + 1, wz, rand);
            return;
        }
        if (biome == WorldGen.BIOME_MANGROVE_SWAMP) {
            placeMangroveTree(c, wx, Math.max(WorldGen.SEA_LEVEL + 1, wy + 1), wz, rand);
            return;
        }
        if (biome == WorldGen.BIOME_OLD_GROWTH_TAIGA) {
            if (rand.nextFloat() < 0.28f && Math.abs(gen.treeSurfaceY(wx + 1, wz + 1) - wy) <= 1) {
                placeMegaSpruce(c, wx, wy + 1, wz, rand);
            } else {
                placeSpruce(c, wx, wy + 1, wz, rand, true);
            }
            return;
        }
        if (biome == WorldGen.BIOME_TAIGA || biome == WorldGen.BIOME_SNOWY_TAIGA
                || biome == WorldGen.BIOME_SNOWY_SLOPES || biome == WorldGen.BIOME_FROZEN_RIVER
                || biome == WorldGen.BIOME_GROVE || biome == WorldGen.BIOME_SNOWY_PLAINS) {
            placeSpruce(c, wx, wy + 1, wz, rand, rand.nextFloat() < 0.35f);
            return;
        }
        if (biome == WorldGen.BIOME_SWAMP) {
            placeSwampOak(c, wx, wy + 1, wz, rand);
            return;
        }
        if (biome == WorldGen.BIOME_BIRCH) {
            if (rand.nextFloat() < 0.16f) placeSuperBirch(c, wx, wy + 1, wz, rand);
            else placeOakOrBirch(c, wx, wy + 1, wz, rand, true, true);
            return;
        }
        if ((biome == WorldGen.BIOME_FOREST || biome == WorldGen.BIOME_FLOWER_FOREST) && rand.nextFloat() < 0.25f) {
            placeOakOrBirch(c, wx, wy + 1, wz, rand, true, true);
            return;
        }
        if (biome == WorldGen.BIOME_WINDSWEPT_HILLS && rand.nextFloat() < 0.45f) {
            placeSpruce(c, wx, wy + 1, wz, rand, false);
            return;
        }
        if ((biome == WorldGen.BIOME_FOREST || biome == WorldGen.BIOME_PLAINS || biome == WorldGen.BIOME_MEADOW)
                && rand.nextFloat() < 0.15f) {
            placeFancyOak(c, wx, wy + 1, wz, rand);
            return;
        }
        boolean beeBiome = (biome == WorldGen.BIOME_PLAINS || biome == WorldGen.BIOME_MEADOW || biome == WorldGen.BIOME_FOREST);
        placeOakOrBirch(c, wx, wy + 1, wz, rand, false, beeBiome);
    }

    private static void placeOakOrBirch(Chunk c, int wx, int y, int wz, Random rand, boolean birch, boolean allowBeeNest) {
        int h = (birch ? 5 : 4) + rand.nextInt(3);
        int log = birch ? Block.BIRCH_LOG : Block.OAK_LOG;
        int leaves = birch ? Block.BIRCH_LEAVES : Block.OAK_LEAVES;
        groundTrunkRoot(c, wx, y, wz, log);
        for (int i = 0; i < h; i++) setLogIfOpen(c, wx, y + i, wz, log);
        for (int ly = y + h - 3; ly <= y + h; ly++) {
            int rad = (ly >= y + h - 1) ? 1 : 2;
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (dx == 0 && dz == 0 && ly < y + h) continue;
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && (ly == y + h || rand.nextBoolean())) continue;
                    setLeafIfReplaceable(c, wx + dx, ly, wz + dz, leaves);
                }
            }
        }
        if (allowBeeNest && rand.nextFloat() < 0.04f) {
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            int[] d = dirs[rand.nextInt(4)];
            setIfIn(c, wx + d[0], y + h - 4, wz + d[1], Block.BEE_NEST, 0);
        }
    }

    private static void placeSuperBirch(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 9 + rand.nextInt(4);
        groundTrunkRoot(c, wx, y, wz, Block.BIRCH_LOG);
        for (int i = 0; i < h; i++) setLogIfOpen(c, wx, y + i, wz, Block.BIRCH_LOG);
        for (int ly = y + h - 4; ly <= y + h + 1; ly++) {
            int rad = (ly >= y + h) ? 1 : 2;
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (dx == 0 && dz == 0 && ly < y + h) continue;
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && rand.nextBoolean()) continue;
                    setLeafIfReplaceable(c, wx + dx, ly, wz + dz, Block.BIRCH_LEAVES);
                }
            }
        }
    }

    private static void placeFancyOak(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 7 + rand.nextInt(4);
        groundTrunkRoot(c, wx, y, wz, Block.OAK_LOG);
        for (int i = 0; i < h; i++) setLogIfOpen(c, wx, y + i, wz, Block.OAK_LOG);
        placeBlobCrown(c, wx, y + h, wz, 2, Block.OAK_LEAVES, rand);
        int branches = 2 + rand.nextInt(2);
        for (int b = 0; b < branches; b++) {
            int bdx = rand.nextInt(3) - 1, bdz = rand.nextInt(3) - 1;
            if (bdx == 0 && bdz == 0) bdx = 1;
            int by = y + h - 2 - rand.nextInt(2);
            setLogIfOpen(c, wx + bdx, by, wz + bdz, Block.OAK_LOG);
            setLogIfOpen(c, wx + bdx * 2, by + 1, wz + bdz * 2, Block.OAK_LOG);
            placeBlobCrown(c, wx + bdx * 2, by + 2, wz + bdz * 2, 2, Block.OAK_LEAVES, rand);
        }
        if (rand.nextFloat() < 0.045f) setIfIn(c, wx + 1, y + h - 3, wz, Block.BEE_NEST, 0);
    }

    private static void placeSwampOak(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 5 + rand.nextInt(2);
        groundTrunkRoot(c, wx, y, wz, Block.OAK_LOG);
        for (int i = 0; i < h; i++) setLogIfOpen(c, wx, y + i, wz, Block.OAK_LOG);
        for (int ly = y + h - 2; ly <= y + h + 1; ly++) {
            int rad = (ly == y + h + 1) ? 1 : 3;
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (dx * dx + dz * dz > rad * rad + 1) continue;
                    setLeafIfReplaceable(c, wx + dx, ly, wz + dz, Block.OAK_LEAVES);
                    if (ly == y + h - 2 && Math.max(Math.abs(dx), Math.abs(dz)) == rad && rand.nextFloat() < 0.35f) {
                        int vLen = 1 + rand.nextInt(3);
                        int meta = (dx > 0) ? 2 : (dx < 0 ? 3 : (dz > 0 ? 1 : 0));
                        for (int k = 1; k <= vLen; k++) {
                            if (!setVineIfAir(c, wx + dx, ly - k, wz + dz, meta)) break;
                        }
                    }
                }
            }
        }
    }

    private static void placeBlobCrown(Chunk c, int wx, int cy, int wz, int r, int leaf, Random rand) {
        for (int dy = -1; dy <= 1; dy++) {
            int rr = (dy == 1) ? Math.max(1, r - 1) : r;
            for (int dz = -rr; dz <= rr; dz++) {
                for (int dx = -rr; dx <= rr; dx++) {
                    if (dx * dx + dz * dz + dy * dy <= rr * rr + 1 && (Math.abs(dx) < rr || Math.abs(dz) < rr || rand.nextBoolean())) {
                        setLeafIfReplaceable(c, wx + dx, cy + dy, wz + dz, leaf);
                    }
                }
            }
        }
    }

    private static void placeSpruce(Chunk c, int wx, int y, int wz, Random rand, boolean pineStyle) {
        int h = 7 + rand.nextInt(4);
        groundTrunkRoot(c, wx, y, wz, Block.SPRUCE_LOG);
        for (int i = 0; i < h; i++) setLogIfOpen(c, wx, y + i, wz, Block.SPRUCE_LOG);
        int start = pineStyle ? Math.max(4, h - 4) : 2;
        for (int ly = y + start; ly <= y + h + 1; ly++) {
            int distFromTop = (y + h + 1) - ly;
            int rad = (distFromTop == 0) ? 0 : (distFromTop == 1 ? 1 : ((ly & 1) == 0 ? 2 : 1));
            if (ly == y + h) rad = 1;
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (dx == 0 && dz == 0 && ly < y + h) continue;
                    if (rad == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    setLeafIfReplaceable(c, wx + dx, ly, wz + dz, Block.SPRUCE_LEAVES);
                }
            }
        }
        setLeafIfReplaceable(c, wx, y + h + 1, wz, Block.SPRUCE_LEAVES);
    }

    private static void placeMegaSpruce(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 16 + rand.nextInt(8);
        for (int i = 0; i < h; i++) {
            setLogIfOpen(c, wx, y + i, wz, Block.SPRUCE_LOG);
            setLogIfOpen(c, wx + 1, y + i, wz, Block.SPRUCE_LOG);
            setLogIfOpen(c, wx, y + i, wz + 1, Block.SPRUCE_LOG);
            setLogIfOpen(c, wx + 1, y + i, wz + 1, Block.SPRUCE_LOG);
        }
        for (int ly = y + h - 8; ly <= y + h + 2; ly++) {
            int dt = (y + h + 2) - ly;
            int rad = Math.min(4, 1 + dt / 2);
            for (int dz = -rad; dz <= rad + 1; dz++) {
                for (int dx = -rad; dx <= rad + 1; dx++) {
                    double d = Math.hypot(dx - 0.5, dz - 0.5);
                    if (d <= rad + 0.35) setLeafIfReplaceable(c, wx + dx, ly, wz + dz, Block.SPRUCE_LEAVES);
                }
            }
        }
    }

    private static void placeDarkOak(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 6 + rand.nextInt(3);
        groundTrunkRoot(c, wx, y, wz, Block.DARK_OAK_LOG);
        groundTrunkRoot(c, wx + 1, y, wz, Block.DARK_OAK_LOG);
        groundTrunkRoot(c, wx, y, wz + 1, Block.DARK_OAK_LOG);
        groundTrunkRoot(c, wx + 1, y, wz + 1, Block.DARK_OAK_LOG);
        for (int i = 0; i < h; i++) {
            setLogIfOpen(c, wx, y + i, wz, Block.DARK_OAK_LOG);
            setLogIfOpen(c, wx + 1, y + i, wz, Block.DARK_OAK_LOG);
            setLogIfOpen(c, wx, y + i, wz + 1, Block.DARK_OAK_LOG);
            setLogIfOpen(c, wx + 1, y + i, wz + 1, Block.DARK_OAK_LOG);
        }
        for (int ly = y + h - 2; ly <= y + h + 1; ly++) {
            int rad = (ly == y + h + 1) ? 1 : (ly == y + h ? 2 : 3);
            for (int dz = -rad; dz <= rad + 1; dz++) {
                for (int dx = -rad; dx <= rad + 1; dx++) {
                    double d = Math.hypot(dx - 0.5, dz - 0.5);
                    if (d <= rad + 0.55) setLeafIfReplaceable(c, wx + dx, ly, wz + dz, Block.DARK_OAK_LEAVES);
                }
            }
        }
    }

    private static void placeJungleTree(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 7 + rand.nextInt(6);
        groundTrunkRoot(c, wx, y, wz, Block.JUNGLE_LOG);
        for (int i = 0; i < h; i++) {
            setLogIfOpen(c, wx, y + i, wz, Block.JUNGLE_LOG);
            if (i > 1 && i < h - 2) {
                if (rand.nextFloat() < 0.25f) setVineIfAir(c, wx + 1, y + i, wz, 2);
                if (rand.nextFloat() < 0.25f) setVineIfAir(c, wx - 1, y + i, wz, 3);
            }
        }
        placeBlobCrown(c, wx, y + h, wz, 2, Block.JUNGLE_LEAVES, rand);
    }

    private static void placeMegaJungle(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 15 + rand.nextInt(8);
        for (int i = 0; i < h; i++) {
            setLogIfOpen(c, wx, y + i, wz, Block.JUNGLE_LOG);
            setLogIfOpen(c, wx + 1, y + i, wz, Block.JUNGLE_LOG);
            setLogIfOpen(c, wx, y + i, wz + 1, Block.JUNGLE_LOG);
            setLogIfOpen(c, wx + 1, y + i, wz + 1, Block.JUNGLE_LOG);
            if (i > 2 && i < h - 3 && rand.nextFloat() < 0.2f) setVineIfAir(c, wx - 1, y + i, wz, 3);
        }
        for (int ly = y + h - 2; ly <= y + h + 1; ly++) {
            int rad = (ly == y + h + 1) ? 2 : 4;
            for (int dz = -rad; dz <= rad + 1; dz++) {
                for (int dx = -rad; dx <= rad + 1; dx++) {
                    if (Math.hypot(dx - 0.5, dz - 0.5) <= rad + 0.4) {
                        setLeafIfReplaceable(c, wx + dx, ly, wz + dz, Block.JUNGLE_LEAVES);
                    }
                }
            }
        }
    }

    private static void placeJungleBush(Chunk c, int wx, int y, int wz, Random rand) {
        setLogIfOpen(c, wx, y, wz, Block.JUNGLE_LOG);
        placeBlobCrown(c, wx, y, wz, 2, Block.JUNGLE_LEAVES, rand);
    }

    private static void placeCherryTree(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 5 + rand.nextInt(3);
        groundTrunkRoot(c, wx, y, wz, Block.CHERRY_LOG);
        for (int i = 0; i < h - 1; i++) setLogIfOpen(c, wx, y + i, wz, Block.CHERRY_LOG);
        int dirX = rand.nextBoolean() ? 1 : -1, dirZ = rand.nextBoolean() ? 1 : 0;
        for (int i = 0; i < 3; i++) setLogIfOpen(c, wx + dirX * (i + 1), y + h - 1 + i / 2, wz + dirZ * (i + 1), Block.CHERRY_LOG);
        for (int ly = y + h - 1; ly <= y + h + 2; ly++) {
            int rad = (ly == y + h + 2) ? 2 : 3;
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (dx * dx + dz * dz <= rad * rad + 1 && rand.nextFloat() < 0.9f) {
                        setLeafIfReplaceable(c, wx + dirX + dx, ly, wz + dirZ + dz, Block.CHERRY_LEAVES);
                    }
                }
            }
        }
        if (rand.nextFloat() < 0.05f) setIfIn(c, wx + 1, y + h - 3, wz, Block.BEE_NEST, 0);
    }

    private static void placeAcaciaTree(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 4 + rand.nextInt(2);
        groundTrunkRoot(c, wx, y, wz, Block.ACACIA_LOG);
        for (int i = 0; i < h; i++) setLogIfOpen(c, wx, y + i, wz, Block.ACACIA_LOG);
        int sx = rand.nextBoolean() ? 1 : -1, sz = rand.nextBoolean() ? 1 : -1;
        setLogIfOpen(c, wx + sx, y + h, wz, Block.ACACIA_LOG);
        setLogIfOpen(c, wx + sx * 2, y + h + 1, wz, Block.ACACIA_LOG);
        setLogIfOpen(c, wx, y + h, wz + sz, Block.ACACIA_LOG);
        for (int dz = -3; dz <= 3; dz++) {
            for (int dx = -3; dx <= 3; dx++) {
                if (dx * dx + dz * dz <= 9) setLeafIfReplaceable(c, wx + sx * 2 + dx, y + h + 2, wz + dz, Block.ACACIA_LEAVES);
                if (dx * dx + dz * dz <= 5) setLeafIfReplaceable(c, wx + dx, y + h + 3, wz + sz + dz, Block.ACACIA_LEAVES);
            }
        }
    }

    private static void placeMangroveTree(Chunk c, int wx, int y, int wz, Random rand) {
        for (int[] off : new int[][]{{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) {
            int rx = wx + off[0], rz = wz + off[1];
            for (int k = -1; k <= 1; k++) {
                int rBlock = (k <= 0) ? Block.MUDDY_MANGROVE_ROOTS : Block.MANGROVE_ROOTS;
                setIfIn(c, rx, y + k, rz, rBlock, 0);
            }
            setIfIn(c, wx + off[0] / 2, y + 2, wz + off[1] / 2, Block.MANGROVE_ROOTS, 0);
        }
        int h = 6 + rand.nextInt(4);
        for (int i = 2; i < 2 + h; i++) setLogIfOpen(c, wx, y + i, wz, Block.MANGROVE_LOG);
        int cy = y + 2 + h;
        for (int ly = cy - 2; ly <= cy + 1; ly++) {
            int rad = (ly == cy + 1) ? 2 : 3;
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (dx * dx + dz * dz <= rad * rad + 1) {
                        setLeafIfReplaceable(c, wx + dx, ly, wz + dz, Block.MANGROVE_LEAVES);
                        if (ly == cy - 2 && Math.max(Math.abs(dx), Math.abs(dz)) == rad && rand.nextFloat() < 0.25f) {
                            int meta = (dx > 0) ? 2 : (dx < 0 ? 3 : (dz > 0 ? 1 : 0));
                            for (int vk = 1; vk <= 2; vk++) {
                                if (!setVineIfAir(c, wx + dx, ly - vk, wz + dz, meta)) break;
                            }
                        }
                    }
                }
            }
        }
    }

    private static void placeGiantMushroom(Chunk c, int wx, int y, int wz, Random rand) {
        boolean red = rand.nextBoolean();
        int h = 4 + rand.nextInt(3);
        for (int i = 0; i < h; i++) setIfIn(c, wx, y + i, wz, Block.MUSHROOM_STEM, 0);
        int cap = red ? Block.RED_MUSHROOM_BLOCK : Block.BROWN_MUSHROOM_BLOCK;
        if (red) {
            for (int ly = y + h - 2; ly <= y + h; ly++) {
                int rad = (ly == y + h) ? 1 : 2;
                for (int dz = -rad; dz <= rad; dz++) {
                    for (int dx = -rad; dx <= rad; dx++) {
                        if (ly < y + h && Math.abs(dx) < rad && Math.abs(dz) < rad) continue;
                        setIfIn(c, wx + dx, ly, wz + dz, cap, 0);
                    }
                }
            }
        } else {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dx = -3; dx <= 3; dx++) {
                    if (Math.abs(dx) == 3 && Math.abs(dz) == 3) continue;
                    setIfIn(c, wx + dx, y + h, wz + dz, cap, 0);
                }
            }
        }
    }

    private static void placeIceSpike(Chunk c, int wx, int y, int wz, Random rand) {
        int h = 9 + rand.nextInt(12);
        for (int i = 0; i < h; i++) {
            float t = (float) i / h;
            int rad = t < 0.25f ? 2 : (t < 0.72f ? 1 : 0);
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (dx * dx + dz * dz <= rad * rad + (rad == 2 ? 0 : 1)) {
                        setIfIn(c, wx + dx, y + i, wz + dz, Block.PACKED_ICE, 0);
                    }
                }
            }
        }
    }

    private static void decorateCavesAndSprings(Chunk c, int[][] heights, Random rand, long seed) {
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int surf = heights[x][z];
                int topY = Math.min(Chunk.MAX_Y - 8, surf - 4);

                for (int y = Chunk.MIN_Y + 6; y <= topY; y++) {
                    int b = c.get(x, y, z);
                    if (b == Block.AIR) {
                        int below = c.get(x, y - 1, z);
                        int above = c.get(x, y + 1, z);

                        // 1. Dripstone floor stalagmites & ceiling stalactites (strictly anchored to solid surfaces)
                        if (above == Block.DRIPSTONE_BLOCK && rand.nextFloat() < 0.10f) {
                            int len = 1 + rand.nextInt(5);
                            for (int k = 0; k < len && y - k > Chunk.MIN_Y + 4; k++) {
                                if (c.get(x, y - k, z) != Block.AIR) break;
                                c.set(x, y - k, z, Block.POINTED_DRIPSTONE);
                                c.setMeta(x, y - k, z, 0);
                            }
                            continue;
                        }
                        if (below == Block.DRIPSTONE_BLOCK && rand.nextFloat() < 0.08f) {
                            int len = 1 + rand.nextInt(4);
                            for (int k = 0; k < len && y + k < topY; k++) {
                                if (c.get(x, y + k, z) != Block.AIR) break;
                                c.set(x, y + k, z, Block.POINTED_DRIPSTONE);
                                c.setMeta(x, y + k, z, 1);
                            }
                            continue;
                        }

                        // 2. Lush Cave features on Moss patches
                        if (below == Block.MOSS_BLOCK && rand.nextFloat() < 0.09f) {
                            c.set(x, y, z, Block.AZALEA);
                            continue;
                        }
                        if (above == Block.MOSS_BLOCK && rand.nextFloat() < 0.16f) {
                            int vLen = 1 + rand.nextInt(4);
                            for (int k = 0; k < vLen && y - k > Chunk.MIN_Y + 5 && c.get(x, y - k, z) == Block.AIR; k++) {
                                c.set(x, y - k, z, Block.CAVE_VINES);
                                c.setMeta(x, y - k, z, rand.nextFloat() < 0.25f ? 1 : 0);
                            }
                            continue;
                        }

                        // 3. Deep Dark Sculk flora (on SCULK floor patches at y < -12)
                        if (y < -12 && below == Block.SCULK) {
                            // One possible growth per 7x7 patch, inset to separate neighbouring patches.
                            int wx=c.cx*16+x, wz=c.cz*16+z;
                            long h=Noise.hash2(seed ^ 0x5C011L, Math.floorDiv(wx,7), Math.floorDiv(wz,7));
                            if (Math.floorMod(wx,7)==1+Math.floorMod(h,5)
                                    && Math.floorMod(wz,7)==1+Math.floorMod(h>>>8,5)
                                    && c.get(x,y+1,z)==Block.AIR) {
                                int roll=(int)((h>>>16)&7);
                                c.set(x,y,z,roll==0 ? Block.SCULK_SHRIEKER
                                        : roll<=2 ? Block.SCULK_CATALYST : Block.SCULK_SENSOR);
                            }
                            continue;
                        }

                        // 4. Glow Lichen on dark rock surfaces & ceilings
                        if (y < 42 && (below == Block.STONE || below == Block.DEEPSLATE || above == Block.STONE || above == Block.DEEPSLATE)
                                && rand.nextFloat() < 0.012f) {
                            c.set(x, y, z, Block.GLOW_LICHEN);
                        }
                    } else if ((b == Block.STONE || b == Block.DEEPSLATE) && x > 1 && x < 14 && z > 1 && z < 14 && rand.nextFloat() < 0.0005f) {
                        // Rare single-block cave fluid spring where exactly one horizontal neighbor is open AIR (never lava near ocean water)
                        int openAir = 0;
                        if (c.get(x + 1, y, z) == Block.AIR) openAir++;
                        if (c.get(x - 1, y, z) == Block.AIR) openAir++;
                        if (c.get(x, y, z + 1) == Block.AIR) openAir++;
                        if (c.get(x, y, z - 1) == Block.AIR) openAir++;
                        if (openAir == 1 && Block.solid[c.get(x, y + 1, z)] && Block.solid[c.get(x, y - 1, z)]) {
                            boolean allowLava = y < -12 && surf > WorldGen.SEA_LEVEL + 4 && !nearWater(c, x, y, z)
                                    && c.get(x, y + 1, z) != Block.WATER && c.get(x, y - 1, z) != Block.WATER;
                            c.set(x, y, z, (allowLava && rand.nextFloat() < 0.35f) ? Block.LAVA : Block.WATER);
                        }
                    }
                }
            }
        }
    }

    private static boolean nearWater(Chunk c, int x, int y, int z) {
        if (x > 0 && c.get(x - 1, y, z) == Block.WATER) return true;
        if (x < 15 && c.get(x + 1, y, z) == Block.WATER) return true;
        if (z > 0 && c.get(x, y, z - 1) == Block.WATER) return true;
        return z < 15 && c.get(x, y, z + 1) == Block.WATER;
    }

    private static boolean noSolidAdj(Chunk c, int x, int y, int z) {
        return !Block.solid[c.get(x - 1, y, z)] && !Block.solid[c.get(x + 1, y, z)]
                && !Block.solid[c.get(x, y, z - 1)] && !Block.solid[c.get(x, y, z + 1)];
    }
}
