"""Regional 32 px pixel art, sharing the Safari Ball palette and glyphs."""
from generate_safari import CLIENT, NS, REGIONS, tint
from PIL import Image, ImageDraw
import json

def save(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")

def token(base, light, gem, glyph):
    image = Image.new('RGBA', (32, 32))
    d = ImageDraw.Draw(image)
    ink = '#151429'
    d.polygon([(10,9),(10,3),(21,3),(21,9),(27,14),(27,24),(22,29),(9,29),(4,24),(4,14)],ink)
    d.rectangle((12,4,19,10),light)
    for y,c in enumerate([ink,'#ffe688','#c88840',ink],1):
        d.rectangle((9,y,22,y),c)
    for y in range(9,28):
        x = 6 + max(14-y,y-23,0)
        d.line((x,y,31-x,y),tint(base,0.62 if y>24 else 1) if y>13 else light)
        if 13<=y<23:
            d.point((x,y),'white')
            d.point((31-x,y),light)
    d.ellipse((8,12,23,26),ink,outline='#ffcc67')
    for y,row in enumerate(glyph):
        for x,ch in enumerate(row):
            if ch=='#':
                d.point((11+x,16+y),gem)
    for x,y in [(5,8),(26,5),(28,27)]:
        d.line((x-1,y,x+1,y),gem)
        d.line((x,y-2,x,y+2),gem)
        d.point((x,y),'white')
    return image

def main():
    items = dict(REGIONS, shiny=(0,'#ca459d','#ffb7e2','#fff6a4',
        ['    #    ','   ###   ','  #####  ','#########','  #####  ','   ###   ','    #    ']))
    overrides = []
    for i,(name,(_,base,light,gem,glyph)) in enumerate(items.items(),731211):
        path = 'item/safari/booster_' + name
        token(base,light,gem,glyph).save(CLIENT / NS / 'textures' / (path+'.png'))
        model = 'bigminecraftaddons:'+path
        save(CLIENT / NS / 'models' / (path+'.json'),dict(parent='minecraft:item/generated',textures={'layer0':model}))
        overrides.append(dict(predicate=dict(custom_model_data=i),model=model))
    vanilla = dict(parent='minecraft:item/generated',textures={'layer0':'minecraft:item/amethyst_shard'})
    save(CLIENT / NS / 'models/item/safari/shard.json',vanilla)
    overrides.append(dict(predicate=dict(custom_model_data=731218),model='bigminecraftaddons:item/safari/shard'))
    save(CLIENT / 'assets/minecraft/models/item/amethyst_shard.json',dict(**vanilla,overrides=overrides))

if __name__ == '__main__':
    main()
