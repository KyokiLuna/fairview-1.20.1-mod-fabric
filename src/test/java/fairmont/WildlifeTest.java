package fairmont;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WildlifeTest {
    @Test void distinctEcologiesAndFallbacks(){
        assertEquals(Instinct.Habit.RANGER,Instinct.classify("skeleton",false,true));
        assertEquals(Instinct.Habit.HERD,Instinct.classify("cow",true,false));
        assertEquals(Instinct.Habit.STALKER,Instinct.classify("creeper",false,true));
        assertEquals(Instinct.Habit.PACK,Instinct.classify("wolf",true,false));
        assertEquals(Instinct.Habit.BUILDER,Instinct.classify("zombie",false,true));
        assertEquals(Instinct.Habit.HUNTER,Instinct.classify("unknown",false,true));
    }
    @Test void armorToughnessAndProtectionAreNotCosmetic(){
        float bare=Armor.reduce(18,0,0,0);
        float plate=Armor.reduce(18,15,0,0);
        float tough=Armor.reduce(18,15,6,0);
        float magic=Armor.reduce(18,15,6,8);
        assertEquals(18,bare);assertTrue(plate<bare);assertTrue(tough<plate);assertTrue(magic<tough);
        assertEquals(Armor.reduce(18,15,6,20),Armor.reduce(18,15,6,60));
    }
}
