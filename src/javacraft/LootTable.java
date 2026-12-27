package javacraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Weighted, shuffled 1.21.1 chest LootTable engine covering all Overworld, Nether & End structures.
 */
public final class LootTable {
    public static final class LootEntry {
        public final int itemId, minCount, maxCount, weight;

        public LootEntry(int itemId, int minCount, int maxCount, int weight) {
            this.itemId = itemId;
            this.minCount = minCount;
            this.maxCount = maxCount;
            this.weight = weight;
        }
    }

    public static final class LootPool {
        public final int minRolls, maxRolls;
        public final LootEntry[] entries;
        public final int totalWeight;

        public LootPool(int minRolls, int maxRolls, LootEntry... entries) {
            this.minRolls = minRolls;
            this.maxRolls = maxRolls;
            this.entries = entries;
            int w = 0;
            for (LootEntry e : entries) w += Math.max(1, e.weight);
            this.totalWeight = Math.max(1, w);
        }

        public void roll(Random r, List<Item.Stack> out) {
            int rolls = minRolls + (maxRolls > minRolls ? r.nextInt(maxRolls - minRolls + 1) : 0);
            for (int i = 0; i < rolls; i++) {
                int target = r.nextInt(totalWeight), acc = 0;
                LootEntry picked = entries[0];
                for (LootEntry e : entries) {
                    acc += Math.max(1, e.weight);
                    if (target < acc) { picked = e; break; }
                }
                if (!Item.exists[picked.itemId]) continue;
                int count = picked.minCount + (picked.maxCount > picked.minCount ? r.nextInt(picked.maxCount - picked.minCount + 1) : 0);
                int maxSt = Math.max(1, Item.maxStack[picked.itemId]);
                while (count > 0) {
                    int take = Math.min(maxSt, count);
                    Item.Stack st = new Item.Stack(picked.itemId, take);
                    if (picked.itemId == Item.ENCHANTED_BOOK) {
                        for (Enchantments.Roll rl : Enchantments.rollEnchantments(r, Item.BOOK, 18 + r.nextInt(13))) {
                            st.setEnchant(rl.id, rl.level);
                        }
                        if (!st.hasEnchants()) st.setEnchant("unbreaking", 2);
                    }
                    out.add(st);
                    count -= take;
                }
            }
        }
    }

    private final LootPool[] pools;

    public LootTable(LootPool... pools) {
        this.pools = pools;
    }

    public List<Item.Stack> generate(Random r) {
        List<Item.Stack> out = new ArrayList<>();
        for (LootPool pool : pools) pool.roll(r, out);
        return out;
    }

    private static final LootTable TABLE_DEFAULT = new LootTable(
            new LootPool(3, 6,
                    new LootEntry(Item.IRON_INGOT, 1, 5, 10),
                    new LootEntry(Item.BREAD, 1, 3, 12),
                    new LootEntry(Item.APPLE, 1, 3, 10),
                    new LootEntry(Item.EMERALD, 1, 4, 5),
                    new LootEntry(Block.OBSIDIAN, 2, 5, 4),
                    new LootEntry(Item.GOLD_INGOT, 1, 3, 6),
                    new LootEntry(Item.tool(2, Item.TT_PICK), 1, 1, 3),
                    new LootEntry(Item.armor(2, Item.AS_CHEST), 1, 1, 3),
                    new LootEntry(Item.SADDLE, 1, 1, 3))
    );

    private static final LootTable TABLE_PYRAMID = new LootTable(
            new LootPool(2, 4,
                    new LootEntry(Item.DIAMOND, 1, 3, 5),
                    new LootEntry(Item.IRON_INGOT, 1, 5, 15),
                    new LootEntry(Item.GOLD_INGOT, 2, 7, 15),
                    new LootEntry(Item.EMERALD, 1, 3, 12),
                    new LootEntry(Item.GOLDEN_APPLE, 1, 1, 10),
                    new LootEntry(Item.ENCHANTED_GOLDEN_APPLE, 1, 1, 2),
                    new LootEntry(Item.IRON_HORSE_ARMOR, 1, 1, 6),
                    new LootEntry(Item.GOLDEN_HORSE_ARMOR, 1, 1, 4),
                    new LootEntry(Item.SADDLE, 1, 1, 8)),
            new LootPool(3, 4,
                    new LootEntry(Item.BONE, 2, 6, 10),
                    new LootEntry(Item.ROTTEN_FLESH, 3, 7, 10),
                    new LootEntry(Item.GUNPOWDER, 2, 6, 10),
                    new LootEntry(Block.TNT, 1, 3, 8))
    );

    private static final LootTable TABLE_IGLOO = new LootTable(
            new LootPool(1, 1, new LootEntry(Item.GOLDEN_APPLE, 1, 1, 1)),
            new LootPool(2, 5,
                    new LootEntry(Item.APPLE, 1, 3, 15),
                    new LootEntry(Item.COAL, 1, 4, 15),
                    new LootEntry(Item.GOLD_NUGGET, 2, 6, 10),
                    new LootEntry(Item.EMERALD, 1, 2, 4),
                    new LootEntry(Item.tool(1, Item.TT_AXE), 1, 1, 4))
    );

    private static final LootTable TABLE_RUINED_PORTAL = new LootTable(
            new LootPool(4, 7,
                    new LootEntry(Block.OBSIDIAN, 1, 3, 14),
                    new LootEntry(Item.FLINT_AND_STEEL, 1, 1, 10),
                    new LootEntry(Item.GOLD_INGOT, 2, 6, 14),
                    new LootEntry(Item.GOLD_NUGGET, 4, 12, 16),
                    new LootEntry(Item.FIRE_CHARGE, 1, 2, 12),
                    new LootEntry(Item.GOLDEN_APPLE, 1, 1, 6),
                    new LootEntry(Item.GOLDEN_CARROT, 2, 6, 8),
                    new LootEntry(Item.armor(3, Item.AS_HELMET), 1, 1, 6),
                    new LootEntry(Item.tool(3, Item.TT_SWORD), 1, 1, 6))
    );

    private static final LootTable TABLE_SHIPWRECK = new LootTable(
            new LootPool(3, 6,
                    new LootEntry(Item.IRON_INGOT, 1, 5, 16),
                    new LootEntry(Item.GOLD_INGOT, 1, 4, 10),
                    new LootEntry(Item.GOLD_NUGGET, 2, 9, 14),
                    new LootEntry(Item.EMERALD, 1, 4, 12),
                    new LootEntry(Item.LAPIS, 2, 8, 12),
                    new LootEntry(Item.DIAMOND, 1, 2, 4),
                    new LootEntry(Item.EXPERIENCE_BOTTLE, 1, 2, 6)),
            new LootPool(2, 4,
                    new LootEntry(Item.PAPER, 2, 6, 12),
                    new LootEntry(Item.BOOK, 1, 3, 8),
                    new LootEntry(Item.CARROT, 2, 5, 10),
                    new LootEntry(Item.POTATO, 2, 6, 10),
                    new LootEntry(Item.BAMBOO, 1, 4, 6))
    );

    private static final LootTable TABLE_MINESHAFT = new LootTable(
            new LootPool(3, 6,
                    new LootEntry(Item.IRON_INGOT, 1, 5, 14),
                    new LootEntry(Item.GOLD_INGOT, 1, 3, 10),
                    new LootEntry(Item.REDSTONE, 3, 8, 12),
                    new LootEntry(Item.LAPIS, 3, 8, 10),
                    new LootEntry(Item.DIAMOND, 1, 2, 4),
                    new LootEntry(Item.NAME_TAG, 1, 1, 5),
                    new LootEntry(Item.GOLDEN_APPLE, 1, 1, 4)),
            new LootPool(2, 4,
                    new LootEntry(Block.RAIL, 4, 8, 14),
                    new LootEntry(Block.TORCH, 2, 8, 14),
                    new LootEntry(Item.COAL, 3, 8, 14),
                    new LootEntry(Item.BREAD, 1, 3, 10))
    );

    private static final LootTable TABLE_STRONGHOLD = new LootTable(
            new LootPool(3, 6,
                    new LootEntry(Item.ENDER_PEARL, 1, 2, 12),
                    new LootEntry(Item.IRON_INGOT, 1, 5, 14),
                    new LootEntry(Item.GOLD_INGOT, 1, 3, 10),
                    new LootEntry(Item.DIAMOND, 1, 3, 6),
                    new LootEntry(Item.BOOK, 2, 5, 12),
                    new LootEntry(Item.ENCHANTED_BOOK, 1, 1, 6),
                    new LootEntry(Item.APPLE, 1, 3, 10),
                    new LootEntry(Item.BREAD, 1, 3, 10))
    );

    private static final LootTable TABLE_FORTRESS = new LootTable(
            new LootPool(3, 5,
                    new LootEntry(Item.DIAMOND, 1, 3, 8),
                    new LootEntry(Item.IRON_INGOT, 1, 5, 12),
                    new LootEntry(Item.GOLD_INGOT, 2, 5, 15),
                    new LootEntry(Item.NETHER_WART, 3, 7, 12),
                    new LootEntry(Item.FLINT_AND_STEEL, 1, 1, 8),
                    new LootEntry(Item.SADDLE, 1, 1, 8),
                    new LootEntry(Item.GOLDEN_HORSE_ARMOR, 1, 1, 5),
                    new LootEntry(Block.OBSIDIAN, 2, 4, 6))
    );

    private static final LootTable TABLE_BASTION = new LootTable(
            new LootPool(1, 2,
                    new LootEntry(Item.NETHERITE_UPGRADE_TEMPLATE, 1, 1, 4),
                    new LootEntry(Item.SNOUT_TRIM, 1, 1, 3),
                    new LootEntry(Block.ANCIENT_DEBRIS, 1, 2, 4),
                    new LootEntry(Item.DISC_BASE + 12, 1, 1, 2)),
            new LootPool(4, 7,
                    new LootEntry(Item.NETHERITE_SCRAP, 1, 1, 5),
                    new LootEntry(Item.NETHERITE_INGOT, 1, 1, 2),
                    new LootEntry(Block.GOLD_BLOCK, 1, 2, 10),
                    new LootEntry(Item.GOLD_INGOT, 3, 8, 16),
                    new LootEntry(Item.DIAMOND, 1, 3, 8),
                    new LootEntry(Block.CRYING_OBSIDIAN, 2, 5, 12),
                    new LootEntry(Item.ARROW, 8, 20, 12),
                    new LootEntry(Item.CROSSBOW, 1, 1, 5),
                    new LootEntry(Item.GOLDEN_CARROT, 3, 8, 8))
    );

    private static final LootTable TABLE_OUTPOST = new LootTable(
            new LootPool(1, 2, new LootEntry(Item.CROSSBOW, 1, 1, 10)),
            new LootPool(2, 4,
                    new LootEntry(Item.ARROW, 4, 10, 14),
                    new LootEntry(Item.OMINOUS_BOTTLE, 1, 2, 10),
                    new LootEntry(Item.EXPERIENCE_BOTTLE, 1, 2, 8),
                    new LootEntry(Item.IRON_INGOT, 1, 3, 10),
                    new LootEntry(Item.STRING, 2, 6, 12),
                    new LootEntry(Block.DARK_OAK_LOG, 2, 4, 12)),
            new LootPool(2, 3,
                    new LootEntry(Item.WHEAT, 3, 5, 12),
                    new LootEntry(Item.CARROT, 3, 5, 12),
                    new LootEntry(Item.POTATO, 2, 5, 12))
    );

    private static final LootTable TABLE_JUNGLE_PYRAMID = new LootTable(
            new LootPool(3, 6,
                    new LootEntry(Item.DIAMOND, 1, 3, 8),
                    new LootEntry(Item.EMERALD, 1, 3, 12),
                    new LootEntry(Item.IRON_INGOT, 1, 5, 16),
                    new LootEntry(Item.GOLD_INGOT, 2, 7, 16),
                    new LootEntry(Item.BAMBOO, 1, 4, 12),
                    new LootEntry(Item.SADDLE, 1, 1, 6),
                    new LootEntry(Item.BONE, 4, 6, 14),
                    new LootEntry(Item.ROTTEN_FLESH, 3, 7, 14))
    );

    private static final LootTable TABLE_BURIED_TREASURE = new LootTable(
            new LootPool(1, 1, new LootEntry(Item.HEART_OF_THE_SEA, 1, 1, 1)),
            new LootPool(1, 1, new LootEntry(Item.NAUTILUS_SHELL, 1, 2, 10)),
            new LootPool(4, 7,
                    new LootEntry(Item.IRON_INGOT, 2, 6, 16),
                    new LootEntry(Item.GOLD_INGOT, 2, 5, 14),
                    new LootEntry(Item.DIAMOND, 1, 2, 8),
                    new LootEntry(Item.EMERALD, 2, 6, 12),
                    new LootEntry(Block.TNT, 1, 2, 6),
                    new LootEntry(Item.PRISMARINE_CRYSTALS, 2, 5, 10),
                    new LootEntry(Item.COOKED_COD, 2, 4, 12),
                    new LootEntry(Item.COOKED_SALMON, 2, 4, 12))
    );

    private static final LootTable TABLE_END_CITY = new LootTable(
            new LootPool(3, 6,
                    new LootEntry(Item.DIAMOND, 2, 6, 14),
                    new LootEntry(Item.EMERALD, 2, 6, 12),
                    new LootEntry(Item.IRON_INGOT, 4, 8, 12),
                    new LootEntry(Item.GOLD_INGOT, 2, 7, 12),
                    new LootEntry(Item.SHULKER_SHELL, 1, 2, 10),
                    new LootEntry(Item.ENDER_PEARL, 2, 4, 10),
                    new LootEntry(Item.SPIRE_TRIM, 1, 1, 4),
                    new LootEntry(Item.tool(4, Item.TT_PICK), 1, 1, 4),
                    new LootEntry(Item.tool(4, Item.TT_SWORD), 1, 1, 4),
                    new LootEntry(Item.armor(4, Item.AS_CHEST), 1, 1, 3),
                    new LootEntry(Item.DIAMOND_HORSE_ARMOR, 1, 1, 3),
                    new LootEntry(Item.BEETROOT, 2, 6, 8))
    );

    private static final LootTable TABLE_END_SHIP = new LootTable(
            new LootPool(1, 1, new LootEntry(Item.ELYTRA, 1, 1, 1)),
            new LootPool(1, 1, new LootEntry(Item.POTION_HEALING, 2, 2, 1)),
            new LootPool(3, 5,
                    new LootEntry(Item.DIAMOND, 3, 7, 12),
                    new LootEntry(Item.GOLD_INGOT, 3, 8, 12),
                    new LootEntry(Item.SPIRE_TRIM, 1, 1, 6),
                    new LootEntry(Item.tool(4, Item.TT_PICK), 1, 1, 6),
                    new LootEntry(Item.armor(4, Item.AS_HELMET), 1, 1, 4),
                    new LootEntry(Item.SHULKER_SHELL, 1, 2, 8))
    );

    public static void populate(int tableId, World.ChestData cd, Random r) {
        if (cd == null) return;
        LootTable t;
        switch (tableId) {
            case StructureGen.LOOT_PYRAMID: t = TABLE_PYRAMID; break;
            case StructureGen.LOOT_IGLOO: t = TABLE_IGLOO; break;
            case StructureGen.LOOT_RUINED_PORTAL: t = TABLE_RUINED_PORTAL; break;
            case StructureGen.LOOT_SHIPWRECK: t = TABLE_SHIPWRECK; break;
            case StructureGen.LOOT_MINESHAFT:
            case StructureGen.LOOT_DUNGEON: t = TABLE_MINESHAFT; break;
            case StructureGen.LOOT_STRONGHOLD: t = TABLE_STRONGHOLD; break;
            case StructureGen.LOOT_FORTRESS: t = TABLE_FORTRESS; break;
            case StructureGen.LOOT_BASTION: t = TABLE_BASTION; break;
            case StructureGen.LOOT_OUTPOST: t = TABLE_OUTPOST; break;
            case StructureGen.LOOT_JUNGLE_PYRAMID: t = TABLE_JUNGLE_PYRAMID; break;
            case StructureGen.LOOT_BURIED_TREASURE: t = TABLE_BURIED_TREASURE; break;
            case StructureGen.LOOT_END_CITY: t = TABLE_END_CITY; break;
            case StructureGen.LOOT_END_SHIP: t = TABLE_END_SHIP; break;
            default: t = TABLE_DEFAULT; break;
        }
        List<Item.Stack> loot = t.generate(r);
        List<Integer> slots = new ArrayList<>(27);
        for (int i = 0; i < 27; i++) slots.add(i);
        Collections.shuffle(slots, r);
        int idx = 0;
        for (Item.Stack s : loot) {
            if (Item.empty(s) || idx >= 27) continue;
            if (s.count >= 4 && loot.size() < 16 && idx + 2 <= 27 && r.nextFloat() < 0.45f) {
                int half = 1 + r.nextInt(s.count - 1);
                cd.slots[slots.get(idx++)] = new Item.Stack(s.id, half, s.damage);
                cd.slots[slots.get(idx++)] = new Item.Stack(s.id, s.count - half, s.damage);
            } else {
                cd.slots[slots.get(idx++)] = s;
            }
        }
    }
}
