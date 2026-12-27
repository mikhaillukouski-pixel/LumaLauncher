package javacraft;
import java.util.Random;
public class DeepCaveTest {
    public static void main(String[] args) throws Exception {
        Block.init();Item.init();
        WorldGen gen=new WorldGen(42);
        var geode=WorldGen.class.getDeclaredMethod("placeAmethystGeodes",Chunk.class);
        geode.setAccessible(true);
        var decorate=TreeGen.class.getDeclaredMethod("decorateCavesAndSprings",Chunk.class,int[][].class,Random.class,long.class);
        decorate.setAccessible(true);
        int forms=0,sculk=0,growth=0,patches=0;
        SurfaceBuilder sb=new SurfaceBuilder(new XoroshiroRandom(42));
        for(int i=-20;i<20;i++)for(int j=-20;j<20;j++){
            if(Math.floorMod(Noise.hash2(42L^0xAE74576E0DEL,i,j),24)!=0)continue;
            Chunk c=new Chunk(i,j);
            geode.invoke(gen,c);
            for(short block:c.blocks) if(block!=Block.AIR)throw new AssertionError("free floating geode");
            int[][] heights=new int[16][16];
            double[][][] climate=new double[16][16][6];
            for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                for(int y=-63;y<=80;y++) if(y<=-35||y>=-22)c.set(x,y,z,y<0?Block.DEEPSLATE:Block.STONE);
                heights[x][z]=80;climate[x][z][3]=-.8;
            }
            sb.applySurfaceRules(c,gen.biomeSource,climate,heights,new XoroshiroRandom(42));
            decorate.invoke(null,c,heights,new Random(42),42L);
            for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                if(c.get(x,-35,z)==Block.SCULK)sculk++;
                if(c.get(x,-22,z)==Block.SCULK)throw new AssertionError("ceiling");
                int id=c.get(x,-34,z);
                if(id==Block.SCULK_SENSOR||id==Block.SCULK_CATALYST||id==Block.SCULK_SHRIEKER)growth++;
            }
            patches++;
            geode.invoke(gen,c);
            int a=0,b=0,k=0;
            for(short block:c.blocks){if(block==Block.AMETHYST_BLOCK)a++;if(block==Block.CALCITE)b++;if(block==Block.SMOOTH_BASALT)k++;}
            if(a>0 && b>0 && k>0)forms++;
        }
        System.out.printf("sites %d geodes %d sculk %d growth %d%n",patches,forms,sculk,growth);
        if(forms==0 || sculk==0 || growth==0 || growth>sculk/20)throw new AssertionError();
    }
}
