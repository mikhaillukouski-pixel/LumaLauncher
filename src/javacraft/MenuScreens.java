package javacraft;

import java.awt.Desktop;
import java.io.*;
import java.util.*;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Modular 1.21.1 Menu & Settings Screens:
 * - 3-tab Create New World (Game / World / More + GameRules, Experiments, Datapacks)
 * - Multiplayer server list (servers.txt), Add Server, Direct Connect, Realms
 * - Pause sub-screens: Advancements tree, Statistics (General/Blocks/Mobs), Open to LAN
 * - Options hub + Difficulty Lock modal + all 9 subsections (Video, Audio 10-ch, Controls/Mouse/KeyBinds,
 *   Chat Settings, Skin Customization w/ 3D Steve preview, Resource Packs, Accessibility, Credits & End Poem)
 */
public final class MenuScreens {
    private final UI ui;

    // Create New World state
    public int createTab = 0; // 0=Игра, 1=Мир, 2=Дополнительно
    public int cwGameMode = 0; // 0=Выживание, 1=Хардкор, 2=Творческий
    public int cwDifficulty = 2;
    public boolean cwAllowCommands = false;
    public int cwWorldType = 0; // 0..4
    public int cwSingleBiome = 0; // 0..6
    public boolean cwStructures = true;
    public boolean cwBonusChest = false;
    public boolean cwExpBundle = false, cwExpTrade = false, cwExpMinecarts = false;
    public World.GameRules cwRules = new World.GameRules();

    // Sub-screen scroll offsets
    private boolean draggingVideoScroll;
    private float videoScroll, controlsBindScroll, chatOptScroll, ruleScroll, statsScroll, musicScroll;
    int statsTab = 0; // 0=Общая, 1=Блоки, 2=Мобы
    int advTab = 0; // 0=Minecraft, 1=Незер, 2=Приключения, 3=Хозяйство, 4=Энд

    // Keybinds state
    private int rebindIdx = -1;

    // Multiplayer state
    public static final class ServerEntry {
        String name, addr;
        ServerEntry(String n, String a) { name = n; addr = a; }
    }
    private final List<ServerEntry> servers = new ArrayList<>();
    private int selServer = 0;
    private String mpStatus = "";
    private String srvName = "Сервер Minecraft", srvAddr = "", directAddr = "localhost:25565";
    private int mpField = 0;

    // LAN / Host Network state
    public int lanMode = 0;
    public boolean lanCheats = false;
    public String lanPortStr = "25565";
    public boolean lanPublishRelay = true;
    public boolean lanTryUpnp = true;
    public String lanRelayAddr = Settings.relayServer;

    // Account, Friends & Relay Room state
    private int accTab = 0; // 0=Вход, 1=Регистрация
    private int accField = 0; // 0=login, 1=pass, 2=email, 3=relay
    private String accUser = "", accPass = "", accEmail = "";
    private String accStatus = "";
    private int friendField = 0; // 0=friendInput, 1=relay
    private String friendInput = "", friendStatus = "";
    private int joinField = 0; // 0=code, 1=relay
    private String joinCodeStr = "";

    // Credits state
    private float creditsScroll = 0f;

    // Resource packs discovered in ./resourcepacks
    private final List<String> availPacks = new ArrayList<>();
    private final List<String> activePacks = new ArrayList<>();
    private int rpSelAvail = 0, rpSelActive = 0;

    private static final String[] END_POEM = {
            "", "Я вижу игрока, о котором ты говоришь.", "",
            "Да. Будь осторожен. Он уже достиг высокого уровня.",
            "Он умеет читать наши мысли.", "",
            "Это не имеет значения. Он думает, что мы — часть игры.", "",
            "Мне нравится этот игрок. Он играл хорошо. Он не сдался.",
            "Он читает наши мысли как экран, полный слов.", "",
            "Именно так он предпочитает представлять многое",
            "в глубине своего сна внутри мира JavaCraft.", "",
            "Слова создают удивительный интерфейс — гибкий и живой,",
            "менее пугающий, чем реальность за пределами экрана.", "",
            "Порой игрок верил, что вселенная заговорила с ним",
            "через солнечный свет, пробившийся сквозь кроны деревьев.", "",
            "Через камни и воду, через факелы в глубоких пещерах,",
            "через мир, который он построил своими руками.", "",
            "И вселенная сказала: я люблю тебя.",
            "И вселенная сказала: ты играл хорошо.",
            "И вселенная сказала: всё, что тебе нужно — уже в тебе.", "",
            "Просыпайся.", "",
            "---", "",
            "JavaCraft 1.21.1 Edition",
            "Движок: Java + LWJGL 3.3.4 (OpenGL 3.3 Core)",
            "Звуковой микшер: STBVorbis 44.1kHz Stereo",
            "Ресурсы: Встроенный набор текстур и звуков 1.21.1",
            "Copyright Mojang AB. Некоммерческая образовательная реализация.", "",
            "Нажмите ESC для выхода или зажмите ЛКМ/Пробел для ускорения."
    };

    private final float[] panX = new float[5], panY = new float[5];
    private final boolean[] centered = new boolean[5];
    private final Textures.Tex[][] frames = new Textures.Tex[3][2];
    private final Textures.Tex[][] tabs = new Textures.Tex[3][2];
    private boolean treeLoaded, draggingTree;
    private float dragX, dragY;

    private void loadTreeArt() {
        String dir = "gui/sprites/advancements/";
        String[] shape = {"task","goal","challenge"}, side = {"left","middle","right"};
        for (int i=0; i<3; i++) for (int j=0; j<2; j++) {
            frames[i][j] = Textures.loadTex(dir + shape[i] + "_frame_" + (j==1 ? "obtained" : "unobtained") + ".png");
            tabs[i][j] = Textures.loadTex(dir + "tab_above_" + side[i] + (j==1 ? "_selected" : "") + ".png");
        }
        treeLoaded = true;
    }

    private void branch(float x, float y, float endX, float endY, int thickness, int color) {
        float mid = x + 17, half = thickness / 2;
        ui.rect(x, y-half, mid-x+half, thickness, color);
        ui.rect(mid-half, Math.min(y,endY)-half, thickness, Math.abs(y-endY)+thickness, color);
        ui.rect(mid-half, endY-half, endX-mid+half, thickness, color);
    }

    public MenuScreens(UI ui) {
        this.ui = ui;
        loadServers();
        refreshResourcePacks();
    }

    public static String advTitle(String id) { return AdvancementBook.find(id).title(); }
    public static int advIcon(String id) { return AdvancementBook.find(id).icon(); }

    public void resetCreateWorld(int nextNum) {
        ui.newWorldName = "Новый мир " + nextNum;
        ui.newWorldSeed = "";
        ui.activeField = 0;
        createTab = 0;
        cwGameMode = 0;
        cwDifficulty = Settings.difficulty;
        cwAllowCommands = false;
        cwWorldType = 0;
        cwSingleBiome = 0;
        cwStructures = true;
        cwBonusChest = false;
        cwExpBundle = false;
        cwExpTrade = false;
        cwExpMinecarts = false;
        cwRules = new World.GameRules();
    }

    public void initCredits() {
        creditsScroll = 0f;
    }

    // ------------------------------------------------------------------ 3-Tab Create New World (1.21.1)
    public void renderCreateWorld(Game game, boolean clicked) {
        ui.dirtBackground();
        ui.rect(0, 26, ui.gw, ui.gh - 62, 0x55000000);
        ui.rect(0, 25, ui.gw, 1, 0xFF000000);
        ui.rect(0, ui.gh - 36, ui.gw, 1, 0xFF000000);

        int activeTab = createTab;
        String[] tabNames = {"Игра", "Мир", "Дополнительно"};
        float tabW = 92, totTabW = tabW * 3 + 4;
        float tx0 = (ui.gw - totTabW) * 0.5f;
        for (int i = 0; i < 3; i++) {
            float tx = tx0 + i * (tabW + 2);
            if (ui.tabButton(tabNames[i], tx, tabW, activeTab == i, clicked)) createTab = i;
        }

        float cx = ui.gw * 0.5f - 105, w = 210, y = 40;
        if (activeTab == 0) {
            Font.draw("Название мира", cx, y, 1f, 0xFFA0A0A0, true);
            ui.drawField(cx, y + 12, w, 20, ui.newWorldName, ui.activeField == 0, clicked, 0);
            String gmLbl = cwGameMode == 0 ? "Выживание" : (cwGameMode == 1 ? "Хардкор" : "Творческий");
            if (ui.mcButton("Режим игры: " + gmLbl, cx, y + 40, w, 20, clicked)) {
                cwGameMode = (cwGameMode + 1) % 3;
                if (cwGameMode == 1) { cwDifficulty = 3; cwAllowCommands = false; }
                else if (cwGameMode == 2) cwAllowCommands = true;
                else cwAllowCommands = false;
            }
            String gmDesc = cwGameMode == 0 ? "Поиск ресурсов, крафт, шкала здоровья и голода"
                    : (cwGameMode == 1 ? "Одна жизнь на высокой сложности без возрождения"
                    : "Бесконечные ресурсы, полёт и мгновенная добыча");
            Font.drawCentered(gmDesc, ui.gw * 0.5f, y + 63, 1f, 0xFFA0A0A0, true);

            boolean hc = (cwGameMode == 1);
            if (ui.mcButton("Сложность: " + Settings.DIFFICULTY_NAMES[hc ? 3 : cwDifficulty], cx, y + 78, w, 20, clicked, !hc)) {
                cwDifficulty = (cwDifficulty + 1) % 4;
            }
            if (ui.mcButton("Разрешить команды: " + Lang.onOff(cwAllowCommands), cx, y + 104, w, 20, clicked, !hc)) {
                cwAllowCommands = !cwAllowCommands;
            }
        } else if (activeTab == 1) {
            if (ui.mcButton("Тип мира: " + Settings.WORLD_TYPE_NAMES[cwWorldType], cx, y, w, 20, clicked)) {
                cwWorldType = (cwWorldType + 1) % Settings.WORLD_TYPE_NAMES.length;
            }
            float sy = y + 26;
            if (cwWorldType == 4) {
                if (ui.mcButton("Биом: " + WorldGen.BIOME_NAMES[cwSingleBiome], cx, sy, w, 20, clicked)) {
                    int[] pool = WorldGen.OVERWORLD_SINGLE_BIOME_POOL;
                    int idx = 0;
                    for (int i = 0; i < pool.length; i++) if (pool[i] == cwSingleBiome) { idx = i; break; }
                    cwSingleBiome = pool[(idx + 1) % pool.length];
                }
                sy += 26;
            }
            Font.draw("Ключ для генератора мира (Seed)", cx, sy, 1f, 0xFFA0A0A0, true);
            ui.drawField(cx, sy + 12, w, 20, ui.newWorldSeed, ui.activeField == 1, clicked, 1);
            if (ui.mcButton("Генерировать строения: " + Lang.onOff(cwStructures), cx, sy + 40, w, 20, clicked)) {
                cwStructures = !cwStructures;
            }
            if (ui.mcButton("Бонусный сундук: " + Lang.onOff(cwBonusChest), cx, sy + 64, w, 20, clicked)) {
                cwBonusChest = !cwBonusChest;
            }
        } else {
            if (ui.mcButton("Игровые правила (Game Rules)...", cx, y + 8, w, 20, clicked)) {
                ruleScroll = 0; game.screen = UI.SCR_GAMERULES;
            }
            if (ui.mcButton("Эксперименты (Experiments)...", cx, y + 36, w, 20, clicked)) {
                game.screen = UI.SCR_EXPERIMENTS;
            }
            if (ui.mcButton("Наборы данных (Data Packs)...", cx, y + 64, w, 20, clicked)) {
                game.screen = UI.SCR_DATAPACKS;
            }
        }

        if (ui.mcButton("Создать новый мир", ui.gw * 0.5f - 154, ui.gh - 28, 150, 20, clicked)) {
            long seed;
            if (ui.newWorldSeed.trim().isEmpty()) seed = System.currentTimeMillis();
            else { try { seed = Long.parseLong(ui.newWorldSeed.trim()); } catch (NumberFormatException e) { seed = ui.newWorldSeed.trim().hashCode(); } }
            int realMode = (cwGameMode == 2) ? 1 : 0;
            boolean isHardcore = (cwGameMode == 1);
            String wName = ui.newWorldName.trim().isEmpty() ? "Новый мир" : ui.newWorldName.trim();
            game.createAndStartWorld(wName, seed, realMode, cwWorldType, cwSingleBiome,
                    cwStructures, cwBonusChest, isHardcore, cwAllowCommands, isHardcore ? 3 : cwDifficulty,
                    cwRules, cwExpBundle, cwExpTrade, cwExpMinecarts);
        }
        if (ui.mcButton(Lang.t("cancel"), ui.gw * 0.5f + 4, ui.gh - 28, 150, 20, clicked)) {
            game.screen = UI.SCR_WORLDS;
        }
    }

    public void renderGameRules(Game game, boolean clicked) {
        ui.dirtBackground();
        Font.drawCentered("Редактировать игровые правила", ui.gw * 0.5f, 12, 1f, 0xFFFFFFFF, true);
        float top = 30, bot = ui.gh - 36, viewH = bot - top;
        ui.rect(0, top, ui.gw, viewH, 0x77000000);
        float rowH = 26, contentH = World.GameRules.NAMES.length * rowH;
        float maxScr = Math.max(0f, contentH - viewH + 8);
        ruleScroll = Math.max(0f, Math.min(maxScr, ruleScroll));

        float rowW = Math.min(320, ui.gw - 24), x0 = (ui.gw - rowW) * 0.5f;
        boolean scClick = clicked && ui.my >= top && ui.my <= bot;
        ui.beginScissor(top, bot);
        for (int i = 0; i < World.GameRules.NAMES.length; i++) {
            float ry = top + 6 + i * rowH - ruleScroll;
            if (ry + rowH < top || ry > bot) continue;
            String rk = World.GameRules.NAMES[i];
            Font.draw(World.GameRules.LABELS[i], x0 + 4, ry + 3, 1f, 0xFFFFFFFF, true);
            Font.draw("/gamerule " + rk, x0 + 4, ry + 13, 1f, 0xFF888888, true);
            if (World.GameRules.isInt(rk)) {
                int v = cwRules.getInt(rk);
                if (ui.mcButton("-", x0 + rowW - 86, ry + 2, 20, 18, scClick)) cwRules.set(rk, String.valueOf(v - 1));
                Font.drawCentered(String.valueOf(v), x0 + rowW - 44, ry + 7, 1f, 0xFFFFFF55, true);
                if (ui.mcButton("+", x0 + rowW - 22, ry + 2, 20, 18, scClick)) cwRules.set(rk, String.valueOf(v + 1));
            } else {
                boolean b = cwRules.getBool(rk);
                String colLbl = b ? "ВКЛ (true)" : "ВЫКЛ (false)";
                if (ui.mcButton(colLbl, x0 + rowW - 88, ry + 2, 86, 18, scClick)) {
                    cwRules.set(rk, String.valueOf(!b));
                }
            }
        }
        ui.endScissor();
        if (ui.mcButton("Сбросить", ui.gw * 0.5f - 154, ui.gh - 28, 150, 20, clicked)) cwRules = new World.GameRules();
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f + 4, ui.gh - 28, 150, 20, clicked)) game.screen = UI.SCR_CREATE;
    }

    public void renderExperiments(Game game, boolean clicked) {
        ui.dirtBackground();
        Font.drawCentered("Экспериментальные функции", ui.gw * 0.5f, 16, 1f, 0xFFFFFFFF, true);
        float cx = ui.gw * 0.5f - 125, w = 250;
        if (ui.mcButton("Мешки (Bundles): " + Lang.onOff(cwExpBundle), cx, 52, w, 20, clicked)) cwExpBundle = !cwExpBundle;
        if (ui.mcButton("Ребаланс торговли жителей: " + Lang.onOff(cwExpTrade), cx, 80, w, 20, clicked)) cwExpTrade = !cwExpTrade;
        if (ui.mcButton("Улучшенные вагонетки: " + Lang.onOff(cwExpMinecarts), cx, 108, w, 20, clicked)) cwExpMinecarts = !cwExpMinecarts;
        Font.drawCentered("Внимание: экспериментальные функции могут меняться!", ui.gw * 0.5f, 142, 1f, 0xFFFFAA55, true);
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 30, 200, 20, clicked)) game.screen = UI.SCR_CREATE;
    }

    public void renderDatapacks(Game game, boolean clicked) {
        ui.dirtBackground();
        Font.drawCentered("Наборы данных (Data Packs)", ui.gw * 0.5f, 16, 1f, 0xFFFFFFFF, true);
        float px = ui.gw * 0.5f - 150;
        ui.rect(px, 42, 300, 120, 0x88000000);
        ui.rect(px + 6, 48, 288, 28, 0xFF282828);
        Font.draw("По умолчанию (vanilla 1.21.1)", px + 14, 54, 1f, 0xFFFFFFFF, true);
        Font.draw("Встроенный набор ресурсов мира — всегда активен", px + 14, 65, 1f, 0xFF88FF88, true);
        if (cwExpBundle) {
            ui.rect(px + 6, 80, 288, 24, 0xFF282828);
            Font.draw("bundle (Эксперимент)", px + 14, 88, 1f, 0xFFFFFF55, true);
        }
        if (cwExpTrade) {
            ui.rect(px + 6, 108, 288, 24, 0xFF282828);
            Font.draw("trade_rebalance (Эксперимент)", px + 14, 116, 1f, 0xFFFFFF55, true);
        }
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 30, 200, 20, clicked)) game.screen = UI.SCR_CREATE;
    }

    // ------------------------------------------------------------------ Multiplayer, Accounts, Friends & Relay
    public void prepareAccountScreen() {
        accStatus = "";
        accPass = "";
        if (Accounts.current() != null) accUser = Accounts.current().username;
    }

    public void prepareFriendsScreen(Game game) {
        friendStatus = "";
        if (Accounts.current() != null) {
            Accounts.refreshRelayPresenceAsync(game.net.getActiveRoomCode(), game.world != null ? game.world.name : "");
        }
    }

    public void renderMultiplayer(Game game, boolean clicked) {
        ui.dirtBackground();
        game.net.startLanListener();
        List<Net.LanEntry> lanList = game.net.getDiscoveredLan();
        Font.drawCentered(Lang.t("multiplayer"), ui.gw * 0.5f, 12, 1f, 0xFFFFFFFF, true);
        float lx = ui.gw * 0.5f - 150, ly = 30, lw = 300, lh = ui.gh - 92;
        ui.rect(0, ly - 1, ui.gw, lh + 2, 0x88000000);
        ui.rect(0, ly - 2, ui.gw, 2, 0xFF000000);
        ui.rect(0, ly + lh, ui.gw, 2, 0xFF000000);

        int totalRows = servers.size() + lanList.size();
        if (selServer >= totalRows) selServer = Math.max(0, totalRows - 1);
        float rowH = 34;
        boolean mpClick = clicked && ui.my >= ly && ui.my <= ly + lh;
        ui.beginScissor(ly, ly + lh);
        for (int i = 0; i < totalRows; i++) {
            float ry = ly + 4 + i * (rowH + 3);
            if (ry + rowH > ly + lh - 22) break;
            boolean isLan = i >= servers.size();
            String dispName, dispAddr;
            if (!isLan) {
                ServerEntry se = servers.get(i);
                dispName = se.name;
                dispAddr = se.addr;
            } else {
                Net.LanEntry le = lanList.get(i - servers.size());
                dispName = "[LAN] " + le.worldName + " (" + le.hostName + ")";
                dispAddr = le.hostIp + ":" + le.port + " • Игроков: " + le.players;
            }
            boolean sel = (i == selServer);
            boolean hov = ui.my >= ly && ui.my <= ly + lh && ui.mx >= lx && ui.mx <= lx + lw && ui.my >= ry && ui.my <= ry + rowH;
            if (sel) { ui.rect(lx - 1, ry - 1, lw + 2, rowH + 2, 0xFF808080); ui.rect(lx, ry, lw, rowH, 0xFF000000); }
            else if (hov) ui.rect(lx, ry, lw, rowH, 0x28FFFFFF);
            ui.drawItem(new Item.Stack(isLan ? Block.TORCH : Block.CRAFTING_TABLE, 1), lx + 6, ry + 7, 20);
            Font.draw(dispName, lx + 32, ry + 5, 1f, isLan ? 0xFF55FFAA : 0xFFFFFFFF, true);
            Font.draw(dispAddr, lx + 32, ry + 18, 1f, 0xFF909090, true);
            if (ui.tPing[4] != null) ui.drawTex(ui.tPing[4], lx + lw - 16, ry + 5, 10, 8);
            if (hov && mpClick) {
                if (sel) {
                    if (!isLan) tryConnectServer(game, servers.get(i).addr);
                    else {
                        Net.LanEntry le = lanList.get(i - servers.size());
                        tryConnectServer(game, le.hostIp + ":" + le.port);
                    }
                } else {
                    selServer = i; Audio.click();
                }
            }
        }
        String[] spinner = {"O o o", "o O o", "o o O", "o O o"};
        String scan = "Поиск LAN + прямое/Relay подключение... " + spinner[((int) (glfwGetTime() * 4)) & 3];
        Font.drawCentered(scan, ui.gw * 0.5f, ly + lh - 14, 1f, 0xFFAAAAAA, true);
        String st = game.net.isClient() ? game.net.getStatusText() : mpStatus;
        if (st != null && !st.isEmpty()) Font.drawCentered(st, ui.gw * 0.5f, ly + lh - 28, 1f, 0xFFFFAA55, true);
        ui.endScissor();

        float by = ui.gh - 52;
        boolean hasSel = totalRows > 0 && selServer < totalRows;
        if (ui.mcButton("Подключиться", ui.gw * 0.5f - 154, by, 74, 20, clicked, hasSel)) {
            if (selServer < servers.size()) tryConnectServer(game, servers.get(selServer).addr);
            else {
                Net.LanEntry le = lanList.get(selServer - servers.size());
                tryConnectServer(game, le.hostIp + ":" + le.port);
            }
        }
        if (ui.mcButton("По коду...", ui.gw * 0.5f - 76, by, 74, 20, clicked)) { mpStatus = ""; game.screen = UI.SCR_JOIN_CODE; }
        if (ui.mcButton("По адресу...", ui.gw * 0.5f + 2, by, 74, 20, clicked)) { mpStatus = ""; game.screen = UI.SCR_DIRECT_CONNECT; }
        if (ui.mcButton("Добавить...", ui.gw * 0.5f + 80, by, 74, 20, clicked)) { srvName = "Сервер JavaCraft"; srvAddr = ""; mpField = 0; mpStatus = ""; game.screen = UI.SCR_ADD_SERVER; }
        if (ui.mcButton(Lang.t("delete"), ui.gw * 0.5f - 154, by + 24, 74, 20, clicked, hasSel && selServer < servers.size())) {
            servers.remove(selServer);
            selServer = Math.max(0, Math.min(selServer, Math.max(0, servers.size() - 1)));
            saveServers();
        }
        if (ui.mcButton("Друзья", ui.gw * 0.5f - 76, by + 24, 74, 20, clicked)) { prepareFriendsScreen(game); game.screen = UI.SCR_FRIENDS; }
        if (ui.mcButton("Обновить", ui.gw * 0.5f + 2, by + 24, 74, 20, clicked)) { loadServers(); mpStatus = "Список обновлён."; }
        if (ui.mcButton(Lang.t("cancel"), ui.gw * 0.5f + 80, by + 24, 74, 20, clicked)) {
            mpStatus = "";
            game.net.stopLanListener();
            game.screen = UI.SCR_TITLE;
        }
    }

    public void renderAddServer(Game game, boolean clicked) {
        ui.dirtBackground();
        Font.drawCentered("Добавить сервер", ui.gw * 0.5f, 20, 1f, 0xFFFFFFFF, true);
        float cx = ui.gw * 0.5f - 100, w = 200;
        Font.draw("Название сервера", cx, 54, 1f, 0xFFA0A0A0, true);
        ui.drawField(cx, 66, w, 20, srvName, mpField == 0, clicked, 0);
        if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 66 && ui.my <= 86 && clicked) mpField = 0;
        Font.draw("Адрес (IP:порт или room:КОД)", cx, 98, 1f, 0xFFA0A0A0, true);
        ui.drawField(cx, 110, w, 20, srvAddr, mpField == 1, clicked, 1);
        if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 110 && ui.my <= 130 && clicked) mpField = 1;
        if (ui.mcButton("Готово", cx, ui.gh - 56, w, 20, clicked, !srvAddr.trim().isEmpty())) {
            servers.add(new ServerEntry(srvName.trim().isEmpty() ? "Сервер" : srvName.trim(), srvAddr.trim()));
            saveServers();
            selServer = servers.size() - 1;
            game.screen = UI.SCR_MULTIPLAYER;
        }
        if (ui.mcButton(Lang.t("cancel"), cx, ui.gh - 32, w, 20, clicked)) game.screen = UI.SCR_MULTIPLAYER;
    }

    public void renderDirectConnect(Game game, boolean clicked) {
        ui.dirtBackground();
        Font.drawCentered("Прямое подключение", ui.gw * 0.5f, 20, 1f, 0xFFFFFFFF, true);
        float cx = ui.gw * 0.5f - 100, w = 200;
        Font.draw("Адрес сервера (IP:порт)", cx, 66, 1f, 0xFFA0A0A0, true);
        ui.drawField(cx, 78, w, 20, directAddr, true, clicked, 0);
        String st = game.net.isClient() ? game.net.getStatusText() : mpStatus;
        if (st != null && !st.isEmpty()) Font.drawCentered(st, ui.gw * 0.5f, 112, 1f, 0xFFFFAA55, true);
        if (ui.mcButton("Подключиться", cx, ui.gh - 56, w, 20, clicked, !directAddr.trim().isEmpty())) {
            tryConnectServer(game, directAddr.trim());
        }
        if (ui.mcButton(Lang.t("cancel"), cx, ui.gh - 32, w, 20, clicked)) { mpStatus = ""; game.screen = UI.SCR_MULTIPLAYER; }
    }

    public void renderJoinCode(Game game, boolean clicked) {
        ui.dirtBackground();
        Font.drawCentered("Вход по коду комнаты (через Relay)", ui.gw * 0.5f, 20, 1f, 0xFFFFFFFF, true);
        float cx = ui.gw * 0.5f - 105, w = 210;
        Font.draw("Код комнаты (6 символов)", cx, 52, 1f, 0xFFA0A0A0, true);
        ui.drawField(cx, 64, w, 20, joinCodeStr, joinField == 0, clicked, 0);
        if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 64 && ui.my <= 84 && clicked) joinField = 0;

        Font.draw("Relay-сервер (IP:порт)", cx, 96, 1f, 0xFFA0A0A0, true);
        ui.drawField(cx, 108, w, 20, Settings.relayServer, joinField == 1, clicked, 1);
        if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 108 && ui.my <= 128 && clicked) joinField = 1;

        String st = game.net.isClient() ? game.net.getStatusText() : mpStatus;
        if (st != null && !st.isEmpty()) Font.drawCentered(st, ui.gw * 0.5f, 140, 1f, 0xFFFFAA55, true);
        if (ui.mcButton("Подключиться по коду", cx, ui.gh - 56, w, 20, clicked, !joinCodeStr.trim().isEmpty())) {
            Settings.save();
            game.net.stopLanListener();
            game.net.connectRelayRoom(game, Settings.relayServer, joinCodeStr.trim());
        }
        if (ui.mcButton(Lang.t("cancel"), cx, ui.gh - 32, w, 20, clicked)) { mpStatus = ""; game.screen = UI.SCR_MULTIPLAYER; }
    }

    public void renderAccount(Game game, boolean clicked) {
        ui.dirtBackground();
        Accounts.Account acc = Accounts.current();
        float cx = ui.gw * 0.5f - 110, w = 220;
        if (acc == null) {
            Font.drawCentered("Аккаунт JavaCraft", ui.gw * 0.5f, 14, 1f, 0xFFFFFFFF, true);
            if (ui.mcButton("Вход", cx, 32, 108, 18, clicked, accTab != 0)) { accTab = 0; accField = 0; accStatus = ""; }
            if (ui.mcButton("Регистрация", cx + 112, 32, 108, 18, clicked, accTab != 1)) { accTab = 1; accField = 0; accStatus = ""; }

            Font.draw(accTab == 0 ? "Логин или Email" : "Логин (3-16 лат./цифры)", cx, 56, 0.95f, 0xFFA0A0A0, true);
            ui.drawField(cx, 66, w, 18, accUser, accField == 0, clicked, 0);
            if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 66 && ui.my <= 84 && clicked) accField = 0;

            Font.draw("Пароль", cx, 90, 0.95f, 0xFFA0A0A0, true);
            String masked = accPass.isEmpty() ? "" : String.join("", Collections.nCopies(accPass.length(), "*"));
            ui.drawField(cx, 100, w, 18, masked, accField == 1, clicked, 1);
            if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 100 && ui.my <= 118 && clicked) accField = 1;

            float ryOff = 124;
            if (accTab == 1) {
                Font.draw("Email (необязательно)", cx, 124, 0.95f, 0xFFA0A0A0, true);
                ui.drawField(cx, 134, w, 18, accEmail, accField == 2, clicked, 2);
                if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 134 && ui.my <= 152 && clicked) accField = 2;
                ryOff = 158;
            }
            Font.draw("Relay-сервер (необязательно)", cx, ryOff, 0.9f, 0xFF888888, true);
            ui.drawField(cx, ryOff + 10, w, 18, Settings.relayServer, accField == 3, clicked, 3);
            if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= ryOff + 10 && ui.my <= ryOff + 28 && clicked) accField = 3;

            if (!accStatus.isEmpty()) Font.drawCentered(accStatus, ui.gw * 0.5f, ui.gh - 72, 1f, 0xFFFF8855, true);
            String submitLbl = accTab == 0 ? "Войти" : "Создать аккаунт";
            if (ui.mcButton(submitLbl, cx, ui.gh - 54, w, 20, clicked)) {
                Settings.save();
                String err = (accTab == 0) ? Accounts.login(accUser, accPass) : Accounts.register(accUser, accPass, accEmail);
                if (err == null) { accStatus = "Успешно!"; accPass = ""; }
                else accStatus = err;
            }
            if (ui.mcButton("Назад", cx, ui.gh - 30, w, 20, clicked)) game.screen = UI.SCR_TITLE;
        } else {
            Font.drawCentered("Профиль: " + acc.username, ui.gw * 0.5f, 16, 1.1f, 0xFF55FF88, true);
            ui.rect(cx - 8, 36, w + 16, 98, 0x88000000);
            Font.draw("Логин: " + acc.username, cx, 44, 1f, 0xFFFFFFFF, true);
            Font.draw("Email: " + (acc.email.isEmpty() ? "не указан" : acc.email), cx, 58, 1f, 0xFFCCCCCC, true);
            Font.draw("Код друга: " + acc.friendCode, cx, 72, 1f, 0xFFFFFF55, true);
            Font.draw("Друзей: " + acc.friends.size() + " | Миров: " + World.listWorlds(false).size(), cx, 86, 1f, 0xFFA0FFA0, true);
            Font.draw("Relay-сервер:", cx, 102, 0.9f, 0xFFAAAAAA, true);
            ui.drawField(cx, 112, w, 18, Settings.relayServer, accField == 3, clicked, 3);
            if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 112 && ui.my <= 130 && clicked) accField = 3;

            if (!Accounts.relayNotice.isEmpty()) Font.drawCentered(Accounts.relayNotice, ui.gw * 0.5f, 140, 0.95f, 0xFF88DDFF, true);
            if (ui.mcButton("Друзья", cx, ui.gh - 78, 108, 20, clicked)) { Settings.save(); prepareFriendsScreen(game); game.screen = UI.SCR_FRIENDS; }
            if (ui.mcButton("Выйти", cx + 112, ui.gh - 78, 108, 20, clicked)) { Accounts.logout(); accStatus = ""; }
            if (ui.mcButton("Сохранить Relay и назад", cx, ui.gh - 54, w, 20, clicked)) { Settings.save(); game.screen = UI.SCR_TITLE; }
        }
    }

    public void renderFriends(Game game, boolean clicked) {
        ui.dirtBackground();
        Font.drawCentered("Друзья", ui.gw * 0.5f, 10, 1f, 0xFFFFFFFF, true);
        Accounts.Account acc = Accounts.current();
        if (acc == null) {
            Font.drawCentered("Войдите или создайте аккаунт, чтобы добавлять друзей!", ui.gw * 0.5f, ui.gh * 0.42f, 1f, 0xFFFFAA55, true);
            if (ui.mcButton("Перейти к аккаунту", ui.gw * 0.5f - 85, ui.gh * 0.52f, 170, 20, clicked)) {
                prepareAccountScreen(); game.screen = UI.SCR_ACCOUNT;
            }
            if (ui.mcButton("Назад", ui.gw * 0.5f - 60, ui.gh - 30, 120, 20, clicked)) { game.net.stopLanListener(); game.screen = UI.SCR_TITLE; }
            return;
        }
        Accounts.refreshRelayPresenceAsync(game.net.getActiveRoomCode(), game.world != null ? game.world.name : "");
        Font.drawCentered("Ваш код друга: " + acc.friendCode + " | Relay: " + Settings.relayServer, ui.gw * 0.5f, 22, 0.9f, 0xFFFFFF88, true);

        float lx = ui.gw * 0.5f - 150, lw = 300;
        ui.drawField(lx, 35, 222, 18, friendInput, friendField == 0, clicked, 0);
        if (ui.mx >= lx && ui.mx <= lx + 222 && ui.my >= 35 && ui.my <= 53 && clicked) friendField = 0;
        if (ui.mcButton("Добавить", lx + 226, 35, 74, 18, clicked)) {
            String err = Accounts.sendFriendRequest(friendInput);
            if (err == null) { friendStatus = "Отправлено / добавлено!"; friendInput = ""; }
            else friendStatus = err;
        }
        String note = !Accounts.relayNotice.isEmpty() ? Accounts.relayNotice : friendStatus;
        if (!note.isEmpty()) Font.drawCentered(note, ui.gw * 0.5f, 56, 0.9f, 0xFF88FFAA, true);

        float ly = 68, lh = ui.gh - 104;
        ui.rect(lx, ly, lw, lh, 0x88000000);
        List<String> incoming = Accounts.getIncomingRequests();
        List<Accounts.FriendStatus> friends = Accounts.getFriendStatuses();
        float y = ly + 4;
        for (String req : incoming) {
            if (y + 20 > ly + lh) break;
            ui.rect(lx + 4, y, lw - 8, 20, 0xFF2B2B18);
            Font.draw("Заявка: " + req, lx + 8, y + 6, 1f, 0xFFFFFF55, true);
            if (ui.mcButton("Принять", lx + lw - 116, y + 1, 56, 18, clicked)) Accounts.acceptFriend(req);
            if (ui.mcButton("Нет", lx + lw - 56, y + 1, 48, 18, clicked)) Accounts.declineFriend(req);
            y += 22;
        }
        for (Accounts.FriendStatus fs : friends) {
            if (y + 22 > ly + lh) break;
            ui.rect(lx + 4, y, lw - 8, 20, 0xFF1A1E24);
            String stTxt = fs.online ? (!fs.roomCode.isEmpty() ? ("Код: " + fs.roomCode) : "В сети") : "Не в сети";
            Font.draw(fs.username, lx + 8, y + 6, 1f, 0xFFFFFFFF, true);
            Font.draw(stTxt, lx + 110, y + 6, 0.9f, fs.online ? 0xFF55FF55 : 0xFF888888, true);
            if (!fs.roomCode.isEmpty()) {
                if (ui.mcButton("Войти", lx + lw - 108, y + 1, 54, 18, clicked)) {
                    game.net.connectRelayRoom(game, Settings.relayServer, fs.roomCode);
                }
            }
            if (ui.mcButton("X", lx + lw - 48, y + 1, 40, 18, clicked)) Accounts.removeFriend(fs.username);
            y += 22;
        }
        if (incoming.isEmpty() && friends.isEmpty()) {
            Font.drawCentered("Список друзей пуст — добавьте по логину или коду друга!", ui.gw * 0.5f, ly + lh * 0.45f, 0.95f, 0xFFAAAAAA, true);
        }
        if (ui.mcButton("Назад", ui.gw * 0.5f - 60, ui.gh - 30, 120, 20, clicked)) { game.net.stopLanListener(); game.screen = UI.SCR_TITLE; }
    }

    public void renderRealms(Game game, boolean clicked) {
        ui.dirtBackground();
        Font.drawCentered("JavaCraft Realms", ui.gw * 0.5f, 22, 1.4f, 0xFFFFFFFF, true);
        float px = ui.gw * 0.5f - 150;
        ui.rect(px, 56, 300, 96, 0x88000000);
        Font.drawCentered("Realms заменены на встроенную сеть + Relay-комнаты!", ui.gw * 0.5f, 76, 1f, 0xFFE0E0E0, true);
        Font.drawCentered("Нажмите 'Открыть для сети' в паузе, чтобы получить код комнаты.", ui.gw * 0.5f, 98, 0.95f, 0xFFFFFF55, true);
        Font.drawCentered("Внешний сервер запускается через start-relay.ps1 (порт 25566).", ui.gw * 0.5f, 114, 0.95f, 0xFFAAAAAA, true);
        if (ui.mcButton("Назад", ui.gw * 0.5f - 100, ui.gh - 36, 200, 20, clicked)) game.screen = UI.SCR_TITLE;
    }

    private void tryConnectServer(Game game, String addr) {
        String s = addr != null ? addr.trim() : "";
        if (s.isEmpty()) return;
        game.net.stopLanListener();
        if (s.toLowerCase(Locale.ROOT).startsWith("room:")) {
            game.net.connectRelayRoom(game, Settings.relayServer, s.substring(5).trim());
            return;
        }
        if (s.matches("[A-Za-z0-9]{6}") && !s.contains(".") && !s.contains(":")) {
            game.net.connectRelayRoom(game, Settings.relayServer, s);
            return;
        }
        String[] hp = Accounts.parseHostPort(s, Net.DEFAULT_PORT);
        game.net.connectDirect(game, hp[0], Integer.parseInt(hp[1]));
    }

    private void loadServers() {
        servers.clear();
        File f = new File("servers.txt");
        if (f.exists()) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
                String line;
                while ((line = br.readLine()) != null) {
                    int bar = line.indexOf('|');
                    if (bar > 0) servers.add(new ServerEntry(line.substring(0, bar), line.substring(bar + 1)));
                }
            } catch (IOException ignored) {}
        }
        if (servers.isEmpty()) servers.add(new ServerEntry("Локальный сервер JavaCraft", "localhost:25565"));
    }

    private void saveServers() {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream("servers.txt"), "UTF-8"))) {
            for (ServerEntry se : servers) pw.println(se.name + "|" + se.addr);
        } catch (IOException ignored) {}
    }

    // ------------------------------------------------------------------ Pause Sub-Screens (Advancements, Stats, LAN)
    public void renderAdvancements(Game game, boolean clicked) {
        World w = game.world;
        if (w == null) return;
        if (!treeLoaded) loadTreeArt();
        ui.rect(0,0,ui.gw,ui.gh,0x99000000);
        float px = Math.round((ui.gw-252)/2), py = Math.round((ui.gh-140)/2);
        float left=px+9, top=py+18, width=234, height=113;
        Textures.Tex[] bgs={ui.tAdvBgStone,ui.tAdvBgNether,ui.tAdvBgAdv,ui.tAdvBgHusb,ui.tAdvBgEnd};
        int advTab = this.advTab; // Finish drawing the outgoing tab on the click frame.
        int[] order={0,1,4,2,3};
        String[] roots={"root","nether_root","adventure_root","husbandry_root","end_root"};
        for (int i=0; i<5; i++) {
            int tab=order[i];
            var root=AdvancementBook.find(roots[tab]);
            float x=px+i*30, y=py-27;
            boolean over=ui.mx>=x && ui.mx<x+28 && ui.my>=y && ui.my<py;
            if (over && clicked) { this.advTab=tab; draggingTree=false; Audio.click(); }
            ui.drawTex(tabs[i==0?0:i==4?2:1][advTab==tab?1:0],x,y,28,32);
            ui.drawItem(new Item.Stack(root.icon(),1),x+6,y+7,16);
            if (over) ui.setTooltip(root.title());
        }
        int total=0, done=0, depth=0, rows=0;
        for (var n:AdvancementBook.ALL) if(n.tab()==advTab) {
            total++;
            if(w.advancements.contains(n.id())) done++;
            depth=Math.max(depth,n.depth());
            rows=Math.max(rows,n.row());
        }
        var root=AdvancementBook.find(roots[advTab]);
        boolean inside=ui.mx>=left && ui.mx<left+width && ui.my>=top && ui.my<top+height;
        if (!centered[advTab]) {
            panY[advTab]=height/2-20-root.row()*15;
            centered[advTab]=true;
        }
        if (!Input.buttons[0]) draggingTree=false;
        if (inside && clicked) { draggingTree=true; dragX=ui.mx; dragY=ui.my; }
        if (draggingTree) {
            panX[advTab]+=ui.mx-dragX; panY[advTab]+=ui.my-dragY;
            dragX=ui.mx; dragY=ui.my;
        }
        if (inside && Input.scroll!=0) {
            if (Input.shift() || rows*15+40<=height) panX[advTab]+=Input.scroll*30;
            else panY[advTab]+=Input.scroll*30;
        }
        float roomX=width-40-depth*36, roomY=height-40-rows*15;
        panX[advTab]=roomX>=0?roomX/2:Math.min(0,Math.max(roomX,panX[advTab]));
        panY[advTab]=roomY>=0?roomY/2:Math.min(0,Math.max(roomY,panY[advTab]));
        float ox=left+20+Math.round(panX[advTab]), oy=top+20+Math.round(panY[advTab]);
        ui.beginScissor(top,top+height);
        org.lwjgl.opengl.GL11.glScissor(Math.round(left*ui.scale),Main.height-Math.round((top+height)*ui.scale),
                Math.round(width*ui.scale), Math.round(height*ui.scale));
        ui.rect(left,top,width,height,0xFF282828);
        var bg = bgs[advTab];
        if(bg!=null) {
            for(float yy=top+Math.floorMod(Math.round(panY[advTab]),16)-16; yy<top+height; yy+=16)
                for(float xx=left+Math.floorMod(Math.round(panX[advTab]),16)-16; xx<left+width; xx+=16)
                    ui.drawTex(bg,xx,yy,16,16,0,0,bg.w,bg.h,0xFFAAAAAA);
        }
        for (int pass=0;pass<2;pass++) for (var n:AdvancementBook.ALL) {
            if(n.tab()!=advTab || n.parent()==null || (n.hidden() && !w.advancements.contains(n.id()))) continue;
            var p=AdvancementBook.find(n.parent());
            if(p.hidden() && !w.advancements.contains(p.id())) continue;
            branch(ox+p.depth()*36,oy+p.row()*15,ox+n.depth()*36,oy+n.row()*15,pass==0?3:1,pass==0?0xFF080808:0xFFFFFFFF);
        }
        for(var n:AdvancementBook.ALL) {
            if(n.tab()!=advTab) continue;
            boolean got=w.advancements.contains(n.id());
            if(n.hidden() && !got) continue;
            float x=ox+n.depth()*36-13,y=oy+n.row()*15-13;
            if(x+26<left || x>left+width || y+26<top || y>top+height) continue;
            ui.drawTex(frames[n.frame()][got?1:0],x,y,26,26);
            ui.drawItem(new Item.Stack(n.icon(),1),x+5,y+5,16);
            if(inside && !draggingTree && ui.mx>=x && ui.mx<x+26 && ui.my>=y && ui.my<y+26)
                ui.setTooltip(n.tooltip(w,Math.min(206,ui.gw-26)));
        }
        ui.endScissor();
        ui.drawTex(ui.tAdvWin,px,py,252,140,0,0,252,140,0xFFFFFFFF);
        Font.draw(root.title(),px+8,py+6,1,0xFF333333,false);
        String score=done+" / "+total;
        Font.draw(score,px+243-Font.width(score,1),py+6,1,0xFF333333,false);
        if(w.gameMode==1) Font.draw("GM1 · отключено",px+153,py-15,0.9f,0xFFFFDD88,true);
        if(inside && !draggingTree && ui.gh>=218)
            Font.drawCentered("Перетащите дерево мышью",ui.gw/2,py+171,0.85f,0xFFBBBBBB,true);
        if(ui.mcButton(Lang.t("done"),ui.gw/2-60,py+146,120,20,clicked)) {
            if(ui.advReturnScreen==UI.SCR_PLAY) game.resumeGame();
            else game.screen=ui.advReturnScreen;
        }
    }

    public void renderStats(Game game, boolean clicked) {
        ui.rect(0, 0, ui.gw, ui.gh, 0xB0000000);
        Font.drawCentered(Lang.t("statistics"), ui.gw * 0.5f, 10, 1f, 0xFFFFFFFF, true);
        float bw = 96;
        int statsTab = this.statsTab;
        if (ui.mcButton("Общая", ui.gw * 0.5f - 150, 26, bw, 18, clicked)) { this.statsTab = 0; statsScroll = 0; }
        if (ui.mcButton("Блоки", ui.gw * 0.5f - 48, 26, bw, 18, clicked)) { this.statsTab = 1; statsScroll = 0; }
        if (ui.mcButton("Мобы", ui.gw * 0.5f + 54, 26, bw, 18, clicked)) { this.statsTab = 2; statsScroll = 0; }

        float top = 48, bot = ui.gh - 34, viewH = bot - top;
        ui.rect(0, top, ui.gw, viewH, 0x77000000);
        World w = game.world;
        World.StatsData st = w != null ? w.stats : new World.StatsData();
        List<String[]> rows = new ArrayList<>();
        if (statsTab == 0) {
            long sec = st.playTicks / 20L;
            rows.add(new String[]{"Время игры", (sec / 60) + " мин " + (sec % 60) + " с"});
            rows.add(new String[]{"Пройденное расстояние", String.format(Locale.US, "%.1f м", st.distanceWalkedCm / 100.0)});
            rows.add(new String[]{"Прыжков", String.valueOf(st.jumps)});
            rows.add(new String[]{"Нанесено урона", String.valueOf(st.damageDealt)});
            rows.add(new String[]{"Получено урона", String.valueOf(st.damageTaken)});
            rows.add(new String[]{"Смертей", String.valueOf(st.deaths)});
            rows.add(new String[]{"Открыто сундуков/бочек", String.valueOf(st.chestsOpened)});
            rows.add(new String[]{"Скрафчено предметов", String.valueOf(st.itemsCrafted)});
            rows.add(new String[]{"Достижений открыто", String.valueOf(w != null ? w.advancements.size() : 0) + " / " + AdvancementBook.ALL.length});
        } else if (statsTab == 1) {
            for (int id = 1; id < Block.COUNT && id < st.blocksMined.length; id++) {
                if (!Block.exists[id]) continue;
                if (st.blocksMined[id] > 0 || st.blocksPlaced[id] > 0) {
                    String n = (Item.exists[id] && Item.name[id] != null) ? Item.name[id] : ("Блок #" + id);
                    rows.add(new String[]{n, "Добыто: " + st.blocksMined[id] + " | Поставлено: " + st.blocksPlaced[id]});
                }
            }
            if (rows.isEmpty()) rows.add(new String[]{"Пока нет добытых или поставленных блоков", ""});
        } else {
            for (int m = 0; m < Entities.MOB_NAMES.length && m < st.mobsKilled.length; m++) {
                rows.add(new String[]{Entities.MOB_NAMES[m], "Побеждено: " + st.mobsKilled[m]});
            }
        }
        float maxScr = Math.max(0f, rows.size() * 14f - viewH + 12);
        statsScroll = Math.max(0f, Math.min(maxScr, statsScroll));
        float rowW = Math.min(290, ui.gw - 24), x0 = (ui.gw - rowW) * 0.5f;
        ui.beginScissor(top, bot);
        for (int i = 0; i < rows.size(); i++) {
            float ry = top + 6 + i * 14f - statsScroll;
            if (ry + 14f < top || ry > bot) continue;
            if ((i & 1) == 0) ui.rect(x0, ry - 1, rowW, 13, 0x22FFFFFF);
            Font.draw(rows.get(i)[0], x0 + 4, ry + 1, 1f, 0xFFE0E0E0, true);
            Font.draw(rows.get(i)[1], x0 + rowW - 4 - Font.width(rows.get(i)[1], 1f), ry + 1, 1f, 0xFFFFFF88, true);
        }
        ui.endScissor();
        if (maxScr > 0) {
            float barX = x0 + rowW + 6, barH = viewH - 8;
            ui.rect(barX, top + 4, 4, barH, 0x60000000);
            float thumbH = Math.max(16f, barH * (viewH / (rows.size() * 14f + 12f)));
            float thumbY = top + 4 + (barH - thumbH) * (statsScroll / maxScr);
            ui.rect(barX, thumbY, 4, thumbH, 0xFFBBBBBB);
        }
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 28, 200, 20, clicked)) game.screen = UI.SCR_PAUSE;
    }

    private int lanField = 0;

    public void renderOpenToLan(Game game, boolean clicked) {
        ui.rect(0, 0, ui.gw, ui.gh, 0xA0000000);
        Font.drawCentered("Открыть мир для сети (LAN / Интернет)", ui.gw * 0.5f, 18, 1f, 0xFFFFFFFF, true);
        float cx = ui.gw * 0.5f - 105, w = 210;
        String[] gmN = {"Выживание", "Творческий", "Приключение", "Наблюдатель"};
        if (ui.mcButton("Режим для гостей: " + gmN[lanMode], cx, 42, w, 19, clicked)) lanMode = (lanMode + 1) % 4;
        if (ui.mcButton("Использование читов: " + Lang.onOff(lanCheats), cx, 64, w, 19, clicked)) lanCheats = !lanCheats;
        if (ui.mcButton("Relay-комната (Интернет): " + Lang.onOff(lanPublishRelay), cx, 86, w, 19, clicked)) lanPublishRelay = !lanPublishRelay;
        if (ui.mcButton("UPnP проброс порта: " + Lang.onOff(lanTryUpnp), cx, 108, w, 19, clicked)) lanTryUpnp = !lanTryUpnp;

        Font.draw("Порт TCP", cx, 132, 0.9f, 0xFFA0A0A0, true);
        ui.drawField(cx, 142, w, 18, lanPortStr, lanField == 0, clicked, 0);
        if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 142 && ui.my <= 160 && clicked) lanField = 0;

        Font.draw("Relay-сервер (для игры по коду)", cx, 164, 0.9f, 0xFFA0A0A0, true);
        ui.drawField(cx, 174, w, 18, Settings.relayServer, lanField == 1, clicked, 1);
        if (ui.mx >= cx && ui.mx <= cx + w && ui.my >= 174 && ui.my <= 192 && clicked) lanField = 1;

        if (ui.mcButton("Открыть мир для сети", cx, ui.gh - 54, w, 20, clicked) && game.world != null) {
            int port = 25565;
            try { port = Math.max(1024, Math.min(65535, Integer.parseInt(lanPortStr.trim()))); } catch (Exception ignored) {}
            Settings.save();
            game.world.lanOpen = true;
            game.world.lanMode = lanMode;
            game.world.lanPort = port;
            if (lanCheats) game.world.allowCommands = true;
            String err = game.net.startHost(game, port, lanMode, lanCheats, lanPublishRelay, lanTryUpnp);
            if (err != null) {
                ui.addChat(err, 0xFFFF5555);
            } else {
                ui.addChat("Сервер запущен на порту " + port + " (LAN + прямое подключение).", 0xFF55FF55);
            }
            game.resumeGame();
        }
        if (ui.mcButton(Lang.t("cancel"), cx, ui.gh - 30, w, 20, clicked)) game.screen = UI.SCR_PAUSE;
    }

    // ------------------------------------------------------------------ Options Hub + Difficulty Lock + 9 Subsections
    public void renderOptions(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered(Lang.t("options_title"), ui.gw * 0.5f, 14, 1f, 0xFFFFFFFF, true);
        float col1 = ui.gw * 0.5f - 155, col2 = ui.gw * 0.5f + 5, w = 150, h = 20, y = 34;

        String fovLbl = Lang.t("fov") + ": " + (Settings.fov >= 110 ? "Quake Pro" : (Settings.fov <= 70 && Settings.fov >= 69.5f ? "Обычное (70)" : String.valueOf((int) Settings.fov)));
        Settings.fov = Math.round(ui.mcSlider(0, fovLbl, col1, y, w, h, Settings.fov, 30, 110, clicked));

        World curW = game.world;
        boolean locked = curW != null && (curW.difficultyLocked || curW.hardcore);
        int curDiff = curW != null ? curW.worldDifficulty : Settings.difficulty;
        float diffW = curW != null ? (w - 22) : w;
        if (ui.mcButton(Lang.t("difficulty") + ": " + Settings.DIFFICULTY_NAMES[curDiff], col2, y, diffW, h, clicked, !locked)) {
            int nd = (curDiff + 1) % 4;
            Settings.difficulty = nd;
            if (curW != null) curW.worldDifficulty = nd;
        }
        if (curW != null) {
            float lx = col2 + diffW + 2;
            if (ui.drawLockButton(lx, y, locked, !locked, clicked)) game.screen = UI.SCR_CONFIRM_LOCK;
            if (ui.mx >= lx && ui.mx <= lx + 20 && ui.my >= y && ui.my <= y + 20) {
                ui.setTooltip(locked ? "Сложность заблокирована навсегда" : "Заблокировать сложность мира");
            }
        }

        if (ui.mcButton(Lang.t("skin_custom"), col1, y + 28, w, h, clicked)) game.screen = UI.SCR_SKIN;
        if (ui.mcButton(Lang.t("music_sounds"), col2, y + 28, w, h, clicked)) game.screen = UI.SCR_AUDIO;
        if (ui.mcButton(Lang.t("video_settings"), col1, y + 52, w, h, clicked)) { videoScroll = 0; game.screen = UI.SCR_VIDEO; }
        if (ui.mcButton(Lang.t("controls"), col2, y + 52, w, h, clicked)) game.screen = UI.SCR_CONTROLS;
        if (ui.mcButton(Lang.t("language"), col1, y + 76, w, h, clicked)) { ui.langReturnScreen = UI.SCR_OPTIONS; game.screen = UI.SCR_LANG; }
        if (ui.mcButton(Lang.t("chat_settings"), col2, y + 76, w, h, clicked)) { chatOptScroll = 0; game.screen = UI.SCR_CHAT_OPT; }
        if (ui.mcButton(Lang.t("resource_packs"), col1, y + 100, w, h, clicked)) { refreshResourcePacks(); game.screen = UI.SCR_RESPACKS; }
        if (ui.mcButton(Lang.t("accessibility"), col2, y + 100, w, h, clicked)) { ui.accessReturnScreen = UI.SCR_OPTIONS; chatOptScroll = 0; game.screen = UI.SCR_ACCESSIBILITY; }
        if (ui.mcButton(Lang.t("credits_attr"), col1, y + 124, w * 2 + 10, h, clicked)) { ui.creditsReturnScreen = UI.SCR_OPTIONS; initCredits(); game.screen = UI.SCR_CREDITS; }

        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 28, 200, 20, clicked)) {
            Settings.save();
            game.screen = ui.optionsReturnScreen;
        }
    }

    public void renderConfirmLock(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered("Вы уверены, что хотите заблокировать сложность?", ui.gw * 0.5f, ui.gh * 0.34f, 1f, 0xFFFFFFFF, true);
        Font.drawCentered("Сложность этого мира навсегда останется: " + Settings.DIFFICULTY_NAMES[game.world != null ? game.world.worldDifficulty : Settings.difficulty], ui.gw * 0.5f, ui.gh * 0.34f + 16, 1f, 0xFFFFAA55, true);
        if (ui.mcButton("Заблокировать", ui.gw * 0.5f - 154, ui.gh * 0.54f, 150, 20, clicked)) {
            if (game.world != null) game.world.difficultyLocked = true;
            game.screen = UI.SCR_OPTIONS;
        }
        if (ui.mcButton(Lang.t("cancel"), ui.gw * 0.5f + 4, ui.gh * 0.54f, 150, 20, clicked)) {
            game.screen = UI.SCR_OPTIONS;
        }
    }

    public void renderVideoOptions(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered(Lang.t("video_settings").replace("...", ""), ui.gw * 0.5f, 10, 1f, 0xFFFFFFFF, true);
        float top = 26, bot = ui.gh - 34, viewH = bot - top;
        ui.rect(0, top, ui.gw, viewH, 0x55000000);
        int rows = 13;
        float step = 22, contentH = rows * step;
        float maxScroll = Math.max(0f, contentH - viewH + 10);
        videoScroll = Math.max(0f, Math.min(maxScroll, videoScroll));
        if (!Input.buttons[GLFW_MOUSE_BUTTON_LEFT]) draggingVideoScroll = false;
        if (maxScroll > 0) {
            float trackX = Math.min(ui.gw - 5, ui.gw * 0.5f + 159);
            float thumb = Math.max(16, viewH * viewH / (viewH + maxScroll));
            if (clicked && ui.mx >= trackX && ui.mx < trackX + 5 && ui.my >= top && ui.my < bot)
                draggingVideoScroll = true;
            if (draggingVideoScroll)
                videoScroll = maxScroll * Math.max(0, Math.min(1, (ui.my - top - thumb / 2) / Math.max(1, viewH - thumb)));
            ui.rect(trackX, top, 4, viewH, 0xAA000000);
            ui.rect(trackX, top + (viewH - thumb) * videoScroll / maxScroll, 4, thumb, 0xFFBDBDBD);
        }

        float col1 = ui.gw * 0.5f - 155, col2 = ui.gw * 0.5f + 5, w = 150, h = 19;
        float[] ys = new float[rows];
        for (int r = 0; r < rows; r++) ys[r] = top + 6 + r * step - videoScroll;
        boolean scClick = clicked && !draggingVideoScroll && ui.my >= top && ui.my <= bot;
        ui.beginScissor(top, bot);

        if (vis(ys[0], top, bot)) {
            if (ui.mcButton(Lang.t("graphics") + ": " + Settings.GRAPHICS_NAMES[Settings.graphicsMode], col1, ys[0], w, h, scClick)) {
                Settings.graphicsMode = (Settings.graphicsMode + 1) % 3;
                Settings.syncGraphicsFlag();
                if (game.world != null) game.world.markAllDirty();
            }
            Settings.renderDistance = Math.round(ui.mcSlider(1, Lang.t("render_distance") + ": " + Settings.renderDistance, col2, ys[0], w, h, Settings.renderDistance, 2, 32, scClick));
        }
        if (vis(ys[1], top, bot)) {
            Settings.simulationDistance = Math.round(ui.mcSlider(6, Lang.t("sim_distance") + ": " + Settings.simulationDistance, col1, ys[1], w, h, Settings.simulationDistance, 5, 32, scClick));
            if (ui.mcButton(Lang.t("smooth_light") + ": " + Settings.SMOOTH_NAMES[Settings.smoothLighting], col2, ys[1], w, h, scClick)) {
                Settings.smoothLighting = (Settings.smoothLighting + 1) % 3;
                if (game.world != null) game.world.markAllDirty();
            }
        }
        if (vis(ys[2], top, bot)) {
            String fpsStr = Settings.maxFps == 0 ? Lang.t("unlimited") : (Settings.maxFps + " FPS");
            int newFps = Math.round(ui.mcSlider(2, Lang.t("max_fps") + ": " + fpsStr, col1, ys[2], w, h, Settings.maxFps == 0 ? 260 : Settings.maxFps, 10, 260, scClick) / 5f) * 5;
            Settings.maxFps = newFps >= 258 ? 0 : newFps;
            if (ui.mcButton("VSync: " + Lang.onOff(Settings.vsync), col2, ys[2], w, h, scClick)) {
                Settings.vsync = !Settings.vsync;
                glfwSwapInterval(Settings.vsync ? 1 : 0);
            }
        }
        if (vis(ys[3], top, bot)) {
            if (ui.mcButton(Lang.t("bobbing") + ": " + Lang.onOff(Settings.viewBobbing), col1, ys[3], w, h, scClick)) Settings.viewBobbing = !Settings.viewBobbing;
            Settings.brightness = ui.mcSlider(3, Lang.t("brightness") + ": " + (Settings.brightness <= 0.02f ? "Тускло" : (Settings.brightness >= 0.98f ? "Ярко" : "+" + Math.round(Settings.brightness * 100) + "%")), col2, ys[3], w, h, Settings.brightness, 0f, 1f, scClick);
        }
        if (vis(ys[4], top, bot)) {
            if (ui.mcButton(Lang.t("clouds") + ": " + Settings.CLOUD_NAMES[Settings.clouds], col1, ys[4], w, h, scClick)) Settings.clouds = (Settings.clouds + 1) % 3;
            Settings.cloudHeight = Math.round(ui.mcSlider(5, Lang.t("cloud_height") + ": " + Settings.cloudHeight, col2, ys[4], w, h, Settings.cloudHeight, 100, 164, scClick));
        }
        if (vis(ys[5], top, bot)) {
            if (ui.mcButton(Lang.t("particles") + ": " + Settings.PARTICLE_NAMES[Settings.particles], col1, ys[5], w, h, scClick)) Settings.particles = (Settings.particles + 1) % 3;
            if (ui.mcButton(Lang.t("gui_scale") + ": " + (Settings.guiScale == 0 ? "Авто" : String.valueOf(Math.min(UI.maxGuiScale(), Settings.guiScale))), col2, ys[5], w, h, scClick)) Settings.guiScale = Settings.guiScale >= UI.maxGuiScale() ? 0 : Settings.guiScale + 1;
        }
        if (vis(ys[6], top, bot)) {
            if (ui.mcButton(Lang.t("fullscreen") + ": " + Lang.onOff(Main.fullscreen), col1, ys[6], w, h, scClick)) Main.toggleFullscreen();
            if (ui.mcButton("Индикатор атаки: " + Settings.ATTACK_IND_NAMES[Settings.attackIndicator], col2, ys[6], w, h, scClick)) Settings.attackIndicator = (Settings.attackIndicator + 1) % 3;
        }
        if (vis(ys[7], top, bot)) {
            Settings.fovEffects = ui.mcSlider(25, Lang.t("fov_effects") + ": " + ui.pct(Settings.fovEffects), col1, ys[7], w, h, Settings.fovEffects, 0f, 1f, scClick);
            Settings.distortionEffects = ui.mcSlider(26, "Искажение: " + ui.pct(Settings.distortionEffects), col2, ys[7], w, h, Settings.distortionEffects, 0f, 1f, scClick);
        }
        if (vis(ys[8], top, bot)) {
            Settings.entityDistance = Math.round(ui.mcSlider(27, "Дальность сущн.: " + Settings.entityDistance + "%", col1, ys[8], w, h, Settings.entityDistance, 50, 500, scClick) / 25f) * 25;
            if (ui.mcButton(Lang.t("entity_shadows") + ": " + Lang.onOff(Settings.entityShadows), col2, ys[8], w, h, scClick)) Settings.entityShadows = !Settings.entityShadows;
        }
        if (vis(ys[9], top, bot)) {
            int oldMip = Settings.mipmapLevels;
            Settings.mipmapLevels = Math.round(ui.mcSlider(4, Lang.t("mipmaps") + ": " + (Settings.mipmapLevels == 0 ? Lang.t("off") : Settings.mipmapLevels), col1, ys[9], w, h, Settings.mipmapLevels, 0, 4, scClick));
            if (Settings.mipmapLevels != oldMip) GL.updateAtlasMipmaps(Textures.glId, Settings.mipmapLevels);
            int oldBlend = Settings.biomeBlend;
            Settings.biomeBlend = Math.round(ui.mcSlider(28, "Смеш. биомов: " + Settings.BIOME_BLEND_NAMES[Settings.biomeBlend], col2, ys[9], w, h, Settings.biomeBlend, 0, 7, scClick));
            if (Settings.biomeBlend != oldBlend && game.world != null) game.world.markAllDirty();
        }
        if (vis(ys[10], top, bot)) {
            if (ui.mcButton("Индик. автосохр.: " + Lang.onOff(Settings.autosaveIndicator), col1, ys[10], w, h, scClick)) Settings.autosaveIndicator = !Settings.autosaveIndicator;
            if (ui.mcButton(Lang.t("dyn_lights") + ": " + Lang.onOff(Settings.dynamicLights), col2, ys[10], w, h, scClick)) Settings.dynamicLights = !Settings.dynamicLights;
        }
        if (vis(ys[11], top, bot)) {
            if (ui.mcButton(Lang.t("fog") + ": " + Lang.onOff(Settings.fog), col1, ys[11], w, h, scClick)) Settings.fog = !Settings.fog;
            if (ui.mcButton(Lang.t("show_hand") + ": " + Lang.onOff(Settings.showHand), col2, ys[11], w, h, scClick)) Settings.showHand = !Settings.showHand;
        }
        if (vis(ys[12], top, bot)) {
            if (ui.mcButton(Lang.t("show_coords") + ": " + Lang.onOff(Settings.showCoords), col1, ys[12], w, h, scClick)) Settings.showCoords = !Settings.showCoords;
            if (ui.mcButton(Lang.t("show_fps") + ": " + Lang.onOff(Settings.showFps), col2, ys[12], w, h, scClick)) Settings.showFps = !Settings.showFps;
        }
        ui.endScissor();
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 28, 200, 20, clicked)) { Settings.save(); game.screen = UI.SCR_OPTIONS; }
    }

    public void renderAudioOptions(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered(Lang.t("music_sounds").replace("...", ""), ui.gw * 0.5f, 12, 1f, 0xFFFFFFFF, true);
        float col1 = ui.gw * 0.5f - 155, col2 = ui.gw * 0.5f + 5, w = 150, h = 19, y = 30, st = 23;

        Settings.masterVolume = ui.mcSlider(10, Lang.t("master_vol") + ": " + ui.pct(Settings.masterVolume), col1, y, 310, h, Settings.masterVolume, 0f, 1f, clicked);
        Settings.musicVolume = ui.mcSlider(11, Lang.t("music_vol") + ": " + ui.pct(Settings.musicVolume), col1, y + st, w, h, Settings.musicVolume, 0f, 1f, clicked);
        Settings.recordsVolume = ui.mcSlider(15, "Пластинки/ноты: " + ui.pct(Settings.recordsVolume), col2, y + st, w, h, Settings.recordsVolume, 0f, 1f, clicked);
        Settings.weatherVolume = ui.mcSlider(16, "Погода: " + ui.pct(Settings.weatherVolume), col1, y + st * 2, w, h, Settings.weatherVolume, 0f, 1f, clicked);
        Settings.blockVolume = ui.mcSlider(12, Lang.t("blocks_vol") + ": " + ui.pct(Settings.blockVolume), col2, y + st * 2, w, h, Settings.blockVolume, 0f, 1f, clicked);
        Settings.hostileVolume = ui.mcSlider(13, "Враждебные: " + ui.pct(Settings.hostileVolume), col1, y + st * 3, w, h, Settings.hostileVolume, 0f, 1f, clicked);
        Settings.friendlyVolume = ui.mcSlider(17, "Дружелюбные: " + ui.pct(Settings.friendlyVolume), col2, y + st * 3, w, h, Settings.friendlyVolume, 0f, 1f, clicked);
        Settings.playerVolume = ui.mcSlider(14, Lang.t("player_vol") + ": " + ui.pct(Settings.playerVolume), col1, y + st * 4, w, h, Settings.playerVolume, 0f, 1f, clicked);
        Settings.ambientVolume = ui.mcSlider(18, "Окружение: " + ui.pct(Settings.ambientVolume), col2, y + st * 4, w, h, Settings.ambientVolume, 0f, 1f, clicked);
        Settings.voiceVolume = ui.mcSlider(19, "Голос/Речь: " + ui.pct(Settings.voiceVolume), col1, y + st * 5, w, h, Settings.voiceVolume, 0f, 1f, clicked);
        if (ui.mcButton(Lang.t("subtitles") + ": " + Lang.onOff(Settings.showSubtitles), col2, y + st * 5, w, h, clicked)) {
            Settings.showSubtitles = !Settings.showSubtitles;
        }
        String musLbl = "Выбор музыки: " + Audio.getMusicDisplayName(Settings.selectedMusicTrack);
        if (ui.mcButton(musLbl, col1, y + st * 6, 310, h, clicked)) {
            musicScroll = 0;
            game.screen = UI.SCR_MUSIC_SELECT;
        }
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 28, 200, 20, clicked)) { Settings.save(); game.screen = UI.SCR_OPTIONS; }
    }

    public void renderMusicSelect(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered("Выбор музыки", ui.gw * 0.5f, 12, 1f, 0xFFFFFFFF, true);
        Font.drawCentered("Сейчас выбрано: " + Audio.getMusicDisplayName(Settings.selectedMusicTrack), ui.gw * 0.5f, 24, 0.85f, 0xFFFFFFA0, true);

        List<String> tracks = Audio.getAllMusicTrackIds();
        float top = 38, bot = ui.gh - 36;
        float rowH = 22f, listW = 280f;
        float lx = ui.gw * 0.5f - listW * 0.5f;
        float contentH = tracks.size() * rowH + 12f;
        float maxScroll = Math.max(0f, contentH - (bot - top));
        if (Input.scroll != 0) musicScroll = Math.max(0f, Math.min(maxScroll, musicScroll - (float) Input.scroll * 22f));

        ui.rect(0, top, ui.gw, bot - top, 0x66000000);
        boolean scClick = clicked && ui.my >= top && ui.my <= bot;
        ui.beginScissor(top, bot);
        for (int i = 0; i < tracks.size(); i++) {
            float ry = top + 6 + i * rowH - musicScroll;
            if (!vis(ry, top, bot)) continue;
            String id = tracks.get(i);
            boolean sel = id.equals(Settings.selectedMusicTrack);
            String label = (sel ? "> " : "") + Audio.getMusicDisplayName(id) + (sel ? " <" : "");
            if (sel) ui.rect(lx - 2, ry - 1, listW + 4, 21, 0x55FFFF55);
            if (ui.mcButton(label, lx, ry, listW, 19, scClick)) {
                Audio.selectMusicTrack(id);
                Settings.save();
            }
        }
        ui.endScissor();
        // Scrollbar indicator
        if (maxScroll > 1f) {
            float sbX = lx + listW + 6, sbH = bot - top - 8;
            ui.rect(sbX, top + 4, 4, sbH, 0x66000000);
            float thumbH = Math.max(16f, sbH * ((bot - top) / contentH));
            float thumbY = top + 4 + (musicScroll / maxScroll) * (sbH - thumbH);
            ui.rect(sbX, thumbY, 4, thumbH, 0xFFC0C0C0);
        }
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 28, 200, 20, clicked)) {
            Settings.save();
            game.screen = UI.SCR_AUDIO;
        }
    }

    public void renderControlsHub(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered(Lang.t("controls").replace("...", ""), ui.gw * 0.5f, 18, 1f, 0xFFFFFFFF, true);
        float col1 = ui.gw * 0.5f - 155, col2 = ui.gw * 0.5f + 5, w = 150, h = 20, y = 44;
        if (ui.mcButton(Lang.t("mouse_settings"), col1, y, w, h, clicked)) game.screen = UI.SCR_MOUSE;
        if (ui.mcButton(Lang.t("key_binds"), col2, y, w, h, clicked)) { controlsBindScroll = 0; rebindIdx = -1; game.screen = UI.SCR_KEYBINDS; }
        if (ui.mcButton(Lang.t("toggle_sneak") + ": " + Lang.t(Settings.toggleSneak ? "toggle" : "hold"), col1, y + 28, w, h, clicked)) Settings.toggleSneak = !Settings.toggleSneak;
        if (ui.mcButton(Lang.t("toggle_sprint") + ": " + Lang.t(Settings.toggleSprint ? "toggle" : "hold"), col2, y + 28, w, h, clicked)) Settings.toggleSprint = !Settings.toggleSprint;
        if (ui.mcButton(Lang.t("auto_jump") + ": " + Lang.onOff(Settings.autoJump), col1, y + 54, w, h, clicked)) Settings.autoJump = !Settings.autoJump;
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 30, 200, 20, clicked)) { Settings.save(); game.screen = UI.SCR_OPTIONS; }
    }

    public void renderMouseOptions(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered(Lang.t("mouse_settings").replace("...", ""), ui.gw * 0.5f, 16, 1f, 0xFFFFFFFF, true);
        float col1 = ui.gw * 0.5f - 155, col2 = ui.gw * 0.5f + 5, w = 150, h = 20, y = 40;
        String sensLbl = Settings.sensitivity <= 0.005f ? "* (0%)" : (Math.round(Settings.sensitivity * 200) + "%");
        Settings.sensitivity = ui.mcSlider(20, Lang.t("sensitivity") + ": " + sensLbl, col1, y, w, h, Settings.sensitivity, 0f, 1f, clicked);
        if (ui.mcButton(Lang.t("invert_y") + ": " + Lang.onOff(Settings.invertY), col2, y, w, h, clicked)) Settings.invertY = !Settings.invertY;
        Settings.scrollSensitivity = ui.mcSlider(30, "Прокрутка: " + String.format(Locale.US, "%.1f", Settings.scrollSensitivity), col1, y + 26, w, h, Settings.scrollSensitivity, 0.1f, 5.0f, clicked);
        if (ui.mcButton("Дискрет. прокрутка: " + Lang.onOff(Settings.discreteScroll), col2, y + 26, w, h, clicked)) Settings.discreteScroll = !Settings.discreteScroll;
        if (ui.mcButton("Сенсорный экран: " + Lang.onOff(Settings.touchscreenMode), col1, y + 52, w, h, clicked)) Settings.touchscreenMode = !Settings.touchscreenMode;
        if (ui.mcButton("Сырой ввод (Raw): " + Lang.onOff(Settings.rawMouseInput), col2, y + 52, w, h, clicked)) {
            Settings.rawMouseInput = !Settings.rawMouseInput;
            Input.applyRawMouseInput();
        }
        if (ui.mcButton("Плавная камера: " + Lang.onOff(Settings.smoothCamera), col1, y + 78, w, h, clicked)) Settings.smoothCamera = !Settings.smoothCamera;
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 30, 200, 20, clicked)) { Settings.save(); game.screen = UI.SCR_CONTROLS; }
    }

    private static final String[] BIND_LABELS = {
            "Идти вперёд", "Идти назад", "Шаг влево", "Шаг вправо", "Прыжок", "Приседание", "Спринт",
            "Инвентарь", "Выбросить предмет", "Смена рук", "Список игроков", "Открыть чат", "Ввод команды",
            "Смена камеры", "Скриншот", "Отладка (F3)", "Полный экран",
            "Слот хотбара 1", "Слот хотбара 2", "Слот хотбара 3", "Слот хотбара 4",
            "Слот хотбара 5", "Слот хотбара 6", "Слот хотбара 7", "Слот хотбара 8", "Слот хотбара 9", "Достижения"
    };
    private static final int[] BIND_DEFAULTS = {
            GLFW_KEY_W, GLFW_KEY_S, GLFW_KEY_A, GLFW_KEY_D, GLFW_KEY_SPACE, GLFW_KEY_LEFT_SHIFT, GLFW_KEY_LEFT_CONTROL,
            GLFW_KEY_E, GLFW_KEY_Q, GLFW_KEY_F, GLFW_KEY_TAB, GLFW_KEY_T, GLFW_KEY_SLASH,
            GLFW_KEY_F5, GLFW_KEY_F2, GLFW_KEY_F3, GLFW_KEY_F11,
            GLFW_KEY_1, GLFW_KEY_2, GLFW_KEY_3, GLFW_KEY_4, GLFW_KEY_5, GLFW_KEY_6, GLFW_KEY_7, GLFW_KEY_8, GLFW_KEY_9, GLFW_KEY_L
    };

    private static int getBind(int idx) {
        switch (idx) {
            case 0: return Settings.keyForward;
            case 1: return Settings.keyBack;
            case 2: return Settings.keyLeft;
            case 3: return Settings.keyRight;
            case 4: return Settings.keyJump;
            case 5: return Settings.keySneak;
            case 6: return Settings.keySprint;
            case 7: return Settings.keyInventory;
            case 8: return Settings.keyDrop;
            case 9: return Settings.keySwapHands;
            case 10: return Settings.keyPlayerList;
            case 11: return Settings.keyChat;
            case 12: return Settings.keyCommand;
            case 13: return Settings.keyPerspective;
            case 14: return Settings.keyScreenshot;
            case 15: return Settings.keyDebug;
            case 16: return Settings.keyFullscreen;
            case 26: return Settings.keyAdvancements;
            default: return (idx >= 17 && idx < 26) ? Settings.keyHotbar[idx - 17] : GLFW_KEY_UNKNOWN;
        }
    }

    private static void setBind(int idx, int code) {
        switch (idx) {
            case 0: Settings.keyForward = code; break;
            case 1: Settings.keyBack = code; break;
            case 2: Settings.keyLeft = code; break;
            case 3: Settings.keyRight = code; break;
            case 4: Settings.keyJump = code; break;
            case 5: Settings.keySneak = code; break;
            case 6: Settings.keySprint = code; break;
            case 7: Settings.keyInventory = code; break;
            case 8: Settings.keyDrop = code; break;
            case 9: Settings.keySwapHands = code; break;
            case 10: Settings.keyPlayerList = code; break;
            case 11: Settings.keyChat = code; break;
            case 12: Settings.keyCommand = code; break;
            case 13: Settings.keyPerspective = code; break;
            case 14: Settings.keyScreenshot = code; break;
            case 15: Settings.keyDebug = code; break;
            case 16: Settings.keyFullscreen = code; break;
            case 26: Settings.keyAdvancements = code; break;
            default: if (idx >= 17 && idx < 26) Settings.keyHotbar[idx - 17] = code; break;
        }
    }

    private static boolean hasBindConflict(int idx, int k) {
        if (k == GLFW_KEY_UNKNOWN) return false;
        for (int i = 0; i < BIND_LABELS.length; i++) if (i != idx && getBind(i) == k) return true;
        return false;
    }

    public void renderKeyBinds(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered(Lang.t("key_binds").replace("...", ""), ui.gw * 0.5f, 10, 1f, 0xFFFFFFFF, true);
        float top = 26, bot = ui.gh - 34, viewH = bot - top;
        ui.rect(0, top, ui.gw, viewH, 0x77000000);
        float rowH = 22, contentH = BIND_LABELS.length * rowH;
        controlsBindScroll = Math.max(0f, Math.min(Math.max(0f, contentH - viewH + 8), controlsBindScroll));

        float rowW = Math.min(310, ui.gw - 24), x0 = (ui.gw - rowW) * 0.5f;
        boolean scClick = clicked && ui.my >= top && ui.my <= bot;
        ui.beginScissor(top, bot);
        for (int i = 0; i < BIND_LABELS.length; i++) {
            float ry = top + 4 + i * rowH - controlsBindScroll;
            if (ry + rowH < top || ry > bot) continue;
            Font.draw(BIND_LABELS[i], x0 + 4, ry + 5, 1f, 0xFFFFFFFF, true);
            int curKey = getBind(i);
            String kn = (rebindIdx == i) ? "> " + Settings.keyName(curKey) + " <" : Settings.keyName(curKey);
            boolean conflict = hasBindConflict(i, curKey);
            if (ui.mcButton(kn, x0 + rowW - 126, ry, 72, 18, scClick)) rebindIdx = i;
            if (conflict && rebindIdx != i) ui.rect(x0 + rowW - 126, ry + 16, 72, 2, 0xFFFF4444);
            if (ui.mcButton("Сброс", x0 + rowW - 50, ry, 48, 18, scClick, curKey != BIND_DEFAULTS[i])) {
                setBind(i, BIND_DEFAULTS[i]);
                if (rebindIdx == i) rebindIdx = -1;
            }
        }
        ui.endScissor();
        if (ui.mcButton("Сбросить всё", ui.gw * 0.5f - 154, ui.gh - 28, 150, 20, clicked)) {
            Settings.resetKeyBinds(); rebindIdx = -1;
        }
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f + 4, ui.gh - 28, 150, 20, clicked)) {
            rebindIdx = -1; Settings.save(); game.screen = UI.SCR_CONTROLS;
        }
    }

    public void renderChatOptions(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered(Lang.t("chat_settings").replace("...", ""), ui.gw * 0.5f, 10, 1f, 0xFFFFFFFF, true);
        float top = 26, bot = ui.gh - 34, viewH = bot - top;
        ui.rect(0, top, ui.gw, viewH, 0x55000000);
        int rows = 7;
        float step = 23, contentH = rows * step;
        chatOptScroll = Math.max(0f, Math.min(Math.max(0f, contentH - viewH + 8), chatOptScroll));
        float col1 = ui.gw * 0.5f - 155, col2 = ui.gw * 0.5f + 5, w = 150, h = 19;
        float[] ys = new float[rows];
        for (int r = 0; r < rows; r++) ys[r] = top + 6 + r * step - chatOptScroll;
        boolean scClick = clicked && ui.my >= top && ui.my <= bot;
        ui.beginScissor(top, bot);

        if (vis(ys[0], top, bot)) {
            if (ui.mcButton("Чат: " + Settings.CHAT_VIS_NAMES[Settings.chatVisibility], col1, ys[0], w, h, scClick)) Settings.chatVisibility = (Settings.chatVisibility + 1) % 3;
            if (ui.mcButton("Цвета в чате: " + Lang.onOff(Settings.chatColors), col2, ys[0], w, h, scClick)) Settings.chatColors = !Settings.chatColors;
        }
        if (vis(ys[1], top, bot)) {
            if (ui.mcButton("Веб-ссылки: " + Lang.onOff(Settings.chatWebLinks), col1, ys[1], w, h, scClick)) Settings.chatWebLinks = !Settings.chatWebLinks;
            if (ui.mcButton("Спросить ссылку: " + Lang.onOff(Settings.chatLinkPrompt), col2, ys[1], w, h, scClick)) Settings.chatLinkPrompt = !Settings.chatLinkPrompt;
        }
        if (vis(ys[2], top, bot)) {
            Settings.chatOpacity = ui.mcSlider(40, "Непрозр. текста: " + ui.pct(Settings.chatOpacity), col1, ys[2], w, h, Settings.chatOpacity, 0.1f, 1f, scClick);
            Settings.textBgOpacity = ui.mcSlider(41, "Фон текста: " + ui.pct(Settings.textBgOpacity), col2, ys[2], w, h, Settings.textBgOpacity, 0f, 1f, scClick);
        }
        if (vis(ys[3], top, bot)) {
            Settings.chatScale = ui.mcSlider(42, "Размер шрифта: " + ui.pct(Settings.chatScale), col1, ys[3], w, h, Settings.chatScale, 0.5f, 1f, scClick);
            Settings.chatLineSpacing = ui.mcSlider(43, "Интервал строк: " + ui.pct(Settings.chatLineSpacing), col2, ys[3], w, h, Settings.chatLineSpacing, 0f, 1f, scClick);
        }
        if (vis(ys[4], top, bot)) {
            Settings.chatWidth = Math.round(ui.mcSlider(44, "Ширина: " + Settings.chatWidth + "px", col1, ys[4], w, h, Settings.chatWidth, 40, 320, scClick));
            Settings.chatFocusedHeight = Math.round(ui.mcSlider(45, "Выс. (фокус): " + Settings.chatFocusedHeight + "px", col2, ys[4], w, h, Settings.chatFocusedHeight, 20, 180, scClick));
        }
        if (vis(ys[5], top, bot)) {
            Settings.chatUnfocusedHeight = Math.round(ui.mcSlider(46, "Выс. (фон): " + Settings.chatUnfocusedHeight + "px", col1, ys[5], w, h, Settings.chatUnfocusedHeight, 20, 180, scClick));
            Settings.chatDelay = Math.round(ui.mcSlider(47, "Задержка: " + String.format(Locale.US, "%.1fс", Settings.chatDelay), col2, ys[5], w, h, Settings.chatDelay, 0f, 6f, scClick) * 10f) / 10f;
        }
        if (vis(ys[6], top, bot)) {
            if (ui.mcButton("Подсказки команд: " + Lang.onOff(Settings.commandSuggestions), col1, ys[6], w, h, scClick)) Settings.commandSuggestions = !Settings.commandSuggestions;
            if (ui.mcButton("Скрыв. имена: " + Lang.onOff(Settings.hideMatchedNames), col2, ys[6], w, h, scClick)) Settings.hideMatchedNames = !Settings.hideMatchedNames;
        }
        ui.endScissor();
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 28, 200, 20, clicked)) { Settings.save(); game.screen = UI.SCR_OPTIONS; }
    }

    public void renderSkinCustomization(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered(Lang.t("skin_custom").replace("...", ""), ui.gw * 0.5f, 14, 1f, 0xFFFFFFFF, true);
        float col1 = ui.gw * 0.5f - 180, col2 = ui.gw * 0.5f - 25, w = 148, h = 20, y = 40;
        if (ui.mcButton("Плащ: " + Lang.onOff(Settings.skinCape), col1, y, w, h, clicked)) Settings.skinCape = !Settings.skinCape;
        if (ui.mcButton("Куртка: " + Lang.onOff(Settings.skinJacket), col2, y, w, h, clicked)) Settings.skinJacket = !Settings.skinJacket;
        if (ui.mcButton("Лев. рукав: " + Lang.onOff(Settings.skinLeftSleeve), col1, y + 25, w, h, clicked)) Settings.skinLeftSleeve = !Settings.skinLeftSleeve;
        if (ui.mcButton("Прав. рукав: " + Lang.onOff(Settings.skinRightSleeve), col2, y + 25, w, h, clicked)) Settings.skinRightSleeve = !Settings.skinRightSleeve;
        if (ui.mcButton("Лев. штанина: " + Lang.onOff(Settings.skinLeftPants), col1, y + 50, w, h, clicked)) Settings.skinLeftPants = !Settings.skinLeftPants;
        if (ui.mcButton("Прав. штанина: " + Lang.onOff(Settings.skinRightPants), col2, y + 50, w, h, clicked)) Settings.skinRightPants = !Settings.skinRightPants;
        if (ui.mcButton("Шляпа: " + Lang.onOff(Settings.skinHat), col1, y + 75, w, h, clicked)) Settings.skinHat = !Settings.skinHat;
        if (ui.mcButton("Осн. рука: " + (Settings.mainHand == 1 ? "Правая" : "Левая"), col2, y + 75, w, h, clicked)) Settings.mainHand = 1 - Settings.mainHand;

        float nx = col1, ny = y + 113, nw = 303, nh = 18;
        Accounts.Account loggedAcc = Accounts.current();
        if (loggedAcc != null) {
            ui.editingNick = false;
            Font.draw("Ник игрока (аккаунт):", nx, ny - 11, 1f, 0xFFE0E0E0, true);
            ui.rect(nx - 1, ny - 1, nw + 2, nh + 2, 0xFF707070);
            ui.rect(nx, ny, nw, nh, 0xFF181818);
            Font.draw(loggedAcc.username, nx + 5, ny + 5, 1f, 0xFFAAAAAA, true);
        } else {
            boolean overNick = ui.mx >= nx && ui.mx <= nx + nw && ui.my >= ny && ui.my <= ny + nh;
            if (clicked) {
                if (overNick) { ui.editingNick = true; Audio.click(); }
                else if (ui.editingNick) { ui.editingNick = false; Settings.playerName = Settings.safePlayerName(); Settings.save(); }
            }
            Font.draw("Ник игрока:", nx, ny - 11, 1f, 0xFFE0E0E0, true);
            ui.rect(nx - 1, ny - 1, nw + 2, nh + 2, ui.editingNick ? 0xFFFFFFFF : (overNick ? 0xFFD0D0D0 : 0xFFA0A0A0));
            ui.rect(nx, ny, nw, nh, 0xFF000000);
            String nickDisp = (Settings.playerName != null ? Settings.playerName : "") + (ui.editingNick && (((int) (glfwGetTime() * 2)) & 1) == 0 ? "_" : "");
            Font.draw(nickDisp, nx + 5, ny + 5, 1f, 0xFFFFFFFF, true);
        }

        // Live 3D Steve skin preview on right side
        float px = ui.gw * 0.5f + 135, py = 40;
        ui.rect(px, py, 74, 108, 0x66000000);
        ui.flushQuads();
        game.renderer.renderInventoryPreview(game.player, (px + 37) * ui.scale, (py + 94) * ui.scale, 36f * ui.scale, (ui.mx - (px + 37)), (ui.my - (py + 35)));

        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 30, 200, 20, clicked)) { ui.editingNick = false; Settings.playerName = Settings.safePlayerName(); Settings.save(); game.screen = UI.SCR_OPTIONS; }
    }

    private void refreshResourcePacks() {
        availPacks.clear();
        activePacks.clear();
        activePacks.add("Встроенный texstures 1.21.1");
        if (Settings.highContrast) activePacks.add("Высокий контраст (UI)");
        else availPacks.add("Высокий контраст (UI)");
        File rpDir = new File("resourcepacks");
        File[] list = rpDir.isDirectory() ? rpDir.listFiles() : null;
        if (list != null) {
            for (File f : list) {
                String n = f.getName();
                if (f.isDirectory() || n.toLowerCase().endsWith(".zip")) {
                    if (n.equals(Settings.resourcePack)) activePacks.add(n);
                    else availPacks.add(n);
                }
            }
        }
    }

    public void renderResourcePacks(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered("Выбор наборов ресурсов", ui.gw * 0.5f, 12, 1f, 0xFFFFFFFF, true);
        float colW = 146, colH = ui.gh - 82, xL = ui.gw * 0.5f - colW - 8, xR = ui.gw * 0.5f + 8, y0 = 36;
        Font.drawCentered("Доступные", xL + colW * 0.5f, 24, 1f, 0xFFFFFFFF, true);
        Font.drawCentered("Выбранные", xR + colW * 0.5f, 24, 1f, 0xFFFFFFFF, true);
        ui.rect(xL, y0, colW, colH, 0x88000000);
        ui.rect(xR, y0, colW, colH, 0x88000000);
        boolean rpClick = clicked && ui.my >= y0 && ui.my <= y0 + colH;
        ui.beginScissor(y0, y0 + colH);

        for (int i = 0; i < availPacks.size(); i++) {
            float ry = y0 + 4 + i * 24;
            boolean sel = (i == rpSelAvail);
            boolean hov = ui.my >= y0 && ui.my <= y0 + colH && ui.mx >= xL && ui.mx <= xL + colW && ui.my >= ry && ui.my <= ry + 22;
            if (sel) ui.rect(xL + 2, ry, colW - 4, 22, 0x44FFFFFF);
            Font.draw(availPacks.get(i), xL + 6, ry + 7, 1f, 0xFFE0E0E0, true);
            if (hov && rpClick) {
                if (sel) {
                    String p = availPacks.get(i);
                    if (p.startsWith("Высокий контраст")) Settings.highContrast = true;
                    else Settings.resourcePack = p;
                    refreshResourcePacks();
                } else rpSelAvail = i;
                Audio.click();
            }
        }
        for (int i = 0; i < activePacks.size(); i++) {
            float ry = y0 + 4 + i * 24;
            boolean sel = (i == rpSelActive);
            boolean hov = ui.my >= y0 && ui.my <= y0 + colH && ui.mx >= xR && ui.mx <= xR + colW && ui.my >= ry && ui.my <= ry + 22;
            if (sel) ui.rect(xR + 2, ry, colW - 4, 22, 0x44FFFFFF);
            Font.draw(activePacks.get(i), xR + 6, ry + 7, 1f, i == 0 ? 0xFF88FF88 : 0xFFFFFFFF, true);
            if (hov && rpClick) {
                if (sel && i > 0) {
                    String p = activePacks.get(i);
                    if (p.startsWith("Высокий контраст")) Settings.highContrast = false;
                    else Settings.resourcePack = "default";
                    refreshResourcePacks();
                } else rpSelActive = i;
                Audio.click();
            }
        }
        ui.endScissor();
        if (ui.mcButton("Открыть папку наборов", xL, ui.gh - 30, colW, 20, clicked)) {
            File d = new File("resourcepacks"); d.mkdirs();
            try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(d); } catch (Exception ignored) {}
        }
        if (ui.mcButton(Lang.t("done"), xR, ui.gh - 30, colW, 20, clicked)) { Settings.save(); game.screen = UI.SCR_OPTIONS; }
    }

    public void renderAccessibilityOptions(Game game, boolean clicked) {
        ui.optionsBackdrop();
        Font.drawCentered(Lang.t("accessibility").replace("...", ""), ui.gw * 0.5f, 10, 1f, 0xFFFFFFFF, true);
        float top = 26, bot = ui.gh - 34, viewH = bot - top;
        ui.rect(0, top, ui.gw, viewH, 0x55000000);
        int rows = 8;
        float step = 23, contentH = rows * step;
        chatOptScroll = Math.max(0f, Math.min(Math.max(0f, contentH - viewH + 8), chatOptScroll));
        float col1 = ui.gw * 0.5f - 155, col2 = ui.gw * 0.5f + 5, w = 150, h = 19;
        float[] ys = new float[rows];
        for (int r = 0; r < rows; r++) ys[r] = top + 6 + r * step - chatOptScroll;
        boolean scClick = clicked && ui.my >= top && ui.my <= bot;
        ui.beginScissor(top, bot);

        if (vis(ys[0], top, bot)) {
            if (ui.mcButton("Диктор: " + Settings.NARRATOR_NAMES[Settings.narrator], col1, ys[0], w, h, scClick)) Settings.narrator = (Settings.narrator + 1) % 4;
            if (ui.mcButton(Lang.t("subtitles") + ": " + Lang.onOff(Settings.showSubtitles), col2, ys[0], w, h, scClick)) Settings.showSubtitles = !Settings.showSubtitles;
        }
        if (vis(ys[1], top, bot)) {
            Settings.textBgOpacity = ui.mcSlider(50, "Фон текста: " + ui.pct(Settings.textBgOpacity), col1, ys[1], w, h, Settings.textBgOpacity, 0f, 1f, scClick);
            if (ui.mcButton("Фон: " + (Settings.textBgEverywhere ? "Везде" : "Чат"), col2, ys[1], w, h, scClick)) Settings.textBgEverywhere = !Settings.textBgEverywhere;
        }
        if (vis(ys[2], top, bot)) {
            if (ui.mcButton("Высок. контраст: " + Lang.onOff(Settings.highContrast), col1, ys[2], w, h, scClick)) Settings.highContrast = !Settings.highContrast;
            if (ui.mcButton("Скрыть молнии: " + Lang.onOff(Settings.hideLightning), col2, ys[2], w, h, scClick)) Settings.hideLightning = !Settings.hideLightning;
        }
        if (vis(ys[3], top, bot)) {
            if (ui.mcButton("Индик. атаки: " + Settings.ATTACK_IND_NAMES[Settings.attackIndicator], col1, ys[3], w, h, scClick)) Settings.attackIndicator = (Settings.attackIndicator + 1) % 3;
            Settings.damageTilt = ui.mcSlider(51, "Покач. при уроне: " + ui.pct(Settings.damageTilt), col2, ys[3], w, h, Settings.damageTilt, 0f, 1f, scClick);
        }
        if (vis(ys[4], top, bot)) {
            Settings.fovEffects = ui.mcSlider(25, Lang.t("fov_effects") + ": " + ui.pct(Settings.fovEffects), col1, ys[4], w, h, Settings.fovEffects, 0f, 1f, scClick);
            Settings.distortionEffects = ui.mcSlider(26, "Искажение: " + ui.pct(Settings.distortionEffects), col2, ys[4], w, h, Settings.distortionEffects, 0f, 1f, scClick);
        }
        if (vis(ys[5], top, bot)) {
            Settings.darknessPulsing = ui.mcSlider(52, "Пульсация тьмы: " + ui.pct(Settings.darknessPulsing), col1, ys[5], w, h, Settings.darknessPulsing, 0f, 1f, scClick);
            if (ui.mcButton("Монохром лого: " + Lang.onOff(Settings.monochromeLogo), col2, ys[5], w, h, scClick)) Settings.monochromeLogo = !Settings.monochromeLogo;
        }
        if (vis(ys[6], top, bot)) {
            if (ui.mcButton(Lang.t("auto_jump") + ": " + Lang.onOff(Settings.autoJump), col1, ys[6], w, h, scClick)) Settings.autoJump = !Settings.autoJump;
            if (ui.mcButton(Lang.t("toggle_sneak") + ": " + Lang.t(Settings.toggleSneak ? "toggle" : "hold"), col2, ys[6], w, h, scClick)) Settings.toggleSneak = !Settings.toggleSneak;
        }
        if (vis(ys[7], top, bot)) {
            int ms = Settings.TRANSITION_MS[Settings.transitionMode];
            String label = Lang.t("ui_transitions") + ": ";
            String value = ms == 0 ? Lang.onOff(false) : ms + (Settings.language < 4 && Settings.language != 1 ? " мс" : " ms");
            if (ui.mcButton(label + value, col1, ys[7], w, h, scClick))
                Settings.transitionMode = (Settings.transitionMode + 1) % Settings.TRANSITION_MS.length;
        }
        ui.endScissor();
        if (ui.mcButton(Lang.t("done"), ui.gw * 0.5f - 100, ui.gh - 28, 200, 20, clicked)) {
            Settings.save();
            game.screen = ui.accessReturnScreen;
        }
    }

    public void renderCredits(Game game, boolean clicked) {
        ui.dirtBackground();
        ui.rect(0, 0, ui.gw, ui.gh, 0x88000000);
        boolean fast = Input.down(GLFW_KEY_SPACE) || Input.buttons[GLFW_MOUSE_BUTTON_LEFT];
        // 2.5x slower than original (0.45 -> 0.18, 1.8 -> 0.72)
        creditsScroll += (fast ? 0.72f : 0.18f);

        float textScale = 3.0f;
        float lineStep = 34f;
        float maxW = Math.max(120f, ui.gw - 32f);

        // Word-wrap END_POEM lines so 3x-scaled text always fits cleanly inside the viewport
        List<String> wrapped = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        for (String raw : END_POEM) {
            int col = raw.startsWith("JavaCraft") || raw.startsWith("Copyright") ? 0xFFFFFF55 : 0xFFE0E0E0;
            if (raw.isEmpty() || Font.width(raw, textScale) <= maxW) {
                wrapped.add(raw);
                colors.add(col);
            } else {
                String[] words = raw.split(" ");
                StringBuilder cur = new StringBuilder();
                for (String w : words) {
                    String cand = cur.length() == 0 ? w : cur + " " + w;
                    if (cur.length() > 0 && Font.width(cand, textScale) > maxW) {
                        wrapped.add(cur.toString());
                        colors.add(col);
                        cur.setLength(0);
                        cur.append(w);
                    } else {
                        cur.setLength(0);
                        cur.append(cand);
                    }
                }
                if (cur.length() > 0) {
                    wrapped.add(cur.toString());
                    colors.add(col);
                }
            }
        }

        float baseY = ui.gh - 30 - creditsScroll;
        for (int i = 0; i < wrapped.size(); i++) {
            float y = baseY + i * lineStep;
            if (y < -lineStep || y > ui.gh) continue;
            String line = wrapped.get(i);
            if (!line.isEmpty()) {
                Font.drawCentered(line, ui.gw * 0.5f, y, textScale, colors.get(i), true);
            }
        }
        if (baseY + wrapped.size() * lineStep < -40) {
            creditsScroll = 0f;
            if (ui.creditsReturnScreen == UI.SCR_PLAY) {
                game.screen = UI.SCR_PLAY;
                Input.setGrabbed(true);
                return;
            }
        }
        if (ui.mcButton(Lang.t("done"), ui.gw - 68, ui.gh - 26, 60, 20, clicked)) {
            game.screen = ui.creditsReturnScreen;
            if (game.screen == UI.SCR_PLAY) Input.setGrabbed(true);
        }
    }

    private static boolean vis(float y, float top, float bot) {
        return y + 19 >= top && y <= bot;
    }

    public void handleScroll(int screen, double dy) {
        float d = (float) (-dy * 18.0);
        if (screen == UI.SCR_VIDEO) videoScroll = Math.max(0f, videoScroll + d);
        else if (screen == UI.SCR_KEYBINDS) controlsBindScroll = Math.max(0f, controlsBindScroll + d);
        else if (screen == UI.SCR_CHAT_OPT || screen == UI.SCR_ACCESSIBILITY) chatOptScroll = Math.max(0f, chatOptScroll + d);
        else if (screen == UI.SCR_GAMERULES) ruleScroll = Math.max(0f, ruleScroll + d);
        else if (screen == UI.SCR_STATS) statsScroll = Math.max(0f, statsScroll + d);
    }

    public boolean handleInput(Game game, Input.Ev ev) {
        if ((game.screen == UI.SCR_TITLE || game.screen == UI.SCR_SKIN) && ui.editingNick && Accounts.current() == null) {
            if (Settings.playerName == null) Settings.playerName = "";
            if (ev.type == 1) {
                char c = (char) ev.code;
                if (c > 32 && c != 127 && Settings.playerName.length() < 16) Settings.playerName += c;
                return true;
            } else if (ev.type == 0) {
                if (ev.code == GLFW_KEY_BACKSPACE && !Settings.playerName.isEmpty()) {
                    Settings.playerName = Settings.playerName.substring(0, Settings.playerName.length() - 1);
                } else if (ev.code == GLFW_KEY_ENTER || ev.code == GLFW_KEY_KP_ENTER || ev.code == GLFW_KEY_ESCAPE) {
                    ui.editingNick = false;
                    Settings.playerName = Settings.safePlayerName();
                    Settings.save();
                }
                return true;
            }
        }
        if (game.screen == UI.SCR_KEYBINDS && rebindIdx >= 0) {
            if (ev.type == 0) {
                setBind(rebindIdx, ev.code == GLFW_KEY_ESCAPE ? GLFW_KEY_UNKNOWN : ev.code);
                rebindIdx = -1;
                Settings.save();
            }
            return true;
        }
        if (game.screen == UI.SCR_ADD_SERVER) {
            if (ev.type == 1 && (char) ev.code >= 32) {
                if (mpField == 0 && srvName.length() < 28) srvName += (char) ev.code;
                else if (mpField == 1 && srvAddr.length() < 40) srvAddr += (char) ev.code;
                return true;
            } else if (ev.type == 0) {
                if (ev.code == GLFW_KEY_BACKSPACE) {
                    if (mpField == 0 && !srvName.isEmpty()) srvName = srvName.substring(0, srvName.length() - 1);
                    else if (mpField == 1 && !srvAddr.isEmpty()) srvAddr = srvAddr.substring(0, srvAddr.length() - 1);
                } else if (ev.code == GLFW_KEY_TAB) mpField = 1 - mpField;
                else if (ev.code == GLFW_KEY_ESCAPE) game.screen = UI.SCR_MULTIPLAYER;
                return true;
            }
        }
        if (game.screen == UI.SCR_DIRECT_CONNECT) {
            if (ev.type == 1 && (char) ev.code >= 32 && directAddr.length() < 40) { directAddr += (char) ev.code; return true; }
            if (ev.type == 0) {
                if (ev.code == GLFW_KEY_BACKSPACE && !directAddr.isEmpty()) directAddr = directAddr.substring(0, directAddr.length() - 1);
                else if (ev.code == GLFW_KEY_ENTER && !directAddr.trim().isEmpty()) tryConnectServer(game, directAddr.trim());
                else if (ev.code == GLFW_KEY_ESCAPE) game.screen = UI.SCR_MULTIPLAYER;
                return true;
            }
        }
        if (game.screen == UI.SCR_JOIN_CODE) {
            if (ev.type == 1 && (char) ev.code >= 32) {
                char ch = (char) ev.code;
                if (joinField == 0 && joinCodeStr.length() < 12) joinCodeStr += Character.toUpperCase(ch);
                else if (joinField == 1 && Settings.relayServer.length() < 48) Settings.relayServer += ch;
                return true;
            } else if (ev.type == 0) {
                if (ev.code == GLFW_KEY_BACKSPACE) {
                    if (joinField == 0 && !joinCodeStr.isEmpty()) joinCodeStr = joinCodeStr.substring(0, joinCodeStr.length() - 1);
                    else if (joinField == 1 && !Settings.relayServer.isEmpty()) Settings.relayServer = Settings.relayServer.substring(0, Settings.relayServer.length() - 1);
                } else if (ev.code == GLFW_KEY_TAB) joinField = 1 - joinField;
                else if (ev.code == GLFW_KEY_ENTER && !joinCodeStr.trim().isEmpty()) {
                    Settings.save();
                    game.net.stopLanListener();
                    game.net.connectRelayRoom(game, Settings.relayServer, joinCodeStr.trim());
                }
                else if (ev.code == GLFW_KEY_ESCAPE) game.screen = UI.SCR_MULTIPLAYER;
                return true;
            }
        }
        if (game.screen == UI.SCR_ACCOUNT) {
            if (ev.type == 1 && (char) ev.code >= 32) {
                char ch = (char) ev.code;
                if (Accounts.current() == null) {
                    if (accField == 0 && accUser.length() < 32) accUser += ch;
                    else if (accField == 1 && accPass.length() < 48) accPass += ch;
                    else if (accField == 2 && accEmail.length() < 48) accEmail += ch;
                    else if (accField == 3 && Settings.relayServer.length() < 48) Settings.relayServer += ch;
                } else if (accField == 3 && Settings.relayServer.length() < 48) {
                    Settings.relayServer += ch;
                }
                return true;
            } else if (ev.type == 0) {
                if (ev.code == GLFW_KEY_BACKSPACE) {
                    if (Accounts.current() == null) {
                        if (accField == 0 && !accUser.isEmpty()) accUser = accUser.substring(0, accUser.length() - 1);
                        else if (accField == 1 && !accPass.isEmpty()) accPass = accPass.substring(0, accPass.length() - 1);
                        else if (accField == 2 && !accEmail.isEmpty()) accEmail = accEmail.substring(0, accEmail.length() - 1);
                        else if (accField == 3 && !Settings.relayServer.isEmpty()) Settings.relayServer = Settings.relayServer.substring(0, Settings.relayServer.length() - 1);
                    } else if (accField == 3 && !Settings.relayServer.isEmpty()) {
                        Settings.relayServer = Settings.relayServer.substring(0, Settings.relayServer.length() - 1);
                    }
                } else if (ev.code == GLFW_KEY_TAB && Accounts.current() == null) {
                    accField = (accField + 1) % (accTab == 1 ? 4 : 4);
                    if (accTab == 0 && accField == 2) accField = 3;
                } else if (ev.code == GLFW_KEY_ESCAPE) {
                    Settings.save();
                    game.net.stopLanListener();
                    game.screen = UI.SCR_TITLE;
                }
                return true;
            }
        }
        if (game.screen == UI.SCR_FRIENDS) {
            if (ev.type == 1 && (char) ev.code >= 32) {
                if (friendField == 0 && friendInput.length() < 32) friendInput += (char) ev.code;
                return true;
            } else if (ev.type == 0) {
                if (ev.code == GLFW_KEY_BACKSPACE && friendField == 0 && !friendInput.isEmpty()) {
                    friendInput = friendInput.substring(0, friendInput.length() - 1);
                } else if (ev.code == GLFW_KEY_ENTER && !friendInput.trim().isEmpty()) {
                    String err = Accounts.sendFriendRequest(friendInput);
                    if (err == null) { friendStatus = "Отправлено / добавлено!"; friendInput = ""; }
                    else friendStatus = err;
                } else if (ev.code == GLFW_KEY_ESCAPE) {
                    game.net.stopLanListener();
                    game.screen = UI.SCR_TITLE;
                }
                return true;
            }
        }
        if (game.screen == UI.SCR_LAN) {
            if (ev.type == 1 && (char) ev.code >= 32) {
                char ch = (char) ev.code;
                if (lanField == 0 && Character.isDigit(ch) && lanPortStr.length() < 5) lanPortStr += ch;
                else if (lanField == 1 && Settings.relayServer.length() < 48) Settings.relayServer += ch;
                return true;
            }
            if (ev.type == 0) {
                if (ev.code == GLFW_KEY_BACKSPACE) {
                    if (lanField == 0 && !lanPortStr.isEmpty()) lanPortStr = lanPortStr.substring(0, lanPortStr.length() - 1);
                    else if (lanField == 1 && !Settings.relayServer.isEmpty()) Settings.relayServer = Settings.relayServer.substring(0, Settings.relayServer.length() - 1);
                } else if (ev.code == GLFW_KEY_TAB) lanField = 1 - lanField;
                else if (ev.code == GLFW_KEY_ESCAPE) game.screen = UI.SCR_PAUSE;
                return true;
            }
        }
        return false;
    }
}
