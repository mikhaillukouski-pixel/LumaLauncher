package javacraft;
public class NightSpawnTest {
    static int count(World w, Player p, long time, int difficulty, boolean enabled) {
        w.time=time;
        Settings.difficulty=difficulty;
        w.gameRules.doMobSpawning=enabled;
        Entities e=new Entities();
        e.rand.setSeed(42);
        for(int i=0;i<2000;i++) MobAI.trySpawnMobs(e,w,p,false);
        for(Entities.Mob m:e.mobs) {
            double distance=Math.hypot(m.x-p.x,m.z-p.z);
            if(distance<24 || distance>128 || m.y<65 || m.y>65.1 || m.x<0)
                throw new AssertionError("Invalid spawn position "+m.x+" "+m.y+" "+m.z);
        }
        if (time==18000 && difficulty>0 && enabled) {
            long snowy=e.mobs.stream().filter(m -> m.z<0).count();
            System.out.println("snow="+snowy+" grass="+(e.mobs.size()-snowy));
            if(snowy==0 || snowy==e.mobs.size())throw new AssertionError("mixed surface");
        }
        return (int)e.mobs.stream().filter(m -> m.hostile || m.type==Entities.MOB_ENDERMAN).count();
    }
    public static void main(String[] args) {
        Block.init(); Item.init();
        Player p=new Player();
        World w=new World("Night test",42,1);
        w.saveEnabled=false;
        w.spawnX=w.spawnZ=p.x=p.z=0; p.y=65;
        for(int i=-4;i<4;i++)for(int j=-4;j<4;j++) {
            Chunk c=new Chunk(i,j);
            w.chunks.put(World.chunkKey(i,j),c);
            for(int x=0;x<16;x++)for(int z=0;z<16;z++) {
                c.setBiome(x,z,WorldGen.BIOME_PLAINS);
                c.set(x,64,z,Block.GRASS);
                c.set(x,65,z,j<0?Block.SNOW_LAYER:Block.SHORT_GRASS);
                if (j<0 && (x&1)==0) c.set(x,70,z,Block.SPRUCE_LEAVES);
                c.setSkyLight(x,65,z,15);
                c.setSkyLight(x,66,z,15);
                if(i<0)c.setBlockLight(x,65,z,1);
            }
        }
        int day=count(w,p,6000,2,true),night=count(w,p,18000,2,true);
        int peaceful=count(w,p,18000,0,true),disabled=count(w,p,18000,2,false);
        System.out.println("day="+day+" night="+night+" peaceful="+peaceful+" disabled="+disabled);
        w.close();
        if(day!=0 || night==0 || night>18 || peaceful!=0 || disabled!=0) throw new AssertionError("spawning");
    }
}
