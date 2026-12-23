package fairmont;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.util.Identifier;
import net.minecraft.nbt.NbtCompound;
import static fairmont.Instruments.*;
import static fairmont.Liquid.*;

final class Vessels {
    static final Liquid fluid=new Liquid();
    static NativeImageBackedTexture texture;
    static Identifier id;
    static long frame,audible;
    static int red=-1,blue=-1;
    static float lastYaw,tilt;
    static void release(MinecraftClient c){
        if(id!=null)c.getTextureManager().destroyTexture(id);
        id=null;texture=null;red=blue=-1;frame=audible=0;
        blood.last=air.last=breath.last=0;
    }
    static void draw(DrawContext g,NbtCompound d){
        var mc=MinecraftClient.getInstance();
        int r=d.getInt("Blood"),b=d.getInt("Air");
        long t=now();
        if(texture==null){
            texture=new NativeImageBackedTexture(W,H,true);
            id=mc.getTextureManager().registerDynamicTexture("fairmont_reservoirs",texture);
        }
        if(t-frame>=33){
            if(t>audible&&red>=0&&(r<red||b<blue)){
                boolean low=r<red;
                mc.getSoundManager().play(PositionedSoundInstance.master(low?Fairmont.GURGLE:Fairmont.AERATE,low?.94f:1.07f,.088f));
                audible=t+1650;
            }
            red=r;blue=b;frame=t;
            float yaw=mc.getCameraEntity().getYaw();
            tilt=net.minecraft.util.math.MathHelper.clamp(.85f*tilt+net.minecraft.util.math.MathHelper.wrapDegrees(yaw-lastYaw)*.032f,-1,1);lastYaw=yaw;
            fluid.frame(reduced?0:t*.001,blood.follow(r,false),air.follow(b,false),breath.follow(d.getInt("Stamina"),false),reduced?0:tilt);
            var img=texture.getImage();
            for(int y=5*S;y<57*S;y++)for(int x=10*S;x<100*S;x++){
                int p=fluid.pixels[y*W+x];
                img.setColor(x,y,p==0?0:0xff000000|(p>>16)|(p&0xff00)|((p&255)<<16));
            }
            texture.upload();texture.setFilter(true,false);
        }
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.drawTexture(id,0,0,0F,0F,110,64,110,64);
        sprite(g,"reservoir",0,0,110,64);
        center(g,""+r,29,29,.73f,r<35?StoryHud.RED:0xffffd6b0);
        center(g,""+b,81,29,.73f,b<35?StoryHud.RED:0xffc3faff);
        if(d.getInt("Bleed")>0&&(reduced||t/420%2==0))g.fill(54,30,56,33,StoryHud.RED);
    }
}
