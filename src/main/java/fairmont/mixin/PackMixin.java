package fairmont.mixin;
import fairmont.Workshop;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(HandledScreen.class)
abstract class PackMixin {
    @Shadow protected int x,y,backgroundWidth,backgroundHeight;
    @Shadow public abstract ScreenHandler getScreenHandler();
    @Inject(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screen/ingame/HandledScreen;drawBackground(Lnet/minecraft/client/gui/DrawContext;FII)V",shift=At.Shift.AFTER))
    private void fairmont$pack(DrawContext g,int mx,int my,float delta,CallbackInfo ci){
        var self=(HandledScreen<?>)(Object)this;
        Workshop.render(getScreenHandler(),g,x,y,backgroundWidth,backgroundHeight,mx,my,self.getTitle().getString());
    }
    @Inject(method="render",at=@At("TAIL"))
    private void fairmont$lid(DrawContext g,int mx,int my,float delta,CallbackInfo ci){
        Workshop.flap(getScreenHandler(),g,x,y,backgroundWidth,backgroundHeight);
    }
    @Inject(method="drawForeground",at=@At("HEAD"),cancellable=true)
    private void fairmont$labels(CallbackInfo ci){
        if(Workshop.enabled(getScreenHandler())&&Workshop.full(getScreenHandler()))ci.cancel();
    }
    @Inject(method="removed",at=@At("HEAD"))
    private void fairmont$close(CallbackInfo ci){Workshop.forget();}
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void fairmont$open(double mx,double my,int b,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci){
        if(Workshop.opening(getScreenHandler(),0))ci.setReturnValue(true);
    }
}
