package fairmont;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;

class InstrumentTest {
    static int at(Liquid gauge,int x,int y){return gauge.pixels[Liquid.S*(y*Liquid.W+x)];}
    @Test void movingLevelsDriveSeparateGlassesAndTube(){
        var panel=new Liquid();
        panel.frame(0,100,100,100,0);
        int red=at(panel,27,24),blue=at(panel,79,24),filament=at(panel,82,52);
        assertTrue((red>>16)>(red&255));assertTrue((blue&255)>(blue>>16));
        int[] start=panel.pixels.clone();
        panel.frame(0,0,100,10,0);
        assertTrue((at(panel,27,24)>>16)<red>>16);assertEquals(blue,at(panel,79,24));
        assertTrue((at(panel,82,52)>>16)<(filament>>16));
        panel.frame(1,100,100,100,0);assertFalse(Arrays.equals(start,panel.pixels));
        panel.frame(0,100,0,100,0);assertTrue((at(panel,79,24)&255)<(blue&255));assertEquals(red,at(panel,27,24));
    }
    @Test void meniscusTracksLossSloshAndEmptyState(){
        var panel=new Liquid();
        for(int i=1;i<=100;i++){
            double surface=panel.top(6,1.3,i,0);
            assertTrue(surface<panel.top(6,1.3,i-1,0));assertTrue(surface<panel.top(6,1.3,i,.5));
        }
        for(int i=-18;i<=18;i++)assertTrue(panel.top(i,5,0,0)>18);
    }
}
