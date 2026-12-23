package fairmont;

import java.io.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.*;
import net.minecraft.client.option.*;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import org.lwjgl.glfw.GLFW;

public final class FairmontClient implements ClientModInitializer {
    static final Identifier SKIN=Fairmont.id("textures/jeff.png");
    static NightRig rig;
    static PlayerEntityModel<Jeff> early;
    static Identifier skin(Jeff j){
        return switch(j.look()){
            case 0,1->Fairmont.id("textures/day.png");
            case 2->Fairmont.id("textures/ward.png");
            case 3->Fairmont.id("textures/dressed.png");
            default->SKIN;
        };
    }
    static void character(Jeff j,float t,MatrixStack m,VertexConsumerProvider v,int light,boolean first){
        if(j.getVehicle() instanceof Motor car&&(first||!car.narrow()))return;
        Props.hold(j,t,m,v,light,first);
        var vc=v.getBuffer(RenderLayer.getEntityCutoutNoCull(skin(j)));
        if(j.look()>=4){rig.draw(j,t,m,vc,light,first);return;}
        m.push();
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-(first?j.getYaw(t):MathHelper.lerpAngleDegrees(t,j.prevBodyYaw,j.bodyYaw))));
        if(j.getPose()==EntityPose.SWIMMING){m.translate(0,.28,.78);m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90));}
        if(j.getPose()==EntityPose.CROUCHING)m.translate(0,-.45,0);
        m.scale(-1,-1,1);
        m.translate(0,-1.50,first?.245:0);
        early.child=false;early.setVisible(true);early.head.visible=!first;early.hat.visible=!first;
        early.handSwingProgress=j.getHandSwingProgress(t);
        early.setAngles(j,j.limbAnimator.getPos(t),j.limbAnimator.getSpeed(t),j.age+t,MathHelper.wrapDegrees(j.headYaw-j.bodyYaw),j.getPitch(t));
        if(first){early.rightArm.pitch-=.62f;early.leftArm.pitch-=.57f;
            early.leftSleeve.copyTransform(early.leftArm);early.rightSleeve.copyTransform(early.rightArm);}
        if(j.look()==0){
            // Give the brothers different moving-day clothes, retaining the original hands and face.
            for(var part:new net.minecraft.client.model.ModelPart[]{early.body,early.jacket,early.leftSleeve,early.rightSleeve}){
                part.render(m,vc,light,OverlayTexture.DEFAULT_UV,.48f,.54f,.70f,1);
                part.visible=false;
            }
        }
        if(Props.active()!=null){
            early.rightArm.pitch=-1.1f;early.rightSleeve.copyTransform(early.rightArm);
            if(Props.active()==Pockets.Prop.DESK||Props.active()==Pockets.Prop.CAKE_TRAY){
                early.leftArm.pitch=-1.1f;early.leftSleeve.copyTransform(early.leftArm);
            }
        }
        early.render(m,vc,light,OverlayTexture.DEFAULT_UV,1,1,1,1);m.pop();
    }
    public static int shoulder;
    static KeyBinding change,quiet,focus,offset;
    static KeyBinding key(String id,int code){
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.fairmont."+id,code,"key.categories.fairmont"));
    }
    static final class Draw extends EntityRenderer<Jeff> {
        Draw(EntityRendererFactory.Context ctx){
            super(ctx);shadowRadius=.43f;early=new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER),false);
            try(var reader=MinecraftClient.getInstance().getResourceManager().openAsReader(Fairmont.id("rig/night.bbmodel"))){
                rig=new NightRig(reader);
            }catch(IOException ex){throw new UncheckedIOException(ex);}
        }
        @Override public Identifier getTexture(Jeff j){return SKIN;}
        @Override public void render(Jeff j,float yaw,float delta,MatrixStack m,VertexConsumerProvider buffers,int light){
            character(j,delta,m,buffers,light,false);
        }
    }
    public void onInitializeClient(){
        EntityRendererRegistry.register(Fairmont.PERSON,Figure::new);
        EntityRendererRegistry.register(Fairmont.JEFF,Draw::new);
        StoryHud.setup();
        EntityRendererRegistry.register(Fairmont.REMAINS,RemainsView::new);
        EntityRendererRegistry.register(Fairmont.MOTOR,MotorView::new);CityClient.setup();
        change=key("switch",GLFW.GLFW_KEY_J);
        quiet=key("quiet",GLFW.GLFW_KEY_G);
        focus=key("focus",GLFW.GLFW_KEY_H);
        offset=key("shoulder",GLFW.GLFW_KEY_V);
        ClientTickEvents.END_CLIENT_TICK.register(FairmontClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(ctx->{
            if(rig==null||!(ctx.camera().getFocusedEntity() instanceof Jeff j)||ctx.consumers()==null)return;
            Props.onSet(j,ctx.camera().getPos(),ctx.matrixStack(),ctx.consumers());
            if(ctx.camera().isThirdPerson())return;
            float t=ctx.tickDelta();
            var rel=j.getLerpedPos(t).subtract(ctx.camera().getPos());
            MatrixStack stack=ctx.matrixStack(); stack.push();
            stack.translate(rel.x,rel.y,rel.z);
            int light=WorldRenderer.getLightmapCoordinates(j.getWorld(),j.getBlockPos().up());
            character(j,t,stack,ctx.consumers(),light,true);
            stack.pop();
        });
        HudRenderCallback.EVENT.register((draw,delta)->{
            MinecraftClient mc=MinecraftClient.getInstance();
            if(!mc.options.hudHidden&&mc.currentScreen==null){
                CityClient.draw(draw);
                if(StoryHud.page==null&&StoryHud.guide.isPressed()&&CityClient.active()&&mc.getCameraEntity()!=null){
                    Journal.draw(draw,null,mc.getCameraEntity(),null);return;
                }
            }
            if(mc.currentScreen!=null)return;
            if(mc.options.hudHidden||!(mc.getCameraEntity() instanceof Jeff j))return;
            StoryHud.draw(draw,j);
            int x=draw.getScaledWindowWidth()/2,y=draw.getScaledWindowHeight();
            String line=j.down()>0?"Recovering   "+(j.down()+19)/20+"s":
                (quiet.isPressed()?"Silent   ":"")+(j.guarding()?"Guard   ":"")+(focus.isPressed()?"Listen   ":"");
            if(!CityClient.active())draw.fill(x-47,y-16,x-47+Math.round(94*j.getHealth()/j.getMaxHealth()),y-14,0xffda6257);
            if(!line.isBlank()&&!StoryHud.guide.isPressed())draw.drawCenteredTextWithShadow(mc.textRenderer,line.trim(),x,y-30,0xfff0eae2);
            if(focus.isPressed()&&j.down()==0){
                int n=0;
                for(var person:j.getWorld().getEntitiesByClass(LivingEntity.class,j.getBoundingBox().expand(24),e->
                        e!=j&&e.isAlive()&&!e.isSpectator()&&!e.isSilent()&&e.getVelocity().lengthSquared()>.002)) {
                    Vec3d d=person.getPos().subtract(j.getPos());
                    double theta=Math.atan2(d.z,d.x)-Math.toRadians(j.getYaw()+90);
                    int dx=(int)(Math.sin(theta)*36),dy=(int)(-Math.cos(theta)*36);
                    int color=d.y>2?0xffbae4f0:d.y< -2?0xffdc975c:0xffffe1b0;
                    draw.fill(x+dx-1,y/2+dy-1,x+dx+2,y/2+dy+2,color);
                    if(++n>=12)break;
                }
            }
        });
    }
    static void tick(MinecraftClient mc){
        FrontDoor.check(mc);
        if(mc.player==null||!mc.isInSingleplayer())return;
        if(!StoryHud.guide.isPressed())Journal.opened=0;
        while(change.wasPressed())if(mc.currentScreen==null&&ClientPlayNetworking.canSend(Fairmont.SWITCH))
            ClientPlayNetworking.send(Fairmont.SWITCH,PacketByteBufs.empty());
        while(offset.wasPressed())if(mc.getCameraEntity() instanceof Jeff)shoulder=shoulder==0?1:shoulder==1?-1:0;
        if((!(mc.getCameraEntity() instanceof Jeff)&&!CityClient.active())||!ClientPlayNetworking.canSend(Fairmont.INPUT))return;
        GameOptions o=mc.options;
        int keys=CityClient.keys(mc);
        if(mc.currentScreen==null){
            keys|=StoryHud.mask();
            if(o.forwardKey.isPressed())keys|=Jeff.FORWARD;
            if(o.backKey.isPressed())keys|=Jeff.BACK;
            if(o.leftKey.isPressed())keys|=Jeff.LEFT;
            if(o.rightKey.isPressed())keys|=Jeff.RIGHT;
            if(o.sprintKey.isPressed())keys|=Jeff.RUN;
            if(o.jumpKey.isPressed())keys|=Jeff.JUMP;
            if(o.attackKey.isPressed())keys|=Jeff.ATTACK;
            if(o.useKey.isPressed())keys|=Jeff.GUARD;
            if(quiet.isPressed())keys|=Jeff.QUIET;
            if(focus.isPressed())keys|=Jeff.FOCUS;
        }
        var buf=PacketByteBufs.create();
        buf.writeShort(keys).writeFloat(mc.player.getYaw()).writeFloat(mc.player.getPitch());
        ClientPlayNetworking.send(Fairmont.INPUT,buf);
    }
}
