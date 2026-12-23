"""Extract only the built terrain. Requires nbtlib. Never imports entity, inventory or player data."""
from pathlib import Path
import io,sys,gzip,struct,zlib,zipfile,nbtlib
target=Path(__file__).resolve().parents[1]/'src/main/resources/fairview.bin.gz'
states={}
blocks=bytearray()
with zipfile.ZipFile(sys.argv[1] if len(sys.argv)>1 else '../Fairmont-Avenue-II-Prism.zip') as source:
    for name in sorted(source.namelist()):
        if not name.startswith('.minecraft/saves/Fairmont/region/') or not name.endswith('.mca'):continue
        data=source.read(name)
        for i in range(0,4096,4):
            pos=int.from_bytes(data[i:i+3],'big')*4096
            if not pos:continue
            length=int.from_bytes(data[pos:pos+4],'big')
            assert data[pos+4]==2
            chunk=nbtlib.File.parse(io.BytesIO(zlib.decompress(data[pos+5:pos+4+length])))
            x,z=int(chunk['xPos'])*16,int(chunk['zPos'])*16
            if not (-128<=x<128 and -112<=z<112):continue
            for section in chunk['sections']:
                y=16*int(section['Y'])
                if y<48 or 'block_states' not in section:continue
                palette=[]
                for item in section['block_states']['palette']:
                    k=str(item['Name'])
                    if 'Properties' in item:k+='['+','.join(f'{a}={b}' for a,b in sorted(item['Properties'].items()))+']'
                    palette.append(k)
                if palette==['minecraft:air']:continue
                words=list(map(int,section['block_states'].get('data',[])))
                bits=max(4,(len(palette)-1).bit_length())
                span=64//bits
                for idx in range(4096):
                    h=y+(idx>>8)
                    if h<62:continue
                    key=palette[0 if not words else words[idx//span]>>((idx%span)*bits)&((1<<bits)-1)]
                    if key=='minecraft:air' and h>=64:continue
                    if key==('minecraft:grass_block[snowy=false]' if h==63 else 'minecraft:dirt') and h<=63:continue
                    assert 'command_block' not in key
                    blocks+=struct.pack('>hhhH',x+(idx&15),h,z+(idx>>4&15),states.setdefault(key,len(states)))
buf=bytearray(struct.pack('>H',len(states)))
for name in states:buf+=struct.pack('>H',len(name))+name.encode('ascii')
buf+=struct.pack('>I',len(blocks)//8)+blocks
target.write_bytes(gzip.compress(buf,mtime=0))
print(len(states),'states',len(blocks)//8,'placements',target.stat().st_size,'bytes')
