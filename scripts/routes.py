"""Check connected two-block clearance in the collision volume exported by StoryProbe."""
from pathlib import Path
from collections import deque
grid=Path('build/story-probe/grid.bin').read_bytes()
assert len(grid)==225*193*14
def block(x,y,z):
    if not (-112<=x<=112 and 62<=y<=75 and -96<=z<=96):return 1
    return grid[((y-62)*193+z+96)*225+x+112]
def clear(x,y,z):
    return 63<=y<=74 and block(x,y-1,z)==1 and not (block(x,y,z) or block(x,y+1,z))
start=(-69,64,-23)
visited={start}
q=deque([start])
while q:
    x,y,z=q.popleft()
    for dx,dz in [(1,0),(-1,0),(0,1),(0,-1)]:
        for dy in (0,1,-1):
            goal=x+dx,y+dy,z+dz
            if goal in visited or not clear(*goal):continue
            if dy==1 and block(x,y+2,z) or dy==-1 and block(x+dx,y+1,z+dz):continue
            q.append(goal)
            visited.add(goal)
if __name__=='__main__':
    count=missing=0
    for line in (Path('src/main/resources/story.txt').read_text()+'\n'+Path('src/main/resources/leads.txt').read_text()).splitlines():
        if not line or line[0] in '@#':continue
        id,*pos=line.split('|')[0].split()
        x,y,z=map(int,pos)
        count+=1
        if (x,y,z) not in visited:
            best=min(((x-a)**2+(y-b)**2+(z-c)**2,(a,b,c)) for a,b,c in visited if abs(y-b)<2.2) if any(abs(y-b)<2.2 for a,b,c in visited) else (999,None)
            print(id,pos,best)
            if best[0]>9:missing+=1
    print(len(visited),"walkable positions,",count,"markers,",missing,"outside interaction range")
    assert not missing
