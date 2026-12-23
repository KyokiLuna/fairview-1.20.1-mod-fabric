"""Paint layers for the front faces of the Blockbench field equipment."""
from instruments import *
art=base/'art/field';art.mkdir(exist_ok=True)
def layer(name,w,h,s):
    f=art/(name+'.svg')
    f.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}"><defs>'+defs+'</defs>'+s+'</svg>')
    subprocess.run(['rsvg-convert','-z','4','-o',str(f.with_suffix('.png')),str(f)],check=True)
# Survey sheet. Projection matches Journal mapX and mapY. North is up.
s=rect(0,0,176,141,'e2d2a6')
for x,y in [(2,8),(49,72),(135,38),(72,129),(168,115),(128,134)]:
    for k in range(4,56,3):
        pts=[]
        for j in range(55):
            a=j*math.pi/27;r=k*(1+.09*math.sin(a*5+x)+.18*math.cos(a*3+y))
            pts.append(f'{x+math.cos(a)*r:.1f} {y+math.sin(a)*r*.75:.1f}')
        s+=path('M'+'L'.join(pts),'-','c6ae7d',.28)
for x in range(8,176,16):s+=rect(x,0,.28,141,'b5a579')
for y in range(6,141,16):s+=rect(0,y,176,.28,'b5a579')
for x,y,w,h in [(3,17,21,10),(9,30,16,7),(60,39,10,12),(92,11,6,15),(125,16,5,12),(155,22,15,5),(156,99,12,6),(67,105,5,15),(97,123,10,11),(146,131,19,6),(10,105,10,5)]:
    s+=f'<ellipse cx="{x}" cy="{y}" rx="{w}" ry="{h}" fill="#acaf7a"/>'
    for j in range(int(w*h/10)+2):
        a=rng.random()*6.28;l=rng.random()**.5;u=x+math.cos(a)*l*w;v=y+math.sin(a)*l*h
        s+=f'<g transform="translate({u:.1f} {v:.1f})">'+path('M0 -3L-1.3 -.4H-.6L-2 2H2L.7 -.4H1.3Z','4c674c','ede0bb',.3)+path('M0 1v2','-','3c4733')+'</g>'
shore='M109 119Q116 110 125 115T138 120Q145 129 129 131T107 128Q105 122 109 119Z'
s+=path(shore,'-','f5e0ad',3)+path(shore,'789e97','355956',.9)
for x,y in [(113,122),(122,125),(130,121),(116,128),(122,118)]:s+=path(f'M{x} {y}q2 1 4 0t4 0','-','e6e2be',.5)
# Paved avenue and arterial, then drives, footpaths and pier.
roads=['M-1 71H178','M79 -1V144']
for w,c in [(8,'896c4d'),(6.6,'fff3ce')]:
    for d in roads:s+=path(d,'-',c,w)
for d in roads:s+='<g stroke-dasharray="2 2">'+path(d,'-','a18460',.45)+'</g>'
for d in ['M4 112H62Q72 112 79 103','M89 53H164V71','M34 71V44','M20 71V92M36 71V90M59 71V92M136 71V90M159 71V95','M79 34H58V18','M90 104H119V82','M106 53V18M141 53V18','M79 114L101 120']:
    s+=path(d,'-','a08461',3.6)+path(d,'-','fcf0cd',2.6)
s+='<g stroke-dasharray="1 1.65">'+path('M11 35Q27 25 43 27T58 20M104 97Q122 102 130 113M145 88Q157 102 152 110M40 95Q37 111 52 120','-','835334',.85)+'</g>'
def roof(x,y,w,h,c='98513a'):
    return rect(x+1,y+1,w,h,'937c55')+rect(x,y,w,h,c,.3,'49392d',.65)+path(f'M{x} {y}h{w}l-2 {h/2}h-{w-4}Z','c99065','654932',.4)+path(f'M{x} {y+h}l2 -{h/2}h{w-4}l2 {h/2}','-','613c32',.45)
for x,y in [(13,89),(29,88),(52,89),(130,88),(153,89),(100,13),(136,13),(97,119)]:s+=roof(x,y,11,7)+roof(x+9,y+4,4,5)
for x in range(94,164,13):s+=roof(x,39,11,9,'695747')+rect(x,48,11,1.7,'a54c37')+''.join(rect(x+j,48,1,1.7,'f6e6bf') for j in range(1,11,2))
s+=roof(21,35,20,12)+roof(23,43,7,6)+roof(49,10,21,12,'66554a')+roof(54,18,9,6)+roof(10,118,46,13,'5c645c')+roof(145,108,13,8,'4b5951')
s+=path('M104 123h9','-','66412d',2)
for j in range(7):s+=rect(105+j,122,.55,2,'be9566')
for x,y,d in [(31,41,'M-4 0L0 -4L4 0H3V3H1V0H-1V3H-3V0Z'),(59,16,'M0 3V-4H4L3 -2H0M-3 3H3'),(33,124,'M-1 -3H1V-1H3V1H1V3H-1V1H-3V-1H-1Z'),(151,112,'M-3 -3L0 -2L3 -3V0Q3 2 0 4Q-3 2 -3 0Z'),(124,43,'M-3 -1H3L2 3H-2ZM-2 -1L0 -4L2 -1')]:
    s+=circ(x,y,5.1,'f8edca','5c4a39',.65)+f'<g transform="translate({x} {y})">'+path(d,'8c2d20' if y==124 else '354634','354634',.5)+'</g>'
# Eight-point compass, quartered scale bar, survey border.
s+=circ(157,15,11,'f2e3bc','69462f',.6)+circ(157,15,8.8,'-','94774c',.4)
for i in range(8):
    r=10 if i%2==0 else 6
    s+=f'<g transform="translate(157 15) rotate({45*i})">'+path(f'M-2 0L0 -{r}V0Z','a03625' if i==0 else '373627','393126',.38)+path(f'M2 0L0 -{r}V0Z','efdeb6','393126',.38)+'</g>'
s+=circ(157,15,1.5,'brass')+txt(142,10,'N',6,'472f24')
s+=grain(1,1,174,139,1400)+rect(.6,.6,174.8,139.8,'-',1,'49392b',1)+rect(2,2,172,137,'-',1,'675237',.32)
for i in range(4):s+=rect(5+i*4,134,4,1.7,'3d3828' if i%2==0 else 'fdf1cf',0,'4a3928')
layer('survey',176,141,s)
layer('trail',176,22,panel(176,22)+rect(8,4,160,13,'lcd',1,'75634b')+rect(111,5,.55,11,'846644'))
layer('heading',12,12,path('M6 1L11 11L6 9L1 11Z','183f43','fff3cd',1.2))
layer('arrival',14,14,circ(7,7,6.1,'803028','fff3c9',1.1)+path('M4 7L6 9L10 5','-','fff7d8',1.5))
layer('beacon',10,10,circ(5,5,4.4,'932c24','fff3cd',1)+circ(5,5,1.25,'fff2cc'))
layer('faceplate',212,37,panel(212,37))
for i,(title,sub,color,symbol) in enumerate([('BLOOD','BRAIN','f88375','M0 -6Q-1 -4 -3.4 0A4 4 0 1 0 3.4 0Z'),('OXYGEN','LUNGS','8cdded','M-.6 -5V-1Q-2 -5 -4 0T-1 4L-.6 -1M.6 -5V-1Q2 -5 4 0T1 4L.6 -1'),('BLEED','HEART','f9cc7d','M-4 -4H-1V-2H1V-4H4V4H1V2H-1V4H-4ZM-1 -1H1V1H-1Z')]):
    s=rect(.4,.4,65.2,30.2,'lcd',2,'9d805a',.65)+rect(1,18,64,12,'242523',1)+rect(1,17.5,64,.55,'77603f')
    s+=circ(10,9,7,'101416','957752',.55)+f'<g transform="translate(10 9)">'+path(symbol,color,color,.45)+'</g>'
    s+=txt(30,11.1,title,5.15,color)+txt(15,26.3,sub,5.25,'e3d2b0')+rect(28,22,34,5,'0b1111',1,'605742',.4)
    layer('glass'+str(i),66,31,s)
layer('brand',124,20,rect(.5,.5,123,19,'hide',2,'b49362')+path('M6 14L14 5L19 11L23 7L30 14Z','bc995e','e2bc7b')+path('M8 15H31','-','cab584')+txt(76,13,'WOODS   •   KIT',8,'f3ddaa')+screw(119,10))
layer('grip',146,20,rect(.5,.5,145,19,'lcd',2,'97784b')+rect(3,2.5,17,15,'brass',2)+path('M8 15L5 9Q5 7 7 9L8 10V5Q9 4 10 6V4Q11 3 12 5Q13 3 14 6Q16 5 16 7V12L14 15Z','211b16','211b16')+rect(23,4,.5,12,'957344')+screw(141,10))
layer('caretag',146,14,rect(.5,.5,145,13,'d4bd91',1,'775e41')+path('M6 6H9V3H11V6H14V8H11V11H9V8H6Z','8c3022')+txt(33,9.3,'CARE',6,'513823')+rect(53,2,.6,10,'92724a'))
# Inserts printed on the notes page. Live text is kept inside separate blank regions.
s=rect(.6,.6,173,105,'e4d5af',1,'785b3c',.7)+grain(2,2,168,99,540)
s+=rect(4,4,166,43,'f2e7ca',1,'b69e74')+path('M4 4V47','-','973625',1.75)
s+=txt(34,14,'CURRENT LEAD',6,'8c2d21')+path('M64 12H163','-','997853',.5)
s+=rect(4,51,166,49,'d7c6a0',2,'9a815e')+path('M5 64H169','-','99805a',.45)
s+=rect(7,53,10,9,'face',1,'a8835c')+txt(12,60,'E',6)+txt(39,60,'SATCHEL',6,'45311c')
s+=path('M156 54l2 -2 7 7 -2 2z','6b5337')+screw(164,56)
layer('notes',174,106,s)
s=rect(1,1,210,36,'ccb892',2,'745638')+rect(4,4,202,29,'f0e3bf',1,'937145')+path('M10 4V33','-','b47057',.7)
layer('summary',212,38,s)
layer('boundkey',14,12,rect(.5,.5,13,11,'brass',2,'171818')+rect(1.5,1,11,9,'f3dfb8',1,'9c7b51'))
