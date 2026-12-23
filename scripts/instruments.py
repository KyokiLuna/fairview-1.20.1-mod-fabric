"""Original vector artwork for Fairmont's physical interfaces. Requires librsvg."""
import subprocess, math, random, pathlib
base=pathlib.Path(__file__).resolve().parents[1]
art=base/'art/instruments';out=base/'src/main/resources/assets/fairmont/textures/gui'
art.mkdir(parents=True,exist_ok=True);out.mkdir(parents=True,exist_ok=True)
rng=random.Random(331)
defs=''
for key,colors in dict(edge='201e1b e7d4a4 735f43 29261c 93826a 191714',steel='e1daca 635a53 343333 242425 121212',face='141c20 182021 0e1113',hide='4a3130 311e21 251718 402826',page='c4af88 eadfbf e8dcbf dbc9a6',shade='1a1e20 343739 14161a',lcd='0f1618 192123 223031',red='c0513f 9f3028 6f201e',brass='d8c694 594d3e 947c52 534234',glass='526061 1f272a 101618').items():
    cols=colors.split()
    defs+=f'<linearGradient id="{key}" x2="0" y2="1">'+''.join(f'<stop offset="{i/(len(cols)-1)}" stop-color="#{v}"/>' for i,v in enumerate(cols))+'</linearGradient>'
def paint(c):return 'url(#'+c+')' if c in ['edge','steel','face','hide','page','shade','lcd','red','brass','glass'] else 'none' if c=='-' else '#'+c
def rect(x,y,w,h,c,r=0,s='-',b=.5):return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{paint(c)}" stroke="{paint(s)}" stroke-width="{b}"/>'
def circ(x,y,r,c,s='-',b=.5):return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{paint(c)}" stroke="{paint(s)}" stroke-width="{b}"/>'
def path(d,c='-',s='-',b=.6):return f'<path d="{d}" fill="{paint(c)}" stroke="{paint(s)}" stroke-linecap="round" stroke-linejoin="round" stroke-width="{b}"/>'
def txt(x,y,s,z,c='ddccab'):return f'<text x="{x}" y="{y}" text-anchor="middle" font-weight="bold" font-family="DejaVu Sans" font-size="{z}" fill="#{c}">{s}</text>'
def screw(x,y):return circ(x,y,1.38,'0d0c09')+circ(x,y-.1,1.12,'edge')+path(f'M{x-.65} {y+.45}l1.3 -1','-','201712',.48)
def grain(x,y,w,h,n):
    return '<g opacity=".11">'+''.join(rect(round(rng.uniform(x,x+w),1),round(rng.uniform(y,y+h),1),rng.choice([.3,.55,1]),.3,rng.choice(['251d18','170e0e','ffffff'])) for _ in range(n))+'</g>'
def save(name,w,h,s,k=4):
    f=art/(name+'.svg');f.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}"><defs>'+defs+'</defs>'+s+'</svg>')
    target=out/(name+'.png')
    subprocess.run(['rsvg-convert','-z',str(k),'-o',str(target),str(f)],check=True)
    (out/(name+'.png.mcmeta')).write_text('{"texture":{"blur":true,"clamp":true}}')
def panel(w,h):
    s=rect(1,1,w-2,h-1,'0a0b0c',4)+rect(.6,.5,w-1.2,h-2,'steel',4,'0e0d0c')+rect(2,2,w-4,h-5,'shade',3,'635948',.4)
    for a in [4,w-4]:
        for b in [4,h-5]:s+=screw(a,b)
    return s
for name,w,h in [('strip',224,34),('box',271,64),('watch',112,32),('key',103,17),('meters',94,54),('speed',88,49)]:
    s=panel(w,h)
    if name=='watch':
        s+=rect(7,4,98,23,'lcd',1.8,'090d10',1)+path('M8 5H77L56 13H8Z','263032')
    if name=='meters':
        s+=rect(10,43,74,5,'090d0d',1,'6f6551')+path('M6 43h2l-2 2h2l-3 3 1-2H5Z','f1cd83')
    if name=='speed':s+=rect(47,6,34,32,'lcd',2,'141312')
    save(name,w,h,s)
for key,color,icon in [('blood','f37162','M20 7Q19 9 17.8 11a2.6 2.6 0 1 0 4.4 0Z'),('oxygen','86cecf','M19.5 8V11L17 14Q14.5 15 15.5 12T19 9M20.5 8V11L23 14Q25.5 15 24.5 12T21 9'),('speedometer','edc478','M19 8H22L20 11H23L18 15L19.5 12H17Z'),('compass','edc478','')]:
    s=circ(20,20,19.8,'050809')+circ(20,19.8,19,'edge')+circ(20,19.8,16.9,'face','0a0c0c',.92)
    for i in range(41 if key!='compass' else 48):
        angle=math.radians(-214+248*i/40 if key!='compass' else i*7.5)
        big=i%(5 if key!='compass' else 6)==0
        col='ed5546' if i<8 and key not in ['compass','speedometer'] else 'dbcaab' if big else '817e6f'
        def point(r):return f'{20+r*math.cos(angle):.2f} {20+r*math.sin(angle):.2f}'
        s+=path('M'+point(15.8)+'L'+point(12 if big else 14),'-',col,1 if big else .44)
    if key!='compass':
        s+=path(icon,color)+rect(11,25,18,9,'0e0e10',1,'514941',.45)
    else:s+=txt(20,11,'N',4)+txt(20,32,'S',4)
    s+='<g opacity=".11">'+path('M6 16Q14 0 29 8L25 12Q14 11 6 19Z','ffffff')+'</g>'
    save(key,40,40,s)
save('needle',32,32,path('M15 17L16 2L17 17L16 21Z','ed6145','491916',.35)+circ(16,16,2,'edge','0e0e0e')+circ(16,16,.9,'100f0d'))
save('arrow',32,32,path('M12 16L16 3L20 16L16 29Z','e7dcc1','100f0f')+path('M12 16L16 3L20 16Z','e75037')+circ(16,16,1.5,'edge'))
save('spool',20,20,circ(10,10,9.8,'09090b')+circ(10,10,8.3,'edge')+circ(10,10,7.2,'15171a')+circ(10,10,4,'brass')+circ(10,10,2.3,'080706')+''.join(f'<g transform="rotate({i*60} 10 10)">'+rect(9.15,3,1.7,2.4,'edddb7',.2)+'</g>' for i in range(6)))
# Leather cover with stitched seam, brass corners, binder rings and layered stock.
s=rect(5,6,354,220,'100f0e',7)+rect(3,3,354,220,'hide',7,'110e10',1.8)
s+='<g stroke-dasharray="2 1.4">'+rect(8,8,344,210,'-',5,'966d50',.56)+'</g>'+grain(7,8,340,209,2100)
for x in [10,350]:
    for y in [10,216]:s+=circ(x,y,2.6,'brass','261b12')+screw(x,y)
for i in range(4):s+=rect(115+i,14-i,234-i*2,201-i,'page',2,'6e5235')
s+=rect(117,13,8,196,'bcab89')+rect(125,13,1,195,'ddc8a1')
s+=grain(121,14,222,190,4000)
for y in range(44,193,14):s+=rect(128,y,213,.4,'baa988')
for y in (33,45,102,114,171,183):
    s+=circ(121,y,3.4,'876f51')+circ(121,y,2.6,'100f10')+rect(99,y-2.3,24,5.3,'100e0b',2)+rect(99,y-2.2,24,4.4,'edge',2)
s+=rect(121,13,224,24,'shade',1)+rect(124,36,218,.85,'brass')
s+=path('M314 9H340L337 20L334 19L331 20L329 19L326 20L323 19L320 20L317 19Z','bd9a63')
s+=rect(13,14,83,25,'face',3,'brass',1)+screw(17,19)+screw(92,33)
s+=rect(15,193,81,15,'shade',2,'brass')+grain(16,195,76,12,50)
s+=path('M335 209L347 197L335 197Z','c7ac7b','a18f6a')
save('book',362,228,s)
save('tab',89,17,rect(0,1,88,16,'180e0e',2)+rect(.5,.5,87,15,'red',1.5,'c9774e')+rect(1,1,2,14,'e7b269')+screw(83,8))
save('button',210,14,rect(0,1,209,13,'694834',1.5)+rect(0,0,209,12.6,'red',1.5,'80251d')+path('M3 1H205','-','dc8965',.4)+path('M5 4L9 6.5L5 9Z','eed8ad')+screw(204,6.3))
symbols=[
'M8 14Q-1 8 2 4Q5 1 8 5Q11 1 14 4Q17 8 8 14 M2 8H5L6 6L8 10L10 7L11 8H14',
'M2 5H14V14H2Z M5 5V2H11V5 M6 9H10 M8 7V11',
'M1 8L8 2L15 8 M3 7V14H13V7 M7 14V10H9V14',
'M8 1.5A6.5 6.5 0 1 1 7.99 1.5 M2 7H14 M8 7V14 M5 7L8 10L11 7',
'M2 3L8 1L14 3V8Q14 12 8 15Q2 12 2 8Z M8 5L9 7L11 7L9 8L10 10L8 9L6 10L7 8L5 7H7Z',
'M8 2A2.4 2.4 0 1 1 7.99 2 M3 14Q3 8 8 8Q13 8 13 14Z M1 11Q1 8 4 8 M12 8Q15 8 15 11',
'M5 14V11Q2 10 2 7A6 5 0 1 1 14 7Q14 10 11 11V14Z M5 7H6V8H5Z M10 7H11V8H10Z M8 12V14',
'M2 4H14 M2 8H14 M2 12H14 M5 2V6 M11 6V10 M7 10V14',
'M8 1Q2 1 3 7Q4 10 8 15Q12 10 13 7Q14 1 8 1 M8 4A2 2 0 1 1 7.99 4',
'M2 14V3H6V14 M8 14V6H11V14 M13 14V1',
'M4 3L12 11 M2 5L5 2 M4 3L2 1 M12 11L14 13L13 14L11 12 M9 12L13 8',
'M3 7H13V14H3Z M5 7V4A3 3 0 0 1 11 4V7 M8 9V12']
for i,d in enumerate(symbols):save('icon'+str(i),16,16,path(d,'-','f2dfb9',1.34))
# Printed figure seen from the front. Separate overlays preserve left/right orientation.
shapes=['M27 3Q34 1 35 8L34 14L31 18H25L22 14L21 8Q21 3 27 3Z','M25 17V20L16 24L19 40L18 51L23 58H33L38 51L37 40L40 24L31 20V17Z','M40 24Q45 25 44 34L46 41L50 56L52 64L48 65L44 55L39 42L37 34Z','M16 24Q11 25 12 34L10 41L6 56L4 64L8 65L12 55L17 42L19 34Z','M28 57L38 50L37 73L38 81L35 97L39 102H31L29 98L30 75Z','M28 57L18 50L19 73L18 81L21 97L17 102H25L27 98L26 75Z']
s=rect(0,0,56,106,'lcd',1.5,'504c44')
for i in range(5,106,5):s+=rect(1,i,54,.17,'37504e')
for i in range(3,56,5):s+=rect(i,1,.17,104,'37504e')
for i,d in enumerate(shapes):
    s+=path(d,'647875','c2cdb4',.75);save('zone'+str(i),56,106,path(d,'ad3831','ff9470',.95))
s+=path('M28 21V51 M20 27L28 29L36 27 M20 31L28 34L36 31 M21 35L28 38L35 35 M22 40L28 42L34 40 M20 48L28 53L36 48 M23 59L22 71L24 95 M33 59L34 71L32 95 M15 28L13 41L8 56 M41 28L43 41L48 56','-','b3c4ad',.85)
save('body',56,106,s)
# Twin sight glasses and a horizontal vacuum tube. The renderer fills their cutouts.
# Separate recessed mechanisms, sharing a leather backing rather than crossing pipes.
s=rect(1,1,108,62,'hide',9,'100d0d',1.5)+rect(2,2,106,59,'shade',8,'brass',1)
s+=grain(4,3,100,54,950)
for x in [6,104]:
    for y in (6,57):s+=screw(x,y)
for cx in [29,81]:
    s+=circ(cx,25.6,22.1,'0c0809')+circ(cx,24.5,21.8,'edge','1c1712',.6)
    s+=circ(cx,24,20.25,'brass','291b15',.6)+circ(cx,24,18.5,'0a0d10','624023',.6)
    for i in range(12):
        angle=i*math.pi/6
        sx,sy=cx+19.58*math.cos(angle),24+19.58*math.sin(angle)
        s+=screw(sx,sy) if i%3==0 else circ(sx,sy,.72,'edge','2b1912',.35)
s+=rect(52,12,6,24,'hide',2,'brass')+rect(52,17,6,13,'face',1)
s+=rect(14,47,82,12,'edge',4,'070809',.7)+rect(16,47.7,78,10,'101116',3)
defs+='<mask id="port"><rect width="110" height="64" fill="white"/><circle cx="29" cy="24" r="17.6"/><circle cx="81" cy="24" r="17.6"/><rect x="17" y="49" width="76" height="7" rx="2"/></mask>'
s='<g mask="url(#port)">'+s+'</g>'
for cx in (29,81):
    s+=f'<g transform="translate({cx} 24)">'
    for i in range(-4,5):
        y=i*3;x=math.sqrt(17**2-y*y)
        s+=path(f'M{-x} {y}h{3.4 if i%2==0 else 1.8}','-','f4dfb1',.47)
    s+='<g opacity=".32">'+path('M-13 -8Q-7 -18 6 -14Q-3 -14 -9 -7Z','ffffff')+path('M14 -6Q19 3 10 11','-','e6faff',.72)+'</g>'
    s+=path('M-10 -10Q-7 -13 -4 -13','-','fff3dd',.75)+circ(-11,-8,.7,'e9d9c0')
    s+=rect(-9,4,18,9,'face',1.4,'brass',.7)
    if cx==29:s+=path('M0 -9Q-1.5 -6 -3 -4a3.4 3.4 0 1 0 6 0Z','fce5c7','59211a',.67)
    else:s+=path('M-.7 -8V-4L-4 0Q-7 1 -6 -3T-2 -7Z M.7 -8V-4L4 0Q7 1 6 -3T2 -7Z','def8fa','19485d',.65)
    s+='</g>'
s+=path('M53 21L54 22L53 22.5Z M57 21L56 22L57 22.5Z','ffb58d')+path('M52.7 24Q55 29 57.3 24','-','ed7457',.64)
for x in (15,92):
    s+=rect(x,48,3,9,'brass',1,'34231d')+rect(x+1,48,1,9,'edge')
s+='<g opacity=".4">'+rect(18,49.4,74,.55,'fbf2cb')+rect(21,55,69,.3,'fff6ea')+'</g>'
s+=circ(55,52.5,5.85,'edge','1c1107',.7)+circ(55,52.5,4.88,'face','946c47')
s+=path('M54 48.6H57.3L55.2 51.8H58L53 56.6L54.3 53.1H52Z','ffce75','ffb940',.2)
save('reservoir',110,64,s,6)
# A worn field journal. The atlas and evidence photos share a fold, thumb notches and a cloth bookmark.
s=rect(2,5,410,224,'hide',8,'130d0d',2)
s+='<g stroke-dasharray="2 1">'+rect(6,9,402,216,'-',6,'ac7858',.65)+'</g>'
for x in [11,211]:
    for i in range(4):s+=rect(x,14-i,193,205-i,'page',2,'785d3e')
    s+=grain(x+2,14,189,198,1650)
s+=rect(205,11,5,209,'brass',1)
for y in (33,51,92,110,151,169,197):
    for x in (201,213):s+=circ(x,y,2.8,'281d14','af8158')
    s+=rect(199,y-1.9,16,3.8,'edge',1.6)
s+=path('M377 7H392V38L385 32L377 38Z','red','7e221d')
for y in range(78,209,15):s+=rect(222,y,171,.42,'ada28a')
for x,y,rot in [(220,46,9)]:
    s+=f'<g opacity=".72" transform="translate({x} {y}) rotate({rot})">'+rect(0,0,24,7,'c8a16a')+'</g>'
s+=rect(220,46,173,25,'face',2,'brass',1)
s+=rect(220,184,173,21,'hide',1,'brass',.65)
save('journal',414,233,s,3)
save('pin',12,18,path('M5 4L6 17L7 4Z','steel')+circ(6,5,4.8,'red','521610')+circ(4.5,3.7,1,'ffe0ae'))
save('slot',18,18,rect(0,0,18,18,'brass',2)+rect(.6,.6,16.8,16.8,'0e0c10',1.7)+rect(1.3,1.4,15.4,15.4,'face',1.5)+path('M3 16H14','-','695436',.4))
save('active',18,18,rect(.5,.5,17,17,'-',2,'ffb362',1.1)+path('M1 5V1H5M13 17H17V13','-','ffe6a5',1))
for name in ['satchel','bench','kiln','container']:
    s=rect(2,2,178,169,'hide',6,'110d0d',1.6)+rect(5,5,172,163,'shade',4,'brass',1)
    s+='<g stroke-dasharray="1.8 1">'+rect(7,7,168,158,'-',3,'b08153',.45)+'</g>'
    for x in (7,175):
        for y in (7,165):s+=screw(x,y)
    s+=rect(8,81,166,85,'hide',3,'brass',.65)+rect(9,142,164,22,'brass',2,'180f09',1)
    s+=grain(8,8,160,154,680)
    if name in ('kiln','bench'):
        for i in range(5):
            a=i*3
            d=f'M{13+a} 72 Q{24+a} 63 {13+a} 49T{19+a} 20Q{29+a} 9 45 21'
            s+=path(d,'-','110b10',3)+path(d,'-','924d3a' if i%2 else 'bb9465',1.9)+path(d,'-','dab783',.36)
        for x,y in [(143,36),(147,59),(39,41)]:
            s+=circ(x,y,8,'edge','110a08')+circ(x,y,6,'face','634734')
            for i in range(7):
                s+=f'<g transform="rotate({i*360/7} {x} {y})">'+path(f'M{x} {y-3}l1 -2','-','daad70',.75)+'</g>'
        s+=path('M78 44H114','-','090907',7)+path('M78 44H114','-','8c4933',3)
    if name=='satchel':
        s+=rect(28,9,53,72,'lcd',3,'brass',1)
        for i in range(9):s+=rect(29,15+i*7,50,.23,'426060')
        for i in range(4):s+=path(f'M{110+i*5} 51q0 11 10 13l15 8','-','904739' if i%2 else '977a54',2.6)
    save(name,182,172,s)
save('icon12',16,16,path('M2 3L5 1Q8 6 11 1L14 3V7L12 6V15H4V6L2 7Z M8 6V13','-','f2dfb9',1.3))
s=rect(3,6,312,200,'hide',14,'0e0909',3)+rect(9,11,300,190,'hide',8,'brass',1)
s+='<g stroke-dasharray="2 1">'+rect(13,15,292,181,'-',5,'bb8651',.55)+'</g>'
s+=grain(13,15,289,175,2400)
for x in [20,159,194,280]:
    s+=rect(x,1,15,37,'hide',3,'brass')+rect(x-2,9,19,9,'edge',2,'241910')+rect(x+2,11,11,4,'301716')
s+=rect(17,18,284,24,'face',3,'brass',.8)+rect(20,52,170,115,'shade',5,'brass',.8)+rect(197,51,101,116,'page',2,'brass')
s+=rect(18,173,282,20,'face',2,'brass')+grain(198,51,98,111,450)
s+=path('M223 48L266 47L268 55L225 57Z','bda16d')
for x in (12,305):
    for y in (15,194):s+=screw(x,y)
save('bag',318,210,s)
s=rect(0,0,170,113,'hide',5,'brass')+grain(2,2,165,108,1250)
s+=path('M3 7V80Q85 132 167 80V7Z','hide','c79a60',1)
s+=rect(73,0,24,111,'hide',2,'8e643d')+rect(69,75,32,22,'edge',4,'170b08')+rect(72,78,26,16,'hide',3)+screw(85,86)
save('flap',170,113,s)
save('flame',14,24,path('M7 23Q-3 21 3 7L5 13Q9 6 6 1Q22 19 7 23Z','c5421b')+path('M7 22Q3 17 8 11Q14 19 7 22Z','ffc051'))
