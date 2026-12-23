package fairmont;

import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import static fairmont.StoryHud.*;
import static fairmont.Instruments.*;
import static org.lwjgl.glfw.GLFW.*;

public final class CityClient extends Screen {
    static NbtCompound data;
    static KeyBinding file,use,ride,up,down,heavy,dodge,aid,style;
    static Perspective restore;
    static final String[] pages={"Condition","Care","Property","Motor pool","Dispatch","Residents","Remains","Settings","Equipment"};
    static final int[][] codes={{34},{4,32,33,35,13,14},{12,15,16,21,22},{1,5,6,7,8,20,19},{9,10,11,18,23},{},{25,26,27,28,29,30,31},{17,-1},{36,37,38,39}};
    static final String[][] actions={
        {"Cycle fighting style"},{"Apply bandage","Use medkit","Visit clinic   /   -79, 74","Buy medkit   $38","Food and bandage   $18","Eat meal"},
        {"Work two hours   /   Diner or market","Lease nearby home   $45 daily","Buy nearby home   $650","Settle bills","Sleep six hours at home"},
        {"Enter or park","Rent one day","Buy vehicle","Repair and refuel","Buy insurance   $35","Tow to garage   $28","Cruiser signal priority"},
        {"Change role as yourself","Call dispatch","Attend scene","Previous report","Book subdued Jeff"},
        {},{"Inspect","Carry","Place","Adjust pose","Collect blood","Collect tissue","Paint surface"},
        {"Change day length","Toggle film grade"},{"Helmet","Chest","Legs","Boots"}};
    static int page;
    int row;
    long opened=now(),turn=opened,press;
    final Dial slide=new Dial();
    CityClient(){super(Text.literal("Fairmont"));}
    public boolean shouldPause(){return false;}
    public static boolean active(){return data!=null;}
    static void setup(){
        style=FairmontClient.key("style",GLFW_KEY_M);
        file=FairmontClient.key("file",GLFW_KEY_C);use=FairmontClient.key("use",GLFW_KEY_O);
        ride=FairmontClient.key("ride",GLFW_KEY_Z);up=FairmontClient.key("up",GLFW_KEY_PERIOD);
        down=FairmontClient.key("down",GLFW_KEY_COMMA);heavy=FairmontClient.key("heavy",GLFW_KEY_K);
        dodge=FairmontClient.key("dodge",GLFW_KEY_LEFT_ALT);aid=FairmontClient.key("aid",GLFW_KEY_I);
        ClientPlayNetworking.registerGlobalReceiver(Fairmont.CITY,(c,h,b,s)->{
            var d=b.readNbt();c.execute(()->{
                data=d;
                if(d!=null&&d.getBoolean("Mirror")){
                    if(restore==null)restore=c.options.getPerspective();
                    c.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
                }else reset(c);
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{data=null;reset(c);Grade.close();Vessels.release(c);});
    }
    static void reset(MinecraftClient c){if(restore!=null)c.options.setPerspective(restore);restore=null;}
    static void send(int i){
        if(!ClientPlayNetworking.canSend(Fairmont.ACTION))return;
        var b=PacketByteBufs.create();b.writeByte(i);ClientPlayNetworking.send(Fairmont.ACTION,b);
    }
    public static boolean shortcut(long window,int key,int scan,int action,int mods){
        if(!active()||action!=GLFW_PRESS||mods!=0)return false;
        var c=MinecraftClient.getInstance();
        if(c.getWindow().getHandle()!=window)return false;
        if(c.getCameraEntity() instanceof Jeff&&c.options.inventoryKey.matchesKey(key,scan)&&c.currentScreen==null){
            click(true);c.setScreen(new Satchel());return true;
        }
        if(file.matchesKey(key,scan)){
            if(c.currentScreen instanceof CityClient menu){menu.close();return true;}
            if(c.currentScreen==null){click(true);c.setScreen(new CityClient());return true;}
        }
        if(c.currentScreen==null&&StoryHud.page!=null&&StoryHud.pocket.matchesKey(key,scan)){StoryHud.pocketPressed=true;return true;}
        return false;
    }
    static int keys(MinecraftClient c){
        if(c.currentScreen!=null)return 0;
        if(active()){
            while(style.wasPressed())send(34);
            while(use.wasPressed())send(0);
            while(ride.wasPressed())send(1);
            while(up.wasPressed())send(2);
            while(down.wasPressed())send(3);
            while(aid.wasPressed())send(4);
        }
        return (heavy.isPressed()?Jeff.HEAVY:0)|(dodge.isPressed()?Jeff.DODGE:0);
    }
    static void label(DrawContext g,String str,int x,int y,int max,int color){
        print(g,str,x,y,color,false,Math.min(.88f,max/(float)Math.max(1,width(str,false))));
    }
    static void draw(DrawContext g){
        var d=data;if(d==null||guide.isPressed()||MinecraftClient.getInstance().currentScreen!=null)return;
        int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight();
        int y=pageHeight(w);
        Instruments.clock(g,d,w,y);
        String note=d.getString("Notice");
        if(note.isEmpty()&&(StoryHud.page==null||!StoryHud.page.reading())){
            if(d.getBoolean("Drive"))note="";
            else if(d.contains("Object"))note="O   /   "+d.getString("Object");
            else if(d.contains("Model"))note="Z   /   "+d.getString("Model");
        }
        if(!note.isBlank()){
            int r=Math.min(w-22,Math.round(width(note,false)*.88f)+14);
            sprite(g,"key",(w-r)/2,h/2+18,r,17);
            label(g,note,(w-r)/2+7,h/2+22,r-14,PAPER);
        }
        Instruments.vitals(g,d,h,w);
    }
    static int pageHeight(int w){return StoryHud.page==null?11:w<398?70:StoryHud.page.held()>=0?38:11;}
    float size(){return Math.min(width/362f,height/228f);}
    void select(int p){turn=now();click(true);page=Math.floorMod(p,pages.length);row=0;}
    void activate(){press=now();click(false);if(row>=codes[page].length)return;if(codes[page][row]<0){Grade.enabled=!Grade.enabled;Grade.close();}else send(codes[page][row]);}
    @Override public boolean keyPressed(int key,int scan,int mods){
        switch(key){
            case GLFW_KEY_C,GLFW_KEY_ESCAPE->close();
            case GLFW_KEY_TAB,GLFW_KEY_RIGHT->select(page+1);
            case GLFW_KEY_LEFT->select(page-1);
            case GLFW_KEY_DOWN,GLFW_KEY_UP->{click(false);row=Math.floorMod(row+(key==GLFW_KEY_DOWN?1:-1),Math.max(1,codes[page].length));}
            case GLFW_KEY_ENTER,GLFW_KEY_SPACE->activate();
            default->{return super.keyPressed(key,scan,mods);}
        }
        return true;
    }
    @Override public void mouseMoved(double mx,double my){
        int x=(int)((mx-width/2)/size()+181),y=(int)((my-height/2)/size()+114);
        if(x>=(page==0?193:128)&&x<340&&y>=87&&y<87+14*codes[page].length){
            int item=(y-87)/14;if(item!=row){row=item;click(false);}
        }
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        int x=(int)((mx-width/2)/size()+181),y=(int)((my-height/2)/size()+114);
        if(x>=12&&x<112&&y>=45&&y<45+pages.length*16)select((y-45)/16);
        else if(x>=(page==0?193:128)&&x<340&&y>=87&&y<87+codes[page].length*14){row=(y-87)/14;activate();}
        return true;
    }
    private static void residents(DrawContext g,NbtCompound d){
        sprite(g,"key",128,42,212,17);
        label(g,"Resident",136,48,59,PAPER);
        label(g,"Last seen",200,48,58,PAPER);
        center(g,"Trust",278,48,.79f,MINT);
        center(g,"Fear",317,48,.79f,AMBER);
        var trust=d.getIntArray("Trust");
        var fear=d.getIntArray("Fear");
        for(int i=0;i<Math.min(Routine.COUNT,Math.min(trust.length,fear.length));i++){
            int y=61+15*i;
            var where=net.minecraft.util.math.BlockPos.fromLong(d.getLong("Where"+i));
            g.fill(130,y,338,y+14,(i&1)==0?0xffdfcfae:0xffeee1c2);
            g.fill(130,y,132,y+14,fear[i]>30?DRIED:0xff826448);
            label(g,Resident.NAMES[i],136,y+4,59,GRAPHITE);
            if((d.getInt("Deceased")&(1<<i))!=0){
                label(g,"Deceased",200,y+4,55,DRIED);
                continue;
            }
            label(g,where.getX()+", "+where.getZ(),200,y+4,55,GRAPHITE);
            center(g,Integer.toString(trust[i]),278,y+3,.8f,trust[i]<0?DRIED:GRAPHITE);
            center(g,Integer.toString(fear[i]),317,y+3,.8f,fear[i]>30?DRIED:GRAPHITE);
            g.fill(262,y+11,294,y+13,0xffa99674);
            g.fill(301,y+11,333,y+13,0xffa99674);
            int bond=Math.max(-16,Math.min(16,trust[i]*16/100));
            g.fill(278+Math.min(0,bond),y+11,279+Math.max(0,bond),y+13,bond<0?DRIED:0xff24584e);
            if(fear[i]>0)g.fill(301,y+11,301+Math.min(32,1+fear[i]*32/100),y+13,DRIED);
        }
    }
    @Override public void render(DrawContext g,int mx,int my,float t){
        var d=data;if(d==null){close();return;}
        g.fill(0,0,width,height,0x9912080b);
        var m=g.getMatrices();m.push();m.translate(width/2,height/2,0);m.scale(size(),size(),1);m.translate(-181,-114,0);
        float open=ease(opened,230);
        m.translate(0,30*(1-open),3);
        sprite(g,"book",0,0,362,228);
        print(g,"Fairmont",24,22,PAPER,true,1.25f);
        center(g,"$"+d.getInt("Cash"),55,196,.91f,AMBER);
        int activeY=45+Math.round(slide.follow(page*16,false));
        sprite(g,"tab",11,activeY,89,17);
        for(int i=0;i<pages.length;i++){
            int y=45+i*16,dx=i==page?3:0;
            sprite(g,"icon"+(i==8?12:i),15+dx,y+2,12,12);
            print(g,pages[i],31+dx,y+5,i==page?PAPER:0xffd3bda4,true,.94f);
        }
        float flip=1-ease(turn,210);
        m.push();m.translate(124+flip*8,0,1);m.scale(1-.05f*flip,1,1);m.translate(-124,0,0);
        print(g,pages[page],131,21,PAPER,true,1.25f);
        label(g,d.getString("Time"),220,22,112,AMBER);
        String a="",b="",c="";
        switch(page){
            case 0->chart(g,d);
            case 1->{
                a="Needed   "+d.getString("Care")+"    /    Hunger "+(100-d.getInt("Hunger"));
                b="Meals "+d.getInt("Meals")+"    Bandages "+d.getInt("Bandages")+"    Kits "+d.getInt("Kits");
                c="Severe wounds need the clinic";
            }
            case 2->{a="Bills $"+d.getInt("Bill")+"   Work skill "+d.getInt("Skill");b="Home "+(d.getInt("Home")+1)+"   Lease "+(d.getInt("Lease")+1);c="Shifts   08:00 - 16:00";}
            case 3->{a=d.contains("Model")?d.getString("Model"):"Stand beside a vehicle";b="Damage "+d.getInt("Wear")+"%   Fuel "+d.getInt("Fuel")+"%";c="Insurance   "+(d.getBoolean("Insurance")?"Active":"None");}
            case 4->{a=new String[]{"Civilian","Investigator","Officer"}[d.getInt("Career")]+"   "+d.getString("Case");b=d.contains("Case")?d.getString("Who"):"No reports on file";c=d.getString("Clues");}
            case 5->residents(g,d);
            case 6->{a=d.getString("Carry");b=d.getString("Sample");c=d.getString("Inspect");}
            case 8->{
                a="Armor  "+d.getInt("Armor")+"   /   Toughness  "+d.getInt("Toughness");
                b=d.getInt("Enchanted")+" enchanted    *";
                c="Select as Jeff to swap with your character";
                sprite(g,"icon12",129,153,25,25);
                label(g,"Condition",163,152,92,DRIED);
                label(g,"Worn items lose protection when broken",163,166,167,GRAPHITE);
            }
            case 7->{a="One day   "+d.getInt("Scale")*20+" min     Film "+(Grade.enabled?"on":"off");b=d.getBoolean("Locked")?"Origin   /   J unlocks in free roam":"Free roam   /   J to switch";c="K heavy   Alt dodge   Use guard";}
        }
        if(page!=0&&page!=5){
            sprite(g,"summary",128,42,212,38);
            label(g,a,142,49,186,DRIED);
            label(g,b,142,58,186,GRAPHITE);
            label(g,c,142,67,186,GRAPHITE);
        }
        for(int i=0;i<actions[page].length;i++){
            int y=87+i*14,x=page==0?193:129;
            boolean selected=row==i;
            if(selected){y+=Math.round((1-ease(press,150))*2);sprite(g,"button",x,y,340-x,14);}
            else g.fill(x+4,y+5,x+6,y+7,DRIED);
            String entry=page==0?"Style    "+d.getString("Style"):actions[page][i];
            if(page==8){
                entry+="   "+(d.contains("Armor"+i)?d.getString("Armor"+i):"Empty");
                int life=d.getInt("Life"+i);
                g.fill(291,y+4,326,y+8,0xff3a2924);
                if(life>0)g.fill(291,y+4,291+Math.max(1,35*life/100),y+8,life>30?0xff9fbe96:AMBER);
            }
            label(g,entry,x+12,y+4,(page==8?275:315)-x,selected?PAPER:GRAPHITE);
        }
        m.pop();
        if(flip>.04)g.fill(125,40,125+(int)(flip*34),188,0x23563b26);
        g.fill(129,189,336,190,0xff826448);
        String note=d.getString("Notice");
        if(note.isEmpty()){
            sprite(g,"key",128,191,211,17);
            Instruments.shortcut(g,"Tab","Section",135,194,71);
            Instruments.shortcut(g,"Ent","Use",211,194,56);
            Instruments.shortcut(g,"C","Close",271,194,59);
        }else label(g,note,130,196,201,DRIED);
        m.pop();
    }
}
