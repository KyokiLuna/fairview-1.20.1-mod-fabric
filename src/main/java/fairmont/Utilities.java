package fairmont;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.nbt.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
import net.minecraft.state.property.Properties;
import net.minecraft.sound.*;
import net.minecraft.particle.ParticleTypes;
import static net.minecraft.block.Blocks.*;

final class Utilities {
    static final String[] DISTRICTS={"West farms","Woods","Southbank","Market","Lake","Downtown"};
    static int district(BlockPos p){
        return p.getX()<-111?0:p.getX()>111?5:p.getX()<-10?p.getZ()<11?1:2:p.getZ()<11?3:4;
    }
    final long[] outage=new long[6];
    final Map<Long,String> dark=new HashMap<>();
    final Map<Long,Long> opened=new HashMap<>();
    final Set<Long> fans=new HashSet<>(),searched=new HashSet<>();
    final Map<Long,Long> sinks=new HashMap<>();
    final Map<Long,Integer> windows=new HashMap<>();
    boolean garage;
    long pump;
    boolean powered(BlockPos p){return outage[district(p)]==0;}
    static BlockPos aim(ServerWorld w,LivingEntity a){
        var from=a.getEyePos();
        return w.raycast(new RaycastContext(from,from.add(a.getRotationVec(1).multiply(4.6)),RaycastContext.ShapeType.OUTLINE,RaycastContext.FluidHandling.NONE,a)).getBlockPos();
    }
    static boolean window(BlockState s){return s.isOf(GLASS)||s.isOf(LIGHT_BLUE_STAINED_GLASS)||s.isOf(CYAN_STAINED_GLASS);}
    static String name(ServerWorld w,BlockPos pos){
        var s=w.getBlockState(pos);
        if(s.getBlock() instanceof Fixtures f)return f.name;
        if(window(s))return "window";
        if(s.isOf(OCHRE_FROGLIGHT)||s.isOf(SEA_LANTERN)||s.isOf(LANTERN))return "light";
        if(s.isOf(CAKE))return "cake";
        if(s.isOf(BOOKSHELF))return "books";
        if(s.isOf(BARREL))return "carton";
        if(s.isOf(IRON_BLOCK)&&pos.getZ()==32&&pos.getX()>=28&&pos.getX()<=38)return "garage";
        if(pos.getY()>=64&&pos.getY()<67&&pos.getZ()==11&&pos.getX()==-52)return "telephone";
        if(s.isOf(BELL))return "bell";
        return "";
    }
    static void swap(ServerWorld w,BlockPos p,String id){
        var s=w.getBlockState(p);
        w.setBlockState(p,Fixtures.oriented(id,s.contains(Properties.HORIZONTAL_FACING)?s.get(Properties.HORIZONTAL_FACING):Direction.NORTH),2);
    }
    void circuit(ServerWorld w,City c,int group,boolean enable){
        if(enable){
            outage[group]=0;
            for(var it=dark.entrySet().iterator();it.hasNext();){
                var item=it.next();var p=BlockPos.fromLong(item.getKey());if(district(p)!=group)continue;
                if(w.getBlockState(p).isOf(GRAY_CONCRETE)||name(w,p).endsWith("_off"))w.setBlockState(p,Block.getStateFromRawId(Integer.parseInt(item.getValue())));
                it.remove();
            }
        }else{
            outage[group]=c.time+2800;
            for(var l:c.grid){
                var p=BlockPos.fromLong(l);if(district(p)!=group)continue;
                var s=w.getBlockState(p);if(s.getLuminance()==0)continue;
                if(s.getBlock() instanceof Fixtures f){
                    if(f.name.equals("broadcast"))swap(w,p,"tube_tv");
                    else if(f.name.startsWith("shade_")||f.name.equals("pendant")){
                        dark.put(l,String.valueOf(Block.getRawIdFromState(s)));swap(w,p,f.name+"_off");
                    }
                }else {dark.put(l,String.valueOf(Block.getRawIdFromState(s)));w.setBlockState(p,GRAY_CONCRETE.getDefaultState(),2);}
            }
        }
        c.tell(DISTRICTS[group]+(enable?"  /  Service restored":"  /  Grid offline. Repair crew assigned."));
    }
    void tick(ServerWorld w,City c){
        if(w.getTime()%10!=0)return;
        for(int i=0;i<6;i++)if(outage[i]>0&&c.time>=outage[i])circuit(w,c,i,true);
        if(w.isThundering()&&c.time>c.nextStorm&&!Night.of(w).locked()){
            c.nextStorm=c.time+22500;c.flood=2600;
            int group=w.random.nextInt(6);circuit(w,c,group,false);
            c.police.report(c.time,Dispatch.UTILITY,-1,Dispatch.TIP,-1,-1,Routine.PHONE,DISTRICTS[group]+" storm damage");
        }
        if(c.flood>0)c.flood=Math.max(0,c.flood-(pump>c.time?70:10));
        for(long l:fans){
            var p=BlockPos.fromLong(l);
            if(w.isChunkLoaded(p)&&powered(p))swap(w,p,w.getTime()%20==0?"fan":"fan_spin");
        }
        for(var it=sinks.entrySet().iterator();it.hasNext();){
            var e=it.next();var p=BlockPos.fromLong(e.getKey());
            if(w.getTime()>e.getValue()||!powered(p)){
                if(name(w,p).equals("shower_on"))swap(w,p,"shower");
                if(name(w,p).equals("microwave_hot"))swap(w,p,"microwave");it.remove();
            }else if(!name(w,p).startsWith("microwave"))w.spawnParticles(ParticleTypes.SPLASH,p.getX()+.5,p.getY()+1,p.getZ()+.5,20,.27,.24,.27,.01);
        }
        for(var it=opened.entrySet().iterator();it.hasNext();){
            var e=it.next();var p=BlockPos.fromLong(e.getKey());if(e.getValue()>w.getTime())continue;
            if(!w.isSpaceEmpty(new Box(p)))continue;
            if(w.isAir(p))w.setBlockState(p,Block.getStateFromRawId(windows.get(e.getKey())),2);
            windows.remove(e.getKey());it.remove();
        }
        if(w.getTime()%40==0)for(int[] a:Streets.EXITS){
            var p=new BlockPos(a[0]-1,57,a[1]);
            if(w.isChunkLoaded(p)&&w.getBlockState(p).isOf(c.flood>0?AIR:WATER))w.setBlockState(p,(c.flood>0?WATER:AIR).getDefaultState(),2);
        }
    }
    void open(ServerWorld w,BlockPos p,int ticks){
        if(w.isAir(p))return;
        windows.put(p.asLong(),Block.getRawIdFromState(w.getBlockState(p)));opened.put(p.asLong(),w.getTime()+ticks);
        w.setBlockState(p,AIR.getDefaultState(),2);
    }
    static boolean device(String id){
        return id.startsWith("fridge")||id.startsWith("microwave")||id.startsWith("fan")||id.startsWith("shade")||id.startsWith("pendant")||
            Set.of("broadcast","tube_tv","terminal","clock","oven","sink","shower","toilet","telephone","copier","security","vitals","pendant").contains(id);
    }
    void use(ServerWorld w,LivingEntity a,City c){
        var p=aim(w,a);String id=name(w,p);long l=p.asLong();
        if(id.isEmpty()){c.tell("Face a fixture within reach.");return;}
        if(device(id)&&!powered(p)){c.tell("No service   /   "+DISTRICTS[district(p)]);return;}
        var b=a instanceof Jeff j?j.body:c.self;
        var sound=SoundEvents.BLOCK_LEVER_CLICK;
        String msg="";
        if(id.startsWith("seat_")||id.startsWith("chair_")){
            c.seated=!c.seated;msg=c.seated?"Resting. Move to stand.":"Standing";b.stamina=100;
        }else if(id.equals("pillow")||id.startsWith("quilt_")){
            if(Night.of(w).locked()){msg="Rested for a while.";c.advance(w,300);}
            else {c.advance(w,8000);msg="Eight hours later";}
            b.heal(25);a.heal(6);
        }else if(id.startsWith("fridge")){
            if(id.equals("fridge_open")){swap(w,p,c.original(l,"fridge_porcelain"));msg="Closed refrigerator";}
            else {c.originals.put(l,id);swap(w,p,"fridge_open");msg=searched.add(l)?"Packed a sandwich":"The shelves are almost bare.";if(msg.startsWith("Packed"))c.meals++;}
            sound=SoundEvents.BLOCK_CHEST_OPEN;
        }else if(id.startsWith("locker_")||Set.of("bureau","cabinet","ward_cabinet","carton","drawer_open").contains(id)){
            if(id.equals("drawer_open")){swap(w,p,c.original(l,"bureau"));msg="Drawer closed";}
            else {c.originals.put(l,id);swap(w,p,"drawer_open");if(searched.add(l)){c.bandages++;msg="Found a dressing";}else msg="Already searched";}
            sound=SoundEvents.BLOCK_CHEST_OPEN;
        }else if(id.startsWith("shade_")||id.startsWith("pendant")){
            boolean off=id.endsWith("_off");swap(w,p,off?id.substring(0,id.length()-4):id+"_off");
            msg=off?"Light on":"Light off";
        }else if(id.equals("light")){
            open(w,p,180);msg="Light off   /   timer set";
        }else if(id.startsWith("fan")){
            if(fans.remove(l)){swap(w,p,"fan");msg="Fan off";}else {fans.add(l);msg="Fan on";}
        }else if(id.startsWith("shelf")||id.equals("books")){c.skill++;c.advance(w,100);msg="Reading   /   Knowledge "+c.skill;}
        else switch(id){
            case "paint_floor","paint_wall"->{w.removeBlock(p,false);msg="Mark removed";}
            case "mirror"->{c.reflection=100;msg="Reflection";}
            case "broadcast","tube_tv"->{swap(w,p,id.equals("broadcast")?"tube_tv":"broadcast");msg=id.equals("broadcast")?"TV off":"Channel 04   /   Earth Illuminated";}
            case "window","vent","grate"->{
                open(w,p,200);
                if(id.equals("window"))for(int dy:new int[]{-2,-1,1,2})if(window(w.getBlockState(p.up(dy))))open(w,p.up(dy),200);
                if(id.equals("vent")){c.crawl=150;msg="Crouching through the duct";}
                else msg=id.equals("grate")?"Hatch open. Look down to descend.":"Sash raised";
                sound=SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN;
            }
            case "pipe"->{pump=c.time+3000;msg="Drain valve open   /   Flow increased";}
            case "garage","breaker"->{
                if(id.equals("garage")||p.getX()==27&&p.getZ()==32){garage=!garage;new Town(w).fill(28,64,32,38,67,32,garage?AIR:IRON_BLOCK);msg=garage?"Bay open":"Bay closed";}
                else circuit(w,c,district(p),!powered(p));
            }
            case "sink","shower","toilet","shower_on"->{
                sinks.put(l,w.getTime()+100);if(id.equals("shower"))swap(w,p,"shower_on");
                b.rest=0;sound=SoundEvents.ITEM_BUCKET_EMPTY;msg=id.equals("toilet")?"Flushed":"Running water";
            }
            case "microwave","oven"->{
                if(c.meals==0){msg="Bring food from a fridge.";break;}
                if(id.equals("microwave")){swap(w,p,"microwave_hot");sinks.put(l,w.getTime()+100);}
                c.meals--;c.hunger=100;a.heal(3);msg="Hot meal   /   Hunger restored";
            }
            case "cake","breakfast"->{c.hunger=100;msg="Finished a meal";}
            case "aid"->{
                if(searched.add(l)){c.kits++;msg="Medkit packed";}
                else msg="Empty first aid box";
            }
            case "telephone"->{c.call(w,a);sound=Fairmont.PHONE;}
            case "clock"->msg=c.clock();
            case "vitals"->msg="Blood "+b.blood+"   Oxygen "+b.oxygen+"   /   C for treatment";
            case "security"->msg="Camera online   /   "+DISTRICTS[district(p)];
            case "terminal","copier"->{c.skill++;msg="Checked the neighborhood bulletin   /   "+c.police.archive.size()+" reports";}
            case "noticeboard"->msg="Day shift   08–16    /    Clinic hours   14–16";
            case "portrait"->msg="The picture was taken before the move.";
            case "bell"->{sound=SoundEvents.BLOCK_BELL_USE;msg="School bell";}
            case "writing_table","table"->{c.advance(w,250);c.skill++;msg="Worked on the journal";}
            case "vcr"->{msg="Cassette rewound";sound=SoundEvents.BLOCK_PISTON_CONTRACT;}
            default->msg="Inspecting "+id.replace('_',' ');
        }
        if(!msg.isEmpty())c.tell(msg);
        w.playSound(null,p,sound,SoundCategory.BLOCKS,.6f,1);
    }
    NbtCompound save(){
        var t=new NbtCompound();t.putLongArray("Out",outage);t.putLongArray("Search",new ArrayList<>(searched));t.putLongArray("Fans",new ArrayList<>(fans));
        t.putBoolean("Garage",garage);t.putLong("Pump",pump);
        var a=new NbtList();
        for(var l:opened.keySet()){
            var u=new NbtCompound();u.putLong("P",l);u.putLong("Until",opened.get(l));u.putInt("Block",windows.get(l));a.add(u);
        }
        t.put("Open",a);t.putLongArray("Flow",new ArrayList<>(sinks.keySet()));
        var d=new NbtCompound();dark.forEach((l,s)->d.putString(l.toString(),s));t.put("Dark",d);return t;
    }
    void load(NbtCompound t){
        long[] values=t.getLongArray("Out");System.arraycopy(values,0,outage,0,Math.min(values.length,6));
        for(long l:t.getLongArray("Search"))searched.add(l);
        for(long l:t.getLongArray("Fans"))fans.add(l);
        for(long l:t.getLongArray("Flow"))sinks.put(l,0L);
        garage=t.getBoolean("Garage");pump=t.getLong("Pump");
        for(var item:t.getList("Open",10)){var u=(NbtCompound)item;long p=u.getLong("P");opened.put(p,u.getLong("Until"));windows.put(p,u.getInt("Block"));}
        var d=t.getCompound("Dark");for(String k:d.getKeys())dark.put(Long.parseLong(k),d.getString(k));
    }
}
