// Blockbench construction study. Coordinates are in sixteenths of a block.
// Hoodie, footwear and trouser palette taken from the uploaded Fairmont night skin.
const zlib = require('node:zlib');
const W=256, pixels=Buffer.alloc(W*W*4), uv={}, groups=[], parts=[];
let seed=374818;
function rnd(){seed=(Math.imul(1664525,seed)+1013904223)>>>0; return seed/4294967296}
function plot(x,y,h,d=0){
 const off=(Math.floor(x)+Math.floor(y)*W)*4;
 for (let i=0;i<3;i++) pixels[off+i]=Math.max(0,Math.min(255,(parseInt(h.slice(2*i,2*i+2),16)+d)|0));
 pixels[off+3]=255;
}
function patch(name,l,t,w,h,painter){
 uv[name]=[l,t,l+w,t+h];
 for(let y=0;y<h;y++)for(let x=0;x<w;x++){
  const c=painter(x,y,w,h);plot(x+l,y+t,...(Array.isArray(c)?c:[c]))
 }
}
const palette={skin:'f2e9df',bone:'d2c1b8',ash:'918691',hair:'181620',black:'090911',ink:'0c0c13',charcoal:'2a2935',eye:'fffde8',steel:'b6c0c9',shine:'edf3f0',iron:'5e6773',trousers:'2e3241',seam:'191823',toe:'262935',heel:'141520',sole:'adb1b8',laces:'c0bfc2',milk:'f4f1e8',cloth:'ebe8de',shadow:'bdbdc0',pocket:'d5d3d0',thread:'797581',red:'772935',rust:'52212a',brass:'98836a'};
Object.entries(palette).forEach(([key,c],i)=>patch(key,56+(i%12)*16,Math.floor(i/12)*16,12,12,()=>[c,0]));
// The white of each eye is fixed on the skin. The pupils are separate pieces.
patch('face',0,0,48,48,(x,y)=>{
 let u=x-23.5, r=Math.abs(u),a=Math.abs(r-10.35),v=y-22+(u>0?.4:0);
 let d=Math.max(0,r-17)*3.1+Math.max(0,y-40)*3.4;
 let base=['f3ece3',-d+(rnd()-.5)*5];
 if(y<8+r*.19)base=['b7acb0',-d];
 else if(y<10+r*.19)base=['dbced0',-d];
 if(r>18&&y>27&&y<34)base=['d9c5bf',-d*.4];
 if((y===29&&r<1.8)||(y===28&&r<3))base='bdabaa';
 if((y===30&&r<1.8)||(y===27&&r<1.5))base='fff7e9';
 let dist=Math.hypot(a*.89,v*1.04)+.26*(rnd()-.5);
 if (dist<10&&v<8.7) base='d4c6c5';
 if (dist<8.6&&v<7.1) base='918088';
 if (dist<7.5) base='403340';
 if (dist<6.6) base='150f1c';
 if (dist<5.8) base='090912';
 if (Math.hypot(a*.95,v)<4.5) base='ae9893';
 if (Math.hypot(a*.95,v)<3.95) base='fffcec';
 if (v>5&&v<10&&[12.5,15.5].includes(r))base=v<7?'55434a':'bd9992';
 // Jagged, upward curling smile. Short, irregular enamel highlights against garnet.
 let edge=r/21, b=y-(37.9-8.9*edge*edge)+(u<0?.35:-.15), wide=Math.max(.48,4.4*(1-edge*edge));
 if(r<22&&Math.abs(b)<wide+2.7)base=['c49b97',rnd()*6-3];
 if(r<22.6&&Math.abs(b)<wide+1.6)base='963b43';
 if(r<22.6&&Math.abs(b)<wide+.55)base='661c2b';
 if(r<21&&Math.abs(b)<wide-.2)base='270f1b';
 if(r<19.6&&Math.abs(b)<wide-.75)base='120e19';
 if(r<16.5&&b> -wide+.4&&b<-.15)base=[(x%3===0&&b>-1.6)?'af8b84':b<-2.4?'d4b7a4':'f4dfc9',rnd()*6-3];
 if(r<13.8&&b>1.65&&b<wide-.9)base=x%3===1?'9e6a64':'c8a18d';
 if(r>18&&r<22&&Math.abs(b)<.8)base='401321';
 if((x===3&&y>31&&y<35)||(x===42&&y>32&&y<34)||(x===7&&y>35&&y<38))base='a25150';
 return base;
});
function cloth(x,y,w,h,c){
 const edge=Math.min(x,w-1-x);
 let dark=edge===0?-20:edge===1?-10:0;
 if (y===0||y>=h-2)dark-=10;
 if((y===h-5-Math.floor(edge/2)||y===h-8+Math.floor(edge/2))&&edge<w*.33)dark-=22;
 if(y===h-4-Math.floor(edge/2)&&edge<w*.33)dark+=12;
 return [c,dark*.85+(rnd()-.5)*7]
}
function stains(x,y,pts,base){
 for(let [cx,cy,s] of pts) {
  const d=Math.hypot(x-cx,(y-cy)*.89)+rnd()*1.7;
  if(d<s)return d<s*.55?'5d232d':(rnd()>.29?'81323a':'9f4a49');
  if(d<s+1.4&&rnd()<.48)return 'bc8680';
  if(d<s+5&&rnd()<.047)return '9b4342';
 }
 return base;
}
patch('sweater',0,54,36,42,(x,y,w,h)=>{
 let c=cloth(x,y,w,h,'eeeae2');
 if (y<3 || y<7&&Math.abs(x-17.5)>9+y) c='ccc8c7';
 if(Math.min(x,w-1-x)<2&&y>10&&y<29)c='c8c4c4';
 if(Math.abs(x-17.5)<1)c='d2ced0';
 return stains(x,y,[[7,18,3.6],[9,22,1.4],[13,29,2.6],[23,33,1.7],[29,32,2.2]],c);
});
patch('plain',42,54,32,40,(...p)=>cloth(...p,'ece8e0'));
patch('sleeve',76,54,16,24,(...p)=>cloth(...p,'eae7df'));
patch('worn',96,54,16,24,(x,y,w,h)=>stains(x,y,[[3,19,4],[8,23,2.6],[10,14,2.1]],cloth(x,y,w,h,'eae7df')));
patch('knit',116,54,16,6,(x,y,w,h)=>['ccc9ca',-13*(x%2)+(rnd()-.5)*7]);
patch('hem',116,65,16,6,(x,y,w,h)=>stains(x,y,[[4,6,4]],['ccc9ca',-13*(x%2)]));
patch('pouch',138,54,27,13,(x,y,w,h)=>{
 let c=cloth(x,y,w,h,'dbd8d4');
 if(Math.min(x,w-x-1)===6-Math.floor(y/1.5))c='98939a';
 if(Math.min(x,w-x-1)===7-Math.floor(y/1.5))c='f4f1e8';
 return stains(x,y,[[3,2,2.6],[21,8,1.8]],c)
});
patch('locks',174,54,18,35,(x,y,w,h)=>{
 let v=[-9,-4,-2,-5,0,3,4,-5,-8,-1,1,2,-5,2,0,-9,0,-4][x];
 return ['1b1923',v+(y<3?-4:Math.abs(y-10-x%3)<3?8:0)-y/5+rnd()*2]
});
patch('crown',197,54,24,25,(x,y,w,h)=>['191721',x%5===0?-6:x%3===1?2:0]);
patch('jeans',224,54,16,28,(x,y,w,h)=>{
 let [c,d]=cloth(x,y,w,h,'2e3241');
 if(x===2||x===14)return ['202330',rnd()*4];
 if(y<=4&&x+y===8)return '454553';
 return [c,d*.64]
});
patch('shoe',0,101,14,11,(x,y)=>[y===10?'676678':x>2&&x<11&&[1,4,7].includes(y)?'acacb3':'21212c',rnd()*5]);
patch('blade',20,101,8,24,(x,y)=>[x===0?'fcf8e9':x<3?'c1c8cf':x>6?'596879':'8797a6',(y+x)%14===2?23:0]);
function chunk(tag,b) {
 const a=Buffer.alloc(b.length+12); a.writeUInt32BE(b.length);a.write(tag,4);b.copy(a,8);a.writeUInt32BE(zlib.crc32(a.subarray(4,b.length+8)),b.length+8);return a
}
const ihdr=Buffer.alloc(13);ihdr.writeUInt32BE(W);ihdr.writeUInt32BE(W,4);ihdr[8]=8;ihdr[9]=6;
const raw=Buffer.concat(Array.from({length:W},(_,i)=>Buffer.concat([Buffer.from([0]),pixels.subarray(i*W*4,(i+1)*W*4)])));
const png=Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',ihdr),chunk('IDAT',zlib.deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]);
function group(name,parent,origin,rotation=[0,0,0]){groups.push({name,parent,origin,rotation}); return name}
const clean=a=>a.map(x=>+x.toFixed(4));
function cube(group,name,center,size,m,rotation=[0,0,0],pivot=center,front=m){
 const from=clean(center.map((n,i)=>n-size[i]/2)),to=clean(center.map((n,i)=>n+size[i]/2));
 parts.push({group,element:{name:group+'_'+name,from,to,origin:clean(pivot),rotation},faces:['north','south','east','west','up','down'].map(face=>({face,uv:uv[face==='north'?front:m]}))})
}
const root=group('body','root',[0,0,0]);
const pelvis=group('pelvis',root,[0,13.6,0]);
const chest=group('chest',pelvis,[0,14.3,0],[2,-4,0]);
const neck=group('neck',chest,[0,23.5,0]);
const head=group('head',neck,[0,24.4,0],[-4,6,-5]);
cube(pelvis,'hips',[0,13.5,0],[6.7,2.2,3.6],'trousers');
cube(chest,'sweatshirt',[0,19.05,0],[7.65,10.3,4.42],'plain',[0,0,0],undefined,'sweater');
cube(chest,'lowerfold',[0,14.45,0],[7.87,1.4,4.57],'cloth');
cube(chest,'ribbing',[0,13.34,0],[7.48,.94,4.22],'knit');
cube(chest,'pocket',[0,16.64,-2.29],[5.86,2.71,.26],'pocket',[0,0,0],undefined,'pouch');
cube(chest,'pocketseam',[0,15.27,-2.3],[5.9,.17,.26],'shadow');
cube(neck,'throat',[0,24.28,-.15],[3.22,2.37,3.07],'bone');
const hood=group('hood',chest,[0,23.8,1.86],[-7,0,0]);
cube(hood,'back',[0,21.89,2.83],[8.54,4.65,2.28],'pocket');
cube(hood,'tip',[0,19.48,2.83],[5.9,1.05,1.68],'shadow');
cube(hood,'fold',[0,20.27,3.87],[6.88,.72,.55],'cloth',[0,0,3]);
cube(hood,'inside',[0,24.22,2.82],[8.67,1.26,2.76],'thread');
cube(head,'skin',[0,28.51,-.25],[7.66,7.72,6.9],'skin',[0,0,0],undefined,'face');
cube(head,'nape',[0,28.87,2.96],[8.18,8.14,1.78],'crown');
cube(head,'hairline',[0,32.1,-.08],[8.2,1.61,7.96],'hair');
cube(head,'crown',[0,32.98,-.04],[6.74,.64,6.89],'crown',[0,0,3]);
for(let side of [-1,1]) {
 const sideN=side<0?'right':'left', F=(x,y,z)=>[x*side,y,z];
 const eyes=group('pupil_'+sideN,head,F(1.661,28.76,-3.72));
 cube(eyes,'iris',F(1.624,28.76,-3.722),[.71,.91,.086],'black');
 cube(eyes,'glint',F(1.624,28.76,-3.722).map((x,i)=>x+[-.135,.205,-.057][i]),[.17,.17,.056],'eye');
 cube(head,'temple_'+sideN,F(3.825,29.92,-.28),[1.06,5.58,7.24],'locks',[0,0,side*3]);
 const hair=group('hair_'+sideN,head,F(3.68,31.42,-2.37));
 cube(hair,'earlock',F(3.91,28.4,-3.37),[1.09,6.82,1.4],'locks',[2,-5*side,7*side]);
 cube(hair,'point',F(4.31,25.16,-3.46),[.61,2.26,.94],'locks',[6,0,12*side]);
 cube(hair,'side',F(4.03,27.35,-.61),[1.35,6.57,3.55],'locks',[-4,0,9*side]);
 cube(hair,'flick',F(4.68,25.18,-.52),[1.14,3.77,2.42],'locks',[-17,0,21*side]);
 cube(hair,'back',F(3.96,27.31,2.07),[1.41,7.3,3.18],'locks',[-9,0,8*side]);
 cube(hair,'ends',F(4.55,24.85,2.46),[.8,3.3,2.22],'locks',[-22,0,19*side]);
 cube(hood,'wing_'+sideN,F(3.25,23.71,.19),[2.35,1.98,5.53],'pocket',[-6,0,-11*side]);
 cube(chest,'neckline_'+sideN,F(2.11,23.86,-1.92),[4.65,1.65,1.56],'cloth',[0,-4*side,18*side]);
 cube(chest,'lining_'+sideN,F(2.13,23.16,-1.99),[4.76,.41,1.52],'shadow',[0,-4*side,18*side]);
 cube(chest,'rivet_'+sideN,F(1.97,23.8,-2.733),[.57,.53,.16],'thread');
 let len=side===1?3.68:4.41;
 let cord=group('cord_'+sideN,chest,F(1.97,23.8,-2.85),[4,0,-side*5]);
 cube(cord,'string',F(1.97,23.8-len/2,-2.85),[.24,len,.24],'milk');
 cube(cord,'end',F(1.97,23.8-len,-2.85),[.28,.54,.28],'iron');
 // Arms, sleeves and individually pivoted fingers
 let upper=group('arm_'+sideN,chest,F(4.98,23.02,0),[side*4,0,side*8]);
 cube(upper,'shoulder',F(5.27,21.34,.01),[3.34,5.48,4.28],'sleeve',[0,0,side*-1]);
 cube(upper,'seam',F(5.28,23.52,.01),[3.41,.42,4.36],'pocket');
 let lower=group('forearm_'+sideN,upper,F(5.29,18.95,.04),[side<0?10:14,side*-3,-side*11]);
 cube(lower,'sleeve',F(5.3,16.73,0),[3.26,5.12,4.07],side<0?'worn':'sleeve');
 cube(lower,'fold',F(5.3,18.09,.04),[3.45,.76,4.24],'pocket',[2,0,-side*4]);
 cube(lower,'cuff',F(5.3,13.84,-.04),[2.8,1.3,3.41],side<0?'hem':'knit');
 let hand=group('wrist_'+sideN,lower,F(5.3,13.45,0),[side<0?-13:1,0,-side*3]);
 cube(hand,'palm',F(5.32,12.74,-.12),[1.86,1.5,2.37],'bone');
 for(let k=0;k<4;k++){
  let finger=group('finger_'+sideN+'_'+k,hand,F(5.64,12.27,-.97+k*.584),[0,0,side*(side<0?-25:-12-k)]);
  cube(finger,'digit',F(5.64,11.75+(k===3?.1:0),-.97+k*.584),[.85,1.32-(k===3?.21:0),.54],'skin');
  cube(finger,'tip',F(5.38,11.21+(k===3?.19:0),-.97+k*.584),[1.1,.51,.52],'bone',[0,0,side*14]);
 }
 cube(hand,'thumb',F(4.56,12.39,-1.06),[.84,1.46,.87],'skin',[21,0,-side*10]);
 if(side<0) {
  let grip=group('knife',hand,F(5.12,11.88,-.02),[-28,0,-4]);
  cube(grip,'handle',F(5.12,11.83,.07),[.6,.75,4.32],'black');
  cube(grip,'butt',F(5.12,11.83,2.18),[.66,.81,.38],'iron');
  cube(grip,'guard',F(5.12,11.83,-2.15),[.69,1.54,.39],'iron');
  cube(grip,'spine',F(5.12,11.62,-4.67),[.21,1.27,4.87],'blade');
  cube(grip,'edge',F(5.12,11.01,-4.55),[.2,.22,4.55],'shine');
  cube(grip,'tip',F(5.12,11.99,-7.58),[.18,.53,1.36],'steel');
  cube(grip,'point',F(5.12,12.15,-8.35),[.187,.205,.56],'steel');
  cube(grip,'wedge',F(5.12,11.5,-7.23),[.19,.61,.74],'steel');
  cube(grip,'bevel',F(5.12,11.49,-7.53),[.207,.36,1.87],'shine',[34,0,0]);
 }
 const thigh=group('thigh_'+sideN,pelvis,F(1.82,13.34,0),[-4*side,side*-5,side*3]);
 cube(thigh,'leg',F(1.82,10.36,0),[3.56,6.3,3.74],'jeans');
 const shin=group('shin_'+sideN,thigh,F(1.82,7.54,0),[-5,0,-side]);
 cube(shin,'leg',F(1.82,5.09,.02),[3.46,5.65,3.64],'jeans');
 cube(shin,'fold',F(1.82,3.04,.02),[3.62,.78,3.82],'trousers',[4,0,-3*side]);
 const foot=group('ankle_'+sideN,shin,F(1.82,1.96,.06),[5+4*side,0,-side*2]);
 cube(foot,'ankle',F(1.82,1.76,.02),[3.58,1.98,3.78],'toe',[0,0,0],undefined,'shoe');
 cube(foot,'laces',F(1.82,1.69,-1.92),[2.15,1.73,.7],'shoe',[29,0,0]);
 cube(foot,'toe',F(1.82,1,-2.08),[3.6,.99,2.48],'seam');
 cube(foot,'rubber',F(1.82,.52,-.64),[3.78,.5,5.74],'sole');
 cube(foot,'tread',F(1.82,.15,-.64),[3.78,.34,5.74],'heel');
}
const fringe=group('fringe',head,[0,32,-3.64]);
for(const [i,x,y,w,h,a,z] of [[1,-2.75,31.36,2.2,3.47,-21,-3.87],[2,-1.46,31.85,2.63,2.86,-23,-3.99],[3,-1.52,30.59,1.26,2.25,-24,-4.18],[4,-.05,31.48,1.68,3.29,-19,-4.12],[5,-.62,29.77,.67,2.06,-14,-4.15],[6,1.35,31.73,1.6,2.34,27,-3.97],[7,2.85,31.2,1.78,3.62,19,-3.83],[8,3.26,29.74,.7,2.06,8,-4.18]]){
 cube(fringe,'tuft_'+i,[x,y,z],[w,h,.82],'locks',[3,0,a]);
}
const keys=rows=>rows.map(([time,x,y,z])=>({time,rotation:[x,y,z]}));
const anim={name:'jeff.night_listen',loop:true,animation_length:6,bones:{
 chest:keys([[0,0,0,0],[1.6,-1,0,0],[3.2,.3,0,0],[4.8,-.7,0,0],[6,0,0,0]]),
 head:keys([[0,0,0,0],[1.75,.3,0,0],[1.96,1,-24,6],[2.6,1,-24,6],[3.15,-2,-26,13],[4.7,-2,-26,13],[5.4,0,0,0],[6,0,0,0]]),
 fringe:keys([[0,0,0,0],[1.77,0,0,0],[2,1,4,-5],[2.39,0,0,0],[4.76,0,0,0],[5.4,1,-3,4],[5.77,0,0,0],[6,0,0,0]]),
 wrist_right:keys([[0,0,0,0],[1.85,0,0,0],[2.44,14,8,3],[4.88,14,8,3],[6,0,0,0]])}};
for(const side of ['left','right']){
 anim.bones['pupil_'+side]=[[0,0],[1.58,0],[1.66,-.24],[1.87,-.24],[2.02,0],[4.56,0],[4.68,.22],[5.39,0],[6,0]].map(([time,x])=>({time,position:[x,0,0]}));
 anim.bones['cord_'+side]=keys([[0,0,0,0],[1.82,0,0,0],[2.08,5,0,5],[2.48,1,0,-3],[3.02,0,0,1],[3.62,0,0,0],[6,0,0,0]]);
}
console.log(JSON.stringify({groups,parts,texture:'data:image/png;base64,'+png.toString('base64'),anim}));
