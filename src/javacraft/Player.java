package javacraft;

import org.joml.Vector3f;

import java.util.Random;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Player physics, survival stats (health, armor, hunger, oxygen, XP),
 * exact 1.25-block jump arc, creative flight auto-landing, creative break cooldown,
 * separate head/body yaw rotation, auto-jump, inventory, mining, placement, and combat.
 */
public final class Player {
    public static final float HW = 0.30f, HEIGHT = 1.80f, SNEAK_HEIGHT = 1.50f, EYE = 1.62f, SNEAK_EYE = 1.27f;
    public static final double REACH = 5.0;

    public double x, y, z, vx, vy, vz;
    public double prevX, prevY, prevZ;
    public float yaw, pitch;
    public float bodyYaw, prevBodyYaw;

    public boolean onGround, inWater, inLava, eyesInWater, eyesInLava, sneaking, sprinting, flying;
    public boolean inPortal, portalWaitingExit, pendingDimSwitch, pendingEndPortal;
    public float portalTimer, portalOverlay;
    private int portalHumTick;
    private boolean sneakToggled, sprintToggled;
    public float health = 20, baseMaxHealth = 20, food = 20, saturation = 5, exhaustion;
    public float moveSpeedAttr = 0.10f, stepHeightAttr = 0.6f;
    public int air = 300;
    public int xpLevel = 0;
    public float xpProgress = 0f;
    public int hurtTimer, invulnTimer, regenTimer, starveTimer, lavaTimer = 10, fireTicks, fireDmgTick;
    public float lastDamageAmount = 0f;
    public int shieldDisableTicks = 0;
    // Unified Status Effects (all 39 Minecraft 1.21.1 effects) + fast-path timer fields
    public static final class EffectInst {
        public int ticks, amp;
        public boolean hideParticles;
        public EffectInst(int t, int a, boolean h) { ticks = t; amp = a; hideParticles = h; }
    }
    public final java.util.LinkedHashMap<String, EffectInst> effects = new java.util.LinkedHashMap<>();
    public final java.util.HashSet<String> tags = new java.util.HashSet<>();
    public double reachBlockAttr = REACH, reachEntityAttr = 3.8;
    public float attackDmgAttr = 0f, attackSpeedAttr = 0f, knockbackResAttr = 0f, gravityAttr = 0.08f, jumpStrengthAttr = 0.42f, scaleAttr = 1.0f;
    public float absorption, nauseaOverlay;
    public int absorptionTicks, regenTicks, regenAmp, fireResTicks, resistTicks, resistAmp, slowFallingTicks;
    public int poisonTicks, poisonAmp, hungerTicks, hungerAmp, nauseaTicks, nightVisionTicks, blindnessTicks;
    public int speedTicks, speedAmp, strengthTicks, strengthAmp, hasteTicks, hasteAmp, weaknessTicks, weaknessAmp;
    public int miningFatigueTicks, miningFatigueAmp, levitationTicks, levitationAmp;
    public int witherTicks, witherTimer, slownessTicks, slownessAmp, darknessTicks, dolphinsGraceTicks, badOmenTicks;
    public int jumpBoostTicks, jumpBoostAmp, waterBreathingTicks, invisibilityTicks, healthBoostTicks, healthBoostAmp;
    public int conduitPowerTicks, saturationTicks, saturationAmp, glowingTicks, luckTicks, luckAmp, unluckTicks;
    public int raidOmenTicks, trialOmenTicks, windChargedTicks, weavingTicks, oozingTicks, infestedTicks, heroTicks;
    public int badOmenAmp = 1, raidOmenAmp = 1, heroAmp = 1;
    // Mount, shield, totem & phantom/warden timers
    public Entities.Mob ridingMob;
    public boolean sittingInVehicle;
    public int ridingMountCooldown, dashCooldownTicks, shieldBlockTicks;
    public int windChargeCooldown, enderPearlCooldown, chorusFruitCooldown;
    public int sleeplessTicks, totemAnimTicks, turtleAirTicks, vibCooldown;
    public float totemOffX, totemOffY;
    public boolean totemJustUsed;
    public float spectatorSpeed = 0.42f;
    public boolean gliding, swimming, proneUnderCeiling, usingSpyglass, hasLastDeath;
    public boolean usingBow, usingCrossbow, usingTrident;
    public int bowUseTicks, tridentUseTicks;
    private boolean bowUseOffhand, cbMidSfx, cbEndSfx, tridentUseOffhand;
    private int bowStartSlot = -1, tridentStartSlot = -1;
    public float swimAnim = 0f, prevSwimAnim = 0f;
    private int swimSoundTick = 0;
    public float elytraRotX = 0.2618f, elytraRotY = 0f, elytraRotZ = 0.2618f;
    public float glideRoll = 0f, prevGlideRoll = 0f, prevYawForRoll = 0f;
    public int fireworkBoostTicks = 0, glideTicks = 0;
    public double lastDeathX, lastDeathY, lastDeathZ;
    public int lastDeathDim;
    public double fallStartY, fallDistance;
    public boolean falling, onLadder;
    public int freezeTicks;
    public boolean fishingCast, fishingCastOffhand, sleeping;
    public int sleepTimer, sleepBedX, sleepBedY, sleepBedZ;
    private int suffocTimer, freezeDmgTimer, magmaTimer, campfireTimer, berryTimer, voidTimer;

    // Inventory: 0..8 hotbar, 9..35 main; armor: 0=helmet,1=chest,2=legs,3=boots; offhand: [0]
    public final Item.Stack[] inv = new Item.Stack[36];
    public final Item.Stack[] armor = new Item.Stack[4];
    public final Item.Stack[] offhand = new Item.Stack[1];
    public final Item.Stack[] craft2x2 = new Item.Stack[4];
    public Item.Stack cursor;
    public int selected = 0;

    // Mining state
    public boolean mining;
    public int mineX, mineY, mineZ;
    public float mineProgress;
    public int breakCooldown;
    private int digSoundTick;
    private int honeySlideSoundTimer;

    // Animations & cooldowns (with prev* values for silky-smooth frame interpolation!)
    public float swingAnim, prevSwingAnim, eatTimer, prevEatTimer, sneakAnim, shieldBlockAnim;
    public float bobPhase, prevBobPhase, bobAmount, prevBobAmount, walkPhase, prevWalkPhase, walkAmount, prevWalkAmount;
    public float equippedProgress = 1f, prevEquippedProgress = 1f;
    public int attackStrengthTicks = 20, prevAttackStrengthTicks = 20;
    private int lastHeldSlot = -1, lastHeldId = -1;
    public int pendingSignX = Integer.MIN_VALUE, pendingSignY, pendingSignZ;
    public boolean pendingBookOpen, pendingBookOffhand;
    public int placeCooldown, attackCooldown;
    private double stepDist;
    private double lastSpaceTime, lastWTime;
    public String selectedNameText = "";
    public float selectedNameTimer;

    private final Random rand = new Random();

    private World lastWorld;
    private Entities lastEntities;

    public void resetForNewWorld(World world) {
        dismountMob();
        world.ensureDrySpawn(true);
        x = prevX = world.spawnX;
        y = prevY = world.spawnY;
        z = prevZ = world.spawnZ;
        vx = vy = vz = 0;
        yaw = bodyYaw = prevBodyYaw = 0;
        pitch = 0;
        health = 20; food = 20; saturation = 5; exhaustion = 0; air = 300;
        xpLevel = 0; xpProgress = 0;
        pendingSignX = Integer.MIN_VALUE; pendingBookOpen = false; pendingBookOffhand = false;
        flying = false; sneaking = false; sprinting = false; gliding = false; swimming = false; proneUnderCeiling = false; usingSpyglass = false; sittingInVehicle = false; sneakAnim = 0f; swimAnim = prevSwimAnim = 0f;
        sleeping = false; sleepTimer = 0;
        usingBow = false; usingCrossbow = false; usingTrident = false; fishingCast = false; fishingCastOffhand = false;
        hasLastDeath = false;
        inPortal = false; portalWaitingExit = false; pendingDimSwitch = false; pendingEndPortal = false;
        portalTimer = 0f; portalOverlay = 0f; portalHumTick = 0;
        hurtTimer = invulnTimer = breakCooldown = fireTicks = fireDmgTick = 0;
        lastDamageAmount = 0f;
        shieldDisableTicks = 0;
        windChargeCooldown = enderPearlCooldown = chorusFruitCooldown = 0;
        lavaTimer = 10;
        fallDistance = 0.0; falling = false; onLadder = false; freezeTicks = 0;
        suffocTimer = freezeDmgTimer = magmaTimer = campfireTimer = berryTimer = voidTimer = 0;
        clearEffects();
        tags.clear();
        baseMaxHealth = 20f;
        moveSpeedAttr = 0.10f; stepHeightAttr = 0.6f;
        reachBlockAttr = REACH; reachEntityAttr = 3.8;
        attackDmgAttr = 0f; attackSpeedAttr = 0f; knockbackResAttr = 0f;
        gravityAttr = 0.08f; jumpStrengthAttr = 0.42f; scaleAttr = 1.0f;
        for (int i = 0; i < 36; i++) inv[i] = null;
        for (int i = 0; i < 4; i++) { armor[i] = null; craft2x2[i] = null; }
        offhand[0] = null;
        cursor = null;
        selected = 0;

        onSelectChanged();
    }

    public boolean alive() { return health > 0; }

    void tickHunger(World world, Entities entities) {
        if (Settings.difficulty == 0) {
            food = 20; saturation = 5; exhaustion = 0;
            if (world.gameRules.naturalRegeneration && health < maxHealth() && (++regenTimer >= 20)) { regenTimer = 0; health = Math.min(maxHealth(), health + 1); }
        } else {
            while (exhaustion >= 4.0f) {
                exhaustion -= 4.0f;
                if (saturation > 0) saturation = Math.max(0, saturation - 1f);
                else food = Math.max(0, food - 1f);
            }
            if (world.gameRules.naturalRegeneration && food >= 20 && saturation > 0 && health < maxHealth()) {
                if (++regenTimer >= 10) {
                    regenTimer = 0;
                    float cost = Math.min(6f, saturation);
                    health = Math.min(maxHealth(), health + cost / 6f);
                    exhaustion += cost;
                }
            } else if (world.gameRules.naturalRegeneration && food >= 18 && health < maxHealth()) {
                // Java Edition slow regen: +1 HP every 80 ticks (4.0s) while food >= 18
                if (++regenTimer >= 80) { regenTimer = 0; health = Math.min(maxHealth(), health + 1); exhaustion += 6.0f; }
            } else regenTimer = 0;

            float minStarveHp = Settings.difficulty == 1 ? 10 : (Settings.difficulty == 2 ? 1 : 0);
            if (food <= 0 && health > minStarveHp) {
                if (++starveTimer >= 80) { starveTimer = 0; hurt(world, entities, DamageSource.starve(), Math.min(1f, health - minStarveHp), 0, 0, 0); }
            } else starveTimer = 0;
        }
    }

    public float maxHealth() {
        float mh = baseMaxHealth;
        if (healthBoostTicks > 0) mh += 4f * Math.max(1, healthBoostAmp);
        return Math.max(1f, mh);
    }

    public int armorPoints() {
        int total = 0;
        for (int i = 0; i < 4; i++) {
            if (!Item.empty(armor[i])) total += Item.armorDefense(armor[i].id);
        }
        return Math.min(20, total);
    }

    public float armorToughness() {
        float total = 0f;
        for (int i = 0; i < 4; i++) {
            if (!Item.empty(armor[i])) total += Item.armorToughness(armor[i].id);
        }
        return total;
    }

    public boolean hasLeatherArmor() {
        for (int i = 0; i < 4; i++) {
            if (!Item.empty(armor[i]) && Item.armorMat(armor[i].id) == 0) return true;
        }
        return false;
    }

    public boolean hasLeatherBoots() {
        return !Item.empty(armor[3]) && Item.armorMat(armor[3].id) == 0;
    }

    public boolean hasFrostWalker() {
        return !Item.empty(armor[3]) && armor[3].getEnchant("frost_walker") > 0;
    }

    public boolean hasAquaAffinity() {
        return !Item.empty(armor[0]) && armor[0].getEnchant("aqua_affinity") > 0;
    }

    public int respirationLevel() {
        return Item.empty(armor[0]) ? 0 : armor[0].getEnchant("respiration");
    }

    public int calcEpf(DamageSource src) {
        int epf = 0;
        for (int i = 0; i < 4; i++) {
            Item.Stack st = armor[i];
            if (Item.empty(st)) continue;
            epf += st.getEnchant("protection");
            if (src.isFire) epf += st.getEnchant("fire_protection") * 2;
            if (src.isExplosion) epf += st.getEnchant("blast_protection") * 2;
            if (src.isProjectile) epf += st.getEnchant("projectile_protection") * 2;
            if (src.isFall) epf += st.getEnchant("feather_falling") * 3;
        }
        return Math.min(20, epf);
    }

    public static int xpForNextLevel(int level) {
        if (level <= 15) return 2 * level + 7;
        if (level <= 30) return 5 * level - 38;
        return 9 * level - 158;
    }

    public void addXp(float amount) {
        float rem = amount;
        if (rem >= 1f) {
            int pts = Math.round(rem);
            java.util.ArrayList<Item.Stack> cand = new java.util.ArrayList<>();
            Item.Stack h = held();
            if (!Item.empty(h) && h.damage > 0 && h.getEnchant("mending") > 0) cand.add(h);
            if (!Item.empty(offhand[0]) && offhand[0].damage > 0 && offhand[0].getEnchant("mending") > 0) cand.add(offhand[0]);
            for (int i = 0; i < 4; i++) {
                if (!Item.empty(armor[i]) && armor[i].damage > 0 && armor[i].getEnchant("mending") > 0) cand.add(armor[i]);
            }
            if (!cand.isEmpty()) {
                Item.Stack pick = cand.get(rand.nextInt(cand.size()));
                int repair = Math.min(pick.damage, pts * 2);
                pick.damage -= repair;
                int usedXp = (repair + 1) / 2;
                rem = Math.max(0f, rem - usedXp);
                Audio.xpOrb();
                if (rem <= 0f) return;
            }
        }
        boolean leveled = false;
        if (rem > 0f) {
            while (rem > 0f) {
                int req = xpForNextLevel(xpLevel);
                float need = (1f - xpProgress) * req;
                if (rem >= need) {
                    rem -= need;
                    xpLevel++;
                    xpProgress = 0f;
                    leveled = true;
                } else {
                    xpProgress += rem / req;
                    rem = 0f;
                }
            }
        } else if (rem < 0f) {
            while (rem < 0f) {
                float curPts = xpProgress * xpForNextLevel(xpLevel);
                if (-rem <= curPts) {
                    xpProgress += rem / xpForNextLevel(xpLevel);
                    rem = 0f;
                } else if (xpLevel > 0) {
                    rem += curPts;
                    xpLevel--;
                    xpProgress = 1f;
                } else {
                    xpProgress = 0f;
                    rem = 0f;
                }
            }
        }
        if (xpProgress < 0f) xpProgress = 0f;
        if (leveled) Audio.levelUp();
        else if (amount > 0) Audio.xpOrb();
    }

    public void respawn(World world) {
        respawn(world, lastEntities);
    }

    public void respawn(World world, Entities entities) {
        double rx = Double.NaN, ry = 0, rz = 0;
        health = maxHealth(); food = 20; saturation = 5; air = 300;
        exhaustion = 0; regenTimer = starveTimer = 0;
        dismountMob();
        if (entities != null) entities.dismountVehicles();
        if (world.hasAnchorSpawn) {
            if (world.dimension != 1) {
                world.switchDimension(1, this, entities,
                        world.anchorSpawnX + 0.5, world.anchorSpawnY + 1.0, world.anchorSpawnZ + 0.5);
            }
            world.getOrCreateChunk(world.anchorSpawnX >> 4, world.anchorSpawnZ >> 4);
            int am = world.getMeta(world.anchorSpawnX, world.anchorSpawnY, world.anchorSpawnZ) & 7;
            if (world.getBlock(world.anchorSpawnX, world.anchorSpawnY, world.anchorSpawnZ) == Block.RESPAWN_ANCHOR && am > 0) {
                world.setBlock(world.anchorSpawnX, world.anchorSpawnY, world.anchorSpawnZ, Block.RESPAWN_ANCHOR, am - 1, true);
                Audio.portalTravel();
                int[][] dirs = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] d : dirs) {
                    int ax = world.anchorSpawnX + d[0], az = world.anchorSpawnZ + d[1];
                    int baseY = (d[0] == 0 && d[1] == 0) ? world.anchorSpawnY + 1 : world.anchorSpawnY;
                    if (!Block.solid[world.getBlock(ax, baseY, az)] && !Block.solid[world.getBlock(ax, baseY + 1, az)]) {
                        rx = ax + 0.5; ry = baseY; rz = az + 0.5;
                        break;
                    }
                }
                if (Double.isNaN(rx)) { rx = world.anchorSpawnX + 0.5; ry = world.anchorSpawnY + 1.0; rz = world.anchorSpawnZ + 0.5; }
            } else {
                world.hasAnchorSpawn = false;
                pendingBedWarning = "Ваш якорь возрождения сломан или разряжен";
            }
        }
        if (Double.isNaN(rx)) {
            if (world.dimension != 0) {
                double dx = world.hasBedSpawn ? (world.bedSpawnX + 0.5) : world.spawnX;
                double dy = world.hasBedSpawn ? (world.bedSpawnY + 1.0) : world.spawnY;
                double dz = world.hasBedSpawn ? (world.bedSpawnZ + 0.5) : world.spawnZ;
                world.switchDimension(0, this, entities, dx, dy, dz);
            }
            if (world.hasBedSpawn) {
                world.getOrCreateChunk(world.bedSpawnX >> 4, world.bedSpawnZ >> 4);
                boolean bedOk = Block.isBed(world.getBlock(world.bedSpawnX, world.bedSpawnY, world.bedSpawnZ));
                if (bedOk) {
                    boolean clearAbove = world.drySpawnSpace(world.bedSpawnX, world.bedSpawnY+1, world.bedSpawnZ);
                    if (clearAbove) {
                        world.spawnX = world.bedSpawnX + 0.5;
                        world.spawnY = world.bedSpawnY + 1.0;
                        world.spawnZ = world.bedSpawnZ + 0.5;
                    } else {
                        bedOk = false;
                        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                        for (int[] d : dirs) {
                            int ax = world.bedSpawnX + d[0], az = world.bedSpawnZ + d[1];
                            if (Block.solid[world.getBlock(ax, world.bedSpawnY - 1, az)]
                                    && world.drySpawnSpace(ax, world.bedSpawnY, az)) {
                                world.spawnX = ax + 0.5;
                                world.spawnY = world.bedSpawnY;
                                world.spawnZ = az + 0.5;
                                bedOk = true;
                                break;
                            }
                        }
                    }
                }
                if (!bedOk) {
                    world.hasBedSpawn = false;
                    world.findSpawn();
                    pendingBedWarning = "Ваша кровать была сломана или заблокирована";
                }
            }
            if (!world.hasBedSpawn) world.ensureDrySpawn(false);
            rx = world.spawnX; ry = world.spawnY; rz = world.spawnZ;
        }
        x = prevX = rx;
        y = prevY = ry;
        z = prevZ = rz;
        vx = vy = vz = 0;
        health = 20; food = 20; saturation = 5; air = 300;
        exhaustion = 0; regenTimer = starveTimer = 0;
        if (!world.gameRules.keepInventory) { xpLevel = 0; xpProgress = 0; }
        hurtTimer = 0; invulnTimer = 40; falling = false; fallDistance = 0.0; onLadder = false;
        sneakAnim = 0f; swimAnim = prevSwimAnim = 0f; swimming = false; proneUnderCeiling = false; lastDamageAmount = 0f; lastDeathMessage = ""; shieldDisableTicks = 0; freezeTicks = 0;
        windChargeCooldown = enderPearlCooldown = chorusFruitCooldown = 0;
        suffocTimer = freezeDmgTimer = magmaTimer = campfireTimer = berryTimer = voidTimer = 0;
        fireTicks = 0; fireDmgTick = 0; lavaTimer = 10;
        clearEffects();
        sleeplessTicks = 0; totemAnimTicks = 0; turtleAirTicks = 200; dashCooldownTicks = 0; shieldBlockTicks = 0; shieldBlockAnim = 0f;
        ridingMob = null; ridingMountCooldown = 0; sittingInVehicle = false;
        inPortal = false; portalWaitingExit = false; pendingDimSwitch = false; pendingEndPortal = false; portalTimer = 0f; portalOverlay = 0f;
    }

    public void clearEffects() {
        effects.clear();
        absorption = 0f; absorptionTicks = 0;
        regenTicks = 0; regenAmp = 0;
        fireResTicks = 0; resistTicks = 0; resistAmp = 0; slowFallingTicks = 0;
        poisonTicks = 0; poisonAmp = 0;
        hungerTicks = 0; hungerAmp = 0;
        nauseaTicks = 0; nauseaOverlay = 0f;
        nightVisionTicks = 0; blindnessTicks = 0;
        speedTicks = 0; speedAmp = 0; strengthTicks = 0; strengthAmp = 0;
        hasteTicks = 0; hasteAmp = 0; weaknessTicks = 0; weaknessAmp = 0;
        miningFatigueTicks = 0; miningFatigueAmp = 0;
        levitationTicks = 0; levitationAmp = 0;
        witherTicks = 0; witherTimer = 0;
        slownessTicks = 0; slownessAmp = 0; darknessTicks = 0;
        dolphinsGraceTicks = 0; badOmenTicks = 0;
        jumpBoostTicks = 0; jumpBoostAmp = 0;
        waterBreathingTicks = 0; invisibilityTicks = 0;
        healthBoostTicks = 0; healthBoostAmp = 0;
        conduitPowerTicks = 0; saturationTicks = 0; saturationAmp = 0;
        glowingTicks = 0; luckTicks = 0; luckAmp = 0; unluckTicks = 0;
        raidOmenTicks = 0; trialOmenTicks = 0;
        windChargedTicks = 0; weavingTicks = 0; oozingTicks = 0; infestedTicks = 0; heroTicks = 0;
        health = Math.min(health, maxHealth());
    }

    /** Apply any of the 39 Minecraft 1.21.1 status effects (amp is 0-based: 0=I, 1=II). */
    public boolean applyEffect(String rawId, int ticks, int amp0, boolean hideParticles) {
        String id = StatusEffects.normalizeId(rawId);
        StatusEffects.Def def = StatusEffects.get(id);
        if (def == null) return false;
        int lvl = Math.max(1, amp0 + 1);
        int dur = Math.max(1, ticks);
        boolean accepted = true;
        switch (id) {
            case "instant_health":
                health = Math.min(maxHealth(), health + 4f * (1 << Math.min(6, Math.max(0, amp0))));
                return true;
            case "instant_damage":
                hurt(lastWorld, lastEntities, DamageSource.magic(), 6f * (1 << Math.min(6, Math.max(0, amp0))), 0, 0, 0);
                return true;
            case "speed": speedTicks = dur; speedAmp = lvl; break;
            case "slowness": slownessTicks = dur; slownessAmp = lvl; break;
            case "haste": hasteTicks = dur; hasteAmp = lvl; break;
            case "mining_fatigue": accepted = applyMiningFatigue(dur, lvl); break;
            case "strength": strengthTicks = dur; strengthAmp = lvl; break;
            case "jump_boost": jumpBoostTicks = dur; jumpBoostAmp = lvl; break;
            case "nausea": nauseaTicks = dur; break;
            case "regeneration": accepted = applyRegen(dur, lvl); break;
            case "resistance": accepted = applyResistance(dur, amp0); break;
            case "fire_resistance": fireResTicks = dur; break;
            case "water_breathing": waterBreathingTicks = dur; break;
            case "invisibility": invisibilityTicks = dur; break;
            case "blindness": blindnessTicks = dur; break;
            case "night_vision": nightVisionTicks = dur; break;
            case "hunger": accepted = applyHunger(dur, lvl); break;
            case "weakness": weaknessTicks = dur; weaknessAmp = lvl; break;
            case "poison": accepted = applyPoison(dur, lvl); break;
            case "wither": witherTicks = dur; break;
            case "health_boost": healthBoostTicks = dur; healthBoostAmp = lvl; break;
            case "absorption": absorptionTicks = dur; absorption = Math.max(absorption, 4f * lvl); break;
            case "saturation": saturationTicks = dur; saturationAmp = lvl; break;
            case "glowing": glowingTicks = dur; break;
            case "levitation": accepted = applyLevitation(dur, lvl); break;
            case "luck": luckTicks = dur; luckAmp = lvl; break;
            case "unluck": unluckTicks = dur; break;
            case "slow_falling": applySlowFalling(dur); break;
            case "conduit_power": conduitPowerTicks = dur; break;
            case "dolphins_grace": dolphinsGraceTicks = dur; break;
            case "bad_omen": badOmenTicks = dur; badOmenAmp = lvl; break;
            case "hero_of_the_village": heroTicks = dur; heroAmp = lvl; break;
            case "darkness": darknessTicks = dur; break;
            case "raid_omen": raidOmenTicks = dur; raidOmenAmp = lvl; break;
            case "trial_omen": trialOmenTicks = dur; break;
            case "wind_charged": windChargedTicks = dur; break;
            case "weaving": weavingTicks = dur; break;
            case "oozing": oozingTicks = dur; break;
            case "infested": infestedTicks = dur; break;
        }
        if (accepted) effects.put(id, new EffectInst(dur, amp0, hideParticles));
        return accepted;
    }

    public boolean clearEffect(String rawId) {
        String id = StatusEffects.normalizeId(rawId);
        if (effects.remove(id) == null && !hasLegacyEffect(id)) return false;
        switch (id) {
            case "speed": speedTicks = 0; speedAmp = 0; break;
            case "slowness": slownessTicks = 0; slownessAmp = 0; break;
            case "haste": hasteTicks = 0; hasteAmp = 0; break;
            case "mining_fatigue": miningFatigueTicks = 0; miningFatigueAmp = 0; break;
            case "strength": strengthTicks = 0; strengthAmp = 0; break;
            case "jump_boost": jumpBoostTicks = 0; jumpBoostAmp = 0; break;
            case "nausea": nauseaTicks = 0; break;
            case "regeneration": regenTicks = 0; regenAmp = 0; break;
            case "resistance": resistTicks = 0; resistAmp = 0; break;
            case "fire_resistance": fireResTicks = 0; break;
            case "water_breathing": waterBreathingTicks = 0; break;
            case "invisibility": invisibilityTicks = 0; break;
            case "blindness": blindnessTicks = 0; break;
            case "night_vision": nightVisionTicks = 0; break;
            case "hunger": hungerTicks = 0; hungerAmp = 0; break;
            case "weakness": weaknessTicks = 0; weaknessAmp = 0; break;
            case "poison": poisonTicks = 0; poisonAmp = 0; break;
            case "wither": witherTicks = 0; break;
            case "health_boost": healthBoostTicks = 0; healthBoostAmp = 0; health = Math.min(health, maxHealth()); break;
            case "absorption": absorptionTicks = 0; absorption = 0f; break;
            case "saturation": saturationTicks = 0; saturationAmp = 0; break;
            case "glowing": glowingTicks = 0; break;
            case "levitation": levitationTicks = 0; levitationAmp = 0; break;
            case "luck": luckTicks = 0; luckAmp = 0; break;
            case "unluck": unluckTicks = 0; break;
            case "slow_falling": slowFallingTicks = 0; break;
            case "conduit_power": conduitPowerTicks = 0; break;
            case "dolphins_grace": dolphinsGraceTicks = 0; break;
            case "bad_omen": badOmenTicks = 0; break;
            case "hero_of_the_village": heroTicks = 0; break;
            case "darkness": darknessTicks = 0; break;
            case "raid_omen": raidOmenTicks = 0; break;
            case "trial_omen": trialOmenTicks = 0; break;
            case "wind_charged": windChargedTicks = 0; break;
            case "weaving": weavingTicks = 0; break;
            case "oozing": oozingTicks = 0; break;
            case "infested": infestedTicks = 0; break;
        }
        return true;
    }

    private boolean hasLegacyEffect(String id) {
        switch (id) {
            case "regeneration": return regenTicks > 0;
            case "absorption": return absorptionTicks > 0;
            case "resistance": return resistTicks > 0;
            case "fire_resistance": return fireResTicks > 0;
            case "night_vision": return nightVisionTicks > 0;
            case "speed": return speedTicks > 0;
            case "strength": return strengthTicks > 0;
            case "haste": return hasteTicks > 0;
            case "weakness": return weaknessTicks > 0;
            case "slowness": return slownessTicks > 0;
            case "poison": return poisonTicks > 0;
            case "wither": return witherTicks > 0;
            case "darkness": return darknessTicks > 0;
            case "bad_omen": return badOmenTicks > 0;
            case "blindness": return blindnessTicks > 0;
            case "nausea": return nauseaTicks > 0;
            case "hunger": return hungerTicks > 0;
            case "mining_fatigue": return miningFatigueTicks > 0;
            case "levitation": return levitationTicks > 0;
            case "slow_falling": return slowFallingTicks > 0;
            case "dolphins_grace": return dolphinsGraceTicks > 0;
            case "jump_boost": return jumpBoostTicks > 0;
            case "water_breathing": return waterBreathingTicks > 0;
            case "invisibility": return invisibilityTicks > 0;
            case "health_boost": return healthBoostTicks > 0;
            case "conduit_power": return conduitPowerTicks > 0;
            case "saturation": return saturationTicks > 0;
            case "glowing": return glowingTicks > 0;
            case "luck": return luckTicks > 0;
            case "unluck": return unluckTicks > 0;
            case "raid_omen": return raidOmenTicks > 0;
            case "trial_omen": return trialOmenTicks > 0;
            case "wind_charged": return windChargedTicks > 0;
            case "weaving": return weavingTicks > 0;
            case "oozing": return oozingTicks > 0;
            case "infested": return infestedTicks > 0;
            case "hero_of_the_village": return heroTicks > 0;
            default: return false;
        }
    }

    public boolean hasEffect(String rawId) {
        String id = StatusEffects.normalizeId(rawId);
        EffectInst ei = effects.get(id);
        return (ei != null && ei.ticks > 0) || hasLegacyEffect(id);
    }

    /** Returns 0-based amplifier of an active effect, or -1 if absent. */
    public int getEffectAmp(String rawId) {
        String id = StatusEffects.normalizeId(rawId);
        EffectInst ei = effects.get(id);
        if (ei != null && ei.ticks > 0) return ei.amp;
        if (!hasLegacyEffect(id)) return -1;
        switch (id) {
            case "resistance": return Math.max(0, resistAmp);
            case "regeneration": return Math.max(0, regenAmp - 1);
            case "speed": return Math.max(0, speedAmp - 1);
            case "slowness": return Math.max(0, slownessAmp - 1);
            case "haste": return Math.max(0, hasteAmp - 1);
            case "mining_fatigue": return Math.max(0, miningFatigueAmp - 1);
            case "strength": return Math.max(0, strengthAmp - 1);
            case "weakness": return Math.max(0, weaknessAmp - 1);
            case "poison": return Math.max(0, poisonAmp - 1);
            case "hunger": return Math.max(0, hungerAmp - 1);
            case "levitation": return Math.max(0, levitationAmp - 1);
            case "jump_boost": return Math.max(0, jumpBoostAmp - 1);
            case "health_boost": return Math.max(0, healthBoostAmp - 1);
            case "saturation": return Math.max(0, saturationAmp - 1);
            case "luck": return Math.max(0, luckAmp - 1);
            default: return 0;
        }
    }

    public boolean applyResistance(int ticks, int amp) {
        if (amp > resistAmp || (amp == resistAmp && ticks > resistTicks) || resistTicks <= 0) {
            resistAmp = amp;
            resistTicks = ticks;
            return true;
        }
        return false;
    }

    public void applySlowFalling(int ticks) {
        slowFallingTicks = Math.max(slowFallingTicks, ticks);
    }

    public boolean applyRegen(int ticks, int amp) {
        if (amp > regenAmp || (amp == regenAmp && ticks > regenTicks) || regenTicks <= 0) {
            regenAmp = amp; regenTicks = ticks;
            return true;
        }
        return false;
    }

    public boolean applyPoison(int ticks, int amp) {
        if (amp > poisonAmp || (amp == poisonAmp && ticks > poisonTicks) || poisonTicks <= 0) {
            poisonAmp = amp; poisonTicks = ticks;
            return true;
        }
        return false;
    }

    public boolean applyHunger(int ticks, int amp) {
        if (amp > hungerAmp || (amp == hungerAmp && ticks > hungerTicks) || hungerTicks <= 0) {
            hungerAmp = amp; hungerTicks = ticks;
            return true;
        }
        return false;
    }

    public boolean applyMiningFatigue(int ticks, int amp) {
        if (amp > miningFatigueAmp || (amp == miningFatigueAmp && ticks > miningFatigueTicks) || miningFatigueTicks <= 0) {
            miningFatigueAmp = amp; miningFatigueTicks = ticks;
            return true;
        }
        return false;
    }

    public boolean applyLevitation(int ticks, int amp) {
        if (amp > levitationAmp || (amp == levitationAmp && ticks > levitationTicks) || levitationTicks <= 0) {
            levitationAmp = amp; levitationTicks = ticks;
            return true;
        }
        return false;
    }

    // Match the hand used for shield durability when both hands hold shields.
    float shieldPose(boolean mainHand) {
        boolean off = !Item.empty(offhand[0]) && offhand[0].id == Item.SHIELD;
        if (mainHand == off || (mainHand && (Item.empty(held()) || held().id != Item.SHIELD))) return 0f;
        float t = shieldBlockAnim;
        return t * t * (3f - 2f * t);
    }

    public boolean isBlocking() {
        if (shieldBlockTicks <= 0 || shieldDisableTicks > 0) return false;
        return (!Item.empty(inv[selected]) && inv[selected].id == Item.SHIELD)
                || (!Item.empty(offhand[0]) && offhand[0].id == Item.SHIELD);
    }

    public boolean hasGoldArmor() {
        for (int i = 0; i < 4; i++) {
            if (!Item.empty(armor[i]) && Item.armorMat(armor[i].id) == 3) return true;
        }
        return false;
    }

    public boolean wearingCarvedPumpkin() {
        return !Item.empty(armor[0]) && (armor[0].id == Block.CARVED_PUMPKIN || armor[0].id == Block.PUMPKIN);
    }

    public void mountMob(Entities.Mob m) {
        if (m == null || ridingMountCooldown > 0) return;
        if (ridingMob != null) dismountMob();
        ridingMob = m;
        m.riderPlayer = true;
    }

    public void dismountMob() {
        if (ridingMob != null) {
            ridingMob.riderPlayer = false;
            ridingMob = null;
            ridingMountCooldown = 6;
        }
    }

    private boolean tryUseTotem(World world) {
        Item.Stack[] srcArr = null;
        int srcIdx = 0;
        if (!Item.empty(offhand[0]) && offhand[0].id == Item.TOTEM_OF_UNDYING) { srcArr = offhand; srcIdx = 0; }
        else if (!Item.empty(inv[selected]) && inv[selected].id == Item.TOTEM_OF_UNDYING) { srcArr = inv; srcIdx = selected; }
        if (srcArr == null) return false;
        if (world.gameMode != 1) {
            if (--srcArr[srcIdx].count <= 0) srcArr[srcIdx] = null;
            onSelectChanged();
        }
        health = 1.0f;
        clearEffects();
        applyRegen(900, 2);
        absorptionTicks = 100;
        absorption = 4.0f;
        fireResTicks = 800;
        invulnTimer = 20;
        totemAnimTicks = 40;
        totemOffX = (float) ((Math.random() * 2.0 - 1.0) * 0.28);
        totemOffY = (float) ((Math.random() * 2.0 - 1.0) * 0.16);
        totemJustUsed = true;
        Audio.totemUse(x, eyeY(), z);
        world.grantAdvancement("totem_of_undying");
        return true;
    }

    public Item.Stack held() { return inv[selected]; }
    public Item.Stack offhandItem() { return offhand[0]; }

    public void swapOffhand() {
        Item.Stack tmp = inv[selected];
        inv[selected] = offhand[0];
        offhand[0] = tmp;
        eatTimer = 0;
        triggerEquipDrop();
        resetAttackCooldown();
        onSelectChanged();
    }

    private static float lightOf(Item.Stack st) {
        if (Item.empty(st)) return 0f;
        if (st.id == Item.LAVA_BUCKET) return 15f;
        if (Item.isBlock(st.id)) return Block.emission[st.id];
        return 0f;
    }

    public float heldLightLevel() {
        if (!Settings.dynamicLights) return 0f;
        return Math.max(lightOf(held()), lightOf(offhand[0]));
    }

    public void selectSlot(int s) {
        int ns = ((s % 9) + 9) % 9;
        if (ns != selected) {
            selected = ns;
            eatTimer = 0;
            triggerEquipDrop();
            resetAttackCooldown();
            onSelectChanged();
        }
    }

    public void triggerEquipDrop() {
        equippedProgress = 0f;
        prevEquippedProgress = 0f;
    }

    public void resetAttackCooldown() {
        attackStrengthTicks = 0;
        prevAttackStrengthTicks = 0;
    }

    public float getAttackCooldownProgress(float partial) {
        Item.Stack st = held();
        float speed = Math.max(0.1f, Item.attackSpeed(Item.empty(st) ? 0 : st.id) + attackSpeedAttr);
        float tMax = 20.0f / speed;
        float cur = prevAttackStrengthTicks + (attackStrengthTicks - prevAttackStrengthTicks) * partial;
        return Math.max(0f, Math.min(1f, cur / tMax));
    }

    public void onSelectChanged() {
        Item.Stack st = held();
        selectedNameText = Item.empty(st) ? "" : st.displayName();
        selectedNameTimer = selectedNameText.isEmpty() ? 0 : 2.5f;
    }

    public Vector3f lookDir() {
        float cp = (float) Math.cos(pitch);
        return new Vector3f((float) (-Math.sin(yaw) * cp), (float) Math.sin(pitch), (float) (-Math.cos(yaw) * cp)).normalize();
    }

    public double eyeY() {
        return y + ((gliding || swimming || proneUnderCeiling) ? 0.40f
                : (sittingInVehicle ? 1.20f : (sneaking ? SNEAK_EYE : EYE)));
    }

    public boolean canFit(Item.Stack s) {
        if (Item.empty(s)) return true;
        int rem = s.count;
        int max = s.max();
        if (max > 1) {
            for (int i = 0; i < 36; i++) {
                if (inv[i] != null && inv[i].same(s) && inv[i].count < max) {
                    rem -= (max - inv[i].count);
                    if (rem <= 0) return true;
                }
            }
        }
        for (int i = 0; i < 36; i++) {
            if (Item.empty(inv[i])) {
                rem -= max;
                if (rem <= 0) return true;
            }
        }
        return false;
    }

    public boolean addItem(Item.Stack s) {
        if (Item.empty(s)) return true;
        int max = s.max();
        if (max > 1) {
            for (int i = 0; i < 36; i++) {
                if (inv[i] != null && inv[i].same(s) && inv[i].count < max) {
                    int add = Math.min(s.count, max - inv[i].count);
                    inv[i].count += add; s.count -= add;
                    if (s.count <= 0) { onSelectChanged(); return true; }
                }
            }
        }
        for (int i = 0; i < 36; i++) {
            if (Item.empty(inv[i])) {
                int add = Math.min(s.count, max);
                Item.Stack cp = s.copy(); cp.count = add;
                inv[i] = cp;
                s.count -= add;
                if (s.count <= 0) { onSelectChanged(); return true; }
            }
        }
        return false;
    }

    public String lastDeathMessage = "";
    public String pendingBedWarning = null;

    public float curHeight() { return (gliding || swimming || proneUnderCeiling) ? 0.6f : (sneaking ? SNEAK_HEIGHT : HEIGHT); }

    public void damage(World world, float amount, double kx, double ky, double kz) {
        damage(world, null, amount, kx, ky, kz, false);
    }

    public void damage(World world, Entities entities, float amount, double kx, double ky, double kz, boolean isBurn) {
        hurt(world, entities, isBurn ? DamageSource.fire() : DamageSource.mobAttack(), amount, kx, ky, kz);
    }

    public void damage(World world, Entities entities, Entities.Mob attacker, float amount, double kx, double ky, double kz) {
        String aname = (attacker != null) ? MobRegistry.get(attacker.type).nameRu : null;
        DamageSource ds = (attacker != null)
                ? DamageSource.mobAttack(attacker.x, attacker.y, attacker.z, false, 0, aname)
                : DamageSource.mobAttack();
        if (hurt(world, entities, ds, amount, kx, ky, kz) && attacker != null) {
            tryThornsRetaliation(entities, attacker);
            if (entities != null && attacker.alive() && !attacker.tamed && attacker.type != Entities.MOB_CREEPER) {
                for (int i = 0; i < entities.mobs.size(); i++) {
                    Entities.Mob o = entities.mobs.get(i);
                    if (o.alive() && o.type == Entities.MOB_WOLF && o.tamed && !o.sitting
                            && Math.hypot(o.x - x, o.z - z) < 20.0) {
                        o.mobTarget = attacker;
                    }
                }
            }
        }
    }

    /**
     * Complete Minecraft 1.21.1 4-stage damage pipeline:
     * Over-damage i-frames -> Stage 1 (Frontal Shield + Axe disable) -> Helmet Anvil bonus ->
     * Stage 2 (Armor + Toughness) -> Stage 3 (EPF cap 20) -> Stage 4 (Potions) -> Absorption -> Health/Totem.
     */
    public boolean hurt(World world, Entities entities, DamageSource src, float amount, double kx, double ky, double kz) {
        if (src == null) src = DamageSource.generic();
        if (world != null && (world.gameMode == 1 || world.gameMode == 3) && src.kind != DamageSource.Kind.VOID) return false;
        if (!alive()) return false;
        if (world != null && src.isFire && !world.gameRules.fireDamage) return false;
        if (world != null && src.isFall && !world.gameRules.fallDamage) return false;
        if (!src.bypassesEffects) {
            if (src.isFire && fireResTicks > 0) return false;
            if (src.isFall && slowFallingTicks > 0) return false;
        }
        if (amount <= 0f) return false;

        boolean overDamage = false;
        float incomingRaw = amount;
        if (invulnTimer > 0) {
            if (amount <= lastDamageAmount) return false;
            amount = amount - lastDamageAmount;
            overDamage = true;
        }

        // Stage 1: Shield Blocking (frontal directional check & Axe 100-tick disable)
        if (!src.bypassesShield && isBlocking() && amount < 50f) {
            boolean frontal = true;
            if (src.hasSrcPos) {
                Vector3f look = lookDir();
                double dx = src.srcX - x, dy = src.srcY - (y + 1.0), dz = src.srcZ - z;
                double d = (src.kind == DamageSource.Kind.FALLING_ANVIL || Math.hypot(dx, dz) < 0.1)
                        ? (dx * look.x + dy * look.y + dz * look.z)
                        : (dx * look.x + dz * look.z);
                frontal = (d > 0.0);
            }
            if (frontal) {
                if (world!=null && src.kind==DamageSource.Kind.PROJECTILE) world.grantAdvancement("deflect_arrow");
                Item.Stack sh = (!Item.empty(offhand[0]) && offhand[0].id == Item.SHIELD) ? offhand[0] : inv[selected];
                if (sh != null && Item.maxDamage[sh.id] > 0) {
                    sh.damage += Math.max(1, (int) Math.floor(incomingRaw));
                    if (sh.damage >= Item.maxDamage[sh.id]) {
                        if (sh == offhand[0]) offhand[0] = null;
                        else inv[selected] = null;
                        onSelectChanged();
                    }
                }
                if (src.axeAttack && rand.nextDouble() < 0.25 + 0.05 * src.axeEfficiency) {
                    shieldDisableTicks = 100;
                }
                invulnTimer = 8;
                vx += kx * 0.25; vz += kz * 0.25;
                Audio.place3D(Block.OAK_PLANKS, x, y + 1.0, z);
                return false;
            }
        }

        // Anvil helmet mitigation (-25% + helmet durability loss)
        if (src.kind == DamageSource.Kind.FALLING_ANVIL && !Item.empty(armor[0])) {
            amount *= 0.75f;
            if (Item.maxDamage[armor[0].id] > 0) {
                armor[0].damage += Math.max(1, (int) Math.ceil(src.fallDistance));
                if (armor[0].damage >= Item.maxDamage[armor[0].id]) armor[0] = null;
            }
        }

        // Stage 2: Armor + Toughness formula
        if (!src.bypassesArmor) {
            int ap = armorPoints();
            if (ap > 0) {
                float tough = armorToughness();
                float penDiv = src.isExplosion ? (tough + 24.0f) : (tough + 8.0f);
                float eff = Math.max(ap / 5.0f, ap - (4.0f * amount) / penDiv);
                amount *= (1.0f - Math.min(20.0f, eff) / 25.0f);
                int duraDmg = Math.max(1, (int) Math.floor(incomingRaw / 4.0f));
                for (int i = 0; i < 4; i++) {
                    if (!Item.empty(armor[i]) && Item.maxDamage[armor[i].id] > 0) {
                        int unb = armor[i].getEnchant("unbreaking");
                        if (unb == 0 || rand.nextFloat() < (0.6f + 0.4f / (unb + 1))) {
                            armor[i].damage += duraDmg;
                            if (armor[i].damage >= Item.maxDamage[armor[i].id]) armor[i] = null;
                        }
                    }
                }
            }
        }

        // Stage 3: Enchantment Protection Factor (EPF cap 20 -> max 80% reduction)
        if (!src.bypassesEffects) {
            int epf = calcEpf(src);
            if (epf > 0) {
                amount *= (1.0f - epf / 25.0f);
            }
        }

        // Stage 4: Potions (Fire Resistance, Slow Falling, Resistance -20%/lvl)
        if (!src.bypassesEffects) {
            if (src.isFire && fireResTicks > 0) return false;
            if (src.isFall && slowFallingTicks > 0) return false;
            if (resistTicks > 0) {
                float resMul = Math.max(0.0f, 1.0f - 0.20f * (resistAmp + 1));
                amount *= resMul;
            }
        }

        float dmg = amount;
        if (dmg <= 0f) return false;
        if (absorption > 0f) {
            float abs = Math.min(absorption, dmg);
            absorption -= abs;
            dmg -= abs;
            if (absorption < 0.01f) absorption = 0f;
        }
        if (dmg > 0f) {
            health = Math.max(0f, health - dmg);
            if (world != null) world.stats.damageTaken += Math.round(dmg);
        }
        lastDamageAmount = incomingRaw;
        if (!overDamage) {
            hurtTimer = 10;
            invulnTimer = 10; // Vanilla 0.5s i-frames
            double kbMul = Math.max(0.0, 1.0 - knockbackResAttr);
            vx += kx * kbMul; vy = Math.max(vy, ky * kbMul); vz += kz * kbMul;
            if (src.isFire) Audio.burn(x, y + 1, z);
            else Audio.hurt();
        }
        exhaustion += 0.1f;
        if (infestedTicks > 0 && entities != null && world != null && rand.nextFloat() < 0.10f) {
            int n = 1 + rand.nextInt(2);
            for (int si = 0; si < n; si++) entities.spawnMob(MobRegistry.SILVERFISH, world, x + (rand.nextDouble() - 0.5), y + 0.2, z + (rand.nextDouble() - 0.5));
        }
        if (health <= 0f) {
            if (!src.bypassesTotem && world != null && tryUseTotem(world)) return true;
            if (world!=null && (src.attackerName!=null || src.kind==DamageSource.Kind.PROJECTILE)) world.grantAdvancement("adventure_root");
            if (entities != null && world != null) {
                if (windChargedTicks > 0) {
                    Audio.playGroup3D("entity/wind_charge/wind_burst", 0.9f, 0.9f, 1.1f, Audio.CAT_PLAYER, x, y + 0.5, z, 24f);
                    entities.spawnSparkles(x, y + 0.8, z, 0xFFBBEFFF, 16);
                }
                if (oozingTicks > 0) {
                    for (int oi = 0; oi < 2; oi++) {
                        Entities.Mob sm = entities.spawnMob(MobRegistry.SLIME, world, x + (rand.nextDouble() - 0.5), y + 0.2, z + (rand.nextDouble() - 0.5));
                        if (sm != null) sm.setSlimeSize(2);
                    }
                }
                if (weavingTicks > 0) {
                    int px = (int) Math.floor(x), py = (int) Math.floor(y), pz = (int) Math.floor(z);
                    if (world.getBlock(px, py, pz) == Block.AIR) world.setBlock(px, py, pz, Block.COBWEB, 0, true);
                }
            }
            if (world != null) {
                hasLastDeath = true;
                lastDeathX = x; lastDeathY = y; lastDeathZ = z; lastDeathDim = world.dimension;
                world.stats.deaths++;
                lastDeathMessage = src.deathMessageRu(Settings.safePlayerName());
                // Drop all inventory, armor & offhand on Survival/Adventure death (unless keepInventory)!
                if (entities != null && (world.gameMode == 0 || world.gameMode == 2) && !world.gameRules.keepInventory) {
                    dropAllOnDeath(entities);
                }
            }
        }
        return true;
    }

    public void tryThornsRetaliation(Entities entities, Entities.Mob attacker) {
        if (attacker == null || !attacker.alive() || entities == null) return;
        int maxThorns = 0;
        int thornsSlot = -1;
        for (int i = 0; i < 4; i++) {
            if (!Item.empty(armor[i])) {
                int t = armor[i].getEnchant("thorns");
                if (t > maxThorns) { maxThorns = t; thornsSlot = i; }
            }
        }
        if (maxThorns > 0 && rand.nextFloat() < 0.15f * maxThorns) {
            float dmg = 1f + rand.nextInt(4);
            entities.hurtMob(attacker, dmg, 0, 0.12, 0, null);
            if (thornsSlot >= 0 && !Item.empty(armor[thornsSlot]) && Item.maxDamage[armor[thornsSlot].id] > 0) {
                armor[thornsSlot].damage += 2;
                if (armor[thornsSlot].damage >= Item.maxDamage[armor[thornsSlot].id]) armor[thornsSlot] = null;
            }
        }
    }

    public void dropAllOnDeath(Entities entities) {
        int dropXp = Math.min(100, xpLevel * 7);
        if (dropXp > 0) entities.spawnXpOrbs(x, y + 0.5, z, dropXp);
        xpLevel = 0;
        xpProgress = 0f;
        for (int i = 0; i < 36; i++) {
            if (!Item.empty(inv[i])) {
                if (inv[i].getEnchant("curse_of_vanishing") <= 0) scatterDrop(entities, inv[i]);
                inv[i] = null;
            }
        }
        for (int i = 0; i < 4; i++) {
            if (!Item.empty(armor[i])) {
                if (armor[i].getEnchant("curse_of_vanishing") <= 0) scatterDrop(entities, armor[i]);
                armor[i] = null;
            }
            if (!Item.empty(craft2x2[i])) {
                if (craft2x2[i].getEnchant("curse_of_vanishing") <= 0) scatterDrop(entities, craft2x2[i]);
                craft2x2[i] = null;
            }
        }
        if (!Item.empty(offhand[0])) {
            if (offhand[0].getEnchant("curse_of_vanishing") <= 0) scatterDrop(entities, offhand[0]);
            offhand[0] = null;
        }
        if (!Item.empty(cursor)) {
            if (cursor.getEnchant("curse_of_vanishing") <= 0) scatterDrop(entities, cursor);
            cursor = null;
        }
        onSelectChanged();
    }

    private void scatterDrop(Entities entities, Item.Stack s) {
        double vx0 = (rand.nextDouble() - 0.5) * 0.35;
        double vy0 = 0.16 + rand.nextDouble() * 0.14;
        double vz0 = (rand.nextDouble() - 0.5) * 0.35;
        entities.spawnDrop(x, y + 0.6, z, s, vx0, vy0, vz0, 20);
    }

    public static boolean isBindDown(int boundKey) {
        if (Input.down(boundKey)) return true;
        if (boundKey == GLFW_KEY_LEFT_SHIFT && Input.down(GLFW_KEY_RIGHT_SHIFT)) return true;
        if (boundKey == GLFW_KEY_LEFT_CONTROL && Input.down(GLFW_KEY_RIGHT_CONTROL)) return true;
        return false;
    }

    private static boolean matchesBind(int key, int boundKey) {
        if (key == boundKey) return true;
        if (boundKey == GLFW_KEY_LEFT_SHIFT && key == GLFW_KEY_RIGHT_SHIFT) return true;
        if (boundKey == GLFW_KEY_LEFT_CONTROL && key == GLFW_KEY_RIGHT_CONTROL) return true;
        return false;
    }

    public void handleKeyPress(int key, World world, Entities entities) {
        for (int i = 0; i < 9; i++) {
            if (key == Settings.keyHotbar[i]) { selectSlot(i); return; }
        }
        if (key == Settings.keyJump) {
            if (!onGround && !flying && !inWater && !inLava && levitationTicks <= 0
                    && !Item.empty(armor[1]) && armor[1].id == Item.ELYTRA
                    && armor[1].damage < Item.maxDamage[Item.ELYTRA] - 1 && world.gameMode != 3) {
                if (!gliding && vy < 0.0) {
                    gliding = true; falling = false; fallDistance = 0; glideTicks = 0;
                    prevYawForRoll = yaw; glideRoll = prevGlideRoll = 0;
                }
            }
            if (world.gameMode == 1) {
                double now = glfwGetTime();
                if (now - lastSpaceTime < 0.30) {
                    flying = !flying;
                    gliding = false;
                    vy = 0;
                    falling = false;
                    lastSpaceTime = 0;
                } else {
                    lastSpaceTime = now;
                }
            }
        } else if (key == Settings.keyForward) {
            double now = glfwGetTime();
            if (now - lastWTime < 0.28 && (food > 6 || world.gameMode == 1)) sprinting = true;
            lastWTime = now;
        } else if (matchesBind(key, Settings.keySneak)) {
            if (Settings.toggleSneak && !flying) sneakToggled = !sneakToggled;
        } else if (matchesBind(key, Settings.keySprint)) {
            if (Settings.toggleSprint) sprintToggled = !sprintToggled;
        } else if (key == Settings.keySwapHands) {
            swapOffhand();
        } else if (key == Settings.keyDrop) {
            if (dropHeld(entities, Input.ctrl())) dropHoldTicks = 1;
        }
    }

    public boolean dropHeld(Entities entities, boolean wholeStack) {
        Item.Stack st = held();
        if (Item.empty(st)) return false;
        int cnt = wholeStack ? st.count : 1;
        Vector3f dir = lookDir();
        entities.spawnDrop(x + dir.x * 0.5, eyeY() - 0.2, z + dir.z * 0.5,
                st.withCount(cnt), dir.x * 0.32, dir.y * 0.32 + 0.08, dir.z * 0.32, 22);
        st.count -= cnt;
        if (st.count <= 0) inv[selected] = null;
        swing();
        onSelectChanged();
        return true;
    }

    private int dropHoldTicks;
    private float smoothYawVel, smoothPitchVel;

    /** Smooth swing trigger: never violently resets mid-swing when spamming LMB or sweeping across blocks! */
    public void swing() {
        if (swingAnim > 0.45f) return;
        swingAnim = 1.0f;
        prevSwingAnim = 1.0f;
    }

    /** Frame-rate smooth visual timers (zero 20Hz stutter when placing/swinging/crouching!). */
    public float glidePose;
    public void updateFrame(float dt) {
        float blend = 1f - (float)Math.exp(-9 * dt);
        glidePose += ((gliding ? 1f : 0f) - glidePose) * blend;
        double speed = Math.sqrt(vx*vx + vy*vy + vz*vz);
        float spread = vy < 0 && speed > 0 ? 1f - (float)Math.pow(-vy/speed, 1.5) : 1f;
        float wingX = gliding ? .262f + .087f*spread : sneaking ? .698f : .262f;
        float wingZ = gliding ? .262f + 1.309f*spread : sneaking ? .785f : .262f;
        elytraRotX += (wingX - elytraRotX)*blend;
        elytraRotY += ((!gliding && sneaking ? .087f : 0f) - elytraRotY)*blend;
        elytraRotZ += (wingZ - elytraRotZ)*blend;
        prevSwingAnim = swingAnim;
        float swRate = 3.6f / 1.4f;
        if (miningFatigueTicks > 0) swRate *= Math.max(0.35f, 1.0f - 0.15f * Math.max(1, miningFatigueAmp));
        if (swingAnim > 0f) swingAnim = Math.max(0f, swingAnim - dt * swRate);
        float targetSneak = sneaking ? 1f : 0f;
        sneakAnim += (targetSneak - sneakAnim) * Math.min(1f, dt * 15f);
        if (Math.abs(sneakAnim - targetSneak) < 0.002f) sneakAnim = targetSneak;
        float targetShield = isBlocking() ? 1f : 0f;
        float rate = targetShield > 0 ? 21f : 16f;
        shieldBlockAnim += (targetShield - shieldBlockAnim) * (1f - (float)Math.exp(-rate * dt));
        if (Math.abs(shieldBlockAnim - targetShield) < 0.002f) shieldBlockAnim = targetShield;
    }

    public void look(double dx, double dy) {
        float sens = Settings.sensitivity * 0.0045f;
        float rawYaw = (float) (dx * sens);
        float rawPitch = (float) ((Settings.invertY ? -dy : dy) * sens);
        if (Settings.smoothCamera || AdaptedMods.smooth) {
            smoothYawVel = smoothYawVel * 0.78f + rawYaw * 0.22f;
            smoothPitchVel = smoothPitchVel * 0.78f + rawPitch * 0.22f;
            yaw -= smoothYawVel;
            pitch -= smoothPitchVel;
        } else {
            smoothYawVel = 0f;
            smoothPitchVel = 0f;
            yaw -= rawYaw;
            pitch -= rawPitch;
        }
        float limit = (float) (Math.PI * 0.495);
        if (pitch > limit) pitch = limit;
        if (pitch < -limit) pitch = -limit;
    }

    private static float wrapAngle(float a) {
        while (a > Math.PI) a -= (float) (Math.PI * 2.0);
        while (a < -Math.PI) a += (float) (Math.PI * 2.0);
        return a;
    }

    public void tick(World world, Entities entities, boolean allowInput) {
        world.progress.tick(this, entities);
        if (allowInput && alive() && world.gameMode != 3 && Input.down(Settings.keyDrop)) {
            dropHoldTicks++;
            if (dropHoldTicks >= 6 && ((dropHoldTicks - 6) & 1) == 0) {
                dropHeld(entities, Input.ctrl());
            }
        } else {
            dropHoldTicks = 0;
        }
        prevX = x; prevY = y; prevZ = z;
        prevBodyYaw = bodyYaw;
        prevBobPhase = bobPhase; prevBobAmount = bobAmount;
        prevWalkPhase = walkPhase; prevWalkAmount = walkAmount;
        prevSwingAnim = swingAnim; prevEatTimer = eatTimer;
        prevEquippedProgress = equippedProgress;
        prevAttackStrengthTicks = attackStrengthTicks;
        if (attackStrengthTicks < 100) attackStrengthTicks++;
        if (hurtTimer > 0) hurtTimer--;
        if (invulnTimer > 0) {
            invulnTimer--;
            if (invulnTimer == 0) lastDamageAmount = 0f;
        }
        if (shieldDisableTicks > 0) shieldDisableTicks--;
        if (windChargeCooldown > 0) windChargeCooldown--;
        if (enderPearlCooldown > 0) enderPearlCooldown--;
        if (chorusFruitCooldown > 0) chorusFruitCooldown--;
        if (slowFallingTicks > 0) slowFallingTicks--;
        if (placeCooldown > 0) placeCooldown--;
        if (attackCooldown > 0) attackCooldown--;
        if (breakCooldown > 0) breakCooldown--;
        if (selectedNameTimer > 0) selectedNameTimer = Math.max(0, selectedNameTimer - 0.05f);

        if ((world.totalTicks & 3) == 0) {
            int pxI = (int) Math.floor(x), pzI = (int) Math.floor(z);
            Item.Stack mh = held(), oh = offhand[0];
            if (!Item.empty(mh) && mh.id == Item.FILLED_MAP && mh.mapId >= 0) {
                World.MapData md = world.maps.get(mh.mapId);
                if (md != null) world.updateMap(md, pxI, pzI, world.dimension, 48);
            }
            if (!Item.empty(oh) && oh.id == Item.FILLED_MAP && oh.mapId >= 0) {
                World.MapData md = world.maps.get(oh.mapId);
                if (md != null) world.updateMap(md, pxI, pzI, world.dimension, 48);
            }
        }

        int curHeldId = Item.empty(held()) ? 0 : held().id;
        if (selected != lastHeldSlot || curHeldId != lastHeldId) {
            lastHeldSlot = selected;
            lastHeldId = curHeldId;
            triggerEquipDrop();
            resetAttackCooldown();
        }
        float atkP = getAttackCooldownProgress(1f);
        float targetEq = Math.min(1f, atkP * atkP * atkP);
        float dEq = Math.max(-0.4f, Math.min(0.4f, targetEq - equippedProgress));
        equippedProgress = Math.max(0f, Math.min(1f, equippedProgress + dEq));

        if (!alive()) return;
        this.lastWorld = world;
        this.lastEntities = entities;
        boolean spectator = (world.gameMode == 3);
        if (spectator) { flying = true; sneaking = false; fireTicks = 0; }
        else if (world.gameMode == 0 || world.gameMode == 2) flying = false;

        prevSwimAnim = swimAnim;
        boolean wasLowPose = gliding || swimming || proneUnderCeiling;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int feetBlk = world.getBlock(bx, (int) Math.floor(y + 0.15), bz);
        int bodyBlk = world.getBlock(bx, (int) Math.floor(y + 0.9), bz);
        int eyeBlk = world.getBlock(bx, (int) Math.floor(eyeY()), bz);
        inWater = !spectator && (Block.hasWater(feetBlk) || Block.hasWater(bodyBlk));
        inLava = !spectator && (feetBlk == Block.LAVA || bodyBlk == Block.LAVA);
        eyesInWater = !spectator && Block.hasWater(eyeBlk);
        eyesInLava = !spectator && (eyeBlk == Block.LAVA);

        float fwd = 0, strafe = 0;
        boolean jump = false;
        sneaking = allowInput && !flying && !spectator && (Settings.toggleSneak ? sneakToggled : isBindDown(Settings.keySneak));
        if (allowInput) {
            if (Input.down(Settings.keyForward)) fwd += 1;
            if (Input.down(Settings.keyBack)) fwd -= 1;
            if (Input.down(Settings.keyRight)) strafe += 1;
            if (Input.down(Settings.keyLeft)) strafe -= 1;
            jump = Input.down(Settings.keyJump);
            if ((isBindDown(Settings.keySprint) || (Settings.toggleSprint && sprintToggled)) && fwd > 0 && !sneaking && (food > 6 || world.gameMode == 1 || spectator)) sprinting = true;
        }
        if (fwd <= 0 || sneaking || (food <= 6 && (world.gameMode == 0 || world.gameMode == 2))) sprinting = false;

        boolean canSwimBody = eyesInWater || Block.hasWater(world.getBlock(bx, (int) Math.floor(y + 0.5), bz));
        if (inWater && !inLava && !flying && !spectator && !gliding) {
            if (!swimming && fwd > 0.1f && sprinting && canSwimBody && !sneaking) {
                swimming = true;
            }
            if (swimming && (fwd <= 0.1f || sneaking)) {
                swimming = false;
            }
        } else {
            swimming = false;
        }
        swimAnim = Math.max(0f, Math.min(1f, swimAnim + (swimming ? 0.09f : -0.11f)));
        if (!gliding && !swimming) {
            float standH = sneaking ? SNEAK_HEIGHT : HEIGHT;
            proneUnderCeiling = wasLowPose && collidesHeight(world, x, y, z, standH) && !collidesHeight(world, x, y, z, 0.6f);
        } else {
            proneUnderCeiling = false;
        }

        float len = (float) Math.sqrt(fwd * fwd + strafe * strafe);
        if (len > 0) { fwd /= len; strafe /= len; }

        double sinY = Math.sin(yaw), cosY = Math.cos(yaw);
        double wishX = -sinY * fwd + cosY * strafe;
        double wishZ = -cosY * fwd - sinY * strafe;

        if (ridingMountCooldown > 0) ridingMountCooldown--;
        if (dashCooldownTicks > 0) dashCooldownTicks--;
        if (totemAnimTicks > 0) totemAnimTicks--;
        if (totemJustUsed) {
            totemJustUsed = false;

            if (entities != null) {
                entities.spawnStyledParticles(ParticleArt.P_SPARKLE, x, y + 1.0, z, 0xFFFFDD33, 22, 0.14f, true);
                entities.spawnStyledParticles(ParticleArt.P_SPARKLE, x, y + 1.0, z, 0xFF44EE55, 18, 0.13f, true);
            }
        }
        if (vibCooldown > 0) vibCooldown--;
        if (world.gameMode == 0 || world.gameMode == 2) sleeplessTicks++;
        boolean shieldDown = allowInput && Input.buttons[GLFW_MOUSE_BUTTON_RIGHT] && !usingBow && !usingCrossbow && !usingTrident && eatTimer <= 0f
                && ((!Item.empty(offhand[0]) && offhand[0].id == Item.SHIELD) || (!Item.empty(inv[selected]) && inv[selected].id == Item.SHIELD));
        shieldBlockTicks = shieldDown ? (shieldBlockTicks + 1) : 0;

        boolean mounted = false;
        double oldX = x, oldZ = z;
        if (ridingMob != null) {
            if (!ridingMob.alive() || spectator || (allowInput && sneaking)) {
                dismountMob();
            } else {
                mounted = true;
                if (entities != null) MobAI.controlMount(world, entities, this, ridingMob, fwd, strafe, jump);
                x = ridingMob.x;
                y = ridingMob.y + ridingMob.height * 0.72;
                z = ridingMob.z;
                vx = vy = vz = 0;
                onGround = ridingMob.onGround;
                falling = false;
                bodyYaw = yaw;
            }
        }

        boolean inVehicle = (entities != null && entities.isPlayerInVehicle());
        sittingInVehicle = inVehicle;
        if (!mounted && inVehicle) mounted = true;
        if (mounted) {
            onLadder = false;
            fallDistance = 0.0;
        } else if (spectator) {
            onLadder = false;
            double spd = spectatorSpeed * (sprinting ? 1.8 : 1.0);
            vx = vx * 0.68 + wishX * spd * 0.32;
            vz = vz * 0.68 + wishZ * spd * 0.32;
            double wy = (allowInput && Input.down(Settings.keyJump) ? 1 : 0) - (allowInput && isBindDown(Settings.keySneak) ? 1 : 0);
            vy = vy * 0.68 + wy * spd * 0.32;
            x += vx; y += vy; z += vz;
            onGround = false; falling = false; fallDistance = 0.0;
            return;
        } else if (flying) {
            onLadder = false; fallDistance = 0.0;
            double spd = sprinting ? 0.62 : 0.36;
            vx = vx * 0.72 + wishX * spd * 0.28;
            vz = vz * 0.72 + wishZ * spd * 0.28;
            double wy = (allowInput && Input.down(Settings.keyJump) ? 1 : 0) - (allowInput && isBindDown(Settings.keySneak) ? 1 : 0);
            vy = vy * 0.72 + wy * 0.34 * 0.28;
        } else if (inWater || inLava) {
            onLadder = false;
            int depthStrider = !Item.empty(armor[3]) ? armor[3].getEnchant("depth_strider") : 0;
            if (swimming && inWater && !inLava) {
                Vector3f ld = lookDir();
                double swimSpd = 0.28 + 0.035 * Math.min(3, depthStrider); // ~5.6 blocks/sec sprint-swim
                if (dolphinsGraceTicks > 0) swimSpd *= 1.45;
                vx = vx * 0.88 + ld.x * fwd * swimSpd * 0.24 + (cosY * strafe) * swimSpd * 0.12;
                vz = vz * 0.88 + ld.z * fwd * swimSpd * 0.24 + (-sinY * strafe) * swimSpd * 0.12;
                vy = vy * 0.85 + ld.y * fwd * swimSpd * 0.24;
                if (!eyesInWater && vy > 0) vy *= 0.65;
                if (jump) vy += 0.04;
                boolean swimMoving = Math.hypot(vx, vz) > 0.035 || Math.abs(vy) > 0.035;
                if (swimMoving) {
                    if (++swimSoundTick >= 26) {
                        swimSoundTick = 0;
                        Audio.swim(x, y + 0.3, z);
                        if (entities != null) entities.spawnStyledParticles(ParticleArt.P_BUBBLE, x, y + 0.3, z, 0xCC99DDFF, 3, 0.10f, false);
                    }
                } else {
                    swimSoundTick = Math.min(swimSoundTick, 18);
                }
            } else {
                double waterSpd = 0.14 + (0.215 - 0.14) * (Math.min(3, depthStrider) / 3.0);
                if (dolphinsGraceTicks > 0) waterSpd = 0.34;
                double spd = inLava ? 0.08 : waterSpd;
                vx = vx * 0.80 + wishX * spd * 0.22;
                vz = vz * 0.80 + wishZ * spd * 0.22;
                if (jump) vy += 0.045;
                if (sneaking) vy -= 0.04;
            }
            int fy = (int) Math.floor(y + 0.2);
            int fb = world.getBlock(bx, fy, bz);
            if (Block.isLiquid(fb)) {
                int fm = world.getMeta(bx, fy, bz);
                if (fm > 0 && fm < 8) {
                    double flowStr = (fb == Block.WATER) ? 0.014 : 0.005;
                    for (int f = 2; f < 6; f++) {
                        int nx = bx + Chunk.DX[f], nz = bz + Chunk.DZ[f];
                        int nb = world.getBlock(nx, fy, nz);
                        int nm = (nb == fb) ? world.getMeta(nx, fy, nz) : -1;
                        if (nb == Block.AIR || (nm > fm && nm < 8)) {
                            vx += Chunk.DX[f] * flowStr; vz += Chunk.DZ[f] * flowStr;
                        }
                    }
                }
            }
            falling = false;
            if (inWater) fallDistance = 0.0;
            else fallDistance *= 0.5;
        } else if (gliding) {
            if (Item.empty(armor[1]) || armor[1].id != Item.ELYTRA
                    || armor[1].damage >= Item.maxDamage[Item.ELYTRA] - 1
                    || inWater || inLava || levitationTicks > 0) {
                gliding = false;
                fireworkBoostTicks = 0;
            } else {
                glideTicks++;
                // Authentic Minecraft 1.21.1 Elytra aerodynamics (look pitch trades height <-> speed)
                Vector3f ld = lookDir();
                double horizLook = Math.hypot(ld.x, ld.z);
                double horizSpeed = Math.hypot(vx, vz);
                double cosPitch = Math.cos(pitch);
                double cosPitch2 = cosPitch * cosPitch;
                // Gravity + aerodynamic wing lift
                vy += -0.08 + cosPitch2 * 0.06;
                if (vy < 0.0 && horizLook > 0.0) {
                    double lift = vy * -0.1 * cosPitch2;
                    vy += lift;
                    vx += ld.x * lift / horizLook;
                    vz += ld.z * lift / horizLook;
                }
                // Looking up converts horizontal speed into altitude
                if (pitch > 0.0f && horizLook > 0.0) {
                    double climb = horizSpeed * Math.sin(pitch) * 0.04;
                    vy += climb * 3.2;
                    vx -= ld.x * climb / horizLook;
                    vz -= ld.z * climb / horizLook;
                }
                // Smoothly steer horizontal velocity toward look direction
                if (horizLook > 0.0) {
                    vx += (ld.x / horizLook * horizSpeed - vx) * 0.1;
                    vz += (ld.z / horizLook * horizSpeed - vz) * 0.1;
                }
                vx *= 0.99;
                vy *= 0.98;
                vz *= 0.99;

                // Attached Firework Rocket continuous boost (exact vanilla formula: v += look*0.1 + (look*1.5 - v)*0.5)
                if (fireworkBoostTicks > 0) {
                    fireworkBoostTicks--;
                    vx += ld.x * 0.1 + (ld.x * 1.5 - vx) * 0.5;
                    vy += ld.y * 0.1 + (ld.y * 1.5 - vy) * 0.5;
                    vz += ld.z * 0.1 + (ld.z * 1.5 - vz) * 0.5;
                    if (entities != null) {
                        entities.spawnStyledParticles(ParticleArt.P_GLOW, x - ld.x * 0.5, y + 0.35, z - ld.z * 0.5, 0xFFFFF4BB, 2, 0.11f, true);
                        if ((fireworkBoostTicks & 1) == 0) {
                            entities.spawnStyledParticles(ParticleArt.P_SMOKE, x - ld.x * 0.6, y + 0.3, z - ld.z * 0.6, 0xFFDDDDDD, 1, 0.12f, false);
                        }
                    }
                }

                // Banking roll when turning yaw in flight
                prevGlideRoll = glideRoll;
                float dYaw = wrapAngle(yaw - prevYawForRoll);
                float targetRoll = Math.max(-0.65f, Math.min(0.65f, dYaw * 5.5f));
                glideRoll += (targetRoll - glideRoll) * 0.22f;
                prevYawForRoll = yaw;
                bodyYaw = yaw;

                // Kinetic wall & steep-dive floor crash damage (flyIntoWall!)
                double predH = Math.hypot(vx, vz);
                double spd3 = Math.sqrt(vx * vx + vy * vy + vz * vz);
                boolean hitWall = predH > 0.35 && collides(world, x + vx, y, z + vz);
                boolean hitFloor = vy < -0.42 && collides(world, x, y + vy, z);
                if (hitWall || hitFloor) {
                    float wallDmg = hitWall ? (float) (predH * 10.0 - 3.0) : 0f;
                    float floorDmg = hitFloor ? (float) Math.max(Math.abs(vy) * 14.0 - 3.5, spd3 * 10.0 - 3.5) : 0f;
                    float kinDmg = Math.max(wallDmg, floorDmg);
                    if (kinDmg > 0.5f && (world.gameMode == 0 || world.gameMode == 2)) {
                        Audio.fall(kinDmg >= 6f);
                        hurt(world, entities, DamageSource.flyIntoWall(), kinDmg, 0, 0, 0);
                    }
                    if (hitFloor) {
                        gliding = false;
                        fireworkBoostTicks = 0;
                        if (collidesHeight(world, x, y, z, sneaking ? SNEAK_HEIGHT : HEIGHT) && !collidesHeight(world, x, y, z, 0.6f)) {
                            proneUnderCeiling = true;
                        }
                    }
                }

                fallDistance = 0.0;
                falling = false;
                // Durability: 1 per 20 ticks (1s); stops at durability 1 (damage = 431 -> broken_elytra, never vanishes!)
                if (world.gameMode != 1 && (glideTicks % 20) == 0 && Item.maxDamage[armor[1].id] > 1) {
                    int unb = armor[1].getEnchant("unbreaking");
                    if (unb == 0 || rand.nextFloat() < 1f / (unb + 1)) {
                        armor[1].damage = Math.min(Item.maxDamage[armor[1].id] - 1, armor[1].damage + 1);
                        if (armor[1].damage >= Item.maxDamage[armor[1].id] - 1) {
                            gliding = false;
                            fireworkBoostTicks = 0;
                        }
                    }
                }
            }
        } else {
            prevGlideRoll = glideRoll;
            glideRoll *= 0.75f;
            prevYawForRoll = yaw;
            fireworkBoostTicks = 0;
            onLadder = touchingBlock(world, Block.LADDER) || touchingBlock(world, Block.VINE);
            boolean inCobweb = touchingBlock(world, Block.COBWEB);
            boolean inBerryBush = touchingBlock(world, Block.SWEET_BERRY_BUSH);
            boolean inPowder = touchingBlock(world, Block.POWDER_SNOW);
            int underBlk = onGround ? world.getBlock(bx, (int) Math.floor(y - 0.1), bz) : Block.AIR;
            boolean onIce = (underBlk == Block.ICE || underBlk == Block.PACKED_ICE || underBlk == Block.BLUE_ICE);
            int swiftSneak = !Item.empty(armor[2]) ? armor[2].getEnchant("swift_sneak") : 0;
            double sneakSpd = (swiftSneak > 0) ? (0.215 * (0.30 + 0.15 * Math.min(3, swiftSneak))) : 0.068;
            if (usingBow || usingCrossbow || usingTrident) sprinting = false;
            double baseSpeed = sneaking ? sneakSpd : (sprinting ? (moveSpeedAttr * 2.85) : (moveSpeedAttr * 2.15));
            if (speedTicks > 0) baseSpeed *= (1.0 + 0.20 * Math.max(1, speedAmp));
            if (slownessTicks > 0) baseSpeed *= Math.max(0.0, 1.0 - 0.15 * Math.max(1, slownessAmp));
            int soulSpeed = !Item.empty(armor[3]) ? armor[3].getEnchant("soul_speed") : 0;
            if (underBlk == Block.SOUL_SAND || underBlk == Block.SOUL_SOIL) {
                if (soulSpeed > 0) {
                    baseSpeed *= (1.30 + 0.105 * soulSpeed);
                    if (len > 0.01f && rand.nextFloat() < 0.04f && world.gameMode != 1 && Item.maxDamage[armor[3].id] > 0) {
                        int unb = armor[3].getEnchant("unbreaking");
                        if (unb == 0 || rand.nextFloat() < (1.0f / (unb + 1))) {
                            armor[3].damage++;
                            if (armor[3].damage >= Item.maxDamage[armor[3].id]) armor[3] = null;
                        }
                    }
                } else if (underBlk == Block.SOUL_SAND) {
                    baseSpeed *= 0.48;
                }
            }
            if (inCobweb) baseSpeed *= (weavingTicks > 0 ? 0.50 : 0.28);
            if (inBerryBush) baseSpeed *= 0.35;
            if (inPowder && !hasLeatherBoots()) baseSpeed *= 0.55;
            if (onIce) baseSpeed *= 1.28; // Higher gliding momentum on ice!
            if (eatTimer > 0 || isBlocking()) baseSpeed *= 0.45;
            if (usingBow || usingCrossbow || usingTrident) baseSpeed *= 0.20;
            double accel = onGround ? (onIce ? 0.055 : 0.48) : 0.12;
            vx += (wishX * baseSpeed - vx) * accel;
            vz += (wishZ * baseSpeed - vz) * accel;
            boolean inScaffolding = touchingBlock(world, Block.SCAFFOLDING);
            if (inScaffolding) {
                falling = false; fallDistance = 0.0;
                if (jump) vy = 0.16;
                else if (sneaking) vy = -0.15;
                else vy = Math.max(-0.05, vy);
            } else if (onLadder) {
                falling = false; fallDistance = 0.0;
                if (jump || (len > 0.1f && !sneaking)) vy = 0.14;
                else if (sneaking) vy = 0.0;
                else vy = Math.max(-0.12, vy);
            } else if (inCobweb) {
                falling = false; fallDistance = 0.0;
                vy = Math.max(-0.04, vy * 0.45);
            } else if (inPowder) {
                falling = false; fallDistance = 0.0;
                if (hasLeatherBoots()) {
                    if (jump) vy = 0.24;
                    else if (sneaking) vy = -0.10;
                    else vy = Math.max(0.0, vy);
                } else {
                    vy = Math.max(-0.08, vy * 0.6);
                    if (jump) vy = 0.14;
                }
            } else if (inBerryBush) {
                falling = false; fallDistance = 0.0;
                if (jump) vy = 0.32;
            } else if (onGround && jump) {
                vy = jumpStrengthAttr + (jumpBoostTicks > 0 ? 0.10 * Math.max(1, jumpBoostAmp) : 0.0); // Exact Minecraft jump velocity (applied BEFORE gravity -> 1.252 blocks!)
                onGround = false;
                world.stats.jumps++;
                if (Settings.difficulty > 0) exhaustion += sprinting ? 0.20f : 0.05f;
                if (entities != null && !sneaking) entities.emitVibration(x, y, z, 1);
            }
        }

        if (!mounted && sneaking && onGround) {
            checkScaffoldFloor = true;
            if (vx != 0 && !collides(world, x + vx, y - 0.25, z)) vx = 0;
            if (vz != 0 && !collides(world, x, y - 0.25, z + vz)) vz = 0;
            checkScaffoldFloor = false;
        }

        // 1. Move horizontally (with smooth <=stepHeightAttr sub-block step-up from Carpets/Dirt Path/Slabs/half-blocks)
        if (!mounted) {
        boolean hitX = moveAxis(world, vx, 0, 0);
        if (hitX && onGround && !flying) {
            double stepY = findStepUpY(world, x + vx, y, z, stepHeightAttr);
            if (!Double.isNaN(stepY) && !collides(world, x, stepY, z) && !collides(world, x + vx, stepY, z)) {
                y = stepY;
                x += vx;
                hitX = false;
            }
        }
        if (hitX) vx = 0;
        boolean hitZ = moveAxis(world, 0, 0, vz);
        if (hitZ && onGround && !flying) {
            double stepY = findStepUpY(world, x, y, z + vz, stepHeightAttr);
            if (!Double.isNaN(stepY) && !collides(world, x, stepY, z) && !collides(world, x, stepY, z + vz)) {
                y = stepY;
                z += vz;
                hitZ = false;
            }
        }
        if (hitZ) vz = 0;
        if (swimming) {
            Vector3f sld = lookDir();
            if ((hitX && Math.abs(sld.x) > 0.65 && Math.abs(vz) < 0.04) || (hitZ && Math.abs(sld.z) > 0.65 && Math.abs(vx) < 0.04)) {
                swimming = false;
                if (collidesHeight(world, x, y, z, sneaking ? SNEAK_HEIGHT : HEIGHT) && !collidesHeight(world, x, y, z, 0.6f)) {
                    proneUnderCeiling = true;
                }
            }
        }

        boolean waterLedgeHop = false;
        if ((inWater || inLava) && (hitX || hitZ) && !flying && !spectator && len > 0.05f && (jump || !eyesInWater)) {
            if (!collides(world, x + wishX * 0.38, y + 1.18, z + wishZ * 0.38)) {
                vy = Math.max(vy, jump ? 0.38 : 0.33);
                vx += wishX * 0.04;
                vz += wishZ * 0.04;
                waterLedgeHop = true;
            }
        }
        if (Settings.autoJump && (hitX || hitZ) && onGround && !sneaking && !flying && len > 0.1f) {
            if (!collides(world, x + wishX * 0.35, y + 1.05, z + wishZ * 0.35)) {
                vy = 0.42;
                onGround = false;
            }
        }

        // 2. Move vertically FIRST (so vy=0.42 clears a full 1.25-block jump!)
        onGround = false;
        double targetY = y + vy;
        if (vy < 0 && !sneaking) {
            int sy0 = (int) Math.floor(targetY), sy1 = (int) Math.floor(y + 0.02);
            int sx0 = (int) Math.floor(x - HW), sx1 = (int) Math.floor(x + HW);
            int sz0 = (int) Math.floor(z - HW), sz1 = (int) Math.floor(z + HW);
            for (int yy = sy1; yy >= sy0; yy--) {
                boolean hitScaf = false;
                for (int zz = sz0; zz <= sz1 && !hitScaf; zz++)
                    for (int xx = sx0; xx <= sx1; xx++)
                        if (world.getBlock(xx, yy, zz) == Block.SCAFFOLDING && y >= yy + 13.5 / 16.0 - 0.02 && targetY < yy + 1.0) {
                            targetY = Math.max(targetY, yy + 14.5 / 16.0);
                            hitScaf = true;
                            break;
                        }
                if (hitScaf) break;
            }
        }
        checkScaffoldFloor = (vy <= 0 && !sneaking);
        boolean vertHit = collides(world, x, targetY, z);
        if (vertHit) {
            if (vy < 0) {
                double bestTop = findLandingTopY(world, x, y, targetY, z);
                if (!Double.isNaN(bestTop) && !collides(world, x, bestTop, z)) y = bestTop;
                onGround = true;
                if (gliding) {
                    gliding = false;
                    if (collidesHeight(world, x, y, z, sneaking ? SNEAK_HEIGHT : HEIGHT) && !collidesHeight(world, x, y, z, 0.6f)) {
                        proneUnderCeiling = true;
                    }
                }
                // Auto-land when descending onto ground in Creative mode!
                if (flying) flying = false;
                int landY = (int) Math.floor(y - 0.01);
                int landBlk = world.getBlock((int) Math.floor(x), landY, (int) Math.floor(z));
                float fallMult = 1.0f;
                if (inWater || touchingBlock(world, Block.COBWEB) || touchingBlock(world, Block.POWDER_SNOW)
                        || touchingBlock(world, Block.SWEET_BERRY_BUSH) || (landBlk == Block.SLIME_BLOCK && !sneaking)) {
                    fallMult = 0.0f;
                } else if (landBlk == Block.HAY_BLOCK || landBlk == Block.TARGET || landBlk == Block.HONEY_BLOCK) {
                    fallMult = 0.20f;
                } else if (Block.isBed(landBlk)) {
                    fallMult = 0.50f;
                }
                double drop = Math.max(fallDistance, falling ? (fallStartY - y) : 0.0);
                if (drop > 2.0 && entities != null) {
                    int pCnt = Math.min(40, (int) (drop * 5.0));
                    if (pCnt > 0) entities.spawnBlockParticles(bx, (int) Math.floor(y - 0.1), bz, landBlk, Math.max(4, pCnt / 2));
                }
                if (drop > 3.0 && fallMult > 0f && slowFallingTicks <= 0 && !flying && !inWater
                        && (world.gameMode == 0 || world.gameMode == 2) && world.gameRules.fallDamage) {
                    float rawFall = Math.max(0f, (float) Math.ceil(drop - 3.0) * fallMult - (jumpBoostTicks > 0 ? jumpBoostAmp : 0f));
                    if (rawFall > 0f) {
                        Audio.fall(drop > 5.0);
                        hurt(world, entities, DamageSource.fall(), rawFall, 0, 0, 0);
                    }
                }
                falling = false;
                fallDistance = 0.0;
                if (landBlk == Block.SLIME_BLOCK && !sneaking && vy < -0.22) {
                    vy = Math.min(1.6, -vy * 0.85);
                    onGround = false;
                } else if (Block.isBed(landBlk) && !sneaking && vy < -0.28) {
                    vy = Math.min(0.85, -vy * 0.60);
                    onGround = false;
                } else {
                    vy = 0;
                }
            } else {
                vy = 0;
            }
        } else {
            y = targetY;
            if (!flying && !inWater && !inLava && !onLadder && slowFallingTicks <= 0 && vy < 0) {
                if (!falling) { falling = true; fallStartY = y - vy; }
                fallDistance += Math.max(0.0, -vy);
            } else if (vy >= 0 || onLadder || slowFallingTicks > 0 || inWater) {
                falling = false;
                fallDistance = 0.0;
            }
        }
        checkScaffoldFloor = false;

        // 3. Apply gravity AFTER movement (exact Minecraft order!)
        if (!flying && !gliding) {
            if (levitationTicks > 0) {
                vy = 0.045 * Math.max(1, levitationAmp);
                falling = false; fallDistance = 0.0;
            } else if ((inWater || inLava) && !waterLedgeHop) {
                vy = (vy - 0.02) * 0.80;
            } else if (slowFallingTicks > 0 && vy < 0) {
                vy = Math.max(-0.05, (vy - 0.01) * 0.60);
                falling = false; fallDistance = 0.0;
            } else {
                vy = (vy - gravityAttr) * 0.98;
                if (vy < -3.2) vy = -3.2;
            }
        }
        } // end !mounted

        if (honeySlideSoundTimer > 0) honeySlideSoundTimer--;
        if (!mounted && isSlidingDownHoney(world)) {
            world.grantAdvancement("honey_block_slide");
            if (vy < -0.13) vy = -0.13;
            else if (vy < -0.055) vy *= 0.80;
            falling = false;
            fallDistance = 0.0;
            if (entities != null && (world.totalTicks % 6) == 0) {
                entities.spawnBlockParticles(bx, (int) Math.floor(y + 0.8), bz, Block.HONEY_BLOCK, 1);
            }
            if (honeySlideSoundTimer <= 0) {
                Audio.honeySlide(x, y + 0.8, z);
                honeySlideSoundTimer = 12;
            }
        }

        int ppy = (int) Math.floor(y + 0.05);
        int ppx0 = (int) Math.floor(x - HW), ppx1 = (int) Math.floor(x + HW);
        int ppz0 = (int) Math.floor(z - HW), ppz1 = (int) Math.floor(z + HW);
        for (int pzP = ppz0; pzP <= ppz1; pzP++) {
            for (int pxP = ppx0; pxP <= ppx1; pxP++) {
                int pb = world.getBlock(pxP, ppy, pzP);
                if (Block.isPressurePlate(pb)) world.redstone.pressPressurePlate(world, pxP, ppy, pzP);
                else if (pb == Block.TRIPWIRE) world.redstone.triggerTripwire(world, pxP, ppy, pzP, entities);
            }
        }

        // 4. Separate Head vs Body Yaw (just like real Minecraft!)
        double dxMove = x - oldX, dzMove = z - oldZ;
        double horiz = Math.hypot(dxMove, dzMove);
        if (entities != null && !mounted && onGround && !flying && sprinting && horiz > 0.08 && (world.totalTicks & 1) == 0) {
            int under = world.getBlock((int) Math.floor(x), (int) Math.floor(y - 0.1), (int) Math.floor(z));
            if (under != Block.AIR && !Block.isLiquid(under)) {
                entities.spawnBlockParticles((int) Math.floor(x), (int) Math.floor(y - 0.1), (int) Math.floor(z), under, 1);
            }
        }
        if (!mounted && horiz > 0.001) world.stats.distanceWalkedCm += (long) Math.round(horiz * 100.0);
        if (!mounted && horiz > 0.015) {
            float moveYaw = (float) Math.atan2(-dxMove, -dzMove);
            if (fwd < -0.1f) moveYaw = wrapAngle(moveYaw + (float) Math.PI);
            bodyYaw = wrapAngle(bodyYaw + wrapAngle(moveYaw - bodyYaw) * 0.25f);
        }
        if (swingAnim > 0.4f) {
            bodyYaw = wrapAngle(bodyYaw + wrapAngle(yaw - bodyYaw) * 0.35f);
        }
        // Head can turn +/- 50 degrees independently before dragging the body
        float maxHeadOffset = (float) Math.toRadians(50.0);
        float headDiff = wrapAngle(yaw - bodyYaw);
        if (headDiff > maxHeadOffset) bodyYaw = wrapAngle(yaw - maxHeadOffset);
        else if (headDiff < -maxHeadOffset) bodyYaw = wrapAngle(yaw + maxHeadOffset);

        // Footsteps, view bobbing, and bold wide F5 limb swing cadence (no twitchy high-frequency legs!)
        float targetWalkAmt;
        if (mounted) {
            bobAmount *= 0.65f;
            if (bobAmount < 0.005f) bobAmount = 0f;
            targetWalkAmt = 0f;
        } else if (onGround && !flying) {
            bobPhase += (float) horiz * 1.45f;
            bobAmount += ((float) Math.min(1.0, horiz * 4.5) - bobAmount) * 0.22f;
            walkPhase += (float) horiz * 2.15f;
            targetWalkAmt = (float) Math.min(1.0, horiz * 4.4);
            stepDist += horiz;
            if (stepDist > 1.85) {
                stepDist = 0;
                int under = world.getBlock((int) Math.floor(x), (int) Math.floor(y - 0.1), (int) Math.floor(z));
                if (under != Block.AIR && !sneaking && !inWater) Audio.step(under);
                if (entities != null && !sneaking && vibCooldown <= 0) {
                    vibCooldown = 10;
                    entities.emitVibration(x, y, z, 1);
                }
            }
            if (Settings.difficulty > 0) {
                if (inWater) exhaustion += (float) horiz * 0.01f;
                else if (sprinting) exhaustion += (float) horiz * 0.10f;
            }
        } else {
            bobAmount *= 0.85f;
            walkPhase += (float) horiz * (flying ? 1.45f : 2.0f);
            targetWalkAmt = (float) Math.min(flying ? 1.0 : 0.95, horiz * 3.2);
            if (inWater && Settings.difficulty > 0) exhaustion += (float) horiz * 0.01f;
        }
        walkAmount += (targetWalkAmt - walkAmount) * 0.30f;
        if (walkAmount < 0.01f) walkAmount = 0f;

        // Void damage below Y=-64 applies in ALL modes (except Spectator) and bypasses Armor/Effects/Totem!
        if (!spectator && y < Chunk.MIN_Y) {
            if (++voidTimer >= 10) {
                voidTimer = 0;
                hurt(world, entities, DamageSource.outOfWorld(), 4f, 0, 0, 0);
            }
        } else {
            voidTimer = 9;
        }

        // Survival & Adventure hazards (lava, fire, magma, campfires, suffocation, powder snow freeze, sweet berry, cactus, drowning, hunger)
        if (world.gameMode == 0 || world.gameMode == 2) {
            if (inWater || fireTicks > 0) { if (inWater) fireTicks = 0; }
            boolean inFireBlk = touchingBlock(world, Block.FIRE);
            boolean inCampfire = touchingLitCampfire(world, Block.CAMPFIRE);
            boolean inSoulCampfire = touchingLitCampfire(world, Block.SOUL_CAMPFIRE);
            boolean inPowder = touchingBlock(world, Block.POWDER_SNOW);
            boolean inBerry = touchingBlock(world, Block.SWEET_BERRY_BUSH);
            int underDmgBlk = onGround ? world.getBlock(bx, (int) Math.floor(y - 0.05), bz) : Block.AIR;

            if (inLava) {
                int maxFP = 0;
                for (int ai = 0; ai < 4; ai++) if (!Item.empty(armor[ai])) maxFP = Math.max(maxFP, armor[ai].getEnchant("fire_protection"));
                int burnLen = Math.max(20, Math.round(300 * (1f - 0.15f * Math.min(4, maxFP))));
                fireTicks = Math.max(fireTicks, burnLen); // 15s burning reduced by Fire Protection
                if (++lavaTimer >= 10) {
                    lavaTimer = 0;
                    hurt(world, entities, DamageSource.lava(), 4f, 0, 0, 0);
                }
            } else {
                lavaTimer = 10;
            }
            if (inFireBlk) {
                int maxFP = 0;
                for (int ai = 0; ai < 4; ai++) if (!Item.empty(armor[ai])) maxFP = Math.max(maxFP, armor[ai].getEnchant("fire_protection"));
                int burnLen = Math.max(20, Math.round(160 * (1f - 0.15f * Math.min(4, maxFP))));
                fireTicks = Math.max(fireTicks, burnLen);
                if (!inLava && (world.totalTicks % 10 == 0)) {
                    hurt(world, entities, DamageSource.inFire(), 1f, 0, 0, 0);
                }
            }
            if (fireTicks > 0 && !inLava && !inFireBlk && world.isOpenToRain(bx, (int) Math.floor(y + 1.0), bz)) {
                fireTicks = 0;
            }
            if (fireTicks > 0) {
                int cby = (int) Math.floor(y + 0.1);
                if (world.getBlock(bx, cby, bz) == Block.CAULDRON) {
                    int cm = world.getMeta(bx, cby, bz);
                    if ((cm & 3) > 0 && ((cm >> 2) & 3) <= 1) {
                        fireTicks = 0;
                        world.setBlock(bx, cby, bz, Block.CAULDRON, cm - 1, true);
                        Audio.splash(bx + 0.5, cby + 0.5, bz + 0.5);
                    }
                }
            }
            if (fireTicks > 0) {
                freezeTicks = 0;
                fireTicks--;
                if (!inLava && ++fireDmgTick >= 20) {
                    fireDmgTick = 0;
                    hurt(world, entities, DamageSource.fire(), 1f, 0, 0, 0);
                }
            } else {
                fireDmgTick = 19;
            }
            if (inCampfire || inSoulCampfire) {
                if (!sneaking && fireResTicks <= 0 && ++campfireTimer >= 10) {
                    campfireTimer = 0;
                    hurt(world, entities, inSoulCampfire ? DamageSource.soulCampfire() : DamageSource.campfire(), inSoulCampfire ? 2f : 1f, 0, 0, 0);
                }
            } else {
                campfireTimer = 9;
            }
            if (onGround && underDmgBlk == Block.MAGMA_BLOCK && !sneaking && !hasFrostWalker()) {
                if (++magmaTimer >= 10) {
                    magmaTimer = 0;
                    hurt(world, entities, DamageSource.magma(), 1f, 0, 0, 0);
                }
            } else {
                magmaTimer = 9;
            }
            if (inPowder) {
                freezeTicks = Math.min(140, freezeTicks + 1);
                if (freezeTicks >= 140 && !hasLeatherArmor() && world.gameRules.freezeDamage) {
                    if (++freezeDmgTimer >= 40) {
                        freezeDmgTimer = 0;
                        hurt(world, entities, DamageSource.freeze(), 1f, 0, 0, 0);
                    }
                } else freezeDmgTimer = 39;
            } else {
                freezeTicks = Math.max(0, freezeTicks - 2);
                freezeDmgTimer = 39;
            }
            if (inBerry && (horiz > 0.015 || Math.abs(vy) > 0.05)) {
                if (++berryTimer >= 10) {
                    berryTimer = 0;
                    hurt(world, entities, DamageSource.sweetBerry(), 1f, 0, 0, 0);
                }
            } else {
                berryTimer = 9;
            }
            if (Block.solid[eyeBlk] && Block.opaque[eyeBlk] && Block.cubeIcon(eyeBlk)) {
                if (++suffocTimer >= 10) {
                    suffocTimer = 0;
                    hurt(world, entities, DamageSource.suffocation(), 1f, 0, 0, 0);
                }
            } else {
                suffocTimer = 9;
            }
            if (touchingBlock(world, Block.CACTUS)) hurt(world, entities, DamageSource.cactus(), 1f, 0, 0.15, 0);

            if (eyesInWater) {
                int resp = respirationLevel();
                if (waterBreathingTicks > 0 || conduitPowerTicks > 0) {
                    air = Math.min(300, air + 2);
                } else if (!Item.empty(armor[0]) && armor[0].id == Item.TURTLE_HELMET && turtleAirTicks > 0) {
                    turtleAirTicks--;
                } else if (resp == 0 || rand.nextInt(resp + 1) == 0) {
                    if (--air <= -20) {
                        air = 0;
                        if (world.gameRules.drowningDamage && (resp == 0 || rand.nextFloat() >= (resp / (resp + 1.0f)))) {
                            hurt(world, entities, DamageSource.drown(), 2f, 0, 0, 0);
                        }
                    }
                }
            } else {
                air = Math.min(300, air + 5);
                if (!Item.empty(armor[0]) && armor[0].id == Item.TURTLE_HELMET) turtleAirTicks = 200;
            }

            tickHunger(world, entities);
        } else {
            exhaustion = 0; regenTimer = starveTimer = 0;
            air = 300; health = 20; food = 20; fireTicks = 0; lavaTimer = 10; freezeTicks = 0;
        }

        // Tick unified effects map alongside legacy fast-path timers
        if (!effects.isEmpty()) {
            java.util.Iterator<java.util.Map.Entry<String, EffectInst>> eit = effects.entrySet().iterator();
            while (eit.hasNext()) {
                java.util.Map.Entry<String, EffectInst> e = eit.next();
                if (--e.getValue().ticks <= 0) eit.remove();
            }
        }
        // Active status effects tick (works in Survival, Adventure & Creative!)
        if (regenTicks > 0) {
            regenTicks--;
            int step = Math.max(1, 50 >> Math.min(5, Math.max(0, regenAmp - 1)));
            if ((regenTicks % step) == 0 && health < maxHealth()) health = Math.min(maxHealth(), health + 1);
            if (regenTicks == 0) regenAmp = 0;
        }
        if (saturationTicks > 0) {
            saturationTicks--;
            food = Math.min(20f, food + Math.max(1, saturationAmp));
            saturation = Math.min(food, saturation + 2f * Math.max(1, saturationAmp));
            if (saturationTicks == 0) saturationAmp = 0;
        }
        if (badOmenTicks > 0 && world.dimension == 0 && entities != null && (world.totalTicks % 20 == 0)) {
            boolean nearVillage = false;
            for (Entities.Mob m : entities.mobs) {
                if (m.type == MobRegistry.VILLAGER && m.alive() && Math.hypot(m.x - x, m.z - z) < 48.0) {
                    nearVillage = true; break;
                }
            }
            if (nearVillage) {
                badOmenTicks = 0;
                effects.remove("bad_omen");
                raidOmenAmp = Math.max(1, Math.min(5, badOmenAmp));
                applyEffect("raid_omen", 600, raidOmenAmp - 1, false);
                Audio.raidOmen(x, eyeY(), z);
                selectedNameText = "Набег начнётся через 30 секунд!";
                selectedNameTimer = 4.0f;
            }
        }
        if (raidOmenTicks > 0) {
            raidOmenTicks--;
            if (raidOmenTicks == 0 && entities != null && world.dimension == 0) {
                entities.startVillageRaid(world, this, x, y, z, raidOmenAmp);
            }
        }
        if (jumpBoostTicks > 0) { jumpBoostTicks--; if (jumpBoostTicks == 0) jumpBoostAmp = 0; }
        if (waterBreathingTicks > 0) waterBreathingTicks--;
        if (invisibilityTicks > 0) invisibilityTicks--;
        if (healthBoostTicks > 0) { healthBoostTicks--; if (healthBoostTicks == 0) { healthBoostAmp = 0; health = Math.min(health, maxHealth()); } }
        if (conduitPowerTicks > 0) conduitPowerTicks--;
        if (glowingTicks > 0) glowingTicks--;
        if (luckTicks > 0) { luckTicks--; if (luckTicks == 0) luckAmp = 0; }
        if (unluckTicks > 0) unluckTicks--;
        if (trialOmenTicks > 0) trialOmenTicks--;
        if (windChargedTicks > 0) windChargedTicks--;
        if (weavingTicks > 0) weavingTicks--;
        if (oozingTicks > 0) oozingTicks--;
        if (infestedTicks > 0) infestedTicks--;
        if (heroTicks > 0) heroTicks--;
        if (poisonTicks > 0) {
            poisonTicks--;
            int step = poisonAmp >= 2 ? 12 : 25;
            if ((poisonTicks % step) == 0 && (world.gameMode == 0 || world.gameMode == 2)) {
                float pDmg = (absorption > 0f) ? 1f : Math.max(0f, Math.min(1f, health - 1f));
                if (pDmg > 0.001f) {
                    invulnTimer = 0;
                    hurt(world, entities, DamageSource.poison(), pDmg, 0, 0, 0);
                }
            }
            if (poisonTicks == 0) poisonAmp = 0;
        }
        if (hungerTicks > 0) {
            hungerTicks--;
            if ((world.gameMode == 0 || world.gameMode == 2) && Settings.difficulty > 0) {
                exhaustion += 0.005f * Math.max(1, hungerAmp);
            }
            if (hungerTicks == 0) hungerAmp = 0;
        }
        if (absorptionTicks > 0) {
            absorptionTicks--;
            if (absorptionTicks == 0) absorption = 0f;
        }
        if (fireResTicks > 0) fireResTicks--;
        if (resistTicks > 0) { resistTicks--; if (resistTicks == 0) resistAmp = 0; }
        if (nightVisionTicks > 0) nightVisionTicks--;
        if (blindnessTicks > 0) blindnessTicks--;
        if (speedTicks > 0) { speedTicks--; if (speedTicks == 0) speedAmp = 0; }
        if (strengthTicks > 0) { strengthTicks--; if (strengthTicks == 0) strengthAmp = 0; }
        if (hasteTicks > 0) { hasteTicks--; if (hasteTicks == 0) hasteAmp = 0; }
        if (weaknessTicks > 0) { weaknessTicks--; if (weaknessTicks == 0) weaknessAmp = 0; }
        if (miningFatigueTicks > 0) {
            miningFatigueTicks--;
            if (miningFatigueTicks == 0) miningFatigueAmp = 0;
        }
        if (levitationTicks > 0) {
            levitationTicks--;
            if (levitationTicks == 0) levitationAmp = 0;
        }
        if (slownessTicks > 0) { slownessTicks--; if (slownessTicks == 0) slownessAmp = 0; }
        if (darknessTicks > 0) darknessTicks--;
        if (dolphinsGraceTicks > 0) dolphinsGraceTicks--;
        if (badOmenTicks > 0) badOmenTicks--;
        if (witherTicks > 0) {
            witherTicks--;
            if (++witherTimer >= 40) {
                witherTimer = 0;
                if (world.gameMode == 0 || world.gameMode == 2) {
                    invulnTimer = 0;
                    hurt(world, entities, DamageSource.wither(), 1f, 0, 0, 0);
                }
            }
        } else {
            witherTimer = 0;
        }
        if (nauseaTicks > 0) {
            nauseaTicks--;
            nauseaOverlay = Math.min(1f, nauseaOverlay + 0.035f);
        } else {
            nauseaOverlay = Math.max(0f, nauseaOverlay - 0.045f);
        }

        fishingCast = (entities != null && entities.activeBobber != null);
        fishingCastOffhand = fishingCast && entities.activeBobber.castOffhand;
        if (sleeping) {
            vx = 0; vz = 0;
            boolean wakeNow = !alive() || !Block.isBed(world.getBlock(sleepBedX, sleepBedY, sleepBedZ))
                    || (allowInput && (Input.keys[Settings.keySneak] || Input.keys[Settings.keyJump]));
            if (wakeNow) {
                sleeping = false;
                sleepTimer = 0;
            } else if (++sleepTimer >= 100) {
                world.time = (world.time / 24000L + 1L) * 24000L + 1000L;
                world.clearWeather();
                if (entities != null) MobAI.onPlayerWake(world, entities, this);
                sleeping = false;
                sleepTimer = 0;
                selectedNameText = "Вы проспали до утра! Точка возрождения установлена.";
                selectedNameTimer = 3.0f;
            }
        }

        if (world.dimension == 2 && y < -32.0 && (world.gameMode == 0 || world.gameMode == 2) && invulnTimer <= 0) {
            hurt(world, entities, DamageSource.outOfWorld(), 4f, 0, 0, 0);
        }
        if (touchingBlock(world, Block.END_PORTAL) && !portalWaitingExit) {
            pendingEndPortal = true;
        }
        if (world.dimension == 2 && touchingBlock(world, Block.END_GATEWAY) && !portalWaitingExit) {
            boolean goOuter = Math.hypot(x, z) < 400.0;
            int tx = goOuter ? 1000 : 0, tz = 0;
            world.getOrCreateChunk(tx >> 4, tz >> 4);
            int ty = goOuter ? 65 : 65;
            for (int oz = -1; oz <= 1; oz++)
                for (int ox = -1; ox <= 1; ox++) {
                    world.setBlock(tx + ox, ty - 1, tz + oz, Block.END_STONE, 0, false);
                    world.setBlock(tx + ox, ty, tz + oz, Block.AIR, 0, false);
                    world.setBlock(tx + ox, ty + 1, tz + oz, Block.AIR, 0, false);
                }
            world.rebuildSync(world.getChunk(tx >> 4, tz >> 4));
            x = prevX = tx + 0.5; y = prevY = ty + 0.05; z = prevZ = tz + 0.5;
            vx = vy = vz = 0;
            portalWaitingExit = true;
            world.grantAdvancement("end_gateway");
            Audio.portalTravel();
        }

        // Nether Portal charge (~3.5s in Survival, instant in Creative!), screen overlay & nearby hum
        inPortal = touchingBlock(world, Block.NETHER_PORTAL);
        if (inPortal) {
            if (!portalWaitingExit) {
                if (world.gameMode == 1) {
                    Audio.portalTrigger();
                    pendingDimSwitch = true;
                } else {
                    if (portalTimer <= 0.001f) Audio.portalTrigger();
                    portalTimer += 0.05f / 3.5f; // ~3.5 seconds
                    if (portalTimer >= 1.0f) {
                        portalTimer = 0f;
                        pendingDimSwitch = true;
                    }
                }
            }
        } else {
            if (!touchingBlock(world, Block.END_PORTAL) && !touchingBlock(world, Block.END_GATEWAY)) {
                portalWaitingExit = false;
            }
            portalTimer = Math.max(0f, portalTimer - 0.06f);
        }
        float targetOverlay = (inPortal && !portalWaitingExit) ? Math.min(1f, Math.max(0.22f, portalTimer)) : 0f;
        portalOverlay += (targetOverlay - portalOverlay) * 0.14f;
        if (portalOverlay < 0.005f) portalOverlay = 0f;

        if (++portalHumTick >= 110) {
            portalHumTick = 0;
            int px0 = (int) Math.floor(x), py0 = (int) Math.floor(y + 1), pz0 = (int) Math.floor(z);
            outerHum:
            for (int oy = -4; oy <= 4; oy += 2)
                for (int oz = -7; oz <= 7; oz += 2)
                    for (int ox = -7; ox <= 7; ox += 2)
                        if (world.getBlock(px0 + ox, py0 + oy, pz0 + oz) == Block.NETHER_PORTAL) {
                            Audio.portalAmbient();
                            break outerHum;
                        }
        }

        // Frost Walker boots freeze still surface water into Ice in radius (2 + lvl) when walking on ground
        if (onGround && !inWater && hasFrostWalker()) {
            int fLvl = armor[3].getEnchant("frost_walker");
            int rad = 2 + fLvl;
            int wy = (int) Math.floor(y - 0.5);
            for (int fz = bz - rad; fz <= bz + rad; fz++) {
                for (int fx = bx - rad; fx <= bx + rad; fx++) {
                    if ((fx - bx) * (fx - bx) + (fz - bz) * (fz - bz) <= rad * rad) {
                        if (world.getBlock(fx, wy, fz) == Block.WATER && world.getMeta(fx, wy, fz) == 0 && world.getBlock(fx, wy + 1, fz) == Block.AIR) {
                            world.setBlock(fx, wy, fz, Block.ICE, 0, true);
                        }
                    }
                }
            }
        }
        Item.Stack eatStack = (usingBow || usingCrossbow || usingTrident) ? null : edibleStack(world);
        if (allowInput && Input.buttons[GLFW_MOUSE_BUTTON_RIGHT] && eatStack != null && (eatTimer > 0f || placeCooldown == 0)) {
            float eatDur = Math.max(1, Item.eatTicks[eatStack.id]) / 20.0f;
            eatTimer += 0.05f;
            int eTicks = Math.round(eatTimer * 20f);
            // Every 4 ticks (0.2s): drink honey / drink / crunch + crumbs
            if (eTicks % 4 == 1) {
                if (eatStack.id == Item.HONEY_BOTTLE) {
                    Audio.drinkHoney();
                } else if (Item.isDrink[eatStack.id]) {
                    Audio.drink();
                } else {
                    Audio.eat();
                    if (entities != null) {
                        Vector3f ld = lookDir();
                        entities.spawnItemParticles(x + ld.x * 0.45, eyeY() - 0.14 + ld.y * 0.35, z + ld.z * 0.45, eatStack.id, 4);
                    }
                }
            }
            if (eatTimer >= eatDur) {
                consumeFood(world, entities, eatStack);
                eatTimer = 0;
                placeCooldown = 5;
                onSelectChanged();
            }
        } else eatTimer = 0;
    }

    private void consumeFood(World world, Entities entities, Item.Stack eatStack) {
        int id = eatStack.id;
        world.progress.eat(id);
        if (Item.food[id] > 0) {
            food = Math.min(20f, food + Item.food[id]);
            saturation = Math.min(food, saturation + Item.saturation[id]);
        }
        switch (id) {
            case Item.CHICKEN:
                if (rand.nextFloat() < 0.30f) applyHunger(600, 1);
                break;
            case Item.ROTTEN_FLESH:
                if (rand.nextFloat() < 0.80f) applyHunger(600, 1);
                break;
            case Item.SPIDER_EYE:
                applyPoison(100, 1);
                break;
            case Item.POISONOUS_POTATO:
                if (rand.nextFloat() < 0.60f) applyPoison(100, 1);
                break;
            case Item.PUFFERFISH:
                applyPoison(1200, 2);
                applyHunger(300, 3);
                nauseaTicks = Math.max(nauseaTicks, 300);
                break;
            case Item.GOLDEN_APPLE:
                applyRegen(100, 2);
                absorptionTicks = Math.max(absorptionTicks, 2400);
                absorption = Math.max(absorption, 4f);
                break;
            case Item.ENCHANTED_GOLDEN_APPLE:
                applyRegen(400, 2);
                absorptionTicks = Math.max(absorptionTicks, 2400);
                absorption = Math.max(absorption, 16f);
                applyResistance(6000, 0);
                fireResTicks = Math.max(fireResTicks, 6000);
                break;
            case Item.HONEY_BOTTLE:
                clearEffect("poison");
                break;
            case Item.MILK_BUCKET:
                clearEffects();
                break;
            case Item.SUSPICIOUS_STEW:
                applyRandomStewEffect();
                break;
            case Item.CHORUS_FRUIT:
                chorusTeleport(world);
                chorusFruitCooldown = 20;
                break;
            case Item.OMINOUS_BOTTLE:
                badOmenAmp = Math.max(1, Math.min(5, eatStack.potionAmp + 1));
                applyEffect("bad_omen", 120000, badOmenAmp - 1, false);
                Audio.ominousBottleDispose(x, eyeY(), z);
                break;
            default:
                if (Potions.isDrinkable(id)) {
                    Potions.applyToPlayer(world, entities, this, id, eatStack.potionDurSec, eatStack.potionAmp, 1.0f);
                }
                break;
        }
        if (id != Item.MILK_BUCKET && !Item.isPotion(id)) Audio.burp();
        if (world.gameMode == 0 || world.gameMode == 2) {
            int ret = Item.returnItem[id];
            eatStack.count--;
            if (eatStack.count <= 0) {
                Item.Stack replacement = ret > 0 ? new Item.Stack(ret, 1) : null;
                if (eatStack == inv[selected]) inv[selected] = replacement;
                else if (eatStack == offhand[0]) offhand[0] = replacement;
            } else if (ret > 0) {
                Item.Stack extra = new Item.Stack(ret, 1);
                if (!addItem(extra) && entities != null) scatterDrop(entities, extra);
            }
        }
    }

    private void applyRandomStewEffect() {
        switch (rand.nextInt(6)) {
            case 0: applyRegen(160, 1); break;                                         // Oxeye Daisy: Regen I 8s
            case 1: food = Math.min(20f, food + 7f); saturation = Math.min(food, saturation + 14f); break; // Dandelion: Saturation
            case 2: nightVisionTicks = Math.max(nightVisionTicks, 100); break;         // Poppy: Night Vision 5s
            case 3: fireResTicks = Math.max(fireResTicks, 80); break;                  // Allium: Fire Resistance 4s
            case 4: applyPoison(240, 1); break;                                        // Lily of the Valley: Poison I 12s
            default: blindnessTicks = Math.max(blindnessTicks, 220); break;            // Azure Bluet: Blindness 11s
        }
    }

    private void chorusTeleport(World world) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double tx = x + (rand.nextDouble() - 0.5) * 16.0;
            double tz = z + (rand.nextDouble() - 0.5) * 16.0;
            int bx = (int) Math.floor(tx), bz = (int) Math.floor(tz);
            int minT = (world.dimension == 1) ? 2 : (Chunk.MIN_Y + 2);
            int maxT = (world.dimension == 1) ? (WorldGen.NETHER_HEIGHT - 3) : (Chunk.MAX_Y - 3);
            int startY = Math.max(minT, Math.min(maxT, (int) Math.floor(y + (rand.nextDouble() - 0.5) * 16.0)));
            for (int ty = startY; ty >= minT - 1; ty--) {
                int below = world.getBlock(bx, ty - 1, bz);
                int b0 = world.getBlock(bx, ty, bz);
                int b1 = world.getBlock(bx, ty + 1, bz);
                if (Block.solid[below] && !Block.isLiquid(b0) && !Block.isLiquid(b1) && !collides(world, tx, ty, tz)) {
                    Audio.chorusTeleport(x, y + 1, z);
                    x = prevX = tx; y = prevY = ty; z = prevZ = tz;
                    vx = vy = vz = 0; falling = false; fallDistance = 0.0;
                    Audio.chorusTeleport(x, y + 1, z);
                    return;
                }
            }
        }
    }

    public boolean isSlidingDownHoney(World w) {
        if (onGround || flying || inWater || inLava || vy >= -0.04) return false;
        int y0 = (int) Math.floor(y + 0.10);
        int y1 = (int) Math.floor(y + curHeight() - 0.10);
        double r = HW + 0.06;
        int x0 = (int) Math.floor(x - r), x1 = (int) Math.floor(x + r);
        int z0 = (int) Math.floor(z - r), z1 = (int) Math.floor(z + r);
        for (int yy = y0; yy <= y1; yy++) {
            for (int zz = z0; zz <= z1; zz++) {
                for (int xx = x0; xx <= x1; xx++) {
                    if (w.getBlock(xx, yy, zz) == Block.HONEY_BLOCK) return true;
                }
            }
        }
        return false;
    }

    private Item.Stack edibleStack(World world) {
        if (world.gameMode == 3) return null;
        boolean needFood = (food < 20) || (world.gameMode == 1);
        Item.Stack mh = held();
        if (!Item.empty(mh) && Item.edible[mh.id] && (needFood || Item.alwaysEdible[mh.id])
                && !(mh.id == Item.CHORUS_FRUIT && chorusFruitCooldown > 0)) return mh;
        Item.Stack oh = offhand[0];
        if (!Item.empty(oh) && Item.edible[oh.id] && (needFood || Item.alwaysEdible[oh.id])
                && !(oh.id == Item.CHORUS_FRUIT && chorusFruitCooldown > 0)) return oh;
        return null;
    }

    private boolean touchingBlock(World w, int id) {
        int x0 = (int) Math.floor(x - HW - 0.05), x1 = (int) Math.floor(x + HW + 0.05);
        int y0 = (int) Math.floor(y), y1 = (int) Math.floor(y + curHeight());
        int z0 = (int) Math.floor(z - HW - 0.05), z1 = (int) Math.floor(z + HW + 0.05);
        for (int yy = y0; yy <= y1; yy++)
            for (int zz = z0; zz <= z1; zz++)
                for (int xx = x0; xx <= x1; xx++)
                    if (w.getBlock(xx, yy, zz) == id) return true;
        return false;
    }

    private boolean touchingLitCampfire(World w, int id) {
        int x0 = (int) Math.floor(x - HW - 0.05), x1 = (int) Math.floor(x + HW + 0.05);
        int y0 = (int) Math.floor(y), y1 = (int) Math.floor(y + 0.6);
        int z0 = (int) Math.floor(z - HW - 0.05), z1 = (int) Math.floor(z + HW + 0.05);
        for (int yy = y0; yy <= y1; yy++)
            for (int zz = z0; zz <= z1; zz++)
                for (int xx = x0; xx <= x1; xx++)
                    if (w.getBlock(xx, yy, zz) == id && (w.getMeta(xx, yy, zz) & 4) == 0) return true;
        return false;
    }

    private boolean moveAxis(World w, double dx, double dy, double dz) {
        double nx = x + dx, ny = y + dy, nz = z + dz;
        if (collides(w, nx, ny, nz)) return true;
        x = nx; y = ny; z = nz;
        return false;
    }

    private boolean checkScaffoldFloor = false;

    private double findStepUpY(World w, double nx, double curY, double nz, double maxStep) {
        double pMinX = nx - HW, pMaxX = nx + HW;
        double pMinZ = nz - HW, pMaxZ = nz + HW;
        int x0 = (int) Math.floor(pMinX), x1 = (int) Math.floor(pMaxX);
        int y0 = (int) Math.floor(curY - 0.55), y1 = (int) Math.floor(curY + maxStep);
        int z0 = (int) Math.floor(pMinZ), z1 = (int) Math.floor(pMaxZ);
        double best = Double.NaN;
        for (int yy = y0; yy <= y1; yy++) {
            for (int zz = z0; zz <= z1; zz++) {
                for (int xx = x0; xx <= x1; xx++) {
                    int id = w.getBlock(xx, yy, zz);
                    if (!Block.solid[id] || id == Block.SCAFFOLDING || id == Block.POWDER_SNOW) continue;
                    boolean useBoxes = Block.isStairs(id) || id == Block.CAULDRON || id == Block.HOPPER || Block.isWall(id) || Block.isAnvil(id);
                    if (useBoxes) {
                        float[][] bs = w.blockBoxes(xx, yy, zz);
                        for (float[] b : bs) {
                            if (pMaxX > xx + b[0] && pMinX < xx + b[3] && pMaxZ > zz + b[2] && pMinZ < zz + b[5]) {
                                double top = yy + (Block.isWall(id) ? 1.5f : b[4]);
                                if (top > curY + 0.001 && top <= curY + maxStep + 1e-4 && (Double.isNaN(best) || top > best)) best = top;
                            }
                        }
                        continue;
                    }
                    float[] b = w.blockCollisionBounds(xx, yy, zz);
                    if (b == null) continue;
                    if (pMaxX > xx + b[0] && pMinX < xx + b[3] && pMaxZ > zz + b[2] && pMinZ < zz + b[5]) {
                        double top = yy + b[4];
                        if (top > curY + 0.001 && top <= curY + maxStep + 1e-4) {
                            if (Double.isNaN(best) || top > best) best = top;
                        }
                    }
                }
            }
        }
        return best;
    }

    private double findLandingTopY(World w, double cx, double curY, double targetY, double cz) {
        double pMinX = cx - HW, pMaxX = cx + HW;
        double pMinZ = cz - HW, pMaxZ = cz + HW;
        int x0 = (int) Math.floor(pMinX), x1 = (int) Math.floor(pMaxX);
        int y0 = (int) Math.floor(targetY - 0.55), y1 = (int) Math.floor(curY + 0.05);
        int z0 = (int) Math.floor(pMinZ), z1 = (int) Math.floor(pMaxZ);
        double best = Double.NaN;
        for (int yy = y0; yy <= y1; yy++) {
            for (int zz = z0; zz <= z1; zz++) {
                for (int xx = x0; xx <= x1; xx++) {
                    int id = w.getBlock(xx, yy, zz);
                    if (id == Block.SCAFFOLDING) {
                        if (!sneaking && curY >= yy + 13.5 / 16.0 - 0.02 && pMaxX > xx && pMinX < xx + 1.0 && pMaxZ > zz && pMinZ < zz + 1.0) {
                            double top = yy + 1.0;
                            if (top >= targetY - 1e-4 && top <= curY + 0.08 && (Double.isNaN(best) || top > best)) best = top;
                        }
                        continue;
                    }
                    if (id == Block.POWDER_SNOW) {
                        if (hasLeatherBoots() && !sneaking && curY >= yy + 0.72 && pMaxX > xx && pMinX < xx + 1.0 && pMaxZ > zz && pMinZ < zz + 1.0) {
                            double top = yy + 1.0;
                            if (top >= targetY - 1e-4 && top <= curY + 0.08 && (Double.isNaN(best) || top > best)) best = top;
                        }
                        continue;
                    }
                    if (!Block.solid[id]) continue;
                    boolean useBoxes = Block.isStairs(id) || id == Block.CAULDRON || id == Block.HOPPER || Block.isWall(id) || Block.isAnvil(id);
                    if (useBoxes) {
                        float[][] bs = w.blockBoxes(xx, yy, zz);
                        for (float[] b : bs) {
                            if (pMaxX > xx + b[0] && pMinX < xx + b[3] && pMaxZ > zz + b[2] && pMinZ < zz + b[5]) {
                                double top = yy + (Block.isWall(id) ? 1.5f : b[4]);
                                if (top >= targetY - 1e-4 && top <= curY + 0.08 && (Double.isNaN(best) || top > best)) best = top;
                            }
                        }
                        continue;
                    }
                    float[] b = w.blockCollisionBounds(xx, yy, zz);
                    if (b == null) continue;
                    if (pMaxX > xx + b[0] && pMinX < xx + b[3] && pMaxZ > zz + b[2] && pMinZ < zz + b[5]) {
                        double top = yy + b[4];
                        if (top >= targetY - 1e-4 && top <= curY + 0.08) {
                            if (Double.isNaN(best) || top > best) best = top;
                        }
                    }
                }
            }
        }
        return best;
    }

    public boolean collides(World w, double cx, double cy, double cz) {
        return collidesHeight(w, cx, cy, cz, curHeight());
    }

    public boolean collidesHeight(World w, double cx, double cy, double cz, float h) {
        double pMinX = cx - HW, pMaxX = cx + HW;
        double pMinY = cy + 0.001, pMaxY = cy + h - 0.01;
        double pMinZ = cz - HW, pMaxZ = cz + HW;
        int x0 = (int) Math.floor(pMinX), x1 = (int) Math.floor(pMaxX);
        int y0 = (int) Math.floor(pMinY - 0.55), y1 = (int) Math.floor(pMaxY);
        int z0 = (int) Math.floor(pMinZ), z1 = (int) Math.floor(pMaxZ);
        for (int yy = y0; yy <= y1; yy++)
            for (int zz = z0; zz <= z1; zz++)
                for (int xx = x0; xx <= x1; xx++) {
                    int id = w.getBlock(xx, yy, zz);
                    if (id == Block.SCAFFOLDING) {
                        if (checkScaffoldFloor && !sneaking && pMinY >= yy + 13.5 / 16.0 && pMinY < yy + 1.0 && pMaxY > yy + 14.0 / 16.0)
                            return true;
                        continue;
                    }
                    if (id == Block.POWDER_SNOW) {
                        if (hasLeatherBoots() && !sneaking && pMinY >= yy + 0.72 && pMinY < yy + 1.0) return true;
                        continue;
                    }
                    if (!Block.solid[id]) continue;
                    if (Variants.type(id) == Block.OAK_FENCE_GATE) {
                        int gm = w.getMeta(xx, yy, zz);
                        if ((gm & 4) != 0) continue;
                        int gdir = gm & 3;
                        float gx0 = (gdir == 0 || gdir == 1) ? 0f : 6f / 16f, gx1 = (gdir == 0 || gdir == 1) ? 1f : 10f / 16f;
                        float gz0 = (gdir == 0 || gdir == 1) ? 6f / 16f : 0f, gz1 = (gdir == 0 || gdir == 1) ? 10f / 16f : 1f;
                        if (pMaxX > xx + gx0 && pMinX < xx + gx1 && pMaxZ > zz + gz0 && pMinZ < zz + gz1 && pMaxY > yy && pMinY < yy + 1.5)
                            return true;
                        continue;
                    }
                    // Exact 14x16x14 px Cactus inset hitbox (1px sand margin around cactus is walkable!)
                    if (id == Block.CACTUS) {
                        if (pMaxX > xx + 0.0625 && pMinX < xx + 0.9375 && pMaxZ > zz + 0.0625 && pMinZ < zz + 0.9375
                                && pMaxY > yy && pMinY < yy + 1.0)
                            return true;
                        continue;
                    }
                    if (id == Block.COMPOSTER) {
                        if (pMaxY <= yy || pMinY >= yy + 1.0) continue;
                        int lvl = Math.min(8, w.getMeta(xx, yy, zz) & 15);
                        double floorTop = yy + (lvl == 0 ? 2.0 / 16.0 : Math.min(15.0, 2.0 + lvl * 1.625) / 16.0);
                        if (pMinY < floorTop - 0.001) return true;
                        if (pMinX < xx + 2.0 / 16.0 || pMaxX > xx + 14.0 / 16.0 || pMinZ < zz + 2.0 / 16.0 || pMaxZ > zz + 14.0 / 16.0)
                            return true;
                        continue;
                    }
                    if (id == Block.IRON_BARS || Block.isPane(id) || Variants.type(id) == Block.OAK_FENCE || id == Block.NETHER_BRICK_FENCE) {
                        boolean thin = (id == Block.IRON_BARS || Block.isPane(id));
                        double mn = thin ? (7.0 / 16.0) : (6.0 / 16.0), mx = 1.0 - mn;
                        double topY = yy + (thin ? 1.0 : 1.5);
                        if (pMaxY > yy && pMinY < topY) {
                            if (pMaxX > xx + mn && pMinX < xx + mx && pMaxZ > zz + mn && pMinZ < zz + mx) return true;
                            boolean cN = thin ? (id == Block.IRON_BARS ? w.isIronBarConn(w.getBlock(xx, yy, zz - 1)) : w.isPaneConn(w.getBlock(xx, yy, zz - 1))) : w.isFenceConn(w.getBlock(xx, yy, zz - 1));
                            boolean cS = thin ? (id == Block.IRON_BARS ? w.isIronBarConn(w.getBlock(xx, yy, zz + 1)) : w.isPaneConn(w.getBlock(xx, yy, zz + 1))) : w.isFenceConn(w.getBlock(xx, yy, zz + 1));
                            boolean cW = thin ? (id == Block.IRON_BARS ? w.isIronBarConn(w.getBlock(xx - 1, yy, zz)) : w.isPaneConn(w.getBlock(xx - 1, yy, zz))) : w.isFenceConn(w.getBlock(xx - 1, yy, zz));
                            boolean cE = thin ? (id == Block.IRON_BARS ? w.isIronBarConn(w.getBlock(xx + 1, yy, zz)) : w.isPaneConn(w.getBlock(xx + 1, yy, zz))) : w.isFenceConn(w.getBlock(xx + 1, yy, zz));
                            if (cN && pMaxX > xx + mn && pMinX < xx + mx && pMaxZ > zz && pMinZ < zz + mn) return true;
                            if (cS && pMaxX > xx + mn && pMinX < xx + mx && pMaxZ > zz + mx && pMinZ < zz + 1.0) return true;
                            if (cW && pMaxX > xx && pMinX < xx + mn && pMaxZ > zz + mn && pMinZ < zz + mx) return true;
                            if (cE && pMaxX > xx + mx && pMinX < xx + 1.0 && pMaxZ > zz + mn && pMinZ < zz + mx) return true;
                        }
                        continue;
                    }
                    if (id == Block.CAKE) {
                        int bites = Math.max(0, Math.min(6, w.getMeta(xx, yy, zz)));
                        double x0c = xx + (1 + bites * 2) / 16.0;
                        if (pMaxX > x0c && pMinX < xx + 15.0 / 16.0 && pMaxY > yy && pMinY < yy + 0.5
                                && pMaxZ > zz + 1.0 / 16.0 && pMinZ < zz + 15.0 / 16.0)
                            return true;
                        continue;
                    }
                    if (id == Block.POINTED_DRIPSTONE || Block.isStairs(id) || id == Block.CAULDRON || id == Block.HOPPER || Block.isWall(id) || Block.isAnvil(id)) {
                        float[][] bs = w.blockBoxes(xx, yy, zz);
                        float hOver = Block.isWall(id) ? 1.5f : -1f;
                        for (float[] b : bs) {
                            float topY = hOver > 0 ? hOver : b[4];
                            if (pMaxX > xx + b[0] && pMinX < xx + b[3] && pMaxY > yy + b[1] && pMinY < yy + topY
                                    && pMaxZ > zz + b[2] && pMinZ < zz + b[5])
                                return true;
                        }
                        continue;
                    }
                    if (!Block.cubeIcon(id) || id == Block.DIRT_PATH || id == Block.END_PORTAL_FRAME || Block.isPressurePlate(id)) {
                        float[] b = w.blockCollisionBounds(xx, yy, zz);
                        if (b != null && pMaxX > xx + b[0] && pMinX < xx + b[3] && pMaxY > yy + b[1] && pMinY < yy + b[4]
                                && pMaxZ > zz + b[2] && pMinZ < zz + b[5])
                            return true;
                        continue;
                    }
                    if (pMaxY > yy && pMinY < yy + 1.0) return true;
                }
        return false;
    }

    public void tickMining(World world, Entities entities, World.RayHit hit, boolean leftHeld) {
        Item.Stack cur = held();
        boolean holdingSword = !Item.empty(cur) && Item.toolType(cur.id) == Item.TT_SWORD;
        boolean advAllowed = (world.gameMode == 2 && hit != null && !Item.empty(cur) && cur.canDestroyBlock(hit.block));
        // Spectator (3), Adventure (2, without CanDestroy), and Swords in any mode cannot mine or break blocks!
        if (!leftHeld || holdingSword || world.gameMode == 3 || (world.gameMode == 2 && !advAllowed)) {
            mining = false;
            mineProgress = 0;
            breakCooldown = 0;
            return;
        }
        if (hit == null || breakCooldown > 0) return;

        int id = hit.block;
        float h = Block.hardness[id];
        if (h < 0 && world.gameMode == 0) { mining = false; mineProgress = 0; return; }

        if (!mining || mineX != hit.x || mineY != hit.y || mineZ != hit.z) {
            mining = true; mineX = hit.x; mineY = hit.y; mineZ = hit.z; mineProgress = 0;
            digSoundTick = 0;
            swing();
            Audio.dig(id);
            entities.spawnBlockParticles(hit.x, hit.y, hit.z, id, 2);
        }

        if (world.gameMode == 1 || h == 0) {
            breakBlock(world, entities, hit.x, hit.y, hit.z);
            mining = false; mineProgress = 0;
            breakCooldown = (world.gameMode == 1) ? 4 : 0;
            swing();
            return;
        }

        Item.Stack tool = held();
        float speed = breakSpeed(id, tool);
        float denom = canHarvest(id, tool) ? 30.0f : 100.0f;
        mineProgress += speed / (h * denom);
        if (++digSoundTick >= 4) {
            digSoundTick = 0;
            swing();
            Audio.dig(id);
            entities.spawnBlockParticles(hit.x, hit.y, hit.z, id, 2);
        }
        if (mineProgress >= 1.0f) {
            boolean vein = AdaptedMods.veins && world.gameMode == 0 && sneaking && Block.isOre(id)
                    && world.getBlock(hit.x, hit.y, hit.z) == id && !Item.empty(tool)
                    && Item.isTool(tool.id) && Item.toolType(tool.id) == Item.TT_PICK && canHarvest(id, tool);
            breakBlock(world, entities, hit.x, hit.y, hit.z);
            if (vein) mineVein(world, entities, hit, tool);
            mining = false; mineProgress = 0;
            breakCooldown = 5;
            exhaustion += 0.005f;
        }
    }

    public float breakSpeed(int blockId, Item.Stack tool) {
        float mul = 1.0f;
        int reqTool = Block.tool[blockId];
        if (!Item.empty(tool)) {
            if (Item.isTool(tool.id)) {
                int tt = Item.toolType(tool.id);
                boolean match = (reqTool == Block.T_PICK && tt == Item.TT_PICK)
                        || (reqTool == Block.T_AXE && tt == Item.TT_AXE)
                        || (reqTool == Block.T_SHOVEL && tt == Item.TT_SHOVEL)
                        || (reqTool == Block.T_HOE && tt == Item.TT_HOE);
                if (match) {
                    mul = Item.MAT_SPEED[Item.toolMat(tool.id)];
                    int eff = tool.getEnchant("efficiency");
                    if (eff > 0) mul += (eff * eff + 1);
                } else if (tt == Item.TT_SWORD && Block.isLeaves(blockId)) {
                    mul = 1.5f;
                } else if (tt == Item.TT_SWORD && blockId == Block.COBWEB) {
                    mul = 15.0f;
                }
            } else if (tool.id == Item.SHEARS) {
                if (Block.isLeaves(blockId) || blockId == Block.COBWEB) {
                    mul = 15.0f;
                    int eff = tool.getEnchant("efficiency");
                    if (eff > 0) mul += (eff * eff + 1);
                }
            }
        }
        if (hasteTicks > 0) mul *= (1.0f + 0.2f * Math.max(1, hasteAmp));
        if (miningFatigueTicks > 0) mul *= (float) Math.pow(0.3, Math.min(4, Math.max(1, miningFatigueAmp)));
        if (eyesInWater && !hasAquaAffinity()) mul /= 5.0f;
        if (!onGround && !flying) mul /= 5.0f;
        return mul;
    }

    // Only expand from an actual harvested block. Every neighbour uses normal drops and tool wear.
    private void mineVein(World world, Entities entities, World.RayHit hit, Item.Stack tool) {
        long[] queue = new long[64];
        queue[0] = World.blockKey(hit.x, hit.y, hit.z);
        int size = 1;
        for (int head = 0; head < size; head++) {
            long key = queue[head];
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                if (size == queue.length || held() != tool || Item.empty(tool)) return;
                int x = World.keyX(key) + dx, y = World.keyY(key) + dy, z = World.keyZ(key) + dz;
                if (y < Chunk.MIN_Y || y >= Chunk.MAX_Y || world.getBlock(x, y, z) != hit.block) continue;
                breakBlock(world, entities, x, y, z);
                if (world.getBlock(x, y, z) == hit.block) continue;
                queue[size++] = World.blockKey(x, y, z);
                exhaustion += .005f;
            }
        }
    }

    private boolean canHarvest(int blockId, Item.Stack tool) {
        int reqLvl = Block.harvest[blockId];
        if (reqLvl < 0) return true;
        if (Item.empty(tool) || !Item.isTool(tool.id)) return false;
        int rt = Block.tool[blockId], tt = Item.toolType(tool.id);
        if (rt == Block.T_PICK && tt != Item.TT_PICK) return false;
        if (rt == Block.T_AXE && tt != Item.TT_AXE) return false;
        if (rt == Block.T_SHOVEL && tt != Item.TT_SHOVEL) return false;
        if (rt == Block.T_HOE && tt != Item.TT_HOE) return false;
        return Item.MAT_LEVEL[Item.toolMat(tool.id)] >= reqLvl;
    }

    private void breakBlock(World world, Entities entities, int x, int y, int z) {
        int id = world.getBlock(x, y, z);
        if (id == Block.AIR) return;
        int blkMeta = world.getMeta(x, y, z);
        if (entities != null && !sneaking) entities.emitVibration(x + 0.5, y + 0.5, z + 0.5, 2);

        long bk = World.blockKey(x, y, z);
        boolean handledCustomDrop = false;
        if(id==Variants.POT && Variants.potted(blkMeta)!=0 && world.gameMode==0 && world.gameRules.doTileDrops)
            entities.spawnDrop(x+0.5,y+0.5,z+0.5,new Item.Stack(Variants.potted(blkMeta),1));
        if (id == Block.CHEST || id == Block.TRAPPED_CHEST || id == Block.DISPENSER || (id == Block.DROPPER || id == Variants.CRAFTER) || id == Block.HOPPER) {
            World.ChestData cd = world.chests.get(bk);
            int lim = (id == Block.HOPPER) ? 5 : ((id == Block.DISPENSER || (id == Block.DROPPER || id == Variants.CRAFTER)) ? 9 : 27);
            if (cd != null) for (int i = 0; i < Math.min(lim, cd.slots.length); i++) if (!Item.empty(cd.slots[i])) entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, cd.slots[i]);
        } else if (Block.isShulkerBox(id)) {
            World.ShulkerData sd = world.getShulker(x, y, z);
            Item.Stack drop = new Item.Stack(id, 1);
            boolean hasAny = false;
            if (sd != null) {
                for (Item.Stack s : sd.items) if (!Item.empty(s)) { hasAny = true; break; }
                if (hasAny) {
                    drop.shulkerItems = new Item.Stack[27];
                    for (int i = 0; i < 27; i++) if (!Item.empty(sd.items[i])) drop.shulkerItems[i] = sd.items[i].copy();
                }
            }
            if (world.gameMode != 1 || hasAny) {
                entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, drop);
            }
            handledCustomDrop = true;
        } else if (id == Block.BARREL) {
            World.ChestData cd = world.barrels.get(bk);
            if (cd != null) for (Item.Stack s : cd.slots) if (!Item.empty(s)) entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, s);
        } else if (id == Block.JUKEBOX) {
            Integer disc = world.jukeboxes.remove(bk);
            Audio.stopRecordIfAt(x, y, z);
            if (disc != null && disc > 0) entities.spawnDrop(x + 0.5, y + 0.65, z + 0.5, new Item.Stack(disc, 1));
        } else if (World.furnaceTypeFor(id) >= 0) {
            World.FurnaceData fd = world.furnaces.get(bk);
            if (fd != null) {
                if (!Item.empty(fd.input)) entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, fd.input);
                if (!Item.empty(fd.fuel)) entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, fd.fuel);
                if (!Item.empty(fd.output)) entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, fd.output);
            }
        } else if (id == Block.BREWING_STAND) {
            World.BrewingStandData bs = world.brewingStands.get(bk);
            if (bs != null) {
                for (Item.Stack s : bs.bottles) if (!Item.empty(s)) entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, s);
                if (!Item.empty(bs.ingredient)) entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, bs.ingredient);
                if (!Item.empty(bs.fuelSlot)) entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, bs.fuelSlot);
            }
        } else if (id == Block.LECTERN) {
            World.LecternData ld = world.lecterns.get(bk);
            if (ld != null && !Item.empty(ld.book)) entities.spawnDrop(x + 0.5, y + 0.8, z + 0.5, ld.book);
        } else if (id == Block.CHISELED_BOOKSHELF) {
            World.ChiseledBookshelfData cbd = world.chiseledBookshelves.get(bk);
            if (cbd != null) {
                for (Item.Stack bs : cbd.books) {
                    if (!Item.empty(bs)) entities.spawnDrop(x + 0.5, y + 0.5, z + 0.5, bs);
                }
            }
        }

        // Apply gameplay changes now. The streaming queue coalesces dirty neighbours and rebuilds off-thread.
        if (Block.isDoor(id)) {
            int dm = blkMeta;
            int otherY = (dm & 8) != 0 ? (y - 1) : (y + 1);
            if (world.getBlock(x, otherY, z) == id) world.setBlock(x, otherY, z, Block.AIR, 0, false);
        } else if (id == Block.TALL_GRASS) {
            int tm = blkMeta;
            int otherY = (tm & 1) != 0 ? (y - 1) : (y + 1);
            if (world.getBlock(x, otherY, z) == Block.TALL_GRASS) world.setBlock(x, otherY, z, Block.AIR, 0, false);
        } else if (Block.isBed(id)) {
            int bm = blkMeta;
            int dir = bm & 3;
            boolean head = (bm & 4) != 0;
            int[] dx = {0, 0, -1, 1}, dz = {-1, 1, 0, 0};
            int sign = head ? -1 : 1;
            int ox = x + dx[dir] * sign, oz = z + dz[dir] * sign;
            if (world.getBlock(ox, y, oz) == id) world.setBlock(ox, y, oz, Block.AIR, 0, false);
        }

        int replaceId = Block.isWaterlogged(id) ? Block.WATER : Block.AIR;
        if (id == Block.TRIPWIRE) {
            Item.Stack heldT = held();
            if (!Item.empty(heldT) && heldT.id == Item.SHEARS) world.redstone.nextTripwireDisarmed = true;
        }
        world.setBlock(x, y, z, replaceId, 0, false);
        Audio.breakBlock3D(id, x + 0.5, y + 0.5, z + 0.5);
        entities.spawnBlockParticles(x, y, z, id, 12);
        if (id >= 0 && id < world.stats.blocksMined.length) world.stats.blocksMined[id]++;
        if (world.gameMode == 0 || world.gameMode == 2) {
            Item.Stack tool = held();
            if (!handledCustomDrop && world.gameRules.doTileDrops && (canHarvest(id, tool) || (Block.harvest[id] < 0 && !Item.empty(tool) && tool.getEnchant("silk_touch") > 0 && supportsSilkTouch(id)))) {
                Item.Stack drop = blockDrop(id, blkMeta, tool);
                if(id==Block.BEE_NEST && !Item.empty(tool) && tool.getEnchant("silk_touch")>0) {
                    int bees=0;
                    for(var m:entities.mobs) if(m.alive() && m.type==MobRegistry.BEE &&
                            Math.hypot(m.x-x-0.5,m.z-z-0.5)<2 && Math.abs(m.y-y)<2) bees++;
                    if(bees>=3) world.grantAdvancement("silk_touch_nest");
                }
                if (drop != null) entities.spawnDrop(x + 0.5, y + 0.4, z + 0.5, drop);
                if (Item.empty(tool) || tool.getEnchant("silk_touch") <= 0) {
                    if (id == Block.COAL_ORE || id == Block.DEEPSLATE_COAL_ORE
                            || id == Block.COPPER_ORE || id == Block.DEEPSLATE_COPPER_ORE
                            || id == Block.NETHER_GOLD_ORE) addXp(1.5f);
                    else if (id == Block.DIAMOND_ORE || id == Block.DEEPSLATE_DIAMOND_ORE
                            || id == Block.EMERALD_ORE || id == Block.DEEPSLATE_EMERALD_ORE) addXp(5f);
                    else if (id == Block.LAPIS_ORE || id == Block.DEEPSLATE_LAPIS_ORE
                            || id == Block.REDSTONE_ORE || id == Block.DEEPSLATE_REDSTONE_ORE
                            || id == Block.NETHER_QUARTZ_ORE) addXp(3f);
                }
            }
            if (Block.hardness[id] > 0f) {
                int cost = (!Item.empty(tool) && Item.isTool(tool.id) && Item.toolType(tool.id) == Item.TT_SWORD) ? 2 : 1;
                damageHeldTool(cost);
            }
        }
    }

    public static boolean supportsSilkTouch(int id) {
        return id == Block.STONE || id == Block.DEEPSLATE || id == Block.GRASS || id == Block.SNOWY_GRASS
                || id == Block.MYCELIUM || id == Block.PODZOL || id == Block.CLAY || id == Block.GLASS
                || id == Block.ICE || id == Block.PACKED_ICE || id == Block.BLUE_ICE
                || id == Block.BOOKSHELF || id == Block.GLOWSTONE || id == Block.MELON || id == Block.GRAVEL
                || id == Block.AMETHYST_CLUSTER || id == Block.CAMPFIRE || id == Block.SOUL_CAMPFIRE
                || id == Block.COAL_ORE || id == Block.IRON_ORE || id == Block.GOLD_ORE || id == Block.DIAMOND_ORE
                || id == Block.REDSTONE_ORE || id == Block.LAPIS_ORE || id == Block.COPPER_ORE || id == Block.EMERALD_ORE
                || (id >= Block.DEEPSLATE_COAL_ORE && id <= Block.DEEPSLATE_EMERALD_ORE)
                || id == Block.NETHER_QUARTZ_ORE || id == Block.NETHER_GOLD_ORE
                || Block.isLeaves(id) || id == Block.SHORT_GRASS || id == Block.FERN || id == Block.BEE_NEST;
    }

    private int fortuneOreMultiplier(int fortune) {
        if (fortune <= 0) return 1;
        int roll = rand.nextInt(fortune + 2);
        return (roll < 2) ? 1 : roll;
    }

    private int fortuneCropBonus(int fortune) {
        int extra = 0;
        for (int i = 0; i < fortune; i++) if (rand.nextInt(7) < 4) extra++;
        return extra;
    }

    public Item.Stack blockDrop(int id, Item.Stack tool) { return blockDrop(id, 0, tool); }

    public Item.Stack blockDrop(int id, int meta, Item.Stack tool) {
        var mineral=ModContent.minerals.get(id);
        if(mineral!=null){
            if(!Item.empty(tool)&&tool.getEnchant("silk_touch")>0)return new Item.Stack(id,1);
            return mineral.draw(rand,Item.empty(tool)?0:tool.getEnchant("fortune"));
        }
        var adaptedLoot=AdaptedLoot.blocks.get(id);
        if(adaptedLoot!=null) return adaptedLoot.draw(rand);
        if (id == Block.CAVE_VINES) return (meta & 1) != 0 ? new Item.Stack(Item.GLOW_BERRIES,1) : null;
        if (Block.isSlab(id) && (meta & 2) != 0) return new Item.Stack(id, 2);
        if (id == Block.TRIAL_SPAWNER || id == Block.VAULT) return null;
        boolean silk = !Item.empty(tool) && tool.getEnchant("silk_touch") > 0;
        if (silk && supportsSilkTouch(id) && Item.exists[id]) {
            return new Item.Stack(id, 1);
        }
        int fortune = !Item.empty(tool) ? tool.getEnchant("fortune") : 0;
        switch (id) {
            case Block.MOB_HEAD: return new Item.Stack(Item.mobHeadItem((meta & 0xFF) / 20), 1);
            case Block.ENDER_CHEST: return silk ? new Item.Stack(Block.ENDER_CHEST, 1) : new Item.Stack(Block.OBSIDIAN, 8);
            case Block.STONE: return new Item.Stack(Block.COBBLESTONE, 1);
            case Block.DEEPSLATE: return new Item.Stack(Block.COBBLED_DEEPSLATE, 1);
            case Block.GRASS: case Block.SNOWY_GRASS: return new Item.Stack(Block.DIRT, 1);
            case Block.COAL_ORE: case Block.DEEPSLATE_COAL_ORE:
                return new Item.Stack(Item.COAL, fortuneOreMultiplier(fortune));
            case Block.COPPER_ORE: case Block.DEEPSLATE_COPPER_ORE:
                return new Item.Stack(Item.RAW_COPPER, (2 + rand.nextInt(4)) * fortuneOreMultiplier(fortune));
            case Block.IRON_ORE: case Block.DEEPSLATE_IRON_ORE:
                return new Item.Stack(Item.RAW_IRON, fortuneOreMultiplier(fortune));
            case Block.GOLD_ORE: case Block.DEEPSLATE_GOLD_ORE:
                return new Item.Stack(Item.RAW_GOLD, fortuneOreMultiplier(fortune));
            case Block.NETHER_GOLD_ORE:
                return new Item.Stack(Item.GOLD_NUGGET, (2 + rand.nextInt(5)) * fortuneOreMultiplier(fortune));
            case Block.DIAMOND_ORE: case Block.DEEPSLATE_DIAMOND_ORE:
                return new Item.Stack(Item.DIAMOND, fortuneOreMultiplier(fortune));
            case Block.EMERALD_ORE: case Block.DEEPSLATE_EMERALD_ORE:
                return new Item.Stack(Item.EMERALD, fortuneOreMultiplier(fortune));
            case Block.LAPIS_ORE: case Block.DEEPSLATE_LAPIS_ORE:
                return new Item.Stack(Item.LAPIS, (4 + rand.nextInt(6)) * fortuneOreMultiplier(fortune));
            case Block.REDSTONE_ORE: case Block.DEEPSLATE_REDSTONE_ORE:
                return new Item.Stack(Item.REDSTONE, 4 + rand.nextInt(2) + (fortune > 0 ? rand.nextInt(fortune + 1) : 0));
            case Block.NETHER_QUARTZ_ORE:
                return new Item.Stack(Item.QUARTZ, fortuneOreMultiplier(fortune));
            case Block.ANCIENT_DEBRIS: return new Item.Stack(Block.ANCIENT_DEBRIS, 1);
            case Block.CLAY: return new Item.Stack(Item.CLAY_BALL, 4);
            case Block.GLOWSTONE: return new Item.Stack(Item.GLOWSTONE_DUST, Math.min(4, 2 + rand.nextInt(3) + (fortune > 0 ? rand.nextInt(fortune + 1) : 0)));
            case Block.BOOKSHELF: return new Item.Stack(Item.BOOK, 3);
            case Block.LIT_FURNACE: return new Item.Stack(Block.FURNACE, 1);
            case Block.LIT_BLAST_FURNACE: return new Item.Stack(Block.BLAST_FURNACE, 1);
            case Block.LIT_SMOKER: return new Item.Stack(Block.SMOKER, 1);
            case Block.REDSTONE_WIRE: return new Item.Stack(Item.REDSTONE, 1);
            case Block.TRIPWIRE: return new Item.Stack(Item.STRING, 1);
            case Block.REDSTONE_TORCH_OFF: return new Item.Stack(Block.REDSTONE_TORCH, 1);
            case Block.REPEATER_ON: return new Item.Stack(Block.REPEATER, 1);
            case Block.COMPARATOR_ON: return new Item.Stack(Block.COMPARATOR, 1);
            case Block.OBSERVER_ON: return new Item.Stack(Block.OBSERVER, 1);
            case Block.PISTON_HEAD: return null;
            case Block.LIT_REDSTONE_LAMP: return new Item.Stack(Block.REDSTONE_LAMP, 1);
            case Block.AMETHYST_CLUSTER: return new Item.Stack(Item.AMETHYST_SHARD, 4 * fortuneOreMultiplier(fortune));
            case Block.MELON: return new Item.Stack(Item.MELON_SLICE, Math.min(9, 4 + (fortune > 0 ? rand.nextInt(fortune + 1) : 0)));
            case Block.SWEET_BERRY_BUSH: return new Item.Stack(Item.SWEET_BERRIES, 2 + (fortune > 0 ? rand.nextInt(fortune + 1) : 0));
            case Block.CAMPFIRE: return new Item.Stack(Item.COAL, 2);
            case Block.SOUL_CAMPFIRE: return new Item.Stack(Block.SOUL_SOIL, 1);
            case Block.SNOW_LAYER: return new Item.Stack(Item.SNOWBALL, 1);
            case Block.POWDER_SNOW: return null;
            case Block.COBWEB: return (!Item.empty(tool) && tool.id == Item.SHEARS) ? new Item.Stack(Block.COBWEB, 1) : new Item.Stack(Item.STRING, 1);
            case Block.SPAWNER: return null;
            case Block.DIRT_PATH: case Block.FARMLAND: return new Item.Stack(Block.DIRT, 1);
            case Block.WHEAT_CROP:
                return (meta >= 7) ? new Item.Stack(Item.WHEAT, 1 + rand.nextInt(2) + fortuneCropBonus(fortune)) : new Item.Stack(Item.WHEAT_SEEDS, 1);
            case Block.CARROT_CROP:
                return (meta >= 7) ? new Item.Stack(Item.CARROT, 2 + rand.nextInt(2) + fortuneCropBonus(fortune)) : new Item.Stack(Item.CARROT, 1);
            case Block.POTATO_CROP:
                return (meta >= 7) ? new Item.Stack(Item.POTATO, 2 + rand.nextInt(2) + fortuneCropBonus(fortune)) : new Item.Stack(Item.POTATO, 1);
            case Block.BEETROOT_CROP:
                return (meta >= 3) ? new Item.Stack(Item.BEETROOT, 1 + rand.nextInt(2) + fortuneCropBonus(fortune)) : new Item.Stack(Item.BEETROOT_SEEDS, 1);
            case Block.NETHER_WART_CROP:
                return (meta >= 3) ? new Item.Stack(Item.NETHER_WART, 2 + rand.nextInt(3) + fortuneCropBonus(fortune)) : new Item.Stack(Item.NETHER_WART, 1);
            case Block.BAMBOO_BLK: return new Item.Stack(Item.BAMBOO, 1);
            case Block.RED_MUSHROOM_BLK: return new Item.Stack(Item.RED_MUSHROOM, 1);
            case Block.BROWN_MUSHROOM_BLK: return new Item.Stack(Item.BROWN_MUSHROOM, 1);
            case Block.HEAVY_CORE_BLK: return new Item.Stack(Item.HEAVY_CORE, 1);
            case Block.TURTLE_EGG_BLK: return silk ? new Item.Stack(Item.TURTLE_EGG, 1) : null;
            case Block.SNIFFER_EGG_BLK: return new Item.Stack(Item.SNIFFER_EGG, 1);
            case Block.GLASS: case Block.ICE: case Block.DEAD_BUSH: case Block.NETHER_PORTAL: case Block.FIRE: case Block.SOUL_FIRE: case Block.CAKE: return null;
            case Block.SHORT_GRASS: case Block.TALL_GRASS: case Block.FERN:
                if (!Item.empty(tool) && tool.id == Item.SHEARS)
                    return id == Block.TALL_GRASS ? new Item.Stack(Block.SHORT_GRASS,2) : new Item.Stack(id,1);
                return rand.nextInt(8) == 0 ? new Item.Stack(Item.WHEAT_SEEDS, 1 + rand.nextInt(1 + 2*fortune)) : null;
            case Block.GRAVEL: {
                float flintChance = fortune >= 3 ? 1.0f : (fortune == 2 ? 0.25f : (fortune == 1 ? 0.14f : 0.10f));
                return new Item.Stack(rand.nextFloat() < flintChance ? Item.FLINT : Block.GRAVEL, 1);
            }
            case Block.OAK_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                if (rand.nextInt(Math.max(4, 14 - fortune * 2)) == 0) return new Item.Stack(Item.APPLE, 1);
                if (rand.nextInt(Math.max(3, 10 - fortune * 2)) == 0) return new Item.Stack(Block.OAK_SAPLING, 1);
                return null;
            case Block.BIRCH_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                return rand.nextInt(Math.max(3, 12 - fortune * 2)) == 0 ? new Item.Stack(Block.BIRCH_SAPLING, 1) : null;
            case Block.SPRUCE_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                return rand.nextInt(Math.max(3, 12 - fortune * 2)) == 0 ? new Item.Stack(Block.SPRUCE_SAPLING, 1) : null;
            case Block.DARK_OAK_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                if (rand.nextInt(Math.max(4, 14 - fortune * 2)) == 0) return new Item.Stack(Item.APPLE, 1);
                return rand.nextInt(Math.max(3, 12 - fortune * 2)) == 0 ? new Item.Stack(Block.DARK_OAK_SAPLING, 1) : null;
            case Block.JUNGLE_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                return rand.nextInt(Math.max(3, 16 - fortune * 2)) == 0 ? new Item.Stack(Block.JUNGLE_SAPLING, 1) : null;
            case Block.CHERRY_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                return rand.nextInt(Math.max(3, 12 - fortune * 2)) == 0 ? new Item.Stack(Block.CHERRY_SAPLING, 1) : null;
            case Block.ACACIA_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                return rand.nextInt(Math.max(3, 12 - fortune * 2)) == 0 ? new Item.Stack(Block.ACACIA_SAPLING, 1) : null;
            case Block.MANGROVE_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                return rand.nextInt(Math.max(3, 12 - fortune * 2)) == 0 ? new Item.Stack(Block.MANGROVE_PROPAGULE, 1) : null;
            case Block.AZALEA_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                return rand.nextInt(Math.max(3, 12 - fortune * 2)) == 0 ? new Item.Stack(Block.AZALEA, 1) : null;
            case Block.FLOWERING_AZALEA_LEAVES:
                if (!Item.empty(tool) && tool.id == Item.SHEARS) return new Item.Stack(id, 1);
                return rand.nextInt(Math.max(3, 12 - fortune * 2)) == 0 ? new Item.Stack(Block.FLOWERING_AZALEA, 1) : null;
            default:
                return Item.exists[id] ? new Item.Stack(id, 1) : null;
        }
    }

    public void damageHeldTool() { damageHeldTool(1); }

    public void damageHeldTool(int amount) {
        Item.Stack tool = held();
        if (Item.empty(tool) || Item.maxDamage[tool.id] <= 0) return;
        int unb = tool.getEnchant("unbreaking");
        for (int i = 0; i < amount; i++) {
            if (unb == 0 || rand.nextFloat() < (1.0f / (unb + 1))) {
                if (++tool.damage >= Item.maxDamage[tool.id]) {
                    inv[selected] = null;
                    onSelectChanged();
                    return;
                }
            }
        }
    }

    static float compostChance(int id) {
        switch (id) {
            case Block.OAK_LEAVES: case Block.BIRCH_LEAVES: case Block.SPRUCE_LEAVES:
            case Block.OAK_SAPLING: case Block.SHORT_GRASS:
            case Item.WHEAT_SEEDS: case Item.PUMPKIN_SEEDS: case Item.MELON_SEEDS:
            case Item.BEETROOT_SEEDS: case Item.TORCHFLOWER_SEEDS: case Item.KELP: case Item.SEAGRASS:
            case Item.MELON_SLICE: case Item.SWEET_BERRIES: case Item.GLOW_BERRIES: case Item.DRIED_KELP:
                return 0.30f;
            case Block.SUGAR_CANE: case Block.CACTUS:
                return 0.50f;
            case Item.APPLE: case Item.CARROT: case Item.POTATO: case Item.BEETROOT: case Item.WHEAT:
            case Block.DANDELION: case Block.POPPY: case Block.PUMPKIN: case Item.NETHER_WART:
                return 0.65f;
            case Item.BREAD: case Item.COOKIE: case Item.BAKED_POTATO: case Block.HAY_BLOCK:
                return 0.85f;
            case Block.CAKE: case Item.PUMPKIN_PIE:
                return 1.00f;
            default:
                return 0f;
        }
    }

    public int rightClick(World world, Entities entities, World.RayHit hit) {
        if (placeCooldown > 0 || world.gameMode == 3) return 0; // No interaction in Spectator mode!

        if(hit!=null && Block.isSign(hit.block) && !Item.empty(held()) && held().id==Item.GLOW_INK_SAC) {
            int meta=world.getMeta(hit.x,hit.y,hit.z);
            if((meta & 8)==0) {
                world.setBlock(hit.x,hit.y,hit.z,hit.block,meta|8,false);
                if(world.gameMode!=1 && --held().count==0) inv[selected]=null;
                world.grantAdvancement("make_a_sign_glow");
                swing(); placeCooldown=5;
            }
            return 0;
        }
        if (hit != null && hit.block == Block.CAVE_VINES && !sneaking && world.gameMode != 2
                && (world.getMeta(hit.x,hit.y,hit.z)&1) != 0) {
            world.setBlock(hit.x,hit.y,hit.z,Block.CAVE_VINES,0,true);
            Item.Stack berry = new Item.Stack(Item.GLOW_BERRIES,1);
            if (!addItem(berry) && entities != null)
                entities.spawnDrop(hit.x+0.5,hit.y+0.5,hit.z+0.5,berry);
            swing(); placeCooldown=5;
            return 0;
        }
        if(hit!=null && hit.block==Variants.POT && !sneaking && world.gameMode!=2){
            int flower=Variants.potted(world.getMeta(hit.x,hit.y,hit.z));
            Item.Stack in=held();
            int plant=Item.empty(in)?0:Variants.flowerIndex(in.id);
            if(flower!=0){
                Item.Stack recovered=new Item.Stack(flower,1);
                if(!addItem(recovered) && entities!=null)entities.spawnDrop(hit.x+0.5,hit.y+0.5,hit.z+0.5,recovered);
                world.setBlock(hit.x,hit.y,hit.z,Variants.POT,0,true);
            }else if(plant!=0){
                world.setBlock(hit.x,hit.y,hit.z,Variants.POT,plant,true);
                if(world.gameMode!=1 && --in.count==0){ inv[selected]=null; onSelectChanged(); }
            }else return 0;
            swing(); placeCooldown=5;return 0;
        }
        if (hit != null && hit.block == Block.DRAGON_EGG) {
            for (int att = 0; att < 1000; att++) {
                int tx = hit.x + rand.nextInt(31) - 15;
                int ty = Math.max(Chunk.MIN_Y + 1, Math.min(Chunk.MAX_Y - 1, hit.y + rand.nextInt(15) - 7));
                int tz = hit.z + rand.nextInt(31) - 15;
                if (world.getBlock(tx, ty, tz) == Block.AIR) {
                    world.setBlock(hit.x, hit.y, hit.z, Block.AIR, 0, true);
                    world.setBlock(tx, ty, tz, Block.DRAGON_EGG, 0, true);
                    Audio.chorusTeleport(tx + 0.5, ty + 0.5, tz + 0.5);
                    if (entities != null) entities.spawnSparkles(tx + 0.5, ty + 0.5, tz + 0.5, 0xFFBB44FF, 18);
                    swing(); placeCooldown = 5;
                    return 0;
                }
            }
        }

        if (hit != null && !sneaking) {
            if (hit.block == Block.VAULT && world.unlockVault(hit.x, hit.y, hit.z, this, entities)) {
                swing(); placeCooldown = 5; return 0;
            }
            if (hit.block == Block.CRAFTING_TABLE) { placeCooldown = 5; return Block.CRAFTING_TABLE; }
            if (hit.block == Block.FURNACE || hit.block == Block.LIT_FURNACE) { placeCooldown = 5; return Block.FURNACE; }
            if (hit.block == Block.BLAST_FURNACE || hit.block == Block.LIT_BLAST_FURNACE) { placeCooldown = 5; return Block.BLAST_FURNACE; }
            if (hit.block == Block.SMOKER || hit.block == Block.LIT_SMOKER) { placeCooldown = 5; return Block.SMOKER; }
            if (hit.block == Block.CHEST) { placeCooldown = 5; world.stats.chestsOpened++; Audio.chestOpen3D(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5); return Block.CHEST; }
            if (hit.block == Block.TRAPPED_CHEST) { placeCooldown = 5; world.stats.chestsOpened++; Audio.chestOpen3D(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5); return Block.TRAPPED_CHEST; }
            if (hit.block == Block.DISPENSER || (hit.block == Block.DROPPER || hit.block == Variants.CRAFTER) || hit.block == Block.HOPPER) {
                placeCooldown = 5; return hit.block;
            }
            if (Variants.type(hit.block) == Block.OAK_FENCE_GATE) {
                int fm = world.getMeta(hit.x, hit.y, hit.z) ^ 4;
                world.setBlock(hit.x, hit.y, hit.z, hit.block, fm, true);
                Audio.doorToggle(false, (fm & 4) != 0, hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                swing(); placeCooldown = 5; return 0;
            }
            if (hit.block == Block.RESPAWN_ANCHOR && interactRespawnAnchor(world, entities, hit)) return 0;
            if (hit.block == Block.CAULDRON && interactCauldron(world, hit)) return 0;
            if (hit.block == Block.ENDER_CHEST) { placeCooldown = 5; world.stats.chestsOpened++; Audio.chestOpen3D(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5); return Block.ENDER_CHEST; }
            if (Block.isShulkerBox(hit.block)) { placeCooldown = 5; world.stats.chestsOpened++; return hit.block; }
            if (hit.block == Block.SMITHING_TABLE) { placeCooldown = 5; return Block.SMITHING_TABLE; }
            if (hit.block == Block.BARREL) {
                placeCooldown = 5;
                world.stats.chestsOpened++;
                Audio.barrelOpen(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                world.setBlock(hit.x, hit.y, hit.z, Block.BARREL, world.getMeta(hit.x, hit.y, hit.z) | 4, true);
                return Block.BARREL;
            }
            if (hit.block == Block.BREWING_STAND) { placeCooldown = 5; return Block.BREWING_STAND; }
            if (hit.block == Block.GRINDSTONE) { placeCooldown = 5; return Block.GRINDSTONE; }
            if (hit.block == Block.STONECUTTER) { placeCooldown = 5; return Block.STONECUTTER; }
            if (hit.block == Block.ENCHANTING_TABLE) { placeCooldown = 5; return Block.ENCHANTING_TABLE; }
            if (Block.isAnvil(hit.block)) { placeCooldown = 5; return Block.ANVIL; }
            if (Variants.type(hit.block) == Block.OAK_SIGN) { placeCooldown = 5; return Block.OAK_SIGN; }
            if (hit.block == Block.LECTERN) {
                World.LecternData ld = world.getOrCreateLectern(hit.x, hit.y, hit.z);
                if (Item.empty(ld.book)) {
                    Item.Stack[] src = null;
                    int sIdx = 0;
                    if (!Item.empty(inv[selected]) && Item.isBook(inv[selected].id)) {
                        src = inv; sIdx = selected;
                    } else if (!Item.empty(offhand[0]) && Item.isBook(offhand[0].id)) {
                        src = offhand; sIdx = 0;
                    }
                    if (src != null) {
                        ld.book = src[sIdx].copy();
                        ld.book.count = 1;
                        ld.page = 0;
                        if (world.gameMode != 1 && --src[sIdx].count <= 0) { src[sIdx] = null; onSelectChanged(); }
                        world.setBlock(hit.x, hit.y, hit.z, Block.LECTERN, world.getMeta(hit.x, hit.y, hit.z) | 4, true);
                        Audio.bookPut(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                        swing(); placeCooldown = 5;
                        return 0;
                    }
                } else {
                    placeCooldown = 5;
                    Audio.bookFlip(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                    return Block.LECTERN;
                }
            }
            if (hit.block == Block.CHISELED_BOOKSHELF) {
                World.ChiseledBookshelfData cbd = world.getOrCreateChiseledBookshelf(hit.x, hit.y, hit.z);
                Item.Stack[] src = null;
                int sIdx = 0;
                if (!Item.empty(inv[selected]) && Item.isBook(inv[selected].id)) {
                    src = inv; sIdx = selected;
                } else if (!Item.empty(offhand[0]) && Item.isBook(offhand[0].id)) {
                    src = offhand; sIdx = 0;
                }
                if (src != null) {
                    int freeSlot = -1;
                    for (int i = 0; i < 6; i++) if (Item.empty(cbd.books[i])) { freeSlot = i; break; }
                    if (freeSlot >= 0) {
                        Item.Stack put = src[sIdx].copy();
                        put.count = 1;
                        cbd.books[freeSlot] = put;
                        if (world.gameMode != 1 && --src[sIdx].count <= 0) { src[sIdx] = null; onSelectChanged(); }
                        int m = world.getMeta(hit.x, hit.y, hit.z);
                        world.setBlock(hit.x, hit.y, hit.z, Block.CHISELED_BOOKSHELF, m | 4, true);
                        Audio.chiseledBookshelfInsert(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5, put.id == Item.ENCHANTED_BOOK || put.id == Item.WRITTEN_BOOK);
                        swing(); placeCooldown = 5;
                        return 0;
                    }
                }
                // Empty hand or shelf full -> retrieve last inserted book
                int lastSlot = -1;
                for (int i = 5; i >= 0; i--) if (!Item.empty(cbd.books[i])) { lastSlot = i; break; }
                if (lastSlot >= 0) {
                    Item.Stack taken = cbd.books[lastSlot];
                    cbd.books[lastSlot] = null;
                    if (!addItem(taken.copy()) && entities != null) {
                        entities.spawnDrop(hit.x + 0.5 + hit.nx * 0.6, hit.y + 0.5, hit.z + 0.5 + hit.nz * 0.6, taken.copy());
                    }
                    int m = world.getMeta(hit.x, hit.y, hit.z);
                    int nextMeta = (cbd.countBooks() > 0) ? (m | 4) : (m & ~4);
                    world.setBlock(hit.x, hit.y, hit.z, Block.CHISELED_BOOKSHELF, nextMeta, true);
                    Audio.chiseledBookshelfPickup(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5, taken.id == Item.ENCHANTED_BOOK || taken.id == Item.WRITTEN_BOOK);
                    swing(); placeCooldown = 5;
                    return 0;
                }
            }
            if (hit.block == Block.COMPOSTER) {
                int lvl = world.getMeta(hit.x, hit.y, hit.z) & 15;
                if (lvl >= 8) {
                    world.setBlock(hit.x, hit.y, hit.z, Block.COMPOSTER, 0, true);
                    Audio.composterEmpty(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                    Item.Stack bm = new Item.Stack(Item.BONE_MEAL, 1);
                    if (entities != null) entities.spawnDrop(hit.x + 0.5, hit.y + 0.9, hit.z + 0.5, bm);
                    else addItem(bm);
                    swing(); placeCooldown = 5;
                    return 0;
                } else if (lvl < 7) {
                    Item.Stack[] src = null;
                    int sIdx = 0;
                    if (!Item.empty(inv[selected]) && compostChance(inv[selected].id) > 0) { src = inv; sIdx = selected; }
                    else if (!Item.empty(offhand[0]) && compostChance(offhand[0].id) > 0) src = offhand;
                    if (src != null && world.addCompost(hit.x, hit.y, hit.z, src[sIdx].id)) {
                        if (world.gameMode != 1 && --src[sIdx].count <= 0) { src[sIdx] = null; onSelectChanged(); }
                        if (entities != null) entities.spawnSparkles(hit.x + 0.5, hit.y + 0.85, hit.z + 0.5, 0xFF40DF40, 7);
                        swing(); placeCooldown = 4;
                        return 0;
                    }
                }
            }
            if (Block.isDoor(hit.block) && hit.block!=Block.IRON_DOOR) {
                boolean isOpen = (world.getMeta(hit.x, hit.y, hit.z) & 4) != 0;
                Entities.toggleDoor(world, hit.x, hit.y, hit.z, !isOpen);
                swing(); placeCooldown = 5;
                return 0;
            }
            if (hit.block == Block.IRON_DOOR || hit.block == Block.IRON_TRAPDOOR) {
                swing(); placeCooldown = 5;
                return 0;
            }
            if (hit.block == Block.NOTE_BLOCK) {
                Redstone.triggerNoteBlock(world, hit.x, hit.y, hit.z, entities, true);
                swing(); placeCooldown = 4;
                return 0;
            }
            if (world.redstone.interact(world, hit.x, hit.y, hit.z, hit.block, entities)) {
                swing(); placeCooldown = 5;
                return 0;
            }
            if (hit.block == Block.BELL) {
                world.ringBell(hit.x, hit.y, hit.z, world.getMeta(hit.x, hit.y, hit.z) & 3);
                Audio.bellRing(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                if (entities != null) entities.alertVillageBell(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                swing(); placeCooldown = 8;
                return 0;
            }
            if (hit.block == Block.CAMPFIRE || hit.block == Block.SOUL_CAMPFIRE) {
                int cm = world.getMeta(hit.x, hit.y, hit.z);
                boolean lit = (cm & 4) == 0;
                Item.Stack cur = held();
                if (lit && !Item.empty(cur) && Item.toolType(cur.id) == Item.TT_SHOVEL) {
                    world.setBlock(hit.x, hit.y, hit.z, hit.block, cm | 4, true);
                    Audio.fizz(hit.x + 0.5, hit.y + 0.4, hit.z + 0.5);
                    if (world.gameMode == 0 || world.gameMode == 2) damageHeldTool();
                    swing(); placeCooldown = 5;
                    return 0;
                } else if (!lit && !Item.empty(cur) && (cur.id == Item.FLINT_AND_STEEL || cur.id == Item.FIRE_CHARGE)) {
                    world.setBlock(hit.x, hit.y, hit.z, hit.block, cm & ~4, true);
                    Audio.ignite(hit.x + 0.5, hit.y + 0.4, hit.z + 0.5);
                    if (world.gameMode == 0 || world.gameMode == 2) {
                        if (cur.id == Item.FIRE_CHARGE) {
                            if (--cur.count <= 0) { inv[selected] = null; onSelectChanged(); }
                        } else {
                            damageHeldTool();
                        }
                    }
                    swing(); placeCooldown = 5;
                    return 0;
                }
            }
            if (Block.isCandle(hit.block)) {
                int cm = world.getMeta(hit.x, hit.y, hit.z);
                int cnt = (cm & 3) + 1;
                boolean lit = (cm & 4) != 0;
                Item.Stack cur = held();
                if (!Item.empty(cur) && cur.id == hit.block && cnt < 4) {
                    world.setBlock(hit.x, hit.y, hit.z, hit.block, (cm & ~3) | cnt, true);
                    Audio.place(hit.block);
                    if (world.gameMode != 1 && --cur.count <= 0) { inv[selected] = null; onSelectChanged(); }
                    swing(); placeCooldown = 5;
                    return 0;
                } else if (!lit && !Item.empty(cur) && (cur.id == Item.FLINT_AND_STEEL || cur.id == Item.FIRE_CHARGE)) {
                    world.setBlock(hit.x, hit.y, hit.z, hit.block, cm | 4, true);
                    Audio.ignite(hit.x + 0.5, hit.y + 0.4, hit.z + 0.5);
                    if (world.gameMode != 1) {
                        if (cur.id == Item.FIRE_CHARGE) {
                            if (--cur.count <= 0) { inv[selected] = null; onSelectChanged(); }
                        } else {
                            damageHeldTool();
                        }
                    }
                    swing(); placeCooldown = 5;
                    return 0;
                } else if (lit && Item.empty(cur)) {
                    world.setBlock(hit.x, hit.y, hit.z, hit.block, cm & ~4, true);
                    Audio.fizz(hit.x + 0.5, hit.y + 0.4, hit.z + 0.5);
                    swing(); placeCooldown = 5;
                    return 0;
                }
            }
            if (hit.block == Block.SEA_PICKLE) {
                int sm = world.getMeta(hit.x, hit.y, hit.z);
                int cnt = (sm & 3) + 1;
                Item.Stack cur = held();
                if (!Item.empty(cur) && cur.id == Block.SEA_PICKLE && cnt < 4) {
                    world.setBlock(hit.x, hit.y, hit.z, Block.SEA_PICKLE, (sm & ~3) | cnt, true);
                    Audio.place(Block.SEA_PICKLE);
                    if (world.gameMode != 1 && --cur.count <= 0) { inv[selected] = null; onSelectChanged(); }
                    swing(); placeCooldown = 5;
                    return 0;
                }
            }
            if (hit.block == Block.END_PORTAL_FRAME && (world.getMeta(hit.x, hit.y, hit.z) & 4) == 0) {
                Item.Stack[] src = null;
                int sIdx = 0;
                if (!Item.empty(inv[selected]) && inv[selected].id == Item.ENDER_EYE) { src = inv; sIdx = selected; }
                else if (!Item.empty(offhand[0]) && offhand[0].id == Item.ENDER_EYE) { src = offhand; sIdx = 0; }
                if (src != null) {
                    world.setBlock(hit.x, hit.y, hit.z, Block.END_PORTAL_FRAME, world.getMeta(hit.x, hit.y, hit.z) | 4, true);
                    if (world.gameMode != 1 && --src[sIdx].count <= 0) { src[sIdx] = null; onSelectChanged(); }
                    Audio.playGroup3D("block/end_portal/eyeplace", 0.9f, 0.94f, 1.06f, Audio.CAT_BLOCK, hit.x + 0.5, hit.y + 0.8, hit.z + 0.5, 16f);
                    world.tryActivateEndPortal(hit.x, hit.y, hit.z);
                    swing(); placeCooldown = 6;
                    return 0;
                }
            }
            if (Block.isBed(hit.block)) {
                if (world.dimension != 0) {
                    // Intentional Game Design: beds explode with power 5.0 + fire in Nether & End!
                    world.setBlock(hit.x, hit.y, hit.z, Block.AIR, 0, true);
                    if (entities != null) entities.spawnExplosion(world, hit.x + 0.5, hit.y + 0.5, hit.z + 0.5, 5.0f, this, true);
                    swing(); placeCooldown = 10;
                    return 0;
                }
                world.hasBedSpawn = true;
                world.bedSpawnX = hit.x; world.bedSpawnY = hit.y; world.bedSpawnZ = hit.z;
                world.spawnX = hit.x + 0.5; world.spawnY = hit.y + 1.0; world.spawnZ = hit.z + 0.5;
                sleeplessTicks = 0;
                long tod = world.time % 24000L;
                if ((tod >= 12542L && tod <= 23459L) || world.thundering) {
                    boolean nearbyMonster = false;
                    if (entities != null) {
                        for (Entities.Mob m : entities.mobs) {
                            if (m.hostile && m.health > 0
                                    && Math.abs(m.x - (hit.x + 0.5)) <= 8.0
                                    && Math.abs(m.z - (hit.z + 0.5)) <= 8.0
                                    && Math.abs(m.y - hit.y) <= 5.0) {
                                nearbyMonster = true;
                                break;
                            }
                        }
                    }
                    if (nearbyMonster) {
                        selectedNameText = "Вы не можете уснуть, пока рядом есть монстры!";
                    } else if (world.gameRules.playersSleepingPercentage > 100) {
                        selectedNameText = "Точка возрождения установлена (пропуск ночи отключён правилом).";
                    } else {
                        sleeping = true;
                        world.grantAdvancement("sleep_in_bed");
                        sleepTimer = 0;
                        sleepBedX = hit.x; sleepBedY = hit.y; sleepBedZ = hit.z;
                        x = prevX = hit.x + 0.5;
                        y = prevY = hit.y + 0.6;
                        z = prevZ = hit.z + 0.5;
                        vx = vy = vz = 0;
                        selectedNameText = "Вы ложитесь спать...";
                        selectedNameTimer = 2.0f;
                    }
                } else {
                    selectedNameText = "Точка возрождения установлена.";
                }
                selectedNameTimer = 3.5f;
                swing(); placeCooldown = 10;
                return 0;
            }
            if (hit.block == Block.CAKE && (food < 20 || world.gameMode == 1)) {
                food = Math.min(20f, food + 2f);
                saturation = Math.min(food, saturation + 0.4f);
                Audio.eat();
                int bites = world.getMeta(hit.x, hit.y, hit.z) + 1;
                if (bites >= 7) world.setBlock(hit.x, hit.y, hit.z, Block.AIR, 0, true);
                else world.setBlock(hit.x, hit.y, hit.z, Block.CAKE, bites, true);
                swing();
                placeCooldown = 5;
                return 0;
            }
            if (hit.block == Block.JUKEBOX) {
                long jk = World.blockKey(hit.x, hit.y, hit.z);
                Integer curDisc = world.jukeboxes.remove(jk);
                if (curDisc != null && curDisc > 0) {
                    Audio.stopRecordIfAt(hit.x, hit.y, hit.z);
                    if (entities != null) entities.spawnDrop(hit.x + 0.5, hit.y + 1.12, hit.z + 0.5, new Item.Stack(curDisc, 1));
                    Audio.pop();
                    swing();
                    placeCooldown = 6;
                    return 0;
                }
                Item.Stack[] srcArr = null;
                int srcIdx = 0;
                if (!Item.empty(inv[selected]) && Item.isDisc(inv[selected].id)) { srcArr = inv; srcIdx = selected; }
                else if (!Item.empty(offhand[0]) && Item.isDisc(offhand[0].id)) { srcArr = offhand; srcIdx = 0; }
                if (srcArr != null) {
                    int discId = srcArr[srcIdx].id;
                    world.jukeboxes.put(jk, discId);
                    if (world.getBiome(hit.x,hit.z)==WorldGen.BIOME_MEADOW) world.grantAdvancement("play_jukebox_in_meadows");
                    Audio.playRecord(Item.discFile(discId), hit.x, hit.y, hit.z);
                    selectedNameText = "♪ " + Item.discTitle(discId);
                    selectedNameTimer = 4.5f;
                    if (world.gameMode != 1 && --srcArr[srcIdx].count <= 0) { srcArr[srcIdx] = null; onSelectChanged(); }
                    Audio.click();
                    swing();
                    placeCooldown = 6;
                    return 0;
                }
            }
        }
        if (tryUseHandStack(world, entities, hit, inv, selected)) return 0;
        tryUseHandStack(world, entities, hit, offhand, 0);
        return 0;
    }

    private boolean hasCrossbowAmmo(World world) {
        if (world.gameMode == 1) return true;
        if (!Item.empty(offhand[0]) && (offhand[0].id == Item.FIREWORK_ROCKET
                || offhand[0].id == Item.ARROW || offhand[0].id == Item.SPECTRAL_ARROW)) return true;
        return hasAnyArrow(world);
    }

    private int peekArrowType() {
        if (!Item.empty(offhand[0]) && (offhand[0].id == Item.ARROW || offhand[0].id == Item.SPECTRAL_ARROW)) {
            return offhand[0].id;
        }
        for (int i = 0; i < 36; i++) {
            if (!Item.empty(inv[i]) && (inv[i].id == Item.ARROW || inv[i].id == Item.SPECTRAL_ARROW)) return inv[i].id;
        }
        return Item.ARROW;
    }

    private int consumeCrossbowAmmo(World world) {
        if (!Item.empty(offhand[0]) && (offhand[0].id == Item.FIREWORK_ROCKET
                || offhand[0].id == Item.SPECTRAL_ARROW || offhand[0].id == Item.ARROW)) {
            int pid = offhand[0].id;
            if (pid == Item.FIREWORK_ROCKET && offhand[0].damage != 0) pid = 0x4000 | (offhand[0].damage & 8191);
            if (world.gameMode != 1 && --offhand[0].count <= 0) offhand[0] = null;
            return pid;
        }
        if (world.gameMode == 1) {
            for (int i = 0; i < 36; i++) {
                if (!Item.empty(inv[i]) && (inv[i].id == Item.ARROW || inv[i].id == Item.SPECTRAL_ARROW)) return inv[i].id;
            }
            return Item.ARROW;
        }
        return consumeArrowType(world);
    }

    public int dynamicItemIcon(Item.Stack st, boolean isActiveMainHand, boolean isActiveOffhand) {
        if (st == null || st.id <= 0) return 0;
        if (st.id == Item.BOW) {
            if (usingBow && ((isActiveMainHand && !bowUseOffhand) || (isActiveOffhand && bowUseOffhand))) {
                float pull = bowUseTicks / 20.0f;
                return pull < 0.65f ? Item.bowPullIcon[0]
                        : (pull < 0.90f ? Item.bowPullIcon[1] : Item.bowPullIcon[2]);
            }
            return Item.icon[Item.BOW];
        }
        if (st.id == Item.CROSSBOW) {
            if (st.crossbowCharged) {
                return st.loadedRocket() ? Item.crossbowFireworkIcon : Item.crossbowArrowIcon;
            }
            if (usingCrossbow && ((isActiveMainHand && !bowUseOffhand) || (isActiveOffhand && bowUseOffhand))) {
                int dur = Math.max(5, 25 - 5 * st.getEnchant("quick_charge"));
                float prog = bowUseTicks / (float) dur;
                return prog < 0.58f ? Item.crossbowPullIcon[0]
                        : (prog < 1.0f ? Item.crossbowPullIcon[1] : Item.crossbowPullIcon[2]);
            }
            return Item.icon[Item.CROSSBOW];
        }
        if (st.id == Item.FISHING_ROD) {
            if (fishingCast && ((isActiveMainHand && !fishingCastOffhand) || (isActiveOffhand && fishingCastOffhand))) {
                return Item.fishingRodCastIcon > 0 ? Item.fishingRodCastIcon : Item.icon[Item.FISHING_ROD];
            }
            return Item.icon[Item.FISHING_ROD];
        }
        return Item.icon[st.id];
    }

    public void tickBowUse(World world, Entities entities, boolean rmbDown) {
        if (!alive() || world == null || world.gameMode == 3) {
            usingBow = usingCrossbow = false; bowUseTicks = 0; cbMidSfx = cbEndSfx = false; bowStartSlot = -1;
            return;
        }
        Item.Stack activeSt = null;
        boolean activeOff = false;
        if (usingBow || usingCrossbow) {
            if (!bowUseOffhand && selected != bowStartSlot) {
                usingBow = usingCrossbow = false; bowUseTicks = 0; cbMidSfx = cbEndSfx = false; bowStartSlot = -1;
                return;
            }
            activeOff = bowUseOffhand;
            activeSt = activeOff ? offhand[0] : inv[selected];
            int wantId = usingBow ? Item.BOW : Item.CROSSBOW;
            if (Item.empty(activeSt) || activeSt.id != wantId || (usingCrossbow && activeSt.crossbowCharged)) {
                usingBow = usingCrossbow = false; bowUseTicks = 0; cbMidSfx = cbEndSfx = false; bowStartSlot = -1;
                return;
            }
        } else {
            if (!Item.empty(inv[selected]) && (inv[selected].id == Item.BOW || inv[selected].id == Item.CROSSBOW)) {
                activeSt = inv[selected]; activeOff = false;
            } else if (!Item.empty(offhand[0]) && (offhand[0].id == Item.BOW || offhand[0].id == Item.CROSSBOW)) {
                activeSt = offhand[0]; activeOff = true;
            }
            if (rmbDown && activeSt != null && placeCooldown <= 0 && eatTimer <= 0f) {
                if (activeSt.id == Item.BOW && hasAnyArrow(world)) {
                    usingBow = true; bowUseOffhand = activeOff; bowStartSlot = selected;
                    bowUseTicks = 0; sprinting = false;
                } else if (activeSt.id == Item.CROSSBOW && !activeSt.crossbowCharged && hasCrossbowAmmo(world)) {
                    usingCrossbow = true; bowUseOffhand = activeOff; bowStartSlot = selected;
                    bowUseTicks = 0; cbMidSfx = cbEndSfx = false; sprinting = false;
                }
            }
            return;
        }

        if (rmbDown) {
            bowUseTicks++;
            sprinting = false;
            if (usingCrossbow) {
                int dur = Math.max(5, 25 - 5 * activeSt.getEnchant("quick_charge"));
                float prog = bowUseTicks / (float) dur;
                if (bowUseTicks == 1) Audio.crossbowLoadStart(x, eyeY(), z);
                if (!cbMidSfx && prog >= 0.50f) { cbMidSfx = true; Audio.crossbowLoadMiddle(x, eyeY(), z); }
                if (!cbEndSfx && prog >= 1.00f) { cbEndSfx = true; Audio.crossbowLoadEnd(x, eyeY(), z); }
            }
        } else {
            if (usingBow && bowUseTicks >= 3 && entities != null) {
                float f = bowUseTicks / 20.0f;
                f = (f * f + f * 2.0f) / 3.0f;
                if (f > 1.0f) f = 1.0f;
                boolean inf = activeSt.getEnchant("infinity") > 0;
                int arrowId = (world.gameMode == 1 || inf) ? (hasAnyArrow(world) ? peekArrowType() : 0) : consumeArrowType(world);
                if (arrowId > 0) {
                    Vector3f d = lookDir();
                    double spd = f * 3.0;
                    int power = activeSt.getEnchant("power");
                    int punch = activeSt.getEnchant("punch");
                    boolean flame = activeSt.getEnchant("flame") > 0;
                    boolean crit = (f >= 0.999f);
                    float dmg = (float) Math.max(1.0, 2.0 * spd) + (crit ? (1 + rand.nextInt(3)) : 0) + (power > 0 ? (1.25f * power + 0.75f) : 0f);
                    double sx = (rand.nextDouble() - 0.5) * 0.018;
                    double sy = (rand.nextDouble() - 0.5) * 0.018;
                    double sz = (rand.nextDouble() - 0.5) * 0.018;
                    int arrEff = (arrowId == Item.SPECTRAL_ARROW) ? 3 : 0;
                    Entities.Arrow ar = entities.shootArrowRet(x + d.x * 0.4, eyeY() - 0.1, z + d.z * 0.4, d.x + sx, d.y + 0.02 + sy, d.z + sz, spd, dmg, true, arrEff, false);
                    if (ar != null) {
                        ar.crit = crit;
                        ar.punchLvl = punch;
                        ar.flame = flame;
                    }
                    Audio.bowShoot(x, eyeY(), z, f);
                    if (world.gameMode != 1 && Item.maxDamage[activeSt.id] > 0) {
                        int unb = activeSt.getEnchant("unbreaking");
                        if (unb == 0 || rand.nextFloat() < 1f / (unb + 1)) {
                            if (++activeSt.damage >= Item.maxDamage[activeSt.id]) {
                                if (activeOff) offhand[0] = null; else inv[selected] = null;
                                onSelectChanged();
                            }
                        }
                    }
                }
            } else if (usingCrossbow) {
                int dur = Math.max(5, 25 - 5 * activeSt.getEnchant("quick_charge"));
                if (bowUseTicks >= dur && !activeSt.crossbowCharged) {
                    int proj = consumeCrossbowAmmo(world);
                    if (proj > 0) {
                        activeSt.crossbowCharged = true;
                        activeSt.crossbowProjId = proj;
                        onSelectChanged();
                    }
                }
            }
            usingBow = usingCrossbow = false; bowUseTicks = 0; cbMidSfx = cbEndSfx = false; bowStartSlot = -1;
        }
    }

    public void tickTridentUse(World world, Entities entities, boolean rmbDown) {
        if (!alive() || world == null || world.gameMode == 3) {
            usingTrident = false; tridentUseTicks = 0; tridentStartSlot = -1;
            return;
        }
        Item.Stack activeSt = null;
        boolean activeOff = false;
        if (usingTrident) {
            if (!tridentUseOffhand && selected != tridentStartSlot) {
                usingTrident = false; tridentUseTicks = 0; tridentStartSlot = -1;
                return;
            }
            activeOff = tridentUseOffhand;
            activeSt = activeOff ? offhand[0] : inv[selected];
            if (Item.empty(activeSt) || activeSt.id != Item.TRIDENT) {
                usingTrident = false; tridentUseTicks = 0; tridentStartSlot = -1;
                return;
            }
        } else {
            if (!Item.empty(inv[selected]) && inv[selected].id == Item.TRIDENT) {
                activeSt = inv[selected]; activeOff = false;
            } else if (!Item.empty(offhand[0]) && offhand[0].id == Item.TRIDENT) {
                activeSt = offhand[0]; activeOff = true;
            }
            if (rmbDown && activeSt != null && !usingBow && !usingCrossbow && placeCooldown <= 0 && eatTimer <= 0f) {
                usingTrident = true; tridentUseOffhand = activeOff; tridentStartSlot = selected;
                tridentUseTicks = 0; sprinting = false;
            }
            return;
        }

        if (rmbDown) {
            tridentUseTicks++;
            sprinting = false;
        } else {
            if (tridentUseTicks >= 10 && entities != null) {
                Vector3f d = lookDir();
                int riptide = activeSt.getEnchant("riptide");
                if (riptide > 0) {
                    boolean wet = inWater || world.isOpenToRain((int) Math.floor(x), (int) Math.floor(eyeY()), (int) Math.floor(z));
                    if (wet) {
                        double launch = 0.85 + 0.35 * riptide;
                        vx = d.x * launch;
                        vy = Math.max(vy + 0.15, d.y * launch + 0.25);
                        vz = d.z * launch;
                        falling = false; fallDistance = 0.0;
                        Audio.tridentRiptide(riptide, x, y + 1.0, z);
                        entities.spawnSparkles(x, y + 1.0, z, 0xFF55DDFF, 16);
                        placeCooldown = 14;
                        if (world.gameMode != 1) {
                            int unb = activeSt.getEnchant("unbreaking");
                            if (unb == 0 || rand.nextFloat() < 1f / (unb + 1)) {
                                if (++activeSt.damage >= Item.maxDamage[activeSt.id]) {
                                    if (activeOff) offhand[0] = null; else inv[selected] = null;
                                }
                            }
                            onSelectChanged();
                        }
                    }
                } else {
                    Entities.Projectile pr = entities.shootProjectileRet(MobRegistry.PROJ_TRIDENT,
                            x + d.x * 0.45, eyeY() - 0.1, z + d.z * 0.45,
                            d.x, d.y + 0.025, d.z, 2.35, 8.0f, true, null);
                    if (pr != null) {
                        Item.Stack trCopy = activeSt.copy();
                        int unb = trCopy.getEnchant("unbreaking");
                        if (world.gameMode != 1 && (unb == 0 || rand.nextFloat() < 1f / (unb + 1))) trCopy.damage++;
                        pr.loyaltyLvl = trCopy.getEnchant("loyalty");
                        if (trCopy.damage < Item.maxDamage[trCopy.id]) pr.tridentStack = trCopy;
                    }
                    Audio.tridentThrow(x, eyeY(), z);
                    if (!sneaking) entities.emitVibration(x, y, z, 2);
                    placeCooldown = 10;
                    if (world.gameMode != 1) {
                        if (activeOff) offhand[0] = null; else inv[selected] = null;
                        onSelectChanged();
                    }
                }
            }
            usingTrident = false; tridentUseTicks = 0; tridentStartSlot = -1;
        }
    }

    /** Continuous RMB hold-to-place (every 4 ticks = 0.2s like vanilla Minecraft; never opens UI blocks or interrupts eating!). */
    public void holdRightClick(World world, Entities entities, World.RayHit hit) {
        if (usingBow || usingCrossbow || usingTrident) return;
        if (placeCooldown > 0 || world.gameMode == 3 || eatTimer > 0f || edibleStack(world) != null) return;
        if (hit != null && !sneaking) {
            if (hit.block == Block.CRAFTING_TABLE || World.furnaceTypeFor(hit.block) >= 0
                    || hit.block == Block.CHEST || hit.block == Block.BARREL || hit.block == Block.JUKEBOX
                    || hit.block == Block.BREWING_STAND || hit.block == Block.GRINDSTONE
                    || hit.block == Block.STONECUTTER || hit.block == Block.LECTERN || hit.block == Block.CHISELED_BOOKSHELF
                    || hit.block == Block.ENCHANTING_TABLE || Block.isAnvil(hit.block)
                    || Variants.type(hit.block) == Block.OAK_SIGN || hit.block == Block.BELL || hit.block == Block.COMPOSTER
                    || hit.block == Block.LEVER || Block.isButton(hit.block) || Block.isRepeater(hit.block) || Block.isComparator(hit.block)
                    || Block.isDoor(hit.block) || Block.isTrapdoor(hit.block)) return;
            if (hit.block == Block.CAKE && (food < 20 || world.gameMode == 1)) {
                rightClick(world, entities, hit);
                return;
            }
        }
        if (tryUseHandStack(world, entities, hit, inv, selected)) return;
        tryUseHandStack(world, entities, hit, offhand, 0);
    }

    private boolean hasAnyArrow(World world) {
        if (world.gameMode == 1) {
            if (!Item.empty(offhand[0]) && (offhand[0].id == Item.SPECTRAL_ARROW || offhand[0].id == Item.ARROW)) return true;
            return true;
        }
        if (!Item.empty(offhand[0]) && (offhand[0].id == Item.ARROW || offhand[0].id == Item.SPECTRAL_ARROW)) return true;
        for (int i = 0; i < 36; i++) if (!Item.empty(inv[i]) && (inv[i].id == Item.ARROW || inv[i].id == Item.SPECTRAL_ARROW)) return true;
        return false;
    }

    private int consumeArrowType(World world) {
        if (!Item.empty(offhand[0]) && (offhand[0].id == Item.ARROW || offhand[0].id == Item.SPECTRAL_ARROW)) {
            int aid = offhand[0].id;
            if (world.gameMode != 1 && --offhand[0].count <= 0) offhand[0] = null;
            return aid;
        }
        for (int i = 0; i < 36; i++) {
            if (!Item.empty(inv[i]) && (inv[i].id == Item.ARROW || inv[i].id == Item.SPECTRAL_ARROW)) {
                int aid = inv[i].id;
                if (world.gameMode != 1 && --inv[i].count <= 0) inv[i] = null;
                return aid;
            }
        }
        return world.gameMode == 1 ? Item.ARROW : 0;
    }

    private void damageSlotTool(Item.Stack[] arr, int slotIdx, Item.Stack st, World world) {
        if (world.gameMode == 1 || st == null || Item.maxDamage[st.id] <= 0) return;
        int unb = st.getEnchant("unbreaking");
        if (unb == 0 || rand.nextFloat() < 1f / (unb + 1)) {
            if (++st.damage >= Item.maxDamage[st.id]) {
                arr[slotIdx] = null;
                onSelectChanged();
            }
        }
    }

    private static void changeCopper(World w, World.RayHit h, int next){
        int meta=w.getMeta(h.x,h.y,h.z);
        int other=h.y+((meta&8)==0?1:-1);
        boolean paired=Block.isDoor(h.block) && w.getBlock(h.x,other,h.z)==h.block;
        int otherMeta=paired?w.getMeta(h.x,other,h.z):0;
        w.setBlock(h.x,h.y,h.z,next,meta,true);
        if(paired)w.setBlock(h.x,other,h.z,next,otherMeta,true);
    }

    private boolean tryUseHandStack(World world, Entities entities, World.RayHit hit, Item.Stack[] arr, int slotIdx) {
        Item.Stack st = arr[slotIdx];
        if (Item.empty(st)) return false;

        if(hit!=null && st.id==Item.GLASS_BOTTLE && (hit.block==Block.BEE_NEST || hit.block==Block.BEEHIVE)
                && entities!=null && (world.getMeta(hit.x,hit.y,hit.z)&8)!=0) {
            world.setBlock(hit.x,hit.y,hit.z,hit.block,world.getMeta(hit.x,hit.y,hit.z)&7,false);
            if(world.gameMode!=1) {
                Item.Stack bottle=new Item.Stack(Item.HONEY_BOTTLE,1);
                if(--st.count==0) arr[slotIdx]=bottle;
                else if(!addItem(bottle)) entities.spawnDrop(x,y+0.5,z,bottle);
            }
            for(int i=1;i<=5;i++) {
                int b=world.getBlock(hit.x,hit.y-i,hit.z);
                if((b==Block.CAMPFIRE || b==Block.SOUL_CAMPFIRE) && (world.getMeta(hit.x,hit.y-i,hit.z)&4)==0)
                    world.grantAdvancement("safely_harvest_honey");
                if(Block.solid[b]) break;
            }
            swing(); placeCooldown=5; return true;
        }
        if(hit!=null && hit.ny==1 && world.gameMode!=2 && world.getBlock(hit.x,hit.y+1,hit.z)==Block.AIR &&
                ((hit.block==Block.FARMLAND && (st.id==Item.TORCHFLOWER_SEEDS || st.id==Item.PITCHER_POD))
                || (hit.block==Block.SOUL_SAND && st.id==Item.NETHER_WART))) {
            int plant=st.id==Item.TORCHFLOWER_SEEDS ? Block.TORCHFLOWER : st.id==Item.PITCHER_POD ? Variants.PITCHER : Block.NETHER_WART_CROP;
            world.setBlock(hit.x,hit.y+1,hit.z,plant,0,false);
            if(st.id!=Item.NETHER_WART) world.grantAdvancement("plant_any_sniffer_seed");
            world.grantAdvancement("plant_seed");
            if(world.gameMode!=1 && --st.count==0) arr[slotIdx]=null;
            swing(); placeCooldown=5; return true;
        }

        // Spawn Egg usage: right-click any block to summon any of the 78 mobs!
        if (Item.isSpawnEgg(st.id) && hit != null && entities != null) {
            int mobType = Item.spawnEggMob(st.id);
            double sx = hit.x + hit.nx + 0.5, sy = hit.y + hit.ny + 0.05, sz = hit.z + hit.nz + 0.5;
            entities.spawnMob(mobType, world, sx, sy, sz);
            Audio.pop();
            swing(); placeCooldown = 6;
            if ((world.gameMode == 0 || world.gameMode == 2) && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            return true;
        }

        // Aquatic mob buckets (Cod, Salmon, Tropical Fish, Pufferfish, Axolotl, Tadpole)
        if (st.id >= Item.COD_BUCKET && st.id <= Item.TADPOLE_BUCKET && hit != null && entities != null && world.gameMode != 2 && world.gameMode != 3) {
            int px = Block.replaceable[hit.block] ? hit.x : hit.x + hit.nx;
            int py = Block.replaceable[hit.block] ? hit.y : hit.y + hit.ny;
            int pz = Block.replaceable[hit.block] ? hit.z : hit.z + hit.nz;
            int mobId = st.id == Item.COD_BUCKET ? MobRegistry.COD
                    : st.id == Item.SALMON_BUCKET ? MobRegistry.SALMON
                    : st.id == Item.TROPICAL_FISH_BUCKET ? MobRegistry.TROPICAL_FISH
                    : st.id == Item.PUFFERFISH_BUCKET ? MobRegistry.PUFFERFISH
                    : st.id == Item.AXOLOTL_BUCKET ? MobRegistry.AXOLOTL
                    : MobRegistry.TADPOLE;
            if (Block.replaceable[world.getBlock(px, py, pz)]) world.setBlock(px, py, pz, Block.WATER, 0, true);
            entities.spawnMob(mobId, world, px + 0.5, py + 0.1, pz + 0.5);
            if (world.gameMode != 1) arr[slotIdx] = new Item.Stack(Item.BUCKET, 1);
            Audio.bucketEmptyWater(px + 0.5, py + 0.5, pz + 0.5);
            swing(); placeCooldown = 6; onSelectChanged();
            return true;
        }

        // Trident uses charge-on-RMB via tickTridentUse without arm swing
        if (st.id == Item.TRIDENT) return true;

        // Throwables & projectiles (Snowball, Egg, Ender Pearl, Wind Charge, Goat Horn)
        if ((st.id == Item.SNOWBALL || st.id == Item.EGG || st.id == Item.ENDER_PEARL || st.id == Item.WIND_CHARGE) && entities != null) {
            if (st.id == Item.WIND_CHARGE && windChargeCooldown > 0) return false;
            if (st.id == Item.ENDER_PEARL && enderPearlCooldown > 0) return false;
            Vector3f d = lookDir();
            int kind = st.id == Item.SNOWBALL ? MobRegistry.PROJ_SNOWBALL
                    : st.id == Item.EGG ? MobRegistry.PROJ_EGG
                    : st.id == Item.ENDER_PEARL ? MobRegistry.PROJ_ENDER_PEARL
                    : MobRegistry.PROJ_WIND_CHARGE;
            double spd = (st.id == Item.ENDER_PEARL ? 1.50 : (st.id == Item.WIND_CHARGE ? 1.30 : 1.15));
            entities.shootProjectileRet(kind, x + d.x * 0.45, eyeY() - 0.1, z + d.z * 0.45, d.x, d.y + 0.04, d.z, spd, 0.0f, true, null);
            Audio.bowShoot(x, y + 1.4, z);
            if (!sneaking) entities.emitVibration(x, y, z, 2);
            if (st.id == Item.WIND_CHARGE) windChargeCooldown = 10;
            else if (st.id == Item.ENDER_PEARL) enderPearlCooldown = 20;
            swing(); placeCooldown = (st.id == Item.WIND_CHARGE) ? 10 : 8;
            if (world.gameMode != 1) {
                if (--st.count <= 0) arr[slotIdx] = null;
                onSelectChanged();
            }
            return true;
        }

        if (st.id == Item.GOAT_HORN) {
            Audio.goatHorn(selected, x, y + 1.4, z);
            if (entities != null) entities.emitVibration(x, y, z, 3);
            swing(); placeCooldown = 60;
            return true;
        }

        // Hoe tilling: Grass / Dirt / Dirt Path -> Farmland, Coarse Dirt -> Dirt
        if (Item.toolType(st.id) == Item.TT_HOE && hit != null && world.gameMode != 2 && world.gameMode != 3) {
            int hb = hit.block;
            int outBlk = 0;
            if ((hb == Block.GRASS || hb == Block.DIRT || hb == Block.DIRT_PATH)
                    && !Block.solid[world.getBlock(hit.x, hit.y + 1, hit.z)]) {
                outBlk = Block.FARMLAND;
            } else if (hb == Block.COARSE_DIRT) {
                outBlk = Block.DIRT;
            }
            if (outBlk > 0) {
                world.setBlock(hit.x, hit.y, hit.z, outBlk, 0, true);
                Audio.hoeTill(hit.x + 0.5, hit.y + 0.9, hit.z + 0.5);
                damageSlotTool(arr, slotIdx, st, world);
                swing(); placeCooldown = 5;
                return true;
            }
        }

        if (st.id == Item.GLOW_BERRIES && hit != null && hit.ny == -1 && hit.y > Chunk.MIN_Y
                && world.gameMode != 2 && world.gameMode != 3 && Block.vineSupport(hit.block)
                && world.getBlock(hit.x,hit.y-1,hit.z) == Block.AIR) {
            world.setBlock(hit.x,hit.y-1,hit.z,Block.CAVE_VINES,0,true);
            if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            swing(); placeCooldown=4;
            return true;
        }

        // Seed planting onto Farmland
        if ((st.id == Item.WHEAT_SEEDS || st.id == Item.PUMPKIN_SEEDS || st.id == Item.MELON_SEEDS
                || st.id == Item.BEETROOT_SEEDS || st.id == Item.CARROT || st.id == Item.POTATO)
                && hit != null && hit.block == Block.FARMLAND && hit.ny == 1
                && world.getBlock(hit.x, hit.y + 1, hit.z) == Block.AIR && world.gameMode != 2 && world.gameMode != 3) {
            int cropId = (st.id == Item.CARROT) ? Block.CARROT_CROP
                    : (st.id == Item.BEETROOT_SEEDS ? Block.BEETROOT_CROP
                    : (st.id == Item.POTATO ? Block.POTATO_CROP : Block.WHEAT_CROP));
            world.setBlock(hit.x, hit.y + 1, hit.z, cropId, 0, true);
            if (st.id!=Item.CARROT && st.id!=Item.POTATO) world.grantAdvancement("plant_seed");
            Audio.place3D(cropId, hit.x + 0.5, hit.y + 1.1, hit.z + 0.5);
            if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            swing(); placeCooldown = 4;
            return true;
        }

        // Firework Rocket (Elytra continuous rocket boost OR animated rising sky rocket with burst!)
        if (st.id == Item.FIREWORK_ROCKET) {
            if (entities == null || (!gliding && hit == null)) return false;
            if (gliding) {
                int ticks = entities.spawnFirework(x,y+.35,z,0,0,0,false,true,st.damage);
                fireworkBoostTicks = Math.max(fireworkBoostTicks,ticks);
            } else {
                entities.spawnFirework(hit.x+.5+hit.nx*.65,hit.y+.5+hit.ny*.65,hit.z+.5+hit.nz*.65,
                        0,.05,0,false,false,st.damage);
            }
            if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            swing(); placeCooldown = 8;
            return true;
        }

        // Clock time readout
        if (st.id == Item.CLOCK) {
            long tod = world.time % 24000L;
            long day = world.time / 24000L;
            int hr = (int) (((tod + 6000L) % 24000L) / 1000L);
            int min = (int) (((tod % 1000L) * 60L) / 1000L);
            selectedNameText = String.format("День %d • %02d:%02d", day, hr, min);
            selectedNameTimer = 3.0f;
            placeCooldown = 8;
            return true;
        }

        // Compass spawn direction & distance readout
        if (st.id == Item.COMPASS) {
            if(hit!=null && hit.block==Block.LODESTONE) {
                st.customName="Магнетит ["+world.dimension+" "+hit.x+" "+hit.y+" "+hit.z+"]";
                world.grantAdvancement("use_lodestone");
            }
            double targetX=world.spawnX,targetZ=world.spawnZ;
            boolean linked=false;
            if(st.customName!=null && st.customName.startsWith("Магнетит [") && st.customName.endsWith("]")) {
                String[] coords=st.customName.substring(st.customName.indexOf('[')+1,st.customName.length()-1).split(" ");
                if(coords.length==4) try {
                    if(Integer.parseInt(coords[0])==world.dimension) {
                        targetX=Integer.parseInt(coords[1]); targetZ=Integer.parseInt(coords[3]); linked=true;
                    }
                } catch(NumberFormatException ignored) {}
            }
            double dx = targetX - x, dz = targetZ - z;
            int dist = (int) Math.round(Math.hypot(dx, dz));
            String dirTxt = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "В" : "З") : (dz > 0 ? "Ю" : "С");
            selectedNameText = String.format("Компас -> %s (%d, %d) • %d бл. (%s)", linked?"Магнетит":"Спавн",
                    (int) Math.floor(targetX), (int) Math.floor(targetZ), dist, dirTxt);
            selectedNameTimer = 3.5f;
            placeCooldown = 8;
            return true;
        }

        // Brush archaeology / block brushing
        if (st.id == Item.BRUSH && hit != null && entities != null && world.gameMode != 3) {
            Audio.dig(hit.block);
            entities.spawnStyledParticles(ParticleArt.P_SMOKE, hit.x + 0.5 + hit.nx * 0.55, hit.y + 0.5 + hit.ny * 0.55,
                    hit.z + 0.5 + hit.nz * 0.55, 0xFFD8C89E, 8, 0.10f, false);
            if (hit.block == Block.SUSPICIOUS_SAND) {
                world.setBlock(hit.x, hit.y, hit.z, Block.SAND, 0, true);
                int[] loot = {Item.EMERALD, Item.DIAMOND, Item.GOLD_NUGGET, Item.IRON_NUGGET, Item.BRICK, Item.ANGLER_SHERD+rand.nextInt(8)};
                entities.spawnDrop(hit.x + 0.5, hit.y + 1.05, hit.z + 0.5, new Item.Stack(loot[rand.nextInt(loot.length)], 1));
                Audio.pop();
            } else if ((hit.block == Block.SAND || hit.block == Block.GRAVEL) && rand.nextFloat() < 0.12f) {
                int[] find = {Item.FLINT, Item.IRON_NUGGET, Item.GOLD_NUGGET, Item.EMERALD};
                entities.spawnDrop(hit.x + 0.5, hit.y + 1.05, hit.z + 0.5, new Item.Stack(find[rand.nextInt(find.length)], 1));
            }
            if (world.gameMode != 1 && Item.maxDamage[st.id] > 0 && ++st.damage >= Item.maxDamage[st.id]) {
                arr[slotIdx] = null; onSelectChanged();
            }
            swing(); placeCooldown = 8;
            return true;
        }

        // Honeycomb block waxing effect
        if (st.id == Item.HONEYCOMB && hit != null && entities != null && world.gameMode != 3 && world.gameMode!=2) {
            int waxed=Variants.treatCopper(hit.block,true);
            if(waxed==hit.block)return false;
            changeCopper(world,hit,waxed);
            world.grantAdvancement("wax_on");
            Audio.honeySlide(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
            entities.spawnStyledParticles(ParticleArt.P_SPARKLE, hit.x + 0.5 + hit.nx * 0.52, hit.y + 0.5 + hit.ny * 0.52,
                    hit.z + 0.5 + hit.nz * 0.52, 0xFFFFB830, 12, 0.12f, false);
            selectedNameText = "Покрыто воском";
            selectedNameTimer = 2.0f;
            if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            swing(); placeCooldown = 6;
            return true;
        }

        // Books: open interactive Book & Quill editor or Written Book reader!
        if (st.id == Item.WRITABLE_BOOK || st.id == Item.WRITTEN_BOOK) {
            Audio.bookFlip(x, eyeY(), z);
            pendingBookOpen = true;
            pendingBookOffhand = (arr == offhand);
            swing(); placeCooldown = 6;
            return true;
        }

        // Heart of the Sea conduit blessing pulse
        if (st.id == Item.HEART_OF_THE_SEA) {
            conduitPowerTicks = Math.max(conduitPowerTicks, 240);
            waterBreathingTicks = Math.max(waterBreathingTicks, 240);
            nightVisionTicks = Math.max(nightVisionTicks, 240);
            if (entities != null) entities.spawnStyledParticles(ParticleArt.P_GLOW, x, y + 1.0, z, 0xFF44E8FF, 16, 0.14f, true);
            Audio.levelUp();
            selectedNameText = "Сила Моря (12 сек)";
            selectedNameTimer = 2.5f;
            swing(); placeCooldown = 20;
            return true;
        }

        // Trial Keys & Ominous Trial Keys unlock trial loot
        if ((st.id == Item.TRIAL_KEY || st.id == Item.OMINOUS_TRIAL_KEY) && entities != null && world.gameMode != 3) {
            boolean ominous = (st.id == Item.OMINOUS_TRIAL_KEY);
            double lx = hit != null ? hit.x + hit.nx + 0.5 : x + lookDir().x * 1.5;
            double ly = hit != null ? hit.y + hit.ny + 0.5 : eyeY();
            double lz = hit != null ? hit.z + hit.nz + 0.5 : z + lookDir().z * 1.5;
            Audio.anvilUse(lx, ly, lz);
            entities.spawnStyledParticles(ParticleArt.P_SPARKLE, lx, ly, lz, ominous ? 0xFF44D8FF : 0xFFFFAA33, 18, 0.15f, true);
            int[] common = {Item.EMERALD, Item.IRON_INGOT, Item.WIND_CHARGE, Item.DIAMOND, Item.GOLDEN_APPLE};
            int[] rare = {Item.DIAMOND, Item.ENCHANTED_GOLDEN_APPLE, Item.EMERALD, Item.HEAVY_CORE, Item.TRIDENT};
            int reward = ominous ? rare[rand.nextInt(rare.length)] : common[rand.nextInt(common.length)];
            int qty = (reward == Item.WIND_CHARGE || reward == Item.EMERALD) ? (2 + rand.nextInt(3)) : 1;
            entities.spawnDrop(lx, ly, lz, new Item.Stack(reward, qty));
            selectedNameText = ominous ? "Зловещее сокровище открыто!" : "Хранилище испытаний открыто!";
            selectedNameTimer = 2.5f;
            if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            swing(); placeCooldown = 10;
            return true;
        }

        // Recovery Compass last death coordinates
        if (st.id == Item.RECOVERY_COMPASS) {
            if (hasLastDeath) {
                selectedNameText = String.format("Последняя смерть: %d, %d, %d",
                        (int) Math.floor(lastDeathX), (int) Math.floor(lastDeathY), (int) Math.floor(lastDeathZ));
            } else {
                selectedNameText = "Точка последней смерти не найдена";
            }
            selectedNameTimer = 3.5f;
            placeCooldown = 8;
            return true;
        }

        // Debug Stick: cycle target block metadata (0..15)
        if (st.id == Item.DEBUG_STICK && hit != null && world.gameMode == 1) {
            int nm = (world.getMeta(hit.x, hit.y, hit.z) + 1) & 15;
            world.setBlock(hit.x, hit.y, hit.z, hit.block, nm, true);
            selectedNameText = "Метаданные [" + Block.name[hit.block] + "]: " + nm;
            selectedNameTimer = 2.5f;
            swing(); placeCooldown = 5;
            return true;
        }

        if (st.id == Item.ENDER_EYE && world.dimension == 0) {
            int[] sh = world.gen.findNearestStronghold((int) Math.floor(x), (int) Math.floor(z));
            if (sh == null) return false;
            if (entities != null) {
                entities.spawnEyeOfEnder(x, eyeY() - 0.1, z, sh[0] + 0.5, sh[1] + 0.5, sh[2] + 0.5);
            } else {
                Audio.enderEyeLaunch(x, y + 1.4, z);
            }
            swing(); placeCooldown = 14;
            if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            return true;
        }

        // Wither Boss ritual: right-click Soul Sand T-structure with Wither Skeleton Skull(s)
        if (st.id == Item.WITHER_SKELETON_SKULL && hit != null && hit.block == Block.SOUL_SAND && entities != null) {
            if (trySummonWither(world, entities, hit.x, hit.y, hit.z, arr, slotIdx)) {
                swing(); placeCooldown = 10; onSelectChanged();
                return true;
            }
        }

        // Placeable Mob Heads on floor (16 angles) or wall (4 directions)
        if (Item.isMobHead(st.id) && hit != null && hit.ny >= 0 && world.gameMode != 3 && (world.gameMode != 2 || st.canPlaceOnBlock(hit.block))) {
            int px = Block.replaceable[hit.block] ? hit.x : hit.x + hit.nx;
            int py = Block.replaceable[hit.block] ? hit.y : hit.y + hit.ny;
            int pz = Block.replaceable[hit.block] ? hit.z : hit.z + hit.nz;
            int minY = (world.dimension == 1) ? 0 : Chunk.MIN_Y;
            int maxY = (world.dimension == 1) ? WorldGen.NETHER_HEIGHT : Chunk.MAX_Y;
            if (py > minY && py < maxY - 1 && Block.replaceable[world.getBlock(px, py, pz)]) {
                int orient;
                if (hit.ny > 0 || Block.replaceable[hit.block]) {
                    orient = ((int) Math.floor(((Math.toDegrees(yaw) + 180.0) * 16.0 / 360.0) + 0.5)) & 15;
                } else {
                    orient = hit.nx > 0 ? 16 : (hit.nx < 0 ? 17 : (hit.nz > 0 ? 18 : 19));
                }
                world.setBlock(px, py, pz, Block.MOB_HEAD, Item.mobHeadType(st.id) * 20 + orient, true);
                Audio.place3D(Block.STONE, px + 0.5, py + 0.25, pz + 0.5);
                swing(); placeCooldown = 5;
                if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                return true;
            }
        }

        // Bone Meal growth: saplings -> trees, crops -> stages, grass -> flowers/tallgrass
        if (st.id == Item.BONE_MEAL && hit != null && world.gameMode != 2 && world.gameMode != 3) {
            int hb = hit.block;
            boolean used = false;
            if (hb == Block.CAVE_VINES && (world.getMeta(hit.x,hit.y,hit.z)&1)==0) {
                world.setBlock(hit.x,hit.y,hit.z,hb,1,true);
                used = true;
            } else if (Block.isSapling(hb)) {
                used = true;
                if (rand.nextFloat() < 0.45f) WorldGen.growTreeInWorld(world, hit.x, hit.y, hit.z, rand);
            } else if (hb == Block.WHEAT_CROP || hb == Block.CARROT_CROP || hb == Block.POTATO_CROP || hb == Block.BEETROOT_CROP) {
                int maxStage = (hb == Block.BEETROOT_CROP) ? 3 : 7;
                int m = world.getMeta(hit.x, hit.y, hit.z);
                if (m < maxStage) {
                    world.setBlock(hit.x, hit.y, hit.z, hb, Math.min(maxStage, m + 2 + rand.nextInt(3)), true);
                    used = true;
                }
            } else if (hb == Block.GRASS) {
                for (int i = 0; i < 12; i++) {
                    int gx = hit.x + rand.nextInt(5) - 2, gz = hit.z + rand.nextInt(5) - 2;
                    for (int dy = 1; dy >= -1; dy--) {
                        int gy = hit.y + dy;
                        if (world.getBlock(gx, gy, gz) == Block.GRASS && world.getBlock(gx, gy + 1, gz) == Block.AIR) {
                            int fl = rand.nextInt(8) == 0 ? Block.POPPY : (rand.nextInt(7) == 0 ? Block.DANDELION : Block.SHORT_GRASS);
                            world.setBlock(gx, gy + 1, gz, fl, 0, true);
                            used = true;
                            break;
                        }
                    }
                }
            }
            if (used) {
                if (entities != null) entities.spawnSparkles(hit.x + 0.5, hit.y + 0.65, hit.z + 0.5, 0xFF55FF55, 10);
                Audio.place3D(Block.SHORT_GRASS, hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                swing(); placeCooldown = 5;
                if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                return true;
            }
        }

        // Axe stripping logs/wood -> stripped variants
        if (Item.isTool(st.id) && Item.toolType(st.id) == Item.TT_AXE && hit != null && world.gameMode != 2 && world.gameMode != 3) {
            int scraped=Variants.treatCopper(hit.block,false);
            if(scraped!=hit.block){
                if (Block.key[hit.block]!=null && Block.key[hit.block].startsWith("waxed_")) world.grantAdvancement("wax_off");
                if (Variants.bulb(hit.block) && !Block.key[hit.block].startsWith("waxed_") && Block.lightEmission(hit.block,world.getMeta(hit.x,hit.y,hit.z))>0)
                    world.grantAdvancement("lighten_up");
                changeCopper(world,hit,scraped);
                damageHandStack(world,arr,slotIdx,st);
                swing();placeCooldown=5;return true;
            }
            int stripped = Block.stripForLog(hit.block);
            if (stripped != 0 && stripped != hit.block) {
                world.setBlock(hit.x, hit.y, hit.z, stripped, world.getMeta(hit.x, hit.y, hit.z), true);
                Audio.breakBlock3D(hit.block, hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                damageHandStack(world, arr, slotIdx, st);
                swing(); placeCooldown = 5;
                return true;
            }
        }

        // Shovel path flattening -> Dirt Path
        if (Item.isTool(st.id) && Item.toolType(st.id) == Item.TT_SHOVEL && hit != null && hit.ny != -1
                && world.gameMode != 2 && world.gameMode != 3) {
            int hb = hit.block;
            if ((hb == Block.GRASS || hb == Block.DIRT || hb == Block.COARSE_DIRT || hb == Block.ROOTED_DIRT
                    || hb == Block.MYCELIUM || hb == Block.PODZOL) && !Block.solid[world.getBlock(hit.x, hit.y + 1, hit.z)]) {
                world.setBlock(hit.x, hit.y, hit.z, Block.DIRT_PATH, 0, true);
                Audio.place3D(Block.DIRT_PATH, hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                damageHandStack(world, arr, slotIdx, st);
                swing(); placeCooldown = 5;
                return true;
            }
        }

        // End Crystal placement on Obsidian / Bedrock (+ Ender Dragon respawn around exit fountain!)
        if (st.id == Item.END_CRYSTAL && hit != null && entities != null && world.gameMode != 3) {
            if ((hit.block == Block.OBSIDIAN || hit.block == Block.BEDROCK) && !Block.solid[world.getBlock(hit.x, hit.y + 1, hit.z)]) {
                entities.endCrystals.add(new Entities.EndCrystal(hit.x + 0.5, hit.y + 1.0, hit.z + 0.5));
                Audio.place3D(Block.GLASS, hit.x + 0.5, hit.y + 1.0, hit.z + 0.5);
                swing(); placeCooldown = 6;
                if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                if (world.dimension == 2 && hit.block == Block.BEDROCK && Math.abs(hit.x) <= 5 && Math.abs(hit.z) <= 5) {
                    boolean dragonAlive = false;
                    for (int mi = 0; mi < entities.mobs.size(); mi++) {
                        Entities.Mob em = entities.mobs.get(mi);
                        if (em.type == Entities.MOB_ENDER_DRAGON && em.alive()) { dragonAlive = true; break; }
                    }
                    if (!dragonAlive) {
                        int portalCrystals = 0;
                        for (int ci = 0; ci < entities.endCrystals.size(); ci++) {
                            Entities.EndCrystal ec = entities.endCrystals.get(ci);
                            if (ec.alive && Math.hypot(ec.x - 0.5, ec.z - 0.5) <= 5.5 && Math.abs(ec.y - (hit.y + 1.0)) <= 4.0) {
                                portalCrystals++;
                            }
                        }
                        if (portalCrystals >= 4) {
                            for (int oz = -3; oz <= 3; oz++) {
                                for (int ox = -3; ox <= 3; ox++) {
                                    for (int oy = 61; oy <= 65; oy++) {
                                        if (world.getBlock(ox, oy, oz) == Block.END_PORTAL) world.setBlock(ox, oy, oz, Block.AIR, 0, true);
                                    }
                                }
                            }
                            world.dragonDefeated = false;
                            world.grantAdvancement("respawn_dragon");
                            entities.spawnEndCrystalsForEnd();
                            entities.spawnMob(Entities.MOB_ENDER_DRAGON, world, 0.5, 95.0, 0.5);
                            entities.spawnSparkles(0.5, 65.0, 0.5, 0xFFFF55FF, 32);
                        }
                    }
                }
                return true;
            }
            return false;
        }

        // Fishing Rod cast / reel!
        if (st.id == Item.FISHING_ROD && entities != null) {
            boolean reeled = entities.toggleFishingBobber(world, this, st.getEnchant("lure"), st.getEnchant("luck_of_the_sea"), arr == offhand);
            if (reeled && world.gameMode != 1) {
                int dmg = Math.max(1, entities.lastReelDamage);
                int unb = st.getEnchant("unbreaking");
                for (int di = 0; di < dmg; di++) {
                    if (unb == 0 || rand.nextFloat() < 1f / (unb + 1)) {
                        if (++st.damage >= Item.maxDamage[st.id]) { arr[slotIdx] = null; onSelectChanged(); break; }
                    }
                }
            }
            swing(); placeCooldown = 6;
            return true;
        }

        // Splash Potions & Bottle o' Enchanting throwing!
        if ((Potions.isSplash(st.id) || st.id == Item.EXPERIENCE_BOTTLE) && entities != null) {
            Vector3f d = lookDir();
            entities.throwPotion(st.id, st.potionDurSec, st.potionAmp, x + d.x * 0.4, eyeY() - 0.1, z + d.z * 0.4, d.x, d.y + 0.08, d.z);
            swing(); placeCooldown = 8;
            if ((world.gameMode == 0 || world.gameMode == 2) && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            return true;
        }

        // Empty Map -> creates & binds Filled Map centered on current 128x128 grid cell
        if (st.id == Item.EMPTY_MAP && world.gameMode != 3) {
            World.MapData md = world.createMap((int) Math.floor(x), (int) Math.floor(z), world.dimension);
            Item.Stack filled = new Item.Stack(Item.FILLED_MAP, 1);
            filled.mapId = md.id;
            if (world.gameMode != 1) {
                if (--st.count <= 0) {
                    arr[slotIdx] = filled;
                } else if (!addItem(filled) && entities != null) {
                    entities.spawnDrop(x, eyeY() - 0.2, z, filled);
                }
                onSelectChanged();
            } else {
                if (st.count == 1) {
                    arr[slotIdx] = filled;
                    onSelectChanged();
                } else if (!addItem(filled) && entities != null) {
                    entities.spawnDrop(x, eyeY() - 0.2, z, filled);
                }
            }
            Audio.playGroup3D("ui/cartography_table/drawmap", 0.7f, 0.95f, 1.05f, Audio.CAT_PLAYER, x, eyeY(), z, 16f);
            swing(); placeCooldown = 8;
            return true;
        }

        // Boat & Bamboo Raft placement (on water or ground, all 10 variants)
        if (Item.isBoat(st.id) && entities != null && world.gameMode != 3) {
            Vector3f dir = lookDir();
            World.RayHit bHit = world.raycast(x, eyeY(), z, dir.x, dir.y, dir.z, reachBlockAttr, true);
            if (bHit == null) bHit = hit;
            if (bHit != null) {
                double bxP = (bHit.block == Block.WATER) ? (bHit.x + 0.5) : (bHit.x + bHit.nx + 0.5);
                double byP = (bHit.block == Block.WATER) ? (bHit.y + 0.90) : (bHit.y + bHit.ny + 0.05);
                double bzP = (bHit.block == Block.WATER) ? (bHit.z + 0.5) : (bHit.z + bHit.nz + 0.5);
                entities.spawnBoat(st.id, bxP, byP, bzP, yaw);
                Audio.place(Block.OAK_PLANKS);
                swing(); placeCooldown = 6;
                if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                return true;
            }
            return false;
        }

        // Armor Stand, Painting, Item Frame & Glow Item Frame placement
        if ((st.id == Item.ARMOR_STAND || st.id == Item.PAINTING || st.id == Item.ITEM_FRAME || st.id == Item.GLOW_ITEM_FRAME)
                && hit != null && entities != null && world.gameMode != 3) {
            if (st.id == Item.ARMOR_STAND) {
                entities.spawnDecor(st.id, hit.x + hit.nx + 0.5, hit.y + hit.ny, hit.z + hit.nz + 0.5,
                        yaw + (float) Math.PI, hit.nx, hit.ny, hit.nz);
                Audio.place(Block.OAK_PLANKS);
            } else if (st.id == Item.PAINTING) {
                if (hit.ny != 0) return false;
                Entities.DecorEntity pd = entities.spawnPainting(world, hit.x, hit.y, hit.z, hit.nx, hit.ny, hit.nz, yaw);
                if (pd == null) return false;
                Audio.paintingSound("place", pd.x, pd.y, pd.z);
            } else {
                if (Block.solid[world.getBlock(hit.x + hit.nx, hit.y + hit.ny, hit.z + hit.nz)]) return false;
                Entities.DecorEntity fd = entities.spawnDecor(st.id,
                        hit.x + 0.5 + hit.nx * 0.53125, hit.y + 0.5 + hit.ny * 0.53125, hit.z + 0.5 + hit.nz * 0.53125,
                        yaw, hit.nx, hit.ny, hit.nz);
                entities.updateFrameSignal(world, fd, false);
                Audio.itemFrameSound("place", fd.x, fd.y, fd.z);
            }
            swing(); placeCooldown = 6;
            if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            return true;
        }

        // Minecart placement on Rail blocks (directly on rail, adjacent target, or rail above aimed top block!)
        if ((st.id == Item.MINECART || st.id == Item.CHEST_MINECART || st.id == Item.FURNACE_MINECART
                || st.id == Item.TNT_MINECART || st.id == Item.HOPPER_MINECART) && hit != null && entities != null && world.gameMode != 3) {
            int rx = -1, ry = -1, rz = -1;
            if (Block.isRail(hit.block)) { rx = hit.x; ry = hit.y; rz = hit.z; }
            else if (Block.isRail(world.getBlock(hit.x + hit.nx, hit.y + hit.ny, hit.z + hit.nz))) {
                rx = hit.x + hit.nx; ry = hit.y + hit.ny; rz = hit.z + hit.nz;
            } else if (hit.ny == 1 && Block.isRail(world.getBlock(hit.x, hit.y + 1, hit.z))) {
                rx = hit.x; ry = hit.y + 1; rz = hit.z;
            }
            if (ry != -1) {
                entities.spawnMinecart(st.id, rx + 0.5, ry + 0.0625, rz + 0.5);
                Audio.playGroup3D("dig/stone", 0.7f, 1.15f, 1.3f, Audio.CAT_BLOCK, rx + 0.5, ry + 0.3, rz + 0.5, 16f);
                swing(); placeCooldown = 6;
                if (world.gameMode != 1) {
                    if (--st.count <= 0) arr[slotIdx] = null;
                    onSelectChanged();
                }
                return true;
            }
            return false;
        }

        // Flint and Steel & Fire Charge (single-use igniter): ignite TNT OR Nether Portal OR light Fire on ANY block face!
        if ((st.id == Item.FLINT_AND_STEEL || st.id == Item.FIRE_CHARGE) && hit != null && world.gameMode != 2 && world.gameMode != 3) {
            if (hit.block == Block.TNT && entities != null) {
                world.setBlock(hit.x, hit.y, hit.z, Block.AIR, 0, true);
                entities.spawnPrimedTnt(hit.x + 0.5, hit.y, hit.z + 0.5, 80);
                Audio.ignite(hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                swing(); placeCooldown = 6;
                if (world.gameMode != 1) {
                    if (st.id == Item.FIRE_CHARGE) {
                        if (--st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                    } else if (Item.maxDamage[st.id] > 0 && ++st.damage >= Item.maxDamage[st.id]) {
                        arr[slotIdx] = null; onSelectChanged();
                    }
                }
                return true;
            }
            int px = Block.replaceable[hit.block] ? hit.x : hit.x + hit.nx;
            int py = Block.replaceable[hit.block] ? hit.y : hit.y + hit.ny;
            int pz = Block.replaceable[hit.block] ? hit.z : hit.z + hit.nz;
            int minY = (world.dimension == 1) ? 0 : Chunk.MIN_Y;
            int maxY = (world.dimension == 1) ? WorldGen.NETHER_HEIGHT : Chunk.MAX_Y;
            if (py > minY && py < maxY - 1) {
                boolean lit = world.tryActivatePortal(px, py, pz);
                if (!lit && world.getBlock(px, py, pz) == Block.AIR
                        && (Block.solid[world.getBlock(px, py - 1, pz)] || Block.solid[hit.block] || Block.isFlammable(hit.block))) {
                    world.setBlock(px, py, pz, Block.FIRE, 0, true);
                    lit = true;
                }
                if (lit) {
                    Audio.ignite(px + 0.5, py + 0.5, pz + 0.5);
                    if (st.id == Item.FIRE_CHARGE && entities != null) {
                        entities.spawnStyledParticles(ParticleArt.P_FLAME, px + 0.5, py + 0.4, pz + 0.5, 0xFFFF8820, 8, 0.14f, true);
                    }
                    swing();
                    placeCooldown = 6;
                    if (world.gameMode != 1) {
                        if (st.id == Item.FIRE_CHARGE) {
                            if (--st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                        } else if (Item.maxDamage[st.id] > 0 && ++st.damage >= Item.maxDamage[st.id]) {
                            arr[slotIdx] = null;
                            onSelectChanged();
                        }
                    }
                    return true;
                }
            }
            return false;
        }

        // Bow & Crossbow (Bow charges cleanly on RMB hold via tickBowUse without swinging; Crossbow fires immediately if charged)
        if ((st.id == Item.BOW || st.id == Item.CROSSBOW) && entities != null) {
            if (st.id == Item.BOW) return true;
            if (!st.crossbowCharged) return true;
            Vector3f d = lookDir();
            int multishot = st.getEnchant("multishot");
            int piercing = st.getEnchant("piercing");
            int shots = (multishot > 0) ? 3 : 1;
            double[] angles = (shots == 3) ? new double[]{-0.1745, 0.0, 0.1745} : new double[]{0.0};
            boolean isFw = (st.loadedRocket());
            int arrEff = (st.crossbowProjId == Item.SPECTRAL_ARROW) ? 3 : 0;
            for (double ang : angles) {
                double ca = Math.cos(ang), sa = Math.sin(ang);
                double rdx = d.x * ca - d.z * sa, rdz = d.x * sa + d.z * ca;
                if (isFw) {
                    entities.spawnFirework(x + d.x * 0.55, eyeY() - 0.1, z + d.z * 0.55, rdx * 1.6, d.y * 1.6, rdz * 1.6, true, false, st.rocketVariant());
                } else {
                    float dmg = 7.0f + rand.nextFloat() * 4.0f;
                    Entities.Arrow ar = entities.shootArrowRet(x + d.x * 0.4, eyeY() - 0.1, z + d.z * 0.4, rdx, d.y + 0.015, rdz, 3.15, dmg, true, arrEff, false);
                    if (ar != null) {
                        ar.pierceLeft = piercing;
                        ar.fromCrossbow = true;
                    }
                }
            }
            Audio.crossbowShoot(x, eyeY(), z);
            world.grantAdvancement("ol_betsy");
            st.crossbowCharged = false;
            st.crossbowProjId = 0;
            if (world.gameMode != 1 && Item.maxDamage[st.id] > 0) {
                int unb = st.getEnchant("unbreaking");
                int durLoss = (multishot > 0 || isFw) ? 3 : 1;
                for (int dl = 0; dl < durLoss; dl++) {
                    if (unb == 0 || rand.nextFloat() < 1f / (unb + 1)) {
                        if (++st.damage >= Item.maxDamage[st.id]) { arr[slotIdx] = null; break; }
                    }
                }
            }
            placeCooldown = 6;
            onSelectChanged();
            return true;
        }

        // Right-click armor in hand to quick-equip / swap!
        if (Item.isArmor(st.id) && !(st.id == Block.CARVED_PUMPKIN && hit != null)) {
            int slot = Item.armorSlot(st.id);
            Item.Stack prev = armor[slot];
            if (!Item.empty(prev) && world.gameMode != 1 && prev.getEnchant("curse_of_binding") > 0) return false;
            if (st.count > 1) {
                if (!Item.empty(prev)) return false;
                armor[slot] = st.withCount(1);
                if (world.gameMode != 1) st.count--;
            } else {
                armor[slot] = st;
                arr[slotIdx] = prev;
            }
            Audio.place(Block.WOOL);
            swing(); placeCooldown = 6; onSelectChanged();
            return true;
        }

        if (st.id == Item.BUCKET && world.gameMode != 2 && world.gameMode != 3) {
            if (hit != null && hit.block == Block.POWDER_SNOW) {
                world.setBlock(hit.x, hit.y, hit.z, Block.AIR, 0, true);
                if (world.gameMode != 1) {
                    Item.Stack out = new Item.Stack(Item.POWDER_SNOW_BUCKET, 1);
                    if (st.count == 1) arr[slotIdx] = out;
                    else {
                        st.count--;
                        if (!addItem(out) && entities != null) scatterDrop(entities, out);
                    }
                }
                Audio.breakBlock3D(Block.POWDER_SNOW, hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
                swing(); placeCooldown = 6; onSelectChanged();
                return true;
            }
            Vector3f dir = lookDir();
            World.RayHit lh = world.raycast(x, eyeY(), z, dir.x, dir.y, dir.z, reachBlockAttr, true);
            if (lh != null && (lh.block == Block.WATER || lh.block == Block.LAVA) && world.getMeta(lh.x, lh.y, lh.z) == 0) {
                boolean isLava = (lh.block == Block.LAVA);
                int filled = isLava ? Item.LAVA_BUCKET : Item.WATER_BUCKET;
                world.setBlock(lh.x, lh.y, lh.z, Block.AIR, 0, true);
                if (world.gameMode != 1) {
                    Item.Stack out = new Item.Stack(filled, 1);
                    if (st.count == 1) arr[slotIdx] = out;
                    else {
                        st.count--;
                        if (!addItem(out) && entities != null) scatterDrop(entities, out);
                    }
                }
                if (isLava) Audio.bucketFillLava(lh.x + 0.5, lh.y + 0.5, lh.z + 0.5);
                else Audio.bucketFillWater(lh.x + 0.5, lh.y + 0.5, lh.z + 0.5);
                swing(); placeCooldown = 6; onSelectChanged();
                return true;
            }
            return false;
        } else if (st.id == Item.POWDER_SNOW_BUCKET && hit != null && world.gameMode != 2 && world.gameMode != 3) {
            int px = Block.replaceable[hit.block] ? hit.x : hit.x + hit.nx;
            int py = Block.replaceable[hit.block] ? hit.y : hit.y + hit.ny;
            int pz = Block.replaceable[hit.block] ? hit.z : hit.z + hit.nz;
            int minY = (world.dimension == 1) ? 0 : Chunk.MIN_Y;
            int maxY = (world.dimension == 1) ? WorldGen.NETHER_HEIGHT : Chunk.MAX_Y;
            if (py > minY && py < maxY && Block.replaceable[world.getBlock(px, py, pz)]) {
                world.setBlock(px, py, pz, Block.POWDER_SNOW, 0, true);
                if (world.gameMode != 1) arr[slotIdx] = new Item.Stack(Item.BUCKET, 1);
                Audio.place3D(Block.POWDER_SNOW, px + 0.5, py + 0.5, pz + 0.5);
                swing(); placeCooldown = 6; onSelectChanged();
                return true;
            }
            return false;
        } else if ((st.id == Item.WATER_BUCKET || st.id == Item.LAVA_BUCKET) && hit != null && world.gameMode != 2 && world.gameMode != 3) {
            int px = hit.x + hit.nx, py = hit.y + hit.ny, pz = hit.z + hit.nz;
            int minY = (world.dimension == 1) ? 0 : Chunk.MIN_Y;
            int maxY = (world.dimension == 1) ? WorldGen.NETHER_HEIGHT : Chunk.MAX_Y;
            if (py > minY && py < maxY && Block.replaceable[world.getBlock(px, py, pz)]) {
                boolean isLava = (st.id == Item.LAVA_BUCKET);
                world.setBlock(px, py, pz, isLava ? Block.LAVA : Block.WATER, 0, true);
                if (world.gameMode != 1) arr[slotIdx] = new Item.Stack(Item.BUCKET, 1);
                if (isLava) Audio.bucketEmptyLava(px + 0.5, py + 0.5, pz + 0.5);
                else Audio.bucketEmptyWater(px + 0.5, py + 0.5, pz + 0.5);
                swing(); placeCooldown = 6; onSelectChanged();
                return true;
            }
            return false;
        }

        if (hit != null && st.id == Item.REDSTONE && world.gameMode != 3) {
            int px = Block.replaceable[hit.block] ? hit.x : hit.x + hit.nx;
            int py = Block.replaceable[hit.block] ? hit.y : hit.y + hit.ny;
            int pz = Block.replaceable[hit.block] ? hit.z : hit.z + hit.nz;
            int minY = (world.dimension == 1) ? 0 : Chunk.MIN_Y;
            int maxY = (world.dimension == 1) ? WorldGen.NETHER_HEIGHT : Chunk.MAX_Y;
            if (py > minY && py < maxY - 1 && Block.replaceable[world.getBlock(px, py, pz)] && Block.solid[world.getBlock(px, py - 1, pz)]) {
                world.setBlock(px, py, pz, Block.REDSTONE_WIRE, 0, true);
                Audio.place3D(Block.REDSTONE_WIRE, px + 0.5, py + 0.1, pz + 0.5);
                swing(); placeCooldown = 4;
                if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                return true;
            }
            return false;
        }
        if (hit != null && st.id == Item.STRING && world.gameMode != 3) {
            int px = Block.replaceable[hit.block] ? hit.x : hit.x + hit.nx;
            int py = Block.replaceable[hit.block] ? hit.y : hit.y + hit.ny;
            int pz = Block.replaceable[hit.block] ? hit.z : hit.z + hit.nz;
            int minY = (world.dimension == 1) ? 0 : Chunk.MIN_Y;
            int maxY = (world.dimension == 1) ? WorldGen.NETHER_HEIGHT : Chunk.MAX_Y;
            if (py > minY && py < maxY - 1 && Block.replaceable[world.getBlock(px, py, pz)]) {
                world.setBlock(px, py, pz, Block.TRIPWIRE, 0, true);
                Audio.place3D(Block.TRIPWIRE, px + 0.5, py + 0.1, pz + 0.5);
                swing(); placeCooldown = 4;
                if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                return true;
            }
            return false;
        }
        if (hit != null && st.id == Item.HEAVY_CORE && world.gameMode != 3) {
            int px = Block.replaceable[hit.block] ? hit.x : hit.x + hit.nx;
            int py = Block.replaceable[hit.block] ? hit.y : hit.y + hit.ny;
            int pz = Block.replaceable[hit.block] ? hit.z : hit.z + hit.nz;
            int minY = (world.dimension == 1) ? 0 : Chunk.MIN_Y;
            int maxY = (world.dimension == 1) ? WorldGen.NETHER_HEIGHT : Chunk.MAX_Y;
            if (py > minY && py < maxY - 1 && Block.replaceable[world.getBlock(px, py, pz)]
                    && !(px + 12f / 16f > x - HW && px + 4f / 16f < x + HW && py + 0.5f > y && py < y + curHeight()
                         && pz + 12f / 16f > z - HW && pz + 4f / 16f < z + HW)) {
                world.setBlock(px, py, pz, Block.HEAVY_CORE_BLK, 0, true);
                Audio.place3D(Block.HEAVY_CORE_BLK, px + 0.5, py + 0.25, pz + 0.5);
                swing(); placeCooldown = 4;
                if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                return true;
            }
            return false;
        }

        boolean advPlaceOk = (world.gameMode == 2 && hit != null && st.canPlaceOnBlock(hit.block));
        if (hit != null && Item.isBlock(st.id) && world.gameMode != 3 && (world.gameMode != 2 || advPlaceOk)) {
            int px = Block.replaceable[hit.block] ? hit.x : hit.x + hit.nx;
            int py = Block.replaceable[hit.block] ? hit.y : hit.y + hit.ny;
            int pz = Block.replaceable[hit.block] ? hit.z : hit.z + hit.nz;
            int minY = (world.dimension == 1) ? 0 : Chunk.MIN_Y;
            int maxY = (world.dimension == 1) ? WorldGen.NETHER_HEIGHT : Chunk.MAX_Y;
            if (st.id == Block.SCAFFOLDING && hit.block == Block.SCAFFOLDING && !sneaking) {
                if (hit.ny == 0) {
                    int ty = hit.y + 1;
                    while (ty < maxY - 1 && world.getBlock(hit.x, ty, hit.z) == Block.SCAFFOLDING) ty++;
                    if (ty < maxY - 1 && Block.replaceable[world.getBlock(hit.x, ty, hit.z)]) {
                        px = hit.x; py = ty; pz = hit.z;
                    }
                } else if (hit.ny > 0) {
                    Vector3f ldir = lookDir();
                    int sx = Math.abs(ldir.x) >= Math.abs(ldir.z) ? (ldir.x >= 0 ? 1 : -1) : 0;
                    int sz = (sx == 0) ? (ldir.z >= 0 ? 1 : -1) : 0;
                    if (Block.replaceable[world.getBlock(hit.x + sx, hit.y, hit.z + sz)]) {
                        px = hit.x + sx; py = hit.y; pz = hit.z + sz;
                    }
                }
            }
            boolean mergeSlab = false;
            boolean upperHalf = hit.ny < 0 || (hit.ny == 0 && eyeY() + lookDir().y * hit.dist > hit.y + 0.5);
            if (Block.isSlab(st.id) && world.getBlock(hit.x, hit.y, hit.z) == st.id) {
                int current = world.getMeta(hit.x, hit.y, hit.z);
                if ((current & 2) == 0 && hit.ny == ((current & 1) == 0 ? 1 : -1)) {
                    px = hit.x; py = hit.y; pz = hit.z;
                    mergeSlab = true;
                }
            }
            if (py <= minY || py >= maxY - 1) return false;
            int target = world.getBlock(px, py, pz);
            if (!mergeSlab && Block.isSlab(st.id) && target == st.id) {
                int current = world.getMeta(px, py, pz);
                mergeSlab = (current & 2) == 0 && ((current & 1) != 0) != upperHalf;
            }
            if (!mergeSlab && !Block.replaceable[target]) return false;

            if (Block.solid[st.id] && !Block.isBed(st.id) && !Block.isCarpet(st.id)) {
                if (px + 1 > x - HW && px < x + HW && py + 1 > y && py < y + curHeight() && pz + 1 > z - HW && pz < z + HW) return false;
            }
            if ((Block.render[st.id] == Block.R_CROSS || st.id == Block.TORCH || st.id == Block.SOUL_TORCH || st.id == Block.REDSTONE_TORCH
                    || st.id == Block.CAKE || Block.isPressurePlate(st.id) || Block.isRepeater(st.id) || st.id == Block.COMPARATOR || Block.isRail(st.id) || Block.isCarpet(st.id))
                    && !Block.solid[world.getBlock(px, py - 1, pz)] && st.id != Block.TORCH && st.id != Block.SOUL_TORCH && st.id != Block.REDSTONE_TORCH
                    && !(st.id == Block.KELP && world.getBlock(px, py - 1, pz) == Block.KELP)) return false;
            if (st.id == Block.CACTUS) {
                int bel = world.getBlock(px, py - 1, pz);
                if (bel != Block.SAND && bel != Block.CACTUS) return false;
                if (Block.solid[world.getBlock(px - 1, py, pz)] || Block.solid[world.getBlock(px + 1, py, pz)]
                        || Block.solid[world.getBlock(px, py, pz - 1)] || Block.solid[world.getBlock(px, py, pz + 1)]) return false;
            }

            int meta = 0;
            if (st.id == Block.SCAFFOLDING) {
                meta = world.computeScaffoldingMeta(px, py, pz);
                if (meta > 6) return false;
            } else if (st.id == Block.TRIPWIRE_HOOK) {
                if (hit.ny != 0 || !Block.isFullCube(world.getBlock(hit.x, hit.y, hit.z))) return false;
                if (hit.nz < 0) meta = 0;
                else if (hit.nz > 0) meta = 1;
                else if (hit.nx < 0) meta = 2;
                else meta = 3;
            } else if (Block.isSign(st.id) || Variants.banner(st.id)) {
                if (Variants.hanging(st.id) ? hit.ny>0 : hit.ny<0) return false;
                if (hit.ny == 0) {
                    if (hit.nz < 0) meta = 4;
                    else if (hit.nz > 0) meta = 5;
                    else if (hit.nx < 0) meta = 6;
                    else meta = 7;
                } else {
                    if (!Block.solid[world.getBlock(px, py + (Variants.hanging(st.id)?1:-1), pz)]) return false;
                    double dx = x - (px + 0.5), dz = z - (pz + 0.5);
                    if (Math.abs(dx) > Math.abs(dz)) meta = dx > 0 ? 3 : 2;
                    else meta = dz > 0 ? 1 : 0;
                }
            } else if (st.id == Block.LANTERN || st.id == Block.SOUL_LANTERN) {
                if (hit.ny == -1 && Block.solid[world.getBlock(px, py + 1, pz)]) meta = 1;
                else if (Block.solid[world.getBlock(px, py - 1, pz)]) meta = 0;
                else if (Block.solid[world.getBlock(px, py + 1, pz)]) meta = 1;
                else return false;
            } else if (st.id == Block.TORCH || st.id == Block.SOUL_TORCH || st.id == Block.REDSTONE_TORCH) {
                if (hit.ny == 0) {
                    if (hit.nx > 0) meta = 1;
                    else if (hit.nx < 0) meta = 2;
                    else if (hit.nz > 0) meta = 3;
                    else meta = 4;
                    if (!Block.solid[world.getBlock(hit.x, hit.y, hit.z)]) meta = -1;
                } else if (hit.ny > 0 && Block.solid[world.getBlock(px, py - 1, pz)]) {
                    meta = 0;
                } else {
                    meta = -1;
                }
                if (meta < 0) {
                    if (Block.solid[world.getBlock(px, py - 1, pz)]) meta = 0;
                    else if (Block.solid[world.getBlock(px - 1, py, pz)]) meta = 1;
                    else if (Block.solid[world.getBlock(px + 1, py, pz)]) meta = 2;
                    else if (Block.solid[world.getBlock(px, py, pz - 1)]) meta = 3;
                    else if (Block.solid[world.getBlock(px, py, pz + 1)]) meta = 4;
                    else return false;
                }
            } else if (st.id == Block.LEVER || Block.isButton(st.id)) {
                int face;
                if (hit.ny > 0) face = 0;
                else if (hit.ny < 0) face = 5;
                else if (hit.nx > 0) face = 1;
                else if (hit.nx < 0) face = 2;
                else if (hit.nz > 0) face = 3;
                else face = 4;
                int[] off = Redstone.attachedOffset(face);
                if (!Block.solid[world.getBlock(px + off[0], py + off[1], pz + off[2])]) return false;
                meta = face;
            } else if (st.id == Block.REPEATER || st.id == Block.COMPARATOR) {
                double dx = (px + 0.5) - x, dz = (pz + 0.5) - z;
                meta = (Math.abs(dx) > Math.abs(dz)) ? (dx > 0 ? 3 : 2) : (dz > 0 ? 1 : 0);
            } else if(st.id==Variants.SENSOR){
                double dx=x-px-0.5,dz=z-pz-0.5;
                meta=(Math.abs(dx)>Math.abs(dz)?(dx>0?3:2):(dz>0?1:0))<<1;
            } else if (Block.isPiston(st.id) || st.id == Block.OBSERVER || st.id == Block.DISPENSER || (st.id == Block.DROPPER || st.id == Variants.CRAFTER)) {
                if (Math.abs(pitch) > 0.85f) {
                    meta = (st.id == Block.OBSERVER) ? (pitch > 0f ? 1 : 0) : (pitch > 0f ? 0 : 1);
                } else {
                    double dx = x - (px + 0.5), dz = z - (pz + 0.5);
                    int toward = (Math.abs(dx) > Math.abs(dz)) ? (dx > 0 ? 5 : 4) : (dz > 0 ? 3 : 2);
                    meta = (st.id == Block.OBSERVER) ? (toward ^ 1) : toward;
                }
            } else if (st.id == Block.HOPPER) {
                if (hit.nx == 1) meta = 4;
                else if (hit.nx == -1) meta = 5;
                else if (hit.nz == 1) meta = 2;
                else if (hit.nz == -1) meta = 3;
                else meta = 0;
            } else if (Block.isShulkerBox(st.id)) {
                if (hit.ny > 0) meta = 1;
                else if (hit.ny < 0) meta = 0;
                else if (hit.nz < 0) meta = 2;
                else if (hit.nz > 0) meta = 3;
                else if (hit.nx < 0) meta = 4;
                else meta = 5;
            } else if (Block.isStairs(st.id)) {
                double dx = (px + 0.5) - x, dz = (pz + 0.5) - z;
                int dir = (Math.abs(dx) > Math.abs(dz)) ? (dx > 0 ? 3 : 2) : (dz > 0 ? 1 : 0);
                meta = dir | (upperHalf ? 4 : 0);
            } else if (Block.isSlab(st.id)) {
                meta = mergeSlab ? 2 : (upperHalf ? 1 : 0);
            } else if (st.id == Block.END_ROD || st.id == Block.LIGHTNING_ROD) {
                if (hit.ny > 0) meta = 0;
                else if (hit.ny < 0) meta = 1;
                else if (hit.nz < 0) meta = 2;
                else if (hit.nz > 0) meta = 3;
                else if (hit.nx < 0) meta = 4;
                else meta = 5;
            } else if (Block.isTrapdoor(st.id)) {
                double dx = x - (px + 0.5), dz = z - (pz + 0.5);
                int dir = (Math.abs(dx) > Math.abs(dz)) ? (dx > 0 ? 3 : 2) : (dz > 0 ? 1 : 0);
                meta = dir | (hit.ny < 0 ? 8 : 0);
            } else if (st.id == Block.LADDER || st.id == Block.VINE) {
                if (hit.nx > 0) meta = 2;
                else if (hit.nx < 0) meta = 3;
                else if (hit.nz > 0) meta = 1;
                else meta = 0;
            } else if (st.id == Block.CAVE_VINES) {
                if (!Block.vineSupport(world.getBlock(px,py+1,pz))) return false;
            } else if (st.id == Block.POINTED_DRIPSTONE) {
                meta = hit.ny<0 ? 0 : 1;
                if(!Dripstone.supported(world,px,py,pz,meta)){
                    if(hit.ny!=0 || !Dripstone.supported(world,px,py,pz,0))return false;
                    meta=0;
                }
            } else if (Block.isRail(st.id)) {
                double dx = (px + 0.5) - x, dz = (pz + 0.5) - z;
                meta = (Math.abs(dx) > Math.abs(dz)) ? 1 : 0;
            } else if (Block.facing[st.id]) {
                double dx = x - (px + 0.5), dz = z - (pz + 0.5);
                if (Math.abs(dx) > Math.abs(dz)) meta = dx > 0 ? 3 : 2;
                else meta = dz > 0 ? 1 : 0;
            }

            if (Block.isBed(st.id)) {
                // Place 2-block bed: FOOT at (px,py,pz) -> HEAD away from player
                int dir;
                double dx = (px + 0.5) - x, dz = (pz + 0.5) - z;
                if (Math.abs(dx) > Math.abs(dz)) dir = dx > 0 ? 3 : 2;
                else dir = dz > 0 ? 1 : 0;
                int[] dxs = {0, 0, -1, 1}, dzs = {-1, 1, 0, 0};
                int hx = px + dxs[dir], hz = pz + dzs[dir];
                if (!Block.replaceable[world.getBlock(hx, py, hz)]) return false;
                world.setBlock(px, py, pz, st.id, dir, true);
                world.setBlock(hx, py, hz, st.id, dir | 4, true);
                world.stats.blocksPlaced[st.id]++;

                Audio.place3D(st.id, px + 0.5, py + 0.5, pz + 0.5);
                swing(); placeCooldown = 5;
                if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                return true;
            }

            if (Block.isDoor(st.id)) {
                if (py >= maxY - 2 || !Block.replaceable[world.getBlock(px, py + 1, pz)] || !Block.solid[world.getBlock(px, py - 1, pz)]) return false;
                double dx = x - (px + 0.5), dz = z - (pz + 0.5);
                int fDir = (Math.abs(dx) > Math.abs(dz)) ? (dx > 0 ? 3 : 2) : (dz > 0 ? 1 : 0);
                world.setBlock(px, py, pz, st.id, fDir, true);
                world.setBlock(px, py + 1, pz, st.id, fDir | 8, true);
                world.stats.blocksPlaced[st.id]++;
                Audio.place3D(st.id, px + 0.5, py + 0.5, pz + 0.5);
                swing(); placeCooldown = 5;
                if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
                return true;
            }

            if (st.id == Block.SEA_PICKLE && world.getBlock(px, py, pz) == Block.WATER) {
                meta = 4;
            }
            world.setBlock(px, py, pz, st.id, meta, true);
            if (Block.isCarpet(st.id) && px + 1 > x - HW && px < x + HW
                    && py + 1.0 / 16.0 > y && py < y + curHeight()
                    && pz + 1 > z - HW && pz < z + HW && !collides(world, x, py + 1.0 / 16.0, z)) {
                y = py + 1.0 / 16.0;
            }
            if (Block.isShulkerBox(st.id) && st.shulkerItems != null) {
                World.ShulkerData sd = world.getOrCreateShulker(px, py, pz);
                for (int i = 0; i < 27; i++) {
                    if (!Item.empty(st.shulkerItems[i])) sd.items[i] = st.shulkerItems[i].copy();
                }
            }
            if (Block.isRail(st.id)) world.updateRailShape(px, py, pz, true);
            if (st.id < world.stats.blocksPlaced.length) world.stats.blocksPlaced[st.id]++;
            world.progress.placed(st.id,px,py,pz);
            if (Variants.type(st.id) == Block.OAK_SIGN) { pendingSignX = px; pendingSignY = py; pendingSignZ = pz; }
            Audio.place3D(st.id, px + 0.5, py + 0.5, pz + 0.5);
            if (entities != null && !sneaking) entities.emitVibration(px + 0.5, py + 0.5, pz + 0.5, 1);
            swing();
            placeCooldown = 4; // Exact Minecraft 4-tick (0.2s) hold-to-place cadence!
            if (world.gameMode != 1 && --st.count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            if ((st.id == Block.PUMPKIN || st.id == Block.CARVED_PUMPKIN) && entities != null) trySummonGolems(world, entities, px, py, pz);
            return true;
        }
        return false;
    }

    public boolean trySummonGolems(World world, Entities entities, int px, int py, int pz) {
        int pb = world.getBlock(px, py, pz);
        if (pb != Block.PUMPKIN && pb != Block.CARVED_PUMPKIN) return false;
        if (world.getBlock(px, py - 1, pz) == Block.SNOW_BLOCK && world.getBlock(px, py - 2, pz) == Block.SNOW_BLOCK) {
            world.setBlock(px, py, pz, Block.AIR, 0, true);
            world.setBlock(px, py - 1, pz, Block.AIR, 0, true);
            world.setBlock(px, py - 2, pz, Block.AIR, 0, true);
            entities.spawnMob(MobRegistry.SNOW_GOLEM, world, px + 0.5, py - 2.0, pz + 0.5);
            Audio.pop();
            return true;
        }
        if (world.getBlock(px, py - 1, pz) == Block.IRON_BLOCK && world.getBlock(px, py - 2, pz) == Block.IRON_BLOCK) {
            boolean armsX = world.getBlock(px - 1, py - 1, pz) == Block.IRON_BLOCK && world.getBlock(px + 1, py - 1, pz) == Block.IRON_BLOCK;
            boolean armsZ = world.getBlock(px, py - 1, pz - 1) == Block.IRON_BLOCK && world.getBlock(px, py - 1, pz + 1) == Block.IRON_BLOCK;
            if (armsX || armsZ) {
                world.setBlock(px, py, pz, Block.AIR, 0, true);
                world.setBlock(px, py - 1, pz, Block.AIR, 0, true);
                world.setBlock(px, py - 2, pz, Block.AIR, 0, true);
                if (armsX) { world.setBlock(px - 1, py - 1, pz, Block.AIR, 0, true); world.setBlock(px + 1, py - 1, pz, Block.AIR, 0, true); }
                else { world.setBlock(px, py - 1, pz - 1, Block.AIR, 0, true); world.setBlock(px, py - 1, pz + 1, Block.AIR, 0, true); }
                Entities.Mob ig = entities.spawnMob(MobRegistry.IRON_GOLEM, world, px + 0.5, py - 2.0, pz + 0.5);
                if (ig != null) ig.variant = 1;
                if (ig != null) world.grantAdvancement("summon_iron_golem"); // Player-built golem never attacks players
                Audio.levelUp();
                return true;
            }
        }
        return false;
    }

    public boolean trySummonWither(World world, Entities entities, int hx, int hy, int hz, Item.Stack[] arr, int slotIdx) {
        if (world.getBlock(hx, hy, hz) != Block.SOUL_SAND || world.getBlock(hx, hy - 1, hz) != Block.SOUL_SAND) return false;
        boolean armsX = world.getBlock(hx - 1, hy, hz) == Block.SOUL_SAND && world.getBlock(hx + 1, hy, hz) == Block.SOUL_SAND;
        boolean armsZ = world.getBlock(hx, hy, hz - 1) == Block.SOUL_SAND && world.getBlock(hx, hy, hz + 1) == Block.SOUL_SAND;
        if (!armsX && !armsZ) return false;
        if (world.gameMode != 1) {
            int have = 0;
            for (int i = 0; i < 36; i++) if (!Item.empty(inv[i]) && inv[i].id == Item.WITHER_SKELETON_SKULL) have += inv[i].count;
            if (!Item.empty(offhand[0]) && offhand[0].id == Item.WITHER_SKELETON_SKULL) have += offhand[0].count;
            if (have < 3) return false;
            int need = 3;
            if (arr != null && !Item.empty(arr[slotIdx]) && arr[slotIdx].id == Item.WITHER_SKELETON_SKULL) {
                int take = Math.min(need, arr[slotIdx].count);
                arr[slotIdx].count -= take; need -= take;
                if (arr[slotIdx].count <= 0) arr[slotIdx] = null;
            }
            if (need > 0 && !Item.empty(offhand[0]) && offhand[0].id == Item.WITHER_SKELETON_SKULL) {
                int take = Math.min(need, offhand[0].count);
                offhand[0].count -= take; need -= take;
                if (offhand[0].count <= 0) offhand[0] = null;
            }
            for (int i = 0; i < 36 && need > 0; i++) {
                if (!Item.empty(inv[i]) && inv[i].id == Item.WITHER_SKELETON_SKULL) {
                    int take = Math.min(need, inv[i].count);
                    inv[i].count -= take; need -= take;
                    if (inv[i].count <= 0) inv[i] = null;
                }
            }
        }
        world.setBlock(hx, hy, hz, Block.AIR, 0, true);
        world.setBlock(hx, hy - 1, hz, Block.AIR, 0, true);
        if (armsX) { world.setBlock(hx - 1, hy, hz, Block.AIR, 0, true); world.setBlock(hx + 1, hy, hz, Block.AIR, 0, true); }
        else { world.setBlock(hx, hy, hz - 1, Block.AIR, 0, true); world.setBlock(hx, hy, hz + 1, Block.AIR, 0, true); }
        Entities.Mob w = entities.spawnMob(MobRegistry.WITHER, world, hx + 0.5, hy - 1.0, hz + 0.5);
        if (w != null) w.invulnTicks = 220;
        if (w != null) world.grantAdvancement("summon_wither");
        Audio.playFile3D("mob/wither/spawn.ogg", 1.0f, 0.95f, 1.05f, Audio.CAT_HOSTILE, hx + 0.5, hy, hz + 0.5, 64f);
        return true;
    }

    private void damageHandStack(World world, Item.Stack[] arr, int slotIdx, Item.Stack st) {
        if (world.gameMode == 1 || Item.empty(st) || Item.maxDamage[st.id] <= 0) return;
        int unb = st.getEnchant("unbreaking");
        if (unb == 0 || rand.nextFloat() < 1f / (unb + 1)) {
            if (++st.damage >= Item.maxDamage[st.id]) {
                arr[slotIdx] = null;
                onSelectChanged();
            }
        }
    }

    private boolean interactRespawnAnchor(World world, Entities entities, World.RayHit hit) {
        if (hit == null || hit.block != Block.RESPAWN_ANCHOR || world.gameMode == 3) return false;
        Item.Stack[] arr = null;
        int slotIdx = 0;
        if (!Item.empty(inv[selected])) { arr = inv; slotIdx = selected; }
        else if (!Item.empty(offhand[0])) { arr = offhand; slotIdx = 0; }
        int charges = world.getMeta(hit.x, hit.y, hit.z) & 7;
        if (arr != null && arr[slotIdx].id == Block.GLOWSTONE && charges < 4) {
            world.setBlock(hit.x, hit.y, hit.z, Block.RESPAWN_ANCHOR, charges + 1, true);
            if (charges == 3) world.grantAdvancement("charge_respawn_anchor");
            Audio.place3D(Block.GLOWSTONE, hit.x + 0.5, hit.y + 0.5, hit.z + 0.5);
            if (world.gameMode != 1 && --arr[slotIdx].count <= 0) { arr[slotIdx] = null; onSelectChanged(); }
            swing(); placeCooldown = 5;
            return true;
        }
        if (charges > 0) {
            if (world.dimension == 1) {
                world.hasAnchorSpawn = true;
                world.anchorSpawnX = hit.x; world.anchorSpawnY = hit.y; world.anchorSpawnZ = hit.z;
                pendingBedWarning = "Точка возрождения установлена";
                Audio.portalTravel();
            } else {
                world.setBlock(hit.x, hit.y, hit.z, Block.AIR, 0, true);
                if (entities != null) entities.spawnExplosion(world, hit.x + 0.5, hit.y + 0.5, hit.z + 0.5, 5.0f, this, true);
            }
            swing(); placeCooldown = 5;
            return true;
        }
        return false;
    }

    private boolean interactCauldron(World world, World.RayHit hit) {
        if (hit == null || hit.block != Block.CAULDRON || world.gameMode == 2 || world.gameMode == 3) return false;
        Item.Stack[] arr = null;
        int slotIdx = 0;
        if (!Item.empty(inv[selected])) { arr = inv; slotIdx = selected; }
        else if (!Item.empty(offhand[0])) { arr = offhand; slotIdx = 0; }
        if (arr == null) return false;
        Item.Stack st = arr[slotIdx];
        int m = world.getMeta(hit.x, hit.y, hit.z);
        int lvl = m & 3, fill = (m >> 2) & 3;
        double cx = hit.x + 0.5, cy = hit.y + 0.5, cz = hit.z + 0.5;
        if (st.id == Item.WATER_BUCKET) {
            world.setBlock(hit.x, hit.y, hit.z, Block.CAULDRON, 3, true);
            if (world.gameMode != 1) { arr[slotIdx] = new Item.Stack(Item.BUCKET, 1); onSelectChanged(); }
            Audio.bucketEmptyWater(cx, cy, cz);
            swing(); placeCooldown = 5;
            return true;
        }
        if (st.id == Item.LAVA_BUCKET) {
            world.setBlock(hit.x, hit.y, hit.z, Block.CAULDRON, (2 << 2) | 3, true);
            if (world.gameMode != 1) { arr[slotIdx] = new Item.Stack(Item.BUCKET, 1); onSelectChanged(); }
            Audio.bucketEmptyLava(cx, cy, cz);
            swing(); placeCooldown = 5;
            return true;
        }
        if (st.id == Item.POWDER_SNOW_BUCKET) {
            world.setBlock(hit.x, hit.y, hit.z, Block.CAULDRON, (3 << 2) | 3, true);
            if (world.gameMode != 1) { arr[slotIdx] = new Item.Stack(Item.BUCKET, 1); onSelectChanged(); }
            Audio.place3D(Block.POWDER_SNOW, cx, cy, cz);
            swing(); placeCooldown = 5;
            return true;
        }
        if (st.id == Item.BUCKET && lvl == 3) {
            int filled = fill == 2 ? Item.LAVA_BUCKET : (fill == 3 ? Item.POWDER_SNOW_BUCKET : Item.WATER_BUCKET);
            Item.Stack out = new Item.Stack(filled, 1);
            if (world.gameMode != 1) {
                if (st.count == 1) arr[slotIdx] = out;
                else if (addItem(out)) st.count--;
                else return false;
                onSelectChanged();
            }
            world.setBlock(hit.x, hit.y, hit.z, Block.CAULDRON, 0, true);
            if (fill == 2) Audio.bucketFillLava(cx, cy, cz);
            else if (fill == 3) Audio.breakBlock3D(Block.POWDER_SNOW, cx, cy, cz);
            else Audio.bucketFillWater(cx, cy, cz);
            swing(); placeCooldown = 5;
            return true;
        }
        if (st.id == Item.WATER_BOTTLE && (lvl == 0 || (fill <= 1 && lvl < 3))) {
            world.setBlock(hit.x, hit.y, hit.z, Block.CAULDRON, lvl + 1, true);
            if (world.gameMode != 1) { arr[slotIdx] = new Item.Stack(Item.GLASS_BOTTLE, 1); onSelectChanged(); }
            Audio.bucketFillWater(cx, cy, cz);
            swing(); placeCooldown = 5;
            return true;
        }
        if (st.id == Item.GLASS_BOTTLE && lvl > 0 && fill <= 1) {
            Item.Stack out = new Item.Stack(Item.WATER_BOTTLE, 1);
            if (world.gameMode != 1) {
                if (st.count == 1) arr[slotIdx] = out;
                else if (addItem(out)) st.count--;
                else return false;
                onSelectChanged();
            }
            world.setBlock(hit.x, hit.y, hit.z, Block.CAULDRON, lvl - 1, true);
            Audio.bucketFillWater(cx, cy, cz);
            swing(); placeCooldown = 5;
            return true;
        }
        return false;
    }

    public void pickBlock(World world, World.RayHit hit) {
        if (hit == null) return;
        int id = hit.block == Block.LIT_FURNACE ? Block.FURNACE : hit.block;
        if (!Item.exists[id]) return;
        for (int i = 0; i < 9; i++) if (!Item.empty(inv[i]) && inv[i].id == id) { selectSlot(i); return; }
        if (world.gameMode == 1) { inv[selected] = new Item.Stack(id, 1); onSelectChanged(); }
    }
}
