package fairmont;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import java.util.*;

public class StoryProbe implements ClientModInitializer{
    int ticks,run,free;String last="";volatile String shot; volatile Vec3d clientPos;
    private void update(ServerPlayerEntity p){
        var w=p.getServerWorld();
        var n=Night.of(w);var s=n.story;
        if(!n.campaign||p.age<25)return;
        if(s.finished){
            if(++free==5||free==35)Night.switchCharacter(p);
            if(free==24||free==60)System.out.println("ROUTE FREE "+free+" "+p.getCameraEntity().getType()+" "+p.interactionManager.getGameMode());
            if(free==11||free==21){
                var pos=p.getBlockPos().up(4);
                p.closeHandledScreen();
                var state=(free==11?net.minecraft.block.Blocks.CRAFTING_TABLE:net.minecraft.block.Blocks.FURNACE).getDefaultState();
                w.setBlockState(pos,state);
                if(free==21&&w.getBlockEntity(pos) instanceof net.minecraft.inventory.Inventory inv){
                    inv.setStack(0,net.minecraft.item.Items.RAW_IRON.getDefaultStack());
                    inv.setStack(1,net.minecraft.item.Items.COAL.getDefaultStack());
                }
                p.openHandledScreen(state.createScreenHandlerFactory(w,pos));
            }
            if(free==19||free==31){shot=free==19?"craft":"furnace";System.out.println("SYSTEM menu "+p.currentScreenHandler.getClass().getSimpleName());}
            if(free==33){p.closeHandledScreen();w.removeBlock(p.getBlockPos().up(4),false);}
            if(free==21){
                var chest=net.minecraft.item.Items.DIAMOND_CHESTPLATE.getDefaultStack();
                chest.addEnchantment(net.minecraft.enchantment.Enchantments.PROTECTION,4);
                p.equipStack(net.minecraft.entity.EquipmentSlot.CHEST,chest);
            }
            if(free==24){
                var chest=p.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST);
                var src=w.getDamageSources().mobAttack(w.getEntitiesByType(Fairmont.JEFF,z->true).get(0));
                float blocked=Armor.penetrating(p,src,8);
                System.out.println("SYSTEM protection "+blocked+" vs 8.0, durability spent "+chest.getDamage());
                if(blocked>=Armor.reduce(8,8,2,0)||chest.getDamage()<=0)throw new AssertionError("enchanted armor");
            }
            if(free==20){
                System.out.println("SYSTEM accounts "+n.accounts);
                for(var a:w.getEntitiesByType(Fairmont.PERSON,e->!e.stage))
                    System.out.println("LOCAL "+Resident.NAMES[a.role()]+" "+a.getBlockPos()+" seen="+a.witness()+" warned="+a.warned()+" called="+a.reported());
            }
            if(free>=65&&p.getCameraEntity() instanceof Jeff j){
                City c=n.city;
                if(free==65){
                    var a=net.minecraft.entity.EntityType.COW.create(w);
                    a.refreshPositionAndAngles(j.getX(),j.getY(),j.getZ()-1.8,0,0);w.spawnEntity(a);
                    a.damage(w.getDamageSources().generic(),200);
                    System.out.println("SYSTEM animal remains "+w.getEntitiesByType(Fairmont.REMAINS,r->true).size());
                    var body=w.getEntitiesByType(Fairmont.REMAINS,r->true).stream().findFirst().orElseThrow();
                    var state=body.info().copy();
                    if(Samples.expired(state,w.getTime()+11999)||!Samples.expired(state,w.getTime()+12000))throw new AssertionError("expiry");
                    j.body.wound(3,44,Body.Cause.CUT);
                }
                if(free==80){shot="condition";MinecraftClient.getInstance().execute(()->MinecraftClient.getInstance().setScreen(new CityClient()));}
                if(free==87)shot="condition";
                if(free==96)MinecraftClient.getInstance().execute(()->MinecraftClient.getInstance().setScreen(null));
                if(free==103){
                    var car=w.getEntitiesByType(Fairmont.MOTOR,m->m.id()==0).stream().findFirst().orElseThrow();
                    s.move(w,j,car.getBlockPos().east(2));
                }
                if(free==126){c.action(p,1);System.out.println("SYSTEM driving "+j.hasVehicle());}
                if(free>126&&free<157)c.keys=Jeff.FORWARD;
                if(free==141){shot="road";System.out.println("SYSTEM ride "+j.getVehicle()+" speed "+(j.getVehicle() instanceof Motor m?m.drive.speed:0));}
                if(free==151)MinecraftClient.getInstance().execute(()->MinecraftClient.getInstance().options.setPerspective(Perspective.FIRST_PERSON));
                if(free==156)shot="wheel";
                if(free==161&&j.hasVehicle())c.action(p,1);
                if(free==166){
                    // A level slab above the road in the disposable probe world only.
                    int x=j.getBlockX(),z=j.getBlockZ();
                    new Town(w).fill(x-4,85,z-4,x+4,85,z+4,net.minecraft.block.Blocks.STONE);
                    j.requestTeleport(x+.5,86,z+.5);j.setVelocity(Vec3d.ZERO);
                    j.setYaw(180);j.setHeadYaw(180);j.setPitch(36);
                    Body target=new Body();target.wound(3,42,Body.Cause.BURN);
                    var subject=net.minecraft.entity.EntityType.COW.create(w);
                    subject.refreshPositionAndAngles(x+.5,86,z-1.5,0,0);
                    Remains.create(w,subject,target,-1);
                    long ends=w.getTime()+12000;
                    for(int command:new int[]{25,28,29,30,26,27}){
                        c.action(p,command);System.out.println("SYSTEM remains "+command+" "+c.notice);
                    }
                    if(c.jeff.held!=null||c.jeff.paint!=3||c.jeff.tissue!=1)throw new AssertionError("samples");
                    var placed=w.getEntitiesByType(Fairmont.REMAINS,r->r.info().getBoolean("Placed")).stream().findFirst().orElseThrow();
                    if(placed.info().getLong("Expires")!=ends)throw new AssertionError("fresh deadline");
                    var temp=placed.info().copy();temp.putLong("Expires",w.getTime()+7);placed.getDataTracker().set(Remains.STATE,temp);
                    j.setYaw(90);j.setHeadYaw(90);j.setPitch(80);System.out.println("SYSTEM paint aim "+Utilities.aim(w,j));c.action(p,31);
                    if(c.jeff.paint!=2)throw new AssertionError("surface "+c.notice);
                    System.out.println("SYSTEM painted and preserved deadline");
                    j.body.wound(4,100,Body.Cause.CRUSH);c.action(p,32);
                    if(!j.body.lost(4))throw new AssertionError("medkit restored limb");
                    j.body.oxygen=46;j.body.blood=55;j.body.stamina=20;
                    var sheep=net.minecraft.entity.EntityType.SHEEP.create(w);
                    sheep.refreshPositionAndAngles(x-3.5,86,z+.5,0,0);w.spawnEntity(sheep);
                    var mind=Instinct.of(sheep);mind.identify(sheep);
                    sheep.setHealth(2);
                    mind.bag.addStack(net.minecraft.item.Items.WHEAT.getDefaultStack());
                    var saved=new net.minecraft.nbt.NbtCompound();sheep.writeCustomDataToNbt(saved);
                    var copy=net.minecraft.entity.EntityType.SHEEP.create(w);copy.readCustomDataFromNbt(saved);
                    if(Instinct.of(copy).bag.isEmpty())throw new AssertionError("animal bag");
                    mind.use(sheep);
                    if(sheep.getHealth()<=2||!mind.bag.isEmpty())throw new AssertionError("animal feeding");
                    System.out.println("SYSTEM animal bag restored and food consumed");
                }
                if(free==179){
                    if(!w.getEntitiesByType(Fairmont.REMAINS,r->r.info().getBoolean("Placed")).isEmpty())throw new AssertionError("expiry");
                    System.out.println("SYSTEM placed body cleaned up");
                    shot="drain";
                }
                if(free==190){
                    var pos=j.getBlockPos().north(2).up();
                    j.setYaw(180);j.setHeadYaw(180);j.setPitch(0);
                    w.setBlockState(pos,Fixtures.oriented("tube_tv",net.minecraft.util.math.Direction.SOUTH));
                    c.action(p,0);
                    if(!Utilities.name(w,pos).equals("broadcast"))throw new AssertionError("television "+c.notice);
                    System.out.println("SYSTEM TV switched on");
                }
                if(free==197||free==209){
                    j.setYaw(180);j.setHeadYaw(180);j.setPitch(0);shot="tv"+free;
                }
            }
            if(free==215){System.out.println("ROUTE COMPLETE");MinecraftClient.getInstance().scheduleStop();}
            return;
        }
        if(!(p.getCameraEntity() instanceof Jeff j)){
            if(p.age%40==0)System.out.println("ROUTE waiting "+p.getPos()+" spectator "+p.isSpectator());
            return;
        }
        var sc=s.scene();String id=sc.id()+(s.searching()?"#"+s.selected:"");
        if(java.nio.file.Files.exists(java.nio.file.Path.of("pause-"+id))){if(!last.equals(id)){last=id;System.out.println("ROUTE SAVE "+id);MinecraftClient.getInstance().scheduleStop();}return;}
        if(last.isBlank()&&id.equals("drive")){
            try(var out=new java.io.BufferedOutputStream(new java.io.FileOutputStream("grid.bin"))){
                for(int y=62;y<=75;y++)for(int z=-96;z<=96;z++)for(int x=-112;x<=112;x++){
                    var pos=new BlockPos(x,y,z);var state=w.getBlockState(pos);
                    out.write(state.getCollisionShape(w,pos).isEmpty()?0:state.getBlock() instanceof net.minecraft.block.DoorBlock?2:1);
                }
            }catch(Exception e){throw new RuntimeException(e);}
        }
        if(!last.equals(id)){
            last=id;run=0;
            System.out.println("ROUTE "+s.number()+" "+id+" stage="+j.look()+" line="+s.line+" pos="+j.getBlockPos());
            var foot=Vec3d.ofBottomCenter(s.goal());
            if(!Night.safe(w,foot))System.out.println("RELOCATE "+id+" "+s.goal()+" "+w.getBlockState(s.goal())+" at "+Night.landing(w,foot,true));
        }
        ++run;
        if(run==2){s.move(w,j,s.goal());j.setYaw(180);}
        if(run>=10&&(clientPos==null||clientPos.squaredDistanceTo(j.getPos())>64)){
            if(run%40==0)System.out.println("CAMERA LAG "+id+" "+clientPos+" server "+j.getPos());
            if(run<140)return;
            if(run==140)System.out.println("CAMERA LOST "+id);
        }
        if(run>550){System.out.println("ROUTE STUCK "+id+" "+j.getPos());MinecraftClient.getInstance().scheduleStop();return;}
        if(run==12&&Set.of("drive","porch","lift","top","fridge","desk","wall","kitchen","pulse","invite","first","cake","ward","mother","coda").contains(id))shot=id;
        int key=0;
        boolean pause=Set.of("drive","porch","lift","top","fridge","desk","wall","kitchen","pulse","invite","cake","ward","mother","coda").contains(id);
        if(run<5||pause&&run>6&&run<25)key=0;
        else if(s.searching()||s.line>=0){key=run%2==0?Jeff.READ:0;}
        else if(Pockets.required(sc.id())!=null&&s.pockets.hand()!=Pockets.required(sc.id()))key=run%2==0?Jeff.POCKET:0;
        else if(sc.duel()){int period=sc.action().equals("fight6")?38:50;key=(run-5)%period>=period-5?Jeff.GUARD:(run-5)%period<period-19?Jeff.ATTACK:0;}
        else if(sc.action().startsWith("beat"))key=run%2==0?Jeff.READ|Jeff.ALT:0;
        else if(Set.of("hold","strike","listen","quiet").contains(sc.action()))key=Jeff.READ|Jeff.FOCUS|Jeff.ATTACK|Jeff.QUIET;
        else key=run%2==0?Jeff.READ:0;
        j.receive(new Jeff.Input(key,180,0));
    }
    @Override public void onInitializeClient(){
        ServerTickEvents.START_SERVER_TICK.register(server->{for(var p:server.getPlayerManager().getPlayerList())update(p);});
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            clientPos=c.getCameraEntity() instanceof Jeff avatar&&!avatar.isRemoved()?avatar.getPos():null;
            if(++ticks>10000){System.out.println("ROUTE timeout");c.scheduleStop();}
            if(c.player!=null&&c.player.age==8)c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            if(shot!=null){
                ScreenshotRecorder.saveScreenshot(c.runDirectory,shot+".png",c.getFramebuffer(),x->{});
                shot=null;
            }
        });
    }
}
