package fairmont;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Singleplayer. Store the return point before attaching the view. No inventory swaps. */
public final class Night extends PersistentState {
    UUID jeff, owner;
    BlockPos last;
    Vec3d home;
    float yaw, pitch;
    GameMode mode;
    long cooldown;
    int wait;
    boolean requested,checked,study,arriving;
    int populated,accounts,reports,injuries;
    final BlockPos[] locations=new BlockPos[Routine.COUNT];
    void locate(int role,BlockPos pos){
        if(!pos.equals(locations[role])){locations[role]=pos.toImmutable();markDirty();}
    }
    Sidewalks paths;
    BlockPos route(ServerWorld w,BlockPos from,BlockPos goal){
        if(!campaign)return goal;
        if(paths==null)paths=new Sidewalks(w);
        return paths.via(from,goal);
    }
    boolean campaign;
    final Story story=new Story();
    final City city=new City();
    boolean locked(){return campaign&&!story.finished;}
    void setup(ServerWorld world){
        if(checked)return;
        var root=world.getServer().getSavePath(net.minecraft.util.WorldSavePath.ROOT);
        study=java.nio.file.Files.isRegularFile(root.resolve("fairmont.study"));
        campaign=Fairview.chosen(world)||java.nio.file.Files.isRegularFile(root.resolve("fairmont.campaign"));
        checked=true;
    }
    void neighborhood(ServerWorld world,ServerPlayerEntity player){
        setup(world);
        if(campaign){
            if(populated==0){
                boolean preset=Fairview.chosen(world);
                if(preset)Fairview.build(world);
                new Town(world).build();
                if(preset)player.teleport(world,-68.5,64,-22.5,180,0);
                populated=1<<16;
                markDirty();
            }
            for(int i=0;i<Routine.COUNT;i++){
                if((populated&(1<<i))!=0||!world.isChunkLoaded(Routine.FRONT[i]))continue;
                var actor=Fairmont.PERSON.create(world);
                actor.populate(i,Routine.FRONT[i]);
                if(world.spawnEntity(actor)){populated|=1<<i;locate(i,actor.getBlockPos());markDirty();}
            }
            return;
        }
        if(!study)return;
        if(player.age==24) say(player,"Fairmont Avenue   ·   J to switch   ·   Talk to the neighbors with Use");
        if(populated==7||player.age<8)return;
        BlockPos[] positions={new BlockPos(-66,64,-11),new BlockPos(-51,64,9),new BlockPos(-94,64,15)};
        for(int i=0;i<positions.length;i++) {
            if((populated&(1<<i))!=0||!world.isChunkLoaded(positions[i]))continue;
            var body=Fairmont.PERSON.create(world);
            if(body==null)continue;
            body.populate(i,positions[i]);
            if(world.spawnEntity(body)){populated|=1<<i;markDirty();}
        }
        if(populated==7){
            // Add a lit call box on the study sidewalk without replacing any existing blocks.
            var post=Routine.PHONE.add(0,0,2);
            var fixtures=java.util.List.of(net.minecraft.block.Blocks.POLISHED_ANDESITE,net.minecraft.block.Blocks.GRAY_CONCRETE,net.minecraft.block.Blocks.SEA_LANTERN);
            for(int h=0;h<fixtures.size();h++)if(world.isAir(post.up(h)))world.setBlockState(post.up(h),fixtures.get(h).getDefaultState());
            var box=post.up().north();
            if(world.isAir(box))world.setBlockState(box,net.minecraft.block.Blocks.STONE_BUTTON.getDefaultState().with(net.minecraft.state.property.Properties.HORIZONTAL_FACING,Direction.NORTH));
            world.playSound(null,player.getBlockPos(),Fairmont.LATE,net.minecraft.sound.SoundCategory.RECORDS,.46f,1);
        }
    }
    static Night of(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(Night::read,Night::new,"fairmont_night");
    }
    public NbtCompound writeNbt(NbtCompound out) {
        out.putInt("Populated",populated);
        for(int i=0;i<locations.length;i++)if(locations[i]!=null)out.putLong("Neighbor"+i,locations[i].asLong());
        out.putInt("Accounts",accounts);out.putInt("Reports",reports);out.putInt("Injuries",injuries);
        out.put("Story",story.save());out.put("City",city.save());
        if(jeff!=null) {
            out.putUuid("Jeff",jeff);
            out.putLong("Last",last.asLong());
        }
        if(owner!=null) {
            out.putUuid("Owner",owner);
            out.putDouble("X",home.x); out.putDouble("Y",home.y); out.putDouble("Z",home.z);
            out.putFloat("Yaw",yaw); out.putFloat("Pitch",pitch);
            out.putString("Mode",mode.getName());
        }
        return out;
    }
    static Night read(NbtCompound in) {
        Night n=new Night();
        n.populated=in.getInt("Populated");
        for(int i=0;i<n.locations.length;i++)if(in.contains("Neighbor"+i))n.locations[i]=BlockPos.fromLong(in.getLong("Neighbor"+i));
        n.accounts=in.getInt("Accounts");n.reports=in.getInt("Reports");n.injuries=in.getInt("Injuries");
        n.story.load(in.getCompound("Story"));n.city.load(in.getCompound("City"));
        if(in.containsUuid("Jeff")) {
            n.jeff=in.getUuid("Jeff"); n.last=BlockPos.fromLong(in.getLong("Last"));
        }
        if(in.containsUuid("Owner")) {
            n.owner=in.getUuid("Owner"); n.mode=GameMode.byName(in.getString("Mode"));
            n.home=new Vec3d(in.getDouble("X"),in.getDouble("Y"),in.getDouble("Z"));
            n.yaw=in.getFloat("Yaw"); n.pitch=in.getFloat("Pitch");
        }
        return n;
    }
    static void observe(Jeff j,ServerWorld w) {
        Night n=of(w);
        if(j.getUuid().equals(n.jeff)&&!j.getBlockPos().equals(n.last)) {
            n.last=j.getBlockPos(); n.markDirty();
        }
    }
    static void say(ServerPlayerEntity p,String line){ p.sendMessage(Text.literal(line),true); }
    static boolean safe(ServerWorld w,Vec3d at) {
        var foot=BlockPos.ofFloored(at);
        var floor=foot.down();
        return w.getWorldBorder().contains(foot) && w.getBlockState(floor).isSolidBlock(w,floor)
            &&w.getFluidState(foot).isEmpty()&&w.getFluidState(foot.up()).isEmpty()
            &&w.getBlockState(foot).isAir()&&w.getBlockState(foot.up()).isAir()
            &&w.isSpaceEmpty(new Box(at.x-.32,at.y,at.z-.32,at.x+.32,at.y+1.95,at.z+.32));
    }
    static Vec3d landing(ServerWorld w,Vec3d at,boolean preserve) {
        if(preserve&&safe(w,at))return at;
        for(var pos:BlockPos.iterateOutwards(BlockPos.ofFloored(at),6,4,6)){
            var goal=Vec3d.ofBottomCenter(pos);
            if(safe(w,goal))return goal;
        }
        return null;
    }
    static void switchCharacter(ServerPlayerEntity p) {
        Night n=of(p.getServerWorld());n.setup(p.getServerWorld());
        if(n.city.custody>0&&n.owner!=null){say(p,"Resolve custody first.");return;}
        if(n.locked()){say(p,"Switching unlocks after the final chapter.");return;}
        begin(p);
    }
    static void begin(ServerPlayerEntity p) {
        ServerWorld w=p.getServerWorld();
        if(!w.getServer().isSingleplayer()||w.getServer().getCurrentPlayerCount()!=1||
                w.getRegistryKey()!=World.OVERWORLD||!p.isAlive()) {
            say(p,"Switch in a singleplayer Overworld."); return;
        }
        Night n=of(w);
        if(n.owner!=null&&p.getUuid().equals(n.owner)){n.restore(p);return;}
        if(n.owner!=null||n.cooldown>w.getTime()||p.isSpectator()||p.hasVehicle()||p.isSleeping())return;
        if(!safe(w,p.getPos())||!p.isOnGround()||p.isOnFire()||p.currentScreenHandler!=p.playerScreenHandler) {
            say(p,"Stand on clear, solid ground to switch.");return;
        }
        if(n.jeff==null){
            var location=landing(w,p.getPos().add(Vec3d.fromPolar(0,p.getYaw()).multiply(5)),false);
            if(location==null){say(p,"Find a little more room.");return;}
            Jeff j=Fairmont.JEFF.create(w);
            if(j==null)return;
            if(n.locked()){
                location=p.getPos();j.look(n.story.phase);
                p.teleport(w,location.x,location.y,location.z,180,0);
            }
            j.refreshPositionAndAngles(location.x,location.y,location.z,p.getYaw(),0);
            if(!w.spawnEntity(j))return;
            n.jeff=j.getUuid(); n.last=j.getBlockPos(); n.markDirty();
        }
        n.wait=0;n.requested=true;
        w.getChunkManager().addTicket(net.minecraft.server.world.ChunkTicketType.POST_TELEPORT,new ChunkPos(n.last),2,p.getId());
        w.getChunk(n.last);
    }
    static void tick(ServerPlayerEntity p) {
        ServerWorld w=p.getServerWorld();
        if(w.getRegistryKey()!=World.OVERWORLD)return;
        Night n=of(w);
        n.neighborhood(w,p);n.city.tick(w,p,n);
        if(n.owner!=null&&n.owner.equals(p.getUuid())){
            if(n.arriving){
                if(++n.wait>120||!p.isSpectator()||w.getServer().getCurrentPlayerCount()!=1){
                    n.restore(p);
                    return;
                }
                if(n.wait>=3&&w.getEntity(n.jeff) instanceof Jeff ready&&net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(ready).contains(p))n.attach(p,ready);
                return;
            }
            if(!(p.getCameraEntity() instanceof Jeff j)||j.driver!=p||!j.isAlive()||
                    !p.isSpectator()||w.getServer().getCurrentPlayerCount()!=1)n.restore(p);
            else if(n.locked()&&!j.hasVehicle())n.story.tick(p,j);
            return;
        }
        if(n.locked()&&!n.requested&&p.age>=18&&p.isOnGround()&&!p.isSpectator()&&w.getTime()>=n.cooldown)begin(p);
        if(!n.requested)return;
        if(p.isSpectator()||p.hasVehicle()||p.isSleeping()||p.isOnFire()||!p.isOnGround()||w.getServer().getCurrentPlayerCount()!=1||!p.isAlive()||!safe(w,p.getPos())){n.requested=false;return;}
        if(++n.wait>80){n.requested=false;say(p,"Jeff is outside the loaded area. No duplicate was created.");return;}
        if(!(w.getEntity(n.jeff) instanceof Jeff j))return;
        if(n.wait<3)return;
        n.requested=false;
        n.home=p.getPos();n.yaw=p.getYaw();n.pitch=p.getPitch();n.owner=p.getUuid();
        n.mode=p.interactionManager.getGameMode();
        n.markDirty();
        if(!p.changeGameMode(GameMode.SPECTATOR)){n.owner=null;n.markDirty();return;}
        if(net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(j).contains(p))n.attach(p,j);
        else {
            n.arriving=true;n.wait=0;
            p.teleport(w,j.getX(),j.getY(),j.getZ(),p.getYaw(),p.getPitch());
        }
    }
    void attach(ServerPlayerEntity p,Jeff j){
        arriving=false;
        j.assume(p);
        p.setCameraEntity(j);
        if(!locked())say(p,"Jeff   ·   J to return");
    }
    static void leave(ServerPlayerEntity p){
        if(!p.getServerWorld().getServer().isSingleplayer())return;
        Night n=of(p.getServerWorld());
        n.requested=false;n.city.keys=0;
        if(p.getVehicle() instanceof Motor car)car.stop(p);
        if(p.getUuid().equals(n.owner))n.restore(p);
    }
    void restore(ServerPlayerEntity p){
        arriving=false;
        story.resume();
        var w=p.getServerWorld();
        if(p.getCameraEntity() instanceof Jeff j){if(j.getVehicle() instanceof Motor car)car.stop(j);j.release();}city.keys=0;
        if(w.getEntity(jeff) instanceof Jeff old&&old.driver==p)old.release();
        p.setCameraEntity(p);
        Vec3d pos=landing(w,home,true);
        if(pos==null) {
            say(p,"Return area blocked. Find a safe spot in spectator view.");
            pos=landing(w,p.getPos(),true);
            if(pos==null)return;
        }
        p.teleport(w,pos.x,pos.y,pos.z,yaw,pitch);
        p.setVelocity(Vec3d.ZERO);p.fallDistance=0;
        p.changeGameMode(mode);
        owner=null;cooldown=w.getTime()+8;markDirty();
        say(p,pos.equals(home)?"Back at your last position.":"Your old spot was blocked. Returned nearby.");
    }
}
