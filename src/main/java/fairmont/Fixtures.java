package fairmont;

import java.io.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.BlockView;
import net.minecraft.sound.BlockSoundGroup;

final class Fixtures extends Block {
    static final Map<String,Fixtures> furniture=new HashMap<>();
    static final Map<String,Item> props=new HashMap<>();
    final String name;
    private final VoxelShape shape;
    private Fixtures(String id,int height,int glow){
        super(Settings.create().nonOpaque().strength(1.2f).sounds(BlockSoundGroup.WOOD).luminance(state->glow));
        name=id;shape=height==0?VoxelShapes.empty():Block.createCuboidShape(0,0,0,16,height,16);
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> b){b.add(Properties.HORIZONTAL_FACING);}
    @Override public VoxelShape getOutlineShape(BlockState s,BlockView w,BlockPos p,ShapeContext c){return shape.isEmpty()?VoxelShapes.fullCube():shape;}
    @Override public VoxelShape getCollisionShape(BlockState s,BlockView w,BlockPos p,ShapeContext c){return shape;}
    @Override public BlockState getPlacementState(ItemPlacementContext context){return getDefaultState().with(Properties.HORIZONTAL_FACING,context.getHorizontalPlayerFacing().getOpposite());}
    static BlockState oriented(String id,Direction side){
        return Objects.requireNonNull(furniture.get(id),id).getDefaultState().with(Properties.HORIZONTAL_FACING,side);
    }
    static void register(){
        try(var stream=new Scanner(Objects.requireNonNull(Fixtures.class.getResourceAsStream("/fixtures.txt")),"UTF-8")){
            while(stream.hasNext()){
                String key=stream.next();int h=stream.nextInt(),glow=stream.nextInt();
                if(stream.next().equals("item")){
                    props.put(key,Registry.register(Registries.ITEM,Fairmont.id(key),new Item(new Item.Settings().maxCount(1))));
                }else{
                    var block=Registry.register(Registries.BLOCK,Fairmont.id(key),new Fixtures(key,h,glow));
                    furniture.put(key,block);
                    Registry.register(Registries.ITEM,Fairmont.id(key),new BlockItem(block,new Item.Settings()));
                }
            }
        }
    }
}
