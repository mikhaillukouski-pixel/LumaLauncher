package javacraft;
public class CaveSurfaceTest {
    static boolean checker(Chunk c,int x,int y,int z) {
        boolean wet=c.get(x,y,z)==Block.WATER;
        for(int i=0;i<4;i++) for(int j=0;j<4;j++) {
            int b=c.get(x+i,y,z+j);
            if((b==Block.WATER)!=(wet==((i+j)%2==0)) || (b!=Block.WATER && !Block.solid[b]))return false;
        }
        return true;
    }
    public static void main(String[] args) {
        Block.init();Item.init();
        int sand=0,checks=0,wet=0,top=0;
        for(int biome:new int[]{WorldGen.BIOME_DESERT,WorldGen.BIOME_PLAINS,WorldGen.BIOME_BEACH,
                WorldGen.BIOME_BADLANDS,WorldGen.BIOME_SNOWY_SLOPES,WorldGen.BIOME_OCEAN}){
            WorldGen g=new WorldGen(42,4,biome,false);
            for(int i=-4;i<4;i++)for(int j=1;j<=4;j++){
                Chunk c=new Chunk(i,j);g.generate(c);
                for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                    int roof=0;
                    for(int y=c.maxY;y>=-54;y--){
                        int b=c.get(x,y,z);
                        if(Block.solid[b] && !Block.isLeaves(b) && !Block.isLog(b))roof++;
                        if(b==Block.SAND && biome==WorldGen.BIOME_DESERT && roof<=4)top++;
                        if(roof>16 && (b==Block.SAND || b==Block.SANDSTONE || b==Block.RED_SAND || b==Block.SNOW_BLOCK))sand++;
                        if(b==Block.WATER && y<45) {
                            wet++;
                            if(x<=12 && z<=12 && checker(c,x,y,z))checks++;
                        }
                    }
                }
            }
        }
        System.out.printf("192 chunks, buried surface blocks %d, 4x4 checkerboards %d, underground water %d, desert sand %d%n",sand,checks,wet,top);
        if(sand!=0 || checks!=0 || wet==0 || top==0) throw new AssertionError();
    }
}
