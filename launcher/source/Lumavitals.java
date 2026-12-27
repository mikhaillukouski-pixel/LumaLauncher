package luma.mods;
import javacraft.*;
public final class Lumavitals implements net.fabricmc.api.ClientModInitializer {
    public void onInitializeClient() {
        ModHud.add(0xff9876, g -> "Жизнь "+(int)Math.ceil(g.player.health)+"  /  Еда "+(int)Math.ceil(g.player.food)+"  /  Броня "+g.player.armorPoints());
    }
}