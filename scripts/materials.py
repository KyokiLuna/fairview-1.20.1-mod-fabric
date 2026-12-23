"""Generate tiling material swatches for the room models. Pure procedural game assets."""
import math,random,struct,zlib
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/fairmont/textures/block'
root.mkdir(exist_ok=True,parents=True)
swatches={'walnut':'472e24','oak':'a7724b','pine':'976449','birch':'d6af80','porcelain':'d3cfc2','mint':'699589','wine':'873b40','navy':'364054','teal':'2b6666','plum':'603e59','blue':'627c93','tea':'977155','olive':'727450','silver':'9a9b95','cream':'ead9b9'}
def chunk(k,d):
    return struct.pack('>I',len(d))+k+d+struct.pack('>I',zlib.crc32(k+d))
for name,color in swatches.items():
    r=random.Random(name)
    out=bytearray()
    for y in range(32):
        out.append(0)
        for x in range(32):
            if name in ('walnut','oak','pine','birch'):
                delta=math.sin(x*.49+y*.15)+math.cos(y*.581+x*.162)
                value=round(6*math.sin(x*1.97+delta)+3*math.cos(.39*x+delta)+r.randrange(-3,4))
            elif name in ('porcelain','silver','mint'):
                value=round(4*math.cos((x+y)*.1963))+r.randrange(-2,3)
                if name=='silver':value+=4*(y%2)
            else:
                value=r.randrange(-4,5)+(-4 if (x+y)%2 else 5)+(-6 if x%16==1 else 0)
            out.extend(max(0,min(255,c+value)) for c in bytes.fromhex(color))
    (root/(name+'.png')).write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',32,32,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(out,9))+chunk(b'IEND',b''))
