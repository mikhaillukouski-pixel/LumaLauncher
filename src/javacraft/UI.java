package javacraft;

import org.joml.Matrix4f;

import java.util.*;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;

/**
 * Official-texture Minecraft 2D GUI & Screen system:
 * - Authentic Minecraft widgets (button.png, slider.png, hotbar.png, heart/food/armor/air/xp sprites)
 * - Official container windows (inventory.png, crafting_table.png, furnace.png, generic_54.png)
 * - 4 Armor slots with official empty silhouettes + live interactive 3D Steve preview
 * - Full RMB hold-drag (paint 1 per slot), LMB hold-drag (even split), and double-click stack collect
 * - True proportional (non-squished) isometric 3D block icons
 */
public final class UI {
    public static final int SCR_TITLE = 0, SCR_WORLDS = 1, SCR_CREATE = 2, SCR_PLAY = 3, SCR_PAUSE = 4,
            SCR_OPTIONS = 5, SCR_VIDEO = 12, SCR_AUDIO = 13, SCR_CONTROLS = 14, SCR_LANG = 15,
            SCR_INV = 6, SCR_CRAFT = 7, SCR_FURNACE = 8, SCR_CHEST = 9, SCR_DEAD = 10, SCR_CHAT = 11, SCR_VILLAGER = 16,
            SCR_SIGN = 17, SCR_BREWING = 18, SCR_GRINDSTONE = 19, SCR_STONECUTTER = 20, SCR_LECTERN = 21,
            SCR_BLAST_FURNACE = 22, SCR_SMOKER = 23, SCR_BARREL = 24,
            SCR_MULTIPLAYER = 25, SCR_ADD_SERVER = 26, SCR_DIRECT_CONNECT = 27, SCR_REALMS = 28,
            SCR_ADVANCEMENTS = 29, SCR_STATS = 30, SCR_LAN = 31, SCR_GAMERULES = 32,
            SCR_EXPERIMENTS = 33, SCR_DATAPACKS = 34, SCR_MOUSE = 35, SCR_KEYBINDS = 36,
            SCR_CHAT_OPT = 37, SCR_SKIN = 38, SCR_RESPACKS = 39, SCR_ACCESSIBILITY = 40,
            SCR_CREDITS = 41, SCR_CONFIRM_LOCK = 42, SCR_ENCHANT = 43, SCR_ANVIL = 44, SCR_LOADING = 45,
            SCR_MUSIC_SELECT = 46, SCR_SPLASH = 47, SCR_SHULKER = 48, SCR_ENDER_CHEST = 49, SCR_SMITHING = 50,
            SCR_ACCOUNT = 51, SCR_FRIENDS = 52, SCR_JOIN_CODE = 53, SCR_BOOK = 54, SCR_GUIDE = 55;
    final Guide guide = new Guide();

    public boolean showSharedWorlds = false;

    private static final String[] SPLASHES = {
            "100% на Java!", "OpenGL 3.3 + LWJGL!", "Теперь с настоящими текстурами!",
            "Пиксельный шрифт Mojangles!", "Копай и строй!", "Осторожно, криперы!",
            "Также попробуй Terraria!", "Алмазы на Y = -59!", "Не копай под себя!",
            "Эндер-дракон ждёт!", "Элитры + Фейерверки!", "Настоящий 1.21.1!",
            "Сделано с душой!", "Кубическая магия!", "60+ FPS без лагов!",
            "Берегись Вардена!", "Сияй как маяк!", "Опасайся темноты!",
            "Собрано на LWJGL 3.3.4!", "Зелья, чары и приключения!", "Приручи волка!",
            "Не забудь факелы!", "Редстоун творит чудеса!", "Добро пожаловать в JavaCraft!"
    };

    private GL.Shader shader;
    private GL.Mesh mesh;
    private GL.VB vb;
    private final Matrix4f ortho = new Matrix4f();

    private int whiteTex, dirtTex, emptyOffhandIcon, brokenElytraTex;
    private final int[] emptyArmorIcons = new int[4];

    // Official standalone Minecraft GUI textures
    Textures.Tex tBtn, tBtnHov, tBtnDis, tSlider, tSliderKnob, tSliderKnobHov;
    Textures.Tex tHotbar, tHotbarSel, tHotbarOffhand, tHotbarOffhandRight, tXpBg, tXpFill, tCrosshair;
    Textures.Tex tAtkBg, tAtkProg, tAtkFull, tHotbarAtkBg, tHotbarAtkProg;
    Textures.Tex tIconLang, tIconAccess, tLockLocked, tLockLockedHov, tLockLockedDis, tLockUnlocked, tLockUnlockedHov, tLockUnlockedDis;
    Textures.Tex tTab, tTabHov, tTabSel, tTabSelHov;
    Textures.Tex tAdvWin, tAdvBgStone, tAdvBgNether, tAdvBgAdv, tAdvBgHusb, tAdvBgEnd, tAdvFrameObt, tAdvFrameUnobt, tToastAdv;
    final Textures.Tex[] tPing = new Textures.Tex[5];
    private Textures.Tex tHeartBg, tHeartFull, tHeartHalf, tAbsorbFull, tAbsorbHalf, tPoisonFull, tPoisonHalf;
    Textures.Tex tEffectBg, tPowderSnowOutline, tFrozenFull, tFrozenHalf, tWitherFull, tWitherHalf, tSpyglassScope;
    private final HashMap<String, Textures.Tex> mobEffectTex = new HashMap<>();
    private Player curPlayer;
    private Textures.Tex tFoodBg, tFoodFull, tFoodHalf, tFoodBgH, tFoodFullH, tFoodHalfH;
    private Textures.Tex tArmorBg, tArmorFull, tArmorHalf, tAir;
    private Textures.Tex tInv, tCraft, tFurnace, tChest, tBurnProg, tLitProg;
    private Textures.Tex tBlastFurnace, tBlastLit, tBlastBurn, tSmoker, tSmokerLit, tSmokerBurn;
    private Textures.Tex tBrewing, tBrewProg, tBrewBubbles, tBrewFuel;
    private Textures.Tex tGrindstone, tGrindErr, tStonecutter, tScRec, tScRecHov, tScRecSel, tScScroll, tScScrollDis, tBook;
    private Textures.Tex tEnchant, tAnvil, tSmithing, tAnvilErr, tAnvilText, tAnvilTextDis;
    private Textures.Tex tEnchSlot, tEnchSlotDis, tEnchSlotHov;
    private final Textures.Tex[] tEnchLvl = new Textures.Tex[3], tEnchLvlDis = new Textures.Tex[3];
    private Textures.Tex tVillager, tTradeArrow, tTradeArrowX, tTradeOut, tTradeXpBg, tTradeXpCur, tTradeScroll;
    private Textures.Tex tCreItems, tCreSearch, tCreInv, tCreScroller, tCreScrollerDis;
    private Textures.Tex tGmBg, tGmSlot, tGmSel;
    Textures.Tex tRecipeBook, tRecipeBtn, tRecipeBtnHov, tRecipeSlotOk, tRecipeSlotNo;
    Textures.Tex tRecipeFilterOn, tRecipeFilterOnHov, tRecipeFilterOff, tRecipeFilterOffHov;
    Textures.Tex tRecipeTab, tRecipeTabSel, tRecipePrev, tRecipePrevHov, tRecipeNext, tRecipeNextHov, tSearchIcon;
    private final Textures.Tex[] tTabTopSel = new Textures.Tex[7], tTabTopUnsel = new Textures.Tex[7];
    private final Textures.Tex[] tTabBotSel = new Textures.Tex[7], tTabBotUnsel = new Textures.Tex[7];
    public String creativeSearch = "";
    private boolean draggingScroll = false;
    private String gpuVendor = "", gpuRenderer = "", glVersion = "";

    public float gw, gh, mx, my;
    public int scale = 2;

    public final MenuScreens menus = new MenuScreens(this);
    public int optionsReturnScreen = SCR_TITLE;
    public int langReturnScreen = SCR_OPTIONS;
    public int accessReturnScreen = SCR_OPTIONS;
    public int creditsReturnScreen = SCR_OPTIONS;
    public int advReturnScreen = SCR_PAUSE;
    private World curWorld;
    private String activeToastId;
    private double activeToastExpiry;
    public List<World.WorldInfo> worldList = new ArrayList<>();
    public int selectedWorldIdx = 0;
    public float worldListScroll = 0f;
    private float worldScrollTarget;
    private boolean draggingWorldScroll = false;

    public String newWorldName = "Новый мир";
    public String newWorldSeed = "";
    public int newWorldMode = 0;
    public int activeField = 0;
    public boolean editingNick = false;

    public final List<ChatMsg> chatLog = new ArrayList<>();
    public String chatInput = "";
    public final List<String> chatHistory = new ArrayList<>();
    public int chatHistIdx = -1, chatSuggestIdx = 0;

    public final Item.Stack[] craft3x3 = new Item.Stack[9];
    public World.FurnaceData openFurnace;
    public World.ChestData openChest;
    public World.ChestData openEnderChest;
    public int openChestX, openChestY, openChestZ;
    public boolean openChestIsTrapped;
    public String openChestTitle;
    public World.ChestData openBarrel;
    public int openBarrelX, openBarrelY, openBarrelZ;
    public World.ShulkerData openShulker;
    public int openShulkerX, openShulkerY, openShulkerZ, openShulkerBlock;
    public final Item.Stack[] smithingIn = new Item.Stack[3];
    public World.SignData openSign;
    public int signLine = 0, openSignX, openSignY, openSignZ;
    public World.BrewingStandData openBrewing;
    public World.LecternData openLectern;
    public int openLecternX, openLecternY, openLecternZ;
    public Item.Stack openBookStack;
    public boolean openBookOffhand, bookEditable, bookSigning;
    public int openBookSlot = -1, bookPage = 0;
    public final List<String> bookPagesEdit = new ArrayList<>();
    public String bookSignTitle = "";
    public final Item.Stack[] grindIn = new Item.Stack[2];
    public final Item.Stack[] enchSlots = new Item.Stack[2];
    public int openEnchX, openEnchY, openEnchZ;
    public long enchSeed = System.nanoTime();
    private final int[] enchSlotLevels = new int[3];
    @SuppressWarnings("unchecked")
    private final List<Enchantments.Roll>[] enchPreview = new List[3];
    public final Item.Stack[] anvilIn = new Item.Stack[2];
    private Item.Stack lastAnvilTarget = null;
    public String anvilRename = "";
    public int openAnvilX, openAnvilY, openAnvilZ;
    public final Item.Stack[] stonecutterIn = new Item.Stack[1];
    private int lastStonecutterId = 0;
    public int stonecutterSel = -1, stonecutterScroll = 0;
    private boolean draggingScScroll = false;
    private final Item.Stack[] furnaceSlotsBuf = new Item.Stack[3];
    private final Item.Stack[] brewingSlotsBuf = new Item.Stack[2];
    public Entities.Mob tradingVillager;
    public final Item.Stack[] tradeIn = new Item.Stack[2];
    public int selectedTrade = 0, tradeScroll = 0;
    private final Random tradeRand = new Random();
    public int creativeScroll = 0;
    public int creativeTab = 0;
    public boolean recipeBookOpen = false, recipeOnlyCraftable = false, recipeSearchFocused = false;
    public int recipeTab = 0, recipePage = 0;
    public String recipeSearch = "";
    private Recipes.R ghostRecipe = null;
    private float ghostTimer = 0f;
    private List<Integer> allCreativeItems;
    private String splash = SPLASHES[new Random().nextInt(SPLASHES.length)];

    public void randomizeSplash() {
        Random r = new Random(System.nanoTime() ^ System.currentTimeMillis());
        String next = SPLASHES[r.nextInt(SPLASHES.length)];
        if (SPLASHES.length > 1 && next.equals(splash)) {
            next = SPLASHES[(r.nextInt(SPLASHES.length - 1) + 1) % SPLASHES.length];
        }
        splash = next;
    }

    private String hoverTooltip;
    private float tooltipX, tooltipY;
    private int draggingSlider = -1;

    // Inventory RMB / LMB Hold-and-Drag & Double-Click state
    private int invDragMode = 0; // 0=none, 1=LMB even-split drag, 2=RMB paint-1 drag
    private final List<SlotRef> dragSlots = new ArrayList<>();
    private final HashSet<String> dragKeys = new HashSet<>();
    private final List<Integer> dragBaseCounts = new ArrayList<>();
    private int dragStartCursorCnt = 0;
    private Item.Stack dragTemplate;
    private double lastLClickTime = 0;
    private String lastLClickKey = "";

    private static final class SlotRef {
        final Item.Stack[] arr;
        final int idx;
        final String key;
        SlotRef(Item.Stack[] a, int i, String k) { arr = a; idx = i; key = k; }
    }

    public static final class ChatMsg {
        public final String text;
        public final int color;
        public final String clickCommand;
        public float age;
        public ChatMsg(String t, int c) { this(t, c, null); }
        public ChatMsg(String t, int c, String cmd) { text = t; color = c; clickCommand = cmd; }
    }

    public void init() {
        whiteTex = Textures.get("block/white");
        dirtTex = Textures.get("block/dirt");
        emptyArmorIcons[0] = Textures.get("item/empty_armor_slot_helmet");
        emptyArmorIcons[1] = Textures.get("item/empty_armor_slot_chestplate");
        emptyArmorIcons[2] = Textures.get("item/empty_armor_slot_leggings");
        emptyArmorIcons[3] = Textures.get("item/empty_armor_slot_boots");
        emptyOffhandIcon = Textures.get("item/empty_armor_slot_shield");
        brokenElytraTex = Textures.get("item/broken_elytra");

        tBtn = Textures.loadTex("gui/sprites/widget/button.png");
        tBtnHov = Textures.loadTex("gui/sprites/widget/button_highlighted.png");
        tBtnDis = Textures.loadTex("gui/sprites/widget/button_disabled.png");
        tSlider = Textures.loadTex("gui/sprites/widget/slider.png");
        tSliderKnob = Textures.loadTex("gui/sprites/widget/slider_handle.png");
        tSliderKnobHov = Textures.loadTex("gui/sprites/widget/slider_handle_highlighted.png");

        tHotbar = Textures.loadTex("gui/sprites/hud/hotbar.png");
        tHotbarSel = Textures.loadTex("gui/sprites/hud/hotbar_selection.png");
        tHotbarOffhand = Textures.loadTex("gui/sprites/hud/hotbar_offhand_left.png");
        tHotbarOffhandRight = Textures.loadTex("gui/sprites/hud/hotbar_offhand_right.png");
        tXpBg = Textures.loadTex("gui/sprites/hud/experience_bar_background.png");
        tXpFill = Textures.loadTex("gui/sprites/hud/experience_bar_progress.png");
        tCrosshair = Textures.loadTex("gui/sprites/hud/crosshair.png");
        tAtkBg = Textures.loadTex("gui/sprites/hud/crosshair_attack_indicator_background.png");
        tAtkProg = Textures.loadTex("gui/sprites/hud/crosshair_attack_indicator_progress.png");
        tAtkFull = Textures.loadTex("gui/sprites/hud/crosshair_attack_indicator_full.png");
        tHotbarAtkBg = Textures.loadTex("gui/sprites/hud/hotbar_attack_indicator_background.png");
        tHotbarAtkProg = Textures.loadTex("gui/sprites/hud/hotbar_attack_indicator_progress.png");
        tIconLang = Textures.loadTex("gui/sprites/icon/language.png");
        tIconAccess = Textures.loadTex("gui/sprites/icon/accessibility.png");
        tLockLocked = Textures.loadTex("gui/sprites/widget/locked_button.png");
        tLockLockedHov = Textures.loadTex("gui/sprites/widget/locked_button_highlighted.png");
        tLockLockedDis = Textures.loadTex("gui/sprites/widget/locked_button_disabled.png");
        tLockUnlocked = Textures.loadTex("gui/sprites/widget/unlocked_button.png");
        tLockUnlockedHov = Textures.loadTex("gui/sprites/widget/unlocked_button_highlighted.png");
        tLockUnlockedDis = Textures.loadTex("gui/sprites/widget/unlocked_button_disabled.png");
        tTab = Textures.loadTex("gui/sprites/widget/tab.png");
        tTabHov = Textures.loadTex("gui/sprites/widget/tab_highlighted.png");
        tTabSel = Textures.loadTex("gui/sprites/widget/tab_selected.png");
        tTabSelHov = Textures.loadTex("gui/sprites/widget/tab_selected_highlighted.png");
        tAdvWin = Textures.loadTex("gui/advancements/window.png");
        tAdvBgStone = Textures.loadTex("gui/advancements/backgrounds/stone.png");
        tAdvBgNether = Textures.loadTex("gui/advancements/backgrounds/nether.png");
        tAdvBgAdv = Textures.loadTex("gui/advancements/backgrounds/adventure.png");
        tAdvBgHusb = Textures.loadTex("gui/advancements/backgrounds/husbandry.png");
        tAdvBgEnd = Textures.loadTex("gui/advancements/backgrounds/end.png");
        tAdvFrameObt = Textures.loadTex("gui/sprites/advancements/task_frame_obtained.png");
        tAdvFrameUnobt = Textures.loadTex("gui/sprites/advancements/task_frame_unobtained.png");
        tToastAdv = Textures.loadTex("gui/sprites/toast/advancement.png");
        for (int i = 0; i < 5; i++) tPing[i] = Textures.loadTex("gui/sprites/icon/ping_" + (i + 1) + ".png");

        tHeartBg = Textures.loadTex("gui/sprites/hud/heart/container.png");
        tHeartFull = Textures.loadTex("gui/sprites/hud/heart/full.png");
        tHeartHalf = Textures.loadTex("gui/sprites/hud/heart/half.png");
        tAbsorbFull = Textures.loadTex("gui/sprites/hud/heart/absorbing_full.png");
        tAbsorbHalf = Textures.loadTex("gui/sprites/hud/heart/absorbing_half.png");
        tPoisonFull = Textures.loadTex("gui/sprites/hud/heart/poisoned_full.png");
        tPoisonHalf = Textures.loadTex("gui/sprites/hud/heart/poisoned_half.png");
        tFrozenFull = Textures.loadTex("gui/sprites/hud/heart/frozen_full.png");
        tFrozenHalf = Textures.loadTex("gui/sprites/hud/heart/frozen_half.png");
        tWitherFull = Textures.loadTex("gui/sprites/hud/heart/withered_full.png");
        tWitherHalf = Textures.loadTex("gui/sprites/hud/heart/withered_half.png");
        tPowderSnowOutline = Textures.loadTex("misc/powder_snow_outline.png");
        tEffectBg = Textures.loadTex("gui/sprites/container/inventory/effect_background_large.png");
        for (String ek : StatusEffects.allKeys()) mobEffectTex.put(ek, Textures.loadTex("mob_effect/" + ek + ".png"));
        tFoodBg = Textures.loadTex("gui/sprites/hud/food_empty.png");
        tFoodFull = Textures.loadTex("gui/sprites/hud/food_full.png");
        tFoodHalf = Textures.loadTex("gui/sprites/hud/food_half.png");
        tFoodBgH = Textures.loadTex("gui/sprites/hud/food_empty_hunger.png");
        tFoodFullH = Textures.loadTex("gui/sprites/hud/food_full_hunger.png");
        tFoodHalfH = Textures.loadTex("gui/sprites/hud/food_half_hunger.png");
        tArmorBg = Textures.loadTex("gui/sprites/hud/armor_empty.png");
        tArmorFull = Textures.loadTex("gui/sprites/hud/armor_full.png");
        tArmorHalf = Textures.loadTex("gui/sprites/hud/armor_half.png");
        tAir = Textures.loadTex("gui/sprites/hud/air.png");

        tInv = Textures.loadTex("gui/container/inventory.png");
        tCraft = Textures.loadTex("gui/container/crafting_table.png");
        tFurnace = Textures.loadTex("gui/container/furnace.png");
        tChest = Textures.loadTex("gui/container/generic_54.png");
        tLitProg = Textures.loadTex("gui/sprites/container/furnace/lit_progress.png");
        tBurnProg = Textures.loadTex("gui/sprites/container/furnace/burn_progress.png");
        tBlastFurnace = Textures.loadTex("gui/container/blast_furnace.png");
        tBlastLit = Textures.loadTex("gui/sprites/container/blast_furnace/lit_progress.png");
        tBlastBurn = Textures.loadTex("gui/sprites/container/blast_furnace/burn_progress.png");
        tSmoker = Textures.loadTex("gui/container/smoker.png");
        tSmokerLit = Textures.loadTex("gui/sprites/container/smoker/lit_progress.png");
        tSmokerBurn = Textures.loadTex("gui/sprites/container/smoker/burn_progress.png");
        tBrewing = Textures.loadTex("gui/container/brewing_stand.png");
        tBrewProg = Textures.loadTex("gui/sprites/container/brewing_stand/brew_progress.png");
        tBrewBubbles = Textures.loadTex("gui/sprites/container/brewing_stand/bubbles.png");
        tBrewFuel = Textures.loadTex("gui/sprites/container/brewing_stand/fuel_length.png");
        tGrindstone = Textures.loadTex("gui/container/grindstone.png");
        tGrindErr = Textures.loadTex("gui/sprites/container/grindstone/error.png");
        tStonecutter = Textures.loadTex("gui/container/stonecutter.png");
        tScRec = Textures.loadTex("gui/sprites/container/stonecutter/recipe.png");
        tScRecHov = Textures.loadTex("gui/sprites/container/stonecutter/recipe_highlighted.png");
        tScRecSel = Textures.loadTex("gui/sprites/container/stonecutter/recipe_selected.png");
        tScScroll = Textures.loadTex("gui/sprites/container/stonecutter/scroller.png");
        tScScrollDis = Textures.loadTex("gui/sprites/container/stonecutter/scroller_disabled.png");
        tBook = Textures.loadTex("gui/book.png");
        tEnchant = Textures.loadTex("gui/container/enchanting_table.png");
        tEnchSlot = Textures.loadTex("gui/sprites/container/enchanting_table/enchantment_slot.png");
        tEnchSlotDis = Textures.loadTex("gui/sprites/container/enchanting_table/enchantment_slot_disabled.png");
        tEnchSlotHov = Textures.loadTex("gui/sprites/container/enchanting_table/enchantment_slot_highlighted.png");
        for (int i = 0; i < 3; i++) {
            tEnchLvl[i] = Textures.loadTex("gui/sprites/container/enchanting_table/level_" + (i + 1) + ".png");
            tEnchLvlDis[i] = Textures.loadTex("gui/sprites/container/enchanting_table/level_" + (i + 1) + "_disabled.png");
        }
        tAnvil = Textures.loadTex("gui/container/anvil.png");
        tSmithing = Textures.loadTex("gui/container/smithing.png");
        tAnvilErr = Textures.loadTex("gui/sprites/container/anvil/error.png");
        tAnvilText = Textures.loadTex("gui/sprites/container/anvil/text_field.png");
        tAnvilTextDis = Textures.loadTex("gui/sprites/container/anvil/text_field_disabled.png");
        tVillager = Textures.loadTex("gui/container/villager.png");
        tTradeArrow = Textures.loadTex("gui/sprites/container/villager/trade_arrow.png");
        tTradeArrowX = Textures.loadTex("gui/sprites/container/villager/trade_arrow_out_of_stock.png");
        tTradeOut = Textures.loadTex("gui/sprites/container/villager/out_of_stock.png");
        tTradeXpBg = Textures.loadTex("gui/sprites/container/villager/experience_bar_background.png");
        tTradeXpCur = Textures.loadTex("gui/sprites/container/villager/experience_bar_current.png");
        tTradeScroll = Textures.loadTex("gui/sprites/container/villager/scroller.png");

        tCreItems = Textures.loadTex("gui/container/creative_inventory/tab_items.png");
        tCreSearch = Textures.loadTex("gui/container/creative_inventory/tab_item_search.png");
        tCreInv = Textures.loadTex("gui/container/creative_inventory/tab_inventory.png");
        tCreScroller = Textures.loadTex("gui/sprites/container/creative_inventory/scroller.png");
        tCreScrollerDis = Textures.loadTex("gui/sprites/container/creative_inventory/scroller_disabled.png");
        tGmBg = Textures.loadTex("gui/container/gamemode_switcher.png");
        tGmSlot = Textures.loadTex("gui/sprites/gamemode_switcher/slot.png");
        tGmSel = Textures.loadTex("gui/sprites/gamemode_switcher/selection.png");
        tSpyglassScope = Textures.loadTex("misc/spyglass_scope.png");
        tRecipeBook = Textures.loadTex("gui/recipe_book.png");
        tRecipeBtn = Textures.loadTex("gui/sprites/recipe_book/button.png");
        tRecipeBtnHov = Textures.loadTex("gui/sprites/recipe_book/button_highlighted.png");
        tRecipeSlotOk = Textures.loadTex("gui/sprites/recipe_book/slot_craftable.png");
        tRecipeSlotNo = Textures.loadTex("gui/sprites/recipe_book/slot_uncraftable.png");
        tRecipeFilterOn = Textures.loadTex("gui/sprites/recipe_book/filter_enabled.png");
        tRecipeFilterOnHov = Textures.loadTex("gui/sprites/recipe_book/filter_enabled_highlighted.png");
        tRecipeFilterOff = Textures.loadTex("gui/sprites/recipe_book/filter_disabled.png");
        tRecipeFilterOffHov = Textures.loadTex("gui/sprites/recipe_book/filter_disabled_highlighted.png");
        tRecipeTab = Textures.loadTex("gui/sprites/recipe_book/tab.png");
        tRecipeTabSel = Textures.loadTex("gui/sprites/recipe_book/tab_selected.png");
        tRecipePrev = Textures.loadTex("gui/sprites/recipe_book/page_backward.png");
        tRecipePrevHov = Textures.loadTex("gui/sprites/recipe_book/page_backward_highlighted.png");
        tRecipeNext = Textures.loadTex("gui/sprites/recipe_book/page_forward.png");
        tRecipeNextHov = Textures.loadTex("gui/sprites/recipe_book/page_forward_highlighted.png");
        tSearchIcon = Textures.loadTex("gui/sprites/icon/search.png");
        for (int i = 0; i < 7; i++) {
            tTabTopSel[i] = Textures.loadTex("gui/sprites/container/creative_inventory/tab_top_selected_" + (i + 1) + ".png");
            tTabTopUnsel[i] = Textures.loadTex("gui/sprites/container/creative_inventory/tab_top_unselected_" + (i + 1) + ".png");
            tTabBotSel[i] = Textures.loadTex("gui/sprites/container/creative_inventory/tab_bottom_selected_" + (i + 1) + ".png");
            tTabBotUnsel[i] = Textures.loadTex("gui/sprites/container/creative_inventory/tab_bottom_unselected_" + (i + 1) + ".png");
        }

        allCreativeItems = Item.creativeList();
        // Keep legacy red bed ID in saves, but group it with the other colours in the menu.
        allCreativeItems.remove(Integer.valueOf(Block.RED_BED));
        allCreativeItems.add(allCreativeItems.indexOf(Block.BED_BY_COLOR[15]),Block.RED_BED);
        for(int i=0;i<bedSheets.length;i++)
            bedSheets[i]=Textures.loadTex("entity/bed/"+Block.COLOR_KEYS[i]+".png");
        gpuVendor = safeGlStr(GL_VENDOR);
        gpuRenderer = safeGlStr(GL_RENDERER);
        glVersion = safeGlStr(GL_VERSION);

        String vs = "#version 330 core\n"
                + "layout(location=0) in vec2 aPos;\n"
                + "layout(location=1) in vec2 aUV;\n"
                + "layout(location=2) in vec4 aCol;\n"
                + "uniform mat4 uProj;\n"
                + "out vec2 vUV; out vec4 vCol;\n"
                + "void main() { gl_Position = uProj * vec4(aPos, 0.0, 1.0); vUV = aUV; vCol = aCol; }\n";
        String fs = "#version 330 core\n"
                + "in vec2 vUV; in vec4 vCol;\n"
                + "uniform sampler2D uTex;\n"
                + "out vec4 frag;\n"
                + "void main() { vec4 t = texture(uTex, vUV); if (t.a < 0.02) discard; frag = t * vCol; }\n";
        shader = new GL.Shader(vs, fs);
        mesh = new GL.Mesh(new int[][]{{2, 0}, {2, 0}, {4, 1}}, true);
        vb = new GL.VB(1 << 18);
    }

    public void addChat(String text, int color) {
        addChatClickable(text, color, null);
    }

    public void addChatClickable(String text, int color, String clickCommand) {
        chatLog.add(new ChatMsg(text, color, clickCommand));
        while (chatLog.size() > 30) chatLog.remove(0);
    }

    public void tickChat(float dt) {
        for (ChatMsg m : chatLog) m.age += dt;
    }

    static int maxGuiScale() {
        return Math.max(1, Math.min(4, Math.min(Main.width / 320, Main.height / 240)));
    }

    private static String searchKey(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT).replace('ё','е').replace('_',' ').trim();
    }

    public void beginFrame() {
        int limit = maxGuiScale();
        scale = Settings.guiScale > 0 ? Math.min(limit, Settings.guiScale) : limit;
        gw = Main.width / (float) scale;
        gh = Main.height / (float) scale;
        mx = (float) Input.mouseX / scale;
        my = (float) Input.mouseY / scale;
        ortho.identity().ortho(0, gw, gh, 0, -1, 1);
        vb.reset();
        Font.begin();
        hoverTooltip = null;
        if (!Input.buttons[GLFW_MOUSE_BUTTON_LEFT]) draggingSlider = -1;
        if (invDragMode == 2 && !Input.buttons[GLFW_MOUSE_BUTTON_RIGHT]) finishDrag();
        if (invDragMode == 1 && !Input.buttons[GLFW_MOUSE_BUTTON_LEFT]) finishDrag();
        if (ghostTimer > 0f) {
            ghostTimer = Math.max(0f, ghostTimer - 0.016f);
            if (ghostTimer <= 0f) ghostRecipe = null;
        }
    }

    private void finishDrag() {
        invDragMode = 0;
        dragSlots.clear();
        dragKeys.clear();
        dragBaseCounts.clear();
    }

    public void endFrame() {
        flushQuads(Textures.glId, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        Font.flush(ortho);
        if (hoverTooltip != null) {
            String[] lines = hoverTooltip.split("\n");
            float tw = 0;
            for (String ln : lines) {
                String clean = stripTooltipColor(ln);
                tw = Math.max(tw, Font.width(clean, 1f));
            }
            tw += 10;
            float th = 6 + lines.length * 10 - (lines.length == 1 ? 2 : 0);
            float tx = Math.max(4, Math.min(gw - tw - 4, tooltipX + 10));
            float ty = Math.max(4, Math.min(gh - th - 4, tooltipY - th));
            rect(tx - 1, ty, tw + 2, th, 0xF0100010);
            rect(tx, ty - 1, tw, th + 2, 0xF0100010);
            rect(tx, ty, tw, 1, 0xFF5000FF);
            rect(tx, ty + th - 1, tw, 1, 0xFF28007F);
            rect(tx, ty, 1, th, 0xFF3E00C0);
            rect(tx + tw - 1, ty, 1, th, 0xFF3E00C0);
            for (int li = 0; li < lines.length; li++) {
                String ln = lines[li];
                int col = parseTooltipColor(ln);
                String text = stripTooltipColor(ln);
                Font.draw(text, tx + 5, ty + 3 + li * 10, 1f, col, true);
            }
            flushQuads(Textures.glId, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            Font.flush(ortho);
        }
    }

    private static String stripTooltipColor(String ln) {
        if (ln.startsWith("\u00a7#") && ln.length() >= 8) return ln.substring(8);
        if (ln.startsWith("\u00a7") && ln.length() >= 2) return ln.substring(2);
        return ln;
    }

    private static int parseTooltipColor(String ln) {
        if (ln.startsWith("\u00a7#") && ln.length() >= 8) {
            try { return 0xFF000000 | Integer.parseInt(ln.substring(2, 8), 16); } catch (Exception ignored) {}
        }
        if (ln.startsWith("\u00a7") && ln.length() >= 2) {
            switch (ln.charAt(1)) {
                case '0': return 0xFF000000; case '1': return 0xFF0000AA; case '2': return 0xFF00AA00; case '3': return 0xFF00AAAA;
                case '4': return 0xFFAA0000; case '5': return 0xFFAA00AA; case '6': return 0xFFFFAA00; case '7': return 0xFFAAAAAA;
                case '8': return 0xFF555555; case '9': return 0xFF5555FF; case 'a': return 0xFF55FF55; case 'b': return 0xFF55FFFF;
                case 'c': return 0xFFFF5555; case 'd': return 0xFFFF55FF; case 'e': return 0xFFFFFF55; case 'f': return 0xFFFFFFFF;
            }
        }
        return 0xFFFFFFFF;
    }

    void flushQuads() { flushQuads(Textures.glId, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); }

    void flushLayer() {
        flushQuads();
        Font.flush(ortho);
        Font.begin();
    }

    void beginScissor(float top, float bot) {
        flushLayer();
        glEnable(GL_SCISSOR_TEST);
        glScissor(0, Math.max(0, Main.height - Math.round(bot * scale)), Main.width, Math.max(1, Math.round((bot - top) * scale)));
    }

    void endScissor() {
        flushLayer();
        glDisable(GL_SCISSOR_TEST);
    }

    static List<String> wrapChatText(String text, float scale, float maxTextW) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) { lines.add(""); return lines; }
        float limit = Math.max(24f, maxTextW);
        int i = 0, n = text.length();
        while (i < n) {
            int lastSpace = -1;
            int fitEnd = i;
            for (int j = i + 1; j <= n; j++) {
                if (text.charAt(j - 1) == ' ') lastSpace = j - 1;
                if (Font.width(text.substring(i, j), scale) <= limit) fitEnd = j;
                else break;
            }
            if (fitEnd == i) fitEnd = i + 1; // Guarantee forward progress on narrow widths
            int nextStart;
            String line;
            if (fitEnd < n && lastSpace > i) {
                line = text.substring(i, lastSpace);
                nextStart = lastSpace + 1;
            } else {
                line = text.substring(i, fitEnd);
                nextStart = fitEnd;
            }
            lines.add(line);
            i = nextStart;
            while (i < n && text.charAt(i) == ' ') i++;
        }
        return lines;
    }

    private void flushQuads(int texId, int srcBlend, int dstBlend) {
        if (vb.verts == 0) return;
        mesh.upload(vb, true);
        shader.use();
        shader.set("uProj", ortho);
        shader.seti("uTex", 0);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, texId);
        glEnable(GL_BLEND);
        glBlendFuncSeparate(srcBlend, dstBlend, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);
        mesh.drawQuads();
        vb.reset();
    }

    /** Draw a standalone Minecraft GUI PNG texture (or sub-rectangle of it). */
    void drawTex(Textures.Tex t, float x, float y, float w, float h,
                 float sx, float sy, float sw, float sh, int argb) {
        if (t == null) return;
        flushQuads();
        quad(x, y, x + w, y + h, sx / t.w, sy / t.h, (sx + sw) / t.w, (sy + sh) / t.h, argb);
        flushQuads(t.id, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    }

    void drawTex(Textures.Tex t, float x, float y, float w, float h) {
        if (t != null) drawTex(t, x, y, w, h, 0, 0, t.w, t.h, 0xFFFFFFFF);
    }

    void setTooltip(String text) {
        hoverTooltip = text; tooltipX = mx; tooltipY = my;
    }

    /** Official Minecraft button horizontal slice (preserves crisp borders at any width, including > 200px!). */
    void drawButtonTex(Textures.Tex t, float x, float y, float w, float h, int tint) {
        if (t == null) { rect(x, y, w, h, 0xFF8C8C8C); return; }
        flushQuads();
        if (w <= t.w) {
            float halfW = w * 0.5f;
            quad(x, y, x + halfW, y + h, 0f, 0f, halfW / t.w, 1f, tint);
            float rightW = w - halfW;
            float rightU = Math.max(0f, (t.w - rightW) / t.w);
            quad(x + halfW, y, x + w, y + h, rightU, 0f, 1f, 1f, tint);
        } else {
            float cap = Math.min(4f, t.w * 0.25f);
            float uL = cap / t.w;
            float uR = (t.w - cap) / t.w;
            float midTexW = t.w - cap * 2f;
            // Left cap
            quad(x, y, x + cap, y + h, 0f, 0f, uL, 1f, tint);
            // Tiled middle (no border seam, crisp pixel-art grain)
            float cur = x + cap;
            float end = x + w - cap;
            while (cur < end) {
                float seg = Math.min(midTexW, end - cur);
                float uEnd = uL + (seg / t.w);
                quad(cur, y, cur + seg, y + h, uL, 0f, uEnd, 1f, tint);
                cur += seg;
            }
            // Right cap
            quad(x + w - cap, y, x + w, y + h, uR, 0f, 1f, 1f, tint);
        }
        flushQuads(t.id, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    }

    // ---------------------------------------------------------------- Atlas Primitives
    public void rect(float x, float y, float w, float h, int argb) {
        float u = Textures.u(whiteTex) + Textures.TS * 0.5f;
        float v = Textures.v(whiteTex) + Textures.TS * 0.5f;
        quad(x, y, x + w, y + h, u, v, u, v, argb);
    }

    private static final class BossHealth {
        float previous, trail, hold;
        int seen;
    }
    private final Map<Object,BossHealth> healthBars = new WeakHashMap<>();

    void drawBossBar(Object owner, String name, float y, float fraction, String color) {
        float ratio = Math.max(0, Math.min(1, fraction));
        BossHealth state = healthBars.computeIfAbsent(owner, key -> new BossHealth());
        if (state.seen != uiFrame-1 || ratio > state.previous) {
            state.trail = ratio;
            state.hold = 0;
        } else if (ratio < state.previous) {
            state.trail = Math.max(state.trail, state.previous);
            state.hold = .105f;
        } else if (state.hold > 0) state.hold -= frameSeconds;
        else state.trail += (ratio-state.trail)*(1f-(float)Math.exp(-12*frameSeconds));
        state.previous = ratio;
        state.seen = uiFrame;

        int width = Math.min(182, Math.max(1,(int)gw-12));
        float x = Math.round((gw-width)*.5f), top = y+10;
        int fill = ratio > 0 ? Math.max(1,Math.round(ratio*width)) : 0;
        int trail = Math.round(state.trail*width);
        float textScale = Math.min(1, (gw-12)/Math.max(1,Font.width(name,1)));
        Font.drawCentered(name, x+width*.5f, y, textScale, 0xffffffff, true);
        String path = "gui/sprites/boss_bar/" + color;
        Textures.Tex back = Textures.loadTex(path+"_background.png");
        Textures.Tex bar = Textures.loadTex(path+"_progress.png");
        rect(x,top+1,width,5,0x74000000);
        if (back != null) drawTex(back,x,top,width,5);
        else rect(x,top,width,5,0xff302535);
        if (trail > fill) {
            int gleam = switch (color) {
                case "purple" -> 0xffdfaeff;
                case "pink" -> 0xffffb1d3;
                case "blue" -> 0xffa5edf8;
                default -> 0xffffc5ad;
            };
            rect(x+fill,top+1,trail-fill,3,gleam);
            rect(x+fill,top+3,trail-fill,1,0x50000000);
        }
        if (fill > 0) {
            if (bar != null) drawTex(bar,x,top,fill,5,0,0,bar.w*fill/(float)width,bar.h,0xffffffff);
            else rect(x,top,fill,5,0xffbf47da);
            if (fill > 2) {
                rect(x+1,top+1,fill-2,1,0x32ffffff);
                rect(x+1,top+3,fill-2,1,0x29000000);
            }
            if (fill < width) rect(x+fill-1,top+1,1,3,0x55ffffff);
        }
    }

    public void tile(int texId, float x, float y, float w, float h, int argb) {
        float u0 = Textures.u(texId), v0 = Textures.v(texId);
        quad(x, y, x + w, y + h, u0, v0, u0 + Textures.TS, v0 + Textures.TS, argb);
    }

    public void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int argb) {
        int a = (argb >>> 24) & 255, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        vb.ensure(4 * 20);
        vb.f(x0).f(y0).f(u0).f(v0).b(r).b(g).b(b).b(a);
        vb.f(x0).f(y1).f(u0).f(v1).b(r).b(g).b(b).b(a);
        vb.f(x1).f(y1).f(u1).f(v1).b(r).b(g).b(b).b(a);
        vb.f(x1).f(y0).f(u1).f(v0).b(r).b(g).b(b).b(a);
        vb.verts += 4;
    }

    private void poly4(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3,
                       float u0, float v0, float u1, float v1, int argb) {
        int a = (argb >>> 24) & 255, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        vb.ensure(4 * 20);
        vb.f(x0).f(y0).f(u0).f(v0).b(r).b(g).b(b).b(a);
        vb.f(x1).f(y1).f(u0).f(v1).b(r).b(g).b(b).b(a);
        vb.f(x2).f(y2).f(u1).f(v1).b(r).b(g).b(b).b(a);
        vb.f(x3).f(y3).f(u1).f(v0).b(r).b(g).b(b).b(a);
        vb.verts += 4;
    }

    public void mcPanel(float x, float y, float w, float h) {
        rect(x + 1, y - 1, w - 2, h + 2, 0xFF000000);
        rect(x - 1, y + 1, w + 2, h - 2, 0xFF000000);
        rect(x, y, w, h, 0xFFC6C6C6);
        rect(x + 1, y, w - 3, 2, 0xFFFFFFFF);
        rect(x, y + 1, 2, h - 3, 0xFFFFFFFF);
        rect(x + 2, y + h - 2, w - 3, 2, 0xFF555555);
        rect(x + w - 2, y + 2, 2, h - 3, 0xFF555555);
        rect(x + 2, y + 2, w - 4, h - 4, 0xFFC6C6C6);
    }

    public void dirtBackground() {
        float s = 32f;
        for (float y = 0; y < gh; y += s)
            for (float x = 0; x < gw; x += s)
                tile(dirtTex, x, y, s, s, 0xFF424242);
    }

    private record Widget(float x, float y, float w, float h) {}
    private static final class Motion {
        float hover, press;
        int seen;
    }
    private final Map<Widget, Motion> motions = new HashMap<>();
    private int uiFrame, page = -1;
    private float frameSeconds = 1f/60, fadeLeft, fadeDuration, snapshotAge;
    private float motionScale = 1;

    private int lastSlotFrame = -2, slotGoal;
    private float slotPos, slotFrom, slotTime;
    float hotbarPosition(int slot) {
        if (lastSlotFrame != uiFrame - 1) {
            slotGoal = slot;
            slotFrom = slotPos = slot;
        } else if (slot != slotGoal) {
            slotFrom = slotPos;
            slotGoal = slot;
            slotTime = 0;
        }
        lastSlotFrame = uiFrame;
        slotTime = Math.min(1, slotTime + frameSeconds / .115f);
        float k = 1 - slotTime;
        return slotPos = slotGoal + (slotFrom - slotGoal) * k*k*k;
    }

    private static boolean panel(int id) {
        return switch (id) {
            case SCR_INV, SCR_CRAFT, SCR_FURNACE, SCR_BLAST_FURNACE, SCR_SMOKER,
                 SCR_CHEST, SCR_ENDER_CHEST, SCR_BARREL, SCR_SHULKER, SCR_SMITHING,
                 SCR_BREWING, SCR_GRINDSTONE, SCR_STONECUTTER, SCR_SIGN, SCR_LECTERN,
                 SCR_BOOK, SCR_VILLAGER, SCR_ENCHANT, SCR_ANVIL -> true;
            default -> false;
        };
    }

    // Keep only the transparent window for closing, so the camera and HUD stay live.
    private int panelFbo, panelTex, panelDepth, panelW, panelH, previousFbo;
    private float panelTime;
    private boolean drawingPanel;
    private float panelEase() { return panelTime * panelTime * (3 - 2 * panelTime); }
    private float panelOffset() { return Math.round((1 - panelEase()) * 9 * scale) / (float)scale; }

    void beginPanel() {
        previousFbo = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        if (panelFbo == 0) {
            panelFbo = glGenFramebuffers();
            panelTex = glGenTextures();
            panelDepth = glGenRenderbuffers();
        }
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, panelFbo);
        if (panelW != Main.width || panelH != Main.height) {
            panelW = Main.width;
            panelH = Main.height;
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D, panelTex);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,panelW,panelH,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
            glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,panelTex,0);
            glBindRenderbuffer(GL_RENDERBUFFER,panelDepth);
            glRenderbufferStorage(GL_RENDERBUFFER,GL_DEPTH_COMPONENT24,panelW,panelH);
            glFramebufferRenderbuffer(GL_DRAW_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_RENDERBUFFER,panelDepth);
            glBindRenderbuffer(GL_RENDERBUFFER,0);
            glBindTexture(GL_TEXTURE_2D,Textures.glId);
        }
        glClearBufferfv(GL_COLOR,0,new float[4]);
        drawingPanel = true;
        my -= panelOffset();
    }

    private void compositePanel() {
        float a = panelEase(), y = panelOffset();
        rect(0,0,gw,gh,Math.round(160*a) << 24);
        flushQuads();
        // RGB is already multiplied by coverage in the offscreen buffer.
        quad(0,y,gw,gh+y,0,1,1,0,Math.round(255*a)*0x01010101);
        flushQuads(panelTex,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
        glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        glBindTexture(GL_TEXTURE_2D,Textures.glId);
    }

    private int pageId(int screen) {
        if (screen == SCR_STATS) return 110 + menus.statsTab;
        if (screen == SCR_ADVANCEMENTS) return 120 + menus.advTab;
        if (screen == SCR_GUIDE) return 200 + guide.pageIndex();
        return screen == SCR_CREATE ? 100 + menus.createTab : screen;
    }

    private static boolean immediate(int page) {
        return page == SCR_CHAT || page == SCR_SPLASH || page == SCR_LOADING || page == SCR_DEAD;
    }

    // Keep the displayed frame separate from the fade source so Esc can reverse a fade.
    private static final class Snapshot {
        int texture, width, height;
        boolean fits() {
            return texture != 0 && width == Main.width && height == Main.height;
        }
        void capture() {
            if (Main.width <= 0 || Main.height <= 0) return;
            glActiveTexture(GL_TEXTURE0);
            if (texture == 0) texture = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, texture);
            if (!fits()) {
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
                glCopyTexImage2D(GL_TEXTURE_2D, 0, GL_RGB8, 0, 0, Main.width, Main.height, 0);
                width = Main.width;
                height = Main.height;
            } else {
                glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 0, 0, Main.width, Main.height);
            }
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
        }
        void dispose() {
            if (texture != 0) glDeleteTextures(texture);
            texture = width = height = 0;
        }
    }
    private Snapshot source = new Snapshot(), displayed = new Snapshot();

    void beginPage(int screen, double dt) {
        beginFrame();
        int next = pageId(screen);
        frameSeconds = (float)Math.max(0, Math.min(.1, dt));
        int duration = Settings.TRANSITION_MS[Settings.transitionMode];
        motionScale = duration / 210f;
        snapshotAge += frameSeconds;
        uiFrame++;
        if (motionScale == 0) panelTime = 0;
        else if (panel(next)) panelTime = Math.min(1, panelTime + frameSeconds / (.20f * motionScale));
        else if (next == SCR_PLAY && panelW == Main.width && panelH == Main.height)
            panelTime = Math.max(0, panelTime - frameSeconds / (.15f * motionScale));
        else panelTime = 0;

        if (page != next) {
            boolean change = duration > 0 && !panel(page) && !panel(next) && page >= 0
                    && !immediate(page) && !immediate(next);
            if (change && page == SCR_PLAY && fadeLeft == 0) displayed.capture();
            if (change && displayed.fits()) {
                Snapshot spare = source;
                source = displayed;
                displayed = spare;
                fadeLeft = fadeDuration = duration / 1000f;
            } else fadeLeft = 0;
            motions.clear();
            page = next;
            snapshotAge = 1;
        } else {
            fadeLeft = Math.max(0, fadeLeft - frameSeconds);
            if (fadeLeft == 0 && fadeDuration > 0) {
                snapshotAge = 1;
                fadeDuration = 0;
            }
            if ((uiFrame & 63) == 0) motions.values().removeIf(m -> m.seen < uiFrame-1);
        }
        if (duration == 0 || !source.fits()) fadeLeft = 0;
        if (duration == 0) {
            displayed.dispose();
            source.dispose();
        }
    }

    void endPage(int screen) {
        endFrame();
        if (drawingPanel) {
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,previousFbo);
            drawingPanel = false;
            my += panelOffset();
            compositePanel();
        } else if (page == SCR_PLAY && panelTime > 0 && panelTex != 0) compositePanel();
        if (fadeLeft > 0) {
            float t = fadeLeft / fadeDuration;
            int alpha = Math.round(255 * t*t*(3-2*t));
            quad(0,0,gw,gh,0,1,1,0,(alpha << 24) | 0xffffff);
            flushQuads(source.texture, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
        }
        if (motionScale > 0 && !panel(page) && !immediate(page)
                && (fadeLeft > 0 || (page != SCR_PLAY && (pageId(screen) != page
                    || snapshotAge >= .05f || !displayed.fits())))) {
            displayed.capture();
            snapshotAge = 0;
        }
    }

    private Motion animate(float x, float y, float w, float h, boolean over, boolean click) {
        Motion m = motions.computeIfAbsent(new Widget(x,y,w,h), key -> new Motion());
        if (m.seen < uiFrame-1) m.hover = m.press = 0;
        m.seen = uiFrame;
        float k = 1f - (float)Math.exp(-frameSeconds * (over ? 26 : 20));
        m.hover += ((over ? 1f : 0f) - m.hover) * k;
        if (over && click) m.press = 1;
        else if (!over || !Input.buttons[GLFW_MOUSE_BUTTON_LEFT]) m.press *= (float)Math.exp(-frameSeconds*18);
        if (m.hover < .003f) m.hover = 0;
        if (m.hover > .997f) m.hover = 1;
        if (m.press < .003f) m.press = 0;
        return m;
    }

    private static int mixRgb(int a, int b, float t) {
        int result = 0xff000000;
        for (int shift=0; shift<=16; shift+=8) {
            int from = (a >> shift)&255, to = (b >> shift)&255;
            result |= Math.round(from + (to-from)*t) << shift;
        }
        return result;
    }

    private void blendButton(Textures.Tex normal, Textures.Tex highlight,
                             float x,float y,float w,float h,int tint,float hover) {
        if (normal == null && highlight == null) {
            rect(x,y,w,h,mixRgb(0x585f6b,0xb7d2ef,hover));
            return;
        }
        if (hover < 1 || highlight == null) drawButtonTex(normal,x,y,w,h,tint);
        if (hover > 0 && highlight != null)
            drawButtonTex(highlight,x,y,w,h,(Math.round(255*hover)<<24) | (tint & 0xffffff));
    }

    boolean tabButton(String label,float x,float w,boolean selected,boolean clicked) {
        boolean over = mx >= x && mx <= x+w && my >= 4 && my <= 26;
        Motion m = animate(x,4,w,22,over,clicked);
        blendButton(selected ? tTabSel : tTab, selected ? tTabSelHov : tTabHov,
                x,4+m.press,w,22-m.press,0xffffffff,m.hover);
        Font.drawCentered(label,x+w*.5f,11+m.press,1,selected ? 0xffffffff : mixRgb(0xa0a0a0,0xffffff,m.hover),true);
        if (over && clicked) Audio.click();
        return over && clicked;
    }

    boolean mcButton(String label, float x, float y, float w, float h, boolean clicked, boolean enabled) {
        boolean hov = enabled && mx >= x && mx <= x + w && my >= y && my <= y + h;
        Motion motion = animate(x,y,w,h,hov,clicked);
        float hover = enabled ? motion.hover : 0;
        float push = enabled ? motion.press : 0;
        y += push;
        if (Settings.highContrast) {
            rect(x, y, w, h, !enabled ? 0xFF202020 : mixRgb(0,0x353510,hover));
            int brd = !enabled ? 0xFF666666 : mixRgb(0xffffff,0xffff00,hover);
            rect(x, y, w, 1, brd); rect(x, y + h - 1, w, 1, brd);
            rect(x, y, 1, h, brd); rect(x + w - 1, y, 1, h, brd);
        } else {
            int tint = mixRgb(mixRgb(0xbcbcbc,0xdcdcdc,hover),0x929292,push);
            if (!enabled) drawButtonTex(tBtnDis,x,y,w,h,0xff949494);
            else blendButton(tBtn,tBtnHov,x,y,w,h,tint,hover);
        }
        int txtCol = !enabled ? 0xFFA0A0A0 : mixRgb(0xe8e8e8,0xffffa0,hover);
        float textScale = Math.min(1f, (w - 6f) / Math.max(1f, Font.width(label, 1f)));
        Font.drawCentered(label, x + w * 0.5f, y + (h - 8 * textScale) * 0.5f, textScale, txtCol, true);
        if (hov && clicked) { Audio.click(); return true; }
        return false;
    }

    boolean mcButton(String label, float x, float y, float w, float h, boolean clicked) {
        return mcButton(label, x, y, w, h, clicked, true);
    }

    boolean drawIconButton(Textures.Tex icon, String fallbackText, float x, float y, float size, boolean clicked) {
        boolean res = mcButton(icon == null ? fallbackText : "", x, y, size, size, clicked, true);
        if (icon != null) {
            Motion m = motions.get(new Widget(x,y,size,size));
            drawTex(icon, x+2, y+2+m.press, size-4, size-4, 0,0,icon.w,icon.h,mixRgb(0xffffff,0xffffcc,m.hover));
        }
        return res;
    }

    boolean drawLockButton(float x, float y, boolean locked, boolean enabled, boolean clicked) {
        boolean hov = enabled && mx >= x && mx <= x + 20 && my >= y && my <= y + 20;
        Textures.Tex t = locked ? (enabled ? tLockLocked : tLockLockedDis)
                : (enabled ? tLockUnlocked : tLockUnlockedDis);
        if (t == null) return mcButton(locked ? "L" : "U", x, y, 20, 20, clicked, enabled);
        Motion m = animate(x,y,20,20,hov,clicked);
        blendButton(t,locked ? tLockLockedHov : tLockUnlockedHov,x,y+m.press,20,20,0xffffffff,enabled ? m.hover : 0);
        if (hov && clicked) { Audio.click(); return true; }
        return false;
    }

    float mcSlider(int id, String label, float x, float y, float w, float h, float val, float min, float max, boolean clicked) {
        boolean hov = mx >= x && mx <= x + w && my >= y && my <= y + h;
        if (hov && clicked) draggingSlider = id;
        Motion m = animate(x,y,w,h,hov || draggingSlider == id,clicked);
        float out = val;
        if (draggingSlider == id) {
            float t = Math.max(0f, Math.min(1f, (mx - x - 4) / (w - 8)));
            out = min + t * (max - min);
        }
        float frac = Math.max(0f, Math.min(1f, (out - min) / (max - min)));
        if (Settings.highContrast) {
            rect(x, y, w, h, 0xFF000000);
            int brd = mixRgb(0xffffff,0xffff00,m.hover);
            rect(x, y, w, 1, brd); rect(x, y + h - 1, w, 1, brd);
            rect(x, y, 1, h, brd); rect(x + w - 1, y, 1, h, brd);
            rect(x + frac * (w - 8), y + 1, 8, h - 2, mixRgb(0xffffff,0xffff00,m.hover));
        } else {
            drawButtonTex(tSlider, x, y, w, h, 0xFFB0B0B0);
            float kx = x + frac * (w - 8);
            int tint = mixRgb(0xbcbcbc,0xdcdcdc,m.hover);
            if (tSliderKnob != null) blendButton(tSliderKnob,tSliderKnobHov,kx,y,8,h,tint,m.hover);
        }
        int txtCol = mixRgb(0xe8e8e8,0xffffa0,m.hover);
        float textScale = Math.min(1f, (w - 6f) / Math.max(1f, Font.width(label, 1f)));
        Font.drawCentered(label, x + w * 0.5f, y + (h - 8 * textScale) * 0.5f, textScale, txtCol, true);
        return out;
    }

    private void drawIsoBox(float cx, float cy, float rx, float ry, float vh,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            int topT, int leftT, int rightT, int topCol, int leftCol, int rightCol) {
        drawIsoBoxUV(cx, cy, rx, ry, vh, x0, y0, z0, x1, y1, z1,
                topT, leftT, rightT, topCol, leftCol, rightCol,
                0f, 0f, 1f, 1f, 0f, 0f, 1f, 1f, 0f, 0f, 1f, 1f);
    }

    private void drawIsoBoxUV(float cx, float cy, float rx, float ry, float vh,
                              float x0, float y0, float z0, float x1, float y1, float z1,
                              int topT, int leftT, int rightT, int topCol, int leftCol, int rightCol,
                              float tu0, float tv0, float tu1, float tv1,
                              float lu0, float lv0, float lu1, float lv1,
                              float ru0, float rv0, float ru1, float rv1) {
        if (topT >= 0) {
            float tx = Textures.u(topT), ty = Textures.v(topT), ts = Textures.TS;
            poly4(cx + (x0 - z0) * rx, cy + (x0 + z0 - 1f) * ry - (y1 - 0.5f) * vh,
                    cx + (x0 - z1) * rx, cy + (x0 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                    cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                    cx + (x1 - z0) * rx, cy + (x1 + z0 - 1f) * ry - (y1 - 0.5f) * vh,
                    tx + ts * tu0, ty + ts * tv0, tx + ts * tu1, ty + ts * tv1, topCol);
        }
        if (leftT >= 0) {
            float lx = Textures.u(leftT), ly = Textures.v(leftT), ts = Textures.TS;
            poly4(cx + (x0 - z1) * rx, cy + (x0 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                    cx + (x0 - z1) * rx, cy + (x0 + z1 - 1f) * ry - (y0 - 0.5f) * vh,
                    cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y0 - 0.5f) * vh,
                    cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                    lx + ts * lu0, ly + ts * lv0, lx + ts * lu1, ly + ts * lv1, Textures.shade(leftCol, 0.84f));
        }
        if (rightT >= 0) {
            float rux = Textures.u(rightT), ruy = Textures.v(rightT), ts = Textures.TS;
            poly4(cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                    cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y0 - 0.5f) * vh,
                    cx + (x1 - z0) * rx, cy + (x1 + z0 - 1f) * ry - (y0 - 0.5f) * vh,
                    cx + (x1 - z0) * rx, cy + (x1 + z0 - 1f) * ry - (y1 - 0.5f) * vh,
                    rux + ts * ru0, ruy + ts * rv0, rux + ts * ru1, ruy + ts * rv1, Textures.shade(rightCol, 0.66f));
        }
    }

    private final Textures.Tex[] bedSheets = new Textures.Tex[16];

    // Two 16x16 mattress sections, six pixels of fabric and frame, three pixels of leg.
    private void drawBedIcon(int id, float cx, float cy, float size) {
        Textures.Tex sheet = bedSheets[Block.bedColorIdx(id)];
        float dx = size * 0.0204f, dy = size * 0.0113f, up = size * 0.031f;
        float top = cy - 24 * dy - 4.5f * up;
        if (sheet == null) {
            tile(Block.bedWoolTex[Block.bedColorIdx(id)],cx-size/2,cy-size/2,size,size,0xFFFFFFFF);
            return;
        }
        flushQuads();
        for (int i=0;i<4;i++) {
            float x0 = (i&2)==0 ? -15.5f : 13.5f, z0 = (i&1)==0 ? -7.5f : 5.5f;
            float v=3+6*i;
            drawIsoCustomBox(cx,cy,dx,dy,up,x0,-4,z0,x0+3,-1,z0+3,64,64,
                    53,v,56,v+3,50,v,53,v+3,56,v,59,v+3);
        }
        float left=cx-24*dx, y=top+16*dy, depth=6*up;
        for(int half=0;half<2;half++) {
            float v=half==0?6:28;
            float x=left+half*16*dx, edge=y+half*16*dy;
            float x1=x+16*dx, y1=edge+16*dy;
            poly4(x+16*dx,edge-16*dy,x1+16*dx,y1-16*dy,x1,y1,x,edge,6f/64,v/64,22f/64,(v+16)/64,0xFFFFFFFF);
            poly4(x,edge,x1,y1,x1,y1+depth,x,edge+depth,22f/64,v/64,28f/64,(v+16)/64,0xFFDCDCDC);
        }
        float foot=cx+8*dx, bottom=top+48*dy;
        poly4(foot,bottom,foot,bottom+depth,foot+16*dx,bottom-16*dy+depth,foot+16*dx,bottom-16*dy,
                22f/64,28f/64,38f/64,22f/64,0xFFB7B7B7);
        flushQuads(sheet.id,GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
    }

    private Textures.Tex uiDragonTex;

    private void drawIsoCustomBox(float cx, float cy, float rx, float ry, float vh,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  float tw, float th,
                                  float tu0, float tv0, float tu1, float tv1,
                                  float lu0, float lv0, float lu1, float lv1,
                                  float ru0, float rv0, float ru1, float rv1) {
        poly4(cx + (x0 - z0) * rx, cy + (x0 + z0 - 1f) * ry - (y1 - 0.5f) * vh,
                cx + (x0 - z1) * rx, cy + (x0 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                cx + (x1 - z0) * rx, cy + (x1 + z0 - 1f) * ry - (y1 - 0.5f) * vh,
                tu0 / tw, tv0 / th, tu1 / tw, tv1 / th, 0xFFFFFFFF);
        poly4(cx + (x0 - z1) * rx, cy + (x0 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                cx + (x0 - z1) * rx, cy + (x0 + z1 - 1f) * ry - (y0 - 0.5f) * vh,
                cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y0 - 0.5f) * vh,
                cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                lu0 / tw, lv0 / th, lu1 / tw, lv1 / th, Textures.shade(0xFFFFFFFF, 0.84f));
        poly4(cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y1 - 0.5f) * vh,
                cx + (x1 - z1) * rx, cy + (x1 + z1 - 1f) * ry - (y0 - 0.5f) * vh,
                cx + (x1 - z0) * rx, cy + (x1 + z0 - 1f) * ry - (y0 - 0.5f) * vh,
                cx + (x1 - z0) * rx, cy + (x1 + z0 - 1f) * ry - (y1 - 0.5f) * vh,
                ru0 / tw, rv0 / th, ru1 / tw, rv1 / th, Textures.shade(0xFFFFFFFF, 0.66f));
    }

    /** True non-squished Minecraft 2:1 dimetric cube/model icon or crisp 16x16 item sprite. */
    public void drawItem(Item.Stack st, float x, float y, float size) {
        if (Item.empty(st)) return;
        int id = st.id;
        float cx = x + size * 0.5f, cy = y + size * 0.5f;
        float rx = size * 0.43f, ry = size * 0.215f, vh = size * 0.49f;

        int skHead = Item.mobHeadType(id);
        if (skHead >= 0) {
            if (skHead == 5) {
                if (uiDragonTex == null) uiDragonTex = Textures.loadTex("entity/enderdragon/dragon.png");
                if (uiDragonTex != null) {
                    flushQuads();
                    float drx = size * 0.24f, dry = size * 0.12f, dvh = size * 0.30f;
                    float dcx = cx - size * 0.04f, dcy = cy + size * 0.07f;
                    float sc16 = 1f / 16f;
                    // Back-to-front painter's order (cranium -> horns -> jaw -> snout -> nostrils, facing front-left toward +Z!)
                    drawIsoCustomBox(dcx, dcy, drx, dry, dvh, -8 * sc16, 0f, -8 * sc16, 8 * sc16, 16 * sc16, 8 * sc16,
                            uiDragonTex.w, uiDragonTex.h,
                            128, 30, 144, 46, 128, 46, 144, 62, 112, 46, 128, 62);
                    drawIsoCustomBox(dcx, dcy, drx, dry, dvh, 3 * sc16, 16 * sc16, -4 * sc16, 5 * sc16, 20 * sc16, 2 * sc16,
                            uiDragonTex.w, uiDragonTex.h,
                            6, 0, 8, 6, 6, 6, 8, 10, 0, 6, 6, 10);
                    drawIsoCustomBox(dcx, dcy, drx, dry, dvh, -5 * sc16, 16 * sc16, -4 * sc16, -3 * sc16, 20 * sc16, 2 * sc16,
                            uiDragonTex.w, uiDragonTex.h,
                            6, 0, 8, 6, 6, 6, 8, 10, 0, 6, 6, 10);
                    drawIsoCustomBox(dcx, dcy, drx, dry, dvh, -6 * sc16, -1 * sc16, 8 * sc16, 6 * sc16, 3 * sc16, 24 * sc16,
                            uiDragonTex.w, uiDragonTex.h,
                            192, 65, 204, 81, 192, 81, 204, 85, 176, 81, 192, 85);
                    drawIsoCustomBox(dcx, dcy, drx, dry, dvh, -6 * sc16, 4 * sc16, 8 * sc16, 6 * sc16, 9 * sc16, 24 * sc16,
                            uiDragonTex.w, uiDragonTex.h,
                            192, 44, 204, 60, 192, 60, 204, 65, 176, 60, 192, 65);
                    drawIsoCustomBox(dcx, dcy, drx, dry, dvh, 3 * sc16, 9 * sc16, 18 * sc16, 5 * sc16, 11 * sc16, 22 * sc16,
                            uiDragonTex.w, uiDragonTex.h,
                            116, 0, 118, 4, 116, 4, 118, 6, 112, 4, 116, 6);
                    drawIsoCustomBox(dcx, dcy, drx, dry, dvh, -5 * sc16, 9 * sc16, 18 * sc16, -3 * sc16, 11 * sc16, 22 * sc16,
                            uiDragonTex.w, uiDragonTex.h,
                            116, 0, 118, 4, 116, 4, 118, 6, 112, 4, 116, 6);
                    flushQuads(uiDragonTex.id, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
                    return;
                }
            }
            if (id == Item.PIGLIN_HEAD) {
                float p = 1f / 16f;
                drawIsoBox(cx, cy + size * 0.03f, size * 0.36f, size * 0.18f, size * 0.42f,
                        0.08f, 0.14f, 0.14f, 0.92f, 0.86f, 0.86f,
                        Block.texSkullTop[skHead], Block.texSkullFront[skHead], Block.texSkullSide[skHead],
                        0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
                drawIsoBoxUV(cx, cy + size * 0.03f, size * 0.36f, size * 0.18f, size * 0.42f,
                        0.32f, 0.14f, 0.86f, 0.68f, 0.50f, 0.96f,
                        Block.texSkullFront[skHead], Block.texSkullFront[skHead], Block.texSkullSide[skHead],
                        0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                        5 * p, 8 * p, 11 * p, 9 * p, 5 * p, 8 * p, 11 * p, 15 * p, 5 * p, 8 * p, 7 * p, 15 * p);
            } else {
                drawIsoBox(cx, cy + size * 0.03f, size * 0.36f, size * 0.18f, size * 0.42f,
                        0.12f, 0.12f, 0.12f, 0.88f, 0.88f, 0.88f,
                        Block.texSkullTop[skHead], Block.texSkullFront[skHead], Block.texSkullSide[skHead],
                        0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            }
        } else if (id == Item.SHIELD) {
            float sh = size * 0.86f, sw = sh * (12f / 22f);
            float rimW = Math.max(1.8f, size * 0.085f), bevelY = size * 0.045f;
            float x0 = cx - (sw + rimW) * 0.5f, x1 = x0 + sw, x2 = x1 + rimW;
            float y0 = cy - sh * 0.5f, y1 = cy + sh * 0.5f;
            float fu = Textures.u(Block.texShieldFront), fv = Textures.v(Block.texShieldFront), ts = Textures.TS;
            float su = Textures.u(Block.texShieldSide), sv = Textures.v(Block.texShieldSide);
            // Front face with subtle vanilla GUI tilt (bright oak planks + full iron border & rivets)
            poly4(x0, y0 - bevelY * 0.5f, x0, y1 - bevelY * 0.5f, x1, y1 + bevelY * 0.5f, x1, y0 + bevelY * 0.5f,
                    fu, fv, fu + ts, fv + ts, 0xFFFFFFFF);
            // Right 3D iron thickness rim
            poly4(x1, y0 + bevelY * 0.5f, x1, y1 + bevelY * 0.5f, x2, y1 - bevelY * 0.3f, x2, y0 - bevelY * 0.3f,
                    su, sv, su + ts, sv + ts, Textures.shade(0xFFFFFFFF, 0.68f));
            // Top 3D iron rim edge
            poly4(x0 + rimW * 0.65f, y0 - bevelY * 1.15f, x0, y0 - bevelY * 0.5f, x1, y0 + bevelY * 0.5f, x2, y0 - bevelY * 0.3f,
                    su, sv, su + ts, sv + ts, Textures.shade(0xFFFFFFFF, 0.92f));
        } else if (id == Block.COMPOSTER) {
            int sideT = Block.tex[id][2], topT = Block.texComposterTop, innerT = Block.tex[id][0];
            drawIsoBox(cx, cy, rx, ry, vh, 0f, 0f, 0f, 1f, 0.15f, 1f, innerT, -1, -1, 0xFF7A6648, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0f, 0f, 0f, 0.14f, 1f, 1f, topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0.14f, 0f, 0f, 1f, 1f, 0.14f, topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0.14f, 0f, 0.86f, 1f, 1f, 1f, topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0.86f, 0f, 0.14f, 1f, 1f, 0.86f, topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
        } else if (id == Block.LECTERN) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2], baseT = Block.texLecternBase, plankT = Block.tex[Block.OAK_PLANKS][0];
            drawIsoBox(cx, cy, rx, ry, vh, 0.06f, 0f, 0.06f, 0.94f, 0.14f, 0.94f, baseT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0.25f, 0.14f, 0.25f, 0.75f, 0.72f, 0.75f, plankT, Block.texLecternFront, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0.03f, 0.72f, 0.05f, 0.97f, 0.92f, 0.95f, topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0.18f, 0.92f, 0.18f, 0.82f, 0.98f, 0.82f, whiteTex, whiteTex, whiteTex, 0xFFF2EAD8, 0xFFE6DEC8, 0xFFD8CEB8);
        } else if (id == Block.GRINDSTONE) {
            int legT = Block.tex[Block.DARK_OAK_LOG][2], roundT = Block.texGrindstoneRound,
                sideT = Block.tex[id][2], pivT = Block.texGrindstonePivot;
            float p = 1f / 16f;
            // Strict back-to-front painter's order (x+z increasing toward viewer) matching official grindstone.json
            drawIsoBoxUV(cx, cy, rx, ry, vh, 2 * p, 0, 6 * p, 4 * p, 7 * p, 10 * p,
                    legT, legT, legT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 2 * p, 4 * p, 0, 0, 2 * p, 7 * p, 0, 0, 4 * p, 7 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 2 * p, 7 * p, 5 * p, 4 * p, 13 * p, 11 * p,
                    pivT, pivT, pivT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 2 * p, 6 * p, 0, 0, 2 * p, 6 * p, 4 * p, 0, 10 * p, 6 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 4 * p, 4 * p, 2 * p, 12 * p, 16 * p, 14 * p,
                    roundT, roundT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 8 * p, 12 * p, 0, 0, 8 * p, 12 * p, 0, 0, 12 * p, 12 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 12 * p, 0, 6 * p, 14 * p, 7 * p, 10 * p,
                    legT, legT, legT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 2 * p, 4 * p, 0, 0, 2 * p, 7 * p, 0, 0, 4 * p, 7 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 12 * p, 7 * p, 5 * p, 14 * p, 13 * p, 11 * p,
                    pivT, pivT, pivT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 2 * p, 6 * p, 0, 0, 2 * p, 6 * p, 4 * p, 0, 10 * p, 6 * p);
        } else if (id == Block.STONECUTTER) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2];
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 0f, 1f, 9f / 16f, 1f,
                    topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 1f, 1f, 0f, 7f / 16f, 1f, 1f, 0f, 7f / 16f, 1f, 1f);
            float sx0 = cx + (0.14f - 0.50f) * rx, syTop = cy - 0.30f * ry - (0.94f - 0.5f) * vh;
            float sx1 = cx + (0.86f - 0.50f) * rx, syBot = cy + 0.30f * ry - (0.56f - 0.5f) * vh;
            float sxM0 = cx + (0.14f - 0.50f) * rx, sxM1 = cx + (0.86f - 0.50f) * rx;
            float su = Textures.u(Block.texStonecutterSaw), sv = Textures.v(Block.texStonecutterSaw), ts = Textures.TS;
            poly4(sxM0, syTop - size * 0.07f, sxM0, syBot - size * 0.08f, sxM1, syBot + size * 0.08f, sxM1, syTop + size * 0.07f,
                    su + ts * 0.06f, sv + ts * 0.35f, su + ts * 0.94f, sv + ts, 0xFFFFFFFF);
        } else if (id == Block.ENCHANTING_TABLE) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2];
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 0f, 1f, 12f / 16f, 1f,
                    topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 1f, 1f, 0f, 4f / 16f, 1f, 1f, 0f, 4f / 16f, 1f, 1f);
        } else if (Block.isBed(id)) {
            drawBedIcon(id,cx,cy,size);
        } else if (Variants.type(id) == Block.STONE_BUTTON || Variants.type(id) == Block.OAK_BUTTON) {
            int t = Block.tex[id][0];
            drawIsoBoxUV(cx, cy, rx, ry, vh, .02f, .34f, .18f, .98f, .66f, .82f,
                    t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    .3125f,.375f,.6875f,.625f, .3125f,.4375f,.6875f,.5625f, .375f,.4375f,.625f,.5625f);
        } else if (Block.isPressurePlate(id)) {
            int t = Block.tex[id][0];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, p, 0.12f, p, 15 * p, 0.26f, 15 * p, t, t, t,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    p, p, 15 * p, 15 * p, p, 15 * p, 15 * p, 1f, p, 15 * p, 15 * p, 1f);
        } else if (Block.isCarpet(id)) {
            int t = Block.tex[id][1];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0.12f, 0f, 1f, 0.24f, 1f, t, t, t,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 1f, 1f, 0f, 15 * p, 1f, 1f, 0f, 15 * p, 1f, 1f);
        } else if (Variants.type(id) == Block.OAK_FENCE_GATE) {
            int t = Block.tex[id][0];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 2 * p, 7 * p, 2 * p, 14 * p, 9 * p, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 2 * p, 2 * p, 0, 0, 2 * p, 12 * p, 7 * p, 0, 9 * p, 12 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 2 * p, 3 * p, 7 * p, 14 * p, 6 * p, 9 * p, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    2 * p, 7 * p, 14 * p, 9 * p, 2 * p, 7 * p, 14 * p, 10 * p, 7 * p, 7 * p, 9 * p, 10 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 6 * p, 6 * p, 7 * p, 10 * p, 9 * p, 9 * p, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    6 * p, 4 * p, 10 * p, 7 * p, 6 * p, 4 * p, 10 * p, 7 * p, 7 * p, 4 * p, 9 * p, 7 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 2 * p, 9 * p, 7 * p, 14 * p, 12 * p, 9 * p, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    2 * p, 7 * p, 14 * p, 9 * p, 2 * p, 1 * p, 14 * p, 4 * p, 7 * p, 1 * p, 9 * p, 4 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 14 * p, 2 * p, 7 * p, 1f, 14 * p, 9 * p, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    14 * p, 0, 1f, 2 * p, 14 * p, 0, 1f, 12 * p, 7 * p, 0, 9 * p, 12 * p);
        } else if (Block.isSlab(id)) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2];
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 0f, 1f, 0.5f, 1f,
                    topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 1f, 1f, 0f, 0.5f, 1f, 1f, 0f, 0.5f, 1f, 1f);
        } else if (Block.isStairs(id)) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2];
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 0f, 1f, 0.5f, 1f,
                    topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 1f, 1f, 0f, 0.5f, 1f, 1f, 0f, 0.5f, 1f, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0.5f, 0f, 0.5f, 1f, 1f,
                    topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 0.5f, 1f, 0f, 0f, 0.5f, 0.5f, 0f, 0f, 1f, 0.5f);
        } else if (Block.isWall(id)) {
            int t = Block.tex[id][2];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 5 * p, 4 * p, 13 * p, 11 * p, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 5 * p, 4 * p, 11 * p, 0, 3 * p, 4 * p, 1f, 5 * p, 3 * p, 11 * p, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 4 * p, 0f, 4 * p, 12 * p, 1f, 12 * p, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    4 * p, 4 * p, 12 * p, 12 * p, 4 * p, 0, 12 * p, 1f, 4 * p, 0, 12 * p, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 12 * p, 0f, 5 * p, 1f, 13 * p, 11 * p, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    12 * p, 5 * p, 1f, 11 * p, 12 * p, 3 * p, 1f, 1f, 5 * p, 3 * p, 11 * p, 1f);
        } else if (id == Block.DAYLIGHT_DETECTOR) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 0f, 1f, 6 * p, 1f,
                    topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 1f, 1f, 0f, 10 * p, 1f, 1f, 0f, 10 * p, 1f, 1f);
        } else if (id == Block.LIGHTNING_ROD) {
            int t = Block.tex[id][2];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 6.5f * p, 0f, 6.5f * p, 9.5f * p, 12 * p, 9.5f * p, t, t, t,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 4 * p, 2 * p, 6 * p, 0, 4 * p, 2 * p, 1f, 0, 4 * p, 2 * p, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 5.2f * p, 12 * p, 5.2f * p, 10.8f * p, 1f, 10.8f * p, t, t, t,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 4 * p, 4 * p, 0, 0, 4 * p, 4 * p, 0, 0, 4 * p, 4 * p);
        } else if (id == Block.END_ROD) {
            int t = Block.tex[id][2];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 5.2f * p, 0f, 5.2f * p, 10.8f * p, 2 * p, 10.8f * p, t, t, t,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    2 * p, 2 * p, 6 * p, 6 * p, 2 * p, 6 * p, 6 * p, 7 * p, 2 * p, 6 * p, 6 * p, 7 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 6.5f * p, 2 * p, 6.5f * p, 9.5f * p, 1f, 9.5f * p, t, t, t,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    2 * p, 0, 4 * p, 2 * p, 0, 0, 2 * p, 14 * p, 0, 0, 2 * p, 14 * p);
        } else if (id == Block.BEACON) {
            int gT = Block.tex[Block.GLASS][2], oT = Block.tex[Block.OBSIDIAN][2], cT = Block.texBeaconCore;
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 2 * p, 0f, 2 * p, 14 * p, 3 * p, 14 * p, oT, oT, oT,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    2 * p, 2 * p, 14 * p, 14 * p, 2 * p, 13 * p, 14 * p, 1f, 2 * p, 13 * p, 14 * p, 1f);
            drawIsoBox(cx, cy, rx, ry, vh, 3 * p, 3 * p, 3 * p, 13 * p, 13 * p, 13 * p,
                    cT, cT, cT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0f, 0f, 0f, 1f, 1f, 1f,
                    gT, gT, gT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
        } else if (id == Block.CONDUIT) {
            int t = Block.tex[id][2];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 4 * p, 3 * p, 4 * p, 12 * p, 11 * p, 12 * p, t, t, t,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    2 * p, 2 * p, 14 * p, 14 * p, 2 * p, 2 * p, 14 * p, 14 * p, 2 * p, 2 * p, 14 * p, 14 * p);
        } else if (id == Block.DECORATED_POT) {
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, p, 0f, p, 15 * p, 13 * p, 15 * p,
                    Block.texDecoratedPotBase, Block.texDecoratedPotSide, Block.texDecoratedPotSide,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    p, p, 15 * p, 15 * p, p, 0f, 15 * p, 1f, p, 0f, 15 * p, 1f);
            drawIsoBox(cx, cy, rx, ry, vh, 5 * p, 13 * p, 5 * p, 11 * p, 14 * p, 11 * p,
                    Block.texDecoratedPotNeck, Block.texDecoratedPotNeck, Block.texDecoratedPotNeck, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 4 * p, 14 * p, 4 * p, 12 * p, 1f, 12 * p,
                    Block.texDecoratedPotCap, Block.texDecoratedPotCollar, Block.texDecoratedPotCollar, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
        } else if (id == Item.HEAVY_CORE || id == Block.HEAVY_CORE_BLK) {
            int t = Block.tex[Block.HEAVY_CORE_BLK][2];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 4 * p, 2 * p, 4 * p, 12 * p, 10 * p, 12 * p, t, t, t,
                    0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    8 * p, 0f, 1f, 8 * p, 0f, 0f, 8 * p, 8 * p, 0f, 0f, 8 * p, 8 * p);
        } else if (id == Block.SCAFFOLDING) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 0f, 2 * p, 14 * p, 2 * p, -1, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 1, 1, 0, 2 * p, 2 * p, 1f, 0, 2 * p, 2 * p, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 14 * p, 0f, 0f, 1f, 14 * p, 2 * p, -1, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 1, 1, 14 * p, 2 * p, 1f, 1f, 14 * p, 2 * p, 1f, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 14 * p, 2 * p, 14 * p, 1f, -1, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 1, 1, 0, 2 * p, 2 * p, 1f, 0, 2 * p, 2 * p, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 14 * p, 0f, 14 * p, 1f, 14 * p, 1f, -1, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 1, 1, 14 * p, 2 * p, 1f, 1f, 14 * p, 2 * p, 1f, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 14 * p, 0f, 1f, 1f, 1f, topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0, 0, 1f, 1f, 0, 0, 1f, 2 * p, 0, 0, 1f, 2 * p);
        } else if (Variants.type(id) == Block.OAK_TRAPDOOR || id == Block.IRON_TRAPDOOR) {
            int t = Block.tex[id][0];
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0.10f, 0f, 1f, 0.29f, 1f,
                    t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 1f, 1f, 0f, 13f / 16f, 1f, 1f, 0f, 13f / 16f, 1f, 1f);
        } else if (Variants.type(id) == Block.OAK_FENCE || id == Block.NETHER_BRICK_FENCE) {
            int t = Block.tex[id][0];
            float p = 1f / 16f;
            // Strict painter's order: back-left post -> horizontal bars -> front-right post
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0, 0, 6 * p, 4 * p, 1f, 10 * p,
                    t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    6 * p, 6 * p, 10 * p, 10 * p, 6 * p, 0, 10 * p, 1f, 6 * p, 0, 10 * p, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 4 * p, 6 * p, 7 * p, 12 * p, 9 * p, 9 * p,
                    t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    4 * p, 7 * p, 12 * p, 9 * p, 4 * p, 7 * p, 12 * p, 10 * p, 7 * p, 7 * p, 9 * p, 10 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 4 * p, 12 * p, 7 * p, 12 * p, 15 * p, 9 * p,
                    t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    4 * p, 7 * p, 12 * p, 9 * p, 4 * p, 1 * p, 12 * p, 4 * p, 7 * p, 1 * p, 9 * p, 4 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 12 * p, 0, 6 * p, 1f, 1f, 10 * p,
                    t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    6 * p, 6 * p, 10 * p, 10 * p, 6 * p, 0, 10 * p, 1f, 6 * p, 0, 10 * p, 1f);
        } else if (Variants.sensor(id)) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2], tenT = Block.texSculkTendrilInactive;
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 0f, 1f, 0.5f, 1f,
                    topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 1f, 1f, 0f, 0.5f, 1f, 1f, 0f, 0.5f, 1f, 1f);
            float tu = Textures.u(tenT), tv = Textures.v(tenT), ts = Textures.TS;
            float[][] tendrils = {
                    {3 * p, 3 * p, 3.6f * p, 1.2f * p},
                    {13 * p, 3 * p, 1.2f * p, -3.6f * p},
                    {3 * p, 13 * p, 1.2f * p, -3.6f * p},
                    {13 * p, 13 * p, 3.6f * p, 1.2f * p}
            };
            for (float[] td : tendrils) {
                float x0t = td[0] - td[2], z0t = td[1] + td[3];
                float x1t = td[0] + td[2], z1t = td[1] - td[3];
                poly4(cx + (x0t - z0t) * rx, cy + (x0t + z0t - 1f) * ry - 0.52f * vh,
                        cx + (x0t - z0t) * rx, cy + (x0t + z0t - 1f) * ry,
                        cx + (x1t - z1t) * rx, cy + (x1t + z1t - 1f) * ry,
                        cx + (x1t - z1t) * rx, cy + (x1t + z1t - 1f) * ry - 0.52f * vh,
                        tu + ts * (4f * p), tv + ts * (8f * p), tu + ts * (12f * p), tv + ts * 0.999f, 0xFFFFFFFF);
            }
        } else if (id == Block.SCULK_SHRIEKER) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2], innerT = Block.texSculkShriekerInner;
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 0f, 0f, 0f, 1f, 8 * p, 1f,
                    innerT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    0f, 0f, 1f, 1f, 0f, 0.5f, 1f, 1f, 0f, 0.5f, 1f, 1f);
            float su = Textures.u(sideT), sv = Textures.v(sideT), ts = Textures.TS;
            float p0 = p, p1 = 15 * p, y0s = 8 * p, y1s = 15 * p;
            // Back inner bone walls inside the hollow shrieker crown
            poly4(cx + (p0 - p0) * rx, cy + (p0 + p0 - 1f) * ry - (y1s - 0.5f) * vh,
                    cx + (p0 - p0) * rx, cy + (p0 + p0 - 1f) * ry - (y0s - 0.5f) * vh,
                    cx + (p1 - p0) * rx, cy + (p1 + p0 - 1f) * ry - (y0s - 0.5f) * vh,
                    cx + (p1 - p0) * rx, cy + (p1 + p0 - 1f) * ry - (y1s - 0.5f) * vh,
                    su + ts * p0, sv + ts * p0, su + ts * p1, sv + ts * (8 * p), Textures.shade(0xFFFFFFFF, 0.78f));
            poly4(cx + (p0 - p0) * rx, cy + (p0 + p0 - 1f) * ry - (y1s - 0.5f) * vh,
                    cx + (p0 - p0) * rx, cy + (p0 + p0 - 1f) * ry - (y0s - 0.5f) * vh,
                    cx + (p0 - p1) * rx, cy + (p0 + p1 - 1f) * ry - (y0s - 0.5f) * vh,
                    cx + (p0 - p1) * rx, cy + (p0 + p1 - 1f) * ry - (y1s - 0.5f) * vh,
                    su + ts * p0, sv + ts * p0, su + ts * p1, sv + ts * (8 * p), Textures.shade(0xFFFFFFFF, 0.62f));
            drawIsoBoxUV(cx, cy, rx, ry, vh, p0, y0s, p0, p1, y1s, p1,
                    topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    p0, p0, p1, p1, p0, p0, p1, 8 * p, p0, p0, p1, 8 * p);
        } else if (id == Block.AZALEA || id == Block.FLOWERING_AZALEA) {
            int stem = Block.tex[id][0];
            drawIsoBox(cx, cy, rx, ry, vh, 0.14f, 0, 0.49f, 0.86f, 1, 0.51f, stem, stem, stem, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0, 0, 0, 1, 1, 1, Block.tex[id][1], Block.tex[id][2], Block.tex[id][5], 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
        } else if (Block.isAnvil(id)) {
            int sideT = Block.tex[id][2], topT = Block.tex[id][1];
            float p = 1f / 16f;
            drawIsoBoxUV(cx, cy, rx, ry, vh, 2 * p, 0f, 2 * p, 14 * p, 4 * p, 14 * p,
                    sideT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    2 * p, 2 * p, 14 * p, 14 * p, 2 * p, 12 * p, 14 * p, 1f, 2 * p, 12 * p, 14 * p, 1f);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 4 * p, 4 * p, 3 * p, 12 * p, 5 * p, 13 * p,
                    sideT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    4 * p, 3 * p, 12 * p, 13 * p, 4 * p, 11 * p, 12 * p, 12 * p, 3 * p, 11 * p, 13 * p, 12 * p);
            drawIsoBoxUV(cx, cy, rx, ry, vh, 6 * p, 5 * p, 4 * p, 10 * p, 10 * p, 12 * p,
                    sideT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    6 * p, 4 * p, 10 * p, 12 * p, 6 * p, 6 * p, 10 * p, 11 * p, 4 * p, 6 * p, 12 * p, 11 * p);
            // Crop anvil top strictly to 3..13/16 (eliminating transparent alpha margins that showed white stripes!)
            drawIsoBoxUV(cx, cy, rx, ry, vh, 3 * p, 10 * p, 0f, 13 * p, 1f, 1f,
                    topT, sideT, sideT, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                    3 * p, 0f, 13 * p, 1f, 3 * p, 0f, 13 * p, 6 * p, 0f, 0f, 1f, 6 * p);
        } else if (id == Block.DRAGON_EGG) {
            int t = Block.tex[id][2];
            drawIsoBox(cx, cy, rx, ry, vh, 0.10f, 0f, 0.10f, 0.90f, 0.50f, 0.90f, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0.18f, 0.50f, 0.18f, 0.82f, 0.78f, 0.82f, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
            drawIsoBox(cx, cy, rx, ry, vh, 0.28f, 0.78f, 0.28f, 0.72f, 0.96f, 0.72f, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
        } else if (id == Block.SNOW_LAYER) {
            int t = Block.tex[id][1];
            drawIsoBox(cx, cy, rx, ry, vh, 0f, 0.10f, 0f, 1f, 0.26f, 1f, t, t, t, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
        } else if (Item.isBlock(id) && Block.cubeIcon(id)) {
            boolean cactus = (id == Block.CACTUS);
            boolean dirtPath = (id == Block.DIRT_PATH);
            boolean endFrame = (id == Block.END_PORTAL_FRAME);
            float brx = size * (cactus ? 0.38f : 0.43f), bry = size * (cactus ? 0.19f : 0.215f), bvh = size * 0.49f;
            float topDrop = dirtPath ? (bvh / 16f) : (endFrame ? (3f * bvh / 16f) : 0f);
            float yTop = cy - bry - bvh * 0.5f + topDrop;
            float yMid = cy - bvh * 0.5f + topDrop;
            float yCen = cy + bry - bvh * 0.5f + topDrop;
            float yBotSide = cy + bvh * 0.5f;
            float yBot = cy + bry + bvh * 0.5f;

            int topTex = Block.tex[id][1];
            int leftTex = Block.facing[id] ? Block.frontTex[id] : Block.tex[id][2];
            int rightTex = Block.tex[id][5];
            int topCol = 0xFFFFFFFF;
            if (Block.tint[id] == Block.TINT_GRASS) topCol = 0xFF000000 | Textures.GRASS;
            else if (Block.tint[id] == Block.TINT_FOLIAGE) topCol = 0xFF000000 | Textures.FOLIAGE;
            else if (Block.tint[id] == Block.TINT_BIRCH) topCol = 0xFF000000 | Textures.BIRCH;
            else if (Block.tint[id] == Block.TINT_SPRUCE) topCol = 0xFF000000 | Textures.SPRUCE;
            int sideTint = (Block.tint[id] == Block.TINT_FOLIAGE) ? (0xFF000000 | Textures.FOLIAGE)
                    : (Block.tint[id] == Block.TINT_BIRCH ? (0xFF000000 | Textures.BIRCH)
                    : (Block.tint[id] == Block.TINT_SPRUCE ? (0xFF000000 | Textures.SPRUCE) : 0xFFFFFFFF));

            // Cactus has 1px transparent margins; Dirt Path 1px; End Portal Frame 3px transparent top rows!
            float pad = cactus ? (Textures.TS / 16f) : 0f;
            float sideV0 = dirtPath ? (Textures.TS / 16f) : (endFrame ? (3f * Textures.TS / 16f) : 0f);
            float tu = Textures.u(topTex), tv = Textures.v(topTex);
            poly4(cx, yTop, cx - brx, yMid, cx, yCen, cx + brx, yMid,
                    tu + pad, tv + pad, tu + Textures.TS - pad, tv + Textures.TS - pad, topCol);
            float lu = Textures.u(leftTex), lv = Textures.v(leftTex);
            poly4(cx - brx, yMid, cx - brx, yBotSide, cx, yBot, cx, yCen,
                    lu + pad, lv + sideV0, lu + Textures.TS - pad, lv + Textures.TS, Textures.shade(sideTint, 0.82f));
            float ru = Textures.u(rightTex), rv = Textures.v(rightTex);
            poly4(cx, yCen, cx, yBot, cx + brx, yBotSide, cx + brx, yMid,
                    ru + pad, rv + sideV0, ru + Textures.TS - pad, rv + Textures.TS, Textures.shade(sideTint, 0.64f));
        } else {
            int col = 0xFFFFFFFF;
            if (Item.isBlock(id)) {
                if (Block.tint[id] == Block.TINT_GRASS) col = 0xFF000000 | Textures.GRASS;
                else if (Block.tint[id] == Block.TINT_FOLIAGE) col = 0xFF000000 | Textures.FOLIAGE;
                else if (Block.tint[id] == Block.TINT_BIRCH) col = 0xFF000000 | Textures.BIRCH;
                else if (Block.tint[id] == Block.TINT_SPRUCE) col = 0xFF000000 | Textures.SPRUCE;
            }
            float oy = (id == Block.TORCH || id == Block.SOUL_TORCH || id == Block.REDSTONE_TORCH) ? -2.0f : 0f;
            int drawIcon = (id == Item.ELYTRA && st.damage >= Item.maxDamage[Item.ELYTRA] - 1 && brokenElytraTex > 0)
                    ? brokenElytraTex
                    : (((id == Item.BOW || id == Item.CROSSBOW || id == Item.FISHING_ROD) && curPlayer != null)
                        ? curPlayer.dynamicItemIcon(st, st == curPlayer.held(), st == curPlayer.offhand[0])
                        : Item.icon[id]);
            tile(drawIcon, x, y + oy, size, size, col);
            if (id == Item.ENCHANTED_GOLDEN_APPLE || id == Item.ENCHANTED_BOOK || id == Item.DEBUG_STICK
                    || id == Item.NETHER_STAR || id == Item.WRITTEN_BOOK || st.hasEnchants()) {
                flushQuads();
                double tm = glfwGetTime();
                int ga = (int) (78 + 38 * Math.sin(tm * 4.5));
                tile(drawIcon, x, y + oy, size, size, (ga << 24) | 0xA848FF);
                int ga2 = (int) (55 + 45 * Math.sin(tm * 6.5));
                tile(drawIcon, x, y + oy, size, size, (ga2 << 24) | 0xE680FF);
                flushQuads(Textures.glId, GL_SRC_ALPHA, GL_ONE);
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            }
        }

        if (Item.maxDamage[id] > 0 && st.damage > 0) {
            float frac = Math.max(0f, 1f - st.damage / (float) Item.maxDamage[id]);
            int barCol = frac > 0.5f ? 0xFF30E030 : (frac > 0.25f ? 0xFFE8C820 : 0xFFE03020);
            rect(x + 2, y + size - 3, size - 4, 2, 0xFF000000);
            rect(x + 2, y + size - 3, (size - 4) * frac, 1, barCol);
        }

        if (curPlayer != null) {
            float cdFrac = 0f;
            if (id == Item.WIND_CHARGE && curPlayer.windChargeCooldown > 0) cdFrac = curPlayer.windChargeCooldown / 10f;
            else if (id == Item.ENDER_PEARL && curPlayer.enderPearlCooldown > 0) cdFrac = curPlayer.enderPearlCooldown / 20f;
            else if (id == Item.CHORUS_FRUIT && curPlayer.chorusFruitCooldown > 0) cdFrac = curPlayer.chorusFruitCooldown / 20f;
            else if (id == Item.SHIELD && curPlayer.shieldDisableTicks > 0) cdFrac = curPlayer.shieldDisableTicks / 100f;
            if (cdFrac > 0.005f) {
                float ch = size * Math.min(1f, cdFrac);
                rect(x, y + size - ch, size, ch, 0x80FFFFFF);
            }
        }

        if (st.count > 1) {
            String cs = String.valueOf(st.count);
            Font.draw(cs, x + size - Font.width(cs, 1f) + 1, y + size - 7, 1f, 0xFFFFFFFF, true);
        }
    }

    // ---------------------------------------------------------------- Title, Worlds, Create, Pause, Options
    private void loadingLandscape(boolean red) {
        rect(0, 0, gw, gh, red ? 0xFFCC1F30 : 0xFF112534);
        float tile = Math.max(3, Math.round(gh / 52f));
        double t = glfwGetTime();
        int haze = red ? 0x22FFB69C : 0x30498297;
        for (int i = 0; i < 7; i++) {
            float x = (float) ((i * 193 + t * (i % 3 + 1)) % (gw + 22 * tile)) - 20 * tile;
            float y = (3 + (i * 7) % 18) * tile;
            rect(x, y, tile * 10, tile, haze);
            rect(x + 2 * tile, y - tile, tile * 5, tile, haze);
        }
        for (int layer = 0; layer < 3; layer++) {
            int color = red ? (layer == 0 ? 0xFFB91C2F : layer == 1 ? 0xFF9B1C30 : 0xFF761A2C)
                    : (layer == 0 ? 0xFF1E4250 : layer == 1 ? 0xFF163440 : 0xFF0A1924);
            for (int k = 0; k * tile < gw; k++) {
                double edge = Math.abs(k * tile / gw - 0.5) * 2;
                double ridge = Math.sin(k * 0.13 + layer * 4) * 2 + Math.cos(k * 0.32 - layer) * 1.4;
                int h = (int) Math.round(11 - 4 * layer + edge * edge * (17 - 4 * layer) + ridge);
                rect(k * tile, gh - h * tile, tile + 0.1f, h * tile, color);
                if (layer == 1 && edge > 0.64 && k % 9 == 2) {
                    float top = gh - (h + 6) * tile;
                    rect(k * tile, top, tile, 8 * tile, color);
                    rect((k - 1) * tile, top + tile, 3 * tile, 2 * tile, color);
                    rect((k - 2) * tile, top + 3 * tile, 5 * tile, 2 * tile, color);
                }
            }
        }
    }

    public void renderStartupSplash(Game game) {
        loadingLandscape(true);
        float cx = Math.round(gw / 2), cy = Math.round(gh * 0.405f);
        float scale = Math.min(5f, Math.min(gw * 0.62f / Font.width("JAVACRAFT", 1f), gh / 58f));
        float unit = Math.max(3f, Math.round(gh / 42f));
        for (int i = 0; i < 3; i++)
            rect(cx + (i - 1) * (unit + 1) - unit / 2, cy - 14 - (i + 1) * unit, unit, (i + 1) * unit, 0xFFFFF1D9);
        Font.drawCentered("JAVACRAFT", cx, cy + 3, scale, 0xFF861D2F, false);
        Font.drawCentered("JAVACRAFT", cx, cy, scale, 0xFFFFF5E5, false);
        float barW = Math.round(Math.min(290, gw * 0.52f));
        float x = Math.round(cx - barW / 2), y = Math.round(gh * 0.68f);
        float progress = Math.max(0, Math.min(1, game.splashProgress));
        rect(x, y, barW, 4, 0xFF8A1424);
        rect(x, y, Math.round(barW * progress), 4, 0xFFFFF1D9);
        String percent = Math.round(progress * 100) + "%";
        Font.draw(game.splashStatusText, x, y + 11, 1, 0xFFFFE6DF, false);
        Font.draw(percent, x + barW - Font.width(percent, 1), y + 11, 1, 0xFFFFFFFF, false);
    }

    public void renderTitle(Game game, boolean clicked) {
        rect(0, 0, gw, gh, 0x18000000);
        rect(0, gh - 22, gw, 22, 0x44000000);

        float ty = Math.max(22, gh * 0.13f);
        float logoScale = Math.min(4f, (gw - 116f) / Font.width("JAVACRAFT", 1f));
        float logoX = Math.max(gw * 0.5f, 110f + Font.width("JAVACRAFT", logoScale) * 0.5f);
        if (Settings.monochromeLogo) {
            Font.drawCentered("JAVACRAFT", logoX + 1, ty + 1, logoScale, 0xFF000000, false);
            Font.drawCentered("JAVACRAFT", logoX, ty, logoScale, 0xFFFFFFFF, false);
        } else {
            for (int d = 4; d >= 1; d--) {
                Font.drawCentered("JAVACRAFT", logoX + d * 0.8f, ty + d * 1.4f, logoScale, 0xFF1A1A1A + d * 0x090909, false);
            }
            Font.drawCentered("JAVACRAFT", logoX - 1, ty, logoScale, 0xFF3A3A3A, false);
            Font.drawCentered("JAVACRAFT", logoX, ty - 1, logoScale, 0xFF3A3A3A, false);
            Font.drawCentered("JAVACRAFT", logoX, ty, logoScale, 0xFF9E9E9E, false);
        }

        float t = (float) glfwGetTime();
        float pulse = 1.0f + (float) Math.abs(Math.sin(t * 4.5)) * 0.14f;
        float logoHalfW = Font.width("JAVACRAFT", logoScale) * 0.5f;
        Font.drawRotatedCentered(splash, Math.min(logoX + logoHalfW - 14, gw - 6 - Font.width(splash, pulse) / 2), ty + 34, pulse, (float) Math.toRadians(-20), 0xFFFFFF00, true);

        float bw = 200, bh = 20, bx = (gw - bw) * 0.5f, by = Math.max(ty + 54, gh * 0.43f);
        Accounts.Account acc = Accounts.current();
        float nx = 8, ny = 15, nw = Math.min(122f, Math.max(92f, logoX - logoHalfW - 17f)), nh = 16;
        if (acc != null) {
            Font.draw("Аккаунт: " + acc.username, nx, ny - 8, 1f, 0xFF55FF88, true);
            Font.draw("Код: " + acc.friendCode, nx, ny + 2, 0.85f, 0xFFCCCCCC, true);
        } else {
            boolean overNick = mx >= nx && mx <= nx + nw && my >= ny && my <= ny + nh;
            if (clicked) {
                if (overNick) { editingNick = true; Audio.click(); }
                else if (editingNick) { editingNick = false; Settings.playerName = Settings.safePlayerName(); Settings.save(); }
            }
            Font.draw("Ник (Гость):", nx, ny - 9, 0.9f, 0xFFE0E0E0, true);
            rect(nx - 1, ny - 1, nw + 2, nh + 2, editingNick ? 0xFFFFFFFF : (overNick ? 0xFFD0D0D0 : 0xFFA0A0A0));
            rect(nx, ny, nw, nh, 0xCC000000);
            String nickDisp = (Settings.playerName != null ? Settings.playerName : "") + (editingNick && (((int) (glfwGetTime() * 2)) & 1) == 0 ? "_" : "");
            Font.draw(nickDisp, nx + 4, ny + 4, Math.min(1f, (nw - 8f) / Math.max(1f, Font.width(nickDisp, 1f))), 0xFFFFFFFF, true);
        }
        float accBtnY = acc != null ? (ny + 14) : (ny + nh + 4);
        float halfNw = Math.max(44f, (nw - 2f) * 0.5f);
        if (mcButton("Аккаунт", nx, accBtnY, halfNw, 18, clicked)) {
            menus.prepareAccountScreen();
            game.screen = SCR_ACCOUNT;
        }
        if (mcButton("Друзья", nx + halfNw + 2f, accBtnY, halfNw, 18, clicked)) {
            menus.prepareFriendsScreen(game);
            game.screen = SCR_FRIENDS;
        }
        if (titleNotice != null && !titleNotice.isEmpty()) {
            Font.drawCentered(titleNotice, gw * 0.5f, by - 14, 1f, 0xFFFF8855, true);
        }

        if (mcButton(Lang.t("singleplayer"), bx, by, bw, bh, clicked)) {
            worldList = World.listWorlds(showSharedWorlds);
            selectedWorldIdx = 0;
            worldListScroll = worldScrollTarget = 0f;
            game.screen = SCR_WORLDS;
        }
        if (mcButton(Lang.t("multiplayer"), bx, by + 24, bw, bh, clicked)) {
            game.net.startLanListener();
            game.screen = SCR_MULTIPLAYER;
        }
        if (mcButton(Lang.t("realms"), bx, by + 48, bw, bh, clicked)) {
            game.screen = SCR_REALMS;
        }
        if (mcButton("Обучение", bx, by + 72, bw, bh, clicked)) guide.open(game);
        if (drawIconButton(tIconLang, "Aa", bx - 24, by + 96, 20, clicked)) {
            optionsReturnScreen = SCR_TITLE;
            langReturnScreen = SCR_TITLE;
            game.screen = SCR_LANG;
        }
        if (mx >= bx - 24 && mx <= bx - 4 && my >= by + 96 && my <= by + 116) {
            setTooltip(Lang.t("select_language"));
        }
        if (mcButton(Lang.t("options"), bx, by + 96, 98, bh, clicked)) {
            optionsReturnScreen = SCR_TITLE;
            game.screen = SCR_OPTIONS;
        }
        if (mcButton(Lang.t("quit"), bx + 102, by + 96, 98, bh, clicked)) game.quit = true;
        if (drawIconButton(tIconAccess, "A", bx + bw + 4, by + 96, 20, clicked)) {
            optionsReturnScreen = SCR_TITLE;
            accessReturnScreen = SCR_TITLE;
            game.screen = SCR_ACCESSIBILITY;
        }
        if (mx >= bx + bw + 4 && mx <= bx + bw + 24 && my >= by + 96 && my <= by + 116) {
            setTooltip(Lang.t("accessibility").replace("...", ""));
        }

        Font.draw("JavaCraft 1.21.1", 4, gh - 11, 1f, 0xFFFFFFFF, true);
        String right = Lang.t("credits_attr");
        float rw = Font.width(right, 1f), rx = gw - rw - 4, ry = gh - 11;
        boolean rHov = mx >= rx && mx <= rx + rw && my >= ry - 2 && my <= gh;
        Font.draw(right, rx, ry, 1f, rHov ? 0xFFFFFF88 : 0xFFFFFFFF, true);
        if (rHov && clicked) {
            Audio.click();
            creditsReturnScreen = SCR_TITLE;
            menus.initCredits();
            game.screen = SCR_CREDITS;
        }
    }

    public String titleNotice = "";

    public void renderWorlds(Game game, boolean clicked) {
        dirtBackground();
        Accounts.Account acc = Accounts.current();
        String hdr = acc != null ? (Lang.t("select_world") + " (" + acc.username + ")") : Lang.t("select_world");
        Font.drawCentered(hdr, gw * 0.5f, 12, 1f, 0xFFFFFFFF, true);
        if (acc != null) {
            if (mcButton(showSharedWorlds ? "Все миры" : "Миры акк.", gw - 74, 6, 68, 18, clicked)) {
                showSharedWorlds = !showSharedWorlds;
                worldList = World.listWorlds(showSharedWorlds);
                selectedWorldIdx = 0;
                worldListScroll = worldScrollTarget = 0f;
            }
        }

        float lx = gw * 0.5f - 140, ly = 32, lw = 280, lh = gh - 90;
        rect(0, ly - 1, gw, lh + 2, 0x88000000);
        rect(0, ly - 2, gw, 2, 0xFF000000);
        rect(0, ly + lh, gw, 2, 0xFF000000);

        if (worldList.isEmpty()) {
            Font.drawCentered("Нет сохранённых миров. Создайте новый!", gw * 0.5f, ly + lh * 0.45f, 1f, 0xFFAAAAAA, true);
        } else {
            float rowH = 32f, rowStep = 35f;
            float totalH = 8f + worldList.size() * rowStep;
            float maxScroll = Math.max(0f, totalH - lh);
            if (!Input.buttons[GLFW_MOUSE_BUTTON_LEFT]) draggingWorldScroll = false;
            if (Input.scroll != 0 && maxScroll > 0f) worldScrollTarget -= (float) Input.scroll * 28f;
            float sbx = lx + lw + 6f, sbw = 6f, sby = ly + 4f, sbh = Math.max(20f, lh - 8f);
            float thumbH = (totalH > 0f) ? Math.max(18f, sbh * (lh / totalH)) : sbh;
            if (maxScroll > 0f && mx >= sbx - 3f && mx <= sbx + sbw + 3f && my >= sby && my <= sby + sbh && clicked) {
                draggingWorldScroll = true;
            }
            if (draggingWorldScroll && maxScroll > 0f && sbh > thumbH) {
                float frac = Math.max(0f, Math.min(1f, (my - sby - thumbH * 0.5f) / (sbh - thumbH)));
                worldScrollTarget = frac * maxScroll;
            }
            worldScrollTarget = Math.max(0f, Math.min(maxScroll, worldScrollTarget));
            if (draggingWorldScroll || motionScale == 0 || Math.abs(worldScrollTarget - worldListScroll) < .1f)
                worldListScroll = worldScrollTarget;
            else worldListScroll += (worldScrollTarget - worldListScroll) * (1f - (float)Math.exp(-22 * frameSeconds));
            worldListScroll = Math.min(maxScroll, worldListScroll);

            beginScissor(ly, ly + lh);
            for (int i = 0; i < worldList.size(); i++) {
                float ry = ly + 4f + i * rowStep - worldListScroll;
                if (ry + rowH < ly || ry > ly + lh) continue;
                World.WorldInfo wi = worldList.get(i);
                boolean sel = i == selectedWorldIdx;
                boolean hov = my >= ly && my <= ly + lh && mx >= lx && mx <= lx + lw && my >= ry && my <= ry + rowH;
                if (sel) { rect(lx - 1, ry - 1, lw + 2, rowH + 2, 0xFF808080); rect(lx, ry, lw, rowH, 0xFF000000); }
                else if (hov) rect(lx, ry, lw, rowH, 0x33FFFFFF);
                drawItem(new Item.Stack(Block.GRASS, 1), lx + 6, ry + 6, 20);
                Font.draw(wi.name + (wi.shared ? " [Общий]" : ""), lx + 32, ry + 5, 1f, 0xFFFFFFFF, true);
                String[] gmNames = {"Выживание", "Творческий", "Приключение", "Наблюдатель"};
                String gmLabel = wi.hardcore ? "Хардкор!" : gmNames[Math.max(0, Math.min(3, wi.gameMode))];
                Font.draw(gmLabel + " • Сид: " + wi.seed, lx + 32, ry + 17, 1f, wi.hardcore ? 0xFFFF5555 : 0xFF808080, true);
                if (hov && clicked) {
                    if (sel) game.loadWorld(wi.dir);
                    else { selectedWorldIdx = i; Audio.click(); }
                }
            }
            endScissor();

            if (maxScroll > 0f) {
                rect(sbx, sby, sbw, sbh, 0xFF000000);
                float thumbY = sby + (sbh - thumbH) * (worldListScroll / maxScroll);
                rect(sbx, thumbY, sbw, thumbH, 0xFF808080);
                rect(sbx, thumbY, sbw - 1f, thumbH - 1f, 0xFFC0C0C0);
            }
        }

        float by = gh - 50;
        boolean hasSel = !worldList.isEmpty() && selectedWorldIdx < worldList.size();
        if (mcButton(Lang.t("play_selected"), gw * 0.5f - 154, by, 150, 20, clicked, hasSel)) game.loadWorld(worldList.get(selectedWorldIdx).dir);
        if (mcButton(Lang.t("create_world"), gw * 0.5f + 4, by, 150, 20, clicked)) {
            menus.resetCreateWorld(worldList.size() + 1);
            game.screen = SCR_CREATE;
        }
        if (mcButton(Lang.t("delete"), gw * 0.5f - 154, by + 24, 150, 20, clicked, hasSel)) {
            World.deleteDir(worldList.get(selectedWorldIdx).dir);
            worldList = World.listWorlds(showSharedWorlds);
            selectedWorldIdx = Math.max(0, Math.min(selectedWorldIdx, worldList.size() - 1));
            float maxScrAfter = Math.max(0f, (8f + worldList.size() * 35f) - lh);
            worldListScroll = Math.max(0f, Math.min(maxScrAfter, worldListScroll));
        }
        if (mcButton(Lang.t("cancel"), gw * 0.5f + 4, by + 24, 150, 20, clicked)) game.screen = SCR_TITLE;
    }

    public void renderWorldLoading(Game game) {
        loadingLandscape(false);
        float cx = Math.round(gw / 2);
        float cell = Math.max(3, Math.min(14, Math.round(gh / 30)));
        int side = game.loadingRadius * 2 + 1;
        float size = 9 * (cell + 1) - 1, step = (size + 1) / side;
        cell = Math.max(1, step - 1);
        float left = Math.round(cx - size / 2), top = Math.round((gh - size) / 2) - 2;
        String name = game.world == null ? "JavaCraft" : game.world.name;
        float nameScale = Math.min(1.5f, (gw - 32) / Math.max(1, Font.width(name, 1)));
        Font.drawCentered(name, cx, top - 35, nameScale, 0xFFFFF3DC, true);
        rect(left - 4, top - 4, size + 8, size + 8, 0xFF537685);
        rect(left - 3, top - 3, size + 6, size + 6, 0xFF091822);
        for (int i = 0; i < game.loadingStages.length; i++) {
            int stage = game.loadingStages[i];
            int color = switch (stage) {
                case 1 -> 0xFF477989;
                case 2 -> 0xFF4DAA9D;
                case 3 -> 0xFFB1E7B5;
                default -> 0xFF203746;
            };
            float x = left + (i % side) * step, y = top + (i / side) * step;
            rect(x, y, cell, cell, color);
            if (stage != 0) rect(x, y, cell, 1, 0x44FFFFFF);
            if (i == game.loadingStages.length / 2) rect(x, y, cell, cell, 0xFFFFD072);
        }
        float y = top + size + 14;
        Font.drawCentered(game.loadingPercent + "%", cx, y, 1.5f, 0xFFFFFFFF, true);
        Font.drawCentered(game.loadingPhaseText, cx, y + 19, 1, 0xFFEAF6F8, true);
        Font.drawCentered((game.loadingGenIdx < game.loadingTotal ? "Чанки  " + game.loadingGenIdx : "Отрисовка  " + game.loadingMeshIdx) + " / " + game.loadingTotal, cx, y + 33, 1, 0xFF9FC6D1, true);
    }

    public void renderCreateWorld(Game game, boolean clicked) {
        menus.renderCreateWorld(game, clicked);
    }

    void drawField(float x, float y, float w, float h, String val, boolean active, boolean clicked, int idx) {
        if (mx >= x && mx <= x + w && my >= y && my <= y + h && clicked) activeField = idx;
        rect(x - 1, y - 1, w + 2, h + 2, active ? 0xFFFFFFFF : 0xFFA0A0A0);
        rect(x, y, w, h, 0xFF000000);
        Font.draw(val + (active && (((int) (glfwGetTime() * 2)) & 1) == 0 ? "_" : ""), x + 5, y + 6, 1f, 0xFFE0E0E0, true);
    }

    public void handleCreateWorldInput(Input.Ev ev) {
        if (ev.type == 1) {
            char c = (char) ev.code;
            if (c >= 32) {
                if (activeField == 0 && newWorldName.length() < 24) newWorldName += c;
                else if (activeField == 1 && newWorldSeed.length() < 20) newWorldSeed += c;
            }
        } else if (ev.type == 0) {
            if (ev.code == GLFW_KEY_BACKSPACE) {
                if (activeField == 0 && !newWorldName.isEmpty()) newWorldName = newWorldName.substring(0, newWorldName.length() - 1);
                else if (activeField == 1 && !newWorldSeed.isEmpty()) newWorldSeed = newWorldSeed.substring(0, newWorldSeed.length() - 1);
            } else if (ev.code == GLFW_KEY_TAB) activeField = 1 - activeField;
        }
    }

    public void renderPause(Game game, boolean clicked) {
        rect(0, 0, gw, gh, 0x90000000);
        Font.drawCentered(Lang.t("game_menu"), gw * 0.5f, gh * 0.16f, 1f, 0xFFFFFFFF, true);
        if (game.net.isHost()) {
            String rc = game.net.getActiveRoomCode();
            String netInfo = "Сеть: :" + game.net.getHostPort() + (!rc.isEmpty() ? (" | Код: " + rc) : "") + " | Игроков: " + game.net.playerCount();
            Font.drawCentered(netInfo, gw * 0.5f, gh * 0.21f, 1f, 0xFF55FFAA, true);
        } else if (game.net.isClient()) {
            Font.drawCentered("Сетевая игра | Игроков: " + game.net.playerCount(), gw * 0.5f, gh * 0.21f, 1f, 0xFF55FFAA, true);
        }
        float bw = 204, bh = 20, bx = (gw - bw) * 0.5f, by = gh * 0.28f;
        if (mcButton(Lang.t("back_to_game"), bx, by, bw, bh, clicked)) game.resumeGame();
        String advLabel = Lang.t("advancements");
        if (Settings.keyAdvancements != GLFW_KEY_UNKNOWN)
            advLabel += " [" + Settings.keyName(Settings.keyAdvancements) + "]";
        if (mcButton(advLabel, bx, by + 26, 98, bh, clicked)) { advReturnScreen = SCR_PAUSE; game.screen = SCR_ADVANCEMENTS; }
        if (mcButton(Lang.t("statistics"), bx + 106, by + 26, 98, bh, clicked)) game.screen = SCR_STATS;
        if (mcButton(Lang.t("options"), bx, by + 50, 98, bh, clicked)) { optionsReturnScreen = SCR_PAUSE; game.screen = SCR_OPTIONS; }
        boolean lanOpen = (game.world != null && game.world.lanOpen) || game.net.isHost();
        boolean isClient = game.net.isClient();
        String lanLbl = game.net.isHost() ? "Сеть: :" + game.net.getHostPort() : Lang.t("open_to_lan");
        if (mcButton(lanLbl, bx + 106, by + 50, 98, bh, clicked, !lanOpen && !isClient)) {
            game.screen = SCR_LAN;
        }
        String quitLbl = isClient ? "Отключиться" : Lang.t("save_quit");
        if (mcButton(quitLbl, bx, by + 78, bw, bh, clicked)) game.returnToTitle();
    }

    void optionsBackdrop() {
        if (optionsReturnScreen == SCR_TITLE) dirtBackground();
        else rect(0, 0, gw, gh, 0xA8000000);
    }

    public void renderOptions(Game game, boolean clicked) { menus.renderOptions(game, clicked); }

    /** 12-Language Selector Screen! */
    public void renderLanguage(Game game, boolean clicked) {
        optionsBackdrop();
        Font.drawCentered(Lang.t("select_language") + " (" + Lang.NAMES.length + ")", gw * 0.5f, 14, 1f, 0xFFFFFFFF, true);
        float col1 = gw * 0.5f - 155, col2 = gw * 0.5f + 5, w = 150, h = 20, y0 = 36;
        for (int i = 0; i < Lang.NAMES.length; i++) {
            float bx = (i % 2 == 0) ? col1 : col2;
            float by = y0 + (i / 2) * 23;
            boolean sel = (Settings.language == i);
            String lbl = (sel ? "> " : "") + Lang.NAMES[i] + (sel ? " <" : "");
            if (sel) rect(bx - 1, by - 1, w + 2, h + 2, 0xFFFFFF80);
            if (mcButton(lbl, bx, by, w, h, clicked)) {
                Settings.language = i;
                Settings.save();
            }
        }
        if (mcButton(Lang.t("done"), gw * 0.5f - 100, gh - 28, 200, 20, clicked)) {
            Settings.save();
            game.screen = langReturnScreen;
        }
    }

    public void renderVideoOptions(Game game, boolean clicked) { menus.renderVideoOptions(game, clicked); }

    public void renderAudioOptions(Game game, boolean clicked) { menus.renderAudioOptions(game, clicked); }

    public void renderControlsOptions(Game game, boolean clicked) { menus.renderControlsHub(game, clicked); }

    String pct(float v) { return v <= 0.005f ? "ВЫКЛ" : Math.round(v * 100) + "%"; }

    public void renderDeath(Game game, boolean clicked) {
        boolean hc = game.world != null && game.world.hardcore;
        rect(0, 0, gw, gh, 0x99601010);
        Font.drawCentered(hc ? "Игра окончена!" : Lang.t("you_died"), gw * 0.5f, gh * 0.25f, 2.0f, 0xFFFFFFFF, true);
        if (game.player.lastDeathMessage != null && !game.player.lastDeathMessage.isEmpty()) {
            Font.drawCentered(game.player.lastDeathMessage, gw * 0.5f, gh * 0.25f + 24, 1f, 0xFFFFFFFF, true);
        }
        Font.drawCentered("Счёт: " + game.player.xpLevel, gw * 0.5f, gh * 0.25f + 38, 1f, 0xFFFFFF55, true);
        float bw = 200, bx = (gw - bw) * 0.5f;
        if (hc) {
            if (mcButton("Наблюдать за миром", bx, gh * 0.48f, bw, 20, clicked)) {
                game.world.gameMode = 3;
                game.player.health = 20f;
                game.player.invulnTimer = 40;
                game.resumeGame();
            }
        } else {
            if (mcButton(Lang.t("respawn"), bx, gh * 0.48f, bw, 20, clicked)) {
                game.player.respawn(game.world, game.entities);
                Audio.setDimension(game.world.dimension);
                if (game.player.pendingBedWarning != null) {
                    addChat(game.player.pendingBedWarning, 0xFFFF5555);
                    game.player.pendingBedWarning = null;
                }
                game.resumeGame();
            }
        }
        if (mcButton(Lang.t("title_screen"), bx, gh * 0.48f + 26, bw, 20, clicked)) game.returnToTitle();
    }

    // ---------------------------------------------------------------- Official-Texture Minecraft HUD
    private java.lang.ref.WeakReference<World> hudWorld = new java.lang.ref.WeakReference<>(null);
    private final int[] hudIds = new int[9], hudCounts = new int[9];
    private final double[] pickupAt = new double[9];

    private void drawHotbarItems(World world, Player p, float hx, float hy) {
        double now = glfwGetTime();
        for (int i = 0; i < 9; i++) {
            Item.Stack st = p.inv[i];
            int id = Item.empty(st) ? 0 : st.id;
            int count = id == 0 ? 0 : st.count;
            if (world != hudWorld.get() || id == 0) pickupAt[i] = -1;
            else if (hudIds[i] != id || count > hudCounts[i]) pickupAt[i] = now;
            hudIds[i] = id;
            hudCounts[i] = count;
            float t = (float) Math.min(1, (now - pickupAt[i]) / 0.22);
            float lift = (float) Math.sin(Math.PI * t) * 2f;
            drawItem(st, hx + 3 + i * 20, hy + 3 - lift, 16);
        }
        if (hudWorld.get() != world) hudWorld = new java.lang.ref.WeakReference<>(world);
    }

    public void renderHUD(Game game) {
        renderHUD(game, false);
    }

    public void renderHUD(Game game, boolean lClick) {
        Player p = game.player;
        World w = game.world;
        curWorld = w;
        curPlayer = p;

        if (p.eyesInWater) rect(0, 0, gw, gh, 0x55184499);
        else if (p.eyesInLava) rect(0, 0, gw, gh, 0x99CC3300);
        if (!ModContent.hide("portal") && !AdaptedMods.hidePortal && p.portalOverlay * Settings.distortionEffects > 0.01f) {
            float po = Math.min(1f, p.portalOverlay * Settings.distortionEffects);
            int pa = (int) (po * 175f);
            int portalTile = Block.tex[Block.NETHER_PORTAL][2];
            tile(portalTile, 0, 0, gw, gh, (pa << 24) | 0xCC66FF);
            rect(0, 0, gw, gh, (((int) (po * 95f)) << 24) | 0x3A085C);
        }
        if (!ModContent.hide("nausea") && p.nauseaOverlay * Settings.distortionEffects > 0.01f) {
            int na = (int) (Math.min(1f, p.nauseaOverlay * Settings.distortionEffects) * (48f + 16f * (float) Math.sin(glfwGetTime() * 5.0)));
            rect(0, 0, gw, gh, (na << 24) | 0x3A6820);
        }
        if (p.darknessTicks > 0) {
            float fade = Math.min(1f, p.darknessTicks / 25f);
            float pulse = 1.0f - Settings.darknessPulsing * (0.45f - 0.42f * (float) Math.sin(glfwGetTime() * 2.5));
            int da = Math.max(0, Math.min(242, (int) (fade * pulse * 242f)));
            rect(0, 0, gw, gh, (da << 24) | 0x05050A);
        }
        if (p.freezeTicks > 0 && tPowderSnowOutline != null && game.renderer.cameraMode == 0 && w.gameMode != 3) {
            int fa = (int) (Math.min(1f, p.freezeTicks / 140f) * 235f);
            if (fa > 2) drawTex(tPowderSnowOutline, 0, 0, gw, gh, 0, 0, tPowderSnowOutline.w, tPowderSnowOutline.h, (fa << 24) | 0xFFFFFF);
        }
        if (!ModContent.hide("spyglass") && p.usingSpyglass && tSpyglassScope != null && game.renderer.cameraMode == 0 && w.gameMode != 3) {
            float sz = Math.min(gw, gh);
            float sx0 = (gw - sz) * 0.5f, sy0 = (gh - sz) * 0.5f;
            if (sx0 > 0) {
                rect(0, 0, sx0, gh, 0xFF000000);
                rect(sx0 + sz, 0, gw - (sx0 + sz), gh, 0xFF000000);
            }
            if (sy0 > 0) {
                rect(0, 0, gw, sy0, 0xFF000000);
                rect(0, sy0 + sz, gw, gh - (sy0 + sz), 0xFF000000);
            }
            drawTex(tSpyglassScope, sx0, sy0, sz, sz, 0, 0, tSpyglassScope.w, tSpyglassScope.h, 0xFFFFFFFF);
        }
        if (p.hurtTimer > 0) rect(0, 0, gw, gh, ((p.hurtTimer * 14) << 24) | 0xCC1010);
        if (p.sleeping) {
            int sa = Math.min(210, p.sleepTimer * 2 + 40);
            rect(0, 0, gw, gh, (sa << 24) | 0x050510);
            Font.drawCentered("Вы спите... [ESC - встать]", gw * 0.5f, gh * 0.5f - 18f, 1.2f, 0xFFFFFFFF, true);
        }

        // Animated 1st-person Fire Overlay at bottom of screen when player is burning!
        if (!ModContent.hide("fire") && p.fireTicks > 0 && p.fireResTicks <= 0 && w.gameMode != 1 && w.gameMode != 3 && game.renderer.cameraMode == 0) {
            int fTex = Block.tex[Block.FIRE][2];
            float fh = gh * 0.44f;
            float sway = (float) Math.sin(glfwGetTime() * 11.0) * 3f;
            tile(fTex, -6 + sway, gh - fh, gw * 0.56f, fh + 8, 0xD8FFFFFF);
            tile(fTex, gw * 0.46f - sway, gh - fh, gw * 0.58f, fh + 8, 0xD8FFFFFF);
        }

        // Official inverted Minecraft Crosshair + Attack Cooldown Indicator (hidden in 3rd-person F5 & Spectator!)
        if (!ModContent.hide("crosshair") && game.screen == SCR_PLAY && game.renderer.cameraMode == 0 && w.gameMode != 3) {
            flushQuads();
            if (tCrosshair != null) {
                float cx = Math.round(gw * 0.5f - 7.5f), cy = Math.round(gh * 0.5f - 7.5f);
                quad(cx, cy, cx + 15, cy + 15, 0, 0, 1, 1, 0xFFFFFFFF);
                flushQuads(tCrosshair.id, GL_ONE_MINUS_DST_COLOR, GL_ONE_MINUS_SRC_COLOR);
            } else {
                float cx = Math.round(gw * 0.5f), cy = Math.round(gh * 0.5f);
                rect(cx - 4, cy, 9, 1, 0xFFFFFFFF);
                rect(cx, cy - 4, 1, 9, 0xFFFFFFFF);
                flushQuads(Textures.glId, GL_ONE_MINUS_DST_COLOR, GL_ONE_MINUS_SRC_COLOR);
            }
            Item.Stack heldHud = p.held();
            if (Settings.attackIndicator == 0 && (Item.empty(heldHud) || !Item.isBlock(heldHud.id))) {
                float atkP = p.getAttackCooldownProgress(game.partialTicks);
                float indX = Math.round(gw * 0.5f - 8f), indY = Math.round(gh * 0.5f + 12f);
                if (atkP < 0.999f) {
                    if (tAtkBg != null) {
                        quad(indX, indY, indX + 16, indY + 4, 0, 0, 1, 1, 0xFFFFFFFF);
                        flushQuads(tAtkBg.id, GL_ONE_MINUS_DST_COLOR, GL_ONE_MINUS_SRC_COLOR);
                    }
                    int pw = Math.max(0, Math.min(16, Math.round(16f * atkP)));
                    if (pw > 0 && tAtkProg != null) {
                        quad(indX, indY, indX + pw, indY + 4, 0, 0, pw / 16f, 1, 0xFFFFFFFF);
                        flushQuads(tAtkProg.id, GL_ONE_MINUS_DST_COLOR, GL_ONE_MINUS_SRC_COLOR);
                    }
                } else if (game.aimMob != null && game.aimMob.health > 0 && tAtkFull != null) {
                    quad(indX, indY, indX + 16, indY + 16, 0, 0, 1, 1, 0xFFFFFFFF);
                    flushQuads(tAtkFull.id, GL_ONE_MINUS_DST_COLOR, GL_ONE_MINUS_SRC_COLOR);
                }
            }
        }

        // Official 182x22 Hotbar + 24x23 Selection Frame + Offhand (Left or Right main hand) + Attack Indicator
        float hbW = 182, hbH = 22, hx = Math.round((gw - hbW) * 0.5f), hy = Math.round(gh - hbH);
        if (w.gameMode != 3) {
            drawTex(tHotbar, hx, hy, hbW, hbH);
            drawTex(tHotbarSel, hx - 1 + hotbarPosition(p.selected) * 20, hy - 1, 24, 23);
            drawHotbarItems(w, p, hx, hy);
            if (!Item.empty(p.offhand[0])) {
                boolean leftMain = (Settings.mainHand == 0);
                float ohx = leftMain ? (hx + hbW) : (hx - 29);
                Textures.Tex ohTex = leftMain ? (tHotbarOffhandRight != null ? tHotbarOffhandRight : tHotbarOffhand) : tHotbarOffhand;
                if (ohTex != null) drawTex(ohTex, ohx, hy - 1, 29, 24);
                else drawSlotBg(ohx + 3, hy + 2);
                drawItem(p.offhand[0], leftMain ? (ohx + 10) : (ohx + 3), hy + 3, 16);
            }
            Item.Stack heldHotbar = p.held();
            if (Settings.attackIndicator == 1 && (Item.empty(heldHotbar) || !Item.isBlock(heldHotbar.id))) {
                float atkP = p.getAttackCooldownProgress(game.partialTicks);
                if (atkP < 0.999f) {
                    float ix = (Settings.mainHand == 0) ? (hx - 22) : (hx + hbW + 4);
                    float iy = hy + 2;
                    if (tHotbarAtkBg != null) drawTex(tHotbarAtkBg, ix, iy, 18, 18);
                    int ph = Math.max(0, Math.min(18, Math.round(18f * atkP)));
                    if (ph > 0 && tHotbarAtkProg != null) {
                        drawTex(tHotbarAtkProg, ix, iy + 18 - ph, 18, ph, 0, 18 - ph, 18, ph, 0xFFFFFFFF);
                    }
                }
            }

            // Selected item tooltip fade above bars
            if (!ModContent.hide("itemname") && p.selectedNameTimer > 0 && !p.selectedNameText.isEmpty()) {
                int a = (int) (Math.min(1f, p.selectedNameTimer) * 255);
                boolean hasBars = (w.gameMode == 0 || w.gameMode == 2);
                Font.drawCentered(p.selectedNameText, gw * 0.5f, hy - (hasBars ? 38 : 18), 1f, (a << 24) | 0xFFFFFF, true);
            }

            // Survival & Adventure bars: Official XP bar, Hearts, Armor, Food, Air bubbles
            if (w.gameMode == 0 || w.gameMode == 2) {
            float xpY = hy - 7;
            drawTex(tXpBg, hx, xpY, 182, 5);
            if (p.xpProgress > 0.005f) {
                float fw = 182f * Math.min(1f, p.xpProgress);
                drawTex(tXpFill, hx, xpY, fw, 5, 0, 0, fw, 5, 0xFFFFFFFF);
            }
            if (p.xpLevel > 0) {
                String lvl = String.valueOf(p.xpLevel);
                float lx = Math.round(gw * 0.5f - Font.width(lvl, 1f) * 0.5f);
                Font.draw(lvl, lx - 1, xpY - 5, 1f, 0xFF000000, false);
                Font.draw(lvl, lx + 1, xpY - 5, 1f, 0xFF000000, false);
                Font.draw(lvl, lx, xpY - 6, 1f, 0xFF000000, false);
                Font.draw(lvl, lx, xpY - 4, 1f, 0xFF000000, false);
                Font.draw(lvl, lx, xpY - 5, 1f, 0xFF80FF20, false);
            }

            float barY = xpY - 10;
            int lowShake = p.health <= 4 ? (int) (glfwGetTime() * 20) : 0;
            Textures.Tex hf = (p.freezeTicks > 0 && tFrozenFull != null) ? tFrozenFull
                    : ((p.witherTicks > 0 && tWitherFull != null) ? tWitherFull
                    : ((p.poisonTicks > 0 && tPoisonFull != null) ? tPoisonFull : tHeartFull));
            Textures.Tex hh = (p.freezeTicks > 0 && tFrozenHalf != null) ? tFrozenHalf
                    : ((p.witherTicks > 0 && tWitherHalf != null) ? tWitherHalf
                    : ((p.poisonTicks > 0 && tPoisonHalf != null) ? tPoisonHalf : tHeartHalf));
            // Hearts (supports health_boost extra rows; alive player always shows >= 0.5 heart!)
            int dispHp = (p.health > 0f) ? Math.max(1, (int) Math.ceil(p.health)) : 0;
            int totalHearts = Math.max(10, (int) Math.ceil(p.maxHealth() / 2.0));
            int heartRows = (totalHearts + 9) / 10;
            for (int i = 0; i < totalHearts; i++) {
                int row = i / 10, col = i % 10;
                float jy = (p.health <= 4 && ((lowShake + i) & 1) == 0) ? -1f : 0f;
                float x = hx + col * 8;
                float hyRow = barY - row * 10;
                drawTex(tHeartBg, x, hyRow + jy, 9, 9);
                int hv = dispHp - i * 2;
                if (hv >= 2) drawTex(hf, x, hyRow + jy, 9, 9);
                else if (hv == 1) drawTex(hh, x, hyRow + jy, 9, 9);
            }
            // Yellow Absorption Hearts row directly above red hearts!
            int absHp = (p.absorption > 0f) ? Math.max(1, (int) Math.ceil(p.absorption)) : 0;
            float absBaseY = barY - heartRows * 10;
            if (absHp > 0) {
                int absHearts = (absHp + 1) / 2;
                Textures.Tex af = tAbsorbFull != null ? tAbsorbFull : tHeartFull;
                Textures.Tex ah = tAbsorbHalf != null ? tAbsorbHalf : tHeartHalf;
                for (int i = 0; i < absHearts; i++) {
                    float x = hx + (i % 10) * 8;
                    float ay = absBaseY - (i / 10) * 10;
                    drawTex(tHeartBg, x, ay, 9, 9);
                    int av = absHp - i * 2;
                    if (av >= 2) drawTex(af, x, ay, 9, 9);
                    else if (av == 1) drawTex(ah, x, ay, 9, 9);
                }
            }
            // Armor Bar above Hearts (shifted up when Absorption or Health Boost hearts are active!)
            int ap = p.armorPoints();
            if (ap > 0) {
                int absRows = absHp > 0 ? ((absHp + 19) / 20) : 0;
                float armY = barY - (heartRows + absRows) * 10;
                for (int i = 0; i < 10; i++) {
                    float x = hx + i * 8;
                    int av = ap - i * 2;
                    drawTex(av >= 2 ? tArmorFull : (av == 1 ? tArmorHalf : tArmorBg), x, armY, 9, 9);
                }
            }
            // Food Drumsticks (green Hunger sprites when Hunger debuff active!)
            Textures.Tex fBg = (p.hungerTicks > 0 && tFoodBgH != null) ? tFoodBgH : tFoodBg;
            Textures.Tex fFull = (p.hungerTicks > 0 && tFoodFullH != null) ? tFoodFullH : tFoodFull;
            Textures.Tex fHalf = (p.hungerTicks > 0 && tFoodHalfH != null) ? tFoodHalfH : tFoodHalf;
            for (int i = 0; i < 10; i++) {
                float x = hx + hbW - (i + 1) * 8 - 1;
                drawTex(fBg, x, barY, 9, 9);
                int fv = Math.round(p.food) - i * 2;
                if (fv >= 2) drawTex(fFull, x, barY, 9, 9);
                else if (fv == 1) drawTex(fHalf, x, barY, 9, 9);
            }
            if (AdaptedMods.nutrition) {
                Item.Stack meal = p.held();
                if (Item.empty(meal) || !Item.edible[meal.id]) meal = p.offhand[0];
                int food = !Item.empty(meal) && Item.edible[meal.id] ? meal.id : 0;
                float right = hx + hbW - 1;
                float fed = Math.min(20, p.food + Item.food[food]);
                float sat = Math.min(fed, p.saturation + Item.saturation[food]);
                if (fed > p.food) rect(right - fed*4, barY+7, (fed-p.food)*4, 2, 0xff81f4ab);
                if (sat > p.saturation) rect(right - sat*4, barY+9, (sat-p.saturation)*4, 1, 0xffffe39b);
                if (p.saturation > 0) rect(right - p.saturation*4, barY+9, p.saturation*4, 1, 0xffff9f33);
            }
            // Air bubbles
            if (p.air < 300) {
                int bubbles = (int) Math.ceil(p.air / 30.0);
                for (int i = 0; i < bubbles; i++) drawTex(tAir, hx + hbW - (i + 1) * 8 - 1, barY - 10, 9, 9);
            }
            }
        }

        // Chat log (wraps cleanly & sizes each line's background box strictly to text width so text never overflows!)
        boolean chatOpen = game.screen == SCR_CHAT;
        Brigadier.Result br = (chatOpen && chatInput.startsWith("/")) ? Brigadier.analyze(chatInput) : null;
        boolean sugVisible = false;
        float sugPopX = 0f, sugPopBottom = 0f, sugPw = 0f, sugPh = 0f;
        int sugMaxShow = 0, sugStart = 0;
        if (br != null) {
            if (chatSuggestIdx >= br.suggestions.size()) chatSuggestIdx = 0;
            if (Settings.commandSuggestions && !br.suggestions.isEmpty() && (!br.exactMatch || chatInput.endsWith(" ") || br.suggestions.size() > 1)) {
                sugVisible = true;
                sugPopX = Math.max(4, Math.min(gw - 150, 6 + Font.width(chatInput.substring(0, br.tokenStart), 1f)));
                sugPopBottom = gh - 18;
                if (br.error != null && !br.error.isEmpty()) sugPopBottom = sugPopBottom - 13;
                sugMaxShow = Math.min(10, br.suggestions.size());
                sugStart = Math.max(0, Math.min(br.suggestions.size() - sugMaxShow, chatSuggestIdx - sugMaxShow / 2));
                sugPw = 70;
                for (int si = 0; si < sugMaxShow; si++) sugPw = Math.max(sugPw, Font.width(br.suggestions.get(sugStart + si), 1f) + 10);
                sugPh = sugMaxShow * 10 + 2;
            }
        }
        boolean overSugPopup = sugVisible && mx >= sugPopX - 2 && mx <= sugPopX - 2 + sugPw && my >= sugPopBottom - sugPh && my <= sugPopBottom;
        String clickedChatCmd = null;

        if (chatOpen || Settings.chatVisibility != 2) {
            float chatY = hy - 44;
            float maxChatH = chatOpen ? Settings.chatFocusedHeight : Settings.chatUnfocusedHeight;
            float lineStep = Math.max(9f, (10f + Settings.chatLineSpacing * 8f) * Settings.chatScale);
            float usedH = 0f;
            float maxBoxW = Math.max(120f, Math.min(gw - 8f, Math.max(Settings.chatWidth, 340f)));
            for (int i = chatLog.size() - 1; i >= 0 && usedH + lineStep <= maxChatH; i--) {
                ChatMsg m = chatLog.get(i);
                if (Settings.chatVisibility == 1 && !m.text.startsWith("/") && !m.text.contains("Команды")) continue;
                if (m.age < Settings.chatDelay) continue;
                if (!chatOpen && m.age > 9f + Settings.chatDelay) continue;
                float alpha = (chatOpen ? 1f : Math.max(0f, Math.min(1f, (9f + Settings.chatDelay - m.age) * 0.7f))) * Settings.chatOpacity;
                int bgA = (int) (Settings.textBgOpacity * (chatOpen ? 1f : Math.min(1f, alpha / Math.max(0.05f, Settings.chatOpacity))) * 210);
                int txtCol = Settings.chatColors ? (m.color & 0xFFFFFF) : 0xFFFFFF;
                List<String> wrapped = wrapChatText(m.text, Settings.chatScale, maxBoxW - 6f);
                for (int li = wrapped.size() - 1; li >= 0 && usedH + lineStep <= maxChatH; li--) {
                    String line = wrapped.get(li);
                    float y = chatY - usedH;
                    float boxW = Math.min(maxBoxW, Font.width(line, Settings.chatScale) + 6f);
                    boolean linkHov = chatOpen && m.clickCommand != null && !overSugPopup
                            && mx >= 4 && mx <= 4 + boxW && my >= y - 1 && my <= y - 1 + lineStep;
                    int drawCol = linkHov ? 0xFFFFFF55 : (((int) (alpha * 255) << 24) | txtCol);
                    if (bgA > 0) rect(4, y - 1, boxW, lineStep, (bgA << 24));
                    Font.draw(line, 6, y, Settings.chatScale, drawCol, true);
                    if (chatOpen && m.clickCommand != null) {
                        int ulCol = linkHov ? 0xFFFFFF55 : (0xAA000000 | txtCol);
                        rect(6, y + 8.5f * Settings.chatScale, Math.max(4f, boxW - 6f), 1f, ulCol);
                        if (linkHov) {
                            hoverTooltip = "Клик: " + m.clickCommand;
                            tooltipX = mx; tooltipY = my;
                            if (lClick && clickedChatCmd == null) clickedChatCmd = m.clickCommand;
                        }
                    }
                    usedH += lineStep;
                }
            }
        }
        if (chatOpen) {
            // Flush hotbar quads + item stack count text BEFORE drawing the dark command input bar!
            flushLayer();
            rect(2, gh - 16, gw - 4, 14, 0xCC000000);
            if (br != null) {
                float curX = 6;
                for (Brigadier.Span sp : br.spans) {
                    Font.draw(sp.text, curX, gh - 13, 1f, sp.color, true);
                    curX += Font.width(sp.text, 1f);
                }
                if (Settings.commandSuggestions) {
                    String ghost = "";
                    if (!br.suggestions.isEmpty()) {
                        String sel = br.suggestions.get(Math.max(0, Math.min(br.suggestions.size() - 1, chatSuggestIdx)));
                        String tok = chatInput.substring(br.tokenStart);
                        if (sel.toLowerCase().startsWith(tok.toLowerCase()) && sel.length() > tok.length()) {
                            ghost = sel.substring(tok.length());
                        }
                    } else if (br.nextHint != null) {
                        ghost = (chatInput.endsWith(" ") ? "" : " ") + br.nextHint;
                    }
                    if (!ghost.isEmpty()) Font.draw(ghost, curX, gh - 13, 1f, 0xFF808080, true);
                }
                if ((((int) (glfwGetTime() * 2)) & 1) == 0) Font.draw("_", curX, gh - 13, 1f, 0xFFFFFFFF, true);

                float popX = Math.max(4, Math.min(gw - 150, 6 + Font.width(chatInput.substring(0, br.tokenStart), 1f)));
                float popBottom = gh - 18;
                if (br.error != null && !br.error.isEmpty()) {
                    float ew = Font.width(br.error, 1f) + 8;
                    float ey = popBottom - 12;
                    rect(popX - 2, ey, ew, 11, 0xDD440808);
                    Font.draw(br.error, popX + 2, ey + 2, 1f, 0xFFFF5555, true);
                    popBottom = ey - 1;
                }
                if (sugVisible) {
                    rect(sugPopX - 2, sugPopBottom - sugPh, sugPw, sugPh, 0xDD000000);
                    for (int i = 0; i < sugMaxShow; i++) {
                        int idx = sugStart + i;
                        float sy = sugPopBottom - sugPh + 1 + i * 10;
                        boolean rowHov = mx >= sugPopX - 1 && mx <= sugPopX - 1 + sugPw - 2 && my >= sy && my <= sy + 10;
                        boolean sel = rowHov || (idx == chatSuggestIdx);
                        if (sel) rect(sugPopX - 1, sy, sugPw - 2, 10, rowHov ? 0x77FFFF55 : 0x55FFFF55);
                        Font.draw(br.suggestions.get(idx), sugPopX + 2, sy + 1, 1f, sel ? 0xFFFFFF55 : 0xFFD0D0D0, true);
                        if (rowHov && lClick) {
                            String chosen = br.suggestions.get(idx);
                            String prefix = chatInput.substring(0, br.tokenStart);
                            chatInput = prefix + chosen + (br.nextHint != null || br.tokenStart == 1 ? " " : "");
                            chatSuggestIdx = 0;
                            Audio.click();
                            break;
                        }
                    }
                }
            } else {
                Font.draw(chatInput + ((((int) (glfwGetTime() * 2)) & 1) == 0 ? "_" : ""), 6, gh - 13, 1f, 0xFFFFFFFF, true);
            }
            if (clickedChatCmd != null) {
                game.commands.tryExecute(game, clickedChatCmd);
                chatInput = "";
                chatHistIdx = -1;
                chatSuggestIdx = 0;
                game.resumeGame();
                Audio.click();
            }
        }

        float topHudY = 3;
        int hudBgAlpha = (int) (Settings.textBgEverywhere ? Settings.textBgOpacity * 200 : 120);
        if (!game.showDebug && Settings.showFps) {
            String f = game.fps + " fps";
            rect(3, topHudY, Font.width(f, 1f) + 6, 11, (hudBgAlpha << 24));
            Font.draw(f, 6, topHudY + 2, 1f, 0xFFE0E0E0, true);
            topHudY += 13;
        }
        if (!game.showDebug && Settings.showCoords) {
            String cs = String.format("XYZ: %d / %d / %d", (int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z));
            rect(3, topHudY, Font.width(cs, 1f) + 6, 11, (hudBgAlpha << 24));
            Font.draw(cs, 6, topHudY + 2, 1f, 0xFFFFFFFF, true);
        }

        // Subtitles in bottom-right corner
        if (Settings.showSubtitles && game.screen == SCR_PLAY) {
            List<Audio.Subtitle> subs = Audio.activeSubtitles();
            double rx = Math.cos(p.yaw), rz = -Math.sin(p.yaw);
            float subY = gh - (Settings.autosaveIndicator && game.saveIndicatorTimer > 0 ? 28 : 14);
            for (int i = subs.size() - 1; i >= 0; i--) {
                Audio.Subtitle s = subs.get(i);
                String arrowL = "", arrowR = "";
                if (s.spatial) {
                    double dx = s.x - p.x, dz = s.z - p.z;
                    double d = Math.hypot(dx, dz);
                    if (d > 1.0) {
                        double dot = (dx * rx + dz * rz) / d;
                        if (dot < -0.25) arrowL = "< ";
                        else if (dot > 0.25) arrowR = " >";
                    }
                }
                String line = arrowL + s.text + arrowR;
                float sw = Font.width(line, 1f) + 8;
                rect(gw - sw - 4, subY, sw, 11, (hudBgAlpha << 24));
                Font.draw(line, gw - sw, subY + 2, 1f, 0xFFFFFFFF, true);
                subY -= 12;
            }
        }

        // Rotating Autosave Indicator in bottom-right corner
        if (Settings.autosaveIndicator && game.saveIndicatorTimer > 0) {
            String[] spin = {"|", "/", "-", "\\"};
            String saveLbl = spin[((int) (glfwGetTime() * 8)) & 3] + " Сохранение мира...";
            float sw = Font.width(saveLbl, 1f) + 8;
            rect(gw - sw - 4, gh - 15, sw, 12, 0x88000000);
            Font.draw(saveLbl, gw - sw, gh - 13, 1f, 0xFFFFFFFF, true);
        }

        // Advancement Toast Notification in top-right corner
        double nowT = glfwGetTime();
        if (activeToastId!=null && (w.gameMode==1 || !w.advancements.contains(activeToastId))) activeToastId=null;
        if (w.gameMode!=1 && activeToastId == null && !w.pendingToasts.isEmpty()) {
            activeToastId = w.pendingToasts.poll();
            activeToastExpiry = nowT + 4.2;
        }
        if (activeToastId != null) {
            if (nowT >= activeToastExpiry) {
                activeToastId = null;
            } else {
                float tx = gw - 164, ty = 6;
                if (tToastAdv != null) drawTex(tToastAdv, tx, ty, 160, 32, 0, 0, 160, 32, 0xFFFFFFFF);
                else rect(tx, ty, 160, 32, 0xE0202020);
                drawItem(new Item.Stack(MenuScreens.advIcon(activeToastId), 1), tx + 8, ty + 8, 16);
                var node=AdvancementBook.find(activeToastId);
                Font.draw(node.frame()==2 ? "Испытание пройдено!" : node.frame()==1 ? "Цель достигнута!" : "Достижение получено!",
                        tx+30,ty+6,1f,node.frame()==2?0xFFFF55FF:0xFFFFFF00,true);
                Font.draw(node.title(),tx+30,ty+18,Math.min(1f,125f/Math.max(1f,Font.width(node.title(),1))),0xFFFFFFFF,true);
            }
        }

        // Floating Remote Player Nametags + Tab Player List Overlay
        if (game.screen == SCR_PLAY && game.net.isActive() && !game.net.remotePlayers.isEmpty()) {
            for (Net.RemotePlayer rp : game.net.remotePlayers.values()) {
                double dist = Math.hypot(rp.x - p.x, rp.z - p.z);
                if (dist > 64.0) continue;
                float[] sp = game.renderer.projectToScreen(rp.x, rp.y + (rp.sneaking ? 1.85 : 2.12), rp.z, gw, gh);
                if (sp != null) {
                    float nw = Font.width(rp.username, 0.9f) + 6f;
                    rect(sp[0] - nw * 0.5f, sp[1] - 9f, nw, 10f, 0x77000000);
                    Font.drawCentered(rp.username, sp[0], sp[1] - 8f, 0.9f, 0xFFFFFFFF, true);
                }
            }
        }
        if (game.screen == SCR_PLAY && Input.down(Settings.keyPlayerList)) {
            int pCnt = game.net.isActive() ? game.net.playerCount() : 1;
            float lw = 166, lx = (gw - lw) * 0.5f, ly = 14;
            rect(lx, ly, lw, 16 + pCnt * 12f, 0xAA000000);
            String hdr = game.net.isHost()
                    ? ("Сеть :" + game.net.getHostPort() + (game.net.getActiveRoomCode().isEmpty() ? "" : " • " + game.net.getActiveRoomCode()))
                    : (game.net.isClient() ? ("Сетевая игра (" + pCnt + ")") : (w.lanOpen ? ("LAN :" + w.lanPort) : "Игроки (" + pCnt + ")"));
            Font.drawCentered(hdr, gw * 0.5f, ly + 4, 1f, 0xFFAAAAAA, true);
            float pyRow = ly + 17f;
            Font.draw(Settings.safePlayerName(), lx + 8, pyRow, 1f, 0xFF55FF88, true);
            if (tPing[4] != null) drawTex(tPing[4], lx + lw - 16, pyRow, 10, 8);
            pyRow += 12f;
            for (Net.RemotePlayer rp : game.net.remotePlayers.values()) {
                Font.draw(rp.username, lx + 8, pyRow, 1f, 0xFFFFFFFF, true);
                if (tPing[4] != null) drawTex(tPing[4], lx + lw - 16, pyRow, 10, 8);
                pyRow += 12f;
            }
        }

        // Boss and raid health share a compact HUD stack.
        if (game.screen == SCR_PLAY && game.entities != null) {
            float bossY = 6f;
            if (p.raidOmenTicks > 0 || game.entities.raidActive || game.entities.raidResultTimer > 0) {
                String rName;
                float rRatio;
                String raidColor = "red";
                if (p.raidOmenTicks > 0) {
                    rName = "Рейд (Зарядка)";
                    rRatio = Math.max(0f, Math.min(1f, (600f - p.raidOmenTicks) / 600f));
                } else if (game.entities.raidActive) {
                    rName = game.entities.raidAliveCount <= 2 && game.entities.raidWave > 0
                            ? "Рейд — Осталось врагов: " + game.entities.raidAliveCount
                            : "Рейд — Волна " + Math.max(1, game.entities.raidWave) + "/" + game.entities.raidTotalWaves;
                    rRatio = Math.max(0f, Math.min(1f, game.entities.raidCurHp / Math.max(1f, game.entities.raidWaveMaxHp)));
                } else if (game.entities.raidResultState == 1) {
                    rName = "Рейд — Победа!";
                    rRatio = 1f;
                } else {
                    rName = "Рейд — Поражение";
                    rRatio = 1f;
                    raidColor = "white";
                }
                drawBossBar(game.entities,rName,bossY,rRatio,raidColor);
                bossY += 19f;
            }
            for (Entities.Mob m : game.entities.mobs) {
                if (!m.alive() || !MobRegistry.get(m.type).boss) continue;
                double dist = Math.hypot(m.x - p.x, m.z - p.z);
                if (dist > 96.0) continue;
                boolean charging = m.type == MobRegistry.WITHER && m.invulnTicks > 0;
                float ratio = charging ? 1f-m.invulnTicks/220f : m.health/Math.max(1f,m.maxHealth);
                String color = m.type == MobRegistry.ENDER_DRAGON ? "purple"
                        : m.type == MobRegistry.WITHER ? (charging ? "white" : "pink") : "blue";
                String name = m.customName == null || m.customName.isBlank() ? MobRegistry.get(m.type).nameRu : m.customName;
                drawBossBar(m,name,bossY,ratio,color);
                bossY += 19f;
                if (bossY > 56f) break;
            }
        }

        if (game.showDebug) {
            int bx = (int) Math.floor(p.x), by = (int) Math.floor(p.y), bz = (int) Math.floor(p.z);
            int cx = bx >> 4, cy = by >> 4, cz = bz >> 4;
            int biome = w.getBiome(bx, bz);
            if (w.dimension == 0) biome = w.gen.undergroundBiome(bx, by, bz, biome);
            String[] biomeIds = WorldGen.BIOME_KEYS;
            String[] dirs = {"north (Towards negative Z)", "west (Towards negative X)", "south (Towards positive Z)", "east (Towards positive X)"};
            float yawDeg = ((float) Math.toDegrees(-p.yaw) % 360f + 540f) % 360f - 180f;
            float pitchDeg = (float) Math.toDegrees(-p.pitch);
            int dirIdx = ((Math.round((float) Math.toDegrees(p.yaw) / 90f) % 4) + 4) % 4;

            Runtime rt = Runtime.getRuntime();
            long maxMb = Math.max(1, rt.maxMemory() >> 20);
            long totalMb = rt.totalMemory() >> 20;
            long usedMb = (rt.totalMemory() - rt.freeMemory()) >> 20;
            int memPct = (int) (usedMb * 100 / maxMb);
            int allocPct = (int) (totalMb * 100 / maxMb);
            int sl = w.getSkyLight(bx, by, bz), bl = w.getBlockLight(bx, by, bz);

            String fpsCap = Settings.maxFps == 0 ? "inf" : String.valueOf(Settings.maxFps);
            String cloudMode = Settings.clouds == 2 ? "fancy-clouds" : (Settings.clouds == 1 ? "fast-clouds" : "no-clouds");
            List<String> left = new ArrayList<>();
            left.add(game.fps + " fps T: " + fpsCap + (Settings.vsync ? " vsync" : ""));
            left.add("C: " + game.renderer.drawnChunks + "/" + w.chunks.size() + " (s) D: " + Settings.renderDistance + ", " + cloudMode + " B: " + Settings.smoothLighting);
            left.add("E: " + game.entities.mobs.size() + "/" + (game.entities.mobs.size() + game.entities.drops.size()) + ", SD: " + Settings.simulationDistance);
            left.add("");
            left.add("Mem: " + memPct + "% " + usedMb + "/" + maxMb + "MB");
            left.add("Allocated: " + allocPct + "% " + totalMb + "MB");
            left.add("");
            left.add(String.format(Locale.US, "XYZ: %.3f / %.5f / %.3f", p.x, p.y, p.z));
            left.add("Block: " + bx + " " + by + " " + bz);
            left.add("Chunk: " + cx + " " + cy + " " + cz + " [" + (bx & 15) + " " + (by & 15) + " " + (bz & 15) + " in r." + (cx >> 5) + "." + (cz >> 5) + ".mca]");
            left.add(String.format(Locale.US, "Facing: %s (%.1f / %.1f)", dirs[dirIdx], yawDeg, pitchDeg));
            left.add("Client Light: " + Math.max(sl, bl) + " (" + sl + " sky, " + bl + " block)");
            left.add("Biome: minecraft:" + biomeIds[Math.max(0, Math.min(biomeIds.length - 1, biome))]
                    + " (" + (w.dimension == 1 ? "minecraft:the_nether" : (w.dimension == 2 ? "minecraft:the_end" : "minecraft:overworld")) + ")");
            left.add("Local Difficulty: " + Settings.DIFFICULTY_NAMES[Settings.difficulty] + " (Day " + (w.time / 24000L) + ")");

            for (int i = 0; i < left.size(); i++) {
                String s = left.get(i);
                if (s.isEmpty()) continue;
                float tw = Font.width(s, 1f);
                rect(2, 2 + i * 9, tw + 3, 9, 0x90505050);
                Font.draw(s, 3, 3 + i * 9, 1f, 0xFFE0E0E0, false);
            }

            List<String> right = new ArrayList<>();
            right.add("JavaCraft 1.21.1 (1.21.1/vanilla)");
            right.add("Integrated server @ 20 TPS, " + w.chunks.size() + " chunks");
            right.add("");
            right.add("Java: " + System.getProperty("java.version"));
            right.add("CPU: " + Runtime.getRuntime().availableProcessors() + "x " + System.getProperty("os.arch"));
            right.add("Display: " + Main.width + "x" + Main.height + " (" + gpuVendor + ")");
            right.add(gpuRenderer);
            right.add("OpenGL " + glVersion);
            if (game.rayHit != null) {
                right.add("");
                right.add("Targeted Block: " + game.rayHit.x + ", " + game.rayHit.y + ", " + game.rayHit.z);
                String bk = Block.key[game.rayHit.block];
                right.add("minecraft:" + (bk != null ? bk : game.rayHit.block));
            }
            for (int i = 0; i < right.size(); i++) {
                String s = right.get(i);
                if (s.isEmpty()) continue;
                float tw = Font.width(s, 1f);
                rect(gw - tw - 5, 2 + i * 9, tw + 3, 9, 0x90505050);
                Font.draw(s, gw - tw - 4, 3 + i * 9, 1f, 0xFFE0E0E0, false);
            }
        }

        // Official Minecraft F3 + F4 Gamemode Switcher Overlay!
        if (game.f3SwitcherOpen && game.screen == SCR_PLAY) {
            renderGameModeSwitcher(game);
        }

        // /title, /subtitle, /actionbar & Scoreboard Sidebar HUD
        if (game.commands.titleTimer > 0) {
            Commands cmd = game.commands;
            float elapsed = cmd.titleTotal - cmd.titleTimer;
            float alpha = 1f;
            if (cmd.titleFadeIn > 0 && elapsed < cmd.titleFadeIn) alpha = Math.max(0.05f, elapsed / cmd.titleFadeIn);
            else if (cmd.titleFadeOut > 0 && cmd.titleTimer < cmd.titleFadeOut) alpha = Math.max(0.05f, cmd.titleTimer / (float) cmd.titleFadeOut);
            int aByte = Math.max(8, Math.min(255, Math.round(alpha * 255f))) << 24;
            if (!cmd.titleText.isEmpty()) {
                Font.drawCentered(cmd.titleText, gw * 0.5f, gh * 0.34f, 2.5f, aByte | (cmd.titleColor & 0x00FFFFFF), true);
            }
            if (!cmd.subtitleText.isEmpty()) {
                Font.drawCentered(cmd.subtitleText, gw * 0.5f, gh * 0.34f + 26f, 1.25f, aByte | (cmd.subtitleColor & 0x00FFFFFF), true);
            }
        }
        if (game.commands.actionbarTimer > 0 && !game.commands.actionbarText.isEmpty()) {
            Commands cmd = game.commands;
            float alpha = cmd.actionbarTimer < 20 ? Math.max(0.05f, cmd.actionbarTimer / 20f) : 1f;
            int aByte = Math.max(8, Math.min(255, Math.round(alpha * 255f))) << 24;
            Font.drawCentered(cmd.actionbarText, gw * 0.5f, gh - 56f, 1f, aByte | (cmd.actionbarColor & 0x00FFFFFF), true);
        }
        if (game.commands.sidebarObjective != null) {
            Commands.Objective sbObj = game.commands.objectives.get(game.commands.sidebarObjective);
            if (sbObj != null && !sbObj.scores.isEmpty()) {
                List<Map.Entry<String, Integer>> rows = new ArrayList<>(sbObj.scores.entrySet());
                rows.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
                int show = Math.min(15, rows.size());
                float maxW = Font.width(sbObj.displayName, 1f) + 12f;
                for (int i = 0; i < show; i++) {
                    String rn = rows.get(i).getKey();
                    String rv = String.valueOf(rows.get(i).getValue());
                    maxW = Math.max(maxW, Font.width(rn, 1f) + Font.width(rv, 1f) + 20f);
                }
                float rowH = 9.5f;
                float boxH = (show + 1) * rowH + 4f;
                float bx = gw - maxW - 2f;
                float by = Math.round((gh - boxH) * 0.5f);
                rect(bx, by, maxW, rowH + 2f, 0xA0000000);
                Font.drawCentered(sbObj.displayName, bx + maxW * 0.5f, by + 2f, 1f, 0xFFFFFFFF, true);
                rect(bx, by + rowH + 2f, maxW, show * rowH + 2f, 0x70000000);
                for (int i = 0; i < show; i++) {
                    float ry = by + rowH + 3f + i * rowH;
                    String rn = rows.get(i).getKey();
                    String rv = String.valueOf(rows.get(i).getValue());
                    Font.draw(rn, bx + 3f, ry, 1f, 0xFFFFFFFF, true);
                    Font.draw(rv, bx + maxW - Font.width(rv, 1f) - 3f, ry, 1f, 0xFFFF5555, true);
                }
            }
        }

        // Fix #35: Flush ALL HUD quads & stack-count digits BEFORE Pause/Options/Container dark overlays render!
        flushQuads(Textures.glId, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        Font.flush(ortho);
        Font.begin();
    }

    private void renderGameModeSwitcher(Game game) {
        float bw = 125, bh = 75;
        float bx = Math.round((gw - bw) * 0.5f), by = Math.round((gh - bh) * 0.5f) - 18;
        if (tGmBg != null) drawTex(tGmBg, bx, by, bw, bh, 0, 0, 125, 75, 0xFFFFFFFF);
        else { rect(bx - 1, by - 1, bw + 2, bh + 2, 0xFF000000); rect(bx, by, bw, bh, 0xD0181818); }

        String[] labels = {"Творческий", "Выживание", "Приключение", "Наблюдатель"};
        int[] icons = {Block.GRASS, Item.tool(2, Item.TT_SWORD), Item.COMPASS, Block.GLASS};
        Font.drawCentered(labels[game.f3SwitcherSel], bx + bw * 0.5f, by + 7, 1f, 0xFFFFFFFF, true);

        float startX = bx + (bw - 4 * 26 - 3 * 5) * 0.5f;
        float sy = by + 26;
        for (int i = 0; i < 4; i++) {
            float sx = startX + i * 31;
            if (tGmSlot != null) drawTex(tGmSlot, sx, sy, 26, 26, 0, 0, tGmSlot.w, tGmSlot.h, 0xFFFFFFFF);
            else rect(sx, sy, 26, 26, 0xFF3A3A3A);
            drawItem(new Item.Stack(icons[i], 1), sx + 5, sy + 5, 16);
            if (i == game.f3SwitcherSel) {
                if (tGmSel != null) drawTex(tGmSel, sx, sy, 26, 26, 0, 0, tGmSel.w, tGmSel.h, 0xFFFFFFFF);
                else {
                    rect(sx, sy, 26, 2, 0xFF55FFFF); rect(sx, sy + 24, 26, 2, 0xFF55FFFF);
                    rect(sx, sy, 2, 26, 0xFF55FFFF); rect(sx + 24, sy, 2, 26, 0xFF55FFFF);
                }
            }
        }
        Font.drawCentered("[F4] Следующий", bx + bw * 0.5f, by + 60, 1f, 0xFFAAAAAA, true);
    }

    private static final class ActiveEffect {
        final String iconKey, label;
        final int ticks;
        ActiveEffect(String ik, String lbl, int t) { iconKey = ik; label = lbl; ticks = t; }
    }

    public int mobEffectTexCount() { return mobEffectTex.size(); }

    private void drawInventoryEffects(Player p, float startX, float startY) {
        if (p == null) return;
        LinkedHashMap<String, ActiveEffect> map = new LinkedHashMap<>();
        for (Map.Entry<String, Player.EffectInst> e : p.effects.entrySet()) {
            StatusEffects.Def def = StatusEffects.get(e.getKey());
            if (def == null) continue;
            int lvl = e.getValue().amp + 1;
            String lbl = def.nameRu + (lvl > 1 ? " " + roman(lvl) : "");
            map.put(def.id, new ActiveEffect(def.iconKey, lbl, e.getValue().ticks));
        }
        if (p.regenTicks > 0 && !map.containsKey("regeneration")) map.put("regeneration", new ActiveEffect("regeneration", "Регенерация" + (p.regenAmp > 1 ? " " + roman(p.regenAmp) : ""), p.regenTicks));
        if (p.absorptionTicks > 0 && !map.containsKey("absorption")) map.put("absorption", new ActiveEffect("absorption", "Поглощение" + (p.absorption > 8f ? " IV" : ""), p.absorptionTicks));
        if (p.resistTicks > 0 && !map.containsKey("resistance")) map.put("resistance", new ActiveEffect("resistance", "Сопротивление", p.resistTicks));
        if (p.fireResTicks > 0 && !map.containsKey("fire_resistance")) map.put("fire_resistance", new ActiveEffect("fire_resistance", "Огнестойкость", p.fireResTicks));
        if (p.nightVisionTicks > 0 && !map.containsKey("night_vision")) map.put("night_vision", new ActiveEffect("night_vision", "Ночное зрение", p.nightVisionTicks));
        if (p.speedTicks > 0 && !map.containsKey("speed")) map.put("speed", new ActiveEffect("speed", "Скорость", p.speedTicks));
        if (p.strengthTicks > 0 && !map.containsKey("strength")) map.put("strength", new ActiveEffect("strength", "Сила", p.strengthTicks));
        if (p.dolphinsGraceTicks > 0 && !map.containsKey("dolphins_grace")) map.put("dolphins_grace", new ActiveEffect("dolphins_grace", "Грация дельфина", p.dolphinsGraceTicks));
        if (p.slowFallingTicks > 0 && !map.containsKey("slow_falling")) map.put("slow_falling", new ActiveEffect("slow_falling", "Плавное падение", p.slowFallingTicks));
        if (p.levitationTicks > 0 && !map.containsKey("levitation")) map.put("levitation", new ActiveEffect("levitation", "Левитация" + (p.levitationAmp > 1 ? " " + roman(p.levitationAmp) : ""), p.levitationTicks));
        if (p.miningFatigueTicks > 0 && !map.containsKey("mining_fatigue")) map.put("mining_fatigue", new ActiveEffect("mining_fatigue", "Утомление" + (p.miningFatigueAmp > 1 ? " " + roman(p.miningFatigueAmp) : ""), p.miningFatigueTicks));
        if (p.slownessTicks > 0 && !map.containsKey("slowness")) map.put("slowness", new ActiveEffect("slowness", "Замедление", p.slownessTicks));
        if (p.witherTicks > 0 && !map.containsKey("wither")) map.put("wither", new ActiveEffect("wither", "Иссушение", p.witherTicks));
        if (p.darknessTicks > 0 && !map.containsKey("darkness")) map.put("darkness", new ActiveEffect("darkness", "Тьма", p.darknessTicks));
        if (p.badOmenTicks > 0 && !map.containsKey("bad_omen")) map.put("bad_omen", new ActiveEffect("bad_omen", "Дурное знамение", p.badOmenTicks));
        if (p.poisonTicks > 0 && !map.containsKey("poison")) map.put("poison", new ActiveEffect("poison", "Отравление" + (p.poisonAmp > 1 ? " " + roman(p.poisonAmp) : ""), p.poisonTicks));
        if (p.hungerTicks > 0 && !map.containsKey("hunger")) map.put("hunger", new ActiveEffect("hunger", "Голод" + (p.hungerAmp > 1 ? " " + roman(p.hungerAmp) : ""), p.hungerTicks));
        if (p.nauseaTicks > 0 && !map.containsKey("nausea")) map.put("nausea", new ActiveEffect("nausea", "Тошнота", p.nauseaTicks));
        if (p.blindnessTicks > 0 && !map.containsKey("blindness")) map.put("blindness", new ActiveEffect("blindness", "Слепота", p.blindnessTicks));
        if (map.isEmpty()) return;
        List<ActiveEffect> effs = new ArrayList<>(map.values());

        float ex = Math.min(startX, gw - 122f);
        for (int i = 0; i < effs.size() && i < 6; i++) {
            ActiveEffect ae = effs.get(i);
            float ey = startY + i * 33f;
            if (tEffectBg != null) {
                drawTex(tEffectBg, ex, ey, 120f, 32f, 0, 0, tEffectBg.w, tEffectBg.h, 0xFFFFFFFF);
            } else {
                rect(ex, ey, 120f, 32f, 0xDD282828);
                rect(ex, ey, 120f, 1f, 0xFF606060);
                rect(ex, ey + 31f, 120f, 1f, 0xFF101010);
            }
            Textures.Tex icon = mobEffectTex.get(ae.iconKey);
            if (icon != null) drawTex(icon, ex + 6f, ey + 7f, 18f, 18f, 0, 0, icon.w, icon.h, 0xFFFFFFFF);
            Font.draw(ae.label, ex + 28f, ey + 6f, 1f, 0xFFFFFFFF, true);
            int sec = (ae.ticks + 19) / 20;
            String tm = (sec / 60) + ":" + (sec % 60 < 10 ? "0" : "") + (sec % 60);
            Font.draw(tm, ex + 28f, ey + 18f, 1f, 0xFF808080, true);
        }
    }

    private static String roman(int amp) {
        if (amp <= 1) return "I";
        if (amp == 2) return "II";
        if (amp == 3) return "III";
        return "IV";
    }

    private static String safeGlStr(int p) {
        try { String s = glGetString(p); return s != null ? s : ""; } catch (Throwable t) { return ""; }
    }

    // ---------------------------------------------------------------- Containers (Official Textures + Armor + RMB/LMB Drag!)
    public void renderContainer(Game game, boolean lClick, boolean rClick, boolean mClick) {
        curWorld = game.world;
        curPlayer = game.player;
        curGame = game;
        curRClick = rClick;
        flushLayer();
        if (motionScale > 0 && panel(page) && Main.width > 0 && Main.height > 0) beginPanel();
        else rect(0, 0, gw, gh, 0xA0000000);
        Player p = game.player;
        boolean shift = Input.shift();

        try {
        if (game.screen == SCR_INV && game.world.gameMode == 1) {
            renderCreativeInv(game, lClick, rClick, mClick, shift);
        } else if (game.screen == SCR_INV) {
            float pw = 176, ph = 166;
            float px = recipeBookOpen
                    ? Math.min(gw - pw - 4f, Math.round((gw - (147f + 1f + pw)) * 0.5f) + 148f)
                    : Math.round((gw - pw) * 0.5f);
            float py = Math.round((gh - ph) * 0.5f);
            drawTex(tInv, px, py, pw, ph, 0, 0, 176, 166, 0xFFFFFFFF);
            flushQuads();

            // Live interactive 3D Steve wearing equipped armor inside the black box (26..78, 8..78)!
            float boxCx = (px + 51) * scale, boxCy = (py + 46) * scale;
            game.renderer.renderInventoryPreview(p, boxCx, boxCy, 28f * scale, (mx - (px + 51)), (my - (py + 30)));

            // 4 Official Armor Slots (left edge: 7, 7 + i*18) + Offhand Slot (76, 61)
            for (int a = 0; a < 4; a++) {
                float sx = px + 7, sy = py + 7 + a * 18;
                if (Item.empty(p.armor[a])) tile(emptyArmorIcons[a], sx + 1, sy + 1, 16, 16, 0xFFFFFFFF);
                slotInteract(p, p.armor, a, "armor" + a, sx, sy, lClick, rClick, shift, p.inv, 0, 36, a, false);
            }
            float ohX = px + 76, ohY = py + 61;
            if (Item.empty(p.offhand[0])) tile(emptyOffhandIcon, ohX + 1, ohY + 1, 16, 16, 0xFFFFFFFF);
            slotInteract(p, p.offhand, 0, "offhand", ohX, ohY, lClick, rClick, shift, p.inv, 0, 36, -1, false);

            Font.draw(Lang.t("crafting"), px + 97, py + 7, 1f, 0xFF404040, false);
            for (int i = 0; i < 4; i++) {
                float cxSlot = px + 97 + (i % 2) * 18, cySlot = py + 17 + (i / 2) * 18;
                if ((lClick || rClick) && mx >= cxSlot && mx <= cxSlot + 18 && my >= cySlot && my <= cySlot + 18) ghostRecipe = null;
                slotInteract(p, p.craft2x2, i, "c2_" + i, cxSlot, cySlot, lClick, rClick, shift, p.inv, 0, 36, -1, false);
            }
            drawGhostRecipe(p.craft2x2, 2, px + 97, py + 17);
            Item.Stack out = Recipes.match(p.craft2x2, 2);
            craftOutputSlot(p, p.craft2x2, 2, out, px + 153, py + 27, lClick, rClick, shift, false);

            drawRecipeButton(px + 104, py + 61, lClick);
            if (recipeBookOpen) {
                renderRecipeBookPanel(p, p.craft2x2, 2, px - 148f, py, lClick, shift);
            }

            drawPlayerInvSlots(p, px + 7, py + 83, lClick, rClick, shift, null, 0, 0, true, false);
            drawInventoryEffects(p, px + pw + 4, py);
            handleOutsideDrop(game, recipeBookOpen ? (px - 178f) : px, py, pw + (recipeBookOpen ? 178f : 0f), ph, lClick);
        } else if (game.screen == SCR_CRAFT) {
            float pw = 176, ph = 166;
            float px = recipeBookOpen
                    ? Math.min(gw - pw - 4f, Math.round((gw - (147f + 1f + pw)) * 0.5f) + 148f)
                    : Math.round((gw - pw) * 0.5f);
            float py = Math.round((gh - ph) * 0.5f);
            drawTex(tCraft, px, py, pw, ph, 0, 0, 176, 166, 0xFFFFFFFF);
            Font.draw(Lang.t("workbench"), px + 28, py + 6, 1f, 0xFF404040, false);
            for (int i = 0; i < 9; i++) {
                float cxSlot = px + 29 + (i % 3) * 18, cySlot = py + 16 + (i / 3) * 18;
                if ((lClick || rClick) && mx >= cxSlot && mx <= cxSlot + 18 && my >= cySlot && my <= cySlot + 18) ghostRecipe = null;
                slotInteract(p, craft3x3, i, "c3_" + i, cxSlot, cySlot, lClick, rClick, shift, p.inv, 0, 36, -1, false);
            }
            drawGhostRecipe(craft3x3, 3, px + 29, py + 16);
            Item.Stack out = Recipes.match(craft3x3, 3);
            craftOutputSlot(p, craft3x3, 3, out, px + 123, py + 34, lClick, rClick, shift, false);

            drawRecipeButton(px + 5, py + 35, lClick);
            if (recipeBookOpen) {
                renderRecipeBookPanel(p, craft3x3, 3, px - 148f, py, lClick, shift);
            }

            Font.draw("Инвентарь", px + 8, py + 72, 1f, 0xFF404040, false);
            drawPlayerInvSlots(p, px + 7, py + 83, lClick, rClick, shift, craft3x3, 0, 9, false, false);
            drawInventoryEffects(p, px + pw + 4, py);
            handleOutsideDrop(game, recipeBookOpen ? (px - 178f) : px, py, pw + (recipeBookOpen ? 178f : 0f), ph, lClick);
        } else if (game.screen == SCR_FURNACE && openFurnace != null) {
            renderFurnacePanel(game, tFurnace, tLitProg, tBurnProg, Lang.t("furnace"), lClick, rClick, shift);
        } else if (game.screen == SCR_BLAST_FURNACE && openFurnace != null) {
            renderFurnacePanel(game, tBlastFurnace != null ? tBlastFurnace : tFurnace,
                    tBlastLit != null ? tBlastLit : tLitProg, tBlastBurn != null ? tBlastBurn : tBurnProg,
                    "Плавильная печь", lClick, rClick, shift);
        } else if (game.screen == SCR_SMOKER && openFurnace != null) {
            renderFurnacePanel(game, tSmoker != null ? tSmoker : tFurnace,
                    tSmokerLit != null ? tSmokerLit : tLitProg, tSmokerBurn != null ? tSmokerBurn : tBurnProg,
                    "Коптильня", lClick, rClick, shift);
        } else if (game.screen == SCR_CHEST && openChest != null) {
            String title = openChestTitle != null ? openChestTitle : (openChestIsTrapped ? "Сундук-ловушка" : Lang.t("chest"));
            if(Block.name[Variants.CRAFTER].equals(openChestTitle) && game.world.getBlock(openChestX,openChestY,openChestZ)==Variants.CRAFTER){
                float x0=Math.round((gw-176)*0.5f),y0=Math.round((gh-167)*0.5f);
                mcPanel(x0,y0,176,167);
                Font.draw(title,x0+8,y0+6,1f,0xFF404040,false);
                for(int i=0;i<9;i++){
                    float sx=x0+40+18*(i%3),sy=y0+17+18*(i/3);
                    drawTex(tChest,sx,sy,18,18,7,17,18,18,0xFFFFFFFF);
                    slotInteract(p,openChest.slots,i,"crafter_"+i,sx,sy,lClick,rClick,shift,p.inv,0,36,-1,false);
                }
                Item.Stack result=Recipes.match(java.util.Arrays.copyOf(openChest.slots,9),3);
                if(!Item.empty(result))drawItem(result,x0+121,y0+36,16);
                drawTex(tChest,x0,y0+71,176,96,0,126,176,96,0xFFFFFFFF);
                drawPlayerInvSlots(p,x0+7,y0+84,lClick,rClick,shift,openChest.slots,0,9,false,false);
                handleOutsideDrop(game,x0,y0,176,167,lClick);
            } else render27SlotPanel(game, openChest.slots, title, lClick, rClick, shift, false);
        } else if (game.screen == SCR_BARREL && openBarrel != null) {
            render27SlotPanel(game, openBarrel.slots, "Бочка", lClick, rClick, shift, false);
        } else if (game.screen == SCR_SHULKER && openShulker != null) {
            String stitle = (openShulkerBlock > 0 && Block.name[openShulkerBlock] != null) ? Block.name[openShulkerBlock] : "Шалкеровый ящик";
            render27SlotPanel(game, openShulker.items, stitle, lClick, rClick, shift, true);
        } else if (game.screen == SCR_ENDER_CHEST && game.world != null) {
            render27SlotPanel(game, game.world.enderChest, "Эндер-сундук", lClick, rClick, shift, false);
        } else if (game.screen == SCR_BREWING && openBrewing != null) {
            renderBrewingPanel(game, lClick, rClick, shift);
        } else if (game.screen == SCR_GRINDSTONE) {
            renderGrindstonePanel(game, lClick, rClick, shift);
        } else if (game.screen == SCR_STONECUTTER) {
            renderStonecutterPanel(game, lClick, rClick, shift);
        } else if (game.screen == SCR_ENCHANT) {
            renderEnchantingPanel(game, lClick, rClick, shift);
        } else if (game.screen == SCR_ANVIL) {
            renderAnvilPanel(game, lClick, rClick, shift);
        } else if (game.screen == SCR_SMITHING) {
            renderSmithingPanel(game, lClick, rClick, shift);
        } else if (game.screen == SCR_SIGN && openSign != null) {
            renderSignPanel(game, lClick);
        } else if (game.screen == SCR_LECTERN && openLectern != null) {
            renderLecternPanel(game, lClick);
        } else if (game.screen == SCR_BOOK && openBookStack != null) {
            renderBookPanel(game, lClick);
        } else if (game.screen == SCR_VILLAGER && tradingVillager != null) {
            renderVillagerTrade(game, lClick, rClick, shift);
        }

        if (!Item.empty(p.cursor)) drawItem(p.cursor, mx - 8, my - 8, 16);
        } finally {
            pendingHoverDrop = false;
            pendingHoverDropAll = false;
            curRClick = false;
        }
    }

    private void renderFurnacePanel(Game game, Textures.Tex bg, Textures.Tex litTex, Textures.Tex burnTex,
                                    String title, boolean lClick, boolean rClick, boolean shift) {
        Player p = game.player;
        float pw = 176, ph = 166, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        drawTex(bg, px, py, pw, ph, 0, 0, 176, 166, 0xFFFFFFFF);
        Font.drawCentered(title, px + pw * 0.5f, py + 6, 1f, 0xFF404040, false);

        furnaceSlotsBuf[0] = openFurnace.input;
        furnaceSlotsBuf[1] = openFurnace.fuel;
        furnaceSlotsBuf[2] = openFurnace.output;
        slotInteract(p, furnaceSlotsBuf, 0, "fi", px + 55, py + 16, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, furnaceSlotsBuf, 1, "ff", px + 55, py + 52, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        boolean hadOut = !Item.empty(furnaceSlotsBuf[2]);
        int prevCnt = hadOut ? furnaceSlotsBuf[2].count : 0;
        slotOutputOnly(p, furnaceSlotsBuf, 2, px + 115, py + 34, lClick, shift, false);
        if (hadOut && (Item.empty(furnaceSlotsBuf[2]) || furnaceSlotsBuf[2].count < prevCnt)) {
            float xp = openFurnace.storedXp;
            if (xp > 0f) {
                int whole = (int) Math.floor(xp);
                if (Math.random() < (xp - whole)) whole++;
                openFurnace.storedXp = 0f;
                if (whole > 0) {
                    p.addXp(whole);
                    Audio.xpOrb();
                }
            }
        }
        openFurnace.input = furnaceSlotsBuf[0]; openFurnace.fuel = furnaceSlotsBuf[1]; openFurnace.output = furnaceSlotsBuf[2];

        if (openFurnace.burnTime > 0 && openFurnace.burnMax > 0 && litTex != null) {
            float frac = Math.min(1f, openFurnace.burnTime / (float) openFurnace.burnMax);
            float fh = 14f * frac;
            drawTex(litTex, px + 56, py + 36 + (14f - fh), 14, fh, 0, 14f - fh, 14, fh, 0xFFFFFFFF);
        }
        if (openFurnace.cookTime > 0 && burnTex != null) {
            float fw = 24f * Math.min(1f, openFurnace.cookTime / (float) openFurnace.cookMax());
            drawTex(burnTex, px + 79, py + 34, fw, 16, 0, 0, fw, 16, 0xFFFFFFFF);
        }
        Font.draw("Инвентарь", px + 8, py + 72, 1f, 0xFF404040, false);
        drawPlayerInvSlots(p, px + 7, py + 83, lClick, rClick, shift, null, 0, 0, false, false);
        openFurnace.input = furnaceSlotsBuf[0]; openFurnace.fuel = furnaceSlotsBuf[1]; openFurnace.output = furnaceSlotsBuf[2];
        handleOutsideDrop(game, px, py, pw, ph, lClick);
    }

    private void renderSmithingPanel(Game game, boolean lClick, boolean rClick, boolean shift) {
        Player p = game.player;
        float pw = 176, ph = 166, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        if (tSmithing != null) drawTex(tSmithing, px, py, pw, ph, 0, 0, 176, 166, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);
        Font.draw("Стол кузнеца", px + 44, py + 15, 0.95f, 0xFF404040, false);

        slotInteract(p, smithingIn, 0, "sm_0", px + 7, py + 47, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, smithingIn, 1, "sm_1", px + 25, py + 47, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, smithingIn, 2, "sm_2", px + 43, py + 47, lClick, rClick, shift, p.inv, 0, 36, -1, false);

        Item.Stack out = computeSmithingOutput(smithingIn[0], smithingIn[1], smithingIn[2]);
        if (!Item.empty(smithingIn[0]) && !Item.empty(smithingIn[1]) && !Item.empty(smithingIn[2]) && out == null && tAnvilErr != null) {
            drawTex(tAnvilErr, px + 65, py + 45, 28, 21, 0, 0, 28, 21, 0xFFFFFFFF);
        }
        float ox = px + 97, oy = py + 47;
        drawItem(out, ox + 1, oy + 1, 16);
        if (mx >= ox && mx <= ox + 18 && my >= oy && my <= oy + 18) {
            rect(ox + 1, oy + 1, 16, 16, 0x60FFFFFF);
            if (out != null) setTooltip(out.tooltipText());
            if (lClick && out != null) {
                boolean took = false;
                if (shift) took = p.canFit(out) && p.addItem(out.copy());
                else if (Item.empty(p.cursor)) { p.cursor = out.copy(); took = true; }
                else if (p.cursor.same(out) && p.cursor.count + out.count <= p.cursor.max()) { p.cursor.count += out.count; took = true; }
                if (took) {
                    if (!Item.empty(smithingIn[0])) game.world.progress.trim(smithingIn[0].id);
                    for (int i = 0; i < 3; i++) {
                        if (smithingIn[i] != null && --smithingIn[i].count <= 0) smithingIn[i] = null;
                    }
                    Audio.anvilUse(p.x, p.y, p.z);
                    p.onSelectChanged();
                }
            }
        }
        Font.draw("Инвентарь", px + 8, py + 72, 1f, 0xFF404040, false);
        drawPlayerInvSlots(p, px + 7, py + 83, lClick, rClick, shift, smithingIn, 0, 3, false, false);
        handleOutsideDrop(game, px, py, pw, ph, lClick);
    }

    static Item.Stack computeSmithingOutput(Item.Stack tmpl, Item.Stack base, Item.Stack add) {
        if (Item.empty(tmpl) || Item.empty(base) || Item.empty(add)) return null;
        if (tmpl.id == Item.NETHERITE_UPGRADE_TEMPLATE && add.id == Item.NETHERITE_INGOT) {
            int nid = netheriteUpgradeFor(base.id);
            if (nid <= 0) return null;
            Item.Stack out = base.withCount(1);
            out.id = nid;
            return out;
        }
        if (((tmpl.id >= Item.COAST_TRIM && tmpl.id <= Item.BOLT_TRIM) || (tmpl.id>=Variants.EXTRA_TRIM && tmpl.id<Variants.EXTRA_TRIM+4)) && Item.isArmor(base.id) && isTrimMaterial(add.id)) {
            Item.Stack out = base.withCount(1);
            if (out.customName == null || out.customName.isEmpty()) {
                out.customName = Item.name[base.id] + " [" + Item.name[tmpl.id].replace("Отделка: ", "") + "]";
            }
            return out;
        }
        return null;
    }

    private static int netheriteUpgradeFor(int id) {
        if (id == Item.tool(4, Item.TT_SWORD)) return Item.NETHERITE_SWORD;
        if (id == Item.tool(4, Item.TT_PICK)) return Item.NETHERITE_PICKAXE;
        if (id == Item.tool(4, Item.TT_AXE)) return Item.NETHERITE_AXE;
        if (id == Item.tool(4, Item.TT_SHOVEL)) return Item.NETHERITE_SHOVEL;
        if (id == Item.tool(4, Item.TT_HOE)) return Item.NETHERITE_HOE;
        if (id == Item.armor(4, Item.AS_HELMET)) return Item.NETHERITE_HELMET;
        if (id == Item.armor(4, Item.AS_CHEST)) return Item.NETHERITE_CHESTPLATE;
        if (id == Item.armor(4, Item.AS_LEGS)) return Item.NETHERITE_LEGGINGS;
        if (id == Item.armor(4, Item.AS_BOOTS)) return Item.NETHERITE_BOOTS;
        return 0;
    }

    private static boolean isTrimMaterial(int id) {
        return id == Item.IRON_INGOT || id == Item.COPPER_INGOT || id == Item.GOLD_INGOT
                || id == Item.LAPIS || id == Item.EMERALD || id == Item.DIAMOND
                || id == Item.NETHERITE_INGOT || id == Item.REDSTONE
                || id == Item.AMETHYST_SHARD || id == Item.QUARTZ;
    }

    private void render27SlotPanel(Game game, Item.Stack[] slots, String title, boolean lClick, boolean rClick, boolean shift, boolean forbidShulker) {
        Player p = game.player;
        float pw = 176, ph = 167, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        drawTex(tChest, px, py, 176, 71, 0, 0, 176, 71, 0xFFFFFFFF);
        drawTex(tChest, px, py + 71, 176, 96, 0, 126, 176, 96, 0xFFFFFFFF);
        Font.draw(title, px + 8, py + 6, 1f, 0xFF404040, false);
        for (int i = 0; i < 27; i++) {
            slotInteract(p, slots, i, "ch_" + i, px + 7 + (i % 9) * 18, py + 17 + (i / 9) * 18, lClick, rClick, shift, p.inv, 0, 36, forbidShulker ? -3 : -1, false);
        }
        Font.draw("Инвентарь", px + 8, py + 73, 1f, 0xFF404040, false);
        drawPlayerInvSlots(p, px + 7, py + 84, lClick, rClick, shift, slots, 0, 27, false, false);
        handleOutsideDrop(game, px, py, pw, ph, lClick);
    }

    private static int countPotions(Item.Stack[] bottles) {
        int n=0;
        for (var b:bottles) if(!Item.empty(b) && Item.isPotion(b.id)) n+=b.count;
        return n;
    }

    private void renderBrewingPanel(Game game, boolean lClick, boolean rClick, boolean shift) {
        Player p = game.player;
        float pw = 176, ph = 166, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        if (tBrewing != null) drawTex(tBrewing, px, py, pw, ph, 0, 0, 176, 166, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);
        Font.drawCentered("Зельеварка", px + pw * 0.5f, py + 6, 1f, 0xFF404040, false);

        brewingSlotsBuf[0] = openBrewing.fuelSlot;
        brewingSlotsBuf[1] = openBrewing.ingredient;
        slotInteract(p, brewingSlotsBuf, 0, "br_f", px + 16, py + 16, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, brewingSlotsBuf, 1, "br_i", px + 78, py + 16, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        openBrewing.fuelSlot = brewingSlotsBuf[0]; openBrewing.ingredient = brewingSlotsBuf[1];

        int potionsBefore = countPotions(openBrewing.bottles);
        slotInteract(p, openBrewing.bottles, 0, "br_b0", px + 55, py + 50, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, openBrewing.bottles, 1, "br_b1", px + 78, py + 57, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, openBrewing.bottles, 2, "br_b2", px + 101, py + 50, lClick, rClick, shift, p.inv, 0, 36, -1, false);

        if (countPotions(openBrewing.bottles)<potionsBefore) game.world.grantAdvancement("brew_potion");
        if (openBrewing.fuel > 0 && tBrewFuel != null) {
            float fw = 18f * Math.min(1f, openBrewing.fuel / 20f);
            drawTex(tBrewFuel, px + 60, py + 44, fw, 4, 0, 0, fw, 4, 0xFFFFFFFF);
        }
        if (openBrewing.brewTime > 0) {
            float prog = 1f - openBrewing.brewTime / (float) World.BrewingStandData.BREW_MAX;
            if (tBrewProg != null) {
                float phh = 28f * prog;
                drawTex(tBrewProg, px + 97, py + 16, 9, phh, 0, 0, 9, phh, 0xFFFFFFFF);
            }
            if (tBrewBubbles != null) {
                float bh = (29f * ((World.BrewingStandData.BREW_MAX - openBrewing.brewTime) % 28)) / 28f;
                drawTex(tBrewBubbles, px + 63, py + 14 + (29f - bh), 12, bh, 0, 29f - bh, 12, bh, 0xFFFFFFFF);
            }
        }
        Font.draw("Инвентарь", px + 8, py + 72, 1f, 0xFF404040, false);
        drawPlayerInvSlots(p, px + 7, py + 83, lClick, rClick, shift, null, 0, 0, false, false);
        openBrewing.fuelSlot = brewingSlotsBuf[0]; openBrewing.ingredient = brewingSlotsBuf[1];
        handleOutsideDrop(game, px, py, pw, ph, lClick);
    }

    private void renderGrindstonePanel(Game game, boolean lClick, boolean rClick, boolean shift) {
        Player p = game.player;
        float pw = 176, ph = 166, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        if (tGrindstone != null) drawTex(tGrindstone, px, py, pw, ph, 0, 0, 176, 166, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);
        Font.draw("Точило", px + 8, py + 6, 1f, 0xFF404040, false);

        slotInteract(p, grindIn, 0, "gr_0", px + 48, py + 18, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, grindIn, 1, "gr_1", px + 48, py + 39, lClick, rClick, shift, p.inv, 0, 36, -1, false);

        Item.Stack out = computeGrindstoneOutput();
        if (out == null && (!Item.empty(grindIn[0]) || !Item.empty(grindIn[1])) && tGrindErr != null) {
            drawTex(tGrindErr, px + 92, py + 31, 28, 21, 0, 0, 28, 21, 0xFFFFFFFF);
        }
        float ox = px + 128, oy = py + 33;
        drawItem(out, ox + 1, oy + 1, 16);
        if (mx >= ox && mx <= ox + 18 && my >= oy && my <= oy + 18) {
            rect(ox + 1, oy + 1, 16, 16, 0x60FFFFFF);
            if (out != null) { hoverTooltip = Item.name[out.id]; tooltipX = mx; tooltipY = my; }
            if (lClick && out != null) {
                boolean took = false;
                if (shift) { took = p.addItem(out.copy()); }
                else if (Item.empty(p.cursor)) { p.cursor = out.copy(); took = true; }
                if (took) {
                    if (out.id == Item.BOOK) p.addXp(5f);
                    grindIn[0] = null; grindIn[1] = null;
                    Audio.grindstone(p.x, p.y, p.z);
                }
            }
        }
        Font.draw("Инвентарь", px + 8, py + 72, 1f, 0xFF404040, false);
        drawPlayerInvSlots(p, px + 7, py + 83, lClick, rClick, shift, grindIn, 0, 2, false, false);
        handleOutsideDrop(game, px, py, pw, ph, lClick);
    }

    private Item.Stack computeGrindstoneOutput() {
        Item.Stack a = grindIn[0], b = grindIn[1];
        if (!Item.empty(a) && Item.empty(b)) {
            if (a.id == Item.ENCHANTED_BOOK) return new Item.Stack(Item.BOOK, 1);
            if (a.hasEnchants()) {
                Item.Stack out = a.copy();
                if (out.clearNonCurseEnchants()) return out;
            }
            return null;
        }
        if (!Item.empty(b) && Item.empty(a)) {
            if (b.id == Item.ENCHANTED_BOOK) return new Item.Stack(Item.BOOK, 1);
            if (b.hasEnchants()) {
                Item.Stack out = b.copy();
                if (out.clearNonCurseEnchants()) return out;
            }
            return null;
        }
        if (!Item.empty(a) && !Item.empty(b) && a.id == b.id && Item.maxDamage[a.id] > 0) {
            int maxD = Item.maxDamage[a.id];
            int rem1 = Math.max(0, maxD - a.damage);
            int rem2 = Math.max(0, maxD - b.damage);
            int newRem = Math.min(maxD, rem1 + rem2 + Math.max(1, maxD * 5 / 100));
            Item.Stack out = a.copy();
            out.damage = Math.max(0, maxD - newRem);
            out.clearNonCurseEnchants();
            if (b.enchants != null) {
                for (Map.Entry<String, Integer> e : b.enchants.entrySet()) {
                    Enchantments.Def d = Enchantments.get(e.getKey());
                    if (d != null && d.curse) out.setEnchant(e.getKey(), Math.max(out.getEnchant(e.getKey()), e.getValue()));
                }
            }
            return out;
        }
        return null;
    }

    public void openEnchantingTable(int x, int y, int z) {
        openEnchX = x; openEnchY = y; openEnchZ = z;
        Arrays.fill(enchSlotLevels, 0);
        Arrays.fill(enchPreview, null);
    }

    private void updateEnchantOffers(World world) {
        Item.Stack item = enchSlots[0];
        if (!Enchantments.isEnchantableOnTable(item)) {
            Arrays.fill(enchSlotLevels, 0);
            Arrays.fill(enchPreview, null);
            return;
        }
        int shelves = Enchantments.countBookshelves(world, openEnchX, openEnchY, openEnchZ);
        Random r = new Random(enchSeed ^ ((long) item.id * 0x9E3779B97F4A7C15L));
        int[] lvls = Enchantments.computeSlotLevels(r, shelves);
        for (int i = 0; i < 3; i++) {
            enchSlotLevels[i] = lvls[i];
            enchPreview[i] = Enchantments.rollEnchantments(new Random(enchSeed ^ (i * 0x517CC1B727220A95L) ^ item.id), item.id, lvls[i]);
            if (enchPreview[i].isEmpty()) enchSlotLevels[i] = 0;
        }
    }

    private void renderEnchantingPanel(Game game, boolean lClick, boolean rClick, boolean shift) {
        Player p = game.player;
        float pw = 176, ph = 166, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        if (tEnchant != null) drawTex(tEnchant, px, py, pw, ph, 0, 0, 176, 166, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);
        Font.draw("Чародейский стол", px + 8, py + 6, 1f, 0xFF404040, false);

        int prevId = Item.empty(enchSlots[0]) ? 0 : enchSlots[0].id;
        boolean prevEnch = !Item.empty(enchSlots[0]) && enchSlots[0].hasEnchants();
        slotInteract(p, enchSlots, 0, "enc_0", px + 14, py + 46, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, enchSlots, 1, "enc_1", px + 34, py + 46, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        int curId = Item.empty(enchSlots[0]) ? 0 : enchSlots[0].id;
        boolean curEnch = !Item.empty(enchSlots[0]) && enchSlots[0].hasEnchants();
        if (curId != prevId || curEnch != prevEnch || (curId > 0 && !curEnch && enchSlotLevels[0] == 0)) {
            updateEnchantOffers(game.world);
        }

        boolean creative = (game.world != null && game.world.gameMode == 1);
        int lapisCnt = (!Item.empty(enchSlots[1]) && enchSlots[1].id == Item.LAPIS) ? enchSlots[1].count : 0;
        for (int i = 0; i < 3; i++) {
            float bx = px + 60, by = py + 14 + i * 19, bw = 108, bh = 19;
            int reqLvl = enchSlotLevels[i];
            int costLvl = i + 1;
            boolean hasItem = reqLvl > 0 && enchPreview[i] != null && !enchPreview[i].isEmpty();
            boolean affordable = hasItem && (creative || (p.xpLevel >= reqLvl && lapisCnt >= costLvl));
            boolean hov = mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
            Textures.Tex bg = !affordable ? tEnchSlotDis : (hov ? tEnchSlotHov : tEnchSlot);
            if (bg != null) drawTex(bg, bx, by, bw, bh, 0, 0, 108, 19, 0xFFFFFFFF);
            else rect(bx, by, bw, bh, affordable ? (hov ? 0xFF7B6B58 : 0xFF5D5040) : 0xFF3A3026);
            Textures.Tex lt = affordable ? tEnchLvl[i] : tEnchLvlDis[i];
            if (lt != null) drawTex(lt, bx + 1, by + 1, 16, 16, 0, 0, 16, 16, 0xFFFFFFFF);

            if (hasItem) {
                Enchantments.Roll r0 = enchPreview[i].get(0);
                String hint = Enchantments.tooltipLine(r0.id, r0.level) + (enchPreview[i].size() > 1 ? "..." : "");
                Font.draw(hint, bx + 19, by + 4, 0.85f, affordable ? 0xFFECE5B8 : 0xFF685E4A, false);
                String reqStr = String.valueOf(reqLvl);
                Font.draw(reqStr, bx + bw - Font.width(reqStr, 1f) - 3, by + 9, 1f, affordable ? 0xFF80FF20 : 0xFF407F10, true);
                if (hov) {
                    setTooltip(Enchantments.tooltipLine(r0.id, r0.level) + "?\n\u00a77Требуется: " + costLvl + " ур. + " + costLvl + " лазурита");
                    if (lClick && affordable && Item.empty(p.cursor)) {
                        Item.Stack enchanted = (enchSlots[0].id == Item.BOOK) ? new Item.Stack(Item.ENCHANTED_BOOK, 1) : enchSlots[0].withCount(1);
                        for (Enchantments.Roll rl : enchPreview[i]) enchanted.setEnchant(rl.id, rl.level);
                        game.world.grantAdvancement("enchant_item");
                        if (--enchSlots[0].count <= 0) enchSlots[0] = null;
                        if (enchSlots[0] == null) enchSlots[0] = enchanted;
                        else if (!p.addItem(enchanted)) game.entities.spawnDrop(p.x, p.y + 1, p.z, enchanted);
                        if (!creative) {
                            p.xpLevel = Math.max(0, p.xpLevel - costLvl);
                            if (enchSlots[1] != null) {
                                enchSlots[1].count -= costLvl;
                                if (enchSlots[1].count <= 0) enchSlots[1] = null;
                            }
                        }
                        enchSeed = System.nanoTime() ^ ((long) p.xpLevel * 31L);
                        Arrays.fill(enchSlotLevels, 0);
                        Arrays.fill(enchPreview, null);
                        Audio.levelUp();
                    }
                }
            }
        }
        Font.draw("Инвентарь", px + 8, py + 72, 1f, 0xFF404040, false);
        drawPlayerInvSlots(p, px + 7, py + 83, lClick, rClick, shift, enchSlots, 0, 2, false, false);
        handleOutsideDrop(game, px, py, pw, ph, lClick);
    }

    public void openAnvil(int x, int y, int z) {
        openAnvilX = x; openAnvilY = y; openAnvilZ = z;
        anvilRename = "";
        lastAnvilTarget = null;
    }

    private void renderAnvilPanel(Game game, boolean lClick, boolean rClick, boolean shift) {
        Player p = game.player;
        float pw = 176, ph = 166, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        if (tAnvil != null) drawTex(tAnvil, px, py, pw, ph, 0, 0, 176, 166, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);
        Font.draw("Ремонт и переименование", px + 59, py + 6, 0.9f, 0xFF404040, false);

        slotInteract(p, anvilIn, 0, "an_0", px + 26, py + 46, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, anvilIn, 1, "an_1", px + 75, py + 46, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        if (anvilIn[0] != lastAnvilTarget) {
            lastAnvilTarget = anvilIn[0];
            anvilRename = !Item.empty(anvilIn[0]) ? anvilIn[0].displayName() : "";
        }

        boolean hasTarget = !Item.empty(anvilIn[0]);
        Textures.Tex tf = hasTarget ? tAnvilText : tAnvilTextDis;
        if (tf != null) drawTex(tf, px + 59, py + 20, 110, 16, 0, 0, 110, 16, 0xFFFFFFFF);
        else rect(px + 59, py + 20, 110, 16, hasTarget ? 0xFF1A1A1A : 0xFF555555);
        if (hasTarget) {
            String disp = anvilRename + ((((int) (glfwGetTime() * 2)) & 1) == 0 ? "_" : "");
            Font.draw(disp, px + 63, py + 24, 0.9f, 0xFFFFFFFF, true);
        }

        boolean creative = (game.world != null && game.world.gameMode == 1);
        Enchantments.AnvilResult ar = Enchantments.computeAnvil(anvilIn[0], anvilIn[1], anvilRename, creative);
        if (ar.tooExpensive || (!Item.empty(anvilIn[0]) && !Item.empty(anvilIn[1]) && ar.output == null)) {
            if (tAnvilErr != null) drawTex(tAnvilErr, px + 99, py + 45, 28, 21, 0, 0, 28, 21, 0xFFFFFFFF);
        }

        boolean canTake = ar.output != null && !ar.tooExpensive && (creative || p.xpLevel >= ar.cost);
        float ox = px + 133, oy = py + 46;
        drawItem(ar.output, ox + 1, oy + 1, 16);
        if (mx >= ox && mx <= ox + 18 && my >= oy && my <= oy + 18) {
            rect(ox + 1, oy + 1, 16, 16, 0x60FFFFFF);
            if (ar.output != null) setTooltip(ar.output.tooltipText());
            if (lClick && canTake) {
                boolean took = false;
                if (shift) { took = p.canFit(ar.output) && p.addItem(ar.output.copy()); }
                else if (Item.empty(p.cursor)) { p.cursor = ar.output.copy(); took = true; }
                if (took) {
                    if (!creative) p.xpLevel = Math.max(0, p.xpLevel - ar.cost);
                    anvilIn[0] = null;
                    lastAnvilTarget = null;
                    if (ar.materialConsumed > 0 && anvilIn[1] != null) {
                        anvilIn[1].count -= ar.materialConsumed;
                        if (anvilIn[1].count <= 0) anvilIn[1] = null;
                    } else if (ar.sacrificeConsumed) {
                        anvilIn[1] = null;
                    }
                    anvilRename = "";
                    if (game.world != null) {
                        int b = game.world.getBlock(openAnvilX, openAnvilY, openAnvilZ);
                        if (Block.isAnvil(b) && Math.random() < 0.12 && game.world.gameMode != 1) {
                            int deg = Block.degradeAnvil(b);
                            int meta = game.world.getMeta(openAnvilX, openAnvilY, openAnvilZ);
                            if (deg == 0) {
                                game.world.setBlock(openAnvilX, openAnvilY, openAnvilZ, Block.AIR, 0, true);
                                Audio.anvilDestroy(openAnvilX + 0.5, openAnvilY + 0.5, openAnvilZ + 0.5);
                                closeContainer(game);
                                game.resumeGame();
                                return;
                            } else {
                                game.world.setBlock(openAnvilX, openAnvilY, openAnvilZ, deg, meta, true);
                                Audio.anvilUse(openAnvilX + 0.5, openAnvilY + 0.5, openAnvilZ + 0.5);
                            }
                        } else {
                            Audio.anvilUse(openAnvilX + 0.5, openAnvilY + 0.5, openAnvilZ + 0.5);
                        }
                    }
                }
            }
        }

        if (ar.tooExpensive) {
            String msg = "Слишком дорого!";
            Font.draw(msg, px + 168 - Font.width(msg, 0.9f), py + 69, 0.9f, 0xFFFF6060, true);
        } else if (ar.output != null) {
            String msg = "Стоимость: " + ar.cost;
            Font.draw(msg, px + 168 - Font.width(msg, 0.9f), py + 69, 0.9f, canTake ? 0xFF80FF20 : 0xFFFF6060, true);
        }
        Font.draw("Инвентарь", px + 8, py + 72, 1f, 0xFF404040, false);
        drawPlayerInvSlots(p, px + 7, py + 83, lClick, rClick, shift, anvilIn, 0, 2, false, false);
        handleOutsideDrop(game, px, py, pw, ph, lClick);
    }

    public boolean handleAnvilInput(Game game, Input.Ev ev) {
        if (ev.type == 1 && !Item.empty(anvilIn[0])) {
            char c = (char) ev.code;
            if (c >= 32 && anvilRename.length() < 35) anvilRename += c;
            return true;
        } else if (ev.type == 0) {
            if (ev.code == GLFW_KEY_ESCAPE) { closeContainer(game); game.resumeGame(); return true; }
            if (ev.code == GLFW_KEY_BACKSPACE && !Item.empty(anvilIn[0])) {
                if (!anvilRename.isEmpty()) anvilRename = anvilRename.substring(0, anvilRename.length() - 1);
                return true;
            }
            if (!Item.empty(anvilIn[0]) && ev.code == Settings.keyInventory) {
                return true; // Let 'E' be typed when renaming an item
            }
        }
        return false;
    }

    private void renderStonecutterPanel(Game game, boolean lClick, boolean rClick, boolean shift) {
        Player p = game.player;
        float pw = 176, ph = 166, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        if (tStonecutter != null) drawTex(tStonecutter, px, py, pw, ph, 0, 0, 176, 166, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);
        Font.draw("Камнерез", px + 8, py + 6, 1f, 0xFF404040, false);

        slotInteract(p, stonecutterIn, 0, "sc_in", px + 19, py + 32, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        int curId = Item.empty(stonecutterIn[0]) ? 0 : stonecutterIn[0].id;
        if (curId != lastStonecutterId) {
            lastStonecutterId = curId;
            stonecutterSel = -1;
            stonecutterScroll = 0;
        }

        int[][] recs = curId > 0 ? Recipes.stonecut.get(curId) : null;
        if (!Input.buttons[GLFW_MOUSE_BUTTON_LEFT]) draggingScScroll = false;
        int totalRows = recs != null ? (recs.length + 3) / 4 : 0;
        int maxSc = Math.max(0, totalRows - 3);
        if (Input.scroll != 0 && maxSc > 0) stonecutterScroll -= (int) Math.signum(Input.scroll);
        stonecutterScroll = Math.max(0, Math.min(maxSc, stonecutterScroll));

        if (recs != null) {
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 4; c++) {
                    int ri = (stonecutterScroll + r) * 4 + c;
                    if (ri >= recs.length) break;
                    float bx = px + 52 + c * 16, by = py + 14 + r * 18;
                    boolean hov = mx >= bx && mx <= bx + 16 && my >= by && my <= by + 18;
                    boolean sel = (ri == stonecutterSel);
                    Textures.Tex btn = sel ? tScRecSel : (hov ? tScRecHov : tScRec);
                    if (btn != null) drawTex(btn, bx, by, 16, 18, 0, 0, 16, 18, 0xFFFFFFFF);
                    else rect(bx, by, 16, 18, sel ? 0xFF686868 : 0xFFA0A0A0);
                    drawItem(new Item.Stack(recs[ri][0], recs[ri][1]), bx, by + 1, 16);
                    if (hov) {
                        hoverTooltip = Item.name[recs[ri][0]]; tooltipX = mx; tooltipY = my;
                        if (lClick) { stonecutterSel = ri; Audio.click(); }
                    }
                }
            }
        }
        // Scrollbar
        float sbx = px + 119, sby = py + 15, sbh = 54;
        if (maxSc > 0 && mx >= sbx && mx <= sbx + 12 && my >= sby && my <= sby + sbh && lClick) draggingScScroll = true;
        if (draggingScScroll && maxSc > 0) stonecutterScroll = Math.round(Math.max(0f, Math.min(1f, (my - sby - 7.5f) / (sbh - 15f))) * maxSc);
        float thumbY = sby + (maxSc > 0 ? (sbh - 15f) * stonecutterScroll / maxSc : 0f);
        Textures.Tex sbT = maxSc > 0 ? tScScroll : tScScrollDis;
        if (sbT != null) drawTex(sbT, sbx, thumbY, 12, 15, 0, 0, 12, 15, 0xFFFFFFFF);

        Item.Stack out = (recs != null && stonecutterSel >= 0 && stonecutterSel < recs.length)
                ? new Item.Stack(recs[stonecutterSel][0], recs[stonecutterSel][1]) : null;
        float ox = px + 142, oy = py + 32;
        drawItem(out, ox + 1, oy + 1, 16);
        if (mx >= ox && mx <= ox + 18 && my >= oy && my <= oy + 18) {
            rect(ox + 1, oy + 1, 16, 16, 0x60FFFFFF);
            if (out != null) { hoverTooltip = Item.name[out.id]; tooltipX = mx; tooltipY = my; }
            if ((lClick || rClick) && out != null && !Item.empty(stonecutterIn[0])) {
                if (shift) {
                    int safety = 64;
                    boolean crafted = false;
                    while (safety-- > 0 && !Item.empty(stonecutterIn[0]) && p.canFit(out) && p.addItem(out.copy())) {
                        crafted = true;
                        if (--stonecutterIn[0].count <= 0) stonecutterIn[0] = null;
                    }
                    if (crafted) Audio.stonecutter(p.x, p.y, p.z);
                } else if (Item.empty(p.cursor) || (p.cursor.same(out) && p.cursor.count + out.count <= p.cursor.max())) {
                    if (Item.empty(p.cursor)) p.cursor = out.copy();
                    else p.cursor.count += out.count;
                    if (--stonecutterIn[0].count <= 0) stonecutterIn[0] = null;
                    Audio.stonecutter(p.x, p.y, p.z);
                }
            }
        }
        Font.draw("Инвентарь", px + 8, py + 72, 1f, 0xFF404040, false);
        drawPlayerInvSlots(p, px + 7, py + 83, lClick, rClick, shift, stonecutterIn, 0, 1, false, false);
        handleOutsideDrop(game, px, py, pw, ph, lClick);
    }

    private void renderSignPanel(Game game, boolean lClick) {
        float pw = 160, ph = 112, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f) - 10;
        Font.drawCentered("Редактировать текст таблички", gw * 0.5f, py - 14, 1f, 0xFFFFFFFF, true);
        int woodTile = Block.tex[Block.OAK_PLANKS][1];
        tile(woodTile, px, py, pw, 62, 0xFFFFFFFF);
        rect(px, py, pw, 2, 0xFF553A1E); rect(px, py + 60, pw, 2, 0xFF553A1E);
        rect(px, py, 2, 62, 0xFF553A1E); rect(px + pw - 2, py, 2, 62, 0xFF553A1E);
        for (int i = 0; i < 4; i++) {
            float ly = py + 8 + i * 13;
            if (lClick && mx >= px && mx <= px + pw && my >= ly - 2 && my <= ly + 10) { signLine = i; Audio.click(); }
            String ln = openSign.lines[i] != null ? openSign.lines[i] : "";
            String disp = (i == signLine) ? ("> " + ln + ((((int) (glfwGetTime() * 2)) & 1) == 0 ? "_" : " ") + " <") : ln;
            Font.drawCentered(disp, px + pw * 0.5f, ly, 1f, 0xFF18100A, false);
        }
        if (mcButton(Lang.t("done"), px + 20, py + 76, 120, 20, lClick)) {
            closeContainer(game);
            game.resumeGame();
        }
    }

    public void handleSignInput(Game game, Input.Ev ev) {
        if (openSign == null) return;
        if (ev.type == 1) {
            char c = (char) ev.code;
            String cur = openSign.lines[signLine] != null ? openSign.lines[signLine] : "";
            if (c >= 32 && cur.length() < 16) openSign.lines[signLine] = cur + c;
        } else if (ev.type == 0) {
            if (ev.code == GLFW_KEY_ESCAPE) { closeContainer(game); game.resumeGame(); }
            else if (ev.code == GLFW_KEY_BACKSPACE) {
                String cur = openSign.lines[signLine];
                if (cur != null && !cur.isEmpty()) openSign.lines[signLine] = cur.substring(0, cur.length() - 1);
            } else if (ev.code == GLFW_KEY_UP) signLine = (signLine + 3) & 3;
            else if (ev.code == GLFW_KEY_DOWN) signLine = (signLine + 1) & 3;
            else if (ev.code == GLFW_KEY_ENTER) {
                if (signLine < 3) signLine++;
                else { closeContainer(game); game.resumeGame(); }
            }
        }
    }

    private List<String> wrapBookLines(String text, float maxW) {
        ArrayList<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) { lines.add(""); return lines; }
        String[] paras = text.split("\n", -1);
        for (String para : paras) {
            if (para.isEmpty()) { lines.add(""); continue; }
            StringBuilder cur = new StringBuilder();
            for (int i = 0; i < para.length(); i++) {
                char ch = para.charAt(i);
                cur.append(ch);
                if (Font.width(cur.toString(), 1f) > maxW && cur.length() > 1) {
                    int sp = cur.lastIndexOf(" ", cur.length() - 2);
                    if (sp > 0) {
                        lines.add(cur.substring(0, sp));
                        String rest = cur.substring(sp + 1);
                        cur.setLength(0);
                        cur.append(rest);
                    } else {
                        char last = cur.charAt(cur.length() - 1);
                        cur.setLength(cur.length() - 1);
                        lines.add(cur.toString());
                        cur.setLength(0);
                        cur.append(last);
                    }
                }
            }
            lines.add(cur.toString());
        }
        return lines;
    }

    private boolean drawBookArrow(float x, float y, boolean next, boolean lClick) {
        boolean hov = mx >= x && mx <= x + 18 && my >= y && my <= y + 10;
        if (tBook != null) {
            float u = hov ? 26 : 3;
            float v = next ? 194 : 207;
            drawTex(tBook, x, y, 18, 10, u, v, 18, 10, 0xFFFFFFFF);
        } else {
            rect(x, y, 18, 10, hov ? 0xFFC5A87A : 0xFFB09060);
            Font.drawCentered(next ? ">" : "<", x + 9, y + 1, 1f, 0xFF28180C, false);
        }
        return hov && lClick;
    }

    public boolean openBook(Player p, boolean offhand) {
        Item.Stack st = offhand ? p.offhand[0] : p.inv[p.selected];
        if (Item.empty(st) || (st.id != Item.WRITABLE_BOOK && st.id != Item.WRITTEN_BOOK)) return false;
        openBookStack = st;
        openBookOffhand = offhand;
        openBookSlot = offhand ? -1 : p.selected;
        bookEditable = (st.id == Item.WRITABLE_BOOK);
        bookSigning = false;
        bookSignTitle = "";
        bookPage = 0;
        bookPagesEdit.clear();
        if (st.bookPages != null && !st.bookPages.isEmpty()) {
            bookPagesEdit.addAll(st.bookPages);
        } else {
            bookPagesEdit.add("");
        }
        return true;
    }

    public void saveOpenBook(Player p, boolean sign) {
        if (openBookStack == null) return;
        ArrayList<String> trimmed = new ArrayList<>(bookPagesEdit);
        while (trimmed.size() > 1 && (trimmed.get(trimmed.size() - 1) == null || trimmed.get(trimmed.size() - 1).isEmpty())) {
            trimmed.remove(trimmed.size() - 1);
        }
        if (trimmed.isEmpty()) trimmed.add("");
        if (sign && bookEditable) {
            Item.Stack signed = new Item.Stack(Item.WRITTEN_BOOK, 1);
            String title = bookSignTitle != null ? bookSignTitle.trim() : "";
            signed.bookTitle = title.isEmpty() ? "Без названия" : title;
            signed.bookAuthor = Settings.safePlayerName();
            signed.bookPages = trimmed;
            if (openBookOffhand) p.offhand[0] = signed;
            else if (openBookSlot >= 0 && openBookSlot < p.inv.length) p.inv[openBookSlot] = signed;
            p.onSelectChanged();
        } else if (bookEditable) {
            openBookStack.bookPages = trimmed;
        }
    }

    private void renderBookPanel(Game game, boolean lClick) {
        float pw = 146, ph = 180, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f) - 10;
        if (tBook != null) drawTex(tBook, px, py, pw, ph, 20, 1, 146, 180, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);

        if (bookSigning && bookEditable) {
            Font.drawCentered("Введите название книги:", px + pw * 0.5f, py + 34, 1f, 0xFF202020, false);
            String cursor = ((((int) (glfwGetTime() * 2.5)) & 1) == 0) ? "_" : "";
            String dispTitle = (bookSignTitle != null ? bookSignTitle : "") + cursor;
            Font.drawCentered(dispTitle, px + pw * 0.5f, py + 52, 1f, 0xFF000000, false);
            Font.drawCentered("Автор: " + Settings.safePlayerName(), px + pw * 0.5f, py + 68, 1f, 0xFF555555, false);
            List<String> warn = wrapBookLines("Внимание! После подписания книгу нельзя будет редактировать.", 112f);
            for (int i = 0; i < warn.size(); i++) {
                Font.drawCentered(warn.get(i), px + pw * 0.5f, py + 92 + i * 10, 1f, 0xFF662222, false);
            }
            boolean hasTitle = bookSignTitle != null && !bookSignTitle.trim().isEmpty();
            if (mcButton("Подписать и закрыть", px - 28, py + ph + 6, 126, 20, lClick, hasTitle)) {
                saveOpenBook(game.player, true);
                Audio.bookPut(game.player.x, game.player.eyeY(), game.player.z);
                closeContainer(game);
                game.resumeGame();
                return;
            }
            if (mcButton("Отмена", px + 102, py + ph + 6, 72, 20, lClick)) {
                bookSigning = false;
                return;
            }
            return;
        }

        if (bookPagesEdit.isEmpty()) bookPagesEdit.add("");
        if (bookPage < 0) bookPage = 0;
        if (bookPage >= bookPagesEdit.size()) bookPage = bookPagesEdit.size() - 1;

        String pageCounter = "Стр. " + (bookPage + 1) + " из " + bookPagesEdit.size();
        Font.draw(pageCounter, px + pw - 16 - Font.width(pageCounter, 1f), py + 16, 1f, 0xFF584838, false);
        if (!bookEditable && openBookStack != null) {
            String title = openBookStack.displayName();
            if (title != null && !title.isEmpty()) {
                Font.drawCentered(title, gw * 0.5f, py - 14, 1f, 0xFFFFFFFF, true);
            }
        }

        String raw = bookPagesEdit.get(bookPage);
        if (raw == null) raw = "";
        String show = bookEditable
                ? (raw + ((((int) (glfwGetTime() * 2.5)) & 1) == 0 ? "_" : ""))
                : (raw.isEmpty() && bookPagesEdit.size() == 1 ? "(Пустая книга)" : raw);
        List<String> lines = wrapBookLines(show, 114f);
        int maxLines = 13;
        int col = (!bookEditable && raw.isEmpty() && bookPagesEdit.size() == 1) ? 0xFF776655 : 0xFF14100C;
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            Font.draw(lines.get(i), px + 16, py + 30 + i * 10, 1f, col, false);
        }

        if (bookPage > 0 && drawBookArrow(px + 22, py + 157, false, lClick)) {
            bookPage--;
            Audio.bookFlip(game.player.x, game.player.eyeY(), game.player.z);
        }
        boolean canNext = bookEditable ? (bookPage < 99) : (bookPage + 1 < bookPagesEdit.size());
        if (canNext && drawBookArrow(px + 106, py + 157, true, lClick)) {
            bookPage++;
            if (bookPage >= bookPagesEdit.size()) bookPagesEdit.add("");
            Audio.bookFlip(game.player.x, game.player.eyeY(), game.player.z);
        }

        if (bookEditable) {
            if (mcButton("Подписать", px - 14, py + ph + 6, 84, 20, lClick)) {
                bookSigning = true;
                bookSignTitle = "";
                return;
            }
            if (mcButton(Lang.t("done"), px + 76, py + ph + 6, 84, 20, lClick)) {
                saveOpenBook(game.player, false);
                Audio.bookPut(game.player.x, game.player.eyeY(), game.player.z);
                closeContainer(game);
                game.resumeGame();
            }
        } else {
            if (mcButton(Lang.t("done"), px + 13, py + ph + 6, 120, 20, lClick)) {
                closeContainer(game);
                game.resumeGame();
            }
        }
    }

    public void handleBookInput(Game game, Input.Ev ev) {
        if (openBookStack == null) { closeContainer(game); game.resumeGame(); return; }
        if (bookSigning && bookEditable) {
            if (ev.type == 1) {
                char c = (char) ev.code;
                if (c >= 32 && bookSignTitle.length() < 16) bookSignTitle += c;
            } else if (ev.type == 0) {
                if (ev.code == GLFW_KEY_ESCAPE) { bookSigning = false; }
                else if (ev.code == GLFW_KEY_BACKSPACE && !bookSignTitle.isEmpty()) {
                    bookSignTitle = bookSignTitle.substring(0, bookSignTitle.length() - 1);
                } else if (ev.code == GLFW_KEY_ENTER && !bookSignTitle.trim().isEmpty()) {
                    saveOpenBook(game.player, true);
                    Audio.bookPut(game.player.x, game.player.eyeY(), game.player.z);
                    closeContainer(game);
                    game.resumeGame();
                }
            }
            return;
        }
        if (bookPagesEdit.isEmpty()) bookPagesEdit.add("");
        if (bookPage < 0) bookPage = 0;
        if (bookPage >= bookPagesEdit.size()) bookPage = bookPagesEdit.size() - 1;

        if (ev.type == 1 && bookEditable) {
            char c = (char) ev.code;
            String cur = bookPagesEdit.get(bookPage);
            if (cur == null) cur = "";
            if (c >= 32 && cur.length() < 256) {
                String cand = cur + c;
                if (wrapBookLines(cand, 114f).size() <= 13) bookPagesEdit.set(bookPage, cand);
            }
        } else if (ev.type == 0) {
            if (ev.code == GLFW_KEY_ESCAPE) {
                if (bookEditable) saveOpenBook(game.player, false);
                closeContainer(game);
                game.resumeGame();
            } else if (bookEditable && ev.code == GLFW_KEY_BACKSPACE) {
                String cur = bookPagesEdit.get(bookPage);
                if (cur != null && !cur.isEmpty()) bookPagesEdit.set(bookPage, cur.substring(0, cur.length() - 1));
            } else if (bookEditable && ev.code == GLFW_KEY_ENTER) {
                String cur = bookPagesEdit.get(bookPage);
                if (cur == null) cur = "";
                if (cur.length() < 255) {
                    String cand = cur + "\n";
                    if (wrapBookLines(cand, 114f).size() <= 13) bookPagesEdit.set(bookPage, cand);
                }
            } else if (ev.code == GLFW_KEY_PAGE_UP || (!bookEditable && ev.code == GLFW_KEY_LEFT)) {
                if (bookPage > 0) { bookPage--; Audio.bookFlip(game.player.x, game.player.eyeY(), game.player.z); }
            } else if (ev.code == GLFW_KEY_PAGE_DOWN || (!bookEditable && ev.code == GLFW_KEY_RIGHT)) {
                if (bookEditable && bookPage < 99) {
                    bookPage++;
                    if (bookPage >= bookPagesEdit.size()) bookPagesEdit.add("");
                    Audio.bookFlip(game.player.x, game.player.eyeY(), game.player.z);
                } else if (!bookEditable && bookPage + 1 < bookPagesEdit.size()) {
                    bookPage++;
                    Audio.bookFlip(game.player.x, game.player.eyeY(), game.player.z);
                }
            }
        }
    }

    private void renderLecternPanel(Game game, boolean lClick) {
        float pw = 146, ph = 180, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f) - 10;
        if (tBook != null) drawTex(tBook, px, py, pw, ph, 20, 1, 146, 180, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);
        Item.Stack bk = openLectern.book;
        String title = !Item.empty(bk) ? bk.displayName() : "Книга";
        Font.drawCentered(title, gw * 0.5f, py - 14, 1f, 0xFFFFFFFF, true);

        List<String> pages = new ArrayList<>();
        if (!Item.empty(bk) && bk.bookPages != null && !bk.bookPages.isEmpty()) {
            pages.addAll(bk.bookPages);
        } else if (!Item.empty(bk) && bk.id == Item.ENCHANTED_BOOK && bk.hasEnchants()) {
            StringBuilder sb = new StringBuilder("Чары:\n");
            if (bk.enchants != null) {
                for (java.util.Map.Entry<String, Integer> e : bk.enchants.entrySet()) {
                    sb.append("• ").append(Enchantments.tooltipLine(e.getKey(), e.getValue())).append('\n');
                }
            }
            pages.add(sb.toString().trim());
        } else {
            pages.add(!Item.empty(bk) && bk.id == Item.BOOK
                    ? "Обычная книга.\n\nСоздайте Книгу с пером (Книга + Чернильный мешок + Перо), чтобы писать свои записи."
                    : "(Пустая книга)");
        }
        if (openLectern.page < 0) openLectern.page = 0;
        if (openLectern.page >= pages.size()) openLectern.page = pages.size() - 1;

        String pgCounter = "Стр. " + (openLectern.page + 1) + " из " + pages.size();
        Font.draw(pgCounter, px + pw - 16 - Font.width(pgCounter, 1f), py + 16, 1f, 0xFF584838, false);
        if (!Item.empty(bk) && bk.bookAuthor != null && !bk.bookAuthor.isEmpty() && openLectern.page == 0) {
            Font.draw("Автор: " + bk.bookAuthor, px + 16, py + 16, 0.85f, 0xFF705844, false);
        }
        List<String> lines = wrapBookLines(pages.get(openLectern.page), 114f);
        for (int i = 0; i < Math.min(13, lines.size()); i++) {
            Font.draw(lines.get(i), px + 16, py + 30 + i * 10, 1f, 0xFF14100C, false);
        }
        if (openLectern.page > 0 && drawBookArrow(px + 22, py + 157, false, lClick)) {
            openLectern.page--;
            Audio.bookFlip(openLecternX + 0.5, openLecternY + 0.5, openLecternZ + 0.5);
        }
        if (openLectern.page + 1 < pages.size() && drawBookArrow(px + 106, py + 157, true, lClick)) {
            openLectern.page++;
            Audio.bookFlip(openLecternX + 0.5, openLecternY + 0.5, openLecternZ + 0.5);
        }

        if (mcButton("Взять книгу", px - 14, py + ph + 6, 84, 20, lClick)) {
            if (!Item.empty(openLectern.book)) {
                if (!game.player.addItem(openLectern.book.copy())) {
                    game.entities.spawnDrop(openLecternX + 0.5, openLecternY + 1.0, openLecternZ + 0.5, openLectern.book);
                }
                openLectern.book = null;
                int m = game.world.getMeta(openLecternX, openLecternY, openLecternZ);
                game.world.setBlock(openLecternX, openLecternY, openLecternZ, Block.LECTERN, m & ~4, true);
                Audio.bookPut(openLecternX + 0.5, openLecternY + 0.5, openLecternZ + 0.5);
            }
            closeContainer(game);
            game.resumeGame();
        }
        if (mcButton(Lang.t("done"), px + 76, py + ph + 6, 84, 20, lClick)) {
            closeContainer(game);
            game.resumeGame();
        }
    }

    public void openVillagerTrade(Entities.Mob v) {
        tradingVillager = v;
        selectedTrade = 0;
        tradeScroll = 0;
        tradeIn[0] = null;
        tradeIn[1] = null;
    }

    private void renderVillagerTrade(Game game, boolean lClick, boolean rClick, boolean shift) {
        Player p = game.player;
        Entities.Mob v = tradingVillager;
        if (v == null || v.health <= 0 || v.offers == null) { closeContainer(game); game.resumeGame(); return; }

        float pw = 276, ph = 166, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        if (tVillager != null) drawTex(tVillager, px, py, pw, ph, 0, 0, 276, 166, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);

        // Header: Profession + Level & Official Villager XP Bar!
        int lvlIdx = Math.max(0, Math.min(4, v.villagerLevel - 1));
        String title = v.type == MobRegistry.WANDERING_TRADER ? "Странствующий торговец"
                : VillagerTrades.PROF_NAMES[Math.max(0, Math.min(VillagerTrades.PROF_NAMES.length - 1, v.profession))]
                        + " - " + VillagerTrades.LEVEL_NAMES[lvlIdx];
        Font.draw("Предложения", px + 14, py + 6, 1f, 0xFF404040, false);
        Font.drawCentered(title, px + 188, py + 6, 1f, 0xFF404040, false);

        if (tTradeXpBg != null) drawTex(tTradeXpBg, px + 136, py + 16, 102, 5, 0, 0, 102, 5, 0xFFFFFFFF);
        else rect(px + 136, py + 16, 102, 5, 0xFF333333);
        float xpFrac;
        if (v.villagerLevel >= 5) xpFrac = 1f;
        else {
            int curMin = VillagerTrades.LEVEL_XP[v.villagerLevel - 1];
            int nextMin = VillagerTrades.LEVEL_XP[v.villagerLevel];
            xpFrac = Math.max(0f, Math.min(1f, (v.villagerXp - curMin) / (float) Math.max(1, nextMin - curMin)));
        }
        if (xpFrac > 0.005f) {
            float fw = 102f * xpFrac;
            if (tTradeXpCur != null) drawTex(tTradeXpCur, px + 136, py + 16, fw, 5, 0, 0, fw, 5, 0xFFFFFFFF);
            else rect(px + 136, py + 16, fw, 5, 0xFF44DD55);
        }

        // Left Scrollable Trade Offer List (7 visible rows of 88x20)
        List<VillagerTrades.TradeOffer> list = v.offers;
        int visible = 7;
        int maxScroll = Math.max(0, list.size() - visible);
        if (Input.scroll != 0) tradeScroll = Math.max(0, Math.min(maxScroll, tradeScroll - (int) Math.signum(Input.scroll)));
        if (tradeScroll > maxScroll) tradeScroll = maxScroll;
        if (selectedTrade >= list.size()) selectedTrade = Math.max(0, list.size() - 1);

        for (int i = 0; i < visible && (tradeScroll + i) < list.size(); i++) {
            int idx = tradeScroll + i;
            VillagerTrades.TradeOffer off = list.get(idx);
            float rx = px + 5, ry = py + 18 + i * 20, rw = 88, rh = 20;
            boolean sel = (idx == selectedTrade);
            boolean hov = mx >= rx && mx <= rx + rw && my >= ry && my <= ry + rh;
            int bg = sel ? 0xFFA6A6A6 : (hov ? 0xFF949494 : 0xFF7A7A7A);
            rect(rx, ry, rw, rh, 0xFF3A3A3A);
            rect(rx + 1, ry + 1, rw - 2, rh - 2, bg);
            if (sel) rect(rx, ry, rw, 1, 0xFFFFFFFF);

            int effA = effectiveTradeCost(p, v, off);
            drawItem(new Item.Stack(off.buyAId, effA), rx + 4, ry + 2, 16);
            if (effA < off.buyACount) {
                Font.draw("-" + (off.buyACount - effA), rx + 21, ry + 11, 0.72f, 0xFF55FF55, true);
            }
            if (off.buyBId > 0 && off.buyBCount > 0) {
                drawItem(new Item.Stack(off.buyBId, off.buyBCount), rx + 30, ry + 2, 16);
            }
            if (off.outOfStock()) {
                if (tTradeArrowX != null) drawTex(tTradeArrowX, rx + 51, ry + 5, 10, 9, 0, 0, tTradeArrowX.w, tTradeArrowX.h, 0xFFFFFFFF);
                else Font.draw("X", rx + 53, ry + 6, 1f, 0xFFFF4444, true);
            } else {
                if (tTradeArrow != null) drawTex(tTradeArrow, rx + 51, ry + 5, 10, 9, 0, 0, tTradeArrow.w, tTradeArrow.h, 0xFFFFFFFF);
                else Font.draw("->", rx + 50, ry + 6, 1f, 0xFF404040, false);
            }
            drawItem(new Item.Stack(off.sellId, off.sellCount), rx + 67, ry + 2, 16);

            if (hov) {
                if (mx >= rx + 65) hoverTooltip = off.sellLabel != null ? off.sellLabel : Item.name[off.sellId];
                else if (off.buyBId > 0 && mx >= rx + 28 && mx <= rx + 48) hoverTooltip = Item.name[off.buyBId];
                else hoverTooltip = Item.name[off.buyAId] + (v.curedDiscount && effA < off.buyACount ? " (скидка!)" : "");
                tooltipX = mx; tooltipY = my;
                if (lClick) {
                    selectedTrade = idx;
                    Audio.click();
                    autoPopulateTradeInputs(p, off, v.curedDiscount);
                }
            }
        }
        if (maxScroll > 0 && tTradeScroll != null) {
            float sy = py + 18 + (tradeScroll / (float) maxScroll) * (139 - 27);
            drawTex(tTradeScroll, px + 94, sy, 6, 27, 0, 0, 6, 27, 0xFFFFFFFF);
        }

        // Right Trade Input Slots (135, 36) & (161, 36) + Big Out-of-Stock X + Output Slot (219, 36)
        slotInteract(p, tradeIn, 0, "tr0", px + 135, py + 36, lClick, rClick, shift, p.inv, 0, 36, -1, false);
        slotInteract(p, tradeIn, 1, "tr1", px + 161, py + 36, lClick, rClick, shift, p.inv, 0, 36, -1, false);

        VillagerTrades.TradeOffer activeOff = findMatchingTrade(v);
        VillagerTrades.TradeOffer selOff = (selectedTrade >= 0 && selectedTrade < list.size()) ? list.get(selectedTrade) : null;
        if (selOff != null && selOff.outOfStock() && tTradeOut != null) {
            drawTex(tTradeOut, px + 186, py + 35, 28, 21, 0, 0, tTradeOut.w, tTradeOut.h, 0xFFFFFFFF);
        }

        float ox = px + 219, oy = py + 36;
        Item.Stack outStack = (activeOff != null && !activeOff.outOfStock())
                ? new Item.Stack(activeOff.sellId, activeOff.sellCount) : null;
        drawItem(outStack, ox + 1, oy + 1, 16);
        if (mx >= ox && mx <= ox + 18 && my >= oy && my <= oy + 18) {
            rect(ox + 1, oy + 1, 16, 16, 0x60FFFFFF);
            if (!Item.empty(outStack)) {
                hoverTooltip = activeOff.sellLabel != null ? activeOff.sellLabel : Item.name[outStack.id];
                tooltipX = mx; tooltipY = my;
                if (lClick) {
                    int maxRepeat = shift ? 16 : 1;
                    boolean traded = false;
                    while (maxRepeat-- > 0) {
                        VillagerTrades.TradeOffer cur = findMatchingTrade(v);
                        if (cur == null || cur.outOfStock()) break;
                        Item.Stack reward = new Item.Stack(cur.sellId, cur.sellCount);
                        if (cur.enchantKey != null && cur.enchantLvl > 0) {
                            reward.setEnchant(cur.enchantKey, cur.enchantLvl);
                        }
                        if (cur.sellId == Item.FILLED_MAP && game.world != null) {
                            World.MapData md = game.world.createMap((int) Math.floor(p.x), (int) Math.floor(p.z), game.world.dimension);
                            reward.mapId = md.id;
                            if (cur.sellLabel != null && !cur.sellLabel.isEmpty()) reward.customName = cur.sellLabel;
                        }
                        if (shift) {
                            if (!p.canFit(reward) || !p.addItem(reward.copy())) break;
                        } else if (Item.empty(p.cursor)) {
                            p.cursor = reward;
                        } else if (p.cursor.same(reward) && p.cursor.count + reward.count <= p.cursor.max()) {
                            p.cursor.count += reward.count;
                        } else break;

                        int needA = effectiveTradeCost(p, v, cur);
                        if ((tradeIn[0].count -= needA) <= 0) tradeIn[0] = null;
                        if (cur.buyBId > 0 && cur.buyBCount > 0 && tradeIn[1] != null) {
                            if ((tradeIn[1].count -= cur.buyBCount) <= 0) tradeIn[1] = null;
                        }
                        cur.uses++;
                        v.tradesLocked = true;
                        if (game.world != null) game.world.grantAdvancement("trade");
                        if (game.world!=null && p.y>=319) game.world.grantAdvancement("trade_at_world_height");
                        boolean leveled = v.addVillagerXp(cur.xpReward, tradeRand);
                        p.addXp(2f);
                        if (leveled) {
                            game.entities.spawnSparkles(v.x, v.y + 0.5, v.z, 0xFF44FF66, 14);
                            game.entities.spawnStyledParticles(ParticleArt.P_HEART, v.x, v.y + 1.2, v.z, 0xFFFF4466, 6, 0.14f, true);
                        }
                        traded = true;
                    }
                    if (traded) {
                        Audio.villagerYes(v.x, v.y + 1.5, v.z);
                        game.entities.spawnSparkles(v.x, v.y + 0.8, v.z, 0xFF55FF55, 8);
                    }
                }
            }
        }

        Font.draw("Инвентарь", px + 108, py + 72, 1f, 0xFF404040, false);
        drawPlayerInvSlots(p, px + 107, py + 83, lClick, rClick, shift, tradeIn, 0, 2, false, false);
        handleOutsideDrop(game, px, py, pw, ph, lClick);
    }

    private VillagerTrades.TradeOffer findMatchingTrade(Entities.Mob v) {
        if (v == null || v.offers == null) return null;
        if (selectedTrade >= 0 && selectedTrade < v.offers.size()) {
            VillagerTrades.TradeOffer off = v.offers.get(selectedTrade);
            if (matchesTradeIn(off, v.curedDiscount)) return off;
        }
        for (VillagerTrades.TradeOffer off : v.offers) {
            if (!off.outOfStock() && matchesTradeIn(off, v.curedDiscount)) return off;
        }
        return null;
    }

    private static int effectiveTradeCost(Player p, Entities.Mob v, VillagerTrades.TradeOffer off) {
        int base = off.effectiveBuyACount(v != null && v.curedDiscount);
        if (p != null && p.heroTicks > 0) {
            float disc = Math.min(0.55f, 0.30f + 0.0625f * Math.max(0, p.heroAmp - 1));
            return Math.max(1, Math.round(base * (1f - disc)));
        }
        return base;
    }

    private boolean matchesTradeIn(VillagerTrades.TradeOffer off, boolean cured) {
        int needA = off.effectiveBuyACount(cured);
        if (curPlayer != null && curPlayer.heroTicks > 0) {
            float disc = Math.min(0.55f, 0.30f + 0.0625f * Math.max(0, curPlayer.heroAmp - 1));
            needA = Math.max(1, Math.round(needA * (1f - disc)));
        }
        if (Item.empty(tradeIn[0]) || tradeIn[0].id != off.buyAId || tradeIn[0].count < needA) return false;
        if (off.buyBId > 0 && off.buyBCount > 0) {
            if (Item.empty(tradeIn[1]) || tradeIn[1].id != off.buyBId || tradeIn[1].count < off.buyBCount) return false;
        }
        return true;
    }

    private void autoPopulateTradeInputs(Player p, VillagerTrades.TradeOffer off, boolean cured) {
        // Return existing trade input stacks back to player inventory first
        for (int s = 0; s < 2; s++) {
            if (!Item.empty(tradeIn[s])) {
                if (p.addItem(tradeIn[s])) tradeIn[s] = null;
            }
        }
        if (off.outOfStock()) return;
        moveItemToTradeSlot(p, off.buyAId, 0);
        if (off.buyBId > 0 && off.buyBCount > 0) moveItemToTradeSlot(p, off.buyBId, 1);
    }

    private void moveItemToTradeSlot(Player p, int itemId, int dstSlot) {
        int max = Item.maxStack[itemId];
        for (int i = 0; i < 36; i++) {
            Item.Stack st = p.inv[i];
            if (Item.empty(st) || st.id != itemId) continue;
            if (Item.empty(tradeIn[dstSlot])) {
                tradeIn[dstSlot] = st.copy();
                p.inv[i] = null;
            } else if (tradeIn[dstSlot].id == itemId && tradeIn[dstSlot].count < max) {
                int add = Math.min(st.count, max - tradeIn[dstSlot].count);
                tradeIn[dstSlot].count += add;
                if ((st.count -= add) <= 0) p.inv[i] = null;
            }
            if (tradeIn[dstSlot] != null && tradeIn[dstSlot].count >= max) break;
        }
        p.onSelectChanged();
    }

    private static void addCreativeStacks(List<Item.Stack> out, int id) {
        if (Potions.isTimed(id)) {
            for (int dur : Potions.DURATION_TIERS) out.add(Potions.make(id, dur, 0));
        } else if (Potions.byItem(id) != null) {
            out.add(Potions.make(id, 0, 0));
            out.add(Potions.make(id, 0, 1));
        } else {
            out.add(new Item.Stack(id, 1));
        }
    }

    List<Item.Stack> filteredCreative() {
        List<Item.Stack> out = new ArrayList<>();
        String q = searchKey(creativeSearch);
        for (int id : allCreativeItems) {
            switch (creativeTab) {
                case 0: // Building Blocks
                    if (id == Block.REINFORCED_DEEPSLATE) { out.add(new Item.Stack(id, 1)); break; }
                    if (Item.isBlock(id) && (Block.render[id] == Block.R_CUBE || Block.isStairs(id) || Block.isSlab(id)
                            || Block.isWall(id) || Variants.type(id) == Block.OAK_FENCE || id == Block.NETHER_BRICK_FENCE
                            || Variants.type(id) == Block.OAK_FENCE_GATE || Block.isDoor(id)
                            || Variants.type(id) == Block.OAK_TRAPDOOR || id == Block.IRON_TRAPDOOR || id == Block.CHAIN || id == Block.IRON_BARS)
                            && !Block.isLeaves(id) && !Block.isLog(id) && !Block.isWorkstation(id) && !Block.isOre(id) && !Block.isNaturalStone(id)
                            && !Block.isAnvil(id) && !Block.isShulkerBox(id) && !Block.isBed(id) && !Block.isCarpet(id)
                            && !Block.isPane(id) && !Block.isCandle(id) && !Block.isConcretePowder(id)
                            && id != Block.CRAFTING_TABLE && id != Block.FURNACE && id != Block.CHEST && id != Block.TRAPPED_CHEST
                            && id != Block.ENDER_CHEST && id != Block.BARREL && id != Block.JUKEBOX && id != Block.BOOKSHELF
                            && id != Block.CHISELED_BOOKSHELF && id != Block.ENCHANTING_TABLE && id != Block.RESPAWN_ANCHOR
                            && id != Block.LODESTONE && id != Block.BEACON && id != Block.CONDUIT
                            && id != Block.WOOL && id != Block.CYAN_WOOL && !(id >= Block.ORANGE_WOOL && id < Block.WHITE_CARPET)
                            && id != Block.GLASS && !(id >= Block.WHITE_STAINED_GLASS && id <= Block.TINTED_GLASS)
                            && id != Block.TERRACOTTA && id != Block.ORANGE_TERRACOTTA && id != Block.YELLOW_TERRACOTTA
                            && id != Block.RED_TERRACOTTA && id != Block.BROWN_TERRACOTTA && id != Block.WHITE_TERRACOTTA
                            && id != Block.LIGHT_GRAY_TERRACOTTA && id != Block.BLUE_TERRACOTTA
                            && !(id >= Block.MAGENTA_TERRACOTTA && id < Block.WHITE_GLAZED_TERRACOTTA)
                            && !(id >= Block.WHITE_GLAZED_TERRACOTTA && id < Block.ORANGE_CONCRETE)
                            && !(id >= Block.WHITE_CONCRETE_POWDER && id <= Block.BLUE_CONCRETE)
                            && !(id >= Block.ORANGE_CONCRETE && id < Block.ORANGE_CONCRETE_POWDER)
                            && id != Block.LAPIS_BLOCK && id != Block.GRASS && id != Block.DIRT && id != Block.COARSE_DIRT
                            && id != Block.DIRT_PATH && id != Block.FARMLAND && id != Block.HAY_BLOCK
                            && id != Block.MUD && id != Block.PACKED_MUD && id != Block.ROOTED_DIRT && id != Block.SUSPICIOUS_GRAVEL
                            && id != Block.SAND && id != Block.RED_SAND && id != Block.SUSPICIOUS_SAND && id != Block.GRAVEL && id != Block.CLAY
                            && id != Block.PUMPKIN && id != Block.CARVED_PUMPKIN && id != Block.JACK_O_LANTERN && id != Block.MELON
                            && id != Block.SNOW_BLOCK && id != Block.SNOWY_GRASS && id != Block.ICE && id != Block.FROSTED_ICE
                            && id != Block.MYCELIUM && id != Block.PODZOL && id != Block.PACKED_ICE && id != Block.BLUE_ICE
                            && id != Block.CRIMSON_NYLIUM && id != Block.WARPED_NYLIUM && id != Block.SOUL_SAND && id != Block.SOUL_SOIL
                            && id != Block.MOSS_BLOCK && id != Block.SCULK && id != Block.AMETHYST_BLOCK && id != Block.BUDDING_AMETHYST
                            && id != Block.BEDROCK && id != Block.NETHERRACK && id != Block.CRYING_OBSIDIAN && id != Block.GLOWSTONE
                            && id != Block.OBSIDIAN && id != Block.BEE_NEST && id != Block.BEEHIVE && id != Block.REDSTONE_BLOCK
                            && id != Block.REDSTONE_LAMP && id != Block.TNT && id != Block.PISTON && id != Block.STICKY_PISTON
                            && id != Block.OBSERVER && id != Block.DISPENSER && id != Block.DROPPER && id != Block.HOPPER
                            && id != Block.NOTE_BLOCK && id != Block.DAYLIGHT_DETECTOR && id != Block.TARGET
                            && id != Block.SLIME_BLOCK && id != Block.HONEY_BLOCK && id != Block.SPAWNER
                            && id != Block.MANGROVE_ROOTS && id != Block.MUDDY_MANGROVE_ROOTS && id != Block.SCULK_CATALYST
                            && id != Block.BARRIER && id != Block.COMMAND_BLOCK && id != Block.REINFORCED_DEEPSLATE
                            && !(id >= Block.BLUE_ORCHID && id <= Block.HORN_CORAL_BLOCK)
                            && id != Block.RED_MUSHROOM_BLK && id != Block.BROWN_MUSHROOM_BLK) out.add(new Item.Stack(id, 1));
                    break;
                case 1: // Colored Blocks (Wool, Carpet, Terracotta, Glazed, Concrete, Powder, Stained Glass/Panes, Shulkers, Beds, Candles, Lapis)
                    if (id == Block.WOOL || id == Block.CYAN_WOOL || (id >= Block.ORANGE_WOOL && id < Block.WHITE_CARPET)
                            || (id >= Block.WHITE_CARPET && id < Block.MAGENTA_TERRACOTTA)
                            || id == Block.TERRACOTTA || id == Block.ORANGE_TERRACOTTA || id == Block.YELLOW_TERRACOTTA
                            || id == Block.RED_TERRACOTTA || id == Block.BLUE_TERRACOTTA
                            || id == Block.BROWN_TERRACOTTA || id == Block.WHITE_TERRACOTTA || id == Block.LIGHT_GRAY_TERRACOTTA
                            || (id >= Block.MAGENTA_TERRACOTTA && id < Block.WHITE_GLAZED_TERRACOTTA)
                            || (id >= Block.WHITE_GLAZED_TERRACOTTA && id < Block.ORANGE_CONCRETE)
                            || (id >= Block.WHITE_CONCRETE_POWDER && id <= Block.BLUE_CONCRETE)
                            || (id >= Block.ORANGE_CONCRETE && id < Block.ORANGE_CONCRETE_POWDER)
                            || Block.isConcretePowder(id)
                            || id == Block.GLASS || (id >= Block.WHITE_STAINED_GLASS && id <= Block.TINTED_GLASS)
                            || Block.isPane(id) || Block.isShulkerBox(id) || Block.isBed(id) || Block.isCandle(id)
                            || id == Block.LAPIS_BLOCK) out.add(new Item.Stack(id, 1));
                    break;
                case 2: // Natural Blocks
                    if ((Item.isBlock(id) && (id == Block.CRIMSON_NYLIUM || id == Block.WARPED_NYLIUM
                            || id == Block.SOUL_SOIL || id == Block.MYCELIUM || id == Block.PODZOL
                            || id == Block.PACKED_ICE || id == Block.BLUE_ICE || Block.isLeaves(id) || Block.isLog(id) || Block.isOre(id) || Block.isNaturalStone(id)
                            || Block.isSapling(id) || Block.render[id] == Block.R_CROSS || Block.render[id] == Block.R_TALL_GRASS
                            || id == Block.VINE || id == Block.GLOW_LICHEN || id == Block.POINTED_DRIPSTONE || id == Block.CAVE_VINES
                            || id == Block.AZALEA || id == Block.FLOWERING_AZALEA || id == Block.PINK_PETALS
                            || id == Block.MANGROVE_ROOTS || id == Block.MUDDY_MANGROVE_ROOTS || id == Block.ROOTED_DIRT
                            || id == Block.AMETHYST_BLOCK || id == Block.BUDDING_AMETHYST || id == Block.AMETHYST_CLUSTER
                            || id == Block.SCULK || id == Block.SCULK_CATALYST || Variants.sensor(id) || id == Block.SCULK_SHRIEKER
                            || id == Block.MOSS_BLOCK || id == Block.MOSS_CARPET || id == Block.LILY_PAD || id == Block.BEE_NEST
                            || id == Block.GRASS || id == Block.DIRT || id == Block.COARSE_DIRT || id == Block.DIRT_PATH || id == Block.FARMLAND || id == Block.HAY_BLOCK
                            || id == Block.MUD || id == Block.PACKED_MUD || id == Block.SUSPICIOUS_GRAVEL
                            || id == Block.SAND || id == Block.RED_SAND || id == Block.SUSPICIOUS_SAND || id == Block.GRAVEL || id == Block.CLAY
                            || id == Block.CACTUS || id == Block.PUMPKIN || id == Block.CARVED_PUMPKIN || id == Block.MELON
                            || id == Block.SNOW_BLOCK || id == Block.SNOWY_GRASS || id == Block.BONE_BLOCK || id == Block.SPONGE || id == Block.WET_SPONGE
                            || id == Block.POWDER_SNOW || id == Block.SNOW_LAYER || id == Block.DRAGON_EGG
                            || id == Block.ICE || id == Block.FROSTED_ICE || id == Block.OBSIDIAN || id == Block.CRYING_OBSIDIAN
                            || id == Block.NETHERRACK || id == Block.SOUL_SAND || id == Block.GLOWSTONE || id == Block.BEDROCK
                            || id == Block.RED_MUSHROOM_BLK || id == Block.BROWN_MUSHROOM_BLK
                            || (id >= Block.BLUE_ORCHID && id <= Block.HORN_CORAL_BLOCK))
                            && id != Block.BREWING_STAND && id != Block.LANTERN && id != Block.SOUL_LANTERN && id != Block.COBWEB)
                            || id == Item.KELP || id == Item.SEAGRASS || id == Item.BAMBOO || id == Item.WARPED_FUNGUS
                            || id == Item.RED_MUSHROOM || id == Item.BROWN_MUSHROOM || id == Item.TURTLE_EGG || id == Item.SNIFFER_EGG) out.add(new Item.Stack(id, 1));
                    break;
                case 3: // Functional Blocks (all Workstations + Enchanting Table + Anvils + Campfires + Doors + Beds + Shulkers + Heads + Bell + Lanterns)
                    if (id == Block.END_PORTAL_FRAME || id == Block.BARRIER || Block.isWorkstation(id) || Block.isAnvil(id) || id == Block.ENCHANTING_TABLE || id == Block.CAMPFIRE || id == Block.SOUL_CAMPFIRE
                            || id == Block.CRAFTING_TABLE || id == Block.FURNACE || id == Block.CHEST || id == Block.TRAPPED_CHEST || id == Block.ENDER_CHEST
                            || id == Block.BARREL || id == Block.JUKEBOX || id == Block.TORCH || id == Block.SOUL_TORCH || id == Block.REDSTONE_TORCH
                            || id == Block.BOOKSHELF || id == Block.CHISELED_BOOKSHELF || id == Block.GLOWSTONE || id == Block.SEA_LANTERN
                            || (id >= Block.OCHRE_FROGLIGHT && id <= Block.PEARLESCENT_FROGLIGHT)
                            || Block.isSign(id) || Variants.banner(id) || id==Variants.POT || Block.isDoor(id) || Variants.type(id) == Block.OAK_TRAPDOOR || id == Block.IRON_TRAPDOOR
                            || Block.isBed(id) || Block.isShulkerBox(id) || Item.isMobHead(id)
                            || id == Block.BELL || id == Block.LADDER || id == Block.SCAFFOLDING || id == Block.SPAWNER || id == Block.COBWEB
                            || id == Block.LANTERN || id == Block.SOUL_LANTERN || id == Block.IRON_BARS || id == Block.CHAIN
                            || id == Block.END_ROD || id == Block.LIGHTNING_ROD || id == Block.BEE_NEST || id == Block.BEEHIVE
                            || id == Block.DECORATED_POT || id == Block.BEACON || id == Block.CONDUIT || id == Block.LODESTONE
                            || id == Block.RESPAWN_ANCHOR || id == Block.JACK_O_LANTERN || id == Block.CARVED_PUMPKIN
                            || id == Item.ARMOR_STAND || id == Item.PAINTING || id == Item.ITEM_FRAME || id == Item.GLOW_ITEM_FRAME) out.add(new Item.Stack(id, 1));
                    break;
                case 4: // Redstone & Mechanisms
                    if (id == Block.COMMAND_BLOCK || id == Item.REDSTONE || id == Block.REDSTONE_BLOCK || id == Block.REDSTONE_TORCH || id == Block.REPEATER
                            || id == Block.COMPARATOR || id == Block.PISTON || id == Block.STICKY_PISTON || id == Block.OBSERVER
                            || id == Block.DISPENSER || id == Block.DROPPER || id == Block.HOPPER
                            || id == Block.LEVER || Variants.type(id) == Block.STONE_BUTTON || Variants.type(id) == Block.OAK_BUTTON
                            || Variants.type(id) == Block.STONE_PRESSURE_PLATE || Variants.type(id) == Block.OAK_PRESSURE_PLATE
                            || id == Block.LIGHT_WEIGHTED_PRESSURE_PLATE || id == Block.HEAVY_WEIGHTED_PRESSURE_PLATE
                            || id == Block.REDSTONE_LAMP || Variants.bulb(id) || id==Variants.CRAFTER || Block.isDoor(id)
                            || Variants.type(id) == Block.OAK_TRAPDOOR || id == Block.IRON_TRAPDOOR || Variants.type(id) == Block.OAK_FENCE_GATE
                            || id == Block.TNT || id == Block.RAIL || id == Block.POWERED_RAIL || id == Block.DETECTOR_RAIL || id == Block.ACTIVATOR_RAIL
                            || Variants.sensor(id) || id == Block.SCULK_SHRIEKER || id == Block.TARGET
                            || id == Block.DAYLIGHT_DETECTOR || id == Block.TRIPWIRE_HOOK || id == Block.NOTE_BLOCK
                            || id == Block.TRAPPED_CHEST || id == Block.CHEST || id == Block.BARREL || id == Block.LECTERN
                            || id == Block.COMPOSTER || id == Block.CAULDRON || id == Block.LIGHTNING_ROD || Variants.bulb(id)
                            || id == Block.SLIME_BLOCK || id == Block.HONEY_BLOCK
                            || id == Block.REDSTONE_ORE || id == Block.DEEPSLATE_REDSTONE_ORE || id == Block.JUKEBOX || id == Block.TORCH
                            || (id >= Item.MINECART && id <= Item.HOPPER_MINECART) || id == Item.COMMAND_BLOCK_MINECART) out.add(new Item.Stack(id, 1));
                    break;
                case 5: break; // Drawn from the active profile.
                case 6: // Search Items (All items filtered live!)
                    if (q.isEmpty()
                            || (Item.name[id] != null && searchKey(Item.name[id]).contains(q))
                            || (Item.key[id] != null && searchKey(Item.key[id]).contains(q))) addCreativeStacks(out, id);
                    break;
                case 7: // Tools & Utilities (+ Hoes, Maps, Music Discs, Buckets, Riding Gear, Boats, Minecarts!)
                    if ((Item.isTool(id) && Item.toolType(id) != Item.TT_SWORD && Item.toolType(id) != Item.TT_AXE)
                            || (id >= Item.WOODEN_HOE && id <= Item.NETHERITE_HOE)
                            || id == Item.BUCKET || id == Item.WATER_BUCKET || id == Item.LAVA_BUCKET || id == Item.POWDER_SNOW_BUCKET || id == Item.MILK_BUCKET
                            || (id >= Item.COD_BUCKET && id <= Item.TADPOLE_BUCKET)
                            || id == Item.SHEARS || id == Item.FISHING_ROD || id == Item.BRUSH
                            || id == Item.SADDLE || id == Item.LEAD || id == Item.NAME_TAG || id == Item.GOAT_HORN
                            || id == Item.CARROT_ON_A_STICK || id == Item.WARPED_FUNGUS_ON_A_STICK
                            || id == Item.FLINT_AND_STEEL || id == Item.FIRE_CHARGE || id == Item.BONE_MEAL
                            || id == Item.ENDER_PEARL || id == Item.ENDER_EYE
                            || id == Item.COMPASS || id == Item.CLOCK || id == Item.RECOVERY_COMPASS
                            || id == Item.EMPTY_MAP || id == Item.FILLED_MAP
                            || id == Item.SPYGLASS || id == Item.WRITABLE_BOOK || id == Item.WRITTEN_BOOK
                            || id == Item.BUNDLE || id == Item.DEBUG_STICK
                            || Item.isChestBoat(id) || (id >= Item.OAK_BOAT && id <= Item.ARMOR_STAND)
                            || (id >= Item.DARK_OAK_BOAT && id <= Item.COMMAND_BLOCK_MINECART)
                            || id == Item.PAINTING || id == Item.ITEM_FRAME || id == Item.GLOW_ITEM_FRAME
                            || Item.isDisc(id)) out.add(new Item.Stack(id, 1));
                    break;
                case 8: // Combat & Armor (+ Shield, Elytra, Mace, Trident, Arrows, Firework, End Crystal!)
                    if ((Item.isTool(id) && (Item.toolType(id) == Item.TT_SWORD || Item.toolType(id) == Item.TT_AXE))
                            || Item.isArmor(id) || id == Item.MACE || id == Item.BOW || id == Item.CROSSBOW
                            || id == Item.ARROW || id == Item.SPECTRAL_ARROW || id == Item.TIPPED_ARROW || id == Item.FIREWORK_ROCKET
                            || id == Item.SHIELD || id == Item.TRIDENT || id == Item.WIND_CHARGE || id == Item.END_CRYSTAL
                            || id == Item.TOTEM_OF_UNDYING || id == Item.SNOWBALL || id == Item.EGG
                            || id == Item.WOLF_ARMOR || (id >= Item.IRON_HORSE_ARMOR && id <= Item.LEATHER_HORSE_ARMOR)
                            || Potions.isSplash(id) || id == Item.LINGERING_POTION) addCreativeStacks(out, id);
                    break;
                case 9: // Food & Drinks (42 foods + 22 drinkable bottles/potions across 4 duration tiers!)
                    if (Item.inFoodTab[id]) addCreativeStacks(out, id);
                    break;
                case 10: // Ingredients / Resources (Dyes, Trims, Sherds, Upgrade Templates, Mob drops, Ore items!)
                    if (!Item.isBlock(id) && !Item.isTool(id) && !(id >= Item.WOODEN_HOE && id <= Item.NETHERITE_HOE)
                            && !Item.isArmor(id) && !Item.isDisc(id) && !Item.isMobHead(id)
                            && !Item.isSpawnEgg(id) && !Item.inFoodTab[id] && !Item.isPotion(id) && id != Item.LINGERING_POTION
                            && id != Item.BOW && id != Item.CROSSBOW && id != Item.ARROW && id != Item.SPECTRAL_ARROW && id != Item.TIPPED_ARROW
                            && id != Item.FIREWORK_ROCKET && id != Item.END_CRYSTAL
                            && id != Item.SHIELD && id != Item.TRIDENT && id != Item.WIND_CHARGE
                            && id != Item.TOTEM_OF_UNDYING && id != Item.SNOWBALL && id != Item.EGG
                            && id != Item.SHEARS && id != Item.FISHING_ROD && id != Item.BRUSH
                            && id != Item.SADDLE && id != Item.LEAD && id != Item.NAME_TAG && id != Item.GOAT_HORN
                            && id != Item.CARROT_ON_A_STICK && id != Item.WARPED_FUNGUS_ON_A_STICK
                            && id != Item.WOLF_ARMOR && !(id >= Item.IRON_HORSE_ARMOR && id <= Item.LEATHER_HORSE_ARMOR)
                            && !(id >= Item.COD_BUCKET && id <= Item.TADPOLE_BUCKET)
                            && id != Item.BUCKET && id != Item.WATER_BUCKET && id != Item.LAVA_BUCKET && id != Item.POWDER_SNOW_BUCKET && id != Item.MILK_BUCKET
                            && id != Item.FLINT_AND_STEEL && id != Item.COMPASS && id != Item.CLOCK && id != Item.RECOVERY_COMPASS
                            && id != Item.EMPTY_MAP && id != Item.FILLED_MAP
                            && id != Item.SPYGLASS && id != Item.WRITABLE_BOOK && id != Item.WRITTEN_BOOK
                            && id != Item.BUNDLE && id != Item.DEBUG_STICK
                            && !Item.isChestBoat(id) && !(id >= Item.OAK_BOAT && id <= Item.ARMOR_STAND)
                            && !(id >= Item.DARK_OAK_BOAT && id <= Item.COMMAND_BLOCK_MINECART)
                            && id != Item.PAINTING && id != Item.ITEM_FRAME && id != Item.GLOW_ITEM_FRAME
                            && Variants.type(id) != Block.OAK_SIGN && id != Item.KELP && id != Item.SEAGRASS && id != Item.BAMBOO
                            && id != Item.WARPED_FUNGUS && id != Item.RED_MUSHROOM && id != Item.BROWN_MUSHROOM
                            && id != Item.TURTLE_EGG && id != Item.SNIFFER_EGG) out.add(new Item.Stack(id, 1));
                    break;
                case 11: // Spawn Eggs!
                    if (Item.isSpawnEgg(id)) out.add(new Item.Stack(id, 1));
                    break;
            }
        }
        return out;
    }

    private final Hotbars hotbars = new Hotbars();
    private double barMessageUntil;
    private String barMessage = "";

    private void renderHotbars(Player p, float px, float py, boolean click, boolean shift) {
        hotbars.open(World.activeSavesRoot().toPath().resolve(".hotbars"));
        String hint = glfwGetTime() < barMessageUntil ? barMessage : "Shift + ЛКМ сохранить   ЛКМ взять";
        Font.draw(hint, px + 8, py + 6, Math.min(1f, 179f / Font.width(hint, 1f)), 0xFF404040, false);
        for (int i = 0; i < 5; i++) {
            float y = py + 17 + 18 * i;
            Item.Stack[] row = hotbars.row(i);
            if (row != null) {
                for (int j = 0; j < 9; j++) drawItem(row[j], px + 9 + j * 18, y + 1, 16);
            } else {
                rect(px + 9, y + 1, 160, 16, 0xFF858585);
                Font.drawCentered("Пусто", px + 89, y + 5, 1f, 0xFFEDEDED, true);
            }
            rect(px + 173, y, 16, 18, 0xFFC6C6C6);
            Font.drawCentered(String.valueOf(i + 1), px + 181, y + 5, 1f, 0xFF404040, false);
            if (mx >= px + 8 && mx < px + 189 && my >= y && my < y + 18) {
                rect(px + 8, y, 162, 18, 0x40FFFFFF);
                hoverTooltip = shift ? "Сохранить текущую панель" : row == null
                        ? "Shift + ЛКМ для сохранения" : "Заменить панель набором " + (i + 1);
                tooltipX = mx; tooltipY = my;
                if (click && Item.empty(p.cursor) && (shift || row != null)) {
                    try {
                        if (shift) hotbars.save(i, p);
                        else hotbars.apply(i, p);
                        barMessage = "Набор " + (i + 1) + (shift ? " сохранён" : " выбран");
                    } catch (java.io.IOException e) {
                        barMessage = "Ошибка сохранения";
                    }
                    barMessageUntil = glfwGetTime() + 1.5;
                }
            }
        }
        rect(px + 173, py + 107, 16, 23, 0xFFC6C6C6);
        for (int i = 0; i < 9; i++)
            slotInteract(p, p.inv, i, "chb_" + i, px + 8 + i * 18, py + 111, click, curRClick, shift, p.inv, 9, 36, -2, false);
    }

    private void renderCreativeInv(Game game, boolean lClick, boolean rClick, boolean mClick, boolean shift) {
        Player p = game.player;
        float pw = 195, ph = 136, px = Math.round((gw - pw) * 0.5f), py = Math.round((gh - ph) * 0.5f);
        if (!Input.buttons[GLFW_MOUSE_BUTTON_LEFT]) draggingScroll = false;

        // 13 Canonical 1.21.1 tabs: 7 top row (cols 0..6), 6 bottom row (cols 0..4, 6)
        String[] tabNames = {
                "Строительные блоки", "Цветные блоки", "Природные блоки", "Функциональные блоки",
                "Редстоун", "Сохранённые хотбары", "Поиск предметов",
                "Инструменты", "Бой и броня", "Еда и напитки", "Ингредиенты", "Яйца призыва", Lang.t("inventory")
        };
        int[] tabIcons = {
                Block.BRICKS, Block.CYAN_WOOL, Block.GRASS, Item.OAK_SIGN,
                Item.REDSTONE, Block.BOOKSHELF, Item.COMPASS,
                Item.tool(4, Item.TT_PICK), Item.tool(4, Item.TT_SWORD), Item.GOLDEN_APPLE,
                Item.IRON_INGOT, Item.SPAWN_EGG_BASE + Entities.MOB_CREEPER, Block.CHEST
        };
        int[] tabSlot = {0, 1, 2, 3, 4, 5, 6, 0, 1, 2, 3, 4, 6};
        boolean[] tabTop = {true, true, true, true, true, true, true, false, false, false, false, false, false};

        // 1. Draw UNSELECTED tabs first (behind the main window frame!)
        for (int t = 0; t < tabNames.length; t++) {
            if (t == creativeTab) continue;
            drawCreativeTab(t, tabSlot[t], tabTop[t], false, tabIcons[t], tabNames[t], px, py, lClick);
        }

        // 2. Draw Official 195x136 Creative Window Background
        Textures.Tex bg = (creativeTab == 12) ? tCreInv : (creativeTab == 6 ? tCreSearch : tCreItems);
        if (bg != null) drawTex(bg, px, py, pw, ph, 0, 0, 195, 136, 0xFFFFFFFF);
        else mcPanel(px, py, pw, ph);

        // 3. Draw SELECTED tab ON TOP so it merges seamlessly into the panel border!
        drawCreativeTab(creativeTab, tabSlot[creativeTab], tabTop[creativeTab], true, tabIcons[creativeTab], tabNames[creativeTab], px, py, lClick);

        if (creativeTab == 5) {
            renderHotbars(p, px, py, lClick, shift);
        } else if (creativeTab == 12) {
            // Official Minecraft Survival Inventory Tab inside Creative (tab_inventory.png)!
            flushQuads();
            game.renderer.renderInventoryPreview(p, (px + 88) * scale, (py + 29) * scale, 18f * scale, (mx - (px + 88)), (my - (py + 22)));

            float[][] armPos = {{53, 5}, {53, 32}, {107, 5}, {107, 32}};
            for (int a = 0; a < 4; a++) {
                float sx = px + armPos[a][0], sy = py + armPos[a][1];
                if (Item.empty(p.armor[a])) tile(emptyArmorIcons[a], sx + 1, sy + 1, 16, 16, 0xFFFFFFFF);
                if (lClick && shift && mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) p.armor[a] = null;
                else slotInteract(p, p.armor, a, "ca_" + a, sx, sy, lClick, rClick, shift, p.inv, 0, 36, a, false);
            }
            float ohX = px + 34, ohY = py + 19;
            if (Item.empty(p.offhand[0])) tile(emptyOffhandIcon, ohX + 1, ohY + 1, 16, 16, 0xFFFFFFFF);
            if (lClick && shift && mx >= ohX && mx <= ohX + 18 && my >= ohY && my <= ohY + 18) p.offhand[0] = null;
            else slotInteract(p, p.offhand, 0, "coh", ohX, ohY, lClick, rClick, shift, p.inv, 0, 36, -1, false);

            // 3x9 Main Survival Inventory (Shift+LMB deletes item in Creative!)
            for (int i = 0; i < 27; i++) {
                float sx = px + 8 + (i % 9) * 18, sy = py + 53 + (i / 9) * 18;
                if (lClick && shift && mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) p.inv[9 + i] = null;
                else slotInteract(p, p.inv, 9 + i, "ci_" + i, sx, sy, lClick, rClick, shift, p.inv, 0, 9, -2, false);
            }
            // Hotbar (Shift+LMB deletes item in Creative!)
            for (int i = 0; i < 9; i++) {
                float sx = px + 8 + i * 18, sy = py + 111;
                if (lClick && shift && mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) { p.inv[i] = null; p.onSelectChanged(); }
                else slotInteract(p, p.inv, i, "chb_" + i, sx, sy, lClick, rClick, shift, p.inv, 9, 36, -2, false);
            }
            // Official Red X Destroy Item / Clear Inventory slot (172, 111)
            float tx = px + 172, ty = py + 111;
            if (mx >= tx && mx <= tx + 18 && my >= ty && my <= ty + 18) {
                rect(tx + 1, ty + 1, 16, 16, 0x60FFFFFF);
                hoverTooltip = "Удалить предмет (Shift — очистить всё)"; tooltipX = mx; tooltipY = my;
                if (lClick) {
                    if (shift) { for (int i = 0; i < 36; i++) p.inv[i] = null; for (int a = 0; a < 4; a++) p.armor[a] = null; p.offhand[0] = null; }
                    p.cursor = null;
                }
            }
        } else {
            String header = (creativeTab == 6) ? "Поиск" : tabNames[creativeTab];
            Font.draw(header, px + 8, py + 6, 1f, 0xFF404040, false);
            if (creativeTab == 6) {
                String disp = creativeSearch + ((((int) (glfwGetTime() * 2)) & 1) == 0 ? "_" : "");
                while (disp.length() > 0 && Font.width(disp, 1f) > 88) disp = disp.substring(1);
                Font.draw(disp, px + 82, py + 6, 1f, 0xFFFFFFFF, true);
            }

            List<Item.Stack> items = filteredCreative();
            int cols = 9, rows = 5;
            int totalRows = (items.size() + cols - 1) / cols;
            int maxScroll = Math.max(0, totalRows - rows);
            if (Input.scroll != 0) creativeScroll = Math.max(0, Math.min(maxScroll, creativeScroll - (int) Math.signum(Input.scroll)));
            if (creativeScroll > maxScroll) creativeScroll = maxScroll;

            // 5x9 Creative Grid (8, 17) — EXACT Vanilla 1.21.1 LMB/RMB/MMB/Shift+LMB behavior!
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    int idx = (creativeScroll + r) * cols + c;
                    float sx = px + 8 + c * 18, sy = py + 17 + r * 18;
                    if (idx < items.size()) {
                        Item.Stack tpl = items.get(idx);
                        drawItem(tpl, sx + 1, sy + 1, 16);
                        if (mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) {
                            rect(sx + 1, sy + 1, 16, 16, 0x60FFFFFF);
                            hoverTooltip = tpl.tooltipText(); tooltipX = mx; tooltipY = my;
                            if (lClick) {
                                if (!Item.empty(p.cursor)) {
                                    // Occupied cursor -> clear cursor cleanly without grabbing new item!
                                    p.cursor = null;
                                } else if (shift) {
                                    // Empty cursor + Shift+LMB -> full stack straight into hotbar/inventory!
                                    p.addItem(tpl.withCount(tpl.max()));
                                } else {
                                    // Empty cursor + LMB -> take exactly 1 item!
                                    p.cursor = tpl.withCount(1);
                                }
                            } else if (rClick) {
                                if (!Item.empty(p.cursor)) {
                                    if (p.cursor.same(tpl) && p.cursor.count < p.cursor.max()) p.cursor.count++;
                                    else p.cursor = null;
                                } else {
                                    // Empty cursor + RMB -> take exactly 1 item!
                                    p.cursor = tpl.withCount(1);
                                }
                            } else if (mClick) {
                                // Middle Click (СКМ) -> full stack (64 / maxStack) onto cursor!
                                p.cursor = tpl.withCount(tpl.max());
                            }
                        }
                    } else if ((lClick || rClick) && !Item.empty(p.cursor) && mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) {
                        p.cursor = null;
                    }
                }
            }

            // Official Grooved Scrollbar (175, 18, height 110) with drag support!
            float sbx = px + 175, sby = py + 18, sbh = 110;
            if (maxScroll > 0 && mx >= sbx - 2 && mx <= sbx + 14 && my >= sby && my <= sby + sbh && lClick) draggingScroll = true;
            if (draggingScroll && maxScroll > 0) {
                float frac = Math.max(0f, Math.min(1f, (my - sby - 7.5f) / (sbh - 15f)));
                creativeScroll = Math.round(frac * maxScroll);
            }
            float thumbY = sby + (maxScroll > 0 ? (sbh - 15f) * creativeScroll / maxScroll : 0f);
            Textures.Tex scTex = maxScroll > 0 ? tCreScroller : tCreScrollerDis;
            if (scTex != null) drawTex(scTex, sbx, thumbY, 12, 15, 0, 0, 12, 15, 0xFFFFFFFF);
            else rect(sbx, thumbY, 12, 15, 0xFFC6C6C6);

            // Hotbar (8, 111) — Shift+LMB deletes item from hotbar slot in Creative!
            for (int i = 0; i < 9; i++) {
                float sx = px + 8 + i * 18, sy = py + 111;
                if (lClick && shift && mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) {
                    p.inv[i] = null;
                    p.onSelectChanged();
                } else {
                    slotInteract(p, p.inv, i, "chb_" + i, sx, sy, lClick, rClick, shift, null, 0, 0, -1, false);
                }
            }
        }
        drawInventoryEffects(p, px + pw + 4, py);
        handleOutsideDrop(game, px, py - 28f, pw, ph + 56f, lClick, rClick);
    }

    private void drawCreativeTab(int tabIdx, int slotCol, boolean top, boolean selected, int iconId, String name,
                                 float px, float py, boolean lClick) {
        float tx = (slotCol == 6) ? (px + 195 - 26) : (px + slotCol * 27);
        float ty = top ? (py - 28) : (py + 132);
        Textures.Tex tex = top ? (selected ? tTabTopSel[slotCol] : tTabTopUnsel[slotCol])
                : (selected ? tTabBotSel[slotCol] : tTabBotUnsel[slotCol]);
        if (tex != null) {
            drawTex(tex, tx, ty, 26, 32, 0, 0, tex.w, tex.h, 0xFFFFFFFF);
        } else {
            rect(tx, ty, 26, 28, selected ? 0xFFC6C6C6 : 0xFF8B8B8B);
        }
        float iy = top ? (ty + (selected ? 8 : 10)) : (ty + (selected ? 8 : 6));
        drawItem(new Item.Stack(iconId, 1), tx + 5, iy, 16);
        if (mx >= tx && mx <= tx + 26 && my >= ty && my <= ty + 28) {
            hoverTooltip = name; tooltipX = mx; tooltipY = my;
            if (lClick && creativeTab != tabIdx) {
                creativeTab = tabIdx;
                creativeScroll = 0;
                Audio.click();
            }
        }
    }

    private void drawPlayerInvSlots(Player p, float x, float y, boolean lClick, boolean rClick, boolean shift,
                                    Item.Stack[] shiftTarget, int tStart, int tEnd, boolean allowArmorShift, boolean drawBg) {
        for (int i = 0; i < 27; i++) {
            Item.Stack[] dst = shiftTarget != null ? shiftTarget : p.inv;
            slotInteract(p, p.inv, 9 + i, "pi_" + (9 + i), x + (i % 9) * 18, y + (i / 9) * 18, lClick, rClick, shift,
                    dst, shiftTarget != null ? tStart : 0, shiftTarget != null ? tEnd : 9, allowArmorShift ? -2 : -1, drawBg);
        }
        for (int i = 0; i < 9; i++) {
            Item.Stack[] dst = shiftTarget != null ? shiftTarget : p.inv;
            slotInteract(p, p.inv, i, "pi_" + i, x + i * 18, y + 58, lClick, rClick, shift,
                    dst, shiftTarget != null ? tStart : 9, shiftTarget != null ? tEnd : 36, allowArmorShift ? -2 : -1, drawBg);
        }
    }

    private void drawSlotBg(float x, float y) {
        rect(x, y, 18, 18, 0xFF8B8B8B);
        rect(x, y, 17, 1, 0xFF373737);
        rect(x, y, 1, 17, 0xFF373737);
        rect(x + 1, y + 17, 17, 1, 0xFFFFFFFF);
        rect(x + 17, y + 1, 1, 17, 0xFFFFFFFF);
    }

    /**
     * Full Minecraft slot interaction:
     * - LMB click: pick/place/swap/merge + Double-Click stack collect
     * - LMB hold & drag across slots: evenly splits cursor stack across visited slots!
     * - RMB click: split stack in half / place 1
     * - RMB hold & drag across slots: paints 1 item into each visited slot smoothly!
     * - Shift+LMB: quick move (auto-equips armor when in Survival Inventory!)
     * armorFilter: >=0 means only that armor slot accepted; -2 means normal slot allowing Shift-equip to armor; -1 normal.
     */
    public boolean pendingHoverDrop, pendingHoverDropAll;
    private Game curGame;

    private void slotInteract(Player p, Item.Stack[] arr, int idx, String slotKey, float x, float y,
                              boolean lClick, boolean rClick, boolean shift,
                              Item.Stack[] shiftDst, int dStart, int dEnd, int armorFilter, boolean drawBg) {
        if (drawBg) drawSlotBg(x, y);
        Item.Stack st = arr[idx];
        drawItem(st, x + 1, y + 1, 16);
        if (mx < x || mx >= x + 18 || my < y || my >= y + 18) return;
        rect(x + 1, y + 1, 16, 16, 0x60FFFFFF);
        if (!Item.empty(st)) { hoverTooltip = st.tooltipText(); tooltipX = mx; tooltipY = my; }

        boolean canAcceptCursor = Item.empty(p.cursor) || (armorFilter == -3 ? !Block.isShulkerBox(p.cursor.id)
                : (armorFilter < 0
                || (Item.isArmor(p.cursor.id) && Item.armorSlot(p.cursor.id) == armorFilter)
                || (armorFilter == 0 && Item.isHelmetWearable(p.cursor.id))));
        boolean bindingLock = armorFilter >= 0 && curWorld != null && curWorld.gameMode != 1
                && !Item.empty(st) && st.getEnchant("curse_of_binding") > 0;

        if (pendingHoverDrop && invDragMode == 0 && !Item.empty(st) && !bindingLock && curGame != null) {
            pendingHoverDrop = false;
            int cnt = pendingHoverDropAll ? st.count : 1;
            org.joml.Vector3f d = p.lookDir();
            curGame.entities.spawnDrop(p.x + d.x * 0.5, p.eyeY() - 0.2, p.z + d.z * 0.5,
                    st.withCount(cnt), d.x * 0.30, d.y * 0.25 + 0.08, d.z * 0.30, 22);
            st.count -= cnt;
            if (st.count <= 0) arr[idx] = null;
            p.onSelectChanged();
            Audio.pop();
            return;
        }

        // 1. Active RMB Hold-and-Drag (paint 1 per slot!)
        if (invDragMode == 2 && Input.buttons[GLFW_MOUSE_BUTTON_RIGHT] && !Item.empty(p.cursor) && canAcceptCursor) {
            if (!dragKeys.contains(slotKey)) {
                boolean ok = Item.empty(st) || (st.same(p.cursor) && st.count < st.max());
                if (ok) {
                    dragKeys.add(slotKey);
                    if (Item.empty(st)) arr[idx] = p.cursor.withCount(1);
                    else st.count++;
                    if (--p.cursor.count <= 0) { p.cursor = null; finishDrag(); }
                    p.onSelectChanged();
                }
            }
            return;
        }

        // 2. Active LMB Hold-and-Drag (even stack split across visited slots!)
        if (invDragMode == 1 && Input.buttons[GLFW_MOUSE_BUTTON_LEFT] && armorFilter < 0 && !Item.empty(dragTemplate)
                && !(armorFilter == -3 && Block.isShulkerBox(dragTemplate.id))) {
            if (!dragKeys.contains(slotKey)) {
                boolean ok = Item.empty(st) || (st.same(dragTemplate) && dragTemplate.max() > 1 && st.count < st.max());
                if (ok && dragSlots.size() < dragStartCursorCnt) {
                    dragKeys.add(slotKey);
                    dragSlots.add(new SlotRef(arr, idx, slotKey));
                    dragBaseCounts.add(Item.empty(st) ? 0 : st.count);
                    redistributeLmbDrag(p);
                }
            }
            return;
        }

        if (lClick) {
            double now = glfwGetTime();
            // Double-click LMB collects matching items from inventory into cursor!
            if (!Item.empty(p.cursor) && Item.empty(st) && slotKey.equals(lastLClickKey) && now - lastLClickTime < 0.30 && p.cursor.max() > 1) {
                for (int i = 0; i < 36 && p.cursor.count < p.cursor.max(); i++) {
                    if (p.inv[i] != null && p.inv[i].same(p.cursor)) {
                        int take = Math.min(p.inv[i].count, p.cursor.max() - p.cursor.count);
                        p.cursor.count += take;
                        if ((p.inv[i].count -= take) <= 0) p.inv[i] = null;
                    }
                }
                lastLClickTime = 0;
                p.onSelectChanged();
                return;
            }
            lastLClickTime = now;
            lastLClickKey = slotKey;

            if (bindingLock) return;
            if (shift && !Item.empty(st)) {
                if (armorFilter == -2 && (Item.isArmor(st.id) || Item.isHelmetWearable(st.id))) {
                    int as = Item.isArmor(st.id) ? Item.armorSlot(st.id) : 0;
                    if (Item.empty(p.armor[as])) {
                        p.armor[as] = st.withCount(1);
                        if (--st.count <= 0) arr[idx] = null;
                        p.onSelectChanged();
                        return;
                    }
                }
                if (openFurnace != null && arr == p.inv && shiftDst == p.inv) {
                    boolean isFuel = Recipes.fuel.containsKey(st.id);
                    boolean isSmelt = (openFurnace.type == 1 ? Recipes.blastSmelt : (openFurnace.type == 2 ? Recipes.smokeSmelt : Recipes.smelt)).containsKey(st.id);
                    if (isSmelt || isFuel) {
                        int beforeCnt = st.count;
                        int targetSlot = isSmelt ? 0 : 1;
                        quickMove(arr, idx, furnaceSlotsBuf, targetSlot, targetSlot + 1);
                        openFurnace.input = furnaceSlotsBuf[0];
                        openFurnace.fuel = furnaceSlotsBuf[1];
                        if (arr[idx] == null || arr[idx].count != beforeCnt) {
                            p.onSelectChanged();
                            return;
                        }
                    }
                }
                if (shiftDst == enchSlots && arr == p.inv) {
                    if (st.id == Item.LAPIS) {
                        quickMove(arr, idx, enchSlots, 1, 2);
                    } else if (Enchantments.isEnchantableOnTable(st)) {
                        quickMove(arr, idx, enchSlots, 0, 1);
                    }
                    p.onSelectChanged();
                    return;
                }
                if (shiftDst != null && !(openShulker != null && shiftDst == openShulker.items && Block.isShulkerBox(st.id))) {
                    quickMove(arr, idx, shiftDst, dStart, dEnd);
                }
            } else if (Item.empty(p.cursor)) {
                p.cursor = st; arr[idx] = null;
            } else if (!canAcceptCursor) {
                return;
            } else if (armorFilter >= 0) {
                if (Item.empty(st)) {
                    arr[idx] = p.cursor.withCount(1);
                    if (--p.cursor.count <= 0) p.cursor = null;
                } else if (p.cursor.count == 1) {
                    Item.Stack tmp = st; arr[idx] = p.cursor; p.cursor = tmp;
                }
            } else if (Item.empty(st)) {
                if (p.cursor.count > 1 && armorFilter < 0) {
                    // Start LMB drag (if user releases immediately on 1 slot, full stack stays placed there!)
                    invDragMode = 1;
                    dragStartCursorCnt = p.cursor.count;
                    dragTemplate = p.cursor.copy();
                    dragSlots.clear(); dragKeys.clear(); dragBaseCounts.clear();
                    dragKeys.add(slotKey);
                    dragSlots.add(new SlotRef(arr, idx, slotKey));
                    dragBaseCounts.add(0);
                    arr[idx] = p.cursor;
                    p.cursor = null;
                } else {
                    arr[idx] = p.cursor; p.cursor = null;
                }
            } else if (st.same(p.cursor) && st.count < st.max()) {
                int add = Math.min(p.cursor.count, st.max() - st.count);
                st.count += add;
                if ((p.cursor.count -= add) <= 0) p.cursor = null;
            } else {
                Item.Stack tmp = st; arr[idx] = p.cursor; p.cursor = tmp;
            }
            p.onSelectChanged();
        } else if (rClick) {
            if (bindingLock) return;
            if (Item.empty(p.cursor) && !Item.empty(st)) {
                int half = (st.count + 1) / 2;
                p.cursor = st.withCount(half);
                if ((st.count -= half) <= 0) arr[idx] = null;
            } else if (!Item.empty(p.cursor) && canAcceptCursor) {
                if (armorFilter >= 0) {
                    if (Item.empty(st)) {
                        arr[idx] = p.cursor.withCount(1);
                        if (--p.cursor.count <= 0) p.cursor = null;
                    }
                } else {
                    boolean ok = Item.empty(st) || (st.same(p.cursor) && st.count < st.max());
                    if (ok) {
                        if (Item.empty(st)) arr[idx] = p.cursor.withCount(1);
                        else st.count++;
                        if (--p.cursor.count <= 0) p.cursor = null;
                        else {
                            // Start RMB hold-and-drag painting!
                            invDragMode = 2;
                            dragKeys.clear();
                            dragKeys.add(slotKey);
                        }
                    }
                }
            }
            p.onSelectChanged();
        }
    }

    private void redistributeLmbDrag(Player p) {
        int n = dragSlots.size();
        if (n <= 0 || Item.empty(dragTemplate)) return;
        int each = dragStartCursorCnt / n;
        int rem = dragStartCursorCnt;
        int max = dragTemplate.max();
        for (int i = 0; i < n; i++) {
            SlotRef sr = dragSlots.get(i);
            int base = dragBaseCounts.get(i);
            int add = Math.min(each, max - base);
            sr.arr[sr.idx] = dragTemplate.withCount(base + add);
            rem -= add;
        }
        if (openFurnace != null) { openFurnace.input = furnaceSlotsBuf[0]; openFurnace.fuel = furnaceSlotsBuf[1]; openFurnace.output = furnaceSlotsBuf[2]; }
        if (openBrewing != null) { openBrewing.fuelSlot = brewingSlotsBuf[0]; openBrewing.ingredient = brewingSlotsBuf[1]; }
        p.cursor = rem > 0 ? dragTemplate.withCount(rem) : null;
        p.onSelectChanged();
    }

    private void slotOutputOnly(Player p, Item.Stack[] arr, int idx, float x, float y, boolean lClick, boolean shift, boolean drawBg) {
        if (drawBg) drawSlotBg(x, y);
        Item.Stack st = arr[idx];
        drawItem(st, x + 1, y + 1, 16);
        if (mx < x || mx >= x + 18 || my < y || my >= y + 18) return;
        rect(x + 1, y + 1, 16, 16, 0x60FFFFFF);
        if (!Item.empty(st)) { hoverTooltip = st.tooltipText(); tooltipX = mx; tooltipY = my; }
        if (lClick && !Item.empty(st)) {
            if (shift) { if (p.addItem(st)) arr[idx] = null; }
            else if (Item.empty(p.cursor)) { p.cursor = st; arr[idx] = null; }
            else if (p.cursor.same(st) && p.cursor.count + st.count <= p.cursor.max()) { p.cursor.count += st.count; arr[idx] = null; }
        }
    }

    private void craftOutputSlot(Player p, Item.Stack[] grid, int gw, Item.Stack out, float x, float y, boolean lClick, boolean rClick, boolean shift, boolean drawBg) {
        if (drawBg) drawSlotBg(x, y);
        drawItem(out, x + 1, y + 1, 16);
        if (mx < x || mx >= x + 18 || my < y || my >= y + 18) return;
        rect(x + 1, y + 1, 16, 16, 0x60FFFFFF);
        if (!Item.empty(out)) { hoverTooltip = out.tooltipText(); tooltipX = mx; tooltipY = my; }
        if ((lClick || rClick) && !Item.empty(out)) {
            if (shift) {
                int safety = 64;
                while (safety-- > 0) {
                    Item.Stack cur = Recipes.match(grid, gw);
                    if (Item.empty(cur) || !p.canFit(cur) || !p.addItem(cur.copy())) break;
                    if (curWorld != null) {
                        curWorld.stats.itemsCrafted += cur.count;
                    curWorld.progress.craft(cur.id,grid);
                        if (cur.id == Item.tool(1, Item.TT_PICK)) curWorld.grantAdvancement("upgrade_tools");
                    }
                    consumeCraftGrid(p, grid);
                }
            } else if (Item.empty(p.cursor)) {
                p.cursor = out.copy();
                if (curWorld != null) {
                    curWorld.stats.itemsCrafted += out.count;
                    curWorld.progress.craft(out.id,grid);
                    if (out.id == Item.tool(1, Item.TT_PICK)) curWorld.grantAdvancement("upgrade_tools");
                }
                consumeCraftGrid(p, grid);
            } else if (p.cursor.same(out) && p.cursor.count + out.count <= p.cursor.max()) {
                p.cursor.count += out.count;
                if (curWorld != null) {
                    curWorld.stats.itemsCrafted += out.count;
                    curWorld.progress.craft(out.id,grid);
                    if (out.id == Item.tool(1, Item.TT_PICK)) curWorld.grantAdvancement("upgrade_tools");
                }
                consumeCraftGrid(p, grid);
            }
        }
    }

    private static void consumeCraftGrid(Player p, Item.Stack[] grid) {
        for (int i = 0; i < grid.length; i++) {
            Item.Stack s = grid[i];
            if (Item.empty(s)) continue;
            int remId = Recipes.remainder(s.id);
            if (--s.count <= 0) {
                grid[i] = remId > 0 ? new Item.Stack(remId, 1) : null;
            } else if (remId > 0 && p != null) {
                p.addItem(new Item.Stack(remId, 1));
            }
        }
    }

    private static void quickMove(Item.Stack[] src, int idx, Item.Stack[] dst, int start, int end) {
        Item.Stack s = src[idx];
        if (Item.empty(s)) return;
        int max = s.max();
        if (max > 1) {
            for (int i = start; i < end; i++) {
                if (dst[i] != null && dst[i].same(s) && dst[i].count < max) {
                    int add = Math.min(s.count, max - dst[i].count);
                    dst[i].count += add;
                    if ((s.count -= add) <= 0) { src[idx] = null; return; }
                }
            }
        }
        for (int i = start; i < end; i++) if (Item.empty(dst[i])) { dst[i] = s.copy(); src[idx] = null; return; }
    }

    private void handleOutsideDrop(Game game, float px, float py, float pw, float ph, boolean lClick) {
        handleOutsideDrop(game, px, py, pw, ph, lClick, curRClick);
    }

    private boolean curRClick;

    private void handleOutsideDrop(Game game, float px, float py, float pw, float ph, boolean lClick, boolean rClick) {
        if (invDragMode != 0 || (!lClick && !rClick) || Item.empty(game.player.cursor)) return;
        if (mx < px || mx > px + pw || my < py || my > py + ph) {
            Player p = game.player;
            org.joml.Vector3f d = p.lookDir();
            if (lClick) {
                game.entities.spawnDrop(p.x + d.x * 0.6, p.eyeY() - 0.2, p.z + d.z * 0.6, p.cursor, d.x * 0.28, 0.1, d.z * 0.28, 25);
                p.cursor = null;
            } else {
                game.entities.spawnDrop(p.x + d.x * 0.6, p.eyeY() - 0.2, p.z + d.z * 0.6, p.cursor.withCount(1), d.x * 0.28, 0.1, d.z * 0.28, 25);
                if (--p.cursor.count <= 0) p.cursor = null;
            }
        }
    }

    private void drawRecipeButton(float bx, float by, boolean lClick) {
        boolean hov = mx >= bx && mx <= bx + 20f && my >= by && my <= by + 18f;
        Textures.Tex bt = (hov && tRecipeBtnHov != null) ? tRecipeBtnHov : tRecipeBtn;
        if (bt != null) drawTex(bt, bx, by, 20f, 18f, 0, 0, bt.w, bt.h, 0xFFFFFFFF);
        else mcButton("R", bx, by, 20f, 18f, false);
        if (hov) {
            setTooltip("Книга рецептов");
            if (lClick) {
                recipeBookOpen = !recipeBookOpen;
                recipeSearchFocused = false;
                ghostRecipe = null;
                Audio.click();
            }
        }
    }

    private void drawGhostRecipe(Item.Stack[] grid, int gridSize, float gx, float gy) {
        if (ghostRecipe == null || !Recipes.fitsGrid(ghostRecipe, gridSize)) return;
        int totalSlots = ghostRecipe.shapeless ? ghostRecipe.in.length : (ghostRecipe.w * ghostRecipe.h);
        for (int idx = 0; idx < totalSlots; idx++) {
            int ing = ghostRecipe.in[idx];
            if (ing == 0) continue;
            int col = ghostRecipe.shapeless ? (idx % gridSize) : (idx % ghostRecipe.w);
            int row = ghostRecipe.shapeless ? (idx / gridSize) : (idx / ghostRecipe.w);
            int gi = row * gridSize + col;
            if (gi >= grid.length || !Item.empty(grid[gi])) continue;
            float sx = gx + col * 18f, sy = gy + row * 18f;
            rect(sx + 1f, sy + 1f, 16f, 16f, 0x55FF3333);
            drawItem(new Item.Stack(Recipes.previewItemId(ing), 1), sx + 1f, sy + 1f, 16f);
        }
    }

    private void renderRecipeBookPanel(Player p, Item.Stack[] grid, int gridSize, float rbx, float rby, boolean lClick, boolean shift) {
        String[] tabNames = {"Поиск", "Снаряжение", "Строительство", "Разное", "Редстоун"};
        int[] tabIcons = {Item.COMPASS, Item.tool(4, Item.TT_AXE), Block.BRICKS, Item.LAVA_BUCKET, Item.REDSTONE};
        for (int t = 0; t < 5; t++) {
            boolean sel = (t == recipeTab);
            float tx = rbx - (sel ? 32f : 29f);
            float ty = rby + 3f + t * 27f;
            Textures.Tex tt = sel ? tRecipeTabSel : tRecipeTab;
            if (tt != null) drawTex(tt, tx, ty, 35f, 27f, 0, 0, tt.w, tt.h, 0xFFFFFFFF);
            else rect(tx, ty, 32f, 25f, sel ? 0xFFC6C6C6 : 0xFF777777);
            drawItem(new Item.Stack(tabIcons[t], 1), tx + 8f, ty + 5f, 16f);
            if (mx >= tx && mx <= rbx && my >= ty && my <= ty + 26f) {
                setTooltip(tabNames[t]);
                if (lClick && recipeTab != t) {
                    recipeTab = t;
                    recipePage = 0;
                    recipeSearchFocused = false;
                    Audio.click();
                }
            }
        }

        if (tRecipeBook != null) drawTex(tRecipeBook, rbx, rby, 147f, 166f, 1, 1, 147, 166, 0xFFFFFFFF);
        else mcPanel(rbx, rby, 147f, 166f);

        if (tSearchIcon != null) drawTex(tSearchIcon, rbx + 10f, rby + 14f, 12f, 12f, 0, 0, tSearchIcon.w, tSearchIcon.h, 0xFFFFFFFF);
        float sbx = rbx + 25f, sby = rby + 13f, sbw = 81f, sbh = 14f;
        rect(sbx, sby, sbw, sbh, recipeSearchFocused ? 0xFF000000 : 0xFF181818);
        rect(sbx, sby, sbw, 1f, recipeSearchFocused ? 0xFFFFFFFF : 0xFF606060);
        if (lClick) {
            recipeSearchFocused = (mx >= sbx && mx <= sbx + sbw && my >= sby && my <= sby + sbh);
        }
        String qTxt = recipeSearch + (recipeSearchFocused && (((int) (glfwGetTime() * 2)) & 1) == 0 ? "_" : "");
        if (qTxt.isEmpty() && !recipeSearchFocused) Font.draw("Поиск...", sbx + 3f, sby + 3f, 0.9f, 0xFF888888, false);
        else Font.draw(qTxt, sbx + 3f, sby + 3f, 0.9f, 0xFFFFFFFF, false);

        float fbx = rbx + 110f, fby = rby + 12f;
        boolean fHov = mx >= fbx && mx <= fbx + 26f && my >= fby && my <= fby + 16f;
        Textures.Tex fTex = recipeOnlyCraftable ? (fHov ? tRecipeFilterOnHov : tRecipeFilterOn)
                : (fHov ? tRecipeFilterOffHov : tRecipeFilterOff);
        if (fTex != null) drawTex(fTex, fbx, fby, 26f, 16f, 0, 0, fTex.w, fTex.h, 0xFFFFFFFF);
        else rect(fbx, fby, 26f, 16f, recipeOnlyCraftable ? 0xFF44AA44 : 0xFF666666);
        if (fHov) {
            setTooltip(recipeOnlyCraftable ? "Показаны доступные" : "Показать все");
            if (lClick) {
                recipeOnlyCraftable = !recipeOnlyCraftable;
                recipePage = 0;
                Audio.click();
            }
        }

        String q = recipeSearch.trim().toLowerCase();
        List<Recipes.R> shown = new ArrayList<>();
        for (Recipes.R r : Recipes.allRecipes()) {
            if (!Recipes.fitsGrid(r, gridSize)) continue;
            if (recipeTab > 0 && Recipes.recipeCategory(r) != recipeTab) continue;
            if (!q.isEmpty()) {
                String nm = Item.name[r.out.id] != null ? Item.name[r.out.id].toLowerCase() : "";
                String ky = Item.key[r.out.id] != null ? Item.key[r.out.id].toLowerCase() : "";
                if (!nm.contains(q) && !ky.contains(q)) continue;
            }
            if (recipeOnlyCraftable && !Recipes.canCraft(r, p.inv, grid)) continue;
            shown.add(r);
        }

        int perPage = 20;
        int totalPages = Math.max(1, (shown.size() + perPage - 1) / perPage);
        if (Input.scroll != 0 && mx >= rbx && mx <= rbx + 147f && my >= rby && my <= rby + 166f) {
            recipePage -= (int) Math.signum(Input.scroll);
        }
        recipePage = Math.max(0, Math.min(totalPages - 1, recipePage));

        int start = recipePage * perPage;
        for (int s = 0; s < perPage && start + s < shown.size(); s++) {
            Recipes.R r = shown.get(start + s);
            int col = s % 5, row = s / 5;
            float sx = rbx + 11f + col * 25f, sy = rby + 31f + row * 25f;
            boolean ok = Recipes.canCraft(r, p.inv, grid);
            Textures.Tex stex = ok ? tRecipeSlotOk : tRecipeSlotNo;
            if (stex != null) drawTex(stex, sx, sy, 25f, 25f, 0, 0, stex.w, stex.h, 0xFFFFFFFF);
            else rect(sx, sy, 24f, 24f, ok ? 0xFF709070 : 0xFF905050);
            drawItem(new Item.Stack(r.out.id, 1), sx + 4f, sy + 4f, 16f);
            if (mx >= sx && mx <= sx + 24f && my >= sy && my <= sy + 24f) {
                rect(sx + 2f, sy + 2f, 20f, 20f, 0x44FFFFFF);
                setTooltip((Item.name[r.out.id] != null ? Item.name[r.out.id] : "?") + " (" + Recipes.ingredientSummary(r) + ")");
                if (lClick) {
                    if (Recipes.populateCraftGrid(r, p, grid, gridSize, shift)) {
                        ghostRecipe = null;
                    } else {
                        ghostRecipe = r;
                        ghostTimer = 5.0f;
                    }
                }
            }
        }

        float pyBtn = rby + 137f;
        float prevX = rbx + 38f, nextX = rbx + 93f;
        boolean pHov = recipePage > 0 && mx >= prevX && mx <= prevX + 12f && my >= pyBtn && my <= pyBtn + 17f;
        boolean nHov = recipePage < totalPages - 1 && mx >= nextX && mx <= nextX + 12f && my >= pyBtn && my <= pyBtn + 17f;
        if (recipePage > 0 && tRecipePrev != null) {
            Textures.Tex pt = (pHov && tRecipePrevHov != null) ? tRecipePrevHov : tRecipePrev;
            drawTex(pt, prevX, pyBtn, 12f, 17f, 0, 0, pt.w, pt.h, 0xFFFFFFFF);
            if (pHov && lClick) { recipePage--; Audio.click(); }
        }
        if (recipePage < totalPages - 1 && tRecipeNext != null) {
            Textures.Tex nt = (nHov && tRecipeNextHov != null) ? tRecipeNextHov : tRecipeNext;
            drawTex(nt, nextX, pyBtn, 12f, 17f, 0, 0, nt.w, nt.h, 0xFFFFFFFF);
            if (nHov && lClick) { recipePage++; Audio.click(); }
        }
        Font.drawCentered((recipePage + 1) + "/" + totalPages, rbx + 72f, rby + 142f, 1f, 0xFFFFFFFF, true);
    }

    public void closeContainer(Game game) {
        finishDrag();
        ghostRecipe = null;
        recipeSearchFocused = false;
        Player p = game.player;
        if (!Item.empty(p.cursor)) { if (!p.addItem(p.cursor)) game.entities.spawnDrop(p.x, p.y + 1, p.z, p.cursor); p.cursor = null; }
        for (int i = 0; i < 4; i++) if (!Item.empty(p.craft2x2[i])) { if (!p.addItem(p.craft2x2[i])) game.entities.spawnDrop(p.x, p.y + 1, p.z, p.craft2x2[i]); p.craft2x2[i] = null; }
        for (int i = 0; i < 9; i++) if (!Item.empty(craft3x3[i])) { if (!p.addItem(craft3x3[i])) game.entities.spawnDrop(p.x, p.y + 1, p.z, craft3x3[i]); craft3x3[i] = null; }
        for (int i = 0; i < 2; i++) if (!Item.empty(tradeIn[i])) { if (!p.addItem(tradeIn[i])) game.entities.spawnDrop(p.x, p.y + 1, p.z, tradeIn[i]); tradeIn[i] = null; }
        for (int i = 0; i < 2; i++) if (!Item.empty(grindIn[i])) { if (!p.addItem(grindIn[i])) game.entities.spawnDrop(p.x, p.y + 1, p.z, grindIn[i]); grindIn[i] = null; }
        for (int i = 0; i < 2; i++) if (!Item.empty(enchSlots[i])) { if (!p.addItem(enchSlots[i])) game.entities.spawnDrop(p.x, p.y + 1, p.z, enchSlots[i]); enchSlots[i] = null; }
        for (int i = 0; i < 2; i++) if (!Item.empty(anvilIn[i])) { if (!p.addItem(anvilIn[i])) game.entities.spawnDrop(p.x, p.y + 1, p.z, anvilIn[i]); anvilIn[i] = null; }
        for (int i = 0; i < 3; i++) if (!Item.empty(smithingIn[i])) { if (!p.addItem(smithingIn[i])) game.entities.spawnDrop(p.x, p.y + 1, p.z, smithingIn[i]); smithingIn[i] = null; }
        anvilRename = "";
        lastAnvilTarget = null;
        if (!Item.empty(stonecutterIn[0])) { if (!p.addItem(stonecutterIn[0])) game.entities.spawnDrop(p.x, p.y + 1, p.z, stonecutterIn[0]); stonecutterIn[0] = null; }
        lastStonecutterId = 0;
        if (openChest != null) {
            openChest.isOpen = false;
            if (openChestTitle == null || openChestTitle.toLowerCase().contains("лодк")) {
                Audio.chestClose3D(p.x, p.y, p.z);
            }
            if (openChestIsTrapped && game.world != null) {
                openChestIsTrapped = false;
                game.world.redstone.onBlockChanged(game.world, openChestX, openChestY, openChestZ, Block.TRAPPED_CHEST, Block.TRAPPED_CHEST, game.entities);
            }
        }
        if (openShulker != null) {
            openShulker.viewers = Math.max(0, openShulker.viewers - 1);
            Audio.shulkerBoxClose(openShulkerX + 0.5, openShulkerY + 0.5, openShulkerZ + 0.5);
            openShulker = null;
        }
        if (game.screen == SCR_ENDER_CHEST) {
            if (openEnderChest != null) { openEnderChest.isOpen = false; openEnderChest = null; }
            Audio.chestClose3D(p.x, p.y, p.z);
        }
        if (openBarrel != null && game.world != null) {
            Audio.barrelClose(openBarrelX + 0.5, openBarrelY + 0.5, openBarrelZ + 0.5);
            int m = game.world.getMeta(openBarrelX, openBarrelY, openBarrelZ);
            if ((m & 4) != 0) game.world.setBlock(openBarrelX, openBarrelY, openBarrelZ, Block.BARREL, m & ~4, true);
        }
        openFurnace = null;
        openChest = null;
        openChestTitle = null;
        openBarrel = null;
        openSign = null;
        openBrewing = null;
        openLectern = null;
        openBookStack = null;
        bookSigning = false;
        bookSignTitle = "";
        bookPagesEdit.clear();
        stonecutterSel = -1;
        stonecutterScroll = 0;
        tradingVillager = null;
        draggingScroll = false;
        draggingScScroll = false;
    }

    public void shutdown() {
        if (panelFbo != 0) {
            glDeleteFramebuffers(panelFbo);
            glDeleteRenderbuffers(panelDepth);
            glDeleteTextures(panelTex);
            panelFbo = panelTex = panelDepth = panelW = panelH = 0;
        }
        source.dispose();
        displayed.dispose();
        if (mesh != null) mesh.delete();
        if (vb != null) vb.free();
    }

    // ---------------------------------------------------------------- Brigadier Chat Command Highlighter & Autocomplete
    public static final class Brigadier {
        public static final int COL_CMD = 0xFFAAAAAA, COL_ERR = 0xFFFF5555;
        public static final int[] ARG_COLS = {0xFF55FFFF, 0xFFFFFF55, 0xFF55FF55, 0xFFFF55FF, 0xFFFFAA00};
        private static final String[] CMDS = {
                "advancement", "attribute", "clear", "clone", "coords", "damage", "diff", "difficulty", "dimension",
                "effect", "enchant", "execute", "experience", "feed", "fill", "fillbiome", "fly",
                "gamemode", "gamerule", "give", "gm", "heal", "help", "item", "kill", "locate",
                "me", "msg", "particle", "playsound", "random", "save", "say", "scoreboard", "seed",
                "setblock", "setworldspawn", "spawn", "spawnpoint", "spreadplayers", "stopsound", "summon",
                "tag", "teleport", "tell", "tellraw", "tick", "time", "title", "tp", "w", "weather", "worldborder", "xp"
        };
        private static final String[] MOBS = MobRegistry.allKeys();
        private static final String[] ENCHANTS = Enchantments.allKeys();
        private static final String[] EFFECTS = StatusEffects.allKeys();
        private static final String[] MODES = {"survival", "creative", "adventure", "spectator", "0", "1", "2", "3"};
        private static final String[] DIFFS = {"peaceful", "easy", "normal", "hard", "0", "1", "2", "3"};
        private static final String[] TIME_PRESETS = {"day", "noon", "sunset", "night", "midnight"};
        private static final String[] TIME_QUERIES = {"daytime", "gametime", "day"};
        private static final String[] WEATHER_MODES = {"clear", "rain", "thunder"};
        private static final String[] SELECTORS = {"@p", "@a", "@r", "@e", "@s", "@n"};
        private static final String[] KILL_TARGETS = {"@e", "@s", "@p", "mobs", "hostile", "items", "all", "self"};
        private static final String[] STRUCTURES = {
                "village", "stronghold", "desert_pyramid", "igloo", "shipwreck", "ruined_portal",
                "mineshaft", "pillager_outpost", "jungle_pyramid", "swamp_hut", "buried_treasure",
                "desert_well", "trial_chambers", "fortress", "bastion", "end_city"
        };
        private static final String[] ATTRIBUTES = {
                "max_health", "movement_speed", "step_height", "block_interaction_range",
                "entity_interaction_range", "attack_damage", "attack_speed", "knockback_resistance",
                "gravity", "jump_strength", "scale"
        };
        private static final String[] DAMAGE_TYPES = {
                "generic", "fire", "in_fire", "lava", "fall", "drown", "freeze",
                "magic", "explosion", "starve", "wither", "cactus", "sweet_berry", "out_of_world"
        };
        private static final String[] PARTICLES = {
                "flame", "smoke", "large_smoke", "explosion", "heart", "portal",
                "crit", "bubble", "dust", "end_rod", "happy_villager", "witch"
        };

        public static final class Span {
            public final String text;
            public final int color;
            Span(String t, int c) { text = t; color = c; }
        }

        public static final class Result {
            public final List<Span> spans = new ArrayList<>();
            public final List<String> suggestions = new ArrayList<>();
            public int tokenStart;
            public String error;
            public String nextHint;
            public boolean exactMatch;
        }

        public static Result analyze(String input) {
            Result res = new Result();
            if (input == null || !input.startsWith("/")) return res;
            String body = input.substring(1);
            List<int[]> tokRanges = new ArrayList<>();
            int i = 0, depthSq = 0, depthCurly = 0;
            char q = 0;
            while (i < body.length()) {
                while (i < body.length() && body.charAt(i) == ' ') i++;
                if (i >= body.length()) break;
                int st = i;
                depthSq = 0; depthCurly = 0; q = 0;
                while (i < body.length()) {
                    char c = body.charAt(i);
                    if (q != 0) {
                        if (c == '\\' && i + 1 < body.length()) { i += 2; continue; }
                        if (c == q) q = 0;
                    } else {
                        if (c == '"' || c == '\'') q = c;
                        else if (c == '[') depthSq++;
                        else if (c == ']' && depthSq > 0) depthSq--;
                        else if (c == '{') depthCurly++;
                        else if (c == '}' && depthCurly > 0) depthCurly--;
                        else if (c == ' ' && depthSq == 0 && depthCurly == 0) break;
                    }
                    i++;
                }
                tokRanges.add(new int[]{st + 1, i + 1});
            }
            boolean trailingSpace = body.endsWith(" ") && q == 0 && depthSq == 0 && depthCurly == 0;
            if (tokRanges.isEmpty()) {
                res.spans.add(new Span("/", COL_CMD));
                res.tokenStart = 1;
                Collections.addAll(res.suggestions, CMDS);
                return res;
            }
            int[] cmdR = tokRanges.get(0);
            String cmdStr = input.substring(cmdR[0], cmdR[1]);
            String cmdLow = cmdStr.toLowerCase();
            if (cmdLow.startsWith("minecraft:")) cmdLow = cmdLow.substring(10);
            boolean validCmd = isKnownCmd(cmdLow);

            if (cmdR[0] > 1) res.spans.add(new Span(input.substring(0, cmdR[0]), COL_CMD));
            else res.spans.add(new Span("/", validCmd ? COL_CMD : COL_ERR));
            res.spans.add(new Span(cmdStr, validCmd ? COL_CMD : COL_ERR));

            if (!validCmd) {
                res.tokenStart = cmdR[0];
                for (String c : CMDS) if (c.startsWith(cmdLow)) res.suggestions.add(c);
                res.error = "Неизвестная команда: /" + cmdStr;
                if (cmdR[1] < input.length()) res.spans.add(new Span(input.substring(cmdR[1]), COL_ERR));
                return res;
            }

            if (tokRanges.size() == 1 && !trailingSpace) {
                res.tokenStart = cmdR[0];
                for (String c : CMDS) if (c.startsWith(cmdLow)) res.suggestions.add(c);
                res.exactMatch = true;
                res.nextHint = hintForArg(cmdLow, 0, tokRanges, input);
                return res;
            }

            int prevEnd = cmdR[1];
            for (int a = 1; a < tokRanges.size(); a++) {
                int[] r = tokRanges.get(a);
                if (r[0] > prevEnd) res.spans.add(new Span(input.substring(prevEnd, r[0]), 0xFFFFFFFF));
                String arg = input.substring(r[0], r[1]);
                boolean ok = validateArg(cmdLow, a - 1, arg, tokRanges, input);
                if (!ok && res.error == null) res.error = "Некорректный аргумент: " + arg;
                res.spans.add(new Span(arg, ok ? ARG_COLS[(a - 1) % ARG_COLS.length] : COL_ERR));
                prevEnd = r[1];
            }
            if (prevEnd < input.length()) res.spans.add(new Span(input.substring(prevEnd), 0xFFFFFFFF));

            int curArgIdx = trailingSpace ? (tokRanges.size() - 1) : (tokRanges.size() - 2);
            String curPrefix = trailingSpace ? "" : input.substring(tokRanges.get(tokRanges.size() - 1)[0], tokRanges.get(tokRanges.size() - 1)[1]);
            res.tokenStart = trailingSpace ? input.length() : tokRanges.get(tokRanges.size() - 1)[0];
            fillArgSuggestions(cmdLow, curArgIdx, curPrefix.toLowerCase(), tokRanges, input, res);
            res.nextHint = hintForArg(cmdLow, trailingSpace ? curArgIdx : curArgIdx + 1, tokRanges, input);
            return res;
        }

        private static String tokStr(List<int[]> tok, String input, int tokIdx) {
            if (tokIdx >= tok.size()) return "";
            return input.substring(tok.get(tokIdx)[0], tok.get(tokIdx)[1]).toLowerCase();
        }

        private static boolean isKnownCmd(String c) {
            for (String k : CMDS) if (k.equals(c)) return true;
            return false;
        }

        private static boolean isNum(String s) {
            try { Double.parseDouble(s); return true; } catch (Exception e) { return false; }
        }

        private static boolean isCoord(String s) {
            if (s.equals("~") || s.equals("^")) return true;
            if (s.startsWith("~") || s.startsWith("^")) return isNum(s.substring(1));
            return isNum(s);
        }

        private static boolean isSelector(String s) {
            if (s.startsWith("@p") || s.startsWith("@a") || s.startsWith("@r")
                    || s.startsWith("@e") || s.startsWith("@s") || s.startsWith("@n")) {
                return s.length() == 2 || (s.length() > 3 && s.charAt(2) == '[');
            }
            return !s.isEmpty() && !s.startsWith("-");
        }

        private static boolean isBlockName(String arg) {
            String clean = arg;
            int br = clean.indexOf('[');
            if (br >= 0) clean = clean.substring(0, br);
            String low = clean.toLowerCase();
            if (low.startsWith("minecraft:")) low = low.substring(10);
            if (low.equals("air") || low.equals("cave_air") || low.equals("void_air")) return true;
            int id = Item.findByName(clean);
            if (id >= 0 && id < Block.COUNT && Block.exists[id]) return true;
            for (int b = 0; b < Block.COUNT; b++) if (Block.exists[b] && Block.key[b] != null && Block.key[b].equalsIgnoreCase(low)) return true;
            return false;
        }

        private static boolean isItemSpecValid(String arg) {
            int br = arg.indexOf('[');
            String base = br >= 0 ? arg.substring(0, br) : arg;
            return Item.findByName(base) > 0;
        }

        private static boolean isBiomeValid(String arg) {
            String s = arg.toLowerCase();
            if (s.startsWith("minecraft:")) s = s.substring(10);
            for (String b : WorldGen.BIOME_KEYS) if (b.equalsIgnoreCase(s)) return true;
            return false;
        }

        private static boolean validateArg(String cmd, int idx, String arg, List<int[]> tok, String input) {
            String low = arg.toLowerCase();
            switch (cmd) {
                case "gm": case "gamemode":
                    if (idx > 0) return false;
                    for (String m : MODES) if (m.equals(low)) return true;
                    return low.equals("c") || low.equals("a") || low.equals("sp") || low.equals("s");
                case "difficulty": case "diff":
                    if (idx > 0) return false;
                    for (String d : DIFFS) if (d.equals(low)) return true;
                    return low.equals("p") || low.equals("e") || low.equals("n") || low.equals("h");
                case "time":
                    if (idx == 0) return low.equals("set") || low.equals("add") || low.equals("query");
                    if (idx == 1) {
                        String sub = tokStr(tok, input, 1);
                        if (sub.equals("set")) {
                            for (String tp : TIME_PRESETS) if (tp.equals(low)) return true;
                        } else if (sub.equals("query")) {
                            for (String tq : TIME_QUERIES) if (tq.equals(low)) return true;
                            return false;
                        }
                        return isNum(arg) || low.endsWith("d") || low.endsWith("s") || low.endsWith("t");
                    }
                    return false;
                case "weather":
                    if (idx == 0) return low.equals("clear") || low.equals("rain") || low.equals("thunder");
                    return idx == 1 && isNum(arg);
                case "tp": case "teleport":
                    if (idx == 0) return isSelector(arg) || isCoord(arg);
                    if (tok.size() >= 6 && isSelector(tokStr(tok, input, 1))) return idx <= 3 && isCoord(arg);
                    return idx < 3 && isCoord(arg);
                case "give":
                    if (tok.size() >= 3 && (tokStr(tok, input, 1).startsWith("@") || tokStr(tok, input, 1).equals("player") || tokStr(tok, input, 1).equals("игрок") || tokStr(tok, input, 1).equalsIgnoreCase(Settings.safePlayerName()))) {
                        if (idx == 0) return isSelector(arg);
                        if (idx == 1) return isItemSpecValid(arg);
                        if (idx == 2) return isNum(arg);
                        return false;
                    }
                    if (idx == 0) return isItemSpecValid(arg);
                    return idx == 1 && isNum(arg);
                case "spawn": case "summon":
                    if (idx == 0) {
                        String nm = low.startsWith("minecraft:") ? low.substring(10) : low;
                        for (String m : MOBS) if (m.equals(nm)) return true;
                        return false;
                    }
                    if (idx == 1) return isCoord(arg);
                    if (idx == 2 || idx == 3) return isCoord(arg);
                    return true;
                case "kill":
                    if (idx > 0) return false;
                    if (isSelector(arg)) return true;
                    for (String k : KILL_TARGETS) if (k.equals(low)) return true;
                    return false;
                case "locate":
                    if (idx == 0) {
                        if (low.equals("structure") || low.equals("biome")) return true;
                        String s = low.startsWith("minecraft:") ? low.substring(10) : low;
                        for (String st : STRUCTURES) if (st.equals(s)) return true;
                        return s.equals("pyramid") || s.equals("temple") || s.equals("outpost") || s.equals("jungle_temple")
                                || s.equals("witch_hut") || s.equals("nether_fortress") || s.equals("bastion_remnant");
                    }
                    if (idx == 1) {
                        String sub = tokStr(tok, input, 1);
                        if (sub.equals("biome")) return isBiomeValid(arg);
                        if (sub.equals("structure")) {
                            String s = low.startsWith("minecraft:") ? low.substring(10) : low;
                            for (String st : STRUCTURES) if (st.equals(s)) return true;
                            return false;
                        }
                    }
                    return false;
                case "dimension":
                    return idx == 0 && Commands.parseDimensionId(arg) >= 0;
                case "execute":
                    return !arg.isEmpty();
                case "gamerule":
                    if (idx == 0) {
                        for (String r : World.GameRules.NAMES) if (r.equalsIgnoreCase(arg)) return true;
                        return false;
                    }
                    if (idx == 1 && tok.size() > 1) {
                        String rn = input.substring(tok.get(1)[0], tok.get(1)[1]);
                        if (World.GameRules.isInt(rn)) return isNum(arg);
                        return low.equals("true") || low.equals("false");
                    }
                    return false;
                case "xp": case "experience":
                    if (idx == 0) return isNum(arg) || low.equals("add") || low.equals("set") || low.equals("query");
                    if (idx == 1) return isSelector(arg);
                    if (idx == 2) return isNum(low.endsWith("l") ? low.substring(0, low.length() - 1) : low);
                    return idx == 3 && (low.equals("points") || low.equals("levels"));
                case "effect":
                    if (idx == 0) return low.equals("give") || low.equals("clear");
                    if (idx == 1) return isSelector(arg);
                    if (idx == 2) return StatusEffects.get(low) != null;
                    if (idx == 3) return low.equals("infinite") || isNum(arg);
                    if (idx == 4) return isNum(arg);
                    return idx == 5 && (low.equals("true") || low.equals("false"));
                case "enchant":
                    if (idx == 0) return isSelector(arg);
                    if (idx == 1) return Enchantments.get(low) != null;
                    return idx == 2 && isNum(arg);
                case "damage":
                    if (idx == 0) return isSelector(arg);
                    if (idx == 1) return isNum(arg);
                    return idx != 2 || !arg.isEmpty();
                case "setblock":
                    if (idx <= 2) return isCoord(arg);
                    if (idx == 3) return isBlockName(arg);
                    return idx == 4 && (low.equals("replace") || low.equals("keep") || low.equals("destroy"));
                case "fill":
                    if (idx <= 5) return isCoord(arg);
                    if (idx == 6) return isBlockName(arg);
                    if (idx == 7) return low.equals("replace") || low.equals("keep") || low.equals("destroy") || low.equals("hollow") || low.equals("outline");
                    return idx == 8 && isBlockName(arg);
                case "clone":
                    if (idx <= 8) return isCoord(arg);
                    return idx == 9 && (low.equals("replace") || low.equals("masked"));
                case "fillbiome":
                    if (idx <= 5) return isCoord(arg);
                    return idx == 6 && isBiomeValid(arg);
                case "tick":
                    if (idx == 0) return low.equals("rate") || low.equals("query") || low.equals("freeze") || low.equals("unfreeze") || low.equals("step") || low.equals("sprint");
                    if (idx == 1) {
                        String sub = tokStr(tok, input, 1);
                        if (sub.equals("rate")) return isNum(arg);
                        if (sub.equals("step") || sub.equals("sprint")) return low.equals("stop") || isNum(arg);
                    }
                    return false;
                case "random":
                    if (idx == 0) return low.equals("value") || low.equals("roll") || low.equals("reset");
                    return idx <= 2;
                case "title":
                    if (idx == 0) return isSelector(arg);
                    if (idx == 1) return low.equals("title") || low.equals("subtitle") || low.equals("actionbar") || low.equals("clear") || low.equals("reset") || low.equals("times");
                    return true;
                case "scoreboard":
                    if (idx == 0) return low.equals("objectives") || low.equals("players");
                    return true;
                case "tag":
                    if (idx == 0) return isSelector(arg);
                    if (idx == 1) return low.equals("add") || low.equals("remove") || low.equals("list");
                    return idx == 2;
                case "attribute":
                    if (idx == 0) return isSelector(arg);
                    if (idx == 1) return !arg.isEmpty();
                    if (idx == 2) return low.equals("get") || low.equals("base");
                    return true;
                case "advancement":
                    if (idx == 0) return low.equals("grant") || low.equals("revoke");
                    if (idx == 1) return isSelector(arg);
                    if (idx == 2) return low.equals("only") || low.equals("everything");
                    return idx == 3;
                case "worldborder":
                    if (idx == 0) return low.equals("set") || low.equals("add") || low.equals("center") || low.equals("get") || low.equals("damage") || low.equals("warning");
                    return true;
                case "particle":
                    return idx != 0 || !arg.isEmpty();
                case "playsound": case "stopsound": case "say": case "me": case "tellraw": case "msg": case "tell": case "w":
                case "item": case "clear": case "setworldspawn": case "spawnpoint": case "spreadplayers":
                    return true;
                default: return false;
            }
        }

        private static void fillArgSuggestions(String cmd, int idx, String pref, List<int[]> tok, String input, Result res) {
            List<String> pool = new ArrayList<>();
            switch (cmd) {
                case "gm": case "gamemode": if (idx == 0) Collections.addAll(pool, MODES); break;
                case "difficulty": case "diff": if (idx == 0) Collections.addAll(pool, DIFFS); break;
                case "time":
                    if (idx == 0) { pool.add("set"); pool.add("add"); pool.add("query"); }
                    else if (idx == 1 && tok.size() > 1) {
                        String sub = tokStr(tok, input, 1);
                        if (sub.equals("set")) Collections.addAll(pool, TIME_PRESETS);
                        else if (sub.equals("query")) Collections.addAll(pool, TIME_QUERIES);
                    }
                    break;
                case "weather": if (idx == 0) Collections.addAll(pool, WEATHER_MODES); break;
                case "tp": case "teleport":
                    if (idx == 0) { Collections.addAll(pool, SELECTORS); pool.add("~"); pool.add("^"); }
                    else if (idx <= 3) { pool.add("~"); pool.add("^"); }
                    break;
                case "give":
                    if (idx == 0) {
                        Collections.addAll(pool, SELECTORS);
                        for (int id = 1; id < Item.MAX; id++) if (Item.exists[id] && Item.key[id] != null) pool.add(Item.key[id]);
                    } else if (idx == 1 && tokStr(tok, input, 1).startsWith("@")) {
                        for (int id = 1; id < Item.MAX; id++) if (Item.exists[id] && Item.key[id] != null) pool.add(Item.key[id]);
                    }
                    break;
                case "spawn": case "summon":
                    if (idx == 0) Collections.addAll(pool, MOBS);
                    else if (idx <= 3) { pool.add("~"); pool.add("^"); }
                    break;
                case "kill": if (idx == 0) Collections.addAll(pool, KILL_TARGETS); break;
                case "locate":
                    if (idx == 0) { pool.add("structure"); pool.add("biome"); Collections.addAll(pool, STRUCTURES); }
                    else if (idx == 1 && tokStr(tok, input, 1).equals("biome")) Collections.addAll(pool, WorldGen.BIOME_KEYS);
                    else if (idx == 1 && tokStr(tok, input, 1).equals("structure")) Collections.addAll(pool, STRUCTURES);
                    break;
                case "dimension":
                    if (idx == 0) { pool.add("overworld"); pool.add("the_nether"); pool.add("the_end"); }
                    break;
                case "execute":
                    if (idx == 0 || pref.isEmpty()) {
                        pool.add("as"); pool.add("at"); pool.add("positioned"); pool.add("in");
                        pool.add("if"); pool.add("unless"); pool.add("run");
                    }
                    break;
                case "gamerule":
                    if (idx == 0) Collections.addAll(pool, World.GameRules.NAMES);
                    else if (idx == 1 && tok.size() > 1) {
                        if (!World.GameRules.isInt(input.substring(tok.get(1)[0], tok.get(1)[1]))) { pool.add("true"); pool.add("false"); }
                    }
                    break;
                case "effect":
                    if (idx == 0) { pool.add("give"); pool.add("clear"); }
                    else if (idx == 1) Collections.addAll(pool, SELECTORS);
                    else if (idx == 2) Collections.addAll(pool, EFFECTS);
                    else if (idx == 3) { pool.add("30"); pool.add("60"); pool.add("infinite"); }
                    break;
                case "enchant":
                    if (idx == 0) Collections.addAll(pool, SELECTORS);
                    else if (idx == 1) Collections.addAll(pool, ENCHANTS);
                    break;
                case "damage":
                    if (idx == 0) Collections.addAll(pool, SELECTORS);
                    else if (idx == 2) Collections.addAll(pool, DAMAGE_TYPES);
                    break;
                case "setblock":
                    if (idx <= 2) { pool.add("~"); pool.add("^"); }
                    else if (idx == 3) addBlockKeys(pool);
                    else if (idx == 4) { pool.add("replace"); pool.add("keep"); pool.add("destroy"); }
                    break;
                case "fill":
                    if (idx <= 5) { pool.add("~"); pool.add("^"); }
                    else if (idx == 6 || idx == 8) addBlockKeys(pool);
                    else if (idx == 7) { pool.add("replace"); pool.add("keep"); pool.add("destroy"); pool.add("hollow"); pool.add("outline"); }
                    break;
                case "clone":
                    if (idx <= 8) { pool.add("~"); pool.add("^"); }
                    else if (idx == 9) { pool.add("replace"); pool.add("masked"); }
                    break;
                case "fillbiome":
                    if (idx <= 5) { pool.add("~"); pool.add("^"); }
                    else if (idx == 6) Collections.addAll(pool, WorldGen.BIOME_KEYS);
                    break;
                case "tick":
                    if (idx == 0) { pool.add("query"); pool.add("rate"); pool.add("freeze"); pool.add("unfreeze"); pool.add("step"); pool.add("sprint"); }
                    else if (idx == 1 && (tokStr(tok, input, 1).equals("step") || tokStr(tok, input, 1).equals("sprint"))) {
                        pool.add("10"); pool.add("100"); pool.add("stop");
                    }
                    break;
                case "random":
                    if (idx == 0) { pool.add("value"); pool.add("roll"); pool.add("reset"); }
                    else if (idx == 1) { pool.add("1..6"); pool.add("1..100"); }
                    break;
                case "title":
                    if (idx == 0) Collections.addAll(pool, SELECTORS);
                    else if (idx == 1) { pool.add("title"); pool.add("subtitle"); pool.add("actionbar"); pool.add("times"); pool.add("clear"); pool.add("reset"); }
                    break;
                case "scoreboard":
                    if (idx == 0) { pool.add("objectives"); pool.add("players"); }
                    else if (idx == 1) {
                        if (tokStr(tok, input, 1).equals("objectives")) {
                            pool.add("list"); pool.add("add"); pool.add("remove"); pool.add("setdisplay"); pool.add("modify");
                        } else {
                            pool.add("list"); pool.add("get"); pool.add("set"); pool.add("add"); pool.add("remove"); pool.add("reset");
                        }
                    } else if (idx == 3 && tokStr(tok, input, 1).equals("objectives") && tokStr(tok, input, 2).equals("setdisplay")) {
                        pool.add("sidebar"); pool.add("list"); pool.add("belowname");
                    } else if (idx == 3 && tokStr(tok, input, 1).equals("objectives") && tokStr(tok, input, 2).equals("add")) {
                        pool.add("dummy"); pool.add("health"); pool.add("level"); pool.add("xp"); pool.add("deathCount"); pool.add("totalKillCount");
                    }
                    break;
                case "tag":
                    if (idx == 0) Collections.addAll(pool, SELECTORS);
                    else if (idx == 1) { pool.add("add"); pool.add("remove"); pool.add("list"); }
                    break;
                case "attribute":
                    if (idx == 0) Collections.addAll(pool, SELECTORS);
                    else if (idx == 1) Collections.addAll(pool, ATTRIBUTES);
                    else if (idx == 2) { pool.add("get"); pool.add("base"); }
                    else if (idx == 3 && tokStr(tok, input, 3).equals("base")) { pool.add("get"); pool.add("set"); }
                    break;
                case "advancement":
                    if (idx == 0) { pool.add("grant"); pool.add("revoke"); }
                    else if (idx == 1) Collections.addAll(pool, SELECTORS);
                    else if (idx == 2) { pool.add("everything"); pool.add("only"); }
                    else if (idx == 3 && tokStr(tok, input, 3).equals("only")) {
                        for (var d : AdvancementBook.ALL) pool.add(d.path());
                    }
                    break;
                case "worldborder":
                    if (idx == 0) { pool.add("get"); pool.add("set"); pool.add("add"); pool.add("center"); pool.add("damage"); pool.add("warning"); }
                    break;
                case "particle":
                    if (idx == 0) Collections.addAll(pool, PARTICLES);
                    else if (idx <= 3) { pool.add("~"); pool.add("^"); }
                    break;
                case "xp": case "experience":
                    if (idx == 0) { pool.add("add"); pool.add("set"); pool.add("query"); }
                    else if (idx == 1) Collections.addAll(pool, SELECTORS);
                    else if (idx == 3) { pool.add("points"); pool.add("levels"); }
                    break;
            }
            for (String s : pool) {
                if (s.toLowerCase().startsWith(pref)) {
                    res.suggestions.add(s);
                    if (s.equalsIgnoreCase(pref)) res.exactMatch = true;
                }
            }
            if (res.suggestions.size() > 16 && pref.isEmpty()) {
                while (res.suggestions.size() > 16) res.suggestions.remove(res.suggestions.size() - 1);
            }
        }

        private static void addBlockKeys(List<String> pool) {
            pool.add("air");
            for (int id = 1; id < Block.COUNT; id++) {
                if (Block.exists[id] && Block.key[id] != null) pool.add(Block.key[id]);
            }
        }

        private static String hintForArg(String cmd, int idx, List<int[]> tok, String input) {
            switch (cmd) {
                case "gm": case "gamemode": return idx == 0 ? "<режим>" : null;
                case "difficulty": case "diff": return idx == 0 ? "<сложность>" : null;
                case "time": return idx == 0 ? "<set|add|query>" : (idx == 1 ? "<время|daytime|gametime|day>" : null);
                case "weather": return idx == 0 ? "<clear|rain|thunder>" : (idx == 1 ? "[сек]" : null);
                case "tp": case "teleport": return idx <= 3 ? "<x> <y> <z>" : null;
                case "give": return idx == 0 ? "[цель] <предмет> [кол-во]" : (idx == 1 ? "[кол-во]" : null);
                case "spawn": case "summon": return idx == 0 ? "<моб> [x y z | кол-во]" : (idx <= 3 ? "<x> <y> <z>" : null);
                case "kill": return idx == 0 ? "[цель]" : null;
                case "locate": return idx == 0 ? "<structure|biome>" : (idx == 1 ? "<id>" : null);
                case "dimension": return idx == 0 ? "<overworld|nether|end>" : null;
                case "gamerule": return idx == 0 ? "<правило>" : (idx == 1 ? "[значение]" : null);
                case "xp": case "experience": return idx == 0 ? "<add|set|query|кол-во>" : null;
                case "effect": return idx == 0 ? "<give|clear> <цель> <эффект> [сек] [уровень]" : null;
                case "enchant": return idx == 0 ? "<цель> <зачарование> [уровень]" : (idx == 1 ? "<зачарование>" : (idx == 2 ? "[уровень]" : null));
                case "damage": return idx == 0 ? "<цель> <урон> [тип]" : (idx == 1 ? "<урон>" : (idx == 2 ? "[тип]" : null));
                case "setblock": return idx <= 2 ? "<x> <y> <z> <блок>" : (idx == 3 ? "<блок>" : null);
                case "fill": return idx <= 5 ? "<x1 y1 z1> <x2 y2 z2> <блок>" : (idx == 6 ? "<блок>" : null);
                case "clone": return idx <= 8 ? "<x1 y1 z1> <x2 y2 z2> <dx dy dz>" : null;
                case "fillbiome": return idx <= 5 ? "<x1 y1 z1> <x2 y2 z2> <биом>" : (idx == 6 ? "<биом>" : null);
                case "tick": return idx == 0 ? "<rate|query|freeze|unfreeze|step|sprint>" : null;
                case "random": return idx == 0 ? "<value|roll|reset> <min..max>" : (idx == 1 ? "<min..max>" : null);
                case "title": return idx == 0 ? "<цель> <title|subtitle|actionbar|times|clear>" : null;
                case "scoreboard": return idx == 0 ? "<objectives|players>" : null;
                case "tag": return idx == 0 ? "<цель> <add|remove|list> [тег]" : null;
                case "attribute": return idx == 0 ? "<цель> <атрибут> <get|base>" : null;
                case "advancement": return idx == 0 ? "<grant|revoke> <цель> <everything|only>" : null;
                case "worldborder": return idx == 0 ? "<set|add|center|get>" : null;
                case "particle": return idx == 0 ? "<частица> [x y z]" : null;
                default: return null;
            }
        }
    }
}
