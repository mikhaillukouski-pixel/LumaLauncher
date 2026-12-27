package javacraft;

import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

/**
 * 16x128x16 voxel chunk with zero-allocation thread-safe Greedy Meshing
 * (cuts vertex count by 70-85% while preserving smooth AO & lighting),
 * 3x3 neighbor snapshot access (zero HashMap lookups), and off-thread mesh building.
 */
public final class Chunk {
    public static final int W = 16, MIN_Y = -64, MAX_Y = 320, H = MAX_Y - MIN_Y, SIZE = W * H * W;

    // Vertex format (28 bytes):
    // 0: pos(3f=12) + 1: localUV(2f=8) + 2: tileXY(2ub raw=2) + 3: color(4ub norm=4) + 4: light(2ub raw=2)
    public static final int VERT_BYTES = 28;
    public static final int[][] LAYOUT = {{3, 0}, {2, 0}, {2, 2}, {4, 1}, {2, 2}};

    public final int cx, cz;
    public final short[] blocks = new short[SIZE];
    public final byte[] meta = new byte[SIZE];
    public final byte[] light = new byte[SIZE];
    public final byte[] biomes = new byte[W * W];
    public int minY = MIN_Y, maxY = MAX_Y - 1;
    public int solidSecMask = 0xFFFFFF, nonCubeSecMask = 0xFFFFFF;
    public volatile boolean generated, lit, dirty = true, modified, meshing, deleted;
    public int meshVersion;
    public int genEpoch;

    public GL.Mesh solidMesh, cutoutMesh, transMesh;
    public volatile int[] chestPositions = new int[0];
    public volatile int[] bedPositions = new int[0];
    public volatile int[] signPositions = new int[0];
    public volatile int[] bellPositions = new int[0];
    public volatile int[] sculkSensorPositions = new int[0];
    public volatile int[] campfirePositions = new int[0];
    public volatile int[] shulkerPositions = new int[0];
    public volatile int[] headPositions = new int[0];
    public java.util.List<int[]> pendingVillagers;
    public java.util.List<int[]> pendingLootChests;
    public java.util.List<int[]> pendingStructureMobs;

    public static final class BuiltMesh {
        public final Chunk chunk;
        public final int version;
        public ByteBuffer solidBuf, cutoutBuf, transBuf;
        public int solidVerts, cutoutVerts, transVerts;
        public int[] chests, beds, signs, bells, sculkSensors, campfires, shulkers, heads;

        BuiltMesh(Chunk c, int ver) { chunk = c; version = ver; }

        public void free() {
            if (solidBuf != null) { MemoryUtil.memFree(solidBuf); solidBuf = null; }
            if (cutoutBuf != null) { MemoryUtil.memFree(cutoutBuf); cutoutBuf = null; }
            if (transBuf != null) { MemoryUtil.memFree(transBuf); transBuf = null; }
        }
    }

    // Per-thread scratch data for zero-GC meshing
    private static final class Scratch {
        final GL.VB solid = new GL.VB(1 << 17);
        final GL.VB cutout = new GL.VB(1 << 15);
        final GL.VB trans = new GL.VB(1 << 15);
        final long[] mask = new long[16 * H];
        final float[] ao = new float[4];
        final int[] sky = new int[4];
        final int[] blk = new int[4];
    }
    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    public Chunk(int cx, int cz) {
        this.cx = cx;
        this.cz = cz;
    }

    public static int idx(int x, int y, int z) { return ((y - MIN_Y) << 8) | (z << 4) | x; }

    public int get(int x, int y, int z) {
        if (y < MIN_Y || y >= MAX_Y) return Block.AIR;
        return blocks[idx(x, y, z)] & 0xFFFF;
    }

    public void set(int x, int y, int z, int id) {
        if (y < MIN_Y || y >= MAX_Y) return;
        blocks[idx(x, y, z)] = (short) id;
        meta[idx(x, y, z)] = 0;
        if (id != Block.AIR) {
            if ((solidSecMask | nonCubeSecMask) == 0) {
                minY = y; maxY = y;
            } else {
                if (y > maxY) maxY = y;
                if (y < minY) minY = y;
            }
            int bit = 1 << ((y - MIN_Y) >> 4);
            if (Block.render[id] == Block.R_CUBE) solidSecMask |= bit;
            else nonCubeSecMask |= bit;
        }
    }

    public int getMeta(int x, int y, int z) {
        if (y < MIN_Y || y >= MAX_Y) return 0;
        return meta[idx(x, y, z)] & 0xFF;
    }

    public void setMeta(int x, int y, int z, int m) {
        if (y < MIN_Y || y >= MAX_Y) return;
        meta[idx(x, y, z)] = (byte) m;
    }

    public int getSkyLight(int x, int y, int z) {
        if (y < MIN_Y) return 0;
        if (y >= MAX_Y) return 15;
        return (light[idx(x, y, z)] >>> 4) & 15;
    }

    public void setSkyLight(int x, int y, int z, int v) {
        if (y < MIN_Y || y >= MAX_Y) return;
        int i = idx(x, y, z);
        light[i] = (byte) ((light[i] & 0x0F) | ((v & 15) << 4));
    }

    public int getBlockLight(int x, int y, int z) {
        if (y < MIN_Y || y >= MAX_Y) return 0;
        return light[idx(x, y, z)] & 15;
    }

    public void setBlockLight(int x, int y, int z, int v) {
        if (y < MIN_Y || y >= MAX_Y) return;
        int i = idx(x, y, z);
        light[i] = (byte) ((light[i] & 0xF0) | (v & 15));
    }

    public int getBiome(int x, int z) { return biomes[(z << 4) | x] & 0xFF; }
    public void setBiome(int x, int z, int b) { biomes[(z << 4) | x] = (byte) b; }

    public void recomputeBounds() {
        int lo = H, hi = -1, sMask = 0, ncMask = 0;
        for (int iy = 0; iy < H; iy++) {
            int base = iy << 8;
            int secBit = 1 << (iy >> 4);
            boolean any = false;
            for (int i = 0; i < 256; i++) {
                int id = blocks[base + i] & 0xFFFF;
                if (id == 0) continue;
                any = true;
                if (Block.render[id] == Block.R_CUBE) sMask |= secBit;
                else ncMask |= secBit;
            }
            if (any) {
                if (iy < lo) lo = iy;
                hi = iy;
            }
        }
        if (hi < 0) {
            minY = MIN_Y; maxY = MIN_Y; solidSecMask = 0; nonCubeSecMask = 0;
        } else {
            minY = lo + MIN_Y; maxY = hi + MIN_Y; solidSecMask = sMask; nonCubeSecMask = ncMask;
        }
    }

    public int topY(int x, int z) {
        for (int y = Math.min(MAX_Y - 1, maxY + 1); y >= MIN_Y; y--) {
            if (get(x, y, z) != Block.AIR) return y;
        }
        return MIN_Y;
    }

    /** Fast local sunlight + emissive block light initialization (safe on background worker thread). */
    public void initLocalLight() { initLocalLight(0); }

    public void initLocalLight(boolean isNether) { initLocalLight(isNether ? 1 : 0); }

    public void initLocalLight(int dimension) {
        if (dimension == 2) {
            java.util.Arrays.fill(light, (byte) 0xF0);
            int topIY = Math.max(0, Math.min(H - 1, (maxY - MIN_Y) + 1));
            for (int iy = 0; iy <= topIY; iy++) {
                int base = iy << 8;
                for (int i = 0; i < 256; i++) {
                    int bid = blocks[base + i] & 0xFFFF;
                    int em = Block.lightEmission(bid, meta[base + i] & 0xFF);
                    if (em != 0) light[base + i] = (byte) (0xF0 | (em & 15));
                }
            }
            for (int pass = 0; pass < 15; pass++) {
                for (int iy = topIY - 1; iy >= 1; iy--) {
                    int yBase = iy << 8;
                    for (int z = 0; z < 16; z++) {
                        int zBase = yBase | (z << 4);
                        for (int x = 0; x < 16; x++) {
                            int i = zBase | x;
                            int op = Block.opacity[blocks[i] & 0xFFFF];
                            if (op >= 15) continue;
                            int bl = light[i] & 15;
                            int dec = Math.max(1, op);
                            if (x > 0) bl = Math.max(bl, (light[i - 1] & 15) - dec);
                            if (x < 15) bl = Math.max(bl, (light[i + 1] & 15) - dec);
                            if (z > 0) bl = Math.max(bl, (light[i - 16] & 15) - dec);
                            if (z < 15) bl = Math.max(bl, (light[i + 16] & 15) - dec);
                            bl = Math.max(bl, (light[i + 256] & 15) - dec);
                            bl = Math.max(bl, (light[i - 256] & 15) - dec);
                            light[i] = (byte) (0xF0 | bl);
                        }
                    }
                }
            }
            lit = true;
            return;
        }
        if (dimension == 1) {
            java.util.Arrays.fill(light, (byte) 0);
            int startIY = -MIN_Y;
            int endIY = -MIN_Y + 127;
            for (int iy = startIY; iy <= endIY; iy++) {
                int base = iy << 8;
                for (int i = 0; i < 256; i++) {
                    int bid = blocks[base + i] & 0xFFFF;
                    int em = Block.lightEmission(bid, meta[base + i] & 0xFF);
                    if (em != 0) light[base + i] = (byte) (em & 15);
                }
            }
            for (int pass = 0; pass < 15; pass++) {
                for (int iy = endIY - 1; iy >= startIY + 1; iy--) {
                    int yBase = iy << 8;
                    for (int z = 0; z < 16; z++) {
                        int zBase = yBase | (z << 4);
                        for (int x = 0; x < 16; x++) {
                            int i = zBase | x;
                            int op = Block.opacity[blocks[i] & 0xFFFF];
                            if (op >= 15) continue;
                            int bl = light[i] & 15;
                            int dec = Math.max(1, op);
                            if (x > 0) bl = Math.max(bl, (light[i - 1] & 15) - dec);
                            if (x < 15) bl = Math.max(bl, (light[i + 1] & 15) - dec);
                            if (z > 0) bl = Math.max(bl, (light[i - 16] & 15) - dec);
                            if (z < 15) bl = Math.max(bl, (light[i + 16] & 15) - dec);
                            bl = Math.max(bl, (light[i + 256] & 15) - dec);
                            bl = Math.max(bl, (light[i - 256] & 15) - dec);
                            light[i] = (byte) bl;
                        }
                    }
                }
            }
            lit = true;
            return;
        }
        int topIY = Math.max(0, Math.min(H - 1, (maxY - MIN_Y) + 1));
        if (topIY + 1 < H) {
            java.util.Arrays.fill(light, (topIY + 1) << 8, SIZE, (byte) 0xF0);
        }
        boolean hasEmissive = false;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int sl = 15;
                for (int iy = topIY; iy >= 0; iy--) {
                    int i = (iy << 8) | (z << 4) | x;
                    int id = blocks[i] & 0xFFFF;
                    // Sweep downward so a detached chain in an older chunk is removed in one pass.
                    if (id == Block.CAVE_VINES && !Block.vineSupport(get(x,iy+MIN_Y+1,z))) {
                        blocks[i] = 0;
                        meta[i] = 0;
                        id = Block.AIR;
                        modified = true;
                    }
                    int op = Block.opacity[id];
                    if (op >= 15) sl = 0;
                    else if (op > 0) sl = Math.max(0, sl - op);
                    int em = Block.lightEmission(id, meta[i] & 0xFF);
                    if (em != 0) hasEmissive = true;
                    light[i] = (byte) ((sl << 4) | (em & 15));
                }
            }
        }
        // Deep horizontal + vertical light diffusion (up to 15 passes when emissive blocks exist so block light reaches full radius)
        int diffTop = Math.min(H - 2, topIY);
        int owPasses = hasEmissive ? 15 : 7;
        for (int pass = 0; pass < owPasses; pass++) {
            for (int iy = diffTop; iy >= 1; iy--) {
                int yBase = iy << 8;
                for (int z = 0; z < 16; z++) {
                    int zBase = yBase | (z << 4);
                    for (int x = 0; x < 16; x++) {
                        int i = zBase | x;
                        int id = blocks[i] & 0xFFFF;
                        int op = Block.opacity[id];
                        if (op >= 15) continue;
                        int sl = (light[i] >>> 4) & 15;
                        int bl = light[i] & 15;
                        int dec = Math.max(1, op);
                        if (x > 0) { int n = light[i - 1]; sl = Math.max(sl, ((n >>> 4) & 15) - dec); bl = Math.max(bl, (n & 15) - dec); }
                        if (x < 15) { int n = light[i + 1]; sl = Math.max(sl, ((n >>> 4) & 15) - dec); bl = Math.max(bl, (n & 15) - dec); }
                        if (z > 0) { int n = light[i - 16]; sl = Math.max(sl, ((n >>> 4) & 15) - dec); bl = Math.max(bl, (n & 15) - dec); }
                        if (z < 15) { int n = light[i + 16]; sl = Math.max(sl, ((n >>> 4) & 15) - dec); bl = Math.max(bl, (n & 15) - dec); }
                        int nu = light[i + 256]; sl = Math.max(sl, ((nu >>> 4) & 15) - dec); bl = Math.max(bl, (nu & 15) - dec);
                        int nd = light[i - 256]; sl = Math.max(sl, ((nd >>> 4) & 15) - dec); bl = Math.max(bl, (nd & 15) - dec);
                        light[i] = (byte) ((sl << 4) | bl);
                    }
                }
            }
        }
        lit = true;
    }

    // Face directions: 0=-Y(down), 1=+Y(up), 2=-Z(north), 3=+Z(south), 4=-X(west), 5=+X(east)
    static final int[] DX = {0, 0, 0, 0, -1, 1};
    static final int[] DY = {-1, 1, 0, 0, 0, 0};
    static final int[] DZ = {0, 0, -1, 1, 0, 0};
    static final float[] FACE_SHADE = {0.58f, 1.0f, 0.85f, 0.85f, 0.74f, 0.74f};

    static final float[][][] FACE_VERTS = {
            {{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}}, // 0: -Y
            {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}}, // 1: +Y
            {{1, 1, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}}, // 2: -Z
            {{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}}, // 3: +Z
            {{0, 1, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}}, // 4: -X
            {{1, 1, 1}, {1, 0, 1}, {1, 0, 0}, {1, 1, 0}}, // 5: +X
    };
    static final float[][] FACE_UV = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};

    static final int[][][] AO_AXIS = {
            {{1, 0, 0}, {0, 0, 1}}, // -Y
            {{1, 0, 0}, {0, 0, 1}}, // +Y
            {{1, 0, 0}, {0, 1, 0}}, // -Z
            {{1, 0, 0}, {0, 1, 0}}, // +Z
            {{0, 0, 1}, {0, 1, 0}}, // -X
            {{0, 0, 1}, {0, 1, 0}}, // +X
    };
    private static final int[][][] AO_SIGNS = new int[6][4][2];
    static {
        for (int f = 0; f < 6; f++) {
            int[] axU = AO_AXIS[f][0], axV = AO_AXIS[f][1];
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                AO_SIGNS[f][i][0] = axU[0] != 0 ? (fv[0] > 0.5f ? 1 : -1) : (axU[1] != 0 ? (fv[1] > 0.5f ? 1 : -1) : (fv[2] > 0.5f ? 1 : -1));
                AO_SIGNS[f][i][1] = axV[0] != 0 ? (fv[0] > 0.5f ? 1 : -1) : (axV[1] != 0 ? (fv[1] > 0.5f ? 1 : -1) : (fv[2] > 0.5f ? 1 : -1));
            }
        }
    }

    // Fast 3x3 chunk array sampling (lx, lz can be -1..16)
    private static boolean hasChunk(Chunk[] nb, int lx, int lz) {
        int ox = (lx < 0) ? 0 : (lx >= 16 ? 2 : 1);
        int oz = (lz < 0) ? 0 : (lz >= 16 ? 2 : 1);
        return nb[oz * 3 + ox] != null;
    }

    private static int sampleBlock(Chunk[] nb, int lx, int y, int lz) {
        if (y < MIN_Y || y >= MAX_Y) return Block.AIR;
        int ox = (lx < 0) ? 0 : (lx >= 16 ? 2 : 1);
        int oz = (lz < 0) ? 0 : (lz >= 16 ? 2 : 1);
        Chunk c = nb[oz * 3 + ox];
        if (c == null) return Block.AIR;
        return c.blocks[((y - MIN_Y) << 8) | ((lz & 15) << 4) | (lx & 15)] & 0xFFFF;
    }

    private static int sampleMeta(Chunk[] nb, int lx, int y, int lz) {
        if (y < MIN_Y || y >= MAX_Y) return 0;
        int ox = (lx < 0) ? 0 : (lx >= 16 ? 2 : 1);
        int oz = (lz < 0) ? 0 : (lz >= 16 ? 2 : 1);
        Chunk c = nb[oz * 3 + ox];
        if (c == null) return 0;
        return c.meta[((y - MIN_Y) << 8) | ((lz & 15) << 4) | (lx & 15)] & 0xFF;
    }

    private static int sampleSky(Chunk[] nb, int lx, int y, int lz) {
        if (y < MIN_Y) return 0;
        if (y >= MAX_Y) return 15;
        int ox = (lx < 0) ? 0 : (lx >= 16 ? 2 : 1);
        int oz = (lz < 0) ? 0 : (lz >= 16 ? 2 : 1);
        Chunk c = nb[oz * 3 + ox];
        if (c == null) return 15;
        return (c.light[((y - MIN_Y) << 8) | ((lz & 15) << 4) | (lx & 15)] >>> 4) & 15;
    }

    private static int sampleBlk(Chunk[] nb, int lx, int y, int lz) {
        if (y < MIN_Y || y >= MAX_Y) return 0;
        int ox = (lx < 0) ? 0 : (lx >= 16 ? 2 : 1);
        int oz = (lz < 0) ? 0 : (lz >= 16 ? 2 : 1);
        Chunk c = nb[oz * 3 + ox];
        if (c == null) return 0;
        return c.light[((y - MIN_Y) << 8) | ((lz & 15) << 4) | (lx & 15)] & 15;
    }

    private static boolean isOpaqueForRender(int id, boolean fancy) {
        if (Block.opaque[id]) return true;
        return !fancy && Block.isLeaves(id);
    }

    private static boolean shouldShowFace(int id, int nid, boolean fancy) {
        if (nid == Block.AIR) return true;
        if (id == Block.GLASS || id == Block.ICE) return nid != id && !isOpaqueForRender(nid, fancy);
        if (Block.isLiquid(id)) return nid != id && !isOpaqueForRender(nid, fancy);
        if (!fancy && Block.isLeaves(id) && Block.isLeaves(nid)) return false;
        return !isOpaqueForRender(nid, fancy);
    }

    private static int blockTint(int id, int face, int biome) {
        int t = Block.tint[id];
        if (t == Block.TINT_NONE) return 0xFFFFFF;
        if (id == Block.GRASS && face != 1) return 0xFFFFFF;
        switch (t) {
            case Block.TINT_GRASS: return WorldGen.grassTint(biome);
            case Block.TINT_FOLIAGE: return WorldGen.foliageTint(biome);
            case Block.TINT_BIRCH: return Textures.BIRCH;
            case Block.TINT_SPRUCE: return Textures.SPRUCE;
            case Block.TINT_WATER: return Textures.WATER;
            default: return 0xFFFFFF;
        }
    }

    private static int sampleBiome(Chunk c, Chunk[] nb, int lx, int lz) {
        int ox = (lx < 0) ? 0 : (lx >= 16 ? 2 : 1);
        int oz = (lz < 0) ? 0 : (lz >= 16 ? 2 : 1);
        Chunk tc = (nb != null) ? nb[oz * 3 + ox] : null;
        if (tc == null) tc = c;
        return tc.biomes[((lz & 15) << 4) | (lx & 15)] & 0xFF;
    }

    private static int blendedTint(Chunk c, Chunk[] nb, int lx, int lz, int id, int face, int biome, int radius) {
        int t = Block.tint[id];
        if (radius <= 0 || t == Block.TINT_NONE || (id == Block.GRASS && face != 1)) return blockTint(id, face, biome);
        if (t != Block.TINT_GRASS && t != Block.TINT_FOLIAGE) return blockTint(id, face, biome);
        int r = Math.min(7, radius);
        int sumR = 0, sumG = 0, sumB = 0, cnt = 0;
        for (int oz = -r; oz <= r; oz++) {
            for (int ox = -r; ox <= r; ox++) {
                int b = sampleBiome(c, nb, lx + ox, lz + oz);
                int col = (t == Block.TINT_GRASS) ? WorldGen.grassTint(b) : WorldGen.foliageTint(b);
                sumR += (col >> 16) & 255;
                sumG += (col >> 8) & 255;
                sumB += col & 255;
                cnt++;
            }
        }
        return cnt == 0 ? blockTint(id, face, biome) : ((sumR / cnt) << 16) | ((sumG / cnt) << 8) | (sumB / cnt);
    }

    /** Build chunk mesh buffers off-thread (or synchronously) with greedy meshing + smooth AO. */
    public static BuiltMesh buildMeshOffThread(Chunk c, Chunk[] nb, int smoothMode, boolean fancy, int version) {
        return buildMeshOffThread(c, nb, smoothMode, fancy, version, Settings.biomeBlend);
    }

    private static final float[] AO_CURVE_MAX = {1.00f, 0.84f, 0.70f, 0.56f};
    private static final float[] AO_CURVE_MIN = {1.00f, 0.90f, 0.80f, 0.72f};

    private static float aoWeight(int id) {
        if (Block.isLeaves(id)) return 0.36f; // Gentle dappled foliage occlusion
        return Block.opaque[id] ? 1.0f : 0.0f;
    }

    private static float evalCornerAO(int b1, int b2, int bc, int smoothMode) {
        float w1 = aoWeight(b1), w2 = aoWeight(b2), wc = aoWeight(bc);
        float occ = (w1 >= 0.99f && w2 >= 0.99f) ? 3.0f : Math.min(3.0f, w1 + w2 + wc);
        float[] curve = smoothMode == 2 ? AO_CURVE_MAX : AO_CURVE_MIN;
        int idx = Math.min(2, (int) occ);
        float frac = occ - idx;
        return curve[idx] + (curve[idx + 1] - curve[idx]) * frac;
    }

    public static BuiltMesh buildMeshOffThread(Chunk c, Chunk[] nb, int smoothMode, boolean fancy, int version, int biomeBlend) {
        Scratch sc = SCRATCH.get();
        sc.solid.reset();
        sc.cutout.reset();
        sc.trans.reset();

        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        int minIY = Math.max(0, c.minY - MIN_Y);
        int topIY = Math.max(0, Math.min(H - 1, (c.maxY - MIN_Y) + 1));
        int solidMask = c.solidSecMask, nonCubeMask = c.nonCubeSecMask;
        boolean smooth = smoothMode > 0;

        // 1. Greedy-meshed standard solid/cutout/translucent cubes per face direction
        long[] mask = sc.mask;
        if (solidMask != 0) for (int f = 0; f < 6; f++) {
            int dx = DX[f], dy = DY[f], dz = DZ[f];
            boolean yAxis = (f == 0 || f == 1);
            boolean zAxis = (f == 2 || f == 3);
            int sStart = yAxis ? minIY : 0;
            int sEnd = yAxis ? (topIY + 1) : 16;
            int uMax = 16;
            int vStart = yAxis ? 0 : minIY;
            int vMax = yAxis ? 16 : (topIY + 1);

            for (int s = sStart; s < sEnd; s++) {
                // Skip bottom bedrock face at y=-64 and empty 16-high sections!
                if (f == 0 && s == 0) continue;
                if (yAxis && (solidMask & (1 << (s >> 4))) == 0) continue;

                boolean anyInMask = false;
                for (int v = vStart; v < vMax; v++) {
                    int rowOff = v * uMax;
                    if (!yAxis && (solidMask & (1 << (v >> 4))) == 0) {
                        java.util.Arrays.fill(mask, rowOff, rowOff + uMax, 0L);
                        continue;
                    }
                    for (int u = 0; u < uMax; u++) {
                        int lx = yAxis ? u : (zAxis ? u : s);
                        int iy = yAxis ? s : v;
                        int ly = iy + MIN_Y;
                        int lz = yAxis ? v : (zAxis ? s : u);
                        int bi = (iy << 8) | (lz << 4) | lx;
                        int id = c.blocks[bi] & 0xFFFF;
                        if (id == Block.AIR || Block.render[id] != Block.R_CUBE) {
                            mask[rowOff + u] = 0;
                            continue;
                        }
                        int nx = lx + dx, ny = ly + dy, nz = lz + dz;
                        int nid = sampleBlock(nb, nx, ny, nz);
                        if (!shouldShowFace(id, nid, fancy)) {
                            mask[rowOff + u] = 0;
                            continue;
                        }
                        int m = c.meta[bi] & 0xFF;
                        int frontFace = (id == Block.DISPENSER || (id == Block.DROPPER || id == Variants.CRAFTER))
                                ? Math.min(5, m & 7)
                                : (Block.facing[id] ? (2 + (m & 3)) : -1);
                        int texId = (f == frontFace) ? Block.frontTex[id] : Block.tex[id][f];
                        if(id==Block.TRIAL_SPAWNER && f>0)
                            texId=Block.trialTiles[((m&64)!=0?2:0)+((m&128)!=0?1:0)][f==1?0:1];
                        if(id==Block.VAULT)
                            texId=Block.vaultTiles[((m&8)!=0?2:0)+((m&16)==0?1:0)][f==frontFace?3:Math.min(f,2)];
                        if (id == Block.BARREL && f == 1 && (m & 4) != 0) texId = Block.texBarrelOpen;
                        if (id == Block.CHISELED_BOOKSHELF && f == frontFace && (m & 4) != 0) texId = Block.texChiseledBookshelfOcc;
                        if (Variants.bulb(id)) texId=Variants.BULB_TILES[Variants.stage(id)][m & 3];
                        int biome = c.biomes[(lz << 4) | lx] & 0xFF;
                        if(id==Block.GRASS && f>=2)texId=Block.grassSide[biome];
                        int tint = blendedTint(c, nb, lx, lz, id, f, biome, biomeBlend);
                        int layer = (!fancy && Block.isLeaves(id)) ? Block.L_SOLID : Block.layer[id];

                        // Evaluate smooth 1.21.1 AO & 16x sub-level vertex light interpolation (0..240)
                        boolean uniform = true;
                        int sl0, bl0;
                        if (smooth) {
                            int[] axU = AO_AXIS[f][0], axV = AO_AXIS[f][1];
                            for (int i = 0; i < 4; i++) {
                                int su = AO_SIGNS[f][i][0];
                                int sv = AO_SIGNS[f][i][1];
                                int s1x = nx + axU[0] * su, s1y = ny + axU[1] * su, s1z = nz + axU[2] * su;
                                int s2x = nx + axV[0] * sv, s2y = ny + axV[1] * sv, s2z = nz + axV[2] * sv;
                                int cx2 = nx + axU[0] * su + axV[0] * sv;
                                int cy2 = ny + axU[1] * su + axV[1] * sv;
                                int cz2 = nz + axU[2] * su + axV[2] * sv;

                                int b1 = sampleBlock(nb, s1x, s1y, s1z);
                                int b2 = sampleBlock(nb, s2x, s2y, s2z);
                                int bc = sampleBlock(nb, cx2, cy2, cz2);
                                boolean o1 = Block.opaque[b1] && !Block.isLeaves(b1);
                                boolean o2 = Block.opaque[b2] && !Block.isLeaves(b2);
                                boolean oc = Block.opaque[bc] && !Block.isLeaves(bc);
                                sc.ao[i] = evalCornerAO(b1, b2, bc, smoothMode);

                                int sl = sampleSky(nb, nx, ny, nz) * 16, bl = sampleBlk(nb, nx, ny, nz) * 16, cnt = 1;
                                if (!o1) { sl += sampleSky(nb, s1x, s1y, s1z) * 16; bl += sampleBlk(nb, s1x, s1y, s1z) * 16; cnt++; }
                                if (!o2) { sl += sampleSky(nb, s2x, s2y, s2z) * 16; bl += sampleBlk(nb, s2x, s2y, s2z) * 16; cnt++; }
                                if ((!o1 || !o2) && !oc) { sl += sampleSky(nb, cx2, cy2, cz2) * 16; bl += sampleBlk(nb, cx2, cy2, cz2) * 16; cnt++; }
                                int skyAvg = sl / cnt;
                                sc.sky[i] = skyAvg;
                                sc.blk[i] = bl / cnt;
                            }
                            uniform = (sc.ao[0] == sc.ao[1] && sc.ao[0] == sc.ao[2] && sc.ao[0] == sc.ao[3]
                                    && sc.sky[0] == sc.sky[1] && sc.sky[0] == sc.sky[2] && sc.sky[0] == sc.sky[3]
                                    && sc.blk[0] == sc.blk[1] && sc.blk[0] == sc.blk[2] && sc.blk[0] == sc.blk[3]
                                    && (sc.sky[0] & 15) == 0 && (sc.blk[0] & 15) == 0);
                            sl0 = sc.sky[0] >> 4; bl0 = sc.blk[0] >> 4;
                        } else {
                            sl0 = sampleSky(nb, nx, ny, nz);
                            bl0 = sampleBlk(nb, nx, ny, nz);
                            sc.ao[0] = 1f;
                        }

                        if (!uniform) {
                            // Emit 1x1 smooth-shaded quad directly (preserves exact AO corner interpolation)
                            mask[rowOff + u] = 0;
                            GL.VB vb = layer == Block.L_SOLID ? sc.solid : (layer == Block.L_CUTOUT ? sc.cutout : sc.trans);
                            emitSmoothFace(vb, bx0 + lx, ly, bz0 + lz, f, texId, tint, sc.ao, sc.sky, sc.blk);
                        } else {
                            // Pack greedy merge key: layer(2) | tex(12) | sky(4) | blk(4) | aoCode(4) | tint(24) | present(1)
                            int aoCode = (int) Math.round(sc.ao[0] * 15f) & 15;
                            long key = 1L
                                    | ((long) (layer & 3) << 1)
                                    | ((long) (texId & 4095) << 3)
                                    | ((long) (sl0 & 15) << 15)
                                    | ((long) (bl0 & 15) << 19)
                                    | ((long) aoCode << 23)
                                    | ((long) (tint & 0xFFFFFF) << 27);
                            mask[rowOff + u] = key;
                            anyInMask = true;
                        }
                    }
                }

                if (!anyInMask) continue;

                // Greedy 2D merge over mask[vMax][uMax]
                for (int v = vStart; v < vMax; v++) {
                    int rowOff = v * uMax;
                    for (int u = 0; u < uMax; ) {
                        long key = mask[rowOff + u];
                        if (key == 0) { u++; continue; }

                        int w = 1;
                        while (u + w < uMax && mask[rowOff + u + w] == key) w++;

                        int h = 1;
                        outer:
                        while (v + h < vMax) {
                            int r2 = (v + h) * uMax;
                            for (int k = 0; k < w; k++) {
                                if (mask[r2 + u + k] != key) break outer;
                            }
                            h++;
                        }

                        // Clear merged region
                        for (int dy2 = 0; dy2 < h; dy2++) {
                            int r2 = (v + dy2) * uMax;
                            for (int dx2 = 0; dx2 < w; dx2++) mask[r2 + u + dx2] = 0;
                        }

                        // Unpack key & emit merged quad
                        int layer = (int) ((key >>> 1) & 3);
                        int texId = (int) ((key >>> 3) & 4095);
                        int sl = (int) ((key >>> 15) & 15);
                        int bl = (int) ((key >>> 19) & 15);
                        float aoF = ((key >>> 23) & 15) / 15f;
                        int tint = (int) ((key >>> 27) & 0xFFFFFF);

                        GL.VB vb = layer == Block.L_SOLID ? sc.solid : (layer == Block.L_CUTOUT ? sc.cutout : sc.trans);
                        emitGreedyFace(vb, bx0, bz0, f, s, u, v, w, h, texId, tint, aoF, sl, bl);
                        u += w;
                    }
                }
            }
        }

        // 2. Non-cube blocks (cross plants, torches, cacti, liquids, dynamic entities & custom 3D workstations)
        int[] tmpChests = null, tmpShulkers = null, tmpHeads = null, tmpBeds = null, tmpSigns = null, tmpBells = null, tmpSculk = null, tmpCampfires = null;
        int chestCount = 0, shulkerCount = 0, headCount = 0, bedCount = 0, signCount = 0, bellCount = 0, sculkCount = 0, campfireCount = 0;
        if (nonCubeMask != 0) for (int iy = minIY; iy <= topIY; iy++) {
            if ((nonCubeMask & (1 << (iy >> 4))) == 0) { iy = ((iy >> 4) + 1) * 16 - 1; continue; }
            int y = iy + MIN_Y;
            int yBase = iy << 8;
            for (int z = 0; z < 16; z++) {
                int zBase = yBase | (z << 4);
                for (int x = 0; x < 16; x++) {
                    int id = c.blocks[zBase | x] & 0xFFFF;
                    if (id == Block.AIR) continue;
                    int r = Block.render[id];
                    if (r == Block.R_CUBE) continue;
                    if (r == Block.R_CHEST) {
                        if (tmpChests == null) tmpChests = new int[8];
                        else if (chestCount >= tmpChests.length) tmpChests = java.util.Arrays.copyOf(tmpChests, tmpChests.length * 2);
                        tmpChests[chestCount++] = zBase | x;
                        continue;
                    }
                    if (r == Block.R_SHULKER_BOX) {
                        if (tmpShulkers == null) tmpShulkers = new int[4];
                        else if (shulkerCount >= tmpShulkers.length) tmpShulkers = java.util.Arrays.copyOf(tmpShulkers, tmpShulkers.length * 2);
                        tmpShulkers[shulkerCount++] = zBase | x;
                        continue;
                    }
                    if (r == Block.R_MOB_HEAD) {
                        if (tmpHeads == null) tmpHeads = new int[4];
                        else if (headCount >= tmpHeads.length) tmpHeads = java.util.Arrays.copyOf(tmpHeads, tmpHeads.length * 2);
                        tmpHeads[headCount++] = zBase | x;
                        continue;
                    }
                    if (r == Block.R_BED) {
                        if (tmpBeds == null) tmpBeds = new int[4];
                        else if (bedCount >= tmpBeds.length) tmpBeds = java.util.Arrays.copyOf(tmpBeds, tmpBeds.length * 2);
                        tmpBeds[bedCount++] = zBase | x;
                        continue;
                    }
                    if(Variants.banner(id)){
                        int m=c.meta[zBase|x]&7;
                        int sl=sampleSky(nb,x,y,z)<<4, bl=sampleBlk(nb,x,y,z)<<4;
                        if(m<4)emitRotPixelBoxVB(sc.solid,bx0+x,y,bz0+z,m,0.46f,0,0.47f,0.08f,1,0.08f,Block.tex[Block.OAK_PLANKS][2],sl,bl,1);
                        emitRotBoxVB(sc.solid,bx0+x,y,bz0+z,m&3,0.16f,0.15f,m<4?0.42f:0.91f,0.68f,0.85f,0.045f,
                                Block.tex[id][2],0,0,1,1,sl,bl,1);
                        continue;
                    }
                    if (r == Block.R_SIGN) {
                        if (tmpSigns == null) tmpSigns = new int[4];
                        else if (signCount >= tmpSigns.length) tmpSigns = java.util.Arrays.copyOf(tmpSigns, tmpSigns.length * 2);
                        tmpSigns[signCount++] = zBase | x;
                        continue;
                    }
                    int lyr = Block.layer[id];
                    GL.VB vb = lyr == Block.L_SOLID ? sc.solid : (lyr == Block.L_CUTOUT ? sc.cutout : sc.trans);
                    int biome = c.biomes[(z << 4) | x] & 0xFF;
                    int meta = c.meta[zBase | x] & 0xFF;
                    if(id==Variants.POT){
                        int sl=sampleSky(nb,x,y,z)<<4,bl=sampleBlk(nb,x,y,z)<<4;
                        emitRotBoxVB(sc.solid,bx0+x,y,bz0+z,0,0.3125f,0,0.3125f,0.375f,0.375f,0.375f,
                                Block.tex[Block.TERRACOTTA][2],0,0,0.375f,0.375f,sl,bl,1);
                        emitRotPixelBoxVB(sc.solid,bx0+x,y,bz0+z,0,0.35f,0.375f,0.35f,0.3f,0.01f,0.3f,
                                Block.tex[Block.DIRT][2],sl,bl,1);
                        int plant=Variants.potted(meta);
                        if(plant!=0)emitCross(sc.cutout,c,nb,bx0,bz0,x,y,z,plant,biome,biomeBlend,true);
                    } else if (r == Block.R_CROSS) {
                        emitCross(vb, c, nb, bx0, bz0, x, y, z, id, biome, biomeBlend);
                        if (Block.isWaterlogged(id)) {
                            emitLiquid(sc.trans, nb, bx0, bz0, x, y, z, Block.WATER, 0, biome, fancy);
                        }
                    }
                    else if (r == Block.R_TORCH) emitTorch(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_CACTUS) emitCactus(vb, nb, bx0, bz0, x, y, z, id, fancy);
                    else if (r == Block.R_LIQUID) emitLiquid(vb, nb, bx0, bz0, x, y, z, id, meta, biome, fancy);
                    else if (r == Block.R_PORTAL) emitPortal(vb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_FIRE) emitFire(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_CAKE) emitCake(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_DOOR) emitDoor(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_BELL) {
                        if (tmpBells == null) tmpBells = new int[4];
                        else if (bellCount >= tmpBells.length) tmpBells = java.util.Arrays.copyOf(tmpBells, tmpBells.length * 2);
                        tmpBells[bellCount++] = zBase | x;
                        emitBellFrame(vb, nb, bx0, bz0, x, y, z, meta);
                    }
                    else if (r == Block.R_BREWING_STAND) emitBrewingStand(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_GRINDSTONE) emitGrindstone(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_STONECUTTER) emitStonecutter(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_LECTERN) emitLectern(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_LANTERN) emitLantern(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_COMPOSTER) emitComposter(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_DIRT_PATH) emitDirtPath(vb, sc, nb, bx0, bz0, x, y, z, id, smooth, smoothMode, fancy);
                    else if (r == Block.R_END_PORTAL_FRAME) emitEndPortalFrame(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_END_PORTAL) emitEndPortal(vb, bx0, bz0, x, y, z);
                    else if (r == Block.R_ENCHANTING_TABLE) emitEnchantingTable(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_LILY_PAD) emitLilyPad(vb, c, nb, bx0, bz0, x, y, z, id, biome, biomeBlend);
                    else if (r == Block.R_IRON_BARS) emitIronBars(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_PANE) emitGlassPane(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_REDSTONE_WIRE) emitRedstoneWire(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_REDSTONE_TORCH) emitTorch(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_LEVER) emitLever(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_BUTTON) emitButton(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_REPEATER) emitRepeater(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_COMPARATOR) emitComparator(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_PISTON) emitPiston(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_PISTON_HEAD) emitPistonHead(vb, nb, bx0, bz0, x, y, z, meta);
                    else if (r == Block.R_OBSERVER) emitObserver(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_TRAPDOOR) emitTrapdoor(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_PRESSURE_PLATE) emitPressurePlate(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_FENCE) emitFence(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_RAIL) emitRail(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_LADDER || r == Block.R_VINE) emitWallSheet(vb, c, nb, bx0, bz0, x, y, z, id, meta, biome, biomeBlend);
                    else if (r == Block.R_GLOW_LICHEN) emitGlowLichen(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_DRIPSTONE) emitDripstone(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_CAVE_VINES) emitCaveVines(vb, c, nb, bx0, bz0, x, y, z, id, meta, biome, biomeBlend);
                    else if (r == Block.R_AZALEA) emitAzalea(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_SCULK_SLAB) {
                        if (Variants.sensor(id)) {
                            if (tmpSculk == null) tmpSculk = new int[4];
                            else if (sculkCount >= tmpSculk.length) tmpSculk = java.util.Arrays.copyOf(tmpSculk, tmpSculk.length * 2);
                            tmpSculk[sculkCount++] = zBase | x;
                            emitSculkSlab(vb, nb, bx0, bz0, x, y, z, id);
                        } else if (id == Block.SCULK_SHRIEKER) {
                            emitSculkShrieker(vb, nb, bx0, bz0, x, y, z, id);
                        } else {
                            emitSculkSlab(vb, nb, bx0, bz0, x, y, z, id);
                        }
                    }
                    else if (r == Block.R_TALL_GRASS) emitTallGrass(vb, c, nb, bx0, bz0, x, y, z, id, meta, biome, biomeBlend);
                    else if (r == Block.R_ANVIL) emitAnvil(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_DRAGON_EGG) emitDragonEgg(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_SNOW_LAYER) emitSnowLayer(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_CAMPFIRE) {
                        if (tmpCampfires == null) tmpCampfires = new int[4];
                        else if (campfireCount >= tmpCampfires.length) tmpCampfires = java.util.Arrays.copyOf(tmpCampfires, tmpCampfires.length * 2);
                        tmpCampfires[campfireCount++] = zBase | x;
                        emitCampfire(vb, nb, bx0, bz0, x, y, z, id, meta);
                    }
                    else if (r == Block.R_STAIRS) emitStairs(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_SLAB) emitSlab(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_WALL) emitWall(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_CARPET) emitCarpet(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_CANDLE) emitCandle(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_ROD) emitRod(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_CAULDRON) emitCauldron(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_FENCE_GATE) emitFenceGate(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_HOPPER) emitHopper(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_BEACON) emitBeacon(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_CONDUIT) emitConduit(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_TRIPWIRE_HOOK) emitTripwireHook(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_TRIPWIRE) emitTripwire(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_SCAFFOLDING) emitScaffolding(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_DAYLIGHT_DETECTOR) emitDaylightDetector(vb, nb, bx0, bz0, x, y, z, id, meta);
                    else if (r == Block.R_DECORATED_POT) emitDecoratedPot(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_HEAVY_CORE) emitHeavyCore(vb, nb, bx0, bz0, x, y, z, id);
                    else if (r == Block.R_SEA_PICKLE) emitSeaPickle(vb, nb, bx0, bz0, x, y, z, id, meta);
                }
            }
        }

        // Copy scratch buffers to compact direct ByteBuffers for GPU upload on main thread
        BuiltMesh bm = new BuiltMesh(c, version);
        bm.chests = chestCount == 0 ? new int[0] : java.util.Arrays.copyOf(tmpChests, chestCount);
        bm.shulkers = shulkerCount == 0 ? new int[0] : java.util.Arrays.copyOf(tmpShulkers, shulkerCount);
        bm.heads = headCount == 0 ? new int[0] : java.util.Arrays.copyOf(tmpHeads, headCount);
        bm.beds = bedCount == 0 ? new int[0] : java.util.Arrays.copyOf(tmpBeds, bedCount);
        bm.signs = signCount == 0 ? new int[0] : java.util.Arrays.copyOf(tmpSigns, signCount);
        bm.bells = bellCount == 0 ? new int[0] : java.util.Arrays.copyOf(tmpBells, bellCount);
        bm.sculkSensors = sculkCount == 0 ? new int[0] : java.util.Arrays.copyOf(tmpSculk, sculkCount);
        bm.campfires = campfireCount == 0 ? new int[0] : java.util.Arrays.copyOf(tmpCampfires, campfireCount);
        bm.solidVerts = sc.solid.verts;
        bm.cutoutVerts = sc.cutout.verts;
        bm.transVerts = sc.trans.verts;
        if (bm.solidVerts > 0) bm.solidBuf = copyToDirect(sc.solid);
        if (bm.cutoutVerts > 0) bm.cutoutBuf = copyToDirect(sc.cutout);
        if (bm.transVerts > 0) bm.transBuf = copyToDirect(sc.trans);
        return bm;
    }

    private static ByteBuffer copyToDirect(GL.VB vb) {
        int bytes = vb.buf.position();
        ByteBuffer dst = MemoryUtil.memAlloc(bytes);
        ByteBuffer src = vb.buf.duplicate();
        src.flip();
        dst.put(src);
        dst.flip();
        return dst;
    }

    public void uploadBuilt(BuiltMesh bm) {
        if (deleted || bm.version != meshVersion) {
            bm.free();
            meshing = false;
            return;
        }
        if (solidMesh == null) solidMesh = new GL.Mesh(LAYOUT, true);
        if (cutoutMesh == null) cutoutMesh = new GL.Mesh(LAYOUT, true);
        if (transMesh == null) transMesh = new GL.Mesh(LAYOUT, true);

        if (bm.solidBuf != null) solidMesh.uploadRaw(bm.solidBuf, bm.solidVerts, true);
        else solidMesh.count = 0;
        if (bm.cutoutBuf != null) cutoutMesh.uploadRaw(bm.cutoutBuf, bm.cutoutVerts, true);
        else cutoutMesh.count = 0;
        if (bm.transBuf != null) transMesh.uploadRaw(bm.transBuf, bm.transVerts, true);
        else transMesh.count = 0;
        if (bm.chests != null) chestPositions = bm.chests;
        if (bm.shulkers != null) shulkerPositions = bm.shulkers;
        if (bm.heads != null) headPositions = bm.heads;
        if (bm.beds != null) bedPositions = bm.beds;
        if (bm.signs != null) signPositions = bm.signs;
        if (bm.bells != null) bellPositions = bm.bells;
        if (bm.sculkSensors != null) sculkSensorPositions = bm.sculkSensors;
        if (bm.campfires != null) campfirePositions = bm.campfires;

        bm.free();
        if (bm.version == meshVersion) dirty = false;
        meshing = false;
    }

    private static void emitSmoothFace(GL.VB vb, int wx, int wy, int wz, int f, int texId, int tint,
                                       float[] ao, int[] sky, int[] blk) {
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        int tr = (tint >> 16) & 255, tg = (tint >> 8) & 255, tb = tint & 255;
        float baseShade = FACE_SHADE[f];
        float d02 = ao[0] + ao[2] + (sky[0] + sky[2] + blk[0] + blk[2]) * 0.0012f;
        float d13 = ao[1] + ao[3] + (sky[1] + sky[3] + blk[1] + blk[3]) * 0.0012f;
        boolean flip = (d02 < d13);
        vb.ensure(4 * VERT_BYTES);
        for (int k = 0; k < 4; k++) {
            int i = flip ? ((k + 1) & 3) : k;
            float[] fv = FACE_VERTS[f][i];
            float s = baseShade * ao[i];
            vb.f(wx + fv[0]).f(wy + fv[1]).f(wz + fv[2])
              .f(FACE_UV[i][0]).f(FACE_UV[i][1])
              .b(tx).b(ty)
              .b((int) (tr * s)).b((int) (tg * s)).b((int) (tb * s)).b(255)
              .b(sky[i]).b(blk[i]);
        }
        vb.verts += 4;
    }

    private static void emitGreedyFace(GL.VB vb, int bx0, int bz0, int f, int s, int u, int v, int w, int h,
                                       int texId, int tint, float aoF, int sl, int bl) {
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        float sh = FACE_SHADE[f] * aoF;
        int r = (int) (((tint >> 16) & 255) * sh);
        int g = (int) (((tint >> 8) & 255) * sh);
        int b = (int) ((tint & 255) * sh);

        float x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3;
        // Micro-overlap epsilon along tangent plane eliminates T-junction sky slivers across chunk borders!
        float e = 0.0005f;
        switch (f) {
            case 0: // -Y: slice=iy, u=x, v=z
                x0 = bx0 + u - e; y0 = s + MIN_Y; z0 = bz0 + v + h + e;
                x1 = bx0 + u - e; y1 = s + MIN_Y; z1 = bz0 + v - e;
                x2 = bx0 + u + w + e; y2 = s + MIN_Y; z2 = bz0 + v - e;
                x3 = bx0 + u + w + e; y3 = s + MIN_Y; z3 = bz0 + v + h + e;
                break;
            case 1: // +Y: slice=iy, u=x, v=z
                x0 = bx0 + u - e; y0 = s + MIN_Y + 1; z0 = bz0 + v - e;
                x1 = bx0 + u - e; y1 = s + MIN_Y + 1; z1 = bz0 + v + h + e;
                x2 = bx0 + u + w + e; y2 = s + MIN_Y + 1; z2 = bz0 + v + h + e;
                x3 = bx0 + u + w + e; y3 = s + MIN_Y + 1; z3 = bz0 + v - e;
                break;
            case 2: // -Z: slice=z, u=x, v=iy
                x0 = bx0 + u + w + e; y0 = v + MIN_Y + h + e; z0 = bz0 + s;
                x1 = bx0 + u + w + e; y1 = v + MIN_Y - e; z1 = bz0 + s;
                x2 = bx0 + u - e; y2 = v + MIN_Y - e; z2 = bz0 + s;
                x3 = bx0 + u - e; y3 = v + MIN_Y + h + e; z3 = bz0 + s;
                break;
            case 3: // +Z: slice=z, u=x, v=iy
                x0 = bx0 + u - e; y0 = v + MIN_Y + h + e; z0 = bz0 + s + 1;
                x1 = bx0 + u - e; y1 = v + MIN_Y - e; z1 = bz0 + s + 1;
                x2 = bx0 + u + w + e; y2 = v + MIN_Y - e; z2 = bz0 + s + 1;
                x3 = bx0 + u + w + e; y3 = v + MIN_Y + h + e; z3 = bz0 + s + 1;
                break;
            case 4: // -X: slice=x, u=z, v=iy
                x0 = bx0 + s; y0 = v + MIN_Y + h + e; z0 = bz0 + u - e;
                x1 = bx0 + s; y1 = v + MIN_Y - e; z1 = bz0 + u - e;
                x2 = bx0 + s; y2 = v + MIN_Y - e; z2 = bz0 + u + w + e;
                x3 = bx0 + s; y3 = v + MIN_Y + h + e; z3 = bz0 + u + w + e;
                break;
            default: // 5: +X: slice=x, u=z, v=iy
                x0 = bx0 + s + 1; y0 = v + MIN_Y + h + e; z0 = bz0 + u + w + e;
                x1 = bx0 + s + 1; y1 = v + MIN_Y - e; z1 = bz0 + u + w + e;
                x2 = bx0 + s + 1; y2 = v + MIN_Y - e; z2 = bz0 + u - e;
                x3 = bx0 + s + 1; y3 = v + MIN_Y + h + e; z3 = bz0 + u - e;
                break;
        }
        int sl16 = sl << 4, bl16 = bl << 4;
        vb.ensure(4 * VERT_BYTES);
        vb.f(x0).f(y0).f(z0).f(0).f(0).b(tx).b(ty).b(r).b(g).b(b).b(255).b(sl16).b(bl16);
        vb.f(x1).f(y1).f(z1).f(0).f(h).b(tx).b(ty).b(r).b(g).b(b).b(255).b(sl16).b(bl16);
        vb.f(x2).f(y2).f(z2).f(w).f(h).b(tx).b(ty).b(r).b(g).b(b).b(255).b(sl16).b(bl16);
        vb.f(x3).f(y3).f(z3).f(w).f(0).b(tx).b(ty).b(r).b(g).b(b).b(255).b(sl16).b(bl16);
        vb.verts += 4;
    }

    private static void emitCactus(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, boolean fancy) {
        float pad = 1f / 16f;
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        for (int f = 0; f < 2; f++) {
            int nid = sampleBlock(nb, lx, y + DY[f], lz);
            if (nid == Block.CACTUS || isOpaqueForRender(nid, fancy)) continue;
            int texId = Block.tex[id][f];
            int tx = texId % Textures.PER, ty = texId / Textures.PER;
            int sh = (int) (255 * FACE_SHADE[f]);
            vb.ensure(4 * VERT_BYTES);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                vb.f(wx + fv[0]).f(y + fv[1]).f(wz + fv[2]).f(FACE_UV[i][0]).f(FACE_UV[i][1])
                  .b(tx).b(ty).b(sh).b(sh).b(sh).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
        for (int f = 2; f < 6; f++) {
            int texId = Block.tex[id][f];
            int tx = texId % Textures.PER, ty = texId / Textures.PER;
            int sh = (int) (255 * FACE_SHADE[f]);
            vb.ensure(4 * VERT_BYTES);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                vb.f(wx + fv[0] - DX[f] * pad).f(y + fv[1]).f(wz + fv[2] - DZ[f] * pad).f(FACE_UV[i][0]).f(FACE_UV[i][1])
                  .b(tx).b(ty).b(sh).b(sh).b(sh).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    private static void emitCross(GL.VB vb, Chunk c, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int biome, int biomeBlend) {
        emitCross(vb,c,nb,bx0,bz0,lx,y,lz,id,biome,biomeBlend,false);
    }

    private static void emitCross(GL.VB vb, Chunk c, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int biome, int biomeBlend, boolean potted) {
        int texId = Block.tex[id][2];
        if (id == Block.KELP && y + 1 < MAX_Y && sampleBlock(nb, lx, y + 1, lz) == Block.KELP) {
            texId = Block.texKelpPlant;
        }
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        int tint = blendedTint(c, nb, lx, lz, id, 2, biome, biomeBlend);
        int tr = (int) (((tint >> 16) & 255) * 0.96f), tg = (int) (((tint >> 8) & 255) * 0.96f), tb = (int) ((tint & 255) * 0.96f);
        // Very gentle root shading (no heavy dark ground square that looked like black spots from above!)
        int br = (int) (tr * 0.88f), bg = (int) (tg * 0.88f), bb = (int) (tb * 0.88f);
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float p0 = potted?0.27f:0.15f, p1 = 1-p0;
        float ground=potted?y+0.375f:y;
        vb.ensure(16 * VERT_BYTES);
        // Diagonal 1 (front + back so cutout pass stays backface-culled for 3D blocks like doors!)
        vb.f(wx + p0).f(y + 1).f(wz + p0).f(0).f(0).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);
        vb.f(wx + p0).f(ground).f(wz + p0).f(0).f(1).b(tx).b(ty).b(br).b(bg).b(bb).b(255).b(sl).b(bl);
        vb.f(wx + p1).f(ground).f(wz + p1).f(1).f(1).b(tx).b(ty).b(br).b(bg).b(bb).b(255).b(sl).b(bl);
        vb.f(wx + p1).f(y + 1).f(wz + p1).f(1).f(0).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);

        vb.f(wx + p1).f(y + 1).f(wz + p1).f(1).f(0).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);
        vb.f(wx + p1).f(ground).f(wz + p1).f(1).f(1).b(tx).b(ty).b(br).b(bg).b(bb).b(255).b(sl).b(bl);
        vb.f(wx + p0).f(ground).f(wz + p0).f(0).f(1).b(tx).b(ty).b(br).b(bg).b(bb).b(255).b(sl).b(bl);
        vb.f(wx + p0).f(y + 1).f(wz + p0).f(0).f(0).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);

        // Diagonal 2 (front + back)
        vb.f(wx + p0).f(y + 1).f(wz + p1).f(0).f(0).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);
        vb.f(wx + p0).f(ground).f(wz + p1).f(0).f(1).b(tx).b(ty).b(br).b(bg).b(bb).b(255).b(sl).b(bl);
        vb.f(wx + p1).f(ground).f(wz + p0).f(1).f(1).b(tx).b(ty).b(br).b(bg).b(bb).b(255).b(sl).b(bl);
        vb.f(wx + p1).f(y + 1).f(wz + p0).f(1).f(0).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);

        vb.f(wx + p1).f(y + 1).f(wz + p0).f(1).f(0).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);
        vb.f(wx + p1).f(ground).f(wz + p0).f(1).f(1).b(tx).b(ty).b(br).b(bg).b(bb).b(255).b(sl).b(bl);
        vb.f(wx + p0).f(ground).f(wz + p1).f(0).f(1).b(tx).b(ty).b(br).b(bg).b(bb).b(255).b(sl).b(bl);
        vb.f(wx + p0).f(y + 1).f(wz + p1).f(0).f(0).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);
        vb.verts += 16;
    }

    /** Authentic inset 14x14x14 pixel Minecraft chest + 3D protruding metallic latch on front face! */
    private static void emitChest(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int frontFace = 2 + (meta & 3); // 2=-Z, 3=+Z, 4=-X, 5=+X
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float p0 = 1f / 16f, p1 = 15f / 16f, h = 14f / 16f;
        for (int f = 0; f < 6; f++) {
            int texId = (f == frontFace) ? Block.frontTex[id] : Block.tex[id][f];
            int tx = texId % Textures.PER, ty = texId / Textures.PER;
            int sh = (int) (255 * FACE_SHADE[f]);
            vb.ensure(4 * VERT_BYTES);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                float vx = wx + (fv[0] > 0.5f ? p1 : p0);
                float vy = y + (fv[1] > 0.5f ? h : 0f);
                float vz = wz + (fv[2] > 0.5f ? p1 : p0);
                vb.f(vx).f(vy).f(vz).f(FACE_UV[i][0]).f(FACE_UV[i][1]).b(tx).b(ty).b(sh).b(sh).b(sh).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
        // 3D Protruding metallic latch box on the front face (2x4x1 pixels!)
        float lx0, lx1, lz0, lz1;
        float ly0 = y + 7f / 16f, ly1 = y + 11f / 16f;
        if (frontFace == 2) { lx0 = wx + 7f / 16f; lx1 = wx + 9f / 16f; lz0 = wz + 0f; lz1 = wz + 1f / 16f; }
        else if (frontFace == 3) { lx0 = wx + 7f / 16f; lx1 = wx + 9f / 16f; lz0 = wz + 15f / 16f; lz1 = wz + 1f; }
        else if (frontFace == 4) { lx0 = wx + 0f; lx1 = wx + 1f / 16f; lz0 = wz + 7f / 16f; lz1 = wz + 9f / 16f; }
        else { lx0 = wx + 15f / 16f; lx1 = wx + 1f; lz0 = wz + 7f / 16f; lz1 = wz + 9f / 16f; }
        int wt = Textures.whiteId;
        int wtx = wt % Textures.PER, wty = wt / Textures.PER;
        for (int f = 0; f < 6; f++) {
            int c = (int) (215 * FACE_SHADE[f]);
            vb.ensure(4 * VERT_BYTES);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                vb.f(fv[0] > 0.5f ? lx1 : lx0).f(fv[1] > 0.5f ? ly1 : ly0).f(fv[2] > 0.5f ? lz1 : lz0)
                  .f(0.5f).f(0.5f).b(wtx).b(wty).b(c).b(c).b(c - 8).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    private static void emitTorch(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int texId = Block.tex[id][2];
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        int sl = sampleSky(nb, lx, y, lz) << 4;
        int curBl = sampleBlk(nb, lx, y, lz);
        int bl = (id == Block.TORCH ? 14 : (id == Block.SOUL_TORCH ? 10 : (id == Block.REDSTONE_TORCH ? Math.max(7, curBl) : curBl))) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f;
        float ux = 0f, uy = 1f, uz = 0f, fx = 0f, fy = 0f, fz = 1f, rx = 1f, ry = 0f, rz = 0f;
        float ox = 0.5f, oy = 0f, oz = 0.5f;
        if (meta >= 1 && meta <= 4) {
            float nx = (meta == 1) ? 1f : (meta == 2 ? -1f : 0f);
            float nz = (meta == 3) ? 1f : (meta == 4 ? -1f : 0f);
            float s = 0.38f, c = 0.925f;
            ux = nx * s; uy = c; uz = nz * s;
            fx = -nz; fy = 0f; fz = nx;
            rx = nx * c; ry = -s; rz = nz * c;
            ox = 0.5f - nx * (0.5f - 1.0f * px);
            oy = 3.0f * px;
            oz = 0.5f - nz * (0.5f - 1.0f * px);
        }
        // Vanilla 1.21.1 template_torch: 4 full 16x16 cutout planes at +/-1px + 2x2 top cap at y=10px
        float[][][] planes = {
                {{-0.5f, 1f, -px}, {-0.5f, 0f, -px}, { 0.5f, 0f, -px}, { 0.5f, 1f, -px}},
                {{ 0.5f, 1f,  px}, { 0.5f, 0f,  px}, {-0.5f, 0f,  px}, {-0.5f, 1f,  px}},
                {{-px, 1f,  0.5f}, {-px, 0f,  0.5f}, {-px, 0f, -0.5f}, {-px, 1f, -0.5f}},
                {{ px, 1f, -0.5f}, { px, 0f, -0.5f}, { px, 0f,  0.5f}, { px, 1f,  0.5f}}
        };
        float u0 = 0.001f, v0 = 0.001f, u1 = 0.999f, v1 = 0.999f;
        vb.ensure(5 * 4 * VERT_BYTES);
        for (float[][] q : planes) {
            for (int i = 0; i < 4; i++) {
                float u = (i == 0 || i == 1) ? u0 : u1;
                float v = (i == 1 || i == 2) ? v1 : v0;
                float lu = q[i][0], lv = q[i][1], lw = q[i][2];
                vb.f(wx + ox + rx * lu + ux * lv + fx * lw)
                  .f(y  + oy + ry * lu + uy * lv + fy * lw)
                  .f(wz + oz + rz * lu + uz * lv + fz * lw)
                  .f(u).f(v).b(tx).b(ty).b(255).b(255).b(255).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
        float h = 10f * px, su0 = 7f * px, su1 = 9f * px, tv0 = 6f * px, tv1 = 8f * px;
        float[][] top = {{-px, h, -px}, {-px, h, px}, {px, h, px}, {px, h, -px}};
        float[][] tuv = {{su0, tv0}, {su0, tv1}, {su1, tv1}, {su1, tv0}};
        for (int i = 0; i < 4; i++) {
            float lu = top[i][0], lv = top[i][1], lw = top[i][2];
            vb.f(wx + ox + rx * lu + ux * lv + fx * lw)
              .f(y  + oy + ry * lu + uy * lv + fy * lw)
              .f(wz + oz + rz * lu + uz * lv + fz * lw)
              .f(tuv[i][0]).f(tuv[i][1]).b(tx).b(ty).b(255).b(255).b(255).b(255).b(sl).b(bl);
        }
        vb.verts += 4;
    }

    private static float liquidHeight(int m, boolean sameAbove) {
        if (sameAbove || m >= 8) return 1.0f;
        return Math.max(2f / 16f, (14f - m * 1.75f) / 16f);
    }

    private static boolean sameLiquidKind(int id, int other) {
        return id == Block.WATER ? Block.hasWater(other) : (other == id);
    }

    /** Exact Minecraft smooth 4-corner liquid height averaging (eliminates stair-stepped flowing water!). */
    private static float cornerLiquidHeight(Chunk[] nb, int lx, int y, int lz, int id, int vx, int vz) {
        float sum = 0f;
        int weight = 0;
        for (int oz = -1; oz <= 0; oz++) {
            for (int ox = -1; ox <= 0; ox++) {
                int sx = lx + vx + ox, sz = lz + vz + oz;
                if (!hasChunk(nb, sx, sz)) continue; // Never treat an unloaded neighbor/diagonal chunk as AIR!
                if (sameLiquidKind(id, sampleBlock(nb, sx, y + 1, sz))) return 1.0f;
                int b = sampleBlock(nb, sx, y, sz);
                if (sameLiquidKind(id, b)) {
                    int sm = (id == Block.WATER && Block.isWaterlogged(b)) ? 0 : sampleMeta(nb, sx, y, sz);
                    float h = liquidHeight(sm, false);
                    if (sm == 0 || sm >= 8) { sum += h * 10f; weight += 10; }
                    else { sum += h; weight += 1; }
                } else if (!Block.solid[b]) {
                    sum += 0.06f;
                    weight += 1;
                }
            }
        }
        return weight > 0 ? (sum / weight) : 0.875f;
    }

    private static void emitLiquid(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int m, int biome, boolean fancy) {
        int above = sampleBlock(nb, lx, y + 1, lz);
        boolean sameAbove = sameLiquidKind(id, above);
        float[][] ch = new float[2][2];
        if (sameAbove || above == Block.ICE) {
            ch[0][0] = ch[1][0] = ch[0][1] = ch[1][1] = 1.0f;
        } else {
            ch[0][0] = cornerLiquidHeight(nb, lx, y, lz, id, 0, 0);
            ch[1][0] = cornerLiquidHeight(nb, lx, y, lz, id, 1, 0);
            ch[0][1] = cornerLiquidHeight(nb, lx, y, lz, id, 0, 1);
            ch[1][1] = cornerLiquidHeight(nb, lx, y, lz, id, 1, 1);
        }
        int texId = Block.tex[id][1];
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        int tint = blockTint(id, 1, biome);
        int tr = (tint >> 16) & 255, tg = (tint >> 8) & 255, tb = tint & 255;
        int wx = bx0 + lx, wz = bz0 + lz;
        float eps = 0.00025f; // Eliminates T-junction sky slivers while keeping glDepthMask(false) seams clean

        for (int f = 0; f < 6; f++) {
            int nx = lx + DX[f], ny = y + DY[f], nz = lz + DZ[f];
            int nid = sampleBlock(nb, nx, ny, nz);
            if (sameLiquidKind(id, nid)) {
                int nbAbove = sampleBlock(nb, nx, ny + 1, nz);
                if (f < 2 || !sameAbove || sameLiquidKind(id, nbAbove) || nbAbove == Block.ICE || isOpaqueForRender(nbAbove, fancy)) continue;
            } else if (nid == Block.ICE) {
                // Never draw water face overlapping surface/adjacent ice (fixes invisible ice over water!)
                continue;
            } else if (f != 1 && isOpaqueForRender(nid, fancy)) continue;
            int sl = sampleSky(nb, nx, ny, nz) << 4;
            int bl = (id == Block.LAVA ? 15 : sampleBlk(nb, nx, ny, nz)) << 4;
            float s = FACE_SHADE[f];
            int r = (int) (tr * s), g = (int) (tg * s), b = (int) (tb * s);
            vb.ensure(4 * VERT_BYTES);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                float ox = (f == 0 || f == 1) ? (fv[0] > 0.5f ? 1f + eps : -eps) : fv[0];
                float oz = (f == 0 || f == 1) ? (fv[2] > 0.5f ? 1f + eps : -eps) : fv[2];
                float vy = fv[1] > 0.5f ? ch[(int) fv[0]][(int) fv[2]] : 0f;
                vb.f(wx + ox).f(y + vy).f(wz + oz).f(FACE_UV[i][0]).f(FACE_UV[i][1])
                  .b(tx).b(ty).b(r).b(g).b(b).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
            // Also emit underside of top water surface so it remains visible when looking up from underwater (with GL_CULL_FACE ON!)
            if (f == 1 && id == Block.WATER && !sameAbove && above != Block.ICE) {
                vb.ensure(4 * VERT_BYTES);
                for (int i = 3; i >= 0; i--) {
                    float[] fv = FACE_VERTS[1][i];
                    float ox = fv[0] > 0.5f ? 1f + eps : -eps;
                    float oz = fv[2] > 0.5f ? 1f + eps : -eps;
                    float vy = ch[(int) fv[0]][(int) fv[2]];
                    vb.f(wx + ox).f(y + vy).f(wz + oz).f(FACE_UV[i][0]).f(FACE_UV[i][1])
                      .b(tx).b(ty).b((int) (r * 0.85f)).b((int) (g * 0.85f)).b((int) (b * 0.85f)).b(255).b(sl).b(bl);
                }
                vb.verts += 4;
            }
        }
    }

    /** Thin translucent glowing Nether Portal pane (axis 0 = X-Y plane, axis 1 = Z-Y plane), visible from both sides! */
    private static void emitPortal(GL.VB vb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int texId = Block.tex[id][2];
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        int wx = bx0 + lx, wz = bz0 + lz;
        boolean zAxis = (meta & 1) == 1;
        float t0 = 6f / 16f, t1 = 10f / 16f;
        vb.ensure(8 * VERT_BYTES);
        if (!zAxis) {
            vb.f(wx + 1).f(y + 1).f(wz + t0).f(0).f(0).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx + 1).f(y).f(wz + t0).f(0).f(1).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx).f(y).f(wz + t0).f(1).f(1).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx).f(y + 1).f(wz + t0).f(1).f(0).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);

            vb.f(wx).f(y + 1).f(wz + t1).f(0).f(0).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx).f(y).f(wz + t1).f(0).f(1).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx + 1).f(y).f(wz + t1).f(1).f(1).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx + 1).f(y + 1).f(wz + t1).f(1).f(0).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
        } else {
            vb.f(wx + t0).f(y + 1).f(wz).f(0).f(0).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx + t0).f(y).f(wz).f(0).f(1).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx + t0).f(y).f(wz + 1).f(1).f(1).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx + t0).f(y + 1).f(wz + 1).f(1).f(0).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);

            vb.f(wx + t1).f(y + 1).f(wz + 1).f(0).f(0).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx + t1).f(y).f(wz + 1).f(0).f(1).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx + t1).f(y).f(wz).f(1).f(1).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
            vb.f(wx + t1).f(y + 1).f(wz).f(1).f(0).b(tx).b(ty).b(255).b(255).b(255).b(220).b(240).b(240);
        }
        vb.verts += 8;
    }

    /** Authentic vanilla Minecraft 3D Fire model: 4 inward-tilted perimeter flame sheets + side wall flames! */
    private static void emitFire(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int t0 = Block.tex[id][2], t1 = Block.frontTex[id] > 0 ? Block.frontTex[id] : t0;
        int tx0 = t0 % Textures.PER, ty0 = t0 / Textures.PER;
        int tx1 = t1 % Textures.PER, ty1 = t1 / Textures.PER;
        int wx = bx0 + lx, wz = bz0 + lz;
        boolean floorSolid = Block.solid[sampleBlock(nb, lx, y - 1, lz)];
        boolean sN = Block.solid[sampleBlock(nb, lx, y, lz - 1)];
        boolean sS = Block.solid[sampleBlock(nb, lx, y, lz + 1)];
        boolean sW = Block.solid[sampleBlock(nb, lx - 1, y, lz)];
        boolean sE = Block.solid[sampleBlock(nb, lx + 1, y, lz)];

        if (floorSolid || (!sN && !sS && !sW && !sE)) {
            float top = 1.25f, tilt = 0.22f, pad = 0.04f;
            vb.ensure(16 * VERT_BYTES);
            // 4 tilted perimeter flame sheets leaning gently inward (exact Minecraft fire_floor0 / fire_floor1 look!)
            emitFireQuad(vb, wx + pad, y, wz + pad, wx + 1 - pad, y, wz + pad, wx + 1 - pad, y + top, wz + tilt, wx + pad, y + top, wz + tilt, tx0, ty0);
            emitFireQuad(vb, wx + 1 - pad, y, wz + 1 - pad, wx + pad, y, wz + 1 - pad, wx + pad, y + top, wz + 1 - tilt, wx + 1 - pad, y + top, wz + 1 - tilt, tx1, ty1);
            emitFireQuad(vb, wx + pad, y, wz + 1 - pad, wx + pad, y, wz + pad, wx + tilt, y + top, wz + pad, wx + tilt, y + top, wz + 1 - pad, tx1, ty1);
            emitFireQuad(vb, wx + 1 - pad, y, wz + pad, wx + 1 - pad, y, wz + 1 - pad, wx + 1 - tilt, y + top, wz + 1 - pad, wx + 1 - tilt, y + top, wz + pad, tx0, ty0);
        }
        // Wall-clinging flames on any solid/flammable adjacent block!
        float w = 0.05f;
        if (sN) { vb.ensure(4 * VERT_BYTES); emitFireQuad(vb, wx, y, wz + w, wx + 1, y, wz + w, wx + 1, y + 1.15f, wz + w, wx, y + 1.15f, wz + w, tx0, ty0); }
        if (sS) { vb.ensure(4 * VERT_BYTES); emitFireQuad(vb, wx + 1, y, wz + 1 - w, wx, y, wz + 1 - w, wx, y + 1.15f, wz + 1 - w, wx + 1, y + 1.15f, wz + 1 - w, tx1, ty1); }
        if (sW) { vb.ensure(4 * VERT_BYTES); emitFireQuad(vb, wx + w, y, wz + 1, wx + w, y, wz, wx + w, y + 1.15f, wz, wx + w, y + 1.15f, wz + 1, tx1, ty1); }
        if (sE) { vb.ensure(4 * VERT_BYTES); emitFireQuad(vb, wx + 1 - w, y, wz, wx + 1 - w, y, wz + 1, wx + 1 - w, y + 1.15f, wz + 1, wx + 1 - w, y + 1.15f, wz, tx0, ty0); }
    }

    private static void emitFireQuad(GL.VB vb, float x0, float y0, float z0, float x1, float y1, float z1,
                                     float x2, float y2, float z2, float x3, float y3, float z3, int tx, int ty) {
        vb.ensure(8 * VERT_BYTES);
        vb.f(x3).f(y3).f(z3).f(0).f(0).b(tx).b(ty).b(255).b(255).b(255).b(255).b(240).b(240);
        vb.f(x0).f(y0).f(z0).f(0).f(1).b(tx).b(ty).b(255).b(255).b(255).b(255).b(240).b(240);
        vb.f(x1).f(y1).f(z1).f(1).f(1).b(tx).b(ty).b(255).b(255).b(255).b(255).b(240).b(240);
        vb.f(x2).f(y2).f(z2).f(1).f(0).b(tx).b(ty).b(255).b(255).b(255).b(255).b(240).b(240);

        vb.f(x2).f(y2).f(z2).f(1).f(0).b(tx).b(ty).b(255).b(255).b(255).b(255).b(240).b(240);
        vb.f(x1).f(y1).f(z1).f(1).f(1).b(tx).b(ty).b(255).b(255).b(255).b(255).b(240).b(240);
        vb.f(x0).f(y0).f(z0).f(0).f(1).b(tx).b(ty).b(255).b(255).b(255).b(255).b(240).b(240);
        vb.f(x3).f(y3).f(z3).f(0).f(0).b(tx).b(ty).b(255).b(255).b(255).b(255).b(240).b(240);
        vb.verts += 8;
    }

    /** Authentic 7-slice Minecraft Cake block: shrinks 2px along X on every bite, exposing cake_inner! */
    private static void emitCake(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int bites) {
        int b = Math.max(0, Math.min(6, bites));
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f;
        float x0 = (1 + b * 2) * px, x1 = 15 * px, y0 = 0f, y1 = 8 * px, z0 = 1 * px, z1 = 15 * px;
        vb.ensure(6 * 4 * VERT_BYTES);
        for (int f = 0; f < 6; f++) {
            int tid = (f == 4 && b > 0) ? Block.frontTex[id] : Block.tex[id][f];
            int tx = tid % Textures.PER, ty = tid / Textures.PER;
            int c = (int) (255 * FACE_SHADE[f]);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                float vx = fv[0] > 0.5f ? x1 : x0;
                float vy = fv[1] > 0.5f ? y1 : y0;
                float vz = fv[2] > 0.5f ? z1 : z0;
                float u = (f == 0 || f == 1) ? vx : ((f == 2 || f == 3) ? vx : vz);
                float v = (f == 0 || f == 1) ? vz : (1f - vy);
                vb.f(wx + vx).f(y + vy).f(wz + vz).f(u).f(v).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    private static float rotX(int dir, float lx, float lz) {
        if (dir == 1) return 1f - lx;
        if (dir == 2) return lz;
        if (dir == 3) return 1f - lz;
        return lx;
    }

    private static float rotZ(int dir, float lx, float lz) {
        if (dir == 1) return 1f - lz;
        if (dir == 2) return 1f - lx;
        if (dir == 3) return lx;
        return lz;
    }

    private static void emitRotBoxVB(GL.VB vb, int wx, int wy, int wz, int dir,
                                     float lx0, float ly0, float lz0, float sx, float sy, float sz,
                                     int texId, float u0, float v0, float u1, float v1, int sl, int bl, float mul) {
        float cu0 = Math.max(0.001f, u0), cv0 = Math.max(0.001f, v0);
        float cu1 = Math.min(0.999f, u1), cv1 = Math.min(0.999f, v1);
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        vb.ensure(6 * 4 * VERT_BYTES);
        for (int f = 0; f < 6; f++) {
            int c = (int) (255 * FACE_SHADE[f] * mul);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                float lx = lx0 + fv[0] * sx, ly = ly0 + fv[1] * sy, lz = lz0 + fv[2] * sz;
                float rx = rotX(dir, lx, lz), rz = rotZ(dir, lx, lz);
                float u = FACE_UV[i][0] > 0.5f ? cu1 : cu0;
                float v = FACE_UV[i][1] > 0.5f ? cv1 : cv0;
                vb.f(wx + rx).f(wy + ly).f(wz + rz).f(u).f(v).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    private static void emitRotQuadVB(GL.VB vb, int wx, int wy, int wz, int dir,
                                      float lx0, float ly0, float lz0, float lx1, float ly1, float lz1,
                                      float lx2, float ly2, float lz2, float lx3, float ly3, float lz3,
                                      int texId, float u0, float v0, float u1, float v1, int sl, int bl, int c) {
        float cu0 = Math.max(0.001f, u0), cv0 = Math.max(0.001f, v0);
        float cu1 = Math.min(0.999f, u1), cv1 = Math.min(0.999f, v1);
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        vb.ensure(4 * VERT_BYTES);
        vb.f(wx + rotX(dir, lx0, lz0)).f(wy + ly0).f(wz + rotZ(dir, lx0, lz0)).f(cu0).f(cv0).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.f(wx + rotX(dir, lx1, lz1)).f(wy + ly1).f(wz + rotZ(dir, lx1, lz1)).f(cu0).f(cv1).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.f(wx + rotX(dir, lx2, lz2)).f(wy + ly2).f(wz + rotZ(dir, lx2, lz2)).f(cu1).f(cv1).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.f(wx + rotX(dir, lx3, lz3)).f(wy + ly3).f(wz + rotZ(dir, lx3, lz3)).f(cu1).f(cv0).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.verts += 4;
    }

    /** Emits a rotated 3D box whose face UVs span 1:1 texel sizes (sx x sy x sz -> no texture squashing!). */
    private static void emitRotPixelBoxVB(GL.VB vb, int wx, int wy, int wz, int dir,
                                          float lx0, float ly0, float lz0, float sx, float sy, float sz,
                                          int texId, int sl, int bl, float mul) {
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        vb.ensure(6 * 4 * VERT_BYTES);
        for (int f = 0; f < 6; f++) {
            int c = (int) (255 * FACE_SHADE[f] * mul);
            float uSpan = (f == 4 || f == 5) ? sz : sx;
            float vSpan = (f == 0 || f == 1) ? sz : sy;
            float cu0 = 0.001f, cv0 = 0.001f;
            float cu1 = Math.max(0.002f, Math.min(0.999f, uSpan));
            float cv1 = Math.max(0.002f, Math.min(0.999f, vSpan));
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                float lx = lx0 + fv[0] * sx, ly = ly0 + fv[1] * sy, lz = lz0 + fv[2] * sz;
                float rx = rotX(dir, lx, lz), rz = rotZ(dir, lx, lz);
                float u = FACE_UV[i][0] > 0.5f ? cu1 : cu0;
                float v = FACE_UV[i][1] > 0.5f ? cv1 : cv0;
                vb.f(wx + rx).f(wy + ly).f(wz + rz).f(u).f(v).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    /** 2-block-tall Hinged Wooden Oak Door (meta: 0..3 facing, bit 2 open, bit 3 upper half) with clean single-pane windows & aligned UVs. */
    private static void emitDoor(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        boolean upper = (meta & 8) != 0;
        boolean open = (meta & 4) != 0;
        int dir = meta & 3;
        int effDir = open ? ((dir + 2) & 3) : dir;
        int tid = upper ? Block.frontTex[id] : Block.tex[id][2];
        int tx = tid % Textures.PER, ty = tid / Textures.PER;
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f, th = 3f * px;
        float x0 = (effDir == 3) ? (1f - th) : 0f, x1 = (effDir == 2) ? th : 1f;
        float z0 = (effDir == 1) ? (1f - th) : 0f, z1 = (effDir == 0) ? th : 1f;
        float sx = x1 - x0, sz = z1 - z0;
        boolean zThin = (effDir == 0 || effDir == 1);
        vb.ensure(6 * 4 * VERT_BYTES);
        for (int f = 0; f < 6; f++) {
            int c = (int) (255 * FACE_SHADE[f]);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                float vx = wx + x0 + fv[0] * sx;
                float vy = y + fv[1];
                float vz = wz + z0 + fv[2] * sz;
                float u, v;
                if (f == 0 || f == 1) {
                    // Top/bottom narrow 3px solid border strip (zero window holes on both zThin and !zThin!)
                    if (zThin) {
                        u = FACE_UV[i][0] > 0.5f ? 0.999f : 0.001f;
                        v = FACE_UV[i][1] > 0.5f ? 2.95f * px : 0.001f;
                    } else {
                        u = FACE_UV[i][0] > 0.5f ? 2.95f * px : 0.001f;
                        v = FACE_UV[i][1] > 0.5f ? 0.999f : 0.001f;
                    }
                } else if (zThin && (f == 4 || f == 5)) {
                    // Thin vertical side edge along Z: f=4 (-X, handle side) vs f=5 (+X, hinge side)
                    u = (f == 5)
                            ? (FACE_UV[i][0] > 0.5f ? 2.95f * px : 0.001f)
                            : (FACE_UV[i][0] > 0.5f ? 0.999f : 13.05f * px);
                    v = FACE_UV[i][1] > 0.5f ? 0.999f : 0.001f;
                } else if (!zThin && (f == 2 || f == 3)) {
                    // Thin vertical side edge along X: f=2 (-Z, hinge side) vs f=3 (+Z, handle side)
                    u = (f == 2)
                            ? (FACE_UV[i][0] > 0.5f ? 2.95f * px : 0.001f)
                            : (FACE_UV[i][0] > 0.5f ? 0.999f : 13.05f * px);
                    v = FACE_UV[i][1] > 0.5f ? 0.999f : 0.001f;
                } else {
                    // Main door faces: mirror back face U horizontally so hinges & doorknob match X/Z on both sides!
                    boolean flipU = (zThin && f == 3) || (!zThin && f == 5);
                    float rawU = flipU ? (1f - FACE_UV[i][0]) : FACE_UV[i][0];
                    u = rawU > 0.5f ? 0.999f : 0.001f;
                    v = FACE_UV[i][1] > 0.5f ? 0.999f : 0.001f;
                }
                vb.f(vx).f(vy).f(vz).f(u).f(v).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    /** Crisp 1:1-texel stone posts + dark wood crossbar of Village Bell (bell dome rendered dynamically so it swings!). */
    private static void emitBellFrame(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = meta & 3;
        float px = 1f / 16f;
        int stoneT = Block.tex[Block.STONE][1];
        int woodT = Block.tex[Block.SPRUCE_PLANKS][1];
        emitRotPixelBoxVB(vb, wx, y, wz, dir, 0 * px, 0, 6 * px, 2 * px, 16 * px, 4 * px, stoneT, sl, bl, 0.95f);
        emitRotPixelBoxVB(vb, wx, y, wz, dir, 14 * px, 0, 6 * px, 2 * px, 16 * px, 4 * px, stoneT, sl, bl, 0.95f);
        emitRotPixelBoxVB(vb, wx, y, wz, dir, 2 * px, 13 * px, 7 * px, 12 * px, 2 * px, 2 * px, woodT, sl, bl, 0.95f);
    }

    /** Vanilla 3D Brewing Stand: 2px stone base, 2x14x2 central rod, 3 radial arms at 120 deg; bottles ONLY when slots occupied! */
    private static void emitBrewingStand(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f;
        int baseT = Block.texBrewingBase;
        int standT = Block.tex[id][2];
        // Stone base pads (2px tall)
        emitRotBoxVB(vb, wx, y, wz, 0, 1 * px, 0, 5 * px, 6 * px, 2 * px, 6 * px, baseT, 0, 0, 6 * px, 6 * px, sl, bl, 0.95f);
        emitRotBoxVB(vb, wx, y, wz, 0, 9 * px, 0, 1 * px, 6 * px, 2 * px, 6 * px, baseT, 9 * px, 1 * px, 15 * px, 7 * px, sl, bl, 0.95f);
        emitRotBoxVB(vb, wx, y, wz, 0, 9 * px, 0, 9 * px, 6 * px, 2 * px, 6 * px, baseT, 9 * px, 9 * px, 15 * px, 15 * px, sl, bl, 0.95f);
        // Central blaze rod (2x14x2 px)
        emitRotBoxVB(vb, wx, y, wz, 0, 7 * px, 0, 7 * px, 2 * px, 14 * px, 2 * px, standT, 7 * px, 2 * px, 9 * px, 16 * px, sl, bl, 1.0f);
        // 3 radial arms at 120 deg (arm 0 toward -X, arm 1 toward +X/+Z, arm 2 toward +X/-Z)
        double[] angles = {Math.PI, Math.PI / 3.0, -Math.PI / 3.0};
        for (int i = 0; i < 3; i++) {
            boolean hasBottle = (meta & (1 << i)) != 0;
            float dx = (float) Math.cos(angles[i]), dz = (float) Math.sin(angles[i]);
            float x0 = 0.5f + dx * (1f * px), z0 = 0.5f + dz * (1f * px);
            float x1 = 0.5f + dx * (8f * px), z1 = 0.5f + dz * (8f * px);
            // If slot has a bottle, draw full u=0..7/16 (includes bottle sprite); otherwise u=9/16..16/16 (empty hook only!)
            float u0 = hasBottle ? 7f * px : 9f * px;
            float u1 = hasBottle ? 0.001f : 15f * px;
            emitRotQuadVB(vb, wx, y, wz, 0,
                    x0, 1.0f, z0, x0, 0f, z0, x1, 0f, z1, x1, 1.0f, z1,
                    standT, u0, 0.001f, u1, 0.999f, sl, bl, 245);
            emitRotQuadVB(vb, wx, y, wz, 0,
                    x1, 1.0f, z1, x1, 0f, z1, x0, 0f, z0, x0, 1.0f, z0,
                    standT, u1, 0.001f, u0, 0.999f, sl, bl, 245);
        }
    }

    /** Vanilla 3D Grindstone: 2 wooden legs (2x7x4), 2 stone pivots (2x6x6), stone wheel (8x12x12 at y=4..16 px). */
    private static void emitGrindstone(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = meta & 3;
        float px = 1f / 16f;
        int woodT = Block.tex[Block.DARK_OAK_LOG][2];
        int sideT = Block.tex[id][2];
        int roundT = Block.texGrindstoneRound;
        int pivotT = Block.texGrindstonePivot;
        // 2 wooden legs (2x7x4 px)
        emitRotBoxVB(vb, wx, y, wz, dir, 2 * px, 0, 6 * px, 2 * px, 7 * px, 4 * px, woodT, 0, 0, 1, 1, sl, bl, 0.9f);
        emitRotBoxVB(vb, wx, y, wz, dir, 12 * px, 0, 6 * px, 2 * px, 7 * px, 4 * px, woodT, 0, 0, 1, 1, sl, bl, 0.9f);
        // 2 stone pivots (2x6x6 px)
        emitRotBoxVB(vb, wx, y, wz, dir, 2 * px, 7 * px, 5 * px, 2 * px, 6 * px, 6 * px, pivotT, 4 * px, 0, 10 * px, 6 * px, sl, bl, 0.95f);
        emitRotBoxVB(vb, wx, y, wz, dir, 12 * px, 7 * px, 5 * px, 2 * px, 6 * px, 6 * px, pivotT, 4 * px, 0, 10 * px, 6 * px, sl, bl, 0.95f);
        // Stone wheel (8x12x12 px at x=4..12, y=4..16, z=2..14): side faces use grindstone_side (0..12/16), rim uses grindstone_round (0..8/16, 0..12/16)
        emitRotBoxVB(vb, wx, y, wz, dir, 4 * px, 4 * px, 2 * px, 8 * px, 12 * px, 12 * px, roundT, 0, 0, 8 * px, 12 * px, sl, bl, 1.0f);
        // Crisp wheel sides over X=4*px and X=12*px using grindstone_side (0..12/16)
        emitRotQuadVB(vb, wx, y, wz, dir, 3.98f * px, 16 * px, 2 * px, 3.98f * px, 4 * px, 2 * px, 3.98f * px, 4 * px, 14 * px, 3.98f * px, 16 * px, 14 * px,
                sideT, 0, 0, 12 * px, 12 * px, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, dir, 12.02f * px, 16 * px, 14 * px, 12.02f * px, 4 * px, 14 * px, 12.02f * px, 4 * px, 2 * px, 12.02f * px, 16 * px, 2 * px,
                sideT, 0, 0, 12 * px, 12 * px, sl, bl, 220);
    }

    /** Vanilla 3D Stonecutter: 9/16 stone base (no black top void!) + animated saw blade on top. */
    private static void emitStonecutter(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = meta & 3;
        float px = 1f / 16f;
        int topT = Block.tex[id][1], botT = Block.tex[id][0], sideT = Block.tex[id][2], sawT = Block.texStonecutterSaw;
        // Top & Bottom of 16x9x16 stone base
        emitRotQuadVB(vb, wx, y, wz, dir, 0, 9 * px, 0, 0, 9 * px, 1, 1, 9 * px, 1, 1, 9 * px, 0, topT, 0, 0, 1, 1, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, dir, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1, botT, 0, 0, 1, 1, sl, bl, 160);
        // 4 stone sides mapped strictly to bottom 9 opaque rows (v = 7/16..1)
        emitRotQuadVB(vb, wx, y, wz, dir, 1, 9 * px, 0, 1, 0, 0, 0, 0, 0, 0, 9 * px, 0, sideT, 0, 7 * px, 1, 1, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, dir, 0, 9 * px, 1, 0, 0, 1, 1, 0, 1, 1, 9 * px, 1, sideT, 0, 7 * px, 1, 1, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, dir, 0, 9 * px, 0, 0, 0, 0, 0, 0, 1, 0, 9 * px, 1, sideT, 0, 7 * px, 1, 1, sl, bl, 195);
        emitRotQuadVB(vb, wx, y, wz, dir, 1, 9 * px, 1, 1, 0, 1, 1, 0, 0, 1, 9 * px, 0, sideT, 0, 7 * px, 1, 1, sl, bl, 195);
        // Spinning saw blade (y = 9..16 px, v = 9/16..1) — double-sided
        emitRotQuadVB(vb, wx, y, wz, dir, 0, 1, 0.5f, 0, 9 * px, 0.5f, 1, 9 * px, 0.5f, 1, 1, 0.5f, sawT, 0, 9 * px, 1, 1, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, dir, 1, 1, 0.5f, 1, 9 * px, 0.5f, 0, 9 * px, 0.5f, 0, 1, 0.5f, sawT, 1, 9 * px, 0, 1, sl, bl, 255);
    }

    /** Vanilla 3D Lectern: 16x2x16 base, tapered 8px post (never pokes through!), 22.5 deg slanted book top. */
    private static void emitLectern(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = meta & 3;
        float px = 1f / 16f;
        int baseT = Block.texLecternBase, sideT = Block.tex[id][2], frontT = Block.texLecternFront, topT = Block.tex[id][1], woodT = Block.tex[Block.OAK_PLANKS][1];
        // Base (16x2x16 px): crop red pixels out of lectern_base top & use crisp 2px side trim from wood/lectern_sides
        emitRotQuadVB(vb, wx, y, wz, dir, 0, 2 * px, 0, 0, 2 * px, 1, 1, 2 * px, 1, 1, 2 * px, 0, baseT, 0, 0, 1, 12 * px, sl, bl, 245);
        emitRotQuadVB(vb, wx, y, wz, dir, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1, woodT, 0, 0, 1, 1, sl, bl, 155);
        emitRotQuadVB(vb, wx, y, wz, dir, 1, 2 * px, 0, 1, 0, 0, 0, 0, 0, 0, 2 * px, 0, sideT, 0, 2 * px, 1, 4 * px, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, dir, 0, 2 * px, 1, 0, 0, 1, 1, 0, 1, 1, 2 * px, 1, sideT, 0, 2 * px, 1, 4 * px, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, dir, 0, 2 * px, 0, 0, 0, 0, 0, 0, 1, 0, 2 * px, 1, sideT, 0, 2 * px, 1, 4 * px, sl, bl, 195);
        emitRotQuadVB(vb, wx, y, wz, dir, 1, 2 * px, 1, 1, 0, 1, 1, 0, 0, 1, 2 * px, 0, sideT, 0, 2 * px, 1, 4 * px, sl, bl, 195);

        // Slanted desk top tilted 22.5 deg down toward front (-Z): front yF=12*px, back yB=17.4*px, thickness th=2.2*px
        float zF = 1.5f * px, zB = 14.5f * px;
        float yF = 12.0f * px, yB = 17.4f * px, th = 2.2f * px;
        // Post (8x8 px in X/Z) stops cleanly inside the desk thickness (pFrontY=10.8*px < 13.0*px, pBackY=14.4*px < 16.4*px -> ZERO poke-through!)
        float pFrontY = 10.8f * px, pBackY = 14.4f * px;
        emitRotQuadVB(vb, wx, y, wz, dir, 12 * px, pFrontY, 4 * px, 12 * px, 2 * px, 4 * px, 4 * px, 2 * px, 4 * px, 4 * px, pFrontY, 4 * px,
                frontT, 0, 3 * px, 8 * px, 15 * px, sl, bl, 235);
        emitRotQuadVB(vb, wx, y, wz, dir, 4 * px, pBackY, 12 * px, 4 * px, 2 * px, 12 * px, 12 * px, 2 * px, 12 * px, 12 * px, pBackY, 12 * px,
                frontT, 8 * px, 3 * px, 16 * px, 15 * px, sl, bl, 200);
        emitRotQuadVB(vb, wx, y, wz, dir, 4 * px, pFrontY, 4 * px, 4 * px, 2 * px, 4 * px, 4 * px, 2 * px, 12 * px, 4 * px, pBackY, 12 * px,
                sideT, 8 * px, 8 * px, 16 * px, 16 * px, sl, bl, 195);
        emitRotQuadVB(vb, wx, y, wz, dir, 12 * px, pBackY, 12 * px, 12 * px, 2 * px, 12 * px, 12 * px, 2 * px, 4 * px, 12 * px, pFrontY, 4 * px,
                sideT, 8 * px, 8 * px, 16 * px, 16 * px, sl, bl, 195);

        // Desk top surface (outward +Y/-Z CCW winding!)
        emitRotQuadVB(vb, wx, y, wz, dir, 1, yB, zB, 1, yF, zF, 0, yF, zF, 0, yB, zB, topT, 0, 0, 1, 1, sl, bl, 255);
        // Desk underside (outward -Y/+Z CCW winding!)
        emitRotQuadVB(vb, wx, y, wz, dir, 0, yB - th, zB, 0, yF - th, zF, 1, yF - th, zF, 1, yB - th, zB, woodT, 0, 0, 1, 1, sl, bl, 170);
        // Front lip (-Z), Back lip (+Z), Left (-X), Right (+X) edges of slanted desk
        emitRotQuadVB(vb, wx, y, wz, dir, 1, yF, zF, 1, yF - th, zF, 0, yF - th, zF, 0, yF, zF, sideT, 0, 0, 1, 3 * px, sl, bl, 225);
        emitRotQuadVB(vb, wx, y, wz, dir, 0, yB, zB, 0, yB - th, zB, 1, yB - th, zB, 1, yB, zB, sideT, 0, 0, 1, 3 * px, sl, bl, 205);
        emitRotQuadVB(vb, wx, y, wz, dir, 0, yF, zF, 0, yF - th, zF, 0, yB - th, zB, 0, yB, zB, sideT, 0, 0, 1, 3 * px, sl, bl, 195);
        emitRotQuadVB(vb, wx, y, wz, dir, 1, yB, zB, 1, yB - th, zB, 1, yF - th, zF, 1, yF, zF, sideT, 0, 0, 1, 3 * px, sl, bl, 195);
        // Optional placed book on lectern (meta bit 2)
        if ((meta & 4) != 0) {
            int whiteT = Block.tex[Block.WOOL][1], redT = Block.tex[Block.RED_BED][1];
            float byF = yF + 1.1f * px, byB = yB - 0.5f * px;
            emitRotQuadVB(vb, wx, y, wz, dir, 13 * px, byB, 12 * px, 13 * px, byF, 4 * px, 3 * px, byF, 4 * px, 3 * px, byB, 12 * px, redT, 0, 0, 1, 1, sl, bl, 225);
            emitRotQuadVB(vb, wx, y, wz, dir, 8 * px, byB + 0.4f * px, 11.5f * px, 8 * px, byF + 0.4f * px, 4.5f * px,
                    3.5f * px, byF + 0.6f * px, 4.5f * px, 3.5f * px, byB + 0.6f * px, 11.5f * px, whiteT, 0, 0, 1, 1, sl, bl, 255);
            emitRotQuadVB(vb, wx, y, wz, dir, 12.5f * px, byB + 0.6f * px, 11.5f * px, 12.5f * px, byF + 0.6f * px, 4.5f * px,
                    8 * px, byF + 0.4f * px, 4.5f * px, 8 * px, byB + 0.4f * px, 11.5f * px, whiteT, 0, 0, 1, 1, sl, bl, 245);
        }
    }

    /** Vanilla 3D Lantern / Soul Lantern centered strictly at (8, 8), standing or hanging (meta bit 0). */
    private static void emitLantern(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f;
        int texId = Block.tex[id][2];
        boolean hanging = (meta & 1) != 0;
        float yOff = hanging ? 1f * px : 0f;
        // Body (6x7x6 px centered at x=5..11, z=5..11)
        emitRotBoxVB(vb, wx, y, wz, 0, 5 * px, yOff, 5 * px, 6 * px, 7 * px, 6 * px, texId, 0.001f, 2 * px, 6 * px, 9 * px, sl, bl, 1.0f);
        emitRotQuadVB(vb, wx, y, wz, 0, 5 * px, yOff + 7.01f * px, 5 * px, 5 * px, yOff + 7.01f * px, 11 * px, 11 * px, yOff + 7.01f * px, 11 * px, 11 * px, yOff + 7.01f * px, 5 * px,
                texId, 0.001f, 9 * px, 6 * px, 15 * px, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, 0, 5 * px, yOff - 0.01f * px, 11 * px, 5 * px, yOff - 0.01f * px, 5 * px, 11 * px, yOff - 0.01f * px, 5 * px, 11 * px, yOff - 0.01f * px, 11 * px,
                texId, 0.001f, 9 * px, 6 * px, 15 * px, sl, bl, 200);
        // Cap (4x2x4 px centered at x=6..10, z=6..10)
        emitRotBoxVB(vb, wx, y, wz, 0, 6 * px, yOff + 7 * px, 6 * px, 4 * px, 2 * px, 4 * px, texId, 1 * px, 0.001f, 5 * px, 2 * px, sl, bl, 0.95f);
        // Centered crossed chain links at (8, 8) — double-sided
        float cTop = hanging ? 1.0f : (yOff + 11 * px);
        float cBot = yOff + 9 * px;
        float cV1 = hanging ? 6 * px : 3 * px;
        emitRotQuadVB(vb, wx, y, wz, 0, 6.5f * px, cTop, 6.5f * px, 6.5f * px, cBot, 6.5f * px, 9.5f * px, cBot, 9.5f * px, 9.5f * px, cTop, 9.5f * px,
                texId, 11 * px, 1 * px, 14 * px, cV1, sl, bl, 235);
        emitRotQuadVB(vb, wx, y, wz, 0, 9.5f * px, cTop, 9.5f * px, 9.5f * px, cBot, 9.5f * px, 6.5f * px, cBot, 6.5f * px, 6.5f * px, cTop, 6.5f * px,
                texId, 14 * px, 1 * px, 11 * px, cV1, sl, bl, 235);
        emitRotQuadVB(vb, wx, y, wz, 0, 9.5f * px, cTop, 6.5f * px, 9.5f * px, cBot, 6.5f * px, 6.5f * px, cBot, 9.5f * px, 6.5f * px, cTop, 9.5f * px,
                texId, 11 * px, 1 * px, 14 * px, cV1, sl, bl, 235);
        emitRotQuadVB(vb, wx, y, wz, 0, 6.5f * px, cTop, 9.5f * px, 6.5f * px, cBot, 9.5f * px, 9.5f * px, cBot, 6.5f * px, 9.5f * px, cTop, 6.5f * px,
                texId, 14 * px, 1 * px, 11 * px, cV1, sl, bl, 235);
    }

    /** Hollow wooden Composter (2px walls & floor) with rising compost plane (level 0..8). */
    private static void emitComposter(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f;
        int sideT = Block.tex[id][2], botT = Block.tex[id][0], topT = Block.texComposterTop;
        // 2px bottom floor
        emitRotBoxVB(vb, wx, y, wz, 0, 0, 0, 0, 1, 2 * px, 1, botT, 0, 0, 1, 1, sl, bl, 0.85f);
        // 4 hollow walls (2px thick, height 16px)
        emitRotBoxVB(vb, wx, y, wz, 0, 0, 0, 0, 2 * px, 1, 1, sideT, 0, 0, 1, 1, sl, bl, 0.95f);
        emitRotBoxVB(vb, wx, y, wz, 0, 14 * px, 0, 0, 2 * px, 1, 1, sideT, 0, 0, 1, 1, sl, bl, 0.95f);
        emitRotBoxVB(vb, wx, y, wz, 0, 2 * px, 0, 0, 12 * px, 1, 2 * px, sideT, 2 * px, 0, 14 * px, 1, sl, bl, 0.95f);
        emitRotBoxVB(vb, wx, y, wz, 0, 2 * px, 0, 14 * px, 12 * px, 1, 2 * px, sideT, 2 * px, 0, 14 * px, 1, sl, bl, 0.95f);
        // Crisp 2px top wooden rim (composter_top.png)
        emitRotQuadVB(vb, wx, y, wz, 0, 0, 1.001f, 0, 0, 1.001f, 1, 2 * px, 1.001f, 1, 2 * px, 1.001f, 0, topT, 0, 0, 2 * px, 1, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, 0, 14 * px, 1.001f, 0, 14 * px, 1.001f, 1, 1, 1.001f, 1, 1, 1.001f, 0, topT, 14 * px, 0, 1, 1, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, 0, 2 * px, 1.001f, 0, 2 * px, 1.001f, 2 * px, 14 * px, 1.001f, 2 * px, 14 * px, 1.001f, 0, topT, 2 * px, 0, 14 * px, 2 * px, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, 0, 2 * px, 1.001f, 14 * px, 2 * px, 1.001f, 1, 14 * px, 1.001f, 1, 14 * px, 1.001f, 14 * px, topT, 2 * px, 14 * px, 14 * px, 1, sl, bl, 255);
        // Rising inner compost surface (meta level 1..8)
        int lvl = Math.min(8, meta & 15);
        if (lvl > 0) {
            float cy = Math.min(15f, 2f + lvl * 1.625f) * px;
            int compT = (lvl >= 8) ? Block.texComposterReady : Block.tex[id][1];
            emitRotQuadVB(vb, wx, y, wz, 0, 2 * px, cy, 2 * px, 2 * px, cy, 14 * px, 14 * px, cy, 14 * px, 14 * px, cy, 2 * px,
                    compT, 2 * px, 2 * px, 14 * px, 14 * px, sl, bl, 240);
        }
    }

    /** 15/16-tall Dirt Path with top transparent pixel row of dirt_path_side cropped out (no black rim). */
    private static void emitDirtPath(GL.VB vb, Scratch sc, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz,
                                     int id, boolean smooth, int smoothMode, boolean fancy) {
        float h = 15f / 16f;
        int wx = bx0 + lx, wz = bz0 + lz;
        for (int f = 0; f < 6; f++) {
            int nx = lx + DX[f], ny = y + DY[f], nz = lz + DZ[f];
            if (f == 0 && (y == MIN_Y || isOpaqueForRender(sampleBlock(nb, nx, ny, nz), fancy))) continue;
            if (f >= 2) {
                int nid = sampleBlock(nb, nx, ny, nz);
                if (nid == Block.DIRT_PATH || isOpaqueForRender(nid, fancy)) continue;
            }
            if (smooth) {
                int[] axU = AO_AXIS[f][0], axV = AO_AXIS[f][1];
                for (int i = 0; i < 4; i++) {
                    float[] fv = FACE_VERTS[f][i];
                    int su = (axU[0] != 0 ? (fv[0] > 0.5f ? 1 : -1) : (axU[1] != 0 ? (fv[1] > 0.5f ? 1 : -1) : (fv[2] > 0.5f ? 1 : -1)));
                    int sv = (axV[0] != 0 ? (fv[0] > 0.5f ? 1 : -1) : (axV[1] != 0 ? (fv[1] > 0.5f ? 1 : -1) : (fv[2] > 0.5f ? 1 : -1)));
                    int s1x = nx + axU[0] * su, s1y = ny + axU[1] * su, s1z = nz + axU[2] * su;
                    int s2x = nx + axV[0] * sv, s2y = ny + axV[1] * sv, s2z = nz + axV[2] * sv;
                    int cx2 = nx + axU[0] * su + axV[0] * sv;
                    int cy2 = ny + axU[1] * su + axV[1] * sv;
                    int cz2 = nz + axU[2] * su + axV[2] * sv;

                    int b1 = sampleBlock(nb, s1x, s1y, s1z);
                    int b2 = sampleBlock(nb, s2x, s2y, s2z);
                    int bc = sampleBlock(nb, cx2, cy2, cz2);
                    boolean o1 = Block.opaque[b1] && !Block.isLeaves(b1);
                    boolean o2 = Block.opaque[b2] && !Block.isLeaves(b2);
                    boolean oc = Block.opaque[bc] && !Block.isLeaves(bc);
                    sc.ao[i] = evalCornerAO(b1, b2, bc, smoothMode);

                    int sl = sampleSky(nb, nx, ny, nz) * 16, bl = sampleBlk(nb, nx, ny, nz) * 16, cnt = 1;
                    if (!o1) { sl += sampleSky(nb, s1x, s1y, s1z) * 16; bl += sampleBlk(nb, s1x, s1y, s1z) * 16; cnt++; }
                    if (!o2) { sl += sampleSky(nb, s2x, s2y, s2z) * 16; bl += sampleBlk(nb, s2x, s2y, s2z) * 16; cnt++; }
                    if ((!o1 || !o2) && !oc) { sl += sampleSky(nb, cx2, cy2, cz2) * 16; bl += sampleBlk(nb, cx2, cy2, cz2) * 16; cnt++; }
                    sc.sky[i] = sl / cnt;
                    sc.blk[i] = bl / cnt;
                }
            } else {
                int sl = sampleSky(nb, nx, ny, nz) << 4, bl = sampleBlk(nb, nx, ny, nz) << 4;
                for (int i = 0; i < 4; i++) {
                    sc.ao[i] = 1.0f;
                    sc.sky[i] = sl;
                    sc.blk[i] = bl;
                }
            }
            int texId = Block.tex[id][f];
            int tx = texId % Textures.PER, ty = texId / Textures.PER;
            float d02 = sc.ao[0] + sc.ao[2] + (sc.sky[0] + sc.sky[2] + sc.blk[0] + sc.blk[2]) * 0.0012f;
            float d13 = sc.ao[1] + sc.ao[3] + (sc.sky[1] + sc.sky[3] + sc.blk[1] + sc.blk[3]) * 0.0012f;
            boolean flip = (d02 < d13);
            vb.ensure(4 * VERT_BYTES);
            for (int k = 0; k < 4; k++) {
                int i = flip ? ((k + 1) & 3) : k;
                float[] fv = FACE_VERTS[f][i];
                float vx = wx + fv[0];
                float vy = y + (fv[1] > 0.5f ? h : 0f);
                float vz = wz + fv[2];
                float u = FACE_UV[i][0] > 0.5f ? 0.999f : 0.001f;
                float v = (f >= 2 && FACE_UV[i][1] < 0.5f)
                        ? (1f / 16f + 0.001f)
                        : (FACE_UV[i][1] > 0.5f ? 0.999f : 0.001f);
                int sh = (int) (255f * FACE_SHADE[f] * sc.ao[i]);
                vb.f(vx).f(vy).f(vz).f(u).f(v).b(tx).b(ty).b(sh).b(sh).b(sh).b(255).b(sc.sky[i]).b(sc.blk[i]);
            }
            vb.verts += 4;
        }
    }

    /** Vanilla 13/16-tall End Portal Frame + protruding Eye of Ender crystal (meta bit 2). */
    private static void emitEndPortalFrame(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f, h = 13f * px;
        int topT = Block.tex[id][1], botT = Block.tex[id][0], sideT = Block.tex[id][2], eyeT = Block.texEndPortalEye;
        emitRotQuadVB(vb, wx, y, wz, 0, 0, h, 0, 0, h, 1, 1, h, 1, 1, h, 0, topT, 0, 0, 1, 1, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1, botT, 0, 0, 1, 1, sl, bl, 155);
        emitRotQuadVB(vb, wx, y, wz, 0, 1, h, 0, 1, 0, 0, 0, 0, 0, 0, h, 0, sideT, 0, 3 * px, 1, 1, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, h, 1, 0, 0, 1, 1, 0, 1, 1, h, 1, sideT, 0, 3 * px, 1, 1, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, h, 0, 0, 0, 0, 0, 0, 1, 0, h, 1, sideT, 0, 3 * px, 1, 1, sl, bl, 195);
        emitRotQuadVB(vb, wx, y, wz, 0, 1, h, 1, 1, 0, 1, 1, 0, 0, 1, h, 0, sideT, 0, 3 * px, 1, 1, sl, bl, 195);
        if ((meta & 4) != 0) {
            emitRotBoxVB(vb, wx, y, wz, 0, 4 * px, h, 4 * px, 8 * px, 3 * px, 8 * px, eyeT, 4 * px, 4 * px, 12 * px, 12 * px, sl, 192, 1.0f);
        }
    }

    /** Glowing starry Void Portal surface inside activated End Portal. */
    private static void emitEndPortal(GL.VB vb, int bx0, int bz0, int lx, int y, int lz) {
        int tid = Block.tex[Block.NETHER_PORTAL][2];
        int tx = tid % Textures.PER, ty = tid / Textures.PER;
        int wx = bx0 + lx, wz = bz0 + lz;
        float py = y + 12f / 16f;
        vb.ensure(8 * VERT_BYTES);
        // Top cosmic dark indigo sheen
        vb.f(wx).f(py).f(wz).f(0).f(0).b(tx).b(ty).b(18).b(24).b(48).b(248).b(240).b(240);
        vb.f(wx).f(py).f(wz + 1).f(0).f(1).b(tx).b(ty).b(18).b(24).b(48).b(248).b(240).b(240);
        vb.f(wx + 1).f(py).f(wz + 1).f(1).f(1).b(tx).b(ty).b(18).b(24).b(48).b(248).b(240).b(240);
        vb.f(wx + 1).f(py).f(wz).f(1).f(0).b(tx).b(ty).b(18).b(24).b(48).b(248).b(240).b(240);
        // Underside visible looking up from below
        vb.f(wx).f(py).f(wz + 1).f(0).f(1).b(tx).b(ty).b(12).b(16).b(36).b(248).b(240).b(240);
        vb.f(wx).f(py).f(wz).f(0).f(0).b(tx).b(ty).b(12).b(16).b(36).b(248).b(240).b(240);
        vb.f(wx + 1).f(py).f(wz).f(1).f(0).b(tx).b(ty).b(12).b(16).b(36).b(248).b(240).b(240);
        vb.f(wx + 1).f(py).f(wz + 1).f(1).f(1).b(tx).b(ty).b(12).b(16).b(36).b(248).b(240).b(240);
        vb.verts += 8;
    }

    /** 12/16-tall Obsidian Enchanting Table pedestal with crimson & gold trim. */
    private static void emitEnchantingTable(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f, h = 12f * px;
        int topT = Block.tex[id][1], botT = Block.tex[id][0], sideT = Block.tex[id][2];
        emitRotQuadVB(vb, wx, y, wz, 0, 0, h, 0, 0, h, 1, 1, h, 1, 1, h, 0, topT, 0, 0, 1, 1, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1, botT, 0, 0, 1, 1, sl, bl, 155);
        emitRotQuadVB(vb, wx, y, wz, 0, 1, h, 0, 1, 0, 0, 0, 0, 0, 0, h, 0, sideT, 0, 4 * px, 1, 1, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, h, 1, 0, 0, 1, 1, 0, 1, 1, h, 1, sideT, 0, 4 * px, 1, 1, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, h, 0, 0, 0, 0, 0, 0, 1, 0, h, 1, sideT, 0, 4 * px, 1, 1, sl, bl, 195);
        emitRotQuadVB(vb, wx, y, wz, 0, 1, h, 1, 1, 0, 1, 1, 0, 0, 1, h, 0, sideT, 0, 4 * px, 1, 1, sl, bl, 195);
    }

    /** Flat floating Swamp Lily Pad just above water surface. */
    private static void emitLilyPad(GL.VB vb, Chunk c, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz,
                                    int id, int biome, int biomeBlend) {
        int texId = Block.tex[id][2];
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        int tint = blendedTint(c, nb, lx, lz, id, 1, biome, biomeBlend);
        int tr = (tint >> 16) & 255, tg = (tint >> 8) & 255, tb = tint & 255;
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float py = y + 0.025f;
        vb.ensure(8 * VERT_BYTES);
        vb.f(wx).f(py).f(wz).f(0.001f).f(0.001f).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);
        vb.f(wx).f(py).f(wz + 1).f(0.001f).f(0.999f).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);
        vb.f(wx + 1).f(py).f(wz + 1).f(0.999f).f(0.999f).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);
        vb.f(wx + 1).f(py).f(wz).f(0.999f).f(0.001f).b(tx).b(ty).b(tr).b(tg).b(tb).b(255).b(sl).b(bl);
        vb.f(wx).f(py).f(wz + 1).f(0.001f).f(0.999f).b(tx).b(ty).b((int) (tr * 0.7f)).b((int) (tg * 0.7f)).b((int) (tb * 0.7f)).b(255).b(sl).b(bl);
        vb.f(wx).f(py).f(wz).f(0.001f).f(0.001f).b(tx).b(ty).b((int) (tr * 0.7f)).b((int) (tg * 0.7f)).b((int) (tb * 0.7f)).b(255).b(sl).b(bl);
        vb.f(wx + 1).f(py).f(wz).f(0.999f).f(0.001f).b(tx).b(ty).b((int) (tr * 0.7f)).b((int) (tg * 0.7f)).b((int) (tb * 0.7f)).b(255).b(sl).b(bl);
        vb.f(wx + 1).f(py).f(wz + 1).f(0.999f).f(0.999f).b(tx).b(ty).b((int) (tr * 0.7f)).b((int) (tg * 0.7f)).b((int) (tb * 0.7f)).b(255).b(sl).b(bl);
        vb.verts += 8;
    }

    private static boolean isBarConn(int id) {
        return id == Block.IRON_BARS || Block.isPane(id) || Block.isFullCube(id) || Block.isGlassLike(id);
    }

    /** Connecting double-sided Iron Bars post & segments (never connects to carpets, slabs, or chests). */
    private static void emitIronBars(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int texId = Block.tex[id][2];
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f;
        boolean cN = isBarConn(sampleBlock(nb, lx, y, lz - 1));
        boolean cS = isBarConn(sampleBlock(nb, lx, y, lz + 1));
        boolean cW = isBarConn(sampleBlock(nb, lx - 1, y, lz));
        boolean cE = isBarConn(sampleBlock(nb, lx + 1, y, lz));

        emitRotBoxVB(vb, wx, y, wz, 0, 7 * px, 0, 7 * px, 2 * px, 1f, 2 * px, texId, 7 * px, 0.001f, 9 * px, 0.999f, sl, bl, 0.94f);
        if (cN) {
            emitRotQuadVB(vb, wx, y, wz, 0, 0.5f, 1, 0, 0.5f, 0, 0, 0.5f, 0, 7 * px, 0.5f, 1, 7 * px, texId, 0.001f, 0.001f, 7 * px, 0.999f, sl, bl, 225);
            emitRotQuadVB(vb, wx, y, wz, 0, 0.5f, 1, 7 * px, 0.5f, 0, 7 * px, 0.5f, 0, 0, 0.5f, 1, 0, texId, 7 * px, 0.001f, 0.001f, 0.999f, sl, bl, 225);
        }
        if (cS) {
            emitRotQuadVB(vb, wx, y, wz, 0, 0.5f, 1, 9 * px, 0.5f, 0, 9 * px, 0.5f, 0, 1, 0.5f, 1, 1, texId, 9 * px, 0.001f, 0.999f, 0.999f, sl, bl, 225);
            emitRotQuadVB(vb, wx, y, wz, 0, 0.5f, 1, 1, 0.5f, 0, 1, 0.5f, 0, 9 * px, 0.5f, 1, 9 * px, texId, 0.999f, 0.001f, 9 * px, 0.999f, sl, bl, 225);
        }
        if (cW) {
            emitRotQuadVB(vb, wx, y, wz, 0, 0, 1, 0.5f, 0, 0, 0.5f, 7 * px, 0, 0.5f, 7 * px, 1, 0.5f, texId, 0.001f, 0.001f, 7 * px, 0.999f, sl, bl, 235);
            emitRotQuadVB(vb, wx, y, wz, 0, 7 * px, 1, 0.5f, 7 * px, 0, 0.5f, 0, 0, 0.5f, 0, 1, 0.5f, texId, 7 * px, 0.001f, 0.001f, 0.999f, sl, bl, 235);
        }
        if (cE) {
            emitRotQuadVB(vb, wx, y, wz, 0, 9 * px, 1, 0.5f, 9 * px, 0, 0.5f, 1, 0, 0.5f, 1, 1, 0.5f, texId, 9 * px, 0.001f, 0.999f, 0.999f, sl, bl, 235);
            emitRotQuadVB(vb, wx, y, wz, 0, 1, 1, 0.5f, 1, 0, 0.5f, 9 * px, 0, 0.5f, 9 * px, 1, 0.5f, texId, 0.999f, 0.001f, 9 * px, 0.999f, sl, bl, 235);
        }
    }

    private static void emitPaneQuad(GL.VB vb, float x0, float y0, float z0, float x1, float y1, float z1,
                                     float x2, float y2, float z2, float x3, float y3, float z3,
                                     int texId, float u0, float v0, float u1, float v1, int c, int sl, int bl) {
        float cu0 = Math.max(0.001f, u0), cv0 = Math.max(0.001f, v0);
        float cu1 = Math.min(0.999f, u1), cv1 = Math.min(0.999f, v1);
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        vb.ensure(4 * VERT_BYTES);
        vb.f(x0).f(y0).f(z0).f(cu0).f(cv0).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.f(x1).f(y1).f(z1).f(cu0).f(cv1).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.f(x2).f(y2).f(z2).f(cu1).f(cv1).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.f(x3).f(y3).f(z3).f(cu1).f(cv0).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.verts += 4;
    }

    private static void emitPaneBox(GL.VB vb, int wx, int wy, int wz, float lx0, float lx1, float lz0, float lz1,
                                    int faceT, int edgeT, float sideU0, float sideU1, float edgeV0, float edgeV1,
                                    boolean topVis, boolean botVis, boolean nVis, boolean sVis, boolean wVis, boolean eVis,
                                    boolean rotEdge90, int sl, int bl) {
        float p = 1f / 16f;
        float x0 = wx + lx0, x1 = wx + lx1, y0 = wy, y1 = wy + 1f, z0 = wz + lz0, z1 = wz + lz1;
        if (nVis) emitPaneQuad(vb, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, edgeT, 7 * p, 0f, 9 * p, 1f, 228, sl, bl);
        if (sVis) emitPaneQuad(vb, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, edgeT, 7 * p, 0f, 9 * p, 1f, 228, sl, bl);
        if (wVis) emitPaneQuad(vb, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, faceT, sideU0, 0f, sideU1, 1f, 238, sl, bl);
        if (eVis) emitPaneQuad(vb, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, faceT, sideU0, 0f, sideU1, 1f, 238, sl, bl);
        if (topVis) {
            if (rotEdge90) emitPaneQuad(vb, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, edgeT, 7 * p, edgeV0, 9 * p, edgeV1, 255, sl, bl);
            else emitPaneQuad(vb, x0, y1, z1, x0, y1, z0, x1, y1, z0, x1, y1, z1, edgeT, 7 * p, edgeV0, 9 * p, edgeV1, 255, sl, bl);
        }
        if (botVis) {
            if (rotEdge90) emitPaneQuad(vb, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, edgeT, 7 * p, edgeV0, 9 * p, edgeV1, 165, sl, bl);
            else emitPaneQuad(vb, x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0, edgeT, 7 * p, edgeV0, 9 * p, edgeV1, 165, sl, bl);
        }
    }

    /** Clean 2px-thick glass pane without double internal vertical bars or full-block seam artifacts. */
    private static void emitGlassPane(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int faceT = Block.tex[id][2], edgeT = Block.tex[id][1];
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float p = 1f / 16f;
        boolean cN = isBarConn(sampleBlock(nb, lx, y, lz - 1));
        boolean cS = isBarConn(sampleBlock(nb, lx, y, lz + 1));
        boolean cW = isBarConn(sampleBlock(nb, lx - 1, y, lz));
        boolean cE = isBarConn(sampleBlock(nb, lx + 1, y, lz));
        boolean topVis = sampleBlock(nb, lx, y + 1, lz) != id;
        boolean botVis = sampleBlock(nb, lx, y - 1, lz) != id;

        if (!cN && !cS && !cW && !cE) {
            emitPaneBox(vb, wx, y, wz, 7 * p, 9 * p, 7 * p, 9 * p, edgeT, edgeT, 7 * p, 9 * p, 7 * p, 9 * p,
                    topVis, botVis, true, true, true, true, false, sl, bl);
            return;
        }
        if ((cN || cS) && !cW && !cE) {
            float z0 = cN ? 0f : 7 * p, z1 = cS ? 1f : 9 * p;
            float u0 = cN ? 0f : 7 * p, u1 = cS ? 1f : 9 * p;
            emitPaneBox(vb, wx, y, wz, 7 * p, 9 * p, z0, z1, faceT, edgeT, u0, u1, u0, u1,
                    topVis, botVis, !cN, !cS, true, true, true, sl, bl);
            return;
        }
        if ((cW || cE) && !cN && !cS) {
            float x0 = cW ? 0f : 7 * p, x1 = cE ? 1f : 9 * p;
            float u0 = cW ? 0f : 7 * p, u1 = cE ? 1f : 9 * p;
            float ex0 = wx + x0, ex1 = wx + x1, y0 = y, y1 = y + 1f, ez0 = wz + 7 * p, ez1 = wz + 9 * p;
            emitPaneQuad(vb, ex0, y1, ez0, ex0, y0, ez0, ex1, y0, ez0, ex1, y1, ez0, faceT, u0, 0f, u1, 1f, 238, sl, bl);
            emitPaneQuad(vb, ex1, y1, ez1, ex1, y0, ez1, ex0, y0, ez1, ex0, y1, ez1, faceT, u0, 0f, u1, 1f, 238, sl, bl);
            if (!cW) emitPaneQuad(vb, ex0, y1, ez1, ex0, y0, ez1, ex0, y0, ez0, ex0, y1, ez0, edgeT, 7 * p, 0f, 9 * p, 1f, 228, sl, bl);
            if (!cE) emitPaneQuad(vb, ex1, y1, ez0, ex1, y0, ez0, ex1, y0, ez1, ex1, y1, ez1, edgeT, 7 * p, 0f, 9 * p, 1f, 228, sl, bl);
            if (topVis) emitPaneQuad(vb, ex0, y1, ez1, ex0, y1, ez0, ex1, y1, ez0, ex1, y1, ez1, edgeT, 7 * p, u0, 9 * p, u1, 255, sl, bl);
            if (botVis) emitPaneQuad(vb, ex0, y0, ez0, ex0, y0, ez1, ex1, y0, ez1, ex1, y0, ez0, edgeT, 7 * p, u0, 9 * p, u1, 165, sl, bl);
            return;
        }
        // Multi-way intersection: center post (open inner faces) + arms
        emitPaneBox(vb, wx, y, wz, 7 * p, 9 * p, 7 * p, 9 * p, edgeT, edgeT, 7 * p, 9 * p, 7 * p, 9 * p,
                topVis, botVis, !cN, !cS, !cW, !cE, false, sl, bl);
        if (cN) emitPaneBox(vb, wx, y, wz, 7 * p, 9 * p, 0f, 7 * p, faceT, edgeT, 0f, 7 * p, 0f, 7 * p,
                topVis, botVis, false, false, true, true, true, sl, bl);
        if (cS) emitPaneBox(vb, wx, y, wz, 7 * p, 9 * p, 9 * p, 1f, faceT, edgeT, 9 * p, 1f, 9 * p, 1f,
                topVis, botVis, false, false, true, true, true, sl, bl);
        if (cW) {
            float ex0 = wx, ex1 = wx + 7 * p, y0 = y, y1 = y + 1f, ez0 = wz + 7 * p, ez1 = wz + 9 * p;
            emitPaneQuad(vb, ex0, y1, ez0, ex0, y0, ez0, ex1, y0, ez0, ex1, y1, ez0, faceT, 0f, 0f, 7 * p, 1f, 238, sl, bl);
            emitPaneQuad(vb, ex1, y1, ez1, ex1, y0, ez1, ex0, y0, ez1, ex0, y1, ez1, faceT, 0f, 0f, 7 * p, 1f, 238, sl, bl);
            if (topVis) emitPaneQuad(vb, ex0, y1, ez1, ex0, y1, ez0, ex1, y1, ez0, ex1, y1, ez1, edgeT, 7 * p, 0f, 9 * p, 7 * p, 255, sl, bl);
            if (botVis) emitPaneQuad(vb, ex0, y0, ez0, ex0, y0, ez1, ex1, y0, ez1, ex1, y0, ez0, edgeT, 7 * p, 0f, 9 * p, 7 * p, 165, sl, bl);
        }
        if (cE) {
            float ex0 = wx + 9 * p, ex1 = wx + 1f, y0 = y, y1 = y + 1f, ez0 = wz + 7 * p, ez1 = wz + 9 * p;
            emitPaneQuad(vb, ex0, y1, ez0, ex0, y0, ez0, ex1, y0, ez0, ex1, y1, ez0, faceT, 9 * p, 0f, 1f, 1f, 238, sl, bl);
            emitPaneQuad(vb, ex1, y1, ez1, ex1, y0, ez1, ex0, y0, ez1, ex0, y1, ez1, faceT, 9 * p, 0f, 1f, 1f, 238, sl, bl);
            if (topVis) emitPaneQuad(vb, ex0, y1, ez1, ex0, y1, ez0, ex1, y1, ez0, ex1, y1, ez1, edgeT, 7 * p, 9 * p, 9 * p, 1f, 255, sl, bl);
            if (botVis) emitPaneQuad(vb, ex0, y0, ez0, ex0, y0, ez1, ex1, y0, ez1, ex1, y0, ez0, edgeT, 7 * p, 9 * p, 9 * p, 1f, 165, sl, bl);
        }
    }

    private static void emitFlatColoredQuad(GL.VB vb, float x0, float y0, float z0, float x1, float y1, float z1,
                                            float x2, float y2, float z2, float x3, float y3, float z3,
                                            int texId, float u0, float v0, float u1, float v1,
                                            int r, int g, int b, int sl, int bl) {
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        vb.ensure(4 * VERT_BYTES);
        vb.f(x0).f(y0).f(z0).f(u0).f(v0).b(tx).b(ty).b(r).b(g).b(b).b(255).b(sl).b(bl);
        vb.f(x1).f(y1).f(z1).f(u0).f(v1).b(tx).b(ty).b(r).b(g).b(b).b(255).b(sl).b(bl);
        vb.f(x2).f(y2).f(z2).f(u1).f(v1).b(tx).b(ty).b(r).b(g).b(b).b(255).b(sl).b(bl);
        vb.f(x3).f(y3).f(z3).f(u1).f(v0).b(tx).b(ty).b(r).b(g).b(b).b(255).b(sl).b(bl);
        vb.verts += 4;
    }

    private static boolean wireConnects(Chunk[] nb, int lx, int y, int lz, int dx, int dz) {
        int nid = sampleBlock(nb, lx + dx, y, lz + dz);
        if (nid == Block.REDSTONE_WIRE || nid == Block.REDSTONE_BLOCK || nid == Block.LEVER
                || Block.isButton(nid) || Block.isPressurePlate(nid)
                || Block.isRedstoneTorch(nid) || Block.isRepeater(nid)
                || Block.isComparator(nid) || Block.isPiston(nid) || Block.isObserver(nid)
                || nid == Block.DETECTOR_RAIL || nid == Block.TRIPWIRE_HOOK
                || nid == Block.NOTE_BLOCK || Variants.bulb(nid)
                || nid == Block.DAYLIGHT_DETECTOR || nid == Block.TRAPPED_CHEST
                || Variants.sensor(nid) || nid == Block.TARGET) return true;
        if (!Block.opaque[sampleBlock(nb, lx, y + 1, lz)] && sampleBlock(nb, lx + dx, y + 1, lz + dz) == Block.REDSTONE_WIRE) return true;
        if (!Block.opaque[nid] && sampleBlock(nb, lx + dx, y - 1, lz + dz) == Block.REDSTONE_WIRE) return true;
        return false;
    }

    /** Redstone Wire network geometry with dynamic N/S/W/E & step-up connections and power 0..15 crimson glow! */
    private static void emitRedstoneWire(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int power) {
        int pwr = power & 15;
        int cr = pwr == 0 ? 75 : Math.min(255, 110 + pwr * 10);
        int cg = pwr <= 3 ? 0 : (pwr - 3) * 4;
        int cb = 0;
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = Math.max(pwr > 0 ? (pwr << 4) : 0, sampleBlk(nb, lx, y, lz) << 4);
        int wx = bx0 + lx, wz = bz0 + lz;
        float wy = y + 0.015f;
        boolean cN = wireConnects(nb, lx, y, lz, 0, -1);
        boolean cS = wireConnects(nb, lx, y, lz, 0, 1);
        boolean cW = wireConnects(nb, lx, y, lz, -1, 0);
        boolean cE = wireConnects(nb, lx, y, lz, 1, 0);
        int dotT = Block.tex[id][2], lineT = Block.texRedstoneLine0;
        // Center dot (or cross junction)
        emitFlatColoredQuad(vb, wx, wy, wz, wx, wy, wz + 1, wx + 1, wy, wz + 1, wx + 1, wy, wz,
                dotT, 0.001f, 0.001f, 0.999f, 0.999f, cr, cg, cb, sl, bl);
        if (cN || cS) {
            float z0 = cN ? 0f : 0.35f, z1 = cS ? 1f : 0.65f;
            emitFlatColoredQuad(vb, wx + 0.25f, wy + 0.002f, wz + z0, wx + 0.25f, wy + 0.002f, wz + z1,
                    wx + 0.75f, wy + 0.002f, wz + z1, wx + 0.75f, wy + 0.002f, wz + z0,
                    lineT, 0.25f, z0, 0.75f, z1, cr, cg, cb, sl, bl);
        }
        if (cW || cE) {
            float x0 = cW ? 0f : 0.35f, x1 = cE ? 1f : 0.65f;
            emitFlatColoredQuad(vb, wx + x0, wy + 0.003f, wz + 0.75f, wx + x1, wy + 0.003f, wz + 0.75f,
                    wx + x1, wy + 0.003f, wz + 0.25f, wx + x0, wy + 0.003f, wz + 0.25f,
                    lineT, 0.25f, x0, 0.75f, x1, cr, cg, cb, sl, bl);
        }
        // Vertical wall strips stepping UP onto adjacent solid blocks!
        if (!Block.opaque[sampleBlock(nb, lx, y + 1, lz)]) {
            float w = 0.015f;
            if (sampleBlock(nb, lx, y + 1, lz - 1) == Block.REDSTONE_WIRE) {
                emitFlatColoredQuad(vb, wx + 0.25f, y + 1f, wz + w, wx + 0.25f, y, wz + w, wx + 0.75f, y, wz + w, wx + 0.75f, y + 1f, wz + w,
                        lineT, 0.25f, 0.001f, 0.75f, 0.999f, cr, cg, cb, sl, bl);
            }
            if (sampleBlock(nb, lx, y + 1, lz + 1) == Block.REDSTONE_WIRE) {
                emitFlatColoredQuad(vb, wx + 0.75f, y + 1f, wz + 1 - w, wx + 0.75f, y, wz + 1 - w, wx + 0.25f, y, wz + 1 - w, wx + 0.25f, y + 1f, wz + 1 - w,
                        lineT, 0.25f, 0.001f, 0.75f, 0.999f, cr, cg, cb, sl, bl);
            }
            if (sampleBlock(nb, lx - 1, y + 1, lz) == Block.REDSTONE_WIRE) {
                emitFlatColoredQuad(vb, wx + w, y + 1f, wz + 0.75f, wx + w, y, wz + 0.75f, wx + w, y, wz + 0.25f, wx + w, y + 1f, wz + 0.25f,
                        lineT, 0.25f, 0.001f, 0.75f, 0.999f, cr, cg, cb, sl, bl);
            }
            if (sampleBlock(nb, lx + 1, y + 1, lz) == Block.REDSTONE_WIRE) {
                emitFlatColoredQuad(vb, wx + 1 - w, y + 1f, wz + 0.25f, wx + 1 - w, y, wz + 0.25f, wx + 1 - w, y, wz + 0.75f, wx + 1 - w, y + 1f, wz + 0.75f,
                        lineT, 0.25f, 0.001f, 0.75f, 0.999f, cr, cg, cb, sl, bl);
            }
        }
    }

    private static void emitLever(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int face = meta & 7;
        boolean on = (meta & 8) != 0;
        float px = 1f / 16f;
        int cobT = Block.tex[Block.COBBLESTONE][0], levT = Block.tex[id][2];
        int dir = face == 3 ? 1 : face == 1 ? 3 : face == 2 ? 2 : 0;
        boolean wall = face != 0 && face != 5;
        if (wall)
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 5*px, 4*px, 13*px, 6*px, 8*px, 3*px, cobT, sl, bl, .95f);
        else
            emitRotPixelBoxVB(vb, wx, y, wz, 0, 5*px, face == 5 ? 13*px : 0, 4*px, 6*px, 3*px, 8*px, cobT, sl, bl, .95f);

        // Pivot inside the base, then rotate the entire handle onto the attachment face.
        float tilt = (on ? -1 : 1) * .70710678f;
        vb.ensure(24 * VERT_BYTES);
        for (int f = 0; f < 6; f++) {
            int shade = (int)(255 * (f < 2 ? .9f : .82f));
            for (int i = 0; i < 4; i++) {
                float[] v = FACE_VERTS[f][i];
                float x = 7 + 2*v[0], along = 10*v[1], across = 2*v[2]-1;
                float height = 2 + .70710678f*along - tilt*across;
                float offset = tilt*along + .70710678f*across;
                float hy = wall ? 8 + offset : face == 5 ? 16-height : height;
                float hz = wall ? 16-height : face == 5 ? 8-offset : 8+offset;
                float u = (7.01f + FACE_UV[i][0]*1.98f)*px;
                float t = (6.01f + FACE_UV[i][1]*(f < 2 ? 1.98f : 9.98f))*px;
                vb.f(wx+rotX(dir,x*px,hz*px)).f(y+hy*px).f(wz+rotZ(dir,x*px,hz*px))
                    .f(u).f(t).b(levT%Textures.PER).b(levT/Textures.PER)
                    .b(shade).b(shade).b(shade).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    private static void emitButton(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int face = meta & 7;
        float th = ((meta & 8) != 0 ? 1f : 2f) / 16f, px = 1f / 16f;
        int t = Block.tex[id][0];
        if (face == 0) emitRotPixelBoxVB(vb, wx, y, wz, 0, 5 * px, 0, 6 * px, 6 * px, th, 4 * px, t, sl, bl, 0.96f);
        else if (face == 5) emitRotPixelBoxVB(vb, wx, y, wz, 0, 5 * px, 1f - th, 6 * px, 6 * px, th, 4 * px, t, sl, bl, 0.96f);
        else {
            int dir = (face == 3) ? 1 : (face == 4 ? 0 : (face == 1 ? 3 : 2));
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 5 * px, 6 * px, 1f - th, 6 * px, 4 * px, th, t, sl, bl, 0.96f);
        }
    }

    private static void emitRotSlabVB(GL.VB vb, int wx, int wy, int wz, int dir, float h, int topTex, int sideTex, int sl, int bl) {
        emitRotQuadVB(vb, wx, wy, wz, dir, 0, h, 0, 0, h, 1, 1, h, 1, 1, h, 0, topTex, 0.001f, 0.001f, 0.999f, 0.999f, sl, bl, 255);
        emitRotQuadVB(vb, wx, wy, wz, dir, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1, sideTex, 0.001f, 0.001f, 0.999f, 0.999f, sl, bl, 150);
        float sv0 = 1f - h;
        emitRotQuadVB(vb, wx, wy, wz, dir, 1, h, 0, 1, 0, 0, 0, 0, 0, 0, h, 0, sideTex, 0.001f, sv0, 0.999f, 0.999f, sl, bl, 215);
        emitRotQuadVB(vb, wx, wy, wz, dir, 0, h, 1, 0, 0, 1, 1, 0, 1, 1, h, 1, sideTex, 0.001f, sv0, 0.999f, 0.999f, sl, bl, 215);
        emitRotQuadVB(vb, wx, wy, wz, dir, 0, h, 0, 0, 0, 0, 0, 0, 1, 0, h, 1, sideTex, 0.001f, sv0, 0.999f, 0.999f, sl, bl, 190);
        emitRotQuadVB(vb, wx, wy, wz, dir, 1, h, 1, 1, 0, 1, 1, 0, 0, 1, h, 0, sideTex, 0.001f, sv0, 0.999f, 0.999f, sl, bl, 190);
    }

    private static void emitRotMiniTorch(GL.VB vb, int wx, int wy, int wz, int dir, float cx, float baseY, float cz, float h, int texId, int sl, int bl) {
        float px = 1f / 16f;
        float topY = baseY + h + 6f * px;
        float vBot = Math.min(0.999f, 6f * px + h);
        emitRotQuadVB(vb, wx, wy, wz, dir, cx - 8 * px, topY, cz - px, cx - 8 * px, baseY, cz - px, cx + 8 * px, baseY, cz - px, cx + 8 * px, topY, cz - px, texId, 0.001f, 0.001f, 0.999f, vBot, sl, bl, 255);
        emitRotQuadVB(vb, wx, wy, wz, dir, cx + 8 * px, topY, cz + px, cx + 8 * px, baseY, cz + px, cx - 8 * px, baseY, cz + px, cx - 8 * px, topY, cz + px, texId, 0.001f, 0.001f, 0.999f, vBot, sl, bl, 255);
        emitRotQuadVB(vb, wx, wy, wz, dir, cx - px, topY, cz + 8 * px, cx - px, baseY, cz + 8 * px, cx - px, baseY, cz - 8 * px, cx - px, topY, cz - 8 * px, texId, 0.001f, 0.001f, 0.999f, vBot, sl, bl, 255);
        emitRotQuadVB(vb, wx, wy, wz, dir, cx + px, topY, cz - 8 * px, cx + px, baseY, cz - 8 * px, cx + px, baseY, cz + 8 * px, cx + px, topY, cz + 8 * px, texId, 0.001f, 0.001f, 0.999f, vBot, sl, bl, 255);
        emitRotQuadVB(vb, wx, wy, wz, dir, cx - px, baseY + h, cz - px, cx - px, baseY + h, cz + px, cx + px, baseY + h, cz + px, cx + px, baseY + h, cz - px, texId, 7f * px, 6f * px, 9f * px, 8f * px, sl, bl, 255);
    }

    private static void emitRepeater(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = meta & 3;
        int del = (meta >> 2) & 3;
        boolean on = (id == Block.REPEATER_ON);
        float px = 1f / 16f;
        int baseT = Block.tex[id][2];
        int torchT = on ? Block.texRedstoneTorch : Block.texRedstoneTorchOff;
        int torchBl = on ? (Math.max(7, sampleBlk(nb, lx, y, lz)) << 4) : bl;
        emitRotSlabVB(vb, wx, y, wz, dir, 2 * px, baseT, Block.texSmoothStone, sl, bl);
        emitRotMiniTorch(vb, wx, y, wz, dir, 0.5f, 2 * px, 3 * px, 5 * px, torchT, sl, torchBl);
        // Check perpendicular REPEATER_ON for bedrock lock bar
        boolean locked = false;
        int[] perp = (dir == 0 || dir == 1) ? new int[]{2, 3} : new int[]{0, 1};
        int[][] hd = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int pd : perp) {
            int nx = lx + hd[pd][0], nz = lz + hd[pd][1];
            if (sampleBlock(nb, nx, y, nz) == Block.REPEATER_ON) {
                int nd = sampleMeta(nb, nx, y, nz) & 3;
                if (nx + hd[nd][0] == lx && nz + hd[nd][1] == lz) locked = true;
            }
        }
        if (locked) {
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 2 * px, 2 * px, 7 * px, 12 * px, 2 * px, 2 * px, Block.tex[Block.BEDROCK][0], sl, bl, 0.9f);
        } else {
            float rearCz = (8 + del * 2) * px;
            emitRotMiniTorch(vb, wx, y, wz, dir, 0.5f, 2 * px, rearCz, 5 * px, torchT, sl, torchBl);
        }
    }

    private static void emitComparator(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = meta & 3;
        boolean sub = (meta & 4) != 0;
        boolean on = (id == Block.COMPARATOR_ON);
        float px = 1f / 16f;
        int baseT = Block.tex[id][2];
        int rearTorch = on ? Block.texRedstoneTorch : Block.texRedstoneTorchOff;
        int frontTorch = (sub || on) ? Block.texRedstoneTorch : Block.texRedstoneTorchOff;
        int baseBl = sampleBlk(nb, lx, y, lz);
        int rearBl = on ? (Math.max(7, baseBl) << 4) : bl;
        int frontBl = (sub || on) ? (Math.max(7, baseBl) << 4) : bl;
        emitRotSlabVB(vb, wx, y, wz, dir, 2 * px, baseT, Block.texSmoothStone, sl, bl);
        emitRotMiniTorch(vb, wx, y, wz, dir, 5 * px, 2 * px, 12 * px, 4 * px, rearTorch, sl, rearBl);
        emitRotMiniTorch(vb, wx, y, wz, dir, 11 * px, 2 * px, 12 * px, 4 * px, rearTorch, sl, rearBl);
        emitRotMiniTorch(vb, wx, y, wz, dir, 8 * px, 2 * px, 3 * px, sub ? 5 * px : 3 * px, frontTorch, sl, frontBl);
    }

    private static float orientX(int dir, float lx, float ly, float lz) {
        switch (dir) {
            case 4: return 1f - ly;
            case 5: return ly;
            default: return lx;
        }
    }

    private static float orientY(int dir, float lx, float ly, float lz) {
        switch (dir) {
            case 0: return 1f - ly;
            case 1: return ly;
            case 2: return lz;
            case 3: return 1f - lz;
            case 4: return 1f - lz;
            default: return lz;
        }
    }

    private static float orientZ(int dir, float lx, float ly, float lz) {
        switch (dir) {
            case 0: return 1f - lz;
            case 1: return lz;
            case 2: return 1f - ly;
            case 3: return ly;
            default: return lx;
        }
    }

    private static float orientedFaceShade(int dir, int localFace) {
        float lx = (localFace == 5) ? 1 : (localFace == 4 ? -1 : 0);
        float ly = (localFace == 1) ? 1 : (localFace == 0 ? -1 : 0);
        float lz = (localFace == 3) ? 1 : (localFace == 2 ? -1 : 0);
        float wx = orientX(dir, lx + 0.5f, ly + 0.5f, lz + 0.5f) - orientX(dir, 0.5f, 0.5f, 0.5f);
        float wy = orientY(dir, lx + 0.5f, ly + 0.5f, lz + 0.5f) - orientY(dir, 0.5f, 0.5f, 0.5f);
        if (wy > 0.5f) return FACE_SHADE[1];
        if (wy < -0.5f) return FACE_SHADE[0];
        if (Math.abs(wx) > 0.5f) return FACE_SHADE[4];
        return FACE_SHADE[2];
    }

    /** Emits a 6-way oriented box defined in local (+Y = forward along dir) coordinates with exact per-face UV crops. */
    private static void emitOrientedBox(GL.VB vb, int wx, int wy, int wz, int dir,
                                        float lx0, float ly0, float lz0, float lx1, float ly1, float lz1,
                                        int frontT, int backT, int sideTB, int sideLR,
                                        float su0, float sv0, float su1, float sv1, boolean swapSideUV,
                                        int sl, int bl) {
        emitOrientedBoxCap(vb, wx, wy, wz, dir, lx0, ly0, lz0, lx1, ly1, lz1,
                frontT, backT, sideTB, sideLR, 0f, 0f, 1f, 1f, su0, sv0, su1, sv1, swapSideUV, sl, bl);
    }

    private static void emitOrientedBoxCap(GL.VB vb, int wx, int wy, int wz, int dir,
                                           float lx0, float ly0, float lz0, float lx1, float ly1, float lz1,
                                           int frontT, int backT, int sideTB, int sideLR,
                                           float capU0, float capV0, float capU1, float capV1,
                                           float su0, float sv0, float su1, float sv1, boolean swapSideUV,
                                           int sl, int bl) {
        float sx = lx1 - lx0, sy = ly1 - ly0, sz = lz1 - lz0;
        int[] tex6 = {backT, frontT, sideTB, sideTB, sideLR, sideLR};
        vb.ensure(6 * 4 * VERT_BYTES);
        for (int f = 0; f < 6; f++) {
            int tid = tex6[f];
            int tx = tid % Textures.PER, ty = tid / Textures.PER;
            int c = (int) (255 * orientedFaceShade(dir, f));
            boolean isSide = (f >= 2);
            float cu0 = Math.max(0.001f, isSide ? su0 : capU0);
            float cv0 = Math.max(0.001f, isSide ? sv0 : capV0);
            float cu1 = Math.min(0.999f, isSide ? su1 : capU1);
            float cv1 = Math.min(0.999f, isSide ? sv1 : capV1);
            boolean swap = isSide && swapSideUV;
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                float lx = lx0 + fv[0] * sx, ly = ly0 + fv[1] * sy, lz = lz0 + fv[2] * sz;
                float au = swap ? FACE_UV[i][1] : FACE_UV[i][0];
                float av = swap ? FACE_UV[i][0] : FACE_UV[i][1];
                float u = au > 0.5f ? cu1 : cu0;
                float v = av > 0.5f ? cv1 : cv0;
                vb.f(wx + orientX(dir, lx, ly, lz))
                  .f(wy + orientY(dir, lx, ly, lz))
                  .f(wz + orientZ(dir, lx, ly, lz))
                  .f(u).f(v).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    private static void emitPiston(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = Math.min(5, meta & 7);
        boolean sticky = (id == Block.STICKY_PISTON);
        boolean ext = (meta & 8) != 0;
        float px = 1f / 16f;
        int frontT = ext ? Block.texPistonInner : (sticky ? Block.texPistonTopSticky : Block.texPistonTop);
        float dMax = ext ? 12f * px : 1f;
        float sv0 = ext ? 4f * px : 0f;
        emitOrientedBox(vb, wx, y, wz, dir, 0, 0, 0, 1, dMax, 1,
                frontT, Block.texPistonBottom, Block.texPistonSide, Block.texPistonSide,
                0f, sv0, 1f, 1f, false, sl, bl);
    }

    private static void emitPistonHead(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = Math.min(5, meta & 7);
        boolean sticky = (meta & 8) != 0;
        int frontT = sticky ? Block.texPistonTopSticky : Block.texPistonTop;
        float px = 1f / 16f;
        // 4px thick wooden head plate with exact 4px wood collar crop (0..4px) on its 4 sides
        emitOrientedBox(vb, wx, y, wz, dir, 0, 12 * px, 0, 1, 1f, 1,
                frontT, Block.texPistonTop, Block.texPistonSide, Block.texPistonSide,
                0f, 0f, 1f, 4f * px, false, sl, bl);
        // 16px long wooden arm shaft (6..10px) using transposed top 4px wood strip from piston_side.png
        emitOrientedBox(vb, wx, y, wz, dir, 6 * px, -4 * px, 6 * px, 10 * px, 12 * px, 10 * px,
                Block.texPistonSide, Block.texPistonSide, Block.texPistonSide, Block.texPistonSide,
                0f, 0f, 1f, 4f * px, true, sl, bl);
    }

    private static void emitObserver(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = Math.min(5, meta & 7);
        int backT = (id == Block.OBSERVER_ON) ? Block.texObserverBackOn : Block.texObserverBack;
        int sideTB = (dir >= 2) ? Block.texObserverTop : Block.texObserverSide;
        emitOrientedBox(vb, wx, y, wz, dir, 0, 0, 0, 1, 1, 1,
                Block.texObserverFront, backT, sideTB, Block.texObserverSide,
                0f, 0f, 1f, 1f, false, sl, bl);
    }

    private static void emitRotBoxFaceUV(GL.VB vb, int wx, int wy, int wz, int dir,
                                         float lx0, float ly0, float lz0, float sx, float sy, float sz,
                                         int texId, float[][] fuv, int sl, int bl, float mul) {
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        vb.ensure(6 * 4 * VERT_BYTES);
        for (int f = 0; f < 6; f++) {
            float cu0 = Math.max(0.001f, fuv[f][0]), cv0 = Math.max(0.001f, fuv[f][1]);
            float cu1 = Math.min(0.999f, fuv[f][2]), cv1 = Math.min(0.999f, fuv[f][3]);
            int c = (int) (255 * FACE_SHADE[f] * mul);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                float lx = lx0 + fv[0] * sx, ly = ly0 + fv[1] * sy, lz = lz0 + fv[2] * sz;
                float rx = rotX(dir, lx, lz), rz = rotZ(dir, lx, lz);
                float u = FACE_UV[i][0] > 0.5f ? cu1 : cu0;
                float v = FACE_UV[i][1] > 0.5f ? cv1 : cv0;
                vb.f(wx + rx).f(wy + ly).f(wz + rz).f(u).f(v).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    private static void emitTrapdoor(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int t = Block.tex[id][0];
        float px = 1f / 16f, th = 3f * px;
        boolean open = (meta & 4) != 0, top = (meta & 8) != 0;
        if (!open) {
            float[] sideStrip = {0, 13.05f * px, 1, 1};
            float[] fullFace = {0, 0, 1, 1};
            emitRotBoxFaceUV(vb, wx, y, wz, 0, 0, top ? (1f - th) : 0f, 0, 1f, th, 1f, t,
                    new float[][]{fullFace, fullFace, sideStrip, sideStrip, sideStrip, sideStrip}, sl, bl, 0.96f);
        } else {
            float[] fullFace = {0, 0, 1, 1};
            float[] hEdge = {0, 13.05f * px, 1, 1};
            float[] vEdge = {0, 0, 2.95f * px, 1};
            emitRotBoxFaceUV(vb, wx, y, wz, meta & 3, 0, 0, 1f - th, 1f, 1f, th, t,
                    new float[][]{hEdge, hEdge, fullFace, fullFace, vEdge, vEdge}, sl, bl, 0.96f);
        }
    }

    private static void emitPressurePlate(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        float px = 1f / 16f, h = ((meta & 15) > 0 ? 0.5f : 1f) * px;
        emitRotPixelBoxVB(vb, bx0 + lx, y, bz0 + lz, 0, px, 0, px, 14 * px, h, 14 * px, Block.tex[id][0], sl, bl, 0.96f);
    }

    private static void emitFence(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int t = Block.tex[id][0];
        float px = 1f / 16f;
        emitRotPixelBoxVB(vb, wx, y, wz, 0, 6 * px, 0, 6 * px, 4 * px, 1f, 4 * px, t, sl, bl, 0.96f);
        int bN = sampleBlock(nb, lx, y, lz - 1), bS = sampleBlock(nb, lx, y, lz + 1);
        int bW = sampleBlock(nb, lx - 1, y, lz), bE = sampleBlock(nb, lx + 1, y, lz);
        if (bN == id || Block.solid[bN]) {
            emitRotPixelBoxVB(vb, wx, y, wz, 0, 7 * px, 6 * px, 0, 2 * px, 3 * px, 6 * px, t, sl, bl, 0.92f);
            emitRotPixelBoxVB(vb, wx, y, wz, 0, 7 * px, 12 * px, 0, 2 * px, 3 * px, 6 * px, t, sl, bl, 0.92f);
        }
        if (bS == id || Block.solid[bS]) {
            emitRotPixelBoxVB(vb, wx, y, wz, 0, 7 * px, 6 * px, 10 * px, 2 * px, 3 * px, 6 * px, t, sl, bl, 0.92f);
            emitRotPixelBoxVB(vb, wx, y, wz, 0, 7 * px, 12 * px, 10 * px, 2 * px, 3 * px, 6 * px, t, sl, bl, 0.92f);
        }
        if (bW == id || Block.solid[bW]) {
            emitRotPixelBoxVB(vb, wx, y, wz, 0, 0, 6 * px, 7 * px, 6 * px, 3 * px, 2 * px, t, sl, bl, 0.92f);
            emitRotPixelBoxVB(vb, wx, y, wz, 0, 0, 12 * px, 7 * px, 6 * px, 3 * px, 2 * px, t, sl, bl, 0.92f);
        }
        if (bE == id || Block.solid[bE]) {
            emitRotPixelBoxVB(vb, wx, y, wz, 0, 10 * px, 6 * px, 7 * px, 6 * px, 3 * px, 2 * px, t, sl, bl, 0.92f);
            emitRotPixelBoxVB(vb, wx, y, wz, 0, 10 * px, 12 * px, 7 * px, 6 * px, 3 * px, 2 * px, t, sl, bl, 0.92f);
        }
    }

    private static void emitRailQuad(GL.VB vb, int wx, int y, int wz,
                                     float yNW, float ySW, float ySE, float yNE,
                                     int texId, float uNW, float vNW, float uSW, float vSW,
                                     float uSE, float vSE, float uNE, float vNE, int sl, int bl) {
        int tx = texId % Textures.PER, ty = texId / Textures.PER;
        vb.ensure(8 * VERT_BYTES);
        int c = 235;
        // Top (+Y)
        vb.f(wx).f(y + yNW).f(wz).f(uNW).f(vNW).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.f(wx).f(y + ySW).f(wz + 1).f(uSW).f(vSW).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.f(wx + 1).f(y + ySE).f(wz + 1).f(uSE).f(vSE).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        vb.f(wx + 1).f(y + yNE).f(wz).f(uNE).f(vNE).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
        // Underside (-Y) so ascending rails remain visible from underneath too
        int uc = 180;
        vb.f(wx + 1).f(y + yNE).f(wz).f(uNE).f(vNE).b(tx).b(ty).b(uc).b(uc).b(uc).b(255).b(sl).b(bl);
        vb.f(wx + 1).f(y + ySE).f(wz + 1).f(uSE).f(vSE).b(tx).b(ty).b(uc).b(uc).b(uc).b(255).b(sl).b(bl);
        vb.f(wx).f(y + ySW).f(wz + 1).f(uSW).f(vSW).b(tx).b(ty).b(uc).b(uc).b(uc).b(255).b(sl).b(bl);
        vb.f(wx).f(y + yNW).f(wz).f(uNW).f(vNW).b(tx).b(ty).b(uc).b(uc).b(uc).b(255).b(sl).b(bl);
        vb.verts += 8;
    }

    private static void emitRail(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int shape = (id == Block.RAIL) ? (meta & 15) : (meta & 7);
        boolean on = (meta & 8) != 0;
        int straightT = Block.tex[id][2];
        if (on) {
            if (id == Block.POWERED_RAIL) straightT = Block.texPoweredRailOn;
            else if (id == Block.DETECTOR_RAIL) straightT = Block.texDetectorRailOn;
            else if (id == Block.ACTIVATOR_RAIL) straightT = Block.texActivatorRailOn;
        }
        int cornerT = Block.texRailCorner;
        float e0 = 0.001f, e1 = 0.999f;
        switch (shape) {
            case 1: // E-W flat
                emitRailQuad(vb, wx, y, wz, 0.02f, 0.02f, 0.02f, 0.02f, straightT, e0, e0, e1, e0, e1, e1, e0, e1, sl, bl);
                break;
            case 2: // Ascending East (+X high)
                emitRailQuad(vb, wx, y, wz, 0.02f, 0.02f, 1.02f, 1.02f, straightT, e0, e0, e1, e0, e1, e1, e0, e1, sl, bl);
                break;
            case 3: // Ascending West (-X high)
                emitRailQuad(vb, wx, y, wz, 1.02f, 1.02f, 0.02f, 0.02f, straightT, e0, e0, e1, e0, e1, e1, e0, e1, sl, bl);
                break;
            case 4: // Ascending North (-Z high)
                emitRailQuad(vb, wx, y, wz, 1.02f, 0.02f, 0.02f, 1.02f, straightT, e0, e0, e0, e1, e1, e1, e1, e0, sl, bl);
                break;
            case 5: // Ascending South (+Z high)
                emitRailQuad(vb, wx, y, wz, 0.02f, 1.02f, 1.02f, 0.02f, straightT, e0, e0, e0, e1, e1, e1, e1, e0, sl, bl);
                break;
            case 6: // Curve SE (+Z & +X)
                emitRailQuad(vb, wx, y, wz, 0.02f, 0.02f, 0.02f, 0.02f, cornerT, e0, e0, e0, e1, e1, e1, e1, e0, sl, bl);
                break;
            case 7: // Curve SW (+Z & -X)
                emitRailQuad(vb, wx, y, wz, 0.02f, 0.02f, 0.02f, 0.02f, cornerT, e1, e0, e1, e1, e0, e1, e0, e0, sl, bl);
                break;
            case 8: // Curve NW (-Z & -X)
                emitRailQuad(vb, wx, y, wz, 0.02f, 0.02f, 0.02f, 0.02f, cornerT, e1, e1, e1, e0, e0, e0, e0, e1, sl, bl);
                break;
            case 9: // Curve NE (-Z & +X)
                emitRailQuad(vb, wx, y, wz, 0.02f, 0.02f, 0.02f, 0.02f, cornerT, e0, e1, e0, e0, e1, e0, e1, e1, sl, bl);
                break;
            default: // 0: N-S flat
                emitRailQuad(vb, wx, y, wz, 0.02f, 0.02f, 0.02f, 0.02f, straightT, e0, e0, e0, e1, e1, e1, e1, e0, sl, bl);
                break;
        }
    }

    private static void emitWallSheet(GL.VB vb, Chunk c, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta, int biome, int biomeBlend) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int tint = blendedTint(c, nb, lx, lz, id, 2, biome, biomeBlend);
        int cr = (tint >> 16) & 255, cg = (tint >> 8) & 255, cb = tint & 255;
        int wx = bx0 + lx, wz = bz0 + lz, dir = meta & 3, t = Block.tex[id][2];
        float w = 0.06f;
        float x0 = dir == 2 ? w : (dir == 3 ? 1f - w : 0f);
        float x1 = dir == 2 ? w : (dir == 3 ? 1f - w : 1f);
        float z0 = dir == 1 ? w : (dir == 0 ? 1f - w : 0f);
        float z1 = dir == 1 ? w : (dir == 0 ? 1f - w : 1f);
        if (dir <= 1) {
            emitFlatColoredQuad(vb, wx, y + 1, wz + z0, wx, y, wz + z0, wx + 1, y, wz + z0, wx + 1, y + 1, wz + z0, t, 0, 0, 1, 1, cr, cg, cb, sl, bl);
            emitFlatColoredQuad(vb, wx + 1, y + 1, wz + z0, wx + 1, y, wz + z0, wx, y, wz + z0, wx, y + 1, wz + z0, t, 1, 0, 0, 1, cr, cg, cb, sl, bl);
        } else {
            emitFlatColoredQuad(vb, wx + x0, y + 1, wz, wx + x0, y, wz, wx + x0, y, wz + 1, wx + x0, y + 1, wz + 1, t, 0, 0, 1, 1, cr, cg, cb, sl, bl);
            emitFlatColoredQuad(vb, wx + x0, y + 1, wz + 1, wx + x0, y, wz + 1, wx + x0, y, wz, wx + x0, y + 1, wz, t, 1, 0, 0, 1, cr, cg, cb, sl, bl);
        }
    }

    private static void emitGlowLichen(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = Math.max(112, sampleBlk(nb, lx, y, lz) << 4);
        int wx = bx0 + lx, wz = bz0 + lz, t = Block.tex[id][2];
        if (Block.solid[sampleBlock(nb, lx, y - 1, lz)]) {
            emitRotQuadVB(vb, wx, y, wz, 0, 0, 0.02f, 0, 0, 0.02f, 1, 1, 0.02f, 1, 1, 0.02f, 0, t, 0, 0, 1, 1, sl, bl, 235);
        } else {
            emitRotQuadVB(vb, wx, y, wz, 0, 0, 0.98f, 1, 0, 0.98f, 0, 1, 0.98f, 0, 1, 0.98f, 1, t, 0, 0, 1, 1, sl, bl, 235);
        }
    }

    private static void emitDripstone(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl=sampleSky(nb,lx,y,lz)<<4, bl=sampleBlk(nb,lx,y,lz)<<4;
        for(float[] box:Dripstone.boxes(nb[4],lx,y,lz,meta)){
            emitShapeBox(vb,bx0+lx,y,bz0+lz,0,box[0],box[1],box[2],
                    box[3]-box[0],box[4]-box[1],box[5]-box[2],Block.DRIPSTONE_BLOCK,sl,bl,1);
        }
    }

    private static void emitCaveVines(GL.VB vb, Chunk c, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta, int biome, int biomeBlend) {
        boolean body = c.get(lx,y-1,lz) == Block.CAVE_VINES;
        boolean berries = (meta & 1) != 0;
        int t = body ? (berries ? Block.texVineBodyLit : Block.texVineBody)
                     : (berries ? Block.texCaveVinesLit : Block.tex[id][2]);
        emitPlantCross(vb,bx0+lx,y,bz0+lz,t,sampleSky(nb,lx,y,lz)<<4,sampleBlk(nb,lx,y,lz)<<4);
    }

    private static void emitPlantCross(GL.VB vb,int wx,int y,int wz,int t,int sl,int bl) {
        emitFlatColoredQuad(vb, wx + 0.15f, y + 1, wz + 0.15f, wx + 0.15f, y, wz + 0.15f, wx + 0.85f, y, wz + 0.85f, wx + 0.85f, y + 1, wz + 0.85f, t, 0, 0, 1, 1, 250, 250, 250, sl, bl);
        emitFlatColoredQuad(vb, wx + 0.85f, y + 1, wz + 0.85f, wx + 0.85f, y, wz + 0.85f, wx + 0.15f, y, wz + 0.15f, wx + 0.15f, y + 1, wz + 0.15f, t, 0, 0, 1, 1, 250, 250, 250, sl, bl);
        emitFlatColoredQuad(vb, wx + 0.15f, y + 1, wz + 0.85f, wx + 0.15f, y, wz + 0.85f, wx + 0.85f, y, wz + 0.15f, wx + 0.85f, y + 1, wz + 0.15f, t, 0, 0, 1, 1, 250, 250, 250, sl, bl);
        emitFlatColoredQuad(vb, wx + 0.85f, y + 1, wz + 0.15f, wx + 0.85f, y, wz + 0.15f, wx + 0.15f, y, wz + 0.85f, wx + 0.15f, y + 1, wz + 0.85f, t, 0, 0, 1, 1, 250, 250, 250, sl, bl);
    }

    private static void emitAzalea(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        emitPlantCross(vb,wx,y,wz,Block.tex[id][0],sl,bl);
        for (int dir=0; dir<4; dir++) {
            emitRotQuadVB(vb,wx,y,wz,dir,0,1,1, 0,0,1, 1,0,1, 1,1,1,
                    Block.tex[id][2],0,0,1,1,sl,bl,dir%2==0?225:195);
        }
        emitRotQuadVB(vb,wx,y,wz,0,0,1,0, 0,1,1, 1,1,1, 1,1,0,
                Block.tex[id][1],0,0,1,1,sl,bl,255);
    }

    private static void emitSculkSlab(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        emitRotBoxVB(vb, wx, y, wz, 0, 0, 0, 0, 1, 0.5f, 1, Block.tex[id][2], 0, 0.5f, 1, 1f, sl, bl, 0.96f);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, 0.501f, 0, 0, 0.501f, 1, 1, 0.501f, 1, 1, 0.501f, 0, Block.tex[id][1], 0, 0, 1, 1, sl, bl, 255);
    }

    /** Official Minecraft 1.21.1 template_sculk_shrieker: 0..8 solid base + 8..15 hollow bone-ribbed jaw rim. */
    private static void emitSculkShrieker(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float px = 1f / 16f;
        int topT = Block.tex[id][1], sideT = Block.tex[id][2], botT = Block.tex[id][0], innerT = Block.texSculkShriekerInner;
        // 1. Base [0..1, 0..0.5, 0..1]: bottom=sculk_shrieker_bottom, top=inner_top, sides=side[0..1, 8..16]
        emitRotQuadVB(vb, wx, y, wz, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1, botT, 0, 0, 1, 1, sl, bl, 150);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, 8 * px, 0, 0, 8 * px, 1, 1, 8 * px, 1, 1, 8 * px, 0, innerT, 0, 0, 1, 1, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, 0, 1, 8 * px, 0, 1, 0, 0, 0, 0, 0, 0, 8 * px, 0, sideT, 0, 8 * px, 1, 1, sl, bl, 215);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, 8 * px, 1, 0, 0, 1, 1, 0, 1, 1, 8 * px, 1, sideT, 0, 8 * px, 1, 1, sl, bl, 215);
        emitRotQuadVB(vb, wx, y, wz, 0, 0, 8 * px, 0, 0, 0, 0, 0, 0, 1, 0, 8 * px, 1, sideT, 0, 8 * px, 1, 1, sl, bl, 190);
        emitRotQuadVB(vb, wx, y, wz, 0, 1, 8 * px, 1, 1, 0, 1, 1, 0, 0, 1, 8 * px, 0, sideT, 0, 8 * px, 1, 1, sl, bl, 190);

        // 2. Hollow upper bone rim [1..15, 8..15, 1..15]: outer + inner faces (double-sided for hollow visibility!)
        float p0 = 1 * px, p1 = 15 * px, y0 = 8 * px, y1 = 15 * px;
        float su0 = 1 * px, sv0 = 1 * px, su1 = 15 * px, sv1 = 8 * px;
        // Top (+Y) & underside (-Y) of upper bone tips at y=15px
        emitRotQuadVB(vb, wx, y, wz, 0, p0, y1, p0, p0, y1, p1, p1, y1, p1, p1, y1, p0, topT, p0, p0, p1, p1, sl, bl, 255);
        emitRotQuadVB(vb, wx, y, wz, 0, p0, y1 - 0.002f, p1, p0, y1 - 0.002f, p0, p1, y1 - 0.002f, p0, p1, y1 - 0.002f, p1, topT, p0, p0, p1, p1, sl, bl, 180);
        // N (-Z): outer + inner
        emitRotQuadVB(vb, wx, y, wz, 0, p1, y1, p0, p1, y0, p0, p0, y0, p0, p0, y1, p0, sideT, su0, sv0, su1, sv1, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, 0, p0, y1, p0, p0, y0, p0, p1, y0, p0, p1, y1, p0, sideT, su0, sv0, su1, sv1, sl, bl, 200);
        // S (+Z): outer + inner
        emitRotQuadVB(vb, wx, y, wz, 0, p0, y1, p1, p0, y0, p1, p1, y0, p1, p1, y1, p1, sideT, su0, sv0, su1, sv1, sl, bl, 220);
        emitRotQuadVB(vb, wx, y, wz, 0, p1, y1, p1, p1, y0, p1, p0, y0, p1, p0, y1, p1, sideT, su0, sv0, su1, sv1, sl, bl, 200);
        // W (-X): outer + inner
        emitRotQuadVB(vb, wx, y, wz, 0, p0, y1, p0, p0, y0, p0, p0, y0, p1, p0, y1, p1, sideT, su0, sv0, su1, sv1, sl, bl, 195);
        emitRotQuadVB(vb, wx, y, wz, 0, p0, y1, p1, p0, y0, p1, p0, y0, p0, p0, y1, p0, sideT, su0, sv0, su1, sv1, sl, bl, 180);
        // E (+X): outer + inner
        emitRotQuadVB(vb, wx, y, wz, 0, p1, y1, p1, p1, y0, p1, p1, y0, p0, p1, y1, p0, sideT, su0, sv0, su1, sv1, sl, bl, 195);
        emitRotQuadVB(vb, wx, y, wz, 0, p1, y1, p0, p1, y0, p0, p1, y0, p1, p1, y1, p1, sideT, su0, sv0, su1, sv1, sl, bl, 180);
    }

    private static void emitTallGrass(GL.VB vb, Chunk c, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta, int biome, int biomeBlend) {
        int t = (meta & 1) != 0 ? Block.texTallGrassTop : Block.tex[id][2];
        int tint = blendedTint(c, nb, lx, lz, id, 2, biome, biomeBlend);
        int cr = (tint >> 16) & 255, cg = (tint >> 8) & 255, cb = tint & 255;
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        emitFlatColoredQuad(vb, wx + 0.15f, y + 1, wz + 0.15f, wx + 0.15f, y, wz + 0.15f, wx + 0.85f, y, wz + 0.85f, wx + 0.85f, y + 1, wz + 0.85f, t, 0, 0, 1, 1, cr, cg, cb, sl, bl);
        emitFlatColoredQuad(vb, wx + 0.85f, y + 1, wz + 0.85f, wx + 0.85f, y, wz + 0.85f, wx + 0.15f, y, wz + 0.15f, wx + 0.15f, y + 1, wz + 0.15f, t, 0, 0, 1, 1, cr, cg, cb, sl, bl);
        emitFlatColoredQuad(vb, wx + 0.15f, y + 1, wz + 0.85f, wx + 0.15f, y, wz + 0.85f, wx + 0.85f, y, wz + 0.15f, wx + 0.85f, y + 1, wz + 0.15f, t, 0, 0, 1, 1, cr, cg, cb, sl, bl);
        emitFlatColoredQuad(vb, wx + 0.85f, y + 1, wz + 0.15f, wx + 0.85f, y, wz + 0.15f, wx + 0.15f, y, wz + 0.85f, wx + 0.15f, y + 1, wz + 0.85f, t, 0, 0, 1, 1, cr, cg, cb, sl, bl);
    }

    private static void emitAnvil(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, dir = (meta & 1) != 0 ? 2 : 0;
        int sideT = Block.tex[id][2], topT = Block.tex[id][1];
        float px = 1f / 16f;
        emitRotBoxVB(vb, wx, y, wz, dir, 2 * px, 0, 2 * px, 12 * px, 4 * px, 12 * px, sideT, 2 * px, 0, 14 * px, 4 * px, sl, bl, 0.94f);
        emitRotBoxVB(vb, wx, y, wz, dir, 4 * px, 4 * px, 3 * px, 8 * px, 1 * px, 10 * px, sideT, 4 * px, 3 * px, 12 * px, 13 * px, sl, bl, 0.94f);
        emitRotBoxVB(vb, wx, y, wz, dir, 6 * px, 5 * px, 4 * px, 4 * px, 5 * px, 8 * px, sideT, 6 * px, 4 * px, 10 * px, 12 * px, sl, bl, 0.92f);
        emitRotBoxVB(vb, wx, y, wz, dir, 3 * px, 10 * px, 0, 10 * px, 6 * px, 1f, topT, 3 * px, 0, 13 * px, 1f, sl, bl, 0.98f);
    }

    private static void emitDragonEgg(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = Math.max(32, sampleBlk(nb, lx, y, lz) << 4);
        int wx = bx0 + lx, wz = bz0 + lz, t = Block.tex[id][2];
        float px = 1f / 16f;
        emitRotBoxVB(vb, wx, y, wz, 0, 1 * px, 0, 1 * px, 14 * px, 8 * px, 14 * px, t, 0, 0, 1, 1, sl, bl, 0.96f);
        emitRotBoxVB(vb, wx, y, wz, 0, 2 * px, 8 * px, 2 * px, 12 * px, 4 * px, 12 * px, t, 0, 0, 1, 1, sl, bl, 0.96f);
        emitRotBoxVB(vb, wx, y, wz, 0, 4 * px, 12 * px, 4 * px, 8 * px, 3 * px, 8 * px, t, 0, 0, 1, 1, sl, bl, 0.96f);
        emitRotBoxVB(vb, wx, y, wz, 0, 6 * px, 15 * px, 6 * px, 4 * px, 1 * px, 4 * px, t, 0, 0, 1, 1, sl, bl, 0.96f);
    }

    private static void emitSnowLayer(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        emitRotBoxVB(vb, bx0 + lx, y, bz0 + lz, 0, 0, 0, 0, 1, 2f / 16f, 1, Block.tex[id][1], 0, 0, 1, 1, sl, bl, 1f);
    }

    private static void emitCampfireBox(GL.VB vb, int wx, int wy, int wz,
                                        float lx0, float ly0, float lz0, float lx1, float ly1, float lz1,
                                        int[] tex, float[][] uv, boolean[] rot90, int sl, int bl, boolean lit) {
        float sx = lx1 - lx0, sy = ly1 - ly0, sz = lz1 - lz0;
        for (int f = 0; f < 6; f++) {
            int tid = tex[f];
            if (tid < 0) continue;
            int tx = tid % Textures.PER, ty = tid / Textures.PER;
            float mul = (lit && tid != Block.texCampfireLog) ? 1.0f : FACE_SHADE[f];
            int c = (int) (255f * mul);
            float cu0 = Math.max(0.001f, uv[f][0]), cv0 = Math.max(0.001f, uv[f][1]);
            float cu1 = Math.min(0.999f, uv[f][2]), cv1 = Math.min(0.999f, uv[f][3]);
            vb.ensure(4 * VERT_BYTES);
            for (int i = 0; i < 4; i++) {
                float[] fv = FACE_VERTS[f][i];
                float au = rot90[f] ? FACE_UV[i][1] : FACE_UV[i][0];
                float av = rot90[f] ? FACE_UV[i][0] : FACE_UV[i][1];
                float u = au > 0.5f ? cu1 : cu0;
                float v = av > 0.5f ? cv1 : cv0;
                vb.f(wx + lx0 + fv[0] * sx).f(wy + ly0 + fv[1] * sy).f(wz + lz0 + fv[2] * sz)
                  .f(u).f(v).b(tx).b(ty).b(c).b(c).b(c).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    private static void emitCampfire(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        boolean lit = (meta & 4) == 0;
        int sl = sampleSky(nb, lx, y, lz) << 4;
        int bl = lit ? 224 : (sampleBlk(nb, lx, y, lz) << 4);
        int wx = bx0 + lx, wz = bz0 + lz;
        int logT = Block.texCampfireLog;
        int litT = lit ? Block.tex[id][2] : logT;
        float p = 1f / 16f;
        boolean[] rZLog = {true, true, false, false, false, false};
        boolean[] rXLog = {false, false, false, false, false, false};

        // Z-aligned bottom logs: [1..5, 0..4, 0..16] and [11..15, 0..4, 0..16]
        emitCampfireBox(vb, wx, y, wz, 1 * p, 0, 0, 5 * p, 4 * p, 1,
                new int[]{logT, logT, logT, logT, logT, litT},
                new float[][]{{0, 0, 1, 4 * p}, {0, 0, 1, 4 * p}, {0, 4 * p, 4 * p, 8 * p}, {0, 4 * p, 4 * p, 8 * p}, {0, 0, 1, 4 * p}, {0, 1 * p, 1, 5 * p}},
                rZLog, sl, bl, lit);
        emitCampfireBox(vb, wx, y, wz, 11 * p, 0, 0, 15 * p, 4 * p, 1,
                new int[]{logT, logT, logT, logT, litT, logT},
                new float[][]{{0, 0, 1, 4 * p}, {0, 0, 1, 4 * p}, {0, 4 * p, 4 * p, 8 * p}, {0, 4 * p, 4 * p, 8 * p}, {0, 1 * p, 1, 5 * p}, {0, 0, 1, 4 * p}},
                rZLog, sl, bl, lit);

        // X-aligned upper logs: [0..16, 3..7, 1..5] and [0..16, 3..7, 11..15]
        emitCampfireBox(vb, wx, y, wz, 0, 3 * p, 1 * p, 1, 7 * p, 5 * p,
                new int[]{litT, logT, logT, litT, logT, logT},
                new float[][]{{0, 4 * p, 1, 8 * p}, {0, 0, 1, 4 * p}, {0, 0, 1, 4 * p}, {0, 0, 1, 4 * p}, {0, 4 * p, 4 * p, 8 * p}, {0, 4 * p, 4 * p, 8 * p}},
                rXLog, sl, bl, lit);
        emitCampfireBox(vb, wx, y, wz, 0, 3 * p, 11 * p, 1, 7 * p, 15 * p,
                new int[]{litT, logT, litT, logT, logT, logT},
                new float[][]{{0, 4 * p, 1, 8 * p}, {0, 0, 1, 4 * p}, {0, 0, 1, 4 * p}, {0, 0, 1, 4 * p}, {0, 4 * p, 4 * p, 8 * p}, {0, 4 * p, 4 * p, 8 * p}},
                rXLog, sl, bl, lit);

        // Ember ash bed: [5..11, 0..1, 0..16] (fire itself is dynamically animated in Renderer.renderAnimatedCampfires!)
        emitCampfireBox(vb, wx, y, wz, 5 * p, 0, 0, 11 * p, 1 * p, 1,
                new int[]{logT, litT, logT, logT, -1, -1},
                new float[][]{{0, 8 * p, 1, 14 * p}, {0, 8 * p, 1, 14 * p}, {0, 15 * p, 6 * p, 1}, {10 * p, 15 * p, 1, 1}, {0, 0, 1, 1}, {0, 0, 1, 1}},
                rZLog, sl, bl, lit);
    }

    private static void emitStairs(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int dir = meta & 3;
        boolean top = (meta & 4) != 0;
        float baseY = top ? 0.5f : 0f, stepY = top ? 0f : 0.5f;
        emitShapeBox(vb, wx, y, wz, dir, 0f, baseY, 0f, 1f, 0.5f, 1f, id, sl, bl, 0.96f);
        emitShapeBox(vb, wx, y, wz, dir, 0f, stepY, 0.5f, 1f, 0.5f, 0.5f, id, sl, bl, 0.98f);
    }

    private static void emitSlab(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        boolean dbl = (meta & 2) != 0, top = (meta & 1) != 0;
        float y0 = dbl ? 0f : (top ? 0.5f : 0f), sy = dbl ? 1f : 0.5f;
        emitShapeBox(vb, wx, y, wz, 0, 0f, y0, 0f, 1f, sy, 1f, id, sl, bl, 0.95f);
    }

    // Sample the matching region of the full block, preserving grain across both stair halves.
    private static void emitShapeBox(GL.VB vb, int wx, int wy, int wz, int dir,
            float x0, float y0, float z0, float sx, float sy, float sz, int id, int sl, int bl, float mul) {
        vb.ensure(24 * VERT_BYTES);
        for (int face = 0; face < 6; face++) {
            int tile = Block.tex[id][face], shade = (int)(255 * FACE_SHADE[face] * mul);
            for (float[] vertex : FACE_VERTS[face]) {
                float x = x0 + vertex[0] * sx, y = y0 + vertex[1] * sy, z = z0 + vertex[2] * sz;
                float u = face == 2 ? 1 - x : face == 4 ? z : face == 5 ? 1 - z : x;
                float v = face == 0 ? 1 - z : face == 1 ? z : 1 - y;
                vb.f(wx + rotX(dir,x,z)).f(wy + y).f(wz + rotZ(dir,x,z))
                        .f(0.001f + 0.998f * u).f(0.001f + 0.998f * v)
                        .b(tile % Textures.PER).b(tile / Textures.PER)
                        .b(shade).b(shade).b(shade).b(255).b(sl).b(bl);
            }
            vb.verts += 4;
        }
    }

    private static boolean wallConnects(int nid) {
        return Block.opaque[nid] || Block.isWall(nid) || Block.render[nid] == Block.R_FENCE_GATE || Block.isPane(nid) || nid == Block.IRON_BARS;
    }

    private static void emitWall(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, t = Block.tex[id][2];
        float p = 1f / 16f;
        emitRotPixelBoxVB(vb, wx, y, wz, 0, 4 * p, 0, 4 * p, 8 * p, 1f, 8 * p, t, sl, bl, 0.95f);
        if (wallConnects(sampleBlock(nb, lx, y, lz - 1))) emitRotPixelBoxVB(vb, wx, y, wz, 0, 5 * p, 0, 0, 6 * p, 14 * p, 4 * p, t, sl, bl, 0.92f);
        if (wallConnects(sampleBlock(nb, lx, y, lz + 1))) emitRotPixelBoxVB(vb, wx, y, wz, 0, 5 * p, 0, 12 * p, 6 * p, 14 * p, 4 * p, t, sl, bl, 0.92f);
        if (wallConnects(sampleBlock(nb, lx - 1, y, lz))) emitRotPixelBoxVB(vb, wx, y, wz, 0, 0, 0, 5 * p, 4 * p, 14 * p, 6 * p, t, sl, bl, 0.92f);
        if (wallConnects(sampleBlock(nb, lx + 1, y, lz))) emitRotPixelBoxVB(vb, wx, y, wz, 0, 12 * p, 0, 5 * p, 4 * p, 14 * p, 6 * p, t, sl, bl, 0.92f);
    }

    private static void emitCarpet(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        float p = 1f / 16f;
        emitRotPixelBoxVB(vb, bx0 + lx, y, bz0 + lz, 0, 0f, 0f, 0f, 1f, p, 1f, Block.tex[id][1], sl, bl, 0.98f);
    }

    private static void emitCandle(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int count = (meta & 3) + 1;
        boolean lit = (meta & 4) != 0;
        int sl = sampleSky(nb, lx, y, lz) << 4;
        int bl = (lit ? Math.max(3 * count, sampleBlk(nb, lx, y, lz)) : sampleBlk(nb, lx, y, lz)) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, t = Block.candleTex(id, lit);
        float p = 1f / 16f;
        int[][] spec = count == 1 ? new int[][]{{7, 7, 6}}
                : (count == 2 ? new int[][]{{5, 7, 6}, {9, 6, 5}}
                : (count == 3 ? new int[][]{{5, 7, 6}, {9, 6, 5}, {7, 9, 3}}
                : new int[][]{{5, 5, 6}, {9, 5, 5}, {5, 9, 3}, {9, 9, 5}}));
        for (int i = 0; i < spec.length; i++) {
            float x0 = spec[i][0] * p, z0 = spec[i][1] * p;
            int hPx = spec[i][2];
            float h = hPx * p;
            emitOrientedBoxCap(vb, wx, y, wz, 1, x0, 0f, z0, x0 + 2 * p, h, z0 + 2 * p,
                    t, t, t, t, 0f, 6 * p, 2 * p, 8 * p, 0f, (14 - hPx) * p, 2 * p, 14 * p, false, sl, bl);
            emitRotQuadVB(vb, wx, y, wz, 0, x0, 0.0005f, z0 + 2 * p, x0, 0.0005f, z0,
                    x0 + 2 * p, 0.0005f, z0, x0 + 2 * p, 0.0005f, z0 + 2 * p, t, 0f, 14 * p, 2 * p, 1f, sl, bl, 165);
            // Center wick (1px opaque dot at (0,5) on candle.png)
            float cx = wx + x0 + p, cz = wz + z0 + p, wr = 0.35f * p, wy0 = y + h, wy1 = y + h + 1.2f * p;
            emitFlatColoredQuad(vb, cx - wr, wy1, cz, cx - wr, wy0, cz, cx + wr, wy0, cz, cx + wr, wy1, cz,
                    t, 0f, 5 * p, 1 * p, 6 * p, 240, 240, 240, sl, bl);
            emitFlatColoredQuad(vb, cx, wy1, cz - wr, cx, wy0, cz - wr, cx, wy0, cz + wr, cx, wy1, cz + wr,
                    t, 0f, 5 * p, 1 * p, 6 * p, 240, 240, 240, sl, bl);
            if (lit) {
                float fr = 0.75f * p, fy0 = wy1, fy1 = wy1 + 1.8f * p;
                int ft = Block.tex[Block.TORCH][2];
                emitFlatColoredQuad(vb, cx - fr, fy1, cz, cx - fr, fy0, cz, cx + fr, fy0, cz, cx + fr, fy1, cz,
                        ft, 7 * p, 5 * p, 9 * p, 7 * p, 255, 255, 255, sl, 240);
                emitFlatColoredQuad(vb, cx, fy1, cz - fr, cx, fy0, cz - fr, cx, fy0, cz + fr, cx, fy1, cz + fr,
                        ft, 7 * p, 5 * p, 9 * p, 7 * p, 255, 255, 255, sl, 240);
            }
        }
    }

    private static void emitRod(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, curBl = sampleBlk(nb, lx, y, lz);
        int bl = (id == Block.END_ROD ? Math.max(14, curBl) : curBl) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, t = Block.tex[id][2];
        float p = 1f / 16f;
        if (id == Block.CHAIN) {
            emitFlatColoredQuad(vb, wx + 6 * p, y + 1f, wz + 6 * p, wx + 6 * p, y, wz + 6 * p, wx + 10 * p, y, wz + 10 * p, wx + 10 * p, y + 1f, wz + 10 * p, t, 0f, 0f, 4 * p, 1f, 240, 240, 240, sl, bl);
            emitFlatColoredQuad(vb, wx + 10 * p, y + 1f, wz + 10 * p, wx + 10 * p, y, wz + 10 * p, wx + 6 * p, y, wz + 6 * p, wx + 6 * p, y + 1f, wz + 6 * p, t, 0f, 0f, 4 * p, 1f, 240, 240, 240, sl, bl);
            emitFlatColoredQuad(vb, wx + 6 * p, y + 1f, wz + 10 * p, wx + 6 * p, y, wz + 10 * p, wx + 10 * p, y, wz + 6 * p, wx + 10 * p, y + 1f, wz + 6 * p, t, 4 * p, 0f, 8 * p, 1f, 240, 240, 240, sl, bl);
            emitFlatColoredQuad(vb, wx + 10 * p, y + 1f, wz + 6 * p, wx + 10 * p, y, wz + 6 * p, wx + 6 * p, y, wz + 10 * p, wx + 6 * p, y + 1f, wz + 10 * p, t, 4 * p, 0f, 8 * p, 1f, 240, 240, 240, sl, bl);
            return;
        }
        int mDir = meta & 7;
        int dir = Math.min(5, mDir == 0 ? 1 : (mDir == 1 ? 0 : mDir));
        if (id == Block.END_ROD) {
            emitOrientedBoxCap(vb, wx, y, wz, dir, 6 * p, 0f, 6 * p, 10 * p, 1 * p, 10 * p, t, t, t, t,
                    2 * p, 2 * p, 6 * p, 6 * p, 2 * p, 6 * p, 6 * p, 7 * p, false, sl, bl);
            emitOrientedBoxCap(vb, wx, y, wz, dir, 7 * p, 1 * p, 7 * p, 9 * p, 1f, 9 * p, t, t, t, t,
                    2 * p, 0f, 4 * p, 2 * p, 0f, 0f, 2 * p, 14 * p, false, sl, bl);
        } else {
            if (id == Block.LIGHTNING_ROD && (meta & 8) != 0) t = Block.texLightningRodOn;
            emitOrientedBoxCap(vb, wx, y, wz, dir, 7 * p, 0f, 7 * p, 9 * p, 12 * p, 9 * p, t, t, t, t,
                    0f, 4 * p, 2 * p, 6 * p, 0f, 4 * p, 2 * p, 1f, false, sl, bl);
            emitOrientedBoxCap(vb, wx, y, wz, dir, 6 * p, 12 * p, 6 * p, 10 * p, 1f, 10 * p, t, t, t, t,
                    0f, 0f, 4 * p, 4 * p, 0f, 0f, 4 * p, 4 * p, false, sl, bl);
        }
    }

    private static void emitCauldron(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int sideT = Block.tex[id][2], topT = Block.tex[id][1], innerT = Block.texCauldronInner, botT = Block.tex[id][0];
        float p = 1f / 16f;
        emitRotBoxVB(vb, wx, y, wz, 0, 2 * p, 3 * p, 2 * p, 12 * p, 1 * p, 12 * p, innerT, 2 * p, 2 * p, 14 * p, 14 * p, sl, bl, 0.85f);
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 0f, 0f, 1f, 1f, 2 * p, sideT, 0f, 0f, 1f, 1f, sl, bl, 0.92f);
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 0f, 14 * p, 1f, 1f, 2 * p, sideT, 0f, 0f, 1f, 1f, sl, bl, 0.92f);
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 0f, 2 * p, 2 * p, 1f, 12 * p, sideT, 2 * p, 0f, 14 * p, 1f, sl, bl, 0.88f);
        emitRotBoxVB(vb, wx, y, wz, 0, 14 * p, 0f, 2 * p, 2 * p, 1f, 12 * p, sideT, 2 * p, 0f, 14 * p, 1f, sl, bl, 0.88f);
        emitFlatColoredQuad(vb, wx, y + 1.0005f, wz, wx, y + 1.0005f, wz + 2 * p, wx + 1f, y + 1.0005f, wz + 2 * p, wx + 1f, y + 1.0005f, wz, topT, 0f, 0f, 1f, 2 * p, 255, 255, 255, sl, bl);
        emitFlatColoredQuad(vb, wx, y + 1.0005f, wz + 14 * p, wx, y + 1.0005f, wz + 1f, wx + 1f, y + 1.0005f, wz + 1f, wx + 1f, y + 1.0005f, wz + 14 * p, topT, 0f, 14 * p, 1f, 1f, 255, 255, 255, sl, bl);
        emitFlatColoredQuad(vb, wx, y + 1.0005f, wz + 2 * p, wx, y + 1.0005f, wz + 14 * p, wx + 2 * p, y + 1.0005f, wz + 14 * p, wx + 2 * p, y + 1.0005f, wz + 2 * p, topT, 0f, 2 * p, 2 * p, 14 * p, 255, 255, 255, sl, bl);
        emitFlatColoredQuad(vb, wx + 14 * p, y + 1.0005f, wz + 2 * p, wx + 14 * p, y + 1.0005f, wz + 14 * p, wx + 1f, y + 1.0005f, wz + 14 * p, wx + 1f, y + 1.0005f, wz + 2 * p, topT, 14 * p, 2 * p, 1f, 14 * p, 255, 255, 255, sl, bl);
        emitRotQuadVB(vb, wx, y, wz, 0, 0f, 0.002f, 1f, 0f, 0.002f, 0f, 1f, 0.002f, 0f, 1f, 0.002f, 1f, botT, 0f, 0f, 1f, 1f, sl, bl, 160);
        int lvl = meta & 3, fill = (meta >> 2) & 3;
        if (lvl > 0) {
            float fy = y + (5 + lvl * 3) * p;
            int ft = fill == 2 ? Block.texLavaStill : (fill == 3 ? Block.texPowderSnow : Block.texWaterStill);
            int rgb = (fill <= 1) ? 0x3F76E4 : 0xFFFFFF;
            int fbl = fill == 2 ? 240 : bl;
            emitFlatColoredQuad(vb, wx + 2 * p, fy, wz + 2 * p, wx + 2 * p, fy, wz + 14 * p, wx + 14 * p, fy, wz + 14 * p, wx + 14 * p, fy, wz + 2 * p,
                    ft, 2 * p, 2 * p, 14 * p, 14 * p, (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, sl, fbl);
        }
    }

    private static void emitFenceGate(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, t = Block.tex[id][2], dir = meta & 3;
        float p = 1f / 16f;
        emitRotPixelBoxVB(vb, wx, y, wz, dir, 0f, 5 * p, 7 * p, 2 * p, 11 * p, 2 * p, t, sl, bl, 0.94f);
        emitRotPixelBoxVB(vb, wx, y, wz, dir, 14 * p, 5 * p, 7 * p, 2 * p, 11 * p, 2 * p, t, sl, bl, 0.94f);
        if ((meta & 4) == 0) {
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 2 * p, 12 * p, 7 * p, 12 * p, 3 * p, 2 * p, t, sl, bl, 0.97f);
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 2 * p, 6 * p, 7 * p, 12 * p, 3 * p, 2 * p, t, sl, bl, 0.97f);
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 6 * p, 9 * p, 7 * p, 4 * p, 3 * p, 2 * p, t, sl, bl, 0.97f);
        } else {
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 0f, 12 * p, 9 * p, 2 * p, 3 * p, 6 * p, t, sl, bl, 0.96f);
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 0f, 6 * p, 9 * p, 2 * p, 3 * p, 6 * p, t, sl, bl, 0.96f);
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 0f, 9 * p, 13 * p, 2 * p, 3 * p, 2 * p, t, sl, bl, 0.96f);
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 14 * p, 12 * p, 9 * p, 2 * p, 3 * p, 6 * p, t, sl, bl, 0.96f);
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 14 * p, 6 * p, 9 * p, 2 * p, 3 * p, 6 * p, t, sl, bl, 0.96f);
            emitRotPixelBoxVB(vb, wx, y, wz, dir, 14 * p, 9 * p, 13 * p, 2 * p, 3 * p, 2 * p, t, sl, bl, 0.96f);
        }
    }

    private static void emitTripwireHook(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, dir = meta & 3;
        boolean att = (meta & 4) != 0, pwr = (meta & 8) != 0;
        float p = 1f / 16f;
        int plankT = Block.tex[Block.OAK_PLANKS][2];
        int hookT = Block.tex[Block.TRIPWIRE_HOOK][2];
        emitRotBoxVB(vb, wx, y, wz, dir, 6 * p, 1 * p, 14 * p, 4 * p, 8 * p, 2 * p, plankT, 6 * p, 4 * p, 10 * p, 12 * p, sl, bl, 0.95f);
        float hy = pwr ? 3.5f * p : (att ? 4.5f * p : 6.0f * p);
        emitRotBoxVB(vb, wx, y, wz, dir, 7 * p, hy, 8 * p, 2 * p, 2 * p, 6 * p, hookT, 7 * p, 9 * p, 9 * p, 15 * p, sl, bl, 0.95f);
        emitRotBoxVB(vb, wx, y, wz, dir, 6 * p, hy - p, 6 * p, 4 * p, 1 * p, 4 * p, hookT, 5 * p, 3 * p, 11 * p, 8 * p, sl, bl, 0.95f);
        if (att) {
            emitRotQuadVB(vb, wx, y, wz, dir, 7.5f * p, hy - 0.5f * p, 7 * p, 7.5f * p, 1.5f * p, 0f,
                    8.5f * p, 1.5f * p, 0f, 8.5f * p, hy - 0.5f * p, 7 * p, Block.tex[Block.TRIPWIRE][2], 0f, 0f, 1f, 2 * p, sl, bl, 240);
            emitRotQuadVB(vb, wx, y, wz, dir, 8.5f * p, hy - 0.5f * p, 7 * p, 8.5f * p, 1.5f * p, 0f,
                    7.5f * p, 1.5f * p, 0f, 7.5f * p, hy - 0.5f * p, 7 * p, Block.tex[Block.TRIPWIRE][2], 0f, 0f, 1f, 2 * p, sl, bl, 240);
        }
    }

    private static void emitTripwire(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, t = Block.tex[Block.TRIPWIRE][2];
        float p = 1f / 16f;
        float hy = (meta & 2) != 0 ? 1.5f * p : 1.0f * p;
        int nN = sampleBlock(nb, lx, y, lz - 1), nS = sampleBlock(nb, lx, y, lz + 1);
        int nW = sampleBlock(nb, lx - 1, y, lz), nE = sampleBlock(nb, lx + 1, y, lz);
        boolean ns = (nN == Block.TRIPWIRE || nN == Block.TRIPWIRE_HOOK || nS == Block.TRIPWIRE || nS == Block.TRIPWIRE_HOOK);
        boolean ew = (nW == Block.TRIPWIRE || nW == Block.TRIPWIRE_HOOK || nE == Block.TRIPWIRE || nE == Block.TRIPWIRE_HOOK);
        if (!ns && !ew) { ns = true; ew = true; }
        int c = (meta & 1) != 0 ? 255 : 225;
        if (ns) {
            emitFlatColoredQuad(vb, wx + 7.5f * p, y + hy, wz, wx + 7.5f * p, y + hy, wz + 1f,
                    wx + 8.5f * p, y + hy, wz + 1f, wx + 8.5f * p, y + hy, wz, t, 0f, 0f, 1f, 2 * p, c, c, c, sl, bl);
            emitFlatColoredQuad(vb, wx + 8.5f * p, y + hy, wz, wx + 8.5f * p, y + hy, wz + 1f,
                    wx + 7.5f * p, y + hy, wz + 1f, wx + 7.5f * p, y + hy, wz, t, 0f, 0f, 1f, 2 * p, c, c, c, sl, bl);
        }
        if (ew) {
            emitFlatColoredQuad(vb, wx, y + hy, wz + 8.5f * p, wx + 1f, y + hy, wz + 8.5f * p,
                    wx + 1f, y + hy, wz + 7.5f * p, wx, y + hy, wz + 7.5f * p, t, 0f, 0f, 1f, 2 * p, c, c, c, sl, bl);
            emitFlatColoredQuad(vb, wx, y + hy, wz + 7.5f * p, wx + 1f, y + hy, wz + 7.5f * p,
                    wx + 1f, y + hy, wz + 8.5f * p, wx, y + hy, wz + 8.5f * p, t, 0f, 0f, 1f, 2 * p, c, c, c, sl, bl);
        }
    }

    private static void emitScaffolding(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int topT = Block.tex[id][1], botT = Block.tex[id][0], sideT = Block.tex[id][2];
        float p = 1f / 16f;
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 14 * p, 0f, 1f, 2 * p, 1f, topT, 0f, 0f, 1f, 1f, sl, bl, 1.0f);
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 0f, 0f, 2 * p, 14 * p, 2 * p, sideT, 0f, 2 * p, 2 * p, 1f, sl, bl, 0.94f);
        emitRotBoxVB(vb, wx, y, wz, 0, 14 * p, 0f, 0f, 2 * p, 14 * p, 2 * p, sideT, 14 * p, 2 * p, 1f, 1f, sl, bl, 0.94f);
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 0f, 14 * p, 2 * p, 14 * p, 2 * p, sideT, 0f, 2 * p, 2 * p, 1f, sl, bl, 0.94f);
        emitRotBoxVB(vb, wx, y, wz, 0, 14 * p, 0f, 14 * p, 2 * p, 14 * p, 2 * p, sideT, 14 * p, 2 * p, 1f, 1f, sl, bl, 0.94f);
        if ((meta & 7) > 0) {
            emitRotBoxVB(vb, wx, y, wz, 0, 0f, 0f, 0f, 1f, 2 * p, 1f, botT, 0f, 0f, 1f, 1f, sl, bl, 0.88f);
        }
    }

    private static void emitHopper(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, sideT = Block.tex[id][2], topT = Block.tex[id][1], inT = Block.texHopperInside;
        float p = 1f / 16f;
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 10 * p, 0f, 1f, 6 * p, 2 * p, sideT, 0f, 0f, 1f, 6 * p, sl, bl, 0.94f);
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 10 * p, 14 * p, 1f, 6 * p, 2 * p, sideT, 0f, 0f, 1f, 6 * p, sl, bl, 0.94f);
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 10 * p, 2 * p, 2 * p, 6 * p, 12 * p, sideT, 2 * p, 0f, 14 * p, 6 * p, sl, bl, 0.90f);
        emitRotBoxVB(vb, wx, y, wz, 0, 14 * p, 10 * p, 2 * p, 2 * p, 6 * p, 12 * p, sideT, 2 * p, 0f, 14 * p, 6 * p, sl, bl, 0.90f);
        emitFlatColoredQuad(vb, wx, y + 1.0005f, wz, wx, y + 1.0005f, wz + 2 * p, wx + 1f, y + 1.0005f, wz + 2 * p, wx + 1f, y + 1.0005f, wz, topT, 0f, 0f, 1f, 2 * p, 255, 255, 255, sl, bl);
        emitFlatColoredQuad(vb, wx, y + 1.0005f, wz + 14 * p, wx, y + 1.0005f, wz + 1f, wx + 1f, y + 1.0005f, wz + 1f, wx + 1f, y + 1.0005f, wz + 14 * p, topT, 0f, 14 * p, 1f, 1f, 255, 255, 255, sl, bl);
        emitFlatColoredQuad(vb, wx, y + 1.0005f, wz + 2 * p, wx, y + 1.0005f, wz + 14 * p, wx + 2 * p, y + 1.0005f, wz + 14 * p, wx + 2 * p, y + 1.0005f, wz + 2 * p, topT, 0f, 2 * p, 2 * p, 14 * p, 255, 255, 255, sl, bl);
        emitFlatColoredQuad(vb, wx + 14 * p, y + 1.0005f, wz + 2 * p, wx + 14 * p, y + 1.0005f, wz + 14 * p, wx + 1f, y + 1.0005f, wz + 14 * p, wx + 1f, y + 1.0005f, wz + 2 * p, topT, 14 * p, 2 * p, 1f, 14 * p, 255, 255, 255, sl, bl);
        emitRotBoxVB(vb, wx, y, wz, 0, 2 * p, 10 * p, 2 * p, 12 * p, 1 * p, 12 * p, inT, 2 * p, 2 * p, 14 * p, 14 * p, sl, bl, 0.85f);
        emitRotBoxVB(vb, wx, y, wz, 0, 4 * p, 4 * p, 4 * p, 8 * p, 6 * p, 8 * p, sideT, 4 * p, 6 * p, 12 * p, 12 * p, sl, bl, 0.88f);
        int spoutDir = meta & 7;
        float sx0 = spoutDir == 4 ? 0f : (spoutDir == 5 ? 12 * p : 6 * p);
        float sz0 = spoutDir == 2 ? 0f : (spoutDir == 3 ? 12 * p : 6 * p);
        float sy0 = (spoutDir >= 2 && spoutDir <= 5) ? 4 * p : 0f;
        emitRotBoxVB(vb, wx, y, wz, 0, sx0, sy0, sz0, 4 * p, 4 * p, 4 * p, sideT, 6 * p, 12 * p, 10 * p, 1f, sl, bl, 0.84f);
    }

    private static void emitBeacon(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float p = 1f / 16f;
        emitRotPixelBoxVB(vb, wx, y, wz, 0, 2 * p, 0f, 2 * p, 12 * p, 3 * p, 12 * p, Block.tex[Block.OBSIDIAN][2], sl, 240, 0.92f);
        emitRotBoxVB(vb, wx, y, wz, 0, 3 * p, 3 * p, 3 * p, 10 * p, 10 * p, 10 * p, Block.texBeaconCore, 0f, 0f, 1f, 1f, sl, 240, 1.0f);
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 0f, 0f, 1f, 1f, 1f, Block.tex[Block.GLASS][2], 0f, 0f, 1f, 1f, sl, 240, 1.0f);
    }

    private static void emitSeaPickle(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int count = (meta & 3) + 1;
        boolean wet = (meta & 4) != 0;
        int sl = sampleSky(nb, lx, y, lz) << 4;
        int bl = (wet ? Math.max(6 + 3 * (count - 1), sampleBlk(nb, lx, y, lz)) : sampleBlk(nb, lx, y, lz)) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, t = Block.tex[id][2];
        float p = 1f / 16f;
        int[][] spec = count == 1 ? new int[][]{{6, 6, 6}}
                : (count == 2 ? new int[][]{{3, 6, 6}, {9, 7, 5}}
                : (count == 3 ? new int[][]{{4, 5, 6}, {9, 5, 5}, {6, 10, 7}}
                : new int[][]{{3, 4, 6}, {9, 4, 5}, {4, 10, 7}, {9, 9, 6}}));
        float capU0 = wet ? 4 * p : 8 * p, capU1 = wet ? 8 * p : 12 * p;
        for (int i = 0; i < spec.length; i++) {
            float x0 = spec[i][0] * p, z0 = spec[i][1] * p;
            int hPx = spec[i][2];
            float h = hPx * p;
            float sideU0 = (i & 3) * 4 * p, sideU1 = sideU0 + 4 * p;
            emitOrientedBoxCap(vb, wx, y, wz, 1, x0, 0f, z0, x0 + 4 * p, h, z0 + 4 * p,
                    t, t, t, t, capU0, 1 * p, capU1, 5 * p, sideU0, 5 * p, sideU1, (5 + hPx) * p, false, sl, bl);
            emitRotQuadVB(vb, wx, y, wz, 0, x0, 0.0005f, z0 + 4 * p, x0, 0.0005f, z0,
                    x0 + 4 * p, 0.0005f, z0, x0 + 4 * p, 0.0005f, z0 + 4 * p, t, 8 * p, 11 * p, 12 * p, 15 * p, sl, bl, 165);
            // Glowing top tip/bud (exact sea_pickle.png upper-left bright bud pixels)
            float cx = wx + x0 + 2 * p, cz = wz + z0 + 2 * p, br = 1.0f * p, by0 = y + h, by1 = y + h + 1.4f * p;
            int tipBl = wet ? 240 : bl;
            emitFlatColoredQuad(vb, cx - br, by1, cz, cx - br, by0, cz, cx + br, by0, cz, cx + br, by1, cz,
                    t, 1 * p, 1 * p, 3 * p, 4 * p, 255, 255, 255, sl, tipBl);
            emitFlatColoredQuad(vb, cx, by1, cz - br, cx, by0, cz - br, cx, by0, cz + br, cx, by1, cz + br,
                    t, 1 * p, 1 * p, 3 * p, 4 * p, 255, 255, 255, sl, tipBl);
        }
    }

    private static void emitConduit(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4;
        float p = 1f / 16f;
        emitRotBoxVB(vb, bx0 + lx, y, bz0 + lz, 0, 5 * p, 5 * p, 5 * p, 6 * p, 6 * p, 6 * p, Block.tex[id][2], 2 * p, 2 * p, 14 * p, 14 * p, sl, 240, 1.0f);
    }

    private static void emitDaylightDetector(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id, int meta) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        int topT = (meta & 1) != 0 ? Block.texDaylightInvertedTop : Block.tex[id][1];
        int sideT = Block.tex[id][2], botT = Block.tex[id][0];
        float p = 1f / 16f;
        emitRotBoxVB(vb, wx, y, wz, 0, 0f, 0f, 0f, 1f, 6 * p, 1f, sideT, 0f, 10 * p, 1f, 1f, sl, bl, 0.94f);
        emitFlatColoredQuad(vb, wx, y + 6 * p + 0.0005f, wz, wx, y + 6 * p + 0.0005f, wz + 1f, wx + 1f, y + 6 * p + 0.0005f, wz + 1f, wx + 1f, y + 6 * p + 0.0005f, wz, topT, 0f, 0f, 1f, 1f, 255, 255, 255, sl, bl);
        emitRotQuadVB(vb, wx, y, wz, 0, 0f, 0.0005f, 1f, 0f, 0.0005f, 0f, 1f, 0.0005f, 0f, 1f, 0.0005f, 1f, botT, 0f, 0f, 1f, 1f, sl, bl, 160);
    }

    private static void emitDecoratedPot(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz;
        float p = 1f / 16f;
        emitRotBoxVB(vb, wx, y, wz, 0, p, 0f, p, 14 * p, 14 * p, 14 * p, Block.texDecoratedPotSide, p, 0f, 15 * p, 1f, sl, bl, 0.95f);
        emitFlatColoredQuad(vb, wx + p, y + 14 * p + 0.0004f, wz + p, wx + p, y + 14 * p + 0.0004f, wz + 15 * p,
                wx + 15 * p, y + 14 * p + 0.0004f, wz + 15 * p, wx + 15 * p, y + 14 * p + 0.0004f, wz + p,
                Block.texDecoratedPotBase, p, p, 15 * p, 15 * p, 240, 240, 240, sl, bl);
        emitRotQuadVB(vb, wx, y, wz, 0, p, 0.0004f, 15 * p, p, 0.0004f, p, 15 * p, 0.0004f, p, 15 * p, 0.0004f, 15 * p,
                Block.texDecoratedPotBase, p, p, 15 * p, 15 * p, sl, bl, 160);
        emitRotBoxVB(vb, wx, y, wz, 0, 5 * p, 14 * p, 5 * p, 6 * p, 1 * p, 6 * p, Block.texDecoratedPotNeck, 0f, 0f, 1f, 1f, sl, bl, 0.94f);
        emitRotBoxVB(vb, wx, y, wz, 0, 4 * p, 15 * p, 4 * p, 8 * p, 1 * p, 8 * p, Block.texDecoratedPotCollar, 0f, 0f, 1f, 1f, sl, bl, 0.97f);
        emitFlatColoredQuad(vb, wx + 4 * p, y + 1.0004f, wz + 4 * p, wx + 4 * p, y + 1.0004f, wz + 12 * p,
                wx + 12 * p, y + 1.0004f, wz + 12 * p, wx + 12 * p, y + 1.0004f, wz + 4 * p,
                Block.texDecoratedPotCap, 0f, 0f, 1f, 1f, 255, 255, 255, sl, bl);
    }

    private static void emitHeavyCore(GL.VB vb, Chunk[] nb, int bx0, int bz0, int lx, int y, int lz, int id) {
        int sl = sampleSky(nb, lx, y, lz) << 4, bl = sampleBlk(nb, lx, y, lz) << 4;
        int wx = bx0 + lx, wz = bz0 + lz, t = Block.tex[id][2];
        float p = 1f / 16f;
        emitOrientedBoxCap(vb, wx, y, wz, 1, 4 * p, 0f, 4 * p, 12 * p, 8 * p, 12 * p,
                t, t, t, t, 8 * p, 0f, 1f, 8 * p, 0f, 0f, 8 * p, 8 * p, false, sl, bl);
        emitRotQuadVB(vb, wx, y, wz, 0, 4 * p, 0.0005f, 12 * p, 4 * p, 0.0005f, 4 * p,
                12 * p, 0.0005f, 4 * p, 12 * p, 0.0005f, 12 * p, t, 0f, 8 * p, 8 * p, 1f, sl, bl, 175);
    }

    public void delete() {
        deleted = true;
        if (solidMesh != null) { solidMesh.delete(); solidMesh = null; }
        if (cutoutMesh != null) { cutoutMesh.delete(); cutoutMesh = null; }
        if (transMesh != null) { transMesh.delete(); transMesh = null; }
    }
}
