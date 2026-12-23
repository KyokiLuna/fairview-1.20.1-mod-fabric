package fairmont;

import net.minecraft.entity.*;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.attribute.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.*;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import java.util.Comparator;

public final class Jeff extends PathAwareEntity {
    public record Input(int mask,float yaw,float pitch){
        boolean held(int key){return (mask&key)!=0;}
        int axis(int plus,int minus){return (held(plus)?1:0)-(held(minus)?1:0);}
    }
    public static final int FORWARD=1, BACK=2, LEFT=4, RIGHT=8, RUN=16, JUMP=32, ATTACK=64, GUARD=128, QUIET=256, FOCUS=512;
    public static final TrackedData<Integer> RECOVERY = DataTracker.registerData(Jeff.class,TrackedDataHandlerRegistry.INTEGER);
    public static final TrackedData<Boolean> BRACED = DataTracker.registerData(Jeff.class,TrackedDataHandlerRegistry.BOOLEAN);
    static final int READ=1024,ALT=2048,HELP=4096,POCKET=8192,HEAVY=16384,DODGE=32768;
    final Body body=new Body();
    static final TrackedData<Integer> LOOK=DataTracker.registerData(Jeff.class,TrackedDataHandlerRegistry.INTEGER);
    int look(){return dataTracker.get(LOOK);}
    void look(int v){dataTracker.set(LOOK,v);}
    private int presses;
    int input(){return keys.mask();}
    int consumePresses(){int result=presses;presses=0;return result;}
    ServerPlayerEntity driver;
    private Input keys=new Input(0,0,0);
    private int lastInput, cooldown, guardTime, sinceDamage=100;
    private LivingEntity rival;
    private BlockPos refuge;

    public Jeff(EntityType<? extends Jeff> type, World world){
        super(type,world);
        body.style=Style.KNIFE;setPersistent(); setStepHeight(1.05f);
        getNavigation().setCanSwim(true);
    }
    static DefaultAttributeContainer.Builder attributes(){
        return MobEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH,40)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED,.33)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,10)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE,30)
            .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE,.55);
    }
    @Override protected void initDataTracker(){
        super.initDataTracker();
        dataTracker.startTracking(LOOK,6);dataTracker.startTracking(RECOVERY,0);
        dataTracker.startTracking(BRACED,false);
    }
    @Override public void writeCustomDataToNbt(NbtCompound out){
        super.writeCustomDataToNbt(out);
        out.put("Body",body.save());out.putInt("Appearance",look());out.putInt("Down",down());out.putInt("LastInjury",sinceDamage);
        out.putInt("SwingDelay",cooldown);
        if(refuge!=null)out.putLong("Refuge",refuge.asLong());
    }
    @Override public void readCustomDataFromNbt(NbtCompound in){
        super.readCustomDataFromNbt(in);
        dataTracker.set(RECOVERY,in.getInt("Down"));
        body.load(in.getCompound("Body"));if(in.contains("Appearance"))look(in.getInt("Appearance"));
        cooldown=in.getInt("SwingDelay");sinceDamage=in.getInt("LastInjury");
        if(in.contains("Refuge"))refuge=BlockPos.fromLong(in.getLong("Refuge"));
    }
    public int down(){return dataTracker.get(RECOVERY);}
    public boolean guarding(){return dataTracker.get(BRACED);}
    public boolean canUsePortals(){return false;}
    @Override public boolean canImmediatelyDespawn(double distance){return false;}
    @Override public EntityDimensions getDimensions(EntityPose pose){
        return pose==EntityPose.SWIMMING?EntityDimensions.fixed(.6f,.68f):pose==EntityPose.CROUCHING?EntityDimensions.fixed(.61f,1.38f):super.getDimensions(pose);
    }
    @Override protected float getActiveEyeHeight(EntityPose pose, EntityDimensions dimensions){return pose==EntityPose.SWIMMING?.45f:pose==EntityPose.CROUCHING?1.16f:1.66f;}
    void assume(ServerPlayerEntity p){
        driver=p;navigation.stop();rival=null;
        receive(new Input(0,p.getYaw(),p.getPitch()));
    }
    void receive(Input input){
        presses|=input.mask()&~keys.mask()&(READ|ALT|POCKET);
        keys=input;lastInput=age;}
    void release(){presses=0;driver=null;receive(new Input(0,getYaw(),getPitch()));}
    @Override public boolean damage(DamageSource source,float amount){

        if(down()>0||body.evade>4)return false;
        if(guarding()&&!source.isIn(net.minecraft.registry.tag.DamageTypeTags.BYPASSES_SHIELD)&&source.getAttacker() instanceof LivingEntity attacker){
            var approach=attacker.getPos().subtract(getPos()).normalize();
            if(getRotationVec(1).dotProduct(approach)>.15){
                if(body.guard>0&&body.guard<=body.window()){
                    attacker.takeKnockback(1.1,-approach.x,-approach.z);
                    cooldown=0;playSound(SoundEvents.ITEM_SHIELD_BLOCK,.45f,1.32f);return false;
                }
                amount=body.block(Math.max(1,(int)amount));
            }
        }
        if(source.getAttacker() instanceof LivingEntity a)rival=a;
        Anatomy.wound(this,body,source,Math.round(Armor.penetrating(this,source,amount)*3));
        if(body.critical()){
            setHealth(1); dataTracker.set(RECOVERY,160);sinceDamage=0;
            navigation.stop();setTarget(null);rival=null;
            playSound(SoundEvents.ENTITY_PLAYER_HURT,1,.74f);
            return true;
        }
        boolean hit=super.damage(source,Math.min(amount,Math.max(0,getHealth()-1)));
        if(hit)sinceDamage=0;
        return hit;
    }
    private boolean valid(LivingEntity e){
        return e!=null&&e.isAlive()&&!e.isSpectator()&&e!=this&&e!=driver&&e.getWorld()==getWorld()
                &&!(e instanceof PlayerEntity player && player.isCreative());
    }
    private void independent(){
        if(!valid(rival)||squaredDistanceTo(rival)>900)rival=null;
        if(rival==null&&age%15==0){
            rival=getWorld().getEntitiesByClass(HostileEntity.class,getBoundingBox().expand(14),e->valid(e)&&canSee(e))
                .stream().min(Comparator.comparingDouble(this::squaredDistanceTo)).orElse(null);
        }
        if(rival!=null){
            var wait=squaredDistanceTo(rival)<6.7;
            lookAt(EntityAnchorArgumentType.EntityAnchor.EYES,rival.getEyePos());
            setBodyYaw(getYaw());setHeadYaw(getYaw());
            if(wait){navigation.stop();
                int act=Combat.move(this,body,rival.getHealth()>12?HEAVY:ATTACK,true);
                Combat.resolve(this,body,act,true);
            }
            else if(age%7==0)navigation.startMovingTo(rival,1.24);
            return;
        }
        var watcher=getWorld().getClosestPlayer(this,24);
        if(watcher!=null&&canSee(watcher)){
            getLookControl().lookAt(watcher,30,40);
            double d=squaredDistanceTo(watcher);
            if(d>98&&age%20==0)navigation.startMovingTo(watcher,.8);
            if(d<46)navigation.stop();
        }else if(navigation.isIdle()&&age%40==0) {
            Vec3d goal=net.minecraft.entity.ai.NoPenaltyTargeting.find(this,10,4);
            if(goal!=null)navigation.startMovingTo(goal.x,goal.y,goal.z,.64);
        }
    }
    @Override protected void mobTick(){
        super.mobTick();
        if(!(getWorld() instanceof ServerWorld w))return;
        if(isOnGround()&&age%20==0&&Night.safe(w,getPos()))refuge=getBlockPos();
        if(getY()<w.getBottomY()-5&&refuge!=null){
            Vec3d place=Night.landing(w,Vec3d.ofBottomCenter(refuge),true);
            if(place!=null){requestTeleport(place.x,place.y,place.z);setVelocity(0,0,0);fallDistance=0;dataTracker.set(RECOVERY,160);}
        }
        Night.observe(this,w);
        body.submerged=isSubmergedInWater();body.tick(look()>=4);
        if(body.critical()&&down()==0){dataTracker.set(RECOVERY,160);navigation.stop();}if(cooldown>0)cooldown--;
        if(driver!=null&&(driver.isDisconnected()||driver.getCameraEntity()!=this))release();
        if(age-lastInput>6)receive(new Input(0,getYaw(),getPitch()));
        boolean controlled=driver!=null;
        dataTracker.set(BRACED,down()==0&&controlled&&keys.held(GUARD));
        guardTime=guarding()?guardTime+1:0;
        setSilent(controlled?keys.held(QUIET):rival==null);
        if(down()>0){
            dataTracker.set(RECOVERY,down()-1);navigation.stop();
            if(down()==0){body.stabilize(look()>=4);setHealth(12);extinguish();}
            return;
        }
        if(++sinceDamage>50&&age%10==0&&getHealth()<getMaxHealth())heal(1.25f);
        if(!controlled){body.style=Style.KNIFE;if(look()==6&&!hasVehicle())independent();else navigation.stop();return;}
        setYaw(keys.yaw());setPitch(MathHelper.clamp(keys.pitch(),-90,90));setHeadYaw(getYaw());setBodyYaw(getYaw());
        if(look()==6&&!hasVehicle()){
            int hit=Combat.move(this,body,keys.mask(),true);
            Combat.resolve(this,body,hit,true);
        }
    }
    @Override public void travel(Vec3d movement){
        if(!getWorld().isClient&&down()>0){super.travel(Vec3d.ZERO);return;}
        if(driver==null){super.travel(movement);return;}
        double x=keys.axis(LEFT,RIGHT),z=keys.axis(FORWARD,BACK);
        var v=new Vec3d(x,0,z);
        if(v.lengthSquared()>1)v=v.normalize();
        setMovementSpeed(look()<4?(keys.held(RUN)?.226f:.131f):guarding()?.17f:keys.held(RUN)?.43f:.258f);
        if(keys.held(JUMP)){
            if(look()>=4&&horizontalCollision&&z>0){setVelocity(getVelocity().x,.245,getVelocity().z);fallDistance=0;}
            else if(isTouchingWater())addVelocity(0,.055,0);
            else if(isOnGround())jump();
        }
        setMovementSpeed(getMovementSpeed()*body.legs()*(getPose()==EntityPose.SWIMMING?.36f:1));super.travel(v);
    }
}
