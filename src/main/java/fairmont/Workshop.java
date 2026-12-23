package fairmont;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.screen.*;
import static fairmont.Instruments.*;
import static fairmont.StoryHud.*;

/** The server's handlers continue to own slots, recipes, output and item transfer. */
public final class Workshop {
    static ScreenHandler previous;
    static long opened,changed;
    static int hovered=-1,oldCount;
    static final Dial heat=new Dial(),progress=new Dial();
    public static boolean full(ScreenHandler h){
        return h instanceof PlayerScreenHandler||h instanceof AbstractFurnaceScreenHandler||
            h instanceof CraftingScreenHandler||h instanceof GenericContainerScreenHandler||
            h instanceof Generic3x3ContainerScreenHandler||h instanceof HopperScreenHandler||h instanceof ShulkerBoxScreenHandler;
    }
    public static boolean enabled(ScreenHandler h){return MinecraftClient.getInstance().isInSingleplayer()&&!MinecraftClient.getInstance().player.isCreative();}
    public static boolean opening(ScreenHandler h,int slot){
        return enabled(h)&&full(h)&&!reduced&&(h!=previous||now()-opened<260)&&slot>=0;
    }
    public static void forget(){previous=null;}
    public static void render(ScreenHandler h,DrawContext g,int x,int y,int w,int height,int mx,int my,String title){
        if(!enabled(h))return;
        if(previous!=h){
            previous=h;opened=now();hovered=-1;oldCount=0;
            if(full(h))click(true);
        }
        boolean inv=h instanceof PlayerScreenHandler;
        boolean craft=h instanceof CraftingScreenHandler;
        boolean kiln=h instanceof AbstractFurnaceScreenHandler;
        var mc=MinecraftClient.getInstance();if(mc.player==null)return;
        if(full(h)){
            sprite(g,inv?"satchel":craft?"bench":kiln?"kiln":"container",x-3,y-3,w+6,height+6);
            if(inv){
                InventoryScreen.drawEntity(g,x+51,y+75,29,x+51-mx,y+36-my,mc.player);
                small(g,"Workbench",x+96,y+6,AMBER);
            }else if(craft||kiln){
                CityClient.label(g,title,x+(craft?29:60),y+5,101,AMBER);
                turn(g,"spool",x+140,y+33,8,reduced?0:(now()%3000)*.12f);
                turn(g,"spool",x+144,y+56,8,reduced?0:-(now()%3400)*.106f);
                if(kiln){
                    var furnace=(AbstractFurnaceScreenHandler)h;
                    int fuel=(int)heat.follow(furnace.getFuelProgress(),false);
                    int worked=Math.round(progress.follow(furnace.getCookProgress(),false));
                    int c=furnace.isBurning()?0xfff39948:0xff645044;
                    g.fill(x+56,y+36,x+72,y+53,0xff150f0c);
                    for(int k=0;k<fuel;k++)g.fill(x+58,y+51-k,x+70,y+52-k,c);
                    g.fill(x+80,y+40,x+80+worked,y+43,c);
                    if(furnace.isBurning())sprite(g,"flame",x+36,y+25,14,reduced?22:(int)(22+Math.sin(now()*.011)*2));
                    center(g,(worked*100/24)+"%",x+92,y+47,.72f,AMBER);
                }else center(g,">>",x+101,y+37,.87f,AMBER);
            }else CityClient.label(g,title,x+10,y+5,w-22,AMBER);
        }
        int focus=-1;
        for(var s:h.slots){
            if(!s.isEnabled()||s.x<0||s.y<0)continue;
            int u=x+s.x-1,v=y+s.y-1;
            if(full(h)||s.inventory==mc.player.getInventory())sprite(g,"slot",u,v,18,18);
            if(inv&&s.id>=5&&s.id<=8&&!s.hasStack())sprite(g,"icon12",u+4,v+4,10,10);
            if(mx>=u&&mx<u+18&&my>=v&&my<v+18){
                focus=s.id;sprite(g,"active",u,v,18,18);
            }
        }
        if(focus!=hovered){if(focus>=0&&now()-opened>300)mc.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK.value(),1.7f,.055f));hovered=focus;}
        if(oldCount!=h.getCursorStack().getCount()){oldCount=h.getCursorStack().getCount();changed=now();click(false);}
        if(full(h)&&now()-changed<180)sprite(g,"active",mx-10,my-10,20,20);
    }
    public static void flap(ScreenHandler h,DrawContext g,int x,int y,int w,int height){
        if(!enabled(h)||!full(h))return;
        int lid=(int)((height-12)*(1-ease(opened,260)));if(lid<1)return;
        var m=g.getMatrices();m.push();m.translate(0,0,400);
        sprite(g,"flap",x+4,y+4,w-8,lid);m.pop();
    }
}
