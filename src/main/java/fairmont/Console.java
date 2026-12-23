package fairmont;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;
import static org.lwjgl.glfw.GLFW.*;
import static fairmont.Instruments.*;
import static fairmont.StoryHud.*;

/** Campaign settings. Leave platform-specific settings to the native options screen. */
final class Console extends Screen {
    final Screen previous;
    final String[] names={"Film grade","Field of view","View distance","Motion","Engine options","Return"};
    int row;
    long opening=now();
    final Dial travel=new Dial(),knob=new Dial();
    Console(Screen previous){super(Text.literal("Receiver"));this.previous=previous;}
    public void close(){click(true);client.setScreen(previous);}
    int left(){return (width-256)/2;}
    int top(){return (height-184)/2;}
    void move(int sel){if(row!=sel){row=sel;click(false);}}
    void adjust(int dir){
        var o=client.options;
        click(false);
        switch(row){
            case 0->{Grade.close();Grade.enabled=!Grade.enabled;}
            case 1->o.getFov().setValue(Math.min(110,Math.max(30,o.getFov().getValue()+dir*5)));
            case 2->o.getViewDistance().setValue(Math.min(32,Math.max(2,o.getViewDistance().getValue()+dir)));
            case 3->reduced=!reduced;
            case 4->client.setScreen(new OptionsScreen(this,o));
            default->close();
        }
        o.write();
    }
    @Override public boolean keyPressed(int k,int scan,int mods){
        switch(k){
            case GLFW_KEY_DOWN,GLFW_KEY_TAB->move((row+1)%6);
            case GLFW_KEY_UP->move((row+5)%6);
            case GLFW_KEY_ENTER,GLFW_KEY_SPACE,GLFW_KEY_RIGHT->adjust(1);
            case GLFW_KEY_LEFT->adjust(-1);
            default->{return super.keyPressed(k,scan,mods);}
        }
        return true;
    }
    int pick(double x,double y){
        int i=(int)y-top()-39;
        return x>=left()+12&&x<left()+244&&i>=0&&i<120?i/20:-1;
    }
    @Override public void mouseMoved(double x,double y){int i=pick(x,y);if(i>=0)move(i);}
    @Override public boolean mouseClicked(double x,double y,int b){
        int i=pick(x,y);if(i<0)return false;move(i);adjust(x<left()+182&&b==0?-1:1);return true;
    }
    @Override public void render(DrawContext g,int x,int y,float delta){
        g.fillGradient(0,0,width,height,0xff100f14,0xff342229);
        var m=g.getMatrices();m.push();m.translate(left(),top()+18*(1-ease(opening,220)),0);
        sprite(g,"box",0,0,256,184);
        print(g,"Receiver",17,13,PAPER,true,1.4f);
        var o=client.options;
        int fov=o.getFov().getValue(),distance=o.getViewDistance().getValue();
        float target=switch(row){case 0->Grade.enabled?85:-85;case 1->(fov-70)*2;case 2->(distance-17)*6;case 3->reduced?-90:90;default->0;};
        sprite(g,"speedometer",210,5,31,31);turn(g,"needle",225,20,12,knob.follow(target,false));
        rule(g,17,33,182);
        String[] values={Grade.enabled?"On":"Off",String.valueOf(fov),distance+" chunks",reduced?"Reduced":"Full","Open","Back"};
        sprite(g,"button",13,39+Math.round(travel.follow(row*20,false)),229,18);
        for(int i=0;i<6;i++){
            int v=43+i*20;
            small(g,names[i],28,v,i==row?PAPER:DIM);
            center(g,(i<4?"<  ":"")+values[i]+(i<4?"  >":""),183,v,.87f,AMBER);
        }
        small(g,"Arrows to adjust      Esc to return",22,162,DIM);m.pop();
    }
}
