package fairmont.mixin;
import fairmont.Instinct;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
abstract class MindMixin implements Instinct.Carrier {
    @Unique private Instinct fairmont$memory;
    public Instinct fairmont$mind(){
        if(fairmont$memory==null)fairmont$memory=new Instinct();
        return fairmont$memory;
    }
    @Inject(method="tick",at=@At("TAIL"))
    private void fairmont$think(CallbackInfo ci){
        var m=(MobEntity)(Object)this;
        if(!m.getWorld().isClient)fairmont$mind().update(m);
    }
    @Inject(method="writeCustomDataToNbt",at=@At("TAIL"))
    private void fairmont$save(NbtCompound t,CallbackInfo ci){
        if(fairmont$memory!=null){var n=new NbtCompound();fairmont$memory.save(n);t.put("FairmontBehavior",n);}
    }
    @Inject(method="readCustomDataFromNbt",at=@At("TAIL"))
    private void fairmont$load(NbtCompound t,CallbackInfo ci){
        if(t.contains("FairmontBehavior"))fairmont$mind().load(t.getCompound("FairmontBehavior"));
    }
}
