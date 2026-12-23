package fairmont;

import com.google.gson.JsonParser;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import java.io.*;
import javax.imageio.ImageIO;
import java.util.zip.GZIPInputStream;
import static org.junit.jupiter.api.Assertions.*;

class FieldTest {
    InputStream resource(String name){
        var in=getClass().getResourceAsStream("/"+name);
        assertNotNull(in,name);
        return in;
    }
    @Test void presetMarksOnlyTheCampaignGenerator() throws Exception{
        try(var reader=new InputStreamReader(resource("data/fairmont/worldgen/world_preset/fairview.json"))){
            var settings=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("dimensions")
                .getAsJsonObject("minecraft:overworld").getAsJsonObject("generator").getAsJsonObject("settings");
            assertEquals("fairmont:fairview",settings.get("biome").getAsString());
            int height=-64;
            for(var layer:settings.getAsJsonArray("layers"))height+=layer.getAsJsonObject().get("height").getAsInt();
            assertEquals(64,height);
        }
        try(var in=new DataInputStream(new GZIPInputStream(resource("fairview.bin.gz")))){
            int palette=in.readUnsignedShort();
            for(int i=0;i<palette;i++)assertFalse(in.readUTF().contains("command_block"));
            int blocks=in.readInt();
            assertTrue(blocks>100000);
            for(int i=0;i<blocks;i++){
                int x=in.readShort(),y=in.readShort(),z=in.readShort(),id=in.readUnsignedShort();
                assertTrue(x>=-128&&x<128&&z>=-112&&z<112&&y>=62&&y<=319&&id<palette);
            }
            assertEquals(-1,in.read());
        }
    }
    @Test void chartCanBeRemovedWhenTurningThePage() throws Exception{
        for(var name:new String[]{"book","faceplate","caretag","summary","journal","notes","boundkey","bag","arrival","beacon","heading"}){
            try(var input=resource("assets/fairmont/textures/field/"+name+".png")){
                var img=ImageIO.read(input);
                assertNotNull(img);
                if(name.equals("book")){
                    int pixel=img.getRGB(152*4,52*4);
                    assertTrue(((pixel>>16)&255)>150,"Other pages need bare paper");
                }
            }
        }
    }
    @Test void mapMergesClosePointsAndDistinguishesFloors(){
        var start=new BlockPos(-69,64,-23);
        assertTrue(Journal.close(start,start.north(3)));
        assertFalse(Journal.close(start,Routine.STOP));
        assertEquals("Woods house",Journal.area(start));
        assertEquals("Upstairs",Journal.bearing(start,start.up(6)));
        assertEquals("E 20 m",Journal.bearing(start,start.east(20)));
    }
}
