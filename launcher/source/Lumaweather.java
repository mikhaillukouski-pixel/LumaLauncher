package luma.mods;
import javacraft.*;
public final class Lumaweather implements net.fabricmc.api.ClientModInitializer {
    public void onInitializeClient() {
        ModHud.add(0x9ecaff, g -> g.world.dimension==1?"Незер":g.world.dimension==2?"Край":"День "+(1+g.world.time/24000)+"  /  "+(g.world.thundering?"Гроза":g.world.raining?"Дождь":"Ясно"));
    }
}