package fairmont;

import net.minecraft.entity.*;
import net.minecraft.entity.data.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.registry.Registries;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;

/** The creation deadline never changes, including in transit or in an unloaded chunk. */
public final class Remains extends Entity {
    static final int LIFE=20*60*10;
    static final TrackedData<NbtCompound> STATE=DataTracker.registerData(Remains.class,TrackedDataHandlerRegistry.NBT_COMPOUND);
    static final TrackedData<NbtCompound> JOINTS=DataTracker.registerData(Remains.class,TrackedDataHandlerRegistry.NBT_COMPOUND);
    static final int[] PARENT={-1,0,1,1,3,4,1,6,7,0,9,10,0,12,13};
    static final int[] ZONE={1,1,0,2,2,2,3,3,3,4,4,4,5,5,5};
    final Vec3d[] previous=new Vec3d[PARENT.length],points=new Vec3d[PARENT.length];
    final double[] lengths=new double[PARENT.length];
    int wake;
    public Remains(EntityType<? extends Remains> type,World w){super(type,w);}
    @Override protected void initDataTracker(){dataTracker.startTracking(STATE,new NbtCompound());dataTracker.startTracking(JOINTS,new NbtCompound());}
    NbtCompound info(){return dataTracker.get(STATE);}
    @Override public boolean canHit(){return true;}
    @Override protected void writeCustomDataToNbt(NbtCompound t){t.put("State",info());t.put("Pose",dataTracker.get(JOINTS));}
    @Override protected void readCustomDataFromNbt(NbtCompound t){
        dataTracker.set(STATE,t.getCompound("State"));reset(false);
        var old=t.getCompound("Pose");
        if(old.getIntArray("P").length==points.length*3){dataTracker.set(JOINTS,old);unpack(old);wake=0;}
    }
    @Override public void onTrackedDataSet(TrackedData<?> key){
        super.onTrackedDataSet(key);
        if(JOINTS.equals(key)&&getWorld().isClient)unpack(dataTracker.get(JOINTS));
    }
    void unpack(NbtCompound t){
        var a=t.getIntArray("P");if(a.length!=points.length*3)return;
        for(int i=0;i<points.length;i++)points[i]=previous[i]=new Vec3d(a[3*i]/1000.,a[3*i+1]/1000.,a[3*i+2]/1000.);
    }
    static void create(ServerWorld w,LivingEntity actor,Body health,int role){
        var tag=new NbtCompound();tag.putLong("Expires",w.getTime()+LIFE);tag.putInt("Role",role);
        tag.putString("Name",actor.getName().getString());tag.putUuid("Origin",actor.getUuid());
        tag.putString("Species",Registries.ENTITY_TYPE.getId(actor.getType()).toString());
        tag.putFloat("Scale",role==-1?MathHelper.clamp(actor.getWidth(),.45f,1.25f):1);
        tag.putInt("Missing",health.missing);tag.put("Health",health.save());
        tag.putInt("Blood",Math.min(4,health.blood/25));tag.putInt("Tissue",2);
        spawn(w,actor.getPos(),actor.getYaw(),tag,false);
    }
    static boolean spawn(ServerWorld w,Vec3d pos,float yaw,NbtCompound tag,boolean placed){
        if(Samples.expired(tag,w.getTime()))return false;
        var r=Fairmont.REMAINS.create(w);r.refreshPositionAndAngles(pos.x,pos.y,pos.z,yaw,0);
        var state=tag.copy();state.putBoolean("Placed",placed);r.dataTracker.set(STATE,state);
        r.reset(!placed);return w.spawnEntity(r);
    }
    void reset(boolean falling){
        int mode=info().getInt("Mode");
        double size=info().getFloat("Scale");
        boolean animal=info().getInt("Role")==-1;
        float yaw=(float)Math.toRadians(getYaw()+mode*90);
        for(int i=0;i<points.length;i++){
            int side=ZONE[i]%2==0?1:-1;
            double x=0,y=0,z=0;
            switch(i){
                case 0 -> y=.87;
                case 1 -> y=.54;
                case 2 -> y=.28;
                case 3,6 -> x=.28*side;
                case 4,7 -> {x=side*(mode%2==1?.34:.08);y=-.31;}
                case 5,8 -> {y=-.31;z=mode%2==0?.12:-.25;}
                case 9,12 -> x=.14*side;
                case 10,13 -> {y=-.38;x=side*.06;}
                default -> {y=-.37;z=-.07;}
            }
            if(animal&&i==1){y=.76;}
            var offset=new Vec3d(x,y,z);
            if(!falling)offset=i==0?new Vec3d(0,.24,0):new Vec3d(x,z,y);
            else offset=offset.rotateX(.21f);
            points[i]=offset.multiply(size).rotateY(-yaw);
            lengths[i]=points[i].length();
            if(i>0)points[i]=points[i].add(points[PARENT[i]]);
            previous[i]=points[i];
        }
        wake=52;publish();
    }
    void publish(){
        int[] a=new int[3*points.length];
        for(int i=0;i<points.length;i++){
            a[i*3]=(int)(points[i].x*1000);a[i*3+1]=(int)(points[i].y*1000);a[i*3+2]=(int)(points[i].z*1000);
        }
        var pose=new NbtCompound();pose.putIntArray("P",a);dataTracker.set(JOINTS,pose);
    }
    boolean open(Vec3d point){
        return getWorld().isSpaceEmpty(this,Box.of(getPos().add(point),.18,.2,.18));
    }
    void solve(){
        for(int i=0;i<points.length;i++){
            var old=points[i];var vel=old.subtract(previous[i]).multiply(.92).add(0,-.04,0);
            previous[i]=old;
            var next=old.add(vel);
            if(open(next))points[i]=next;
            else if(open(old.add(vel.x,0,vel.z)))points[i]=old.add(vel.x,0,vel.z);
        }
        for(int pass=0;pass<6;pass++)for(int i=1;i<points.length;i++){
            int parent=PARENT[i];var axis=points[i].subtract(points[parent]);
            var d=axis.multiply((1-lengths[i]/Math.max(.0001,axis.length()))*.5);
            var p=points[parent].add(d);var q=points[i].subtract(d);
            if(open(p))points[parent]=p;
            if(open(q))points[i]=q;
        }
        if(wake%2==0)publish();
    }
    void collect(){
        if(info().getBoolean("Placed")&&Utilities.name((ServerWorld)getWorld(),getBlockPos()).equals("shroud"))getWorld().removeBlock(getBlockPos(),false);
        discard();
    }
    @Override public void tick(){
        super.tick();if(!(getWorld() instanceof ServerWorld w))return;
        if(Samples.expired(info(),w.getTime())){collect();return;}
        if(info().getBoolean("Placed")&&!Utilities.name(w,getBlockPos()).equals("shroud")){discard();return;}
        if(wake>0){wake--;solve();}
    }
    static Remains near(ServerWorld w,LivingEntity a){
        var eye=a.getEyePos();var look=a.getRotationVec(1);
        return w.getEntitiesByClass(Remains.class,a.getBoundingBox().expand(4.6),r->{
            var offset=r.getPos().add(0,.2,0).subtract(eye);
            return !Samples.expired(r.info(),w.getTime())&&offset.length()<4.6&&look.dotProduct(offset.normalize())>.77&&
                w.raycast(new RaycastContext(eye,eye.add(offset),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,a)).getType()==HitResult.Type.MISS;
        }).stream().min(java.util.Comparator.comparingDouble(a::squaredDistanceTo)).orElse(null);
    }
}
