package fairmont;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.*;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;
import static org.lwjgl.glfw.GLFW.*;
import static fairmont.StoryHud.*;

/** Local campaign shell. Other installations and ordinary saves retain their menus. */
final class FrontDoor extends Screen {
    static boolean other;
    final boolean pause;
    int row;
    final Instruments.Dial motion=new Instruments.Dial();
    final long entering=Instruments.now();
    void highlight(int r){if(row!=r){row=r;Instruments.click(false);}}
    final String[] options;
    FrontDoor(boolean pause){
        super(Text.literal("The Last Window"));this.pause=pause;
        options=pause?new String[]{"Resume","Field notes","Settings","Save and leave"}:new String[]{"Enter Fairmont","Other worlds","Settings","Quit"};
    }
    static void check(MinecraftClient c){
        if(c.currentScreen instanceof TitleScreen&&!other&&c.world==null&&new java.io.File(c.runDirectory,"saves/Studio/fairmont.campaign").isFile())
            c.setScreen(new FrontDoor(false));
        if(CityClient.active()&&c.currentScreen instanceof GameMenuScreen)c.setScreen(new FrontDoor(true));
    }
    @Override public boolean shouldPause(){return pause;}
    @Override public boolean shouldCloseOnEsc(){return pause;}
    void start(){
        Instruments.click(true);
        switch(row){
            case 0->{if(pause)close();else client.createIntegratedServerLoader().start(this,"Studio");}
            case 1->{if(pause)client.setScreen(new CityClient());else{other=true;client.setScreen(new TitleScreen());}}
            case 2->client.setScreen(new Console(this));
            case 3->{
                if(pause){
                    client.world.disconnect();client.disconnect();other=false;client.setScreen(new TitleScreen());
                }else client.scheduleStop();
            }
        }
    }
    @Override public boolean keyPressed(int k,int scan,int mods){
        switch(k){
            case GLFW_KEY_ENTER,GLFW_KEY_SPACE->start();
            case GLFW_KEY_UP->highlight((row+3)%4);
            case GLFW_KEY_DOWN,GLFW_KEY_TAB->highlight((row+1)%4);
            default->{return super.keyPressed(k,scan,mods);}
        }
        return true;
    }
    int top(){return height/2-2;}
    int left(){return width/10;}
    int pick(double x,double y){return x>=left()&&x<=left()+144&&y>=top()&&y<top()+76?(int)((y-top())/19):-1;}
    @Override public void mouseMoved(double x,double y){int r=pick(x,y);if(r>=0)highlight(r);}
    @Override public boolean mouseClicked(double x,double y,int b){int r=pick(x,y);if(r<0||b!=0)return false;row=r;start();return true;}
    @Override public void render(DrawContext g,int mouseX,int mouseY,float delta){
        long frame=Instruments.reduced?100:System.currentTimeMillis()/46;
        int x=left()-Math.round(22*(1-Instruments.ease(entering,325))),y=top(),base=height*3/4;
        if(pause)g.fill(0,0,width,height,0xe507090f);
        else{
            g.fillGradient(0,0,width,height,0xff090d18,0xff645056);
            for(int i=0;i<62;i++){
                int px=(i*251+114)%width,py=(i*i*43+70)%(height/2);
                g.fill(px,py,px+1,py+1,0x6272828f);
            }
            int house=width*3/4;
            for(int i=0;i<width+60;i+=48){
                int h=40+(i*13%27);
                g.fill(i,base-h,i+45,height,0xff171823);
                for(int k=0;k<4;k++)g.fill(i+5+k*10,base-h+8,i+9+k*10,base-h+15,(i+k)%7==0?0xff8a7063:0xff252631);
            }
            g.fill(house-48,base-76,house+48,base,0xff11131a);
            for(int i=-55;i<=55;i++)g.fill(house+i,base-110+Math.abs(i)*3/5,house+i+1,base-75,0xff0c0e13);
            for(int j=0;j<2;j++)for(int i=-1;i<=1;i++){
                int px=house+i*30,py=base-68+j*37;
                int lit=i==1&&j==0?0xffedb980:0xff222633;
                g.fill(px-9,py-2,px+9,py+23,0xff08090d);
                g.fill(px-7,py,px+7,py+21,lit);
                g.fill(px,py,px+1,py+21,0xff100d12);g.fill(px-7,py+11,px+7,py+12,0xff100d12);
                if(lit==0xffedb980&&frame%253<62){g.fill(px-5,py+6,px,py+12,0xff16141c);g.fill(px-6,py+12,px+2,py+21,0xff16141c);}
            }
            g.fill(0,base,width,height,0xff090c13);
            for(int i=0;i<63;i++){
                int a=house+20+(i*31)%22-i/4,b=base+(i*43)%Math.max(1,height-base);
                g.fill(a,b,a+2+i%14,b+1,0x29d68d69);
            }
            int post=width*55/100;
            g.fill(post,base-129,post+5,base+13,0xff06080e);
            g.fill(post-15,base-119,post+20,base-116,0xff080a11);
            for(int i=post;i<width;i++){
                int d=i-post,q=base-120+d*(width-post-d)/Math.max(width,1);
                g.fill(i,q,i+1,q+1,0xff090b12);
            }
            for(int i=0;i<150;i++){
                int xx=(i*241)%width,yy=(int)((frame*(2+i%5)+i*53)%(height+12))-10;
                g.fill(xx,yy,xx+1,yy+4+i%8,0x223b5c72);
            }
            g.fillGradient(0,0,width,height,0x36060108,0x5a060409);
        }
        for(int i=0;i<height;i+=3)g.fill(0,i,width,i+1,0x19000000);
        small(g,pause?"FAIRMONT    /    PAUSED":"FAIRMONT AVENUE     /     2011",x,y-70,RED);
        float scale=Math.min(2.05f,width*.55f/width("The Last Window",true));
        print(g,"The Last Window",x-1,y-51,0xff631827,true,scale);print(g,"The Last Window",x,y-52,PAPER,true,scale);
        rule(g,x,y-15,143);
        int py=y+Math.round(motion.follow(19*row,false));
        Instruments.sprite(g,"box",x-8,y-7,161,88);
        Instruments.sprite(g,"button",x,py,145,17);
        for(int i=0;i<4;i++){
            int ty=y+i*19;
             Instruments.sprite(g,"icon"+new int[]{8,5,7,11}[i],x+11,ty+2,12,12);
            print(g,options[i],x+28,ty+3,i==row?PAPER:DIM,true,1.08f);
        }
        small(g,"R   Interact       B   Map       C   Field notes",x,height-17,DIM);
    }
}
