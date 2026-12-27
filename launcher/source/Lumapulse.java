package luma.mods;
import javacraft.*;
public final class Lumapulse implements net.fabricmc.api.ClientModInitializer {
    public void onInitializeClient() {
        ModHud.add(0x72f2cc, g -> g.fps+" FPS");
    }
}