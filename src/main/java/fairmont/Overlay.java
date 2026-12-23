package fairmont;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import static fairmont.Instruments.*;

public final class Overlay {
    static final Dial slider=new Dial();
    public static void pockets(DrawContext g){
        var c=MinecraftClient.getInstance();
        if(c.player==null||c.player.isSpectator())return;
        var m=g.getMatrices();m.push();
        int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight();
        float scale=Math.min(1f,(w-188)/182f);m.translate(w*.5f,h-3,0);m.scale(scale,scale,1);
        sprite(g,"strip",-89,-26,178,26);
        var items=c.player.getInventory();
        int pick=-85+Math.round(slider.follow(items.selectedSlot*19,false));
        g.fill(pick,-23,pick+18,-4,0xffa04333);
        for(int i=0;i<9;i++){
            var item=items.getStack(i);
            int x=-84+i*19;
            if(item.isEmpty())center(g,""+(i+1),x+8,-18,.76f,i==items.selectedSlot?AMBER:0xff968776);
            else{g.drawItem(item,x,-21);g.drawItemInSlot(c.textRenderer,item,x,-21);}
        }
        m.pop();
    }
}
