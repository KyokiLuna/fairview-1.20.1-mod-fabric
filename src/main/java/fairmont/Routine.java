package fairmont;
import net.minecraft.util.math.BlockPos;
final class Routine {
    static final int COUNT=8;
    static final BlockPos[] FRONT={at(-66,21),at(-37,23),at(-95,23),at(62,23),at(81,62),at(25,-62),at(91,25),at(70,-62)};
    static final BlockPos[] WORK={at(15,-31),at(30,-32),at(96,-32),at(74,-35),at(81,60),at(-73,71),at(54,-30),at(-29,-78)};
    static final BlockPos STOP=at(-67,10), PHONE=at(-52,10);
    static BlockPos at(int x,int z){return new BlockPos(x,64,z);}
    // Civil time follows world time. Early closing and meeting companions survive reload.
    static BlockPos target(int role,long time,boolean alert,int accounts){
        int clock=(int)Math.floorMod(time,24000L);
        if((accounts&8)!=0&&clock>=12000&&clock<15500){
            if(role==0||role==1||role==4)return STOP.add(role*2,0,0);
        }
        if((accounts&128)!=0&&clock>=7600&&clock<9800&&(role==7||role==5))
            return at(-79+role-5,73);
        if(clock>=15300+role*500||clock<600){
            var p=FRONT[role];
            return role==4?p:p.add(0,0,p.getZ()>0?5:-5);
        }
        return schedule(role,time,alert);
    }
    static BlockPos schedule(int role,long time,boolean alert){
        int hour=(int)Math.floorMod(time,24000L);
        if(role==4)return hour<4000?WORK[4]:hour<9000?at(-19,-5):hour<15000?STOP:hour<20000?at(13,-7):FRONT[4];
        if(hour<800||hour>=15300+role*500)return FRONT[role];
        if(hour<2100)return STOP.add(role*2,0,0);
        if(hour>=5800&&hour<7600)return role%2==0?at(16,-30):at(29,-29);
        if(hour<(alert?9900:11700)+role*140)return WORK[role];
        if(hour<(alert?14500:13200)+role*200)return STOP.add(role*2,0,0);
        return FRONT[role];
    }
}
