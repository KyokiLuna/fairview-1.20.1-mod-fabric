package fairmont;

/** Shared between the live display and the instrument bench. Packed RGB, no game dependencies. */
final class Liquid {
    static final int S=4,W=110*S,H=64*S;
    final int[] pixels=new int[W*H];
    static int rgb(double r,double g,double b){
        return ((int)Math.min(255,Math.max(0,r))<<16)|((int)Math.min(255,Math.max(0,g))<<8)|(int)Math.min(255,Math.max(0,b));
    }
    void frame(double time,double blood,double air,double stamina,double slosh){
        vessel(29,time,blood,slosh,false);vessel(81,time+2,air,slosh,true);
        for(int x=16*S;x<94*S;x++){
            double u=(x/(double)S-17)/76;
            double wave=Math.sin(21*u+time*6)*.47+Math.sin(93*u-time*14)*.27+Math.sin(251*u+time*21)*.13;
            double charge=Math.min(1,Math.max(0,(stamina/100-u)*85));
            double pulse=.91+.07*Math.sin(time*11)+.02*Math.sin(time*29);
            if(stamina<24)pulse*=.54+.44*Math.cos(time*9);
            for(int y=48*S;y<57*S;y++){
                double a=y/(double)S-52.5;
                double k=charge*pulse/(.53+Math.abs(a-wave)*1.95);
                double b=(x%12==0||x%12==1)?.12:0;
                pixels[y*W+x]=rgb(22+335*k+b*225,15+172*k+b*107,14+65*k*k+b*60);
            }
        }
    }
    double top(double x,double t,double level,double slosh){
        return level<=0?19:16.8-level*.308+Math.sin(x*.23+t*2.4)*.62+Math.cos(x*.49-t*1.83)*.31
            +slosh*x*.13-Math.pow(x/18,6)*1.3;
    }
    void vessel(int cx,double t,double level,double slosh,boolean air){
        for(int col=-18*S;col<=18*S;col++){
            double x=col/(double)S;
            double surface=top(x,t,level,slosh);
            for(int row=-18*S;row<=18*S;row++){
                double y=row/(double)S;
                double rr=(x*x+y*y)/324;
                if(rr>1)continue;
                double depth=y-surface;
                double shade=(1-rr*.57)*(1-y*.016);
                double rim=Math.max(0,1-Math.abs(depth)*1.24);
                double light=1/(1+(depth-1)*(depth-1)*.15);
                double flux=1.0+.035*Math.sin(t*3+x*.3)+.021*Math.sin(t*5+y*.61);
                int v;
                if(depth<0)v=air?rgb(9+rim*40,16+light*41+rim*80,24+light*74+rim*93):
                    rgb(25+light*61+rim*84,10+rim*37,16+rim*31);
                else if(air)v=rgb(8+shade*23+light*34+rim*109,(156+light*64)*shade*flux+rim*126,62+188*shade+light*48+rim*148);
                else v=rgb((180+light*63)*shade*flux+27+rim*92,6+shade*7+light*21+rim*102,17+shade*11+rim*77);
                pixels[(row+24*S)*W+cx*S+col]=v;
            }
        }
        for(int i=0;i<13;i++){
            double phase=(t*(.29+i*.017)+i*.3281)%1;
            double x=Math.sin(i*96.51)*13.5+Math.sin(i*.77+t*4+phase*3)*.74;
            double surface=top(x,t,level,slosh);
            double y=Math.sqrt(300-x*x)*(1-phase)+surface*phase;
            double r=(.36+.27*(i%4))*(.6+phase*.55);
            if(y-r<surface||x*x+y*y>275)continue;
            for(int a=-6;a<=6;a++)for(int b=-6;b<=6;b++){
                double d=(a*a+b*b)/(16*r*r);
                if(d>1)continue;
                int v=air?0x0974b1:0x6a0c19;
                if(d>.48)v=air?0x76e5ff:0xfa5854;
                if(a<0&&b<0&&d>.24)v=air?0xdaffff:0xffb2a1;
                pixels[((int)((24+y)*S)+b)*W+(int)((cx+x)*S)+a]=v;
            }
        }
    }
}
