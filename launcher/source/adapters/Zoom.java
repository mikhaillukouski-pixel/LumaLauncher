package luma.adapters;
import javacraft.AdaptedMods;
import com.logicalgeekboy.logical_zoom.LogicalZoom;
import com.logicalgeekboy.logical_zoom.mixin.LogicalZoomMixin;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
public final class Zoom implements net.fabricmc.api.ClientModInitializer {
    public void onInitializeClient(){
        new LogicalZoom().onInitializeClient();
        var handler=new LogicalZoomMixin();
        AdaptedMods.camera=()->{
            var result=new CallbackInfoReturnable<Double>("fov",true,1.0);
            handler.getZoomLevel(result);
            AdaptedMods.zoom=result.getReturnValue().floatValue();
            AdaptedMods.smooth=net.minecraft.class_310.method_1551().field_1690.field_1914;
        };
    }
}
