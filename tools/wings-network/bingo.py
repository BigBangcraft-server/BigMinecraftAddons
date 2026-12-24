"""Dedicated Bingo round on the disposable offline backend. Requires the local 1615 inputs."""
import hashlib
import json
import shutil
import time
import zipfile
from pathlib import Path

def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def expand_mods(java,source,shared,extra,addons,evidence):
    def metadata(path):
        with zipfile.ZipFile(path) as jar:
            return json.loads(jar.read('fabric.mod.json'),strict=False)
    extra.append(java/'BigBangEventos/modules/bingo/build/libs/bigbangeventos-bingo-0.4.1-SNAPSHOT.jar')
    existing={metadata(p)['id'] for p in [addons,*shared,*extra]}
    # Reuse each server-capable mod from the local test pack. Keep the explicit updates
    # above for repeated mod IDs. Client-only UI mods do not run on a dedicated server.
    for path in sorted(source.glob('*.jar')):
        info=metadata(path)
        if info['id'] in existing or info.get('environment')=='client': continue
        (extra if info.get('environment')=='server' else shared).append(path)
        existing.add(info['id'])

def configure(root,source,evidence,essentials):
    if digest(essentials)!='1635be34b9306caa0c0a31ca3565df675909a205268cb48a659dc93ca7ba38c3':
        raise ValueError('Essentials 1615')
    base=source.parents[1]
    stage=base/'travessia/alamedas-1812/depois'
    cfg=root/'config'
    manifest={}
    def put(path,dest,want=None):
        actual=digest(path)
        if want and actual!=want: raise ValueError(path)
        dest.parent.mkdir(exist_ok=True,parents=True)
        shutil.copyfile(path,dest)
        manifest[str(dest.relative_to(root))]=actual
    for row in (essentials.parent/'config-rotas.sha256').read_text().splitlines():
        sha,rel=row.split('  ')
        if rel=='config/rctmod-server.toml':
            put(source.parent/rel,root/rel,sha)
        elif rel.startswith('datapacks/rotas/') and '..' not in Path(rel).parts:
            put(stage/rel,root/'world'/rel,sha)
        else: raise ValueError(rel)
    put(base/'porto-v3/check/config/bigbanggyms/server.json',cfg/'bigbanggyms/server.json',
        '31bbd3225ba679388c56c883c188135a8859ea2e3de218e4a59ee0ad544e101b')
    put(stage/'config/bigminecraftaddons/missions.json',cfg/'bigminecraftaddons/missions.json')
    (cfg/'lithium.properties').write_text('mixin.world.chunk_access=false\n')
    (cfg/'voicechat').mkdir(exist_ok=True)
    (cfg/'voicechat/voicechat-server.properties').write_text('port=24761\nbind_address=127.0.0.1\n')
    (evidence/'configs.json').write_text(json.dumps(manifest,indent=2))
    shutil.copyfile(root/'server.properties',evidence/'lab.properties')

def make_map(root,cp,mods,runtime,evidence):
    """Create a terrain fixture before launching the full server, without any player logins."""
    import subprocess
    path=root/'terrain'
    path.mkdir()
    (path/'mods').mkdir()
    for jar in mods:
        shutil.copyfile(jar,path/'mods'/jar.name)
    for name in ['eula.txt','server.properties']:
        shutil.copyfile(root/name,path/name)
    log=evidence/'terrain.log'
    with log.open('w') as stream:
        proc=subprocess.Popen(['java','-Xmx3500m','-XX:ActiveProcessorCount=3','-XX:+UseSerialGC',
            '-Duser.home='+str(path),'-cp',':'.join(cp),'net.fabricmc.loader.impl.launch.knot.KnotServer','nogui'],
            cwd=path,stdin=subprocess.PIPE,stdout=stream,stderr=subprocess.STDOUT,text=True)
        def send(command):
            proc.stdin.write(command+'\n')
            proc.stdin.flush()
        try:
            runtime.wait(log,'For help, type "help"',timeout=150,process=proc)
            prefix='execute in bigbangcobbleevents:bingo run '
            for x in [-256,0]:
                for z in [-256,0]:
                    send(prefix+f'forceload add {x} {z} {x+255} {z+255}')
            for _ in range(60):
                time.sleep(2)
                send('execute in bigbangcobbleevents:bingo if loaded -252 65 -252 if loaded -252 65 252 if loaded 252 65 -252 if loaded 252 65 252 if loaded 0 65 0 run say bingo_ready')
                time.sleep(.35)
                if 'bingo_ready' in log.read_text():break
            else: raise RuntimeError('Bingo map generation timeout')
            send(prefix+'forceload remove all')
            send('save-all flush')
            runtime.wait(log,'Saved the game',timeout=40,process=proc)
        finally:
            runtime.stop(proc,'stop')
    sub=Path('world/dimensions/bigbangcobbleevents/bingo/region')
    shutil.copytree(path/sub,root/sub)
    summary={p.name:digest(p) for p in mods}
    for p in (root/sub).glob('*.mca'):
        index=p.read_bytes()[:4096]
        summary[p.name]=dict(sha256=digest(p),chunks=sum(index[i:i+4]!=bytes(4) for i in range(0,4096,4)))
    (evidence/'terrain.json').write_text(json.dumps(summary,indent=2))
    print('Bingo map prepared',flush=True)

def round_trip(root,Client,mouse,cmd,action,state,check,log,shop,checks):
    def arena(label,expected):
        offset=log.stat().st_size
        action('arena_status')
        part=log.read_bytes()[offset:].decode(errors='replace')
        check(label,'WING_ARENA '+expected in part)
    def audit(label,total,paid):
        offset=log.stat().st_size
        cmd('gems admin balance AsaSol')
        cmd('gems admin history AsaSol')
        part=log.read_bytes()[offset:].decode(errors='replace')
        check(label,f'Total: §f✦ {total}§e | Available: §f✦ {total}§e | Reserved: §f✦ 0' in part
            and part.count('DEBIT (✦ 50)')==int(paid) and ('wing_01' in part)==paid)
    def inventory():
        offset=log.stat().st_size
        cmd('data get entity AsaSol Inventory')
        rows=[line.split('entity data: ',1)[1] for line in log.read_bytes()[offset:].decode().splitlines()
              if 'entity data: ' in line]
        return rows[-1] if rows else None
    for n in ['balance','history']:
        cmd('lp group default permission set bigbangessentials.gems.'+n+' true')
    cmd('forceload add 2080 -2240 2090 -2230',1.5)
    cmd('fill 2080 64 -2240 2090 64 -2230 minecraft:stone')
    cmd('setworldspawn 2085 65 -2237')
    cmd('gamerule spawnRadius 0')
    cmd('time set noon')
    a=Client(root,'AsaSol')
    cmd('tp AsaSol 2085.5 65 -2236.5 0 0')
    action('journey_profile')
    cmd('advancement grant AsaSol only minecraft:story/smelt_iron')
    cmd('give AsaSol minecraft:gold_ingot 7')
    cmd('gems admin give AsaSol 50 lab')
    a.cmd('/asas equipar wing_01')
    state('AsaSol','skin=-1 authorized=false','cannot equip without purchase')
    a.key('Escape')
    a.cmd('/asas equipar basic')
    a.snap('free')
    a.key('Escape')
    state('AsaSol','skin=0 authorized=false','flight off by default')
    cmd('gamerule bigWingFlight true',5.6)
    state('AsaSol','skin=0 authorized=true','licensed free flight')
    arena('no arena before','active=false shop=true exit=true menu=false world=minecraft:overworld')
    a.cmd('/gemas asas')
    arena('store opens before','active=false shop=true exit=true menu=true')
    a.snap('before')
    a.key('Escape')
    before=inventory()
    audit('before balance',50,False)
    cmd('bingo iniciar',3)
    a.cmd('/bingo entrar')
    time.sleep(8)
    a.snap('bingo')
    check('confirmed by bingo','Inscrição no bingo confirmada' in a.log.read_text(errors='replace'))
    arena('real membership','active=true shop=false exit=true menu=false world=bigbangcobbleevents:bingo')
    state('AsaSol','skin=0 authorized=false flying=false','arena denies flight past cooldown')
    kit=inventory()
    check('temporary kit',bool(kit and before and 'gold_ingot' in before and 'gold_ingot' not in kit and 'pickaxe' in kit))
    if not checks['confirmed by bingo'] or not checks['real membership']:
        raise RuntimeError('Not inside the expected arena')
    a.cmd('/gemas asas')
    a.snap('blocked')
    arena('store blocked in arena','active=true shop=false exit=true menu=false')
    audit('arena no debit or reservation',50,False)
    mouse(a.display,None,None,0,.12)
    action('forbidden')
    state('AsaSol','authorized=false flying=false','arena still grounded')
    check('direct glide rejected while falling','WING_FORBIDDEN falling=true started=false flying=false' in log.read_text())
    a.cmd('/bingo sair')
    time.sleep(7)
    a.snap('returned')
    arena('left bingo','active=false shop=true exit=true menu=false world=minecraft:overworld')
    state('AsaSol','skin=0 authorized=true','flight after exit')
    check('original inventory restored',inventory()==before and before is not None)
    a.cmd('/gemas asas')
    a.snap('after')
    arena('shop available after exit','active=false shop=true exit=true menu=true')
    for slot,label in [(11,'confirm'),(32,'paid')]:
        shop.click(a.display,slot)
        a.snap(label)
    audit('one paid cosmetic after exit',0,True)
    a.key('Escape')
    a.cmd('/asas')
    mouse(a.display,145,195)
    a.snap('monarch')
    mouse(a.display,650,482)
    a.snap('entitled')
    a.key('Escape')
    state('AsaSol','skin=1 authorized=true','visual unlocked after exit')
    check('no integration fault',not any(x in log.read_text() for x in ('Wing flight blocked','WING_ERROR','Encountered an unexpected exception')))
    a.leave()
