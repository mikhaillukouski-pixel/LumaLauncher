package luma.mods;
import javacraft.*;
public final class Lumahome implements net.fabricmc.api.ClientModInitializer {
    public void onInitializeClient() {
        ModHud.add(0xe9c785, g -> g.world.dimension!=0?null:"До спавна  "+Math.round(Math.hypot(g.world.spawnX-g.player.x,g.world.spawnZ-g.player.z))+" м");
    }
}