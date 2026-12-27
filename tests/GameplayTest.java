package javacraft;
import java.nio.file.*;
import java.util.Arrays;
import static org.lwjgl.glfw.GLFW.*;

public final class GameplayTest {
    static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
        System.out.println("OK " + name);
    }
    public static void main(String[] args) throws Exception {
        check(glfwInit(),"GLFW");
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        long window = glfwCreateWindow(64,64,"test",0,0);
        check(window!=0,"graphics context");
        glfwMakeContextCurrent(window);
        org.lwjgl.opengl.GL.createCapabilities();
        Arrays.fill(Item.maxStack,64);
        Recipes.fuel.put(Item.COAL,1600);
        World w = new World("Test", 37, 0, 1, 0, false,false,false,false,2,new World.GameRules(),false,false,false);
        w.dir = Files.createTempDirectory(Path.of("."), "javacraft-test").toFile();
        Player p = new Player();
        p.y = 70;
        Chunk c = new Chunk(0,0);
        w.chunks.put(World.chunkKey(0,0),c);
        c.set(2,64,2,Block.FURNACE);
        Item.Stack coal = new Item.Stack(Item.COAL, 4);
        check(w.insertIntoContainer(2,64,2,coal,-1),"top input");
        World.FurnaceData f = w.getOrCreateFurnace(2,64,2);
        check(f.input.id==Item.COAL && f.input.count==1 && f.fuel==null && coal.count==4,"input ownership");
        check(w.insertIntoContainer(2,64,2,coal,0) && f.fuel.count==1,"side fuel");
        f.fuel.count=64;
        check(!w.insertIntoContainer(2,64,2,coal,0) && f.input.count==1,"blocked fuel");
        c.set(3,64,2,Block.BREWING_STAND);
        check(w.insertIntoContainer(3,64,2,new Item.Stack(Item.NETHER_WART,1),-1),"brewing ingredient");
        check(w.insertIntoContainer(3,64,2,new Item.Stack(Item.WATER_BOTTLE,1),0),"brewing bottle");
        check(w.insertIntoContainer(3,64,2,new Item.Stack(Item.BLAZE_POWDER,1),0),"brewing fuel");
        check(!w.insertIntoContainer(3,64,2,coal,-1),"invalid ingredient");
        c.set(4,64,2,Block.COMPOSTER);
        check(w.insertIntoContainer(4,64,2,new Item.Stack(Item.WHEAT_SEEDS,1),-1) && c.getMeta(4,64,2)==1,"first seeds");
        for(int i=1;i<7;i++) w.addCompost(4,64,2,Item.PUMPKIN_PIE);
        check(c.getMeta(4,64,2)==7 && !w.addCompost(4,64,2,Item.PUMPKIN_PIE),"curing");
        f.fuel=new Item.Stack(Item.BUCKET,1);
        for(int x=2;x<=4;x++) {
            c.set(x,63,2,Block.HOPPER);
            w.hopperBlocks.add(World.blockKey(x,63,2));
        }
        Entities entities = new Entities();
        for(int i=0;i<24;i++) w.tick(p,entities);
        check(w.getOrCreateChest(2,63,2).slots[0].id==Item.BUCKET && f.fuel==null,"empty bucket");
        check(w.getOrCreateChest(3,63,2).slots[0].id==Item.WATER_BOTTLE,"bottle extraction");
        check(w.getOrCreateChest(4,63,2).slots[0].id==Item.BONE_MEAL && c.getMeta(4,64,2)==0,"bone meal");
        c.set(5,63,2,Block.HOPPER);
        w.hopperBlocks.add(World.blockKey(5,63,2));
        Item.Stack[] slots=w.getOrCreateChest(5,63,2).slots;
        for(int i=0;i<5;i++) slots[i]=new Item.Stack(Item.COAL,64);
        slots[4].count=60;
        entities.spawnDrop(5.5,64,2.5,new Item.Stack(Item.COAL,10));
        for(int i=0;i<8;i++) w.tick(p,entities);
        check(slots[4].count==64 && entities.drops.get(0).stack.count==6,"partial stack pickup");
        c.set(5,64,2,Block.COMPOSTER);
        c.setMeta(5,64,2,8);
        for(int i=0;i<8;i++) w.tick(p,entities);
        check(c.getMeta(5,64,2)==8,"full hopper preserves compost");
        Settings.difficulty=2;
        p.health=12; p.food=20; p.saturation=3;
        for(int i=0;i<10;i++) p.tickHunger(w,entities);
        check(p.health==12.5f && p.exhaustion==3,"partial recovery");
        p.exhaustion=4;
        p.tickHunger(w,entities);
        check(p.saturation==2 && p.food==20,"saturation before hunger");
        p.food=18; p.saturation=0; p.regenTimer=0;
        for(int i=0;i<80;i++) p.tickHunger(w,entities);
        check(p.health==13.5f,"slow recovery");
        w.gameRules.naturalRegeneration=false;
        for(int i=0;i<100;i++) p.tickHunger(w,entities);
        check(p.health==13.5f,"regeneration rule");
        p.inv[0]=new Item.Stack(Item.COAL,13);
        c.modified=true;
        w.save(p);
        w.save(p);
        Player q = new Player();
        World loaded=World.load(w.dir,q);
        check(loaded!=null && q.inv[0].count==13 && loaded.seed==37,"world reload");
        check(loaded.getOrCreateChunk(0,0).get(4,64,2)==Block.COMPOSTER,"chunk reload");
        check(loaded.getOrCreateChest(2,63,2).slots[0].id==Item.BUCKET,"hopper reload");
        loaded.close();
        w.close();
        World.deleteDir(w.dir);
        glfwDestroyWindow(window);
        glfwTerminate();
    }
}
