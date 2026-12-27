package luma.compat;
import javacraft.Chunk;
import javacraft.RenderAddon;
import java.nio.ByteBuffer;
import java.util.List;
import org.joml.FrustumIntersection;
import net.caffeinemc.mods.sodium.client.render.viewport.frustum.SimpleFrustum;
import net.caffeinemc.mods.sodium.client.render.chunk.SharedQuadIndexBuffer.IndexType;
import net.caffeinemc.mods.sodium.client.util.sorting.RadixSort;

public final class SodiumParts implements RenderAddon {
    private SimpleFrustum view;
    private Chunk[] refs=new Chunk[0];
    private int[] order=new int[0],distance=new int[0];
    private long tests,sorts,quads;
    public void beginView(FrustumIntersection frustum){view=new SimpleFrustum(frustum);}
    public boolean visible(float x,float y,float z,float X,float Y,float Z){
        tests++;
        return view.testAab(x,y,z,X,Y,Z);
    }
    public void sort(List<Chunk> chunks,int cx,int cz){
        int n=chunks.size();
        if(n<2)return;
        if(order.length!=n){order=new int[n];distance=new int[n];refs=new Chunk[n];}
        for(int i=0;i<n;i++){
            Chunk c=chunks.get(i);
            int dx=c.cx-cx,dz=c.cz-cz;
            order[i]=i;
            distance[i]=dx*dx+dz*dz;
            refs[i]=c;
        }
        RadixSort.sortIndirect(order,distance,true);
        for(int i=0;i<n;i++)chunks.set(i,refs[order[i]]);
        java.util.Arrays.fill(refs,null);
        sorts++;
    }
    public void indices(ByteBuffer buffer,int count){
        IndexType.INTEGER.createIndexBuffer(buffer,count);
        quads+=count;
    }
    public String statistics(){return "Sodium components: AABB="+tests+" sorts="+sorts+" indexedQuads="+quads;}
}