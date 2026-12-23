package fairmont.mixin;
import fairmont.*;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw,float pitch);
    @Shadow protected abstract void moveBy(double x,double y,double z);
    @Shadow public abstract Vec3d getPos();
    @Shadow protected abstract void setPos(Vec3d pos);

    @Inject(method="update",at=@At("HEAD"))
    private void fairmont$align(BlockView world,Entity entity,boolean third,boolean reverse,float tick,CallbackInfo ci){
        var player=MinecraftClient.getInstance().player;
        if(player!=null&&entity instanceof Jeff j){
            j.setYaw(player.getYaw());j.prevYaw=j.getYaw();
            j.setPitch(player.getPitch());j.prevPitch=j.getPitch();
        }
    }
    @Inject(method="update",at=@At("TAIL"))
    private void fairmont$offset(BlockView world,Entity entity,boolean third,boolean reverse,float tick,CallbackInfo ci){
        if(entity.getVehicle() instanceof Motor car){
            setRotation(car.getYaw(tick)+(reverse?180:0),third?12:2);
            var center=car.getLerpedPos(tick).add(0,car.getHeight()<1.4?2.06:1.33,0);
            setPos(center);if(third){moveBy(-5,1,0);
                var wall=world.raycast(new RaycastContext(center,getPos(),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,entity));
                if(wall.getType()!=HitResult.Type.MISS)setPos(wall.getPos().lerp(center,.08));}
            return;
        }
        if(!(entity instanceof Jeff)||!third||reverse||FairmontClient.shoulder==0)return;
        Vec3d start=getPos();
        moveBy(0,.14,-FairmontClient.shoulder*.72);
        Vec3d offset=getPos().subtract(start);
        var hit=world.raycast(new RaycastContext(start,getPos(),RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,entity));
        if(hit.getType()!=HitResult.Type.MISS)setPos(start.add(offset.normalize().multiply(Math.max(0,start.distanceTo(hit.getPos())-.17))));
    }
}
