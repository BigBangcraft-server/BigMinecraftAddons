"""Run against source assets, or against the remapped JAR passed as argument."""
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
import json, sys
from PIL import Image

root = Path(__file__).resolve().parents[2]/'src/client/resources'
jar = ZipFile(sys.argv[1]) if len(sys.argv)>1 else None
def read(path):
    name='assets/bigminecraftaddons/'+path
    source=(root/name).read_bytes()
    if jar:
        assert jar.read(name)==source, name
    return source

catalog=json.loads(read('mochila/catalog.json'))
assert catalog['category']=='mochila'
entries=catalog['entries']
assert len(entries)==len({e['id'] for e in entries})==12
icons=set()
for e in entries:
    key=e['id']
    assert key.startswith('mochila_') and set(e)=={'name','id','icon'}
    assert e['icon']==f'bigminecraftaddons:textures/mochila/{key}_icon.png'
    for suffix,size in [('',128),('_icon',64)]:
        data=read(f'textures/mochila/{key}{suffix}.png')
        image=Image.open(BytesIO(data))
        assert image.size==(size,size) and image.getbbox()
        if suffix:
            assert image.getchannel('A').getextrema()==(0,255)
            icons.add(data)
    boxes=json.loads(read(f'mochila/{key}.json'))
    assert 0<len(boxes)<=96
    mesh=set()
    uv=set()
    for u,v,x,y,z,w,h,d in boxes:
        assert 0<=u<u+2*(w+d)<=128 and 0<=v<v+h+d<=128
        assert -8<=x<x+w<=8 and 0<=y<y+h<=24 and -10<=z<z+d<=12
        for a in range(u,u+2*(w+d)):
            for b in range(v,v+h+d):
                assert (a,b) not in uv
                uv.add((a,b))
        for i in range(x,x+w):
            for j in range(y,y+h):
                for k in range(z,z+d):
                    assert (i,j,k) not in mesh
                    mesh.add((i,j,k))
    # Back details must be attached to the body or another connected piece.
    back={p for p in mesh if p[2]>=0}
    stack=[p for p in back if p[2]==0]
    while stack:
        x,y,z=stack.pop()
        if (x,y,z) in back:
            back.remove((x,y,z))
            stack.extend(((x+1,y,z),(x-1,y,z),(x,y+1,z),(x,y-1,z),(x,y,z+1),(x,y,z-1)))
    print(key,len(boxes),'boxes',len(back),'floating',sorted(back)[:5])
    assert not back
assert len(icons)==12
