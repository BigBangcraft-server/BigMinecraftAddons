"""Validate model wiring and unique 32px sprites in the remapped Addons jar."""
import json
import sys
from io import BytesIO
from zipfile import ZipFile
from PIL import Image

with ZipFile(sys.argv[1]) as jar:
    overrides=json.loads(jar.read('assets/minecraft/models/item/amethyst_shard.json'))['overrides']
    assert [o['predicate']['custom_model_data'] for o in overrides]==list(range(731211,731219))
    images=set()
    for item,name in zip(overrides,'floresta deserto oceano vale ruinas draconico shiny'.split()):
        path='item/safari/booster_'+name
        assert item['model']=='bigminecraftaddons:'+path
        model=json.loads(jar.read('assets/bigminecraftaddons/models/'+path+'.json'))
        assert model['textures']['layer0']==item['model']
        image=Image.open(BytesIO(jar.read('assets/bigminecraftaddons/textures/'+path+'.png')))
        assert image.size==(32,32) and image.getextrema()[3]==(0,255)
        images.add(image.tobytes())
    assert len(images)==7
    assert overrides[-1]['model']=='bigminecraftaddons:item/safari/shard'
    print('7 modelos e texturas de booster verificados no JAR')
