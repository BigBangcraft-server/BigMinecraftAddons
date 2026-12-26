"""Original BigMonCraft head collection. Run from repo root with Python, Pillow and NumPy."""
from pathlib import Path
import json
import numpy as np
from PIL import Image, ImageDraw, ImageFont

assets = Path('src/client/resources/assets/bigminecraftaddons')
models = assets / 'head'
textures = assets / 'textures/head'
docs = Path('docs/head')
for folder in (models, textures, docs):
    folder.mkdir(exist_ok=True, parents=True)
items = []


def design(slug, title, palette):
    global boxes
    boxes = []
    items.append(('head_' + slug, title, palette.split(), boxes))


# x center, height above neck, depth toward face, width, height, depth, swatch
def b(c, x, y, z, w, h, d):
    boxes.append([x, y, z, w, h, d, c])


def pair(c, x, *args):
    for side in (-1, 1):
        b(c, x*side, *args)


def ring(c, y=7, h=1, size=9.5):
    for side in (-1, 1):
        b(c, 0, y, side*(size-0.5)/2, size, h, .5)
    pair(c, (size-.5)/2, y, 0, .5, h, size-1)


def gem(c, x, y, z):
    b(c, x, y, z, 1, 1.8, .4)
    pair_offset = .72
    for side in (-1, 1):
        b(c, x+side*pair_offset, y+.5, z, .44, .8, .4)
    b(0, x-.2, y+1, z+.23, .38, .42, .1)


design('rally', 'Boné Circuito BigMon', 'fff4dc da314a 811f40 192948 3cdcd0')
b(1, 0, 6.6, 0, 9.6, 2.6, 9.6)
b(2, 0, 9.2, 0, 8, .55, 8)
b(3, 0, 9.75, 0, 1, .5, 1)
b(3, 0, 6.45, 6, 8.6, .55, 3)
b(4, 0, 6.5, 7.75, 7, .4, .5)
b(0, 0, 7, 4.9, 5, 2.15, .25)
pair(3, 1.35, 7.3, 5.1, .65, 1.55, .25)
pair(3, .7, 7.95, 5.1, .65, .55, .25)
b(3, 0, 7.45, 5.1, .75, .5, .25)
pair(0, 4.9, 7, 1, .2, .55, 5)

design('atlas', 'Explorador do Cerrado', 'fff4c6 db9e52 996134 23524a 79da73')
b(1, 0, 7, 0, 13, .6, 12)
b(2, 0, 7.6, 0, 9.5, 1, 9.5)
b(1, 0, 8.6, 0, 8.5, 1.6, 8.5)
b(3, 0, 7.7, 0, 9.7, .8, 9.7)
pair(2, 6.25, 7.6, 0, .5, 1, 9)
for i in range(3):
    b(4, 4+i*.6, 8+i, 4, .9, 1.55, .55)
gem(1, 2.9, 7.85, 5.12)

design('wisp', 'Meia-máscara Vulto', 'fff4ff 392557 7954bc 62ffe3 de70fa')
ring(1, 6.6, .75)
b(2, 2.4, 5.7, 5, 4.5, 2.6, .7)
b(1, 2.6, 4.6, 5.05, 3.8, 1.45, .85)
b(1, 4, 3.6, 5, 1, 1, .7)
for i in range(3):
    b(3, 1.65+i*.8, 5.5+i*.32, 5.56, .8, .63, .22)
    b(2 if i == 0 else 4, 3.6+i*.65, 8.3+i, 4.95, 1.3-i*.3, 1, .7)
b(0, 1, 7.1, 5.46, .65, .65, .28)

design('wyrm', 'Coroa Dracônica', 'fff4be d58b32 ffda61 27606a 38f1c2')
ring(1, 6.8, 1.4)
ring(2, 8.2, .45, 9.65)
for i in range(4):
    pair(3 if i < 3 else 2, 4+i*.65, 8.65+i, 1-i, 2.2-i*.42, 1, 3-i*.55)
pair(2, 2.9, 8.65, 4.45, 1, 1.25, .6)
b(2, 0, 7, 4.8, 2.6, 3, .5)
b(2, 0, 10, 4.8, 1, .9, .5)
gem(4, 0, 7.65, 5.22)

design('pulse', 'Tiara Faísca', 'fff7c7 302942 f9b534 ff8374 ffe257')
b(1, 0, 8.55, 0, 9.6, .6, 1.6)
pair(1, 4.8, 5.8, 0, .6, 3.35, 1.6)
for i in range(5):
    pair(1 if i >= 3 else 2, 3+i*.62, 9.15+i, 0, 2.7-i*.39, 1, 1.4)
    if i < 3:
        pair(3 if i < 2 else 4, 3+i*.62, 9.15+i, .8, 1.4-i*.33, 1, .2)
pair(4, 5.05, 5.4, 0, 1, 1.5, 2)

design('reef', 'Elmo Recife', 'eefaff 124466 138ca0 4be5df ff795f')
b(2, 0, 7, 0, 9.6, 2.65, 9.6)
b(1, 0, 6.5, 0, 9.8, .5, 9.8)
pair(1, 4.95, 3, 0, .8, 3.5, 5)
pair(3, 5.5, 4, 0, .4, 2, 3)
for i in range(3):
    b(4, 0, 9.65+i, -i, 1.25, 1, 8-i*2)
    pair(3, 5.15+i*.65, 6.1+i, -1-i, 1, 1, 4-i)
gem(3, 0, 6.8, 5)

design('gala', 'Cartola Meia-noite', 'fafffc 212244 403862 d13669 ffc757')
b(1, 0, 8.55, 0, 11, .55, 10)
b(2, 0, 9.1, 0, 7.5, 4.5, 7.5)
b(1, 0, 13.6, 0, 8.2, .5, 8.2)
b(3, 0, 9.15, 0, 7.75, 1.4, 7.75)
gem(4, 2, 9.2, 4.1)
b(4, 4.75, 7.1, 4, .3, 1.45, .3)
b(4, 4.75, 6.35, 4, .8, .75, .8)

design('lotus', 'Grampo Flor da Névoa', 'fff8d2 d45882 ff9ab6 ffce57 28aa92')
for i in range(3):
    b(4, 4+i*.7, 7+i*.85, 4.2, 1.3, 1.3, .6)
    b(4, 2-i*.65, 7+i*.65, 4.2, 1.1, 1.3, .6)
for x,y in [(3,9),(1.55,7.6),(4.45,7.6),(2.15,6.3),(3.85,6.3)]:
    b(1, x, y-.3, 4.8, 1.8, 1.8, .55)
    b(2, x, y, 5.15, 1.45, 1.45, .35)
gem(3, 3, 7.1, 5.6)
for x,y in [(4.6,3.9),(5.4,5)]:
    b(3, x, y, 4.8, .25, 7-y, .25)
    b(0, x, y-.7, 4.8, .65, .85, .65)

design('orbit', 'Fones Órbita', 'fcffff 202439 7352c1 60f4ff ff5689')
b(2, 0, 9, 0, 9.6, .65, 2.1)
pair(1, 4.9, 4, 0, .8, 5.4, 2)
pair(1, 5.2, 2, 0, 1.4, 4, 4)
pair(2, 6, 2.3, 0, .6, 3.4, 3.4)
pair(3, 6.4, 3, 0, .25, 2, 2)
pair(4, 5.2, 3.6, 2, 1.45, .75, .25)
b(1, 5, 2, 3.55, .4, .45, 3)
b(1, 3.9, 2, 5, 2.6, .45, .45)
b(3, 2.7, 1.85, 5, .8, .75, .8)

design('spore', 'Boina Esporinho', 'fff6d3 8c3450 f25255 207354 8deb73')
b(1, 0, 7, 0, 9.6, 1, 9.6)
b(2, -.5, 8, 0, 11, 1.5, 10)
b(2, -.75, 9.5, 0, 8, 1, 7)
for x,z in [(-4,2),(1,2),(2,-2),(-2,-2)]:
    b(0, x, 10.5, z, 1.25, .15, 1.25)
for x in (-4,0,3):
    b(0, x, 8.3, 5, 1.25, .9, .25)
b(3, 0, 10.5, 0, .65, 1.5, .65)
b(4, 1, 12, 0, 2.6, .7, 1.6)
b(3, -1, 11.6, 0, 2, .65, 1)

design('comet', 'Aro Cometa', 'ffffff feaa49 ffdf77 85ebff b3a0ff')
ring(2, 10.2, .5, 8)
for x,y,z in [(0,10,4.3),(-5,8.9,1),(4.8,11,-2)]:
    b(1, x, y-1, z, .65, 2.65, .65)
    b(1, x, y, z, 2.25, .65, .65)
    b(0, x, y-.2, z+.4, 1, 1, .25)
for i in range(3):
    b(3+i%2, 1.8+i, 9-i*.5, 4.5, .65, .65, .65)

design('pilot', 'Óculos Aeropostal', 'eaffff 5b3244 c5783f 1a506a 41d8ed')
ring(1, 6.85, 1.2)
pair(2, 2.25, 6.4, 5, 3.75, 2.8, 1)
pair(3, 2.25, 6.75, 5.65, 3, 2.1, .4)
pair(4, 2.25, 7, 5.95, 2.5, 1.5, .25)
pair(0, 2.9, 7.8, 6.15, .65, .55, .2)
for i in range(3):
    pair(0, 5+i*.75, 7+i*.65, 2-i, 1, 1, 3-i*.55)

design('brew', 'Chapéu Infusão Lunar', 'f0fff6 362658 7858a6 52eebc f7ad5c')
b(1, 0, 8.55, 0, 12, .55, 11)
for i in range(5):
    b(2 if i else 3, -.13*i*i, 9.1+i, 0, 8-1.55*i, 1, 8-1.55*i)
gem(4, 2, 8.88, 4.35)
b(3, -3.6, 12.6, 0, 1.5, .7, 1.5)

design('quiver', 'Pluma do Arqueiro', 'fff6cd 126058 418044 d05d38 ffc258')
b(1, 0, 7, 0, 9.6, 1.6, 9.6)
b(2, 0, 8.6, 0, 9, 1.2, 9)
b(2, -1, 9.8, 0, 6, .8, 6)
for i in range(5):
    b(3, 3.6+i*.55, 8+i, 2-i*.65, 1.1, 1.1, 1.4)
    b(4, 3.9+i*.55, 8.3+i, 2.76-i*.65, .45, .6, .35)
gem(4, 3, 7.1, 5.1)

design('tusk', 'Elmo Presa Rubra', 'ffe7bf 453244 91354a cb6044 e5ae66')
b(2, 0, 6.8, 0, 9.6, 2.2, 9.6)
b(1, 0, 9, 0, 8, .7, 8)
b(3, 0, 6.6, 0, 9.8, .55, 9.8)
for i in range(3):
    pair(0, 5.2+i*.77, 7.5+i*.85, 0, 1.4-i*.25, 1.4, 2.3-i*.6)
pair(0, 6.76, 10.6, 0, .7, .9, .8)
pair(4, 3.1, 7.55, 4.95, .75, .8, .4)
gem(4, 0, 7.25, 5.1)

design('bolt', 'Mira de Cobalto', 'e2faff 172e48 356aa6 51eafd f86448')
ring(2, 6.7, 1.4)
b(1, 0, 8.55, 0, 2, .6, 9.5)
b(1, 2.45, 5.4, 5.16, 3.25, 3.35, 1.25)
b(3, 2.45, 5.85, 5.9, 2.45, 2.4, .3)
b(4, 2.45, 6, 6.12, .4, 2, .15)
b(4, 2.45, 6.8, 6.28, 2, .4, .15)
pair(1, 4.95, 6, 0, 1, 2.6, 3)
pair(3, 5.55, 6.6, 0, .25, 1.3, 2)

design('dune', 'Lenço das Ruínas', 'fff0c5 c06736 f7b359 762f42 4fd8ce')
b(1, 0, 7.2, 0, 9.6, 2.25, 9.6)
b(2, 0, 9.45, 0, 8, 1, 8)
ring(3, 6.6, 1.15, 10)
for i in range(3):
    b(2, -3+i*2.65, 7.5+i*.32, 5.16, 2.65, .8, .55)
pair(1, 4.93, 2.8, -2.1, .8, 3.8, 4)
gem(4, 2.6, 7.4, 5.75)

design('fly', 'Pescador de Marés', 'fff4bd 214d6c 2b96a0 f36548 ffe065')
b(2, 0, 7.3, 0, 11.8, .6, 11.8)
b(1, 0, 7.9, 0, 9.6, 1.25, 9.6)
b(2, 0, 9.15, 0, 8.7, 1.1, 8.7)
b(0, 5.65, 5.5, 4.35, .2, 1.8, .2)
b(3, 5.65, 4.65, 4.35, 1.15, .85, 1.15)
b(0, 5.65, 3.9, 4.35, 1.15, .75, 1.15)
b(4, 0, 8.12, 4.96, 2, .75, .4)
b(4, -1.35, 7.97, 4.96, .7, 1.05, .4)
b(1, .6, 8.45, 5.22, .28, .28, .15)

design('forge', 'Cimeira do Malho', 'fff7e7 29283c 615774 ff6432 ffb439')
b(1, 0, 6.7, 0, 9.6, 2.2, 9.6)
b(2, 0, 8.9, 0, 7.8, .8, 7.8)
for i in range(3):
    pair(3, 1.5+i, 7.15, 4.97, .6, 1.3, .5)
b(4, 0, 9.7, 0, 1.3, 1, 1.3)
b(1, 0, 10.7, 0, 5, 2, 2)
pair(2, 3.15, 10.45, 0, 1.3, 2.5, 2.5)
pair(4, 3.92, 10.8, 0, .3, 1.8, 1.8)

design('lamp', 'Lanterna de Âmbar', 'fffbd5 563544 e68b30 ffd756 755043')
b(2, 0, 7, 0, 9.65, 2.25, 9.65)
b(3, 0, 9.25, 0, 8.5, 1, 8.5)
b(2, 0, 10.25, 0, 1.6, .55, 8)
b(1, 0, 6.55, 1, 9.8, .45, 11)
b(1, 0, 7.15, 5, 3.8, 3.4, 1.5)
b(3, 0, 7.55, 6, 3, 2.6, .6)
b(0, 0, 7.95, 6.4, 2.2, 1.8, .35)

design('lance', 'Guarda do Vento', 'faffee 1c3752 2a8789 eec660 e95863')
ring(1, 6.7, 1.4)
ring(3, 8.1, .55)
pair(2, 4.95, 5.45, 1, 1.3, 3.1, 4)
for i in range(3):
    pair(0, 5.15+i*.32, 8.65+i, 1-i*1.45, 1, 1, 4-i*.8)
b(3, 0, 7.25, 5, .6, 3.5, .55)
gem(4, 0, 8.9, 5.42)

design('pine', 'Gorro Pinhal', 'fff4d1 164039 317355 d34a37 ffc856')
b(3, 0, 6.7, 0, 9.8, 1.65, 9.8)
b(2, 0, 8.35, 0, 9.3, 1.5, 9.3)
b(1, 0, 9.85, 0, 7.6, .9, 7.6)
b(2, 0, 10.75, 0, 5.8, .7, 5.8)
b(0, 0, 11.45, 0, 2.5, 2, 2.5)
for i in range(3):
    b(0, 0, 7+i*.6, 5.05, 2.8-i*.9, .6, .32)
pair(1, 4.4, 7, 5, .65, 1.1, .3)

design('scale', 'Boina do Observatório', 'fffbe3 292649 6458a2 77e8eb f5bf58')
b(1, 0, 7, 0, 9.6, 1.5, 9.6)
b(2, .6, 8.5, 0, 10.8, 1.4, 9.8)
b(2, 1.1, 9.9, 0, 7.6, .85, 7.6)
b(4, 1, 10.75, 0, 1, .7, 1)
b(4, 4.6, 6.35, 5.35, .6, 2, .5)
b(4, 3.1, 7.95, 5.35, 2.4, .55, .55)
pair(3, 2, 7.25, 5, .8, .8, .4)
b(4, 4.6, 4.9, 5.35, 1.3, 1.45, 1.3)
gem(3, 0, 7.45, 5.42)

skills = {"pilot":"acrobatics","brew":"alchemy","quiver":"archery","tusk":"axes","bolt":"crossbows","dune":"excavation","fly":"fishing","spore":"herbalism","forge":"maces","lamp":"mining","orbit":"repair","gala":"salvage","comet":"smelting","lance":"spears","wyrm":"swords","pulse":"taming","reef":"tridents","wisp":"unarmed","pine":"woodcutting","atlas":"hunter","lotus":"breeder","rally":"trainer","scale":"researcher"}


labels = {'mining': 'Mineração', 'woodcutting': 'Corte de Madeira', 'acrobatics': 'Acrobacia', 'alchemy': 'Alquimia', 'archery': 'Arco', 'axes': 'Machados', 'crossbows': 'Bestas', 'excavation': 'Escavação', 'fishing': 'Pesca', 'herbalism': 'Herbalismo', 'maces': 'Maças', 'repair': 'Reparo', 'salvage': 'Salvamento', 'smelting': 'Fundição', 'spears': 'Arpões', 'swords': 'Espadas', 'taming': 'Adestramento', 'tridents': 'Tridentes', 'unarmed': 'Desarmado', 'hunter': 'Caçador Pokémon', 'trainer': 'Treinador', 'breeder': 'Criador', 'researcher': 'Pesquisador'}


def render(parts, palette, center, span, size):
    # Orthographic rays toward the model, nearest box face wins.
    camera = np.array([.56, .33, 1.])
    camera /= np.linalg.norm(camera)
    right = np.cross([0, 1, 0], camera)
    right /= np.linalg.norm(right)
    up = np.cross(camera, right)
    x = (np.arange(size)+.5-size/2)*span/size
    origin = x[:,None,None]*(-up) + x[:,None]*right + [0,center,0]
    result = np.zeros((size,size,4), np.uint8)
    depth = np.full((size,size), -np.inf)
    for cx,y,cz,w,h,d,index in parts:
        corner = [cx-w/2,y,cz-d/2]
        far = ((corner-origin)/camera).max(axis=2)
        near = (corner + np.array([w,h,d])-origin)/camera
        hit = near.min(axis=2)
        mask = (hit >= far) & (hit > depth)
        depth[mask] = hit[mask]
        shade = np.array([.71,1.08,.94])[near[mask].argmin(axis=1)]
        rgb = np.array(bytes_to_rgb(palette[index]))
        result[mask,:3] = np.clip(shade[:,None]*rgb,0,255)
        result[mask,3] = 255
    return Image.fromarray(result)


def bytes_to_rgb(value):
    return tuple(bytes.fromhex(value))


skin = ['d69771','372435','fff6df','22505d']
dummy = [[0,0,0,8,8,8,0],[0,6,0,8.1,2.1,8.1,1],[0,1,-3,8.1,5,2.1,1],
         [0,1,4.05,2,.55,.15,1]]
for s in [-1,1]:
    dummy.extend([[s*2,3,4.05,2,1,.1,2],[s*1.5,3,4.12,1,1,.1,3],
                  [s*3.5,4,4.05,1,2,.12,1]])
sheet = Image.new('RGB',(1000,1835),'#101729')
draw = ImageDraw.Draw(sheet)
font = lambda n: ImageFont.truetype('DejaVuSans-Bold.ttf',n)
draw.text((26,20),'BIGMONCRAFT    /    CABEÇA',font=font(24),fill='#7ef2da')
draw.text((970,28),'23 ESPECIALIDADES     •     ESTUDO 3D',font=font(14),anchor='ra',fill='#c8d6ec')
catalog = []
for i,(key,title,palette,parts) in enumerate(items):
    assert len(parts) <= 32 and len(palette) <= 8
    assert all(min(p[3:6])>0 and 0<=p[6]<len(palette) for p in parts)
    atlas = Image.new('RGB',(8,1))
    for n,c in enumerate(palette):
        atlas.putpixel((n,0),bytes_to_rgb(c))
    atlas.save(textures/(key+'.png'))
    (models/(key+'.json')).write_text(json.dumps(parts)+'\n')
    icon = render(parts,palette,8,21,64)
    assert icon.getbbox() and min(icon.getbbox()[:2])>0 and max(icon.getbbox()[2:])<64
    icon.save(textures/(key+'_icon.png'))
    preview = render(parts+[p[:6]+[p[6]+len(palette)] for p in dummy],palette+skin,6,21,112)
    preview.save(textures/(key+'_preview.png'))
    x,y = 20+i%4*242,75+i//4*291
    draw.rounded_rectangle((x,y,x+231,y+278),14,fill='#202c45')
    sheet.paste(preview.resize((224,224),0),(x+4,y+2),preview.resize((224,224),0))
    draw.text((x+115,y+227),title,font=font(16),anchor='ma',fill='#ffffff')
    draw.text((x+115,y+251),labels[skills[key[5:]]].upper(),font=font(12),anchor='ma',fill='#8ecee6')
    base = 'bigminecraftaddons:textures/head/'+key
    catalog.append(dict(id=key,name=title,skill=skills[key[5:]],icon=base+'_icon.png',preview=base+'_preview.png'))
assert len(set(i['id'] for i in catalog))==len(items)==23
(models/'catalog.json').write_text(json.dumps(dict(category='head',items=catalog),
                                             ensure_ascii=False,indent=2)+'\n')
sheet.save(docs/'collection.png')
print(len(items), 'models, max boxes', max(len(i[3]) for i in items))
