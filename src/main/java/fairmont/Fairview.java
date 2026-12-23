package fairmont;

import java.io.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.block.BlockState;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.chunk.FlatChunkGenerator;

/** The preset's single custom biome survives world creation, saves and relaunches. */
final class Fairview {
    static boolean chosen(ServerWorld world){
        var generator=world.getChunkManager().getChunkGenerator();
        return generator instanceof FlatChunkGenerator && generator.getBiomeSource().getBiomes()
            .stream().anyMatch(b->b.matchesId(Fairmont.id("fairview")));
    }

    static void build(ServerWorld world){
        try(var in=new DataInputStream(new GZIPInputStream(Fairview.class.getResourceAsStream("/fairview.bin.gz")))){
            var palette=new BlockState[in.readUnsignedShort()];
            for(int i=0;i<palette.length;i++)
                palette[i]=BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(),in.readUTF(),false).blockState();
            int count=in.readInt();
            for(int i=0;i<count;i++){
                var pos=new BlockPos(in.readShort(),in.readShort(),in.readShort());
                world.setBlockState(pos,palette[in.readUnsignedShort()],net.minecraft.block.Block.FORCE_STATE|net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
            world.setSpawnPos(new BlockPos(-69,64,-23),180);
            System.out.println("Fairview built "+count+" terrain blocks from town template");
        }catch(IOException|com.mojang.brigadier.exceptions.CommandSyntaxException e){
            throw new IllegalStateException("Cannot initialize Fairview town",e);
        }
    }
}
