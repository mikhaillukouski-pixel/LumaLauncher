package javacraft;

import java.util.*;

/**
 * Complete Minecraft 1.21.1 Enchantment registry (all 42 enchantments),
 * Enchanting Table bookshelf/level/probability formulas, and Anvil repair/merge logic.
 */
public final class Enchantments {
    public static final int T_HELMET = 1 << 0, T_CHEST = 1 << 1, T_LEGS = 1 << 2, T_BOOTS = 1 << 3;
    public static final int T_SWORD = 1 << 4, T_AXE = 1 << 5, T_PICK = 1 << 6, T_SHOVEL = 1 << 7;
    public static final int T_MACE = 1 << 8, T_BOW = 1 << 9, T_CROSSBOW = 1 << 10, T_TRIDENT = 1 << 11;
    public static final int T_ROD = 1 << 12, T_SHEARS = 1 << 13, T_FLINT = 1 << 14, T_SHIELD = 1 << 15;
    public static final int T_HEAD = 1 << 16, T_DURABLE = 1 << 17, T_HOE = 1 << 18, T_ELYTRA = 1 << 19;
    public static final int T_ARMOR = T_HELMET | T_CHEST | T_LEGS | T_BOOTS;

    public static final class Def {
        public final String id;
        public final String nameRu;
        public final int maxLevel;
        public final int weight;
        public final int anvilCost;
        public final boolean treasure;
        public final boolean curse;
        public final int targetMask;
        public final int minCostBase, minCostPerLvl, costSpan;

        Def(String id, String nameRu, int maxLevel, int weight, int anvilCost,
            boolean treasure, boolean curse, int targetMask,
            int minCostBase, int minCostPerLvl, int costSpan) {
            this.id = id;
            this.nameRu = nameRu;
            this.maxLevel = maxLevel;
            this.weight = weight;
            this.anvilCost = anvilCost;
            this.treasure = treasure;
            this.curse = curse;
            this.targetMask = targetMask;
            this.minCostBase = minCostBase;
            this.minCostPerLvl = minCostPerLvl;
            this.costSpan = costSpan;
        }

        public int minModifiedLevel(int lvl) { return minCostBase + (lvl - 1) * minCostPerLvl; }
        public int maxModifiedLevel(int lvl) { return minModifiedLevel(lvl) + costSpan; }
    }

    public static final LinkedHashMap<String, Def> ALL = new LinkedHashMap<>();

    private static void reg(String id, String ru, int maxLvl, int w, int anvil,
                            boolean treasure, boolean curse, int mask,
                            int minBase, int minStep, int span) {
        ALL.put(id, new Def(id, ru, maxLvl, w, anvil, treasure, curse, mask, minBase, minStep, span));
    }

    static {
        // 1.1 Armor (12)
        reg("protection", "Защита", 4, 10, 1, false, false, T_ARMOR, 1, 11, 11);
        reg("fire_protection", "Огнеупорность", 4, 5, 1, false, false, T_ARMOR, 10, 8, 8);
        reg("blast_protection", "Взрывоустойчивость", 4, 2, 2, false, false, T_ARMOR, 5, 8, 8);
        reg("projectile_protection", "Защита от снарядов", 4, 5, 1, false, false, T_ARMOR, 3, 6, 6);
        reg("thorns", "Шипы", 3, 1, 4, false, false, T_CHEST | T_ARMOR, 10, 20, 40);
        reg("respiration", "Подводное дыхание", 3, 2, 2, false, false, T_HELMET, 10, 10, 30);
        reg("aqua_affinity", "Подводник", 1, 2, 2, false, false, T_HELMET, 1, 0, 40);
        reg("feather_falling", "Невесомость", 4, 5, 1, false, false, T_BOOTS, 5, 6, 6);
        reg("depth_strider", "Подводная ходьба", 3, 2, 2, false, false, T_BOOTS, 10, 10, 15);
        reg("frost_walker", "Ледоход", 2, 2, 2, true, false, T_BOOTS, 10, 10, 15);
        reg("soul_speed", "Скорость души", 3, 1, 4, true, false, T_BOOTS, 10, 10, 15);
        reg("swift_sneak", "Проворство", 3, 1, 4, true, false, T_LEGS, 25, 25, 50);

        // 1.2 Melee Weapons (10)
        reg("sharpness", "Острота", 5, 10, 1, false, false, T_SWORD | T_AXE, 1, 11, 20);
        reg("smite", "Небесная кара", 5, 5, 1, false, false, T_SWORD | T_AXE | T_MACE, 5, 8, 20);
        reg("bane_of_arthropods", "Бич членистоногих", 5, 5, 1, false, false, T_SWORD | T_AXE | T_MACE, 5, 8, 20);
        reg("knockback", "Отбрасывание", 2, 5, 1, false, false, T_SWORD, 5, 20, 50);
        reg("fire_aspect", "Заговор огня", 2, 2, 2, false, false, T_SWORD | T_MACE, 10, 20, 50);
        reg("looting", "Добыча", 3, 2, 2, false, false, T_SWORD, 15, 9, 50);
        reg("sweeping_edge", "Разящий клинок", 3, 2, 2, false, false, T_SWORD, 5, 9, 15);
        reg("density", "Плотность", 5, 5, 1, false, false, T_MACE, 5, 8, 20);
        reg("breach", "Прорыв", 4, 2, 2, false, false, T_MACE, 15, 9, 50);
        reg("wind_burst", "Порыв ветра", 3, 2, 2, true, false, T_MACE, 15, 9, 50);

        // 1.3 Tools (3)
        reg("efficiency", "Эффективность", 5, 10, 1, false, false, T_PICK | T_AXE | T_SHOVEL | T_HOE | T_SHEARS, 1, 10, 50);
        reg("silk_touch", "Шёлковое касание", 1, 1, 4, false, false, T_PICK | T_AXE | T_SHOVEL | T_HOE | T_SHEARS, 15, 0, 50);
        reg("fortune", "Удача", 3, 2, 2, false, false, T_PICK | T_AXE | T_SHOVEL | T_HOE, 15, 9, 50);

        // 1.4 Ranged & Fishing (13)
        reg("power", "Сила", 5, 10, 1, false, false, T_BOW, 1, 10, 15);
        reg("punch", "Откидывание", 2, 2, 2, false, false, T_BOW, 12, 20, 25);
        reg("flame", "Воспламенение", 1, 2, 2, false, false, T_BOW, 20, 0, 30);
        reg("infinity", "Бесконечность", 1, 1, 4, false, false, T_BOW, 20, 0, 30);
        reg("quick_charge", "Быстрая перезарядка", 3, 5, 1, false, false, T_CROSSBOW, 12, 20, 38);
        reg("multishot", "Тройной выстрел", 1, 2, 2, false, false, T_CROSSBOW, 20, 0, 30);
        reg("piercing", "Пронзающая стрела", 4, 10, 1, false, false, T_CROSSBOW, 1, 10, 50);
        reg("loyalty", "Верность", 3, 5, 1, false, false, T_TRIDENT, 12, 7, 38);
        reg("riptide", "Тягун", 3, 2, 2, false, false, T_TRIDENT, 17, 7, 33);
        reg("impaling", "Пронзатель", 5, 2, 2, false, false, T_TRIDENT, 1, 8, 20);
        reg("channeling", "Громовержец", 1, 1, 4, false, false, T_TRIDENT, 25, 0, 25);
        reg("luck_of_the_sea", "Морская удача", 3, 2, 2, false, false, T_ROD, 15, 9, 50);
        reg("lure", "Приманка", 3, 2, 2, false, false, T_ROD, 15, 9, 50);

        // 1.5 Universal & Curses (4)
        reg("unbreaking", "Прочность", 3, 5, 1, false, false, T_DURABLE, 5, 8, 50);
        reg("mending", "Починка", 1, 2, 2, true, false, T_DURABLE, 25, 0, 50);
        reg("curse_of_binding", "Проклятие несъёмности", 1, 1, 4, true, true, T_ARMOR | T_HEAD | T_ELYTRA, 25, 0, 25);
        reg("curse_of_vanishing", "Проклятие утраты", 1, 1, 4, true, true, T_DURABLE | T_HEAD, 25, 0, 25);
    }

    public static String normalizeId(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("minecraft:")) s = s.substring(10);
        return s;
    }

    public static Def get(String id) { return ALL.get(normalizeId(id)); }
    public static String[] allKeys() { return ALL.keySet().toArray(new String[0]); }

    public static int itemMask(int itemId) {
        if (itemId <= 0) return 0;
        int m = 0;
        if (itemId == Item.ELYTRA) return T_ELYTRA | T_DURABLE;
        if (Item.isHelmetWearable(itemId)) return T_HEAD;
        if (Item.isArmor(itemId)) {
            int sl = Item.armorSlot(itemId);
            if (sl == Item.AS_HELMET) m |= T_HELMET;
            else if (sl == Item.AS_CHEST) m |= T_CHEST;
            else if (sl == Item.AS_LEGS) m |= T_LEGS;
            else if (sl == Item.AS_BOOTS) m |= T_BOOTS;
            m |= T_DURABLE;
        }
        if (Item.isTool(itemId)) {
            int tt = Item.toolType(itemId);
            if (tt == Item.TT_PICK) m |= T_PICK;
            else if (tt == Item.TT_AXE) m |= T_AXE;
            else if (tt == Item.TT_SHOVEL) m |= T_SHOVEL;
            else if (tt == Item.TT_SWORD) m |= T_SWORD;
            else if (tt == Item.TT_HOE) m |= T_HOE;
            m |= T_DURABLE;
        }
        if (itemId == Item.MACE) m |= T_MACE | T_DURABLE;
        if (itemId == Item.BOW) m |= T_BOW | T_DURABLE;
        if (itemId == Item.CROSSBOW) m |= T_CROSSBOW | T_DURABLE;
        if (itemId == Item.TRIDENT) m |= T_TRIDENT | T_DURABLE;
        if (itemId == Item.FISHING_ROD) m |= T_ROD | T_DURABLE;
        if (itemId == Item.SHEARS) m |= T_SHEARS | T_DURABLE;
        if (itemId == Item.FLINT_AND_STEEL) m |= T_FLINT | T_DURABLE;
        if (itemId == Item.SHIELD) m |= T_SHIELD | T_DURABLE;
        if (itemId == Item.BRUSH || itemId == Item.CARROT_ON_A_STICK || itemId == Item.WARPED_FUNGUS_ON_A_STICK) m |= T_DURABLE;
        if (itemId == Block.PUMPKIN) m |= T_HEAD;
        if (Item.maxDamage[itemId] > 0) m |= T_DURABLE;
        return m;
    }

    public static boolean canApplyTo(String encId, int itemId) {
        Def d = get(encId);
        if (d == null || itemId <= 0) return false;
        if (itemId == Item.ENCHANTED_BOOK || itemId == Item.BOOK) return true;
        return (itemMask(itemId) & d.targetMask) != 0;
    }

    /** Primary enchanting table eligibility (excludes curses/treasure except on table pass). */
    public static boolean isTableEligible(String encId, int itemId) {
        Def d = get(encId);
        if (d == null || d.treasure || d.curse) return false;
        if (itemId == Item.BOOK) return true;
        if (d.id.equals("thorns")) return (itemMask(itemId) & T_CHEST) != 0;
        if ((d.targetMask & (T_AXE)) != 0 && Item.isTool(itemId) && Item.toolType(itemId) == Item.TT_AXE) {
            if (d.id.equals("sharpness") || d.id.equals("smite") || d.id.equals("bane_of_arthropods")) return false; // Anvil only for axe damage enchants in 1.21
        }
        return canApplyTo(encId, itemId);
    }

    public static boolean isEnchantableOnTable(Item.Stack s) {
        if (Item.empty(s) || s.hasEnchants() || s.count != 1) return false;
        if (s.id == Item.BOOK) return true;
        return itemMask(s.id) != 0 && s.id != Item.ENCHANTED_BOOK && s.id != Block.PUMPKIN
                && !Item.isHelmetWearable(s.id);
    }

    public static boolean compatible(String a, String b) {
        a = normalizeId(a);
        b = normalizeId(b);
        if (a.equals(b)) return false;
        if (isProtGroup(a) && isProtGroup(b)) return false;
        if (isDamageGroup(a) && isDamageGroup(b)) return false;
        if ((a.equals("silk_touch") && b.equals("fortune")) || (b.equals("silk_touch") && a.equals("fortune"))) return false;
        if ((a.equals("depth_strider") && b.equals("frost_walker")) || (b.equals("depth_strider") && a.equals("frost_walker"))) return false;
        if ((a.equals("infinity") && b.equals("mending")) || (b.equals("infinity") && a.equals("mending"))) return false;
        if ((a.equals("multishot") && b.equals("piercing")) || (b.equals("multishot") && a.equals("piercing"))) return false;
        if ((a.equals("riptide") && (b.equals("loyalty") || b.equals("channeling")))
                || (b.equals("riptide") && (a.equals("loyalty") || a.equals("channeling")))) return false;
        return true;
    }

    private static boolean isProtGroup(String id) {
        return id.equals("protection") || id.equals("fire_protection")
                || id.equals("blast_protection") || id.equals("projectile_protection");
    }

    private static boolean isDamageGroup(String id) {
        return id.equals("sharpness") || id.equals("smite") || id.equals("bane_of_arthropods")
                || id.equals("density") || id.equals("breach");
    }

    public static int enchantability(int itemId) {
        if (Item.isTool(itemId)) {
            int m = Item.toolMat(itemId);
            switch (m) {
                case 0: return 15; // Wood
                case 1: return 5;  // Stone
                case 2: return 14; // Iron
                case 3: return 22; // Gold
                case 4: return 10; // Diamond
                case 5: return 15; // Netherite
            }
        }
        if (Item.isArmor(itemId)) {
            int m = Item.armorMat(itemId);
            switch (m) {
                case 0: return 15; // Leather
                case 1: return 12; // Chain
                case 2: return 9;  // Iron
                case 3: return 25; // Gold
                case 4: return 10; // Diamond
                case 5: return 15; // Netherite
            }
            if (itemId == Item.TURTLE_HELMET) return 9;
        }
        if (itemId == Item.MACE) return 15;
        return 1;
    }

    /** Exact 1.21.1 Bookshelf scan: 5x5 outer ring at y & y+1 with strict AIR inner gap, capped at 15. */
    public static int countBookshelves(World world, int tx, int ty, int tz) {
        if (world == null) return 0;
        int count = 0;
        for (int dy = 0; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) != 2 && Math.abs(dz) != 2) continue;
                    int gx = tx + dx / 2, gz = tz + dz / 2;
                    if (world.getBlock(tx + dx, ty + dy, tz + dz) == Block.BOOKSHELF
                            && world.getBlock(gx, ty + dy, gz) == Block.AIR) {
                        count++;
                        if (count >= 15) return 15;
                    }
                }
            }
        }
        return count;
    }

    public static int[] computeSlotLevels(Random rng, int bookshelves) {
        int b = Math.max(0, Math.min(15, bookshelves));
        int base = 1 + rng.nextInt(8) + (b / 2) + rng.nextInt(b + 1);
        int s1 = Math.max(base / 3, 1);
        int s2 = (base * 2) / 3 + 1;
        int s3 = Math.max(base, b * 2);
        return new int[]{s1, s2, s3};
    }

    public static final class Roll {
        public final String id;
        public final int level;
        public Roll(String id, int level) { this.id = id; this.level = level; }
    }

    public static List<Roll> rollEnchantments(Random rng, int itemId, int slotLevel) {
        List<Roll> out = new ArrayList<>();
        int ench = enchantability(itemId);
        int mod = slotLevel + 1 + rng.nextInt(ench / 4 + 1) + rng.nextInt(ench / 4 + 1);
        float amp = 1.0f + (rng.nextFloat() + rng.nextFloat() - 1.0f) * 0.15f;
        mod = Math.max(1, Math.round(mod * amp));

        List<Roll> candidates = collectCandidates(itemId, mod);
        if (candidates.isEmpty()) return out;
        Roll first = weightedPick(rng, candidates);
        out.add(first);

        while (rng.nextFloat() < (mod + 1) / 50.0f) {
            mod /= 2;
            candidates = collectCandidates(itemId, Math.max(1, mod));
            Iterator<Roll> it = candidates.iterator();
            while (it.hasNext()) {
                Roll c = it.next();
                for (Roll chosen : out) {
                    if (c.id.equals(chosen.id) || !compatible(c.id, chosen.id)) {
                        it.remove();
                        break;
                    }
                }
            }
            if (candidates.isEmpty()) break;
            out.add(weightedPick(rng, candidates));
        }
        return out;
    }

    private static List<Roll> collectCandidates(int itemId, int modLevel) {
        List<Roll> list = new ArrayList<>();
        for (Def d : ALL.values()) {
            if (!isTableEligible(d.id, itemId)) continue;
            for (int lvl = d.maxLevel; lvl >= 1; lvl--) {
                if (modLevel >= d.minModifiedLevel(lvl) && modLevel <= d.maxModifiedLevel(lvl)) {
                    list.add(new Roll(d.id, lvl));
                    break;
                }
            }
        }
        return list;
    }

    private static Roll weightedPick(Random rng, List<Roll> cands) {
        int sum = 0;
        for (Roll r : cands) sum += ALL.get(r.id).weight;
        int pick = rng.nextInt(Math.max(1, sum));
        for (Roll r : cands) {
            pick -= ALL.get(r.id).weight;
            if (pick < 0) return r;
        }
        return cands.get(0);
    }

    // ---------------------------------------------------------------- Anvil Logic
    public static final class AnvilResult {
        public Item.Stack output;
        public int cost;
        public int materialConsumed;
        public boolean sacrificeConsumed;
        public boolean tooExpensive;
    }

    public static boolean isRepairMaterial(int itemId, int matId) {
        if (itemId == Item.MACE && matId == Item.BREEZE_ROD) return true;
        if (itemId == Item.SHIELD && (matId == Block.OAK_PLANKS || matId == Block.BIRCH_PLANKS
                || matId == Block.SPRUCE_PLANKS || matId == Block.ACACIA_PLANKS)) return true;
        if (itemId == Item.TURTLE_HELMET && matId == Item.TURTLE_SCUTE) return true;
        int m = Item.isTool(itemId) ? Item.toolMat(itemId) : (Item.isArmor(itemId) ? Item.armorMat(itemId) : -1);
        switch (m) {
            case 0:
                if (Item.isArmor(itemId)) return matId == Item.LEATHER;
                return matId == Block.OAK_PLANKS || matId == Block.BIRCH_PLANKS || matId == Block.SPRUCE_PLANKS || matId == Block.ACACIA_PLANKS;
            case 1:
                if (Item.isArmor(itemId)) return matId == Item.IRON_INGOT;
                return matId == Block.COBBLESTONE || matId == Block.COBBLED_DEEPSLATE;
            case 2: return matId == Item.IRON_INGOT;
            case 3: return matId == Item.GOLD_INGOT;
            case 4: return matId == Item.DIAMOND;
            case 5: return matId == Item.NETHERITE_INGOT;
            default: return false;
        }
    }

    public static AnvilResult computeAnvil(Item.Stack target, Item.Stack sacrifice, String renameText, boolean creative) {
        AnvilResult res = new AnvilResult();
        if (Item.empty(target)) return res;

        String cleanName = (renameText != null) ? renameText.trim() : "";
        String origName = (target.customName != null) ? target.customName : "";
        boolean renamed = !cleanName.isEmpty() && !cleanName.equals(origName) && !cleanName.equals(Item.name[target.id]);
        boolean clearCustom = cleanName.isEmpty() && target.customName != null;
        boolean nameChanged = renamed || clearCustom;

        if (Item.empty(sacrifice)) {
            if (!nameChanged) return res;
            Item.Stack out = target.copy();
            out.customName = clearCustom ? null : cleanName;
            int cost = 1 + target.repairCost;
            if (!creative && cost >= 40) cost = 39; // Pure rename never Too Expensive and doesn't raise RepairCost
            res.output = out;
            res.cost = cost;
            return res;
        }

        int maxDur = Item.maxDamage[target.id];
        if (target.id == Item.BOOK || target.count > 1) return res;
        boolean sameItem = (target.id == sacrifice.id);
        boolean sacBook = (sacrifice.id == Item.ENCHANTED_BOOK && sacrifice.hasEnchants());
        boolean repairMat = (maxDur > 0 && target.damage > 0 && isRepairMaterial(target.id, sacrifice.id));
        if (!sameItem && !sacBook && !repairMat) return res;
        if (sameItem && maxDur <= 0 && !sacBook && !(sacrifice.hasEnchants() && target.id == Item.ENCHANTED_BOOK)) return res;

        Item.Stack out = target.copy();
        int opCost = 0;
        boolean didWork = false;

        if (repairMat) {
            int unitRestore = Math.max(1, maxDur / 4);
            int curDmg = out.damage;
            int used = 0;
            while (used < sacrifice.count && curDmg > 0) {
                curDmg = Math.max(0, curDmg - unitRestore);
                used++;
                opCost += 1;
            }
            if (used > 0) {
                out.damage = curDmg;
                res.materialConsumed = used;
                didWork = true;
            }
        } else {
            if (sameItem && maxDur > 0 && out.damage > 0) {
                int rem1 = Math.max(0, maxDur - target.damage);
                int rem2 = Math.max(0, maxDur - sacrifice.damage);
                int newRem = Math.min(maxDur, rem1 + rem2 + (int) Math.floor(maxDur * 0.12));
                int newDmg = Math.max(0, maxDur - newRem);
                if (newDmg < out.damage) {
                    out.damage = newDmg;
                    opCost += 2;
                    didWork = true;
                }
            }
            if (sacrifice.hasEnchants()) {
                for (Map.Entry<String, Integer> e : sacrifice.allEnchants().entrySet()) {
                    String eid = e.getKey();
                    int l2 = e.getValue();
                    Def d = get(eid);
                    if (d == null) continue;
                    if (!canApplyTo(eid, target.id) && target.id != Item.ENCHANTED_BOOK) continue;

                    boolean compat = true;
                    for (String existing : out.allEnchants().keySet()) {
                        if (!existing.equals(eid) && !compatible(existing, eid)) {
                            compat = false;
                            break;
                        }
                    }
                    if (!compat) {
                        if (!creative) opCost += 1;
                        continue;
                    }
                    int l1 = out.getEnchant(eid);
                    int newL = (l1 == l2 && l1 < d.maxLevel) ? (l1 + 1) : Math.max(l1, l2);
                    if (newL > l1 || (target.id == Item.ENCHANTED_BOOK && l1 == 0)) {
                        out.setEnchant(eid, newL);
                        int mult = sacBook ? Math.max(1, d.anvilCost / 2) : d.anvilCost;
                        opCost += newL * mult;
                        didWork = true;
                    }
                }
            }
        }

        if (!didWork && !nameChanged) return res;
        if (!didWork) return res; // Never allow sacrifice to sit unused when only renaming

        res.sacrificeConsumed = true;
        int totalCost = target.repairCost + sacrifice.repairCost + opCost + (nameChanged ? 1 : 0);
        if (nameChanged) out.customName = clearCustom ? null : cleanName;
        if (didWork) {
            int basePenalty = Math.max(target.repairCost, sacrifice.repairCost);
            out.repairCost = basePenalty * 2 + 1;
        }
        if (totalCost < 1) totalCost = 1;
        if (!creative && totalCost >= 40) {
            res.tooExpensive = true;
            res.cost = totalCost;
            res.output = null;
            return res;
        }
        res.output = out;
        res.cost = totalCost;
        return res;
    }

    public static String formatRoman(int lvl) {
        switch (lvl) {
            case 1: return "I";
            case 2: return "II";
            case 3: return "III";
            case 4: return "IV";
            case 5: return "V";
            default: return String.valueOf(lvl);
        }
    }

    public static String tooltipLine(String encId, int lvl) {
        Def d = get(encId);
        if (d == null) return encId + " " + lvl;
        if (d.maxLevel == 1) return d.nameRu;
        return d.nameRu + " " + formatRoman(lvl);
    }

    public static boolean isUndead(int mobType) {
        return mobType == MobRegistry.ZOMBIE || mobType == MobRegistry.HUSK
                || mobType == MobRegistry.DROWNED || mobType == MobRegistry.ZOMBIE_VILLAGER
                || mobType == MobRegistry.SKELETON || mobType == MobRegistry.STRAY
                || mobType == MobRegistry.BOGGED || mobType == MobRegistry.WITHER_SKELETON
                || mobType == MobRegistry.ZOMBIFIED_PIGLIN || mobType == MobRegistry.ZOGLIN
                || mobType == MobRegistry.WITHER || mobType == MobRegistry.PHANTOM;
    }

    public static boolean isArthropod(int mobType) {
        return mobType == MobRegistry.SPIDER || mobType == MobRegistry.CAVE_SPIDER
                || mobType == MobRegistry.SILVERFISH || mobType == MobRegistry.ENDERMITE
                || mobType == MobRegistry.BEE;
    }
}
