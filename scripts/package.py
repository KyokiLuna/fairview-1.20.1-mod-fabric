"""Prism preview builder. Use only the clean input archive and verified release mod."""
import re, json, pathlib, tempfile, zipfile, sys, hashlib
from world import build

base = pathlib.Path(__file__).resolve().parent.parent
source = pathlib.Path(sys.argv[1]) if len(sys.argv)>1 else base.parent/'Fairmont-Avenue-II-Prism.zip'
if hashlib.sha256(source.read_bytes()).hexdigest() != '3ace9dc2dba59e89baaa0c97a55c836243da58991bb3641f51d6f3774cd556a6':
    raise ValueError('Expected original Fairmont Avenue II Prism archive')
version='0.3.0'
mod=base/'build/libs'/f'fairmont-{version}.jar'
cache=pathlib.Path.home()/'.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api/0.92.2+1.20.1'
api=next(cache.glob('*/fabric-api-0.92.2+1.20.1.jar'))
if hashlib.sha1(api.read_bytes()).hexdigest()!=api.parent.name:raise ValueError('Gradle cache mismatch')
outdir=base/'dist'
outdir.mkdir(exist_ok=True)
out=outdir/f'Fairmont-Campaign-{version}-Prism.zip'
with zipfile.ZipFile(mod) as jar:
    meta=json.loads(jar.read('fabric.mod.json'))
    assert meta['entrypoints']['client']==['fairmont.FairmontClient']
    assert all('Probe' not in p for p in jar.namelist())
    assert jar.testzip() is None
    town=(base/'src/main/java/fairmont/Resident.java').read_text()
    skins,names=[json.loads('['+re.search(r'\b'+field+r'=\{([^}]*)\}',town).group(1)+']') for field in ('SKINS','NAMES')]
    assert len(skins)==len(names)
    for skin in skins: assert 'assets/fairmont/textures/town/'+skin+'.png' in jar.namelist(),skin
    for line in jar.read('story.txt').decode().splitlines():
        if line and not line.startswith(('#','@')):
            for actor in line.split('|')[2].split(','):
                if actor: assert actor in names,actor
    assert jar.read('leads.txt')==(base/'src/main/resources/leads.txt').read_bytes()
    assert jar.read('story.txt')==(base/'src/main/resources/story.txt').read_bytes()
with tempfile.TemporaryDirectory() as tmp:
    folder=pathlib.Path(tmp)/'Studio'
    build(source,folder)
    with zipfile.ZipFile(source) as original,zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED,compresslevel=8) as z:
        z.writestr('mmc-pack.json',original.read('mmc-pack.json'))
        z.writestr('instance.cfg','[General]\nConfigVersion=1.2\nInstanceType=OneSix\nname=Fairmont - The Last Window 0.3.0\niconKey=default\nnotes=Enter Fairmont. R to interact, B for directions, C for the casebook, O to use fixtures.\n')
        z.writestr('.minecraft/options.txt',original.read('.minecraft/options.txt'))
        for f in folder.rglob('*'):
            if f.is_file():z.write(f,'.minecraft/saves/Studio/'+f.relative_to(folder).as_posix())
        for f in (mod,api):z.write(f,'.minecraft/mods/'+f.name)
        for f in ['README.md','CAMPAIGN.md','FAIRMONT-II-AUDIT.md','LICENSE','art/Fairview-Field.bbmodel']:z.write(base/f,f)
        for plate in ['map','condition','satchel','preset','start']:
            path='verification/fairview/'+plate+'.png'
            z.write(base/path,path)
with zipfile.ZipFile(out) as z:
    assert z.testzip() is None
    assert all('/datapacks/' not in n for n in z.namelist())
    assert z.read('.minecraft/mods/'+mod.name)==mod.read_bytes()
print(out, out.stat().st_size, hashlib.sha256(out.read_bytes()).hexdigest())
