"""Validate packaged head collection without launching Minecraft."""
import itertools
import json
import sys
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
from PIL import Image

root = 'assets/bigminecraftaddons/'
jar = ZipFile(sys.argv[1]) if len(sys.argv) > 1 else None


def read(path):
    return jar.read(root + path) if jar else (Path('src/client/resources') / root / path).read_bytes()


def bounds(box):
    x,y,z,w,h,d,_ = box
    return [(x-w/2,x+w/2),(y,y+h),(z-d/2,z+d/2)]


catalog = json.loads(read('head/catalog.json'))
assert catalog['category'] == 'head'
ids = set()
for item in catalog['items']:
    key = item['id']
    assert key.startswith('head_') and key not in ids and item['name']
    ids.add(key)
    boxes = json.loads(read('head/'+key+'.json'))
    assert 0 < len(boxes) <= 32
    for box in boxes:
        assert len(box)==7 and min(box[3:6])>0 and max(map(abs,box))<=16 and box[6] in range(8)
    for a,b in itertools.combinations(boxes,2):
        if a[-1] == b[-1]:
            continue
        axes = list(zip(bounds(a),bounds(b)))
        overlap = all(min(u[1],v[1])-max(u[0],v[0])>.001 for u,v in axes)
        coincident = any(abs(u[k]-v[k])<.001 for u,v in axes for k in (0,1))
        assert not (overlap and coincident), (key,'coplanar faces',a,b)
    for kind,size in [('',(8,1)),('icon',(64,64)),('preview',(112,112))]:
        path = 'textures/head/'+key+('_'+kind if kind else '')+'.png'
        with Image.open(BytesIO(read(path))) as image:
            assert image.size == size
            if kind:
                assert item[kind] == 'bigminecraftaddons:'+path
                x,y,right,bottom = image.getchannel('A').getbbox()
                assert min(x,y)>0 and right<size[0] and bottom<size[1]
assert len(ids)==23
assert len({i["skill"] for i in catalog["items"]}) == 23
if jar:
    assert 'com/pedrodalben/bigminecraftaddons/client/head/HeadCosmetics.class' in jar.namelist()
print('OK: 23 models, 69 textures, catalog and bounds')
