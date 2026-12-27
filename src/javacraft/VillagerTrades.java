package javacraft;

import java.util.*;

/**
 * Full Minecraft Java Edition 1.21.1 Villager Profession, Leveling & Trading Registry:
 * - 9 professions mapped to their exact workstations (Farmer..Mason) + Unemployed & Nitwit
 * - 5 biome outfits (Plains, Desert, Taiga, Snow, Savanna)
 * - 5 tiers: Novice (0 XP), Apprentice (10), Journeyman (70), Expert (150), Master (250)
 * - 2 random offers unlocked per tier, maxUses 12-16, daytime restock (2x/day), permanent curing discount!
 */
public final class VillagerTrades {
    public static final int PROF_NONE = 0, PROF_NITWIT = 1, PROF_FARMER = 2, PROF_LIBRARIAN = 3,
            PROF_ARMORER = 4, PROF_WEAPONSMITH = 5, PROF_TOOLSMITH = 6, PROF_FLETCHER = 7,
            PROF_BUTCHER = 8, PROF_CLERIC = 9, PROF_MASON = 10, PROF_FISHERMAN = 11,
            PROF_SHEPHERD = 12, PROF_CARTOGRAPHER = 13, PROF_LEATHERWORKER = 14;

    public static final String[] PROF_NAMES = {
            "Безработный", "Нищеброд", "Фермер", "Библиотекарь", "Бронник",
            "Оружейник", "Инструментальщик", "Лучник", "Мясник", "Священник", "Каменщик", "Рыбак",
            "Пастух", "Картограф", "Кожевник"
    };
    public static final String[] PROF_KEYS = {
            null, "nitwit", "farmer", "librarian", "armorer",
            "weaponsmith", "toolsmith", "fletcher", "butcher", "cleric", "mason", "fisherman",
            "shepherd", "cartographer", "leatherworker"
    };

    public static final int BIOME_PLAINS = 0, BIOME_DESERT = 1, BIOME_TAIGA = 2, BIOME_SNOW = 3,
            BIOME_SAVANNA = 4, BIOME_SWAMP = 5, BIOME_JUNGLE = 6;
    public static final String[] BIOME_KEYS = {"plains", "desert", "taiga", "snow", "savanna", "swamp", "jungle"};

    public static final int[] LEVEL_XP = {0, 10, 70, 150, 250};
    public static final String[] LEVEL_NAMES = {"Новичок", "Подмастерье", "Ремесленник", "Эксперт", "Мастер"};
    public static final String[] LEVEL_KEYS = {"stone", "iron", "gold", "emerald", "diamond"};

    public static final String[] ENCHANT_NAMES = {
            "Починка", "Острота IV", "Защита IV", "Эффективность IV", "Прочность III",
            "Удача III", "Шёлковое касание", "Сила IV", "Добыча III", "Невесомость IV"
    };
    public static final String[] ENCHANT_KEYS = {
            "mending", "sharpness", "protection", "efficiency", "unbreaking",
            "fortune", "silk_touch", "power", "looting", "feather_falling"
    };
    public static final int[] ENCHANT_LVLS = {1, 4, 4, 4, 3, 3, 1, 4, 3, 4};

    public static final class TradeOffer {
        public final int buyAId, buyACount;
        public final int buyBId, buyBCount;
        public final int sellId, sellCount;
        public final String sellLabel; // Custom label for enchanted books/gear
        public String enchantKey;
        public int enchantLvl;
        public final int maxUses, xpReward;
        public int uses;

        public TradeOffer(int buyAId, int buyACount, int buyBId, int buyBCount,
                          int sellId, int sellCount, int maxUses, int xpReward, String sellLabel) {
            this.buyAId = buyAId; this.buyACount = buyACount;
            this.buyBId = buyBId; this.buyBCount = buyBCount;
            this.sellId = sellId; this.sellCount = sellCount;
            this.maxUses = maxUses; this.xpReward = xpReward;
            this.sellLabel = sellLabel;
        }

        public TradeOffer withEnchant(String key, int lvl) {
            this.enchantKey = key;
            this.enchantLvl = lvl;
            return this;
        }

        public int effectiveBuyACount(boolean curedDiscount) {
            if (!curedDiscount) return buyACount;
            int disc = (buyAId == Item.EMERALD) ? Math.max(1, buyACount / 2) : Math.max(2, buyACount / 3);
            return Math.max(1, buyACount - disc);
        }

        public boolean outOfStock() { return uses >= maxUses; }
    }

    public static int professionForBlock(int blockId) {
        switch (blockId) {
            case Block.COMPOSTER: return PROF_FARMER;
            case Block.LECTERN: return PROF_LIBRARIAN;
            case Block.BLAST_FURNACE: return PROF_ARMORER;
            case Block.GRINDSTONE: return PROF_WEAPONSMITH;
            case Block.SMITHING_TABLE: return PROF_TOOLSMITH;
            case Block.FLETCHING_TABLE: return PROF_FLETCHER;
            case Block.SMOKER: return PROF_BUTCHER;
            case Block.BREWING_STAND: return PROF_CLERIC;
            case Block.STONECUTTER: return PROF_MASON;
            case Block.BARREL: return PROF_FISHERMAN;
            case Block.LOOM: return PROF_SHEPHERD;
            case Block.CARTOGRAPHY_TABLE: return PROF_CARTOGRAPHER;
            case Block.CAULDRON: return PROF_LEATHERWORKER;
            default: return PROF_NONE;
        }
    }

    public static int biomeOutfitFromWorldBiome(int worldBiome) {
        switch (worldBiome) {
            case WorldGen.BIOME_DESERT:
            case WorldGen.BIOME_BADLANDS:
            case WorldGen.BIOME_ERODED_BADLANDS:
            case WorldGen.BIOME_WOODED_BADLANDS:
                return BIOME_DESERT;
            case WorldGen.BIOME_TAIGA:
            case WorldGen.BIOME_OLD_GROWTH_TAIGA:
            case WorldGen.BIOME_MOUNTAINS:
            case WorldGen.BIOME_STONY_PEAKS:
            case WorldGen.BIOME_WINDSWEPT_HILLS:
            case WorldGen.BIOME_STONY_SHORE:
                return BIOME_TAIGA;
            case WorldGen.BIOME_SNOWY_PLAINS:
            case WorldGen.BIOME_SNOWY_TAIGA:
            case WorldGen.BIOME_ICE_SPIKES:
            case WorldGen.BIOME_FROZEN_PEAKS:
            case WorldGen.BIOME_SNOWY_SLOPES:
            case WorldGen.BIOME_GROVE:
            case WorldGen.BIOME_JAGGED_PEAKS:
            case WorldGen.BIOME_SNOWY_BEACH:
            case WorldGen.BIOME_FROZEN_OCEAN:
            case WorldGen.BIOME_DEEP_FROZEN_OCEAN:
            case WorldGen.BIOME_FROZEN_RIVER:
                return BIOME_SNOW;
            case WorldGen.BIOME_SAVANNA:
            case WorldGen.BIOME_WINDSWEPT_SAVANNA:
                return BIOME_SAVANNA;
            case WorldGen.BIOME_SWAMP:
            case WorldGen.BIOME_MANGROVE_SWAMP:
                return BIOME_SWAMP;
            case WorldGen.BIOME_JUNGLE:
            case WorldGen.BIOME_SPARSE_JUNGLE:
            case WorldGen.BIOME_BAMBOO_JUNGLE:
                return BIOME_JUNGLE;
            default:
                return BIOME_PLAINS;
        }
    }

    public static int levelForXp(int xp) {
        int lvl = 1;
        for (int i = 1; i < LEVEL_XP.length; i++) if (xp >= LEVEL_XP[i]) lvl = i + 1;
        return lvl;
    }

    private static TradeOffer o(int aId, int aCnt, int sId, int sCnt, int max, int xp) {
        return new TradeOffer(aId, aCnt, 0, 0, sId, sCnt, max, xp, null);
    }

    private static TradeOffer o2(int aId, int aCnt, int bId, int bCnt, int sId, int sCnt, int max, int xp, String lbl) {
        return new TradeOffer(aId, aCnt, bId, bCnt, sId, sCnt, max, xp, lbl);
    }

    private static TradeOffer withRollEnchant(Random r, TradeOffer offer) {
        java.util.List<Enchantments.Roll> rolls = Enchantments.rollEnchantments(r, offer.sellId, 5 + r.nextInt(15));
        if (!rolls.isEmpty()) {
            Enchantments.Roll first = rolls.get(0);
            offer.withEnchant(first.id, first.level);
        } else {
            offer.withEnchant("unbreaking", 1 + r.nextInt(2));
        }
        return offer;
    }

    private static TradeOffer enchBook(Random r, int xp) {
        int idx = r.nextInt(ENCHANT_NAMES.length);
        int cost = 5 + r.nextInt(38);
        return o2(Item.EMERALD, cost, Item.BOOK, 1, Item.ENCHANTED_BOOK, 1, 12, xp, "Книга: " + ENCHANT_NAMES[idx])
                .withEnchant(ENCHANT_KEYS[idx], ENCHANT_LVLS[idx]);
    }

    /** Append 2 randomized offers from the given profession + level (1..5) pool. */
    public static void unlockTierOffers(List<TradeOffer> out, int prof, int tier, Random r) {
        List<TradeOffer> pool = buildPool(prof, tier, r);
        Collections.shuffle(pool, r);
        int added = 0;
        for (TradeOffer cand : pool) {
            boolean dup = false;
            for (TradeOffer ex : out) {
                if (ex.buyAId == cand.buyAId && ex.sellId == cand.sellId && Objects.equals(ex.sellLabel, cand.sellLabel)) {
                    dup = true; break;
                }
            }
            if (!dup) {
                out.add(cand);
                if (++added >= 2) break;
            }
        }
    }

    private static List<TradeOffer> buildPool(int prof, int tier, Random r) {
        List<TradeOffer> p = new ArrayList<>();
        int E = Item.EMERALD;
        switch (prof) {
            case PROF_FARMER:
                if (tier == 1) {
                    p.add(o(Item.WHEAT, 20, E, 1, 16, 2));
                    p.add(o(Item.POTATO, 26, E, 1, 16, 2));
                    p.add(o(Item.CARROT, 22, E, 1, 16, 2));
                    p.add(o(Item.BEETROOT, 15, E, 1, 16, 2));
                    p.add(o(E, 1, Item.BREAD, 6, 16, 1));
                } else if (tier == 2) {
                    p.add(o(Block.PUMPKIN, 6, E, 1, 12, 10));
                    p.add(o(E, 1, Item.PUMPKIN_PIE, 4, 12, 5));
                    p.add(o(E, 1, Item.APPLE, 4, 16, 5));
                } else if (tier == 3) {
                    p.add(o(E, 3, Item.COOKIE, 18, 12, 10));
                    p.add(o(Item.MELON_SLICE, 16, E, 1, 12, 15));
                } else if (tier == 4) {
                    p.add(o(E, 1, Item.CAKE, 1, 12, 15));
                    p.add(o(E, 1, Item.SUSPICIOUS_STEW, 1, 12, 15));
                } else {
                    p.add(o(E, 3, Item.GOLDEN_CARROT, 3, 12, 30));
                    p.add(o(E, 4, Item.MELON_SLICE, 6, 12, 30));
                }
                break;

            case PROF_LIBRARIAN:
                if (tier == 1) {
                    p.add(o(Item.PAPER, 24, E, 1, 16, 2));
                    p.add(enchBook(r, 1));
                    p.add(o(E, 9, Block.BOOKSHELF, 1, 12, 1));
                } else if (tier == 2) {
                    p.add(o(Item.BOOK, 4, E, 1, 12, 10));
                    p.add(enchBook(r, 5));
                    p.add(o(E, 1, Block.LANTERN, 1, 12, 5));
                } else if (tier == 3) {
                    p.add(o(Item.LAPIS, 5, E, 1, 12, 20));
                    p.add(enchBook(r, 10));
                    p.add(o(E, 1, Block.GLASS, 4, 12, 10));
                } else if (tier == 4) {
                    p.add(o(E, 5, Item.COMPASS, 1, 12, 15));
                    p.add(enchBook(r, 15));
                } else {
                    p.add(o(E, 20, Item.NAME_TAG, 1, 12, 30));
                    p.add(enchBook(r, 30));
                }
                break;

            case PROF_ARMORER:
                if (tier == 1) {
                    p.add(o(Item.COAL, 15, E, 1, 16, 2));
                    p.add(o(E, 5, Item.armor(2, Item.AS_HELMET), 1, 12, 1));
                    p.add(o(E, 9, Item.armor(2, Item.AS_CHEST), 1, 12, 1));
                    p.add(o(E, 7, Item.armor(2, Item.AS_LEGS), 1, 12, 1));
                    p.add(o(E, 4, Item.armor(2, Item.AS_BOOTS), 1, 12, 1));
                } else if (tier == 2) {
                    p.add(o(Item.IRON_INGOT, 4, E, 1, 12, 10));
                    p.add(o(E, 36, Block.BELL, 1, 12, 5));
                    p.add(o(E, 3, Item.armor(1, Item.AS_LEGS), 1, 12, 5));
                } else if (tier == 3) {
                    p.add(o(Item.LAVA_BUCKET, 1, E, 1, 12, 20));
                    p.add(o(Item.DIAMOND, 1, E, 1, 12, 20));
                    p.add(o(E, 4, Item.armor(1, Item.AS_CHEST), 1, 12, 10));
                } else if (tier == 4) {
                    p.add(withRollEnchant(r, o2(E, 13 + r.nextInt(9), 0, 0, Item.armor(4, Item.AS_LEGS), 1, 12, 15, "Зач. алмазные поножи")));
                    p.add(withRollEnchant(r, o2(E, 13 + r.nextInt(7), 0, 0, Item.armor(4, Item.AS_BOOTS), 1, 12, 15, "Зач. алмазные ботинки")));
                } else {
                    p.add(withRollEnchant(r, o2(E, 16 + r.nextInt(12), 0, 0, Item.armor(4, Item.AS_HELMET), 1, 12, 30, "Зач. алмазный шлем")));
                    p.add(withRollEnchant(r, o2(E, 21 + r.nextInt(15), 0, 0, Item.armor(4, Item.AS_CHEST), 1, 12, 30, "Зач. алмазный нагрудник")));
                }
                break;

            case PROF_WEAPONSMITH:
                if (tier == 1) {
                    p.add(o(Item.COAL, 15, E, 1, 16, 2));
                    p.add(o(E, 3, Item.tool(2, Item.TT_AXE), 1, 12, 1));
                    p.add(o(E, 7, Item.tool(2, Item.TT_SWORD), 1, 12, 1));
                } else if (tier == 2) {
                    p.add(o(Item.IRON_INGOT, 4, E, 1, 12, 10));
                    p.add(o(E, 36, Block.BELL, 1, 12, 5));
                } else if (tier == 3) {
                    p.add(o(Item.FLINT, 24, E, 1, 12, 20));
                    p.add(o(E, 8, Item.tool(2, Item.TT_SWORD), 1, 12, 10));
                } else if (tier == 4) {
                    p.add(o(Item.DIAMOND, 1, E, 1, 12, 30));
                    p.add(withRollEnchant(r, o2(E, 12 + r.nextInt(10), 0, 0, Item.tool(4, Item.TT_AXE), 1, 12, 15, "Зач. алмазный топор")));
                } else {
                    p.add(withRollEnchant(r, o2(E, 13 + r.nextInt(13), 0, 0, Item.tool(4, Item.TT_SWORD), 1, 12, 30, "Зач. алмазный меч")));
                    p.add(withRollEnchant(r, o2(E, 15 + r.nextInt(10), 0, 0, Item.tool(4, Item.TT_AXE), 1, 12, 30, "Зач. алмазный топор")));
                }
                break;

            case PROF_TOOLSMITH:
                if (tier == 1) {
                    p.add(o(Item.COAL, 15, E, 1, 16, 2));
                    p.add(o(E, 1, Item.tool(1, Item.TT_PICK), 1, 12, 1));
                    p.add(o(E, 1, Item.tool(1, Item.TT_AXE), 1, 12, 1));
                    p.add(o(E, 1, Item.tool(1, Item.TT_SHOVEL), 1, 12, 1));
                } else if (tier == 2) {
                    p.add(o(Item.IRON_INGOT, 4, E, 1, 12, 10));
                    p.add(o(E, 36, Block.BELL, 1, 12, 5));
                } else if (tier == 3) {
                    p.add(o(Item.FLINT, 30, E, 1, 12, 20));
                    p.add(o(E, 6, Item.tool(2, Item.TT_PICK), 1, 12, 10));
                    p.add(o(E, 6, Item.tool(2, Item.TT_AXE), 1, 12, 10));
                } else if (tier == 4) {
                    p.add(o(Item.DIAMOND, 1, E, 1, 12, 30));
                    p.add(withRollEnchant(r, o2(E, 12 + r.nextInt(10), 0, 0, Item.tool(4, Item.TT_AXE), 1, 12, 15, "Зач. алмазный топор")));
                    p.add(withRollEnchant(r, o2(E, 10 + r.nextInt(8), 0, 0, Item.tool(4, Item.TT_SHOVEL), 1, 12, 15, "Зач. алмазная лопата")));
                } else {
                    p.add(withRollEnchant(r, o2(E, 13 + r.nextInt(13), 0, 0, Item.tool(4, Item.TT_PICK), 1, 12, 30, "Зач. алмазная кирка")));
                    p.add(withRollEnchant(r, o2(E, 11 + r.nextInt(10), 0, 0, Item.tool(4, Item.TT_SHOVEL), 1, 12, 30, "Зач. алмазная лопата")));
                }
                break;

            case PROF_FLETCHER:
                if (tier == 1) {
                    p.add(o(Item.STICK, 32, E, 1, 16, 2));
                    p.add(o(E, 1, Item.ARROW, 16, 12, 1));
                    p.add(o2(E, 1, Block.GRAVEL, 10, Item.FLINT, 10, 12, 1, null));
                } else if (tier == 2) {
                    p.add(o(Item.FLINT, 26, E, 1, 12, 10));
                    p.add(o(E, 2, Item.BOW, 1, 12, 5));
                } else if (tier == 3) {
                    p.add(o(Item.STRING, 14, E, 1, 16, 20));
                    p.add(o(E, 3, Item.CROSSBOW, 1, 12, 10));
                } else if (tier == 4) {
                    p.add(o(Item.FEATHER, 24, E, 1, 16, 30));
                    p.add(withRollEnchant(r, o2(E, 7 + r.nextInt(8), 0, 0, Item.BOW, 1, 12, 15, "Зач. лук")));
                } else {
                    p.add(withRollEnchant(r, o2(E, 8 + r.nextInt(10), 0, 0, Item.CROSSBOW, 1, 12, 30, "Зач. арбалет")));
                    p.add(o(E, 2, Item.ARROW, 32, 12, 30));
                }
                break;

            case PROF_BUTCHER:
                if (tier == 1) {
                    p.add(o(Item.CHICKEN, 14, E, 1, 16, 2));
                    p.add(o(Item.PORKCHOP, 7, E, 1, 16, 2));
                    p.add(o(Item.RABBIT, 4, E, 1, 16, 2));
                    p.add(o(E, 1, Item.RABBIT_STEW, 1, 12, 1));
                } else if (tier == 2) {
                    p.add(o(Item.COAL, 15, E, 1, 16, 2));
                    p.add(o(E, 1, Item.COOKED_PORKCHOP, 5, 16, 5));
                    p.add(o(E, 1, Item.COOKED_CHICKEN, 8, 16, 5));
                } else if (tier == 3) {
                    p.add(o(Item.MUTTON, 7, E, 1, 16, 20));
                    p.add(o(Item.BEEF, 10, E, 1, 16, 20));
                } else if (tier == 4) {
                    p.add(o(Item.DRIED_KELP, 10, E, 1, 12, 30));
                    p.add(o(E, 1, Item.COOKED_BEEF, 4, 16, 15));
                } else {
                    p.add(o(Item.SWEET_BERRIES, 10, E, 1, 12, 30));
                    p.add(o(E, 1, Item.COOKED_MUTTON, 6, 16, 30));
                }
                break;

            case PROF_CLERIC:
                if (tier == 1) {
                    p.add(o(Item.ROTTEN_FLESH, 32, E, 1, 16, 2));
                    p.add(o(E, 1, Item.REDSTONE, 2, 12, 1));
                } else if (tier == 2) {
                    p.add(o(Item.GOLD_INGOT, 3, E, 1, 12, 10));
                    p.add(o(E, 1, Item.LAPIS, 1, 12, 5));
                } else if (tier == 3) {
                    p.add(o(Item.SPIDER_EYE, 8, E, 1, 12, 20));
                    p.add(o(E, 4, Block.GLOWSTONE, 1, 12, 10));
                } else if (tier == 4) {
                    p.add(o(Item.GLASS_BOTTLE, 9, E, 1, 12, 30));
                    p.add(o(E, 5, Item.ENDER_PEARL, 1, 12, 15));
                } else {
                    p.add(o(E, 3, Item.EXPERIENCE_BOTTLE, 1, 12, 30));
                    p.add(o(E, 4, Item.SPLASH_POTION_WEAKNESS, 1, 12, 30));
                }
                break;

            case PROF_MASON:
                if (tier == 1) {
                    p.add(o(Item.CLAY_BALL, 10, E, 1, 16, 2));
                    p.add(o(E, 1, Item.BRICK, 10, 16, 1));
                } else if (tier == 2) {
                    p.add(o(Block.STONE, 20, E, 1, 16, 10));
                    p.add(o(E, 1, Block.CHISELED_STONE_BRICKS, 4, 16, 5));
                } else if (tier == 3) {
                    p.add(o(Block.COBBLESTONE, 16, E, 1, 16, 20));
                    p.add(o(E, 1, Block.STONE_BRICKS, 8, 16, 10));
                } else if (tier == 4) {
                    p.add(o(Item.QUARTZ, 12, E, 1, 12, 30));
                    p.add(o(E, 1, Block.TERRACOTTA, 4, 12, 15));
                } else {
                    p.add(o(E, 1, Block.QUARTZ_BLOCK, 1, 12, 30));
                    p.add(o(E, 1, Block.SANDSTONE, 8, 12, 30));
                }
                break;

            case PROF_FISHERMAN:
                if (tier == 1) {
                    p.add(o(Item.STRING, 20, E, 1, 16, 2));
                    p.add(o(Item.COAL, 10, E, 1, 16, 2));
                    p.add(o2(E, 1, Item.COD, 6, Item.COOKED_COD, 6, 16, 1, null));
                    p.add(o(E, 3, Item.COD_BUCKET, 1, 16, 1));
                } else if (tier == 2) {
                    p.add(o(Item.COD, 15, E, 1, 16, 10));
                    p.add(o2(E, 1, Item.SALMON, 6, Item.COOKED_SALMON, 6, 16, 5, null));
                    p.add(o(E, 2, Block.CAMPFIRE, 1, 12, 5));
                } else if (tier == 3) {
                    p.add(o(Item.SALMON, 13, E, 1, 16, 20));
                    p.add(withRollEnchant(r, o2(E, 7 + r.nextInt(15), 0, 0, Item.FISHING_ROD, 1, 3, 10, "Зач. удочка")));
                } else if (tier == 4) {
                    p.add(o(Item.TROPICAL_FISH, 6, E, 1, 12, 30));
                    p.add(o(E, 4, Item.PUFFERFISH_BUCKET, 1, 12, 15));
                } else {
                    p.add(o(Item.PUFFERFISH, 4, E, 1, 12, 30));
                    p.add(o(Item.INK_SAC, 12, E, 1, 12, 30));
                }
                break;

            case PROF_SHEPHERD:
                if (tier == 1) {
                    p.add(o(Block.WOOL, 18, E, 1, 16, 2));
                    p.add(o(Block.WOOL_BY_COLOR[15], 18, E, 1, 16, 2));
                    p.add(o(E, 2, Item.SHEARS, 1, 12, 1));
                } else if (tier == 2) {
                    p.add(o(Item.WHITE_DYE, 12, E, 1, 16, 10));
                    p.add(o(E, 1, Block.WOOL_BY_COLOR[r.nextInt(16)], 1, 16, 5));
                    p.add(o(E, 1, Block.CARPET_BY_COLOR[r.nextInt(16)], 4, 16, 5));
                } else if (tier == 3) {
                    p.add(o(Item.RED_DYE, 12, E, 1, 16, 20));
                    p.add(o(E, 3, Block.BED_BY_COLOR[r.nextInt(16)], 1, 12, 10));
                } else if (tier == 4) {
                    p.add(o(Item.BLUE_DYE, 12, E, 1, 16, 30));
                    p.add(o(Item.YELLOW_DYE, 12, E, 1, 16, 30));
                } else {
                    p.add(o(E, 2, Item.PAINTING, 3, 12, 30));
                    p.add(o(E, 3, Block.BED_BY_COLOR[14], 1, 12, 30));
                }
                break;

            case PROF_CARTOGRAPHER:
                if (tier == 1) {
                    p.add(o(Item.PAPER, 24, E, 1, 16, 2));
                    p.add(o(E, 7, Item.EMPTY_MAP, 1, 12, 1));
                } else if (tier == 2) {
                    p.add(o(Block.GLASS_PANE, 11, E, 1, 16, 10));
                    p.add(o2(E, 13, Item.COMPASS, 1, Item.FILLED_MAP, 1, 12, 5, "Карта океана"));
                } else if (tier == 3) {
                    p.add(o(Item.COMPASS, 1, E, 1, 12, 20));
                    p.add(o2(E, 14, Item.COMPASS, 1, Item.FILLED_MAP, 1, 12, 10, "Карта особняка"));
                } else if (tier == 4) {
                    p.add(o(E, 7, Item.ITEM_FRAME, 1, 12, 15));
                    p.add(o(E, 3, Block.WHITE_CARPET, 1, 12, 15));
                } else {
                    p.add(o(E, 8, Item.SPYGLASS, 1, 12, 30));
                    p.add(o(E, 6, Item.COAST_TRIM, 1, 12, 30));
                }
                break;

            case PROF_LEATHERWORKER:
                if (tier == 1) {
                    p.add(o(Item.LEATHER, 6, E, 1, 16, 2));
                    p.add(o(E, 3, Item.armor(0, Item.AS_LEGS), 1, 12, 1));
                    p.add(o(E, 7, Item.armor(0, Item.AS_CHEST), 1, 12, 1));
                } else if (tier == 2) {
                    p.add(o(Item.FLINT, 26, E, 1, 12, 10));
                    p.add(o(E, 5, Item.armor(0, Item.AS_HELMET), 1, 12, 5));
                    p.add(o(E, 4, Item.armor(0, Item.AS_BOOTS), 1, 12, 5));
                } else if (tier == 3) {
                    p.add(o(Item.RABBIT_HIDE, 9, E, 1, 12, 20));
                    p.add(o(E, 7, Item.armor(0, Item.AS_CHEST), 1, 12, 10));
                } else if (tier == 4) {
                    p.add(o(Item.TURTLE_SCUTE, 4, E, 1, 12, 30));
                    p.add(o(E, 6, Item.LEATHER_HORSE_ARMOR, 1, 12, 15));
                } else {
                    p.add(o(E, 6, Item.SADDLE, 1, 12, 30));
                    p.add(o(E, 5, Item.BUNDLE, 1, 12, 30));
                }
                break;
        }
        return p;
    }
}
