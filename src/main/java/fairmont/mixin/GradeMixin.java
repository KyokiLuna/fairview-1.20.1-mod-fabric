package fairmont.mixin;
import fairmont.Grade;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameRenderer.class)
abstract class GradeMixin {
    @Inject(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/GameRenderer;renderWorld(FJLnet/minecraft/client/util/math/MatrixStack;)V",shift=At.Shift.AFTER))
    private void fairmont$film(float delta,long nanos,boolean tick,CallbackInfo ci){Grade.render(delta);}
}
