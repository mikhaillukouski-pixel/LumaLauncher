package luma.mods;
import javacraft.*;
public final class Lumabreath implements net.fabricmc.api.ClientModInitializer {
    public void onInitializeClient() {
        ModHud.add(0x63d9ff, g -> g.player.air>=300?null:"Воздух  "+Math.max(0,g.player.air/3)+"%");
    }
}