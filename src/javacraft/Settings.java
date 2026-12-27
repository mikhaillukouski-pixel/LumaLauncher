package javacraft;

import java.io.*;
import java.util.Properties;

import static org.lwjgl.glfw.GLFW.*;

/** Full Minecraft 1.21.1 game settings persisted to options.txt. */
public final class Settings {
    // General & Gameplay
    public static int language = 0; // 0..11 (see Lang.NAMES)
    public static String playerName = "Игрок";
    public static String relayServer = "127.0.0.1:25566";
    public static String safePlayerName() {
        if (playerName == null) return "Игрок";
        String s = playerName.trim();
        if (s.length() > 16) s = s.substring(0, 16);
        return s.isEmpty() ? "Игрок" : s;
    }
    public static float fov = 70f; // 30..110
    public static int difficulty = 2; // 0=Мирная, 1=Лёгкая, 2=Нормальная, 3=Сложная
    public static boolean dynamicFov = true;
    public static float fovEffects = 1.0f; // 0.0..1.0
    public static float distortionEffects = 1.0f; // 0.0..1.0
    public static float darknessPulsing = 1.0f; // 0.0..1.0
    public static float damageTilt = 1.0f; // 0.0..1.0

    // Video Settings
    public static int graphicsMode = 1; // 0=Быстрая, 1=Детальная, 2=Потрясающая!
    public static boolean fancyGraphics = true; // synced with graphicsMode >= 1
    public static int renderDistance = 12; // 2..32 chunks
    public static int simulationDistance = 10; // 5..32 chunks
    public static int smoothLighting = 2; // 0=Выкл, 1=Минимум, 2=Максимум
    public static int maxFps = 0; // 0 = Unlimited, else 10..260
    public static boolean vsync = false;
    public static boolean fullscreen = false;
    public static boolean viewBobbing = true;
    public static float brightness = 0.80f; // 0.0 (Тускло) .. 1.0 (Ярко)
    public static int clouds = 2; // 0=Выкл, 1=Быстро, 2=Детально
    public static int cloudHeight = 118; // 100..164
    public static int particles = 2; // 0=Минимум, 1=Уменьшенные, 2=Все
    public static int guiScale = 0; // 0=Авто, 1..4
    public static int attackIndicator = 0; // 0=Прицел, 1=Хотбар, 2=Выкл
    public static int entityDistance = 100; // 50..500 (%)
    public static boolean entityShadows = true;
    public static int mipmapLevels = 3; // 0..4
    public static int biomeBlend = 2; // 0=1x1 .. 7=15x15
    public static boolean autosaveIndicator = true;
    public static boolean dynamicLights = true;
    public static boolean fog = true;
    public static boolean showHand = true;
    public static boolean showCoords = false;
    public static boolean showFps = true;

    // Audio Settings (0.0 .. 1.0) — all 10 Minecraft channels + subtitles
    public static float masterVolume = 0.80f;
    public static float musicVolume = 0.45f;
    public static float recordsVolume = 0.85f;
    public static float weatherVolume = 0.80f;
    public static float blockVolume = 0.85f;
    public static float hostileVolume = 0.80f;
    public static float friendlyVolume = 0.80f;
    public static float mobVolume = 0.80f; // legacy alias synced to hostile/friendly
    public static float playerVolume = 0.80f;
    public static float ambientVolume = 0.80f;
    public static float voiceVolume = 0.80f;
    public static boolean showSubtitles = false;
    public static String selectedMusicTrack = "auto";

    // Controls & Mouse Settings
    public static float sensitivity = 0.50f; // 0.0..1.0 (0%..200%)
    public static boolean invertY = false;
    public static boolean smoothCamera = false;
    public static float scrollSensitivity = 1.0f; // 0.1..5.0
    public static boolean discreteScroll = false;
    public static boolean touchscreenMode = false;
    public static boolean rawMouseInput = true;
    public static boolean autoJump = false;
    public static boolean toggleSneak = false;
    public static boolean toggleSprint = false;

    // Key Binds (GLFW codes)
    public static int keyForward = GLFW_KEY_W;
    public static int keyBack = GLFW_KEY_S;
    public static int keyLeft = GLFW_KEY_A;
    public static int keyRight = GLFW_KEY_D;
    public static int keyJump = GLFW_KEY_SPACE;
    public static int keySneak = GLFW_KEY_LEFT_SHIFT;
    public static int keySprint = GLFW_KEY_LEFT_CONTROL;
    public static int keyInventory = GLFW_KEY_E;
    public static int keyAdvancements = GLFW_KEY_L;
    public static int keyDrop = GLFW_KEY_Q;
    public static int keySwapHands = GLFW_KEY_F;
    public static int keyPlayerList = GLFW_KEY_TAB;
    public static int keyChat = GLFW_KEY_T;
    public static int keyCommand = GLFW_KEY_SLASH;
    public static int keyPerspective = GLFW_KEY_F5;
    public static int keyScreenshot = GLFW_KEY_F2;
    public static int keyDebug = GLFW_KEY_F3;
    public static int keyFullscreen = GLFW_KEY_F11;
    public static final int[] keyHotbar = {
            GLFW_KEY_1, GLFW_KEY_2, GLFW_KEY_3, GLFW_KEY_4, GLFW_KEY_5,
            GLFW_KEY_6, GLFW_KEY_7, GLFW_KEY_8, GLFW_KEY_9
    };

    // Chat Settings
    public static int chatVisibility = 0; // 0=Виден, 1=Только команды, 2=Скрыт
    public static boolean chatColors = true;
    public static boolean chatWebLinks = true;
    public static boolean chatLinkPrompt = true;
    public static float chatOpacity = 0.85f; // 0.1..1.0
    public static float textBgOpacity = 0.50f; // 0.0..1.0
    public static boolean textBgEverywhere = false;
    public static float chatScale = 1.0f; // 0.5..1.0
    public static float chatLineSpacing = 0.0f; // 0.0..1.0
    public static int chatWidth = 220; // 40..320
    public static int chatFocusedHeight = 120; // 20..180
    public static int chatUnfocusedHeight = 60; // 20..180
    public static float chatDelay = 0.0f; // 0.0..6.0
    public static boolean commandSuggestions = true;
    public static boolean hideMatchedNames = false;

    // Skin Customization & Hand
    public static boolean skinCape = false;
    public static boolean skinJacket = true;
    public static boolean skinLeftSleeve = true;
    public static boolean skinRightSleeve = true;
    public static boolean skinLeftPants = true;
    public static boolean skinRightPants = true;
    public static boolean skinHat = true;
    public static int mainHand = 1; // 0=Левая, 1=Правая

    // Resource Packs & Accessibility
    public static String shaderPack = "default";
    public static String resourcePack = "default";
    static final int[] TRANSITION_MS = {0, 145, 210, 300};
    static int transitionMode = 2;
    public static boolean highContrast = false;
    public static int narrator = 0; // 0=Выкл, 1=Все, 2=Чат, 3=Система
    public static boolean hideLightning = false;
    public static boolean monochromeLogo = false;

    public static final String[] DIFFICULTY_NAMES = {"Мирная", "Лёгкая", "Нормальная", "Сложная"};
    public static final String[] GRAPHICS_NAMES = {"Быстрая", "Детальная", "Потрясающая!"};
    public static final String[] SMOOTH_NAMES = {"Выкл", "Минимум", "Максимум"};
    public static final String[] CLOUD_NAMES = {"Выкл", "Быстро", "Детально"};
    public static final String[] PARTICLE_NAMES = {"Минимум", "Уменьшенные", "Все"};
    public static final String[] ATTACK_IND_NAMES = {"Прицел", "Панель быстрого доступа", "Выкл"};
    public static final String[] BIOME_BLEND_NAMES = {
            "Выкл (1x1)", "3x3", "5x5", "7x7", "9x9", "11x11", "13x13", "Макс (15x15)"
    };
    public static final String[] CHAT_VIS_NAMES = {"Виден", "Только команды", "Скрыт"};
    public static final String[] NARRATOR_NAMES = {"Выкл", "Все", "Чат", "Система"};
    public static final String[] WORLD_TYPE_NAMES = {
            "По умолчанию", "Суперплоскость", "Большие биомы", "Расширенный", "Одиночный биом"
    };

    static final File FILE = new File("options.txt");

    static {
        load();
    }

    public static void syncGraphicsFlag() {
        fancyGraphics = (graphicsMode >= 1);
    }

    public static void resetKeyBinds() {
        keyForward = GLFW_KEY_W;
        keyBack = GLFW_KEY_S;
        keyLeft = GLFW_KEY_A;
        keyRight = GLFW_KEY_D;
        keyJump = GLFW_KEY_SPACE;
        keySneak = GLFW_KEY_LEFT_SHIFT;
        keySprint = GLFW_KEY_LEFT_CONTROL;
        keyInventory = GLFW_KEY_E;
        keyAdvancements = GLFW_KEY_L;
        keyDrop = GLFW_KEY_Q;
        keySwapHands = GLFW_KEY_F;
        keyPlayerList = GLFW_KEY_TAB;
        keyChat = GLFW_KEY_T;
        keyCommand = GLFW_KEY_SLASH;
        keyPerspective = GLFW_KEY_F5;
        keyScreenshot = GLFW_KEY_F2;
        keyDebug = GLFW_KEY_F3;
        keyFullscreen = GLFW_KEY_F11;
        for (int i = 0; i < 9; i++) keyHotbar[i] = GLFW_KEY_1 + i;
    }

    public static String keyName(int key) {
        switch (key) {
            case GLFW_KEY_UNKNOWN: return "Нет";
            case GLFW_KEY_SPACE: return "Space";
            case GLFW_KEY_LEFT_SHIFT: return "LShift";
            case GLFW_KEY_RIGHT_SHIFT: return "RShift";
            case GLFW_KEY_LEFT_CONTROL: return "LCtrl";
            case GLFW_KEY_RIGHT_CONTROL: return "RCtrl";
            case GLFW_KEY_LEFT_ALT: return "LAlt";
            case GLFW_KEY_RIGHT_ALT: return "RAlt";
            case GLFW_KEY_TAB: return "Tab";
            case GLFW_KEY_ENTER: return "Enter";
            case GLFW_KEY_ESCAPE: return "Esc";
            case GLFW_KEY_BACKSPACE: return "Backspace";
            case GLFW_KEY_UP: return "Up";
            case GLFW_KEY_DOWN: return "Down";
            case GLFW_KEY_LEFT: return "Left";
            case GLFW_KEY_RIGHT: return "Right";
            case GLFW_KEY_SLASH: return "/";
            case GLFW_KEY_CAPS_LOCK: return "Caps";
            default:
                if (key >= GLFW_KEY_F1 && key <= GLFW_KEY_F12) return "F" + (1 + key - GLFW_KEY_F1);
                if (key >= GLFW_KEY_0 && key <= GLFW_KEY_9) return String.valueOf((char) ('0' + key - GLFW_KEY_0));
                if (key >= GLFW_KEY_A && key <= GLFW_KEY_Z) return String.valueOf((char) ('A' + key - GLFW_KEY_A));
                try {
                    String n = glfwGetKeyName(key, 0);
                    if (n != null && !n.isEmpty()) return n.toUpperCase();
                } catch (Throwable ignored) {}
                return "K" + key;
        }
    }

    private static float f(Properties p, String k, float def) {
        try { return Float.parseFloat(p.getProperty(k, String.valueOf(def))); } catch (Exception e) { return def; }
    }
    private static int i(Properties p, String k, int def) {
        try { return Integer.parseInt(p.getProperty(k, String.valueOf(def))); } catch (Exception e) { return def; }
    }
    private static boolean b(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        return v == null ? def : Boolean.parseBoolean(v);
    }

    public static void load() {
        if (!FILE.exists()) return;
        Properties p = new Properties();
        try (Reader r = new InputStreamReader(new FileInputStream(FILE), "UTF-8")) {
            p.load(r);
            language = Math.max(0, Math.min(Lang.NAMES.length - 1, i(p, "language", 0)));
            fov = Math.max(30f, Math.min(110f, f(p, "fov", 70f)));
            difficulty = Math.max(0, Math.min(3, i(p, "difficulty", 2)));
            dynamicFov = b(p, "dynamicFov", true);
            fovEffects = Math.max(0f, Math.min(1f, f(p, "fovEffects", 1.0f)));
            distortionEffects = Math.max(0f, Math.min(1f, f(p, "distortionEffects", 1.0f)));
            darknessPulsing = Math.max(0f, Math.min(1f, f(p, "darknessPulsing", 1.0f)));
            damageTilt = Math.max(0f, Math.min(1f, f(p, "damageTilt", 1.0f)));

            if (p.containsKey("graphicsMode")) {
                graphicsMode = Math.max(0, Math.min(2, i(p, "graphicsMode", 1)));
            } else {
                fancyGraphics = b(p, "fancyGraphics", true);
                graphicsMode = fancyGraphics ? 1 : 0;
            }
            syncGraphicsFlag();

            renderDistance = Math.max(2, Math.min(32, i(p, "renderDistance", 12)));
            simulationDistance = Math.max(5, Math.min(32, i(p, "simulationDistance", 10)));
            maxFps = Math.max(0, Math.min(260, i(p, "maxFps", 0)));
            String sl = p.getProperty("smoothLighting");
            if ("true".equalsIgnoreCase(sl)) smoothLighting = 2;
            else if ("false".equalsIgnoreCase(sl)) smoothLighting = 0;
            else smoothLighting = Math.max(0, Math.min(2, i(p, "smoothLighting", 2)));
            brightness = Math.max(0f, Math.min(1f, f(p, "brightness", 0.80f)));
            dynamicLights = b(p, "dynamicLights", true);
            String cl = p.getProperty("clouds");
            if ("true".equalsIgnoreCase(cl)) clouds = 2;
            else if ("false".equalsIgnoreCase(cl)) clouds = 0;
            else clouds = Math.max(0, Math.min(2, i(p, "clouds", 2)));
            cloudHeight = Math.max(100, Math.min(164, i(p, "cloudHeight", 118)));
            particles = Math.max(0, Math.min(2, i(p, "particles", 2)));
            mipmapLevels = Math.max(0, Math.min(4, i(p, "mipmapLevels", 3)));
            biomeBlend = Math.max(0, Math.min(7, i(p, "biomeBlend", 2)));
            attackIndicator = Math.max(0, Math.min(2, i(p, "attackIndicator", 0)));
            entityDistance = Math.max(50, Math.min(500, i(p, "entityDistance", 100)));
            autosaveIndicator = b(p, "autosaveIndicator", true);
            fog = b(p, "fog", true);
            viewBobbing = b(p, "viewBobbing", true);
            entityShadows = b(p, "entityShadows", true);
            showHand = b(p, "showHand", true);
            showCoords = b(p, "showCoords", false);
            vsync = b(p, "vsync", false);
            fullscreen = b(p, "fullscreen", false);
            guiScale = Math.max(0, Math.min(4, i(p, "guiScale", 0)));
            showFps = b(p, "showFps", true);

            masterVolume = Math.max(0f, Math.min(1f, f(p, "masterVolume", 0.80f)));
            musicVolume = Math.max(0f, Math.min(1f, f(p, "musicVolume", 0.45f)));
            recordsVolume = Math.max(0f, Math.min(1f, f(p, "recordsVolume", 0.85f)));
            weatherVolume = Math.max(0f, Math.min(1f, f(p, "weatherVolume", 0.80f)));
            blockVolume = Math.max(0f, Math.min(1f, f(p, "blockVolume", 0.85f)));
            mobVolume = Math.max(0f, Math.min(1f, f(p, "mobVolume", 0.80f)));
            hostileVolume = Math.max(0f, Math.min(1f, f(p, "hostileVolume", mobVolume)));
            friendlyVolume = Math.max(0f, Math.min(1f, f(p, "friendlyVolume", mobVolume)));
            playerVolume = Math.max(0f, Math.min(1f, f(p, "playerVolume", 0.80f)));
            ambientVolume = Math.max(0f, Math.min(1f, f(p, "ambientVolume", 0.80f)));
            voiceVolume = Math.max(0f, Math.min(1f, f(p, "voiceVolume", 0.80f)));
            showSubtitles = b(p, "showSubtitles", false);
            selectedMusicTrack = p.getProperty("selectedMusicTrack", "auto");
            if (selectedMusicTrack == null || selectedMusicTrack.isEmpty()) selectedMusicTrack = "auto";

            sensitivity = Math.max(0f, Math.min(1f, f(p, "sensitivity", 0.50f)));
            invertY = b(p, "invertY", false);
            smoothCamera = b(p, "smoothCamera", false);
            scrollSensitivity = Math.max(0.1f, Math.min(5f, f(p, "scrollSensitivity", 1.0f)));
            discreteScroll = b(p, "discreteScroll", false);
            touchscreenMode = b(p, "touchscreenMode", false);
            rawMouseInput = b(p, "rawMouseInput", true);
            autoJump = b(p, "autoJump", false);
            toggleSneak = b(p, "toggleSneak", false);
            toggleSprint = b(p, "toggleSprint", false);

            keyForward = i(p, "key_forward", GLFW_KEY_W);
            keyBack = i(p, "key_back", GLFW_KEY_S);
            keyLeft = i(p, "key_left", GLFW_KEY_A);
            keyRight = i(p, "key_right", GLFW_KEY_D);
            keyJump = i(p, "key_jump", GLFW_KEY_SPACE);
            keySneak = i(p, "key_sneak", GLFW_KEY_LEFT_SHIFT);
            keySprint = i(p, "key_sprint", GLFW_KEY_LEFT_CONTROL);
            keyInventory = i(p, "key_inventory", GLFW_KEY_E);
            keyAdvancements = i(p, "key_advancements", GLFW_KEY_L);
            keyDrop = i(p, "key_drop", GLFW_KEY_Q);
            keySwapHands = i(p, "key_swapHands", GLFW_KEY_F);
            keyPlayerList = i(p, "key_playerList", GLFW_KEY_TAB);
            keyChat = i(p, "key_chat", GLFW_KEY_T);
            keyCommand = i(p, "key_command", GLFW_KEY_SLASH);
            keyPerspective = i(p, "key_perspective", GLFW_KEY_F5);
            keyScreenshot = i(p, "key_screenshot", GLFW_KEY_F2);
            keyDebug = i(p, "key_debug", GLFW_KEY_F3);
            keyFullscreen = i(p, "key_fullscreen", GLFW_KEY_F11);
            for (int k = 0; k < 9; k++) keyHotbar[k] = i(p, "key_hotbar_" + k, GLFW_KEY_1 + k);

            chatVisibility = Math.max(0, Math.min(2, i(p, "chatVisibility", 0)));
            chatColors = b(p, "chatColors", true);
            chatWebLinks = b(p, "chatWebLinks", true);
            chatLinkPrompt = b(p, "chatLinkPrompt", true);
            chatOpacity = Math.max(0.1f, Math.min(1f, f(p, "chatOpacity", 0.85f)));
            textBgOpacity = Math.max(0f, Math.min(1f, f(p, "textBgOpacity", 0.50f)));
            textBgEverywhere = b(p, "textBgEverywhere", false);
            chatScale = Math.max(0.5f, Math.min(1f, f(p, "chatScale", 1.0f)));
            chatLineSpacing = Math.max(0f, Math.min(1f, f(p, "chatLineSpacing", 0.0f)));
            chatWidth = Math.max(40, Math.min(320, i(p, "chatWidth", 220)));
            chatFocusedHeight = Math.max(20, Math.min(180, i(p, "chatFocusedHeight", 120)));
            chatUnfocusedHeight = Math.max(20, Math.min(180, i(p, "chatUnfocusedHeight", 60)));
            chatDelay = Math.max(0f, Math.min(6f, f(p, "chatDelay", 0.0f)));
            commandSuggestions = b(p, "commandSuggestions", true);
            hideMatchedNames = b(p, "hideMatchedNames", false);
            String pn = p.getProperty("playerName", "Игрок").trim();
            if (pn.length() > 16) pn = pn.substring(0, 16);
            playerName = pn.isEmpty() ? "Игрок" : pn;
            String rs = p.getProperty("relayServer", "127.0.0.1:25566").trim();
            relayServer = rs.isEmpty() ? "127.0.0.1:25566" : rs;

            skinCape = b(p, "skinCape", false);
            skinJacket = b(p, "skinJacket", true);
            skinLeftSleeve = b(p, "skinLeftSleeve", true);
            skinRightSleeve = b(p, "skinRightSleeve", true);
            skinLeftPants = b(p, "skinLeftPants", true);
            skinRightPants = b(p, "skinRightPants", true);
            skinHat = b(p, "skinHat", true);
            mainHand = Math.max(0, Math.min(1, i(p, "mainHand", 1)));

            shaderPack = p.getProperty("shaderPack", "default");
            resourcePack = p.getProperty("resourcePack", "default");
            transitionMode = Math.max(0, Math.min(TRANSITION_MS.length - 1, i(p, "transitionMode", 2)));
            highContrast = b(p, "highContrast", false);
            narrator = Math.max(0, Math.min(3, i(p, "narrator", 0)));
            hideLightning = b(p, "hideLightning", false);
            monochromeLogo = b(p, "monochromeLogo", false);
        } catch (Exception e) {
            System.err.println("Failed to read options: " + e);
        }
    }

    public static void save() {
        syncGraphicsFlag();
        Properties p = new Properties();
        p.setProperty("language", String.valueOf(language));
        p.setProperty("fov", String.valueOf(fov));
        p.setProperty("difficulty", String.valueOf(difficulty));
        p.setProperty("dynamicFov", String.valueOf(dynamicFov));
        p.setProperty("fovEffects", String.valueOf(fovEffects));
        p.setProperty("distortionEffects", String.valueOf(distortionEffects));
        p.setProperty("darknessPulsing", String.valueOf(darknessPulsing));
        p.setProperty("damageTilt", String.valueOf(damageTilt));

        p.setProperty("graphicsMode", String.valueOf(graphicsMode));
        p.setProperty("fancyGraphics", String.valueOf(fancyGraphics));
        p.setProperty("renderDistance", String.valueOf(renderDistance));
        p.setProperty("simulationDistance", String.valueOf(simulationDistance));
        p.setProperty("smoothLighting", String.valueOf(smoothLighting));
        p.setProperty("maxFps", String.valueOf(maxFps));
        p.setProperty("brightness", String.valueOf(brightness));
        p.setProperty("dynamicLights", String.valueOf(dynamicLights));
        p.setProperty("clouds", String.valueOf(clouds));
        p.setProperty("cloudHeight", String.valueOf(cloudHeight));
        p.setProperty("particles", String.valueOf(particles));
        p.setProperty("mipmapLevels", String.valueOf(mipmapLevels));
        p.setProperty("biomeBlend", String.valueOf(biomeBlend));
        p.setProperty("attackIndicator", String.valueOf(attackIndicator));
        p.setProperty("entityDistance", String.valueOf(entityDistance));
        p.setProperty("autosaveIndicator", String.valueOf(autosaveIndicator));
        p.setProperty("entityShadows", String.valueOf(entityShadows));
        p.setProperty("showHand", String.valueOf(showHand));
        p.setProperty("showCoords", String.valueOf(showCoords));
        p.setProperty("fog", String.valueOf(fog));
        p.setProperty("viewBobbing", String.valueOf(viewBobbing));
        p.setProperty("vsync", String.valueOf(vsync));
        p.setProperty("fullscreen", String.valueOf(fullscreen));
        p.setProperty("guiScale", String.valueOf(guiScale));
        p.setProperty("showFps", String.valueOf(showFps));

        p.setProperty("masterVolume", String.valueOf(masterVolume));
        p.setProperty("musicVolume", String.valueOf(musicVolume));
        p.setProperty("recordsVolume", String.valueOf(recordsVolume));
        p.setProperty("weatherVolume", String.valueOf(weatherVolume));
        p.setProperty("blockVolume", String.valueOf(blockVolume));
        p.setProperty("hostileVolume", String.valueOf(hostileVolume));
        p.setProperty("friendlyVolume", String.valueOf(friendlyVolume));
        p.setProperty("mobVolume", String.valueOf(hostileVolume));
        p.setProperty("playerVolume", String.valueOf(playerVolume));
        p.setProperty("ambientVolume", String.valueOf(ambientVolume));
        p.setProperty("voiceVolume", String.valueOf(voiceVolume));
        p.setProperty("showSubtitles", String.valueOf(showSubtitles));
        p.setProperty("selectedMusicTrack", selectedMusicTrack != null ? selectedMusicTrack : "auto");

        p.setProperty("sensitivity", String.valueOf(sensitivity));
        p.setProperty("invertY", String.valueOf(invertY));
        p.setProperty("smoothCamera", String.valueOf(smoothCamera));
        p.setProperty("scrollSensitivity", String.valueOf(scrollSensitivity));
        p.setProperty("discreteScroll", String.valueOf(discreteScroll));
        p.setProperty("touchscreenMode", String.valueOf(touchscreenMode));
        p.setProperty("rawMouseInput", String.valueOf(rawMouseInput));
        p.setProperty("autoJump", String.valueOf(autoJump));
        p.setProperty("toggleSneak", String.valueOf(toggleSneak));
        p.setProperty("toggleSprint", String.valueOf(toggleSprint));

        p.setProperty("key_forward", String.valueOf(keyForward));
        p.setProperty("key_back", String.valueOf(keyBack));
        p.setProperty("key_left", String.valueOf(keyLeft));
        p.setProperty("key_right", String.valueOf(keyRight));
        p.setProperty("key_jump", String.valueOf(keyJump));
        p.setProperty("key_sneak", String.valueOf(keySneak));
        p.setProperty("key_sprint", String.valueOf(keySprint));
        p.setProperty("key_inventory", String.valueOf(keyInventory));
        p.setProperty("key_advancements", String.valueOf(keyAdvancements));
        p.setProperty("key_drop", String.valueOf(keyDrop));
        p.setProperty("key_swapHands", String.valueOf(keySwapHands));
        p.setProperty("key_playerList", String.valueOf(keyPlayerList));
        p.setProperty("key_chat", String.valueOf(keyChat));
        p.setProperty("key_command", String.valueOf(keyCommand));
        p.setProperty("key_perspective", String.valueOf(keyPerspective));
        p.setProperty("key_screenshot", String.valueOf(keyScreenshot));
        p.setProperty("key_debug", String.valueOf(keyDebug));
        p.setProperty("key_fullscreen", String.valueOf(keyFullscreen));
        for (int k = 0; k < 9; k++) p.setProperty("key_hotbar_" + k, String.valueOf(keyHotbar[k]));

        p.setProperty("chatVisibility", String.valueOf(chatVisibility));
        p.setProperty("chatColors", String.valueOf(chatColors));
        p.setProperty("chatWebLinks", String.valueOf(chatWebLinks));
        p.setProperty("chatLinkPrompt", String.valueOf(chatLinkPrompt));
        p.setProperty("chatOpacity", String.valueOf(chatOpacity));
        p.setProperty("textBgOpacity", String.valueOf(textBgOpacity));
        p.setProperty("textBgEverywhere", String.valueOf(textBgEverywhere));
        p.setProperty("chatScale", String.valueOf(chatScale));
        p.setProperty("chatLineSpacing", String.valueOf(chatLineSpacing));
        p.setProperty("chatWidth", String.valueOf(chatWidth));
        p.setProperty("chatFocusedHeight", String.valueOf(chatFocusedHeight));
        p.setProperty("chatUnfocusedHeight", String.valueOf(chatUnfocusedHeight));
        p.setProperty("chatDelay", String.valueOf(chatDelay));
        p.setProperty("commandSuggestions", String.valueOf(commandSuggestions));
        p.setProperty("hideMatchedNames", String.valueOf(hideMatchedNames));
        p.setProperty("playerName", safePlayerName());
        p.setProperty("relayServer", relayServer != null && !relayServer.trim().isEmpty() ? relayServer.trim() : "127.0.0.1:25566");

        p.setProperty("skinCape", String.valueOf(skinCape));
        p.setProperty("skinJacket", String.valueOf(skinJacket));
        p.setProperty("skinLeftSleeve", String.valueOf(skinLeftSleeve));
        p.setProperty("skinRightSleeve", String.valueOf(skinRightSleeve));
        p.setProperty("skinLeftPants", String.valueOf(skinLeftPants));
        p.setProperty("skinRightPants", String.valueOf(skinRightPants));
        p.setProperty("skinHat", String.valueOf(skinHat));
        p.setProperty("mainHand", String.valueOf(mainHand));

        p.setProperty("shaderPack",shaderPack);
        p.setProperty("resourcePack", resourcePack != null ? resourcePack : "default");
        p.setProperty("transitionMode", String.valueOf(transitionMode));
        p.setProperty("highContrast", String.valueOf(highContrast));
        p.setProperty("narrator", String.valueOf(narrator));
        p.setProperty("hideLightning", String.valueOf(hideLightning));
        p.setProperty("monochromeLogo", String.valueOf(monochromeLogo));

        try (Writer w = new OutputStreamWriter(new FileOutputStream(FILE), "UTF-8")) {
            p.store(w, "JavaCraft 1.21.1 options");
        } catch (IOException e) {
            System.err.println("Failed to save options: " + e);
        }
    }
}
