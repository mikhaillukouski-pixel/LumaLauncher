package javacraft;

import java.util.*;

/**
 * Full Java Edition 1.21.1 Redstone Simulation Engine:
 * - Strong vs Weak opaque-block conduction (levels 0..15)
 * - Scheduled tick queue (WorldTickScheduler, 1 RT = 2 game ticks)
 * - Wire clusters with BFS decay & step-up/down connections
 * - Redstone Torch (+ burnout), Repeater (+ side locking), Comparator (Compare/Subtract & Container readout),
 *   Observer (2-tick pulse on BlockState change & piston moves), Pistons & Sticky Pistons
 *   (PistonStructureResolver max 12 blocks, Slime/Honey adhesion, Quasi-Connectivity / BUD, 1-RT block dropping)
 */
public final class Redstone {
    private static final int[][] HDIRS = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}}; // 0=N(-Z), 1=S(+Z), 2=W(-X), 3=E(+X)
    private static final int[][] DIRS6 = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    private static final class ScheduledTick implements Comparable<ScheduledTick> {
        final long executeTick, seq, key;
        final int x, y, z, blockId;

        ScheduledTick(long executeTick, long seq, long key, int x, int y, int z, int blockId) {
            this.executeTick = executeTick;
            this.seq = seq;
            this.key = key;
            this.x = x; this.y = y; this.z = z; this.blockId = blockId;
        }

        @Override
        public int compareTo(ScheduledTick o) {
            int c = Long.compare(this.executeTick, o.executeTick);
            return c != 0 ? c : Long.compare(this.seq, o.seq);
        }
    }

    private final PriorityQueue<ScheduledTick> tickQueue = new PriorityQueue<>();
    private final HashSet<Long> pendingKeys = new HashSet<>();
    private final HashMap<Long, ArrayDeque<Long>> torchToggleHistory = new HashMap<>();
    private final HashSet<Long> burntOutTorches = new HashSet<>();
    private final HashMap<Long, Long> pistonExtendScheduledTick = new HashMap<>();
    private long nextSeq = 1L;
    private int depth = 0;
    public boolean pistonMoving = false;

    public void clear() {
        tickQueue.clear();
        pendingKeys.clear();
        torchToggleHistory.clear();
        burntOutTorches.clear();
        pistonExtendScheduledTick.clear();
        nextSeq = 1L;
        depth = 0;
        pistonMoving = false;
    }

    private static long schedKey(int x, int y, int z, int blockId) {
        return World.blockKey(x, y, z) ^ ((long) blockId * 0x9E3779B97F4A7C15L);
    }

    public void scheduleTick(World w, int x, int y, int z, int blockId, int delayTicks) {
        if (w.generating || pendingKeys.size() > 8192) return;
        long key = schedKey(x, y, z, blockId);
        if (!pendingKeys.add(key)) return;
        tickQueue.add(new ScheduledTick(w.totalTicks + Math.max(1, delayTicks), nextSeq++, key, x, y, z, blockId));
    }

    public void tick(World w, Entities entities) {
        if (tickQueue.isEmpty()) return;
        int budget = 512;
        while (budget-- > 0 && !tickQueue.isEmpty() && tickQueue.peek().executeTick <= w.totalTicks) {
            ScheduledTick st = tickQueue.poll();
            pendingKeys.remove(st.key);
            processScheduledTick(w, st.x, st.y, st.z, st.blockId, entities);
        }
    }

    // ------------------------------------------------------------------ Power Query Model (0..15)
    public static boolean canConnectWire(World w, int x, int y, int z) {
        int id = w.getBlock(x, y, z);
        return id == Block.REDSTONE_WIRE || id == Block.REDSTONE_BLOCK || id == Block.LEVER
                || Block.isButton(id) || Block.isPressurePlate(id)
                || Block.isRedstoneTorch(id) || Block.isRepeater(id) || Block.isComparator(id)
                || Block.isObserver(id) || Block.isPiston(id) || Variants.sensor(id)
                || id == Block.TRAPPED_CHEST || id == Block.TARGET
                || id == Block.DETECTOR_RAIL || id == Block.DAYLIGHT_DETECTOR
                || id == Block.TRIPWIRE_HOOK || id == Block.NOTE_BLOCK || Variants.bulb(id);
    }

    /** Computes weak/direct redstone power (0..15) emitted by a component block. */
    private static int directEmitterPower(World w, int id, int m, int nx, int ny, int nz) {
        if (id == Block.REDSTONE_BLOCK) return 15;
        if ((id == Block.LEVER || Block.isButton(id)) && (m & 8) != 0) return 15;
        if (Block.isPressurePlate(id)) return m & 15;
        if (Variants.sensor(id) && (m & 1) != 0) return 15;
        if (id == Block.TARGET) return m & 15;
        if (id == Block.DETECTOR_RAIL && (m & 8) != 0) return 15;
        if (id == Block.TRIPWIRE_HOOK && (m & 8) != 0) return 15;
        if (id == Block.TRAPPED_CHEST) {
            World.ChestData cd = w.chests.get(World.blockKey(nx, ny, nz));
            return (cd != null && cd.isOpen) ? 15 : 0;
        }
        if (id == Block.DAYLIGHT_DETECTOR) {
            int sky = (ny + 1 < Chunk.MAX_Y) ? w.getSkyLight(nx, ny + 1, nz) : 15;
            int day = (w.dimension == 0 && sky > 0)
                    ? Math.max(0, Math.min(15, Math.round((w.sunBrightness() - 0.15f) / 0.85f * sky))) : 0;
            return (m & 1) != 0 ? (15 - day) : day;
        }
        return 0;
    }

    /** Activates a Target block for durationTicks with strength 1..15 when struck by a projectile. */
    public void triggerTarget(World w, int x, int y, int z, int strength, int durationTicks, Entities entities) {
        if (w.getBlock(x, y, z) != Block.TARGET) return;
        int pwr = Math.max(1, Math.min(15, strength));
        w.setBlock(x, y, z, Block.TARGET, pwr, true);
        scheduleTick(w, x, y, z, Block.TARGET, Math.max(1, durationTicks));
    }

    private static boolean observerPointsBackAt(World w, int ox, int oy, int oz, int tx, int ty, int tz) {
        int dir = Math.min(5, w.getMeta(ox, oy, oz) & 7);
        int back = dir ^ 1;
        return ox + Chunk.DX[back] == tx && oy + Chunk.DY[back] == ty && oz + Chunk.DZ[back] == tz;
    }

    public int getStrongPower(World w, int x, int y, int z) {
        int id = w.getBlock(x, y, z);
        if (id == Block.TARGET) return w.getMeta(x, y, z) & 15;
        if (!Block.isOpaqueConductor(id)) return 0;
        int best = 0;
        if (w.getBlock(x, y - 1, z) == Block.REDSTONE_TORCH) return 15;
        int upId = w.getBlock(x, y + 1, z);
        if (Block.isPressurePlate(upId) || Variants.sensor(upId) || upId == Block.TRAPPED_CHEST || upId == Block.DETECTOR_RAIL) {
            best = Math.max(best, directEmitterPower(w, upId, w.getMeta(x, y + 1, z), x, y + 1, z));
            if (best >= 15) return 15;
        }
        for (int d = 0; d < 4; d++) {
            int nx = x + HDIRS[d][0], nz = z + HDIRS[d][1];
            int nid = w.getBlock(nx, y, nz);
            if (nid == Block.REPEATER_ON) {
                int rDir = w.getMeta(nx, y, nz) & 3;
                if (nx + HDIRS[rDir][0] == x && nz + HDIRS[rDir][1] == z) return 15;
            } else if (nid == Block.COMPARATOR_ON) {
                int cDir = w.getMeta(nx, y, nz) & 3;
                if (nx + HDIRS[cDir][0] == x && nz + HDIRS[cDir][1] == z) {
                    best = Math.max(best, w.comparatorPower.getOrDefault(World.blockKey(nx, y, nz), 0));
                }
            }
        }
        for (int face = 0; face < 6; face++) {
            int nx = x + DIRS6[face][0], ny = y + DIRS6[face][1], nz = z + DIRS6[face][2];
            int nid = w.getBlock(nx, ny, nz);
            int nm = w.getMeta(nx, ny, nz);
            if ((nid == Block.LEVER || Block.isButton(nid)) && (nm & 8) != 0) {
                int[] att = attachedOffset(nm & 7);
                if (nx + att[0] == x && ny + att[1] == y && nz + att[2] == z) best = 15;
            } else if (nid == Block.TRIPWIRE_HOOK && (nm & 8) != 0) {
                int hdir = nm & 3;
                if (nx - HDIRS[hdir][0] == x && ny == y && nz - HDIRS[hdir][1] == z) best = 15;
            } else if (nid == Block.OBSERVER_ON && observerPointsBackAt(w, nx, ny, nz, x, y, z)) {
                return 15;
            }
        }
        return best;
    }

    public int getWeakPower(World w, int x, int y, int z) {
        return getWeakPowerExcept(w, x, y, z, -1);
    }

    private int getWeakPowerExcept(World w, int x, int y, int z, int excludedFace) {
        int best = 0;
        for (int f = 0; f < 6; f++) {
            if (f == excludedFace) continue;
            int nx = x + Chunk.DX[f], ny = y + Chunk.DY[f], nz = z + Chunk.DZ[f];
            int nid = w.getBlock(nx, ny, nz);
            int nm = w.getMeta(nx, ny, nz);
            int em = directEmitterPower(w, nid, nm, nx, ny, nz);
            if (em > best) {
                best = em;
                if (best >= 15) return 15;
            }
            if (nid == Block.REDSTONE_TORCH) {
                int[] att = attachedOffset(nm);
                if (!(nx + att[0] == x && ny + att[1] == y && nz + att[2] == z)) return 15;
            }
            if (nid == Block.OBSERVER_ON && observerPointsBackAt(w, nx, ny, nz, x, y, z)) return 15;
            if (Chunk.DY[f] == 0) {
                if (nid == Block.REPEATER_ON) {
                    int rDir = nm & 3;
                    if (nx + HDIRS[rDir][0] == x && nz + HDIRS[rDir][1] == z) return 15;
                } else if (nid == Block.COMPARATOR_ON) {
                    int cDir = nm & 3;
                    if (nx + HDIRS[cDir][0] == x && nz + HDIRS[cDir][1] == z) {
                        best = Math.max(best, w.comparatorPower.getOrDefault(World.blockKey(nx, ny, nz), 0));
                    }
                }
            }
            if (nid == Block.REDSTONE_WIRE && Chunk.DY[f] >= 0) {
                best = Math.max(best, nm & 15);
            }
            if (Block.isOpaqueConductor(nid) || nid == Block.TARGET) {
                best = Math.max(best, getStrongPower(w, nx, ny, nz));
            }
        }
        return best;
    }

    public boolean isBlockPowered(World w, int x, int y, int z) {
        return getWeakPower(w, x, y, z) > 0;
    }

    /** Java Edition Quasi-Connectivity: powered directly (excluding piston head face) OR indirectly via block above (x, y+1, z). */
    public boolean isPistonPowered(World w, int x, int y, int z, int dir) {
        if (getWeakPowerExcept(w, x, y, z, dir) > 0) return true;
        return y + 1 < Chunk.MAX_Y && getWeakPower(w, x, y + 1, z) > 0;
    }

    public static int[] attachedOffset(int faceMeta) {
        switch (faceMeta & 7) {
            case 1: return new int[]{-1, 0, 0};
            case 2: return new int[]{1, 0, 0};
            case 3: return new int[]{0, 0, -1};
            case 4: return new int[]{0, 0, 1};
            case 5: return new int[]{0, 1, 0};
            default: return new int[]{0, -1, 0};
        }
    }

    public static boolean isRepeaterLocked(World w, int x, int y, int z) {
        int id = w.getBlock(x, y, z);
        if (!Block.isRepeater(id)) return false;
        int dir = w.getMeta(x, y, z) & 3;
        int[] perpDirs = (dir == 0 || dir == 1) ? new int[]{2, 3} : new int[]{0, 1};
        for (int pd : perpDirs) {
            int nx = x + HDIRS[pd][0], nz = z + HDIRS[pd][1];
            int nid = w.getBlock(nx, y, nz);
            if (nid == Block.REPEATER_ON || nid == Block.COMPARATOR_ON) {
                int nd = w.getMeta(nx, y, nz) & 3;
                if (nx + HDIRS[nd][0] == x && nz + HDIRS[nd][1] == z) return true;
            }
        }
        return false;
    }

    private int diodeInputPower(World w, int x, int y, int z, int dir) {
        int bx = x - HDIRS[dir][0], bz = z - HDIRS[dir][1];
        int bid = w.getBlock(bx, y, bz);
        if (bid == Block.REDSTONE_WIRE) return w.getMeta(bx, y, bz) & 15;
        if (bid == Block.REDSTONE_BLOCK || bid == Block.REDSTONE_TORCH) return 15;
        if (bid == Block.REPEATER_ON) {
            int rd = w.getMeta(bx, y, bz) & 3;
            return (bx + HDIRS[rd][0] == x && bz + HDIRS[rd][1] == z) ? 15 : 0;
        }
        if (bid == Block.COMPARATOR_ON) {
            int cd = w.getMeta(bx, y, bz) & 3;
            return (bx + HDIRS[cd][0] == x && bz + HDIRS[cd][1] == z)
                    ? w.comparatorPower.getOrDefault(World.blockKey(bx, y, bz), 0) : 0;
        }
        if (bid == Block.OBSERVER_ON && observerPointsBackAt(w, bx, y, bz, x, y, z)) return 15;
        int em = directEmitterPower(w, bid, w.getMeta(bx, y, bz), bx, y, bz);
        if (em > 0) return em;
        if (Block.isOpaqueConductor(bid) || bid == Block.TARGET) {
            int sp = getStrongPower(w, bx, y, bz);
            return sp > 0 ? sp : getWeakPower(w, bx, y, bz);
        }
        return 0;
    }

    private int comparatorSideInput(World w, int x, int y, int z, int sideDir) {
        int sx = x + HDIRS[sideDir][0], sz = z + HDIRS[sideDir][1];
        int sid = w.getBlock(sx, y, sz);
        if (sid == Block.REDSTONE_WIRE) return w.getMeta(sx, y, sz) & 15;
        if (sid == Block.REDSTONE_BLOCK) return 15;
        if (sid == Block.REPEATER_ON) {
            int rd = w.getMeta(sx, y, sz) & 3;
            return (sx + HDIRS[rd][0] == x && sz + HDIRS[rd][1] == z) ? 15 : 0;
        }
        if (sid == Block.COMPARATOR_ON) {
            int cd = w.getMeta(sx, y, sz) & 3;
            return (sx + HDIRS[cd][0] == x && sz + HDIRS[cd][1] == z)
                    ? w.comparatorPower.getOrDefault(World.blockKey(sx, y, sz), 0) : 0;
        }
        return 0;
    }

    private static int calcSlotsSignal(Item.Stack... slots) {
        if (slots == null || slots.length == 0) return 0;
        float fill = 0f;
        int nonEmpty = 0;
        for (Item.Stack s : slots) {
            if (!Item.empty(s)) {
                int max = Math.max(1, Item.maxStack[s.id]);
                fill += s.count / (float) max;
                nonEmpty++;
            }
        }
        if (nonEmpty == 0) return 0;
        return Math.min(15, 1 + (int) Math.floor((fill / slots.length) * 14.0f));
    }

    private static int containerSignalAt(World w, int x, int y, int z) {
        int id = w.getBlock(x, y, z);
        long bk = World.blockKey(x, y, z);
        if (id == Block.CHEST || id == Block.TRAPPED_CHEST) {
            World.ChestData cd = w.chests.get(bk);
            return cd != null ? calcSlotsSignal(cd.slots) : 0;
        }
        if (id == Block.DISPENSER || (id == Block.DROPPER || id == Variants.CRAFTER)) {
            World.ChestData cd = w.chests.get(bk);
            if (cd == null) return 0;
            return calcSlotsSignal(java.util.Arrays.copyOf(cd.slots, 9));
        }
        if (id == Block.HOPPER) {
            World.ChestData cd = w.chests.get(bk);
            if (cd == null) return 0;
            return calcSlotsSignal(java.util.Arrays.copyOf(cd.slots, 5));
        }
        if (Block.isShulkerBox(id)) {
            World.ShulkerData sd = w.shulkers.get(bk);
            return sd != null ? calcSlotsSignal(sd.items) : 0;
        }
        if (id == Block.BARREL) {
            World.ChestData bd = w.barrels.get(bk);
            return bd != null ? calcSlotsSignal(bd.slots) : 0;
        }
        if (World.furnaceTypeFor(id) >= 0) {
            World.FurnaceData fd = w.furnaces.get(bk);
            return fd != null ? calcSlotsSignal(fd.input, fd.fuel, fd.output) : 0;
        }
        if (id == Block.BREWING_STAND) {
            World.BrewingStandData br = w.brewingStands.get(bk);
            if (br == null) return 0;
            return calcSlotsSignal(br.bottles[0], br.bottles[1], br.bottles[2], br.ingredient, br.fuelSlot);
        }
        if (id == Block.COMPOSTER) return Math.min(8, Math.max(0, w.getMeta(x, y, z)));
        if (id == Block.CAKE) return Math.max(0, 14 - 2 * w.getMeta(x, y, z));
        if (id == Block.LECTERN) return w.lecterns.containsKey(bk) ? 15 : 0;
        if (id == Block.JUKEBOX) return w.jukeboxes.containsKey(bk) ? 15 : 0;
        if (Variants.sensor(id)) return (w.getMeta(x, y, z) & 1) != 0 ? 15 : 0;
        Integer fSig = w.frameSignals.get(bk);
        if (fSig != null) return fSig;
        return -1;
    }

    private int computeComparatorOutput(World w, int x, int y, int z, int meta) {
        int dir = meta & 3;
        int rx = x - HDIRS[dir][0], rz = z - HDIRS[dir][1];
        int rPower = containerSignalAt(w, rx, y, rz);
        if (rPower < 0) {
            int rDirect = diodeInputPower(w, x, y, z, dir);
            if (Block.isOpaqueConductor(w.getBlock(rx, y, rz))) {
                int c2 = containerSignalAt(w, rx - HDIRS[dir][0], y, rz - HDIRS[dir][1]);
                rPower = Math.max(rDirect, Math.max(0, c2));
            } else {
                rPower = rDirect;
            }
        }
        int[] perp = (dir == 0 || dir == 1) ? new int[]{2, 3} : new int[]{0, 1};
        int sPower = Math.max(comparatorSideInput(w, x, y, z, perp[0]), comparatorSideInput(w, x, y, z, perp[1]));
        if ((meta & 4) != 0) return Math.max(0, rPower - sPower);
        return rPower >= sPower ? rPower : 0;
    }

    // ------------------------------------------------------------------ Event Dispatch & Propagation
    public boolean nextTripwireDisarmed = false;

    public void onBlockChanged(World w, int x, int y, int z, int oldId, int newId, Entities entities) {
        if (w.generating || pistonMoving || depth > 12) return;
        depth++;
        try {
            if (newId == Block.REDSTONE_WIRE) {
                updateWireCluster(w, x, y, z, entities, null);
            } else {
                updateNearbyWires(w, x, y, z, entities);
            }
            boolean disarmed = nextTripwireDisarmed;
            nextTripwireDisarmed = false;
            if (oldId == Block.TRIPWIRE || newId == Block.TRIPWIRE
                    || oldId == Block.TRIPWIRE_HOOK || newId == Block.TRIPWIRE_HOOK) {
                notifyTripwireHooksNear(w, x, y, z, entities, oldId == Block.TRIPWIRE && newId == Block.AIR && !disarmed);
            }
            notifyLocalAndNeighbors(w, x, y, z, entities);
        } finally {
            depth--;
        }
    }

    public void notifyObservers(World w, int x, int y, int z, int oldId, int newId, int oldMeta, int newMeta) {
        if (w.generating || (oldId == newId && oldMeta == newMeta)) return;
        if ((oldId == Block.OBSERVER && newId == Block.OBSERVER_ON)
                || (oldId == Block.OBSERVER_ON && newId == Block.OBSERVER)) {
            return;
        }
        for (int f = 0; f < 6; f++) {
            int ox = x + Chunk.DX[f], oy = y + Chunk.DY[f], oz = z + Chunk.DZ[f];
            if (w.getBlock(ox, oy, oz) == Block.OBSERVER) {
                int dir = Math.min(5, w.getMeta(ox, oy, oz) & 7);
                if (ox + Chunk.DX[dir] == x && oy + Chunk.DY[dir] == y && oz + Chunk.DZ[dir] == z) {
                    scheduleTick(w, ox, oy, oz, Block.OBSERVER, 2);
                }
            }
        }
    }

    private void updateNearbyWires(World w, int x, int y, int z, Entities entities) {
        HashSet<Long> visited = null;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int wx = x + dx, wy = y + dy, wz = z + dz;
                    if (w.getBlock(wx, wy, wz) == Block.REDSTONE_WIRE) {
                        if (visited == null) visited = new HashSet<>();
                        if (!visited.contains(World.blockKey(wx, wy, wz))) {
                            updateWireCluster(w, wx, wy, wz, entities, visited);
                        }
                    }
                }
            }
        }
    }

    private void notifyLocalAndNeighbors(World w, int x, int y, int z, Entities entities) {
        evaluateComponentAt(w, x, y, z, entities);
        for (int[] d : DIRS6) evaluateComponentAt(w, x + d[0], y + d[1], z + d[2], entities);
        // Notify 1 block below as well for Quasi-Connectivity BUD checks on pistons!
        evaluateComponentAt(w, x, y - 1, z, entities);
        for (int[] d : DIRS6) {
            int bx = x + d[0], by = y + d[1], bz = z + d[2];
            if (Block.isOpaqueConductor(w.getBlock(bx, by, bz))) {
                for (int[] d2 : DIRS6) evaluateComponentAt(w, bx + d2[0], by + d2[1], bz + d2[2], entities);
                evaluateComponentAt(w, bx, by - 1, bz, entities);
            }
        }
    }

    private int externalPowerIntoWire(World w, int x, int y, int z) {
        int best = 0;
        for (int[] d : DIRS6) {
            int nx = x + d[0], ny = y + d[1], nz = z + d[2];
            int nid = w.getBlock(nx, ny, nz);
            int nm = w.getMeta(nx, ny, nz);
            if (nid == Block.REDSTONE_WIRE) continue;
            best = Math.max(best, directEmitterPower(w, nid, nm, nx, ny, nz));
            if (best >= 15) return 15;
            if (nid == Block.OBSERVER_ON && observerPointsBackAt(w, nx, ny, nz, x, y, z)) return 15;
            if (nid == Block.REPEATER_ON && d[1] == 0) {
                int rDir = nm & 3;
                if (nx + HDIRS[rDir][0] == x && nz + HDIRS[rDir][1] == z) return 15;
            }
            if (nid == Block.COMPARATOR_ON && d[1] == 0) {
                int cDir = nm & 3;
                if (nx + HDIRS[cDir][0] == x && nz + HDIRS[cDir][1] == z) {
                    best = Math.max(best, w.comparatorPower.getOrDefault(World.blockKey(nx, ny, nz), 0));
                }
            }
            if (Block.isOpaqueConductor(nid)) {
                best = Math.max(best, getStrongPower(w, nx, ny, nz));
            }
        }
        return best;
    }

    private void updateWireCluster(World w, int sx, int sy, int sz, Entities entities, HashSet<Long> visitedOut) {
        ArrayList<int[]> wires = new ArrayList<>();
        HashMap<Long, Integer> idxMap = new HashMap<>();
        ArrayDeque<int[]> scanQ = new ArrayDeque<>();
        int[] seed = w.getBlock(sx, sy, sz) == Block.REDSTONE_WIRE ? new int[]{sx, sy, sz} : null;
        if (seed == null) return;
        long sk = World.blockKey(seed[0], seed[1], seed[2]);
        idxMap.put(sk, 0);
        if (visitedOut != null) visitedOut.add(sk);
        wires.add(seed);
        scanQ.add(seed);

        while (!scanQ.isEmpty() && wires.size() < 256) {
            int[] cur = scanQ.poll();
            int x = cur[0], y = cur[1], z = cur[2];
            boolean upOpen = !Block.opaque[w.getBlock(x, y + 1, z)];
            for (int[] hd : HDIRS) {
                int nx = x + hd[0], nz = z + hd[1];
                addWireNode(w, nx, y, nz, wires, idxMap, scanQ, visitedOut);
                if (upOpen) addWireNode(w, nx, y + 1, nz, wires, idxMap, scanQ, visitedOut);
                if (!Block.opaque[w.getBlock(nx, y, nz)]) addWireNode(w, nx, y - 1, nz, wires, idxMap, scanQ, visitedOut);
            }
        }

        int n = wires.size();
        int[] pow = new int[n];
        ArrayDeque<Integer> bfs = new ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            int[] p = wires.get(i);
            int ext = externalPowerIntoWire(w, p[0], p[1], p[2]);
            if (ext > 0) { pow[i] = ext; bfs.add(i); }
        }
        while (!bfs.isEmpty()) {
            int i = bfs.poll();
            int np = pow[i] - 1;
            if (np <= 0) continue;
            int[] p = wires.get(i);
            int x = p[0], y = p[1], z = p[2];
            boolean upOpen = !Block.opaque[w.getBlock(x, y + 1, z)];
            for (int[] hd : HDIRS) {
                int nx = x + hd[0], nz = z + hd[1];
                relaxWire(idxMap, pow, bfs, nx, y, nz, np);
                if (upOpen) relaxWire(idxMap, pow, bfs, nx, y + 1, nz, np);
                if (!Block.opaque[w.getBlock(nx, y, nz)]) relaxWire(idxMap, pow, bfs, nx, y - 1, nz, np);
            }
        }

        HashSet<Long> dirtyChunks = new HashSet<>();
        for (int i = 0; i < n; i++) {
            int[] p = wires.get(i);
            int oldP = w.getMeta(p[0], p[1], p[2]) & 15;
            if (oldP != pow[i]) {
                Chunk ch = w.getChunk(p[0] >> 4, p[2] >> 4);
                if (ch != null) {
                    ch.setMeta(p[0] & 15, p[1], p[2] & 15, pow[i]);
                    ch.modified = true;
                    dirtyChunks.add(World.blockKey(ch.cx, 0, ch.cz));
                    for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) dirtyChunks.add(World.blockKey(ch.cx + dx, 0, ch.cz + dz));
                }
                notifyObservers(w, p[0], p[1], p[2], Block.REDSTONE_WIRE, Block.REDSTONE_WIRE, oldP, pow[i]);
            }
        }
        for (long ck : dirtyChunks) {
            w.markDirty(World.keyX(ck), World.keyZ(ck));
        }
        for (int i = 0; i < n; i++) {
            int[] p = wires.get(i);
            notifyLocalAndNeighbors(w, p[0], p[1], p[2], entities);
        }
    }

    private void addWireNode(World w, int x, int y, int z, ArrayList<int[]> wires, HashMap<Long, Integer> idxMap, ArrayDeque<int[]> q, HashSet<Long> visitedOut) {
        if (w.getBlock(x, y, z) != Block.REDSTONE_WIRE) return;
        long k = World.blockKey(x, y, z);
        if (idxMap.containsKey(k)) return;
        idxMap.put(k, wires.size());
        if (visitedOut != null) visitedOut.add(k);
        int[] node = {x, y, z};
        wires.add(node);
        q.add(node);
    }

    private void relaxWire(HashMap<Long, Integer> idxMap, int[] pow, ArrayDeque<Integer> bfs, int x, int y, int z, int cand) {
        Integer j = idxMap.get(World.blockKey(x, y, z));
        if (j != null && cand > pow[j]) {
            pow[j] = cand;
            bfs.add(j);
        }
    }

    private boolean updatingRailChain = false;

    private static boolean railMatchesAxis(int meta, boolean ns) {
        int sh = meta & 7;
        boolean mNs = (sh == 0 || sh == 4 || sh == 5);
        return mNs == ns;
    }

    private static int[] nextRailStep(World w, int x, int y, int z, int railId, boolean ns, int stepSign) {
        int nx = ns ? x : (x + stepSign);
        int nz = ns ? (z + stepSign) : z;
        for (int dy = -1; dy <= 1; dy++) {
            int ny = y + dy;
            if (w.getBlock(nx, ny, nz) == railId && railMatchesAxis(w.getMeta(nx, ny, nz), ns)) {
                return new int[]{nx, ny, nz};
            }
        }
        return null;
    }

    private void refreshRailChain(World w, int x, int y, int z, int railId) {
        if (updatingRailChain) return;
        updatingRailChain = true;
        try {
            int m0 = w.getMeta(x, y, z);
            int sh0 = m0 & 7;
            boolean ns = (sh0 == 0 || sh0 == 4 || sh0 == 5);
            ArrayList<int[]> neg = new ArrayList<>();
            int cx = x, cy = y, cz = z;
            for (int d = 0; d < 16; d++) {
                int[] nxt = nextRailStep(w, cx, cy, cz, railId, ns, -1);
                if (nxt == null) break;
                neg.add(nxt);
                cx = nxt[0]; cy = nxt[1]; cz = nxt[2];
            }
            ArrayList<int[]> chain = new ArrayList<>();
            for (int i = neg.size() - 1; i >= 0; i--) chain.add(neg.get(i));
            chain.add(new int[]{x, y, z});
            cx = x; cy = y; cz = z;
            for (int d = 0; d < 16; d++) {
                int[] nxt = nextRailStep(w, cx, cy, cz, railId, ns, 1);
                if (nxt == null) break;
                chain.add(nxt);
                cx = nxt[0]; cy = nxt[1]; cz = nxt[2];
            }
            boolean[] direct = new boolean[chain.size()];
            for (int i = 0; i < chain.size(); i++) {
                int[] p = chain.get(i);
                direct[i] = isBlockPowered(w, p[0], p[1], p[2]);
            }
            for (int i = 0; i < chain.size(); i++) {
                boolean want = false;
                for (int j = Math.max(0, i - 8); j <= Math.min(chain.size() - 1, i + 8); j++) {
                    if (direct[j]) { want = true; break; }
                }
                int[] p = chain.get(i);
                int cm = w.getMeta(p[0], p[1], p[2]);
                boolean was = (cm & 8) != 0;
                if (want != was) {
                    w.setBlock(p[0], p[1], p[2], railId, (cm & 7) | (want ? 8 : 0), true);
                }
            }
        } finally {
            updatingRailChain = false;
        }
    }

    private void notifyTripwireHooksNear(World w, int x, int y, int z, Entities entities, boolean wireBrokenByStepOrBreak) {
        if (updatingTripwire) return;
        for (int dir = 0; dir < 4; dir++) {
            int dx = HDIRS[dir][0], dz = HDIRS[dir][1];
            for (int d = 0; d <= 40; d++) {
                int nx = x + dx * d, nz = z + dz * d;
                int nid = w.getBlock(nx, y, nz);
                if (nid == Block.TRIPWIRE_HOOK) {
                    updateTripwireFromHook(w, nx, y, nz, entities, wireBrokenByStepOrBreak);
                    break;
                }
                if (d > 0 && nid != Block.TRIPWIRE) break;
            }
        }
    }

    private boolean updatingTripwire = false;

    public void updateTripwireFromHook(World w, int hx, int hy, int hz, Entities entities, boolean triggeredByBreak) {
        if (updatingTripwire || w.getBlock(hx, hy, hz) != Block.TRIPWIRE_HOOK) return;
        updatingTripwire = true;
        try {
            int hm = w.getMeta(hx, hy, hz);
            int dir = hm & 3;
            int dx = HDIRS[dir][0], dz = HDIRS[dir][1];
            if (!Block.isFullCube(w.getBlock(hx - dx, hy, hz - dz))) {
                w.setBlock(hx, hy, hz, Block.AIR, 0, true);
                if (entities != null) entities.spawnDrop(hx + 0.5, hy + 0.3, hz + 0.5, new Item.Stack(Block.TRIPWIRE_HOOK, 1));
                for (int d = 1; d <= 40; d++) {
                    int nx = hx + dx * d, nz = hz + dz * d;
                    int nid = w.getBlock(nx, hy, nz);
                    if (nid == Block.TRIPWIRE) {
                        int wm = w.getMeta(nx, hy, nz);
                        if ((wm & 2) != 0) w.setBlock(nx, hy, nz, Block.TRIPWIRE, wm & ~2, true);
                    } else if (nid == Block.TRIPWIRE_HOOK && (w.getMeta(nx, hy, nz) & 3) == (dir ^ 1)) {
                        int om = w.getMeta(nx, hy, nz) & 3;
                        w.setBlock(nx, hy, nz, Block.TRIPWIRE_HOOK, om, true);
                        break;
                    } else break;
                }
                return;
            }
            boolean foundPair = false;
            boolean anyWirePowered = false;
            int ox = 0, oz = 0, len = 0;
            for (int d = 1; d <= 40; d++) {
                int nx = hx + dx * d, nz = hz + dz * d;
                int nid = w.getBlock(nx, hy, nz);
                if (nid == Block.TRIPWIRE_HOOK) {
                    if ((w.getMeta(nx, hy, nz) & 3) == (dir ^ 1)) {
                        foundPair = true;
                        ox = nx; oz = nz; len = d - 1;
                    }
                    break;
                }
                if (nid != Block.TRIPWIRE) break;
                if ((w.getMeta(nx, hy, nz) & 1) != 0) anyWirePowered = true;
            }
            boolean wasAtt = (hm & 4) != 0, wasPwr = (hm & 8) != 0;
            boolean att = foundPair;
            boolean pwr = (foundPair && anyWirePowered) || (triggeredByBreak && wasAtt);
            for (int d = 1; d <= len; d++) {
                int wx = hx + dx * d, wz = hz + dz * d;
                int wm = w.getMeta(wx, hy, wz);
                int nwm = att ? (wm | 2) : (wm & ~2);
                if (nwm != wm) w.setBlock(wx, hy, wz, Block.TRIPWIRE, nwm, true);
            }
            // Also detach stray tripwires beyond broken link up to 40 blocks if not paired
            if (!foundPair) {
                for (int d = 1; d <= 40; d++) {
                    int wx = hx + dx * d, wz = hz + dz * d;
                    if (w.getBlock(wx, hy, wz) != Block.TRIPWIRE) break;
                    int wm = w.getMeta(wx, hy, wz);
                    if ((wm & 2) != 0) w.setBlock(wx, hy, wz, Block.TRIPWIRE, wm & ~2, true);
                }
            }
            int newHm = dir | (att ? 4 : 0) | (pwr ? 8 : 0);
            if (newHm != hm) {
                w.setBlock(hx, hy, hz, Block.TRIPWIRE_HOOK, newHm, true);
                if (att && !wasAtt) Audio.redstoneClick(hx + 0.5, hy + 0.3, hz + 0.5, 0.7f);
                else if (!att && wasAtt) Audio.redstoneClick(hx + 0.5, hy + 0.3, hz + 0.5, 0.5f);
                if (pwr != wasPwr) Audio.redstoneClick(hx + 0.5, hy + 0.3, hz + 0.5, pwr ? 0.8f : 0.45f);
            }
            if (pwr && !foundPair) {
                scheduleTick(w, hx, hy, hz, Block.TRIPWIRE_HOOK, 10);
            }
            if (foundPair) {
                int om = w.getMeta(ox, hy, oz);
                int newOm = (dir ^ 1) | 4 | (pwr ? 8 : 0);
                if (newOm != om) {
                    boolean wasPwrO = (om & 8) != 0;
                    w.setBlock(ox, hy, oz, Block.TRIPWIRE_HOOK, newOm, true);
                    if (pwr != wasPwrO) Audio.redstoneClick(ox + 0.5, hy + 0.3, oz + 0.5, pwr ? 0.8f : 0.45f);
                }
                if (pwr) {
                    scheduleTick(w, hx, hy, hz, Block.TRIPWIRE_HOOK, 10);
                    scheduleTick(w, ox, hy, oz, Block.TRIPWIRE_HOOK, 10);
                }
            }
        } finally {
            updatingTripwire = false;
        }
    }

    public void triggerTripwire(World w, int x, int y, int z, Entities entities) {
        if (w.getBlock(x, y, z) != Block.TRIPWIRE) return;
        int m = w.getMeta(x, y, z);
        if ((m & 1) == 0) {
            w.setBlock(x, y, z, Block.TRIPWIRE, m | 1, true);
            notifyTripwireHooksNear(w, x, y, z, entities, false);
        }
        scheduleTick(w, x, y, z, Block.TRIPWIRE, 10);
    }

    private static boolean hasTripwireEntity(World w, int x, int y, int z, Entities entities) {
        if (w.currentPlayer != null && w.currentPlayer.alive()) {
            Player p = w.currentPlayer;
            if (p.x + Player.HW > x && p.x - Player.HW < x + 1 && p.z + Player.HW > z && p.z - Player.HW < z + 1
                    && p.y <= y + 0.5 && p.y + p.curHeight() >= y) return true;
        }
        if (entities != null) {
            for (Entities.Mob m : entities.mobs) {
                if (!m.alive()) continue;
                if (m.x + m.hw > x && m.x - m.hw < x + 1 && m.z + m.hw > z && m.z - m.hw < z + 1
                        && m.y <= y + 0.5 && m.y + m.height >= y) return true;
            }
            for (Entities.Drop d : entities.drops) {
                if (d.x >= x - 0.15 && d.x <= x + 1.15 && d.z >= z - 0.15 && d.z <= z + 1.15
                        && d.y >= y - 0.15 && d.y <= y + 0.55) return true;
            }
        }
        return false;
    }

    public static String noteInstrumentFor(int belowId) {
        if (Block.isPlanks(belowId) || Block.isLog(belowId) || Block.isStrippedLog(belowId)
                || Variants.type(belowId) == Block.OAK_FENCE || Variants.type(belowId) == Block.OAK_FENCE_GATE || Block.isWoodDoor(belowId)
                || Variants.type(belowId) == Block.OAK_TRAPDOOR || Variants.type(belowId) == Block.OAK_SIGN || belowId == Block.BOOKSHELF
                || belowId == Block.CRAFTING_TABLE || belowId == Block.CHEST || belowId == Block.TRAPPED_CHEST
                || belowId == Block.BARREL || belowId == Block.NOTE_BLOCK || belowId == Block.JUKEBOX
                || belowId == Block.DAYLIGHT_DETECTOR || belowId == Block.LECTERN || belowId == Block.LOOM
                || belowId == Block.COMPOSTER) return "bass";
        if (belowId == Block.SAND || belowId == Block.RED_SAND || belowId == Block.GRAVEL
                || Block.isConcretePowder(belowId) || belowId == Block.SUSPICIOUS_SAND) return "snare";
        if (Block.isGlassLike(belowId) || Block.isPane(belowId) || belowId == Block.SEA_LANTERN
                || belowId == Block.BEACON) return "hat";
        if (Block.isNaturalStone(belowId) || Block.isOre(belowId) || belowId == Block.COBBLESTONE
                || belowId == Block.MOSSY_COBBLE || belowId == Block.BRICKS || belowId == Block.STONE_BRICKS
                || belowId == Block.OBSIDIAN || belowId == Block.CRYING_OBSIDIAN || belowId == Block.BEDROCK
                || belowId == Block.NETHERRACK || belowId == Block.BLACKSTONE || belowId == Block.BASALT
                || belowId == Block.FURNACE || belowId == Block.DISPENSER || (belowId == Block.DROPPER || belowId == Variants.CRAFTER)
                || belowId == Block.TERRACOTTA || Block.isSlab(belowId) || Block.isStairs(belowId)
                || Block.isWall(belowId)) return "bd";
        if (belowId == Block.GOLD_BLOCK) return "bell";
        if (belowId == Block.CLAY) return "flute";
        if (belowId == Block.PACKED_ICE) return "icechime";
        if (belowId == Block.WOOL || belowId == Block.CYAN_WOOL
                || (belowId >= Block.ORANGE_WOOL && belowId < Block.WHITE_CARPET)) return "guitar";
        if (belowId == Block.BONE_BLOCK) return "xylobone";
        if (belowId == Block.IRON_BLOCK) return "iron_xylophone";
        if (belowId == Block.SOUL_SAND) return "cow_bell";
        if (belowId == Block.PUMPKIN || belowId == Block.CARVED_PUMPKIN || belowId == Block.JACK_O_LANTERN) return "didgeridoo";
        if (belowId == Block.EMERALD_BLOCK) return "bit";
        if (belowId == Block.HAY_BLOCK) return "banjo";
        if (belowId == Block.GLOWSTONE) return "pling";
        return "harp";
    }

    public static void triggerNoteBlock(World w, int x, int y, int z, Entities entities, boolean tunePitch) {
        if (w.getBlock(x, y, z) != Block.NOTE_BLOCK) return;
        int meta = w.getMeta(x, y, z);
        int pitch = meta & 31;
        if (pitch > 24) pitch = 0;
        if (tunePitch) {
            pitch = (pitch + 1) % 25;
            w.setBlock(x, y, z, Block.NOTE_BLOCK, (meta & ~31) | pitch, false);
        }
        int above = (y + 1 < Chunk.MAX_Y) ? w.getBlock(x, y + 1, z) : Block.AIR;
        if (above != Block.AIR && (Block.opaque[above] || Block.solid[above])) return;
        String inst = noteInstrumentFor(w.getBlock(x, y - 1, z));
        Audio.playNoteBlock(inst, pitch, x + 0.5, y + 0.5, z + 0.5);
        if (entities != null) {
            float hue = pitch / 24.0f;
            int rgb = java.awt.Color.HSBtoRGB(hue, 0.85f, 1.0f);
            entities.spawnStyledParticles(ParticleArt.P_NOTE, x + 0.5, y + 1.15, z + 0.5, 0xFF000000 | (rgb & 0xFFFFFF), 1, 0.25f, false);
        }
    }

    // ------------------------------------------------------------------ Component Reactions & Scheduled Ticks
    private void evaluateComponentAt(World w, int x, int y, int z, Entities entities) {
        int id = w.getBlock(x, y, z);
        if (id == Block.AIR) return;
        int meta = w.getMeta(x, y, z);

        if (id == Block.REDSTONE_WIRE || Block.isPressurePlate(id) || Block.isRail(id) || id == Block.DAYLIGHT_DETECTOR) {
            if (!Block.solid[w.getBlock(x, y - 1, z)]) {
                w.setBlock(x, y, z, Block.AIR, 0, true);
                if (entities != null) entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(id == Block.REDSTONE_WIRE ? Item.REDSTONE : id, 1));
                return;
            }
            if (id == Block.POWERED_RAIL || id == Block.ACTIVATOR_RAIL) {
                refreshRailChain(w, x, y, z, id);
            }
            return;
        }
        if (id == Block.TRIPWIRE_HOOK) {
            updateTripwireFromHook(w, x, y, z, entities, false);
            return;
        }
        if (id == Block.NOTE_BLOCK) {
            boolean pwr = isBlockPowered(w, x, y, z);
            boolean wasPwr = (meta & 32) != 0;
            if (pwr && !wasPwr) {
                w.setBlock(x, y, z, Block.NOTE_BLOCK, (meta & 31) | 32, false);
                triggerNoteBlock(w, x, y, z, entities, false);
            } else if (!pwr && wasPwr) {
                w.setBlock(x, y, z, Block.NOTE_BLOCK, meta & 31, false);
            }
            return;
        }
        if (Variants.bulb(id)) {
            boolean pwr = isBlockPowered(w, x, y, z);
            boolean wasPwr = (meta & 2) != 0;
            boolean lit = (meta & 1) != 0;
            if (pwr && !wasPwr) {
                lit = !lit;
                Audio.copperBulbToggle(x + 0.5, y + 0.5, z + 0.5);
            }
            int nm = (lit ? 1 : 0) | (pwr ? 2 : 0);
            if (nm != (meta & 3)) w.setBlock(x, y, z, id, nm, true);
            return;
        }
        if (id == Block.LEVER || Block.isButton(id)) {
            int[] off = attachedOffset(meta & 7);
            if (!Block.solid[w.getBlock(x + off[0], y + off[1], z + off[2])]) {
                w.setBlock(x, y, z, Block.AIR, 0, true);
                if (entities != null) entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(id, 1));
            }
            return;
        }
        if (Block.isRedstoneTorch(id)) {
            int[] off = attachedOffset(meta);
            if (!Block.solid[w.getBlock(x + off[0], y + off[1], z + off[2])]) {
                w.setBlock(x, y, z, Block.AIR, 0, true);
                if (entities != null) entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(Block.REDSTONE_TORCH, 1));
                return;
            }
            boolean attachedPowered = getWeakPower(w, x + off[0], y + off[1], z + off[2]) > 0;
            boolean wantLit = !attachedPowered;
            boolean isLit = (id == Block.REDSTONE_TORCH);
            if (burntOutTorches.contains(World.blockKey(x, y, z))) return;
            if (wantLit != isLit) scheduleTick(w, x, y, z, id, 2);
        } else if (Block.isRepeater(id)) {
            if (!Block.solid[w.getBlock(x, y - 1, z)]) {
                w.setBlock(x, y, z, Block.AIR, 0, true);
                if (entities != null) entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(Block.REPEATER, 1));
                return;
            }
            if (isRepeaterLocked(w, x, y, z)) return;
            int dir = meta & 3;
            int delTicks = (((meta >> 2) & 3) + 1) * 2;
            boolean inPowered = diodeInputPower(w, x, y, z, dir) > 0;
            boolean isOn = (id == Block.REPEATER_ON);
            if (inPowered != isOn) scheduleTick(w, x, y, z, id, delTicks);
        } else if (Block.isComparator(id)) {
            if (!Block.solid[w.getBlock(x, y - 1, z)]) {
                w.setBlock(x, y, z, Block.AIR, 0, true);
                if (entities != null) entities.spawnDrop(x + 0.5, y + 0.3, z + 0.5, new Item.Stack(Block.COMPARATOR, 1));
                return;
            }
            int want = computeComparatorOutput(w, x, y, z, meta);
            int curOut = (id == Block.COMPARATOR_ON) ? w.comparatorPower.getOrDefault(World.blockKey(x, y, z), 0) : 0;
            if (want != curOut) scheduleTick(w, x, y, z, id, 2);
        } else if (Block.isPiston(id)) {
            int dir = Math.min(5, meta & 7);
            boolean ext = (meta & 8) != 0;
            boolean pwr = isPistonPowered(w, x, y, z, dir);
            if (pwr != ext) scheduleTick(w, x, y, z, id, 1);
        } else if (id == Block.REDSTONE_LAMP) {
            if (isBlockPowered(w, x, y, z)) w.setBlock(x, y, z, Block.LIT_REDSTONE_LAMP, 0, true);
        } else if (id == Block.LIT_REDSTONE_LAMP) {
            if (!isBlockPowered(w, x, y, z)) scheduleTick(w, x, y, z, id, 4);
        } else if (Block.isDoor(id)) {
            int by = (meta & 8) != 0 ? (y - 1) : y;
            if (w.getBlock(x, by, z) == id) {
                int bMeta = w.getMeta(x, by, z);
                boolean pwr = isBlockPowered(w, x, by, z) || isBlockPowered(w, x, by + 1, z);
                boolean wasPwr = (bMeta & 16) != 0;
                if (pwr != wasPwr) {
                    int newMeta = pwr ? (bMeta | 16) : (bMeta & ~16);
                    w.setBlock(x, by, z, id, newMeta, false);
                    if (w.getBlock(x, by + 1, z) == id) {
                        int uMeta = w.getMeta(x, by + 1, z);
                        w.setBlock(x, by + 1, z, id, pwr ? (uMeta | 16) : (uMeta & ~16), false);
                    }
                    boolean open = (newMeta & 4) != 0;
                    if (pwr != open) Entities.toggleDoor(w, x, by, z, pwr);
                }
            }
        } else if (Block.isTrapdoor(id)) {
            boolean pwr = isBlockPowered(w, x, y, z);
            boolean wasPwr = (meta & 16) != 0;
            if (pwr != wasPwr) {
                int newMeta = pwr ? (meta | 16) : (meta & ~16);
                boolean open = (newMeta & 4) != 0;
                if (pwr != open) {
                    newMeta = pwr ? (newMeta | 4) : (newMeta & ~4);
                    Audio.trapdoorToggle(id == Block.IRON_TRAPDOOR, pwr, x + 0.5, y + 0.5, z + 0.5);
                }
                w.setBlock(x, y, z, id, newMeta, true);
            }
        } else if (Variants.type(id) == Block.OAK_FENCE_GATE) {
            boolean pwr = isBlockPowered(w, x, y, z);
            boolean wasPwr = (meta & 16) != 0;
            if (pwr != wasPwr) {
                int newMeta = pwr ? (meta | 16) : (meta & ~16);
                boolean open = (newMeta & 4) != 0;
                if (pwr != open) {
                    newMeta = pwr ? (newMeta | 4) : (newMeta & ~4);
                    Audio.doorToggle(false, pwr, x + 0.5, y + 0.5, z + 0.5);
                }
                w.setBlock(x, y, z, id, newMeta, true);
            }
        } else if (id == Block.DISPENSER || (id == Block.DROPPER || id == Variants.CRAFTER)) {
            boolean pwr = isBlockPowered(w, x, y, z);
            boolean wasPwr = (meta & 16) != 0;
            if (pwr != wasPwr) {
                w.setBlock(x, y, z, id, pwr ? (meta | 16) : (meta & ~16), false);
                if (pwr) scheduleTick(w, x, y, z, id, 4);
            }
        } else if (id == Block.TNT) {
            if (isBlockPowered(w, x, y, z) && entities != null) {
                w.setBlock(x, y, z, Block.AIR, 0, true);
                entities.spawnPrimedTnt(x + 0.5, y, z + 0.5, 80);
            }
        }
    }

    private void processScheduledTick(World w, int x, int y, int z, int expectedId, Entities entities) {
        int cur = w.getBlock(x, y, z);
        int meta = w.getMeta(x, y, z);
        long bk = World.blockKey(x, y, z);

        if (cur == Block.REDSTONE_TORCH_OFF && expectedId == Block.REDSTONE_TORCH_OFF) {
            if (burntOutTorches.remove(bk)) torchToggleHistory.remove(bk);
        }

        if (cur != expectedId && !(Block.isRedstoneTorch(cur) && Block.isRedstoneTorch(expectedId))
                && !(Block.isRepeater(cur) && Block.isRepeater(expectedId))
                && !(Block.isComparator(cur) && Block.isComparator(expectedId))
                && !(Block.isPiston(cur) && Block.isPiston(expectedId))) {
            return;
        }

        if (Block.isRedstoneTorch(cur)) {
            int[] off = attachedOffset(meta);
            boolean attachedPowered = getWeakPower(w, x + off[0], y + off[1], z + off[2]) > 0;
            boolean wantLit = !attachedPowered;
            boolean isLit = (cur == Block.REDSTONE_TORCH);
            if (wantLit != isLit) {
                ArrayDeque<Long> hist = torchToggleHistory.computeIfAbsent(bk, k -> new ArrayDeque<>());
                while (!hist.isEmpty() && w.totalTicks - hist.peekFirst() > 60) hist.pollFirst();
                hist.addLast(w.totalTicks);
                if (hist.size() > 8) {
                    burntOutTorches.add(bk);
                    w.setBlock(x, y, z, Block.REDSTONE_TORCH_OFF, meta, true);
                    Audio.redstoneFizz(x + 0.5, y + 0.6, z + 0.5);
                    if (entities != null) entities.spawnStyledParticles(ParticleArt.P_SMOKE, x + 0.5, y + 0.7, z + 0.5, 0xFFBBBBBB, 6, 0.14f, false);
                    scheduleTick(w, x, y, z, Block.REDSTONE_TORCH_OFF, 160);
                    return;
                }
                w.setBlock(x, y, z, wantLit ? Block.REDSTONE_TORCH : Block.REDSTONE_TORCH_OFF, meta, true);
            }
        } else if (Block.isRepeater(cur)) {
            if (isRepeaterLocked(w, x, y, z)) return;
            int dir = meta & 3;
            boolean inPowered = diodeInputPower(w, x, y, z, dir) > 0;
            boolean isOn = (cur == Block.REPEATER_ON);
            if (inPowered != isOn) w.setBlock(x, y, z, inPowered ? Block.REPEATER_ON : Block.REPEATER, meta, true);
        } else if (Block.isComparator(cur)) {
            int want = computeComparatorOutput(w, x, y, z, meta);
            int prevOut = (cur == Block.COMPARATOR_ON) ? w.comparatorPower.getOrDefault(bk, 0) : 0;
            if (want != prevOut) {
                if (want > 0) {
                    w.comparatorPower.put(bk, want);
                    if (cur != Block.COMPARATOR_ON) w.setBlock(x, y, z, Block.COMPARATOR_ON, meta, true);
                    else {
                        w.markDirty(x >> 4, z >> 4);
                        onBlockChanged(w, x, y, z, Block.COMPARATOR_ON, Block.COMPARATOR_ON, entities);
                    }
                } else {
                    w.comparatorPower.remove(bk);
                    if (cur != Block.COMPARATOR) w.setBlock(x, y, z, Block.COMPARATOR, meta, true);
                }
            }
        } else if (Block.isObserver(cur)) {
            if (cur == Block.OBSERVER) {
                w.setBlock(x, y, z, Block.OBSERVER_ON, meta, true);
                scheduleTick(w, x, y, z, Block.OBSERVER_ON, 2);
            } else {
                w.setBlock(x, y, z, Block.OBSERVER, meta, true);
            }
        } else if (Block.isPiston(cur)) {
            int dir = Math.min(5, meta & 7);
            boolean ext = (meta & 8) != 0;
            boolean sticky = (cur == Block.STICKY_PISTON);
            boolean pwr = isPistonPowered(w, x, y, z, dir);
            if (pwr && !ext) {
                if (movePistonBlocks(w, x, y, z, dir, true, sticky, entities)) {
                    pistonExtendScheduledTick.put(bk, w.totalTicks);
                    Audio.pistonExtend(x + 0.5, y + 0.5, z + 0.5);
                }
            } else if (!pwr && ext) {
                Long extTick = pistonExtendScheduledTick.remove(bk);
                // 1-RT short pulse on Sticky Piston leaves pushed block behind (block dropping)!
                boolean pullBlock = sticky && (extTick == null || w.totalTicks - extTick > 2);
                movePistonBlocks(w, x, y, z, dir, false, pullBlock, entities);
                Audio.pistonRetract(x + 0.5, y + 0.5, z + 0.5);
            }
        } else if (cur == Block.LIT_REDSTONE_LAMP) {
            if (!isBlockPowered(w, x, y, z)) w.setBlock(x, y, z, Block.REDSTONE_LAMP, 0, true);
        } else if (Block.isButton(cur)) {
            if ((meta & 8) != 0) {
                w.setBlock(x, y, z, cur, meta & ~8, true);
                Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 0.5f);
            }
        } else if (cur == Block.TARGET) {
            if ((meta & 15) != 0) {
                w.setBlock(x, y, z, Block.TARGET, 0, true);
            }
        } else if (cur == Block.DETECTOR_RAIL) {
            boolean hasCart = false;
            if (entities != null) {
                for (Entities.Minecart mc : entities.minecarts) {
                    if ((int) Math.floor(mc.x) == x && Math.abs((int) Math.floor(mc.y) - y) <= 1 && (int) Math.floor(mc.z) == z) {
                        hasCart = true;
                        break;
                    }
                }
            }
            if (!hasCart && (meta & 8) != 0) {
                w.setBlock(x, y, z, Block.DETECTOR_RAIL, meta & ~8, true);
            } else if (hasCart) {
                scheduleTick(w, x, y, z, Block.DETECTOR_RAIL, 20);
            }
        } else if (cur == Block.TRIPWIRE) {
            if (hasTripwireEntity(w, x, y, z, entities)) {
                scheduleTick(w, x, y, z, Block.TRIPWIRE, 10);
            } else if ((meta & 1) != 0) {
                w.setBlock(x, y, z, Block.TRIPWIRE, meta & ~1, true);
                notifyTripwireHooksNear(w, x, y, z, entities, false);
            }
        } else if (cur == Block.TRIPWIRE_HOOK) {
            updateTripwireFromHook(w, x, y, z, entities, false);
        } else if (cur == Block.DISPENSER || (cur == Block.DROPPER || cur == Variants.CRAFTER)) {
            if(cur==Variants.CRAFTER) craftOnce(w,x,y,z,meta,entities);
            else fireDispenserOrDropper(w, x, y, z, cur, meta, entities);
        } else if (Block.isPressurePlate(cur)) {
            int pwr = platePower(w, x, y, z, cur, entities);
            if (pwr != (meta & 15)) {
                w.setBlock(x, y, z, cur, pwr, true);
                if (pwr == 0) Audio.redstoneClick(x + 0.5, y + 0.1, z + 0.5, 0.5f);
            }
            if (pwr > 0) scheduleTick(w, x, y, z, cur, 10);
        }
    }

    int sensorInput(World w,int x,int y,int z) {
        int id=w.getBlock(x,y,z),m=w.getMeta(x,y,z);
        if(id==Block.REDSTONE_WIRE)return m&15;
        if(Block.isRepeater(id))return id==Block.REPEATER_ON?15:0;
        return directEmitterPower(w,id,m,x,y,z);
    }

    static void craftOnce(World w,int x,int y,int z,int meta,Entities entities) {
        World.ChestData inventory=w.chests.get(World.blockKey(x,y,z));
        if(inventory==null || entities==null)return;
        Item.Stack[] grid=java.util.Arrays.copyOf(inventory.slots,9);
        Item.Stack out=Recipes.match(grid,3);
        if(Item.empty(out))return;
        if(out.id==Variants.CRAFTER) w.grantAdvancement("crafters_crafting_crafters");
        int direction=Math.min(5,meta&7);
        int fx=x+Chunk.DX[direction],fy=y+Chunk.DY[direction],fz=z+Chunk.DZ[direction];
        for(int i=0;i<9;i++){
            Item.Stack in=grid[i];
            if(Item.empty(in)) continue;
            int rem=Recipes.remainder(in.id);
            if(--in.count==0)inventory.slots[i]=null;
            if(rem!=0)entities.spawnDrop(fx+0.5,fy+0.5,fz+0.5,new Item.Stack(rem,1));
        }
        while(out.count>0 && w.insertIntoContainer(fx,fy,fz,out.withCount(1),Chunk.DY[direction]))out.count--;
        if(out.count>0)entities.spawnDrop(fx+0.5,fy+0.5,fz+0.5,out);
    }

    private static void fireDispenserOrDropper(World w, int x, int y, int z, int cur, int meta, Entities entities) {
        World.ChestData cd = w.chests.get(World.blockKey(x, y, z));
        if (cd == null) {
            Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 1.2f);
            return;
        }
        int slotCount = Math.min(9, cd.slots.length);
        int chosen = -1, seen = 0;
        for (int i = 0; i < slotCount; i++) {
            if (!Item.empty(cd.slots[i])) {
                seen++;
                if (w.rand.nextInt(seen) == 0) chosen = i;
            }
        }
        if (chosen < 0) {
            Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 1.2f);
            return;
        }
        int dir = Math.min(5, meta & 7);
        int dx = Chunk.DX[dir], dy = Chunk.DY[dir], dz = Chunk.DZ[dir];
        int fx = x + dx, fy = y + dy, fz = z + dz;
        Item.Stack st = cd.slots[chosen];
        double cx = fx + 0.5, cy = fy + 0.4, cz = fz + 0.5;
        if (cur == Block.DROPPER) {
            if (w.insertIntoContainer(fx, fy, fz, st, dy)) {
                if (--st.count <= 0) cd.slots[chosen] = null;
                Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 1.0f);
                return;
            }
            if (World.acceptsTransfers(w.getBlock(fx, fy, fz))) {
                Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 1.2f);
                return;
            }
        } else if (entities != null) {
            int sid = st.id;
            if (sid == Item.ARROW || sid == Item.SPECTRAL_ARROW || sid == Item.TIPPED_ARROW) {
                int eff = (sid == Item.SPECTRAL_ARROW) ? MobRegistry.PROJ_SPECTRAL_ARROW : 0;
                entities.shootArrowEffect(x + 0.5 + dx * 0.65, y + 0.5 + dy * 0.65, z + 0.5 + dz * 0.65,
                        dx, dy + 0.08, dz, 1.4, 3.0f, false, eff);
                if (--st.count <= 0) cd.slots[chosen] = null;
                Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 1.0f);
                return;
            } else if (sid == Item.SNOWBALL || sid == Item.EGG || sid == Item.WIND_CHARGE || sid == Item.FIRE_CHARGE) {
                int pk = sid == Item.SNOWBALL ? MobRegistry.PROJ_SNOWBALL : (sid == Item.EGG ? MobRegistry.PROJ_EGG
                        : (sid == Item.WIND_CHARGE ? MobRegistry.PROJ_WIND_CHARGE : MobRegistry.PROJ_SMALL_FIREBALL));
                entities.shootProjectile(pk, x + 0.5 + dx * 0.65, y + 0.5 + dy * 0.65, z + 0.5 + dz * 0.65,
                        dx, dy + 0.05, dz, 1.3, 1.0f, false, null);
                if (--st.count <= 0) cd.slots[chosen] = null;
                Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 1.0f);
                return;
            } else if (sid == Block.TNT) {
                entities.spawnPrimedTnt(cx, fy, cz, 80);
                if (--st.count <= 0) cd.slots[chosen] = null;
                Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 1.0f);
                return;
            } else if (sid == Item.WATER_BUCKET || sid == Item.LAVA_BUCKET) {
                if (Block.replaceable[w.getBlock(fx, fy, fz)]) {
                    w.setBlock(fx, fy, fz, sid == Item.LAVA_BUCKET ? Block.LAVA : Block.WATER, 0, true);
                    cd.slots[chosen] = new Item.Stack(Item.BUCKET, 1);
                    if (sid == Item.LAVA_BUCKET) Audio.bucketEmptyLava(cx, cy, cz);
                    else Audio.bucketEmptyWater(cx, cy, cz);
                    return;
                }
            } else if (sid == Item.BUCKET) {
                int fb = w.getBlock(fx, fy, fz);
                if (fb == Block.WATER || fb == Block.LAVA) {
                    w.setBlock(fx, fy, fz, Block.AIR, 0, true);
                    cd.slots[chosen] = new Item.Stack(fb == Block.LAVA ? Item.LAVA_BUCKET : Item.WATER_BUCKET, 1);
                    if (fb == Block.LAVA) Audio.bucketFillLava(cx, cy, cz);
                    else Audio.bucketFillWater(cx, cy, cz);
                    return;
                }
            } else if (sid == Item.FLINT_AND_STEEL) {
                int fb = w.getBlock(fx, fy, fz);
                if (fb == Block.TNT) {
                    w.setBlock(fx, fy, fz, Block.AIR, 0, true);
                    entities.spawnPrimedTnt(cx, fy, cz, 80);
                } else if (fb == Block.AIR && !w.tryActivatePortal(fx, fy, fz)) {
                    w.setBlock(fx, fy, fz, Block.FIRE, 0, true);
                }
                Audio.ignite(cx, cy, cz);
                if (Item.maxDamage[sid] > 0 && ++st.damage >= Item.maxDamage[sid]) cd.slots[chosen] = null;
                return;
            }
        }
        Item.Stack single = st.withCount(1);
        if (--st.count <= 0) cd.slots[chosen] = null;
        if (entities != null) {
            Entities.Drop d = new Entities.Drop(x + 0.5 + dx * 0.65, y + 0.4 + dy * 0.65, z + 0.5 + dz * 0.65, single, 10);
            d.vx = dx * 0.16; d.vy = Math.max(0.08, dy * 0.16 + 0.08); d.vz = dz * 0.16;
            entities.drops.add(d);
        }
        Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 1.0f);
    }

    // ------------------------------------------------------------------ PistonStructureResolver (Max 12 Blocks + Slime/Honey Adhesion)
    private static boolean isPistonImmovable(int id, int meta) {
        if (id == Block.BEDROCK || id == Block.OBSIDIAN || id == Block.CRYING_OBSIDIAN
                || id == Block.SPAWNER || id == Block.END_PORTAL_FRAME || id == Block.END_PORTAL
                || id == Block.END_GATEWAY || id == Block.NETHER_PORTAL || id == Block.PISTON_HEAD
                || id == Block.GRINDSTONE || id == Block.CHEST || id == Block.TRAPPED_CHEST || id == Block.ENDER_CHEST
                || id == Block.BARREL || id == Block.ENCHANTING_TABLE || id == Block.BEACON
                || id == Block.RESPAWN_ANCHOR || id == Block.REINFORCED_DEEPSLATE
                || id == Block.BARRIER || id == Block.COMMAND_BLOCK || id == Block.HOPPER
                || id == Block.DISPENSER || (id == Block.DROPPER || id == Variants.CRAFTER) || Block.isShulkerBox(id)
                || World.furnaceTypeFor(id) >= 0 || Variants.type(id) == Block.OAK_SIGN || id == Block.LECTERN
                || id == Block.BREWING_STAND || id == Block.JUKEBOX || id == Block.BELL
                || id == Block.BEE_NEST || id == Block.BEEHIVE || id == Block.CHISELED_BOOKSHELF
                || id == Block.CAMPFIRE || id == Block.SOUL_CAMPFIRE
                || Variants.sensor(id) || id == Block.SCULK_SHRIEKER) {
            return true;
        }
        return Block.isPiston(id) && (meta & 8) != 0;
    }

    private static boolean breaksWhenPushed(int id) {
        return Block.render[id] == Block.R_CROSS || id == Block.TORCH || id == Block.SOUL_TORCH || id == Block.REDSTONE_TORCH
                || id == Block.REDSTONE_TORCH_OFF || id == Block.REDSTONE_WIRE
                || Block.isRepeater(id) || Block.isComparator(id) || id == Block.LEVER
                || Block.isButton(id) || Variants.type(id) == Block.STONE_PRESSURE_PLATE || Variants.type(id) == Block.OAK_PRESSURE_PLATE
                || id == Block.LIGHT_WEIGHTED_PRESSURE_PLATE || id == Block.HEAVY_WEIGHTED_PRESSURE_PLATE
                || id == Block.COBWEB || id == Block.PUMPKIN || id == Block.CARVED_PUMPKIN || id == Block.JACK_O_LANTERN || id == Block.MELON
                || Block.isBed(id) || id == Block.MOB_HEAD || Block.isDoor(id) || id == Block.CACTUS
                || id == Block.SUGAR_CANE || id == Block.CAKE || id == Block.LANTERN
                || id == Block.SOUL_LANTERN || Block.isLiquid(id) || id == Block.FIRE || id == Block.SOUL_FIRE
                || id == Block.SNOW_LAYER || Block.render[id] == Block.R_CARPET || Block.render[id] == Block.R_CANDLE
                || id == Block.TRIPWIRE_HOOK || id == Block.TRIPWIRE || id == Block.SCAFFOLDING;
    }

    private static boolean isStickyBlock(int id) {
        return id == Block.SLIME_BLOCK || id == Block.HONEY_BLOCK;
    }

    private static boolean canStickTogether(int a, int b) {
        if (a == Block.SLIME_BLOCK && b == Block.HONEY_BLOCK) return false;
        if (a == Block.HONEY_BLOCK && b == Block.SLIME_BLOCK) return false;
        return true;
    }

    private static int dropForPushedBreak(int id) {
        if (id == Block.AIR || Block.isLiquid(id) || id == Block.FIRE) return 0;
        if (id == Block.REDSTONE_WIRE) return Item.REDSTONE;
        if (id == Block.TRIPWIRE) return Item.STRING;
        if (id == Block.REDSTONE_TORCH_OFF) return Block.REDSTONE_TORCH;
        if (id == Block.REPEATER_ON) return Block.REPEATER;
        if (id == Block.COMPARATOR_ON) return Block.COMPARATOR;
        if (id == Block.LIT_REDSTONE_LAMP) return Block.REDSTONE_LAMP;
        return Item.exists[id] ? id : 0;
    }

    private static boolean addPushBranch(World w, int startX, int startY, int startZ, int originX, int originY, int originZ,
                                         int ignoreX, int ignoreY, int ignoreZ,
                                         int dx, int dy, int dz, int oppDx, int oppDy, int oppDz,
                                         List<int[]> toMove, List<int[]> toDestroy, HashSet<Long> visited) {
        int id = w.getBlock(startX, startY, startZ);
        if (id == Block.AIR || Block.isLiquid(id) || id == Block.FIRE) return true;
        int meta = w.getMeta(startX, startY, startZ);
        if (isPistonImmovable(id, meta)) return false;

        ArrayList<int[]> chain = new ArrayList<>();
        int cx = startX, cy = startY, cz = startZ;
        while (true) {
            if (cx == ignoreX && cy == ignoreY && cz == ignoreZ) break;
            if (cy <= Chunk.MIN_Y || cy >= Chunk.MAX_Y - 1 || w.getChunk(cx >> 4, cz >> 4) == null) return false;
            long k = World.blockKey(cx, cy, cz);
            if (visited.contains(k)) break;
            int curId = w.getBlock(cx, cy, cz);
            if (curId == Block.AIR) break;
            if (breaksWhenPushed(curId)) {
                visited.add(k);
                toDestroy.add(new int[]{cx, cy, cz, curId});
                if (toMove.size() + toDestroy.size() > 12) return false;
                break;
            }
            int curMeta = w.getMeta(cx, cy, cz);
            if (isPistonImmovable(curId, curMeta)) return false;
            visited.add(k);
            int[] node = {cx, cy, cz, curId, curMeta};
            chain.add(node);
            if (toMove.size() + chain.size() + toDestroy.size() > 12) return false;
            cx += dx; cy += dy; cz += dz;
        }
        toMove.addAll(chain);

        // Expand adhesion around any Slime or Honey block we just added
        for (int[] node : chain) {
            int bid = node[3];
            if (!isStickyBlock(bid)) continue;
            int bx = node[0], by = node[1], bz = node[2];
            for (int f = 0; f < 6; f++) {
                int nx = bx + Chunk.DX[f], ny = by + Chunk.DY[f], nz = bz + Chunk.DZ[f];
                if (nx == originX && ny == originY && nz == originZ) continue;
                if (nx == ignoreX && ny == ignoreY && nz == ignoreZ) continue;
                if (nx == bx + oppDx && ny == by + oppDy && nz == bz + oppDz) continue;
                int nid = w.getBlock(nx, ny, nz);
                if (nid == Block.AIR || Block.isLiquid(nid) || nid == Block.FIRE) continue;
                if (!canStickTogether(bid, nid)) continue;
                int nMeta = w.getMeta(nx, ny, nz);
                if (isPistonImmovable(nid, nMeta)) continue; // Immovable side blocks do NOT stick to Slime/Honey
                if (!visited.contains(World.blockKey(nx, ny, nz))) {
                    if (!addPushBranch(w, nx, ny, nz, originX, originY, originZ, ignoreX, ignoreY, ignoreZ, dx, dy, dz, oppDx, oppDy, oppDz, toMove, toDestroy, visited)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public boolean movePistonBlocks(World w, int px, int py, int pz, int dir, boolean extending, boolean stickyPull, Entities entities) {
        int dx = Chunk.DX[dir], dy = Chunk.DY[dir], dz = Chunk.DZ[dir];
        int mdx = extending ? dx : -dx, mdy = extending ? dy : -dy, mdz = extending ? dz : -dz;
        int oppDx = -mdx, oppDy = -mdy, oppDz = -mdz;
        int pId = w.getBlock(px, py, pz);
        int pMeta = w.getMeta(px, py, pz);
        boolean isStickyPiston = (pId == Block.STICKY_PISTON);

        int hx = px + dx, hy = py + dy, hz = pz + dz;
        if (hy <= Chunk.MIN_Y || hy >= Chunk.MAX_Y - 1 || w.getChunk(hx >> 4, hz >> 4) == null) return false;

        ArrayList<int[]> toMove = new ArrayList<>();
        ArrayList<int[]> toDestroy = new ArrayList<>();
        HashSet<Long> visited = new HashSet<>();

        if (extending) {
            int frontId = w.getBlock(hx, hy, hz);
            if (frontId != Block.AIR) {
                if (!addPushBranch(w, hx, hy, hz, px, py, pz, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, mdx, mdy, mdz, oppDx, oppDy, oppDz, toMove, toDestroy, visited)) {
                    return false;
                }
            }
        } else if (stickyPull) {
            int pullX = px + dx * 2, pullY = py + dy * 2, pullZ = pz + dz * 2;
            int pullId = w.getBlock(pullX, pullY, pullZ);
            if (pullId != Block.AIR && !Block.isLiquid(pullId) && pullId != Block.FIRE) {
                int pullMeta = w.getMeta(pullX, pullY, pullZ);
                if (!isPistonImmovable(pullId, pullMeta) && !breaksWhenPushed(pullId)) {
                    if (!addPushBranch(w, pullX, pullY, pullZ, px, py, pz, hx, hy, hz, mdx, mdy, mdz, oppDx, oppDy, oppDz, toMove, toDestroy, visited)) {
                        toMove.clear();
                        toDestroy.clear();
                    }
                }
            }
        }

        // Sort moving blocks farthest-first along motion vector (mdx, mdy, mdz)
        toMove.sort((a, b) -> Integer.compare(
                b[0] * mdx + b[1] * mdy + b[2] * mdz,
                a[0] * mdx + a[1] * mdy + a[2] * mdz));

        boolean prevMoving = pistonMoving;
        pistonMoving = true;
        try {
            // 1. Remove PistonHead before pulling blocks into (hx, hy, hz)
            if (!extending && w.getBlock(hx, hy, hz) == Block.PISTON_HEAD) {
                w.setBlock(hx, hy, hz, Block.AIR, 0, false);
            }
            // 2. Break fragile blocks
            for (int[] dNode : toDestroy) {
                w.setBlock(dNode[0], dNode[1], dNode[2], Block.AIR, 0, false);
                int dropId = dropForPushedBreak(dNode[3]);
                if (dropId > 0 && entities != null) {
                    entities.spawnDrop(dNode[0] + 0.5, dNode[1] + 0.4, dNode[2] + 0.5, new Item.Stack(dropId, 1));
                }
            }
            // 3. Move blocks safely
            for (int[] mNode : toMove) {
                w.setBlock(mNode[0], mNode[1], mNode[2], Block.AIR, 0, false);
            }
            for (int[] mNode : toMove) {
                int nx = mNode[0] + mdx, ny = mNode[1] + mdy, nz = mNode[2] + mdz;
                w.setBlock(nx, ny, nz, mNode[3], mNode[4], true);
                applyPistonEntityPush(w, nx, ny, nz, mNode[3], mdx, mdy, mdz, entities);
            }
            // 4. Update Piston base & Head
            if (extending) {
                w.setBlock(px, py, pz, pId, (pMeta & 7) | 8, true);
                w.setBlock(hx, hy, hz, Block.PISTON_HEAD, dir | (isStickyPiston ? 8 : 0), true);
            } else {
                w.setBlock(px, py, pz, pId, (pMeta & 7), true);
            }
        } finally {
            pistonMoving = prevMoving;
        }

        // 5. Post-move notifications & Observer pulses after releasing pistonMoving lock
        for (int[] dNode : toDestroy) {
            onBlockChanged(w, dNode[0], dNode[1], dNode[2], dNode[3], Block.AIR, entities);
            notifyObservers(w, dNode[0], dNode[1], dNode[2], dNode[3], Block.AIR, dNode[4], 0);
        }
        for (int[] mNode : toMove) {
            int sx = mNode[0], sy = mNode[1], sz = mNode[2];
            int curSrc = w.getBlock(sx, sy, sz);
            onBlockChanged(w, sx, sy, sz, mNode[3], curSrc, entities);
            notifyObservers(w, sx, sy, sz, mNode[3], curSrc, mNode[4], w.getMeta(sx, sy, sz));
        }
        for (int[] mNode : toMove) {
            int nx = mNode[0] + mdx, ny = mNode[1] + mdy, nz = mNode[2] + mdz;
            if (mNode[3] == Block.OBSERVER) scheduleTick(w, nx, ny, nz, Block.OBSERVER, 2);
            onBlockChanged(w, nx, ny, nz, Block.AIR, mNode[3], entities);
            notifyObservers(w, nx, ny, nz, Block.AIR, mNode[3], 0, mNode[4]);
        }
        onBlockChanged(w, hx, hy, hz, extending ? Block.AIR : Block.PISTON_HEAD, extending ? Block.PISTON_HEAD : Block.AIR, entities);
        notifyObservers(w, hx, hy, hz, extending ? Block.AIR : Block.PISTON_HEAD, extending ? Block.PISTON_HEAD : Block.AIR, 0, w.getMeta(hx, hy, hz));
        return true;
    }

    private static void applyPistonEntityPush(World w, int nx, int ny, int nz, int bid, int mdx, int mdy, int mdz, Entities entities) {
        double bx0 = nx, bx1 = nx + 1.0, by0 = ny, by1 = ny + 1.0, bz0 = nz, bz1 = nz + 1.0;
        Player p = w.currentPlayer;
        if (p != null && p.alive()) {
            boolean inside = p.x + Player.HW > bx0 && p.x - Player.HW < bx1
                    && p.z + Player.HW > bz0 && p.z - Player.HW < bz1
                    && p.y + p.curHeight() > by0 && p.y < by1 + 0.15;
            boolean onHoney = (bid == Block.HONEY_BLOCK)
                    && p.x + Player.HW > bx0 - mdx && p.x - Player.HW < bx1 - mdx
                    && p.z + Player.HW > bz0 - mdz && p.z - Player.HW < bz1 - mdz
                    && Math.abs(p.y - (by1 - mdy)) < 0.35;
            if (onHoney) {
                p.x += mdx; p.y += mdy; p.z += mdz;
            } else if (inside) {
                p.x += mdx * 0.55; p.y += Math.max(0, mdy) * 0.55; p.z += mdz * 0.55;
                if (bid == Block.SLIME_BLOCK && mdy > 0) {
                    p.vy = 1.0; p.onGround = false; p.fallDistance = 0;
                }
            }
        }
        if (entities != null) {
            for (Entities.Mob m : entities.mobs) {
                if (!m.alive()) continue;
                boolean inside = m.x + m.hw > bx0 && m.x - m.hw < bx1
                        && m.z + m.hw > bz0 && m.z - m.hw < bz1
                        && m.y + m.height > by0 && m.y < by1 + 0.15;
                boolean onHoney = (bid == Block.HONEY_BLOCK)
                        && m.x + m.hw > bx0 - mdx && m.x - m.hw < bx1 - mdx
                        && m.z + m.hw > bz0 - mdz && m.z - m.hw < bz1 - mdz
                        && Math.abs(m.y - (by1 - mdy)) < 0.35;
                if (onHoney) {
                    m.x += mdx; m.y += mdy; m.z += mdz;
                } else if (inside) {
                    m.x += mdx * 0.55; m.y += Math.max(0, mdy) * 0.55; m.z += mdz * 0.55;
                    if (bid == Block.SLIME_BLOCK && mdy > 0) {
                        m.vy = 1.0; m.onGround = false;
                    }
                }
            }
        }
    }

    private static int platePower(World w, int x, int y, int z, int id, Entities entities) {
        if (!Block.isPressurePlate(id)) return 0;
        int heavyCount = 0;
        int mobPlayerCount = 0;
        if (w.currentPlayer != null && w.currentPlayer.alive()) {
            Player p = w.currentPlayer;
            if (p.x + Player.HW > x && p.x - Player.HW < x + 1 && p.z + Player.HW > z && p.z - Player.HW < z + 1
                    && p.y <= y + 0.25 && p.y + p.curHeight() >= y) {
                mobPlayerCount++;
                heavyCount++;
            }
        }
        if (entities != null) {
            for (Entities.Mob m : entities.mobs) {
                if (!m.alive()) continue;
                if (m.x + m.hw > x && m.x - m.hw < x + 1 && m.z + m.hw > z && m.z - m.hw < z + 1
                        && m.y <= y + 0.25 && m.y + m.height >= y) {
                    mobPlayerCount++;
                    heavyCount++;
                }
            }
            for (Entities.Drop d : entities.drops) {
                if (d.x >= x - 0.15 && d.x <= x + 1.15 && d.z >= z - 0.15 && d.z <= z + 1.15
                        && d.y >= y - 0.15 && d.y <= y + 0.45) {
                    heavyCount++;
                }
            }
            for (Entities.Minecart mc : entities.minecarts) {
                if (mc.x + 0.49 > x && mc.x - 0.49 < x + 1 && mc.z + 0.49 > z && mc.z - 0.49 < z + 1
                        && mc.y <= y + 0.35 && mc.y + 0.7 >= y) {
                    heavyCount++;
                }
            }
        }
        if (Variants.type(id) == Block.STONE_PRESSURE_PLATE) return mobPlayerCount > 0 ? 15 : 0;
        if (Variants.type(id) == Block.OAK_PRESSURE_PLATE) return heavyCount > 0 ? 15 : 0;
        if (id == Block.LIGHT_WEIGHTED_PRESSURE_PLATE) return Math.min(15, heavyCount);
        if (id == Block.HEAVY_WEIGHTED_PRESSURE_PLATE) return heavyCount == 0 ? 0 : Math.min(15, (heavyCount + 9) / 10);
        return 0;
    }

    public void pressPressurePlate(World w, int x, int y, int z) {
        int id = w.getBlock(x, y, z);
        if (!Block.isPressurePlate(id)) return;
        int prev = w.getMeta(x, y, z) & 15;
        int pwr = platePower(w, x, y, z, id, w.currentEntities);
        if (pwr != prev) {
            w.setBlock(x, y, z, id, pwr, true);
            if (prev == 0 && pwr > 0) Audio.redstoneClick(x + 0.5, y + 0.1, z + 0.5, 0.6f);
            else if (prev > 0 && pwr == 0) Audio.redstoneClick(x + 0.5, y + 0.1, z + 0.5, 0.5f);
        }
        if (pwr > 0) scheduleTick(w, x, y, z, id, 20);
    }

    /** Player RMB interactions for Lever, Buttons, Repeater delay, Comparator mode, Daylight Detector, and Oak Trapdoor. */
    public boolean interact(World w, int x, int y, int z, int id, Entities entities) {
        int m = w.getMeta(x, y, z);
        if (id == Block.LEVER) {
            int nm = m ^ 8;
            w.setBlock(x, y, z, id, nm, true);
            Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, (nm & 8) != 0 ? 0.6f : 0.5f);
            return true;
        }
        if (Block.isButton(id)) {
            if ((m & 8) == 0) {
                w.setBlock(x, y, z, id, m | 8, true);
                Audio.redstoneClick(x + 0.5, y + 0.5, z + 0.5, 0.6f);
                scheduleTick(w, x, y, z, id, Variants.type(id) == Block.STONE_BUTTON ? 20 : 30);
            }
            return true;
        }
        if (Block.isRepeater(id)) {
            int dir = m & 3;
            int del = ((m >> 2) + 1) & 3;
            w.setBlock(x, y, z, id, dir | (del << 2), true);
            Audio.redstoneClick(x + 0.5, y + 0.1, z + 0.5, 0.55f);
            return true;
        }
        if (Block.isComparator(id)) {
            w.setBlock(x, y, z, id, m ^ 4, true);
            Audio.redstoneClick(x + 0.5, y + 0.1, z + 0.5, 0.55f);
            return true;
        }
        if (id == Block.DAYLIGHT_DETECTOR) {
            w.setBlock(x, y, z, id, m ^ 1, true);
            Audio.redstoneClick(x + 0.5, y + 0.25, z + 0.5, 0.55f);
            return true;
        }
        if (Variants.type(id) == Block.OAK_TRAPDOOR) {
            int nm = m ^ 4;
            w.setBlock(x, y, z, id, nm, true);
            Audio.trapdoorToggle(false, (nm & 4) != 0, x + 0.5, y + 0.5, z + 0.5);
            return true;
        }
        if (id == Block.IRON_DOOR || id == Block.IRON_TRAPDOOR) {
            return false;
        }
        return false;
    }
}
