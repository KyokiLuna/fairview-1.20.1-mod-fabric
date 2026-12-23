package fairmont;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.*;
import net.minecraft.entity.Entity;
import static fairmont.Instruments.*;
import static fairmont.StoryHud.*;

final class Journal {
    static long opened;
    static void label(DrawContext g,String word,int x,int y,int max,int ink){
        print(g,word,x,y,ink,true,Math.min(.95f,max/(float)Math.max(1,width(word,true))));
    }
    static int mapX(BlockPos a){return MathHelper.clamp(107+Math.round(.78f*a.getX()),27,187);}
    static int mapY(BlockPos a){return MathHelper.clamp(108+Math.round(.73f*a.getZ()),46,171);}
    static boolean close(BlockPos a,BlockPos b){
        return Math.hypot(mapX(a)-mapX(b),mapY(a)-mapY(b))<13;
    }
    static String area(BlockPos p){
        int x=p.getX(),z=p.getZ();
        if(z < -53)return x < -15?"School":"North end";
        if(z < -9)return x < -47?"Woods house":x>0?"Market":"West side";
        if(z <= 14)return "Fairmont Ave";
        if(z < 50)return x < -50?"Billy's house":x<0?"South end":"East bank";
        return x < -30?"Clinic":x>65?"Police":"Lake";
    }
    static String bearing(BlockPos from,BlockPos to){
        int dx=to.getX()-from.getX(),dz=to.getZ()-from.getZ(),dy=to.getY()-from.getY();
        if(Math.abs(dy)>2&&Math.hypot(dx,dz)<9)return dy>0?"Upstairs":"Downstairs";
        var dirs=new String[]{"N","NE","E","SE","S","SW","W","NW"};
        return dirs[Math.floorMod((int)Math.round(Math.atan2(dx,-dz)*4/Math.PI),8)]+" "+Math.round(Math.hypot(dx,dz))+" m";
    }
    static void navigate(DrawContext g,Entity actor,BlockPos goal){
        var a=actor.getBlockPos();
        int x=mapX(a),y=mapY(a);
        if(goal==null){
            turn(g,"heading",x,y,6,actor.getYaw()+180);
            CityClient.label(g,area(a),32,192,94,PAPER);
            center(g,"You",158,192,.88f,MINT);
            return;
        }
        int u=mapX(goal),v=mapY(goal);
        var delta=Vec3d.ofBottomCenter(goal).subtract(actor.getPos());
        boolean here=delta.length()<=3.12&&Math.abs(delta.y)<2.2;
        if(here)sprite(g,"arrival",x-7,y-7,14,14);
        else if(close(a,goal)){
            // At house scale the destination fills the same grid cell as the player.
            sprite(g,"beacon",u-5,v-5,10,10);
        }else{
            double dist=Math.hypot(x-u,y-v);
            for(double i=8;i<dist-6;i+=4){
                int px=(int)Math.round(x+(u-x)*i/dist),py=(int)Math.round(y+(v-y)*i/dist);
                g.fill(px-1,py-1,px+1,py+1,DRIED);
            }
            turn(g,"heading",x,y,6,actor.getYaw()+180);
            sprite(g,"beacon",u-5,v-5,10,10);
        }
        CityClient.label(g,area(goal),32,192,94,PAPER);
        String travel=here?"Arrived":bearing(a,goal);
        center(g,travel,158,192,Math.min(.88f,48f/Math.max(1,width(travel,false))),here?MINT:AMBER);
    }
    static void field(DrawContext g,String text,int x,int y,int room,int ink){
        var font=MinecraftClient.getInstance().textRenderer;
        float scale=1;
        while(scale>.6f&&font.wrapLines(type(text,false),(int)(room/scale)).size()>2)scale-=.05f;
        var m=g.getMatrices();m.push();m.translate(x,y,0);m.scale(scale,scale,1);
        wrap(g,text,0,0,(int)(room/scale),ink);
        m.pop();
    }
    static void draw(DrawContext g,Page p,Entity actor,BlockPos goal){
        var d=CityClient.data;
        if(p==null&&d==null)return;
        if(opened==0){opened=now();click(true);}
        float fold=1-ease(opened,250);
        float scale=Math.min((g.getScaledWindowWidth()-9)/414f,(g.getScaledWindowHeight()-9)/233f);
        var m=g.getMatrices();m.push();m.translate(g.getScaledWindowWidth()/2f,g.getScaledWindowHeight()/2f+35*fold,40);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-3*fold));m.scale(scale,scale,1);m.translate(-207,-116,0);
        sprite(g,"journal",0,0,414,233);
        print(g,"Fairmont",23,17,GRAPHITE,true,1.37f);
        small(g,"FIELD MAP",138,21,DRIED);
        navigate(g,actor,goal);
        var a=actor.getBlockPos();
        turn(g,"spool",210,22,6,reduced?0:fold*230);
        if(p!=null){
            print(g,"Field notes",222,17,GRAPHITE,true,1.38f);
            small(g,String.format(java.util.Locale.ROOT,"ENTRY  %03d",p.id()+1),223,33,DRIED);
            sprite(g,"notes",220,74,174,106);
            String objective=Script.scenes.get(p.id()).task();
            if(p.lead()>=0)objective=Script.leads.get(Script.scenes.get(p.id()).id()).get(p.lead()).task();
            field(g,objective,229,93,155,GRAPHITE);
            int count=Integer.bitCount(p.contents());
            int shown=0;
            for(var prop:Pockets.Prop.values())if((p.contents()&prop.bit())!=0){
                if(shown==7&&count>8){center(g,"+"+(count-7),376,55,.91f,AMBER);break;}
                int x=226+20*shown++;
                sprite(g,prop.ordinal()==p.held()?"active":"slot",x,49,18,18);
                g.drawItem(Props.stack(prop),x+1,50);
            }
            if(count==0){
                sprite(g,"slot",226,49,18,18);
                small(g,"Nothing packed",251,55,DIM);
            }
            if(p.held()>=0){
                var item=Pockets.Prop.values()[p.held()];
                CityClient.label(g,item.title,292,128,79,DRIED);
                field(g,item.detail,229,143,155,GRAPHITE);
            }else {
                small(g,"Hands free",229,144,GRAPHITE);
                CityClient.label(g,"Moments with Liu     "+p.bond(),229,158,154,DRIED);
            }
            shortcut(g,"X","Cycle",225,189,54);
            shortcut(g,"R","Use",282,189,45);
            shortcut(g,"N","Assist",330,189,57);
        }else{
            print(g,"Loose ends",222,17,GRAPHITE,true,1.38f);
            small(g,"NEIGHBORHOOD FILES",223,33,DRIED);
            BlockPos previous=null;
            for(int i=0;i<2;i++){
                int stage=Afterhours.step(d.getInt("Accounts"),i),y=52+i*67;
                label(g,i==0?"The last bus":"Return address",226,y,107,i==0?PAPER:GRAPHITE);
                for(int k=0;k<4;k++)g.fill(341+k*11,y+2,349+k*11,y+8,k<stage?0xffcb4936:0xff967f65);
                String note="Closed";
                if(stage<4){
                    int role=Afterhours.PATHS[i][stage];
                    var where=BlockPos.fromLong(d.getLong("Where"+role));
                    boolean dead=(d.getInt("Deceased")&(1<<role))!=0;
                    note=Resident.NAMES[role]+"   "+(dead?"Deceased":where.equals(a)?"Here":bearing(a,where));
                    if(!dead&&!close(a,where)&&(previous==null||!close(previous,where))){
                        sprite(g,"beacon",mapX(where)-5,mapY(where)-5,10,10);
                        previous=where;
                    }
                }
                CityClient.label(g,note,224,y+26,161,DRIED);
                CityClient.label(g,stage==4?"Account filed":i==1&&stage==3?"Sneak + Use for privacy":"Talk as yourself",224,y+40,161,GRAPHITE);
            }

            shortcut(g,"C","Resident files",227,189,143);
        }
        m.pop();
    }
}
