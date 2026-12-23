package fairmont;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.util.math.Vec3d;

public final class NightProbe implements ClientModInitializer {
    int age,wait; Vec3d start,spawn;
    void swap(){ClientPlayNetworking.send(Fairmont.SWITCH,PacketByteBufs.empty());}
    void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,name+".png",c.getFramebuffer(),msg->{});}
    public void onInitializeClient(){
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(++wait%100==0)System.out.println("NIGHT screen "+c.currentScreen+" "+age);
            if(wait>1350){System.out.println("NIGHT TIMEOUT");c.scheduleStop();}
            if(c.player==null||c.world==null||c.currentScreen!=null)return;
            if(age==5)System.out.println("NIGHT restart="+c.interactionManager.getCurrentGameMode()+" at "+c.player.getPos());
            if(age%40==0){
                var server=c.getServer();
                server.execute(()->{
                    var w=server.getOverworld();
                    for(var person:w.getEntitiesByType(Fairmont.PERSON,r->true))
                        System.out.println("TOWN "+person.role()+" "+person.getBlockPos()+" saw="+person.witness()+" heard="+person.warned()+" called="+person.reported());
                });
            }
            if(++age%10==0)System.out.println("NIGHT TICK "+age+" "+c.getCameraEntity().getType()+" "+c.getCameraEntity().getPos()+" spec="+c.player.isSpectator());
            switch(age){
                case 35->{start=c.player.getPos();swap();}
                case 53->{
                    var server=c.getServer();
                    server.execute(()->{
                        var w=server.getOverworld();
                        var p=server.getPlayerManager().getPlayerList().get(0);
                        var n=Night.of(w);
                        Vec3d blocked=Vec3d.ofBottomCenter(net.minecraft.util.math.BlockPos.ofFloored(n.home).down());
                        var safe=Night.landing(w,blocked,true);
                        System.out.println("NIGHT obstructed="+(safe!=null&&!safe.equals(blocked)&&Night.safe(w,safe)));
                        System.out.println("NIGHT actorCount="+w.getEntitiesByType(Fairmont.JEFF,r->true).size());
                    });
                }
                case 58->{spawn=c.getCameraEntity().getPos();c.player.setPitch(56);}
                case 77->shot(c,"body");
                case 78->c.player.setPitch(0);
                case 84->shot(c,"level");
                case 86->c.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
                case 102->shot(c,"portrait");
                case 108->{c.options.setPerspective(Perspective.THIRD_PERSON_BACK); FairmontClient.shoulder=1;c.options.forwardKey.setPressed(true);}
                case 121->shot(c,"shoulder");
                case 128->{c.options.forwardKey.setPressed(false); c.options.attackKey.setPressed(true);}
                case 137->c.options.attackKey.setPressed(false);
                case 145->{System.out.println("NIGHT moved="+spawn.distanceTo(c.getCameraEntity().getPos())); c.options.setPerspective(Perspective.FIRST_PERSON);swap();}
                case 171->{System.out.println("NIGHT returned="+start.distanceTo(c.player.getPos())+" mode="+c.interactionManager.getCurrentGameMode());shot(c,"return");}
                case 183->swap();
                case 198->{
                    var server=c.getServer();
                    server.execute(()->{
                        var w=server.getOverworld();
                        var erin=w.getEntitiesByType(Fairmont.PERSON,e->e.role()==0).get(0);
                        var j=(Jeff)w.getEntity(Night.of(w).jeff);
                        j.requestTeleport(erin.getX(),erin.getY(),erin.getZ()-2);
                    });
                }
                case 209->{
                    var server=c.getServer();
                    server.execute(()->{
                        var p=server.getPlayerManager().getPlayerList().get(0);
                        if(!(p.getCameraEntity() instanceof Jeff j))throw new AssertionError("Return to Jeff failed");
                        System.out.println("NIGHT uuid="+j.getUuid());
                        j.damage(j.getDamageSources().generic(),100);
                        System.out.println("NIGHT down="+j.down()+" alive="+j.isAlive());
                    });
                }
                case 219->{System.out.println("NIGHT reenter="+(c.getCameraEntity() instanceof Jeff));swap();}
                case 244->swap();
                case 260->{if(c.getCameraEntity() instanceof Jeff j)System.out.println("NIGHT remaining="+j.down());}
                case 390->{if(c.getCameraEntity() instanceof Jeff j)System.out.println("NIGHT recovered="+j.down()+" health="+j.getHealth());}
                case 430->{System.out.println("NIGHT complete");c.scheduleStop();}
            }
        });
    }
}
