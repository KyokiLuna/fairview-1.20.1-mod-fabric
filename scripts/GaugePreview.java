package fairmont;
import java.awt.*;
import java.awt.image.*;
import java.io.*;
import javax.imageio.ImageIO;

/** Standalone instrument bench. Drives the exact pixel routine with a scripted 10 second sweep. */
public final class GaugePreview {
    static double sweep(double t,double a,double b){
        double k=Math.max(0,Math.min(1,(t-a)/(b-a)));
        return k*k*(3-2*k);
    }
    public static void main(String[] args)throws Exception{
        var liquid=new Liquid();String root="src/main/resources/assets/fairmont/";
        var casework=ImageIO.read(new File(root+"textures/gui/reservoir.png"));
        var display=new BufferedImage(Liquid.W,Liquid.H,BufferedImage.TYPE_INT_ARGB);
        var image=new BufferedImage(800,450,BufferedImage.TYPE_3BYTE_BGR);
        var font=Font.createFont(Font.TRUETYPE_FONT,new File(root+"font/tape.ttf"));
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        try(var stream=new BufferedOutputStream(System.out)){
            for(int i=0;i<300;i++){
                double t=i/30.;
                double blood=100-61*(sweep(t,1,3.8)-sweep(t,7.3,9.7));
                double air=100-78*(sweep(t,3.5,6.1)-sweep(t,6.25,9));
                double energy=100-84*(sweep(t,.45,3.1)-sweep(t,3.35,5.6))-65*(sweep(t,5.85,6.9)-sweep(t,7.2,8.7));
                liquid.frame(t,blood,air,energy,.69*Math.sin(3*t)*Math.pow(Math.sin(.314*t),2));
                for(int q=0;q<liquid.pixels.length;q++)if(liquid.pixels[q]!=0)liquid.pixels[q]|=0xff000000;
                display.setRGB(0,0,Liquid.W,Liquid.H,liquid.pixels,0,Liquid.W);
                g.setPaint(new GradientPaint(0,0,new Color(36,30,32),0,450,new Color(10,10,14)));
                g.fillRect(0,0,800,450);
                g.setColor(new Color(0,0,0,25));
                for(int y=0;y<450;y+=4)g.drawLine(0,y,800,y);
                g.drawImage(display,70,33,660,384,null);g.drawImage(casework,70,33,null);
                g.setFont(font.deriveFont(32f));
                for(int k=0;k<2;k++){
                    String word=""+Math.round(k==0?blood:air);
                    g.setColor(k==0?new Color(0xffd6b0):new Color(0xc3faff));
                    g.drawString(word,70+(k==0?29:81)*6-g.getFontMetrics().stringWidth(word)/2,239);
                }
                if(i==149)ImageIO.write(image,"png",new File("build/gauges.png"));
                stream.write(((DataBufferByte)image.getRaster().getDataBuffer()).getData());
            }
        }
        g.dispose();
    }
}
