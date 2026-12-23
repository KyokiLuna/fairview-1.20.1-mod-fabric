"""Build the Fairmont furniture and small props. Coordinates are sixteenths of a block, front at north."""
from pathlib import Path
import json
assets=Path(__file__).resolve().parents[1]/'src/main/resources/assets/fairmont'
lang=json.loads((assets/'lang/en_us.json').read_text())
def dump(path,obj):
    target=assets/(path if path.endswith(".mcmeta") else path+".json")
    target.parent.mkdir(exist_ok=True,parents=True)
    target.write_text(json.dumps(obj,separators=(',',':')))
catalog=[]
palette=dict(oak='stripped_oak_log',walnut='stripped_dark_oak_log',pine='stripped_spruce_log',wood='spruce_planks',birch='stripped_birch_log',cream='sandstone_top',porcelain='quartz_block_side',silver='iron_block',gold='gold_block',black='black_concrete',gray='gray_concrete',ink='black_terracotta',navy='blue_terracotta',glass='cyan_terracotta',olive='green_terracotta',tea='brown_terracotta',teal='cyan_wool',white='white_wool',tan='white_terracotta',red='red_concrete',wine='red_terracotta',blue='light_blue_wool',pink='pink_wool',green='green_wool',light='ochre_froglight_side',screen='light_blue_concrete',mint='oxidized_copper',plum='purple_terracotta',wire='polished_blackstone',fire='orange_concrete',lemon='yellow_concrete')
elements=[];textures={}
def box(m,x,y,z,X,Y,Z):
    assert -16<=min(x,y,z) and max(X,Y,Z)<=32 and x<X and y<Y and z<Z
    textures[m]="fairmont:block/"+m if (assets/("textures/block/"+m+".png")).exists() else "minecraft:block/"+palette.get(m,m)
    faces={}
    for d in ['up','down','north','south','east','west']:
        u,v=(X-x,Z-z) if d in ('up','down') else (Z-z,Y-y) if d in ('east','west') else (X-x,Y-y)
        faces[d]=dict(texture='#'+m,uv=[0,0,min(16,u),min(16,v)])
    elements.append(dict(**{'from':[x,y,z]},to=[X,Y,Z],faces=faces))
def save(name,h=16,glow=0,item=False):
    if glow and (name.startswith('shade_') or name=='pendant'):
        old=list(elements);colors=dict(textures)
        textures['light']='minecraft:block/gray_concrete'
        save(name+'_off',h,0)
        elements.extend(old);textures.update(colors)
    textures['particle']=next(iter(textures.values()))
    kind='item' if item else 'block'
    model=dict(textures=textures,elements=elements,display=dict(gui=dict(rotation=[25,215,0],translation=[0,-1,0],scale=[.82]*3)))
    if not item:
        dump('blockstates/'+name,dict(variants={'facing='+d:dict(model='fairmont:block/'+name,y=r*90) for r,d in enumerate(['north','east','south','west'])}))
        dump('models/item/'+name,{'parent':'fairmont:block/'+name})
    dump('models/'+kind+'/'+name,model)
    lang['item.fairmont.'+name if item else 'block.fairmont.'+name]=name.replace('_',' ').title()
    catalog.append(f'{name} {h} {glow} {kind}')
    textures.clear();elements.clear()
def legs(m,h=12):
    for x in (1,13):
        for z in (2,12):box(m,x,0,z,x+2,h,z+2)
def table(m='pine',h=12):
    legs('walnut',h-2);box(m,0,h-2,0,16,h,16)
def drawer(m='pine',top='oak'):
    box('walnut',.5,0,1,15.5,14,16)
    for h in (1,5,9):
        box(m,.8,h,.6,15.2,h+3.7,1.1);box('gold',6,h+1.65,.2,10,h+2.3,.7)
    box(top,0,13,0,16,16,16)
def books(x,y,z):
    for i,m in enumerate(['wine','navy','olive','birch','mint','tea']):
        a=x+i*1.65;h=5+i%3
        box(m,a,y,z,a+1.55,y+h,z+4);box('cream',a,y+h-2,z-.1,a+1.5,y+h-1.45,z)
def mug(x,y,z,m='red'):
    box(m,x,y,z,x+2.8,y+3.3,z+2.8);box('tea',x+.3,y+3.31,z+.3,x+2.5,y+3.33,z+2.5)
    box(m,x+2.7,y+1,z+.8,x+4,y+2.8,z+1.6)
def page(x,y,z):
    box('porcelain',x,y,z,x+6,y+.23,z+7)
    for i in range(4):box('gray',x+.7,y+.23,z+2+i,x+4.8,y+.27,z+2.3+i)
def phone(x,y,z):
    box('ink',x,y,z,x+8,y+2,z+7);box('gray',x+1,y+2,z+.5,x+7,y+2.25,z+5)
    for a in range(3):
        for b in range(3):box('cream',x+1.5+a*1.8,y+2.25,z+1+b*1.25,x+2.8+a*1.8,y+2.5,z+1.8+b*1.25)
    for a in (x-1,x+6):box('black',a,y+2,z+4,a+3,y+4,z+7.5)
    box('wire',x-1,y+4,z+5,x+9,y+5.4,z+7)
def monitor(m='cream',signal=False):
    box(m,3,0,5,13,2,14);box(m,1,2,4,15,13,15)
    box('black',2,3,3.7,14,12,4)
    box('glass',2.5,3.5,3.5,13.5,11.5,3.7)
    for i in range(9):
        h=6+( [0,0,1,0,4,-1,0,0,0][i] if signal else i%3)
        box('mint' if signal else 'screen',3+i,h,3.35,4+i,h+.6,3.5)
    box('lemon',12,2.35,3.45,13,2.8,4)
    if not signal:
        box('gray',1,0,0,13,1,4)
        for i in range(3):box('cream',1.3,1,i*1.2+.3,12.7,1.35,i*1.2+1)
        box('porcelain',14,0,1,16,1.5,4)
drawer();save('bureau')
drawer('mint','porcelain');save('ward_cabinet')
drawer('cream','porcelain');save('cabinet')
for m in ['teal','wine','navy','olive','plum','tea','blue']:
    legs('walnut',4);box('walnut',0,3,1,16,5,16)
    box(m,0,4,1,16,9,14);box(m,0,6,12,16,17,16)
    for a in (4,11):box('cream',a,12,11.9,a+.8,12.8,12)
    save('seat_'+m,11)
    box('walnut',0,0,0,16,5,16);box('white',0,4,0,16,7,16)
    box(m,0,6,0,16,9,16)
    for a in (1,3):box('cream',0,9,a,16,9.13,a+.8)
    save('quilt_'+m,9)
box('walnut',0,0,0,16,5,16);box('white',0,5,0,16,8,16)
box('cream',1,8,6,15,10.4,14);box('pine',0,1,14,16,15,16);save('pillow',10)
for m in ('oak','mint','wine'):
    legs('walnut',8);box(m,0,7,1,16,9,15)
    for x in (1,13):box('walnut',x,8,13,x+2,20,15)
    box(m,.5,12,13,15.5,19,15.25)
    save('chair_'+m,10)
table();save('table',12)
table();page(1,12,2);books(4,12,11);box('red',9,12,3,9.6,12.45,10);save('school_desk',12)
table('oak');mug(3,12,11);page(8,12,2);save('writing_table',12)
table('walnut');phone(4,12,6);save('telephone',14)
table();box('cream',3,12,2,13,12.5,12);mug(10,12,12,'blue')
box('birch',4,12.5,3,10,13,9);box('gold',5,13,5,8,13.4,7);save('breakfast',12)
legs('gray',9);box('pine',0,8,0,16,10,16);box('gray',2,2,5,14,8,15)
box('black',3,3,4.8,13,7,5);box('screen',4,4,4.65,12,6,4.9);save('vcr',10)
box('walnut',0,0,4,16,14,16);box('black',1,1,3.8,15,13,4)
box('glass',1.5,2,3.65,14.5,12,4)
for i in range(4):box('gray',2,3+i*2,3.55,14,3.3+i*2,3.7)
box('red',13,.4,3.5,14,1,4);save('tube_tv',14,4)
monitor();save('terminal',13,8)
monitor('gray',True);save('vitals',13,9)
box('cream',0,0,1,16,10,15);box('wire',1,10,2,15,11,14)
box('porcelain',.5,11,0,15.5,13,16);box('gray',2,5,.8,14,8,1)
box('white',3,5,0,13,5.35,6);box('mint',12,9,.5,14,10,1);save('copier',13)
for m in ('olive','mint','wine','navy'):
    box('gray',0,0,1,16,31.8,16)
    for x in (0,8):
        box(m,x+.2,.4,.5,x+7.8,31.5,1)
        for y in (3,4.4,5.8,25,26.4,27.8):box('ink',x+1.5,y,.3,x+6.5,y+.58,.5)
        box('silver',x+1,14,0,x+2,19,.6);box('black',x+1,15,-.2,x+2,16,.1)
    save('locker_'+m,24)
for m in ('porcelain','mint','wine'):
    box(m,0,0,1,16,31,16)
    box('wire',0,21,.55,16,21.7,1.1)
    for y in (13,23):box('gray',1,y,0,2,y+6,1)
    box('cream',6,13,.3,14,19,1);box('red',9,18,.1,11,20,.6)
    for i in range(3):box('wine',7,14+i,.2,12,14.3+i,.3)
    save('fridge_'+m,24)
drawer('gray','wire')
box('black',1,2,.3,15,11,.7);box('silver',2,10,0,14,11,.5)
for x in (2,10):
    for z in (2,10):box('gray',x,16,z,x+4,16.4,z+4)
save('oven')
drawer('cream','silver');box('gray',2,16,2,14,16.12,13);box('glass',3,16.13,3,13,16.18,12)
box('silver',7,16,13,9,21,15);box('silver',7,20,8,9,21.5,14);save('sink')
for m in ('oak','pine','walnut'):
    box(m,0,0,11,16,30,16)
    for y in (0,10,20,30):box(m,0,y,3,16,y+1,16)
    for x in (0,15):box(m,x,0,3,x+1,30,16)
    for y in (1,11,21):books(2 if y!=11 else 5,y,4)
    save('shelf_'+m,24)
for m in ('cream','wine','mint'):
    box('walnut',4,0,4,12,1.5,12);box('gold',7.4,1,7.4,8.6,10,8.6)
    box(m,2,8,2,14,13,14);box('light',3,13,3,13,15,13)
    box('gold',2,8,2,14,8.7,14);save('shade_'+m,0,14)
box('gray',3,15,3,13,16,13);box('ink',7,4,7,9,15,9)
box('walnut',4,3,4,12,6,12);box('wine',2,1,2,14,4,14);box('light',3,0,3,13,1,13)
save('pendant',0,14)
box('walnut',1,0,14,15,13,16);box('cream',2,1,13.8,14,12,14.1)
for i,m in enumerate(('navy','teal','wine','olive')):
    box(m,3+i*2.5,2,13.6,5.5+i*2.5,6,13.9);box('tan',3+i*2.5,6,13.6,5+i*2.5,8,13.9);box('ink',3+i*2.5,8,13.6,5+i*2.5,9,13.9)
save('portrait',0)
box('pine',0,0,14,16,16,16);box('ink',.55,.6,13.8,15.4,15.5,14)
for i,(x,y) in enumerate([(1,8),(6,2),(9,9),(11,3),(2,3)]):
    box('cream' if i%2==0 else 'lemon',x,y,13.5,x+3.8,y+5,14)
    box('red',x+1,y+4,13.3,x+1.7,y+4.7,13.6)
    for j in (1,2):box('gray',x+.4,y+j,13.4,x+3,y+j+.4,13.5)
save('noticeboard',0)
box('black',0,0,5,16,6,12)
for i,segments in enumerate(['bc','bc','abcdef','bcdefg']):
    x=1+i*3.8
    for seg,(u,v,w,h) in zip('abcdefg',[(0,4,2,4.4),(1.7,2,2,4),(1.7,0,2,2),(0,0,2,.4),(0,0,.3,2),(0,2,.3,4),(0,2,2,2.4)]):
        if seg in segments:box('red',x+u,.8+v,4.8,x+w,.8+h,5)
for y in (2,4):box('red',7.4,y,4.8,7.8,y+.5,5)
save('clock',0,6)
box('oak',1,0,1,15,12,15);box('birch',6,0,.85,10,12.1,15.2);box('cream',3,3,.5,12,8,1)
for i in (4,6):box('ink',4,i,.4,10,i+.6,.5)
save('carton',12)
box('silver',6,0,6,10,2,10);box('silver',7.6,0,7.6,8.4,30,8.4)
box('silver',2,28,7,14,29,9);box('blue',3,18,7,6,28,9)
box('white',3,24,6.9,6,26,9);box('gray',4,5,7,4.4,18,7.4);save('drip',5)
box('walnut',1,0,2,15,15,16);box('porcelain',2,7,1.8,14,10,2.1)
box('red',7,4,1.4,9,13,1.85);box('red',4,7,1.4,12,10,1.85);save('aid',15)
box('ink',0,0,0,16,14,16);box('wire',1,14,1,15,16,15);box('black',2,1,.2,14,10,1)
save('ruin',16)
# Hand props. The same item model is rendered on the set, in hand and inside the journal.
for name,ink,bg in [('invitation','red','cream'),('slip','black','white'),('receipt','gray','cream'),('duplicate','navy','white'),('letter','navy','cream'),('ledger','ink','white'),('statement','blue','cream'),('map','olive','tan'),('note','wine','white')]:
    box(bg,3,1,7.5,13,15,8.5)
    for z in (7.35,8.5):
        box(ink,4,12,z,12,14,z+.15)
        for i in range(5):box(ink,4,3+i*1.65,z,11-(i%2),3.45+i*1.65,z+.15)
        if name=='duplicate':box('porcelain',7,1,z-.05,8,15,z+.3)
        if name=='invitation':box('lemon',6,4,z-.12,10,9,z+.3)
    save(name,item=True)
box('gold',7,1,7,9,10,9);box('gold',8,1,7,12,3,9);box('gold',8,4,7,11,5,9)
box('red',4,9,6,12,14,10);box('wine',5,14,6,11,15,10);box('black',7,11,5.9,9,13,10.1)
save('red_key',item=True)
for m in ['gold','wine']:
    box(m,3,5,7,13,11,9);box(m,5,3,7,11,13,9);box('cream',6,6,6.9,10,10,9.1)
    save('badge' if m=='gold' else 'token',item=True)
box('red',3,2,6,6,12,8);box('red',10,2,6,13,12,8);box('gold',4,10,5,12,14,9);save('ribbon',item=True)
box('cream',2,3,4,14,12,12);box('white',4,12,6,12,14,11);box('gray',3,6,3.8,13,7,4);save('hoodie',item=True)
box('gray',1,3,1,15,4,15);box('white',2,4,2,14,10,14);box('pink',2,8,2,14,9,14)
for x in [4,8,12]:box('red',x,10,8,x+1,14,9)
save('cake_tray',item=True)
box('pine',0,9,3,16,11,13);box('oak',1,5,4,15,9,12);box('gold',6,6,3.6,10,7,4)
for x in (1,13):
    for z in (4,10):box('walnut',x,1,z,x+2,6,z+2)
save('desk',item=True)
box('walnut',7,0,7,9,6,9);box('gray',6,5,6,10,6,10);box('silver',7,6,7,10,14,8)
box('silver',7,14,7,8,16,8);save('blade',item=True)
phone(4,4,4);save('receiver',item=True)
box('white',3,4,4,13,11,12);box('red',7,6,3.8,9,10,4);box('red',6,7,3.8,10,9,4);save('gauze',item=True)
box('navy',2,3,4,14,12,12);box('gray',4,5,3.6,12,10,4);box('black',5,6,3,11,9,4);box('cream',9,12,7,12,13,9);save('camera',item=True)
(assets.parents[1]/'fixtures.txt').write_text('\n'.join(catalog)+'\n')
dump('lang/en_us',lang)
# Alternative meshes are real placed states, never dropped into the survival inventory.
box('walnut',0,0,4,16,14,16);box('black',1,1,3.8,15,13,4);box('broadcast',1.6,1.6,3.5,14.4,12.4,3.8)
textures['broadcast']='fairmont:block/broadcast'
elements[-1]['faces']['north']['uv']=[0,0,16,16]
box('mint',13,.5,3.5,14,1.1,4);save('broadcast',14,11)
dump('textures/block/broadcast.png.mcmeta',{"animation":{"width":128,"height":80,"frametime":2}})
drawer()
box('pine',.7,8.7,-6,15.3,11,1);box('walnut',1,11,-5,15,11.2,.5)
box('oak',.7,9,-7,15.3,13,-6);box('gold',6,11,-7.4,10,11.6,-7);page(3,11.3,-5)
save('drawer_open',16)
box('cream',0,0,1,16,31,16);box('glass',1,1,.5,15,30,1)
for y in (2,11,21):
    box('white',1,y,0,15,y+1.2,1);mug(3,y+1,0,'wine');mug(8,y+1,0,'olive')
box('porcelain',0,0,-13,1,31,1);save('fridge_open',24,8)
for on in [False,True]:
    box('porcelain',0,0,3,16,10,16);box('gray',1,1,2.6,12,9,3)
    box('light' if on else 'ink',2,2,2.4,11,8,2.6)
    for j in range(3):box('black',13,2+j*2,2.5,15,3+j*2,3)
    save('microwave_hot' if on else 'microwave',10,7 if on else 0)
    box('silver',6,15,6,10,16,10);box('gray',7,11,7,9,15,9)
    if on:
        for i in range(3,15,3):box('blue',i,0,7,i+.35,11,7.35)
    box('silver',3,10,5,13,12,11);save('shower_on' if on else 'shower',0)
    box('ink',7,6,7,9,16,9);box('walnut',5,5,5,11,8,11)
    for p in (0,1):
        if on:
            for i in range(-10,11,2):
                x=8+i;z=8+(i if p==0 else -i)
                box('pine',x-1,5,z-1,x+2,6,z+2)
        elif p==0:box('pine',-6,5,6,22,6,10)
        else:box('pine',6,5,-6,10,6,22)
    box('light',6,3,6,10,5,10);save('fan_spin' if on else 'fan',0,9 if on else 0)
box('porcelain',4,0,5,12,5,14);box('porcelain',2,4,1,14,8,14);box('porcelain',2,7,11,14,16,16)
box('blue',4,8,3,12,8.1,10);box('silver',3,14,10,5,15,11);save('toilet',9)
for m in ['mirror','vent','breaker','grate','pipe','security']:
    if m=='mirror':
        box('walnut',0,0,14,16,26,16);box('glass',1,1,13.6,15,25,14);box('blue',3,3,13.4,4,23,13.6)
    if m=='vent':
        box('black',0,0,13,16,16,16)
        for y in range(1,16,2):box('silver',0,y,12,16,y+1,14)
    if m=='breaker':
        box('gray',0,0,9,16,16,16)
        for y in (2,7,12):
            for x in (3,6,9,12):box('red' if x==3 else 'ink',x,y,7,x+2,y+2,9)
    if m=='grate':
        for x in range(0,16,3):box('gray',x,13,0,x+1,16,16)
    if m=='pipe':
        box('mint',4,4,0,12,12,16);box('gray',3,3,6,13,13,9)
        box('red',1,5,4,3,11,11)
    if m=='security':
        box('ink',7,8,5,9,10,16);box('cream',4,4,0,12,10,9)
        box('black',5,5,-1,11,9,.2);box('red',7,6,-1.15,8,7,-1)
    save(m,16 if m=='grate' else 0)
box('ink',3,0,6,13,.15,10);save('shroud',0)
box('wine',1,2,4,15,12,12);box('red',1,10,4,15,12,12);box('silver',5,12,7,11,14,9)
box('porcelain',6.8,4,3.8,9.2,10,4);box('porcelain',5,6,3.8,11,8,4)
for x in (2,12):box('gold',x,8,3.6,x+1,11,4)
save('field_kit',0,0,True)
for surface in ('wall','floor'):
    for x,y,a,b in [(2,7,13,10),(5,5,10,12),(3,2,4,9),(8,1,10,7),(12,4,13,8),(12,12,14,14),(1,11,2,13)]:
        if surface=='wall':box('wine',x,y,15.86,a,b,16)
        else:box('wine',x,0,y,a,.12,b)
    save('paint_'+surface,0)
for key,label in dict(file='Field menu',use='Use fixture',ride='Enter or park',up='Shift up',down='Shift down',heavy='Heavy attack',dodge='Evade',aid='Apply dressing',style='Cycle combat style').items():
    lang['key.fairmont.'+key]=label
lang.update({'entity.fairmont.motor':'Vehicle','entity.fairmont.remains':'Remains'})
(assets.parents[1]/'fixtures.txt').write_text('\n'.join(catalog)+'\n')
dump('lang/en_us',lang)
