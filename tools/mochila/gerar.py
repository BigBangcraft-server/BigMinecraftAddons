"""BigMonCraft • protótipos autorais. Execute com Python 3 e Pillow."""
from pathlib import Path
import json
from PIL import Image, ImageDraw, ImageFont, ImageColor

root = Path(__file__).resolve().parents[2]
assets = root/'src/client/resources/assets/bigminecraftaddons'
tex = assets/'textures/mochila'
models = assets/'mochila'
docs = root/'docs/mochila'
for path in (tex, models, docs):
    path.mkdir(exist_ok=True, parents=True)

# Corpo, aba, acabamento, luz, costura. Medidas em meios pixels de jogador.
catalog = [
    ('treinador','Treinador Rubi','b82e40 ff5353 f7eacd ffd450 302537'),
    ('expedicao','Serra Alta','475944 84924d d89754 ffe3a5 352a2b'),
    ('carvalho','Oficina de Carvalho','80452e b76a38 f4b766 ffd998 3a2525'),
    ('dragao','Escama Vulcânica','472340 942241 f36637 ffee83 241932'),
    ('fantasma','Vigília Espectral','412775 7045bc e05dd2 87ffe9 201637'),
    ('submarina','Fossa Azul','155478 168da0 f69b34 8ffff0 112d4a'),
    ('pesquisa','Estação de Campo','94b3be edf5df 32b6af ffcd54 263b59'),
    ('mineracao','Veio de Ametista','50516a 84859b b26ae1 f1bcff 272237'),
    ('jardim','Jardim de Bagas','346253 59ab65 f46075 ffe39a 203b38'),
    ('raio','Linha de Choque','bd642b ffba32 fff690 94faff 372944'),
    ('polar','Travessia Polar','4654a0 63bbdf e5ffff ffa75e 253061'),
    ('orbita','Órbita BigMon','292351 554b9e eb77a8 fde182 151733')
]
def tone(c,k):
    return tuple(min(255,round(n*k)) for n in c)

def design(slug):
    parts=[]
    def box(x,y,z,w,h,d,c):
        parts.append((x,y,z,w,h,d,c))
    # Alças independentes. A camada ajusta a profundidade por armadura.
    for x in (-6,4):
        box(x,1,-1,2,16,1,4)
        box(x,0,0,2,5,1,4)
        box(x,2,-2,2,9,1,0)
        box(x,11,-2,2,2,1,3)
        box(x,0,-10,2,1,10,4) # ponte superior
    box(-3,1,1,6,3,2,4)
    box(-2,2,3,4,1,1,2)
    box(-7,4,0,14,17,6,4)
    box(-6,3,0,12,19,6,0)
    box(-6,4,6,12,16,1,0)
    box(-6,19,6,12,2,1,4)
    if slug not in ("carvalho","raio"):
        box(-5,14,7,10,5,2,1)
        box(-5,14,9,10,1,1,4)
        box(2,14,10,1,2,1,3)
    def pair(a,y,z,w,h,d,c):
        for x in (-a-w,a):
            box(x,y,z,w,h,d,c)
    def glyph(rows,y,z):
        for j,row in enumerate(rows):
            x=0
            while x<len(row):
                end=x+1
                while end<len(row) and row[end]==row[x]:
                    end+=1
                if row[x]!='.':
                    box(x-len(row)//2,y+j,z,end-x,1,1,int(row[x]))
                x=end
    def roll():
        box(-8,2,2,16,4,6,2)
        pair(4,2,8,2,4,1,4)
        pair(7,3,8,1,2,1,3)
    if slug=='treinador':
        box(-7,4,6,14,5,2,1)
        pair(6,12,5,2,6,3,2)
        glyph(['..4444..','.411114.','41111114','44422444','44422444','42222224','.422224.','..4444..'],6,8)
        pair(3,17,9,1,1,1,3)
    elif slug=='expedicao':
        roll()
        pair(6,10,3,2,8,5,1)
        pair(3,6,7,2,12,1,4)
        pair(3,11,8,2,2,1,3)
        box(-2,8,7,4,4,2,2)
        glyph(['..3.','.33.','.44.','.4..'],8,9)
    elif slug=='carvalho':
        for i in range(4):
            box(-6,5+4*i,7,12,3,3,i%2)
            box(-3+i%2*3,6+4*i,10,3,1,1,2)
        pair(4,4,10,2,16,1,4)
        for y in (5,17):
            pair(4,y,11,2,1,1,3)
        box(-2,10,10,4,4,1,2)
        box(-1,11,11,2,2,1,4)
    elif slug=='dragao':
        for i in range(3):
            pair(4+i,5-2*i,6,2,3,3,2 if i<2 else 3)
            pair(4+i,10+3*i,7,2,3,3,1)
            box(-3+i,6+i*3,7,6-i*2,3,2,1)
        pair(2,9,9,2,1,1,3)
        pair(4,8,9,1,1,1,2)
        box(-2,12,9,4,3,2,0)
        pair(1,13,11,1,1,1,2)
    elif slug=='fantasma':
        pair(4,2,3,3,4,4,1)
        pair(5,1,4,2,2,2,2)
        box(-6,5,7,12,9,2,1)
        pair(2,8,9,3,3,1,4)
        pair(2,9,10,2,2,1,3)
        glyph(['4....4','.4444.','..22..'],12,10)
        for i in (-5,-1,3):
            box(i,18,7,2,4 if i!=-1 else 5,2,2)
    elif slug=='submarina':
        pair(5,5,5,3,14,4,2)
        for y in (7,16):
            pair(5,y,9,3,2,1,4)
        box(-4,6,7,8,8,2,4)
        glyph(['..2222..','.233332.','23331112','23311112','23111112','21110002','.200002.','..2222..'],6,9)
        for y in (16,18):
            box(-3,y,9,6,1,1,3)
    elif slug=='pesquisa':
        box(-5,5,7,10,8,2,1)
        box(-4,6,9,8,6,1,4)
        glyph(['...2....','..22..3.','22222222','..2.....'],7,10)
        box(5,1,3,1,5,1,4)
        box(5,1,4,2,2,1,3)
        for x in (-7,5):
            box(x,10,7,2,6,2,2)
            box(x,9,7,2,2,2,1)
    elif slug=='mineracao':
        for x,y in ((-5,3),(-2,1),(1,4)):
            box(x,y,5,3,7,3,2)
            box(x+1,y-1,6,1,5,3,3)
        box(-6,8,7,12,6,2,1)
        for i in range(8):
            box(i-4,17-i,10,2,2,1,4)
        glyph(['.1111.','..3331','....31','.....1'],8,11)
    elif slug=='jardim':
        for x,y in ((-6,3),(-2,1),(2,4)):
            box(x,y,5,4,6,3,1)
            box(x+1,y+2,8,1,4,1,3)
        for x,y in ((-6,8),(2,9),(-2,11)):
            box(x,y,8,4,4,2,2)
            box(x+1,y,10,1,1,1,3)
        for y in (16,18):
            box(-5,y,9,10,1,1,3)
    elif slug=='raio':
        pair(5,2,4,2,6,4,1)
        pair(6,1,5,2,3,2,4)
        box(-6,5,7,12,12,3,4)
        glyph(['....22..','...22...','..22....','.222222.','....22..','...22...','..2.....'],7,10)
        pair(5,18,8,2,2,1,3)
    elif slug=='polar':
        roll()
        pair(6,9,4,2,8,4,1)
        box(-6,7,7,12,7,2,1)
        glyph(['...22...','.2.22.2.','..2222..','22222222','..2222..','.2.22.2.','...22...'],7,9)
        box(-5,17,9,10,1,1,3)
    else:
        box(-6,5,7,12,9,2,0)
        glyph(['....2222..','..2211112.','.211311112','3333333333','211113112.','.2111122..','..2222....'],6,9)
        pair(5,4,9,1,1,1,3)
        glyph(['33..','3.3.','33..','3.3.','33..'],15,10)
    # Remova interseções e superfícies coplanares. Mescle voxels de mesma cor.
    cells={}
    for x,y,z,w,h,d,c in parts:
        for k in range(z,z+d):
            for j in range(y,y+h):
                for i in range(x,x+w):
                    cells[i,j,k]=c
    # Estenda detalhes até o primeiro apoio na base.
    for (i,j,k),color in sorted(cells.items()):
        while k>1 and (i,j,k-1) not in cells and any((i,j,t) in cells for t in range(k-1)):
            k-=1
            cells[i,j,k]=color
    merged=[]
    for x,y,z in sorted(cells,key=lambda p:p[::-1]):
        if (x,y,z) not in cells:
            continue
        color=cells[x,y,z]
        w=h=d=1
        while cells.get((x+w,y,z))==color:
            w+=1
        while not (z<0 and y==0) and all(cells.get((i,y+h,z))==color for i in range(x,x+w)):
            h+=1
        while z+d!=0 and all(cells.get((i,j,z+d))==color
                            for i in range(x,x+w) for j in range(y,y+h)):
            d+=1
        for k in range(z,z+d):
            for j in range(y,y+h):
                for i in range(x,x+w):
                    del cells[i,j,k]
        merged.append((x,y,z,w,h,d,color))
    return merged

def render(parts, palette, front=False, dummy=False):
    # Projeção ortográfica de três quartos para ícones e conferência de escala.
    image=Image.new('RGBA',(192,240))
    draw=ImageDraw.Draw(image)
    def cuboid(x,y,z,w,h,d,color):
        if front:
            x,z=-x-w,-z-d
        def p(a,b,c):
            return (round(96+(a-.42*c)*8),round(26+(b+.115*a+.27*c)*8))
        a,b,c,e=p(x,y,z),p(x+w,y,z),p(x+w,y,z+d),p(x,y,z+d)
        f,g,h1=p(x+w,y+h,z),p(x+w,y+h,z+d),p(x,y+h,z+d)
        for face,k in [([a,b,c,e],1.19),([b,c,g,f],.71),([e,c,g,h1],1)]:
            draw.polygon(face,tone(color,k))
    if dummy:
        cuboid(-8,0,-5,16,24,10,(73,89,113))
        for x in (-16,8):
            cuboid(x,0,-4,8,24,8,(52,66,89))
    # Ordenação por voxel impede que as laterais cubram símbolos adjacentes.
    cells=[]
    for x,y,z,w,h,d,c in parts:
        if (z<0) != front:
            continue
        offset=(5 if d==10 or z>=0 else -5) if dummy else 0
        for k in range(z,z+d):
            for j in range(y,y+h):
                for i in range(x,x+w):
                    cells.append((i,j,k+offset,c))
    direction=-1 if front else 1
    for i,j,k,c in sorted(cells,key=lambda t:(direction*t[2],-t[1],direction*t[0])):
        cuboid(i,j,k,1,1,1,palette[c])
    return image

font='/usr/share/fonts/truetype/dejavu/DejaVuSans'
def label(x,y,s,size,color,bold=False):
    pen.text((x,y),s,color,ImageFont.truetype(font+('-Bold' if bold else '')+'.ttf',size))
sheet=Image.new('RGB',(1320,1390),'#0c1426')
pen=ImageDraw.Draw(sheet)
label(32,23,'BIGMONCRAFT    /    COLEÇÃO DE MOCHILAS',17,'#6de5c7',True)
label(32,54,'Diário de viagem',38,'white',True)
label(765,72,'Estudo 3D   •   detalhe, costas e frente   /   sem armadura',17,'#acbfd6')
entries=[]
for i,(slug,name,colors) in enumerate(catalog):
    key='mochila_'+slug
    palette=list(map(lambda c:ImageColor.getrgb('#'+c),colors.split()))
    parts=design(slug)
    atlas=Image.new('RGB',(128,128))
    ink=ImageDraw.Draw(atlas)
    u=v=row=0
    boxes=[]
    for x,y,z,w,h,d,c in parts:
        assert -8<=x<x+w<=8 and 0<=y<y+h<=24 and -10<=z<z+d<=12
        width,height=2*(w+d),h+d
        if u+width>128:
            u,v,row=0,v+row,0
        assert v+height<=128
        color=palette[c]
        ink.rectangle((u,v,u+width-1,v+height-1),color)
        if w>=4 and h>=3:
            for start in (u+d,u+2*d+w):
                ink.line((start,v+d,start+w-1,v+d),tone(color,1.16))
                ink.line((start,v+height-1,start+w-1,v+height-1),tone(color,.77))
                for t in range(2,w-1,3):
                    ink.point((start+t,v+d+1),tone(color,1.09))
        boxes.append([u,v,x,y,z,w,h,d])
        u+=width
        row=max(row,height)
    atlas.save(tex/(key+'.png'))
    (models/(key+'.json')).write_text(json.dumps(boxes,separators=(',',':'))+'\n')
    icon=render(parts,palette)
    icon=icon.crop(icon.getbbox())
    assert max(icon.size)<=256
    tile=Image.new('RGBA',(256,256))
    tile.paste(icon,((256-icon.width)//2,(256-icon.height)//2))
    tile.resize((64,64),Image.Resampling.LANCZOS).save(tex/(key+'_icon.png'))
    entries.append(dict(id=key,name=name,icon='bigminecraftaddons:textures/mochila/'+key+'_icon.png'))
    a,b=30+i%3*425,130+i//3*310
    pen.rounded_rectangle((a,b,a+406,b+290),17,'#18263b')
    label(a+18,b+17,'%02d'%(i+1),16,'#78dbc9',True)
    label(a+57,b+14,name,20,'#f4f8ff',True)
    for j,pic in enumerate([tile,render(parts,palette,False,True),render(parts,palette,True,True)]):
        size=(188,188) if not j else (98,128)
        pic=pic.resize(size,Image.Resampling.NEAREST)
        sheet.paste(pic,(a+[1,193,299][j],b+(53 if not j else 86)),pic)
    for j,c in enumerate(palette):
        pen.rounded_rectangle((a+18+30*j,b+252,a+43+30*j,b+263),3,c)
    label(a+218,b+245,'costas',14,'#bccce0')
    label(a+326,b+245,'frente',14,'#bccce0')
(models/'catalog.json').write_text(json.dumps(dict(category='mochila',entries=entries),ensure_ascii=False,indent=2)+'\n')
sheet.save(docs/'colecao.png')
print(len(entries),'modelos, atlas e ícones')
