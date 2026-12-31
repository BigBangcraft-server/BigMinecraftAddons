"""Original transparent villager occupation layer, no base faces or skin."""
from PIL import Image,ImageDraw
from atelier import BADGE,BADGEC,shade,BONE,SEA,INK,GOLD

def profession(row):
    im=Image.new('RGBA',(64,64))
    d=ImageDraw.Draw(im)
    guild=row['kind']=='RCT serviço'
    trade='merchant' in row['role'] or guild
    trim=GOLD if trade else ('d8425a' if row['role']=='nurse_joy' else SEA)
    cloth='22646a' if trade else BONE
    zombie=row['model'].startswith('zombie')
    def rect(x,y,w,h,c,n=0):
        d.rectangle((x,y,x+w-1,y+h-1),fill=shade(c,n-2*zombie))
    if trade and row['kind']!='Profissão':
        winter=row['role']=='christmas_merchant'
        amber=row['role']=='orange_merchant'
        cloth='b94139' if winter else ('bd5724' if amber else '862e41')
        trim=BONE if winter else GOLD
        skin='ad6951'
        if guild:cloth,skin='155963','824b35'
        rect(0,0,32,18,skin)
        rect(24,0,8,6,skin,-1)
        rect(0,8,32,3,'362329')
        rect(0,11,8,7,'362329')
        rect(16,11,16,7,'362329')
        for x in [9,13]:
            rect(x,12,2,1,BONE)
            rect(x+(x==9),12,1,1,SEA)
            rect(x,11,2,1,INK)
        rect(8,15,8,3,'492d28')
        rect(10,15,4,1,skin,-1)
        rect(0,22,16,16,'443238')
        rect(0,35,16,3,INK)
        rect(16,20,28,18,cloth,-1)
        rect(40,18,24,30,cloth)
        rect(40,32,24,2,trim)
        rect(40,38,24,10,'583732' if winter else skin)
        rect(40,38,6,10,cloth)
        rect(58,38,6,10,cloth)
        rect(32,8,32,1,cloth,-2)
        if winter:
            rect(32,11,32,1,BONE)
        else:
            rect(42,11,4,1,GOLD)
    if row['role']=='entrepreneur':
        cloth,trim='413351','eca959'
    if row['role']=='traditional':
        cloth,trim='304c62','c6613c'
    rect(40,0,8,8,cloth)
    rect(32,8,32,3,cloth)
    rect(32,10,32,1,trim)
    rect(43,8,2,3,trim)
    rect(41,9,6,1,trim)
    rect(6,38,8,6,cloth)
    rect(0,44,28,20,cloth)
    for x in (0,5,14,19):rect(x,44,1,18,cloth,-2)
    rect(0,53,28,2,INK)
    rect(0,61,28,1,trim)
    rect(7,46,1,7,trim)
    rect(12,46,1,7,trim)
    if row['kind']=='Mercador' and amber:
        for x in range(1,28,4):rect(x,60,1,3,GOLD)
    if row['kind']=='Mercador' and winter:
        for x in range(1,28,4):rect(x,59,2,1,BONE)
    if row['role']=='entrepreneur':
        for j in range(4):
            rect(6+j,44+j,1,2,trim)
            rect(13-j,44+j,1,2,trim)
        rect(9,48,2,5,BONE)
        rect(12,56,2,3,trim)
    if row['role']=='traditional':
        rect(44,26,16,8,cloth)
        rect(44,32,16,2,trim)
        for x in range(1,28,3):rect(x,60,1,2,BONE)
    if guild:
        for j in range(7):rect(6+j,44+j,2,1,BONE)
        rect(20,53,7,2,GOLD)
    if zombie:
        for x in (3,7,8,16,22,26):rect(x,59,1,3,cloth,-4)
    # VillagerModel hat_rim starts at (30,47), immediately below both folded sleeves.
    d.rectangle((30,47,63,63), fill=(0,0,0,0))
    for ax,ay in [(7,55),(21,47)]:
        for j,line in enumerate(BADGE.split()):
            for i,m in enumerate(line):im.putpixel((ax+i,ay+j),shade(BADGEC.get(m,INK)))
    return im,dict(cut={'entrepreneur':'colete de feira','traditional':'túnica'}.get(row['role'],'avental' if trade else 'jaleco'),hat='touca',prop='distintivo',cloth=cloth,trim=trim)
