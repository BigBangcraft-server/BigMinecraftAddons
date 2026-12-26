"""Build the Porto release from both verified wing baselines and the remapped Gradle output.
Usage: porto.py ADDONS_REMAP SERVER_016 CLIENT_016 ESSENTIALS OUT
"""
import hashlib
import json
import re
import shutil
import sys
import zipfile
from pathlib import Path

VERSION = "0.8.17+porto.5"
PINS = {
    "server": "da8e6bae948a5d444c2478f50989453dc180d5eb8b24fecead2ba9ff6ec9fb4b",
    "client": "72ed5a2d938925a551092314bee3feb20ea8a7929dc9e2054cb6b10237ff752f",
}
CLASS = re.compile(r"com/pedrodalben/bigminecraftaddons/(?:client/mission/(?:NativeSidebar|ObjectiveHud|ServerScoreboard|PortoLayout)|client/screen/ServiceScreen|client/wings/(?:WingClient|WingScreen)|client/mixin/PortoMapClearance|mission/(?:MissionNoticeLookup|Missions)|wings/(?:GemRights|ActivityGates|Wings|WingServer|WingFrame))(?:\$[\w$]+)?\.class")
META = 'fabric.mod.json'


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def assemble(source, base, out):
    with zipfile.ZipFile(base) as old, zipfile.ZipFile(source) as jar:
        meta = json.loads(old.read(META))
        if meta['version'] != '0.8.16+asas.1' or json.loads(jar.read(META))['version'] != VERSION:
            raise ValueError('unexpected Addons version')
        meta['version'] = VERSION
        before = set(old.namelist())
        selected = {n: jar.read(n) for n in jar.namelist() if CLASS.fullmatch(n)}
        if not all(any(n.endswith('/'+k+'.class') for n in selected)
                   for k in ('ServiceScreen','PortoLayout','PortoMapClearance','NativeSidebar','ObjectiveHud','ServerScoreboard','MissionNoticeLookup','Missions','GemRights','Wings','WingServer','WingFrame','WingClient','WingScreen')):
            raise ValueError('missing classes')
        if any(n not in selected for n in before if CLASS.fullmatch(n)):
            raise ValueError('stale nested classes')
        mixins = 'bigminecraftaddons.client.mixins.json'
        client_rules = json.loads(old.read(mixins))
        client_rules['client'].insert(client_rules['client'].index('MissionGlow') + 1, 'PortoMapClearance')
        if json.loads(jar.read(mixins)) != client_rules:
            raise ValueError('unexpected client mixin changes')
        selected[mixins] = jar.read(mixins)
        selected[META] = (json.dumps(meta,ensure_ascii=False,indent=2)+'\n').encode()
        with zipfile.ZipFile(out,'x') as z:
            for n in sorted(before.union(selected)):
                data=selected[n] if n in selected else old.read(n)
                z.writestr(zipfile.ZipInfo(n),data,zipfile.ZIP_DEFLATED,9)
        with zipfile.ZipFile(out) as z:
            if z.testzip() or len(z.namelist())!=len(before.union(selected)):
                raise ValueError('invalid archive')
            changed=[]
            for n in before:
                if old.read(n)!=z.read(n):
                    if n not in selected:
                        raise ValueError(n)
                    changed.append(n)
            return dict(preserved=len(before)-len(changed), changed=sorted(changed), added=sorted(set(selected)-before))


def main(source,server,client,essentials,out):
    inputs=dict(server=server,client=client)
    if {k:sha(p) for k,p in inputs.items()} != PINS:
        raise ValueError('incorrect baseline')
    with zipfile.ZipFile(essentials) as jar:
        meta=json.loads(jar.read(META))
        if meta['id']!='bigbangessentials' or int(meta['version'].split('+build.')[-1])<=1625:
            raise ValueError('incorrect Essentials')
        for suffix in ('/regions/NativeView.class','/sidebar/MissionRows.class','/shop/GemShop.class',
                       '/adminshop/InventorySale.class','/sidebar/PortoSidebar.class'):
            if not any(n.endswith(suffix) for n in jar.namelist()):
                raise ValueError(suffix)
    out.mkdir(parents=True,exist_ok=False)
    info=dict(addons=VERSION,essentials=meta['version'],remap=sha(source),baseline=PINS,overlays={})
    for side,base in inputs.items():
        (out/side).mkdir()
        target=out/side/f'big-minecraft-addons-{VERSION}-{side}.jar'
        info['overlays'][side]=assemble(source,base,target)
    shutil.copyfile(essentials,out/'server'/essentials.name)
    info['files']={str(f.relative_to(out)):sha(f) for f in sorted(out.glob('*/*.jar'))}
    (out/'manifest.json').write_text(json.dumps(info,indent=2)+'\n')
    print(info['files'])


if __name__=='__main__':
    main(*map(Path,sys.argv[1:]))
