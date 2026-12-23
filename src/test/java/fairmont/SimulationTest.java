package fairmont;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

class SimulationTest {
    static void run(Body body,int ticks,boolean regen){for(int i=0;i<ticks;i++)body.tick(regen);}
    @Test void minorBruisingFadesAndSevereBurnNeedsClinic(){
        var b=new Body();b.hit(3,8);assertEquals(1,b.marks()[3]);run(b,1900,false);assertEquals(0,b.injury[3]);
        b.wound(4,60,Body.Cause.BURN);assertEquals(3,b.required());assertEquals(3,b.marks()[4]);
        run(b,3000,false);b.dress();b.treat(2);assertEquals(60,b.injury[4]);
        b.treat(3);assertEquals(0,b.injury[4]);assertEquals(0,b.required());
    }
    @Test void medkitTreatsModerateDamageDressingControlsLoss(){
        var b=new Body();b.wound(2,50,Body.Cause.CUT);
        run(b,100,false);assertTrue(b.blood<100);assertEquals(2,b.required());
        b.dress();assertEquals(0,b.bleeding());assertEquals(2,b.required());
        b.treat(2);assertEquals(0,b.required());run(b,2000,false);assertEquals(0,b.injury[2]);
        b.wound(1,32,Body.Cause.IMPACT);assertEquals(1,b.required());b.dress();assertEquals(0,b.required());
    }
    @Test void permanentLossSurvivesClinicRestAndRestart(){
        var b=new Body();b.wound(2,65,Body.Cause.CUT);b.wound(2,42,Body.Cause.CUT);
        b.treat(3);b.stabilize(false);run(b,18000,false);
        var saved=new Body();saved.load(b.save());assertTrue(saved.lost(2));
        assertEquals(100,saved.injury[2]);assertEquals(4,saved.marks()[2]);assertTrue(saved.grip()<1);
        run(saved,600,true);assertFalse(saved.lost(2));assertEquals(0,saved.injury[2]);
    }
    @Test void metersAndCarePersistIndependentlyOfStamina(){
        var b=new Body();b.wound(1,75,Body.Cause.CRUSH);b.wound(4,25,Body.Cause.CUT);
        b.submerged=true;run(b,80,false);var c=new Body();c.load(b.save());
        assertTrue(c.lungs>0&&c.heart>0);assertEquals(b.blood,c.blood);assertTrue(c.blood<100);
        assertTrue(c.oxygen<100);assertEquals(3,c.required());
        c.submerged=true;run(c,200,false);assertTrue(c.critical());
    }
    @Test void strengthAffectsParryAndMoveTiming(){
        Body b=new Body();b.style=Style.SWORD;int good=b.window();
        b.hit(2,80);assertTrue(b.window()<good);b.stagger=0;b.guard=1;assertEquals(0,b.block(12));
        b.guard=20;assertTrue(b.block(12)>0);b.guard=0;b.stamina=100;
        b.act(Jeff.ATTACK,false);assertTrue(b.windup>Style.SWORD.windup);
        assertFalse(b.cycle());assertEquals(0,b.act(Jeff.GUARD,false));
        var a=new Body();a.style=Style.AXE;a.act(Jeff.HEAVY,false);
        assertTrue(a.windup>b.windup);int frames=a.windup;
        for(int i=0;i<frames-1;i++)assertEquals(0,a.act(0,false));
        assertEquals(3,a.act(0,false));assertTrue(a.recovery>0);
    }
    @Test void archiveDoesNotIdentifyUnknownUntilEvidenceArrives(){
        var p=new Dispatch();var spot=new BlockPos(3,64,2);
        var file=p.report(400,Dispatch.ASSAULT,-1,Dispatch.TIP,1,-1,spot,"Unknown");
        assertEquals(-1,file.subject);assertEquals(2,file.stage(4399));assertEquals(1,file.stage(4400));
        p.report(500,Dispatch.ASSAULT,1,Dispatch.VIDEO,-1,4,spot,"White hoodie");
        assertEquals(1,p.archive.size());assertEquals(1,file.subject);assertTrue(file.evidence().contains("FM-114"));
        var q=new Dispatch();q.load(p.save());assertNotNull(q.active(52499));assertNull(q.active(52500));
        assertEquals(1,q.archive.size());assertEquals(0,q.archive.get(0).stage(60000));
    }
    @Test void clockAndBodyExpiryAreIndependent(){
        var n=new Night();n.city.time=123400;
        var b=new NbtCompound();b.putLong("Expires",12500);n.city.own.held=b;n.city.own.paint=2;
        n.city.self.wound(3,100,Body.Cause.CRUSH);n.city.self.treat(3);
        var c=Night.read(n.writeNbt(new NbtCompound())).city;
        assertTrue(c.self.lost(3));assertNull(c.jeff.held);assertEquals(2,c.own.paint);
        c.own.tick(12499);assertNotNull(c.own.held);c.own.tick(12500);assertNull(c.own.held);
    }
    @Test void tractionBrakingReverseAndDamage(){
        var wet=new Transmission();var dry=new Transmission();
        for(int i=0;i<10;i++){wet.update(Jeff.FORWARD,true,false,1);dry.update(Jeff.FORWARD,false,false,1);}
        assertTrue(wet.speed<dry.speed);dry.shift(-1);dry.shift(-1);assertEquals(0,dry.gear);
        for(int i=0;i<20;i++)dry.update(Jeff.BACK,false,false,1);
        dry.shift(-1);dry.update(Jeff.FORWARD,false,false,1);assertTrue(dry.speed<0);
        dry.damage=100;dry.speed=0;dry.update(Jeff.FORWARD,false,false,1);assertEquals(0,dry.speed);
    }
    @Test void everyRequiredItemCanBeEquippedAfterReload(){
        for(int decision:new int[]{1,2}){
            Pockets p=new Pockets();
            for(var s:Script.scenes){
                var need=Pockets.required(s.id());
                if(need!=null){
                    assertTrue(p.has(need),s.id());
                    for(int i=0;i<=Pockets.Prop.values().length&&p.hand()!=need;i++)p.cycle();
                    assertEquals(need,p.hand(),s.id());
                }
                var get=Pockets.pickup(s.id());if(get!=null)p.add(get);
                p.complete(s.id(),decision);var n=new NbtCompound();p.write(n);p=new Pockets();p.read(n);
            }
        }
    }
}
