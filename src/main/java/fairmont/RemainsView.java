package fairmont;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Quaternionf;
import static fairmont.Figure.box;

final class RemainsView extends EntityRenderer<Remains>{
    RemainsView(EntityRendererFactory.Context c){super(c);shadowRadius=.42f;}
    public Identifier getTexture(Remains r){return Figure.WHITE;}
    public void render(Remains r,float yaw,float t,MatrixStack m,VertexConsumerProvider p,int l){
        if(r.points[0]==null)return;
        var v=p.getBuffer(Figure.layer);
        var state=r.info();int role=state.getInt("Role");
        boolean animal=role==-1;
        var rig=role>=0?Figure.rigs[role]:null;
        double scale=state.getFloat("Scale");
        for(int i=1;i<r.points.length;i++){
            int zone=Remains.ZONE[i];
            if((state.getInt("Missing")&(1<<zone))!=0)continue;
            var a=r.points[Remains.PARENT[i]];var b=r.points[i];var d=b.subtract(a);double len=d.length();
            if(len<.001)continue;
            m.push();m.translate(a.x,a.y,a.z);
            m.multiply(new Quaternionf().rotationTo(0,1,0,(float)(d.x/len),(float)(d.y/len),(float)(d.z/len)));
            double w=(i==1?.225:i==2?.185:.083)*scale;
            int color=animal?(state.getString("Species").contains("sheep")?0xd8d8ce:0x825847):
                zone==0||i==5||i==8?0xc18b74:zone>=4?0x302f38:rig==null?0x4c6978:(int)rig.bones()[0].boxes()[0][0];
            box(m,v,l,color,-w,-.03,-w*.74,w,len+.03,w*.74);
            if(i==2)box(m,v,l,animal?0x50342b:0x332428,-w-.01,len*.7,-w*.8,w+.01,len+.06,w*.8);
            if(i==11||i==14)box(m,v,l,0x221e23,-w,len-.06,-w,w,len+.035,w);
            m.pop();
        }
    }
}
