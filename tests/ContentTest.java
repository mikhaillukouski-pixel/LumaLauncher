package javacraft;
import java.nio.file.*;
import java.util.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

public final class ContentTest {
    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
    public static void main(String[] args) throws Exception {
        check(glfwInit(),"GLFW");
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        long win = glfwCreateWindow(64,64,"content",0,0);
        check(win!=0,"context");
        glfwMakeContextCurrent(win);
        org.lwjgl.opengl.GL.createCapabilities();
        Block.init();
        Item.init();
        Recipes.init();
        new Renderer().init();
        Textures.upload();
        Textures.updateAnimations(0f);
        Textures.updateAnimations(0.35f);
        check(glGetError()==GL_NO_ERROR,"atlas upload");
        Set<String> keys = new HashSet<>();
        for (int id=1; id<Block.COUNT; id++) {
            if (!Block.exists[id]) continue;
            if(id>=Variants.WOOD){
                check(Item.exists[id] && Item.key[id]!=null && keys.add(Item.key[id]), "new block "+id+" "+Item.key[id]);
                check(Block.bounds(id,0)!=null, "bounds "+id);
                for(int tile:Block.tex[id]){
                    int[] px=Textures.pixels(tile);
                    check(!(px[0]==0xfff800f8 && px[8]==0xff101010),"missing face "+id);
                }
            } else if (id>=Block.FIRST_WOOD_DOOR) {
                check(Block.isWoodDoor(id) && Item.exists[id] && keys.add(Item.key[id]), "door "+id);
                check(!Block.isSlab(id) && !Block.isStairs(id), "door type");
                check(Arrays.equals(Block.bounds(id,4),Block.bounds(Block.OAK_DOOR,4)), "door bounds");
            } else if (id>=Block.STONE_STAIRS) {
                check(Item.isBlock(id) && Item.exists[id] && keys.add(Item.key[id]),"registration "+id);
                check(Block.isSlab(id) != Block.isStairs(id),"shape "+id);
                check(!Block.isFlammable(id),"flammable "+id);
                int base = Block.MASONRY[(id-Block.STONE_STAIRS)/2];
                check(Arrays.equals(Block.tex[base],Block.tex[id]),"faces "+id);
                int expected=id;
                check(Arrays.stream(Recipes.stonecut.get(base)).anyMatch(a->a[0]==expected && a[1]==(Block.isSlab(expected)?2:1)),"stonecut "+id);
            } else keys.add(Item.key[id]);
        }
        for (Recipes.R r : Recipes.list) {
            int g=Recipes.fitsGrid(r,2)?2:3;
            Item.Stack[] grid = new Item.Stack[g*g];
            for(int i=0;i<r.in.length;i++) if(r.in[i]!=0)
                grid[r.shapeless?i:i/r.w*g+i%r.w]=new Item.Stack(Recipes.previewItemId(r.in[i]),1);
            Item.Stack result=Recipes.match(grid,g);
            check(result!=null && result.id==r.out.id && result.count==r.out.count, "recipe "+Item.key[r.out.id]);
            Recipes.ingredientSummary(r);
        }
        UI ui=new UI();
        ui.init();
        Set<Integer> visible=new HashSet<>();
        for(int tab=0;tab<12;tab++){
            ui.creativeTab=tab;
            for(Item.Stack it:ui.filteredCreative())if(tab!=6)visible.add(it.id);
        }
        for(int id=Variants.WOOD;id<Item.MAX;id++)if(Item.exists[id] && (id<1200 || id>=1233))
            check(visible.contains(id),"missing creative tab "+id+" "+Item.key[id]);
        for(int fuel:new int[]{Item.COAL,Item.CHARCOAL})for(int ground:new int[]{Block.SOUL_SAND,Block.SOUL_SOIL}){
            Item.Stack[] torch=new Item.Stack[9];
            torch[0]=new Item.Stack(fuel,1);torch[3]=new Item.Stack(Item.STICK,1);torch[6]=new Item.Stack(ground,1);
            check(Recipes.match(torch,3).id==Block.SOUL_TORCH,"soul torch");
        }
        check(Recipes.match(new Item.Stack[]{new Item.Stack(Block.BIRCH_PLANKS,1),new Item.Stack(Block.SPRUCE_PLANKS,1),null,null},2)==null,"mixed plate");
        World w = new World("Test",37,0,1,0,false,false,false,false,2,new World.GameRules(),false,false,false);
        w.dir=Files.createTempDirectory("javacraft-shapes").toFile();
        Player p=new Player();
        p.y=70;
        Chunk c=new Chunk(0,0);
        w.chunks.put(World.chunkKey(0,0),c);
        int slab=Block.FIRST_WOOD_DOOR-1;
        c.set(4,64,4,slab);
        p.inv[0]=new Item.Stack(slab,3);
        World.RayHit h=w.raycast(4.5,66,4.5,0,-1,0,4,false);
        check(h!=null && h.ny==1 && h.block==slab,"lower slab hit");
        p.rightClick(w,new Entities(),h);
        check(w.getMeta(4,64,4)==2 && p.inv[0].count==2,"merge");
        check(p.blockDrop(slab,2,null).count==2,"double drop");
        check(p.blockDrop(slab,1,null).count==1,"single drop");
        c.set(6,64,6,Block.STONE);
        p.inv[0]=new Item.Stack(Block.FIRST_WOOD_DOOR,2);
        p.placeCooldown=0;
        p.rightClick(w,new Entities(),w.raycast(6.5,67,6.5,0,-1,0,4,false));
        check(c.get(6,65,6)==Block.FIRST_WOOD_DOOR && c.get(6,66,6)==Block.FIRST_WOOD_DOOR,"door placed");
        p.placeCooldown=0;
        World.RayHit door=new World.RayHit();
        door.x=6; door.y=66; door.z=6; door.block=Block.FIRST_WOOD_DOOR;
        p.rightClick(w,new Entities(),door);
        check((w.getMeta(6,65,6)&4)!=0 && (w.getMeta(6,66,6)&4)!=0,"door opens");
        check(!Block.isFlammable(Block.WARPED_PLANKS) && !Block.isFlammable(Block.CRIMSON_PLANKS),"fire");
        check(Block.grassSide[WorldGen.BIOME_DESERT]!=Block.grassSide[WorldGen.BIOME_TAIGA],"biome sides");
        for(int i=0;i<Variants.LOGS.length;i++){
            int planks=Variants.planks(i);
            Item.Stack[] recipe={new Item.Stack(planks,1),null,null,null};
            check(Recipes.match(recipe,2).id==Variants.part(i,0),"button "+i);
            check(Block.isButton(Variants.part(i,0)) && Block.isTrapdoor(Variants.part(i,4)),"wood types");
            check(Block.isSign(Variants.part(i,5)),"sign");
        }
        Entities entities=new Entities();
        int gate=Variants.part(3,3);
        c.set(8,65,8,gate);
        World.RayHit h2=new World.RayHit();
        h2.x=8;h2.y=65;h2.z=8;h2.block=gate;
        p.placeCooldown=0;p.rightClick(w,entities,h2);
        check(c.get(8,65,8)==gate && (w.getMeta(8,65,8)&4)!=0,"preserve gate");
        c.set(9,65,9,Variants.CRAFTER);c.setMeta(9,65,9,5);
        c.set(10,65,9,Block.CHEST);
        check(w.insertIntoContainer(9,65,9,new Item.Stack(Block.BIRCH_LOG,1),0),"input");
        w.redstone.scheduleTick(w,9,65,9,Variants.CRAFTER,1);
        w.totalTicks++;w.redstone.tick(w,entities);
        Item.Stack planks=w.getOrCreateChest(10,65,9).slots[0];
        check(planks!=null && planks.id==Block.BIRCH_PLANKS && planks.count==4,"crafter output");
        check(Item.empty(w.getOrCreateChest(9,65,9).slots[0]),"crafter input consumed");
        for(int f=0;f<4;f++)for(int j=0;j<9;j++){
            int raw=Variants.copper(f,j),waxed=Variants.copper(f+4,j);
            check(Variants.treatCopper(raw,true)==waxed && Variants.treatCopper(waxed,false)==raw,"wax");
        }
        c.set(11,65,11,Variants.SENSOR);
        w.activateSculkSensor(11,65,11,entities);
        check(c.get(11,65,11)==Variants.SENSOR && (w.getMeta(11,65,11)&1)!=0,"calibrated sensor");
        c.set(8,65,8,Variants.POT);
        h2.block=Variants.POT;
        p.inv[0]=new Item.Stack(Block.POPPY,2);
        p.placeCooldown=0;p.rightClick(w,entities,h2);
        check(Variants.potted(w.getMeta(8,65,8))==Block.POPPY && p.inv[0].count==1,"pot");
        p.placeCooldown=0;p.rightClick(w,entities,h2);
        check(w.getMeta(8,65,8)==0 && p.inv[0].count==2,"pot removal");
        c.set(8,65,8,Block.STONE);
        h2.block=Block.STONE;
        p.inv[0]=new Item.Stack(Item.HONEYCOMB,2);
        p.placeCooldown=0;p.rightClick(w,entities,h2);
        check(p.inv[0].count==2,"wax on stone");
        c.set(8,65,8,Block.COPPER_BLOCK);
        h2.block=Block.COPPER_BLOCK;
        p.placeCooldown=0;p.rightClick(w,entities,h2);
        check(c.get(8,65,8)==Variants.copper(4,0) && p.inv[0].count==1,"wax on copper");
        c.set(8,65,8,gate);
        for(int i=0;i<Variants.BOATS.length;i++){
            Entities.Boat b=new Entities.Boat(Variants.CHEST_BOAT+i,1,1,1,0);
            check(b.hasChest && b.chestData!=null && Item.baseBoat(b.itemId)==Variants.BOATS[i],"boat");
        }
        Chunk showcase=new Chunk(0,0);
        int n=0;
        for(int id=Variants.WOOD;id<Block.COUNT;id++)if(Block.exists[id]){
            showcase.set(n%16,70+(n/256)*3,(n/16)%16,id);
            n++;
        }
        Chunk[] nearby=new Chunk[9]; nearby[4]=showcase;
        Chunk.BuiltMesh mesh=Chunk.buildMeshOffThread(showcase,nearby,2,true,0);
        check(mesh.solidVerts>0 && mesh.signs.length>0 && mesh.sculkSensors.length>0,"variant mesh");
        mesh.free();
        System.out.println("OK new blocks "+n);
        int drip=Block.POINTED_DRIPSTONE;
        c.set(2,59,3,Block.STONE);
        c.set(2,60,3,drip); c.setMeta(2,60,3,1);
        check(p.collides(w,2.5,60,3.5),"solid stalagmite");
        check(!p.collides(w,2.5,60+11.0/16,3.5),"stand on tip");
        check(!p.collides(w,2.01,60,3.01),"free corner");
        check(entities.collidesMob(w,2.5,60,3.5,0.2f,1),"mob collision");
        check(w.raycast(2.5,62,3.5,0,-1,0,4,false,true).block==drip,"tip ray");
        check(w.raycast(2.05,62,3.05,0,-1,0,4,false,true).block==Block.STONE,"corner ray");
        c.set(3,59,3,Block.STONE);
        c.set(3,78,3,Block.STONE);
        for(int y=74;y<78;y++)c.set(3,y,3,drip);
        check(p.collides(w,3.5,73,3.5),"solid stalactite");
        for(int j=0;j<4;j++)check(w.blockBoxes(3,74+j,3)==Dripstone.fallingBoxes(j,4),"profile "+j);
        check(!Dripstone.supported(w,3,73,3,1),"opposite tips cannot support each other");
        w.setBlock(3,78,3,Block.AIR,0,true);
        w.tick(p,entities); w.tick(p,entities);
        check(entities.fallingBlocks.size()==1 && entities.fallingBlocks.get(0).dripLength==4,"detach whole column");
        for(int y=74;y<78;y++)check(c.get(3,y,3)==Block.AIR,"no floating fragments");
        for(int i=0;i<60 && !entities.fallingBlocks.isEmpty();i++)entities.tick(w,p);
        check(entities.fallingBlocks.isEmpty(),"impact");
        check(entities.drops.stream().filter(d->d.stack.id==drip).mapToInt(d->d.stack.count).sum()==4,"one drop per segment");
        w.setBlock(2,59,3,Block.AIR,0,true);
        w.tick(p,entities);w.tick(p,entities);
        check(c.get(2,60,3)==Block.AIR && entities.fallingBlocks.isEmpty(),"unsupported stalagmite breaks");
        System.out.println("OK dripstone collision, raycast, column fall and drops");
        int vine=Block.CAVE_VINES;
        check(Block.lightEmission(vine,0)==0 && Block.lightEmission(vine,1)==14,"vine light");
        check(Block.tex[Block.AZALEA][0]==Textures.get("block/azalea_plant") &&
                Block.tex[Block.FLOWERING_AZALEA][0]==Block.tex[Block.AZALEA][0],"azalea stems");
        check(Block.texVineBody!=Block.tex[vine][2] && Block.texVineBodyLit!=Block.texCaveVinesLit,"vine textures");
        Chunk orphan=new Chunk(0,0);
        orphan.set(1,70,1,vine); orphan.set(1,69,1,vine); orphan.initLocalLight();
        check(orphan.get(1,70,1)==0 && orphan.get(1,69,1)==0,"old orphan vines");
        w.setBlock(6,80,6,Block.MOSS_BLOCK,0,false);
        for(int vy=79;vy>=76;vy--)w.setBlock(6,vy,6,vine,vy==77?1:0,false);
        w.setBlock(6,78,6,Block.AIR,0,false);
        w.tick(p,entities);w.tick(p,entities);
        check(c.get(6,79,6)==vine && c.get(6,77,6)==0 && c.get(6,76,6)==0,"broken vine chain");
        check(entities.drops.stream().anyMatch(d->d.stack.id==Item.GLOW_BERRIES),"berry drop");
        check(Settings.keyAdvancements==org.lwjgl.glfw.GLFW.GLFW_KEY_L,"advancements key");
        System.out.println("OK azalea, vines, berry drops and advancements key");
        w.save(p);
        World loaded=World.load(w.dir,new Player());
        check(loaded.getOrCreateChunk(0,0).get(4,64,4)==slab && loaded.getMeta(4,64,4)==2,"reload");
        check(loaded.getBlock(11,65,11)==Variants.SENSOR && loaded.getBlock(8,65,8)==gate,"variant reload");
        loaded.close();
        w.close();
        World.deleteDir(w.dir);
        glfwDestroyWindow(win);
        glfwTerminate();
        System.out.println("OK shapes, atlas, save/load, recipes "+Recipes.list.size());
    }
}
