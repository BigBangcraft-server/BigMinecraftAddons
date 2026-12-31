"""Merge only verified wardrobe classes + pack into an explicit approved release baseline."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED, ZipInfo
from hashlib import sha256
import json,sys
from argparse import ArgumentParser
def sha(data):return sha256(data).hexdigest()
def main():
    a=ArgumentParser()
    a.add_argument('base',type=Path)
    a.add_argument('expected_sha256')
    a.add_argument('built',type=Path)
    a.add_argument('out',type=Path)
    args=a.parse_args()
    assert sha(args.base.read_bytes())==args.expected_sha256
    pkg='com/pedrodalben/bigminecraftaddons/client/'
    mix=['PortoWardrobe','NarrativeWardrobe','DefenderLabel','TowerWardrobe']
    classes={pkg+'mixin/'+k+'.class' for k in mix}|{pkg+'wardrobe/'+k+'.class' for k in ['NpcWardrobe','AtelierPack']}
    entry='com.pedrodalben.bigminecraftaddons.client.wardrobe.AtelierPack'
    m='bigminecraftaddons.client.mixins.json'
    f='fabric.mod.json'
    with ZipFile(args.base) as old,ZipFile(args.built) as art:
        entries=old.namelist()
        assert len(set(entries))==len(entries)
        assert not any(n.upper().endswith(('.SF','.RSA','.DSA')) for n in entries)
        assert not any(n.startswith('atelier/') for n in art.namelist())
        assets={n for n in art.namelist() if n.startswith('resourcepacks/trajes/') and not n.endswith('/')}
        assert len([n for n in assets if n.endswith('.png')])==1824
        extra=assets|classes
        assert not extra.intersection(entries)
        meta=json.loads(old.read(f))
        assert meta['id']=='bigminecraftaddons' and entry not in meta['entrypoints']['client']
        meta['entrypoints']['client'].append(entry)
        assert meta['version']=='0.8.23+porto.podio.4.gemas.1.asas.1.ginasio.1.luzes.1.vitrine.6'
        meta['version']=Path(__file__).with_name('client-version.txt').read_text().strip()
        assert __import__('re').fullmatch(r'[a-zA-Z0-9+._-]{1,64}',meta['version'])
        cfg=json.loads(old.read(m))
        assert not set(cfg['client']).intersection(mix)
        cfg['client'].extend(mix)
        changes={f:json.dumps(meta,indent=2).encode(),m:json.dumps(cfg,indent=2).encode()}
        with ZipFile(args.out,'x',compression=ZIP_DEFLATED) as out:
            for n in entries:out.writestr(ZipInfo(n),changes[n] if n in changes else old.read(n),compress_type=ZIP_DEFLATED)
            for n in sorted(extra):out.writestr(ZipInfo(n),art.read(n),compress_type=ZIP_DEFLATED)
        with ZipFile(args.out) as done:
            assert not done.testzip()
            assert set(done.namelist())==set(entries)|extra
            assert {n for n in entries if done.read(n)!=old.read(n)}==set(changes)
            assert all(done.read(n)==art.read(n) for n in extra)
        print('version',meta['version'],'sha256',sha(args.out.read_bytes()),'added',len(extra))
if __name__=='__main__':main()
