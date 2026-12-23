package fairmont;
import net.minecraft.block.Block;
import net.minecraft.util.math.*;
import static net.minecraft.block.Blocks.*;
import static net.minecraft.util.math.Direction.*;

/** Fixed addresses in the authored town. North is the default face of a model. */
final class Rooms {
    final Town t;
    Rooms(Town town){t=town;}
    void set(int x,int y,int z,String name,Direction face){
        t.w.setBlockState(new BlockPos(x,y,z),Fixtures.oriented(name,face),2);
    }
    void clear(int x,int y,int z,int toX,int toY,int toZ){t.fill(x,y,z,toX,toY,toZ,AIR);}
    void lamp(int x,int y,int z,String style){
        set(x,y,z,"bureau",SOUTH);set(x,y+1,z,"shade_"+style,SOUTH);
    }
    void bed(int x,int y,int z,String style){
        for(int a=-1;a<=1;a++){
            set(x+a,y,z,"pillow",SOUTH);
            for(int b=1;b<=3;b++)set(x+a,y,z+b,"quilt_"+style,SOUTH);
        }
    }
    void rug(int x,int y,int z,int dx,int dz,Block edge,Block middle){
        t.fill(x,y,z,x+dx,y,z+dz,edge);t.fill(x+1,y,z+1,x+dx-1,y,z+dz-1,middle);
    }
    void woods(){
        // Galley. Preserve the stairs behind the kitchen.
        clear(-83,64,-48,-74,67,-47);clear(-83,64,-46,-82,66,-40);
        clear(-81,64,-44,-81,65,-44);
        t.fill(-83,63,-48,-74,63,-40,SMOOTH_SANDSTONE);
        for(int x=-83;x<=-74;x++){
            set(x,64,-48,switch(x){case -82->"fridge_porcelain";case -80->"oven";case -77->"sink";default->"cabinet";},SOUTH);
            if(x>-82)t.put(x,67,-48,STRIPPED_BIRCH_WOOD);
            if(x%2==0)t.put(x,68,-47,PEARLESCENT_FROGLIGHT);
        }
        for(int z=-47;z<=-40;z++)set(-83,64,z,z==-42?"oven":"cabinet",EAST);
        set(-74,65,-48,"microwave",SOUTH);
        set(-62,68,-40,"fan",SOUTH);set(-73,65,-30,"breaker",EAST);
        set(-75,64,-46,"telephone",WEST);set(-74,66,-43,"noticeboard",WEST);
        set(-82,64,-46,"carton",EAST);set(-75,65,-48,"shade_cream",SOUTH);
        // Family table and reading nook
        clear(-81,64,-38,-75,66,-32);
        rug(-81,63,-38,6,6,DARK_OAK_PLANKS,SPRUCE_PLANKS);
        for(int x=-80;x<=-76;x++){
            set(x,64,-35,(x%2==0?"breakfast":"table"),SOUTH);
            if(x%2==0)for(int d:new int[]{-1,1})set(x,64,-35+d,"chair_oak",d>0?NORTH:SOUTH);
        }
        set(-78,68,-35,"pendant",NORTH);
        clear(-80,64,-30,-75,65,-29);
        for(int i=0;i<3;i++)set(-80+i,64,-30,"carton",NORTH);
        set(-80,65,-30,"carton",NORTH);
        rug(-72,63,-38,4,9,RED_TERRACOTTA,BROWN_TERRACOTTA);
        for(int z=-35;z<=-30;z+=4)set(-70,68,z,"pendant",NORTH);
        set(-73,66,-32,"portrait",EAST);
        clear(-66,64,-46,-58,66,-33);
        rug(-67,63,-43,9,10,GRAY_TERRACOTTA,CYAN_TERRACOTTA);
        for(int x=-65;x<=-59;x++){
            set(x,64,-34,"seat_teal",NORTH);
            if(x>=-64&&x<=-60)set(x,64,-45,"vcr",SOUTH);
            if(x%2==0)set(x,66,-47,"portrait",SOUTH);
        }
        set(-62,65,-45,"tube_tv",SOUTH);
        for(int z=-43;z<=-36;z+=2)set(-57,64,z,"shelf_walnut",WEST);
        for(int x=-63;x<=-61;x++)set(x,64,-38,x==-63?"writing_table":"table",SOUTH);
        lamp(-66,64,-34,"wine");lamp(-58,64,-34,"cream");
        // Three bedrooms with very different keepsakes.
        for(int x:new int[]{-79,-70,-61}){
            String theme=x==-79?"teal":x==-70?"navy":"plum";
            clear(x-4,70,-48,x+3,73,-40);
            bed(x,70,-47,theme);
            lamp(x-2,70,-47,x==-70?"wine":"mint");
            set(x+2,70,-47,"bureau",SOUTH);
            set(x+2,71,-47,"clock",SOUTH);
            set(x-3,70,-40,"bureau",NORTH);
            set(x-2,70,-40,"bureau",NORTH);
            set(x-3,72,-40,x==-61?"portrait":"noticeboard",NORTH);
            set(x,74,-42,"pendant",NORTH);
            rug(x-2,69,-43,4,3,STRIPPED_DARK_OAK_WOOD,x==-79?CYAN_WOOL:x==-70?BLUE_WOOL:PURPLE_WOOL);
        }
        set(-82,70,-45,"shelf_pine",EAST);set(-81,70,-41,"carton",EAST);
        set(-76,72,-44,"noticeboard",WEST);set(-77,70,-40,"carton",NORTH);
        set(-73,70,-42,"locker_navy",EAST);set(-72,70,-42,"carton",EAST);
        set(-73,70,-45,"bureau",EAST);set(-73,71,-45,"terminal",EAST);
        set(-72,70,-45,"chair_oak",WEST);
        // Framed vanity. Keep its approach clear.
        t.fill(-67,70,-46,-67,73,-43,STRIPPED_DARK_OAK_WOOD);
        t.fill(-67,71,-45,-67,72,-44,LIGHT_BLUE_STAINED_GLASS);
        set(-68,70,-45,"sink",WEST);set(-68,71,-45,"mirror",WEST);
        set(-68,70,-42,"toilet",WEST);set(-69,73,-47,"shower",SOUTH);
        set(-73,70,-46,"vent",EAST);
        set(-68,70,-44,"cabinet",WEST);set(-68,71,-44,"shade_cream",WEST);
        set(-64,70,-43,"shelf_walnut",EAST);set(-58,70,-41,"telephone",WEST);
        for(int x=-82;x<=-59;x+=5)set(x,72,-38,"portrait",SOUTH);
        clear(-65,70,-36,-59,72,-30);
        for(int x=-64;x<=-60;x++)set(x,70,-31,"seat_wine",NORTH);
        set(-62,70,-36,"vcr",SOUTH);set(-62,71,-36,"tube_tv",SOUTH);
        set(-58,70,-34,"shelf_oak",WEST);
    }
    void neighbors(){
        int i=0;
        for(int[] house:new int[][]{{-95,25},{-66,23},{-37,25},{62,23},{91,25},{25,-62},{70,-62}}){
            int x=house[0],z=house[1],d=z>0?1:-1;
            Direction in=d==1?SOUTH:NORTH;
            String theme=new String[]{"olive","wine","navy","teal","tea","blue","plum"}[i];
            String wood=new String[]{"oak","pine","walnut"}[i%3];
            clear(x-9,64,Math.min(z+d,z+15*d),x+9,68,Math.max(z+d,z+15*d));
            int back=z+7*d;
            t.fill(x-9,64,back,x-3,68,back,i%2==0?BIRCH_PLANKS:WHITE_TERRACOTTA);
            t.fill(x+3,64,back,x+9,68,back,i%2!=0?SPRUCE_PLANKS:LIGHT_GRAY_TERRACOTTA);
            t.fill(x-9,63,Math.min(z+d,z+6*d),x-3,63,Math.max(z+d,z+6*d),i%2==0?SMOOTH_QUARTZ:SMOOTH_SANDSTONE);
            for(int u=-9;u<=-4;u++)set(x+u,64,z+d,switch(u){case -9->"fridge_"+new String[]{"mint","porcelain","wine"}[i%3];case -7->"sink";case -5->"oven";default->"cabinet";},in);
            set(x-4,65,z+d,"microwave",in);
            set(x+6,68,z+4*d,"fan",in);set(x-9,64,z+12*d,"toilet",EAST);
            set(x-8,67,z+12*d,"shower",EAST);set(x-9,65,z+11*d,"mirror",EAST);
            set(x-8,64,z+4*d,"breakfast",in);set(x-7,64,z+4*d,"table",in);
            set(x-7,64,z+5*d,"chair_oak",in.getOpposite());
            set(x-6,66,back-d,i==1?"noticeboard":"portrait",in.getOpposite());
            for(int u=4;u<8;u++)set(x+u,64,z+5*d,"seat_"+theme,in.getOpposite());
            set(x+6,64,z+d,"vcr",in);set(x+6,65,z+d,"tube_tv",in);
            lamp(x+8,64,z+5*d,i%2==0?"wine":"cream");
            set(x+3,68,z+3*d,"pendant",in);
            set(x-7,68,z+4*d,"pendant",in);
            for(int u=0;u<3;u++)set(x-9+u,64,z+14*d,"shelf_"+wood,in.getOpposite());
            set(x-8,64,z+10*d,"bureau",EAST);
            set(x-8,65,z+10*d,i%2==0?"terminal":"copier",EAST);
            set(x-6,64,z+10*d,"chair_oak",WEST);
            set(x-4,64,z+8*d,"telephone",in);
            if(i%2==1)set(x-3,64,z+14*d,"carton",WEST);
            bed(x+6,64,d==1?z+10:z-14,theme);
            lamp(x+4,64,d==1?z+10:z-14,"cream");
            set(x+8,64,z+13*d,"bureau",WEST);
            set(x+8,65,z+13*d,"clock",WEST);
            set(x+5,66,back+d,"portrait",in);
            if(i==2){set(x+3,64,z+2,"bureau",NORTH);set(x+3,65,z+2,"clock",NORTH);}
            if(i==1){set(x-4,64,z+5,"carton",EAST);set(x-3,64,z+5,"carton",EAST);}
            i++;
        }
    }
    void civic(){
        // Classrooms
        clear(-46,64,-81,-24,66,-62);
        for(int x=-44;x<=-27;x+=4)if(x!=-36)for(int z=-74;z<=-67;z+=6){
            set(x,64,z,"school_desk",SOUTH);set(x,64,z+1,"chair_oak",NORTH);
        }
        for(int z=-80;z<=-62;z++)set(-46,64,z,"locker_"+(z%3==0?"wine":"olive"),EAST);
        for(int x=-41;x<=-38;x++)set(x,64,-80,x==-40?"writing_table":"table",SOUTH);
        for(int z=-78;z<-64;z+=2)set(-23,64,z,"shelf_oak",WEST);
        for(int x:new int[]{-44,-42,-28,-26})set(x,66,-82,"noticeboard",SOUTH);
        set(-28,64,-64,"bureau",WEST);set(-28,65,-64,"terminal",WEST);
        // Dispatch, evidence lockers and waiting area
        clear(75,64,52,86,67,57);
        for(int x=74;x<=88;x++)if(Math.abs(x-81)>2)set(x,64,52,"locker_navy",SOUTH);
        for(int x=79;x<=83;x++)set(x,65,52,"noticeboard",SOUTH);
        for(int x=76;x<=85;x++)set(x,64,57,switch(x){case 78,83->"bureau";case 79->"telephone";default->"writing_table";},SOUTH);
        set(78,65,57,"terminal",NORTH);set(83,65,57,"copier",NORTH);
        for(int x=74;x<=78;x++)set(x,64,62,"seat_navy",NORTH);
        for(int z=54;z<62;z++)set(89,64,z,"shelf_pine",WEST);
        // Medical wing
        for(int x=-96;x<=-44;x+=13){
            clear(x-5,64,76,x+5,68,88);
            t.fill(x-5,63,76,x+5,63,88,SMOOTH_QUARTZ);
            t.fill(x-5,65,76,x-4,67,76,CYAN_TERRACOTTA);
            bed(x,64,81,"blue");
            set(x+3,64,82,"drip",WEST);set(x-2,64,81,"ward_cabinet",NORTH);
            set(x-2,65,81,"vitals",NORTH);set(x+4,64,86,"sink",WEST);
            set(x-4,64,86,"ward_cabinet",EAST);set(x-4,65,86,"aid",EAST);
            set(x+4,64,78,"chair_mint",WEST);set(x-4,64,78,"chair_mint",EAST);
            set(x-4,65,74,"noticeboard",NORTH);
            t.fill(x-5,68,79,x+5,68,79,QUARTZ_SLAB);
            t.fill(x-5,65,80,x-5,67,85,LIGHT_BLUE_WOOL);
            t.fill(x-4,68,82,x+4,68,82,SEA_LANTERN);
            if(x!=-70)for(int u=-2;u<=2;u++)set(x+u,64,68,"seat_blue",SOUTH);
        }
        for(int x=-79;x<=-74;x++)set(x,64,69,x==-76?"telephone":"ward_cabinet",SOUTH);
        set(-75,65,69,"terminal",SOUTH);set(-79,65,69,"aid",SOUTH);
        // The shack
        clear(14,64,69,17,66,74);bed(15,64,70,"olive");
        set(17,64,71,"carton",EAST);set(17,65,71,"shade_wine",EAST);
        set(22,64,73,"writing_table",WEST);set(22,64,74,"telephone",WEST);set(22,66,73,"noticeboard",WEST);
        set(21,64,76,"shelf_walnut",NORTH);set(16,64,76,"carton",NORTH);
    }
    void shops(){
        for(int x:new int[]{15,29}){
            clear(x-5,64,-44,x+5,66,-30);
            for(int u=-5;u<=5;u++){
                set(x+u,64,-44,u%2==0?"oven":"cabinet",SOUTH);
                set(x+u,64,-41,u==3?"telephone":"table",SOUTH);
            }
            for(int u:new int[]{-4,4})for(int z:new int[]{-38,-33}){
                set(x+u,64,z,"breakfast",SOUTH);
                for(int i:new int[]{-1,1})set(x+u,64,z+i,"seat_"+(x==15?"wine":"olive"),i<0?SOUTH:NORTH);
                set(x+u,68,z,"pendant",NORTH);t.put(x+u,69,z,DARK_OAK_PLANKS);
            }
        }
        for(int x:new int[]{41,54,96}){
            int width=x==41?3:4;
            for(int u=-width;u<=width;u++){
                set(x+u,64,-41,"bureau",SOUTH);
                if(u%2==0)set(x+u,65,-41,u==0?"terminal":"copier",SOUTH);
            }
            if(x==54){
                set(54,64,-33,"cabinet",SOUTH);set(54,65,-33,"copier",SOUTH);
                set(51,64,-34,"bureau",EAST);set(51,65,-34,"terminal",EAST);
                set(56,64,-34,"telephone",WEST);
            }
            for(int z=-38;z<=-32;z+=2)set(x+width,64,z,"shelf_oak",WEST);
        }
        for(int x:new int[]{64,80})for(int z=-41;z<=-32;z++)set(x,64,z,"shelf_walnut",x==64?EAST:WEST);
    }
    void build(){woods();neighbors();civic();shops();}
}
