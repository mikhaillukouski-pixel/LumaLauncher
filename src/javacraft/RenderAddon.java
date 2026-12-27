package javacraft;
import java.nio.ByteBuffer;
import java.util.List;
import org.joml.FrustumIntersection;

/** Optional client-side rendering services, installed before the GL context is created. */
public interface RenderAddon {
    void beginView(FrustumIntersection view);
    boolean visible(float x,float y,float z,float X,float Y,float Z);
    void sort(List<Chunk> chunks,int cx,int cz);
    void indices(ByteBuffer buffer,int quads);
    String statistics();

    final class Registry {
        private static RenderAddon current;
        public static RenderAddon get(){return current;}
        public static void register(RenderAddon addon){
            if(current!=null)throw new IllegalStateException("Renderer already registered");
            current=java.util.Objects.requireNonNull(addon);
        }
    }
}