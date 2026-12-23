package fairmont;
import net.minecraft.entity.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.util.hit.*;
import net.minecraft.world.RaycastContext;

/** A carrier belongs to one character. Blood and tissue are finite resources. */
final class Samples {
    static boolean expired(NbtCompound body,long now){return now>=body.getLong("Expires");}
    NbtCompound held;
    int paint,tissue;
    void tick(long now){if(held!=null&&Samples.expired(held,now))held=null;}
    void sync(ServerWorld w,LivingEntity a,NbtCompound d){
        tick(w.getTime());
        d.putString("Carry",held==null?"Hands free":held.getString("Name")+"   "+(held.getLong("Expires")-w.getTime()+19)/20+"s");
        d.putString("Sample","Blood "+paint+"    Entrails "+tissue);
        var r=Remains.near(w,a);
        if(r!=null){
            var t=r.info();
            d.putString("Inspect",t.getString("Name")+"   "+(t.getLong("Expires")-w.getTime()+19)/20+"s   Blood "+t.getInt("Blood")+"   Tissue "+t.getInt("Tissue"));
            d.putString("Object","Remains   /   C for options");
        }
    }
    String act(ServerWorld w,LivingEntity a,int cmd){
        tick(w.getTime());
        if(cmd==27||cmd==31){
            var eye=a.getEyePos();
            var hit=w.raycast(new RaycastContext(eye,eye.add(a.getRotationVec(1).multiply(4.6)),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,a));
            if(hit.getType()==HitResult.Type.MISS)return "Aim at a surface";
            var face=hit.getSide();
            var p=hit.getBlockPos().offset(face);
            if(!w.isAir(p)||!w.isInBuildLimit(p))return "Space occupied";
            if(cmd==31){
                if(paint==0)return "No pigment left";
                if(face==Direction.DOWN)return "Choose a wall or floor";
                if(!w.setBlockState(p,Fixtures.oriented(face==Direction.UP?"paint_floor":"paint_wall",face==Direction.UP?Direction.NORTH:face)))return "Cannot paint here";
                paint--;return "Paint applied";
            }
            if(held==null)return "Nothing carried";
            if(!w.setBlockState(p,Fixtures.oriented("shroud",a.getHorizontalFacing())))return "Cannot place here";
            if(!Remains.spawn(w,Vec3d.ofBottomCenter(p),a.getYaw(),held,true)){w.removeBlock(p,false);return "Cannot place here";}
            held=null;return "Placed";
        }
        var r=Remains.near(w,a);if(r==null)return "Face a body within reach";
        var tag=r.info().copy();
        if(cmd==25)return tag.getString("Name")+"   /   "+(tag.getLong("Expires")-w.getTime()+19)/20+"s remaining";
        if(cmd==26){
            if(held!=null)return "Hands full";
            held=tag;r.collect();return "Carrying "+tag.getString("Name");
        }
        if(cmd==28){
            tag.putInt("Mode",(tag.getInt("Mode")+1)%4);r.getDataTracker().set(Remains.STATE,tag);r.reset(false);return "Pose adjusted";
        }
        String key=cmd==29?"Blood":"Tissue";
        if(tag.getInt(key)<1)return "Depleted";
        if(cmd==29)paint+=3;else tissue++;
        tag.putInt(key,tag.getInt(key)-1);r.getDataTracker().set(Remains.STATE,tag);return cmd==29?"Pigment collected":"Entrails collected";
    }
    NbtCompound save(){
        var tag=new NbtCompound();if(held!=null)tag.put("Held",held.copy());
        tag.putInt("Paint",paint);tag.putInt("Tissue",tissue);return tag;
    }
    void load(NbtCompound t){
        held=t.contains("Held")?t.getCompound("Held"):null;paint=t.getInt("Paint");tissue=t.getInt("Tissue");
    }
}
