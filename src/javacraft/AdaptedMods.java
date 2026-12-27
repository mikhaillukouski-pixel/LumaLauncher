package javacraft;

/** Opt-in hooks registered by Fabric client entrypoints. Inactive in safe mode. */
public final class AdaptedMods {
    private AdaptedMods() {}
    public static boolean nutrition, durability, hidePortal, protectTerrain, veins;
    public static float zoom = 1f;
    public static boolean smooth;
    public static Runnable camera;
    public static boolean playing;
    public static void updateCamera(boolean active) {
        playing = active;
        if (camera != null) camera.run();
        if (!active) { zoom = 1f; smooth = false; }
    }
}
