"""Original pixel tailoring. UV boxes follow Minecraft classic and slim player layouts."""
from PIL import Image
from functools import lru_cache
from random import Random
from direction import direction

@lru_cache(None)
def rgb(s):
    return bytes.fromhex(s) if isinstance(s,str) else s
@lru_cache(None)
def shade(c,n=0):
    return tuple(min(255,max(0,int(x*(1+n*.09)+n*2))) for x in rgb(c))
INK='142535'
BONE='f6ebd2'
GOLD='ffb83e'
SEA='247b78'
LEATHER='713f32'
# Each string is a 5-wide motif, rows separated by spaces.
BADGE='..w.. bwyyo ibwok kiygk .kkk.'
BADGEC=dict(k='101829',b='338ddd',i='7be8ff',w='fffde0',y='ffdf65',o='ff8928',g='d5661d')
MOTIFS=dict(x.split(':') for x in """map:1011 1111 1011 1101
lamp:0110 1001 1111 0110
net:1010 0101 1010 0101
compass:0010 0111 1110 0100
book:1110 1001 1001 1110
rope:0110 1001 1110 0100
wrench:1001 0110 0100 1000
wings:1001 1111 0110 0010
flask:0110 0110 1001 1111
sun:1001 0110 0110 1001
rain:0010 0100 1001 0010
wave:0010 0101 1000 1111
ingot:0000 0111 1111 1110
glove:0101 0111 1111 0110
chain:0011 0111 1110 1100
fossil:0111 1001 1011 1100
rail:1001 1111 1001 1111
hammer:0111 0111 0100 1000
coil:1110 1001 1010 1111
bolt:0011 0110 1110 0100
bell:0110 0110 1111 0010
moon:0110 1000 1001 0110
clock:0110 1011 1101 0110
orbit:0011 0110 1010 1100
honey:0110 1001 1001 0110
leaf:0011 0111 1101 1000
gem:0110 1111 0110 0010
mirror:0110 1001 0110 0100
prism:0010 0110 1011 1111
ash:0100 0010 0100 1111
flame:0100 0110 1111 0110
coal:0010 0111 1101 1110
lava:1010 0101 0110 1101
stars:1001 0010 0111 1010
ice:1010 0100 1111 0100
ring:0110 1001 1001 0110
arch:0110 1001 1001 1001
shield:1111 1001 1111 0110
banner:1111 1010 1100 1000
kit:0110 1111 1111 0110
tag:1110 1011 1101 0110
key:0111 0101 0111 1100
cards:0111 1101 1011 1110
radio:0001 1111 1001 1111
binocular:1001 1111 1001 1001
fish:0010 1111 1111 0010
whistle:0010 1111 1100 0100
goggles:1001 1111 1001 0110""".splitlines())

def boxes(slim=False):
    a=3 if slim else 4
    return dict(head=(0,0,8,8,8,32,0),body=(16,16,8,12,4,16,32),
                ra=(40,16,a,12,4,40,32),la=(32,48,a,12,4,48,48),
                rl=(0,16,4,12,4,0,32),ll=(16,48,4,12,4,0,48))
def faces(box,outer=False):
    u,v,w,h,d,uu,vv=box
    if outer:u,v=uu,vv
    return dict(top=(u+d,v,w,d),bottom=(u+d+w,v,w,d),right=(u,v+d,d,h),
                front=(u+d,v+d,w,h),left=(u+d+w,v+d,d,h),back=(u+2*d+w,v+d,w,h))

def paint(row):
    cut,hat,prop,c=direction(row)
    r=Random('BBC/'+row['id'])
    slim=row['model']=='slim'
    im=Image.new('RGBA',(64,64))
    px=im.load()
    tone=r.choice('ffcea4 b97753 945336 6d3c2d d88f62 f4af80 f2bb95'.split())
    hair=r.choice('422738 281e31 65342b a44930 d28a45 3a2a23 382434 242032 573f52 7d4331'.split())
    eye=r.choice('275870 457356 763f2b 483858 1c3942'.split())
    trim=r.choice(['fbd784','efad4c','74e2d3','e8e6c6','ed8c57','a8d8f0'])
    trouser=r.choice(['30354a','26394b','354559','473642','2c4649','414357'])
    if cut in ('crown','admiral','coat','tailcoat'):trim=GOLD
    if cut=='medic':trim='d95763'
    if cut=='lab':trim=SEA
    if hat=='silver':hair='c6b9b0'
    if row['id']=='bmc_ruinas_spawn':hair,trim='8a3929',GOLD
    if row['id']=='pescador_porto':hair,trim='57342b',GOLD
    if row['id']=='luzes_bmc_54':c,trim,hair='eee2c9',GOLD,'262544'
    if row['kind']=='Cinco Luzes':
        i=int(row['id'][-2:])
        tone='f6c59e b77758 99593c 774631 f8d7bd d39269'.split()[i%6]
    # Keep a recurring face across outfits without sharing a player's texture.
    if row.get('portrait'):
        face_rng=Random('rosto/'+row['portrait'])
        tone=face_rng.choice('ffcea4 b97753 945336 6d3c2d d88f62 f4af80 f2bb95'.split())
        hair=face_rng.choice('422738 281e31 65342b a44930 d28a45 3a2a23 382434 242032 573f52 7d4331'.split())
        eye=face_rng.choice('275870 457356 763f2b 483858 1c3942'.split())
    params=dict(cut=cut,hat=hat,prop=prop,cloth=c,hair=hair,trim=trim,skin=tone)
    fringe=r.randrange(8)
    length=r.randrange(5,8)
    if hat in ('braid','knot','silver'):length=8
    if hat=='beard':length=5
    sleeve=r.choice([5,7,9,10])
    boots=r.randrange(7,11)
    strap=r.choice([0,1,2])
    side=r.randrange(2)
    streak=r.randrange(1,7)
    belt=r.choice([8,9,10])
    panel=r.randrange(4)
    locks=[r.randrange(0,3) for _ in range(8)]
    if row.get('portrait'):
        fringe=face_rng.randrange(8)
        panel=face_rng.randrange(4)
        side=face_rng.randrange(2)
        streak=face_rng.randrange(1,7)
        locks=[face_rng.randrange(3) for _ in range(8)]
        params.update(eyes=eye)
    params.update(fringe=fringe,length=length,sleeve=sleeve,boots=boots,strap=strap,panel=panel)
    for part,box in boxes(slim).items():
        for face,(u,v,w,h) in faces(box).items():
            ou,ov,_,_=faces(box,True)[face]
            front=face=='front'
            back=face=='back'
            lateral=face in ('left','right')
            cap=face in ('top','bottom')
            light={'top':2,'bottom':-3,'left':-1,'right':-1}.get(face,0)
            def put(x,y,col,n=0,layer=False):
                if 0<=x<w and 0<=y<h:
                    px[(ou if layer else u)+x,(ov if layer else v)+y]=shade(col,n)
            def fill(x,y,a,b,col,n=0,layer=False):
                for yy in range(y,y+b):
                    for xx in range(x,x+a):put(xx,yy,col,n,layer)
            for y in range(h):
                for x in range(w):
                    s=light-int(x==0 or x==w-1)+r.choice([0,0,0,0,1,-1])
                    if part=='head':
                        fx=7-x if side else x
                        edge=(2+int(fx<fringe)+int(fx==fringe)+int(fx==0)) if front else (length+locks[x] if back else 4+locks[x])
                        ishair=face=='top' or (not cap and y<edge)
                        put(x,y,hair if ishair else tone,s-int(y==7))
                        if ishair and (y<2 or x==streak or (x+fringe)%4==0 or back and y>=4):
                            put(x,y,hair,s+int(y==1)+int(x==streak),True)
                    elif part=='body':
                        put(x,y,c,s-int(y in (1,7,11)))
                    elif part.endswith('a'):
                        bare=not cap and y>=sleeve or face=='bottom'
                        put(x,y,tone if bare else c,s-int(y==sleeve))
                    else:
                        shoe=y>=boots or face=='bottom'
                        put(x,y,LEATHER if shoe else trouser,s-int(y in (1,5,11)))
            if part=='head':
                if not cap and not front and not back:
                    ear=1 if face=='left' else 6
                    fill(ear,4,1,2,tone,-1)
                    if hat in ('knot','braid','silver'):put(ear,6,GOLD,0,True)
                if front:
                    for x in [1,5]:
                        fill(x,4,2,1,hair,-2)
                        if panel in (0,2):put(x+int(x==1),4,eye,1)
                        if panel==3:put(x+int(x==5),4,hair,0,True)
                        fill(x,5,2,1,BONE)
                        put(x+int(x==1),5,eye)
                        if fringe%3==0:put(x+int(x==1),3,hair,-2)
                    fill(3,6,1+int(panel!=1),1,tone,-3)
                    if hat in ('braid','knot','silver'):
                        for x in (0,7):fill(x,2,1,4+(x==7),hair,0,True)
                        put(1 if side else 6,3,hair,1,True)
                    if hat=='beard':
                        fill(0,7,8,1,hair,-1,True)
                        for x in (0,1,6,7):put(x,6,hair,1,True)
                        for x in (2,5):put(x,6,hair,0,True)
                    if hat in ('glasses','monocle','goggles'):
                        yy=1 if hat=='goggles' else 4
                        for x in ([4] if hat=='monocle' else [0,5]):
                            fill(x,yy,3,1,INK,0,True)
                            fill(x,yy+1,1,1,trim,0,True)
                            if yy==1:fill(x+1,2,2,1,'72d3de',0,True)
                        if hat!='monocle':fill(3,yy,2,1,trim,0,True)
                if hat in ('cap','helmet','beanie','sailor','peaked','nurse','sunhat','hood'):
                    base={'sailor':BONE,'sunhat':'dbad62','nurse':BONE,'helmet':'d99132','peaked':INK}.get(hat,c)
                    if face=='top':fill(0,0,8,8,base,1,True)
                    elif not cap:
                        fill(0,0,8,2,base,0,True)
                        fill(0,2,8,1,trim if hat!='hood' else c,-1,True)
                        if hat=='hood' and not front:fill(0,3,8,5,c,-1,True)
                        if front:
                            fill(3,1,2,1,trim,0,True)
                            if hat in ('cap','peaked','helmet','sunhat'):fill(1,2,6,1,base,-2,True)
                if hat in ('visor','band','scarf','goggles') and not cap:
                    fill(0,1 if hat!='goggles' else 0,8,1,trim if hat!='goggles' else INK,0,True)
                if back and hat in ('braid','knot'):
                    fill(2,1,4,4,hair,1,True)
                    fill(2,4,4,1,trim,0,True)
                    if hat=='braid':fill(3,5,2,3,hair,1,True)
                if cut=='crown' and not cap:
                    fill(0,2,8,1,GOLD,-1,True)
                    for x in (0,3,4,7):put(x,1,GOLD,1,True)
                    fill(3,2,2,1,SEA,1,True)
            elif part=='body' and not cap:
                formal=cut in ('admiral','coat','crown','tailcoat')
                field=cut in ('bib','apron','wader')
                sporty=cut in ('jersey','dive','sash','ref')
                if front and hat in ('braid','silver'):
                    for yy in range(5):
                        put((0 if side else 7),yy,hair,yy%2,True)
                if cut=='sail':
                    for y in (2,4,6):fill(0,y,w,1,BONE)
                fill(0,belt,w,2,LEATHER if not sporty else INK,-1)
                if front:
                    if cut in ('flight','hoodie','parka','coat','lab','cardigan','vest','tailcoat','medic','admiral','crown'):
                        shirt=SEA if cut in ('lab','medic','crown') else BONE
                        for y in range(belt):
                            a=max(1,3-y//2) if formal else (2 if cut in ('lab','vest','cardigan','flight') else 1)
                            fill(4-a,y,2*a,1,shirt,-int(y>5))
                            for x in (3-a,4+a):put(x,y,c,1,True)
                        if formal or cut=='flight':
                            for y in (3,5,7):
                                for x in (1,6):put(x,y,trim,0,True)
                        if cut in ('parka','hoodie'):
                            fill(1,0,6,2,BONE if cut=='parka' else c,1,True)
                            for x in (2,5):fill(x,1,1,3,trim,0,True)
                            fill(1,6,6,2,c,-1,True)
                            fill(2,6,4,1,c,1,True)
                        if cut in ('lab','medic'):
                            fill(0,5,3,3,c,-1,True)
                            fill(0,5,3,1,trim,0,True)
                    if field:
                        fill(0,0,8,6,BONE,-1)
                        bib=LEATHER if cut=='apron' else c
                        for x in (1,6):
                            fill(x,0,1,5,bib,-1,True)
                            put(x,3,GOLD,0,True)
                        fill(1,4,6,5,bib,0,True)
                        fill(2,6,4,2,bib,-2,True)
                        fill(2,6,4,1,bib,1,True)
                    if cut in ('sash','wrap','cloak','sail'):
                        for y in range(6):
                            fill(y, y,2,1,trim,0,True)
                            if y<4:fill(6-y,y,2,1,c,-3,True)
                        if cut=='cloak':
                            fill(0,0,8,2,c,1,True)
                            fill(3,1,2,2,trim,0,True)
                    if sporty:
                        for y in range(8):
                            for x in (0,7):put(x,y,trim if cut!='ref' else BONE)
                            if cut=='ref':fill(3,y,2,1,INK)
                            if cut=='dive':put(3,y,INK)
                            if cut=='jersey':fill(0,2,8,2,trim)
                    if row['id']=='bmc_ruinas_spawn' or hat=='scarf':
                        fill(0,0,8,2,trim,0,True)
                        fill(1,2,2,3,trim,-1,True)
                    fill(3,0,2,1,tone,-1)
                    fill(3,belt,2,2,GOLD,0,True)
                    if strap==1 and not formal and not field:
                        for y in range(8):put(7-y,y,LEATHER,0,True)
                    # Accessory on front pocket or lapel, with its own stitched border.
                    ax=0 if side else 4
                    ay=3 if panel%2 else 4
                    if cut in ('admiral','tailcoat','flight','coat','crown','medic','cardigan'):ay=2
                    if field:ay=5
                    if cut in ('sash','wrap','sail','cloak'):ay=6
                    backing=shade(c,-4) if sum(rgb(c))<440 else INK
                    fill(ax,ay,4,4,backing,0,True)
                    for y,line in enumerate(MOTIFS[prop].split()):
                        for x,b in enumerate(line):
                            if b=='1':put(ax+x,ay+y,trim if y>0 else BONE,0,True)
                    if cut=='medic':
                        fill(ax,ay,4,4,BONE,0,True)
                        fill(ax+1,ay,1,3,trim,0,True)
                        fill(ax,ay+1,3,1,trim,0,True)
                    if cut=='lab':
                        fill(0,8,8,1,c,-1,True)
                        fill(0,6,3,2,c,-1,True)
                        put(1,5,SEA,0,True)
                    if cut=='crown':
                        for x in (0,2,4,6,7):put(x,10,GOLD,1,True)
                if back:
                    if not formal and cut not in ('lab','medic','sail','dive','ref','cloak','jersey'):
                        for x in (1,6):fill(x,0,1,9,LEATHER,-1,True)
                        fill(0,2,8,8,INK,-1,True)
                        fill(1,2,6,8,LEATHER if panel%2 else trouser,1,True)
                        fill(1,2,6,1,trim,-1,True)
                        fill(2,9,4,1,LEATHER,2,True)
                    else:
                        for x in (0,7):fill(x,0,1,11,trim,-1,True)
                        fill(0,1,8,1,trim,0,True)
                    for y,line in enumerate(BADGE.split()):
                        for x,b in enumerate(line):
                            color=BADGEC.get(b,BADGEC['k'])
                            put(1+x,3+y,color)
                            put(1+x,3+y,color,0,True)
            elif part.endswith('a') and not cap:
                if cut in ('lab','medic','vest','bib','apron','wader'):
                    fill(0,0,w,sleeve,BONE,light)
                if cut in ('admiral','flight','coat','crown','ref'):
                    fill(0,0,w,2,c,-1,True)
                    fill(0,1,w,1,trim,0,True)
                if cut in ('vest','bib','flight','sail','apron'):
                    fill(0,sleeve-2,w,2,BONE,-1,True)
                fill(0,sleeve-1,w,1,trim,-1,True)
                if prop in ('glove','hammer','wrench','net','fossil','ice','ingot','lava') or cut in ('dive','parka'):
                    fill(0,9,w,3,LEATHER if cut!='dive' else INK,light)
                    fill(0,9,w,1,trim,-1,True)
                if part=='la' and face=='left':
                    fill(0,2,4,3,INK,0,True)
                    for x,color in enumerate(['338ddd','7be8ff','ffdf65','ff8928']):
                        put(x,3,color,0,True)
                    put(2,2,'fffde0',0,True)
            elif part.endswith('l') and not cap:
                if cut in ('coat','cloak','admiral','crown','lab','apron','tailcoat','wrap'):
                    h2=2+int(back)*2+(panel%2)
                    fill(0,0,w,h2,c,light,True)
                    fill(0,h2,w,1,trim,-1,True)
                if lateral and face==('right' if part=='rl' else 'left'):
                    if cut in ('jersey','ref','dive','sash'):fill(1,0,1,boots,trim)
                    else:
                        fill(0,3,4,3,trouser,-1,True)
                        fill(0,3,4,1,trouser,2,True)
                fill(0,boots,w,1,trim,-1,True)
                fill(0,11,w,1,INK,-2)
                if front:
                    if cut in ('flight','jersey','hoodie','dive','sash','ref'):
                        fill(0,boots,w,11-boots,c,-1,True)
                        fill(0,10,w,1,BONE,-1,True)
                        put(1,boots,trim,0,True)
                    else:
                        fill(0,10,w,1,LEATHER,1,True)
                        if boots<10:fill(1,boots+1,2,1,GOLD,-2,True)
                if cut in ('bib','wader','apron','dive'):
                    fill(0,0,w,boots,c,light-2)
                    if front:fill(1,4,2,2,c,-3,True)
                if cut in ('admiral','tailcoat','coat','crown'):
                    if lateral:fill(2,0,1,boots,trim,-2)
                    fill(0,boots+1,w,11-boots,INK,light,True)
            if part.endswith('a') and face=='bottom' and (prop in ('glove','hammer','wrench','net','fossil','ice','ingot','lava') or cut in ('dive','parka')):
                fill(0,0,w,h,LEATHER if cut!='dive' else INK,-2)
    return im,params
