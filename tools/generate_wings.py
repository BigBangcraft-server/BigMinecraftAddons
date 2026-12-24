"""Original pixel art. Run with Python 3 + Pillow from the project root."""
from math import hypot
from pathlib import Path
from PIL import Image, ImageDraw, ImageOps

out = Path('src/client/resources/assets/bigminecraftaddons/textures/wings')
out.mkdir(parents=True, exist_ok=True)
sheet = Image.new('RGB', (4*94, 4*57), '#101828')
palettes = [
    '15223a 284563 497495 82a8bd c1dee8 f9feff e39b4c',
    '24162d 582442 b33134 ed5124 ff9632 ffe186 fff7d1',
    '282336 134541 197158 38b774 9be16c ffe19b ff8739',
    '132345 26437a 336bb2 3fc4da 90f5ee f2ffff c4acff',
    '221730 522b56 913e60 c66367 eea679 ffefb2 85ebdc',
    '203258 365ca3 629fcb 66dfd0 b6ffe7 f8ffef f596ed',
    '21183f 402580 7031bd a060fa d7a6ff fff2ff 73eaff',
    '102950 114780 107db0 13caba 83f6e2 fff3c8 fc7974',
    '3d1632 851836 c72324 ff5620 ffad1b fffee1 ffde45',
    '182c69 28409a 3373da 72cfff bceefe ffffff bfa9ff',
    '4a1e51 942664 d93e77 ff7593 ffbfc0 fffbd2 72df97',
    '513148 9d663e c48a31 f4be52 fde996 fffff0 98bedb',
    '170f24 3b1d40 751e44 ad2441 e14248 ffb7a0 883565',
    '221e30 4e3942 94543f d27a42 ffc56b ffeace 39f6ee',
    '131942 172a82 3159eb 2eb9ff 8efaff ffffc9 ffcd28',
    '24194c 393280 6854c6 a68fff e1d6ff ffffe1 ffb957',
]


def poly(color, *points, edge=0):
    pen.polygon(points, fill=color, outline=edge)


def line(color, *points, width=1):
    pen.line(points, fill=color, width=width)


def orb(x, y, r, color, edge=0):
    pen.ellipse((x-r, y-r, x+r, y+r), fill=color, outline=edge)


def star(x, y, r=2, color=5):
    line(color, x-r+1, y, x+r-1, y)
    line(color, x, y-r, x, y+r)


def blade(x, y, u, v, w, color=3, shine=4, edge=0):
    dx, dy = u-x, v-y
    d = hypot(dx, dy)
    a, b = -dy*w/d, dx*w/d
    p = (round(x+dx*.54+a), round(y+dy*.54+b))
    q = (round(x+dx*.30-a), round(y+dy*.30-b))
    poly(color, (x, y), p, (u, v), q, edge=edge)
    poly(shine, (x, y), q, (u, v), edge=edge)
    line(shine, x, y, u, v)


def draw(i):
    if i in (0, 11):  # long primaries under a second row of coverts
        for n in reversed(range(7)):
            blade(2, 22, 38-n*4, 2+n*6, 4, 6 if i else 2, 5 if i else 4)
        for n in reversed(range(5)):
            blade(1, 21, 25-n*3, 7+n*6, 4, 4 if i else 2, 5 if i else 3)
        if i:
            line(1, 1, 23, 11, 13, 24, 13, 31, 6, width=4)
            line(4, 1, 22, 11, 12, 24, 12, 31, 5, width=2)
            orb(12, 15, 6, 3, 1)
            orb(12, 15, 4, 6, 5)
            star(12, 15)
            for x, y in [(20, 28), (25, 22), (30, 16)]:
                star(x, y, 2, 3)
    if i == 1:
        poly(0, 0, 21, 10, 10, 24, 4, 37, 3, 38, 9, 35, 18, 28, 23, 11, 26)
        poly(0, 2, 22, 24, 20, 31, 29, 27, 37, 21, 40, 16, 39, 13, 45, 10, 44, 5, 33)
        for points in [(3,21,12,11,29,6,22,12), (5,22,25,12,33,9,30,16),
                       (6,23,29,17,24,21), (5,24,22,22,26,29,17,28),
                       (4,25,16,29,20,36,13,34), (4,26,11,34,11,38)]:
            poly(4, *points)
        for x,y in [(32,6),(35,9),(33,15),(29,19),(27,26),(28,30),(24,35),
                    (20,37),(14,37),(12,41),(25,6),(19,8)]:
            orb(x,y,1,6,6)
        for x,y in [(20,13),(11,18),(19,25),(10,29)]:
            line(5, x,y,x+3,y-1)
        orb(21,30,4,2)
        orb(21,30,2,6)
    if i in (2,12):
        high = i == 2
        joints = [(1,22),(11,9),(22,5),(31,9),(38,21),(30,19),(25,22),
                  (28,31),(21,28),(16,31),(16,41),(9,34),(4,35),(1,25)] if high else [
                  (1,21),(8,13),(15,11),(22,3),(32,7),(38,18),(31,16),
                  (27,20),(32,31),(23,26),(17,29),(19,42),(11,35),(5,34),(1,24)]
        poly(3 if high else 2, *joints)
        for n in (4,7,10,12):
            root = joints[2 if high else 3]
            line(0,root,joints[n],width=3)
            line(6 if high else 1,root,joints[n])
        line(0,*joints[:5],width=5)
        line(6 if high else 1,*joints[:5],width=3)
        line(5 if high else 4,*joints[:4])
        blade(20,8,24,0,3,6 if high else 1,5)
        if high:
            for x,y in [(5,19),(9,14),(13,10),(18,8)]:
                orb(x,y,2,6)
                line(5,x-1,y-1,x,y-1)
        else:
            blade(7,16,5,5,3,1,4)
            orb(18,10,4,1)
            orb(18,10,2,4)
    if i == 3:
        poly(2,0,21,12,12,27,9,37,2,34,12,26,18,36,14,32,23,25,26,
             29,30,23,38,16,39,13,46,11,40,15,33,6,37,9,29,1,27)
        for n in range(3):
            x,y=35-5*n,6+n*12
            line(3,2,23+n,x-13,y+7,x-4,y+4,x,y,width=4)
            line(4,2,22+n,x-13,y+6,x-4,y+3,x,y)
        orb(16,21,6,4,3)
        poly(4,10,21,22,21,21,28,18,26,15,29,12,26,10,28,edge=4)
        for x in (13,18):
            line(0,x,20,x,23,width=2)
        for x,y in [(36,28),(9,10),(30,38),(6,40)]:
            star(x,y,2,6)
    if i == 4:
        poly(2,0,20,11,7,20,4,36,7,39,14,34,14,36,19,27,22,13,25)
        poly(3,1,22,24,21,32,26,28,34,19,37,17,44,11,40,12,34,5,31)
        for n in range(3):
            line(1,2,22,15+n*2,7+n*5,34,10+n*4,width=2)
        for x,y in [(23,14),(19,29)]:
            orb(x,y,6,4)
            orb(x,y,4,1)
            orb(x,y,2,6)
            star(x-1,y-1,1)
        line(5,2,20,12,8,20,5,35,8)
        for x in range(10,27,4):
            orb(x,32,1,5,5)
    if i in (5,7,10):
        tips = {5:[(24,1),(37,6),(34,18),(26,33),(15,45)],
                7:[(37,4),(32,15),(38,25),(29,29),(26,41),(11,37)],
                10:[(13,2),(25,3),(37,12),(38,26),(31,39),(15,44)]}[i]
        for n,(u,v) in enumerate(tips):
            blade(1,23,u,v,4 if i==5 else 6,2+n%2,4,1)
            line(5,3,23,(u+3)//2,(v+23)//2)
            if i==5:
                star(u-1,v+1,2,6)
            if i==7:
                orb(u-3,v,2,6,5)
        if i==10:
            for x,y in [(16,11),(23,20),(17,34),(7,40)]:
                blade(1,23,x,y,5,3,5)
            blade(1,23,26,28,4,6,5)
            orb(6,23,4,4)
            star(6,23)
        if i==7:
            for y in (10,19,29):
                orb(9,y,2,2,4)
                orb(13,y-3,1,4,4)
    if i in (6,9):
        for n,(u,v) in enumerate([(17,4),(31,1),(37,13),(32,26),(30,39),(14,45)]):
            blade(1,23,u,v,5,2+n%2,4)
            line(5,u,v,(u+2)//2,(v+23)//2)
            if i==9:
                dx,dy=(u-1)/3,(v-23)/3
                for sign in (-1,1):
                    x,y=round(u-dx),round(v-dy)
                    line(5,x,y,round(x+dx*.28+dy*.42*sign),round(y+dy*.28-dx*.42*sign),width=2)
        for u,v in [(10,11),(20,17),(17,32),(8,36)]:
            blade(0,23,u,v,4,2,6 if i==6 else 4)
        star(10,23,3)
    if i == 8:
        poly(2,0,21,11,13,12,8,15,12,24,9,31,2,30,10,38,5,34,16,
             25,22,36,20,30,29,19,31,26,34,17,39,16,45,8,36,8,31,2,30)
        for n,(x,y) in enumerate([(29,8),(34,13),(31,24),(20,35),(15,40)]):
            poly(3,1,23,x-13,y+1,x,y,x-4,y+6,5,29,edge=3)
            line(4,1,23,x-13,y+3,x-5,y+2,x,y,width=3)
            line(6,1,22,x-13,y+2,x-6,y+1)
        blade(1,22,21,17,5,6,5)
        for x,y in [(15,5),(37,30),(27,39),(34,3)]:
            star(x,y,1,4)
    if i == 13:
        for n in range(4):
            x,y=35-n*4,5+n*10
            poly(2,3,22,x-6,y-2,x,y,x-4,y+6,4,28)
            line(4,4,23,x-5,y,x-2,y+1,width=2)
            line(6,5,24,x-6,y+3)
            orb(x-5,y+2,2,1)
        for x,y,r in [(11,21,8),(20,13,5)]:
            for a,b in [(0,r),(r,0),(-r,0),(0,-r),(r-2,r-2),(-r+2,r-2),
                        (r-2,-r+2),(-r+2,-r+2)]:
                pen.rectangle((x+a-2,y+b-2,x+a+2,y+b+2),3,0)
            orb(x,y,r,3)
            orb(x,y,r-2,1,4)
            orb(x,y,r-4,6,0)
            star(x,y)
        line(4,0,21,6,21,width=3)
    if i == 14:
        for ox,oy in [(0,0),(-4,11),(-10,22)]:
            points=[(1,23),(17+ox,7+oy),(22+ox,10+oy),(38+ox,2+oy),
                    (26+ox,16+oy),(21+ox,14+oy),(13+ox,23+oy),(3,26)]
            poly(2,*points)
            line(3,(2,23),(17+ox,10+oy),(22+ox,13+oy),(34+ox,6+oy),width=3)
            line(5,(2,23),(17+ox,10+oy),(22+ox,13+oy),(34+ox,6+oy))
        poly(6,1,23,21,13,17,21,30,19,8,35,13,25,1,26)
        star(13,22)
    if i == 15:
        orb(18,22,17,2)
        orb(18,22,15,3,6)
        orb(26,18,15,255,255)
        line(4,2,22,5,12,12,7,width=2)
        for x,y in [(14,3),(34,12),(21,19),(15,29),(30,37)]:
            star(x,y,3,6)
            star(x,y,2)
        for x,y in [(9,29),(18,36),(25,34)]:
            line(6,x,y,x,y+7)
            blade(x,y+5,x,y+11,2,3,5)


for index, palette in enumerate(palettes):
    colors = [bytes.fromhex(v) for v in palette.split()]
    mask = Image.new('L',(40,48),255)
    pen = ImageDraw.Draw(mask)
    draw(index)
    sprite = Image.new('RGBA',mask.size)
    for x in range(40):
        for y in range(48):
            c = mask.getpixel((x,y))
            if c == 255:
                continue
            light = 1 + (x-y)*.005 + ((x//3+y//4)%3-1)*.04
            sprite.putpixel((x,y), tuple(min(255,round(v*light)) for v in colors[c]) +
                            (190 if index==3 and c in (1,2,3) else 255,))
    name = f'wing_{index:02}' if index else 'basic'
    sprite.save(out/f'{name}.png')
    pair = Image.new('RGBA',(84,48))
    pair.paste(ImageOps.mirror(sprite))
    pair.paste(sprite,(44,0))
    icon = Image.new('RGBA',(48,32))
    icon.paste(pair.resize((48,28),Image.Resampling.LANCZOS),(0,2))
    icon.save(out/f'{name}_icon.png')
    sheet.paste(pair,(index%4*94+5,index//4*57+4),pair)
sheet.resize((1128,684),Image.Resampling.NEAREST).save('docs/asas.png')
