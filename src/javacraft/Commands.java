package javacraft;

import org.joml.Vector3f;

import java.util.*;

/**
 * Full Minecraft 1.21.1 command engine supporting target selectors (@p/@a/@r/@e/@s/@n),
 * relative (~) and local (^) coordinates, 1.21 item components, Scoreboard, Title/Actionbar,
 * /tick rate|freeze|step|sprint, WorldBorder, /fill /clone /fillbiome /random /damage /effect /enchant /execute.
 */
public final class Commands {
    // ------------------------------------------------------------------ /tick state
    public float tickRate = 20.0f;
    public boolean tickFrozen = false;
    public int tickStepRemaining = 0;
    public int tickSprintRemaining = 0;
    private int sprintElapsedTicks = 0;
    private long sprintStartNanos = 0L;
    public double lastMspt = 0.0;
    private long tickNanosAcc = 0L;
    private int tickNanosSamples = 0;

    public void recordTickNanos(long ns) {
        tickNanosAcc += ns;
        if (++tickNanosSamples >= 20) {
            lastMspt = (tickNanosAcc / (double) tickNanosSamples) / 1_000_000.0;
            tickNanosAcc = 0L;
            tickNanosSamples = 0;
        }
    }

    // ------------------------------------------------------------------ /title & /actionbar state
    public String titleText = "";
    public String subtitleText = "";
    public int titleFadeIn = 10, titleStay = 70, titleFadeOut = 20;
    public int titleTimer = 0, titleTotal = 0;
    public int titleColor = 0xFFFFFFFF;
    public int subtitleColor = 0xFFFFFFFF;

    public String actionbarText = "";
    public int actionbarTimer = 0;
    public int actionbarColor = 0xFFFFFFFF;

    // ------------------------------------------------------------------ /scoreboard state
    public static final class Objective {
        public final String name;
        public String criteria;
        public String displayName;
        public final Map<String, Integer> scores = new LinkedHashMap<>();

        Objective(String n, String c, String dn) {
            name = n; criteria = c; displayName = dn;
        }
    }

    public final Map<String, Objective> objectives = new LinkedHashMap<>();
    public String sidebarObjective = null;
    public String listObjective = null;
    public String belownameObjective = null;

    // ------------------------------------------------------------------ /worldborder & /random state
    public double worldBorderCenterX = 0.0, worldBorderCenterZ = 0.0;
    public double worldBorderSize = 60_000_000.0;
    public double worldBorderDamageAmount = 0.2;
    public double worldBorderDamageBuffer = 5.0;
    public int worldBorderWarningDist = 5;
    public int worldBorderWarningTime = 15;
    private final Map<String, Random> randomSeqs = new HashMap<>();

    public void reset() {
        tickRate = 20.0f;
        tickFrozen = false;
        tickStepRemaining = 0;
        tickSprintRemaining = 0;
        sprintElapsedTicks = 0;
        lastMspt = 0.0;
        tickNanosAcc = 0L;
        tickNanosSamples = 0;
        titleText = "";
        subtitleText = "";
        titleFadeIn = 10; titleStay = 70; titleFadeOut = 20;
        titleTimer = 0; titleTotal = 0;
        titleColor = 0xFFFFFFFF; subtitleColor = 0xFFFFFFFF;
        actionbarText = ""; actionbarTimer = 0; actionbarColor = 0xFFFFFFFF;
        objectives.clear();
        sidebarObjective = null; listObjective = null; belownameObjective = null;
        worldBorderCenterX = 0.0; worldBorderCenterZ = 0.0;
        worldBorderSize = 60_000_000.0;
        worldBorderDamageAmount = 0.2; worldBorderDamageBuffer = 5.0;
        worldBorderWarningDist = 5; worldBorderWarningTime = 15;
        randomSeqs.clear();
    }

    public void tickUI(Game game) {
        if (titleTimer > 0) titleTimer--;
        if (actionbarTimer > 0) actionbarTimer--;
        if (game != null && game.world != null && game.player != null && !objectives.isEmpty()) {
            Player p = game.player;
            World w = game.world;
            String pn = Settings.safePlayerName();
            for (Objective obj : objectives.values()) {
                switch (obj.criteria) {
                    case "health": obj.scores.put(pn, Math.round(p.health)); break;
                    case "xp": obj.scores.put(pn, Math.round(p.xpProgress * Player.xpForNextLevel(p.xpLevel))); break;
                    case "level": obj.scores.put(pn, p.xpLevel); break;
                    case "deathCount": obj.scores.put(pn, w.stats.deaths); break;
                    case "totalKillCount": {
                        int kills = 0;
                        for (int k : w.stats.mobsKilled) kills += k;
                        obj.scores.put(pn, kills);
                        break;
                    }
                }
            }
        }
    }

    public void onTickStepCompleted(Game game) {
        if (tickStepRemaining > 0 && --tickStepRemaining == 0 && game != null) {
            game.ui.addChat("Пошаговое выполнение тиков завершено.", 0xFF88FF88);
        }
        if (tickSprintRemaining > 0) {
            sprintElapsedTicks++;
            if (--tickSprintRemaining == 0 && game != null) {
                double sec = Math.max(0.001, (System.nanoTime() - sprintStartNanos) / 1_000_000_000.0);
                double tps = sprintElapsedTicks / sec;
                double mspt = (sec * 1000.0) / Math.max(1, sprintElapsedTicks);
                game.ui.addChat(String.format(Locale.US, "Спринт завершён (%d тиков за %.2f с, %.1f TPS, %.2f мс/тик).",
                        sprintElapsedTicks, sec, tps, mspt), 0xFF88FF88);
            }
        }
    }

    // ------------------------------------------------------------------ Target Selection
    public static final class Targets {
        public boolean player;
        public final List<Entities.Mob> mobs = new ArrayList<>();

        public int count() { return (player ? 1 : 0) + mobs.size(); }
        public boolean empty() { return !player && mobs.isEmpty(); }
    }

    private static boolean matchRange(double v, String spec) {
        int dots = spec.indexOf("..");
        if (dots < 0) return Math.abs(v - Double.parseDouble(spec)) < 1e-6;
        String lo = spec.substring(0, dots), hi = spec.substring(dots + 2);
        if (!lo.isEmpty() && v < Double.parseDouble(lo)) return false;
        if (!hi.isEmpty() && v > Double.parseDouble(hi)) return false;
        return true;
    }

    public static Targets resolveTargets(Game game, String raw, double rx, double ry, double rz, Entities.Mob selfMob) {
        Targets res = new Targets();
        if (raw == null || raw.isEmpty() || game.world == null) return res;
        String s = raw.trim();
        if (!s.startsWith("@")) {
            if (s.equalsIgnoreCase(Settings.safePlayerName()) || s.equalsIgnoreCase("Игрок") || s.equalsIgnoreCase("player") || s.equalsIgnoreCase("Steve")) {
                res.player = true;
                return res;
            }
            for (Entities.Mob m : game.entities.mobs) {
                if (m.customName != null && m.customName.equalsIgnoreCase(s)) res.mobs.add(m);
            }
            return res;
        }
        int br = s.indexOf('[');
        if (br >= 0 && !s.endsWith("]")) {
            throw new IllegalArgumentException("Незакрытая скобка селектора: " + s);
        }
        String base = (br >= 0 ? s.substring(0, br) : s).toLowerCase();
        String argsStr = (br >= 0) ? s.substring(br + 1, s.length() - 1) : "";

        double refX = rx, refY = ry, refZ = rz;
        int limit = base.equals("@p") || base.equals("@r") || base.equals("@n") || base.equals("@s") ? 1 : Integer.MAX_VALUE;
        String sort = base.equals("@p") || base.equals("@n") ? "nearest" : (base.equals("@r") ? "random" : "arbitrary");
        List<String[]> filters = new ArrayList<>();
        if (!argsStr.isEmpty()) {
            for (String part : splitCommaTopLevel(argsStr)) {
                int eq = part.indexOf('=');
                if (eq <= 0) continue;
                String k = part.substring(0, eq).trim().toLowerCase();
                String v = part.substring(eq + 1).trim();
                switch (k) {
                    case "x": refX = parseFiniteDouble(v); break;
                    case "y": refY = parseFiniteDouble(v); break;
                    case "z": refZ = parseFiniteDouble(v); break;
                    case "limit": limit = Math.max(0, Integer.parseInt(v)); break;
                    case "sort": sort = v.toLowerCase(); break;
                    default: filters.add(new String[]{k, v}); break;
                }
            }
        }

        if (base.equals("@s")) {
            if (selfMob != null) {
                if (matchesMobFilters(selfMob, refX, refY, refZ, filters)) res.mobs.add(selfMob);
            } else if (matchesPlayerFilters(game, refX, refY, refZ, filters)) {
                res.player = true;
            }
            return res;
        }

        boolean allowPlayers = !base.equals("@e") && !base.equals("@n");
        boolean allowMobs = base.equals("@e") || base.equals("@n");
        // If @e has type=player allow player too unless excluded
        if (base.equals("@e") || base.equals("@n")) allowPlayers = true;

        final class Cand {
            final boolean isP;
            final Entities.Mob mob;
            final double dist2;
            Cand(boolean p, Entities.Mob m, double d2) { isP = p; mob = m; dist2 = d2; }
        }
        List<Cand> cands = new ArrayList<>();
        if (allowPlayers && matchesPlayerFilters(game, refX, refY, refZ, filters)) {
            double dx = game.player.x - refX, dy = game.player.y - refY, dz = game.player.z - refZ;
            cands.add(new Cand(true, null, dx * dx + dy * dy + dz * dz));
        }
        if (allowMobs) {
            for (Entities.Mob m : game.entities.mobs) {
                if (m.health <= 0) continue;
                if (matchesMobFilters(m, refX, refY, refZ, filters)) {
                    double dx = m.x - refX, dy = m.y - refY, dz = m.z - refZ;
                    cands.add(new Cand(false, m, dx * dx + dy * dy + dz * dz));
                }
            }
        }
        if (sort.equals("nearest")) cands.sort(Comparator.comparingDouble(a -> a.dist2));
        else if (sort.equals("furthest")) cands.sort((a, b) -> Double.compare(b.dist2, a.dist2));
        else if (sort.equals("random")) Collections.shuffle(cands);

        for (int i = 0; i < cands.size() && i < limit; i++) {
            Cand c = cands.get(i);
            if (c.isP) res.player = true;
            else res.mobs.add(c.mob);
        }
        return res;
    }

    private static boolean matchesPlayerFilters(Game game, double rx, double ry, double rz, List<String[]> filters) {
        Player p = game.player;
        for (String[] f : filters) {
            String k = f[0], v = f[1];
            boolean neg = v.startsWith("!");
            String val = neg ? v.substring(1) : v;
            if (val.startsWith("minecraft:")) val = val.substring(10);
            boolean ok;
            switch (k) {
                case "type": ok = val.equalsIgnoreCase("player"); break;
                case "name": ok = val.equalsIgnoreCase(Settings.safePlayerName()) || val.equalsIgnoreCase("Игрок") || val.equalsIgnoreCase("player") || val.equalsIgnoreCase("Steve"); break;
                case "tag": ok = val.isEmpty() ? p.tags.isEmpty() : p.tags.contains(val); break;
                case "distance": ok = matchRange(Math.sqrt((p.x - rx) * (p.x - rx) + (p.y - ry) * (p.y - ry) + (p.z - rz) * (p.z - rz)), val); break;
                case "gamemode": ok = gameModeMatches(game.world.gameMode, val); break;
                case "level": ok = matchRange(p.xpLevel, val); break;
                default: ok = true; break;
            }
            if (neg ? ok : !ok) return false;
        }
        return true;
    }

    private static boolean matchesMobFilters(Entities.Mob m, double rx, double ry, double rz, List<String[]> filters) {
        String key = MobRegistry.get(m.type).key;
        for (String[] f : filters) {
            String k = f[0], v = f[1];
            boolean neg = v.startsWith("!");
            String val = neg ? v.substring(1) : v;
            if (val.startsWith("minecraft:")) val = val.substring(10);
            boolean ok;
            switch (k) {
                case "type": ok = val.equalsIgnoreCase(key); break;
                case "name": ok = m.customName != null && stripQuotes(val).equalsIgnoreCase(m.customName); break;
                case "tag": ok = val.isEmpty() ? m.tags.isEmpty() : m.tags.contains(val); break;
                case "distance": ok = matchRange(Math.sqrt((m.x - rx) * (m.x - rx) + (m.y - ry) * (m.y - ry) + (m.z - rz) * (m.z - rz)), val); break;
                case "gamemode": ok = false; break;
                default: ok = true; break;
            }
            if (neg ? ok : !ok) return false;
        }
        return true;
    }

    private static boolean gameModeMatches(int gm, String val) {
        String low = val.toLowerCase();
        if (low.equals("0") || low.equals("survival") || low.equals("s")) return gm == 0;
        if (low.equals("1") || low.equals("creative") || low.equals("c")) return gm == 1;
        if (low.equals("2") || low.equals("adventure") || low.equals("a")) return gm == 2;
        if (low.equals("3") || low.equals("spectator") || low.equals("sp")) return gm == 3;
        return false;
    }

    // ------------------------------------------------------------------ Coordinates & Tokenizers
    private static double parseFiniteDouble(String s) {
        double v = Double.parseDouble(s);
        if (!Double.isFinite(v)) throw new IllegalArgumentException("Недопустимое число: " + s);
        return v;
    }

    private static float parseFiniteFloat(String s) {
        float v = Float.parseFloat(s);
        if (!Float.isFinite(v)) throw new IllegalArgumentException("Недопустимое число: " + s);
        return v;
    }

    public static double[] parseVec3(String sx, String sy, String sz, double ox, double oy, double oz, float yaw, float pitch) {
        boolean cx = sx.startsWith("^"), cyFlag = sy.startsWith("^"), cz = sz.startsWith("^");
        if (cx || cyFlag || cz) {
            if (!(cx && cyFlag && cz)) {
                throw new IllegalArgumentException("Нельзя смешивать локальные (^) и мировые координаты.");
            }
            double left = sx.equals("^") ? 0 : parseFiniteDouble(sx.substring(1));
            double up = sy.equals("^") ? 0 : parseFiniteDouble(sy.substring(1));
            double fwd = sz.equals("^") ? 0 : parseFiniteDouble(sz.substring(1));
            double cy = Math.cos(yaw), syw = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
            // Player.lookDir(): (-sin(yaw)*cos(pitch), sin(pitch), -cos(yaw)*cos(pitch)) -> match yaw conventions via lookDir
            Vector3f look = new Vector3f((float) (-syw * cp), (float) sp, (float) (-cy * cp)).normalize();
            double lx = look.z, lz = -look.x;
            double llen = Math.hypot(lx, lz);
            if (llen < 1e-5) { lx = -cy; lz = syw; llen = Math.hypot(lx, lz); }
            lx /= llen; lz /= llen;
            // localUp = look x left (ly = 0)
            double ux = look.y * lz;
            double uy = look.z * lx - look.x * lz;
            double uz = -look.y * lx;
            return new double[]{
                    ox + lx * left + ux * up + look.x * fwd,
                    oy + uy * up + look.y * fwd,
                    oz + lz * left + uz * up + look.z * fwd
            };
        }
        return new double[]{parseCoord(sx, ox), parseCoord(sy, oy), parseCoord(sz, oz)};
    }

    public static double parseCoord(String s, double base) {
        if (s.equals("~")) return base;
        if (s.startsWith("~")) return base + parseFiniteDouble(s.substring(1));
        return parseFiniteDouble(s);
    }

    public static int parseDimensionId(String s) {
        if (s == null) return -1;
        switch (s.toLowerCase()) {
            case "0": case "overworld": case "minecraft:overworld": return 0;
            case "1": case "nether": case "the_nether": case "minecraft:nether": case "minecraft:the_nether": return 1;
            case "2": case "end": case "the_end": case "minecraft:end": case "minecraft:the_end": return 2;
            default: return -1;
        }
    }

    public static String[] splitArgs(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int depthSq = 0, depthCurly = 0;
        char quote = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quote != 0) {
                cur.append(c);
                if (c == '\\' && i + 1 < line.length()) { cur.append(line.charAt(++i)); continue; }
                if (c == quote) quote = 0;
                continue;
            }
            if (c == '"' || c == '\'') { quote = c; cur.append(c); continue; }
            if (c == '[') depthSq++;
            else if (c == ']' && depthSq > 0) depthSq--;
            else if (c == '{') depthCurly++;
            else if (c == '}' && depthCurly > 0) depthCurly--;
            if (Character.isWhitespace(c) && depthSq == 0 && depthCurly == 0) {
                if (cur.length() > 0) { out.add(cur.toString()); cur.setLength(0); }
            } else {
                cur.append(c);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out.toArray(new String[0]);
    }

    private static List<String> splitCommaTopLevel(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int d = 0; char q = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (q != 0) {
                cur.append(c);
                if (c == '\\' && i + 1 < s.length()) { cur.append(s.charAt(++i)); continue; }
                if (c == q) q = 0;
                continue;
            }
            if (c == '"' || c == '\'') { q = c; cur.append(c); continue; }
            if (c == '{' || c == '[') d++;
            else if ((c == '}' || c == ']') && d > 0) d--;
            if (c == ',' && d == 0) { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    private static String stripQuotes(String s) {
        if (s == null) return "";
        String t = s.trim();
        if (t.length() >= 2 && ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'")))) {
            t = t.substring(1, t.length() - 1);
        }
        return t.replace("\\\"", "\"").replace("\\'", "'");
    }

    private static String extractTextComponent(String raw) {
        String t = raw.trim();
        if (t.startsWith("{")) {
            int ti = t.indexOf("\"text\"");
            if (ti >= 0) {
                int col = t.indexOf(':', ti + 6);
                if (col >= 0) {
                    int q1 = t.indexOf('"', col + 1);
                    if (q1 >= 0) {
                        int q2 = q1 + 1;
                        while (q2 < t.length() && (t.charAt(q2) != '"' || t.charAt(q2 - 1) == '\\')) q2++;
                        return t.substring(q1 + 1, q2).replace("\\\"", "\"");
                    }
                }
            }
        }
        return stripQuotes(t);
    }

    private static int extractJsonColor(String raw) {
        if (raw == null || !raw.trim().startsWith("{")) return 0xFFFFFFFF;
        int ci = raw.indexOf("\"color\"");
        if (ci < 0) return 0xFFFFFFFF;
        int col = raw.indexOf(':', ci + 7);
        int q1 = col >= 0 ? raw.indexOf('"', col + 1) : -1;
        int q2 = q1 >= 0 ? raw.indexOf('"', q1 + 1) : -1;
        if (q1 < 0 || q2 < 0) return 0xFFFFFFFF;
        String c = raw.substring(q1 + 1, q2).toLowerCase();
        switch (c) {
            case "red": return 0xFFFF5555;
            case "dark_red": return 0xFFAA0000;
            case "gold": return 0xFFFFAA00;
            case "yellow": return 0xFFFFFF55;
            case "green": return 0xFF55FF55;
            case "dark_green": return 0xFF00AA00;
            case "aqua": return 0xFF55FFFF;
            case "dark_aqua": return 0xFF00AAAA;
            case "blue": return 0xFF5555FF;
            case "light_purple": return 0xFFFF55FF;
            case "dark_purple": return 0xFFAA00AA;
            case "gray": return 0xFFAAAAAA;
            case "dark_gray": return 0xFF555555;
            default: return 0xFFFFFFFF;
        }
    }

    public static Item.Stack parseItemSpec(String spec, int count) {
        String s = spec.trim();
        int br = s.indexOf('[');
        String base = (br >= 0 ? s.substring(0, br) : s);
        int id = Item.findByName(base);
        if (id <= 0 || id >= Item.MAX || !Item.exists[id]) return null;
        int cnt = Math.max(1, Math.min(Item.maxStack[id], count));
        Item.Stack st = new Item.Stack(id, cnt);
        if (br >= 0 && s.endsWith("]")) {
            String inner = s.substring(br + 1, s.length() - 1);
            for (String comp : splitCommaTopLevel(inner)) {
                int eq = comp.indexOf('=');
                if (eq <= 0) continue;
                String k = comp.substring(0, eq).trim().toLowerCase();
                if (k.startsWith("minecraft:")) k = k.substring(10);
                String v = comp.substring(eq + 1).trim();
                if (k.equals("custom_name") || k.equals("item_name")) {
                    st.customName = extractTextComponent(stripQuotes(v));
                } else if (k.equals("damage")) {
                    try {
                        int maxD = Item.maxDamage[st.id];
                        st.damage = maxD > 0 ? Math.max(0, Math.min(maxD, Integer.parseInt(v))) : 0;
                    } catch (Exception ignored) {}
                } else if (k.equals("enchantments") || k.equals("stored_enchantments")) {
                    parseEnchantMap(st, v);
                }
            }
        }
        return st;
    }

    private static void parseEnchantMap(Item.Stack st, String raw) {
        String s = raw.trim();
        if (s.startsWith("{") && s.endsWith("}")) s = s.substring(1, s.length() - 1).trim();
        int li = s.indexOf("levels:");
        if (li >= 0) {
            int b1 = s.indexOf('{', li), b2 = s.lastIndexOf('}');
            if (b1 >= 0 && b2 > b1) s = s.substring(b1 + 1, b2);
        }
        for (String pair : splitCommaTopLevel(s)) {
            int c = pair.indexOf(':');
            if (c <= 0) continue;
            String ek = stripQuotes(pair.substring(0, c)).toLowerCase();
            if (ek.startsWith("minecraft:")) ek = ek.substring(10);
            try {
                int lvl = Integer.parseInt(pair.substring(c + 1).replaceAll("[^0-9-]", ""));
                if (lvl > 0 && Enchantments.get(ek) != null) st.setEnchant(ek, lvl);
            } catch (Exception ignored) {}
        }
    }

    private static int findBlockByName(String raw) {
        if (raw == null) return -1;
        String clean = raw.trim();
        int br = clean.indexOf('[');
        if (br >= 0) clean = clean.substring(0, br);
        int id = Item.findByName(clean);
        if (id >= 0 && id < Block.COUNT && Block.exists[id]) return id;
        String norm = clean.toLowerCase();
        if (norm.startsWith("minecraft:")) norm = norm.substring(10);
        if (norm.equals("air") || norm.equals("cave_air") || norm.equals("void_air")) return Block.AIR;
        for (int b = 0; b < Block.COUNT; b++) {
            if (Block.exists[b] && Block.key[b] != null && Block.key[b].equalsIgnoreCase(norm)) return b;
        }
        return -1;
    }

    private static int findBiomeByName(String raw) {
        if (raw == null) return -1;
        String s = raw.trim().toLowerCase();
        if (s.startsWith("minecraft:")) s = s.substring(10);
        for (int i = 0; i < WorldGen.BIOME_KEYS.length; i++) {
            if (WorldGen.BIOME_KEYS[i].equalsIgnoreCase(s)) return i;
        }
        try {
            int idx = Integer.parseInt(s);
            if (idx >= 0 && idx < WorldGen.BIOME_NAMES.length) return idx;
        } catch (Exception ignored) {}
        return -1;
    }

    // ------------------------------------------------------------------ Command Entrypoint
    public boolean tryExecute(Game game, String msg) {
        if (msg == null || !msg.startsWith("/")) return false;
        String[] p = splitArgs(msg.substring(1).trim());
        if (p.length == 0) return true;
        String cmd = p[0].toLowerCase();
        if (cmd.startsWith("minecraft:")) cmd = cmd.substring(10);
        boolean isCheat = !cmd.equals("help") && !cmd.equals("coords") && !cmd.equals("seed") && !cmd.equals("save");
        if (isCheat && !game.world.allowCommands) {
            game.ui.addChat("У вас нет прав на выполнение команд (читы отключены).", 0xFFFF5555);
            return true;
        }
        try {
            return dispatch(game, cmd, p, game.player.x, game.player.y, game.player.z,
                    game.player.yaw, game.player.pitch, null);
        } catch (Exception e) {
            game.ui.addChat("Ошибка в команде: " + e.getMessage(), 0xFFFF7777);
            return true;
        }
    }

    private boolean dispatch(Game game, String cmd, String[] p,
                             double srcX, double srcY, double srcZ, float srcYaw, float srcPitch,
                             Entities.Mob selfMob) {
        World world = game.world;
        Player player = game.player;
        Entities entities = game.entities;
        UI ui = game.ui;

        switch (cmd) {
            case "help":
                ui.addChat("Команды JavaCraft 1.21.1 (Tab — автодополнение):", 0xFFFFFF55);
                ui.addChat("/gamemode, /difficulty, /gamerule, /time, /weather, /tick, /worldborder", 0xFFFFFF99);
                ui.addChat("/tp, /dimension, /execute, /locate <structure|biome>, /setworldspawn, /spawnpoint", 0xFFFFFF99);
                ui.addChat("/give, /item, /clear, /enchant, /effect, /damage, /attribute, /xp, /tag", 0xFFFFFF99);
                ui.addChat("/setblock, /fill, /clone, /fillbiome, /summon, /kill, /spreadplayers", 0xFFFFFF99);
                ui.addChat("/scoreboard, /title, /say, /me, /tellraw, /msg, /playsound, /stopsound, /particle, /random, /advancement", 0xFFFFFF99);
                return true;

            case "gm": case "gamemode": {
                if (p.length < 2) { ui.addChat("Использование: /gamemode <survival|creative|adventure|spectator>", 0xFFFF8888); return true; }
                String gmArg = p[1].toLowerCase();
                int nm = (gmArg.equals("1") || gmArg.equals("creative") || gmArg.equals("c")) ? 1
                        : (gmArg.equals("2") || gmArg.equals("adventure") || gmArg.equals("a")) ? 2
                        : (gmArg.equals("3") || gmArg.equals("spectator") || gmArg.equals("sp")) ? 3 : 0;
                game.setGameMode(nm);
                return true;
            }

            case "tick": {
                if (p.length < 2) { ui.addChat("Использование: /tick <rate|query|freeze|unfreeze|step|sprint>", 0xFFFF8888); return true; }
                String sub = p[1].toLowerCase();
                if (sub.equals("query")) {
                    String st = tickFrozen ? "заморожено" : String.format(Locale.US, "%.1f тик/с", tickRate);
                    ui.addChat(String.format(Locale.US, "Тикрейт: %s | Среднее время тика: %.2f мс", st, lastMspt), 0xFF88EEFF);
                } else if (sub.equals("rate") && p.length >= 3) {
                    tickRate = Math.max(1.0f, Math.min(10000.0f, parseFiniteFloat(p[2])));
                    ui.addChat(String.format(Locale.US, "Целевая частота тиков: %.1f TPS.", tickRate), 0xFF88FF88);
                } else if (sub.equals("freeze")) {
                    tickFrozen = true;
                    tickStepRemaining = 0;
                    ui.addChat("Время игры заморожено (/tick unfreeze для возобновления).", 0xFF88FF88);
                } else if (sub.equals("unfreeze")) {
                    tickFrozen = false;
                    tickStepRemaining = 0;
                    ui.addChat("Игра возобновлена.", 0xFF88FF88);
                } else if (sub.equals("step")) {
                    if (!tickFrozen) { ui.addChat("Сначала заморозьте игру через /tick freeze.", 0xFFFF8888); return true; }
                    if (p.length >= 3 && p[2].equalsIgnoreCase("stop")) {
                        tickStepRemaining = 0;
                        ui.addChat("Пошаговое выполнение остановлено.", 0xFF88FF88);
                    } else {
                        int n = p.length >= 3 ? Math.max(1, parseTimeDuration(p[2])) : 1;
                        tickStepRemaining = n;
                        ui.addChat("Выполнение тиков: " + n, 0xFF88FF88);
                    }
                } else if (sub.equals("sprint")) {
                    if (p.length >= 3 && p[2].equalsIgnoreCase("stop")) {
                        tickSprintRemaining = 0;
                        ui.addChat("Спринт тиков остановлен.", 0xFF88FF88);
                    } else {
                        int n = p.length >= 3 ? Math.max(1, parseTimeDuration(p[2])) : 100;
                        tickSprintRemaining = n;
                        sprintElapsedTicks = 0;
                        sprintStartNanos = System.nanoTime();
                        ui.addChat("Запущен спринт тиков: " + n, 0xFF88FF88);
                    }
                } else {
                    ui.addChat("Использование: /tick <rate <n>|query|freeze|unfreeze|step [n|stop]|sprint [n|stop]>", 0xFFFF8888);
                }
                return true;
            }

            case "effect": {
                if (p.length < 3) { ui.addChat("Использование: /effect <give|clear> <цель> ...", 0xFFFF8888); return true; }
                String action = p[1].toLowerCase();
                Targets t = resolveTargets(game, p[2], srcX, srcY, srcZ, selfMob);
                if (t.empty()) { ui.addChat("Сущность не найдена.", 0xFFFF5555); return true; }
                if (action.equals("clear")) {
                    String eff = p.length >= 4 ? StatusEffects.normalizeId(p[3]) : null;
                    int cleared = 0;
                    if (t.player) {
                        if (eff == null) { player.clearEffects(); cleared++; }
                        else if (player.clearEffect(eff)) cleared++;
                    }
                    for (Entities.Mob m : t.mobs) {
                        if (eff == null) { if (!m.effects.isEmpty()) { m.effects.clear(); cleared++; } }
                        else if (m.effects.remove(eff) != null) cleared++;
                    }
                    ui.addChat("Сняты эффекты (" + cleared + " цел.).", 0xFF88FF88);
                } else if (action.equals("give") && p.length >= 4) {
                    String eff = StatusEffects.normalizeId(p[3]);
                    StatusEffects.Def def = StatusEffects.get(eff);
                    if (def == null) { ui.addChat("Неизвестный эффект: " + p[3], 0xFFFF5555); return true; }
                    int ticks = def.instant ? 1 : 30 * 20;
                    if (p.length >= 5) {
                        if (p[4].equalsIgnoreCase("infinite")) ticks = 100_000_000;
                        else ticks = Math.max(1, Integer.parseInt(p[4]) * (def.instant ? 1 : 20));
                    }
                    int amp = p.length >= 6 ? Math.max(0, Math.min(255, Integer.parseInt(p[5]))) : 0;
                    boolean hide = p.length >= 7 && Boolean.parseBoolean(p[6]);
                    int applied = 0;
                    if (t.player && player.applyEffect(eff, ticks, amp, hide)) applied++;
                    for (Entities.Mob m : t.mobs) {
                        if (eff.equals("instant_health")) m.health = Math.min(m.maxHealth, m.health + 4f * (1 << Math.min(6, amp)));
                        else if (eff.equals("instant_damage")) entities.hurtMob(m, 6f * (1 << Math.min(6, amp)), 0, 0, 0, null, false);
                        else m.effects.put(eff, new int[]{ticks, amp});
                        applied++;
                    }
                    ui.addChat("Применён эффект " + def.nameRu + " (уровень " + (amp + 1) + ") к " + applied + " цел.", 0xFF88FF88);
                } else {
                    ui.addChat("Использование: /effect <give <цель> <эффект> [сек|infinite] [уровень] [true|false]|clear>", 0xFFFF8888);
                }
                return true;
            }

            case "enchant": {
                if (p.length < 3) { ui.addChat("Использование: /enchant <цель> <зачарование> [уровень]", 0xFFFF8888); return true; }
                Targets t = resolveTargets(game, p[1], srcX, srcY, srcZ, selfMob);
                Enchantments.Def def = Enchantments.get(p[2]);
                if (def == null) { ui.addChat("Неизвестное зачарование: " + p[2], 0xFFFF5555); return true; }
                int lvl = p.length >= 4 ? Integer.parseInt(p[3]) : 1;
                if (lvl < 1 || lvl > def.maxLevel) {
                    ui.addChat("Уровень зачарования " + def.id + " должен быть от 1 до " + def.maxLevel, 0xFFFF5555);
                    return true;
                }
                if (!t.player) { ui.addChat("Цель не держит предмет.", 0xFFFF5555); return true; }
                Item.Stack held = player.held();
                if (Item.empty(held)) { ui.addChat("Игрок не держит предмет в руке.", 0xFFFF5555); return true; }
                if (!Enchantments.canApplyTo(def.id, held.id)) {
                    ui.addChat("Зачарование \"" + def.nameRu + "\" не подходит для этого предмета.", 0xFFFF5555);
                    return true;
                }
                if (held.enchants != null) {
                    for (String existing : held.enchants.keySet()) {
                        if (!existing.equals(def.id) && !Enchantments.compatible(existing, def.id)) {
                            ui.addChat("Конфликт зачарований: " + def.id + " несовместимо с " + existing, 0xFFFF5555);
                            return true;
                        }
                    }
                }
                held.setEnchant(def.id, lvl);
                ui.addChat("Зачаровано: " + def.nameRu + " " + Enchantments.formatRoman(lvl), 0xFF88FF88);
                return true;
            }

            case "damage": {
                if (p.length < 3) { ui.addChat("Использование: /damage <цель> <урон> [тип]", 0xFFFF8888); return true; }
                Targets t = resolveTargets(game, p[1], srcX, srcY, srcZ, selfMob);
                if (t.empty()) { ui.addChat("Цель не найдена.", 0xFFFF5555); return true; }
                float dmg = Math.max(0f, parseFiniteFloat(p[2]));
                String dtype = p.length >= 4 ? p[3].toLowerCase() : "generic";
                DamageSource ds = parseDamageSource(dtype);
                if (t.player) {
                    player.invulnTimer = 0;
                    player.hurt(world, entities, ds, dmg, 0, 0, 0);
                }
                for (Entities.Mob m : t.mobs) {
                    entities.hurtMob(m, dmg, 0, 0.1, 0, player, false);
                }
                ui.addChat(String.format(Locale.US, "Нанесено %.1f ед. урона (%s) целям: %d", dmg, dtype, t.count()), 0xFF88FF88);
                return true;
            }

            case "xp": case "experience": {
                if (p.length == 2) {
                    int amt = Math.max(1, Math.min(100000, Integer.parseInt(p[1])));
                    player.addXp(amt);
                    ui.addChat("Добавлено опыта: +" + amt + " (уровень " + player.xpLevel + ")", 0xFF80FF20);
                    return true;
                }
                if (p.length >= 4 && (p[1].equalsIgnoreCase("add") || p[1].equalsIgnoreCase("set"))) {
                    boolean isAdd = p[1].equalsIgnoreCase("add");
                    Targets t = resolveTargets(game, p[2], srcX, srcY, srcZ, selfMob);
                    if (!t.player) { ui.addChat("Игрок не найден.", 0xFFFF5555); return true; }
                    String valStr = p[3].toLowerCase();
                    boolean levels = valStr.endsWith("l") || (p.length >= 5 && p[4].equalsIgnoreCase("levels"));
                    if (valStr.endsWith("l")) valStr = valStr.substring(0, valStr.length() - 1);
                    int val = Integer.parseInt(valStr);
                    if (isAdd) {
                        if (levels) {
                            player.xpLevel = Math.max(0, player.xpLevel + val);
                            if (val > 0) Audio.levelUp();
                        } else if (val >= 0) player.addXp(val);
                    } else {
                        if (levels) { player.xpLevel = Math.max(0, val); player.xpProgress = 0f; }
                        else { player.xpLevel = 0; player.xpProgress = 0f; if (val > 0) player.addXp(val); }
                    }
                    ui.addChat("Опыт игрока обновлён (уровень " + player.xpLevel + ").", 0xFF80FF20);
                    return true;
                }
                if (p.length >= 4 && p[1].equalsIgnoreCase("query")) {
                    boolean levels = p.length >= 5 && p[4].equalsIgnoreCase("levels");
                    int val = levels ? player.xpLevel : Math.round(player.xpProgress * Player.xpForNextLevel(player.xpLevel));
                    ui.addChat((levels ? "Уровень: " : "Очки опыта на уровне: ") + val, 0xFF88EEFF);
                    return true;
                }
                ui.addChat("Использование: /xp <кол-во> | /xp <add|set|query> <цель> <кол-во> [points|levels]", 0xFFFF8888);
                return true;
            }

            case "give": {
                if (p.length < 2) { ui.addChat("Использование: /give [цель] <предмет> [кол-во]", 0xFFFF8888); return true; }
                int idx = 1;
                Targets t = new Targets();
                if (p[1].startsWith("@") || p[1].equalsIgnoreCase(Settings.safePlayerName()) || p[1].equalsIgnoreCase("Игрок") || p[1].equalsIgnoreCase("player")) {
                    t = resolveTargets(game, p[1], srcX, srcY, srcZ, selfMob);
                    idx = 2;
                } else {
                    t.player = true;
                }
                if (idx >= p.length) { ui.addChat("Укажите предмет.", 0xFFFF8888); return true; }
                if (!t.player) { ui.addChat("Игрок не найден.", 0xFFFF5555); return true; }
                int cnt = (idx + 1 < p.length) ? Integer.parseInt(p[idx + 1]) : 1;
                Item.Stack st = parseItemSpec(p[idx], cnt);
                if (st != null) {
                    int origCnt = st.count;
                    if (!player.addItem(st) && !Item.empty(st)) {
                        entities.spawnDrop(player.x, player.y + 0.5, player.z, st.copy());
                    }
                    ui.addChat("Выдано: " + st.displayName() + " x" + origCnt, 0xFF88FF88);
                } else {
                    ui.addChat("Предмет не найден: " + p[idx], 0xFFFF8888);
                }
                return true;
            }

            case "item": {
                // /item replace entity <target> <slot> with <item> [count]
                // /item replace block <x> <y> <z> <slot> with <item> [count]
                if (p.length >= 7 && p[1].equalsIgnoreCase("replace") && p[2].equalsIgnoreCase("entity") && p[5].equalsIgnoreCase("with")) {
                    Targets t = resolveTargets(game, p[3], srcX, srcY, srcZ, selfMob);
                    if (!t.player) { ui.addChat("Цель не найдена.", 0xFFFF5555); return true; }
                    int cnt = p.length >= 8 ? Integer.parseInt(p[7]) : 1;
                    Item.Stack st = parseItemSpec(p[6], cnt);
                    if (st == null) { ui.addChat("Неизвестный предмет: " + p[6], 0xFFFF5555); return true; }
                    if (setPlayerSlot(player, p[4], st)) ui.addChat("Слот " + p[4] + " обновлён.", 0xFF88FF88);
                    else ui.addChat("Неизвестный слот: " + p[4], 0xFFFF5555);
                } else if (p.length >= 9 && p[1].equalsIgnoreCase("replace") && p[2].equalsIgnoreCase("block") && p[7].equalsIgnoreCase("with")) {
                    double[] pos = parseVec3(p[3], p[4], p[5], srcX, srcY, srcZ, srcYaw, srcPitch);
                    int bx = (int) Math.floor(pos[0]), by = (int) Math.floor(pos[1]), bz = (int) Math.floor(pos[2]);
                    int cnt = p.length >= 10 ? Integer.parseInt(p[9]) : 1;
                    Item.Stack st = parseItemSpec(p[8], cnt);
                    int slotIdx = parseContainerSlot(p[6]);
                    int blk = world.getBlock(bx, by, bz);
                    if (st != null && slotIdx >= 0 && slotIdx < 27 && (blk == Block.CHEST || blk == Block.BARREL)) {
                        World.ChestData cd = (blk == Block.CHEST) ? world.getOrCreateChest(bx, by, bz) : world.getOrCreateBarrel(bx, by, bz);
                        cd.slots[slotIdx] = st;
                        ui.addChat("Контейнер обновлён.", 0xFF88FF88);
                    } else {
                        ui.addChat("Контейнер или слот недоступен.", 0xFFFF5555);
                    }
                } else {
                    ui.addChat("Использование: /item replace <entity <цель>|block <x y z>> <слот> with <предмет> [кол-во]", 0xFFFF8888);
                }
                return true;
            }

            case "clear": {
                int cleared = 0;
                int filterId = -1;
                if (p.length >= 3 && !p[2].equals("*")) {
                    filterId = Item.findByName(p[2]);
                    if (filterId < 0) {
                        ui.addChat("Неизвестный предмет: " + p[2], 0xFFFF5555);
                        return true;
                    }
                }
                int maxRem = (p.length >= 4) ? Math.max(0, Integer.parseInt(p[3])) : Integer.MAX_VALUE;
                for (int i = 0; i < 36 && cleared < maxRem; i++) {
                    Item.Stack s = player.inv[i];
                    if (Item.empty(s)) continue;
                    if (filterId > 0 && s.id != filterId) continue;
                    int take = Math.min(s.count, maxRem - cleared);
                    cleared += take;
                    if ((s.count -= take) <= 0) player.inv[i] = null;
                }
                if (filterId < 0 && maxRem == Integer.MAX_VALUE) {
                    for (int i = 0; i < 4; i++) { if (!Item.empty(player.armor[i])) cleared += player.armor[i].count; player.armor[i] = null; }
                    if (!Item.empty(player.offhand[0])) { cleared += player.offhand[0].count; player.offhand[0] = null; }
                }
                player.onSelectChanged();
                ui.addChat("Удалено предметов из инвентаря: " + cleared, 0xFF88FF88);
                return true;
            }

            case "setblock": {
                if (p.length < 5) { ui.addChat("Использование: /setblock <x> <y> <z> <блок> [replace|keep|destroy]", 0xFFFF8888); return true; }
                double[] pos = parseVec3(p[1], p[2], p[3], srcX, srcY, srcZ, srcYaw, srcPitch);
                int bx = (int) Math.floor(pos[0]), by = (int) Math.floor(pos[1]), bz = (int) Math.floor(pos[2]);
                int blk = findBlockByName(p[4]);
                if (blk < 0) { ui.addChat("Неизвестный блок: " + p[4], 0xFFFF5555); return true; }
                String mode = p.length >= 6 ? p[5].toLowerCase() : "replace";
                int prev = world.getBlock(bx, by, bz);
                if (mode.equals("keep") && prev != Block.AIR) {
                    ui.addChat("Блок не заменён (режим keep).", 0xFFFFAA55);
                    return true;
                }
                if (mode.equals("destroy") && prev != Block.AIR) {
                    entities.spawnDrop(bx + 0.5, by + 0.5, bz + 0.5, new Item.Stack(prev, 1));
                }
                world.setBlock(bx, by, bz, blk, 0, true);
                ui.addChat("Блок изменён в " + bx + " " + by + " " + bz + ".", 0xFF88FF88);
                return true;
            }

            case "fill": {
                if (p.length < 8) { ui.addChat("Использование: /fill <x1 y1 z1> <x2 y2 z2> <блок> [replace|keep|destroy|hollow|outline]", 0xFFFF8888); return true; }
                double[] a = parseVec3(p[1], p[2], p[3], srcX, srcY, srcZ, srcYaw, srcPitch);
                double[] b = parseVec3(p[4], p[5], p[6], srcX, srcY, srcZ, srcYaw, srcPitch);
                int x1 = (int) Math.floor(Math.min(a[0], b[0])), x2 = (int) Math.floor(Math.max(a[0], b[0]));
                int y1 = Math.max(Chunk.MIN_Y, (int) Math.floor(Math.min(a[1], b[1])));
                int y2 = Math.min(Chunk.MAX_Y - 1, (int) Math.floor(Math.max(a[1], b[1])));
                int z1 = (int) Math.floor(Math.min(a[2], b[2])), z2 = (int) Math.floor(Math.max(a[2], b[2]));
                long sxL = (long) x2 - (long) x1 + 1L;
                long syL = (long) y2 - (long) y1 + 1L;
                long szL = (long) z2 - (long) z1 + 1L;
                if (sxL <= 0 || syL <= 0 || szL <= 0 || sxL > 32768L || syL > 32768L || szL > 32768L || sxL * syL * szL > 32768L) {
                    ui.addChat("Область слишком велика (> 32768 блоков).", 0xFFFF5555);
                    return true;
                }
                int blk = findBlockByName(p[7]);
                if (blk < 0) { ui.addChat("Неизвестный блок: " + p[7], 0xFFFF5555); return true; }
                String mode = p.length >= 9 ? p[8].toLowerCase() : "replace";
                int filterBlk = -1;
                if (mode.equals("replace") && p.length >= 10) {
                    filterBlk = findBlockByName(p[9]);
                    if (filterBlk < 0) {
                        ui.addChat("Неизвестный блок фильтра: " + p[9], 0xFFFF5555);
                        return true;
                    }
                }
                int changed = 0;
                for (int y = y1; y <= y2; y++) {
                    for (int z = z1; z <= z2; z++) {
                        for (int x = x1; x <= x2; x++) {
                            boolean edge = x == x1 || x == x2 || y == y1 || y == y2 || z == z1 || z == z2;
                            if (mode.equals("outline") && !edge) continue;
                            int cur = world.getBlock(x, y, z);
                            if (mode.equals("keep") && cur != Block.AIR) continue;
                            if (filterBlk >= 0 && cur != filterBlk) continue;
                            int put = (mode.equals("hollow") && !edge) ? Block.AIR : blk;
                            if (cur != put) {
                                if (mode.equals("destroy") && cur != Block.AIR && changed < 128) {
                                    entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, new Item.Stack(cur, 1));
                                }
                                world.setBlock(x, y, z, put, 0, false);
                                changed++;
                            }
                        }
                    }
                }
                markAreaDirty(world, x1, z1, x2, z2);
                ui.addChat("Заполнено блоков: " + changed, 0xFF88FF88);
                return true;
            }

            case "clone": {
                if (p.length < 10) { ui.addChat("Использование: /clone <x1 y1 z1> <x2 y2 z2> <dx dy dz> [replace|masked]", 0xFFFF8888); return true; }
                double[] a = parseVec3(p[1], p[2], p[3], srcX, srcY, srcZ, srcYaw, srcPitch);
                double[] b = parseVec3(p[4], p[5], p[6], srcX, srcY, srcZ, srcYaw, srcPitch);
                double[] d = parseVec3(p[7], p[8], p[9], srcX, srcY, srcZ, srcYaw, srcPitch);
                int x1 = (int) Math.floor(Math.min(a[0], b[0])), x2 = (int) Math.floor(Math.max(a[0], b[0]));
                int y1 = Math.max(Chunk.MIN_Y, (int) Math.floor(Math.min(a[1], b[1])));
                int y2 = Math.min(Chunk.MAX_Y - 1, (int) Math.floor(Math.max(a[1], b[1])));
                int z1 = (int) Math.floor(Math.min(a[2], b[2])), z2 = (int) Math.floor(Math.max(a[2], b[2]));
                int dx = (int) Math.floor(d[0]), dy = (int) Math.floor(d[1]), dz = (int) Math.floor(d[2]);
                long sxL = (long) x2 - (long) x1 + 1L, syL = (long) y2 - (long) y1 + 1L, szL = (long) z2 - (long) z1 + 1L;
                if (sxL <= 0 || syL <= 0 || szL <= 0 || sxL > 32768L || syL > 32768L || szL > 32768L || sxL * syL * szL > 32768L) {
                    ui.addChat("Область /clone слишком велика (> 32768).", 0xFFFF5555);
                    return true;
                }
                int sx = (int) sxL, sy = (int) syL, sz = (int) szL;
                long vol = sxL * syL * szL;
                String mask = p.length >= 11 ? p[10].toLowerCase() : "replace";
                int[] snapB = new int[(int) vol];
                int[] snapM = new int[(int) vol];
                int k = 0;
                for (int y = 0; y < sy; y++)
                    for (int z = 0; z < sz; z++)
                        for (int x = 0; x < sx; x++) {
                            snapB[k] = world.getBlock(x1 + x, y1 + y, z1 + z);
                            snapM[k] = world.getMeta(x1 + x, y1 + y, z1 + z);
                            k++;
                        }
                int copied = 0;
                k = 0;
                for (int y = 0; y < sy; y++)
                    for (int z = 0; z < sz; z++)
                        for (int x = 0; x < sx; x++) {
                            int sb = snapB[k], sm = snapM[k];
                            k++;
                            if (mask.equals("masked") && sb == Block.AIR) continue;
                            world.setBlock(dx + x, dy + y, dz + z, sb, sm, false);
                            copied++;
                        }
                markAreaDirty(world, dx, dz, dx + sx - 1, dz + sz - 1);
                ui.addChat("Скопировано блоков: " + copied, 0xFF88FF88);
                return true;
            }

            case "fillbiome": {
                if (p.length < 8) { ui.addChat("Использование: /fillbiome <x1 y1 z1> <x2 y2 z2> <биом>", 0xFFFF8888); return true; }
                double[] a = parseVec3(p[1], p[2], p[3], srcX, srcY, srcZ, srcYaw, srcPitch);
                double[] b = parseVec3(p[4], p[5], p[6], srcX, srcY, srcZ, srcYaw, srcPitch);
                int biomeId = findBiomeByName(p[7]);
                if (biomeId < 0) { ui.addChat("Неизвестный биом: " + p[7], 0xFFFF5555); return true; }
                int x1 = (int) Math.floor(Math.min(a[0], b[0])), x2 = (int) Math.floor(Math.max(a[0], b[0]));
                int z1 = (int) Math.floor(Math.min(a[2], b[2])), z2 = (int) Math.floor(Math.max(a[2], b[2]));
                long sxL = (long) x2 - (long) x1 + 1L, szL = (long) z2 - (long) z1 + 1L;
                if (sxL <= 0 || szL <= 0 || sxL > 16384L || szL > 16384L || sxL * szL > 16384L) {
                    ui.addChat("Слишком большая область биома.", 0xFFFF5555);
                    return true;
                }
                int count = 0;
                for (int z = z1; z <= z2; z++) {
                    for (int x = x1; x <= x2; x++) {
                        Chunk c = world.getChunk(x >> 4, z >> 4);
                        if (c != null && !c.deleted) {
                            c.setBiome(x & 15, z & 15, biomeId);
                            c.dirty = true; c.modified = true;
                            count++;
                        }
                    }
                }
                ui.addChat("Установлен биом minecraft:" + WorldGen.BIOME_KEYS[biomeId] + " (" + count + " колонок).", 0xFF88FF88);
                return true;
            }

            case "random": {
                if (p.length < 3) { ui.addChat("Использование: /random <value|roll|reset> <min..max|*>", 0xFFFF8888); return true; }
                String sub = p[1].toLowerCase();
                if (sub.equals("reset")) {
                    randomSeqs.clear();
                    ui.addChat("Последовательности /random сброшены.", 0xFF88FF88);
                    return true;
                }
                String seqName = p.length >= 4 ? p[3] : "default";
                Random rng = randomSeqs.computeIfAbsent(seqName, k -> new Random());
                String range = p[2];
                int dots = range.indexOf("..");
                int min = 0, max = 6;
                if (dots >= 0) {
                    String s1 = range.substring(0, dots), s2 = range.substring(dots + 2);
                    min = s1.isEmpty() ? 0 : Integer.parseInt(s1);
                    max = s2.isEmpty() ? min + 100 : Integer.parseInt(s2);
                } else {
                    max = Integer.parseInt(range);
                    min = 1;
                }
                if (max < min) { int t = min; min = max; max = t; }
                long span = (long) max - (long) min + 1L;
                int val = (span <= Integer.MAX_VALUE)
                        ? min + rng.nextInt((int) span)
                        : (int) ((long) min + Math.floorMod(rng.nextLong(), span));
                if (sub.equals("roll")) ui.addChat("[Случайно] " + Settings.safePlayerName() + " выбросил " + val + " (из " + min + ".." + max + ")", 0xFFFFFF55);
                else ui.addChat("Случайное число (" + min + ".." + max + "): " + val, 0xFF88EEFF);
                return true;
            }

            case "title": {
                if (p.length < 3) { ui.addChat("Использование: /title <цель> <title|subtitle|actionbar|clear|reset|times> ...", 0xFFFF8888); return true; }
                String sub = p[2].toLowerCase();
                if (sub.equals("clear")) { titleText = ""; subtitleText = ""; actionbarText = ""; titleTimer = 0; actionbarTimer = 0; }
                else if (sub.equals("reset")) { titleFadeIn = 10; titleStay = 70; titleFadeOut = 20; titleText = ""; subtitleText = ""; titleTimer = 0; }
                else if (sub.equals("times") && p.length >= 6) {
                    titleFadeIn = Math.max(0, Integer.parseInt(p[3]));
                    titleStay = Math.max(0, Integer.parseInt(p[4]));
                    titleFadeOut = Math.max(0, Integer.parseInt(p[5]));
                } else if ((sub.equals("title") || sub.equals("subtitle") || sub.equals("actionbar")) && p.length >= 4) {
                    String joined = String.join(" ", Arrays.copyOfRange(p, 3, p.length));
                    String txt = extractTextComponent(joined);
                    int col = extractJsonColor(joined);
                    if (sub.equals("title")) {
                        titleText = txt; titleColor = col;
                        titleTotal = Math.max(1, titleFadeIn + titleStay + titleFadeOut);
                        titleTimer = titleTotal;
                    } else if (sub.equals("subtitle")) {
                        subtitleText = txt; subtitleColor = col;
                    } else {
                        actionbarText = txt; actionbarColor = col;
                        actionbarTimer = 60;
                    }
                } else ui.addChat("Некорректные аргументы /title.", 0xFFFF8888);
                return true;
            }

            case "say": {
                String txt = p.length >= 2 ? String.join(" ", Arrays.copyOfRange(p, 1, p.length)) : "";
                ui.addChat("[" + Settings.safePlayerName() + "] " + txt, 0xFFFFFFFF);
                return true;
            }
            case "me": {
                String txt = p.length >= 2 ? String.join(" ", Arrays.copyOfRange(p, 1, p.length)) : "";
                ui.addChat("* " + Settings.safePlayerName() + " " + txt, 0xFFFFFFFF);
                return true;
            }
            case "tellraw": {
                if (p.length < 3) { ui.addChat("Использование: /tellraw <цель> <текст|json>", 0xFFFF8888); return true; }
                String joined = String.join(" ", Arrays.copyOfRange(p, 2, p.length));
                ui.addChat(extractTextComponent(joined), extractJsonColor(joined));
                return true;
            }
            case "msg": case "tell": case "w": {
                if (p.length < 3) { ui.addChat("Использование: /msg <игрок> <сообщение>", 0xFFFF8888); return true; }
                String txt = String.join(" ", Arrays.copyOfRange(p, 2, p.length));
                ui.addChat("Вы шепнули " + p[1] + ": " + txt, 0xFFAAAAAA);
                return true;
            }

            case "playsound": {
                if (p.length < 2) { ui.addChat("Использование: /playsound <звук> [источник] [цель] [x y z] [vol] [pitch]", 0xFFFF8888); return true; }
                double sx = player.x, sy = player.eyeY(), sz = player.z;
                if (p.length >= 7) {
                    double[] pos = parseVec3(p[4], p[5], p[6], srcX, srcY, srcZ, srcYaw, srcPitch);
                    sx = pos[0]; sy = pos[1]; sz = pos[2];
                }
                float vol = p.length >= 8 ? parseFiniteFloat(p[7]) : 1.0f;
                float pitch = p.length >= 9 ? parseFiniteFloat(p[8]) : 1.0f;
                if (Audio.playSoundByKey(p[1], sx, sy, sz, vol, pitch)) {
                    ui.addChat("Воспроизведён звук " + p[1], 0xFF88FF88);
                } else {
                    ui.addChat("Звук не найден: " + p[1], 0xFFFF5555);
                }
                return true;
            }
            case "stopsound":
                Audio.stopAllSounds();
                ui.addChat("Все звуки остановлены.", 0xFF88FF88);
                return true;

            case "particle": {
                if (p.length < 2) { ui.addChat("Использование: /particle <имя> [x y z] [dx dy dz speed count]", 0xFFFF8888); return true; }
                double[] pos = p.length >= 5 ? parseVec3(p[2], p[3], p[4], srcX, srcY, srcZ, srcYaw, srcPitch)
                        : new double[]{srcX, srcY + 1.0, srcZ};
                int count = p.length >= 10 ? Math.max(1, Math.min(200, Integer.parseInt(p[9]))) : 12;
                int[] ks = mapParticleKind(p[1]);
                entities.spawnStyledParticles(ks[0], pos[0], pos[1], pos[2], ks[1], count, 0.16f, true);
                ui.addChat("Созданы частицы " + p[1] + " x" + count, 0xFF88FF88);
                return true;
            }

            case "tag": {
                if (p.length < 3) { ui.addChat("Использование: /tag <цель> <add|remove|list> [тег]", 0xFFFF8888); return true; }
                Targets t = resolveTargets(game, p[1], srcX, srcY, srcZ, selfMob);
                if (t.empty()) { ui.addChat("Цель не найдена.", 0xFFFF5555); return true; }
                String sub = p[2].toLowerCase();
                if (sub.equals("list")) {
                    if (t.player) ui.addChat("Теги игрока: " + (player.tags.isEmpty() ? "(нет)" : String.join(", ", player.tags)), 0xFF88EEFF);
                    for (Entities.Mob m : t.mobs) ui.addChat("Теги " + MobRegistry.get(m.type).key + ": " + String.join(", ", m.tags), 0xFF88EEFF);
                } else if (sub.equals("add") && p.length >= 4) {
                    int n = 0;
                    if (t.player && player.tags.add(p[3])) n++;
                    for (Entities.Mob m : t.mobs) if (m.tags.add(p[3])) n++;
                    ui.addChat("Добавлен тег \"" + p[3] + "\" (" + n + " цел.).", 0xFF88FF88);
                } else if (sub.equals("remove") && p.length >= 4) {
                    int n = 0;
                    if (t.player && player.tags.remove(p[3])) n++;
                    for (Entities.Mob m : t.mobs) if (m.tags.remove(p[3])) n++;
                    ui.addChat("Удалён тег \"" + p[3] + "\" (" + n + " цел.).", 0xFF88FF88);
                } else ui.addChat("Использование: /tag <цель> <add|remove|list> [тег]", 0xFFFF8888);
                return true;
            }

            case "scoreboard": return handleScoreboard(game, p);

            case "attribute": return handleAttribute(game, p, srcX, srcY, srcZ, selfMob);

            case "advancement": {
                if (p.length < 4) { ui.addChat("Использование: /advancement <grant|revoke> <цель> <only <id>|everything>", 0xFFFF8888); return true; }
                boolean grant = p[1].equalsIgnoreCase("grant");
                boolean revoke = p[1].equalsIgnoreCase("revoke");
                if (!grant && !revoke) return true;
                if (grant && world.gameMode == 1) {
                    ui.addChat("В творческом режиме достижения отключены.", 0xFFFFAA55);
                    return true;
                }
                String mode = p[3].toLowerCase();
                if (mode.equals("everything")) {
                    if (grant) {
                        for (var d : AdvancementBook.ALL) world.grantAdvancement(d.id());
                        ui.addChat("Выданы все достижения (" + AdvancementBook.ALL.length + ").", 0xFF88FF88);
                    } else {
                        int n = world.advancements.size();
                        world.advancements.clear();
                        world.progress.clear(); world.pendingToasts.clear();
                        ui.addChat("Отозваны все достижения (" + n + ").", 0xFF88FF88);
                    }
                } else if (mode.equals("only") && p.length >= 5) {
                    String aid = p[4].toLowerCase();
                    if (aid.startsWith("minecraft:")) aid = aid.substring(10);
                    var node = AdvancementBook.find(aid);
                    if (node == null) { ui.addChat("Неизвестное достижение", 0xFFFF8888); return true; }
                    aid = node.id();
                    if (grant) { world.grantAdvancement(aid); ui.addChat("Выдано достижение: " + aid, 0xFF88FF88); }
                    else { world.advancements.remove(aid); world.progress.revoke(aid); world.pendingToasts.remove(aid); ui.addChat("Отозвано достижение: " + aid, 0xFF88FF88); }
                } else ui.addChat("Использование: /advancement <grant|revoke> <цель> <only <id>|everything>", 0xFFFF8888);
                return true;
            }

            case "setworldspawn": {
                double[] pos = p.length >= 4 ? parseVec3(p[1], p[2], p[3], srcX, srcY, srcZ, srcYaw, srcPitch)
                        : new double[]{srcX, srcY, srcZ};
                world.spawnX = pos[0]; world.spawnY = pos[1]; world.spawnZ = pos[2];
                ui.addChat(String.format(Locale.US, "Точка появления мира: %.1f %.1f %.1f", pos[0], pos[1], pos[2]), 0xFF88FF88);
                return true;
            }

            case "spawnpoint": {
                double[] pos = p.length >= 5 ? parseVec3(p[2], p[3], p[4], srcX, srcY, srcZ, srcYaw, srcPitch)
                        : (p.length >= 4 ? parseVec3(p[1], p[2], p[3], srcX, srcY, srcZ, srcYaw, srcPitch)
                        : new double[]{srcX, srcY, srcZ});
                world.spawnX = pos[0]; world.spawnY = pos[1]; world.spawnZ = pos[2];
                world.hasBedSpawn = false;
                ui.addChat(String.format(Locale.US, "Точка возрождения установлена: %.1f %.1f %.1f", pos[0], pos[1], pos[2]), 0xFF88FF88);
                return true;
            }

            case "spreadplayers": {
                if (p.length < 7) { ui.addChat("Использование: /spreadplayers <x> <z> <дист> <радиус> <true|false> <цель>", 0xFFFF8888); return true; }
                double cx = parseCoord(p[1], srcX), cz = parseCoord(p[2], srcZ);
                double maxRange = Math.max(1.0, Math.min(100_000.0, parseFiniteDouble(p[4])));
                Targets t = resolveTargets(game, p[6], srcX, srcY, srcZ, selfMob);
                Random rng = new Random();
                if (t.player) {
                    double tx = cx + (rng.nextDouble() * 2 - 1) * maxRange;
                    double tz = cz + (rng.nextDouble() * 2 - 1) * maxRange;
                    double ty = findSafeY(world, (int) Math.floor(tx), (int) Math.floor(tz));
                    player.x = player.prevX = tx; player.y = player.prevY = ty; player.z = player.prevZ = tz;
                    player.vx = player.vy = player.vz = 0;
                }
                for (Entities.Mob m : t.mobs) {
                    double tx = cx + (rng.nextDouble() * 2 - 1) * maxRange;
                    double tz = cz + (rng.nextDouble() * 2 - 1) * maxRange;
                    double ty = findSafeY(world, (int) Math.floor(tx), (int) Math.floor(tz));
                    m.x = m.prevX = tx; m.y = m.prevY = ty; m.z = m.prevZ = tz;
                }
                ui.addChat("Распределено сущностей: " + t.count(), 0xFF88FF88);
                return true;
            }

            case "worldborder": {
                if (p.length < 2) { ui.addChat("Использование: /worldborder <set|add|center|get|damage|warning>", 0xFFFF8888); return true; }
                String sub = p[1].toLowerCase();
                if (sub.equals("get")) {
                    ui.addChat(String.format(Locale.US, "Размер границы мира: %.1f (центр %.1f, %.1f)", worldBorderSize, worldBorderCenterX, worldBorderCenterZ), 0xFF88EEFF);
                } else if (sub.equals("set") && p.length >= 3) {
                    worldBorderSize = Math.max(1.0, Math.min(60_000_000.0, parseFiniteDouble(p[2])));
                    ui.addChat("Граница мира установлена: " + worldBorderSize + " бл.", 0xFF88FF88);
                } else if (sub.equals("add") && p.length >= 3) {
                    worldBorderSize = Math.max(1.0, Math.min(60_000_000.0, worldBorderSize + parseFiniteDouble(p[2])));
                    ui.addChat("Новый размер границы мира: " + worldBorderSize + " бл.", 0xFF88FF88);
                } else if (sub.equals("center") && p.length >= 4) {
                    worldBorderCenterX = parseCoord(p[2], srcX);
                    worldBorderCenterZ = parseCoord(p[3], srcZ);
                    ui.addChat(String.format(Locale.US, "Центр границы мира: %.1f, %.1f", worldBorderCenterX, worldBorderCenterZ), 0xFF88FF88);
                } else if (sub.equals("damage") && p.length >= 4) {
                    if (p[2].equalsIgnoreCase("amount")) worldBorderDamageAmount = Math.max(0.0, parseFiniteDouble(p[3]));
                    else if (p[2].equalsIgnoreCase("buffer")) worldBorderDamageBuffer = Math.max(0.0, parseFiniteDouble(p[3]));
                    ui.addChat("Настройки урона границы обновлены.", 0xFF88FF88);
                } else if (sub.equals("warning") && p.length >= 4) {
                    if (p[2].equalsIgnoreCase("distance")) worldBorderWarningDist = Integer.parseInt(p[3]);
                    else if (p[2].equalsIgnoreCase("time")) worldBorderWarningTime = Integer.parseInt(p[3]);
                    ui.addChat("Настройки предупреждения границы обновлены.", 0xFF88FF88);
                }
                return true;
            }

            case "time":
                if (p.length >= 3 && p[1].equalsIgnoreCase("set")) {
                    long t;
                    if (p[2].equalsIgnoreCase("day")) t = 1000;
                    else if (p[2].equalsIgnoreCase("noon")) t = 6000;
                    else if (p[2].equalsIgnoreCase("sunset")) t = 12000;
                    else if (p[2].equalsIgnoreCase("night")) t = 13000;
                    else if (p[2].equalsIgnoreCase("midnight")) t = 18000;
                    else if (p[2].equalsIgnoreCase("sunrise")) t = 23000;
                    else t = parseTimeDuration(p[2]);
                    world.time = t;
                    ui.addChat("Время установлено: " + t, 0xFF88FF88);
                } else if (p.length >= 3 && p[1].equalsIgnoreCase("add")) {
                    long delta = parseTimeDuration(p[2]);
                    world.time = Math.max(0, world.time + delta);
                    ui.addChat("Время сдвинуто на " + delta + " (сейчас " + (world.time % 24000) + ")", 0xFF88FF88);
                } else if (p.length >= 3 && p[1].equalsIgnoreCase("query")) {
                    if (p[2].equalsIgnoreCase("daytime")) ui.addChat("Время суток: " + (world.time % 24000L), 0xFF88EEFF);
                    else if (p[2].equalsIgnoreCase("gametime")) ui.addChat("Игровое время (тики): " + world.totalTicks, 0xFF88EEFF);
                    else if (p[2].equalsIgnoreCase("day")) ui.addChat("Игровой день: " + (world.time / 24000L), 0xFF88EEFF);
                    else ui.addChat("Использование: /time query <daytime|gametime|day>", 0xFFFF8888);
                } else ui.addChat("Использование: /time <set|add|query> <значение>", 0xFFFF8888);
                return true;

            case "weather":
                if (p.length >= 2) {
                    int durSec = p.length >= 3 ? Math.max(1, Math.min(1000000, Integer.parseInt(p[2]))) : 300;
                    int durTicks = durSec * 20;
                    String wm = p[1].toLowerCase();
                    if (wm.equals("clear")) { world.setWeather(false, false, durTicks); ui.addChat("Погода: ясно (" + durSec + " с).", 0xFF88FF88); }
                    else if (wm.equals("rain")) { world.setWeather(true, false, durTicks); ui.addChat("Погода: дождь (" + durSec + " с).", 0xFF88FF88); }
                    else if (wm.equals("thunder")) { world.setWeather(true, true, durTicks); ui.addChat("Погода: гроза (" + durSec + " с).", 0xFF88FF88); }
                    else ui.addChat("Использование: /weather <clear|rain|thunder> [сек]", 0xFFFF8888);
                } else ui.addChat("Использование: /weather <clear|rain|thunder> [сек]", 0xFFFF8888);
                return true;

            case "tp": case "teleport": {
                if (p.length == 2) {
                    Targets dst = resolveTargets(game, p[1], srcX, srcY, srcZ, selfMob);
                    if (!dst.mobs.isEmpty()) {
                        Entities.Mob dm = dst.mobs.get(0);
                        player.x = player.prevX = dm.x; player.y = player.prevY = dm.y; player.z = player.prevZ = dm.z;
                        player.vx = player.vy = player.vz = 0;
                        ui.addChat("Телепортация к " + MobRegistry.get(dm.type).nameRu, 0xFF88FF88);
                    } else ui.addChat("Цель телепортации не найдена.", 0xFFFF5555);
                } else if (p.length == 4) {
                    double[] pos = parseVec3(p[1], p[2], p[3], srcX, srcY, srcZ, srcYaw, srcPitch);
                    player.x = player.prevX = pos[0]; player.y = player.prevY = pos[1]; player.z = player.prevZ = pos[2];
                    player.vx = player.vy = player.vz = 0;
                    ui.addChat(String.format(Locale.US, "Телепортация в %.1f, %.1f, %.1f", pos[0], pos[1], pos[2]), 0xFF88FF88);
                } else if (p.length >= 5) {
                    Targets t = resolveTargets(game, p[1], srcX, srcY, srcZ, selfMob);
                    double[] pos = parseVec3(p[2], p[3], p[4], srcX, srcY, srcZ, srcYaw, srcPitch);
                    if (t.player) {
                        player.x = player.prevX = pos[0]; player.y = player.prevY = pos[1]; player.z = player.prevZ = pos[2];
                        player.vx = player.vy = player.vz = 0;
                    }
                    for (Entities.Mob m : t.mobs) {
                        m.x = m.prevX = pos[0]; m.y = m.prevY = pos[1]; m.z = m.prevZ = pos[2];
                        m.vx = m.vy = m.vz = 0;
                    }
                    ui.addChat(String.format(Locale.US, "Телепортировано целей: %d -> %.1f, %.1f, %.1f", t.count(), pos[0], pos[1], pos[2]), 0xFF88FF88);
                } else ui.addChat("Использование: /tp [цель] <x> <y> <z>", 0xFFFF8888);
                return true;
            }

            case "spawn": case "summon":
                if (p.length >= 2) {
                    int type = MobRegistry.findByName(p[1]);
                    if (type < 0) { ui.addChat("Неизвестный моб: " + p[1], 0xFFFF8888); return true; }
                    if (p.length >= 5) {
                        double[] pos = parseVec3(p[2], p[3], p[4], srcX, srcY, srcZ, srcYaw, srcPitch);
                        Entities.Mob summoned = entities.spawnMob(type, world, pos[0], pos[1], pos[2]);
                        if (summoned != null && p.length >= 6 && p[5].contains("CustomName")) {
                            summoned.customName = extractTextComponent(p[5]);
                        }
                        ui.addChat("Призвано: " + MobRegistry.get(type).nameRu, 0xFF88FF88);
                    } else {
                        int count = p.length >= 3 ? Math.max(1, Math.min(20, Integer.parseInt(p[2]))) : 1;
                        Vector3f d = player.lookDir();
                        for (int i = 0; i < count; i++) {
                            double ox = (i == 0 ? 0 : (Math.random() - 0.5) * 3.0);
                            double oz = (i == 0 ? 0 : (Math.random() - 0.5) * 3.0);
                            Entities.Mob summoned = entities.spawnMob(type, world, srcX + d.x * 4 + ox, srcY + 0.5, srcZ + d.z * 4 + oz);
                            if (summoned != null && p.length >= 4 && !p[3].isEmpty()) summoned.customName = p[3];
                        }
                        ui.addChat("Призвано: " + MobRegistry.get(type).nameRu + (count > 1 ? " x" + count : ""), 0xFF88FF88);
                    }
                } else ui.addChat("Использование: /summon <моб> [<x y z> | [кол-во]]", 0xFFFF8888);
                return true;

            case "locate": {
                if (p.length >= 3 && p[1].equalsIgnoreCase("biome")) {
                    int targetB = findBiomeByName(p[2]);
                    if (targetB < 0) { ui.addChat("Неизвестный биом: " + p[2], 0xFFFF5555); return true; }
                    int bx0 = (int) Math.floor(srcX), bz0 = (int) Math.floor(srcZ);
                    int[] pos = locateBiome(world, targetB, bx0, bz0);
                    String label = "Биом " + WorldGen.BIOME_KEYS[targetB];
                    if (pos == null) {
                        ui.addChat(label + (world.dimension != WorldGen.biomeDimension(targetB)
                                ? " находится в другом измерении." : " не найден в радиусе 3200 бл."), 0xFFFF8888);
                    } else {
                        int dist = (int) Math.hypot(pos[0] - srcX, pos[2] - srcZ);
                        String line = label + " [" + pos[0] + ", " + pos[1] + ", " + pos[2] + "] (" + dist + " бл.)";
                        if (pos[3] == 0) ui.addChat(line, 0xFFFFFF88);
                        else ui.addChatClickable(line + " [Клик: ТП]", 0xFF55FF55,
                                "/tp @s " + (pos[0] + 0.5) + " " + pos[1] + " " + (pos[2] + 0.5));
                    }
                    return true;
                }
                String what = (p.length >= 3 && p[1].equalsIgnoreCase("structure")) ? p[2].toLowerCase()
                        : (p.length >= 2 ? p[1].toLowerCase() : "village");
                if (what.startsWith("minecraft:")) what = what.substring(10);
                int[] loc = StructureGen.findNearest(world.gen, what, (int) Math.floor(srcX), (int) Math.floor(srcZ), world.dimension);
                if (loc != null) {
                    int dist = (int) Math.hypot(loc[0] - srcX, loc[2] - srcZ);
                    int[] landing = structureLanding(world, loc);
                    String message = "Структура " + what + " [" + loc[0] + ", " + loc[1] + ", " + loc[2] + "] (" + dist + " бл.)";
                    if (landing == null) ui.addChat(message, 0xFFFFFF88);
                    else ui.addChatClickable(message + " [Клик: ТП]", 0xFF55FF55,
                            "/tp @s " + (landing[0] + 0.5) + " " + landing[1] + " " + (landing[2] + 0.5));
                } else {
                    ui.addChat("Структура '" + what + "' не найдена.", 0xFFFF8888);
                }
                return true;
            }

            case "dimension": {
                if (p.length >= 2) {
                    int targetDim = parseDimensionId(p[1]);
                    if (targetDim >= 0) {
                        if (world.dimension != targetDim) {
                            world.switchDimension(targetDim, player, entities);
                            Audio.setDimension(world.dimension);
                            if (world.dimension == 1) { world.grantAdvancement("nether_root"); world.grantAdvancement("enter_the_nether"); }
                            if (world.dimension == 2) { world.grantAdvancement("end_root"); world.grantAdvancement("enter_the_end"); }
                        }
                        ui.addChat("Измерение: " + (targetDim == 1 ? "Нижний мир" : (targetDim == 2 ? "Энд" : "Обычный мир")), 0xFF88FF88);
                    } else ui.addChat("Неизвестное измерение: " + p[1], 0xFFFF8888);
                }
                return true;
            }

            case "execute": return handleExecute(game, p, srcX, srcY, srcZ, srcYaw, srcPitch, selfMob);

            case "kill": {
                String target = p.length >= 2 ? p[1] : "@s";
                String low = target.toLowerCase();
                if (low.equals("mobs")) {
                    int n = entities.mobs.size(); entities.mobs.clear();
                    ui.addChat("Удалено мобов: " + n, 0xFF88FF88);
                } else if (low.equals("hostile")) {
                    int before = entities.mobs.size(); entities.mobs.removeIf(m -> m.hostile);
                    ui.addChat("Удалено враждебных мобов: " + (before - entities.mobs.size()), 0xFF88FF88);
                } else if (low.equals("items")) {
                    int n = entities.drops.size(); entities.drops.clear();
                    ui.addChat("Удалено предметов: " + n, 0xFF88FF88);
                } else if (low.equals("all")) {
                    int n = entities.mobs.size() + entities.drops.size() + entities.arrows.size();
                    entities.mobs.clear(); entities.drops.clear(); entities.arrows.clear();
                    ui.addChat("Удалено сущностей: " + n, 0xFF88FF88);
                } else if (low.equals("self") && selfMob == null) {
                    player.invulnTimer = 0;
                    player.hurt(world, entities, DamageSource.outOfWorld(), 10000f, 0, 0, 0);
                    ui.addChat("Игрок убит командой /kill.", 0xFFFF8888);
                } else {
                    Targets t = resolveTargets(game, target, srcX, srcY, srcZ, selfMob);
                    int killed = t.mobs.size() + (t.player ? 1 : 0);
                    entities.mobs.removeAll(t.mobs);
                    if (t.player) {
                        player.invulnTimer = 0;
                        player.hurt(world, entities, DamageSource.outOfWorld(), 10000f, 0, 0, 0);
                    }
                    ui.addChat("Убито сущностей: " + killed, 0xFF88FF88);
                }
                return true;
            }

            case "difficulty": case "diff":
                if (p.length >= 2) {
                    if (world.difficultyLocked || world.hardcore) { ui.addChat("Сложность заблокирована в этом мире!", 0xFFFF5555); return true; }
                    int d = -1;
                    switch (p[1].toLowerCase()) {
                        case "0": case "peaceful": case "p": case "мирная": d = 0; break;
                        case "1": case "easy": case "e": case "лёгкая": case "легкая": d = 1; break;
                        case "2": case "normal": case "n": case "нормальная": d = 2; break;
                        case "3": case "hard": case "h": case "сложная": d = 3; break;
                    }
                    if (d >= 0) {
                        Settings.difficulty = d; world.worldDifficulty = d;
                        ui.addChat("Сложность: " + Settings.DIFFICULTY_NAMES[d], 0xFF88FF88);
                    } else ui.addChat("Сложности: peaceful (0), easy (1), normal (2), hard (3)", 0xFFFF8888);
                } else ui.addChat("Текущая сложность: " + Settings.DIFFICULTY_NAMES[world.worldDifficulty], 0xFF88EEFF);
                return true;

            case "gamerule":
                if (p.length < 2) { ui.addChat("Использование: /gamerule <правило> [значение]", 0xFFFF8888); return true; }
                String matchedRule = null;
                for (String r : World.GameRules.NAMES) if (r.equalsIgnoreCase(p[1])) { matchedRule = r; break; }
                if (matchedRule == null) ui.addChat("Неизвестное правило: " + p[1], 0xFFFF5555);
                else if (p.length == 2) ui.addChat("Правило " + matchedRule + " = " + world.gameRules.getString(matchedRule), 0xFF88EEFF);
                else if (world.gameRules.set(matchedRule, p[2])) ui.addChat("Правило " + matchedRule + " изменено на " + world.gameRules.getString(matchedRule), 0xFF88FF88);
                else ui.addChat("Некорректное значение для " + matchedRule + ": " + p[2], 0xFFFF5555);
                return true;

            case "fly":
                player.flying = !player.flying; player.vy = 0;
                ui.addChat("Полёт: " + (player.flying ? "ВКЛ" : "ВЫКЛ"), 0xFF88FF88);
                return true;
            case "heal":
                player.health = player.maxHealth(); player.food = 20; player.saturation = 5; player.air = 300;
                ui.addChat("Здоровье и сытость восстановлены!", 0xFF88FF88);
                return true;
            case "feed":
                player.food = 20; player.saturation = 5;
                ui.addChat("Сытость восстановлена!", 0xFF88FF88);
                return true;
            case "coords":
                ui.addChat(String.format(Locale.US, "Координаты: X=%.1f Y=%.1f Z=%.1f", player.x, player.y, player.z), 0xFF88EEFF);
                return true;
            case "seed":
                ui.addChat("Сид мира: " + world.seed, 0xFF88EEFF);
                return true;
            case "save":
                game.saveIndicatorTimer = 2.0f; world.save(player);
                ui.addChat("Мир сохранён!", 0xFF88FF88);
                return true;
            default:
                ui.addChat("Неизвестная команда: /" + cmd + " (напишите /help)", 0xFFFF8888);
                return true;
        }
    }

    // ------------------------------------------------------------------ Sub-handlers
    private boolean handleScoreboard(Game game, String[] p) {
        UI ui = game.ui;
        if (p.length < 3) { ui.addChat("Использование: /scoreboard <objectives|players> ...", 0xFFFF8888); return true; }
        String root = p[1].toLowerCase(), sub = p[2].toLowerCase();
        if (root.equals("objectives")) {
            if (sub.equals("list")) {
                ui.addChat("Целей (" + objectives.size() + "): " + String.join(", ", objectives.keySet()), 0xFF88EEFF);
            } else if (sub.equals("add") && p.length >= 5) {
                String name = p[3], crit = p[4];
                String dn = p.length >= 6 ? extractTextComponent(String.join(" ", Arrays.copyOfRange(p, 5, p.length))) : name;
                objectives.put(name, new Objective(name, crit, dn));
                ui.addChat("Создана задача [" + name + "] (" + crit + ").", 0xFF88FF88);
            } else if (sub.equals("remove") && p.length >= 4) {
                objectives.remove(p[3]);
                if (p[3].equals(sidebarObjective)) sidebarObjective = null;
                ui.addChat("Задача [" + p[3] + "] удалена.", 0xFF88FF88);
            } else if (sub.equals("setdisplay") && p.length >= 4) {
                String slot = p[3].toLowerCase();
                String obj = p.length >= 5 ? p[4] : null;
                if (obj != null && !objectives.containsKey(obj)) { ui.addChat("Задача не найдена: " + obj, 0xFFFF5555); return true; }
                if (slot.equals("sidebar")) sidebarObjective = obj;
                else if (slot.equals("list")) listObjective = obj;
                else if (slot.equals("belowname")) belownameObjective = obj;
                ui.addChat("Отображение [" + slot + "] = " + (obj != null ? obj : "(очищено)"), 0xFF88FF88);
            } else if (sub.equals("modify") && p.length >= 6 && p[4].equalsIgnoreCase("displayname")) {
                Objective o = objectives.get(p[3]);
                if (o != null) o.displayName = extractTextComponent(String.join(" ", Arrays.copyOfRange(p, 5, p.length)));
            }
        } else if (root.equals("players")) {
            if (sub.equals("set") && p.length >= 6) {
                Objective o = objectives.get(p[4]);
                if (o == null) { ui.addChat("Задача не найдена: " + p[4], 0xFFFF5555); return true; }
                String key = holderName(p[3]);
                int val = Integer.parseInt(p[5]);
                o.scores.put(key, val);
                ui.addChat("Установлено: " + key + " [" + o.name + "] = " + val, 0xFF88FF88);
            } else if ((sub.equals("add") || sub.equals("remove")) && p.length >= 6) {
                Objective o = objectives.get(p[4]);
                if (o == null) { ui.addChat("Задача не найдена: " + p[4], 0xFFFF5555); return true; }
                String key = holderName(p[3]);
                int d = Integer.parseInt(p[5]) * (sub.equals("remove") ? -1 : 1);
                int nv = o.scores.getOrDefault(key, 0) + d;
                o.scores.put(key, nv);
                ui.addChat(key + " [" + o.name + "] = " + nv, 0xFF88FF88);
            } else if (sub.equals("get") && p.length >= 5) {
                Objective o = objectives.get(p[4]);
                String key = holderName(p[3]);
                int val = (o != null) ? o.scores.getOrDefault(key, 0) : 0;
                ui.addChat(key + " [" + p[4] + "] = " + val, 0xFF88EEFF);
            } else if (sub.equals("reset") && p.length >= 4) {
                String key = holderName(p[3]);
                if (p.length >= 5 && objectives.containsKey(p[4])) objectives.get(p[4]).scores.remove(key);
                else for (Objective o : objectives.values()) o.scores.remove(key);
                ui.addChat("Счёт сброшен для " + key, 0xFF88FF88);
            } else if (sub.equals("list")) {
                if (p.length >= 4) {
                    String key = holderName(p[3]);
                    StringBuilder sb = new StringBuilder("Счёт " + key + ": ");
                    for (Objective o : objectives.values()) if (o.scores.containsKey(key)) sb.append(o.name).append("=").append(o.scores.get(key)).append(" ");
                    ui.addChat(sb.toString(), 0xFF88EEFF);
                } else {
                    Set<String> all = new LinkedHashSet<>();
                    for (Objective o : objectives.values()) all.addAll(o.scores.keySet());
                    ui.addChat("Отслеживаемые игроки (" + all.size() + "): " + String.join(", ", all), 0xFF88EEFF);
                }
            }
        }
        return true;
    }

    private static String holderName(String target) {
        return (target.equals("@p") || target.equals("@s") || target.equals("@a") || target.equals("@r")) ? Settings.safePlayerName() : target;
    }

    private boolean handleAttribute(Game game, String[] p, double sx, double sy, double sz, Entities.Mob selfMob) {
        UI ui = game.ui;
        if (p.length < 4) { ui.addChat("Использование: /attribute <цель> <атрибут> <get|base set|base get>", 0xFFFF8888); return true; }
        Targets t = resolveTargets(game, p[1], sx, sy, sz, selfMob);
        if (!t.player) { ui.addChat("Атрибуты пока доступны для игрока (@p/@s).", 0xFFFF5555); return true; }
        Player pl = game.player;
        String attr = p[2].toLowerCase();
        if (attr.startsWith("minecraft:")) attr = attr.substring(10);
        if (attr.startsWith("generic.")) attr = attr.substring(8);
        if (attr.startsWith("player.")) attr = attr.substring(7);
        String action = p[3].toLowerCase();
        if (action.equals("get") || (action.equals("base") && p.length >= 5 && p[4].equalsIgnoreCase("get"))) {
            double val = getPlayerAttr(pl, attr);
            ui.addChat(String.format(Locale.US, "Атрибут %s = %.4f", attr, val), 0xFF88EEFF);
        } else if (action.equals("base") && p.length >= 6 && p[4].equalsIgnoreCase("set")) {
            double v = parseFiniteDouble(p[5]);
            if (setPlayerAttr(pl, attr, v)) ui.addChat(String.format(Locale.US, "Базовое значение %s = %.4f", attr, v), 0xFF88FF88);
            else ui.addChat("Неизвестный атрибут: " + attr, 0xFFFF5555);
        } else {
            ui.addChat("Использование: /attribute <цель> <атрибут> <get|base get|base set <значение>>", 0xFFFF8888);
        }
        return true;
    }

    private static double getPlayerAttr(Player pl, String attr) {
        switch (attr) {
            case "max_health": return pl.baseMaxHealth;
            case "movement_speed": return pl.moveSpeedAttr;
            case "step_height": return pl.stepHeightAttr;
            case "block_interaction_range": return pl.reachBlockAttr;
            case "entity_interaction_range": return pl.reachEntityAttr;
            case "attack_damage": return pl.attackDmgAttr;
            case "attack_speed": return pl.attackSpeedAttr;
            case "knockback_resistance": return pl.knockbackResAttr;
            case "gravity": return pl.gravityAttr;
            case "jump_strength": return pl.jumpStrengthAttr;
            case "scale": return pl.scaleAttr;
            default: return 0.0;
        }
    }

    private static boolean setPlayerAttr(Player pl, String attr, double v) {
        switch (attr) {
            case "max_health": pl.baseMaxHealth = (float) Math.max(1.0, Math.min(1024.0, v)); pl.health = Math.min(pl.health, pl.maxHealth()); return true;
            case "movement_speed": pl.moveSpeedAttr = (float) Math.max(0.0, Math.min(2.0, v)); return true;
            case "step_height": pl.stepHeightAttr = (float) Math.max(0.0, Math.min(10.0, v)); return true;
            case "block_interaction_range": pl.reachBlockAttr = Math.max(1.0, Math.min(64.0, v)); return true;
            case "entity_interaction_range": pl.reachEntityAttr = Math.max(1.0, Math.min(64.0, v)); return true;
            case "attack_damage": pl.attackDmgAttr = (float) Math.max(0.0, Math.min(500.0, v)); return true;
            case "attack_speed": pl.attackSpeedAttr = (float) v; return true;
            case "knockback_resistance": pl.knockbackResAttr = (float) Math.max(0.0, Math.min(1.0, v)); return true;
            case "gravity": pl.gravityAttr = (float) Math.max(-1.0, Math.min(1.0, v)); return true;
            case "jump_strength": pl.jumpStrengthAttr = (float) Math.max(0.0, Math.min(4.0, v)); return true;
            case "scale": pl.scaleAttr = (float) Math.max(0.0625, Math.min(16.0, v)); return true;
            default: return false;
        }
    }

    private boolean handleExecute(Game game, String[] p, double sx, double sy, double sz, float syaw, float spitch, Entities.Mob selfMob) {
        return execStep(game, p, 1, -1, sx, sy, sz, syaw, spitch, selfMob, false, 0);
    }

    private boolean execStep(Game game, String[] p, int i, int targetDim,
                             double ex, double ey, double ez, float syaw, float spitch,
                             Entities.Mob selfMob, boolean posOverridden, int depth) {
        if (depth > 32) return true;
        while (i < p.length) {
            String tok = p[i].toLowerCase();
            if (tok.equals("run")) {
                if (i + 1 >= p.length) return true;
                String[] sub = Arrays.copyOfRange(p, i + 1, p.length);
                String sc = sub[0].toLowerCase();
                if (sc.startsWith("minecraft:")) sc = sc.substring(10);
                double rx = (!posOverridden && selfMob != null) ? selfMob.x : ex;
                double ry = (!posOverridden && selfMob != null) ? selfMob.y : ey;
                double rz = (!posOverridden && selfMob != null) ? selfMob.z : ez;
                float ryaw = (!posOverridden && selfMob != null) ? selfMob.yaw : syaw;
                float rpitch = (!posOverridden && selfMob != null) ? 0f : spitch;
                if (targetDim >= 0 && (sc.equals("tp") || sc.equals("teleport"))) {
                    int cIdx = (sub.length >= 5) ? 2 : 1;
                    boolean tpPlayer = true;
                    if (cIdx == 2) {
                        Targets tt = resolveTargets(game, sub[1], rx, ry, rz, selfMob);
                        tpPlayer = tt.player;
                    }
                    if (tpPlayer && sub.length >= cIdx + 3) {
                        double[] pos = parseVec3(sub[cIdx], sub[cIdx + 1], sub[cIdx + 2], rx, ry, rz, ryaw, rpitch);
                        if (game.world.dimension != targetDim) {
                            game.world.switchDimension(targetDim, game.player, game.entities, pos[0], pos[1], pos[2]);
                            Audio.setDimension(game.world.dimension);
                            if (game.world.dimension == 1) game.world.grantAdvancement("nether_root");
                            if (game.world.dimension == 2) game.world.grantAdvancement("enter_end");
                        } else {
                            game.player.x = game.player.prevX = pos[0];
                            game.player.y = game.player.prevY = pos[1];
                            game.player.z = game.player.prevZ = pos[2];
                            game.player.vx = game.player.vy = game.player.vz = 0;
                        }
                        game.ui.addChat(String.format(Locale.US, "Телепортация в %s: %.1f, %.1f, %.1f",
                                targetDim == 1 ? "the_nether" : (targetDim == 2 ? "the_end" : "overworld"),
                                game.player.x, game.player.y, game.player.z), 0xFF88FF88);
                        return true;
                    }
                }
                if (targetDim >= 0 && game.world.dimension != targetDim) {
                    game.world.switchDimension(targetDim, game.player, game.entities);
                    Audio.setDimension(game.world.dimension);
                }
                dispatch(game, sc, sub, rx, ry, rz, ryaw, rpitch, selfMob);
                return true;
            } else if (tok.equals("in") && i + 1 < p.length) {
                targetDim = parseDimensionId(p[i + 1]);
                if (targetDim < 0) { game.ui.addChat("Неизвестное измерение: " + p[i + 1], 0xFFFF5555); return true; }
                i += 2;
            } else if (tok.equals("positioned") && i + 3 < p.length) {
                double[] pos = parseVec3(p[i + 1], p[i + 2], p[i + 3], ex, ey, ez, syaw, spitch);
                ex = pos[0]; ey = pos[1]; ez = pos[2];
                posOverridden = true;
                i += 4;
            } else if (tok.equals("at") && i + 1 < p.length) {
                Targets t = resolveTargets(game, p[i + 1], ex, ey, ez, selfMob);
                if (t.empty()) return true;
                if (t.player) {
                    execStep(game, p, i + 2, targetDim, game.player.x, game.player.y, game.player.z,
                            game.player.yaw, game.player.pitch, selfMob, true, depth + 1);
                }
                for (Entities.Mob m : new ArrayList<>(t.mobs)) {
                    execStep(game, p, i + 2, targetDim, m.x, m.y, m.z, m.yaw, 0f, selfMob, true, depth + 1);
                }
                return true;
            } else if (tok.equals("as") && i + 1 < p.length) {
                Targets t = resolveTargets(game, p[i + 1], ex, ey, ez, selfMob);
                if (t.empty()) return true;
                if (t.player) {
                    execStep(game, p, i + 2, targetDim, ex, ey, ez, syaw, spitch, null, posOverridden, depth + 1);
                }
                for (Entities.Mob m : new ArrayList<>(t.mobs)) {
                    execStep(game, p, i + 2, targetDim, ex, ey, ez, syaw, spitch, m, posOverridden, depth + 1);
                }
                return true;
            } else if ((tok.equals("if") || tok.equals("unless")) && i + 1 < p.length) {
                boolean want = tok.equals("if");
                String kind = p[i + 1].toLowerCase();
                if (kind.equals("block") && i + 5 < p.length) {
                    double[] pos = parseVec3(p[i + 2], p[i + 3], p[i + 4], ex, ey, ez, syaw, spitch);
                    int b = findBlockByName(p[i + 5]);
                    boolean match = b >= 0 && game.world.getBlock((int) Math.floor(pos[0]), (int) Math.floor(pos[1]), (int) Math.floor(pos[2])) == b;
                    if (match != want) return true;
                    i += 6;
                } else if (kind.equals("entity") && i + 2 < p.length) {
                    boolean exists = !resolveTargets(game, p[i + 2], ex, ey, ez, selfMob).empty();
                    if (exists != want) return true;
                    i += 3;
                } else {
                    game.ui.addChat("Неподдерживаемое условие execute: " + kind, 0xFFFF8888);
                    return true;
                }
            } else {
                game.ui.addChat("Использование: /execute <as|at|positioned|in|if|unless> ... run <команда>", 0xFFFF8888);
                return true;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ Helpers
    private static int parseTimeDuration(String s) {
        String low = s.toLowerCase();
        int mul = 1;
        if (low.endsWith("d")) { mul = 24000; low = low.substring(0, low.length() - 1); }
        else if (low.endsWith("s")) { mul = 20; low = low.substring(0, low.length() - 1); }
        else if (low.endsWith("t")) { low = low.substring(0, low.length() - 1); }
        return Math.round(parseFiniteFloat(low) * mul);
    }

    private static void markAreaDirty(World world, int x1, int z1, int x2, int z2) {
        int c0x = (x1 >> 4) - 1, c1x = (x2 >> 4) + 1;
        int c0z = (z1 >> 4) - 1, c1z = (z2 >> 4) + 1;
        for (int cz = c0z; cz <= c1z; cz++) {
            for (int cx = c0x; cx <= c1x; cx++) {
                Chunk c = world.getChunk(cx, cz);
                if (c != null && !c.deleted) {
                    c.recomputeBounds();
                    c.initLocalLight(world.dimension);
                    c.dirty = true;
                }
            }
        }
    }

    static int[] structureLanding(World world, int[] site) {
        Chunk chunk = world.getOrCreateChunk(site[0] >> 4, site[2] >> 4);
        for (int r = 0; r <= 6; r++) {
            for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                int x = (site[0] & 15) + dx, z = (site[2] & 15) + dz;
                if (x < 0 || x >= 16 || z < 0 || z >= 16) continue;
                for (int y = site[1]; y <= site[1] + 5; y++) {
                    int floor = chunk.get(x, y - 1, z);
                    if (Block.solid[floor] && floor != Block.CACTUS && floor != Block.MAGMA_BLOCK
                            && floor != Block.SPAWNER && floor != Block.TRIAL_SPAWNER && floor != Block.END_PORTAL_FRAME
                            && chunk.get(x, y, z) == Block.AIR && chunk.get(x, y + 1, z) == Block.AIR)
                        return new int[]{site[0] + dx, y, site[2] + dz};
                }
            }
        }
        return null;
    }

    // Return x, y, z and whether there is room to stand at the result.
    static int[] locateBiome(World world, int target, int x0, int z0) {
        if (world.dimension != WorldGen.biomeDimension(target)) return null;
        boolean cave = target >= WorldGen.BIOME_LUSH_CAVES && target <= WorldGen.BIOME_DEEP_DARK;
        if (world.dimension == 0 && (world.worldType == 1 || world.worldType == 4)
                && world.gen.biomeAt(x0, z0) != target) return null;
        int best = 3200 * 3200 + 1, bx = 0, bz = 0, by = 0;
        for (int r = 0; r <= 3200 && r * r < best; r += 32) {
            for (int dz = -r; dz <= r; dz += 32) {
                int step = Math.abs(dz) == r ? 32 : 2 * r;
                for (int dx = -r; dx <= r; dx += step) {
                    int d = dx * dx + dz * dz;
                    if (d >= best) continue;
                    int x = x0 + dx, z = z0 + dz;
                    int surface = world.getBiome(x, z);
                    int y = world.dimension == 0 ? world.gen.heightAt(x, z) + 1 : 64;
                    if (cave && surface != target) {
                        int top = y - 33;
                        for (y = top; y >= Chunk.MIN_Y + 2; y -= 12)
                            if (world.gen.undergroundBiome(x, y, z, surface) == target) break;
                        if (y < Chunk.MIN_Y + 2) continue;
                    } else if (surface != target) continue;
                    best = d; bx = x; bz = z; by = y;
                }
            }
        }
        if (best > 3200 * 3200) return null;
        Chunk c = world.getOrCreateChunk(bx >> 4, bz >> 4);
        int x = bx & 15, z = bz & 15;
        int top = world.dimension == 1 ? 120 : c.topY(x, z) + 1;
        int surface = c.getBiome(x, z);
        for (int y = Math.min(Chunk.MAX_Y - 2, top); y > Chunk.MIN_Y; y--) {
            int floor = c.get(x, y - 1, z);
            if (!Block.solid[floor] || floor == Block.MAGMA_BLOCK || floor == Block.CACTUS
                    || c.get(x, y, z) != Block.AIR || c.get(x, y + 1, z) != Block.AIR) continue;
            if (cave && world.gen.undergroundBiome(bx, y, bz, surface) != target) continue;
            if (!cave && world.dimension == 0 && y < top - 4) break;
            return new int[]{bx, y, bz, 1};
        }
        return new int[]{bx, by, bz, 0};
    }

    private static double findSafeY(World world, int x, int z) {
        world.getOrCreateChunk(x >> 4, z >> 4);
        for (int y = Chunk.MAX_Y - 3; y > Chunk.MIN_Y + 2; y--) {
            if (Block.solid[world.getBlock(x, y - 1, z)]
                    && !Block.solid[world.getBlock(x, y, z)]
                    && !Block.solid[world.getBlock(x, y + 1, z)]) {
                return y;
            }
        }
        return world.spawnY;
    }

    private static DamageSource parseDamageSource(String dtype) {
        String k = dtype.startsWith("minecraft:") ? dtype.substring(10) : dtype;
        switch (k) {
            case "fire": case "on_fire": return DamageSource.fire();
            case "in_fire": return DamageSource.inFire();
            case "lava": return DamageSource.lava();
            case "fall": return DamageSource.fall();
            case "drown": return DamageSource.drown();
            case "freeze": return DamageSource.freeze();
            case "magic": case "indirect_magic": return DamageSource.magic();
            case "explosion": return DamageSource.explosion();
            case "starve": return DamageSource.starve();
            case "wither": return DamageSource.wither();
            case "cactus": return DamageSource.cactus();
            case "sweet_berry_bush": case "sweet_berry": return DamageSource.sweetBerry();
            case "out_of_world": case "void": return DamageSource.outOfWorld();
            case "in_wall": case "suffocation": return DamageSource.suffocation();
            case "mob_attack": return DamageSource.mobAttack();
            default: return DamageSource.generic();
        }
    }

    private static int[] mapParticleKind(String name) {
        String k = name.toLowerCase();
        if (k.startsWith("minecraft:")) k = k.substring(10);
        switch (k) {
            case "flame": case "soul_fire_flame": return new int[]{ParticleArt.P_FLAME, 0xFFFF9922};
            case "smoke": case "large_smoke": return new int[]{ParticleArt.P_SMOKE, 0xFFBBBBBB};
            case "explosion": return new int[]{ParticleArt.P_EXPLOSION, 0xFFEEEEEE};
            case "heart": return new int[]{ParticleArt.P_HEART, 0xFFFF3344};
            case "portal": case "witch": return new int[]{ParticleArt.P_PORTAL, 0xFFAA44FF};
            case "crit": return new int[]{ParticleArt.P_CRIT, 0xFFFFF0C8};
            case "bubble": case "splash": return new int[]{ParticleArt.P_BUBBLE, 0xFF66BBFF};
            case "dust": case "redstone": return new int[]{ParticleArt.P_REDSTONE, 0xFFFF2222};
            case "end_rod": case "glow": case "electric_spark": return new int[]{ParticleArt.P_GLOW, 0xFFEEFFFF};
            case "happy_villager": return new int[]{ParticleArt.P_SPARKLE, 0xFF55FF55};
            default: return new int[]{ParticleArt.P_SPARKLE, 0xFFFFFFFF};
        }
    }

    private static boolean setPlayerSlot(Player p, String slot, Item.Stack st) {
        String s = slot.toLowerCase();
        if (s.equals("weapon.mainhand") || s.equals("mainhand")) { p.inv[p.selected] = st; p.onSelectChanged(); return true; }
        if (s.equals("weapon.offhand") || s.equals("offhand")) { p.offhand[0] = st; return true; }
        if (s.equals("armor.head") || s.equals("head")) { p.armor[0] = st; return true; }
        if (s.equals("armor.chest") || s.equals("chest")) { p.armor[1] = st; return true; }
        if (s.equals("armor.legs") || s.equals("legs")) { p.armor[2] = st; return true; }
        if (s.equals("armor.feet") || s.equals("feet")) { p.armor[3] = st; return true; }
        if (s.startsWith("hotbar.")) {
            int idx = Integer.parseInt(s.substring(7));
            if (idx >= 0 && idx < 9) { p.inv[idx] = st; p.onSelectChanged(); return true; }
        }
        if (s.startsWith("inventory.")) {
            int idx = Integer.parseInt(s.substring(10));
            if (idx >= 0 && idx < 27) { p.inv[9 + idx] = st; return true; }
        }
        return false;
    }

    private static int parseContainerSlot(String slot) {
        String s = slot.toLowerCase();
        if (s.startsWith("container.")) {
            try { return Integer.parseInt(s.substring(10)); } catch (Exception ignored) {}
        }
        return -1;
    }
}
