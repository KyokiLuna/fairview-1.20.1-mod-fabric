package fairmont;

/** Game balance. Timing values are server ticks. */
enum Style {
    BOX("Boxing",2.48,4,4,7,10,5,1),
    KICK("Kickboxing",2.82,5,6,10,15,4,1.5f),
    SHOVE("Shove",2.25,2,3,8,13,3,2.9f),
    KNIFE("Knife",2.78,7,3,6,11,4,.75f),
    SWORD("Sword",3.48,8,6,10,17,7,1.25f),
    AXE("Axe",3.02,10,9,14,23,3,1.68f);
    final String label;final double reach;final int power,windup,delay,cost,parry;final float push;
    Style(String label,double reach,int power,int windup,int delay,int cost,int parry,float push){
        this.label=label;this.reach=reach;this.power=power;this.windup=windup;this.delay=delay;
        this.cost=cost;this.parry=parry;this.push=push;
    }
    boolean edged(){return ordinal()>=KNIFE.ordinal();}
    float ability(Body b){return this==KICK?b.legs():this==SHOVE?Math.min(b.grip(),b.legs()):b.grip();}
}
