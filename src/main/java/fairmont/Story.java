package fairmont;

import java.util.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.util.math.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.networking.v1.*;
import static fairmont.Script.*;

/** One director per overworld. Only the current performance is transient. */
final class Story {
    private String key="";
    final Pockets pockets=new Pockets();
    int line=-1,phase,trust,failures;
    int found,selected;
    boolean examining;
    List<Lead> clues(){return leads.getOrDefault(scene().id(),List.of());}
    boolean searching(){return line<0&&Integer.bitCount(found)<clues().size();}
    BlockPos goal(){return searching()?clues().get(selected).pos():scene().pos();}
    void cycle(){
        if(!searching())return;
        do{selected=(selected+1)%clues().size();}while((found&(1<<selected))!=0);
    }
    boolean finished,applied;
    final Map<String,Integer> decisions=new TreeMap<>();
    private final List<Resident> cast=new ArrayList<>();
    private int elapsed,help,points,timer,lastKeys,delay,stage,pulse;
    private String hint="";
    private boolean started;
    private int raceLimit,arrival;
    Scene scene(){return scenes.get(index.getOrDefault(key,0));}
    int number(){return index.getOrDefault(key,0);}
    boolean past(String id){return finished||number()>=index.get(id);}
    void load(NbtCompound tag){
        pockets.read(tag);key=tag.getString("Beat");line=tag.contains("Line")?tag.getInt("Line"):-1;
        found=tag.getInt("Found");selected=tag.getInt("Selected");examining=tag.getBoolean("Inspect");
        phase=tag.getInt("Look");trust=tag.getInt("Bond");finished=tag.getBoolean("Free");
        applied=tag.getBoolean("BuiltBeat");failures=tag.getInt("Retries");
        var choices=tag.getCompound("Choices");
        for(String id:choices.getKeys())decisions.put(id,choices.getInt(id));
    }
    NbtCompound save(){
        var n=new NbtCompound();pockets.write(n);n.putString("Beat",key);n.putInt("Line",line);
        n.putInt("Found",found);n.putInt("Selected",selected);n.putBoolean("Inspect",examining);
        n.putInt("Look",phase);n.putInt("Bond",trust);n.putBoolean("Free",finished);
        n.putBoolean("BuiltBeat",applied);n.putInt("Retries",failures);
        var choices=new NbtCompound();decisions.forEach(choices::putInt);n.put("Choices",choices);return n;
    }
    void clear(){
        for(var r:cast)if(!r.isRemoved())r.discard();
        cast.clear();started=false;stage=elapsed=points=timer=delay=pulse=help=0;hint="";
    }
    void resume(){clear();lastKeys=0;}
    private static void effect(ServerWorld w,Entity j,SoundEvent sound,float vol,float pitch){
        w.playSound(null,j.getBlockPos(),sound,SoundCategory.PLAYERS,vol,pitch);
    }
    private void enter(ServerWorld w,Jeff j){
        var s=scene();
        key=s.id();started=true;arrival=-1;
        if(s.action().equals("race")){
            double meters=Math.sqrt(s.pos().getSquaredDistance(scenes.get(number()-1).pos()));
            raceLimit=(int)(55+meters*(phase>=4?1.65:3.05));
        }
        if(!applied){
            applied=true;
            int clock=switch(key){
                case "supper","family" -> 11700;
                case "night","lamp" -> 15800;
                case "paper","dance","copy","visitor","unwrap" -> 6100;
                case "call","locker","together" -> 9900;
                default -> s.time();
            };
            if(clock>=0){
                w.getGameRules().get(net.minecraft.world.GameRules.DO_DAYLIGHT_CYCLE).set(false,w.getServer());
                long now=w.getTimeOfDay();
                w.setTimeOfDay(now+Math.floorMod(clock-now,24000L));
                w.setWeather(24000,0,false,false);
            }
            if(key.equals("storm"))w.setWeather(0,8000,true,false);
            if(key.equals("ash")){new Town(w).change(key,0);Night.of(w).paths=null;}
            if(key.equals("ward")){phase=2;move(w,j,new BlockPos(-70,64,78));}
            if(key.equals("home")){phase=3;move(w,j,new BlockPos(-70,64,-18));}
            if(key.equals("street"))phase=4;
            if(!s.music().isBlank())effect(w,j,Fairmont.MUSIC.get(s.music()),.65f,1);
            if(s.action().equals("phone"))w.playSound(null,s.pos(),Fairmont.PHONE,SoundCategory.BLOCKS,1.4f,1);
            Night.of(w).markDirty();
        }
        if(phase<4)j.body.style=Style.BOX;else if(phase>=5&&j.look()<5)j.body.style=Style.KNIFE;
        j.look(phase);
    }
    private void spawn(ServerWorld w,Jeff j){
        var s=scene();
        boolean traveling=s.action().equals("pair")||s.action().equals("race");
        if(s.cast().isEmpty()||!cast.isEmpty()||(!traveling&&!s.pos().isWithinDistance(j.getPos(),24)))return;
        int i=0;
        for(String person:s.cast().split(",")){
            int role=Arrays.asList(Resident.NAMES).indexOf(person);
            var actor=Fairmont.PERSON.create(w);
            int[][] offsets={{0,-2},{2,-1},{-2,-1},{2,1},{-2,1},{0,3}};
            var preferred=traveling&&i==0?j.getBlockPos().add(2,0,0):s.pos().add(offsets[i][0],0,offsets[i][1]);
            if(key.equals("drive")&&i==0)preferred=preferred.west();
            var safe=Night.landing(w,Vec3d.ofBottomCenter(preferred),true);
            actor.populate(role,safe==null?s.pos():BlockPos.ofFloored(safe));
            actor.stage=true;actor.setInvulnerable(true);actor.setPersistent();
            actor.lead=j;actor.follow=s.action().equals("pair")&&i==0;
            if(w.spawnEntity(actor))cast.add(actor);
            i++;
        }
    }
    void move(ServerWorld w,Jeff j,BlockPos p){
        var pos=Night.landing(w,Vec3d.ofBottomCenter(p),true);
        if(pos==null)return;
        // A jump beyond tracking range can destroy the client-side camera entity.
        // Reattach only after the destination is loaded and Jeff is tracked there.
        var pDriver=j.driver;
        boolean far=pDriver!=null&&j.getPos().squaredDistanceTo(pos)>32*32;
        if(far){
            pDriver.setCameraEntity(pDriver);j.release();
            w.getChunkManager().addTicket(net.minecraft.server.world.ChunkTicketType.POST_TELEPORT,new ChunkPos(p),2,pDriver.getId());
        }
        j.requestTeleport(pos.x,pos.y,pos.z);j.setVelocity(0,0,0);j.fallDistance=0;
        Night.observe(j,w);
        if(far){
            var n=Night.of(w);n.arriving=true;n.wait=0;
            pDriver.teleport(w,pos.x,pos.y,pos.z,pDriver.getYaw(),pDriver.getPitch());
        }
    }
    private String lineText(String text){
        // A line may refer back to a remembered answer or to a challenge result.
        if(!text.startsWith("~"))return text;
        var terms=text.substring(1).split("~",-1);
        return terms[terms[0].equals("bond")?trust>=3?1:2:decisions.getOrDefault(terms[0],0)==1?1:2];
    }
    private void send(ServerPlayerEntity p,Jeff j,String words,String controls){
        var b=PacketByteBufs.create();
        b.writeInt(finished?-1:number());b.writeString(words);b.writeString(controls);b.writeInt(trust);
        b.writeBoolean(line>=0||examining);b.writeInt(phase);
        b.writeInt(searching()?selected:-1);b.writeInt(Integer.bitCount(found));
        b.writeInt(pockets.contents);b.writeInt(pockets.held);
        ServerPlayNetworking.send(p,Fairmont.PAGE,b);
    }
    private void next(ServerPlayerEntity p,Jeff j){
        var w=p.getServerWorld();var n=Night.of(w);
        var s=scene();
        pockets.complete(key,decisions.getOrDefault(key,0));
        new Town(w).change(key,decisions.getOrDefault(key,0));
        switch(key){
            case "closet" -> phase=1;
            case "unwrap" -> j.body.treat(3);
            case "mirror" -> {phase=4;effect(w,j,Fairmont.MUSIC.get("grip"),1,1);}
            case "drawer" -> {phase=5;effect(w,j,Fairmont.MUSIC.get("draw"),1,1);}
            case "flash" -> {j.body.wound(0,56,Body.Cause.BURN);j.body.wound(1,28,Body.Cause.BURN);w.spawnParticles(ParticleTypes.FLAME,j.getX(),j.getY()+1,j.getZ(),110,.7,.8,.7,.09);effect(w,j,SoundEvents.BLOCK_FIRE_EXTINGUISH,1,.75f);}
            case "arrest","answer","lastknock" -> effect(w,j,SoundEvents.BLOCK_WOODEN_DOOR_CLOSE,.6f,.8f);
        }
        if(phase<4)j.body.style=Style.BOX;else if(phase>=5&&j.look()<5)j.body.style=Style.KNIFE;
        j.look(phase);
        clear();line=-1;applied=false;found=selected=0;examining=false;
        int i=number()+1;
        if(i>=scenes.size()){
            finished=true;j.look(6);send(p,j,"","");
            Night.say(p,"Free roam   ·   J to switch   ·   B for local stories");
            w.getGameRules().get(net.minecraft.world.GameRules.DO_DAYLIGHT_CYCLE).set(true,w.getServer());
            w.setWeather(10000,0,false,false);
        }else key=scenes.get(i).id();
        n.markDirty();
    }
    private void remember(ServerWorld w,int value){
        if(decisions.put(key,value)==null&&value==1&&scene().choice())trust++;
        Night.of(w).markDirty();
    }
    private void converse(ServerWorld w,Jeff j){
        line=0;stage=0;hint="";
        var prop=Pockets.pickup(key);
        if(prop!=null){
            pockets.add(prop);
            effect(w,j,SoundEvents.ENTITY_ITEM_PICKUP,.39f,.73f);
        }
        effect(w,j,SoundEvents.ITEM_BOOK_PAGE_TURN,.22f,1.18f);
        Night.of(w).markDirty();
    }
    private void game(ServerWorld w,Jeff j,int keys,int edge,boolean near){
        var s=scene();String a=s.action();
        if(stage==0){
            if(!near)return;
            var need=Pockets.required(key);
            if(need!=null&&pockets.hand()!=need)return;
            if(a.startsWith("fight")||a.startsWith("beat")||a.equals("hold")||a.equals("listen")||a.equals("quiet")||a.equals("strike")){
                stage=1;timer=0;
            }else if(s.choice()){
                if((edge&(Jeff.READ|Jeff.ALT))!=0){
                    remember(w,(edge&Jeff.READ)!=0?1:2);converse(w,j);
                }
                return;
            }else if((edge&Jeff.READ)!=0){
                if(a.equals("race"))remember(w,arrival>=0&&arrival<=raceLimit?1:2);
                if(a.equals("pair"))effect(w,j,SoundEvents.BLOCK_WOOD_PLACE,.6f,.7f);
                if(a.equals("phone"))effect(w,j,SoundEvents.BLOCK_LEVER_CLICK,.6f,1);
                converse(w,j);return;
            }else return;
        }
        timer++;
        if(s.duel()){
            if(cast.isEmpty()){stage=0;return;}
            var rival=cast.get(0);
            int need=Integer.parseInt(a.substring(5));
            int length=need>4?38:50, attack=timer%length;
            double dist=rival.distanceTo(j);
            if(!s.pos().isWithinDistance(j.getPos(),7)){move(w,j,s.pos());timer=0;hint="Back in the fight";return;}
            j.body.style=Style.BOX;
            int blow=Combat.move(j,j.body,keys,false);
            boolean guard=j.body.guard>0;
            if(dist>2.15&&timer%5==0)rival.getNavigation().startMovingTo(j,1.08);
            if(dist<=2.15)rival.getNavigation().stop();
            String state=attack>=length-12?"GUARD NOW":"Close in and strike";
            if(attack==length-10)effect(w,rival,SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,.44f,.7f);
            if(attack==length-1&&dist<=3.15){
                rival.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                int impact=j.body.block(12+need);
                if(impact==0||guard&&j.body.stagger==0){
                    if(impact>0)j.body.hit(2,impact);
                    points++;effect(w,j,SoundEvents.ITEM_SHIELD_BLOCK,.6f,1.4f);}
                else {j.body.hit((timer/length)%6,impact);j.setHealth(Math.max(1,j.getHealth()-5));j.takeKnockback(.52,rival.getX()-j.getX(),rival.getZ()-j.getZ());
                    effect(w,j,SoundEvents.ENTITY_PLAYER_HURT,1,1);}
            }
            if(blow>0&&!guard){
                if(dist<3.25&&j.canSee(rival)&&j.getRotationVec(1).dotProduct(rival.getPos().subtract(j.getPos()).normalize())>.28&&attack<length-8){
                    points+=blow==3?2:1;rival.takeKnockback(blow==3?.82:.35,j.getX()-rival.getX(),j.getZ()-rival.getZ());
                    effect(w,j,SoundEvents.ENTITY_PLAYER_ATTACK_STRONG,.8f,1);
                }
            }
            if(j.getHealth()<=1||j.body.critical()){failures++;stage=0;points=0;j.setHealth(40);j.body.stabilize(true);move(w,j,s.pos());}
            hint=state+"   "+points+" / "+need+"   ·   Attack   K heavy   Use guard   Alt evade";
            if(points>=need){rival.getNavigation().stop();rival.setPose(net.minecraft.entity.EntityPose.SWIMMING);converse(w,j);}
        }else if(a.startsWith("beat")){
            String pattern=a.substring(4);int beat=timer%42;
            boolean left=pattern.charAt(points)=='L';
            hint="Match   "+(left?"R":"Y")+"   ·   "+(beat<12?"wait…":"NOW")+"   "+points+" / "+pattern.length();
            if(beat==12)effect(w,j,SoundEvents.BLOCK_NOTE_BLOCK_HARP.value(),.75f,left?.8f:1.3f);
            if((edge&(Jeff.READ|Jeff.ALT))!=0&&beat>=12){
                if((edge&(left?Jeff.READ:Jeff.ALT))!=0){
                    points++;timer=0;effect(w,j,SoundEvents.BLOCK_WOOD_HIT,.7f,left?.85f:1.15f);
                    if(points==pattern.length())converse(w,j);
                }else {timer=0;effect(w,j,SoundEvents.BLOCK_BAMBOO_HIT,.4f,.6f);}
            }
        }else{
            int mask=switch(a){case "quiet"->Jeff.QUIET;case "listen"->Jeff.FOCUS;case "strike"->Jeff.ATTACK;default->Jeff.READ;};
            if(!near)points=0;
            else if((keys&mask)!=0)points++;else points=Math.max(points-2,0);
            int need=a.equals("strike")?16:42;
            hint="Hold "+switch(a){case "quiet"->"G · stay silent";case "listen"->"H · focus";case "strike"->"Attack · commit";default->"R · steady";}+"   "+(100*points/need)+"%";
            if(points>=need){
                if(a.equals("strike")){j.swingHand(net.minecraft.util.Hand.MAIN_HAND);effect(w,j,Fairmont.SLASH,.7f,1);}
                converse(w,j);
            }
        }
    }
    private static boolean near(BlockPos pos,Jeff j){
        return Vec3d.ofBottomCenter(pos).squaredDistanceTo(j.getPos())<=3.12*3.12&&Math.abs(j.getY()-pos.getY())<2.2;
    }
    private void search(ServerPlayerEntity p,Jeff j,int keys,int edge){
        var w=p.getServerWorld();
        boolean ordered=key.equals("notices");
        if((keys&Jeff.HELP)!=0)help++;else help=0;
        if(help==32&&!examining)move(w,j,goal());
        if(!examining&&!ordered){
            if((edge&Jeff.ALT)!=0){cycle();Night.of(w).markDirty();}
            else if(!near(goal(),j)){
                for(int i=0;i<clues().size();i++){
                    if((found&(1<<i))==0&&near(clues().get(i).pos(),j)){selected=i;break;}
                }
            }
        }
        if((edge&Jeff.READ)!=0){
            if(examining){
                found|=1<<selected;examining=false;cycle();help=0;
                if(ordered&&searching())w.setTimeOfDay(w.getTimeOfDay()+48000);
                Night.of(w).markDirty();
                if(!searching()){send(p,j,"","Follow the bearing");return;}
            }else if(near(goal(),j)){
                examining=true;Night.of(w).markDirty();
                effect(w,j,SoundEvents.ITEM_BOOK_PAGE_TURN,.45f,.77f);
            }
        }
        var pos=goal();
        if(elapsed%10==1&&pos.isWithinDistance(j.getPos(),32))
            w.spawnParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+.64,pos.getZ()+.5,3,.16,.2,.16,.009);
        String control=examining?"R   Close":(near(pos,j)?"R   Inspect":"B   Directions")+(ordered?"":"     Y   Other lead");
        if(elapsed%4==1||edge!=0)send(p,j,examining?clues().get(selected).text():"",control);
    }
    void tick(ServerPlayerEntity p,Jeff j){
        var w=p.getServerWorld();
        if(finished)return;
        if(!started)enter(w,j);
        var s=scene();elapsed++;
        if(delay>0)delay--;
        if(cast.stream().anyMatch(Entity::isRemoved)){for(var r:cast)r.discard();cast.clear();}
        if(!searching())spawn(w,j);
        int keys=j.input(),edge=(keys&~lastKeys)|j.consumePresses();lastKeys=keys;
        if((edge&Jeff.POCKET)!=0&&line<0&&!examining){
            pockets.cycle();Night.of(w).markDirty();
            effect(w,j,SoundEvents.ITEM_ARMOR_EQUIP_LEATHER,.6f,.95f);
        }
        if(searching()){
            search(p,j,keys,edge);
            return;
        }
        boolean near=near(s.pos(),j);
        if(s.action().equals("race")&&line<0){
            if(near&&arrival<0)arrival=elapsed;
            if(!cast.isEmpty()&&elapsed%14==1){
                var runner=cast.get(0);

                var pos=Vec3d.ofBottomCenter(Night.of(w).route(w,runner.getBlockPos(),s.pos()));
                runner.getNavigation().startMovingTo(pos.x,pos.y,pos.z,1.36);
            }
        }
        if((keys&Jeff.HELP)!=0)help++;else help=0;
        if(help==32&&line<0){
            if(s.action().equals("race")&&!near)arrival=raceLimit+1;
            if(near&&stage>0){remember(w,2);converse(w,j);}
            else move(w,j,s.pos());
        }
        if(line<0){
            game(w,j,keys,edge,near);
            if((elapsed%10)==1&&Pockets.pickup(key)==null&&s.pos().isWithinDistance(j.getPos(),32))
                w.spawnParticles(ParticleTypes.END_ROD,s.pos().getX()+.5,s.pos().getY()+.42,s.pos().getZ()+.5,2,.16,.18,.16,.004);
        }else if((edge&Jeff.READ)!=0){
            if(++line>=s.lines().size()){next(p,j);return;}
            Night.of(w).markDirty();
        }
        String words="",controls="";
        if(line>=0){
            words=lineText(s.lines().get(line));
            controls="R   "+(line+1)+" / "+s.lines().size();
            for(var r:cast)if(words.startsWith(Resident.NAMES[r.role()]+">"))r.getLookControl().lookAt(j,40,30);
        }else if(!near&&stage==0)controls="Follow the bearing   ·   B for directions";
        else if(stage>0)controls=hint;
        else if(Pockets.required(key)!=null&&pockets.hand()!=Pockets.required(key))controls=pockets.prompt(key);
        else if(s.choice())controls="R   "+s.action().substring(1).replace("/","       Y   ");
        else controls="R   "+pockets.prompt(key);
        if(s.action().equals("race")&&line<0&&(Pockets.required(key)==null||pockets.hand()==Pockets.required(key))){
            String time=arrival>=0?(arrival<=raceLimit?"Made it":"Too late"):elapsed>raceLimit?"Time up":"Sprint    "+((raceLimit-elapsed+19)/20)+"s";
            controls=time+(near?"    ·    R   Interact":"    ·    Reach the marker");
        }
        if(help>0&&help<32)controls="Assist   "+help+" / 32";
        if(elapsed%4==1||edge!=0)send(p,j,words,controls);
    }
}
