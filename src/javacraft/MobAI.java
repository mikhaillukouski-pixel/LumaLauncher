package javacraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Implements full AI, boss fights, player interactions, loot tables, and natural spawning for all 78 mobs. */
public final class MobAI {
    private static final int[] HORSE_ARMOR_ITEMS = {
            Item.LEATHER_HORSE_ARMOR, Item.IRON_HORSE_ARMOR, Item.GOLDEN_HORSE_ARMOR, Item.DIAMOND_HORSE_ARMOR
    };

    private MobAI() {}

    public static void initSpawnVariant(Entities e, World w, Entities.Mob m) {
        Random r = e.rand;
        int biome = w != null ? w.getBiome((int) Math.floor(m.x), (int) Math.floor(m.z)) : WorldGen.BIOME_PLAINS;
        switch (m.type) {
            case Entities.MOB_SHEEP: {
                float f = r.nextFloat();
                if (f < 0.818f) m.woolColor = 0; // white
                else if (f < 0.87f) m.woolColor = 15; // black
                else if (f < 0.92f) m.woolColor = 7; // gray
                else if (f < 0.97f) m.woolColor = 8; // light gray
                else if (f < 0.997f) m.woolColor = 12; // brown
                else m.woolColor = 6; // rare 0.3% pink sheep!
                break;
            }
            case Entities.MOB_SLIME:
            case Entities.MOB_MAGMA_CUBE: {
                int[] sz = {1, 2, 4};
                m.setSlimeSize(sz[r.nextInt(3)]);
                break;
            }
            case Entities.MOB_WOLF:
                if (biome == WorldGen.BIOME_TAIGA) m.variant = r.nextBoolean() ? 1 : 5;
                else if (biome == WorldGen.BIOME_FOREST) m.variant = 8;
                else if (biome == WorldGen.BIOME_MOUNTAINS) m.variant = 7;
                else m.variant = r.nextInt(9);
                break;
            case Entities.MOB_CAT:
                m.variant = r.nextInt(11);
                break;
            case Entities.MOB_PARROT:
                m.variant = r.nextInt(5);
                break;
            case Entities.MOB_FOX:
                m.variant = (biome == WorldGen.BIOME_TAIGA) ? 1 : 0;
                break;
            case Entities.MOB_FROG:
                m.variant = (biome == WorldGen.BIOME_DESERT || biome == WorldGen.BIOME_BADLANDS) ? 1
                        : (biome == WorldGen.BIOME_TAIGA || biome == WorldGen.BIOME_MOUNTAINS ? 2 : 0);
                break;
            case Entities.MOB_AXOLOTL:
                m.variant = (r.nextInt(1200) == 0) ? 4 : r.nextInt(4);
                break;
            case Entities.MOB_PANDA: {
                float p = r.nextFloat();
                m.variant = p < 0.55f ? 0 : (p < 0.70f ? 1 : (p < 0.82f ? 2 : (p < 0.92f ? 3 : (p < 0.97f ? 4 : (p < 0.995f ? 5 : 6)))));
                break;
            }
            case Entities.MOB_HORSE:
                m.variant = r.nextInt(7);
                m.maxHealth = 15f + r.nextInt(16);
                m.health = m.maxHealth;
                break;
            case Entities.MOB_LLAMA:
            case Entities.MOB_TRADER_LLAMA:
                m.variant = r.nextInt(4);
                m.maxHealth = 15f + r.nextInt(16);
                m.health = m.maxHealth;
                break;
            case Entities.MOB_RABBIT:
                m.variant = (biome == WorldGen.BIOME_TAIGA) ? 1 : (biome == WorldGen.BIOME_DESERT ? 4 : r.nextInt(6));
                break;
            case Entities.MOB_TROPICAL_FISH:
                m.variant = r.nextInt(16);
                break;
            case Entities.MOB_MOOSHROOM:
                m.variant = r.nextInt(20) == 0 ? 1 : 0;
                break;
            case Entities.MOB_DROWNED:
                m.variant = r.nextFloat() < 0.14f ? 1 : 0; // 1 = Trident drowned
                break;
            case Entities.MOB_PILLAGER:
                m.variant = r.nextFloat() < 0.12f ? 1 : 0; // 1 = Raid Captain
                break;
            case Entities.MOB_POLAR_BEAR:
                m.variant = r.nextFloat() < 0.25f ? 1 : 0; // 1 = Cub
                break;
            case Entities.MOB_WANDERING_TRADER:
                m.offers = generateWanderingTrades(r);
                m.lifeTicks = 48000;
                break;
        }
    }

    private static List<VillagerTrades.TradeOffer> generateWanderingTrades(Random r) {
        List<VillagerTrades.TradeOffer> out = new ArrayList<>();
        int[][] pool = {
                {Item.EMERALD, 1, Block.OAK_SAPLING, 1, 8},
                {Item.EMERALD, 3, Item.SLIME_BALL, 1, 5},
                {Item.EMERALD, 2, Item.PRISMARINE_SHARD, 2, 6},
                {Item.EMERALD, 1, Item.KELP, 3, 12},
                {Item.EMERALD, 2, Item.BAMBOO, 2, 8},
                {Item.EMERALD, 5, Item.NAUTILUS_SHELL, 1, 5},
                {Item.EMERALD, 3, Item.TORCHFLOWER_SEEDS, 1, 4},
                {Item.EMERALD, 4, Item.AMETHYST_SHARD, 2, 6},
                {Item.EMERALD, 1, Item.GLOW_BERRIES, 2, 8},
                {Item.EMERALD, 2, Item.HONEYCOMB, 2, 6}
        };
        for (int i = 0; i < 6; i++) {
            int[] ch = pool[(i * 2 + r.nextInt(2)) % pool.length];
            out.add(new VillagerTrades.TradeOffer(ch[0], ch[1], 0, 0, ch[2], ch[3], ch[4], 0, null));
        }
        return out;
    }

    public static void onPlayerWake(World w, Entities e, Player p) {
        for (Entities.Mob m : e.mobs) {
            if (m.type == Entities.MOB_CAT && m.tamed && m.alive() && Math.hypot(m.x - p.x, m.z - p.z) < 24.0) {
                if (e.rand.nextFloat() < 0.70f) {
                    int[] gifts = {Item.RABBIT_FOOT, Item.RABBIT_HIDE, Item.STRING, Item.ROTTEN_FLESH, Item.FEATHER, Item.PHANTOM_MEMBRANE};
                    int dropId = gifts[e.rand.nextInt(gifts.length)];
                    e.spawnDrop(p.x, p.y + 0.4, p.z, new Item.Stack(dropId, 1));
                    Audio.playGroup3D("mob/cat/purreow", 0.7f, 0.9f, 1.1f, Audio.CAT_FRIENDLY, m.x, m.y + 0.5, m.z, 16f);
                }
            }
        }
    }

    /** Right-click interaction with any mob: returns 0 = fall through, 1 = handled, 2 = open Villager/Trader UI. */
    public static int interactMob(World w, Entities e, Player p, Entities.Mob m) {
        if (m == null || !m.alive()) return 0;
        Item.Stack[] srcArr = !Item.empty(p.held()) ? p.inv : (!Item.empty(p.offhand[0]) ? p.offhand : null);
        int srcIdx = (srcArr == p.inv) ? p.selected : 0;
        Item.Stack st = srcArr != null ? srcArr[srcIdx] : null;
        int id = st != null ? st.id : 0;

        // Handle breeding foods before riding, sitting or feeding consumes the interaction.
        boolean pairFood = switch(m.type) {
            case MobRegistry.ARMADILLO -> id==Item.SPIDER_EYE;
            case MobRegistry.AXOLOTL -> id==Item.TROPICAL_FISH_BUCKET;
            case MobRegistry.CAT, MobRegistry.OCELOT -> m.tamed && (id==Item.COD || id==Item.SALMON);
            case MobRegistry.WOLF -> m.tamed && m.health>=m.maxHealth && (id==Item.BEEF || id==Item.COOKED_BEEF ||
                    id==Item.PORKCHOP || id==Item.COOKED_PORKCHOP || id==Item.CHICKEN || id==Item.COOKED_CHICKEN ||
                    id==Item.MUTTON || id==Item.COOKED_MUTTON || id==Item.RABBIT || id==Item.ROTTEN_FLESH);
            case MobRegistry.FOX -> id==Item.SWEET_BERRIES || id==Item.GLOW_BERRIES;
            case MobRegistry.HOGLIN -> id==Block.CRIMSON_FUNGUS;
            case MobRegistry.HORSE, MobRegistry.DONKEY -> m.tamed && (id==Item.GOLDEN_CARROT || id==Item.GOLDEN_APPLE);
            case MobRegistry.LLAMA -> id==Block.HAY_BLOCK;
            case MobRegistry.PANDA -> id==Item.BAMBOO;
            case MobRegistry.SNIFFER -> id==Item.TORCHFLOWER_SEEDS && m.ageTicks>=1200;
            default -> false;
        };
        if(pairFood && m.breedCooldown==0) {
            consumeItem(w,p,srcArr,srcIdx,1);
            if(id==Item.TROPICAL_FISH_BUCKET && w.gameMode!=1 && !p.addItem(new Item.Stack(Item.WATER_BUCKET,1)))
                e.spawnDrop(p.x,p.y,p.z,new Item.Stack(Item.WATER_BUCKET,1));
            if(m.type==MobRegistry.FOX) m.tamed=true;
            if(m.type==MobRegistry.PANDA) m.health=Math.min(m.maxHealth,m.health+4);
            m.loveTicks=600;
            e.spawnSparkles(m.x,m.y+0.7,m.z,0xFFFF4466,8);
            for(var mate:e.mobs) {
                if(mate==m || !mate.alive() || mate.loveTicks<=0 || mate.breedCooldown>0 ||
                        Math.hypot(mate.x-m.x,mate.z-m.z)>6 || Math.abs(mate.y-m.y)>4) continue;
                boolean mule=(m.type==MobRegistry.HORSE && mate.type==MobRegistry.DONKEY) ||
                        (m.type==MobRegistry.DONKEY && mate.type==MobRegistry.HORSE);
                if(!mule && mate.type!=m.type) continue;
                int child=mule ? MobRegistry.MULE : m.type;
                m.loveTicks=mate.loveTicks=0;
                m.breedCooldown=mate.breedCooldown=6000;
                if(child==MobRegistry.SNIFFER) e.spawnDrop(m.x,m.y+0.5,m.z,new Item.Stack(Item.SNIFFER_EGG,1));
                else {
                    var baby=e.spawnMob(child,w,(m.x+mate.x)/2,m.y,(m.z+mate.z)/2);
                    if(baby!=null) baby.breedCooldown=1200;
                }
                w.progress.breed(child);
                p.addXp(2f);
                break;
            }
            p.swing(); return 1;
        }

        if (m.type == Entities.MOB_VILLAGER) {
            if (m.profession < VillagerTrades.PROF_FARMER || m.offers == null || m.offers.isEmpty()) {
                m.headShakeTimer = 26;
                Audio.villagerNo(m.x, m.y + 1.5, m.z);
                p.swing();
                return 1;
            }
            return 2;
        }
        if (m.type == Entities.MOB_WANDERING_TRADER) {
            if (m.offers == null || m.offers.isEmpty()) m.offers = generateWanderingTrades(e.rand);
            return 2;
        }
        if (m.type == Entities.MOB_ZOMBIE_VILLAGER) {
            if (id == Item.GOLDEN_APPLE) {
                if (m.weaknessTicks > 0 && m.curingTicks == 0) {
                    m.curingTicks = 3600;
                    consumeItem(w, p, srcArr, srcIdx, 1);
                    Audio.zombieCureStart(m.x, m.y + 1.4, m.z);
                    e.spawnSparkles(m.x, m.y + 0.5, m.z, 0xFFFF3838, 16);
                    p.swing();
                } else {
                    Audio.villagerNo(m.x, m.y + 1.4, m.z);
                }
                return 1;
            }
            return 0;
        }

        // Flint & Steel / Fire Charge ignites Creeper
        if (m.type == Entities.MOB_CREEPER && (id == Item.FLINT_AND_STEEL || id == Item.FIRE_CHARGE)) {
            if (!m.stateFlag) {
                m.stateFlag = true;
                if (m.fuseTimer <= 0) {
                    m.fuseTimer = 1;
                    Audio.fuse(m.x, m.y + 0.8, m.z);
                }
                Audio.ignite(m.x, m.y + 0.8, m.z);
                if (id == Item.FIRE_CHARGE) consumeItem(w, p, srcArr, srcIdx, 1);
                else damageTool(w, p, srcArr, srcIdx);
                p.swing();
            }
            return 1;
        }

        // Shears interactions (Sheep, Mooshroom, Bogged, Snow Golem, Wolf Armor removal)
        if (id == Item.SHEARS) {
            if (m.type == Entities.MOB_SHEEP && !m.sheared) {
                m.sheared = true;
                e.spawnDrop(m.x, m.y + 0.8, m.z, new Item.Stack(m.woolColor == 9 ? Block.CYAN_WOOL : Block.WOOL, 1 + e.rand.nextInt(3)));
                Audio.playFile3D("mob/sheep/shear.ogg", 0.8f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 0.6, m.z, 16f);
                damageTool(w, p, srcArr, srcIdx); p.swing(); return 1;
            }
            if (m.type == Entities.MOB_MOOSHROOM) {
                int drop = m.variant == 1 ? Item.BROWN_MUSHROOM : Item.RED_MUSHROOM;
                e.spawnDrop(m.x, m.y + 0.8, m.z, new Item.Stack(drop, 5));
                Audio.playFile3D("mob/mooshroom/convert1.ogg", 0.85f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 0.8, m.z, 16f);
                Entities.Mob cow = e.spawnMob(Entities.MOB_COW, w, m.x, m.y, m.z);
                if (cow != null) { cow.yaw = m.yaw; cow.health = m.health; }
                e.mobs.remove(m);
                damageTool(w, p, srcArr, srcIdx); p.swing(); return 1;
            }
            if (m.type == Entities.MOB_BOGGED && !m.sheared) {
                m.sheared = true;
                e.spawnDrop(m.x, m.y + 1.6, m.z, new Item.Stack(e.rand.nextBoolean() ? Item.RED_MUSHROOM : Item.BROWN_MUSHROOM, 2));
                Audio.playFile3D("mob/sheep/shear.ogg", 0.7f, 1.0f, 1.15f, Audio.CAT_HOSTILE, m.x, m.y + 1.4, m.z, 16f);
                damageTool(w, p, srcArr, srcIdx); p.swing(); return 1;
            }
            if (m.type == Entities.MOB_SNOW_GOLEM && !m.sheared) {
                m.sheared = true;
                Audio.playFile3D("mob/sheep/shear.ogg", 0.75f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 1.5, m.z, 16f);
                damageTool(w, p, srcArr, srcIdx); p.swing(); return 1;
            }
            if (m.type == Entities.MOB_WOLF && m.tamed && m.armorItem == Item.WOLF_ARMOR) {
                m.armorItem = 0; m.armorHp = 0;
                e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.WOLF_ARMOR, 1));
                w.grantAdvancement("remove_wolf_armor");
                damageTool(w, p, srcArr, srcIdx); p.swing(); return 1;
            }
        }

        // Name Tag: rename any mob permanently; Lead: toggle leash on non-hostile mobs
        if (id == Item.NAME_TAG && st.customName != null && !st.customName.isEmpty()) {
            m.customName = st.customName;
            m.persistent = true;
            if (w.gameMode != 1) consumeItem(w, p, srcArr, srcIdx, 1);
            Audio.pop();
            p.swing();
            return 1;
        }
        if (id == Item.LEAD && !m.hostile && m.type != Entities.MOB_VILLAGER && m.type != Entities.MOB_WANDERING_TRADER) {
            if (!m.leashed) {
                m.leashed = true;
                if(m.type==Entities.MOB_FROG) w.progress.part("leash_all_frog_variants",""+m.variant);
                m.persistent = true;
                consumeItem(w, p, srcArr, srcIdx, 1);
            } else {
                m.leashed = false;
                if (w.gameMode != 1) e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.LEAD, 1));
            }
            Audio.playGroup3D("step/wool", 0.7f, 0.95f, 1.15f, Audio.CAT_FRIENDLY, m.x, m.y + 0.6, m.z, 12f);
            p.swing();
            return 1;
        }

        // Brush on Armadillo -> drops Armadillo Scute!
        if (id == Item.BRUSH && m.type == Entities.MOB_ARMADILLO) {
            e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.ARMADILLO_SCUTE, 1));
            w.grantAdvancement("brush_armadillo");
            Audio.playGroup3D("mob/armadillo/brush_armadillo", 0.8f, 0.95f, 1.08f, Audio.CAT_FRIENDLY, m.x, m.y + 0.4, m.z, 16f);
            damageTool(w, p, srcArr, srcIdx); p.swing(); return 1;
        }

        // Milking (Cow, Mooshroom, Goat) & Mushroom Stew (Mooshroom + Bowl)
        if (id == Item.BUCKET && (m.type == Entities.MOB_COW || m.type == Entities.MOB_MOOSHROOM || m.type == Entities.MOB_GOAT)) {
            if (w.gameMode != 1) {
                consumeItem(w, p, srcArr, srcIdx, 1);
                if (!p.addItem(new Item.Stack(Item.MILK_BUCKET, 1))) e.spawnDrop(p.x, p.y + 0.5, p.z, new Item.Stack(Item.MILK_BUCKET, 1));
            }
            Audio.playGroup3D("mob/mooshroom/milk", 0.8f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 0.8, m.z, 16f);
            p.swing(); return 1;
        }
        if (id == Item.BOWL && m.type == Entities.MOB_MOOSHROOM) {
            if (w.gameMode != 1) {
                consumeItem(w, p, srcArr, srcIdx, 1);
                if (!p.addItem(new Item.Stack(Item.MUSHROOM_STEW, 1))) e.spawnDrop(p.x, p.y + 0.5, p.z, new Item.Stack(Item.MUSHROOM_STEW, 1));
            }
            Audio.playGroup3D("mob/mooshroom/milk", 0.7f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 0.8, m.z, 16f);
            p.swing(); return 1;
        }

        // Water Bucket scoop (Cod, Salmon, Tropical Fish, Pufferfish, Axolotl, Tadpole)
        if (id == Item.WATER_BUCKET) {
            int outBucket = m.type == Entities.MOB_COD ? Item.COD_BUCKET
                    : m.type == Entities.MOB_SALMON ? Item.SALMON_BUCKET
                    : m.type == Entities.MOB_TROPICAL_FISH ? Item.TROPICAL_FISH_BUCKET
                    : m.type == Entities.MOB_PUFFERFISH ? Item.PUFFERFISH_BUCKET
                    : m.type == Entities.MOB_AXOLOTL ? Item.AXOLOTL_BUCKET
                    : m.type == Entities.MOB_TADPOLE ? Item.TADPOLE_BUCKET : 0;
            if (outBucket > 0) {
                w.grantAdvancement(outBucket==Item.AXOLOTL_BUCKET ? "axolotl_in_a_bucket" : outBucket==Item.TADPOLE_BUCKET ? "tadpole_in_a_bucket" : "tactical_fishing");
                if (w.gameMode != 1) {
                    consumeItem(w, p, srcArr, srcIdx, 1);
                    if (!p.addItem(new Item.Stack(outBucket, 1))) e.spawnDrop(p.x, p.y + 0.5, p.z, new Item.Stack(outBucket, 1));
                }
                Audio.bucketFillWater(m.x, m.y + 0.3, m.z);
                e.mobs.remove(m); p.swing(); return 1;
            }
        }

        // Wolf: Bone tame (8 HP -> 40 HP!), meat heal, Wolf Armor equip, sit toggle
        if (m.type == Entities.MOB_WOLF) {
            if (!m.tamed && id == Item.BONE) {
                consumeItem(w, p, srcArr, srcIdx, 1);
                if (e.rand.nextInt(3) == 0) {
                    m.tamed = true; w.progress.tame(m); m.maxHealth = 40f; m.health = 40f; m.aggroTimer = 0; m.hostile = false;
                    e.spawnSparkles(m.x, m.y + 0.6, m.z, 0xFFFF4466, 12);
                } else {
                    e.spawnSparkles(m.x, m.y + 0.6, m.z, 0xFF777777, 5);
                }
                p.swing(); return 1;
            }
            if (m.tamed) {
                if (id == Item.WOLF_ARMOR && m.armorItem == 0) {
                    m.armorItem = Item.WOLF_ARMOR; m.armorHp = 64;
                    consumeItem(w, p, srcArr, srcIdx, 1);
                    Audio.place3D(Block.STONE, m.x, m.y + 0.5, m.z);
                    p.swing(); return 1;
                }
                if (m.armorItem == Item.WOLF_ARMOR && id == Item.ARMADILLO_SCUTE && m.armorHp < 64) {
                    m.armorHp = Math.min(64, m.armorHp + 8);
                    w.grantAdvancement("repair_wolf_armor");
                    consumeItem(w, p, srcArr, srcIdx, 1);
                    p.swing(); return 1;
                }
                if ((id == Item.BEEF || id == Item.COOKED_BEEF || id == Item.PORKCHOP || id == Item.COOKED_PORKCHOP
                        || id == Item.MUTTON || id == Item.COOKED_MUTTON || id == Item.CHICKEN || id == Item.COOKED_CHICKEN
                        || id == Item.RABBIT || id == Item.ROTTEN_FLESH) && m.health < m.maxHealth) {
                    m.health = Math.min(m.maxHealth, m.health + 4f);
                    consumeItem(w, p, srcArr, srcIdx, 1);
                    e.spawnSparkles(m.x, m.y + 0.6, m.z, 0xFFFF5577, 6);
                    p.swing(); return 1;
                }
                m.sitting = !m.sitting;
                m.moving = false;
                p.swing(); return 1;
            }
        }

        // Cat & Ocelot: tame / trust with raw Cod or Salmon + sit toggle
        if (m.type == Entities.MOB_CAT) {
            if (!m.tamed && (id == Item.COD || id == Item.SALMON)) {
                consumeItem(w, p, srcArr, srcIdx, 1);
                if (e.rand.nextInt(3) == 0) {
                    m.tamed = true; w.progress.tame(m); m.sitting = true;
                    e.spawnSparkles(m.x, m.y + 0.4, m.z, 0xFFFF4466, 10);
                    Audio.playGroup3D("mob/cat/purr", 0.7f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 0.4, m.z, 16f);
                } else {
                    e.spawnSparkles(m.x, m.y + 0.4, m.z, 0xFF777777, 4);
                }
                p.swing(); return 1;
            }
            if (m.tamed) { m.sitting = !m.sitting; m.moving = false; p.swing(); return 1; }
        }
        if (m.type == Entities.MOB_OCELOT && (id == Item.COD || id == Item.SALMON)) {
            consumeItem(w, p, srcArr, srcIdx, 1);
            m.tamed = true; w.progress.tame(m); // trusting ocelot stops fleeing player
            e.spawnSparkles(m.x, m.y + 0.4, m.z, 0xFFFF4466, 8);
            p.swing(); return 1;
        }

        // Parrot: tame with Wheat Seeds, sit toggle, INSTANT DEATH on Cookie!
        if (m.type == Entities.MOB_PARROT) {
            if (id == Item.COOKIE) {
                consumeItem(w, p, srcArr, srcIdx, 1);
                e.hurtMob(m, 999f, 0, 0.1, 0, p, false, false, true);
                p.swing(); return 1;
            }
            if (!m.tamed && (id == Item.WHEAT_SEEDS || id == Item.TORCHFLOWER_SEEDS)) {
                consumeItem(w, p, srcArr, srcIdx, 1);
                if (e.rand.nextInt(3) == 0) { m.tamed = true; w.progress.tame(m); e.spawnSparkles(m.x, m.y + 0.4, m.z, 0xFFFF4466, 10); }
                p.swing(); return 1;
            }
            if (m.tamed) { m.sitting = !m.sitting; p.swing(); return 1; }
        }

        // Iron Golem repair with Iron Ingot (+25 HP)
        if (m.type == Entities.MOB_IRON_GOLEM && id == Item.IRON_INGOT && m.health < m.maxHealth) {
            m.health = Math.min(m.maxHealth, m.health + 25f);
            consumeItem(w, p, srcArr, srcIdx, 1);
            Audio.playFile3D("mob/irongolem/repair.ogg", 0.85f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 1.5, m.z, 20f);
            e.spawnSparkles(m.x, m.y + 1.2, m.z, 0xFFFFFFFF, 8);
            p.swing(); return 1;
        }

        // Piglin Gold Ingot bartering (6 seconds!)
        if (m.type == Entities.MOB_PIGLIN && id == Item.GOLD_INGOT && m.barterTicks == 0) {
            consumeItem(w, p, srcArr, srcIdx, 1);
            m.barterTicks = 120;
            if(m.aggroTimer>0) w.grantAdvancement("distract_piglin");
            m.moving = false;
            Audio.playGroup3D("mob/piglin/admire", 0.8f, 0.95f, 1.08f, Audio.CAT_FRIENDLY, m.x, m.y + 1.4, m.z, 18f);
            p.swing(); return 1;
        }

        // Allay item holding & Amethyst Shard duplication!
        if (m.type == Entities.MOB_ALLAY) {
            if (id == Item.AMETHYST_SHARD) {
                consumeItem(w, p, srcArr, srcIdx, 1);
                e.spawnMob(Entities.MOB_ALLAY, w, m.x + 0.5, m.y + 0.2, m.z + 0.5);
                e.spawnSparkles(m.x, m.y + 0.5, m.z, 0xFFAA44FF, 16);
                Audio.playGroup3D("mob/allay/item_given", 0.8f, 1.0f, 1.15f, Audio.CAT_FRIENDLY, m.x, m.y + 0.5, m.z, 16f);
                p.swing(); return 1;
            }
            if (id > 0 && m.carryItem == 0) {
                m.carryItem = id;
                consumeItem(w, p, srcArr, srcIdx, 1);
                Audio.playGroup3D("mob/allay/item_given", 0.8f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 0.5, m.z, 16f);
                p.swing(); return 1;
            } else if (id == 0 && m.carryItem > 0) {
                e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(m.carryItem, 1));
                m.carryItem = 0;
                p.swing(); return 1;
            }
        }

        // Llama Carpet & Chest, Horse Armor, Saddles & Mounting (Horse, Donkey, Mule, Camel, Pig, Strider, Llama)
        if ((m.type == Entities.MOB_LLAMA || m.type == Entities.MOB_TRADER_LLAMA) && (id == Block.WOOL || id == Block.CYAN_WOOL)) {
            m.woolColor = (id == Block.CYAN_WOOL) ? 9 : 14;
            m.stateFlag = true;
            consumeItem(w, p, srcArr, srcIdx, 1);
            Audio.playFile3D("mob/llama/swag.ogg", 0.8f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 1.2, m.z, 16f);
            p.swing(); return 1;
        }
        if (m.type == Entities.MOB_HORSE && (id >= Item.IRON_HORSE_ARMOR && id <= Item.LEATHER_HORSE_ARMOR)) {
            m.armorItem = id;
            consumeItem(w, p, srcArr, srcIdx, 1);
            Audio.playFile3D("mob/horse/armor.ogg", 0.8f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 1.0, m.z, 16f);
            p.swing(); return 1;
        }
        if (id == Item.SADDLE && (m.type == Entities.MOB_PIG || m.type == Entities.MOB_STRIDER || m.type == Entities.MOB_HORSE || m.type == Entities.MOB_DONKEY || m.type == Entities.MOB_MULE || m.type == Entities.MOB_CAMEL) && !m.saddled) {
            m.saddled = true;
            consumeItem(w, p, srcArr, srcIdx, 1);
            Audio.playFile3D("mob/horse/leather.ogg", 0.8f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 1.0, m.z, 16f);
            p.swing(); return 1;
        }
        if (isBreedFood(m.type, id) && m.breedCooldown == 0 && (m.type == Entities.MOB_CAMEL || m.type == Entities.MOB_PIG || m.type == Entities.MOB_STRIDER)) {
            consumeItem(w, p, srcArr, srcIdx, 1);
            m.loveTicks = 600;
            e.spawnSparkles(m.x, m.y + 0.7, m.z, 0xFFFF4466, 8);
            for (Entities.Mob other : e.mobs) {
                if (other != m && other.type == m.type && other.loveTicks > 0 && Math.hypot(other.x - m.x, other.z - m.z) < 6.0) {
                    m.loveTicks = 0; other.loveTicks = 0; m.breedCooldown = 6000; other.breedCooldown = 6000;
                    w.progress.breed(m.type);
                    Entities.Mob baby = e.spawnMob(m.type, w, (m.x + other.x) * 0.5, m.y, (m.z + other.z) * 0.5);
                    if (baby != null) baby.health = baby.maxHealth;
                    p.addXp(2f);
                    break;
                }
            }
            p.swing(); return 1;
        }
        if (m.type == Entities.MOB_CAMEL || m.type == Entities.MOB_HORSE || m.type == Entities.MOB_DONKEY || m.type == Entities.MOB_MULE
                || ((m.type == Entities.MOB_PIG || m.type == Entities.MOB_STRIDER) && m.saddled)) {
            if (!m.tamed && (m.type == Entities.MOB_HORSE || m.type == Entities.MOB_DONKEY || m.type == Entities.MOB_MULE)) {
                if (id == Item.APPLE || id == Item.GOLDEN_APPLE || id == Item.GOLDEN_CARROT || id == Item.WHEAT) {
                    m.health = Math.min(m.maxHealth, m.health + 4f);
                    consumeItem(w, p, srcArr, srcIdx, 1);
                    e.spawnSparkles(m.x, m.y + 1.1, m.z, 0xFFFF5577, 6);
                    p.swing(); return 1;
                }
                if (e.rand.nextInt(3) == 0) {
                    m.tamed = true; w.progress.tame(m);
                    e.spawnSparkles(m.x, m.y + 1.2, m.z, 0xFFFF4466, 12);
                } else {
                    Audio.playGroup3D("mob/horse/angry", 0.7f, 0.9f, 1.1f, Audio.CAT_FRIENDLY, m.x, m.y + 1.0, m.z, 16f);
                }
            }
            p.mountMob(m);
            p.swing(); return 1;
        }

        // Panda bamboo feeding / Tadpole Slime Ball growth / Dolphin fish play / Breeding hearts
        if (m.type == Entities.MOB_PANDA && id == Item.BAMBOO) {
            consumeItem(w, p, srcArr, srcIdx, 1);
            m.health = Math.min(m.maxHealth, m.health + 4f);
            m.loveTicks = 600;
            e.spawnSparkles(m.x, m.y + 0.9, m.z, 0xFF66FF66, 8);
            p.swing(); return 1;
        }
        if (m.type == Entities.MOB_TADPOLE && id == Item.SLIME_BALL) {
            consumeItem(w, p, srcArr, srcIdx, 1);
            m.specialTimer = Math.max(1, m.specialTimer - 600);
            e.spawnSparkles(m.x, m.y + 0.3, m.z, 0xFF66FF66, 6);
            p.swing(); return 1;
        }
        if (m.type == Entities.MOB_DOLPHIN && (id == Item.COD || id == Item.SALMON)) {
            consumeItem(w, p, srcArr, srcIdx, 1);
            p.dolphinsGraceTicks = Math.max(p.dolphinsGraceTicks, 120);
            e.spawnSparkles(m.x, m.y + 0.4, m.z, 0xFF55DDFF, 8);
            p.swing(); return 1;
        }
        if (m.type == Entities.MOB_FOX && (id == Item.SWEET_BERRIES || id == Item.GLOW_BERRIES)) {
            consumeItem(w, p, srcArr, srcIdx, 1);
            m.tamed = true; w.progress.tame(m);
            e.spawnSparkles(m.x, m.y + 0.5, m.z, 0xFFFF4466, 8);
            p.swing(); return 1;
        }
        if (m.type == Entities.MOB_SNIFFER && id == Item.TORCHFLOWER_SEEDS) {
            if (m.ageTicks<1200) w.grantAdvancement("feed_snifflet");
            consumeItem(w, p, srcArr, srcIdx, 1);
            e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.SNIFFER_EGG, 1));
            e.spawnSparkles(m.x, m.y + 1.0, m.z, 0xFFFF4466, 10);
            p.swing(); return 1;
        }
        if (isBreedFood(m.type, id) && m.breedCooldown == 0) {
            consumeItem(w, p, srcArr, srcIdx, 1);
            m.loveTicks = 600;
            e.spawnSparkles(m.x, m.y + 0.7, m.z, 0xFFFF4466, 8);
            for (Entities.Mob other : e.mobs) {
                if (other != m && other.type == m.type && other.loveTicks > 0 && Math.hypot(other.x - m.x, other.z - m.z) < 6.0) {
                    m.loveTicks = 0; other.loveTicks = 0; m.breedCooldown = 6000; other.breedCooldown = 6000;
                    w.progress.breed(m.type);
                    if (m.type == Entities.MOB_TURTLE) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.TURTLE_EGG, 1 + e.rand.nextInt(3)));
                    else if (m.type == Entities.MOB_FROG) e.spawnMob(Entities.MOB_TADPOLE, w, m.x, m.y + 0.2, m.z);
                    else {
                        Entities.Mob baby = e.spawnMob(m.type, w, (m.x + other.x) * 0.5, m.y, (m.z + other.z) * 0.5);
                        if (baby != null) baby.health = baby.maxHealth;
                    }
                    p.addXp(2f);
                    break;
                }
            }
            p.swing(); return 1;
        }
        return 0;
    }

    private static boolean isBreedFood(int mobType, int id) {
        if (mobType == Entities.MOB_PIG) return id == Item.CARROT || id == Item.POTATO || id == Item.BEETROOT;
        if (mobType == Entities.MOB_COW || mobType == Entities.MOB_MOOSHROOM || mobType == Entities.MOB_SHEEP || mobType == Entities.MOB_GOAT) return id == Item.WHEAT;
        if (mobType == Entities.MOB_CHICKEN) return id == Item.WHEAT_SEEDS || id == Item.TORCHFLOWER_SEEDS;
        if (mobType == Entities.MOB_RABBIT) return id == Item.CARROT || id == Item.GOLDEN_CARROT || id == Block.DANDELION;
        if (mobType == Entities.MOB_BEE) return id == Block.POPPY || id == Block.DANDELION;
        if (mobType == Entities.MOB_TURTLE) return id == Item.SEAGRASS;
        if (mobType == Entities.MOB_FROG) return id == Item.SLIME_BALL;
        if (mobType == Entities.MOB_STRIDER) return id == Item.WARPED_FUNGUS;
        if (mobType == Entities.MOB_CAMEL) return id == Block.CACTUS;
        return false;
    }

    public static void controlMount(World w, Entities e, Player p, Entities.Mob m, float fwd, float strafe, boolean jump) {
        if (m == null) return;
        m.yaw = m.targetYaw = (float) Math.PI - p.yaw;
        boolean ctrl = true;
        if (m.type == Entities.MOB_PIG) ctrl = !Item.empty(p.held()) && p.held().id == Item.CARROT_ON_A_STICK;
        if (m.type == Entities.MOB_STRIDER) ctrl = !Item.empty(p.held()) && p.held().id == Item.WARPED_FUNGUS_ON_A_STICK;
        if (ctrl && m.type==Entities.MOB_STRIDER && (fwd!=0 || strafe!=0)) w.grantAdvancement("ride_strider");
        if (!ctrl) {
            m.moving = false; m.vx *= 0.7; m.vz *= 0.7;
            return;
        }
        double spd = m.type == Entities.MOB_HORSE ? 0.24 : (m.type == Entities.MOB_CAMEL ? 0.20 : (m.type == Entities.MOB_STRIDER ? 0.16 : 0.14));
        if (m.type == Entities.MOB_CAMEL && m.dashTimer > 0) spd = 0.42;
        double sinY = Math.sin(p.yaw), cosY = Math.cos(p.yaw);
        double wx = -sinY * fwd + cosY * strafe;
        double wz = -cosY * fwd - sinY * strafe;
        m.vx += (wx * spd - m.vx) * 0.45;
        m.vz += (wz * spd - m.vz) * 0.45;
        m.moving = Math.hypot(wx, wz) > 0.05;
        if (jump && m.onGround) {
            if (m.type == Entities.MOB_CAMEL && p.dashCooldownTicks == 0) {
                m.dashTimer = 12;
                p.dashCooldownTicks = 55;
                m.vy = 0.38;
                m.vx = -sinY * 0.55; m.vz = -cosY * 0.55;
                Audio.playGroup3D("mob/camel/dash", 0.85f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 1.2, m.z, 20f);
            } else if (m.type != Entities.MOB_PIG && m.type != Entities.MOB_STRIDER) {
                m.vy = (m.type == Entities.MOB_HORSE) ? 0.62 : 0.48;
                m.onGround = false;
            }
        }
    }

    public static void onMobDamaged(Entities e, World w, Entities.Mob m, Player attacker) {
        if (attacker == null) return;
        // Tamed wolves attack non-creeper, non-tamed targets their owner strikes
        if (!m.tamed && m.type != Entities.MOB_CREEPER) {
            for (int i = 0; i < e.mobs.size(); i++) {
                Entities.Mob o = e.mobs.get(i);
                if (o.alive() && o.type == Entities.MOB_WOLF && o.tamed && !o.sitting
                        && Math.hypot(o.x - attacker.x, o.z - attacker.z) < 20.0) {
                    o.mobTarget = m;
                }
            }
        }
        // Pack / neutral retaliation
        if (m.type == Entities.MOB_WOLF && !m.tamed) {
            for (Entities.Mob o : e.mobs) if (o.type == Entities.MOB_WOLF && !o.tamed && Math.hypot(o.x - m.x, o.z - m.z) < 24.0) o.aggroTimer = 600;
        } else if (m.type == Entities.MOB_BEE) {
            for (Entities.Mob o : e.mobs) if (o.type == Entities.MOB_BEE && Math.hypot(o.x - m.x, o.z - m.z) < 24.0) o.aggroTimer = 500;
        } else if (m.type == Entities.MOB_ZOMBIFIED_PIGLIN) {
            for (Entities.Mob o : e.mobs) if (o.type == Entities.MOB_ZOMBIFIED_PIGLIN && Math.hypot(o.x - m.x, o.z - m.z) < 32.0) o.aggroTimer = 800;
        } else if (m.type == Entities.MOB_PIGLIN) {
            for (Entities.Mob o : e.mobs) if (o.type == Entities.MOB_PIGLIN && Math.hypot(o.x - m.x, o.z - m.z) < 32.0) o.aggroTimer = 600;
        } else if (m.type == Entities.MOB_DOLPHIN) {
            for (Entities.Mob o : e.mobs) if (o.type == Entities.MOB_DOLPHIN && Math.hypot(o.x - m.x, o.z - m.z) < 24.0) o.aggroTimer = 400;
        } else if (m.type == Entities.MOB_POLAR_BEAR || m.type == Entities.MOB_LLAMA || m.type == Entities.MOB_TRADER_LLAMA
                || m.type == Entities.MOB_GOAT || m.type == Entities.MOB_SPIDER
                || m.type == Entities.MOB_CAVE_SPIDER) {
            m.aggroTimer = 600;
        } else if (m.type == Entities.MOB_ENDERMAN) {
            if (m.aggroTimer <= 0) Audio.endermanStare(m.x, m.y + 2.4, m.z);
            m.aggroTimer = 600;
        } else if (m.type == Entities.MOB_IRON_GOLEM && m.variant == 0) {
            m.aggroTimer = 600;
        } else if (m.type == Entities.MOB_VILLAGER) {
            for (Entities.Mob o : e.mobs) {
                if (o.type == Entities.MOB_IRON_GOLEM && o.variant == 0 && Math.hypot(o.x - m.x, o.z - m.z) < 28.0) o.aggroTimer = 600;
            }
        } else if (m.type == Entities.MOB_SILVERFISH && m.health > 0) {
            for (Entities.Mob o : e.mobs) {
                if (o.type == Entities.MOB_SILVERFISH && Math.abs(o.x - m.x) <= 10.5 && Math.abs(o.y - m.y) <= 5.5 && Math.abs(o.z - m.z) <= 10.5) {
                    o.aggroTimer = 400;
                }
            }
        }
    }

    public static boolean tickMob(Entities e, World w, Player p, Entities.Mob m, boolean isNight, int curDay, float sun,
                                  List<Entities.Mob> toAdd, List<Entities.Mob> toExplode) {
        Random r = e.rand;
        double dxp = p.x - m.x, dyp = p.y - m.y, dzp = p.z - m.z;
        double dist2 = dxp * dxp + dyp * dyp + dzp * dzp;
        double dist = Math.sqrt(dist2);
        boolean survival = (w.gameMode == 0 || w.gameMode == 2);
        boolean diffPeaceful = (Settings.difficulty == 0);
        float diffMul = Settings.difficulty == 1 ? 0.6f : (Settings.difficulty == 3 ? 1.5f : 1.0f);

        // Nether -> Overworld zombification (Piglin, Piglin Brute, Hoglin: 15s = 300 ticks)
        if ((m.type == Entities.MOB_PIGLIN || m.type == Entities.MOB_PIGLIN_BRUTE || m.type == Entities.MOB_HOGLIN) && w.dimension == 0) {
            if (++m.zombifyTicks >= 300) {
                int target = (m.type == Entities.MOB_HOGLIN) ? Entities.MOB_ZOGLIN : Entities.MOB_ZOMBIFIED_PIGLIN;
                Entities.Mob conv = new Entities.Mob(target, m.x, m.y, m.z);
                conv.yaw = m.yaw;
                Audio.playGroup3D(m.type == Entities.MOB_HOGLIN ? "mob/hoglin/converted" : "mob/piglin/converted", 0.85f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 1.0, m.z, 24f);
                toAdd.add(conv);
                return false;
            }
        } else if (m.type == Entities.MOB_HUSK && m.inWater) {
            if (++m.zombifyTicks >= 600) { toAdd.add(new Entities.Mob(Entities.MOB_ZOMBIE, m.x, m.y, m.z)); return false; }
        } else if (m.type == Entities.MOB_ZOMBIE && m.inWater) {
            if (++m.zombifyTicks >= 600) { toAdd.add(new Entities.Mob(Entities.MOB_DROWNED, m.x, m.y, m.z)); return false; }
        } else {
            m.zombifyTicks = 0;
        }

        // Timed life decay (Vex / Endermite / Wandering Trader / Tadpole)
        if (m.type == Entities.MOB_VEX) {
            if (--m.lifeTicks <= 0 && (m.lifeTicks % 20 == 0)) {
                m.health -= 2f;
                if (m.health <= 0) return false;
            }
        } else if (m.type == Entities.MOB_ENDERMITE) {
            if (--m.lifeTicks <= 0) return false;
        } else if (m.type == Entities.MOB_TADPOLE) {
            if (--m.specialTimer <= 0) {
                Entities.Mob frog = new Entities.Mob(Entities.MOB_FROG, m.x, m.y, m.z);
                initSpawnVariant(e, w, frog);
                toAdd.add(frog);
                return false;
            }
        } else if (m.type == Entities.MOB_WANDERING_TRADER) {
            if (--m.lifeTicks <= 0) return false;
            m.stateFlag = isNight; // Invisibility potion at night!
        }

        // Bosses first
        if (m.type == Entities.MOB_ENDER_DRAGON) {
            tickDragon(e, w, p, m, survival, dist);
            return true;
        }
        if (m.type == Entities.MOB_WITHER) {
            tickWither(e, w, p, m, survival, dist, dist2);
            return true;
        }
        if (m.type == Entities.MOB_WARDEN) {
            return tickWarden(e, w, p, m, survival);
        }

        // Specialized Overworld / Nether / End / Passive mobs
        switch (m.type) {
            case Entities.MOB_ZOMBIE:
            case Entities.MOB_ZOMBIE_VILLAGER:
            case Entities.MOB_HUSK:
            case Entities.MOB_DROWNED: {
                if (m.type == Entities.MOB_DROWNED && m.inWater && !diffPeaceful && survival && dist < 24.0) {
                    m.vy += (p.y + 0.8 - m.y > 0 ? 0.03 : -0.025);
                }
                Entities.Mob targetVil = null;
                double vilDist = 18.0;
                if (!diffPeaceful) {
                    for (Entities.Mob o : e.mobs) {
                        if (o.type == Entities.MOB_VILLAGER && o.alive()) {
                            double d = Math.hypot(o.x - m.x, o.z - m.z);
                            if (d < vilDist && Math.abs(o.y - m.y) < 6.0) { vilDist = d; targetVil = o; }
                        }
                    }
                }
                boolean chaseP = survival && !diffPeaceful && dist < mobDetectRange(p, m, 24.0);
                if (targetVil != null && (!chaseP || vilDist < dist)) {
                    double vx = targetVil.x - m.x, vz = targetVil.z - m.z;
                    m.targetYaw = (float) Math.atan2(-vx, vz);
                    m.moving = vilDist > 1.25;
                    if (Settings.difficulty == 3 && vilDist > 1.35) e.tryZombieBashDoor(w, m);
                    if (vilDist <= 1.75 && m.attackCooldown == 0) {
                        m.attackCooldown = 24;
                        targetVil.health -= 3.0f; targetVil.hurtTimer = 10;
                        if (targetVil.health <= 0) {
                            float infectChance = Settings.difficulty == 3 ? 1.0f : (Settings.difficulty == 2 ? 0.5f : 0f);
                            if (infectChance > 0f && r.nextFloat() < infectChance) {
                                Entities.Mob zv = new Entities.Mob(Entities.MOB_ZOMBIE_VILLAGER, targetVil.x, targetVil.y, targetVil.z);
                                zv.copyVillagerDataFrom(targetVil);
                                toAdd.add(zv);
                                Audio.zombieInfect(targetVil.x, targetVil.y + 1.4, targetVil.z);
                            }
                        }
                    }
                } else if (chaseP) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp);
                    if (m.type == Entities.MOB_DROWNED && m.variant == 1 && dist > 3.5 && dist < 18.0) {
                        m.moving = dist > 9.0;
                        if (m.attackCooldown == 0) {
                            e.shootProjectile(MobRegistry.PROJ_TRIDENT, m.x, m.y + 1.5, m.z, dxp, dyp + 0.4 + dist * 0.04, dzp, 1.35, 6f * diffMul, false, m);
                            m.attackCooldown = 45;
                        }
                    } else {
                        m.moving = dist > 1.3;
                        if (Settings.difficulty == 3 && dist > 1.5) e.tryZombieBashDoor(w, m);
                        if (dist < 1.8 && m.attackCooldown == 0) {
                            double k = 0.25 / Math.max(0.1, dist);
                            p.damage(w, e, m, 3f * diffMul, dxp * k, 0.22, dzp * k);
                            if (m.type == Entities.MOB_HUSK) p.applyHunger(140 * Math.max(1, Settings.difficulty), 1);
                            m.attackCooldown = 20;
                        }
                    }
                } else {
                    wander(r, m);
                }
                return true;
            }
            case Entities.MOB_SKELETON:
            case Entities.MOB_STRAY:
            case Entities.MOB_BOGGED:
            case Entities.MOB_PILLAGER: {
                if (m.type != Entities.MOB_PILLAGER) {
                    for (Entities.Mob o : e.mobs) {
                        if (o.alive() && o.type == Entities.MOB_WOLF && Math.hypot(o.x - m.x, o.z - m.z) < 6.0) {
                            m.targetYaw = (float) Math.atan2(-(m.x - o.x), m.z - o.z);
                            m.moving = true;
                            return true;
                        }
                    }
                }
                Entities.Mob raidTgt = (m.type == Entities.MOB_PILLAGER) ? nearestRaidTarget(e, m, 24.0) : null;
                double detectR = mobDetectRange(p, m, 24.0);
                boolean playerOk = survival && !diffPeaceful && dist < detectR;
                double raidDist = (raidTgt != null) ? Math.hypot(raidTgt.x - m.x, raidTgt.z - m.z) : Double.MAX_VALUE;
                boolean hitRaidTgt = raidTgt != null && !diffPeaceful && (!playerOk || raidDist < dist);
                if (hitRaidTgt) {
                    double rdx = raidTgt.x - m.x, rdy = raidTgt.y - m.y, rdz = raidTgt.z - m.z;
                    m.targetYaw = (float) Math.atan2(-rdx, rdz);
                    m.moving = raidDist > 10.5;
                    if (raidDist <= 18.0 && m.attackCooldown == 0) {
                        double dyAim = (raidTgt.y + raidTgt.height * 0.72) - (m.y + 1.48) + raidDist * 0.125 + raidDist * raidDist * 0.0085;
                        e.shootArrowEffect(m.x, m.y + 1.48, m.z, rdx, dyAim, rdz, 1.45, 4.5f * diffMul, false, MobRegistry.PROJ_ARROW);
                        m.attackCooldown = (Settings.difficulty == 3 ? 28 : 40);
                    }
                } else if (playerOk) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp);
                    m.moving = dist > 10.5;
                    if (dist <= 18.0 && m.attackCooldown == 0) {
                        double dyAim = (p.y + 1.12) - (m.y + 1.48) + dist * 0.125 + dist * dist * 0.0085;
                        int eff = m.type == Entities.MOB_STRAY ? MobRegistry.PROJ_SLOWNESS_ARROW
                                : (m.type == Entities.MOB_BOGGED ? MobRegistry.PROJ_POISON_ARROW : MobRegistry.PROJ_ARROW);
                        e.shootArrowEffect(m.x, m.y + 1.48, m.z, dxp, dyAim, dzp, m.type == Entities.MOB_PILLAGER ? 1.45 : 1.15,
                                (m.type == Entities.MOB_PILLAGER ? 4.5f : 3.5f) * diffMul, false, eff);
                        m.attackCooldown = (m.type == Entities.MOB_BOGGED) ? 70 : (Settings.difficulty == 3 ? 28 : 40);
                    }
                } else {
                    wander(r, m);
                }
                return true;
            }
            case Entities.MOB_CREEPER: {
                if (m.stateFlag) {
                    m.moving = false;
                    if (m.fuseTimer == 0) Audio.fuse(m.x, m.y + 0.8, m.z);
                    if (++m.fuseTimer >= 30) { toExplode.add(m); return false; }
                    return true;
                }
                // Flee cats / ocelots within 6 blocks!
                for (Entities.Mob o : e.mobs) {
                    if ((o.type == Entities.MOB_CAT || o.type == Entities.MOB_OCELOT) && Math.hypot(o.x - m.x, o.z - m.z) < 6.0) {
                        m.targetYaw = (float) Math.atan2(-(m.x - o.x), m.z - o.z);
                        m.moving = true; m.fuseTimer = 0;
                        return true;
                    }
                }
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 20.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp);
                    if (dist < 3.1) {
                        m.moving = false;
                        if (m.fuseTimer == 0) Audio.fuse(m.x, m.y + 0.8, m.z);
                        if (++m.fuseTimer >= 30) { toExplode.add(m); return false; }
                    } else {
                        m.moving = true;
                        if (m.fuseTimer > 0) m.fuseTimer--;
                    }
                } else {
                    if (m.fuseTimer > 0) m.fuseTimer--;
                    wander(r, m);
                }
                return true;
            }
            case Entities.MOB_SPIDER:
            case Entities.MOB_CAVE_SPIDER: {
                for (Entities.Mob o : e.mobs) {
                    if (o.type == Entities.MOB_ARMADILLO && Math.hypot(o.x - m.x, o.z - m.z) < 6.0) {
                        m.targetYaw = (float) Math.atan2(-(m.x - o.x), m.z - o.z); m.moving = true; return true;
                    }
                }
                boolean aggroDay = (sun <= 0.72f || m.aggroTimer > 0);
                if (survival && !diffPeaceful && aggroDay && dist < mobDetectRange(p, m, 16.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = dist > 1.1;
                    if (dist < 1.8 && m.attackCooldown == 0) {
                        double k = 0.22 / Math.max(0.1, dist);
                        p.damage(w, e, m, 2f * diffMul, dxp * k, 0.2, dzp * k);
                        if (m.type == Entities.MOB_CAVE_SPIDER && Settings.difficulty >= 2) {
                            p.applyPoison(Settings.difficulty == 3 ? 300 : 140, 1);
                        }
                        m.attackCooldown = 20;
                    }
                } else {
                    wander(r, m);
                }
                return true;
            }
            case Entities.MOB_PHANTOM: {
                for (Entities.Mob o : e.mobs) {
                    if (o.type == Entities.MOB_CAT && Math.hypot(o.x - m.x, o.z - m.z) < 16.0) {
                        m.vy = 0.14; m.targetYaw = (float) Math.atan2(-(m.x - o.x), m.z - o.z); m.moving = true; return true;
                    }
                }
                if (survival && !diffPeaceful && dist < 48.0) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp);
                    m.moving = true;
                    if (++m.specialTimer > 90 && dist < 20.0) {
                        m.vy = (p.y + 0.8 - m.y) * 0.12;
                        if (dist < 2.2 && m.attackCooldown == 0) {
                            p.damage(w, e, m, 3f * diffMul, dxp * 0.15, 0.18, dzp * 0.15);
                            m.attackCooldown = 25; m.specialTimer = 0; m.vy = 0.18;
                        }
                    } else {
                        double hoverY = p.y + 12.0;
                        m.vy = Math.max(-0.1, Math.min(0.12, (hoverY - m.y) * 0.06));
                    }
                } else {
                    wanderFly(r, m, p.y + 12.0);
                }
                return true;
            }
            case Entities.MOB_WITCH: {
                if (m.health < 16f && m.specialTimer <= 0) {
                    m.stateFlag = true; m.specialTimer = 32;
                    Audio.playGroup3D("entity/witch/drink", 0.7f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.4, m.z, 16f);
                }
                if (m.stateFlag) {
                    m.moving = false;
                    if (--m.specialTimer <= 0) { m.stateFlag = false; m.health = Math.min(m.maxHealth, m.health + 4f); }
                    return true;
                }
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 16.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp);
                    m.moving = dist > 9.0;
                    if (dist <= 13.0 && m.attackCooldown == 0) {
                        int pk = p.slownessTicks == 0 && dist > 6.0 ? 3 : (p.poisonTicks == 0 ? 2 : (p.health > 8 ? 1 : 4));
                        e.throwPotion(Item.SPLASH_POTION_WEAKNESS, pk, m.x, m.y + 1.5, m.z, dxp, dyp + dist * 0.12, dzp);
                        Audio.playGroup3D("entity/witch/throw", 0.8f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 1.4, m.z, 18f);
                        m.attackCooldown = 50;
                    }
                } else {
                    wander(r, m);
                }
                return true;
            }
            case Entities.MOB_SLIME:
            case Entities.MOB_MAGMA_CUBE: {
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 16.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = true;
                } else wander(r, m);
                if (m.onGround && ++m.specialTimer >= (m.type == Entities.MOB_MAGMA_CUBE ? 16 : 22)) {
                    m.specialTimer = 0;
                    m.vy = (m.type == Entities.MOB_MAGMA_CUBE ? 0.42 : 0.34);
                    m.onGround = false;
                }
                if (survival && !diffPeaceful && dist < (m.hw + 0.6) && m.attackCooldown == 0 && (m.size > 1 || m.type == Entities.MOB_MAGMA_CUBE)) {
                    float d = (m.type == Entities.MOB_MAGMA_CUBE ? (m.size + 1) : m.size) * diffMul;
                    p.damage(w, e, m, Math.max(1f, d), dxp * 0.2, 0.18, dzp * 0.2);
                    m.attackCooldown = 20;
                }
                return true;
            }
            case Entities.MOB_SILVERFISH:
            case Entities.MOB_ENDERMITE:
                return chaseMelee(e, w, p, m, survival && !diffPeaceful, m.type == Entities.MOB_ENDERMITE ? 2f : 1f, diffMul, mobDetectRange(p, m, m.type == Entities.MOB_ENDERMITE ? 64.0 : 16.0));
            case Entities.MOB_GUARDIAN:
            case Entities.MOB_ELDER_GUARDIAN: {
                if (m.inWater) m.vy = Math.max(-0.08, Math.min(0.08, (p.y + 0.8 - m.y) * 0.05));
                if (m.type == Entities.MOB_ELDER_GUARDIAN && survival && !diffPeaceful && dist < 50.0 && ++m.specialTimer >= 1200) {
                    m.specialTimer = 0;
                    p.applyMiningFatigue(6000, 3);
                    Audio.playFile3D("mob/guardian/curse.ogg", 0.95f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.0, m.z, 52f);
                    e.spawnSparkles(p.x, p.y + 1.0, p.z, 0xFF8899AA, 20);
                }
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 16.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp);
                    m.moving = dist > 7.0;
                    m.stateFlag = true; // spikes out!
                    m.beamActive = ++m.laserTimer > 5;
                    if (m.laserTimer >= 60) {
                        m.laserTimer = 0; m.beamActive = false;
                        float bd = (m.type == Entities.MOB_ELDER_GUARDIAN ? 8f : 6f) * diffMul;
                        p.damage(w, e, m, bd, 0, 0.15, 0);
                    }
                } else {
                    m.laserTimer = 0; m.beamActive = false; m.stateFlag = false;
                    wander(r, m);
                }
                return true;
            }
            case Entities.MOB_BREEZE: {
                m.vy = m.onGround ? 0 : Math.max(-0.4, m.vy - 0.045);
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 24.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = dist > 6.0;
                    if (m.onGround && ++m.specialTimer >= 35) {
                        m.specialTimer = 0; m.vy = 0.52;
                        m.vx = -Math.sin(m.yaw) * 0.35; m.vz = Math.cos(m.yaw) * 0.35;
                        Audio.playGroup3D("mob/breeze/jump", 0.8f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 1.0, m.z, 20f);
                    }
                    if (dist <= 18.0 && m.attackCooldown == 0) {
                        e.shootProjectile(MobRegistry.PROJ_WIND_CHARGE, m.x, m.y + 1.2, m.z, dxp, dyp + 0.2, dzp, 1.15, 1.0f, false, m);
                        Audio.playFile3D("mob/breeze/shoot.ogg", 0.85f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.2, m.z, 22f);
                        m.attackCooldown = 45;
                    }
                } else wander(r, m);
                return true;
            }
            case Entities.MOB_VINDICATOR: {
                if ("Johnny".equalsIgnoreCase(m.customName)) {
                    Entities.Mob victim = nearestOtherMob(e, m, 16.0);
                    if (victim != null) {
                        double vx = victim.x - m.x, vz = victim.z - m.z, vd = Math.hypot(vx, vz);
                        m.targetYaw = (float) Math.atan2(-vx, vz); m.moving = vd > 1.2; m.aggroTimer = 20;
                        if (vd < 1.8 && m.attackCooldown == 0) {
                            e.hurtMob(victim, 13f, vx * 0.25, 0.2, vz * 0.25, null);
                            m.attackCooldown = 20;
                        }
                        return true;
                    }
                }
                Entities.Mob rt = nearestRaidTarget(e, m, 20.0);
                double detectR = mobDetectRange(p, m, 16.0);
                boolean playerOk = survival && !diffPeaceful && dist < detectR;
                double rtDist = (rt != null) ? Math.hypot(rt.x - m.x, rt.z - m.z) : Double.MAX_VALUE;
                if (rt != null && !diffPeaceful && (!playerOk || rtDist < dist)) {
                    double vx = rt.x - m.x, vz = rt.z - m.z;
                    m.targetYaw = (float) Math.atan2(-vx, vz); m.moving = rtDist > 1.2; m.aggroTimer = 20;
                    if (rtDist < 1.9 && m.attackCooldown == 0) {
                        double k = 0.25 / Math.max(0.1, rtDist);
                        e.hurtMob(rt, 13f * diffMul, vx * k, 0.22, vz * k, null);
                        m.attackCooldown = 20;
                    }
                    e.tryVillagerOpenDoor(w, m);
                    return true;
                }
                boolean chased = chaseMelee(e, w, p, m, playerOk, 13f, diffMul, detectR);
                if (m.moving) e.tryVillagerOpenDoor(w, m);
                return chased;
            }
            case Entities.MOB_EVOKER: {
                Entities.Mob rt = nearestRaidTarget(e, m, 16.0);
                double detectR = mobDetectRange(p, m, 16.0);
                boolean playerOk = survival && !diffPeaceful && dist < detectR;
                double rtDist = (rt != null) ? Math.hypot(rt.x - m.x, rt.z - m.z) : Double.MAX_VALUE;
                boolean hitRt = rt != null && !diffPeaceful && (!playerOk || rtDist < dist);
                if (hitRt || playerOk) {
                    double tx = hitRt ? rt.x : p.x, ty = hitRt ? rt.y : p.y, tz = hitRt ? rt.z : p.z;
                    double tdx = tx - m.x, tdz = tz - m.z, td = hitRt ? rtDist : dist;
                    m.targetYaw = (float) Math.atan2(-tdx, tdz);
                    m.moving = td < 7.0;
                    if (td < 7.0) m.targetYaw += (float) Math.PI;
                    if (m.attackCooldown == 0) {
                        m.attackCooldown = 70;
                        if (td < 10.0) {
                            Audio.playFile3D("mob/evocation_illager/fangs.ogg", 0.85f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.5, m.z, 24f);
                            for (int i = 1; i <= 6; i++) {
                                double fx = m.x + (tdx / Math.max(0.5, td)) * i * 1.4;
                                double fz = m.z + (tdz / Math.max(0.5, td)) * i * 1.4;
                                e.spawnSparkles(fx, ty + 0.3, fz, 0xFF887766, 8);
                                if (hitRt && Math.hypot(rt.x - fx, rt.z - fz) < 1.3 && Math.abs(rt.y - m.y) < 3.0) {
                                    e.hurtMob(rt, 6.0f, 0, 0.25, 0, null);
                                } else if (!hitRt && Math.hypot(p.x - fx, p.z - fz) < 1.3 && Math.abs(p.y - m.y) < 3.0) {
                                    p.damage(w, e, m, 6.0f, 0, 0.25, 0);
                                }
                            }
                        } else {
                            Audio.playFile3D("mob/evocation_illager/prepare_summon.ogg", 0.85f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.5, m.z, 24f);
                            for (int v = 0; v < 3; v++) {
                                toAdd.add(new Entities.Mob(Entities.MOB_VEX, m.x + (r.nextDouble() - 0.5) * 2.0, m.y + 1.5, m.z + (r.nextDouble() - 0.5) * 2.0));
                            }
                        }
                    }
                } else {
                    for (Entities.Mob o : e.mobs) {
                        if (o.type == Entities.MOB_SHEEP && o.woolColor == 11) {
                            o.woolColor = 14;
                            Audio.playFile3D("mob/evocation_illager/prepare_wololo.ogg", 0.8f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.5, m.z, 24f);
                            break;
                        }
                    }
                    wander(r, m);
                }
                return true;
            }
            case Entities.MOB_VEX: {
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 16.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = true; m.stateFlag = true;
                    double d = Math.max(0.1, dist);
                    m.vx = (dxp / d) * 0.16; m.vy = (p.y + 0.8 - m.y) / d * 0.16; m.vz = (dzp / d) * 0.16;
                    if (dist < 1.4 && m.attackCooldown == 0) {
                        p.damage(w, e, m, 9f * diffMul, dxp * 0.2, 0.15, dzp * 0.2);
                        m.attackCooldown = 25;
                    }
                } else { m.stateFlag = false; wanderFly(r, m, m.y + 1.0); }
                return true;
            }
            case Entities.MOB_RAVAGER: {
                if (m.specialTimer > 0) {
                    m.moving = false; m.vx *= 0.5; m.vz *= 0.5;
                    if (--m.specialTimer == 0) {
                        Audio.playGroup3D("mob/ravager/roar", 0.95f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.6, m.z, 32f);
                        e.spawnSparkles(m.x, m.y + 1.2, m.z, 0xFFCCCCCC, 18);
                        if (dist < 6.0 && survival) {
                            double k = 1.4 / Math.max(0.3, dist);
                            p.damage(w, e, m, 6.0f, dxp * k, 0.55, dzp * k);
                        }
                    }
                    return true;
                }
                Entities.Mob rt = nearestRaidTarget(e, m, 24.0);
                double detectR = mobDetectRange(p, m, 24.0);
                boolean playerOk = survival && !diffPeaceful && dist < detectR;
                double rtDist = (rt != null) ? Math.hypot(rt.x - m.x, rt.z - m.z) : Double.MAX_VALUE;
                boolean hitRt = rt != null && !diffPeaceful && (!playerOk || rtDist < dist);
                if (hitRt) {
                    double rdx = rt.x - m.x, rdz = rt.z - m.z;
                    m.targetYaw = (float) Math.atan2(-rdx, rdz); m.moving = rtDist > 1.8;
                    if (rtDist < 2.4 && m.attackCooldown == 0) {
                        e.hurtMob(rt, 12f * diffMul, rdx * 0.4, 0.35, rdz * 0.4, null);
                        m.attackCooldown = 28;
                    }
                } else if (playerOk) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = dist > 1.8;
                    if (dist < 2.4 && m.attackCooldown == 0) {
                        if (p.isBlocking() && r.nextBoolean()) {
                            m.specialTimer = 40;
                            Audio.playGroup3D("mob/ravager/stun", 0.85f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.5, m.z, 24f);
                        } else {
                            p.damage(w, e, m, 12f * diffMul, dxp * 0.4, 0.35, dzp * 0.4);
                        }
                        m.attackCooldown = 28;
                    }
                } else wander(r, m);
                return true;
            }
            case Entities.MOB_WOLF: {
                if (m.tamed && m.sitting) { m.moving = false; return true; }
                Entities.Mob prey = (m.tamed && m.mobTarget != null && m.mobTarget.alive() && m.mobTarget.type != Entities.MOB_CREEPER) ? m.mobTarget : null;
                double preyD = (prey != null) ? Math.hypot(prey.x - m.x, prey.z - m.z) : 16.0;
                if (prey == null) {
                    for (Entities.Mob o : e.mobs) {
                        boolean isTarget = o.alive() && (o.type == Entities.MOB_SKELETON || o.type == Entities.MOB_STRAY || o.type == Entities.MOB_BOGGED
                                || (!m.tamed && (o.type == Entities.MOB_SHEEP || o.type == Entities.MOB_RABBIT || o.type == Entities.MOB_FOX)));
                        if (isTarget) {
                            double d = Math.hypot(o.x - m.x, o.z - m.z);
                            if (d < preyD) { preyD = d; prey = o; }
                        }
                    }
                } else if (preyD > 24.0) {
                    m.mobTarget = null; prey = null;
                }
                if (m.aggroTimer > 0 && !m.tamed && survival && !diffPeaceful && dist < 24.0) {
                    chaseMelee(e, w, p, m, true, 4f, diffMul, 24.0);
                } else if (prey != null) {
                    double vx = prey.x - m.x, vz = prey.z - m.z;
                    m.targetYaw = (float) Math.atan2(-vx, vz); m.moving = preyD > 1.1;
                    if (preyD < 1.6 && m.attackCooldown == 0) {
                        e.hurtMob(prey, m.tamed ? 6f : 4f, vx * 0.2, 0.15, vz * 0.2, null);
                        m.attackCooldown = 20;
                    }
                } else if (m.tamed && dist > 3.2) {
                    if (dist > 14.0 && p.onGround && !e.collidesMob(w, p.x + 1.2, p.y, p.z, m.hw, m.height)) {
                        m.x = m.prevX = p.x + 1.2; m.y = m.prevY = p.y; m.z = m.prevZ = p.z;
                    }
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = true;
                } else wander(r, m);
                return true;
            }
            case Entities.MOB_BEE: {
                if (m.specialTimer > 0 && --m.specialTimer == 1) { m.health = 0; return false; } // dies after sting
                if (m.aggroTimer > 0 && survival && !diffPeaceful && dist < 24.0 && m.specialTimer == 0) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = true;
                    m.vy = (p.y + 1.0 - m.y) * 0.08;
                    if (dist < 1.3 && m.attackCooldown == 0) {
                        p.damage(w, e, m, 2f * diffMul, dxp * 0.15, 0.15, dzp * 0.15);
                        if (Settings.difficulty >= 2) p.applyPoison(Settings.difficulty == 3 ? 360 : 200, 1);
                        m.specialTimer = 1000; m.aggroTimer = 0;
                        Audio.playFile3D("mob/bee/sting.ogg", 0.8f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 0.5, m.z, 16f);
                    }
                } else {
                    if(m.stateFlag && m.ageTicks%80==0) {
                        int[] hive=e.findNearestBlock(w,(int)Math.floor(m.x),(int)Math.floor(m.y),(int)Math.floor(m.z),5,Block.BEE_NEST,false);
                        if(hive==null) hive=e.findNearestBlock(w,(int)Math.floor(m.x),(int)Math.floor(m.y),(int)Math.floor(m.z),5,Block.BEEHIVE,false);
                        if(hive!=null) {
                            w.setBlock(hive[0],hive[1],hive[2],w.getBlock(hive[0],hive[1],hive[2]),w.getMeta(hive[0],hive[1],hive[2])|8,false);
                            m.stateFlag=false;
                        }
                    }
                    if (!m.stateFlag && r.nextInt(120) == 0) {
                        if (e.findNearestBlock(w, (int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), 6, Block.POPPY, false) != null
                                || e.findNearestBlock(w, (int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), 6, Block.DANDELION, false) != null) {
                            m.stateFlag = true;
                        }
                    }
                    wanderFly(r, m, m.homeY + 1.5);
                }
                return true;
            }
            case Entities.MOB_IRON_GOLEM: {
                Entities.Mob target = null;
                double bestD = 18.0;
                for (Entities.Mob o : e.mobs) {
                    if (o.alive() && o.hostile && o.type != Entities.MOB_CREEPER && o.type != Entities.MOB_GHAST && !MobRegistry.get(o.type).boss) {
                        double d = Math.hypot(o.x - m.x, o.z - m.z);
                        if (d < bestD) { bestD = d; target = o; }
                    }
                }
                if (target != null) {
                    double vx = target.x - m.x, vz = target.z - m.z;
                    m.targetYaw = (float) Math.atan2(-vx, vz); m.moving = bestD > 1.7;
                    if (bestD < 2.6 && m.attackCooldown == 0) {
                        e.hurtMob(target, 7f + r.nextFloat() * 14f, vx * 0.25, 0.52, vz * 0.25, null);
                        Audio.playFile3D("mob/irongolem/throw.ogg", 0.85f, 0.9f, 1.1f, Audio.CAT_FRIENDLY, m.x, m.y + 1.6, m.z, 22f);
                        m.attackCooldown = 25;
                    }
                } else if (m.aggroTimer > 0 && survival && !diffPeaceful && dist < 24.0) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = dist > 1.7;
                    if (dist < 2.6 && m.attackCooldown == 0) {
                        p.damage(w, e, m, 15f * diffMul, dxp * 0.3, 0.52, dzp * 0.3);
                        m.attackCooldown = 25;
                    }
                } else wander(r, m);
                return true;
            }
            case Entities.MOB_POLAR_BEAR:
            case Entities.MOB_ZOMBIFIED_PIGLIN:
            case Entities.MOB_PIGLIN_BRUTE:
            case Entities.MOB_HOGLIN:
            case Entities.MOB_ZOGLIN:
            case Entities.MOB_WITHER_SKELETON: {
                if (m.type == Entities.MOB_ZOMBIFIED_PIGLIN && m.aggroTimer <= 0) { wander(r, m); return true; }
                if (m.type == Entities.MOB_POLAR_BEAR && m.aggroTimer <= 0) { wander(r, m); return true; }
                if (m.type == Entities.MOB_HOGLIN) {
                    if (m.ageTicks % 6 == 0) {
                        int bx = (int) Math.floor(m.x), by = (int) Math.floor(m.y), bz = (int) Math.floor(m.z);
                        int[] rep = e.findNearestBlock(w, bx, by, bz, 6, Block.WARPED_FUNGUS, false);
                        if (rep == null) rep = e.findNearestBlock(w, bx, by, bz, 6, Block.NETHER_PORTAL, false);
                        if (rep == null) rep = e.findNearestBlock(w, bx, by, bz, 6, Block.RESPAWN_ANCHOR, false);
                        if (rep != null) {
                            m.angerTargetX = rep[0] + 0.5;
                            m.angerTargetZ = rep[2] + 0.5;
                            m.specialTimer = 18;
                        }
                    }
                    if (m.specialTimer > 0) {
                        m.specialTimer--;
                        m.targetYaw = (float) Math.atan2(-(m.x - m.angerTargetX), m.z - m.angerTargetZ);
                        m.moving = true;
                        return true;
                    }
                }
                float dVal = m.type == Entities.MOB_PIGLIN_BRUTE ? 10f : (m.type == Entities.MOB_WITHER_SKELETON || m.type == Entities.MOB_ZOMBIFIED_PIGLIN ? 8f : 6f);
                boolean hit = false;
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 24.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = dist > 1.4;
                    if (dist < 2.0 && m.attackCooldown == 0) {
                        double k = 0.28 / Math.max(0.1, dist);
                        p.damage(w, e, m, dVal * diffMul, dxp * k, m.type == Entities.MOB_HOGLIN ? 0.45 : 0.22, dzp * k);
                        if (m.type == Entities.MOB_WITHER_SKELETON) p.witherTicks = Math.max(p.witherTicks, 200);
                        m.attackCooldown = 20; hit = true;
                    }
                } else if (m.type == Entities.MOB_ZOGLIN && !diffPeaceful) {
                    Entities.Mob victim = nearestOtherMob(e, m, 14.0);
                    if (victim != null && victim.type != Entities.MOB_CREEPER && victim.type != Entities.MOB_ZOGLIN) {
                        double vx = victim.x - m.x, vz = victim.z - m.z;
                        m.targetYaw = (float) Math.atan2(-vx, vz); m.moving = true;
                        if (Math.hypot(vx, vz) < 2.0 && m.attackCooldown == 0) { e.hurtMob(victim, 6f, vx * 0.25, 0.35, vz * 0.25, null); m.attackCooldown = 20; }
                    } else wander(r, m);
                } else wander(r, m);
                return !hit || true;
            }
            case Entities.MOB_PIGLIN: {
                if (m.barterTicks > 0) {
                    m.moving = false;
                    if (--m.barterTicks == 0) {
                        int[] barters = {Item.ENDER_PEARL, Item.BLAZE_POWDER, Block.OBSIDIAN, Item.QUARTZ, Item.STRING, Block.GRAVEL, Item.LEATHER, Block.SOUL_SAND, Item.POTION_FIRE_RES, Item.FIRE_CHARGE, Item.IRON_INGOT};
                        int out = barters[r.nextInt(barters.length)];
                        e.spawnDrop(m.x, m.y + 1.0, m.z, new Item.Stack(out, out == Item.QUARTZ || out == Item.STRING ? 3 : 1));
                    }
                    return true;
                }
                for (Entities.Mob o : e.mobs) {
                    if (o.alive() && (o.type == Entities.MOB_ZOMBIFIED_PIGLIN || o.type == Entities.MOB_ZOGLIN) && Math.hypot(o.x - m.x, o.z - m.z) < 8.0) {
                        m.targetYaw = (float) Math.atan2(-(m.x - o.x), m.z - o.z);
                        m.moving = true;
                        return true;
                    }
                }
                if (m.ageTicks % 6 == 0) {
                    int bx = (int) Math.floor(m.x), by = (int) Math.floor(m.y), bz = (int) Math.floor(m.z);
                    int[] soul = e.findNearestBlock(w, bx, by, bz, 6, Block.SOUL_CAMPFIRE, false);
                    if (soul == null) soul = e.findNearestBlock(w, bx, by, bz, 6, Block.SOUL_LANTERN, false);
                    if (soul == null) soul = e.findNearestBlock(w, bx, by, bz, 6, Block.SOUL_TORCH, false);
                    if (soul == null) soul = e.findNearestBlock(w, bx, by, bz, 6, Block.SOUL_FIRE, false);
                    if (soul != null) {
                        m.angerTargetX = soul[0] + 0.5;
                        m.angerTargetZ = soul[2] + 0.5;
                        m.specialTimer = 18;
                    }
                }
                if (m.specialTimer > 0) {
                    m.specialTimer--;
                    m.targetYaw = (float) Math.atan2(-(m.x - m.angerTargetX), m.z - m.angerTargetZ);
                    m.moving = true;
                    return true;
                }
                boolean aggro = m.aggroTimer > 0 || (survival && !diffPeaceful && dist < mobDetectRange(p, m, 16.0) && !p.hasGoldArmor());
                if (aggro && survival && !diffPeaceful && dist < 20.0) {
                    chaseMelee(e, w, p, m, true, 5f, diffMul, 20.0);
                } else wander(r, m);
                return true;
            }
            case Entities.MOB_GHAST: {
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 64.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp);
                    m.stateFlag = (m.attackCooldown < 12);
                    double hoverY = Math.max(m.homeY + 6.0, p.y + 8.0);
                    m.vy = Math.max(-0.08, Math.min(0.08, (hoverY - m.y) * 0.04));
                    m.moving = dist > 18.0;
                    if (m.attackCooldown == 0) {
                        e.shootProjectile(MobRegistry.PROJ_FIREBALL, m.x, m.y + 1.2, m.z, dxp, dyp, dzp, 0.95, 10f, false, m);
                        Audio.playFile3D("mob/ghast/fireball4.ogg", 0.95f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 1.5, m.z, 64f);
                        m.attackCooldown = 60;
                    }
                } else { m.stateFlag = false; wanderFly(r, m, m.homeY + 6.0); }
                return true;
            }
            case Entities.MOB_BLAZE: {
                if (m.inWater) {
                    if (++m.specialTimer >= 20) { m.specialTimer = 0; e.hurtMob(m, 1f, 0, 0.1, 0, null); }
                }
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 28.0)) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp);
                    m.moving = dist > 9.0;
                    m.vy = Math.max(-0.08, Math.min(0.08, (p.y + 2.5 - m.y) * 0.05));
                    if (m.attackCooldown == 0) {
                        for (int s = 0; s < 3; s++) {
                            e.shootProjectile(MobRegistry.PROJ_SMALL_FIREBALL, m.x, m.y + 1.2, m.z,
                                    dxp + (r.nextDouble() - 0.5) * 1.2, dyp + 0.1, dzp + (r.nextDouble() - 0.5) * 1.2, 1.05, 5f, false, m);
                        }
                        m.attackCooldown = 70;
                    }
                } else wanderFly(r, m, m.homeY + 2.0);
                return true;
            }
            case Entities.MOB_STRIDER: {
                int under = w.getBlock((int) Math.floor(m.x), (int) Math.floor(m.y - 0.1), (int) Math.floor(m.z));
                m.stateFlag = (under != Block.LAVA); // shiver cold outside lava
                if (!m.riderPlayer) wander(r, m);
                return true;
            }
            case Entities.MOB_ENDERMAN: {
                if (m.inWater) teleportEndermanRandom(e, w, m);
                boolean wasAngry = m.aggroTimer > 0;
                if (survival && !diffPeaceful && dist < 48.0 && !p.wearingCarvedPumpkin()) {
                    org.joml.Vector3f ld = p.lookDir();
                    double len = Math.max(0.1, Math.sqrt(dxp * dxp + (p.eyeY() - (m.y + 2.5)) * (p.eyeY() - (m.y + 2.5)) + dzp * dzp));
                    double dot = (-dxp / len) * ld.x + ((m.y + 2.5 - p.eyeY()) / len) * ld.y + (-dzp / len) * ld.z;
                    if (dot > 0.992) m.aggroTimer = Math.max(m.aggroTimer, 400);
                }
                if (!wasAngry && m.aggroTimer > 0) {
                    Audio.endermanStare(m.x, m.y + 2.4, m.z);
                    m.specialTimer = 25;
                }
                if (m.aggroTimer > 0 && survival && !diffPeaceful && dist < 36.0) {
                    if (--m.specialTimer <= 0) {
                        Audio.endermanScream(m.x, m.y + 2.4, m.z);
                        m.specialTimer = 45 + r.nextInt(40);
                    }
                    if (dist > 14.0 && r.nextInt(40) == 0) teleportEndermanRandom(e, w, m);
                    chaseMelee(e, w, p, m, true, 7f, diffMul, 36.0);
                } else {
                    Entities.Mob mite = null;
                    double bestMite = 16.0;
                    for (Entities.Mob o : e.mobs) {
                        if (o.alive() && o.type == Entities.MOB_ENDERMITE) {
                            double d = Math.hypot(o.x - m.x, o.z - m.z);
                            if (d < bestMite && Math.abs(o.y - m.y) < 8.0) { bestMite = d; mite = o; }
                        }
                    }
                    if (mite != null) {
                        double vx = mite.x - m.x, vz = mite.z - m.z;
                        m.targetYaw = (float) Math.atan2(-vx, vz);
                        m.moving = bestMite > 1.25;
                        if (bestMite < 2.2 && m.attackCooldown == 0) {
                            e.hurtMob(mite, 7f, vx * 0.25, 0.25, vz * 0.25, null);
                            m.attackCooldown = 20;
                        }
                        return true;
                    }
                    if (m.carryBlock == 0 && r.nextInt(240) == 0) {
                        int gx = (int) Math.floor(m.x), gy = (int) Math.floor(m.y), gz = (int) Math.floor(m.z);
                        int gb = w.getBlock(gx, gy - 1, gz);
                        if (gb == Block.GRASS || gb == Block.DIRT || gb == Block.SAND) {
                            m.carryBlock = gb; w.setBlock(gx, gy - 1, gz, Block.AIR, 0, true);
                        }
                    } else if (m.carryBlock > 0 && r.nextInt(240) == 0) {
                        int gx = (int) Math.floor(m.x), gy = (int) Math.floor(m.y), gz = (int) Math.floor(m.z);
                        if (w.getBlock(gx, gy, gz) == Block.AIR && Block.solid[w.getBlock(gx, gy - 1, gz)]) {
                            w.setBlock(gx, gy, gz, m.carryBlock, 0, true); m.carryBlock = 0;
                        }
                    }
                    wander(r, m);
                }
                return true;
            }
            case Entities.MOB_SHULKER: {
                m.vx = m.vy = m.vz = 0;
                if (survival && !diffPeaceful && dist < mobDetectRange(p, m, 16.0)) {
                    if (++m.specialTimer % 80 < 50) {
                        m.stateFlag = true;
                        m.targetYaw = (float) Math.atan2(-dxp, dzp);
                        if (m.attackCooldown == 0) {
                            e.shootProjectile(MobRegistry.PROJ_SHULKER_BULLET, m.x, m.y + 0.6, m.z, dxp, 0.2, dzp, 0.25, 4f, false, m);
                            Audio.playGroup3D("entity/shulker/shoot", 0.8f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 0.5, m.z, 20f);
                            m.attackCooldown = 35;
                        }
                    } else m.stateFlag = false;
                } else m.stateFlag = false;
                return true;
            }
            case Entities.MOB_LLAMA:
            case Entities.MOB_TRADER_LLAMA: {
                if (m.parentBoss != null && m.parentBoss.alive()) {
                    double dB = Math.hypot(m.parentBoss.x - m.x, m.parentBoss.z - m.z);
                    if (dB > 3.5) { m.targetYaw = (float) Math.atan2(-(m.parentBoss.x - m.x), m.parentBoss.z - m.z); m.moving = true; }
                    else m.moving = false;
                    return true;
                }
                if (m.aggroTimer > 0 && survival && dist < 16.0) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp);
                    if (m.attackCooldown == 0) {
                        e.shootProjectile(MobRegistry.PROJ_LLAMA_SPIT, m.x, m.y + 1.4, m.z, dxp, dyp + 0.3, dzp, 1.15, 1.0f, false, m);
                        Audio.playGroup3D("mob/llama/spit", 0.8f, 0.95f, 1.08f, Audio.CAT_FRIENDLY, m.x, m.y + 1.4, m.z, 18f);
                        m.attackCooldown = 40; m.aggroTimer = 0;
                    }
                } else wander(r, m);
                return true;
            }
            case Entities.MOB_GOAT: {
                if (m.aggroTimer > 0 && survival && dist < 16.0 && m.attackCooldown == 0) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = true;
                    if (dist < 2.0) {
                        double k = 1.6 / Math.max(0.2, dist);
                        p.damage(w, e, m, 2f * diffMul, dxp * k, 0.45, dzp * k);
                        Audio.playGroup3D("mob/goat/impact", 0.9f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 0.8, m.z, 20f);
                        m.attackCooldown = 80; m.aggroTimer = 0;
                    }
                } else if (m.onGround && r.nextInt(140) == 0) {
                    m.vy = 0.65;
                    Audio.playGroup3D("mob/goat/jump", 0.7f, 0.9f, 1.1f, Audio.CAT_FRIENDLY, m.x, m.y + 0.8, m.z, 16f);
                } else wander(r, m);
                return true;
            }
            case Entities.MOB_DOLPHIN: {
                if (m.inWater) {
                    if (dist < 10.0) p.dolphinsGraceTicks = Math.max(p.dolphinsGraceTicks, 100);
                    m.vy = Math.max(-0.1, Math.min(0.1, (p.y + 0.5 - m.y) * 0.04));
                }
                if (m.aggroTimer > 0 && survival && dist < 16.0) chaseMelee(e, w, p, m, true, 3f, diffMul, 16.0);
                else wanderSwim(r, m);
                return true;
            }
            case Entities.MOB_SNOW_GOLEM: {
                int bx = (int) Math.floor(m.x), by = (int) Math.floor(m.y), bz = (int) Math.floor(m.z);
                int biome = w.getBiome(bx, bz);
                if (w.dimension == 1 || biome == WorldGen.BIOME_DESERT || biome == WorldGen.BIOME_BADLANDS) {
                    if (++m.specialTimer >= 20) { m.specialTimer = 0; e.hurtMob(m, 1f, 0, 0, 0, null); }
                }
                Entities.Mob hTarget = null;
                double bestD = 16.0;
                for (Entities.Mob o : e.mobs) {
                    if (o.alive() && o.hostile && Math.hypot(o.x - m.x, o.z - m.z) < bestD) { bestD = Math.hypot(o.x - m.x, o.z - m.z); hTarget = o; }
                }
                if (hTarget != null) {
                    m.targetYaw = (float) Math.atan2(-(hTarget.x - m.x), hTarget.z - m.z);
                    if (m.attackCooldown == 0) {
                        e.shootProjectile(MobRegistry.PROJ_SNOWBALL, m.x, m.y + 1.4, m.z, hTarget.x - m.x, hTarget.y + 0.6 - m.y, hTarget.z - m.z, 1.15, 0f, false, m);
                        m.attackCooldown = 25;
                    }
                } else wander(r, m);
                return true;
            }
            case Entities.MOB_AXOLOTL: {
                if (m.health < 4f && m.health > 0) { m.stateFlag = true; m.health = Math.min(m.maxHealth, m.health + 0.05f); return true; }
                m.stateFlag = false;
                Entities.Mob prey = null;
                double pd = 12.0;
                for (Entities.Mob o : e.mobs) {
                    if (o.alive() && (o.type == Entities.MOB_DROWNED || o.type == Entities.MOB_GUARDIAN || o.type == Entities.MOB_COD || o.type == Entities.MOB_SALMON || o.type == Entities.MOB_SQUID)) {
                        double d = Math.hypot(o.x - m.x, o.z - m.z);
                        if (d < pd) { pd = d; prey = o; }
                    }
                }
                m.axolotlTarget=prey;
                if (prey != null) {
                    double vx = prey.x - m.x, vz = prey.z - m.z;
                    m.targetYaw = (float) Math.atan2(-vx, vz); m.moving = true;
                    if (pd < 1.3 && m.attackCooldown == 0) { e.hurtMob(prey, 2f, vx * 0.2, 0.1, vz * 0.2, null); m.attackCooldown = 25; }
                } else wanderSwim(r, m);
                return true;
            }
            case Entities.MOB_PUFFERFISH: {
                boolean nearthreat = (survival && dist < 3.0);
                m.puffStage = nearthreat ? 2 : (dist < 5.5 ? 1 : 0);
                if (nearthreat && m.attackCooldown == 0) {
                    p.damage(w, e, m, 2f, 0, 0.1, 0);
                    p.applyPoison(140, 1);
                    m.attackCooldown = 30;
                }
                wanderSwim(r, m);
                return true;
            }
            case Entities.MOB_ARMADILLO: {
                boolean scared = (p.sprinting && dist < 7.0);
                if (!scared) for (Entities.Mob o : e.mobs) if (MobRegistry.get(o.type).undead && Math.hypot(o.x - m.x, o.z - m.z) < 7.0) { scared = true; break; }
                m.stateFlag = scared;
                if (scared) { m.moving = false; return true; }
                if (--m.shedTimer <= 0) { m.shedTimer = 6000 + r.nextInt(6000); e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.ARMADILLO_SCUTE, 1)); }
                wander(r, m);
                return true;
            }
            case Entities.MOB_SNIFFER: {
                if (++m.sniffTimer >= 400) {
                    m.sniffTimer = 0;
                    int gx = (int) Math.floor(m.x), gy = (int) Math.floor(m.y - 0.1), gz = (int) Math.floor(m.z);
                    int g = w.getBlock(gx, gy, gz);
                    if (g == Block.GRASS || g == Block.DIRT) {
                        e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(r.nextBoolean() ? Item.TORCHFLOWER_SEEDS : Item.PITCHER_POD, 1));
                        Audio.playGroup3D("mob/sniffer/digging_stop", 0.7f, 0.95f, 1.05f, Audio.CAT_FRIENDLY, m.x, m.y + 0.6, m.z, 18f);
                    }
                }
                wander(r, m);
                return true;
            }
            case Entities.MOB_ALLAY: {
                m.health = Math.min(m.maxHealth, m.health + 0.1f);
                if (m.carryItem > 0) {
                    Entities.Drop match = null;
                    double bestD = 32.0;
                    for (Entities.Drop d : e.drops) {
                        if (!d.allayDelivery && d.stack.id == m.carryItem) {
                            double dd = Math.hypot(d.x - m.x, d.z - m.z);
                            if (dd < bestD) { bestD = dd; match = d; }
                        }
                    }
                    if (match != null) {
                        m.targetYaw = (float) Math.atan2(-(match.x - m.x), match.z - m.z); m.moving = true;
                        m.vy = (match.y + 0.3 - m.y) * 0.08;
                        if (bestD < 1.3 && dist < 32.0) {
                            if(match.allayDelivery) return true;
                            int[] note=m.carryItem==Item.CAKE?e.findNearestBlock(w,(int)Math.floor(m.x),(int)Math.floor(m.y),(int)Math.floor(m.z),8,Block.NOTE_BLOCK,false):null;
                            if(note!=null) {
                                e.spawnDrop(note[0]+0.5,note[1]+1.1,note[2]+0.5,match.stack);
                                w.grantAdvancement("allay_deliver_cake_to_note_block");
                            } else e.spawnDrop(p.x,p.y+0.5,p.z,match.stack);
                            e.drops.get(e.drops.size()-1).allayDelivery=true;
                            e.drops.remove(match);
                        }
                        return true;
                    }
                }
                if (dist > 3.5 && dist < 32.0) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = true;
                    m.vy = (p.y + 1.4 - m.y) * 0.08;
                } else wanderFly(r, m, p.y + 1.8);
                return true;
            }
            case Entities.MOB_FROG: {
                Entities.Mob small = null;
                double sd = 10.0;
                for (Entities.Mob o : e.mobs) {
                    if (o.alive() && (o.type == Entities.MOB_SLIME || o.type == Entities.MOB_MAGMA_CUBE) && o.size == 1) {
                        double d = Math.hypot(o.x - m.x, o.z - m.z);
                        if (d < sd) { sd = d; small = o; }
                    }
                }
                if (small != null) {
                    m.targetYaw = (float) Math.atan2(-(small.x - m.x), small.z - m.z); m.moving = true;
                    if (sd < 1.4) {
                        e.spawnDrop(small.x, small.y + 0.3, small.z, new Item.Stack(Item.SLIME_BALL, 1));
                        small.health = 0;
                        Audio.playGroup3D("mob/frog/eat", 0.7f, 0.95f, 1.08f, Audio.CAT_FRIENDLY, m.x, m.y + 0.3, m.z, 16f);
                    }
                    return true;
                }
                if (m.onGround && r.nextInt(70) == 0) m.vy = 0.44;
                wander(r, m);
                return true;
            }
            case Entities.MOB_FOX: {
                m.stateFlag = !isNight && m.panicTimer == 0 && dist > 10.0;
                if (m.stateFlag) { m.moving = false; return true; }
                if (m.panicTimer <= 0) {
                    Entities.Mob prey = null;
                    double bestPrey = 10.0;
                    for (Entities.Mob o : e.mobs) {
                        if (o.alive() && (o.type == Entities.MOB_CHICKEN || o.type == Entities.MOB_RABBIT)) {
                            double d = Math.hypot(o.x - m.x, o.z - m.z);
                            if (d < bestPrey && Math.abs(o.y - m.y) < 6.0) { bestPrey = d; prey = o; }
                        }
                    }
                    if (prey != null) {
                        double vx = prey.x - m.x, vz = prey.z - m.z;
                        m.targetYaw = (float) Math.atan2(-vx, vz);
                        m.moving = bestPrey > 1.1;
                        if (bestPrey < 1.8 && m.attackCooldown == 0) {
                            e.hurtMob(prey, 2f, vx * 0.2, 0.22, vz * 0.2, null);
                            m.attackCooldown = 24;
                        }
                        return true;
                    }
                }
                wander(r, m);
                return true;
            }
            case Entities.MOB_PARROT: {
                m.stateFlag = !w.jukeboxes.isEmpty();
                if (m.tamed && m.sitting) { m.moving = false; m.vx = m.vy = m.vz = 0; return true; }
                if (m.tamed && dist > 3.5 && dist < 24.0) {
                    m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = true;
                    m.vy = (p.y + 1.4 - m.y) * 0.08;
                } else wanderFly(r, m, m.homeY + 1.5);
                return true;
            }
            case Entities.MOB_BAT:
                wanderFly(r, m, m.homeY + 2.0);
                return true;
            case Entities.MOB_CHICKEN:
                if (--m.eggTimer <= 0) {
                    m.eggTimer = 6000 + r.nextInt(6000);
                    e.spawnDrop(m.x, m.y + 0.2, m.z, new Item.Stack(Item.EGG, 1));
                    Audio.playFile3D("mob/chicken/plop.ogg", 0.6f, 0.9f, 1.1f, Audio.CAT_FRIENDLY, m.x, m.y + 0.3, m.z, 16f);
                }
                wander(r, m);
                return true;
            case Entities.MOB_COD:
            case Entities.MOB_SALMON:
            case Entities.MOB_TROPICAL_FISH:
            case Entities.MOB_TADPOLE:
            case Entities.MOB_SQUID:
            case Entities.MOB_GLOW_SQUID:
                if (!m.inWater) {
                    m.moving = false;
                    m.vx *= 0.6;
                    m.vz *= 0.6;
                } else {
                    wanderSwim(r, m);
                }
                return true;
            default:
                if (m.tamed && (m.type == Entities.MOB_CAT) && m.sitting) { m.moving = false; return true; }
                if (m.tamed && dist > 4.0 && dist < 24.0) { m.targetYaw = (float) Math.atan2(-dxp, dzp); m.moving = true; return true; }
                wander(r, m);
                return true;
        }
    }

    // Aim a short arc ahead on a continuous path. The ten towers stand at radius 43.
    private static void dragonOrbit(Entities.Mob m, double cx, double cz, boolean inEnd, boolean crystals) {
        double angle = Math.atan2(m.z - cz, m.x - cx);
        double radius = inEnd ? (crystals ? 60 : 29) : 23;
        radius += 3 * Math.sin(angle * 3 + m.dragonCycle);
        double next = angle + m.dragonDir * 13 / radius;
        m.dragonWpX = cx + Math.cos(next) * radius;
        m.dragonWpZ = cz + Math.sin(next) * radius;
        m.dragonWpY = (inEnd ? (crystals ? 94 : 83) : Math.max(m.homeY + 12, 78))
                + 6 * Math.sin(next * 2) + 2 * Math.sin(m.ageTicks * .029);
    }

    private static double towerGap(double angle) {
        double sector = Math.PI / 5;
        return (Math.floor(angle / sector) + .5) * sector;
    }

    static void tickDragon(Entities e, World w, Player p, Entities.Mob m, boolean survival, double dist) {
        m.noClip = true;
        if (m.homeX == Integer.MIN_VALUE) {
            m.homeX = (int) Math.floor(m.x);
            m.homeY = (int) Math.floor(m.y);
            m.homeZ = (int) Math.floor(m.z);
        }
        boolean inEnd = (w.dimension == 2);
        double cx = inEnd ? 0.5 : (m.homeX + 0.5);
        double cz = inEnd ? 0.5 : (m.homeZ + 0.5);
        double perchY = inEnd ? 67.4 : Math.max(m.homeY + 12.0, 74.0);

        boolean crystals = false;
        for (Entities.EndCrystal crystal : e.endCrystals) {
            if (crystal.alive) { crystals = true; break; }
        }
        if (!m.dragonRingInit) {
            m.dragonRingInit = true;
            m.dragonDir = e.rand.nextBoolean() ? 1 : -1;
            m.dragonPhase = 0;
            m.dragonPhaseTimer = 170 + e.rand.nextInt(100);
            dragonOrbit(m, cx, cz, inEnd, crystals);
            m.yaw = m.prevYaw = (float) Math.atan2(-(m.dragonWpX - m.x), m.dragonWpZ - m.z);
            for (int i = 0; i < 64; i++) {
                m.dragonRingYaw[i] = m.yaw;
                m.dragonRingY[i] = (float) m.y;
            }
        }

        // Link to nearest alive End Crystal within 32 blocks for healing beam
        Entities.EndCrystal bestEc = null;
        double bestEcD2 = 32.0 * 32.0;
        for (int ci = 0; ci < e.endCrystals.size(); ci++) {
            Entities.EndCrystal ec = e.endCrystals.get(ci);
            if (!ec.alive) continue;
            double dx = ec.x - m.x, dy = (ec.y + 1.0) - m.y, dz = ec.z - m.z;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 < bestEcD2) { bestEcD2 = d2; bestEc = ec; }
        }
        m.linkedCrystal = bestEc;
        if (bestEc != null && m.health < m.maxHealth) {
            m.health = Math.min(m.maxHealth, m.health + 0.10f);
        }

        m.dragonPhaseTimer--;
        double dWp = Math.sqrt((m.dragonWpX - m.x) * (m.dragonWpX - m.x)
                + (m.dragonWpY - m.y) * (m.dragonWpY - m.y)
                + (m.dragonWpZ - m.z) * (m.dragonWpZ - m.z));

        float wingStep = 0.27f;
        float speedTarget = 0.56f;
        float maxTurn = 0.043f;

        if (m.dragonPhase == 0) {
            dragonOrbit(m, cx, cz, inEnd, crystals);
            if (m.dragonPhaseTimer <= 0) {
                m.dragonCycle++;
                if (inEnd && (m.dragonCycle % 2 == 0 || e.rand.nextFloat() < .32f)) {
                    // Line up with a gap before descending to the fountain.
                    double a = towerGap(Math.atan2(m.z-cz,m.x-cx) + m.dragonDir * .58);
                    m.dragonPhase = Math.hypot(m.x-cx,m.z-cz) > 46 ? 5 : 2;
                    m.dragonPhaseTimer = 220;
                    m.dragonWpX = cx + 39 * Math.cos(a);
                    m.dragonWpZ = cz + 39 * Math.sin(a);
                    m.dragonWpY = 87;
                } else {
                    m.dragonPhase = 1;
                    m.dragonPhaseTimer = 110 + e.rand.nextInt(50);
                    double pDistH = Math.hypot(p.x - cx, p.z - cz);
                    if (survival && pDistH < 56.0 && inEnd) {
                        double pAng = Math.atan2(p.z - m.z, p.x - m.x);
                        double span = Math.hypot(p.x - m.x, p.z - m.z) + 14.0;
                        m.dragonWpX = m.x + Math.cos(pAng) * span;
                        m.dragonWpZ = m.z + Math.sin(pAng) * span;
                        m.dragonWpY = Math.max(67.0, Math.min(93, p.y + 4.0));
                    } else {
                        double curA = Math.atan2(m.z - cz, m.x - cx);
                        double oppA = curA + Math.PI + (e.rand.nextDouble() - 0.5) * 0.9;
                        double rS = inEnd ? (18.0 + e.rand.nextDouble() * 18.0) : 18.0;
                        m.dragonWpX = cx + Math.cos(oppA) * rS;
                        m.dragonWpZ = cz + Math.sin(oppA) * rS;
                        m.dragonWpY = inEnd ? (69.0 + e.rand.nextDouble() * 8.0) : (Math.max(m.homeY + 12.0, 75.0));
                    }
                }
            }
        } else if (m.dragonPhase == 1) { // SWOOP_STRAFE
            speedTarget = 0.72f;
            maxTurn = 0.068f;
            wingStep = 0.42f;
            if (dWp < 8.0 || m.dragonPhaseTimer <= 0) {
                if (e.rand.nextFloat() < 0.45f) m.dragonDir = -m.dragonDir;
                m.dragonPhase = 0;
                m.dragonPhaseTimer = 150 + e.rand.nextInt(100);
                dragonOrbit(m, cx, cz, inEnd, crystals);
            }
        } else if (m.dragonPhase == 5) {
            maxTurn = .068f;
            if (Math.hypot(m.x - m.dragonWpX, m.z - m.dragonWpZ) < 6 || m.dragonPhaseTimer < 108) {
                m.dragonPhase = 2;
                m.dragonPhaseTimer = 200;
            }
        } else if (m.dragonPhase == 2) { // LANDING_APPROACH toward center exit fountain
            m.dragonWpX = cx;
            m.dragonWpY = perchY;
            m.dragonWpZ = cz;
            double hDist = Math.hypot(cx - m.x, cz - m.z);
            speedTarget = (float) Math.min(.56, hDist * .065);
            maxTurn = .078f;
            wingStep = .24f;
            m.dragonPerch += (0.72f * (float) Math.max(0.0, 1.0 - hDist / 20.0) - m.dragonPerch) * 0.12f;
            if (hDist < .85 && Math.abs(m.y - perchY) < .85) {
                m.dragonPhase = 3;
                m.dragonPhaseTimer = 120 + e.rand.nextInt(45);
            } else if (m.dragonPhaseTimer <= 0) {
                m.dragonPhase = 0;
                m.dragonPhaseTimer = 140;
                dragonOrbit(m, cx, cz, inEnd, crystals);
            }
        } else if (m.dragonPhase == 3) { // PERCHING on fountain
            m.x += (cx - m.x) * 0.16;
            m.y += (perchY - m.y) * 0.16;
            m.z += (cz - m.z) * 0.16;
            m.vx = 0; m.vy = 0; m.vz = 0;
            m.dragonPerch += (1.0f - m.dragonPerch) * 0.16f;
            m.dragonRoll *= 0.85f;
            m.dragonPitch += (0.10f - m.dragonPitch) * 0.15f;
            wingStep = .115f;
            float scanYaw = (survival && dist < 26.0)
                    ? (float) Math.atan2(-(p.x - m.x), p.z - m.z)
                    : (float) (m.ageTicks * 0.015);
            float yd = scanYaw - m.yaw;
            while (yd > Math.PI) yd -= (float) (Math.PI * 2);
            while (yd < -Math.PI) yd += (float) (Math.PI * 2);
            m.yaw += Math.max(-0.025f, Math.min(0.025f, yd * 0.15f));
            m.targetYaw = m.yaw;
            double fwdX = -Math.sin(m.yaw), fwdZ = Math.cos(m.yaw);
            if (m.ageTicks % 2 == 0) {
                e.spawnSparkles(m.x + fwdX * 3.8 + (e.rand.nextDouble() - 0.5) * 1.4,
                        m.y + 1.2 + (e.rand.nextDouble() - 0.5) * 0.8,
                        m.z + fwdZ * 3.8 + (e.rand.nextDouble() - 0.5) * 1.4, 0xFFCC44FF, 2);
            }
            if (survival && Settings.difficulty > 0 && dist < 8.5 && m.ageTicks % 15 == 0) {
                double dot = ((p.x - m.x) * fwdX + (p.z - m.z) * fwdZ) / Math.max(0.1, Math.hypot(p.x - m.x, p.z - m.z));
                if (dot > 0.35) p.damage(w, e, m, 4.0f, fwdX * 0.15, 0.1, fwdZ * 0.15);
            }
            if (m.dragonPhaseTimer <= 0 || (m.hurtTimer == 9 && m.dragonPhaseTimer < 80 && e.rand.nextFloat() < 0.35f)) {
                m.dragonPhase = 4;
                m.dragonPhaseTimer = crystals ? 94 : 49;
                if (e.rand.nextBoolean()) m.dragonDir = -m.dragonDir;
                double exit = towerGap(m.yaw + Math.PI * .5);
                m.dragonWpX = cx + 65 * Math.cos(exit);
                m.dragonWpZ = cz + 65 * Math.sin(exit);
                m.dragonWpY = 98;
            }
        } else { // 4 = TAKEOFF climbing away strongly
            speedTarget = 0.64f;
            wingStep = 0.54f;
            maxTurn = 0.060f;
            m.dragonPerch += (0.0f - m.dragonPerch) * 0.16f;
            if (m.dragonPhaseTimer <= 0) {
                m.dragonPhase = 0;
                m.dragonPhaseTimer = 230 + e.rand.nextInt(120);
            }
        }

        if (m.dragonPhase != 3) {
            if (m.dragonPhase != 2) m.dragonPerch += (0.0f - m.dragonPerch) * 0.14f;
            double dx = m.dragonWpX - m.x, dy = m.dragonWpY - m.y, dz = m.dragonWpZ - m.z;
            float goalYaw = (float) Math.atan2(-dx, dz);
            float dYaw = goalYaw - m.yaw;
            while (dYaw > Math.PI) dYaw -= (float) (Math.PI * 2);
            while (dYaw < -Math.PI) dYaw += (float) (Math.PI * 2);
            float step = Math.max(-maxTurn, Math.min(maxTurn, dYaw * .18f));
            if (m.dragonPhase == 2 && Math.hypot(dx,dz) < 4) step = 0;
            speedTarget *= 1f - .42f * Math.min(1f, Math.abs(dYaw));
            m.yaw += step;
            m.targetYaw = m.yaw;

            float targetRoll = Math.max(-0.55f, Math.min(0.55f, step * 10.5f));
            m.dragonRoll += (targetRoll - m.dragonRoll) * 0.14f;

            double fwdX = -Math.sin(m.yaw), fwdZ = Math.cos(m.yaw);
            double desiredVy = Math.max(-.43, Math.min(.38, dy * .06));
            if (m.dragonPhase == 2 && Math.hypot(dx,dz) < 9) {
                // Brake in world space without spinning around a missed waypoint.
                fwdX = dx / Math.max(.001, Math.hypot(dx,dz));
                fwdZ = dz / Math.max(.001, Math.hypot(dx,dz));
                speedTarget = (float)Math.min(.46, Math.hypot(dx,dz) * .058);
            }
            m.vx += (fwdX * speedTarget - m.vx) * 0.14;
            m.vy += (desiredVy - m.vy) * 0.14;
            m.vz += (fwdZ * speedTarget - m.vz) * 0.14;

            float horiz = (float) Math.hypot(m.vx, m.vz);
            float targetPitch = Math.max(-0.42f, Math.min(0.42f, (float) Math.atan2(m.vy, Math.max(0.15, horiz))));
            m.dragonPitch += (targetPitch - m.dragonPitch) * 0.14f;
            m.moving = true;
        }

        m.dragonRingPtr = (m.dragonRingPtr + 1) & 63;
        m.dragonRingYaw[m.dragonRingPtr] = m.yaw;
        m.dragonRingY[m.dragonRingPtr] = (float) m.y;

        float prevWing = m.wingPhase;
        float climb = (float)Math.max(-.18, Math.min(.38, m.vy));
        m.wingPhase += wingStep * (1 + climb * .55f);
        float curSin = (float) Math.sin(prevWing * 0.7f);
        float nextSin = (float) Math.sin(m.wingPhase * 0.7f);
        if (m.dragonPhase != 3 && curSin >= 0f && nextSin < 0f && dist < 96.0) {
            Audio.dragonWingFlap(m.x, m.y + 3.0, m.z);
        }
        if (survival && Settings.difficulty > 0 && dist < 52 && m.dragonPhase <= 1 && m.attackCooldown == 0) {
            double fx = -Math.sin(m.yaw), fz = Math.cos(m.yaw);
            double forward = (p.x-m.x)*fx + (p.z-m.z)*fz;
            if (forward > Math.max(9, .74 * Math.hypot(p.x-m.x,p.z-m.z))) {
                double reach = 8.6 * Math.cos(m.dragonPitch);
                double x = m.x + fx * reach, z = m.z + fz * reach;
                double y = m.y + 1.1 + 8.6 * Math.sin(m.dragonPitch);
                e.shootProjectile(MobRegistry.PROJ_DRAGON_FIREBALL,x,y,z,
                        p.x-x,p.y+.7-y,p.z-z,.95,6f,false,m);
                m.attackCooldown = m.dragonPhase == 1 ? 48 : 75;
            }
        }
        if (survival && Settings.difficulty > 0 && m.dragonPhase != 3 && dist < 4.0 && m.ageTicks % 15 == 0) {
            p.damage(w, e, m, 10f, (p.x - m.x) * 0.25, 0.4, (p.z - m.z) * 0.25);
        }
    }

    private static void tickWither(Entities e, World w, Player p, Entities.Mob m, boolean survival, double dist, double dist2) {
        if (m.invulnTicks > 0) {
            m.vx = m.vz = 0; m.vy = 0.02;
            m.health = Math.min(m.maxHealth, m.health + 1.2f);
            e.spawnSparkles(m.x, m.y + 1.5, m.z, 0xFF222233, 3);
            if (m.invulnTicks == 1) e.spawnExplosion(w, m.x, m.y + 1.0, m.z, 7.0f, p, false);
            return;
        }
        double targetY = m.health <= 150f ? (p.y + 2.5) : (p.y + 6.5);
        m.vy = Math.max(-0.15, Math.min(0.15, (targetY - m.y) * 0.08));
        if (survival && Settings.difficulty > 0 && dist < 42.0) {
            m.targetYaw = (float) Math.atan2(-(p.x - m.x), p.z - m.z);
            m.moving = dist > 8.0;
            if (m.attackCooldown == 0) {
                int kind = e.rand.nextInt(5) == 0 ? MobRegistry.PROJ_BLUE_WITHER_SKULL : MobRegistry.PROJ_WITHER_SKULL;
                e.shootProjectile(kind, m.x, m.y + 2.5, m.z, p.x - m.x, p.y + 0.9 - (m.y + 2.5), p.z - m.z, 1.15, 8f, false, m);
                Audio.playFile3D("mob/wither/shoot.ogg", 0.9f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 2.2, m.z, 40f);
                m.attackCooldown = 36;
            }
        } else {
            Entities.Mob target = null;
            if (Settings.difficulty > 0) {
                double bestD = 20.0;
                for (Entities.Mob o : e.mobs) {
                    if (o != m && o.alive() && !MobRegistry.get(o.type).undead && o.type != Entities.MOB_WITHER && o.type != Entities.MOB_ENDER_DRAGON) {
                        double d = Math.hypot(o.x - m.x, o.z - m.z);
                        if (d < bestD && Math.abs(o.y - m.y) < 16.0) { bestD = d; target = o; }
                    }
                }
            }
            if (target != null) {
                double ty = target.y + 4.5;
                m.vy = Math.max(-0.15, Math.min(0.15, (ty - m.y) * 0.08));
                m.targetYaw = (float) Math.atan2(-(target.x - m.x), target.z - m.z);
                double hd = Math.hypot(target.x - m.x, target.z - m.z);
                m.moving = hd > 8.0;
                if (m.attackCooldown == 0) {
                    int kind = e.rand.nextInt(5) == 0 ? MobRegistry.PROJ_BLUE_WITHER_SKULL : MobRegistry.PROJ_WITHER_SKULL;
                    e.shootProjectile(kind, m.x, m.y + 2.5, m.z, target.x - m.x, (target.y + target.height * 0.5) - (m.y + 2.5), target.z - m.z, 1.15, 8f, false, m);
                    Audio.playFile3D("mob/wither/shoot.ogg", 0.9f, 0.9f, 1.1f, Audio.CAT_HOSTILE, m.x, m.y + 2.2, m.z, 40f);
                    m.attackCooldown = 36;
                }
            } else {
                wanderFly(e.rand, m, targetY);
            }
        }
    }

    private static double mobDetectRange(Player p, Entities.Mob m, double base) {
        double mul = 1.0;
        if (p.sneaking) mul *= 0.8;
        if (p.invisibilityTicks > 0) {
            int pieces = 0;
            for (int i = 0; i < 4; i++) if (!Item.empty(p.armor[i])) pieces++;
            mul *= (pieces == 0 ? 0.07 : 0.175 * pieces);
        }
        Item.Stack helm = p.armor[Item.AS_HELMET];
        if (!Item.empty(helm)) {
            int h = helm.id;
            if ((h == Item.SKELETON_SKULL && m.type == Entities.MOB_SKELETON)
                    || (h == Item.ZOMBIE_HEAD && (m.type == Entities.MOB_ZOMBIE || m.type == Entities.MOB_HUSK))
                    || (h == Item.CREEPER_HEAD && m.type == Entities.MOB_CREEPER)
                    || (h == Item.PIGLIN_HEAD && m.type == Entities.MOB_PIGLIN)
                    || (h == Item.WITHER_SKELETON_SKULL && m.type == Entities.MOB_WITHER_SKELETON)) {
                mul *= 0.5;
            }
        }
        return base * mul;
    }

    private static boolean tickWarden(Entities e, World w, Player p, Entities.Mob m, boolean survival) {
        double dxp = p.x - m.x, dyp = p.y - m.y, dzp = p.z - m.z;
        double dist = Math.sqrt(dxp * dxp + dyp * dyp + dzp * dzp);
        if (survival && Settings.difficulty > 0 && dist <= 20.0 && (++m.laserTimer >= 120)) {
            m.laserTimer = 0;
            p.darknessTicks = Math.max(p.darknessTicks, 260);
            Audio.playGroup3D("mob/warden/heartbeat_", 0.9f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.8, m.z, 32f);
        }
        if (++m.sniffTimer >= 100 && survival && !p.sneaking && dist <= 20.0) {
            m.sniffTimer = 0;
            m.anger = Math.min(150, m.anger + 35);
            m.angerTargetX = p.x; m.angerTargetY = p.y; m.angerTargetZ = p.z;
            Audio.playGroup3D("mob/warden/sniff_", 0.85f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 2.2, m.z, 28f);
        }
        if (m.anger > 0) {
            m.anger--;
            m.burrowTimer = 0;
            double tx = (m.anger >= 80 && survival) ? p.x : m.angerTargetX;
            double ty = (m.anger >= 80 && survival) ? p.y : m.angerTargetY;
            double tz = (m.anger >= 80 && survival) ? p.z : m.angerTargetZ;
            double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z;
            double td = Math.hypot(dx, dz);
            m.targetYaw = (float) Math.atan2(-dx, dz);
            m.moving = td > 1.35;
            if (survival && Settings.difficulty > 0 && dist <= 2.35 && m.attackCooldown == 0) {
                float wd = Settings.difficulty == 1 ? 16f : (Settings.difficulty == 3 ? 45f : 30f);
                p.damage(w, e, m, wd, dxp * 0.45, 0.42, dzp * 0.45);
                Audio.playGroup3D("mob/warden/attack_impact_", 1.0f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.6, m.z, 32f);
                m.attackCooldown = 25; m.specialTimer = 0;
            } else if (survival && Settings.difficulty > 0 && dist <= 15.0 && dist > 2.4 && m.anger >= 80) {
                if (++m.specialTimer == 20) Audio.playGroup3D("mob/warden/sonic_charge", 0.95f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.8, m.z, 32f);
                if (m.specialTimer >= 60) {
                    m.specialTimer = 0;
                    float sb = Settings.difficulty == 1 ? 6f : (Settings.difficulty == 3 ? 15f : 10f);
                    p.hurt(w, e, DamageSource.sonicBoom(MobRegistry.get(m.type).nameRu), sb,
                            (dxp / Math.max(0.2, dist)) * 1.1, 0.45, (dzp / Math.max(0.2, dist)) * 1.1);
                    Audio.playGroup3D("mob/warden/sonic_boom", 1.0f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.8, m.z, 40f);
                    for (int i = 1; i <= (int) dist; i++) {
                        e.spawnSparkles(m.x + dxp / dist * i, m.y + 1.6 + dyp / dist * i, m.z + dzp / dist * i, 0xFF22EEFF, 4);
                    }
                }
            }
        } else {
            m.moving = false;
            if (++m.burrowTimer >= 1200) {
                Audio.playFile3D("mob/warden/dig.ogg", 0.95f, 0.95f, 1.05f, Audio.CAT_HOSTILE, m.x, m.y + 1.2, m.z, 32f);
                return false;
            }
        }
        return true;
    }

    private static boolean chaseMelee(Entities e, World w, Player p, Entities.Mob m, boolean active, float baseDmg, float diffMul, double range) {
        double dxp = p.x - m.x, dzp = p.z - m.z;
        double dist = Math.hypot(dxp, dzp);
        if (active && dist < range && Math.abs(p.y - m.y) < 10.0) {
            m.targetYaw = (float) Math.atan2(-dxp, dzp);
            m.moving = dist > 1.25;
            if (dist < 1.8 && m.attackCooldown == 0) {
                double k = 0.25 / Math.max(0.1, dist);
                p.damage(w, e, m, baseDmg * diffMul, dxp * k, 0.22, dzp * k);
                m.attackCooldown = 20;
            }
        } else wander(e.rand, m);
        return true;
    }

    private static Entities.Mob nearestOtherMob(Entities e, Entities.Mob self, double maxR) {
        Entities.Mob best = null;
        double bestD = maxR;
        for (Entities.Mob o : e.mobs) {
            if (o != self && o.alive()) {
                double d = Math.hypot(o.x - self.x, o.z - self.z);
                if (d < bestD) { bestD = d; best = o; }
            }
        }
        return best;
    }

    private static void wander(Random r, Entities.Mob m) {
        if (m.panicTimer > 0) {
            m.moving = true;
            if (--m.aiTimer <= 0) { m.aiTimer = 14 + r.nextInt(14); m.targetYaw += (r.nextFloat() - 0.5f) * 1.8f; }
        } else if (--m.aiTimer <= 0) {
            m.aiTimer = 30 + r.nextInt(70);
            m.moving = r.nextFloat() < 0.55f;
            m.targetYaw = r.nextFloat() * (float) (Math.PI * 2);
        }
    }

    private static void wanderFly(Random r, Entities.Mob m, double baseY) {
        wander(r, m);
        m.vy += ((baseY - m.y) * 0.03 - m.vy) * 0.1;
    }

    private static void wanderSwim(Random r, Entities.Mob m) {
        wander(r, m);
        if (m.inWater) {
            if (--m.aiTimer < 5) m.vy = (r.nextDouble() - 0.5) * 0.06;
        }
    }

    public static boolean teleportEndermanRandom(Entities e, World w, Entities.Mob m) {
        for (int a = 0; a < 12; a++) {
            double tx = m.x + (e.rand.nextDouble() - 0.5) * 16.0;
            double tz = m.z + (e.rand.nextDouble() - 0.5) * 16.0;
            int bx = (int) Math.floor(tx), bz = (int) Math.floor(tz);
            Chunk c = w.getChunk(bx >> 4, bz >> 4);
            if (c == null) continue;
            int ty = Math.min((int) Math.floor(m.y + 4), c.topY(bx & 15, bz & 15)) + 1;
            if (Block.solid[w.getBlock(bx, ty - 1, bz)] && !e.collidesMob(w, tx, ty, tz, m.hw, m.height)) {
                Audio.chorusTeleport(m.x, m.y + 1.0, m.z);
                m.x = m.prevX = tx; m.y = m.prevY = ty; m.z = m.prevZ = tz;
                return true;
            }
        }
        return false;
    }

    static boolean collidesBlock(World w, double x, double y, double z) {
        return Block.solid[w.getBlock((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z))];
    }

    private static void consumeItem(World w, Player p, Item.Stack[] arr, int idx, int count) {
        if (w.gameMode == 1 || arr == null || Item.empty(arr[idx])) return;
        arr[idx].count -= count;
        if (arr[idx].count <= 0) arr[idx] = null;
        p.onSelectChanged();
    }

    private static void damageTool(World w, Player p, Item.Stack[] arr, int idx) {
        if (w.gameMode == 1 || arr == null || Item.empty(arr[idx]) || Item.maxDamage[arr[idx].id] <= 0) return;
        if (++arr[idx].damage >= Item.maxDamage[arr[idx].id]) { arr[idx] = null; p.onSelectChanged(); }
    }

    public static void dropMobLoot(Entities e, World w, Entities.Mob m, Player attacker) {
        Random r = e.rand;
        boolean cooked = m.fireTicks > 0 || m.burning;
        int looting = (attacker != null && !Item.empty(attacker.held())) ? attacker.held().getEnchant("looting") : 0;
        int ex = looting > 0 ? r.nextInt(looting + 1) : 0;
        float rareBonus = 0.01f * looting;
        int xp = m.hostile ? 5 : 2;
        if (m.armorItem > 0) xp += 1 + r.nextInt(3);
        var loot=AdaptedLoot.mobs.get(m.type);
        if(loot!=null) {
            var drop=loot.draw(r);
            if(!Item.empty(drop)) e.spawnDrop(m.x,m.y+.4,m.z,drop);
        } else switch (m.type) {
            case Entities.MOB_PIG: e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(cooked ? Item.COOKED_PORKCHOP : Item.PORKCHOP, 1 + r.nextInt(3 + looting))); if (m.saddled) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.SADDLE, 1)); break;
            case Entities.MOB_COW: case Entities.MOB_MOOSHROOM:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(cooked ? Item.COOKED_BEEF : Item.BEEF, 1 + r.nextInt(3 + looting)));
                if (r.nextInt(3) > 0 || looting > 0) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.LEATHER, 1 + r.nextInt(2 + looting)));
                break;
            case Entities.MOB_SHEEP:
                if (!m.sheared) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(m.woolColor == 9 ? Block.CYAN_WOOL : Block.WOOL, 1));
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(cooked ? Item.COOKED_MUTTON : Item.MUTTON, 1 + r.nextInt(2 + looting)));
                break;
            case Entities.MOB_CHICKEN:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(cooked ? Item.COOKED_CHICKEN : Item.CHICKEN, 1 + (looting > 0 ? r.nextInt(looting + 1) : 0)));
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.FEATHER, r.nextInt(3 + looting)));
                break;
            case Entities.MOB_ZOMBIE: case Entities.MOB_HUSK: case Entities.MOB_ZOMBIE_VILLAGER:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.ROTTEN_FLESH, r.nextInt(3 + looting))); break;
            case Entities.MOB_DROWNED:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.ROTTEN_FLESH, r.nextInt(3 + looting)));
                if (m.variant == 1 && r.nextFloat() < 0.085f + rareBonus) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.TRIDENT, 1));
                else if (r.nextFloat() < 0.11f + rareBonus) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.COPPER_INGOT, 1));
                break;
            case Entities.MOB_SKELETON: case Entities.MOB_STRAY: case Entities.MOB_BOGGED:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.BONE, r.nextInt(3 + looting)));
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.ARROW, r.nextInt(3 + looting)));
                break;
            case Entities.MOB_PHANTOM:
                if (r.nextBoolean() || looting > 0) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.PHANTOM_MEMBRANE, 1 + ex)); break;
            case Entities.MOB_CREEPER: e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.GUNPOWDER, r.nextInt(3 + looting))); break;
            case Entities.MOB_SPIDER: case Entities.MOB_CAVE_SPIDER:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.STRING, r.nextInt(3 + looting)));
                if (r.nextInt(3) == 0 || looting > 0) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.SPIDER_EYE, 1));
                break;
            case Entities.MOB_WITCH:
                int[] wl = {Item.GLOWSTONE_DUST, Item.SUGAR, Item.REDSTONE, Item.SPIDER_EYE, Item.GLASS_BOTTLE, Item.GUNPOWDER, Item.STICK};
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(wl[r.nextInt(wl.length)], 1 + r.nextInt(3 + looting)));
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.REDSTONE, 4 + r.nextInt(5 + looting)));
                break;
            case Entities.MOB_SLIME:
                if (m.size == 1) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.SLIME_BALL, r.nextInt(3 + looting))); break;
            case Entities.MOB_GUARDIAN: case Entities.MOB_ELDER_GUARDIAN:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.PRISMARINE_SHARD, r.nextInt(3 + looting)));
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.PRISMARINE_CRYSTALS, r.nextInt(2 + looting)));
                if (m.type == Entities.MOB_ELDER_GUARDIAN) {
                    e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Block.WET_SPONGE, 1));
                    if (r.nextFloat() < 0.20f) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.TIDE_TRIM, 1));
                    xp = 10;
                } else {
                    xp = 10;
                }
                break;
            case Entities.MOB_BREEZE: e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.BREEZE_ROD, 1 + r.nextInt(2 + looting))); xp = 10; break;
            case Entities.MOB_PILLAGER:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.ARROW, r.nextInt(3 + looting)));
                if (m.variant == 1 || m.raidCaptain) {
                    Item.Stack ob = new Item.Stack(Item.OMINOUS_BOTTLE, 1);
                    ob.potionAmp = r.nextInt(5);
                    e.spawnDrop(m.x, m.y + 0.4, m.z, ob);
                    if (w != null && attacker != null && !m.raidMob) w.grantAdvancement("voluntary_exile");
                }
                break;
            case Entities.MOB_VINDICATOR:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.EMERALD, r.nextInt(2 + looting)));
                if (m.raidCaptain) {
                    Item.Stack ob = new Item.Stack(Item.OMINOUS_BOTTLE, 1);
                    ob.potionAmp = r.nextInt(5);
                    e.spawnDrop(m.x, m.y + 0.4, m.z, ob);
                    if (w != null && attacker != null && !m.raidMob) w.grantAdvancement("voluntary_exile");
                }
                break;
            case Entities.MOB_EVOKER:
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.TOTEM_OF_UNDYING, 1));
                e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.EMERALD, r.nextInt(2 + looting)));
                if (m.raidCaptain) {
                    Item.Stack ob = new Item.Stack(Item.OMINOUS_BOTTLE, 1);
                    ob.potionAmp = r.nextInt(5);
                    e.spawnDrop(m.x, m.y + 0.4, m.z, ob);
                    if (w != null && attacker != null && !m.raidMob) w.grantAdvancement("voluntary_exile");
                }
                xp = 10; break;
            case Entities.MOB_RAVAGER: e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.SADDLE, 1)); xp = 20; break;
            case Entities.MOB_WITHER: e.spawnDrop(m.x, m.y + 0.6, m.z, new Item.Stack(Item.NETHER_STAR, 1)); xp = 50; break;
            case Entities.MOB_ENDER_DRAGON: xp = 0; break; // 12000 XP given at end of deathTime!
            case Entities.MOB_WARDEN:
                e.spawnDrop(m.x, m.y + 0.8, m.z, new Item.Stack(Block.SCULK_CATALYST, 1));
                xp = 5;
                break;
            case Entities.MOB_IRON_GOLEM:
                e.spawnDrop(m.x, m.y + 0.8, m.z, new Item.Stack(Item.IRON_INGOT, 3 + r.nextInt(3)));
                if (r.nextInt(3) > 0) e.spawnDrop(m.x, m.y + 0.8, m.z, new Item.Stack(Block.POPPY, 1 + r.nextInt(2)));
                xp = 0; break;
            case Entities.MOB_SNOW_GOLEM: e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.SNOWBALL, r.nextInt(16))); xp = 0; break;
            case Entities.MOB_POLAR_BEAR: e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(r.nextBoolean() ? Item.COD : Item.SALMON, r.nextInt(3 + looting))); break;
            case Entities.MOB_PANDA: e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.BAMBOO, r.nextInt(3 + looting))); break;
            case Entities.MOB_LLAMA: case Entities.MOB_TRADER_LLAMA: case Entities.MOB_HORSE: case Entities.MOB_DONKEY: case Entities.MOB_MULE:
                e.spawnDrop(m.x, m.y + 0.6, m.z, new Item.Stack(Item.LEATHER, r.nextInt(3 + looting))); break;
            case Entities.MOB_ZOMBIFIED_PIGLIN:
                e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.ROTTEN_FLESH, r.nextInt(2 + looting)));
                e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.GOLD_NUGGET, r.nextInt(2 + looting)));
                if (r.nextFloat() < 0.025f + rareBonus) e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.GOLD_INGOT, 1));
                break;
            case Entities.MOB_HOGLIN:
                e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(cooked ? Item.COOKED_PORKCHOP : Item.PORKCHOP, 2 + r.nextInt(3 + looting)));
                e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.LEATHER, r.nextInt(2 + looting)));
                break;
            case Entities.MOB_ZOGLIN:
                e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.ROTTEN_FLESH, 1 + r.nextInt(3 + looting)));
                break;
            case Entities.MOB_GHAST:
                e.spawnDrop(m.x, m.y + 1.0, m.z, new Item.Stack(Item.GUNPOWDER, r.nextInt(3 + looting)));
                e.spawnDrop(m.x, m.y + 1.0, m.z, new Item.Stack(Item.GHAST_TEAR, r.nextInt(2 + looting)));
                break;
            case Entities.MOB_BLAZE: e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.BLAZE_ROD, r.nextInt(2 + looting))); xp = 10; break;
            case Entities.MOB_WITHER_SKELETON:
                e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.COAL, r.nextInt(2 + looting)));
                e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.BONE, r.nextInt(3 + looting)));
                if (r.nextFloat() < 0.025f + rareBonus) e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.WITHER_SKELETON_SKULL, 1));
                break;
            case Entities.MOB_MAGMA_CUBE: if (m.size == 1) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.MAGMA_CREAM, r.nextInt(2 + looting))); break;
            case Entities.MOB_STRIDER: e.spawnDrop(m.x, m.y + 0.5, m.z, new Item.Stack(Item.STRING, 2 + r.nextInt(4 + looting))); break;
            case Entities.MOB_ENDERMAN: e.spawnDrop(m.x, m.y + 0.8, m.z, new Item.Stack(Item.ENDER_PEARL, r.nextInt(2 + looting))); break;
            case Entities.MOB_SHULKER: if (r.nextFloat() < 0.5f + rareBonus * 6f) e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.SHULKER_SHELL, 1)); break;
            case Entities.MOB_RABBIT:
                e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(Item.RABBIT_HIDE, r.nextInt(2 + looting)));
                e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(cooked ? Item.COOKED_RABBIT : Item.RABBIT, r.nextInt(2 + looting)));
                if (r.nextFloat() < 0.10f + rareBonus) e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(Item.RABBIT_FOOT, 1));
                break;
            case Entities.MOB_CAT:
                e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(Item.STRING, r.nextInt(3 + looting)));
                break;
            case Entities.MOB_DOLPHIN:
                e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(cooked ? Item.COOKED_COD : Item.COD, r.nextInt(2 + looting)));
                break;
            case Entities.MOB_FOX: if (m.carryItem > 0) e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(m.carryItem, 1)); break;
            case Entities.MOB_PARROT: e.spawnDrop(m.x, m.y + 0.4, m.z, new Item.Stack(Item.FEATHER, 1 + r.nextInt(2))); break;
            case Entities.MOB_TURTLE: e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(Item.SEAGRASS, r.nextInt(3 + looting))); break;
            case Entities.MOB_COD: e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(cooked ? Item.COOKED_COD : Item.COD, 1)); break;
            case Entities.MOB_SALMON: e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(cooked ? Item.COOKED_SALMON : Item.SALMON, 1)); break;
            case Entities.MOB_TROPICAL_FISH: e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(Item.TROPICAL_FISH, 1)); break;
            case Entities.MOB_PUFFERFISH: e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(Item.PUFFERFISH, 1)); break;
            case Entities.MOB_SQUID: e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(Item.INK_SAC, 1 + r.nextInt(3 + looting))); break;
            case Entities.MOB_GLOW_SQUID: e.spawnDrop(m.x, m.y + 0.3, m.z, new Item.Stack(Item.GLOW_INK_SAC, 1 + r.nextInt(3 + looting))); break;
        }
        if ((attacker != null || m.lastPlayerHurtTicks > 0) && xp > 0) {
            e.spawnXpOrbs(m.x, m.y + 0.4, m.z, xp);
        }
    }

    public static final int END_ENDERMAN_CAP = 16;

    // topY includes plants. Search through them but stop at water, roofs and leaves.
    private static int surfaceGround(Chunk c, int x, int z) {
        int y = c.topY(x, z);
        while (y > Chunk.MIN_Y) {
            int id = c.get(x, y, z);
            if (id != Block.AIR && Block.render[id] != Block.R_CROSS && id != Block.TALL_GRASS && id != Block.SNOW_LAYER) break;
            y--;
        }
        return y;
    }

    // Moonlight contributes to sky light even at midnight. Artificial light is separate.
    private static boolean darkForMonsters(int blockLight, int skyLight) {
        return blockLight == 0 && skyLight <= 7;
    }

    private static boolean crowded(Entities e, int x, int y, int z) {
        int near = 0;
        for (Entities.Mob m : e.mobs) {
            if (!m.alive() || (!m.hostile && m.type != Entities.MOB_ENDERMAN) || Math.abs(y-m.y)>8) continue;
            double dx = x+.5-m.x, dz = z+.5-m.z;
            if (dx*dx+dz*dz < 2.25 || (dx*dx+dz*dz < 24*24 && ++near >= 4)) return true;
        }
        return false;
    }

    private static boolean canSpawnOnGround(World w, int x, int y, int z, int type) {
        if (y <= Chunk.MIN_Y + 2 || y >= Chunk.MAX_Y - 3) return false;
        int ground = w.getBlock(x, y - 1, z);
        if (!Block.solid[ground] || !Block.opaque[ground] || Block.isLiquid(ground)
                || Block.isLeaves(ground) || ground == Block.BEDROCK || ground == Block.GLASS) {
            return false;
        }
        int b0 = w.getBlock(x, y, z);
        int b1 = w.getBlock(x, y + 1, z);
        if (Block.solid[b0] || Block.hasWater(b0) || b0 == Block.LAVA) return false;
        if (Block.solid[b1] || Block.hasWater(b1) || b1 == Block.LAVA) return false;
        if (type == Entities.MOB_ENDERMAN) {
            int b2 = w.getBlock(x, y + 2, z);
            if (Block.solid[b2] || Block.hasWater(b2) || b2 == Block.LAVA) return false;
        }
        if (type == Entities.MOB_SPIDER) {
            int bx1 = w.getBlock(x + 1, y, z), bz1 = w.getBlock(x, y, z + 1), bxz = w.getBlock(x + 1, y, z + 1);
            if (Block.solid[bx1] || Block.hasWater(bx1) || Block.solid[bz1] || Block.hasWater(bz1)
                    || Block.solid[bxz] || Block.hasWater(bxz)) return false;
        }
        return true;
    }

    private static boolean isWaterCreatureType(int t) {
        return t == MobRegistry.SQUID || t == MobRegistry.GLOW_SQUID || t == MobRegistry.DOLPHIN;
    }

    private static boolean isWaterAmbientType(int t) {
        return t == MobRegistry.COD || t == MobRegistry.SALMON || t == MobRegistry.PUFFERFISH || t == MobRegistry.TROPICAL_FISH;
    }

    private static boolean isOceanOrRiverBiome(int b) {
        return b == WorldGen.BIOME_OCEAN || b == WorldGen.BIOME_DEEP_OCEAN || b == WorldGen.BIOME_RIVER
                || b == WorldGen.BIOME_FROZEN_RIVER || (b >= WorldGen.BIOME_FROZEN_OCEAN && b <= WorldGen.BIOME_WARM_OCEAN);
    }

    public static void trySpawnMobs(Entities e, World w, Player p) {
        trySpawnMobs(e, w, p, true);
    }

    public static void trySpawnMobs(Entities e, World w, Player p, boolean spawnCreatures) {
        if (!w.gameRules.doMobSpawning) return;
        Random r = e.rand;
        int surfaceCount = 0;
        final int surfaceLimit = 18;
        int monsters = 0, creatures = 0, ambient = 0, waterCreatures = 0, waterAmbient = 0, endermen = 0;
        for (Entities.Mob m : e.mobs) {
            if (m.type == Entities.MOB_ENDERMAN) endermen++;
            boolean neutralMonster = (m.type == Entities.MOB_ENDERMAN || m.type == Entities.MOB_PIGLIN || m.type == Entities.MOB_ZOMBIFIED_PIGLIN);
            if (m.type == MobRegistry.BAT) ambient++;
            else if (isWaterCreatureType(m.type)) waterCreatures++;
            else if (isWaterAmbientType(m.type)) waterAmbient++;
            else if (m.hostile || neutralMonster) {
                monsters++;
                if (w.dimension == 0 && w.getSkyLight((int)Math.floor(m.x), (int)Math.floor(m.y)+1, (int)Math.floor(m.z)) > 0) surfaceCount++;
            }
            else creatures++;
        }
        final int capMonster = 70;
        final int capCreature = 10;
        final int capAmbient = 15;
        final int capWaterCreature = 5;
        final int capWaterAmbient = 20;

        float sun = w.sunBrightness();
        boolean night = sun < 0.52f;

        for (int attempt = 0; attempt < 2; attempt++) {
            double ang = r.nextDouble() * Math.PI * 2.0;
            double dist = 24.0 + r.nextDouble() * (128.0 - 24.0);
            int sx = (int) Math.floor(p.x + Math.cos(ang) * dist);
            int sz = (int) Math.floor(p.z + Math.sin(ang) * dist);
            if (Math.hypot(sx - w.spawnX, sz - w.spawnZ) < 24.0) continue; // World spawn dead zone
            Chunk c = w.getChunk(sx >> 4, sz >> 4);
            if (c == null) continue;
            int biome = w.getBiome(sx, sz);

            // End spawning
            if (w.dimension == 2) {
                if (Settings.difficulty > 0 && endermen < END_ENDERMAN_CAP) {
                    int gy = c.topY(sx & 15, sz & 15);
                    if (gy > 10 && w.getBlock(sx, gy, sz) == Block.END_STONE
                            && canSpawnOnGround(w, sx, gy + 1, sz, Entities.MOB_ENDERMAN)) {
                        double d3 = Math.sqrt((sx + 0.5 - p.x) * (sx + 0.5 - p.x) + (gy + 1.0 - p.y) * (gy + 1.0 - p.y) + (sz + 0.5 - p.z) * (sz + 0.5 - p.z));
                        if (d3 >= 24.0 && d3 <= 128.0) {
                            e.spawnMob(Entities.MOB_ENDERMAN, w, sx + 0.5, gy + 1.02, sz + 0.5);
                            endermen++;
                        }
                    }
                }
                continue;
            }

            // Nether spawning
            if (w.dimension == 1) {
                if (Settings.difficulty > 0 && monsters < capMonster) {
                    int sy = Math.max(8, Math.min(WorldGen.NETHER_HEIGHT - 8, (int) Math.floor(p.y + (r.nextDouble() - 0.5) * 28.0)));
                    if (canSpawnOnGround(w, sx, sy, sz, Entities.MOB_ZOMBIE)) {
                        double d3 = Math.sqrt((sx + 0.5 - p.x) * (sx + 0.5 - p.x) + (sy - p.y) * (sy - p.y) + (sz + 0.5 - p.z) * (sz + 0.5 - p.z));
                        if (d3 >= 24.0 && d3 <= 128.0) {
                            int type;
                            if (biome == WorldGen.BIOME_CRIMSON_FOREST) {
                                int[] cr = {Entities.MOB_PIGLIN, Entities.MOB_PIGLIN, Entities.MOB_HOGLIN, Entities.MOB_ZOMBIFIED_PIGLIN};
                                type = cr[r.nextInt(cr.length)];
                            } else if (biome == WorldGen.BIOME_WARPED_FOREST) {
                                type = r.nextFloat() < 0.85f ? Entities.MOB_ENDERMAN : Entities.MOB_STRIDER;
                            } else if (biome == WorldGen.BIOME_SOUL_SAND_VALLEY) {
                                int[] ss = {Entities.MOB_SKELETON, Entities.MOB_SKELETON, Entities.MOB_GHAST, Entities.MOB_ENDERMAN};
                                type = ss[r.nextInt(ss.length)];
                            } else if (biome == WorldGen.BIOME_BASALT_DELTAS) {
                                int[] bd = {Entities.MOB_MAGMA_CUBE, Entities.MOB_MAGMA_CUBE, Entities.MOB_GHAST, Entities.MOB_STRIDER};
                                type = bd[r.nextInt(bd.length)];
                            } else {
                                int[] nMobs = {Entities.MOB_ZOMBIFIED_PIGLIN, Entities.MOB_PIGLIN, Entities.MOB_HOGLIN, Entities.MOB_BLAZE, Entities.MOB_MAGMA_CUBE, Entities.MOB_GHAST, Entities.MOB_WITHER_SKELETON, Entities.MOB_STRIDER, Entities.MOB_ENDERMAN};
                                type = nMobs[r.nextInt(nMobs.length)];
                            }
                            if (type == Entities.MOB_STRIDER && creatures >= capCreature) continue;
                            e.spawnMob(type, w, sx + 0.5, sy + 0.05, sz + 0.5);
                            if (type == Entities.MOB_STRIDER) creatures++;
                            else monsters++;
                        }
                    }
                }
                continue;
            }

            // Overworld surface & water
            int sy = surfaceGround(c, sx & 15, sz & 15);
            if (sy <= Chunk.MIN_Y + 4 || sy >= Chunk.MAX_Y - 4) continue;
            int ground = w.getBlock(sx, sy, sz);
            int above = w.getBlock(sx, sy + 1, sz);

            // Water mobs (IN_WATER ONLY in oceans/rivers at Y = 45..62; Drowned only in darkness)
            if (Block.hasWater(above) || Block.hasWater(ground)) {
                int wy = 45 + r.nextInt(Math.max(1, Math.min(62, sy) - 44));
                if (isOceanOrRiverBiome(biome) && w.getBlock(sx, wy, sz) == Block.WATER) {
                    double d3 = Math.sqrt((sx + 0.5 - p.x) * (sx + 0.5 - p.x) + (wy - p.y) * (wy - p.y) + (sz + 0.5 - p.z) * (sz + 0.5 - p.z));
                    if (d3 >= 24.0 && d3 <= 128.0) {
                        if (Settings.difficulty > 0 && monsters < capMonster && darkForMonsters(w.getBlockLight(sx, wy, sz),
                                (int) (w.getSkyLight(sx, wy, sz) * sun)) && r.nextFloat() < 0.08f) {
                            e.spawnMob(MobRegistry.DROWNED, w, sx + 0.5, wy + 0.1, sz + 0.5);
                            monsters++;
                        } else if (waterCreatures < capWaterCreature && r.nextFloat() < 0.30f) {
                            int type = (biome == WorldGen.BIOME_OCEAN || biome == WorldGen.BIOME_DEEP_OCEAN)
                                    ? (r.nextFloat() < 0.30f ? Entities.MOB_DOLPHIN : Entities.MOB_SQUID)
                                    : Entities.MOB_SQUID;
                            e.spawnMob(type, w, sx + 0.5, wy + 0.1, sz + 0.5);
                            waterCreatures++;
                        } else if (waterAmbient < capWaterAmbient) {
                            int type = (biome == WorldGen.BIOME_RIVER || biome == WorldGen.BIOME_FROZEN_RIVER)
                                    ? Entities.MOB_SALMON
                                    : (r.nextFloat() < 0.3f ? Entities.MOB_PUFFERFISH : (r.nextBoolean() ? Entities.MOB_COD : MobRegistry.TROPICAL_FISH));
                            e.spawnMob(type, w, sx + 0.5, wy + 0.1, sz + 0.5);
                            waterAmbient++;
                        }
                    }
                }
                continue;
            }

            // Underground Ambient (Bats, respecting 24-block dead zone)
            double dBat3 = Math.sqrt((sx + 0.5 - p.x) * (sx + 0.5 - p.x) + (sy - 4.5 - p.y) * (sy - 4.5 - p.y) + (sz + 0.5 - p.z) * (sz + 0.5 - p.z));
            if (dBat3 >= 24.0 && sy < 60 && ambient < capAmbient && w.getBlock(sx, sy - 6, sz) == Block.AIR && w.getLight(sx, sy - 5, sz) <= 3) {
                e.spawnMob(MobRegistry.BAT, w, sx + 0.5, sy - 4.5, sz + 0.5);
                ambient++;
            }

            // Pick either surface (sy + 1) or a random underground cave spot in dark areas
            int spawnY = sy + 1;
            int blockLight = w.getBlockLight(sx, spawnY, sz);
            int effSkyLight = (int) Math.floor(w.getSkyLight(sx, spawnY, sz) * sun);
            if (Settings.difficulty > 0 && monsters < capMonster && (!darkForMonsters(blockLight, effSkyLight)
                    || surfaceCount >= surfaceLimit || r.nextFloat() < .9f)) {
                int caveY = Chunk.MIN_Y + 6 + r.nextInt(Math.max(8, sy - Chunk.MIN_Y - 8));
                if (canSpawnOnGround(w, sx, caveY, sz, Entities.MOB_ZOMBIE)
                        && darkForMonsters(w.getBlockLight(sx, caveY, sz), (int) (w.getSkyLight(sx, caveY, sz) * sun))) {
                    spawnY = caveY;
                    blockLight = 0;
                    effSkyLight = (int) (w.getSkyLight(sx, caveY, sz) * sun);
                } else if (darkForMonsters(blockLight,effSkyLight)) continue;
            }

            double d3 = Math.sqrt((sx + 0.5 - p.x) * (sx + 0.5 - p.x) + (spawnY - p.y) * (spawnY - p.y) + (sz + 0.5 - p.z) * (sz + 0.5 - p.z));
            if (d3 < 24.0 || d3 > 128.0) continue;

            // Insomniac Phantom spawns >= 72000 ticks (~1 hr) only under open sky!
            if (night && p.sleeplessTicks >= 72000 && surfaceCount < surfaceLimit && r.nextFloat() < .0005f && Settings.difficulty > 0 && monsters < capMonster
                    && w.getSkyLight((int) Math.floor(p.x), (int) Math.floor(p.y + 1), (int) Math.floor(p.z)) >= 15
                    && w.getSkyLight(sx, sy + 1, sz) >= 15) {
                e.spawnMob(Entities.MOB_PHANTOM, w, sx + 0.5, Math.min(Chunk.MAX_Y - 6, p.y + 18.0), sz + 0.5);
                monsters++; surfaceCount++; continue;
            }

            // MONSTER spawning: never on Mushroom Fields, never in water!
            if (darkForMonsters(blockLight, effSkyLight) && monsters < capMonster && Settings.difficulty > 0
                    && biome != WorldGen.BIOME_MUSHROOM_FIELDS) {
                int type;
                if (biome == WorldGen.BIOME_DESERT && r.nextFloat() < 0.65f) type = Entities.MOB_HUSK;
                else if ((biome == WorldGen.BIOME_TAIGA || biome == WorldGen.BIOME_SNOWY_PLAINS
                        || biome == WorldGen.BIOME_ICE_SPIKES || biome == WorldGen.BIOME_FROZEN_PEAKS) && r.nextFloat() < 0.50f) type = Entities.MOB_STRAY;
                else if ((biome == WorldGen.BIOME_SWAMP || biome == WorldGen.BIOME_MANGROVE_SWAMP) && r.nextFloat() < 0.45f) {
                    type = r.nextBoolean() ? Entities.MOB_SLIME : Entities.MOB_BOGGED;
                } else {
                    // Standard JE weights: Zombie 95, ZombieVillager 5, Skeleton 100, Creeper 100, Spider 100, Enderman 10, Witch 5 (+Slime 100 if Y<40 & Slime Chunk)
                    boolean slimeCh = spawnY < 40 && isSlimeChunk(w.seed, sx >> 4, sz >> 4);
                    int totalW = slimeCh ? 515 : 415;
                    int roll = r.nextInt(totalW);
                    if (roll < 95) type = Entities.MOB_ZOMBIE;
                    else if (roll < 100) type = Entities.MOB_ZOMBIE_VILLAGER;
                    else if (roll < 200) type = Entities.MOB_SKELETON;
                    else if (roll < 300) type = Entities.MOB_CREEPER;
                    else if (roll < 400) type = Entities.MOB_SPIDER;
                    else if (roll < 410) type = Entities.MOB_ENDERMAN;
                    else if (roll < 415) type = Entities.MOB_WITCH;
                    else type = Entities.MOB_SLIME;
                }
                if (!canSpawnOnGround(w, sx, spawnY, sz, type)) continue;
                boolean surface = w.getSkyLight(sx,spawnY+1,sz) > 0;
                if (crowded(e,sx,spawnY,sz) || (surface && surfaceCount >= surfaceLimit)) continue;
                int packSize = type == Entities.MOB_ENDERMAN ? 1 : 1 + r.nextInt(surface ? 2 : 4);
                if (surface) surfaceCount++;
                e.spawnMob(type, w, sx + 0.5, spawnY + 0.02, sz + 0.5);
                monsters++;
                for (int pk = 1; pk < packSize && monsters < capMonster; pk++) {
                    int psx = sx + r.nextInt(11) - 5, psz = sz + r.nextInt(11) - 5;
                    int psy = spawnY;
                    Chunk pc = w.getChunk(psx >> 4, psz >> 4);
                    if (pc == null) continue;
                    if (spawnY >= sy) psy = surfaceGround(pc, psx & 15, psz & 15) + 1;
                    double pd3 = Math.sqrt((psx + 0.5 - p.x) * (psx + 0.5 - p.x) + (psy - p.y) * (psy - p.y) + (psz + 0.5 - p.z) * (psz + 0.5 - p.z));
                    if (pd3 < 24.0 || pd3 > 128.0) continue;
                    boolean exposed = w.getSkyLight(psx,psy+1,psz) > 0;
                    if ((!exposed || surfaceCount < surfaceLimit) && !crowded(e,psx,psy,psz)
                            && canSpawnOnGround(w, psx, psy, psz, type)
                            && darkForMonsters(w.getBlockLight(psx, psy, psz), (int) (w.getSkyLight(psx, psy, psz) * sun))
                            && w.getBiome(psx, psz) != WorldGen.BIOME_MUSHROOM_FIELDS
                            && Math.hypot(psx - w.spawnX, psz - w.spawnZ) >= 24.0) {
                        if (exposed) surfaceCount++;
                        e.spawnMob(type, w, psx + 0.5, psy + 0.02, psz + 0.5);
                        monsters++;
                    }
                }
            } else if (spawnCreatures && creatures < capCreature && spawnY == sy + 1
                    && Math.max(blockLight, effSkyLight) >= 9
                    && (ground == Block.GRASS || ground == Block.SNOWY_GRASS || ground == Block.MYCELIUM || (biome == WorldGen.BIOME_DESERT && ground == Block.SAND))
                    && canSpawnOnGround(w, sx, spawnY, sz, Entities.MOB_COW)) {
                int type;
                if (biome == WorldGen.BIOME_MUSHROOM_FIELDS || ground == Block.MYCELIUM) type = Entities.MOB_MOOSHROOM;
                else if (biome == WorldGen.BIOME_TAIGA || biome == WorldGen.BIOME_OLD_GROWTH_TAIGA) {
                    type = r.nextBoolean() ? Entities.MOB_WOLF : (r.nextBoolean() ? Entities.MOB_FOX : Entities.MOB_RABBIT);
                } else if (biome == WorldGen.BIOME_SNOWY_PLAINS || biome == WorldGen.BIOME_ICE_SPIKES || biome == WorldGen.BIOME_FROZEN_PEAKS) {
                    type = r.nextFloat() < 0.45f ? Entities.MOB_POLAR_BEAR : (r.nextBoolean() ? Entities.MOB_RABBIT : Entities.MOB_FOX);
                } else if (biome == WorldGen.BIOME_MOUNTAINS || biome == WorldGen.BIOME_STONY_PEAKS) type = Entities.MOB_GOAT;
                else if (biome == WorldGen.BIOME_DESERT) type = r.nextBoolean() ? Entities.MOB_RABBIT : Entities.MOB_CAMEL;
                else if (biome == WorldGen.BIOME_JUNGLE) {
                    int[] jMobs = {Entities.MOB_PANDA, Entities.MOB_PARROT, Entities.MOB_OCELOT};
                    type = jMobs[r.nextInt(jMobs.length)];
                } else if (biome == WorldGen.BIOME_SWAMP || biome == WorldGen.BIOME_MANGROVE_SWAMP) type = Entities.MOB_FROG;
                else if (biome == WorldGen.BIOME_SAVANNA) {
                    type = r.nextFloat() < 0.35f ? Entities.MOB_LLAMA : (r.nextFloat() < 0.4f ? Entities.MOB_HORSE : Entities.MOB_ARMADILLO);
                } else if (biome == WorldGen.BIOME_CHERRY_GROVE || biome == WorldGen.BIOME_MEADOW) {
                    type = r.nextFloat() < 0.35f ? Entities.MOB_BEE : (r.nextFloat() < 0.3f ? Entities.MOB_DONKEY : r.nextInt(4));
                } else if ((biome == WorldGen.BIOME_FOREST || biome == WorldGen.BIOME_DARK_FOREST) && r.nextFloat() < 0.2f) type = Entities.MOB_WOLF;
                else if (biome == WorldGen.BIOME_PLAINS && r.nextFloat() < 0.15f) type = Entities.MOB_HORSE;
                else if (biome == WorldGen.BIOME_BADLANDS) type = Entities.MOB_ARMADILLO;
                else type = r.nextInt(4);
                int packSize = 1 + r.nextInt(3);
                e.spawnMob(type, w, sx + 0.5, spawnY + 0.02, sz + 0.5);
                creatures++;
                for (int pk = 1; pk < packSize && creatures < capCreature; pk++) {
                    int psx = sx + r.nextInt(9) - 4, psz = sz + r.nextInt(9) - 4;
                    Chunk pc = w.getChunk(psx >> 4, psz >> 4);
                    if (pc == null) continue;
                    int psy = pc.topY(psx & 15, psz & 15);
                    int pg = w.getBlock(psx, psy, psz);
                    double pd3 = Math.sqrt((psx + 0.5 - p.x) * (psx + 0.5 - p.x) + (psy + 1.0 - p.y) * (psy + 1.0 - p.y) + (psz + 0.5 - p.z) * (psz + 0.5 - p.z));
                    if (pd3 >= 24.0 && pd3 <= 128.0 && (pg == Block.GRASS || pg == Block.SNOWY_GRASS)
                            && canSpawnOnGround(w, psx, psy + 1, psz, type)) {
                        e.spawnMob(type, w, psx + 0.5, psy + 1.02, psz + 0.5);
                        creatures++;
                    }
                }
            }
        }
    }

    /** Standard vanilla-formula slime chunk predicate (1 in 10 chunks). */
    public static boolean isSlimeChunk(long seed, int cx, int cz) {
        java.util.Random r = new java.util.Random(
                seed + (long) (cx * cx * 0x4c1906) + (long) (cx * 0x5ac0db)
                     + (long) (cz * cz) * 0x4307a7L + (long) (cz * 0x5f24f) ^ 0x3ad8025fL);
        return r.nextInt(10) == 0;
    }

    /** Finds nearest Villager, Wandering Trader, or Iron Golem for illager hostility. */
    private static Entities.Mob nearestRaidTarget(Entities e, Entities.Mob m, double maxDist) {
        Entities.Mob best = null;
        double bestD = maxDist;
        for (int i = 0; i < e.mobs.size(); i++) {
            Entities.Mob o = e.mobs.get(i);
            if (!o.alive() || o == m) continue;
            if (o.type == Entities.MOB_VILLAGER || o.type == Entities.MOB_WANDERING_TRADER || o.type == Entities.MOB_IRON_GOLEM) {
                double d = Math.hypot(o.x - m.x, o.z - m.z);
                if (d < bestD && Math.abs(o.y - m.y) < 10.0) {
                    bestD = d;
                    best = o;
                }
            }
        }
        return best;
    }
}
