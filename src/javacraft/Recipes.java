package javacraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Crafting and smelting recipes. */
public final class Recipes {
    static final int ANY_PLANKS = -1, ANY_LOG = -2, WOOD_SLAB = -3, STONE_TOOL = -4, SAND = -5, SOUL_BASE = -6, WOOL = -7;

    public static final class R {
        public int w, h;
        public int[] in;
        public Item.Stack out;
        public boolean shapeless;
    }
    static final List<R> list = new ArrayList<>();
    public static final HashMap<Integer, Integer> smelt = new HashMap<>();
    public static final HashMap<Integer, Integer> blastSmelt = new HashMap<>();
    public static final HashMap<Integer, Integer> smokeSmelt = new HashMap<>();
    public static final HashMap<Integer, int[][]> stonecut = new HashMap<>();
    public static final HashMap<Integer, Integer> fuel = new HashMap<>();

    static void shaped(int out, int cnt, String[] rows, Object... key) {
        HashMap<Character, Integer> k = new HashMap<>();
        for (int i = 0; i < key.length; i += 2) k.put((Character) key[i], (Integer) key[i + 1]);
        R r = new R();
        r.h = rows.length; r.w = rows[0].length();
        r.in = new int[r.w * r.h];
        for (int y = 0; y < r.h; y++)
            for (int x = 0; x < r.w; x++) {
                char c = rows[y].charAt(x);
                r.in[y * r.w + x] = c == ' ' ? 0 : k.get(c);
            }
        r.out = new Item.Stack(out, cnt);
        list.add(r);
    }
    static void shapeless(int out, int cnt, int... in) {
        R r = new R(); r.shapeless = true; r.in = in; r.out = new Item.Stack(out, cnt); list.add(r);
    }

    static int remainder(int id) {
        if(id==Item.MILK_BUCKET || id==Item.WATER_BUCKET || id==Item.LAVA_BUCKET)return Item.BUCKET;
        return id==Item.HONEY_BOTTLE?Item.GLASS_BOTTLE:0;
    }

    static boolean matches(int ing, int id) {
        if (ing == WOOD_SLAB) return Block.isWoodSlab(id);
        if (ing == ANY_PLANKS) return Block.isPlanks(id);
        if (ing == ANY_LOG) return (Block.isLog(id) || Block.isStrippedLog(id)) && id!=Block.BAMBOO_BLOCK && id!=Block.STRIPPED_BAMBOO_BLOCK;
        if (ing == STONE_TOOL) return id==Block.COBBLESTONE || id==Block.COBBLED_DEEPSLATE || id==Block.BLACKSTONE;
        if (ing == SAND) return id==Block.SAND || id==Block.RED_SAND;
        if (ing == SOUL_BASE) return id==Block.SOUL_SOIL || id==Block.SOUL_SAND;
        if (ing == WOOL) { for(int w: Block.WOOL_BY_COLOR) if(w==id)return true; return false; }
        if (ing <= -10) return VariantRecipes.matches(ing,id);
        return ing == id;
    }

    public static List<R> allRecipes() { return list; }

    public static boolean fitsGrid(R r, int gridSize) {
        if (r == null || r.in == null || Item.empty(r.out)) return false;
        if (r.shapeless) return r.in.length <= gridSize * gridSize;
        return r.w <= gridSize && r.h <= gridSize;
    }

    /** Category tab index matching vanilla recipe book: 1=Equipment, 2=Building, 3=Misc, 4=Redstone. */
    public static int recipeCategory(R r) {
        if (r == null || Item.empty(r.out)) return 3;
        int id = r.out.id;
        if (Variants.bulb(id) || id==Variants.SENSOR || id==Variants.CRAFTER) return 4;
        if (Item.isTool(id) || Item.isArmor(id) || id == Item.SHIELD || id == Item.BOW || id == Item.CROSSBOW
                || id == Item.ARROW || id == Item.SPECTRAL_ARROW || id == Item.TIPPED_ARROW || id == Item.MACE
                || id == Item.SHEARS || id == Item.FISHING_ROD || id == Item.FLINT_AND_STEEL || id == Item.BRUSH
                || id == Item.WOLF_ARMOR || id == Item.TURTLE_HELMET || id == Item.LEATHER_HORSE_ARMOR
                || id == Item.CARROT_ON_A_STICK || id == Item.WARPED_FUNGUS_ON_A_STICK
                || id == Item.SPYGLASS || id == Item.CLOCK || id == Item.COMPASS || id == Item.RECOVERY_COMPASS
                || id == Item.FIREWORK_ROCKET || id == Item.FIREWORK_STAR || id == Item.BUNDLE) {
            return 1;
        }
        if (id == Block.REDSTONE_BLOCK || id == Item.REDSTONE || id == Block.LEVER
                || Variants.type(id) == Block.STONE_BUTTON || Variants.type(id) == Block.OAK_BUTTON || id == Block.REDSTONE_TORCH
                || id == Block.REPEATER || id == Block.COMPARATOR || id == Block.PISTON
                || id == Block.STICKY_PISTON || id == Block.OBSERVER || id == Block.REDSTONE_LAMP
                || id == Block.TNT || Block.isDoor(id)
                || Variants.type(id) == Block.OAK_TRAPDOOR || id == Block.IRON_TRAPDOOR || Variants.type(id) == Block.OAK_FENCE_GATE
                || id == Block.RAIL || id == Block.POWERED_RAIL || id == Block.DETECTOR_RAIL || id == Block.ACTIVATOR_RAIL
                || Variants.type(id) == Block.STONE_PRESSURE_PLATE || Variants.type(id) == Block.OAK_PRESSURE_PLATE
                || id == Block.LIGHT_WEIGHTED_PRESSURE_PLATE || id == Block.HEAVY_WEIGHTED_PRESSURE_PLATE
                || id == Block.TARGET || id == Block.TRAPPED_CHEST || id == Block.HOPPER
                || id == Block.DISPENSER || id == Block.DROPPER || id == Block.DAYLIGHT_DETECTOR
                || id == Block.TRIPWIRE_HOOK || id == Block.NOTE_BLOCK || id == Block.LECTERN) {
            return 4;
        }
        if (Item.isBlock(id)) return 2;
        return 3;
    }

    public static int previewItemId(int ing) {
        if (ing == WOOD_SLAB) return Block.OAK_SLAB;
        if (ing == ANY_PLANKS) return Block.OAK_PLANKS;
        if (ing == ANY_LOG) return Block.OAK_LOG;
        if (ing == STONE_TOOL) return Block.COBBLESTONE;
        if (ing == SAND) return Block.SAND;
        if (ing == SOUL_BASE) return Block.SOUL_SAND;
        if (ing == WOOL) return Block.WOOL;
        if (ing <= -10) return VariantRecipes.preview(ing);
        return ing;
    }

    public static String ingredientSummary(R r) {
        if (r == null || r.in == null) return "";
        LinkedHashMap<Integer, Integer> counts = new LinkedHashMap<>();
        for (int ing : r.in) {
            if (ing != 0) counts.merge(ing, 1, Integer::sum);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            if (sb.length() > 0) sb.append(", ");
            int ing = e.getKey();
            String nm = ing==ANY_PLANKS ? "Доски" : ing==ANY_LOG ? "Брёвна" : ing==WOOD_SLAB ? "Деревянные плиты" : Item.name[previewItemId(ing)];
            sb.append(nm);
            if (e.getValue() > 1) sb.append(" x").append(e.getValue());
        }
        return sb.toString();
    }

    public static boolean canCraft(R r, Item.Stack[] inv, Item.Stack[] grid) {
        if (r == null || r.in == null) return false;
        int invN = inv != null ? inv.length : 0;
        int gridN = grid != null ? grid.length : 0;
        int totalSlots = invN + gridN;
        int[] ids = new int[totalSlots];
        int[] rem = new int[totalSlots];
        for (int i = 0; i < invN; i++) {
            if (!Item.empty(inv[i])) { ids[i] = inv[i].id; rem[i] = inv[i].count; }
        }
        for (int i = 0; i < gridN; i++) {
            if (!Item.empty(grid[i])) { ids[invN + i] = grid[i].id; rem[invN + i] = grid[i].count; }
        }
        for (int ing : r.in) {
            if (ing == 0) continue;
            boolean ok = false;
            for (int s = 0; s < totalSlots; s++) {
                if (rem[s] > 0 && matches(ing, ids[s])) {
                    rem[s]--;
                    ok = true;
                    break;
                }
            }
            if (!ok) return false;
        }
        return true;
    }

    public static boolean populateCraftGrid(R r, Player p, Item.Stack[] grid, int gridSize, boolean maxCraft) {
        if (r == null || p == null || grid == null || !fitsGrid(r, gridSize)) return false;
        for (int i = 0; i < grid.length; i++) {
            if (!Item.empty(grid[i])) {
                if (!p.addItem(grid[i])) return false;
                grid[i] = null;
            }
        }
        if (!canCraft(r, p.inv, null)) { p.onSelectChanged(); return false; }

        int sets = 0;
        int maxSets = maxCraft ? Math.max(1, 64 / Math.max(1, r.out.count)) : 1;
        while (sets < maxSets && canCraft(r, p.inv, null)) {
            int[] chosenSlot = new int[grid.length];
            Arrays.fill(chosenSlot, -1);
            int[] tempCounts = new int[p.inv.length];
            for (int i = 0; i < p.inv.length; i++) tempCounts[i] = !Item.empty(p.inv[i]) ? p.inv[i].count : 0;
            boolean okSet = true;
            int totalSlots = r.shapeless ? r.in.length : (r.w * r.h);
            for (int idx = 0; idx < totalSlots; idx++) {
                int ing = r.in[idx];
                if (ing == 0) continue;
                int gx = r.shapeless ? (idx % gridSize) : (idx % r.w);
                int gy = r.shapeless ? (idx / gridSize) : (idx / r.w);
                int gi = gy * gridSize + gx;
                if (gi >= grid.length) { okSet = false; break; }
                int existingId = !Item.empty(grid[gi]) ? grid[gi].id : 0;
                if (existingId > 0 && grid[gi].count >= Item.maxStack[existingId]) { okSet = false; break; }
                int found = -1;
                for (int i = 0; i < p.inv.length; i++) {
                    if (tempCounts[i] > 0 && p.inv[i] != null && matches(ing, p.inv[i].id)
                            && (existingId == 0 || p.inv[i].id == existingId)) {
                        found = i;
                        tempCounts[i]--;
                        break;
                    }
                }
                if (found < 0) { okSet = false; break; }
                chosenSlot[gi] = found;
            }
            if (!okSet) break;
            for (int gi = 0; gi < grid.length; gi++) {
                int si = chosenSlot[gi];
                if (si < 0) continue;
                int tid = p.inv[si].id;
                if (Item.empty(grid[gi])) grid[gi] = new Item.Stack(tid, 1);
                else grid[gi].count++;
                if (--p.inv[si].count <= 0) p.inv[si] = null;
            }
            sets++;
        }
        p.onSelectChanged();
        return sets > 0;
    }

    public static void init() {
        shapeless(Block.OAK_PLANKS, 4, Block.OAK_LOG);
        shapeless(Block.BIRCH_PLANKS, 4, Block.BIRCH_LOG);
        shapeless(Block.SPRUCE_PLANKS, 4, Block.SPRUCE_LOG);
        shapeless(Block.ACACIA_PLANKS, 4, Block.ACACIA_LOG);
        shapeless(Block.DARK_OAK_PLANKS, 4, Block.DARK_OAK_LOG);
        shapeless(Block.JUNGLE_PLANKS, 4, Block.JUNGLE_LOG);
        shapeless(Block.CHERRY_PLANKS, 4, Block.CHERRY_LOG);
        shapeless(Block.MANGROVE_PLANKS, 4, Block.MANGROVE_LOG);
        shapeless(Block.CRIMSON_PLANKS, 4, Block.CRIMSON_STEM);
        shapeless(Block.WARPED_PLANKS, 4, Block.WARPED_STEM);
        shapeless(Block.BAMBOO_PLANKS, 2, Block.BAMBOO_BLOCK);
        shapeless(Block.OAK_PLANKS, 4, Block.STRIPPED_OAK_LOG);
        shapeless(Block.BIRCH_PLANKS, 4, Block.STRIPPED_BIRCH_LOG);
        shapeless(Block.SPRUCE_PLANKS, 4, Block.STRIPPED_SPRUCE_LOG);
        shapeless(Block.ACACIA_PLANKS, 4, Block.STRIPPED_ACACIA_LOG);
        shapeless(Block.DARK_OAK_PLANKS, 4, Block.STRIPPED_DARK_OAK_LOG);
        shapeless(Block.JUNGLE_PLANKS, 4, Block.STRIPPED_JUNGLE_LOG);
        shapeless(Block.CHERRY_PLANKS, 4, Block.STRIPPED_CHERRY_LOG);
        shapeless(Block.MANGROVE_PLANKS, 4, Block.STRIPPED_MANGROVE_LOG);
        shapeless(Block.CRIMSON_PLANKS, 4, Block.STRIPPED_CRIMSON_STEM);
        shapeless(Block.WARPED_PLANKS, 4, Block.STRIPPED_WARPED_STEM);
        shapeless(Block.BAMBOO_PLANKS, 2, Block.STRIPPED_BAMBOO_BLOCK);
        shaped(Block.OAK_DOOR, 3, new String[]{"PP", "PP", "PP"}, 'P', Block.OAK_PLANKS);
        for (int i = 0; i < Block.DOOR_PLANKS.length; i++) {
            int door = Block.FIRST_WOOD_DOOR + i;
            shaped(door, 3, new String[]{"PP", "PP", "PP"}, 'P', Block.DOOR_PLANKS[i]);
            if (Block.isFlammable(door)) fuel.put(door, 200);
        }
        shaped(Block.COMPOSTER, 1, new String[]{"P P", "P P", "PPP"}, 'P', WOOD_SLAB);
        shaped(Block.LECTERN, 1, new String[]{"PPP", " B ", " P "}, 'P', WOOD_SLAB, 'B', Block.BOOKSHELF);
        shaped(Block.FLETCHING_TABLE, 1, new String[]{"FF", "PP", "PP"}, 'F', Item.FLINT, 'P', ANY_PLANKS);
        shaped(Block.SMITHING_TABLE, 1, new String[]{"II", "PP", "PP"}, 'I', Item.IRON_INGOT, 'P', ANY_PLANKS);
        shaped(Block.BLAST_FURNACE, 1, new String[]{"III", "IFI", "SSS"}, 'I', Item.IRON_INGOT, 'F', Block.FURNACE, 'S', Block.SMOOTH_STONE);
        shaped(Block.SMOKER, 1, new String[]{" L ", "LFL", " L "}, 'L', ANY_LOG, 'F', Block.FURNACE);
        shaped(Block.GRINDSTONE, 1, new String[]{"SIS", "P P"}, 'S', Item.STICK, 'I', Block.STONE_SLAB, 'P', ANY_PLANKS);
        shaped(Block.STONECUTTER, 1, new String[]{" I ", "SSS"}, 'I', Item.IRON_INGOT, 'S', Block.STONE);
        shaped(Block.BARREL, 1, new String[]{"PSP", "P P", "PSP"}, 'P', ANY_PLANKS, 'S', WOOD_SLAB);
        shaped(Block.LANTERN, 1, new String[]{"NNN", "NTN", "NNN"}, 'N', Item.IRON_NUGGET, 'T', Block.TORCH);
        shaped(Block.SOUL_LANTERN, 1, new String[]{"NNN", "NTN", "NNN"}, 'N', Item.IRON_NUGGET, 'T', Block.SOUL_TORCH);
        shapeless(Item.BONE_MEAL, 3, Item.BONE);
        shapeless(Item.SUGAR, 1, Block.SUGAR_CANE);
        shapeless(Item.FERMENTED_SPIDER_EYE, 1, Item.SPIDER_EYE, Item.SUGAR);
        shapeless(Item.FERMENTED_SPIDER_EYE, 1, Item.SPIDER_EYE, Item.BROWN_MUSHROOM, Item.SUGAR);
        shaped(Item.GLISTERING_MELON, 1, new String[]{"NNN", "NMN", "NNN"}, 'N', Item.GOLD_NUGGET, 'M', Item.MELON_SLICE);
        shapeless(Item.MAGMA_CREAM, 1, Item.BLAZE_POWDER, Item.SLIME_BALL);
        shapeless(Item.BLAZE_POWDER, 2, Item.BLAZE_ROD);
        shapeless(Item.WIND_CHARGE, 4, Item.BREEZE_ROD);
        shapeless(Item.ENDER_EYE, 1, Item.ENDER_PEARL, Item.BLAZE_POWDER);
        shapeless(Item.FIRE_CHARGE, 3, Item.BLAZE_POWDER, Item.COAL, Item.GUNPOWDER);
        shapeless(Item.MUSHROOM_STEW, 1, Item.RED_MUSHROOM, Item.BROWN_MUSHROOM, Item.BOWL);
        shaped(Item.SHEARS, 1, new String[]{" I", "I "}, 'I', Item.IRON_INGOT);
        shaped(Item.SHIELD, 1, new String[]{"PIP", "PPP", " P "}, 'I', Item.IRON_INGOT, 'P', ANY_PLANKS);
        shaped(Item.FISHING_ROD, 1, new String[]{"  S", " SX", "S X"}, 'S', Item.STICK, 'X', Item.STRING);
        shaped(Item.LEAD, 2, new String[]{"SS ", "SO ", "  S"}, 'S', Item.STRING, 'O', Item.SLIME_BALL);
        shaped(Item.BRUSH, 1, new String[]{"F", "C", "S"}, 'F', Item.FEATHER, 'C', Item.COPPER_INGOT, 'S', Item.STICK);
        shaped(Item.WOLF_ARMOR, 1, new String[]{"A  ", "AAA", "A A"}, 'A', Item.ARMADILLO_SCUTE);
        shaped(Item.TURTLE_HELMET, 1, new String[]{"TTT", "T T"}, 'T', Item.TURTLE_SCUTE);
        shapeless(Item.CARROT_ON_A_STICK, 1, Item.FISHING_ROD, Item.CARROT);
        shapeless(Item.WARPED_FUNGUS_ON_A_STICK, 1, Item.FISHING_ROD, Item.WARPED_FUNGUS);
        shaped(Item.LEATHER_HORSE_ARMOR, 1, new String[]{"L L", "LLL", "L L"}, 'L', Item.LEATHER);
        shaped(Item.END_CRYSTAL, 1, new String[]{"GGG", "GEG", "GTG"}, 'G', Block.GLASS, 'E', Item.ENDER_EYE, 'T', Item.GHAST_TEAR);
        shaped(Item.BREAD, 1, new String[]{"WWW"}, 'W', Item.WHEAT);
        shaped(Block.HAY_BLOCK, 1, new String[]{"WWW", "WWW", "WWW"}, 'W', Item.WHEAT);
        shapeless(Item.WHEAT, 9, Block.HAY_BLOCK);
        shaped(Block.QUARTZ_BLOCK, 1, new String[]{"QQ", "QQ"}, 'Q', Item.QUARTZ);
        shapeless(Item.SPLASH_POTION_WEAKNESS, 1, Item.GLASS_BOTTLE, Item.SPIDER_EYE, Item.GUNPOWDER);
        shaped(Item.STICK, 4, new String[]{"P", "P"}, 'P', ANY_PLANKS);
        shaped(Block.CRAFTING_TABLE, 1, new String[]{"PP", "PP"}, 'P', ANY_PLANKS);
        shaped(Block.TORCH, 4, new String[]{"C", "S"}, 'C', Item.COAL, 'S', Item.STICK);
        shaped(Block.FURNACE, 1, new String[]{"CCC", "C C", "CCC"}, 'C', STONE_TOOL);
        shaped(Block.CHEST, 1, new String[]{"PPP", "P P", "PPP"}, 'P', ANY_PLANKS);
        shaped(Block.JUKEBOX, 1, new String[]{"PPP", "PDP", "PPP"}, 'P', ANY_PLANKS, 'D', Item.DIAMOND);
        int[] heads = {ANY_PLANKS, STONE_TOOL, Item.IRON_INGOT, Item.GOLD_INGOT, Item.DIAMOND};
        for (int m = 0; m < 5; m++) {
            int h = heads[m];
            shaped(Item.tool(m, Item.TT_PICK), 1, new String[]{"XXX", " S ", " S "}, 'X', h, 'S', Item.STICK);
            shaped(Item.tool(m, Item.TT_AXE), 1, new String[]{"XX", "XS", " S"}, 'X', h, 'S', Item.STICK);
            shaped(Item.tool(m, Item.TT_SHOVEL), 1, new String[]{"X", "S", "S"}, 'X', h, 'S', Item.STICK);
            shaped(Item.tool(m, Item.TT_SWORD), 1, new String[]{"X", "X", "S"}, 'X', h, 'S', Item.STICK);
            shaped(Item.tool(m, Item.TT_HOE), 1, new String[]{"XX", " S", " S"}, 'X', h, 'S', Item.STICK);
        }
        // Armor recipes (Leather, Iron, Golden, Diamond)
        int[][] armorMats = {{0, Item.LEATHER}, {2, Item.IRON_INGOT}, {3, Item.GOLD_INGOT}, {4, Item.DIAMOND}};
        for (int[] am : armorMats) {
            int m = am[0], ing = am[1];
            shaped(Item.armor(m, Item.AS_HELMET), 1, new String[]{"XXX", "X X"}, 'X', ing);
            shaped(Item.armor(m, Item.AS_CHEST), 1, new String[]{"X X", "XXX", "XXX"}, 'X', ing);
            shaped(Item.armor(m, Item.AS_LEGS), 1, new String[]{"XXX", "X X", "X X"}, 'X', ing);
            shaped(Item.armor(m, Item.AS_BOOTS), 1, new String[]{"X X", "X X"}, 'X', ing);
        }
        int[][] blocks = {{Block.IRON_BLOCK, Item.IRON_INGOT}, {Block.GOLD_BLOCK, Item.GOLD_INGOT}, {Block.DIAMOND_BLOCK, Item.DIAMOND},
                {Block.COAL_BLOCK, Item.COAL}, {Block.LAPIS_BLOCK, Item.LAPIS},
                {Block.COPPER_BLOCK, Item.COPPER_INGOT}, {Block.EMERALD_BLOCK, Item.EMERALD},
                {Block.RAW_COPPER_BLOCK, Item.RAW_COPPER}, {Block.RAW_IRON_BLOCK, Item.RAW_IRON}, {Block.RAW_GOLD_BLOCK, Item.RAW_GOLD},
                {Item.GOLD_INGOT, Item.GOLD_NUGGET}};
        for (int[] b : blocks) {
            shaped(b[0], 1, new String[]{"XXX", "XXX", "XXX"}, 'X', b[1]);
            shapeless(b[1], 9, b[0]);
        }
        shapeless(Item.NETHERITE_INGOT, 1, Item.NETHERITE_SCRAP, Item.NETHERITE_SCRAP, Item.NETHERITE_SCRAP, Item.NETHERITE_SCRAP,
                Item.GOLD_INGOT, Item.GOLD_INGOT, Item.GOLD_INGOT, Item.GOLD_INGOT);
        shaped(Block.SANDSTONE, 1, new String[]{"SS", "SS"}, 'S', Block.SAND);
        shaped(Block.BRICKS, 1, new String[]{"BB", "BB"}, 'B', Item.BRICK);
        shaped(Block.STONE_BRICKS, 4, new String[]{"SS", "SS"}, 'S', Block.STONE);
        shaped(Block.GLOWSTONE, 1, new String[]{"GG", "GG"}, 'G', Item.GLOWSTONE_DUST);
        shaped(Block.CLAY, 1, new String[]{"CC", "CC"}, 'C', Item.CLAY_BALL);
        shaped(Item.PAPER, 3, new String[]{"SSS"}, 'S', Block.SUGAR_CANE);
        shapeless(Item.BOOK, 1, Item.PAPER, Item.PAPER, Item.PAPER, Item.LEATHER);
        shaped(Block.BOOKSHELF, 1, new String[]{"PPP", "BBB", "PPP"}, 'P', ANY_PLANKS, 'B', Item.BOOK);
        shaped(Item.BUCKET, 1, new String[]{"I I", " I "}, 'I', Item.IRON_INGOT);
        shaped(Block.IRON_BARS, 16, new String[]{"III", "III"}, 'I', Item.IRON_INGOT);
        shaped(Block.WOOL, 1, new String[]{"SS", "SS"}, 'S', Item.STRING);
        shaped(Item.ARROW, 4, new String[]{"F", "S", "E"}, 'F', Item.FLINT, 'S', Item.STICK, 'E', Item.FEATHER);
        shaped(Item.BOW, 1, new String[]{" SX", "S X", " SX"}, 'S', Item.STICK, 'X', Item.STRING);
        shapeless(Item.FLINT_AND_STEEL, 1, Item.IRON_INGOT, Item.FLINT);
        shaped(Item.GOLDEN_APPLE, 1, new String[]{"GGG", "GAG", "GGG"}, 'G', Item.GOLD_INGOT, 'A', Item.APPLE);
        shaped(Item.GOLDEN_CARROT, 1, new String[]{"NNN", "NCN", "NNN"}, 'N', Item.GOLD_NUGGET, 'C', Item.CARROT);
        shaped(Item.BOWL, 4, new String[]{"P P", " P "}, 'P', ANY_PLANKS);
        shaped(Item.GLASS_BOTTLE, 3, new String[]{"G G", " G "}, 'G', Block.GLASS);
        shapeless(Item.BEETROOT_SOUP, 1, Item.BOWL, Item.BEETROOT, Item.BEETROOT, Item.BEETROOT, Item.BEETROOT, Item.BEETROOT, Item.BEETROOT);
        shapeless(Block.MOSSY_COBBLE, 1, Block.COBBLESTONE, Block.VINE);
        shapeless(Block.MOSSY_COBBLE, 1, Block.COBBLESTONE, Block.MOSS_BLOCK);
        shaped(Block.MOSS_CARPET, 3, new String[]{"MM"}, 'M', Block.MOSS_BLOCK);
        shaped(Block.AMETHYST_BLOCK, 1, new String[]{"AA", "AA"}, 'A', Item.AMETHYST_SHARD);
        shaped(Block.CHISELED_STONE_BRICKS, 1, new String[]{"S", "S"}, 'S', Block.STONE_BRICK_SLAB);
        shapeless(Block.GRANITE, 1, Block.DIORITE, Item.QUARTZ);
        shapeless(Block.ANDESITE, 2, Block.DIORITE, Block.COBBLESTONE);
        shaped(Block.DIORITE, 2, new String[]{"CQ", "QC"}, 'C', Block.COBBLESTONE, 'Q', Item.QUARTZ);

        // Redstone, Rail & Functional Recipes
        shaped(Block.REDSTONE_BLOCK, 1, new String[]{"RRR", "RRR", "RRR"}, 'R', Item.REDSTONE);
        shapeless(Item.REDSTONE, 9, Block.REDSTONE_BLOCK);
        shaped(Block.LEVER, 1, new String[]{"S", "C"}, 'S', Item.STICK, 'C', Block.COBBLESTONE);
        shapeless(Block.STONE_BUTTON, 1, Block.STONE);
        shaped(Block.REDSTONE_TORCH, 1, new String[]{"R", "S"}, 'R', Item.REDSTONE, 'S', Item.STICK);
        shaped(Block.SOUL_TORCH, 4, new String[]{"C", "S", "D"}, 'C', Item.COAL, 'S', Item.STICK, 'D', SOUL_BASE);
        shaped(Block.SOUL_TORCH, 4, new String[]{"C", "S", "D"}, 'C', Item.CHARCOAL, 'S', Item.STICK, 'D', SOUL_BASE);
        shaped(Block.REPEATER, 1, new String[]{"TRT", "SSS"}, 'T', Block.REDSTONE_TORCH, 'R', Item.REDSTONE, 'S', Block.STONE);
        shaped(Block.COMPARATOR, 1, new String[]{" T ", "TQT", "SSS"}, 'T', Block.REDSTONE_TORCH, 'Q', Item.QUARTZ, 'S', Block.STONE);
        shaped(Block.PISTON, 1, new String[]{"PPP", "CIC", "CRC"}, 'P', ANY_PLANKS, 'C', Block.COBBLESTONE, 'I', Item.IRON_INGOT, 'R', Item.REDSTONE);
        shaped(Block.STICKY_PISTON, 1, new String[]{"S", "P"}, 'S', Item.SLIME_BALL, 'P', Block.PISTON);
        shaped(Block.OBSERVER, 1, new String[]{"CCC", "RRQ", "CCC"}, 'C', Block.COBBLESTONE, 'R', Item.REDSTONE, 'Q', Item.QUARTZ);
        shaped(Block.DISPENSER, 1, new String[]{"CCC", "CBC", "CRC"}, 'C', Block.COBBLESTONE, 'B', Item.BOW, 'R', Item.REDSTONE);
        shaped(Block.DROPPER, 1, new String[]{"CCC", "C C", "CRC"}, 'C', Block.COBBLESTONE, 'R', Item.REDSTONE);
        shaped(Block.HOPPER, 1, new String[]{"I I", "ICI", " I "}, 'I', Item.IRON_INGOT, 'C', Block.CHEST);
        shaped(Block.ENCHANTING_TABLE, 1, new String[]{" B ", "DOD", "OOO"}, 'B', Item.BOOK, 'D', Item.DIAMOND, 'O', Block.OBSIDIAN);
        shaped(Block.ENDER_CHEST, 1, new String[]{"OOO", "OEO", "OOO"}, 'O', Block.OBSIDIAN, 'E', Item.ENDER_EYE);
        shaped(Block.REDSTONE_LAMP, 1, new String[]{" R ", "RGR", " R "}, 'R', Item.REDSTONE, 'G', Block.GLOWSTONE);
        shaped(Block.DAYLIGHT_DETECTOR, 1, new String[]{"GGG", "QQQ", "SSS"}, 'G', Block.GLASS, 'Q', Item.QUARTZ, 'S', WOOD_SLAB);
        shaped(Block.NOTE_BLOCK, 1, new String[]{"PPP", "PRP", "PPP"}, 'P', ANY_PLANKS, 'R', Item.REDSTONE);
        shaped(Block.TRIPWIRE_HOOK, 2, new String[]{"I", "S", "P"}, 'I', Item.IRON_INGOT, 'S', Item.STICK, 'P', ANY_PLANKS);
        shapeless(Block.TRAPPED_CHEST, 1, Block.CHEST, Block.TRIPWIRE_HOOK);
        shaped(Block.IRON_DOOR, 3, new String[]{"II", "II", "II"}, 'I', Item.IRON_INGOT);
        shaped(Block.IRON_TRAPDOOR, 1, new String[]{"II", "II"}, 'I', Item.IRON_INGOT);
        shaped(Block.TNT, 1, new String[]{"GSG", "SGS", "GSG"}, 'G', Item.GUNPOWDER, 'S', SAND);
        shaped(Block.STONE_PRESSURE_PLATE, 1, new String[]{"SS"}, 'S', Block.STONE);
        shaped(Block.LIGHT_WEIGHTED_PRESSURE_PLATE, 1, new String[]{"GG"}, 'G', Item.GOLD_INGOT);
        shaped(Block.HEAVY_WEIGHTED_PRESSURE_PLATE, 1, new String[]{"II"}, 'I', Item.IRON_INGOT);
        shaped(Block.LADDER, 3, new String[]{"S S", "SSS", "S S"}, 'S', Item.STICK);
        shaped(Block.RAIL, 16, new String[]{"I I", "ISI", "I I"}, 'I', Item.IRON_INGOT, 'S', Item.STICK);
        shaped(Block.POWERED_RAIL, 6, new String[]{"G G", "GSG", "GRG"}, 'G', Item.GOLD_INGOT, 'S', Item.STICK, 'R', Item.REDSTONE);
        shaped(Block.DETECTOR_RAIL, 6, new String[]{"I I", "IPI", "IRI"}, 'I', Item.IRON_INGOT, 'P', Block.STONE_PRESSURE_PLATE, 'R', Item.REDSTONE);
        shaped(Block.ACTIVATOR_RAIL, 6, new String[]{"ISI", "ITI", "ISI"}, 'I', Item.IRON_INGOT, 'S', Item.STICK, 'T', Block.REDSTONE_TORCH);
        shaped(Block.ANVIL, 1, new String[]{"BBB", " I ", "III"}, 'B', Block.IRON_BLOCK, 'I', Item.IRON_INGOT);
        shaped(Block.CAULDRON, 1, new String[]{"I I", "I I", "III"}, 'I', Item.IRON_INGOT);
        shaped(Block.LOOM, 1, new String[]{"SS", "PP"}, 'S', Item.STRING, 'P', ANY_PLANKS);
        shaped(Block.CARTOGRAPHY_TABLE, 1, new String[]{"PP", "WW", "WW"}, 'P', Item.PAPER, 'W', ANY_PLANKS);
        shaped(Block.SLIME_BLOCK, 1, new String[]{"SSS", "SSS", "SSS"}, 'S', Item.SLIME_BALL);
        shapeless(Item.SLIME_BALL, 9, Block.SLIME_BLOCK);
        shaped(Block.TARGET, 1, new String[]{" R ", "RHR", " R "}, 'R', Item.REDSTONE, 'H', Block.HAY_BLOCK);
        shaped(Block.CAMPFIRE, 1, new String[]{" S ", "SCS", "LLL"}, 'S', Item.STICK, 'C', Item.COAL, 'L', ANY_LOG);
        shaped(Block.SOUL_CAMPFIRE, 1, new String[]{" S ", "SDS", "LLL"}, 'S', Item.STICK, 'D', SOUL_BASE, 'L', ANY_LOG);
        shaped(Item.MACE, 1, new String[]{"H", "B"}, 'H', Item.HEAVY_CORE, 'B', Item.BREEZE_ROD);

        // 16 Colors: Wool, Carpet, Bed, Terracotta, Concrete Powder, Stained Glass, Stained Glass Pane, Candle
        for (int c = 0; c < 16; c++) {
            int dye = Item.WHITE_DYE + c;
            shaped(Block.CARPET_BY_COLOR[c], 3, new String[]{"WW"}, 'W', Block.WOOL_BY_COLOR[c]);
            shaped(Block.BED_BY_COLOR[c], 1, new String[]{"WWW", "PPP"}, 'W', Block.WOOL_BY_COLOR[c], 'P', ANY_PLANKS);
            shaped(Block.TERRACOTTA_BY_COLOR[c], 8, new String[]{"TTT", "TDT", "TTT"}, 'T', Block.TERRACOTTA, 'D', dye);
            shapeless(Block.POWDER_BY_COLOR[c], 8, Block.SAND, Block.SAND, Block.SAND, Block.SAND,
                    Block.GRAVEL, Block.GRAVEL, Block.GRAVEL, Block.GRAVEL, dye);
            shaped(Block.GLASS_BY_COLOR[c], 8, new String[]{"GGG", "GDG", "GGG"}, 'G', Block.GLASS, 'D', dye);
            shaped(Block.PANE_BY_COLOR[c], 16, new String[]{"GGG", "GGG"}, 'G', Block.GLASS_BY_COLOR[c]);
            shaped(Block.PANE_BY_COLOR[c], 8, new String[]{"GGG", "GDG", "GGG"}, 'G', Block.GLASS_PANE, 'D', dye);
            shapeless(Block.CANDLE_BY_COLOR[c], 1, Block.CANDLE, dye);
        }
        shaped(Block.GLASS_PANE, 16, new String[]{"GGG", "GGG"}, 'G', Block.GLASS);
        shaped(Block.TINTED_GLASS, 2, new String[]{" A ", "AGA", " A "}, 'A', Item.AMETHYST_SHARD, 'G', Block.GLASS);
        shaped(Block.CANDLE, 1, new String[]{"S", "H"}, 'S', Item.STRING, 'H', Item.HONEYCOMB);
        shaped(Block.SHULKER_BOX, 1, new String[]{"S", "C", "S"}, 'S', Item.SHULKER_SHELL, 'C', Block.CHEST);

        // Missing 1.21.1 Utility, Exploration, Transport, Seeds & Block Recipes
        shaped(Item.IRON_INGOT, 1, new String[]{"NNN", "NNN", "NNN"}, 'N', Item.IRON_NUGGET);
        shapeless(Item.IRON_NUGGET, 9, Item.IRON_INGOT);
        shaped(Item.COMPASS, 1, new String[]{" I ", "IRI", " I "}, 'I', Item.IRON_INGOT, 'R', Item.REDSTONE);
        shaped(Item.CLOCK, 1, new String[]{" G ", "GRG", " G "}, 'G', Item.GOLD_INGOT, 'R', Item.REDSTONE);
        shaped(Item.RECOVERY_COMPASS, 1, new String[]{"EEE", "ECE", "EEE"}, 'E', Item.ECHO_SHARD, 'C', Item.COMPASS);
        shaped(Item.EMPTY_MAP, 1, new String[]{"PPP", "PCP", "PPP"}, 'P', Item.PAPER, 'C', Item.COMPASS);
        shaped(Item.SPYGLASS, 1, new String[]{"A", "C", "C"}, 'A', Item.AMETHYST_SHARD, 'C', Item.COPPER_INGOT);
        shaped(Item.CROSSBOW, 1, new String[]{"SIS", "XRX", " S "}, 'S', Item.STICK, 'I', Item.IRON_INGOT, 'X', Item.STRING, 'R', Block.TRIPWIRE_HOOK);
        shaped(Block.BREWING_STAND, 1, new String[]{" B ", "CCC"}, 'B', Item.BLAZE_ROD, 'C', STONE_TOOL);
        shapeless(Item.FIREWORK_ROCKET, 3, Item.PAPER, Item.GUNPOWDER);
        shapeless(Item.FIREWORK_ROCKET, 3, Item.PAPER, Item.GUNPOWDER, Item.GUNPOWDER);
        list.get(list.size()-1).out.damage = 1;
        shapeless(Item.FIREWORK_ROCKET, 3, Item.PAPER, Item.GUNPOWDER, Item.GUNPOWDER, Item.GUNPOWDER);
        list.get(list.size()-1).out.damage = 2;
        shapeless(Item.FIREWORK_ROCKET, 3, Item.PAPER, Item.GUNPOWDER, Item.FIREWORK_STAR);
        list.get(list.size()-1).out.damage = 4;
        for (int dye = Item.WHITE_DYE; dye <= Item.BLACK_DYE; dye++) {
            shapeless(Item.FIREWORK_STAR, 1, Item.GUNPOWDER, dye);
            list.get(list.size()-1).out.damage = dye - Item.WHITE_DYE;
        }
        shaped(Item.SPECTRAL_ARROW, 2, new String[]{" G ", "GAG", " G "}, 'G', Item.GLOWSTONE_DUST, 'A', Item.ARROW);
        shaped(Item.BUNDLE, 1, new String[]{"S", "L"}, 'S', Item.STRING, 'L', Item.LEATHER);
        shaped(Item.ARMOR_STAND, 1, new String[]{"SSS", " S ", "SXS"}, 'S', Item.STICK, 'X', Block.SMOOTH_STONE_SLAB);
        shaped(Item.PAINTING, 1, new String[]{"SSS", "SWS", "SSS"}, 'S', Item.STICK, 'W', WOOL);
        shaped(Item.ITEM_FRAME, 1, new String[]{"SSS", "SLS", "SSS"}, 'S', Item.STICK, 'L', Item.LEATHER);
        shapeless(Item.GLOW_ITEM_FRAME, 1, Item.ITEM_FRAME, Item.GLOW_INK_SAC);
        shapeless(Item.WRITABLE_BOOK, 1, Item.BOOK, Item.INK_SAC, Item.FEATHER);
        shaped(Item.DISC_BASE + 14, 1, new String[]{"FFF", "FFF", "FFF"}, 'F', Item.DISC_FRAGMENT_5);
        shaped(Block.NETHER_BRICKS, 1, new String[]{"NN", "NN"}, 'N', Item.NETHER_BRICK);
        shaped(Block.PURPUR_BLOCK, 4, new String[]{"PP", "PP"}, 'P', Item.POPPED_CHORUS_FRUIT);
        shapeless(Item.PUMPKIN_SEEDS, 4, Block.PUMPKIN);
        shapeless(Item.MELON_SEEDS, 1, Item.MELON_SLICE);
        shaped(Item.COOKIE, 8, new String[]{"WCW"}, 'W', Item.WHEAT, 'C', Item.COCOA_BEANS);
        shapeless(Item.PUMPKIN_PIE, 1, Block.PUMPKIN, Item.SUGAR, Item.EGG);
        shapeless(Item.RABBIT_STEW, 1, Item.COOKED_RABBIT, Item.CARROT, Item.BAKED_POTATO, Item.BROWN_MUSHROOM, Item.BOWL);
        shapeless(Item.SUSPICIOUS_STEW, 1, Item.RED_MUSHROOM, Item.BROWN_MUSHROOM, Item.BOWL, Block.DANDELION);
        shaped(Block.CAKE, 1, new String[]{"MMM", "SES", "WWW"}, 'M', Item.MILK_BUCKET, 'S', Item.SUGAR, 'E', Item.EGG, 'W', Item.WHEAT);
        shaped(Item.OAK_BOAT, 1, new String[]{"P P", "PPP"}, 'P', Block.OAK_PLANKS);
        shaped(Item.SPRUCE_BOAT, 1, new String[]{"P P", "PPP"}, 'P', Block.SPRUCE_PLANKS);
        shaped(Item.BIRCH_BOAT, 1, new String[]{"P P", "PPP"}, 'P', Block.BIRCH_PLANKS);
        shaped(Item.ACACIA_BOAT, 1, new String[]{"P P", "PPP"}, 'P', Block.ACACIA_PLANKS);
        shaped(Item.DARK_OAK_BOAT, 1, new String[]{"P P", "PPP"}, 'P', Block.DARK_OAK_PLANKS);
        shaped(Item.MANGROVE_BOAT, 1, new String[]{"P P", "PPP"}, 'P', Block.MANGROVE_PLANKS);
        shaped(Item.CHERRY_BOAT, 1, new String[]{"P P", "PPP"}, 'P', Block.CHERRY_PLANKS);
        shaped(Item.BAMBOO_RAFT, 1, new String[]{"P P", "PPP"}, 'P', Block.BAMBOO_PLANKS);
        shapeless(Item.OAK_CHEST_BOAT, 1, Item.OAK_BOAT, Block.CHEST);
        shaped(Item.MINECART, 1, new String[]{"I I", "III"}, 'I', Item.IRON_INGOT);
        shapeless(Item.CHEST_MINECART, 1, Item.MINECART, Block.CHEST);
        shapeless(Item.FURNACE_MINECART, 1, Item.MINECART, Block.FURNACE);
        shapeless(Item.TNT_MINECART, 1, Item.MINECART, Block.TNT);
        shapeless(Item.HOPPER_MINECART, 1, Item.MINECART, Block.HOPPER);
        shaped(Block.SNOW_BLOCK, 1, new String[]{"BB", "BB"}, 'B', Item.SNOWBALL);
        // 16 Dyes & mixes
        shapeless(Item.WHITE_DYE, 1, Item.BONE_MEAL);
        shapeless(Item.LIGHT_GRAY_DYE, 1, Block.OXEYE_DAISY);
        shapeless(Item.LIGHT_GRAY_DYE, 1, Block.AZURE_BLUET);
        shapeless(Item.LIGHT_GRAY_DYE, 1, Block.WHITE_TULIP);
        shapeless(Item.WHITE_DYE, 1, Block.LILY_OF_THE_VALLEY);
        shapeless(Item.LIGHT_BLUE_DYE, 1, Block.BLUE_ORCHID);
        shapeless(Item.MAGENTA_DYE, 1, Block.ALLIUM);
        shapeless(Item.RED_DYE, 1, Block.RED_TULIP);
        shapeless(Item.ORANGE_DYE, 1, Block.ORANGE_TULIP);
        shapeless(Item.PINK_DYE, 1, Block.PINK_TULIP);
        shapeless(Item.BLACK_DYE, 1, Block.WITHER_ROSE);
        shapeless(Item.RED_DYE, 2, Block.ROSE_BUSH);
        shapeless(Item.YELLOW_DYE, 2, Block.SUNFLOWER);
        shapeless(Item.MAGENTA_DYE, 2, Block.LILAC);
        shapeless(Item.PINK_DYE, 2, Block.PEONY);
        shapeless(Item.LIGHT_GRAY_DYE, 3, Item.WHITE_DYE, Item.WHITE_DYE, Item.BLACK_DYE);
        shapeless(Item.MAGENTA_DYE, 3, Item.BLUE_DYE, Item.RED_DYE, Item.PINK_DYE);
        shapeless(Item.MAGENTA_DYE, 4, Item.BLUE_DYE, Item.RED_DYE, Item.RED_DYE, Item.WHITE_DYE);
        shapeless(Item.YELLOW_DYE, 1, Block.DANDELION);
        shapeless(Item.RED_DYE, 1, Block.POPPY);
        shapeless(Item.BLUE_DYE, 1, Block.CORNFLOWER);
        shapeless(Item.BLUE_DYE, 1, Item.LAPIS);
        shapeless(Item.PINK_DYE, 1, Block.PINK_PETALS);
        shapeless(Item.BLACK_DYE, 1, Item.INK_SAC);
        shapeless(Item.BROWN_DYE, 1, Item.COCOA_BEANS);
        shapeless(Item.ORANGE_DYE, 2, Item.RED_DYE, Item.YELLOW_DYE);
        shapeless(Item.LIME_DYE, 2, Item.GREEN_DYE, Item.WHITE_DYE);
        shapeless(Item.PINK_DYE, 2, Item.RED_DYE, Item.WHITE_DYE);
        shapeless(Item.GRAY_DYE, 2, Item.BLACK_DYE, Item.WHITE_DYE);
        shapeless(Item.LIGHT_GRAY_DYE, 2, Item.GRAY_DYE, Item.WHITE_DYE);
        shapeless(Item.LIGHT_BLUE_DYE, 2, Item.BLUE_DYE, Item.WHITE_DYE);
        shapeless(Item.CYAN_DYE, 2, Item.BLUE_DYE, Item.GREEN_DYE);
        shapeless(Item.PURPLE_DYE, 2, Item.BLUE_DYE, Item.RED_DYE);
        shapeless(Item.MAGENTA_DYE, 2, Item.PURPLE_DYE, Item.PINK_DYE);
        shaped(Block.TORCH, 4, new String[]{"C", "S"}, 'C', Item.CHARCOAL, 'S', Item.STICK);
        shaped(Block.CAMPFIRE, 1, new String[]{" S ", "SCS", "LLL"}, 'S', Item.STICK, 'C', Item.CHARCOAL, 'L', ANY_LOG);
        // Stairs, Slabs, Walls & Utility Blocks
        for (int i = 0; i < Block.SHAPE_MATERIALS.length; i++) {
            int material = Block.SHAPE_MATERIALS[i];
            shaped(Block.EXTRA_STAIRS + i, 4, new String[]{"X  ", "XX ", "XXX"}, 'X', material);
            shaped(Block.EXTRA_SLABS + i, 6, new String[]{"XXX"}, 'X', material);
        }
        int[][] stairsPairs = {
                {Block.OAK_STAIRS, Block.OAK_PLANKS}, {Block.SPRUCE_STAIRS, Block.SPRUCE_PLANKS}, {Block.BIRCH_STAIRS, Block.BIRCH_PLANKS},
                {Block.COBBLESTONE_STAIRS, Block.COBBLESTONE}, {Block.STONE_BRICK_STAIRS, Block.STONE_BRICKS},
                {Block.SANDSTONE_STAIRS, Block.SANDSTONE}, {Block.BRICK_STAIRS, Block.BRICKS},
                {Block.DEEPSLATE_BRICK_STAIRS, Block.DEEPSLATE_BRICKS}, {Block.NETHER_BRICK_STAIRS, Block.NETHER_BRICKS},
                {Block.QUARTZ_STAIRS, Block.QUARTZ_BLOCK}, {Block.PURPUR_STAIRS, Block.PURPUR_BLOCK}
        };
        for (int[] sp : stairsPairs) shaped(sp[0], 4, new String[]{"X  ", "XX ", "XXX"}, 'X', sp[1]);
        int[][] slabPairs = {
                {Block.OAK_SLAB, Block.OAK_PLANKS}, {Block.SPRUCE_SLAB, Block.SPRUCE_PLANKS}, {Block.BIRCH_SLAB, Block.BIRCH_PLANKS},
                {Block.COBBLESTONE_SLAB, Block.COBBLESTONE}, {Block.STONE_BRICK_SLAB, Block.STONE_BRICKS},
                {Block.SMOOTH_STONE_SLAB, Block.SMOOTH_STONE}, {Block.SANDSTONE_SLAB, Block.SANDSTONE}, {Block.BRICK_SLAB, Block.BRICKS},
                {Block.DEEPSLATE_BRICK_SLAB, Block.DEEPSLATE_BRICKS}, {Block.NETHER_BRICK_SLAB, Block.NETHER_BRICKS},
                {Block.QUARTZ_SLAB, Block.QUARTZ_BLOCK}, {Block.PURPUR_SLAB, Block.PURPUR_BLOCK}
        };
        for (int[] sp : slabPairs) shaped(sp[0], 6, new String[]{"XXX"}, 'X', sp[1]);
        shaped(Block.COBBLESTONE_WALL, 6, new String[]{"XXX", "XXX"}, 'X', Block.COBBLESTONE);
        shaped(Block.STONE_BRICK_WALL, 6, new String[]{"XXX", "XXX"}, 'X', Block.STONE_BRICKS);
        shaped(Block.DEEPSLATE_BRICK_WALL, 6, new String[]{"XXX", "XXX"}, 'X', Block.DEEPSLATE_BRICKS);
        shaped(Block.NETHER_BRICK_FENCE, 6, new String[]{"NSN", "NSN"}, 'N', Block.NETHER_BRICKS, 'S', Item.NETHER_BRICK);
        shaped(Block.BEACON, 1, new String[]{"GGG", "GSG", "OOO"}, 'G', Block.GLASS, 'S', Item.NETHER_STAR, 'O', Block.OBSIDIAN);
        shaped(Block.CONDUIT, 1, new String[]{"NNN", "NHN", "NNN"}, 'N', Item.NAUTILUS_SHELL, 'H', Item.HEART_OF_THE_SEA);
        shaped(Block.RESPAWN_ANCHOR, 1, new String[]{"CCC", "GGG", "CCC"}, 'C', Block.CRYING_OBSIDIAN, 'G', Block.GLOWSTONE);
        shaped(Block.LODESTONE, 1, new String[]{"SSS", "SNS", "SSS"}, 'S', Block.CHISELED_STONE_BRICKS, 'N', Item.NETHERITE_INGOT);
        shaped(Block.CHAIN, 1, new String[]{"N", "I", "N"}, 'N', Item.IRON_NUGGET, 'I', Item.IRON_INGOT);
        shaped(Block.LIGHTNING_ROD, 1, new String[]{"C", "C", "C"}, 'C', Item.COPPER_INGOT);
        shaped(Block.END_ROD, 4, new String[]{"B", "C"}, 'B', Item.BLAZE_ROD, 'C', Item.POPPED_CHORUS_FRUIT);
        shaped(Block.SCAFFOLDING, 6, new String[]{"BSB", "B B", "B B"}, 'B', Item.BAMBOO, 'S', Item.STRING);
        shaped(Block.CHISELED_BOOKSHELF, 1, new String[]{"PPP", "SSS", "PPP"}, 'P', ANY_PLANKS, 'S', WOOD_SLAB);
        shaped(Block.BEEHIVE, 1, new String[]{"PPP", "HHH", "PPP"}, 'P', ANY_PLANKS, 'H', Item.HONEYCOMB);
        shaped(Block.DRIED_KELP_BLOCK, 1, new String[]{"KKK", "KKK", "KKK"}, 'K', Item.DRIED_KELP);
        shapeless(Item.DRIED_KELP, 9, Block.DRIED_KELP_BLOCK);
        shaped(Block.HONEYCOMB_BLOCK, 1, new String[]{"HH", "HH"}, 'H', Item.HONEYCOMB);
        shaped(Block.HONEY_BLOCK, 1, new String[]{"HH", "HH"}, 'H', Item.HONEY_BOTTLE);
        shapeless(Item.SUGAR, 3, Item.HONEY_BOTTLE);
        shaped(Block.BONE_BLOCK, 1, new String[]{"BBB", "BBB", "BBB"}, 'B', Item.BONE_MEAL);
        shapeless(Item.BONE_MEAL, 9, Block.BONE_BLOCK);
        shaped(Block.NETHERITE_BLOCK, 1, new String[]{"NNN", "NNN", "NNN"}, 'N', Item.NETHERITE_INGOT);
        shapeless(Item.NETHERITE_INGOT, 9, Block.NETHERITE_BLOCK);
        shaped(Block.SEA_LANTERN, 1, new String[]{"SCS", "CCC", "SCS"}, 'S', Item.PRISMARINE_SHARD, 'C', Item.PRISMARINE_CRYSTALS);
        shaped(Block.PRISMARINE, 1, new String[]{"SS", "SS"}, 'S', Item.PRISMARINE_SHARD);
        shaped(Block.PRISMARINE_BRICKS, 1, new String[]{"SSS", "SSS", "SSS"}, 'S', Item.PRISMARINE_SHARD);
        shaped(Block.DARK_PRISMARINE, 1, new String[]{"SSS", "SDS", "SSS"}, 'S', Item.PRISMARINE_SHARD, 'D', Item.BLACK_DYE);
        shaped(Block.CUT_COPPER, 4, new String[]{"CC", "CC"}, 'C', Block.COPPER_BLOCK);
        shaped(Block.DEEPSLATE_BRICKS, 4, new String[]{"DD", "DD"}, 'D', Block.POLISHED_DEEPSLATE);
        shaped(Block.DEEPSLATE_TILES, 4, new String[]{"DD", "DD"}, 'D', Block.DEEPSLATE_BRICKS);
        shaped(Block.POLISHED_DEEPSLATE, 4, new String[]{"DD", "DD"}, 'D', Block.COBBLED_DEEPSLATE);
        shaped(Block.POLISHED_GRANITE, 4, new String[]{"GG", "GG"}, 'G', Block.GRANITE);
        shaped(Block.POLISHED_DIORITE, 4, new String[]{"DD", "DD"}, 'D', Block.DIORITE);
        shaped(Block.POLISHED_ANDESITE, 4, new String[]{"AA", "AA"}, 'A', Block.ANDESITE);
        shaped(Block.POLISHED_BLACKSTONE, 4, new String[]{"BB", "BB"}, 'B', Block.BLACKSTONE);
        shaped(Block.POLISHED_BLACKSTONE_BRICKS, 4, new String[]{"BB", "BB"}, 'B', Block.POLISHED_BLACKSTONE);
        shaped(Block.END_STONE_BRICKS, 4, new String[]{"EE", "EE"}, 'E', Block.END_STONE);
        shaped(Variants.CUT_SANDSTONE, 4, new String[]{"SS", "SS"}, 'S', Block.SANDSTONE);
        shaped(Block.RED_NETHER_BRICKS, 1, new String[]{"NW", "WN"}, 'N', Item.NETHER_BRICK, 'W', Item.NETHER_WART);
        shaped(Block.QUARTZ_PILLAR, 2, new String[]{"Q", "Q"}, 'Q', Block.QUARTZ_BLOCK);
        shaped(Block.PACKED_MUD, 1, new String[]{"MW"}, 'M', Block.MUD, 'W', Item.WHEAT);
        shaped(Block.MUD_BRICKS, 4, new String[]{"MM", "MM"}, 'M', Block.PACKED_MUD);
        shapeless(Block.MOSSY_STONE_BRICKS, 1, Block.STONE_BRICKS, Block.VINE);
        shapeless(Block.MOSSY_STONE_BRICKS, 1, Block.STONE_BRICKS, Block.MOSS_BLOCK);
        shaped(Block.BAMBOO_BLOCK, 1, new String[]{"BBB","BBB","BBB"}, 'B', Item.BAMBOO);
        shaped(Item.STICK, 1, new String[]{"B","B"}, 'B', Item.BAMBOO);
        shaped(Block.BAMBOO_MOSAIC, 1, new String[]{"B","B"}, 'B', Block.EXTRA_SLABS + 5);

        smelt.put(Block.IRON_ORE, Item.IRON_INGOT);
        smelt.put(Block.DEEPSLATE_IRON_ORE, Item.IRON_INGOT);
        smelt.put(Item.RAW_IRON, Item.IRON_INGOT);
        smelt.put(Block.GOLD_ORE, Item.GOLD_INGOT);
        smelt.put(Block.DEEPSLATE_GOLD_ORE, Item.GOLD_INGOT);
        smelt.put(Block.NETHER_GOLD_ORE, Item.GOLD_INGOT);
        smelt.put(Item.RAW_GOLD, Item.GOLD_INGOT);
        smelt.put(Block.COPPER_ORE, Item.COPPER_INGOT);
        smelt.put(Block.DEEPSLATE_COPPER_ORE, Item.COPPER_INGOT);
        smelt.put(Item.RAW_COPPER, Item.COPPER_INGOT);
        smelt.put(Block.ANCIENT_DEBRIS, Item.NETHERITE_SCRAP);
        smelt.put(Block.SAND, Block.GLASS);
        smelt.put(Block.COBBLESTONE, Block.STONE);
        smelt.put(Block.COBBLED_DEEPSLATE, Block.DEEPSLATE);
        smelt.put(Item.PORKCHOP, Item.COOKED_PORKCHOP);
        smelt.put(Item.BEEF, Item.COOKED_BEEF);
        smelt.put(Item.CHICKEN, Item.COOKED_CHICKEN);
        smelt.put(Item.MUTTON, Item.COOKED_MUTTON);
        smelt.put(Item.RABBIT, Item.COOKED_RABBIT);
        smelt.put(Item.COD, Item.COOKED_COD);
        smelt.put(Item.SALMON, Item.COOKED_SALMON);
        smelt.put(Item.POTATO, Item.BAKED_POTATO);
        smelt.put(Item.CLAY_BALL, Item.BRICK);
        smelt.put(Block.OAK_LOG, Item.CHARCOAL);
        smelt.put(Block.BIRCH_LOG, Item.CHARCOAL);
        smelt.put(Block.SPRUCE_LOG, Item.CHARCOAL);
        smelt.put(Block.DARK_OAK_LOG, Item.CHARCOAL);
        smelt.put(Block.JUNGLE_LOG, Item.CHARCOAL);
        smelt.put(Block.ACACIA_LOG, Item.CHARCOAL);
        smelt.put(Block.CHERRY_LOG, Item.CHARCOAL);
        smelt.put(Block.MANGROVE_LOG, Item.CHARCOAL);
        smelt.put(Block.NETHERRACK, Item.NETHER_BRICK);
        smelt.put(Item.CHORUS_FRUIT, Item.POPPED_CHORUS_FRUIT);
        smelt.put(Block.CACTUS, Item.GREEN_DYE);
        smelt.put(Block.DIAMOND_ORE, Item.DIAMOND);
        smelt.put(Block.DEEPSLATE_DIAMOND_ORE, Item.DIAMOND);
        smelt.put(Block.EMERALD_ORE, Item.EMERALD);
        smelt.put(Block.DEEPSLATE_EMERALD_ORE, Item.EMERALD);
        smelt.put(Block.COAL_ORE, Item.COAL);
        smelt.put(Block.DEEPSLATE_COAL_ORE, Item.COAL);
        smelt.put(Block.REDSTONE_ORE, Item.REDSTONE);
        smelt.put(Block.DEEPSLATE_REDSTONE_ORE, Item.REDSTONE);
        smelt.put(Block.LAPIS_ORE, Item.LAPIS);
        smelt.put(Block.DEEPSLATE_LAPIS_ORE, Item.LAPIS);
        smelt.put(Block.NETHER_QUARTZ_ORE, Item.QUARTZ);

        // Blast Furnace (ores & metals at 2x speed = 100 ticks)
        blastSmelt.put(Block.IRON_ORE, Item.IRON_INGOT);
        blastSmelt.put(Block.DEEPSLATE_IRON_ORE, Item.IRON_INGOT);
        blastSmelt.put(Item.RAW_IRON, Item.IRON_INGOT);
        blastSmelt.put(Block.GOLD_ORE, Item.GOLD_INGOT);
        blastSmelt.put(Block.DEEPSLATE_GOLD_ORE, Item.GOLD_INGOT);
        blastSmelt.put(Block.NETHER_GOLD_ORE, Item.GOLD_INGOT);
        blastSmelt.put(Item.RAW_GOLD, Item.GOLD_INGOT);
        blastSmelt.put(Block.COPPER_ORE, Item.COPPER_INGOT);
        blastSmelt.put(Block.DEEPSLATE_COPPER_ORE, Item.COPPER_INGOT);
        blastSmelt.put(Item.RAW_COPPER, Item.COPPER_INGOT);
        blastSmelt.put(Block.ANCIENT_DEBRIS, Item.NETHERITE_SCRAP);
        blastSmelt.put(Block.DIAMOND_ORE, Item.DIAMOND);
        blastSmelt.put(Block.DEEPSLATE_DIAMOND_ORE, Item.DIAMOND);
        blastSmelt.put(Block.EMERALD_ORE, Item.EMERALD);
        blastSmelt.put(Block.DEEPSLATE_EMERALD_ORE, Item.EMERALD);
        blastSmelt.put(Block.COAL_ORE, Item.COAL);
        blastSmelt.put(Block.DEEPSLATE_COAL_ORE, Item.COAL);
        blastSmelt.put(Block.REDSTONE_ORE, Item.REDSTONE);
        blastSmelt.put(Block.DEEPSLATE_REDSTONE_ORE, Item.REDSTONE);
        blastSmelt.put(Block.LAPIS_ORE, Item.LAPIS);
        blastSmelt.put(Block.DEEPSLATE_LAPIS_ORE, Item.LAPIS);
        blastSmelt.put(Block.NETHER_QUARTZ_ORE, Item.QUARTZ);

        // Smoker (food at 2x speed = 100 ticks)
        smokeSmelt.put(Item.PORKCHOP, Item.COOKED_PORKCHOP);
        smokeSmelt.put(Item.BEEF, Item.COOKED_BEEF);
        smokeSmelt.put(Item.CHICKEN, Item.COOKED_CHICKEN);
        smokeSmelt.put(Item.MUTTON, Item.COOKED_MUTTON);
        smokeSmelt.put(Item.RABBIT, Item.COOKED_RABBIT);
        smokeSmelt.put(Item.COD, Item.COOKED_COD);
        smokeSmelt.put(Item.SALMON, Item.COOKED_SALMON);
        smokeSmelt.put(Item.POTATO, Item.BAKED_POTATO);
        smokeSmelt.put(Block.KELP, Item.DRIED_KELP);
        smokeSmelt.put(Item.KELP, Item.DRIED_KELP);
        smelt.put(Block.KELP, Item.DRIED_KELP);
        smelt.put(Item.KELP, Item.DRIED_KELP);
        smelt.put(Block.STONE, Block.SMOOTH_STONE);
        smelt.put(Block.WET_SPONGE, Block.SPONGE);
        smelt.put(Block.SANDSTONE, Block.SMOOTH_SANDSTONE);
        smelt.put(Block.QUARTZ_BLOCK, Block.SMOOTH_QUARTZ);
        for (int c = 0; c < 16; c++) {
            smelt.put(Block.TERRACOTTA_BY_COLOR[c], Block.GLAZED_BY_COLOR[c]);
        }

        // Stonecutter recipes: input block -> {{outputId, count}, ...}
        stonecut.put(Block.STONE, new int[][]{{Block.STONE_BRICKS, 1}, {Block.CHISELED_STONE_BRICKS, 1}, {Block.STONE_BRICK_STAIRS, 1}, {Block.STONE_BRICK_SLAB, 2}, {Block.STONE_BRICK_WALL, 1}});
        stonecut.put(Block.STONE_BRICKS, new int[][]{{Block.CHISELED_STONE_BRICKS, 1}, {Block.STONE_BRICK_STAIRS, 1}, {Block.STONE_BRICK_SLAB, 2}, {Block.STONE_BRICK_WALL, 1}});
        stonecut.put(Block.COBBLESTONE, new int[][]{{Block.COBBLESTONE_STAIRS, 1}, {Block.COBBLESTONE_SLAB, 2}, {Block.COBBLESTONE_WALL, 1}});
        stonecut.put(Block.SMOOTH_STONE, new int[][]{{Block.SMOOTH_STONE_SLAB, 2}});
        stonecut.put(Block.COBBLED_DEEPSLATE, new int[][]{{Block.POLISHED_DEEPSLATE, 1}, {Block.DEEPSLATE_BRICKS, 1}, {Block.DEEPSLATE_TILES, 1}, {Block.CHISELED_DEEPSLATE, 1}, {Block.DEEPSLATE_BRICK_STAIRS, 1}, {Block.DEEPSLATE_BRICK_SLAB, 2}, {Block.DEEPSLATE_BRICK_WALL, 1}});
        stonecut.put(Block.DEEPSLATE_BRICKS, new int[][]{{Block.DEEPSLATE_TILES, 1}, {Block.CHISELED_DEEPSLATE, 1}, {Block.DEEPSLATE_BRICK_STAIRS, 1}, {Block.DEEPSLATE_BRICK_SLAB, 2}, {Block.DEEPSLATE_BRICK_WALL, 1}});
        stonecut.put(Block.BLACKSTONE, new int[][]{{Block.POLISHED_BLACKSTONE, 1}, {Block.POLISHED_BLACKSTONE_BRICKS, 1}});
        stonecut.put(Block.GRANITE, new int[][]{{Block.POLISHED_GRANITE, 1}});
        stonecut.put(Block.DIORITE, new int[][]{{Block.POLISHED_DIORITE, 1}});
        stonecut.put(Block.ANDESITE, new int[][]{{Block.POLISHED_ANDESITE, 1}});
        stonecut.put(Block.TUFF, new int[][]{{Block.TUFF_BRICKS, 1}});
        stonecut.put(Block.CLAY, new int[][]{{Block.BRICKS, 1}});
        stonecut.put(Block.BRICKS, new int[][]{{Block.BRICK_STAIRS, 1}, {Block.BRICK_SLAB, 2}});
        stonecut.put(Block.SAND, new int[][]{{Block.SANDSTONE, 1}});
        stonecut.put(Block.SANDSTONE, new int[][]{{Block.CHISELED_SANDSTONE, 1}, {Variants.CUT_SANDSTONE, 1}, {Block.SANDSTONE_STAIRS, 1}, {Block.SANDSTONE_SLAB, 2}});
        stonecut.put(Block.NETHER_BRICKS, new int[][]{{Block.NETHER_BRICK_STAIRS, 1}, {Block.NETHER_BRICK_SLAB, 2}, {Block.NETHER_BRICK_FENCE, 1}});
        stonecut.put(Block.QUARTZ_BLOCK, new int[][]{{Block.QUARTZ_PILLAR, 1}, {Block.QUARTZ_STAIRS, 1}, {Block.QUARTZ_SLAB, 2}});
        stonecut.put(Block.PURPUR_BLOCK, new int[][]{{Block.PURPUR_PILLAR, 1}, {Block.PURPUR_STAIRS, 1}, {Block.PURPUR_SLAB, 2}});
        stonecut.put(Block.COPPER_BLOCK, new int[][]{{Block.CUT_COPPER, 4}});

        fuel.put(Item.COAL, 1600);
        fuel.put(Item.CHARCOAL, 1600);
        fuel.put(Block.COAL_BLOCK, 16000);
        for (int i = 0; i < Block.MASONRY.length; i++) {
            int base = Block.MASONRY[i], stair = Block.STONE_STAIRS + i * 2, slab = stair + 1;
            shaped(stair, 4, new String[]{"S  ", "SS ", "SSS"}, 'S', base);
            shaped(slab, 6, new String[]{"SSS"}, 'S', base);
            int[][] old = stonecut.getOrDefault(base, new int[0][]);
            int[][] options = Arrays.copyOf(old, old.length + 2);
            options[old.length] = new int[]{stair, 1};
            options[old.length + 1] = new int[]{slab, 2};
            stonecut.put(base, options);
        }
        fuel.put(Item.OAK_DOOR, 200);
        fuel.put(Item.LAVA_BUCKET, 20000);
        fuel.put(Item.BLAZE_ROD, 2400);
        fuel.put(Block.DRIED_KELP_BLOCK, 4000);
        fuel.put(Item.OAK_BOAT, 1200);
        fuel.put(Item.SPRUCE_BOAT, 1200);
        fuel.put(Item.BIRCH_BOAT, 1200);
        fuel.put(Item.JUNGLE_BOAT, 1200);
        fuel.put(Item.ACACIA_BOAT, 1200);
        fuel.put(Item.DARK_OAK_BOAT, 1200);
        fuel.put(Item.MANGROVE_BOAT, 1200);
        fuel.put(Item.CHERRY_BOAT, 1200);
        fuel.put(Item.BAMBOO_RAFT, 1200);
        fuel.put(Item.OAK_CHEST_BOAT, 1200);
        fuel.put(Item.STICK, 100);
        fuel.put(Item.BAMBOO, 50);
        fuel.put(Block.SCAFFOLDING, 50);
        for (int b : new int[]{Block.OAK_PLANKS, Block.BIRCH_PLANKS, Block.SPRUCE_PLANKS, Block.ACACIA_PLANKS,
                Block.DARK_OAK_PLANKS, Block.JUNGLE_PLANKS, Block.CHERRY_PLANKS, Block.MANGROVE_PLANKS,
                Block.BAMBOO_PLANKS, Block.BAMBOO_MOSAIC,
                Block.OAK_LOG, Block.BIRCH_LOG, Block.SPRUCE_LOG, Block.ACACIA_LOG, Block.DARK_OAK_LOG,
                Block.JUNGLE_LOG, Block.CHERRY_LOG, Block.MANGROVE_LOG, Block.BAMBOO_BLOCK,
                Block.STRIPPED_OAK_LOG, Block.STRIPPED_SPRUCE_LOG, Block.STRIPPED_BIRCH_LOG,
                Block.STRIPPED_JUNGLE_LOG, Block.STRIPPED_ACACIA_LOG, Block.STRIPPED_DARK_OAK_LOG,
                Block.STRIPPED_MANGROVE_LOG, Block.STRIPPED_CHERRY_LOG, Block.STRIPPED_BAMBOO_BLOCK,
                Block.CRAFTING_TABLE, Block.CHEST, Block.TRAPPED_CHEST, Block.BARREL, Block.BOOKSHELF,
                Block.CHISELED_BOOKSHELF, Block.LOOM, Block.CARTOGRAPHY_TABLE, Block.FLETCHING_TABLE,
                Block.SMITHING_TABLE, Block.COMPOSTER, Block.LECTERN, Block.NOTE_BLOCK, Block.DAYLIGHT_DETECTOR,
                Block.OAK_FENCE, Block.OAK_FENCE_GATE, Block.OAK_TRAPDOOR, Block.LADDER, Block.OAK_PRESSURE_PLATE}) fuel.put(b, 300);
        for (int i = 0; i < Block.SHAPE_MATERIALS.length; i++) {
            int material = Block.SHAPE_MATERIALS[i];
            if (material == Block.CRIMSON_PLANKS || material == Block.WARPED_PLANKS) continue;
            fuel.put(Block.EXTRA_STAIRS + i, 300);
            fuel.put(Block.EXTRA_SLABS + i, 150);
        }
        for (int b : new int[]{Block.OAK_SLAB, Block.SPRUCE_SLAB, Block.BIRCH_SLAB}) fuel.put(b, 150);
        for (int b : new int[]{Block.OAK_STAIRS, Block.SPRUCE_STAIRS, Block.BIRCH_STAIRS}) fuel.put(b, 300);
        for (int b : new int[]{Block.OAK_SAPLING, Block.SPRUCE_SAPLING, Block.BIRCH_SAPLING, Block.JUNGLE_SAPLING,
                Block.ACACIA_SAPLING, Block.DARK_OAK_SAPLING, Block.CHERRY_SAPLING, Block.MANGROVE_PROPAGULE,
                Item.BOWL, Item.OAK_SIGN, Block.OAK_BUTTON, Block.WOOL, Block.CYAN_WOOL}) fuel.put(b, 100);
        for (int t = 0; t < 4; t++) fuel.put(Item.tool(0, t), 200);
        VariantRecipes.init();
    }

    /** Find the crafting result for a square grid of size gw*gw. */
    public static Item.Stack match(Item.Stack[] grid, int gw) {
        if (gw==3 && grid.length>=9) {
            boolean pot=true;
            for (int i=0;i<9;i++) {
                if ((i&1)==0) { if(!Item.empty(grid[i])) pot=false; }
                else if (Item.empty(grid[i]) || !(grid[i].id==Item.BRICK ||
                        (grid[i].id>=Item.ANGLER_SHERD && grid[i].id<=Item.GUSTER_SHERD))) pot=false;
            }
            if(pot) return new Item.Stack(Block.DECORATED_POT,1);
        }
        int minX = gw, minY = gw, maxX = -1, maxY = -1, n = 0;
        for (int y = 0; y < gw; y++)
            for (int x = 0; x < gw; x++)
                if (!Item.empty(grid[y * gw + x])) {
                    minX = Math.min(minX, x); maxX = Math.max(maxX, x); minY = Math.min(minY, y); maxY = Math.max(maxY, y); n++;
                }
        if (n == 0) return null;
        int paper = 0, powder = 0, stars = 0, first = 0, last = 0, dyes = 0;
        for (Item.Stack part : grid) {
            if (Item.empty(part)) continue;
            if (part.id == Item.PAPER) paper++;
            else if (part.id == Item.GUNPOWDER) powder++;
            else if (part.id == Item.FIREWORK_STAR) {
                last = part.damage & 15;
                if (stars++ == 0) first = last;
            } else if (part.id >= Item.WHITE_DYE && part.id <= Item.BLACK_DYE) {
                dyes++;
                last = part.id - Item.WHITE_DYE;
            }
        }
        if (paper == 1 && powder >= 1 && powder <= 3 && stars <= 7 && n == paper + powder + stars)
            return new Item.Stack(Item.FIREWORK_ROCKET, 3, (powder-1) | stars<<2 | first<<5 | last<<9);
        if (powder == 1 && dyes == 1 && n == 2) return new Item.Stack(Item.FIREWORK_STAR, 1, last);
        if (n == 2) {
            Item.Stack shulk = null, dye = null;
            for (Item.Stack s : grid) {
                if (Item.empty(s)) continue;
                if (Block.isShulkerBox(s.id) && shulk == null) shulk = s;
                else if (s.id >= Item.WHITE_DYE && s.id <= Item.BLACK_DYE && dye == null) dye = s;
            }
            if (shulk != null && dye != null) {
                int c = dye.id - Item.WHITE_DYE;
                if (c >= 0 && c < 16) {
                    Item.Stack out = shulk.withCount(1);
                    out.id = Block.SHULKER_BY_COLOR[c];
                    return out;
                }
            }
        }
        int w = maxX - minX + 1, h = maxY - minY + 1;
        for (R r : list) {
            if (r.shapeless) {
                if (r.in.length != n) continue;
                boolean[] used = new boolean[r.in.length];
                boolean ok = true;
                for (Item.Stack s : grid) {
                    if (Item.empty(s)) continue;
                    boolean f = false;
                    for (int i = 0; i < r.in.length; i++)
                        if (!used[i] && matches(r.in[i], s.id)) { used[i] = true; f = true; break; }
                    if (!f) { ok = false; break; }
                }
                if (ok) return r.out.copy();
                continue;
            }
            if (r.w != w || r.h != h) continue;
            for (int mirror = 0; mirror < 2; mirror++) {
                boolean ok = true;
                for (int y = 0; y < h && ok; y++)
                    for (int x = 0; x < w && ok; x++) {
                        int rx = mirror == 1 ? w - 1 - x : x;
                        int ing = r.in[y * w + rx];
                        Item.Stack s = grid[(minY + y) * gw + minX + x];
                        if (ing == 0) { if (!Item.empty(s)) ok = false; }
                        else if (Item.empty(s) || !matches(ing, s.id)) ok = false;
                    }
                if (ok) return r.out.copy();
            }
        }
        // Vanilla 2-item durability repair in crafting grid (any 2 identical damageable items -> combined + 5% bonus)
        if (n == 2) {
            Item.Stack a = null, b = null;
            for (Item.Stack s : grid) {
                if (Item.empty(s)) continue;
                if (a == null) a = s;
                else { b = s; break; }
            }
            if (a != null && b != null && a.id == b.id && Item.maxDamage[a.id] > 0) {
                int maxD = Item.maxDamage[a.id];
                int remA = Math.max(0, maxD - a.damage);
                int remB = Math.max(0, maxD - b.damage);
                int newRem = Math.min(maxD, remA + remB + maxD / 20);
                return new Item.Stack(a.id, 1, Math.max(0, maxD - newRem));
            }
        }
        return null;
    }

    /** Brewing stand recipe lookup for (bottleItemId, ingredientItemId) -> resultItemId (or 0 if invalid). */
    public static int brewResult(int bottleId, int ingredientId) {
        Item.Stack res = Potions.brew(new Item.Stack(bottleId, 1), ingredientId);
        return res != null ? res.id : 0;
    }
}
