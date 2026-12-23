"""Synthesize short, quiet clusters of rising bubbles. Requires ffmpeg."""
import math,random,struct,json,subprocess
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/fairmont'
manifest=json.loads((root/'sounds.json').read_text())
for i,name in enumerate(['gurgle','aerate']):
    rng=random.Random(206+i)
    audio=[0.]*22050
    for n in range(5+i):
        offset=int((n*.063+rng.random()*.024)*44100)
        f=(185+170*i)*(1+rng.random()*.48)
        for j in range(4300):
            t=j/44100
            phase=math.tau*f*(t+3.9*t*t)
            env=(1-math.exp(-510*t))*math.exp(-41*t)
            audio[offset+j]+=env*(.43*math.sin(phase)+.08*math.sin(phase*2)+.031*rng.uniform(-1,1))
    data=struct.pack('<'+'h'*len(audio),*(int(v*32000) for v in audio))
    subprocess.run(['ffmpeg','-loglevel','error','-y','-f','s16le','-ar','44100','-ac','1','-i','pipe:0','-c:a','libvorbis','-q:a','4',str(root/'sounds'/(name+'.ogg'))],input=data,check=True)
    manifest[name]={'sounds':['fairmont:'+name]}
(root/'sounds.json').write_text(json.dumps(manifest,indent=2)+'\n')
