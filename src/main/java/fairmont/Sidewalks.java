package fairmont;

import java.util.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Town-scale routes for long commutes. Vanilla navigation handles the last few metres.
 * All regular shift destinations are on the ground floor. No chunk tickets are held. */
final class Sidewalks {
    private static final int WIDTH=225, CELLS=WIDTH*193;
    private static final int[] STEPS={1,-1,WIDTH,-WIDTH};
    private final boolean[] passable=new boolean[CELLS];
    private final Map<Integer,int[]> routes=new LinkedHashMap<>();
    private static int index(int x,int z){
        return Math.abs(x)<112&&Math.abs(z)<96?(z+96)*WIDTH+x+112:-1;
    }
    private static BlockPos at(int p){return Routine.at(p%WIDTH-112,p/WIDTH-96);}
    Sidewalks(ServerWorld w){
        for(int z=-95;z<=95;z++)for(int x=-111;x<=111;x++){
            var p=Routine.at(x,z);
            passable[index(x,z)]=w.getBlockState(p).getCollisionShape(w,p).isEmpty()
                &&w.getBlockState(p.up()).getCollisionShape(w,p.up()).isEmpty()
                &&!w.getBlockState(p.down()).getCollisionShape(w,p.down()).isEmpty()
                &&w.getFluidState(p).isEmpty();
        }
    }
    private int[] directions(int end){
        int[] next=new int[CELLS],queue=new int[CELLS];
        queue[0]=end;next[end]=end;
        int write=1;
        for(int i=0;i<write;i++){
            int cell=queue[i];
            for(int step:STEPS){
                int p=cell+step;
                if(passable[p]&&next[p]==0){next[p]=cell;queue[write++]=p;}
            }
        }
        return next;
    }
    BlockPos via(BlockPos from,BlockPos goal){
        if(from.isWithinDistance(goal,13))return goal;
        int end=index(goal.getX(),goal.getZ()),pos=index(from.getX(),from.getZ());
        if(end<0||pos<0||!passable[end])return goal;
        if(routes.size()>=40&&!routes.containsKey(end))routes.clear();
        int[] next=routes.computeIfAbsent(end,this::directions);
        if(next[pos]==0)return goal;
        for(int n=0;n<15;n++)pos=next[pos];
        return at(pos);
    }
}
