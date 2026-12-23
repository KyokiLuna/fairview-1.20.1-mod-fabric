package fairmont;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.util.math.*;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

final class StoryHud {
    record Page(int id,String words,String controls,int bond,boolean reading,int look,int lead,int found,int contents,int held){}
    static Page page;
    static boolean pocketPressed;
    static KeyBinding read,alt,assist,guide,pocket;
    static int last=-1;
    static long changed;
    static void setup(){
        read=FairmontClient.key("read",GLFW.GLFW_KEY_R);
        alt=FairmontClient.key("alt",GLFW.GLFW_KEY_Y);
        assist=FairmontClient.key("assist",GLFW.GLFW_KEY_N);
        pocket=FairmontClient.key("pocket",GLFW.GLFW_KEY_X);
        guide=FairmontClient.key("guide",GLFW.GLFW_KEY_B);
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{page=null;last=-1;});
        ClientPlayNetworking.registerGlobalReceiver(Fairmont.PAGE,(c,h,buf,sender)->{
            Page data=new Page(buf.readInt(),buf.readString(),buf.readString(),buf.readInt(),buf.readBoolean(),buf.readInt(),buf.readInt(),buf.readInt(),buf.readInt(),buf.readInt());
            c.execute(()->{
                if(last!=data.id){changed=System.currentTimeMillis();last=data.id;}
                page=data.id<0?null:data;
            });
        });
    }
    static int mask(){
        int bits=0;
        boolean r=read.isPressed(),y=alt.isPressed();
        while(read.wasPressed())r=true;
        while(alt.wasPressed())y=true;
        if(pocketPressed){bits|=Jeff.POCKET;pocketPressed=false;}
        var use=MinecraftClient.getInstance().options.useKey;
        while(use.wasPressed())if(page!=null&&!Script.scenes.get(page.id).duel())r=true;
        if(r)bits|=Jeff.READ;
        if(y)bits|=Jeff.ALT;
        if(assist.isPressed())bits|=Jeff.HELP;
        return bits;
    }
    static final int PAPER=0xfff6ebd5,RED=0xffef5249,DIM=0xffc0b7ac,INK=0xf20c0c10;
    static Text type(String s,boolean title){return Text.literal(s).styled(a->a.withFont(Fairmont.id(title?"ledger":"tape")));}
    static int width(String s,boolean title){return MinecraftClient.getInstance().textRenderer.getWidth(type(s,title));}
    static void print(DrawContext g,String s,int x,int y,int color,boolean title,float scale){
        g.getMatrices().push();g.getMatrices().translate(x,y,0);g.getMatrices().scale(scale,scale,1);
        g.drawText(MinecraftClient.getInstance().textRenderer,type(s,title),0,0,color,false);g.getMatrices().pop();
    }
    static void small(DrawContext g,String s,int x,int y,int color){print(g,s,x,y,color,false,.88f);}
    static void rule(DrawContext g,int x,int y,int len){
        g.fill(x,y,x+len,y+1,0x55d1c5b3);
        for(int i=0;i<Math.min(len,37);i+=3)g.fill(x+i,y,x+i+2,y+1,RED);
    }
    static int wrap(DrawContext g,String s,int x,int y,int length,int c){
        var f=MinecraftClient.getInstance().textRenderer;
        for(var row:f.wrapLines(type(s,false),length)){g.drawText(f,row,x,y,c,false);y+=13;}
        return y;
    }
    static void torn(DrawContext g,int x,int y,int end,int bottom){
        g.fill(x,y,end,bottom,INK);
        for(int i=0;i<end-x;i+=3){
            int len=Math.floorMod(i*i+45*i+71,7);
            g.fill(x+i,y-len/3,x+i+3,y,0xb70c0c10);
            if(len==2)g.fill(x+i,bottom,x+i+3,bottom+1,0x970c0c10);
        }
        for(int i=y+1;i<bottom;i+=3)g.fill(x,i,end,i+1,0x08a59593);
    }
    static void draw(DrawContext g,Jeff j){
        var f=MinecraftClient.getInstance().textRenderer;
        var p=page;if(p==null)return;
        var s=Script.scenes.get(p.id);
        int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight(),mid=w/2;
        var pos=s.pos();String task=s.task();
        if(p.lead>=0){
            var group=Script.leads.get(s.id());
            var clue=group.get(p.lead);
            pos=clue.pos();task=(p.found+1)+"/"+group.size()+"   "+clue.task();
        }
        if(guide.isPressed()&&MinecraftClient.getInstance().currentScreen==null){Journal.draw(g,p,j,pos);return;}
        var d=Vec3d.ofBottomCenter(pos).subtract(j.getPos());
        double delta=MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-d.x,d.z))-j.getYaw());
        String bearing=Math.abs(delta)<14?"AHEAD":Math.abs(delta)>155?"BEHIND":delta>0?"RIGHT":"LEFT";
        var near=Math.abs(d.y)<2.2&&d.length()<=3.12;
        String distance=near?"HERE":bearing+"  "+(int)Math.ceil(d.length())+"m"+(d.y>3?"  UP":d.y< -3?"  DOWN":"");
        String[] chap=s.chapter().split(" +/ +");
        int end=Math.min(w-10,Math.max(187,Math.max(width(task,false)+28,113+Math.round(1.16f*width(chap[1],true)))));
        int depth=f.wrapLines(type(task,false),end-27).size()*13;
        var stack=g.getMatrices();stack.push();
        stack.translate(-Math.pow(Math.max(0,1-(System.currentTimeMillis()-changed)/260.),3)*35,0,0);
        Instruments.sprite(g,"strip",6,7,end-1,40+depth);
        g.fill(16,18,21,23,RED);
        small(g,chap[0],25,16,RED);
        print(g,chap[1],43,14,PAPER,true,1.13f);
        small(g,distance,end-8-(int)(width(distance,false)*.88f),16,DIM);
        rule(g,16,29,end-24);
        wrap(g,task,16,35,end-27,PAPER);
        stack.pop();
        if(end+36<w-116)Instruments.compass(g,end+20,23,delta,near);
        if(p.reading){
            int r=Math.min(w-28,368),x=(w-r)/2;
            String[] line=p.words.split(">",2);
            String words=line[line.length-1];
            int rows=f.wrapLines(type(words,false),r-30).size();
            int bottom=h-(w<380?51:61),y=bottom-34-13*rows;
            Instruments.recorder(g,x,y,r,bottom);rule(g,x+12,y+22,r-24);
            print(g,line[0],x+51,y+6,line[0].equals("Jeff")?RED:PAPER,true,1.18f);
            small(g,p.controls,x+r-12-(int)(width(p.controls,false)*.88f),y+7,DIM);
            wrap(g,words,x+13,y+26,r-30,PAPER);
        }else{
            var text=p.controls.replace("Follow the bearing   ·   B for directions","B   Street map & pockets");
            int r=Math.min(w-18,width(text,false)+22),x=(w-r)/2;
            int y=h-(w<380?62:72)-13*f.wrapLines(type(text,false),r-16).size();
            Instruments.sprite(g,"key",x,y,r,h-(w<380?51:61)-y);
            wrap(g,text,x+9,y+6,r-16,PAPER);
            if(p.held>=0&&w>345){
                var item=Pockets.Prop.values()[p.held];
                int left=w-39-(int)(width(item.title,false)*.88);
                Instruments.sprite(g,"key",left,11,w-10-left,23);g.drawItem(Props.stack(item),left+3,14);
                small(g,item.title,left+21,18,PAPER);
            }
        }
    }
}
