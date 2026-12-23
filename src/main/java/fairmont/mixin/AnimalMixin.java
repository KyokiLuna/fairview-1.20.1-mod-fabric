package fairmont.mixin;

import fairmont.*;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class AnimalMixin implements Anatomy.Host {
    @Unique private Body fairmont$history;
    public Body fairmont$body(){
        if(fairmont$history==null)fairmont$history=new Body();
        return fairmont$history;
    }
    @Inject(method="tick",at=@At("TAIL"))
    private void fairmont$update(CallbackInfo ci){
        if((Object)this instanceof AnimalEntity a&&!a.getWorld().isClient&&(fairmont$history!=null||a.isSubmergedInWater()))
            Anatomy.animalTick(a,fairmont$body());
    }
    @Inject(method="writeCustomDataToNbt",at=@At("TAIL"))
    private void fairmont$write(NbtCompound n,CallbackInfo ci){
        if(fairmont$history!=null)n.put("FairmontAnatomy",fairmont$history.save());
    }
    @Inject(method="readCustomDataFromNbt",at=@At("TAIL"))
    private void fairmont$read(NbtCompound n,CallbackInfo ci){
        if(n.contains("FairmontAnatomy"))fairmont$body().load(n.getCompound("FairmontAnatomy"));
    }
}
