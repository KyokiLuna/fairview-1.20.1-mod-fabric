package fairmont;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.*;
import net.minecraft.entity.*;
import net.minecraft.registry.*;
import net.minecraft.util.Identifier;

public final class Fairmont implements ModInitializer {
    public static Identifier id(String path) { return new Identifier("fairmont",path); }
    private static net.minecraft.sound.SoundEvent sound(String name){
        var id=id(name);
        return Registry.register(Registries.SOUND_EVENT,id,net.minecraft.sound.SoundEvent.of(id));
    }
    static final net.minecraft.sound.SoundEvent GURGLE=sound("gurgle"),AERATE=sound("aerate");
    static final net.minecraft.sound.SoundEvent PHONE=sound("phone"), SLASH=sound("slash"), LATE=sound("late");
    public static final EntityType<Resident> PERSON = Registry.register(Registries.ENTITY_TYPE,id("resident"),
        FabricEntityTypeBuilder.create(SpawnGroup.CREATURE,Resident::new)
            .dimensions(EntityDimensions.fixed(.58f,1.8f)).trackRangeBlocks(80).build());
    public static final EntityType<Remains> REMAINS=Registry.register(Registries.ENTITY_TYPE,id("remains"),
        FabricEntityTypeBuilder.create(SpawnGroup.MISC,Remains::new).dimensions(EntityDimensions.fixed(1.35f,.45f)).trackRangeBlocks(64).trackedUpdateRate(2).build());
    public static final EntityType<Motor> MOTOR=Registry.register(Registries.ENTITY_TYPE,id("motor"),
        FabricEntityTypeBuilder.create(SpawnGroup.MISC,Motor::new).dimensions(EntityDimensions.fixed(1.86f,1.6f)).trackRangeBlocks(96).trackedUpdateRate(1).build());
    static final Identifier CITY=id("city"),ACTION=id("action");
    static final Identifier PAGE=id("page"), JOURNAL=id("journal");
    static final java.util.Map<String,net.minecraft.sound.SoundEvent> MUSIC=new java.util.HashMap<>();
    public static final Identifier SWITCH = id("switch");
    public static final Identifier INPUT = id("input");
    public static final EntityType<Jeff> JEFF = Registry.register(Registries.ENTITY_TYPE,id("jeff"),
        FabricEntityTypeBuilder.create(SpawnGroup.CREATURE,Jeff::new)
            .dimensions(EntityDimensions.fixed(.61f,1.92f)).trackRangeBlocks(96)
            .trackedUpdateRate(1).build());

    public void onInitialize() {
        Fixtures.register();
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((old,p,alive)->{
            var n=Night.of(p.getServerWorld());
            if(!alive&&n.campaign){
                n.city.self=new Body();n.city.hunger=94;n.city.keys=0;n.markDirty();
                p.teleport(p.getServerWorld(),-70.5,64,72.5,0,0);
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(ACTION,(server,player,handler,buf,sender)->{
            int command=buf.readUnsignedByte();
            server.execute(()->{
                if(server.isSingleplayer()&&player.getServerWorld()==server.getOverworld())Night.of(server.getOverworld()).city.action(player,command);
            });
        });
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player,w,hand,entity,hit)->{
            if(w instanceof net.minecraft.server.world.ServerWorld sw&&Night.of(sw).campaign)return net.minecraft.util.ActionResult.FAIL;
            return net.minecraft.util.ActionResult.PASS;
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register(Anatomy::allow);
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register(Anatomy::death);
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register(Instinct::drop);
        for(String n:"porch rewind sugar garage ward headphones city_lights grip draw".split(" "))MUSIC.put(n,sound(n));
        MUSIC.put("late",LATE);
        FabricDefaultAttributeRegistry.register(PERSON,Resident.attributes());
        FabricDefaultAttributeRegistry.register(JEFF, Jeff.attributes());
        ServerPlayNetworking.registerGlobalReceiver(JOURNAL,(server,player,handler,buf,sender)->
            server.execute(()->Afterhours.journal(player)));
        ServerPlayNetworking.registerGlobalReceiver(SWITCH,(server,player,handler,buf,sender)->
            server.execute(()->Night.switchCharacter(player)));
        ServerPlayNetworking.registerGlobalReceiver(INPUT,(server,player,handler,buf,sender)->{
            var move=new Jeff.Input(buf.readUnsignedShort(),buf.readFloat(),buf.readFloat());
            if(!Float.isFinite(move.yaw())||!Float.isFinite(move.pitch()))return;
            server.execute(()->{
                if(server.isSingleplayer()&&player.getServerWorld()==server.getOverworld())Night.of(server.getOverworld()).city.keys=move.mask();
                if (player.getCameraEntity() instanceof Jeff j && j.driver==player&&!j.hasVehicle())
                    j.receive(move);
            });
        });
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(server.isSingleplayer()) for(var p:server.getPlayerManager().getPlayerList()) Night.tick(p);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->Night.leave(handler.player));
    }
}
