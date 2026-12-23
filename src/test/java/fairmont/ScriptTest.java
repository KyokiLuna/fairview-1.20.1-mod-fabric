package fairmont;
import org.junit.jupiter.api.Test;
import net.minecraft.nbt.NbtCompound;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

class ScriptTest {
    @Test void completeScriptResolves(){
        assertEquals(13,Script.scenes.stream().map(Script.Scene::chapter).distinct().count());
        assertEquals("drive",Script.scenes.get(0).id());
        assertEquals("coda",Script.scenes.get(Script.scenes.size()-1).id());
        for(var scene:Script.scenes){
            assertTrue(scene.action().matches("(|pair|hold|strike|quiet|listen|race|phone|beat[LR]+|fight[0-9]+|[?][^/]+/[^/]+)"),scene.id());
            assertFalse(scene.task().isBlank());
            for(var line:scene.lines()){
                assertTrue(line.contains(">"),scene.id());
                if(!line.startsWith("~"))continue;
                var terms=line.substring(1).split("~");
                assertEquals(3,terms.length,scene.id());
                if(!terms[0].equals("bond"))assertTrue(Script.index.get(terms[0])<=Script.index.get(scene.id()));
            }
        }
    }
    @Test void everySceneRestoresEvenInsideDialogue(){
        for(var sc:Script.scenes){
            var s=new Story();
            var n=new NbtCompound();n.putString("Beat",sc.id());n.putInt("Line",sc.lines().size()-1);
            n.putInt("Look",4);n.putInt("Bond",3);n.putBoolean("BuiltBeat",true);
            s.load(n);s.decisions.put("desk",2);
            var r=new Story();r.load(s.save());r.resume();
            assertSame(sc,r.scene());assertEquals(sc.lines().size()-1,r.line);
            assertTrue(r.applied);assertEquals(4,r.phase);assertEquals(3,r.trust);
            assertEquals(2,r.decisions.get("desk"));
        }
    }
    @Test void allInvestigationOrdersRoundTrip(){
        for(var entry:Script.leads.entrySet()){
            int count=entry.getValue().size();
            for(int first=0;first<count;first++){
                var n=new NbtCompound();n.putString("Beat",entry.getKey());
                Story story=new Story();story.load(n);story.selected=first;
                for(int i=0;i<count;i++){
                    assertTrue(story.searching());
                    assertEquals(entry.getValue().get((first+i)%count).pos(),story.goal());
                    story.examining=true;
                    var fresh=new Story();fresh.load(story.save());
                    assertTrue(fresh.examining);assertEquals(story.goal(),fresh.goal());
                    fresh.found|=1<<fresh.selected;fresh.examining=false;fresh.cycle();
                    story=fresh;
                }
                assertFalse(story.searching());
                assertEquals(story.scene().pos(),story.goal());
            }
        }
    }
    @Test void endingAndResidentsSurviveReload(){
        Night n=new Night();n.campaign=true;
        assertTrue(n.locked());
        n.locate(0,Routine.PHONE);n.story.finished=true;n.reports=1;n.injuries=4;
        for(int path=0;path<2;path++){
            for(int role:Afterhours.PATHS[path]){
                assertNotNull(Afterhours.talk(n,role,true));
                n=Night.read(n.writeNbt(new NbtCompound()));n.campaign=true;
                assertFalse(n.locked());
            }
            assertEquals(4,Afterhours.step(n.accounts,path));
        }
        assertEquals(Routine.PHONE,n.locations[0]);assertEquals(1,n.reports);assertEquals(4,n.injuries);
        assertTrue(Afterhours.talk(n,7,false).contains("register"));
        assertNotEquals(Routine.target(4,13000,false,0),Routine.target(4,13000,false,n.accounts));
        assertNotEquals(Routine.target(7,8000,false,0),Routine.target(7,8000,false,n.accounts));
    }
}
