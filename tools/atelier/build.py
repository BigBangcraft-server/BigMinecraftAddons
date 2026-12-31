"""Build an offline gallery, evidence and reproducible Minecraft 1.21.1 pack."""
import csv, json, hashlib, shutil, sys, zipfile
from pathlib import Path
from PIL import Image
from atelier import paint,boxes,faces,BADGE,BADGEC,shade
from catalog import catalog,BASE
from studio import preview
from profession import profession

def digest(data):
    return hashlib.sha256(data).hexdigest()

def check(image,row):
    assert image.size==(64,64) and image.mode=='RGBA'
    assert set(image.getchannel('A').getdata())=={0,255}
    if row['kind'] in ('Profissão','Mercador','RCT serviço'):
        anchors=[(7,55),(21,47)]
        assert not image.crop((30,47,64,64)).getbbox()
        if row['kind']=='Profissão':assert not image.crop((8,8,16,18)).getbbox()
    else:
        allowed=Image.new('L',image.size)
        for b in boxes(row['model']=='slim').values():
            for layer in (True,False):
                for u,v,w,h in faces(b,layer).values():
                    area=(u,v,u+w,v+h)
                    allowed.paste(255,area)
                    if not layer:assert image.crop(area).getchannel('A').getextrema()==(255,255),row['id']
        assert not any(a and not b for a,b in zip(image.getchannel('A').getdata(),allowed.getdata()))
        anchors=[(33,23),(33,39)]
    for u,v in anchors:
        for j,line in enumerate(BADGE.split()):
            for i,k in enumerate(line):
                if k!='.':assert image.getpixel((u+i,v+j))[:3]==shade(BADGEC[k])
    def lum(col):
        values=[c/255 for c in bytes.fromhex(col)]
        return sum(a*(v/12.92 if v<=.04045 else ((v+.055)/1.055)**2.4)
                   for a,v in zip([.2126,.7152,.0722],values))
    contrast=min((lum(BADGEC[t])+.05)/(lum(BADGEC['k'])+.05) for t in 'bwyo')
    assert contrast>4.5
    row.update(uv='ok',contrast=round(contrast,2),badge='ok',runtime='pendente',review='pendente')

def write_json(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,ensure_ascii=False,sort_keys=True,indent=2)+'\n')

def build(out):
    assert shutil.disk_usage(out.parent).free>11*1024**3
    out.mkdir(exist_ok=False)
    rows=catalog()
    pack=out/'pack'
    write_json(pack/'pack.mcmeta',{'pack':{'pack_format':34,'description':'BigBangCraft • Além das Ruínas • Trajes'}})
    (out/'views').mkdir()
    seen=set()
    signatures=set()
    for row in rows:
        row['sourceArt']='BigBangCraft | desenho procedural próprio, sem importar pixels de terceiros'
        k=row['id']
        if not row['path']:
            row['sourceArt']='sem textura substituta'
            row['runtime']='pendente'
            continue
        villager=row['kind'] in ('Profissão','Mercador','RCT serviço')
        im,brief=profession(row) if villager else paint(row)
        check(im,row)
        path=pack/row['path']
        path.parent.mkdir(parents=True,exist_ok=True)
        im.save(path)
        assert Image.open(path).tobytes()==im.tobytes()
        sha=digest(path.read_bytes())
        assert sha not in seen,k
        seen.add(sha)
        if not villager:
            silhouette=digest(im.getchannel('A').tobytes())
            signatures.add(silhouette)
            row['layers']=silhouette
        row.update(sha256=sha,style=brief)
        preview(im,row['model']=='slim',('Mercador' if row['kind']=='RCT serviço' else row['kind']) if villager else False).save(out/'views'/(k+'.png'))
        if row['kind'] in ('Narrativa','Monumentos'):
            # Original variations using the existing common player geometry.
            resource=row['role'] if row['kind']=='Monumentos' else 'bigminecraftaddons:'+k
            if resource.endswith('lm_dojo_student'):
                resource='bigminecraftaddons:'+k
                row['binding']='classe de dojo individual via Addons'
            ns,ident=resource.split(':')
            var={'name':resource,'order':0,'variations':[{'aspects':[],'poser':'cobblemon:standard',
                'model':'cobblemon:steve.geo','texture':row['path'][7:].replace('/',':',1),'layers':[]}]}
            write_json(pack/'assets'/ns/'bedrock/npcs/variations'/(ident+'.json'),var)
    icon=Image.new('RGBA',(7,7))
    for j,line in enumerate(BADGE.split()):
        for i,m in enumerate(line):
            if m!='.':icon.putpixel((i+1,j+1),shade(BADGEC[m]))
    icon.save(pack/'assets/bigminecraftaddons/textures/insignia.png')
    write_json(pack/'assets/bigminecraftaddons/font/insignia.json',{'providers':[{'type':'bitmap',
        'file':'bigminecraftaddons:insignia.png','height':9,'ascent':8,'chars':['\ue001']}]})
    print(len(rows),'registros',len(seen),'PNGs únicos',len(signatures),'máscaras externas',flush=True)
    write_json(out/'catalogo.json',rows)
    fields=['id','name','kind','role','condition','model','path','sha256','uv','contrast','badge','review','runtime','binding','sourceArt']
    with (out/'mapa.csv').open('w',encoding='utf-8-sig',newline='') as f:
        wr=csv.DictWriter(f,fieldnames=fields,extrasaction='ignore')
        wr.writeheader()
        wr.writerows(rows)
    template=Path(__file__).with_name('gallery.html').read_text()
    (out/'index.html').write_text(template.replace('CATALOG_DATA',json.dumps(rows,ensure_ascii=False).replace('<','\\u003c')))
    archive=out/'Trajes-BigBangCraft.zip'
    with zipfile.ZipFile(archive,'w') as z:
        for path in sorted(pack.rglob('*')):
            if path.is_file():z.writestr(zipfile.ZipInfo(path.relative_to(pack).as_posix()),path.read_bytes(),compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(archive) as z:
        assert not z.testzip()
        for row in rows:
            if row['path']:assert digest(z.read(row['path']))==row['sha256']
    print(digest(archive.read_bytes()),archive)
if __name__=='__main__':build(Path(sys.argv[1]))
