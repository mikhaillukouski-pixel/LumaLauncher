package javacraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Manages all 78 Minecraft 1.21.1 mobs, projectiles, falling blocks, dropped items, and 3D particles. */
public final class Entities {
    public static final int MOB_PIG = MobRegistry.PIG, MOB_COW = MobRegistry.COW, MOB_SHEEP = MobRegistry.SHEEP, MOB_CHICKEN = MobRegistry.CHICKEN;
    public static final int MOB_ZOMBIE = MobRegistry.ZOMBIE, MOB_SKELETON = MobRegistry.SKELETON, MOB_CREEPER = MobRegistry.CREEPER, MOB_SPIDER = MobRegistry.SPIDER;
    public static final int MOB_VILLAGER = MobRegistry.VILLAGER, MOB_ZOMBIE_VILLAGER = MobRegistry.ZOMBIE_VILLAGER;
    public static final int MOB_HUSK = MobRegistry.HUSK, MOB_DROWNED = MobRegistry.DROWNED, MOB_STRAY = MobRegistry.STRAY, MOB_BOGGED = MobRegistry.BOGGED, MOB_PHANTOM = MobRegistry.PHANTOM;
    public static final int MOB_WITCH = MobRegistry.WITCH, MOB_SLIME = MobRegistry.SLIME, MOB_SILVERFISH = MobRegistry.SILVERFISH;
    public static final int MOB_GUARDIAN = MobRegistry.GUARDIAN, MOB_ELDER_GUARDIAN = MobRegistry.ELDER_GUARDIAN, MOB_BREEZE = MobRegistry.BREEZE;
    public static final int MOB_PILLAGER = MobRegistry.PILLAGER, MOB_VINDICATOR = MobRegistry.VINDICATOR, MOB_EVOKER = MobRegistry.EVOKER, MOB_VEX = MobRegistry.VEX, MOB_RAVAGER = MobRegistry.RAVAGER;
    public static final int MOB_ENDER_DRAGON = MobRegistry.ENDER_DRAGON, MOB_WITHER = MobRegistry.WITHER, MOB_WARDEN = MobRegistry.WARDEN;
    public static final int MOB_CAVE_SPIDER = MobRegistry.CAVE_SPIDER, MOB_WOLF = MobRegistry.WOLF, MOB_BEE = MobRegistry.BEE, MOB_IRON_GOLEM = MobRegistry.IRON_GOLEM;
    public static final int MOB_POLAR_BEAR = MobRegistry.POLAR_BEAR, MOB_PANDA = MobRegistry.PANDA, MOB_LLAMA = MobRegistry.LLAMA, MOB_TRADER_LLAMA = MobRegistry.TRADER_LLAMA;
    public static final int MOB_DOLPHIN = MobRegistry.DOLPHIN, MOB_GOAT = MobRegistry.GOAT;
    public static final int MOB_ZOMBIFIED_PIGLIN = MobRegistry.ZOMBIFIED_PIGLIN, MOB_PIGLIN = MobRegistry.PIGLIN, MOB_PIGLIN_BRUTE = MobRegistry.PIGLIN_BRUTE;
    public static final int MOB_HOGLIN = MobRegistry.HOGLIN, MOB_ZOGLIN = MobRegistry.ZOGLIN, MOB_GHAST = MobRegistry.GHAST, MOB_BLAZE = MobRegistry.BLAZE;
    public static final int MOB_WITHER_SKELETON = MobRegistry.WITHER_SKELETON, MOB_MAGMA_CUBE = MobRegistry.MAGMA_CUBE, MOB_STRIDER = MobRegistry.STRIDER;
    public static final int MOB_ENDERMAN = MobRegistry.ENDERMAN, MOB_SHULKER = MobRegistry.SHULKER, MOB_ENDERMITE = MobRegistry.ENDERMITE;
    public static final int MOB_MOOSHROOM = MobRegistry.MOOSHROOM, MOB_RABBIT = MobRegistry.RABBIT, MOB_HORSE = MobRegistry.HORSE, MOB_DONKEY = MobRegistry.DONKEY, MOB_MULE = MobRegistry.MULE, MOB_CAMEL = MobRegistry.CAMEL;
    public static final int MOB_CAT = MobRegistry.CAT, MOB_OCELOT = MobRegistry.OCELOT, MOB_PARROT = MobRegistry.PARROT, MOB_FOX = MobRegistry.FOX;
    public static final int MOB_ARMADILLO = MobRegistry.ARMADILLO, MOB_SNIFFER = MobRegistry.SNIFFER, MOB_SNOW_GOLEM = MobRegistry.SNOW_GOLEM;
    public static final int MOB_TURTLE = MobRegistry.TURTLE, MOB_AXOLOTL = MobRegistry.AXOLOTL, MOB_FROG = MobRegistry.FROG, MOB_TADPOLE = MobRegistry.TADPOLE;
    public static final int MOB_COD = MobRegistry.COD, MOB_SALMON = MobRegistry.SALMON, MOB_TROPICAL_FISH = MobRegistry.TROPICAL_FISH, MOB_PUFFERFISH = MobRegistry.PUFFERFISH;
    public static final int MOB_SQUID = MobRegistry.SQUID, MOB_GLOW_SQUID = MobRegistry.GLOW_SQUID, MOB_ALLAY = MobRegistry.ALLAY, MOB_BAT = MobRegistry.BAT, MOB_WANDERING_TRADER = MobRegistry.WANDERING_TRADER;
    public static final int MOB_COUNT = MobRegistry.COUNT;
    public static final String[] MOB_NAMES = MobRegistry.allNamesRu();

    public static final class LightningBolt {
        public final double x, y, z;
        public int ticks = 8;
        public final long seed;

        public LightningBolt(double x, double y, double z, long seed) {
            this.x = x; this.y = y; this.z = z; this.seed = seed;
        }
    }

    public static final class XpOrb {
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public int value, age, pickupDelay;

        XpOrb(double x, double y, double z, int value, int delay) {
            this.x = this.prevX = x; this.y = this.prevY = y; this.z = this.prevZ = z;
            this.value = Math.max(1, value);
            this.pickupDelay = delay;
        }
    }

    public static final class Drop {
        public long netId = 0;
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public Item.Stack stack;
        boolean allayDelivery;
        public float age;
        public int pickupDelay;

        Drop(double x, double y, double z, Item.Stack s, int delay) {
            this.x = this.prevX = x; this.y = this.prevY = y; this.z = this.prevZ = z;
            this.stack = s;
            this.pickupDelay = delay;
        }
    }

    public static final class Mob {
        public final int type;
        Mob axolotlTarget;
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public float yaw, prevYaw, pitch, walkAnim, prevWalkAnim, walkSpeed, prevWalkSpeed;
        public float wingPhase, prevWingPhase, headPitch;
        public float headYaw, prevHeadYaw, prevHeadPitch, attackAnim, prevAttackAnim;
        public float sitAmount, prevSitAmount, squish, prevSquish;
        public int ageTicks;
        public float health, maxHealth;
        public float hw, height;
        public int hurtTimer, attackCooldown, aiTimer, fuseTimer, panicTimer, fireTicks, fireDmgTick, ambientTimer, lavaTimer = 10;
        public float lastDamage;
        public float targetYaw;
        public boolean moving, onGround, inWater, hostile, burning;

        // Extended 1.21.1 mob states
        public int variant, size = 1, woolColor, collarColor = 14;
        public boolean tamed, sitting, saddled, riderPlayer, sheared, charged, stateFlag, hasChest, beamActive, noClip, persistent, raidMob, raidCaptain;
        public int armorItem, armorHp, carryBlock, carryItem;
        public String customName;
        public int aggroTimer, specialTimer, laserTimer, invulnTicks, anger, sniffTimer, burrowTimer, lifeTicks, dashTimer, air = 300;
        public double angerTargetX, angerTargetY, angerTargetZ;
        public int breedCooldown, loveTicks, eggTimer, shedTimer, zombifyTicks, barterTicks, barterGold;
        public int puffStage, puffTimer, deathTime, lastPlayerHurtTicks, freezeTicks, idleNoHurtTicks;
        public float customScale = 1.0f;
        public final HashMap<String, int[]> effects = new HashMap<>(); // id -> {ticks, amp0}
        public final HashSet<String> tags = new HashSet<>();
        public Mob parentBoss, mobTarget;
        public boolean leashed;
        public int regenTicks;

        // Ender Dragon 1.21.1 multi-phase flight & ring-buffer trail state
        public int dragonPhase, dragonPhaseTimer = 180, dragonDir = 1, dragonCycle;
        public double dragonWpX, dragonWpY, dragonWpZ;
        public float dragonRoll, prevDragonRoll, dragonPitch, prevDragonPitch, dragonPerch, prevDragonPerch;
        public final float[] dragonRingYaw = new float[64];
        public final float[] dragonRingY = new float[64];
        public int dragonRingPtr;
        public boolean dragonRingInit;
        public EndCrystal linkedCrystal;

        // Villager / Wandering Trader / Zombie Villager state
        public int profession, villagerBiome, villagerLevel = 1, villagerXp = 0;
        public boolean tradesLocked, curedDiscount, sleeping;
        public int headShakeTimer, nodTimer, restockCount, lastRestockDay, weaknessTicks, curingTicks, doorBreakTick, jobScanTick;
        public int jobX = Integer.MIN_VALUE, jobY, jobZ, homeX = Integer.MIN_VALUE, homeY, homeZ;
        public List<VillagerTrades.TradeOffer> offers;

        public Mob(int type, double x, double y, double z) {
            this.type = type;
            this.x = this.prevX = x; this.y = this.prevY = y; this.z = this.prevZ = z;
            MobRegistry.Spec sp = MobRegistry.get(type);
            this.hostile = sp.hostileDefault;
            this.maxHealth = sp.maxHealth;
            this.health = sp.maxHealth;
            this.hw = sp.hw;
            this.height = sp.height;
            this.ambientTimer = 80 + (int) (Math.random() * 200);
            this.homeX = (int) Math.floor(x);
            this.homeY = (int) Math.floor(y);
            this.homeZ = (int) Math.floor(z);
            if (type == MOB_SLIME || type == MOB_MAGMA_CUBE) {
                setSlimeSize(4);
            } else if (type == MOB_VEX) {
                this.lifeTicks = 600 + (int) (Math.random() * 1200);
                this.noClip = true;
            } else if (type == MOB_ENDERMITE) {
                this.lifeTicks = 2400;
            } else if (type == MOB_CHICKEN) {
                this.eggTimer = 6000 + (int) (Math.random() * 6000);
            } else if (type == MOB_ARMADILLO) {
                this.shedTimer = 6000 + (int) (Math.random() * 6000);
            } else if (type == MOB_TADPOLE) {
                this.specialTimer = 2400;
            } else if (type == MOB_VILLAGER) {
                this.homeX = Integer.MIN_VALUE;
            } else if (type == MOB_ENDER_DRAGON) {
                this.noClip = true;
                this.persistent = true;
            }
        }

        public void setSlimeSize(int sz) {
            this.size = sz;
            this.maxHealth = sz == 4 ? 16f : (sz == 2 ? 4f : 1f);
            this.health = this.maxHealth;
            this.hw = 0.255f * sz;
            this.height = 0.51f * sz;
        }

        public boolean alive() { return health > 0f && deathTime == 0; }

        public void assignProfession(int prof, Random r) {
            this.profession = prof;
            this.villagerLevel = 1;
            this.villagerXp = 0;
            if (prof >= VillagerTrades.PROF_FARMER) {
                this.offers = new ArrayList<>();
                VillagerTrades.unlockTierOffers(this.offers, prof, 1, r);
            } else {
                this.offers = null;
            }
        }

        public boolean addVillagerXp(int xp, Random r) {
            if (type == MOB_WANDERING_TRADER) return false;
            if (profession < VillagerTrades.PROF_FARMER) return false;
            villagerXp += xp;
            int newLvl = VillagerTrades.levelForXp(villagerXp);
            if (newLvl > villagerLevel) {
                while (villagerLevel < newLvl) {
                    villagerLevel++;
                    if (offers == null) offers = new ArrayList<>();
                    VillagerTrades.unlockTierOffers(offers, profession, villagerLevel, r);
                }
                regenTicks = 200;
                health = Math.min(maxHealth, health + 4f);
                return true;
            }
            return false;
        }

        public void copyVillagerDataFrom(Mob src) {
            this.profession = src.profession;
            this.villagerBiome = src.villagerBiome;
            this.villagerLevel = src.villagerLevel;
            this.villagerXp = src.villagerXp;
            this.tradesLocked = src.tradesLocked;
            this.curedDiscount = src.curedDiscount;
            this.jobX = src.jobX; this.jobY = src.jobY; this.jobZ = src.jobZ;
            this.homeX = src.homeX; this.homeY = src.homeY; this.homeZ = src.homeZ;
            this.offers = src.offers;
        }
    }

    public static final class Particle {
        public float x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public float size, age, life;
        public int color, kind;
        public boolean gravity;
        public float u0, v0, u1, v1;
        public boolean textured, critSprite, fullBright;

        Particle(float x, float y, float z, float vx, float vy, float vz, float size, float life, int color, boolean grav) {
            this(x, y, z, vx, vy, vz, size, life, color, grav, ParticleArt.P_BLOCK, false);
        }

        Particle(float x, float y, float z, float vx, float vy, float vz, float size, float life, int color, boolean grav, int kind, boolean fullBright) {
            this.x = this.prevX = x; this.y = this.prevY = y; this.z = this.prevZ = z;
            this.vx = vx; this.vy = vy; this.vz = vz;
            this.size = size; this.life = life; this.color = color; this.gravity = grav;
            this.kind = kind; this.fullBright = fullBright;
        }
    }

    public static final class Arrow {
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public float yaw, pitch, damage;
        int phantomKills;
        java.util.Set<Integer> crossbowKills;
        public boolean fromPlayer, stuck, flame, crit, fromCrossbow;
        public int age, stuckTicks, arrowEffect, punchLvl, pierceLeft; // 0=normal, 1=poison, 2=slowness, 3=spectral
        public HashSet<Mob> hitMobs;

        Arrow(double x, double y, double z, double vx, double vy, double vz, float dmg, boolean fromPlayer, int effect) {
            this.x = this.prevX = x; this.y = this.prevY = y; this.z = this.prevZ = z;
            this.vx = vx; this.vy = vy; this.vz = vz;
            this.damage = dmg; this.fromPlayer = fromPlayer; this.arrowEffect = effect;
            updateAngles();
        }

        void updateAngles() {
            double h = Math.hypot(vx, vz);
            if (h > 1e-5 || Math.abs(vy) > 1e-5) {
                yaw = (float) Math.atan2(vx, vz);
                pitch = (float) Math.atan2(vy, h);
            }
        }
    }

    public static final class Projectile {
        public int kind;
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public float yaw, pitch, dmg;
        public boolean fromPlayer, ownedByPlayer;
        boolean reflectedWind;
        public Mob owner, targetMob;
        public int age, stuckTicks, loyaltyLvl;
        public boolean stuck, returning, dealtDamage;
        public Item.Stack tridentStack;

        Projectile(int kind, double x, double y, double z, double vx, double vy, double vz, float dmg, boolean fromPlayer, Mob owner) {
            this.kind = kind;
            this.x = this.prevX = x; this.y = this.prevY = y; this.z = this.prevZ = z;
            this.vx = vx; this.vy = vy; this.vz = vz;
            this.dmg = dmg; this.fromPlayer = fromPlayer; this.ownedByPlayer = fromPlayer; this.owner = owner;
            updateAngles();
        }

        void updateAngles() {
            double h = Math.hypot(vx, vz);
            if (h > 1e-5 || Math.abs(vy) > 1e-5) {
                yaw = (float) Math.atan2(vx, vz);
                pitch = (float) Math.atan2(vy, h);
            }
        }
    }

    private static boolean isFragileLandingBlock(int b) {
        return b == Block.TORCH || b == Block.REDSTONE_TORCH || b == Block.REDSTONE_TORCH_OFF
                || b == Block.REDSTONE_WIRE || b == Block.RAIL
                || b == Block.SHORT_GRASS || b == Block.TALL_GRASS || b == Block.FERN
                || b == Block.DANDELION || b == Block.POPPY || b == Block.OXEYE_DAISY || b == Block.CORNFLOWER
                || b == Block.PINK_PETALS || b == Block.DEAD_BUSH || b == Block.SNOW_LAYER || b == Block.SWEET_BERRY_BUSH
                || b == Block.SUGAR_CANE || b == Block.OAK_SAPLING;
    }

    public static final class FallingBlock {
        public final int blockId, meta, bx, bz;
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz, fallDistance;
        public int age;

        public int dripLength=1;

        FallingBlock(int blockId, int meta, int bx, int by, int bz) {
            this.blockId = blockId;
            this.meta = meta;
            this.bx = bx; this.bz = bz;
            this.x = this.prevX = bx + 0.5;
            this.y = this.prevY = by;
            this.z = this.prevZ = bz + 0.5;
            this.vx = this.vy = this.vz = 0.0;
        }
    }

    public static final class ThrownPotion {
        public final int itemId;
        public final int potionKind; // 0=item, 1=harming, 2=poison, 3=slowness, 4=weakness
        public final int potionDurSec, potionAmp;
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public int age;

        ThrownPotion(int itemId, int potionKind, double x, double y, double z, double vx, double vy, double vz) {
            this(itemId, potionKind, 0, 0, x, y, z, vx, vy, vz);
        }

        ThrownPotion(int itemId, int potionKind, int potionDurSec, int potionAmp,
                     double x, double y, double z, double vx, double vy, double vz) {
            this.itemId = itemId;
            this.potionKind = potionKind;
            this.potionDurSec = potionDurSec;
            this.potionAmp = potionAmp;
            this.x = this.prevX = x; this.y = this.prevY = y; this.z = this.prevZ = z;
            this.vx = vx; this.vy = vy; this.vz = vz;
        }
    }

    public static final class EndCrystal {
        public double x, y, z;
        public float age;
        public boolean alive = true;

        public EndCrystal(double x, double y, double z) {
            this.x = x; this.y = y; this.z = z;
            this.age = (float) ((Math.abs(x * 7.1 + z * 11.3)) % 200.0);
        }
    }

    public static final class EyeOfEnder {
        public double x, y, z, prevX, prevY, prevZ;
        public final double startY, targetX, targetY, targetZ;
        public int age, maxAge = 75;
        public final boolean survive;

        public EyeOfEnder(double x, double y, double z, double tx, double ty, double tz, boolean survive) {
            this.x = this.prevX = x; this.y = this.prevY = this.startY = y; this.z = this.prevZ = z;
            this.targetX = tx; this.targetY = ty; this.targetZ = tz;
            this.survive = survive;
        }
    }

    public static final class PrimedTnt {
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public int fuse;

        public PrimedTnt(double x, double y, double z, int fuse, Random rand) {
            this.x = this.prevX = x; this.y = this.prevY = y; this.z = this.prevZ = z;
            double ang = rand.nextDouble() * Math.PI * 2.0;
            this.vx = Math.cos(ang) * 0.025;
            this.vy = 0.20;
            this.vz = Math.sin(ang) * 0.025;
            this.fuse = fuse;
        }
    }

    public int lastReelDamage = 0;

    public static final class FishingBobber {
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public boolean inWater, biting, castOffhand;
        public int waitTicks, biteTicks, lureLvl, luckLvl, age, fishApproachTicks;
        public Mob hookedMob;
        public double fishX, fishY, fishZ, fishAngle;

        FishingBobber(double x, double y, double z, double vx, double vy, double vz, int lureLvl, int luckLvl, boolean castOffhand, Random r) {
            this.x = this.prevX = x; this.y = this.prevY = y; this.z = this.prevZ = z;
            this.vx = vx; this.vy = vy; this.vz = vz;
            this.lureLvl = lureLvl; this.luckLvl = luckLvl;
            this.castOffhand = castOffhand;
            this.fishApproachTicks = 0;
            this.waitTicks = Math.max(20, (100 + r.nextInt(501)) - lureLvl * 100);
        }
    }

    public static final class Minecart {
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public float yaw, prevYaw;
        public int itemId;
        public boolean riderIsPlayer;
        public int hurtTime;
        public float damage;
        public int fuelTicks, tntFuse = -1, soundTicks, soundCooldown;
        public double pushX, pushZ;

        Minecart(int itemId, double x, double y, double z) {
            this.itemId = itemId;
            this.x = this.prevX = x;
            this.y = this.prevY = y;
            this.z = this.prevZ = z;
        }
    }

    public static final class Boat {
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public float yaw, prevYaw, yawVel, paddlePhase, paddleL, paddleR, prevPaddleL, prevPaddleR, damage;
        public int itemId, hurtTime, paddleSoundTicks;
        public boolean riderIsPlayer, hasChest;
        Mob goat;
        public World.ChestData chestData;

        Boat(int itemId, double x, double y, double z, float yaw) {
            this.itemId = itemId;
            this.x = this.prevX = x;
            this.y = this.prevY = y;
            this.z = this.prevZ = z;
            this.yaw = this.prevYaw = yaw;
            this.hasChest = (Item.isChestBoat(itemId));
            if (this.hasChest) this.chestData = new World.ChestData();
        }
    }

    public static final String[] PAINTING_NAMES = {
            "alban", "aztec", "aztec2", "bomb", "kebab", "meditative", "plant", "wasteland",
            "courbet", "creebet", "pool", "sea", "sunset",
            "graham", "prairie_ride", "wanderer",
            "baroque", "bust", "earth", "fire", "humble", "match", "skull_and_roses", "stage", "void", "water", "wind", "wither",
            "changing", "fighters", "finding", "lowmist", "passage",
            "donkey_kong", "skeleton",
            "bouquet", "cavebird", "cotan", "endboss", "fern", "owlemons", "sunflowers", "tides",
            "backyard", "pond",
            "burning_skull", "orb", "pigscene", "pointer", "unpacked"
    };
    public static final int[] PAINTING_W = {
            1, 1, 1, 1, 1, 1, 1, 1,
            2, 2, 2, 2, 2,
            1, 1, 1,
            2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2,
            4, 4, 4, 4, 4,
            4, 4,
            3, 3, 3, 3, 3, 3, 3, 3,
            3, 3,
            4, 4, 4, 4, 4
    };
    public static final int[] PAINTING_H = {
            1, 1, 1, 1, 1, 1, 1, 1,
            1, 1, 1, 1, 1,
            2, 2, 2,
            2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2,
            2, 2, 2, 2, 2,
            3, 3,
            3, 3, 3, 3, 3, 3, 3, 3,
            4, 4,
            4, 4, 4, 4, 4
    };

    public static final class DecorEntity {
        public double x, y, z;
        public float yaw;
        public int itemId, nx, ny, nz, heldItemId, rot, variant;
        public int paintingId, width = 1, height = 1;
        public final Item.Stack[] armor = new Item.Stack[4];
        public Item.Stack heldStack;

        DecorEntity(int itemId, double x, double y, double z, float yaw, int nx, int ny, int nz) {
            this.itemId = itemId;
            this.x = x; this.y = y; this.z = z;
            this.yaw = yaw;
            this.nx = nx; this.ny = ny; this.nz = nz;
        }
    }

    public static final class FireworkRocket {
        public double x, y, z, prevX, prevY, prevZ, vx, vy, vz;
        public int age, maxAge, color1, color2, stars;
        public boolean attached;
        public boolean horizontal;

        FireworkRocket(double x, double y, double z, double vx, double vy, double vz, int maxAge, int c1, int c2, boolean horizontal) {
            this.x = this.prevX = x;
            this.y = this.prevY = y;
            this.z = this.prevZ = z;
            this.vx = vx; this.vy = vy; this.vz = vz;
            this.maxAge = maxAge;
            this.color1 = c1; this.color2 = c2;
            this.horizontal = horizontal;
        }
    }

    public FishingBobber activeBobber;
    public boolean raidActive;
    public double raidCenterX, raidCenterY, raidCenterZ;
    public int raidLevel = 1, raidWave, raidTotalWaves, raidWaveDelay, raidResultTimer, raidResultState;
    public float raidWaveMaxHp = 100f, raidCurHp;
    public int raidAliveCount, heroGiftTimer;
    public final List<Minecart> minecarts = new ArrayList<>();
    public final List<Boat> boats = new ArrayList<>();
    public final List<DecorEntity> decors = new ArrayList<>();
    public final List<FireworkRocket> fireworks = new ArrayList<>();
    public final List<Drop> drops = new ArrayList<>();
    public final List<Mob> mobs = new ArrayList<>();
    public final List<Particle> particles = new ArrayList<>();
    public final List<Arrow> arrows = new ArrayList<>();
    public final List<FallingBlock> fallingBlocks = new ArrayList<>();
    public final List<ThrownPotion> potions = new ArrayList<>();
    public final List<Projectile> projectiles = new ArrayList<>();
    public final List<EndCrystal> endCrystals = new ArrayList<>();
    public final List<EyeOfEnder> enderEyes = new ArrayList<>();
    public final List<PrimedTnt> primedTnts = new ArrayList<>();
    public final List<LightningBolt> lightningBolts = new ArrayList<>();
    public final List<XpOrb> xpOrbs = new ArrayList<>();
    final Random rand = new Random();
    World curWorld;
    private int spawnTicker;
    private boolean iteratingMobs;
    private final List<Mob> deferredMobAdds = new ArrayList<>();

    private void addMobSafe(Mob m) {
        if (iteratingMobs) deferredMobAdds.add(m);
        else mobs.add(m);
    }

    private void flushDeferredMobs() {
        mobs.removeIf(mob -> mob.health <= 0 && mob.deathTime <= 0);
        if (!deferredMobAdds.isEmpty()) {
            mobs.addAll(deferredMobAdds);
            deferredMobAdds.clear();
        }
    }

    public void clear() {
        drops.clear();
        mobs.clear();
        deferredMobAdds.clear();
        iteratingMobs = false;
        particles.clear();
        arrows.clear();
        fallingBlocks.clear();
        potions.clear();
        projectiles.clear();
        endCrystals.clear();
        enderEyes.clear();
        primedTnts.clear();
        minecarts.clear();
        boats.clear();
        decors.clear();
        fireworks.clear();
        lightningBolts.clear();
        xpOrbs.clear();
        raidActive = false;
        raidResultTimer = 0;
        raidResultState = 0;
        raidWave = 0;
    }

    public void spawnXpOrbs(double x, double y, double z, int totalXp) {
        int rem = Math.max(1, totalXp);
        while (rem > 0 && xpOrbs.size() < 512) {
            int val = (rem <= 2) ? rem : Math.max(1, Math.min(rem, 1 + rand.nextInt(Math.max(1, rem / 2 + 1))));
            rem -= val;
            XpOrb orb = new XpOrb(x, y, z, val, 12);
            orb.vx = (rand.nextDouble() - 0.5) * 0.22;
            orb.vy = 0.14 + rand.nextDouble() * 0.14;
            orb.vz = (rand.nextDouble() - 0.5) * 0.22;
            xpOrbs.add(orb);
        }
    }

    public EyeOfEnder spawnEyeOfEnder(double x, double y, double z, double tx, double ty, double tz) {
        EyeOfEnder e = new EyeOfEnder(x, y, z, tx, ty, tz, rand.nextFloat() < 0.80f);
        enderEyes.add(e);
        Audio.enderEyeLaunch(x, y, z);
        return e;
    }

    public PrimedTnt spawnPrimedTnt(double x, double y, double z, int fuse) {
        PrimedTnt t = new PrimedTnt(x, y, z, fuse, rand);
        primedTnts.add(t);
        Audio.tntFuse(x, y, z);
        return t;
    }

    public void spawnEndCrystalsForEnd() {
        endCrystals.clear();
        int[][] pillars = WorldGen.endPillars();
        for (int[] pil : pillars) {
            endCrystals.add(new EndCrystal(pil[0] + 0.5, pil[3] + 2.0, pil[1] + 0.5));
        }
    }

    public EndCrystal raycastEndCrystal(double ox, double oy, double oz, double dx, double dy, double dz, double maxDist) {
        EndCrystal best = null;
        double bestT = maxDist;
        for (EndCrystal ec : endCrystals) {
            if (!ec.alive) continue;
            double cx = ec.x - ox, cy = (ec.y + 0.9) - oy, cz = ec.z - oz;
            double proj = cx * dx + cy * dy + cz * dz;
            if (proj < 0 || proj > bestT) continue;
            double d2 = (cx * cx + cy * cy + cz * cz) - proj * proj;
            if (d2 <= 1.15 * 1.15) {
                bestT = proj;
                best = ec;
            }
        }
        return best;
    }

    public void destroyEndCrystal(World world, EndCrystal c, Player p) {
        if (c == null || !c.alive) return;
        c.alive = false;
        endCrystals.remove(c);
        spawnExplosion(world, c.x, c.y + 0.5, c.z, 4.5f, p, false);
        spawnSparkles(c.x, c.y + 0.9, c.z, 0xFFFF55FF, 22);
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (m.type == MOB_ENDER_DRAGON && m.alive() && m.linkedCrystal == c) {
                m.linkedCrystal = null;
                hurtMob(m, 10f, 0, 0, 0, p, true, false, false);
            }
        }
    }

    public Mob spawnMob(int type, World world, double x, double y, double z) {
        if (type == MOB_VILLAGER) {
            int vb = world != null ? VillagerTrades.biomeOutfitFromWorldBiome(world.getBiome((int) Math.floor(x), (int) Math.floor(z))) : 0;
            int prof = (rand.nextFloat() < 0.12f) ? VillagerTrades.PROF_NITWIT : VillagerTrades.PROF_NONE;
            return spawnVillager(x, y, z, prof, vb, Integer.MIN_VALUE, 0, 0);
        }
        if (type == MOB_ZOMBIE_VILLAGER) {
            int vb = world != null ? VillagerTrades.biomeOutfitFromWorldBiome(world.getBiome((int) Math.floor(x), (int) Math.floor(z))) : 0;
            return spawnZombieVillager(x, y, z, VillagerTrades.PROF_FARMER + rand.nextInt(10), vb);
        }
        Mob m = new Mob(type, x, y, z);
        MobAI.initSpawnVariant(this, world, m);
        addMobSafe(m);
        if (type == MOB_WANDERING_TRADER) {
            for (int i = 0; i < 2; i++) {
                Mob l = new Mob(MOB_TRADER_LLAMA, x + (i == 0 ? -1.4 : 1.4), y, z + 1.0);
                l.parentBoss = m;
                l.variant = rand.nextInt(4);
                addMobSafe(l);
            }
        }
        return m;
    }

    public Mob spawnVillager(double x, double y, double z, int prof, int vBiome, int jx, int jy, int jz) {
        Mob m = new Mob(MOB_VILLAGER, x, y, z);
        m.villagerBiome = Math.max(0, Math.min(VillagerTrades.BIOME_KEYS.length - 1, vBiome));
        if (prof >= VillagerTrades.PROF_FARMER) {
            m.assignProfession(prof, rand);
            m.jobX = jx; m.jobY = jy; m.jobZ = jz;
        } else {
            m.profession = prof;
        }
        addMobSafe(m);
        return m;
    }

    public Mob spawnZombieVillager(double x, double y, double z, int prof, int vBiome) {
        Mob m = new Mob(MOB_ZOMBIE_VILLAGER, x, y, z);
        m.villagerBiome = Math.max(0, Math.min(VillagerTrades.BIOME_KEYS.length - 1, vBiome));
        if (prof >= VillagerTrades.PROF_FARMER) m.assignProfession(prof, rand);
        else m.profession = prof;
        addMobSafe(m);
        return m;
    }

    public void throwPotion(int itemId, double x, double y, double z, double dx, double dy, double dz) {
        throwPotion(itemId, 0, x, y, z, dx, dy, dz);
    }

    public void throwPotion(int itemId, int potionKind, double x, double y, double z, double dx, double dy, double dz) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) return;
        potions.add(new ThrownPotion(itemId, potionKind, x, y, z, dx / len * 0.62, dy / len * 0.62 + 0.14, dz / len * 0.62));
        Audio.bowShoot(x, y, z);
    }

    public void throwPotion(int itemId, int potionDurSec, int potionAmp,
                            double x, double y, double z, double dx, double dy, double dz) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) return;
        potions.add(new ThrownPotion(itemId, 0, potionDurSec, potionAmp,
                x, y, z, dx / len * 0.62, dy / len * 0.62 + 0.14, dz / len * 0.62));
        Audio.bowShoot(x, y, z);
    }

    public void shootArrow(double x, double y, double z, double dx, double dy, double dz, double speed, float dmg, boolean fromPlayer) {
        shootArrowEffect(x, y, z, dx, dy, dz, speed, dmg, fromPlayer, 0);
    }

    public void shootArrowEffect(double x, double y, double z, double dx, double dy, double dz, double speed, float dmg, boolean fromPlayer, int effect) {
        shootArrowRet(x, y, z, dx, dy, dz, speed, dmg, fromPlayer, effect);
    }

    public Arrow shootArrowRet(double x, double y, double z, double dx, double dy, double dz, double speed, float dmg, boolean fromPlayer, int effect) {
        return shootArrowRet(x, y, z, dx, dy, dz, speed, dmg, fromPlayer, effect, true);
    }

    public Arrow shootArrowRet(double x, double y, double z, double dx, double dy, double dz, double speed, float dmg, boolean fromPlayer, int effect, boolean playBowSound) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) return null;
        Arrow ar = new Arrow(x, y, z, dx / len * speed, dy / len * speed, dz / len * speed, dmg, fromPlayer, effect);
        arrows.add(ar);
        if (playBowSound) Audio.bowShoot(x, y, z);
        return ar;
    }

    public void shootProjectile(int kind, double x, double y, double z, double dx, double dy, double dz, double speed, float dmg, boolean fromPlayer, Mob owner) {
        shootProjectileRet(kind, x, y, z, dx, dy, dz, speed, dmg, fromPlayer, owner);
    }

    public Projectile shootProjectileRet(int kind, double x, double y, double z, double dx, double dy, double dz, double speed, float dmg, boolean fromPlayer, Mob owner) {
        if (kind == MobRegistry.PROJ_ARROW || kind == MobRegistry.PROJ_POISON_ARROW
                || kind == MobRegistry.PROJ_SLOWNESS_ARROW || kind == MobRegistry.PROJ_SPECTRAL_ARROW) {
            shootArrowEffect(x, y, z, dx, dy, dz, speed, dmg, fromPlayer, kind);
            return null;
        }
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) return null;
        Projectile pr = new Projectile(kind, x, y, z, dx / len * speed, dy / len * speed, dz / len * speed, dmg, fromPlayer, owner);
        projectiles.add(pr);
        return pr;
    }

    public boolean toggleFishingBobber(World world, Player player, int lureLvl, int luckLvl) {
        return toggleFishingBobber(world, player, lureLvl, luckLvl, false);
    }

    public boolean toggleFishingBobber(World world, Player player, int lureLvl, int luckLvl, boolean offhand) {
        lastReelDamage = 0;
        if (activeBobber != null) {
            FishingBobber b = activeBobber;
            activeBobber = null;
            if (b.biting) {
                boolean open = isOpenWater(world, (int) Math.floor(b.x), (int) Math.floor(b.y), (int) Math.floor(b.z));
                int playerLuck = player.hasEffect("luck") ? (player.getEffectAmp("luck") + 1) : 0;
                int totalLuck = b.luckLvl + playerLuck - (player.hasEffect("unluck") ? 1 : 0);
                Item.Stack loot = rollFishingLoot(rand, totalLuck, open);
                if (!Item.empty(loot)) {
                    double dx = (player.x - b.x) * 0.10, dy = (player.y - b.y) * 0.10 + 0.25, dz = (player.z - b.z) * 0.10;
                    spawnDrop(b.x, b.y + 0.2, b.z, loot, dx, dy, dz, 2);
                }
                spawnXpOrbs(b.x, b.y + 0.2, b.z, 1 + rand.nextInt(6));
                Audio.splash(b.x, b.y, b.z);
                Audio.fishingRetrieve(player.x, player.y + 1.4, player.z);
                if (world!=null && !Item.empty(loot) && (loot.id==Item.COD || loot.id==Item.SALMON || loot.id==Item.PUFFERFISH || loot.id==Item.TROPICAL_FISH)) world.grantAdvancement("fishy_business");
                lastReelDamage = 1;
                return true;
            }
            if (b.hookedMob != null && b.hookedMob.alive() && mobs.contains(b.hookedMob)) {
                Mob hm = b.hookedMob;
                hm.vx += (player.x - hm.x) * 0.14;
                hm.vy += Math.max(0.18, (player.y - hm.y) * 0.12 + 0.28);
                hm.vz += (player.z - hm.z) * 0.14;
                Audio.fishingRetrieve(player.x, player.y + 1.4, player.z);
                lastReelDamage = 5;
                return true;
            }
            for (Drop d : drops) {
                double d2 = (d.x - b.x) * (d.x - b.x) + (d.y - b.y) * (d.y - b.y) + (d.z - b.z) * (d.z - b.z);
                if (d2 <= 1.44) {
                    d.vx = (player.x - d.x) * 0.12;
                    d.vy = (player.y - d.y) * 0.12 + 0.22;
                    d.vz = (player.z - d.z) * 0.12;
                }
            }
            Audio.fishingRetrieve(player.x, player.y + 1.4, player.z);
            boolean grounded = !b.inWater && world != null && Block.solid[world.getBlock((int) Math.floor(b.x), (int) Math.floor(b.y - 0.1), (int) Math.floor(b.z))];
            lastReelDamage = grounded ? 3 : (b.inWater ? 1 : 0);
            return lastReelDamage > 0;
        }
        org.joml.Vector3f d = player.lookDir();
        double sideSign = ((Settings.mainHand == 0) ? -1.0 : 1.0) * (offhand ? -1.0 : 1.0);
        double rx = Math.cos(player.yaw) * 0.24 * sideSign, rz = -Math.sin(player.yaw) * 0.24 * sideSign;
        activeBobber = new FishingBobber(player.x + d.x * 0.45 + rx, player.eyeY() - 0.1, player.z + d.z * 0.45 + rz,
                d.x * 0.68, d.y * 0.68 + 0.15, d.z * 0.68, lureLvl, luckLvl, offhand, rand);
        Audio.fishingCast(player.x, player.y + 1.4, player.z);
        return false;
    }

    public static boolean isOpenWater(World w, int bx, int by, int bz) {
        if (w == null) return false;
        for (int dy = -2; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int b = w.getBlock(bx + dx, by + dy, bz + dz);
                    if (dy <= 0 && !Block.hasWater(b)) return false;
                    if (dy == 1 && b != Block.AIR) return false;
                }
            }
        }
        return true;
    }

    public static Item.Stack rollFishingLoot(Random r, int luckLvl, boolean openWater) {
        double fishW = Math.max(0.10, 0.85 - Math.max(0, luckLvl) * 0.02);
        double treasW = openWater ? Math.max(0.0, 0.05 + Math.max(0, luckLvl) * 0.021) : 0.0;
        double junkW = Math.max(0.0, 1.0 - fishW - treasW);
        double roll = r.nextDouble() * (fishW + treasW + junkW);
        if (roll < fishW) {
            int f = r.nextInt(100);
            if (f < 60) return new Item.Stack(Item.COD, 1);
            if (f < 85) return new Item.Stack(Item.SALMON, 1);
            if (f < 98) return new Item.Stack(Item.PUFFERFISH, 1);
            return new Item.Stack(Item.TROPICAL_FISH, 1);
        }
        if (roll < fishW + treasW) {
            switch (r.nextInt(6)) {
                case 0: {
                    Item.Stack s = new Item.Stack(Item.BOW, 1);
                    for (Enchantments.Roll rl : Enchantments.rollEnchantments(r, Item.BOW, 22)) s.setEnchant(rl.id, rl.level);
                    return s;
                }
                case 1: {
                    Item.Stack s = new Item.Stack(Item.ENCHANTED_BOOK, 1);
                    for (Enchantments.Roll rl : Enchantments.rollEnchantments(r, Item.BOOK, 30)) s.setEnchant(rl.id, rl.level);
                    if (!s.hasEnchants()) s.setEnchant("mending", 1);
                    return s;
                }
                case 2: {
                    Item.Stack s = new Item.Stack(Item.FISHING_ROD, 1);
                    for (Enchantments.Roll rl : Enchantments.rollEnchantments(r, Item.FISHING_ROD, 22)) s.setEnchant(rl.id, rl.level);
                    return s;
                }
                case 3: return new Item.Stack(Item.NAME_TAG, 1);
                case 4: return new Item.Stack(Item.NAUTILUS_SHELL, 1);
                default: return new Item.Stack(Item.SADDLE, 1);
            }
        }
        int[] junk = {Block.LILY_PAD, Item.BOWL, Item.LEATHER, Item.armor(0, Item.AS_BOOTS), Item.ROTTEN_FLESH,
                Item.STICK, Item.STRING, Item.WATER_BOTTLE, Item.BONE, Item.INK_SAC};
        return new Item.Stack(junk[r.nextInt(junk.length)], 1);
    }

    public boolean deflectProjectile(Player player) {
        org.joml.Vector3f dir = player.lookDir();
        double ox = player.x, oy = player.eyeY(), oz = player.z;
        for (int i = 0; i < projectiles.size(); i++) {
            Projectile pr = projectiles.get(i);
            if (pr.kind != MobRegistry.PROJ_FIREBALL && pr.kind != MobRegistry.PROJ_SHULKER_BULLET && pr.kind != MobRegistry.PROJ_WIND_CHARGE) continue;
            double px = pr.x - ox, py = pr.y - oy, pz = pr.z - oz;
            double d = Math.sqrt(px * px + py * py + pz * pz);
            if (d > 4.6) continue;
            double dot = (px * dir.x + py * dir.y + pz * dir.z) / Math.max(0.01, d);
            if (dot > 0.72) {
                if (pr.kind == MobRegistry.PROJ_FIREBALL || pr.kind==MobRegistry.PROJ_WIND_CHARGE) {
                    pr.reflectedWind=pr.kind==MobRegistry.PROJ_WIND_CHARGE && pr.owner!=null && pr.owner.type==MOB_BREEZE;
                    pr.vx = dir.x * 1.45; pr.vy = dir.y * 1.45; pr.vz = dir.z * 1.45;
                    pr.fromPlayer = true;
                    pr.owner = null;
                    pr.dmg = 1000f;
                    pr.updateAngles();
                    Audio.playerAttack(false, pr.x, pr.y, pr.z);
                } else {
                    Audio.playGroup3D("entity/shulker_bullet/hit", 0.7f, 0.9f, 1.1f, Audio.CAT_HOSTILE, pr.x, pr.y, pr.z, 18f);
                    spawnSparkles(pr.x, pr.y, pr.z, 0xFFDD88FF, 6);
                    projectiles.remove(i);
                }
                return true;
            }
        }
        return false;
    }

    public void emitVibration(double x, double y, double z, int level) {
        if (curWorld != null) curWorld.triggerNearbySculkSensors(x, y, z, this, level);
        for (Mob m : mobs) {
            if (m.type == MOB_WARDEN && m.alive()) {
                double d2 = (m.x - x) * (m.x - x) + (m.y - y) * (m.y - y) + (m.z - z) * (m.z - z);
                if (d2 <= 16.0 * 16.0) {
                    m.anger = Math.min(150, m.anger + 35 * Math.max(1, level));
                    m.angerTargetX = x; m.angerTargetY = y; m.angerTargetZ = z;
                    m.burrowTimer = 0;
                    if (m.anger < 80) Audio.playGroup3D("mob/warden/listening_", 0.85f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 1.8, m.z, 32f);
                }
            }
        }
    }

    public void spawnSparkles(double x, double y, double z, int color, int count) {
        int kind = (color == 0xFFFF4466 || color == 0xFFFF5577 || color == 0xFFFF4488) ? ParticleArt.P_HEART
                : ((color == 0xFFFF8820 || color == 0xFFFF6600) ? ParticleArt.P_FLAME : ParticleArt.P_SPARKLE);
        spawnStyledParticles(kind, x, y, z, color, count, 0.11f, true);
    }

    public void spawnStyledParticles(int kind, double x, double y, double z, int color, int count, float sizeBase, boolean fullBright) {
        for (int i = 0; i < count; i++) {
            float vx = (rand.nextFloat() - 0.5f) * 0.15f;
            float vy = (kind == ParticleArt.P_SMOKE || kind == ParticleArt.P_FLAME ? 0.03f : 0.04f) + rand.nextFloat() * 0.10f;
            float vz = (rand.nextFloat() - 0.5f) * 0.15f;
            particles.add(new Particle((float) x + (rand.nextFloat() - 0.5f) * 0.55f,
                    (float) y + rand.nextFloat() * 0.9f,
                    (float) z + (rand.nextFloat() - 0.5f) * 0.55f,
                    vx, vy, vz, sizeBase + rand.nextFloat() * (sizeBase * 0.55f), 0.55f + rand.nextFloat() * 0.45f,
                    color, false, kind, fullBright));
        }
    }

    public void alertVillageBell(double bx, double by, double bz) {
        boolean resonated = false;
        for (Mob m : mobs) {
            double dist = Math.hypot(m.x - bx, m.z - bz);
            if (m.type == MOB_VILLAGER && dist < 42.0) {
                m.panicTimer = Math.max(m.panicTimer, 100);
                m.sleeping = false;
            } else if (m.alive() && dist <= 48.0 && (m.raidMob || m.type == MOB_PILLAGER
                    || m.type == MOB_VINDICATOR || m.type == MOB_EVOKER || m.type == MOB_RAVAGER || m.type == MOB_WITCH)) {
                m.effects.put("glowing", new int[]{60, 0});
                resonated = true;
            }
        }
        if (resonated || raidActive) Audio.bellResonate(bx, by, bz);
    }

    public void spawnFallingBlock(int blockId, int bx, int by, int bz) {
        spawnFallingBlock(blockId, 0, bx, by, bz);
    }

    public void spawnFallingBlock(int blockId, int meta, int bx, int by, int bz) {
        for (FallingBlock fb : fallingBlocks) {
            if (fb.bx == bx && fb.bz == bz && Math.abs(fb.y - by) < 0.35) return;
        }
        fallingBlocks.add(new FallingBlock(blockId, meta, bx, by, bz));
    }

    public void spawnItemParticles(double cx, double cy, double cz, int itemId, int count) {
        if (itemId <= 0 || itemId >= Item.MAX) return;
        int tex = Item.icon[itemId];
        float tu = Textures.u(tex), tv = Textures.v(tex);
        for (int i = 0; i < count; i++) {
            float vx = (rand.nextFloat() - 0.5f) * 0.14f;
            float vy = 0.04f + rand.nextFloat() * 0.10f;
            float vz = (rand.nextFloat() - 0.5f) * 0.14f;
            Particle p = new Particle((float) cx + (rand.nextFloat() - 0.5f) * 0.12f,
                    (float) cy + (rand.nextFloat() - 0.5f) * 0.08f,
                    (float) cz + (rand.nextFloat() - 0.5f) * 0.12f,
                    vx, vy, vz, 0.032f + rand.nextFloat() * 0.018f, 0.32f + rand.nextFloat() * 0.22f, 0xFFFFFFFF, true);
            float su = (2 + rand.nextInt(10)) / 16f, sv = (2 + rand.nextInt(10)) / 16f;
            p.u0 = tu + su * Textures.TS; p.v0 = tv + sv * Textures.TS;
            p.u1 = p.u0 + (3f / 16f) * Textures.TS; p.v1 = p.v0 + (3f / 16f) * Textures.TS;
            p.textured = true;
            particles.add(p);
        }
    }

    public void spawnDrop(double x, double y, double z, Item.Stack stack) {
        spawnDrop(x, y, z, stack, (rand.nextDouble() - 0.5) * 0.16, 0.18 + rand.nextDouble() * 0.08, (rand.nextDouble() - 0.5) * 0.16, 6);
    }

    public void spawnDrop(double x, double y, double z, Item.Stack stack, double vx, double vy, double vz, int delay) {
        if (Item.empty(stack)) return;
        Drop d = new Drop(x, y, z, stack.copy(), delay);
        d.vx = vx; d.vy = vy; d.vz = vz;
        if (curWorld != null && curWorld.boundNet != null && curWorld.boundNet.isActive() && !curWorld.boundNet.suppressBroadcast) {
            d.netId = curWorld.boundNet.nextDropId();
            curWorld.boundNet.sendDropSpawn(d);
        }
        drops.add(d);
    }

    public void spawnRemoteDrop(long netId, double x, double y, double z, Item.Stack stack, double vx, double vy, double vz, int delay) {
        if (Item.empty(stack)) return;
        if (netId != 0) {
            for (Drop ex : drops) {
                if (ex.netId == netId) return;
            }
        }
        Drop d = new Drop(x, y, z, stack.copy(), delay);
        d.netId = netId;
        d.vx = vx; d.vy = vy; d.vz = vz;
        drops.add(d);
    }

    public void removeDropByNetId(long netId) {
        if (netId == 0) return;
        drops.removeIf(d -> d.netId == netId);
    }

    public void spawnBlockParticles(int bx, int by, int bz, int blockId, int count) {
        if (Settings.particles == 0) count = Math.max(1, count / 4);
        else if (Settings.particles == 1) count = Math.max(1, count / 2);
        int tex = Block.icon[blockId];
        float tu = Textures.u(tex), tv = Textures.v(tex);
        int tint = 0xFFFFFFFF;
        if (Block.tint[blockId] == Block.TINT_GRASS) tint = 0xFF000000 | Textures.GRASS;
        else if (Block.tint[blockId] == Block.TINT_FOLIAGE) tint = 0xFF000000 | Textures.FOLIAGE;
        else if (Block.tint[blockId] == Block.TINT_BIRCH) tint = 0xFF000000 | Textures.BIRCH;
        else if (Block.tint[blockId] == Block.TINT_SPRUCE) tint = 0xFF000000 | Textures.SPRUCE;
        else if (blockId == Block.REDSTONE_WIRE) tint = 0xFFCC1111;
        for (int i = 0; i < count; i++) {
            float x = bx + 0.12f + rand.nextFloat() * 0.76f;
            float y = by + 0.12f + rand.nextFloat() * 0.76f;
            float z = bz + 0.12f + rand.nextFloat() * 0.76f;
            float vx = (rand.nextFloat() - 0.5f) * 0.24f;
            float vy = 0.09f + rand.nextFloat() * 0.19f;
            float vz = (rand.nextFloat() - 0.5f) * 0.24f;
            Particle p = new Particle(x, y, z, vx, vy, vz, 0.065f + rand.nextFloat() * 0.055f, 0.40f + rand.nextFloat() * 0.42f, tint, true);
            float su = (rand.nextInt(12)) / 16f, sv = (rand.nextInt(12)) / 16f;
            p.u0 = tu + su * Textures.TS; p.v0 = tv + sv * Textures.TS;
            p.u1 = p.u0 + (4f / 16f) * Textures.TS; p.v1 = p.v0 + (4f / 16f) * Textures.TS;
            p.textured = true;
            particles.add(p);
        }
    }

    public void spawnHitParticles(double x, double y, double z, int color, int count) {
        for (int i = 0; i < count; i++) {
            float vx = (rand.nextFloat() - 0.5f) * 0.28f;
            float vy = 0.08f + rand.nextFloat() * 0.20f;
            float vz = (rand.nextFloat() - 0.5f) * 0.28f;
            particles.add(new Particle((float) x, (float) y, (float) z, vx, vy, vz, 0.11f, 0.35f + rand.nextFloat() * 0.25f,
                    color, true, ParticleArt.P_GLOW, false));
        }
    }

    public void spawnExplosion(World world, double cx, double cy, double cz, float radius, Player player) {
        spawnExplosion(world, cx, cy, cz, radius, player, false);
    }

    public float calcExplosionExposure(World world, double cx, double cy, double cz,
                                       double minX, double minY, double minZ,
                                       double maxX, double maxY, double maxZ) {
        double dx = maxX - minX, dy = maxY - minY, dz = maxZ - minZ;
        if (dx <= 0 || dy <= 0 || dz <= 0) return 0f;
        int total = 0, visible = 0;
        for (int ix = 0; ix <= 2; ix++) {
            double px = minX + dx * (ix * 0.5);
            for (int iy = 0; iy <= 2; iy++) {
                double py = minY + dy * (iy * 0.5);
                for (int iz = 0; iz <= 2; iz++) {
                    double pz = minZ + dz * (iz * 0.5);
                    total++;
                    if (rayVisible(world, cx, cy, cz, px, py, pz)) visible++;
                }
            }
        }
        return total == 0 ? 0f : (float) visible / total;
    }

    private static boolean rayVisible(World world, double x0, double y0, double z0, double x1, double y1, double z1) {
        double vx = x1 - x0, vy = y1 - y0, vz = z1 - z0;
        double dist = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (dist < 1e-4) return true;
        int steps = Math.max(1, (int) Math.ceil(dist / 0.3));
        double sx = vx / steps, sy = vy / steps, sz = vz / steps;
        double px = x0, py = y0, pz = z0;
        for (int s = 1; s < steps; s++) {
            px += sx; py += sy; pz += sz;
            int b = world.getBlock((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz));
            if (Block.solid[b] && Block.opaque[b]) return false;
        }
        return true;
    }

    public void spawnExplosion(World world, double cx, double cy, double cz, float radius, Player player, boolean fire) {
        spawnExplosion(world, cx, cy, cz, radius, player, fire, false);
    }

    public void spawnExplosion(World world, double cx, double cy, double cz, float radius, Player player, boolean fire, boolean isTnt) {
        explode(world,cx,cy,cz,radius,player,fire,isTnt,true);
    }

    private void explode(World world, double cx, double cy, double cz, float radius, Player player,
                         boolean fire, boolean isTnt, boolean terrain) {
        Audio.explode(cx, cy, cz);
        HashSet<Long> toDestroy = new HashSet<>();
        int minE = (world.dimension == 1) ? 1 : (Chunk.MIN_Y + 1);
        int maxE = (world.dimension == 1) ? (WorldGen.NETHER_HEIGHT - 1) : (Chunk.MAX_Y - 1);
        if (terrain) for (int ix = 0; ix < 16; ix++) {
            for (int iy = 0; iy < 16; iy++) {
                for (int iz = 0; iz < 16; iz++) {
                    if (ix != 0 && ix != 15 && iy != 0 && iy != 15 && iz != 0 && iz != 15) continue; // 1352 rays
                    double dx = (ix / 15.0) * 2.0 - 1.0;
                    double dy = (iy / 15.0) * 2.0 - 1.0;
                    double dz = (iz / 15.0) * 2.0 - 1.0;
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    dx = (dx / len) * 0.3;
                    dy = (dy / len) * 0.3;
                    dz = (dz / len) * 0.3;
                    float rayPow = radius * (0.7f + rand.nextFloat() * 0.6f);
                    double px = cx, py = cy, pz = cz;
                    while (rayPow > 0f) {
                        int x = (int) Math.floor(px), y = (int) Math.floor(py), z = (int) Math.floor(pz);
                        if (y <= minE || y >= maxE) break;
                        int id = world.getBlock(x, y, z);
                        if (id != Block.AIR) {
                            rayPow -= (Block.blastResistance(id) + 0.3f) * 0.3f;
                        }
                        if (rayPow > 0f && id != Block.AIR && id != Block.BEDROCK && id != Block.END_PORTAL_FRAME
                                && id != Block.END_PORTAL && id != Block.NETHER_PORTAL && !Block.isLiquid(id)) {
                            toDestroy.add(World.blockKey(x, y, z));
                        }
                        px += dx; py += dy; pz += dz;
                        rayPow -= 0.225f;
                    }
                }
            }
        }
        float dropChance = isTnt ? 1.0f : (1.0f / Math.max(1.0f, radius));
        // Pool matching drops from a single blast before scattering them.
        Map<Integer, Drop> burst = new HashMap<>();
        for (long bk : toDestroy) {
            int x = World.keyX(bk), y = World.keyY(bk), z = World.keyZ(bk);
            int id = world.getBlock(x, y, z);
            if (id == Block.AIR) continue;
            if (id == Block.TNT) {
                world.setBlock(x, y, z, Block.AIR, 0, true);
                spawnPrimedTnt(x + 0.5, y, z + 0.5, 10 + rand.nextInt(20));
                continue;
            }
            boolean upperGrass = id == Block.TALL_GRASS && world.getMeta(x,y,z) != 0;
            world.setBlock(x, y, z, Block.AIR, 0, false);
            if (world.gameRules.doTileDrops && rand.nextFloat() < dropChance) {
                int dropId = (id == Block.STONE) ? Block.COBBLESTONE : ((id == Block.GRASS) ? Block.DIRT : (Item.exists[id] ? id : 0));
                if (id == Block.SHORT_GRASS || id == Block.TALL_GRASS || id == Block.FERN)
                    dropId = !upperGrass && rand.nextInt(8) == 0 ? Item.WHEAT_SEEDS : 0;
                if (id == Block.SNOWY_GRASS) dropId = Block.DIRT;
                if (dropId > 0) {
                    Drop batch = burst.computeIfAbsent(dropId, key ->
                            new Drop(x+.5,y+.5,z+.5,new Item.Stack(key,0),6));
                    if (++batch.stack.count >= Math.min(16,Item.maxStack[dropId])) {
                        spawnDrop(batch.x,batch.y,batch.z,batch.stack);
                        burst.remove(dropId);
                    }
                }
            }
            if (fire && rand.nextInt(3) == 0 && Block.solid[world.getBlock(x, y - 1, z)]) {
                world.setBlock(x, y, z, Block.FIRE, 0, false);
            }
        }
        for (Drop batch : burst.values()) spawnDrop(batch.x,batch.y,batch.z,batch.stack);
        for (int i = 0; i < 42; i++) {
            float vx = (rand.nextFloat() - 0.5f) * 0.45f;
            float vy = (rand.nextFloat() - 0.15f) * 0.40f;
            float vz = (rand.nextFloat() - 0.5f) * 0.45f;
            boolean flame = (i % 5 == 0);
            int col = flame ? 0xFFFFA830 : (rand.nextBoolean() ? 0xFFEEEEEE : 0xFF989898);
            particles.add(new Particle((float) cx, (float) cy + 0.5f, (float) cz, vx, vy, vz,
                    flame ? (0.20f + rand.nextFloat() * 0.15f) : (0.34f + rand.nextFloat() * 0.26f),
                    0.5f + rand.nextFloat() * 0.5f, col, false, flame ? ParticleArt.P_EXPLOSION_FLAME : ParticleArt.P_EXPLOSION, flame));
        }
        if (player != null) {
            double pd = Math.sqrt((player.x - cx) * (player.x - cx) + (player.y - cy) * (player.y - cy) + (player.z - cz) * (player.z - cz));
            double maxR = radius * 2.0;
            if (pd < maxR && Settings.difficulty > 0) {
                float exposure = calcExplosionExposure(world, cx, cy, cz,
                        player.x - Player.HW, player.y, player.z - Player.HW,
                        player.x + Player.HW, player.y + player.curHeight(), player.z + Player.HW);
                double impact = (1.0 - pd / maxR) * exposure;
                if (impact > 0.0) {
                    float rawDmg = (float) ((impact * impact + impact) / 2.0 * 5.0 * (2.0 * radius) + 1.0);
                    float diffScale = Settings.difficulty == 1 ? 0.5f : (Settings.difficulty == 3 ? 1.5f : 1.0f);
                    float dmg = rawDmg * diffScale;
                    double inv = 1.0 / Math.max(0.35, pd);
                    double kb = impact * 0.65;
                    player.hurt(world, this, DamageSource.explosion(cx, cy, cz), dmg,
                            (player.x - cx) * inv * kb, Math.min(0.8, 0.45 * impact), (player.z - cz) * inv * kb);
                }
            }
        }
        // Damage nearby mobs and charge creepers if needed
        boolean prevIter = iteratingMobs;
        iteratingMobs = true;
        try {
            for (int i = 0; i < mobs.size(); i++) {
                Mob m = mobs.get(i);
                if (!m.alive()) continue;
                double md = Math.sqrt((m.x - cx) * (m.x - cx) + (m.y - cy) * (m.y - cy) + (m.z - cz) * (m.z - cz));
                double maxR = radius * 2.0;
                if (md < maxR) {
                    float exposure = calcExplosionExposure(world, cx, cy, cz,
                            m.x - m.hw, m.y, m.z - m.hw,
                            m.x + m.hw, m.y + m.height, m.z + m.hw);
                    double impact = (1.0 - md / maxR) * exposure;
                    if (impact > 0.0) {
                        float dmg = (float) ((impact * impact + impact) / 2.0 * 7.0 * (2.0 * radius) + 1.0);
                        hurtMob(m, dmg, (m.x - cx) * 0.3 * impact, 0.3 * impact, (m.z - cz) * 0.3 * impact, null, false, false, false);
                    }
                }
            }
        } finally {
            iteratingMobs = prevIter;
            if (!prevIter) flushDeferredMobs();
        }
    }

    public Mob raycastMob(double ox, double oy, double oz, double dx, double dy, double dz, double maxDist) {
        Mob best = null;
        double bestT = maxDist;
        for (Mob m : mobs) {
            if (!m.alive()) continue;
            double minX = m.x - m.hw - 0.15, maxX = m.x + m.hw + 0.15;
            double minY = m.y - 0.05, maxY = m.y + m.height + 0.1;
            double minZ = m.z - m.hw - 0.15, maxZ = m.z + m.hw + 0.15;
            double tmin = 0, tmax = bestT;
            double[] o = {ox, oy, oz}, d = {dx, dy, dz};
            double[] mn = {minX, minY, minZ}, mx = {maxX, maxY, maxZ};
            boolean hit = true;
            for (int a = 0; a < 3; a++) {
                if (Math.abs(d[a]) < 1e-8) {
                    if (o[a] < mn[a] || o[a] > mx[a]) { hit = false; break; }
                } else {
                    double t1 = (mn[a] - o[a]) / d[a], t2 = (mx[a] - o[a]) / d[a];
                    if (t1 > t2) { double tmp = t1; t1 = t2; t2 = tmp; }
                    tmin = Math.max(tmin, t1);
                    tmax = Math.min(tmax, t2);
                    if (tmin > tmax) { hit = false; break; }
                }
            }
            if (hit && tmin < bestT) { bestT = tmin; best = m; }
        }
        return best;
    }

    public void hurtMob(Mob m, float dmg, double kx, double ky, double kz, Player attacker) {
        hurtMob(m, dmg, kx, ky, kz, attacker, false, false, false);
    }

    public void hurtMob(Mob m, float dmg, double kx, double ky, double kz, Player attacker, boolean crit) {
        hurtMob(m, dmg, kx, ky, kz, attacker, crit, false, false);
    }

    public void hurtMob(Mob m, float dmg, double kx, double ky, double kz, Player attacker, boolean crit, boolean isProjectile, boolean isMagic) {
        if (m == null || !m.alive()) return;
        boolean overDmg = false;
        float rawDmg = dmg;
        if (m.hurtTimer > 0 && dmg < 500f) {
            if (dmg <= m.lastDamage) return;
            dmg = dmg - m.lastDamage;
            overDmg = true;
        }
        if (m.type == MOB_WITHER && m.invulnTicks > 0) return;
        if (m.type == MOB_WITHER && m.health <= 150f && isProjectile) return; // Wither Phase 2: immune to projectiles!
        if (m.type == MOB_BREEZE && isProjectile) {
            Audio.playGroup3D("mob/breeze/deflect", 0.78f, 0.9f, 1.15f, Audio.CAT_HOSTILE, m.x, m.y + 1.0, m.z, 20f);
            spawnSparkles(m.x, m.y + 1.0, m.z, 0xFF88EEFF, 6);
            return;
        }
        if (m.type == MOB_SHULKER && !m.stateFlag) {
            if (isProjectile) {
                Audio.playGroup3D("entity/shulker/hurt_closed", 0.7f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 0.5, m.z, 18f);
                return;
            }
            dmg *= 0.20f; // 20 armor points when shell closed
        }
        if (m.type == MOB_ARMADILLO && m.stateFlag) {
            dmg = Math.max(0f, (dmg - 1.0f) * 0.5f);
            Audio.playGroup3D("mob/armadillo/hurt_reduced", 0.7f, 0.9f, 1.1f, Audio.CAT_FRIENDLY, m.x, m.y + 0.4, m.z, 16f);
        }
        if (m.type == MOB_WITCH && isMagic) dmg *= 0.15f;
        if (m.type == MOB_ENDER_DRAGON && crit) dmg *= 1.5f; // Head/critical bonus!

        // Wolf Armor absorption (64 HP durability)
        if (m.type == MOB_WOLF && m.armorItem == Item.WOLF_ARMOR && m.armorHp > 0 && !isMagic) {
            int absorb = Math.max(1, Math.round(dmg));
            m.armorHp -= absorb;
            m.lastDamage = rawDmg;
            if (!overDmg) m.hurtTimer = 10;
            Audio.place3D(Block.STONE, m.x, m.y + 0.5, m.z);
            if (m.armorHp <= 0) {
                m.armorItem = 0; m.armorHp = 0;
                spawnBlockParticles((int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), Block.COBBLESTONE, 8);
            }
            return;
        }

        // Guardian / Elder Guardian spikes thorns
        if ((m.type == MOB_GUARDIAN || m.type == MOB_ELDER_GUARDIAN) && m.stateFlag && !isProjectile && attacker != null && curWorld != null) {
            attacker.hurt(curWorld, this, DamageSource.mobAttack(m.x, m.y, m.z, false, 0, MobRegistry.get(m.type).nameRu),
                    2.0f, (attacker.x - m.x) * 0.2, 0.15, (attacker.z - m.z) * 0.2);
        }

        if (dmg > 0f) m.health -= dmg;
        m.idleNoHurtTicks = 0;
        if (attacker != null) m.lastPlayerHurtTicks = 100;
        if (m.effects.containsKey("infested") && curWorld != null && rand.nextFloat() < 0.10f && m.type != MOB_SILVERFISH) {
            int n = 1 + rand.nextInt(2);
            for (int si = 0; si < n; si++) spawnMob(MOB_SILVERFISH, curWorld, m.x + (rand.nextDouble() - 0.5) * 0.6, m.y + 0.1, m.z + (rand.nextDouble() - 0.5) * 0.6);
        }
        if (curWorld != null && attacker != null && dmg > 0f) curWorld.stats.damageDealt += Math.round(dmg);
        m.lastDamage = rawDmg;
        if (!overDmg) m.hurtTimer = 10;
        if (!overDmg && m.type != MOB_WARDEN && m.type != MOB_IRON_GOLEM && m.type != MOB_SHULKER && m.type != MOB_ENDER_DRAGON) {
            m.vx += kx; m.vy = Math.max(m.vy, ky); m.vz += kz;
        }
        if (m.type == MOB_WARDEN) {
            m.anger = 150;
            m.burrowTimer = 0;
            if (attacker != null) { m.angerTargetX = attacker.x; m.angerTargetY = attacker.y; m.angerTargetZ = attacker.z; }
        }

        // Alert neutrals / pack aggro / Iron Golem village defense
        MobAI.onMobDamaged(this, curWorld, m, attacker);

        if (!m.hostile && m.aggroTimer <= 0) {
            m.panicTimer = 90;
            m.moving = true;
            m.aiTimer = 16;
            if (attacker != null) {
                m.targetYaw = (float) Math.atan2(-(m.x - attacker.x), (m.z - attacker.z)) + (rand.nextFloat() - 0.5f) * 1.1f;
            } else {
                m.targetYaw = rand.nextFloat() * (float) (Math.PI * 2);
            }
        }
        if (attacker != null) Audio.playerAttack(crit, m.x, m.y + m.height * 0.5, m.z);
        if (crit) spawnCritParticles(m.x, m.y + m.height * 0.65, m.z, Settings.particles == 0 ? 5 : 14);
        if (dmg >= 2f) {
            int hearts = Math.min(8, Math.max(1, (int) (dmg * 0.5f)));
            spawnStyledParticles(ParticleArt.P_HEART, m.x, m.y + m.height * 0.72, m.z, 0xFF701414, hearts, 0.14f, true);
        }

        if (m.health <= 0) {
            if (m.type == MOB_FOX && m.carryItem == Item.TOTEM_OF_UNDYING) {
                m.carryItem = 0; m.health = 1f; m.invulnTicks = 40;
                spawnSparkles(m.x, m.y + 0.5, m.z, 0xFFFFDD44, 14);
                Audio.levelUp();
                return;
            }
            Audio.mobDeath(m.type, m.x, m.y + m.height * 0.5, m.z);
            if (curWorld != null) {
                if (m.effects.containsKey("oozing") && m.type != MOB_SLIME) {
                    for (int oi = 0; oi < 2; oi++) {
                        Mob sl = new Mob(MOB_SLIME, m.x + (rand.nextDouble() - 0.5) * 0.5, m.y + 0.1, m.z + (rand.nextDouble() - 0.5) * 0.5);
                        sl.setSlimeSize(2);
                        addMobSafe(sl);
                    }
                }
                if (m.effects.containsKey("wind_charged")) {
                    Audio.playGroup3D("entity/wind_charge/wind_burst", 0.85f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 0.5, m.z, 20f);
                    spawnSparkles(m.x, m.y + 0.5, m.z, 0xFFBBEFFF, 14);
                }
                if (m.effects.containsKey("weaving")) {
                    int mx0 = (int) Math.floor(m.x), my0 = (int) Math.floor(m.y), mz0 = (int) Math.floor(m.z);
                    int placed = 0;
                    for (int dz = -1; dz <= 1 && placed < 3; dz++) {
                        for (int dx = -1; dx <= 1 && placed < 3; dx++) {
                            if (curWorld.getBlock(mx0 + dx, my0, mz0 + dz) == Block.AIR && rand.nextBoolean()) {
                                curWorld.setBlock(mx0 + dx, my0, mz0 + dz, Block.COBWEB, 0, true);
                                placed++;
                            }
                        }
                    }
                }
            }
            if ((m.type == MOB_SLIME || m.type == MOB_MAGMA_CUBE) && m.size > 1) {
                int splitN = 2 + rand.nextInt(3);
                for (int s = 0; s < splitN; s++) {
                    Mob child = new Mob(m.type, m.x + (rand.nextDouble() - 0.5) * 0.6, m.y + 0.1, m.z + (rand.nextDouble() - 0.5) * 0.6);
                    child.setSlimeSize(m.size / 2);
                    child.vx = (rand.nextDouble() - 0.5) * 0.18;
                    child.vz = (rand.nextDouble() - 0.5) * 0.18;
                    child.vy = 0.22;
                    addMobSafe(child);
                }
            }
            if (curWorld == null || curWorld.gameRules.doMobLoot) MobAI.dropMobLoot(this, curWorld, m, attacker);
            if (curWorld != null) {
                if (m.type >= 0 && m.type < curWorld.stats.mobsKilled.length) curWorld.stats.mobsKilled[m.type]++;
                if (attacker != null) curWorld.progress.kill(m);
            }
            if (m.type == MOB_ENDER_DRAGON) {
                m.health = 0;
                m.deathTime = 80; // Trigger explosion glow finale before removal!
                if (curWorld != null) {
                    if (attacker!=null) curWorld.grantAdvancement("kill_dragon");
                    if (curWorld.dimension == 2) curWorld.activateEndExitPortal();
                }
            } else if (!iteratingMobs) {
                mobs.remove(m);
            }
        } else {
            Audio.mobHurt(m.type, m.x, m.y + m.height * 0.5, m.z);
        }
    }

    public void spawnCritParticles(double x, double y, double z, int count) {
        for (int i = 0; i < count; i++) {
            float vx = (rand.nextFloat() - 0.5f) * 0.34f;
            float vy = 0.06f + rand.nextFloat() * 0.24f;
            float vz = (rand.nextFloat() - 0.5f) * 0.34f;
            Particle p = new Particle((float) x + (rand.nextFloat() - 0.5f) * 0.45f,
                    (float) y + (rand.nextFloat() - 0.5f) * 0.35f,
                    (float) z + (rand.nextFloat() - 0.5f) * 0.45f,
                    vx, vy, vz, 0.14f + rand.nextFloat() * 0.05f, 0.45f + rand.nextFloat() * 0.25f, 0xFFFFF0C8, false, ParticleArt.P_CRIT, true);
            p.critSprite = true;
            particles.add(p);
        }
    }

    private record DropCell(int x, int z, int item) {}

    void mergeDrops(World world) {
        Net net = world.boundNet;
        if (drops.size() < 2 || (net != null && net.isClient())) return;
        Map<DropCell,List<Drop>> cells = new HashMap<>();
        boolean periodic = world.totalTicks % 40 == 0;
        if (!periodic) {
            boolean moved = false;
            for (Drop d : drops) {
                if (d.age <= .1f || Math.floor(d.x)!=Math.floor(d.prevX) || Math.floor(d.z)!=Math.floor(d.prevZ)
                        || Math.floor(d.y)!=Math.floor(d.prevY)) { moved = true; break; }
            }
            if (!moved) return;
        }
        for (Drop d : drops) {
            if (Item.empty(d.stack) || d.stack.count >= Item.maxStack[d.stack.id]) continue;
            int x = (int)Math.floor(d.x), z = (int)Math.floor(d.z);
            cells.computeIfAbsent(new DropCell(x,z,d.stack.id), k -> new ArrayList<>()).add(d);
        }
        for (Drop d : drops) {
            if (Item.empty(d.stack) || d.stack.count >= Item.maxStack[d.stack.id]) continue;
            int x = (int)Math.floor(d.x), z = (int)Math.floor(d.z);
            if (!periodic && d.age > .1f && x == Math.floor(d.prevX) && z == Math.floor(d.prevZ)
                    && Math.floor(d.y) == Math.floor(d.prevY)) continue;
            scan: for (int i=x-1;i<=x+1;i++) for (int j=z-1;j<=z+1;j++) {
                List<Drop> near = cells.get(new DropCell(i,j,d.stack.id));
                if (near == null) continue;
                for (Drop other : near) {
                    if (other == d || Item.empty(other.stack) || Math.abs(d.x-other.x) > .75
                            || Math.abs(d.z-other.z) > .75 || Math.abs(d.y-other.y) > .25
                            || d.stack.count + other.stack.count > Item.maxStack[d.stack.id]
                            || !d.stack.same(other.stack)) continue;
                    Drop keep = d.stack.count >= other.stack.count ? d : other;
                    Drop remove = keep == d ? other : d;
                    keep.stack.count += remove.stack.count;
                    remove.stack.count = 0;
                    keep.age = Math.min(d.age,other.age);
                    keep.pickupDelay = Math.max(d.pickupDelay,other.pickupDelay);
                    if (net != null && net.isHost()) {
                        net.sendDropPickup(remove.netId);
                        net.sendDropPickup(keep.netId);
                        keep.netId = net.nextDropId();
                        net.sendDropSpawn(keep);
                    }
                    if (remove == d || keep.stack.count == Item.maxStack[d.stack.id]) break scan;
                }
            }
        }
        drops.removeIf(d -> Item.empty(d.stack));
    }

    public void tick(World world, Player player) {
        this.curWorld = world;
        if ((world.totalTicks & 1) == 0) tickDecors(world);
        if ((world.totalTicks & 1) == 0) mergeDrops(world);
        // 1. Dropped items
        Iterator<Drop> dit = drops.iterator();
        while (dit.hasNext()) {
            Drop d = dit.next();
            d.prevX = d.x; d.prevY = d.y; d.prevZ = d.z;
            d.age += 0.05f;
            if (d.pickupDelay > 0) d.pickupDelay--;
            if (d.age > 300) { dit.remove(); continue; }

            d.vy -= 0.04;
            d.vx *= 0.88; d.vz *= 0.88;
            double nx = d.x + d.vx, ny = d.y + d.vy, nz = d.z + d.vz;
            if (Block.solid[world.getBlock((int) Math.floor(nx), (int) Math.floor(d.y), (int) Math.floor(d.z))]) d.vx = 0; else d.x = nx;
            if (Block.solid[world.getBlock((int) Math.floor(d.x), (int) Math.floor(d.y), (int) Math.floor(nz))]) d.vz = 0; else d.z = nz;
            if (Block.solid[world.getBlock((int) Math.floor(d.x), (int) Math.floor(ny - 0.15), (int) Math.floor(d.z))]) {
                d.vy = 0;
                d.y = Math.floor(ny - 0.15) + 1.15;
            } else {
                d.y = ny;
            }

            int dxB = (int) Math.floor(d.x), dyB = (int) Math.floor(d.y), dzB = (int) Math.floor(d.z);
            int db = world.getBlock(dxB, dyB, dzB);
            if (db == Block.CACTUS || db == Block.LAVA || db == Block.FIRE) { dit.remove(); continue; }
            for (int px = (int) Math.floor(d.x - 0.15); px <= (int) Math.floor(d.x + 0.15); px++) {
                for (int pz = (int) Math.floor(d.z - 0.15); pz <= (int) Math.floor(d.z + 0.15); pz++) {
                    for (int py = dyB - 1; py <= dyB; py++) {
                        int pb = world.getBlock(px, py, pz);
                        if (Block.isPressurePlate(pb) && pb != Block.STONE_PRESSURE_PLATE && d.y >= py - 0.1 && d.y <= py + 0.4) {
                            world.redstone.pressPressurePlate(world, px, py, pz);
                        } else if (pb == Block.TRIPWIRE && d.y >= py - 0.1 && d.y <= py + 0.5) {
                            world.redstone.triggerTripwire(world, px, py, pz, this);
                        }
                    }
                }
            }

            if (d.pickupDelay == 0 && player.alive() && world.gameMode != 3) {
                double dx = player.x - d.x, dy = (player.y + 0.9) - d.y, dz = player.z - d.z;
                double dist2 = dx * dx + dy * dy + dz * dz;
                if (dist2 < 5.0 && dist2 > 0.01) {
                    double dist = Math.sqrt(dist2);
                    d.x += (dx / dist) * 0.24; d.y += (dy / dist) * 0.24; d.z += (dz / dist) * 0.24;
                }
                if (dist2 < 1.1 && player.addItem(d.stack)) {
                    if(d.allayDelivery) world.grantAdvancement("allay_deliver_item_to_player");
                    if (d.netId != 0 && world.boundNet != null && world.boundNet.isActive()) {
                        world.boundNet.sendDropPickup(d.netId);
                    }
                    Audio.pop();
                    dit.remove();
                }
            }
        }
        // Merge matching dropped item stacks within 0.5 blocks
        for (int i = 0; i < drops.size() && drops.size() <= 256; i++) {
            Drop a = drops.get(i);
            if (Item.empty(a.stack) || a.stack.count >= a.stack.max()) continue;
            for (int j = i + 1; j < drops.size(); j++) {
                Drop b = drops.get(j);
                if (a.allayDelivery!=b.allayDelivery || Item.empty(b.stack) || !a.stack.same(b.stack)) continue;
                double ddx = a.x - b.x, ddy = a.y - b.y, ddz = a.z - b.z;
                if (ddx * ddx + ddy * ddy + ddz * ddz <= 0.25) {
                    int move = Math.min(b.stack.count, a.stack.max() - a.stack.count);
                    if (move > 0) {
                        a.stack.count += move;
                        b.stack.count -= move;
                        if (b.stack.count <= 0) { drops.remove(j); j--; }
                    }
                }
            }
        }

        // 1.5. Physical Experience Orbs
        Iterator<XpOrb> xit = xpOrbs.iterator();
        while (xit.hasNext()) {
            XpOrb orb = xit.next();
            orb.prevX = orb.x; orb.prevY = orb.y; orb.prevZ = orb.z;
            orb.age++;
            if (orb.pickupDelay > 0) orb.pickupDelay--;
            if (orb.age > 6000) { xit.remove(); continue; }
            orb.vy -= 0.03;
            orb.vx *= 0.90; orb.vz *= 0.90;
            double nx = orb.x + orb.vx, ny = orb.y + orb.vy, nz = orb.z + orb.vz;
            if (Block.solid[world.getBlock((int) Math.floor(nx), (int) Math.floor(orb.y), (int) Math.floor(orb.z))]) orb.vx = 0; else orb.x = nx;
            if (Block.solid[world.getBlock((int) Math.floor(orb.x), (int) Math.floor(orb.y), (int) Math.floor(nz))]) orb.vz = 0; else orb.z = nz;
            if (Block.solid[world.getBlock((int) Math.floor(orb.x), (int) Math.floor(ny - 0.1), (int) Math.floor(orb.z))]) {
                orb.vy = 0;
                orb.y = Math.floor(ny - 0.1) + 1.1;
            } else {
                orb.y = ny;
            }
            if (player != null && player.alive() && world.gameMode != 3) {
                double dx = player.x - orb.x, dy = (player.y + 0.9) - orb.y, dz = player.z - orb.z;
                double dist2 = dx * dx + dy * dy + dz * dz;
                if (dist2 < 64.0 && dist2 > 0.001) {
                    double dist = Math.sqrt(dist2);
                    double pull = (8.0 - dist) / 8.0;
                    double spd = 0.08 + 0.28 * pull * pull;
                    orb.vx += (dx / dist) * spd * 0.45;
                    orb.vy += (dy / dist) * spd * 0.45;
                    orb.vz += (dz / dist) * spd * 0.45;
                }
                if (orb.pickupDelay == 0 && dist2 < 1.32) {
                    player.addXp(orb.value);
                    xit.remove();
                }
            }
        }

        // 2. Natural biome/dimension mob spawning (1-tick Monster/Water cycle, 400-tick Creature cycle)
        spawnTicker++;
        MobAI.trySpawnMobs(this, world, player, (world.totalTicks % 400L) == 0);

        // 3. Mob AI & physics
        float sun = world.sunBrightness();
        boolean isNight = (world.time % 24000L) >= 12500L && (world.time % 24000L) < 23500L;
        int curDay = (int) (world.time / 24000L);
        List<Mob> toExplode = new ArrayList<>();
        List<Mob> toAdd = new ArrayList<>();
        double maxSimDist = Settings.simulationDistance * 16.0;
        double maxSimDist2 = maxSimDist * maxSimDist;
        boolean prevIter = iteratingMobs;
        iteratingMobs = true;
        try {
            Iterator<Mob> mit = mobs.iterator();
            while (mit.hasNext()) {
                Mob m = mit.next();
                m.prevX = m.x; m.prevY = m.y; m.prevZ = m.z;
            m.prevYaw = m.yaw; m.prevWalkAnim = m.walkAnim; m.prevWalkSpeed = m.walkSpeed;
            m.prevWingPhase = m.wingPhase;
            m.prevDragonRoll = m.dragonRoll; m.prevDragonPitch = m.dragonPitch; m.prevDragonPerch = m.dragonPerch;
            m.prevHeadYaw = m.headYaw; m.prevHeadPitch = m.headPitch;
            m.prevAttackAnim = m.attackAnim; m.prevSitAmount = m.sitAmount;
            m.prevSquish = m.squish;
            m.ageTicks++;
            m.idleNoHurtTicks++;
            if (m.lastPlayerHurtTicks > 0) m.lastPlayerHurtTicks--;
            if (!m.effects.isEmpty()) {
                Iterator<Map.Entry<String, int[]>> meit = m.effects.entrySet().iterator();
                while (meit.hasNext()) {
                    Map.Entry<String, int[]> me = meit.next();
                    String ek = me.getKey();
                    int[] ea = me.getValue();
                    int amp0 = ea[1];
                    if (ek.equals("regeneration") && (ea[0] % Math.max(1, 50 >> Math.min(4, amp0))) == 0 && m.health < m.maxHealth) {
                        m.health = Math.min(m.maxHealth, m.health + 1f);
                    } else if (ek.equals("poison") && (ea[0] % Math.max(1, 25 >> Math.min(4, amp0))) == 0 && m.health > 1f && !MobRegistry.get(m.type).undead) {
                        m.health = Math.max(1f, m.health - 1f);
                    } else if (ek.equals("wither") && (ea[0] % Math.max(1, 40 >> Math.min(4, amp0))) == 0) {
                        hurtMob(m, 1f, 0, 0, 0, null, false, false, true);
                    } else if (ek.equals("levitation")) {
                        m.vy = 0.045 * (amp0 + 1);
                    }
                    if (--ea[0] <= 0) meit.remove();
                }
            }
            int prevAtkCd = m.attackCooldown;
            boolean wasOnGround = m.onGround;
            if (m.deathTime > 0) {
                m.deathTime--;
                if (m.deathTime % 4 == 0) spawnSparkles(m.x, m.y + 1.5, m.z, 0xFFFF88FF, 10);
                if (m.deathTime == 0) {
                    if (player != null) player.addXp(12000f);
                    spawnExplosion(world, m.x, m.y + 1.0, m.z, 2.0f, null, false);
                    mit.remove();
                }
                continue;
            }
            if (m.health <= 0) { mit.remove(); continue; }
            if (m.hostile && Settings.difficulty == 0 && !MobRegistry.get(m.type).boss) { mit.remove(); continue; }
            double dxp = player.x - m.x, dyp = player.y - m.y, dzp = player.z - m.z;
            double dist2 = dxp * dxp + dyp * dyp + dzp * dzp;
            boolean isWaterMob = MobRegistry.get(m.type).aquatic;
            boolean isAmbientMob = (m.type == MobRegistry.BAT);
            boolean isNeutralMonster = (m.type == MOB_ENDERMAN || m.type == MOB_PIGLIN || m.type == MOB_ZOMBIFIED_PIGLIN);
            boolean isMonsterOrTemp = m.hostile || isNeutralMonster || isWaterMob || isAmbientMob;
            boolean canDespawn = isMonsterOrTemp && !m.persistent && !m.tamed && !m.riderPlayer && m.customName == null
                    && !MobRegistry.get(m.type).boss && m.type != MOB_VILLAGER && m.curingTicks <= 0;
            if (canDespawn && dist2 > 128.0 * 128.0) { mit.remove(); continue; }
            if (canDespawn && dist2 > 32.0 * 32.0 && m.idleNoHurtTicks >= 600 && rand.nextInt(800) == 0) { mit.remove(); continue; }
            if (canDespawn && dist2 > maxSimDist2 && !MobRegistry.get(m.type).boss) continue;
            if (!canDespawn && dist2 > maxSimDist2 && !MobRegistry.get(m.type).boss) continue;
            int maxCram = world.gameRules.maxEntityCramming;
            if (maxCram > 0 && !MobRegistry.get(m.type).boss && m.type != MOB_ENDER_DRAGON && (m.ageTicks % 10) == 0) {
                int overlaps = 0;
                for (int oi = 0; oi < mobs.size(); oi++) {
                    Mob om = mobs.get(oi);
                    if (om == m || om.health <= 0) continue;
                    if (Math.abs(om.x - m.x) < 0.7 && Math.abs(om.z - m.z) < 0.7 && Math.abs(om.y - m.y) < 1.2) {
                        if (++overlaps >= maxCram) break;
                    }
                }
                if (overlaps >= maxCram) {
                    hurtMob(m, 6f, 0, 0, 0, null, false, false, false);
                    if (m.health <= 0 && m.deathTime == 0) { mit.remove(); continue; }
                }
            }

            if (m.hurtTimer > 0) {
                m.hurtTimer--;
                if (m.hurtTimer == 0) m.lastDamage = 0f;
            }
            if (m.attackCooldown > 0) m.attackCooldown--;
            if (m.panicTimer > 0) m.panicTimer--;
            if (m.headShakeTimer > 0) m.headShakeTimer--;
            if (m.nodTimer > 0) m.nodTimer--;
            if (m.weaknessTicks > 0) m.weaknessTicks--;
            if (m.aggroTimer > 0) m.aggroTimer--;
            if (m.invulnTicks > 0) m.invulnTicks--;
            if (m.breedCooldown > 0) m.breedCooldown--;
            if (m.loveTicks > 0) m.loveTicks--;
            if (m.dashTimer > 0) m.dashTimer--;
            if (m.regenTicks > 0) {
                if ((m.regenTicks % 50) == 0 && m.health < m.maxHealth) m.health = Math.min(m.maxHealth, m.health + 1f);
                m.regenTicks--;
            }
            if (m.leashed) {
                if (player == null || !player.alive() || world.dimension != 0 && Math.abs(player.x - m.x) > 32) {
                    m.leashed = false;
                    spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.LEAD, 1));
                } else {
                    double ld = Math.sqrt(dxp * dxp + dyp * dyp + dzp * dzp);
                    if (ld > 16.0) {
                        m.leashed = false;
                        spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.LEAD, 1));
                    } else if (ld > 3.5) {
                        m.targetYaw = (float) Math.atan2(-dxp, dzp);
                        m.moving = true;
                        double pull = Math.min(0.18, (ld - 3.5) * 0.045);
                        m.vx += (dxp / ld) * pull;
                        m.vz += (dzp / ld) * pull;
                        if (dyp > 1.2 && m.onGround) { m.vy = 0.36; m.onGround = false; }
                    }
                }
            }

            if (m.type == MOB_ZOMBIE_VILLAGER && m.curingTicks > 0) {
                m.curingTicks--;
                if ((m.curingTicks % 6) == 0) spawnSparkles(m.x, m.y + 0.3, m.z, 0xFFFF3838, 2);
                if (m.curingTicks == 0) {
                    world.grantAdvancement("cure_zombie_villager");
                    Mob cured = new Mob(MOB_VILLAGER, m.x, m.y, m.z);
                    cured.copyVillagerDataFrom(m);
                    cured.curedDiscount = true;
                    cured.yaw = cured.prevYaw = m.yaw;
                    Audio.zombieCureFinish(m.x, m.y + 1.2, m.z);
                    spawnSparkles(m.x, m.y + 0.5, m.z, 0xFF44FF66, 18);
                    toAdd.add(cured);
                    mit.remove();
                    continue;
                }
            }

            if (--m.ambientTimer <= 0) {
                m.ambientTimer = 100 + rand.nextInt(200);
                if (dist2 < 32 * 32 && !m.sleeping && !m.stateFlag) Audio.mobAmbient(m.type, m.x, m.y + m.height * 0.7, m.z);
            }

            int bxM = (int) Math.floor(m.x), byM = (int) Math.floor(m.y + 0.2), bzM = (int) Math.floor(m.z);
            int byMid = (int) Math.floor(m.y + 0.8);
            int mx0 = (int) Math.floor(m.x - m.hw * 0.9), mx1 = (int) Math.floor(m.x + m.hw * 0.9);
            int mz0 = (int) Math.floor(m.z - m.hw * 0.9), mz1 = (int) Math.floor(m.z + m.hw * 0.9);
            int pyM = (int) Math.floor(m.y + 0.05);
            for (int pz = mz0; pz <= mz1; pz++) {
                for (int px = mx0; px <= mx1; px++) {
                    int pb = world.getBlock(px, pyM, pz);
                    if (Block.isPressurePlate(pb)) world.redstone.pressPressurePlate(world, px, pyM, pz);
                    else if (pb == Block.TRIPWIRE) world.redstone.triggerTripwire(world, px, pyM, pz, this);
                }
            }
            m.inWater = (Block.hasWater(world.getBlock(bxM, byM, bzM)) || Block.hasWater(world.getBlock(bxM, byMid, bzM)));
            boolean inLavaM = false, inFireM = false;
            for (int fz = mz0; fz <= mz1; fz++) {
                for (int fx = mx0; fx <= mx1; fx++) {
                    int b0 = world.getBlock(fx, byM, fz), b1 = world.getBlock(fx, byMid, fz);
                    if (b0 == Block.LAVA || b1 == Block.LAVA) inLavaM = true;
                    if (b0 == Block.FIRE || b1 == Block.FIRE) inFireM = true;
                }
            }

            MobRegistry.Spec sp = MobRegistry.get(m.type);
            if (sp.fireImmune) {
                m.fireTicks = 0;
                m.burning = false;
            } else if (m.inWater) {
                m.fireTicks = 0; m.burning = false; m.lavaTimer = 10;
            } else {
                if (inLavaM) {
                    m.fireTicks = Math.max(m.fireTicks, 300);
                    if (++m.lavaTimer >= 10) {
                        m.lavaTimer = 0;
                        hurtMob(m, 4f, 0, 0, 0, null, false, false, false);
                        if (m.health <= 0 && m.deathTime == 0) { mit.remove(); continue; }
                    }
                } else {
                    m.lavaTimer = 10;
                }
                if (inFireM) m.fireTicks = Math.max(m.fireTicks, 160);
                if (sp.undead && m.type != MOB_HUSK && m.type != MOB_DROWNED && sun > 0.72f
                        && !world.raining && !world.thundering && world.rainLevel < 0.2f
                        && world.getSkyLight(bxM, (int) Math.floor(m.y + 1), bzM) >= 14) {
                    m.fireTicks = Math.max(m.fireTicks, 80);
                }
                if (m.fireTicks > 0 && !inLavaM && !inFireM && world.isOpenToRain(bxM, byMid, bzM)) {
                    m.fireTicks = 0;
                }
                m.burning = m.fireTicks > 0;
                if (m.fireTicks > 0) {
                    m.fireTicks--;
                    if (!inLavaM && ++m.fireDmgTick >= 20) {
                        m.fireDmgTick = 0;
                        hurtMob(m, 1.0f, 0, 0, 0, null, false, false, false);
                        if (m.health <= 0 && m.deathTime == 0) { mit.remove(); continue; }
                    }
                } else {
                    m.fireDmgTick = 18;
                }
            }

            if (m.type == MOB_SQUID || m.type == MOB_GLOW_SQUID) {
                if (m.inWater) {
                    m.air = 300;
                } else {
                    m.air--;
                    if (m.air <= -20) {
                        m.air = 0;
                        m.health -= 2.0f;
                        m.hurtTimer = 10;
                        Audio.mobHurt(m.type, m.x, m.y + 0.4, m.z);
                        if (m.health <= 0f) {
                            Audio.mobDeath(m.type, m.x, m.y + 0.4, m.z);
                            if (world.gameRules.doMobLoot) MobAI.dropMobLoot(this, world, m, null);
                            mit.remove();
                            continue;
                        }
                    }
                }
            }

            if (m.type == MOB_VILLAGER) {
                tickVillagerAI(world, m, isNight, curDay);
                if (m.sleeping) { m.vx = m.vy = m.vz = 0; m.walkSpeed = 0; continue; }
            } else {
                boolean keep = MobAI.tickMob(this, world, player, m, isNight, curDay, sun, toAdd, toExplode);
                if (!keep) { mit.remove(); continue; }
            }

            if (m.type != MOB_ENDER_DRAGON) {
                float diff = m.targetYaw - m.yaw;
                while (diff > Math.PI) diff -= Math.PI * 2;
                while (diff < -Math.PI) diff += Math.PI * 2;
                m.yaw += diff * (m.panicTimer > 0 ? 0.35f : 0.22f);

                if (m.riderPlayer) {
                    // Rider handles velocity directly via MobAI.controlMount
                } else {
                    float speed = m.panicTimer > 0 ? Math.max(0.118f, sp.speed * 1.4f) : sp.speed;
                    if (m.type == MOB_ENDERMAN && m.aggroTimer > 0) speed = sp.speed * 2.0f;
                    if (m.type == MOB_VINDICATOR && m.aggroTimer > 0) speed = 0.125f;
                    if (m.type == MOB_WOLF && m.aggroTimer > 0) speed = 0.135f;
                    if (m.type == MOB_SLIME || m.type == MOB_MAGMA_CUBE) speed = m.onGround ? 0f : sp.speed * 1.6f;
                    if (m.moving) {
                        m.vx += (-Math.sin(m.yaw) * speed - m.vx) * 0.35;
                        m.vz += (Math.cos(m.yaw) * speed - m.vz) * 0.35;
                    } else if (!sp.aquatic) {
                        m.vx *= 0.68; m.vz *= 0.68;
                    }
                }
            }

            if (sp.flying) {
                if (m.type != MOB_ENDER_DRAGON) m.wingPhase += 0.45f;
                if (m.noClip) {
                    m.x += m.vx; m.y += m.vy; m.z += m.vz;
                } else {
                    moveMobAxis(world, m, m.vx, 0, 0);
                    moveMobAxis(world, m, 0, m.vy, 0);
                    moveMobAxis(world, m, 0, 0, m.vz);
                }
            } else if (m.type == MOB_STRIDER) {
                // Walk cleanly on top of lava!
                int feetLava = world.getBlock((int) Math.floor(m.x), (int) Math.floor(m.y - 0.1), (int) Math.floor(m.z));
                if (feetLava == Block.LAVA) {
                    m.vy = Math.max(0, m.vy);
                    m.onGround = true;
                } else {
                    m.vy -= 0.055;
                }
                moveMobPhysics(world, m);
            } else if (sp.aquatic && m.type != MOB_DROWNED && m.type != MOB_TURTLE && m.type != MOB_AXOLOTL) {
                if (m.inWater) {
                    m.vx *= 0.92; m.vz *= 0.92; m.vy *= 0.90;
                } else {
                    m.vy -= 0.055;
                }
                moveMobPhysics(world, m);
            } else {
                if (m.inWater) {
                    if (m.type == MOB_DROWNED || m.type == MOB_AXOLOTL || m.type == MOB_TURTLE) {
                        m.vy *= 0.88;
                    } else if (sp.undead) {
                        // Undead mobs sink in water!
                        m.vy = Math.max(-0.08, m.vy - 0.02);
                    } else {
                        m.vy += 0.035;
                        if (m.vy > 0.12) m.vy = 0.12;
                    }
                    m.vx *= 0.85; m.vz *= 0.85;
                } else {
                    m.vy -= 0.055;
                }
                moveMobPhysics(world, m);
            }

            if (!sp.flying && (sp.aquatic || ((m.type == MOB_CHICKEN || m.type == MOB_PARROT) && !m.onGround))) {
                m.wingPhase += sp.aquatic ? 0.35f : 0.65f;
            }
            if (m.attackCooldown > prevAtkCd) m.attackAnim = 1.0f;
            else if (m.attackAnim > 0f) m.attackAnim = Math.max(0f, m.attackAnim - 0.16f);

            float targetSit = m.sitting ? 1.0f : 0.0f;
            m.sitAmount += (targetSit - m.sitAmount) * 0.25f;

            float targetHeadYaw = 0f, targetHeadPitch = 0f;
            if (player != null) {
                double dxH = player.x - m.x, dzH = player.z - m.z;
                double dSq = dxH * dxH + dzH * dzH;
                if (dSq > 0.04 && dSq < 100.0) {
                    float lookYaw = (float) Math.atan2(-dxH, dzH);
                    float relYaw = lookYaw - m.yaw;
                    while (relYaw > Math.PI) relYaw -= (float) (Math.PI * 2);
                    while (relYaw < -Math.PI) relYaw += (float) (Math.PI * 2);
                    targetHeadYaw = Math.max(-0.85f, Math.min(0.85f, relYaw));
                    double dyH = (player.y + 1.55) - (m.y + m.height * 0.82);
                    float relPitch = (float) Math.atan2(dyH, Math.sqrt(dSq));
                    targetHeadPitch = Math.max(-0.65f, Math.min(0.65f, relPitch));
                }
            }
            m.headYaw += (targetHeadYaw - m.headYaw) * 0.20f;
            m.headPitch += (targetHeadPitch - m.headPitch) * 0.20f;

            if (m.type == MOB_SLIME || m.type == MOB_MAGMA_CUBE) {
                if (!wasOnGround && m.onGround) m.squish = -0.55f;
                else if (wasOnGround && !m.onGround && m.vy > 0.05) m.squish = 0.35f;
                m.squish *= 0.68f;
            }

            double movedH = Math.hypot(m.x - m.prevX, m.z - m.prevZ);
            m.walkAnim += (float) movedH * 4.8f;
            float targetWs = (float) Math.min(1.0, movedH * 15.0);
            m.walkSpeed += (targetWs - m.walkSpeed) * 0.35f;
            if (m.walkSpeed < 0.01f) m.walkSpeed = 0f;
            if (m.y < Chunk.MIN_Y - 16) { m.health = 0; m.riderPlayer = false; mit.remove(); }
            }
        } finally {
            iteratingMobs = prevIter;
            if (!prevIter) flushDeferredMobs();
        }
        for (Mob c : toExplode) {
            float rad = c.charged ? 6.0f : 3.0f;
            explode(world, c.x, c.y + 0.5, c.z, rad, player, false, false, !AdaptedMods.protectTerrain);
        }
        if (!toAdd.isEmpty()) mobs.addAll(toAdd);

        // 3.4. End Crystals, Flying Eyes of Ender & Primed TNT tick
        for (int ci = 0; ci < endCrystals.size(); ci++) {
            endCrystals.get(ci).age += 1.0f;
        }
        if (!enderEyes.isEmpty()) {
            Iterator<EyeOfEnder> eIt = enderEyes.iterator();
            while (eIt.hasNext()) {
                EyeOfEnder ee = eIt.next();
                ee.prevX = ee.x; ee.prevY = ee.y; ee.prevZ = ee.z;
                ee.age++;
                double dx = ee.targetX - ee.x, dz = ee.targetZ - ee.z;
                double hDist = Math.hypot(dx, dz);
                if (hDist <= 14.0) {
                    // Close to/over stronghold: dive downward directly through blocks toward the portal room!
                    double dy = ee.targetY - ee.y;
                    double d3 = Math.max(0.05, Math.sqrt(dx * dx + dy * dy + dz * dz));
                    double step = Math.min(0.28, d3);
                    ee.x += dx / d3 * step;
                    ee.y += dy / d3 * step;
                    ee.z += dz / d3 * step;
                    if (d3 < 0.7 || ee.age >= ee.maxAge) {
                        if (ee.survive) spawnDrop(ee.x, ee.y, ee.z, new Item.Stack(Item.ENDER_EYE, 1));
                        else { Audio.enderEyeBreak(ee.x, ee.y, ee.z); spawnStyledParticles(ParticleArt.P_PORTAL, ee.x, ee.y, ee.z, 0xFF60E8B8, 18, 0.14f, true); }
                        eIt.remove(); continue;
                    }
                } else {
                    double stepH = Math.min(0.28, hDist);
                    ee.x += dx / hDist * stepH;
                    ee.z += dz / hDist * stepH;
                    double targetArcY = ee.startY + 3.2;
                    ee.y += Math.max(-0.04, Math.min(0.14, (targetArcY - ee.y) * 0.12));
                    if (ee.age >= ee.maxAge) {
                        if (ee.survive) spawnDrop(ee.x, ee.y, ee.z, new Item.Stack(Item.ENDER_EYE, 1));
                        else { Audio.enderEyeBreak(ee.x, ee.y, ee.z); spawnStyledParticles(ParticleArt.P_PORTAL, ee.x, ee.y, ee.z, 0xFF60E8B8, 18, 0.14f, true); }
                        eIt.remove(); continue;
                    }
                }
                spawnStyledParticles(ParticleArt.P_PORTAL, ee.x, ee.y, ee.z, rand.nextBoolean() ? 0xFFB040FF : 0xFF40FFA8, 2, 0.12f, true);
            }
        }
        if (!primedTnts.isEmpty()) {
            List<PrimedTnt> tntsToExplode = new ArrayList<>();
            Iterator<PrimedTnt> tIt = primedTnts.iterator();
            while (tIt.hasNext()) {
                PrimedTnt pt = tIt.next();
                pt.prevX = pt.x; pt.prevY = pt.y; pt.prevZ = pt.z;
                pt.vy -= 0.04;
                double nx = pt.x + pt.vx, ny = pt.y + pt.vy, nz = pt.z + pt.vz;
                if (!Block.solid[world.getBlock((int) Math.floor(nx), (int) Math.floor(pt.y + 0.1), (int) Math.floor(pt.z))]) pt.x = nx;
                else pt.vx = 0;
                if (!Block.solid[world.getBlock((int) Math.floor(pt.x), (int) Math.floor(pt.y + 0.1), (int) Math.floor(nz))]) pt.z = nz;
                else pt.vz = 0;
                if (Block.solid[world.getBlock((int) Math.floor(pt.x), (int) Math.floor(ny), (int) Math.floor(pt.z))]) {
                    if (pt.vy < 0) pt.y = Math.floor(ny) + 1.0;
                    pt.vy = 0; pt.vx *= 0.7; pt.vz *= 0.7;
                } else {
                    pt.y = ny;
                }
                if ((pt.fuse % 2) == 0) spawnStyledParticles(ParticleArt.P_SMOKE, pt.x, pt.y + 1.05, pt.z, 0xFFDDDDDD, 1, 0.14f, false);
                if (--pt.fuse <= 0) {
                    tIt.remove();
                    tntsToExplode.add(pt);
                }
            }
            for (PrimedTnt pt : tntsToExplode) {
                spawnExplosion(world, pt.x, pt.y + 0.49, pt.z, 4.0f, player, false, true);
            }
        }

        // 3.5. Thrown Splash Potions (Witch potions + Weakness + XP bottles)
        Iterator<ThrownPotion> potIt = potions.iterator();
        while (potIt.hasNext()) {
            ThrownPotion tp = potIt.next();
            tp.prevX = tp.x; tp.prevY = tp.y; tp.prevZ = tp.z;
            tp.age++;
            tp.vy -= 0.045;
            tp.x += tp.vx; tp.y += tp.vy; tp.z += tp.vz;
            int hitB = world.getBlock((int) Math.floor(tp.x), (int) Math.floor(tp.y), (int) Math.floor(tp.z));
            boolean hitEntity = false;
            if (tp.potionKind >= 1 && player.alive() && (world.gameMode == 0 || world.gameMode == 2)) {
                if (Math.abs(tp.x - player.x) < Player.HW + 0.4 && tp.y >= player.y && tp.y <= player.y + player.curHeight() + 0.4 && Math.abs(tp.z - player.z) < Player.HW + 0.4) hitEntity = true;
            }
            if (!hitEntity && tp.potionKind == 0) {
                for (Mob m : mobs) {
                    if (Math.abs(tp.x - m.x) < m.hw + 0.3 && tp.y >= m.y && tp.y <= m.y + m.height && Math.abs(tp.z - m.z) < m.hw + 0.3) { hitEntity = true; break; }
                }
            }
            if (Block.solid[hitB] || hitEntity || tp.age > 120) {
                Audio.splashPotion(tp.x, tp.y, tp.z);
                if (tp.potionKind > 0) {
                    int col = tp.potionKind == 1 ? 0xFF881111 : (tp.potionKind == 2 ? 0xFF44AA22 : (tp.potionKind == 3 ? 0xFF667799 : 0xFF666677));
                    spawnSparkles(tp.x, tp.y, tp.z, col, 16);
                    double pd = Math.sqrt((player.x - tp.x) * (player.x - tp.x)
                            + (player.y + 0.9 - tp.y) * (player.y + 0.9 - tp.y)
                            + (player.z - tp.z) * (player.z - tp.z));
                    if (pd < 4.0 && player.alive() && (world.gameMode == 0 || world.gameMode == 2)) {
                        if (tp.potionKind == 1) player.damage(world, this, 6f, 0, 0.1, 0, false);
                        else if (tp.potionKind == 2) player.applyPoison(900, 1);
                        else if (tp.potionKind == 3) player.slownessTicks = Math.max(player.slownessTicks, 1800);
                        else if (tp.potionKind == 4) player.applyEffect("weakness", 1800, 0, false);
                    }
                } else if (Potions.isSplash(tp.itemId)) {
                    spawnSparkles(tp.x, tp.y, tp.z, 0xFF000000 | Potions.colorForItem(tp.itemId), 20);
                    double pd = Math.sqrt((player.x - tp.x) * (player.x - tp.x)
                            + (player.y + 0.9 - tp.y) * (player.y + 0.9 - tp.y)
                            + (player.z - tp.z) * (player.z - tp.z));
                    if (pd < 4.0 && player.alive() && (world.gameMode == 0 || world.gameMode == 2)) {
                        float sc = (float) Math.max(0.25, 1.0 - pd / 4.0);
                        Potions.applyToPlayer(world, this, player, tp.itemId, tp.potionDurSec, tp.potionAmp, sc);
                    }
                    boolean prevPotIter = iteratingMobs;
                    iteratingMobs = true;
                    try {
                        for (int mi = 0; mi < mobs.size(); mi++) {
                            Mob m = mobs.get(mi);
                            if (!m.alive()) continue;
                            double dd = Math.sqrt((m.x - tp.x) * (m.x - tp.x) + (m.y + 0.8 - tp.y) * (m.y + 0.8 - tp.y) + (m.z - tp.z) * (m.z - tp.z));
                            if (dd < 4.5) {
                                float sc = (float) Math.max(0.25, 1.0 - dd / 4.5);
                                Potions.applyToMob(world, this, m, player, tp.itemId, tp.potionDurSec, tp.potionAmp, sc);
                            }
                        }
                    } finally {
                        iteratingMobs = prevPotIter;
                        if (!prevPotIter) {
                            mobs.removeIf(mm -> mm.health <= 0 && mm.deathTime == 0);
                            flushDeferredMobs();
                        }
                    }
                } else if (tp.itemId == Item.EXPERIENCE_BOTTLE) {
                    spawnSparkles(tp.x, tp.y, tp.z, 0xFF90FF40, 14);
                    spawnXpOrbs(tp.x, tp.y + 0.15, tp.z, 3 + rand.nextInt(9));
                }
                potIt.remove();
            }
        }

        // 4. Flying & Stuck Arrows (Skeleton, Stray, Bogged, Pillager & Player Bow/Crossbow)
        Iterator<Arrow> ait = arrows.iterator();
        while (ait.hasNext()) {
            Arrow a = ait.next();
            a.prevX = a.x; a.prevY = a.y; a.prevZ = a.z;
            a.age++;
            if (a.age > 300) { ait.remove(); continue; }
            if (a.stuck) { if (++a.stuckTicks > 140) ait.remove(); continue; }
            a.vy -= 0.042;
            a.vx *= 0.99; a.vz *= 0.99;
            int steps = Math.max(4, (int) Math.ceil(Math.sqrt(a.vx * a.vx + a.vy * a.vy + a.vz * a.vz) * 2.0));
            boolean hitSomething = false;
            for (int s = 0; s < steps; s++) {
                double nx = a.x + a.vx / steps, ny = a.y + a.vy / steps, nz = a.z + a.vz / steps;
                int hbx = (int) Math.floor(nx), hby = (int) Math.floor(ny), hbz = (int) Math.floor(nz);
                int hitBlockId = world.getBlock(hbx, hby, hbz);
                if (Block.solid[hitBlockId]) {
                    if (hitBlockId == Block.TARGET && world.redstone != null) {
                        double dx = Math.abs((nx - hbx) - 0.5), dy = Math.abs((ny - hby) - 0.5), dz = Math.abs((nz - hbz) - 0.5);
                        double off = Math.abs(a.vx)>=Math.max(Math.abs(a.vy),Math.abs(a.vz)) ? Math.max(dy,dz) : Math.abs(a.vy)>=Math.abs(a.vz) ? Math.max(dx,dz) : Math.max(dx,dy);
                        int pwr = Math.max(1, Math.min(15, 15 - (int) Math.floor(off * 28.0)));
                        world.redstone.triggerTarget(world, hbx, hby, hbz, pwr, 20, this);
                        if(a.fromPlayer && pwr==15 && Math.hypot(nx-player.x,nz-player.z)>=30) world.grantAdvancement("bullseye");
                    }
                    if (a.flame && hitBlockId == Block.TNT) {
                        world.setBlock(hbx, hby, hbz, Block.AIR, 0, true);
                        spawnPrimedTnt(hbx + 0.5, hby, hbz + 0.5, 80);
                        ait.remove(); hitSomething = true; break;
                    }
                    a.stuck = true; a.vx = a.vy = a.vz = 0;
                    Audio.arrowHit(a.x, a.y, a.z);
                    hitSomething = true;
                    break;
                }
                a.x = nx; a.y = ny; a.z = nz;
                if (a.flame && (a.age & 1) == 0) spawnStyledParticles(ParticleArt.P_FLAME, a.x, a.y, a.z, 0xFFFF8820, 1, 0.08f, true);
                for (int ci = 0; ci < endCrystals.size(); ci++) {
                    EndCrystal ec = endCrystals.get(ci);
                    if (ec.alive && Math.abs(a.x - ec.x) < 1.25 && Math.abs(a.y - (ec.y + 0.9)) < 1.25 && Math.abs(a.z - ec.z) < 1.25) {
                        destroyEndCrystal(world, ec, player);
                        ait.remove();
                        hitSomething = true;
                        break;
                    }
                }
                if (hitSomething) break;
                if (a.fromPlayer) {
                    boolean prevArrIter = iteratingMobs;
                    iteratingMobs = true;
                    try {
                        for (int mi = 0; mi < mobs.size(); mi++) {
                            Mob m = mobs.get(mi);
                            if (!m.alive() || (a.hitMobs != null && a.hitMobs.contains(m))) continue;
                            if (Math.abs(a.x - m.x) < m.hw + 0.2 && a.y >= m.y && a.y <= m.y + m.height + 0.15 && Math.abs(a.z - m.z) < m.hw + 0.2) {
                                if (m.type == MOB_ENDERMAN) {
                                    if (MobAI.teleportEndermanRandom(this, world, m)) {
                                        ait.remove();
                                        hitSomething = true;
                                        break;
                                    }
                                }
                                if (m.type == MOB_BREEZE) {
                                    a.vx = -a.vx; a.vy = -a.vy + 0.1; a.vz = -a.vz; a.fromPlayer = false;
                                    Audio.playGroup3D("mob/breeze/deflect", 0.8f, 0.9f, 1.15f, Audio.CAT_HOSTILE, m.x, m.y + 1.0, m.z, 20f);
                                    hitSomething = true; break;
                                }
                                if (a.flame) m.fireTicks = Math.max(m.fireTicks, 100);
                                if (a.arrowEffect == 3) m.effects.put("glowing", new int[]{200, 0});
                                double kbMul = 0.35 + 0.28 * a.punchLvl;
                                world.grantAdvancement("shoot_arrow");
                                hurtMob(m, a.damage, a.vx * kbMul, 0.22 + 0.06 * a.punchLvl, a.vz * kbMul, player, a.crit, true, false);
                                if (m.health <= 0) {
                                    if (a.fromCrossbow && world.gameMode!=1) {
                                        if(a.crossbowKills==null) a.crossbowKills=new HashSet<>();
                                        a.crossbowKills.add(m.type);
                                        if(a.crossbowKills.size()>=5) world.grantAdvancement("arbalistic");
                                        if(m.type==MOB_PHANTOM && ++a.phantomKills>=2) world.grantAdvancement("two_birds_one_arrow");
                                    }
                                    if (m.type==MOB_SKELETON && Math.hypot(m.x-player.x,m.z-player.z)>=50) {
                                        world.grantAdvancement("sniper");
                                    }
                                    if (a.fromCrossbow && m.type == MOB_PILLAGER) {
                                        world.grantAdvancement("whos_the_pillager_now");
                                    }
                                }
                                if (a.pierceLeft > 0) {
                                    a.pierceLeft--;
                                    if (a.hitMobs == null) a.hitMobs = new HashSet<>();
                                    a.hitMobs.add(m);
                                } else {
                                    ait.remove();
                                    hitSomething = true;
                                    break;
                                }
                            }
                        }
                    } finally {
                        iteratingMobs = prevArrIter;
                        if (!prevArrIter) {
                            mobs.removeIf(mm -> mm.health <= 0 && mm.deathTime == 0);
                            flushDeferredMobs();
                        }
                    }
                    if (hitSomething) break;
                } else {
                    for (int mi = 0; mi < mobs.size(); mi++) {
                        Mob m = mobs.get(mi);
                        if (!m.alive()) continue;
                        if (m.type != MOB_VILLAGER && m.type != MOB_WANDERING_TRADER && m.type != MOB_IRON_GOLEM) continue;
                        if (Math.abs(a.x - m.x) < m.hw + 0.2 && a.y >= m.y && a.y <= m.y + m.height + 0.15 && Math.abs(a.z - m.z) < m.hw + 0.2) {
                            hurtMob(m, a.damage, a.vx * 0.3, 0.2, a.vz * 0.3, null, false, true, false);
                            ait.remove();
                            hitSomething = true;
                            break;
                        }
                    }
                    if (hitSomething) break;
                    if (player.alive() && (world.gameMode == 0 || world.gameMode == 2)) {
                        if (Math.abs(a.x - player.x) < Player.HW + 0.15 && a.y >= player.y && a.y <= player.y + player.curHeight() && Math.abs(a.z - player.z) < Player.HW + 0.15) {
                            player.hurt(world, this, DamageSource.projectile(a.x, a.y, a.z), a.damage, a.vx * 0.32, 0.20, a.vz * 0.32);
                            if (a.arrowEffect == MobRegistry.PROJ_POISON_ARROW) player.applyPoison(80, 1);
                            else if (a.arrowEffect == MobRegistry.PROJ_SLOWNESS_ARROW) player.slownessTicks = Math.max(player.slownessTicks, 600);
                            ait.remove();
                            hitSomething = true;
                            break;
                        }
                    }
                }
            }
            if (!hitSomething) {
                if (!a.stuck && a.crit) spawnStyledParticles(ParticleArt.P_CRIT, a.x, a.y, a.z, 0xFFFFFFFF, 1, 0.04f, false);
                a.updateAngles();
            }
        }

        // 4.5. Extended Projectiles (Wind Charge, Fireballs, Wither Skulls, Shulker Bullets, Pearls, Snowballs, Eggs, Tridents, Spit)
        tickProjectiles(world, player);
        tickSpawners(world, player);
        tickMinecarts(world, player);
        tickBoats(world, player);
        tickFireworks(world, player);
        tickRaid(world, player);

        // 4.6. Fishing Bobber physics & bite countdown (100..600t - 100*lure, rain 2x, covered sky 0.5x)
        if (activeBobber != null) {
            FishingBobber b = activeBobber;
            b.prevX = b.x; b.prevY = b.y; b.prevZ = b.z;
            b.age++;
            Item.Stack rod = (player != null) ? (b.castOffhand ? player.offhand[0] : player.held()) : null;
            if (player == null || !player.alive() || Item.empty(rod) || rod.id != Item.FISHING_ROD
                    || Math.hypot(b.x - player.x, b.z - player.z) > 34.0) {
                activeBobber = null;
            } else if (b.hookedMob != null && b.hookedMob.alive() && mobs.contains(b.hookedMob)) {
                Mob hm = b.hookedMob;
                b.x = hm.x;
                b.y = hm.y + hm.height * 0.65;
                b.z = hm.z;
            } else {
                b.hookedMob = null;
                int bxF = (int) Math.floor(b.x), byF = (int) Math.floor(b.y), bzF = (int) Math.floor(b.z);
                boolean wasWater = b.inWater;
                b.inWater = Block.hasWater(world.getBlock(bxF, byF, bzF));
                if (!wasWater && b.inWater) {
                    Audio.splash(b.x, b.y, b.z);
                    spawnSparkles(b.x, b.y + 0.15, b.z, 0xFF88CCFF, 8);
                }
                if (b.inWater) {
                    b.vx *= 0.80; b.vz *= 0.80;
                    double targetY = Math.floor(b.y) + 0.86;
                    if (b.biting) b.vy = (targetY - 0.35 - b.y) * 0.35;
                    else b.vy = (targetY - b.y) * 0.25 + Math.sin(b.age * 0.15) * 0.008;
                    b.x += b.vx; b.y += b.vy; b.z += b.vz;
                    if (b.biting) {
                        if ((b.age & 1) == 0) spawnSparkles(b.x, b.y + 0.1, b.z, 0xFF66BBFF, 2);
                        if (--b.biteTicks <= 0) {
                            b.biting = false;
                            b.waitTicks = Math.max(20, (100 + rand.nextInt(501)) - b.lureLvl * 100);
                        }
                    } else if (b.fishApproachTicks > 0) {
                        b.fishApproachTicks--;
                        double dist = 0.08 * b.fishApproachTicks;
                        double ang = b.fishAngle + Math.sin(b.fishApproachTicks * 0.25) * 0.22;
                        b.fishX = b.x + Math.cos(ang) * dist;
                        b.fishY = Math.floor(b.y) + 0.88;
                        b.fishZ = b.z + Math.sin(ang) * dist;
                        spawnStyledParticles(ParticleArt.P_BUBBLE, b.fishX, b.fishY, b.fishZ, 0xCC88DDFF, 1, 0.02f, false);
                        if (b.fishApproachTicks <= 0) {
                            b.biting = true;
                            b.biteTicks = 35;
                            b.vy = -0.32;
                            Audio.splash(b.x, b.y, b.z);
                            spawnSparkles(b.x, b.y + 0.15, b.z, 0xFFFFFFFF, 10);
                        }
                    } else {
                        boolean rain = world.isOpenToRain(bxF, byF + 1, bzF);
                        boolean sky = world.getSkyLight(bxF, byF + 1, bzF) >= 15;
                        int step = rain ? 2 : (sky || (b.age & 1) == 0 ? 1 : 0);
                        b.waitTicks -= step;
                        if (b.waitTicks <= 0) {
                            b.fishApproachTicks = 20 + rand.nextInt(41);
                            b.fishAngle = rand.nextDouble() * Math.PI * 2.0;
                        }
                    }
                } else {
                    for (int mi = 0; mi < mobs.size(); mi++) {
                        Mob hm = mobs.get(mi);
                        if (hm.health > 0 && Math.abs(b.x - hm.x) <= hm.hw + 0.22 && Math.abs(b.z - hm.z) <= hm.hw + 0.22
                                && b.y >= hm.y && b.y <= hm.y + hm.height + 0.2) {
                            b.hookedMob = hm;
                            b.vx = b.vy = b.vz = 0;
                            break;
                        }
                    }
                    if (b.hookedMob == null) {
                        b.vy -= 0.04; b.vx *= 0.92; b.vz *= 0.92;
                        double nx = b.x + b.vx, ny = b.y + b.vy, nz = b.z + b.vz;
                        if (Block.solid[world.getBlock((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz))]) {
                            b.vx = b.vy = b.vz = 0;
                        } else {
                            b.x = nx; b.y = ny; b.z = nz;
                        }
                    }
                }
            }
        }

        // 5. Falling Blocks (Sand, Gravel, Concrete Powder -> Concrete, Anvil wear & landing damage, Dripstone, Dragon Egg)
        Iterator<FallingBlock> fit = fallingBlocks.iterator();
        while (fit.hasNext()) {
            FallingBlock fb = fit.next();
            fb.prevX = fb.x; fb.prevY = fb.y; fb.prevZ = fb.z;
            fb.age++;
            fb.vy = Math.max(-1.96, (fb.vy - 0.04) * 0.98);
            fb.vx *= 0.98;
            fb.vz *= 0.98;
            double nx = fb.x + fb.vx, ny = fb.y + fb.vy, nz = fb.z + fb.vz;
            fb.fallDistance += Math.abs(fb.vy);
            int curBx = (int) Math.floor(nx), curBz = (int) Math.floor(nz);

            // Concrete Powder hardens immediately on touching Water
            if (Block.isConcretePowder(fb.blockId)) {
                int chkY0 = (int) Math.floor(fb.y), chkY1 = (int) Math.floor(ny);
                int wY = Integer.MIN_VALUE;
                if (Block.hasWater(world.getBlock(curBx, chkY0, curBz))) wY = chkY0;
                else if (Block.hasWater(world.getBlock(curBx, chkY1, curBz))) wY = chkY1;
                if (wY != Integer.MIN_VALUE) {
                    int concId = Block.concreteForPowder(fb.blockId);
                    world.setBlock(curBx, wY, curBz, concId, 0, true);
                    Audio.place3D(concId, fb.x, wY + 0.5, fb.z);
                    fit.remove();
                    continue;
                }
            }

            if (ny < Chunk.MIN_Y || fb.age > 600) {
                if(fb.blockId==Block.POINTED_DRIPSTONE){
                    if(world.gameRules.doTileDrops)Dripstone.drop(this,fb.x,Math.max(Chunk.MIN_Y+1.2,fb.y),fb.z,fb.dripLength);
                } else if (!Block.isAnvil(fb.blockId)) {
                    spawnDrop(fb.x, Math.max(Chunk.MIN_Y + 1.2, fb.y), fb.z, new Item.Stack(fb.blockId, 1));
                }
                fit.remove();
                continue;
            }

            int fromY = (int) Math.floor(fb.y), toY = (int) Math.floor(ny);
            boolean landed = false;
            for (int cy = fromY; cy >= toY; cy--) {
                int blk = world.getBlock(curBx, cy, curBz);
                boolean pass = (blk == Block.AIR || Block.isLiquid(blk) || blk == Block.FIRE || Block.replaceable[blk]);
                if (Block.isAnvil(fb.blockId) && isFragileLandingBlock(blk)) {
                    world.setBlock(curBx, cy, curBz, Block.AIR, 0, true);
                    continue;
                }
                if (!pass) {
                    if (fb.blockId == Block.POINTED_DRIPSTONE) {
                        if (fb.fallDistance > 1.0) {
                            float dmg = Math.min(40f, (float) ((fb.fallDistance - 1.0) * 1.0));
                            if (player != null && Math.abs(player.x - fb.x) < 0.85 && Math.abs(player.z - fb.z) < 0.85
                                    && player.y <= fb.y + 1.2 && player.y + player.curHeight() >= cy) {
                                player.hurt(world, this, DamageSource.fallingStalactite(), dmg, 0, 0, 0);
                            }
                            boolean prevFbIter = iteratingMobs;
                            iteratingMobs = true;
                            try {
                                for (int mi = 0; mi < mobs.size(); mi++) {
                                    Mob m = mobs.get(mi);
                                    if (m.alive() && Math.abs(m.x - fb.x) < m.hw + 0.5 && Math.abs(m.z - fb.z) < m.hw + 0.5
                                            && m.y <= fb.y + 1.2 && m.y + m.height >= cy) {
                                        hurtMob(m, dmg, 0, 0, 0, null);
                                    }
                                }
                            } finally {
                                iteratingMobs = prevFbIter;
                                if (!prevFbIter) {
                                    mobs.removeIf(mm -> mm.health <= 0 && mm.deathTime == 0);
                                    flushDeferredMobs();
                                }
                            }
                        }
                        if(world.gameRules.doTileDrops)Dripstone.drop(this,fb.x,cy+1.05,fb.z,fb.dripLength);
                        spawnBlockParticles(curBx, cy + 1, curBz, Block.POINTED_DRIPSTONE, 6);
                        Audio.place3D(Block.DRIPSTONE_BLOCK, fb.x, cy + 1.0, fb.z);
                    } else if (Block.isAnvil(fb.blockId)) {
                        if (fb.fallDistance > 1.0) {
                            float dmg = Math.min(40f, (float) ((fb.fallDistance - 1.0) * 2.0));
                            if (player != null && Math.abs(player.x - fb.x) < 0.85 && Math.abs(player.z - fb.z) < 0.85
                                    && player.y <= fb.y + 1.2 && player.y + player.curHeight() >= cy) {
                                player.hurt(world, this, DamageSource.fallingAnvil((float) fb.fallDistance, fb.x, cy + 1.5, fb.z), dmg, 0, 0, 0);
                            }
                            boolean prevFbIter = iteratingMobs;
                            iteratingMobs = true;
                            try {
                                for (int mi = 0; mi < mobs.size(); mi++) {
                                    Mob m = mobs.get(mi);
                                    if (m.alive() && Math.abs(m.x - fb.x) < m.hw + 0.5 && Math.abs(m.z - fb.z) < m.hw + 0.5
                                            && m.y <= fb.y + 1.2 && m.y + m.height >= cy) {
                                        hurtMob(m, dmg, 0, 0, 0, null);
                                    }
                                }
                            } finally {
                                iteratingMobs = prevFbIter;
                                if (!prevFbIter) {
                                    mobs.removeIf(mm -> mm.health <= 0 && mm.deathTime == 0);
                                    flushDeferredMobs();
                                }
                            }
                        }
                        int placedAnvil = fb.blockId;
                        if (fb.fallDistance > 1.0 && rand.nextDouble() < (fb.fallDistance - 1.0) * 0.05) {
                            placedAnvil = Block.degradeAnvil(placedAnvil);
                        }
                        if (placedAnvil == 0) {
                            Audio.anvilDestroy(fb.x, cy + 1.0, fb.z);
                            spawnBlockParticles(curBx, cy + 1, curBz, Block.DAMAGED_ANVIL, 12);
                        } else if (Block.solid[blk]) {
                            int py = cy + 1;
                            int dest = world.getBlock(curBx, py, curBz);
                            if (World.isFallThrough(dest) || isFragileLandingBlock(dest)) {
                                world.setBlock(curBx, py, curBz, placedAnvil, fb.meta, true);
                                Audio.anvilLand(fb.x, py + 0.5, fb.z);
                            } else {
                                spawnDrop(fb.x, py + 0.35, fb.z, new Item.Stack(placedAnvil, 1));
                            }
                        } else {
                            spawnDrop(fb.x, cy + 0.35, fb.z, new Item.Stack(placedAnvil, 1));
                        }
                    } else if (Block.solid[blk]) {
                        int py = cy + 1;
                        int dest = world.getBlock(curBx, py, curBz);
                        if (World.isFallThrough(dest)) {
                            int placeId = (Block.isConcretePowder(fb.blockId) && Block.hasWater(dest))
                                    ? Block.concreteForPowder(fb.blockId) : fb.blockId;
                            world.setBlock(curBx, py, curBz, placeId, fb.meta, true);
                            Audio.place3D(placeId, fb.x, py + 0.5, fb.z);
                        } else {
                            spawnDrop(fb.x, py + 0.35, fb.z, new Item.Stack(fb.blockId, 1));
                        }
                    } else {
                        spawnDrop(fb.x, cy + 0.35, fb.z, new Item.Stack(fb.blockId, 1));
                    }
                    fit.remove(); landed = true; break;
                }
            }
            if (!landed) { fb.x = nx; fb.y = ny; fb.z = nz; }
        }

        // 5.5. Lit Campfire rising smoke (10 blocks normal, ~24 blocks over Hay Bale), embers & ambient crackle
        if (player != null && (world.totalTicks & 1) == 0) {
            int pcx = ((int) Math.floor(player.x)) >> 4, pcz = ((int) Math.floor(player.z)) >> 4;
            for (int dcz = -2; dcz <= 2; dcz++) {
                for (int dcx = -2; dcx <= 2; dcx++) {
                    Chunk ch = world.getChunk(pcx + dcx, pcz + dcz);
                    if (ch == null) continue;
                    int[] locs = ch.campfirePositions;
                    if (locs == null || locs.length == 0) continue;
                    for (int loc : locs) {
                        int blk = ch.blocks[loc] & 0xFFFF;
                        if (blk != Block.CAMPFIRE && blk != Block.SOUL_CAMPFIRE) continue;
                        if ((ch.meta[loc] & 4) != 0) continue;
                        int wx = (ch.cx << 4) + (loc & 15), ly = (loc >> 8) + Chunk.MIN_Y, wz = (ch.cz << 4) + ((loc >> 4) & 15);
                        double dxp = (wx + 0.5) - player.x, dzp = (wz + 0.5) - player.z;
                        double d2 = dxp * dxp + dzp * dzp;
                        if (d2 > 1296.0) continue; // within 36 blocks
                        if (rand.nextInt(4) == 0) {
                            boolean hayBelow = world.getBlock(wx, ly - 1, wz) == Block.HAY_BLOCK;
                            particles.add(new Particle(
                                    (float) (wx + 0.5 + (rand.nextFloat() - 0.5f) * 0.25f),
                                    (float) (ly + 0.65f),
                                    (float) (wz + 0.5 + (rand.nextFloat() - 0.5f) * 0.25f),
                                    (rand.nextFloat() - 0.5f) * 0.012f, 0.068f, (rand.nextFloat() - 0.5f) * 0.012f,
                                    0.34f, hayBelow ? 9.5f : 4.2f, 0xCC707070, false, ParticleArt.P_SMOKE, false));
                        }
                        if (rand.nextInt(14) == 0) {
                            int eCol = (blk == Block.SOUL_CAMPFIRE) ? 0xFF33EEFF : 0xFFFF8820;
                            particles.add(new Particle(
                                    (float) (wx + 0.5 + (rand.nextFloat() - 0.5f) * 0.35f),
                                    (float) (ly + 0.35f),
                                    (float) (wz + 0.5 + (rand.nextFloat() - 0.5f) * 0.35f),
                                    (rand.nextFloat() - 0.5f) * 0.03f, 0.045f + rand.nextFloat() * 0.03f, (rand.nextFloat() - 0.5f) * 0.03f,
                                    0.09f, 0.7f, eCol, false, ParticleArt.P_FLAME, true));
                        }
                        if (d2 < 196.0 && rand.nextInt(90) == 0) {
                            Audio.campfireCrackle(wx + 0.5, ly + 0.5, wz + 0.5);
                        }
                    }
                }
            }
        }

        // 5.6. Active Redstone Wire, Torch & Soul Torch ambient particles
        if (player != null && (world.totalTicks & 1) == 0) {
            int pbx = (int) Math.floor(player.x), pby = (int) Math.floor(player.y), pbz = (int) Math.floor(player.z);
            for (int i = 0; i < 32; i++) {
                int rx = pbx + rand.nextInt(25) - 12;
                int ry = pby + rand.nextInt(17) - 8;
                int rz = pbz + rand.nextInt(25) - 12;
                if (ry <= Chunk.MIN_Y || ry >= Chunk.MAX_Y) continue;
                int bid = world.getBlock(rx, ry, rz);
                if (bid == Block.REDSTONE_WIRE || bid == Block.REDSTONE_TORCH) {
                    int pwr = (bid == Block.REDSTONE_WIRE) ? (world.getMeta(rx, ry, rz) & 15) : 15;
                    if (pwr > 0) {
                        float f = pwr / 15f;
                        int rr = (int) (85 + 170 * f), gg = (int) (26 * f * f), bb = (int) (26 * f * f);
                        int col = 0xFF000000 | (rr << 16) | (gg << 8) | bb;
                        double tx = rx + 0.5, ty = ry + 0.70, tz = rz + 0.5;
                        if (bid == Block.REDSTONE_WIRE) {
                            tx += (rand.nextFloat() - 0.5f) * 0.45f;
                            ty = ry + 0.14 + rand.nextFloat() * 0.12;
                            tz += (rand.nextFloat() - 0.5f) * 0.45f;
                        } else {
                            int wm = world.getMeta(rx, ry, rz) & 7;
                            if (wm == 1) { tx = rx + 0.27; ty = ry + 0.82; }
                            else if (wm == 2) { tx = rx + 0.73; ty = ry + 0.82; }
                            else if (wm == 3) { ty = ry + 0.82; tz = rz + 0.27; }
                            else if (wm == 4) { ty = ry + 0.82; tz = rz + 0.73; }
                        }
                        particles.add(new Particle((float) tx, (float) ty, (float) tz,
                                0f, 0.006f, 0f, 0.14f, 0.55f + rand.nextFloat() * 0.35f, col, false, ParticleArt.P_REDSTONE, true));
                    }
                } else if (bid == Block.TORCH || bid == Block.SOUL_TORCH) {
                    int wm = world.getMeta(rx, ry, rz) & 7;
                    double tx = rx + 0.5, ty = ry + 0.70, tz = rz + 0.5;
                    if (wm == 1) { tx = rx + 0.27; ty = ry + 0.82; }
                    else if (wm == 2) { tx = rx + 0.73; ty = ry + 0.82; }
                    else if (wm == 3) { ty = ry + 0.82; tz = rz + 0.27; }
                    else if (wm == 4) { ty = ry + 0.82; tz = rz + 0.73; }
                    int fCol = (bid == Block.SOUL_TORCH) ? 0xFF3CE6FF : 0xFFFFAA30;
                    particles.add(new Particle((float) tx, (float) ty, (float) tz,
                            0f, 0.005f, 0f, 0.13f, 0.42f + rand.nextFloat() * 0.2f, fCol, false, ParticleArt.P_FLAME, true));
                    if (rand.nextInt(3) == 0) {
                        particles.add(new Particle((float) tx, (float) (ty + 0.04), (float) tz,
                                0f, 0.022f, 0f, 0.11f, 0.45f, 0xBB606060, false, ParticleArt.P_SMOKE, false));
                    }
                }
            }
        }

        // Lightning bolts lifetime decay
        if (!lightningBolts.isEmpty()) {
            Iterator<LightningBolt> lit = lightningBolts.iterator();
            while (lit.hasNext()) {
                LightningBolt lb = lit.next();
                if (--lb.ticks <= 0) lit.remove();
            }
        }

        // 6. Particles
        Iterator<Particle> pit = particles.iterator();
        while (pit.hasNext()) {
            Particle p = pit.next();
            p.prevX = p.x; p.prevY = p.y; p.prevZ = p.z;
            p.age += 0.05f;
            if (p.age >= p.life) { pit.remove(); continue; }
            if (p.gravity) p.vy -= 0.042f;
            float nx = p.x + p.vx, ny = p.y + p.vy, nz = p.z + p.vz;
            if (p.gravity && Block.solid[world.getBlock((int) Math.floor(p.x), (int) Math.floor(ny), (int) Math.floor(p.z))]) {
                p.vy = -p.vy * 0.25f; p.vx *= 0.65f; p.vz *= 0.65f;
            } else { p.y = ny; }
            p.x = nx; p.z = nz; p.vx *= 0.92f; p.vz *= 0.92f;
        }
    }

    private void moveMobPhysics(World world, Mob m) {
        boolean hitH = moveMobAxis(world, m, m.vx, 0, 0) | moveMobAxis(world, m, 0, 0, m.vz);
        if (hitH && (m.type == MOB_SPIDER || m.type == MOB_CAVE_SPIDER)) {
            m.vy = 0.20;
        } else if (hitH && m.onGround && (m.moving || m.riderPlayer)) {
            m.vy = (m.type == MOB_CAMEL) ? 0.50 : 0.34;
        }
        m.onGround = false;
        if (moveMobAxis(world, m, 0, m.vy, 0)) {
            if (m.vy < 0) m.onGround = true;
            m.vy = 0;
        }
    }

    private static final int[] FW_PALETTE = {
            0xFFFF3355, 0xFF33EEFF, 0xFFFFDD33, 0xFF55FF66, 0xFFFF55FF, 0xFFFF8822, 0xFF7799FF, 0xFFFFFFFF
    };

    public void spawnFirework(double x, double y, double z) {
        spawnFirework(x,y,z,0,.05,0,false,false,4 | rand.nextInt(16)<<5 | rand.nextInt(16)<<9);
    }

    public int spawnFirework(double x, double y, double z, double vx, double vy, double vz,
                             boolean horizontal, boolean attached, int data) {
        if (!horizontal && !attached) {
            vx = rand.nextGaussian() * .0023;
            vz = rand.nextGaussian() * .0023;
        }
        int life = Item.rocketLife(data, rand);
        FireworkRocket rocket = new FireworkRocket(x,y,z,vx,vy,vz,life,
                MobRegistry.DYE_COLORS[(data>>5)&15], MobRegistry.DYE_COLORS[(data>>9)&15], horizontal);
        rocket.stars = Item.rocketStars(data);
        rocket.attached = attached;
        fireworks.add(rocket);
        Audio.fireworkLaunch(x,y,z);
        return life;
    }

    private void tickFireworks(World world, Player player) {
        if (fireworks.isEmpty()) return;
        for (Iterator<FireworkRocket> it = fireworks.iterator(); it.hasNext(); ) {
            FireworkRocket fw = it.next();
            fw.prevX = fw.x; fw.prevY = fw.y; fw.prevZ = fw.z;
            fw.age++;
            if (fw.attached) {
                fw.x = player.x; fw.y = player.y + .35; fw.z = player.z;
            } else if (!fw.horizontal) {
                fw.vx *= 1.15;
                fw.vz *= 1.15;
                fw.vy += .04;
            }
            boolean hit = false;
            int steps = fw.attached ? 0 : (int)Math.ceil(4 * Math.max(1, Math.max(Math.abs(fw.vy), Math.hypot(fw.vx, fw.vz))));
            for (int step = 0; step < steps; step++) {
                fw.x += fw.vx/steps; fw.y += fw.vy/steps; fw.z += fw.vz/steps;
                hit = Block.solid[world.getBlock((int)Math.floor(fw.x),(int)Math.floor(fw.y),(int)Math.floor(fw.z))];
                if (hit) break;
                if (fw.horizontal) {
                    for (Mob mob : mobs) {
                        if (mob.alive() && Math.abs(fw.x-mob.x) < mob.hw+.25 && Math.abs(fw.z-mob.z) < mob.hw+.25
                                && fw.y >= mob.y && fw.y <= mob.y+mob.height+.25) { hit = true; break; }
                    }
                    if (hit) break;
                }
            }
            if (fw.attached && fw.age < fw.maxAge) continue;
            // Sparkling rocket exhaust trail every tick
            particles.add(new Particle((float) fw.x, (float) fw.y - 0.15f, (float) fw.z,
                    (rand.nextFloat() - 0.5f) * 0.06f, -0.06f - rand.nextFloat() * 0.05f, (rand.nextFloat() - 0.5f) * 0.06f,
                    0.11f, 0.35f + rand.nextFloat() * 0.25f, 0xFFFFF4CC, false, ParticleArt.P_GLOW, true));
            if ((fw.age & 1) == 0) {
                particles.add(new Particle((float) fw.x, (float) fw.y - 0.2f, (float) fw.z,
                        (rand.nextFloat() - 0.5f) * 0.04f, -0.03f, (rand.nextFloat() - 0.5f) * 0.04f,
                        0.12f, 0.45f, 0xFFCCCCCC, false, ParticleArt.P_SMOKE, false));
            }
            if (hit || fw.age >= fw.maxAge) {
                if (fw.stars == 0) { it.remove(); continue; }
                Audio.fireworkBlast(fw.x, fw.y, fw.z);
                float damage = 5 + 2 * fw.stars;
                double distance = Math.sqrt(Math.pow(player.x-fw.x,2) + Math.pow(player.y+.35-fw.y,2) + Math.pow(player.z-fw.z,2));
                if (distance < 5 && world.gameMode != 1 && world.gameMode != 3
                        && rayVisible(world,fw.x,fw.y,fw.z,player.x,player.eyeY(),player.z))
                    player.hurt(world,this,DamageSource.explosion(fw.x,fw.y,fw.z),
                            damage * (float)Math.sqrt(1-distance/5),0,0,0);
                {
                    boolean prevFwIter = iteratingMobs;
                    iteratingMobs = true;
                    try {
                        for (int mi = 0; mi < mobs.size(); mi++) {
                            Mob m = mobs.get(mi);
                            if (!m.alive()) continue;
                            double d2 = (m.x - fw.x) * (m.x - fw.x) + (m.y + m.height * 0.5 - fw.y) * (m.y + m.height * 0.5 - fw.y) + (m.z - fw.z) * (m.z - fw.z);
                            if (d2 <= 25 && rayVisible(world,fw.x,fw.y,fw.z,m.x,m.y+m.height*.5,m.z)) {
                                double d = Math.max(0.25, Math.sqrt(d2));
                                hurtMob(m, damage * (float)Math.sqrt(1-d/5), (m.x - fw.x) / d * 0.45, 0.22, (m.z - fw.z) / d * 0.45, player, false, true, false);
                            }
                        }
                    } finally {
                        iteratingMobs = prevFwIter;
                        if (!prevFwIter) {
                            mobs.removeIf(mm -> mm.health <= 0 && mm.deathTime == 0);
                            flushDeferredMobs();
                        }
                    }
                }
                // Multi-color spherical star burst explosion!
                for (int i = 0; i < 40; i++) {
                    double theta = rand.nextDouble() * Math.PI * 2.0;
                    double phi = Math.acos(2.0 * rand.nextDouble() - 1.0);
                    float sp = 0.24f + rand.nextFloat() * 0.26f;
                    float pvX = (float) (Math.sin(phi) * Math.cos(theta)) * sp;
                    float pvY = (float) Math.cos(phi) * sp;
                    float pvZ = (float) (Math.sin(phi) * Math.sin(theta)) * sp;
                    int col = (i % 3 == 0) ? fw.color2 : fw.color1;
                    int kind = (i % 4 == 0) ? ParticleArt.P_SPARKLE : ParticleArt.P_GLOW;
                    particles.add(new Particle((float) fw.x, (float) fw.y, (float) fw.z,
                            pvX, pvY, pvZ, 0.18f + rand.nextFloat() * 0.12f,
                            0.75f + rand.nextFloat() * 0.55f, col, true, kind, true));
                }
                it.remove();
            }
        }
    }

    public Minecart spawnMinecart(int itemId, double x, double y, double z) {
        Minecart mc = new Minecart(itemId, x, y, z);
        minecarts.add(mc);
        return mc;
    }

    public Minecart raycastMinecart(double ox, double oy, double oz, double dx, double dy, double dz, double maxDist) {
        Minecart best = null;
        double bestT = maxDist;
        for (Minecart mc : minecarts) {
            double cx = mc.x, cy = mc.y + 0.35, cz = mc.z;
            double lx = cx - ox, ly = cy - oy, lz = cz - oz;
            double proj = lx * dx + ly * dy + lz * dz;
            if (proj < 0 || proj > bestT) continue;
            double px = ox + dx * proj - cx, py = oy + dy * proj - cy, pz = oz + dz * proj - cz;
            if (px * px + py * py + pz * pz <= 0.65 * 0.65) {
                bestT = proj;
                best = mc;
            }
        }
        return best;
    }

    public boolean hitMinecart(World world, Minecart mc, Player player) {
        if (mc == null || !minecarts.contains(mc)) return false;
        mc.hurtTime = 8;
        mc.damage += (world.gameMode == 1 ? 100f : 40f);
        Audio.playGroup3D("dig/stone", 0.7f, 1.1f, 1.3f, Audio.CAT_BLOCK, mc.x, mc.y + 0.3, mc.z, 16f);
        if (mc.damage >= 40f) {
            if (mc.riderIsPlayer && player != null) {
                player.sittingInVehicle = false;
                player.y = player.prevY = mc.y + 0.4;
            }
            minecarts.remove(mc);
            if (world.gameMode != 1) spawnDrop(mc.x, mc.y + 0.3, mc.z, new Item.Stack(mc.itemId, 1));
            return true;
        }
        return true;
    }

    private void tickMinecarts(World world, Player player) {
        if (minecarts.isEmpty()) return;
        for (Iterator<Minecart> mit = minecarts.iterator(); mit.hasNext(); ) {
            Minecart mc = mit.next();
            mc.prevX = mc.x; mc.prevY = mc.y; mc.prevZ = mc.z;
            mc.prevYaw = mc.yaw;
            if (mc.soundCooldown > 0) mc.soundCooldown--;
            if (mc.hurtTime > 0) mc.hurtTime--;
            if (mc.damage > 0) mc.damage = Math.max(0f, mc.damage - 1f);
            if (mc.riderIsPlayer && player != null && player.ridingMob != null) {
                mc.riderIsPlayer = false;
                player.sittingInVehicle = false;
            }

            if (mc.itemId == Item.FURNACE_MINECART && mc.fuelTicks > 0) {
                mc.fuelTicks--;
                mc.vx += mc.pushX * 0.025;
                mc.vz += mc.pushZ * 0.025;
                if ((mc.fuelTicks & 3) == 0) {
                    particles.add(new Particle((float) mc.x, (float) mc.y + 0.9f, (float) mc.z,
                            (rand.nextFloat() - 0.5f) * 0.02f, 0.05f, (rand.nextFloat() - 0.5f) * 0.02f,
                            0.14f, 0.6f, 0xFF777777, false, ParticleArt.P_SMOKE, false));
                }
            }
            if (mc.itemId == Item.TNT_MINECART && mc.tntFuse >= 0) {
                mc.tntFuse--;
                if ((mc.tntFuse & 1) == 0) {
                    particles.add(new Particle((float) mc.x, (float) mc.y + 0.95f, (float) mc.z,
                            0f, 0.06f, 0f, 0.14f, 0.5f, 0xFFDDDDDD, false, ParticleArt.P_SMOKE, false));
                }
                if (mc.tntFuse <= 0) {
                    spawnExplosion(world, mc.x, mc.y + 0.4, mc.z, 4.0f, player, false, true);
                    mit.remove();
                    continue;
                }
            }

            int bx = (int) Math.floor(mc.x), by = (int) Math.floor(mc.y), bz = (int) Math.floor(mc.z);
            int bHere = world.getBlock(bx, by, bz);
            if (!Block.isRail(bHere) && Block.isRail(world.getBlock(bx, by - 1, bz))) {
                by--;
                bHere = world.getBlock(bx, by, bz);
            }
            boolean onRail = Block.isRail(bHere);

            if (mc.riderIsPlayer && player != null) {
                if (player.sneaking || !player.alive()) {
                    mc.riderIsPlayer = false;
                    player.sittingInVehicle = false;
                    player.y = player.prevY = mc.y + 0.4;
                } else {
                    // Forward/backward drive input while riding
                    if (Input.down(Settings.keyForward)) {
                        mc.vx += -Math.sin(player.yaw) * 0.035;
                        mc.vz += -Math.cos(player.yaw) * 0.035;
                    } else if (Input.down(Settings.keyBack)) {
                        mc.vx += Math.sin(player.yaw) * 0.025;
                        mc.vz += Math.cos(player.yaw) * 0.025;
                    }
                }
            } else if (player != null && player.alive() && !player.sittingInVehicle) {
                // Push minecart when player walks into it
                double ddx = mc.x - player.x, ddz = mc.z - player.z;
                double dist = Math.hypot(ddx, ddz);
                if (dist > 0.01 && dist < 0.85 && Math.abs(mc.y - player.y) < 1.2) {
                    mc.vx += (ddx / dist) * 0.055;
                    mc.vz += (ddz / dist) * 0.055;
                }
            }

            if (onRail) {
                int rawMeta = world.getMeta(bx, by, bz);
                int meta = (bHere == Block.POWERED_RAIL || bHere == Block.DETECTOR_RAIL || bHere == Block.ACTIVATOR_RAIL)
                        ? (rawMeta & 7) : (rawMeta & 15);
                // Snap gently to rail axis & height
                if (meta == 0 || meta == 4 || meta == 5) { // N-S
                    mc.x += (bx + 0.5 - mc.x) * 0.45;
                    mc.vx *= 0.25;
                } else if (meta == 1 || meta == 2 || meta == 3) { // E-W
                    mc.z += (bz + 0.5 - mc.z) * 0.45;
                    mc.vz *= 0.25;
                } else if (meta >= 6 && meta <= 9) { // Corner rail smooth turn
                    double spd = Math.hypot(mc.vx, mc.vz);
                    if (spd > 0.01) {
                        double lx = mc.x - (bx + 0.5), lz = mc.z - (bz + 0.5);
                        if (meta == 6) { // S-E
                            if (Math.abs(mc.vx) > Math.abs(mc.vz) && mc.vx < 0) { mc.vz = spd; mc.vx = 0; }
                            else if (Math.abs(mc.vz) >= Math.abs(mc.vx) && mc.vz < 0) { mc.vx = spd; mc.vz = 0; }
                        } else if (meta == 7) { // S-W
                            if (Math.abs(mc.vx) > Math.abs(mc.vz) && mc.vx > 0) { mc.vz = spd; mc.vx = 0; }
                            else if (Math.abs(mc.vz) >= Math.abs(mc.vx) && mc.vz < 0) { mc.vx = -spd; mc.vz = 0; }
                        } else if (meta == 8) { // N-W
                            if (Math.abs(mc.vx) > Math.abs(mc.vz) && mc.vx > 0) { mc.vz = -spd; mc.vx = 0; }
                            else if (Math.abs(mc.vz) >= Math.abs(mc.vx) && mc.vz > 0) { mc.vx = -spd; mc.vz = 0; }
                        } else if (meta == 9) { // N-E
                            if (Math.abs(mc.vx) > Math.abs(mc.vz) && mc.vx < 0) { mc.vz = -spd; mc.vx = 0; }
                            else if (Math.abs(mc.vz) >= Math.abs(mc.vx) && mc.vz > 0) { mc.vx = spd; mc.vz = 0; }
                        }
                    }
                }
                // Ascending rail height interpolation
                double railY = by + 0.0625;
                if (meta == 2) railY = by + 0.0625 + Math.max(0.0, Math.min(1.0, mc.x - bx));
                else if (meta == 3) railY = by + 0.0625 + Math.max(0.0, Math.min(1.0, 1.0 - (mc.x - bx)));
                else if (meta == 4) railY = by + 0.0625 + Math.max(0.0, Math.min(1.0, 1.0 - (mc.z - bz)));
                else if (meta == 5) railY = by + 0.0625 + Math.max(0.0, Math.min(1.0, mc.z - bz));
                mc.y = railY;
                mc.vy = 0;
                // Gravity on slopes
                if (meta == 2) mc.vx -= 0.008;
                else if (meta == 3) mc.vx += 0.008;
                else if (meta == 4) mc.vz += 0.008;
                else if (meta == 5) mc.vz -= 0.008;

                // Powered, Detector, and Activator Rails
                if (bHere == Block.POWERED_RAIL) {
                    boolean pwr = (rawMeta & 8) != 0 || world.redstone.isBlockPowered(world, bx, by, bz);
                    if (pwr) {
                        double sp0 = Math.hypot(mc.vx, mc.vz);
                        if (sp0 < 0.03) {
                            if (meta == 1 || meta == 2 || meta == 3) {
                                boolean blkPos = Block.isFullCube(world.getBlock(bx + 1, by, bz));
                                boolean blkNeg = Block.isFullCube(world.getBlock(bx - 1, by, bz));
                                if (blkPos && !blkNeg) mc.vx -= 0.14;
                                else if (blkNeg && !blkPos) mc.vx += 0.14;
                                else mc.vx += (Math.sin(mc.yaw) >= 0 ? 0.12 : -0.12);
                            } else {
                                boolean blkPos = Block.isFullCube(world.getBlock(bx, by, bz + 1));
                                boolean blkNeg = Block.isFullCube(world.getBlock(bx, by, bz - 1));
                                if (blkPos && !blkNeg) mc.vz -= 0.14;
                                else if (blkNeg && !blkPos) mc.vz += 0.14;
                                else mc.vz += (Math.cos(mc.yaw) >= 0 ? 0.12 : -0.12);
                            }
                        } else {
                            mc.vx += (mc.vx / sp0) * 0.06;
                            mc.vz += (mc.vz / sp0) * 0.06;
                        }
                    } else {
                        mc.vx *= 0.45; mc.vz *= 0.45;
                    }
                } else if (bHere == Block.DETECTOR_RAIL) {
                    if ((rawMeta & 8) == 0) world.setBlock(bx, by, bz, Block.DETECTOR_RAIL, rawMeta | 8, true);
                    world.redstone.scheduleTick(world, bx, by, bz, Block.DETECTOR_RAIL, 20);
                } else if (bHere == Block.ACTIVATOR_RAIL) {
                    boolean pwr = (rawMeta & 8) != 0 || world.redstone.isBlockPowered(world, bx, by, bz);
                    if (pwr) {
                        if (mc.riderIsPlayer) {
                            mc.riderIsPlayer = false;
                            if (player != null) {
                                player.sittingInVehicle = false;
                                player.y = player.prevY = mc.y + 0.5;
                            }
                        }
                        if (mc.itemId == Item.TNT_MINECART && mc.tntFuse <= 0) {
                            mc.tntFuse = 80;
                            Audio.tntFuse(mc.x, mc.y, mc.z);
                        }
                    }
                }

                double maxSpd = 0.42;
                double sp = Math.hypot(mc.vx, mc.vz);
                if (sp > maxSpd) { mc.vx = mc.vx / sp * maxSpd; mc.vz = mc.vz / sp * maxSpd; }
                if (sp > 0.04 && mc.soundCooldown <= 0) {
                    boolean underwater = bHere == Block.WATER || world.getBlock(bx, by + 1, bz) == Block.WATER;
                    mc.soundCooldown = underwater ? 240 : (mc.riderIsPlayer ? 105 : 34);
                    Audio.minecartRoll(mc.x, mc.y + 0.3, mc.z, mc.riderIsPlayer, underwater);
                }
                mc.vx *= 0.985; mc.vz *= 0.985;
                if (Math.abs(mc.vx) < 0.001) mc.vx = 0;
                if (Math.abs(mc.vz) < 0.001) mc.vz = 0;
            } else {
                mc.vy -= 0.04;
                mc.vx *= 0.5; mc.vz *= 0.5;
            }

            double nx = mc.x + mc.vx, ny = mc.y + mc.vy, nz = mc.z + mc.vz;
            if (!Block.solid[world.getBlock((int) Math.floor(nx), (int) Math.floor(mc.y + 0.35), (int) Math.floor(mc.z))]) mc.x = nx; else mc.vx = 0;
            if (!Block.solid[world.getBlock((int) Math.floor(mc.x), (int) Math.floor(mc.y + 0.35), (int) Math.floor(nz))]) mc.z = nz; else mc.vz = 0;
            if (!onRail) {
                if (Block.solid[world.getBlock((int) Math.floor(mc.x), (int) Math.floor(ny), (int) Math.floor(mc.z))]) {
                    mc.y = Math.floor(ny) + 1.0;
                    mc.vy = 0;
                } else {
                    mc.y = ny;
                }
            }
            if (Math.hypot(mc.vx, mc.vz) > 0.01) {
                mc.yaw = (float) Math.atan2(mc.vx, mc.vz);
            }
            if (mc.riderIsPlayer && player != null) {
                player.prevX = mc.prevX;
                player.prevY = mc.prevY + 0.04;
                player.prevZ = mc.prevZ;
                player.x = mc.x;
                player.y = mc.y + 0.04;
                player.z = mc.z;
                player.vx = mc.vx; player.vy = 0; player.vz = mc.vz;
                player.fallDistance = 0; player.falling = false; player.onGround = true;
                player.sittingInVehicle = true;
            }
        }
    }

    public boolean isPlayerInVehicle() {
        for (Minecart mc : minecarts) if (mc.riderIsPlayer) return true;
        for (Boat b : boats) if (b.riderIsPlayer) return true;
        return false;
    }

    public void dismountVehicles() {
        for (Minecart mc : minecarts) mc.riderIsPlayer = false;
        for (Boat b : boats) b.riderIsPlayer = false;
    }

    public Boat spawnBoat(int itemId, double x, double y, double z, float yaw) {
        Boat b = new Boat(itemId, x, y, z, yaw);
        boats.add(b);
        return b;
    }

    public Boat raycastBoat(double ox, double oy, double oz, double dx, double dy, double dz, double maxDist) {
        Boat best = null;
        double bestT = maxDist;
        for (Boat b : boats) {
            double cx = b.x, cy = b.y + 0.25, cz = b.z;
            double lx = cx - ox, ly = cy - oy, lz = cz - oz;
            double proj = lx * dx + ly * dy + lz * dz;
            if (proj < 0 || proj > bestT) continue;
            double px = ox + dx * proj - cx, py = oy + dy * proj - cy, pz = oz + dz * proj - cz;
            if (px * px + py * py + pz * pz <= 0.85 * 0.85) {
                bestT = proj;
                best = b;
            }
        }
        return best;
    }

    public boolean hitBoat(World world, Boat b, Player player) {
        if (b == null || !boats.contains(b)) return false;
        b.hurtTime = 8;
        b.damage += (world.gameMode == 1 ? 100f : 40f);
        Audio.playGroup3D("dig/wood", 0.7f, 1.0f, 1.2f, Audio.CAT_BLOCK, b.x, b.y + 0.3, b.z, 16f);
        if (b.damage >= 40f) {
            if (b.riderIsPlayer && player != null) {
                player.sittingInVehicle = false;
                player.y = player.prevY = b.y + 0.45;
            }
            if (b.hasChest && b.chestData != null && world.gameMode != 1) {
                for (Item.Stack s : b.chestData.slots) {
                    if (!Item.empty(s)) spawnDrop(b.x, b.y + 0.35, b.z, s.copy());
                }
            }
            boats.remove(b);
            if (world.gameMode != 1) spawnDrop(b.x, b.y + 0.3, b.z, new Item.Stack(b.itemId, 1));
            return true;
        }
        return true;
    }

    private static boolean hasBoatHullSolid(World world, double cx, double y, double cz) {
        double r = 0.52;
        int minY = (int) Math.floor(y + 0.12), maxY = (int) Math.floor(y + 0.48);
        double[] xs = {cx - r, cx + r};
        double[] zs = {cz - r, cz + r};
        for (double px : xs) {
            for (double pz : zs) {
                int bx = (int) Math.floor(px), bz = (int) Math.floor(pz);
                for (int by = minY; by <= maxY; by++) {
                    int id = world.getBlock(bx, by, bz);
                    if (!Block.solid[id] || id == Block.SCAFFOLDING) continue;
                    float[] box = world.blockCollisionBounds(bx, by, bz);
                    if (box == null) continue;
                    if (bx + box[0] < px + 0.12 && bx + box[3] > px - 0.12
                            && bz + box[2] < pz + 0.12 && bz + box[5] > pz - 0.12
                            && by + box[4] > y + 0.08 && by + box[1] < y + 0.50) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static double boatSupportFloorY(World world, double cx, double y, double cz) {
        double r = 0.48, topY = Double.NEGATIVE_INFINITY;
        int by = (int) Math.floor(y);
        double[] xs = {cx, cx - r, cx + r};
        double[] zs = {cz, cz - r, cz + r};
        for (double px : xs) {
            for (double pz : zs) {
                int bx = (int) Math.floor(px), bz = (int) Math.floor(pz);
                for (int yy = by - 1; yy <= by; yy++) {
                    int id = world.getBlock(bx, yy, bz);
                    if (!Block.solid[id] || id == Block.SCAFFOLDING) continue;
                    float[] box = world.blockCollisionBounds(bx, yy, bz);
                    if (box == null) continue;
                    double wyTop = yy + box[4];
                    if (wyTop <= by + 1.05 && wyTop > y - 0.6 && wyTop > topY) {
                        topY = wyTop;
                    }
                }
            }
        }
        return topY;
    }

    private void tickBoats(World world, Player player) {
        if (boats.isEmpty()) return;
        for (Boat b : boats) {
            b.prevX = b.x; b.prevY = b.y; b.prevZ = b.z;
            b.prevYaw = b.yaw;
            b.prevPaddleL = b.paddleL; b.prevPaddleR = b.paddleR;
            if (b.hurtTime > 0) b.hurtTime--;
            if (b.damage > 0) b.damage = Math.max(0f, b.damage - 1f);
            if (b.riderIsPlayer && player != null && player.ridingMob != null) {
                b.riderIsPlayer = false;
                player.sittingInVehicle = false;
            }

            int bx = (int) Math.floor(b.x), bz = (int) Math.floor(b.z);
            int wy = (int) Math.floor(b.y + 0.15);
            boolean inWater = false;
            int topWaterY = wy - 1;
            double[] wxs = {b.x, b.x - 0.45, b.x + 0.45};
            double[] wzs = {b.z, b.z - 0.45, b.z + 0.45};
            for (double px : wxs) {
                for (double pz : wzs) {
                    int wx = (int) Math.floor(px), wz = (int) Math.floor(pz);
                    for (int yy = wy - 1; yy <= wy; yy++) {
                        if (world.getBlock(wx, yy, wz) == Block.WATER) {
                            inWater = true;
                            int ty = yy;
                            while (world.getBlock(wx, ty + 1, wz) == Block.WATER && ty < Chunk.MAX_Y - 2) ty++;
                            if (ty > topWaterY) topWaterY = ty;
                        }
                    }
                }
            }
            int iceY = (int) Math.floor(b.y - 0.05);
            int underBlk = world.getBlock(bx, iceY, bz);
            boolean onBlueIce = (underBlk == Block.BLUE_ICE);
            boolean onIce = onBlueIce || (underBlk == Block.ICE || underBlk == Block.PACKED_ICE);
            if (!onIce) {
                for (double px : wxs) {
                    for (double pz : wzs) {
                        int ub = world.getBlock((int) Math.floor(px), iceY, (int) Math.floor(pz));
                        if (ub == Block.BLUE_ICE) { onBlueIce = true; onIce = true; }
                        else if (ub == Block.ICE || ub == Block.PACKED_ICE) onIce = true;
                    }
                }
            }

            if (b.riderIsPlayer && player != null) {
                if (player.sneaking || !player.alive()) {
                    b.riderIsPlayer = false;
                    player.sittingInVehicle = false;
                    player.y = player.prevY = b.y + 0.45;
                } else {
                    boolean turnL = Input.down(Settings.keyLeft);
                    boolean turnR = Input.down(Settings.keyRight);
                    boolean rowF = Input.down(Settings.keyForward);
                    boolean rowB = Input.down(Settings.keyBack);
                    float steer = (turnL ? 0.06f : 0f) - (turnR ? 0.06f : 0f);
                    b.yawVel = b.yawVel * 0.62f + steer * 0.38f;
                    b.yaw += b.yawVel;
                    double accel = inWater ? 0.048 : (onBlueIce ? 0.055 : (onIce ? 0.036 : 0.014));
                    double fx = -Math.sin(b.yaw), fz = -Math.cos(b.yaw);
                    if (rowF) { b.vx += fx * accel; b.vz += fz * accel; }
                    if (rowB) { b.vx -= fx * accel * 0.65; b.vz -= fz * accel * 0.65; }
                    if (rowF || turnR) b.paddleL += 0.32f;
                    if (rowF || turnL) b.paddleR += 0.32f;
                    if (rowB) { b.paddleL -= 0.24f; b.paddleR -= 0.24f; }
                    if (rowF || rowB || turnL || turnR) {
                        b.paddlePhase += 0.30f;
                        if (++b.paddleSoundTicks >= 12) {
                            b.paddleSoundTicks = 0;
                            Audio.boatPaddle(b.x, b.y, b.z, inWater);
                            if (inWater) spawnStyledParticles(ParticleArt.P_BUBBLE, b.x, b.y + 0.15, b.z, 0xCC99DDFF, 3, 0.08f, false);
                        }
                    }
                }
            } else {
                b.yawVel *= 0.60f;
            }

            if (inWater) {
                double targetY = topWaterY + 0.88;
                b.vy = (targetY - b.y) * 0.35;
                b.vx *= 0.90;
                b.vz *= 0.90;
            } else {
                b.vy -= 0.04;
                double drag = onBlueIce ? 0.992 : (onIce ? 0.985 : 0.55);
                b.vx *= drag;
                b.vz *= drag;
            }
            double maxSpd = inWater ? 0.55 : (onBlueIce ? 0.95 : (onIce ? 0.78 : 0.25));
            double spd = Math.hypot(b.vx, b.vz);
            if (spd > maxSpd) { b.vx = b.vx / spd * maxSpd; b.vz = b.vz / spd * maxSpd; }

            double nx = b.x + b.vx, ny = b.y + b.vy, nz = b.z + b.vz;
            if (!hasBoatHullSolid(world, nx, b.y, b.z)) b.x = nx; else b.vx = 0;
            if (!hasBoatHullSolid(world, b.x, b.y, nz)) b.z = nz; else b.vz = 0;
            if (!inWater) {
                double floorY = boatSupportFloorY(world, b.x, ny, b.z);
                if (floorY > Double.NEGATIVE_INFINITY && ny <= floorY) {
                    b.y = floorY;
                    b.vy = 0;
                } else {
                    b.y = ny;
                }
            } else {
                b.y = ny;
            }
            if (b.riderIsPlayer && player != null) {
                double seatFwd = b.hasChest ? 0.22 : 0.0;
                if(!b.hasChest && b.goat==null) for(Mob goat:mobs) {
                    if(goat.type==MOB_GOAT && goat.alive() && Math.hypot(goat.x-b.x,goat.z-b.z)<1 && Math.abs(goat.y-b.y)<1.4) {
                        b.goat=goat;
                        world.grantAdvancement("ride_a_boat_with_a_goat");
                        break;
                    }
                }
                if(b.goat!=null && b.goat.alive()) {
                    b.goat.x=b.x+Math.sin(b.yaw)*0.45; b.goat.z=b.z+Math.cos(b.yaw)*0.45;
                    b.goat.y=b.y+0.2; b.goat.vx=b.goat.vy=b.goat.vz=0;
                    seatFwd=0.36;
                }
                double seatOffY = (Item.baseBoat(b.itemId) == Item.BAMBOO_RAFT) ? 0.30 : 0.05;
                double pFx = -Math.sin(b.prevYaw), pFz = -Math.cos(b.prevYaw);
                double nFx = -Math.sin(b.yaw), nFz = -Math.cos(b.yaw);
                player.prevX = b.prevX + pFx * seatFwd;
                player.prevY = b.prevY + seatOffY;
                player.prevZ = b.prevZ + pFz * seatFwd;
                player.x = b.x + nFx * seatFwd;
                player.y = b.y + seatOffY;
                player.z = b.z + nFz * seatFwd;
                player.prevBodyYaw = b.prevYaw;
                player.bodyYaw = b.yaw;
                player.vx = b.vx; player.vy = 0; player.vz = b.vz;
                player.fallDistance = 0; player.falling = false; player.swimming = false; player.onGround = true;
                player.sittingInVehicle = true;
            }
        }
    }

    public DecorEntity spawnDecor(int itemId, double x, double y, double z, float yaw, int nx, int ny, int nz) {
        DecorEntity d = new DecorEntity(itemId, x, y, z, yaw, nx, ny, nz);
        decors.add(d);
        return d;
    }

    public DecorEntity spawnPainting(World world, int wallX, int wallY, int wallZ, int wnx, int wny, int wnz, float yaw) {
        if (wny != 0 || (wnx == 0 && wnz == 0)) return null;
        int tx = wnz, tz = -wnx;
        int bestArea = 0;
        ArrayList<Integer> bestIds = new ArrayList<>();
        for (int p = 0; p < PAINTING_NAMES.length; p++) {
            int w = PAINTING_W[p], h = PAINTING_H[p];
            int area = w * h;
            if (area < bestArea) continue;
            boolean ok = true;
            for (int iy = 0; iy < h && ok; iy++) {
                for (int ix = 0; ix < w; ix++) {
                    int wx = wallX + tx * ix, wy = wallY + iy, wz = wallZ + tz * ix;
                    int fx = wx + wnx, fy = wy, fz = wz + wnz;
                    if (!Block.solid[world.getBlock(wx, wy, wz)] || Block.solid[world.getBlock(fx, fy, fz)]) {
                        ok = false; break;
                    }
                    for (DecorEntity ex : decors) {
                        if (ex.itemId == Item.ARMOR_STAND) continue;
                        double etx = (ex.ny == 0) ? ex.nz : 1.0, etz = (ex.ny == 0) ? -ex.nx : 0.0;
                        double eMinX = Math.floor(ex.x - Math.abs(etx) * (ex.width - 1) * 0.5 - 0.1);
                        double eMaxX = Math.floor(ex.x + Math.abs(etx) * (ex.width - 1) * 0.5 + 0.1);
                        double eMinY = Math.floor(ex.y - (ex.height - 1) * 0.5 - 0.1);
                        double eMaxY = Math.floor(ex.y + (ex.height - 1) * 0.5 + 0.1);
                        double eMinZ = Math.floor(ex.z - Math.abs(etz) * (ex.width - 1) * 0.5 - 0.1);
                        double eMaxZ = Math.floor(ex.z + Math.abs(etz) * (ex.width - 1) * 0.5 + 0.1);
                        if (fx >= eMinX && fx <= eMaxX && fy >= eMinY && fy <= eMaxY && fz >= eMinZ && fz <= eMaxZ) {
                            ok = false; break;
                        }
                    }
                }
            }
            if (!ok) continue;
            if (area > bestArea) {
                bestArea = area;
                bestIds.clear();
            }
            bestIds.add(p);
        }
        if (bestIds.isEmpty()) return null;
        int chosen = bestIds.get(rand.nextInt(bestIds.size()));
        int w = PAINTING_W[chosen], h = PAINTING_H[chosen];
        double cx = wallX + 0.5 + wnx * 0.53125 + tx * ((w - 1) * 0.5);
        double cy = wallY + 0.5 + (h - 1) * 0.5;
        double cz = wallZ + 0.5 + wnz * 0.53125 + tz * ((w - 1) * 0.5);
        DecorEntity d = new DecorEntity(Item.PAINTING, cx, cy, cz, yaw, wnx, wny, wnz);
        d.paintingId = chosen;
        d.variant = chosen;
        d.width = w;
        d.height = h;
        decors.add(d);
        return d;
    }

    public boolean isDecorSupported(World world, DecorEntity d) {
        if (d.itemId == Item.ARMOR_STAND) return true;
        if (d.itemId == Item.PAINTING) {
            if (d.ny != 0) return false;
            int tx = d.nz, tz = -d.nx;
            for (int iy = 0; iy < d.height; iy++) {
                for (int ix = 0; ix < d.width; ix++) {
                    int fx = (int) Math.floor(d.x + tx * (ix - (d.width - 1) * 0.5));
                    int fy = (int) Math.floor(d.y + (iy - (d.height - 1) * 0.5));
                    int fz = (int) Math.floor(d.z + tz * (ix - (d.width - 1) * 0.5));
                    if (Block.solid[world.getBlock(fx, fy, fz)] || !Block.solid[world.getBlock(fx - d.nx, fy, fz - d.nz)]) {
                        return false;
                    }
                }
            }
            return true;
        }
        int fx = (int) Math.floor(d.x), fy = (int) Math.floor(d.y), fz = (int) Math.floor(d.z);
        int bx = (int) Math.floor(d.x - d.nx * 0.53), by = (int) Math.floor(d.y - d.ny * 0.53), bz = (int) Math.floor(d.z - d.nz * 0.53);
        return !Block.solid[world.getBlock(fx, fy, fz)] && Block.solid[world.getBlock(bx, by, bz)];
    }

    public void updateFrameSignal(World world, DecorEntity d, boolean removed) {
        if (world == null || (d.itemId != Item.ITEM_FRAME && d.itemId != Item.GLOW_ITEM_FRAME)) return;
        int fx = (int) Math.floor(d.x), fy = (int) Math.floor(d.y), fz = (int) Math.floor(d.z);
        long fk = World.blockKey(fx, fy, fz);
        if (removed) {
            world.frameSignals.remove(fk);
        } else {
            boolean hasItem = !Item.empty(d.heldStack) || d.heldItemId > 0;
            world.frameSignals.put(fk, hasItem ? (1 + (d.rot & 7)) : 0);
        }
        world.redstone.onBlockChanged(world, fx, fy, fz, Block.AIR, Block.AIR, this);
        int wx = (int) Math.floor(d.x - d.nx * 0.53), wy = (int) Math.floor(d.y - d.ny * 0.53), wz = (int) Math.floor(d.z - d.nz * 0.53);
        int wid = world.getBlock(wx, wy, wz);
        world.redstone.onBlockChanged(world, wx, wy, wz, wid, wid, this);
    }

    public void tickDecors(World world) {
        if (decors.isEmpty()) return;
        Iterator<DecorEntity> it = decors.iterator();
        while (it.hasNext()) {
            DecorEntity d = it.next();
            if (!isDecorSupported(world, d)) {
                it.remove();
                if (d.itemId == Item.PAINTING) {
                    Audio.paintingSound("break", d.x, d.y, d.z);
                } else {
                    updateFrameSignal(world, d, true);
                    Audio.itemFrameSound("break", d.x, d.y, d.z);
                    Item.Stack inside = !Item.empty(d.heldStack) ? d.heldStack.copy()
                            : (d.heldItemId > 0 ? new Item.Stack(d.heldItemId, 1) : null);
                    if (!Item.empty(inside)) spawnDrop(d.x, d.y, d.z, inside);
                }
                if (world.gameRules.doTileDrops) spawnDrop(d.x, d.y, d.z, new Item.Stack(d.itemId, 1));
            }
        }
    }

    public DecorEntity raycastDecor(double ox, double oy, double oz, double dx, double dy, double dz, double maxDist) {
        DecorEntity best = null;
        double bestT = maxDist;
        for (DecorEntity d : decors) {
            if (d.itemId == Item.ARMOR_STAND) {
                double lx = d.x - ox, lz = d.z - oz;
                double horizD2 = dx * dx + dz * dz;
                double proj = horizD2 > 1e-6 ? (lx * dx + lz * dz) / horizD2 : Math.hypot(lx, lz);
                if (proj < 0 || proj > bestT) continue;
                double hx = ox + dx * proj, hy = oy + dy * proj, hz = oz + dz * proj;
                if (Math.hypot(hx - d.x, hz - d.z) <= 0.45 && hy >= d.y - 0.1 && hy <= d.y + 2.05) {
                    bestT = proj;
                    best = d;
                }
                continue;
            }
            double hwX, hwY, hwZ;
            if (d.ny != 0) {
                hwX = 0.42; hwY = 0.08; hwZ = 0.42;
            } else {
                double tx = d.nz, tz = -d.nx;
                hwX = Math.max(0.08, Math.abs(tx) * (d.width * 0.5));
                hwZ = Math.max(0.08, Math.abs(tz) * (d.width * 0.5));
                hwY = d.height * 0.5;
                if (d.itemId != Item.PAINTING) {
                    hwX = Math.abs(tx) > 0.5 ? 0.38 : 0.08;
                    hwZ = Math.abs(tz) > 0.5 ? 0.38 : 0.08;
                    hwY = 0.38;
                }
            }
            double tmin = 0.0, tmax = bestT;
            if (Math.abs(dx) < 1e-9) { if (ox < d.x - hwX || ox > d.x + hwX) continue; }
            else {
                double t1 = (d.x - hwX - ox) / dx, t2 = (d.x + hwX - ox) / dx;
                if (t1 > t2) { double tp = t1; t1 = t2; t2 = tp; }
                tmin = Math.max(tmin, t1); tmax = Math.min(tmax, t2);
                if (tmin > tmax) continue;
            }
            if (Math.abs(dy) < 1e-9) { if (oy < d.y - hwY || oy > d.y + hwY) continue; }
            else {
                double t1 = (d.y - hwY - oy) / dy, t2 = (d.y + hwY - oy) / dy;
                if (t1 > t2) { double tp = t1; t1 = t2; t2 = tp; }
                tmin = Math.max(tmin, t1); tmax = Math.min(tmax, t2);
                if (tmin > tmax) continue;
            }
            if (Math.abs(dz) < 1e-9) { if (oz < d.z - hwZ || oz > d.z + hwZ) continue; }
            else {
                double t1 = (d.z - hwZ - oz) / dz, t2 = (d.z + hwZ - oz) / dz;
                if (t1 > t2) { double tp = t1; t1 = t2; t2 = tp; }
                tmin = Math.max(tmin, t1); tmax = Math.min(tmax, t2);
                if (tmin > tmax) continue;
            }
            if (tmin >= 0 && tmin <= bestT) {
                bestT = tmin;
                best = d;
            }
        }
        return best;
    }

    public boolean hitDecor(World world, DecorEntity d, Player player) {
        if (d == null || !decors.contains(d)) return false;
        if (d.itemId == Item.ARMOR_STAND) {
            if (world.gameMode != 1) {
                for (int s = 0; s < 4; s++) {
                    if (!Item.empty(d.armor[s])) {
                        spawnDrop(d.x, d.y + 0.5, d.z, d.armor[s].copy());
                    }
                    d.armor[s] = null;
                }
                if (!Item.empty(d.heldStack)) {
                    spawnDrop(d.x, d.y + 0.5, d.z, d.heldStack.copy());
                } else if (d.heldItemId > 0) {
                    spawnDrop(d.x, d.y + 0.5, d.z, new Item.Stack(d.heldItemId, 1));
                }
            }
            java.util.Arrays.fill(d.armor, null);
            d.heldStack = null;
            d.heldItemId = 0;
            decors.remove(d);
            Audio.playGroup3D("dig/wood", 0.7f, 1.0f, 1.2f, Audio.CAT_BLOCK, d.x, d.y, d.z, 16f);
            if (world.gameMode != 1) spawnDrop(d.x, d.y + 0.3, d.z, new Item.Stack(d.itemId, 1));
            return true;
        }
        if ((d.itemId == Item.ITEM_FRAME || d.itemId == Item.GLOW_ITEM_FRAME) && (!Item.empty(d.heldStack) || d.heldItemId > 0)) {
            Item.Stack out = !Item.empty(d.heldStack) ? d.heldStack.copy() : new Item.Stack(d.heldItemId, 1);
            if (world.gameMode != 1) spawnDrop(d.x, d.y + 0.3, d.z, out);
            d.heldStack = null;
            d.heldItemId = 0;
            d.rot = 0;
            updateFrameSignal(world, d, false);
            Audio.itemFrameSound("remove_item", d.x, d.y, d.z);
            return true;
        }
        decors.remove(d);
        if (d.itemId == Item.PAINTING) {
            Audio.paintingSound("break", d.x, d.y, d.z);
        } else {
            updateFrameSignal(world, d, true);
            Audio.itemFrameSound("break", d.x, d.y, d.z);
        }
        if (world.gameMode != 1) spawnDrop(d.x, d.y + 0.3, d.z, new Item.Stack(d.itemId, 1));
        return true;
    }

    public boolean interactDecor(World world, DecorEntity d, Player player) {
        if (d == null || player == null) return false;
        if (d.itemId == Item.ITEM_FRAME || d.itemId == Item.GLOW_ITEM_FRAME) {
            if (Item.empty(d.heldStack) && d.heldItemId <= 0) {
                Item.Stack held = player.held();
                boolean fromOff = false;
                if (Item.empty(held)) { held = player.offhand[0]; fromOff = true; }
                if (!Item.empty(held)) {
                    d.heldStack = held.withCount(1);
                    d.heldItemId = d.heldStack.id;
                    d.rot = 0;
                    if (world.gameMode != 1 && --held.count <= 0) {
                        if (fromOff) player.offhand[0] = null; else player.inv[player.selected] = null;
                        player.onSelectChanged();
                    }
                    updateFrameSignal(world, d, false);
                    Audio.itemFrameSound("add_item", d.x, d.y, d.z);
                    return true;
                }
                return false;
            } else {
                d.rot = (d.rot + 1) & 7;
                updateFrameSignal(world, d, false);
                Audio.itemFrameSound("rotate_item", d.x, d.y, d.z);
                return true;
            }
        }
        if (d.itemId == Item.ARMOR_STAND) {
            Item.Stack held = player.held();
            org.joml.Vector3f look = player.lookDir();
            double dx = d.x - player.x, dy = (d.y + 0.9) - player.eyeY(), dz = d.z - player.z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double relY = (player.eyeY() + look.y * dist) - d.y;

            if (!Item.empty(held)) {
                if (Item.isArmor(held.id)) {
                    int slot = Item.armorSlot(held.id);
                    if (slot < 0 || slot >= 4) return false;
                    Item.Stack old = d.armor[slot];
                    d.armor[slot] = held.withCount(1);
                    if (world.gameMode != 1) {
                        if (--held.count <= 0) {
                            player.inv[player.selected] = old;
                        } else if (!Item.empty(old) && !player.addItem(old)) {
                            spawnDrop(d.x, d.y + 0.8, d.z, old);
                        }
                        player.onSelectChanged();
                    }
                    Audio.place3D(Block.WOOL, d.x, d.y + 0.9, d.z);
                    return true;
                } else {
                    Item.Stack old = !Item.empty(d.heldStack) ? d.heldStack : (d.heldItemId > 0 ? new Item.Stack(d.heldItemId, 1) : null);
                    d.heldStack = held.withCount(1);
                    d.heldItemId = d.heldStack.id;
                    if (world.gameMode != 1) {
                        if (--held.count <= 0) {
                            player.inv[player.selected] = old;
                        } else if (!Item.empty(old) && !player.addItem(old)) {
                            spawnDrop(d.x, d.y + 0.8, d.z, old);
                        }
                        player.onSelectChanged();
                    }
                    Audio.click();
                    return true;
                }
            } else {
                if (player.sneaking) {
                    d.rot = (d.rot + 1) & 3;
                    Audio.click();
                    return true;
                }
                int targetSlot = relY >= 1.42 ? 0 : (relY >= 0.92 ? 1 : (relY >= 0.45 ? 2 : 3));
                Item.Stack taken = null;
                if (!Item.empty(d.armor[targetSlot])) {
                    taken = d.armor[targetSlot];
                    d.armor[targetSlot] = null;
                } else if (!Item.empty(d.heldStack) || d.heldItemId > 0) {
                    taken = !Item.empty(d.heldStack) ? d.heldStack : new Item.Stack(d.heldItemId, 1);
                    d.heldStack = null;
                    d.heldItemId = 0;
                } else {
                    for (int s = 0; s < 4; s++) {
                        if (!Item.empty(d.armor[s])) {
                            taken = d.armor[s];
                            d.armor[s] = null;
                            break;
                        }
                    }
                }
                if (!Item.empty(taken)) {
                    if (world.gameMode != 1) {
                        if (Item.empty(player.inv[player.selected])) player.inv[player.selected] = taken;
                        else if (!player.addItem(taken)) spawnDrop(d.x, d.y + 0.8, d.z, taken);
                        player.onSelectChanged();
                    }
                    Audio.pop();
                    return true;
                }
                return false;
            }
        }
        if (d.itemId == Item.PAINTING) {
            int n = PAINTING_W.length;
            int next = d.paintingId;
            for (int step = 1; step <= n; step++) {
                int cand = (d.paintingId + step) % n;
                if (PAINTING_W[cand] == d.width && PAINTING_H[cand] == d.height) {
                    next = cand;
                    break;
                }
            }
            d.paintingId = next;
            d.variant = next;
            Audio.click();
            return true;
        }
        return false;
    }

    public void startVillageRaid(World world, Player player, double px, double py, double pz, int level) {
        double sx = px, sy = py, sz = pz;
        int vc = 0;
        double sumX = 0, sumY = 0, sumZ = 0;
        for (Mob m : mobs) {
            if (m.type == MOB_VILLAGER && m.alive() && Math.hypot(m.x - px, m.z - pz) < 64.0) {
                sumX += m.x; sumY += m.y; sumZ += m.z; vc++;
            }
        }
        if (vc > 0) { sx = sumX / vc; sy = sumY / vc; sz = sumZ / vc; }
        raidCenterX = sx; raidCenterY = sy; raidCenterZ = sz;
        raidLevel = Math.max(1, Math.min(5, level));
        raidTotalWaves = (Settings.difficulty <= 1 ? 3 : (Settings.difficulty == 2 ? 5 : 7)) + (raidLevel >= 2 ? 1 : 0);
        raidWave = 0;
        raidWaveDelay = 20;
        raidActive = true;
        raidResultTimer = 0;
        raidResultState = 0;
        raidWaveMaxHp = 100f;
        raidCurHp = 0f;
        raidAliveCount = 0;
    }

    private void spawnRaidWave(World world) {
        raidWave++;
        double ang = rand.nextDouble() * Math.PI * 2.0;
        double dist = 32.0 + rand.nextDouble() * 32.0;
        int rx = (int) Math.round(raidCenterX + Math.cos(ang) * dist);
        int rz = (int) Math.round(raidCenterZ + Math.sin(ang) * dist);
        int ry = Math.max(WorldGen.SEA_LEVEL + 1, world.gen.heightAt(rx, rz) + 1);
        Audio.raidHorn(rx + 0.5, ry + 1.0, rz + 0.5);
        int pillagers = raidWave == 1 ? (4 + rand.nextInt(2)) : (raidWave == 2 || raidWave == 3 ? 3 : 4);
        int vindicators = raidWave == 2 ? (2 + rand.nextInt(2)) : (raidWave == 3 ? 1 : (raidWave == 4 ? 2 : (raidWave >= 5 ? 3 : 0)));
        int witches = raidWave >= 3 ? 1 : 0;
        int ravagers = raidWave == 4 ? 1 : (raidWave >= 5 ? (raidLevel >= 3 ? 2 : 1) : 0);
        int evokers = raidWave >= 5 ? (raidWave >= 6 ? 2 : 1) : 0;

        float totalHp = 0f;
        boolean captainAssigned = false;
        int[] types = new int[pillagers + vindicators + witches + ravagers + evokers];
        int k = 0;
        for (int i = 0; i < pillagers; i++) types[k++] = MOB_PILLAGER;
        for (int i = 0; i < vindicators; i++) types[k++] = MOB_VINDICATOR;
        for (int i = 0; i < witches; i++) types[k++] = MOB_WITCH;
        for (int i = 0; i < ravagers; i++) types[k++] = MOB_RAVAGER;
        for (int i = 0; i < evokers; i++) types[k++] = MOB_EVOKER;

        for (int tp : types) {
            double ox = (rand.nextDouble() - 0.5) * 6.0;
            double oz = (rand.nextDouble() - 0.5) * 6.0;
            Mob m = spawnMob(tp, world, rx + 0.5 + ox, ry + 0.5, rz + 0.5 + oz);
            if (m != null) {
                m.raidMob = true;
                m.persistent = true;
                if (tp == MOB_RAVAGER) {
                    m.maxHealth = 100f;
                    m.health = 100f;
                }
                if (!captainAssigned && (tp == MOB_PILLAGER || tp == MOB_VINDICATOR || tp == MOB_EVOKER)) {
                    captainAssigned = true;
                    m.raidCaptain = true;
                    m.variant = 1;
                }
                totalHp += m.health;
            }
        }
        raidWaveMaxHp = Math.max(1f, totalHp);
        raidCurHp = totalHp;
        raidAliveCount = k;
        raidWaveDelay = 60;
    }

    private void tickRaid(World world, Player player) {
        if (raidResultTimer > 0) raidResultTimer--;
        if (player != null && player.alive() && player.heroTicks > 0 && ++heroGiftTimer >= 300) {
            heroGiftTimer = 0;
            Mob bestVil = null;
            double bestD2 = 14.0 * 14.0;
            for (Mob m : mobs) {
                if (m.type == MOB_VILLAGER && m.alive()) {
                    double d2 = (m.x - player.x) * (m.x - player.x) + (m.z - player.z) * (m.z - player.z);
                    if (d2 < bestD2) { bestD2 = d2; bestVil = m; }
                }
            }
            if (bestVil != null) {
                int[] gifts = {Item.EMERALD, Item.BREAD, Item.ARROW, Item.PUMPKIN_PIE, Item.REDSTONE, Item.IRON_INGOT, Item.CLAY_BALL};
                int gid = gifts[rand.nextInt(gifts.length)];
                double dx = player.x - bestVil.x, dz = player.z - bestVil.z;
                double d = Math.max(0.2, Math.hypot(dx, dz));
                spawnDrop(bestVil.x, bestVil.y + 1.2, bestVil.z, new Item.Stack(gid, 1), dx / d * 0.22, 0.16, dz / d * 0.22, 10);
                Audio.villagerYes(bestVil.x, bestVil.y + 1.5, bestVil.z);
            }
        }
        if (!raidActive) return;

        int vilAlive = 0, rAlive = 0;
        float hpSum = 0f;
        for (Mob m : mobs) {
            if (!m.alive()) continue;
            if (m.type == MOB_VILLAGER && Math.hypot(m.x - raidCenterX, m.z - raidCenterZ) <= 64.0) vilAlive++;
            if (m.raidMob) { rAlive++; hpSum += m.health; }
        }
        if (vilAlive == 0) {
            raidActive = false;
            raidResultState = 2;
            raidResultTimer = 220;
            return;
        }
        raidAliveCount = rAlive;
        raidCurHp = hpSum;

        if (raidWave == 0 || rAlive == 0) {
            if (raidWave >= raidTotalWaves && raidWave > 0) {
                raidActive = false;
                raidResultState = 1;
                raidResultTimer = 240;
                if (player != null) {
                    for (int fi = 0; fi < 5; fi++) {
                        spawnFirework(player.x + (rand.nextDouble() - 0.5) * 8.0, player.y + 2.0, player.z + (rand.nextDouble() - 0.5) * 8.0);
                    }
                    player.heroTicks = 48000;
                    player.heroAmp = raidLevel;
                    player.applyEffect("hero_of_the_village", 48000, raidLevel - 1, false);
                    player.addXp(100f);
                    world.grantAdvancement("hero_of_the_village");
                }
            } else if (raidWaveDelay > 0) {
                raidWaveDelay--;
            } else {
                spawnRaidWave(world);
            }
        }
    }

    private void tickSpawners(World world, Player player) {
        if ((world.totalTicks % 20L) != 0 || player == null || world.spawnerMobs.isEmpty() || Settings.difficulty == 0) return;
        for (Map.Entry<Long, Integer> e : new ArrayList<>(world.spawnerMobs.entrySet())) {
            long k = e.getKey();
            int sx = World.keyX(k), sy = World.keyY(k), sz = World.keyZ(k);
            if (world.getChunk(sx >> 4, sz >> 4) == null || world.getBlock(sx, sy, sz) != Block.SPAWNER) continue;
            double d2 = (player.x - (sx + 0.5)) * (player.x - (sx + 0.5))
                    + (player.y - (sy + 0.5)) * (player.y - (sy + 0.5))
                    + (player.z - (sz + 0.5)) * (player.z - (sz + 0.5));
            if (d2 > 256.0 || rand.nextInt(10) != 0) continue;
            int mobType = (e.getValue() != null && e.getValue() >= 0 && e.getValue() < MOB_COUNT) ? e.getValue() : MOB_ZOMBIE;
            int nearby = 0;
            for (int i = 0; i < mobs.size(); i++) {
                Mob m = mobs.get(i);
                if (m.alive() && m.type == mobType && Math.abs(m.x - (sx + 0.5)) <= 9.0
                        && Math.abs(m.y - sy) <= 5.0 && Math.abs(m.z - (sz + 0.5)) <= 9.0) {
                    if (++nearby >= 6) break;
                }
            }
            if (nearby >= 6) continue;
            int count = 1 + rand.nextInt(2);
            for (int c = 0; c < count; c++) {
                for (int tries = 0; tries < 6; tries++) {
                    double mx = sx + 0.5 + (rand.nextDouble() - 0.5) * 7.0;
                    double my = sy + rand.nextInt(3) - 1;
                    double mz = sz + 0.5 + (rand.nextDouble() - 0.5) * 7.0;
                    int bx = (int) Math.floor(mx), by = (int) Math.floor(my), bz = (int) Math.floor(mz);
                    if (!Block.solid[world.getBlock(bx, by, bz)] && !Block.solid[world.getBlock(bx, by + 1, bz)]) {
                        spawnMob(mobType, world, mx, my, mz);
                        spawnStyledParticles(ParticleArt.P_FLAME, mx, my + 0.5, mz, 0xFFFF8820, 6, 0.08f, true);
                        break;
                    }
                }
            }
            spawnStyledParticles(ParticleArt.P_FLAME, sx + 0.5, sy + 0.5, sz + 0.5, 0xFFFF8820, 10, 0.08f, true);
            spawnStyledParticles(ParticleArt.P_SMOKE, sx + 0.5, sy + 0.7, sz + 0.5, 0xFFBBBBBB, 6, 0.12f, false);
        }
    }

    private void tickProjectiles(World world, Player player) {
        Iterator<Projectile> it = projectiles.iterator();
        while (it.hasNext()) {
            Projectile pr = it.next();
            pr.prevX = pr.x; pr.prevY = pr.y; pr.prevZ = pr.z;
            pr.age++;
            if (pr.kind == MobRegistry.PROJ_TRIDENT && pr.returning) {
                if (player == null || !player.alive()) {
                    if (pr.ownedByPlayer && world.gameMode != 1) spawnDrop(pr.x, pr.y + 0.2, pr.z, pr.tridentStack != null ? pr.tridentStack : new Item.Stack(Item.TRIDENT, 1));
                    it.remove();
                    continue;
                }
                double ddx = player.x - pr.x, ddy = (player.y + 1.0) - pr.y, ddz = player.z - pr.z;
                double distP = Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz);
                if (distP < 1.25) {
                    Item.Stack ret = (pr.tridentStack != null) ? pr.tridentStack : new Item.Stack(Item.TRIDENT, 1);
                    if (world.gameMode != 1 && !player.addItem(ret)) spawnDrop(player.x, player.y + 0.5, player.z, ret);
                    Audio.pop();
                    it.remove();
                    continue;
                }
                double spdR = 0.45 + 0.16 * pr.loyaltyLvl;
                pr.vx = ddx / distP * spdR;
                pr.vy = ddy / distP * spdR;
                pr.vz = ddz / distP * spdR;
                pr.x += pr.vx; pr.y += pr.vy; pr.z += pr.vz;
                pr.updateAngles();
                if ((pr.age & 1) == 0) spawnStyledParticles(ParticleArt.P_GLOW, pr.x, pr.y, pr.z, 0xFF77EEFF, 1, 0.04f, true);
                continue;
            }
            if (pr.kind == MobRegistry.PROJ_TRIDENT && pr.stuck) {
                pr.stuckTicks++;
                if (pr.ownedByPlayer && player != null && player.alive()) {
                    if (pr.loyaltyLvl > 0 && pr.stuckTicks >= 10) {
                        pr.stuck = false;
                        pr.returning = true;
                        Audio.tridentReturn(pr.x, pr.y, pr.z);
                        continue;
                    }
                    double pd2 = (player.x - pr.x) * (player.x - pr.x) + (player.y + 0.8 - pr.y) * (player.y + 0.8 - pr.y) + (player.z - pr.z) * (player.z - pr.z);
                    if (pd2 < 1.5 * 1.5 && pr.stuckTicks >= 5) {
                        Item.Stack ret = (pr.tridentStack != null) ? pr.tridentStack : new Item.Stack(Item.TRIDENT, 1);
                        if (world.gameMode == 1 || player.addItem(ret)) {
                            Audio.pop();
                            it.remove();
                            continue;
                        }
                    }
                }
                if (pr.stuckTicks > 1200) {
                    if (pr.ownedByPlayer && world.gameMode != 1) spawnDrop(pr.x, pr.y + 0.2, pr.z, pr.tridentStack != null ? pr.tridentStack : new Item.Stack(Item.TRIDENT, 1));
                    it.remove();
                }
                continue;
            }
            if (pr.age > 240) { it.remove(); continue; }

            if (pr.kind == MobRegistry.PROJ_SHULKER_BULLET) {
                double tx = player.x, ty = player.y + 1.0, tz = player.z;
                double ddx = tx - pr.x, ddy = ty - pr.y, ddz = tz - pr.z;
                double d = Math.max(0.01, Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz));
                pr.vx += (ddx / d * 0.22 - pr.vx) * 0.14;
                pr.vy += (ddy / d * 0.22 - pr.vy) * 0.14;
                pr.vz += (ddz / d * 0.22 - pr.vz) * 0.14;
            } else if (pr.kind == MobRegistry.PROJ_SNOWBALL || pr.kind == MobRegistry.PROJ_EGG || pr.kind == MobRegistry.PROJ_ENDER_PEARL || pr.kind == MobRegistry.PROJ_TRIDENT || pr.kind == MobRegistry.PROJ_LLAMA_SPIT) {
                pr.vy -= 0.04;
                pr.vx *= 0.99; pr.vz *= 0.99;
            }

            double prevX = pr.x, prevY = pr.y, prevZ = pr.z;
            double nx = pr.x + pr.vx, ny = pr.y + pr.vy, nz = pr.z + pr.vz;
            if (pr.kind != MobRegistry.PROJ_DRAGON_FIREBALL) {
                boolean hitEc = false;
                for (int ci = 0; ci < endCrystals.size(); ci++) {
                    EndCrystal ec = endCrystals.get(ci);
                    if (ec.alive && Math.abs(nx - ec.x) < 1.25 && Math.abs(ny - (ec.y + 0.9)) < 1.25 && Math.abs(nz - ec.z) < 1.25) {
                        destroyEndCrystal(world, ec, player);
                        hitEc = true;
                        break;
                    }
                }
                if (hitEc) { it.remove(); continue; }
            }
            boolean hitBlk = false;
            int subSteps = (pr.kind == MobRegistry.PROJ_ENDER_PEARL || pr.kind == MobRegistry.PROJ_TRIDENT) ? 4 : 1;
            double hitX = nx, hitY = ny, hitZ = nz;
            for (int ss = 1; ss <= subSteps; ss++) {
                double frac = ss / (double) subSteps;
                double sx = prevX + (nx - prevX) * frac;
                double sy = prevY + (ny - prevY) * frac;
                double sz = prevZ + (nz - prevZ) * frac;
                int hbx = (int) Math.floor(sx), hby = (int) Math.floor(sy), hbz = (int) Math.floor(sz);
                int hbId = world.getBlock(hbx, hby, hbz);
                if (Block.solid[hbId]) {
                    if (hbId == Block.TARGET && world.redstone != null) {
                        world.redstone.triggerTarget(world, hbx, hby, hbz, 15, 20, this);
                    }
                    hitBlk = true;
                    hitX = sx; hitY = sy; hitZ = sz;
                    // Keep prevX/Y/Z as the last free substep right before impact
                    double pFrac = (ss - 1) / (double) subSteps;
                    prevX = prevX + (nx - prevX) * pFrac;
                    prevY = prevY + (ny - prevY) * pFrac;
                    prevZ = prevZ + (nz - prevZ) * pFrac;
                    break;
                }
            }
            Mob hitMob = null;
            if (!(pr.kind == MobRegistry.PROJ_TRIDENT && pr.dealtDamage)) {
                for (int i = 0; i < mobs.size(); i++) {
                    Mob m = mobs.get(i);
                    if (!m.alive() || m == pr.owner) continue;
                    if (Math.abs(hitX - m.x) < m.hw + 0.28 && hitY >= m.y && hitY <= m.y + m.height + 0.2 && Math.abs(hitZ - m.z) < m.hw + 0.28) {
                        hitMob = m; break;
                    }
                }
            }
            boolean hitPlayer = !pr.fromPlayer && !(pr.kind == MobRegistry.PROJ_TRIDENT && pr.dealtDamage) && player.alive()
                    && Math.abs(hitX - player.x) < Player.HW + 0.28 && hitY >= player.y && hitY <= player.y + player.curHeight() + 0.2 && Math.abs(hitZ - player.z) < Player.HW + 0.28;

            if ((pr.kind == MobRegistry.PROJ_ENDER_PEARL || pr.kind == MobRegistry.PROJ_TRIDENT) && hitBlk) {
                pr.x = prevX; pr.y = prevY; pr.z = prevZ;
            } else {
                pr.x = hitX; pr.y = hitY; pr.z = hitZ;
            }
            pr.updateAngles();

            if(hitMob!=null && hitMob.type==MOB_BREEZE && pr.reflectedWind) {
                hurtMob(hitMob,1f,0,0.1,0,player);
                if(!hitMob.alive()) world.grantAdvancement("blowback");
                pr.reflectedWind=false;
                hitMob=null; hitBlk=true;
            }
            if (hitMob != null && hitMob.type == MOB_BREEZE) {
                pr.vx = -pr.vx; pr.vy = -pr.vy + 0.1; pr.vz = -pr.vz; pr.fromPlayer = false; pr.owner = hitMob;
                Audio.playGroup3D("mob/breeze/deflect", 0.8f, 0.9f, 1.15f, Audio.CAT_HOSTILE, hitMob.x, hitMob.y + 1.0, hitMob.z, 20f);
                continue;
            }

            if (pr.kind == MobRegistry.PROJ_TRIDENT && hitBlk && hitMob == null && !hitPlayer) {
                pr.vx = pr.vy = pr.vz = 0;
                pr.stuck = true;
                pr.stuckTicks = 0;
                Audio.tridentHitGround(pr.x, pr.y, pr.z);
                continue;
            }

            if (hitBlk || hitMob != null || hitPlayer) {
                handleProjectileImpact(world, player, pr, hitMob, hitPlayer);
                if (!(pr.kind == MobRegistry.PROJ_TRIDENT && (pr.returning || (pr.ownedByPlayer && pr.dealtDamage)))) {
                    it.remove();
                }
            }
        }
    }

    private void handleProjectileImpact(World world, Player player, Projectile pr, Mob hitMob, boolean hitPlayer) {
        switch (pr.kind) {
            case MobRegistry.PROJ_WIND_CHARGE:
                Audio.playGroup3D("entity/wind_charge/wind_burst", 0.9f, 0.9f, 1.1f, Audio.CAT_BLOCK, pr.x, pr.y, pr.z, 24f);
                spawnSparkles(pr.x, pr.y, pr.z, 0xFFBBEFFF, 16);
                double pd = Math.sqrt((player.x - pr.x) * (player.x - pr.x) + (player.y - pr.y) * (player.y - pr.y) + (player.z - pr.z) * (player.z - pr.z));
                if (pd < 3.6) {
                    double inv = 1.0 / Math.max(0.25, pd);
                    player.vx += (player.x - pr.x) * inv * 0.55;
                    player.vy = Math.max(player.vy, 0.62);
                    world.progress.wind(player);
                    player.vz += (player.z - pr.z) * inv * 0.55;
                    player.falling = false;
                    if (!pr.fromPlayer) player.damage(world, this, 1.0f, 0, 0.1, 0, false);
                }
                boolean prevIter = iteratingMobs;
                iteratingMobs = true;
                try {
                    for (int i = 0; i < mobs.size(); i++) {
                        Mob m = mobs.get(i);
                        if (!m.alive() || m == pr.owner) continue;
                        double md = Math.hypot(m.x - pr.x, m.z - pr.z);
                        if (md < 3.6 && Math.abs(m.y - pr.y) < 3.0) {
                            double inv = 1.0 / Math.max(0.25, md);
                            hurtMob(m, 1.0f, (m.x - pr.x) * inv * 0.5, 0.45, (m.z - pr.z) * inv * 0.5, pr.fromPlayer ? player : null, false, true, false);
                        }
                    }
                } finally {
                    iteratingMobs = prevIter;
                    if (!prevIter) flushDeferredMobs();
                }
                break;
            case MobRegistry.PROJ_FIREBALL:
                if (hitMob != null) {
                    hurtMob(hitMob, pr.dmg, pr.vx * 0.3, 0.2, pr.vz * 0.3, pr.fromPlayer ? player : null, false, true, false);
                    if (pr.fromPlayer && hitMob.type==MOB_GHAST && !hitMob.alive()) world.grantAdvancement("return_to_sender");
                }
                spawnExplosion(world, pr.x, pr.y, pr.z, 1.0f, player, true);
                break;
            case MobRegistry.PROJ_SMALL_FIREBALL:
                spawnSparkles(pr.x, pr.y, pr.z, 0xFFFF8820, 8);
                if (hitPlayer) {
                    player.hurt(world, this, DamageSource.inFire(), 5.0f, pr.vx * 0.2, 0.1, pr.vz * 0.2);
                    player.fireTicks = Math.max(player.fireTicks, 100);
                } else if (hitMob != null && !MobRegistry.get(hitMob.type).fireImmune) {
                    hitMob.fireTicks = Math.max(hitMob.fireTicks, 100);
                    hurtMob(hitMob, 5.0f, pr.vx * 0.2, 0.1, pr.vz * 0.2, null, false, true, false);
                } else if (!MobAI.collidesBlock(world, pr.x, pr.y, pr.z)) {
                    world.setBlock((int) Math.floor(pr.x), (int) Math.floor(pr.y), (int) Math.floor(pr.z), Block.FIRE, 0, true);
                }
                break;
            case MobRegistry.PROJ_WITHER_SKULL:
            case MobRegistry.PROJ_BLUE_WITHER_SKULL:
                spawnExplosion(world, pr.x, pr.y, pr.z, 1.0f, player, false);
                if (hitPlayer) player.witherTicks = Math.max(player.witherTicks, 200);
                if (hitMob != null) hurtMob(hitMob, 8.0f, pr.vx * 0.3, 0.2, pr.vz * 0.3, null, false, true, false);
                break;
            case MobRegistry.PROJ_SHULKER_BULLET:
                Audio.playGroup3D("entity/shulker_bullet/hit", 0.7f, 0.9f, 1.1f, Audio.CAT_HOSTILE, pr.x, pr.y, pr.z, 18f);
                if (hitPlayer) {
                    player.hurt(world, this, DamageSource.projectile(pr.x, pr.y, pr.z), 4.0f, 0, 0.2, 0);
                    player.applyLevitation(200, 1);
                } else if (hitMob != null) {
                    hurtMob(hitMob, 4.0f, 0, 0.2, 0, null, false, true, false);
                }
                break;
            case MobRegistry.PROJ_DRAGON_FIREBALL:
                spawnSparkles(pr.x, pr.y, pr.z, 0xFFCC22FF, 28);
                if (Math.hypot(player.x - pr.x, player.z - pr.z) < 4.5 && Math.abs(player.y - pr.y) < 3.0) {
                    player.hurt(world, this, DamageSource.magic(), 6.0f, 0, 0.1, 0);
                }
                break;
            case MobRegistry.PROJ_ENDER_PEARL: {
                if (pr.fromPlayer) {
                    // Find a valid non-colliding landing spot near the pearl's pre-impact position
                    double[][] candidates = {
                            {pr.x, pr.y, pr.z},
                            {pr.x, Math.floor(pr.y) + 0.02, pr.z},
                            {pr.x, Math.floor(pr.y) + 1.02, pr.z},
                            {pr.x, pr.y - 0.9, pr.z},
                            {pr.x, pr.y - 1.6, pr.z},
                            {pr.x - Math.signum(pr.vx) * 0.45, pr.y, pr.z - Math.signum(pr.vz) * 0.45},
                            {pr.x - Math.signum(pr.vx) * 0.45, Math.floor(pr.y) + 0.02, pr.z - Math.signum(pr.vz) * 0.45},
                            {Math.floor(pr.x) + 0.5, Math.floor(pr.y) + 0.02, Math.floor(pr.z) + 0.5},
                            {Math.floor(pr.x) + 0.5, Math.floor(pr.y) + 1.02, Math.floor(pr.z) + 0.5}
                    };
                    double tx = pr.x, ty = pr.y, tz = pr.z;
                    boolean found = false;
                    for (double[] c : candidates) {
                        if (!collidesMob(world, c[0], c[1], c[2], Player.HW, Player.HEIGHT)) {
                            tx = c[0]; ty = c[1]; tz = c[2];
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        // Fallback: place at the pearl's exact pre-impact block center
                        tx = Math.floor(pr.x) + 0.5;
                        ty = Math.floor(pr.y) + 0.02;
                        tz = Math.floor(pr.z) + 0.5;
                    }
                    spawnStyledParticles(ParticleArt.P_PORTAL, player.x, player.y + 0.9, player.z, 0xFFBB44FF, 16, 0.14f, true);
                    player.dismountMob();
                    dismountVehicles();
                    player.sittingInVehicle = false;
                    player.x = player.prevX = tx;
                    player.y = player.prevY = ty;
                    player.z = player.prevZ = tz;
                    player.vx = player.vy = player.vz = 0;
                    player.fallDistance = 0.0;
                    player.falling = false;
                    Audio.chorusTeleport(tx, ty, tz);
                    spawnStyledParticles(ParticleArt.P_PORTAL, tx, ty + 0.9, tz, 0xFFBB44FF, 24, 0.16f, true);
                    if (world.gameMode == 0 || world.gameMode == 2) player.hurt(world, this, DamageSource.fall(), 5.0f, 0, 0, 0);
                    if (rand.nextFloat() < 0.05f) spawnMob(MOB_ENDERMITE, world, tx, ty + 0.1, tz);
                } else {
                    Audio.chorusTeleport(pr.x, pr.y, pr.z);
                    spawnStyledParticles(ParticleArt.P_PORTAL, pr.x, pr.y, pr.z, 0xFFBB44FF, 16, 0.14f, true);
                }
                break;
            }
            case MobRegistry.PROJ_SNOWBALL:
                spawnSparkles(pr.x, pr.y, pr.z, 0xFFFFFFFF, 6);
                if (hitMob != null) {
                    float d = (hitMob.type == MOB_BLAZE) ? 3.0f : 0.0f;
                    hurtMob(hitMob, d, pr.vx * 0.25, 0.15, pr.vz * 0.25, pr.fromPlayer ? player : null, false, true, false);
                } else if (hitPlayer) {
                    player.vx += pr.vx * 0.25; player.vz += pr.vz * 0.25;
                }
                break;
            case MobRegistry.PROJ_EGG:
                spawnSparkles(pr.x, pr.y, pr.z, 0xFFEEE8BB, 6);
                if (hitMob != null) hurtMob(hitMob, 0.01f, pr.vx * 0.2, 0.1, pr.vz * 0.2, pr.fromPlayer ? player : null, false, true, false);
                if (rand.nextInt(8) == 0) {
                    Mob chick = spawnMob(MOB_CHICKEN, world, pr.x, pr.y + 0.1, pr.z);
                    if (chick != null) chick.variant = 1; // baby chick
                }
                break;
            case MobRegistry.PROJ_TRIDENT: {
                if (pr.dealtDamage) break;
                pr.dealtDamage = true;
                float tDmg = pr.dmg > 0 ? pr.dmg : 8.0f;
                int impaling = (pr.tridentStack != null) ? pr.tridentStack.getEnchant("impaling") : 0;
                int loyalty = (pr.tridentStack != null) ? pr.tridentStack.getEnchant("loyalty") : pr.loyaltyLvl;
                boolean channeling = (pr.tridentStack != null) && pr.tridentStack.getEnchant("channeling") > 0;
                Audio.tridentHit(pr.x, pr.y, pr.z);
                if (hitPlayer) player.damage(world, this, tDmg, pr.vx * 0.3, 0.2, pr.vz * 0.3, false);
                else if (hitMob != null) {
                    if (pr.fromPlayer) world.grantAdvancement("throw_trident");
                    if (impaling > 0 && MobRegistry.get(hitMob.type).aquatic) tDmg += 2.5f * impaling;
                    hurtMob(hitMob, tDmg, pr.vx * 0.3, 0.2, pr.vz * 0.3, pr.fromPlayer ? player : null, true, true, false);
                    if (channeling && world.thundering && world.getSkyLight((int) Math.floor(hitMob.x), (int) Math.floor(hitMob.y + 1), (int) Math.floor(hitMob.z)) >= 15) {
                        lightningBolts.add(new LightningBolt(hitMob.x, hitMob.y, hitMob.z, rand.nextLong()));
                        Audio.tridentThunder(hitMob.x, hitMob.y, hitMob.z);
                        if(pr.fromPlayer && hitMob.type==MOB_VILLAGER) world.grantAdvancement("very_very_frightening");
                        hitMob.fireTicks = Math.max(hitMob.fireTicks, 120);
                        hurtMob(hitMob, 5.0f, 0, 0.1, 0, pr.fromPlayer ? player : null, false, false, true);
                    }
                }
                if (pr.fromPlayer) {
                    if (loyalty > 0) {
                        pr.returning = true;
                        pr.loyaltyLvl = loyalty;
                        Audio.tridentReturn(pr.x, pr.y, pr.z);
                    } else {
                        pr.vx = -pr.vx * 0.22;
                        pr.vy = 0.14;
                        pr.vz = -pr.vz * 0.22;
                    }
                }
                break;
            }
            case MobRegistry.PROJ_LLAMA_SPIT:
                spawnSparkles(pr.x, pr.y, pr.z, 0xFFEEEEDD, 5);
                if (hitPlayer) player.damage(world, this, 1.0f, pr.vx * 0.2, 0.1, pr.vz * 0.2, false);
                else if (hitMob != null) hurtMob(hitMob, 1.0f, pr.vx * 0.2, 0.1, pr.vz * 0.2, null, false, true, false);
                break;
        }
    }

    boolean moveMobAxis(World world, Mob m, double dx, double dy, double dz) {
        double nx = m.x + dx, ny = m.y + dy, nz = m.z + dz;
        if (collidesMob(world, nx, ny, nz, m.hw, m.height)) {
            if (dx != 0) m.vx = 0;
            if (dz != 0) m.vz = 0;
            return true;
        }
        m.x = nx; m.y = ny; m.z = nz;
        return false;
    }

    private void tickVillagerAI(World world, Mob m, boolean isNight, int curDay) {
        Mob threat = null;
        double minT = 12.0;
        for (Mob o : mobs) {
            if ((o.type == MOB_ZOMBIE || o.type == MOB_ZOMBIE_VILLAGER || o.type == MOB_HUSK || o.type == MOB_PILLAGER || o.type == MOB_VINDICATOR || o.type == MOB_EVOKER || o.type == MOB_RAVAGER) && o.alive()) {
                double d = Math.hypot(o.x - m.x, o.z - m.z);
                if (d < minT && Math.abs(o.y - m.y) < 6.0) { minT = d; threat = o; }
            }
        }
        if (threat != null) {
            m.sleeping = false; m.panicTimer = 60;
            if (m.homeX != Integer.MIN_VALUE && Math.hypot(m.homeX + 0.5 - threat.x, m.homeZ + 0.5 - threat.z) > minT) {
                m.targetYaw = (float) Math.atan2(-(m.homeX + 0.5 - m.x), m.homeZ + 0.5 - m.z);
            } else {
                m.targetYaw = (float) Math.atan2(-(m.x - threat.x), m.z - threat.z);
            }
            m.moving = true;
            tryVillagerOpenDoor(world, m);
            return;
        }
        if (isNight) {
            if (m.homeX != Integer.MIN_VALUE && !Block.isBed(world.getBlock(m.homeX, m.homeY, m.homeZ))) {
                m.homeX = Integer.MIN_VALUE;
                m.sleeping = false;
            }
            if (m.homeX == Integer.MIN_VALUE && ++m.jobScanTick >= 30) {
                m.jobScanTick = 0;
                int[] bed = findNearestBed(world, (int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), 20);
                if (bed != null) { m.homeX = bed[0]; m.homeY = bed[1]; m.homeZ = bed[2]; }
            }
            if (m.homeX != Integer.MIN_VALUE && Block.isBed(world.getBlock(m.homeX, m.homeY, m.homeZ))) {
                double dx = m.homeX + 0.5 - m.x, dz = m.homeZ + 0.5 - m.z;
                double d = Math.hypot(dx, dz);
                if (d < 1.35) {
                    m.sleeping = true; m.moving = false;
                    m.x = m.prevX = m.homeX + 0.5; m.y = m.prevY = m.homeY + 0.56; m.z = m.prevZ = m.homeZ + 0.5;
                    closeNearbyDoor(world, m.homeX, m.homeY, m.homeZ);
                    return;
                }
                m.targetYaw = (float) Math.atan2(-dx, dz); m.moving = true;
                tryVillagerOpenDoor(world, m);
                return;
            }
        } else if (m.sleeping) { m.sleeping = false; m.y += 0.1; }

        if (!isNight && m.profession == VillagerTrades.PROF_NONE && !m.tradesLocked && ++m.jobScanTick >= 40) {
            m.jobScanTick = 0;
            int[] ws = findUnclaimedWorkstation(world, (int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), 48);
            if (ws != null) {
                int prof = VillagerTrades.professionForBlock(ws[3]);
                if (prof >= VillagerTrades.PROF_FARMER) {
                    m.jobX = ws[0]; m.jobY = ws[1]; m.jobZ = ws[2];
                    m.assignProfession(prof, rand);
                    spawnSparkles(m.x, m.y + 0.5, m.z, 0xFF44FF66, 10);
                    spawnSparkles(ws[0] + 0.5, ws[1] + 1.0, ws[2] + 0.5, 0xFF44FF66, 8);
                }
            }
        }
        if (!isNight && m.profession >= VillagerTrades.PROF_FARMER && m.jobX != Integer.MIN_VALUE && m.offers != null) {
            if (world.getBlock(m.jobX, m.jobY, m.jobZ) != Block.AIR && Block.isWorkstation(world.getBlock(m.jobX, m.jobY, m.jobZ))) {
                boolean needRestock = false;
                for (VillagerTrades.TradeOffer off : m.offers) if (off.uses > 0) { needRestock = true; break; }
                boolean canRestockToday = (curDay != m.lastRestockDay) || (m.restockCount < 2);
                if (needRestock && canRestockToday) {
                    double dx = m.jobX + 0.5 - m.x, dz = m.jobZ + 0.5 - m.z;
                    double d = Math.hypot(dx, dz);
                    if (d < 2.6) {
                        for (VillagerTrades.TradeOffer off : m.offers) off.uses = 0;
                        if (curDay != m.lastRestockDay) { m.lastRestockDay = curDay; m.restockCount = 1; }
                        else m.restockCount++;
                        spawnSparkles(m.x, m.y + 0.6, m.z, 0xFF44FF66, 8);
                        Audio.villagerYes(m.x, m.y + 1.5, m.z);
                    } else if (d < 48.0) {
                        m.targetYaw = (float) Math.atan2(-dx, dz); m.moving = true;
                        tryVillagerOpenDoor(world, m);
                        return;
                    }
                }
            } else if (!m.tradesLocked) {
                m.profession = VillagerTrades.PROF_NONE; m.offers = null; m.jobX = Integer.MIN_VALUE;
            }
        }
        m.aiTimer--;
        if (m.aiTimer <= 0) {
            m.aiTimer = 35 + rand.nextInt(70);
            Mob peer = null;
            for (Mob o : mobs) { if (o != m && o.type == MOB_VILLAGER && Math.hypot(o.x - m.x, o.z - m.z) < 4.0) { peer = o; break; } }
            if (peer != null && rand.nextFloat() < 0.55f) {
                m.targetYaw = (float) Math.atan2(-(peer.x - m.x), peer.z - m.z); m.moving = false; m.nodTimer = 18;
            } else {
                m.moving = rand.nextFloat() < 0.55f;
                m.targetYaw = rand.nextFloat() * (float) (Math.PI * 2);
            }
        }
        if (m.moving) tryVillagerOpenDoor(world, m);
    }

    void tryVillagerOpenDoor(World world, Mob m) {
        int fx = (int) Math.floor(m.x - Math.sin(m.yaw) * 0.9);
        int fy = (int) Math.floor(m.y + 0.2);
        int fz = (int) Math.floor(m.z + Math.cos(m.yaw) * 0.9);
        if (Block.isWoodDoor(world.getBlock(fx, fy, fz)) && (world.getMeta(fx, fy, fz) & 4) == 0) toggleDoor(world, fx, fy, fz, true);
    }

    private void closeNearbyDoor(World world, int cx, int cy, int cz) {
        for (int dz = -4; dz <= 4; dz++)
            for (int dx = -4; dx <= 4; dx++)
                if (Block.isWoodDoor(world.getBlock(cx + dx, cy, cz + dz)) && (world.getMeta(cx + dx, cy, cz + dz) & 4) != 0)
                    toggleDoor(world, cx + dx, cy, cz + dz, false);
    }

    public static void toggleDoor(World world, int x, int y, int z, boolean open) {
        int id = world.getBlock(x, y, z);
        if (!Block.isDoor(id)) return;
        int meta = world.getMeta(x, y, z);
        int by = (meta & 8) != 0 ? (y - 1) : y;
        if (world.getBlock(x, by, z) != id) return;
        int bm = world.getMeta(x, by, z);
        int nb = open ? (bm | 4) : (bm & ~4);
        world.setBlock(x, by, z, id, nb, true);
        if (world.getBlock(x, by + 1, z) == id) world.setBlock(x, by + 1, z, id, nb | 8, true);
        Audio.doorToggle(id == Block.IRON_DOOR, open, x + 0.5, by + 1.0, z + 0.5);
    }

    void tryZombieBashDoor(World world, Mob m) {
        int fx = (int) Math.floor(m.x - Math.sin(m.yaw) * 0.95);
        int fy = (int) Math.floor(m.y + 0.2);
        int fz = (int) Math.floor(m.z + Math.cos(m.yaw) * 0.95);
        if (Block.isWoodDoor(world.getBlock(fx, fy, fz)) && (world.getMeta(fx, fy, fz) & 4) == 0) {
            m.doorBreakTick++;
            if ((m.doorBreakTick % 15) == 1) Audio.zombieDoorHit(fx + 0.5, fy + 1.0, fz + 0.5);
            if (m.doorBreakTick >= 60) {
                m.doorBreakTick = 0;
                int by = (world.getMeta(fx, fy, fz) & 8) != 0 ? (fy - 1) : fy;
                world.setBlock(fx, by, fz, Block.AIR, 0, true);
                if (Block.isWoodDoor(world.getBlock(fx, by + 1, fz))) world.setBlock(fx, by + 1, fz, Block.AIR, 0, true);
                Audio.zombieDoorBreak(fx + 0.5, by + 1.0, fz + 0.5);
                spawnBlockParticles(fx, by, fz, Block.OAK_PLANKS, 10);
            }
        } else {
            m.doorBreakTick = 0;
        }
    }

    int[] findNearestBlock(World world, int cx, int cy, int cz, int radius, int targetId, boolean unused) {
        int[] best = null;
        double bestD2 = Double.MAX_VALUE;
        for (int dy = -3; dy <= 4; dy++) {
            int y = cy + dy;
            if (y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) continue;
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    int b = world.getBlock(cx + dx, y, cz + dz);
                    if (b == targetId) {
                        double d2 = dx * dx + dy * dy * 4.0 + dz * dz;
                        if (d2 < bestD2) { bestD2 = d2; best = new int[]{cx + dx, y, cz + dz}; }
                    }
                }
            }
        }
        return best;
    }

    int[] findNearestBed(World world, int cx, int cy, int cz, int radius) {
        int[] best = null;
        double bestD2 = Double.MAX_VALUE;
        for (int dy = -3; dy <= 4; dy++) {
            int y = cy + dy;
            if (y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) continue;
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    int b = world.getBlock(cx + dx, y, cz + dz);
                    if (Block.isBed(b)) {
                        double d2 = dx * dx + dy * dy * 4.0 + dz * dz;
                        if (d2 < bestD2) { bestD2 = d2; best = new int[]{cx + dx, y, cz + dz}; }
                    }
                }
            }
        }
        return best;
    }

    private int[] findUnclaimedWorkstation(World world, int cx, int cy, int cz, int radius) {
        int[] best = null;
        double bestD2 = Double.MAX_VALUE;
        for (int dy = -4; dy <= 5; dy++) {
            int y = cy + dy;
            if (y <= Chunk.MIN_Y || y >= Chunk.MAX_Y - 1) continue;
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    int b = world.getBlock(cx + dx, y, cz + dz);
                    if (Block.isWorkstation(b) && !isWorkstationClaimed(cx + dx, y, cz + dz)) {
                        double d2 = dx * dx + dy * dy * 4.0 + dz * dz;
                        if (d2 < bestD2) { bestD2 = d2; best = new int[]{cx + dx, y, cz + dz, b}; }
                    }
                }
            }
        }
        return best;
    }

    private boolean isWorkstationClaimed(int x, int y, int z) {
        for (Mob o : mobs) if (o.type == MOB_VILLAGER && o.jobX == x && o.jobY == y && o.jobZ == z) return true;
        return false;
    }

    boolean collidesMob(World w, double x, double y, double z, float hw, float h) {
        int x0 = (int) Math.floor(x - hw), x1 = (int) Math.floor(x + hw);
        int y0 = (int) Math.floor(y), y1 = (int) Math.floor(y + h);
        int z0 = (int) Math.floor(z - hw), z1 = (int) Math.floor(z + hw);
        for (int yy = y0; yy <= y1; yy++)
            for (int zz = z0; zz <= z1; zz++)
                for (int xx = x0; xx <= x1; xx++) {
                    int id = w.getBlock(xx, yy, zz);
                    if (!Block.solid[id] || Block.isCarpet(id) || id == Block.SCAFFOLDING) continue;
                    if(id==Block.POINTED_DRIPSTONE){
                        for(float[] b:w.blockBoxes(xx,yy,zz))
                            if(x+hw>xx+b[0] && x-hw<xx+b[3] && y+h>yy+b[1] && y<yy+b[4]
                                    && z+hw>zz+b[2] && z-hw<zz+b[5])return true;
                        continue;
                    }
                    if (Block.isDoor(id) && (w.getMeta(xx, yy, zz) & 4) != 0) continue;
                    if (Variants.type(id) == Block.OAK_FENCE_GATE && (w.getMeta(xx, yy, zz) & 4) != 0) continue;
                    return true;
                }
        return false;
    }
}
