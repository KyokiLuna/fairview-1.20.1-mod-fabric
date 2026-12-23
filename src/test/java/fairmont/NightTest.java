package fairmont;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;

class NightTest {
    @Test void savedHandoffHasOneOwnerAndOriginalCoordinates(){
        Night before=new Night();
        before.jeff=UUID.randomUUID();before.owner=UUID.randomUUID();
        before.last=new BlockPos(-80,64,-18);
        before.home=new Vec3d(-63.27,66,-7.4);
        before.mode=GameMode.SURVIVAL; before.pitch=36;before.yaw=-175;
        before.requested=true;
        Night after=Night.read(before.writeNbt(new NbtCompound()));
        assertEquals(before.jeff,after.jeff);
        assertEquals(before.last,after.last);
        assertEquals(before.owner,after.owner);
        assertEquals(before.home,after.home);
        assertEquals(before.yaw,after.yaw);
        assertEquals(before.pitch,after.pitch);
        assertEquals(before.mode,after.mode);
        assertFalse(after.requested);
        after.owner=null;
        var free=Night.read(after.writeNbt(new NbtCompound()));
        assertEquals(after.jeff,free.jeff);
        assertNull(free.owner);
        assertNull(free.home);
    }
}
