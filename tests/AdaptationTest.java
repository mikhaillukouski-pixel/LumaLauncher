package javacraft;
public final class AdaptationTest {
    static void check(boolean ok,String label) { if(!ok)throw new AssertionError(label); }
    public static void main(String[] args) throws Exception {
        Block.init();Item.init();Recipes.init();
        Player p=new Player();
        p.inv[0]=new Item.Stack(Item.NETHERITE_PICKAXE,1);
        check(!p.held().tooltipText().contains("100%"),"default tooltip");
        AdaptedMods.durability=true;
        check(p.held().tooltipText().contains("100%"),"durability");
        AdaptedMods.nutrition=true;
        check(new Item.Stack(Item.APPLE,1).tooltipText().contains("Насыщение"),"food");
        World w=new World("PortTest",42,0);w.saveEnabled=false;
        try {
            w.getOrCreateChunk(0,0);
            Entities e=new Entities();
            World.RayHit h=new World.RayHit();h.x=5;h.y=180;h.z=5;h.block=Block.DIAMOND_ORE;
            for(int x=5;x<=8;x++)w.setBlock(x,180,5,h.block,0,false);
            w.setBlock(9,180,5,Block.GOLD_ORE,0,false);
            AdaptedMods.veins=true;p.sneaking=true;
            for(int i=0;i<200 && w.getBlock(5,180,5)==h.block;i++)p.tickMining(w,e,h,true);
            check(w.getBlock(8,180,5)==Block.AIR&&w.getBlock(9,180,5)==Block.GOLD_ORE,"ore boundaries");
            check(p.held().damage==4&&w.stats.blocksMined[h.block]==4,"tool wear");
            AdaptedLoot.register("@block stone minecraft:diamond 1 3 3".split(" "));
            try{
                AdaptedLoot.register("@block stone minecraft:apple 1 1 1 unknown_item 1 1 1".split(" "));
                throw new AssertionError("unknown entry");
            }catch(IllegalArgumentException expected){}
            Item.Stack drop=p.blockDrop(Block.STONE,null);
            check(drop.id==Item.DIAMOND && drop.count==3,"atomic table");
            AdaptedLoot.register("@mob zombie minecraft:apple 1 2 2".split(" "));
            e.drops.clear();
            MobAI.dropMobLoot(e,w,e.spawnMob(Entities.MOB_ZOMBIE,w,5,181,5),p);
            check(e.drops.size()==1 && e.drops.get(0).stack.id==Item.APPLE && e.drops.get(0).stack.count==2,"mob loot");
            System.out.println("OK adaptations");
        } finally {w.close();}
    }
}
