package javacraft;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.zip.GZIPInputStream;

/**
 * Loads official Minecraft 1.21.1 GZIP-compressed .nbt village templates from ./structures/village
 * (plains, desert, savanna, taiga, snowy) and stamps biome villages deterministically chunk-by-chunk.
 */
public final class VillageGen {
    private static final int[] CW_DIRS = {0, 3, 1, 2}; // 0:-Z(N), 3:+X(E), 1:+Z(S), 2:-X(W)
    private static final String[] BIOMES = {"plains", "desert", "savanna", "taiga", "snowy"};

    private static final class PaletteEntry {
        final int blockId;
        final String rawName;
        final Map<String, String> props;
        final boolean skip, isJigsaw, isChest, isBed;

        PaletteEntry(int blockId, String rawName, Map<String, String> props,
                     boolean skip, boolean isJigsaw, boolean isChest, boolean isBed) {
            this.blockId = blockId;
            this.rawName = rawName;
            this.props = props;
            this.skip = skip;
            this.isJigsaw = isJigsaw;
            this.isChest = isChest;
            this.isBed = isBed;
        }
    }

    private static final class NbtBlock {
        final int x, y, z, state;

        NbtBlock(int x, int y, int z, int state) {
            this.x = x; this.y = y; this.z = z; this.state = state;
        }
    }

    private static final class Template {
        final String name;
        final int sx, sy, sz;
        final PaletteEntry[] palette;
        final NbtBlock[] blocks;

        Template(String name, int sx, int sy, int sz, PaletteEntry[] palette, NbtBlock[] blocks) {
            this.name = name;
            this.sx = sx; this.sy = sy; this.sz = sz;
            this.palette = palette;
            this.blocks = blocks;
        }
    }

    private static final class BiomeTemplates {
        final List<Template> townCenters = new ArrayList<>();
        final List<Template> houses = new ArrayList<>();
    }

    private static final Map<String, BiomeTemplates> CACHE = new HashMap<>();

    private static BiomeTemplates getTemplates(String biomeDir) {
        synchronized (CACHE) {
            BiomeTemplates bt = CACHE.get(biomeDir);
            if (bt != null) return bt;
            bt = new BiomeTemplates();
            loadDir(new File("structures/village/" + biomeDir + "/town_centers"), bt.townCenters);
            loadDir(new File("structures/village/" + biomeDir + "/houses"), bt.houses);
            CACHE.put(biomeDir, bt);
            return bt;
        }
    }

    public static int templateCount(String biomeDir) {
        BiomeTemplates bt = getTemplates(biomeDir);
        return bt.townCenters.size() + bt.houses.size();
    }

    private static void loadDir(File dir, List<Template> out) {
        if (!dir.isDirectory()) return;
        File[] files = dir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".nbt"));
        if (files == null || files.length == 0) return;
        Arrays.sort(files);
        for (File f : files) {
            try {
                Template t = parseTemplate(f);
                if (t != null && t.sx > 0 && t.sz > 0) out.add(t);
            } catch (Exception ignored) {}
        }
    }

    public static String biomeFolder(int worldBiome) {
        if (worldBiome == WorldGen.BIOME_DESERT) return "desert";
        if (worldBiome == WorldGen.BIOME_SAVANNA) return "savanna";
        if (worldBiome == WorldGen.BIOME_TAIGA || worldBiome == WorldGen.BIOME_OLD_GROWTH_TAIGA) return "taiga";
        if (worldBiome == WorldGen.BIOME_SNOWY_PLAINS || worldBiome == WorldGen.BIOME_SNOWY_TAIGA) return "snowy";
        return "plains";
    }

    public static void stampVillage(WorldGen wg, Chunk c, int vx, int vy, int vz, int biome) {
        String folder = biomeFolder(biome);
        BiomeTemplates bt = getTemplates(folder);
        if (bt.townCenters.isEmpty() || bt.houses.isEmpty()) return;

        int vBiome = VillagerTrades.biomeOutfitFromWorldBiome(biome);
        boolean isDesert = folder.equals("desert");
        int pathBlock = isDesert ? Block.SMOOTH_SANDSTONE : Block.DIRT_PATH;
        int baseBlock = isDesert ? Block.SANDSTONE : Block.COBBLESTONE;
        int bridgePlank = isDesert ? Block.OAK_PLANKS : (folder.equals("savanna") ? Block.ACACIA_PLANKS
                : ((folder.equals("taiga") || folder.equals("snowy")) ? Block.SPRUCE_PLANKS : Block.OAK_PLANKS));
        if (folder.equals("taiga") || folder.equals("snowy")) baseBlock = Block.MOSSY_COBBLE;

        Random rng = new Random(Noise.hash2(wg.seed() ^ 0x51A7E29CL, vx >> 4, vz >> 4));

        // 1. Terrain-adaptive branched road network (main cross + T-junction side spurs + bridges over water)
        for (int d = -38; d <= 38; d++) {
            for (int w = -1; w <= 1; w++) {
                stampRoadBlock(wg, c, vx + d, vz + w, pathBlock, bridgePlank);
                stampRoadBlock(wg, c, vx + w, vz + d, pathBlock, bridgePlank);
            }
        }
        for (int sd = -18; sd <= 18; sd++) {
            for (int w = 0; w <= 1; w++) {
                stampRoadBlock(wg, c, vx + 20 + w, vz + sd, pathBlock, bridgePlank);
                stampRoadBlock(wg, c, vx - 20 + w, vz + sd, pathBlock, bridgePlank);
                stampRoadBlock(wg, c, vx + sd, vz + 20 + w, pathBlock, bridgePlank);
                stampRoadBlock(wg, c, vx + sd, vz - 20 + w, pathBlock, bridgePlank);
            }
        }

        // Street lamp posts along main & side roads
        int[][] lamps = {
                {vx + 10, vz + 2}, {vx - 10, vz - 2}, {vx + 2, vz + 12},
                {vx - 2, vz - 12}, {vx + 22, vz + 9}, {vx - 22, vz - 9}
        };
        for (int[] lp : lamps) stampLampPost(wg, c, lp[0], lp[1], bridgePlank);

        // 2. Town Center (1 official NBT template centered at vx, vz) + Bell + 1-2 Iron Golems
        Template tc = bt.townCenters.get(rng.nextInt(bt.townCenters.size()));
        int tcRot = rng.nextInt(4);
        int tcW = (tcRot & 1) == 0 ? tc.sx : tc.sz;
        int tcD = (tcRot & 1) == 0 ? tc.sz : tc.sx;
        int tcX = vx - tcW / 2, tcZ = vz - tcD / 2;
        int tcY = Math.max(wg.worldType == 1 ? 3 : WorldGen.SEA_LEVEL + 1, wg.heightAt(vx, vz));
        stampTemplate(wg, c, tc, tcX, tcY, tcZ, tcRot, pathBlock, baseBlock, vBiome, VillagerTrades.PROF_NITWIT, false);
        int golemCount = 1 + rng.nextInt(2);
        for (int g = 0; g < golemCount; g++) {
            int gx = vx + (g == 0 ? 2 : -3), gz = vz + (g == 0 ? 2 : -3);
            int gy = Math.max(wg.worldType == 1 ? 3 : WorldGen.SEA_LEVEL + 1, wg.heightAt(gx, gz));
            wg.addPendingStructureMob(c, gx, gy + 1, gz, MobRegistry.IRON_GOLEM);
        }

        // 3. Up to 10 diverse Biome Houses / Workshops / Farms / Animal Pens along the roads
        List<Template> pool = new ArrayList<>(bt.houses);
        Collections.shuffle(pool, rng);
        int[][] offsets = {
                {10, 6, 0}, {-22, 6, 0}, {10, -20, 1}, {-22, -20, 1},
                {24, -6, 3}, {-34, -6, 2}, {-6, 23, 0}, {-6, -33, 1},
                {24, 12, 3}, {-34, 12, 2}
        };
        int houseGoal = 8 + rng.nextInt(3); // 7..10 varied buildings
        for (int i = 0; i < houseGoal && i < offsets.length; i++) {
            int ox = offsets[i][0] + rng.nextInt(3) - 1;
            int oz = offsets[i][1] + rng.nextInt(3) - 1;
            int rot = offsets[i][2];
            Template h = pool.get(i % pool.size());
            int hx = vx + ox, hz = vz + oz;
            int hw = (rot & 1) == 0 ? h.sx : h.sz;
            int hd = (rot & 1) == 0 ? h.sz : h.sx;
            int hy = Math.max(wg.worldType == 1 ? 3 : WorldGen.SEA_LEVEL + 1, wg.heightAt(hx + hw / 2, hz + hd / 2));
            // Connect each plot to the nearer street, including raised village paths.
            int tx=hx+hw/2,tz=hz+hd/2;
            if(Math.abs(ox)>Math.abs(oz)) {
                int road=vx+(ox>0?20:-20);
                for(int u=Math.min(tx,road);u<=Math.max(tx,road);u++)
                    if(u<hx || u>=hx+hw)stampRoadBlock(wg,c,u,tz,pathBlock,bridgePlank);
            } else {
                int road=vz+(oz>0?20:-20);
                for(int v=Math.min(tz,road);v<=Math.max(tz,road);v++)
                    if(v<hz || v>=hz+hd)stampRoadBlock(wg,c,tx,v,pathBlock,bridgePlank);
            }
            stampTemplate(wg, c, h, hx, hy, hz, rot, pathBlock, baseBlock, vBiome, VillagerTrades.PROF_FARMER, true);
        }
    }

    private static void stampRoadBlock(WorldGen wg, Chunk c, int wx, int wz, int pathBlock, int bridgePlank) {
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        int y = wg.heightAt(wx, wz);
        if (wg.worldType != 1 && y <= WorldGen.SEA_LEVEL) {
            int by = WorldGen.SEA_LEVEL + 1;
            c.set(lx, by, lz, bridgePlank);
            if (((wx ^ wz) & 3) == 0) wg.vFillDown(c, wx, by, wz, Block.OAK_FENCE);
            wg.vClearUp(c, wx, by + 1, wz, 3);
            return;
        }
        c.set(lx, y, lz, pathBlock);
        wg.vFillDown(c, wx, y, wz, Block.DIRT);
        wg.vClearUp(c, wx, y + 1, wz, 3);
    }

    private static void stampLampPost(WorldGen wg, Chunk c, int wx, int wz, int capBlock) {
        int y = wg.heightAt(wx, wz);
        if (wg.worldType != 1 && y <= WorldGen.SEA_LEVEL) return;
        wg.vFillDown(c, wx, y + 1, wz, Block.COBBLESTONE);
        wg.vClearUp(c, wx, y + 1, wz, 6);
        wg.vSet(c, wx, y + 1, wz, Block.OAK_FENCE, 0);
        wg.vSet(c, wx, y + 2, wz, Block.OAK_FENCE, 0);
        wg.vSet(c, wx, y + 3, wz, Block.OAK_FENCE, 0);
        wg.vSet(c, wx, y + 4, wz, capBlock, 0);
        wg.vSet(c, wx + 1, y + 4, wz, Block.TORCH, 1);
        wg.vSet(c, wx - 1, y + 4, wz, Block.TORCH, 2);
        wg.vSet(c, wx, y + 4, wz + 1, Block.TORCH, 3);
        wg.vSet(c, wx, y + 4, wz - 1, Block.TORCH, 4);
    }

    private static void stampTemplate(WorldGen wg, Chunk c, Template t, int wx0, int wy0, int wz0,
                                      int rot, int pathBlock, int baseBlock, int vBiome, int fallbackProf, boolean spawnVillager) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        int rw = (rot & 1) == 0 ? t.sx : t.sz;
        int rd = (rot & 1) == 0 ? t.sz : t.sx;
        // Quick chunk AABB rejection before scanning blocks
        if (wx0 + rw <= bx0 || wx0 >= bx0 + 16 || wz0 + rd <= bz0 || wz0 >= bz0 + 16) return;

        // First clear foliage/overhang above building footprint for this chunk slice
        for (int rz = 0; rz < rd; rz++) {
            for (int rx = 0; rx < rw; rx++) {
                wg.vClearUp(c, wx0 + rx, wy0 + 1, wz0 + rz, t.sy + 2);
            }
        }

        int jobProf = -1, jobX = wx0 + rw / 2, jobY = wy0 + 1, jobZ = wz0 + rd / 2;
        List<int[]> bedHeads = new ArrayList<>();

        for (NbtBlock nb : t.blocks) {
            if (nb.state < 0 || nb.state >= t.palette.length) continue;
            PaletteEntry pe = t.palette[nb.state];
            if (pe.skip) continue;

            int rx, rz;
            switch (rot & 3) {
                case 1: rx = t.sz - 1 - nb.z; rz = nb.x; break;
                case 2: rx = t.sx - 1 - nb.x; rz = t.sz - 1 - nb.z; break;
                case 3: rx = nb.z; rz = t.sx - 1 - nb.x; break;
                default: rx = nb.x; rz = nb.z; break;
            }
            int wx = wx0 + rx, wy = wy0 + nb.y, wz = wz0 + rz;

            int id = pe.blockId;
            if (pe.isJigsaw) {
                if (nb.y == 0) id = pathBlock;
                else continue;
            }

            if (nb.y == 0 && id != Block.AIR && id != Block.WATER) {
                wg.vFillDown(c, wx, wy, wz, baseBlock);
            }

            int meta = computeMeta(pe, rot);
            wg.vSet(c, wx, wy, wz, id, meta);

            if (pe.isChest && id == Block.CHEST) {
                wg.addPendingLootChest(c, wx, wy, wz);
            }
            if (pe.isBed && Block.isBed(id) && "head".equals(pe.props.get("part"))) {
                bedHeads.add(new int[]{wx, wy, wz});
            }
            int p = workstationProfession(id);
            if (p >= 0 && jobProf < 0) {
                jobProf = p;
                jobX = wx; jobY = wy; jobZ = wz;
            }
        }

        if (spawnVillager) {
            int prof = jobProf >= 0 ? jobProf : fallbackProf;
            int jx = jobProf >= 0 ? jobX : Integer.MIN_VALUE;
            if (!bedHeads.isEmpty()) {
                for (int[] bh : bedHeads) {
                    wg.addPendingVillager(c, bh[0], bh[1], bh[2], prof, vBiome, jx, jobY, jobZ);
                }
            } else {
                wg.addPendingVillager(c, wx0 + rw / 2, wy0 + 1, wz0 + rd / 2, prof, vBiome, jx, jobY, jobZ);
            }
        }
        if (t.name.contains("animal_pen")) {
            int cxA = wx0 + rw / 2, czA = wz0 + rd / 2;
            wg.addPendingStructureMob(c, cxA, wy0 + 1, czA, MobRegistry.COW);
            wg.addPendingStructureMob(c, cxA + 1, wy0 + 1, czA, MobRegistry.SHEEP);
            wg.addPendingStructureMob(c, cxA, wy0 + 1, czA + 1, MobRegistry.PIG);
        }
    }

    private static int workstationProfession(int id) {
        switch (id) {
            case Block.COMPOSTER: return VillagerTrades.PROF_FARMER;
            case Block.LECTERN: return VillagerTrades.PROF_LIBRARIAN;
            case Block.BREWING_STAND: return VillagerTrades.PROF_CLERIC;
            case Block.BLAST_FURNACE: return VillagerTrades.PROF_ARMORER;
            case Block.GRINDSTONE: return VillagerTrades.PROF_WEAPONSMITH;
            case Block.SMITHING_TABLE: return VillagerTrades.PROF_TOOLSMITH;
            case Block.SMOKER: return VillagerTrades.PROF_BUTCHER;
            case Block.FLETCHING_TABLE: return VillagerTrades.PROF_FLETCHER;
            case Block.STONECUTTER: return VillagerTrades.PROF_MASON;
            default: return -1;
        }
    }

    // Wall-mounted sheets (LADDER) use dir=0(+Z), 1(-Z), 2(-X), 3(+X) in Chunk.emitWallSheet!
    private static final int[] LADDER_CW_DIRS = {0, 2, 1, 3}; // 0:N(-Z -> +Z wall), 2:E(+X -> -X wall), 1:S(+Z -> -Z wall), 3:W(-X -> +X wall)

    static int rotateLadderFacing(String facing, int rot) {
        if (facing == null) return 0;
        int idx;
        switch (facing) {
            case "east": idx = 1; break;
            case "south": idx = 2; break;
            case "west": idx = 3; break;
            default: idx = 0; break;
        }
        return LADDER_CW_DIRS[(idx + rot) & 3];
    }

    private static int rotateFacing(String facing, int rot) {
        if (facing == null) return 0;
        int idx;
        switch (facing) {
            case "east": idx = 1; break;
            case "south": idx = 2; break;
            case "west": idx = 3; break;
            default: idx = 0; break;
        }
        return CW_DIRS[(idx + rot) & 3];
    }

    private static int computeMeta(PaletteEntry pe, int rot) {
        int id = pe.blockId;
        if (id == Block.WHEAT_CROP) return 7;
        Map<String, String> props = pe.props;
        if (props == null || props.isEmpty()) return 0;

        if (Block.isDoor(id)) {
            int dir = rotateFacing(props.get("facing"), rot);
            if ("true".equals(props.get("open"))) dir |= 4;
            if ("upper".equals(props.get("half"))) dir |= 8;
            return dir;
        }
        if (Block.isBed(id)) {
            int dir = rotateFacing(props.get("facing"), rot);
            if ("head".equals(props.get("part"))) dir |= 4;
            return dir;
        }
        if (Block.isStairs(id)) {
            int dir = rotateFacing(props.get("facing"), rot);
            if ("top".equals(props.get("half"))) dir |= 4;
            return dir;
        }
        if (Block.isSlab(id)) {
            String t = props.get("type");
            if ("double".equals(t)) return 2;
            if ("top".equals(t)) return 1;
            return 0;
        }
        if ((id == Block.TORCH || id == Block.SOUL_TORCH || id == Block.REDSTONE_TORCH)
                && pe.rawName != null && pe.rawName.endsWith("wall_torch")) {
            String f = props.get("facing");
            int idx = "east".equals(f) ? 1 : ("south".equals(f) ? 2 : ("west".equals(f) ? 3 : 0));
            int[] wallTorchCw = {4, 1, 3, 2};
            return wallTorchCw[(idx + rot) & 3];
        }
        if(Block.isSign(id) && pe.rawName.endsWith("_wall_sign"))return 4|rotateFacing(props.get("facing"),rot);
        if(Variants.type(id)==Block.OAK_FENCE_GATE)
            return rotateFacing(props.get("facing"),rot) | ("true".equals(props.get("open"))?4:0);
        if (Block.isTrapdoor(id)) {
            int dir = rotateFacing(props.get("facing"), rot);
            if ("true".equals(props.get("open"))) dir |= 4;
            if ("top".equals(props.get("half"))) dir |= 8;
            return dir;
        }
        if (id == Block.LANTERN || id == Block.SOUL_LANTERN) {
            return "true".equals(props.get("hanging")) ? 1 : 0;
        }
        if (id == Block.CAMPFIRE || id == Block.SOUL_CAMPFIRE) {
            return "false".equals(props.get("lit")) ? 4 : 0;
        }
        if (id == Block.BELL) {
            return rotateFacing(props.get("facing"), rot);
        }
        if (id == Block.LADDER) {
            return rotateLadderFacing(props.get("facing"), rot);
        }
        if (Block.facing[id] || id == Block.CHEST) {
            return rotateFacing(props.get("facing"), rot);
        }
        return 0;
    }

    private static int colorIdxFromPrefix(String k, String suffix) {
        String pfx = k.substring(0, k.length() - suffix.length());
        for (int c = 0; c < 16; c++) if (Block.COLOR_KEYS[c].equals(pfx)) return c;
        return -1;
    }

    private static PaletteEntry mapPaletteEntry(String rawName, Map<String, String> props) {
        String k = rawName.startsWith("minecraft:") ? rawName.substring(10) : rawName;
        if (k.equals("jigsaw")) return new PaletteEntry(Block.DIRT_PATH, k, props, false, true, false, false);
        if (k.equals("structure_void") || k.equals("barrier") || k.endsWith("_banner") || k.equals("sea_pickle")) {
            return new PaletteEntry(Block.AIR, k, props, true, false, false, false);
        }
        if (k.endsWith("_carpet")) {
            int cc = colorIdxFromPrefix(k, "_carpet");
            return new PaletteEntry(cc >= 0 ? Block.CARPET_BY_COLOR[cc] : Block.MOSS_CARPET, k, props, false, false, false, false);
        }
        if (k.equals("air") || k.equals("cave_air") || k.equals("void_air")) {
            return new PaletteEntry(Block.AIR, k, props, false, false, false, false);
        }
        if (k.endsWith("_bed")) {
            int bc = colorIdxFromPrefix(k, "_bed");
            return new PaletteEntry(bc >= 0 ? Block.BED_BY_COLOR[bc] : Block.RED_BED, k, props, false, false, false, true);
        }
        if (k.equals("chest")) {
            return new PaletteEntry(Block.CHEST, k, props, false, false, true, false);
        }

        int id = mapSimpleBlock(k);
        return new PaletteEntry(id, k, props, id < 0, false, false, false);
    }

    private static int mapSimpleBlock(String k) {
        String registryName=k.replace("_wall_sign","_sign");
        for(int id=Block.EXTRA_STAIRS;id<Block.COUNT;id++){
            if(Block.exists[id] && registryName.equals(Block.key[id]))return id;
        }
        if (k.endsWith("_wool")) {
            int c = colorIdxFromPrefix(k, "_wool");
            if (c >= 0) return Block.WOOL_BY_COLOR[c];
        }
        if (k.endsWith("_glazed_terracotta")) {
            int c = colorIdxFromPrefix(k, "_glazed_terracotta");
            if (c >= 0) return Block.GLAZED_BY_COLOR[c];
        }
        if (k.endsWith("_terracotta")) {
            int c = colorIdxFromPrefix(k, "_terracotta");
            if (c >= 0) return Block.TERRACOTTA_BY_COLOR[c];
        }
        if (k.endsWith("_stained_glass_pane")) {
            int c = colorIdxFromPrefix(k, "_stained_glass_pane");
            if (c >= 0) return Block.PANE_BY_COLOR[c];
        }
        if (k.endsWith("_stained_glass")) {
            int c = colorIdxFromPrefix(k, "_stained_glass");
            if (c >= 0) return Block.GLASS_BY_COLOR[c];
        }
        switch (k) {
            case "grass_block": return Block.GRASS;
            case "dirt": return Block.DIRT;
            case "dirt_path": return Block.DIRT_PATH;
            case "farmland": return Block.FARMLAND;
            case "gravel": return Block.GRAVEL;
            case "sand": return Block.SAND;
            case "clay": return Block.CLAY;
            case "cobblestone": return Block.COBBLESTONE;
            case "cobblestone_slab": return Block.COBBLESTONE_SLAB;
            case "cobblestone_stairs": return Block.COBBLESTONE_STAIRS;
            case "cobblestone_wall": return Block.COBBLESTONE_WALL;
            case "cauldron": case "water_cauldron": case "lava_cauldron": case "powder_snow_cauldron":
                return Block.CAULDRON;
            case "mossy_cobblestone": return Block.MOSSY_COBBLE;
            case "stone_bricks": return Block.STONE_BRICKS;
            case "smooth_stone": return Block.SMOOTH_STONE;
            case "smooth_stone_slab": return Block.SMOOTH_STONE_SLAB;
            case "diorite": case "diorite_slab": case "diorite_stairs": case "diorite_wall": return Block.DIORITE;
            case "granite": case "granite_stairs": case "granite_wall": return Block.GRANITE;
            case "sandstone": return Block.SANDSTONE;
            case "sandstone_slab": return Block.SANDSTONE_SLAB;
            case "sandstone_stairs": case "sandstone_wall": return Block.SANDSTONE_STAIRS;
            case "smooth_sandstone": case "smooth_sandstone_slab": case "smooth_sandstone_stairs": case "cut_sandstone":
                return Block.SMOOTH_SANDSTONE;
            case "chiseled_sandstone": return Block.CHISELED_SANDSTONE;
            case "bricks": return Block.BRICKS;
            case "terracotta": return Block.TERRACOTTA;
            case "glass_pane": return Block.GLASS_PANE;
            case "iron_bars": return Block.IRON_BARS;
            case "oak_planks": return Block.OAK_PLANKS;
            case "jungle_planks": return Block.JUNGLE_PLANKS;
            case "oak_slab": return Block.OAK_SLAB;
            case "oak_stairs": return Block.OAK_STAIRS;
            case "spruce_planks": return Block.SPRUCE_PLANKS;
            case "spruce_slab": return Block.SPRUCE_SLAB;
            case "spruce_stairs": return Block.SPRUCE_STAIRS;
            case "acacia_planks": case "acacia_slab": case "acacia_stairs": return Block.ACACIA_PLANKS;
            case "oak_log": return Block.OAK_LOG;
            case "stripped_oak_log": return Block.STRIPPED_OAK_LOG;
            case "spruce_log": case "spruce_wood": return Block.SPRUCE_LOG;
            case "stripped_spruce_log": case "stripped_spruce_wood": return Block.STRIPPED_SPRUCE_LOG;
            case "acacia_log": case "acacia_wood": return Block.ACACIA_LOG;
            case "stripped_acacia_log": return Block.STRIPPED_ACACIA_LOG;
            case "oak_leaves": return Block.OAK_LEAVES;
            case "oak_fence": case "spruce_fence": case "acacia_fence": case "jungle_fence":
                return Block.OAK_FENCE;
            case "oak_fence_gate": case "spruce_fence_gate": case "acacia_fence_gate": case "jungle_fence_gate":
                return Block.OAK_FENCE_GATE;
            case "oak_door": return Block.OAK_DOOR;
            case "spruce_door": return Block.FIRST_WOOD_DOOR;
            case "acacia_door": return Block.FIRST_WOOD_DOOR + 3;
            case "jungle_door": return Block.FIRST_WOOD_DOOR + 2;
            case "oak_trapdoor": case "spruce_trapdoor": case "jungle_trapdoor": return Block.OAK_TRAPDOOR;
            case "spruce_wall_sign": return Block.OAK_SIGN;
            case "stone_button": return Block.STONE_BUTTON;
            case "jungle_button": return Block.OAK_BUTTON;
            case "oak_pressure_plate": case "spruce_pressure_plate": case "acacia_pressure_plate":
                return Block.OAK_PRESSURE_PLATE;
            case "torch": case "wall_torch": return Block.TORCH;
            case "lantern": return Block.LANTERN;
            case "ladder": return Block.LADDER;
            case "bookshelf": return Block.BOOKSHELF;
            case "bell": return Block.BELL;
            case "barrel": return Block.BARREL;
            case "crafting_table": return Block.CRAFTING_TABLE;
            case "cartography_table": return Block.CARTOGRAPHY_TABLE;
            case "loom": return Block.LOOM;
            case "furnace": return Block.FURNACE;
            case "blast_furnace": return Block.BLAST_FURNACE;
            case "smoker": return Block.SMOKER;
            case "brewing_stand": return Block.BREWING_STAND;
            case "composter": return Block.COMPOSTER;
            case "lectern": return Block.LECTERN;
            case "smithing_table": return Block.SMITHING_TABLE;
            case "fletching_table": return Block.FLETCHING_TABLE;
            case "grindstone": return Block.GRINDSTONE;
            case "stonecutter": return Block.STONECUTTER;
            case "campfire": return Block.CAMPFIRE;
            case "hay_block": return Block.HAY_BLOCK;
            case "wheat": return Block.WHEAT_CROP;
            case "pumpkin": case "pumpkin_stem": return Block.PUMPKIN;
            case "melon": return Block.MELON;
            case "cactus": case "potted_cactus": return Block.CACTUS;
            case "snow": return Block.SNOW_LAYER;
            case "snow_block": return Block.SNOW_BLOCK;
            case "packed_ice": return Block.PACKED_ICE;
            case "blue_ice": return Block.BLUE_ICE;
            case "water": return Block.WATER;
            case "lava": return Block.LAVA;
            case "short_grass": case "tall_grass": case "fern": case "large_fern": return Block.SHORT_GRASS;
            case "dandelion": case "potted_dandelion": return Block.DANDELION;
            case "poppy": case "potted_poppy": return Block.POPPY;
            case "oxeye_daisy": return Block.OXEYE_DAISY;
            case "acacia_sapling": case "potted_spruce_sapling": return Block.OAK_SAPLING;
            case "potted_dead_bush": return Block.DEAD_BUSH;
            default: return Block.AIR;
        }
    }

    // ---------------------------------------------------------------- Pure-Java GZIP NBT Reader
    @SuppressWarnings("unchecked")
    private static Template parseTemplate(File f) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(new FileInputStream(f))))) {
            int rootType = in.readByte() & 255;
            if (rootType != 10) return null;
            readNbtString(in); // root tag name
            Map<String, Object> root = (Map<String, Object>) readNbtPayload(in, 10);

            List<Object> sizeList = (List<Object>) root.get("size");
            if (sizeList == null || sizeList.size() != 3) return null;
            int sx = ((Number) sizeList.get(0)).intValue();
            int sy = ((Number) sizeList.get(1)).intValue();
            int sz = ((Number) sizeList.get(2)).intValue();

            List<Object> palList = (List<Object>) root.get("palette");
            if (palList == null) palList = Collections.emptyList();
            PaletteEntry[] pal = new PaletteEntry[palList.size()];
            for (int i = 0; i < palList.size(); i++) {
                Map<String, Object> peMap = (Map<String, Object>) palList.get(i);
                String name = String.valueOf(peMap.get("Name"));
                Map<String, String> props = new HashMap<>();
                Object rawProps = peMap.get("Properties");
                if (rawProps instanceof Map) {
                    for (Map.Entry<?, ?> e : ((Map<?, ?>) rawProps).entrySet()) {
                        props.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
                    }
                }
                pal[i] = mapPaletteEntry(name, props);
            }

            List<Object> blkList = (List<Object>) root.get("blocks");
            if (blkList == null) blkList = Collections.emptyList();
            List<NbtBlock> outBlks = new ArrayList<>(blkList.size());
            for (Object bo : blkList) {
                Map<String, Object> bm = (Map<String, Object>) bo;
                List<Object> pos = (List<Object>) bm.get("pos");
                Number st = (Number) bm.get("state");
                if (pos == null || pos.size() != 3 || st == null) continue;
                outBlks.add(new NbtBlock(
                        ((Number) pos.get(0)).intValue(),
                        ((Number) pos.get(1)).intValue(),
                        ((Number) pos.get(2)).intValue(),
                        st.intValue()));
            }
            return new Template(f.getName(), sx, sy, sz, pal, outBlks.toArray(new NbtBlock[0]));
        }
    }

    private static String readNbtString(DataInputStream in) throws IOException {
        int len = in.readUnsignedShort();
        if (len == 0) return "";
        byte[] b = new byte[len];
        in.readFully(b);
        return new String(b, StandardCharsets.UTF_8);
    }

    private static Object readNbtPayload(DataInputStream in, int type) throws IOException {
        switch (type) {
            case 1: return in.readByte();
            case 2: return in.readShort();
            case 3: return in.readInt();
            case 4: return in.readLong();
            case 5: return in.readFloat();
            case 6: return in.readDouble();
            case 7: {
                int len = in.readInt();
                byte[] b = new byte[Math.max(0, len)];
                in.readFully(b);
                return b;
            }
            case 8: return readNbtString(in);
            case 9: {
                int elemType = in.readByte() & 255;
                int len = in.readInt();
                List<Object> list = new ArrayList<>(Math.max(0, len));
                for (int i = 0; i < len; i++) list.add(readNbtPayload(in, elemType));
                return list;
            }
            case 10: {
                Map<String, Object> map = new HashMap<>();
                while (true) {
                    int t = in.readByte() & 255;
                    if (t == 0) break;
                    String key = readNbtString(in);
                    map.put(key, readNbtPayload(in, t));
                }
                return map;
            }
            case 11: {
                int len = in.readInt();
                int[] arr = new int[Math.max(0, len)];
                for (int i = 0; i < len; i++) arr[i] = in.readInt();
                return arr;
            }
            case 12: {
                int len = in.readInt();
                long[] arr = new long[Math.max(0, len)];
                for (int i = 0; i < len; i++) arr[i] = in.readLong();
                return arr;
            }
            default: return null;
        }
    }
}
