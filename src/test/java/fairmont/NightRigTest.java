package fairmont;
import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.util.*;
import java.util.stream.*;
import org.junit.jupiter.api.Test;

class NightRigTest {
    static int count(NightRig.Node n){return 1+n.children.stream().mapToInt(NightRigTest::count).sum();}
    @Test void shippedRigCanBeWalkedAndSampled() throws Exception {
        try(var reader=new InputStreamReader(Objects.requireNonNull(getClass().getResourceAsStream("/assets/fairmont/rig/night.bbmodel")))){
            var rig=new NightRig(reader);
            assertEquals(142,rig.byId.size());
            assertEquals(rig.byId.size(),count(rig.root));
            assertEquals(648,rig.byId.values().stream().mapToInt(n->n.polygons.size()).sum());
            var tracks=rig.byId.values().stream().flatMap(n->n.tracks.stream()).toList();
            assertEquals(8,tracks.size());
            assertEquals(58,tracks.stream().mapToInt(t->t.keys().size()).sum());
            for(var track:tracks)assertEquals(track.sample(0),track.sample(6));
            var face=rig.byId.values().stream().filter(n->n.name.equals("head")).findFirst().orElseThrow();
            assertTrue(face.tracks.get(0).sample(3.15f).y() < -20);
            assertTrue(rig.byId.values().stream().flatMap(n->n.polygons.stream()).allMatch(p->p.points().length==20));
        }
    }
}
