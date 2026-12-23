package fairmont;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.*;
import static fairmont.Pockets.Prop;

/** The director owns the pickup. This is its view in the room and in Jeff's hand. */
final class Props {
    static ItemStack stack(Prop p){return Fixtures.props.get(p.id()).getDefaultStack();}
    static void draw(Prop prop,MatrixStack m,VertexConsumerProvider v,int light,float size){
        m.scale(size,size,size);
        var mc=MinecraftClient.getInstance();
        mc.getItemRenderer().renderItem(stack(prop),ModelTransformationMode.NONE,light,OverlayTexture.DEFAULT_UV,m,v,mc.world,0);
    }
    static Prop active(){
        var p=StoryHud.page;
        return p==null||p.held()<0?null:Prop.values()[p.held()];
    }
    static Style style(Jeff j){
        var mc=MinecraftClient.getInstance();
        if(j.look()<6||mc.getCameraEntity()!=j||CityClient.data==null)return Style.KNIFE;
        for(var s:Style.values())if(s.label.equals(CityClient.data.getString("Style")))return s;
        return Style.KNIFE;
    }
    static void hold(Jeff j,float t,MatrixStack m,VertexConsumerProvider v,int light,boolean first){
        var style=style(j);
        if(style==Style.SWORD||style==Style.AXE){
            m.push();
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-j.getYaw(t)));
            m.translate(.4,first?1.25:1.04,-.61);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-32-68*MathHelper.sin(j.getHandSwingProgress(t)*MathHelper.PI)));
            var mc=MinecraftClient.getInstance();
            var item=style==Style.SWORD?net.minecraft.item.Items.IRON_SWORD:net.minecraft.item.Items.IRON_AXE;
            mc.getItemRenderer().renderItem(item.getDefaultStack(),ModelTransformationMode.NONE,light,OverlayTexture.DEFAULT_UV,m,v,mc.world,0);
            m.pop();return;
        }
        var prop=active();
        if(prop==null||prop==Prop.BLADE)return;
        boolean big=prop==Prop.DESK||prop==Prop.CAKE_TRAY;
        m.push();
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-(first?j.getYaw(t):MathHelper.lerpAngleDegrees(t,j.prevBodyYaw,j.bodyYaw))));
        if(first)m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-MathHelper.clamp(j.getPitch(t),-50,60)*.36f));
        m.translate(big?0:.32,first?(big?.96:1.32):(big?.93:1.15),big?-.95:-.55);
        if(!big){m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(28));m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-25));}
        draw(prop,m,v,light,prop==Prop.DESK?1.5f:big?.82f:.43f);
        m.pop();
    }
    static void onSet(Jeff j,Vec3d camera,MatrixStack m,VertexConsumerProvider v){
        var page=StoryHud.page;
        if(page==null||page.reading())return;
        var scene=Script.scenes.get(page.id());
        var prop=page.lead()<0?Pockets.pickup(scene.id()):Prop.MAP;
        if(prop==null)return;
        BlockPos pos=page.lead()<0?scene.pos():Script.leads.get(scene.id()).get(page.lead()).pos();
        if(!pos.isWithinDistance(camera,24))return;
        double base=prop==Prop.DESK?.53:prop==Prop.RED_KEY?.23:.83;
        var world=j.getWorld();
        var shape=world.getBlockState(pos).getCollisionShape(world,pos);
        if(!shape.isEmpty())base+=Math.min(1,shape.getMax(Direction.Axis.Y));
        Vec3d at=Vec3d.ofBottomCenter(pos).add(0,base+.032*Math.sin(j.age*.1),0);
        if(at.distanceTo(camera)<.64)return;
        m.push();
        var delta=at.subtract(camera);
        m.translate(delta.x,delta.y,delta.z);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(prop==Prop.DESK?0:j.age*1.6f));
        draw(prop,m,v,0x00f000f0,prop==Prop.DESK?1.5f:prop==Prop.CAKE_TRAY?.8f:.46f);
        m.pop();
    }
}
