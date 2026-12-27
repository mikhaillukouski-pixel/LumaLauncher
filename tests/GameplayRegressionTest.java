package javacraft;
import java.lang.reflect.Method;

public class GameplayRegressionTest {
    static void check(boolean ok,String msg) { if (!ok) throw new AssertionError(msg); }

    static void lever() throws Exception {
        Method emit = Chunk.class.getDeclaredMethod("emitLever",GL.VB.class,Chunk[].class,
                int.class,int.class,int.class,int.class,int.class,int.class,int.class);
        emit.setAccessible(true);
        GL.VB vb = new GL.VB(2048);
        try {
            for (int face=0; face<6; face++) for(int state:new int[]{0,8}) {
                vb.reset();
                emit.invoke(null,vb,new Chunk[9],0,0,0,0,0,Block.LEVER,face|state);
                float[] bounds = Block.bounds(Block.LEVER,face|state);
                check(vb.verts==48,"lever mesh");
                for(int v=0;v<48;v++) for(int axis=0;axis<3;axis++) {
                    float pos=vb.buf.getFloat(v*Chunk.VERT_BYTES+axis*4);
                    check(pos>=bounds[axis]-.001 && pos<=bounds[axis+3]+.001,"lever hitbox "+face+" "+state);
                }
            }
        } finally { vb.free(); }
    }

    public static void main(String[] args) throws Exception {
        Block.init(); Item.init(); Recipes.init();
        lever();
        check(Block.opacity[Block.SNOW_LAYER]==0,"snow shade");
        World w=new World("test",42,0);
        w.saveEnabled=false;
        Entities e=new Entities();
        e.rand.setSeed(42);
        e.spawnDrop(0,10,0,new Item.Stack(Block.DIRT,48),0,0,0,2);
        e.spawnDrop(.6,10,0,new Item.Stack(Block.DIRT,16),0,0,0,10);
        e.spawnDrop(.3,10,0,new Item.Stack(Block.DIRT,1));
        e.spawnDrop(.4,11,0,new Item.Stack(Block.DIRT,1));
        e.spawnDrop(.4,10,0,new Item.Stack(Block.STONE,1));
        e.mergeDrops(w);
        check(e.drops.size()==4 && e.drops.get(0).stack.count==64 && e.drops.get(0).pickupDelay==10,"drop merge");
        Player p=new Player();
        check(p.blockDrop(Block.TALL_GRASS,new Item.Stack(Item.SHEARS,1)).count==2,"shears");
        Item.Stack[] grid=new Item.Stack[9];
        grid[0]=new Item.Stack(Item.GUNPOWDER,1);
        grid[1]=new Item.Stack(Item.RED_DYE,1);
        Item.Stack star=Recipes.match(grid,3);
        check(star.id==Item.FIREWORK_STAR,"star");
        grid[1]=new Item.Stack(Item.PAPER,1);
        Item.Stack plain=Recipes.match(grid,3);
        check(plain.count==3 && plain.damage==0,"plain rockets");
        grid[2]=star;
        for(int i=1;i<=3;i++) {
            if(i>1)grid[i+1]=grid[0].copy();
            Item.Stack rocket=Recipes.match(grid,3);
            check(Item.rocketFlight(rocket.damage)==i && Item.rocketStars(rocket.damage)==1 && !plain.same(rocket),"variant");
            int ticks=Item.rocketLife(rocket.damage,e.rand);
            check(ticks>=10*(i+1) && ticks<=10*(i+1)+11,"duration");
        }
        p.x=5;p.y=150;p.z=5;p.vy=-.1;p.onGround=false;
        p.inv[p.selected]=plain;
        p.rightClick(w,e,null);
        check(plain.count==3 && e.fireworks.isEmpty(),"no launch into thin air");
        p.armor[1]=new Item.Stack(Item.ELYTRA,1);
        p.handleKeyPress(Settings.keyJump,w,e);
        p.handleKeyPress(Settings.keyJump,w,e);
        check(p.gliding,"flight start");
        p.rightClick(w,e,null);
        check(plain.count==2 && p.fireworkBoostTicks>=20 && e.fireworks.get(0).attached,"boost");
        p.tick(w,e,false);
        check(p.vz<-.5,"boost direction");
        Player q=new Player();q.gliding=true;q.vz=p.vz;q.vy=p.vy;
        for(int i=0;i<30;i++)p.updateFrame(1f/30);
        for(int i=0;i<144;i++)q.updateFrame(1f/144);
        check(Math.abs(p.elytraRotZ-q.elytraRotZ)<.0001,"fps");
        Method tick=Entities.class.getDeclaredMethod("tickFireworks",World.class,Player.class);
        tick.setAccessible(true);
        float hp=p.health;
        for(int i=0;i<35;i++)tick.invoke(e,w,p);
        check(e.fireworks.isEmpty() && p.health==hp,"plain rocket damage");
        e.spawnFirework(p.x,p.y,p.z,0,0,0,false,true,Recipes.match(grid,3).damage);
        for(int i=0;i<55;i++)tick.invoke(e,w,p);
        check(p.health<hp,"star rocket damage");
        Chunk ground=new Chunk(0,0);
        w.chunks.put(World.chunkKey(0,0),ground);
        for(int x=0;x<16;x++)for(int z=0;z<16;z++){
            ground.set(x,64,z,Block.DIRT);
            ground.set(x,65,z,Block.SHORT_GRASS);
        }
        Entities blast=new Entities(); blast.rand.setSeed(42);
        blast.spawnExplosion(w,8,65,8,4,null,false,true);
        int broken=0, collected=0;
        for(int x=0;x<16;x++)for(int z=0;z<16;z++)if(ground.get(x,64,z)==Block.AIR)broken++;
        for(Entities.Drop d:blast.drops){
            check(d.stack.id!=Block.SHORT_GRASS && d.stack.count<=16,"blast stacks");
            if(d.stack.id==Block.DIRT)collected+=d.stack.count;
        }
        check(broken>16 && collected==broken,"blast conservation");
        System.out.println("TNT dirt="+broken+" stacks="+blast.drops.size());
        w.close();
        System.out.println("OK lever x12, snow, merge, shears, rockets, elytra");
    }
}
