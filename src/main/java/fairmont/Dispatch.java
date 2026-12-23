package fairmont;
import net.minecraft.nbt.*;
import net.minecraft.util.math.*;
import java.util.*;

/** Incidents use the town calendar. A file survives the end of its patrol. */
final class Dispatch {
    static final int TIP=1,VIDEO=2,VEHICLE=4,TRACE=8,OFFICER=16;
    static final int SIGHT=0,TRAFFIC=1,ASSAULT=2,COLLISION=3,UTILITY=4,ESCAPE=5;
    static final String[] INCIDENT={"Sighting","Road violation","Assault","Collision","Outage","Escape"};
    static final int SEARCH=4000,PATROL=48000;
    static final class File {
        int reason,sources,callers,subject=-1,plate=-1;
        long opened,updated;
        BlockPos at;
        String description="Unknown";
        int stage(long now){long elapsed=Math.max(0,now-updated);return elapsed<SEARCH?2:elapsed<SEARCH+PATROL?1:0;}
        NbtCompound save(){
            var n=new NbtCompound();
            n.putInt("What",reason);n.putInt("How",sources);n.putInt("Who",subject);n.putInt("Plate",plate);n.putInt("Calls",callers);
            n.putString("Description",description);n.putLong("At",at.asLong());n.putLong("Opened",opened);n.putLong("Updated",updated);return n;
        }
        File(){}
        File(NbtCompound n){
            reason=n.getInt("What");sources=n.getInt("How");subject=n.getInt("Who");plate=n.getInt("Plate");callers=n.getInt("Calls");
            description=n.getString("Description");at=BlockPos.fromLong(n.getLong("At"));opened=n.getLong("Opened");updated=n.getLong("Updated");
        }
        String evidence(){
            return ((sources&TIP)>0?"Call ":"")+((sources&VIDEO)>0?"Video ":"")+((sources&TRACE)>0?"Trace ":"")+((sources&OFFICER)>0?"Officer ":"")+(plate<0?"":"FM-"+(110+plate));
        }
    }
    final List<File> archive=new ArrayList<>();
    final long[] calls=new long[Routine.COUNT];
    File active(long now){
        for(int i=archive.size()-1;i>=0;i--){
            var f=archive.get(i);
            if(f.stage(now)==0)break;
            if(f.reason!=UTILITY)return f;
        }
        return null;
    }
    File report(long now,int kind,int person,int evidence,int witness,int plate,BlockPos location,String description){
        if(witness>=0&&calls[witness]>now&&kind==SIGHT)return null;
        if(witness>=0)calls[witness]=now+24000;
        File f=archive.isEmpty()?null:archive.get(archive.size()-1);
        if(f==null||f.stage(now)==0||f.reason!=kind||!location.isWithinDistance(f.at,24)
            ||(person>=0&&f.subject>=0&&person!=f.subject)||now-f.updated>SEARCH){
            f=new File();f.opened=now;f.reason=kind;archive.add(f);
        }
        f.updated=now;f.at=location.toImmutable();f.sources|=evidence;
        if(person>=0)f.subject=person;
        if(plate>=0){f.plate=plate;f.sources|=VEHICLE;}
        if(witness>=0)f.callers|=1<<witness;
        if(person>=0||f.subject<0)f.description=description;
        return f;
    }
    NbtCompound save(){
        var n=new NbtCompound();var a=new NbtList();for(var f:archive)a.add(f.save());
        n.put("Files",a);n.putLongArray("CallTimes",calls);return n;
    }
    void load(NbtCompound n){
        archive.clear();for(var el:n.getList("Files",10))archive.add(new File((NbtCompound)el));
        var a=n.getLongArray("CallTimes");System.arraycopy(a,0,calls,0,Math.min(a.length,calls.length));
    }
}
