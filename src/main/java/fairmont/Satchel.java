package fairmont;
import java.util.ArrayList;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.*;
import net.minecraft.text.Text;
import static fairmont.Instruments.*;
import static fairmont.StoryHud.*;
import static org.lwjgl.glfw.GLFW.*;

final class Satchel extends Screen {
    record Entry(ItemStack item,String name,String detail,int command){}
    final ArrayList<Entry> slots=new ArrayList<>();
    int row;
    final long start=now();
    long pressed;
    final Dial cursor=new Dial();
    Satchel(){
        super(Text.literal("Satchel"));
        var p=StoryHud.page;
        if(p!=null){
            for(var prop:Pockets.Prop.values())if((p.contents()&prop.bit())!=0){
                if(p.held()==prop.ordinal())row=slots.size();
                slots.add(new Entry(Props.stack(prop),prop.title,prop.detail,42+prop.ordinal()));
            }
        }else for(var style:Style.values()){
            Item item=switch(style){case BOX->Items.LEATHER;case KICK->Items.LEATHER_BOOTS;case SHOVE->Items.SHIELD;case KNIFE->Fixtures.props.get("blade");case SWORD->Items.IRON_SWORD;case AXE->Items.IRON_AXE;};
            slots.add(new Entry(item.getDefaultStack(),style.label,"Reach "+style.reach+"    Cost "+style.cost+"   /   "+style.parry+" tick parry",70+style.ordinal()));
        }
        slots.add(new Entry(Fixtures.props.get("gauze").getDefaultStack(),"Bandage","Stops bleeding. Minor wounds can mend.",4));
        slots.add(new Entry(Fixtures.props.get("field_kit").getDefaultStack(),"Medkit","Stabilizes you until a clinic visit.",32));
        slots.add(new Entry(Items.BREAD.getDefaultStack(),"Meal","Restores stamina and hunger.",14));
    }
    @Override public boolean shouldPause(){return false;}
    float scale(){return Math.min(width/319f,height/211f);}
    void move(int r){int old=row;row=Math.floorMod(r,slots.size());if(old!=row)click(false);}
    void take(){
        if(ease(start,300)<1||now()-pressed<260)return;
        var e=slots.get(row);pressed=now();click(false);CityClient.send(e.command);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(client.options.inventoryKey.matchesKey(key,scan)){close();return true;}
        switch(key){
            case GLFW_KEY_TAB,GLFW_KEY_RIGHT->move(row+1);
            case GLFW_KEY_LEFT->move(row-1);
            case GLFW_KEY_UP->move(row-6);
            case GLFW_KEY_DOWN->move(row+6);
            case GLFW_KEY_ENTER,GLFW_KEY_SPACE->take();
            default->{return super.keyPressed(key,scan,mods);}
        }
        return true;
    }
    int at(double x,double y){
        double a=(x-width/2)/scale()+159-24,b=(y-height/2)/scale()+105-57;
        return a>=0&&b>=0&&a<162&&b<108?(int)b/27*6+(int)a/27:-1;
    }
    @Override public void mouseMoved(double x,double y){int i=at(x,y);if(i>=0&&i<slots.size())move(i);}
    @Override public boolean mouseClicked(double x,double y,int b){
        int i=at(x,y);if(i>=0&&i<slots.size()){move(i);take();return true;}
        return false;
    }
    @Override public void render(DrawContext g,int x,int y,float delta){
        var d=CityClient.data;if(d==null){close();return;}
        g.fill(0,0,width,height,0xac0c0909);
        var m=g.getMatrices();m.push();m.translate(width/2,height/2,3);m.scale(scale(),scale(),1);
        m.translate(-159,-105+50*(1-ease(start,255)),0);
        sprite(g,"bag",0,0,318,210);
        String held=StoryHud.page==null?d.getString("Style"):Props.active()==null?"Empty":Props.active().title;
        center(g,held,230,27,Math.min(.97f,104f/Math.max(1,StoryHud.width(held,false))),PAPER);
        var chosen=slots.get(row);
        for(int i=0;i<24;i++){
            int u=24+(i%6)*27,v=57+(i/6)*27;
            sprite(g,"slot",u,v,25,25);
            if(i>=slots.size())continue;
            var e=slots.get(i);
            if(i==row)sprite(g,"active",u,v,25,25);
            int count=switch(e.command){case 4->d.getInt("Bandages");case 32->d.getInt("Kits");case 14->d.getInt("Meals");default->-1;};
            g.drawItem(e.item,u+4,v+3+(i==row?Math.round((1-ease(pressed,190))*3):0));
            if(count>=0){m.push();m.translate(0,0,200);center(g,""+count,u+18,v+14,.8f,count>0?AMBER:RED);m.pop();}
        }
        int fold=(int)(111*(1-ease(start,300)));
        if(fold>0){m.push();m.translate(0,0,300);sprite(g,"flap",21,52,168,fold);m.pop();}
        m.push();m.translate(224,56+cursor.follow(row%2*2,false),2);m.scale(2.65f,2.65f,1);
        g.drawItem(chosen.item,0,0);m.pop();
        CityClient.label(g,chosen.name,203,105,90,DRIED);
        var lines=textRenderer.wrapLines(type(chosen.detail,false),91);
        int v=118;
        for(var line:lines){g.drawText(textRenderer,line,203,v,GRAPHITE,false);v+=11;}
        String note=d.getString("Notice");
        if(note.isBlank()){
            Instruments.shortcut(g,"Ent","Use item",30,177,87);
            Instruments.shortcut(g,"Tab","Select",130,177,76);
            Instruments.shortcut(g,"E","Close",226,177,65);
        }else CityClient.label(g,note,24,180,269,AMBER);
        m.pop();
    }
}
