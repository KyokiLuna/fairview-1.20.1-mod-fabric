package fairmont;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import com.mojang.blaze3d.systems.RenderSystem;

/** One full resolution pass, optional at runtime. */
public final class Grade {
    static boolean enabled=true;
    static int width,height;
    static String mode="";
    static PostEffectProcessor fx;
    static void close(){
        if(fx!=null)fx.close();
        fx=null;
    }
    public static void render(float delta){
        var mc=MinecraftClient.getInstance();
        if(!enabled||!CityClient.active()||mc.world==null||mc.options.hudHidden)return;
        var fb=mc.getFramebuffer();
        String next=mc.world.isRaining()?"rain":mc.world.isNight()?"night":"day";
        try{
            if(fx==null||!mode.equals(next)){
                close();
                fx=new PostEffectProcessor(mc.getTextureManager(),mc.getResourceManager(),fb,Fairmont.id("shaders/post/"+next+".json"));
                mode=next;width=0;
            }
            if(width!=fb.textureWidth||height!=fb.textureHeight){
                width=fb.textureWidth;height=fb.textureHeight;
                fx.setupDimensions(width,height);
            }
            RenderSystem.disableBlend();RenderSystem.disableDepthTest();
            fx.render(delta);
        }catch(Exception err){
            enabled=false;close();org.slf4j.LoggerFactory.getLogger("Fairmont").warn("Film grade disabled",err);
        }finally{fb.beginWrite(true);RenderSystem.enableDepthTest();}
    }
}
