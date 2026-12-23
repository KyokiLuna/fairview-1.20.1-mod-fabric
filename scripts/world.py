"""Read only the original block regions and world metadata. Omit the old story, player actors and packs."""
import pathlib,sys,gzip,zipfile,struct
def build(source,target):
    target=pathlib.Path(target)
    target.mkdir(parents=True,exist_ok=False)
    with zipfile.ZipFile(source) as z:
        base='.minecraft/saves/Fairmont/'
        meta=gzip.decompress(z.read(base+'level.dat'))
        def swap(old,new):
            nonlocal meta
            if meta.count(old)!=1:raise ValueError("Expected Fairmont II level.dat")
            meta=meta.replace(old,new)
        key=b'Enabled\x08\x00\x00\x00'
        swap(key+b'\x02\x00\x07vanilla\x00\rfile/fairmont',key+b'\x01\x00\x07vanilla')
        swap(b'GameType\x00\x00\x00\x02',b'GameType\x00\x00\x00\x00')
        def string(s):return struct.pack('>H',len(s))+s
        pos=meta.index(b'LevelName')+9
        length=struct.unpack_from('>H',meta,pos)[0]
        swap(b'LevelName'+meta[pos:pos+2+length],b'LevelName'+string(b'Fairmont  /  The Last Window'))
        swap(b'doDaylightCycle'+string(b'false'),b'doDaylightCycle'+string(b'true'))
        swap(b'doWeatherCycle'+string(b'false'),b'doWeatherCycle'+string(b'true'))
        (target/'fairmont.campaign').write_text("Campaign v1\n")
        (target/'level.dat').write_bytes(gzip.compress(meta,mtime=0))
        (target/'region').mkdir()
        for name in z.namelist():
            if name.startswith(base+'region/') and name.endswith('.mca'):
                (target/'region'/pathlib.Path(name).name).write_bytes(z.read(name))
if __name__=='__main__':build(*sys.argv[1:])
