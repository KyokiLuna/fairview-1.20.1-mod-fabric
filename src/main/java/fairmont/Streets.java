package fairmont;
import net.minecraft.block.*;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.*;
import static net.minecraft.block.Blocks.*;
import static net.minecraft.util.math.Direction.*;

final class Streets {
    static final int[][] EXITS={{-50,-5},{-21,10},{-3,10},{41,-5},{87,10},{-17,-52},{-2,55}};
    static final int[][] SIGNALS={{-18,-4},{-2,9},{-17,10},{-3,-5}};
    static final int[][] CAMERAS={{-52,10},{-19,-5},{51,-28},{81,51},{97,-28},{-70,66},{-35,-60},{132,7}};
    final Town t;
    Streets(Town t){this.t=t;}
    void fixture(int x,int y,int z,String name,Direction d){t.w.setBlockState(new BlockPos(x,y,z),Fixtures.oriented(name,d),2);}
    void build(){
        // Retire the old stationary block cars and open the east/west perimeter.
        for(int x:new int[]{12,28,45,56,103})t.fill(x-3,64,-18,x+3,67,-16,AIR);
        for(int x:new int[]{-89,-50})t.fill(x-3,64,60,x+3,67,62,AIR);
        t.fill(-81,64,-17,-76,68,-10,AIR);
        for(int side:new int[]{-1,1}){
            int left=side<0?-211:112,right=side<0?-112:211;
            t.fill(left,62,-49,right,62,52,DIRT);t.fill(left,63,-49,right,63,52,GRASS_BLOCK);
            t.fill(left,64,-49,right,75,52,AIR);
            t.fill(left,63,-6,right,63,11,SMOOTH_STONE);t.fill(left,63,-3,right,63,8,GRAY_CONCRETE);
            for(int x=left;x<right-3;x+=9)t.fill(x,63,2,x+3,63,2,YELLOW_CONCRETE);
            for(int x=left+6;x<right;x+=15){
                for(int z:new int[]{-5,10}){
                    t.fill(x,64,z,x,68,z,POLISHED_ANDESITE);
                    t.put(x,69,z,OCHRE_FROGLIGHT);
                }
            }
            for(int z:new int[]{-49,52})t.fill(left,64,z,right,67,z,SPRUCE_LEAVES);
            t.fill(side*211,64,-49,side*211,67,52,STONE_BRICKS);
        }
        for(int x:new int[]{118,140,162,184})for(int z:new int[]{-37,19}){
            int floors=2+Math.floorMod(x+z,3);
            t.building(x,z,18,20,z<0?BRICKS:LIGHT_GRAY_TERRACOTTA);
            for(int floor=0;floor<floors;floor++){
                int y=64+floor*6;
                if(floor>0){
                    t.fill(x,y-1,z,x+18,y+5,z+20,GRAY_CONCRETE);
                    t.fill(x+1,y,z+1,x+17,y+4,z+19,AIR);
                    for(int k=2;k<=15;k+=4){
                        for(int edge:new int[]{z,z+20})t.fill(x+k,y+1,edge,x+k+2,y+3,edge,LIGHT_BLUE_STAINED_GLASS);
                        t.put(x+k,y+4,z+10,SEA_LANTERN);
                    }
                }
                for(int k=2;k<=14;k+=4){
                    fixture(x+k,y,z+5,"writing_table",SOUTH);
                    fixture(x+k,y,z+6,"chair_oak",NORTH);
                    fixture(x+k,y,z+16,"seat_navy",NORTH);
                }
                fixture(x+3,y,z+13,"bureau",EAST);fixture(x+3,y+1,z+13,"terminal",EAST);
                fixture(x+6,y,z+13,"telephone",WEST);fixture(x+1,y+1,z+8,"breaker",EAST);
                t.put(x+16,y-1,z+11,IRON_BLOCK);
                t.w.setBlockState(new BlockPos(x+17,y,z+11),LADDER.getDefaultState().with(Properties.HORIZONTAL_FACING,WEST),2);
                if(floor>0){
                    for(int a=y-5;a<y;a++)t.w.setBlockState(new BlockPos(x+17,a,z+11),LADDER.getDefaultState().with(Properties.HORIZONTAL_FACING,WEST),2);
                }
            }
        }
        for(int x:new int[]{-201,-163}){
            t.building(x,-36,19,17,SPRUCE_PLANKS);
            new Rooms(t).bed(x+4,64,-33,"olive");fixture(x+6,64,-28,"telephone",SOUTH);
            fixture(x+12,64,-34,"sink",SOUTH);fixture(x+14,64,-34,"fridge_mint",SOUTH);
            for(int u=0;u<6;u++)t.fill(x+u*4,63,18,x+u*4+2,63,44,u%2==0?PODZOL:HAY_BLOCK);
            for(int i=1;i<26;i+=4)t.fill(x+i,64,17,x+i,64,18,OAK_FENCE);
        }
        for(int x=-191;x<=-175;x++)for(int z=-47;z<=-38;z++){
            if(x==-191||x==-175||z==-47||z==-38)t.put(x,64,z,OAK_FENCE);
        }
        t.put(-183,64,-38,OAK_FENCE_GATE);
        for(int i=0;i<5;i++){
            var a=(i%2==0?net.minecraft.entity.EntityType.COW:net.minecraft.entity.EntityType.SHEEP).create(t.w);
            a.refreshPositionAndAngles(-188+i*2,64,-42,0,0);a.setPersistent();t.w.spawnEntity(a);
        }
        for(int[] c:CAMERAS){
            t.fill(c[0],64,c[1],c[0],67,c[1],POLISHED_ANDESITE);
            fixture(c[0],68,c[1],"security",c[1]>0?NORTH:SOUTH);
        }
        for(int[] p:SIGNALS){
            t.fill(p[0],64,p[1],p[0],68,p[1],BLACK_CONCRETE);
        }
        // Two interceptors and side connections, with a dry walkway by the channel.
        drain(-95,2,100,2);drain(-10,-66,-10,66);
        for(int[] p:EXITS){
            int x=p[0],z=p[1];
            if(Math.abs(z)>12)drain(Math.min(x,-10),z,Math.max(x,-10),z);
            else drain(x,Math.min(z,2),x,Math.max(z,2));
            t.fill(x,57,z,x,63,z,AIR);
            t.fill(x+1,57,z,x+1,62,z,STONE_BRICKS);
            for(int y=57;y<=62;y++)t.w.setBlockState(new BlockPos(x,y,z),LADDER.getDefaultState().with(Properties.HORIZONTAL_FACING,WEST),2);
            fixture(x,63,z,"grate",NORTH);
            t.put(x-1,60,z,SEA_LANTERN);
        }
        // Narrow service tunnel behind Liu's closet. Wider clinic duct has two walk-in hatches.
        t.fill(-75,70,-47,-75,71,-40,AIR);
        fixture(-75,70,-40,"vent",SOUTH);
        t.fill(-68,64,86,-55,65,87,AIR);
        t.fill(-64,65,86,-64,65,87,IRON_BLOCK);
        fixture(-64,64,86,"vent",WEST);fixture(-64,64,87,"vent",WEST);
        for(int x=28;x<=38;x++)t.fill(x,64,32,x,67,32,IRON_BLOCK);
        fixture(27,65,32,"breaker",NORTH);
    }
    void drain(int x,int z,int X,int Z){
        t.fill(x-2,55,z-2,X+2,61,Z+2,DEEPSLATE_BRICKS);
        t.fill(x-1,57,z-1,X+1,60,Z+1,AIR);
        for(int i=0;i<=Math.max(X-x,Z-z);i++){
            int a=X==x?x:x+i,b=Z==z?z:z+i;
            if(i%11==0)t.put(a,61,b,SEA_LANTERN);
            if(i%8==0){t.put(a,56,b,WATER);t.w.scheduleFluidTick(new BlockPos(a,56,b),net.minecraft.fluid.Fluids.WATER,5);}
            else t.put(a,56,b,AIR);
            fixture(a+(X==x?1:0),59,b+(X==x?0:1),"pipe",X==x?NORTH:EAST);
        }
    }
}
