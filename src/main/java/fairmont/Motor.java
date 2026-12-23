package fairmont;
import net.minecraft.entity.*;
import net.minecraft.entity.data.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.minecraft.util.math.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.*;
import java.util.*;

public final class Motor extends Entity {
    // ID also identifies paint, deed and plate. A bit in the world's registry prevents re-spawn.
    static final String[] TYPES={"Woods sedan","Bicycle","Box truck","Cruiser","Pickup","Motorcycle","Ambulance","Bus","Compact","Coupe","Taxi","Bicycle","Sedan","City bus","Commuter","Courier","Compact","Bike","Wagon","Coupe"};
    static final int[][] PARK={{-62,-15},{-72,-19},{-79,-14},{80,47},{12,-17},{28,-17},{-89,61},{-50,61},{45,-17},{56,-17},{103,-17},{69,-23},{-94,5},{60,0},{-42,5},{-7,39},{-94,19},{-37,20},{62,19},{91,20}};
    private static final TrackedData<Integer> ID=DataTracker.registerData(Motor.class,TrackedDataHandlerRegistry.INTEGER);
    final Transmission drive=new Transmission();
    int lastImpact,alert,entry,autoDir;
    public Motor(EntityType<? extends Motor> type,World w){super(type,w);setStepHeight(.4f);}
    @Override protected void initDataTracker(){dataTracker.startTracking(ID,0);}
    int id(){return dataTracker.get(ID);}
    boolean bike(){return id()==1||id()==11||id()==17;}
    boolean narrow(){return bike()||id()==5;}
    boolean van(){return id()==2||id()==6||id()==7||id()==13;}
    @Override public EntityDimensions getDimensions(EntityPose pose){return narrow()?EntityDimensions.fixed(.72f,1.15f):EntityDimensions.fixed(1.86f,van()?2.45f:1.5f);}
    @Override public void onTrackedDataSet(TrackedData<?> data){super.onTrackedDataSet(data);if(ID.equals(data))calculateDimensions();}
    @Override public double getMountedHeightOffset(){return narrow()?.79:.36;}
    @Override public boolean isCollidable(){return true;}
    @Override public boolean canHit(){return true;}
    @Override protected void readCustomDataFromNbt(NbtCompound t){dataTracker.set(ID,t.getInt("Plate"));drive.load(t);autoDir=t.getInt("Route");}
    @Override protected void writeCustomDataToNbt(NbtCompound t){t.putInt("Plate",id());drive.save(t);t.putInt("Route",autoDir);}
    static void spawn(ServerWorld w,City city){
        for(int i=0;i<PARK.length;i++){
            var at=Routine.at(PARK[i][0],PARK[i][1]);
            if((city.fleet&(1<<i))!=0||!w.isChunkLoaded(at))continue;
            var car=Fairmont.MOTOR.create(w);car.dataTracker.set(ID,i);
            car.autoDir=i==12||i==14?1:i==13?-1:i==15?2:0;
            car.refreshPositionAndAngles(at,car.autoDir==1?-90:car.autoDir==-1?90:0,0);
            if(w.spawnEntity(car)){city.fleet|=1<<i;Night.of(w).markDirty();}
        }
    }
    static Motor near(Entity driver){
        if(driver.getVehicle() instanceof Motor m)return m;
        return driver.getWorld().getEntitiesByClass(Motor.class,driver.getBoundingBox().expand(4),m->!m.hasPassengers()&&Math.abs(m.drive.speed)<.07)
          .stream().min(Comparator.comparingDouble(driver::squaredDistanceTo)).orElse(null);
    }
    void stop(Entity e){
        drive.speed=drive.drift=0;drive.turn=0;
        e.stopRiding();
        if(getWorld() instanceof ServerWorld w){
            Vec3d a=Night.landing(w,getPos().add(Vec3d.fromPolar(0,getYaw()+90).multiply(2.2)),true);
            if(a!=null)e.requestTeleport(a.x,a.y,a.z);
        }
    }
    private int automatic(City c,ServerWorld w,Resident passenger){
        boolean horizontal=Math.abs(autoDir)==1;
        double x=getX(),z=getZ(),d=horizontal?x+10:z-2;
        if(passenger!=null){
            BlockPos dest=Routine.target(passenger.role(),w.getTimeOfDay(),passenger.warned(),c.accounts);
            if(Math.abs(x-dest.getX())<5||d*Math.signum(autoDir)>113){
                stop(passenger);autoDir=0;passenger.commuted=w.getTimeOfDay()/1000;return 0;
            }
        }
        if(horizontal&&Math.abs(x)>99&&x*autoDir>0||!horizontal&&Math.abs(z)>78&&z*autoDir>0){
            autoDir=-autoDir;setYaw(getYaw()+180);
            if(horizontal)setPosition(x,64,autoDir>0?5.5:.5);else setPosition(autoDir>0?-12.5:-7.5,64,z);
        }
        double approach=-d*Math.signum(autoDir);
        if(approach>8&&approach<14&&!c.go(horizontal,w.getTime()))return Jeff.BACK;
        var look=Vec3d.fromPolar(0,getYaw());
        if(!w.getOtherEntities(this,getBoundingBox().offset(look.multiply(3.4)).expand(.4),e->!e.isSpectator()&&!hasPassenger(e)&&(e instanceof Motor||e instanceof LivingEntity)).isEmpty())return Jeff.BACK;
        return Jeff.FORWARD;
    }
    @Override public void tick(){
        super.tick();if(!(getWorld() instanceof ServerWorld w))return;
        var n=Night.of(w);var c=n.city;
        var rider=getFirstPassenger();
        boolean controlled=rider!=null&&!(rider instanceof Resident);
        if(alert>0)alert--;
        if(!controlled&&autoDir==0&&drive.speed==0)return;
        if(!controlled&&autoDir!=0&&age%4==0)
            w.getChunkManager().addTicket(net.minecraft.server.world.ChunkTicketType.POST_TELEPORT,new ChunkPos(getBlockPos()),2,getId());
        if(controlled&&rider instanceof Jeff j&&j.driver==null){stop(j);return;}
        int keys=controlled?c.keys:autoDir!=0?automatic(c,w,rider instanceof Resident r?r:null):Jeff.BACK;
        Body health=rider instanceof Jeff j?j.body:c.self;
        drive.update(keys,w.isRaining()||c.flood>0,bike(),controlled?health.grip():1);
        if(controlled)setYaw((float)(getYaw()+drive.turn*Math.signum(drive.speed)*Math.min(1,Math.abs(drive.speed)*6)*(narrow()?5.7:3.65)));
        var front=Vec3d.fromPolar(0,getYaw());
        var velocity=front.multiply(drive.speed).add(Vec3d.fromPolar(0,getYaw()+90).multiply(drive.drift));
        double beforeX=getX(),beforeZ=getZ();
        if(!w.isChunkLoaded(BlockPos.ofFloored(getPos().add(velocity)))){drive.speed=0;return;}
        move(MovementType.SELF,velocity.add(0,-.12,0));
        if(!controlled){if(horizontalCollision)drive.speed=0;return;}
        if((Math.abs(beforeX+10)>8&&Math.abs(getX()+10)<=8&&Math.abs(getZ()-2)<7&&!c.go(true,w.getTime()))||
           (Math.abs(beforeZ-2)>8&&Math.abs(getZ()-2)<=8&&Math.abs(getX()+10)<7&&!c.go(false,w.getTime()))){
            c.incident(w,(LivingEntity)rider,Dispatch.TRAFFIC);
        }
        var hit=w.getEntitiesByClass(LivingEntity.class,getBoundingBox().expand(.16),e->!hasPassenger(e)&&!e.isSpectator()&&e!=rider);
        if((horizontalCollision||!hit.isEmpty())&&Math.abs(drive.speed)>.15&&age-lastImpact>12){
            lastImpact=age;int power=(int)(Math.abs(drive.speed)*35);
            drive.damage=Math.min(100,drive.damage+power);health.hit(1,power);
            for(var e:hit){
                if(e instanceof Resident r&&!r.stage)r.struck((LivingEntity)rider,4,power);
                else if(e instanceof net.minecraft.entity.passive.AnimalEntity animal)
                    Anatomy.of(animal,c).wound(4,power*3,Body.Cause.CRUSH);
            }
            c.incident(w,(LivingEntity)rider,Dispatch.COLLISION);
            c.recovery=400;c.bill+=power*(c.insured?1:5);
            w.playSound(null,getBlockPos(),SoundEvents.BLOCK_ANVIL_LAND,SoundCategory.BLOCKS,.8f,.65f);
            drive.speed=drive.drift=0;
        }
        if(age%12==0&&Math.abs(drive.speed)>.03)
            w.playSound(null,getBlockPos(),bike()?SoundEvents.BLOCK_CHAIN_STEP:SoundEvents.ENTITY_MINECART_RIDING,SoundCategory.BLOCKS,.14f,(float)(.6+Math.abs(drive.speed)));
    }
}
