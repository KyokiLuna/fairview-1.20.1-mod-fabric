package fairmont;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;

/** Region trauma, exertion and move timing. Values are game units. */
public final class Body {
    static final String[] ZONES={"Head","Torso","L arm","R arm","L leg","R leg"};
    enum Cause { IMPACT, CUT, BURN, CRUSH }
    Style style=Style.BOX;
    final int[] care=new int[6],scar=new int[6];
    int target=1; Cause attack=Cause.IMPACT;
    final int[] injury=new int[6], bruises=new int[6], cuts=new int[6], burns=new int[6];
    // Independent game meters, never anatomical or real-world quantities.
    int blood=100,oxygen=100,brain,lungs,heart,missing,clot;
    boolean submerged;
    static int limit(int v){return Math.max(0,Math.min(100,v));}
    boolean lost(int region){return (missing&(1<<region))!=0;}
    int bleeding(){
        int total=0;
        for(int v:cuts)total+=v;
        return Math.min(10,(total+22)/23);
    }
    int[] marks(){
        int[] r=new int[6];
        for(int i=0;i<6;i++)r[i]=lost(i)?4:burns[i]>0?3:cuts[i]>0?2:bruises[i]>0?1:0;
        return r;
    }
    boolean critical(){
        return blood<=0||oxygen<=0||brain>=100||heart>=100||injury[0]>=100||injury[1]>=100;
    }
    void vitals(NbtCompound t){
        t.putString("Style",style.label);
        t.putString("Care",new String[]{"Rest","Bandage","Medkit","Clinic"}[required()]);
        t.putInt("Blood",blood);t.putInt("Air",oxygen);t.putInt("Bleed",bleeding());
        t.putIntArray("Marks",marks());
        t.putIntArray("OrganDamage",new int[]{brain,lungs,heart});
    }
    void stabilize(boolean regenerate){
        blood=Math.max(65,blood);oxygen=100;brain/=3;heart/=3;lungs/=3;
        java.util.Arrays.fill(cuts,0);
        if(regenerate){
            missing=0;java.util.Arrays.fill(scar,0);
        }
        java.util.Arrays.fill(care,0);
        heal(80);stagger=rest=windup=guard=0;stamina=85;
    }
    void dress(){
        treat(1);
    }
    int required(){
        int level=0;
        for(int i=0;i<6;i++)level=Math.max(level,care[i]);
        return level;
    }
    void treat(int tier){
        for(int i=0;i<6;i++){
            cuts[i]=0;
            if(tier>=care[i])care[i]=0;
        }
        if(tier>=2){blood=Math.max(blood,tier==3?100:55);oxygen=100;}
        heal(tier==3?100:tier==2?42:14);
        rest=0;
    }
    void wound(int zone,int amount,Cause cause){
        if(amount<=0||lost(zone))return;
        int trauma=limit(amount);
        injury[zone]=limit(injury[zone]+trauma);
        var effect=switch(cause){case CUT->cuts;case BURN->burns;default->bruises;};
        effect[zone]=limit(effect[zone]+trauma);
        if(zone==0)brain=limit(brain+trauma*3/4);
        if(zone==1){lungs=limit(lungs+trauma*2/3);heart=limit(heart+trauma/2);}
        if(zone>=2&&injury[zone]==100&&trauma>=28&&(cause==Cause.CUT||cause==Cause.CRUSH)){
            missing|=1<<zone;cuts[zone]=55;
        }
        int need=injury[zone]>=70||burns[zone]>=50?3:injury[zone]>=42||burns[zone]>=25?2:cuts[zone]>=14||injury[zone]>=28?1:0;
        care[zone]=Math.max(care[zone],need);
        if(injury[zone]>=90)scar[zone]=12;
        if(zone==0||trauma>=25)stagger=Math.max(stagger,Math.min(18,trauma/2));
        stamina=Math.max(0,stamina-trauma/2);rest=100;
    }
    int stamina=100,recovery,windup,combo,guard,rest,evade,stagger,age,previous;
    boolean heavy;
    int region(double height,boolean left){
        return height>.79?0:height<.41?(left?4:5):height>.53&&height<.69?(left?2:3):1;
    }
    void hit(int zone,int trauma){wound(zone,trauma,Cause.IMPACT);}
    int worst(){int r=0;for(int i=1;i<6;i++)if(injury[i]>injury[r])r=i;return r;}
    float legs(){return stagger>0?.32f:(blood<40||oxygen<40?.72f:1)*(1-(injury[4]+injury[5])*.0035f);}
    float grip(){return lost(2)&&lost(3)?0:1-(injury[2]+injury[3])*.0033f;}
    void heal(int amount){
        for(int i=0;i<6;i++){
            if(care[i]>0)continue;
            if(!lost(i))injury[i]=Math.max(scar[i],limit(injury[i]-amount));
            bruises[i]=limit(bruises[i]-amount);burns[i]=limit(burns[i]-amount);
        }
        if(care[1]==0){heart=limit(heart-amount);lungs=limit(lungs-amount);}
        if(care[0]==0)brain=limit(brain-amount);
    }
    void tick(boolean fast){
        age++;
        if(age%10==0){
            if(submerged||lungs>65)oxygen=limit(oxygen-(submerged?4:2));
            else oxygen=limit(oxygen+Math.max(1,6-lungs/15));
            if(++clot>=(fast?1:4)){
                clot=0;
                for(int i=0;i<6;i++)if(fast||care[i]==0)cuts[i]=limit(cuts[i]-(fast?10:2));
            }
            if(age%20==0){
                int loss=bleeding();
                if(loss>0)blood=limit(blood-loss);
                else if(fast||age%120==0)blood=limit(blood+(fast?5:1));
            }
            if(fast&&rest==0){missing=0;java.util.Arrays.fill(scar,0);java.util.Arrays.fill(care,0);}
        }
        if(recovery>0)recovery--;if(stagger>0)stagger--;if(evade>0)evade--;
        if(rest>0)rest--;else if(age%(fast?10:200)==0)heal(fast?4:1);
        if(recovery==0&&windup==0&&evade==0&&guard==0&&age%2==0)stamina=Math.min(100,stamina+(fast?4:2));
    }
    // The caller applies motion and resolves a hit only on the active frame.
    boolean cycle(){
        if(windup>0||recovery>0||guard>0||evade>0||stagger>0)return false;
        style=Style.values()[(style.ordinal()+1)%Style.values().length];combo=0;return true;
    }
    int act(int keys,boolean fast){
        int edge=keys&~previous;previous=keys;
        if(stagger>0||critical()||style.ability(this)<.28f){windup=guard=0;return 0;}
        if((edge&Jeff.DODGE)!=0&&stamina>=22&&legs()>.44f&&evade==0&&windup==0){
            stamina-=22;evade=10;recovery=12;guard=0;return -1;
        }
        guard=(keys&Jeff.GUARD)!=0&&windup==0&&stamina>4&&grip()>.3f&&evade==0&&recovery==0?guard+1:0;
        if(windup>0){
            if(--windup>0)return 0;
            combo=heavy?0:(combo+1)%3;
            recovery=style.delay+(heavy?9:combo==0?4:0)+(fast?-3:1);
            return heavy?3:combo==0?2:1;
        }
        if(guard>0||recovery>0||evade>0)return 0;
        if((keys&(Jeff.ATTACK|Jeff.HEAVY))!=0){
            heavy=(keys&Jeff.HEAVY)!=0;
            int cost=style.cost+(heavy?13:0)+(int)((1-style.ability(this))*10);
            if(stamina<cost)return 0;
            stamina-=cost;windup=style.windup+(heavy?5:0)-(fast?2:0)+(int)((1-style.ability(this))*7);
        }
        return 0;
    }
    int window(){return Math.max(1,Math.round(style.parry*grip()*(stamina<25?.55f:1)));}
    int block(int impact){
        if(evade>4)return 0;
        if(guard==0)return impact;
        if(guard<=window()){recovery=0;stamina=Math.min(100,stamina+12);return 0;}
        stamina=Math.max(0,stamina-Math.round(impact/Math.max(.25f,grip())));
        if(stamina==0){stagger=15;guard=0;return impact;}
        return Math.max(1,Math.round(impact*(1-grip()*.75f)));
    }
    public NbtCompound save(){
        var t=new NbtCompound();
        t.putIntArray("Care",care);t.putIntArray("Scar",scar);t.putInt("Style",style.ordinal());
        t.putIntArray("Vitals",new int[]{blood,oxygen,brain,lungs,heart,missing,clot,age});
        t.putIntArray("Bruises",bruises);t.putIntArray("Cuts",cuts);t.putIntArray("Burns",burns);
        t.putIntArray("Trauma",injury);t.putInt("Breath",stamina);t.putInt("Delay",rest);t.putInt("Stun",stagger);t.putInt("Cooldown",recovery);return t;
    }
    static void copy(NbtCompound t,String key,int[] out){var a=t.getIntArray(key);if(a.length==6)System.arraycopy(a,0,out,0,6);}
    public void load(NbtCompound t){
        int[] a=t.getIntArray("Trauma");if(a.length!=6)return;
        copy(t,"Care",care);copy(t,"Scar",scar);style=Style.values()[MathHelper.clamp(t.getInt("Style"),0,Style.values().length-1)];
        int[] v=t.getIntArray("Vitals");
        if(v.length==8){
            blood=v[0];oxygen=v[1];brain=v[2];lungs=v[3];heart=v[4];missing=v[5];clot=v[6];age=v[7];
            copy(t,"Burns",burns);copy(t,"Bruises",bruises);copy(t,"Cuts",cuts);
        }
        System.arraycopy(a,0,injury,0,6);stamina=MathHelper.clamp(t.getInt("Breath"),0,100);rest=t.getInt("Delay");stagger=t.getInt("Stun");recovery=t.getInt("Cooldown");
    }
}
