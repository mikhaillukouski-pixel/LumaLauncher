package javacraft;
public class DrySpawnTest {
    static void check(World w, Player p) {
        int x=(int)Math.floor(p.x), y=(int)Math.floor(p.y), z=(int)Math.floor(p.z);
        for(int i=x-1;i<=x+1;i++) for(int j=z-1;j<=z+1;j++) {
            int below=w.getBlock(i,y-1,j);
            if(!w.drySpawnSpace(i,y,j) || !Block.solid[below] || Block.hasWater(below))
                throw new AssertionError(w.seed+" spawn "+i+" "+y+" "+j);
        }
    }
    static void trial(long seed,int type,int biome) {
        World w=new World("DrySpawnTest",seed,0,type,biome,true,false,false,false,2,new World.GameRules(),false,false,false);
        w.saveEnabled=false;
        Player p=new Player();
        p.resetForNewWorld(w);
        check(w,p);
        int x=(int)Math.floor(p.x),y=(int)p.y,z=(int)Math.floor(p.z);
        if(type==4 || seed==0) {
            w.setBlock(x,y,z,Block.WATER,0,false);
            p.respawn(w);
            check(w,p);
            if(w.getBlock(x,y,z)!=Block.WATER) throw new AssertionError("spawn overwritten");
        }
        w.close();
    }
    public static void main(String[] args) {
        Block.init(); Item.init(); Recipes.init();
        for(int type=0;type<=3;type++)for(int seed=0;seed<12;seed++)trial(seed,type,0);
        for(int biome:new int[]{6,10,11,33,34,35,36,37,38,39,40})trial(123,4,biome);
        System.out.println("OK 59 world starts, 15 flooded respawns");
    }
}
