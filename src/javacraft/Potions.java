package javacraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Complete Minecraft 1.21.1 Potion registry (all 20 drinkable & 20 splash potions + 4 duration tiers). */
public final class Potions {
    public static final int[] DURATION_TIERS = {30, 60, 150, 180, 480}; // 0:30, 1:00, 2:30, 3:00, 8:00

    public static final class Def {
        public final int drinkId, splashId, color, brewIngredient;
        public final String texSuffix, effectId, secondEffectId, nameRu;
        public final boolean instant, harmful;

        Def(int drinkId, int splashId, String texSuffix, String effectId, String secondEffectId,
            int color, boolean instant, boolean harmful, int brewIngredient, String nameRu) {
            this.drinkId = drinkId;
            this.splashId = splashId;
            this.texSuffix = texSuffix;
            this.effectId = effectId;
            this.secondEffectId = secondEffectId;
            this.color = color;
            this.instant = instant;
            this.harmful = harmful;
            this.brewIngredient = brewIngredient;
            this.nameRu = nameRu;
        }
    }

    public static final List<Def> ALL = new ArrayList<>();
    private static final Map<Integer, Def> BY_ITEM = new HashMap<>();
    private static final Map<String, Def> BY_SUFFIX = new HashMap<>();

    private static void reg(int drinkId, int splashId, String suffix, String eff1, String eff2,
                            int color, boolean instant, boolean harmful, int brewIng, String nameRu) {
        Def d = new Def(drinkId, splashId, suffix, eff1, eff2, color, instant, harmful, brewIng, nameRu);
        ALL.add(d);
        BY_ITEM.put(drinkId, d);
        BY_ITEM.put(splashId, d);
        BY_SUFFIX.put(suffix, d);
    }

    static {
        reg(Item.POTION_HEALING, Item.SPLASH_POTION_HEALING, "healing", "instant_health", null,
                0xF82423, true, false, Item.GLISTERING_MELON, "Исцеление");
        reg(Item.POTION_SWIFTNESS, Item.SPLASH_POTION_SWIFTNESS, "swiftness", "speed", null,
                0x33EBFF, false, false, Item.SUGAR, "Скорость");
        reg(Item.POTION_STRENGTH, Item.SPLASH_POTION_STRENGTH, "strength", "strength", null,
                0xFFC700, false, false, Item.BLAZE_POWDER, "Сила");
        reg(Item.POTION_REGEN, Item.SPLASH_POTION_REGEN, "regen", "regeneration", null,
                0xCD5CAB, false, false, Item.GHAST_TEAR, "Регенерация");
        reg(Item.POTION_FIRE_RES, Item.SPLASH_POTION_FIRE_RES, "fire_res", "fire_resistance", null,
                0xFF9900, false, false, Item.MAGMA_CREAM, "Огнестойкость");
        reg(Item.POTION_NIGHT_VISION, Item.SPLASH_POTION_NIGHT_VISION, "night_vision", "night_vision", null,
                0xC2FF66, false, false, Item.GOLDEN_CARROT, "Ночное зрение");
        reg(Item.POTION_POISON, Item.SPLASH_POTION_POISON, "poison", "poison", null,
                0x87A363, false, true, Item.SPIDER_EYE, "Отравление");
        reg(Item.POTION_WEAKNESS, Item.SPLASH_POTION_WEAKNESS, "weakness", "weakness", null,
                0x484D48, false, true, 0, "Слабость");
        reg(Item.POTION_LEAPING, Item.SPLASH_POTION_LEAPING, "leaping", "jump_boost", null,
                0xFDFF84, false, false, Item.RABBIT_FOOT, "Прыгучесть");
        reg(Item.POTION_SLOWNESS, Item.SPLASH_POTION_SLOWNESS, "slowness", "slowness", null,
                0x8BAFE0, false, true, 0, "Замедление");
        reg(Item.POTION_TURTLE_MASTER, Item.SPLASH_POTION_TURTLE_MASTER, "turtle_master", "slowness", "resistance",
                0x755250, false, false, Item.TURTLE_HELMET, "Замедление IV / Сопротивление III");
        reg(Item.POTION_WATER_BREATHING, Item.SPLASH_POTION_WATER_BREATHING, "water_breathing", "water_breathing", null,
                0x98DAC0, false, false, Item.PUFFERFISH, "Подводное дыхание");
        reg(Item.POTION_INVISIBILITY, Item.SPLASH_POTION_INVISIBILITY, "invisibility", "invisibility", null,
                0xF6F6F6, false, false, 0, "Невидимость");
        reg(Item.POTION_HARMING, Item.SPLASH_POTION_HARMING, "harming", "instant_damage", null,
                0xA9656A, true, true, 0, "Моментальный урон");
        reg(Item.POTION_SLOW_FALLING, Item.SPLASH_POTION_SLOW_FALLING, "slow_falling", "slow_falling", null,
                0xF3CFB9, false, false, Item.PHANTOM_MEMBRANE, "Медленное падение");
        reg(Item.POTION_LUCK, Item.SPLASH_POTION_LUCK, "luck", "luck", null,
                0x59C106, false, false, Item.EMERALD, "Удача");
        reg(Item.POTION_WIND_CHARGED, Item.SPLASH_POTION_WIND_CHARGED, "wind_charged", "wind_charged", null,
                0xBDC9FF, false, true, Item.BREEZE_ROD, "Ветряной заряд");
        reg(Item.POTION_WEAVING, Item.SPLASH_POTION_WEAVING, "weaving", "weaving", null,
                0x78695A, false, true, Block.COBWEB, "Плетение");
        reg(Item.POTION_OOZING, Item.SPLASH_POTION_OOZING, "oozing", "oozing", null,
                0x99FFA3, false, true, Block.SLIME_BLOCK, "Слизь");
        reg(Item.POTION_INFESTED, Item.SPLASH_POTION_INFESTED, "infested", "infested", null,
                0x8C9B8C, false, true, Block.STONE, "Заражение");
    }

    public static Def byItem(int id) { return BY_ITEM.get(id); }

    public static boolean isDrinkable(int id) {
        if (id == Item.WATER_BOTTLE || id == Item.AWKWARD_POTION) return true;
        Def d = BY_ITEM.get(id);
        return d != null && d.drinkId == id;
    }

    public static boolean isSplash(int id) {
        if (id == Item.SPLASH_WATER_BOTTLE) return true;
        Def d = BY_ITEM.get(id);
        return d != null && d.splashId == id;
    }

    public static boolean isTimed(int id) {
        Def d = BY_ITEM.get(id);
        return d != null && !d.instant;
    }

    public static Item.Stack make(int id, int durSec, int amp) {
        Item.Stack s = new Item.Stack(id, 1);
        Def d = BY_ITEM.get(id);
        if (d != null) {
            s.potionDurSec = d.instant ? 0 : (durSec > 0 ? durSec : 180);
            s.potionAmp = Math.max(0, amp);
        }
        return s;
    }

    public static int colorForTexName(String name) {
        if (name == null) return 0x385DC6;
        if (name.equals("item/water_bottle") || name.equals("item/awkward_potion") || name.equals("item/splash_water_bottle")) {
            return 0x385DC6;
        }
        String suf = null;
        if (name.startsWith("item/potion_")) suf = name.substring("item/potion_".length());
        else if (name.startsWith("item/splash_potion_")) suf = name.substring("item/splash_potion_".length());
        if (suf != null) {
            Def d = BY_SUFFIX.get(suf);
            if (d != null) return d.color;
        }
        return 0x385DC6;
    }

    public static int colorForItem(int id) {
        Def d = BY_ITEM.get(id);
        return d != null ? d.color : 0x385DC6;
    }

    public static String formatDuration(int sec) {
        if (sec <= 0) return "0:00";
        int m = sec / 60, s = sec % 60;
        return m + ":" + (s < 10 ? "0" : "") + s;
    }

    public static String tooltipSuffix(Item.Stack s) {
        if (s == null) return "";
        if (s.id == Item.WATER_BOTTLE || s.id == Item.SPLASH_WATER_BOTTLE) return "\u00a77Без эффектов";
        if (s.id == Item.AWKWARD_POTION) return "\u00a77Без эффектов";
        Def d = BY_ITEM.get(s.id);
        if (d == null) return "";
        String col = d.harmful ? "\u00a7c" : "\u00a79";
        String ampStr = s.potionAmp > 0 ? (" " + (s.potionAmp == 1 ? "II" : String.valueOf(s.potionAmp + 1))) : "";
        if (d.instant) return col + d.nameRu + ampStr + " (Мгн.)";
        int dur = s.potionDurSec > 0 ? s.potionDurSec : 180;
        return col + d.nameRu + ampStr + " (" + formatDuration(dur) + ")";
    }

    /** Full Minecraft brewing stand transition returning a fresh Stack (preserves tier/amplifier), or null if invalid. */
    static boolean isIngredient(int id) {
        if (id <= 0) return false;
        if (id == Item.NETHER_WART || id == Item.FERMENTED_SPIDER_EYE || id == Item.GUNPOWDER
                || id == Item.REDSTONE || id == Item.GLOWSTONE_DUST) return true;
        for (Def def : ALL) if (def.brewIngredient == id) return true;
        return false;
    }

    public static Item.Stack brew(Item.Stack bottle, int ingredientId) {
        if (Item.empty(bottle) || ingredientId <= 0) return null;
        int bid = bottle.id;
        if (bid == Item.WATER_BOTTLE) {
            if (ingredientId == Item.NETHER_WART) return new Item.Stack(Item.AWKWARD_POTION, 1);
            if (ingredientId == Item.FERMENTED_SPIDER_EYE) return make(Item.POTION_WEAKNESS, 180, 0);
            if (ingredientId == Item.GUNPOWDER) return new Item.Stack(Item.SPLASH_WATER_BOTTLE, 1);
            return null;
        }
        if (bid == Item.AWKWARD_POTION) {
            for (Def d : ALL) {
                if (d.brewIngredient == ingredientId) {
                    return make(d.drinkId, d.instant ? 0 : 180, 0);
                }
            }
            return null;
        }
        Def d = BY_ITEM.get(bid);
        if (d == null) return null;
        boolean splash = (bid == d.splashId);
        int curDur = (!d.instant && bottle.potionDurSec > 0) ? bottle.potionDurSec : (d.instant ? 0 : 180);
        int curAmp = Math.max(0, bottle.potionAmp);

        if (!splash && ingredientId == Item.GUNPOWDER) {
            return make(d.splashId, curDur, curAmp);
        }
        if (!d.instant && ingredientId == Item.REDSTONE && curAmp == 0) {
            for (int tier : DURATION_TIERS) {
                if (tier > curDur) return make(bid, tier, curAmp);
            }
            return null;
        }
        if (ingredientId == Item.GLOWSTONE_DUST && curAmp < 1 && (d.instant || curDur <= 180)) {
            return make(bid, d.instant ? 0 : 60, 1);
        }
        if (ingredientId == Item.FERMENTED_SPIDER_EYE) {
            int outId = 0;
            if (bid == Item.POTION_NIGHT_VISION || bid == Item.SPLASH_POTION_NIGHT_VISION) {
                outId = splash ? Item.SPLASH_POTION_INVISIBILITY : Item.POTION_INVISIBILITY;
            } else if (bid == Item.POTION_SWIFTNESS || bid == Item.SPLASH_POTION_SWIFTNESS
                    || bid == Item.POTION_LEAPING || bid == Item.SPLASH_POTION_LEAPING) {
                outId = splash ? Item.SPLASH_POTION_SLOWNESS : Item.POTION_SLOWNESS;
            } else if (bid == Item.POTION_HEALING || bid == Item.SPLASH_POTION_HEALING
                    || bid == Item.POTION_POISON || bid == Item.SPLASH_POTION_POISON) {
                outId = splash ? Item.SPLASH_POTION_HARMING : Item.POTION_HARMING;
            }
            if (outId > 0) {
                Def od = BY_ITEM.get(outId);
                return make(outId, (od != null && od.instant) ? 0 : curDur, curAmp);
            }
        }
        return null;
    }

    public static void applyToPlayer(World world, Entities entities, Player p, int itemId, int durSec, int amp, float scaleFactor) {
        if (p == null) return;
        if (itemId == Item.WATER_BOTTLE || itemId == Item.SPLASH_WATER_BOTTLE) {
            p.fireTicks = 0;
            return;
        }
        Def d = BY_ITEM.get(itemId);
        if (d == null) return;
        int effDurSec = (!d.instant && durSec > 0) ? durSec : 180;
        int ticks = Math.max(1, Math.round(effDurSec * 20f * scaleFactor));
        int a = Math.max(0, amp);
        if (d.effectId.equals("instant_health")) {
            float heal = 4f * (1 << Math.min(4, a)) * scaleFactor;
            p.health = Math.min(p.maxHealth(), p.health + heal);
            return;
        }
        if (d.effectId.equals("instant_damage")) {
            float dmg = 6f * (1 << Math.min(4, a)) * scaleFactor;
            p.hurt(world, entities, DamageSource.magic(), dmg, 0, 0, 0);
            return;
        }
        if (d.drinkId == Item.POTION_TURTLE_MASTER) {
            p.applyEffect("slowness", ticks, 3 + a, false);
            p.applyEffect("resistance", ticks, 2 + a, false);
            return;
        }
        p.applyEffect(d.effectId, ticks, a, false);
        if (d.secondEffectId != null) p.applyEffect(d.secondEffectId, ticks, a, false);
    }

    public static void applyToMob(World world, Entities entities, Entities.Mob m, Player thrower,
                                  int itemId, int durSec, int amp, float scaleFactor) {
        if (m == null || !m.alive()) return;
        if (itemId == Item.SPLASH_WATER_BOTTLE || itemId == Item.WATER_BOTTLE) {
            m.fireTicks = 0;
            if (m.type == Entities.MOB_BLAZE || m.type == Entities.MOB_ENDERMAN) {
                entities.hurtMob(m, 1f, 0, 0.1, 0, thrower, false, false, true);
            }
            return;
        }
        Def d = BY_ITEM.get(itemId);
        if (d == null) return;
        int effDurSec = (!d.instant && durSec > 0) ? durSec : 180;
        int ticks = Math.max(1, Math.round(effDurSec * 20f * scaleFactor));
        int a = Math.max(0, amp);
        boolean undead = MobRegistry.get(m.type).undead;
        if (d.effectId.equals("instant_health") || d.effectId.equals("instant_damage")) {
            boolean hurts = (d.effectId.equals("instant_health") && undead) || (d.effectId.equals("instant_damage") && !undead);
            if (hurts) {
                float dmg = 6f * (1 << Math.min(4, a)) * scaleFactor;
                entities.hurtMob(m, dmg, 0, 0.05, 0, thrower, false, false, true);
            } else {
                float heal = 4f * (1 << Math.min(4, a)) * scaleFactor;
                m.health = Math.min(m.maxHealth, m.health + heal);
            }
            return;
        }
        if (d.drinkId == Item.POTION_TURTLE_MASTER) {
            m.effects.put("slowness", new int[]{ticks, 3 + a});
            m.effects.put("resistance", new int[]{ticks, 2 + a});
            return;
        }
        m.effects.put(d.effectId, new int[]{ticks, a});
        if (d.effectId.equals("weakness")) m.weaknessTicks = Math.max(m.weaknessTicks, ticks);
        if (d.secondEffectId != null) m.effects.put(d.secondEffectId, new int[]{ticks, a});
    }
}
