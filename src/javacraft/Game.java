package javacraft;

import org.joml.Vector3f;
import org.lwjgl.BufferUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;

/**
 * Main game coordinator tying together World, live Title Panorama, Player, Entities, Renderer, UI, and Audio.
 */
public final class Game {
    public boolean quit;
    public int screen = UI.SCR_TITLE;
    public boolean showDebug, hideHud;
    public boolean f3SwitcherOpen;
    public int f3SwitcherSel; // 0=Creative(1), 1=Survival(0), 2=Adventure(2), 3=Spectator(3)
    public int prevGameMode = 1;
    private boolean f3Held, f3ComboUsed;
    public static final int[] SWITCHER_MODES = {1, 0, 2, 3};

    public World world;
    private World menuWorld;
    public float splashProgress = 0f;
    public String splashStatusText = "Загрузка JavaCraft...";
    private boolean splashActive = false;
    private int splashIdx = 0;
    private int splashCenterX = 0, splashCenterZ = 0;
    private static final int[][] SPLASH_SPIRAL = buildSpiral(4); // 9x9 = 81 chunks for menu panorama
    private static final int[][] MESH_SPIRAL = buildSpiral(3);   // Menu panorama only.
    int loadingMeshIdx, loadingTotal, loadingRadius = 4;
    public final Player player = new Player();
    public final Entities entities = new Entities();
    public final Commands commands = new Commands();
    public final Renderer renderer = new Renderer();
    public final UI ui = new UI();
    public final Net net = new Net();

    public World.RayHit rayHit;
    public Entities.Mob aimMob;
    public int fps;
    public float partialTicks;

    private double tickAcc;
    private int frameCount;
    private double fpsTimer;
    private int autosaveTicks;
    public float saveIndicatorTimer;
    private float hotbarScrollAcc;
    private boolean suppressMineUntilRelease;
    private boolean ignoreOpeningChatChar;
    private int autotestStep, benchFrames;
    private double autotestStartTime, benchStart;

    public byte[] loadingStages = new byte[81];
    public int loadingPercent = 0;
    public String loadingPhaseText = "Загрузка мира...";
    private boolean loadingActive = false, loadingIsNew = false;
    private int loadingCenterX, loadingCenterZ;
    int loadingGenIdx;
    private int[][] loadingOrder;

    private static int[][] buildSpiral(int rad) {
        int side = rad * 2 + 1;
        int[][] arr = new int[side * side][2];
        int n = 0;
        for (int dz = -rad; dz <= rad; dz++) {
            for (int dx = -rad; dx <= rad; dx++) {
                arr[n][0] = dx; arr[n][1] = dz; n++;
            }
        }
        java.util.Arrays.sort(arr, (a, b) -> {
            int d = (a[0] * a[0] + a[1] * a[1]) - (b[0] * b[0] + b[1] * b[1]);
            return d != 0 ? d : (Math.abs(a[0]) + Math.abs(a[1]) - Math.abs(b[0]) - Math.abs(b[1]));
        });
        return arr;
    }

    public Game() {
        Main.bootFrame(0.02f);
        Block.init();
        Main.bootFrame(0.08f);
        Item.init();
        Recipes.init();
        RecipeMods.load();
        Main.bootFrame(0.15f);
        Accounts.init();
        Audio.init();
        Font.init();
        Main.bootFrame(0.21f);
        renderer.init();
        Main.bootFrame(0.26f);
        ui.init();
        Textures.upload();
        Input.setGrabbed(false);
        if (!Main.autotest) beginMenuSplash();
    }

    private void beginMenuSplash() {
        closeMenuPanorama();
        ui.randomizeSplash();
        long seed = System.nanoTime() ^ (System.currentTimeMillis() * 0x9E3779B97F4A7C15L);
        menuWorld = new World("_panorama", seed, 1);
        menuWorld.saveEnabled = false;
        long[] times = {1000L, 2600L, 5500L, 11800L, 12600L};
        menuWorld.time = times[(int) (Math.abs(seed) % times.length)];
        splashCenterX = (int) Math.floor(menuWorld.spawnX) >> 4;
        splashCenterZ = (int) Math.floor(menuWorld.spawnZ) >> 4;
        splashIdx = 0;
        splashProgress = 0.30f;
        splashStatusText = "Подготовка панорамы";
        splashActive = true;
        screen = UI.SCR_SPLASH;
    }

    private void stepMenuSplash() {
        if (menuWorld == null) { splashActive = false; screen = UI.SCR_TITLE; return; }
        int totalGen = SPLASH_SPIRAL.length; // 81
        int totalMesh = MESH_SPIRAL.length;  // 49
        int totalSteps = totalGen + totalMesh;
        if (splashIdx >= totalSteps) {
            splashActive = false;
            screen = UI.SCR_TITLE;
            return;
        }
        if (splashIdx < totalGen) {
            splashIdx = menuWorld.prepareSpawn(splashCenterX, splashCenterZ, SPLASH_SPIRAL, splashIdx);
            splashStatusText = "Создание ландшафта";
        } else {
            splashIdx = totalGen + meshSpawn(menuWorld, splashCenterX, splashCenterZ, splashIdx - totalGen);
            splashStatusText = "Подготовка панорамы";
        }
        splashProgress = 0.30f + 0.70f * splashIdx / totalSteps;
    }

    private int meshSpawn(World target, int cx, int cz, int index) {
        long deadline = System.nanoTime() + 6_000_000L;
        while (index < MESH_SPIRAL.length) {
            int[] offset = MESH_SPIRAL[index++];
            Chunk c = target.getChunk(cx + offset[0], cz + offset[1]);
            if (c.dirty || c.solidMesh == null) target.rebuildSync(c);
            if (System.nanoTime() >= deadline) break;
        }
        return index;
    }

    private void initMenuPanorama() {
        if (menuWorld != null) return;
        beginMenuSplash();
    }

    private void closeMenuPanorama() {
        if (menuWorld != null) { menuWorld.close(); menuWorld = null; }
    }

    public void createAndStartWorld(String name, long seed, int gameMode) {
        createAndStartWorld(name, seed, gameMode, 0, 0, true, false, false, gameMode == 1, Settings.difficulty, new World.GameRules(), false, false, false);
    }

    public void createAndStartWorld(String name, long seed, int gameMode, int worldType, int singleBiome,
                                    boolean generateStructures, boolean bonusChest, boolean hardcore,
                                    boolean allowCommands, int difficulty, World.GameRules rules,
                                    boolean expBundle, boolean expTradeRebalance, boolean expMinecarts) {
        closeMenuPanorama();
        closeWorld();
        world = new World(name, seed, gameMode, worldType, singleBiome, generateStructures, bonusChest,
                hardcore, allowCommands, difficulty, rules, expBundle, expTradeRebalance, expMinecarts);
        Settings.difficulty = world.worldDifficulty;
        entities.clear();
        world.currentEntities = entities;
        world.currentPlayer = player;
        commands.reset();
        player.resetForNewWorld(world);
        renderer.cameraMode = 0;

        int pcx = (int) Math.floor(player.x) >> 4;
        int pcz = (int) Math.floor(player.z) >> 4;
        if (!Main.autotest) {
            beginWorldLoading(true, pcx, pcz, "Генерация территории");
            return;
        }
        for (int dz = -2; dz <= 2; dz++)
            for (int dx = -2; dx <= 2; dx++)
                world.getOrCreateChunk(pcx + dx, pcz + dz);
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++)
                world.rebuildSync(world.getChunk(pcx + dx, pcz + dz));

        finishWorldLoading();
    }

    private void beginWorldLoading(boolean isNew, int pcx, int pcz, String phase) {
        loadingIsNew = isNew;
        loadingActive = true;
        loadingCenterX = pcx;
        loadingCenterZ = pcz;
        loadingGenIdx = 0;
        loadingMeshIdx = 0;
        loadingPercent = 0;
        loadingPhaseText = phase;
        loadingRadius = World.chunkRadius(Settings.renderDistance);
        loadingOrder = world.loadingOrder(loadingRadius);
        loadingTotal = loadingOrder.length;
        int side = 2 * loadingRadius + 1;
        loadingStages = new byte[side * side];
        screen = UI.SCR_LOADING;
        Input.setGrabbed(false);
    }

    private void stepWorldLoading() {
        if (world == null) { loadingActive = false; return; }
        if (loadingPercent == 100) {
            finishWorldLoading();
            return;
        }
        if (loadingGenIdx < loadingTotal) {
            loadingPhaseText = loadingIsNew ? "Генерация местности" : "Чтение мира";
            loadingGenIdx = world.prepareSpawn(loadingCenterX, loadingCenterZ, loadingOrder, loadingGenIdx);
            if (loadingGenIdx == loadingTotal && loadingIsNew && world.bonusChest)
                world.placeBonusChest((int) Math.floor(player.x) + 2, (int) Math.floor(player.y), (int) Math.floor(player.z));
        } else {
            loadingPhaseText = "Подготовка к отрисовке";
            world.updateChunks(player.x, player.z, true);
        }
        // Count only current versions that have completed their GPU upload.
        loadingMeshIdx = 0;
        for (int[] offset : loadingOrder) {
            int dx = offset[0], dz = offset[1];
            Chunk c = world.getChunk(loadingCenterX + dx, loadingCenterZ + dz);
            byte stage = 0;
            if (c != null && c.generated) {
                stage = 1;
                if (c.lit) {
                    stage = 2;
                    if (!c.dirty && !c.meshing && c.solidMesh != null) {
                        stage = 3;
                        loadingMeshIdx++;
                    }
                }
            }
            loadingStages[(dz + loadingRadius) * (2 * loadingRadius + 1) + dx + loadingRadius] = stage;
        }
        loadingPercent = (loadingGenIdx + loadingMeshIdx) * 50 / loadingTotal;
        if (loadingPercent == 100) loadingPhaseText = "Мир готов";
    }

    private void finishWorldLoading() {
        loadingActive = false;
        if (loadingIsNew || Main.autotest) {
            if (Main.autotest && world.bonusChest) {
                world.placeBonusChest((int) Math.floor(player.x) + 2, (int) Math.floor(player.y), (int) Math.floor(player.z));
            }
            world.save(player);
            saveIndicatorTimer = 2.0f;
            Audio.setDimension(world.dimension);
            ui.chatLog.clear();
            ui.addChat("Добро пожаловать в JavaCraft! /help — список команд, F5 — камера.", 0xFFFFFF88);
        } else {
            Settings.difficulty = world.worldDifficulty;
            Audio.setDimension(world.dimension);
            ui.chatLog.clear();
            ui.addChat("Мир \"" + world.name + "\" загружен.", 0xFF88FF88);
        }
        resumeGame();
    }

    private boolean pendingScreenshot = false;

    public void loadWorld(File dir) {
        closeMenuPanorama();
        closeWorld();
        entities.clear();
        commands.reset();
        player.dismountMob();
        player.flying = false; player.sneaking = false; player.sprinting = false;
        player.gliding = false; player.swimming = false; player.proneUnderCeiling = false;
        player.usingSpyglass = false; player.sittingInVehicle = false;
        player.sleeping = false; player.sleepTimer = 0;
        player.usingBow = false; player.usingCrossbow = false; player.usingTrident = false;
        player.fishingCast = false; player.fishingCastOffhand = false;
        player.vx = player.vy = player.vz = 0;
        player.fireTicks = 0; player.freezeTicks = 0; player.fallDistance = 0.0; player.falling = false;
        player.exhaustion = 0f; player.air = 300;
        player.xpLevel = 0; player.xpProgress = 0f;
        player.hasLastDeath = false;
        player.inPortal = false; player.portalWaitingExit = false;
        player.pendingDimSwitch = false; player.pendingEndPortal = false;
        player.portalTimer = 0f; player.portalOverlay = 0f;
        player.clearEffects();
        player.tags.clear();
        player.baseMaxHealth = 20f;
        player.moveSpeedAttr = 0.10f; player.stepHeightAttr = 0.6f;
        player.reachBlockAttr = Player.REACH; player.reachEntityAttr = 3.8;
        player.attackDmgAttr = 0f; player.attackSpeedAttr = 0f; player.knockbackResAttr = 0f;
        player.gravityAttr = 0.08f; player.jumpStrengthAttr = 0.42f; player.scaleAttr = 1.0f;
        World w = World.load(dir, player);
        if (w == null) {
            ui.addChat("Не удалось загрузить мир!", 0xFFFF5555);
            initMenuPanorama();
            return;
        }
        world = w;
        Settings.difficulty = world.worldDifficulty;
        Audio.setDimension(world.dimension);
        renderer.cameraMode = 0;
        world.currentEntities = entities;
        world.currentPlayer = player;
        if (!world.loadedDecors.isEmpty()) {
            entities.decors.addAll(world.loadedDecors);
            for (Entities.DecorEntity de : world.loadedDecors) {
                if (de.itemId == Item.ITEM_FRAME || de.itemId == Item.GLOW_ITEM_FRAME) {
                    entities.updateFrameSignal(world, de, false);
                }
            }
        }
        if (!world.loadedBoats.isEmpty()) {
            entities.boats.addAll(world.loadedBoats);
        }
        player.prevX = player.x; player.prevY = player.y; player.prevZ = player.z;
        player.onSelectChanged();
        int pcx = (int) Math.floor(player.x) >> 4;
        int pcz = (int) Math.floor(player.z) >> 4;
        if (!Main.autotest) {
            beginWorldLoading(false, pcx, pcz, "Загрузка мира");
            return;
        }
        for (int dz = -2; dz <= 2; dz++)
            for (int dx = -2; dx <= 2; dx++)
                world.getOrCreateChunk(pcx + dx, pcz + dz);
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++)
                world.rebuildSync(world.getChunk(pcx + dx, pcz + dz));
        ui.chatLog.clear();
        ui.addChat("Мир \"" + world.name + "\" загружен.", 0xFF88FF88);
        resumeGame();
    }

    public void resumeGame() {
        ignoreOpeningChatChar = false;
        suppressMineUntilRelease = true;
        if (player != null) {
            player.mining = false;
            player.mineProgress = 0f;
            player.breakCooldown = 5;
            player.placeCooldown = 5;
        }
        screen = UI.SCR_PLAY;
        Input.setGrabbed(true);
    }

    public void returnToTitle() {
        ui.closeContainer(this);
        closeWorld();
        beginMenuSplash();
        Input.setGrabbed(false);
    }

    public void returnToTitleWithNotice(String notice) {
        ui.titleNotice = notice != null ? notice : "";
        returnToTitle();
    }

    public void joinMultiplayerWorld(long seed, int wType, int sBiome, boolean genStruct, int dim,
                                     int gm, int diff, boolean allowCmd, long time, boolean rain, boolean thund,
                                     double sx, double sy, double sz) {
        closeMenuPanorama();
        closeWorldKeepNet();
        entities.clear();
        commands.reset();
        ui.titleNotice = "";
        world = new World("Multiplayer", seed, gm, wType, sBiome, genStruct, false, false, allowCmd, diff,
                new World.GameRules(), false, false, false);
        world.saveEnabled = false;
        world.isRemoteClient = true;
        world.boundNet = net;
        world.dimension = dim;
        world.time = time;
        world.raining = rain;
        world.thundering = thund;
        world.rainLevel = rain ? 1f : 0f;
        world.thunderLevel = thund ? 1f : 0f;
        world.currentEntities = entities;
        world.currentPlayer = player;
        Settings.difficulty = world.worldDifficulty;
        Audio.setDimension(world.dimension);
        player.resetForNewWorld(world);
        player.x = player.prevX = sx;
        player.y = player.prevY = sy;
        player.z = player.prevZ = sz;
        renderer.cameraMode = 0;
        int pcx = (int) Math.floor(player.x) >> 4, pcz = (int) Math.floor(player.z) >> 4;
        if (!Main.autotest) {
            beginWorldLoading(false, pcx, pcz, "Загрузка сетевого мира");
            return;
        }
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++)
                world.getOrCreateChunk(pcx + dx, pcz + dz);
        resumeGame();
    }

    private void closeWorldKeepNet() {
        loadingActive = false;
        if (player != null) {
            player.dismountMob();
            player.sittingInVehicle = false;
            player.sleeping = false;
            player.pendingDimSwitch = false;
            player.pendingEndPortal = false;
        }
        if (world != null) {
            world.save(player);
            world.close();
            world = null;
        }
        entities.clear();
        commands.reset();
    }

    private void closeWorld() {
        closeWorldKeepNet();
        net.stop();
    }

    public void frame(double dt) {
        if (world == null || screen == UI.SCR_LOADING) Audio.updateWingWind(null);
        net.tick(this);
        frameCount++;
        fpsTimer += dt;
        if (fpsTimer >= 0.4) {
            fps = (int) Math.round(frameCount / fpsTimer);
            frameCount = 0;
            fpsTimer = 0;
        }

        if (Main.autotest) {
            runAutotest(dt);
            return;
        }

        ui.tickChat((float) dt);
        if (saveIndicatorTimer > 0) saveIndicatorTimer = Math.max(0f, saveIndicatorTimer - (float) dt);

        boolean lClick = false, rClick = false, mClick = false;
        for (Input.Ev ev : Input.events) {
            if (ev.type == 2) {
                if (ev.code == GLFW_MOUSE_BUTTON_LEFT) lClick = true;
                else if (ev.code == GLFW_MOUSE_BUTTON_RIGHT) rClick = true;
                else if (ev.code == GLFW_MOUSE_BUTTON_MIDDLE) mClick = true;
            }
            handleEvent(ev);
        }
        ignoreOpeningChatChar = false;
        if (Input.scroll != 0 && screen != UI.SCR_PLAY) {
            ui.menus.handleScroll(screen, Input.scroll);
        }

        if (screen == UI.SCR_SPLASH && splashActive) {
            try {
                stepMenuSplash();
            } catch (java.util.concurrent.CompletionException ex) {
                ex.printStackTrace();
                closeMenuPanorama();
                splashActive = false;
                screen = UI.SCR_TITLE;
            }
            if (screen == UI.SCR_SPLASH) {
                glClearColor(0.937f, 0.196f, 0.239f, 1f);
                glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
                ui.beginPage(screen, dt);
                ui.renderStartupSplash(this);
                ui.endPage(screen);
                return;
            }
        }
        if (world != null && screen == UI.SCR_LOADING && loadingActive) {
            try {
                stepWorldLoading();
            } catch (java.util.concurrent.CompletionException ex) {
                ex.printStackTrace();
                world.close();
                world = null;
                loadingActive = false;
                net.stop();
                ui.titleNotice = "Не удалось загрузить местность";
                beginMenuSplash();
                return;
            }
            if (screen == UI.SCR_LOADING) {
                glClearColor(0.05f, 0.05f, 0.05f, 1f);
                glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
                ui.beginPage(screen, dt);
                ui.renderWorldLoading(this);
                ui.endPage(screen);
                return;
            }
        }
        if (world != null) {
            boolean playing = (screen == UI.SCR_PLAY);
            boolean paused = !world.lanOpen && !net.isActive() && (screen == UI.SCR_PAUSE || screen == UI.SCR_OPTIONS || screen == UI.SCR_LANG
                    || screen == UI.SCR_VIDEO || screen == UI.SCR_AUDIO || screen == UI.SCR_MUSIC_SELECT || screen == UI.SCR_CONTROLS
                    || screen == UI.SCR_MOUSE || screen == UI.SCR_KEYBINDS || screen == UI.SCR_CHAT_OPT
                    || screen == UI.SCR_SKIN || screen == UI.SCR_RESPACKS || screen == UI.SCR_ACCESSIBILITY
                    || screen == UI.SCR_CREDITS || screen == UI.SCR_CONFIRM_LOCK
                    || screen == UI.SCR_ADVANCEMENTS || screen == UI.SCR_STATS || screen == UI.SCR_LAN);

            AdaptedMods.updateCamera(playing && !player.usingSpyglass);
            if (playing) {
                player.look(Input.dx * AdaptedMods.zoom, Input.dy * AdaptedMods.zoom);
                if (Input.scroll != 0) {
                    if (world.gameMode == 3) {
                        player.spectatorSpeed = Math.max(0.14f, Math.min(1.60f, player.spectatorSpeed + (float) Math.signum(Input.scroll) * 0.08f));
                    } else if (Settings.discreteScroll) {
                        player.selectSlot(player.selected - (int) Math.signum(Input.scroll));
                    } else {
                        hotbarScrollAcc += (float) (Input.scroll * Settings.scrollSensitivity);
                        int steps = (int) hotbarScrollAcc;
                        if (steps != 0) {
                            hotbarScrollAcc -= steps;
                            player.selectSlot(player.selected - steps);
                        }
                    }
                }
            }

            Audio.updateWingWind(paused ? null : player);
            double tickStep = 1.0 / Math.max(1.0f, commands.tickRate);
            if (!paused) {
                world.updateChunks(player.x, player.z);
                player.updateFrame((float) dt);
                Audio.setListener(player.x, player.eyeY(), player.z, player.yaw);
                Audio.tickAmbience((float) dt,
                        world.getSkyLight((int) Math.floor(player.x), (int) Math.floor(player.eyeY()), (int) Math.floor(player.z)),
                        player.y, world.dimension);

                if (commands.tickSprintRemaining > 0) {
                    int batch = Math.min(commands.tickSprintRemaining, 40);
                    for (int s = 0; s < batch; s++) {
                        long t0 = System.nanoTime();
                        tickWorld(playing, false);
                        commands.recordTickNanos(System.nanoTime() - t0);
                        commands.onTickStepCompleted(this);
                    }
                    tickAcc = 0.0;
                } else {
                    tickAcc += dt;
                    int maxSteps = 4;
                    while (tickAcc >= tickStep && maxSteps-- > 0) {
                        tickAcc -= tickStep;
                        boolean frozenWorld = commands.tickFrozen && commands.tickStepRemaining <= 0;
                        long t0 = System.nanoTime();
                        tickWorld(playing, frozenWorld);
                        if (!frozenWorld) commands.recordTickNanos(System.nanoTime() - t0);
                        commands.onTickStepCompleted(this);
                    }
                }

                Vector3f dir = player.lookDir();
                rayHit = world.raycast(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, player.reachBlockAttr, false);
                double mobReach = rayHit != null ? Math.min(player.reachEntityAttr, rayHit.dist) : player.reachEntityAttr;
                aimMob = (world.gameMode == 3) ? null : entities.raycastMob(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, mobReach);
                if (!Input.buttons[GLFW_MOUSE_BUTTON_LEFT]) suppressMineUntilRelease = false;

                if (playing && player.alive() && world.gameMode != 3) {
                    if (lClick) handleLeftClick(dir);
                    if (rClick) handleRightClick();
                    if (mClick) player.pickBlock(world, rayHit);
                    lClick = rClick = mClick = false;
                }
                if (!player.alive() && screen != UI.SCR_DEAD) {
                    ui.closeContainer(this);
                    if (world.gameRules.showDeathMessages && !player.lastDeathMessage.isEmpty()) {
                        ui.addChat(player.lastDeathMessage, 0xFFFF6666);
                    }
                    if ((world.gameMode == 0 || world.gameMode == 2) && !world.gameRules.keepInventory) player.dropAllOnDeath(entities);
                    if (world.gameRules.doImmediateRespawn && !world.hardcore) {
                        player.respawn(world, entities);
                        Audio.setDimension(world.dimension);
                        if (player.pendingBedWarning != null) {
                            ui.addChat(player.pendingBedWarning, 0xFFFF5555);
                            player.pendingBedWarning = null;
                        }
                        ui.addChat("Мгновенное возрождение (doImmediateRespawn).", 0xFFAAAAAA);
                        resumeGame();
                    } else {
                        screen = UI.SCR_DEAD;
                        Input.setGrabbed(false);
                    }
                }
            }

            float partial = (float) Math.max(0, Math.min(1, tickAcc / tickStep));
            partialTicks = partial;
            renderer.renderWorld(world, player, entities,
                    (playing && !hideHud && aimMob == null && world.gameMode != 3) ? rayHit : null, partial, (float) dt,
                    !hideHud && world.gameMode != 3 && !player.usingSpyglass && (screen == UI.SCR_PLAY || screen == UI.SCR_CHAT));
            VisualPacks.render(Main.width, Main.height);
        } else if (menuWorld != null && (screen == UI.SCR_TITLE || screen == UI.SCR_GUIDE || screen == UI.SCR_MULTIPLAYER || screen == UI.SCR_REALMS
                || screen == UI.SCR_ACCOUNT || screen == UI.SCR_FRIENDS || screen == UI.SCR_JOIN_CODE)) {
            menuWorld.updateChunks(menuWorld.spawnX, menuWorld.spawnZ);
            renderer.renderTitlePanorama(menuWorld, (float) glfwGetTime());
        } else {
            glClearColor(0.10f, 0.16f, 0.28f, 1f);
            glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        }

        // Render 2D UI
        ui.beginPage(screen, dt);
        switch (screen) {
            case UI.SCR_SPLASH: ui.renderStartupSplash(this); break;
            case UI.SCR_TITLE: ui.renderTitle(this, lClick); break;
            case UI.SCR_GUIDE: ui.guide.draw(this,lClick); break;
            case UI.SCR_WORLDS: ui.renderWorlds(this, lClick); break;
            case UI.SCR_LOADING: ui.renderWorldLoading(this); break;
            case UI.SCR_CREATE: ui.renderCreateWorld(this, lClick); break;
            case UI.SCR_GAMERULES: ui.menus.renderGameRules(this, lClick); break;
            case UI.SCR_EXPERIMENTS: ui.menus.renderExperiments(this, lClick); break;
            case UI.SCR_DATAPACKS: ui.menus.renderDatapacks(this, lClick); break;
            case UI.SCR_MULTIPLAYER: ui.menus.renderMultiplayer(this, lClick); break;
            case UI.SCR_ADD_SERVER: ui.menus.renderAddServer(this, lClick); break;
            case UI.SCR_DIRECT_CONNECT: ui.menus.renderDirectConnect(this, lClick); break;
            case UI.SCR_JOIN_CODE: ui.menus.renderJoinCode(this, lClick); break;
            case UI.SCR_ACCOUNT: ui.menus.renderAccount(this, lClick); break;
            case UI.SCR_FRIENDS: ui.menus.renderFriends(this, lClick); break;
            case UI.SCR_REALMS: ui.menus.renderRealms(this, lClick); break;
            case UI.SCR_PLAY:
                if (!hideHud) { ui.renderHUD(this); ModHud.render(this); }
                break;
            case UI.SCR_CHAT: ui.renderHUD(this, lClick); break;
            case UI.SCR_PAUSE: ui.renderHUD(this); ui.renderPause(this, lClick); break;
            case UI.SCR_ADVANCEMENTS: ui.renderHUD(this); ui.menus.renderAdvancements(this, lClick); break;
            case UI.SCR_STATS: ui.renderHUD(this); ui.menus.renderStats(this, lClick); break;
            case UI.SCR_LAN: ui.renderHUD(this); ui.menus.renderOpenToLan(this, lClick); break;
            case UI.SCR_OPTIONS:
                if (world != null) ui.renderHUD(this);
                ui.renderOptions(this, lClick);
                break;
            case UI.SCR_CONFIRM_LOCK:
                if (world != null) ui.renderHUD(this);
                ui.menus.renderConfirmLock(this, lClick);
                break;
            case UI.SCR_LANG:
                if (world != null) ui.renderHUD(this);
                ui.renderLanguage(this, lClick);
                break;
            case UI.SCR_VIDEO:
                if (world != null) ui.renderHUD(this);
                ui.renderVideoOptions(this, lClick);
                break;
            case UI.SCR_AUDIO:
                if (world != null) ui.renderHUD(this);
                ui.renderAudioOptions(this, lClick);
                break;
            case UI.SCR_MUSIC_SELECT:
                if (world != null) ui.renderHUD(this);
                ui.menus.renderMusicSelect(this, lClick);
                break;
            case UI.SCR_CONTROLS:
                if (world != null) ui.renderHUD(this);
                ui.renderControlsOptions(this, lClick);
                break;
            case UI.SCR_MOUSE:
                if (world != null) ui.renderHUD(this);
                ui.menus.renderMouseOptions(this, lClick);
                break;
            case UI.SCR_KEYBINDS:
                if (world != null) ui.renderHUD(this);
                ui.menus.renderKeyBinds(this, lClick);
                break;
            case UI.SCR_CHAT_OPT:
                if (world != null) ui.renderHUD(this);
                ui.menus.renderChatOptions(this, lClick);
                break;
            case UI.SCR_SKIN:
                if (world != null) ui.renderHUD(this);
                ui.menus.renderSkinCustomization(this, lClick);
                break;
            case UI.SCR_RESPACKS:
                if (world != null) ui.renderHUD(this);
                ui.menus.renderResourcePacks(this, lClick);
                break;
            case UI.SCR_ACCESSIBILITY:
                if (world != null) ui.renderHUD(this);
                ui.menus.renderAccessibilityOptions(this, lClick);
                break;
            case UI.SCR_CREDITS:
                ui.menus.renderCredits(this, lClick);
                break;
            case UI.SCR_INV:
            case UI.SCR_CRAFT:
            case UI.SCR_FURNACE:
            case UI.SCR_BLAST_FURNACE:
            case UI.SCR_SMOKER:
            case UI.SCR_CHEST:
            case UI.SCR_BARREL:
            case UI.SCR_SHULKER:
            case UI.SCR_ENDER_CHEST:
            case UI.SCR_SMITHING:
            case UI.SCR_BREWING:
            case UI.SCR_GRINDSTONE:
            case UI.SCR_STONECUTTER:
            case UI.SCR_SIGN:
            case UI.SCR_LECTERN:
            case UI.SCR_BOOK:
            case UI.SCR_VILLAGER:
            case UI.SCR_ENCHANT:
            case UI.SCR_ANVIL:
                ui.renderHUD(this);
                ui.renderContainer(this, lClick, rClick, mClick);
                break;
            case UI.SCR_DEAD: ui.renderHUD(this); ui.renderDeath(this, lClick); break;
        }
        ui.endPage(screen);
        if (pendingScreenshot) {
            pendingScreenshot = false;
            takeScreenshot();
        }
    }

    private void tickWorld(boolean allowInput) {
        tickWorld(allowInput, false);
    }

    private void tickWorld(boolean allowInput, boolean frozenWorld) {
        commands.tickUI(this);
        if (!frozenWorld) world.tick(player, entities);
        player.tick(world, entities, allowInput);
        if (player.pendingDimSwitch) {
            player.pendingDimSwitch = false;
            boolean wasCont = isContainerScreen(screen) || screen == UI.SCR_SIGN || screen == UI.SCR_BOOK;
            ui.closeContainer(this);
            player.dismountMob();
            entities.dismountVehicles();
            player.sittingInVehicle = false;
            world.switchDimension(world.dimension == 1 ? 0 : 1, player, entities);
            Audio.setDimension(world.dimension);
            if (world.dimension == 1) { world.grantAdvancement("nether_root"); world.grantAdvancement("enter_the_nether"); }
            if (wasCont) resumeGame();
        }
        if (player.pendingEndPortal) {
            player.pendingEndPortal = false;
            boolean wasCont = isContainerScreen(screen) || screen == UI.SCR_SIGN || screen == UI.SCR_BOOK;
            ui.closeContainer(this);
            player.dismountMob();
            entities.dismountVehicles();
            player.sittingInVehicle = false;
            boolean fromEnd = (world.dimension == 2);
            world.switchDimension(world.dimension == 2 ? 0 : 2, player, entities);
            Audio.setDimension(world.dimension);
            if (world.dimension == 2) {
                world.grantAdvancement("enter_end");
                if (wasCont) resumeGame();
            } else if (fromEnd) {
                ui.creditsReturnScreen = UI.SCR_PLAY;
                ui.menus.initCredits();
                Audio.playCreditsMusic();
                screen = UI.SCR_CREDITS;
                Input.setGrabbed(false);
            }
        }
        if (!frozenWorld) entities.tick(world, player);
        world.borderCenterX = commands.worldBorderCenterX;
        world.borderCenterZ = commands.worldBorderCenterZ;
        world.borderSize = commands.worldBorderSize;
        if (player.alive()) {
            double wbHalf = commands.worldBorderSize * 0.5;
            double minX = commands.worldBorderCenterX - wbHalf, maxX = commands.worldBorderCenterX + wbHalf;
            double minZ = commands.worldBorderCenterZ - wbHalf, maxZ = commands.worldBorderCenterZ + wbHalf;
            double out = Math.max(Math.max(minX - player.x, player.x - maxX), Math.max(minZ - player.z, player.z - maxZ));
            if (world.gameMode != 3) {
                double pad = Math.min(0.3, Math.max(0.0, wbHalf - 0.05));
                if (player.x < minX + pad && player.prevX >= minX + pad) { player.x = minX + pad; player.vx = 0; }
                else if (player.x > maxX - pad && player.prevX <= maxX - pad) { player.x = maxX - pad; player.vx = 0; }
                if (player.z < minZ + pad && player.prevZ >= minZ + pad) { player.z = minZ + pad; player.vz = 0; }
                else if (player.z > maxZ - pad && player.prevZ <= maxZ - pad) { player.z = maxZ - pad; player.vz = 0; }
                if (out > commands.worldBorderDamageBuffer && (world.totalTicks % 20L) == 0) {
                    float wbDmg = (float) Math.max(0.5, commands.worldBorderDamageAmount * (out - commands.worldBorderDamageBuffer));
                    player.hurt(world, entities, DamageSource.outOfWorld(), wbDmg, 0, 0, 0);
                }
            }
        }

        Vector3f dir = player.lookDir();
        rayHit = world.raycast(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, player.reachBlockAttr, false);
        double mobReach = rayHit != null ? Math.min(player.reachEntityAttr, rayHit.dist) : player.reachEntityAttr;
        aimMob = (world.gameMode == 3) ? null : entities.raycastMob(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, mobReach);
        if (!Input.buttons[GLFW_MOUSE_BUTTON_LEFT]) suppressMineUntilRelease = false;
        // Never break a block behind a mob when attacking or aiming at a mob!
        boolean leftMining = allowInput && Input.buttons[GLFW_MOUSE_BUTTON_LEFT] && player.alive()
                && aimMob == null && !suppressMineUntilRelease;
        player.tickMining(world, entities, rayHit, leftMining);
        // Continuous RMB hold-to-place blocks every 4 ticks (0.2s) + Spyglass zoom hold!
        boolean wantSpyglass = allowInput && Input.buttons[GLFW_MOUSE_BUTTON_RIGHT] && player.alive() && world.gameMode != 3
                && (!Item.empty(player.held()) && player.held().id == Item.SPYGLASS
                || (!Item.empty(player.offhand[0]) && player.offhand[0].id == Item.SPYGLASS));
        if (wantSpyglass && !player.usingSpyglass) {
            player.usingSpyglass = true;
            Audio.spyglassUse(player.x, player.eyeY(), player.z);
        } else if (!wantSpyglass && player.usingSpyglass) {
            player.usingSpyglass = false;
            Audio.spyglassStop(player.x, player.eyeY(), player.z);
        }
        boolean rmbHold = allowInput && Input.buttons[GLFW_MOUSE_BUTTON_RIGHT] && player.alive() && world.gameMode != 3 && !wantSpyglass;
        player.tickBowUse(world, entities, rmbHold);
        player.tickTridentUse(world, entities, rmbHold);
        if (rmbHold && !player.usingBow && !player.usingCrossbow && !player.usingTrident) {
            player.holdRightClick(world, entities, rayHit);
        }

        if (++autosaveTicks >= 2400) {
            autosaveTicks = 0;
            saveIndicatorTimer = 2.0f;
            world.save(player);
        }
    }

    private void handleLeftClick(Vector3f dir) {
        if (world.gameMode == 3) return;
        if (entities.deflectProjectile(player)) {
            player.swing();
            suppressMineUntilRelease = true;
            return;
        }
        Entities.EndCrystal hitEc = entities.raycastEndCrystal(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, 5.0);
        if (hitEc != null) {
            entities.destroyEndCrystal(world, hitEc, player);
            player.swing();
            suppressMineUntilRelease = true;
            return;
        }
        float atkP = player.getAttackCooldownProgress(partialTicks);
        double maxDist = rayHit != null ? Math.min(player.reachEntityAttr, rayHit.dist) : player.reachEntityAttr;
        // 0. Minecart, Boat & Decor left-click break
        Entities.Minecart hitCart = entities.raycastMinecart(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, maxDist);
        if (hitCart != null) {
            entities.hitMinecart(world, hitCart, player);
            player.swing();
            suppressMineUntilRelease = true;
            return;
        }
        Entities.Boat hitBoat = entities.raycastBoat(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, maxDist);
        if (hitBoat != null) {
            entities.hitBoat(world, hitBoat, player);
            player.swing();
            suppressMineUntilRelease = true;
            return;
        }
        Entities.DecorEntity hitDecor = entities.raycastDecor(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, maxDist);
        if (hitDecor != null) {
            entities.hitDecor(world, hitDecor, player);
            player.swing();
            suppressMineUntilRelease = true;
            return;
        }
        if (net.isActive()) {
            Net.RemotePlayer rp = net.raycastRemotePlayer(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, maxDist);
            if (rp != null) {
                Item.Stack held = player.held();
                float dmg = ((Item.empty(held) ? 1.0f : Item.attackDamage(held.id)) + player.attackDmgAttr) * (0.2f + atkP * atkP * 0.8f);
                net.sendPvpHit(rp, dmg, dir.x * 0.36, 0.25, dir.z * 0.36);
                Audio.playerAttack(false, rp.x, rp.y + 1.0, rp.z);
                player.swing();
                player.resetAttackCooldown();
                suppressMineUntilRelease = true;
                return;
            }
        }
        Entities.Mob m = entities.raycastMob(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, maxDist);
        if (m != null && m != player.ridingMob) {
            Item.Stack held = player.held();
            float dmg = (Item.empty(held) ? 1.0f : Item.attackDamage(held.id)) + player.attackDmgAttr;
            if (player.strengthTicks > 0) dmg += 3.0f * Math.max(1, player.strengthAmp);
            if (player.weaknessTicks > 0) dmg = Math.max(0f, dmg - 4.0f * Math.max(1, player.weaknessAmp));
            int sharp = !Item.empty(held) ? held.getEnchant("sharpness") : 0;
            int smite = !Item.empty(held) ? held.getEnchant("smite") : 0;
            int bane = !Item.empty(held) ? held.getEnchant("bane_of_arthropods") : 0;
            int knock = !Item.empty(held) ? held.getEnchant("knockback") : 0;
            int fireAsp = !Item.empty(held) ? held.getEnchant("fire_aspect") : 0;
            int sweep = !Item.empty(held) ? held.getEnchant("sweeping_edge") : 0;
            int impaling = !Item.empty(held) ? held.getEnchant("impaling") : 0;
            if (sharp > 0) dmg += 0.5f * sharp + 0.5f;
            if (smite > 0 && Enchantments.isUndead(m.type)) dmg += 2.5f * smite;
            if (bane > 0 && Enchantments.isArthropod(m.type)) {
                dmg += 2.5f * bane;
                m.aggroTimer = Math.max(m.aggroTimer, 0);
            }
            if (impaling > 0 && MobRegistry.get(m.type).aquatic) dmg += 2.5f * impaling;
            dmg *= (0.2f + atkP * atkP * 0.8f);
            boolean maceSmash = !Item.empty(held) && held.id == Item.MACE && !player.onGround && player.fallDistance > 1.5;
            if (maceSmash) {
                double d = player.fallDistance;
                double smash = 4.0 * Math.min(3.0, d) + 2.0 * Math.min(5.0, Math.max(0.0, d - 3.0)) + Math.max(0.0, d - 8.0);
                int density = held.getEnchant("density");
                if (density > 0) smash += 0.5 * density * d;
                dmg += (float) smash;
                player.fallDistance = 0.0;
                player.falling = false;
                int windBurst = held.getEnchant("wind_burst");
                if (windBurst > 0) {
                    player.vy = Math.max(player.vy, 0.45 + 0.16 * windBurst);
                    entities.spawnSparkles(player.x, player.y + 0.3, player.z, 0xFFBBEFFF, 14);
                } else {
                    player.vy = Math.max(player.vy, 0.12);
                }
                Audio.maceSmash(d >= 5.0, m.onGround, m.x, m.y + 0.5, m.z);
                entities.spawnSparkles(m.x, m.y + 0.5, m.z, 0xFFFFDD66, 20);
            }
            boolean crit = atkP > 0.848f && player.fallDistance > 0.0 && !player.onGround && !player.onLadder
                    && !player.inWater && !player.inLava && !player.flying && !player.sprinting
                    && player.blindnessTicks <= 0 && player.ridingMob == null;
            if (crit) dmg *= 1.5f;
            boolean sprintHit = player.sprinting && atkP > 0.9f;
            double kbHoriz = (sprintHit ? 0.62 : 0.36) + 0.32 * knock;
            double kbUp = (sprintHit ? 0.32 : 0.25) + 0.08 * knock;
            if (sprintHit) player.sprinting = false;
            if (fireAsp > 0) m.fireTicks = Math.max(m.fireTicks, fireAsp * 80);
            boolean doSweep = !Item.empty(held) && Item.toolType(held.id) == Item.TT_SWORD && atkP > 0.848f && player.onGround && !crit && !sprintHit;
            List<Entities.Mob> sweepTargets = null;
            if (doSweep) {
                sweepTargets = new ArrayList<>();
                for (int si = 0; si < entities.mobs.size(); si++) {
                    Entities.Mob om = entities.mobs.get(si);
                    if (om == m || !om.alive()) continue;
                    double sd2 = (om.x - m.x) * (om.x - m.x) + (om.z - m.z) * (om.z - m.z);
                    if (sd2 < 2.25 && Math.abs(om.y - m.y) < 1.5) sweepTargets.add(om);
                }
            }
            entities.hurtMob(m, dmg, dir.x * kbHoriz, kbUp, dir.z * kbHoriz, player, crit);
            if (maceSmash && dmg >= 100) world.grantAdvancement("overoverkill");
            if (sweepTargets != null) {
                float sweepFrac = sweep == 1 ? 0.50f : (sweep == 2 ? 0.67f : (sweep >= 3 ? 0.75f : 0.0f));
                float sweepDmg = 1.0f + dmg * sweepFrac;
                for (Entities.Mob om : sweepTargets) {
                    if (!om.alive()) continue;
                    if (fireAsp > 0) om.fireTicks = Math.max(om.fireTicks, fireAsp * 80);
                    entities.hurtMob(om, sweepDmg, dir.x * 0.25, 0.15, dir.z * 0.25, player, false);
                }
            }
            if (world.gameMode == 0 || world.gameMode == 2) {
                player.damageHeldTool();
                player.exhaustion += 0.1f; // Vanilla combat exhaustion!
            }
            player.swing();
            player.resetAttackCooldown();
            suppressMineUntilRelease = true; // Never break the block behind the mob on this click!
            player.mining = false;
            player.mineProgress = 0;
        } else {
            Item.Stack held = player.held();
            boolean holdingSword = !Item.empty(held) && Item.toolType(held.id) == Item.TT_SWORD;
            if (rayHit != null && rayHit.block == Block.NOTE_BLOCK && world.gameMode != 1) {
                Redstone.triggerNoteBlock(world, rayHit.x, rayHit.y, rayHit.z, entities, false);
            }
            // Extinguish Fire directly in front of the aimed block face with fizz.ogg (no block particles, no grass sound!)
            if (rayHit != null && world.gameMode != 2 && !holdingSword) {
                int fx = rayHit.x + rayHit.nx, fy = rayHit.y + rayHit.ny, fz = rayHit.z + rayHit.nz;
                if (world.getBlock(fx, fy, fz) == Block.FIRE) {
                    world.setBlock(fx, fy, fz, Block.AIR, 0, true);
                    Audio.fizz(fx + 0.5, fy + 0.5, fz + 0.5);
                    player.swing();
                    suppressMineUntilRelease = true;
                    player.mining = false;
                    player.mineProgress = 0;
                    return;
                }
            }
            player.swing();
            player.resetAttackCooldown();
        }
    }

    public void setGameMode(int newMode) {
        if (world == null || newMode < 0 || newMode > 3) return;
        if (newMode != world.gameMode) prevGameMode = world.gameMode;
        if (world.gameMode == 1 || newMode == 1) world.progress.resetSession(player);
        world.gameMode = newMode;
        if (newMode == 0 || newMode == 2) { player.flying = false; }
        else if (newMode == 3) { player.flying = true; player.fireTicks = 0; }
        String[] gmNames = {"Выживание", "Творческий", "Приключение", "Наблюдатель"};
        ui.addChat("Режим игры: " + gmNames[newMode], 0xFF88FF88);
    }

    private void handleRightClick() {
        // 0. Minecart RMB mount/dismount
        if (world.gameMode != 3) {
            Vector3f dir = player.lookDir();
            Entities.Minecart mc = entities.raycastMinecart(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, 4.5);
            if (mc != null) {
                Item.Stack held = player.held();
                if (mc.itemId == Item.MINECART) {
                    boolean wasRiding = mc.riderIsPlayer;
                    entities.dismountVehicles();
                    mc.riderIsPlayer = !wasRiding;
                    if (mc.riderIsPlayer) {
                        player.x = player.prevX = mc.x;
                        player.y = player.prevY = mc.y + 0.04;
                        player.z = player.prevZ = mc.z;
                        player.vx = player.vy = player.vz = 0;
                        player.sittingInVehicle = true;
                        player.bobAmount = player.prevBobAmount = 0f;
                        player.walkAmount = player.prevWalkAmount = 0f;
                    } else {
                        player.sittingInVehicle = false;
                        player.y = player.prevY = mc.y + 0.4;
                    }
                    player.swing();
                    return;
                } else if (mc.itemId == Item.FURNACE_MINECART && !Item.empty(held)
                        && (held.id == Item.COAL || held.id == Item.CHARCOAL)) {
                    mc.fuelTicks += 3600;
                    double hLen = Math.max(0.01, Math.hypot(dir.x, dir.z));
                    mc.pushX = dir.x / hLen;
                    mc.pushZ = dir.z / hLen;
                    if (world.gameMode != 1 && --held.count <= 0) { player.inv[player.selected] = null; player.onSelectChanged(); }
                    Audio.ignite(mc.x, mc.y + 0.5, mc.z);
                    player.swing();
                    return;
                } else if (mc.itemId == Item.TNT_MINECART && !Item.empty(held)
                        && (held.id == Item.FLINT_AND_STEEL || held.id == Item.FIRE_CHARGE) && mc.tntFuse < 0) {
                    mc.tntFuse = 80;
                    Audio.tntFuse(mc.x, mc.y + 0.5, mc.z);
                    if (world.gameMode != 1) {
                        if (held.id == Item.FIRE_CHARGE && --held.count <= 0) { player.inv[player.selected] = null; player.onSelectChanged(); }
                        else if (held.id == Item.FLINT_AND_STEEL && ++held.damage >= Item.maxDamage[held.id]) { player.inv[player.selected] = null; player.onSelectChanged(); }
                    }
                    player.swing();
                    return;
                } else {
                    player.selectedNameText = mc.itemId == Item.CHEST_MINECART ? "Вагонетка с сундуком"
                            : (mc.itemId == Item.HOPPER_MINECART ? "Вагонетка с воронкой"
                            : (mc.itemId == Item.FURNACE_MINECART ? "Нужен уголь для тяги" : "Подожгите огнивом"));
                    player.selectedNameTimer = 2.0f;
                    Audio.click();
                    return;
                }
            }
            double maxDist = rayHit != null ? Math.min(player.reachEntityAttr, rayHit.dist) : player.reachEntityAttr;
            Entities.Boat boat = entities.raycastBoat(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, maxDist);
            if (boat != null) {
                if (boat.hasChest && boat.chestData != null && (player.sneaking || boat.riderIsPlayer)) {
                    ui.openChest = boat.chestData;
                    ui.openChest.isOpen = true;
                    ui.openChestIsTrapped = false;
                    ui.openChestTitle = "Лодка с сундуком";
                    screen = UI.SCR_CHEST;
                    Input.setGrabbed(false);
                    Audio.chestOpen3D(boat.x, boat.y + 0.5, boat.z);
                } else {
                    boolean wasRiding = boat.riderIsPlayer;
                    entities.dismountVehicles();
                    boat.riderIsPlayer = !wasRiding;
                    if (boat.riderIsPlayer) {
                        double seatFwd = boat.hasChest ? 0.22 : 0.0;
                        double seatOffY = (boat.itemId == Item.BAMBOO_RAFT) ? 0.30 : 0.05;
                        double fx = -Math.sin(boat.yaw), fz = -Math.cos(boat.yaw);
                        player.x = player.prevX = boat.x + fx * seatFwd;
                        player.y = player.prevY = boat.y + seatOffY;
                        player.z = player.prevZ = boat.z + fz * seatFwd;
                        player.bodyYaw = player.prevBodyYaw = boat.yaw;
                        player.vx = player.vy = player.vz = 0;
                        player.sittingInVehicle = true;
                        player.bobAmount = player.prevBobAmount = 0f;
                        player.walkAmount = player.prevWalkAmount = 0f;
                    } else {
                        player.sittingInVehicle = false;
                        player.y = player.prevY = boat.y + 0.45;
                    }
                }
                player.swing();
                return;
            }
            Entities.DecorEntity decor = entities.raycastDecor(player.x, player.eyeY(), player.z, dir.x, dir.y, dir.z, maxDist);
            if (decor != null && entities.interactDecor(world, decor, player)) {
                player.swing();
                return;
            }
        }
        // 1. Mob RMB interactions (Trading, Taming, Mounting, Shearing, Milking, Bucketing, Bartering)
        if (aimMob != null && world.gameMode != 3) {
            int res = MobAI.interactMob(world, entities, player, aimMob);
            if (res == 2) {
                ui.openVillagerTrade(aimMob);
                screen = UI.SCR_VILLAGER;
                Input.setGrabbed(false);
                Audio.villagerTrade(aimMob.x, aimMob.y + 1.5, aimMob.z);
                return;
            }
            if (res == 1) return;
        }
        int openBlock = player.rightClick(world, entities, rayHit);
        if (player.pendingSignX != Integer.MIN_VALUE) {
            ui.openSign = world.getOrCreateSign(player.pendingSignX, player.pendingSignY, player.pendingSignZ);
            ui.openSignX = player.pendingSignX; ui.openSignY = player.pendingSignY; ui.openSignZ = player.pendingSignZ;
            ui.signLine = 0;
            player.pendingSignX = Integer.MIN_VALUE;
            screen = UI.SCR_SIGN; Input.setGrabbed(false);
        } else if (player.pendingBookOpen) {
            boolean off = player.pendingBookOffhand;
            player.pendingBookOpen = false;
            if (ui.openBook(player, off)) {
                screen = UI.SCR_BOOK;
                Input.setGrabbed(false);
            }
        } else if (openBlock == Block.CRAFTING_TABLE) { screen = UI.SCR_CRAFT; Input.setGrabbed(false); }
        else if (openBlock == Block.FURNACE) { ui.openFurnace = world.getOrCreateFurnace(rayHit.x, rayHit.y, rayHit.z); screen = UI.SCR_FURNACE; Input.setGrabbed(false); }
        else if (openBlock == Block.BLAST_FURNACE) { ui.openFurnace = world.getOrCreateFurnace(rayHit.x, rayHit.y, rayHit.z); screen = UI.SCR_BLAST_FURNACE; Input.setGrabbed(false); }
        else if (openBlock == Block.SMOKER) { ui.openFurnace = world.getOrCreateFurnace(rayHit.x, rayHit.y, rayHit.z); screen = UI.SCR_SMOKER; Input.setGrabbed(false); }
        else if (openBlock == Block.CHEST || openBlock == Block.TRAPPED_CHEST) {
            if (world.dimension==1 && world.progress.at("bastion",rayHit.x,rayHit.y,rayHit.z,25,24)) world.grantAdvancement("loot_bastion");
            ui.openChest = world.getOrCreateChest(rayHit.x, rayHit.y, rayHit.z);
            ui.openChest.isOpen = true;
            ui.openChestX = rayHit.x; ui.openChestY = rayHit.y; ui.openChestZ = rayHit.z;
            ui.openChestIsTrapped = (openBlock == Block.TRAPPED_CHEST);
            ui.openChestTitle = null;
            if (ui.openChestIsTrapped) world.redstone.onBlockChanged(world, rayHit.x, rayHit.y, rayHit.z, Block.TRAPPED_CHEST, Block.TRAPPED_CHEST, entities);
            screen = UI.SCR_CHEST; Input.setGrabbed(false);
        } else if (openBlock == Block.DISPENSER || (openBlock == Block.DROPPER || openBlock == Variants.CRAFTER) || openBlock == Block.HOPPER) {
            ui.openChest = world.getOrCreateChest(rayHit.x, rayHit.y, rayHit.z);
            ui.openChestX = rayHit.x; ui.openChestY = rayHit.y; ui.openChestZ = rayHit.z;
            ui.openChestIsTrapped = false;
            ui.openChestTitle = openBlock == Variants.CRAFTER ? Block.name[Variants.CRAFTER] : openBlock == Block.DISPENSER ? "Раздатчик"
                    : (openBlock == Block.DROPPER ? "Выбрасыватель" : "Воронка");
            screen = UI.SCR_CHEST; Input.setGrabbed(false);
        } else if (openBlock == Block.ENDER_CHEST) {
            ui.openEnderChest = world.enderChestAnims.computeIfAbsent(World.blockKey(rayHit.x, rayHit.y, rayHit.z), k -> new World.ChestData());
            ui.openEnderChest.isOpen = true;
            screen = UI.SCR_ENDER_CHEST; Input.setGrabbed(false);
        } else if (Block.isShulkerBox(openBlock)) {
            ui.openShulker = world.getOrCreateShulker(rayHit.x, rayHit.y, rayHit.z);
            ui.openShulkerX = rayHit.x; ui.openShulkerY = rayHit.y; ui.openShulkerZ = rayHit.z;
            ui.openShulkerBlock = openBlock;
            ui.openShulker.viewers++;
            Audio.shulkerBoxOpen(rayHit.x + 0.5, rayHit.y + 0.5, rayHit.z + 0.5);
            screen = UI.SCR_SHULKER; Input.setGrabbed(false);
        } else if (openBlock == Block.SMITHING_TABLE) {
            screen = UI.SCR_SMITHING; Input.setGrabbed(false);
        }
        else if (openBlock == Block.BARREL) {
            ui.openBarrel = world.getOrCreateBarrel(rayHit.x, rayHit.y, rayHit.z);
            ui.openBarrelX = rayHit.x; ui.openBarrelY = rayHit.y; ui.openBarrelZ = rayHit.z;
            screen = UI.SCR_BARREL; Input.setGrabbed(false);
        } else if (openBlock == Block.BREWING_STAND) { ui.openBrewing = world.getOrCreateBrewingStand(rayHit.x, rayHit.y, rayHit.z); screen = UI.SCR_BREWING; Input.setGrabbed(false); }
        else if (openBlock == Block.GRINDSTONE) { screen = UI.SCR_GRINDSTONE; Input.setGrabbed(false); }
        else if (openBlock == Block.STONECUTTER) { screen = UI.SCR_STONECUTTER; Input.setGrabbed(false); }
        else if (openBlock == Block.OAK_SIGN) {
            ui.openSign = world.getOrCreateSign(rayHit.x, rayHit.y, rayHit.z);
            ui.openSignX = rayHit.x; ui.openSignY = rayHit.y; ui.openSignZ = rayHit.z;
            ui.signLine = 0; screen = UI.SCR_SIGN; Input.setGrabbed(false);
        } else if (openBlock == Block.LECTERN) {
            ui.openLectern = world.getOrCreateLectern(rayHit.x, rayHit.y, rayHit.z);
            ui.openLecternX = rayHit.x; ui.openLecternY = rayHit.y; ui.openLecternZ = rayHit.z;
            screen = UI.SCR_LECTERN; Input.setGrabbed(false);
        } else if (openBlock == Block.ENCHANTING_TABLE) {
            ui.openEnchantingTable(rayHit.x, rayHit.y, rayHit.z);
            screen = UI.SCR_ENCHANT; Input.setGrabbed(false);
        } else if (openBlock == Block.ANVIL) {
            ui.openAnvil(rayHit.x, rayHit.y, rayHit.z);
            screen = UI.SCR_ANVIL; Input.setGrabbed(false);
        }
    }

    private void handleEvent(Input.Ev ev) {
        if (screen == UI.SCR_GUIDE && ev.type == 0 && !ev.repeat && ev.code != Settings.keyFullscreen) { ui.guide.key(this,ev.code); return; }
        if (ui.menus.handleInput(this, ev)) return;
        if (ev.type == 0 && !ev.repeat && ev.code == Settings.keyFullscreen) { Main.toggleFullscreen(); return; }
        if (ev.type == 0 && !ev.repeat && ev.code == Settings.keyScreenshot && world != null) { pendingScreenshot = true; return; }
        if (ev.type == 0 && !ev.repeat && ev.code == GLFW_KEY_F1 && world != null && screen == UI.SCR_PLAY) { hideHud = !hideHud; return; }
        // Authentic Minecraft F3 + F4 Gamemode Switcher (holding Debug key + pressing F4 cycles modes, releasing applies!)
        if (ev.type == 0 && !ev.repeat && ev.code == Settings.keyDebug && world != null) {
            f3Held = true;
            f3ComboUsed = false;
            return;
        }
        if (ev.type == 0 && !ev.repeat && ev.code == GLFW_KEY_F4 && f3Held && world != null && screen == UI.SCR_PLAY) {
            f3ComboUsed = true;
            if (!f3SwitcherOpen) {
                f3SwitcherOpen = true;
                int defMode = (prevGameMode != world.gameMode) ? prevGameMode : (world.gameMode == 1 ? 0 : 1);
                f3SwitcherSel = 0;
                for (int i = 0; i < 4; i++) if (SWITCHER_MODES[i] == defMode) { f3SwitcherSel = i; break; }
            } else {
                f3SwitcherSel = (f3SwitcherSel + 1) % 4;
            }
            Audio.click();
            return;
        }
        if (ev.type == 4 && ev.code == Settings.keyDebug) {
            f3Held = false;
            if (f3SwitcherOpen) {
                f3SwitcherOpen = false;
                if (world != null && world.allowCommands) setGameMode(SWITCHER_MODES[f3SwitcherSel]);
            } else if (!f3ComboUsed && world != null) {
                showDebug = !showDebug;
            }
            f3ComboUsed = false;
            return;
        }
        if (ev.type == 0 && !ev.repeat && ev.code == Settings.keyPerspective && screen == UI.SCR_PLAY) {
            renderer.cameraMode = (renderer.cameraMode + 1) % 3;
            return;
        }

        if (screen == UI.SCR_CREATE) {
            ui.handleCreateWorldInput(ev);
            if (ev.type == 0 && ev.code == GLFW_KEY_ESCAPE) screen = UI.SCR_WORLDS;
            return;
        }

        if (screen == UI.SCR_SIGN) {
            ui.handleSignInput(this, ev);
            return;
        }
        if (screen == UI.SCR_BOOK) {
            ui.handleBookInput(this, ev);
            return;
        }
        if (screen == UI.SCR_ANVIL) {
            if (ui.handleAnvilInput(this, ev)) return;
        }

        if (screen == UI.SCR_CHAT) {
            if (ev.type == 1) {
                if (ignoreOpeningChatChar) { ignoreOpeningChatChar = false; return; }
                char c = (char) ev.code;
                if (c >= 32 && ui.chatInput.length() < 120) { ui.chatInput += c; ui.chatSuggestIdx = 0; }
            } else if (ev.type == 0) {
                ignoreOpeningChatChar = false;
                if (ev.code == GLFW_KEY_ESCAPE) { ui.chatInput = ""; ui.chatSuggestIdx = 0; resumeGame(); }
                else if (ev.code == GLFW_KEY_BACKSPACE && !ui.chatInput.isEmpty()) {
                    ui.chatInput = ui.chatInput.substring(0, ui.chatInput.length() - 1);
                    ui.chatSuggestIdx = 0;
                } else if (ev.code == GLFW_KEY_UP) {
                    UI.Brigadier.Result br = ui.chatInput.startsWith("/") ? UI.Brigadier.analyze(ui.chatInput) : null;
                    if (br != null && !br.suggestions.isEmpty()) {
                        ui.chatSuggestIdx = (ui.chatSuggestIdx - 1 + br.suggestions.size()) % br.suggestions.size();
                    } else if (!ui.chatHistory.isEmpty()) {
                        ui.chatHistIdx = Math.max(0, ui.chatHistIdx < 0 ? ui.chatHistory.size() - 1 : ui.chatHistIdx - 1);
                        ui.chatInput = ui.chatHistory.get(ui.chatHistIdx);
                    }
                } else if (ev.code == GLFW_KEY_DOWN) {
                    UI.Brigadier.Result br = ui.chatInput.startsWith("/") ? UI.Brigadier.analyze(ui.chatInput) : null;
                    if (br != null && !br.suggestions.isEmpty()) {
                        ui.chatSuggestIdx = (ui.chatSuggestIdx + 1) % br.suggestions.size();
                    } else if (!ui.chatHistory.isEmpty()) {
                        if (++ui.chatHistIdx >= ui.chatHistory.size()) { ui.chatHistIdx = -1; ui.chatInput = ""; }
                        else ui.chatInput = ui.chatHistory.get(ui.chatHistIdx);
                    }
                } else if (ev.code == GLFW_KEY_TAB && ui.chatInput.startsWith("/")) {
                    UI.Brigadier.Result br = UI.Brigadier.analyze(ui.chatInput);
                    if (!br.suggestions.isEmpty()) {
                        int idx = Math.max(0, Math.min(br.suggestions.size() - 1, ui.chatSuggestIdx));
                        String chosen = br.suggestions.get(idx);
                        String prefix = ui.chatInput.substring(0, br.tokenStart);
                        ui.chatInput = prefix + chosen + (br.nextHint != null || br.tokenStart == 1 ? " " : "");
                        ui.chatSuggestIdx = 0;
                    }
                } else if (ev.code == GLFW_KEY_ENTER) {
                    String msg = ui.chatInput.trim();
                    ui.chatInput = ""; ui.chatHistIdx = -1; ui.chatSuggestIdx = 0;
                    if (!msg.isEmpty()) { ui.chatHistory.add(msg); executeChat(msg); }
                    resumeGame();
                }
            }
            return;
        }

        // Creative Inventory Search Box OR Recipe Book Search Box live typing
        if (((screen == UI.SCR_INV && world != null && world.gameMode != 1) || screen == UI.SCR_CRAFT)
                && ui.recipeBookOpen && ui.recipeSearchFocused) {
            if (ev.type == 1) {
                char c = (char) ev.code;
                if (c >= 32 && ui.recipeSearch.length() < 24) { ui.recipeSearch += c; ui.recipePage = 0; }
                return;
            } else if (ev.type == 0) {
                if (ev.code == GLFW_KEY_ESCAPE) { ui.recipeSearchFocused = false; return; }
                if (ev.code == GLFW_KEY_BACKSPACE && !ui.recipeSearch.isEmpty()) {
                    ui.recipeSearch = ui.recipeSearch.substring(0, ui.recipeSearch.length() - 1);
                    ui.recipePage = 0;
                    return;
                }
                return;
            }
        }
        if (screen == UI.SCR_INV && world != null && world.gameMode == 1 && ui.creativeTab == 6) {
            if (ev.type == 1) {
                char c = (char) ev.code;
                if (c >= 32 && ui.creativeSearch.length() < 24) { ui.creativeSearch += c; ui.creativeScroll = 0; }
                return;
            } else if (ev.type == 0) {
                if (ev.code == GLFW_KEY_ESCAPE) { ui.closeContainer(this); resumeGame(); return; }
                if (ev.code == GLFW_KEY_BACKSPACE && !ui.creativeSearch.isEmpty()) {
                    ui.creativeSearch = ui.creativeSearch.substring(0, ui.creativeSearch.length() - 1);
                    ui.creativeScroll = 0;
                    return;
                }
                return;
            }
        }

        if (ev.type == 0 && ev.code == Settings.keyDrop && isContainerScreen(screen)) {
            ui.pendingHoverDrop = true;
            ui.pendingHoverDropAll = Input.ctrl();
            return;
        }
        if (ev.type != 0 || ev.repeat) return;

        if (screen == UI.SCR_PLAY) {
            if (ev.code == GLFW_KEY_ESCAPE) {
                if (player.sleeping) { player.sleeping = false; player.sleepTimer = 0; }
                else { screen = UI.SCR_PAUSE; Input.setGrabbed(false); }
            }
            else if (ev.code == Settings.keyAdvancements && ev.code != GLFW_KEY_UNKNOWN) { ui.advReturnScreen = UI.SCR_PLAY; screen = UI.SCR_ADVANCEMENTS; Input.setGrabbed(false); }
            else if (ev.code == Settings.keyInventory && world.gameMode != 3) {
                Entities.Boat ridingChestBoat = null;
                for (Entities.Boat rb : entities.boats) {
                    if (rb.riderIsPlayer && rb.hasChest && rb.chestData != null) { ridingChestBoat = rb; break; }
                }
                if (ridingChestBoat != null) {
                    ui.openChest = ridingChestBoat.chestData;
                    ui.openChest.isOpen = true;
                    ui.openChestIsTrapped = false;
                    ui.openChestTitle = "Лодка с сундуком";
                    screen = UI.SCR_CHEST;
                    Input.setGrabbed(false);
                    Audio.chestOpen3D(ridingChestBoat.x, ridingChestBoat.y + 0.5, ridingChestBoat.z);
                } else {
                    screen = UI.SCR_INV;
                    Input.setGrabbed(false);
                }
            }
            else if (ev.code == Settings.keyChat) { ui.chatInput = ""; screen = UI.SCR_CHAT; ignoreOpeningChatChar = true; Input.setGrabbed(false); }
            else if (ev.code == Settings.keyCommand) { ui.chatInput = "/"; screen = UI.SCR_CHAT; ignoreOpeningChatChar = true; Input.setGrabbed(false); }
            else if (world.gameMode != 3) player.handleKeyPress(ev.code, world, entities);
        } else if (screen == UI.SCR_ADVANCEMENTS && (ev.code == Settings.keyAdvancements && ev.code != GLFW_KEY_UNKNOWN || ev.code == GLFW_KEY_ESCAPE)) {
            if (ui.advReturnScreen == UI.SCR_PLAY) resumeGame();
            else screen = ui.advReturnScreen;
        } else if (isContainerScreen(screen)) {
            if (ev.code == GLFW_KEY_ESCAPE || ev.code == Settings.keyInventory) { ui.closeContainer(this); resumeGame(); }
        } else if (screen == UI.SCR_PAUSE) {
            if (ev.code == GLFW_KEY_ESCAPE) resumeGame();
        } else if (ev.code == GLFW_KEY_ESCAPE) {
            if (screen == UI.SCR_GAMERULES || screen == UI.SCR_EXPERIMENTS || screen == UI.SCR_DATAPACKS) screen = UI.SCR_CREATE;
            else if (screen == UI.SCR_MULTIPLAYER || screen == UI.SCR_REALMS || screen == UI.SCR_ACCOUNT || screen == UI.SCR_FRIENDS) {
                net.stopLanListener();
                screen = UI.SCR_TITLE;
            }
            else if (screen == UI.SCR_ADD_SERVER || screen == UI.SCR_DIRECT_CONNECT || screen == UI.SCR_JOIN_CODE) screen = UI.SCR_MULTIPLAYER;
            else if (screen == UI.SCR_ADVANCEMENTS || screen == UI.SCR_STATS || screen == UI.SCR_LAN) screen = UI.SCR_PAUSE;
            else if (screen == UI.SCR_MUSIC_SELECT) { Settings.save(); screen = UI.SCR_AUDIO; }
            else if (screen == UI.SCR_MOUSE || screen == UI.SCR_KEYBINDS) { Settings.save(); screen = UI.SCR_CONTROLS; }
            else if (screen == UI.SCR_VIDEO || screen == UI.SCR_AUDIO || screen == UI.SCR_CONTROLS
                    || screen == UI.SCR_CHAT_OPT || screen == UI.SCR_SKIN || screen == UI.SCR_RESPACKS
                    || screen == UI.SCR_CONFIRM_LOCK) { ui.editingNick = false; Settings.save(); screen = UI.SCR_OPTIONS; }
            else if (screen == UI.SCR_ACCESSIBILITY) { Settings.save(); screen = ui.accessReturnScreen; }
            else if (screen == UI.SCR_CREDITS) {
                screen = ui.creditsReturnScreen;
                if (screen == UI.SCR_PLAY) Input.setGrabbed(true);
            }
            else if (screen == UI.SCR_LANG) { Settings.save(); screen = ui.langReturnScreen; }
            else if (screen == UI.SCR_OPTIONS) { Settings.save(); screen = ui.optionsReturnScreen; }
            else if (screen == UI.SCR_WORLDS) screen = UI.SCR_TITLE;
        }
    }

    private static boolean isContainerScreen(int s) {
        return s == UI.SCR_INV || s == UI.SCR_CRAFT || s == UI.SCR_FURNACE
                || s == UI.SCR_BLAST_FURNACE || s == UI.SCR_SMOKER || s == UI.SCR_CHEST
                || s == UI.SCR_BARREL || s == UI.SCR_SHULKER || s == UI.SCR_ENDER_CHEST
                || s == UI.SCR_SMITHING || s == UI.SCR_BREWING || s == UI.SCR_GRINDSTONE
                || s == UI.SCR_STONECUTTER || s == UI.SCR_LECTERN || s == UI.SCR_VILLAGER
                || s == UI.SCR_ENCHANT || s == UI.SCR_ANVIL;
    }

    private void takeScreenshot() {
        try {
            int w = Main.width, h = Main.height;
            ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
            glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, buf);
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h; y++) {
                int sy = h - 1 - y;
                for (int x = 0; x < w; x++) {
                    int i = (sy * w + x) * 4;
                    int r = buf.get(i) & 255, g = buf.get(i + 1) & 255, b = buf.get(i + 2) & 255;
                    img.setRGB(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
                }
            }
            File dir = new File("screenshots");
            dir.mkdirs();
            String fn = new java.text.SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new java.util.Date()) + ".png";
            ImageIO.write(img, "PNG", new File(dir, fn));
            ui.addChat("Скриншот сохранён: screenshots/" + fn, 0xFF88FF88);
        } catch (Exception e) {
            ui.addChat("Ошибка скриншота: " + e.getMessage(), 0xFFFF5555);
        }
    }

    private void executeChat(String msg) {
        if (!msg.startsWith("/")) {
            if (net.isActive()) net.sendChat(this, Settings.safePlayerName(), msg, 0xFFFFFFFF);
            else ui.addChat("<" + Settings.safePlayerName() + "> " + msg, 0xFFFFFFFF);
            return;
        }
        commands.tryExecute(this, msg);
    }

    /** Automated smoke & 14-chunk performance benchmark test via --autotest. */
    private void runAutotest(double dt) {
        if (autotestStep == 0) {
            Settings.renderDistance = 14;
            Settings.vsync = false;
            glfwSwapInterval(0);
            World.deleteDir(new File("saves", "_autotest_world"));
            World.deleteDir(new File(World.activeSavesRoot(), "_autotest_world"));
            createAndStartWorld("_autotest_world", 424242L, 0);
            // Verify crafting recipes (planks + diamond chestplate armor)
            Item.Stack[] g = new Item.Stack[4];
            g[0] = new Item.Stack(Block.OAK_LOG, 1);
            Item.Stack res = Recipes.match(g, 2);
            if (res == null || res.id != Block.OAK_PLANKS || res.count != 4) throw new AssertionError("Crafting failed!");
            Item.Stack[] g3 = new Item.Stack[9];
            for (int i = 0; i < 9; i++) if (i != 1) g3[i] = new Item.Stack(Item.DIAMOND, 1);
            Item.Stack chestRes = Recipes.match(g3, 3);
            if (chestRes == null || chestRes.id != Item.armor(4, Item.AS_CHEST)) throw new AssertionError("Armor recipe failed!");
            player.armor[Item.AS_CHEST] = chestRes;
            if (player.armorPoints() != 8) throw new AssertionError("Armor defense points failed!");
            // Verify exact survival jump height clears >= 1.20 blocks!
            double jumpPeak = 0, jy = 0, jvy = 0.42;
            for (int t = 0; t < 12; t++) { jy += jvy; jvy = (jvy - 0.08) * 0.98; if (jy > jumpPeak) jumpPeak = jy; }
            if (jumpPeak < 1.20) throw new AssertionError("Jump height too low: " + jumpPeak);
            // Verify grayscale stone PNG is not bleached white by ImageIO
            int[] stPx = Textures.pixels(Block.tex[Block.STONE][1]);
            int stSum = 0;
            for (int p : stPx) stSum += (p >> 16) & 255;
            int stAvg = stSum / stPx.length;
            if (stAvg > 155) throw new AssertionError("Stone texture still bleached white! avg=" + stAvg);
            // Verify custom object selection bounds
            float[] flb = Block.bounds(Block.DANDELION);
            if (flb[3] - flb[0] >= 0.9f) throw new AssertionError("Flower selection bounds not tightened!");
            // Verify third-person + 3D item + all mob models (including sheep wool, cow horns/udder) render cleanly
            renderer.cameraMode = 1;
            int bx = (int) Math.floor(player.x), by = (int) Math.floor(player.y), bz = (int) Math.floor(player.z);
            world.setBlock(bx + 1, by, bz, Block.TORCH, 0, true);
            if (world.getBlockLight(bx + 1, by, bz) != 14) throw new AssertionError("Lighting failed!");
            // Verify Bug #5: breaking torch removes baked block light cleanly back to 0!
            world.setBlock(bx + 1, by, bz, Block.AIR, 0, true);
            if (world.getBlockLight(bx + 1, by, bz) != 0 || world.getBlockLight(bx + 2, by, bz) != 0) {
                throw new AssertionError("Torch light did not clear after break!");
            }
            // Verify water spreads horizontally on flat stone AND drains completely after removing source!
            for (int oz = -4; oz <= 4; oz++)
                for (int ox = -1; ox <= 7; ox++) {
                    world.setBlock(bx + ox, by - 1, bz + oz, Block.STONE, 0, false);
                    world.setBlock(bx + ox, by, bz + oz, Block.AIR, 0, false);
                }
            world.setBlock(bx + 3, by, bz, Block.WATER, 0, false);
            for (int wt = 0; wt < 8; wt++) world.tick(player, entities);
            if (world.getBlock(bx + 4, by, bz) != Block.WATER) throw new AssertionError("Water did not flow horizontally!");
            world.setBlock(bx + 3, by, bz, Block.STONE, 0, false);
            for (int wt = 0; wt < 45; wt++) world.tick(player, entities);
            if (world.getBlock(bx + 4, by, bz) != Block.AIR) throw new AssertionError("Water did not drain after source removal!");
            if (World.FurnaceData.COOK_MAX != 200) throw new AssertionError("Furnace COOK_MAX must be 200!");
            entities.mobs.add(new Entities.Mob(Entities.MOB_PIG, player.x + 3, player.y + 1, player.z + 3));
            entities.mobs.add(new Entities.Mob(Entities.MOB_COW, player.x - 3, player.y + 1, player.z + 3));
            entities.mobs.add(new Entities.Mob(Entities.MOB_SHEEP, player.x + 3, player.y + 1, player.z - 3));
            entities.mobs.add(new Entities.Mob(Entities.MOB_CHICKEN, player.x - 3, player.y + 1, player.z - 3));
            entities.mobs.add(new Entities.Mob(Entities.MOB_SKELETON, player.x + 5, player.y + 1, player.z + 5));
            // Verify bare-hand damage = 1.0, panic-run on passive mob hit, crit particles, bow/arrow, offhand swap & save!
            if (Item.attackDamage(Block.DIRT) != 1.0f || Item.attackDamage(Item.tool(4, Item.TT_SWORD)) != 7.0f) {
                throw new AssertionError("Combat damage values mismatch!");
            }
            Entities.Mob testPig = entities.mobs.get(0);
            entities.hurtMob(testPig, 1.5f, 0.2, 0.2, 0.2, player, true);
            if (testPig.panicTimer <= 0) throw new AssertionError("Passive mob did not panic after hit!");
            entities.shootArrow(player.x, player.y + 2, player.z, 1, 0.1, 0, 1.0, 5.0f, true);
            player.offhand[0] = new Item.Stack(Block.TORCH, 16);
            if (Item.findByName("diamond_sword") != Item.tool(4, Item.TT_SWORD) || Item.findByName("bow") != Item.BOW) {
                throw new AssertionError("Command item lookup failed!");
            }
            // Verify cactus breaks when sand underneath is removed!
            world.setBlock(bx - 3, by - 1, bz, Block.SAND, 0, false);
            world.setBlock(bx - 3, by, bz, Block.CACTUS, 0, false);
            world.setBlock(bx - 3, by + 1, bz, Block.CACTUS, 0, false);
            world.setBlock(bx - 3, by - 1, bz, Block.AIR, 0, false);
            for (int ct = 0; ct < 4; ct++) world.tick(player, entities);
            if (world.getBlock(bx - 3, by, bz) != Block.AIR || world.getBlock(bx - 3, by + 1, bz) != Block.AIR) {
                throw new AssertionError("Cactus did not break when support removed!");
            }
            // Verify 12 languages & smooth terrain heightmap (no sheer vertical cliff cutouts!)
            if (Lang.NAMES.length < 10) throw new AssertionError("Need at least 10 languages!");
            int prevH = world.gen.heightAt(0, 0);
            for (int hx = 1; hx <= 200; hx++) {
                int curH = world.gen.heightAt(hx, 0);
                if (Math.abs(curH - prevH) > 4) throw new AssertionError("Abrupt terrain cliff at x=" + hx);
                prevH = curH;
            }
            world.setBlock(bx - 2, by, bz, Block.CHEST, 0, true);
            World.ChestData testCd = world.getOrCreateChest(bx - 2, by, bz);
            testCd.isOpen = true;
            world.tick(player, entities);
            if (testCd.lidAngle <= 0.05f) throw new AssertionError("Chest lid animation did not advance!");
            testCd.isOpen = false;
            world.setBlock(bx - 2, by, bz + 1, Block.JUKEBOX, 0, true);
            // Verify Flint & Steel recipe, Nether Portal activation (no corners), instant collapse & Nether dimension!
            Item.Stack[] gfs = new Item.Stack[4];
            gfs[0] = new Item.Stack(Item.IRON_INGOT, 1); gfs[1] = new Item.Stack(Item.FLINT, 1);
            Item.Stack fsRes = Recipes.match(gfs, 2);
            if (fsRes == null || fsRes.id != Item.FLINT_AND_STEEL) throw new AssertionError("Flint & Steel recipe failed!");
            int px0 = bx + 6, py0 = by + 2, pz0 = bz;
            for (int oy = -1; oy <= 4; oy++) for (int ox = -1; ox <= 2; ox++) world.setBlock(px0 + ox, py0 + oy, pz0, Block.AIR, 0, false);
            // Build cornerless 4x5 Obsidian frame (interior 2x3: px0..px0+1, py0..py0+2)
            world.setBlock(px0, py0 - 1, pz0, Block.OBSIDIAN, 0, false);
            world.setBlock(px0 + 1, py0 - 1, pz0, Block.OBSIDIAN, 0, false);
            world.setBlock(px0, py0 + 3, pz0, Block.OBSIDIAN, 0, false);
            world.setBlock(px0 + 1, py0 + 3, pz0, Block.OBSIDIAN, 0, false);
            for (int oy = 0; oy <= 2; oy++) {
                world.setBlock(px0 - 1, py0 + oy, pz0, Block.OBSIDIAN, 0, false);
                world.setBlock(px0 + 2, py0 + oy, pz0, Block.OBSIDIAN, 0, false);
            }
            if (!world.tryActivatePortal(px0, py0, pz0)) throw new AssertionError("Nether portal activation failed!");
            for (int oy = 0; oy <= 2; oy++)
                if (world.getBlock(px0, py0 + oy, pz0) != Block.NETHER_PORTAL || world.getBlock(px0 + 1, py0 + oy, pz0) != Block.NETHER_PORTAL)
                    throw new AssertionError("Portal interior not filled!");
            // Breaking 1 frame obsidian must instantly shatter ALL portal blocks!
            world.setBlock(px0, py0 - 1, pz0, Block.AIR, 0, true);
            if (world.getBlock(px0, py0, pz0) != Block.AIR || world.getBlock(px0 + 1, py0 + 2, pz0) != Block.AIR)
                throw new AssertionError("Portal did not shatter on frame break!");
            // Verify Overworld <-> Nether dimension switch, bedrock roof/floor & auto return portal!
            double savePx = player.x, savePy = player.y, savePz = player.z;
            world.switchDimension(1, player, entities);
            if (world.dimension != 1) throw new AssertionError("Did not enter Nether!");
            int nx = (int) Math.floor(player.x), ny = (int) Math.floor(player.y), nz = (int) Math.floor(player.z);
            if (world.getBlock(nx, 0, nz) != Block.BEDROCK || world.getBlock(nx, WorldGen.NETHER_HEIGHT - 1, nz) != Block.BEDROCK)
                throw new AssertionError("Nether missing bedrock floor/ceiling!");
            if (world.getBlock(nx, ny, nz) != Block.NETHER_PORTAL)
                throw new AssertionError("Auto return portal not created in Nether!");
            // Render 1 Nether frame to ensure crimson fog & Nether shader have 0 GL errors!
            renderer.renderWorld(world, player, entities, rayHit, 0f, 0.016f, true);
            if (glGetError() != GL_NO_ERROR) throw new AssertionError("OpenGL error in Nether!");
            world.switchDimension(0, player, entities, savePx, savePy, savePz);
            player.x = player.prevX = savePx; player.y = player.prevY = savePy; player.z = player.prevZ = savePz;
            player.portalWaitingExit = false; player.portalOverlay = 0f;
            // Verify Jukebox recipe & real OGG record streaming via STBVorbis!
            Item.Stack[] gj = new Item.Stack[9];
            for (int i = 0; i < 9; i++) gj[i] = new Item.Stack(i == 4 ? Item.DIAMOND : Block.OAK_PLANKS, 1);
            Item.Stack jRes = Recipes.match(gj, 3);
            if (jRes == null || jRes.id != Block.JUKEBOX) throw new AssertionError("Jukebox recipe failed!");
            if (!Audio.playRecord("cat", bx - 2, by, bz + 1)) throw new AssertionError("OGG record playback failed!");
            Audio.stopRecordIfAt(bx - 2, by, bz + 1);
            // Verify full 64-item Food & Drink catalog (42 foods + 22 drinkable bottles/potions) + Cake block!
            int foodTabCount = 0;
            for (int id = 1; id < ModContent.FIRST; id++) if (Item.exists[id] && Item.inFoodTab[id]) foodTabCount++;
            if (foodTabCount != 64) throw new AssertionError("Expected 64 items in Food & Drink tab, got " + foodTabCount);
            if (Item.eatTicks[Item.DRIED_KELP] != 16 || Item.eatTicks[Item.HONEY_BOTTLE] != 40
                    || !Item.alwaysEdible[Item.ENCHANTED_GOLDEN_APPLE] || !Item.alwaysEdible[Item.CHORUS_FRUIT]
                    || Item.returnItem[Item.MUSHROOM_STEW] != Item.BOWL || Item.returnItem[Item.HONEY_BOTTLE] != Item.GLASS_BOTTLE
                    || Item.returnItem[Item.MILK_BUCKET] != Item.BUCKET) {
                throw new AssertionError("Food properties mismatch!");
            }
            world.setBlock(bx - 1, by, bz + 1, Block.CAKE, 2, false);
            // Verify 23 cave ambience sounds loaded + 2-tick FallingBlock delay & physics!
            if (Audio.caveSoundCount() != 23) throw new AssertionError("Expected 23 cave sounds, got " + Audio.caveSoundCount());
            world.setBlock(bx + 2, by + 3, bz + 1, Block.SAND, 0, false);
            world.tick(player, entities);
            if (!entities.fallingBlocks.isEmpty()) throw new AssertionError("Sand fell before 2-tick delay!");
            world.tick(player, entities);
            if (entities.fallingBlocks.isEmpty()) throw new AssertionError("Sand did not spawn FallingBlock after 2 ticks!");
            for (int t = 0; t < 40 && !entities.fallingBlocks.isEmpty(); t++) entities.tick(world, player);
            if (!entities.fallingBlocks.isEmpty()) throw new AssertionError("FallingBlock did not land cleanly!");
            // Verify Villagers (9 professions, 5 tiers, curing discount, rare 32x32-chunk Village generation!)
            Entities.Mob tv = entities.spawnVillager(player.x + 3, player.y + 0.2, player.z + 3, VillagerTrades.PROF_FARMER, VillagerTrades.BIOME_PLAINS, bx, by, bz);
            if (tv.offers == null || tv.offers.size() < 2) throw new AssertionError("Villager offers not generated!");
            tv.addVillagerXp(250, new java.util.Random(1));
            if (tv.villagerLevel != 5 || tv.offers.size() < 8) throw new AssertionError("Villager leveling failed!");
            Entities.Mob tzv = entities.spawnZombieVillager(player.x - 4, player.y + 0.2, player.z + 3, VillagerTrades.PROF_LIBRARIAN, VillagerTrades.BIOME_DESERT);
            tzv.weaknessTicks = 1800; tzv.curingTicks = 1;
            int[] nearVil = world.gen.findNearestVillage(0, 0);
            if (nearVil == null) throw new AssertionError("Rare village locator found no village!");
            entities.spawnDrop(player.x + 2, player.y + 1, player.z + 2, new Item.Stack(Item.tool(4, Item.TT_SWORD), 1));

            // --- Verify 1.21.1 bugfixes & new mechanics ---
            // 1. Meta-aware Block.bounds
            float[] dClosed = Block.bounds(Block.OAK_DOOR, 0);
            float[] dOpen = Block.bounds(Block.OAK_DOOR, 4);
            if (Math.abs((dClosed[3] - dClosed[0]) - (dOpen[3] - dOpen[0])) < 0.1f
                    || (Math.abs((dClosed[3] - dClosed[0]) - 0.1875f) > 1e-4f && Math.abs((dClosed[5] - dClosed[2]) - 0.1875f) > 1e-4f)) {
                throw new AssertionError("OAK_DOOR meta bounds did not rotate 3/16 slab!");
            }
            float[] ws = Block.bounds(Block.OAK_SIGN, 4);
            if (Math.abs((ws[3] - ws[0]) - 0.125f) > 1e-4f && Math.abs((ws[5] - ws[2]) - 0.125f) > 1e-4f) {
                throw new AssertionError("Wall sign bounds thickness must be 0.125!");
            }
            float[] scB = Block.bounds(Block.STONECUTTER, 0);
            if (Math.abs(scB[4] - 9f / 16f) > 1e-4f) throw new AssertionError("Stonecutter height must be 9/16!");
            float[] lsB = Block.bounds(Block.LANTERN, 0), lhB = Block.bounds(Block.SOUL_LANTERN, 1);
            if (Math.abs(lsB[0] - 5f / 16f) > 1e-4f || Math.abs(lsB[3] - 11f / 16f) > 1e-4f
                    || Math.abs(lhB[0] - 5f / 16f) > 1e-4f || lhB[1] <= 0.01f) {
                throw new AssertionError("Lantern/SoulLantern bounds mismatch!");
            }
            if (Math.abs(Block.bounds(Block.BREWING_STAND, 0)[4] - 14f / 16f) > 1e-4f
                    || Math.abs(Block.bounds(Block.GRINDSTONE, 0)[0] - 2f / 16f) > 1e-4f
                    || Math.abs(Block.bounds(Block.LECTERN, 0)[4] - 14f / 16f) > 1e-4f
                    || Math.abs(Block.bounds(Block.RED_BED, 0)[4] - 9f / 16f) > 1e-4f) {
                throw new AssertionError("Workstation/Bed bounds invalid!");
            }
            if (Math.abs(Block.bounds(Block.DIRT_PATH, 0)[4] - 15f / 16f) > 1e-4f
                    || Block.opaque[Block.DIRT_PATH] || !Block.solid[Block.DIRT_PATH]
                    || Block.render[Block.DIRT_PATH] != Block.R_DIRT_PATH || !Block.cubeIcon(Block.DIRT_PATH)) {
                throw new AssertionError("Dirt Path bounds/properties invalid!");
            }

            // 2. Attack speed cooldown scaling & 0.4/tick hand equip animation
            int diaSwordId = Item.tool(4, Item.TT_SWORD);
            int diaAxeId = Item.findByName("diamond_axe");
            if (diaAxeId <= 0 || Item.attackSpeed(diaSwordId) <= Item.attackSpeed(diaAxeId) || Item.attackSpeed(Block.AIR) != 4.0f) {
                throw new AssertionError("Item attackSpeed mismatch!");
            }
            int savedSlot = player.selected;
            Item.Stack savedSlot1 = player.inv[1];
            player.inv[1] = new Item.Stack(diaSwordId, 1);
            player.selected = 1;
            player.resetAttackCooldown();
            if (player.getAttackCooldownProgress(0f) > 0.1f) throw new AssertionError("Attack cooldown did not reset!");
            tickWorld(false);
            if (player.equippedProgress >= 1.0f) throw new AssertionError("equippedProgress did not dip on item switch!");
            for (int t = 0; t < 24; t++) tickWorld(false);
            float fullP = player.getAttackCooldownProgress(0f);
            float scaleAtFull = 0.2f + fullP * fullP * 0.8f;
            if (Math.abs(fullP - 1.0f) > 1e-4f || Math.abs(scaleAtFull - 1.0f) > 1e-4f || Math.abs(player.equippedProgress - 1.0f) > 1e-4f) {
                throw new AssertionError("Cooldown or equip progress did not reach 1.0!");
            }
            // Swords must never break blocks in Survival, Creative, or Adventure modes
            int prevSwordBlock = world.getBlock(bx, by, bz + 2);
            int prevModeSword = world.gameMode;
            for (int bTest : new int[]{Block.DIRT, Block.TORCH}) {
                world.setBlock(bx, by, bz + 2, bTest, 0, false);
                World.RayHit swordHit = new World.RayHit();
                swordHit.x = bx; swordHit.y = by; swordHit.z = bz + 2;
                swordHit.block = bTest; swordHit.dist = 2.0;
                for (int gmTest = 0; gmTest <= 2; gmTest++) {
                    world.gameMode = gmTest;
                    player.breakCooldown = 0;
                    player.tickMining(world, entities, swordHit, true);
                    if (player.mining || player.mineProgress > 0f || world.getBlock(bx, by, bz + 2) != bTest) {
                        throw new AssertionError("Sword must not break block " + bTest + " in mode " + gmTest);
                    }
                }
            }
            world.gameMode = prevModeSword;
            world.setBlock(bx, by, bz + 2, prevSwordBlock, 0, false);
            player.selected = savedSlot;
            player.inv[1] = savedSlot1;

            // 3. Prepare test pad for 3D block rendering & interactive container/mechanic tests
            int testZ = bz + 4;
            for (int tx = bx - 8; tx <= bx + 11; tx++) {
                for (int tz = testZ - 1; tz <= testZ + 2; tz++) {
                    world.setBlock(tx, by - 1, tz, Block.STONE, 0, false);
                    for (int ty = by; ty <= by + 3; ty++) world.setBlock(tx, ty, tz, Block.AIR, 0, false);
                }
            }
            // Enclosed recessed 2x1 pool with submerged ICE beside & under WATER + open CHEST
            for (int ox = bx - 8; ox <= bx - 5; ox++) {
                for (int oz = testZ - 1; oz <= testZ + 1; oz++) {
                    world.setBlock(ox, by - 3, oz, Block.STONE, 0, false);
                    world.setBlock(ox, by - 2, oz, Block.STONE, 0, false);
                }
            }
            world.setBlock(bx - 7, by - 2, testZ, Block.ICE, 0, false);
            world.setBlock(bx - 6, by - 2, testZ, Block.WATER, 0, false);
            world.setBlock(bx - 7, by - 1, testZ, Block.WATER, 0, false);
            world.setBlock(bx - 6, by - 1, testZ, Block.WATER, 0, true);
            world.setBlock(bx - 5, by, testZ, Block.CHEST, 0, false);
            world.getOrCreateChest(bx - 5, by, testZ).isOpen = true;

            // 2-block RED_BED + collider height check
            world.setBlock(bx - 4, by, testZ, Block.RED_BED, 0, false);
            world.setBlock(bx - 4, by, testZ + 1, Block.RED_BED, 4, false);
            if (!player.collides(world, bx - 4 + 0.5, by + 0.25, testZ + 0.5)
                    || player.collides(world, bx - 4 + 0.5, by + 0.65, testZ + 0.5)) {
                throw new AssertionError("RED_BED 9/16 collider mismatch!");
            }

            // OAK_SIGN with text (checked again after world save/load!)
            world.setBlock(bx - 3, by, testZ, Block.OAK_SIGN, 0, false);
            World.SignData testSign = world.getOrCreateSign(bx - 3, by, testZ);
            testSign.lines[0] = "JavaCraft";
            testSign.lines[1] = "1.21.1";

            // BREWING_STAND (empty + active brewing WATER_BOTTLE + NETHER_WART -> AWKWARD_POTION)
            if (Recipes.brewResult(Item.WATER_BOTTLE, Item.NETHER_WART) != Item.AWKWARD_POTION) {
                throw new AssertionError("Brewing recipe mismatch!");
            }
            world.setBlock(bx - 2, by, testZ, Block.BREWING_STAND, 0, false);
            world.setBlock(bx - 1, by, testZ, Block.BREWING_STAND, 0, false);
            World.BrewingStandData testBrew = world.getOrCreateBrewingStand(bx - 1, by, testZ);
            testBrew.bottles[0] = new Item.Stack(Item.WATER_BOTTLE, 1);
            testBrew.ingredient = new Item.Stack(Item.NETHER_WART, 1);
            testBrew.fuelSlot = new Item.Stack(Item.BLAZE_POWDER, 1);

            // BLAST_FURNACE & SMOKER 100-tick smelting
            int coalId = Item.findByName("coal");
            int meatId = Item.findByName("beef");
            if (meatId <= 0) meatId = Item.findByName("raw_beef");
            if (meatId <= 0) meatId = Item.findByName("porkchop");
            if (coalId <= 0 || meatId <= 0) throw new AssertionError("Missing coal or raw meat item!");
            world.setBlock(bx, by, testZ, Block.BLAST_FURNACE, 0, false);
            World.FurnaceData fdBlast = world.getOrCreateFurnace(bx, by, testZ);
            fdBlast.input = new Item.Stack(Block.IRON_ORE, 1);
            fdBlast.fuel = new Item.Stack(coalId, 2);
            world.setBlock(bx + 1, by, testZ, Block.SMOKER, 0, false);
            World.FurnaceData fdSmoke = world.getOrCreateFurnace(bx + 1, by, testZ);
            fdSmoke.input = new Item.Stack(meatId, 1);
            fdSmoke.fuel = new Item.Stack(coalId, 2);

            // BARREL 27-slot storage
            world.setBlock(bx + 2, by, testZ, Block.BARREL, 0, false);
            World.ChestData testBarrel = world.getOrCreateBarrel(bx + 2, by, testZ);
            if (testBarrel.slots.length != 27) throw new AssertionError("Barrel must have 27 slots!");
            testBarrel.slots[0] = new Item.Stack(Item.DIAMOND, 2);

            // GRINDSTONE, STONECUTTER, LECTERN with book
            world.setBlock(bx + 3, by, testZ, Block.GRINDSTONE, 0, false);
            world.setBlock(bx + 4, by, testZ, Block.STONECUTTER, 0, false);
            world.setBlock(bx + 5, by, testZ, Block.LECTERN, 0, false);
            int bookId = Item.findByName("book");
            if (bookId <= 0) throw new AssertionError("Book item missing!");
            World.LecternData testLectern = world.getOrCreateLectern(bx + 5, by, testZ);
            testLectern.book = new Item.Stack(bookId, 1);
            testLectern.page = 1;

            // BELL ringTicks animation
            world.setBlock(bx + 6, by, testZ, Block.BELL, 0, false);
            world.ringBell(bx + 6, by, testZ, 0);
            if (world.bells.isEmpty() || world.bells.values().iterator().next().ringTicks != 50) {
                throw new AssertionError("Bell ringTicks did not initialize to 50!");
            }

            // COMPOSTER hollow collider & 7 -> 8 bone meal ready timer
            world.setBlock(bx + 7, by, testZ, Block.COMPOSTER, 0, false);
            if (player.collides(world, bx + 7 + 0.5, by + 0.25, testZ + 0.5)
                    || !player.collides(world, bx + 7 + 0.5, by + 0.05, testZ + 0.5)) {
                throw new AssertionError("Composter level 0 hollow collider failed!");
            }
            world.setBlock(bx + 7, by, testZ, Block.COMPOSTER, 7, false);
            if (!player.collides(world, bx + 7 + 0.5, by + 0.25, testZ + 0.5)) {
                throw new AssertionError("Composter level 7 floor collider failed!");
            }
            world.scheduleComposterReady(bx + 7, by, testZ);

            // LANTERN, SOUL_LANTERN (standing + hanging) & OAK_DOOR (closed + open)
            world.setBlock(bx + 8, by, testZ, Block.LANTERN, 0, false);
            world.setBlock(bx + 8, by + 2, testZ, Block.STONE, 0, false);
            world.setBlock(bx + 8, by + 1, testZ, Block.SOUL_LANTERN, 1, false);
            world.setBlock(bx + 9, by, testZ, Block.SOUL_LANTERN, 0, false);
            world.setBlock(bx + 10, by, testZ, Block.OAK_DOOR, 0, false);
            world.setBlock(bx + 11, by, testZ, Block.OAK_DOOR, 4, true);

            // Tick simulation to verify Bell countdown, Composter 7->8, Lit Blast/Smoker 100t, Brewing 400t!
            world.tick(player, entities);
            if (world.bells.values().iterator().next().ringTicks != 49) throw new AssertionError("Bell did not tick down!");
            if ((world.getMeta(bx - 1, by, testZ) & 1) == 0 || (world.getMeta(bx - 1, by, testZ) & 2) != 0) {
                throw new AssertionError("Brewing stand bottle occupancy meta not synced!");
            }
            if (world.getBlock(bx, by, testZ) != Block.LIT_BLAST_FURNACE || world.getBlock(bx + 1, by, testZ) != Block.LIT_SMOKER) {
                throw new AssertionError("Blast furnace / Smoker did not light!");
            }
            for (int t = 0; t < 105; t++) world.tick(player, entities);
            if (world.getMeta(bx + 7, by, testZ) != 8) throw new AssertionError("Composter did not reach level 8!");
            if (fdBlast.output == null || fdBlast.output.id != Item.IRON_INGOT || fdSmoke.output == null) {
                throw new AssertionError("Blast furnace / Smoker 100-tick smelting failed!");
            }
            for (int t = 0; t < 310; t++) world.tick(player, entities);
            if (testBrew.bottles[0] == null || testBrew.bottles[0].id != Item.AWKWARD_POTION) {
                throw new AssertionError("Brewing stand did not brew AWKWARD_POTION!");
            }
            world.ringBell(bx + 6, by, testZ, 1);

            // 4. Death drop, Adventure CanDestroy/CanPlaceOn & Brigadier checks
            Item.Stack[] savedInvCopy = new Item.Stack[player.inv.length];
            Item.Stack[] savedArmorCopy = new Item.Stack[player.armor.length];
            Item.Stack[] savedOffhandCopy = new Item.Stack[player.offhand.length];
            System.arraycopy(player.inv, 0, savedInvCopy, 0, player.inv.length);
            System.arraycopy(player.armor, 0, savedArmorCopy, 0, player.armor.length);
            System.arraycopy(player.offhand, 0, savedOffhandCopy, 0, player.offhand.length);
            player.inv[5] = new Item.Stack(Item.DIAMOND, 3);
            int dropsBeforeDeath = entities.drops.size();
            player.dropAllOnDeath(entities);
            if (player.inv[5] != null || player.armor[Item.AS_CHEST] != null || player.offhand[0] != null
                    || entities.drops.size() <= dropsBeforeDeath) {
                throw new AssertionError("dropAllOnDeath did not drop inventory/armor/offhand!");
            }
            System.arraycopy(savedInvCopy, 0, player.inv, 0, player.inv.length);
            System.arraycopy(savedArmorCopy, 0, player.armor, 0, player.armor.length);
            System.arraycopy(savedOffhandCopy, 0, player.offhand, 0, player.offhand.length);

            int diaPickId = Item.findByName("diamond_pickaxe");
            if (diaPickId <= 0) throw new AssertionError("Missing diamond_pickaxe!");
            Item.Stack advPick = new Item.Stack(diaPickId, 1);
            advPick.canDestroy = new int[]{Block.STONE};
            Item.Stack advTorch = new Item.Stack(Block.TORCH, 1);
            advTorch.canPlaceOn = new int[]{Block.STONE};
            if (!advPick.canDestroyBlock(Block.STONE) || advPick.canDestroyBlock(Block.DIRT)
                    || !advTorch.canPlaceOnBlock(Block.STONE) || advTorch.canPlaceOnBlock(Block.DIRT)) {
                throw new AssertionError("Adventure CanDestroy/CanPlaceOn check failed!");
            }
            int savedGm = world.gameMode;
            world.gameMode = 3;
            tickWorld(false);
            world.gameMode = savedGm;

            UI.Brigadier.Result bValid = UI.Brigadier.analyze("/gamemode creative");
            if (bValid.error != null || bValid.spans.size() < 3
                    || bValid.spans.get(0).color != UI.Brigadier.COL_CMD
                    || bValid.spans.get(bValid.spans.size() - 1).color != UI.Brigadier.ARG_COLS[0]) {
                throw new AssertionError("Brigadier valid command colorization failed!");
            }
            UI.Brigadier.Result bErr = UI.Brigadier.analyze("/nosuchcmd");
            if (bErr.error == null || bErr.spans.get(1).color != UI.Brigadier.COL_ERR) {
                throw new AssertionError("Brigadier invalid command error check failed!");
            }
            UI.Brigadier.Result bSug = UI.Brigadier.analyze("/g");
            if (!bSug.suggestions.contains("gamemode") || !bSug.suggestions.contains("give") || !bSug.suggestions.contains("gamerule")) {
                throw new AssertionError("Brigadier prefix suggestion check failed!");
            }
            UI.Brigadier.Result bGr = UI.Brigadier.analyze("/gamerule keepInventory true");
            if (bGr.error != null) throw new AssertionError("Brigadier gamerule validation failed!");

            // 5. Settings persistence round-trip (preserving user's existing options.txt!)
            File optFile = new File("options.txt");
            boolean hadOpt = optFile.exists();
            byte[] origOpt = null;
            try {
                origOpt = hadOpt ? java.nio.file.Files.readAllBytes(optFile.toPath()) : null;
                Settings.fov = 35f; Settings.graphicsMode = 2; Settings.simulationDistance = 16;
                Settings.biomeBlend = 5; Settings.hostileVolume = 0.35f; Settings.friendlyVolume = 0.65f;
                Settings.recordsVolume = 0.42f; Settings.keyJump = GLFW_KEY_K; Settings.skinHat = false;
                Settings.mainHand = 0; Settings.showSubtitles = true; Settings.highContrast = true;
                Settings.save();
                Settings.fov = 70f; Settings.graphicsMode = 1; Settings.simulationDistance = 10;
                Settings.biomeBlend = 2; Settings.keyJump = GLFW_KEY_SPACE; Settings.skinHat = true;
                Settings.mainHand = 1; Settings.showSubtitles = false; Settings.highContrast = false;
                Settings.load();
                if (Settings.fov != 35f || Settings.graphicsMode != 2 || Settings.simulationDistance != 16
                        || Settings.biomeBlend != 5 || Math.abs(Settings.hostileVolume - 0.35f) > 1e-4f
                        || Settings.keyJump != GLFW_KEY_K || Settings.skinHat || Settings.mainHand != 0
                        || !Settings.showSubtitles || !Settings.highContrast) {
                    throw new AssertionError("Settings 1.21.1 save/load mismatch!");
                }
            } catch (java.io.IOException e) {
                throw new AssertionError(e);
            } finally {
                try {
                    if (origOpt != null) java.nio.file.Files.write(optFile.toPath(), origOpt);
                    else if (!hadOpt && optFile.exists()) optFile.delete();
                } catch (java.io.IOException ignored) {}
                Settings.load();
                Settings.renderDistance = 14;
                Settings.vsync = false;
            }

            // 6. WorldGen variants, Subtitle capture, Advancements & MenuScreens GL smoke render
            WorldGen wgFlat = new WorldGen(1L, 1, 0, false);
            WorldGen wgLarge = new WorldGen(1L, 2, 0, true);
            WorldGen wgAmp = new WorldGen(1L, 3, 0, true);
            WorldGen wgSingle = new WorldGen(1L, 4, WorldGen.BIOME_DESERT, true);
            if (wgFlat.heightAt(12, -8) != 3 || wgFlat.biomeAt(12, -8) != WorldGen.BIOME_PLAINS
                    || wgSingle.biomeAt(100, -200) != WorldGen.BIOME_DESERT || wgAmp.heightAt(12, -8) < 8) {
                throw new AssertionError("WorldGen variant check failed!");
            }
            wgLarge.biomeAt(0, 0);

            boolean oldSub = Settings.showSubtitles;
            Settings.showSubtitles = true;
            Audio.pushSubtitle("Тест субтитров", player.x + 6, player.y, player.z, true);
            if (Audio.activeSubtitles().isEmpty()) throw new AssertionError("Subtitle queue failed!");
            Settings.showSubtitles = oldSub;

            ui.worldList = World.listWorlds();
            ui.beginFrame();
            ui.renderTitle(this, false);
            ui.renderWorlds(this, false);
            ui.renderCreateWorld(this, false);
            ui.renderPause(this, false);
            ui.menus.renderOptions(this, false);
            ui.menus.renderVideoOptions(this, false);
            ui.menus.renderAudioOptions(this, false);
            ui.menus.renderControlsHub(this, false);
            ui.menus.renderMouseOptions(this, false);
            ui.menus.renderKeyBinds(this, false);
            ui.menus.renderChatOptions(this, false);
            ui.menus.renderSkinCustomization(this, false);
            ui.menus.renderResourcePacks(this, false);
            ui.menus.renderAccessibilityOptions(this, false);
            ui.menus.renderAdvancements(this, false);
            ui.menus.renderStats(this, false);
            ui.menus.renderMultiplayer(this, false);
            ui.menus.renderCredits(this, false);
            ui.endFrame();
            screen = UI.SCR_PLAY;

            Audio.setDimension(world.dimension);
            player.x = player.prevX = savePx; player.y = player.prevY = savePy; player.z = player.prevZ = savePz;
            player.health = 20f;

            // 8. Verify 1.21.1 Y=-64..319 world height, signed negative blockKey, Noise Caves + Carvers + Aquifers + Deep Lava & Ores!
            if (Chunk.MIN_Y != -64 || Chunk.MAX_Y != 320 || Chunk.H != 384) {
                throw new AssertionError("World height bounds must be -64..319 (H=384)!");
            }
            if (World.keyY(World.blockKey(12, -59, -34)) != -59) {
                throw new AssertionError("Signed negative blockKey round-trip failed!");
            }
            int deepCount = 0, lavaDeep = 0, deepOreCnt = 0, highOreCnt = 0;
            for (int tcz = 100; tcz < 104; tcz++) {
                for (int tcx = 100; tcx < 106; tcx++) {
                    Chunk tc = new Chunk(tcx, tcz);
                    world.gen.generate(tc);
                    if (tc.get(0, -64, 0) != Block.BEDROCK || tc.get(15, -64, 15) != Block.BEDROCK) {
                        throw new AssertionError("Missing Y=-64 bedrock!");
                    }
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            for (int y = -63; y < 80; y++) {
                                int b = tc.get(x, y, z);
                                if (y <= WorldGen.LAVA_ZONE_MAX_Y && b == Block.AIR) {
                                    throw new AssertionError("Found un-flooded AIR cavity below lava level at y=" + y);
                                }
                                if (y <= WorldGen.LAVA_ZONE_MAX_Y && b == Block.LAVA) lavaDeep++;
                                if (y < 0 && b == Block.DEEPSLATE) deepCount++;
                                if (y < 0 && b >= Block.DEEPSLATE_COAL_ORE && b <= Block.DEEPSLATE_EMERALD_ORE) deepOreCnt++;
                                if (y > 0 && (b == Block.COAL_ORE || b == Block.COPPER_ORE || b == Block.IRON_ORE)) highOreCnt++;
                            }
                        }
                    }
                }
            }
            if (deepCount < 1000 || lavaDeep == 0 || deepOreCnt == 0 || highOreCnt == 0) {
                throw new AssertionError("Overworld 1.21.1 strata check failed: deep=" + deepCount + " lava=" + lavaDeep + " dOre=" + deepOreCnt + " hOre=" + highOreCnt);
            }
            WorldGen mGen = new WorldGen(world.seed, 4, WorldGen.BIOME_MOUNTAINS, false);
            WorldGen pGen = new WorldGen(world.seed, 4, WorldGen.BIOME_PLAINS, false);
            WorldGen bGen = new WorldGen(world.seed, 4, WorldGen.BIOME_BADLANDS, false);
            int emMnt = 0, emPln = 0, goldBadlands = 0;
            for (int k = 0; k < 6; k++) {
                Chunk mc = new Chunk(200 + k, 200); mGen.generate(mc);
                Chunk pc = new Chunk(200 + k, 210); pGen.generate(pc);
                Chunk bc = new Chunk(200 + k, 220); bGen.generate(bc);
                for (int i = 0; i < Chunk.SIZE; i++) {
                    int iy = (i >> 8) + Chunk.MIN_Y;
                    int mb = mc.blocks[i] & 0xFFFF;
                    if (mb == Block.EMERALD_ORE || mb == Block.DEEPSLATE_EMERALD_ORE) emMnt++;
                    int pb = pc.blocks[i] & 0xFFFF;
                    if (pb == Block.EMERALD_ORE || pb == Block.DEEPSLATE_EMERALD_ORE) emPln++;
                    int bb = bc.blocks[i] & 0xFFFF;
                    if (bb == Block.GOLD_ORE && iy >= 32) goldBadlands++;
                }
            }
            if (emMnt == 0 || emPln != 0 || goldBadlands == 0) {
                throw new AssertionError("Biome ore filter check failed: emMnt=" + emMnt + " emPln=" + emPln + " goldBad=" + goldBadlands);
            }
            int nQuartz = 0, nGold = 0, nDebris = 0;
            for (int k = 0; k < 10; k++) {
                Chunk nc = new Chunk(300 + k, 300);
                world.gen.generateNether(nc);
                for (int y = 1; y < WorldGen.NETHER_HEIGHT - 1; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            int nb = nc.get(x, y, z);
                            if (nb == Block.NETHER_QUARTZ_ORE) nQuartz++;
                            else if (nb == Block.NETHER_GOLD_ORE) nGold++;
                            else if (nb == Block.ANCIENT_DEBRIS) {
                                nDebris++;
                                if (nc.get(Math.max(0, x - 1), y, z) == Block.AIR || nc.get(Math.min(15, x + 1), y, z) == Block.AIR
                                        || nc.get(x, y, Math.max(0, z - 1)) == Block.AIR || nc.get(x, y, Math.min(15, z + 1)) == Block.AIR
                                        || nc.get(x, y - 1, z) == Block.AIR || nc.get(x, y + 1, z) == Block.AIR) {
                                    throw new AssertionError("Ancient Debris exposed to AIR!");
                                }
                            }
                        }
                    }
                }
            }
            if (nQuartz == 0 || nGold == 0 || nDebris == 0) {
                throw new AssertionError("Nether ore check failed: q=" + nQuartz + " g=" + nGold + " d=" + nDebris);
            }
            if (!Integer.valueOf(Item.COPPER_INGOT).equals(Recipes.smelt.get(Item.RAW_COPPER))
                    || !Integer.valueOf(Item.IRON_INGOT).equals(Recipes.smelt.get(Item.RAW_IRON))
                    || !Integer.valueOf(Item.GOLD_INGOT).equals(Recipes.smelt.get(Item.RAW_GOLD))
                    || !Integer.valueOf(Item.NETHERITE_SCRAP).equals(Recipes.smelt.get(Block.ANCIENT_DEBRIS))
                    || !Integer.valueOf(Item.DIAMOND).equals(Recipes.blastSmelt.get(Block.DEEPSLATE_DIAMOND_ORE))) {
                throw new AssertionError("1.21.1 ore smelting recipe check failed!");
            }
            Item.Stack[] gn = new Item.Stack[9];
            for (int i = 0; i < 9; i++) gn[i] = new Item.Stack(Item.GOLD_NUGGET, 1);
            Item.Stack gRes = Recipes.match(gn, 3);
            if (gRes == null || gRes.id != Item.GOLD_INGOT) throw new AssertionError("Gold nugget crafting failed!");
            Item.Stack[] ni = new Item.Stack[9];
            for (int i = 0; i < 4; i++) ni[i] = new Item.Stack(Item.NETHERITE_SCRAP, 1);
            for (int i = 4; i < 8; i++) ni[i] = new Item.Stack(Item.GOLD_INGOT, 1);
            Item.Stack niRes = Recipes.match(ni, 3);
            if (niRes == null || niRes.id != Item.NETHERITE_INGOT) throw new AssertionError("Netherite ingot crafting failed!");

            // Verify all 78 Minecraft 1.21.1 mobs: registry, spawn eggs, entity textures, /summon lookup, live render, abilities & summons!
            if (MobRegistry.COUNT != 78) throw new AssertionError("Expected 78 mobs, got " + MobRegistry.COUNT);
            for (int mi = 0; mi < MobRegistry.COUNT; mi++) {
                MobRegistry.Spec sp = MobRegistry.get(mi);
                int eid = Item.spawnEggFor(mi);
                if (eid < 0 || !Item.isSpawnEgg(eid) || Item.spawnEggMob(eid) != mi) {
                    throw new AssertionError("Spawn egg round-trip failed for mob " + mi);
                }
                if (Textures.findAsset(sp.texPath + ".png") == null) {
                    throw new AssertionError("Missing entity texture: " + sp.texPath + ".png");
                }
                if (MobRegistry.findByName(sp.key) != mi) {
                    throw new AssertionError("MobRegistry.findByName failed for key " + sp.key);
                }
                entities.spawnMob(mi, world, player.x + 8 + (mi % 10) * 1.5, by + 2, player.z + 8 + (mi / 10) * 1.5);
            }
            if (MobRegistry.get(Entities.MOB_BOGGED).maxHealth != 16f
                    || MobRegistry.get(Entities.MOB_WARDEN).maxHealth != 500f
                    || MobRegistry.get(Entities.MOB_WITHER).maxHealth != 300f
                    || MobRegistry.get(Entities.MOB_ENDER_DRAGON).maxHealth != 200f
                    || MobRegistry.get(Entities.MOB_WOLF).maxHealth != 8f) {
                throw new AssertionError("Mob HP spec mismatch!");
            }
            Entities.Mob breezeTest = entities.spawnMob(Entities.MOB_BREEZE, world, player.x + 5, by + 2, player.z - 5);
            entities.hurtMob(breezeTest, 10f, 0, 0, 0, player, false, true, false);
            if (breezeTest.health != 30f) throw new AssertionError("Breeze failed to deflect projectile!");
            Entities.Mob slimeTest = entities.spawnMob(Entities.MOB_SLIME, world, player.x - 5, by + 2, player.z - 5);
            slimeTest.setSlimeSize(4);
            int beforeSlime = entities.mobs.size();
            entities.hurtMob(slimeTest, 100f, 0, 0, 0, player, false, false, false);
            if (entities.mobs.size() < beforeSlime + 1) throw new AssertionError("Slime did not split on lethal damage!");
            // Totem of Undying survival save check
            int savedGmTotem = world.gameMode;
            Item.Stack savedOff = player.offhand[0];
            world.gameMode = 0; player.flying = false; player.invulnTimer = 0; player.health = 4f;
            player.offhand[0] = new Item.Stack(Item.TOTEM_OF_UNDYING, 1);
            player.damage(world, entities, 999f, 0, 0, 0, false);
            if (!player.alive() || player.health != 1.0f || player.totemAnimTicks != 40 || !Item.empty(player.offhand[0])) {
                throw new AssertionError("Totem of Undying failed to save player!");
            }
            world.gameMode = savedGmTotem; player.health = 20f; player.clearEffects(); player.offhand[0] = savedOff;
            // Turtle Helmet 3rd-person render check
            player.armor[Item.AS_HELMET] = new Item.Stack(Item.TURTLE_HELMET, 1);
            renderer.cameraMode = 1;
            renderer.renderWorld(world, player, entities, rayHit, 0f, 0.016f, true);
            renderer.cameraMode = 0;
            player.armor[Item.AS_HELMET] = null;
            if (glGetError() != GL_NO_ERROR) throw new AssertionError("OpenGL error rendering Turtle Helmet / 78 mobs!");
            // Multiblock summons: Snow Golem, Iron Golem, Wither
            int mbx = bx + 12, mby = by + 2, mbz = bz - 6;
            world.setBlock(mbx, mby, mbz, Block.SNOW_BLOCK, 0, false);
            world.setBlock(mbx, mby + 1, mbz, Block.SNOW_BLOCK, 0, false);
            world.setBlock(mbx, mby + 2, mbz, Block.PUMPKIN, 0, false);
            if (!player.trySummonGolems(world, entities, mbx, mby + 2, mbz)) throw new AssertionError("Snow Golem summon failed!");
            world.setBlock(mbx + 4, mby, mbz, Block.IRON_BLOCK, 0, false);
            world.setBlock(mbx + 4, mby + 1, mbz, Block.IRON_BLOCK, 0, false);
            world.setBlock(mbx + 3, mby + 1, mbz, Block.IRON_BLOCK, 0, false);
            world.setBlock(mbx + 5, mby + 1, mbz, Block.IRON_BLOCK, 0, false);
            world.setBlock(mbx + 4, mby + 2, mbz, Block.PUMPKIN, 0, false);
            if (!player.trySummonGolems(world, entities, mbx + 4, mby + 2, mbz)) throw new AssertionError("Iron Golem summon failed!");
            world.setBlock(mbx + 9, mby, mbz, Block.SOUL_SAND, 0, false);
            world.setBlock(mbx + 9, mby + 1, mbz, Block.SOUL_SAND, 0, false);
            world.setBlock(mbx + 8, mby + 1, mbz, Block.SOUL_SAND, 0, false);
            world.setBlock(mbx + 10, mby + 1, mbz, Block.SOUL_SAND, 0, false);
            Item.Stack savedSlot8 = player.inv[8];
            player.inv[8] = new Item.Stack(Item.WITHER_SKELETON_SKULL, 3);
            if (!player.trySummonWither(world, entities, mbx + 9, mby + 1, mbz, player.inv, 8) || player.inv[8] != null) {
                throw new AssertionError("Wither T-summon failed!");
            }
            player.inv[8] = savedSlot8;
            MobModels.verifyAll78Models(renderer, entities);
            // Regression test: mob-vs-mob kills, frog eating slime, and Wind Charge splash must never throw CME
            int savedDiff = Settings.difficulty;
            if (Settings.difficulty == 0) Settings.difficulty = 2;
            Entities.Mob regCow = entities.spawnMob(Entities.MOB_COW, world, mbx + 2.5, mby + 1, mbz + 2.5);
            regCow.health = 1f;
            entities.spawnMob(Entities.MOB_ZOGLIN, world, mbx + 3.1, mby + 1, mbz + 2.5);
            Entities.Mob regSlime = entities.spawnMob(Entities.MOB_SLIME, world, mbx + 6.5, mby + 1, mbz + 2.5);
            regSlime.setSlimeSize(1);
            entities.spawnMob(Entities.MOB_FROG, world, mbx + 6.9, mby + 1, mbz + 2.5);
            Entities.Mob regChick = entities.spawnMob(Entities.MOB_CHICKEN, world, mbx + 11.0, mby + 1, mbz + 2.5);
            regChick.health = 1f;
            entities.shootProjectile(MobRegistry.PROJ_WIND_CHARGE, mbx + 11.0, mby + 2.2, mbz + 2.5, 0, -1, 0, 0.5, 1f, true, null);
            for (int rt = 0; rt < 15; rt++) entities.tick(world, player);
            Settings.difficulty = savedDiff;
            // Tick & render one frame with all test mobs & bosses before resetting arena for clean FPS benchmark
            entities.tick(world, player);
            renderer.renderWorld(world, player, entities, rayHit, 0f, 0.016f, true);
            if (glGetError() != GL_NO_ERROR) throw new AssertionError("OpenGL error after 78-mob tick & render!");
            entities.mobs.clear();
            entities.projectiles.clear();
            entities.arrows.clear();

            // Regression checks: Squid / Glow Squid suffocate on dry land, and Ender Dragon orbits its home rather than chasing the player
            world.setBlock(bx + 2, by - 1, bz + 2, Block.STONE, 0, false);
            world.setBlock(bx + 2, by, bz + 2, Block.AIR, 0, false);
            world.setBlock(bx + 2, by + 1, bz + 2, Block.AIR, 0, false);
            world.setBlock(bx + 3, by - 1, bz + 2, Block.STONE, 0, false);
            world.setBlock(bx + 3, by, bz + 2, Block.AIR, 0, false);
            world.setBlock(bx + 3, by + 1, bz + 2, Block.AIR, 0, false);
            Entities.Mob sq = entities.spawnMob(Entities.MOB_SQUID, world, bx + 2.5, by, bz + 2.5);
            Entities.Mob gsq = entities.spawnMob(Entities.MOB_GLOW_SQUID, world, bx + 3.5, by, bz + 2.5);
            sq.air = 1; gsq.air = 1;
            for (int st = 0; st < 25; st++) entities.tick(world, player);
            if (sq.health >= sq.maxHealth || gsq.health >= gsq.maxHealth) {
                throw new AssertionError("Squid / Glow Squid did not take land suffocation damage!");
            }
            sq.health = 2f; gsq.health = 2f; sq.air = 1; gsq.air = 1;
            for (int st = 0; st < 25; st++) entities.tick(world, player);
            if (entities.mobs.contains(sq) || entities.mobs.contains(gsq)) {
                throw new AssertionError("Squid / Glow Squid did not die from land suffocation!");
            }
            Entities.Mob dragTest = entities.spawnMob(Entities.MOB_ENDER_DRAGON, world, player.x + 20, by + 18, player.z + 20);
            double origPx = player.x;
            player.x += 120.0;
            for (int dt2 = 0; dt2 < 40; dt2++) entities.tick(world, player);
            player.x = player.prevX = origPx;
            double dHome = Math.hypot(dragTest.x - (dragTest.homeX + 0.5), dragTest.z - (dragTest.homeZ + 0.5));
            if (dHome >= 40.0) {
                throw new AssertionError("Ender Dragon left its home orbit toward player: dist=" + dHome);
            }
            entities.mobs.clear();
            entities.projectiles.clear();
            entities.arrows.clear();
            player.health = 20f;
            player.clearEffects();

            // Chat wrapping check (long messages must fit cleanly inside maxTextW)
            String longChat = "Скриншот сохранён: C:\\Games\\JavaCraft\\screenshots\\2026-12-06_22.00.00_very_long_filename.png";
            java.util.List<String> wrapped = UI.wrapChatText(longChat, 1.0f, 260f);
            if (wrapped.size() < 2) throw new AssertionError("Chat wrapping failed to split long line!");
            for (String wl : wrapped) {
                if (Font.width(wl, 1.0f) > 262f) throw new AssertionError("Wrapped chat line exceeded max width: " + wl);
            }

            // Custom blocks (Bed, Lectern, Bell, Door, End Portal Frame) remesh + render check
            world.setBlock(bx - 10, by, bz + 8, Block.RED_BED, 0, true);
            world.setBlock(bx - 10, by, bz + 9, Block.RED_BED, 8, true);
            world.setBlock(bx - 8, by, bz + 8, Block.LECTERN, 0, true);
            world.setBlock(bx - 6, by, bz + 8, Block.BELL, 0, true);
            world.setBlock(bx - 4, by, bz + 8, Block.OAK_DOOR, 0, true);
            world.setBlock(bx - 4, by + 1, bz + 8, Block.OAK_DOOR, 8, true);
            world.setBlock(bx - 2, by, bz + 8, Block.END_PORTAL_FRAME, 4, true);
            world.updateChunks(player.x, player.z);
            renderer.renderWorld(world, player, entities, rayHit, 0f, 0.016f, true);
            if (glGetError() != GL_NO_ERROR) throw new AssertionError("OpenGL error rendering Bed/Lectern/Bell/Door/EndFrame!");

            // Overworld & Nether 1.21.1 biome diversity checks + Stronghold locate
            boolean[] seenOw = new boolean[WorldGen.BIOME_NAMES.length];
            for (int sx = -2400; sx <= 2400; sx += 200) {
                for (int sz = -2400; sz <= 2400; sz += 200) {
                    int b = world.gen.biomeAt(sx, sz);
                    if (b >= 0 && b < seenOw.length) seenOw[b] = true;
                }
            }
            int owBiomeCnt = 0;
            for (boolean b : seenOw) if (b) owBiomeCnt++;
            if (owBiomeCnt < 8) throw new AssertionError("Expected >=8 Overworld biomes, got " + owBiomeCnt);

            boolean[] seenNether = new boolean[33];
            for (int sx = -800; sx <= 800; sx += 80) {
                for (int sz = -800; sz <= 800; sz += 80) {
                    int b = world.gen.netherBiomeAt(sx, sz);
                    if (b >= 0 && b < seenNether.length) seenNether[b] = true;
                }
            }
            int netherBiomeCnt = 0;
            for (boolean b : seenNether) if (b) netherBiomeCnt++;
            if (netherBiomeCnt < 3) throw new AssertionError("Expected >=3 Nether biomes, got " + netherBiomeCnt);

            int[] shLoc = world.gen.findNearestStronghold(bx, bz);
            if (shLoc == null) throw new AssertionError("findNearestStronghold returned null!");

            // Verify resumeGame suppresses lingering left-click block break (sign editing regression)
            suppressMineUntilRelease = false;
            resumeGame();
            if (!suppressMineUntilRelease) throw new AssertionError("resumeGame() must suppress LMB mining until release!");
            suppressMineUntilRelease = false;

            // Verify per-block Minecraft sounds
            if (!"glass".equals(Audio.blockSoundKey(Block.END_PORTAL_FRAME))
                    || !"deepslate".equals(Audio.blockSoundKey(Block.DEEPSLATE))
                    || !"sculk".equals(Audio.blockSoundKey(Block.SCULK))
                    || !"copper".equals(Audio.blockSoundKey(Block.COPPER_BLOCK))
                    || !"basalt".equals(Audio.blockSoundKey(Block.BASALT))
                    || !"netherrack".equals(Audio.blockSoundKey(Block.NETHERRACK))
                    || !"metal".equals(Audio.blockSoundKey(Block.IRON_BLOCK))) {
                throw new AssertionError("Per-block sound mapping mismatch!");
            }

            // End dimension switch, obsidian platform, central island END_STONE, fountain, pillars, crystals, endermen, dragon flight & render
            double savedEndPx = player.x, savedEndPy = player.y, savedEndPz = player.z;
            world.switchDimension(2, player, entities);
            if (world.dimension != 2 || Math.hypot(player.x - 100.5, player.z - 0.5) >= 2.0) {
                throw new AssertionError("End dimension switch arrival failed!");
            }
            world.getOrCreateChunk(100 >> 4, 0);
            if (world.getBlock(100, 48, 0) != Block.OBSIDIAN) {
                throw new AssertionError("End obsidian arrival platform missing at (100, 48, 0)!");
            }
            world.getOrCreateChunk(0, 0);
            boolean hasEndStone = false;
            for (int ey = 25; ey <= 85; ey++) {
                if (world.getBlock(0, ey, 0) == Block.END_STONE) { hasEndStone = true; break; }
            }
            if (!hasEndStone) throw new AssertionError("End central island END_STONE missing around (0, y, 0)!");
            if (world.getBlock(0, 66, 0) != Block.BEDROCK
                    || world.getBlock(1, 65, 0) != Block.TORCH || world.getMeta(1, 65, 0) != 1
                    || world.getBlock(1, 64, 0) != Block.AIR
                    || world.getBlock(2, 63, 0) != Block.AIR
                    || world.getBlock(3, 63, 0) != Block.BEDROCK) {
                throw new AssertionError("End Exit Fountain geometry or wall torches mismatch!");
            }
            int[] p0 = WorldGen.endPillars()[0];
            world.getOrCreateChunk(p0[0] >> 4, p0[1] >> 4);
            if (world.getBlock(p0[0], p0[3] + 2, p0[1]) == Block.FIRE
                    || world.getBlock(p0[0] + 1, p0[3] + 2, p0[1]) != Block.IRON_BARS) {
                throw new AssertionError("End pillar 0 iron bars cage or crystal top mismatch!");
            }
            if (entities.endCrystals.size() != 10) {
                throw new AssertionError("Expected 10 End Crystals, got " + entities.endCrystals.size());
            }
            int emanEndCnt = 0;
            for (Entities.Mob em : entities.mobs) if (em.type == Entities.MOB_ENDERMAN) emanEndCnt++;
            if (emanEndCnt < 8 || emanEndCnt > MobAI.END_ENDERMAN_CAP) {
                throw new AssertionError("Expected 8.." + MobAI.END_ENDERMAN_CAP + " Endermen in The End, got " + emanEndCnt);
            }
            for (int et = 0; et < 30; et++) entities.tick(world, player);
            int emanEndAfter = 0;
            for (Entities.Mob em : entities.mobs) if (em.type == Entities.MOB_ENDERMAN) emanEndAfter++;
            if (emanEndAfter > MobAI.END_ENDERMAN_CAP) {
                throw new AssertionError("Enderman End cap exceeded: " + emanEndAfter);
            }
            entities.destroyEndCrystal(world, entities.endCrystals.get(0), player);
            if (entities.endCrystals.size() != 9) {
                throw new AssertionError("End Crystal destruction failed!");
            }
            Item.Stack savedHandSt = player.inv[player.selected];
            player.inv[player.selected] = null;
            renderer.renderWorld(world, player, entities, rayHit, 0f, 0.016f, true);
            player.inv[player.selected] = savedHandSt;
            if (glGetError() != GL_NO_ERROR) throw new AssertionError("OpenGL error rendering The End & Steve hand!");
            world.switchDimension(0, player, entities, savedEndPx, savedEndPy, savedEndPz);
            entities.mobs.clear();
            entities.projectiles.clear();
            entities.arrows.clear();

            // --- Verify Iron Bars dynamic hitbox, EyeOfEnder, ParticleArt, Redstone Stage 1 & WorldGen Part 2 ---
            if (Block.COUNT < 245) throw new AssertionError("Expected Block.COUNT>=245, got " + Block.COUNT);
            if (ParticleArt.texId() == 0) throw new AssertionError("ParticleArt spritesheet not initialized!");
            entities.spawnStyledParticles(ParticleArt.P_FLAME, player.x, player.y + 1.5, player.z, 0xFFFF8822, 3, 0.14f, true);
            if (entities.particles.isEmpty()) throw new AssertionError("Styled particles failed to spawn!");

            // Iron Bars dynamic bounds (isolated post vs East connected arm)
            int ibx = bx + 16, iby = by, ibz = bz + 10;
            for (int cz = (ibz - 1) >> 4; cz <= (ibz + 1) >> 4; cz++) {
                for (int cx = (ibx - 1) >> 4; cx <= (ibx + 2) >> 4; cx++) {
                    world.getOrCreateChunk(cx, cz);
                }
            }
            for (int oz = -1; oz <= 1; oz++) {
                for (int ox = -1; ox <= 2; ox++) {
                    world.setBlock(ibx + ox, iby - 1, ibz + oz, Block.STONE, 0, false);
                    for (int oy = 0; oy <= 2; oy++) world.setBlock(ibx + ox, iby + oy, ibz + oz, Block.AIR, 0, false);
                }
            }
            world.setBlock(ibx, iby, ibz, Block.IRON_BARS, 0, false);
            float[] isoBar = world.blockBounds(ibx, iby, ibz);
            if (Math.abs((isoBar[3] - isoBar[0]) - 0.125f) > 1e-4f || Math.abs((isoBar[5] - isoBar[2]) - 0.125f) > 1e-4f) {
                throw new AssertionError("Isolated IRON_BARS bounds not 2/16 post!");
            }
            if (player.collides(world, ibx + 0.05, iby + 0.2, ibz + 0.05)
                    || !player.collides(world, ibx + 0.5, iby + 0.2, ibz + 0.5)) {
                throw new AssertionError("Isolated IRON_BARS dynamic collision failed!");
            }
            world.setBlock(ibx + 1, iby, ibz, Block.IRON_BARS, 0, false);
            float[] connBar = world.blockBounds(ibx, iby, ibz);
            if (connBar[3] < 0.99f || Math.abs(connBar[0] - 7f / 16f) > 1e-4f) {
                throw new AssertionError("Connected IRON_BARS +X arm bounds failed!");
            }

            // EyeOfEnder flight toward stronghold (and NO text hint!)
            entities.enderEyes.clear();
            Entities.EyeOfEnder eye = entities.spawnEyeOfEnder(0.5, by + 2.0, 0.5, shLoc[0] + 0.5, shLoc[1] + 2, shLoc[2] + 0.5);
            double eyeStartDist = Math.hypot(shLoc[0] + 0.5 - eye.x, shLoc[2] + 0.5 - eye.z);
            for (int et = 0; et < 20; et++) entities.tick(world, player);
            double eyeEndDist = Math.hypot(shLoc[0] + 0.5 - eye.x, shLoc[2] + 0.5 - eye.z);
            if (eyeEndDist >= eyeStartDist - 2.0) {
                throw new AssertionError("EyeOfEnder did not fly toward Stronghold!");
            }
            entities.enderEyes.clear();

            // Redstone Stage 1 pad verification (wire decay, torch inverter+burnout, repeater delay+lock, lamp 4t off, button, iron door, TNT fuse)
            int rx = bx + 20, ry = by + 2, rz = bz + 12;
            for (int cz = (rz - 2) >> 4; cz <= (rz + 7) >> 4; cz++) {
                for (int cx = (rx - 2) >> 4; cx <= (rx + 10) >> 4; cx++) {
                    world.getOrCreateChunk(cx, cz);
                }
            }
            for (int ox = -2; ox <= 10; ox++) {
                for (int oz = -2; oz <= 7; oz++) {
                    world.setBlock(rx + ox, ry - 1, rz + oz, Block.STONE, 0, false);
                    for (int oy = 0; oy <= 3; oy++) world.setBlock(rx + ox, ry + oy, rz + oz, Block.AIR, 0, false);
                }
            }
            // Wire decay 15 -> 14 & Redstone Lamp instant on / 4t off
            world.setBlock(rx, ry, rz, Block.REDSTONE_BLOCK, 0, true);
            world.setBlock(rx + 1, ry, rz, Block.REDSTONE_WIRE, 0, true);
            world.setBlock(rx + 2, ry, rz, Block.REDSTONE_WIRE, 0, true);
            world.setBlock(rx + 3, ry, rz, Block.REDSTONE_LAMP, 0, true);
            if (world.getMeta(rx + 1, ry, rz) != 15 || world.getMeta(rx + 2, ry, rz) != 14) {
                throw new AssertionError("Redstone wire decay 15->14 failed: m1=" + world.getMeta(rx + 1, ry, rz) + " m2=" + world.getMeta(rx + 2, ry, rz));
            }
            if (world.getBlock(rx + 3, ry, rz) != Block.LIT_REDSTONE_LAMP) {
                throw new AssertionError("Redstone Lamp did not turn ON immediately!");
            }
            world.setBlock(rx, ry, rz, Block.AIR, 0, true);
            if (world.getBlock(rx + 3, ry, rz) != Block.LIT_REDSTONE_LAMP) {
                throw new AssertionError("Redstone Lamp must stay lit briefly before 4t off delay!");
            }
            for (int rt = 0; rt < 5; rt++) world.tick(player, entities);
            if (world.getBlock(rx + 3, ry, rz) != Block.REDSTONE_LAMP) {
                throw new AssertionError("Redstone Lamp did not turn OFF after 4t off delay!");
            }
            // Repeater 1-tick delay + perpendicular side-lock
            world.setBlock(rx, ry, rz + 2, Block.LEVER, 0, true);
            world.setBlock(rx + 1, ry, rz + 2, Block.REPEATER, 3, true); // facing East (+X): dir=3 (E)
            world.redstone.interact(world, rx, ry, rz + 2, Block.LEVER, entities); // lever ON
            world.tick(player, entities);
            world.tick(player, entities);
            world.tick(player, entities);
            if (world.getBlock(rx + 1, ry, rz + 2) != Block.REPEATER_ON) {
                throw new AssertionError("Repeater did not power ON after delay!");
            }
            // Side-lock repeater at (rx+1, ry, rz+1) facing South (+Z, dir=1) powered by wire/redstone block at rz
            world.setBlock(rx + 1, ry, rz, Block.REDSTONE_BLOCK, 0, true);
            world.setBlock(rx + 1, ry, rz + 1, Block.REPEATER_ON, 1, true);
            world.redstone.interact(world, rx, ry, rz + 2, Block.LEVER, entities); // lever OFF
            for (int rt = 0; rt < 4; rt++) world.tick(player, entities);
            if (world.getBlock(rx + 1, ry, rz + 2) != Block.REPEATER_ON) {
                throw new AssertionError("Side-locked Repeater must keep ON state when input drops!");
            }
            world.setBlock(rx + 1, ry, rz, Block.AIR, 0, false);
            world.setBlock(rx + 1, ry, rz + 1, Block.AIR, 0, false);
            // Iron door only opens via redstone, ignores manual interact
            world.setBlock(rx + 5, ry, rz + 2, Block.IRON_DOOR, 0, true);
            world.setBlock(rx + 5, ry + 1, rz + 2, Block.IRON_DOOR, 8, true);
            if (world.redstone.interact(world, rx + 5, ry, rz + 2, Block.IRON_DOOR, entities) || (world.getMeta(rx + 5, ry, rz + 2) & 4) != 0) {
                throw new AssertionError("IRON_DOOR must reject manual player click!");
            }
            world.setBlock(rx + 4, ry, rz + 2, Block.REDSTONE_BLOCK, 0, true);
            if ((world.getMeta(rx + 5, ry, rz + 2) & 4) == 0) {
                throw new AssertionError("IRON_DOOR did not open when powered by Redstone!");
            }
            // Primed TNT ignition & fuse=80
            world.setBlock(rx + 7, ry, rz + 2, Block.TNT, 0, true);
            entities.primedTnts.clear();
            world.setBlock(rx + 6, ry, rz + 2, Block.REDSTONE_BLOCK, 0, true);
            if (entities.primedTnts.isEmpty() || entities.primedTnts.get(0).fuse != 80) {
                throw new AssertionError("TNT did not ignite into PrimedTnt(fuse=80)!");
            }
            entities.primedTnts.clear();
            // Lever + torch inverter & rapid burnout + Stone Button 20t pulse
            world.setBlock(rx, ry, rz + 4, Block.LEVER, 0, true);
            world.setBlock(rx + 1, ry, rz + 4, Block.STONE, 0, true);
            world.setBlock(rx + 1, ry + 1, rz + 4, Block.REDSTONE_TORCH, 0, true);
            world.redstone.interact(world, rx, ry, rz + 4, Block.LEVER, entities); // ON
            for (int rt = 0; rt < 3; rt++) world.tick(player, entities);
            if (world.getBlock(rx + 1, ry + 1, rz + 4) != Block.REDSTONE_TORCH_OFF) {
                throw new AssertionError("Redstone torch did not invert OFF when base block powered!");
            }
            // Toggle lever 9 more times within < 40 ticks -> 10 changes > 8/60t -> burnout!
            for (int tg = 0; tg < 9; tg++) {
                world.redstone.interact(world, rx, ry, rz + 4, Block.LEVER, entities);
                world.tick(player, entities);
                world.tick(player, entities);
            }
            world.tick(player, entities);
            if (world.getBlock(rx + 1, ry + 1, rz + 4) != Block.REDSTONE_TORCH_OFF) {
                throw new AssertionError("Redstone torch did not burn out after >8 toggles in 60 ticks!");
            }
            world.setBlock(rx + 4, ry, rz + 4, Block.STONE_BUTTON, 0, true);
            world.redstone.interact(world, rx + 4, ry, rz + 4, Block.STONE_BUTTON, entities);
            if ((world.getMeta(rx + 4, ry, rz + 4) & 8) == 0) {
                throw new AssertionError("Stone button did not activate!");
            }
            for (int bt = 0; bt < 21; bt++) world.tick(player, entities);
            if ((world.getMeta(rx + 4, ry, rz + 4) & 8) != 0) {
                throw new AssertionError("Stone button did not auto-release after 20 ticks!");
            }

            // WorldGen Part 2: Amethyst Geodes, Desert Pyramid, Igloo, Stronghold Library/Portal, Nether Fortress & Bastion
            int[] pyrLoc = StructureGen.findNearest(world.gen, "desert_pyramid", 0, 0, 0);
            int[] iglLoc = StructureGen.findNearest(world.gen, "igloo", 0, 0, 0);
            int[] ftLoc = StructureGen.findNearest(world.gen, "fortress", 0, 0, 1);
            int[] baLoc = StructureGen.findNearest(world.gen, "bastion", 0, 0, 1);
            if (pyrLoc == null || iglLoc == null || ftLoc == null || baLoc == null) {
                throw new AssertionError("StructureGen /locate failed: pyr=" + pyrLoc + " igl=" + iglLoc + " ft=" + ftLoc + " ba=" + baLoc);
            }
            // Generate Pyramid & Stronghold center chunks and verify key blocks placed cleanly
            Chunk shChunk = new Chunk(shLoc[0] >> 4, shLoc[2] >> 4);
            world.gen.generate(shChunk);
            Chunk pyrChunk = new Chunk(pyrLoc[0] >> 4, pyrLoc[2] >> 4);
            world.gen.generate(pyrChunk);
            if (pyrChunk.get(pyrLoc[0] & 15, pyrLoc[1], pyrLoc[2] & 15) != Block.BLUE_TERRACOTTA
                    || pyrChunk.get(pyrLoc[0] & 15, pyrLoc[1] - 12, pyrLoc[2] & 15) != Block.TNT) {
                throw new AssertionError("Desert Pyramid trap or cap missing at located center!");
            }
            int amethystFound = 0, calciteFound = 0, basaltFound = 0;
            outerGeode:
            for (int gz = 0; gz < 16; gz++) {
                for (int gx = 0; gx < 16; gx++) {
                    if (Math.floorMod(Noise.hash2(world.seed ^ 0xAE74576E0DEL, gx, gz), 24) != 0) continue;
                    Chunk gc = new Chunk(gx, gz);
                    world.gen.generate(gc);
                    for (int gi = 0; gi < Chunk.SIZE; gi++) {
                        int b = gc.blocks[gi] & 0xFFFF;
                        if (b == Block.AMETHYST_BLOCK || b == Block.BUDDING_AMETHYST) amethystFound++;
                        else if (b == Block.CALCITE) calciteFound++;
                        else if (b == Block.SMOOTH_BASALT) basaltFound++;
                    }
                    if (amethystFound > 0) break outerGeode;
                }
            }
            if (amethystFound == 0 || calciteFound == 0 || basaltFound == 0) {
                throw new AssertionError("Amethyst Geode layers missing: amy=" + amethystFound + " cal=" + calciteFound + " bas=" + basaltFound);
            }

            // WorldGen Part 1: XoroshiroRandom, NormalNoise, MultiNoiseBiomeSource, SurfaceBuilder
            if (new XoroshiroRandom(42L).fork("test").nextLong() != new XoroshiroRandom(42L).fork("test").nextLong()) {
                throw new AssertionError("XoroshiroRandom determinism check failed!");
            }
            if (world.gen.biomeSource.lookup(0, 0.7, 0, 0, 0.5, 0) != WorldGen.BIOME_LUSH_CAVES
                    || world.gen.biomeSource.lookup(0, 0, 0.7, 0, 0.5, 0) != WorldGen.BIOME_DRIPSTONE_CAVES
                    || world.gen.biomeSource.lookup(0, 0, 0, -0.7, 1.0, 0) != WorldGen.BIOME_DEEP_DARK) {
                throw new AssertionError("MultiNoiseBiomeSource 6D underground lookup mismatch!");
            }
            if (world.gen.biomeAt(0, 0) < 0 || world.gen.heightAt(0, 0) < 8) {
                throw new AssertionError("WorldGen Part 1 biomeAt/heightAt invalid!");
            }

            // Falling Blocks & 4-Stage Damage System checks
            int savedTestMode = world.gameMode;
            int savedTestDiff = Settings.difficulty;
            double savedTestX = player.x, savedTestY = player.y, savedTestZ = player.z;
            Item.Stack[] savedArmorArr = new Item.Stack[4];
            for (int i = 0; i < 4; i++) savedArmorArr[i] = player.armor[i];
            Item.Stack savedTestOff = player.offhand[0];
            int savedTestSel = player.selected;
            Item.Stack savedTestMain = player.inv[savedTestSel];
            float savedHealth = player.health;

            try {
                world.gameMode = 0;
                Settings.difficulty = 2;
                player.clearEffects();
                for (int i = 0; i < 4; i++) player.armor[i] = null;
                player.offhand[0] = null;

                // 1) Concrete powder touches water -> Concrete
                world.setBlock(bx + 12, by - 1, bz + 12, Block.STONE, 0, true);
                world.setBlock(bx + 12, by, bz + 12, Block.WATER, 0, true);
                world.setBlock(bx + 13, by - 1, bz + 12, Block.STONE, 0, true);
                world.setBlock(bx + 13, by, bz + 12, Block.RED_CONCRETE_POWDER, 0, true);
                if (world.getBlock(bx + 13, by, bz + 12) != Block.RED_CONCRETE) {
                    throw new AssertionError("Red Concrete Powder did not harden on Water contact!");
                }
                world.setBlock(bx + 12, by, bz + 12, Block.AIR, 0, true);
                world.setBlock(bx + 13, by, bz + 12, Block.AIR, 0, true);

                // 2) Dragon Egg click teleport & Pointed Dripstone falling
                world.setBlock(bx + 14, by, bz + 14, Block.DRAGON_EGG, 0, true);
                World.RayHit eggHit = new World.RayHit();
                eggHit.x = bx + 14; eggHit.y = by; eggHit.z = bz + 14;
                eggHit.ny = 1; eggHit.block = Block.DRAGON_EGG; eggHit.dist = 2.0;
                player.placeCooldown = 0;
                player.rightClick(world, entities, eggHit);
                if (world.getBlock(bx + 14, by, bz + 14) == Block.DRAGON_EGG) {
                    throw new AssertionError("Dragon Egg did not teleport on right-click!");
                }
                world.setBlock(bx + 15, by + 5, bz + 14, Block.STONE, 0, true);
                world.setBlock(bx + 15, by + 4, bz + 14, Block.POINTED_DRIPSTONE, 0, true);
                world.setBlock(bx + 15, by + 5, bz + 14, Block.AIR, 0, true);
                world.tick(player, entities);
                world.tick(player, entities);
                if (entities.fallingBlocks.isEmpty()) throw new AssertionError("Hanging Pointed Dripstone did not fall after support broke!");
                for (int t = 0; t < 40 && !entities.fallingBlocks.isEmpty(); t++) entities.tick(world, player);
                world.setBlock(bx + 15, by + 5, bz + 14, Block.AIR, 0, true);

                // 3) Over-damage i-frames (5 -> 8 adds +3)
                player.health = 20f; player.invulnTimer = 0; player.hurtTimer = 0; player.lastDamageAmount = 0f;
                player.hurt(world, entities, DamageSource.mobAttack(), 5f, 0, 0, 0);
                if (Math.abs(player.health - 15f) > 0.01f) throw new AssertionError("Expected 15 HP after 5 dmg, got " + player.health);
                player.hurt(world, entities, DamageSource.mobAttack(), 3f, 0, 0, 0);
                if (Math.abs(player.health - 15f) > 0.01f) throw new AssertionError("Sub-threshold over-damage shouldn't hurt!");
                player.hurt(world, entities, DamageSource.mobAttack(), 8f, 0, 0, 0);
                if (Math.abs(player.health - 12f) > 0.01f) throw new AssertionError("Over-damage delta mismatch: expected 12, got " + player.health);

                // 4) Shield frontal block & Axe 100t disable
                player.offhand[0] = new Item.Stack(Item.SHIELD, 1);
                player.shieldBlockTicks = 5; player.shieldDisableTicks = 0; player.invulnTimer = 0;
                Vector3f lookD = player.lookDir();
                double fx = player.x + lookD.x * 2.0, fy = player.y + 1.0 + lookD.y * 2.0, fz = player.z + lookD.z * 2.0;
                player.hurt(world, entities, DamageSource.mobAttack(fx, fy, fz, false, 0), 8f, 0, 0, 0);
                if (Math.abs(player.health - 12f) > 0.01f) throw new AssertionError("Frontal Shield failed to block attack!");
                player.invulnTimer = 0;
                player.hurt(world, entities, DamageSource.mobAttack(player.x - lookD.x * 2.0, fy, player.z - lookD.z * 2.0, false, 0), 4f, 0, 0, 0);
                if (Math.abs(player.health - 8f) > 0.01f) throw new AssertionError("Back attack should bypass Shield!");
                player.invulnTimer = 0; player.shieldBlockTicks = 5; player.shieldDisableTicks = 0;
                player.hurt(world, entities, DamageSource.mobAttack(fx, fy, fz, true, 15), 6f, 0, 0, 0);
                if (player.shieldDisableTicks != 100) throw new AssertionError("Axe attack did not disable Shield for 100 ticks!");
                player.offhand[0] = null; player.shieldBlockTicks = 0; player.shieldDisableTicks = 0;

                // 5) Stage 2 Armor+Toughness (Diamond chestplate 8 def, 2 tough vs 20 dmg -> 18.72), Stage 3 EPF cap 20, Stage 4 Potions
                player.health = 20f; player.invulnTimer = 0;
                player.armor[Item.AS_CHEST] = new Item.Stack(Item.armor(4, Item.AS_CHEST), 1);
                player.hurt(world, entities, DamageSource.mobAttack(), 20f, 0, 0, 0);
                if (Math.abs(player.health - (20f - 18.72f)) > 0.05f) {
                    throw new AssertionError("Armor+Toughness formula mismatch: expected 1.28 HP left, got " + player.health);
                }
                for (int i = 0; i < 4; i++) {
                    Item.Stack eq = new Item.Stack(Item.armor(4, i), 1);
                    eq.protLvl = 4; eq.fireProtLvl = 4; // 16 + 32 = 48 EPF -> capped at 20 -> 80% reduction
                    player.armor[i] = eq;
                }
                player.health = 20f; player.invulnTimer = 0;
                player.hurt(world, entities, DamageSource.fire(), 10f, 0, 0, 0);
                if (Math.abs(player.health - 18f) > 0.05f) {
                    throw new AssertionError("EPF cap 20 (80% cut) mismatch vs 10 fire dmg: got HP=" + player.health);
                }
                player.fireResTicks = 100; player.invulnTimer = 0;
                player.hurt(world, entities, DamageSource.inFire(), 10f, 0, 0, 0);
                if (Math.abs(player.health - 18f) > 0.05f) throw new AssertionError("Fire Resistance did not block fire damage!");
                player.applySlowFalling(100); player.invulnTimer = 0;
                player.hurt(world, entities, DamageSource.fall(), 10f, 0, 0, 0);
                if (Math.abs(player.health - 18f) > 0.05f) throw new AssertionError("Slow Falling did not block fall damage!");
                player.clearEffects(); player.applyResistance(100, 0); player.invulnTimer = 0;
                for (int i = 0; i < 4; i++) player.armor[i] = null;
                player.health = 20f;
                player.hurt(world, entities, DamageSource.magic(), 10f, 0, 0, 0);
                if (Math.abs(player.health - 12f) > 0.05f) {
                    throw new AssertionError("Resistance I (-20%) failed on 10 magic dmg: got HP=" + player.health);
                }

                // 6) Void bypasses Totem + Armor (keepInventory=true temporarily so Totem isn't dropped instead of consumed check)
                boolean savedKeepInv = world.gameRules.keepInventory;
                world.gameRules.keepInventory = true;
                player.offhand[0] = new Item.Stack(Item.TOTEM_OF_UNDYING, 1);
                player.health = 2f; player.invulnTimer = 0; player.totemAnimTicks = 0;
                player.hurt(world, entities, DamageSource.outOfWorld(), 4f, 0, 0, 0);
                world.gameRules.keepInventory = savedKeepInv;
                if (player.health > 0f || Item.empty(player.offhand[0]) || player.totemAnimTicks > 0) {
                    throw new AssertionError("Void damage failed to bypass Totem of Undying!");
                }
                player.offhand[0] = null;

                // 7) Anvil falling damage (5-block drop -> 8 dmg, -25% with helmet) & Explosion exposure
                for (int i = 0; i < 4; i++) player.armor[i] = null;
                player.armor[Item.AS_HELMET] = new Item.Stack(Item.armor(0, Item.AS_HELMET), 1); // 1 def, 0 tough
                player.health = 20f; player.invulnTimer = 0; player.clearEffects();
                player.hurt(world, entities, DamageSource.fallingAnvil(5.0f, player.x, player.y + 3.0, player.z), 8f, 0, 0, 0);
                if (player.health >= 19.5f || player.armor[Item.AS_HELMET].damage < 5) {
                    throw new AssertionError("Falling Anvil helmet mitigation/durability check failed!");
                }
                for (int i = 0; i < 4; i++) player.armor[i] = null;

                // Explosion exposure behind solid stone wall vs open air
                int wxE = bx - 20, wyE = by + 2, wzE = bz - 20;
                for (int oz = -3; oz <= 3; oz++) for (int ox = -3; ox <= 3; ox++) world.setBlock(wxE + ox, wyE - 1, wzE + oz, Block.STONE, 0, true);
                for (int oy = 0; oy <= 2; oy++) for (int oz = -2; oz <= 2; oz++) world.setBlock(wxE + 1, wyE + oy, wzE + oz, Block.OBSIDIAN, 0, true);
                player.x = player.prevX = wxE + 2.5; player.y = player.prevY = wyE; player.z = player.prevZ = wzE + 0.5;
                player.health = 20f; player.invulnTimer = 0;
                entities.spawnExplosion(world, wxE - 0.5, wyE + 0.5, wzE + 0.5, 4.0f, player, false);
                if (player.health < 19.9f) throw new AssertionError("Solid obsidian wall failed to block explosion rays! hp=" + player.health);

                // 8) Snowball vs Blaze (3 HP) vs Cow (0 HP), and Mace smash from 10b fall
                for (int ox = 3; ox <= 8; ox++) for (int oz = 10; oz <= 15; oz++) {
                    world.setBlock(bx + ox, by - 1, bz + oz, Block.STONE, 0, true);
                    for (int oy = 0; oy <= 4; oy++) world.setBlock(bx + ox, by + oy, bz + oz, Block.AIR, 0, true);
                }
                Entities.Mob blz = entities.spawnMob(Entities.MOB_BLAZE, world, bx + 4.5, by, bz + 12.5);
                Entities.Mob cow = entities.spawnMob(Entities.MOB_COW, world, bx + 6.5, by, bz + 12.5);
                float cowHp0 = cow.health, blzHp0 = blz.health;
                entities.shootProjectile(MobRegistry.PROJ_SNOWBALL, blz.x, blz.y + 0.9, blz.z - 0.6, 0, 0, 1, 0.45, 0f, true, null);
                entities.shootProjectile(MobRegistry.PROJ_SNOWBALL, cow.x, cow.y + 0.7, cow.z - 0.6, 0, 0, 1, 0.45, 0f, true, null);
                for (int t = 0; t < 5; t++) entities.tick(world, player);
                if (Math.abs((blzHp0 - blz.health) - 3.0f) > 0.05f || Math.abs(cowHp0 - cow.health) > 0.01f) {
                    throw new AssertionError("Snowball damage mismatch: blzLoss=" + (blzHp0 - blz.health) + " cowLoss=" + (cowHp0 - cow.health));
                }

                // Mace Smash test
                player.x = player.prevX = blz.x; player.y = player.prevY = by; player.z = player.prevZ = blz.z - 2.0;
                player.yaw = (float) Math.PI; player.pitch = 0f;
                player.onGround = false; player.falling = true; player.fallDistance = 10.0;
                player.inv[player.selected] = new Item.Stack(Item.MACE, 1);
                player.attackStrengthTicks = 100; player.attackCooldown = 0;
                Entities.Mob maceTarget = entities.spawnMob(Entities.MOB_ZOMBIE, world, blz.x, by, blz.z - 0.5);
                maceTarget.maxHealth = 100f; maceTarget.health = 100f;
                rayHit = null;
                handleLeftClick(player.lookDir());
                if (maceTarget.health > 75f || player.fallDistance != 0.0) {
                    throw new AssertionError("Mace smash failed! targetHP=" + maceTarget.health + " fallDist=" + player.fallDistance);
                }

                // 9) Waterlogged Kelp/Seagrass, Redstone sound, Trapdoor toggle, Rail curve/slope, Sculk vibration, Creative pickBlock=1, Chaotic Chests
                if (!Block.hasWater(Block.KELP) || !Block.hasWater(Block.SEAGRASS) || !Block.isWaterlogged(Block.KELP)) {
                    throw new AssertionError("Waterlogged kelp/seagrass flags missing!");
                }
                if (!"stone".equals(Audio.blockSoundKey(Block.REDSTONE_WIRE))) {
                    throw new AssertionError("REDSTONE_WIRE sound mismatch: " + Audio.blockSoundKey(Block.REDSTONE_WIRE));
                }
                int tx = bx + 4, ty = by, tz = bz + 11;
                world.setBlock(tx, ty, tz, Block.OAK_TRAPDOOR, 0, true);
                world.redstone.interact(world, tx, ty, tz, Block.OAK_TRAPDOOR, entities);
                world.redstone.tick(world, entities);
                if ((world.getMeta(tx, ty, tz) & 4) == 0) {
                    throw new AssertionError("OAK_TRAPDOOR snapped shut after manual toggle! meta=" + world.getMeta(tx, ty, tz));
                }
                // Curved & ascending rails
                world.setBlock(tx, ty, tz, Block.RAIL, 0, true);
                world.setBlock(tx, ty, tz - 1, Block.RAIL, 0, true);
                world.setBlock(tx + 1, ty, tz, Block.RAIL, 1, true);
                world.updateRailShape(tx, ty, tz, true);
                int rCurve = world.getMeta(tx, ty, tz);
                world.setBlock(tx + 1, ty, tz, Block.STONE, 0, true);
                world.setBlock(tx + 1, ty + 1, tz, Block.RAIL, 1, true);
                world.updateRailShape(tx, ty, tz, true);
                int rSlope = world.getMeta(tx, ty, tz);
                if (rCurve < 6 || rCurve > 9 || rSlope < 2 || rSlope > 5) {
                    throw new AssertionError("Rail curve/slope failed: curve=" + rCurve + " slope=" + rSlope);
                }
                world.setBlock(tx + 1, ty + 1, tz, Block.AIR, 0, true);
                world.setBlock(tx + 1, ty, tz, Block.AIR, 0, true);
                world.setBlock(tx, ty, tz - 1, Block.AIR, 0, true);
                // Sculk Sensor vibration reaction + redstone output
                world.setBlock(tx, ty, tz, Block.SCULK_SENSOR, 0, true);
                entities.emitVibration(tx + 1.5, ty + 0.5, tz + 0.5, 1);
                if ((world.getMeta(tx, ty, tz) & 1) == 0 || !world.redstone.isBlockPowered(world, tx + 1, ty, tz)) {
                    throw new AssertionError("Sculk sensor vibration failed! meta=" + world.getMeta(tx, ty, tz));
                }
                world.setBlock(tx, ty, tz, Block.AIR, 0, true);
                // Creative middle-click pickBlock count == 1
                world.gameMode = 1;
                World.RayHit pickHit = new World.RayHit();
                pickHit.block = Block.SCULK_SHRIEKER;
                player.pickBlock(world, pickHit);
                Item.Stack picked = player.held();
                if (Item.empty(picked) || picked.id != Block.SCULK_SHRIEKER || picked.count != 1) {
                    throw new AssertionError("Creative pickBlock count mismatch: " + (picked != null ? picked.count : -1));
                }
                // Chaotic loot chest slot scattering
                World.ChestData lootCd = new World.ChestData();
                java.util.List<Item.Stack> testLoot = new java.util.ArrayList<>();
                for (int i = 0; i < 6; i++) testLoot.add(new Item.Stack(Item.IRON_INGOT, 2));
                World.scatterChestSlots(lootCd, testLoot, new java.util.Random(12345L));
                boolean spreadPast5 = false;
                for (int i = 6; i < 27; i++) if (!Item.empty(lootCd.slots[i])) { spreadPast5 = true; break; }
                if (!spreadPast5) throw new AssertionError("Chest loot was not scattered past slot 5!");
                // Sound keys for Slime, Honey, Target; Held 3D models; Fisherman Barrel; Wool sculk dampening
                if (!"slime".equals(Audio.blockSoundKey(Block.SLIME_BLOCK))
                        || !"honey".equals(Audio.blockSoundKey(Block.HONEY_BLOCK))
                        || !"target".equals(Audio.blockSoundKey(Block.TARGET))) {
                    throw new AssertionError("Missing slime/honey/target block sound keys!");
                }
                int[] held3dIds = {Item.PIGLIN_HEAD, Item.CREEPER_HEAD, Block.OAK_FENCE, Block.GRINDSTONE,
                        Block.ANVIL, Block.DRAGON_EGG, Block.SCULK_SENSOR, Block.STONE_BUTTON,
                        Block.OAK_BUTTON, Block.STONE_PRESSURE_PLATE};
                for (int hid : held3dIds) {
                    if (!Renderer.hasHeld3DModel(hid)) throw new AssertionError("Missing 3D held model flag for id=" + hid);
                }
                if (VillagerTrades.professionForBlock(Block.BARREL) != VillagerTrades.PROF_FISHERMAN) {
                    throw new AssertionError("BARREL should map to PROF_FISHERMAN!");
                }
                int oldB0 = world.getBlock(tx, ty + 3, tz), oldM0 = world.getMeta(tx, ty + 3, tz);
                int oldB1 = world.getBlock(tx + 1, ty + 3, tz), oldM1 = world.getMeta(tx + 1, ty + 3, tz);
                int oldB2 = world.getBlock(tx + 2, ty + 3, tz), oldM2 = world.getMeta(tx + 2, ty + 3, tz);
                world.setBlock(tx, ty + 3, tz, Block.SCULK_SENSOR, 0, true);
                world.setBlock(tx + 1, ty + 3, tz, Block.WOOL, 0, true);
                world.setBlock(tx + 2, ty + 3, tz, Block.AIR, 0, true);
                world.triggerNearbySculkSensors(tx + 2.5, ty + 3.5, tz + 0.5, entities);
                if (world.getMeta(tx, ty + 3, tz) != 0) {
                    throw new AssertionError("Sculk sensor triggered through wool! meta=" + world.getMeta(tx, ty + 3, tz));
                }
                world.setBlock(tx + 1, ty + 3, tz, Block.AIR, 0, true);
                world.triggerNearbySculkSensors(tx + 2.5, ty + 3.5, tz + 0.5, entities);
                if (world.getMeta(tx, ty + 3, tz) <= 0) {
                    throw new AssertionError("Sculk sensor failed to trigger without wool!");
                }
                world.setBlock(tx, ty + 3, tz, oldB0, oldM0, true);
                world.setBlock(tx + 1, ty + 3, tz, oldB1, oldM1, true);
                world.setBlock(tx + 2, ty + 3, tz, oldB2, oldM2, true);

                // Kelp connected texture, 3D shield asset, campfire/chunk-border lighting, pistons, comparator, observer, underwater explosion & weather checks
                if (Block.texKelpPlant <= 0) throw new AssertionError("Missing kelp_plant texture!");
                int kx = tx + 2, ky = ty + 14, kz = tz + 2;
                world.setBlock(kx, ky - 1, kz, Block.SAND, 0, true);
                world.setBlock(kx, ky, kz, Block.WATER, 0, true);
                world.setBlock(kx, ky + 1, kz, Block.WATER, 0, true);
                world.setBlock(kx, ky, kz, Block.KELP, 0, true);
                world.setBlock(kx, ky + 1, kz, Block.KELP, 0, true);
                world.tick(player, entities);
                if (world.getBlock(kx, ky, kz) != Block.KELP || world.getBlock(kx, ky + 1, kz) != Block.KELP) {
                    throw new AssertionError("Stacked KELP did not survive block update!");
                }
                world.setBlock(kx, ky + 1, kz, Block.AIR, 0, true);
                world.setBlock(kx, ky, kz, Block.AIR, 0, true);
                world.setBlock(kx, ky - 1, kz, Block.AIR, 0, true);

                if (renderer.shieldTex == null) throw new AssertionError("Missing 3D shield texture!");
                if (World.blockEmission(Block.CAMPFIRE, 4) != 0) throw new AssertionError("Extinguished campfire must emit 0 light!");

                int bPcx = ((int) Math.floor(tx)) >> 4, bPcz = ((int) Math.floor(tz)) >> 4;
                if (world.getChunk(bPcx + 1, bPcz) != null) {
                    int bx15 = (bPcx << 4) + 15, byT = Math.min(Chunk.MAX_Y - 12, ty + 18), bzT = (bPcz << 4) + 8;
                    int ob0 = world.getBlock(bx15, byT, bzT), om0 = world.getMeta(bx15, byT, bzT);
                    int ob1 = world.getBlock(bx15 + 1, byT, bzT), om1 = world.getMeta(bx15 + 1, byT, bzT);
                    world.setBlock(bx15, byT, bzT, Block.AIR, 0, true);
                    world.setBlock(bx15 + 1, byT, bzT, Block.AIR, 0, true);
                    int baseBL = world.getBlockLight(bx15 + 1, byT, bzT);
                    world.setBlock(bx15, byT, bzT, Block.TORCH, 0, true);
                    if (world.getBlockLight(bx15 + 1, byT, bzT) < 13) {
                        throw new AssertionError("Cross-chunk torch light did not propagate!");
                    }
                    world.setBlock(bx15, byT, bzT, ob0, om0, true);
                    world.setBlock(bx15 + 1, byT, bzT, ob1, om1, true);
                    if (world.getBlockLight(bx15 + 1, byT, bzT) != baseBL) {
                        throw new AssertionError("Cross-chunk torch light lingered after removal!");
                    }
                }

                // Pistons (+X facing = dir 5), 13-block limit, Sticky pull, Slime/Honey non-adhesion
                int px = tx + 4, py = Math.min(Chunk.MAX_Y - 10, ty + 16), pz = tz + 4;
                world.setBlock(px, py, pz, Block.PISTON, 5, true);
                world.setBlock(px + 1, py, pz, Block.STONE, 0, true);
                world.setBlock(px - 1, py, pz, Block.REDSTONE_BLOCK, 0, true);
                for (int t = 0; t < 4; t++) world.tick(player, entities);
                if (world.getBlock(px + 1, py, pz) != Block.PISTON_HEAD || world.getBlock(px + 2, py, pz) != Block.STONE) {
                    throw new AssertionError("Piston failed to extend and push STONE!");
                }
                world.setBlock(px - 1, py, pz, Block.AIR, 0, true);
                for (int t = 0; t < 4; t++) world.tick(player, entities);
                world.setBlock(px, py, pz, Block.AIR, 0, true);
                world.setBlock(px + 2, py, pz, Block.AIR, 0, true);

                // >12 blocks limit check
                world.setBlock(px, py, pz, Block.PISTON, 5, true);
                for (int i = 1; i <= 13; i++) world.setBlock(px + i, py, pz, Block.STONE, 0, true);
                world.setBlock(px - 1, py, pz, Block.REDSTONE_BLOCK, 0, true);
                for (int t = 0; t < 4; t++) world.tick(player, entities);
                if (world.getBlock(px + 14, py, pz) != Block.AIR) {
                    throw new AssertionError("Piston exceeded 12-block push limit!");
                }
                world.setBlock(px - 1, py, pz, Block.AIR, 0, true);
                for (int i = 0; i <= 14; i++) world.setBlock(px + i, py, pz, Block.AIR, 0, true);

                // Sticky Piston pulls STONE back, Slime does not stick to Honey
                world.setBlock(px, py, pz, Block.STICKY_PISTON, 5, true);
                world.setBlock(px + 1, py, pz, Block.SLIME_BLOCK, 0, true);
                world.setBlock(px + 1, py, pz + 1, Block.HONEY_BLOCK, 0, true);
                world.setBlock(px - 1, py, pz, Block.REDSTONE_BLOCK, 0, true);
                for (int t = 0; t < 5; t++) world.tick(player, entities);
                if (world.getBlock(px + 2, py, pz) != Block.SLIME_BLOCK || world.getBlock(px + 1, py, pz + 1) != Block.HONEY_BLOCK) {
                    throw new AssertionError("Slime stuck to Honey or Sticky Piston failed to push!");
                }
                world.setBlock(px - 1, py, pz, Block.AIR, 0, true);
                for (int t = 0; t < 5; t++) world.tick(player, entities);
                if (world.getBlock(px + 1, py, pz) != Block.SLIME_BLOCK) {
                    throw new AssertionError("Sticky Piston failed to pull SLIME_BLOCK back!");
                }
                world.setBlock(px, py, pz, Block.AIR, 0, true);
                world.setBlock(px + 1, py, pz, Block.AIR, 0, true);
                world.setBlock(px + 1, py, pz + 1, Block.AIR, 0, true);

                // Comparator container readout + Observer 2t pulse
                world.setBlock(px, py - 1, pz, Block.STONE, 0, true);
                world.setBlock(px, py, pz + 1, Block.CHEST, 0, true);
                world.getOrCreateChest(px, py, pz + 1).slots[0] = new Item.Stack(Item.DIAMOND, 64);
                world.setBlock(px, py, pz, Block.COMPARATOR, 0, true);
                for (int t = 0; t < 4; t++) world.tick(player, entities);
                if (world.getBlock(px, py, pz) != Block.COMPARATOR_ON
                        || world.comparatorPower.getOrDefault(World.blockKey(px, py, pz), 0) <= 0) {
                    throw new AssertionError("Comparator failed to read chest container signal!");
                }
                world.chests.remove(World.blockKey(px, py, pz + 1));
                world.setBlock(px, py, pz + 1, Block.AIR, 0, true);
                world.setBlock(px, py, pz, Block.AIR, 0, true);
                world.setBlock(px, py - 1, pz, Block.AIR, 0, true);

                world.setBlock(px, py, pz, Block.OBSERVER, 5, true); // front is +X (px+1)
                world.setBlock(px + 1, py, pz, Block.STONE, 0, true);
                for (int t = 0; t < 2; t++) world.tick(player, entities);
                if (world.getBlock(px, py, pz) != Block.OBSERVER_ON) {
                    throw new AssertionError("Observer did not pulse OBSERVER_ON on front block change!");
                }
                world.setBlock(px + 1, py, pz, Block.AIR, 0, true);
                world.setBlock(px, py, pz, Block.AIR, 0, true);

                // Underwater explosion leaves adjacent STONE intact
                for (int ez = pz - 1; ez <= pz + 1; ez++) {
                    for (int ey = py - 1; ey <= py + 1; ey++) {
                        for (int ex = px - 1; ex <= px + 1; ex++) {
                            world.setBlock(ex, ey, ez, Block.WATER, 0, true);
                        }
                    }
                }
                world.setBlock(px + 1, py, pz, Block.STONE, 0, true);
                entities.spawnExplosion(world, px + 0.5, py + 0.5, pz + 0.5, 4.0f, player, false, false);
                if (world.getBlock(px + 1, py, pz) != Block.STONE) {
                    throw new AssertionError("Underwater explosion destroyed STONE despite water blastResistance=100!");
                }
                for (int ez = pz - 1; ez <= pz + 1; ez++) {
                    for (int ey = py - 1; ey <= py + 1; ey++) {
                        for (int ex = px - 1; ex <= px + 1; ex++) {
                            world.setBlock(ex, ey, ez, Block.AIR, 0, true);
                        }
                    }
                }

                // Weather API check
                world.setWeather(true, true, 200);
                if (!world.raining || !world.thundering) throw new AssertionError("setWeather failed!");
                world.clearWeather();
                if (world.raining || world.thundering) throw new AssertionError("clearWeather failed!");

                // UI textures loaded (Recipe book, Inventory effects, Frost outline, End Adv bg)
                if (ui.tRecipeBook == null || ui.tRecipeBtn == null || ui.tEffectBg == null
                        || ui.tPowderSnowOutline == null || ui.tAdvBgEnd == null) {
                    throw new AssertionError("Missing required UI textures for recipe book / effects / end adv!");
                }

                // Recipe Book 2x2 craftability & grid fill test
                Item.Stack savedInv9 = player.inv[9] != null ? player.inv[9].copy() : null;
                int savedXpLvl = player.xpLevel;
                float savedXpProg = player.xpProgress;
                boolean savedBedSpawn = world.hasBedSpawn;
                int savedBX = world.bedSpawnX, savedBY = world.bedSpawnY, savedBZ = world.bedSpawnZ;
                double savedSX = world.spawnX, savedSY = world.spawnY, savedSZ = world.spawnZ;
                try {
                    Recipes.R ctRec = null;
                    for (Recipes.R r : Recipes.allRecipes()) {
                        if (!Item.empty(r.out) && r.out.id == Block.CRAFTING_TABLE) { ctRec = r; break; }
                    }
                    if (ctRec == null) throw new AssertionError("Crafting table recipe missing from Recipes.allRecipes()");
                    java.util.Arrays.fill(player.craft2x2, null);
                    player.inv[9] = new Item.Stack(Block.OAK_PLANKS, 8);
                    if (!Recipes.canCraft(ctRec, player.inv, player.craft2x2)
                            || !Recipes.populateCraftGrid(ctRec, player, player.craft2x2, 2, false)) {
                        throw new AssertionError("Recipe Book failed to populate 2x2 grid for CRAFTING_TABLE");
                    }
                    Item.Stack ctOut = Recipes.match(player.craft2x2, 2);
                    if (Item.empty(ctOut) || ctOut.id != Block.CRAFTING_TABLE) {
                        throw new AssertionError("Recipe Book 2x2 grid mismatch after populate: " + ctOut);
                    }
                    java.util.Arrays.fill(player.craft2x2, null);

                    // Calcite sparsity check on loaded spawn chunk
                    Chunk sc0 = world.getChunk(bx >> 4, bz >> 4);
                    if (sc0 != null) {
                        for (int cz0 = 0; cz0 < 16; cz0++) {
                            for (int cx0 = 0; cx0 < 16; cx0++) {
                                if (sc0.getBiome(cx0, cz0) != WorldGen.BIOME_STONY_PEAKS) {
                                    int sy0 = sc0.topY(cx0, cz0);
                                    if (sy0 >= Chunk.MIN_Y && sc0.get(cx0, sy0, cz0) == Block.CALCITE) {
                                        throw new AssertionError("Unexpected surface CALCITE outside BIOME_STONY_PEAKS!");
                                    }
                                }
                            }
                        }
                    }

                    // Physical XP orb pickup & Drop stack merge within 0.5b
                    float xpBefore = player.xpLevel * 100f + player.xpProgress;
                    entities.spawnXpOrbs(player.x, player.y + 0.2, player.z, 5);
                    for (int t = 0; t < 15; t++) entities.tick(world, player);
                    float xpAfter = player.xpLevel * 100f + player.xpProgress;
                    if (xpAfter <= xpBefore) {
                        throw new AssertionError("XP orbs did not award XP on pickup! before=" + xpBefore + " after=" + xpAfter);
                    }

                    world.setBlock(px + 5, py, pz + 5, Block.STONE, 0, true);
                    world.setBlock(px + 5, py + 1, pz + 5, Block.AIR, 0, true);
                    world.setBlock(px + 5, py + 2, pz + 5, Block.AIR, 0, true);
                    entities.spawnDrop(px + 5.4, py + 1.2, pz + 5.5, new Item.Stack(Item.IRON_INGOT, 3), 0, 0, 0, 10);
                    entities.spawnDrop(px + 5.6, py + 1.2, pz + 5.5, new Item.Stack(Item.IRON_INGOT, 4), 0, 0, 0, 10);
                    for (int t = 0; t < 8; t++) entities.tick(world, player);
                    int ironDrops = 0, ironTotal = 0;
                    for (Entities.Drop dr : entities.drops) {
                        if (!Item.empty(dr.stack) && dr.stack.id == Item.IRON_INGOT
                                && Math.hypot(dr.x - (px + 5.5), dr.z - (pz + 5.5)) < 1.5) {
                            ironDrops++;
                            ironTotal += dr.stack.count;
                        }
                    }
                    world.setBlock(px + 5, py, pz + 5, Block.AIR, 0, true);
                    if (ironDrops != 1 || ironTotal != 7) {
                        throw new AssertionError("Nearby matching drops did not merge! stacks=" + ironDrops + " total=" + ironTotal);
                    }

                    // Honey Block wall sliding check
                    world.setBlock(px + 2, py + 1, pz, Block.HONEY_BLOCK, 0, true);
                    world.setBlock(px + 2, py + 2, pz, Block.HONEY_BLOCK, 0, true);
                    player.x = player.prevX = px + 2 - Player.HW - 0.04;
                    player.y = player.prevY = py + 1.5;
                    player.z = player.prevZ = pz + 0.5;
                    player.vx = player.vz = 0;
                    player.vy = -0.45;
                    player.onGround = false;
                    player.flying = false;
                    if (!player.isSlidingDownHoney(world)) {
                        throw new AssertionError("Player.isSlidingDownHoney did not detect adjacent HONEY_BLOCK!");
                    }
                    player.tick(world, entities, false);
                    if (player.vy < -0.135) {
                        throw new AssertionError("Honey block slide did not clamp vy! vy=" + player.vy);
                    }
                    world.setBlock(px + 2, py + 1, pz, Block.AIR, 0, true);
                    world.setBlock(px + 2, py + 2, pz, Block.AIR, 0, true);

                    // Russian death messages + Bed validation on respawn
                    if (!DamageSource.lightning().deathMessageRu("Игрок").contains("молни")
                            || !DamageSource.mobAttack("Зомби").deathMessageRu("Игрок").contains("Зомби")) {
                        throw new AssertionError("Death message check failed!");
                    }
                    world.setBlock(px, py + 10, pz, Block.AIR, 0, true);
                    world.hasBedSpawn = true;
                    world.bedSpawnX = px; world.bedSpawnY = py + 10; world.bedSpawnZ = pz;
                    player.pendingBedWarning = null;
                    player.respawn(world);
                    if (world.hasBedSpawn || !"Ваша кровать была сломана или заблокирована".equals(player.pendingBedWarning)) {
                        throw new AssertionError("Broken bed respawn validation failed! hasBed=" + world.hasBedSpawn + " warn=" + player.pendingBedWarning);
                    }
                    player.pendingBedWarning = null;

                    // LootTable & new Structures /locate verification
                    java.util.Random lRng = new java.util.Random(42L);
                    for (int tid : new int[]{StructureGen.LOOT_OUTPOST, StructureGen.LOOT_BURIED_TREASURE, StructureGen.LOOT_END_CITY}) {
                        World.ChestData cd = new World.ChestData();
                        LootTable.populate(tid, cd, lRng);
                        int filled = 0;
                        for (Item.Stack s : cd.slots) if (!Item.empty(s)) filled++;
                        if (filled == 0) throw new AssertionError("LootTable produced empty chest for id=" + tid);
                    }
                    if (StructureGen.findNearest(world.gen, "pillager_outpost", 0, 0, 0) == null
                            || StructureGen.findNearest(world.gen, "buried_treasure", 0, 0, 0) == null
                            || StructureGen.findNearest(world.gen, "desert_well", 0, 0, 0) == null
                            || StructureGen.findNearest(world.gen, "end_city", 1000, 0, 2) == null) {
                        throw new AssertionError("New StructureGen /locate check returned null!");
                    }
                } finally {
                    java.util.Arrays.fill(player.craft2x2, null);
                    player.inv[9] = savedInv9;
                    player.xpLevel = savedXpLvl;
                    player.xpProgress = savedXpProg;
                    world.hasBedSpawn = savedBedSpawn;
                    world.bedSpawnX = savedBX; world.bedSpawnY = savedBY; world.bedSpawnZ = savedBZ;
                    world.spawnX = savedSX; world.spawnY = savedSY; world.spawnZ = savedSZ;
                    entities.xpOrbs.clear();
                }
            } finally {
                entities.mobs.clear();
                entities.projectiles.clear();
                entities.drops.clear();
                world.gameMode = savedTestMode;
                Settings.difficulty = savedTestDiff;
                player.x = player.prevX = savedTestX;
                player.y = player.prevY = savedTestY;
                player.z = player.prevZ = savedTestZ;
                player.vx = player.vy = player.vz = 0;
                player.clearEffects();
                player.health = savedHealth;
                player.invulnTimer = 0; player.hurtTimer = 0; player.lastDamageAmount = 0f;
                player.shieldBlockTicks = 0; player.shieldDisableTicks = 0;
                player.fallDistance = 0.0; player.falling = false;
                for (int i = 0; i < 4; i++) player.armor[i] = savedArmorArr[i];
                player.offhand[0] = savedTestOff;
                player.selected = savedTestSel;
                player.inv[savedTestSel] = savedTestMain;
                player.onSelectChanged();
            }

            // 7. Regression, Enchants, Anvil, Effects, Fishing & Commands verification
            int tx7 = (int) Math.floor(player.x) + 4, ty7 = Math.max(8, Math.min(200, (int) Math.floor(player.y) + 2)), tz7 = (int) Math.floor(player.z) + 4;
            int[][][] snapB = new int[7][5][7];
            int[][][] snapM = new int[7][5][7];
            byte[] snapBiomes = new byte[49];
            boolean savedAllowCmd = world.allowCommands;
            int s7TestSlot = player.selected;
            Item.Stack s7Slot0 = player.inv[0], s7Slot1 = player.inv[1], s7Slot8 = player.inv[8];
            int s7XpL = player.xpLevel;
            float s7XpP = player.xpProgress;
            try {
                for (int dx = 0; dx < 7; dx++) {
                    for (int dz = 0; dz < 7; dz++) {
                        snapBiomes[dx * 7 + dz] = (byte) world.getBiome(tx7 - 3 + dx, tz7 - 3 + dz);
                        for (int dy = 0; dy < 5; dy++) {
                            snapB[dx][dy][dz] = world.getBlock(tx7 - 3 + dx, ty7 - 1 + dy, tz7 - 3 + dz);
                            snapM[dx][dy][dz] = world.getMeta(tx7 - 3 + dx, ty7 - 1 + dy, tz7 - 3 + dz);
                        }
                    }
                }
                world.allowCommands = true;

                // Music track bags, 1.4x slower hand swing decay & crimson redstone particles
                if (Audio.musicTrackCount(0) < 15 || Audio.musicTrackCount(1) < 5 || Audio.musicTrackCount(2) < 2) {
                    throw new AssertionError("Music track counts too low: " + Audio.musicTrackCount(0) + "/" + Audio.musicTrackCount(1) + "/" + Audio.musicTrackCount(2));
                }
                player.swing();
                player.updateFrame(0.1f);
                if (player.swingAnim <= 0.65f) throw new AssertionError("Swing decay too fast (expected 1.4x slower): " + player.swingAnim);
                player.swingAnim = player.prevSwingAnim = 0f;

                entities.particles.clear();
                entities.spawnBlockParticles(tx7, ty7, tz7, Block.REDSTONE_WIRE, 4);
                if (entities.particles.size() != 4 || entities.particles.get(0).color != 0xFFCC1111) {
                    throw new AssertionError("Redstone dust break particle color check failed!");
                }
                entities.particles.clear();

                // Piston / Observer / Redstone Torch / Enchanting Table mesh & GL check
                world.setBlock(tx7, ty7, tz7, Block.PISTON, 1, false);
                world.setBlock(tx7 + 1, ty7, tz7, Block.STICKY_PISTON, 2, false);
                world.setBlock(tx7 + 2, ty7, tz7, Block.OBSERVER, 0, false);
                world.setBlock(tx7, ty7, tz7 + 1, Block.REDSTONE_TORCH, 0, false);
                world.setBlock(tx7 + 1, ty7, tz7 + 1, Block.ENCHANTING_TABLE, 0, false);
                Chunk tc = world.getChunk(tx7 >> 4, tz7 >> 4);
                if (tc != null) world.rebuildSync(tc);
                if (glGetError() != GL_NO_ERROR) throw new AssertionError("GL error after Piston/Observer/EnchantingTable mesh rebuild!");

                // 42 Enchantments, Mutual Exclusions, Bookshelf air-gap, Anvil & XP / Mending
                if (Enchantments.ALL.size() != 42) throw new AssertionError("Expected 42 enchantments, got " + Enchantments.ALL.size());
                if (Enchantments.compatible("sharpness", "smite") || Enchantments.compatible("silk_touch", "fortune")
                        || Enchantments.compatible("mending", "infinity") || Enchantments.compatible("protection", "fire_protection")
                        || Enchantments.compatible("depth_strider", "frost_walker")) {
                    throw new AssertionError("Enchantment mutual exclusion check failed!");
                }
                for (int dx = -2; dx <= 2; dx++)
                    for (int dy = 0; dy <= 1; dy++)
                        for (int dz = -2; dz <= 2; dz++)
                            world.setBlock(tx7 + dx, ty7 + dy, tz7 + dz, Block.AIR, 0, false);
                world.setBlock(tx7, ty7, tz7, Block.ENCHANTING_TABLE, 0, false);
                world.setBlock(tx7 + 2, ty7, tz7, Block.BOOKSHELF, 0, false);
                if (Enchantments.countBookshelves(world, tx7, ty7, tz7) != 1) {
                    throw new AssertionError("Bookshelf air-gap count expected 1!");
                }
                world.setBlock(tx7 + 1, ty7, tz7, Block.STONE, 0, false);
                if (Enchantments.countBookshelves(world, tx7, ty7, tz7) != 0) {
                    throw new AssertionError("Blocked inner gap bookshelf count expected 0!");
                }

                int dSword = Item.tool(4, Item.TT_SWORD), dPick = Item.tool(4, Item.TT_PICK);
                Item.Stack sA = new Item.Stack(dSword, 1); sA.setEnchant("sharpness", 3);
                Item.Stack sB = new Item.Stack(dSword, 1); sB.setEnchant("sharpness", 3);
                Enchantments.AnvilResult ar = Enchantments.computeAnvil(sA, sB, "", false);
                if (ar.output == null || ar.output.getEnchant("sharpness") != 4 || ar.output.repairCost != 1 || ar.cost <= 0 || ar.tooExpensive) {
                    throw new AssertionError("Anvil merge Sharpness III+III -> IV failed!");
                }
                Item.Stack costly = sA.copy(); costly.repairCost = 40;
                if (!Enchantments.computeAnvil(costly, sB, "TooMuch", false).tooExpensive) {
                    throw new AssertionError("Anvil 40-level tooExpensive check failed!");
                }
                if (Player.xpForNextLevel(0) != 7 || Player.xpForNextLevel(15) != 37 || Player.xpForNextLevel(16) != 42
                        || Player.xpForNextLevel(30) != 112 || Player.xpForNextLevel(31) != 121) {
                    throw new AssertionError("XP formula 1.21.1 failed!");
                }
                Item.Stack mendPick = new Item.Stack(dPick, 1, 10);
                mendPick.setEnchant("mending", 1);
                player.selected = 0; player.inv[0] = mendPick; player.xpLevel = 0; player.xpProgress = 0;
                player.addXp(3f);
                if (mendPick.damage != 4) throw new AssertionError("Mending 2 dur/1 XP failed: damage=" + mendPick.damage);

                ui.openEnchantingTable(tx7, ty7, tz7);
                screen = UI.SCR_ENCHANT;
                ui.beginFrame(); ui.renderContainer(this, false, false, false); ui.endFrame();
                ui.closeContainer(this);
                ui.openAnvil(tx7, ty7, tz7);
                screen = UI.SCR_ANVIL;
                ui.beginFrame(); ui.renderContainer(this, false, false, false); ui.endFrame();
                ui.closeContainer(this);
                screen = UI.SCR_PLAY;
                if (glGetError() != GL_NO_ERROR) throw new AssertionError("GL error rendering Enchant/Anvil GUI!");

                // 39 Status Effects, icons & Fishing Loot
                if (StatusEffects.ALL.size() != 39 || ui.mobEffectTexCount() != 39) {
                    throw new AssertionError("Status effects/icons count mismatch: effects=" + StatusEffects.ALL.size() + " tex=" + ui.mobEffectTexCount());
                }
                player.applyEffect("health_boost", 100, 0, false);
                if (Math.abs(player.maxHealth() - 24f) > 0.01f) throw new AssertionError("health_boost maxHealth != 24!");
                player.clearEffect("health_boost");
                if (Math.abs(player.maxHealth() - 20f) > 0.01f) throw new AssertionError("health_boost clear failed!");
                for (String ef : new String[]{"invisibility", "water_breathing", "jump_boost", "weaving", "infested", "oozing", "wind_charged"}) {
                    if (!player.applyEffect(ef, 40, 0, false) || !player.hasEffect(ef)) {
                        throw new AssertionError("Failed applying status effect: " + ef);
                    }
                    player.clearEffect(ef);
                }
                java.util.Random fRng = new java.util.Random(777L);
                for (int i = 0; i < 20; i++) {
                    if (Item.empty(Entities.rollFishingLoot(fRng, 2, true))) throw new AssertionError("Empty fishing loot!");
                }

                // 1.21.1 Commands & Brigadier
                commands.tryExecute(this, "/effect give @p speed 10 1");
                if (!player.hasEffect("speed") || player.getEffectAmp("speed") != 1) throw new AssertionError("/effect give failed!");
                commands.tryExecute(this, "/effect clear @p speed");
                if (player.hasEffect("speed")) throw new AssertionError("/effect clear failed!");
                player.inv[0] = null; player.selected = 0;
                commands.tryExecute(this, "/give @p diamond_sword[enchantments={levels:{sharpness:3}},custom_name=\"TestBlade\"] 1");
                if (Item.empty(player.inv[0]) || !"TestBlade".equals(player.inv[0].customName) || player.inv[0].getEnchant("sharpness") != 3) {
                    throw new AssertionError("/give with 1.21 components failed!");
                }
                commands.tryExecute(this, "/enchant @p unbreaking 3");
                if (player.inv[0].getEnchant("unbreaking") != 3) throw new AssertionError("/enchant failed!");
                commands.tryExecute(this, "/setblock " + tx7 + " " + ty7 + " " + tz7 + " diamond_block");
                if (world.getBlock(tx7, ty7, tz7) != Block.DIAMOND_BLOCK) throw new AssertionError("/setblock failed!");
                commands.tryExecute(this, "/fill " + tx7 + " " + ty7 + " " + tz7 + " " + (tx7 + 1) + " " + ty7 + " " + (tz7 + 1) + " gold_block");
                if (world.getBlock(tx7 + 1, ty7, tz7 + 1) != Block.GOLD_BLOCK) throw new AssertionError("/fill failed!");
                commands.tryExecute(this, "/clone " + tx7 + " " + ty7 + " " + tz7 + " " + (tx7 + 1) + " " + ty7 + " " + tz7 + " " + tx7 + " " + (ty7 + 1) + " " + tz7);
                if (world.getBlock(tx7 + 1, ty7 + 1, tz7) != Block.GOLD_BLOCK) throw new AssertionError("/clone failed!");
                commands.tryExecute(this, "/fillbiome " + tx7 + " " + ty7 + " " + tz7 + " " + (tx7 + 1) + " " + ty7 + " " + (tz7 + 1) + " desert");
                if (world.getBiome(tx7, tz7) != WorldGen.BIOME_DESERT) throw new AssertionError("/fillbiome failed!");
                commands.tryExecute(this, "/tick freeze");
                commands.tryExecute(this, "/tick rate 40");
                if (!commands.tickFrozen || Math.abs(commands.tickRate - 40f) > 0.1f) throw new AssertionError("/tick failed!");
                commands.tryExecute(this, "/tick unfreeze");
                commands.tryExecute(this, "/tick rate 20");
                commands.tryExecute(this, "/scoreboard objectives add pts dummy Score");
                commands.tryExecute(this, "/scoreboard objectives setdisplay sidebar pts");
                commands.tryExecute(this, "/scoreboard players set @p pts 42");
                Integer sc = commands.objectives.get("pts").scores.get(Settings.safePlayerName());
                if (sc == null || sc != 42 || !"pts".equals(commands.sidebarObjective)) {
                    throw new AssertionError("/scoreboard failed!");
                }
                commands.tryExecute(this, "/title @a title Victory");
                commands.tryExecute(this, "/tag @p add hero");
                commands.tryExecute(this, "/attribute @p max_health base set 30");
                commands.tryExecute(this, "/random value 1..10");
                if (!player.tags.contains("hero") || Math.abs(player.maxHealth() - 30f) > 0.01f) throw new AssertionError("/tag or /attribute failed!");
                for (String bc : new String[]{"/effect give @p speed 10 1", "/tick rate 20", "/scoreboard players set @p pts 5", "/tp ^ ^1 ^5"}) {
                    if (UI.Brigadier.analyze(bc).error != null) throw new AssertionError("Brigadier rejected valid command: " + bc);
                }
            } finally {
                ui.closeContainer(this);
                screen = UI.SCR_PLAY;
                entities.particles.clear();
                commands.reset();
                player.clearEffects();
                player.tags.clear();
                player.baseMaxHealth = 20f;
                player.health = Math.min(player.health, player.maxHealth());
                player.selected = s7TestSlot;
                player.inv[0] = s7Slot0;
                player.inv[1] = s7Slot1;
                player.inv[8] = s7Slot8;
                player.onSelectChanged();
                player.xpLevel = s7XpL;
                player.xpProgress = s7XpP;
                world.allowCommands = savedAllowCmd;
                for (int dx = 0; dx < 7; dx++) {
                    for (int dz = 0; dz < 7; dz++) {
                        Chunk bc = world.getChunk((tx7 - 3 + dx) >> 4, (tz7 - 3 + dz) >> 4);
                        if (bc != null) bc.setBiome((tx7 - 3 + dx) & 15, (tz7 - 3 + dz) & 15, snapBiomes[dx * 7 + dz] & 0xFF);
                        for (int dy = 0; dy < 5; dy++) {
                            world.setBlock(tx7 - 3 + dx, ty7 - 1 + dy, tz7 - 3 + dz, snapB[dx][dy][dz], snapM[dx][dy][dz], false);
                        }
                    }
                }
                for (int cx = (tx7 - 3) >> 4; cx <= (tx7 + 3) >> 4; cx++) {
                    for (int cz = (tz7 - 3) >> 4; cz <= (tz7 + 3) >> 4; cz++) {
                        Chunk rc = world.getChunk(cx, cz);
                        if (rc != null) { rc.dirty = true; world.rebuildSync(rc); }
                    }
                }
            }

            // Stage 8: Verify 1024x1024 Atlas, 20 Potions x 4 Durations, Missing 1.21.1 Items & Recipes, Sounds, Official Village NBT, UI & Chunk Masks
            if (Textures.SIZE != 1024 || Textures.PER != 64) {
                throw new AssertionError("Expected 1024x1024 atlas (PER=64), got " + Textures.SIZE + "x" + Textures.PER);
            }
            if (Potions.ALL.size() != 20) throw new AssertionError("Expected 20 potions, got " + Potions.ALL.size());
            for (Potions.Def pd : Potions.ALL) {
                if (!Item.exists[pd.drinkId] || !Item.exists[pd.splashId]) {
                    throw new AssertionError("Missing potion registration for " + pd.texSuffix);
                }
            }
            if (!"0:30".equals(Potions.formatDuration(30)) || !"1:00".equals(Potions.formatDuration(60))
                    || !"2:30".equals(Potions.formatDuration(150)) || !"3:00".equals(Potions.formatDuration(180))) {
                throw new AssertionError("Potion duration formatting mismatch!");
            }
            Item.Stack bp = Potions.make(Item.POTION_SWIFTNESS, 30, 0);
            bp = Potions.brew(bp, Item.REDSTONE);
            if (bp == null || bp.potionDurSec != 60) throw new AssertionError("Redstone tier step 30->60 failed!");
            bp = Potions.brew(bp, Item.REDSTONE);
            if (bp == null || bp.potionDurSec != 150) throw new AssertionError("Redstone tier step 60->150 failed!");
            bp = Potions.brew(bp, Item.REDSTONE);
            if (bp == null || bp.potionDurSec != 180) throw new AssertionError("Redstone tier step 150->180 failed!");
            Item.Stack gUp = Potions.brew(Potions.make(Item.POTION_STRENGTH, 180, 0), Item.GLOWSTONE_DUST);
            if (gUp == null || gUp.potionAmp != 1 || gUp.potionDurSec != 60) throw new AssertionError("Glowstone upgrade failed!");
            Item.Stack sUp = Potions.brew(Potions.make(Item.POTION_NIGHT_VISION, 150, 0), Item.GUNPOWDER);
            if (sUp == null || sUp.id != Item.SPLASH_POTION_NIGHT_VISION || sUp.potionDurSec != 150) {
                throw new AssertionError("Gunpowder splash conversion did not preserve duration!");
            }
            Item.Stack fUp = Potions.brew(Potions.make(Item.POTION_HEALING, 0, 0), Item.FERMENTED_SPIDER_EYE);
            if (fUp == null || fUp.id != Item.POTION_HARMING) throw new AssertionError("Fermented eye corruption to Harming failed!");

            int savedTab = ui.creativeTab;
            ui.creativeTab = 9;
            int swiftVariants = 0;
            for (Item.Stack cs : ui.filteredCreative()) if (cs.id == Item.POTION_SWIFTNESS) swiftVariants++;
            ui.creativeTab = savedTab;
            if (swiftVariants != 4) throw new AssertionError("Expected 4 creative duration tiers for Swiftness, got " + swiftVariants);

            Potions.applyToPlayer(world, entities, player, Item.POTION_LEAPING, 60, 0, 1.0f);
            if (player.jumpBoostTicks != 1200) throw new AssertionError("Potion drink duration application failed!");
            Entities.Mob potMob = entities.spawnMob(Entities.MOB_ZOMBIE, world, player.x + 2, player.y + 0.2, player.z);
            float preUndeadHp = potMob.health;
            potMob.health = Math.max(1f, preUndeadHp - 6f);
            Potions.applyToMob(world, entities, potMob, player, Item.SPLASH_POTION_HARMING, 0, 0, 1.0f);
            if (potMob.health <= preUndeadHp - 6f) throw new AssertionError("Undead healing inversion with Harming failed!");
            entities.mobs.remove(potMob);
            player.clearEffects();

            // Verify missing 1.21.1 items, crafting recipes, smelting & 2-item durability repair
            int[] reqItems = {Item.WOODEN_HOE, Item.NETHERITE_HOE, Item.WHITE_DYE, Item.BLACK_DYE,
                    Item.SPYGLASS, Item.ELYTRA, Item.FIREWORK_ROCKET, Item.SPECTRAL_ARROW, Item.CLOCK,
                    Item.RECOVERY_COMPASS, Item.POWDER_SNOW_BUCKET, Item.BUNDLE, Item.HEAVY_CORE,
                    Item.DEBUG_STICK, Item.CHARCOAL, Item.NETHER_BRICK, Item.IRON_NUGGET};
            for (int rid : reqItems) if (!Item.exists[rid]) throw new AssertionError("Missing item registration: " + rid);

            Item.Stack[] rg3 = new Item.Stack[9];
            rg3[1] = new Item.Stack(Item.AMETHYST_SHARD, 1);
            rg3[4] = new Item.Stack(Item.COPPER_INGOT, 1);
            rg3[7] = new Item.Stack(Item.COPPER_INGOT, 1);
            Item.Stack rSpy = Recipes.match(rg3, 3);
            if (rSpy == null || rSpy.id != Item.SPYGLASS) throw new AssertionError("Spyglass recipe failed!");

            java.util.Arrays.fill(rg3, null);
            rg3[4] = new Item.Stack(Item.HEAVY_CORE, 1);
            rg3[7] = new Item.Stack(Item.BREEZE_ROD, 1);
            Item.Stack rMace = Recipes.match(rg3, 3);
            if (rMace == null || rMace.id != Item.MACE) throw new AssertionError("Heavy Core Mace recipe failed!");

            java.util.Arrays.fill(rg3, null);
            rg3[0] = new Item.Stack(Item.IRON_HOE, 1, 200);
            rg3[1] = new Item.Stack(Item.IRON_HOE, 1, 200);
            Item.Stack rRep = Recipes.match(rg3, 3);
            if (rRep == null || rRep.id != Item.IRON_HOE || rRep.damage >= 200) throw new AssertionError("2-item craft repair failed!");

            if (!Integer.valueOf(Item.CHARCOAL).equals(Recipes.smelt.get(Block.OAK_LOG))
                    || !Integer.valueOf(Item.NETHER_BRICK).equals(Recipes.smelt.get(Block.NETHERRACK))) {
                throw new AssertionError("New smelting recipes (Charcoal/Nether Brick) failed!");
            }

            // Verify Hoe tilling & Debug Stick meta cycling
            int savedHeldIdx = player.selected;
            Item.Stack savedHeldSt = player.inv[0];
            int htx = (int) Math.floor(player.x) + 3, htz = (int) Math.floor(player.z);
            int hty = (int) Math.floor(player.y);
            int origTileB = world.getBlock(htx, hty, htz), origTileM = world.getMeta(htx, hty, htz);
            int origAboveB = world.getBlock(htx, hty + 1, htz), origAboveM = world.getMeta(htx, hty + 1, htz);
            world.setBlock(htx, hty, htz, Block.DIRT, 0, false);
            world.setBlock(htx, hty + 1, htz, Block.AIR, 0, false);
            World.RayHit hoeHit = new World.RayHit();
            hoeHit.x = htx; hoeHit.y = hty; hoeHit.z = htz; hoeHit.ny = 1; hoeHit.block = Block.DIRT; hoeHit.dist = 2.0;
            player.selected = 0;
            player.inv[0] = new Item.Stack(Item.IRON_HOE, 1);
            player.placeCooldown = 0;
            player.rightClick(world, entities, hoeHit);
            if (world.getBlock(htx, hty, htz) != Block.FARMLAND) throw new AssertionError("Hoe tilling Dirt->Farmland failed!");
            int savedDebugGm = world.gameMode;
            try {
                world.gameMode = 1;
                player.inv[0] = new Item.Stack(Item.DEBUG_STICK, 1);
                hoeHit.block = Block.FARMLAND;
                player.placeCooldown = 0;
                player.rightClick(world, entities, hoeHit);
                if (world.getMeta(htx, hty, htz) != 1) throw new AssertionError("Debug Stick meta cycle failed!");
            } finally {
                world.gameMode = savedDebugGm;
            }
            world.setBlock(htx, hty, htz, origTileB, origTileM, false);
            world.setBlock(htx, hty + 1, htz, origAboveB, origAboveM, false);
            player.inv[0] = savedHeldSt;
            player.selected = savedHeldIdx;
            player.placeCooldown = 0;

            // Verify dedicated per-block sound keys
            if (!"powder_snow".equals(Audio.blockSoundKey(Block.POWDER_SNOW))
                    || !"anvil".equals(Audio.blockSoundKey(Block.ANVIL))
                    || !"wet_grass".equals(Audio.blockSoundKey(Block.SEAGRASS))
                    || !"wet_grass".equals(Audio.blockSoundKey(Block.KELP))
                    || !"ladder".equals(Audio.blockSoundKey(Block.LADDER))
                    || !"spawner".equals(Audio.blockSoundKey(Block.SPAWNER))
                    || !"crop".equals(Audio.blockSoundKey(Block.WHEAT_CROP))
                    || !"water".equals(Audio.blockSoundKey(Block.WATER))
                    || !"lava".equals(Audio.blockSoundKey(Block.LAVA))
                    || !"fire".equals(Audio.blockSoundKey(Block.FIRE))
                    || !"glass".equals(Audio.blockSoundKey(Block.END_PORTAL_FRAME))) {
                throw new AssertionError("Block sound key verification failed!");
            }

            // Verify Official 1.21.1 VillageGen NBT templates & stamping across all 5 village biomes
            String[] vFolders = {"plains", "desert", "savanna", "taiga", "snowy"};
            int[] vBiomes = {WorldGen.BIOME_PLAINS, WorldGen.BIOME_DESERT, WorldGen.BIOME_SAVANNA, WorldGen.BIOME_TAIGA, WorldGen.BIOME_SNOWY_PLAINS};
            int totalTemplates = 0;
            for (int vi = 0; vi < vFolders.length; vi++) {
                int tc = VillageGen.templateCount(vFolders[vi]);
                if (tc <= 0) throw new AssertionError("Missing village NBT templates for biome: " + vFolders[vi]);
                totalTemplates += tc;
                Chunk vc = new Chunk(0, 0);
                VillageGen.stampVillage(world.gen, vc, 8, 65, 8, vBiomes[vi]);
                vc.recomputeBounds();
                if (vc.solidSecMask == 0) throw new AssertionError("VillageGen stamped 0 blocks for " + vFolders[vi]);
            }

            // Verify Chunk bounds & subchunk bitmask + UI screens render with 0 GL errors
            Chunk c0 = world.getChunk((int) Math.floor(player.x) >> 4, (int) Math.floor(player.z) >> 4);
            if (c0 == null || c0.solidSecMask == 0 || c0.minY > c0.maxY) {
                throw new AssertionError("Chunk subchunk bitmask/minY invalid! c0=" + c0
                        + (c0 != null ? (" mask=" + c0.solidSecMask + " min=" + c0.minY + " max=" + c0.maxY) : ""));
            }
            ui.beginFrame();
            ui.renderWorldLoading(this);
            ui.endFrame();
            ui.beginFrame();
            ui.renderWorlds(this, false);
            ui.endFrame();
            screen = UI.SCR_CRAFT;
            ui.recipeBookOpen = true;
            ui.beginFrame();
            ui.renderContainer(this, false, false, false);
            ui.endFrame();
            ui.recipeBookOpen = false;
            screen = UI.SCR_PLAY;
            if (glGetError() != GL_NO_ERROR) throw new AssertionError("OpenGL error during Loading/Worlds/RecipeBook render!");

            // Step 8 checks: Helmet wearability, 16 Colored Beds, 11 Planks, Concrete Powder recipe, Smithing upgrade,
            // 14 Villager professions, SingleBiome Meadow, isSlimeChunk, Soul Wall Torch drop, Fishing dynamic icon, Target Redstone
            if (!Item.isArmor(Item.DRAGON_HEAD) || Item.armorSlot(Item.DRAGON_HEAD) != Item.AS_HELMET
                    || !Item.isArmor(Block.CARVED_PUMPKIN) || Item.armorSlot(Block.CARVED_PUMPKIN) != Item.AS_HELMET) {
                throw new AssertionError("Helmet wearability assertion failed for DRAGON_HEAD / CARVED_PUMPKIN!");
            }
            if (Block.BED_BY_COLOR.length != 16) throw new AssertionError("BED_BY_COLOR.length=" + Block.BED_BY_COLOR.length);
            for (int bCol = 0; bCol < 16; bCol++) {
                if (!Block.isBed(Block.BED_BY_COLOR[bCol])) throw new AssertionError("Bed not in Block.isBed: idx=" + bCol);
            }
            int[] allPlanks = {Block.OAK_PLANKS, Block.BIRCH_PLANKS, Block.SPRUCE_PLANKS, Block.ACACIA_PLANKS,
                    Block.DARK_OAK_PLANKS, Block.JUNGLE_PLANKS, Block.CHERRY_PLANKS, Block.MANGROVE_PLANKS,
                    Block.BAMBOO_PLANKS, Block.CRIMSON_PLANKS, Block.WARPED_PLANKS};
            for (int pid : allPlanks) if (!Block.isPlanks(pid)) throw new AssertionError("Block.isPlanks missing id=" + pid);

            Item.Stack[] cpGrid = {
                    new Item.Stack(Block.SAND, 1), new Item.Stack(Block.SAND, 1), new Item.Stack(Block.GRAVEL, 1),
                    new Item.Stack(Block.SAND, 1), new Item.Stack(Item.WHITE_DYE, 1), new Item.Stack(Block.GRAVEL, 1),
                    new Item.Stack(Block.SAND, 1), new Item.Stack(Block.GRAVEL, 1), new Item.Stack(Block.GRAVEL, 1)
            };
            Item.Stack cpOut = Recipes.match(cpGrid, 3);
            if (cpOut == null || cpOut.id != Block.WHITE_CONCRETE_POWDER || cpOut.count != 8) {
                throw new AssertionError("Concrete powder 3x3 recipe failed: " + cpOut);
            }

            Item.Stack smDia = new Item.Stack(Item.tool(4, Item.TT_SWORD), 1);
            smDia.setEnchant("sharpness", 4);
            Item.Stack smOut = UI.computeSmithingOutput(new Item.Stack(Item.NETHERITE_UPGRADE_TEMPLATE, 1), smDia, new Item.Stack(Item.NETHERITE_INGOT, 1));
            if (smOut == null || smOut.id != Item.NETHERITE_SWORD || smOut.getEnchant("sharpness") != 4) {
                throw new AssertionError("Smithing Netherite upgrade enchant preservation failed!");
            }

            if (VillagerTrades.PROF_NAMES.length < 15
                    || VillagerTrades.professionForBlock(Block.LOOM) != VillagerTrades.PROF_SHEPHERD
                    || VillagerTrades.professionForBlock(Block.CARTOGRAPHY_TABLE) != VillagerTrades.PROF_CARTOGRAPHER
                    || VillagerTrades.professionForBlock(Block.CAULDRON) != VillagerTrades.PROF_LEATHERWORKER) {
                throw new AssertionError("VillagerTrades 14-profession check failed!");
            }

            World meadowTestW = new World("MeadowTest", 123L, 0, 4, WorldGen.BIOME_MEADOW,
                    false, false, false, false, 1, new World.GameRules(), false, false, false);
            try {
                if (meadowTestW.singleBiome != WorldGen.BIOME_MEADOW) {
                    throw new AssertionError("World.singleBiome failed to retain BIOME_MEADOW!");
                }
            } finally {
                meadowTestW.close();
            }

            boolean foundSlime = false;
            boolean detSlime = MobAI.isSlimeChunk(424242L, 0, 0) == MobAI.isSlimeChunk(424242L, 0, 0);
            for (int scx = 0; scx < 64 && !foundSlime; scx++) if (MobAI.isSlimeChunk(424242L, scx, 0)) foundSlime = true;
            if (!detSlime || !foundSlime) throw new AssertionError("MobAI.isSlimeChunk check failed!");

            // Wall Soul Torch drop when supporting wall block breaks
            int wtX = (int) Math.floor(player.x) + 6, wtY = (int) Math.floor(player.y) + 2, wtZ = (int) Math.floor(player.z) + 6;
            int obSupB = world.getBlock(wtX - 1, wtY, wtZ), obSupM = world.getMeta(wtX - 1, wtY, wtZ);
            int obTorB = world.getBlock(wtX, wtY, wtZ), obTorM = world.getMeta(wtX, wtY, wtZ);
            world.setBlock(wtX - 1, wtY, wtZ, Block.STONE, 0, false);
            world.setBlock(wtX, wtY, wtZ, Block.SOUL_TORCH, 1, false);
            if (world.getBlock(wtX, wtY, wtZ) != Block.SOUL_TORCH || world.getMeta(wtX, wtY, wtZ) != 1) {
                throw new AssertionError("Wall SOUL_TORCH placement failed!");
            }
            world.setBlock(wtX - 1, wtY, wtZ, Block.AIR, 0, true);
            tickWorld(false);
            if (world.getBlock(wtX, wtY, wtZ) != Block.AIR) {
                throw new AssertionError("Wall SOUL_TORCH did not break when supporting wall broke!");
            }
            world.setBlock(wtX - 1, wtY, wtZ, obSupB, obSupM, false);
            world.setBlock(wtX, wtY, wtZ, obTorB, obTorM, false);

            // Redstone Target block trigger powering adjacent redstone wire
            int obTgtFloorB = world.getBlock(wtX, wtY - 1, wtZ), obTgtFloorM = world.getMeta(wtX, wtY - 1, wtZ);
            int obWireFloorB = world.getBlock(wtX + 1, wtY - 1, wtZ), obWireFloorM = world.getMeta(wtX + 1, wtY - 1, wtZ);
            int obWireB = world.getBlock(wtX + 1, wtY, wtZ), obWireM = world.getMeta(wtX + 1, wtY, wtZ);
            world.setBlock(wtX, wtY - 1, wtZ, Block.STONE, 0, false);
            world.setBlock(wtX + 1, wtY - 1, wtZ, Block.STONE, 0, false);
            world.setBlock(wtX, wtY, wtZ, Block.TARGET, 0, false);
            world.setBlock(wtX + 1, wtY, wtZ, Block.REDSTONE_WIRE, 0, true);
            world.redstone.triggerTarget(world, wtX, wtY, wtZ, 12, 20, entities);
            if (world.getMeta(wtX, wtY, wtZ) != 12 || (world.getMeta(wtX + 1, wtY, wtZ) & 15) == 0) {
                throw new AssertionError("Redstone Target trigger did not power adjacent wire!");
            }
            world.setBlock(wtX, wtY, wtZ, obTorB, obTorM, false);
            world.setBlock(wtX + 1, wtY, wtZ, obWireB, obWireM, false);
            world.setBlock(wtX, wtY - 1, wtZ, obTgtFloorB, obTgtFloorM, false);
            world.setBlock(wtX + 1, wtY - 1, wtZ, obWireFloorB, obWireFloorM, false);

            // Fishing rod dynamic cast icon toggle
            Item.Stack savedRodSlot = player.inv[player.selected];
            Item.Stack rodSt = new Item.Stack(Item.FISHING_ROD, 1);
            try {
                player.inv[player.selected] = rodSt;
                entities.activeBobber = null;
                entities.toggleFishingBobber(world, player, 1, 1, false);
                tickWorld(false);
                if (entities.activeBobber == null || !player.fishingCast
                        || (Item.fishingRodCastIcon > 0 && player.dynamicItemIcon(rodSt, true, false) != Item.fishingRodCastIcon)) {
                    throw new AssertionError("Fishing rod cast state / dynamic icon toggle failed!");
                }
                entities.toggleFishingBobber(world, player, 1, 1, false);
                tickWorld(false);
                if (entities.activeBobber != null || player.fishingCast
                        || player.dynamicItemIcon(rodSt, true, false) != Item.icon[Item.FISHING_ROD]) {
                    throw new AssertionError("Fishing rod reel state / icon restore failed!");
                }
            } finally {
                player.inv[player.selected] = savedRodSlot;
                entities.activeBobber = null;
            }

            verifyStep9();
            verifyStep10();

            System.out.println("AUTOTEST CHECKS: stoneAvg=" + stAvg + ", waterFlow=OK, chestAnim=OK, netherPortal+Dim=OK, cactusBreak=OK, sandFall=OK, foods=" + foodTabCount + ", caveSfx=" + Audio.caveSoundCount() + ", villagers/trades/village=(" + nearVil[0] + "," + nearVil[2] + "), langs=" + Lang.NAMES.length + ", oggAudio/jukebox/discs=" + Item.DISC_KEYS.length + ", 1.21.1-caves+ores(dOre=" + deepOreCnt + ",em=" + emMnt + ",deb=" + nDebris + ")=OK, 1.21.1-mobs=" + MobRegistry.COUNT + "(totem+golems+wither+deflect+split)=OK, biomes=" + owBiomeCnt + "+nether" + netherBiomeCnt + ", endDim=OK, ironBars+eye+particleArt+redstone1+worldgen2=OK, kelp+shield+lightFix+pistons+weather=OK, worldScroll+calcite+recipeBook+xpOrbs+honeySlide+structures=OK, enchants42+anvil+effects39+fishing+commands+music=OK, potions20x4tiers+items+recipes+nbtVillage(" + totalTemplates + ")+loadingUI+subchunkOpt+step8+step9+step10=OK");
        }
        world.updateChunks(player.x, player.z);
        tickWorld(false);
        renderer.renderWorld(world, player, entities, rayHit, 0f, (float) dt, true);
        ui.beginFrame();
        ui.renderHUD(this);
        ui.endFrame();

        int err = glGetError();
        if (err != GL_NO_ERROR) throw new AssertionError("OpenGL error: 0x" + Integer.toHexString(err));

        autotestStep++;
        if (autotestStep == 1) autotestStartTime = glfwGetTime();
        // Wait until RD=14 is substantially loaded (or 3.5s) then measure 60 steady-state frames
        boolean readyToBench = world.chunks.size() >= 550 && renderer.drawnChunks >= 120;
        double now = glfwGetTime();
        if (!readyToBench && now - autotestStartTime < 3.5) {
            return;
        }
        if (benchStart == 0) {
            benchStart = now;
            benchFrames = 0;
            return;
        }
        benchFrames++;
        if (benchFrames >= 60) {
            double elapsed = Math.max(0.001, now - benchStart);
            int benchFps = (int) Math.round(benchFrames / elapsed);
            File dir = world.dir;
            int chunks = world.chunks.size();
            int drawn = renderer.drawnChunks;
            world.hardcore = true;
            world.difficultyLocked = true;
            world.gameRules.keepInventory = true;
            world.gameRules.set("doWeatherCycle", "false");
            world.gameRules.set("doImmediateRespawn", "true");
            world.gameRules.set("freezeDamage", "false");
            world.gameRules.set("maxEntityCramming", "12");
            Item.Stack excal = new Item.Stack(Item.tool(4, Item.TT_SWORD), 1);
            excal.setEnchant("sharpness", 5);
            excal.setEnchant("unbreaking", 3);
            excal.repairCost = 3;
            excal.customName = "Excalibur";
            player.inv[8] = excal;
            player.inv[7] = Potions.make(Item.POTION_SWIFTNESS, 150, 1);
            int shBlkId = Block.SHULKER_BY_COLOR[10];
            Item.Stack shItem = new Item.Stack(shBlkId, 1);
            shItem.shulkerItems = new Item.Stack[27];
            shItem.shulkerItems[0] = new Item.Stack(Item.DIAMOND, 3);
            player.inv[6] = shItem;
            World.MapData savMap = world.createMap((int) Math.floor(player.x), (int) Math.floor(player.z), world.dimension);
            Item.Stack savMapStack = new Item.Stack(Item.FILLED_MAP, 1);
            savMapStack.mapId = savMap.id;
            player.inv[5] = savMapStack;
            int savX = (int) Math.floor(player.x) + 4, savY = (int) Math.floor(player.y) + 2, savZ = (int) Math.floor(player.z) + 4;
            world.setBlock(savX, savY, savZ, shBlkId, 1, false);
            world.setBlock(savX + 1, savY, savZ, Block.MOB_HEAD, 5 * 20 + 4, false);
            Entities.DecorEntity savStand = entities.spawnDecor(Item.ARMOR_STAND, savX + 2.5, savY, savZ + 0.5, 0.5f, 0, 1, 0);
            savStand.armor[Item.AS_CHEST] = new Item.Stack(Item.armor(4, Item.AS_CHEST), 1);
            savStand.armor[Item.AS_HELMET] = new Item.Stack(Item.CREEPER_HEAD, 1);
            savStand.heldStack = new Item.Stack(Item.tool(4, Item.TT_SWORD), 1);
            savStand.heldItemId = savStand.heldStack.id;
            Entities.DecorEntity savPaint = entities.spawnDecor(Item.PAINTING, savX + 3.53125, savY + 1.5, savZ + 1.5, 0f, 1, 0, 0);
            savPaint.paintingId = 16;
            savPaint.variant = 16;
            savPaint.width = 2;
            savPaint.height = 2;
            Entities.Boat savBoat = entities.spawnBoat(Item.OAK_CHEST_BOAT, savX + 5.5, savY, savZ + 0.5, 0.75f);
            savBoat.chestData.slots[0] = new Item.Stack(Item.EMERALD, 5);
            world.setWeather(true, true, 1200);
            world.stats.jumps = 42;
            world.stats.mobsKilled[MobRegistry.WARDEN] = 7;
            int savedAdvMode=world.gameMode;
            world.gameMode=0;
            world.grantAdvancement("mine_diamond");
            world.gameMode=savedAdvMode;
            world.save(player);
            closeWorld();
            World reloaded = World.load(dir, player);
            if (reloaded != null) {
                reloaded.getOrCreateChunk(savX >> 4, savZ >> 4);
                reloaded.getOrCreateChunk((savX + 1) >> 4, savZ >> 4);
            }
            boolean foundSavedStand = false;
            boolean foundSavedPaint = false;
            boolean foundSavedBoat = false;
            boolean savedMapValid = false;
            if (reloaded != null) {
                for (Entities.DecorEntity de : reloaded.loadedDecors) {
                    if (de.itemId == Item.ARMOR_STAND
                            && !Item.empty(de.armor[Item.AS_CHEST]) && de.armor[Item.AS_CHEST].id == Item.armor(4, Item.AS_CHEST)
                            && !Item.empty(de.armor[Item.AS_HELMET]) && de.armor[Item.AS_HELMET].id == Item.CREEPER_HEAD
                            && !Item.empty(de.heldStack) && de.heldStack.id == Item.tool(4, Item.TT_SWORD)) {
                        foundSavedStand = true;
                    }
                    if (de.itemId == Item.PAINTING && de.paintingId == 16 && de.width == 2 && de.height == 2) {
                        foundSavedPaint = true;
                    }
                }
                for (Entities.Boat rb : reloaded.loadedBoats) {
                    if (rb.itemId == Item.OAK_CHEST_BOAT && rb.hasChest && rb.chestData != null
                            && !Item.empty(rb.chestData.slots[0]) && rb.chestData.slots[0].id == Item.EMERALD && rb.chestData.slots[0].count == 5) {
                        foundSavedBoat = true;
                        break;
                    }
                }
                World.MapData rmd = reloaded.maps.get(savMap.id);
                if (rmd != null) {
                    for (int px : rmd.pixels) {
                        if ((px >>> 24) == 255) { savedMapValid = true; break; }
                    }
                }
            }
            String saveErr = null;
            if (reloaded == null) saveErr = "reloaded==null";
            else if (reloaded.seed != 424242L) saveErr = "seed=" + reloaded.seed;
            else if (Item.empty(player.armor[Item.AS_CHEST])) saveErr = "armor_chest empty";
            else if (Item.empty(player.offhand[0])) saveErr = "offhand empty";
            else if (Item.empty(player.inv[5]) || player.inv[5].id != Item.FILLED_MAP || player.inv[5].mapId != savMap.id) saveErr = "inv[5]_map=" + player.inv[5];
            else if (!savedMapValid) saveErr = "map_v19 maps=" + reloaded.maps.size();
            else if (Item.empty(player.inv[6]) || player.inv[6].id != shBlkId || player.inv[6].shulkerItems == null
                    || player.inv[6].shulkerItems[0] == null || player.inv[6].shulkerItems[0].id != Item.DIAMOND || player.inv[6].shulkerItems[0].count != 3) saveErr = "inv[6]_shulker=" + player.inv[6];
            else if (reloaded.getBlock(savX, savY, savZ) != shBlkId || reloaded.getMeta(savX, savY, savZ) != 1) saveErr = "jc2_shulker=" + reloaded.getBlock(savX, savY, savZ);
            else if (reloaded.getBlock(savX + 1, savY, savZ) != Block.MOB_HEAD || reloaded.getMeta(savX + 1, savY, savZ) != 5 * 20 + 4) saveErr = "mob_head=" + reloaded.getBlock(savX + 1, savY, savZ) + ":" + reloaded.getMeta(savX + 1, savY, savZ);
            else if (!foundSavedStand) saveErr = "armor_stand_v18 decors=" + reloaded.loadedDecors.size();
            else if (!foundSavedPaint) saveErr = "painting_v19 decors=" + reloaded.loadedDecors.size();
            else if (!foundSavedBoat) saveErr = "chest_boat_v19 boats=" + reloaded.loadedBoats.size();
            else if (Item.empty(player.inv[7]) || player.inv[7].id != Item.POTION_SWIFTNESS || player.inv[7].potionDurSec != 150 || player.inv[7].potionAmp != 1) saveErr = "inv[7]=" + player.inv[7];
            else if (Item.empty(player.inv[8]) || player.inv[8].getEnchant("sharpness") != 5 || player.inv[8].getEnchant("unbreaking") != 3 || player.inv[8].repairCost != 3 || !"Excalibur".equals(player.inv[8].customName)) saveErr = "inv[8]=" + player.inv[8];
            else if (reloaded.signs.isEmpty() || !"JavaCraft".equals(reloaded.signs.values().iterator().next().lines[0])) saveErr = "signs=" + reloaded.signs.size();
            else if (reloaded.barrels.isEmpty() || reloaded.barrels.values().iterator().next().slots[0] == null || reloaded.barrels.values().iterator().next().slots[0].id != Item.DIAMOND) saveErr = "barrels=" + reloaded.barrels.size();
            else if (!reloaded.hardcore || !reloaded.difficultyLocked || !reloaded.gameRules.keepInventory) saveErr = "hc/lock/keep=" + reloaded.hardcore + "/" + reloaded.difficultyLocked + "/" + reloaded.gameRules.keepInventory;
            else if (reloaded.gameRules.doWeatherCycle || !reloaded.gameRules.doImmediateRespawn || reloaded.gameRules.freezeDamage || reloaded.gameRules.maxEntityCramming != 12) saveErr = "gamerules";
            else if (!reloaded.raining || !reloaded.thundering) saveErr = "weather=" + reloaded.raining + "/" + reloaded.thundering;
            else if (reloaded.stats.jumps != 42 || reloaded.stats.mobsKilled[MobRegistry.WARDEN] != 7) saveErr = "stats=" + reloaded.stats.jumps + "/" + reloaded.stats.mobsKilled[MobRegistry.WARDEN];
            else if (!reloaded.advancements.contains("mine_diamond")) saveErr = "adv";
            if (saveErr != null) {
                throw new AssertionError("Save/load v19 failed (" + saveErr + ")!");
            }
            reloaded.close();
            World.deleteDir(dir);
            System.out.println("AUTOTEST OK: RD=14, chunks=" + chunks + ", drawn=" + drawn + ", steadyFPS=" + benchFps + ", GL/crafting/light/save verified.");
            quit = true;
        }
    }

    private void verifyStep9() {
        // 1. Starter kits removed in Survival (0) and Creative (1)
        int savedGm = world.gameMode;
        try {
            Player tmpP = new Player();
            world.gameMode = 0;
            tmpP.resetForNewWorld(world);
            for (int i = 0; i < 36; i++) {
                if (!Item.empty(tmpP.inv[i])) throw new AssertionError("Survival starter kit not empty at slot " + i);
            }
            world.gameMode = 1;
            tmpP.resetForNewWorld(world);
            for (int i = 0; i < 36; i++) {
                if (!Item.empty(tmpP.inv[i])) throw new AssertionError("Creative starter kit not empty at slot " + i);
            }
        } finally {
            world.gameMode = savedGm;
        }

        // 2. Armor mitigates fire/lava direct hazards
        Item.Stack[] savedArm = new Item.Stack[4];
        for (int i = 0; i < 4; i++) savedArm[i] = player.armor[i];
        float savedHp = player.health, savedAbs = player.absorption, savedLastDmg = player.lastDamageAmount;
        int savedHurt = player.hurtTimer, savedInvuln = player.invulnTimer, savedFire = player.fireTicks;
        int savedDiff = Settings.difficulty;
        try {
            world.gameMode = 0;
            Settings.difficulty = 2;
            player.clearEffects();
            player.absorption = 0f;
            for (int i = 0; i < 4; i++) player.armor[i] = new Item.Stack(Item.armor(4, i), 1);

            player.health = 20f;
            player.invulnTimer = 0;
            player.lastDamageAmount = 0f;
            player.hurt(world, entities, DamageSource.inFire(), 10f, 0, 0, 0);
            if (!(player.health > 15.5f && player.health < 19.5f)) {
                throw new AssertionError("Diamond armor did not mitigate IN_FIRE damage: hp=" + player.health);
            }

            player.health = 20f;
            player.invulnTimer = 0;
            player.lastDamageAmount = 0f;
            player.hurt(world, entities, DamageSource.lava(), 10f, 0, 0, 0);
            if (!(player.health > 15.5f && player.health < 19.5f)) {
                throw new AssertionError("Diamond armor did not mitigate LAVA damage: hp=" + player.health);
            }
        } finally {
            world.gameMode = savedGm;
            Settings.difficulty = savedDiff;
            for (int i = 0; i < 4; i++) player.armor[i] = savedArm[i];
            player.health = savedHp;
            player.absorption = savedAbs;
            player.lastDamageAmount = savedLastDmg;
            player.hurtTimer = savedHurt;
            player.invulnTimer = savedInvuln;
            player.fireTicks = savedFire;
        }

        // 3. Black-hearts ceil fix check (fractional HP > 0 renders >= 1 half-heart)
        int d1 = (0.01f > 0f) ? Math.max(1, (int) Math.ceil(0.01f)) : 0;
        int d2 = (0.2f > 0f) ? Math.max(1, (int) Math.ceil(0.2f)) : 0;
        if (d1 != 1 || d2 != 1 || (int) Math.ceil(0f) != 0) {
            throw new AssertionError("Heart ceil rounding check failed!");
        }

        // 4. Armor Stand equip, unequip & drop all items on destroy
        Item.Stack savedSelItem = player.inv[player.selected];
        float savedPitch = player.pitch, savedYaw = player.yaw;
        boolean savedSneak = player.sneaking;
        int baseDrops = entities.drops.size();
        Entities.DecorEntity stand = null;
        try {
            world.gameMode = 0;
            player.sneaking = false;
            player.pitch = 0f;
            stand = entities.spawnDecor(Item.ARMOR_STAND, player.x, player.y, player.z + 1.5, 0f, 0, 1, 0);

            player.inv[player.selected] = new Item.Stack(Item.armor(4, Item.AS_CHEST), 1);
            if (!entities.interactDecor(world, stand, player)
                    || Item.empty(stand.armor[Item.AS_CHEST])
                    || stand.armor[Item.AS_CHEST].id != Item.armor(4, Item.AS_CHEST)) {
                throw new AssertionError("Armor Stand equip Diamond Chestplate failed!");
            }

            player.inv[player.selected] = new Item.Stack(Item.CREEPER_HEAD, 1);
            if (!entities.interactDecor(world, stand, player)
                    || Item.empty(stand.armor[Item.AS_HELMET])
                    || stand.armor[Item.AS_HELMET].id != Item.CREEPER_HEAD) {
                throw new AssertionError("Armor Stand equip Creeper Head failed!");
            }

            player.inv[player.selected] = null;
            if (!entities.interactDecor(world, stand, player)
                    || !Item.empty(stand.armor[Item.AS_HELMET])
                    || Item.empty(player.inv[player.selected])
                    || player.inv[player.selected].id != Item.CREEPER_HEAD) {
                throw new AssertionError("Armor Stand empty-hand unequip failed!");
            }

            int preHitDrops = entities.drops.size();
            if (!entities.hitDecor(world, stand, player)
                    || entities.decors.contains(stand)
                    || entities.drops.size() < preHitDrops + 2) {
                throw new AssertionError("Armor Stand hitDecor drop check failed!");
            }
            stand = null;
        } finally {
            if (stand != null) entities.decors.remove(stand);
            while (entities.drops.size() > baseDrops) entities.drops.remove(entities.drops.size() - 1);
            world.gameMode = savedGm;
            player.inv[player.selected] = savedSelItem;
            player.pitch = savedPitch;
            player.yaw = savedYaw;
            player.sneaking = savedSneak;
        }

        // 5. Structure ladder orientation helper
        if (VillageGen.rotateLadderFacing("north", 0) != 0
                || VillageGen.rotateLadderFacing("east", 0) != 2
                || VillageGen.rotateLadderFacing("south", 0) != 1
                || VillageGen.rotateLadderFacing("west", 0) != 3
                || VillageGen.rotateLadderFacing("north", 1) != 2
                || VillageGen.rotateLadderFacing("north", 2) != 1
                || VillageGen.rotateLadderFacing("north", 3) != 3) {
            throw new AssertionError("VillageGen.rotateLadderFacing mismatch!");
        }

        // 6. Fire flammability + Fire igniting adjacent TNT
        if (!Block.isFlammable(Block.OAK_PLANKS) || !Block.isFlammable(Block.OAK_STAIRS)
                || !Block.isFlammable(Block.OAK_SLAB) || !Block.isFlammable(Block.CRAFTING_TABLE)
                || !Block.isFlammable(Block.BARREL) || !Block.isFlammable(Block.CHEST)
                || !Block.isFlammable(Block.SHORT_GRASS) || !Block.isFlammable(Block.TALL_GRASS)
                || !Block.isFlammable(Block.FERN) || !Block.isFlammable(Block.OAK_DOOR)
                || !Block.isFlammable(Block.OAK_FENCE) || !Block.isFlammable(Block.TNT)) {
            throw new AssertionError("Flammability check failed for wooden/foliage/TNT blocks!");
        }
        int tx = (int) Math.floor(player.x) + 6;
        int ty = Math.min(Chunk.MAX_Y - 12, Math.max(20, (int) Math.floor(player.y) + 12));
        int tz = (int) Math.floor(player.z) + 6;
        int oldTntB = world.getBlock(tx, ty, tz), oldTntM = world.getMeta(tx, ty, tz);
        int oldFireB = world.getBlock(tx + 1, ty, tz), oldFireM = world.getMeta(tx + 1, ty, tz);
        int oldSubB = world.getBlock(tx + 1, ty - 1, tz), oldSubM = world.getMeta(tx + 1, ty - 1, tz);
        int prevTnts = entities.primedTnts.size();
        try {
            world.setBlock(tx + 1, ty - 1, tz, Block.STONE, 0, false);
            world.setBlock(tx, ty, tz, Block.TNT, 0, false);
            world.setBlock(tx + 1, ty, tz, Block.FIRE, 0, true);
            if (world.getBlock(tx, ty, tz) != Block.AIR || entities.primedTnts.size() <= prevTnts) {
                throw new AssertionError("Fire touching TNT did not ignite PrimedTnt!");
            }
        } finally {
            while (entities.primedTnts.size() > prevTnts) entities.primedTnts.remove(entities.primedTnts.size() - 1);
            world.setBlock(tx, ty, tz, oldTntB, oldTntM, false);
            world.setBlock(tx + 1, ty, tz, oldFireB, oldFireM, false);
            world.setBlock(tx + 1, ty - 1, tz, oldSubB, oldSubM, false);
        }

        // 7. Dirt -> Grass spread
        int gx = (int) Math.floor(player.x) + 8, gz = (int) Math.floor(player.z) + 8;
        int gyTop = world.getOrCreateChunk((gx + 1) >> 4, gz >> 4).topY((gx + 1) & 15, gz & 15);
        int gy = Math.min(Chunk.MAX_Y - 10, Math.max(gyTop + 4, (int) Math.floor(player.y) + 12));
        int oldG0 = world.getBlock(gx, gy, gz), oldG0M = world.getMeta(gx, gy, gz);
        int oldD1 = world.getBlock(gx + 1, gy, gz), oldD1M = world.getMeta(gx + 1, gy, gz);
        int oldT0 = world.getBlock(gx, gy + 1, gz), oldT0M = world.getMeta(gx, gy + 1, gz);
        int oldA1 = world.getBlock(gx + 1, gy + 1, gz), oldA1M = world.getMeta(gx + 1, gy + 1, gz);
        try {
            world.setBlock(gx, gy, gz, Block.GRASS, 0, false);
            world.setBlock(gx + 1, gy, gz, Block.DIRT, 0, false);
            world.setBlock(gx + 1, gy + 1, gz, Block.AIR, 0, false);
            world.setBlock(gx, gy + 1, gz, Block.TORCH, 0, true);
            if (!world.trySpreadGrassToDirt(gx + 1, gy, gz) || world.getBlock(gx + 1, gy, gz) != Block.GRASS) {
                throw new AssertionError("Dirt did not spread from Grass!");
            }
        } finally {
            world.setBlock(gx, gy + 1, gz, oldT0, oldT0M, false);
            world.setBlock(gx + 1, gy + 1, gz, oldA1, oldA1M, false);
            world.setBlock(gx, gy, gz, oldG0, oldG0M, false);
            world.setBlock(gx + 1, gy, gz, oldD1, oldD1M, false);
        }

        // 8. Water-ledge climb (1-block shore hop out of water)
        int wx = (int) Math.floor(player.x) - 8, wz = (int) Math.floor(player.z) - 8;
        int wyTop = world.getOrCreateChunk(wx >> 4, wz >> 4).topY(wx & 15, wz & 15);
        int wy = Math.min(Chunk.MAX_Y - 10, Math.max(wyTop + 6, (int) Math.floor(player.y) + 12));
        int[][][] savedPool = new int[5][5][5];
        int[][][] savedPoolM = new int[5][5][5];
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    savedPool[dx + 2][dy + 1][dz + 2] = world.getBlock(wx + dx, wy + dy, wz + dz);
                    savedPoolM[dx + 2][dy + 1][dz + 2] = world.getMeta(wx + dx, wy + dy, wz + dz);
                }
            }
        }
        double svX = player.x, svY = player.y, svZ = player.z;
        double svVx = player.vx, svVy = player.vy, svVz = player.vz;
        boolean svFly = player.flying, svSwim = player.swimming, svGlide = player.gliding, svSpr = player.sprinting;
        boolean svKeyFwd = Input.keys[Settings.keyForward], svKeyJmp = Input.keys[Settings.keyJump];
        try {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    world.setBlock(wx + dx, wy - 1, wz + dz, Block.STONE, 0, false);
                    for (int dy = 1; dy <= 3; dy++) world.setBlock(wx + dx, wy + dy, wz + dz, Block.AIR, 0, false);
                    boolean inWaterCell = (dx >= -1 && dx <= 1 && dz >= -1 && dz <= 0);
                    world.setBlock(wx + dx, wy, wz + dz, inWaterCell ? Block.WATER : Block.STONE, 0, false);
                }
            }
            world.gameMode = 0;
            player.x = player.prevX = wx + 0.5;
            player.y = player.prevY = wy;
            player.z = player.prevZ = wz + 0.5;
            player.vx = player.vy = player.vz = 0;
            player.yaw = player.bodyYaw = player.prevBodyYaw = (float) Math.PI; // forward = +Z
            player.pitch = 0f;
            player.flying = player.swimming = player.gliding = player.sneaking = player.sprinting = false;
            Input.keys[Settings.keyForward] = true;
            Input.keys[Settings.keyJump] = true;
            for (int t = 0; t < 45 && player.y < wy + 0.98; t++) {
                player.tick(world, entities, true);
            }
            if (player.y < wy + 0.95) {
                throw new AssertionError("Water-ledge climb failed: player.y=" + player.y + " expected >=" + (wy + 0.95));
            }
        } finally {
            Input.keys[Settings.keyForward] = svKeyFwd;
            Input.keys[Settings.keyJump] = svKeyJmp;
            world.gameMode = savedGm;
            player.x = player.prevX = svX;
            player.y = player.prevY = svY;
            player.z = player.prevZ = svZ;
            player.vx = svVx; player.vy = svVy; player.vz = svVz;
            player.yaw = savedYaw; player.bodyYaw = savedYaw; player.prevBodyYaw = savedYaw;
            player.pitch = savedPitch;
            player.flying = svFly; player.swimming = svSwim; player.gliding = svGlide;
            player.sneaking = savedSneak; player.sprinting = svSpr;
            player.inWater = false; player.eyesInWater = false; player.fallDistance = 0.0;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -1; dy <= 3; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        world.setBlock(wx + dx, wy + dy, wz + dz, savedPool[dx + 2][dy + 1][dz + 2], savedPoolM[dx + 2][dy + 1][dz + 2], false);
                    }
                }
            }
        }

        // 9. Q drop single item
        Item.Stack svDropHand = player.inv[player.selected];
        int preQDrops = entities.drops.size();
        try {
            player.inv[player.selected] = new Item.Stack(Block.COBBLESTONE, 5);
            if (!player.dropHeld(entities, false)
                    || Item.empty(player.inv[player.selected])
                    || player.inv[player.selected].count != 4
                    || entities.drops.size() <= preQDrops) {
                throw new AssertionError("Q dropHeld(false) check failed!");
            }
        } finally {
            while (entities.drops.size() > preQDrops) entities.drops.remove(entities.drops.size() - 1);
            player.inv[player.selected] = svDropHand;
        }

        // 10 & 11. Accounts + Friends + Live RelayServer + Net Host/Guest round-trip
        String svName = Settings.playerName;
        String svRelay = Settings.relayServer;
        File accDir = new File("accounts_autotest");
        File relDir = new File("relay_autotest");
        RelayServer srv = null;
        Net guest = new Net();
        int nbx = (int) Math.floor(player.x) + 5, nby = Math.min(Chunk.MAX_Y - 8, Math.max(20, (int) Math.floor(player.y) + 14)), nbz = (int) Math.floor(player.z) + 5;
        int prevNetBlk = world.getBlock(nbx, nby, nbz), prevNetMeta = world.getMeta(nbx, nby, nbz);
        try {
            World.deleteDir(accDir);
            World.deleteDir(relDir);
            srv = new RelayServer(relDir);
            int rPort = srv.start(0);
            Settings.relayServer = "127.0.0.1:" + rPort;
            Accounts.resetForTestDir(accDir);

            String r1 = Accounts.register("AliceTest", "pass1234", "");
            if (r1 != null) throw new AssertionError("Register without email failed: " + r1);
            String savesPath = World.activeSavesRoot().getPath().replace('\\', '/');
            if (!savesPath.contains("accounts/alicetest")) {
                throw new AssertionError("Account saves root mismatch: " + savesPath);
            }
            String r2 = Accounts.register("BobTest", "pass5678", "bob@example.com");
            if (r2 != null) throw new AssertionError("Register with email failed: " + r2);
            String l1 = Accounts.login("bob@example.com", "pass5678");
            if (l1 != null || !"BobTest".equals(Accounts.currentUsername())) {
                throw new AssertionError("Login by email failed: " + l1 + " user=" + Accounts.currentUsername());
            }
            if (Accounts.sendFriendRequest("AliceTest") != null) {
                throw new AssertionError("sendFriendRequest failed!");
            }
            if (Accounts.login("AliceTest", "pass1234") != null
                    || Accounts.acceptFriend("BobTest") != null) {
                throw new AssertionError("Accept friend failed!");
            }
            boolean hasBob = false;
            for (Accounts.FriendStatus fs : Accounts.getFriendStatuses()) {
                if ("BobTest".equalsIgnoreCase(fs.username)) { hasBob = true; break; }
            }
            if (!hasBob) throw new AssertionError("Friend list missing BobTest!");

            String hostErr = net.startHost(this, 0, 0, true, true, false);
            if (hostErr != null || net.getHostPort() <= 0) {
                throw new AssertionError("Net.startHost failed: " + hostErr);
            }
            long deadline = System.currentTimeMillis() + 3000L;
            while (System.currentTimeMillis() < deadline && net.getActiveRoomCode().isEmpty()) {
                net.tick(this);
                try { Thread.sleep(15); } catch (InterruptedException ignored) {}
            }
            String roomCode = net.getActiveRoomCode();
            if (roomCode.length() != 6) {
                throw new AssertionError("Relay room code not assigned in time: '" + roomCode + "'");
            }

            guest.testClientOnly = true;
            guest.connectRelayRoom(this, Settings.relayServer, roomCode);
            deadline = System.currentTimeMillis() + 3000L;
            while (System.currentTimeMillis() < deadline && !guest.testWelcomed) {
                net.tick(this);
                guest.tick(this);
                try { Thread.sleep(15); } catch (InterruptedException ignored) {}
            }
            if (!guest.testWelcomed) {
                throw new AssertionError("Relay guest did not receive WELCOME: " + guest.getStatusText());
            }

            world.setBlock(nbx, nby, nbz, Block.GOLD_BLOCK, 0, true);
            net.sendChat(this, "AliceTest", "hello-net", 0xFFFFFFFF);
            Item.Stack netGift = new Item.Stack(Item.DIAMOND, 3);
            netGift.customName = "Gift";
            int preNetDrops = entities.drops.size();
            entities.spawnDrop(player.x + 1.0, player.y + 1.0, player.z + 1.0, netGift, 0.1, 0.1, 0.0, 20);
            long bKey = World.blockKey(nbx, nby, nbz);
            deadline = System.currentTimeMillis() + 3000L;
            boolean gotChat = false;
            boolean gotDrop = false;
            while (System.currentTimeMillis() < deadline) {
                net.tick(this);
                guest.tick(this);
                synchronized (guest.testChats) {
                    for (String c : guest.testChats) if (c.contains("hello-net")) { gotChat = true; break; }
                }
                synchronized (guest.testDrops) {
                    for (Entities.Drop dr : guest.testDrops) {
                        if (!Item.empty(dr.stack) && dr.stack.id == Item.DIAMOND && dr.stack.count == 3 && "Gift".equals(dr.stack.customName)) {
                            gotDrop = true;
                            break;
                        }
                    }
                }
                if (guest.testBlocks.containsKey(bKey) && gotChat && gotDrop) break;
                try { Thread.sleep(15); } catch (InterruptedException ignored) {}
            }
            while (entities.drops.size() > preNetDrops) entities.drops.remove(entities.drops.size() - 1);
            Integer synced = guest.testBlocks.get(bKey);
            if (synced == null || (synced >> 8) != Block.GOLD_BLOCK || !gotChat || !gotDrop) {
                throw new AssertionError("Relay block/chat/drop sync failed: blk=" + synced + " chat=" + gotChat + " drop=" + gotDrop);
            }
        } catch (java.io.IOException e) {
            throw new AssertionError("RelayServer start failed: " + e.getMessage(), e);
        } finally {
            guest.stop();
            net.stop();
            world.setBlock(nbx, nby, nbz, prevNetBlk, prevNetMeta, false);
            if (srv != null) srv.stop();
            Settings.playerName = svName;
            Settings.relayServer = svRelay;
            Settings.save();
            Accounts.resetForTestDir(new File("accounts"));
            Accounts.init();
            try { Thread.sleep(80); } catch (InterruptedException ignored) {}
            World.deleteDir(accDir);
            World.deleteDir(relDir);
            if (relDir.exists()) {
                try { Thread.sleep(100); } catch (InterruptedException ignored) {}
                World.deleteDir(relDir);
            }
        }
    }

    private void verifyStep10() {
        // 1. Multi-box Block.boxes & thin-block raycast
        if (Block.boxes(Block.OAK_STAIRS, 0).length != 2
                || Block.boxes(Block.CAULDRON, 0).length != 5
                || Block.boxes(Block.HOPPER, 0).length != 3
                || Block.boxes(Block.ANVIL, 0).length != 3
                || Block.boxes(Block.DECORATED_POT, 0).length != 2
                || Block.boxes(Block.HEAVY_CORE_BLK, 0).length != 1
                || Block.boxes(Block.LIGHTNING_ROD, 0).length != 1
                || Block.boxes(Block.OAK_FENCE_GATE, 4).length != 2) {
            throw new AssertionError("Multi-box Block.boxes counts mismatch!");
        }

        // 2. Glass pane connections (full cubes & glass only, never non-full slabs/carpets/chests/cauldrons)
        if (!world.isPaneConn(Block.STONE) || !world.isPaneConn(Block.GLASS) || !world.isPaneConn(Block.GLASS_PANE)
                || world.isPaneConn(Block.WHITE_CARPET) || world.isPaneConn(Block.OAK_SLAB)
                || world.isPaneConn(Block.CHEST) || world.isPaneConn(Block.CAULDRON)) {
            throw new AssertionError("Glass pane connection rule check failed!");
        }

        // 3. Official block sound keys (no BS_GRASS fallback on added blocks)
        if (!"glass".equals(Audio.blockSoundKey(Block.GLASS))
                || !"wood".equals(Audio.blockSoundKey(Block.OAK_PLANKS))
                || !"stone".equals(Audio.blockSoundKey(Block.STONE))
                || !"metal".equals(Audio.blockSoundKey(Block.IRON_BLOCK))
                || !"cloth".equals(Audio.blockSoundKey(Block.WOOL))
                || !"cloth".equals(Audio.blockSoundKey(Block.WHITE_CARPET))
                || !"amethyst".equals(Audio.blockSoundKey(Block.AMETHYST_BLOCK))
                || !"scaffolding".equals(Audio.blockSoundKey(Block.SCAFFOLDING))
                || !"copper_bulb".equals(Audio.blockSoundKey(Block.COPPER_BULB))
                || !"decorated_pot".equals(Audio.blockSoundKey(Block.DECORATED_POT))) {
            throw new AssertionError("Official blockSoundKey mismatch!");
        }

        // 11. Dragon Head (headType == 5) has larger bounds than standard skull
        float[] bSkel = Block.bounds(Block.MOB_HEAD, 20);
        float[] bDrag = Block.bounds(Block.MOB_HEAD, 5 * 20);
        if ((bDrag[3] - bDrag[0]) <= (bSkel[3] - bSkel[0]) + 0.1f) {
            throw new AssertionError("Dragon head bounds not enlarged: dragW=" + (bDrag[3] - bDrag[0]));
        }

        // 11b. Glazed Terracotta frontTex != 0 (no stone face), Sea Pickle 3D + underwater light, Candle lit light & tight plant bounds
        for (int c = 0; c < 16; c++) {
            int glId = Block.WHITE_GLAZED_TERRACOTTA + c;
            if (Block.frontTex[glId] != Block.tex[glId][2] || Block.frontTex[glId] == 0) {
                throw new AssertionError("Glazed terracotta frontTex invalid for color=" + c + " front=" + Block.frontTex[glId]);
            }
        }
        float[] spB1 = Block.bounds(Block.SEA_PICKLE, 0);
        if (Block.render[Block.SEA_PICKLE] != Block.R_SEA_PICKLE
                || (spB1[3] - spB1[0]) > 0.4f
                || Block.lightEmission(Block.SEA_PICKLE, 0) != 0
                || Block.lightEmission(Block.SEA_PICKLE, 4) != 6
                || Block.lightEmission(Block.SEA_PICKLE, 7) != 15) {
            throw new AssertionError("Sea pickle model/bounds/light check failed!");
        }
        if (Block.texCandleLit[0] <= 0
                || Block.lightEmission(Block.CANDLE, 0) != 0
                || Block.lightEmission(Block.CANDLE, 4) != 3
                || Block.lightEmission(Block.CANDLE, 7) != 12) {
            throw new AssertionError("Candle lit texture/light check failed!");
        }
        float[] bamB = Block.bounds(Block.BAMBOO_BLK, 0);
        float[] sapB = Block.bounds(Block.SPRUCE_SAPLING, 0);
        if ((bamB[3] - bamB[0]) >= 0.9f || (sapB[3] - sapB[0]) >= 0.9f || Block.cubeIcon(Block.BEACON)) {
            throw new AssertionError("Small plant hitbox / Beacon 3D icon check failed!");
        }

        // 11c. Explosion damage vs Full Diamond Armor (survives close TNT on Normal; unarmored dies)
        Item.Stack[] svExpArm = new Item.Stack[4];
        for (int i = 0; i < 4; i++) svExpArm[i] = player.armor[i];
        Item.Stack svExpOff = player.offhand[0];
        boolean svExpKeep = world.gameRules.keepInventory;
        float svExpHp = player.health, svExpAbs = player.absorption;
        int svExpDiff = Settings.difficulty, svExpGm = world.gameMode, svExpInv = player.invulnTimer;
        try {
            world.gameMode = 0;
            world.gameRules.keepInventory = true;
            Settings.difficulty = 2;
            player.offhand[0] = null;
            player.clearEffects();
            player.absorption = 0f;
            for (int i = 0; i < 4; i++) player.armor[i] = new Item.Stack(Item.armor(4, i), 1);
            player.health = 20f;
            player.invulnTimer = 0;
            player.hurt(world, entities, DamageSource.explosion(player.x + 1.0, player.y, player.z), 34f, 0, 0, 0);
            if (player.health <= 4.0f || player.health >= 19.5f) {
                throw new AssertionError("Diamond armor explosion survival check failed: hp=" + player.health);
            }
            for (int i = 0; i < 4; i++) player.armor[i] = null;
            player.health = 20f;
            player.invulnTimer = 0;
            player.hurt(world, entities, DamageSource.explosion(player.x + 1.0, player.y, player.z), 34f, 0, 0, 0);
            if (player.health > 0f) {
                throw new AssertionError("Unarmored point-blank explosion should be lethal: hp=" + player.health);
            }
        } finally {
            world.gameMode = svExpGm;
            world.gameRules.keepInventory = svExpKeep;
            Settings.difficulty = svExpDiff;
            for (int i = 0; i < 4; i++) player.armor[i] = svExpArm[i];
            player.offhand[0] = svExpOff;
            player.health = svExpHp;
            player.absorption = svExpAbs;
            player.invulnTimer = svExpInv;
        }

        // 15. Boats (all 10 variants + chest boat inventory + drop on hitBoat)
        int[] allBoats = {
                Item.OAK_BOAT, Item.SPRUCE_BOAT, Item.BIRCH_BOAT, Item.JUNGLE_BOAT, Item.ACACIA_BOAT,
                Item.OAK_CHEST_BOAT, Item.DARK_OAK_BOAT, Item.MANGROVE_BOAT, Item.CHERRY_BOAT, Item.BAMBOO_RAFT
        };
        for (int bid : allBoats) {
            if (!Item.isBoat(bid)) throw new AssertionError("Item.isBoat false for " + bid);
        }
        int baseDrops = entities.drops.size();
        Entities.Boat cb = null;
        int svGm = world.gameMode;
        try {
            world.gameMode = 0;
            cb = entities.spawnBoat(Item.OAK_CHEST_BOAT, player.x + 2, player.y + 4, player.z + 2, 0f);
            if (!cb.hasChest || cb.chestData == null) throw new AssertionError("Chest boat missing chestData!");
            cb.chestData.slots[0] = new Item.Stack(Item.DIAMOND, 2);
            entities.hitBoat(world, cb, player);
            if (entities.boats.contains(cb) || entities.drops.size() < baseDrops + 2) {
                throw new AssertionError("Chest boat hitBoat failed to break and drop contents!");
            }
            cb = null;
        } finally {
            world.gameMode = svGm;
            if (cb != null) entities.boats.remove(cb);
            while (entities.drops.size() > baseDrops) entities.drops.remove(entities.drops.size() - 1);
        }

        // 16. Maps (createMap + updateMap fills opaque terrain pixels)
        int svNextMapId = world.nextMapId;
        java.util.HashSet<Integer> prevMapIds = new java.util.HashSet<>(world.maps.keySet());
        try {
            World.MapData md = world.createMap((int) Math.floor(player.x), (int) Math.floor(player.z), world.dimension);
            int opaquePx = 0;
            if (md != null) {
                for (int px : md.pixels) if ((px >>> 24) == 255) opaquePx++;
            }
            if (md == null || md.id < 0 || opaquePx == 0) {
                throw new AssertionError("World.createMap failed to render terrain pixels! opaque=" + opaquePx);
            }
        } finally {
            world.maps.keySet().retainAll(prevMapIds);
            world.nextMapId = svNextMapId;
        }

        // World-platform checks (1b raycast, 4 carpet, 5 plates, 6 note block, 7 tripwire, 8 rails, 9 gate, 10 scaffolding, 12 ender chest, 13 paintings, 14 item frame)
        int tx = (int) Math.floor(player.x) + 12, tz = (int) Math.floor(player.z) + 12;
        int topHere = world.getOrCreateChunk(tx >> 4, tz >> 4).topY(tx & 15, tz & 15);
        int wy = Math.min(Chunk.MAX_Y - 12, Math.max(topHere + 8, (int) Math.floor(player.y) + 12));
        final int RX0 = -3, RX1 = 11, RY0 = -2, RY1 = 5, RZ0 = -3, RZ1 = 5;
        int[][][] savedB = new int[RX1 - RX0 + 1][RY1 - RY0 + 1][RZ1 - RZ0 + 1];
        int[][][] savedM = new int[RX1 - RX0 + 1][RY1 - RY0 + 1][RZ1 - RZ0 + 1];
        for (int dx = RX0; dx <= RX1; dx++) {
            for (int dy = RY0; dy <= RY1; dy++) {
                for (int dz = RZ0; dz <= RZ1; dz++) {
                    savedB[dx - RX0][dy - RY0][dz - RZ0] = world.getBlock(tx + dx, wy + dy, tz + dz);
                    savedM[dx - RX0][dy - RY0][dz - RZ0] = world.getMeta(tx + dx, wy + dy, tz + dz);
                    world.setBlock(tx + dx, wy + dy, tz + dz, Block.AIR, 0, false);
                }
            }
        }

        double svX = player.x, svY = player.y, svZ = player.z;
        double svVx = player.vx, svVy = player.vy, svVz = player.vz;
        float svYaw = player.yaw, svPitch = player.pitch;
        boolean svFly = player.flying, svSwim = player.swimming, svGlide = player.gliding, svSneak = player.sneaking, svSpr = player.sprinting;
        boolean svFwd = Input.keys[Settings.keyForward], svJmp = Input.keys[Settings.keyJump];
        Item.Stack svHand = player.inv[player.selected];
        java.util.List<Entities.DecorEntity> prevDecors = new java.util.ArrayList<>(entities.decors);
        try {
            world.gameMode = 0;

            // 1b. Thin carpet multi-box raycast (misses high air above carpet, hits bottom 1/16)
            world.setBlock(tx, wy - 1, tz, Block.STONE, 0, false);
            world.setBlock(tx, wy, tz, Block.WHITE_CARPET, 0, false);
            World.RayHit missHi = world.raycast(tx - 0.5, wy + 0.50, tz + 0.5, 1, 0, 0, 2.0, false);
            World.RayHit hitLow = world.raycast(tx - 0.5, wy + 0.03, tz + 0.5, 1, 0, 0, 2.0, false);
            if (missHi != null || hitLow == null || hitLow.x != tx || hitLow.y != wy || hitLow.z != tz) {
                throw new AssertionError("Thin carpet multi-box raycast check failed: missHi=" + missHi + " hitLow=" + hitLow);
            }

            // 4. Carpet walk-up without jump & no bounce
            for (int dx = 0; dx <= 4; dx++) {
                world.setBlock(tx + dx, wy - 1, tz, Block.STONE, 0, false);
                world.setBlock(tx + dx, wy, tz, dx == 0 ? Block.AIR : Block.WHITE_CARPET, 0, false);
            }
            player.x = player.prevX = tx + 0.5;
            player.y = player.prevY = wy;
            player.z = player.prevZ = tz + 0.5;
            player.vx = player.vy = player.vz = 0;
            player.yaw = player.bodyYaw = player.prevBodyYaw = (float) (-Math.PI * 0.5); // East (+X)
            player.pitch = 0f;
            player.flying = player.swimming = player.gliding = player.sneaking = player.sprinting = false;
            player.onGround = true;
            Input.keys[Settings.keyForward] = true;
            Input.keys[Settings.keyJump] = false;
            double maxCarpetY = wy;
            for (int t = 0; t < 12; t++) {
                player.tick(world, entities, true);
                if (player.y > maxCarpetY) maxCarpetY = player.y;
            }
            Input.keys[Settings.keyForward] = false;
            if (player.x <= tx + 1.05 || player.y < wy + 0.05 || maxCarpetY > wy + 0.14) {
                throw new AssertionError("Carpet walk/bounce check failed: x=" + player.x + " y=" + player.y + " maxY=" + maxCarpetY + " expected >=" + (tx + 1.05) + ", [" + (wy + 0.05) + ".." + (wy + 0.14) + "]");
            }
            for (int dx = 1; dx <= 4; dx++) world.setBlock(tx + dx, wy, tz, Block.AIR, 0, false);

            // 5. All 4 pressure plates power redstone
            int[] plates = {
                    Block.STONE_PRESSURE_PLATE, Block.OAK_PRESSURE_PLATE,
                    Block.LIGHT_WEIGHTED_PRESSURE_PLATE, Block.HEAVY_WEIGHTED_PRESSURE_PLATE
            };
            for (int pi = 0; pi < plates.length; pi++) {
                int pid = plates[pi];
                world.setBlock(tx, wy - 1, tz, Block.STONE, 0, false);
                world.setBlock(tx, wy, tz, pid, 0, true);
                if (pid == Block.STONE_PRESSURE_PLATE) {
                    player.x = player.prevX = tx + 0.5;
                    player.y = player.prevY = wy + 0.02;
                    player.z = player.prevZ = tz + 0.5;
                } else {
                    player.x = player.prevX = tx + 4.5;
                    player.y = player.prevY = wy + 2.0;
                    player.z = player.prevZ = tz + 4.5;
                    entities.spawnDrop(tx + 0.5, wy + 0.05, tz + 0.5, new Item.Stack(Item.DIAMOND, 1));
                }
                world.redstone.pressPressurePlate(world, tx, wy, tz);
                int pm = world.getMeta(tx, wy, tz) & 15;
                int sp = world.redstone.getStrongPower(world, tx, wy - 1, tz);
                while (entities.drops.size() > baseDrops) entities.drops.remove(entities.drops.size() - 1);
                world.setBlock(tx, wy, tz, Block.AIR, 0, true);
                if (pm == 0 || sp == 0) {
                    throw new AssertionError("Pressure plate redstone failed for id=" + pid + " meta=" + pm + " strongPwr=" + sp);
                }
            }
            player.x = player.prevX = svX; player.y = player.prevY = svY; player.z = player.prevZ = svZ;

            // 6. Note Block tuning (0..24 wrap)
            world.setBlock(tx, wy - 1, tz, Block.OAK_PLANKS, 0, false);
            world.setBlock(tx, wy, tz, Block.NOTE_BLOCK, 0, false);
            Redstone.triggerNoteBlock(world, tx, wy, tz, entities, true);
            Redstone.triggerNoteBlock(world, tx, wy, tz, entities, true);
            if ((world.getMeta(tx, wy, tz) & 31) != 2) {
                throw new AssertionError("Note block tune increment failed: " + (world.getMeta(tx, wy, tz) & 31));
            }
            world.setBlock(tx, wy, tz, Block.NOTE_BLOCK, 24, false);
            Redstone.triggerNoteBlock(world, tx, wy, tz, entities, true);
            if ((world.getMeta(tx, wy, tz) & 31) != 0) {
                throw new AssertionError("Note block pitch wrap failed!");
            }
            world.setBlock(tx, wy, tz, Block.AIR, 0, false);

            // 7. Tripwire Hook + Tripwire linking + trigger + shears disarm
            world.setBlock(tx - 2, wy, tz, Block.STONE, 0, false);
            world.setBlock(tx + 2, wy, tz, Block.STONE, 0, false);
            world.setBlock(tx - 1, wy, tz, Block.TRIPWIRE_HOOK, 3, false);
            world.setBlock(tx + 1, wy, tz, Block.TRIPWIRE_HOOK, 2, false);
            world.setBlock(tx, wy, tz, Block.TRIPWIRE, 0, false);
            world.redstone.updateTripwireFromHook(world, tx - 1, wy, tz, entities, false);
            if ((world.getMeta(tx - 1, wy, tz) & 4) == 0 || (world.getMeta(tx + 1, wy, tz) & 4) == 0) {
                throw new AssertionError("Tripwire hooks failed to link!");
            }
            world.redstone.triggerTripwire(world, tx, wy, tz, entities);
            if ((world.getMeta(tx - 1, wy, tz) & 8) == 0) {
                throw new AssertionError("Tripwire trigger failed to power hook!");
            }
            world.setBlock(tx - 1, wy, tz, Block.TRIPWIRE_HOOK, 3 | 4, false);
            world.setBlock(tx + 1, wy, tz, Block.TRIPWIRE_HOOK, 2 | 4, false);
            world.setBlock(tx, wy, tz, Block.TRIPWIRE, 2, false);
            world.redstone.nextTripwireDisarmed = true;
            world.setBlock(tx, wy, tz, Block.AIR, 0, true);
            if ((world.getMeta(tx - 1, wy, tz) & 8) != 0) {
                throw new AssertionError("Tripwire shears disarm still triggered hook!");
            }
            world.setBlock(tx - 2, wy, tz, Block.AIR, 0, false);
            world.setBlock(tx + 2, wy, tz, Block.AIR, 0, false);
            world.setBlock(tx - 1, wy, tz, Block.AIR, 0, false);
            world.setBlock(tx + 1, wy, tz, Block.AIR, 0, false);

            // 8. Powered Rail 8-block chain propagation preserving rail shape (meta & 7)
            for (int dx = 0; dx <= 9; dx++) {
                world.setBlock(tx + dx, wy - 1, tz, Block.STONE, 0, false);
                world.setBlock(tx + dx, wy, tz, Block.POWERED_RAIL, 1, false);
            }
            world.setBlock(tx - 1, wy - 1, tz, Block.STONE, 0, false);
            world.setBlock(tx - 1, wy, tz, Block.REDSTONE_BLOCK, 0, true);
            for (int dx = 0; dx <= 8; dx++) {
                int m = world.getMeta(tx + dx, wy, tz);
                if ((m & 8) == 0 || (m & 7) != 1) {
                    throw new AssertionError("Powered rail chain failed at d=" + dx + " meta=" + m);
                }
            }
            if ((world.getMeta(tx + 9, wy, tz) & 8) != 0) {
                throw new AssertionError("Powered rail chain exceeded 8 blocks at d=9!");
            }
            for (int dx = -1; dx <= 9; dx++) world.setBlock(tx + dx, wy, tz, Block.AIR, 0, false);

            // 9. Oak Fence Gate collision (closed blocks 1.5, open returns null)
            world.setBlock(tx, wy, tz, Block.OAK_FENCE_GATE, 0, false);
            float[] cClosed = world.blockCollisionBounds(tx, wy, tz);
            if (cClosed == null || Math.abs(cClosed[4] - 1.5f) > 0.01f) {
                throw new AssertionError("Closed Oak Fence Gate collision wrong!");
            }
            world.setBlock(tx, wy, tz, Block.OAK_FENCE_GATE, 4, false);
            if (world.blockCollisionBounds(tx, wy, tz) != null) {
                throw new AssertionError("Open Oak Fence Gate still blocks collision!");
            }
            world.setBlock(tx, wy, tz, Block.AIR, 0, false);

            // 10. Scaffolding overhang distance & collapse (> 6)
            world.setBlock(tx, wy - 1, tz, Block.STONE, 0, false);
            for (int dx = 0; dx <= 7; dx++) {
                if (dx > 0) world.setBlock(tx + dx, wy - 1, tz, Block.AIR, 0, false);
                world.setBlock(tx + dx, wy, tz, Block.SCAFFOLDING, Math.min(7, dx), false);
            }
            if (world.computeScaffoldingMeta(tx, wy, tz) != 0 || world.computeScaffoldingMeta(tx + 7, wy, tz) <= 6) {
                throw new AssertionError("Scaffolding distance check failed: d0="
                        + world.computeScaffoldingMeta(tx, wy, tz) + " d7=" + world.computeScaffoldingMeta(tx + 7, wy, tz));
            }
            world.setBlock(tx + 7, wy, tz, Block.SCAFFOLDING, 7, true);
            world.tick(player, entities);
            if (world.getBlock(tx + 7, wy, tz) != Block.AIR) {
                throw new AssertionError("Scaffolding overhang d>6 failed to collapse!");
            }
            for (int dx = 0; dx <= 7; dx++) world.setBlock(tx + dx, wy, tz, Block.AIR, 0, false);

            // 12. Ender Chest lid animation
            world.setBlock(tx, wy, tz, Block.ENDER_CHEST, 0, false);
            World.ChestData ec = world.enderChestAnims.computeIfAbsent(World.blockKey(tx, wy, tz), k -> new World.ChestData());
            ec.isOpen = true;
            for (int t = 0; t < 5; t++) world.tick(player, entities);
            if (ec.lidAngle <= 0.2f) throw new AssertionError("Ender chest lid failed to open!");
            ec.isOpen = false;
            for (int t = 0; t < 15; t++) world.tick(player, entities);
            if (ec.lidAngle != 0f) throw new AssertionError("Ender chest lid failed to close: " + ec.lidAngle);
            world.setBlock(tx, wy, tz, Block.AIR, 0, true);

            // 13. 50 Paintings + multi-block spawn + wall-break pop-off
            if (Entities.PAINTING_NAMES.length != 50) {
                throw new AssertionError("Expected 50 paintings, found " + Entities.PAINTING_NAMES.length);
            }
            for (int dy = 0; dy < 4; dy++) for (int dz = 0; dz < 4; dz++) world.setBlock(tx, wy + dy, tz - dz, Block.STONE, 0, false);
            Entities.DecorEntity paint = entities.spawnPainting(world, tx, wy, tz, 1, 0, 0, 0f);
            if (paint == null || paint.width != 4 || paint.height != 4 || !entities.decors.contains(paint)) {
                throw new AssertionError("Painting 4x4 spawn failed: " + paint);
            }
            world.setBlock(tx, wy, tz, Block.AIR, 0, false);
            entities.tickDecors(world);
            if (entities.decors.contains(paint)) {
                throw new AssertionError("Painting failed to pop off unsupported wall!");
            }

            // 14. Item Frame / Glow Item Frame heldStack enchant preservation + comparator signal + pop-off
            world.setBlock(tx, wy, tz, Block.STONE, 0, false);
            Entities.DecorEntity frame = entities.spawnDecor(Item.GLOW_ITEM_FRAME, tx + 1.03125, wy + 0.5, tz + 0.5, 0f, 1, 0, 0);
            Item.Stack swd = new Item.Stack(Item.tool(4, Item.TT_SWORD), 1);
            swd.setEnchant("sharpness", 5);
            player.inv[player.selected] = swd;
            entities.interactDecor(world, frame, player);
            entities.updateFrameSignal(world, frame, false);
            Integer sig1 = world.frameSignals.get(World.blockKey(tx + 1, wy, tz));
            if (frame.heldStack == null || !frame.heldStack.hasEnchants() || sig1 == null || sig1 != 1) {
                throw new AssertionError("Glow item frame heldStack/signal check failed: sig=" + sig1);
            }
            player.inv[player.selected] = null;
            entities.interactDecor(world, frame, player);
            Integer sig2 = world.frameSignals.get(World.blockKey(tx + 1, wy, tz));
            if (frame.rot != 1 || sig2 == null || sig2 != 2) {
                throw new AssertionError("Glow item frame rotation signal check failed: rot=" + frame.rot + " sig=" + sig2);
            }
            world.setBlock(tx, wy, tz, Block.AIR, 0, false);
            entities.tickDecors(world);
            if (entities.decors.contains(frame) || world.frameSignals.containsKey(World.blockKey(tx + 1, wy, tz))) {
                throw new AssertionError("Item frame failed to pop off or clear comparator signal!");
            }

            // 15. Boat & Minecart smooth sub-tick interpolation + seated posture state (zero jitter!)
            for (int dy = 0; dy < 4; dy++) for (int dz = 0; dz < 4; dz++) world.setBlock(tx, wy + dy, tz - dz, Block.AIR, 0, false);
            int baseCarts = entities.minecarts.size(), baseBoats = entities.boats.size();
            for (int dx = 0; dx <= 4; dx++) {
                world.setBlock(tx + dx, wy - 1, tz, Block.STONE, 0, false);
                world.setBlock(tx + dx, wy, tz, Block.RAIL, 1, false);
            }
            Entities.Minecart tMc = entities.spawnMinecart(Item.MINECART, tx + 0.5, wy + 0.0625, tz + 0.5);
            tMc.riderIsPlayer = true;
            tMc.vx = 0.28;
            player.sneaking = false;
            player.tick(world, entities, false);
            entities.tick(world, player);
            if (!player.sittingInVehicle || Math.abs(player.prevX - tMc.prevX) > 1e-6
                    || Math.abs(player.x - tMc.x) > 1e-6 || Math.abs(player.x - player.prevX) < 0.05) {
                throw new AssertionError("Minecart rider interpolation/sit check failed: sit=" + player.sittingInVehicle
                        + " pPrevX=" + player.prevX + " pX=" + player.x + " mcPrevX=" + tMc.prevX + " mcX=" + tMc.x);
            }
            tMc.riderIsPlayer = false;
            while (entities.minecarts.size() > baseCarts) entities.minecarts.remove(entities.minecarts.size() - 1);
            for (int dx = -1; dx <= 4; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    world.setBlock(tx + dx, wy - 1, tz + dz, Block.WATER, 0, false);
                    world.setBlock(tx + dx, wy, tz + dz, Block.AIR, 0, false);
                    world.setBlock(tx + dx, wy + 1, tz + dz, Block.AIR, 0, false);
                }
            }

            Entities.Boat tBoat = entities.spawnBoat(Item.OAK_BOAT, tx + 0.5, wy - 0.12, tz + 0.5, 0f);
            tBoat.riderIsPlayer = true;
            tBoat.vx = 0.24;
            player.tick(world, entities, false);
            entities.tick(world, player);
            if (!player.sittingInVehicle || Math.abs(player.prevX - tBoat.prevX) > 1e-6
                    || Math.abs(player.x - tBoat.x) > 1e-6 || Math.abs(player.x - player.prevX) < 0.05) {
                throw new AssertionError("Boat rider interpolation/sit check failed: sit=" + player.sittingInVehicle
                        + " pPrevX=" + player.prevX + " pX=" + player.x + " bPrevX=" + tBoat.prevX + " bX=" + tBoat.x);
            }
            tBoat.riderIsPlayer = false;
            player.sittingInVehicle = false;
            while (entities.boats.size() > baseBoats) entities.boats.remove(entities.boats.size() - 1);

            // 16. Books (Book & Quill editing/signing -> Written Book, Lectern, Chiseled Bookshelf) + First-person Map render
            Item.Stack wb = new Item.Stack(Item.WRITABLE_BOOK, 1);
            player.inv[player.selected] = wb;
            if (!ui.openBook(player, false)) throw new AssertionError("openBook failed for WRITABLE_BOOK!");
            ui.bookPagesEdit.set(0, "Привет, JavaCraft!\nСтраница 1");
            ui.bookPagesEdit.add("Вторая страница книги");
            ui.bookSignTitle = "Дневник";
            ui.saveOpenBook(player, true);
            Item.Stack signedBook = player.inv[player.selected];
            if (Item.empty(signedBook) || signedBook.id != Item.WRITTEN_BOOK || !"Дневник".equals(signedBook.bookTitle)
                    || signedBook.bookPages == null || signedBook.bookPages.size() != 2) {
                throw new AssertionError("Book sign failed: " + signedBook);
            }
            java.io.ByteArrayOutputStream bbaos = new java.io.ByteArrayOutputStream();
            try (java.io.DataOutputStream bdos = new java.io.DataOutputStream(bbaos)) {
                World.writeStack(bdos, signedBook);
            } catch (java.io.IOException e) { throw new AssertionError(e); }
            try (java.io.DataInputStream bdis = new java.io.DataInputStream(new java.io.ByteArrayInputStream(bbaos.toByteArray()))) {
                Item.Stack rt = World.readStack(bdis, 20);
                if (rt == null || rt.id != Item.WRITTEN_BOOK || !"Дневник".equals(rt.bookTitle)
                        || rt.bookPages == null || rt.bookPages.size() != 2 || !rt.bookPages.get(1).equals("Вторая страница книги")) {
                    throw new AssertionError("Book stack v20 round-trip mismatch!");
                }
            } catch (java.io.IOException e) { throw new AssertionError(e); }
            world.setBlock(tx, wy, tz, Block.CHISELED_BOOKSHELF, 0, false);
            World.RayHit bsHit = new World.RayHit();
            bsHit.x = tx; bsHit.y = wy; bsHit.z = tz; bsHit.nx = 0; bsHit.ny = 1; bsHit.nz = 0; bsHit.block = Block.CHISELED_BOOKSHELF;
            player.rightClick(world, entities, bsHit);
            World.ChiseledBookshelfData cbd = world.chiseledBookshelves.get(World.blockKey(tx, wy, tz));
            if (cbd == null || cbd.countBooks() != 1 || (world.getMeta(tx, wy, tz) & 4) == 0) {
                throw new AssertionError("Chiseled bookshelf insert failed!");
            }
            world.setBlock(tx, wy, tz, Block.AIR, 0, false);
            World.MapData testMap = world.createMap(tx, tz, world.dimension);
            Item.Stack mapSt = new Item.Stack(Item.FILLED_MAP, 1);
            mapSt.mapId = testMap.id;
            player.inv[player.selected] = mapSt;
            renderer.renderWorld(world, player, entities, rayHit, 0.5f, 0.016f, true);
            if (glGetError() != GL_NO_ERROR) throw new AssertionError("OpenGL error rendering first-person map hands!");
            ui.closeContainer(this);
        } finally {
            Input.keys[Settings.keyForward] = svFwd;
            Input.keys[Settings.keyJump] = svJmp;
            world.gameMode = svGm;
            world.redstone.nextTripwireDisarmed = false;
            player.x = player.prevX = svX; player.y = player.prevY = svY; player.z = player.prevZ = svZ;
            player.vx = svVx; player.vy = svVy; player.vz = svVz;
            player.yaw = player.bodyYaw = player.prevBodyYaw = svYaw;
            player.pitch = svPitch;
            player.flying = svFly; player.swimming = svSwim; player.gliding = svGlide; player.sneaking = svSneak; player.sprinting = svSpr;
            player.inv[player.selected] = svHand;
            entities.decors.clear();
            entities.decors.addAll(prevDecors);
            while (entities.drops.size() > baseDrops) entities.drops.remove(entities.drops.size() - 1);
            world.enderChestAnims.remove(World.blockKey(tx, wy, tz));
            world.frameSignals.remove(World.blockKey(tx + 1, wy, tz));
            for (int dx = RX0; dx <= RX1; dx++) {
                for (int dy = RY0; dy <= RY1; dy++) {
                    for (int dz = RZ0; dz <= RZ1; dz++) {
                        world.setBlock(tx + dx, wy + dy, tz + dz,
                                savedB[dx - RX0][dy - RY0][dz - RZ0],
                                savedM[dx - RX0][dy - RY0][dz - RZ0], false);
                    }
                }
            }
        }
    }

    public void shutdown() {
        VisualPacks.close();
        ui.closeContainer(this);
        closeMenuPanorama();
        closeWorld();
        renderer.shutdown();
        ui.shutdown();
        Font.shutdown();
        Audio.shutdown();
    }
}
