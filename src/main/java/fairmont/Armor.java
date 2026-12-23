package fairmont;

import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;

/** The injury system sees only the part of the blow that penetrates protection. */
final class Armor {
    static final EquipmentSlot[] SLOTS={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    static float reduce(float amount,int armor,float toughness,int protection){
        float after=armor>0?DamageUtil.getDamageLeft(amount,armor,toughness):amount;
        return protection>0?DamageUtil.getInflictedDamage(after,protection):after;
    }
    static float penetrating(LivingEntity a,DamageSource source,float amount){
        if(amount<=0||a.isInvulnerableTo(source))return 0;
        boolean physical=!source.isIn(DamageTypeTags.BYPASSES_ARMOR);
        boolean effects=!source.isIn(DamageTypeTags.BYPASSES_EFFECTS);
        int armor=physical?a.getArmor():0;
        int ench=effects&&!source.isIn(DamageTypeTags.BYPASSES_ENCHANTMENTS)?
            EnchantmentHelper.getProtectionAmount(a.getArmorItems(),source):0;
        float result=reduce(amount,armor,(float)a.getAttributeValue(EntityAttributes.GENERIC_ARMOR_TOUGHNESS),ench);
        var resistance=a.getStatusEffect(StatusEffects.RESISTANCE);
        if(effects&&resistance!=null&&!source.isIn(DamageTypeTags.BYPASSES_RESISTANCE))
            result*=Math.max(0,1-(resistance.getAmplifier()+1)*.2f);
        if(physical&&a instanceof ServerPlayerEntity p)
            p.getInventory().damageArmor(source,amount,new int[]{0,1,2,3});
        return result;
    }
    static void inspect(LivingEntity a,NbtCompound d){
        d.putInt("Armor",a.getArmor());
        d.putInt("Toughness",(int)a.getAttributeValue(EntityAttributes.GENERIC_ARMOR_TOUGHNESS));
        int enchanted=0;
        for(int i=0;i<4;i++){
            var s=a.getEquippedStack(SLOTS[i]);
            if(s.isEmpty())continue;
            if(s.hasEnchantments())enchanted++;
            String name=s.getName().getString();
            int wear=s.isDamageable()?100-s.getDamage()*100/s.getMaxDamage():100;
            d.putString("Armor"+i,name+(s.hasEnchantments()?"  *":""));d.putInt("Life"+i,wear);
        }
        d.putInt("Enchanted",enchanted);
    }
    static String swap(ServerPlayerEntity p,Jeff j,int i){
        var slot=SLOTS[i];
        var a=p.getEquippedStack(slot);var b=j.getEquippedStack(slot);
        if(EnchantmentHelper.hasBindingCurse(a)||EnchantmentHelper.hasBindingCurse(b))return "Cursed equipment is bound";
        if(a.isEmpty()&&b.isEmpty())return "Equip armor on your character first";
        p.equipStack(slot,b);j.equipStack(slot,a);
        return a.isEmpty()?"Returned to your character":"Equipped on Jeff";
    }
}
