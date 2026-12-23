package fairmont;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.block.*;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.GameRules;
import net.minecraft.world.RaycastContext;

/** Additional perception and action on the server. Existing species goals still run. */
public final class Instinct {
    public interface Carrier { Instinct fairmont$mind(); }
    enum Habit { LOCAL, RANGER, HUNTER, HERD, PACK, SWARM, DIGGER, BUILDER, AQUATIC, FLIGHT, TRADER, STALKER, DEFENDER, FORAGER }
    public static Instinct of(MobEntity m){return ((Carrier)m).fairmont$mind();}
    final SimpleInventory bag=new SimpleInventory(4);
    String species;
    Habit habit;
    BlockPos door,obstacle,remember;
    long close,until;
    int effort,meal,rest;
    boolean issued;
    static Habit classify(String id,boolean animal,boolean hostile){
        return switch(id){
            case "resident","jeff"->Habit.LOCAL;
            case "skeleton","stray","pillager","illusioner","blaze","witch","ghast"->Habit.RANGER;
            case "wolf","fox","dolphin"->Habit.PACK;
            case "bee","endermite","silverfish","spider","cave_spider","slime","magma_cube"->Habit.SWARM;
            case "rabbit","pig","sniffer","hoglin","zoglin"->Habit.DIGGER;
            case "piglin","piglin_brute","zombified_piglin","zombie","husk","zombie_villager","drowned","vindicator","wither_skeleton"->Habit.BUILDER;
            case "cod","salmon","squid","glow_squid","pufferfish","tropical_fish","guardian","elder_guardian","turtle","axolotl","tadpole"->Habit.AQUATIC;
            case "bat","parrot","allay","phantom","vex","ender_dragon","wither"->Habit.FLIGHT;
            case "villager","wandering_trader","evoker"->Habit.TRADER;
            case "creeper","enderman","warden"->Habit.STALKER;
            case "iron_golem","snow_golem","ravager","goat","polar_bear","shulker"->Habit.DEFENDER;
            case "cat","ocelot","frog","panda"->Habit.FORAGER;
            default->animal?Habit.HERD:hostile?Habit.HUNTER:Habit.FORAGER;
        };
    }
    void identify(MobEntity m){
        species=Registries.ENTITY_TYPE.getId(m.getType()).getPath();
        habit=classify(species,m instanceof AnimalEntity,m instanceof HostileEntity);
        if(hands()&&m.getNavigation() instanceof MobNavigation nav)nav.setCanPathThroughDoors(true);
        if(!issued&&m instanceof Resident r&&!r.stage){
            Item supply=switch(r.role()){case 0->Items.BREAD;case 1->Items.STONE_AXE;case 4->Items.SHIELD;case 5->Items.PAPER;case 7->Items.BOOK;default->Items.APPLE;};
            bag.addStack(supply.getDefaultStack());
        }
        issued=true;
    }
    boolean hands(){return habit==Habit.LOCAL||habit==Habit.BUILDER||habit==Habit.TRADER||species.equals("pillager")||species.equals("skeleton")||species.equals("stray");}
    boolean food(MobEntity m,ItemStack s){
        if(m instanceof AnimalEntity a)return a.isBreedingItem(s);
        if(hands())return s.isFood()&&!s.isOf(Items.POISONOUS_POTATO)&&!s.isOf(Items.ROTTEN_FLESH);
        return switch(habit){
            case AQUATIC->s.isOf(Items.KELP)||s.isOf(Items.COD);
            case SWARM->s.isOf(Items.SUGAR)||s.isOf(Items.ROTTEN_FLESH);
            case FLIGHT->s.isOf(Items.SPIDER_EYE)||s.isOf(Items.WHEAT_SEEDS);
            default->s.isOf(Items.BEEF)||s.isOf(Items.CHICKEN);
        };
    }
    boolean useful(MobEntity m,ItemStack s){
        if(food(m,s))return true;
        if(!hands())return false;
        return s.getItem() instanceof ToolItem||s.getItem() instanceof ArmorItem||s.isOf(Items.DIRT)||s.isOf(Items.COBBLESTONE)||s.isOf(Items.SHIELD);
    }
    void gather(ServerWorld w,MobEntity m){
        if(!w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)||m.hasPassengers()||m instanceof TameableEntity t&&t.isSitting())return;
        var loose=w.getEntitiesByClass(ItemEntity.class,m.getBoundingBox().expand(4,1.6,4),
            i->i.getItemAge()>30&&!i.cannotPickup()&&i.getOwner()==null&&bag.canInsert(i.getStack())&&useful(m,i.getStack())&&m.canSee(i));
        if(loose.isEmpty())return;
        var item=loose.stream().min(Comparator.comparingDouble(m::squaredDistanceTo)).orElseThrow();
        if(m.squaredDistanceTo(item)>2.4){
            if(m.getTarget()==null&&m.getNavigation().isIdle())m.getNavigation().startMovingTo(item,.8);
            return;
        }
        var stack=item.getStack();
        var single=stack.copyWithCount(1);
        if(!bag.addStack(single).isEmpty())return;
        m.sendPickup(item,1);stack.decrement(1);
        if(stack.isEmpty())item.discard();else item.setStack(stack.copy());
    }
    void use(MobEntity m){
        for(int i=0;i<bag.size();i++){
            var s=bag.getStack(i);if(s.isEmpty())continue;
            if(food(m,s)&&meal==0&&m.getHealth()<m.getMaxHealth()){
                m.heal(s.isFood()?Math.max(1,s.getItem().getFoodComponent().getHunger()):2);s.decrement(1);meal=300;
                if(m instanceof AnimalEntity a)Anatomy.of(a,Night.of((ServerWorld)m.getWorld()).city).heal(5);
                m.playSound(net.minecraft.sound.SoundEvents.ENTITY_GENERIC_EAT,.37f,1.1f);return;
            }
            if(!hands())continue;
            if(s.isOf(Items.PAPER)&&m instanceof Resident r&&r.body.bleeding()>0){r.body.dress();s.decrement(1);return;}
            EquipmentSlot slot=s.getItem() instanceof ArmorItem armor?armor.getSlotType():s.getItem() instanceof ToolItem?EquipmentSlot.MAINHAND:s.isOf(Items.SHIELD)?EquipmentSlot.OFFHAND:null;
            if(slot!=null&&m.getEquippedStack(slot).isEmpty()){
                m.equipStack(slot,bag.removeStack(i,1));m.setEquipmentDropChance(slot,2);return;
            }
        }
    }
    void passage(ServerWorld w,MobEntity m,BlockPos goal){
        if(!hands()&&habit!=Habit.DIGGER&&habit!=Habit.SWARM)return;
        boolean grief=w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING);
        var p=m.getBlockPos();int dx=goal.getX()-p.getX(),dz=goal.getZ()-p.getZ();
        if(dx==0&&dz==0)return;
        var next=Math.abs(dx)>Math.abs(dz)?p.add(Integer.signum(dx),0,0):p.add(0,0,Integer.signum(dz));
        var state=w.getBlockState(next);
        if(hands()&&state.getBlock() instanceof DoorBlock d&&DoorBlock.canOpenByHand(state)&&!d.isOpen(state)&&door==null){
            d.setOpen(m,w,state,next,true);door=next;close=w.getTime()+48;m.swingHand(Hand.MAIN_HAND);return;
        }
        if(!grief||rest>0||!m.isOnGround()||m instanceof Resident||m instanceof Jeff)return;
        if(!Night.of(w).campaign&&habit==Habit.BUILDER&&state.isAir()&&w.isAir(next.down())&&w.isAir(next.down(2))&&w.isAir(next.up())&&m.getTarget()!=null){
            for(int i=0;i<bag.size();i++){
                var supply=bag.getStack(i);if(!supply.isOf(Items.DIRT)&&!supply.isOf(Items.COBBLESTONE))continue;
                var block=((BlockItem)supply.getItem()).getBlock();
                if(w.setBlockState(next.down(),block.getDefaultState())){supply.decrement(1);m.swingHand(Hand.MAIN_HAND);rest=45;}
                return;
            }
        }
        if(!m.horizontalCollision||state.isAir()||w.getBlockEntity(next)!=null||Night.of(w).campaign){effort=0;return;}
        var tool=m.getMainHandStack();
        boolean cut=state.isIn(BlockTags.LEAVES)||state.isOf(Blocks.COBWEB)||state.isOf(Blocks.SNOW);
        boolean earth=(habit==Habit.DIGGER||tool.getItem() instanceof ShovelItem)&&state.isOf(Blocks.DIRT);
        if(!cut&&!earth)return;
        if(!next.equals(obstacle)){obstacle=next;effort=0;}
        if(hands())m.swingHand(Hand.MAIN_HAND);
        if(++effort>= (tool.isSuitableFor(state)?2:5)){
            if(w.breakBlock(next,true,m)&&!tool.isEmpty())tool.damage(1,m,u->u.sendToolBreakStatus(Hand.MAIN_HAND));
            rest=80;effort=0;obstacle=null;
        }
    }
    /** A pathing request is only a preference. Panic, combat and species goals can interrupt it. */
    boolean special(ServerWorld w,MobEntity m,LivingEntity target){
        if(m instanceof TameableEntity tame&&tame.isSitting())return true;
        if(m.hasPassengers()||m.isLeashed())return true;
        var nav=m.getNavigation();
        if(target!=null&&target.isAlive()&&m.canSee(target)){
            double d=m.squaredDistanceTo(target);
            if(habit==Habit.RANGER&&d>36&&d<256&&m.getHealth()<m.getMaxHealth()*.52){
                // Cast from an adjacent walkable position to find actual cover.
                for(int k=0;k<7;k++){
                    var q=m.getBlockPos().add(w.random.nextInt(9)-4,0,w.random.nextInt(9)-4);
                    if(!w.isAir(q)||!w.isAir(q.up())||!w.getBlockState(q.down()).isSolidBlock(w,q.down()))continue;
                    var head=Vec3d.ofBottomCenter(q).add(0,m.getStandingEyeHeight(),0);
                    if(w.raycast(new RaycastContext(head,target.getEyePos(),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,m)).getType()==net.minecraft.util.hit.HitResult.Type.BLOCK&&nav.startMovingTo(q.getX()+.5,q.getY(),q.getZ()+.5,1.17))return true;
                }
            }
            if(species.equals("spider")||species.equals("cave_spider")){
                if(m.isOnGround()&&d>6&&d<18&&rest==0){
                    var leap=target.getPos().subtract(m.getPos()).normalize().multiply(.34);
                    m.addVelocity(leap.x,.31,leap.z);rest=75;return true;
                }
            }else if(species.equals("creeper")&&d<100&&d>16){
                var facing=target.getRotationVec(1);
                if(target.getRotationVec(1).dotProduct(m.getPos().subtract(target.getPos()).normalize())>.6){
                    var flank=target.getPos().subtract(facing.multiply(3)).add(facing.rotateY(1.57f).multiply(2));
                    return nav.startMovingTo(flank.x,target.getY(),flank.z,1.02);
                }
            }
            return false;
        }
        if(remember!=null||!nav.isIdle()||m instanceof Resident||m instanceof Jeff)return false;
        if(habit==Habit.AQUATIC&&!m.isTouchingWater()&&!(m instanceof TurtleEntity)){
            for(var pos:BlockPos.iterateOutwards(m.getBlockPos(),5,2,5)){
                if(!w.getFluidState(pos).isIn(net.minecraft.registry.tag.FluidTags.WATER))continue;
                var v=Vec3d.ofCenter(pos).subtract(m.getPos()).normalize().multiply(.18);
                if(m.isOnGround())m.addVelocity(v.x,.22,v.z);
                return true;
            }
        }
        if(m instanceof AnimalEntity a){
            if(a instanceof TameableEntity t&&t.isTamed())return false;
            boolean wild=habit==Habit.HERD||habit==Habit.DIGGER||species.equals("chicken");
            if(wild&&Night.of(w).campaign){
                // The animals can startle before the player notices a nearby disturbance.
                var body=w.getEntitiesByClass(Remains.class,m.getBoundingBox().expand(6),r->m.canSee(r)).stream().findFirst();
                if(body.isPresent()){
                    remember=body.get().getBlockPos();until=w.getTime()+110;
                    m.getLookControl().lookAt(body.get(),36,28);return false;
                }
            }
            if(wild&&m.age%3==0){
                for(var predator:w.getEntitiesByClass(MobEntity.class,m.getBoundingBox().expand(8),e->e!=m&&e.getTarget()==m&&m.canSee(e))){
                    remember=predator.getBlockPos();until=w.getTime()+100;return false;
                }
            }
            if((species.equals("cow")||species.equals("horse")||species.equals("sheep"))&&m.age%5==0&&!a.isBaby()){
                for(int k=0;k<6;k++){
                    var q=m.getBlockPos().add(w.random.nextInt(11)-5,0,w.random.nextInt(11)-5);
                    if(!w.getBlockState(q.down()).isOf(Blocks.GRASS_BLOCK)||!w.isAir(q))continue;
                    if(nav.startMovingTo(q.getX()+.5,q.getY(),q.getZ()+.5,.66))return true;
                }
            }
            if(species.equals("chicken")&&w.isNight()&&m.age%3==0){
                for(var q:BlockPos.iterateOutwards(m.getBlockPos(),4,1,4)){
                    if(w.getBlockState(q).isIn(BlockTags.FENCES)&&w.isAir(q.up())){
                        if(m.isOnGround()&&q.isWithinDistance(m.getPos(),2))m.addVelocity(0,.45,0);
                        return nav.startMovingTo(q.getX()+.5,q.getY()+1.5,q.getZ()+.5,.8);
                    }
                }
            }
        }
        return false;
    }
    void decide(ServerWorld w,MobEntity m){
        var foe=m.getTarget();var attacker=m.getAttacker();var nav=m.getNavigation();
        if(attacker!=null&&attacker.isAlive()&&m.canSee(attacker)&&m.squaredDistanceTo(attacker)<144){
            remember=attacker.getBlockPos();until=w.getTime()+100;
            if(habit==Habit.HERD||habit==Habit.PACK||habit==Habit.SWARM||habit==Habit.AQUATIC){
                for(var peer:w.getEntitiesByClass(MobEntity.class,m.getBoundingBox().expand(9),a->a!=m&&a.getType()==m.getType()&&m.canSee(a))){
                    var buddy=of(peer);buddy.remember=remember;buddy.until=until;
                }
            }
        }
        if(until<w.getTime())remember=null;
        if(m instanceof Resident||m instanceof Jeff)return;
        if(special(w,m,foe))return;
        if(foe!=null&&foe.isAlive()&&m.canSee(foe)){
            var diff=m.getPos().subtract(foe.getPos());double distance=diff.length();
            var side=diff.normalize().rotateY(m.getId()%2==0?1.57f:-1.57f);
            if(habit==Habit.RANGER&&distance<5){
                var retreat=m.getPos().add(diff.normalize().multiply(4)).add(side.multiply(2));
                nav.startMovingTo(retreat.x,retreat.y,retreat.z,1.16);
            }else if((habit==Habit.STALKER||habit==Habit.PACK||habit==Habit.HUNTER)&&distance>5&&distance<14){
                var flank=foe.getPos().add(side.multiply(3.2));nav.startMovingTo(flank.x,flank.y,flank.z,1.04);
            }else if(habit==Habit.DEFENDER&&distance<4)m.getLookControl().lookAt(foe,55,40);
            return;
        }
        if(remember!=null&&(m instanceof AnimalEntity||habit==Habit.AQUATIC||habit==Habit.TRADER)){
            var diff=m.getPos().subtract(Vec3d.ofCenter(remember));
            if(diff.length()<10){
                var escape=m.getPos().add(diff.normalize().multiply(6));
                nav.startMovingTo(escape.x,m.getY(),escape.z,1.26);
            }
            return;
        }
        if(!nav.isIdle()||foe!=null)return;
        if(m instanceof AnimalEntity a&&!(m instanceof TameableEntity tame&&tame.isTamed())){
            if(a.isBaby()||habit==Habit.HERD){
                var nearest=w.getEntitiesByClass(AnimalEntity.class,m.getBoundingBox().expand(13),b->!b.isBaby()&&b!=a&&b.getType()==a.getType()&&a.canSee(b))
                    .stream().min(Comparator.comparingDouble(a::squaredDistanceTo));
                if(nearest.isPresent()&&m.squaredDistanceTo(nearest.get())>36)nav.startMovingTo(nearest.get(),.89);
            }
            if(w.isRaining()&&w.isSkyVisible(m.getBlockPos())&&!m.isTouchingWater()){
                for(int k=0;k<6;k++){
                    var pos=m.getBlockPos().add(w.random.nextInt(15)-7,0,w.random.nextInt(15)-7);
                    if(!w.isSkyVisible(pos)&&w.isAir(pos)&&w.getBlockState(pos.down()).isSolidBlock(w,pos.down())){
                        nav.startMovingTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,1.04);break;
                    }
                }
            }
        }
    }
    public void update(MobEntity m){
        if(!(m.getWorld() instanceof ServerWorld w)||!w.getServer().isSingleplayer()||!m.isAlive()||m.isAiDisabled()||m.hasVehicle()||
            m instanceof Jeff j&&j.driver!=null||m instanceof Resident r&&r.stage)return;
        if(habit==null)identify(m);
        if(door!=null&&close<=w.getTime()&&w.isChunkLoaded(door)){
            var state=w.getBlockState(door);
            if(state.getBlock() instanceof DoorBlock d&&d.isOpen(state)&&!w.isReceivingRedstonePower(door)){
                if(!w.getOtherEntities(null,new Box(door).expand(.38,1,.38)).isEmpty()){close=w.getTime()+14;return;}
                d.setOpen(m,w,state,door,false);
            }
            door=null;
        }
        int tick=m.age+m.getId();
        if((tick&7)!=0)return;
        if(meal>0)meal-=Math.min(8,meal);if(rest>0)rest-=Math.min(8,rest);
        var goal=m.getNavigation().getTargetPos();
        if(m.getTarget()!=null&&m.canSee(m.getTarget()))goal=m.getTarget().getBlockPos();
        if(goal!=null)passage(w,m,goal);
        if(tick%32==0){
            if(w.getPlayers().stream().noneMatch(p->p.getCameraEntity().squaredDistanceTo(m)<4096)&&tick%128!=0)return;
            use(m);gather(w,m);decide(w,m);
        }
    }
    public void save(NbtCompound t){
        t.put("Bag",bag.toNbtList());t.putLong("Close",close);t.putLong("Until",until);t.putInt("Meal",meal);t.putBoolean("Issued",issued);
        if(door!=null)t.putLong("Door",door.asLong());if(remember!=null)t.putLong("Memory",remember.asLong());
    }
    public void load(NbtCompound t){
        bag.clear();bag.readNbtList(t.getList("Bag",10));issued=t.getBoolean("Issued");meal=t.getInt("Meal");
        if(t.contains("Door"))door=BlockPos.fromLong(t.getLong("Door"));close=t.getLong("Close");
        if(t.contains("Memory"))remember=BlockPos.fromLong(t.getLong("Memory"));until=t.getLong("Until");
    }
    static void drop(LivingEntity e,DamageSource src){
        if(e instanceof MobEntity m&&m.getWorld() instanceof ServerWorld w&&w.getGameRules().getBoolean(GameRules.DO_MOB_LOOT)){
            var bag=of(m).bag;for(int i=0;i<bag.size();i++)if(!bag.getStack(i).isEmpty())m.dropStack(bag.removeStack(i));
        }
    }
}
