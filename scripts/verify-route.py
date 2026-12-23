"""Check a fresh, uninterrupted StoryProbe run against both authored resources."""
from pathlib import Path
from collections import Counter
import re
log=Path('build/client.log').read_text(errors='replace')
root=Path('src/main/resources')
expected=set()
for row in (root/'story.txt').read_text().splitlines():
    if row and row[0] not in '@#':expected.add(row.split()[0])
leads=Counter()
for row in (root/'leads.txt').read_text().splitlines():
    if not row or row.startswith('#'):continue
    scene=row.split()[0]
    expected.add(f'{scene}#{leads[scene]}')
    leads[scene]+=1
got=set(re.findall(r'ROUTE \d+ (\S+) stage=', log))
print('Main scenes', len(expected)-sum(leads.values()))
print('Investigation stops',sum(leads.values()))
assert got==expected,('missing',sorted(expected-got),'unexpected',sorted(got-expected))
assert 'ROUTE COMPLETE' in log and 'BUILD SUCCESSFUL' in log
assert 'ROUTE FREE 24 entity.minecraft.player SURVIVAL' in log
assert 'ROUTE FREE 60 entity.fairmont.jeff SPECTATOR' in log
for error in ('CAMERA LOST','ROUTE timeout','ROUTE STUCK','Failed to load texture: fairmont','Exception in server tick loop'):
    assert error not in log,error
print('Campaign reached both free-roam cameras')
