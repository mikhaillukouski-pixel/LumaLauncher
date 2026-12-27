package javacraft;

/**
 * Minecraft 1.21.1 Top-Down Surface Rules Builder:
 * Tracks stoneDepthAbove, stoneDepthBelow, and waterHeight down every (x, z) column to apply
 * Grass/Dirt, Desert Sand+Sandstone, 7-color Badlands Terracotta bands & Bryce Pillars, Snowy Layers &
 * Powder Snow, Swamps, Mushroom Fields, Old Growth Podzol/Coarse Dirt, and Underground Lush/Dripstone/Deep Dark!
 */
public final class SurfaceBuilder {
    private final NormalNoise surfaceNoise, surfaceSecondaryNoise, badlandsPillarNoise, badlandsSurfaceNoise;

    private final Noise cavePatch;

    public SurfaceBuilder(XoroshiroRandom rng) {
        cavePatch = new Noise(rng.fork("cave_patches").nextLong());
        this.surfaceNoise = new NormalNoise(rng.fork("minecraft:surface"), -6, 1.0, 1.0, 1.0);
        this.surfaceSecondaryNoise = new NormalNoise(rng.fork("minecraft:surface_secondary"), -6, 1.0, 1.0, 0.0, 1.0);
        this.badlandsPillarNoise = new NormalNoise(rng.fork("minecraft:badlands_pillar"), -2, 1.0, 1.0, 1.0, 1.0);
        this.badlandsSurfaceNoise = new NormalNoise(rng.fork("minecraft:badlands_surface"), -6, 1.0, 1.0, 1.0);
    }

    private static int badlandsBand(int y, int shift) {
        int b = Math.floorMod(y + shift, 10);
        switch (b) {
            case 0: case 4: return Block.ORANGE_TERRACOTTA;
            case 2: return Block.YELLOW_TERRACOTTA;
            case 5: return Block.BROWN_TERRACOTTA;
            case 6: return Block.RED_TERRACOTTA;
            case 8: return Block.WHITE_TERRACOTTA;
            case 9: return Block.LIGHT_GRAY_TERRACOTTA;
            default: return Block.TERRACOTTA;
        }
    }

    public void applySurfaceRules(Chunk c, MultiNoiseBiomeSource biomes, double[][][] colClimate, int[][] heights, XoroshiroRandom chunkRng) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int wx = bx0 + x, wz = bz0 + z;
                int surfBiome = c.getBiome(x, z);
                int topY = Math.min(Chunk.MAX_Y - 2, Math.max(WorldGen.SEA_LEVEL + 4, heights[x][z] + 2));
                double surfN = surfaceNoise.sample2(wx, wz);
                double secN = surfaceSecondaryNoise.sample2(wx, wz);
                double[] cl = colClimate[x][z];

                // 3b. Eroded Badlands narrow Bryce Terracotta Pillars
                if (surfBiome == WorldGen.BIOME_ERODED_BADLANDS && heights[x][z] >= WorldGen.SEA_LEVEL + 2) {
                    double pVal = badlandsPillarNoise.sample2(wx, wz);
                    if (pVal > 0.34) {
                        int pH = Math.min(26, (int) ((pVal - 0.34) * 58.0));
                        int shift = (int) Math.round(badlandsSurfaceNoise.sample2(wx, wz) * 2.5);
                        for (int py = heights[x][z] + 1; py <= Math.min(Chunk.MAX_Y - 4, heights[x][z] + pH); py++) {
                            if (c.get(x, py, z) == Block.AIR) c.set(x, py, z, badlandsBand(py, shift));
                        }
                        heights[x][z] = Math.min(Chunk.MAX_Y - 4, heights[x][z] + pH);
                        topY = Math.max(topY, heights[x][z] + 1);
                    }
                }

                // 5. Swamp & Mangrove marshy puddles at Y in [60..63]
                if ((surfBiome == WorldGen.BIOME_SWAMP || surfBiome == WorldGen.BIOME_MANGROVE_SWAMP)
                        && heights[x][z] >= 60 && heights[x][z] <= 63 && surfN > 0.20) {
                    c.set(x, WorldGen.SEA_LEVEL, z, surfN > 0.36 ? Block.WATER : (surfBiome == WorldGen.BIOME_MANGROVE_SWAMP ? Block.MUD : Block.GRASS));
                }

                // Compute contiguous air run below for ceiling cave rules & top-down stone depth
                int waterHeight = Integer.MIN_VALUE;
                int stoneDepthAbove = 0;
                int[] solidRunBelow = new int[Chunk.H];
                int runB = 0;
                for (int y = Chunk.MIN_Y; y <= topY; y++) {
                    int b = c.get(x, y, z);
                    if (b == Block.AIR || b == Block.WATER || b == Block.LAVA) runB = 0;
                    else runB++;
                    solidRunBelow[y - Chunk.MIN_Y] = runB;
                }

                int badShift = (int) Math.round(badlandsSurfaceNoise.sample2(wx, wz) * 2.5);
                for (int y = topY; y >= Chunk.MIN_Y + 4; y--) {
                    int b = c.get(x, y, z);
                    if (b == Block.WATER) {
                        if (waterHeight == Integer.MIN_VALUE) waterHeight = y;
                        stoneDepthAbove = 0;
                        continue;
                    }
                    if (b == Block.AIR || b == Block.LAVA) {
                        stoneDepthAbove = 0;
                        if (b == Block.AIR && y < topY && waterHeight > y + 10) waterHeight = Integer.MIN_VALUE;
                        continue;
                    }

                    stoneDepthAbove++;
                    int stoneDepthBelow = solidRunBelow[y - Chunk.MIN_Y];
                    if (b != Block.STONE && b != Block.DEEPSLATE) continue;

                    double depthRatio = Math.max(-1.0, Math.min(1.0, (heights[x][z] - y) / 128.0));
                    int activeBiome = (depthRatio >= 0.25) ? biomes.sampleBiomeAtDepth(cl, depthRatio, wx, y, wz, surfBiome) : surfBiome;

                    // Underground 1.21.1 biome surface overrides (ceiling + floor)
                    if ((activeBiome == WorldGen.BIOME_LUSH_CAVES || activeBiome == WorldGen.BIOME_DRIPSTONE_CAVES)
                            && cavePatch.noise3(wx*.039, y*.055, wz*.039) < -.10) continue;
                    if (activeBiome == WorldGen.BIOME_LUSH_CAVES) {
                        if (stoneDepthAbove == 1) {
                            c.set(x, y, z, (y <= WorldGen.SEA_LEVEL + 2 && surfN > 0.15) ? Block.CLAY : Block.MOSS_BLOCK);
                            continue;
                        }
                        if (stoneDepthBelow == 1) {
                            c.set(x, y, z, Block.MOSS_BLOCK);
                            continue;
                        }
                    } else if (activeBiome == WorldGen.BIOME_DRIPSTONE_CAVES && (stoneDepthAbove <= 2 || stoneDepthBelow == 1)) {
                        c.set(x, y, z, Block.DRIPSTONE_BLOCK);
                        continue;
                    } else if (activeBiome == WorldGen.BIOME_DEEP_DARK && y < -8 && stoneDepthAbove == 1
                            && c.get(x,y+1,z) == Block.AIR) {
                        // Smooth patches on dry ledges, leaving bare rock between them.
                        double patch = cavePatch.noise3(wx*.065, y*.082, wz*.065)
                                + .23*cavePatch.noise3(wx*.19, y*.21, wz*.19);
                        if (patch > .015) c.set(x, y, z, Block.SCULK);
                        continue;
                    }

                    // Only the continuous rock layer reaching the terrain surface gets
                    // biome cover. A gap or aquifer starts a separate underground layer.
                    if (y + stoneDepthAbove - 1 < heights[x][z]) continue;
                    boolean underWater = (waterHeight > y);

                    // Badlands / Eroded / Wooded Badlands
                    if (surfBiome == WorldGen.BIOME_BADLANDS || surfBiome == WorldGen.BIOME_ERODED_BADLANDS || surfBiome == WorldGen.BIOME_WOODED_BADLANDS) {
                        if (surfBiome == WorldGen.BIOME_WOODED_BADLANDS && y > 97 && !underWater) {
                            if (stoneDepthAbove == 1) { c.set(x, y, z, Block.GRASS); continue; }
                            if (stoneDepthAbove <= 3) { c.set(x, y, z, Block.DIRT); continue; }
                        }
                        if (stoneDepthAbove <= 2 && !underWater) { c.set(x, y, z, Block.RED_SAND); continue; }
                        if (stoneDepthAbove <= 16 || y >= 58) { c.set(x, y, z, badlandsBand(y, badShift)); continue; }
                    }

                    // Desert, Beach, Snowy Beach, Stony Shore
                    if (surfBiome == WorldGen.BIOME_DESERT) {
                        if (stoneDepthAbove <= 4) { c.set(x, y, z, stoneDepthBelow == 1 ? Block.SANDSTONE : Block.SAND); continue; }
                        if (stoneDepthAbove <= 8) { c.set(x, y, z, Block.SANDSTONE); continue; }
                    }
                    if ((surfBiome == WorldGen.BIOME_BEACH || surfBiome == WorldGen.BIOME_SNOWY_BEACH) && y <= WorldGen.SEA_LEVEL + 4) {
                        if (stoneDepthAbove <= 4) { c.set(x, y, z, stoneDepthBelow == 1 ? Block.SANDSTONE : Block.SAND); continue; }
                        if (stoneDepthAbove <= 8) { c.set(x, y, z, Block.SANDSTONE); continue; }
                    }
                    if (surfBiome == WorldGen.BIOME_STONY_SHORE && stoneDepthAbove <= 3) {
                        c.set(x, y, z, secN > 0.25 ? Block.GRAVEL : Block.STONE);
                        continue;
                    }

                    // Mountain & Snow biomes
                    if (surfBiome == WorldGen.BIOME_SNOWY_SLOPES || surfBiome == WorldGen.BIOME_FROZEN_PEAKS || surfBiome == WorldGen.BIOME_JAGGED_PEAKS) {
                        if (stoneDepthAbove <= 3 && !underWater) {
                            if (surfBiome == WorldGen.BIOME_SNOWY_SLOPES) {
                                c.set(x, y, z, (Math.abs(secN) < 0.12 && stoneDepthAbove == 1) ? Block.POWDER_SNOW : Block.SNOW_BLOCK);
                            } else if (surfBiome == WorldGen.BIOME_FROZEN_PEAKS) {
                                // Keep low slopes rocky and expose compact ice only high on the peak.
                                if (y > 96 && secN > 0.36 && surfN > -0.12)
                                    c.set(x, y, z, secN > 0.58 && stoneDepthAbove > 1 ? Block.BLUE_ICE : Block.PACKED_ICE);
                                else if (y > 96 || surfN > -0.12) c.set(x, y, z, Block.SNOW_BLOCK);
                                else c.set(x, y, z, Block.STONE);
                            } else if (surfBiome == WorldGen.BIOME_JAGGED_PEAKS && y > 105 && stoneDepthAbove <= 2 && surfN > 0.05) {
                                c.set(x, y, z, Block.SNOW_BLOCK);
                            } else {
                                c.set(x, y, z, Block.STONE);
                            }
                            continue;
                        }
                    }
                    if (surfBiome == WorldGen.BIOME_STONY_PEAKS && y >= 88 && stoneDepthAbove <= 2 && Math.abs(secN - 0.36) < 0.055) {
                        c.set(x, y, z, Block.CALCITE);
                        continue;
                    }
                    if (surfBiome == WorldGen.BIOME_STONY_PEAKS && stoneDepthAbove <= 3 && !underWater) {
                        c.set(x, y, z, secN < -0.45 ? Block.GRAVEL : Block.STONE);
                        continue;
                    }
                    if (surfBiome == WorldGen.BIOME_ICE_SPIKES && !underWater && stoneDepthAbove <= 3) {
                        c.set(x, y, z, stoneDepthAbove == 1 ? Block.SNOW_BLOCK : Block.DIRT);
                        continue;
                    }

                    // Underwater Ocean / River seabed (waterHeight > Y)
                    if (underWater && stoneDepthAbove <= 4) {
                        if (stoneDepthAbove == 1) {
                            boolean gravelBed = (surfBiome == WorldGen.BIOME_RIVER || surfBiome == WorldGen.BIOME_FROZEN_RIVER
                                    || surfBiome == WorldGen.BIOME_COLD_OCEAN || surfBiome == WorldGen.BIOME_DEEP_COLD_OCEAN
                                    || surfBiome == WorldGen.BIOME_FROZEN_OCEAN || surfBiome == WorldGen.BIOME_DEEP_FROZEN_OCEAN
                                    || (surfBiome == WorldGen.BIOME_DEEP_OCEAN && y < WorldGen.SEA_LEVEL - 14));
                            if (surfBiome == WorldGen.BIOME_RIVER && surfN > 0.35) c.set(x, y, z, Block.CLAY);
                            else c.set(x, y, z, gravelBed ? Block.GRAVEL : Block.SAND);
                        } else {
                            c.set(x, y, z, Block.DIRT);
                        }
                        continue;
                    }

                    // Standard exposed land surface (Y >= SEA_LEVEL - 1)
                    if (!underWater && y >= WorldGen.SEA_LEVEL - 1 && stoneDepthAbove <= 4) {
                        if (surfBiome == WorldGen.BIOME_MUSHROOM_FIELDS) {
                            c.set(x, y, z, stoneDepthAbove == 1 ? Block.MYCELIUM : Block.DIRT);
                            continue;
                        }
                        if (surfBiome == WorldGen.BIOME_MANGROVE_SWAMP) {
                            c.set(x, y, z, stoneDepthAbove <= 2 ? Block.MUD : Block.DIRT);
                            continue;
                        }
                        if (surfBiome == WorldGen.BIOME_OLD_GROWTH_TAIGA) {
                            c.set(x, y, z, stoneDepthAbove == 1 ? (surfN > 0.0 ? Block.PODZOL : (secN > 0.25 ? Block.COARSE_DIRT : Block.GRASS)) : Block.DIRT);
                            continue;
                        }
                        if ((surfBiome == WorldGen.BIOME_WINDSWEPT_HILLS || surfBiome == WorldGen.BIOME_WINDSWEPT_SAVANNA) && surfN > 0.22) {
                            c.set(x, y, z, secN > 0.2 ? Block.GRAVEL : Block.STONE);
                            continue;
                        }
                        if (surfBiome == WorldGen.BIOME_GROVE && stoneDepthAbove == 1) {
                            c.set(x, y, z, Math.abs(secN) < 0.16 ? Block.POWDER_SNOW : Block.SNOW_BLOCK);
                            continue;
                        }
                        if (stoneDepthAbove == 1) {
                            boolean snowyTop = WorldGen.isSnowBiome(surfBiome)
                                    || (surfBiome == WorldGen.BIOME_TAIGA && (cl[0] < -.45 || y > 78 + secN * 12));
                            if (snowyTop) {
                                c.set(x, y, z, Block.SNOWY_GRASS);
                                if (y + 1 < Chunk.MAX_Y && c.get(x, y + 1, z) == Block.AIR) {
                                    c.set(x, y + 1, z, Block.SNOW_LAYER);
                                }
                            } else {
                                c.set(x, y, z, Block.GRASS);
                            }
                        } else {
                            c.set(x, y, z, Block.DIRT);
                        }
                    }
                }
            }
        }
    }
}
