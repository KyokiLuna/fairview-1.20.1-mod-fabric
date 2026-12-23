package fairmont;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

final class Afterhours {
    private static final String[] JOBS={
        "There's a slice in the warmer for Paul. If he comes by, tell him I got the late shift.",
        "I've got a pocket full of quarters for a phone that won't give change.",
        "We get the paper at six. They keep changing the face in the drawing.",
        "Tell Jo her order came in. Three blue bulbs for the porch.",
        "The desk is open in the morning. After that I'm on foot.",
        "There's a kid upstairs who wants all the bus maps I can get him.",
        "I replaced the toner twice. That stripe is still coming out on every page.",
        "I keep marking a boy absent. Nobody's sent a form to take him off the roll."
    };
    private static final String[] SIGHT={
        "He looked at his reflection in the oven door. He liked it.",
        "There wasn't any sound until he was right beside me.",
        "I got a good look at him. The drawing in the paper is wrong.",
        "I could see the passing cars in his eyes. He never blinked.",
        "I lost him at the turn. I've never seen anybody move that fast.",
        "He wore the same thing when they sent him home.",
        "I kept thinking he'd stop smiling once I saw him.",
        "That was my student. I'd know him anywhere."
    };
    static String chat(int role,boolean saw,boolean heard,boolean called,boolean rest){
        if(rest)return "Come back after visiting hours. I'm still trying to remember how I got here.";
        if(saw)return SIGHT[role]+(called?" I called it in.":"");
        return heard?"I'm leaving early. Nobody's walking back alone. "+JOBS[role]:JOBS[role];
    }
    static final int[][] PATHS={{0,1,6,4},{7,5,3,2}};
    static int step(int flags,int path){
        for(int i=0;i<4;i++)if((flags&(1<<(path*4+i)))==0)return i;
        return 4;
    }
    static String talk(Night n,int role,boolean discreet){
        for(int path=0;path<2;path++){
            int step=step(n.accounts,path);
            if(step==4||PATHS[path][step]!=role)continue;
            int bit=4*path+step;
            n.accounts|=1<<bit;
            if(discreet&&bit==7)n.accounts|=1<<15;
            n.markDirty();
            return switch(bit){
                case 0->"The bus didn't skip us. I watched it stop. The driver wouldn't open the door. Paul got the number.";
                case 1->"Fourteen. I wrote it on the back of my pay slip. Nina at the phone shop took a copy.";
                case 2->"See that white stripe? There's a one under it. Bus 114, the night route. Tell Diaz before they pull the wrong driver.";
                case 3->(n.reports==0?"I checked the depot.":"We already have a call from that stop.")+" The driver saw somebody on the roof. I'll be at the shelter tonight. Erin and Paul can wait with me.";
                case 4->"Liu's seat is still empty. Somebody put this envelope in his desk. Gus works his floor. Ask if he'll take it.";
                case 5->"I offered. He wants it sent to the house across from the park instead. Sam keeps the spare mail keys.";
                case 6->"That box was full of maps. I took them over to Jo at the market so they'd stay dry.";
                default->{

                    yield (discreet?"I'll keep his name out of it. ":"I'll log it under Woods. ")+
                        (n.story.decisions.getOrDefault("together",0)==1?"He already has the key. ":"He'll need a new key. ")+
                        "Gus and Ada will bring the maps to the ward every afternoon. Two dots on the last one. Two different pencils.";
                }
            };
        }
        if(role==4&&(n.accounts&8)!=0)return "The three of us meet at the shelter around sundown. I check the roof before we board.";
        if(role==7&&(n.accounts&128)!=0)return (n.accounts&32768)!=0?"We agreed to keep his name out of the register.":"He signed his name twice. I only have one seat for him.";
        if((n.injuries&(1<<role))!=0)return "They sent me home with a little card to read if I start forgetting things again.";
        return null;
    }
    static void journal(ServerPlayerEntity p){
        var w=p.getServerWorld();var n=Night.of(w);
        if(!n.campaign||!n.story.finished)return;
        for(int path=0;path<2;path++){
            int step=step(n.accounts,path);
            String name=path==0?"The last bus":"Return address";
            String next="Closed";
            if(step<4){
                int id=PATHS[path][step];
                var loaded=w.getEntitiesByType(Fairmont.PERSON,a->!a.stage&&a.role()==id).stream().findFirst();
                var where=loaded.map(a->a.getBlockPos()).orElse(n.locations[id]!=null?n.locations[id]:Routine.FRONT[id]);
                next=Resident.NAMES[id]+(loaded.isPresent()?"   ·   ":"   ·   last seen   ")+where.getX()+", "+where.getZ();
                if(path==1&&step==3)next+="   ·   Sneak + Use for privacy";
            }
            p.sendMessage(Text.literal(name+"   "+step+"/4     ").formatted(Formatting.GOLD).append(Text.literal(next).formatted(Formatting.WHITE)),false);
        }
    }
}
