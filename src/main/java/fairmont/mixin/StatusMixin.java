package fairmont.mixin;
import fairmont.CityClient;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class)
abstract class StatusMixin {
    @Inject(method="renderStatusBars",at=@At("HEAD"),cancellable=true)
    private void fairmont$status(CallbackInfo ci){if(CityClient.active())ci.cancel();}
    @Inject(method="renderExperienceBar",at=@At("HEAD"),cancellable=true)
    private void fairmont$experience(CallbackInfo ci){if(CityClient.active())ci.cancel();}
    @Inject(method="renderHotbar",at=@At("HEAD"),cancellable=true)
    private void fairmont$tools(float delta,net.minecraft.client.gui.DrawContext g,CallbackInfo ci){
        if(CityClient.active()){fairmont.Overlay.pockets(g);ci.cancel();}
    }
}
