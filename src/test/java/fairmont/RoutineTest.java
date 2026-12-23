package fairmont;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class RoutineTest {
    @Test void aWarningChangesTheNextShiftToo(){
        assertEquals(Routine.WORK[0],Routine.schedule(0,11000,false));
        assertEquals(Routine.STOP,Routine.schedule(0,11000,true));
        assertEquals(Routine.FRONT[0],Routine.schedule(0,22000,true));
        assertEquals(Routine.STOP,Routine.schedule(0,35000,true));
    }
}
