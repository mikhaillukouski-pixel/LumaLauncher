package javacraft;

import java.util.ArrayList;
import java.util.Random;

/**
 * WorldGen Part 2: Deterministic region-grid structure generator with Beardifier terrain adaptation:
 * - 5-biome Villages (Plains, Desert, Savanna, Taiga, Snowy) + Villagers + Bell + Smithy + Farm
 * - Desert Pyramid (21x21, Sandstone/Terracotta, TNT trap chamber + 4 chests + Suspicious Sand)
 * - Igloo (Snow dome + 50% hidden Ladder basement lab w/ Cleric Villager & Zombie Villager behind Iron Bars)
 * - Ruined Portals (Overworld + Nether)
 * - Shipwrecks (Ocean / Deep Ocean / Beach)
 * - Mineshafts & Monster Rooms (Spawner + Cobwebs + Rails + Fences + Chests)
 * - Full 1.21.1 Stronghold Complex (Corridors, Library, Iron-Door Prison, Portal Room w/ ~10% eyes)
 * - Nether Fortress (Viaducts, Pillars, Blaze Spawner) & Bastion Remnant (Blackstone/Gold Vault)
 */
public final class StructureGen {
    private StructureGen() {}

    public static final int LOOT_DEFAULT = 0;
    public static final int LOOT_PYRAMID = 1;
    public static final int LOOT_IGLOO = 2;
    public static final int LOOT_RUINED_PORTAL = 3;
    public static final int LOOT_SHIPWRECK = 4;
    public static final int LOOT_DUNGEON = 5;
    public static final int LOOT_MINESHAFT = 6;
    public static final int LOOT_STRONGHOLD = 7;
    public static final int LOOT_FORTRESS = 8;
    public static final int LOOT_BASTION = 9;
    public static final int LOOT_OUTPOST = 10;
    public static final int LOOT_JUNGLE_PYRAMID = 11;
    public static final int LOOT_BURIED_TREASURE = 12;
    public static final int LOOT_END_CITY = 13;
    public static final int LOOT_END_SHIP = 14;

    public static final int SP_PORTAL_SP = 40, SEP_PORTAL = 15, SALT_PORTAL = 34222645;
    public static final int SP_PYRAMID = 32, SEP_PYRAMID = 8, SALT_PYRAMID = 14357617;
    public static final int SP_IGLOO = 32, SEP_IGLOO = 8, SALT_IGLOO = 14357618;
    public static final int SP_SHIP = 24, SEP_SHIP = 4, SALT_SHIP = 165745295;
    public static final int SP_MINE = 16, SEP_MINE = 4, SALT_MINE = 514231;
    public static final int SP_FORTRESS = 27, SEP_FORTRESS = 4, SALT_FORTRESS = 30084232;
    public static final int SP_BASTION = 27, SEP_BASTION = 4, SALT_BASTION = 30084233;
    public static final int SP_OUTPOST = 28, SEP_OUTPOST = 8, SALT_OUTPOST = 165745296;
    public static final int SP_JUNGLE_PYR = 28, SEP_JUNGLE_PYR = 8, SALT_JUNGLE_PYR = 14357619;
    public static final int SP_SWAMP_HUT = 28, SEP_SWAMP_HUT = 8, SALT_SWAMP_HUT = 14357620;
    public static final int SP_TREASURE = 10, SEP_TREASURE = 3, SALT_TREASURE = 10387320;
    public static final int SP_DESERT_WELL = 18, SEP_DESERT_WELL = 6, SALT_DESERT_WELL = 942512;
    public static final int SP_END_CITY = 16, SEP_END_CITY = 6, SALT_END_CITY = 10387313;

    public static int[] regionCenter(long seed, int rx, int rz, int spacing, int separation, int salt) {
        long h = Noise.hash2(seed ^ (salt * 0x9E3779B97F4A7C15L), rx, rz);
        int range = Math.max(1, spacing - separation);
        int cx = rx * spacing + (int) Math.floorMod(h, range);
        int cz = rz * spacing + (int) Math.floorMod(h >>> 24, range);
        return new int[]{(cx << 4) + 8, (cz << 4) + 8};
    }

    private static boolean inChunk(Chunk c, int wx, int wz) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        return wx >= bx0 && wx < bx0 + 16 && wz >= bz0 && wz < bz0 + 16;
    }

    private static void sSet(Chunk c, int wx, int y, int wz, int id, int meta) {
        if (y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) return;
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        if (lx < 0 || lx >= 16 || lz < 0 || lz >= 16) return;
        c.set(lx, y, lz, id);
        c.setMeta(lx, y, lz, meta);
    }

    private static void sFill(Chunk c, int x0, int y0, int z0, int x1, int y1, int z1, int id, int meta) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        int sx0 = Math.max(bx0, Math.min(x0, x1)), sx1 = Math.min(bx0 + 15, Math.max(x0, x1));
        int sz0 = Math.max(bz0, Math.min(z0, z1)), sz1 = Math.min(bz0 + 15, Math.max(z0, z1));
        if (sx0 > sx1 || sz0 > sz1) return;
        int sy0 = Math.max(Chunk.MIN_Y + 1, Math.min(y0, y1)), sy1 = Math.min(Chunk.MAX_Y - 2, Math.max(y0, y1));
        for (int z = sz0; z <= sz1; z++) {
            for (int x = sx0; x <= sx1; x++) {
                for (int y = sy0; y <= sy1; y++) {
                    c.set(x - bx0, y, z - bz0, id);
                    if (meta != 0) c.setMeta(x - bx0, y, z - bz0, meta);
                }
            }
        }
    }

    private static void sClear(Chunk c, int x0, int y0, int z0, int x1, int y1, int z1) {
        sFill(c, x0, y0, z0, x1, y1, z1, Block.AIR, 0);
    }

    private static void beardifyColumn(Chunk c, int wx, int floorY, int wz, int fillBlock, int clearAbove) {
        if (!inChunk(c, wx, wz)) return;
        int lx = wx - (c.cx << 4), lz = wz - (c.cz << 4);
        for (int y = floorY; y >= Math.max(Chunk.MIN_Y + 1, floorY - 12); y--) {
            int cur = c.get(lx, y, lz);
            if (cur == Block.AIR || cur == Block.WATER || Block.replaceable[cur]) {
                c.set(lx, y, lz, fillBlock);
            } else if (y < floorY - 1) {
                break;
            }
        }
        int topClear = Math.min(Chunk.MAX_Y - 2, floorY + clearAbove);
        boolean underwater = (floorY < WorldGen.SEA_LEVEL)
                && (Block.hasWater(c.get(lx, Math.min(Chunk.MAX_Y - 1, topClear + 1), lz))
                    || Block.hasWater(c.get(lx, Math.min(Chunk.MAX_Y - 1, floorY + 1), lz)));
        for (int y = floorY + 1; y <= topClear; y++) {
            if (underwater && y <= WorldGen.SEA_LEVEL) {
                c.set(lx, y, lz, Block.WATER);
            } else if (!Block.hasWater(c.get(lx, y, lz))) {
                c.set(lx, y, lz, Block.AIR);
            }
        }
    }

    private static void beardifyPad(Chunk c, int x0, int y, int z0, int x1, int z1, int fillBlock, int clearH) {
        int bx0 = c.cx << 4, bz0 = c.cz << 4;
        int sx0 = Math.max(bx0, x0), sx1 = Math.min(bx0 + 15, x1);
        int sz0 = Math.max(bz0, z0), sz1 = Math.min(bz0 + 15, z1);
        for (int z = sz0; z <= sz1; z++) {
            for (int x = sx0; x <= sx1; x++) {
                beardifyColumn(c, x, y, z, fillBlock, clearH);
            }
        }
    }

    private static void addLootChest(Chunk c, int wx, int y, int wz, int meta, int table) {
        if (!inChunk(c, wx, wz) || y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) return;
        sSet(c, wx, y, wz, Block.CHEST, meta);
        if (c.pendingLootChests == null) c.pendingLootChests = new ArrayList<>();
        c.pendingLootChests.add(new int[]{wx, y, wz, table});
    }

    private static void addMobVillager(Chunk c, int wx, int y, int wz, int prof, int vBiome, int jx, int jy, int jz, boolean zombie) {
        if (!inChunk(c, wx, wz)) return;
        if (c.pendingVillagers == null) c.pendingVillagers = new ArrayList<>();
        c.pendingVillagers.add(new int[]{wx, y, wz, prof, vBiome, jx, jy, jz, zombie ? 1 : 0});
    }

    private static void addStructureMob(Chunk c, int wx, int y, int wz, int mobType) {
        if (!inChunk(c, wx, wz) || y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) return;
        if (c.pendingStructureMobs == null) c.pendingStructureMobs = new ArrayList<>();
        c.pendingStructureMobs.add(new int[]{wx, y, wz, mobType});
    }

    // ------------------------------------------------------------------ Overworld Entry Point
    public static void stampOverworld(WorldGen gen, Chunk c) {
        if (!gen.generateStructures) return;
        long seed = gen.seed();
        int midX = (c.cx << 4) + 8, midZ = (c.cz << 4) + 8;

        // 1. Official 1.21.1 5-biome NBT Villages (preserving exact WorldGen.villageInRegion coordinates)
        int vrx = Math.floorDiv(c.cx, 32), vrz = Math.floorDiv(c.cz, 32);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] v = gen.villageInRegion(vrx + dx, vrz + dz);
                if (v != null && Math.abs(midX - v[0]) <= 64 && Math.abs(midZ - v[2]) <= 64) {
                    VillageGen.stampVillage(gen, c, v[0], v[1], v[2], v[3]);
                }
            }
        }

        if (gen.worldType == 1) return;

        // 2. Desert Pyramid
        int prx = Math.floorDiv(c.cx, SP_PYRAMID), prz = Math.floorDiv(c.cz, SP_PYRAMID);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] p = desertPyramidAtRegion(gen, prx + dx, prz + dz);
                if (p != null && Math.abs(midX - p[0]) <= 22 && Math.abs(midZ - p[2]) <= 22) {
                    stampDesertPyramid(c, p[0], p[1], p[2], seed);
                }
            }
        }

        // 3. Igloo (50% with hidden basement laboratory + Villager & Zombie Villager behind Iron Bars)
        int irx = Math.floorDiv(c.cx, SP_IGLOO), irz = Math.floorDiv(c.cz, SP_IGLOO);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] ig = iglooAtRegion(gen, irx + dx, irz + dz);
                if (ig != null && Math.abs(midX - ig[0]) <= 16 && Math.abs(midZ - ig[2]) <= 16) {
                    stampIgloo(c, ig[0], ig[1], ig[2], seed);
                }
            }
        }

        // 4. Shipwreck (Ocean / Deep Ocean / Beach)
        int srx = Math.floorDiv(c.cx, SP_SHIP), srz = Math.floorDiv(c.cz, SP_SHIP);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] sh = shipwreckAtRegion(gen, srx + dx, srz + dz);
                if (sh != null && Math.abs(midX - sh[0]) <= 18 && Math.abs(midZ - sh[2]) <= 18) {
                    stampShipwreck(c, sh[0], sh[1], sh[2], seed);
                }
            }
        }

        // 5. Ruined Portals (Overworld)
        int rpx = Math.floorDiv(c.cx, SP_PORTAL_SP), rpz = Math.floorDiv(c.cz, SP_PORTAL_SP);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] rp = ruinedPortalOverworld(gen, rpx + dx, rpz + dz);
                if (rp != null && Math.abs(midX - rp[0]) <= 16 && Math.abs(midZ - rp[2]) <= 16) {
                    stampRuinedPortal(c, rp[0], rp[1], rp[2], seed, false);
                }
            }
        }

        // 6. Mineshafts (underground corridor crossings w/ fences, planks, rail, cobweb, chest)
        int mrx = Math.floorDiv(c.cx, SP_MINE), mrz = Math.floorDiv(c.cz, SP_MINE);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] ms = mineshaftAtRegion(gen, mrx + dx, mrz + dz);
                if (ms != null && Math.abs(midX - ms[0]) <= 30 && Math.abs(midZ - ms[2]) <= 30) {
                    stampMineshaft(c, ms[0], ms[1], ms[2], seed);
                }
            }
        }

        // 7. Monster Rooms (local-to-chunk 7x5x7 dungeons at underground caves)
        stampMonsterRoom(c, seed);

        // 8. Strongholds (multi-room complex: Portal Room + Corridors + Library + Prison)
        for (int[] sh : gen.strongholdLocations()) {
            if (Math.abs(midX - sh[0]) <= 36 && Math.abs(midZ - sh[2]) <= 36) {
                stampStronghold(c, sh[0], sh[1], sh[2], seed);
            }
        }

        // 9. Pillager Outpost
        int orx = Math.floorDiv(c.cx, SP_OUTPOST), orz = Math.floorDiv(c.cz, SP_OUTPOST);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] op = pillagerOutpostAtRegion(gen, orx + dx, orz + dz);
                if (op != null && Math.abs(midX - op[0]) <= 18 && Math.abs(midZ - op[2]) <= 18) {
                    stampPillagerOutpost(c, op[0], op[1], op[2], seed);
                }
            }
        }

        // 10. Jungle Pyramid
        int jrx = Math.floorDiv(c.cx, SP_JUNGLE_PYR), jrz = Math.floorDiv(c.cz, SP_JUNGLE_PYR);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] jp = junglePyramidAtRegion(gen, jrx + dx, jrz + dz);
                if (jp != null && Math.abs(midX - jp[0]) <= 18 && Math.abs(midZ - jp[2]) <= 18) {
                    stampJunglePyramid(c, jp[0], jp[1], jp[2], seed);
                }
            }
        }

        // 11. Swamp Hut
        int hrx = Math.floorDiv(c.cx, SP_SWAMP_HUT), hrz = Math.floorDiv(c.cz, SP_SWAMP_HUT);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] sw = swampHutAtRegion(gen, hrx + dx, hrz + dz);
                if (sw != null && Math.abs(midX - sw[0]) <= 14 && Math.abs(midZ - sw[2]) <= 14) {
                    stampSwampHut(c, sw[0], sw[1], sw[2]);
                }
            }
        }

        // 12. Buried Treasure
        int trx = Math.floorDiv(c.cx, SP_TREASURE), trz = Math.floorDiv(c.cz, SP_TREASURE);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] tr = buriedTreasureAtRegion(gen, trx + dx, trz + dz);
                if (tr != null && Math.abs(midX - tr[0]) <= 10 && Math.abs(midZ - tr[2]) <= 10) {
                    stampBuriedTreasure(c, tr[0], tr[1], tr[2]);
                }
            }
        }

        // 13. Desert Well
        int wrx = Math.floorDiv(c.cx, SP_DESERT_WELL), wrz = Math.floorDiv(c.cz, SP_DESERT_WELL);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] dw = desertWellAtRegion(gen, wrx + dx, wrz + dz);
                if (dw != null && Math.abs(midX - dw[0]) <= 12 && Math.abs(midZ - dw[2]) <= 12) {
                    stampDesertWell(c, dw[0], dw[1], dw[2]);
                }
            }
        }

        for (int rx=Math.floorDiv(c.cx-3,30);rx<=Math.floorDiv(c.cx+3,30);rx++)
            for (int rz=Math.floorDiv(c.cz-3,30);rz<=Math.floorDiv(c.cz+3,30);rz++) {
                int[] trial=trialAt(gen,rx,rz);
                if (trial!=null && Math.abs(midX-trial[0])<=48 && Math.abs(midZ-trial[2])<=32)
                    stampTrial(c,trial[0],trial[1],trial[2],seed);
            }
    }

    private static int[] trialAt(WorldGen gen, int rx, int rz) {
        int[] p = regionCenter(gen.seed(), rx, rz, 30, 8, 719034);
        int y = -36 + (int) Math.floorMod(Noise.hash2(gen.seed(), rx, rz), 18);
        if (gen.undergroundBiome(p[0], y, p[1], gen.biomeAt(p[0], p[1])) == WorldGen.BIOME_DEEP_DARK) return null;
        int mx = Math.floorDiv(p[0] >> 4, SP_MINE), mz = Math.floorDiv(p[1] >> 4, SP_MINE);
        int[] mine = mineshaftAtRegion(gen, mx, mz);
        if (mine != null && Math.abs(mine[0] - p[0]) < 30 && Math.abs(mine[2] - p[1]) < 30
                && Math.abs(mine[1] - y) < 11) return null;
        return new int[]{p[0], y, p[1]};
    }

    static final int SUPPLIES = 101, ARROWS = 102;

    private static void stocked(Chunk c,int x,int y,int z,int id,int meta,int contents) {
        if (!inChunk(c,x,z)) return;
        sSet(c,x,y,z,id,meta);
        if (c.pendingLootChests==null) c.pendingLootChests=new ArrayList<>();
        c.pendingLootChests.add(new int[]{x,y,z,contents});
    }

    static void stampTrial(Chunk c,int x,int y,int z,long seed) {
        int wing = (Noise.hash2(seed,x,z)&1)==0 ? 1 : -1;
        int brick=Block.TUFF_BRICKS, copper=Block.CUT_COPPER, green=Block.OXIDIZED_COPPER;
        // Vaulted central gallery, with supply bays and skylights of copper mesh.
        sFill(c,x-19,y-2,z-6,x+19,y+9,z+6,brick,0);
        sClear(c,x-18,y,z-5,x+18,y+8,z+5);
        for(int i=-18;i<=18;i++) {
            for(int side:new int[]{-1,1}) {
                sSet(c,x+i,y-1,z+side*3,copper,0);
                if(i%6==0) {
                    sFill(c,x+i,y,z+side*5,x+i,y+7,z+side*5,green,0);
                    sSet(c,x+i,y+3,z+side*5,Block.COPPER_BULB,1);
                    sSet(c,x+i,y+7,z+side*4,brick,0);
                }
            }
            if(i%6==0) sFill(c,x+i,y+8,z-4,x+i,y+8,z+4,Block.COPPER_GRATE,0);
        }
        for(int side:new int[]{-1,1}) {
            stocked(c,x+side*9,y,z-4*wing,Block.BARREL,0,SUPPLIES);
            sSet(c,x+side*8,y,z-4*wing,Block.DECORATED_POT,0);
        }
        for(int room=-1;room<=1;room++) {
            int a=x+room*27,b=z+(room==0?wing*17:0),r=room==0?10:9,h=room==0?13:10;
            sFill(c,a-r,y-2,b-r,a+r,y+h,b+r,brick,0);
            sClear(c,a-r+1,y,b-r+1,a+r-1,y+h-1,b+r-1);
            for(int side:new int[]{-1,1}) {
                for(int d=-r+1;d<r;d++) {
                    sSet(c,a+d,y-1,b+side*(r-2),green,0);
                    sSet(c,a+side*(r-2),y-1,b+d,green,0);
                    sSet(c,a+d,y+5,b+side*r,copper,0);
                    sSet(c,a+side*r,y+5,b+d,copper,0);
                }
                for(int t:new int[]{-1,1}) {
                    int px=a+side*5,pz=b+t*5;
                    sFill(c,px,y,pz,px,y+h-1,pz,green,0);
                    for(int k=2;k<h;k+=5) sSet(c,px,y+k,pz,Block.COPPER_BULB,1);
                    sFill(c,px-1,y+h-2,pz-1,px+1,y+h-2,pz+1,copper,0);
                    if(room<0) sFill(c,px-1,y,pz-1,px+1,y+1,pz+1,brick,0);
                }
                if(room>=0) {
                    int ledge=b+side*(r-2);
                    sFill(c,a-6,y+3,ledge-1,a+6,y+3,ledge+1,Block.COPPER_GRATE,0);
                    for(int k=0;k<4;k++)sSet(c,a+side*3,y+k,b+side*(r-7+k),brick,0);
                }
            }
            int face=room==0?wing:-1;
            sSet(c,a,y,b,Block.TRIAL_SPAWNER,0);
            sSet(c,a,y,b+face*(r-1),copper,0);
            sSet(c,a,y+1,b+face*(r-1),Block.VAULT,(face<0?1:0)|(room==0?8:0));
            if(room==0) {
                sFill(c,x-3,y-1,z+wing*6,x+3,y+5,z+wing*6,green,0);
                sClear(c,x-2,y,z+wing*5,x+2,y+4,z+wing*5);
                sClear(c,x-2,y,z+wing*6,x+2,y+4,z+wing*6);
            } else {
                for(int d=18;d<=19;d++) sClear(c,x+room*d,y,z-2,x+room*d,y+4,z+2);
            }
        }
        sClear(c,x-2,y,z+wing*7,x+2,y+4,z+wing*7);
        sFill(c,x-2,y-1,z+wing*7,x+2,y-1,z+wing*7,copper,0);
    }

    // ------------------------------------------------------------------ End Entry Point
    public static void stampEnd(WorldGen gen, Chunk c) {
        if (!gen.generateStructures) return;
        int midX = (c.cx << 4) + 8, midZ = (c.cz << 4) + 8;
        int erx = Math.floorDiv(c.cx, SP_END_CITY), erz = Math.floorDiv(c.cz, SP_END_CITY);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] ec = endCityAtRegion(gen, erx + dx, erz + dz);
                if (ec != null && Math.abs(midX - ec[0]) <= 36 && Math.abs(midZ - ec[2]) <= 36) {
                    stampEndCity(c, ec[0], ec[1], ec[2]);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Nether Entry Point
    public static void stampNether(WorldGen gen, Chunk c) {
        if (!gen.generateStructures) return;
        long seed = gen.seed();
        int midX = (c.cx << 4) + 8, midZ = (c.cz << 4) + 8;

        int frx = Math.floorDiv(c.cx, SP_FORTRESS), frz = Math.floorDiv(c.cz, SP_FORTRESS);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] ft = fortressAtRegion(seed, frx + dx, frz + dz);
                if (Math.abs(midX - ft[0]) <= 34 && Math.abs(midZ - ft[2]) <= 34) {
                    stampNetherFortress(c, ft[0], ft[1], ft[2], seed);
                }
            }
        }

        int brx = Math.floorDiv(c.cx, SP_BASTION), brz = Math.floorDiv(c.cz, SP_BASTION);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] ba = bastionAtRegion(gen, brx + dx, brz + dz);
                if (ba != null && Math.abs(midX - ba[0]) <= 28 && Math.abs(midZ - ba[2]) <= 28) {
                    stampBastion(c, ba[0], ba[1], ba[2], seed);
                }
            }
        }

        int rpx = Math.floorDiv(c.cx, SP_PORTAL_SP), rpz = Math.floorDiv(c.cz, SP_PORTAL_SP);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int[] rp = regionCenter(seed, rpx + dx, rpz + dz, SP_PORTAL_SP, SEP_PORTAL, SALT_PORTAL ^ 0x4E74);
                if (Math.abs(midX - rp[0]) <= 16 && Math.abs(midZ - rp[1]) <= 16) {
                    stampRuinedPortal(c, rp[0], 42, rp[1], seed, true);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Locate Support
    public static int[] findNearest(WorldGen gen, String what, int wx, int wz, int dim) {
        if (!gen.generateStructures || (dim == 0 && gen.worldType == 1 && !"village".equals(what))) return null;
        long seed = gen.seed();
        if (dim == 0) {
            switch (what) {
                case "village": return gen.findNearestVillage(wx, wz);
                case "stronghold": return gen.findNearestStronghold(wx, wz);
                case "desert_pyramid": case "pyramid": case "temple":
                    return scanGrid(gen, wx, wz, SP_PYRAMID, 12, (rx, rz) -> desertPyramidAtRegion(gen, rx, rz));
                case "igloo":
                    return scanGrid(gen, wx, wz, SP_IGLOO, 12, (rx, rz) -> iglooAtRegion(gen, rx, rz));
                case "shipwreck":
                    return scanGrid(gen, wx, wz, SP_SHIP, 10, (rx, rz) -> shipwreckAtRegion(gen, rx, rz));
                case "ruined_portal":
                    return scanGrid(gen, wx, wz, SP_PORTAL_SP, 8, (rx, rz) -> ruinedPortalOverworld(gen, rx, rz));
                case "trial_chambers": case "trial_chamber":
                    return scanGrid(gen, wx, wz, 30, 8, (rx, rz) -> trialAt(gen, rx, rz));
                case "mineshaft":
                    return scanGrid(gen, wx, wz, SP_MINE, 8, (rx, rz) -> mineshaftAtRegion(gen, rx, rz));
                case "pillager_outpost": case "outpost":
                    return scanGrid(gen, wx, wz, SP_OUTPOST, 12, (rx, rz) -> pillagerOutpostAtRegion(gen, rx, rz));
                case "jungle_pyramid": case "jungle_temple":
                    return scanGrid(gen, wx, wz, SP_JUNGLE_PYR, 20, (rx, rz) -> junglePyramidAtRegion(gen, rx, rz));
                case "swamp_hut": case "witch_hut":
                    return scanGrid(gen, wx, wz, SP_SWAMP_HUT, 20, (rx, rz) -> swampHutAtRegion(gen, rx, rz));
                case "buried_treasure":
                    return scanGrid(gen, wx, wz, SP_TREASURE, 20, (rx, rz) -> buriedTreasureAtRegion(gen, rx, rz));
                case "desert_well":
                    return scanGrid(gen, wx, wz, SP_DESERT_WELL, 18, (rx, rz) -> desertWellAtRegion(gen, rx, rz));
                default: return null;
            }
        } else if (dim == 1) {
            switch (what) {
                case "fortress": case "nether_fortress":
                    return scanGrid(gen, wx, wz, SP_FORTRESS, 8, (rx, rz) -> fortressAtRegion(seed, rx, rz));
                case "bastion": case "bastion_remnant":
                    return scanGrid(gen, wx, wz, SP_BASTION, 8, (rx, rz) -> bastionAtRegion(gen, rx, rz));
                case "ruined_portal":
                    return scanGrid(gen, wx, wz, SP_PORTAL_SP, 8, (rx, rz) -> {
                        int[] p = regionCenter(seed, rx, rz, SP_PORTAL_SP, SEP_PORTAL, SALT_PORTAL ^ 0x4E74);
                        return new int[]{p[0], 42, p[1]};
                    });
                default: return null;
            }
        } else if (dim == 2) {
            if (what.equals("end_city")) {
                return scanGrid(gen, wx, wz, SP_END_CITY, 16, (rx, rz) -> endCityAtRegion(gen, rx, rz));
            }
        }
        return null;
    }

    interface RegionProbe { int[] at(int rx, int rz); }

    static int[] scanGrid(WorldGen gen, int wx, int wz, int spacing, int maxR, RegionProbe probe) {
        int rcx = Math.floorDiv(wx >> 4, spacing);
        int rcz = Math.floorDiv(wz >> 4, spacing);
        int[] best = null;
        long bestD2 = Long.MAX_VALUE;
        for (int dr = 0; dr <= maxR; dr++) {
            for (int dz = -dr; dz <= dr; dz++) {
                for (int dx = -dr; dx <= dr; dx++) {
                    if (Math.abs(dx) != dr && Math.abs(dz) != dr) continue;
                    int[] pos = probe.at(rcx + dx, rcz + dz);
                    if (pos == null) continue;
                    long d2 = (long) (pos[0] - wx) * (pos[0] - wx) + (long) (pos[2] - wz) * (pos[2] - wz);
                    if (d2 < bestD2) { bestD2 = d2; best = pos; }
                }
            }
            // The first occupied ring can contain a farther site than a neighbouring region.
            long width = spacing * 16L;
            long border = Math.min(Math.min(wx - (rcx - dr) * width, (rcx + dr + 1) * width - wx),
                    Math.min(wz - (rcz - dr) * width, (rcz + dr + 1) * width - wz));
            if (best != null && bestD2 <= border * border) break;
        }
        return best;
    }

    // ------------------------------------------------------------------ Region Queries
    private static int[] desertPyramidAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_PYRAMID, SEP_PYRAMID, SALT_PYRAMID);
        if (gen.biomeAt(c[0], c[1]) != WorldGen.BIOME_DESERT) return null;
        int y = gen.heightAt(c[0], c[1]);
        if (y < WorldGen.SEA_LEVEL + 1 || y > 105) return null;
        return new int[]{c[0], y, c[1]};
    }

    private static int[] iglooAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_IGLOO, SEP_IGLOO, SALT_IGLOO);
        int b = gen.biomeAt(c[0], c[1]);
        if (b != WorldGen.BIOME_SNOWY_PLAINS
                && b != WorldGen.BIOME_SNOWY_TAIGA && b != WorldGen.BIOME_GROVE) return null;
        int y = gen.heightAt(c[0], c[1]);
        if (y < WorldGen.SEA_LEVEL + 2 || y > 110) return null;
        return new int[]{c[0], y, c[1]};
    }

    private static int[] shipwreckAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_SHIP, SEP_SHIP, SALT_SHIP);
        int b = gen.biomeAt(c[0], c[1]);
        if (b != WorldGen.BIOME_OCEAN && b != WorldGen.BIOME_DEEP_OCEAN && b != WorldGen.BIOME_BEACH
                && b != WorldGen.BIOME_COLD_OCEAN && b != WorldGen.BIOME_DEEP_COLD_OCEAN
                && b != WorldGen.BIOME_LUKEWARM_OCEAN && b != WorldGen.BIOME_DEEP_LUKEWARM_OCEAN
                && b != WorldGen.BIOME_FROZEN_OCEAN && b != WorldGen.BIOME_DEEP_FROZEN_OCEAN
                && b != WorldGen.BIOME_WARM_OCEAN && b != WorldGen.BIOME_SNOWY_BEACH) return null;
        int y = Math.min(WorldGen.SEA_LEVEL - 1, gen.heightAt(c[0], c[1]));
        if (b == WorldGen.BIOME_BEACH || b == WorldGen.BIOME_SNOWY_BEACH) y = gen.heightAt(c[0], c[1]) - 1;
        return new int[]{c[0], Math.max(36, y), c[1]};
    }

    private static int[] ruinedPortalOverworld(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_PORTAL_SP, SEP_PORTAL, SALT_PORTAL);
        int b = gen.biomeAt(c[0], c[1]);
        if (b == WorldGen.BIOME_OCEAN || b == WorldGen.BIOME_DEEP_OCEAN) return null;
        int y = gen.heightAt(c[0], c[1]);
        return new int[]{c[0], y, c[1]};
    }

    private static int[] mineshaftAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_MINE, SEP_MINE, SALT_MINE);
        long h = Noise.hash2(gen.seed() ^ 0xAA14357L, rx, rz);
        if ((h & 3) != 0) return null;
        int y = -28 + (int) Math.floorMod(h >>> 8, 56);
        return new int[]{c[0], y, c[1]};
    }

    private static int[] fortressAtRegion(long seed, int rx, int rz) {
        int[] c = regionCenter(seed, rx, rz, SP_FORTRESS, SEP_FORTRESS, SALT_FORTRESS);
        return new int[]{c[0], 54, c[1]};
    }

    private static int[] bastionAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_BASTION, SEP_BASTION, SALT_BASTION);
        if (gen.netherBiomeAt(c[0], c[1]) == WorldGen.BIOME_BASALT_DELTAS) return null;
        int[] fortress = fortressAtRegion(gen.seed(), rx, rz);
        if (Math.abs(fortress[0] - c[0]) < 64 && Math.abs(fortress[2] - c[1]) < 64) return null;
        return new int[]{c[0], 46, c[1]};
    }

    // ------------------------------------------------------------------ 1. Desert Pyramid
    private static void stampDesertPyramid(Chunk c, int px, int py, int pz, long seed) {
        beardifyPad(c, px - 10, py, pz - 10, px + 10, pz + 10, Block.SANDSTONE, 14);
        // 21x21 stepped sandstone pyramid (y..y+10)
        for (int step = 0; step <= 9; step++) {
            int r = 10 - step;
            int y = py + step;
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    boolean edge = Math.abs(dx) == r || Math.abs(dz) == r;
                    int mat = edge ? Block.SANDSTONE : (step == 0 ? Block.SANDSTONE : Block.AIR);
                    if (step == 0 && Math.abs(dx) <= 4 && Math.abs(dz) <= 4) {
                        mat = ((Math.abs(dx) == Math.abs(dz) || dx == 0 || dz == 0) ? Block.ORANGE_TERRACOTTA : Block.SANDSTONE);
                    }
                    sSet(c, px + dx, y, pz + dz, mat, 0);
                }
            }
        }
        sSet(c, px, py, pz, Block.BLUE_TERRACOTTA, 0);
        // Twin front towers (+Z)
        for (int side : new int[]{-8, 8}) {
            sFill(c, px + side - 2, py, pz - 10, px + side + 2, py + 11, pz - 6, Block.SANDSTONE, 0);
            sClear(c, px + side - 1, py + 1, pz - 9, px + side + 1, py + 9, pz - 7);
            sSet(c, px + side, py + 4, pz - 10, Block.ORANGE_TERRACOTTA, 0);
            sSet(c, px + side, py + 6, pz - 10, Block.CHISELED_SANDSTONE, 0);
        }
        for(int side:new int[]{-1,1}) {
            int tower=px+side*8;
            for(int k=0;k<4;k++) {
                sSet(c,tower-1,py+3+k,pz-10,Block.ORANGE_TERRACOTTA,0);
                sSet(c,tower+1,py+3+k,pz-10,Block.ORANGE_TERRACOTTA,0);
            }
            sFill(c,tower-1,py+12,pz-9,tower+1,py+12,pz-7,Block.SANDSTONE_SLAB,0);
            sClear(c,tower-1,py+1,pz-6,tower+1,py+3,pz-5);
        }
        // Front doorway
        sClear(c, px - 1, py + 1, pz - 10, px + 1, py + 3, pz - 8);
        // Archaeology suspicious sand corner
        sSet(c, px + 6, py, pz - 6, Block.SUSPICIOUS_SAND, 0);
        sSet(c, px + 5, py, pz - 6, Block.SUSPICIOUS_SAND, 0);

        // Secret TNT trap chamber below center (py - 11 .. py - 1)
        sFill(c, px - 4, py - 13, pz - 4, px + 4, py - 1, pz + 4, Block.SANDSTONE, 0);
        sClear(c, px - 1, py - 10, pz - 1, px + 1, py - 1, pz + 1); // vertical drop shaft
        sClear(c, px - 3, py - 10, pz - 3, px + 3, py - 6, pz + 3); // loot room
        sSet(c, px, py - 10, pz, Block.STONE_PRESSURE_PLATE, 0);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                sSet(c, px + dx, py - 11, pz + dz, Block.SMOOTH_SANDSTONE, 0);
                sSet(c, px + dx, py - 12, pz + dz, Block.TNT, 0);
            }
        }
        addLootChest(c, px + 2, py - 10, pz, 0, LOOT_PYRAMID);
        addLootChest(c, px - 2, py - 10, pz, 0, LOOT_PYRAMID);
        addLootChest(c, px, py - 10, pz + 2, 0, LOOT_PYRAMID);
        addLootChest(c, px, py - 10, pz - 2, 0, LOOT_PYRAMID);
    }

    // Helper mapping cleanly to Block.SMOOTH_SANDSTONE
    private static int CUT_SANDSTONE_OR_SMOOTH() { return Block.SMOOTH_SANDSTONE; }

    // ------------------------------------------------------------------ 2. Igloo + 50% Basement Lab
    private static void stampIgloo(Chunk c, int ix, int iy, int iz, long seed) {
        beardifyPad(c, ix - 4, iy - 1, iz - 4, ix + 4, iz + 5, Block.SNOW_BLOCK, 5);
        for (int dy = 0; dy <= 4; dy++) {
            int rad = (dy <= 2) ? 4 : (dy == 3 ? 3 : 2);
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= rad + 0.35 && d >= rad - 1.0) sSet(c, ix + dx, iy + dy, iz + dz, Block.SNOW_BLOCK, 0);
                    else if (d < rad - 1.0) sSet(c, ix + dx, iy + dy, iz + dz, Block.AIR, 0);
                }
            }
        }
        sFill(c, ix - 3, iy - 1, iz - 3, ix + 3, iy - 1, iz + 3, Block.SNOW_BLOCK, 0);
        // Entrance & windows
        sFill(c, ix - 1, iy, iz + 4, ix + 1, iy + 2, iz + 5, Block.SNOW_BLOCK, 0);
        sClear(c, ix, iy, iz + 3, ix, iy + 1, iz + 5);
        sSet(c, ix - 4, iy + 1, iz, Block.ICE, 0);
        sSet(c, ix + 4, iy + 1, iz, Block.ICE, 0);
        sSet(c, ix - 2, iy, iz - 1, Block.RED_BED, 0);
        sSet(c, ix - 2, iy, iz - 2, Block.RED_BED, 4);
        sSet(c, ix + 2, iy, iz - 2, Block.FURNACE, 0);
        sSet(c, ix + 2, iy, iz - 1, Block.CRAFTING_TABLE, 0);
        sSet(c, ix, iy + 2, iz - 2, Block.TORCH, 0);

        sFill(c,ix-1,iy-1,iz+4,ix+1,iy-1,iz+6,Block.SNOW_BLOCK,0);
        for(int k=4;k<=6;k++){
            for(int dx:new int[]{-1,1}) sFill(c,ix+dx,iy,iz+k,ix+dx,iy+1,iz+k,Block.SNOW_BLOCK,0);
            sSet(c,ix,iy+2,iz+k,Block.SNOW_BLOCK,0);
            sClear(c,ix,iy,iz+k,ix,iy+1,iz+k);
        }
        long h = Noise.hash2(seed ^ 0x19100L, ix, iz);
        if ((h & 1L) == 0L) {
            // Hidden Basement Laboratory (-1 .. -12)
            sSet(c, ix, iy - 1, iz, Block.OAK_TRAPDOOR, 8);
            sFill(c, ix - 1, iy - 12, iz - 1, ix + 1, iy - 2, iz + 1, Block.STONE_BRICKS, 0);
            sFill(c, ix - 3, iy - 12, iz - 6, ix + 3, iy - 8, iz + 1, Block.STONE_BRICKS, 0);
            sClear(c, ix - 2, iy - 11, iz - 5, ix + 2, iy - 9, iz);
            for (int y = iy - 11; y <= iy - 2; y++) {
                sSet(c, ix, y, iz, Block.LADDER, 0);
            }
            sSet(c, ix - 2, iy - 11, iz - 2, Block.BREWING_STAND, 0);
            addLootChest(c, ix + 2, iy - 11, iz - 2, 0, LOOT_IGLOO);
            sSet(c, ix, iy - 9, iz - 3, Block.TORCH, 0);
            // Iron Bars jail cell at Z = -4..-5
            for (int dx = -2; dx <= 2; dx++) {
                sSet(c, ix + dx, iy - 11, iz - 4, Block.IRON_BARS, 0);
                sSet(c, ix + dx, iy - 10, iz - 4, Block.IRON_BARS, 0);
            }
            sSet(c, ix, iy - 11, iz - 5, Block.STONE_BRICKS, 0);
            sSet(c, ix, iy - 10, iz - 5, Block.STONE_BRICKS, 0);
            sSet(c, ix, iy - 11, iz - 4, Block.STONE_BRICKS, 0);
            sSet(c, ix, iy - 10, iz - 4, Block.STONE_BRICKS, 0);
            addMobVillager(c, ix - 1, iy - 11, iz - 5, VillagerTrades.PROF_CLERIC, VillagerTrades.BIOME_SNOW, ix, iy - 11, iz - 5, false);
            addMobVillager(c, ix + 2, iy - 11, iz - 5, VillagerTrades.PROF_CLERIC, VillagerTrades.BIOME_SNOW, ix, iy - 11, iz - 5, true);
        }
    }

    // ------------------------------------------------------------------ 3. Ruined Portal
    private static void stampRuinedPortal(Chunk c, int rx, int ry, int rz, long seed, boolean nether) {
        beardifyPad(c, rx - 4, ry - 1, rz - 4, rx + 4, rz + 4, nether ? Block.NETHERRACK : Block.STONE_BRICKS, 8);
        Random r = new Random(Noise.hash2(seed ^ 0x9077A1L, rx, rz));
        for (int dz = -4; dz <= 4; dz++) {
            for (int dx = -4; dx <= 4; dx++) {
                if (dx * dx + dz * dz <= 18 && r.nextFloat() < 0.72f) {
                    int b = (r.nextFloat() < 0.25f) ? Block.MAGMA_BLOCK : Block.NETHERRACK;
                    sSet(c, rx + dx, ry - 1, rz + dz, b, 0);
                    if (r.nextFloat() < 0.08f) sSet(c, rx + dx, ry - 1, rz + dz, (!nether && ry <= WorldGen.SEA_LEVEL + 4) ? Block.MAGMA_BLOCK : Block.LAVA, 0);
                }
            }
        }
        // Stone brick ruined base
        for (int dx = -2; dx <= 2; dx++) {
            sSet(c, rx + dx, ry, rz, Block.STONE_BRICKS, 0);
            sSet(c, rx + dx, ry, rz + 1, r.nextBoolean() ? Block.MOSSY_COBBLE : Block.STONE_BRICKS, 0);
        }
        for(int k=-3;k<=3;k++){
            sSet(c,rx+k,ry-1,rz+2,Math.abs(k)==2?Block.MAGMA_BLOCK:Block.NETHERRACK,0);
            if(Math.abs(k)==3) sFill(c,rx+k,ry,rz-1,rx+k,ry+2,rz-1,Block.STONE_BRICKS,0);
        }
        // Broken Obsidian + Crying Obsidian frame
        for (int x = -1; x <= 2; x++) {
            sSet(c, rx + x, ry, rz, r.nextFloat() < 0.25f ? Block.CRYING_OBSIDIAN : Block.OBSIDIAN, 0);
        }
        for (int oy = 1; oy <= 4; oy++) {
            sSet(c, rx - 1, ry + oy, rz, r.nextFloat() < 0.3f ? Block.CRYING_OBSIDIAN : Block.OBSIDIAN, 0);
            if (oy <= 3) sSet(c, rx + 2, ry + oy, rz, r.nextFloat() < 0.3f ? Block.CRYING_OBSIDIAN : Block.OBSIDIAN, 0);
        }
        sSet(c, rx, ry + 4, rz, Block.OBSIDIAN, 0);
        sSet(c, rx - 1, ry + 5, rz, Block.GOLD_BLOCK, 0);
        addLootChest(c, rx - 3, ry, rz + 1, 0, LOOT_RUINED_PORTAL);
    }

    // ------------------------------------------------------------------ 4. Shipwreck
    private static void stampShipwreck(Chunk c, int sx, int sy, int sz, long seed) {
        // 15x7 oak/spruce hull along Z axis
        for (int dz = -7; dz <= 7; dz++) {
            int halfW = (Math.abs(dz) >= 6) ? 1 : (Math.abs(dz) >= 4 ? 2 : 3);
            for (int dx = -halfW; dx <= halfW; dx++) {
                sSet(c, sx + dx, sy, sz + dz, Block.SPRUCE_LOG, 0);
                boolean rim = (Math.abs(dx) == halfW || Math.abs(dz) == 7);
                for (int dy = 1; dy <= (rim ? 3 : 2); dy++) {
                    if (rim) sSet(c, sx + dx, sy + dy, sz + dz, Block.OAK_PLANKS, 0);
                    else sSet(c, sx + dx, sy + dy, sz + dz, (sy + dy <= WorldGen.SEA_LEVEL) ? Block.WATER : Block.AIR, 0);
                }
                sSet(c, sx + dx, sy + 3, sz + dz, Block.OAK_PLANKS, 0); // main deck
                if (rim) sSet(c, sx + dx, sy + 4, sz + dz, Block.OAK_FENCE, 0);
            }
        }
        // Stern cabin at Z = -4..-6
        sFill(c, sx - 2, sy + 4, sz - 6, sx + 2, sy + 6, sz - 3, Block.OAK_PLANKS, 0);
        sFill(c, sx - 1, sy + 4, sz - 5, sx + 1, sy + 5, sz - 4, (sy + 5 <= WorldGen.SEA_LEVEL) ? Block.WATER : Block.AIR, 0);
        sSet(c, sx, sy + 4, sz - 3, Block.OAK_DOOR, 0);
        sSet(c, sx, sy + 5, sz - 3, Block.OAK_DOOR, 8);
        // Mainmast
        for (int dy = 1; dy <= 10; dy++) sSet(c, sx, sy + dy, sz + 1, Block.SPRUCE_LOG, 0);
        for (int dx = -2; dx <= 2; dx++) sSet(c, sx + dx, sy + 8, sz + 2, Block.WOOL, 0);
        for (int dx = -2; dx <= 2; dx++) sSet(c, sx + dx, sy + 7, sz + 2, Block.WOOL, 0);
        for(int side:new int[]{-1,1}) {
            sSet(c,sx+2*side,sy+5,sz-4,Block.OAK_FENCE,0);
            sFill(c,sx+3*side,sy+4,sz-2,sx+3*side,sy+4,sz+2,Block.OAK_FENCE,0);
        }
        sSet(c,sx-1,sy+3,sz-1,Block.OAK_TRAPDOOR,8);
        sSet(c,sx-1,sy+2,sz-1,Block.LADDER,2);
        // Chests in hold & cabin
        addLootChest(c, sx, sy + 1, sz - 1, 0, LOOT_SHIPWRECK);
        addLootChest(c, sx + 1, sy + 4, sz - 5, 0, LOOT_SHIPWRECK);
    }

    // ------------------------------------------------------------------ 5. Mineshaft
    private static void stampMineshaft(Chunk c, int mx, int my, int mz, long seed) {
        Random r = new Random(Noise.hash2(seed ^ 0x514231L, mx, mz));
        // Central dirt hub (7x5x7)
        sFill(c, mx - 3, my - 1, mz - 3, mx + 3, my - 1, mz + 3, Block.DIRT, 0);
        sClear(c, mx - 2, my, mz - 2, mx + 2, my + 3, mz + 2);
        // NS & EW galleries (+/- 20 blocks)
        for (int k = -20; k <= 20; k++) {
            // X corridor
            sSet(c, mx + k, my - 1, mz - 1, Block.OAK_PLANKS, 0);
            sSet(c, mx + k, my - 1, mz, Block.OAK_PLANKS, 0);
            sSet(c, mx + k, my - 1, mz + 1, Block.OAK_PLANKS, 0);
            sClear(c, mx + k, my, mz - 1, mx + k, my + 2, mz + 1);
            if (Math.abs(k) > 2) sSet(c, mx + k, my, mz, Block.RAIL, 1);
            if (Math.floorMod(k, 4) == 0 && Math.abs(k) > 2) {
                sSet(c, mx + k, my, mz - 1, Block.OAK_FENCE, 0);
                sSet(c, mx + k, my + 1, mz - 1, Block.OAK_FENCE, 0);
                sSet(c, mx + k, my, mz + 1, Block.OAK_FENCE, 0);
                sSet(c, mx + k, my + 1, mz + 1, Block.OAK_FENCE, 0);
                for (int dz = -1; dz <= 1; dz++) sSet(c, mx + k, my + 2, mz + dz, Block.OAK_PLANKS, 0);
                sSet(c, mx + k, my + 1, mz, Block.TORCH, 0);
            } else if (r.nextFloat() < 0.08f) {
                sSet(c, mx + k, my + 2, mz + (r.nextBoolean() ? 1 : -1), Block.COBWEB, 0);
            }
            // Z corridor
            sSet(c, mx - 1, my - 1, mz + k, Block.OAK_PLANKS, 0);
            sSet(c, mx, my - 1, mz + k, Block.OAK_PLANKS, 0);
            sSet(c, mx + 1, my - 1, mz + k, Block.OAK_PLANKS, 0);
            sClear(c, mx - 1, my, mz + k, mx + 1, my + 2, mz + k);
            if (Math.abs(k) > 2) sSet(c, mx, my, mz + k, Block.RAIL, 0);
            if (Math.floorMod(k, 4) == 0 && Math.abs(k) > 2) {
                sSet(c, mx - 1, my, mz + k, Block.OAK_FENCE, 0);
                sSet(c, mx - 1, my + 1, mz + k, Block.OAK_FENCE, 0);
                sSet(c, mx + 1, my, mz + k, Block.OAK_FENCE, 0);
                sSet(c, mx + 1, my + 1, mz + k, Block.OAK_FENCE, 0);
                for (int dx = -1; dx <= 1; dx++) sSet(c, mx + dx, my + 2, mz + k, Block.OAK_PLANKS, 0);
            }
        }
        for(int side:new int[]{-1,1}) {
            int x=mx+side*10;
            sFill(c,x-1,my-1,mz-14,x+1,my-1,mz+14,Block.OAK_PLANKS,0);
            sClear(c,x-1,my,mz-14,x+1,my+2,mz+14);
            for(int k=-12;k<=12;k+=6) if(k!=0) {
                for(int dx:new int[]{-1,1}) sFill(c,x+dx,my,mz+k,x+dx,my+1,mz+k,Block.OAK_FENCE,0);
                sFill(c,x-1,my+2,mz+k,x+1,my+2,mz+k,Block.OAK_PLANKS,0);
            }
            sSet(c,x,my,mz+side*13,Block.SPAWNER,MobRegistry.CAVE_SPIDER);
            for(int k=7;k<12;k++)sSet(c,x+r.nextInt(3)-1,my+r.nextInt(2),mz+side*k,Block.COBWEB,0);
        }
        addLootChest(c, mx + 14, my, mz + 1, 0, LOOT_MINESHAFT);
        addLootChest(c, mx - 14, my, mz - 1, 0, LOOT_MINESHAFT);
    }

    // ------------------------------------------------------------------ 6. Monster Room (Dungeon)
    private static void stampMonsterRoom(Chunk c, long seed) {
        long h = Noise.hash2(seed ^ 0xD099E09L, c.cx, c.cz);
        if (Math.floorMod(h, 14) != 0) return;
        Random r = new Random(h);
        int dy = -38 + r.nextInt(76);
        int lx = 7, lz = 7;
        // Must have stone/deepslate wall and some nearby open rock/cave
        if (c.get(lx, dy, lz) == Block.AIR) return;
        for (int oy = -1; oy <= 3; oy++) {
            for (int oz = -3; oz <= 3; oz++) {
                for (int ox = -3; ox <= 3; ox++) {
                    boolean shell = (ox == -3 || ox == 3 || oz == -3 || oz == 3 || oy == -1 || oy == 3);
                    if (shell) {
                        c.set(lx + ox, dy + oy, lz + oz, (oy == -1 && r.nextFloat() < 0.65f) ? Block.MOSSY_COBBLE : Block.COBBLESTONE);
                    } else {
                        c.set(lx + ox, dy + oy, lz + oz, Block.AIR);
                    }
                }
            }
        }
        for(int i=-2;i<=2;i++) for(int j=-2;j<=2;j++)
            if(r.nextBoolean()) c.set(lx+i,dy-1,lz+j,Block.MOSSY_COBBLE);
        c.set(lx, dy, lz, Block.SPAWNER);
        int[] species = {MobRegistry.ZOMBIE, MobRegistry.SKELETON, MobRegistry.SPIDER, MobRegistry.ZOMBIE};
        c.setMeta(lx, dy, lz, species[(int) ((h >>> 9) & 3)]);
        int wx = (c.cx << 4) + lx, wz = (c.cz << 4) + lz;
        addLootChest(c, wx - 2, dy, wz - 2, 0, LOOT_DUNGEON);
        if (r.nextBoolean()) addLootChest(c, wx + 2, dy, wz + 2, 0, LOOT_DUNGEON);
    }

    // ------------------------------------------------------------------ 7. Stronghold Complex
    private static void stampStronghold(Chunk c, int sx, int sy, int sz, long seed) {
        Random r = new Random(seed ^ (sx * 31L) ^ 0xE9DF7A3EL);
        // A. Portal Room (11x8x11 centered at sx, sy, sz)
        for (int oy = -1; oy <= 6; oy++) {
            for (int oz = -5; oz <= 5; oz++) {
                for (int ox = -5; ox <= 5; ox++) {
                    boolean shell = (ox == -5 || ox == 5 || oz == -5 || oz == 5 || oy == -1 || oy == 6);
                    int mat = r.nextInt(5) == 0 ? Block.MOSSY_COBBLE : Block.STONE_BRICKS;
                    sSet(c, sx + ox, sy + oy, sz + oz, shell ? mat : Block.AIR, 0);
                }
            }
        }
        for (int s = -1; s <= 1; s++) sSet(c, sx + s, sy, sz + 3, Block.STONE_BRICKS, 0);
        sSet(c, sx, sy + 1, sz + 3, Block.SPAWNER, MobRegistry.SILVERFISH); // Silverfish spawner on portal stairs
        for (int oz = -1; oz <= 1; oz++) {
            for (int ox = -1; ox <= 1; ox++) {
                sSet(c, sx + ox, sy, sz + oz, Block.STONE_BRICKS, 0);
                sSet(c, sx + ox, sy + 1, sz + oz, Block.LAVA, 0);
            }
        }
        for (int k = -1; k <= 1; k++) {
            sSet(c, sx + k, sy + 2, sz - 2, Block.END_PORTAL_FRAME, (k == 0) ? 4 : 0);
            sSet(c, sx + k, sy + 2, sz + 2, Block.END_PORTAL_FRAME, (k == 1) ? 4 : 0);
            sSet(c, sx - 2, sy + 2, sz + k, Block.END_PORTAL_FRAME, 0);
            sSet(c, sx + 2, sy + 2, sz + k, Block.END_PORTAL_FRAME, 0);
        }
        for(int side:new int[]{-1,1}) {
            sFill(c,sx+side*4,sy,sz-2,sx+side*4,sy,sz+2,Block.LAVA,0);
            sFill(c,sx+side*3,sy+1,sz-2,sx+side*3,sy+1,sz+2,Block.STONE_BRICKS,0);
        }
        for (int oz = -3; oz <= 3; oz += 2) {
            sSet(c, sx - 5, sy + 2, sz + oz, Block.IRON_BARS, 0);
            sSet(c, sx + 5, sy + 2, sz + oz, Block.IRON_BARS, 0);
        }
        sSet(c, sx - 4, sy + 3, sz - 4, Block.TORCH, 0);
        sSet(c, sx + 4, sy + 3, sz - 4, Block.TORCH, 0);
        sSet(c, sx - 4, sy + 3, sz + 4, Block.TORCH, 0);
        sSet(c, sx + 4, sy + 3, sz + 4, Block.TORCH, 0);

        // B. Connecting North Corridor (Z = +6 .. +15) -> Prison Wing
        for (int dz = 5; dz <= 16; dz++) {
            for (int oy = -1; oy <= 4; oy++) {
                for (int ox = -2; ox <= 2; ox++) {
                    boolean sh = (ox == -2 || ox == 2 || oy == -1 || oy == 4);
                    sSet(c, sx + ox, sy + oy, sz + dz, sh ? Block.STONE_BRICKS : Block.AIR, 0);
                }
            }
        }
        sSet(c, sx, sy, sz + 5, Block.AIR, 0);
        sSet(c, sx, sy + 1, sz + 5, Block.AIR, 0);
        sSet(c, sx, sy, sz + 6, Block.IRON_DOOR, 0);
        sSet(c, sx, sy + 1, sz + 6, Block.IRON_DOOR, 8);
        sSet(c, sx - 1, sy + 1, sz + 7, Block.STONE_BUTTON, 4);
        // Prison cells alongside corridor
        for (int dz = 8; dz <= 14; dz += 3) {
            for (int side : new int[]{-3, 3}) {
                int xMin = side < 0 ? (sx - 5) : (sx + 2);
                int xMax = side < 0 ? (sx - 2) : (sx + 5);
                sFill(c, xMin, sy - 1, sz + dz - 1, xMax, sy + 3, sz + dz + 2, Block.STONE_BRICKS, 0);
                sClear(c, xMin + 1, sy, sz + dz, xMax - 1, sy + 2, sz + dz + 1);
                sSet(c, sx + (side < 0 ? -2 : 2), sy, sz + dz, Block.IRON_DOOR, 2);
                sSet(c, sx + (side < 0 ? -2 : 2), sy + 1, sz + dz, Block.IRON_DOOR, 10);
                sSet(c, sx + (side < 0 ? -2 : 2), sy + 1, sz + dz + 1, Block.IRON_BARS, 0);
            }
        }
        addLootChest(c, sx, sy, sz + 15, 0, LOOT_STRONGHOLD);

        // C. West Library Wing (X = -17 .. -6, Z = -5 .. +5)
        for (int oy = -1; oy <= 7; oy++) {
            for (int oz = -5; oz <= 5; oz++) {
                for (int ox = -17; ox <= -6; ox++) {
                    boolean sh = (ox == -17 || ox == -6 || oz == -5 || oz == 5 || oy == -1 || oy == 7);
                    sSet(c, sx + ox, sy + oy, sz + oz, sh ? Block.STONE_BRICKS : Block.AIR, 0);
                }
            }
        }
        sClear(c, sx - 6, sy, sz - 1, sx - 5, sy + 2, sz + 1);
        for (int oz : new int[]{-3, 3}) {
            for (int ox = -15; ox <= -8; ox++) {
                for (int oy = 0; oy <= 2; oy++) sSet(c, sx + ox, sy + oy, sz + oz, Block.BOOKSHELF, 0);
                if (ox % 3 == 0) sSet(c, sx + ox, sy + 3, sz + oz, Block.TORCH, 0);
            }
        }
        // Second balcony oak planks + chests
        sFill(c, sx - 16, sy + 3, sz - 4, sx - 8, sy + 3, sz - 3, Block.OAK_PLANKS, 0);
        sSet(c, sx - 11, sy + 5, sz, Block.OAK_FENCE, 0);
        sSet(c, sx - 11, sy + 4, sz, Block.OAK_FENCE, 0);
        sSet(c, sx - 11, sy, sz, Block.LECTERN, 0);
        sSet(c, sx - 15, sy + 2, sz - 2, Block.COBWEB, 0);
        addLootChest(c, sx - 15, sy, sz, 0, LOOT_STRONGHOLD);
        addLootChest(c, sx - 15, sy + 4, sz - 4, 0, LOOT_STRONGHOLD);
    }

    // ------------------------------------------------------------------ 8. Nether Fortress
    private static void stampNetherFortress(Chunk c, int fx, int fy, int fz, long seed) {
        // Viaduct corridors + pillars down
        for (int k = -24; k <= 24; k++) {
            for (int w = -2; w <= 2; w++) {
                sSet(c, fx + k, fy, fz + w, Block.NETHER_BRICKS, 0);
                sClear(c, fx + k, fy + 1, fz + w, fx + k, fy + 5, fz + w);
                if (Math.abs(w) == 2 && (Math.abs(k) & 1) == 0) sSet(c, fx + k, fy + 1, fz + w, Block.NETHER_BRICKS, 0);
                sSet(c, fx + w, fy, fz + k, Block.NETHER_BRICKS, 0);
                sClear(c, fx + w, fy + 1, fz + k, fx + w, fy + 5, fz + k);
                if (Math.abs(w) == 2 && (Math.abs(k) & 1) == 0) sSet(c, fx + w, fy + 1, fz + k, Block.NETHER_BRICKS, 0);
            }
            if (Math.floorMod(k, 10) == 0) {
                for (int px = -1; px <= 1; px++) {
                    for (int pz = -1; pz <= 1; pz++) {
                        for (int py = fy - 1; py >= 20; py--) sSet(c, fx + k + px, py, fz + pz, Block.NETHER_BRICKS, 0);
                        for (int py = fy - 1; py >= 20; py--) sSet(c, fx + px, py, fz + k + pz, Block.NETHER_BRICKS, 0);
                    }
                }
            }
        }
        // Central covered intersection
        sFill(c, fx - 4, fy, fz - 4, fx + 4, fy + 5, fz + 4, Block.NETHER_BRICKS, 0);
        sClear(c, fx - 3, fy + 1, fz - 3, fx + 3, fy + 4, fz + 3);
        sClear(c, fx - 2, fy + 1, fz - 4, fx + 2, fy + 3, fz + 4);
        sClear(c, fx - 4, fy + 1, fz - 2, fx + 4, fy + 3, fz + 2);
        // Blaze Spawner tower at North (fx, fy, fz - 16)
        sFill(c, fx - 4, fy, fz - 20, fx + 4, fy + 1, fz - 12, Block.NETHER_BRICKS, 0);
        sClear(c, fx - 3, fy + 2, fz - 19, fx + 3, fy + 6, fz - 13);
        sSet(c, fx, fy + 2, fz - 16, Block.SPAWNER, MobRegistry.BLAZE);
        for(int side:new int[]{-1,1}) {
            for(int k=7;k<=13;k++){
                sSet(c,fx+side,fy,fz+k,Block.SOUL_SAND,0);
                sSet(c,fx+side,fy+1,fz+k,Block.NETHER_WART_CROP,k%4);
                sSet(c,fx+side*2,fy+1,fz+k,Block.NETHER_BRICK_FENCE,0);
            }
            sFill(c,fx+side*4,fy+2,fz-20,fx+side*4,fy+3,fz-12,Block.NETHER_BRICK_FENCE,0);
            addStructureMob(c,fx+side,fy+1,fz-8,MobRegistry.WITHER_SKELETON);
        }
        addLootChest(c, fx + 3, fy + 1, fz - 3, 0, LOOT_FORTRESS);
        addLootChest(c, fx - 3, fy + 1, fz + 3, 0, LOOT_FORTRESS);
    }

    // ------------------------------------------------------------------ 9. Bastion Remnant
    private static void stampBastion(Chunk c, int bx, int by, int bz, long seed) {
        Random r = new Random(seed ^ (bx * 17L) ^ 0xBA57109L);
        for (int oy = 0; oy <= 16; oy++) {
            for (int dz = -11; dz <= 11; dz++) {
                for (int dx = -11; dx <= 11; dx++) {
                    boolean wall = (Math.abs(dx) >= 9 || Math.abs(dz) >= 9);
                    if (oy == 0 || wall) {
                        int b = (oy == 16 && (Math.abs(dx) + Math.abs(dz)) % 2 == 0) ? Block.AIR
                                : (r.nextFloat() < 0.25f ? Block.BASALT : Block.BLACKSTONE);
                        sSet(c, bx + dx, by + oy, bz + dz, b, 0);
                    } else if (oy < 15) {
                        sSet(c, bx + dx, by + oy, bz + dz, Block.AIR, 0);
                    }
                }
            }
        }
        // Central Gold Vault + Magma floor
        sFill(c, bx - 4, by + 1, bz - 4, bx + 4, by + 1, bz + 4, Block.BLACKSTONE, 0);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                sSet(c, bx + dx, by + 2, bz + dz, Block.GOLD_BLOCK, 0);
            }
        }
        sSet(c, bx, by + 3, bz, Block.GOLD_BLOCK, 0);
        sSet(c, bx - 5, by + 1, bz - 5, Block.MAGMA_BLOCK, 0);
        sSet(c, bx + 5, by + 1, bz + 5, Block.MAGMA_BLOCK, 0);
        // Rampart walkway
        sFill(c, bx - 8, by + 8, bz - 8, bx + 8, by + 8, bz - 6, Block.BLACKSTONE, 0);
        sSet(c, bx, by + 9, bz - 7, Block.SOUL_LANTERN, 0);
        for(int side:new int[]{-1,1}) {
            addStructureMob(c,bx+side*3,by+2,bz+2,MobRegistry.PIGLIN_BRUTE);
            addStructureMob(c,bx+side*5,by+9,bz-7,MobRegistry.PIGLIN);
            for(int k=0;k<7;k++)sSet(c,bx+side*4,by+2+k,bz-k,Block.BLACKSTONE,0);
        }
        addLootChest(c, bx + 3, by + 2, bz, 0, LOOT_BASTION);
        addLootChest(c, bx - 3, by + 9, bz - 7, 0, LOOT_BASTION);
    }

    // ------------------------------------------------------------------ 10. Full 5-Biome Village
    private static void stampVillage(WorldGen gen, Chunk c, int vx, int vy, int vz, int biome) {
        boolean desert = (biome == WorldGen.BIOME_DESERT);
        boolean savanna = (biome == WorldGen.BIOME_SAVANNA);
        boolean taiga = (biome == WorldGen.BIOME_TAIGA || biome == WorldGen.BIOME_OLD_GROWTH_TAIGA);
        boolean snowy = (biome == WorldGen.BIOME_SNOWY_PLAINS);

        int pathBlock = desert ? Block.SMOOTH_SANDSTONE : Block.DIRT_PATH;
        int wall = desert ? Block.SANDSTONE : (savanna ? Block.TERRACOTTA : Block.OAK_PLANKS);
        int log = desert ? Block.CHISELED_SANDSTONE : (savanna ? Block.ACACIA_LOG : ((taiga || snowy) ? Block.SPRUCE_LOG : Block.OAK_LOG));
        int planks = desert ? Block.SMOOTH_SANDSTONE : (savanna ? Block.ACACIA_PLANKS : ((taiga || snowy) ? Block.SPRUCE_PLANKS : Block.OAK_PLANKS));
        int foundation = desert ? Block.SANDSTONE : Block.COBBLESTONE;
        int roof = desert ? Block.SMOOTH_SANDSTONE : (savanna ? Block.ACACIA_PLANKS : ((taiga || snowy) ? Block.SPRUCE_PLANKS : Block.COBBLESTONE));
        int vBiome = VillagerTrades.biomeOutfitFromWorldBiome(biome);

        // Town Square & Cross Roads + Lamp posts
        for (int dx = -16; dx <= 16; dx++) {
            for (int w = -1; w <= 1; w++) {
                beardifyColumn(c, vx + dx, vy, vz + w, foundation, 5);
                sSet(c, vx + dx, vy, vz + w, pathBlock, 0);
                beardifyColumn(c, vx + w, vy, vz + dx, foundation, 5);
                sSet(c, vx + w, vy, vz + dx, pathBlock, 0);
            }
        }
        beardifyPad(c, vx - 3, vy, vz - 3, vx + 3, vz + 3, foundation, 6);
        sFill(c, vx - 2, vy, vz - 2, vx + 2, vy, vz + 2, Block.COBBLESTONE, 0);
        // Meeting Bell & Fountain Post
        sSet(c, vx, vy + 1, vz, Block.COBBLESTONE, 0);
        sSet(c, vx, vy + 2, vz, log, 0);
        sSet(c, vx, vy + 3, vz, log, 0);
        sSet(c, vx + 1, vy + 3, vz, log, 0);
        sSet(c, vx + 1, vy + 2, vz, Block.BELL, 0);
        sSet(c, vx, vy + 4, vz, Block.LANTERN, 0);
        sSet(c, vx - 3, vy + 1, vz - 3, log, 0);
        sSet(c, vx - 3, vy + 2, vz - 3, Block.TORCH, 0);

        // House 1: Smithy + Loot Chest + Blast Furnace (NE)
        buildHouse(c, vx + 6, vy, vz - 12, 7, 4, 6, foundation, log, planks, wall, roof, Block.GLASS, Block.OAK_DOOR);
        sSet(c, vx + 7, vy + 1, vz - 11, Block.BLAST_FURNACE, 0);
        sSet(c, vx + 8, vy + 1, vz - 11, Block.SMITHING_TABLE, 0);
        addLootChest(c, vx + 11, vy + 1, vz - 11, 0, LOOT_DEFAULT);
        addMobVillager(c, vx + 9, vy + 1, vz - 9, VillagerTrades.PROF_ARMORER, vBiome, vx + 7, vy + 1, vz - 11, false);

        // House 2: Library + Lectern + Bookshelves (NW)
        buildHouse(c, vx - 13, vy, vz - 12, 7, 4, 6, foundation, log, planks, wall, roof, Block.GLASS, Block.OAK_DOOR);
        sSet(c, vx - 10, vy + 1, vz - 10, Block.LECTERN, 0);
        sSet(c, vx - 12, vy + 1, vz - 11, Block.BOOKSHELF, 0);
        sSet(c, vx - 12, vy + 2, vz - 11, Block.BOOKSHELF, 0);
        addMobVillager(c, vx - 9, vy + 1, vz - 9, VillagerTrades.PROF_LIBRARIAN, vBiome, vx - 10, vy + 1, vz - 10, false);

        // House 3: Farmhouse + Bed + Composter (SW)
        buildHouse(c, vx - 13, vy, vz + 6, 7, 4, 6, foundation, log, planks, wall, roof, Block.GLASS, Block.OAK_DOOR);
        sSet(c, vx - 12, vy + 1, vz + 8, Block.RED_BED, 0);
        sSet(c, vx - 12, vy + 1, vz + 9, Block.RED_BED, 8);
        sSet(c, vx - 8, vy + 1, vz + 10, Block.COMPOSTER, 3);
        addMobVillager(c, vx - 10, vy + 1, vz + 8, VillagerTrades.PROF_FARMER, vBiome, vx - 8, vy + 1, vz + 10, false);

        // Crop plots (SE)
        beardifyPad(c, vx + 5, vy, vz + 4, vx + 13, vz + 10, Block.DIRT, 5);
        for (int dz = 5; dz <= 9; dz++) {
            for (int dx = 6; dx <= 12; dx++) {
                if (dx == 9) sSet(c, vx + dx, vy, vz + dz, Block.WATER, 0);
                else {
                    sSet(c, vx + dx, vy, vz + dz, Block.FARMLAND, 7);
                    int crop = (dz % 3 == 0) ? Block.CARROT_CROP : (dz % 3 == 1 ? Block.POTATO_CROP : Block.WHEAT_CROP);
                    sSet(c, vx + dx, vy + 1, vz + dz, crop, 3);
                }
            }
        }
        sSet(c, vx + 5, vy + 1, vz + 5, Block.HAY_BLOCK, 0);
        sSet(c, vx + 5, vy + 1, vz + 6, Block.COMPOSTER, 4);
        addMobVillager(c, vx + 7, vy + 1, vz + 7, VillagerTrades.PROF_BUTCHER, vBiome, vx + 5, vy + 1, vz + 6, false);
        addMobVillager(c, vx + 2, vy + 1, vz + 2, VillagerTrades.PROF_CLERIC, vBiome, vx, vy + 1, vz, false);
        addMobVillager(c, vx - 4, vy + 1, vz + 1, VillagerTrades.PROF_WEAPONSMITH, vBiome, vx + 7, vy + 1, vz - 11, false);
    }

    private static void buildHouse(Chunk c, int x0, int y, int z0, int w, int h, int d,
                                   int foundation, int log, int planks, int wall, int roof, int glass, int door) {
        beardifyPad(c, x0, y, z0, x0 + w - 1, z0 + d - 1, foundation, h + 4);
        sFill(c, x0, y, z0, x0 + w - 1, y, z0 + d - 1, planks, 0);
        for (int oy = 1; oy <= h - 1; oy++) {
            for (int dz = 0; dz < d; dz++) {
                for (int dx = 0; dx < w; dx++) {
                    boolean corner = (dx == 0 || dx == w - 1) && (dz == 0 || dz == d - 1);
                    boolean rim = (dx == 0 || dx == w - 1 || dz == 0 || dz == d - 1);
                    if (!rim) sSet(c, x0 + dx, y + oy, z0 + dz, Block.AIR, 0);
                    else if (corner) sSet(c, x0 + dx, y + oy, z0 + dz, log, 0);
                    else if (oy == 2 && (dx == w / 2 || dz == d / 2)) sSet(c, x0 + dx, y + oy, z0 + dz, glass, 0);
                    else sSet(c, x0 + dx, y + oy, z0 + dz, wall, 0);
                }
            }
        }
        sFill(c, x0, y + h, z0, x0 + w - 1, y + h, z0 + d - 1, roof, 0);
        int doorX = x0 + w / 2;
        sSet(c, doorX, y + 1, z0 + d - 1, door, 0);
        sSet(c, doorX, y + 2, z0 + d - 1, door, 8);
        sSet(c, x0 + 1, y + 3, z0 + 1, Block.TORCH, 0);
    }

    // ------------------------------------------------------------------ 1.21.1 Extra Structures
    private static int[] pillagerOutpostAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_OUTPOST, SEP_OUTPOST, SALT_OUTPOST);
        int b = gen.biomeAt(c[0], c[1]);
        if (b != WorldGen.BIOME_PLAINS && b != WorldGen.BIOME_DESERT && b != WorldGen.BIOME_SAVANNA
                && b != WorldGen.BIOME_TAIGA && b != WorldGen.BIOME_SNOWY_PLAINS
                && b != WorldGen.BIOME_MEADOW && b != WorldGen.BIOME_GROVE && b != WorldGen.BIOME_CHERRY_GROVE) return null;
        int y = gen.heightAt(c[0], c[1]);
        if (y < WorldGen.SEA_LEVEL + 2 || y > 120) return null;
        return new int[]{c[0], y, c[1]};
    }

    private static int[] junglePyramidAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_JUNGLE_PYR, SEP_JUNGLE_PYR, SALT_JUNGLE_PYR);
        int b = gen.biomeAt(c[0], c[1]);
        if (b != WorldGen.BIOME_JUNGLE && b != WorldGen.BIOME_SPARSE_JUNGLE && b != WorldGen.BIOME_BAMBOO_JUNGLE) return null;
        int y = gen.heightAt(c[0], c[1]);
        if (y < WorldGen.SEA_LEVEL + 1 || y > 115) return null;
        return new int[]{c[0], y, c[1]};
    }

    private static int[] swampHutAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_SWAMP_HUT, SEP_SWAMP_HUT, SALT_SWAMP_HUT);
        int b = gen.biomeAt(c[0], c[1]);
        if (b != WorldGen.BIOME_SWAMP) return null;
        int y = Math.max(WorldGen.SEA_LEVEL, gen.heightAt(c[0], c[1]));
        if (y > 85) return null;
        return new int[]{c[0], y, c[1]};
    }

    private static int[] buriedTreasureAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_TREASURE, SEP_TREASURE, SALT_TREASURE);
        int b = gen.biomeAt(c[0], c[1]);
        if (b != WorldGen.BIOME_BEACH && b != WorldGen.BIOME_SNOWY_BEACH) return null;
        int y = gen.heightAt(c[0], c[1]);
        if (y < WorldGen.SEA_LEVEL - 2 || y > 76) return null;
        return new int[]{c[0], y, c[1]};
    }

    private static int[] desertWellAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_DESERT_WELL, SEP_DESERT_WELL, SALT_DESERT_WELL);
        if (gen.biomeAt(c[0], c[1]) != WorldGen.BIOME_DESERT) return null;
        int y = gen.heightAt(c[0], c[1]);
        if (y < WorldGen.SEA_LEVEL + 1 || y > 105) return null;
        return new int[]{c[0], y, c[1]};
    }

    private static int[] endCityAtRegion(WorldGen gen, int rx, int rz) {
        int[] c = regionCenter(gen.seed(), rx, rz, SP_END_CITY, SEP_END_CITY, SALT_END_CITY);
        if (Math.hypot(c[0], c[1]) < 960.0) return null;
        int top = gen.endIslandTopAt(c[0], c[1]);
        if (top < 50) return null;
        return new int[]{c[0], top, c[1]};
    }

    private static void stampPillagerOutpost(Chunk c, int wx, int wy, int wz, long seed) {
        beardifyPad(c, wx - 5, wy, wz - 5, wx + 5, wz + 5, Block.COBBLESTONE, 14);
        // Stone foundation room (9x9)
        for (int dy = 0; dy <= 3; dy++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dx = -4; dx <= 4; dx++) {
                    boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                    boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                    int id;
                    if (dy == 0) id = Block.COBBLESTONE;
                    else if (corner) id = Block.DARK_OAK_LOG;
                    else if (edge) {
                        if (dy <= 2 && dx == 0 && dz == 4) id = Block.AIR;
                        else id = ((dx + dy + dz) & 3) == 0 ? Block.MOSSY_COBBLE : Block.COBBLESTONE;
                    } else id = Block.AIR;
                    sSet(c, wx + dx, wy + dy, wz + dz, id, 0);
                }
            }
        }
        // Timber watchtower body (wy+4 .. wy+9)
        sFill(c, wx - 4, wy + 4, wz - 4, wx + 4, wy + 4, wz + 4, Block.BIRCH_PLANKS, 0);
        for (int dy = 5; dy <= 8; dy++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dx = -4; dx <= 4; dx++) {
                    boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                    boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                    int id = corner ? Block.DARK_OAK_LOG
                            : (edge ? (dy == 6 && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) ? Block.OAK_FENCE : Block.DARK_OAK_LOG) : Block.AIR);
                    if (edge && !corner && dy != 6) id = Block.SPRUCE_PLANKS;
                    sSet(c, wx + dx, wy + dy, wz + dz, id, 0);
                }
            }
        }
        // Top floor + chest + pyramid tent roof
        sFill(c, wx - 5, wy + 9, wz - 5, wx + 5, wy + 9, wz + 5, Block.BIRCH_PLANKS, 0);
        for (int dz = -5; dz <= 5; dz++) {
            for (int dx = -5; dx <= 5; dx++) {
                if (Math.abs(dx) == 5 || Math.abs(dz) == 5) {
                    sSet(c, wx + dx, wy + 10, wz + dz, Block.OAK_FENCE, 0);
                }
            }
        }
        for (int r = 0; r <= 3; r++) {
            int hr = 4 - r;
            int mat = (r & 1) == 0 ? Block.DARK_OAK_LOG : Block.SPRUCE_PLANKS;
            for (int dz = -hr; dz <= hr; dz++) {
                for (int dx = -hr; dx <= hr; dx++) {
                    if (Math.abs(dx) == hr || Math.abs(dz) == hr || r == 3) {
                        sSet(c, wx + dx, wy + 11 + r, wz + dz, mat, 0);
                    }
                }
            }
        }
        // Central ladder column & lanterns
        for (int dy = 1; dy <= 9; dy++) {
            sSet(c, wx, wy + dy, wz - 1, Block.SPRUCE_PLANKS, 0);
            sSet(c, wx, wy + dy, wz, Block.LADDER, 1);
        }
        sSet(c, wx + 2, wy + 10, wz + 2, Block.LANTERN, 0);
        sSet(c, wx - 2, wy + 10, wz - 2, Block.LANTERN, 0);
        addLootChest(c, wx + 2, wy + 10, wz - 2, 0, LOOT_OUTPOST);

        beardifyPad(c,wx-10,wy,wz-2,wx-6,wz+2,Block.COBBLESTONE,5);
        for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++){
            if(Math.max(Math.abs(i),Math.abs(j))==2)
                sFill(c,wx-8+i,wy+1,wz+j,wx-8+i,wy+3,wz+j,Block.OAK_FENCE,0);
            sSet(c,wx-8+i,wy+4,wz+j,Block.OAK_PLANKS,0);
        }
        addStructureMob(c,wx-8,wy+1,wz,MobRegistry.IRON_GOLEM);
        // Nearby target dummy
        sSet(c, wx + 7, wy + 1, wz, Block.OAK_FENCE, 0);
        sSet(c, wx + 7, wy + 2, wz, Block.HAY_BLOCK, 0);
        sSet(c, wx + 7, wy + 3, wz, Block.TARGET, 0);

        addStructureMob(c, wx, wy + 10, wz + 2, MobRegistry.PILLAGER);
        addStructureMob(c, wx - 6, wy + 1, wz+3, MobRegistry.PILLAGER);
        addStructureMob(c, wx + 5, wy + 1, wz + 5, MobRegistry.PILLAGER);
    }

    private static void stampJunglePyramid(Chunk c, int wx, int wy, int wz, long seed) {
        Random r = new Random(Noise.hash2(seed ^ 0x4A554E47L, wx, wz));
        beardifyPad(c, wx - 7, wy, wz - 7, wx + 7, wz + 7, Block.MOSSY_COBBLE, 12);
        for (int tier = 0; tier < 3; tier++) {
            int rad = 7 - tier * 2;
            int y0 = wy + tier * 3, y1 = y0 + 2;
            for (int dy = y0; dy <= y1; dy++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    for (int dx = -rad; dx <= rad; dx++) {
                        boolean rim = Math.abs(dx) == rad || Math.abs(dz) == rad || dy == y1;
                        int id = rim ? (r.nextFloat() < 0.45f ? Block.MOSSY_COBBLE : Block.COBBLESTONE) : Block.AIR;
                        if (dy == wy) id = r.nextFloat() < 0.4f ? Block.MOSSY_COBBLE : Block.COBBLESTONE;
                        sSet(c, wx + dx, dy, wz + dz, id, 0);
                    }
                }
            }
        }
        // Leave headroom under the first terrace and a passage into the stairwell.
        sClear(c,wx-4,wy+2,wz-4,wx+4,wy+3,wz+4);
        sClear(c,wx-1,wy+2,wz+4,wx+1,wy+2,wz+7);
        // Top sanctuary cap + vines + entrance
        sFill(c, wx - 1, wy + 9, wz - 1, wx + 1, wy + 9, wz + 1, Block.CHISELED_STONE_BRICKS, 0);
        sClear(c, wx, wy + 1, wz + 7, wx, wy + 2, wz + 7);
        sClear(c, wx, wy + 1, wz + 5, wx, wy + 2, wz + 5);
        for (int dx = -5; dx <= 5; dx += 3) {
            sSet(c, wx + dx, wy + 2, wz + 8, Block.VINE, 1);
            sSet(c, wx + dx, wy + 2, wz - 8, Block.VINE, 0);
        }
        // Underground vault (wy-3 .. wy-1) + redstone lever mechanism & 2 loot chests
        for (int dy = -3; dy <= -1; dy++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dx = -4; dx <= 4; dx++) {
                    boolean shell = Math.abs(dx) == 4 || Math.abs(dz) == 4 || dy == -3;
                    int id = shell ? Block.MOSSY_COBBLE : Block.AIR;
                    sSet(c, wx + dx, wy + dy, wz + dz, id, 0);
                }
            }
        }
        // Stairs from ground room into vault
        sClear(c, wx - 4, wy, wz - 3, wx - 4, wy, wz - 1);
        sSet(c, wx - 4, wy + 1, wz - 2, Block.TORCH, 0);
        sClear(c,wx,wy-1,wz,wx,wy+2,wz);
        sSet(c,wx,wy-1,wz,Block.LADDER,2);
        sSet(c,wx,wy,wz,Block.LADDER,2);
        for(int side:new int[]{-1,1}) {
            stocked(c,wx+side*3,wy-2,wz,Block.DISPENSER,side<0?5:4,ARROWS);
            sSet(c,wx+side*2,wy-2,wz,Block.STONE_PRESSURE_PLATE,0);
        }
        // Secret lever wall + redstone wiring + sticky piston
        sSet(c, wx + 2, wy - 1, wz + 3, Block.CHISELED_STONE_BRICKS, 0);
        sSet(c, wx + 1, wy - 1, wz + 3, Block.LEVER, 0);
        sSet(c, wx, wy - 1, wz + 3, Block.LEVER, 0);
        sSet(c, wx - 1, wy - 1, wz + 3, Block.LEVER, 0);
        sSet(c, wx + 1, wy - 2, wz + 2, Block.REDSTONE_WIRE, 0);
        sSet(c, wx, wy - 2, wz + 2, Block.REDSTONE_WIRE, 0);
        sSet(c, wx - 1, wy - 2, wz + 2, Block.STICKY_PISTON, 0);
        addLootChest(c, wx + 3, wy - 2, wz - 3, 0, LOOT_JUNGLE_PYRAMID);
        addLootChest(c, wx - 3, wy - 2, wz - 3, 0, LOOT_JUNGLE_PYRAMID);
    }

    private static void stampSwampHut(Chunk c, int wx, int wy, int wz) {
        int floorY = Math.max(WorldGen.SEA_LEVEL + 2, wy + 2);
        for (int lx : new int[]{wx - 3, wx + 3}) {
            for (int lz : new int[]{wz - 3, wz + 3}) {
                for (int y = wy - 5; y <= floorY + 4; y++) sSet(c, lx, y, lz, Block.OAK_LOG, 0);
            }
        }
        sFill(c, wx - 3, floorY, wz - 3, wx + 3, floorY, wz + 3, Block.SPRUCE_PLANKS, 0);
        for (int dy = 1; dy <= 3; dy++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dx = -3; dx <= 3; dx++) {
                    boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                    boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    int id;
                    if (corner) id = Block.OAK_LOG;
                    else if (wall) {
                        if (dy <= 2 && dx == 0 && dz == 3) id = Block.AIR;
                        else if (dy == 2 && (Math.abs(dx) == 3 && dz == 0 || dx == 0 && dz == -3)) id = Block.OAK_FENCE;
                        else id = Block.SPRUCE_PLANKS;
                    } else id = Block.AIR;
                    sSet(c, wx + dx, floorY + dy, wz + dz, id, 0);
                }
            }
        }
        sFill(c, wx - 3, floorY + 4, wz - 3, wx + 3, floorY + 4, wz + 3, Block.SPRUCE_PLANKS, 0);
        // Porch
        sFill(c, wx - 1, floorY, wz + 4, wx + 1, floorY, wz + 4, Block.SPRUCE_PLANKS, 0);
        sSet(c, wx - 1, floorY + 1, wz + 4, Block.OAK_FENCE, 0);
        sSet(c, wx + 1, floorY + 1, wz + 4, Block.OAK_FENCE, 0);
        for(int side:new int[]{-1,1}) {
            sFill(c,wx-4,floorY+4,wz+side*4,wx+4,floorY+4,wz+side*4,Block.SPRUCE_PLANKS,0);
            sFill(c,wx+side*4,floorY+4,wz-3,wx+side*4,floorY+4,wz+3,Block.SPRUCE_PLANKS,0);
            sClear(c,wx+side*3,floorY+2,wz-1,wx+side*3,floorY+2,wz+1);
        }
        // Interior stations & witch + black cat
        sSet(c, wx - 2, floorY + 1, wz - 2, Block.CRAFTING_TABLE, 0);
        sSet(c, wx - 1, floorY + 1, wz - 2, Block.CAULDRON, 2);
        sSet(c, wx + 2, floorY + 1, wz - 2, Block.BREWING_STAND, 0);
        sSet(c, wx + 2, floorY + 1, wz + 2, Block.POPPY, 0);
        addStructureMob(c, wx, floorY + 1, wz, MobRegistry.WITCH);
        addStructureMob(c, wx, floorY + 1, wz + 1, MobRegistry.CAT);
    }

    private static void stampBuriedTreasure(Chunk c, int wx, int wy, int wz) {
        int cy = Math.max(Chunk.MIN_Y + 2, wy - 4);
        sFill(c,wx-1,cy-1,wz-1,wx+1,cy-1,wz+1,Block.SANDSTONE,0);
        for(int k:new int[]{-1,1}) {
            sSet(c,wx+k,cy,wz,Block.SAND,0);
            sSet(c,wx,cy,wz+k,Block.SAND,0);
        }
        addLootChest(c, wx, cy, wz, 0, LOOT_BURIED_TREASURE);
        for (int y = cy + 1; y <= wy; y++) sSet(c, wx, y, wz, Block.SAND, 0);
    }

    private static void stampDesertWell(Chunk c, int wx, int wy, int wz) {
        beardifyPad(c, wx - 2, wy, wz - 2, wx + 2, wz + 2, Block.SANDSTONE, 6);
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                boolean inner = Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && (dx == 0 || dz == 0);
                sSet(c, wx + dx, wy - 1, wz + dz, Block.SANDSTONE, 0);
                if (inner) {
                    sSet(c, wx + dx, wy, wz + dz, Block.WATER, 0);
                    sSet(c, wx + dx, wy + 1, wz + dz, Block.AIR, 0);
                } else {
                    boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    sSet(c, wx + dx, wy, wz + dz, Block.SANDSTONE, 0);
                    if (rim) sSet(c, wx + dx, wy + 1, wz + dz, Block.SANDSTONE, 0);
                }
            }
        }
        // Suspicious sand at well floor
        sSet(c, wx, wy - 1, wz, Block.SUSPICIOUS_SAND, 0);
        sSet(c, wx + 1, wy - 1, wz, Block.SUSPICIOUS_SAND, 0);
        // 4 pillars + roof canopy
        for (int px : new int[]{wx - 1, wx + 1}) {
            for (int pz : new int[]{wz - 1, wz + 1}) {
                sSet(c, px, wy + 1, pz, Block.SANDSTONE, 0);
                sSet(c, px, wy + 2, pz, Block.SANDSTONE, 0);
                sSet(c, px, wy + 3, pz, Block.SANDSTONE, 0);
            }
        }
        sFill(c, wx - 1, wy + 4, wz - 1, wx + 1, wy + 4, wz + 1, Block.SANDSTONE_SLAB, 0);
        sSet(c, wx, wy + 4, wz, Block.CHISELED_SANDSTONE, 0);
    }

    private static void stampEndCity(Chunk c, int wx, int ey, int wz) {
        // Base 7x7 platform
        beardifyPad(c, wx - 3, ey, wz - 3, wx + 3, wz + 3, Block.END_STONE_BRICKS, 22);
        sFill(c, wx - 3, ey, wz - 3, wx + 3, ey, wz + 3, Block.END_STONE_BRICKS, 0);
        for (int dy = 1; dy <= 5; dy++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dx = -3; dx <= 3; dx++) {
                    boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                    int id;
                    if (corner) id = Block.PURPUR_PILLAR;
                    else if (edge) {
                        if (dy <= 2 && dx == 0 && dz == 3) id = Block.AIR;
                        else id = ((dy & 1) == 0) ? Block.PURPUR_BLOCK : Block.END_STONE_BRICKS;
                    } else id = Block.AIR;
                    sSet(c, wx + dx, ey + dy, wz + dz, id, 0);
                }
            }
        }
        // Central tower (ey+6 .. ey+15)
        for (int dy = 6; dy <= 15; dy++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                    int id = corner ? Block.PURPUR_PILLAR
                            : (edge ? (dy % 4 == 2 && (dx == 0 || dz == 0) ? Block.GLASS : Block.PURPUR_BLOCK) : Block.AIR);
                    sSet(c, wx + dx, ey + dy, wz + dz, id, 0);
                }
            }
        }
        // Crown treasure room (ey+16 .. ey+21)
        sFill(c, wx - 4, ey + 16, wz - 4, wx + 4, ey + 16, wz + 4, Block.PURPUR_BLOCK, 0);
        for (int dy = 17; dy <= 20; dy++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dx = -4; dx <= 4; dx++) {
                    boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                    boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                    int id = corner ? Block.PURPUR_PILLAR
                            : (edge ? (dy == 18 && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) ? Block.GLASS : Block.END_STONE_BRICKS) : Block.AIR);
                    sSet(c, wx + dx, ey + dy, wz + dz, id, 0);
                }
            }
        }
        sFill(c, wx - 4, ey + 21, wz - 4, wx + 4, ey + 21, wz + 4, Block.PURPUR_BLOCK, 0);
        sFill(c, wx - 2, ey + 22, wz - 2, wx + 2, ey + 22, wz + 2, Block.PURPUR_PILLAR, 0);
        sSet(c, wx, ey + 23, wz, Block.PURPUR_BLOCK, 0);
        sSet(c, wx, ey + 24, wz, Block.LANTERN, 0);
        // Climbable core + lanterns + 2 End City chests + Shulkers
        for (int dy = 1; dy <= 16; dy++) {
            sSet(c, wx, ey + dy, wz - 1, Block.END_STONE_BRICKS, 0);
            sSet(c, wx, ey + dy, wz, Block.LADDER, 1);
        }
        sSet(c, wx + 2, ey + 17, wz - 2, Block.LANTERN, 0);
        sSet(c, wx - 2, ey + 17, wz + 2, Block.LANTERN, 0);
        addLootChest(c, wx - 3, ey + 17, wz - 3, 0, LOOT_END_CITY);
        addLootChest(c, wx + 3, ey + 17, wz + 3, 0, LOOT_END_CITY);
        addStructureMob(c, wx, ey + 1, wz + 4, MobRegistry.SHULKER);
        addStructureMob(c, wx + 4, ey + 17, wz, MobRegistry.SHULKER);
        addStructureMob(c, wx - 3, ey + 22, wz - 3, MobRegistry.SHULKER);

        for(int k=0;k<=10;k++) {
            sSet(c,wx,ey+9,wz-3-k,Block.PURPUR_BLOCK,0);
            sClear(c,wx,ey+10,wz-3-k,wx,ey+12,wz-3-k);
        }
        sFill(c,wx-3,ey+9,wz-17,wx+3,ey+15,wz-11,Block.END_STONE_BRICKS,0);
        sClear(c,wx-2,ey+10,wz-16,wx+2,ey+14,wz-12);
        sClear(c,wx,ey+10,wz-11,wx,ey+12,wz-11);
        sFill(c,wx-4,ey+15,wz-18,wx+4,ey+15,wz-10,Block.PURPUR_SLAB,0);
        addStructureMob(c,wx,ey+10,wz-15,MobRegistry.SHULKER);
        // End Ship floating next to city pier (+X side: Purpur hull, End Rods, Brewing Stand, Elytra chest & Dragon Head prow!)
        int sx = wx + 18, sy = ey + 21, sz = wz;
        for (int bx = wx + 5; bx <= wx + 11; bx++) {
            sSet(c, bx, ey + 16 + (bx-wx-4)*5/7, wz, Block.PURPUR_BLOCK, 0);
        }
        sFill(c, sx - 6, sy, sz - 2, sx + 5, sy, sz + 2, Block.PURPUR_BLOCK, 0);
        sFill(c, sx - 7, sy + 1, sz - 3, sx + 6, sy + 1, sz + 3, Block.END_STONE_BRICKS, 0);
        sClear(c, sx - 5, sy + 1, sz - 2, sx + 4, sy + 4, sz + 2);
        sFill(c, sx - 6, sy + 2, sz - 3, sx + 5, sy + 2, sz + 3, Block.PURPUR_BLOCK, 0);
        sClear(c, sx - 5, sy + 2, sz - 2, sx + 4, sy + 5, sz + 2);
        // Cabin & mast
        sFill(c, sx - 6, sy + 2, sz - 2, sx - 3, sy + 5, sz + 2, Block.PURPUR_PILLAR, 0);
        sClear(c, sx - 5, sy + 2, sz - 1, sx - 4, sy + 4, sz + 1);
        sSet(c, sx - 3, sy + 2, sz, Block.AIR, 0);
        sSet(c, sx - 3, sy + 3, sz, Block.AIR, 0);
        for (int my = sy + 2; my <= sy + 10; my++) sSet(c, sx, my, sz, Block.PURPUR_PILLAR, 0);
        sSet(c, sx + 1, sy + 9, sz, Block.END_ROD, 0);
        sSet(c, sx - 1, sy + 9, sz, Block.END_ROD, 0);
        // Treasure cabin contents: Healing Brewing Stand + Elytra chest + Dragon Head on bow (+X)
        sSet(c, sx - 5, sy + 2, sz - 1, Block.BREWING_STAND, 0);
        addLootChest(c, sx - 5, sy + 2, sz + 1, 0, LOOT_END_SHIP);
        sSet(c, sx + 6, sy + 2, sz, Block.END_STONE_BRICKS, 0);
        sSet(c, sx + 7, sy + 2, sz, Block.MOB_HEAD, 5 * 20 + 16); // DRAGON_HEAD mounted on bow!
        addStructureMob(c, sx + 1, sy + 2, sz, MobRegistry.SHULKER);
    }
}
