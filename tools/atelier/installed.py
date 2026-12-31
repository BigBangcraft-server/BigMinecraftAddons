"""Run the *installed* remapped client offline in an empty QA folder. Only read mods and game libraries."""
from pathlib import Path
import json,os,shutil,sys,zipfile
from catalog import MODS,BASE
root=BASE/'BigMonCraft/skins'
version='1.21.1'
fabric='fabric-loader-0.20.1-1.21.1'
install=MODS.parents[2]/'Install'
def libraries(key):
    d=json.loads((install/'versions'/key/(key+'.json')).read_text())
    for lib in d['libraries']:
        allow=not lib.get('rules')
        for rule in lib.get('rules') or []:
            if rule.get('os',{}).get('name','linux')=='linux':allow=rule['action']=='allow'
        if not allow:continue
        group,name,v,*extra=lib['name'].split(':')
        yield install/'libraries'/group.replace('.','/')/name/v/('-'.join([name,v,*extra])+'.jar')
cp=[*libraries(fabric),*libraries(version),install/'versions'/version/(version+'.jar')]
assert all(p.is_file() for p in cp),[p for p in cp if not p.is_file()]
target=root/('full-'+str(int(sys.argv[1])))
target.mkdir()
if '--battle' in sys.argv:
    (target/'battle-test').touch()
    (target/'config').mkdir()
    defaults=(root/'full-12/config/rctmod-server.toml').read_text()
    assert defaults.count('initialSeries = "empty"')==1
    (target/'config/rctmod-server.toml').write_text(defaults.replace('initialSeries = "empty"','initialSeries = "bigmoncraft"'))
mods=target/'mods'
mods.mkdir()
(target/"natives").mkdir()
for f in MODS.glob('*.jar'):
    if not f.name.startswith('bigminecraftaddons-'):shutil.copyfile(f,mods/f.name)
candidate=root/('bigminecraftaddons-'+Path(__file__).with_name('client-version.txt').read_text().strip().replace('+','-')+'-client.jar')
with zipfile.ZipFile(candidate) as z:
    assert json.loads(z.read('fabric.mod.json'))['version']==Path(__file__).with_name('client-version.txt').read_text().strip()
shutil.copyfile(candidate,mods/candidate.name)
with zipfile.ZipFile(root/'lab-01/build/libs/big-minecraft-addons-0.8.9.jar') as lab,zipfile.ZipFile(mods/'atelier-test.jar','x') as probe:
    assert 'atelier/AtelierLab.class' in lab.namelist()
    for k in lab.namelist():
        if k.startswith('atelier/') and k.endswith('.class'):probe.writestr(k,lab.read(k))
    # Only for local integrated-server QA. No extra data in the release JAR.
    # MIT Essentials classes used in the disposable probe only, no server entrypoints or user data.
    import hashlib
    ess,=(BASE/'candidatos/gemas47/entrega').glob('*1699.jar')
    assert hashlib.sha256(ess.read_bytes()).hexdigest()=='c74ff0e2fbb6af50d1fa3126214cd2cb1b8a17069f5946b912e3c6f02a1a61a7'
    with zipfile.ZipFile(ess) as npc:
        for path in npc.namelist():
            if path.startswith('com/pedrodalben/bigbangessentials/npcs/') and path.endswith('.class'):
                probe.writestr(path,npc.read(path))
    compat=BASE/'cobblemon/servidor-teste/world/datapacks/compat'
    callbacks=sorted((compat/'data/cobblemon/callbacks/battle_victory').glob('*.molang'))
    assert len(callbacks)==12
    for fn in callbacks:
        probe.writestr(fn.relative_to(compat).as_posix(),fn.read_bytes())
    sources=[BASE/'BigMonCraft/CincoLuzes/oficial/base/datapacks/rotas',
             BASE/'BigMonCraft/CincoLuzes/oficial/payload/datapacks/cinco_luzes',
             BASE/'cobblemon/servidor-teste/world/datapacks/vigia']
    for folder in sources:
        for sub in ('trainers','mobs/trainers/single','series'):
            for definition in sorted((folder/'data/rctmod'/sub).glob('*.json')):
                path=definition.relative_to(folder).as_posix()
                if path=='data/rctmod/series/bigmoncraft.json':
                    live=BASE/'BigMonCraft/CincoLuzes/oficial/payload/datapacks/rotas'/path
                    assert hashlib.sha256(live.read_bytes()).hexdigest()=='4a52cdd36897e2bc1c4cf2338db17a0b3affa25b0ee8323ee4fa050aa652b001'
                    before,after=[json.loads(item.read_text()) for item in (definition,live)]
                    before['description']=after['description']
                    assert before==after
                    definition=live
                assert path not in probe.namelist()
                probe.writestr(path,definition.read_bytes())
    assert sum(n.startswith('data/rctmod/trainers/')for n in probe.namelist())==120
    probe.writestr('fabric.mod.json',json.dumps(dict(schemaVersion=1,id='zzz_atelier_probe',version='1.0.0',environment='client',entrypoints={'client':['atelier.AtelierLab']})))
shutil.copyfile(root/'galeria-09/catalogo.json',target/'catalogo.json')
(target/'options.txt').write_text('onboardAccessibility:false\nguiScale:2\nrenderDistance:3\nsimulationDistance:5\ngraphicsMode:0\nenableVsync:false\nmaxFps:30\nlang:pt_br\npauseOnLostFocus:false\nsoundCategory_master:0.0\nresourcePacks:["fabric"]\n')
assets=json.loads((install/'versions'/version/(version+'.json')).read_text())['assets']
os.chdir(target)
cmd=['java','-Xmx8G','-XX:ActiveProcessorCount=4','-Djava.library.path='+str(install/'natives/fabric-0.20.1-1.21.1'),
     '-Dorg.lwjgl.system.SharedLibraryExtractPath='+str(target/'natives'),'-cp',os.pathsep.join(map(str,cp)),
     'net.fabricmc.loader.impl.launch.knot.KnotClient','--version',version,'--username','AtelierLab','--accessToken','0',
     '--gameDir',str(target),'--assetsDir',str(install/'assets'),'--assetIndex',assets,'--width','1120','--height','700']
os.execvp(cmd[0],cmd)
