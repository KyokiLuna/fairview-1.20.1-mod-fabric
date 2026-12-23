package fairmont;
import com.google.gson.Gson;
import java.io.*;
import java.util.*;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;

final class Figure extends EntityRenderer<Resident>{
    static final Identifier WHITE=new Identifier("minecraft","textures/misc/white.png");
    static final RenderLayer layer=RenderLayer.getEntityCutoutNoCull(WHITE);
    record Bone(String name,float[] pivot,float[][] boxes){}
    record Rig(float height,Bone[] bones){}
    static Rig[] rigs;
    static final int[][] FACES={{0,2,3,1,0,0,-1},{5,7,6,4,0,0,1},{4,6,2,0,-1,0,0},{1,3,7,5,1,0,0},{2,6,7,3,0,1,0},{4,0,1,5,0,-1,0}};
    static void box(MatrixStack m,VertexConsumer v,int l,int color,double x,double y,double z,double X,double Y,double Z){
        var e=m.peek();
        for(int[] f:FACES){
            float shade=f[5]<0?.66f:f[5]>0?1:f[4]==0?.94f:.83f;
            for(int i=0;i<4;i++){
                int c=f[i];
                v.vertex(e.getPositionMatrix(),(float)((c&1)==0?x:X),(float)((c&2)==0?y:Y),(float)((c&4)==0?z:Z))
                .color((color>>16&255)*shade/255f,(color>>8&255)*shade/255f,(color&255)*shade/255f,1f)
                .texture(.5f,.5f).overlay(OverlayTexture.DEFAULT_UV).light(l).normal(e.getNormalMatrix(),f[4],f[5],f[6]).next();
            }
        }
    }
    Figure(EntityRendererFactory.Context ctx){
        super(ctx);shadowRadius=.36f;
        try(var reader=new InputStreamReader(Objects.requireNonNull(getClass().getResourceAsStream("/actors.json")))){
            rigs=new Gson().fromJson(reader,Rig[].class);
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    @Override public Identifier getTexture(Resident r){return WHITE;}
    static void turn(MatrixStack m,Bone b,float x,float y,float z){
        var p=b.pivot;m.translate(p[0],p[1],p[2]);
        if(y!=0)m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(y));
        if(x!=0)m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(x));
        if(z!=0)m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(z));
        m.translate(-p[0],-p[1],-p[2]);
    }
    @Override public void render(Resident r,float yaw,float t,MatrixStack m,VertexConsumerProvider providers,int light){
        var rig=rigs[r.role()];var v=providers.getBuffer(layer);
        float size=rig.height/32f;float time=r.age+t+r.getId()*17;
        float body=MathHelper.lerpAngleDegrees(t,r.prevBodyYaw,r.bodyYaw);
        float glance=MathHelper.clamp(MathHelper.wrapDegrees(r.headYaw-body),-70,70);
        float gait=MathHelper.cos(r.limbAnimator.getPos(t)*.68f)*Math.min(1,r.limbAnimator.getSpeed(t));
        float swing=MathHelper.sin(r.getHandSwingProgress(t)*3.14159f);
        float breath=MathHelper.sin(time*.096f);
        boolean talk=StoryHud.page!=null&&StoryHud.page.words().startsWith(Resident.NAMES[r.role()]+">");
        m.push();m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-body));m.scale(size,size,size);
        boolean down=r.getPose()==net.minecraft.entity.EntityPose.SWIMMING;
        if(down){m.translate(0,4,0);m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-88));}
        boolean close=dispatcher.getSquaredDistanceToCamera(r)<25*25;
        for(int i=0;i<rig.bones.length;i++){
            var b=rig.bones[i];
            int zone=(b.name.startsWith("arm")||b.name.startsWith("elbow")?2:b.name.startsWith("leg")||b.name.startsWith("knee")?4:0)+(b.name.endsWith("left")?0:1);
            if(zone>=2&&(r.lost()&(1<<zone))!=0)continue;
            m.push();
            float sign=b.name.endsWith("left")?-1:1;
            if(i<7)turn(m,rig.bones[0],breath*1.15f-r.hurtTime*1.8f,-swing*18,0);
            if(i==1||i==2)turn(m,rig.bones[1],-r.getPitch(t)+(talk?MathHelper.sin(time*.32f)*4:0),-glance,breath*1.9f);
            if(i==2&&time%96<3){m.pop();continue;}
            if(b.name.startsWith("arm")||b.name.startsWith("elbow")){
                turn(m,rig.bones[i>=7?7:3],-sign*gait*30+(sign>0?swing*73:talk?15+breath*10:0),0,sign*(4+breath));
                if(b.name.startsWith("elbow"))turn(m,b,9+Math.abs(gait)*13+(r.role()==4?17:0)+(talk?22:0),-sign*8,0);
            }
            if(b.name.startsWith("leg")||b.name.startsWith("knee")){
                turn(m,rig.bones[i>=7?9:5],sign*gait*35,0,0);
                if(b.name.startsWith("knee"))turn(m,b,-Math.max(0,sign*gait)*24,0,0);
            }
            for(var a:b.boxes){
                if(!close&&(a[4]-a[1])*(a[5]-a[2])*(a[6]-a[3])<4)continue;
                box(m,v,light,(int)a[0],a[1],a[2],a[3],a[4],a[5],a[6]);
            }
            m.pop();
        }
        m.pop();
    }
}
