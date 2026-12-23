package fairmont;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.*;
import net.minecraft.nbt.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.block.*;
import net.minecraft.sound.*;
import net.fabricmc.fabric.api.networking.v1.*;
import static fairmont.Dispatch.*;

final class City {
    final Dispatch police=new Dispatch();
    final Utilities utility=new Utilities();
    Body self=new Body();
    final Set<Long> grid=new HashSet<>();
    final Map<Long,String> originals=new HashMap<>();
    final int[] fear=new int[8],trust=new int[8],friends={1,0,3,2,5,4,7,6};
    final int[] parent={-1,-1,-1,-1,-1,-1,2,5};
    final String[] wants={"Open a diner","Drive the night route","Own a store","Get a license","Make sergeant","Study medicine","Start a paper","Keep the library open"};
    int deceased,kits=1;
    final Samples own=new Samples(),jeff=new Samples();
    int keys,fleet,deeds=7,career,accounts,cash=240,meals=1,hunger=94,skill,bandages=2,bill,job,lease=-1,home=-1;
    int flood,reflection,crawl,recovery,challenge,custody,escape,days=3,clockStep,view,priority,phase,seen,target,noticeTicks;
    boolean seated,insured;
    long time,nextStorm,rentDue,shift=-1,borrow=-1,borrowEnd;
    String notice="";
    int cursor=-1;
    String original(long pos,String fallback){return originals.getOrDefault(pos,fallback);}
    void tell(String msg){notice=msg;noticeTicks=75;}
    String clock(){
        var day=java.time.LocalDate.of(2011,8,21).plusDays(time/24000);
        return String.format(Locale.ROOT,"%s   %02d:%02d",day,((time/1000+6)%24),(time%1000)*60/1000);
    }
    void advance(ServerWorld w,long amount){time+=amount;w.setTimeOfDay(time);}
    void incident(ServerWorld w,LivingEntity a,int reason){
        var pos=a.getBlockPos();boolean identified=false;
        for(int[] at:Streets.CAMERAS){
            var camera=new BlockPos(at[0],68,at[1]);
            if(!utility.powered(camera)||!camera.isWithinDistance(pos,16))continue;
            var from=Vec3d.ofCenter(camera).add(0,0,at[1]>0?-.61:.61);
            if((a.getZ()-at[1])*(at[1]>0?-1:1)<0)continue;
            if(w.raycast(new net.minecraft.world.RaycastContext(from,a.getEyePos(),net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,a)).getType()!=net.minecraft.util.hit.HitResult.Type.MISS)continue;
            record(a,reason,VIDEO,-1,pos,camera.isWithinDistance(pos,9));identified=true;break;
        }
        for(var r:w.getEntitiesByClass(Resident.class,a.getBoundingBox().expand(15),r->!r.stage&&r.canSee(a)))
            r.observe(a,reason);
        if(reason==COLLISION||reason==ASSAULT){
            trace=pos;traceTime=time;
            if(identified)tell("Security footage recorded");
        }
    }
    BlockPos trace;
    long traceTime;
    void record(LivingEntity a,int kind,int source,int caller,BlockPos p,boolean known){
        police.report(time,kind,known?(a instanceof Jeff?1:0):-1,source,caller,a.getVehicle() instanceof Motor m?m.id():-1,p,
            a instanceof Jeff?(known?"White hoodie, dark hair":"Pale top"):(known?"Local resident":"Unknown clothing"));
    }
    void call(ServerWorld w,LivingEntity a){
        if(trace!=null&&trace.isWithinDistance(a.getPos(),18)&&time-traceTime<48000){
            police.report(time,ASSAULT,-1,TIP|TRACE,-1,-1,trace,"Scene reported");trace=null;tell("Evidence logged");
        }else{
            var suspect=w.getEntitiesByClass(Jeff.class,a.getBoundingBox().expand(22),j->j!=a&&a.canSee(j)).stream().findFirst();
            if(suspect.isPresent()){record(suspect.get(),SIGHT,TIP,-1,suspect.get().getBlockPos(),true);tell("Reported a sighting");}
            else tell("Dispatch   /   No incident in sight.");
        }
    }
    boolean go(boolean eastWest,long tick){
        if(!utility.powered(Routine.at(-19,-5)))return tick%120>30;
        return eastWest?phase==0:phase==2;
    }
    void traffic(ServerWorld w){
        long clock=w.getTime()%400;
        if(priority>0)priority--;
        if(w.getTime()%10!=0)return;
        boolean horizontal=false,vertical=false,pedestrian=false;
        for(var m:w.getEntitiesByType(Fairmont.MOTOR,m->Math.abs(m.getX()+10)<26&&Math.abs(m.getZ()-2)<26)){
            if(Math.abs(m.getX()+10)>8)horizontal=true;
            if(Math.abs(m.getZ()-2)>8)vertical=true;
        }
        for(var a:w.getEntitiesByClass(Resident.class,new Box(-22,63,-6,1,68,11),a->!a.hasVehicle()&&!a.stage))pedestrian=true;
        int proposed=clock<155?0:clock<190?1:clock<345?2:clock<380?3:4;
        if(priority>0)proposed=target;
        else if(pedestrian&&clock>340)proposed=4;
        else if(!pedestrian&&clock>18&&clock<144&&vertical&&!horizontal)proposed=2;
        else if(!pedestrian&&clock>222&&clock<335&&horizontal&&!vertical)proposed=0;
        boolean power=utility.powered(Routine.at(-19,-5));
        if(!power)proposed=5;
        if(proposed==phase&&w.getTime()%100!=0)return;
        phase=proposed;var t=new Town(w);
        for(int i=0;i<4;i++){
            var p=Streets.SIGNALS[i];int dir=i<2?0:2;
            t.put(p[0],68,p[1],phase!=5&&phase!=dir&&phase!=dir+1?Blocks.REDSTONE_BLOCK:Blocks.BLACK_CONCRETE);
            t.put(p[0],67,p[1],phase==dir+1?Blocks.OCHRE_FROGLIGHT:Blocks.BLACK_CONCRETE);
            t.put(p[0],66,p[1],phase==dir?Blocks.VERDANT_FROGLIGHT:Blocks.BLACK_CONCRETE);
            t.put(p[0],65,p[1],phase==4?Blocks.SEA_LANTERN:Blocks.BLACK_CONCRETE);
        }
    }
    boolean pay(int fee){
        if(cash<fee){tell("Insufficient funds");return false;}
        cash-=fee;return true;
    }
    void action(ServerPlayerEntity p,int command){
        var w=p.getServerWorld();Night n=Night.of(w);
        if(!n.campaign||!p.isAlive()||!(p.getCameraEntity() instanceof LivingEntity a)||a.isSpectator())return;
        var body=a instanceof Jeff j?j.body:self;
        var car=Motor.near(a);
        if(custody>0&&a instanceof Jeff&&command!=0&&command!=1&&command!=3){tell("Finish the custody scene first");return;}
        if(command>=25&&command<=31){tell((a instanceof Jeff?jeff:own).act(w,a,command));n.markDirty();return;}
        if(command>=42&&command<42+Pockets.Prop.values().length&&n.locked()){
            var pocket=n.story.pockets;
            var item=Pockets.Prop.values()[command-42];
            if(!pocket.has(item)||pocket.has(Pockets.Prop.DESK)||pocket.hand()==Pockets.Prop.BLADE)tell("Hands occupied");
            else {pocket.held=item.ordinal();tell(item.title);}
        }else if(command>=70&&command<70+Style.values().length&&!n.locked()){
            if(body.windup==0&&body.recovery==0&&body.guard==0&&body.stagger==0){body.style=Style.values()[command-70];body.combo=0;tell(body.style.label);}
            else tell("Finish your move first");
        }else if(command>=36&&command<=39){
            if(a instanceof Jeff j&&!n.locked())tell(Armor.swap(p,j,command-36));
            else tell("Control Jeff in free roam to exchange equipment");
        }else if(command==32){
            if(kits<=0)tell("No medkits");
            else if(body.required()==0&&body.blood==100&&body.injury[body.worst()]==0)tell("No injuries");
            else {kits--;body.treat(2);tell(body.required()==3?"Stabilized   /   Clinic still needed":"Medkit applied");}
        }else if(command==33){
            if(!Routine.at(-79,74).isWithinDistance(a.getPos(),17))tell("Visit the clinic at -79, 74");
            else {body.treat(3);bill+=insured?15:60;advance(w,1000);a.heal(12);tell("Discharged   /   One hour later");}
        }else if(command==34){
            if(n.locked())tell("Styles unlock in free roam");
            else if(body.cycle())tell(body.style.label+"   /   "+body.window()+" tick parry");
            else tell("Finish your move first");
        }else if(command==35){if(pay(38)){kits++;tell("Medkit packed");}}
        else if(command==0){
            if(a.hasVehicle()){tell("Leave the vehicle first");return;}
            if(Remains.near(w,a)!=null)tell((a instanceof Jeff?jeff:own).act(w,a,25));else utility.use(w,a,this);
        }else if(command==1){
            if(a.getVehicle() instanceof Motor m){m.stop(a);tell("Parked");}
            else if(car==null)tell("Move closer to a stopped vehicle");
            else if(n.locked()&&n.story.pockets.has(Pockets.Prop.DESK))tell("Put the desk down first");
            else if((deeds&(1<<car.id()))==0&&!(car.id()==3&&career==2)&&!(borrow==car.id()&&borrowEnd>time))
                tell("C   /   Borrow or buy the "+Motor.TYPES[car.id()]);
            else if(custody==0){
                car.autoDir=0;car.drive.gear=1;
                if(a.startRiding(car,true)){tell("W throttle   S brake   , . gears   Z park");a.setYaw(car.getYaw());}
            }
        }else if((command==2||command==3)&&car!=null&&car.hasPassenger(a))car.drive.shift(command==2?1:-1);
        else if(command==4&&bandages>0){body.dress();a.heal(4);bandages--;tell("Dressing applied");}
        else if(command==5&&car!=null&&pay(car.bike()?2:18)){borrow=car.id();borrowEnd=time+24000;tell("Rental keys   /   One day");}
        else if(command==6&&car!=null&&pay(car.bike()?60:400)){deeds|=1<<car.id();tell("Title registered   /   FM-"+(110+car.id()));}
        else if(command==7&&car!=null&&pay(10+car.drive.damage)){car.drive.damage=0;car.drive.fuel=10000;tell("Service complete");}
        else if(command==8&&pay(35)){insured=true;tell("Collision cover active");}
        else if(command==9&&a==p){career=(career+1)%3;tell(new String[]{"Civilian","Investigator","Patrol officer"}[career]);}
        else if(command==10&&utility.powered(a.getBlockPos()))call(w,a);
        else if(command==11&&a==p&&career>0){
            if(trace!=null&&trace.isWithinDistance(a.getPos(),6)&&time-traceTime<48000){
                police.report(time,ASSAULT,-1,TRACE,-1,-1,trace,"Physical evidence");cash+=35;trace=null;tell("Evidence filed   +$35");
            }else if(career==2&&police.active(time)!=null&&police.active(time).at.isWithinDistance(a.getPos(),8)&&seen!=police.archive.size()){
                cash+=45;seen=police.archive.size();tell("Patrol completed   +$45");
            }else tell("Attend the last scene in person");
        }else if(command==12){
            if(time%24000<2000||time%24000>10000)tell("Shift starts at 08:00 and ends at 16:00");
            else if(shift==time/24000)tell("Already worked today");
            else if(Routine.at(15,-31).isWithinDistance(a.getPos(),10)||Routine.at(96,-32).isWithinDistance(a.getPos(),10)){
                shift=time/24000;advance(w,2000);cash+=65+Math.min(skill,25);skill++;tell("Two-hour shift completed");
            }else tell("Apply inside the diner or market");
        }else if(command==13&&pay(18)){meals+=2;bandages++;tell("Two meals and one dressing");}
        else if(command==14&&meals>0){meals--;hunger=100;body.stamina=100;tell("Meal finished");}
        else if(command==15||command==16){
            int which=-1;for(int i=0;i<Routine.COUNT;i++)if(i!=4&&Routine.FRONT[i].isWithinDistance(a.getPos(),18))which=i;
            if(which<0)tell("Stand at the home you want");
            else if(pay(command==15?45:650)){
                if(command==15){lease=which;rentDue=time+24000;}else{home=which;if(lease==which)lease=-1;}
                tell("Keys issued   /   Residence "+(which+1));
            }
        }else if(command==17){days=days==1?2:days==2?3:days==3?6:1;tell("Day length "+(days*20)+" min");}
        else if(command==18){cursor=cursor<=0?police.archive.size()-1:cursor-1;}
        else if(command==19&&car!=null&&car.id()==3&&career==2){priority=120;target=Math.abs(car.getX()+10)>Math.abs(car.getZ()-2)?0:2;tell("Signal priority requested");}
        else if(command==20&&car!=null&&!a.hasVehicle()&&pay(28)){car.requestTeleport(33.5,64,22.5);car.autoDir=0;car.drive.speed=0;tell("Towed to the garage");}
        else if(command==21&&pay(bill)){bill=0;tell("Bills settled");}
        else if(command==22&&lease+home>=-1){
            var point=Routine.FRONT[home>=0?home:lease];
            if(point.isWithinDistance(a.getPos(),20)){advance(w,6000);body.heal(24);a.heal(5);tell("Rested at home");}else tell("Return to your residence");
        }else if(command==23&&a==p&&career==2){
            var suspects=w.getEntitiesByClass(Jeff.class,a.getBoundingBox().expand(4),j->a.canSee(j)&&j.down()>0);
            if(!suspects.isEmpty()){detain(w,suspects.get(0));cash+=75;}
            else tell("No subdued suspect within reach");
        }else if(noticeTicks<=0)tell("Unavailable here");
        n.markDirty();
    }
    void detain(ServerWorld w,LivingEntity a){
        if(a.hasVehicle()&&a.getVehicle() instanceof Motor m)m.stop(a);
        if(a instanceof Jeff j){
            if(j.driver!=null)Night.of(w).story.move(w,j,Routine.at(87,55));
            else j.requestTeleport(87.5,64,55.5);
            custody=1;escape=0;bill+=75;tell("Custody   /   Find the interview desk");
        }else if(a instanceof ServerPlayerEntity p){
            p.teleport(w,-70,64,72,0,0);self.stabilize(false);p.setHealth(15);bill+=insured?15:90;advance(w,2000);
        }
        challenge=0;
    }
    void custody(ServerWorld w,Jeff j){
        BlockPos dest=escape==0?Routine.at(81,59):escape==1?Routine.at(81,51):Routine.at(69,44);
        if(dest.isWithinDistance(j.getPos(),3)&&(keys&Jeff.READ)!=0){
            if(++escape==3){
                custody=0;police.report(time,ESCAPE,1,OFFICER,-1,-1,dest,"Escaped custody");tell("Escape reported   /   New search");
            }
        }else tell("Custody   R   "+new String[]{"Interview desk","Rear gate","Leave the grounds"}[escape]+"   "+dest.getX()+", "+dest.getZ());
    }
    void tick(ServerWorld w,ServerPlayerEntity p,Night n){
        if(!n.campaign)return;
        accounts=n.accounts;
        if(w.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_DAYLIGHT_CYCLE))
            w.getGameRules().get(net.minecraft.world.GameRules.DO_DAYLIGHT_CYCLE).set(false,w.getServer());
        time=w.getTimeOfDay();
        if(!n.locked()&&time%24000==11500&&clockStep==0&&time/24000%3==1)w.setWeather(0,7200,true,true);
        own.tick(w.getTime());jeff.tick(w.getTime());
        if(++clockStep>=days){clockStep=0;advance(w,1);if(time%1000==0)hunger=Math.max(0,hunger-3);}
        if(lease>=0&&time>=rentDue){if(cash>=45){cash-=45;rentDue=time+24000;}else{lease=-1;tell("Lease expired");}}
        if(noticeTicks>0)noticeTicks--;if(reflection>0)reflection--;
        if(recovery>0&&--recovery==0)tell("Road cleared   /   Repair invoice available");
        if(crawl>0)crawl--;
        if(w.getTime()%4==0)for(int i=0;i<8;i++){
            if((deceased&(1<<i))==0)w.getChunkManager().addTicket(net.minecraft.server.world.ChunkTicketType.POST_TELEPORT,
                new ChunkPos(n.locations[i]==null?Routine.FRONT[i]:n.locations[i]),2,-100-i);
        }
        if(p.age%20==1){Motor.spawn(w,this);n.markDirty();}
        utility.tick(w,this);traffic(w);
        if(!(p.getCameraEntity() instanceof LivingEntity a))return;
        if(a instanceof Jeff j){
            if(crawl==0&&j.getPose()==EntityPose.SWIMMING&&!w.isSpaceEmpty(j,new Box(j.getX()-.3,j.getY(),j.getZ()-.3,j.getX()+.3,j.getY()+1.92,j.getZ()+.3)))crawl=5;
            j.setPose(crawl>0?EntityPose.SWIMMING:seated?EntityPose.CROUCHING:EntityPose.STANDING);
            if(custody>0&&!n.locked())custody(w,j);
            if(j.hasVehicle()&&j.getVehicle() instanceof Motor&&n.locked()&&n.story.goal().isWithinDistance(j.getPos(),3.6))((Motor)j.getVehicle()).stop(j);
        }else if(!n.locked()&&a==p){
            if(!p.isAlive())return;
            self.submerged=p.isSubmergedInWater();self.tick(false);
            if(self.critical()&&p.isAlive()){p.kill();return;}
            if(!p.hasVehicle()&&!p.isSpectator())Combat.resolve(p,self,Combat.move(p,self,keys,false),false);
            if(p.age%10==0){
                if(self.legs()<.96f||hunger<10)p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.SLOWNESS,15,self.legs()<.6?2:0,false,false,false));
            }
        }
        if((keys&15)!=0)seated=false;
        if(p.age%4==0)sync(w,p,a,n);
    }
    void sync(ServerWorld w,ServerPlayerEntity p,LivingEntity a,Night n){
        var data=new NbtCompound();
        var b=a instanceof Jeff j?j.body:self;
        data.putString("Time",clock());data.putBoolean("Locked",n.locked());data.putInt("Scale",days);
        Armor.inspect(a,data);data.putInt("Accounts",n.accounts);data.putInt("Deceased",deceased);
        b.vitals(data);data.putInt("Stamina",b.stamina);data.putIntArray("Damage",b.injury);data.putInt("Guard",b.guard);
        data.putInt("Kits",kits);data.putInt("Cash",cash);data.putInt("Hunger",hunger);data.putInt("Meals",meals);data.putInt("Bandages",bandages);data.putInt("Bill",bill);
        data.putInt("Career",career);data.putInt("Skill",skill);data.putInt("Lease",lease);data.putInt("Home",home);data.putBoolean("Insurance",insured);
        data.putInt("Flood",flood);data.putBoolean("Mirror",reflection>0);data.putBoolean("Crawl",crawl>0);data.putBoolean("Seat",seated);
        var q=Utilities.aim(w,a);String targetName=Utilities.name(w,q);
        if(!targetName.isBlank())data.putString("Object",targetName.replace('_',' '));
        data.putString("Notice",noticeTicks>0?notice:"");
        data.putString("District",Utilities.DISTRICTS[Utilities.district(a.getBlockPos())]);data.putBoolean("Power",utility.powered(a.getBlockPos()));
        Motor m=Motor.near(a);
        if(m!=null){
            data.putString("Model",Motor.TYPES[m.id()]);data.putBoolean("Drive",m.hasPassenger(a));data.putInt("Speed",(int)(Math.abs(m.drive.speed)*72));
            data.putInt("Gear",m.drive.gear);data.putInt("Wear",m.drive.damage);data.putInt("Fuel",m.drive.fuel/100);
        }
        if(!police.archive.isEmpty()){
            int id=cursor<0?police.archive.size()-1:cursor;var f=police.archive.get(id);
            data.putString("Case","#"+(id+1)+"   "+INCIDENT[f.reason]+"   "+new String[]{"Filed","Patrol","Search"}[f.stage(time)]);
            data.putString("Clues",f.evidence());data.putString("Who",f.description+"    "+f.at.getX()+", "+f.at.getZ());
        }
        data.putIntArray("Trust",trust);data.putIntArray("Fear",fear);
        for(int i=0;i<8;i++){
            var r=n.locations[i]==null?Routine.FRONT[i]:n.locations[i];
            data.putLong("Where"+i,r.asLong());
        }
        (a instanceof Jeff?jeff:own).sync(w,a,data);
        var packet=PacketByteBufs.create();packet.writeNbt(data);ServerPlayNetworking.send(p,Fairmont.CITY,packet);
    }
    NbtCompound save(){
        var t=new NbtCompound();t.putInt("Kits",kits);t.putInt("Deceased",deceased);t.put("Dispatch",police.save());t.put("Utilities",utility.save());t.put("Self",self.save());
        t.put("Own",own.save());t.put("Jeff",jeff.save());
        t.putIntArray("Fear",fear);t.putIntArray("Trust",trust);t.putIntArray("Friends",friends);
        t.putLongArray("Grid",new ArrayList<>(grid));
        var o=new NbtCompound();originals.forEach((l,s)->o.putString(l.toString(),s));t.put("Originals",o);
        t.putLong("Storm",nextStorm);t.putLong("Shift",shift);t.putLong("Due",rentDue);t.putLong("Borrow",borrow);t.putLong("End",borrowEnd);
        if(trace!=null){t.putLong("Trace",trace.asLong());t.putLong("TraceTime",traceTime);}
        t.putIntArray("State",new int[]{fleet,deeds,career,cash,meals,hunger,skill,bandages,bill,lease,home,flood,recovery,custody,escape,days,insured?1:0,seen});
        return t;
    }
    void load(NbtCompound t){
        int[] s=t.getIntArray("State");if(s.length!=18)return;
        own.load(t.getCompound("Own"));jeff.load(t.getCompound("Jeff"));
        if(t.contains("Kits"))kits=t.getInt("Kits");deceased=t.getInt("Deceased");fleet=s[0];deeds=s[1];career=s[2];cash=s[3];meals=s[4];hunger=s[5];skill=s[6];bandages=s[7];bill=s[8];lease=s[9];home=s[10];flood=s[11];recovery=s[12];custody=s[13];escape=s[14];days=s[15];insured=s[16]!=0;seen=s[17];
        nextStorm=t.getLong("Storm");shift=t.getLong("Shift");rentDue=t.getLong("Due");borrow=t.getLong("Borrow");borrowEnd=t.getLong("End");
        if(t.contains("Trace")){trace=BlockPos.fromLong(t.getLong("Trace"));traceTime=t.getLong("TraceTime");}
        for(long l:t.getLongArray("Grid"))grid.add(l);
        var o=t.getCompound("Originals");for(String k:o.getKeys())originals.put(Long.parseLong(k),o.getString(k));
        System.arraycopy(t.getIntArray("Fear"),0,fear,0,8);System.arraycopy(t.getIntArray("Trust"),0,trust,0,8);System.arraycopy(t.getIntArray("Friends"),0,friends,0,8);
        police.load(t.getCompound("Dispatch"));utility.load(t.getCompound("Utilities"));self.load(t.getCompound("Self"));
    }
}
