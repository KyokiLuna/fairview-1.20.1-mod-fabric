package fairmont;

import static fairmont.Routine.*;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.*;
import net.minecraft.entity.data.*;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** A sighting belongs to the witness. A report and the neighborhood stories belong to the save. */
public final class Resident extends PathAwareEntity {
    private static final TrackedData<Integer> ROLE=DataTracker.registerData(Resident.class,TrackedDataHandlerRegistry.INTEGER);
    static final String[] SKINS={"rae","vic","june","clerk","officer","sol","mel","ada","liu","matt","shelia","bridgette","miles","randy","troy","keith","doctor","nurse","williamson","sol","mel"};
    static final String[] NAMES={"Erin","Paul","Jo","Sam","Officer Diaz","Gus","Nina","Ada","Liu","Peter","Margaret","Barbara","Billy","Randy","Troy","Keith","Dr Bell","Ruth","Officer Cole","Mr Vale","Witness"};
    final Body body=new Body();
    long commuted=-1;
    int pending=-1,suspect=-1,plate=-1,threat,reportAge;
    BlockPos point;
    boolean stage,follow;
    void struck(LivingEntity a,int region,int impact){
        if(stage||rest>0)return;
        body.wound(region,Math.min(70,impact*3),Body.Cause.CRUSH);threat=130;observe(a,Dispatch.ASSAULT);
    }
    void observe(LivingEntity a,int kind){
        if(stage||rest>0||a==this||!(getWorld() instanceof ServerWorld w))return;
        var city=Night.of(w).city;
        boolean close=canSee(a)&&squaredDistanceTo(a)<(w.isRaining()?24:55);
        if(role()==4){
            if(kind!=Dispatch.SIGHT&&canSee(a))city.record(a,kind,Dispatch.OFFICER,role(),a.getBlockPos(),close);
            return;
        }
        if(kind==Dispatch.SIGHT&&(pending>=0||city.police.calls[role()]>city.time))return;
        if(pending>kind)return;
        pending=kind;point=a.getBlockPos();reportAge=0;
        suspect=close?(a instanceof Jeff?1:0):-1;plate=a.getVehicle() instanceof Motor m&&canSee(a)?m.id():-1;
        saw=true;alarm=165;talk=0;
        city.fear[role()]=Math.min(100,city.fear[role()]+(kind>=2?25:8));
        if(suspect==0)city.trust[role()]=Math.max(-100,city.trust[role()]-18);
    }
    Jeff lead;
    @Override public boolean shouldSave(){return !stage&&super.shouldSave();}
    @Override public boolean isPushable(){return !stage;}
    private int alarm,talk,routeDelay,rest;
    private boolean saw,heard,called;
    private BlockPos destination;
    public Resident(EntityType<? extends Resident> type,World w){
        super(type,w);setPersistent();
    }
    static DefaultAttributeContainer.Builder attributes(){
        return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MOVEMENT_SPEED,.26)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE,36);
    }
    static final TrackedData<Integer> LOST=DataTracker.registerData(Resident.class,TrackedDataHandlerRegistry.INTEGER);
    int lost(){return dataTracker.get(LOST);}
    @Override protected void initDataTracker(){super.initDataTracker();dataTracker.startTracking(LOST,0);dataTracker.startTracking(ROLE,0);}
    public int role(){return dataTracker.get(ROLE);}
    public boolean witness(){return saw;}
    public boolean warned(){return heard;}
    public boolean reported(){return called;}
    void populate(int id,BlockPos start) {
        dataTracker.set(ROLE,id);
        refreshPositionAndAngles(start.getX()+.5,start.getY(),start.getZ()+.5,180,0);
        setCustomName(Text.literal(NAMES[id]));
    }
    @Override public void writeCustomDataToNbt(NbtCompound tag){
        super.writeCustomDataToNbt(tag);tag.put("Body",body.save());tag.putLong("Commute",commuted);tag.putInt("Pending",pending);tag.putInt("Suspect",suspect);tag.putInt("Plate",plate);
        if(point!=null)tag.putLong("Location",point.asLong());tag.putInt("Role",role());tag.putBoolean("Witness",saw);
        tag.putBoolean("Heard",heard);tag.putInt("Alarm",alarm);tag.putBoolean("Called",called);tag.putInt("Rest",rest);
    }
    @Override public void readCustomDataFromNbt(NbtCompound tag){
        super.readCustomDataFromNbt(tag);dataTracker.set(ROLE,MathHelper.clamp(tag.getInt("Role"),0,COUNT-1));
        body.load(tag.getCompound("Body"));commuted=tag.getLong("Commute");
        if(tag.contains("Location")){pending=tag.getInt("Pending");point=BlockPos.fromLong(tag.getLong("Location"));suspect=tag.getInt("Suspect");plate=tag.getInt("Plate");}
        saw=tag.getBoolean("Witness");heard=tag.getBoolean("Heard");called=tag.getBoolean("Called");
        alarm=tag.getInt("Alarm");rest=tag.getInt("Rest");
    }
    @Override public boolean canBeLeashedBy(PlayerEntity player){return false;}
    @Override protected ActionResult interactMob(PlayerEntity player,Hand hand){
        if(hand!=Hand.MAIN_HAND)return ActionResult.PASS;
        if(stage)return ActionResult.PASS;
        if(!getWorld().isClient){
            talk=65;navigation.stop();destination=null;
            var n=Night.of((ServerWorld)getWorld());
            n.city.trust[role()]=Math.min(100,n.city.trust[role()]+2);n.markDirty();
            String account=n.campaign&&n.story.finished?Afterhours.talk(n,role(),player.isSneaking()):null;
            if(account==null&&n.city.trust[role()]>=6){
                int i=role();account="My plan? "+n.city.wants[i]+". I told "+NAMES[n.city.friends[i]]+" first.";
                if(n.city.parent[i]>=0)account+=" My parent, "+NAMES[n.city.parent[i]]+", already knows.";
            }
            if(account==null)account=Afterhours.chat(role(),saw,heard,called,rest>0);
            player.sendMessage(Text.literal(NAMES[role()]+"   ").formatted(Formatting.GOLD).append(Text.literal(account).formatted(Formatting.WHITE)),false);
        }
        return ActionResult.success(getWorld().isClient);
    }
    @Override public boolean damage(net.minecraft.entity.damage.DamageSource source,float amount){
        if(rest>0||stage)return false;
        if(getWorld() instanceof ServerWorld w&&Night.of(w).campaign){
            if(!body.critical())Anatomy.wound(this,body,source,Math.round(Armor.penetrating(this,source,amount)*5));
            if(source.getAttacker() instanceof LivingEntity a){threat=130;observe(a,Dispatch.ASSAULT);}
            if(!body.critical())return super.damage(source,Math.min(amount,Math.max(0,getHealth()-1)));
            if(!Night.of(w).locked()){timeUntilRegen=0;return super.damage(source,1000);}
            var n=Night.of(w);n.injuries|=1<<role();n.markDirty();
            body.stabilize(false);rest=1800;setHealth(1);navigation.stop();
            var bed=Night.landing(w,Vec3d.ofBottomCenter(at(-80+role(),73)),true);
            if(bed!=null)requestTeleport(bed.x,bed.y,bed.z);
            return true;
        }
        return super.damage(source,amount);
    }
    private void walk(BlockPos goal,double speed){
        if(goal.isWithinDistance(getPos(),1.85)){navigation.stop();destination=null;return;}
        if(--routeDelay>0&&goal.equals(destination))return;
        destination=goal;
        var w=(ServerWorld)getWorld();
        var dest=Night.of(w).route(w,getBlockPos(),goal);
        boolean ok=navigation.startMovingTo(dest.getX()+.5,64,dest.getZ()+.5,speed*body.legs());
        routeDelay=ok?35:15;
    }
    @Override protected void mobTick(){
        super.mobTick();
        if(!(getWorld() instanceof ServerWorld w))return;
        if(stage){
            if(lead==null||lead.isRemoved()){discard();return;}
            if(follow&&squaredDistanceTo(lead)>7&&age%8==0){
                if(squaredDistanceTo(lead)>324){
                    var safe=Night.landing(w,lead.getPos().subtract(lead.getRotationVec(1).multiply(3)),true);
                    if(safe!=null)requestTeleport(safe.x,safe.y,safe.z);
                }else navigation.startMovingTo(lead,1.12);
            }
            if(squaredDistanceTo(lead)<100)getLookControl().lookAt(lead,30,30);
            return;
        }
        if(age%20==1)Night.of(w).locate(role(),getBlockPos());
        body.submerged=isSubmergedInWater();body.tick(false);if(threat>0)threat--;
        dataTracker.set(LOST,body.missing);
        if(body.critical()){damage(getDamageSources().generic(),1000);return;}
        if(hasVehicle())return;
        if(rest>0){if(--rest==0)setHealth(getMaxHealth());return;}
        var n=Night.of(w);
        if(age%5!=0&&pending<0&&threat<=0&&body.required()==0&&w.getPlayers().stream().noneMatch(p->p.getCameraEntity().squaredDistanceTo(this)<2704))return;
        if(body.required()>0&&threat==0&&pending<0){
            if(body.required()==1)body.dress();
            else if(Routine.at(-79,74).isWithinDistance(getPos(),12)){body.treat(3);setHealth(getMaxHealth());}
            else {if(body.bleeding()>0)body.dress();walk(Routine.at(-79,74),.97);return;}
        }
        if(role()==4&&n.reports!=0&&!heard){heard=true;alarm=650;}
        if(alarm>0)alarm--;
        if(talk>0)talk--;
        if(age%5==0){
            for(var j:w.getEntitiesByClass(Jeff.class,getBoundingBox().expand(13),j->j.look()>=4&&j.down()==0)){
                var dir=j.getEyePos().subtract(getEyePos()).normalize();
                double distance=squaredDistanceTo(j);
                boolean visible=distance<155&&canSee(j)&&(distance<16||getRotationVec(1).dotProduct(dir)>.24);
                if(!visible){
                    if(!j.isSilent()&&distance<80&&j.getVelocity().horizontalLengthSquared()>.002)
                        getLookControl().lookAt(j,40,20);
                    continue;
                }
                if(!saw||pending<0&&n.city.time>=n.city.police.calls[role()]&&role()!=4){
                    observe(j,Dispatch.SIGHT);
                    saw=true;alarm=130;talk=0;
                    for(var p:w.getPlayers())if(squaredDistanceTo(p)<625)
                        p.sendMessage(Text.literal(NAMES[role()]+"   Did you see his face?"),true);
                }
                break;
            }
            if(saw||heard)for(var other:w.getEntitiesByClass(Resident.class,getBoundingBox().expand(4),e->!e.stage&&e!=this&&canSee(e))){
                if(!other.saw&&!other.heard){other.heard=true;
                    n.city.fear[other.role()]+=3;n.city.friends[other.role()]=role();}
            }
        }
        if(talk>0){
            var nearest=w.getClosestPlayer(this,5);
            if(nearest!=null)getLookControl().lookAt(nearest,30,25);
            return;
        }
        var c=n.city;
        if(role()==4&&!n.locked()){
            var file=c.police.active(c.time);
            if(file!=null){
                var target=w.getEntitiesByClass(LivingEntity.class,getBoundingBox().expand(w.isRaining()?12:19),a->
                    !a.isSpectator()&&canSee(a)&&((a instanceof Jeff j&&j.look()>=4&&file.subject==1)||
                    (a instanceof PlayerEntity&&file.subject==0)||(a.getVehicle() instanceof Motor m&&m.id()==file.plate)))
                    .stream().findFirst();
                if(target.isPresent()&&c.custody==0){
                    var a=target.get();
                    getLookControl().lookAt(a,40,30);
                    if(c.challenge++==0)c.tell("Diaz   /   Stop. Let me see your hands.");
                    if(squaredDistanceTo(a)>6)walk(a.getBlockPos(),file.reason>=2?1.45:1.18);
                    else if(c.challenge>65){
                        if(file.reason>=2&&age%32==0&&c.challenge<145)
                            a.damage(getDamageSources().mobAttack(this),4*body.grip());
                        if(c.challenge>=145||a instanceof Jeff j&&j.down()>0){
                            c.detain(w,a);file.updated=c.time-Dispatch.SEARCH-Dispatch.PATROL;
                        }
                    }
                    return;
                }
                c.challenge=Math.max(0,c.challenge-1);
                if(!file.at.isWithinDistance(getPos(),6)){
                    walk(file.at,file.stage(c.time)==2?1.24:.91);return;
                }
                if(c.trace!=null&&c.trace.isWithinDistance(getPos(),8)&&c.time-c.traceTime<48000){
                    file.sources|=Dispatch.TRACE;c.trace=null;
                }
                if(age%55==0)walk(file.at.add(w.random.nextInt(11)-5,0,w.random.nextInt(11)-5),.86);
                return;
            }
        }
        if(pending>=0&&role()!=4){
            reportAge++;
            if((PHONE.isWithinDistance(getPos(),2.5)||reportAge>=145&&c.utility.powered(getBlockPos()))&&c.utility.powered(PHONE)){
                called=true;n.reports|=1<<role();n.markDirty();
                c.police.report(c.time,pending,suspect,Dispatch.TIP,role(),plate,point,
                    suspect==1?"White hoodie, dark hair":suspect==0?"Local resident":pending==Dispatch.SIGHT?"Pale top":"Unclear description");
                pending=-1;
                w.playSound(null,getBlockPos(),Fairmont.PHONE,SoundCategory.BLOCKS,1,.96f);
                for(var player:w.getPlayers())if(squaredDistanceTo(player)<1024)
                    c.tell(NAMES[role()]+"   /   I'm calling this in.");
            }else {walk(PHONE,alarm>0?1.34:1.02);return;}
        }
        var target=Routine.target(role(),w.getTimeOfDay(),heard||saw,n.accounts);
        if(role()==4&&alarm>0)target=PHONE;
        if(role()!=4&&Math.abs(getX()-target.getX())>54&&commuted!=w.getTimeOfDay()/1000&&age%20==0){
            var car=Motor.near(this);
            if(car!=null&&car.id()>=16&&car.autoDir==0&&(c.deeds&(1<<car.id()))==0&&(c.borrow!=car.id()||c.borrowEnd<=c.time)){
                int dir=target.getX()>getX()?1:-1;
                car.requestTeleport(getX(),64,dir>0?5.5:.5);car.setYaw(dir>0?-90:90);car.autoDir=dir;
                startRiding(car,true);return;
            }
        }
        if(Math.abs(getX()+10)<14&&Math.abs(getZ()-2)<12&&Math.abs(getZ()-target.getZ())>10&&c.phase!=4&&alarm==0
            &&(getZ()>9&&target.getZ()<0||getZ()<-3&&target.getZ()>9)){
            navigation.stop();destination=null;return;
        }
        walk(target,role()==4&&alarm>0?1.25:.77);
        if(target.isWithinDistance(getPos(),2.2)&&age%80==0){
            var group=w.getEntitiesByClass(Resident.class,getBoundingBox().expand(4),r->r!=this&&!r.stage&&canSee(r));
            if(!group.isEmpty())getLookControl().lookAt(group.get(0),45,30);
            else if(target.equals(WORK[role()]))swingHand(Hand.MAIN_HAND);
        }
    }
}
