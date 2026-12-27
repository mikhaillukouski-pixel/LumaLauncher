package javacraft;

import java.util.*;

/** World-local milestones. Never infer progress from statistics (which include creative play). */
final class AdvancementProgress {
    private final World world;
    final Set<String> saved = new LinkedHashSet<>();
    final BitSet excluded = new BitSet();
    private final BitSet held = new BitSet(), previous = new BitSet();
    private double levitationY = Double.NaN, entryX = Double.NaN, entryZ, striderX = Double.NaN, striderZ;
    private double windY = Double.NaN, highY = Double.NaN;
    private int dimension = -1, ticks, windTicks;
    private boolean creative;
    private final Map<String,int[]> sites = new HashMap<>();
    private int regionX = Integer.MIN_VALUE, regionZ;
        static final Set<String> ADVENTURING_TIME = Set.of("badlands", "bamboo_jungle", "beach", "birch_forest", "cherry_grove", "cold_ocean", "dark_forest", "deep_cold_ocean", "deep_dark", "deep_frozen_ocean", "deep_lukewarm_ocean", "deep_ocean", "desert", "dripstone_caves", "eroded_badlands", "flower_forest", "forest", "frozen_ocean", "frozen_peaks", "frozen_river", "grove", "ice_spikes", "jagged_peaks", "jungle", "lukewarm_ocean", "lush_caves", "mangrove_swamp", "meadow", "mushroom_fields", "ocean", "old_growth_birch_forest", "old_growth_pine_taiga", "old_growth_spruce_taiga", "plains", "river", "savanna", "savanna_plateau", "snowy_beach", "snowy_plains", "snowy_slopes", "snowy_taiga", "sparse_jungle", "stony_peaks", "stony_shore", "sunflower_plains", "swamp", "taiga", "warm_ocean", "windswept_forest", "windswept_gravelly_hills", "windswept_hills", "windswept_savanna", "wooded_badlands");
    static final Set<String> KILL_ALL_MOBS = Set.of("blaze", "bogged", "breeze", "cave_spider", "creeper", "drowned", "elder_guardian", "ender_dragon", "enderman", "endermite", "evoker", "ghast", "guardian", "hoglin", "husk", "magma_cube", "phantom", "piglin", "piglin_brute", "pillager", "ravager", "shulker", "silverfish", "skeleton", "slime", "spider", "stray", "vex", "vindicator", "witch", "wither", "wither_skeleton", "zoglin", "zombie", "zombie_villager", "zombified_piglin");
    static final Set<String> BALANCED_DIET = Set.of("apple", "baked_potato", "beef", "beetroot", "beetroot_soup", "bread", "carrot", "chicken", "chorus_fruit", "cod", "cooked_beef", "cooked_chicken", "cooked_cod", "cooked_mutton", "cooked_porkchop", "cooked_rabbit", "cooked_salmon", "cookie", "dried_kelp", "enchanted_golden_apple", "glow_berries", "golden_apple", "golden_carrot", "honey_bottle", "melon_slice", "mushroom_stew", "mutton", "poisonous_potato", "porkchop", "potato", "pufferfish", "pumpkin_pie", "rabbit", "rabbit_stew", "rotten_flesh", "salmon", "spider_eye", "suspicious_stew", "sweet_berries", "tropical_fish");
    static final Set<String> BRED_ALL_ANIMALS = Set.of("armadillo", "axolotl", "bee", "camel", "cat", "chicken", "cow", "donkey", "fox", "frog", "goat", "hoglin", "horse", "llama", "mooshroom", "mule", "ocelot", "panda", "pig", "rabbit", "sheep", "sniffer", "strider", "turtle", "wolf");
    static final Set<String> EXPLORE_NETHER = Set.of("basalt_deltas", "crimson_forest", "nether_wastes", "soul_sand_valley", "warped_forest");
    static final Set<String> ALL_EFFECTS = Set.of("absorption", "bad_omen", "blindness", "conduit_power", "darkness", "dolphins_grace", "fire_resistance", "glowing", "haste", "hero_of_the_village", "hunger", "infested", "invisibility", "jump_boost", "levitation", "mining_fatigue", "nausea", "night_vision", "oozing", "poison", "raid_omen", "regeneration", "resistance", "slow_falling", "slowness", "speed", "strength", "trial_omen", "water_breathing", "weakness", "weaving", "wind_charged", "wither");
    static final Set<String> ALL_POTIONS = Set.of("fire_resistance", "infested", "invisibility", "jump_boost", "night_vision", "oozing", "poison", "regeneration", "resistance", "slow_falling", "slowness", "speed", "strength", "water_breathing", "weakness", "weaving", "wind_charged");
    private static final Set<String> TRIMS = Set.of("rib","silence","snout","spire","tide","vex","ward","wayfinder");
    private static final Set<String> LOCAL_BIOMES = new HashSet<>(Arrays.asList(WorldGen.BIOME_KEYS));
    static { LOCAL_BIOMES.retainAll(ADVENTURING_TIME); }

    AdvancementProgress(World world) { this.world=world; }

    void restore(List<String> entries) {
        for (String e:entries) {
            if(e.startsWith("@gm1/")) {
                try { int i=Integer.parseInt(e.substring(5)); if(i>0 && i<Item.key.length) excluded.set(i); }
                catch(NumberFormatException ignored) {}
                continue;
            }
            if (e.startsWith("@")) { saved.add(e.substring(1)); continue; }
            var n=AdvancementBook.find(e);
            if(n!=null) world.advancements.add(n.id());
            else saved.add("legacy/"+e);
        }
    }

    void clear() { saved.removeIf(s->!s.startsWith("legacy/")); }
    void revoke(String id) { saved.removeIf(s->s.startsWith(id+"/")); }
    int count(String id) {
        int count=0;
        String prefix=id+"/";
        for(String s:saved) if(s.startsWith(prefix)) count++;
        return count;
    }
    static int goal(String id) {
        return switch(id) {
            case "adventuring_time" -> LOCAL_BIOMES.size();
            case "explore_nether" -> EXPLORE_NETHER.size();
            case "balanced_diet" -> BALANCED_DIET.size();
            case "bred_all_animals" -> BRED_ALL_ANIMALS.size();
            case "kill_all_mobs" -> KILL_ALL_MOBS.size();
            case "complete_catalogue" -> 11;
            case "whole_pack" -> 9;
            case "leash_all_frog_variants" -> 3;
            case "trim_with_all_exclusive_armor_patterns" -> 8;
            default -> 0;
        };
    }
    void part(String id, String key) {
        if(world.gameMode==1 || world.advancements.contains(id)) return;
        if(saved.add(id+"/"+key) && count(id)>=goal(id)) give(id);
    }
    private void give(String id) { if(!world.advancements.contains(id)) world.grantAdvancement(id); }
    void eat(int id) {
        give("husbandry_root");
        if(Item.key[id]!=null && BALANCED_DIET.contains(Item.key[id])) part("balanced_diet",Item.key[id]);
    }
    void trim(int id) {
        String key=Item.key[id];
        if(key==null || !key.endsWith("_armor_trim_smithing_template")) return;
        give("trim_with_any_armor_pattern");
        String pattern=key.split("_")[0];
        if(TRIMS.contains(pattern)) part("trim_with_all_exclusive_armor_patterns",pattern);
    }
    void tame(Entities.Mob m) {
        give("tame_an_animal");
        if(m.type==MobRegistry.CAT) part("complete_catalogue",""+m.variant);
        if(m.type==MobRegistry.WOLF) part("whole_pack",""+m.variant);
    }
    void breed(int type) {
        give("breed_an_animal");
        String k=MobRegistry.get(type).key;
        if(BRED_ALL_ANIMALS.contains(k)) part("bred_all_animals",k);
    }
    void kill(Entities.Mob m) {
        if(world.gameMode==1) return;
        give("adventure_root");
        if(world.currentEntities!=null) for (var ally:world.currentEntities.mobs) {
            if(ally.type==MobRegistry.AXOLOTL && ally.alive() && ally.axolotlTarget==m) {
                give("kill_axolotl_target"); break;
            }
        }
        String k=MobRegistry.get(m.type).key;
        if(KILL_ALL_MOBS.contains(k)) { give("kill_a_mob"); part("kill_all_mobs",k); }
        if(m.type==MobRegistry.GHAST && world.dimension==0) give("uneasy_alliance");
        if(!world.advancements.contains("kill_mob_near_sculk_catalyst") &&
                near((int)Math.floor(m.x),(int)Math.floor(m.y),(int)Math.floor(m.z),8,Block.SCULK_CATALYST))
            give("kill_mob_near_sculk_catalyst");
    }
    boolean near(int x,int y,int z,int r,int block) {
        for(int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++) for(int dy=-r;dy<=r;dy++)
            if(dx*dx+dy*dy+dz*dz<=r*r && world.getBlock(x+dx,y+dy,z+dz)==block) return true;
        return false;
    }
    private void scan(Item.Stack[] a) { for(var s:a) if(!Item.empty(s)) held.set(s.id); }
    private void snapshot(Player p) {
        held.clear(); scan(p.inv); scan(p.armor); scan(p.offhand);
    }
    void resetSession(Player p) {
        snapshot(p); previous.clear(); previous.or(held);
        if(world.gameMode==1) excluded.or(held);
        creative=false;
        dimension=world.dimension;
        windY=levitationY=entryX=striderX=highY=Double.NaN;
        sites.clear(); regionX=Integer.MIN_VALUE;
    }
    private void inventory(Player p) {
        snapshot(p);
        excluded.and(held);
        if(held.equals(previous)) return;
        int netherite=0, lights=0;
        boolean newArmor=false, newLights=false;
        for(int i=held.nextSetBit(1);i>=0;i=held.nextSetBit(i+1)) {
            String key=Item.key[i]; if(key==null) continue;
            if(excluded.get(i)) continue;
            boolean fresh=!previous.get(i);
            if(key.endsWith("_froglight")) { lights++; newLights|=fresh; }
            if(key.startsWith("netherite_") && Item.isArmor(i)) { netherite++; newArmor|=fresh; }
            if(!fresh) continue;
            switch(key) {
                case "crafting_table" -> give("root");
                case "cobblestone","cobbled_deepslate","blackstone" -> give("mine_stone");
                case "stone_pickaxe" -> give("upgrade_tools");
                case "iron_ingot" -> give("smelt_iron");
                case "iron_pickaxe" -> give("iron_tools");
                case "diamond" -> give("mine_diamond");
                case "iron_helmet","iron_boots","iron_chestplate","iron_leggings" -> give("obtain_armor");
                case "diamond_helmet","diamond_boots","diamond_chestplate","diamond_leggings" -> give("shiny_gear");
                case "lava_bucket","dragon_breath","dragon_egg","elytra" -> give(key);
                case "obsidian" -> give("form_obsidian");
                case "blaze_rod","ancient_debris","crying_obsidian","netherite_hoe","sniffer_egg" -> give("obtain_"+key);
                case "wither_skeleton_skull" -> give("get_wither_skull");
                default -> { if(key.endsWith("_pottery_sherd")) give("salvage_sherd"); }
            }
        }
        if(netherite==4 && newArmor) give("netherite_armor");
        if(lights==3 && newLights) give("froglights");
        previous.clear(); previous.or(held);
    }
    void enterNether(Player p) { entryX=p.x; entryZ=p.z; }
    void wind(Player p) {
        if(world.gameMode!=1) { windY=p.y; windTicks=40; }
    }
    void tick(Player p, Entities entities) {
        if(world.gameMode==1) { creative=true; return; }
        if(creative) { resetSession(p); excluded.or(held); }
        if(!p.alive()) return;
        inventory(p);
        int x=(int)Math.floor(p.x), y=(int)Math.floor(p.y), z=(int)Math.floor(p.z);
        if(world.dimension!=dimension) {
            if(world.dimension==1) { give("nether_root"); give("enter_the_nether");  }
            if(world.dimension==2) { give("end_root"); give("enter_the_end"); }
            if(world.dimension==0 && dimension==1 && Math.hypot(p.x-entryX,p.z-entryZ)>=7000) give("fast_travel");
            if(world.dimension!=1) entryX=Double.NaN;
            dimension=world.dimension;
            sites.clear(); regionX=Integer.MIN_VALUE;
            highY=levitationY=striderX=windY=Double.NaN;
        }
        if(p.hasEffect("levitation")) {
            if(Double.isNaN(levitationY)) levitationY=p.y;
            if(p.y-levitationY>=50) give("levitate");
        } else levitationY=Double.NaN;
        if(p.onGround && windTicks<38) windTicks=0;
        if(windTicks>0 && --windTicks>0 && p.y-windY>=7) { give("who_needs_rockets"); windTicks=0; }
        if(p.y>=319 && !p.flying && !p.gliding) highY=p.y;
        if(p.onGround || p.inWater || p.gliding || p.flying || p.onLadder) {
            if(!p.gliding && !p.flying && !p.onLadder && p.y<=-59 && highY-p.y>=379) give("fall_from_world_height");
            if(p.y<319 || p.flying || p.gliding) highY=Double.NaN;
        }
        if(p.hasLeatherBoots() && (world.getBlock(x,y-1,z)==Block.POWDER_SNOW || world.getBlock(x,y,z)==Block.POWDER_SNOW))
            give("walk_on_powder_snow_with_leather_boots");
        if(p.ridingMob!=null && p.ridingMob.type==MobRegistry.STRIDER && world.dimension==0 &&
                world.getBlock(x,(int)Math.floor(p.ridingMob.y-0.1),z)==Block.LAVA) {
            if(Double.isNaN(striderX)) { striderX=p.x;striderZ=p.z; }
            if(Math.hypot(p.x-striderX,p.z-striderZ)>=50) give("ride_strider_in_overworld_lava");
        } else striderX=Double.NaN;
        if(p.usingSpyglass && entities!=null) {
            var dir=p.lookDir();
            var hit=world.raycast(p.x,p.eyeY(),p.z,dir.x,dir.y,dir.z,100,false);
            var mob=entities.raycastMob(p.x,p.eyeY(),p.z,dir.x,dir.y,dir.z,hit==null?100:hit.dist);
            if(mob!=null) switch(mob.type) {
                case MobRegistry.PARROT -> give("spyglass_at_parrot");
                case MobRegistry.GHAST -> give("spyglass_at_ghast");
                case MobRegistry.ENDER_DRAGON -> give("spyglass_at_dragon");
            }
        }
        if((ticks++%5)!=0) return;
        if(p.sneaking && p.onGround && (p.x!=p.prevX || p.z!=p.prevZ) && !world.advancements.contains("avoid_vibration")
                && near(x,y,z,8,Block.SCULK_SENSOR)) give("avoid_vibration");
        if(p.hasEffect("fire_resistance") && ALL_POTIONS.stream().allMatch(p::hasEffect)) {
            give("all_potions");
            if(ALL_EFFECTS.stream().allMatch(p::hasEffect)) give("all_effects");
        }
        int b=world.getBiome(x,z);
        if(world.dimension==0 && y<50) b=world.gen.undergroundBiome(x,y,z,b);
        if(b>=0 && b<WorldGen.BIOME_KEYS.length) {
            String biome=WorldGen.BIOME_KEYS[b];
            if(biome.equals("mountains")) biome="windswept_hills";
            if(world.dimension==0 && LOCAL_BIOMES.contains(biome)) part("adventuring_time",biome);
            if(world.dimension==1 && EXPLORE_NETHER.contains(biome)) part("explore_nether",biome);
        }
        if(world.generateStructures) checkSites(x,y,z);
    }

    private void checkSites(int x,int y,int z) {
        if(regionX!=(x>>6) || regionZ!=(z>>6)) {
            regionX=x>>6; regionZ=z>>6; sites.clear();
            String[] types=switch(world.dimension) {
                case 1 -> new String[]{"fortress","bastion"};
                case 2 -> new String[]{"end_city"};
                default -> new String[]{"stronghold","trial_chambers"};
            };
            for(String type:types) sites.put(type,StructureGen.findNearest(world.gen,type,x,z,world.dimension));
        }
        if(at("fortress",x,y,z,44,16)) give("find_fortress");
        if(at("bastion",x,y,z,25,24)) give("find_bastion");
        if(at("end_city",x,y,z,24,64)) give("find_end_city");
        if(at("stronghold",x,y,z,32,14)) give("follow_ender_eye");
        if(at("trial_chambers",x,y,z,27,12)) give("minecraft_trials_edition");
    }
    boolean at(String type,int x,int y,int z,int radius,int dy) {
        int[] c=sites.get(type);
        return c!=null && c.length>=3 && Math.abs(x-c[0])<=radius && Math.abs(z-c[2])<=radius && Math.abs(y-c[1])<=dy;
    }
    void craft(int result, Item.Stack[] grid) {
        if(result!=Block.DECORATED_POT) return;
        int n=0;
        for(var s:grid) if(!Item.empty(s) && Item.key[s.id]!=null && Item.key[s.id].endsWith("_pottery_sherd")) n++;
        if(n==4) give("craft_decorated_pot_using_only_sherds");
    }
    void placed(int block,int x,int y,int z) {
        if(world.gameMode==1) return;
        if(block==Block.NETHER_WART_CROP) give("plant_seed");
        if(block==Block.COMPARATOR || block==Block.COMPARATOR_ON) {
            int face=2+(world.getMeta(x,y,z)&3);
            if(world.getBlock(x-Chunk.DX[face],y,z-Chunk.DZ[face])==Block.CHISELED_BOOKSHELF) give("read_power_of_chiseled_bookshelf");
        }
        if(block==Block.BEACON) beacon(x,y,z);
        if(base(block) && !world.advancements.contains("create_full_beacon")) {
            for(int i=1;i<=4;i++) for(int dx=-i;dx<=i;dx++) for(int dz=-i;dz<=i;dz++)
                if(world.getBlock(x+dx,y+i,z+dz)==Block.BEACON) beacon(x+dx,y+i,z+dz);
        }
    }
    private boolean base(int b) {
        return b==Block.IRON_BLOCK || b==Block.GOLD_BLOCK || b==Block.DIAMOND_BLOCK ||
               b==Block.EMERALD_BLOCK || b==Block.NETHERITE_BLOCK;
    }
    private void beacon(int x,int y,int z) {
        for(int dy=y+1;dy<Chunk.MAX_Y;dy++) if(Block.opaque[world.getBlock(x,dy,z)]) return;
        for(int i=1;i<=4;i++) {
            for(int dx=-i;dx<=i;dx++) for(int dz=-i;dz<=i;dz++)
                if(!base(world.getBlock(x+dx,y-i,z+dz))) return;
            if(i==1) give("create_beacon");
            if(i==4) give("create_full_beacon");
        }
    }
}
