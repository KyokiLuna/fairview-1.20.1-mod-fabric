package fairmont;
import net.minecraft.nbt.NbtCompound;
import java.util.Locale;

/** Campaign inventory is separate from the sleeping player's inventory. */
final class Pockets {
    enum Prop {
        MAP("Town map","A folded plan of Fairmont."),
        DESK("Liu's desk","Carry it upstairs. Mind the drawer."),
        INVITATION("Billy's invitation","Saturday afternoon. Stick it on the fridge."),
        TOKEN("Bus fare","The new stop is across the avenue."),
        NOTE("Folded note","THANK YOU. Nobody signed it."),
        STATEMENT("Statement","Tell Officer Cole what happened."),
        RED_KEY("Liu's spare key","A crack runs through the little red house."),
        RECEIVER("Phone receiver","Seven notes before the line goes dead."),
        RECEIPT("Original receipt","7.12 a.m. Paper plates. Keep the original."),
        DUPLICATE("Bad photocopy","The stripe makes a one look like a four."),
        LETTER("Letter to Liu","Slide it under his door."),
        HOODIE("White hoodie","A Christmas present. Still a little too big."),
        CAKE_TRAY("Birthday cake","Keep the tray level."),
        BADGE("Sheriff's badge","Billy printed his full name on it."),
        RIBBON("Bank ribbon","Get it to the jail."),
        GAUZE("Dressing","A little more daylight through the cloth."),
        CAMERA("Dad's camera","One good picture of everybody."),
        BLADE("Kitchen knife","The drawer always sticks."),
        LEDGER("Fairmont Ledger","The morning edition. Four minutes off.");
        final String title,detail;
        Prop(String a,String b){title=a;detail=b;}
        String id(){return name().toLowerCase(Locale.ROOT);}
        int bit(){return 1<<ordinal();}
    }
    int contents,held=-1;
    boolean has(Prop p){return (p.bit()&contents)!=0;}
    Prop hand(){return held>=0&&held<Prop.values().length?Prop.values()[held]:null;}
    void add(Prop p){contents|=p.bit();held=p.ordinal();}
    void remove(Prop p){contents&=~p.bit();if(hand()==p)held=-1;}
    void cycle(){
        if(has(Prop.DESK)||hand()==Prop.BLADE)return;
        for(int i=held+1;i<Prop.values().length;i++)if(has(Prop.values()[i])){held=i;return;}
        held=-1;
    }
    void write(NbtCompound t){t.putInt("Contents",contents);t.putInt("InHand",held+1);}
    void read(NbtCompound t){contents=t.getInt("Contents");held=t.getInt("InHand")-1;if(hand()==null||!has(hand()))held=-1;}
    static Prop pickup(String key){
        return switch(key){
            case "lift"->Prop.DESK;case "invite"->Prop.INVITATION;case "coins"->Prop.TOKEN;
            case "paper"->Prop.NOTE;case "statement"->Prop.STATEMENT;
            case "key"->Prop.RED_KEY;case "phone","call"->Prop.RECEIVER;
            case "receipt"->Prop.RECEIPT;case "copy"->Prop.DUPLICATE;case "message"->Prop.LETTER;
            case "closet"->Prop.HOODIE;case "cake"->Prop.CAKE_TRAY;case "badge","memorial"->Prop.BADGE;
            case "bank"->Prop.RIBBON;case "unwrap"->Prop.GAUZE;case "family"->Prop.CAMERA;
            case "drawer"->Prop.BLADE;case "report"->Prop.LEDGER;default->null;
        };
    }
    static Prop required(String key){
        return switch(key){
            case "porch","turn","top","desk"->Prop.DESK;
            case "fridge"->Prop.INVITATION;case "room","together"->Prop.RED_KEY;
            case "station","copy"->Prop.RECEIPT;case "jail"->Prop.RIBBON;
            case "parents","sleep"->Prop.BLADE;default->null;
        };
    }
    String prompt(String key){
        var item=required(key);
        if(item!=null&&hand()!=item)return "X    Equip "+item.title;
        return switch(key){
            case "lift" -> "Pick up the desk";
            case "porch" -> "Carry the desk inside";
            case "top" -> "Clear the banister";
            case "fridge" -> "Pin the invitation";
            case "boxes" -> "Open carton";
            case "room" -> "Leave the key";
            case "copy" -> "Copy receipt";
            case "station" -> "Hand over the original";
            case "phone","call" -> "Lift receiver";
            case "key" -> "Take the red key";
            case "closet" -> "Put on the hoodie";
            case "drawer" -> "Take the knife";
            case "cake" -> "Lift the tray";
            case "screen" -> "Open the forum";
            case "unwrap" -> "Remove dressing";
            case "report" -> "Read the paper";
            case "memorial" -> "Search the ashes";
            default -> pickup(key)==null?"Interact":"Take "+pickup(key).title;
        };
    }
    void complete(String key,int decision){
        switch(key){
            case "desk"->remove(Prop.DESK);
            case "fridge"->remove(Prop.INVITATION);
            case "coins"->{if(decision==1)remove(Prop.TOKEN);}
            case "locker"->remove(Prop.NOTE);
            case "statement"->remove(Prop.STATEMENT);
            case "phone","call"->remove(Prop.RECEIVER);
            case "room"->remove(Prop.RED_KEY);
            case "copy"->held=Prop.RECEIPT.ordinal();
            case "station"->{remove(Prop.RECEIPT);remove(Prop.DUPLICATE);}
            case "message"->remove(Prop.LETTER);
            case "closet"->remove(Prop.HOODIE);
            case "cake"->remove(Prop.CAKE_TRAY);
            case "jail"->remove(Prop.RIBBON);
            case "flash"->{contents=0;held=-1;}
            case "unwrap"->remove(Prop.GAUZE);
            case "pizza"->add(Prop.RED_KEY);
            case "together"->{if(decision==1)remove(Prop.RED_KEY);}
            case "lamp"->remove(Prop.CAMERA);
            case "street"->remove(Prop.BLADE);
            default->{}
        }
    }
}
