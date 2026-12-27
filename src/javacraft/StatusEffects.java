package javacraft;

import java.util.LinkedHashMap;
import java.util.Locale;

/** Complete Minecraft 1.21.1 Status Effect registry (all 39 mob effects). */
public final class StatusEffects {
    public static final class Def {
        public final String id;
        public final String nameRu;
        public final String iconKey;
        public final boolean beneficial;
        public final boolean instant;
        public final int color;

        Def(String id, String nameRu, boolean beneficial, boolean instant, int color) {
            this.id = id;
            this.nameRu = nameRu;
            this.iconKey = id;
            this.beneficial = beneficial;
            this.instant = instant;
            this.color = color;
        }
    }

    public static final LinkedHashMap<String, Def> ALL = new LinkedHashMap<>();

    private static void reg(String id, String nameRu, boolean beneficial, boolean instant, int color) {
        ALL.put(id, new Def(id, nameRu, beneficial, instant, color));
    }

    static {
        // 19 Beneficial Effects
        reg("speed", "Скорость", true, false, 0xFF33EBFF);
        reg("haste", "Спешка", true, false, 0xFFD9C043);
        reg("strength", "Сила", true, false, 0xFFFFC700);
        reg("instant_health", "Мгновенное исцеление", true, true, 0xFFF82423);
        reg("jump_boost", "Прыгучесть", true, false, 0xFFFDFF84);
        reg("regeneration", "Регенерация", true, false, 0xFFCD5CAB);
        reg("resistance", "Сопротивление", true, false, 0xFF9146F0);
        reg("fire_resistance", "Огнестойкость", true, false, 0xFFFF9900);
        reg("water_breathing", "Подводное дыхание", true, false, 0xFF98DAC0);
        reg("invisibility", "Невидимость", true, false, 0xFFF6F6F6);
        reg("night_vision", "Ночное зрение", true, false, 0xFFC2FF66);
        reg("health_boost", "Прилив здоровья", true, false, 0xFFF87D23);
        reg("absorption", "Поглощение", true, false, 0xFF2552A5);
        reg("saturation", "Насыщение", true, true, 0xFFF82423);
        reg("luck", "Удача", true, false, 0xFF59C106);
        reg("slow_falling", "Медленное падение", true, false, 0xFFF3CFB9);
        reg("conduit_power", "Сила источника", true, false, 0xFF1DC2D1);
        reg("dolphins_grace", "Грация дельфина", true, false, 0xFF88A3BE);
        reg("hero_of_the_village", "Герой деревни", true, false, 0xFF44FF44);

        // 20 Harmful / Neutral / 1.21 Effects
        reg("slowness", "Замедление", false, false, 0xFF8BAFE0);
        reg("mining_fatigue", "Утомление", false, false, 0xFF4A4217);
        reg("instant_damage", "Моментальный урон", false, true, 0xFFA9656A);
        reg("nausea", "Тошнота", false, false, 0xFF551D4A);
        reg("blindness", "Слепота", false, false, 0xFF1F1F23);
        reg("hunger", "Голод", false, false, 0xFF587653);
        reg("weakness", "Слабость", false, false, 0xFF484D48);
        reg("poison", "Отравление", false, false, 0xFF87A363);
        reg("wither", "Иссушение", false, false, 0xFF736156);
        reg("levitation", "Левитация", false, false, 0xFFCEFFFF);
        reg("unluck", "Невезение", false, false, 0xFFC0A44D);
        reg("glowing", "Свечение", false, false, 0xFF94A061);
        reg("darkness", "Тьма", false, false, 0xFF292721);
        reg("bad_omen", "Дурное знамение", false, false, 0xFF0B6138);
        reg("raid_omen", "Знамение набега", false, false, 0xFFDE4058);
        reg("trial_omen", "Испытание предзнаменования", false, false, 0xFF16A6A6);
        reg("wind_charged", "Ветряной заряд", false, false, 0xFFBDC9FF);
        reg("weaving", "Плетение", false, false, 0xFF78695A);
        reg("oozing", "Слизь", false, false, 0xFF99FFA3);
        reg("infested", "Заражение", false, false, 0xFF8C9B8C);
    }

    public static String normalizeId(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("minecraft:")) s = s.substring(10);
        return s;
    }

    public static Def get(String id) { return ALL.get(normalizeId(id)); }
    public static String[] allKeys() { return ALL.keySet().toArray(new String[0]); }
}
