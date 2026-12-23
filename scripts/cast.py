"""Articulated Fairmont character library. Cuboids are in 1/32 units. Each source rig opens in Blockbench."""
from pathlib import Path
from uuid import uuid5,NAMESPACE_URL
import json
base=Path(__file__).resolve().parents[1]
out=base/'art/cast';out.mkdir(exist_ok=True)
# name, height, complexion, hair, coat, trousers, silhouette, eyes
profiles="""Erin 1.74 e8b498 832d21 6c2737 323042 braid 623421
Paul 1.82 dca27a 342520 415867 252736 cap 50838b
Jo 1.69 98614b 211e23 2e766a 292f34 bun 513529
Sam 1.76 c98d62 352028 815136 394059 jacket 785432
Diaz 1.87 a96545 261a16 29374c 1e2536 officer 4d372e
Gus 1.81 89553e 474143 59867e 364c50 scrubs 593925
Nina 1.68 f2bd9e 462530 7f4245 2f394a long 404e74
Ada 1.75 d7a484 745441 61507b 423447 bun 56623b
Liu 1.71 e6b08c 39292a 227d79 303b54 hood 507953
Peter 1.92 d6a281 50362d e4ddd0 413339 tie 554433
Margaret 1.79 f1bf9b 622f28 8e3c49 43384b long 557c67
Barbara 1.73 efbc98 a36a31 3a7076 34344c braid 638e88
Billy 1.36 efb78c 925825 c35237 354560 cap 627544
Randy 1.84 e6a579 b57f44 933039 403941 varsity 50668a
Troy 1.78 b5734e 2c1f1b af7036 333845 hood 493f28
Keith 1.81 e4ae91 372932 4f516a 282333 jacket 53755c
Bell 1.9 ae7357 594337 e4e4da 415762 doctor 4d352c
Ruth 1.75 f0b898 663d2e 4e9095 3b6268 nurse 49724d
Cole 1.89 ecc299 744432 35405d 252934 officer 45596a
Vale 1.8 ba8765 797271 877743 38383c cap 5d3c29
Witness 1.45 daa07b 342329 667da2 384763 child 6b4636"""
rigs=[]
def uid(s):return str(uuid5(NAMESPACE_URL,'fairmont/'+name+'/'+s))
def shade(c,ratio):return ''.join('%02x'%max(0,min(255,int(int(c[i:i+2],16)*ratio))) for i in (0,2,4))
for i,row in enumerate(profiles.splitlines()):
    name,height,skin,hair,coat,pants,style,iris=row.split()
    bones=[];elements=[];groups=[];roots=[];children={}
    def bone(name,pivot,parent=''):
        global cur
        cur=dict(name=name,pivot=pivot,boxes=[]);bones.append(cur)
        groups.append(dict(name=name,uuid=uid(name),origin=pivot,rotation=[0,0,0],visibility=True,export=True))
        children[name]=[]
        (children[parent] if parent else roots).append(dict(uuid=uid(name),children=children[name]))
    def b(c,x,y,z,w,h,d,label='detail'):
        a=[x-w/2,y-h/2,z-d/2];end=[x+w/2,y+h/2,z+d/2]
        cur['boxes'].append([int(c,16)]+[round(v,3) for v in a+end])
        k=uid(str(len(elements)));children[cur['name']].append(k)
        elements.append(dict(type='cube',uuid=k,name=label+' #'+c,box_uv=False,origin=cur['pivot'],rotation=[0,0,0],color=int(c,16)%8,**{'from':a,'to':end},faces={f:dict(uv=[0,0,1,1],texture=None) for f in ('north','south','east','west','up','down')}))
    dark='221c25';white='f6ecda';gold='d9a553'
    broad=style in ['officer','tie','varsity','doctor']
    width=8.1 if broad else (6.8 if i in (0,2,6,7,10,11,17) else 7.4)
    bone('body',[0,14,0])
    b(pants,0,14,0,7,2.5,4.2,'waist');b(coat,0,19,0,width,9.6,4.7,'shirt')
    b(shade(coat,.76),0,14.7,0,width+.35,1,5.05,'hem')
    b(shade(coat,1.12),0,22.9,0,width+.35,1.2,5.05,'shoulders')
    b(shade(skin,.88),0,24.1,0,3.25,2.5,3.1,'neck')
    b(shade(coat,.73),0,23,-2.51,3.4,1,.3,'collar')
    for s in (-1,1):
        if style in ['hood','jacket','varsity','doctor','officer','tie']:
            b(shade(coat,1.2),s*1.24,22.4,-2.65,1.15,1.85,.4,'lapel')
            b(shade(coat,.68),s*2.1,17,-2.44,2,.45,.3,'pocket')
        if style=='hood':
            b(white,s*.82,20.6,-2.8,.25,3.3,.25,'drawstrings')
            b(shade(coat,.7),s*2.15,24,.9,2.5,2.2,3.4,'hood')
    if style=='hood':b(coat,0,22.8,2.7,7,4.7,1.8,'hood')
    if style in ['tie','doctor']:b('81323b',0,19.4,-2.79,1.25,6.8,.44,'tie')
    if style in ['jacket','varsity','officer']:b(dark,0,19,-2.48,.28,8,.26,'zip')
    if style in ['doctor','nurse','officer','scrubs']:
        b(gold if style=='officer' else white,-2.24,20.8,-2.65,1.58,1.75,.32,'badge')
        b('ba3334' if style!='officer' else dark,-2.24,20.8,-2.85,1,.35,.17)
        if style=='officer':
            b(dark,0,15.1,0,8.64,1.28,5.25,'belt');b(gold,0,15,-2.82,1.34,.9,.27)
            b('181924',3.75,15.24,-1,1.6,2.9,2.5,'radio')
    if i==8:
        b('ddd2b3',0,23.65,-2.8,6.75,1.16,1,'scarf')
        for j in range(5):b('384954' if j%2==0 else 'ddd2b3',2,22-j*1.28,-2.99,1.92,1.28,.85,'scarf')
    if i in (0,2,11):b('e8cfb1',0,16,-2.64,6,5.2,.46,'apron')
    bone('head',[0,24.5,0],'body')
    b(skin,0,27.9,-.2,6.65,6.5,6.1,'face');b(shade(skin,.93),0,24.83,-.3,5.24,.7,5.6,'jaw')
    b(hair,0,31.05,.1,7.5,2.13,7.25,'crown');b(shade(hair,.85),0,28.46,2.74,7.05,4.55,1.7,'nape')
    for s in (-1,1):
        b(shade(skin,.88),s*3.42,27.35,0,.75,1.62,1.24,'ear')
        b(hair,s*3.28,29.35,-.5,.68,2.8,5.35,'temple')
        b(shade(hair,1.19),s*1.51,28.65-(.2 if i in [13,14,15] else 0),-3.36,1.87,.31,.4,'brow')
        b(shade(skin,.79),s*1.62,26.77,-3.27,1.52,.22,.2)
        if style in ['long','braid','bun']:b(hair,s*3.47,27.3,-1.9,.76,5.3,2.65,'side lock')
    if style=='long':b(hair,0,25.1,3.16,7.9,9.6,2.2,'hair')
    if style=='bun':b(hair,0,30.5,4.2,4.3,4,3.5,'bun')
    if style=='braid':
        for j in range(5):b(shade(hair,1+.1*(j%2)),.32*(j%2),27-j*1.42,3.65,2.29,1.94,2,'braid')
    if style in ['officer','cap']:
        b(coat if style=='officer' else '283954',0,31.86,0,7.87,2,7.85,'cap')
        b(dark,0,31,-3.98,7.85,.57,4,'brim')
        b(gold if style=='officer' else white,0,32,-3.99,1.5,1.17,.23)
    else:
        for k in range(6):
            h=1+((i*2+k*7)%5)*.48
            b(shade(hair,.91+k*.035),k*1.13-2.82,31.05-h/2,-3.36,1.19,h,.85,'fringe')
    b(shade(skin,.92),0,26.84,-3.4,.93,.92,.61,'nose')
    b('874a42',0,25.75,-3.32,1.83,.25,.25,'lip')
    if i in (9,16,19):b(hair,0,26.04,-3.51,3.17,.52,.37,'moustache')
    if i in (7,16,6):
        b(dark,0,27.66,-3.82,6.8,.2,.2,'frames')
        for s in (-1,1):
            b(dark,s*1.6,26.7,-3.8,2.6,.16,.2)
            for u in (-1,1):b(dark,s*1.6+u*1.25,27.17,-3.8,.17,1.1,.2)
    bone('eyes',[0,27.56,-3.45],'head')
    for s in (-1,1):
        b(white,s*1.56,27.49,-3.37,1.74,.93,.35)
        b(iris,s*1.37,27.49,-3.59,.86,.98,.2);b(dark,s*1.37,27.51,-3.72,.45,.67,.1)
        b(white,s*1.37-.17,27.79,-3.8,.2,.21,.08)
    for s,side in [(-1,'left'),(1,'right')]:
        x=s*(width/2+1.32)
        bone('arm_'+side,[x,22.87,0],'body')
        arm=white if style=='varsity' else coat
        b(arm,x,20.5,0,2.9,5.95,3.89,'sleeve')
        bone('elbow_'+side,[x,17.89,0],'arm_'+side)
        b(arm if style not in ['scrubs','nurse','child'] else skin,x,15.69,0,2.59,4.89,3.3)
        b(shade(arm,.76),x,13.82,0,2.8,.95,3.51,'cuff')
        b(skin,x,12.18,0,2.22,2.38,2.82,'hand');b(shade(skin,.91),x-s,12.31,-1,.83,1.51,1.18,'thumb')
        x=s*1.81
        bone('leg_'+side,[x,14,0])
        b(pants,x,10.95,0,3.45,6.7,4.08,'jeans')
        bone('knee_'+side,[x,7.97,0],'leg_'+side)
        b(shade(pants,.9),x,5,.04,3.28,6.2,3.78)
        b(shade(pants,1.24),x,2.6,0,3.41,1,4.1,'hem')
        b(dark,x,1.13,-.66,3.49,2.12,5.35,'shoe')
        b(white if not broad else '4b3931',x,.29,-.7,3.56,.51,5.5,'sole')
    rigs.append(dict(name=name,height=float(height),bones=bones))
    model=dict(meta=dict(format_version='5.0',model_format='free',box_uv=False),name=name,resolution=dict(width=16,height=16),elements=elements,groups=groups,outliner=roots,textures=[])
    (out/(name+'.bbmodel')).write_text(json.dumps(model,separators=(',',':')))
(base/'src/main/resources/actors.json').write_text(json.dumps(rigs,separators=(',',':')))
