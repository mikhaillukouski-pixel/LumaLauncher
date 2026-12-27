package javacraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Central catalog of all 78 Minecraft 1.21.1 mobs (IDs 0..77): stats, textures, audio, spawn eggs, aliases. */
public final class MobRegistry {
    public static final int PIG = 0, COW = 1, SHEEP = 2, CHICKEN = 3;
    public static final int ZOMBIE = 4, SKELETON = 5, CREEPER = 6, SPIDER = 7;
    public static final int VILLAGER = 8, ZOMBIE_VILLAGER = 9;
    public static final int HUSK = 10, DROWNED = 11, STRAY = 12, BOGGED = 13, PHANTOM = 14;
    public static final int WITCH = 15, SLIME = 16, SILVERFISH = 17, GUARDIAN = 18, ELDER_GUARDIAN = 19, BREEZE = 20;
    public static final int PILLAGER = 21, VINDICATOR = 22, EVOKER = 23, VEX = 24, RAVAGER = 25;
    public static final int ENDER_DRAGON = 26, WITHER = 27, WARDEN = 28;
    public static final int CAVE_SPIDER = 29, WOLF = 30, BEE = 31, IRON_GOLEM = 32, POLAR_BEAR = 33, PANDA = 34;
    public static final int LLAMA = 35, TRADER_LLAMA = 36, DOLPHIN = 37, GOAT = 38;
    public static final int ZOMBIFIED_PIGLIN = 39, PIGLIN = 40, PIGLIN_BRUTE = 41, HOGLIN = 42, ZOGLIN = 43;
    public static final int GHAST = 44, BLAZE = 45, WITHER_SKELETON = 46, MAGMA_CUBE = 47, STRIDER = 48;
    public static final int ENDERMAN = 49, SHULKER = 50, ENDERMITE = 51;
    public static final int MOOSHROOM = 52, RABBIT = 53, HORSE = 54, DONKEY = 55, MULE = 56, CAMEL = 57;
    public static final int CAT = 58, OCELOT = 59, PARROT = 60, FOX = 61, ARMADILLO = 62, SNIFFER = 63, SNOW_GOLEM = 64;
    public static final int TURTLE = 65, AXOLOTL = 66, FROG = 67, TADPOLE = 68, COD = 69, SALMON = 70;
    public static final int TROPICAL_FISH = 71, PUFFERFISH = 72, SQUID = 73, GLOW_SQUID = 74;
    public static final int ALLAY = 75, BAT = 76, WANDERING_TRADER = 77;
    public static final int COUNT = 78;

    // Unified projectile types shared by Player, MobAI, Entities & MobModels
    public static final int PROJ_ARROW = 0, PROJ_POISON_ARROW = 1, PROJ_SLOWNESS_ARROW = 2, PROJ_SPECTRAL_ARROW = 3;
    public static final int PROJ_SNOWBALL = 4, PROJ_EGG = 5, PROJ_ENDER_PEARL = 6, PROJ_WIND_CHARGE = 7, PROJ_TRIDENT = 8;
    public static final int PROJ_FIREBALL = 9, PROJ_SMALL_FIREBALL = 10, PROJ_WITHER_SKULL = 11, PROJ_BLUE_WITHER_SKULL = 12;
    public static final int PROJ_SHULKER_BULLET = 13, PROJ_LLAMA_SPIT = 14, PROJ_DRAGON_FIREBALL = 15;

    // 16 official wool / collar / shulker tint colors (ARGB)
    public static final int[] DYE_COLORS = {
            0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA,
            0xFFFED83D, 0xFF80C71F, 0xFFF38BAA, 0xFF474F52,
            0xFF9D9D97, 0xFF169C9C, 0xFF8932B8, 0xFF3C44AA,
            0xFF835432, 0xFF5E7C16, 0xFFB02E26, 0xFF1D1D21
    };

    private static final String[] SHULKER_DYE_KEYS = {
            "white", "orange", "magenta", "light_blue",
            "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue",
            "brown", "green", "red", "black"
    };

    private static final String[] WOLF_VARIANTS = {
            "pale", "ashen", "black", "chestnut", "rusty", "snowy", "spotted", "striped", "woods"
    };

    private static final String[] CAT_VARIANTS = {
            "tabby", "black", "red", "siamese", "british_shorthair", "calico",
            "persian", "ragdoll", "white", "jellie", "all_black"
    };

    private static final String[] PARROT_VARIANTS = {
            "parrot_red_blue", "parrot_blue", "parrot_green", "parrot_yellow_blue", "parrot_grey"
    };

    private static final String[] AXOLOTL_VARIANTS = {
            "lucy", "wild", "gold", "cyan", "blue"
    };

    private static final String[] PANDA_VARIANTS = {
            "panda", "lazy_panda", "worried_panda", "playful_panda", "weak_panda", "aggressive_panda", "brown_panda"
    };

    private static final String[] HORSE_VARIANTS = {
            "horse_brown", "horse_white", "horse_creamy", "horse_chestnut", "horse_black", "horse_gray", "horse_darkbrown"
    };

    private static final String[] LLAMA_VARIANTS = {"creamy", "white", "brown", "gray"};

    private static final String[] RABBIT_VARIANTS = {
            "brown", "white", "black", "white_splotched", "gold", "salt", "caerbannog", "toast"
    };

    public static final class Spec {
        public final int id;
        public final String key, nameRu, texPath;
        public final boolean hostileDefault, soundHostile, undead, fireImmune, aquatic, flying, boss;
        public final float maxHealth, hw, height, speed, attackDmg;
        public final int eggBase, eggSpot;
        public final String sndHurt, sndDeath, sndAmb, ambSubRu;
        public final float pitchMin, pitchMax;

        Spec(int id, String key, String nameRu, String texPath,
             boolean hostileDefault, boolean soundHostile, boolean undead, boolean fireImmune,
             boolean aquatic, boolean flying, boolean boss,
             float maxHealth, float hw, float height, float speed, float attackDmg,
             int eggBase, int eggSpot,
             String sndHurt, String sndDeath, String sndAmb, String ambSubRu,
             float pitchMin, float pitchMax) {
            this.id = id;
            this.key = key;
            this.nameRu = nameRu;
            this.texPath = texPath;
            this.hostileDefault = hostileDefault;
            this.soundHostile = soundHostile;
            this.undead = undead;
            this.fireImmune = fireImmune;
            this.aquatic = aquatic;
            this.flying = flying;
            this.boss = boss;
            this.maxHealth = maxHealth;
            this.hw = hw;
            this.height = height;
            this.speed = speed;
            this.attackDmg = attackDmg;
            this.eggBase = eggBase;
            this.eggSpot = eggSpot;
            this.sndHurt = sndHurt;
            this.sndDeath = sndDeath;
            this.sndAmb = sndAmb;
            this.ambSubRu = ambSubRu;
            this.pitchMin = pitchMin;
            this.pitchMax = pitchMax;
        }
    }

    public static final Spec[] SPECS = new Spec[COUNT];
    private static final Map<String, Spec> BY_KEY = new HashMap<>();

    static {
        reg(PIG, "pig", "Свинья", "entity/pig/pig", false, false, false, false, false, false, false,
                10, 0.42f, 0.90f, 0.06f, 0, 0xF0A5A2, 0xDB635F,
                "mob/pig/say", "mob/pig/death", "mob/pig/say", "Хрюканье свиньи", 0.85f, 1.15f);
        reg(COW, "cow", "Корова", "entity/cow/cow", false, false, false, false, false, false, false,
                10, 0.45f, 1.35f, 0.058f, 0, 0x443626, 0xA1A1A1,
                "mob/cow/hurt", "mob/cow/hurt", "mob/cow/say", "Мычание коровы", 0.85f, 1.15f);
        reg(SHEEP, "sheep", "Овца", "entity/sheep/sheep", false, false, false, false, false, false, false,
                8, 0.42f, 1.25f, 0.058f, 0, 0xE7E7E7, 0xFFB5B5,
                "mob/sheep/say", "mob/sheep/say", "mob/sheep/say", "Блеяние овцы", 0.85f, 1.15f);
        reg(CHICKEN, "chicken", "Курица", "entity/chicken", false, false, false, false, false, false, false,
                4, 0.25f, 0.68f, 0.065f, 0, 0xA1A1A1, 0xFF0000,
                "mob/chicken/hurt", "mob/chicken/hurt", "mob/chicken/say", "Кудахтанье курицы", 0.85f, 1.15f);
        reg(ZOMBIE, "zombie", "Зомби", "entity/zombie/zombie", true, true, true, false, false, false, false,
                20, 0.30f, 1.95f, 0.085f, 3, 0x00AFAF, 0x799C65,
                "mob/zombie/hurt", "mob/zombie/death", "mob/zombie/say", "Стон зомби", 0.85f, 1.15f);
        reg(SKELETON, "skeleton", "Скелет", "entity/skeleton/skeleton", true, true, true, false, false, false, false,
                20, 0.30f, 1.92f, 0.085f, 2, 0xC1C1C1, 0x494949,
                "mob/skeleton/hurt", "mob/skeleton/death", "mob/skeleton/say", "Гремит скелет", 0.88f, 1.12f);
        reg(CREEPER, "creeper", "Крипер", "entity/creeper/creeper", true, true, false, false, false, false, false,
                20, 0.30f, 1.70f, 0.085f, 0, 0x0DA70B, 0x000000,
                "mob/creeper/say", "mob/creeper/death", null, null, 0.90f, 1.10f);
        reg(SPIDER, "spider", "Паук", "entity/spider/spider", true, true, false, false, false, false, false,
                16, 0.70f, 0.90f, 0.110f, 2, 0x342D27, 0xA80E0E,
                "mob/spider/say", "mob/spider/death", "mob/spider/say", "Шипение паука", 0.90f, 1.15f);
        reg(VILLAGER, "villager", "Житель", "entity/villager/villager", false, false, false, false, false, false, false,
                20, 0.30f, 1.95f, 0.06f, 0, 0x563C33, 0xBD8B72,
                "mob/villager/hit", "mob/villager/death", "mob/villager/idle", "Бормотание жителя", 0.90f, 1.12f);
        reg(ZOMBIE_VILLAGER, "zombie_villager", "Зомби-житель", "entity/zombie_villager/zombie_villager", true, true, true, false, false, false, false,
                20, 0.30f, 1.95f, 0.085f, 3, 0x563C33, 0x799C65,
                "mob/zombie_villager/hurt", "mob/zombie_villager/death", "mob/zombie_villager/say", "Стон зомби-жителя", 0.88f, 1.12f);

        // Overworld Undead (10..14)
        reg(HUSK, "husk", "Кадавр", "entity/zombie/husk", true, true, true, false, false, false, false,
                20, 0.30f, 1.95f, 0.085f, 3, 0x797061, 0xE6CC94,
                "mob/husk/hurt", "mob/husk/death", "mob/husk/idle", "Стон кадавра", 0.88f, 1.12f);
        reg(DROWNED, "drowned", "Утопленник", "entity/zombie/drowned", true, true, true, false, true, false, false,
                20, 0.30f, 1.95f, 0.085f, 3, 0x8FF1D7, 0x799C65,
                "mob/drowned/hurt", "mob/drowned/death", "mob/drowned/idle", "Бульканье утопленника", 0.88f, 1.12f);
        reg(STRAY, "stray", "Зимогор", "entity/skeleton/stray", true, true, true, false, false, false, false,
                20, 0.30f, 1.92f, 0.085f, 2, 0x617677, 0xDDEAEA,
                "mob/stray/hurt", "mob/stray/death", "mob/stray/idle", "Хруст зимогора", 0.88f, 1.12f);
        reg(BOGGED, "bogged", "Болотник", "entity/skeleton/bogged", true, true, true, false, false, false, false,
                16, 0.30f, 1.92f, 0.085f, 2, 0x8A9C72, 0x314D24,
                "mob/bogged/hurt", "mob/bogged/death", "mob/bogged/ambient", "Скрежет болотника", 0.88f, 1.12f);
        reg(PHANTOM, "phantom", "Фантом", "entity/phantom", true, true, true, false, false, true, false,
                20, 0.45f, 0.50f, 0.140f, 3, 0x43518A, 0x88FF00,
                "mob/phantom/hurt", "mob/phantom/death", "mob/phantom/idle", "Крик фантома", 0.90f, 1.12f);

        // Caves, Structures & Trial Chambers (15..20)
        reg(WITCH, "witch", "Ведьма", "entity/witch", true, true, false, false, false, false, false,
                26, 0.30f, 1.95f, 0.082f, 0, 0x340000, 0x51A03E,
                "entity/witch/hurt", "entity/witch/death", "entity/witch/ambient", "Смех ведьмы", 0.90f, 1.10f);
        reg(SLIME, "slime", "Слизень", "entity/slime/slime", true, true, false, false, false, false, false,
                16, 1.02f, 2.04f, 0.075f, 4, 0x51A03E, 0x7EBF6E,
                "mob/slime/big", "mob/slime/big", "mob/slime/small", "Хлюпанье слизня", 0.85f, 1.15f);
        reg(SILVERFISH, "silverfish", "Чешуйница", "entity/silverfish", true, true, false, false, false, false, false,
                8, 0.22f, 0.30f, 0.095f, 1, 0x6E6E6E, 0x303030,
                "mob/silverfish/hit", "mob/silverfish/kill", "mob/silverfish/say", "Шипение чешуйницы", 0.90f, 1.12f);
        reg(GUARDIAN, "guardian", "Страж", "entity/guardian", true, true, false, false, true, false, false,
                30, 0.425f, 0.85f, 0.085f, 6, 0x5A8272, 0xF17D30,
                "mob/guardian/guardian_hit", "mob/guardian/guardian_death", "mob/guardian/land_idle", "Стон стража", 0.90f, 1.10f);
        reg(ELDER_GUARDIAN, "elder_guardian", "Древний страж", "entity/guardian_elder", true, true, false, false, true, false, false,
                80, 0.99f, 1.99f, 0.065f, 8, 0xCECCBA, 0x747693,
                "mob/guardian/elder_hit", "mob/guardian/elder_death", "mob/guardian/elder_idle", "Рёв древнего стража", 0.88f, 1.04f);
        reg(BREEZE, "breeze", "Вихрь", "entity/breeze/breeze", true, true, false, false, false, false, false,
                30, 0.30f, 1.77f, 0.115f, 2, 0xAF8FE8, 0x62D1EB,
                "mob/breeze/hurt", "mob/breeze/death", "mob/breeze/idle", "Свист вихря", 0.92f, 1.10f);

        // Illagers (21..25)
        reg(PILLAGER, "pillager", "Разбойник", "entity/illager/pillager", true, true, false, false, false, false, false,
                24, 0.30f, 1.95f, 0.088f, 5, 0x532F36, 0x959B9B,
                "mob/pillager/hurt", "mob/pillager/death", "mob/pillager/idle", "Ворчание разбойника", 0.90f, 1.10f);
        reg(VINDICATOR, "vindicator", "Поборник", "entity/illager/vindicator", true, true, false, false, false, false, false,
                24, 0.30f, 1.95f, 0.105f, 13, 0x959B9B, 0x275E61,
                "mob/vindication_illager/hurt", "mob/vindication_illager/death", "mob/vindication_illager/idle", "Рычание поборника", 0.90f, 1.10f);
        reg(EVOKER, "evoker", "Заклинатель", "entity/illager/evoker", true, true, false, false, false, false, false,
                24, 0.30f, 1.95f, 0.080f, 0, 0x959B9B, 0x1E1C1A,
                "mob/evocation_illager/hurt", "mob/evocation_illager/death", "mob/evocation_illager/idle", "Заклинание призывателя", 0.90f, 1.10f);
        reg(VEX, "vex", "Досаждатель", "entity/illager/vex", true, true, false, false, false, true, false,
                14, 0.20f, 0.80f, 0.120f, 9, 0x7A90A4, 0xE8EDF1,
                "mob/vex/hurt", "mob/vex/death", "mob/vex/idle", "Смех досаждателя", 0.92f, 1.12f);
        reg(RAVAGER, "ravager", "Разоритель", "entity/illager/ravager", true, true, false, false, false, false, false,
                100, 0.975f, 2.20f, 0.095f, 12, 0x757470, 0x5B5049,
                "mob/ravager/hurt", "mob/ravager/death", "mob/ravager/idle", "Рёв разорителя", 0.85f, 1.05f);

        // Bosses (26..28)
        reg(ENDER_DRAGON, "ender_dragon", "Дракон Края", "entity/enderdragon/dragon", true, true, false, true, false, true, true,
                200, 2.50f, 3.20f, 0.200f, 10, 0x1C1C1C, 0xE079FA,
                "mob/enderdragon/hit", "mob/enderdragon/end", "mob/enderdragon/growl", "Рёв дракона", 0.88f, 1.05f);
        reg(WITHER, "wither", "Иссушитель", "entity/wither/wither", true, true, true, true, false, true, true,
                300, 0.45f, 3.50f, 0.135f, 0, 0x141414, 0x4D72A0,
                "mob/wither/hurt", "mob/wither/death", "mob/wither/idle", "Грохот иссушителя", 0.88f, 1.05f);
        reg(WARDEN, "warden", "Хранитель", "entity/warden/warden", true, true, false, true, false, false, true,
                500, 0.45f, 2.90f, 0.095f, 30, 0x0F4649, 0x39D6E0,
                "mob/warden/hurt_", "mob/warden/death_", "mob/warden/ambient_", "Стон хранителя", 0.88f, 1.05f);

        // Overworld Neutral (29..38)
        reg(CAVE_SPIDER, "cave_spider", "Пещерный паук", "entity/spider/cave_spider", true, true, false, false, false, false, false,
                12, 0.35f, 0.50f, 0.115f, 2, 0x0C424E, 0xA80E0E,
                "mob/spider/say", "mob/spider/death", "mob/spider/say", "Шипение пещерного паука", 1.15f, 1.35f);
        reg(WOLF, "wolf", "Волк", "entity/wolf/wolf", false, false, false, false, false, false, false,
                8, 0.30f, 0.85f, 0.105f, 4, 0xD7D3D3, 0xCEAF96,
                "mob/wolf/hurt", "mob/wolf/death", "mob/wolf/bark", "Лай волка", 0.90f, 1.12f);
        reg(BEE, "bee", "Пчела", "entity/bee/bee", false, false, false, false, false, true, false,
                10, 0.35f, 0.60f, 0.100f, 2, 0xEDC343, 0x43241B,
                "mob/bee/hurt", "mob/bee/death", "mob/bee/loop", "Жужжание пчелы", 0.95f, 1.10f);
        reg(IRON_GOLEM, "iron_golem", "Железный голем", "entity/iron_golem/iron_golem", false, false, false, false, false, false, false,
                100, 0.70f, 2.70f, 0.075f, 15, 0xDBCDC2, 0x74A332,
                "mob/irongolem/damage", "mob/irongolem/death", "mob/irongolem/hit", "Лязг голема", 0.90f, 1.05f);
        reg(POLAR_BEAR, "polar_bear", "Белый медведь", "entity/bear/polarbear", false, false, false, false, false, false, false,
                30, 0.70f, 1.40f, 0.085f, 6, 0xEEEFF0, 0xD5D6D8,
                "mob/polarbear/hurt", "mob/polarbear/death", "mob/polarbear/idle", "Рёв белого медведя", 0.88f, 1.08f);
        reg(PANDA, "panda", "Панда", "entity/panda/panda", false, false, false, false, false, false, false,
                20, 0.65f, 1.25f, 0.060f, 6, 0xE7E7E7, 0x1B1B22,
                "mob/panda/hurt", "mob/panda/death", "mob/panda/idle", "Ворчание панды", 0.90f, 1.10f);
        reg(LLAMA, "llama", "Лама", "entity/llama/creamy", false, false, false, false, false, false, false,
                22, 0.45f, 1.87f, 0.070f, 1, 0xC09E7D, 0x995F40,
                "mob/llama/hurt", "mob/llama/death", "mob/llama/idle", "Крик ламы", 0.90f, 1.12f);
        reg(TRADER_LLAMA, "trader_llama", "Лама торговца", "entity/llama/white", false, false, false, false, false, false, false,
                22, 0.45f, 1.87f, 0.070f, 1, 0xEAA430, 0x456296,
                "mob/llama/hurt", "mob/llama/death", "mob/llama/idle", "Крик ламы", 0.90f, 1.12f);
        reg(DOLPHIN, "dolphin", "Дельфин", "entity/dolphin", false, false, false, false, true, false, false,
                10, 0.45f, 0.60f, 0.140f, 3, 0x223B4D, 0xF9F9F9,
                "mob/dolphin/hurt", "mob/dolphin/death", "mob/dolphin/idle_water", "Свист дельфина", 0.92f, 1.12f);
        reg(GOAT, "goat", "Козёл", "entity/goat/goat", false, false, false, false, false, false, false,
                10, 0.45f, 1.30f, 0.085f, 2, 0xA5947C, 0x55493E,
                "mob/goat/hurt", "mob/goat/death", "mob/goat/idle", "Блеяние козла", 0.90f, 1.12f);

        // Nether (39..48)
        reg(ZOMBIFIED_PIGLIN, "zombified_piglin", "Зомби-пиглин", "entity/piglin/zombified_piglin", false, true, true, true, false, false, false,
                20, 0.30f, 1.95f, 0.088f, 8, 0xEA9393, 0x4C7129,
                "mob/zombified_piglin/zpighurt", "mob/zombified_piglin/zpigdeath", "mob/zombified_piglin/zpig", "Хрюканье зомби-пиглина", 0.88f, 1.12f);
        reg(PIGLIN, "piglin", "Пиглин", "entity/piglin/piglin", false, true, false, false, false, false, false,
                16, 0.30f, 1.95f, 0.095f, 5, 0x995F40, 0xF9F3A4,
                "mob/piglin/hurt", "mob/piglin/death", "mob/piglin/idle", "Хрюканье пиглина", 0.90f, 1.12f);
        reg(PIGLIN_BRUTE, "piglin_brute", "Брутальный пиглин", "entity/piglin/piglin_brute", true, true, false, false, false, false, false,
                50, 0.30f, 1.95f, 0.100f, 10, 0x592A10, 0xF9F3A4,
                "mob/piglin_brute/hurt", "mob/piglin_brute/death", "mob/piglin_brute/idle", "Рёв брутального пиглина", 0.88f, 1.06f);
        reg(HOGLIN, "hoglin", "Хоглин", "entity/hoglin/hoglin", true, true, false, false, false, false, false,
                40, 0.695f, 1.40f, 0.090f, 6, 0xC66E55, 0x5F6464,
                "mob/hoglin/hurt", "mob/hoglin/death", "mob/hoglin/idle", "Хрюканье хоглина", 0.88f, 1.08f);
        reg(ZOGLIN, "zoglin", "Зоглин", "entity/hoglin/zoglin", true, true, true, true, false, false, false,
                40, 0.695f, 1.40f, 0.095f, 6, 0xC66E55, 0xE6E6E6,
                "mob/zoglin/hurt", "mob/zoglin/death", "mob/zoglin/idle", "Рычание зоглина", 0.88f, 1.08f);
        reg(GHAST, "ghast", "Гаст", "entity/ghast/ghast", true, true, false, true, false, true, false,
                10, 2.00f, 4.00f, 0.070f, 0, 0xF9F9F9, 0xBCBCBC,
                "mob/ghast/scream", "mob/ghast/death", "mob/ghast/moan", "Плач гаста", 0.88f, 1.08f);
        reg(BLAZE, "blaze", "Всполох", "entity/blaze", true, true, false, true, false, true, false,
                20, 0.30f, 1.80f, 0.085f, 6, 0xF6B201, 0xFFF87E,
                "mob/blaze/hit", "mob/blaze/death", "mob/blaze/breathe", "Дыхание всполоха", 0.90f, 1.10f);
        reg(WITHER_SKELETON, "wither_skeleton", "Скелет-иссушитель", "entity/skeleton/wither_skeleton", true, true, true, true, false, false, false,
                20, 0.35f, 2.40f, 0.095f, 8, 0x141414, 0x474D4D,
                "mob/wither_skeleton/hurt", "mob/wither_skeleton/death", "mob/wither_skeleton/idle", "Стук костей иссушителя", 0.88f, 1.08f);
        reg(MAGMA_CUBE, "magma_cube", "Магмовый куб", "entity/slime/magmacube", true, true, false, true, false, false, false,
                16, 1.02f, 2.04f, 0.080f, 6, 0x340000, 0xFCFC00,
                "mob/magmacube/big", "mob/magmacube/big", "mob/magmacube/small", "Прыжок лавового куба", 0.85f, 1.12f);
        reg(STRIDER, "strider", "Лавомерка", "entity/strider/strider", false, false, false, true, false, false, false,
                20, 0.45f, 1.70f, 0.075f, 0, 0x9C3436, 0x4D494D,
                "mob/strider/hurt", "mob/strider/death", "mob/strider/idle", "Визг лавомерки", 0.90f, 1.12f);

        // The End (49..51)
        reg(ENDERMAN, "enderman", "Эндермен", "entity/enderman/enderman", false, true, false, false, false, false, false,
                40, 0.30f, 2.90f, 0.115f, 7, 0x161616, 0x000000,
                "mob/endermen/hit", "mob/endermen/death", "mob/endermen/idle", "Шёпот эндермена", 0.90f, 1.10f);
        reg(SHULKER, "shulker", "Шалкер", "entity/shulker/shulker", true, true, false, false, false, false, false,
                30, 0.50f, 1.00f, 0.000f, 0, 0x946794, 0x4D3852,
                "entity/shulker/hurt", "entity/shulker/death", "entity/shulker/ambient", "Скрежет шалкера", 0.90f, 1.10f);
        reg(ENDERMITE, "endermite", "Чешуйница Края", "entity/endermite", true, true, false, false, false, false, false,
                8, 0.20f, 0.30f, 0.095f, 2, 0x161616, 0x6E6E6E,
                "mob/silverfish/hit", "mob/silverfish/kill", "mob/silverfish/say", "Писк эндермита", 1.15f, 1.35f);

        // Passive, Mounts, Pets & Utility (52..64)
        reg(MOOSHROOM, "mooshroom", "Грибная корова", "entity/cow/red_mooshroom", false, false, false, false, false, false, false,
                10, 0.45f, 1.35f, 0.058f, 0, 0xA00F10, 0xB7B7B7,
                "mob/cow/hurt", "mob/cow/hurt", "mob/cow/say", "Мычание грибной коровы", 0.88f, 1.12f);
        reg(RABBIT, "rabbit", "Кролик", "entity/rabbit/brown", false, false, false, false, false, false, false,
                3, 0.20f, 0.50f, 0.095f, 0, 0x995F40, 0x734831,
                "mob/rabbit/hurt", "mob/rabbit/bunnymurder", "mob/rabbit/idle", "Писк кролика", 0.92f, 1.12f);
        reg(HORSE, "horse", "Лошадь", "entity/horse/horse_brown", false, false, false, false, false, false, false,
                22, 0.698f, 1.60f, 0.095f, 0, 0xC09E7D, 0xEEE500,
                "mob/horse/hit", "mob/horse/death", "mob/horse/idle", "Ржание лошади", 0.90f, 1.12f);
        reg(DONKEY, "donkey", "Осёл", "entity/horse/donkey", false, false, false, false, false, false, false,
                22, 0.698f, 1.50f, 0.080f, 0, 0x534539, 0x867566,
                "mob/horse/donkey/hit", "mob/horse/donkey/death", "mob/horse/donkey/idle", "Крик осла", 0.90f, 1.10f);
        reg(MULE, "mule", "Мул", "entity/horse/mule", false, false, false, false, false, false, false,
                22, 0.698f, 1.60f, 0.088f, 0, 0x1B0200, 0x51331D,
                "mob/horse/donkey/hit", "mob/horse/donkey/death", "mob/horse/donkey/idle", "Фырканье мула", 0.85f, 1.05f);
        reg(CAMEL, "camel", "Верблюд", "entity/camel/camel", false, false, false, false, false, false, false,
                32, 0.85f, 2.375f, 0.075f, 0, 0xFCC369, 0xCB9337,
                "mob/camel/hurt", "mob/camel/death", "mob/camel/ambient", "Ворчание верблюда", 0.90f, 1.10f);
        reg(CAT, "cat", "Кошка", "entity/cat/tabby", false, false, false, false, false, false, false,
                10, 0.30f, 0.70f, 0.095f, 0, 0xEFC895, 0x957256,
                "mob/cat/hitt", "mob/cat/hitt", "mob/cat/meow", "Мяуканье кошки", 0.92f, 1.12f);
        reg(OCELOT, "ocelot", "Оцелот", "entity/cat/ocelot", false, false, false, false, false, false, false,
                10, 0.30f, 0.70f, 0.100f, 0, 0xEFDE7D, 0x564434,
                "mob/cat/hitt", "mob/cat/ocelot/death", "mob/cat/ocelot/idle", "Мяуканье оцелота", 0.95f, 1.15f);
        reg(PARROT, "parrot", "Попугай", "entity/parrot/parrot_red_blue", false, false, false, false, false, true, false,
                6, 0.25f, 0.90f, 0.080f, 0, 0x0DA70B, 0xFF0000,
                "mob/parrot/hurt", "mob/parrot/death", "mob/parrot/idle", "Чириканье попугая", 0.92f, 1.14f);
        reg(FOX, "fox", "Лиса", "entity/fox/fox", false, false, false, false, false, false, false,
                10, 0.30f, 0.70f, 0.105f, 2, 0xD5B69F, 0xCC6920,
                "mob/fox/hurt", "mob/fox/death", "mob/fox/idle", "Фырканье лисы", 0.92f, 1.12f);
        reg(ARMADILLO, "armadillo", "Броненосец", "entity/armadillo", false, false, false, false, false, false, false,
                12, 0.35f, 0.65f, 0.060f, 0, 0xAD716D, 0x82484A,
                "mob/armadillo/hurt", "mob/armadillo/death", "mob/armadillo/ambient", "Шуршание броненосца", 0.92f, 1.10f);
        reg(SNIFFER, "sniffer", "Нюхач", "entity/sniffer/sniffer", false, false, false, false, false, false, false,
                14, 0.95f, 1.75f, 0.055f, 0, 0x871E09, 0x25AB70,
                "mob/sniffer/hurt", "mob/sniffer/death", "mob/sniffer/idle", "Сопение нюхача", 0.90f, 1.08f);
        reg(SNOW_GOLEM, "snow_golem", "Снежный голем", "entity/snow_golem", false, false, false, false, false, false, false,
                4, 0.35f, 1.90f, 0.070f, 0, 0xD9F2F2, 0x81A4A4,
                "entity/snowman/hurt", "entity/snowman/death", null, null, 0.92f, 1.12f);

        // Aquatic, Flying & Trader (65..77)
        reg(TURTLE, "turtle", "Черепаха", "entity/turtle/big_sea_turtle", false, false, false, false, true, false, false,
                30, 0.60f, 0.40f, 0.045f, 0, 0xE7E7E7, 0x00AFAF,
                "mob/turtle/hurt", "mob/turtle/death", "mob/turtle/idle", "Щебет черепахи", 0.90f, 1.10f);
        reg(AXOLOTL, "axolotl", "Аксолотль", "entity/axolotl/axolotl_lucy", false, false, false, false, true, false, false,
                14, 0.375f, 0.42f, 0.075f, 2, 0xFBC1E3, 0xA62D74,
                "mob/axolotl/hurt", "mob/axolotl/death", "mob/axolotl/idle", "Писк аксолотля", 0.92f, 1.12f);
        reg(FROG, "frog", "Лягушка", "entity/frog/temperate_frog", false, false, false, false, false, false, false,
                10, 0.25f, 0.50f, 0.075f, 0, 0xD07444, 0xFFC77C,
                "mob/frog/hurt", "mob/frog/death", "mob/frog/idle", "Кваканье лягушки", 0.92f, 1.12f);
        reg(TADPOLE, "tadpole", "Головастик", "entity/tadpole/tadpole", false, false, false, false, true, false, false,
                6, 0.20f, 0.30f, 0.080f, 0, 0x6D533D, 0x160A00,
                "mob/tadpole/hurt", "mob/tadpole/death", null, null, 0.92f, 1.12f);
        reg(COD, "cod", "Треска", "entity/fish/cod", false, false, false, false, true, false, false,
                3, 0.25f, 0.30f, 0.090f, 0, 0xC1A76A, 0xE5C48B,
                "entity/fish/hurt", "entity/fish/hurt", null, null, 0.95f, 1.12f);
        reg(SALMON, "salmon", "Лосось", "entity/fish/salmon", false, false, false, false, true, false, false,
                3, 0.35f, 0.40f, 0.090f, 0, 0xA00F10, 0x0E8474,
                "entity/fish/hurt", "entity/fish/hurt", null, null, 0.90f, 1.08f);
        reg(TROPICAL_FISH, "tropical_fish", "Тропическая рыба", "entity/fish/tropical_a", false, false, false, false, true, false, false,
                3, 0.25f, 0.40f, 0.090f, 0, 0xEF6915, 0xFFF9EF,
                "entity/fish/hurt", "entity/fish/hurt", null, null, 1.02f, 1.20f);
        reg(PUFFERFISH, "pufferfish", "Иглобрюх", "entity/fish/pufferfish", false, false, false, false, true, false, false,
                3, 0.35f, 0.35f, 0.080f, 0, 0xF6B201, 0x37C3F2,
                "entity/pufferfish/hurt", "entity/pufferfish/death", null, null, 0.92f, 1.12f);
        reg(SQUID, "squid", "Спрут", "entity/squid/squid", false, false, false, false, true, false, false,
                10, 0.40f, 0.80f, 0.065f, 0, 0x223B4D, 0x708899,
                "entity/squid/hurt", "entity/squid/death", "entity/squid/ambient", "Плеск спрута", 0.90f, 1.10f);
        reg(GLOW_SQUID, "glow_squid", "Светящийся спрут", "entity/squid/glow_squid", false, false, false, false, true, false, false,
                10, 0.40f, 0.80f, 0.065f, 0, 0x095656, 0x85F1BC,
                "entity/glow_squid/hurt", "entity/glow_squid/death", "entity/glow_squid/ambient", "Мерцание спрута", 0.90f, 1.10f);
        reg(ALLAY, "allay", "Тихоня", "entity/allay/allay", false, false, false, false, false, true, false,
                20, 0.175f, 0.60f, 0.100f, 0, 0x00DAFF, 0x00ADFF,
                "mob/allay/hurt", "mob/allay/death", "mob/allay/idle_without_item", "Пение тихони", 0.94f, 1.10f);
        reg(BAT, "bat", "Летучая мышь", "entity/bat", false, false, false, false, false, true, false,
                6, 0.25f, 0.90f, 0.110f, 0, 0x4C3E30, 0x0F0F0F,
                "mob/bat/hurt", "mob/bat/death", "mob/bat/idle", "Писк летучей мыши", 0.92f, 1.12f);
        reg(WANDERING_TRADER, "wandering_trader", "Странствующий торговец", "entity/wandering_trader", false, false, false, false, false, false, false,
                20, 0.30f, 1.95f, 0.070f, 0, 0x456296, 0xEAA430,
                "mob/wandering_trader/hurt", "mob/wandering_trader/death", "mob/wandering_trader/idle", "Вздох торговца", 0.90f, 1.10f);

        // Common aliases for /summon
        alias("mushroom_cow", MOOSHROOM);
        alias("snow_man", SNOW_GOLEM);
        alias("snowman", SNOW_GOLEM);
        alias("irongolem", IRON_GOLEM);
        alias("polarbear", POLAR_BEAR);
        alias("enderdragon", ENDER_DRAGON);
        alias("elderguardian", ELDER_GUARDIAN);
        alias("witherskeleton", WITHER_SKELETON);
        alias("zombified_pigman", ZOMBIFIED_PIGLIN);
        alias("zombie_pigman", ZOMBIFIED_PIGLIN);
        alias("pigman", ZOMBIFIED_PIGLIN);
        alias("magmacube", MAGMA_CUBE);
        alias("cavespider", CAVE_SPIDER);
        alias("wanderingtrader", WANDERING_TRADER);
        alias("traderllama", TRADER_LLAMA);
        alias("glowsquid", GLOW_SQUID);
    }

    private static void reg(int id, String key, String nameRu, String texPath,
                            boolean hostileDefault, boolean soundHostile, boolean undead, boolean fireImmune,
                            boolean aquatic, boolean flying, boolean boss,
                            float maxHealth, float hw, float height, float speed, float attackDmg,
                            int eggBase, int eggSpot,
                            String sndHurt, String sndDeath, String sndAmb, String ambSubRu,
                            float pitchMin, float pitchMax) {
        Spec s = new Spec(id, key, nameRu, texPath, hostileDefault, soundHostile, undead, fireImmune,
                aquatic, flying, boss, maxHealth, hw, height, speed, attackDmg,
                eggBase, eggSpot, sndHurt, sndDeath, sndAmb, ambSubRu, pitchMin, pitchMax);
        SPECS[id] = s;
        BY_KEY.put(key, s);
    }

    private static void alias(String key, int id) {
        BY_KEY.put(key, SPECS[id]);
    }

    public static Spec get(int type) {
        return (type >= 0 && type < COUNT) ? SPECS[type] : SPECS[0];
    }

    public static Spec byKey(String key) {
        if (key == null) return null;
        return BY_KEY.get(key.toLowerCase().replace("minecraft:", "").trim());
    }

    public static int findByName(String q) {
        if (q == null || q.isEmpty()) return -1;
        String clean = q.toLowerCase().replace("minecraft:", "").trim();
        try {
            int num = Integer.parseInt(clean);
            if (num >= 0 && num < COUNT) return num;
        } catch (NumberFormatException ignored) {}
        Spec direct = BY_KEY.get(clean);
        if (direct != null) return direct.id;
        for (Spec s : SPECS) {
            if (s.nameRu.equalsIgnoreCase(q) || s.nameRu.toLowerCase().replace(' ', '_').equals(clean)) return s.id;
        }
        return -1;
    }

    public static int[] eggColors(String key) {
        Spec s = byKey(key);
        return s != null ? new int[]{s.eggBase, s.eggSpot} : new int[]{0xAAAAAA, 0x444444};
    }

    public static String[] allKeys() {
        String[] keys = new String[COUNT];
        for (int i = 0; i < COUNT; i++) keys[i] = SPECS[i].key;
        return keys;
    }

    public static String[] allNamesRu() {
        String[] names = new String[COUNT];
        for (int i = 0; i < COUNT; i++) names[i] = SPECS[i].nameRu;
        return names;
    }

    public static List<String> variantSummary() {
        List<String> out = new ArrayList<>(COUNT);
        for (Spec s : SPECS) out.add(s.key);
        return out;
    }

    /** Resolves exact variant/state texture path under texstures/ for rendering. */
    public static String textureFor(Entities.Mob m) {
        Spec s = get(m.type);
        switch (m.type) {
            case MOOSHROOM:
                return m.variant == 1 ? "entity/cow/brown_mooshroom" : "entity/cow/red_mooshroom";
            case BEE:
                if (m.aggroTimer > 0 && m.stateFlag) return "entity/bee/bee_angry_nectar";
                if (m.aggroTimer > 0) return "entity/bee/bee_angry";
                if (m.stateFlag) return "entity/bee/bee_nectar";
                return s.texPath;
            case WOLF: {
                String v = WOLF_VARIANTS[Math.floorMod(m.variant, WOLF_VARIANTS.length)];
                String base = "pale".equals(v) ? "entity/wolf/wolf" : ("entity/wolf/wolf_" + v);
                if (m.aggroTimer > 0 && !m.tamed) return base + "_angry";
                if (m.tamed) return base + "_tame";
                return base;
            }
            case CAT: {
                String v = CAT_VARIANTS[Math.floorMod(m.variant, CAT_VARIANTS.length)];
                return "entity/cat/" + v;
            }
            case PARROT:
                return "entity/parrot/" + PARROT_VARIANTS[Math.floorMod(m.variant, PARROT_VARIANTS.length)];
            case FOX:
                if (m.variant == 1) return m.stateFlag ? "entity/fox/snow_fox_sleep" : "entity/fox/snow_fox";
                return m.stateFlag ? "entity/fox/fox_sleep" : "entity/fox/fox";
            case FROG:
                if (m.variant == 1) return "entity/frog/warm_frog";
                if (m.variant == 2) return "entity/frog/cold_frog";
                return "entity/frog/temperate_frog";
            case AXOLOTL:
                return "entity/axolotl/axolotl_" + AXOLOTL_VARIANTS[Math.floorMod(m.variant, AXOLOTL_VARIANTS.length)];
            case PANDA:
                return "entity/panda/" + PANDA_VARIANTS[Math.floorMod(m.variant, PANDA_VARIANTS.length)];
            case HORSE:
                return "entity/horse/" + HORSE_VARIANTS[Math.floorMod(m.variant, HORSE_VARIANTS.length)];
            case LLAMA:
            case TRADER_LLAMA:
                return "entity/llama/" + LLAMA_VARIANTS[Math.floorMod(m.variant, LLAMA_VARIANTS.length)];
            case RABBIT:
                return "entity/rabbit/" + RABBIT_VARIANTS[Math.floorMod(m.variant, RABBIT_VARIANTS.length)];
            case TROPICAL_FISH:
                return (m.variant & 1) == 0 ? "entity/fish/tropical_a" : "entity/fish/tropical_b";
            case GHAST:
                return m.stateFlag ? "entity/ghast/ghast_shooting" : "entity/ghast/ghast";
            case VEX:
                return (m.aggroTimer > 0 || m.stateFlag) ? "entity/illager/vex_charging" : "entity/illager/vex";
            case STRIDER:
                return m.stateFlag ? "entity/strider/strider_cold" : "entity/strider/strider";
            case SHULKER:
                if (m.variant > 0 && m.variant <= SHULKER_DYE_KEYS.length) {
                    return "entity/shulker/shulker_" + SHULKER_DYE_KEYS[m.variant - 1];
                }
                return s.texPath;
            case WITHER:
                return m.invulnTicks > 0 ? "entity/wither/wither_invulnerable" : "entity/wither/wither";
            case ENDER_DRAGON:
                return m.deathTime > 0 ? "entity/enderdragon/dragon_exploding" : "entity/enderdragon/dragon";
            default:
                return s.texPath;
        }
    }
}
