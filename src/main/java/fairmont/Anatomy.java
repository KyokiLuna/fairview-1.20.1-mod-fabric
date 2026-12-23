package fairmont;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/** Server-side bridge. The world owns the two playable histories separately. */
public final class Anatomy {
    public interface Host {Body fairmont$body();}
    static Body of(LivingEntity actor, City c){
        if(actor instanceof Jeff j)return j.body;
        if(actor instanceof Resident r)return r.body;
        if(actor instanceof AnimalEntity)return ((Host)actor).fairmont$body();
        return c.self;
    }
    static void wound(LivingEntity e,Body b,DamageSource s,int amount){
        int zone=b.target;
        var type=b.attack;
        if(s.isIn(DamageTypeTags.IS_FIRE))type=Body.Cause.BURN;
        if(s.isIn(DamageTypeTags.IS_FALL)){zone=e.age%2+4;type=Body.Cause.CRUSH;}
        if(s.isIn(DamageTypeTags.IS_PROJECTILE))type=Body.Cause.CUT;
        b.wound(zone,amount,type);
    }
    static boolean allow(LivingEntity e,DamageSource s,float amount){
        if(!(e.getWorld() instanceof ServerWorld w)||!w.getServer().isSingleplayer()||e.isSpectator()||!Night.of(w).campaign)return true;
        var c=Night.of(w).city;
        if(e instanceof ServerPlayerEntity p){
            if(p.isCreative()||c.self.critical())return true;
            boolean front=s.getAttacker() instanceof LivingEntity source&&p.getRotationVec(1).dotProduct(source.getPos().subtract(p.getPos()).normalize())>.15;
            int impact=Math.round(amount*4);
            if(front&&!s.isIn(DamageTypeTags.BYPASSES_SHIELD))impact=c.self.block(impact);
            boolean parry=impact==0;
            if(impact>0)impact=Math.round(Armor.penetrating(p,s,impact/4f)*4);
            if(impact>0)wound(e,c.self,s,impact);
            if(parry&&s.getAttacker() instanceof LivingEntity a&&c.self.guard>0){
                a.takeKnockback(.8,p.getX()-a.getX(),p.getZ()-a.getZ());
                if(a instanceof Jeff j)j.body.stagger=12;
            }
            return false;
        }
        if(e instanceof AnimalEntity animal){
            Body b=of(e,c);
            if(b.critical())return true;
            wound(e,b,s,Math.max(1,Math.round(Armor.penetrating(e,s,amount)*85/e.getMaxHealth())));
            if(!b.critical()){
                e.setHealth(Math.max(1,e.getMaxHealth()*(100-b.injury[b.worst()]*.8f)/100));
                if(s.getAttacker() instanceof LivingEntity a)e.setAttacker(a);
                return false;
            }
        }
        return true;
    }
    public static void animalTick(AnimalEntity a,Body b){
        if(!a.isAlive()||!(a.getWorld() instanceof ServerWorld w)||!Night.of(w).campaign)return;
        b.submerged=a.isSubmergedInWater();b.tick(false);
        if(b.critical()){a.damage(a.getDamageSources().generic(),1000);return;}
        if(b.legs()<.96&&a.age%10==0)
            a.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.SLOWNESS,15,b.legs()<.65?3:0,false,false,false));
    }
    static void death(LivingEntity e,DamageSource source){
        if(!(e.getWorld() instanceof ServerWorld w)||!Night.of(w).campaign||!w.getServer().isSingleplayer())return;
        var n=Night.of(w);
        if(e instanceof ServerPlayerEntity player&&!player.isSpectator()){
            Remains.create(w,e,n.city.self,-2);
        }else if(e instanceof Resident r&&!r.stage){
            n.city.deceased|=1<<r.role();n.injuries|=1<<r.role();n.markDirty();
            Remains.create(w,e,r.body,r.role());
        }else if(e instanceof AnimalEntity)Remains.create(w,e,of(e,n.city),-1);
    }
}
