package javacraft;

/**
 * Typed Minecraft 1.21.1 DamageSource describing mitigation flags, source position, axe disable & fall metadata.
 */
public final class DamageSource {
    public enum Kind {
        GENERIC,
        MOB_ATTACK,
        PLAYER_ATTACK,
        PROJECTILE,
        EXPLOSION,
        FALL,
        FIRE,
        IN_FIRE,
        LAVA,
        MAGMA,
        CAMPFIRE,
        SOUL_CAMPFIRE,
        DROWN,
        SUFFOCATION,
        FREEZE,
        CACTUS,
        SWEET_BERRY,
        STARVE,
        POISON,
        WITHER,
        MAGIC,
        FALLING_ANVIL,
        FALLING_STALACTITE,
        VOID,
        LIGHTNING,
        SONIC_BOOM,
        MACE_SMASH,
        CRAMMING,
        FLY_INTO_WALL
    }

    public final Kind kind;
    public final boolean bypassesArmor;
    public final boolean bypassesShield;
    public final boolean bypassesEffects;
    public final boolean bypassesTotem;
    public final boolean isFire;
    public final boolean isExplosion;
    public final boolean isProjectile;
    public final boolean isFall;
    public final boolean hasSrcPos;
    public final double srcX, srcY, srcZ;
    public final boolean axeAttack;
    public final int axeEfficiency;
    public final float fallDistance;
    public String attackerName;

    private DamageSource(Kind kind, boolean bypassesArmor, boolean bypassesShield, boolean bypassesEffects,
                         boolean bypassesTotem, boolean isFire, boolean isExplosion, boolean isProjectile,
                         boolean isFall, boolean hasSrcPos, double srcX, double srcY, double srcZ,
                         boolean axeAttack, int axeEfficiency, float fallDistance) {
        this.kind = kind;
        this.bypassesArmor = bypassesArmor;
        this.bypassesShield = bypassesShield;
        this.bypassesEffects = bypassesEffects;
        this.bypassesTotem = bypassesTotem;
        this.isFire = isFire;
        this.isExplosion = isExplosion;
        this.isProjectile = isProjectile;
        this.isFall = isFall;
        this.hasSrcPos = hasSrcPos;
        this.srcX = srcX;
        this.srcY = srcY;
        this.srcZ = srcZ;
        this.axeAttack = axeAttack;
        this.axeEfficiency = axeEfficiency;
        this.fallDistance = fallDistance;
    }

    public DamageSource withAttacker(String name) {
        this.attackerName = name;
        return this;
    }

    public static DamageSource mobAttack(double sx, double sy, double sz, boolean axe, int eff, String attackerName) {
        return new DamageSource(Kind.MOB_ATTACK, false, false, false, false,
                false, false, false, false, true, sx, sy, sz, axe, eff, 0f).withAttacker(attackerName);
    }

    public static DamageSource mobAttack(double sx, double sy, double sz, boolean axe, int eff) {
        return new DamageSource(Kind.MOB_ATTACK, false, false, false, false,
                false, false, false, false, true, sx, sy, sz, axe, eff, 0f);
    }

    public static DamageSource mobAttack(double sx, double sy, double sz) {
        return mobAttack(sx, sy, sz, false, 0);
    }

    public static DamageSource mobAttack(String attackerName) {
        return new DamageSource(Kind.MOB_ATTACK, false, false, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f).withAttacker(attackerName);
    }

    public static DamageSource mobAttack() {
        return new DamageSource(Kind.MOB_ATTACK, false, false, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource playerAttack(double sx, double sy, double sz, boolean axe, int eff) {
        return new DamageSource(Kind.PLAYER_ATTACK, false, false, false, false,
                false, false, false, false, true, sx, sy, sz, axe, eff, 0f);
    }

    public static DamageSource projectile(double sx, double sy, double sz) {
        return new DamageSource(Kind.PROJECTILE, false, false, false, false,
                false, false, true, false, true, sx, sy, sz, false, 0, 0f);
    }

    public static DamageSource explosion(double sx, double sy, double sz) {
        return new DamageSource(Kind.EXPLOSION, false, false, false, false,
                false, true, false, false, true, sx, sy, sz, false, 0, 0f);
    }

    public static DamageSource explosion() {
        return new DamageSource(Kind.EXPLOSION, false, false, false, false,
                false, true, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource fall() {
        return new DamageSource(Kind.FALL, true, true, false, false,
                false, false, false, true, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource fire() {
        return new DamageSource(Kind.FIRE, true, true, false, false,
                true, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource inFire() {
        return new DamageSource(Kind.IN_FIRE, false, true, false, false,
                true, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource lava() {
        return new DamageSource(Kind.LAVA, false, true, false, false,
                true, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource magma() {
        return new DamageSource(Kind.MAGMA, false, true, false, false,
                true, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource campfire() {
        return new DamageSource(Kind.CAMPFIRE, false, true, false, false,
                true, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource soulCampfire() {
        return new DamageSource(Kind.SOUL_CAMPFIRE, false, true, false, false,
                true, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource drown() {
        return new DamageSource(Kind.DROWN, true, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource suffocation() {
        return new DamageSource(Kind.SUFFOCATION, true, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource freeze() {
        return new DamageSource(Kind.FREEZE, true, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource cactus() {
        return new DamageSource(Kind.CACTUS, false, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource sweetBerry() {
        return new DamageSource(Kind.SWEET_BERRY, false, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource starve() {
        return new DamageSource(Kind.STARVE, true, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource poison() {
        return new DamageSource(Kind.POISON, true, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource wither() {
        return new DamageSource(Kind.WITHER, true, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource magic() {
        return new DamageSource(Kind.MAGIC, true, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource fallingAnvil(float fallDistance, double sx, double sy, double sz) {
        return new DamageSource(Kind.FALLING_ANVIL, false, false, false, false,
                false, false, false, false, true, sx, sy, sz, false, 0, fallDistance);
    }

    public static DamageSource fallingStalactite() {
        return new DamageSource(Kind.FALLING_STALACTITE, false, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource outOfWorld() {
        return new DamageSource(Kind.VOID, true, true, true, true,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource generic() {
        return new DamageSource(Kind.GENERIC, false, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource lightning() {
        return new DamageSource(Kind.LIGHTNING, false, true, false, false,
                true, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource sonicBoom() {
        return sonicBoom(null);
    }

    public static DamageSource sonicBoom(String attackerName) {
        return new DamageSource(Kind.SONIC_BOOM, true, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f).withAttacker(attackerName);
    }

    public static DamageSource maceSmash(String attackerName) {
        return new DamageSource(Kind.MACE_SMASH, false, false, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f).withAttacker(attackerName);
    }

    public static DamageSource cramming() {
        return new DamageSource(Kind.CRAMMING, true, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public static DamageSource flyIntoWall() {
        return new DamageSource(Kind.FLY_INTO_WALL, false, true, false, false,
                false, false, false, false, false, 0, 0, 0, false, 0, 0f);
    }

    public String deathMessageRu(String playerName) {
        String n = (playerName != null && !playerName.isEmpty()) ? playerName : "Игрок";
        switch (kind) {
            case MOB_ATTACK:
                return attackerName != null ? n + " был убит существом " + attackerName : n + " был убит";
            case PLAYER_ATTACK:
                return attackerName != null ? n + " был убит игроком " + attackerName : n + " был убит игроком";
            case PROJECTILE:
                return attackerName != null ? n + " был застрелен существом " + attackerName : n + " был застрелен";
            case EXPLOSION:
                return attackerName != null ? n + " взорвался от " + attackerName : n + " взорвался";
            case FALL:
                return n + " разбился насмерть";
            case IN_FIRE:
                return n + " сгорел в огне";
            case FIRE:
                return n + " сгорел";
            case LAVA:
                return n + " решил поплавать в лаве";
            case MAGMA:
                return n + " обнаружил, что пол — это лава";
            case CAMPFIRE:
            case SOUL_CAMPFIRE:
                return n + " превратился в барбекю";
            case DROWN:
                return n + " утонул";
            case SUFFOCATION:
                return n + " задохнулся в стене";
            case FREEZE:
                return n + " замёрз насмерть";
            case CACTUS:
                return n + " искололся до смерти";
            case SWEET_BERRY:
                return n + " укололся о куст сладких ягод насмерть";
            case STARVE:
                return n + " умер от голода";
            case POISON:
                return n + " был отравлен насмерть";
            case WITHER:
                return n + " иссушился насмерть";
            case MAGIC:
                return n + " был убит магией";
            case FALLING_ANVIL:
                return n + " был раздавлен падающей наковальней";
            case FALLING_STALACTITE:
                return n + " был пронзён падающим сталактитом";
            case VOID:
                return n + " выпал из мира";
            case LIGHTNING:
                return n + " был поражён молнией";
            case SONIC_BOOM:
                return attackerName != null ? n + " был уничтожен звуковым ударом от " + attackerName : n + " был уничтожен звуковой волной";
            case MACE_SMASH:
                return attackerName != null ? n + " был сокрушён булавой " + attackerName : n + " был сокрушён булавой";
            case CRAMMING:
                return n + " был раздавлен в тесноте";
            case FLY_INTO_WALL:
                return n + " испытал кинетическую энергию";
            default:
                return n + " умер";
        }
    }
}
