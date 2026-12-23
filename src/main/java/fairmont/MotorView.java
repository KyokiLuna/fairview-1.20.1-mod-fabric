package fairmont;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import static fairmont.Figure.box;

final class MotorView extends EntityRenderer<Motor> {
    static final int[] PAINT={0x5e8091,0xb73730,0xe6d9c6,0x243050,0x37635a,0xb73828,0xf3ead5,0xc59b37,0x3c6679,0x944436,0xe0b041,0x267e86,0xe2d4c0,0x526d89,0x692c2c,0x535964,0x734b41,0xb28441,0x48604c,0x86463f};
    MotorView(EntityRendererFactory.Context ctx){super(ctx);shadowRadius=.9f;}
    public Identifier getTexture(Motor m){return Figure.WHITE;}
    @Override public void render(Motor car,float yaw,float delta,MatrixStack m,VertexConsumerProvider p,int l){
        var v=p.getBuffer(Figure.layer);
        m.push();m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-yaw));
        int body=PAINT[car.id()],tire=0x181924,chrome=0xaaaeb1,wind=0x273943;
        boolean narrow=car.narrow(),van=car.van();
        double z=narrow?.72:van?1.58:1.29,d=narrow?1:van?2.42:2;
        var mc=MinecraftClient.getInstance();
        boolean local=mc.getCameraEntity()!=null&&mc.getCameraEntity().getVehicle()==car;
        boolean cockpit=local&&mc.options.getPerspective().isFirstPerson();
        if(!narrow){
            box(m,v,l,tire,-.89,.25,-d,.89,.53,d);
            box(m,v,l,body,-.97,.49,-d,.97,.94,d);
            box(m,v,l,chrome,-.94,.39,-d-.06,.94,.5,-d);
            box(m,v,l,tire,-.49,.55,-d-.03,.49,.78,-d);
            for(int i=-3;i<=3;i++)box(m,v,l,chrome,i*.115,.55,-d-.05,i*.115+.03,.78,-d);
            if(!cockpit){
                box(m,v,l,wind,-.86,.94,-1,.86,1.46,1.21);
                box(m,v,l,body,-.87,1.46,-.92,.87,1.56,1.2);
                if(van){
                    box(m,v,l,body,-.96,.89,.1,.96,2.29,d);
                    box(m,v,l,car.id()==6?0xaf2d27:0xb77c39,-.98,1.32,.1,.98,1.57,d+.01);
                    if(car.id()==13||car.id()==7)box(m,v,l,wind,-.98,1.6,.2,.98,2,d+.02);
                }
            }else{
                box(m,v,l,tire,-.89,.89,-1.03,.89,1.12,-.72);
                box(m,v,l,0x60827a,-.37,1.12,-.9,.37,1.16,-.73);
            }
            for(int s:new int[]{-1,1}){
                double x=.865*s;
                box(m,v,l,body,x-.05,.9,-.06,x+.05,1.47,.09);
                box(m,v,l,chrome,x-.085,.94,-.94,x+.085,1,-.73);
                box(m,v,0xf000f0,0xffe6aa,.73*s-.17,.58,-d-.04,.73*s+.17,.84,-d);
                box(m,v,0xf000f0,0xb5342e,.73*s-.17,.56,d,.73*s+.17,.86,d+.04);
                if(car.id()==3||car.id()==6)
                    box(m,v,(car.age/8%2==0)==(s==1)?0xf000f0:l,s==1?0xd32925:0x356de0,s*.31-.3,1.56,-.26,s*.31+.3,1.72,.01);
            }
        }else{
            box(m,v,l,body,-.065,.42,-.81,.065,.54,.75);
            box(m,v,l,body,-.075,.5,.25,.075,.91,.4);
            box(m,v,l,tire,-.18,.86,.06,.18,.97,.51);
            box(m,v,l,chrome,-.06,.35,-.79,.06,1.22,-.66);
            box(m,v,l,tire,-.43,1.14,-.81,.43,1.22,-.68);
            if(!car.bike())box(m,v,l,body,-.28,.39,-.63,.28,.94,.04);
        }
        if(!cockpit)for(int a:new int[]{-1,1})for(int b=0;b<(narrow?1:2);b++){
            double x=narrow?0:b==0?.88:-.88,r=narrow?.09:.16;
            m.push();m.translate(x,.35,z*a);
            for(int k=0;k<6;k++){
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(30));
                if(narrow){
                    box(m,v,l,tire,-r,.275,-.10,r,.36,.1);
                    box(m,v,l,tire,-r,-.36,-.1,r,-.275,.1);
                    box(m,v,l,chrome,-.018,-.29,-.014,.018,.29,.014);
                }else{
                    box(m,v,l,tire,-r,-.35,-.1,r,.35,.1);
                    box(m,v,l,chrome,-r-.01,-.19,-.06,r+.01,.19,.06);
                }
            }
            m.pop();
        }
        m.pop();
    }
}
