package fairmont;

import com.google.gson.*;
import java.util.*;
import java.io.Reader;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Reader for the cube, per-face UV and linear keyframe subset used by the bundled Blockbench 5 rig. */
final class NightRig {
    record V(float x,float y,float z) {
        static final V ZERO=new V(0,0,0);
        static V read(JsonElement obj){
            if(obj==null)return ZERO;
            if(obj.isJsonArray()){
                var a=obj.getAsJsonArray();return new V(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat());
            }
            var v=obj.getAsJsonObject();return new V(v.get("x").getAsFloat(),v.get("y").getAsFloat(),v.get("z").getAsFloat());
        }
        V add(float a,float b,float c){return new V(x+a,y+b,z+c);}
        V lerp(V to,float t){return add(t*(to.x-x),t*(to.y-y),t*(to.z-z));}
    }
    record Key(float time,V value){}
    record Track(boolean translate,List<Key> keys) {
        V sample(float t){
            if(keys.isEmpty())return V.ZERO;
            Key before=keys.get(0);
            for(int i=1;i<keys.size();i++){
                Key k=keys.get(i);
                if(k.time>=t)return before.value.lerp(k.value,Math.max(0,(t-before.time)/(k.time-before.time)));
                before=k;
            }
            return before.value;
        }
    }
    record Polygon(float[] points,int nx,int ny,int nz){
        void draw(MatrixStack.Entry mat,VertexConsumer vc,int light){
            for(int v=0;v<20;v+=5)
                vc.vertex(mat.getPositionMatrix(),points[v],points[v+1],points[v+2]).color(255,255,255,255)
                    .texture(points[v+3],points[v+4]).overlay(OverlayTexture.DEFAULT_UV).light(light)
                    .normal(mat.getNormalMatrix(),nx,ny,nz).next();
        }
    }
    record Pose(float time,float step,float amount,float attack,float lean,float yaw,float pitch,boolean guard,boolean local,boolean knife){}
    static final class Node {
        final String name;
        final V pivot,base;
        final List<Node> children=new ArrayList<>();
        final List<Polygon> polygons=new ArrayList<>();
        final List<Track> tracks=new ArrayList<>();
        Node(JsonObject object){
            name=object.get("name").getAsString();
            pivot=V.read(object.get("origin"));base=V.read(object.get("rotation"));
            if(object.has("faces")){
                var faces=object.getAsJsonObject("faces");
                V a=V.read(object.get("from")),b=V.read(object.get("to"));
                // Corner bits select the larger x, y and z component, respectively.
                face(faces,"north",a,b,0,0,-1,3,2,0,1);
                face(faces,"south",a,b,0,0,1,6,7,5,4);
                face(faces,"east",a,b,1,0,0,7,3,1,5);
                face(faces,"west",a,b,-1,0,0,2,6,4,0);
                face(faces,"up",a,b,0,1,0,2,3,7,6);
                face(faces,"down",a,b,0,-1,0,4,5,1,0);
            }
        }
        void face(JsonObject f,String dir,V a,V b,int x,int y,int z,int... corners){
            var uv=f.getAsJsonObject(dir).getAsJsonArray("uv");
            float[] points=new float[20];
            for(int i=0;i<4;i++){
                int c=corners[i],o=i*5;
                points[o]=(c&1)==0?a.x:b.x;
                points[o+1]=(c&2)==0?a.y:b.y;
                points[o+2]=(c&4)==0?a.z:b.z;
                points[o+3]=uv.get(i==1||i==2?2:0).getAsFloat()/256;
                points[o+4]=uv.get(i>=2?3:1).getAsFloat()/256;
            }
            polygons.add(new Polygon(points,x,y,z));
        }
        void draw(Pose p,MatrixStack m,VertexConsumer vc,int light){
            if(!p.knife&&name.equals("knife"))return;
            if(p.local&&(name.equals("neck")||name.equals("hood")))return;
            V angle=base,offset=V.ZERO;
            for(Track track:tracks){
                V v=track.sample(p.time);
                if(track.translate)offset=v;
                else angle=angle.add(v.x*p.lean,v.y*p.lean,v.z*p.lean);
            }
            float s=p.step;
            float carry=p.local?MathHelper.clamp(1-p.pitch/84f,.15f,1.1f):0;
            angle=switch(name){
                case "head" ->angle.add(-p.pitch,-p.yaw,0);
                case "arm_right" ->angle.add(-s*.68f+76*p.attack+41*carry,-26*p.attack,15*p.attack);
                case "arm_left" ->angle.add(s*.68f+(p.guard?60:32*carry),0,p.guard?-18:0);
                case "forearm_right" ->angle.add(59*carry-36*p.attack,0,-5*carry);
                case "wrist_right" ->angle.add(-20*carry-46*p.attack,5*carry,0);
                case "forearm_left" ->angle.add(p.guard?46:49*carry,0,p.guard?-29:0);
                case "thigh_left" ->angle.add(-s,0,0);
                case "thigh_right" ->angle.add(s,0,0);
                case "shin_left" ->angle.add(-Math.max(s,0)*.64f,0,0);
                case "shin_right" ->angle.add(Math.min(s,0)*.64f,0,0);
                default->angle;
            };
            boolean change=!angle.equals(V.ZERO)||!offset.equals(V.ZERO);
            if(change){
                m.push();m.translate(pivot.x+offset.x,pivot.y+offset.y,pivot.z+offset.z);
                if(angle.z!=0)m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle.z));
                if(angle.y!=0)m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angle.y));
                if(angle.x!=0)m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(angle.x));
                m.translate(-pivot.x,-pivot.y,-pivot.z);
            }
            for(var poly:polygons)poly.draw(m.peek(),vc,light);
            for(var node:children)node.draw(p,m,vc,light);
            if(change)m.pop();
        }
    }
    final Map<String,Node> byId=new HashMap<>();
    final Node root;
    NightRig(Reader file){
        var model=JsonParser.parseReader(file).getAsJsonObject();
        for(String section:List.of("groups","elements"))for(var entry:model.getAsJsonArray(section)){
            var obj=entry.getAsJsonObject();
            byId.put(obj.get("uuid").getAsString(),new Node(obj));
        }
        root=link(model.getAsJsonArray("outliner").get(0));
        for(var entry:model.getAsJsonArray("animations").get(0).getAsJsonObject().getAsJsonObject("animators").entrySet()){
            var obj=entry.getValue().getAsJsonObject();
            if(!obj.has("keyframes"))continue;
            var tracks=new HashMap<String,List<Key>>();
            for(var k:obj.getAsJsonArray("keyframes")){
                var key=k.getAsJsonObject();
                tracks.computeIfAbsent(key.get("channel").getAsString(),c->new ArrayList<>())
                    .add(new Key(key.get("time").getAsFloat(),V.read(key.getAsJsonArray("data_points").get(0))));
            }
            tracks.forEach((channel,frames)->{
                frames.sort(Comparator.comparingDouble(Key::time));
                byId.get(entry.getKey()).tracks.add(new Track(channel.equals("position"),frames));
            });
        }
    }
    Node link(JsonElement item){
        if(item.isJsonPrimitive())return Objects.requireNonNull(byId.get(item.getAsString()));
        var n=item.getAsJsonObject();
        Node node=byId.get(n.get("uuid").getAsString());
        for(JsonElement child:n.getAsJsonArray("children"))node.children.add(link(child));
        return node;
    }
    void draw(Jeff j,float delta,MatrixStack m,VertexConsumer vc,int light,boolean first){
        float speed=Math.min(1,j.limbAnimator.getSpeed(delta));
        float walk=MathHelper.cos(j.limbAnimator.getPos(delta)*.68f)*speed*38;
        float attack=MathHelper.sin(j.getHandSwingProgress(delta)*MathHelper.PI);
        float facing=MathHelper.lerpAngleDegrees(delta,j.prevBodyYaw,j.bodyYaw);
        float yaw=MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(delta,j.prevHeadYaw,j.headYaw)-facing);
        m.push();
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-(first?j.getYaw(delta):facing)));
        m.scale(.058f,.058f,.058f);
        if(j.down()>0||j.getPose()==net.minecraft.entity.EntityPose.SWIMMING){m.translate(0,4,0);m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(89));}
        else if(first)m.translate(0,0,3.7f);
        root.draw(new Pose(((j.age+delta)%120)/20,walk,speed,attack,1-speed,yaw,j.getPitch(delta),j.guarding(),first,j.look()>=5&&Props.style(j)==Style.KNIFE),m,vc,light);
        m.pop();
    }
}
