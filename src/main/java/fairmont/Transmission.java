package fairmont;
import net.minecraft.nbt.NbtCompound;
final class Transmission {
    int gear=1,damage,fuel=10000;
    double speed,turn,drift;
    void shift(int direction){int g=Math.min(5,Math.max(-1,gear+direction));if(Math.abs(speed)<.08||g*speed>=0)gear=g;}
    void update(int keys,boolean wet,boolean bike,float grip){
        double friction=wet?.54:1;
        double demand=((keys&Jeff.RIGHT)!=0?1:0)-((keys&Jeff.LEFT)!=0?1:0);
        turn+=(demand-turn)*(bike?.37:.22)*grip;
        boolean pedal=(keys&Jeff.FORWARD)!=0;
        boolean brake=(keys&Jeff.BACK)!=0,park=(keys&Jeff.JUMP)!=0;
        int g=Math.abs(gear);
        double cap=(bike?.083:.173)*(g+.85)*(1-damage*.006);
        if(pedal&&gear!=0&&damage<95&&fuel>0&&Math.abs(speed)<cap){
            speed+=Math.signum(gear)*(bike?.011:.021)*friction/(.8+g*.28);
            if(!bike)fuel--;
        }else if(Math.abs(speed)>cap&&gear!=0)speed*=.959;
        else speed*=.985;
        if(brake||park)speed=Math.copySign(Math.max(0,Math.abs(speed)-(park?.056:.038)*friction),speed);
        if(Math.abs(speed)<.005)speed=0;
        drift=drift*(1-.4*friction)+turn*speed*Math.abs(speed)*(park?.34:.044)/friction;
    }
    void save(NbtCompound t){t.putInt("Gear",gear);t.putInt("Damage",damage);t.putInt("Fuel",fuel);}
    void load(NbtCompound t){gear=t.getInt("Gear");damage=t.getInt("Damage");fuel=t.getInt("Fuel");}
}
