package javacraft;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Multithreaded high-performance voxel World:
 * - O(1) direct 2D cache array in front of chunk map (zero Long boxing on hot paths)
 * - Background worker pool for terrain generation & off-thread Greedy Meshing
 * - Zero-allocation primitive IntQueue for sky/block lighting BFS
 * - Precomputed spiral chunk loading table
 * - Save/Load persistence, furnaces, chests, liquids, gravity blocks
 */
public final class World {
    public final String name;
    public final long seed;
    public File dir;
    public final WorldGen gen;

    // Fast L1 direct cache (64x64 ring) + backing map
    private static final int CACHE_MASK = 63;
    private final Chunk[] fastCache = new Chunk[64 * 64];
    public final ConcurrentHashMap<Long, Chunk> chunks = new ConcurrentHashMap<>();
    public final HashMap<Long, FurnaceData> furnaces = new HashMap<>();
    public final HashMap<Long, ChestData> chests = new HashMap<>();
    public final HashMap<Long, ChestData> enderChestAnims = new HashMap<>();
    public final HashMap<Long, Integer> frameSignals = new HashMap<>();
    public final HashMap<Long, ShulkerData> shulkers = new HashMap<>();
    public final Item.Stack[] enderChest = new Item.Stack[27];
    public final HashMap<Long, Integer> spawnerMobs = new HashMap<>();
    public final HashSet<Long> hopperBlocks = new HashSet<>();
    private final HashMap<Integer, HashSet<Long>> dimHoppers = new HashMap<>();
    private final HashMap<Integer, List<Entities.DecorEntity>> dimDecors = new HashMap<>();
    private final HashMap<Integer, List<Entities.Boat>> dimBoats = new HashMap<>();
    private final ConcurrentHashMap<Long, HashMap<Integer, Integer>> remoteChunkOverrides = new ConcurrentHashMap<>();
    private final Object meshQueueLock = new Object();
    private static final ExecutorService SHARED_WORKERS = Executors.newFixedThreadPool(
            Math.max(2, Math.min(6, Runtime.getRuntime().availableProcessors() - 1)),
            r -> {
                Thread t = new Thread(r, "JavaCraft-ChunkWorker");
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY - 1);
                return t;
            });
    public final HashMap<Long, ChestData> barrels = new HashMap<>();
    public final HashMap<Long, Integer> jukeboxes = new HashMap<>(); // blockKey -> disc item ID
    public final HashMap<Long, SignData> signs = new HashMap<>();
    public final HashMap<Long, BrewingStandData> brewingStands = new HashMap<>();
    public final HashMap<Long, LecternData> lecterns = new HashMap<>();
    public final HashMap<Long, ChiseledBookshelfData> chiseledBookshelves = new HashMap<>();
    public final HashMap<Long, BellData> bells = new HashMap<>();
    public final HashMap<Long, Integer> composterTimers = new HashMap<>();
    public final HashMap<Long, Integer> sculkSensorTimers = new HashMap<>();
    public final HashMap<Long, Integer> comparatorPower = new HashMap<>();
    public final Random rand = new Random();

    public long time = 1000;
    static int chunkRadius(int requested) {
        return Math.max(2, Math.min(20, requested));
    }

    public long totalTicks = 0;
    public int gameMode = 0; // 0=survival, 1=creative, 2=adventure, 3=spectator
    public int dimension = 0; // 0=Overworld, 1=Nether, 2=End
    public boolean dragonDefeated = false;
    public boolean raining = false, thundering = false;
    public float rainLevel = 0f, thunderLevel = 0f;
    public int clearWeatherTime = 0, rainTime = 36000, thunderTime = 48000;
    public double spawnX = 0.5, spawnY = 80, spawnZ = 0.5;
    public boolean hasBedSpawn = false;
    public int bedSpawnX, bedSpawnY, bedSpawnZ;
    public boolean hasAnchorSpawn = false;
    public int anchorSpawnX, anchorSpawnY, anchorSpawnZ;
    public double borderCenterX = 0.0, borderCenterZ = 0.0, borderSize = 60_000_000.0;
    public boolean saveEnabled = true;

    // 1.21.1 World Creation Options, Difficulty Lock, LAN, GameRules, Stats & Advancements
    public final int worldType; // 0=Default, 1=Superflat, 2=Large Biomes, 3=Amplified, 4=Single Biome
    public final int singleBiome;
    public final boolean generateStructures, bonusChest;
    public boolean hardcore, allowCommands, difficultyLocked;
    public int worldDifficulty;
    public boolean expBundle, expTradeRebalance, expMinecarts;
    public boolean lanOpen;
    public int lanMode = 0, lanPort = 25565;
    public final GameRules gameRules;
    public final StatsData stats = new StatsData();
    public final Set<String> advancements = new LinkedHashSet<>();
    public final ArrayDeque<String> pendingToasts = new ArrayDeque<>();

    // Multithreaded chunk generation & meshing
    private final ExecutorService workers;
    private final Set<Long> genPending = ConcurrentHashMap.newKeySet();
    private final ConcurrentLinkedQueue<Chunk> readyGen = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<Chunk.BuiltMesh> readyMesh = new ConcurrentLinkedQueue<>();
    private volatile boolean closed;
    private volatile int dimEpoch = 0;
    private boolean breakingPortal = false;
    private static final int[][] CARDINAL_2D = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private static final int[][] CARDINAL_6_3D = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    public boolean generating = false;
    public final Redstone redstone = new Redstone();

    // Precomputed spiral offset table
    private int cachedSpiralRd = -1;
    private int[] spiralDx, spiralDz;

    // Pending block physics updates, timed falling blocks, liquid flow & fire burn/spread ticks
    private final ArrayDeque<int[]> pendingUpdates = new ArrayDeque<>();
    private final ArrayDeque<long[]> fallUpdates = new ArrayDeque<>(); // {x, y, z, targetTick}
    private final HashSet<Long> fallScheduled = new HashSet<>();
    private final ArrayDeque<long[]> liquidUpdates = new ArrayDeque<>(); // {x, y, z, targetTick}
    private final HashSet<Long> liquidScheduled = new HashSet<>();
    private final ArrayDeque<long[]> fireUpdates = new ArrayDeque<>(); // {x, y, z, targetTick}
    private final HashSet<Long> fireScheduled = new HashSet<>();
    private final IntQueue skyQ = new IntQueue(8192);
    private final IntQueue blkQ = new IntQueue(8192);
    private final IntQueue remSkyQ = new IntQueue(4096);
    private final IntQueue remBlkQ = new IntQueue(4096);
    private final HashSet<Long> lightDirtyChunks = new HashSet<>();

    private static final class IntQueue {
        int[] buf;
        int head, tail, size;
        IntQueue(int cap) { buf = new int[cap * 4]; }
        boolean empty() { return size == 0; }
        void push(int x, int y, int z, int v) {
            if (size * 4 >= buf.length) grow();
            int p = tail * 4;
            buf[p] = x; buf[p + 1] = y; buf[p + 2] = z; buf[p + 3] = v;
            tail = (tail + 1) % (buf.length / 4);
            size++;
        }
        int popInto(int[] out) {
            int p = head * 4;
            out[0] = buf[p]; out[1] = buf[p + 1]; out[2] = buf[p + 2]; out[3] = buf[p + 3];
            head = (head + 1) % (buf.length / 4);
            size--;
            return out[3];
        }
        private void grow() {
            int oldCap = buf.length / 4;
            int[] nb = new int[buf.length * 2];
            for (int i = 0; i < size; i++) {
                int sp = ((head + i) % oldCap) * 4;
                int dp = i * 4;
                nb[dp] = buf[sp]; nb[dp + 1] = buf[sp + 1]; nb[dp + 2] = buf[sp + 2]; nb[dp + 3] = buf[sp + 3];
            }
            buf = nb; head = 0; tail = size;
        }
    }
    private final int[] tmpNode = new int[4];

    public static final class FurnaceData {
        public Item.Stack input, fuel, output;
        public int burnTime, burnMax, cookTime;
        public float storedXp;
        public int type; // 0=furnace (200t), 1=blast_furnace (100t), 2=smoker (100t)
        public static final int COOK_MAX = 200; // Vanilla Minecraft: 10.0 seconds (200 ticks) per item
        public int cookMax() { return type == 0 ? COOK_MAX : 100; }
    }

    public static final class ChestData {
        public final Item.Stack[] slots = new Item.Stack[27];
        public float lidAngle, prevLidAngle;
        public boolean isOpen;
    }

    public static final class ShulkerData {
        public final Item.Stack[] items = new Item.Stack[27];
        public int viewers;
        public float openProgress, prevOpenProgress;
    }

    public static final class SignData {
        public final String[] lines = {"", "", "", ""};
    }

    public static final class BrewingStandData {
        public final Item.Stack[] bottles = new Item.Stack[3];
        public Item.Stack ingredient, fuelSlot;
        public int fuel, brewTime;
        public static final int BREW_MAX = 400;
    }

    public static final class LecternData {
        public Item.Stack book;
        public int page;
    }

    public static final class ChiseledBookshelfData {
        public final Item.Stack[] books = new Item.Stack[6];
        public int countBooks() {
            int c = 0;
            for (Item.Stack s : books) if (!Item.empty(s)) c++;
            return c;
        }
    }

    public static final class BellData {
        public int ringTicks;
        public int swingDir;
    }

    public static final class RayHit {
        public int x, y, z, nx, ny, nz, block, meta;
        public double dist;
    }

    public static final class GameRules {
        public static final String[] NAMES = {
                "keepInventory", "doDaylightCycle", "doWeatherCycle", "doMobSpawning", "doFireTick",
                "doTileDrops", "doMobLoot", "naturalRegeneration", "fallDamage",
                "fireDamage", "drowningDamage", "pvp", "randomTickSpeed", "spawnRadius",
                "showDeathMessages", "doImmediateRespawn", "freezeDamage", "commandBlockOutput",
                "maxEntityCramming", "playersSleepingPercentage"
        };
        public static final String[] LABELS = {
                "Сохранять инвентарь", "Смена дня и ночи", "Смена погоды", "Появление мобов", "Распространение огня",
                "Выпадение блоков", "Добыча с мобов", "Естеств. регенерация", "Урон от падения",
                "Урон от огня", "Урон от удушья под водой", "Урон игроков (PvP)", "Скорость случайных тиков", "Радиус появления",
                "Сообщения о смерти", "Мгновенное возрождение", "Урон от замерзания", "Вывод командных блоков",
                "Теснота сущностей (лимит)", "Процент спящих игроков"
        };
        public boolean keepInventory = false, doDaylightCycle = true, doWeatherCycle = true, doMobSpawning = true, doFireTick = true;
        public boolean doTileDrops = true, doMobLoot = true, naturalRegeneration = true;
        public boolean fallDamage = true, fireDamage = true, drowningDamage = true, pvp = true;
        public boolean showDeathMessages = true, doImmediateRespawn = false, freezeDamage = true, commandBlockOutput = true;
        public int randomTickSpeed = 3, spawnRadius = 10, maxEntityCramming = 24, playersSleepingPercentage = 100;

        public GameRules copy() {
            GameRules g = new GameRules();
            g.keepInventory = keepInventory; g.doDaylightCycle = doDaylightCycle; g.doWeatherCycle = doWeatherCycle; g.doMobSpawning = doMobSpawning;
            g.doFireTick = doFireTick; g.doTileDrops = doTileDrops; g.doMobLoot = doMobLoot;
            g.naturalRegeneration = naturalRegeneration; g.fallDamage = fallDamage; g.fireDamage = fireDamage;
            g.drowningDamage = drowningDamage; g.pvp = pvp; g.randomTickSpeed = randomTickSpeed; g.spawnRadius = spawnRadius;
            g.showDeathMessages = showDeathMessages; g.doImmediateRespawn = doImmediateRespawn;
            g.freezeDamage = freezeDamage; g.commandBlockOutput = commandBlockOutput;
            g.maxEntityCramming = maxEntityCramming; g.playersSleepingPercentage = playersSleepingPercentage;
            return g;
        }
        public static boolean isInt(String k) {
            return "randomTickSpeed".equals(k) || "spawnRadius".equals(k)
                    || "maxEntityCramming".equals(k) || "playersSleepingPercentage".equals(k);
        }
        public boolean getBool(String k) {
            switch (k) {
                case "keepInventory": return keepInventory;
                case "doDaylightCycle": return doDaylightCycle;
                case "doWeatherCycle": return doWeatherCycle;
                case "doMobSpawning": return doMobSpawning;
                case "doFireTick": return doFireTick;
                case "doTileDrops": return doTileDrops;
                case "doMobLoot": return doMobLoot;
                case "naturalRegeneration": return naturalRegeneration;
                case "fallDamage": return fallDamage;
                case "fireDamage": return fireDamage;
                case "drowningDamage": return drowningDamage;
                case "pvp": return pvp;
                case "showDeathMessages": return showDeathMessages;
                case "doImmediateRespawn": return doImmediateRespawn;
                case "freezeDamage": return freezeDamage;
                case "commandBlockOutput": return commandBlockOutput;
                default: return false;
            }
        }
        public int getInt(String k) {
            switch (k) {
                case "randomTickSpeed": return randomTickSpeed;
                case "spawnRadius": return spawnRadius;
                case "maxEntityCramming": return maxEntityCramming;
                case "playersSleepingPercentage": return playersSleepingPercentage;
                default: return 0;
            }
        }
        public String getString(String k) { return isInt(k) ? String.valueOf(getInt(k)) : String.valueOf(getBool(k)); }
        public boolean set(String k, String v) {
            if ("randomTickSpeed".equals(k)) { try { randomTickSpeed = Math.max(0, Math.min(100, Integer.parseInt(v))); return true; } catch (Exception e) { return false; } }
            if ("spawnRadius".equals(k)) { try { spawnRadius = Math.max(0, Math.min(64, Integer.parseInt(v))); return true; } catch (Exception e) { return false; } }
            if ("maxEntityCramming".equals(k)) { try { maxEntityCramming = Math.max(0, Math.min(256, Integer.parseInt(v))); return true; } catch (Exception e) { return false; } }
            if ("playersSleepingPercentage".equals(k)) { try { playersSleepingPercentage = Math.max(0, Math.min(200, Integer.parseInt(v))); return true; } catch (Exception e) { return false; } }
            if (!"true".equalsIgnoreCase(v) && !"false".equalsIgnoreCase(v)) return false;
            boolean b = Boolean.parseBoolean(v);
            switch (k) {
                case "keepInventory": keepInventory = b; return true;
                case "doDaylightCycle": doDaylightCycle = b; return true;
                case "doWeatherCycle": doWeatherCycle = b; return true;
                case "doMobSpawning": doMobSpawning = b; return true;
                case "doFireTick": doFireTick = b; return true;
                case "doTileDrops": doTileDrops = b; return true;
                case "doMobLoot": doMobLoot = b; return true;
                case "naturalRegeneration": naturalRegeneration = b; return true;
                case "fallDamage": fallDamage = b; return true;
                case "fireDamage": fireDamage = b; return true;
                case "drowningDamage": drowningDamage = b; return true;
                case "pvp": pvp = b; return true;
                case "showDeathMessages": showDeathMessages = b; return true;
                case "doImmediateRespawn": doImmediateRespawn = b; return true;
                case "freezeDamage": freezeDamage = b; return true;
                case "commandBlockOutput": commandBlockOutput = b; return true;
                default: return false;
            }
        }
        void write(DataOutputStream out) throws IOException {
            out.writeBoolean(keepInventory); out.writeBoolean(doDaylightCycle); out.writeBoolean(doMobSpawning);
            out.writeBoolean(doFireTick); out.writeBoolean(doTileDrops); out.writeBoolean(doMobLoot);
            out.writeBoolean(naturalRegeneration); out.writeBoolean(fallDamage); out.writeBoolean(fireDamage);
            out.writeBoolean(drowningDamage); out.writeBoolean(pvp);
            out.writeInt(randomTickSpeed); out.writeInt(spawnRadius);
            out.writeBoolean(doWeatherCycle);
            out.writeBoolean(showDeathMessages); out.writeBoolean(doImmediateRespawn);
            out.writeBoolean(freezeDamage); out.writeBoolean(commandBlockOutput);
            out.writeInt(maxEntityCramming); out.writeInt(playersSleepingPercentage);
        }
        void read(DataInputStream in, int ver) throws IOException {
            keepInventory = in.readBoolean(); doDaylightCycle = in.readBoolean(); doMobSpawning = in.readBoolean();
            doFireTick = in.readBoolean(); doTileDrops = in.readBoolean(); doMobLoot = in.readBoolean();
            naturalRegeneration = in.readBoolean(); fallDamage = in.readBoolean(); fireDamage = in.readBoolean();
            drowningDamage = in.readBoolean(); pvp = in.readBoolean();
            randomTickSpeed = in.readInt(); spawnRadius = in.readInt();
            if (ver >= 9) doWeatherCycle = in.readBoolean();
            if (ver >= 12) {
                showDeathMessages = in.readBoolean(); doImmediateRespawn = in.readBoolean();
                freezeDamage = in.readBoolean(); commandBlockOutput = in.readBoolean();
                maxEntityCramming = in.readInt(); playersSleepingPercentage = in.readInt();
            }
        }
    }

    public static final class StatsData {
        public long playTicks, distanceWalkedCm;
        public int jumps, damageDealt, damageTaken, deaths, chestsOpened, itemsCrafted;
        public final int[] blocksMined = new int[Block.COUNT];
        public final int[] blocksPlaced = new int[Block.COUNT];
        public final int[] mobsKilled = new int[MobRegistry.COUNT];

        void write(DataOutputStream out) throws IOException {
            out.writeLong(playTicks); out.writeLong(distanceWalkedCm);
            out.writeInt(jumps); out.writeInt(damageDealt); out.writeInt(damageTaken);
            out.writeInt(deaths); out.writeInt(chestsOpened); out.writeInt(itemsCrafted);
            out.writeInt(blocksMined.length);
            for (int v : blocksMined) out.writeInt(v);
            for (int v : blocksPlaced) out.writeInt(v);
            out.writeInt(mobsKilled.length);
            for (int v : mobsKilled) out.writeInt(v);
        }
        void read(DataInputStream in, int ver) throws IOException {
            playTicks = in.readLong(); distanceWalkedCm = in.readLong();
            jumps = in.readInt(); damageDealt = in.readInt(); damageTaken = in.readInt();
            deaths = in.readInt(); chestsOpened = in.readInt(); itemsCrafted = in.readInt();
            int len = in.readInt();
            for (int i = 0; i < len; i++) { int v = in.readInt(); if (i < blocksMined.length) blocksMined[i] = v; }
            for (int i = 0; i < len; i++) { int v = in.readInt(); if (i < blocksPlaced.length) blocksPlaced[i] = v; }
            int mlen = (ver >= 8) ? in.readInt() : 10;
            for (int i = 0; i < mlen; i++) { int v = in.readInt(); if (i < mobsKilled.length) mobsKilled[i] = v; }
        }
    }

    final AdvancementProgress progress = new AdvancementProgress(this);

    public boolean grantAdvancement(String id) {
        if (gameMode == 1 || id == null) return false;
        var node = AdvancementBook.find(id);
        if (node == null || !advancements.add(node.id())) return false;
        id = node.id();
        if (node.xp() > 0 && currentPlayer != null) currentPlayer.addXp(node.xp());

        pendingToasts.add(id);
        Audio.levelUp();
        return true;
    }

    public World(String name, long seed, int gameMode) {
        this(name, seed, gameMode, 0, 0, true, false, false, gameMode == 1, Settings.difficulty, new GameRules(), false, false, false);
    }

    public transient Net boundNet;
    public boolean isRemoteClient = false;
    public final List<Entities.DecorEntity> loadedDecors = new ArrayList<>();
    public final List<Entities.Boat> loadedBoats = new ArrayList<>();

    public static final class MapData {
        public final int id;
        public final int centerX, centerZ, scale, dimension;
        public final int[] pixels = new int[128 * 128];
        public transient boolean dirty = true;
        public transient int glTexId = 0;

        public MapData(int id, int centerX, int centerZ, int scale, int dimension) {
            this.id = id;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.scale = scale;
            this.dimension = dimension;
        }
    }

    public final Map<Integer, MapData> maps = new HashMap<>();
    public int nextMapId = 0;
    private static int[] mapBaseColors;

    private static int mapBaseColor(int blockId) {
        if (mapBaseColors == null) {
            int[] arr = new int[Block.COUNT];
            for (int id = 1; id < Block.COUNT; id++) {
                int tile = (Block.tex[id] != null) ? Block.tex[id][1] : 0;
                int[] px = Textures.pixels(tile);
                if (px != null) {
                    long sr = 0, sg = 0, sb = 0;
                    int cnt = 0;
                    for (int argb : px) {
                        int a = (argb >>> 24) & 255;
                        if (a >= 128) {
                            sr += (argb >> 16) & 255;
                            sg += (argb >> 8) & 255;
                            sb += argb & 255;
                            cnt++;
                        }
                    }
                    if (cnt > 0) {
                        arr[id] = ((int) (sr / cnt) << 16) | ((int) (sg / cnt) << 8) | (int) (sb / cnt);
                        continue;
                    }
                }
                arr[id] = (id == Block.WATER) ? 0x3F76E4 : (id == Block.LAVA ? 0xFF5A10 : 0x7E7E7E);
            }
            mapBaseColors = arr;
        }
        return (blockId >= 0 && blockId < mapBaseColors.length) ? mapBaseColors[blockId] : 0x7E7E7E;
    }

    private static int mulRgb(int rgb, int tint, float shade) {
        float r = ((rgb >> 16) & 255) * (((tint >> 16) & 255) / 255f) * shade;
        float g = ((rgb >> 8) & 255) * (((tint >> 8) & 255) / 255f) * shade;
        float b = (rgb & 255) * ((tint & 255) / 255f) * shade;
        int ir = Math.max(0, Math.min(255, Math.round(r)));
        int ig = Math.max(0, Math.min(255, Math.round(g)));
        int ib = Math.max(0, Math.min(255, Math.round(b)));
        return 0xFF000000 | (ir << 16) | (ig << 8) | ib;
    }

    private int mapColumnTopY(int wx, int wz, int dim, int[] outBlockAndDepth) {
        Chunk c = getChunk(wx >> 4, wz >> 4);
        if (c == null) return Integer.MIN_VALUE;
        int lx = wx & 15, lz = wz & 15;
        if (dim == 1) {
            int y = 118;
            while (y > 4 && c.get(lx, y, lz) != Block.AIR) y--;
            while (y > 0 && c.get(lx, y, lz) == Block.AIR) y--;
            if (outBlockAndDepth != null) { outBlockAndDepth[0] = c.get(lx, y, lz); outBlockAndDepth[1] = 0; }
            return y;
        }
        int startY = Math.min(Chunk.MAX_Y - 1, c.maxY);
        for (int y = startY; y >= Chunk.MIN_Y; y--) {
            int id = c.get(lx, y, lz);
            if (id != Block.AIR) {
                int depth = 0;
                if (id == Block.WATER) {
                    int wy = y - 1;
                    while (wy >= Chunk.MIN_Y && c.get(lx, wy, lz) == Block.WATER && depth < 14) { depth++; wy--; }
                }
                if (outBlockAndDepth != null) { outBlockAndDepth[0] = id; outBlockAndDepth[1] = depth; }
                return y;
            }
        }
        if (outBlockAndDepth != null) { outBlockAndDepth[0] = Block.AIR; outBlockAndDepth[1] = 0; }
        return Chunk.MIN_Y;
    }

    public MapData createMap(int px, int pz, int dim) {
        int step = 128;
        int cx = Math.floorDiv(px + 64, step) * step;
        int cz = Math.floorDiv(pz + 64, step) * step;
        MapData md = new MapData(nextMapId++, cx, cz, 0, dim);
        maps.put(md.id, md);
        updateMap(md, px, pz, dim, 64);
        return md;
    }

    public void updateMap(MapData md, int px, int pz, int dim, int radius) {
        if (md == null || md.dimension != dim) return;
        int r2 = radius * radius;
        int[] bd = new int[2];
        for (int mz = 0; mz < 128; mz++) {
            int wz = md.centerZ - 64 + mz;
            int dz = wz - pz;
            if (dz * dz > r2) continue;
            for (int mx = 0; mx < 128; mx++) {
                int wx = md.centerX - 64 + mx;
                int dx = wx - px;
                if (dx * dx + dz * dz > r2) continue;
                int topY = mapColumnTopY(wx, wz, dim, bd);
                if (topY == Integer.MIN_VALUE) continue;
                int id = bd[0];
                int col;
                if (id == Block.WATER) {
                    int depth = bd[1];
                    float waterShade = Math.max(0.55f, 1.02f - depth * 0.036f);
                    col = mulRgb(0x3F76E4, 0xFFFFFF, waterShade);
                } else {
                    int northY = mapColumnTopY(wx, wz - 1, dim, null);
                    float elevShade = (northY == Integer.MIN_VALUE || topY == northY) ? 0.86f : (topY > northY ? 1.0f : 0.71f);
                    int tint = 0xFFFFFF;
                    int tType = (id >= 0 && id < Block.tint.length) ? Block.tint[id] : Block.TINT_NONE;
                    if (tType == Block.TINT_GRASS) tint = WorldGen.grassTint(getBiome(wx, wz));
                    else if (tType == Block.TINT_FOLIAGE) tint = WorldGen.foliageTint(getBiome(wx, wz));
                    else if (tType == Block.TINT_BIRCH) tint = Textures.BIRCH;
                    else if (tType == Block.TINT_SPRUCE) tint = Textures.SPRUCE;
                    int baseRgb = (id == Block.AIR) ? 0x5B7AA6 : mapBaseColor(id);
                    col = mulRgb(baseRgb, tint, elevShade);
                }
                int idx = mz * 128 + mx;
                if (md.pixels[idx] != col) {
                    md.pixels[idx] = col;
                    md.dirty = true;
                }
            }
        }
    }

    public static File activeSavesRoot() {
        Accounts.Account acc = Accounts.current();
        if (acc != null) {
            return new File(new File("saves", "accounts"), Accounts.currentSafeDir());
        }
        return new File("saves");
    }

    public World(String name, long seed, int gameMode, int worldType, int singleBiome,
                 boolean generateStructures, boolean bonusChest, boolean hardcore, boolean allowCommands,
                 int difficulty, GameRules rules, boolean expBundle, boolean expTradeRebalance, boolean expMinecarts) {
        this.name = name;
        this.seed = seed;
        this.gameMode = gameMode;
        this.worldType = Math.max(0, Math.min(4, worldType));
        this.singleBiome = Math.max(0, Math.min(WorldGen.BIOME_NAMES.length - 1, singleBiome));
        this.generateStructures = generateStructures;
        this.bonusChest = bonusChest;
        this.hardcore = hardcore;
        this.allowCommands = allowCommands;
        this.worldDifficulty = hardcore ? 3 : Math.max(0, Math.min(3, difficulty));
        this.gameRules = rules != null ? rules.copy() : new GameRules();
        this.expBundle = expBundle;
        this.expTradeRebalance = expTradeRebalance;
        this.expMinecarts = expMinecarts;
        this.dir = new File(activeSavesRoot(), sanitize(name));
        this.gen = new WorldGen(seed, this.worldType, this.singleBiome, this.generateStructures);
        this.workers = SHARED_WORKERS;
        findSpawn();
    }

    public void placeBonusChest(int sx, int sy, int sz) {
        int cy = sy;
        while (cy > 2 && !Block.solid[getBlock(sx, cy - 1, sz)]) cy--;
        if (getBlock(sx, cy, sz) != Block.AIR) cy++;
        setBlock(sx, cy, sz, Block.CHEST, 0, false);
        ChestData cd = getOrCreateChest(sx, cy, sz);
        List<Item.Stack> items = new ArrayList<>();
        items.add(new Item.Stack(Item.tool(0, Item.TT_PICK), 1));
        items.add(new Item.Stack(Item.tool(0, Item.TT_AXE), 1));
        items.add(new Item.Stack(Block.OAK_PLANKS, 8));
        items.add(new Item.Stack(Item.STICK, 8));
        items.add(new Item.Stack(Item.APPLE, 4));
        items.add(new Item.Stack(Item.BREAD, 4));
        scatterChestSlots(cd, items, new Random(Noise.hash2(seed ^ 0xB0405L, sx, sz)));
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            int tx = sx + d[0], tz = sz + d[1];
            if (getBlock(tx, cy, tz) == Block.AIR && Block.solid[getBlock(tx, cy - 1, tz)]) {
                setBlock(tx, cy, tz, Block.TORCH, 0, false);
            }
        }
    }

    /** Places generated chest items into random non-overlapping slots across all 27 chest slots. */
    public static void scatterChestSlots(ChestData cd, List<Item.Stack> items, Random r) {
        Arrays.fill(cd.slots, null);
        if (items == null || items.isEmpty()) return;
        int[] order = new int[27];
        for (int i = 0; i < 27; i++) order[i] = i;
        for (int i = 26; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = order[i]; order[i] = order[j]; order[j] = t;
        }
        int k = 0;
        for (Item.Stack s : items) {
            if (Item.empty(s)) continue;
            if (s.count >= 4 && items.size() + 2 <= 18 && k + 2 < 27 && r.nextFloat() < 0.45f) {
                int half = 1 + r.nextInt(s.count - 1);
                cd.slots[order[k++]] = new Item.Stack(s.id, half, s.damage);
                cd.slots[order[k++]] = new Item.Stack(s.id, s.count - half, s.damage);
            } else if (k < 27) {
                cd.slots[order[k++]] = s;
            }
        }
    }

    public static String sanitize(String s) {
        String r = s.replaceAll("[^a-zA-Z0-9а-яА-ЯёЁ _-]", "_").trim();
        return r.isEmpty() ? "world" : r;
    }

    public static long chunkKey(int cx, int cz) {
        return (((long) cx) << 32) | (cz & 0xFFFFFFFFL);
    }

    public static long blockKey(int x, int y, int z) {
        return (((long) (x & 0x3FFFFFF)) << 38) | (((long) (z & 0x3FFFFFF)) << 12) | (y & 0xFFF);
    }
    static int keyX(long k) { int x = (int) (k >> 38) & 0x3FFFFFF; return x >= (1 << 25) ? x - (1 << 26) : x; }
    static int keyZ(long k) { int z = (int) ((k >> 12) & 0x3FFFFFF); return z >= (1 << 25) ? z - (1 << 26) : z; }
    static int keyY(long k) { int y = (int) (k & 0xFFF); return y >= 2048 ? y - 4096 : y; }

    static boolean wetBiome(int b) {
        return b == WorldGen.BIOME_OCEAN || b == WorldGen.BIOME_DEEP_OCEAN
                || b == WorldGen.BIOME_RIVER || b == WorldGen.BIOME_FROZEN_RIVER
                || (b >= WorldGen.BIOME_FROZEN_OCEAN && b <= WorldGen.BIOME_WARM_OCEAN);
    }

    // Constructors also run while reading saves. Only estimate here, without loading chunks.
    public void findSpawn() {
        spawnX = spawnZ = 8.5;
        spawnY = worldType == 1 ? 4 : WorldGen.SEA_LEVEL + 3;
        if (worldType != 1 && !(worldType == 4 && wetBiome(singleBiome))) searchLand(false);
    }

    private boolean searchLand(boolean verify) {
        int probes = 0;
        for (int r = 0; r <= 16384; r += Math.max(32, r/3)) {
            int steps = r == 0 ? 1 : 24;
            for (int i = 0; i < steps; i++) {
                double angle = i * 2 * Math.PI / steps + r*.017;
                int x = ((int)Math.round(r*Math.cos(angle)) & ~15) + 8;
                int z = ((int)Math.round(r*Math.sin(angle)) & ~15) + 8;
                int biome = gen.biomeAt(x,z);
                if (wetBiome(biome)) continue;
                if (worldType != 4 && (biome == WorldGen.BIOME_SWAMP
                        || biome == WorldGen.BIOME_MANGROVE_SWAMP || biome == WorldGen.BIOME_BEACH)) continue;
                int h = gen.heightAt(x,z);
                if (h < WorldGen.SEA_LEVEL + 3) continue;
                if (!verify) {
                    spawnX = x+.5; spawnY = h+1; spawnZ = z+.5;
                    return true;
                }
                if (landInChunk(getOrCreateChunk(x>>4,z>>4))) return true;
                if (++probes >= 24) return false;
            }
        }
        return false;
    }

    private static boolean clearSpawnBlock(int id) {
        return id == Block.AIR || id == Block.SHORT_GRASS || id == Block.TALL_GRASS
                || id == Block.FERN || id == Block.SNOW_LAYER;
    }

    boolean drySpawnSpace(int x, int y, int z) {
        return y >= Chunk.MIN_Y+1 && y < Chunk.MAX_Y-1 && !wetBiome(getBiome(x,z))
                && clearSpawnBlock(getBlock(x,y,z)) && clearSpawnBlock(getBlock(x,y+1,z));
    }

    private static boolean safeFloor(int b) {
        return Block.solid[b] && Block.opaque[b] && !Block.hasWater(b) && !Block.isLiquid(b)
                && !Block.isLeaves(b) && !Block.isLog(b) && b != Block.MAGMA_BLOCK && b != Block.CACTUS;
    }

    private boolean landInChunk(Chunk c) {
        // Require a dry, walkable 3x3 area around the player.
        for (int r=0; r<=6; r++) for (int x=8-r; x<=8+r; x++) {
            next: for (int z=8-r; z<=8+r; z++) {
                if (Math.max(Math.abs(x-8), Math.abs(z-8)) != r) continue;
                int y = c.topY(x,z);
                while (y > Chunk.MIN_Y && clearSpawnBlock(c.get(x,y,z))) y--;
                if (y >= Chunk.MAX_Y-2 || (worldType != 1 && y < WorldGen.SEA_LEVEL+1)) continue;
                for (int i=x-1;i<=x+1;i++) for (int j=z-1;j<=z+1;j++) {
                    if (wetBiome(c.getBiome(i,j)) || !safeFloor(c.get(i,y,j))
                            || !clearSpawnBlock(c.get(i,y+1,j)) || !clearSpawnBlock(c.get(i,y+2,j))) continue next;
                }
                spawnX = c.cx*16+x+.5; spawnY = y+1; spawnZ = c.cz*16+z+.5;
                return true;
            }
        }
        return false;
    }

    void ensureDrySpawn(boolean initial) {
        if (dimension != 0 || isRemoteClient) return;
        int x=(int)Math.floor(spawnX), y=(int)Math.floor(spawnY), z=(int)Math.floor(spawnZ);
        Chunk c=getOrCreateChunk(x>>4,z>>4);
        if (!initial && drySpawnSpace(x,y,z) && (safeFloor(getBlock(x,y-1,z))
                || Block.isBed(getBlock(x,y-1,z)))) return;
        if (landInChunk(c)) return;
        if (!(worldType == 4 && wetBiome(singleBiome)) && searchLand(true)) return;
        // Never overwrite an explored chunk if the old spawn has been flooded.
        for (int cx=1; ;cx++) {
            if (getChunk(cx,0)!=null || new File(chunkDir(0),cx+"_0.chk").exists()) continue;
            Chunk fresh = getOrCreateChunk(cx,0);
            if (landInChunk(fresh)) return;
            WorldGen.spawnIsland(fresh);
            fresh.modified = fresh.dirty = true;
            fresh.meshVersion++;
            fresh.initLocalLight(0);
            if (landInChunk(fresh)) return;
        }
    }

    public Chunk getChunk(int cx, int cz) {
        int slot = ((cz & CACHE_MASK) << 6) | (cx & CACHE_MASK);
        Chunk c = fastCache[slot];
        if (c != null && c.cx == cx && c.cz == cz && !c.deleted) return c;
        c = chunks.get(chunkKey(cx, cz));
        if (c != null && !c.deleted) fastCache[slot] = c;
        return c;
    }

    private final ArrayDeque<int[]> pendingVillageSpawns = new ArrayDeque<>();
    private final HashSet<Long> populatedVillages = new HashSet<>();
    private final ArrayDeque<int[]> pendingStructureMobSpawns = new ArrayDeque<>();
    private final HashSet<Long> populatedStructureMobs = new HashSet<>();

    public void applyRemoteBlock(int x, int y, int z, int id, int m, boolean immediateMesh) {
        if (y < Chunk.MIN_Y || y >= Chunk.MAX_Y) return;
        if (id < 0 || id >= Block.COUNT || (id != Block.AIR && !Block.exists[id])) return;
        int meta = m & 0xFF;
        long ck = chunkKey(x >> 4, z >> 4);
        int localIdx = Chunk.idx(x & 15, y, z & 15);
        remoteChunkOverrides.compute(ck, (k, map) -> {
            if (map == null) map = new HashMap<>();
            map.put(localIdx, (id << 8) | meta);
            return map;
        });
        Chunk c = getChunk(x >> 4, z >> 4);
        if (c != null) {
            setBlock(x, y, z, id, meta, immediateMesh);
        }
    }

    private void putChunk(Chunk c) {
        long cKey = chunkKey(c.cx, c.cz);
        HashMap<Integer, Integer> ov = remoteChunkOverrides.get(cKey);
        if (ov != null && !ov.isEmpty()) {
            for (Map.Entry<Integer, Integer> e : ov.entrySet()) {
                int loc = e.getKey();
                int packed = e.getValue();
                if (loc >= 0 && loc < Chunk.SIZE) {
                    c.blocks[loc] = (short) (packed >>> 8);
                    c.meta[loc] = (byte) (packed & 0xFF);
                }
            }
            c.recomputeBounds();
            c.initLocalLight(dimension);
        }
        Chunk prev = chunks.put(cKey, c);
        if (prev != null && prev != c) prev.delete();
        fastCache[((c.cz & CACHE_MASK) << 6) | (c.cx & CACHE_MASK)] = c;
        // Resume block automation, including compost left curing when the chunk unloaded.
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        for (int i = 0; i < Chunk.SIZE; i++) {
            int id = c.blocks[i] & 0xFFFF;
            if (id == Block.HOPPER || id == Block.SPAWNER || id == Block.TRIAL_SPAWNER || (id == Block.COMPOSTER && c.meta[i] == 7)) {
                int lx = i & 15, lz = (i >> 4) & 15, ly = (i >> 8) + Chunk.MIN_Y;
                long key = blockKey(bx0 + lx, ly, bz0 + lz);
                if (id == Block.HOPPER) hopperBlocks.add(key);
                else if (id == Block.SPAWNER) {
                    int type = c.meta[i] & 255;
                    if (type > 0 && type < MobRegistry.COUNT) spawnerMobs.put(key, type);
                    else if (dimension == 1) spawnerMobs.putIfAbsent(key, MobRegistry.BLAZE);
                    else if (dimension == 0) spawnerMobs.putIfAbsent(key,
                            ly == 23 && c.get(lx, ly - 1, lz) == Block.STONE_BRICKS ? MobRegistry.SILVERFISH : MobRegistry.ZOMBIE);
                } else if (id == Block.TRIAL_SPAWNER) {
                    trials.computeIfAbsent(key, k -> new ArrayList<>());
                } else composterTimers.putIfAbsent(key, 20);
            }
        }
        if (c.pendingLootChests != null) {
            for (int[] lc : c.pendingLootChests) {
                long bk = blockKey(lc[0], lc[1], lc[2]);
                int block = c.get(lc[0]&15,lc[1],lc[2]&15);
                if (block == Block.BARREL && lc.length>3 && lc[3]==StructureGen.SUPPLIES) {
                    if (!barrels.containsKey(bk)) {
                        ChestData supplies=getOrCreateBarrel(lc[0],lc[1],lc[2]);
                        supplies.slots[2]=new Item.Stack(Item.BREAD,5);
                        supplies.slots[10]=new Item.Stack(Block.TORCH,12);
                        supplies.slots[15]=new Item.Stack(Block.OAK_PLANKS,16);
                    }
                } else if (block == Block.DISPENSER && lc.length>3 && lc[3]==StructureGen.ARROWS) {
                    if (!chests.containsKey(bk)) getOrCreateChest(lc[0],lc[1],lc[2]).slots[4]=new Item.Stack(Item.ARROW,9);
                } else if (block == Block.CHEST && !chests.containsKey(bk)) {
                    ChestData cd = getOrCreateChest(lc[0], lc[1], lc[2]);
                    Random r = new Random(Noise.hash2(seed ^ 0xB1AC5L, lc[0], lc[2]));
                    int table = (lc.length >= 4) ? lc[3] : 0;
                    LootTable.populate(table, cd, r);
                }
            }
            c.pendingLootChests = null;
        }
        if (c.pendingVillagers != null) {
            long ck = chunkKey(c.cx, c.cz);
            if (populatedVillages.add(ck)) pendingVillageSpawns.addAll(c.pendingVillagers);
            c.pendingVillagers = null;
        }
        if (c.pendingStructureMobs != null) {
            long ck = chunkKey(c.cx, c.cz);
            if (populatedStructureMobs.add(ck)) pendingStructureMobSpawns.addAll(c.pendingStructureMobs);
            c.pendingStructureMobs = null;
        }
    }

    // Workers only touch detached chunks. Loot, neighbours and graphics stay on the main thread.
    private final Map<Long, CompletableFuture<Chunk>> startupChunks = new HashMap<>();

    private Chunk prepareChunk(int cx, int cz, int dim) {
        Chunk c = new Chunk(cx, cz);
        if (!saveEnabled || !loadChunk(c, dim)) {
            if (dim == 2) gen.generateEnd(c);
            else if (dim == 1) gen.generateNether(c);
            else gen.generate(c);
        }
        c.initLocalLight(dim);
        return c;
    }

    int prepareSpawn(int centerX, int centerZ, int[][] order, int index) {
        final int dim = dimension;
        for (int i = index; i < Math.min(order.length, index + 24); i++) {
            int x = centerX + order[i][0], z = centerZ + order[i][1];
            if (getChunk(x, z) == null)
                startupChunks.computeIfAbsent(chunkKey(x, z), key ->
                        CompletableFuture.supplyAsync(() -> prepareChunk(x, z, dim), workers));
        }
        long deadline = System.nanoTime() + 5_000_000L;
        while (index < order.length) {
            int x = centerX + order[index][0], z = centerZ + order[index][1];
            long key = chunkKey(x, z);
            CompletableFuture<Chunk> task = startupChunks.get(key);
            if (getChunk(x, z) == null) {
                if (task == null || !task.isDone()) break;
                Chunk c = task.join();
                putChunk(c);
                propagateChunkBorderLight(c);
            }
            startupChunks.remove(key);
            index++;
            if (System.nanoTime() >= deadline) break;
        }
        return index;
    }

    public Chunk getOrCreateChunk(int cx, int cz) {
        Chunk c = getChunk(cx, cz);
        if (c != null) return c;
        c = prepareChunk(cx, cz, dimension);
        putChunk(c);
        markDirty(cx - 1, cz); markDirty(cx + 1, cz);
        markDirty(cx, cz - 1); markDirty(cx, cz + 1);
        return c;
    }

    public void markDirty(int cx, int cz) {
        Chunk c = getChunk(cx, cz);
        if (c != null) { c.dirty = true; c.meshVersion++; }
    }

    private void markDirtyIfAlreadyMeshed(int cx, int cz) {
        Chunk c = getChunk(cx, cz);
        if (c != null && (!c.dirty || c.solidMesh != null)) { c.dirty = true; c.meshVersion++; }
    }

    public int getBlock(int x, int y, int z) {
        if (y < Chunk.MIN_Y || y >= Chunk.MAX_Y) return Block.AIR;
        Chunk c = getChunk(x >> 4, z >> 4);
        return c == null ? Block.AIR : c.get(x & 15, y, z & 15);
    }

    public int getMeta(int x, int y, int z) {
        if (y < Chunk.MIN_Y || y >= Chunk.MAX_Y) return 0;
        Chunk c = getChunk(x >> 4, z >> 4);
        return c == null ? 0 : c.getMeta(x & 15, y, z & 15);
    }

    public int getBiome(int x, int z) {
        Chunk c = getChunk(x >> 4, z >> 4);
        if (c != null) return c.getBiome(x & 15, z & 15);
        if (dimension == 2) return gen.endBiomeAt(x, z);
        if (dimension == 1) return gen.netherBiomeAt(x, z);
        return gen.biomeAt(x, z);
    }

    public int getSkyLight(int x, int y, int z) {
        if (y < Chunk.MIN_Y) return 0;
        if (y >= Chunk.MAX_Y) return 15;
        Chunk c = getChunk(x >> 4, z >> 4);
        return c == null ? 15 : c.getSkyLight(x & 15, y, z & 15);
    }

    public int getBlockLight(int x, int y, int z) {
        if (y < Chunk.MIN_Y || y >= Chunk.MAX_Y) return 0;
        Chunk c = getChunk(x >> 4, z >> 4);
        return c == null ? 0 : c.getBlockLight(x & 15, y, z & 15);
    }

    public int getLight(int x, int y, int z) {
        int sl = (int) (getSkyLight(x, y, z) * sunBrightness());
        return Math.max(sl, getBlockLight(x, y, z));
    }

    public void setBlock(int x, int y, int z, int id, int m) {
        setBlock(x, y, z, id, m, false);
    }

    public void setBlock(int x, int y, int z, int id, int m, boolean immediateMesh) {
        if (y < Chunk.MIN_Y || y >= Chunk.MAX_Y) return;
        int cx = x >> 4, cz = z >> 4;
        Chunk c = getChunk(cx, cz);
        if (c == null) return;
        int lx = x & 15, lz = z & 15;
        int old = c.get(lx, y, lz);
        int oldMeta = c.getMeta(lx, y, lz);
        if (old == id && oldMeta == m) return;

        long bk = blockKey(x, y, z);
        if ((old == Block.CHEST || old == Block.TRAPPED_CHEST || old == Block.DISPENSER || (old == Block.DROPPER || old == Variants.CRAFTER) || old == Block.HOPPER)
                && id != old) chests.remove(bk);
        if (old == Block.ENDER_CHEST && id != Block.ENDER_CHEST) enderChestAnims.remove(bk);
        if (id == Block.HOPPER) hopperBlocks.add(bk);
        else if (old == Block.HOPPER) hopperBlocks.remove(bk);
        if (Block.isShulkerBox(old) && !Block.isShulkerBox(id)) shulkers.remove(bk);
        if (old == Block.TRIAL_SPAWNER && id != old) trials.remove(bk);
        if (id == Block.TRIAL_SPAWNER) trials.computeIfAbsent(bk, k -> new ArrayList<>());
        if (id == Block.SPAWNER && old != id) spawnerMobs.put(bk, m > 0 && m < MobRegistry.COUNT ? m : MobRegistry.ZOMBIE);
        if (old == Block.SPAWNER && id != Block.SPAWNER) spawnerMobs.remove(bk);
        if (old == Block.BARREL && id != Block.BARREL) barrels.remove(bk);
        if (Variants.type(old) == Block.OAK_SIGN && Variants.type(id) != Block.OAK_SIGN) signs.remove(bk);
        if (old == Block.BREWING_STAND && id != Block.BREWING_STAND) brewingStands.remove(bk);
        if (old == Block.LECTERN && id != Block.LECTERN) lecterns.remove(bk);
        if (old == Block.CHISELED_BOOKSHELF && id != Block.CHISELED_BOOKSHELF) chiseledBookshelves.remove(bk);
        if (old == Block.BELL && id != Block.BELL) bells.remove(bk);
        if (old == Block.COMPOSTER && id != Block.COMPOSTER) composterTimers.remove(bk);
        if (Variants.sensor(old) && id != old) sculkSensorTimers.remove(bk);
        if (Block.isComparator(old) && !Block.isComparator(id)) comparatorPower.remove(bk);
        if (old == Block.JUKEBOX && id != Block.JUKEBOX) {
            jukeboxes.remove(bk);
            Audio.stopRecordIfAt(x, y, z);
        }
        if (furnaceTypeFor(old) >= 0 && furnaceTypeFor(old) != furnaceTypeFor(id)) {
            furnaces.remove(bk);
        }

        c.set(lx, y, lz, id);
        c.setMeta(lx, y, lz, m);
        c.dirty = true;
        c.meshVersion++;
        c.modified = true;

        if (lx == 0) markDirty(cx - 1, cz);
        if (lx == 15) markDirty(cx + 1, cz);
        if (lz == 0) markDirty(cx, cz - 1);
        if (lz == 15) markDirty(cx, cz + 1);
        if (lx == 0 && lz == 0) markDirty(cx - 1, cz - 1);
        if (lx == 15 && lz == 0) markDirty(cx + 1, cz - 1);
        if (lx == 0 && lz == 15) markDirty(cx - 1, cz + 1);
        if (lx == 15 && lz == 15) markDirty(cx + 1, cz + 1);

        updateLightAt(x, y, z, old, id, m);

        // Instant crisp feedback when player breaks/places a block (and sync all chunks touched by light!)
        if (immediateMesh) {
            rebuildSync(c);
            for (long ck : lightDirtyChunks) {
                int lcx = (int) (ck >> 32), lcz = (int) ck;
                if (lcx == cx && lcz == cz) continue;
                if (Math.abs(lcx - cx) <= 1 && Math.abs(lcz - cz) <= 1) {
                    rebuildSync(getChunk(lcx, lcz));
                }
            }
            if (lx == 0) rebuildSync(getChunk(cx - 1, cz));
            if (lx == 15) rebuildSync(getChunk(cx + 1, cz));
            if (lz == 0) rebuildSync(getChunk(cx, cz - 1));
            if (lz == 15) rebuildSync(getChunk(cx, cz + 1));
            if (lx == 0 && lz == 0) rebuildSync(getChunk(cx - 1, cz - 1));
            if (lx == 15 && lz == 0) rebuildSync(getChunk(cx + 1, cz - 1));
            if (lx == 0 && lz == 15) rebuildSync(getChunk(cx - 1, cz + 1));
            if (lx == 15 && lz == 15) rebuildSync(getChunk(cx + 1, cz + 1));
        }

        scheduleUpdate(x, y, z);
        scheduleUpdate(x, y + 1, z);
        scheduleUpdate(x, y - 1, z);
        scheduleUpdate(x - 1, y, z);
        scheduleUpdate(x + 1, y, z);
        scheduleUpdate(x, y, z - 1);
        scheduleUpdate(x, y, z + 1);

        // Instant Nether Portal collapse whenever ANY frame obsidian or portal block is broken!
        if (!breakingPortal && ((old == Block.NETHER_PORTAL && id != Block.NETHER_PORTAL)
                || (old == Block.OBSIDIAN && id != Block.OBSIDIAN))) {
            breakConnectedPortals(x, y, z);
        }
        redstone.onBlockChanged(this, x, y, z, old, id, currentEntities);
        if (!redstone.pistonMoving) {
            if (Block.isPiston(old) && !Block.isPiston(id) && (oldMeta & 8) != 0) {
                int dir = Math.min(5, oldMeta & 7);
                int hx = x + Chunk.DX[dir], hy = y + Chunk.DY[dir], hz = z + Chunk.DZ[dir];
                if (getBlock(hx, hy, hz) == Block.PISTON_HEAD) setBlock(hx, hy, hz, Block.AIR, 0, true);
            } else if (old == Block.PISTON_HEAD && id == Block.AIR) {
                int dir = Math.min(5, oldMeta & 7);
                int bx = x - Chunk.DX[dir], by = y - Chunk.DY[dir], bz = z - Chunk.DZ[dir];
                if (Block.isPiston(getBlock(bx, by, bz)) && (getMeta(bx, by, bz) & 8) != 0) setBlock(bx, by, bz, Block.AIR, 0, true);
            }
            redstone.notifyObservers(this, x, y, z, old, id, oldMeta, m);
        }
        if (Block.isRail(old) && !Block.isRail(id)) {
            for (int[] d : CARDINAL_2D) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (Block.isRail(getBlock(x + d[0], y + dy, z + d[1]))) {
                        updateRailShape(x + d[0], y + dy, z + d[1], false);
                    }
                }
            }
        }
        // Check scaffolding & tripwire hooks attached to modified block
        for (int[] d : CARDINAL_2D) {
            int nx = x + d[0], nz = z + d[1];
            int nid = getBlock(nx, y, nz);
            if (nid == Block.SCAFFOLDING) scheduleUpdate(nx, y, nz);
            else if (nid == Block.TRIPWIRE_HOOK) {
                int dir = getMeta(nx, y, nz) & 3;
                int[] hd = new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}[dir];
                if (nx - hd[0] == x && nz - hd[1] == z) scheduleUpdate(nx, y, nz);
            }
        }
        if (getBlock(x, y + 1, z) == Block.SCAFFOLDING) scheduleUpdate(x, y + 1, z);
        if (id == Block.FIRE) {
            igniteAdjacentTnt(x, y, z);
        } else if (id == Block.TNT) {
            for (int f = 0; f < 6; f++) {
                if (getBlock(x + Chunk.DX[f], y + Chunk.DY[f], z + Chunk.DZ[f]) == Block.FIRE) {
                    setBlock(x, y, z, Block.AIR, 0, immediateMesh);
                    if (currentEntities != null) currentEntities.spawnPrimedTnt(x + 0.5, y, z + 0.5, 25 + rand.nextInt(30));
                    Audio.ignite(x + 0.5, y + 0.5, z + 0.5);
                    break;
                }
            }
        }
        if (boundNet != null && !Net.suppressBroadcast) {
            boundNet.sendBlockChange(x, y, z, id, m);
        }
    }

    public Entities currentEntities;
    public Player currentPlayer;

    private Chunk[] snapshot3x3(int cx, int cz) {
        Chunk[] nb = new Chunk[9];
        for (int oz = -1; oz <= 1; oz++)
            for (int ox = -1; ox <= 1; ox++)
                nb[(oz + 1) * 3 + (ox + 1)] = getChunk(cx + ox, cz + oz);
        return nb;
    }

    public void rebuildSync(Chunk c) {
        if (c == null || c.deleted) return;
        int ver = c.meshVersion;
        Chunk.BuiltMesh bm = Chunk.buildMeshOffThread(c, snapshot3x3(c.cx, c.cz), Settings.smoothLighting, Settings.fancyGraphics, ver);
        c.uploadBuilt(bm);
    }

    public static boolean isFallThrough(int id) {
        return id == Block.AIR || Block.isLiquid(id) || id == Block.FIRE || Block.replaceable[id];
    }

    private boolean touchesWater(int x, int y, int z) {
        return Block.hasWater(getBlock(x, y, z))
                || Block.hasWater(getBlock(x + 1, y, z)) || Block.hasWater(getBlock(x - 1, y, z))
                || Block.hasWater(getBlock(x, y + 1, z)) || Block.hasWater(getBlock(x, y - 1, z))
                || Block.hasWater(getBlock(x, y, z + 1)) || Block.hasWater(getBlock(x, y, z - 1));
    }

    private void enqueueFallCheck(int x, int y, int z) {
        long bk = blockKey(x, y, z);
        if (fallScheduled.size() < 2048 && fallScheduled.add(bk)) {
            fallUpdates.add(new long[]{x, y, z, totalTicks + 2});
        }
    }

    public void scheduleUpdate(int x, int y, int z) {
        if (y < Chunk.MIN_Y || y >= Chunk.MAX_Y) return;
        int id = getBlock(x, y, z);
        if (Block.isConcretePowder(id) && touchesWater(x, y, z)) {
            setBlock(x, y, z, Block.concreteForPowder(id), 0, true);
            return;
        }
        if (Block.gravity[id] && y > Chunk.MIN_Y && isFallThrough(getBlock(x, y - 1, z))) {
            enqueueFallCheck(x, y, z);
            return;
        }
        if (id == Block.CAVE_VINES) {
            if (!Block.vineSupport(getBlock(x,y+1,z))) enqueueFallCheck(x,y,z);
            return;
        }
        if (id == Block.POINTED_DRIPSTONE) {
            if (!Dripstone.supported(this,x,y,z,getMeta(x,y,z))) enqueueFallCheck(x,y,z);
            return;
        }
        if (Block.hasWater(id)) {
            for (int[] d : CARDINAL_6_3D) {
                int nid = getBlock(x + d[0], y + d[1], z + d[2]);
                if (Block.isConcretePowder(nid)) {
                    setBlock(x + d[0], y + d[1], z + d[2], Block.concreteForPowder(nid), 0, true);
                }
            }
        }
        if (Block.isLiquid(id)) {
            long bk = blockKey(x, y, z);
            if (liquidScheduled.size() < 4096 && liquidScheduled.add(bk)) {
                int delay = (id == Block.WATER) ? 5 : (dimension == 1 ? 10 : 30);
                liquidUpdates.add(new long[]{x, y, z, totalTicks + delay});
            }
            return;
        }
        if (id == Block.FIRE) {
            long bk = blockKey(x, y, z);
            if (fireScheduled.size() < 2048 && fireScheduled.add(bk)) {
                fireUpdates.add(new long[]{x, y, z, totalTicks + 14 + rand.nextInt(18)});
            }
            return;
        }
        if ((Block.isConcretePowder(id) || id == Block.CACTUS || Block.isSign(id) || Variants.banner(id)
                || id == Block.TORCH || id == Block.SOUL_TORCH || Block.render[id] == Block.R_CROSS
                || id == Block.SCAFFOLDING || id == Block.TRIPWIRE_HOOK || id == Block.TRIPWIRE)
                && pendingUpdates.size() < 2048) {
            pendingUpdates.add(new int[]{x, y, z});
        }
    }

    public static int blockEmission(int id, int meta) {
        return Block.lightEmission(id, meta);
    }

    private void markLightTouch(Chunk c, int lx, int lz) {
        c.dirty = true; c.meshVersion++;
        lightDirtyChunks.add(chunkKey(c.cx, c.cz));
        if (lx == 0) { markDirty(c.cx - 1, c.cz); lightDirtyChunks.add(chunkKey(c.cx - 1, c.cz)); }
        if (lx == 15) { markDirty(c.cx + 1, c.cz); lightDirtyChunks.add(chunkKey(c.cx + 1, c.cz)); }
        if (lz == 0) { markDirty(c.cx, c.cz - 1); lightDirtyChunks.add(chunkKey(c.cx, c.cz - 1)); }
        if (lz == 15) { markDirty(c.cx, c.cz + 1); lightDirtyChunks.add(chunkKey(c.cx, c.cz + 1)); }
        if (lx == 0 && lz == 0) { markDirty(c.cx - 1, c.cz - 1); lightDirtyChunks.add(chunkKey(c.cx - 1, c.cz - 1)); }
        if (lx == 15 && lz == 0) { markDirty(c.cx + 1, c.cz - 1); lightDirtyChunks.add(chunkKey(c.cx + 1, c.cz - 1)); }
        if (lx == 0 && lz == 15) { markDirty(c.cx - 1, c.cz + 1); lightDirtyChunks.add(chunkKey(c.cx - 1, c.cz + 1)); }
        if (lx == 15 && lz == 15) { markDirty(c.cx + 1, c.cz + 1); lightDirtyChunks.add(chunkKey(c.cx + 1, c.cz + 1)); }
    }

    // ---------------------------------------------------------------- Lighting BFS (zero allocation)
    private void setSky(int x, int y, int z, int v) {
        Chunk c = getChunk(x >> 4, z >> 4);
        if (c == null || y < Chunk.MIN_Y || y >= Chunk.MAX_Y) return;
        int lx = x & 15, lz = z & 15;
        if (c.getSkyLight(lx, y, lz) == v) return;
        c.setSkyLight(lx, y, lz, v);
        markLightTouch(c, lx, lz);
    }

    private void setBlk(int x, int y, int z, int v) {
        Chunk c = getChunk(x >> 4, z >> 4);
        if (c == null || y < Chunk.MIN_Y || y >= Chunk.MAX_Y) return;
        int lx = x & 15, lz = z & 15;
        if (c.getBlockLight(lx, y, lz) == v) return;
        c.setBlockLight(lx, y, lz, v);
        markLightTouch(c, lx, lz);
    }

    private void updateLightAt(int x, int y, int z, int oldId, int newId, int newMeta) {
        lightDirtyChunks.clear();
        int oldBl = getBlockLight(x, y, z);
        int newEm = blockEmission(newId, newMeta);
        // Fix #5: NEVER push stale neighbor light into blkQ before remBlkQ removes the broken light source!
        if (oldBl > newEm) {
            setBlk(x, y, z, 0);
            remBlkQ.push(x, y, z, oldBl);
            if (newEm > 0) { setBlk(x, y, z, newEm); blkQ.push(x, y, z, newEm); }
        } else {
            if (newEm > oldBl) { setBlk(x, y, z, newEm); blkQ.push(x, y, z, newEm); }
            if (Block.opacity[newId] < Block.opacity[oldId] && Block.opacity[newId] < 15) {
                for (int f = 0; f < 6; f++) {
                    int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
                    int nbl = getBlockLight(nx, ny, nz);
                    if (nbl > 1) blkQ.push(nx, ny, nz, nbl);
                }
            }
        }

        if (dimension == 0) {
            int oldSl = getSkyLight(x, y, z);
            if (Block.opacity[newId] > Block.opacity[oldId]) {
                if (oldSl > 0) { setSky(x, y, z, 0); remSkyQ.push(x, y, z, oldSl); }
            } else {
                int aboveSl = getSkyLight(x, y + 1, z);
                int op = Block.opacity[newId];
                int newSl = (aboveSl == 15 && op == 0) ? 15 : Math.max(0, aboveSl - Math.max(1, op));
                if (newSl > oldSl) { setSky(x, y, z, newSl); skyQ.push(x, y, z, newSl); }
                for (int f = 0; f < 6; f++) {
                    int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
                    int nsl = getSkyLight(nx, ny, nz);
                    if (nsl > 1) skyQ.push(nx, ny, nz, nsl);
                }
            }
        }
        flushLightQueues();
    }

    private void flushLightQueues() {
        int[] n = tmpNode;
        while (!remBlkQ.empty()) {
            remBlkQ.popInto(n);
            int x = n[0], y = n[1], z = n[2], val = n[3];
            for (int f = 0; f < 6; f++) {
                int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
                if (ny < Chunk.MIN_Y || ny >= Chunk.MAX_Y || getChunk(nx >> 4, nz >> 4) == null) continue;
                int nl = getBlockLight(nx, ny, nz);
                if (nl > 0 && nl < val) { setBlk(nx, ny, nz, 0); remBlkQ.push(nx, ny, nz, nl); }
                else if (nl >= val) blkQ.push(nx, ny, nz, nl);
                int nid = getBlock(nx, ny, nz);
                int em = blockEmission(nid, getMeta(nx, ny, nz));
                if (em > 0) { setBlk(nx, ny, nz, em); blkQ.push(nx, ny, nz, em); }
            }
        }
        while (!blkQ.empty()) {
            blkQ.popInto(n);
            int x = n[0], y = n[1], z = n[2], val = n[3];
            if (val <= 1) continue;
            for (int f = 0; f < 6; f++) {
                int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
                if (ny < Chunk.MIN_Y || ny >= Chunk.MAX_Y || getChunk(nx >> 4, nz >> 4) == null) continue;
                int op = Math.max(1, Block.opacity[getBlock(nx, ny, nz)]);
                if (op >= 15) continue;
                int nl = val - op;
                if (nl > getBlockLight(nx, ny, nz)) { setBlk(nx, ny, nz, nl); blkQ.push(nx, ny, nz, nl); }
            }
        }
        while (!remSkyQ.empty()) {
            remSkyQ.popInto(n);
            int x = n[0], y = n[1], z = n[2], val = n[3];
            for (int f = 0; f < 6; f++) {
                int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
                if (ny < Chunk.MIN_Y || ny >= Chunk.MAX_Y || getChunk(nx >> 4, nz >> 4) == null) continue;
                int nl = getSkyLight(nx, ny, nz);
                if (nl > 0 && (nl < val || (f == 0 && val == 15 && nl == 15))) { setSky(nx, ny, nz, 0); remSkyQ.push(nx, ny, nz, nl); }
                else if (nl >= val) skyQ.push(nx, ny, nz, nl);
            }
        }
        while (!skyQ.empty()) {
            skyQ.popInto(n);
            int x = n[0], y = n[1], z = n[2], val = n[3];
            if (val <= 1) continue;
            for (int f = 0; f < 6; f++) {
                int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
                if (ny < Chunk.MIN_Y || ny >= Chunk.MAX_Y || getChunk(nx >> 4, nz >> 4) == null) continue;
                int op = Block.opacity[getBlock(nx, ny, nz)];
                if (op >= 15) continue;
                int nl = (f == 0 && val == 15 && op == 0) ? 15 : val - Math.max(1, op);
                if (nl > getSkyLight(nx, ny, nz)) { setSky(nx, ny, nz, nl); skyQ.push(nx, ny, nz, nl); }
            }
        }
    }

    // ---------------------------------------------------------------- Multithreaded Chunk Streaming
    int[][] loadingOrder(int rd) {
        ensureSpiral(rd);
        int[][] order = new int[spiralDx.length][2];
        for (int i = 0; i < order.length; i++) {
            order[i][0] = spiralDx[i];
            order[i][1] = spiralDz[i];
        }
        return order;
    }

    private volatile Throwable startupMeshFailure;

    private void ensureSpiral(int rd) {
        if (cachedSpiralRd == rd) return;
        cachedSpiralRd = rd;
        List<int[]> pts = new ArrayList<>((2 * rd + 1) * (2 * rd + 1));
        int r2 = rd * rd + 2;
        for (int dz = -rd; dz <= rd; dz++)
            for (int dx = -rd; dx <= rd; dx++)
                if (dx * dx + dz * dz <= r2) pts.add(new int[]{dx, dz, dx * dx + dz * dz});
        pts.sort(Comparator.comparingInt(a -> a[2]));
        spiralDx = new int[pts.size()];
        spiralDz = new int[pts.size()];
        for (int i = 0; i < pts.size(); i++) { spiralDx[i] = pts.get(i)[0]; spiralDz[i] = pts.get(i)[1]; }
    }

    public void updateChunks(double px, double pz) {
        updateChunks(px, pz, false);
    }

    public void updateChunks(double px, double pz, boolean loadingBurst) {
        if (closed) return;
        int pcx = (int) Math.floor(px) >> 4;
        int pcz = (int) Math.floor(pz) >> 4;
        int rd = chunkRadius(Settings.renderDistance);
        ensureSpiral(rd);

        if (loadingBurst && startupMeshFailure != null) throw new CompletionException(startupMeshFailure);
        int maxAbsorb = loadingBurst ? 32 : 16;
        long uploadNs = loadingBurst ? 8_000_000L : 2_500_000L;
        int maxUpload = loadingBurst ? 24 : 10;
        int maxPendingGen = loadingBurst ? 32 : 16;
        int maxGenQueue = loadingBurst ? 16 : 8;
        int maxMeshQueue = loadingBurst ? 24 : 8;
        // Bound native buffers even when workers build faster than the GPU uploads.
        if (loadingBurst) {
            for (Chunk c : chunks.values()) if (c.meshing) maxMeshQueue--;
        }

        // 1. Absorb finished generated chunks from worker threads (O(1) each)
        int absorbed = 0;
        Chunk gc;
        while (absorbed < maxAbsorb && (gc = readyGen.poll()) != null) {
            long gk = chunkKey(gc.cx, gc.cz);
            genPending.remove(gk);
            if (gc.genEpoch != dimEpoch || chunks.containsKey(gk)) continue;
            int dx = gc.cx - pcx, dz = gc.cz - pcz;
            if (dx * dx + dz * dz > (rd + 2) * (rd + 2)) continue;
            putChunk(gc);
            propagateChunkBorderLight(gc);
            for (int oz = -1; oz <= 1; oz++)
                for (int ox = -1; ox <= 1; ox++)
                    if (ox != 0 || oz != 0) markDirtyIfAlreadyMeshed(gc.cx + ox, gc.cz + oz);
            absorbed++;
        }

        // 2. Upload finished meshes to GPU with tight frame time budget
        long deadline = System.nanoTime() + uploadNs;
        int uploaded = 0;
        Chunk.BuiltMesh bm;
        while (uploaded < maxUpload && (bm = readyMesh.poll()) != null) {
            bm.chunk.uploadBuilt(bm);
            uploaded++;
            if (System.nanoTime() > deadline) break;
        }

        // 3. Unload chunks outside render distance + 2
        int unloadR2 = (rd + 2) * (rd + 2);
        Iterator<Map.Entry<Long, Chunk>> it = chunks.entrySet().iterator();
        while (it.hasNext()) {
            Chunk c = it.next().getValue();
            int dx = c.cx - pcx, dz = c.cz - pcz;
            if (dx * dx + dz * dz > unloadR2) {
                if (c.modified && saveEnabled) saveChunk(c);
                c.delete();
                int slot = ((c.cz & CACHE_MASK) << 6) | (c.cx & CACHE_MASK);
                if (fastCache[slot] == c) fastCache[slot] = null;
                it.remove();
            }
        }

        // 4. Queue closest missing chunks for background generation
        int genQueued = 0;
        final int curEpoch = dimEpoch;
        final int curDim = dimension;
        for (int i = 0; i < spiralDx.length && genPending.size() < maxPendingGen && genQueued < maxGenQueue; i++) {
            int cx = pcx + spiralDx[i], cz = pcz + spiralDz[i];
            if (getChunk(cx, cz) != null) continue;
            long k = chunkKey(cx, cz);
            if (!genPending.add(k)) continue;
            genQueued++;
            workers.execute(() -> {
                if (closed || dimEpoch != curEpoch) { genPending.remove(k); return; }
                Chunk c = new Chunk(cx, cz);
                c.genEpoch = curEpoch;
                if (!saveEnabled || !loadChunk(c, curDim)) {
                    if (curDim == 2) gen.generateEnd(c);
                    else if (curDim == 1) gen.generateNether(c);
                    else gen.generate(c);
                }
                c.initLocalLight(curDim);
                if (closed || dimEpoch != curEpoch) { genPending.remove(k); return; }
                readyGen.add(c);
            });
        }

        // 5. Queue closest dirty chunks for background Greedy Meshing
        int meshQueued = 0;
        int smoothMode = Settings.smoothLighting;
        boolean fancy = Settings.fancyGraphics;
        int blend = Settings.biomeBlend;
        int innerR2 = Math.max(0, (rd - 1) * (rd - 1));
        for (int i = 0; i < spiralDx.length && meshQueued < maxMeshQueue && readyMesh.size() < 24; i++) {
            int cx = pcx + spiralDx[i], cz = pcz + spiralDz[i];
            Chunk c = getChunk(cx, cz);
            if (c == null || !c.dirty || c.meshing) continue;
            int r2 = spiralDx[i] * spiralDx[i] + spiralDz[i] * spiralDz[i];
            if (r2 <= innerR2) {
                if (getChunk(cx - 1, cz) == null || getChunk(cx + 1, cz) == null
                        || getChunk(cx, cz - 1) == null || getChunk(cx, cz + 1) == null) continue;
            }
            c.meshing = true;
            int ver = c.meshVersion;
            Chunk[] nb = snapshot3x3(cx, cz);
            meshQueued++;
            workers.execute(() -> {
                if (closed || c.deleted || dimEpoch != curEpoch) return;
                Chunk.BuiltMesh built;
                try {
                    built = Chunk.buildMeshOffThread(c, nb, smoothMode, fancy, ver, blend);
                } catch (RuntimeException | Error failure) {
                    if (loadingBurst) startupMeshFailure = failure;
                    c.meshing = false;
                    throw failure;
                }
                synchronized (meshQueueLock) {
                    if (closed || c.deleted || dimEpoch != curEpoch) built.free();
                    else readyMesh.add(built);
                }
            });
        }
    }

    /** Propagate skylight & blocklight across newly loaded chunk edges to prevent dark lighting seams. */
    private void propagateChunkBorderLight(Chunk c) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        int minY = (dimension == 1) ? 1 : (Chunk.MIN_Y + 1);
        int maxCap = (dimension == 1) ? (WorldGen.NETHER_HEIGHT - 2) : (Chunk.MAX_Y - 2);
        int top = Math.min(maxCap, c.maxY + 2);
        for (int[] s : CARDINAL_2D) {
            Chunk nb = getChunk(c.cx + s[0], c.cz + s[1]);
            if (nb == null) continue;
            int limY = Math.min(maxCap, Math.max(top, nb.maxY + 2));
            for (int k = 0; k < 16; k++) {
                int lx = s[0] < 0 ? 0 : (s[0] > 0 ? 15 : k);
                int lz = s[1] < 0 ? 0 : (s[1] > 0 ? 15 : k);
                int nx = lx + s[0], nz = lz + s[1];
                int wx = bx0 + lx, wz = bz0 + lz;
                int nwx = bx0 + nx, nwz = bz0 + nz;
                for (int y = minY; y <= limY; y++) {
                    int slA = c.getSkyLight(lx, y, lz), slB = nb.getSkyLight(nx & 15, y, nz & 15);
                    if (slA > slB + 1 && Block.opacity[nb.get(nx & 15, y, nz & 15)] < 15) skyQ.push(wx, y, wz, slA);
                    else if (slB > slA + 1 && Block.opacity[c.get(lx, y, lz)] < 15) skyQ.push(nwx, y, nwz, slB);
                    int blA = c.getBlockLight(lx, y, lz), blB = nb.getBlockLight(nx & 15, y, nz & 15);
                    if (blA > blB + 1 && Block.opacity[nb.get(nx & 15, y, nz & 15)] < 15) blkQ.push(wx, y, wz, blA);
                    else if (blB > blA + 1 && Block.opacity[c.get(lx, y, lz)] < 15) blkQ.push(nwx, y, nwz, blB);
                }
            }
        }
        if (!skyQ.empty() || !blkQ.empty()) flushLightQueues();
    }

    public void markAllDirty() {
        for (Chunk c : chunks.values()) { c.dirty = true; c.meshVersion++; }
    }

    // ---------------------------------------------------------------- Day/Night & Ticks
    public float dayAngle() { return (float) (((time % 24000L) / 24000.0) * Math.PI * 2.0); }

    public float sunBrightness() {
        if (dimension == 2) return 0.85f;
        if (dimension == 1) return 0.16f;
        float t = (time % 24000L) / 24000f;
        float s = (float) Math.sin(t * Math.PI * 2.0);
        float f = Math.max(0f, Math.min(1f, s * 2.2f + 0.55f));
        float base = 0.24f + 0.76f * f;
        float dim = base * (1f - rainLevel * 0.28f) * (1f - thunderLevel * 0.25f);
        return Math.max(0.16f, dim);
    }

    public void setWeather(boolean rain, boolean thunder, int durationTicks) {
        int dur = Math.max(20, durationTicks);
        if (!rain && !thunder) {
            raining = false;
            thundering = false;
            clearWeatherTime = dur;
            rainTime = dur;
            thunderTime = dur;
        } else {
            clearWeatherTime = 0;
            raining = true;
            rainTime = dur;
            thundering = thunder;
            if (thunder) thunderTime = dur;
        }
    }

    public void clearWeather() {
        raining = false;
        thundering = false;
        clearWeatherTime = 0;
        rainTime = 12000 + rand.nextInt(168000);
        thunderTime = 12000 + rand.nextInt(168000);
    }

    /** Returns 0 = none (dry/dimension != 0), 1 = rain, 2 = snow at world pos (wx, wy, wz). */
    public int precipitationAt(int wx, int wy, int wz) {
        if (dimension != 0) return 0;
        int b = getBiome(wx, wz);
        if (b == WorldGen.BIOME_DESERT || b == WorldGen.BIOME_SAVANNA || b == WorldGen.BIOME_WINDSWEPT_SAVANNA
                || b == WorldGen.BIOME_BADLANDS || b == WorldGen.BIOME_ERODED_BADLANDS
                || b == WorldGen.BIOME_WOODED_BADLANDS) {
            return 0;
        }
        if (b == WorldGen.BIOME_SNOWY_PLAINS || b == WorldGen.BIOME_ICE_SPIKES
                || b == WorldGen.BIOME_FROZEN_PEAKS || b == WorldGen.BIOME_SNOWY_TAIGA
                || b == WorldGen.BIOME_SNOWY_BEACH || b == WorldGen.BIOME_SNOWY_SLOPES
                || b == WorldGen.BIOME_GROVE || b == WorldGen.BIOME_JAGGED_PEAKS
                || b == WorldGen.BIOME_FROZEN_OCEAN || b == WorldGen.BIOME_DEEP_FROZEN_OCEAN
                || b == WorldGen.BIOME_FROZEN_RIVER) {
            return 2;
        }
        if (wy >= 136 && (b == WorldGen.BIOME_TAIGA || b == WorldGen.BIOME_OLD_GROWTH_TAIGA
                || b == WorldGen.BIOME_MOUNTAINS || b == WorldGen.BIOME_WINDSWEPT_HILLS
                || b == WorldGen.BIOME_STONY_PEAKS)) {
            return 2;
        }
        return 1;
    }

    public boolean isOpenToRain(int wx, int wy, int wz) {
        if (dimension != 0 || !raining || precipitationAt(wx, wy, wz) != 1) return false;
        Chunk c = getChunk(wx >> 4, wz >> 4);
        return c != null && wy >= c.topY(wx & 15, wz & 15);
    }

    public void spawnLightning(double x, double y, double z, Player player, Entities entities) {
        if (entities!=null && dimension==0) {
            int[] rod=entities.findNearestBlock(this,(int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z),16,Block.LIGHTNING_ROD,false);
            if(rod!=null && getSkyLight(rod[0],rod[1]+1,rod[2])==15) {
                x=rod[0]+0.5; y=rod[1]+1; z=rod[2]+0.5;
                entities.lightningBolts.add(new Entities.LightningBolt(x,y,z,rand.nextLong()));
                Audio.thunder(x,y,z);
                for(var m:entities.mobs) if(m.type==MobRegistry.VILLAGER && m.alive() &&
                        Math.hypot(m.x-x,m.z-z)<=30 && Math.abs(m.y-y)<=30) {
                    grantAdvancement("lightning_rod_with_villager_no_fire"); break;
                }
                return;
            }
        }
        if (entities != null) {
            entities.lightningBolts.add(new Entities.LightningBolt(x, y, z, rand.nextLong()));
        }
        Audio.thunder(x, y, z);
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
        if (gameRules.doFireTick && dimension == 0
                && getBlock(bx, by, bz) == Block.AIR && Block.solid[getBlock(bx, by - 1, bz)]) {
            setBlock(bx, by, bz, Block.FIRE, 0, true);
        }
        if (player != null) {
            double dx = player.x - x, dy = player.y - y, dz = player.z - z;
            if (dx * dx + dy * dy + dz * dz <= 3.5 * 3.5) {
                player.fireTicks = Math.max(player.fireTicks, 160);
                player.hurt(this, entities, DamageSource.lightning(), 5f, 0, 0, 0);
            }
        }
        if (entities != null && !entities.mobs.isEmpty()) {
            List<Entities.Mob> toConvert = null;
            for (Entities.Mob m : entities.mobs) {
                if (m.health <= 0) continue;
                double dx = m.x - x, dy = m.y - y, dz = m.z - z;
                if (dx * dx + dy * dy + dz * dz <= 3.5 * 3.5) {
                    if (m.type == Entities.MOB_CREEPER) {
                        m.charged = true;
                    } else if (m.type == Entities.MOB_PIG || m.type == Entities.MOB_VILLAGER) {
                        if (toConvert == null) toConvert = new ArrayList<>();
                        toConvert.add(m);
                    } else {
                        m.health -= 5f;
                        m.hurtTimer = 8;
                        if (!MobRegistry.get(m.type).fireImmune) {
                            m.fireTicks = Math.max(m.fireTicks, 160);
                        }
                        Audio.mobHurt(m.type, m.x, m.y + m.height * 0.5, m.z);
                    }
                }
            }
            if (toConvert != null) {
                for (Entities.Mob src : toConvert) {
                    int newType = (src.type == Entities.MOB_PIG) ? Entities.MOB_ZOMBIFIED_PIGLIN : Entities.MOB_WITCH;
                    entities.mobs.remove(src);
                    Entities.Mob nm = entities.spawnMob(newType, this, src.x, src.y, src.z);
                    if (nm != null) {
                        nm.yaw = nm.prevYaw = src.yaw;
                        nm.headYaw = nm.prevHeadYaw = src.headYaw;
                        nm.persistent = src.persistent;
                    }
                }
            }
        }
    }

    // Persist completed waves in the block. An unfinished wave restarts after reloading.
    private final Map<Long, List<Entities.Mob>> trials = new HashMap<>();

    void tickTrials(Player player, Entities entities) {
        if (player == null || !player.alive() || entities == null || isRemoteClient || gameMode == 3 || Settings.difficulty == 0) return;
        for (var entry : new ArrayList<>(trials.entrySet())) {
            long key = entry.getKey();
            int x = keyX(key), y = keyY(key), z = keyZ(key);
            if (getBlock(x,y,z)!=Block.TRIAL_SPAWNER) continue;
            int state=getMeta(x,y,z);
            // 2..61 encode remaining half-minutes in chunk metadata, including across saves.
            if (state>=2 && state<=61) {
                if(totalTicks%600==0) setBlock(x,y,z,Block.TRIAL_SPAWNER,state==2?0:state-1,false);
                continue;
            }
            double dx=player.x-x-.5,dy=player.y+1-y-.5,dz=player.z-z-.5;
            if (dx*dx+dy*dy+dz*dz>196) continue;
            List<Entities.Mob> wave=entry.getValue();
            boolean ominous=(state&64)!=0;
            int stage=state&1;
            if (!wave.isEmpty()) {
                wave.removeIf(m -> m.alive() && !entities.mobs.contains(m));
                if (wave.isEmpty() || wave.stream().anyMatch(Entities.Mob::alive)) continue;
                wave.clear();
                if (++stage==2) {
                    setBlock(x,y,z,Block.TRIAL_SPAWNER,61,false);
                    awardTrialItem(player,entities,new Item.Stack(ominous?Item.OMINOUS_TRIAL_KEY:Item.TRIAL_KEY,1));
                    entities.spawnSparkles(x+.5,y+1,z+.5,0xffffac52,20);
                    continue;
                }
                setBlock(x,y,z,Block.TRIAL_SPAWNER,stage|(ominous?64:0),false);
            }
            if (!visibleTrialPath(x,y,z,dx,dy,dz)) continue;
            if (player.badOmenTicks>0) {
                player.clearEffect("bad_omen");
                player.applyEffect("trial_omen",18000,0,false);
            }
            ominous |= player.trialOmenTicks>0;
            int[] types=stage==0 ? new int[]{MobRegistry.ZOMBIE,MobRegistry.SKELETON,MobRegistry.SPIDER}
                    : new int[]{MobRegistry.BREEZE,MobRegistry.SPIDER,MobRegistry.SKELETON};
            int start=rand.nextInt(8);
            for (int i=0;i<24 && wave.size()<(ominous?3:2);i++) {
                double angle=(start+i)*Math.PI/4;
                int radius=4-i/8;
                int ox=(int)Math.round(Math.cos(angle)*radius),oz=(int)Math.round(Math.sin(angle)*radius);
                int sx=x+ox,sz=z+oz;
                if (getBlock(sx,y,sz)!=Block.AIR || getBlock(sx,y+1,sz)!=Block.AIR
                        || !Block.solid[getBlock(sx,y-1,sz)] || !visibleTrialPath(x,y,z,ox,0,oz)) continue;
                Entities.Mob m=entities.spawnMob(types[wave.size()],this,sx+.5,y+.05,sz+.5);
                if(m!=null){m.persistent=true;wave.add(m);}
            }
            if(!wave.isEmpty()) setBlock(x,y,z,Block.TRIAL_SPAWNER,128|stage|(ominous?64:0),false);
        }
    }

    private boolean visibleTrialPath(int x,int y,int z,double dx,double dy,double dz) {
        int n=(int)Math.ceil(Math.sqrt(dx*dx+dy*dy+dz*dz)*4);
        for(int i=1;i<n;i++) {
            double t=(double)i/n;
            int a=(int)Math.floor(x+.5+dx*t),b=(int)Math.floor(y+.5+dy*t),c=(int)Math.floor(z+.5+dz*t);
            if((x!=a || y!=b || z!=c) && Block.opaque[getBlock(a,b,c)])return false;
        }
        return true;
    }

    private void awardTrialItem(Player player, Entities entities, Item.Stack stack) {
        if (!player.addItem(stack)) entities.spawnDrop(player.x,player.y+0.5,player.z,stack);
    }

    boolean unlockVault(int x, int y, int z, Player player, Entities entities) {
        if (isRemoteClient || entities == null || getBlock(x,y,z) != Block.VAULT || (getMeta(x,y,z) & 16) != 0) return false;
        boolean ominous=(getMeta(x,y,z)&8)!=0;
        int required=ominous?Item.OMINOUS_TRIAL_KEY:Item.TRIAL_KEY;
        Item.Stack key = player.held();
        if (Item.empty(key) || key.id != required) key = player.offhand[0];
        if (Item.empty(key) || key.id != required) return false;
        setBlock(x,y,z,Block.VAULT,getMeta(x,y,z) | 16,false);
        grantAdvancement(ominous ? "revaulting" : "under_lock_and_key");
        if (gameMode != 1 && --key.count == 0) {
            if (key == player.held()) player.inv[player.selected] = null;
            else player.offhand[0] = null;
        }
        awardTrialItem(player,entities,new Item.Stack(Item.WIND_CHARGE,3+rand.nextInt(4)));
        if(ominous) awardTrialItem(player,entities,new Item.Stack(rand.nextInt(10)==0?Item.HEAVY_CORE:Item.DIAMOND,1));
        int[] rewards = {Item.DIAMOND, Item.EMERALD, Item.GOLDEN_APPLE, Item.BREEZE_ROD};
        awardTrialItem(player,entities,new Item.Stack(rewards[rand.nextInt(rewards.length)],1));
        entities.spawnSparkles(x+0.5,y+1,z+0.5,0xFFFFBC52,16);
        return true;
    }

    public void tick(Player player, Entities entities) {
        this.currentPlayer = player;
        this.currentEntities = entities;
        totalTicks++;
        if (gameRules.doDaylightCycle) time++;
        if (dimension == 0) {
            if (raining && rainLevel < 1f) rainLevel = Math.min(1f, rainLevel + 0.01f);
            else if (!raining && rainLevel > 0f) rainLevel = Math.max(0f, rainLevel - 0.01f);
            if (thundering && thunderLevel < 1f) thunderLevel = Math.min(1f, thunderLevel + 0.01f);
            else if (!thundering && thunderLevel > 0f) thunderLevel = Math.max(0f, thunderLevel - 0.01f);
            if (gameRules.doWeatherCycle) {
                if (clearWeatherTime > 0) {
                    clearWeatherTime--;
                    raining = false;
                    thundering = false;
                } else {
                    if (--thunderTime <= 0) {
                        thundering = !thundering;
                        thunderTime = thundering ? (3600 + rand.nextInt(12000)) : (12000 + rand.nextInt(168000));
                    }
                    if (--rainTime <= 0) {
                        raining = !raining;
                        rainTime = raining ? (12000 + rand.nextInt(12000)) : (12000 + rand.nextInt(168000));
                        if (!raining) thundering = false;
                    }
                }
            }
            if (raining && thundering && player != null && entities != null && !chunks.isEmpty() && rand.nextInt(1200) == 0) {
                int pcx = (int) Math.floor(player.x) >> 4, pcz = (int) Math.floor(player.z) >> 4;
                int simR = Math.max(2, Math.min(Settings.simulationDistance, Settings.renderDistance));
                int cx = pcx + rand.nextInt(simR * 2 + 1) - simR;
                int cz = pcz + rand.nextInt(simR * 2 + 1) - simR;
                Chunk c = getChunk(cx, cz);
                if (c != null) {
                    int lx = rand.nextInt(16), lz = rand.nextInt(16);
                    int wx = (cx << 4) + lx, wz = (cz << 4) + lz;
                    int sy = c.topY(lx, lz) + 1;
                    if (precipitationAt(wx, sy, wz) == 1) {
                        spawnLightning(wx + 0.5, sy, wz + 0.5, player, entities);
                    }
                }
            }
        } else {
            rainLevel = 0f;
            thunderLevel = 0f;
        }
        stats.playTicks++;
        redstone.tick(this, entities);

        // Spawn villagers generated inside newly loaded Village chunks!
        if (entities != null && !pendingVillageSpawns.isEmpty()) {
            int n = Math.min(8, pendingVillageSpawns.size());
            for (int i = 0; i < n; i++) {
                int[] vs = pendingVillageSpawns.poll();
                if (vs != null) {
                    if (vs.length >= 9 && vs[8] == 1) entities.spawnZombieVillager(vs[0] + 0.5, vs[1] + 0.05, vs[2] + 0.5, vs[3], vs[4]);
                    else entities.spawnVillager(vs[0] + 0.5, vs[1] + 0.05, vs[2] + 0.5, vs[3], vs[4], vs[5], vs[6], vs[7]);
                }
            }
        }
        if (entities != null && !pendingStructureMobSpawns.isEmpty()) {
            int n = Math.min(8, pendingStructureMobSpawns.size());
            for (int i = 0; i < n; i++) {
                int[] sm = pendingStructureMobSpawns.poll();
                if (sm != null && sm.length >= 4) {
                    Entities.Mob mob = entities.spawnMob(sm[3], this, sm[0] + 0.5, sm[1] + 0.05, sm[2] + 0.5);
                    if (mob != null) mob.persistent = true;
                }
            }
        }

        if (totalTicks % 10 == 0 && !trials.isEmpty()) tickTrials(player, entities);
        while (!fallUpdates.isEmpty() && fallUpdates.peek()[3] <= totalTicks) {
            long[] fe = fallUpdates.poll();
            int x = (int) fe[0], y = (int) fe[1], z = (int) fe[2];
            fallScheduled.remove(blockKey(x, y, z));
            int id = getBlock(x, y, z);
            int meta = getMeta(x, y, z);
            if (Block.isConcretePowder(id) && touchesWater(x, y, z)) {
                setBlock(x, y, z, Block.concreteForPowder(id), 0, true);
                continue;
            }
            if (id == Block.CAVE_VINES && !Block.vineSupport(getBlock(x,y+1,z))) {
                int bottom = y;
                while (bottom > Chunk.MIN_Y && getBlock(x,bottom-1,z) == Block.CAVE_VINES) bottom--;
                // Remove from the tip up to avoid scheduling each segment again.
                for (int vy=bottom; vy<=y; vy++) {
                    if (entities != null && gameRules.doTileDrops && (getMeta(x,vy,z)&1)!=0)
                        entities.spawnDrop(x+0.5,vy+0.5,z+0.5,new Item.Stack(Item.GLOW_BERRIES,1));
                    setBlock(x,vy,z,Block.AIR,0,vy==y);
                }
                continue;
            }
            boolean shouldFall = false;
            if (Block.gravity[id] && y > Chunk.MIN_Y && isFallThrough(getBlock(x, y - 1, z))) {
                shouldFall = true;
            } else if (id == Block.POINTED_DRIPSTONE && !Dripstone.supported(this,x,y,z,meta)) {
                Dripstone.detach(this,entities,x,y,z,meta);
                continue;
            }
            if (shouldFall) {
                setBlock(x, y, z, Block.AIR, 0, true);
                if (entities != null) entities.spawnFallingBlock(id, meta, x, y, z);
                else setBlock(x, y - 1, z, id, meta);
            }
        }

        int budget = Math.min(256, pendingUpdates.size());
        for (int i = 0; i < budget; i++) {
            int[] pos = pendingUpdates.poll();
            if (pos == null) break;
            int x = pos[0], y = pos[1], z = pos[2];
            int id = getBlock(x, y, z);

            if (Block.isConcretePowder(id) && touchesWater(x, y, z)) {
                setBlock(x, y, z, Block.concreteForPowder(id), 0, true);
            } else if (id == Block.CACTUS) {
                int below = getBlock(x, y - 1, z);
                boolean ok = (below == Block.SAND || below == Block.CACTUS)
                        && !Block.solid[getBlock(x - 1, y, z)] && !Block.solid[getBlock(x + 1, y, z)]
                        && !Block.solid[getBlock(x, y, z - 1)] && !Block.solid[getBlock(x, y, z + 1)];
                if (!ok) {
                    setBlock(x, y, z, Block.AIR, 0, true);
                    entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(Block.CACTUS, 1));
                }
            } else if (Block.isSign(id) || Variants.banner(id)) {
                int sm = getMeta(x, y, z) & 7;
                boolean ok;
                if (sm < 4) ok = Block.solid[getBlock(x, y + (Variants.hanging(id)?1:-1), z)];
                else if (sm == 4) ok = Block.solid[getBlock(x, y, z + 1)];
                else if (sm == 5) ok = Block.solid[getBlock(x, y, z - 1)];
                else if (sm == 6) ok = Block.solid[getBlock(x + 1, y, z)];
                else ok = Block.solid[getBlock(x - 1, y, z)];
                if (!ok) {
                    setBlock(x, y, z, Block.AIR, 0, true);
                    entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(id, 1));
                }
            } else if (id == Block.TORCH || id == Block.SOUL_TORCH) {
                int tm = getMeta(x, y, z);
                boolean ok;
                if (tm == 1) ok = Block.solid[getBlock(x - 1, y, z)];
                else if (tm == 2) ok = Block.solid[getBlock(x + 1, y, z)];
                else if (tm == 3) ok = Block.solid[getBlock(x, y, z - 1)];
                else if (tm == 4) ok = Block.solid[getBlock(x, y, z + 1)];
                else ok = Block.solid[getBlock(x, y - 1, z)];
                if (!ok) {
                    setBlock(x, y, z, Block.AIR, 0, true);
                    entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(id, 1));
                }
            } else if (id == Block.SCAFFOLDING) {
                int dist = computeScaffoldingMeta(x, y, z);
                int curM = getMeta(x, y, z) & 7;
                if (dist > 6) {
                    setBlock(x, y, z, Block.AIR, 0, true);
                    if (entities != null && gameRules.doTileDrops) {
                        entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(Block.SCAFFOLDING, 1));
                    }
                    scheduleUpdate(x, y + 1, z);
                    for (int[] d : CARDINAL_2D) scheduleUpdate(x + d[0], y, z + d[1]);
                } else if (dist != curM) {
                    setBlock(x, y, z, Block.SCAFFOLDING, dist, true);
                    scheduleUpdate(x, y + 1, z);
                    for (int[] d : CARDINAL_2D) scheduleUpdate(x + d[0], y, z + d[1]);
                }
            } else if (id == Block.TRIPWIRE_HOOK) {
                int dir = getMeta(x, y, z) & 3;
                int[] hd = new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}[dir];
                if (!Block.isFullCube(getBlock(x - hd[0], y, z - hd[1]))) {
                    setBlock(x, y, z, Block.AIR, 0, true);
                    if (entities != null && gameRules.doTileDrops) {
                        entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(Block.TRIPWIRE_HOOK, 1));
                    }
                }
            } else if (Block.render[id] == Block.R_CROSS) {
                if (id == Block.COBWEB) continue;
                int below = getBlock(x, y - 1, z);
                boolean ok;
                if (id == Block.SUGAR_CANE) {
                    ok = (below == Block.SAND || below == Block.DIRT || below == Block.GRASS || below == Block.SUGAR_CANE);
                } else if (id == Block.KELP) {
                    ok = (below == Block.KELP || Block.solid[below]);
                } else if (id == Block.BAMBOO_BLK) {
                    ok = (below == Block.BAMBOO_BLK || Block.solid[below]);
                } else if (id == Block.SPORE_BLOSSOM || id == Block.HANGING_ROOTS) {
                    ok = Block.solid[getBlock(x, y + 1, z)];
                } else if (id == Block.AMETHYST_CLUSTER) {
                    ok = false;
                    for (int f = 0; f < 6; f++) {
                        if (Block.solid[getBlock(x + Chunk.DX[f], y + Chunk.DY[f], z + Chunk.DZ[f])]) { ok = true; break; }
                    }
                } else {
                    ok = Block.solid[below];
                }
                if (!ok) {
                    if(id==Variants.POT && entities!=null && gameRules.doTileDrops){
                        int flower=Variants.potted(getMeta(x,y,z));
                        if(flower!=0)entities.spawnDrop(x+0.5,y+0.3,z+0.5,new Item.Stack(flower,1));
                    }
                    setBlock(x, y, z, Block.AIR, 0);
                    if (id != Block.SHORT_GRASS && id != Block.DEAD_BUSH) {
                        int dropId = (id == Block.BAMBOO_BLK) ? Item.BAMBOO : id;
                        if (entities != null) entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(dropId, 1));
                    }
                }
            }
        }

        // Process timed Minecraft Water & Lava flow updates!
        int lqCount = liquidUpdates.size();
        for (int i = 0; i < lqCount; i++) {
            long[] entry = liquidUpdates.poll();
            if (entry == null) break;
            if (entry[3] > totalTicks) { liquidUpdates.add(entry); continue; }
            int x = (int) entry[0], y = (int) entry[1], z = (int) entry[2];
            liquidScheduled.remove(blockKey(x, y, z));
            tickLiquidAt(x, y, z, entities);
        }

        // Process timed Fire burn-out, infinite Netherrack/Soul Sand flames & flammable block burning/spreading!
        int fqCount = fireUpdates.size();
        for (int i = 0; i < fqCount; i++) {
            long[] entry = fireUpdates.poll();
            if (entry == null) break;
            if (entry[3] > totalTicks) { fireUpdates.add(entry); continue; }
            int x = (int) entry[0], y = (int) entry[1], z = (int) entry[2];
            fireScheduled.remove(blockKey(x, y, z));
            if (gameRules.doFireTick) tickFireAt(x, y, z);
        }

        // Animate 3D chest lids, ender chest lids & shulker box lids smoothly
        for (ChestData cd : chests.values()) {
            cd.prevLidAngle = cd.lidAngle;
            if (cd.isOpen) cd.lidAngle = Math.min(1f, cd.lidAngle + 0.14f);
            else cd.lidAngle = Math.max(0f, cd.lidAngle - 0.14f);
        }
        for (ChestData cd : enderChestAnims.values()) {
            cd.prevLidAngle = cd.lidAngle;
            if (cd.isOpen) cd.lidAngle = Math.min(1f, cd.lidAngle + 0.14f);
            else cd.lidAngle = Math.max(0f, cd.lidAngle - 0.14f);
        }
        for (ShulkerData sd : shulkers.values()) {
            sd.prevOpenProgress = sd.openProgress;
            if (sd.viewers > 0) sd.openProgress = Math.min(1f, sd.openProgress + 0.10f);
            else sd.openProgress = Math.max(0f, sd.openProgress - 0.10f);
        }

        // Furnaces, Blast Furnaces (100t) & Smokers (100t)
        for (Map.Entry<Long, FurnaceData> e : furnaces.entrySet()) {
            long k = e.getKey();
            int fx = keyX(k), fy = keyY(k), fz = keyZ(k);
            if (getChunk(fx >> 4, fz >> 4) == null) continue;
            int cur = getBlock(fx, fy, fz);
            int ft = furnaceTypeFor(cur);
            if (ft < 0) continue;
            FurnaceData fd = e.getValue();
            fd.type = ft;

            boolean wasLit = fd.burnTime > 0;
            if (fd.burnTime > 0) fd.burnTime = Math.max(0, fd.burnTime - (fd.type == 0 ? 1 : 2));

            HashMap<Integer, Integer> recipeMap = fd.type == 1 ? Recipes.blastSmelt
                    : (fd.type == 2 ? Recipes.smokeSmelt : Recipes.smelt);
            Integer resId = Item.empty(fd.input) ? null : recipeMap.get(fd.input.id);
            boolean canSmelt = resId != null && (Item.empty(fd.output)
                    || (fd.output.id == resId && fd.output.count < Item.maxStack[resId]));

            if (canSmelt && fd.burnTime <= 0 && !Item.empty(fd.fuel)) {
                Integer fv = Recipes.fuel.get(fd.fuel.id);
                if (fv != null && fv > 0) {
                    fd.burnTime = fv; fd.burnMax = fv;
                    if (fd.fuel.id == Item.LAVA_BUCKET) fd.fuel = new Item.Stack(Item.BUCKET, 1);
                    else { fd.fuel.count--; if (fd.fuel.count <= 0) fd.fuel = null; }
                }
            }

            int cookMax = fd.cookMax();
            if (canSmelt && fd.burnTime > 0) {
                fd.cookTime++;
                if (fd.cookTime >= cookMax) {
                    fd.cookTime = 0;
                    fd.input.count--;
                    if (fd.input.count <= 0) fd.input = null;
                    if (Item.empty(fd.output)) fd.output = new Item.Stack(resId, 1);
                    else fd.output.count++;
                    float xpAdd = (resId == Item.NETHERITE_SCRAP) ? 2.0f
                            : ((resId == Item.DIAMOND || resId == Item.EMERALD || resId == Item.GOLD_INGOT || resId == Item.GREEN_DYE) ? 1.0f
                            : ((resId == Item.IRON_INGOT || resId == Item.COPPER_INGOT) ? 0.7f
                            : ((resId == Item.COOKED_PORKCHOP || resId == Item.COOKED_BEEF || resId == Item.COOKED_CHICKEN
                                || resId == Item.COOKED_MUTTON || resId == Item.COOKED_RABBIT || resId == Item.COOKED_COD
                                || resId == Item.COOKED_SALMON || resId == Item.BAKED_POTATO || resId == Item.DRIED_KELP) ? 0.35f : 0.1f)));
                    fd.storedXp += xpAdd;
                }
            } else if (!canSmelt) {
                fd.cookTime = 0;
            } else if (fd.cookTime > 0) {
                fd.cookTime = Math.max(0, fd.cookTime - 2);
            }

            boolean isLit = fd.burnTime > 0;
            if (wasLit != isLit && ft >= 0) {
                int targetId = fd.type == 1 ? (isLit ? Block.LIT_BLAST_FURNACE : Block.BLAST_FURNACE)
                        : (fd.type == 2 ? (isLit ? Block.LIT_SMOKER : Block.SMOKER)
                        : (isLit ? Block.LIT_FURNACE : Block.FURNACE));
                setBlock(fx, fy, fz, targetId, getMeta(fx, fy, fz), true);
            }
        }

        // Brewing Stands (400 ticks per brew, blaze powder fuel = 20 ops, syncs bottle mask to chunk meta)
        for (Map.Entry<Long, BrewingStandData> e : brewingStands.entrySet()) {
            long k = e.getKey();
            int bx = keyX(k), by = keyY(k), bz = keyZ(k);
            if (getBlock(bx, by, bz) != Block.BREWING_STAND) continue;
            BrewingStandData bs = e.getValue();
            if (bs.fuel <= 0 && !Item.empty(bs.fuelSlot) && bs.fuelSlot.id == Item.BLAZE_POWDER) {
                bs.fuelSlot.count--;
                if (bs.fuelSlot.count <= 0) bs.fuelSlot = null;
                bs.fuel = 20;
            }
            boolean canBrew = !Item.empty(bs.ingredient) && bs.fuel > 0;
            if (canBrew) {
                boolean anyMatch = false;
                for (int i = 0; i < 3; i++) {
                    if (!Item.empty(bs.bottles[i]) && Potions.brew(bs.bottles[i], bs.ingredient.id) != null) {
                        anyMatch = true;
                        break;
                    }
                }
                canBrew = anyMatch;
            }
            if (canBrew) {
                if (bs.brewTime <= 0) bs.brewTime = BrewingStandData.BREW_MAX;
                else {
                    bs.brewTime--;
                    if (bs.brewTime <= 0) {
                        for (int i = 0; i < 3; i++) {
                            if (!Item.empty(bs.bottles[i])) {
                                Item.Stack res = Potions.brew(bs.bottles[i], bs.ingredient.id);
                                if (res != null) bs.bottles[i] = res;
                            }
                        }
                        bs.ingredient.count--;
                        if (bs.ingredient.count <= 0) bs.ingredient = null;
                        bs.fuel--;
                        Audio.brewing(bx + 0.5, by + 0.5, bz + 0.5);
                    }
                }
            } else {
                bs.brewTime = 0;
            }
            int mask = 0;
            for (int i = 0; i < 3; i++) if (!Item.empty(bs.bottles[i])) mask |= (1 << i);
            if (getMeta(bx, by, bz) != mask) {
                setBlock(bx, by, bz, Block.BREWING_STAND, mask, true);
            }
        }

        // Ringing Village Bells
        if (!bells.isEmpty()) {
            Iterator<BellData> bit = bells.values().iterator();
            while (bit.hasNext()) {
                BellData bd = bit.next();
                if (bd.ringTicks > 0) bd.ringTicks--;
                if (bd.ringTicks <= 0) bit.remove();
            }
        }

        // Composter level 7 -> 8 ready transitions
        if (!composterTimers.isEmpty()) {
            Iterator<Map.Entry<Long, Integer>> cit = composterTimers.entrySet().iterator();
            while (cit.hasNext()) {
                Map.Entry<Long, Integer> ce = cit.next();
                int rem = ce.getValue() - 1;
                if (rem <= 0) {
                    long k = ce.getKey();
                    cit.remove();
                    int cx = keyX(k), cy = keyY(k), cz = keyZ(k);
                    if (getBlock(cx, cy, cz) == Block.COMPOSTER && getMeta(cx, cy, cz) == 7) {
                        setBlock(cx, cy, cz, Block.COMPOSTER, 8, true);
                        Audio.composterReady(cx + 0.5, cy + 0.5, cz + 0.5);
                    }
                } else {
                    ce.setValue(rem);
                }
            }
        }

        // Sculk Sensor 40-tick activation decay & cooldown
        if (!sculkSensorTimers.isEmpty()) {
            Iterator<Map.Entry<Long, Integer>> sit = sculkSensorTimers.entrySet().iterator();
            while (sit.hasNext()) {
                Map.Entry<Long, Integer> se = sit.next();
                long k = se.getKey();
                int sx = keyX(k), sy = keyY(k), sz = keyZ(k);
                if (getChunk(sx >> 4, sz >> 4) == null) continue;
                if (!Variants.sensor(getBlock(sx, sy, sz))) {
                    sit.remove();
                    continue;
                }
                int rem = se.getValue() - 1;
                if (rem <= 0) {
                    sit.remove();
                    setBlock(sx, sy, sz, getBlock(sx,sy,sz), getMeta(sx,sy,sz)&~1, true);
                    Audio.playGroup3D("block/sculk_sensor/sculk_clicking_stop", 0.65f, 0.92f, 1.08f, Audio.CAT_BLOCK, sx + 0.5, sy + 0.5, sz + 0.5, 16f);
                } else {
                    se.setValue(rem);
                }
            }
        }

        // Random ticks (saplings, grass spread) respecting simulationDistance & randomTickSpeed
        if ((totalTicks & 3) == 0 && !chunks.isEmpty() && gameRules.randomTickSpeed > 0) {
            int pcx = (int) Math.floor(player.x) >> 4, pcz = (int) Math.floor(player.z) >> 4;
            int simR = Math.max(2, Math.min(Settings.simulationDistance, Settings.renderDistance));
            int count = Math.min(48, gameRules.randomTickSpeed * 2);
            for (int t = 0; t < count; t++) {
                int cx = pcx + rand.nextInt(simR * 2 + 1) - simR;
                int cz = pcz + rand.nextInt(simR * 2 + 1) - simR;
                Chunk c = getChunk(cx, cz);
                if (c == null) continue;
                int minRy = Math.max(Chunk.MIN_Y + 1, c.minY);
                int lx = rand.nextInt(16), ly = minRy + rand.nextInt(Math.max(1, c.maxY - minRy + 1)), lz = rand.nextInt(16);
                int id = c.get(lx, ly, lz);
                int wx = (cx << 4) + lx, wz = (cz << 4) + lz;
                if (id == Block.OAK_SAPLING && rand.nextInt(8) == 0 && getLight(wx, ly, wz) >= 9) {
                    WorldGen.growTreeInWorld(this, wx, ly, wz, rand);
                } else if (id == Block.FIRE && isOpenToRain(wx, ly, wz)) {
                    setBlock(wx, ly, wz, Block.AIR, 0, true);
                } else if (id == Block.FARMLAND && isOpenToRain(wx, ly + 1, wz) && c.getMeta(lx, ly, lz) < 7) {
                    setBlock(wx, ly, wz, Block.FARMLAND, 7, false);
                } else if (id == Block.DIRT) {
                    trySpreadGrassToDirt(wx, ly, wz);
                }
                int sy = c.topY(lx, lz);
                int topId = c.get(lx, sy, lz);
                if (topId == Block.DIRT) {
                    trySpreadGrassToDirt(wx, sy, wz);
                } else if (sy > Chunk.MIN_Y + 1 && !Block.opaque[topId] && c.get(lx, sy - 1, lz) == Block.DIRT) {
                    trySpreadGrassToDirt(wx, sy - 1, wz);
                }
            }
        }
        if ((totalTicks & 7) == 0 && !hopperBlocks.isEmpty()) tickHoppers(entities);
    }

    boolean trySpreadGrassToDirt(int wx, int wy, int wz) {
        if (wy <= Chunk.MIN_Y || wy >= Chunk.MAX_Y - 1 || getBlock(wx, wy, wz) != Block.DIRT) return false;
        int above = getBlock(wx, wy + 1, wz);
        if (Block.opaque[above] || Block.isLiquid(above) || getLight(wx, wy + 1, wz) < 9) return false;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    int nb = getBlock(wx + dx, wy + dy, wz + dz);
                    if (nb == Block.GRASS || nb == Block.SNOWY_GRASS) {
                        setBlock(wx, wy, wz, Block.GRASS, 0, true);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void tickLiquidAt(int x, int y, int z, Entities entities) {
        int id = getBlock(x, y, z);
        if (!Block.isLiquid(id)) return;
        int m = getMeta(x, y, z);
        int step = (id == Block.LAVA && dimension != 1) ? 2 : 1;
        int maxDist = (id == Block.WATER || dimension == 1) ? 7 : 6;

        // Water + Lava interaction -> Obsidian / Cobblestone with steam fizz sound!
        int other = (id == Block.WATER) ? Block.LAVA : Block.WATER;
        for (int f = 0; f < 6; f++) {
            int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
            int nbId = getBlock(nx, ny, nz);
            if (nbId == other || (id == Block.LAVA && Block.isWaterlogged(nbId))) {
                if (id == Block.LAVA) {
                    if (f == 0) {
                        // Falling lava onto water turns the water below into Stone!
                        setBlock(nx, ny, nz, Block.STONE, 0, true);
                        Audio.fizz(nx + 0.5, ny + 0.5, nz + 0.5);
                        if (entities != null) entities.spawnStyledParticles(ParticleArt.P_SMOKE, nx + 0.5, ny + 0.8, nz + 0.5, 0xFFBBBBBB, 6, 0.14f, false);
                    } else {
                        setBlock(x, y, z, m == 0 ? Block.OBSIDIAN : Block.COBBLESTONE, 0, true);
                        Audio.fizz(x + 0.5, y + 0.5, z + 0.5);
                        if (entities != null) entities.spawnStyledParticles(ParticleArt.P_SMOKE, x + 0.5, y + 0.8, z + 0.5, 0xFFBBBBBB, 6, 0.14f, false);
                        return;
                    }
                } else {
                    int lm = getMeta(nx, ny, nz);
                    setBlock(nx, ny, nz, lm == 0 ? Block.OBSIDIAN : Block.COBBLESTONE, 0, true);
                    Audio.fizz(nx + 0.5, ny + 0.5, nz + 0.5);
                    if (entities != null) entities.spawnStyledParticles(ParticleArt.P_SMOKE, nx + 0.5, ny + 0.8, nz + 0.5, 0xFFBBBBBB, 6, 0.14f, false);
                }
            }
        }

        // Flowing liquid (m > 0) checks whether it is still fed by a real active parent; drains strictly to AIR if not!
        if (m > 0) {
            int bestParent = 99;
            int adjSources = 0;
            int aboveBlk = getBlock(x, y + 1, z);
            boolean sameAbove = (id == Block.WATER) ? Block.hasWater(aboveBlk) : (aboveBlk == id);
            for (int f = 2; f < 6; f++) {
                int nx = x + Chunk.DX[f], nz = z + Chunk.DZ[f];
                int nb = getBlock(nx, y, nz);
                if (nb == id || (id == Block.WATER && Block.isWaterlogged(nb))) {
                    int nm = Block.isWaterlogged(nb) ? 0 : getMeta(nx, y, nz);
                    if (nm == 0) adjSources++;
                    int eff;
                    if (nm >= 8) {
                        int nAbove = getBlock(nx, y + 1, nz);
                        boolean nHasAbove = (id == Block.WATER) ? Block.hasWater(nAbove) : (nAbove == id);
                        eff = (nHasAbove && Block.solid[getBlock(nx, y - 1, nz)]) ? 0 : 99;
                    } else {
                        eff = nm;
                    }
                    if (eff < bestParent) bestParent = eff;
                }
            }
            // Infinite water source rule: 2+ horizontal water sources over solid/water source
            int belowId = getBlock(x, y - 1, z);
            if (id == Block.WATER && adjSources >= 2 && (Block.solid[belowId] || Block.isWaterlogged(belowId) || (belowId == Block.WATER && getMeta(x, y - 1, z) == 0))) {
                setBlock(x, y, z, Block.WATER, 0, false);
                m = 0;
            } else if (sameAbove) {
                if (m != 8) { setBlock(x, y, z, id, 8, false); m = 8; }
            } else {
                int expected = (bestParent < 99) ? (bestParent + step) : 99;
                if (expected > maxDist) {
                    if (m >= 8 || m >= maxDist) {
                        setBlock(x, y, z, Block.AIR, 0, false);
                        return;
                    } else {
                        setBlock(x, y, z, id, m + step, false);
                        return;
                    }
                } else if (expected > m || m >= 8) {
                    setBlock(x, y, z, id, expected, false);
                    return;
                } else if (expected < m) {
                    setBlock(x, y, z, id, expected, false);
                    m = expected;
                }
            }
        }

        // 1. Flow straight down into air / replaceable non-liquid blocks
        if (y > Chunk.MIN_Y + 1) {
            int below = getBlock(x, y - 1, z);
            if (canLiquidEnter(below)) {
                breakPlantForLiquid(x, y - 1, z, below, entities);
                setBlock(x, y - 1, z, id, 8, false);
                if (m != 0) return;
            }
        }

        // 2. Spread horizontally using Minecraft's shortest-path drop-off rule
        int below = getBlock(x, y - 1, z);
        boolean supportedBelow = Block.solid[below] || (below == id && m == 0);
        boolean canSpread = (m == 0 && !canLiquidEnter(below)) || (m >= 8 && Block.solid[below]) || (m > 0 && m < 8 && supportedBelow);
        int nextLevel = (m == 0 || m >= 8) ? step : (m + step);
        if (canSpread && nextLevel <= maxDist) {
            int[] dropCost = new int[6];
            int minCost = 5;
            for (int f = 2; f < 6; f++) {
                int nx = x + Chunk.DX[f], nz = z + Chunk.DZ[f];
                int nb = getBlock(nx, y, nz);
                if (!canLiquidEnter(nb) && nb != id) { dropCost[f] = 99; continue; }
                int c = findDropCost(nx, y, nz, f, 1);
                dropCost[f] = c;
                if (c < minCost) minCost = c;
            }
            for (int f = 2; f < 6; f++) {
                if (dropCost[f] > minCost) continue; // Only flow toward nearest slope/drop-off!
                int nx = x + Chunk.DX[f], nz = z + Chunk.DZ[f];
                int nb = getBlock(nx, y, nz);
                if (canLiquidEnter(nb)) {
                    breakPlantForLiquid(nx, y, nz, nb, entities);
                    setBlock(nx, y, nz, id, nextLevel, false);
                } else if (nb == id) {
                    int nm = getMeta(nx, y, nz);
                    if (nm > nextLevel && nm < 8) setBlock(nx, y, nz, id, nextLevel, false);
                }
            }
        }
    }

    /** Minecraft shortest-path search (max 4 blocks) to nearest ledge/drop-off so water flows neatly downhill. */
    private int findDropCost(int x, int y, int z, int cameFromFace, int depth) {
        if (y > Chunk.MIN_Y + 1 && canLiquidEnter(getBlock(x, y - 1, z))) return depth;
        if (depth >= 4) return 5;
        int best = 5;
        int opp = (cameFromFace == 2) ? 3 : (cameFromFace == 3) ? 2 : (cameFromFace == 4) ? 5 : 4;
        for (int f = 2; f < 6; f++) {
            if (f == opp) continue;
            int nx = x + Chunk.DX[f], nz = z + Chunk.DZ[f];
            if (canLiquidEnter(getBlock(nx, y, nz))) {
                int c = findDropCost(nx, y, nz, f, depth + 1);
                if (c < best) best = c;
            }
        }
        return best;
    }

    private static boolean canLiquidEnter(int id) {
        if (Block.isWaterlogged(id)) return false;
        return id == Block.AIR || (Block.replaceable[id] && !Block.isLiquid(id)) || Block.render[id] == Block.R_CROSS
                || id == Block.TORCH || id == Block.REDSTONE_WIRE || id == Block.REPEATER || id == Block.REPEATER_ON
                || id == Block.COMPARATOR || id == Block.COMPARATOR_ON || id == Block.LEVER
                || Variants.type(id) == Block.STONE_BUTTON || Variants.type(id) == Block.OAK_BUTTON || id == Block.RAIL
                || id == Block.COBWEB || id == Block.REDSTONE_TORCH || id == Block.REDSTONE_TORCH_OFF;
    }

    public void activateSculkSensor(int x, int y, int z, Entities entities) {
        int sensor=getBlock(x,y,z);
        if (!Variants.sensor(sensor)) return;
        long bk = blockKey(x, y, z);
        if (sculkSensorTimers.getOrDefault(bk, 0) > 10) return;
        sculkSensorTimers.put(bk, sensor==Variants.SENSOR?20:40);
        setBlock(x, y, z, sensor, getMeta(x,y,z)|1, true);
        Audio.playGroup3D("block/sculk_sensor/sculk_clicking", 0.72f, 0.92f, 1.08f, Audio.CAT_BLOCK, x + 0.5, y + 0.5, z + 0.5, 16f);
        if (entities != null) {
            entities.spawnStyledParticles(ParticleArt.P_GLOW, x + 0.5, y + 0.7, z + 0.5, 0xFF28E0E0, 4, 0.10f, true);
        }
    }

    private boolean isWoolBlock(int id) {
        return id == Block.WOOL || id == Block.CYAN_WOOL
                || (id >= Block.ORANGE_WOOL && id < Block.WHITE_CARPET)
                || Block.isCarpet(id);
    }

    private boolean isDampenedByWool(double vx, double vy, double vz, double sx, double sy, double sz) {
        double dx = sx - vx, dy = sy - vy, dz = sz - vz;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int steps = Math.max(1, (int) Math.ceil(dist * 2.0));
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            int bx = (int) Math.floor(vx + dx * t);
            int by = (int) Math.floor(vy + dy * t);
            int bz = (int) Math.floor(vz + dz * t);
            if (isWoolBlock(getBlock(bx, by, bz))) return true;
        }
        return false;
    }

    public void triggerNearbySculkSensors(double vx, double vy, double vz, Entities entities) {
        triggerNearbySculkSensors(vx,vy,vz,entities,1);
    }
    void triggerNearbySculkSensors(double vx, double vy, double vz, Entities entities,int frequency) {
        if (isWoolBlock(getBlock((int) Math.floor(vx), (int) Math.floor(vy), (int) Math.floor(vz)))
                || isWoolBlock(getBlock((int) Math.floor(vx), (int) Math.floor(vy - 0.5), (int) Math.floor(vz)))) {
            return;
        }
        int cx0 = ((int) Math.floor(vx - 16.0)) >> 4, cx1 = ((int) Math.floor(vx + 16.0)) >> 4;
        int cz0 = ((int) Math.floor(vz - 16.0)) >> 4, cz1 = ((int) Math.floor(vz + 16.0)) >> 4;
        for (int cz = cz0; cz <= cz1; cz++) {
            for (int cx = cx0; cx <= cx1; cx++) {
                Chunk c = getChunk(cx, cz);
                if (c == null) continue;
                int[] locs = c.sculkSensorPositions;
                if (locs == null || locs.length == 0) continue;
                for (int loc : locs) {
                    if (!Variants.sensor(c.blocks[loc] & 0xFFFF)) continue;
                    int wx = (c.cx << 4) + (loc & 15);
                    int wy = (loc >> 8) + Chunk.MIN_Y;
                    int wz = (c.cz << 4) + ((loc >> 4) & 15);
                    double dx = (wx + 0.5) - vx, dy = (wy + 0.5) - vy, dz = (wz + 0.5) - vz;
                    boolean calibrated=getBlock(wx,wy,wz)==Variants.SENSOR;
                    if(calibrated){
                        int face=2+((getMeta(wx,wy,wz)>>1)&3);
                        int ix=wx+Chunk.DX[face],iz=wz+Chunk.DZ[face];
                        int input=redstone.sensorInput(this,ix,wy,iz);
                        if(input!=0 && input!=frequency)continue;
                    }
                    if (dx * dx + dy * dy + dz * dz <= (calibrated?256.0:64.0) && !isDampenedByWool(vx, vy, vz, wx + 0.5, wy + 0.5, wz + 0.5)) {
                        activateSculkSensor(wx, wy, wz, entities);
                    }
                }
            }
        }
    }

    private boolean hasRailAtCol(int x, int y, int z) {
        return Block.isRail(getBlock(x, y, z)) || Block.isRail(getBlock(x, y + 1, z)) || Block.isRail(getBlock(x, y - 1, z));
    }

    /** Computes vanilla 10-shape rail meta (0..1 flat, 2..5 ascending E/W/N/S, 6..9 curved SE/SW/NW/NE), preserving power bit 8. */
    public void updateRailShape(int x, int y, int z, boolean propagate) {
        int id = getBlock(x, y, z);
        if (!Block.isRail(id)) return;
        boolean upBlocked = Block.solid[getBlock(x, y + 1, z)];
        boolean upE = !upBlocked && Block.isRail(getBlock(x + 1, y + 1, z));
        boolean upW = !upBlocked && Block.isRail(getBlock(x - 1, y + 1, z));
        boolean upN = !upBlocked && Block.isRail(getBlock(x, y + 1, z - 1));
        boolean upS = !upBlocked && Block.isRail(getBlock(x, y + 1, z + 1));

        boolean connN = hasRailAtCol(x, y, z - 1);
        boolean connS = hasRailAtCol(x, y, z + 1);
        boolean connW = hasRailAtCol(x - 1, y, z);
        boolean connE = hasRailAtCol(x + 1, y, z);

        int curMeta = getMeta(x, y, z);
        int powerBit = (id != Block.RAIL) ? (curMeta & 8) : 0;
        int shape;
        if (upE) shape = 2;
        else if (upW) shape = 3;
        else if (upN) shape = 4;
        else if (upS) shape = 5;
        else if (id == Block.RAIL && connS && connE && !connN && !connW) shape = 6;
        else if (id == Block.RAIL && connS && connW && !connN && !connE) shape = 7;
        else if (id == Block.RAIL && connN && connW && !connS && !connE) shape = 8;
        else if (id == Block.RAIL && connN && connE && !connS && !connW) shape = 9;
        else if ((connW || connE) && !(connN && connS)) shape = 1;
        else if (connN || connS) shape = 0;
        else shape = curMeta & 1;

        int newMeta = shape | powerBit;
        if (newMeta != curMeta) {
            setBlock(x, y, z, id, newMeta, true);
        }
        if (propagate) {
            int[][] card = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
            for (int[] d : card) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (Block.isRail(getBlock(x + d[0], y + dy, z + d[1]))) {
                        updateRailShape(x + d[0], y + dy, z + d[1], false);
                    }
                }
            }
        }
    }

    private void breakPlantForLiquid(int x, int y, int z, int id, Entities entities) {
        if (id == Block.AIR || id == Block.SHORT_GRASS || id == Block.DEAD_BUSH) return;
        int dropId = id;
        if (id == Block.REDSTONE_WIRE) dropId = Item.REDSTONE;
        else if (id == Block.REDSTONE_TORCH_OFF) dropId = Block.REDSTONE_TORCH;
        else if (id == Block.REPEATER_ON) dropId = Block.REPEATER;
        else if (id == Block.COMPARATOR_ON) dropId = Block.COMPARATOR;
        else if (id == Block.COBWEB) dropId = Item.STRING;
        if (dropId > 0 && dropId < Item.MAX && Item.exists[dropId]) {
            entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(dropId, 1));
        }
    }

    void igniteAdjacentTnt(int x, int y, int z) {
        for (int f = 0; f < 6; f++) {
            int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
            if (getBlock(nx, ny, nz) == Block.TNT) {
                setBlock(nx, ny, nz, Block.AIR, 0, true);
                if (currentEntities != null) {
                    currentEntities.spawnPrimedTnt(nx + 0.5, ny, nz + 0.5, 25 + rand.nextInt(30));
                }
                Audio.ignite(nx + 0.5, ny + 0.5, nz + 0.5);
            }
        }
    }

    /** Fire lifetime, infinite Netherrack/Soul Sand flames, and flammable wood/leaves/wool burning & spreading! */
    private void tickFireAt(int x, int y, int z) {
        if (getBlock(x, y, z) != Block.FIRE) return;
        int below = getBlock(x, y - 1, z);
        boolean infinite = (below == Block.NETHERRACK || below == Block.SOUL_SAND);
        // Extinguish immediately if next to water
        for (int f = 0; f < 6; f++) {
            if (getBlock(x + Chunk.DX[f], y + Chunk.DY[f], z + Chunk.DZ[f]) == Block.WATER) {
                setBlock(x, y, z, Block.AIR, 0, false);
                return;
            }
        }
        igniteAdjacentTnt(x, y, z);
        boolean adjFlammable = false;
        for (int f = 0; f < 6; f++) {
            if (Block.isFlammable(getBlock(x + Chunk.DX[f], y + Chunk.DY[f], z + Chunk.DZ[f]))) {
                adjFlammable = true;
                break;
            }
        }
        if (!Block.solid[below] && !adjFlammable) {
            setBlock(x, y, z, Block.AIR, 0, false);
            return;
        }
        if (!infinite && isOpenToRain(x, y, z)) {
            setBlock(x, y, z, Block.AIR, 0, false);
            return;
        }
        if (infinite) return; // Burns forever on Netherrack & Soul Sand!

        int age = getMeta(x, y, z) + 1;
        // Burn & consume adjacent flammable blocks (logs, planks, leaves, wool, grass, wood furniture)
        if (adjFlammable) {
            for (int f = 0; f < 6; f++) {
                int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
                int nb = getBlock(nx, ny, nz);
                if (nb == Block.TNT) continue;
                int chance = (Block.isLeaves(nb) || nb == Block.SHORT_GRASS || nb == Block.TALL_GRASS || nb == Block.FERN) ? 2 : 4;
                if (Block.isFlammable(nb) && rand.nextInt(chance) == 0) {
                    setBlock(nx, ny, nz, rand.nextInt(3) != 0 ? Block.FIRE : Block.AIR, 0, false);
                }
            }
            // Spread to nearby air or flammable vegetation near flammable blocks (up to +4 upward!)
            for (int tries = 0; tries < 4 && fireScheduled.size() < 512; tries++) {
                int ox = rand.nextInt(3) - 1, oy = rand.nextInt(6) - 1, oz = rand.nextInt(3) - 1;
                if (ox == 0 && oy == 0 && oz == 0) continue;
                int tx = x + ox, ty = y + oy, tz = z + oz;
                if (ty <= Chunk.MIN_Y + 1 || ty >= Chunk.MAX_Y - 2) continue;
                int tb = getBlock(tx, ty, tz);
                if (tb == Block.AIR || tb == Block.SHORT_GRASS || tb == Block.TALL_GRASS || tb == Block.FERN || tb == Block.DEAD_BUSH) {
                    boolean canCatch = (tb != Block.AIR);
                    if (!canCatch) {
                        for (int f = 0; f < 6; f++) {
                            if (Block.isFlammable(getBlock(tx + Chunk.DX[f], ty + Chunk.DY[f], tz + Chunk.DZ[f]))) {
                                canCatch = true;
                                break;
                            }
                        }
                    }
                    if (canCatch) {
                        setBlock(tx, ty, tz, Block.FIRE, 0, false);
                    }
                }
            }
        }

        // Burn out cleanly unless constantly fed by adjacent flammables
        int maxAge = adjFlammable ? 14 : (2 + rand.nextInt(6));
        if (age >= maxAge) {
            setBlock(x, y, z, Block.AIR, 0, false);
        } else {
            Chunk c = getChunk(x >> 4, z >> 4);
            if (c != null) c.setMeta(x & 15, y, z & 15, age);
            scheduleUpdate(x, y, z);
        }
    }

    public boolean isIronBarConn(int id) {
        return id == Block.IRON_BARS || Block.isPane(id) || Block.isFullCube(id) || Block.isGlassLike(id);
    }
    public boolean isPaneConn(int id) {
        return Block.isPane(id) || id == Block.IRON_BARS || Block.isFullCube(id) || Block.isGlassLike(id);
    }
    public boolean isFenceConn(int id) {
        return Variants.type(id) == Block.OAK_FENCE || id == Block.NETHER_BRICK_FENCE || Variants.type(id) == Block.OAK_FENCE_GATE || Block.isFullCube(id);
    }
    public boolean isWallConn(int id) {
        return Block.isWall(id) || Variants.type(id) == Block.OAK_FENCE_GATE || Block.isFullCube(id);
    }

    public int computeScaffoldingMeta(int x, int y, int z) {
        int below = getBlock(x, y - 1, z);
        if (below == Block.SCAFFOLDING) {
            if ((getMeta(x, y - 1, z) & 7) == 0) return 0;
        } else if (Block.solid[below]) {
            return 0;
        }
        int best = 7;
        for (int[] d : CARDINAL_2D) {
            if (getBlock(x + d[0], y, z + d[1]) == Block.SCAFFOLDING) {
                int nd = getMeta(x + d[0], y, z + d[1]) & 7;
                if (nd < 6 && nd + 1 < best) best = nd + 1;
            }
        }
        return best;
    }

    public float[][] blockBoxes(int x, int y, int z) {
        int id = getBlock(x, y, z);
        if(id==Block.POINTED_DRIPSTONE)
            return Dripstone.boxes(getChunk(x>>4,z>>4),x&15,y,z&15,getMeta(x,y,z));
        int m = getMeta(x, y, z);
        if (id == Block.IRON_BARS || Block.isPane(id) || Variants.type(id) == Block.OAK_FENCE || id == Block.NETHER_BRICK_FENCE) {
            boolean thin = (id == Block.IRON_BARS || Block.isPane(id));
            float mn = thin ? (7f / 16f) : (6f / 16f), mx = 1f - mn;
            boolean cN = thin ? (id == Block.IRON_BARS ? isIronBarConn(getBlock(x, y, z - 1)) : isPaneConn(getBlock(x, y, z - 1))) : isFenceConn(getBlock(x, y, z - 1));
            boolean cS = thin ? (id == Block.IRON_BARS ? isIronBarConn(getBlock(x, y, z + 1)) : isPaneConn(getBlock(x, y, z + 1))) : isFenceConn(getBlock(x, y, z + 1));
            boolean cW = thin ? (id == Block.IRON_BARS ? isIronBarConn(getBlock(x - 1, y, z)) : isPaneConn(getBlock(x - 1, y, z))) : isFenceConn(getBlock(x - 1, y, z));
            boolean cE = thin ? (id == Block.IRON_BARS ? isIronBarConn(getBlock(x + 1, y, z)) : isPaneConn(getBlock(x + 1, y, z))) : isFenceConn(getBlock(x + 1, y, z));
            int n = 1 + (cN ? 1 : 0) + (cS ? 1 : 0) + (cW ? 1 : 0) + (cE ? 1 : 0);
            float[][] out = new float[n][];
            int idx = 0;
            out[idx++] = new float[]{mn, 0f, mn, mx, 1f, mx};
            if (cN) out[idx++] = new float[]{mn, 0f, 0f, mx, 1f, mn};
            if (cS) out[idx++] = new float[]{mn, 0f, mx, mx, 1f, 1f};
            if (cW) out[idx++] = new float[]{0f, 0f, mn, mn, 1f, mx};
            if (cE) out[idx++] = new float[]{mx, 0f, mn, 1f, 1f, mx};
            return out;
        }
        if (Block.isWall(id)) {
            float p = 1f / 16f;
            boolean cN = isWallConn(getBlock(x, y, z - 1));
            boolean cS = isWallConn(getBlock(x, y, z + 1));
            boolean cW = isWallConn(getBlock(x - 1, y, z));
            boolean cE = isWallConn(getBlock(x + 1, y, z));
            int n = 1 + (cN ? 1 : 0) + (cS ? 1 : 0) + (cW ? 1 : 0) + (cE ? 1 : 0);
            float[][] out = new float[n][];
            int idx = 0;
            out[idx++] = new float[]{4 * p, 0f, 4 * p, 12 * p, 1f, 12 * p};
            if (cN) out[idx++] = new float[]{5 * p, 0f, 0f, 11 * p, 14 * p, 4 * p};
            if (cS) out[idx++] = new float[]{5 * p, 0f, 12 * p, 11 * p, 14 * p, 1f};
            if (cW) out[idx++] = new float[]{0f, 0f, 5 * p, 4 * p, 14 * p, 11 * p};
            if (cE) out[idx++] = new float[]{12 * p, 0f, 5 * p, 1f, 14 * p, 11 * p};
            return out;
        }
        return Block.boxes(id, m);
    }

    public float[] blockBounds(int x, int y, int z) {
        float[][] bs = blockBoxes(x, y, z);
        if (bs.length == 1) return bs[0];
        float x0 = bs[0][0], y0 = bs[0][1], z0 = bs[0][2], x1 = bs[0][3], y1 = bs[0][4], z1 = bs[0][5];
        for (int i = 1; i < bs.length; i++) {
            float[] b = bs[i];
            if (b[0] < x0) x0 = b[0];
            if (b[1] < y0) y0 = b[1];
            if (b[2] < z0) z0 = b[2];
            if (b[3] > x1) x1 = b[3];
            if (b[4] > y1) y1 = b[4];
            if (b[5] > z1) z1 = b[5];
        }
        return new float[]{x0, y0, z0, x1, y1, z1};
    }

    public float[] blockCollisionBounds(int x, int y, int z) {
        int id = getBlock(x, y, z);
        int m = getMeta(x, y, z);
        if (Variants.type(id) == Block.OAK_FENCE_GATE) {
            if ((m & 4) != 0) return null;
            float[] b = Block.bounds(id, m);
            return new float[]{b[0], b[1], b[2], b[3], 1.5f, b[5]};
        }
        float[] b = blockBounds(x, y, z);
        if (Variants.type(id) == Block.OAK_FENCE || id == Block.NETHER_BRICK_FENCE || Block.isWall(id)) {
            return new float[]{b[0], b[1], b[2], b[3], 1.5f, b[5]};
        }
        return b;
    }

    private RayHit rayTestBox(int x, int y, int z, int id, int m, float[] b,
                              double ox, double oy, double oz, double dx, double dy, double dz, double maxDist) {
        double tmin = 0.0, tmax = maxDist;
        int hnx = 0, hny = 0, hnz = 0;
        double x0 = x + b[0], x1 = x + b[3];
        double y0 = y + b[1], y1 = y + b[4];
        double z0 = z + b[2], z1 = z + b[5];
        if (Math.abs(dx) < 1e-12) { if (ox < x0 || ox > x1) return null; }
        else {
            double t1 = (x0 - ox) / dx, t2 = (x1 - ox) / dx;
            int s = -1; if (t1 > t2) { double tmp = t1; t1 = t2; t2 = tmp; s = 1; }
            if (t1 > tmin) { tmin = t1; hnx = s; hny = 0; hnz = 0; }
            if (t2 < tmax) tmax = t2;
            if (tmin > tmax) return null;
        }
        if (Math.abs(dy) < 1e-12) { if (oy < y0 || oy > y1) return null; }
        else {
            double t1 = (y0 - oy) / dy, t2 = (y1 - oy) / dy;
            int s = -1; if (t1 > t2) { double tmp = t1; t1 = t2; t2 = tmp; s = 1; }
            if (t1 > tmin) { tmin = t1; hnx = 0; hny = s; hnz = 0; }
            if (t2 < tmax) tmax = t2;
            if (tmin > tmax) return null;
        }
        if (Math.abs(dz) < 1e-12) { if (oz < z0 || oz > z1) return null; }
        else {
            double t1 = (z0 - oz) / dz, t2 = (z1 - oz) / dz;
            int s = -1; if (t1 > t2) { double tmp = t1; t1 = t2; t2 = tmp; s = 1; }
            if (t1 > tmin) { tmin = t1; hnx = 0; hny = 0; hnz = s; }
            if (t2 < tmax) tmax = t2;
            if (tmin > tmax) return null;
        }
        if (tmin >= 0 && tmin <= maxDist) {
            RayHit h = new RayHit();
            h.x = x; h.y = y; h.z = z; h.nx = hnx; h.ny = hny; h.nz = hnz; h.block = id; h.meta = m; h.dist = tmin;
            return h;
        }
        return null;
    }

    // ---------------------------------------------------------------- DDA Raycast (exact AABB / multi-box for non-cubes & fire pass-through!)
    public RayHit raycast(double ox, double oy, double oz, double dx, double dy, double dz, double maxDist, boolean hitLiquids) {
        return raycast(ox, oy, oz, dx, dy, dz, maxDist, hitLiquids, false);
    }

    public RayHit raycast(double ox, double oy, double oz, double dx, double dy, double dz, double maxDist, boolean hitLiquids, boolean solidOnly) {
        int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = (int) Math.floor(oz);
        int stepX = dx > 0 ? 1 : -1, stepY = dy > 0 ? 1 : -1, stepZ = dz > 0 ? 1 : -1;
        double tDeltaX = dx == 0 ? 1e30 : Math.abs(1.0 / dx);
        double tDeltaY = dy == 0 ? 1e30 : Math.abs(1.0 / dy);
        double tDeltaZ = dz == 0 ? 1e30 : Math.abs(1.0 / dz);
        double tMaxX = dx == 0 ? 1e30 : ((dx > 0 ? (x + 1 - ox) : (ox - x)) * tDeltaX);
        double tMaxY = dy == 0 ? 1e30 : ((dy > 0 ? (y + 1 - oy) : (oy - y)) * tDeltaY);
        double tMaxZ = dz == 0 ? 1e30 : ((dz > 0 ? (z + 1 - oz) : (oz - z)) * tDeltaZ);

        int nx = 0, ny = 0, nz = 0;
        double dist = 0;
        while (dist <= maxDist) {
            int id = getBlock(x, y, z);
            if (id != Block.AIR && id != Block.FIRE && (hitLiquids || !Block.isLiquid(id)) && (!solidOnly || Block.solid[id])) {
                int m = getMeta(x, y, z);
                float[][] boxes = blockBoxes(x, y, z);
                if (boxes.length == 1) {
                    float[] b = boxes[0];
                    boolean fullCube = (b[0] <= 0.001f && b[1] <= 0.001f && b[2] <= 0.001f
                            && b[3] >= 0.999f && b[4] >= 0.999f && b[5] >= 0.999f);
                    if (fullCube) {
                        RayHit h = new RayHit();
                        h.x = x; h.y = y; h.z = z; h.nx = nx; h.ny = ny; h.nz = nz; h.block = id; h.meta = m; h.dist = dist;
                        return h;
                    }
                    RayHit r = rayTestBox(x, y, z, id, m, b, ox, oy, oz, dx, dy, dz, maxDist);
                    if (r != null) return r;
                } else {
                    RayHit best = null;
                    for (float[] b : boxes) {
                        RayHit r = rayTestBox(x, y, z, id, m, b, ox, oy, oz, dx, dy, dz, maxDist);
                        if (r != null && (best == null || r.dist < best.dist)) best = r;
                    }
                    if (best != null) return best;
                }
            }
            if (tMaxX < tMaxY && tMaxX < tMaxZ) { dist = tMaxX; tMaxX += tDeltaX; x += stepX; nx = -stepX; ny = 0; nz = 0; }
            else if (tMaxY < tMaxZ) { dist = tMaxY; tMaxY += tDeltaY; y += stepY; nx = 0; ny = -stepY; nz = 0; }
            else { dist = tMaxZ; tMaxZ += tDeltaZ; z += stepZ; nx = 0; ny = 0; nz = -stepZ; }
        }
        return null;
    }

    public static int furnaceTypeFor(int blockId) {
        if (blockId == Block.FURNACE || blockId == Block.LIT_FURNACE) return 0;
        if (blockId == Block.BLAST_FURNACE || blockId == Block.LIT_BLAST_FURNACE) return 1;
        if (blockId == Block.SMOKER || blockId == Block.LIT_SMOKER) return 2;
        return -1;
    }

    public FurnaceData getOrCreateFurnace(int x, int y, int z) {
        int ft = furnaceTypeFor(getBlock(x, y, z));
        FurnaceData fd = furnaces.computeIfAbsent(blockKey(x, y, z), k -> new FurnaceData());
        if (ft >= 0) fd.type = ft;
        return fd;
    }

    public ChestData getOrCreateChest(int x, int y, int z) {
        long bk = blockKey(x, y, z);
        return chests.computeIfAbsent(bk, k -> new ChestData());
    }

    private static boolean insertIntoSlots(Item.Stack[] slots, int limit, Item.Stack one) {
        if (slots == null || Item.empty(one)) return false;
        int n = Math.min(limit, slots.length);
        for (int i = 0; i < n; i++) {
            Item.Stack s = slots[i];
            if (!Item.empty(s) && s.same(one) && s.count < s.max()) {
                s.count++;
                return true;
            }
        }
        for (int i = 0; i < n; i++) {
            if (Item.empty(slots[i])) {
                slots[i] = one.withCount(1);
                return true;
            }
        }
        return false;
    }

    boolean addCompost(int x, int y, int z, int itemId) {
        int level = getMeta(x, y, z) & 15;
        float chance = Player.compostChance(itemId);
        if (getBlock(x, y, z) != Block.COMPOSTER || level >= 7 || chance <= 0) return false;
        if (level == 0 || rand.nextFloat() < chance) {
            setBlock(x, y, z, Block.COMPOSTER, level + 1, true);
            if (level == 6) scheduleComposterReady(x, y, z);
            Audio.composterFillSuccess(x + 0.5, y + 0.5, z + 0.5);
        } else Audio.composterFill(x + 0.5, y + 0.5, z + 0.5);
        return true; // An accepted item is consumed even when the level stays the same.
    }

    private static boolean canAddOne(Item.Stack slot, Item.Stack one) {
        return Item.empty(slot) || (slot.same(one) && slot.count < slot.max());
    }

    // dy is the direction of travel from the sending block.
    boolean insertIntoContainer(int x, int y, int z, Item.Stack one, int dy) {
        if (Item.empty(one)) return false;
        int id = getBlock(x, y, z);
        if (id == Block.CHEST || id == Block.TRAPPED_CHEST) {
            return insertIntoSlots(getOrCreateChest(x, y, z).slots, 27, one);
        }
        if (id == Block.DISPENSER || (id == Block.DROPPER || id == Variants.CRAFTER)) {
            Item.Stack[] grid=getOrCreateChest(x,y,z).slots;
            if(id==Variants.CRAFTER){
                int best=-1;
                for(int i=0;i<9;i++){
                    if(Item.empty(grid[i])){grid[i]=one.withCount(1);return true;}
                    if(grid[i].same(one) && grid[i].count<Item.maxStack[one.id] && (best<0 || grid[i].count<grid[best].count))best=i;
                }
                if(best<0)return false;
                grid[best].count++;return true;
            }
            return insertIntoSlots(grid, 9, one);
        }
        if (id == Block.HOPPER) {
            return insertIntoSlots(getOrCreateChest(x, y, z).slots, 5, one);
        }
        if (id == Block.BARREL) {
            return insertIntoSlots(getOrCreateBarrel(x, y, z).slots, 27, one);
        }
        if (Block.isShulkerBox(id)) {
            if (Block.isShulkerBox(one.id)) return false;
            return insertIntoSlots(getOrCreateShulker(x, y, z).items, 27, one);
        }
        if (id == Block.COMPOSTER) return dy < 0 && addCompost(x, y, z, one.id);
        if (id == Block.BREWING_STAND) {
            BrewingStandData bs = getOrCreateBrewingStand(x, y, z);
            if (dy < 0) {
                if (!Potions.isIngredient(one.id) || !canAddOne(bs.ingredient, one)) return false;
                if (Item.empty(bs.ingredient)) bs.ingredient = one.withCount(1);
                else bs.ingredient.count++;
                return true;
            }
            if (one.id == Item.BLAZE_POWDER && canAddOne(bs.fuelSlot, one)) {
                if (Item.empty(bs.fuelSlot)) bs.fuelSlot = one.withCount(1);
                else bs.fuelSlot.count++;
                return true;
            }
            if (Potions.isDrinkable(one.id) || Potions.isSplash(one.id) || one.id == Item.GLASS_BOTTLE) {
                for (int i = 0; i < 3; i++) {
                    if (Item.empty(bs.bottles[i])) {
                        bs.bottles[i] = one.withCount(1);
                        return true;
                    }
                }
            }
            return false;
        }
        if (furnaceTypeFor(id) >= 0) {
            FurnaceData fd = getOrCreateFurnace(x, y, z);
            if (dy < 0) {
                if (!canAddOne(fd.input, one)) return false;
                if (Item.empty(fd.input)) fd.input = one.withCount(1);
                else fd.input.count++;
                return true;
            }
            if (!Recipes.fuel.containsKey(one.id) || !canAddOne(fd.fuel, one)) return false;
            if (Item.empty(fd.fuel)) fd.fuel = one.withCount(1);
            else fd.fuel.count++;
            return true;
        }
        return false;
    }

    static boolean acceptsTransfers(int id) {
        return id == Block.CHEST || id == Block.TRAPPED_CHEST || id == Block.DISPENSER
                || (id == Block.DROPPER || id == Variants.CRAFTER) || id == Block.HOPPER || id == Block.BARREL
                || Block.isShulkerBox(id) || furnaceTypeFor(id) >= 0
                || id == Block.BREWING_STAND || id == Block.COMPOSTER;
    }

    private boolean pullOneFromContainer(int x, int y, int z, Item.Stack[] dst, int dstLimit) {
        int id = getBlock(x, y, z);
        if (id == Block.COMPOSTER) {
            if (getMeta(x, y, z) != 8 || !insertIntoSlots(dst, dstLimit, new Item.Stack(Item.BONE_MEAL, 1))) return false;
            setBlock(x, y, z, Block.COMPOSTER, 0, true);
            Audio.composterEmpty(x + 0.5, y + 0.5, z + 0.5);
            return true;
        }
        Item.Stack[] src = null;
        int srcLimit = 0;
        if (id == Block.BREWING_STAND) {
            src = getOrCreateBrewingStand(x, y, z).bottles;
            srcLimit = 3;
        }
        if (id == Block.CHEST || id == Block.TRAPPED_CHEST) { src = getOrCreateChest(x, y, z).slots; srcLimit = 27; }
        else if (id == Block.DISPENSER || (id == Block.DROPPER || id == Variants.CRAFTER)) { src = getOrCreateChest(x, y, z).slots; srcLimit = 9; }
        else if (id == Block.HOPPER) { src = getOrCreateChest(x, y, z).slots; srcLimit = 5; }
        else if (id == Block.BARREL) { src = getOrCreateBarrel(x, y, z).slots; srcLimit = 27; }
        else if (Block.isShulkerBox(id)) { src = getOrCreateShulker(x, y, z).items; srcLimit = 27; }
        else if (furnaceTypeFor(id) >= 0) {
            FurnaceData fd = getOrCreateFurnace(x, y, z);
            if (!Item.empty(fd.output) && insertIntoSlots(dst, dstLimit, fd.output.withCount(1))) {
                if (--fd.output.count <= 0) fd.output = null;
                return true;
            }
            if (!Item.empty(fd.fuel) && fd.fuel.id == Item.BUCKET && insertIntoSlots(dst, dstLimit, fd.fuel)) {
                if (--fd.fuel.count <= 0) fd.fuel = null;
                return true;
            }
            return false;
        }
        if (src == null) return false;
        for (int i = 0; i < Math.min(srcLimit, src.length); i++) {
            Item.Stack s = src[i];
            if (!Item.empty(s) && insertIntoSlots(dst, dstLimit, s.withCount(1))) {
                if (--s.count <= 0) src[i] = null;
                return true;
            }
        }
        return false;
    }

    private void tickHoppers(Entities entities) {
        if (hopperBlocks.isEmpty()) return;
        List<Long> snap = new ArrayList<>(hopperBlocks);
        for (int hi = 0; hi < snap.size(); hi++) {
            long bk = snap.get(hi);
            int hx = keyX(bk), hy = keyY(bk), hz = keyZ(bk);
            if (getChunk(hx >> 4, hz >> 4) == null) continue;
            if (getBlock(hx, hy, hz) != Block.HOPPER) {
                hopperBlocks.remove(bk);
                continue;
            }
            if (redstone.isBlockPowered(this, hx, hy, hz)) continue;
            ChestData hd = getOrCreateChest(hx, hy, hz);
            if (acceptsTransfers(getBlock(hx, hy + 1, hz))) {
                pullOneFromContainer(hx, hy + 1, hz, hd.slots, 5);
            } else if (entities != null) {
                for (int i = 0; i < entities.drops.size(); i++) {
                    Entities.Drop d = entities.drops.get(i);
                    if (Item.empty(d.stack)) continue;
                    if (Math.floor(d.x) == hx && Math.floor(d.z) == hz && d.y >= hy + 0.45 && d.y <= hy + 1.55) {
                        int before = d.stack.count;
                        while (d.stack.count > 0 && insertIntoSlots(hd.slots, 5, d.stack)) d.stack.count--;
                        if (before != d.stack.count) {
                            if (d.stack.count == 0) entities.drops.remove(i);
                            break;
                        }
                    }
                }
            }
            int spout = getMeta(hx, hy, hz) & 7;
            int tx = hx + (spout == 4 ? -1 : (spout == 5 ? 1 : 0));
            int tz = hz + (spout == 2 ? -1 : (spout == 3 ? 1 : 0));
            int ty = hy + ((spout >= 2 && spout <= 5) ? 0 : -1);
            for (int i = 0; i < 5; i++) {
                Item.Stack s = hd.slots[i];
                if (!Item.empty(s) && insertIntoContainer(tx, ty, tz, s, ty - hy)) {
                    if (--s.count <= 0) hd.slots[i] = null;
                    break;
                }
            }
        }
    }

    public ShulkerData getOrCreateShulker(int x, int y, int z) {
        return shulkers.computeIfAbsent(blockKey(x, y, z), k -> new ShulkerData());
    }

    public ShulkerData getShulker(int x, int y, int z) {
        return shulkers.get(blockKey(x, y, z));
    }

    public ChestData getOrCreateBarrel(int x, int y, int z) {
        return barrels.computeIfAbsent(blockKey(x, y, z), k -> new ChestData());
    }

    public SignData getOrCreateSign(int x, int y, int z) {
        return signs.computeIfAbsent(blockKey(x, y, z), k -> new SignData());
    }

    public BrewingStandData getOrCreateBrewingStand(int x, int y, int z) {
        return brewingStands.computeIfAbsent(blockKey(x, y, z), k -> new BrewingStandData());
    }

    public LecternData getOrCreateLectern(int x, int y, int z) {
        return lecterns.computeIfAbsent(blockKey(x, y, z), k -> new LecternData());
    }

    public ChiseledBookshelfData getOrCreateChiseledBookshelf(int x, int y, int z) {
        return chiseledBookshelves.computeIfAbsent(blockKey(x, y, z), k -> new ChiseledBookshelfData());
    }

    public void ringBell(int x, int y, int z, int swingDir) {
        BellData bd = bells.computeIfAbsent(blockKey(x, y, z), k -> new BellData());
        bd.ringTicks = 50;
        bd.swingDir = swingDir & 3;
    }

    public void scheduleComposterReady(int x, int y, int z) {
        composterTimers.put(blockKey(x, y, z), 20);
    }

    // ---------------------------------------------------------------- Nether Portal Activation, Collapse & Dimension Transfer
    /**
     * Validates a closed rectangular Obsidian portal frame around (px, py, pz) in either X-Y or Z-Y plane.
     * Interior size: min 2x3, max 21x21; obsidian corners are optional (exact vanilla Minecraft rules!).
     */
    public boolean tryActivatePortal(int px, int py, int pz) {
        int minP = (dimension == 1) ? 1 : (Chunk.MIN_Y + 1);
        int maxP = (dimension == 1) ? (WorldGen.NETHER_HEIGHT - 3) : (Chunk.MAX_Y - 3);
        if (py <= minP || py >= maxP) return false;
        int startB = getBlock(px, py, pz);
        if (startB != Block.AIR && startB != Block.FIRE) return false;
        if (tryActivatePlane(px, py, pz, 0)) return true; // X-Y plane (spans X)
        return tryActivatePlane(px, py, pz, 1);           // Z-Y plane (spans Z)
    }

    private boolean isPortalEmpty(int id) { return id == Block.AIR || id == Block.FIRE; }

    private boolean tryActivatePlane(int px, int py, int pz, int axis) {
        int dx = (axis == 0) ? 1 : 0;
        int dz = (axis == 1) ? 1 : 0;
        int minP = (dimension == 1) ? 1 : (Chunk.MIN_Y + 1);
        int topCap = (dimension == 1) ? (WorldGen.NETHER_HEIGHT - 2) : (Chunk.MAX_Y - 2);

        // 1. Walk straight down to find bottom interior Y sitting directly on Obsidian
        int bottomY = py;
        while (bottomY > minP && isPortalEmpty(getBlock(px, bottomY - 1, pz)) && (py - bottomY) < 22) bottomY--;
        if (getBlock(px, bottomY - 1, pz) != Block.OBSIDIAN) return false;

        // 2. Walk -axis and +axis at bottomY to find interior width (2..21)
        int left = 0;
        while (left < 22 && isPortalEmpty(getBlock(px - dx * (left + 1), bottomY, pz - dz * (left + 1)))) left++;
        int right = 0;
        while (right < 22 && isPortalEmpty(getBlock(px + dx * (right + 1), bottomY, pz + dz * (right + 1)))) right++;
        int width = left + right + 1;
        if (width < 2 || width > 21) return false;

        int sx = px - dx * left;
        int sz = pz - dz * left;
        if (getBlock(sx - dx, bottomY, sz - dz) != Block.OBSIDIAN) return false;
        if (getBlock(sx + dx * width, bottomY, sz + dz * width) != Block.OBSIDIAN) return false;

        // 3. Walk up from bottomY at sx,sz to find interior height (3..21)
        int height = 0;
        while (height < 22 && (bottomY + height) < topCap && isPortalEmpty(getBlock(sx, bottomY + height, sz))) height++;
        if (height < 3 || height > 21) return false;

        // 4. Verify all 4 Obsidian edges (corners NOT required!) + completely empty interior
        for (int u = 0; u < width; u++) {
            int bx = sx + dx * u, bz = sz + dz * u;
            if (getBlock(bx, bottomY - 1, bz) != Block.OBSIDIAN) return false;
            if (getBlock(bx, bottomY + height, bz) != Block.OBSIDIAN) return false;
        }
        for (int v = 0; v < height; v++) {
            int by = bottomY + v;
            if (getBlock(sx - dx, by, sz - dz) != Block.OBSIDIAN) return false;
            if (getBlock(sx + dx * width, by, sz + dz * width) != Block.OBSIDIAN) return false;
            for (int u = 0; u < width; u++) {
                if (!isPortalEmpty(getBlock(sx + dx * u, by, sz + dz * u))) return false;
            }
        }

        // 5. Fill interior with animated Nether Portal blocks!
        for (int v = 0; v < height; v++) {
            for (int u = 0; u < width; u++) {
                setBlock(sx + dx * u, bottomY + v, sz + dz * u, Block.NETHER_PORTAL, axis, true);
            }
        }
        return true;
    }

    /** Flood-fills and instantly shatters all connected Nether Portal blocks when any frame/portal block breaks! */
    private void breakConnectedPortals(int ox, int oy, int oz) {
        breakingPortal = true;
        try {
            ArrayDeque<int[]> q = new ArrayDeque<>();
            HashSet<Long> visited = new HashSet<>();
            for (int f = 0; f < 6; f++) {
                int nx = ox + Chunk.DX[f], ny = oy + Chunk.DY[f], nz = oz + Chunk.DZ[f];
                if (getBlock(nx, ny, nz) == Block.NETHER_PORTAL) {
                    long k = blockKey(nx, ny, nz);
                    if (visited.add(k)) q.add(new int[]{nx, ny, nz});
                }
            }
            while (!q.isEmpty()) {
                int[] p = q.poll();
                int x = p[0], y = p[1], z = p[2];
                if (getBlock(x, y, z) != Block.NETHER_PORTAL) continue;
                setBlock(x, y, z, Block.AIR, 0, true);
                for (int f = 0; f < 6; f++) {
                    int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
                    if (getBlock(nx, ny, nz) == Block.NETHER_PORTAL) {
                        long k = blockKey(nx, ny, nz);
                        if (visited.add(k)) q.add(new int[]{nx, ny, nz});
                    }
                }
            }
        } finally {
            breakingPortal = false;
        }
    }

    /** Activates a 3x3 End Portal inside 12 filled End Portal Frames near (px, py, pz). */
    public boolean tryActivateEndPortal(int px, int py, int pz) {
        for (int cz = pz - 3; cz <= pz + 3; cz++) {
            for (int cx = px - 3; cx <= px + 3; cx++) {
                boolean ok = true;
                for (int i = -1; i <= 1 && ok; i++) {
                    if (getBlock(cx + i, py, cz - 2) != Block.END_PORTAL_FRAME || (getMeta(cx + i, py, cz - 2) & 4) == 0) ok = false;
                    if (getBlock(cx + i, py, cz + 2) != Block.END_PORTAL_FRAME || (getMeta(cx + i, py, cz + 2) & 4) == 0) ok = false;
                    if (getBlock(cx - 2, py, cz + i) != Block.END_PORTAL_FRAME || (getMeta(cx - 2, py, cz + i) & 4) == 0) ok = false;
                    if (getBlock(cx + 2, py, cz + i) != Block.END_PORTAL_FRAME || (getMeta(cx + 2, py, cz + i) & 4) == 0) ok = false;
                }
                if (ok) {
                    for (int oz = -1; oz <= 1; oz++) {
                        for (int ox = -1; ox <= 1; ox++) {
                            setBlock(cx + ox, py, cz + oz, Block.END_PORTAL, 0, true);
                        }
                    }
                    Audio.playFile3D("block/end_portal/endportal.ogg", 1.0f, 0.96f, 1.04f, Audio.CAT_BLOCK, cx + 0.5, py + 0.5, cz + 0.5, 48f);
                    return true;
                }
            }
        }
        return false;
    }

    /** Activates central End Exit Portal at (0, 62, 0) & spawns End Gateway upon defeating the Ender Dragon. */
    public void activateEndExitPortal() {
        dragonDefeated = true;
        for (int cz = -1; cz <= 1; cz++) {
            for (int cx = -1; cx <= 1; cx++) getOrCreateChunk(cx, cz);
        }
        getOrCreateChunk(64 >> 4, 0);
        getOrCreateChunk((64 >> 4) - 1, 0);
        getOrCreateChunk((64 >> 4) + 1, 0);
        int fy = 62;
        for (int oz = -3; oz <= 3; oz++) {
            for (int ox = -3; ox <= 3; ox++) {
                double d = Math.hypot(ox, oz);
                if (ox == 0 && oz == 0) continue;
                if (d < 2.6) setBlock(ox, fy + 1, oz, Block.END_PORTAL, 0, true);
            }
        }
        // Place Dragon Egg cleanly atop the central Bedrock Fountain pillar (y=67)
        setBlock(0, fy + 5, 0, Block.DRAGON_EGG, 0, true);
        // Spawn End Gateway frame at (64, 72, 0) leading to Outer End Islands
        for (int dy = -2; dy <= 2; dy++) {
            for (int d = -1; d <= 1; d++) {
                if (Math.abs(dy) == 2 || (Math.abs(dy) == 1 && d == 0)) setBlock(64 + d, 72 + dy, 0, Block.BEDROCK, 0, true);
            }
        }
        setBlock(64, 72, 0, Block.END_GATEWAY, 0, true);
    }

    /** Switches cleanly between Overworld (0), Nether (1), and The End (2) with optional explicit teleport coords. */
    public void switchDimension(int targetDim, Player player, Entities entities) {
        switchDimension(targetDim, player, entities, null, null, null);
    }

    public void switchDimension(int targetDim, Player player, Entities entities, Double destX, Double destY, Double destZ) {
        if (targetDim == dimension) {
            if (destX != null && destY != null && destZ != null) {
                player.x = player.prevX = destX; player.y = player.prevY = destY; player.z = player.prevZ = destZ;
                if (entities != null && !entities.decors.isEmpty()) {
            for (Entities.DecorEntity de : entities.decors) {
                if (de.itemId == Item.ITEM_FRAME || de.itemId == Item.GLOW_ITEM_FRAME) {
                    entities.updateFrameSignal(this, de, false);
                }
            }
        }
        if (dimension == 2) { grantAdvancement("end_root"); grantAdvancement("enter_the_end"); }
        player.vx = player.vy = player.vz = 0;
            }
            return;
        }

        // 1. Save modified chunks of current dimension & invalidate in-flight worker tasks
        if (saveEnabled) {
            for (Chunk c : chunks.values()) if (c.modified) saveChunk(c, dimension);
        }
        int prevDim = dimension;
        dimEpoch++;
        synchronized (meshQueueLock) {
            Chunk.BuiltMesh bm;
            while ((bm = readyMesh.poll()) != null) bm.free();
        }
        readyGen.clear();
        genPending.clear();
        pendingUpdates.clear();
        fallUpdates.clear();
        fallScheduled.clear();
        liquidUpdates.clear();
        liquidScheduled.clear();
        fireUpdates.clear();
        fireScheduled.clear();
        redstone.clear();
        comparatorPower.clear();
        pendingVillageSpawns.clear();
        populatedVillages.clear();
        spawnerMobs.clear();
        trials.clear();
        pendingStructureMobSpawns.clear();
        populatedStructureMobs.clear();
        dimHoppers.put(prevDim, new HashSet<>(hopperBlocks));
        hopperBlocks.clear();
        if (entities != null) {
            dimDecors.put(prevDim, new ArrayList<>(entities.decors));
            dimBoats.put(prevDim, new ArrayList<>(entities.boats));
        }
        for (Chunk c : chunks.values()) c.delete();
        chunks.clear();
        Arrays.fill(fastCache, null);
        if (entities != null) entities.clear();

        // 2. Determine destination coordinates
        int tx, tz;
        if (destX != null && destZ != null) {
            tx = (int) Math.floor(destX);
            tz = (int) Math.floor(destZ);
        } else if (targetDim == 2) {
            tx = 100; tz = 0;
        } else if (prevDim == 2 && targetDim == 0) {
            tx = (int) Math.floor(spawnX);
            tz = (int) Math.floor(spawnZ);
        } else {
            tx = (targetDim == 1) ? (int) Math.floor(player.x / 8.0) : (int) Math.floor(player.x * 8.0);
            tz = (targetDim == 1) ? (int) Math.floor(player.z / 8.0) : (int) Math.floor(player.z * 8.0);
        }
        if (gameMode!=1 && prevDim==0 && targetDim==1) progress.enterNether(player);
        dimension = targetDim;
        HashSet<Long> targetHoppers = dimHoppers.get(targetDim);
        if (targetHoppers != null) hopperBlocks.addAll(targetHoppers);
        if (entities != null) {
            List<Entities.DecorEntity> td = dimDecors.get(targetDim);
            if (td != null) {
                entities.decors.addAll(td);
            }
            List<Entities.Boat> tb = dimBoats.get(targetDim);
            if (tb != null) entities.boats.addAll(tb);
        }

        if (prevDim == 2 && targetDim == 0 && destX == null) {
            ensureDrySpawn(false);
            tx = (int)Math.floor(spawnX);
            tz = (int)Math.floor(spawnZ);
        }
        // 3. Synchronously generate/load a 5x5 chunk area around destination
        int tcx = tx >> 4, tcz = tz >> 4;
        for (int dz = -2; dz <= 2; dz++)
            for (int dx = -2; dx <= 2; dx++)
                getOrCreateChunk(tcx + dx, tcz + dz);

        if (entities != null && targetDim != 2) entities.endCrystals.clear();
        if (destX != null && destY != null && destZ != null) {
            if (targetDim == 2) ensureEndArenaPopulated(entities);
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++)
                    rebuildSync(getChunk(tcx + dx, tcz + dz));
            player.x = player.prevX = destX;
            player.y = player.prevY = destY;
            player.z = player.prevZ = destZ;
        } else if (targetDim == 2) {
            ensureEndArenaPopulated(entities);
            for (int ox = 98; ox <= 102; ox++) {
                for (int oz = -2; oz <= 2; oz++) {
                    setBlock(ox, 48, oz, Block.OBSIDIAN, 0, false);
                    for (int oy = 49; oy <= 52; oy++) setBlock(ox, oy, oz, Block.AIR, 0, false);
                }
            }
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++)
                    rebuildSync(getChunk(tcx + dx, tcz + dz));
            player.x = player.prevX = 100.5;
            player.y = player.prevY = 49.05;
            player.z = player.prevZ = 0.5;
        } else if (prevDim == 2 && targetDim == 0) {
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++)
                    rebuildSync(getChunk(tcx + dx, tcz + dz));
            player.x = player.prevX = spawnX;
            player.y = player.prevY = spawnY;
            player.z = player.prevZ = spawnZ;
        } else {
            int[] dest = findExistingPortal(tx, tz, 24);
            if (dest == null) dest = buildSafeReturnPortal(tx, tz, targetDim == 1);
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++)
                    rebuildSync(getChunk(tcx + dx, tcz + dz));
            player.x = player.prevX = dest[0] + 0.5;
            player.y = player.prevY = dest[1] + 0.05;
            player.z = player.prevZ = dest[2] + 0.5;
        }

        if (entities != null && !entities.decors.isEmpty()) {
            for (Entities.DecorEntity de : entities.decors) {
                if (de.itemId == Item.ITEM_FRAME || de.itemId == Item.GLOW_ITEM_FRAME) {
                    entities.updateFrameSignal(this, de, false);
                }
            }
        }
        if (dimension == 2) { grantAdvancement("end_root"); grantAdvancement("enter_the_end"); }
        player.vx = player.vy = player.vz = 0;
        player.falling = false;
        player.portalWaitingExit = true;
        player.portalTimer = 0f;
        player.portalOverlay = 0.85f;
        Audio.portalTravel();
        if (saveEnabled) save(player);
    }

    private void ensureEndArenaPopulated(Entities entities) {
        for (int dz = -3; dz <= 3; dz++) {
            for (int dx = -3; dx <= 3; dx++) {
                getOrCreateChunk(dx, dz);
            }
        }
        if (entities == null) return;
        if (!dragonDefeated) {
            boolean hasDragon = false;
            for (Entities.Mob m : entities.mobs) {
                if (m.type == MobRegistry.ENDER_DRAGON && m.alive()) { hasDragon = true; break; }
            }
            if (!hasDragon) entities.spawnMob(MobRegistry.ENDER_DRAGON, this, 0.5, 84.0, 0.5);
            if (entities.endCrystals.isEmpty()) entities.spawnEndCrystalsForEnd();
        }
        int emanCnt = 0;
        for (Entities.Mob m : entities.mobs) {
            if (m.type == MobRegistry.ENDERMAN && m.alive()) emanCnt++;
        }
        if (emanCnt < MobAI.END_ENDERMAN_CAP) {
            Random r = new Random(seed ^ 0x4E444D41L);
            for (int tries = 0; tries < 90 && emanCnt < MobAI.END_ENDERMAN_CAP; tries++) {
                double ang = r.nextDouble() * Math.PI * 2.0;
                double rad = 14.0 + r.nextDouble() * 38.0;
                int ex = (int) Math.floor(Math.cos(ang) * rad);
                int ez = (int) Math.floor(Math.sin(ang) * rad);
                Chunk ec = getOrCreateChunk(ex >> 4, ez >> 4);
                int sy = ec.topY(ex & 15, ez & 15);
                if (sy > 20 && getBlock(ex, sy, ez) == Block.END_STONE
                        && getBlock(ex, sy + 1, ez) == Block.AIR
                        && getBlock(ex, sy + 2, ez) == Block.AIR
                        && getBlock(ex, sy + 3, ez) == Block.AIR) {
                    entities.spawnMob(Entities.MOB_ENDERMAN, this, ex + 0.5, sy + 1.02, ez + 0.5);
                    emanCnt++;
                }
            }
        }
    }

    private int[] findExistingPortal(int cx, int cz, int radius) {
        int bestDist2 = Integer.MAX_VALUE;
        int[] best = null;
        int minY = (dimension == 1) ? 6 : (Chunk.MIN_Y + 6);
        int maxY = (dimension == 1) ? (WorldGen.NETHER_HEIGHT - 6) : (Chunk.MAX_Y - 6);
        for (int z = cz - radius; z <= cz + radius; z++) {
            for (int x = cx - radius; x <= cx + radius; x++) {
                int d2 = (x - cx) * (x - cx) + (z - cz) * (z - cz);
                if (d2 >= bestDist2) continue;
                for (int y = minY; y < maxY; y++) {
                    if (getBlock(x, y, z) == Block.NETHER_PORTAL) {
                        int by = y;
                        while (by > minY - 4 && getBlock(x, by - 1, z) == Block.NETHER_PORTAL) by--;
                        bestDist2 = d2;
                        best = new int[]{x, by, z};
                        break;
                    }
                }
            }
        }
        return best;
    }

    private int[] buildSafeReturnPortal(int tx, int tz, boolean isNether) {
        int py;
        if (isNether) {
            py = -1;
            // Scan for natural solid ledge with 4 blocks of air above lava level
            outer:
            for (int r = 0; r <= 12; r += 2) {
                for (int oz = -r; oz <= r; oz += 2) {
                    for (int ox = -r; ox <= r; ox += 2) {
                        int x = tx + ox, z = tz + oz;
                        for (int y = WorldGen.NETHER_LAVA_LEVEL + 2; y <= 100; y++) {
                            if (Block.solid[getBlock(x, y - 1, z)]
                                    && getBlock(x, y, z) == Block.AIR
                                    && getBlock(x, y + 1, z) == Block.AIR
                                    && getBlock(x, y + 2, z) == Block.AIR
                                    && getBlock(x + 1, y, z) == Block.AIR
                                    && getBlock(x + 1, y + 1, z) == Block.AIR) {
                                tx = x; tz = z; py = y;
                                break outer;
                            }
                        }
                    }
                }
            }
            if (py < 0) py = 64;
        } else {
            int surf = Math.max(WorldGen.SEA_LEVEL + 1, gen.heightAt(tx, tz) + 1);
            for (int y = Chunk.MAX_Y - 6; y >= WorldGen.SEA_LEVEL; y--) {
                if (Block.solid[getBlock(tx, y, tz)]) { surf = y + 1; break; }
            }
            py = Math.max(WorldGen.SEA_LEVEL + 1, Math.min(Chunk.MAX_Y - 8, surf));
        }

        // Clear a safe 4x4x5 air pocket around the portal & build a safe Obsidian/Netherrack landing platform!
        int floorBlock = isNether ? Block.NETHERRACK : Block.COBBLESTONE;
        for (int oz = -2; oz <= 2; oz++) {
            for (int ox = -1; ox <= 2; ox++) {
                if (!Block.solid[getBlock(tx + ox, py - 1, tz + oz)]) {
                    setBlock(tx + ox, py - 1, tz + oz, (oz == 0 || (ox >= 0 && ox <= 1 && Math.abs(oz) == 1)) ? Block.OBSIDIAN : floorBlock, 0, false);
                }
                for (int oy = 0; oy < 4; oy++) {
                    setBlock(tx + ox, py + oy, tz + oz, Block.AIR, 0, false);
                }
            }
        }
        // Build authentic 4x5 Obsidian frame along X (interior: x = tx..tx+1, y = py..py+2, z = tz)
        for (int ox = -1; ox <= 2; ox++) {
            setBlock(tx + ox, py - 1, tz, Block.OBSIDIAN, 0, false);
            setBlock(tx + ox, py + 3, tz, Block.OBSIDIAN, 0, false);
        }
        for (int oy = 0; oy <= 2; oy++) {
            setBlock(tx - 1, py + oy, tz, Block.OBSIDIAN, 0, false);
            setBlock(tx + 2, py + oy, tz, Block.OBSIDIAN, 0, false);
        }
        // Fill interior with active Nether Portal blocks
        for (int oy = 0; oy <= 2; oy++) {
            setBlock(tx, py + oy, tz, Block.NETHER_PORTAL, 0, false);
            setBlock(tx + 1, py + oy, tz, Block.NETHER_PORTAL, 0, false);
        }
        return new int[]{tx, py, tz};
    }

    // ---------------------------------------------------------------- Save / Load
    private static final int SAVE_VERSION = 21;

    @FunctionalInterface
    private interface SaveWriter {
        void write(DataOutputStream out) throws IOException;
    }

    private static void writeCompressed(File file, SaveWriter writer) throws IOException {
        Path target = file.toPath();
        Path temp = Files.createTempFile(target.getParent(), file.getName(), ".tmp");
        try {
            try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(temp)))) {
                writer.write(out);
            }
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public void save(Player player) {
        if (!saveEnabled || isRemoteClient) return;
        try {
            chunkDir(dimension).mkdirs();
            writeCompressed(new File(dir, "level.dat"), out -> {
                out.writeInt(SAVE_VERSION);
                out.writeUTF(name);
                out.writeLong(seed);
                out.writeLong(time);
                out.writeInt(gameMode);
                out.writeInt(dimension);
                out.writeDouble(spawnX); out.writeDouble(spawnY); out.writeDouble(spawnZ);
                out.writeDouble(player.x); out.writeDouble(player.y); out.writeDouble(player.z);
                out.writeFloat(player.yaw); out.writeFloat(player.pitch);
                out.writeFloat(player.health); out.writeFloat(player.food); out.writeFloat(player.saturation);
                out.writeInt(player.selected);
                for (int i = 0; i < 36; i++) writeStack(out, player.inv[i]);
                for (int i = 0; i < 4; i++) writeStack(out, player.armor[i]);
                writeStack(out, player.offhand[0]);
                out.writeInt(chests.size());
                for (Map.Entry<Long, ChestData> e : chests.entrySet()) {
                    out.writeLong(e.getKey());
                    for (int i = 0; i < 27; i++) writeStack(out, e.getValue().slots[i]);
                }
                out.writeInt(furnaces.size());
                for (Map.Entry<Long, FurnaceData> e : furnaces.entrySet()) {
                    out.writeLong(e.getKey());
                    FurnaceData fd = e.getValue();
                    writeStack(out, fd.input); writeStack(out, fd.fuel); writeStack(out, fd.output);
                    out.writeInt(fd.burnTime); out.writeInt(fd.burnMax); out.writeInt(fd.cookTime);
                    out.writeByte(fd.type);
                    out.writeFloat(fd.storedXp);
                }
                out.writeInt(jukeboxes.size());
                for (Map.Entry<Long, Integer> e : jukeboxes.entrySet()) {
                    out.writeLong(e.getKey());
                    out.writeInt(e.getValue());
                }
                out.writeInt(barrels.size());
                for (Map.Entry<Long, ChestData> e : barrels.entrySet()) {
                    out.writeLong(e.getKey());
                    for (int i = 0; i < 27; i++) writeStack(out, e.getValue().slots[i]);
                }
                out.writeInt(signs.size());
                for (Map.Entry<Long, SignData> e : signs.entrySet()) {
                    out.writeLong(e.getKey());
                    for (int i = 0; i < 4; i++) out.writeUTF(e.getValue().lines[i] != null ? e.getValue().lines[i] : "");
                }
                out.writeInt(brewingStands.size());
                for (Map.Entry<Long, BrewingStandData> e : brewingStands.entrySet()) {
                    out.writeLong(e.getKey());
                    BrewingStandData bs = e.getValue();
                    for (int i = 0; i < 3; i++) writeStack(out, bs.bottles[i]);
                    writeStack(out, bs.ingredient);
                    writeStack(out, bs.fuelSlot);
                    out.writeInt(bs.fuel);
                    out.writeInt(bs.brewTime);
                }
                out.writeInt(lecterns.size());
                for (Map.Entry<Long, LecternData> e : lecterns.entrySet()) {
                    out.writeLong(e.getKey());
                    writeStack(out, e.getValue().book);
                    out.writeInt(e.getValue().page);
                }
                // Version 7 metadata: world type, rules, lock, stats, advancements
                out.writeBoolean(hardcore);
                out.writeInt(worldType);
                out.writeInt(singleBiome);
                out.writeBoolean(generateStructures);
                out.writeBoolean(bonusChest);
                out.writeBoolean(allowCommands);
                out.writeBoolean(difficultyLocked);
                out.writeInt(worldDifficulty);
                out.writeBoolean(expBundle);
                out.writeBoolean(expTradeRebalance);
                out.writeBoolean(expMinecarts);
                gameRules.write(out);
                stats.write(out);
                out.writeInt(advancements.size() + progress.saved.size() + progress.excluded.cardinality());
                for(int i=progress.excluded.nextSetBit(1);i>=0;i=progress.excluded.nextSetBit(i+1)) out.writeUTF("@gm1/"+i);
                for (String adv : advancements) out.writeUTF(adv);
                for (String entry : progress.saved) out.writeUTF("@" + entry);
                // Version 9 weather state
                out.writeBoolean(raining);
                out.writeBoolean(thundering);
                out.writeInt(rainTime);
                out.writeInt(thunderTime);
                out.writeInt(clearWeatherTime);
                // Version 10 bed spawn & dragon state
                out.writeBoolean(hasBedSpawn);
                out.writeInt(bedSpawnX); out.writeInt(bedSpawnY); out.writeInt(bedSpawnZ);
                out.writeBoolean(dragonDefeated);
                // Version 15: shulkers, enderChest, spawnerMobs + Stack.shulkerItems
                out.writeInt(shulkers.size());
                for (Map.Entry<Long, ShulkerData> e : shulkers.entrySet()) {
                    out.writeLong(e.getKey());
                    for (int i = 0; i < 27; i++) writeStack(out, e.getValue().items[i]);
                }
                for (int i = 0; i < 27; i++) writeStack(out, enderChest[i]);
                out.writeInt(spawnerMobs.size());
                for (Map.Entry<Long, Integer> e : spawnerMobs.entrySet()) {
                    out.writeLong(e.getKey());
                    out.writeInt(e.getValue());
                }
                // Version 17: Nether respawn anchor spawn point
                out.writeBoolean(hasAnchorSpawn);
                out.writeInt(anchorSpawnX); out.writeInt(anchorSpawnY); out.writeInt(anchorSpawnZ);
                // Version 18: Persistent DecorEntity list (Armor Stands + armor, Item Frames, Paintings)
                List<Entities.DecorEntity> decList = currentEntities != null ? currentEntities.decors : loadedDecors;
                out.writeInt(decList.size());
                for (Entities.DecorEntity d : decList) {
                    out.writeInt(d.itemId);
                    out.writeDouble(d.x); out.writeDouble(d.y); out.writeDouble(d.z);
                    out.writeFloat(d.yaw);
                    out.writeInt(d.nx); out.writeInt(d.ny); out.writeInt(d.nz);
                    out.writeInt(d.heldItemId); out.writeInt(d.rot); out.writeInt(d.variant);
                    writeStack(out, d.heldStack);
                    for (int s = 0; s < 4; s++) writeStack(out, d.armor[s]);
                }
                // Version 19: Painting IDs/sizes, MapData catalog, Boats & Chest Boats
                out.writeInt(decList.size());
                for (Entities.DecorEntity d : decList) {
                    out.writeInt(d.paintingId);
                    out.writeInt(d.width);
                    out.writeInt(d.height);
                }
                out.writeInt(nextMapId);
                out.writeInt(maps.size());
                for (MapData md : maps.values()) {
                    out.writeInt(md.id);
                    out.writeInt(md.centerX);
                    out.writeInt(md.centerZ);
                    out.writeInt(md.scale);
                    out.writeInt(md.dimension);
                    for (int p = 0; p < md.pixels.length; p++) out.writeInt(md.pixels[p]);
                }
                List<Entities.Boat> boatList = currentEntities != null ? currentEntities.boats : loadedBoats;
                out.writeInt(boatList.size());
                for (Entities.Boat b : boatList) {
                    out.writeInt(b.itemId);
                    out.writeDouble(b.x); out.writeDouble(b.y); out.writeDouble(b.z);
                    out.writeFloat(b.yaw);
                    out.writeBoolean(b.hasChest);
                    if (b.hasChest) {
                        for (int s = 0; s < 27; s++) {
                            writeStack(out, b.chestData != null ? b.chestData.slots[s] : null);
                        }
                    }
                }
                // Version 20: Chiseled Bookshelves (+ Stack bookTitle/bookAuthor/bookPages)
                out.writeInt(chiseledBookshelves.size());
                for (Map.Entry<Long, ChiseledBookshelfData> e : chiseledBookshelves.entrySet()) {
                    out.writeLong(e.getKey());
                    ChiseledBookshelfData cbd = e.getValue();
                    for (int s = 0; s < 6; s++) writeStack(out, cbd.books[s]);
                }
                // Version 21: Inactive dimensions' DecorEntity and Boat lists
                int otherDecDims = 0;
                for (Map.Entry<Integer, List<Entities.DecorEntity>> e : dimDecors.entrySet()) {
                    if (e.getKey() != dimension && e.getValue() != null && !e.getValue().isEmpty()) otherDecDims++;
                }
                out.writeInt(otherDecDims);
                for (Map.Entry<Integer, List<Entities.DecorEntity>> e : dimDecors.entrySet()) {
                    if (e.getKey() == dimension || e.getValue() == null || e.getValue().isEmpty()) continue;
                    out.writeInt(e.getKey());
                    out.writeInt(e.getValue().size());
                    for (Entities.DecorEntity d : e.getValue()) {
                        out.writeInt(d.itemId);
                        out.writeDouble(d.x); out.writeDouble(d.y); out.writeDouble(d.z);
                        out.writeFloat(d.yaw);
                        out.writeInt(d.nx); out.writeInt(d.ny); out.writeInt(d.nz);
                        out.writeInt(d.heldItemId); out.writeInt(d.rot); out.writeInt(d.variant);
                        out.writeInt(d.paintingId); out.writeInt(d.width); out.writeInt(d.height);
                        writeStack(out, d.heldStack);
                        for (int s = 0; s < 4; s++) writeStack(out, d.armor[s]);
                    }
                }
                int otherBoatDims = 0;
                for (Map.Entry<Integer, List<Entities.Boat>> e : dimBoats.entrySet()) {
                    if (e.getKey() != dimension && e.getValue() != null && !e.getValue().isEmpty()) otherBoatDims++;
                }
                out.writeInt(otherBoatDims);
                for (Map.Entry<Integer, List<Entities.Boat>> e : dimBoats.entrySet()) {
                    if (e.getKey() == dimension || e.getValue() == null || e.getValue().isEmpty()) continue;
                    out.writeInt(e.getKey());
                    out.writeInt(e.getValue().size());
                    for (Entities.Boat b : e.getValue()) {
                        out.writeInt(b.itemId);
                        out.writeDouble(b.x); out.writeDouble(b.y); out.writeDouble(b.z);
                        out.writeFloat(b.yaw);
                        out.writeBoolean(b.hasChest);
                        if (b.hasChest) {
                            for (int s = 0; s < 27; s++) {
                                writeStack(out, b.chestData != null ? b.chestData.slots[s] : null);
                            }
                        }
                    }
                }
            });
            File hcFlag = new File(dir, "hardcore.flag");
            if (hardcore) { try { hcFlag.createNewFile(); } catch (IOException ignored) {} }
            else if (hcFlag.exists()) hcFlag.delete();
            for (Chunk c : chunks.values()) if (c.modified) saveChunk(c, dimension);
        } catch (IOException e) {
            System.err.println("Save failed: " + e);
        }
    }

    private File chunkDir(int dim) { return new File(dir, dim == 1 ? "nether" : (dim == 2 ? "end" : "chunks")); }

    private void saveChunk(Chunk c) { saveChunk(c, dimension); }

    private void saveChunk(Chunk c, int dim) {
        File chDir = chunkDir(dim);
        chDir.mkdirs();
        File f = new File(chDir, c.cx + "_" + c.cz + ".chk");
        try {
            writeCompressed(f, out -> {
                out.writeInt(0x4A433200);
                byte[] bbuf = new byte[Chunk.SIZE * 2];
                for (int i = 0; i < Chunk.SIZE; i++) {
                    int v = c.blocks[i] & 0xFFFF;
                    bbuf[i * 2] = (byte) (v >>> 8);
                    bbuf[i * 2 + 1] = (byte) v;
                }
                out.write(bbuf);
                out.write(c.meta);
                out.write(c.biomes);
            });
            c.modified = false;
        } catch (IOException e) {
            System.err.println("Could not save chunk " + f + ": " + e);
        }
    }

    private boolean loadChunk(Chunk c, int dim) {
        File f = new File(chunkDir(dim), c.cx + "_" + c.cz + ".chk");
        if (!f.exists()) return false;
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new FileInputStream(f)))) {
            byte[] raw = in.readAllBytes();
            if (raw.length == 4 + 3 * Chunk.SIZE + 256
                    && raw[0] == 0x4A && raw[1] == 0x43 && raw[2] == 0x32 && raw[3] == 0x00) {
                for (int i = 0; i < Chunk.SIZE; i++) {
                    c.blocks[i] = (short) (((raw[4 + i * 2] & 0xFF) << 8) | (raw[5 + i * 2] & 0xFF));
                }
                System.arraycopy(raw, 4 + 2 * Chunk.SIZE, c.meta, 0, Chunk.SIZE);
                System.arraycopy(raw, 4 + 3 * Chunk.SIZE, c.biomes, 0, 256);
            } else if (raw.length == 2 * Chunk.SIZE + 256) {
                for (int i = 0; i < Chunk.SIZE; i++) c.blocks[i] = (short) (raw[i] & 0xFF);
                System.arraycopy(raw, Chunk.SIZE, c.meta, 0, Chunk.SIZE);
                System.arraycopy(raw, 2 * Chunk.SIZE, c.biomes, 0, 256);
            } else if (raw.length == 2 * 32768 + 256) {
                int baseOff = (-Chunk.MIN_Y) * 256;
                for (int iy = 0; iy < (-Chunk.MIN_Y); iy++) {
                    Arrays.fill(c.blocks, iy * 256, (iy + 1) * 256, (short) (iy == 0 ? Block.BEDROCK : Block.DEEPSLATE));
                }
                for (int i = 0; i < 32768; i++) c.blocks[baseOff + i] = (short) (raw[i] & 0xFF);
                System.arraycopy(raw, 32768, c.meta, baseOff, 32768);
                System.arraycopy(raw, 2 * 32768, c.biomes, 0, 256);
            } else {
                return false;
            }
            c.recomputeBounds();
            c.generated = true;
            return true;
        } catch (IOException e) { return false; }
    }

    public static World load(File worldDir, Player player) {
        File lf = new File(worldDir, "level.dat");
        if (!lf.exists()) return null;
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new FileInputStream(lf)))) {
            int ver = in.readInt();
            if (ver < 1 || ver > SAVE_VERSION) return null;
            String wname = in.readUTF();
            long seed = in.readLong();
            long time = in.readLong();
            int gm = in.readInt();
            int dim = (ver >= 5) ? in.readInt() : 0;
            World w = new World(wname, seed, gm);
            w.dir = worldDir;
            w.time = time;
            w.dimension = dim;
            w.spawnX = in.readDouble(); w.spawnY = in.readDouble(); w.spawnZ = in.readDouble();
            player.x = in.readDouble(); player.y = in.readDouble(); player.z = in.readDouble();
            player.yaw = in.readFloat(); player.pitch = in.readFloat();
            player.bodyYaw = player.prevBodyYaw = player.yaw;
            player.health = in.readFloat(); player.food = in.readFloat(); player.saturation = in.readFloat();
            player.selected = Math.max(0, Math.min(8, in.readInt()));
            for (int i = 0; i < 36; i++) player.inv[i] = readStack(in, ver);
            for (int i = 0; i < 4; i++) player.armor[i] = (ver >= 2) ? readStack(in, ver) : null;
            player.offhand[0] = (ver >= 3) ? readStack(in, ver) : null;
            int nc = in.readInt();
            for (int i = 0; i < nc; i++) {
                long k = in.readLong();
                ChestData cd = new ChestData();
                for (int s = 0; s < 27; s++) cd.slots[s] = readStack(in, ver);
                w.chests.put(k, cd);
            }
            int nf = in.readInt();
            for (int i = 0; i < nf; i++) {
                long k = in.readLong();
                FurnaceData fd = new FurnaceData();
                fd.input = readStack(in, ver); fd.fuel = readStack(in, ver); fd.output = readStack(in, ver);
                fd.burnTime = in.readInt(); fd.burnMax = in.readInt(); fd.cookTime = in.readInt();
                if (ver >= 6) fd.type = in.readByte();
                if (ver >= 16) fd.storedXp = in.readFloat();
                w.furnaces.put(k, fd);
            }
            if (ver >= 4) {
                int nj = in.readInt();
                for (int i = 0; i < nj; i++) w.jukeboxes.put(in.readLong(), in.readInt());
            }
            if (ver >= 6) {
                int nb = in.readInt();
                for (int i = 0; i < nb; i++) {
                    long k = in.readLong();
                    ChestData cd = new ChestData();
                    for (int s = 0; s < 27; s++) cd.slots[s] = readStack(in, ver);
                    w.barrels.put(k, cd);
                }
                int ns = in.readInt();
                for (int i = 0; i < ns; i++) {
                    long k = in.readLong();
                    SignData sd = new SignData();
                    for (int l = 0; l < 4; l++) sd.lines[l] = in.readUTF();
                    w.signs.put(k, sd);
                }
                int nbs = in.readInt();
                for (int i = 0; i < nbs; i++) {
                    long k = in.readLong();
                    BrewingStandData bs = new BrewingStandData();
                    for (int s = 0; s < 3; s++) bs.bottles[s] = readStack(in, ver);
                    bs.ingredient = readStack(in, ver);
                    bs.fuelSlot = readStack(in, ver);
                    bs.fuel = in.readInt();
                    bs.brewTime = in.readInt();
                    w.brewingStands.put(k, bs);
                }
                int nl = in.readInt();
                for (int i = 0; i < nl; i++) {
                    long k = in.readLong();
                    LecternData ld = new LecternData();
                    ld.book = readStack(in, ver);
                    ld.page = in.readInt();
                    w.lecterns.put(k, ld);
                }
            }
            if (ver >= 7) {
                boolean hc = in.readBoolean();
                int wt = in.readInt();
                int sb = in.readInt();
                boolean gs = in.readBoolean();
                boolean bc = in.readBoolean();
                boolean ac = in.readBoolean();
                boolean dl = in.readBoolean();
                int wd = in.readInt();
                boolean eb = in.readBoolean(), et = in.readBoolean(), em = in.readBoolean();
                GameRules gr = new GameRules();
                gr.read(in, ver);
                StatsData sd = new StatsData();
                sd.read(in, ver);
                int na = in.readInt();
                ArrayList<String> advs = new ArrayList<>(na);
                for (int i = 0; i < na; i++) advs.add(in.readUTF());
                boolean rRain = false, rThund = false;
                int rRainT = 36000, rThundT = 48000, rClrT = 0;
                if (ver >= 9) {
                    rRain = in.readBoolean();
                    rThund = in.readBoolean();
                    rRainT = in.readInt();
                    rThundT = in.readInt();
                    rClrT = in.readInt();
                }
                boolean rHasBed = false;
                int rBedX = 0, rBedY = 64, rBedZ = 0;
                boolean rDragDef = false;
                if (ver >= 10) {
                    rHasBed = in.readBoolean();
                    rBedX = in.readInt(); rBedY = in.readInt(); rBedZ = in.readInt();
                    rDragDef = in.readBoolean();
                }
                if (ver >= 15) {
                    int nsh = in.readInt();
                    for (int i = 0; i < nsh; i++) {
                        long k = in.readLong();
                        ShulkerData sh = new ShulkerData();
                        for (int s = 0; s < 27; s++) sh.items[s] = readStack(in, ver);
                        w.shulkers.put(k, sh);
                    }
                    for (int i = 0; i < 27; i++) w.enderChest[i] = readStack(in, ver);
                    int nsp = in.readInt();
                    for (int i = 0; i < nsp; i++) w.spawnerMobs.put(in.readLong(), in.readInt());
                }
                boolean rHasAnchor = false;
                int rAnchorX = 0, rAnchorY = 64, rAnchorZ = 0;
                if (ver >= 17) {
                    rHasAnchor = in.readBoolean();
                    rAnchorX = in.readInt(); rAnchorY = in.readInt(); rAnchorZ = in.readInt();
                }
                List<Entities.DecorEntity> decList = new ArrayList<>();
                if (ver >= 18) {
                    int ndec = in.readInt();
                    for (int i = 0; i < ndec; i++) {
                        int iid = in.readInt();
                        double dx = in.readDouble(), dy = in.readDouble(), dz = in.readDouble();
                        float dyaw = in.readFloat();
                        int dnx = in.readInt(), dny = in.readInt(), dnz = in.readInt();
                        Entities.DecorEntity de = new Entities.DecorEntity(iid, dx, dy, dz, dyaw, dnx, dny, dnz);
                        de.heldItemId = in.readInt();
                        de.rot = in.readInt();
                        de.variant = in.readInt();
                        if (iid == Item.PAINTING) {
                            int pid = Math.abs(de.variant) % Entities.PAINTING_NAMES.length;
                            de.paintingId = pid;
                            de.width = Entities.PAINTING_W[pid];
                            de.height = Entities.PAINTING_H[pid];
                        }
                        de.heldStack = readStack(in, ver);
                        for (int s = 0; s < 4; s++) de.armor[s] = readStack(in, ver);
                        decList.add(de);
                    }
                }
                int rNextMapId = 0;
                Map<Integer, MapData> loadedMaps = new HashMap<>();
                List<Entities.Boat> boatList = new ArrayList<>();
                if (ver >= 19) {
                    int nDecExtra = in.readInt();
                    for (int i = 0; i < nDecExtra; i++) {
                        int pid = in.readInt(), dw = in.readInt(), dh = in.readInt();
                        if (i < decList.size()) {
                            Entities.DecorEntity de = decList.get(i);
                            de.paintingId = pid;
                            de.width = Math.max(1, dw);
                            de.height = Math.max(1, dh);
                        }
                    }
                    rNextMapId = in.readInt();
                    int nMaps = in.readInt();
                    for (int i = 0; i < nMaps; i++) {
                        int mid = in.readInt(), cx = in.readInt(), cz = in.readInt(), sc = in.readInt(), mdDim = in.readInt();
                        MapData md = new MapData(mid, cx, cz, sc, mdDim);
                        for (int p = 0; p < md.pixels.length; p++) md.pixels[p] = in.readInt();
                        md.dirty = true;
                        loadedMaps.put(mid, md);
                        if (mid >= rNextMapId) rNextMapId = mid + 1;
                    }
                    int nBoats = in.readInt();
                    for (int i = 0; i < nBoats; i++) {
                        int biid = in.readInt();
                        double bx = in.readDouble(), by = in.readDouble(), bz = in.readDouble();
                        float byaw = in.readFloat();
                        boolean bhc = in.readBoolean();
                        Entities.Boat rb = new Entities.Boat(biid, bx, by, bz, byaw);
                        rb.hasChest = bhc;
                        if (bhc) {
                            if (rb.chestData == null) rb.chestData = new ChestData();
                            for (int s = 0; s < 27; s++) rb.chestData.slots[s] = readStack(in, ver);
                        }
                        boatList.add(rb);
                    }
                }
                Map<Long, ChiseledBookshelfData> loadedShelves = new HashMap<>();
                if (ver >= 20) {
                    int nShv = in.readInt();
                    for (int i = 0; i < nShv; i++) {
                        long k = in.readLong();
                        ChiseledBookshelfData cbd = new ChiseledBookshelfData();
                        for (int s = 0; s < 6; s++) cbd.books[s] = readStack(in, ver);
                        loadedShelves.put(k, cbd);
                    }
                }
                HashMap<Integer, List<Entities.DecorEntity>> loadedDimDecors = new HashMap<>();
                HashMap<Integer, List<Entities.Boat>> loadedDimBoats = new HashMap<>();
                if (ver >= 21) {
                    int nDecDims = in.readInt();
                    for (int di = 0; di < nDecDims; di++) {
                        int dKey = in.readInt();
                        int nDec = in.readInt();
                        List<Entities.DecorEntity> dimensionDecors = new ArrayList<>(nDec);
                        for (int i = 0; i < nDec; i++) {
                            int iid = in.readInt();
                            double dx = in.readDouble(), dy = in.readDouble(), dz = in.readDouble();
                            float dyaw = in.readFloat();
                            int dnx = in.readInt(), dny = in.readInt(), dnz = in.readInt();
                            Entities.DecorEntity de = new Entities.DecorEntity(iid, dx, dy, dz, dyaw, dnx, dny, dnz);
                            de.heldItemId = in.readInt(); de.rot = in.readInt(); de.variant = in.readInt();
                            de.paintingId = in.readInt(); de.width = Math.max(1, in.readInt()); de.height = Math.max(1, in.readInt());
                            de.heldStack = readStack(in, ver);
                            for (int s = 0; s < 4; s++) de.armor[s] = readStack(in, ver);
                            dimensionDecors.add(de);
                        }
                        loadedDimDecors.put(dKey, dimensionDecors);
                    }
                    int nBoatDims = in.readInt();
                    for (int bi = 0; bi < nBoatDims; bi++) {
                        int dKey = in.readInt();
                        int nB = in.readInt();
                        List<Entities.Boat> bl = new ArrayList<>(nB);
                        for (int i = 0; i < nB; i++) {
                            int biid = in.readInt();
                            double bx = in.readDouble(), by = in.readDouble(), bz = in.readDouble();
                            float byaw = in.readFloat();
                            boolean bhc = in.readBoolean();
                            Entities.Boat rb = new Entities.Boat(biid, bx, by, bz, byaw);
                            rb.hasChest = bhc;
                            if (bhc) {
                                if (rb.chestData == null) rb.chestData = new ChestData();
                                for (int s = 0; s < 27; s++) rb.chestData.slots[s] = readStack(in, ver);
                            }
                            bl.add(rb);
                        }
                        loadedDimBoats.put(dKey, bl);
                    }
                }
                World full = new World(wname, seed, gm, wt, sb, gs, bc, hc, ac, wd, gr, eb, et, em);
                full.dir = worldDir;
                w.close();
                full.dimDecors.putAll(loadedDimDecors);
                full.dimBoats.putAll(loadedDimBoats);
                full.loadedDecors.addAll(decList);
                full.nextMapId = rNextMapId;
                full.maps.putAll(loadedMaps);
                full.loadedBoats.addAll(boatList);
                full.chiseledBookshelves.putAll(loadedShelves);
                full.time = time;
                full.dimension = dim;
                full.difficultyLocked = dl;
                full.raining = rRain;
                full.thundering = rThund;
                full.rainLevel = rRain ? 1f : 0f;
                full.thunderLevel = rThund ? 1f : 0f;
                full.rainTime = rRainT;
                full.thunderTime = rThundT;
                full.clearWeatherTime = rClrT;
                full.hasBedSpawn = rHasBed;
                full.bedSpawnX = rBedX; full.bedSpawnY = rBedY; full.bedSpawnZ = rBedZ;
                full.hasAnchorSpawn = rHasAnchor;
                full.anchorSpawnX = rAnchorX; full.anchorSpawnY = rAnchorY; full.anchorSpawnZ = rAnchorZ;
                full.dragonDefeated = rDragDef;
                full.spawnX = w.spawnX; full.spawnY = w.spawnY; full.spawnZ = w.spawnZ;
                full.chests.putAll(w.chests);
                full.shulkers.putAll(w.shulkers);
                System.arraycopy(w.enderChest, 0, full.enderChest, 0, 27);
                full.spawnerMobs.putAll(w.spawnerMobs);
                full.furnaces.putAll(w.furnaces);
                full.jukeboxes.putAll(w.jukeboxes);
                full.barrels.putAll(w.barrels);
                full.signs.putAll(w.signs);
                full.brewingStands.putAll(w.brewingStands);
                full.lecterns.putAll(w.lecterns);
                full.stats.playTicks = sd.playTicks; full.stats.distanceWalkedCm = sd.distanceWalkedCm;
                full.stats.jumps = sd.jumps; full.stats.damageDealt = sd.damageDealt;
                full.stats.damageTaken = sd.damageTaken; full.stats.deaths = sd.deaths;
                full.stats.chestsOpened = sd.chestsOpened; full.stats.itemsCrafted = sd.itemsCrafted;
                System.arraycopy(sd.blocksMined, 0, full.stats.blocksMined, 0, full.stats.blocksMined.length);
                System.arraycopy(sd.blocksPlaced, 0, full.stats.blocksPlaced, 0, full.stats.blocksPlaced.length);
                System.arraycopy(sd.mobsKilled, 0, full.stats.mobsKilled, 0, Math.min(sd.mobsKilled.length, full.stats.mobsKilled.length));
                full.progress.restore(advs);
                return full;
            }
            return w;
        } catch (IOException e) {
            System.err.println("Failed to load world " + worldDir + ": " + e);
            return null;
        }
    }

    public static List<WorldInfo> listWorlds() {
        return listWorlds(false);
    }

    public static List<WorldInfo> listWorlds(boolean includeSharedLegacy) {
        List<WorldInfo> list = new ArrayList<>();
        File primary = activeSavesRoot();
        scanWorldsInDir(primary, list, false);
        File legacyRoot = new File("saves");
        if (includeSharedLegacy && !primary.equals(legacyRoot)) {
            scanWorldsInDir(legacyRoot, list, true);
        }
        list.sort((a, b) -> Long.compare(b.modified, a.modified));
        return list;
    }

    private static void scanWorldsInDir(File root, List<WorldInfo> list, boolean shared) {
        File[] dirs = root.listFiles();
        if (dirs == null) return;
        for (File d : dirs) {
            if (!d.isDirectory() || "accounts".equalsIgnoreCase(d.getName())) continue;
            File lf = new File(d, "level.dat");
            if (!lf.exists()) continue;
            try (DataInputStream in = new DataInputStream(new GZIPInputStream(new FileInputStream(lf)))) {
                int ver = in.readInt();
                if (ver < 1 || ver > SAVE_VERSION) continue;
                String n = in.readUTF();
                long s = in.readLong();
                in.readLong();
                int gm = in.readInt();
                boolean hc = new File(d, "hardcore.flag").exists();
                list.add(new WorldInfo(d, n, s, gm, lf.lastModified(), hc, shared));
            } catch (IOException ignored) {}
        }
    }

    public static void deleteDir(File f) {
        if (f.isDirectory()) {
            File[] cs = f.listFiles();
            if (cs != null) for (File c : cs) deleteDir(c);
        }
        f.delete();
    }

    public static final class WorldInfo {
        public final File dir;
        public final String name;
        public final long seed;
        public final int gameMode;
        public final long modified;
        public final boolean hardcore;
        public final boolean shared;
        WorldInfo(File d, String n, long s, int gm, long m, boolean hc, boolean sh) {
            dir = d; name = n; seed = s; gameMode = gm; modified = m; hardcore = hc; shared = sh;
        }
    }

    static void writeStack(DataOutputStream out, Item.Stack s) throws IOException {
        if (Item.empty(s)) out.writeShort(0);
        else {
            out.writeShort(s.id); out.writeShort(s.count); out.writeShort(s.damage);
            out.writeByte(s.canDestroy != null ? s.canDestroy.length : 0);
            if (s.canDestroy != null) for (int id : s.canDestroy) out.writeShort(id);
            out.writeByte(s.canPlaceOn != null ? s.canPlaceOn.length : 0);
            if (s.canPlaceOn != null) for (int id : s.canPlaceOn) out.writeShort(id);
            // Version 11 item metadata: repairCost, customName, enchantments
            out.writeInt(s.repairCost);
            out.writeUTF(s.customName != null ? s.customName : "");
            int ec = (s.enchants != null) ? s.enchants.size() : 0;
            out.writeByte(ec);
            if (s.enchants != null) {
                for (Map.Entry<String, Integer> e : s.enchants.entrySet()) {
                    out.writeUTF(e.getKey());
                    out.writeByte(e.getValue());
                }
            }
            // Version 13 potion duration & amplifier metadata
            out.writeShort(s.potionDurSec);
            out.writeByte(s.potionAmp);
            // Version 14 crossbow charged state
            out.writeBoolean(s.crossbowCharged);
            out.writeShort(s.crossbowProjId);
            // Version 15 shulker box contents
            out.writeBoolean(s.shulkerItems != null);
            if (s.shulkerItems != null) {
                for (int i = 0; i < 27; i++) {
                    writeStack(out, i < s.shulkerItems.length ? s.shulkerItems[i] : null);
                }
            }
            // Version 19 map item binding
            out.writeInt(s.mapId);
            // Version 20 written/writable book title, author & pages
            boolean hasBook = (s.bookTitle != null && !s.bookTitle.isEmpty())
                    || (s.bookAuthor != null && !s.bookAuthor.isEmpty())
                    || (s.bookPages != null && !s.bookPages.isEmpty());
            out.writeBoolean(hasBook);
            if (hasBook) {
                out.writeUTF(s.bookTitle != null ? s.bookTitle : "");
                out.writeUTF(s.bookAuthor != null ? s.bookAuthor : "");
                int np = s.bookPages != null ? Math.min(100, s.bookPages.size()) : 0;
                out.writeShort(np);
                for (int i = 0; i < np; i++) {
                    String pg = s.bookPages.get(i);
                    out.writeUTF(pg != null ? pg : "");
                }
            }
        }
    }

    static Item.Stack readStack(DataInputStream in, int ver) throws IOException {
        int id = in.readShort();
        if (id <= 0) return null;
        Item.Stack s = new Item.Stack(id, in.readShort(), in.readShort());
        if (ver >= 6) {
            int nd = in.readByte() & 255;
            if (nd > 0) { s.canDestroy = new int[nd]; for (int i = 0; i < nd; i++) s.canDestroy[i] = in.readShort(); }
            int np = in.readByte() & 255;
            if (np > 0) { s.canPlaceOn = new int[np]; for (int i = 0; i < np; i++) s.canPlaceOn[i] = in.readShort(); }
        }
        if (ver >= 11) {
            s.repairCost = in.readInt();
            String cn = in.readUTF();
            if (!cn.isEmpty()) s.customName = cn;
            int ec = in.readByte() & 255;
            for (int i = 0; i < ec; i++) {
                String ek = in.readUTF();
                int el = in.readByte() & 255;
                s.setEnchant(ek, el);
            }
        }
        if (ver >= 13) {
            s.potionDurSec = in.readShort() & 0xFFFF;
            s.potionAmp = in.readByte() & 255;
        }
        if (ver >= 14) {
            s.crossbowCharged = in.readBoolean();
            s.crossbowProjId = in.readShort() & 0xFFFF;
        }
        if (ver >= 15 && in.readBoolean()) {
            s.shulkerItems = new Item.Stack[27];
            for (int i = 0; i < 27; i++) s.shulkerItems[i] = readStack(in, ver);
        }
        if (ver >= 19) s.mapId = in.readInt();
        if (ver >= 20 && in.readBoolean()) {
            String bt = in.readUTF();
            String ba = in.readUTF();
            if (!bt.isEmpty()) s.bookTitle = bt;
            if (!ba.isEmpty()) s.bookAuthor = ba;
            int np = in.readShort() & 0xFFFF;
            if (np > 0) {
                s.bookPages = new ArrayList<>(np);
                for (int i = 0; i < np; i++) s.bookPages.add(in.readUTF());
            }
        }
        return s;
    }

    public void close() {
        for (CompletableFuture<Chunk> task : startupChunks.values()) task.cancel(false);
        startupChunks.clear();
        synchronized (meshQueueLock) {
            closed = true;
            Chunk.BuiltMesh bm;
            while ((bm = readyMesh.poll()) != null) bm.free();
        }
        Audio.stopRecord();
        readyGen.clear();
        for (Chunk c : chunks.values()) c.delete();
        chunks.clear();
        Arrays.fill(fastCache, null);
        for (MapData md : maps.values()) {
            if (md != null && md.glTexId != 0) {
                org.lwjgl.opengl.GL33.glDeleteTextures(md.glTexId);
                md.glTexId = 0;
            }
        }
    }
}
