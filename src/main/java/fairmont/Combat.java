package fairmont;
import net.minecraft.entity.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.sound.*;

final class Combat {
    static void play(LivingEntity a,SoundEvent e){a.getWorld().playSound(null,a.getBlockPos(),e,SoundCategory.PLAYERS,.72f,1);}
    static int move(LivingEntity a,Body body,int keys,boolean fast){
        int strike=body.act(keys,fast);
        if(strike==-1){
            double side=(keys&Jeff.LEFT)!=0?90:(keys&Jeff.RIGHT)!=0?-90:180;
            var step=Vec3d.fromPolar(0,a.getYaw()+(float)side).multiply((fast?1.15:.72)*body.legs());
            a.addVelocity(step.x,.12,step.z);a.velocityModified=true;
            play(a,SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP);
        }else if(strike>0)a.swingHand(Hand.MAIN_HAND);
        return strike;
    }
    static void resolve(LivingEntity a,Body body,int attack,boolean armed){
        if(attack<=0)return;
        var w=(ServerWorld)a.getWorld();
        var style=body.style;double range=style.reach;
        var from=a.getEyePos();
        var ray=a.getRotationVec(1);var to=from.add(ray.multiply(range));
        LivingEntity best=null;double dist=range*range;
        Vec3d hit=null;
        for(var target:w.getEntitiesByClass(LivingEntity.class,a.getBoundingBox().expand(range),b->b!=a&&b.isAlive()&&!b.isSpectator()&&!(b instanceof Resident r&&r.stage))){
            var point=target.getBoundingBox().expand(.18).raycast(from,to);
            if(point.isPresent()&&a.canSee(target)&&from.squaredDistanceTo(point.get())<dist){
                hit=point.get();best=target;dist=from.squaredDistanceTo(hit);
            }
        }
        if(best==null){play(a,SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP);return;}
        var offset=hit.subtract(best.getPos());
        int zone=body.region(offset.y/best.getHeight(),offset.dotProduct(Vec3d.fromPolar(0,best.getYaw()+90))>0);
        int power=Math.max(2,Math.round(style.power*style.ability(body)*(armed?1.27f:1f)*(attack==3?1.8f:attack==2?1.3f:1f)));
        if(zone==0)power+=2;
        var held=a.getMainHandStack();
        boolean weapon=held.getItem() instanceof net.minecraft.item.SwordItem||held.getItem() instanceof net.minecraft.item.AxeItem;
        if(weapon)power+=Math.round(net.minecraft.enchantment.EnchantmentHelper.getAttackDamage(held,best.getGroup()));
        var src=a instanceof ServerPlayerEntity player?w.getDamageSources().playerAttack(player):w.getDamageSources().mobAttack(a);
        var victim=Anatomy.of(best,Night.of(w).city);
        victim.target=zone;victim.attack=style.edged()?Body.Cause.CUT:Body.Cause.IMPACT;
        try {
        best.timeUntilRegen=0;
        if(best.damage(src,power)){
            if(weapon){
                int fire=net.minecraft.enchantment.EnchantmentHelper.getFireAspect(a);
                if(fire>0)best.setOnFireFor(fire*4);
                held.damage(1,a,user->user.sendToolBreakStatus(Hand.MAIN_HAND));
            }
            best.takeKnockback(net.minecraft.enchantment.EnchantmentHelper.getKnockback(a)*.5+style.push*(attack==3?.85:.27),a.getX()-best.getX(),a.getZ()-best.getZ());
            play(a,style.edged()?Fairmont.SLASH:SoundEvents.ENTITY_PLAYER_ATTACK_STRONG);
        }
        } finally {victim.target=1;victim.attack=Body.Cause.IMPACT;}
        var n=Night.of(w);
        if(n.campaign)n.city.incident(w,a,2);
    }
}
