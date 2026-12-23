package fairmont;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import static fairmont.StoryHud.*;

final class Instruments {
    static boolean reduced;
    private static final java.util.Map<String,Identifier> sheets=new java.util.HashMap<>();
    static final int GRAPHITE=0xff312820,DRIED=0xff8d2920,AMBER=0xfff7ce86,MINT=0xffa6e2cf;
    static void sprite(DrawContext g,String name,int x,int y,int w,int h){
        var tex=sheets.computeIfAbsent(name,s->Fairmont.id("textures/field/"+s+".png"));
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        g.drawTexture(tex,x,y,0f,0f,w,h,w,h);
        RenderSystem.disableBlend();
    }
    static void turn(DrawContext g,String name,int cx,int cy,int r,float angle){
        var m=g.getMatrices();m.push();m.translate(cx,cy,1);m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        sprite(g,name,-r,-r,2*r,2*r);m.pop();
    }
    static void center(DrawContext g,String word,int x,int y,float scale,int c){
        print(g,word,Math.round(x-width(word,false)*scale/2),y,c,false,scale);
    }
    static long now(){return System.nanoTime()/1000000L;}
    static float ease(long start,float period){
        if(reduced)return 1;
        float age=MathHelper.clamp((now()-start)/period,0,1);
        return 1-(1-age)*(1-age)*(1-age);
    }
    static void click(boolean page){
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(
            page?SoundEvents.ITEM_BOOK_PAGE_TURN:SoundEvents.BLOCK_LEVER_CLICK,page?1.17f:1.55f,.3f));
    }
    static final class Dial{
        float position,velocity;
        long last;
        float follow(float target,boolean angular){
            long t=now();
            if(reduced||last==0||t-last>520){velocity=0;position=target;}
            else{
                for(long dt=t-last;dt>0;dt-=8){
                    float step=Math.min(8,dt)*.001f;
                    float error=angular?MathHelper.wrapDegrees(target-position):target-position;
                    velocity+=(error*300-velocity*25)*step;
                    position+=velocity*step;
                }
            }
            last=t;return position;
        }
    }
    static final Dial blood=new Dial(),air=new Dial(),speed=new Dial(),bearing=new Dial(),breath=new Dial();
    static void gauge(DrawContext g,Dial movement,String name,int x,int y,int value,int max){
        sprite(g,name,x-20,y-20,40,40);
        float needle=movement.follow(MathHelper.clamp(value*248f/max-124,-124,124),false);
        turn(g,"needle",x,y,16,needle);
        center(g,Integer.toString(value),x,y+6,.69f,max==100&&value<40?RED:PAPER);
    }
    static void vitals(DrawContext g,NbtCompound d,int h,int w){
        var m=g.getMatrices();m.push();
        float size=w<380?.68f:.84f;
        m.translate(6,h-4-64*size,2);m.scale(size,size,1);
        Vessels.draw(g,d);
        m.pop();
        if(d.getBoolean("Drive")){
            int x=w-94,y=h-53;
            sprite(g,"speed",x,y,88,49);
            gauge(g,speed,"speedometer",x+25,y+23,d.getInt("Speed"),90);
            center(g,"km/h",x+64,y+8,.68f,DIM);
            int gear=d.getInt("Gear");
            center(g,gear<0?"R":gear==0?"N":""+gear,x+64,y+15,1.27f,AMBER);
            center(g,d.getInt("Fuel")+"%",x+64,y+29,.7f,MINT);
            g.fill(x+49,y+40,x+79,y+42,0xff352626);
            g.fill(x+49,y+40,x+49+d.getInt("Wear")*30/100,y+42,RED);
        }else if(!d.getBoolean("Locked")){
            String care=d.getString("Care");
            sprite(g,"key",w-110,h-24,103,17);
            sprite(g,"icon"+(care.equals("Rest")?10:1),w-103,h-21,10,10);
            CityClient.label(g,d.getString("Style")+" / "+care,w-90,h-20,76,care.equals("Rest")?PAPER:0xffff9382);
        }
    }
    static void clock(DrawContext g,NbtCompound d,int w,int y){
        int x=w-118;
        sprite(g,"watch",x,y,112,32);
        sprite(g,"icon8",x+9,y+16,9,9);
        String time=d.getString("Time").replace("   ","  ");
        if(now()%1000>740)time=time.replace(':',' ');
        CityClient.label(g,time,x+11,y+6,90,MINT);
        CityClient.label(g,d.getString("District")+(d.getBoolean("Power")?"  / C":"  / OUT"),x+21,y+16,80,AMBER);
    }
    static void compass(DrawContext g,int x,int y,double delta,boolean near){
        sprite(g,"compass",x-14,y-14,28,28);
        turn(g,"arrow",x,y,11,bearing.follow(near?0:(float)delta,true));
        if(near)g.fill(x-1,y-1,x+2,y+2,AMBER);
    }
    static void recorder(DrawContext g,int x,int y,int r,int bottom){
        sprite(g,"box",x,y,r,bottom-y);
        turn(g,"spool",x+16,y+13,7,reduced?0:now()%1200*.3f);
        turn(g,"spool",x+33,y+13,7,reduced?0:now()%1200*.3f);
        g.fill(x+16,y+19,x+33,y+20,0xffb2926b);
        if(now()%1280<780)g.fill(x+43,y+10,x+46,y+13,RED);
    }
    static void shortcut(DrawContext g,String key,String action,int x,int y,int width){
        sprite(g,"boundkey",x,y,14,12);
        center(g,key,x+7,y+3,key.length()>1?.56f:.8f,GRAPHITE);
        CityClient.label(g,action,x+17,y+3,width-17,PAPER);
    }
    static void chart(DrawContext g,NbtCompound d){
        int[] damage=d.getIntArray("Damage"),marks=d.getIntArray("Marks");
        sprite(g,"faceplate",128,42,212,37);
        sprite(g,"caretag",193,173,146,14);
        int[] organ=d.getIntArray("OrganDamage");
        for(int i=0;i<3;i++){
            int x=133+i*68;
            int value=d.getInt(i==0?"Blood":i==1?"Air":"Bleed");
            int tint=i==2?(value>0?RED:AMBER):value<40?RED:PAPER;
            center(g,Integer.toString(value),x+54,52,.96f,tint);
            int health=100-MathHelper.clamp(organ.length>i?organ[i]:0,0,100);
            for(int cell=0;cell<8;cell++){
                int u=x+29+cell*4;
                g.fill(u,68,u+3,71,cell*100<8*health?(health==100?MINT:health<41?RED:AMBER):0xff462f2a);
            }
        }
        CityClient.label(g,d.getString("Care"),254,178,78,DRIED);
        sprite(g,"body",131,80,56,106);
        for(int i=0;i<damage.length;i++){
            int y=104+11*i;
            if(damage[i]>0)sprite(g,"zone"+i,131,80,56,106);
            int color=damage[i]>0?DRIED:GRAPHITE;
            String mark=i<marks.length?new String[]{"","bruise","cut","burn","lost"}[marks[i]]:"";
            CityClient.label(g,Body.ZONES[i],194,y,38,color);
            int span=damage[i]>0?38:101;
            g.fill(231,y+2,231+span,y+6,0xffa89778);
            if(damage[i]>0){
                g.fill(231,y+2,231+Math.max(1,damage[i]*38/100),y+6,DRIED);
                CityClient.label(g,damage[i]+" "+mark,274,y,61,color);
            }else g.fill(231,y+2,231+span,y+5,0xff507366);
        }
    }
}
