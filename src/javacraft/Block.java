package javacraft;

/** Block registry with all block properties. */
public final class Block {
    public static final int AIR = 0, STONE = 1, GRASS = 2, DIRT = 3, COBBLESTONE = 4, OAK_PLANKS = 5, BEDROCK = 6,
            WATER = 7, LAVA = 8, SAND = 9, GRAVEL = 10, GOLD_ORE = 11, IRON_ORE = 12, COAL_ORE = 13, OAK_LOG = 14,
            OAK_LEAVES = 15, GLASS = 16, LAPIS_ORE = 17, SANDSTONE = 18, WOOL = 19, GOLD_BLOCK = 20, IRON_BLOCK = 21,
            BRICKS = 22, BOOKSHELF = 23, MOSSY_COBBLE = 24, OBSIDIAN = 25, TORCH = 26, CHEST = 27, DIAMOND_ORE = 28,
            DIAMOND_BLOCK = 29, CRAFTING_TABLE = 30, FURNACE = 31, LIT_FURNACE = 32, REDSTONE_ORE = 33, ICE = 34,
            SNOW_BLOCK = 35, CACTUS = 36, CLAY = 37, SHORT_GRASS = 38, DANDELION = 39, POPPY = 40, BIRCH_LOG = 41,
            BIRCH_LEAVES = 42, SPRUCE_LOG = 43, SPRUCE_LEAVES = 44, BIRCH_PLANKS = 45, SPRUCE_PLANKS = 46,
            GLOWSTONE = 47, STONE_BRICKS = 48, SNOWY_GRASS = 49, DEAD_BUSH = 50, SUGAR_CANE = 51, PUMPKIN = 52,
            COAL_BLOCK = 53, OAK_SAPLING = 54, LAPIS_BLOCK = 55, JUKEBOX = 56,
            NETHERRACK = 57, SOUL_SAND = 58, NETHER_QUARTZ_ORE = 59, NETHER_PORTAL = 60, FIRE = 61, CYAN_WOOL = 62,
            OAK_SIGN = 63, CAKE = 64,
            // 9 Villager Workstations (65..73)
            COMPOSTER = 65, LECTERN = 66, BLAST_FURNACE = 67, GRINDSTONE = 68, SMITHING_TABLE = 69,
            FLETCHING_TABLE = 70, SMOKER = 71, BREWING_STAND = 72, STONECUTTER = 73,
            // Village blocks & crops (74..92)
            DIRT_PATH = 74, BELL = 75, LANTERN = 76, CHISELED_STONE_BRICKS = 77, QUARTZ_BLOCK = 78,
            TERRACOTTA = 79, ACACIA_PLANKS = 80, ACACIA_LOG = 81, HAY_BLOCK = 82, FARMLAND = 83,
            WHEAT_CROP = 84, CARROT_CROP = 85, POTATO_CROP = 86, OAK_DOOR = 87, RED_BED = 88,
            BARREL = 89, LIT_BLAST_FURNACE = 90, LIT_SMOKER = 91, SOUL_LANTERN = 92,
            // 1.21.1 Caves & Cliffs / Deepslate / Ores (93..116)
            DEEPSLATE = 93, COBBLED_DEEPSLATE = 94, TUFF = 95, GRANITE = 96, DIORITE = 97, ANDESITE = 98,
            DRIPSTONE_BLOCK = 99, COPPER_ORE = 100, EMERALD_ORE = 101, DEEPSLATE_COAL_ORE = 102,
            DEEPSLATE_COPPER_ORE = 103, DEEPSLATE_IRON_ORE = 104, DEEPSLATE_GOLD_ORE = 105,
            DEEPSLATE_REDSTONE_ORE = 106, DEEPSLATE_LAPIS_ORE = 107, DEEPSLATE_DIAMOND_ORE = 108,
            DEEPSLATE_EMERALD_ORE = 109, RAW_COPPER_BLOCK = 110, RAW_IRON_BLOCK = 111, RAW_GOLD_BLOCK = 112,
            COPPER_BLOCK = 113, EMERALD_BLOCK = 114, NETHER_GOLD_ORE = 115, ANCIENT_DEBRIS = 116,
            // 1.21.1 End, Nether & Overworld Biomes (117..164)
            END_STONE = 117, END_STONE_BRICKS = 118, END_PORTAL_FRAME = 119, END_PORTAL = 120, END_GATEWAY = 121,
            PURPUR_BLOCK = 122, PURPUR_PILLAR = 123, CHORUS_PLANT = 124, CHORUS_FLOWER = 125,
            CRIMSON_NYLIUM = 126, WARPED_NYLIUM = 127, CRIMSON_STEM = 128, WARPED_STEM = 129,
            NETHER_WART_BLOCK = 130, WARPED_WART_BLOCK = 131, SHROOMLIGHT = 132, SOUL_SOIL = 133,
            BASALT = 134, BLACKSTONE = 135, MAGMA_BLOCK = 136, CRIMSON_FUNGUS = 137, WARPED_FUNGUS = 138, NETHER_BRICKS = 139,
            DARK_OAK_LOG = 140, DARK_OAK_LEAVES = 141, JUNGLE_LOG = 142, JUNGLE_LEAVES = 143,
            CHERRY_LOG = 144, CHERRY_LEAVES = 145, ACACIA_LEAVES = 146, MANGROVE_LOG = 147, MANGROVE_LEAVES = 148,
            MUD = 149, MYCELIUM = 150, RED_MUSHROOM_BLOCK = 151, BROWN_MUSHROOM_BLOCK = 152, MUSHROOM_STEM = 153,
            PODZOL = 154, PACKED_ICE = 155, BLUE_ICE = 156, CALCITE = 157, RED_SAND = 158,
            ORANGE_TERRACOTTA = 159, YELLOW_TERRACOTTA = 160, RED_TERRACOTTA = 161,
            MOSS_BLOCK = 162, SCULK = 163, LILY_PAD = 164, IRON_BARS = 165,
            // Stage 1 Redstone Components & Consumers (166..181)
            REDSTONE_BLOCK = 166, LEVER = 167, STONE_BUTTON = 168, OAK_BUTTON = 169,
            REDSTONE_WIRE = 170, REDSTONE_TORCH = 171, REDSTONE_TORCH_OFF = 172,
            REPEATER = 173, REPEATER_ON = 174, REDSTONE_LAMP = 175, LIT_REDSTONE_LAMP = 176,
            IRON_DOOR = 177, OAK_TRAPDOOR = 178, IRON_TRAPDOOR = 179, TNT = 180, STONE_PRESSURE_PLATE = 181,
            // WorldGen Part 2: Geodes, Structures, Trees, Vegetation & Cave Decor (182..215)
            SMOOTH_BASALT = 182, AMETHYST_BLOCK = 183, BUDDING_AMETHYST = 184, AMETHYST_CLUSTER = 185,
            CRYING_OBSIDIAN = 186, SPAWNER = 187, COBWEB = 188, RAIL = 189, OAK_FENCE = 190,
            LADDER = 191, VINE = 192, GLOW_LICHEN = 193, POINTED_DRIPSTONE = 194, CAVE_VINES = 195,
            AZALEA = 196, PINK_PETALS = 197, MANGROVE_ROOTS = 198, MUDDY_MANGROVE_ROOTS = 199,
            SCULK_CATALYST = 200, SCULK_SENSOR = 201, SCULK_SHRIEKER = 202,
            SWEET_BERRY_BUSH = 203, MELON = 204, TALL_GRASS = 205, FERN = 206, CORNFLOWER = 207,
            OXEYE_DAISY = 208, SEAGRASS = 209, KELP = 210, BLUE_TERRACOTTA = 211,
            CHISELED_SANDSTONE = 212, SMOOTH_SANDSTONE = 213, BEE_NEST = 214, SUSPICIOUS_SAND = 215,
            // Falling Block Physics, Damage & WorldGen Part 1 Surface Blocks (216..236)
            ANVIL = 216, CHIPPED_ANVIL = 217, DAMAGED_ANVIL = 218, DRAGON_EGG = 219,
            POWDER_SNOW = 220, SNOW_LAYER = 221, COARSE_DIRT = 222,
            BROWN_TERRACOTTA = 223, WHITE_TERRACOTTA = 224, LIGHT_GRAY_TERRACOTTA = 225,
            WHITE_CONCRETE_POWDER = 226, WHITE_CONCRETE = 227,
            RED_CONCRETE_POWDER = 228, RED_CONCRETE = 229,
            BLUE_CONCRETE_POWDER = 230, BLUE_CONCRETE = 231,
            SLIME_BLOCK = 232, HONEY_BLOCK = 233, TARGET = 234,
            CAMPFIRE = 235, SOUL_CAMPFIRE = 236,
            PISTON = 237, STICKY_PISTON = 238, PISTON_HEAD = 239,
            COMPARATOR = 240, COMPARATOR_ON = 241, OBSERVER = 242, OBSERVER_ON = 243,
            ENCHANTING_TABLE = 244,
            // Single-byte legacy-compatible blocks (245..255)
            SOUL_TORCH = 245, MOB_HEAD = 246, CARVED_PUMPKIN = 247, JACK_O_LANTERN = 248,
            SOUL_FIRE = 249, ENDER_CHEST = 250, TRAPPED_CHEST = 251, CAULDRON = 252,
            LOOM = 253, CARTOGRAPHY_TABLE = 254, RESPAWN_ANCHOR = 255;

    // Extended blocks (700+, safely above Item 256..699 IDs!)
    public static final int EXT_BASE = 700, MAX = Item.MAX;
    public static final int SHULKER_BOX = 700, WHITE_SHULKER_BOX = 701; // 701..716 = 16 colored shulker boxes
    public static final int WHITE_BED = 717;   // 717..731 = 15 colored beds (Red is legacy RED_BED=88)
    public static final int ORANGE_WOOL = 732; // 732..745 = 14 remaining wools (White=19, Cyan=62)
    public static final int WHITE_CARPET = 746, MOSS_CARPET = 762; // 746..761 = 16 carpets
    public static final int MAGENTA_TERRACOTTA = 763, LIGHT_BLUE_TERRACOTTA = 764, LIME_TERRACOTTA = 765,
            PINK_TERRACOTTA = 766, GRAY_TERRACOTTA = 767, CYAN_TERRACOTTA = 768,
            PURPLE_TERRACOTTA = 769, GREEN_TERRACOTTA = 770, BLACK_TERRACOTTA = 771;
    public static final int WHITE_GLAZED_TERRACOTTA = 772; // 772..787
    public static final int ORANGE_CONCRETE = 788;         // 788..800 (13 remaining concretes)
    public static final int ORANGE_CONCRETE_POWDER = 801;  // 801..813 (13 remaining powders)
    public static final int WHITE_STAINED_GLASS = 814, TINTED_GLASS = 830, GLASS_PANE = 831, WHITE_STAINED_GLASS_PANE = 832;
    public static final int CANDLE = 848, WHITE_CANDLE = 849; // 849..864 = 16 colored candles
    public static final int DISPENSER = 865, DROPPER = 866, HOPPER = 867,
            POWERED_RAIL = 868, DETECTOR_RAIL = 869, ACTIVATOR_RAIL = 870,
            OAK_PRESSURE_PLATE = 871, LIGHT_WEIGHTED_PRESSURE_PLATE = 872, HEAVY_WEIGHTED_PRESSURE_PLATE = 873,
            TRIPWIRE_HOOK = 874, NOTE_BLOCK = 875, DAYLIGHT_DETECTOR = 876, OAK_FENCE_GATE = 877,
            BEACON = 878, CONDUIT = 879, LODESTONE = 880, LIGHTNING_ROD = 881, CHAIN = 882,
            END_ROD = 883, SCAFFOLDING = 884, CHISELED_BOOKSHELF = 885, DECORATED_POT = 886,
            BEEHIVE = 887, HEAVY_CORE_BLK = 888, TRIAL_SPAWNER = 889, VAULT = 890, BARRIER = 891, COMMAND_BLOCK = 892,
            DARK_OAK_PLANKS = 893, JUNGLE_PLANKS = 894, CHERRY_PLANKS = 895, MANGROVE_PLANKS = 896,
            BAMBOO_PLANKS = 897, BAMBOO_MOSAIC = 898, CRIMSON_PLANKS = 899, WARPED_PLANKS = 900, BAMBOO_BLOCK = 901,
            STRIPPED_OAK_LOG = 902, STRIPPED_SPRUCE_LOG = 903, STRIPPED_BIRCH_LOG = 904, STRIPPED_JUNGLE_LOG = 905,
            STRIPPED_ACACIA_LOG = 906, STRIPPED_DARK_OAK_LOG = 907, STRIPPED_MANGROVE_LOG = 908,
            STRIPPED_CHERRY_LOG = 909, STRIPPED_BAMBOO_BLOCK = 910, STRIPPED_CRIMSON_STEM = 911, STRIPPED_WARPED_STEM = 912,
            SPRUCE_SAPLING = 913, BIRCH_SAPLING = 914, JUNGLE_SAPLING = 915, ACACIA_SAPLING = 916,
            DARK_OAK_SAPLING = 917, CHERRY_SAPLING = 918, MANGROVE_PROPAGULE = 919, AZALEA_LEAVES = 920, FLOWERING_AZALEA_LEAVES = 921,
            OAK_STAIRS = 922, SPRUCE_STAIRS = 923, BIRCH_STAIRS = 924, COBBLESTONE_STAIRS = 925,
            STONE_BRICK_STAIRS = 926, SANDSTONE_STAIRS = 927, BRICK_STAIRS = 928, DEEPSLATE_BRICK_STAIRS = 929,
            NETHER_BRICK_STAIRS = 930, QUARTZ_STAIRS = 931, PURPUR_STAIRS = 932,
            OAK_SLAB = 933, SPRUCE_SLAB = 934, BIRCH_SLAB = 935, COBBLESTONE_SLAB = 936,
            STONE_BRICK_SLAB = 937, SMOOTH_STONE_SLAB = 938, SANDSTONE_SLAB = 939, BRICK_SLAB = 940,
            DEEPSLATE_BRICK_SLAB = 941, NETHER_BRICK_SLAB = 942, QUARTZ_SLAB = 943, PURPUR_SLAB = 944,
            COBBLESTONE_WALL = 945, STONE_BRICK_WALL = 946, DEEPSLATE_BRICK_WALL = 947, NETHER_BRICK_FENCE = 948, FLOWERING_AZALEA = 949,
            SMOOTH_STONE = 950, MOSSY_STONE_BRICKS = 951, CRACKED_STONE_BRICKS = 952, POLISHED_GRANITE = 953,
            POLISHED_DIORITE = 954, POLISHED_ANDESITE = 955, POLISHED_DEEPSLATE = 956, DEEPSLATE_BRICKS = 957,
            DEEPSLATE_TILES = 958, CHISELED_DEEPSLATE = 959, REINFORCED_DEEPSLATE = 960, TUFF_BRICKS = 961,
            MUD_BRICKS = 962, PACKED_MUD = 963, ROOTED_DIRT = 964, SUSPICIOUS_GRAVEL = 965, FROSTED_ICE = 966,
            NETHERITE_BLOCK = 967, BONE_BLOCK = 968, DRIED_KELP_BLOCK = 969, HONEYCOMB_BLOCK = 970,
            SPONGE = 971, WET_SPONGE = 972, PRISMARINE = 973, PRISMARINE_BRICKS = 974, DARK_PRISMARINE = 975,
            SEA_LANTERN = 976, OCHRE_FROGLIGHT = 977, VERDANT_FROGLIGHT = 978, PEARLESCENT_FROGLIGHT = 979,
            EXPOSED_COPPER = 980, WEATHERED_COPPER = 981, OXIDIZED_COPPER = 982, CUT_COPPER = 983,
            COPPER_GRATE = 984, COPPER_BULB = 985, POLISHED_BLACKSTONE = 986, POLISHED_BLACKSTONE_BRICKS = 987,
            GILDED_BLACKSTONE = 988, RED_NETHER_BRICKS = 989, QUARTZ_PILLAR = 990, SMOOTH_QUARTZ = 991, RED_SANDSTONE = 992,
            BEETROOT_CROP = 993, NETHER_WART_CROP = 994, BAMBOO_BLK = 995, RED_MUSHROOM_BLK = 996, BROWN_MUSHROOM_BLK = 997,
            BLUE_ORCHID = 998, ALLIUM = 999, AZURE_BLUET = 1000, RED_TULIP = 1001, ORANGE_TULIP = 1002,
            WHITE_TULIP = 1003, PINK_TULIP = 1004, LILY_OF_THE_VALLEY = 1005, WITHER_ROSE = 1006, TORCHFLOWER = 1007,
            SUNFLOWER = 1008, LILAC = 1009, ROSE_BUSH = 1010, PEONY = 1011, SPORE_BLOSSOM = 1012,
            HANGING_ROOTS = 1013, BIG_DRIPLEAF = 1014, SEA_PICKLE = 1015, SCULK_VEIN = 1016,
            TURTLE_EGG_BLK = 1017, SNIFFER_EGG_BLK = 1018,
            TUBE_CORAL_BLOCK = 1019, BRAIN_CORAL_BLOCK = 1020, BUBBLE_CORAL_BLOCK = 1021, FIRE_CORAL_BLOCK = 1022, HORN_CORAL_BLOCK = 1023,
            TRIPWIRE = 1024;
    // Paired stair and slab IDs are appended to preserve existing saves.
    static final int EXTRA_STAIRS = 1025, EXTRA_SLABS = 1034;
    static final int STONE_STAIRS = 1043;
    // Keep this order stable. Each material occupies a stair ID followed by a slab ID.
    static final int[] MASONRY = {STONE, GRANITE, DIORITE, ANDESITE, POLISHED_GRANITE,
            POLISHED_DIORITE, POLISHED_ANDESITE, MOSSY_COBBLE, MOSSY_STONE_BRICKS, TUFF,
            COBBLED_DEEPSLATE, POLISHED_DEEPSLATE, DEEPSLATE_TILES, BLACKSTONE,
            POLISHED_BLACKSTONE, POLISHED_BLACKSTONE_BRICKS, PRISMARINE, DARK_PRISMARINE,
            PRISMARINE_BRICKS, END_STONE_BRICKS, CUT_COPPER, TUFF_BRICKS};
    public static final int STONE_SLAB = STONE_STAIRS + 1;
    static final int FIRST_WOOD_DOOR = 1087;
    static final int[] DOOR_PLANKS = {SPRUCE_PLANKS, BIRCH_PLANKS, JUNGLE_PLANKS, ACACIA_PLANKS,
            DARK_OAK_PLANKS, MANGROVE_PLANKS, CHERRY_PLANKS, BAMBOO_PLANKS, CRIMSON_PLANKS, WARPED_PLANKS};
    public static final int COUNT = MAX;
    static final int[] SHAPE_MATERIALS = { ACACIA_PLANKS, DARK_OAK_PLANKS, JUNGLE_PLANKS,
            CHERRY_PLANKS, MANGROVE_PLANKS, BAMBOO_PLANKS, BAMBOO_MOSAIC, CRIMSON_PLANKS, WARPED_PLANKS };

    public static final String[] COLOR_KEYS = {
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };
    public static final String[] COLOR_NAMES_FEM = {
            "Белая", "Оранжевая", "Пурпурная", "Голубая", "Жёлтая", "Лаймовая", "Розовая", "Серая",
            "Светло-серая", "Бирюзовая", "Фиолетовая", "Синяя", "Коричневая", "Зелёная", "Красная", "Чёрная"
    };
    public static final String[] COLOR_NAMES_MASC = {
            "Белый", "Оранжевый", "Пурпурный", "Голубой", "Жёлтый", "Лаймовый", "Розовый", "Серый",
            "Светло-серый", "Бирюзовый", "Фиолетовый", "Синий", "Коричневый", "Зелёный", "Красный", "Чёрный"
    };
    public static final int[] SHULKER_BY_COLOR = new int[16];
    public static final int[] BED_BY_COLOR = new int[16];
    public static final int[] WOOL_BY_COLOR = new int[16];
    public static final int[] CARPET_BY_COLOR = new int[16];
    public static final int[] TERRACOTTA_BY_COLOR = new int[16];
    public static final int[] GLAZED_BY_COLOR = new int[16];
    public static final int[] CONCRETE_BY_COLOR = new int[16];
    public static final int[] POWDER_BY_COLOR = new int[16];
    public static final int[] GLASS_BY_COLOR = new int[16];
    public static final int[] PANE_BY_COLOR = new int[16];
    public static final int[] CANDLE_BY_COLOR = new int[16];
    public static final int[] bedWoolTex = new int[16];

    public static final int R_NONE = 0, R_CUBE = 1, R_CROSS = 2, R_LIQUID = 3, R_TORCH = 4, R_CACTUS = 5, R_CHEST = 6,
            R_PORTAL = 7, R_FIRE = 8, R_SIGN = 9, R_CAKE = 10, R_DOOR = 11, R_BED = 12, R_BELL = 13,
            R_BREWING_STAND = 14, R_GRINDSTONE = 15, R_STONECUTTER = 16, R_LECTERN = 17, R_LANTERN = 18, R_COMPOSTER = 19, R_DIRT_PATH = 20,
            R_END_PORTAL_FRAME = 21, R_END_PORTAL = 22, R_LILY_PAD = 23, R_IRON_BARS = 24,
            R_LEVER = 25, R_BUTTON = 26, R_REDSTONE_WIRE = 27, R_REDSTONE_TORCH = 28, R_REPEATER = 29,
            R_TRAPDOOR = 30, R_PRESSURE_PLATE = 31, R_RAIL = 32, R_FENCE = 33, R_LADDER = 34,
            R_VINE = 35, R_GLOW_LICHEN = 36, R_DRIPSTONE = 37, R_CAVE_VINES = 38, R_AZALEA = 39,
            R_SCULK_SLAB = 40, R_TALL_GRASS = 41,
            R_ANVIL = 42, R_DRAGON_EGG = 43, R_SNOW_LAYER = 44, R_CAMPFIRE = 45,
            R_PISTON = 46, R_PISTON_HEAD = 47, R_COMPARATOR = 48, R_OBSERVER = 49,
            R_ENCHANTING_TABLE = 50, R_SHULKER_BOX = 51, R_MOB_HEAD = 52, R_STAIRS = 53, R_SLAB = 54,
            R_WALL = 55, R_CARPET = 56, R_PANE = 57, R_CANDLE = 58, R_ROD = 59, R_CAULDRON = 60,
            R_FENCE_GATE = 61, R_HOPPER = 62, R_BEACON = 63, R_CONDUIT = 64,
            R_TRIPWIRE_HOOK = 65, R_TRIPWIRE = 66, R_DAYLIGHT_DETECTOR = 67, R_SCAFFOLDING = 68, R_DECORATED_POT = 69, R_HEAVY_CORE = 70, R_SEA_PICKLE = 71;
    public static int texComposterTop, texComposterReady, texLecternBase, texLecternFront,
            texGrindstonePivot, texGrindstoneRound, texStonecutterSaw, texBrewingBase, texChain, texBarrelOpen, texCarvedPumpkin, texEndPortalEye,
            texRedstoneLine0, texRedstoneLine1, texRedstoneTorch, texRedstoneTorchOff, texRepeaterOn,
            texDripstoneUp, texDripstoneBase, texCaveVinesLit, texVineBody, texVineBodyLit, texTallGrassTop,
            texBellBody, texShieldFront, texShieldSide, texBedPillow, texBedBlanket, texBedFrame,
            texCampfireLog, texCampfireFire, texSoulCampfireFire, texKelpPlant,
            texPistonTop, texPistonTopSticky, texPistonSide, texPistonBottom, texPistonInner, texSmoothStone,
            texComparatorOn, texObserverFront, texObserverSide, texObserverTop, texObserverBack, texObserverBackOn,
            texSculkTendrilInactive, texSculkTendrilActive, texSculkShriekerInner, texRailCorner,
            texCauldronInner, texBeaconCore, texWaterStill, texLavaStill, texPowderSnow,
            texPoweredRailOn, texDetectorRailOn, texActivatorRailOn, texHopperInside, texDaylightInvertedTop, texLightningRodOn,
            texCopperBulbLit, texCopperBulbPowered, texCopperBulbLitPowered, texChiseledBookshelfOcc,
            texDecoratedPotSide, texDecoratedPotBase, texDecoratedPotCap, texDecoratedPotCollar, texDecoratedPotNeck;
    public static final int[] texCandleLit = new int[17];
    public static final int[] texSkullTop = new int[7], texSkullFront = new int[7], texSkullSide = new int[7];
    public static final int[] texDripDown = new int[5], texDripUp = new int[5];
    public static final int L_SOLID = 0, L_CUTOUT = 1, L_TRANSLUCENT = 2;
    public static final int T_NONE = 0, T_PICK = 1, T_AXE = 2, T_SHOVEL = 3, T_HOE = 4;
    public static final int TINT_NONE = 0, TINT_GRASS = 1, TINT_FOLIAGE = 2, TINT_BIRCH = 3, TINT_SPRUCE = 4, TINT_WATER = 5;

    public static final String[] name = new String[MAX];
    public static final String[] key = new String[MAX];
    public static final int[][] tex = new int[MAX][6]; // down, up, north, south, west, east
    static final int[][] trialTiles=new int[4][2], vaultTiles=new int[4][4];
    public static final int[] frontTex = new int[MAX];
    public static final boolean[] solid = new boolean[MAX], opaque = new boolean[MAX], replaceable = new boolean[MAX],
            gravity = new boolean[MAX], facing = new boolean[MAX], exists = new boolean[MAX];
    public static final int[] render = new int[MAX], layer = new int[MAX], opacity = new int[MAX], emission = new int[MAX],
            tool = new int[MAX], harvest = new int[MAX], tint = new int[MAX], icon = new int[MAX];
    public static final float[] hardness = new float[MAX];

    static final class B {
        final int id;
        B(int id) { this.id = id; }
        B tex(String all) { int t = Textures.get("block/" + all); for (int i = 0; i < 6; i++) tex[id][i] = t; icon[id] = t; if (key[id] == null) key[id] = all; return this; }
        B tex(String top, String bottom, String side) {
            int s = Textures.get("block/" + side);
            tex[id][0] = Textures.get("block/" + bottom); tex[id][1] = Textures.get("block/" + top);
            for (int i = 2; i < 6; i++) tex[id][i] = s;
            icon[id] = s;
            if (key[id] == null) key[id] = side.replace("_side", "");
            return this;
        }
        B front(String f) { frontTex[id] = Textures.get("block/" + f); facing[id] = true; return this; }
        B h(float v) { hardness[id] = v; return this; }
        B tool(int t, int lvl) { tool[id] = t; harvest[id] = lvl; return this; }
        B tool(int t) { tool[id] = t; return this; }
        B light(int l) { emission[id] = l; return this; }
        B cutout() { layer[id] = L_CUTOUT; opaque[id] = false; opacity[id] = 1; return this; }
        B translucent(int op) { layer[id] = L_TRANSLUCENT; opaque[id] = false; opacity[id] = op; return this; }
        B transparent() { layer[id] = L_CUTOUT; opaque[id] = false; opacity[id] = 0; return this; }
        B cross() { render[id] = R_CROSS; solid[id] = false; opaque[id] = false; opacity[id] = 0; layer[id] = L_CUTOUT; return this; }
        B repl() { replaceable[id] = true; return this; }
        B grav() { gravity[id] = true; return this; }
        B tint(int t) { tint[id] = t; return this; }
        B nonSolid() { solid[id] = false; return this; }
        B rend(int r) { render[id] = r; return this; }
    }

    static B def(int id, String n) {
        name[id] = n;
        exists[id] = true;
        solid[id] = true; opaque[id] = true; render[id] = R_CUBE; layer[id] = L_SOLID; opacity[id] = 15;
        hardness[id] = 1; harvest[id] = -1;
        return new B(id);
    }

    static final int[] grassSide = new int[256];
    public static void init() {
        name[AIR] = "Воздух"; render[AIR] = R_NONE; replaceable[AIR] = true;
        def(STONE, "Камень").tex("stone").h(1.5f).tool(T_PICK, 0);
        def(GRASS, "Блок травы").tex("grass_block_top", "dirt", "grass_block_side").h(0.6f).tool(T_SHOVEL).tint(TINT_GRASS);
        def(DIRT, "Земля").tex("dirt").h(0.5f).tool(T_SHOVEL);
        def(COBBLESTONE, "Булыжник").tex("cobblestone").h(2).tool(T_PICK, 0);
        def(OAK_PLANKS, "Дубовые доски").tex("oak_planks").h(2).tool(T_AXE);
        def(BEDROCK, "Бедрок").tex("bedrock").h(-1);
        def(WATER, "Вода").tex("water_still").rend(R_LIQUID).translucent(2).nonSolid().repl().tint(TINT_WATER).h(100);
        def(LAVA, "Лава").tex("lava_still").rend(R_LIQUID).nonSolid().repl().light(15).h(100);
        opaque[LAVA] = false; opacity[LAVA] = 15; layer[LAVA] = L_SOLID;
        def(SAND, "Песок").tex("sand").h(0.5f).tool(T_SHOVEL).grav();
        def(GRAVEL, "Гравий").tex("gravel").h(0.6f).tool(T_SHOVEL).grav();
        def(GOLD_ORE, "Золотая руда").tex("gold_ore").h(3).tool(T_PICK, 2);
        def(IRON_ORE, "Железная руда").tex("iron_ore").h(3).tool(T_PICK, 1);
        def(COAL_ORE, "Угольная руда").tex("coal_ore").h(3).tool(T_PICK, 0);
        def(OAK_LOG, "Дубовое бревно").tex("oak_log_top", "oak_log_top", "oak_log").h(2).tool(T_AXE);
        def(OAK_LEAVES, "Дубовая листва").tex("oak_leaves").h(0.2f).cutout().tint(TINT_FOLIAGE);
        def(GLASS, "Стекло").tex("glass").h(0.3f).transparent();
        def(LAPIS_ORE, "Лазуритовая руда").tex("lapis_ore").h(3).tool(T_PICK, 1);
        def(SANDSTONE, "Песчаник").tex("sandstone_top", "sandstone_bottom", "sandstone").h(0.8f).tool(T_PICK, 0);
        def(WOOL, "Белая шерсть").tex("white_wool").h(0.8f);
        def(GOLD_BLOCK, "Золотой блок").tex("gold_block").h(3).tool(T_PICK, 2);
        def(IRON_BLOCK, "Железный блок").tex("iron_block").h(5).tool(T_PICK, 1);
        def(BRICKS, "Кирпичи").tex("bricks").h(2).tool(T_PICK, 0);
        def(BOOKSHELF, "Книжная полка").tex("oak_planks", "oak_planks", "bookshelf").h(1.5f).tool(T_AXE);
        def(MOSSY_COBBLE, "Замшелый булыжник").tex("mossy_cobblestone").h(2).tool(T_PICK, 0);
        def(OBSIDIAN, "Обсидиан").tex("obsidian").h(50).tool(T_PICK, 3);
        def(TORCH, "Факел").tex("torch").rend(R_TORCH).nonSolid().transparent().light(14).h(0);
        def(CHEST, "Сундук").tex("chest_top", "chest_top", "chest_side").front("chest_front").rend(R_CHEST).h(2.5f).tool(T_AXE);
        opaque[CHEST] = false; opacity[CHEST] = 0;
        def(DIAMOND_ORE, "Алмазная руда").tex("diamond_ore").h(3).tool(T_PICK, 2);
        def(DIAMOND_BLOCK, "Алмазный блок").tex("diamond_block").h(5).tool(T_PICK, 2);
        def(CRAFTING_TABLE, "Верстак").tex("crafting_table_top", "oak_planks", "crafting_table_side").front("crafting_table_front").h(2.5f).tool(T_AXE);
        def(FURNACE, "Печь").tex("furnace_top", "furnace_top", "furnace_side").front("furnace_front").h(3.5f).tool(T_PICK, 0);
        def(LIT_FURNACE, "Горящая печь").tex("furnace_top", "furnace_top", "furnace_side").front("furnace_front_on").h(3.5f).tool(T_PICK, 0).light(13);
        def(REDSTONE_ORE, "Редстоуновая руда").tex("redstone_ore").h(3).tool(T_PICK, 2);
        def(ICE, "Лёд").tex("ice").h(0.5f).translucent(2).tool(T_PICK);
        def(SNOW_BLOCK, "Снег").tex("snow").h(0.2f).tool(T_SHOVEL, 0);
        def(CACTUS, "Кактус").tex("cactus_top", "cactus_bottom", "cactus_side").rend(R_CACTUS).h(0.4f).cutout();
        opacity[CACTUS] = 0;
        def(CLAY, "Глина").tex("clay").h(0.6f).tool(T_SHOVEL);
        def(SHORT_GRASS, "Трава").tex("short_grass").cross().repl().tint(TINT_GRASS).h(0);
        def(DANDELION, "Одуванчик").tex("dandelion").cross().h(0);
        def(POPPY, "Мак").tex("poppy").cross().h(0);
        def(BIRCH_LOG, "Берёзовое бревно").tex("birch_log_top", "birch_log_top", "birch_log").h(2).tool(T_AXE);
        def(BIRCH_LEAVES, "Берёзовая листва").tex("birch_leaves").h(0.2f).cutout().tint(TINT_BIRCH);
        def(SPRUCE_LOG, "Еловое бревно").tex("spruce_log_top", "spruce_log_top", "spruce_log").h(2).tool(T_AXE);
        def(SPRUCE_LEAVES, "Еловая хвоя").tex("spruce_leaves").h(0.2f).cutout().tint(TINT_SPRUCE);
        def(BIRCH_PLANKS, "Берёзовые доски").tex("birch_planks").h(2).tool(T_AXE);
        def(SPRUCE_PLANKS, "Еловые доски").tex("spruce_planks").h(2).tool(T_AXE);
        def(GLOWSTONE, "Светокамень").tex("glowstone").h(0.3f).light(15).transparent();
        layer[GLOWSTONE] = L_SOLID; opaque[GLOWSTONE] = true; opacity[GLOWSTONE] = 15;
        def(STONE_BRICKS, "Каменные кирпичи").tex("stone_bricks").h(1.5f).tool(T_PICK, 0);
        def(SNOWY_GRASS, "Заснеженный дёрн").tex("snow", "dirt", "grass_block_snow").h(0.6f).tool(T_SHOVEL);
        def(DEAD_BUSH, "Мёртвый куст").tex("dead_bush").cross().repl().h(0);
        def(SUGAR_CANE, "Сахарный тростник").tex("sugar_cane").cross().h(0);
        def(PUMPKIN, "Тыква").tex("pumpkin_top", "pumpkin_top", "pumpkin_side").h(1).tool(T_AXE);
        def(COAL_BLOCK, "Угольный блок").tex("coal_block").h(5).tool(T_PICK, 0);
        def(OAK_SAPLING, "Саженец дуба").tex("oak_sapling").cross().h(0);
        def(LAPIS_BLOCK, "Лазуритовый блок").tex("lapis_block").h(3).tool(T_PICK, 1);
        def(JUKEBOX, "Проигрыватель").tex("jukebox_top", "jukebox_side", "jukebox_side").h(2).tool(T_AXE);
        def(NETHERRACK, "Незерак").tex("netherrack").h(0.4f).tool(T_PICK, 0);
        def(SOUL_SAND, "Песок душ").tex("soul_sand").h(0.5f).tool(T_SHOVEL);
        def(NETHER_QUARTZ_ORE, "Незер-кварцевая руда").tex("nether_quartz_ore").h(3.0f).tool(T_PICK, 0);
        def(NETHER_PORTAL, "Портал в Нижний мир").tex("nether_portal").rend(R_PORTAL).translucent(0).nonSolid().light(11).h(-1);
        def(FIRE, "Огонь").tex("fire_0").front("fire_1").rend(R_FIRE).nonSolid().transparent().repl().light(15).h(0);
        facing[FIRE] = false;
        def(CYAN_WOOL, "Бирюзовая шерсть").tex("cyan_wool").h(0.8f);
        def(OAK_SIGN, "Дубовая табличка").tex("oak_planks").rend(R_SIGN).nonSolid().transparent().h(1.0f).tool(T_AXE);
        key[OAK_SIGN] = "oak_sign";
        def(CAKE, "Торт").tex("cake_top", "cake_bottom", "cake_side").front("cake_inner").rend(R_CAKE).transparent().h(0.5f);
        facing[CAKE] = false;
        key[CAKE] = "cake";

        // 9 Villager Workstation Blocks
        def(COMPOSTER, "Компостер").tex("composter_compost", "composter_bottom", "composter_side").rend(R_COMPOSTER).transparent().h(0.6f).tool(T_AXE);
        key[COMPOSTER] = "composter";
        def(LECTERN, "Кафедра").tex("lectern_top", "oak_planks", "lectern_sides").rend(R_LECTERN).transparent().h(2.5f).tool(T_AXE);
        facing[LECTERN] = true;
        key[LECTERN] = "lectern";
        def(BLAST_FURNACE, "Плавильная печь").tex("blast_furnace_top", "blast_furnace_top", "blast_furnace_side").front("blast_furnace_front").h(3.5f).tool(T_PICK, 0);
        key[BLAST_FURNACE] = "blast_furnace";
        def(LIT_BLAST_FURNACE, "Горящая плавильная печь").tex("blast_furnace_top", "blast_furnace_top", "blast_furnace_side").front("blast_furnace_front_on").h(3.5f).tool(T_PICK, 0).light(13);
        key[LIT_BLAST_FURNACE] = "lit_blast_furnace";
        def(GRINDSTONE, "Точило").tex("grindstone_side", "oak_planks", "grindstone_side").rend(R_GRINDSTONE).transparent().h(2.0f).tool(T_PICK, 0);
        facing[GRINDSTONE] = true;
        key[GRINDSTONE] = "grindstone";
        def(SMITHING_TABLE, "Стол кузнеца").tex("smithing_table_top", "oak_planks", "smithing_table_side").front("smithing_table_front").h(2.5f).tool(T_AXE);
        key[SMITHING_TABLE] = "smithing_table";
        def(FLETCHING_TABLE, "Стол лучника").tex("fletching_table_top", "oak_planks", "fletching_table_side").front("fletching_table_front").h(2.5f).tool(T_AXE);
        key[FLETCHING_TABLE] = "fletching_table";
        def(SMOKER, "Коптильня").tex("smoker_top", "smoker_bottom", "smoker_side").front("smoker_front").h(3.5f).tool(T_PICK, 0);
        key[SMOKER] = "smoker";
        def(LIT_SMOKER, "Горящая коптильня").tex("smoker_top", "smoker_bottom", "smoker_side").front("smoker_front_on").h(3.5f).tool(T_PICK, 0).light(13);
        key[LIT_SMOKER] = "lit_smoker";
        def(BREWING_STAND, "Зельеварка").tex("brewing_stand").rend(R_BREWING_STAND).transparent().light(1).h(0.5f).tool(T_PICK, 0);
        key[BREWING_STAND] = "brewing_stand";
        def(STONECUTTER, "Камнерез").tex("stonecutter_top", "stonecutter_bottom", "stonecutter_side").rend(R_STONECUTTER).transparent().h(3.5f).tool(T_PICK, 0);
        facing[STONECUTTER] = true;
        key[STONECUTTER] = "stonecutter";

        // Village Architecture, Road, Bell, Door, Bed, Lanterns, Barrel & Crops
        def(DIRT_PATH, "Тропинка").tex("dirt_path_top", "dirt", "dirt_path_side").rend(R_DIRT_PATH).h(0.65f).tool(T_SHOVEL);
        opaque[DIRT_PATH] = false;
        key[DIRT_PATH] = "dirt_path";
        def(BELL, "Колокол").tex("bell_top", "bell_bottom", "bell_side").rend(R_BELL).transparent().h(5.0f).tool(T_PICK, 0);
        facing[BELL] = true;
        key[BELL] = "bell";
        def(LANTERN, "Фонарь").tex("lantern").rend(R_LANTERN).transparent().light(15).h(3.5f).tool(T_PICK, 0);
        key[LANTERN] = "lantern";
        def(SOUL_LANTERN, "Фонарь душ").tex("soul_lantern").rend(R_LANTERN).transparent().light(10).h(3.5f).tool(T_PICK, 0);
        key[SOUL_LANTERN] = "soul_lantern";
        def(BARREL, "Бочка").tex("barrel_top", "barrel_bottom", "barrel_side").h(2.5f).tool(T_AXE);
        key[BARREL] = "barrel";
        def(CHISELED_STONE_BRICKS, "Резной каменный кирпич").tex("chiseled_stone_bricks").h(1.5f).tool(T_PICK, 0);
        def(QUARTZ_BLOCK, "Кварцевый блок").tex("quartz_block_top", "quartz_block_bottom", "quartz_block_side").h(0.8f).tool(T_PICK, 0);
        key[QUARTZ_BLOCK] = "quartz_block";
        def(TERRACOTTA, "Терракота").tex("terracotta").h(1.25f).tool(T_PICK, 0);
        def(ACACIA_PLANKS, "Акациевые доски").tex("acacia_planks").h(2).tool(T_AXE);
        def(ACACIA_LOG, "Акациевое бревно").tex("acacia_log_top", "acacia_log_top", "acacia_log").h(2).tool(T_AXE);
        key[ACACIA_LOG] = "acacia_log";
        def(HAY_BLOCK, "Сноп сена").tex("hay_block_top", "hay_block_top", "hay_block_side").h(0.5f);
        key[HAY_BLOCK] = "hay_block";
        def(FARMLAND, "Пашня").tex("farmland_moist", "dirt", "dirt").h(0.6f).tool(T_SHOVEL);
        key[FARMLAND] = "farmland";
        def(WHEAT_CROP, "Пшеница (посев)").tex("wheat_stage7").cross().h(0);
        key[WHEAT_CROP] = "wheat_crop";
        def(CARROT_CROP, "Морковь (посев)").tex("carrots_stage3").cross().h(0);
        key[CARROT_CROP] = "carrot_crop";
        def(POTATO_CROP, "Картофель (посев)").tex("potatoes_stage3").cross().h(0);
        key[POTATO_CROP] = "potato_crop";
        def(OAK_DOOR, "Дубовая дверь").tex("oak_door_top", "oak_door_bottom", "oak_door_bottom").front("oak_door_top").rend(R_DOOR).transparent().h(3.0f).tool(T_AXE);
        facing[OAK_DOOR] = false;
        key[OAK_DOOR] = "oak_door";
        def(RED_BED, "Красная кровать").tex("red_wool", "oak_planks", "red_wool").rend(R_BED).transparent().h(0.2f);
        facing[RED_BED] = true;
        key[RED_BED] = "red_bed";
        icon[GRASS] = tex[GRASS][2];

        // Extra sub-model atlas tiles
        texComposterTop = Textures.get("block/composter_top");
        texComposterReady = Textures.get("block/composter_ready");
        texLecternBase = Textures.get("block/lectern_base");
        texLecternFront = Textures.get("block/lectern_front");
        texGrindstonePivot = Textures.get("block/grindstone_pivot");
        texGrindstoneRound = Textures.get("block/grindstone_round");
        texStonecutterSaw = Textures.get("block/stonecutter_saw");
        texBrewingBase = Textures.get("block/brewing_stand_base");
        texChain = Textures.get("block/chain");
        texBarrelOpen = Textures.get("block/barrel_top_open");
        texChiseledBookshelfOcc = Textures.get("block/chiseled_bookshelf_occupied");
        texCarvedPumpkin = Textures.get("block/carved_pumpkin");
        texEndPortalEye = Textures.get("block/end_portal_frame_eye");

        // 1.21.1 Caves & Ores blocks (93..116)
        def(DEEPSLATE, "Глубинный сланец").tex("deepslate_top", "deepslate_top", "deepslate").h(3.0f).tool(T_PICK, 0);
        key[DEEPSLATE] = "deepslate";
        def(COBBLED_DEEPSLATE, "Колотый глубинный сланец").tex("cobbled_deepslate").h(3.5f).tool(T_PICK, 0);
        def(TUFF, "Туф").tex("tuff").h(1.5f).tool(T_PICK, 0);
        def(GRANITE, "Гранит").tex("granite").h(1.5f).tool(T_PICK, 0);
        def(DIORITE, "Диорит").tex("diorite").h(1.5f).tool(T_PICK, 0);
        def(ANDESITE, "Андезит").tex("andesite").h(1.5f).tool(T_PICK, 0);
        def(DRIPSTONE_BLOCK, "Натёчный камень").tex("dripstone_block").h(1.5f).tool(T_PICK, 0);
        def(COPPER_ORE, "Медная руда").tex("copper_ore").h(3.0f).tool(T_PICK, 1);
        def(EMERALD_ORE, "Изумрудная руда").tex("emerald_ore").h(3.0f).tool(T_PICK, 2);
        def(DEEPSLATE_COAL_ORE, "Глубинная угольная руда").tex("deepslate_coal_ore").h(4.5f).tool(T_PICK, 0);
        def(DEEPSLATE_COPPER_ORE, "Глубинная медная руда").tex("deepslate_copper_ore").h(4.5f).tool(T_PICK, 1);
        def(DEEPSLATE_IRON_ORE, "Глубинная железная руда").tex("deepslate_iron_ore").h(4.5f).tool(T_PICK, 1);
        def(DEEPSLATE_GOLD_ORE, "Глубинная золотая руда").tex("deepslate_gold_ore").h(4.5f).tool(T_PICK, 2);
        def(DEEPSLATE_REDSTONE_ORE, "Глубинная редстоуновая руда").tex("deepslate_redstone_ore").h(4.5f).tool(T_PICK, 2);
        def(DEEPSLATE_LAPIS_ORE, "Глубинная лазуритовая руда").tex("deepslate_lapis_ore").h(4.5f).tool(T_PICK, 1);
        def(DEEPSLATE_DIAMOND_ORE, "Глубинная алмазная руда").tex("deepslate_diamond_ore").h(4.5f).tool(T_PICK, 2);
        def(DEEPSLATE_EMERALD_ORE, "Глубинная изумрудная руда").tex("deepslate_emerald_ore").h(4.5f).tool(T_PICK, 2);
        def(RAW_COPPER_BLOCK, "Блок рудной меди").tex("raw_copper_block").h(5.0f).tool(T_PICK, 1);
        def(RAW_IRON_BLOCK, "Блок рудного железа").tex("raw_iron_block").h(5.0f).tool(T_PICK, 1);
        def(RAW_GOLD_BLOCK, "Блок рудного золота").tex("raw_gold_block").h(5.0f).tool(T_PICK, 2);
        def(COPPER_BLOCK, "Медный блок").tex("copper_block").h(3.0f).tool(T_PICK, 1);
        def(EMERALD_BLOCK, "Изумрудный блок").tex("emerald_block").h(5.0f).tool(T_PICK, 2);
        def(NETHER_GOLD_ORE, "Незерская золотая руда").tex("nether_gold_ore").h(3.0f).tool(T_PICK, 0);
        def(ANCIENT_DEBRIS, "Древние обломки").tex("ancient_debris_top", "ancient_debris_top", "ancient_debris_side").h(30.0f).tool(T_PICK, 3);
        key[ANCIENT_DEBRIS] = "ancient_debris";

        // 1.21.1 End, Nether & Overworld Biomes (117..164)
        def(END_STONE, "Эндерняк").tex("end_stone").h(3.0f).tool(T_PICK, 0);
        def(END_STONE_BRICKS, "Кирпичи из эндерняка").tex("end_stone_bricks").h(3.0f).tool(T_PICK, 0);
        def(END_PORTAL_FRAME, "Рамка портала в Энд").tex("end_portal_frame_top", "end_stone", "end_portal_frame_side").rend(R_END_PORTAL_FRAME).transparent().light(1).h(-1);
        key[END_PORTAL_FRAME] = "end_portal_frame";
        def(END_PORTAL, "Портал в Энд").tex("obsidian").rend(R_END_PORTAL).nonSolid().translucent(0).light(15).h(-1);
        key[END_PORTAL] = "end_portal";
        def(END_GATEWAY, "Врата Энда").tex("obsidian").nonSolid().light(15).h(-1);
        key[END_GATEWAY] = "end_gateway";
        def(PURPUR_BLOCK, "Пурпур").tex("purpur_block").h(1.5f).tool(T_PICK, 0);
        def(PURPUR_PILLAR, "Пурпуровый пилон").tex("purpur_pillar_top", "purpur_pillar_top", "purpur_pillar").h(1.5f).tool(T_PICK, 0);
        key[PURPUR_PILLAR] = "purpur_pillar";
        def(CHORUS_PLANT, "Хоруc").tex("chorus_plant").cutout().h(0.4f).tool(T_AXE);
        def(CHORUS_FLOWER, "Цветок хоруса").tex("chorus_flower").cutout().h(0.4f).tool(T_AXE);

        def(CRIMSON_NYLIUM, "Багровый нилий").tex("crimson_nylium", "netherrack", "crimson_nylium_side").h(0.4f).tool(T_PICK, 0);
        key[CRIMSON_NYLIUM] = "crimson_nylium";
        def(WARPED_NYLIUM, "Искажённый нилий").tex("warped_nylium", "netherrack", "warped_nylium_side").h(0.4f).tool(T_PICK, 0);
        key[WARPED_NYLIUM] = "warped_nylium";
        def(CRIMSON_STEM, "Багровый стебель").tex("crimson_stem_top", "crimson_stem_top", "crimson_stem").h(2.0f).tool(T_AXE);
        key[CRIMSON_STEM] = "crimson_stem";
        def(WARPED_STEM, "Искажённый стебель").tex("warped_stem_top", "warped_stem_top", "warped_stem").h(2.0f).tool(T_AXE);
        key[WARPED_STEM] = "warped_stem";
        def(NETHER_WART_BLOCK, "Блок незерского нароста").tex("nether_wart_block").h(1.0f);
        def(WARPED_WART_BLOCK, "Блок искажённого нароста").tex("warped_wart_block").h(1.0f);
        def(SHROOMLIGHT, "Грибосвет").tex("shroomlight").h(1.0f).light(15);
        def(SOUL_SOIL, "Почва душ").tex("soul_soil").h(0.5f).tool(T_SHOVEL);
        def(BASALT, "Базальт").tex("basalt_top", "basalt_top", "basalt_side").h(1.25f).tool(T_PICK, 0);
        key[BASALT] = "basalt";
        def(BLACKSTONE, "Чернит").tex("blackstone_top", "blackstone_top", "blackstone").h(1.5f).tool(T_PICK, 0);
        key[BLACKSTONE] = "blackstone";
        def(MAGMA_BLOCK, "Блок магмы").tex("magma").h(0.5f).tool(T_PICK, 0).light(3);
        key[MAGMA_BLOCK] = "magma_block";
        def(CRIMSON_FUNGUS, "Багровый гриб").tex("crimson_fungus").cross().h(0);
        def(WARPED_FUNGUS, "Искажённый гриб").tex("warped_fungus").cross().h(0);
        def(NETHER_BRICKS, "Незерские кирпичи").tex("nether_bricks").h(2.0f).tool(T_PICK, 0);

        def(DARK_OAK_LOG, "Бревно тёмного дуба").tex("dark_oak_log_top", "dark_oak_log_top", "dark_oak_log").h(2).tool(T_AXE);
        key[DARK_OAK_LOG] = "dark_oak_log";
        def(DARK_OAK_LEAVES, "Листва тёмного дуба").tex("dark_oak_leaves").h(0.2f).cutout().tint(TINT_FOLIAGE);
        def(JUNGLE_LOG, "Бревно тропического дерева").tex("jungle_log_top", "jungle_log_top", "jungle_log").h(2).tool(T_AXE);
        key[JUNGLE_LOG] = "jungle_log";
        def(JUNGLE_LEAVES, "Листва тропического дерева").tex("jungle_leaves").h(0.2f).cutout().tint(TINT_FOLIAGE);
        def(CHERRY_LOG, "Бревно вишни").tex("cherry_log_top", "cherry_log_top", "cherry_log").h(2).tool(T_AXE);
        key[CHERRY_LOG] = "cherry_log";
        def(CHERRY_LEAVES, "Листва вишни").tex("cherry_leaves").h(0.2f).cutout();
        def(ACACIA_LEAVES, "Листва акации").tex("acacia_leaves").h(0.2f).cutout().tint(TINT_FOLIAGE);
        def(MANGROVE_LOG, "Бревно мангрового дерева").tex("mangrove_log_top", "mangrove_log_top", "mangrove_log").h(2).tool(T_AXE);
        key[MANGROVE_LOG] = "mangrove_log";
        def(MANGROVE_LEAVES, "Листва мангрового дерева").tex("mangrove_leaves").h(0.2f).cutout().tint(TINT_FOLIAGE);
        def(MUD, "Грязь").tex("mud").h(0.5f).tool(T_SHOVEL);
        def(MYCELIUM, "Мицелий").tex("mycelium_top", "dirt", "mycelium_side").h(0.6f).tool(T_SHOVEL);
        key[MYCELIUM] = "mycelium";
        def(RED_MUSHROOM_BLOCK, "Блок красного гриба").tex("red_mushroom_block").h(0.2f).tool(T_AXE);
        def(BROWN_MUSHROOM_BLOCK, "Блок коричневого гриба").tex("brown_mushroom_block").h(0.2f).tool(T_AXE);
        def(MUSHROOM_STEM, "Ножка гриба").tex("mushroom_stem").h(0.2f).tool(T_AXE);
        def(PODZOL, "Подзол").tex("podzol_top", "dirt", "podzol_side").h(0.5f).tool(T_SHOVEL);
        key[PODZOL] = "podzol";
        def(PACKED_ICE, "Плотный лёд").tex("packed_ice").h(0.5f).tool(T_PICK);
        def(BLUE_ICE, "Синий лёд").tex("blue_ice").h(2.8f).tool(T_PICK);
        def(CALCITE, "Кальцит").tex("calcite").h(0.75f).tool(T_PICK, 0);
        def(RED_SAND, "Красный песок").tex("red_sand").h(0.5f).tool(T_SHOVEL).grav();
        def(ORANGE_TERRACOTTA, "Оранжевая терракота").tex("orange_terracotta").h(1.25f).tool(T_PICK, 0);
        def(YELLOW_TERRACOTTA, "Жёлтая терракота").tex("yellow_terracotta").h(1.25f).tool(T_PICK, 0);
        def(RED_TERRACOTTA, "Красная терракота").tex("red_terracotta").h(1.25f).tool(T_PICK, 0);
        def(MOSS_BLOCK, "Блок мха").tex("moss_block").h(0.1f);
        def(SCULK, "Скалк").tex("sculk").h(0.2f);
        def(LILY_PAD, "Кувшинка").tex("lily_pad").rend(R_LILY_PAD).nonSolid().cutout().tint(TINT_FOLIAGE).h(0);
        key[LILY_PAD] = "lily_pad";
        def(IRON_BARS, "Железные прутья").tex("iron_bars").rend(R_IRON_BARS).transparent().h(5.0f).tool(T_PICK, 0);
        key[IRON_BARS] = "iron_bars";

        // Stage 1 Redstone Components & Consumers (166..181)
        def(REDSTONE_BLOCK, "Редстоуновый блок").tex("redstone_block").h(5.0f).tool(T_PICK, 0);
        key[REDSTONE_BLOCK] = "redstone_block";
        def(LEVER, "Рычаг").tex("lever").rend(R_LEVER).nonSolid().transparent().h(0.5f);
        key[LEVER] = "lever";
        def(STONE_BUTTON, "Каменная кнопка").tex("stone").rend(R_BUTTON).nonSolid().transparent().h(0.5f).tool(T_PICK, 0);
        key[STONE_BUTTON] = "stone_button";
        def(OAK_BUTTON, "Дубовая кнопка").tex("oak_planks").rend(R_BUTTON).nonSolid().transparent().h(0.5f).tool(T_AXE);
        key[OAK_BUTTON] = "oak_button";
        def(REDSTONE_WIRE, "Редстоуновая пыль").tex("redstone_dust_dot").rend(R_REDSTONE_WIRE).nonSolid().transparent().h(0);
        key[REDSTONE_WIRE] = "redstone_wire";
        def(REDSTONE_TORCH, "Редстоуновый факел").tex("redstone_torch").rend(R_REDSTONE_TORCH).nonSolid().transparent().light(7).h(0);
        key[REDSTONE_TORCH] = "redstone_torch";
        def(REDSTONE_TORCH_OFF, "Потухший редстоуновый факел").tex("redstone_torch_off").rend(R_REDSTONE_TORCH).nonSolid().transparent().h(0);
        key[REDSTONE_TORCH_OFF] = "redstone_torch_off";
        def(REPEATER, "Редстоуновый повторитель").tex("repeater").rend(R_REPEATER).nonSolid().transparent().h(0);
        key[REPEATER] = "repeater";
        def(REPEATER_ON, "Активный повторитель").tex("repeater_on").rend(R_REPEATER).nonSolid().transparent().light(7).h(0);
        key[REPEATER_ON] = "repeater_on";
        def(REDSTONE_LAMP, "Редстоуновая лампа").tex("redstone_lamp").h(0.3f);
        key[REDSTONE_LAMP] = "redstone_lamp";
        def(LIT_REDSTONE_LAMP, "Горящая редстоуновая лампа").tex("redstone_lamp_on").light(15).h(0.3f);
        key[LIT_REDSTONE_LAMP] = "lit_redstone_lamp";
        def(IRON_DOOR, "Железная дверь").tex("iron_door_top", "iron_door_bottom", "iron_door_bottom").front("iron_door_top").rend(R_DOOR).transparent().h(5.0f).tool(T_PICK, 0);
        facing[IRON_DOOR] = false;
        key[IRON_DOOR] = "iron_door";
        def(OAK_TRAPDOOR, "Дубовый люк").tex("oak_trapdoor").rend(R_TRAPDOOR).transparent().h(3.0f).tool(T_AXE);
        key[OAK_TRAPDOOR] = "oak_trapdoor";
        def(IRON_TRAPDOOR, "Железный люк").tex("iron_trapdoor").rend(R_TRAPDOOR).transparent().h(5.0f).tool(T_PICK, 0);
        key[IRON_TRAPDOOR] = "iron_trapdoor";
        def(TNT, "Динамит").tex("tnt_top", "tnt_bottom", "tnt_side").h(0);
        key[TNT] = "tnt";
        def(STONE_PRESSURE_PLATE, "Каменная нажимная плита").tex("stone").rend(R_PRESSURE_PLATE).nonSolid().transparent().h(0.5f).tool(T_PICK, 0);
        key[STONE_PRESSURE_PLATE] = "stone_pressure_plate";

        // WorldGen Part 2 Blocks (182..215)
        def(SMOOTH_BASALT, "Гладкий базальт").tex("smooth_basalt").h(1.25f).tool(T_PICK, 0);
        key[SMOOTH_BASALT] = "smooth_basalt";
        def(AMETHYST_BLOCK, "Аметистовый блок").tex("amethyst_block").h(1.5f).tool(T_PICK, 0);
        key[AMETHYST_BLOCK] = "amethyst_block";
        def(BUDDING_AMETHYST, "Цветущий аметист").tex("budding_amethyst").h(1.5f).tool(T_PICK, 0);
        key[BUDDING_AMETHYST] = "budding_amethyst";
        def(AMETHYST_CLUSTER, "Аметистовая друза").tex("amethyst_cluster").cross().light(5).h(1.5f).tool(T_PICK, 0);
        key[AMETHYST_CLUSTER] = "amethyst_cluster";
        def(CRYING_OBSIDIAN, "Плачущий обсидиан").tex("crying_obsidian").light(10).h(50.0f).tool(T_PICK, 3);
        key[CRYING_OBSIDIAN] = "crying_obsidian";
        def(SPAWNER, "Спаунер").tex("spawner").transparent().h(5.0f).tool(T_PICK, 0);
        key[SPAWNER] = "spawner";
        def(COBWEB, "Паутина").tex("cobweb").cross().h(4.0f);
        key[COBWEB] = "cobweb";
        def(RAIL, "Рельсы").tex("rail").rend(R_RAIL).nonSolid().transparent().h(0.7f).tool(T_PICK, 0);
        key[RAIL] = "rail";
        def(OAK_FENCE, "Дубовый забор").tex("oak_planks").rend(R_FENCE).transparent().h(2.0f).tool(T_AXE);
        key[OAK_FENCE] = "oak_fence";
        def(LADDER, "Лестница").tex("ladder").rend(R_LADDER).nonSolid().transparent().h(0.4f).tool(T_AXE);
        key[LADDER] = "ladder";
        def(VINE, "Лиана").tex("vine").rend(R_VINE).nonSolid().cutout().tint(TINT_FOLIAGE).h(0.2f).tool(T_AXE);
        key[VINE] = "vine";
        def(GLOW_LICHEN, "Светящийся лишайник").tex("glow_lichen").rend(R_GLOW_LICHEN).nonSolid().cutout().light(7).h(0.2f);
        key[GLOW_LICHEN] = "glow_lichen";
        def(POINTED_DRIPSTONE, "Капельник").tex("pointed_dripstone_down_tip").rend(R_DRIPSTONE).cutout().h(1.5f).tool(T_PICK, 0);
        key[POINTED_DRIPSTONE] = "pointed_dripstone";
        def(CAVE_VINES, "Пещерная лоза").tex("cave_vines").rend(R_CAVE_VINES).nonSolid().cutout().h(0);
        key[CAVE_VINES] = "cave_vines";
        def(AZALEA, "Азалия").tex("azalea_top", "azalea_plant", "azalea_side").rend(R_AZALEA).cutout().h(0);
        key[AZALEA] = "azalea";
        def(PINK_PETALS, "Розовые лепестки").tex("pink_petals").rend(R_LILY_PAD).nonSolid().cutout().h(0);
        key[PINK_PETALS] = "pink_petals";
        def(MANGROVE_ROOTS, "Корни мангрового дерева").tex("mangrove_roots_top", "mangrove_roots_top", "mangrove_roots_side").transparent().h(0.7f).tool(T_AXE);
        key[MANGROVE_ROOTS] = "mangrove_roots";
        def(MUDDY_MANGROVE_ROOTS, "Грязные корни мангров").tex("muddy_mangrove_roots_top", "muddy_mangrove_roots_top", "muddy_mangrove_roots_side").h(0.7f).tool(T_SHOVEL);
        key[MUDDY_MANGROVE_ROOTS] = "muddy_mangrove_roots";
        def(SCULK_CATALYST, "Скалк-катализатор").tex("sculk_catalyst_top", "sculk_catalyst_bottom", "sculk_catalyst_side").light(6).h(3.0f);
        key[SCULK_CATALYST] = "sculk_catalyst";
        def(SCULK_SENSOR, "Скалк-сенсор").tex("sculk_sensor_top", "sculk_sensor_bottom", "sculk_sensor_side").rend(R_SCULK_SLAB).transparent().light(1).h(1.5f);
        key[SCULK_SENSOR] = "sculk_sensor";
        def(SCULK_SHRIEKER, "Скалк-крикун").tex("sculk_shrieker_top", "sculk_shrieker_bottom", "sculk_shrieker_side").rend(R_SCULK_SLAB).transparent().h(3.0f);
        key[SCULK_SHRIEKER] = "sculk_shrieker";
        def(SWEET_BERRY_BUSH, "Куст сладких ягод").tex("sweet_berry_bush_stage3").cross().h(0);
        key[SWEET_BERRY_BUSH] = "sweet_berry_bush";
        def(MELON, "Арбуз").tex("melon_top", "melon_top", "melon_side").h(1.0f).tool(T_AXE);
        key[MELON] = "melon";
        def(TALL_GRASS, "Высокая трава").tex("tall_grass_bottom").rend(R_TALL_GRASS).nonSolid().cutout().repl().tint(TINT_GRASS).h(0);
        key[TALL_GRASS] = "tall_grass";
        def(FERN, "Папоротник").tex("fern").cross().repl().tint(TINT_GRASS).h(0);
        key[FERN] = "fern";
        def(CORNFLOWER, "Василёк").tex("cornflower").cross().h(0);
        key[CORNFLOWER] = "cornflower";
        def(OXEYE_DAISY, "Ромашка").tex("oxeye_daisy").cross().h(0);
        key[OXEYE_DAISY] = "oxeye_daisy";
        def(SEAGRASS, "Морская трава (блок)").tex("seagrass").cross().repl().h(0);
        key[SEAGRASS] = "seagrass_block";
        def(KELP, "Ламинария (блок)").tex("kelp").cross().repl().h(0);
        key[KELP] = "kelp_block";
        def(BLUE_TERRACOTTA, "Синяя терракота").tex("blue_terracotta").h(1.25f).tool(T_PICK, 0);
        key[BLUE_TERRACOTTA] = "blue_terracotta";
        def(CHISELED_SANDSTONE, "Резной песчаник").tex("sandstone_top", "sandstone_bottom", "chiseled_sandstone").h(0.8f).tool(T_PICK, 0);
        key[CHISELED_SANDSTONE] = "chiseled_sandstone";
        def(SMOOTH_SANDSTONE, "Гладкий песчаник").tex("sandstone_top").h(2.0f).tool(T_PICK, 0);
        key[SMOOTH_SANDSTONE] = "smooth_sandstone";
        def(BEE_NEST, "Пчелиное гнездо").tex("bee_nest_top", "bee_nest_bottom", "bee_nest_side").front("bee_nest_front").h(0.3f).tool(T_AXE);
        key[BEE_NEST] = "bee_nest";
        def(SUSPICIOUS_SAND, "Подозрительный песок").tex("suspicious_sand_0").grav().h(0.25f).tool(T_SHOVEL);
        key[SUSPICIOUS_SAND] = "suspicious_sand";
        def(ANVIL, "Наковальня").tex("anvil_top", "anvil", "anvil").rend(R_ANVIL).cutout().grav().h(5.0f).tool(T_PICK, 0);
        key[ANVIL] = "anvil";
        def(CHIPPED_ANVIL, "Потрескавшаяся наковальня").tex("chipped_anvil_top", "anvil", "anvil").rend(R_ANVIL).cutout().grav().h(5.0f).tool(T_PICK, 0);
        key[CHIPPED_ANVIL] = "chipped_anvil";
        def(DAMAGED_ANVIL, "Повреждённая наковальня").tex("damaged_anvil_top", "anvil", "anvil").rend(R_ANVIL).cutout().grav().h(5.0f).tool(T_PICK, 0);
        key[DAMAGED_ANVIL] = "damaged_anvil";
        def(DRAGON_EGG, "Яйцо дракона").tex("dragon_egg").rend(R_DRAGON_EGG).cutout().grav().light(1).h(3.0f).tool(T_PICK, 0);
        key[DRAGON_EGG] = "dragon_egg";
        def(POWDER_SNOW, "Рыхлый снег").tex("powder_snow").nonSolid().cutout().h(0.25f);
        key[POWDER_SNOW] = "powder_snow";
        def(SNOW_LAYER, "Снег").tex("snow").rend(R_SNOW_LAYER).nonSolid().transparent().repl().h(0.1f).tool(T_SHOVEL);
        key[SNOW_BLOCK] = "snow_block";
        key[SNOW_LAYER] = "snow";
        def(COARSE_DIRT, "Каменистая земля").tex("coarse_dirt").h(0.5f).tool(T_SHOVEL);
        key[COARSE_DIRT] = "coarse_dirt";
        def(BROWN_TERRACOTTA, "Коричневая терракота").tex("brown_terracotta").h(1.25f).tool(T_PICK, 0);
        key[BROWN_TERRACOTTA] = "brown_terracotta";
        def(WHITE_TERRACOTTA, "Белая терракота").tex("white_terracotta").h(1.25f).tool(T_PICK, 0);
        key[WHITE_TERRACOTTA] = "white_terracotta";
        def(LIGHT_GRAY_TERRACOTTA, "Светло-серая терракота").tex("light_gray_terracotta").h(1.25f).tool(T_PICK, 0);
        key[LIGHT_GRAY_TERRACOTTA] = "light_gray_terracotta";
        def(WHITE_CONCRETE_POWDER, "Белый цемент").tex("white_concrete_powder").grav().h(0.5f).tool(T_SHOVEL);
        key[WHITE_CONCRETE_POWDER] = "white_concrete_powder";
        def(WHITE_CONCRETE, "Белый бетон").tex("white_concrete").h(1.8f).tool(T_PICK, 0);
        key[WHITE_CONCRETE] = "white_concrete";
        def(RED_CONCRETE_POWDER, "Красный цемент").tex("red_concrete_powder").grav().h(0.5f).tool(T_SHOVEL);
        key[RED_CONCRETE_POWDER] = "red_concrete_powder";
        def(RED_CONCRETE, "Красный бетон").tex("red_concrete").h(1.8f).tool(T_PICK, 0);
        key[RED_CONCRETE] = "red_concrete";
        def(BLUE_CONCRETE_POWDER, "Синий цемент").tex("blue_concrete_powder").grav().h(0.5f).tool(T_SHOVEL);
        key[BLUE_CONCRETE_POWDER] = "blue_concrete_powder";
        def(BLUE_CONCRETE, "Синий бетон").tex("blue_concrete").h(1.8f).tool(T_PICK, 0);
        key[BLUE_CONCRETE] = "blue_concrete";
        def(SLIME_BLOCK, "Блок слизи").tex("slime_block").transparent().h(0.0f);
        key[SLIME_BLOCK] = "slime_block";
        def(HONEY_BLOCK, "Блок мёда").tex("honey_block_top", "honey_block_bottom", "honey_block_side").transparent().h(0.0f);
        key[HONEY_BLOCK] = "honey_block";
        def(TARGET, "Мишень").tex("target_top", "target_top", "target_side").h(0.5f);
        key[TARGET] = "target";
        def(CAMPFIRE, "Костёр").tex("campfire_log_lit").rend(R_CAMPFIRE).cutout().light(15).h(2.0f).tool(T_AXE);
        key[CAMPFIRE] = "campfire";
        icon[CAMPFIRE] = Textures.get("item/campfire");
        def(SOUL_CAMPFIRE, "Костёр душ").tex("soul_campfire_log_lit").rend(R_CAMPFIRE).cutout().light(10).h(2.0f).tool(T_AXE);
        key[SOUL_CAMPFIRE] = "soul_campfire";
        icon[SOUL_CAMPFIRE] = Textures.get("item/soul_campfire");
        def(PISTON, "Поршень").tex("piston_top", "piston_bottom", "piston_side").rend(R_PISTON).transparent().h(1.5f).tool(T_PICK, 0);
        key[PISTON] = "piston";
        def(STICKY_PISTON, "Липкий поршень").tex("piston_top_sticky", "piston_bottom", "piston_side").rend(R_PISTON).transparent().h(1.5f).tool(T_PICK, 0);
        key[STICKY_PISTON] = "sticky_piston";
        def(PISTON_HEAD, "Головка поршня").tex("piston_top", "piston_top", "piston_side").rend(R_PISTON_HEAD).transparent().h(1.5f).tool(T_PICK, 0);
        key[PISTON_HEAD] = "piston_head";
        def(COMPARATOR, "Редстоуновый компаратор").tex("comparator").rend(R_COMPARATOR).nonSolid().transparent().h(0);
        key[COMPARATOR] = "comparator";
        def(COMPARATOR_ON, "Активный компаратор").tex("comparator_on").rend(R_COMPARATOR).nonSolid().transparent().light(7).h(0);
        key[COMPARATOR_ON] = "comparator_on";
        def(OBSERVER, "Наблюдатель").tex("observer_top", "observer_top", "observer_side").rend(R_OBSERVER).h(3.0f).tool(T_PICK, 0);
        tex[OBSERVER][2] = Textures.get("block/observer_front");
        key[OBSERVER] = "observer";
        def(OBSERVER_ON, "Активный наблюдатель").tex("observer_top", "observer_top", "observer_side").rend(R_OBSERVER).h(3.0f).tool(T_PICK, 0);
        tex[OBSERVER_ON][2] = Textures.get("block/observer_front");
        key[OBSERVER_ON] = "observer_on";
        def(ENCHANTING_TABLE, "Стол зачарований").tex("enchanting_table_top", "enchanting_table_bottom", "enchanting_table_side").rend(R_ENCHANTING_TABLE).transparent().light(7).h(5.0f).tool(T_PICK, 3);
        key[ENCHANTING_TABLE] = "enchanting_table";

        // 245..255 Single-byte new blocks
        def(SOUL_TORCH, "Факел душ").tex("soul_torch").rend(R_TORCH).nonSolid().transparent().light(10).h(0);
        key[SOUL_TORCH] = "soul_torch";
        def(MOB_HEAD, "Голова моба").rend(R_MOB_HEAD).transparent().h(1.0f);
        for (int f = 0; f < 6; f++) tex[MOB_HEAD][f] = Textures.get("item/skull_skeleton_front");
        icon[MOB_HEAD] = tex[MOB_HEAD][2];
        key[MOB_HEAD] = "mob_head";
        def(CARVED_PUMPKIN, "Вырезанная тыква").tex("pumpkin_top", "pumpkin_top", "pumpkin_side").front("carved_pumpkin").h(1.0f).tool(T_AXE);
        key[CARVED_PUMPKIN] = "carved_pumpkin";
        def(JACK_O_LANTERN, "Светильник Джека").tex("pumpkin_top", "pumpkin_top", "pumpkin_side").front("jack_o_lantern").light(15).h(1.0f).tool(T_AXE);
        key[JACK_O_LANTERN] = "jack_o_lantern";
        def(SOUL_FIRE, "Огонь душ").tex("soul_fire_0").rend(R_FIRE).nonSolid().cutout().repl().light(10).h(0);
        key[SOUL_FIRE] = "soul_fire";
        def(ENDER_CHEST, "Эндер-сундук").tex("ender_chest_top", "ender_chest_top", "ender_chest_side").front("ender_chest_front").rend(R_CHEST).transparent().light(7).h(22.5f).tool(T_PICK, 0);
        key[ENDER_CHEST] = "ender_chest";
        def(TRAPPED_CHEST, "Сундук-ловушка").tex("trapped_chest_top", "trapped_chest_top", "trapped_chest_side").front("trapped_chest_front").rend(R_CHEST).transparent().h(2.5f).tool(T_AXE);
        key[TRAPPED_CHEST] = "trapped_chest";
        def(CAULDRON, "Котёл").tex("cauldron_top", "cauldron_bottom", "cauldron_side").rend(R_CAULDRON).transparent().h(2.0f).tool(T_PICK, 0);
        key[CAULDRON] = "cauldron";
        def(LOOM, "Ткацкий станок").tex("loom_top", "loom_bottom", "loom_side").front("loom_front").h(2.5f).tool(T_AXE);
        key[LOOM] = "loom";
        def(CARTOGRAPHY_TABLE, "Стол картографа").tex("cartography_table_top", "dark_oak_planks", "cartography_table_side1").front("cartography_table_side3").h(2.5f).tool(T_AXE);
        key[CARTOGRAPHY_TABLE] = "cartography_table";
        def(RESPAWN_ANCHOR, "Якорь возрождения").tex("respawn_anchor_top_off", "respawn_anchor_bottom", "respawn_anchor_side0").h(50f).tool(T_PICK, 3);
        key[RESPAWN_ANCHOR] = "respawn_anchor";

        // 700..864: All 16 Colored Families + Uncolored Shulker Box & Candle + Tinted Glass & Panes
        def(SHULKER_BOX, "Шалкеровый ящик").tex("shulker_box").rend(R_SHULKER_BOX).transparent().h(2.0f).tool(T_PICK, 0);
        key[SHULKER_BOX] = "shulker_box";
        def(TINTED_GLASS, "Тонированное стекло").tex("tinted_glass").translucent(15).h(0.3f);
        key[TINTED_GLASS] = "tinted_glass";
        def(GLASS_PANE, "Стеклянная панель").tex("glass_pane_top", "glass_pane_top", "glass").rend(R_PANE).transparent().h(0.3f);
        key[GLASS_PANE] = "glass_pane";
        def(MOSS_CARPET, "Моховый ковёр").tex("moss_block").rend(R_CARPET).transparent().h(0.1f).tool(T_HOE);
        key[MOSS_CARPET] = "moss_carpet";
        def(CANDLE, "Свеча").tex("candle").rend(R_CANDLE).nonSolid().transparent().h(0.1f);
        key[CANDLE] = "candle";

        WOOL_BY_COLOR[0] = WOOL; WOOL_BY_COLOR[9] = CYAN_WOOL;
        BED_BY_COLOR[14] = RED_BED;
        TERRACOTTA_BY_COLOR[0] = WHITE_TERRACOTTA; TERRACOTTA_BY_COLOR[1] = ORANGE_TERRACOTTA;
        TERRACOTTA_BY_COLOR[4] = YELLOW_TERRACOTTA; TERRACOTTA_BY_COLOR[8] = LIGHT_GRAY_TERRACOTTA;
        TERRACOTTA_BY_COLOR[11] = BLUE_TERRACOTTA; TERRACOTTA_BY_COLOR[12] = BROWN_TERRACOTTA;
        TERRACOTTA_BY_COLOR[14] = RED_TERRACOTTA;
        CONCRETE_BY_COLOR[0] = WHITE_CONCRETE; CONCRETE_BY_COLOR[11] = BLUE_CONCRETE; CONCRETE_BY_COLOR[14] = RED_CONCRETE;
        POWDER_BY_COLOR[0] = WHITE_CONCRETE_POWDER; POWDER_BY_COLOR[11] = BLUE_CONCRETE_POWDER; POWDER_BY_COLOR[14] = RED_CONCRETE_POWDER;

        int bedOff = 0, woolOff = 0, concOff = 0, terOff = 0;
        int[] remTerracottaIds = {MAGENTA_TERRACOTTA, LIGHT_BLUE_TERRACOTTA, LIME_TERRACOTTA, PINK_TERRACOTTA,
                GRAY_TERRACOTTA, CYAN_TERRACOTTA, PURPLE_TERRACOTTA, GREEN_TERRACOTTA, BLACK_TERRACOTTA};
        for (int c = 0; c < 16; c++) {
            String ck = COLOR_KEYS[c], cf = COLOR_NAMES_FEM[c], cm = COLOR_NAMES_MASC[c];
            bedWoolTex[c] = Textures.get("block/" + ck + "_wool");

            int shId = WHITE_SHULKER_BOX + c;
            SHULKER_BY_COLOR[c] = shId;
            def(shId, cm + " шалкеровый ящик").tex(ck + "_shulker_box").rend(R_SHULKER_BOX).transparent().h(2.0f).tool(T_PICK, 0);
            key[shId] = ck + "_shulker_box";

            if (c != 14) {
                int bId = WHITE_BED + (bedOff++);
                BED_BY_COLOR[c] = bId;
                def(bId, cf + " кровать").tex(ck + "_wool", "oak_planks", ck + "_wool").rend(R_BED).transparent().h(0.2f);
                facing[bId] = true; key[bId] = ck + "_bed";
            }
            if (c != 0 && c != 9) {
                int wId = ORANGE_WOOL + (woolOff++);
                WOOL_BY_COLOR[c] = wId;
                def(wId, cf + " шерсть").tex(ck + "_wool").h(0.8f);
                key[wId] = ck + "_wool";
            }
            int cpId = WHITE_CARPET + c;
            CARPET_BY_COLOR[c] = cpId;
            def(cpId, cm + " ковёр").tex(ck + "_wool").rend(R_CARPET).transparent().h(0.1f);
            key[cpId] = ck + "_carpet";

            if (TERRACOTTA_BY_COLOR[c] == 0) {
                int tId = remTerracottaIds[terOff++];
                TERRACOTTA_BY_COLOR[c] = tId;
                def(tId, cf + " терракота").tex(ck + "_terracotta").h(1.25f).tool(T_PICK, 0);
                key[tId] = ck + "_terracotta";
            }
            int glId = WHITE_GLAZED_TERRACOTTA + c;
            GLAZED_BY_COLOR[c] = glId;
            def(glId, cf + " глазур. терракота").tex(ck + "_glazed_terracotta").h(1.4f).tool(T_PICK, 0);
            frontTex[glId] = tex[glId][2];
            facing[glId] = true; key[glId] = ck + "_glazed_terracotta";

            if (c != 0 && c != 11 && c != 14) {
                int cnId = ORANGE_CONCRETE + concOff;
                int pwId = ORANGE_CONCRETE_POWDER + concOff;
                concOff++;
                CONCRETE_BY_COLOR[c] = cnId; POWDER_BY_COLOR[c] = pwId;
                def(cnId, cm + " бетон").tex(ck + "_concrete").h(1.8f).tool(T_PICK, 0);
                key[cnId] = ck + "_concrete";
                def(pwId, cm + " цемент").tex(ck + "_concrete_powder").grav().h(0.5f).tool(T_SHOVEL);
                key[pwId] = ck + "_concrete_powder";
            }
            int sgId = WHITE_STAINED_GLASS + c;
            GLASS_BY_COLOR[c] = sgId;
            def(sgId, cf + " окраш. стекло").tex(ck + "_stained_glass").translucent(0).h(0.3f);
            key[sgId] = ck + "_stained_glass";

            int gpId = WHITE_STAINED_GLASS_PANE + c;
            PANE_BY_COLOR[c] = gpId;
            def(gpId, cf + " стеклянная панель").tex(ck + "_stained_glass_pane_top", ck + "_stained_glass_pane_top", ck + "_stained_glass").rend(R_PANE).translucent(0).h(0.3f);
            key[gpId] = ck + "_stained_glass_pane";

            int cdId = WHITE_CANDLE + c;
            CANDLE_BY_COLOR[c] = cdId;
            def(cdId, cf + " свеча").tex(ck + "_candle").rend(R_CANDLE).nonSolid().transparent().h(0.1f);
            key[cdId] = ck + "_candle";
        }

        // 865..892 Redstone, Transport & Functional Blocks
        def(DISPENSER, "Раздатчик").tex("furnace_top", "furnace_top", "furnace_side").front("dispenser_front").h(3.5f).tool(T_PICK, 0);
        key[DISPENSER] = "dispenser";
        def(DROPPER, "Выбрасыватель").tex("furnace_top", "furnace_top", "furnace_side").front("dropper_front").h(3.5f).tool(T_PICK, 0);
        key[DROPPER] = "dropper";
        def(HOPPER, "Воронка").tex("hopper_top", "hopper_outside", "hopper_outside").rend(R_HOPPER).transparent().h(3.0f).tool(T_PICK, 0);
        key[HOPPER] = "hopper";
        def(POWERED_RAIL, "Энергорельсы").tex("powered_rail").rend(R_RAIL).nonSolid().transparent().h(0.7f).tool(T_PICK, 0);
        key[POWERED_RAIL] = "powered_rail";
        def(DETECTOR_RAIL, "Рельсы с датчиком").tex("detector_rail").rend(R_RAIL).nonSolid().transparent().h(0.7f).tool(T_PICK, 0);
        key[DETECTOR_RAIL] = "detector_rail";
        def(ACTIVATOR_RAIL, "Активирующие рельсы").tex("activator_rail").rend(R_RAIL).nonSolid().transparent().h(0.7f).tool(T_PICK, 0);
        key[ACTIVATOR_RAIL] = "activator_rail";
        def(OAK_PRESSURE_PLATE, "Дубовая нажимная плита").tex("oak_planks").rend(R_PRESSURE_PLATE).nonSolid().transparent().h(0.5f).tool(T_AXE);
        key[OAK_PRESSURE_PLATE] = "oak_pressure_plate";
        def(LIGHT_WEIGHTED_PRESSURE_PLATE, "Весовая пластина (лёгк.)").tex("gold_block").rend(R_PRESSURE_PLATE).nonSolid().transparent().h(0.5f).tool(T_PICK, 0);
        key[LIGHT_WEIGHTED_PRESSURE_PLATE] = "light_weighted_pressure_plate";
        def(HEAVY_WEIGHTED_PRESSURE_PLATE, "Весовая пластина (тяж.)").tex("iron_block").rend(R_PRESSURE_PLATE).nonSolid().transparent().h(0.5f).tool(T_PICK, 0);
        key[HEAVY_WEIGHTED_PRESSURE_PLATE] = "heavy_weighted_pressure_plate";
        def(TRIPWIRE_HOOK, "Крюк").tex("tripwire_hook").rend(R_TRIPWIRE_HOOK).nonSolid().transparent().h(0f);
        key[TRIPWIRE_HOOK] = "tripwire_hook"; facing[TRIPWIRE_HOOK] = true;
        def(NOTE_BLOCK, "Нотный блок").tex("note_block").h(0.8f).tool(T_AXE);
        key[NOTE_BLOCK] = "note_block";
        def(DAYLIGHT_DETECTOR, "Датчик дневного света").tex("daylight_detector_top", "oak_planks", "daylight_detector_side").rend(R_DAYLIGHT_DETECTOR).transparent().h(0.2f).tool(T_AXE);
        key[DAYLIGHT_DETECTOR] = "daylight_detector";
        def(OAK_FENCE_GATE, "Дубовая калитка").tex("oak_planks").rend(R_FENCE_GATE).transparent().h(2.0f).tool(T_AXE);
        key[OAK_FENCE_GATE] = "oak_fence_gate"; facing[OAK_FENCE_GATE] = true;
        def(BEACON, "Маяк").tex("glass", "obsidian", "beacon").rend(R_BEACON).transparent().light(15).h(3.0f);
        key[BEACON] = "beacon";
        def(CONDUIT, "Морской проводник").tex("conduit").rend(R_CONDUIT).transparent().light(15).h(3.0f);
        key[CONDUIT] = "conduit";
        def(LODESTONE, "Магнетит").tex("lodestone_top", "lodestone_top", "lodestone_side").h(3.5f).tool(T_PICK, 0);
        key[LODESTONE] = "lodestone";
        def(LIGHTNING_ROD, "Громоотвод").tex("lightning_rod").rend(R_ROD).transparent().h(3.0f).tool(T_PICK, 1);
        key[LIGHTNING_ROD] = "lightning_rod";
        def(CHAIN, "Цепь").tex("chain").rend(R_ROD).transparent().h(5.0f).tool(T_PICK, 0);
        key[CHAIN] = "chain";
        def(END_ROD, "Стержень Энда").tex("end_rod").rend(R_ROD).transparent().light(14).h(0f);
        key[END_ROD] = "end_rod";
        def(SCAFFOLDING, "Подмостки").tex("scaffolding_top", "scaffolding_bottom", "scaffolding_side").rend(R_SCAFFOLDING).nonSolid().transparent().h(0f);
        key[SCAFFOLDING] = "scaffolding";
        def(CHISELED_BOOKSHELF, "Резная книжная полка").tex("chiseled_bookshelf_top", "chiseled_bookshelf_top", "chiseled_bookshelf_side").front("chiseled_bookshelf_empty").h(1.5f).tool(T_AXE);
        key[CHISELED_BOOKSHELF] = "chiseled_bookshelf";
        def(DECORATED_POT, "Украшенный горшок").tex("decorated_pot_base", "decorated_pot_base", "decorated_pot_side").rend(R_DECORATED_POT).transparent().h(0f);
        key[DECORATED_POT] = "decorated_pot";
        def(BEEHIVE, "Улей").tex("beehive_end", "beehive_end", "beehive_side").front("beehive_front").h(0.6f).tool(T_AXE);
        key[BEEHIVE] = "beehive";
        def(HEAVY_CORE_BLK, "Тяжёлое ядро").tex("heavy_core").rend(R_HEAVY_CORE).transparent().h(10.0f).tool(T_PICK, 0);
        key[HEAVY_CORE_BLK] = "heavy_core_block";
        def(TRIAL_SPAWNER, "Спаунер испытаний").tex("trial_spawner_top_inactive", "trial_spawner_bottom", "trial_spawner_side_inactive").cutout().light(4).h(50f).tool(T_PICK, 0);
        key[TRIAL_SPAWNER] = "trial_spawner";
        def(VAULT, "Хранилище").tex("vault_top", "vault_bottom", "vault_side_off").front("vault_front_off").cutout().h(50f).tool(T_PICK, 0);
        key[VAULT] = "vault";
        for(int i=0;i<4;i++) {
            String suffix=i>=2?"_ominous":"";
            String sp=((i&1)==1?"active":"inactive")+suffix;
            String v=((i&1)==1?"on":"off")+suffix;
            trialTiles[i][0]=Textures.get("block/trial_spawner_top_"+sp);
            trialTiles[i][1]=Textures.get("block/trial_spawner_side_"+sp);
            vaultTiles[i][0]=Textures.get("block/vault_bottom"+suffix);
            vaultTiles[i][1]=Textures.get("block/vault_top"+suffix);
            vaultTiles[i][2]=Textures.get("block/vault_side_"+v);
            vaultTiles[i][3]=Textures.get("block/vault_front_"+v);
        }
        def(BARRIER, "Барьер").rend(R_NONE).transparent().h(-1f);
        icon[BARRIER] = Textures.get("item/barrier");
        key[BARRIER] = "barrier";
        def(COMMAND_BLOCK, "Командный блок").tex("command_block_side", "command_block_back", "command_block_side").front("command_block_front").h(-1f);
        key[COMMAND_BLOCK] = "command_block";

        // 893..921 Wood Planks, Stripped Logs, Saplings & Azalea Leaves
        def(DARK_OAK_PLANKS, "Доски из тёмного дуба").tex("dark_oak_planks").h(2f).tool(T_AXE); key[DARK_OAK_PLANKS] = "dark_oak_planks";
        def(JUNGLE_PLANKS, "Доски из троп. дерева").tex("jungle_planks").h(2f).tool(T_AXE); key[JUNGLE_PLANKS] = "jungle_planks";
        def(CHERRY_PLANKS, "Вишнёвые доски").tex("cherry_planks").h(2f).tool(T_AXE); key[CHERRY_PLANKS] = "cherry_planks";
        def(MANGROVE_PLANKS, "Мангровые доски").tex("mangrove_planks").h(2f).tool(T_AXE); key[MANGROVE_PLANKS] = "mangrove_planks";
        def(BAMBOO_PLANKS, "Бамбуковые доски").tex("bamboo_planks").h(2f).tool(T_AXE); key[BAMBOO_PLANKS] = "bamboo_planks";
        def(BAMBOO_MOSAIC, "Бамбуковая мозаика").tex("bamboo_mosaic").h(2f).tool(T_AXE); key[BAMBOO_MOSAIC] = "bamboo_mosaic";
        def(CRIMSON_PLANKS, "Багровые доски").tex("crimson_planks").h(2f).tool(T_AXE); key[CRIMSON_PLANKS] = "crimson_planks";
        def(WARPED_PLANKS, "Искажённые доски").tex("warped_planks").h(2f).tool(T_AXE); key[WARPED_PLANKS] = "warped_planks";
        def(BAMBOO_BLOCK, "Блок бамбука").tex("bamboo_block_top", "bamboo_block_top", "bamboo_block").h(2f).tool(T_AXE); key[BAMBOO_BLOCK] = "bamboo_block";

        String[] stripKeys = {"oak_log", "spruce_log", "birch_log", "jungle_log", "acacia_log", "dark_oak_log", "mangrove_log", "cherry_log", "bamboo_block", "crimson_stem", "warped_stem"};
        String[] stripNames = {"Обтёсанный дуб", "Обтёсанная ель", "Обтёсанная берёза", "Обтёсанные джунгли", "Обтёсанная акация", "Обтёсанный тёмн. дуб", "Обтёсанный мангр", "Обтёсанная вишня", "Обтёсанный бамбук", "Обтёсанный багр. стебель", "Обтёсанный иск. стебель"};
        for (int i = 0; i < stripKeys.length; i++) {
            int id = STRIPPED_OAK_LOG + i;
            String sk = "stripped_" + stripKeys[i];
            def(id, stripNames[i]).tex(sk + "_top", sk + "_top", sk).h(2f).tool(T_AXE);
            key[id] = sk;
        }
        String[] sapKeys = {"spruce_sapling", "birch_sapling", "jungle_sapling", "acacia_sapling", "dark_oak_sapling", "cherry_sapling", "mangrove_propagule"};
        String[] sapNames = {"Саженец ели", "Саженец берёзы", "Саженец троп. дерева", "Саженец акации", "Саженец тёмн. дуба", "Саженец вишни", "Отводок мангра"};
        for (int i = 0; i < sapKeys.length; i++) {
            int id = SPRUCE_SAPLING + i;
            def(id, sapNames[i]).tex(sapKeys[i]).cross().h(0f);
            key[id] = sapKeys[i];
        }
        def(AZALEA_LEAVES, "Листва азалии").tex("azalea_leaves").cutout().h(0.2f).tool(T_HOE); key[AZALEA_LEAVES] = "azalea_leaves";
        def(FLOWERING_AZALEA_LEAVES, "Цветущая листва азалии").tex("flowering_azalea_leaves").cutout().h(0.2f).tool(T_HOE); key[FLOWERING_AZALEA_LEAVES] = "flowering_azalea_leaves";
        def(FLOWERING_AZALEA, "Цветущая азалия").tex("flowering_azalea_top", "azalea_plant", "flowering_azalea_side").rend(R_AZALEA).cutout().h(0f);
        key[FLOWERING_AZALEA] = "flowering_azalea";

        String[] materialNames = {"акации", "тёмного дуба", "тропического дерева", "вишни",
                "мангрового дерева", "бамбука", "бамбуковой мозаики", "багровых досок", "искажённых досок"};
        for (int i = 0; i < SHAPE_MATERIALS.length; i++) {
            String texture = key[SHAPE_MATERIALS[i]];
            String stem = texture.replace("_planks", "");
            int stair = EXTRA_STAIRS + i, slab = EXTRA_SLABS + i;
            def(stair, "Ступеньки из " + materialNames[i]).tex(texture).rend(R_STAIRS).transparent().h(2).tool(T_AXE);
            def(slab, "Плита из " + materialNames[i]).tex(texture).rend(R_SLAB).transparent().h(2).tool(T_AXE);
            key[stair] = stem + "_stairs";
            key[slab] = stem + "_slab";
        }
        // 922..948 Architectural Stairs, Slabs, Walls & Nether Brick Fence
        int[] stairSrc = {OAK_PLANKS, SPRUCE_PLANKS, BIRCH_PLANKS, COBBLESTONE, STONE_BRICKS, SANDSTONE, BRICKS, DEEPSLATE_BRICKS, NETHER_BRICKS, QUARTZ_BLOCK, PURPUR_BLOCK};
        String[] stairKeys = {"oak_stairs", "spruce_stairs", "birch_stairs", "cobblestone_stairs", "stone_brick_stairs", "sandstone_stairs", "brick_stairs", "deepslate_brick_stairs", "nether_brick_stairs", "quartz_stairs", "purpur_stairs"};
        String[] stairTex = {"oak_planks", "spruce_planks", "birch_planks", "cobblestone", "stone_bricks", "sandstone", "bricks", "deepslate_bricks", "nether_bricks", "quartz_block_side", "purpur_block"};
        String[] stairNames = {"Дубовые ступеньки", "Еловые ступеньки", "Берёзовые ступеньки", "Ступеньки из булыжника", "Ступеньки из кам. кирп.", "Песчаниковые ступеньки", "Кирпичные ступеньки", "Ступеньки из сланц. кирп.", "Незер-кирп. ступеньки", "Кварцевые ступеньки", "Пурпуровые ступеньки"};
        for (int i = 0; i < stairKeys.length; i++) {
            int id = OAK_STAIRS + i;
            boolean wood = i < 3;
            def(id, stairNames[i]).tex(stairTex[i]).rend(R_STAIRS).transparent().h(wood ? 2.0f : 1.5f).tool(wood ? T_AXE : T_PICK, wood ? -1 : 0);
            System.arraycopy(tex[stairSrc[i]], 0, tex[id], 0, 6);
            key[id] = stairKeys[i];
        }
        String[] slabKeys = {"oak_slab", "spruce_slab", "birch_slab", "cobblestone_slab", "stone_brick_slab", "smooth_stone_slab", "sandstone_slab", "brick_slab", "deepslate_brick_slab", "nether_brick_slab", "quartz_slab", "purpur_slab"};
        String[] slabTex = {"oak_planks", "spruce_planks", "birch_planks", "cobblestone", "stone_bricks", "smooth_stone", "sandstone", "bricks", "deepslate_bricks", "nether_bricks", "quartz_block_side", "purpur_block"};
        String[] slabNames = {"Дубовая плита", "Еловая плита", "Берёзовая плита", "Плита из булыжника", "Плита из кам. кирп.", "Плита из гл. камня", "Песчаниковая плита", "Кирпичная плита", "Плита из сланц. кирп.", "Незер-кирп. плита", "Кварцевая плита", "Пурпуровая плита"};
        for (int i = 0; i < slabKeys.length; i++) {
            int id = OAK_SLAB + i;
            boolean wood = i < 3;
            if (id == SANDSTONE_SLAB || id == QUARTZ_SLAB) {
                int base = id == QUARTZ_SLAB ? QUARTZ_BLOCK : SANDSTONE;
                def(id, slabNames[i]).rend(R_SLAB).transparent().h(hardness[base]).tool(T_PICK, 0);
                System.arraycopy(tex[base], 0, tex[id], 0, 6);
                icon[id] = icon[base];
            } else if (id == SMOOTH_STONE_SLAB) {
                def(id, slabNames[i]).tex("smooth_stone", "smooth_stone", "smooth_stone_slab_side").rend(R_SLAB).transparent().h(2.0f).tool(T_PICK, 0);
            } else {
                def(id, slabNames[i]).tex(slabTex[i]).rend(R_SLAB).transparent().h(wood ? 2.0f : 1.5f).tool(wood ? T_AXE : T_PICK, wood ? -1 : 0);
            }
            key[id] = slabKeys[i];
        }
        def(COBBLESTONE_WALL, "Ограда из булыжника").tex("cobblestone").rend(R_WALL).transparent().h(2f).tool(T_PICK, 0); key[COBBLESTONE_WALL] = "cobblestone_wall";
        def(STONE_BRICK_WALL, "Ограда из кам. кирп.").tex("stone_bricks").rend(R_WALL).transparent().h(1.5f).tool(T_PICK, 0); key[STONE_BRICK_WALL] = "stone_brick_wall";
        def(DEEPSLATE_BRICK_WALL, "Ограда из сланц. кирп.").tex("deepslate_bricks").rend(R_WALL).transparent().h(3.5f).tool(T_PICK, 0); key[DEEPSLATE_BRICK_WALL] = "deepslate_brick_wall";
        def(NETHER_BRICK_FENCE, "Незер-кирп. забор").tex("nether_bricks").rend(R_FENCE).transparent().h(2f).tool(T_PICK, 0); key[NETHER_BRICK_FENCE] = "nether_brick_fence";

        // 950..992 Stone, Copper, Ocean & Nether
        def(SMOOTH_STONE, "Гладкий камень").tex("smooth_stone").h(2f).tool(T_PICK, 0); key[SMOOTH_STONE] = "smooth_stone";
        def(MOSSY_STONE_BRICKS, "Замш. кам. кирпичи").tex("mossy_stone_bricks").h(1.5f).tool(T_PICK, 0); key[MOSSY_STONE_BRICKS] = "mossy_stone_bricks";
        def(CRACKED_STONE_BRICKS, "Потреск. кам. кирпичи").tex("cracked_stone_bricks").h(1.5f).tool(T_PICK, 0); key[CRACKED_STONE_BRICKS] = "cracked_stone_bricks";
        def(POLISHED_GRANITE, "Полированный гранит").tex("polished_granite").h(1.5f).tool(T_PICK, 0); key[POLISHED_GRANITE] = "polished_granite";
        def(POLISHED_DIORITE, "Полированный диорит").tex("polished_diorite").h(1.5f).tool(T_PICK, 0); key[POLISHED_DIORITE] = "polished_diorite";
        def(POLISHED_ANDESITE, "Полированный андезит").tex("polished_andesite").h(1.5f).tool(T_PICK, 0); key[POLISHED_ANDESITE] = "polished_andesite";
        def(POLISHED_DEEPSLATE, "Полированный глубинный сланец").tex("polished_deepslate").h(3.5f).tool(T_PICK, 0); key[POLISHED_DEEPSLATE] = "polished_deepslate";
        def(DEEPSLATE_BRICKS, "Глубинносланцевые кирпичи").tex("deepslate_bricks").h(3.5f).tool(T_PICK, 0); key[DEEPSLATE_BRICKS] = "deepslate_bricks";
        def(DEEPSLATE_TILES, "Глубинносланцевый плитняк").tex("deepslate_tiles").h(3.5f).tool(T_PICK, 0); key[DEEPSLATE_TILES] = "deepslate_tiles";
        def(CHISELED_DEEPSLATE, "Резной глубинный сланец").tex("chiseled_deepslate").h(3.5f).tool(T_PICK, 0); key[CHISELED_DEEPSLATE] = "chiseled_deepslate";
        def(REINFORCED_DEEPSLATE, "Укреплённый глуб. сланец").tex("reinforced_deepslate_top", "reinforced_deepslate_bottom", "reinforced_deepslate_side").h(55f).tool(T_PICK, 0); key[REINFORCED_DEEPSLATE] = "reinforced_deepslate";
        def(TUFF_BRICKS, "Туфовые кирпичи").tex("tuff_bricks").h(1.5f).tool(T_PICK, 0); key[TUFF_BRICKS] = "tuff_bricks";
        def(MUD_BRICKS, "Саманные кирпичи").tex("mud_bricks").h(1.5f).tool(T_PICK, 0); key[MUD_BRICKS] = "mud_bricks";
        def(PACKED_MUD, "Утрамбованная грязь").tex("packed_mud").h(1f).tool(T_PICK, 0); key[PACKED_MUD] = "packed_mud";
        def(ROOTED_DIRT, "Корнистая земля").tex("rooted_dirt").h(0.5f).tool(T_SHOVEL); key[ROOTED_DIRT] = "rooted_dirt";
        def(SUSPICIOUS_GRAVEL, "Подозрительный гравий").tex("suspicious_gravel_0").grav().h(0.25f).tool(T_SHOVEL); key[SUSPICIOUS_GRAVEL] = "suspicious_gravel";
        def(FROSTED_ICE, "Талый лёд").tex("frosted_ice_0").translucent(2).h(0.5f).tool(T_PICK); key[FROSTED_ICE] = "frosted_ice";
        def(NETHERITE_BLOCK, "Незеритовый блок").tex("netherite_block").h(50f).tool(T_PICK, 3); key[NETHERITE_BLOCK] = "netherite_block";
        def(BONE_BLOCK, "Костяной блок").tex("bone_block_top", "bone_block_top", "bone_block_side").h(2f).tool(T_PICK, 0); key[BONE_BLOCK] = "bone_block";
        def(DRIED_KELP_BLOCK, "Блок суш. ламинарии").tex("dried_kelp_top", "dried_kelp_bottom", "dried_kelp_side").h(0.5f).tool(T_HOE); key[DRIED_KELP_BLOCK] = "dried_kelp_block";
        def(HONEYCOMB_BLOCK, "Блок пчелиных сот").tex("honeycomb_block").h(0.6f); key[HONEYCOMB_BLOCK] = "honeycomb_block";
        def(SPONGE, "Губка").tex("sponge").h(0.6f).tool(T_HOE); key[SPONGE] = "sponge";
        def(WET_SPONGE, "Мокрая губка").tex("wet_sponge").h(0.6f).tool(T_HOE); key[WET_SPONGE] = "wet_sponge";
        def(PRISMARINE, "Призмарин").tex("prismarine").h(1.5f).tool(T_PICK, 0); key[PRISMARINE] = "prismarine";
        def(PRISMARINE_BRICKS, "Призмариновые кирпичи").tex("prismarine_bricks").h(1.5f).tool(T_PICK, 0); key[PRISMARINE_BRICKS] = "prismarine_bricks";
        def(DARK_PRISMARINE, "Тёмный призмарин").tex("dark_prismarine").h(1.5f).tool(T_PICK, 0); key[DARK_PRISMARINE] = "dark_prismarine";
        def(SEA_LANTERN, "Морской фонарь").tex("sea_lantern").light(15).h(0.3f); key[SEA_LANTERN] = "sea_lantern";
        def(OCHRE_FROGLIGHT, "Охристая квампа").tex("ochre_froglight_top", "ochre_froglight_top", "ochre_froglight_side").light(15).h(0.3f); key[OCHRE_FROGLIGHT] = "ochre_froglight";
        def(VERDANT_FROGLIGHT, "Малахитовая квампа").tex("verdant_froglight_top", "verdant_froglight_top", "verdant_froglight_side").light(15).h(0.3f); key[VERDANT_FROGLIGHT] = "verdant_froglight";
        def(PEARLESCENT_FROGLIGHT, "Перламутровая квампа").tex("pearlescent_froglight_top", "pearlescent_froglight_top", "pearlescent_froglight_side").light(15).h(0.3f); key[PEARLESCENT_FROGLIGHT] = "pearlescent_froglight";
        def(EXPOSED_COPPER, "Потемн. медный блок").tex("exposed_copper").h(3f).tool(T_PICK, 1); key[EXPOSED_COPPER] = "exposed_copper";
        def(WEATHERED_COPPER, "Состаренный медный блок").tex("weathered_copper").h(3f).tool(T_PICK, 1); key[WEATHERED_COPPER] = "weathered_copper";
        def(OXIDIZED_COPPER, "Окисленный медный блок").tex("oxidized_copper").h(3f).tool(T_PICK, 1); key[OXIDIZED_COPPER] = "oxidized_copper";
        def(CUT_COPPER, "Резной медный блок").tex("cut_copper").h(3f).tool(T_PICK, 1); key[CUT_COPPER] = "cut_copper";
        def(COPPER_GRATE, "Медная решётка").tex("copper_grate").cutout().h(3f).tool(T_PICK, 1); key[COPPER_GRATE] = "copper_grate";
        def(COPPER_BULB, "Медная лампа").tex("copper_bulb").h(3f).tool(T_PICK, 1); key[COPPER_BULB] = "copper_bulb";
        def(POLISHED_BLACKSTONE, "Полированный чернит").tex("polished_blackstone").h(2f).tool(T_PICK, 0); key[POLISHED_BLACKSTONE] = "polished_blackstone";
        def(POLISHED_BLACKSTONE_BRICKS, "Чернитные кирпичи").tex("polished_blackstone_bricks").h(1.5f).tool(T_PICK, 0); key[POLISHED_BLACKSTONE_BRICKS] = "polished_blackstone_bricks";
        def(GILDED_BLACKSTONE, "Золочёный чернит").tex("gilded_blackstone").h(1.5f).tool(T_PICK, 0); key[GILDED_BLACKSTONE] = "gilded_blackstone";
        def(RED_NETHER_BRICKS, "Красные незер-кирпичи").tex("red_nether_bricks").h(2f).tool(T_PICK, 0); key[RED_NETHER_BRICKS] = "red_nether_bricks";
        def(QUARTZ_PILLAR, "Кварцевый пилон").tex("quartz_pillar_top", "quartz_pillar_top", "quartz_pillar").h(0.8f).tool(T_PICK, 0); key[QUARTZ_PILLAR] = "quartz_pillar";
        def(SMOOTH_QUARTZ, "Гладкий кварц").tex("quartz_block_bottom").h(2f).tool(T_PICK, 0); key[SMOOTH_QUARTZ] = "smooth_quartz";
        def(RED_SANDSTONE, "Красный песчаник").tex("red_sandstone_top", "red_sandstone_bottom", "red_sandstone").h(0.8f).tool(T_PICK, 0); key[RED_SANDSTONE] = "red_sandstone";

        // 993..1023 Plants, Crops, Flowers, Corals & Misc
        def(BEETROOT_CROP, "Свёкла (грядка)").tex("beetroots_stage3").cross().h(0f); key[BEETROOT_CROP] = "beetroots";
        def(NETHER_WART_CROP, "Незерский нарост (грядка)").tex("nether_wart_stage2").cross().h(0f); key[NETHER_WART_CROP] = "nether_wart_crop";
        def(BAMBOO_BLK, "Бамбук (блок)").tex("bamboo_stalk").cross().h(1f).tool(T_AXE); key[BAMBOO_BLK] = "bamboo_block_plant";
        def(RED_MUSHROOM_BLK, "Красный гриб").tex("red_mushroom").cross().h(0f); key[RED_MUSHROOM_BLK] = "red_mushroom_block_plant";
        def(BROWN_MUSHROOM_BLK, "Коричневый гриб").tex("brown_mushroom").cross().h(0f); key[BROWN_MUSHROOM_BLK] = "brown_mushroom_block_plant";
        String[] doorNames = {"Еловая", "Берёзовая", "Из тропического дерева", "Акациевая",
                "Из тёмного дуба", "Мангровая", "Вишнёвая", "Бамбуковая", "Багровая", "Искажённая"};
        for (int i = 0; i < DOOR_PLANKS.length; i++) {
            int id = FIRST_WOOD_DOOR + i;
            String k = key[DOOR_PLANKS[i]].replace("_planks", "_door");
            String title = doorNames[i].startsWith("Из ") ? "Дверь " + doorNames[i].toLowerCase(java.util.Locale.ROOT)
                    : doorNames[i] + " дверь";
            def(id, title).tex(k + "_top", k + "_bottom", k + "_bottom").front(k + "_top")
                    .rend(R_DOOR).transparent().h(3f).tool(T_AXE);
            facing[id] = false;
            key[id] = k;
        }
        for (int i = 0; i < MASONRY.length; i++) {
            int base = MASONRY[i];
            String stem = key[base].replaceFirst("bricks$", "brick").replaceFirst("tiles$", "tile");
            for (int part = 0; part < 2; part++) {
                int id = STONE_STAIRS + i * 2 + part;
                def(id, name[base] + (part == 0 ? " (ступеньки)" : " (плита)"))
                        .rend(part == 0 ? R_STAIRS : R_SLAB).transparent().h(hardness[base]).tool(T_PICK, harvest[base]);
                System.arraycopy(tex[base], 0, tex[id], 0, 6);
                icon[id] = icon[base];
                key[id] = stem + (part == 0 ? "_stairs" : "_slab");
            }
        }
        def(BLUE_ORCHID, "Синяя орхидея").tex("blue_orchid").cross().h(0f); key[BLUE_ORCHID] = "blue_orchid";
        def(ALLIUM, "Лук-батун").tex("allium").cross().h(0f); key[ALLIUM] = "allium";
        def(AZURE_BLUET, "Хаустония серая").tex("azure_bluet").cross().h(0f); key[AZURE_BLUET] = "azure_bluet";
        def(RED_TULIP, "Красный тюльпан").tex("red_tulip").cross().h(0f); key[RED_TULIP] = "red_tulip";
        def(ORANGE_TULIP, "Оранжевый тюльпан").tex("orange_tulip").cross().h(0f); key[ORANGE_TULIP] = "orange_tulip";
        def(WHITE_TULIP, "Белый тюльпан").tex("white_tulip").cross().h(0f); key[WHITE_TULIP] = "white_tulip";
        def(PINK_TULIP, "Розовый тюльпан").tex("pink_tulip").cross().h(0f); key[PINK_TULIP] = "pink_tulip";
        def(LILY_OF_THE_VALLEY, "Ландыш").tex("lily_of_the_valley").cross().h(0f); key[LILY_OF_THE_VALLEY] = "lily_of_the_valley";
        def(WITHER_ROSE, "Роза визера").tex("wither_rose").cross().h(0f); key[WITHER_ROSE] = "wither_rose";
        def(TORCHFLOWER, "Факельник").tex("torchflower").cross().h(0f); key[TORCHFLOWER] = "torchflower";
        def(SUNFLOWER, "Подсолнух").tex("sunflower_front").cross().h(0f); key[SUNFLOWER] = "sunflower";
        def(LILAC, "Сирень").tex("lilac_top").cross().h(0f); key[LILAC] = "lilac";
        def(ROSE_BUSH, "Розовый куст").tex("rose_bush_top").cross().h(0f); key[ROSE_BUSH] = "rose_bush";
        def(PEONY, "Пион").tex("peony_top").cross().h(0f); key[PEONY] = "peony";
        def(SPORE_BLOSSOM, "Спороцвет").tex("spore_blossom").cross().h(0f); key[SPORE_BLOSSOM] = "spore_blossom";
        def(HANGING_ROOTS, "Свисающие корни").tex("hanging_roots").cross().h(0f); key[HANGING_ROOTS] = "hanging_roots";
        def(BIG_DRIPLEAF, "Большой бросянка").tex("big_dripleaf_top").cross().h(0f); key[BIG_DRIPLEAF] = "big_dripleaf";
        def(SEA_PICKLE, "Морской огурец").tex("sea_pickle").rend(R_SEA_PICKLE).nonSolid().transparent().h(0f); key[SEA_PICKLE] = "sea_pickle";
        def(SCULK_VEIN, "Скалк-жила").tex("sculk_vein").rend(R_GLOW_LICHEN).nonSolid().cutout().h(0.2f).tool(T_HOE); key[SCULK_VEIN] = "sculk_vein";
        def(TURTLE_EGG_BLK, "Черепашье яйцо").tex("turtle_egg").transparent().h(0.5f); key[TURTLE_EGG_BLK] = "turtle_egg_blk";
        def(SNIFFER_EGG_BLK, "Яйцо нюхача").tex("sniffer_egg_not_cracked_top", "sniffer_egg_not_cracked_bottom", "sniffer_egg_not_cracked_north").transparent().h(0.5f); key[SNIFFER_EGG_BLK] = "sniffer_egg_blk";
        def(TUBE_CORAL_BLOCK, "Блок трубчатого коралла").tex("tube_coral_block").h(1.5f).tool(T_PICK, 0); key[TUBE_CORAL_BLOCK] = "tube_coral_block";
        def(BRAIN_CORAL_BLOCK, "Блок мозг. коралла").tex("brain_coral_block").h(1.5f).tool(T_PICK, 0); key[BRAIN_CORAL_BLOCK] = "brain_coral_block";
        def(BUBBLE_CORAL_BLOCK, "Блок пузыр. коралла").tex("bubble_coral_block").h(1.5f).tool(T_PICK, 0); key[BUBBLE_CORAL_BLOCK] = "bubble_coral_block";
        def(FIRE_CORAL_BLOCK, "Блок огн. коралла").tex("fire_coral_block").h(1.5f).tool(T_PICK, 0); key[FIRE_CORAL_BLOCK] = "fire_coral_block";
        def(HORN_CORAL_BLOCK, "Блок рогового коралла").tex("horn_coral_block").h(1.5f).tool(T_PICK, 0); key[HORN_CORAL_BLOCK] = "horn_coral_block";
        def(TRIPWIRE, "Нить").tex("tripwire").rend(R_TRIPWIRE).nonSolid().transparent().h(0f); key[TRIPWIRE] = "tripwire";

        for(int biome=0;biome<grassSide.length;biome++)
            grassSide[biome]=Textures.get("grass_side/"+Integer.toHexString(WorldGen.grassTint(biome)));
        Variants.init();
        // Assign T_HOE to existing leaves, hay, moss, sculk, wart blocks & shroomlight
        for (int b = 1; b < COUNT; b++) {
            if (isLeaves(b) || b == HAY_BLOCK || b == MOSS_BLOCK || b == SCULK || b == SCULK_CATALYST
                    || b == SCULK_SENSOR || b == SCULK_SHRIEKER || b == NETHER_WART_BLOCK
                    || b == WARPED_WART_BLOCK || b == SHROOMLIGHT || b == TARGET) {
                tool[b] = T_HOE;
            }
        }

        // Extra sub-model & UI atlas tiles for Redstone, Part 2 & 3D icons
        texCampfireLog = Textures.get("block/campfire_log");
        texCampfireFire = Textures.get("block/campfire_fire");
        texSoulCampfireFire = Textures.get("block/soul_campfire_fire");
        texKelpPlant = Textures.get("block/kelp_plant");
        texPistonTop = Textures.get("block/piston_top");
        texPistonTopSticky = Textures.get("block/piston_top_sticky");
        texPistonSide = Textures.get("block/piston_side");
        texPistonBottom = Textures.get("block/piston_bottom");
        texPistonInner = Textures.get("block/piston_inner");
        texSmoothStone = Textures.get("block/smooth_stone");
        texComparatorOn = Textures.get("block/comparator_on");
        texObserverFront = Textures.get("block/observer_front");
        texObserverSide = Textures.get("block/observer_side");
        texObserverTop = Textures.get("block/observer_top");
        texObserverBack = Textures.get("block/observer_back");
        texObserverBackOn = Textures.get("block/observer_back_on");
        texRedstoneLine0 = Textures.get("block/redstone_dust_line0");
        texRedstoneLine1 = Textures.get("block/redstone_dust_line1");
        texRedstoneTorch = Textures.get("block/redstone_torch");
        texRedstoneTorchOff = Textures.get("block/redstone_torch_off");
        texRepeaterOn = Textures.get("block/repeater_on");
        texDripstoneUp = Textures.get("block/pointed_dripstone_up_tip");
        texDripstoneBase = Textures.get("block/pointed_dripstone_down_base");
        String[] dripShapes = {"tip", "frustum", "middle", "base", "tip_merge"};
        for (int di = 0; di < 5; di++) {
            texDripDown[di] = Textures.get("block/pointed_dripstone_down_" + dripShapes[di]);
            texDripUp[di] = Textures.get("block/pointed_dripstone_up_" + dripShapes[di]);
        }
        texVineBody = Textures.get("block/cave_vines_plant");
        texVineBodyLit = Textures.get("block/cave_vines_plant_lit");
        texCaveVinesLit = Textures.get("block/cave_vines_lit");
        texTallGrassTop = Textures.get("block/tall_grass_top");
        texBellBody = Textures.get("block/bell_body");
        texShieldFront = Textures.get("item/shield_front");
        texShieldSide = Textures.get("item/shield_side");
        texBedPillow = Textures.get("block/red_bed_pillow");
        texBedBlanket = Textures.get("block/red_bed_blanket");
        texBedFrame = Textures.get("block/red_bed_frame");
        texSculkTendrilInactive = Textures.get("block/sculk_sensor_tendril_inactive");
        texSculkTendrilActive = Textures.get("block/sculk_sensor_tendril_active");
        texSculkShriekerInner = Textures.get("block/sculk_shrieker_inner_top");
        texRailCorner = Textures.get("block/rail_corner");
        texCauldronInner = Textures.get("block/cauldron_inner");
        texBeaconCore = Textures.get("block/beacon");
        texWaterStill = tex[WATER][2];
        texLavaStill = tex[LAVA][2];
        texPowderSnow = tex[POWDER_SNOW][2];
        texPoweredRailOn = Textures.get("block/powered_rail_on");
        texDetectorRailOn = Textures.get("block/detector_rail_on");
        texActivatorRailOn = Textures.get("block/activator_rail_on");
        texHopperInside = Textures.get("block/hopper_inside");
        texDaylightInvertedTop = Textures.get("block/daylight_detector_inverted_top");
        texLightningRodOn = Textures.get("block/lightning_rod_on");
        texCopperBulbLit = Textures.get("block/copper_bulb_lit");
        texCopperBulbPowered = Textures.get("block/copper_bulb_powered");
        texCopperBulbLitPowered = Textures.get("block/copper_bulb_lit_powered");
        texDecoratedPotSide = Textures.get("block/decorated_pot_side");
        texDecoratedPotBase = Textures.get("block/decorated_pot_base");
        texDecoratedPotCap = Textures.get("block/decorated_pot_cap");
        texDecoratedPotCollar = Textures.get("block/decorated_pot_collar");
        texDecoratedPotNeck = Textures.get("block/decorated_pot_neck");
        texCandleLit[0] = Textures.get("block/candle_lit");
        for (int c = 0; c < 16; c++) {
            texCandleLit[c + 1] = Textures.get("block/" + COLOR_KEYS[c] + "_candle_lit");
        }
        String[] skullMobs = {"wither_skeleton", "creeper", "zombie", "skeleton", "piglin", "dragon", "player"};
        for (int i = 0; i < skullMobs.length; i++) {
            texSkullTop[i] = Textures.get("item/skull_" + skullMobs[i] + "_top");
            texSkullFront[i] = Textures.get("item/skull_" + skullMobs[i] + "_front");
            texSkullSide[i] = Textures.get("item/skull_" + skullMobs[i] + "_side");
        }
    }

    public static int candleTex(int id, boolean lit) {
        if (!lit) return tex[id][2];
        if (id == CANDLE) return texCandleLit[0];
        int c = id - WHITE_CANDLE;
        return (c >= 0 && c < 16) ? texCandleLit[c + 1] : tex[id][2];
    }

    public static boolean isFullCube(int id) {
        return id > 0 && id < COUNT && solid[id] && opaque[id] && render[id] == R_CUBE;
    }
    public static boolean isGlassLike(int id) {
        return id == GLASS || id == TINTED_GLASS || (id >= WHITE_STAINED_GLASS && id < WHITE_STAINED_GLASS + 16);
    }
    public static boolean vineSupport(int id) {
        return id == CAVE_VINES || (solid[id] && id != POINTED_DRIPSTONE);
    }

    public static int lightEmission(int id, int meta) {
        if (id == CAVE_VINES) return (meta & 1) != 0 ? 14 : 0;
        if (Variants.bulb(id)) return (meta & 1) != 0 ? 15 - 4*Variants.stage(id) : 0;
        if ((id == CAMPFIRE || id == SOUL_CAMPFIRE) && (meta & 4) != 0) return 0;
        if (isCandle(id)) return (meta & 4) != 0 ? (3 * ((meta & 3) + 1)) : 0;
        if (id == SEA_PICKLE) return (meta & 4) != 0 ? (6 + 3 * (meta & 3)) : 0;
        return emission[id];
    }

    public static boolean isOre(int id) {
        if(id>=ModContent.FIRST && id<MAX)return ModContent.oreBlocks[id];
        return id == COAL_ORE || id == IRON_ORE || id == GOLD_ORE || id == DIAMOND_ORE || id == REDSTONE_ORE
                || id == LAPIS_ORE || id == NETHER_QUARTZ_ORE || id == COPPER_ORE || id == EMERALD_ORE
                || (id >= DEEPSLATE_COAL_ORE && id <= DEEPSLATE_EMERALD_ORE)
                || id == NETHER_GOLD_ORE || id == ANCIENT_DEBRIS;
    }
    public static boolean isNaturalStone(int id) {
        return id == STONE || id == DEEPSLATE || id == TUFF || id == GRANITE
                || id == DIORITE || id == ANDESITE || id == DRIPSTONE_BLOCK || id == SMOOTH_BASALT;
    }

    public static boolean isAnvil(int id) { return id == ANVIL || id == CHIPPED_ANVIL || id == DAMAGED_ANVIL; }
    public static int degradeAnvil(int id) { return id == ANVIL ? CHIPPED_ANVIL : (id == CHIPPED_ANVIL ? DAMAGED_ANVIL : 0); }
    public static boolean isShulkerBox(int id) { return id == SHULKER_BOX || (id >= WHITE_SHULKER_BOX && id < WHITE_SHULKER_BOX + 16); }
    public static int shulkerTexIdx(int id) { return id == SHULKER_BOX ? 0 : (id >= WHITE_SHULKER_BOX && id < WHITE_SHULKER_BOX + 16 ? (id - WHITE_SHULKER_BOX + 1) : 0); }
    public static boolean isBed(int id) { return id == RED_BED || (id >= WHITE_BED && id < WHITE_BED + 15); }
    public static int bedColorIdx(int id) {
        if (id == RED_BED) return 14;
        for (int c = 0; c < 16; c++) if (BED_BY_COLOR[c] == id) return c;
        return 14;
    }
    public static boolean isCarpet(int id) { return (id >= WHITE_CARPET && id <= WHITE_CARPET + 15) || id == MOSS_CARPET; }
    public static boolean isStairs(int id) { return id>0 && id<COUNT && render[id]==R_STAIRS; }
    public static boolean isSlab(int id) { return id>0 && id<COUNT && render[id]==R_SLAB; }
    private static boolean isExtraWoodSlab(int id) { return id >= EXTRA_SLABS && id < STONE_STAIRS; }
    public static boolean isWoodSlab(int id) { return (id >= OAK_SLAB && id <= BIRCH_SLAB) || isExtraWoodSlab(id); }
    public static boolean isWall(int id) { return id>0 && id<COUNT && render[id]==R_WALL; }
    public static boolean isPane(int id) { return id == GLASS_PANE || (id >= WHITE_STAINED_GLASS_PANE && id < WHITE_STAINED_GLASS_PANE + 16); }
    public static boolean isCandle(int id) { return id == CANDLE || (id >= WHITE_CANDLE && id < WHITE_CANDLE + 16); }
    public static boolean isRail(int id) { return id == RAIL || id == POWERED_RAIL || id == DETECTOR_RAIL || id == ACTIVATOR_RAIL; }
    public static boolean isPressurePlate(int id) { return id>0 && id<COUNT && render[id]==R_PRESSURE_PLATE; }
    public static boolean isSapling(int id) { return id == OAK_SAPLING || (id >= SPRUCE_SAPLING && id <= MANGROVE_PROPAGULE); }
    public static boolean isConcretePowder(int id) {
        for (int p : POWDER_BY_COLOR) if (p == id) return true;
        return false;
    }
    public static int concreteForPowder(int id) {
        for (int c = 0; c < 16; c++) if (POWDER_BY_COLOR[c] == id) return CONCRETE_BY_COLOR[c];
        return id;
    }

    public static boolean isSign(int id) { return Variants.type(id)==OAK_SIGN; }
    public static boolean isWoodDoor(int id) { return id == OAK_DOOR || (id >= FIRST_WOOD_DOOR && id < Variants.WOOD); }
    public static boolean isDoor(int id) { return isWoodDoor(id) || id == IRON_DOOR || Variants.type(id)==OAK_DOOR; }
    public static boolean isTrapdoor(int id) { return id>0 && id<COUNT && render[id]==R_TRAPDOOR; }
    public static boolean isButton(int id) { return id>0 && id<COUNT && render[id]==R_BUTTON; }
    public static boolean isRedstoneTorch(int id) { return id == REDSTONE_TORCH || id == REDSTONE_TORCH_OFF; }
    public static boolean isRepeater(int id) { return id == REPEATER || id == REPEATER_ON; }
    public static boolean isComparator(int id) { return id == COMPARATOR || id == COMPARATOR_ON; }
    public static boolean isObserver(int id) { return id == OBSERVER || id == OBSERVER_ON; }
    public static boolean isPiston(int id) { return id == PISTON || id == STICKY_PISTON; }
    public static boolean isRedstoneLamp(int id) { return id == REDSTONE_LAMP || id == LIT_REDSTONE_LAMP; }
    public static boolean isOpaqueConductor(int id) {
        if (id == SLIME_BLOCK) return true;
        return opaque[id] && render[id] == R_CUBE && id != REDSTONE_BLOCK && id != GLASS && id != TNT
                && id != HONEY_BLOCK && id != BARRIER && id != TINTED_GLASS;
    }

    public static float blastResistance(int id) {
        switch (id) {
            case BEDROCK: case END_PORTAL_FRAME: case END_PORTAL: case END_GATEWAY: case NETHER_PORTAL:
            case BARRIER: case COMMAND_BLOCK: case REINFORCED_DEEPSLATE:
                return 3_600_000f;
            case OBSIDIAN: case CRYING_OBSIDIAN: case ANCIENT_DEBRIS: case ENCHANTING_TABLE:
            case ANVIL: case CHIPPED_ANVIL: case DAMAGED_ANVIL: case RESPAWN_ANCHOR: case NETHERITE_BLOCK:
                return 1200f;
            case ENDER_CHEST:
                return 600f;
            case WATER: case LAVA:
                return 100f;
            case STONE: case DEEPSLATE: case COBBLESTONE: case MOSSY_COBBLE: case BRICKS:
            case STONE_BRICKS: case CHISELED_STONE_BRICKS: case IRON_BLOCK: case DIAMOND_BLOCK:
            case GOLD_BLOCK: case COAL_BLOCK: case LAPIS_BLOCK: case REDSTONE_BLOCK: case END_STONE:
            case END_STONE_BRICKS: case PURPUR_BLOCK: case PURPUR_PILLAR: case BLACKSTONE:
                return 6.0f;
            case FURNACE: case LIT_FURNACE: case BLAST_FURNACE: case LIT_BLAST_FURNACE:
            case SMOKER: case LIT_SMOKER: case OBSERVER: case OBSERVER_ON:
                return 3.5f;
            case OAK_LOG: case BIRCH_LOG: case SPRUCE_LOG: case ACACIA_LOG: case DARK_OAK_LOG:
            case JUNGLE_LOG: case CHERRY_LOG: case MANGROVE_LOG: case CRIMSON_STEM: case WARPED_STEM:
            case OAK_PLANKS: case BIRCH_PLANKS: case SPRUCE_PLANKS: case ACACIA_PLANKS:
            case CRAFTING_TABLE: case CHEST: case TRAPPED_CHEST: case BARREL: case BOOKSHELF:
                return 2.5f;
            case DIRT: case GRASS: case COARSE_DIRT: case DIRT_PATH: case FARMLAND:
            case SAND: case RED_SAND: case SUSPICIOUS_SAND: case GRAVEL: case CLAY:
            case SOUL_SAND: case SOUL_SOIL: case SNOW_BLOCK: case SNOWY_GRASS: case MUD:
                return 0.5f;
            case TNT: case GLASS: case TORCH: case SOUL_TORCH: case REDSTONE_TORCH: case REDSTONE_TORCH_OFF:
            case REDSTONE_WIRE: case REPEATER: case REPEATER_ON: case COMPARATOR: case COMPARATOR_ON:
                return 0.1f;
            default:
                if (isBed(id)) return 0.2f;
                if (isShulkerBox(id)) return 2.0f;
                if (isLeaves(id) || render[id] == R_CROSS) return 0.2f;
                return 2.0f;
        }
    }

    public static boolean isWorkstation(int id) {
        return (id >= COMPOSTER && id <= STONECUTTER) || id == BARREL
                || id == CAULDRON || id == LOOM || id == CARTOGRAPHY_TABLE;
    }
    public static boolean isLiquid(int id) { return id == WATER || id == LAVA; }
    public static boolean isWaterlogged(int id) { return id == KELP || id == SEAGRASS; }
    public static boolean hasWater(int id) { return id == WATER || isWaterlogged(id); }
    public static boolean isLeaves(int id) {
        return id == OAK_LEAVES || id == BIRCH_LEAVES || id == SPRUCE_LEAVES
                || id == DARK_OAK_LEAVES || id == JUNGLE_LEAVES || id == CHERRY_LEAVES
                || id == ACACIA_LEAVES || id == MANGROVE_LEAVES
                || id == AZALEA_LEAVES || id == FLOWERING_AZALEA_LEAVES;
    }
    public static boolean isLog(int id) {
        return (Variants.bark(id) && (id & 1)==0) || id == OAK_LOG || id == BIRCH_LOG || id == SPRUCE_LOG || id == ACACIA_LOG
                || id == DARK_OAK_LOG || id == JUNGLE_LOG || id == CHERRY_LOG || id == MANGROVE_LOG
                || id == CRIMSON_STEM || id == WARPED_STEM || id == BAMBOO_BLOCK;
    }
    public static boolean isStrippedLog(int id) {
        return (Variants.bark(id) && (id & 1)!=0) || id >= STRIPPED_OAK_LOG && id <= STRIPPED_WARPED_STEM;
    }
    public static int stripForLog(int id) {
        if (Variants.bark(id)) return id | 1;
        switch (id) {
            case OAK_LOG: return STRIPPED_OAK_LOG;
            case SPRUCE_LOG: return STRIPPED_SPRUCE_LOG;
            case BIRCH_LOG: return STRIPPED_BIRCH_LOG;
            case JUNGLE_LOG: return STRIPPED_JUNGLE_LOG;
            case ACACIA_LOG: return STRIPPED_ACACIA_LOG;
            case DARK_OAK_LOG: return STRIPPED_DARK_OAK_LOG;
            case MANGROVE_LOG: return STRIPPED_MANGROVE_LOG;
            case CHERRY_LOG: return STRIPPED_CHERRY_LOG;
            case BAMBOO_BLOCK: return STRIPPED_BAMBOO_BLOCK;
            case CRIMSON_STEM: return STRIPPED_CRIMSON_STEM;
            case WARPED_STEM: return STRIPPED_WARPED_STEM;
            default: return id;
        }
    }
    public static boolean isPlanks(int id) {
        return id == OAK_PLANKS || id == BIRCH_PLANKS || id == SPRUCE_PLANKS || id == ACACIA_PLANKS
                || (id >= DARK_OAK_PLANKS && id <= WARPED_PLANKS && id != BAMBOO_MOSAIC);
    }
    public static boolean isFlammable(int id) {
        if (id==CRIMSON_PLANKS || id==WARPED_PLANKS || id==CRIMSON_STEM || id==WARPED_STEM
                || id==STRIPPED_CRIMSON_STEM || id==STRIPPED_WARPED_STEM) return false;
        if (Variants.bark(id)) return id<Variants.BARK+14 || id>=Variants.BARK+18;
        if (id>=Variants.WOOD && id<Variants.HANGING) return (id-Variants.WOOD)/6<8;
        if (Variants.hanging(id)) return id-Variants.HANGING<8 || id==Variants.HANGING+10;
        if (isWoodDoor(id) && id != OAK_DOOR) {
            int wood = DOOR_PLANKS[id - FIRST_WOOD_DOOR];
            return wood != CRIMSON_PLANKS && wood != WARPED_PLANKS;
        }
        return isLog(id) || isStrippedLog(id) || isPlanks(id) || id == BAMBOO_MOSAIC || isLeaves(id)
                || isBed(id) || isCarpet(id)
                || id == WOOL || id == CYAN_WOOL || (id >= ORANGE_WOOL && id < WHITE_CARPET)
                || id == BOOKSHELF || id == CHISELED_BOOKSHELF || id == CRAFTING_TABLE
                || id == BARREL || id == COMPOSTER || id == LECTERN || id == LOOM
                || id == CARTOGRAPHY_TABLE || id == FLETCHING_TABLE || id == SMITHING_TABLE
                || id == JUKEBOX || id == NOTE_BLOCK || id == DAYLIGHT_DETECTOR
                || id == CHEST || id == TRAPPED_CHEST || id == LADDER
                || id == OAK_FENCE || id == OAK_FENCE_GATE || id == OAK_DOOR || id == OAK_TRAPDOOR
                || id == OAK_BUTTON || id == OAK_PRESSURE_PLATE || id == OAK_SIGN
                || (id >= EXTRA_STAIRS && id < STONE_STAIRS && (id - EXTRA_STAIRS) % SHAPE_MATERIALS.length < 7)
                || id == OAK_STAIRS || id == SPRUCE_STAIRS || id == BIRCH_STAIRS
                || id == OAK_SLAB || id == SPRUCE_SLAB || id == BIRCH_SLAB
                || id == BAMBOO_BLK || id == MANGROVE_ROOTS || id == AZALEA || id == FLOWERING_AZALEA
                || id == SHORT_GRASS || id == TALL_GRASS || id == FERN || id == DEAD_BUSH
                || id == DANDELION || id == POPPY || id == CORNFLOWER || id == OXEYE_DAISY
                || id == PINK_PETALS || (id >= BLUE_ORCHID && id <= PEONY)
                || id == SUGAR_CANE || id == VINE || id == SWEET_BERRY_BUSH
                || id == MOSS_BLOCK || id == MOSS_CARPET || id == HAY_BLOCK || id == DRIED_KELP_BLOCK
                || id == BEE_NEST || id == BEEHIVE || id == SCAFFOLDING || id == TNT;
    }
    /** Rendered as a full isometric cube in inventories. */
    public static boolean cubeIcon(int id) {
        if (id == BARRIER) return false;
        int r = render[id];
        return r == R_CUBE || r == R_CACTUS || r == R_CHEST || r == R_DIRT_PATH || r == R_END_PORTAL_FRAME
                || r == R_PISTON || r == R_OBSERVER || r == R_SHULKER_BOX;
    }

    /** Multi-part selection & collision boxes {minX, minY, minZ, maxX, maxY, maxZ}. */
    public static float[][] boxes(int id, int meta) {
        if (isStairs(id)) {
            boolean top = (meta & 4) != 0;
            float baseY0 = top ? 0.5f : 0f, baseY1 = top ? 1f : 0.5f;
            float stepY0 = top ? 0f : 0.5f, stepY1 = top ? 0.5f : 1f;
            int dir = meta & 3;
            float[] base = {0f, baseY0, 0f, 1f, baseY1, 1f};
            float[] step;
            if (dir == 0) step = new float[]{0f, stepY0, 0.5f, 1f, stepY1, 1f};
            else if (dir == 1) step = new float[]{0f, stepY0, 0f, 1f, stepY1, 0.5f};
            else if (dir == 2) step = new float[]{0.5f, stepY0, 0f, 1f, stepY1, 1f};
            else step = new float[]{0f, stepY0, 0f, 0.5f, stepY1, 1f};
            return new float[][]{base, step};
        }
        if (id == CAULDRON) {
            float p = 1f / 16f;
            return new float[][]{
                {0f, 0f, 0f, 1f, 4 * p, 1f},
                {0f, 4 * p, 0f, 1f, 1f, 2 * p},
                {0f, 4 * p, 14 * p, 1f, 1f, 1f},
                {0f, 4 * p, 2 * p, 2 * p, 1f, 14 * p},
                {14 * p, 4 * p, 2 * p, 1f, 1f, 14 * p}
            };
        }
        if (id == HOPPER) {
            float p = 1f / 16f;
            int sd = meta & 7;
            float sx0 = sd == 4 ? 0f : (sd == 5 ? 12 * p : 6 * p);
            float sz0 = sd == 2 ? 0f : (sd == 3 ? 12 * p : 6 * p);
            float sy0 = (sd >= 2 && sd <= 5) ? 4 * p : 0f;
            return new float[][]{
                {0f, 10 * p, 0f, 1f, 1f, 1f},
                {4 * p, 4 * p, 4 * p, 12 * p, 10 * p, 12 * p},
                {sx0, sy0, sz0, sx0 + 4 * p, sy0 + 4 * p, sz0 + 4 * p}
            };
        }
        if (isAnvil(id)) {
            float p = 1f / 16f;
            if ((meta & 1) != 0) {
                return new float[][]{
                    {2 * p, 0f, 2 * p, 14 * p, 4 * p, 14 * p},
                    {4 * p, 4 * p, 6 * p, 12 * p, 10 * p, 10 * p},
                    {0f, 10 * p, 3 * p, 1f, 1f, 13 * p}
                };
            }
            return new float[][]{
                {2 * p, 0f, 2 * p, 14 * p, 4 * p, 14 * p},
                {6 * p, 4 * p, 4 * p, 10 * p, 10 * p, 12 * p},
                {3 * p, 10 * p, 0f, 13 * p, 1f, 1f}
            };
        }
        if (Variants.type(id) == OAK_FENCE_GATE) {
            float p = 1f / 16f;
            if ((meta & 4) != 0) {
                int d = meta & 3;
                if (d == 0) return new float[][]{{0f, 0f, 7 * p, 2 * p, 1f, 15 * p}, {14 * p, 0f, 7 * p, 1f, 1f, 15 * p}};
                if (d == 1) return new float[][]{{0f, 0f, 1 * p, 2 * p, 1f, 9 * p}, {14 * p, 0f, 1 * p, 1f, 1f, 9 * p}};
                if (d == 2) return new float[][]{{7 * p, 0f, 0f, 15 * p, 1f, 2 * p}, {7 * p, 0f, 14 * p, 15 * p, 1f, 1f}};
                return new float[][]{{1 * p, 0f, 0f, 9 * p, 1f, 2 * p}, {1 * p, 0f, 14 * p, 9 * p, 1f, 1f}};
            }
            return new float[][]{bounds(id, meta)};
        }
        if (id == DECORATED_POT) {
            float p = 1f / 16f;
            return new float[][]{
                {1 * p, 0f, 1 * p, 15 * p, 14 * p, 15 * p},
                {4 * p, 14 * p, 4 * p, 12 * p, 1f, 12 * p}
            };
        }
        if (id == HEAVY_CORE_BLK) {
            return new float[][]{{4f / 16f, 0f, 4f / 16f, 12f / 16f, 8f / 16f, 12f / 16f}};
        }
        return new float[][]{bounds(id, meta)};
    }

    /** Exact selection wireframe bounding box {minX, minY, minZ, maxX, maxY, maxZ} matching Minecraft shapes. */
    public static float[] bounds(int id) { return bounds(id, 0); }

    public static float[] bounds(int id, int meta) {
        if (Variants.banner(id)) id=OAK_SIGN;
        id = Variants.type(id);
        if (isWoodDoor(id)) id = OAK_DOOR;
        if (id==Variants.SENSOR) id=SCULK_SENSOR;
        if (id==Variants.POT) return new float[]{0.3125f,0,0.3125f,0.6875f,0.375f,0.6875f};
        switch (id) {
            case DANDELION:
            case POPPY:
            case CORNFLOWER:
            case OXEYE_DAISY:
                return new float[]{0.31f, 0f, 0.31f, 0.69f, 0.62f, 0.69f};
            case SHORT_GRASS:
            case TALL_GRASS:
            case FERN:
            case DEAD_BUSH:
            case OAK_SAPLING:
            case SWEET_BERRY_BUSH:
            case SEAGRASS:
            case KELP:
                return new float[]{0.12f, 0f, 0.12f, 0.88f, 0.85f, 0.88f};
            case SUGAR_CANE:
                return new float[]{0.12f, 0f, 0.12f, 0.88f, 1.0f, 0.88f};
            case TORCH:
            case SOUL_TORCH:
            case REDSTONE_TORCH:
            case REDSTONE_TORCH_OFF:
                if (meta == 1) return new float[]{0f, 3f / 16f, 5.5f / 16f, 5.5f / 16f, 13.5f / 16f, 10.5f / 16f};
                if (meta == 2) return new float[]{10.5f / 16f, 3f / 16f, 5.5f / 16f, 1f, 13.5f / 16f, 10.5f / 16f};
                if (meta == 3) return new float[]{5.5f / 16f, 3f / 16f, 0f, 10.5f / 16f, 13.5f / 16f, 5.5f / 16f};
                if (meta == 4) return new float[]{5.5f / 16f, 3f / 16f, 10.5f / 16f, 10.5f / 16f, 13.5f / 16f, 1f};
                return new float[]{0.38f, 0f, 0.38f, 0.62f, 0.64f, 0.62f};
            case MOB_HEAD: {
                int headType = (meta & 0xFF) / 20;
                int orient = (meta & 0xFF) % 20;
                if (headType == 5) {
                    if (orient == 16) return new float[]{0f, 2f / 16f, 2f / 16f, 12f / 16f, 14f / 16f, 14f / 16f};
                    if (orient == 17) return new float[]{4f / 16f, 2f / 16f, 2f / 16f, 1f, 14f / 16f, 14f / 16f};
                    if (orient == 18) return new float[]{2f / 16f, 2f / 16f, 0f, 14f / 16f, 14f / 16f, 12f / 16f};
                    if (orient == 19) return new float[]{2f / 16f, 2f / 16f, 4f / 16f, 14f / 16f, 14f / 16f, 1f};
                    return new float[]{2f / 16f, 0f, 2f / 16f, 14f / 16f, 12f / 16f, 14f / 16f};
                }
                if (orient == 16) return new float[]{0f, 4f / 16f, 4f / 16f, 8f / 16f, 12f / 16f, 12f / 16f};
                if (orient == 17) return new float[]{8f / 16f, 4f / 16f, 4f / 16f, 1f, 12f / 16f, 12f / 16f};
                if (orient == 18) return new float[]{4f / 16f, 4f / 16f, 0f, 12f / 16f, 12f / 16f, 8f / 16f};
                if (orient == 19) return new float[]{4f / 16f, 4f / 16f, 8f / 16f, 12f / 16f, 12f / 16f, 1f};
                return new float[]{4f / 16f, 0f, 4f / 16f, 12f / 16f, 8f / 16f, 12f / 16f};
            }
            case REDSTONE_WIRE:
                return new float[]{0f, 0f, 0f, 1f, 1.5f / 16f, 1f};
            case REPEATER:
            case REPEATER_ON:
            case COMPARATOR:
            case COMPARATOR_ON:
                return new float[]{0f, 0f, 0f, 1f, 2f / 16f, 1f};
            case PISTON_HEAD: {
                int dir = meta & 7;
                if (dir == 0) return new float[]{0f, 0f, 0f, 1f, 4f / 16f, 1f};
                if (dir == 1) return new float[]{0f, 12f / 16f, 0f, 1f, 1f, 1f};
                if (dir == 2) return new float[]{0f, 0f, 0f, 1f, 1f, 4f / 16f};
                if (dir == 3) return new float[]{0f, 0f, 12f / 16f, 1f, 1f, 1f};
                if (dir == 4) return new float[]{0f, 0f, 0f, 4f / 16f, 1f, 1f};
                return new float[]{12f / 16f, 0f, 0f, 1f, 1f, 1f};
            }
            case LEVER: {
                int face = meta & 7;
                boolean on = (meta & 8) != 0;
                float low = on ? 0 : .25f, high = on ? .75f : 1;
                if (face == 1) return new float[]{0,low,.3125f,.625f,high,.6875f};
                if (face == 2) return new float[]{.375f,low,.3125f,1,high,.6875f};
                if (face == 3) return new float[]{.3125f,low,0,.6875f,high,.625f};
                if (face == 4) return new float[]{.3125f,low,.375f,.6875f,high,1};
                if (face == 5) return new float[]{.3125f,.375f,1-high,.6875f,1,1-low};
                return new float[]{.3125f,0,low,.6875f,.625f,high};
            }
            case STONE_BUTTON:
            case OAK_BUTTON: {
                int face = meta & 7;
                float th = (meta & 8) != 0 ? (1f / 16f) : (2f / 16f);
                if (face == 1) return new float[]{0f, 6f / 16f, 5f / 16f, th, 10f / 16f, 11f / 16f};
                if (face == 2) return new float[]{1f - th, 6f / 16f, 5f / 16f, 1f, 10f / 16f, 11f / 16f};
                if (face == 3) return new float[]{5f / 16f, 6f / 16f, 0f, 11f / 16f, 10f / 16f, th};
                if (face == 4) return new float[]{5f / 16f, 6f / 16f, 1f - th, 11f / 16f, 10f / 16f, 1f};
                if (face == 5) return new float[]{5f / 16f, 1f - th, 6f / 16f, 11f / 16f, 1f, 10f / 16f};
                return new float[]{5f / 16f, 0f, 6f / 16f, 11f / 16f, th, 10f / 16f};
            }
            case STONE_PRESSURE_PLATE:
                return new float[]{1f / 16f, 0f, 1f / 16f, 15f / 16f, (meta & 15) > 0 ? (0.5f / 16f) : (1f / 16f), 15f / 16f};
            case OAK_TRAPDOOR:
            case IRON_TRAPDOOR: {
                float th = 3f / 16f;
                boolean open = (meta & 4) != 0;
                boolean top = (meta & 8) != 0;
                if (!open) return top ? new float[]{0f, 1f - th, 0f, 1f, 1f, 1f} : new float[]{0f, 0f, 0f, 1f, th, 1f};
                int dir = meta & 3;
                if (dir == 0) return new float[]{0f, 0f, 1f - th, 1f, 1f, 1f};
                if (dir == 1) return new float[]{0f, 0f, 0f, 1f, 1f, th};
                if (dir == 2) return new float[]{1f - th, 0f, 0f, 1f, 1f, 1f};
                return new float[]{0f, 0f, 0f, th, 1f, 1f};
            }
            case RAIL: {
                int sh = meta & 7;
                return new float[]{0f, 0f, 0f, 1f, (sh >= 2 && sh <= 5) ? 0.5f : (2f / 16f), 1f};
            }
            case LADDER:
            case VINE: {
                int dir = meta & 3;
                float th = 2f / 16f;
                if (dir == 0) return new float[]{0f, 0f, 1f - th, 1f, 1f, 1f};
                if (dir == 1) return new float[]{0f, 0f, 0f, 1f, 1f, th};
                if (dir == 2) return new float[]{0f, 0f, 0f, th, 1f, 1f};
                return new float[]{1f - th, 0f, 0f, 1f, 1f, 1f};
            }
            case GLOW_LICHEN:
                return new float[]{0f, 0f, 0f, 1f, 1f / 16f, 1f};
            case POINTED_DRIPSTONE:
                return new float[]{5f/16,(meta&1)==0?5f/16:0,5f/16,11f/16,(meta&1)==0?1:11f/16,11f/16};
            case AMETHYST_CLUSTER:
            case CAVE_VINES:
                return new float[]{3f / 16f, 0f, 3f / 16f, 13f / 16f, 1f, 13f / 16f};
            case SCULK_SENSOR:
            case SCULK_SHRIEKER:
                return new float[]{0f, 0f, 0f, 1f, 8f / 16f, 1f};
            case AZALEA:
            case FLOWERING_AZALEA:
                return new float[]{0f, 0f, 0f, 1f, 1f, 1f};
            case ANVIL:
            case CHIPPED_ANVIL:
            case DAMAGED_ANVIL:
                return (meta & 1) != 0 ? new float[]{0f, 0f, 2f / 16f, 1f, 1f, 14f / 16f}
                        : new float[]{2f / 16f, 0f, 0f, 14f / 16f, 1f, 1f};
            case DRAGON_EGG:
                return new float[]{1f / 16f, 0f, 1f / 16f, 15f / 16f, 1f, 15f / 16f};
            case SNOW_LAYER:
                return new float[]{0f, 0f, 0f, 1f, 2f / 16f, 1f};
            case CAMPFIRE:
            case SOUL_CAMPFIRE:
                return new float[]{0f, 0f, 0f, 1f, 7f / 16f, 1f};
            case CACTUS:
                return new float[]{1f / 16f, 0f, 1f / 16f, 15f / 16f, 1.0f, 15f / 16f};
            case CHEST:
            case ENDER_CHEST:
            case TRAPPED_CHEST:
                return new float[]{1f / 16f, 0f, 1f / 16f, 15f / 16f, 14f / 16f, 15f / 16f};
            case FIRE:
            case SOUL_FIRE:
                return new float[]{0f, 0f, 0f, 1f, 0.25f, 1f};
            case LIGHTNING_ROD:
            case END_ROD: {
                int dir = meta & 7;
                if (dir == 2 || dir == 3) return new float[]{6f / 16f, 6f / 16f, 0f, 10f / 16f, 10f / 16f, 1f};
                if (dir == 4 || dir == 5) return new float[]{0f, 6f / 16f, 6f / 16f, 1f, 10f / 16f, 10f / 16f};
                return new float[]{6f / 16f, 0f, 6f / 16f, 10f / 16f, 1f, 10f / 16f};
            }
            case CHAIN:
                return new float[]{6f / 16f, 0f, 6f / 16f, 10f / 16f, 1f, 10f / 16f};
            case OAK_SIGN:
                if ((meta & 4) != 0) {
                    int dir = meta & 3;
                    float th = 2f / 16f;
                    if (dir == 0) return new float[]{0f, 4f / 16f, 1f - th, 1f, 12f / 16f, 1f};
                    if (dir == 1) return new float[]{0f, 4f / 16f, 0f, 1f, 12f / 16f, th};
                    if (dir == 2) return new float[]{1f - th, 4f / 16f, 0f, 1f, 12f / 16f, 1f};
                    return new float[]{0f, 4f / 16f, 0f, th, 12f / 16f, 1f};
                }
                return new float[]{0.25f, 0f, 0.25f, 0.75f, 1.0f, 0.75f};
            case CAKE:
                return new float[]{1f / 16f, 0f, 1f / 16f, 15f / 16f, 8f / 16f, 15f / 16f};
            case RED_BED:
                return new float[]{0f, 0f, 0f, 1f, 9f / 16f, 1f};
            case BELL:
                return new float[]{3f / 16f, 0f, 3f / 16f, 13f / 16f, 15f / 16f, 13f / 16f};
            case LANTERN:
            case SOUL_LANTERN:
                if ((meta & 1) != 0) return new float[]{5f / 16f, 1f / 16f, 5f / 16f, 11f / 16f, 10f / 16f, 11f / 16f};
                return new float[]{5f / 16f, 0f, 5f / 16f, 11f / 16f, 9f / 16f, 11f / 16f};
            case BREWING_STAND:
                return new float[]{1f / 16f, 0f, 1f / 16f, 15f / 16f, 14f / 16f, 15f / 16f};
            case GRINDSTONE:
                return new float[]{2f / 16f, 0f, 2f / 16f, 14f / 16f, 1.0f, 14f / 16f};
            case STONECUTTER:
                return new float[]{0f, 0f, 0f, 1f, 9f / 16f, 1f};
            case LECTERN:
                return new float[]{0f, 0f, 0f, 1f, 14f / 16f, 1f};
            case DIRT_PATH:
                return new float[]{0f, 0f, 0f, 1f, 15f / 16f, 1f};
            case END_PORTAL_FRAME:
                return new float[]{0f, 0f, 0f, 1f, 13f / 16f, 1f};
            case ENCHANTING_TABLE:
                return new float[]{0f, 0f, 0f, 1f, 12f / 16f, 1f};
            case LILY_PAD:
            case PINK_PETALS:
                return new float[]{1f / 16f, 0f, 1f / 16f, 15f / 16f, 1f / 16f, 15f / 16f};
            case OAK_DOOR:
            case IRON_DOOR: {
                float th = 3f / 16f;
                int dir = meta & 3;
                boolean open = (meta & 4) != 0;
                int eff = open ? ((dir + 2) & 3) : dir;
                if (eff == 0) return new float[]{0f, 0f, 0f, 1f, 1f, th};
                if (eff == 1) return new float[]{0f, 0f, 1f - th, 1f, 1f, 1f};
                if (eff == 2) return new float[]{0f, 0f, 0f, th, 1f, 1f};
                return new float[]{1f - th, 0f, 0f, 1f, 1f, 1f};
            }
            case OAK_FENCE_GATE: {
                int dir = meta & 3;
                return (dir == 0 || dir == 1)
                        ? new float[]{0f, 0f, 6f / 16f, 1f, 1f, 10f / 16f}
                        : new float[]{6f / 16f, 0f, 0f, 10f / 16f, 1f, 1f};
            }
            case DAYLIGHT_DETECTOR:
                return new float[]{0f, 0f, 0f, 1f, 6f / 16f, 1f};
            case TRIPWIRE_HOOK: {
                int dir = meta & 3;
                if (dir == 0) return new float[]{5f / 16f, 1f / 16f, 10f / 16f, 11f / 16f, 10f / 16f, 1f};
                if (dir == 1) return new float[]{5f / 16f, 1f / 16f, 0f, 11f / 16f, 10f / 16f, 6f / 16f};
                if (dir == 2) return new float[]{10f / 16f, 1f / 16f, 5f / 16f, 1f, 10f / 16f, 11f / 16f};
                return new float[]{0f, 1f / 16f, 5f / 16f, 6f / 16f, 10f / 16f, 11f / 16f};
            }
            case TRIPWIRE:
                return new float[]{0f, 0f, 0f, 1f, (meta & 2) != 0 ? (1.5f / 16f) : (2f / 16f), 1f};
            case SCAFFOLDING:
                return new float[]{0f, 0f, 0f, 1f, 1f, 1f};
            case DECORATED_POT:
                return new float[]{1f / 16f, 0f, 1f / 16f, 15f / 16f, 1f, 15f / 16f};
            case HEAVY_CORE_BLK:
                return new float[]{4f / 16f, 0f, 4f / 16f, 12f / 16f, 8f / 16f, 12f / 16f};
            case SEA_PICKLE: {
                int cnt = (meta & 3) + 1;
                if (cnt == 1) return new float[]{6f / 16f, 0f, 6f / 16f, 10f / 16f, 6f / 16f, 10f / 16f};
                if (cnt == 2) return new float[]{3f / 16f, 0f, 3f / 16f, 13f / 16f, 6f / 16f, 13f / 16f};
                return new float[]{2f / 16f, 0f, 2f / 16f, 14f / 16f, 7f / 16f, 14f / 16f};
            }
            case BAMBOO_BLK:
                return new float[]{5f / 16f, 0f, 5f / 16f, 11f / 16f, 1f, 11f / 16f};
            case RED_MUSHROOM_BLK:
            case BROWN_MUSHROOM_BLK:
            case CRIMSON_FUNGUS:
            case WARPED_FUNGUS:
                return new float[]{5f / 16f, 0f, 5f / 16f, 11f / 16f, 6f / 16f, 11f / 16f};
            case BLUE_ORCHID:
            case ALLIUM:
            case AZURE_BLUET:
            case RED_TULIP:
            case ORANGE_TULIP:
            case WHITE_TULIP:
            case PINK_TULIP:
            case LILY_OF_THE_VALLEY:
            case WITHER_ROSE:
            case TORCHFLOWER:
                return new float[]{5f / 16f, 0f, 5f / 16f, 11f / 16f, 10f / 16f, 11f / 16f};
            case HANGING_ROOTS:
                return new float[]{2f / 16f, 10f / 16f, 2f / 16f, 14f / 16f, 1f, 14f / 16f};
            case SPORE_BLOSSOM:
                return new float[]{2f / 16f, 13f / 16f, 2f / 16f, 14f / 16f, 1f, 14f / 16f};
            case BIG_DRIPLEAF:
                return new float[]{2f / 16f, 0f, 2f / 16f, 14f / 16f, 1f, 14f / 16f};
            case WHEAT_CROP:
            case CARROT_CROP:
            case POTATO_CROP:
            case BEETROOT_CROP:
            case NETHER_WART_CROP:
                return new float[]{0f, 0f, 0f, 1f, 8f / 16f, 1f};
            default:
                if (isBed(id)) return new float[]{0f, 0f, 0f, 1f, 9f / 16f, 1f};
                if (isShulkerBox(id)) return new float[]{0f, 0f, 0f, 1f, 1f, 1f};
                if (isCarpet(id)) return new float[]{0f, 0f, 0f, 1f, 1f / 16f, 1f};
                if (isSlab(id)) {
                    if ((meta & 2) != 0) return new float[]{0f, 0f, 0f, 1f, 1f, 1f};
                    return (meta & 1) != 0 ? new float[]{0f, 0.5f, 0f, 1f, 1f, 1f} : new float[]{0f, 0f, 0f, 1f, 0.5f, 1f};
                }
                if (isCandle(id)) {
                    int cnt = (meta & 3) + 1;
                    if (cnt == 1) return new float[]{7f / 16f, 0f, 7f / 16f, 9f / 16f, 6f / 16f, 9f / 16f};
                    if (cnt == 2) return new float[]{5f / 16f, 0f, 6f / 16f, 11f / 16f, 6f / 16f, 9f / 16f};
                    if (cnt == 3) return new float[]{5f / 16f, 0f, 6f / 16f, 11f / 16f, 6f / 16f, 11f / 16f};
                    return new float[]{5f / 16f, 0f, 5f / 16f, 11f / 16f, 6f / 16f, 11f / 16f};
                }
                if (isPressurePlate(id)) return new float[]{1f / 16f, 0f, 1f / 16f, 15f / 16f, (meta & 15) > 0 ? (0.5f / 16f) : (1f / 16f), 15f / 16f};
                if (isRail(id)) {
                    int sh = meta & 7;
                    return new float[]{0f, 0f, 0f, 1f, (sh >= 2 && sh <= 5) ? 0.5f : (2f / 16f), 1f};
                }
                if (isSapling(id)) return new float[]{2f / 16f, 0f, 2f / 16f, 14f / 16f, 12f / 16f, 14f / 16f};
                if (render[id] == R_CROSS) return new float[]{2f / 16f, 0f, 2f / 16f, 14f / 16f, 14f / 16f, 14f / 16f};
                if (render[id] == R_WALL) return new float[]{4f / 16f, 0f, 4f / 16f, 12f / 16f, 1f, 12f / 16f};
                if (render[id] == R_CONDUIT) return new float[]{5f / 16f, 5f / 16f, 5f / 16f, 11f / 16f, 11f / 16f, 11f / 16f};
                return new float[]{0f, 0f, 0f, 1f, 1f, 1f};
        }
    }
}
