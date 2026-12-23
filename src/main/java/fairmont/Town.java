package fairmont;

import net.minecraft.block.*;
import net.minecraft.util.math.*;
import net.minecraft.server.world.ServerWorld;
import static net.minecraft.block.Blocks.*;

/** Construction happens only on the first opening of a campaign copy. */
final class Town {
    final ServerWorld w;
    Town(ServerWorld w){this.w=w;}
    void put(int x,int y,int z,Block b){w.setBlockState(new BlockPos(x,y,z),b.getDefaultState(),2);}
    void fill(int x,int y,int z,int a,int b,int c,Block material){
        for(int i=x;i<=a;i++)for(int j=y;j<=b;j++)for(int k=z;k<=c;k++)put(i,j,k,material);
    }
    void build(){
        w.setWeather(45000,0,false,false);
        // Open and furnish the former facade houses on both sides of the avenue.
        int[][] homes={{-95,25},{-66,23},{-37,25},{62,23},{91,25},{25,-62},{70,-62}};
        for(int[] h:homes){
            int x=h[0],z=h[1],s=z>0?1:-1;
            fill(x-1,64,z,x+1,67,z,AIR);
            put(x-2,67,z-s,OCHRE_FROGLIGHT);put(x+2,67,z-s,OCHRE_FROGLIGHT);
            for(int u:new int[]{-6,6}){
                put(x+u,69,z+5*s,SEA_LANTERN);put(x+u,69,z+12*s,SEA_LANTERN);
            }
            fill(x-1,64,z+s*16,x+1,66,z+s*16,AIR);
        }
        // The moving truck and the two brothers' belongings.
        fill(-81,64,-17,-76,64,-10,GRAY_CONCRETE);
        fill(-81,65,-17,-76,68,-10,WHITE_CONCRETE);
        fill(-81,66,-17,-76,66,-10,ORANGE_CONCRETE);
        fill(-80,65,-17,-77,67,-11,AIR);
        for(int x:new int[]{-81,-76})for(int z:new int[]{-16,-11})put(x,64,z,BLACK_CONCRETE);
        for(int x=-78;x<=-76;x++)new Rooms(this).set(x,64,-19,"carton",Direction.SOUTH);
        // Bus shelter and pay phone
        for(int x:new int[]{-72,-62})fill(x,64,13,x,67,13,IRON_BLOCK);
        fill(-71,64,13,-63,67,13,LIGHT_BLUE_STAINED_GLASS);
        fill(-73,68,9,-61,68,14,CYAN_CONCRETE);
        fill(-71,64,12,-65,64,12,SPRUCE_STAIRS);
        fill(-70,67,13,-66,67,13,SEA_LANTERN);
        fill(-52,64,12,-52,65,12,GRAY_CONCRETE);put(-52,66,12,SEA_LANTERN);
        put(-52,65,11,BLACK_CONCRETE);
        // School with two rows of desks, lockers, blackboard and a bell.
        building(-47,-83,25,23,BRICKS);
        for(int x=-44;x<=-27;x+=4)for(int z=-74;z<=-68;z+=6){
            if(x==-36)continue;
            put(x,64,z,SPRUCE_PLANKS);put(x,64,z+1,OAK_STAIRS);
        }
        fill(-40,65,-82,-29,67,-82,GREEN_TERRACOTTA);
        fill(-46,64,-72,-46,66,-62,LIGHT_GRAY_CONCRETE);
        fill(-35,63,-60,-33,63,-10,SMOOTH_STONE);
        put(-39,65,-59,BELL);
        // Patrol office and a small pier-side hideout.
        building(72,51,19,13,LIGHT_GRAY_CONCRETE);
        fill(76,64,57,84,64,57,DARK_OAK_PLANKS);put(77,65,57,BLACK_CONCRETE);
        fill(75,65,52,84,67,52,BOOKSHELF);
        building(13,68,11,10,SPRUCE_PLANKS);
        fill(15,64,70,15,64,73,GRAY_WOOL);put(16,64,70,BARREL);
        put(16,65,70,LANTERN);
        fill(18,63,79,19,63,84,GRAVEL);
        // Play yard and bunting
        fill(-78,64,41,-56,70,52,AIR);
        fill(-78,63,41,-56,63,52,GRASS_BLOCK);
        fill(-77,64,42,-76,64,49,WHITE_WOOL);
        put(-76,65,45,CAKE);
        for(int x:new int[]{-77,-57})fill(x,64,51,x,68,51,OAK_FENCE);
        for(int i=0;i<=20;i++){
            put(i-77,68,51,new Block[]{RED_WOOL,ORANGE_WOOL,LIGHT_BLUE_WOOL,WHITE_WOOL}[i%4]);
            if(i%5==0)put(i-77,67,51,OCHRE_FROGLIGHT);
        }
        for(int x:new int[]{-72,-61})for(int z:new int[]{44,48})put(x,64,z,HAY_BLOCK);
        // Moving-day cabinet, kitchen, bedroom desk lamp, computer and tall mirror.
        put(-81,64,-44,IRON_BLOCK);
        put(-74,65,-47,BLACK_CONCRETE);
        put(-71,70,-48,SPRUCE_PLANKS);put(-71,71,-48,BLACK_CONCRETE);
        fill(-68,70,-45,-68,73,-43,LIGHT_BLUE_STAINED_GLASS);
        fill(-67,70,-45,-67,73,-43,QUARTZ_BLOCK);
        fill(-72,65,29,-72,67,29,BOOKSHELF);
        // Opening behind the witness's room and a broken sightline to the street.
        fill(-31,65,41,-29,67,41,GLASS);
        new Rooms(this).build();
        new Streets(this).build();
        var circuit=Night.of(w).city.grid;
        var pos=new BlockPos.Mutable();
        for(int x=-210;x<=210;x++)for(int z=-92;z<=92;z++)for(int y=64;y<(x>112?89:75);y++){
            if(Math.abs(x)>112&&Math.abs(z)>50)continue;
            pos.set(x,y,z);
            if(w.getBlockState(pos).getLuminance()>0||w.getBlockState(pos).getBlock() instanceof Fixtures)circuit.add(pos.asLong());
        }
    }
    void building(int x,int z,int dx,int dz,Block b){
        fill(x,64,z,x+dx,72,z+dz,AIR);
        fill(x,63,z,x+dx,63,z+dz,BIRCH_PLANKS);
        fill(x,64,z,x+dx,69,z+dz,b);
        fill(x+1,64,z+1,x+dx-1,68,z+dz-1,AIR);
        for(int i=x+2;i<x+dx-1;i+=4){
            fill(i,65,z+dz,i+1,67,z+dz,GLASS);
            for(int j=z+2;j<z+dz;j+=5)put(i,69,j,SEA_LANTERN);
        }
        int c=x+dx/2;
        fill(c-1,64,z+dz,c+1,67,z+dz,AIR);
        fill(c-1,64,z,c+1,67,z,AIR);
        fill(x-1,70,z-1,x+dx+1,70,z+dz+1,DEEPSLATE_TILES);
        fill(c-3,68,z+dz,c+3,68,z+dz+1,CYAN_CONCRETE);
    }
    void change(String id,int decision){
        switch(id){
            case "lift" -> put(-76,64,-19,AIR);
            case "fridge" -> new Rooms(this).set(-82,64,-48,"fridge_mint",Direction.SOUTH);
            case "boxes" -> put(-72,70,-42,AIR);
            case "desk" -> {
                int x=decision==1?-76:-82;
                var room=new Rooms(this);
                var face=decision==1?Direction.WEST:Direction.EAST;
                for(int z=-43;z<=-41;z++)room.set(x,70,z,z==-42?"writing_table":"table",face);
                room.set(x,71,-41,"shade_mint",face);
            }
            case "ash" -> {
                fill(-75,64,24,-70,66,26,AIR);
                for(int x=-75;x<=-70;x++)new Rooms(this).set(x,64,24,"ruin",Direction.SOUTH);fill(-73,65,23,-70,67,23,AIR);
                fill(-66,64,22,-65,64,22,YELLOW_CONCRETE);
                fill(-78,64,42,-76,65,49,AIR);
                fill(-76,63,42,-70,63,47,BLACKSTONE);
            }
            case "glass" ->fill(-31,65,41,-29,67,41,AIR);
            case "lamp" ->put(-73,71,-47,decision==1?OCHRE_FROGLIGHT:GRAY_WOOL);
            case "report" ->fill(-71,68,9,-67,68,9,YELLOW_CONCRETE);
        }
    }
}
