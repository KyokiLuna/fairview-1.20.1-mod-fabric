package fairmont.mixin;
import fairmont.CityClient;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Keyboard.class)
abstract class ControlMixin {
    @Inject(method="onKey",at=@At("HEAD"),cancellable=true)
    private void fairmont$input(long window,int key,int scan,int action,int mods,CallbackInfo ci){
        if(CityClient.shortcut(window,key,scan,action,mods))ci.cancel();
    }
}
