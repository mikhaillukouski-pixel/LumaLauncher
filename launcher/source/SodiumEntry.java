package luma;
import javacraft.RenderAddon;
import java.nio.file.*;
import java.net.*;
import java.nio.*;
import java.security.*;
import java.util.*;

public final class SodiumEntry implements net.fabricmc.api.ClientModInitializer {
    static final String HASH="76C151DEFAFCEE9AEDCDFAEE142BC9CA426BD2B2CCCD15994E10C5A4ED8D7E0C3E2B38466CD3B4810D125908A091576F6E5E9908BE016DC62FB6C23843E4F8A0";
    public void onInitializeClient(){
        try{
            Path base=Path.of("launcher","compat"),jar=base.resolve("sodium.jar");
            if(Files.size(jar)>32_000_000||!MessageDigest.isEqual(HexFormat.of().parseHex(HASH),
                    MessageDigest.getInstance("SHA-512").digest(Files.readAllBytes(jar))))
                throw new IllegalStateException("Expected Modrinth P6SEPTir");
            var child=new URLClassLoader(new URL[]{jar.toUri().toURL(),base.resolve("fastutil.jar").toUri().toURL(),
                    base.resolve("adapter.jar").toUri().toURL()},RenderAddon.class.getClassLoader());
            var type=child.loadClass("luma.compat.SodiumParts").asSubclass(RenderAddon.class);
            var probe=type.getConstructor().newInstance();
            probe.beginView(new org.joml.FrustumIntersection(new org.joml.Matrix4f()));
            if(!probe.visible(0,0,0,1,1,1))throw new IllegalStateException("Frustum test");
            probe.indices(ByteBuffer.allocate(24).order(ByteOrder.nativeOrder()),1);
            child.loadClass("it.unimi.dsi.fastutil.ints.IntArrays");
            child.loadClass("net.caffeinemc.mods.sodium.client.util.sorting.RadixSort");
            var backend=type.getConstructor().newInstance();
            RenderAddon.Registry.register(backend);
            System.out.println("Luma: Sodium 0.8.15 components active (partial adapter)");
            Runtime.getRuntime().addShutdownHook(new Thread(()->System.out.println(backend.statistics())));
        }catch(Exception|LinkageError e){
            System.err.println("Luma: Sodium adapter unavailable. Using JavaCraft renderer.");
            e.printStackTrace();
        }
    }
}