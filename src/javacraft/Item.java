package javacraft;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Item registry: 0..255 block items, 256..299 materials/food, 300..319 tools, 320..339 armor. */
public final class Item {
    public static final int MAX = 4096;
    public static final int STICK = 256, COAL = 257, IRON_INGOT = 258, GOLD_INGOT = 259, DIAMOND = 260, REDSTONE = 261,
            LAPIS = 262, FLINT = 263, APPLE = 264, PORKCHOP = 265, COOKED_PORKCHOP = 266, BEEF = 267, COOKED_BEEF = 268,
            CHICKEN = 269, COOKED_CHICKEN = 270, ROTTEN_FLESH = 271, LEATHER = 272, FEATHER = 273, BONE = 274,
            STRING = 275, GUNPOWDER = 276, ARROW = 277, BRICK = 278, CLAY_BALL = 279, PAPER = 280, BOOK = 281,
            GLOWSTONE_DUST = 283, BUCKET = 284, WATER_BUCKET = 285, LAVA_BUCKET = 286, BOW = 287,
            FLINT_AND_STEEL = 288, QUARTZ = 289, GOLDEN_APPLE = 290, COMPASS = 291, BOWL = 293, GLASS_BOTTLE = 294;
    public static final int OAK_SIGN = Block.OAK_SIGN, CAKE = Block.CAKE, OAK_DOOR = Block.OAK_DOOR, RED_BED = Block.RED_BED;
    public static final int SPAWN_EGG_BASE = 360; // 360..369: legacy 10 spawn eggs
    public static final int EXT_SPAWN_EGG_BASE = 520; // 520..587: extended 68 spawn eggs (mobs 10..77)

    // Full Minecraft 1.21.1 Food & Drink catalog (370..401) + Trading/Village items (402..409)
    public static final int MUTTON = 370, COOKED_MUTTON = 371, RABBIT = 372, COOKED_RABBIT = 373,
            COD = 374, COOKED_COD = 375, SALMON = 376, COOKED_SALMON = 377, TROPICAL_FISH = 378, PUFFERFISH = 379,
            MELON_SLICE = 380, CARROT = 381, POTATO = 382, BAKED_POTATO = 383, POISONOUS_POTATO = 384,
            BEETROOT = 385, SWEET_BERRIES = 386, GLOW_BERRIES = 387, DRIED_KELP = 388, CHORUS_FRUIT = 389,
            BREAD = 390, COOKIE = 391, PUMPKIN_PIE = 392, MUSHROOM_STEW = 393, BEETROOT_SOUP = 394,
            RABBIT_STEW = 395, SUSPICIOUS_STEW = 396, HONEY_BOTTLE = 397, MILK_BUCKET = 398,
            GOLDEN_CARROT = 399, ENCHANTED_GOLDEN_APPLE = 400, SPIDER_EYE = 401;
    public static final int EMERALD = 402, WHEAT = 403, ENDER_PEARL = 404, EXPERIENCE_BOTTLE = 405,
            NAME_TAG = 406, ENCHANTED_BOOK = 407, CROSSBOW = 408, SPLASH_POTION_WEAKNESS = 409;
    // Composter, Brewing & Potion items (410..427)
    public static final int BONE_MEAL = 410, BLAZE_POWDER = 411, NETHER_WART = 412, WATER_BOTTLE = 413,
            AWKWARD_POTION = 414, POTION_HEALING = 415, POTION_SWIFTNESS = 416, POTION_STRENGTH = 417,
            POTION_REGEN = 418, POTION_FIRE_RES = 419, POTION_NIGHT_VISION = 420, POTION_POISON = 421,
            POTION_WEAKNESS = 422, SUGAR = 423, MAGMA_CREAM = 424, GHAST_TEAR = 425,
            GLISTERING_MELON = 426, FERMENTED_SPIDER_EYE = 427;
    // 1.21.1 Raw Ores, Copper, Gold Nugget & Netherite (428..434)
    public static final int RAW_COPPER = 428, RAW_IRON = 429, RAW_GOLD = 430, COPPER_INGOT = 431,
            GOLD_NUGGET = 432, NETHERITE_SCRAP = 433, NETHERITE_INGOT = 434;
    // 1.21.1 Mob Drops, Utility Gear, Spawn Buckets, Heads & Projectiles (435..498)
    public static final int SHEARS = 435, SHIELD = 436, FISHING_ROD = 437, SADDLE = 438, LEAD = 439,
            TOTEM_OF_UNDYING = 440, TRIDENT = 441, WIND_CHARGE = 442, BREEZE_ROD = 443, BLAZE_ROD = 444,
            SLIME_BALL = 445, PRISMARINE_SHARD = 446, PRISMARINE_CRYSTALS = 447, SHULKER_SHELL = 448,
            PHANTOM_MEMBRANE = 449, NETHER_STAR = 450, OMINOUS_BOTTLE = 451, DRAGON_BREATH = 452,
            NAUTILUS_SHELL = 453, SNOWBALL = 454, EGG = 455, RABBIT_FOOT = 456, RABBIT_HIDE = 457,
            INK_SAC = 458, GLOW_INK_SAC = 459, TURTLE_SCUTE = 460, ARMADILLO_SCUTE = 461,
            WOLF_ARMOR = 462, TURTLE_HELMET = 463, BRUSH = 464, GOAT_HORN = 465, HONEYCOMB = 466,
            BAMBOO = 467, SEAGRASS = 468, KELP = 469, WHEAT_SEEDS = 470, TORCHFLOWER_SEEDS = 471,
            PITCHER_POD = 472, SNIFFER_EGG = 473, TURTLE_EGG = 474, CARROT_ON_A_STICK = 475,
            WARPED_FUNGUS_ON_A_STICK = 476, AMETHYST_SHARD = 477, ENDER_EYE = 478, FIRE_CHARGE = 479,
            IRON_HORSE_ARMOR = 480, GOLDEN_HORSE_ARMOR = 481, DIAMOND_HORSE_ARMOR = 482, LEATHER_HORSE_ARMOR = 483,
            COD_BUCKET = 484, SALMON_BUCKET = 485, TROPICAL_FISH_BUCKET = 486, PUFFERFISH_BUCKET = 487,
            AXOLOTL_BUCKET = 488, TADPOLE_BUCKET = 489, WITHER_SKELETON_SKULL = 490, CREEPER_HEAD = 491,
            ZOMBIE_HEAD = 492, SKELETON_SKULL = 493, PIGLIN_HEAD = 494, END_CRYSTAL = 495,
            RED_MUSHROOM = 496, BROWN_MUSHROOM = 497, WARPED_FUNGUS = 498;

    public static final int MACE = 499, NETHERITE_PICKAXE = 500, NETHERITE_AXE = 501,
            NETHERITE_SHOVEL = 502, NETHERITE_SWORD = 503,
            NETHERITE_HELMET = 504, NETHERITE_CHESTPLATE = 505, NETHERITE_LEGGINGS = 506, NETHERITE_BOOTS = 507;

    // Additional Drinkable & Splash Potions (590..621)
    public static final int POTION_LEAPING = 590, POTION_SLOWNESS = 591, POTION_TURTLE_MASTER = 592,
            POTION_WATER_BREATHING = 593, POTION_INVISIBILITY = 594, POTION_HARMING = 595,
            POTION_SLOW_FALLING = 596, POTION_LUCK = 597, POTION_WIND_CHARGED = 598,
            POTION_WEAVING = 599, POTION_OOZING = 600, POTION_INFESTED = 601,
            SPLASH_POTION_HEALING = 602, SPLASH_POTION_SWIFTNESS = 603, SPLASH_POTION_STRENGTH = 604,
            SPLASH_POTION_REGEN = 605, SPLASH_POTION_FIRE_RES = 606, SPLASH_POTION_NIGHT_VISION = 607,
            SPLASH_POTION_POISON = 608, SPLASH_POTION_LEAPING = 609, SPLASH_POTION_SLOWNESS = 610,
            SPLASH_POTION_TURTLE_MASTER = 611, SPLASH_POTION_WATER_BREATHING = 612,
            SPLASH_POTION_INVISIBILITY = 613, SPLASH_POTION_HARMING = 614, SPLASH_POTION_SLOW_FALLING = 615,
            SPLASH_POTION_LUCK = 616, SPLASH_POTION_WIND_CHARGED = 617, SPLASH_POTION_WEAVING = 618,
            SPLASH_POTION_OOZING = 619, SPLASH_POTION_INFESTED = 620, SPLASH_WATER_BOTTLE = 621;

    public static final int TOOL_BASE = 300;  // 300 + material*4 + type
    public static final int TT_PICK = 0, TT_AXE = 1, TT_SHOVEL = 2, TT_SWORD = 3, TT_HOE = 4;

    // Missing Minecraft 1.21.1 Items: Hoes, 16 Dyes, Utility/Transport/World Items (625..688)
    public static final int WOODEN_HOE = 625, STONE_HOE = 626, IRON_HOE = 627, GOLDEN_HOE = 628, DIAMOND_HOE = 629, NETHERITE_HOE = 630;
    public static final int WHITE_DYE = 631, ORANGE_DYE = 632, MAGENTA_DYE = 633, LIGHT_BLUE_DYE = 634,
            YELLOW_DYE = 635, LIME_DYE = 636, PINK_DYE = 637, GRAY_DYE = 638,
            LIGHT_GRAY_DYE = 639, CYAN_DYE = 640, PURPLE_DYE = 641, BLUE_DYE = 642,
            BROWN_DYE = 643, GREEN_DYE = 644, RED_DYE = 645, BLACK_DYE = 646;
    public static final int SPYGLASS = 647, ELYTRA = 648, FIREWORK_ROCKET = 649, FIREWORK_STAR = 650,
            SPECTRAL_ARROW = 651, CLOCK = 652, RECOVERY_COMPASS = 653, ECHO_SHARD = 654,
            HEART_OF_THE_SEA = 655, IRON_NUGGET = 656, CHARCOAL = 657, NETHER_BRICK = 658,
            POPPED_CHORUS_FRUIT = 659, POWDER_SNOW_BUCKET = 660,
            PUMPKIN_SEEDS = 661, MELON_SEEDS = 662, BEETROOT_SEEDS = 663, COCOA_BEANS = 664,
            WRITABLE_BOOK = 665, WRITTEN_BOOK = 666,
            OAK_BOAT = 667, SPRUCE_BOAT = 668, BIRCH_BOAT = 669, JUNGLE_BOAT = 670, ACACIA_BOAT = 671, OAK_CHEST_BOAT = 672,
            MINECART = 673, CHEST_MINECART = 674, FURNACE_MINECART = 675, TNT_MINECART = 676, HOPPER_MINECART = 677,
            ARMOR_STAND = 678, PAINTING = 679, ITEM_FRAME = 680, GLOW_ITEM_FRAME = 681, BUNDLE = 682,
            TRIAL_KEY = 683, OMINOUS_TRIAL_KEY = 684, HEAVY_CORE = 685,
            NETHERITE_UPGRADE_TEMPLATE = 686, DISC_FRAGMENT_5 = 687, DEBUG_STICK = 688,
            // Extended non-block items (1200+)
            DRAGON_HEAD = 1200, PLAYER_HEAD = 1201, TIPPED_ARROW = 1202, LINGERING_POTION = 1203,
            EMPTY_MAP = 1204, FILLED_MAP = 1205,
            DARK_OAK_BOAT = 1206, MANGROVE_BOAT = 1207, CHERRY_BOAT = 1208, BAMBOO_RAFT = 1209,
            COMMAND_BLOCK_MINECART = 1210,
            COAST_TRIM = 1211, DUNE_TRIM = 1212, EYE_TRIM = 1213, RIB_TRIM = 1214,
            SENTRY_TRIM = 1215, SILENCE_TRIM = 1216, SNOUT_TRIM = 1217, SPIRE_TRIM = 1218,
            TIDE_TRIM = 1219, VEX_TRIM = 1220, WARD_TRIM = 1221, WILD_TRIM = 1222, FLOW_TRIM = 1223, BOLT_TRIM = 1224,
            ANGLER_SHERD = 1225, ARCHER_SHERD = 1226, SKULL_SHERD = 1227, HEART_SHERD = 1228,
            PRIZE_SHERD = 1229, SNORT_SHERD = 1230, FLOW_SHERD = 1231, GUSTER_SHERD = 1232;
    public static final String[] MAT_NAMES = {"Деревянн", "Каменн", "Железн", "Золот", "Алмазн"};
    public static final int[] MAT_LEVEL = {0, 1, 2, 0, 3, 4};
    public static final float[] MAT_SPEED = {2, 4, 6, 12, 8, 9};
    public static final int[] MAT_DUR = {59, 131, 250, 32, 1561};

    // Armor: 320 + mat*4 + slot (mat: 0=leather,1=chainmail,2=iron,3=golden,4=diamond; slot: 0=helmet,1=chest,2=legs,3=boots)
    public static final int ARMOR_BASE = 320;
    public static final int AS_HELMET = 0, AS_CHEST = 1, AS_LEGS = 2, AS_BOOTS = 3;
    public static final String[] ARMOR_TEX_MAT = {"leather", "chainmail", "iron", "gold", "diamond", "netherite"};

    // Music Discs: 340..358 (all 19 official Minecraft 1.21.1 discs!)
    public static final int DISC_BASE = 340;
    public static final String[] DISC_KEYS = {
            "13", "cat", "blocks", "chirp", "far", "mall", "mellohi", "stal", "strad", "ward",
            "11", "wait", "pigstep", "otherside", "5", "relic", "creator", "creator_music_box", "precipice"
    };
    public static final String[] DISC_TITLES = {
            "Luma — Пыльный винил",
            "Luma — Пиксельный сон",
            "Luma — Переполох",
            "Luma — Ночной рынок",
            "Luma — Конечная станция",
            "Luma — Забытые игрушки",
            "Luma — Полночный поезд",
            "Luma — Коралловый риф",
            "Luma — Зал автоматов",
            "Luma — Радиотень",
            "Luma — Лёд на закате",
            "Luma — Литейная",
            "Luma — Потайная лестница",
            "Luma — Старые рельсы",
            "Luma — Потерянное солнце",
            "Luma — Праздник механизмов",
            "Luma — Шкатулка",
            "Luma — Последний прыжок",
            "Luma — Лунный балкон"
    };
    public static final int[][] ARMOR_DEF = {
            {1, 3, 2, 1}, // Leather (7)
            {2, 5, 4, 1}, // Chainmail (12)
            {2, 6, 5, 2}, // Iron (15)
            {2, 5, 3, 1}, // Golden (11)
            {3, 8, 6, 3}  // Diamond (20)
    };
    public static final int[][] ARMOR_DUR = {
            {55, 80, 75, 65},
            {165, 240, 225, 195},
            {165, 240, 225, 195},
            {77, 112, 105, 91},
            {363, 528, 495, 429}
    };

    public static final String[] name = new String[MAX];
    public static final String[] key = new String[MAX];
    public static final int[] icon = new int[MAX], maxStack = new int[MAX], food = new int[MAX], maxDamage = new int[MAX];
    public static final int[] bowPullIcon = new int[3], crossbowPullIcon = new int[3];
    public static int crossbowArrowIcon, crossbowFireworkIcon, fishingRodCastIcon;
    public static final int[] eatTicks = new int[MAX], returnItem = new int[MAX];
    public static final float[] saturation = new float[MAX];
    public static final boolean[] exists = new boolean[MAX], edible = new boolean[MAX], alwaysEdible = new boolean[MAX],
            isDrink = new boolean[MAX], inFoodTab = new boolean[MAX];

    static void def(int id, String n, String tex, int stack) {
        name[id] = n; key[id] = tex; icon[id] = Textures.get("item/" + tex); maxStack[id] = stack; exists[id] = true;
    }
    static void food(int id, int f, float sat) {
        food[id] = f; saturation[id] = sat; edible[id] = true; eatTicks[id] = 32; inFoodTab[id] = true;
    }
    static void foodEx(int id, int f, float sat, int ticks, boolean always, boolean drink, int ret) {
        food[id] = f; saturation[id] = sat; edible[id] = true; eatTicks[id] = ticks;
        alwaysEdible[id] = always; isDrink[id] = drink; returnItem[id] = ret; inFoodTab[id] = true;
    }

    public static void init() {
        for (int b = 1; b < Block.COUNT; b++) {
            if (!Block.exists[b]) continue;
            name[b] = Block.name[b]; key[b] = Block.key[b]; icon[b] = Block.icon[b]; maxStack[b] = 64; exists[b] = true;
        }
        if (Textures.findAsset("item/sugar_cane.png") != null) icon[Block.SUGAR_CANE] = Textures.get("item/sugar_cane");
        if (Textures.findAsset("item/oak_sign.png") != null) icon[Block.OAK_SIGN] = Textures.get("item/oak_sign");
        if (Textures.findAsset("item/cake.png") != null) icon[Block.CAKE] = Textures.get("item/cake");
        for (int id = Block.FIRST_WOOD_DOOR; id < Variants.WOOD; id++) {
            icon[id] = Textures.get("item/" + Block.key[id]);
        }
        if (Textures.findAsset("item/oak_door.png") != null) icon[Block.OAK_DOOR] = Textures.get("item/oak_door");
        if (Textures.findAsset("item/lantern.png") != null) icon[Block.LANTERN] = Textures.get("item/lantern");
        if (Textures.findAsset("item/soul_lantern.png") != null) icon[Block.SOUL_LANTERN] = Textures.get("item/soul_lantern");
        if (Textures.findAsset("item/bell.png") != null) icon[Block.BELL] = Textures.get("item/bell");
        if (Textures.findAsset("item/brewing_stand.png") != null) icon[Block.BREWING_STAND] = Textures.get("item/brewing_stand");
        if (Textures.findAsset("item/iron_door.png") != null) icon[Block.IRON_DOOR] = Textures.get("item/iron_door");
        if (Textures.findAsset("item/repeater.png") != null) icon[Block.REPEATER] = Textures.get("item/repeater");
        if (Textures.findAsset("item/comparator.png") != null) icon[Block.COMPARATOR] = Textures.get("item/comparator");
        if (Textures.findAsset("item/kelp.png") != null) icon[Block.KELP] = Textures.get("item/kelp");
        if (Textures.findAsset("item/seagrass.png") != null) icon[Block.SEAGRASS] = Textures.get("item/seagrass");
        icon[Block.GRINDSTONE] = Textures.get("item/grindstone");
        icon[Block.STONECUTTER] = Textures.get("item/stonecutter");
        icon[Block.LECTERN] = Textures.get("item/lectern");
        icon[Block.COMPOSTER] = Textures.get("item/composter");
        icon[Block.RED_BED] = Textures.get("item/red_bed");
        for (int c = 0; c < 16; c++) {
            int cpId = Block.CARPET_BY_COLOR[c];
            if (cpId > 0) icon[cpId] = Block.tex[cpId][1];
            int cdId = Block.CANDLE_BY_COLOR[c];
            if (cdId > 0) icon[cdId] = Textures.get("item/" + Block.COLOR_KEYS[c] + "_candle");
        }
        icon[Block.CANDLE] = Textures.get("item/candle");
        icon[Block.SEA_PICKLE] = Textures.get("item/sea_pickle");
        icon[Block.CAULDRON] = Textures.get("item/cauldron");
        icon[Block.HOPPER] = Textures.get("item/hopper");
        icon[Block.CHAIN] = Textures.get("item/chain");
        icon[Block.BARRIER] = Textures.get("item/barrier");
        icon[Block.SOUL_TORCH] = Textures.get("block/soul_torch");
        maxStack[Block.OAK_SIGN] = 16;
        for(int id=Variants.WOOD;id<Block.COUNT;id++){
            if(!Block.exists[id])continue;
            if(Block.isSign(id) || Variants.banner(id))maxStack[id]=16;
            if(Block.isSign(id) || Block.isDoor(id) || id==Variants.POT)
                icon[id]=Textures.get("item/"+key[id].replace("waxed_",""));
        }
        maxStack[Block.CAKE] = 1;
        maxStack[Block.RED_BED] = 1;
        for (int bId : Block.BED_BY_COLOR) if (bId > 0) maxStack[bId] = 1;
        maxStack[Block.SHULKER_BOX] = 1;
        for (int sId : Block.SHULKER_BY_COLOR) if (sId > 0) maxStack[sId] = 1;
        inFoodTab[Block.CAKE] = true;
        exists[Block.WATER] = exists[Block.LAVA] = exists[Block.LIT_FURNACE] = exists[Block.LIT_BLAST_FURNACE] = exists[Block.LIT_SMOKER] = exists[Block.NETHER_PORTAL] = exists[Block.FIRE] = exists[Block.SOUL_FIRE] = exists[Block.END_PORTAL] = exists[Block.END_GATEWAY] = false;
        exists[Block.WHEAT_CROP] = exists[Block.CARROT_CROP] = exists[Block.POTATO_CROP] = exists[Block.BEETROOT_CROP] = exists[Block.NETHER_WART_CROP] = false;
        exists[Block.BAMBOO_BLK] = exists[Block.RED_MUSHROOM_BLK] = exists[Block.BROWN_MUSHROOM_BLK] = exists[Block.TURTLE_EGG_BLK] = exists[Block.SNIFFER_EGG_BLK] = exists[Block.HEAVY_CORE_BLK] = false;
        exists[Block.MOB_HEAD] = false;
        exists[Block.WARPED_FUNGUS] = false;
        exists[Block.REDSTONE_WIRE] = exists[Block.REDSTONE_TORCH_OFF] = exists[Block.REPEATER_ON] = exists[Block.LIT_REDSTONE_LAMP] = false;
        exists[Block.PISTON_HEAD] = exists[Block.COMPARATOR_ON] = exists[Block.OBSERVER_ON] = false;
        exists[Block.SEAGRASS] = exists[Block.KELP] = false;
        exists[Block.TRIPWIRE] = false;
        def(STICK, "Палка", "stick", 64);
        def(COAL, "Уголь", "coal", 64);
        def(IRON_INGOT, "Железный слиток", "iron_ingot", 64);
        def(GOLD_INGOT, "Золотой слиток", "gold_ingot", 64);
        def(DIAMOND, "Алмаз", "diamond", 64);
        def(REDSTONE, "Редстоун", "redstone", 64);
        def(LAPIS, "Лазурит", "lapis_lazuli", 64);
        def(FLINT, "Кремень", "flint", 64);
        def(APPLE, "Яблоко", "apple", 64); food(APPLE, 4, 2.4f);
        def(PORKCHOP, "Сырая свинина", "porkchop", 64); food(PORKCHOP, 3, 1.8f);
        def(COOKED_PORKCHOP, "Жареная свинина", "cooked_porkchop", 64); food(COOKED_PORKCHOP, 8, 12.8f);
        def(BEEF, "Сырая говядина", "beef", 64); food(BEEF, 3, 1.8f);
        def(COOKED_BEEF, "Стейк", "cooked_beef", 64); food(COOKED_BEEF, 8, 12.8f);
        def(CHICKEN, "Сырая курица", "chicken", 64); food(CHICKEN, 2, 1.2f);
        def(COOKED_CHICKEN, "Жареная курица", "cooked_chicken", 64); food(COOKED_CHICKEN, 6, 7.2f);
        def(ROTTEN_FLESH, "Гнилая плоть", "rotten_flesh", 64); food(ROTTEN_FLESH, 4, 0.8f);
        def(LEATHER, "Кожа", "leather", 64);
        def(FEATHER, "Перо", "feather", 64);
        def(BONE, "Кость", "bone", 64);
        def(STRING, "Нить", "string", 64);
        def(GUNPOWDER, "Порох", "gunpowder", 64);
        def(ARROW, "Стрела", "arrow", 64);
        def(BRICK, "Кирпич", "brick", 64);
        def(CLAY_BALL, "Комок глины", "clay_ball", 64);
        def(PAPER, "Бумага", "paper", 64);
        def(BOOK, "Книга", "book", 64);
        def(GLOWSTONE_DUST, "Светопыль", "glowstone_dust", 64);
        def(BUCKET, "Ведро", "bucket", 16);
        def(WATER_BUCKET, "Ведро воды", "water_bucket", 1);
        def(LAVA_BUCKET, "Ведро лавы", "lava_bucket", 1);
        def(BOW, "Лук", "bow", 1); maxDamage[BOW] = 384;
        def(FLINT_AND_STEEL, "Огниво", "flint_and_steel", 1); maxDamage[FLINT_AND_STEEL] = 64;
        def(QUARTZ, "Незер-кварц", "quartz", 64);
        def(GOLDEN_APPLE, "Золотое яблоко", "golden_apple", 64); foodEx(GOLDEN_APPLE, 4, 9.6f, 32, true, false, 0);
        def(COMPASS, "Компас", "compass_00", 64); key[COMPASS] = "compass";
        def(BOWL, "Миска", "bowl", 64);
        def(GLASS_BOTTLE, "Пузырёк", "glass_bottle", 64);

        // Full Minecraft 1.21.1 Food & Drink catalog (all 42 foods/drinks!)
        def(MUTTON, "Сырая баранина", "mutton", 64); food(MUTTON, 2, 1.2f);
        def(COOKED_MUTTON, "Жареная баранина", "cooked_mutton", 64); food(COOKED_MUTTON, 6, 9.6f);
        def(RABBIT, "Сырая крольчатина", "rabbit", 64); food(RABBIT, 3, 1.8f);
        def(COOKED_RABBIT, "Жареная крольчатина", "cooked_rabbit", 64); food(COOKED_RABBIT, 5, 6.0f);
        def(COD, "Сырая треска", "cod", 64); food(COD, 2, 0.4f);
        def(COOKED_COD, "Жареная треска", "cooked_cod", 64); food(COOKED_COD, 5, 6.0f);
        def(SALMON, "Сырой лосось", "salmon", 64); food(SALMON, 2, 0.4f);
        def(COOKED_SALMON, "Жареный лосось", "cooked_salmon", 64); food(COOKED_SALMON, 6, 9.6f);
        def(TROPICAL_FISH, "Тропическая рыба", "tropical_fish", 64); food(TROPICAL_FISH, 1, 0.2f);
        def(PUFFERFISH, "Иглобрюх", "pufferfish", 64); food(PUFFERFISH, 1, 0.2f);
        def(MELON_SLICE, "Ломтик арбуза", "melon_slice", 64); food(MELON_SLICE, 2, 1.2f);
        def(CARROT, "Морковь", "carrot", 64); food(CARROT, 3, 3.6f);
        def(POTATO, "Картофель", "potato", 64); food(POTATO, 1, 0.6f);
        def(BAKED_POTATO, "Печёный картофель", "baked_potato", 64); food(BAKED_POTATO, 5, 6.0f);
        def(POISONOUS_POTATO, "Ядовитый картофель", "poisonous_potato", 64); food(POISONOUS_POTATO, 2, 1.2f);
        def(BEETROOT, "Свёкла", "beetroot", 64); food(BEETROOT, 1, 1.2f);
        def(SWEET_BERRIES, "Сладкие ягоды", "sweet_berries", 64); food(SWEET_BERRIES, 2, 0.4f);
        def(GLOW_BERRIES, "Светящиеся ягоды", "glow_berries", 64); food(GLOW_BERRIES, 2, 0.4f);
        def(DRIED_KELP, "Сушёная ламинария", "dried_kelp", 64); foodEx(DRIED_KELP, 1, 0.6f, 16, false, false, 0);
        def(CHORUS_FRUIT, "Плод хоруса", "chorus_fruit", 64); foodEx(CHORUS_FRUIT, 4, 2.4f, 32, true, false, 0);
        def(BREAD, "Хлеб", "bread", 64); food(BREAD, 5, 6.0f);
        def(COOKIE, "Печенье", "cookie", 64); food(COOKIE, 2, 0.4f);
        def(PUMPKIN_PIE, "Тыквенный пирог", "pumpkin_pie", 64); food(PUMPKIN_PIE, 8, 4.8f);
        def(MUSHROOM_STEW, "Тушёные грибы", "mushroom_stew", 1); foodEx(MUSHROOM_STEW, 6, 7.2f, 32, false, false, BOWL);
        def(BEETROOT_SOUP, "Свекольный суп", "beetroot_soup", 1); foodEx(BEETROOT_SOUP, 6, 7.2f, 32, false, false, BOWL);
        def(RABBIT_STEW, "Тушёный кролик", "rabbit_stew", 1); foodEx(RABBIT_STEW, 10, 12.0f, 32, false, false, BOWL);
        def(SUSPICIOUS_STEW, "Подозрительный суп", "suspicious_stew", 1); foodEx(SUSPICIOUS_STEW, 6, 7.2f, 32, true, false, BOWL);
        def(HONEY_BOTTLE, "Бутылочка мёда", "honey_bottle", 16); foodEx(HONEY_BOTTLE, 6, 1.2f, 40, true, true, GLASS_BOTTLE);
        def(MILK_BUCKET, "Ведро молока", "milk_bucket", 1); foodEx(MILK_BUCKET, 0, 0f, 32, true, true, BUCKET);
        def(GOLDEN_CARROT, "Золотая морковь", "golden_carrot", 64); food(GOLDEN_CARROT, 6, 14.4f);
        def(ENCHANTED_GOLDEN_APPLE, "Зачарованное золотое яблоко", "golden_apple", 64);
        key[ENCHANTED_GOLDEN_APPLE] = "enchanted_golden_apple";
        foodEx(ENCHANTED_GOLDEN_APPLE, 4, 9.6f, 32, true, false, 0);
        def(SPIDER_EYE, "Паучий глаз", "spider_eye", 64); food(SPIDER_EYE, 2, 3.2f);

        // Trading, Village & Curing Items
        def(EMERALD, "Изумруд", "emerald", 64);
        def(WHEAT, "Пшеница", "wheat", 64);
        def(ENDER_PEARL, "Жемчуг Края", "ender_pearl", 16);
        def(EXPERIENCE_BOTTLE, "Пузырёк опыта", "experience_bottle", 64);
        def(NAME_TAG, "Бирка", "name_tag", 64);
        def(ENCHANTED_BOOK, "Зачарованная книга", "enchanted_book", 1);
        def(CROSSBOW, "Арбалет", "crossbow_standby", 1); key[CROSSBOW] = "crossbow"; maxDamage[CROSSBOW] = 465;
        for (int i = 0; i < 3; i++) {
            bowPullIcon[i] = Textures.get("item/bow_pulling_" + i);
            crossbowPullIcon[i] = Textures.get("item/crossbow_pulling_" + i);
        }
        crossbowArrowIcon = Textures.get("item/crossbow_arrow");
        crossbowFireworkIcon = Textures.get("item/crossbow_firework");
        def(SPLASH_POTION_WEAKNESS, "Взр. зелье слабости", "splash_potion_weakness", 1);

        // Composter & Brewing items
        def(BONE_MEAL, "Костная мука", "bone_meal", 64);
        def(BLAZE_POWDER, "Огненный порошок", "blaze_powder", 64);
        def(NETHER_WART, "Незерский нарост", "nether_wart", 64);
        def(SUGAR, "Сахар", "sugar", 64);
        def(MAGMA_CREAM, "Сгусток магмы", "magma_cream", 64);
        def(GHAST_TEAR, "Слеза гаста", "ghast_tear", 64);
        def(GLISTERING_MELON, "Сверкающий ломтик арбуза", "glistering_melon_slice", 64); key[GLISTERING_MELON] = "glistering_melon_slice";
        def(FERMENTED_SPIDER_EYE, "Маринованный паучий глаз", "fermented_spider_eye", 64);
        def(WATER_BOTTLE, "Бутылочка воды", "water_bottle", 1); foodEx(WATER_BOTTLE, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(AWKWARD_POTION, "Неловкое зелье", "awkward_potion", 1); foodEx(AWKWARD_POTION, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_HEALING, "Зелье лечения", "potion_healing", 1); foodEx(POTION_HEALING, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_SWIFTNESS, "Зелье скорости", "potion_swiftness", 1); foodEx(POTION_SWIFTNESS, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_STRENGTH, "Зелье силы", "potion_strength", 1); foodEx(POTION_STRENGTH, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_REGEN, "Зелье регена", "potion_regen", 1); foodEx(POTION_REGEN, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_FIRE_RES, "Зелье огнестойк.", "potion_fire_res", 1); foodEx(POTION_FIRE_RES, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_NIGHT_VISION, "Зелье ночн. зрен.", "potion_night_vision", 1); foodEx(POTION_NIGHT_VISION, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_POISON, "Зелье яда", "potion_poison", 1); foodEx(POTION_POISON, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_WEAKNESS, "Зелье слабости", "potion_weakness", 1); foodEx(POTION_WEAKNESS, 0, 0f, 32, true, true, GLASS_BOTTLE);

        // 1.21.1 Raw Ores, Copper, Gold Nugget & Netherite
        def(RAW_COPPER, "Рудная медь", "raw_copper", 64);
        def(RAW_IRON, "Рудное железо", "raw_iron", 64);
        def(RAW_GOLD, "Рудное золото", "raw_gold", 64);
        def(COPPER_INGOT, "Медный слиток", "copper_ingot", 64);
        def(GOLD_NUGGET, "Кусочек золота", "gold_nugget", 64);
        def(NETHERITE_SCRAP, "Незеритовый лом", "netherite_scrap", 64);
        def(NETHERITE_INGOT, "Незеритовый слиток", "netherite_ingot", 64);

        // Tools
        String[] mats = {"wooden", "stone", "iron", "golden", "diamond"};
        String[] types = {"pickaxe", "axe", "shovel", "sword"};
        String[] tn = {"ая кирка", "ый топор", "ая лопата", "ый меч"};
        String[] tnGold = {"ая кирка", "ой топор", "ая лопата", "ой меч"};
        for (int m = 0; m < 5; m++) {
            for (int t = 0; t < 4; t++) {
                int id = tool(m, t);
                def(id, MAT_NAMES[m] + (m == 3 ? tnGold[t] : tn[t]), mats[m] + "_" + types[t], 1);
                maxDamage[id] = MAT_DUR[m];
            }
        }

        // Armor
        String[] aMats = {"leather", "chainmail", "iron", "golden", "diamond"};
        String[] aSlots = {"helmet", "chestplate", "leggings", "boots"};
        String[][] aNames = {
                {"Кожаный шлем", "Кожаная куртка", "Кожаные штаны", "Кожаные ботинки"},
                {"Кольчужный шлем", "Кольчужный нагрудник", "Кольчужные поножи", "Кольчужные ботинки"},
                {"Железный шлем", "Железный нагрудник", "Железные поножи", "Железные ботинки"},
                {"Золотой шлем", "Золотой нагрудник", "Золотые поножи", "Золотые ботинки"},
                {"Алмазный шлем", "Алмазный нагрудник", "Алмазные поножи", "Алмазные ботинки"}
        };
        for (int m = 0; m < 5; m++) {
            for (int s = 0; s < 4; s++) {
                int id = armor(m, s);
                def(id, aNames[m][s], aMats[m] + "_" + aSlots[s], 1);
                maxDamage[id] = ARMOR_DUR[m][s];
            }
        }

        // All 19 Minecraft 1.21.1 Music Discs
        for (int i = 0; i < DISC_KEYS.length; i++) {
            def(DISC_BASE + i, "Пластинка (" + DISC_TITLES[i] + ")", "music_disc_" + DISC_KEYS[i], 1);
        }

        // 1.21.1 Mob Drops, Utility Gear, Spawn Buckets, Heads & Projectiles
        def(SHEARS, "Ножницы", "shears", 1); maxDamage[SHEARS] = 238;
        def(SHIELD, "Щит", "shield", 1); maxDamage[SHIELD] = 336;
        def(FISHING_ROD, "Удочка", "fishing_rod", 1); maxDamage[FISHING_ROD] = 64;
        def(SADDLE, "Седло", "saddle", 1);
        def(LEAD, "Поводок", "lead", 64);
        def(TOTEM_OF_UNDYING, "Тотем бессмертия", "totem_of_undying", 1);
        def(TRIDENT, "Трезубец", "trident", 1); maxDamage[TRIDENT] = 250;
        def(WIND_CHARGE, "Заряд ветра", "wind_charge", 64);
        def(BREEZE_ROD, "Стержень вихря", "breeze_rod", 64);
        def(BLAZE_ROD, "Огненный стержень", "blaze_rod", 64);
        def(SLIME_BALL, "Сгусток слизи", "slime_ball", 64);
        def(PRISMARINE_SHARD, "Осколок призмарина", "prismarine_shard", 64);
        def(PRISMARINE_CRYSTALS, "Кристалл призмарина", "prismarine_crystals", 64);
        def(SHULKER_SHELL, "Панцирь шалкера", "shulker_shell", 64);
        def(PHANTOM_MEMBRANE, "Мембрана фантома", "phantom_membrane", 64);
        def(NETHER_STAR, "Звезда Незера", "nether_star", 64);
        def(OMINOUS_BOTTLE, "Зловещая бутылочка", "ominous_bottle", 64); foodEx(OMINOUS_BOTTLE, 0, 0f, 32, true, true, GLASS_BOTTLE); inFoodTab[OMINOUS_BOTTLE] = false;
        def(DRAGON_BREATH, "Дыхание дракона", "dragon_breath", 64);
        def(NAUTILUS_SHELL, "Раковина наутилуса", "nautilus_shell", 64);
        def(SNOWBALL, "Снежок", "snowball", 16);
        def(EGG, "Яйцо", "egg", 16);
        def(RABBIT_FOOT, "Кроличья лапка", "rabbit_foot", 64);
        def(RABBIT_HIDE, "Кроличья шкурка", "rabbit_hide", 64);
        def(INK_SAC, "Чернильный мешок", "ink_sac", 64);
        def(GLOW_INK_SAC, "Светящийся чернильный мешок", "glow_ink_sac", 64);
        def(TURTLE_SCUTE, "Щиток черепахи", "turtle_scute", 64);
        def(ARMADILLO_SCUTE, "Щиток броненосца", "armadillo_scute", 64);
        def(WOLF_ARMOR, "Волчья броня", "wolf_armor", 1); maxDamage[WOLF_ARMOR] = 64;
        def(TURTLE_HELMET, "Черепаший панцирь", "turtle_helmet", 1); maxDamage[TURTLE_HELMET] = 275;
        def(BRUSH, "Кисточка", "brush", 1); maxDamage[BRUSH] = 64;
        def(GOAT_HORN, "Козий рог", "goat_horn", 1);
        def(HONEYCOMB, "Пчелиные соты", "honeycomb", 64);
        def(BAMBOO, "Бамбук", "bamboo", 64);
        def(SEAGRASS, "Морская трава", "seagrass", 64);
        def(KELP, "Ламинария", "kelp", 64);
        def(WHEAT_SEEDS, "Семена пшеницы", "wheat_seeds", 64);
        def(TORCHFLOWER_SEEDS, "Семена факельника", "torchflower_seeds", 64);
        def(PITCHER_POD, "Стручок кувшинницы", "pitcher_pod", 64);
        def(SNIFFER_EGG, "Яйцо нюхача", "sniffer_egg", 64);
        def(TURTLE_EGG, "Черепашье яйцо", "turtle_egg", 64);
        def(CARROT_ON_A_STICK, "Удочка с морковкой", "carrot_on_a_stick", 1); maxDamage[CARROT_ON_A_STICK] = 25;
        def(WARPED_FUNGUS_ON_A_STICK, "Удочка с искажённым грибом", "warped_fungus_on_a_stick", 1); maxDamage[WARPED_FUNGUS_ON_A_STICK] = 100;
        def(AMETHYST_SHARD, "Осколок аметиста", "amethyst_shard", 64);
        def(ENDER_EYE, "Око Эндера", "ender_eye", 64);
        def(FIRE_CHARGE, "Огненный заряд", "fire_charge", 64);
        def(IRON_HORSE_ARMOR, "Железная конская броня", "iron_horse_armor", 1);
        def(GOLDEN_HORSE_ARMOR, "Золотая конская броня", "golden_horse_armor", 1);
        def(DIAMOND_HORSE_ARMOR, "Алмазная конская броня", "diamond_horse_armor", 1);
        def(LEATHER_HORSE_ARMOR, "Кожаная конская броня", "leather_horse_armor", 1);
        def(COD_BUCKET, "Ведро с треской", "cod_bucket", 1);
        def(SALMON_BUCKET, "Ведро с лососем", "salmon_bucket", 1);
        def(TROPICAL_FISH_BUCKET, "Ведро с тропической рыбой", "tropical_fish_bucket", 1);
        def(PUFFERFISH_BUCKET, "Ведро с иглобрюхом", "pufferfish_bucket", 1);
        def(AXOLOTL_BUCKET, "Ведро с аксолотлем", "axolotl_bucket", 1);
        def(TADPOLE_BUCKET, "Ведро с головастиком", "tadpole_bucket", 1);
        def(WITHER_SKELETON_SKULL, "Череп визер-скелета", "wither_skeleton_skull", 64);
        def(CREEPER_HEAD, "Голова крипера", "creeper_head", 64);
        def(ZOMBIE_HEAD, "Голова зомби", "zombie_head", 64);
        def(SKELETON_SKULL, "Череп скелета", "skeleton_skull", 64);
        def(PIGLIN_HEAD, "Голова пиглина", "piglin_head", 64);
        def(END_CRYSTAL, "Кристалл Энда", "end_crystal", 64);
        def(RED_MUSHROOM, "Красный гриб", "red_mushroom", 64);
        def(BROWN_MUSHROOM, "Коричневый гриб", "brown_mushroom", 64);
        def(WARPED_FUNGUS, "Искажённый гриб", "warped_fungus", 64);
        def(MACE, "Булава", "mace", 1); maxDamage[MACE] = 500;
        def(NETHERITE_PICKAXE, "Незеритовая кирка", "netherite_pickaxe", 1); maxDamage[NETHERITE_PICKAXE] = 2031;
        def(NETHERITE_AXE, "Незеритовый топор", "netherite_axe", 1); maxDamage[NETHERITE_AXE] = 2031;
        def(NETHERITE_SHOVEL, "Незеритовая лопата", "netherite_shovel", 1); maxDamage[NETHERITE_SHOVEL] = 2031;
        def(NETHERITE_SWORD, "Незеритовый меч", "netherite_sword", 1); maxDamage[NETHERITE_SWORD] = 2031;
        def(NETHERITE_HELMET, "Незеритовый шлем", "netherite_helmet", 1); maxDamage[NETHERITE_HELMET] = 407;
        def(NETHERITE_CHESTPLATE, "Незеритовый нагрудник", "netherite_chestplate", 1); maxDamage[NETHERITE_CHESTPLATE] = 592;
        def(NETHERITE_LEGGINGS, "Незеритовые поножи", "netherite_leggings", 1); maxDamage[NETHERITE_LEGGINGS] = 555;
        def(NETHERITE_BOOTS, "Незеритовые ботинки", "netherite_boots", 1); maxDamage[NETHERITE_BOOTS] = 481;

        // Remaining 12 Drinkable Potions & 20 Splash Potions (all 20 MC 1.21.1 effects!)
        def(POTION_LEAPING, "Зелье прыжка", "potion_leaping", 1); foodEx(POTION_LEAPING, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_SLOWNESS, "Зелье замедл.", "potion_slowness", 1); foodEx(POTION_SLOWNESS, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_TURTLE_MASTER, "Зелье черепахи", "potion_turtle_master", 1); foodEx(POTION_TURTLE_MASTER, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_WATER_BREATHING, "Зелье подв. дых.", "potion_water_breathing", 1); foodEx(POTION_WATER_BREATHING, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_INVISIBILITY, "Зелье невидим.", "potion_invisibility", 1); foodEx(POTION_INVISIBILITY, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_HARMING, "Зелье вреда", "potion_harming", 1); foodEx(POTION_HARMING, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_SLOW_FALLING, "Зелье плав. пад.", "potion_slow_falling", 1); foodEx(POTION_SLOW_FALLING, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_LUCK, "Зелье удачи", "potion_luck", 1); foodEx(POTION_LUCK, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_WIND_CHARGED, "Зелье ветра", "potion_wind_charged", 1); foodEx(POTION_WIND_CHARGED, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_WEAVING, "Зелье паутины", "potion_weaving", 1); foodEx(POTION_WEAVING, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_OOZING, "Зелье слизи", "potion_oozing", 1); foodEx(POTION_OOZING, 0, 0f, 32, true, true, GLASS_BOTTLE);
        def(POTION_INFESTED, "Зелье заражен.", "potion_infested", 1); foodEx(POTION_INFESTED, 0, 0f, 32, true, true, GLASS_BOTTLE);

        def(SPLASH_POTION_HEALING, "Взр. зелье лечения", "splash_potion_healing", 1);
        def(SPLASH_POTION_SWIFTNESS, "Взр. зелье скорости", "splash_potion_swiftness", 1);
        def(SPLASH_POTION_STRENGTH, "Взр. зелье силы", "splash_potion_strength", 1);
        def(SPLASH_POTION_REGEN, "Взр. зелье регена", "splash_potion_regen", 1);
        def(SPLASH_POTION_FIRE_RES, "Взр. огнестойк.", "splash_potion_fire_res", 1);
        def(SPLASH_POTION_NIGHT_VISION, "Взр. ночн. зрение", "splash_potion_night_vision", 1);
        def(SPLASH_POTION_POISON, "Взр. зелье яда", "splash_potion_poison", 1);
        def(SPLASH_POTION_LEAPING, "Взр. зелье прыжка", "splash_potion_leaping", 1);
        def(SPLASH_POTION_SLOWNESS, "Взр. замедление", "splash_potion_slowness", 1);
        def(SPLASH_POTION_TURTLE_MASTER, "Взр. череп. мощь", "splash_potion_turtle_master", 1);
        def(SPLASH_POTION_WATER_BREATHING, "Взр. подв. дых.", "splash_potion_water_breathing", 1);
        def(SPLASH_POTION_INVISIBILITY, "Взр. невидимость", "splash_potion_invisibility", 1);
        def(SPLASH_POTION_HARMING, "Взр. зелье вреда", "splash_potion_harming", 1);
        def(SPLASH_POTION_SLOW_FALLING, "Взр. плав. паден.", "splash_potion_slow_falling", 1);
        def(SPLASH_POTION_LUCK, "Взр. зелье удачи", "splash_potion_luck", 1);
        def(SPLASH_POTION_WIND_CHARGED, "Взр. зелье ветра", "splash_potion_wind_charged", 1);
        def(SPLASH_POTION_WEAVING, "Взр. зелье паутины", "splash_potion_weaving", 1);
        def(SPLASH_POTION_OOZING, "Взр. зелье слизи", "splash_potion_oozing", 1);
        def(SPLASH_POTION_INFESTED, "Взр. заражение", "splash_potion_infested", 1);
        def(SPLASH_WATER_BOTTLE, "Взр. бутылка воды", "splash_water_bottle", 1);

        // Hoes (6 mat tiers)
        def(WOODEN_HOE, "Деревянная мотыга", "wooden_hoe", 1); maxDamage[WOODEN_HOE] = 59;
        def(STONE_HOE, "Каменная мотыга", "stone_hoe", 1); maxDamage[STONE_HOE] = 131;
        def(IRON_HOE, "Железная мотыга", "iron_hoe", 1); maxDamage[IRON_HOE] = 250;
        def(GOLDEN_HOE, "Золотая мотыга", "golden_hoe", 1); maxDamage[GOLDEN_HOE] = 32;
        def(DIAMOND_HOE, "Алмазная мотыга", "diamond_hoe", 1); maxDamage[DIAMOND_HOE] = 1561;
        def(NETHERITE_HOE, "Незеритовая мотыга", "netherite_hoe", 1); maxDamage[NETHERITE_HOE] = 2031;

        // 16 Dyes
        def(WHITE_DYE, "Белый краситель", "white_dye", 64);
        def(ORANGE_DYE, "Оранжевый краситель", "orange_dye", 64);
        def(MAGENTA_DYE, "Пурпурный краситель", "magenta_dye", 64);
        def(LIGHT_BLUE_DYE, "Голубой краситель", "light_blue_dye", 64);
        def(YELLOW_DYE, "Жёлтый краситель", "yellow_dye", 64);
        def(LIME_DYE, "Лаймовый краситель", "lime_dye", 64);
        def(PINK_DYE, "Розовый краситель", "pink_dye", 64);
        def(GRAY_DYE, "Серый краситель", "gray_dye", 64);
        def(LIGHT_GRAY_DYE, "Светло-серый краситель", "light_gray_dye", 64);
        def(CYAN_DYE, "Бирюзовый краситель", "cyan_dye", 64);
        def(PURPLE_DYE, "Фиолетовый краситель", "purple_dye", 64);
        def(BLUE_DYE, "Синий краситель", "blue_dye", 64);
        def(BROWN_DYE, "Коричневый краситель", "brown_dye", 64);
        def(GREEN_DYE, "Зелёный краситель", "green_dye", 64);
        def(RED_DYE, "Красный краситель", "red_dye", 64);
        def(BLACK_DYE, "Чёрный краситель", "black_dye", 64);

        // Exploration, Movement, Seeds, Transport & 1.21.1 Items
        def(SPYGLASS, "Подзорная труба", "spyglass", 1);
        def(ELYTRA, "Элитры", "elytra", 1); maxDamage[ELYTRA] = 432;
        def(FIREWORK_ROCKET, "Фейерверк", "firework_rocket", 64);
        def(FIREWORK_STAR, "Пиротехническая звезда", "firework_star", 64);
        def(SPECTRAL_ARROW, "Спектральная стрела", "spectral_arrow", 64);
        def(CLOCK, "Часы", "clock_00", 64); key[CLOCK] = "clock";
        def(RECOVERY_COMPASS, "Компас восстановления", "recovery_compass_00", 64); key[RECOVERY_COMPASS] = "recovery_compass";
        def(ECHO_SHARD, "Осколок эха", "echo_shard", 64);
        def(HEART_OF_THE_SEA, "Сердце моря", "heart_of_the_sea", 64);
        def(IRON_NUGGET, "Кусочек железа", "iron_nugget", 64);
        def(CHARCOAL, "Древесный уголь", "charcoal", 64);
        def(NETHER_BRICK, "Незерский кирпич", "nether_brick", 64);
        def(POPPED_CHORUS_FRUIT, "Прожаренный плод хоруса", "popped_chorus_fruit", 64);
        def(POWDER_SNOW_BUCKET, "Ведро с рыхлым снегом", "powder_snow_bucket", 1);
        def(PUMPKIN_SEEDS, "Семена тыквы", "pumpkin_seeds", 64);
        def(MELON_SEEDS, "Семена арбуза", "melon_seeds", 64);
        def(BEETROOT_SEEDS, "Семена свёклы", "beetroot_seeds", 64);
        def(COCOA_BEANS, "Какао-бобы", "cocoa_beans", 64);
        def(WRITABLE_BOOK, "Книга с пером", "writable_book", 1);
        def(WRITTEN_BOOK, "Подписанная книга", "written_book", 16);
        def(OAK_BOAT, "Дубовая лодка", "oak_boat", 1);
        def(SPRUCE_BOAT, "Еловая лодка", "spruce_boat", 1);
        def(BIRCH_BOAT, "Берёзовая лодка", "birch_boat", 1);
        def(JUNGLE_BOAT, "Лодка из тропического дерева", "jungle_boat", 1);
        def(ACACIA_BOAT, "Акациевая лодка", "acacia_boat", 1);
        def(OAK_CHEST_BOAT, "Дубовая лодка с сундуком", "oak_chest_boat", 1);
        def(MINECART, "Вагонетка", "minecart", 1);
        def(CHEST_MINECART, "Грузовая вагонетка", "chest_minecart", 1);
        def(FURNACE_MINECART, "Самоходная вагонетка", "furnace_minecart", 1);
        def(TNT_MINECART, "Вагонетка с динамитом", "tnt_minecart", 1);
        def(HOPPER_MINECART, "Загрузочная вагонетка", "hopper_minecart", 1);
        def(ARMOR_STAND, "Стойка для брони", "armor_stand", 16);
        def(PAINTING, "Картина", "painting", 64);
        def(ITEM_FRAME, "Рамка", "item_frame", 64);
        def(GLOW_ITEM_FRAME, "Светящаяся рамка", "glow_item_frame", 64);
        def(BUNDLE, "Мешок", "bundle", 1);
        def(TRIAL_KEY, "Ключ испытаний", "trial_key", 64);
        def(OMINOUS_TRIAL_KEY, "Зловещий ключ испытаний", "ominous_trial_key", 64);
        def(HEAVY_CORE, "Тяжёлое ядро", "heavy_core", 64);
        def(NETHERITE_UPGRADE_TEMPLATE, "Незеритовое улучшение", "netherite_upgrade_smithing_template", 64);
        def(DISC_FRAGMENT_5, "Фрагмент пластинки 5", "disc_fragment_5", 64);
        def(DEBUG_STICK, "Палка отладки", "debug_stick", 1);
        fishingRodCastIcon = Textures.get("item/fishing_rod_cast");

        // Extended non-block items (1200..1232)
        def(DRAGON_HEAD, "Голова дракона", "dragon_head", 64);
        def(PLAYER_HEAD, "Голова игрока", "player_head", 64);
        def(TIPPED_ARROW, "Обработанная стрела", "tipped_arrow", 64);
        def(LINGERING_POTION, "Туманное зелье", "lingering_potion", 1);
        def(EMPTY_MAP, "Пустая карта", "map", 64);
        def(FILLED_MAP, "Карта", "filled_map", 64);
        def(DARK_OAK_BOAT, "Лодка из тёмного дуба", "dark_oak_boat", 1);
        def(MANGROVE_BOAT, "Мангровая лодка", "mangrove_boat", 1);
        def(CHERRY_BOAT, "Вишнёвая лодка", "cherry_boat", 1);
        def(BAMBOO_RAFT, "Бамбуковый плот", "bamboo_raft", 1);
        for(int j=0;j<Variants.BOATS.length;j++){
            int bid=Variants.BOATS[j];
            def(Variants.CHEST_BOAT+j,name[bid]+" с сундуком",key[bid].replace("_boat","_chest_boat").replace("_raft","_chest_raft"),1);
        }
        def(COMMAND_BLOCK_MINECART, "Вагонетка с командным блоком", "command_block_minecart", 1);
        def(COAST_TRIM, "Отделка: Берег", "coast_armor_trim_smithing_template", 64);
        def(DUNE_TRIM, "Отделка: Дюна", "dune_armor_trim_smithing_template", 64);
        def(EYE_TRIM, "Отделка: Око", "eye_armor_trim_smithing_template", 64);
        def(RIB_TRIM, "Отделка: Ребро", "rib_armor_trim_smithing_template", 64);
        def(SENTRY_TRIM, "Отделка: Страж", "sentry_armor_trim_smithing_template", 64);
        def(SILENCE_TRIM, "Отделка: Тишина", "silence_armor_trim_smithing_template", 64);
        def(SNOUT_TRIM, "Отделка: Рыло", "snout_armor_trim_smithing_template", 64);
        def(SPIRE_TRIM, "Отделка: Шпиль", "spire_armor_trim_smithing_template", 64);
        def(TIDE_TRIM, "Отделка: Прилив", "tide_armor_trim_smithing_template", 64);
        def(VEX_TRIM, "Отделка: Вредина", "vex_armor_trim_smithing_template", 64);
        def(WARD_TRIM, "Отделка: Хранитель", "ward_armor_trim_smithing_template", 64);
        def(WILD_TRIM, "Отделка: Дебри", "wild_armor_trim_smithing_template", 64);
        def(FLOW_TRIM, "Отделка: Поток", "flow_armor_trim_smithing_template", 64);
        String[] extraTrims={"host","raiser","shaper","wayfinder"};
        String[] trimNames={"Хозяин","Вождь","Скульптор","Навигатор"};
        String[] patterns={"creeper","flower","mojang","skull"};
        String[] patternNames={"Крипер","Цветок","Нечто","Череп"};
        for(int i=0;i<4;i++){
            def(Variants.EXTRA_TRIM+i,"Отделка: "+trimNames[i],extraTrims[i]+"_armor_trim_smithing_template",64);
            def(Variants.PATTERN+i,"Узор флага: "+patternNames[i],patterns[i]+"_banner_pattern",1);
        }
        icon[Variants.PITCHER]=Textures.get("item/pitcher_plant");
        def(BOLT_TRIM, "Отделка: Болт", "bolt_armor_trim_smithing_template", 64);
        def(ANGLER_SHERD, "Черепок: Рыболов", "angler_pottery_sherd", 64);
        def(ARCHER_SHERD, "Черепок: Лучник", "archer_pottery_sherd", 64);
        def(SKULL_SHERD, "Черепок: Череп", "skull_pottery_sherd", 64);
        def(HEART_SHERD, "Черепок: Сердце", "heart_pottery_sherd", 64);
        def(PRIZE_SHERD, "Черепок: Приз", "prize_pottery_sherd", 64);
        def(SNORT_SHERD, "Черепок: Нюхач", "snort_pottery_sherd", 64);
        def(FLOW_SHERD, "Черепок: Поток", "flow_pottery_sherd", 64);
        def(GUSTER_SHERD, "Черепок: Вихрь", "guster_pottery_sherd", 64);

        // All 78 Mob Spawn Eggs (0..9 at SPAWN_EGG_BASE, 10..77 at EXT_SPAWN_EGG_BASE)
        for (int i = 0; i < MobRegistry.COUNT; i++) {
            MobRegistry.Spec sp = MobRegistry.get(i);
            int eid = spawnEggFor(i);
            def(eid, "Яйцо призыва: " + sp.nameRu, "spawn_egg_" + sp.key, 64);
        }
    }

    public static int spawnEggFor(int mobType) {
        if (mobType >= 0 && mobType < 10) return SPAWN_EGG_BASE + mobType;
        if (mobType >= 10 && mobType < MobRegistry.COUNT) return EXT_SPAWN_EGG_BASE + (mobType - 10);
        return -1;
    }
    public static boolean isSpawnEgg(int id) {
        return (id >= SPAWN_EGG_BASE && id < SPAWN_EGG_BASE + 10)
                || (id >= EXT_SPAWN_EGG_BASE && id < EXT_SPAWN_EGG_BASE + MobRegistry.COUNT - 10);
    }
    public static int spawnEggMob(int id) {
        if (id >= SPAWN_EGG_BASE && id < SPAWN_EGG_BASE + 10) return id - SPAWN_EGG_BASE;
        if (id >= EXT_SPAWN_EGG_BASE && id < EXT_SPAWN_EGG_BASE + MobRegistry.COUNT - 10) return 10 + (id - EXT_SPAWN_EGG_BASE);
        return -1;
    }

    public static boolean isDisc(int id) { return id >= DISC_BASE && id < DISC_BASE + DISC_KEYS.length; }
    public static int discIndex(int id) { return isDisc(id) ? (id - DISC_BASE) : -1; }
    public static String discFile(int id) { return isDisc(id) ? DISC_KEYS[id - DISC_BASE] : null; }
    public static String discTitle(int id) { return isDisc(id) ? DISC_TITLES[id - DISC_BASE] : ""; }

    public static int tool(int mat, int type) {
        if (type == TT_HOE) return WOODEN_HOE + mat;
        return mat == 5 ? (NETHERITE_PICKAXE + type) : (TOOL_BASE + mat * 4 + type);
    }
    public static boolean isTool(int id) {
        if(id>=ModContent.FIRST && id<MAX)return ModContent.tools[id]!=0;
        return (id >= TOOL_BASE && id < TOOL_BASE + 20)
                || (id >= NETHERITE_PICKAXE && id <= NETHERITE_SWORD)
                || (id >= WOODEN_HOE && id <= NETHERITE_HOE);
    }
    public static int toolType(int id) {
        if(id>=ModContent.FIRST && id<MAX)return ModContent.tools[id]-1;
        if (id >= WOODEN_HOE && id <= NETHERITE_HOE) return TT_HOE;
        if (id >= NETHERITE_PICKAXE && id <= NETHERITE_SWORD) return id - NETHERITE_PICKAXE;
        return (id >= TOOL_BASE && id < TOOL_BASE + 20) ? (id - TOOL_BASE) % 4 : -1;
    }
    public static int toolMat(int id) {
        if(id>=ModContent.FIRST && id<MAX && ModContent.tools[id]!=0)return ModContent.tier[id];
        if (id >= WOODEN_HOE && id <= NETHERITE_HOE) return id - WOODEN_HOE;
        if (id >= NETHERITE_PICKAXE && id <= NETHERITE_SWORD) return 5;
        return (id >= TOOL_BASE && id < TOOL_BASE + 20) ? (id - TOOL_BASE) / 4 : -1;
    }

    public static boolean isHandheldRod(int id) {
        return id == FISHING_ROD || id == CARROT_ON_A_STICK || id == WARPED_FUNGUS_ON_A_STICK;
    }

    public static boolean isHandheld(int id) {
        return isTool(id) || id == MACE || id == STICK || id == BLAZE_ROD || id == BREEZE_ROD
                || id == BONE || id == TRIDENT || id == BRUSH || id == SHEARS || id == ARROW
                || id == SPECTRAL_ARROW || id == TIPPED_ARROW || id == SPYGLASS || id == DEBUG_STICK;
    }

    public static int mobHeadType(int id) {
        switch (id) {
            case WITHER_SKELETON_SKULL: return 0;
            case CREEPER_HEAD: return 1;
            case ZOMBIE_HEAD: return 2;
            case SKELETON_SKULL: return 3;
            case PIGLIN_HEAD: return 4;
            case DRAGON_HEAD: return 5;
            case PLAYER_HEAD: return 6;
            default: return -1;
        }
    }
    public static int mobHeadItem(int type) {
        switch (type) {
            case 0: return WITHER_SKELETON_SKULL;
            case 1: return CREEPER_HEAD;
            case 2: return ZOMBIE_HEAD;
            case 4: return PIGLIN_HEAD;
            case 5: return DRAGON_HEAD;
            case 6: return PLAYER_HEAD;
            default: return SKELETON_SKULL;
        }
    }
    public static boolean isMobHead(int id) { return mobHeadType(id) >= 0; }
    public static boolean isHelmetWearable(int id) { return isMobHead(id) || id == Block.CARVED_PUMPKIN; }

    public static int armor(int mat, int slot) { return mat == 5 ? (NETHERITE_HELMET + slot) : (ARMOR_BASE + mat * 4 + slot); }
    public static boolean isArmor(int id) {
        if(id>=ModContent.FIRST && id<MAX)return ModContent.armor[id]!=0;
        return (id >= ARMOR_BASE && id < ARMOR_BASE + 20)
                || (id >= NETHERITE_HELMET && id <= NETHERITE_BOOTS)
                || id == TURTLE_HELMET || id == ELYTRA || isHelmetWearable(id);
    }
    public static int armorMat(int id) {
        if(id>=ModContent.FIRST && id<MAX && ModContent.armor[id]!=0)return ModContent.tier[id];
        if (id >= NETHERITE_HELMET && id <= NETHERITE_BOOTS) return 5;
        return (id >= ARMOR_BASE && id < ARMOR_BASE + 20) ? (id - ARMOR_BASE) / 4 : -1;
    }
    public static int armorSlot(int id) {
        if(id>=ModContent.FIRST && id<MAX)return ModContent.armor[id]-1;
        if (id == TURTLE_HELMET || isHelmetWearable(id)) return AS_HELMET;
        if (id == ELYTRA) return AS_CHEST;
        if (id >= NETHERITE_HELMET && id <= NETHERITE_BOOTS) return id - NETHERITE_HELMET;
        return (id >= ARMOR_BASE && id < ARMOR_BASE + 20) ? (id - ARMOR_BASE) % 4 : -1;
    }
    public static int armorDefense(int id) {
        if(id>=ModContent.FIRST && id<MAX && ModContent.armor[id]!=0)return ARMOR_DEF[Math.min(4,armorMat(id))][armorSlot(id)];
        if (id == TURTLE_HELMET) return 2;
        if (id == ELYTRA || isHelmetWearable(id)) return 0;
        if (id >= NETHERITE_HELMET && id <= NETHERITE_BOOTS) return ARMOR_DEF[4][id - NETHERITE_HELMET];
        return (id >= ARMOR_BASE && id < ARMOR_BASE + 20) ? ARMOR_DEF[armorMat(id)][armorSlot(id)] : 0;
    }
    public static float armorToughness(int id) {
        int mat = armorMat(id);
        if (mat == 4) return 2.0f;
        if (mat == 5) return 3.0f;
        return 0.0f;
    }

    public static boolean isBlock(int id) { return id > 0 && id < Block.COUNT && Block.exists[id]; }
    static boolean isChestBoat(int id) { return id==OAK_CHEST_BOAT || id>=Variants.CHEST_BOAT && id<Variants.CHEST_BOAT+Variants.BOATS.length; }
    static int baseBoat(int id) { return id==OAK_CHEST_BOAT?OAK_BOAT:isChestBoat(id)?Variants.BOATS[id-Variants.CHEST_BOAT]:id; }
    public static boolean isBoat(int id) {
        if(isChestBoat(id))return true;
        return (id >= OAK_BOAT && id <= OAK_CHEST_BOAT)
                || (id >= DARK_OAK_BOAT && id <= BAMBOO_RAFT);
    }

    public static boolean isPotion(int id) {
        return (id >= WATER_BOTTLE && id <= POTION_WEAKNESS) || id == SPLASH_POTION_WEAKNESS
                || (id >= POTION_LEAPING && id <= SPLASH_WATER_BOTTLE);
    }

    /** Exact Minecraft Java Edition combat attack speed (attacks per second; bare hand = 4.0). */
    public static float attackSpeed(int id) {
        if (id == MACE) return 0.6f;
        if (id == TRIDENT) return 1.1f;
        if (!isTool(id)) return 4.0f;
        int m = toolMat(id), t = toolType(id);
        switch (t) {
            case TT_SWORD: return 1.6f;
            case TT_PICK: return 1.2f;
            case TT_SHOVEL: return 1.0f;
            case TT_HOE: return m == 0 ? 1.0f : (m == 1 ? 2.0f : (m == 2 ? 3.0f : 4.0f));
            default: // Axe
                if (m == 0 || m == 1) return 0.8f;
                if (m == 2) return 0.9f;
                return 1.0f; // Golden / Diamond / Netherite axe
        }
    }

    /** Exact Minecraft Java Edition combat damage values (bare hand = 1.0, diamond sword = 7.0, netherite = 8.0). */
    public static float attackDamage(int id) {
        if (id == MACE) return 6.0f;
        if (id == TRIDENT) return 9.0f;
        if (!isTool(id)) return 1.0f;
        int m = toolMat(id), t = toolType(id);
        switch (t) {
            case TT_SWORD:
                if (m == 0 || m == 3) return 4.0f;
                if (m == 1) return 5.0f;
                if (m == 2) return 6.0f;
                if (m == 5) return 8.0f;
                return 7.0f; // Diamond sword
            case TT_AXE:
                if (m == 0 || m == 3) return 7.0f;
                if (m == 5) return 10.0f;
                return 9.0f; // Stone / Iron / Diamond axe
            case TT_PICK:
                if (m == 0 || m == 3) return 2.0f;
                if (m == 1) return 3.0f;
                if (m == 2) return 4.0f;
                if (m == 5) return 6.0f;
                return 5.0f; // Diamond pickaxe
            case TT_HOE:
                return 1.0f;
            default: // Shovel
                if (m == 0 || m == 3) return 2.5f;
                if (m == 1) return 3.5f;
                if (m == 2) return 4.5f;
                if (m == 5) return 6.5f;
                return 5.5f;
        }
    }

    /** Lookup item/block ID by numeric ID or English/Russian name (for /give). */
    public static int findByName(String q) {
        if (q == null || q.isEmpty()) return -1;
        String s = q.toLowerCase().replace("minecraft:", "");
        try {
            int num = Integer.parseInt(s);
            return (num > 0 && num < MAX && exists[num]) ? num : -1;
        } catch (NumberFormatException ignored) {}
        for (int i = 1; i < MAX; i++) {
            if (!exists[i]) continue;
            if (key[i] != null && key[i].equalsIgnoreCase(s)) return i;
            if (name[i] != null && name[i].toLowerCase().replace(' ', '_').equals(s)) return i;
        }
        for (int i = 1; i < MAX; i++) {
            if (!exists[i]) continue;
            if (key[i] != null && key[i].toLowerCase().contains(s)) return i;
        }
        return -1;
    }

    public static List<Integer> creativeList() {
        ArrayList<Integer> l = new ArrayList<>();
        for (int i = 1; i < MAX; i++) if (exists[i]) l.add(i);
        return l;
    }

    public static boolean isBook(int id) {
        return id == BOOK || id == WRITABLE_BOOK || id == WRITTEN_BOOK || id == ENCHANTED_BOOK;
    }

    // Non-durable rockets use the saved stack variant: duration minus one, star count, two dye indices.
    static int rocketFlight(int data) { return 1 + Math.min(2, data & 3); }
    static int rocketStars(int data) { return (data >> 2) & 7; }
    static int rocketLife(int data, java.util.Random random) {
        return 10 * (1 + rocketFlight(data)) + random.nextInt(6) + random.nextInt(7);
    }

    public static final class Stack {
        // Preserve the projectile variant in the existing unsigned short slot.
        boolean loadedRocket() { return crossbowProjId == FIREWORK_ROCKET || (crossbowProjId & 0x4000) != 0; }
        int rocketVariant() { return loadedRocket() ? crossbowProjId == FIREWORK_ROCKET ? 0 : crossbowProjId & 8191 : 0; }
        public int id, count, damage;
        public int[] canDestroy, canPlaceOn;
        public int protLvl, fireProtLvl, blastProtLvl, projProtLvl, featherFallLvl, frostWalkerLvl, efficiencyLvl;
        public LinkedHashMap<String, Integer> enchants;
        public int repairCost;
        public String customName;
        public int potionDurSec, potionAmp;
        public boolean crossbowCharged;
        public int crossbowProjId;
        public Stack[] shulkerItems;
        public int mapId = -1;
        public String bookTitle, bookAuthor;
        public ArrayList<String> bookPages;

        public ArrayList<String> ensureBookPages() {
            if (bookPages == null) bookPages = new ArrayList<>();
            if (bookPages.isEmpty()) bookPages.add("");
            return bookPages;
        }

        public Stack(int id, int count) { this.id = id; this.count = count; }
        public Stack(int id, int count, int damage) { this.id = id; this.count = count; this.damage = damage; }

        public int getEnchant(String encId) {
            if (encId == null) return 0;
            String k = Enchantments.normalizeId(encId);
            if (enchants != null) {
                Integer v = enchants.get(k);
                if (v != null && v > 0) return v;
            }
            switch (k) {
                case "protection": return protLvl;
                case "fire_protection": return fireProtLvl;
                case "blast_protection": return blastProtLvl;
                case "projectile_protection": return projProtLvl;
                case "feather_falling": return featherFallLvl;
                case "frost_walker": return frostWalkerLvl;
                case "efficiency": return efficiencyLvl;
                default: return 0;
            }
        }

        public void setEnchant(String encId, int level) {
            String k = Enchantments.normalizeId(encId);
            if (k.isEmpty()) return;
            if (level <= 0) {
                if (enchants != null) {
                    enchants.remove(k);
                    if (enchants.isEmpty()) enchants = null;
                }
                syncLegacyEnchant(k, 0);
                return;
            }
            if (enchants == null) enchants = new LinkedHashMap<>();
            enchants.put(k, level);
            syncLegacyEnchant(k, level);
        }

        private void syncLegacyEnchant(String k, int lvl) {
            switch (k) {
                case "protection": protLvl = lvl; break;
                case "fire_protection": fireProtLvl = lvl; break;
                case "blast_protection": blastProtLvl = lvl; break;
                case "projectile_protection": projProtLvl = lvl; break;
                case "feather_falling": featherFallLvl = lvl; break;
                case "frost_walker": frostWalkerLvl = lvl; break;
                case "efficiency": efficiencyLvl = lvl; break;
            }
        }

        public boolean hasEnchants() {
            return (enchants != null && !enchants.isEmpty())
                    || protLvl > 0 || fireProtLvl > 0 || blastProtLvl > 0
                    || projProtLvl > 0 || featherFallLvl > 0 || frostWalkerLvl > 0 || efficiencyLvl > 0;
        }

        public Map<String, Integer> allEnchants() {
            Map<String, Integer> res = new LinkedHashMap<>();
            if (enchants != null) res.putAll(enchants);
            if (protLvl > 0) res.putIfAbsent("protection", protLvl);
            if (fireProtLvl > 0) res.putIfAbsent("fire_protection", fireProtLvl);
            if (blastProtLvl > 0) res.putIfAbsent("blast_protection", blastProtLvl);
            if (projProtLvl > 0) res.putIfAbsent("projectile_protection", projProtLvl);
            if (featherFallLvl > 0) res.putIfAbsent("feather_falling", featherFallLvl);
            if (frostWalkerLvl > 0) res.putIfAbsent("frost_walker", frostWalkerLvl);
            if (efficiencyLvl > 0) res.putIfAbsent("efficiency", efficiencyLvl);
            return res;
        }

        public boolean clearNonCurseEnchants() {
            boolean removed = false;
            if (enchants != null) {
                java.util.Iterator<Map.Entry<String, Integer>> it = enchants.entrySet().iterator();
                while (it.hasNext()) {
                    Enchantments.Def d = Enchantments.get(it.next().getKey());
                    if (d == null || !d.curse) { it.remove(); removed = true; }
                }
                if (enchants.isEmpty()) enchants = null;
            }
            if (protLvl > 0 || fireProtLvl > 0 || blastProtLvl > 0 || projProtLvl > 0
                    || featherFallLvl > 0 || frostWalkerLvl > 0 || efficiencyLvl > 0) removed = true;
            protLvl = fireProtLvl = blastProtLvl = projProtLvl = featherFallLvl = frostWalkerLvl = efficiencyLvl = 0;
            if (removed) repairCost = 0;
            return removed;
        }

        public String displayName() {
            if (customName != null && !customName.isEmpty()) return customName;
            if (id == WRITTEN_BOOK && bookTitle != null && !bookTitle.isEmpty()) return bookTitle;
            return name[id] != null ? name[id] : "";
        }

        public String tooltipText() {
            String base = displayName();
            StringBuilder sb = null;
            if (Item.isPotion(id)) {
                int raw = Potions.colorForItem(id);
                // Brighten potion color so every title pops clearly on the dark tooltip backdrop
                int r = Math.min(255, ((raw >> 16) & 255) + 72);
                int g = Math.min(255, ((raw >> 8) & 255) + 72);
                int b = Math.min(255, (raw & 255) + 72);
                String hex = String.format("\u00a7#%02X%02X%02X", r, g, b);
                base = hex + base;
                String ps = Potions.tooltipSuffix(this);
                if (!ps.isEmpty()) {
                    sb = new StringBuilder(base).append('\n').append(ps);
                }
            }
            if (id == FIREWORK_ROCKET) {
                sb = new StringBuilder(base).append("\n§7Длительность полёта ").append(rocketFlight(damage));
                if (rocketStars(damage) > 0) sb.append("\n§7Звёзд ").append(rocketStars(damage));
            }
            if (id == FIREWORK_STAR) sb = new StringBuilder(base).append("\n§7").append(name[WHITE_DYE + (damage & 15)]);
            if (id == CROSSBOW && crossbowCharged) {
                sb = new StringBuilder(base).append("\n\u00a77Заряжен: ").append(
                        loadedRocket() ? "Фейерверк"
                                : (crossbowProjId == SPECTRAL_ARROW ? "Спектр. стрела" : "Стрела"));
            }
            if (id == FILLED_MAP && mapId >= 0) {
                if (sb == null) sb = new StringBuilder(base);
                sb.append("\n\u00a77Карта #").append(mapId);
            }
            if (id == WRITTEN_BOOK) {
                if (sb == null) sb = new StringBuilder(base);
                if (bookAuthor != null && !bookAuthor.isEmpty()) sb.append("\n\u00a77Автор: ").append(bookAuthor);
                int pc = (bookPages != null && !bookPages.isEmpty()) ? bookPages.size() : 1;
                sb.append("\n\u00a77Страниц: ").append(pc);
            } else if (id == WRITABLE_BOOK && bookPages != null && !bookPages.isEmpty()) {
                boolean any = false;
                for (String pg : bookPages) if (pg != null && !pg.isEmpty()) { any = true; break; }
                if (any) {
                    if (sb == null) sb = new StringBuilder(base);
                    sb.append("\n\u00a77Страниц: ").append(bookPages.size());
                }
            }
            if (Block.isShulkerBox(id) && shulkerItems != null) {
                int shown = 0, more = 0;
                for (Stack st : shulkerItems) {
                    if (Item.empty(st)) continue;
                    if (shown < 5) {
                        if (sb == null) sb = new StringBuilder(base);
                        sb.append("\n\u00a77").append(st.displayName()).append(" x").append(st.count);
                        shown++;
                    } else more++;
                }
                if (more > 0 && sb != null) sb.append("\n\u00a7o\u00a77и ещё ").append(more).append("...");
            }
            if (AdaptedMods.durability && maxDamage[id] > 0) {
                if (sb == null) sb = new StringBuilder(base);
                int left = Math.max(0, maxDamage[id] - damage);
                int percent = Math.round(100f * left / maxDamage[id]);
                sb.append("\n").append(percent < 15 ? "§c" : percent < 45 ? "§e" : "§a")
                  .append("Прочность: ").append(left).append(" / ").append(maxDamage[id])
                  .append(" (").append(percent).append("%)");
            }
            if (AdaptedMods.nutrition && edible[id] && food[id] > 0) {
                if (sb == null) sb = new StringBuilder(base);
                sb.append("\n§6Сытость +").append(food[id]).append("   Насыщение +")
                  .append(Math.round(saturation[id] * 10) / 10f);
            }
            if (!hasEnchants()) return sb != null ? sb.toString() : base;
            if (sb == null) sb = new StringBuilder(base);
            if (enchants != null) {
                for (Map.Entry<String, Integer> e : enchants.entrySet()) {
                    Enchantments.Def d = Enchantments.get(e.getKey());
                    String prefix = (d != null && d.curse) ? "\u00a7c" : "\u00a77";
                    sb.append('\n').append(prefix).append(Enchantments.tooltipLine(e.getKey(), e.getValue()));
                }
            } else {
                if (protLvl > 0) sb.append("\n\u00a77").append(Enchantments.tooltipLine("protection", protLvl));
                if (fireProtLvl > 0) sb.append("\n\u00a77").append(Enchantments.tooltipLine("fire_protection", fireProtLvl));
                if (blastProtLvl > 0) sb.append("\n\u00a77").append(Enchantments.tooltipLine("blast_protection", blastProtLvl));
                if (projProtLvl > 0) sb.append("\n\u00a77").append(Enchantments.tooltipLine("projectile_protection", projProtLvl));
                if (featherFallLvl > 0) sb.append("\n\u00a77").append(Enchantments.tooltipLine("feather_falling", featherFallLvl));
                if (frostWalkerLvl > 0) sb.append("\n\u00a77").append(Enchantments.tooltipLine("frost_walker", frostWalkerLvl));
                if (efficiencyLvl > 0) sb.append("\n\u00a77").append(Enchantments.tooltipLine("efficiency", efficiencyLvl));
            }
            return sb.toString();
        }

        public Stack copy() {
            Stack s = new Stack(id, count, damage);
            if (canDestroy != null) s.canDestroy = canDestroy.clone();
            if (canPlaceOn != null) s.canPlaceOn = canPlaceOn.clone();
            s.protLvl = protLvl; s.fireProtLvl = fireProtLvl; s.blastProtLvl = blastProtLvl;
            s.projProtLvl = projProtLvl; s.featherFallLvl = featherFallLvl;
            s.frostWalkerLvl = frostWalkerLvl; s.efficiencyLvl = efficiencyLvl;
            s.repairCost = repairCost;
            s.customName = customName;
            s.potionDurSec = potionDurSec;
            s.potionAmp = potionAmp;
            s.crossbowCharged = crossbowCharged;
            s.crossbowProjId = crossbowProjId;
            s.mapId = mapId;
            s.bookTitle = bookTitle;
            s.bookAuthor = bookAuthor;
            if (bookPages != null) s.bookPages = new ArrayList<>(bookPages);
            if (enchants != null) s.enchants = new LinkedHashMap<>(enchants);
            if (shulkerItems != null) {
                s.shulkerItems = new Stack[shulkerItems.length];
                for (int i = 0; i < shulkerItems.length; i++) {
                    if (!empty(shulkerItems[i])) s.shulkerItems[i] = shulkerItems[i].copy();
                }
            }
            return s;
        }

        public Stack withCount(int newCount) {
            Stack s = copy();
            s.count = newCount;
            return s;
        }

        public boolean canDestroyBlock(int blockId) {
            if (canDestroy == null) return false;
            for (int b : canDestroy) if (b == blockId) return true;
            return false;
        }
        public boolean canPlaceOnBlock(int blockId) {
            if (canPlaceOn == null) return false;
            for (int b : canPlaceOn) if (b == blockId) return true;
            return false;
        }
        public int max() { return maxStack[id]; }
        public boolean same(Stack o) {
            return o != null && o.id == id && o.damage == damage && maxStack[id] > 1
                    && canDestroy == null && o.canDestroy == null && canPlaceOn == null && o.canPlaceOn == null
                    && shulkerItems == null && o.shulkerItems == null
                    && protLvl == o.protLvl && fireProtLvl == o.fireProtLvl && blastProtLvl == o.blastProtLvl
                    && projProtLvl == o.projProtLvl && featherFallLvl == o.featherFallLvl
                    && frostWalkerLvl == o.frostWalkerLvl && efficiencyLvl == o.efficiencyLvl
                    && repairCost == o.repairCost
                    && potionDurSec == o.potionDurSec && potionAmp == o.potionAmp
                    && crossbowCharged == o.crossbowCharged && crossbowProjId == o.crossbowProjId
                    && mapId == o.mapId
                    && java.util.Objects.equals(bookTitle, o.bookTitle)
                    && java.util.Objects.equals(bookAuthor, o.bookAuthor)
                    && java.util.Objects.equals(bookPages, o.bookPages)
                    && java.util.Objects.equals(customName, o.customName)
                    && java.util.Objects.equals(enchants, o.enchants);
        }
    }

    public static boolean empty(Stack s) { return s == null || s.count <= 0 || s.id <= 0; }
}
