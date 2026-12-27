package javacraft;

/** Profiles shared by the chunk mesh, detached columns, collision and picking. */
final class Dripstone {
    private static final int ID = Block.POINTED_DRIPSTONE;
    static final int TIP=0, NECK=1, MIDDLE=2, BASE=3, JOIN=4;
    private static final float[][][][] profiles = new float[2][5][][];
    static {
        // Pairs of height and diameter, in sixteenths, starting at the support.
        profile(TIP, 4,6, 4,4, 3,2);
        profile(NECK, 8,10, 8,8);
        profile(MIDDLE, 16,10);
        profile(BASE, 4,14, 6,12, 6,10);
        profile(JOIN, 6,6, 6,4, 4,2);
    }

    private static void profile(int shape, int... steps) {
        for(int up=0;up<2;up++){
            float[][] boxes=new float[steps.length/2][];
            float start=0;
            for(int i=0;i<boxes.length;i++){
                float end=start+steps[2*i]/16f, left=0.5f-steps[2*i+1]/32f;
                boxes[i]=new float[]{left,up==1?start:1-end,left,1-left,up==1?end:1-start,1-left};
                start=end;
            }
            profiles[up][shape]=boxes;
        }
    }

    static int shape(Chunk c,int x,int y,int z,int meta){
        int dy=(meta&1)==1?1:-1;
        if(c.get(x,y+dy,z)!=ID)return TIP;
        if(((c.getMeta(x,y+dy,z)^meta)&1)!=0)return JOIN;
        if(c.get(x,y+2*dy,z)!=ID || ((c.getMeta(x,y+2*dy,z)^meta)&1)!=0)return NECK;
        return c.get(x,y-dy,z)==ID?MIDDLE:BASE;
    }

    static float[][] boxes(Chunk c,int x,int y,int z,int meta){
        return profiles[meta&1][shape(c,x,y,z,meta)];
    }

    static float[][] fallingBoxes(int part,int length){
        return profiles[0][part==0?TIP:part==1?NECK:part==length-1?BASE:MIDDLE];
    }

    static boolean supported(World w,int x,int y,int z,int meta){
        int sy=y+((meta&1)==1?-1:1);
        int support=w.getBlock(x,sy,z);
        if(support==ID)return ((w.getMeta(x,sy,z)^meta)&1)==0;
        if(!Block.solid[support])return false;
        float[] b=w.blockCollisionBounds(x,sy,z);
        return b!=null && b[0]<=0.375f && b[3]>=0.625f && b[2]<=0.375f && b[5]>=0.625f
                && ((meta&1)==1 ? b[4]>=1 : b[1]<=0);
    }

    static void detach(World w,Entities e,int x,int y,int z,int meta){
        boolean up=(meta&1)!=0;
        int dy=up?1:-1, n=0;
        while(w.getBlock(x,y+n*dy,z)==ID && ((w.getMeta(x,y+n*dy,z)^meta)&1)==0)n++;
        // Remove the free end first, so neighbour updates never detach part of the column twice.
        for(int i=n-1;i>=0;i--)w.setBlock(x,y+i*dy,z,Block.AIR,0,false);
        if(e==null || n==0)return;
        if(up){
            if(w.gameRules.doTileDrops)drop(e,x+0.5,y+0.2,z+0.5,n);
        }else{
            Entities.FallingBlock column=new Entities.FallingBlock(ID,0,x,y-n+1,z);
            column.dripLength=n;
            e.fallingBlocks.add(column);
        }
    }

    static void drop(Entities e,double x,double y,double z,int n){
        while(n>0){
            int count=Math.min(64,n);
            e.spawnDrop(x,y,z,new Item.Stack(ID,count));
            n-=count;
        }
    }
}
