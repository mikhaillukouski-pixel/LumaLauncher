package javacraft;
public class StructureTest {
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    public static void main(String[] args) {
        Block.init();Item.init();Recipes.init();Settings.difficulty=2;
        World w=new World("StructureTest",42,0);w.saveEnabled=false;
        int[] loc=StructureGen.findNearest(w.gen,"trial_chambers",0,0,0);
        int x=loc[0],y=loc[1],z=loc[2];
        for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)w.getOrCreateChunk((x>>4)+i,(z>>4)+j);
        int wing=(Noise.hash2(w.seed,x,z)&1)==0?1:-1;
        for(int d=-26;d<=26;d++)check(w.getBlock(x+d,y,z)==Block.AIR,"gallery "+d);
        for(int d=0;d<17;d++)check(w.getBlock(x,y,z+d*wing)==Block.AIR,"wing "+d);
        check(w.getOrCreateBarrel(x+9,y,z-4*wing).slots[2]!=null,"supplies");
        Player p=new Player();Entities e=new Entities();
        for(int room:new int[]{1,0}){
            int a=x+room*27,b=z+(room==0?wing*17:0),v=b+(room==0?wing*9:-8);
            check(w.getBlock(a,y,b)==Block.TRIAL_SPAWNER,"spawner");
            p.x=a+2.5;p.y=y;p.z=b+.5;p.health=20;
            if(room==0)p.applyEffect("bad_omen",1000,0,false);
            for(int stage=0;stage<2;stage++){
                w.tickTrials(p,e);
                check(e.mobs.size()==(room==0?3:2),"wave "+stage+" size "+e.mobs.size());
                for(Entities.Mob m:e.mobs)m.health=0;
                e.mobs.clear();
            }
            w.tickTrials(p,e);
            check(w.getMeta(a,y,b)==61,"cooldown");
            check(p.held()!=null && p.held().id==(room==0?Item.OMINOUS_TRIAL_KEY:Item.TRIAL_KEY),"key");
            check(w.unlockVault(a,y+1,v,p,e),"vault");
            check(!w.unlockVault(a,y+1,v,p,e),"repeat");
            for(int i=1;i<=60;i++){w.totalTicks=i*600;w.tickTrials(p,e);}
            check(w.getMeta(a,y,b)==0,"ready");
            java.util.Arrays.fill(p.inv,null);
        }
        w.close();
        System.out.println("OK trial rooms, supplies, ordinary and ominous waves, keys, vaults, cooldown");
    }
}
