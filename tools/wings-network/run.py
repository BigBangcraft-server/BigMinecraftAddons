"""Offline-only dedicated acceptance for the compiled Addons/Essentials pair.
codex-minecraft -- unshare -Urn python3 -B tools/wings-network/run.py SERVER ESSENTIALS OLD RESULTS [CLIENT] [--activities|--with-gyms|--movement|--pvp|--bingo|--bingo-map|--paid|--paid-legacy]
"""
import ctypes, hashlib, json, os, re, select, shutil, socket, subprocess, sys, tempfile, time, zipfile
from pathlib import Path
from PIL import ImageGrab

HERE = Path(__file__).resolve().parent
JAVA = Path(os.environ.get('BMC_LAB_PROJECTS', HERE.parents[2]))
sys.path.insert(0,str(JAVA/'BigBangEssentials/tools/bigmoncraft'))
import ensaio_vip_local as runtime
import ensaio_gemas_local as shop

source = Path.home()/'Documentos/ChatGPT/bigbangcraft/cobblemon/servidor-teste/mods'
movement = sys.argv[-1] == '--movement'
paid = sys.argv[-1] in ('--paid', '--paid-legacy')
addons, essentials, old, evidence = [Path(arg).resolve() for arg in sys.argv[1:5]]
client_addons = Path(sys.argv[5]).resolve() if len(sys.argv)>5 and sys.argv[5].endswith('.jar') else addons
bingo = sys.argv[-1] in ('--bingo','--bingo-map')
activities = bingo or sys.argv[-1] in ('--activities','--with-gyms')
with_gyms = bingo or sys.argv[-1] == '--with-gyms'
serverlog = evidence/'server.log'
shared = [next(source.glob('fabric-api-*.jar')),source/'Cobblemon-fabric-1.8.4+1.21.1.jar',
          source/'owo-lib-0.12.15.4+1.21.jar']
extra = [essentials, next(source.glob('LuckPerms-Fabric-*.jar')),
         JAVA/'BigBangRegions/build/libs/bigbang-regions-1.2.0.jar',
         JAVA/'BigBangInstances/build/libs/bigbang-instances-1.0.0.jar',
         source/'bigbangeventos-0.4.0-SNAPSHOT.jar']
if activities:
    extra[-1]=JAVA/'BigBangEventos/build/libs/bigbangeventos-0.4.1-SNAPSHOT.jar'
    for project,artifact in [('BigBangDungeon','bigbangdungeon-1.7.4.jar'),
                             ('BigBangSafari','bigbangsafari-0.1.2.jar'),
                             ('BigBangCobbleEvents','BigBangCobbleEvents-0.3.3.jar')]:
        extra.append(JAVA/project/'build/libs'/artifact)
    if with_gyms:
        extra.append(source.parents[1]/'correcao-pedestal-20261219/bigbanggyms-0.5.4.jar')
    extra.append(source/'bigbang_tournaments-fabric-1.1.0.jar')
    for pattern in ['fabric-language-kotlin','cobblemon-multi-battle','architectury','cloth-config',
                    'ftb-library','ftb-chunks','ftb-teams','accessories','CobbleDollars','rctmod',
                    'rctapi','ForgeConfigAPIPort','wild_battle_api','cobblemon_battle_tower',
                    'asymmetricbattles','geckolib','cobblemonraiddens','mega_showdown']:
        path, = source.glob(pattern+'-*.jar')
        shared.append(path)
if bingo:
    from bingo import expand_mods
    expand_mods(JAVA,source,shared,extra,addons,evidence)
processes = []
checks = {}
movement_warnings = ('moved wrongly', 'moved too quickly', 'flying is not enabled', 'floating too long')

def check(test, ok):
    checks[test] = bool(ok)
    print('CHECK',test,checks[test],flush=True)
    (evidence/'checks.json').write_text(json.dumps(checks,indent=2))

def copy(paths, dest):
    dest.mkdir(exist_ok=True)
    for path in paths:
        shutil.copyfile(path,dest/path.name)

def fixture(root,cp):
    out = root/'probe'
    out.mkdir()
    with zipfile.ZipFile(shared[0]) as z:
        for name in z.namelist():
            if name.startswith('META-INF/jars/') and name.endswith('.jar'):
                (out/Path(name).name).write_bytes(z.read(name))
    classpath = [runtime.INTERMEDIARY, *cp,*out.glob('*.jar'),*extra]
    subprocess.run(['javac','-proc:none','--release','21','-cp',':'.join(map(str,classpath)),
                    '-d',str(out),*HERE.glob('*.java')],check=True)
    for side,entrypoint in [('Server','main'),('Client','client')]:
        meta = dict(schemaVersion=1,id='wingtest',version='1',environment=side.lower(),
                    entrypoints={entrypoint:['wingtest.Lab'+side]})
        with zipfile.ZipFile(root/(side+'.jar'),'w') as jar:
            jar.writestr('fabric.mod.json',json.dumps(meta))
            name = 'wingtest/Lab'+side+'.class'
            jar.write(out/name,name)
            if side=='Server':
                jar.write(out/'wingtest/ActivityChecks.class','wingtest/ActivityChecks.class')

def start(args,path,log,**kwargs):
    with log.open('a') as out:
        proc = subprocess.Popen(args,cwd=path,stdout=out,stderr=subprocess.STDOUT,**kwargs)
    processes.append(proc)
    return proc

def mouse(display,xpos,ypos,button=1,hold=.15):
    x=ctypes.CDLL('libX11.so.6')
    xt=ctypes.CDLL('libXtst.so.6')
    x.XOpenDisplay.restype=ctypes.c_void_p
    d=ctypes.c_void_p(x.XOpenDisplay(display.encode()))
    if not d: raise RuntimeError('display')
    try:
        if xpos is not None:
            xt.XTestFakeMotionEvent(d,0,xpos,ypos,0)
            x.XSync(d,0)
            time.sleep(.25)
        if button is None: return
        for state in [1,0]:
            if button==0:
                xt.XTestFakeKeyEvent(d,x.XKeysymToKeycode(d,0x20),state,0)
            else:
                xt.XTestFakeButtonEvent(d,button,state,0)
            x.XSync(d,0)
            time.sleep(hold if state else .1)
    finally:
        x.XCloseDisplay(d)

class Client:
    def __init__(self,root,name,legacy=False):
        self.name=name
        self.path=root/name
        self.path.mkdir(exist_ok=True)
        self.log=evidence/(name+'.log')
        copy(shared+([old] if legacy else [client_addons,root/'Client.jar']),self.path/'mods')
        (self.path/'options.txt').write_text('version:3955\nlang:pt_br\nguiScale:2\nrenderDistance:2\nmaxFps:22\n'
            'enableVsync:false\nskipMultiplayerWarning:true\nonboardAccessibility:false\ntutorialStep:none\n'
            'pauseOnLostFocus:false\nsoundCategory_master:0.0\ngraphicsMode:0\n')
        r,w=os.pipe()
        self.x=start(['Xvfb','-displayfd',str(w),'-screen','0','960x640x24','-nolisten','tcp'],
                     self.path,self.log,pass_fds=(w,))
        os.close(w)
        if not select.select([r],[],[],10)[0]: raise RuntimeError('Xvfb')
        self.display=':'+os.read(r,32).decode().strip()
        os.close(r)
        runtime.PLAYER=name
        args=runtime.client_command(self.path)
        args[2:4]=['-Xmx4100m' if bingo else '-Xmx3450m' if activities else '-Xmx2650m','-XX:ActiveProcessorCount=2','-XX:+UseSerialGC']
        pos=runtime.nlines(serverlog)
        self.proc=start(args,self.path,self.log,env=dict(os.environ,DISPLAY=self.display,
            LP_NUM_THREADS='2',LIBGL_ALWAYS_SOFTWARE='1',ALSOFT_DRIVERS='null'))
        runtime.wait(serverlog,'logged in with entity id',pos,160,self.proc)
        time.sleep(8)
        self.snap('return' if (evidence/(name+'-join.png')).exists() else 'join')
    def snap(self,label):
        time.sleep(.8)
        ImageGrab.grab(xdisplay=self.display).save(evidence/(self.name+'-'+label+'.png'))
        print(self.name,label,flush=True)
    def cmd(self,text):
        if '_' not in text:
            runtime.client_input(self.display,text=text)
        else:
            # The shared helper presses the bare minus key for US-layout underscore.
            runtime.client_input(self.display,key='t')
            time.sleep(.25)
            x=ctypes.CDLL('libX11.so.6')
            xt=ctypes.CDLL('libXtst.so.6')
            x.XOpenDisplay.restype=ctypes.c_void_p
            d=ctypes.c_void_p(x.XOpenDisplay(self.display.encode()))
            if not d: raise RuntimeError('display')
            try:
                def send(key,down):
                    code=x.XKeysymToKeycode(d,key)
                    if not code: raise RuntimeError('unmapped key')
                    xt.XTestFakeKeyEvent(d,code,down,0)
                    x.XSync(d,0)
                for ch in text:
                    if ch=='_': send(0xffe1,1)
                    send(ord(ch),1)
                    send(ord(ch),0)
                    if ch=='_': send(0xffe1,0)
                    time.sleep(.03)
                if self.name=='AsaSol': self.snap('typed')
                send(0xff0d,1)
                send(0xff0d,0)
            finally:
                x.XCloseDisplay(d)
        time.sleep(1)
    def key(self,key):
        runtime.client_input(self.display,key=key)
        time.sleep(.6)
    def view(self,sol,lua):
        time.sleep(.85)
        lines=[x for x in self.log.read_text(errors='replace').splitlines() if 'WING_VIEW' in x]
        check(self.name+' view '+str(sol)+'/'+str(lua)+' #'+str(len(checks)),
              lines and f'WING_VIEW Sol={sol} Lua={lua}' in lines[-1])
    def leave(self):
        runtime.stop(self.proc)
        runtime.stop(self.x)
        time.sleep(1)

def run(root):
    if activities:
        directory=root/'config/bigbangeventos/modules/bigbangcobbleevents'
        directory.mkdir(parents=True)
        config=json.loads((JAVA/'BigBangCobbleEvents/examples/laboratorio.json').read_text())
        config['profiles']['enxame']['points'][0]['y']=130
        (directory/'events.json').write_text(json.dumps(config))
        for cfg in (JAVA/'BigBangGyms/examples').glob('cobblemon*.json'):
            shutil.copyfile(cfg,root/'config'/cfg.name)
        safari=json.loads((JAVA/'BigBangSafari/src/main/resources/bigbangsafari-default.json').read_text())
        def pos(x,y,z): return dict(x=x,y=y,z=z)
        safari['regions'][0]['pads']=[dict(id='teste',dimension='minecraft:overworld',
            min=pos(32,120,-8), max=pos(48,140,8), entry=pos(40,130,0), encounter=pos(43,130,0))]
        (root/'config/bigbangsafari.json').write_text(json.dumps(safari))
    server_mods = extra
    if movement:
        # No Regions on the observed backend. Keep it on the fixture's compile path only.
        server_mods = [p for p in extra if 'bigbang-regions-' not in p.name]
        server_mods += [source/'lithium-fabric-0.15.4+mc1.21.1.jar',
                        source/'fabric-language-kotlin-1.14.4-kotlin.2.5.0.jar']
        (root/'config').mkdir()
        (root/'config/lithium.properties').write_text('mixin.world.chunk_access=false\n')
    copy([addons]+shared+server_mods,root/'mods')
    shutil.copytree(source/'luckperms/libs',root/'mods/luckperms/libs',ignore=shutil.ignore_patterns('*.db'))
    (evidence/'manifest.txt').write_text(''.join(hashlib.sha256(p.read_bytes()).hexdigest()+'  '+p.name+'\n'
        for p in [addons,client_addons]+([] if movement else [old])+shared+server_mods))
    cfg=root/'world/serverconfig/bigbangessentials/config.json'
    cfg.parent.mkdir(parents=True)
    data=json.loads((JAVA/'BigBangEssentials/common/src/main/resources/data/config/bigbangessentials/config.json').read_text())
    data['permissions']['useExternalPermissions']=True
    cfg.write_text(json.dumps(data))
    shutil.copyfile(JAVA/'BigBangDungeon/run-vanilla-server/eula.txt',root/'eula.txt')
    (root/'server.properties').write_text('server-ip=127.0.0.1\nserver-port=26180\nonline-mode=false\n'
        'enforce-secure-profile=false\nview-distance=2\nsimulation-distance=3\ndifficulty=peaceful\n'
        'level-type=minecraft:flat\ngenerate-structures=false\nallow-flight=false\nspawn-protection=0\n')
    if movement:
        properties = root/'server.properties'
        properties.write_text('server-ip=127.0.0.1\nserver-port=26180\nonline-mode=false\n'
            'enforce-secure-profile=false\nview-distance=9\nsimulation-distance=6\ndifficulty=normal\n'
            'level-type=minecraft:flat\ngenerate-structures=false\nallow-flight=true\npvp=false\n'
            'gamemode=survival\nmax-tick-time=120000\nspawn-protection=0\n')
        shutil.copyfile(properties,evidence/'lab.properties')
    if bingo:
        from bingo import configure
        configure(root,source,evidence,essentials)
    args=runtime.client_command(root)
    cp=args[args.index('-cp')+1].split(':')
    fixture(root,cp)
    copy([root/'Server.jar'],root/'mods')
    cp=cp[:next(i for i,p in enumerate(cp) if 'fabric-loader-' in p)+1]
    with zipfile.ZipFile(Path.home()/'.gradle/caches/fabric-loom/1.21.1/minecraft-server.jar') as z:
        for name in z.namelist():
            if name.startswith(('META-INF/versions/','META-INF/libraries/')) and name.endswith('.jar'):
                cp.append(z.extract(name,root))
    def launch(): return start(['java',*(['-Dbigbangessentials.gems.shop=true'] if paid else []),'-Xmx4150m' if bingo else '-Xmx3750m' if activities else '-Xmx2700m','-XX:ActiveProcessorCount=2','-XX:+UseSerialGC','-Duser.home='+str(root),
                  '-cp',':'.join(cp),'net.fabricmc.loader.impl.launch.knot.KnotServer','nogui'],
                 root,serverlog,stdin=subprocess.PIPE,text=True)
    if sys.argv[-1]=='--bingo-map':
        from bingo import make_map
        make_map(root,cp,shared[:2]+[p for p in extra if 'bigbangeventos-' in p.name],runtime,evidence)
    server=launch()
    def cmd(line,delay=.55):
        server.stdin.write(line+'\n')
        server.stdin.flush()
        time.sleep(delay)
    def state(name,expected,label):
        time.sleep(.65)
        lines=[x for x in serverlog.read_text(errors='replace').splitlines() if 'WING_STATE '+name+' ' in x]
        latest=lines[-1] if lines else ''
        print(latest or 'missing state',flush=True)
        check(label,expected in latest)
        return latest
    def action(name):
        offset = serverlog.stat().st_size
        (root/'next').write_text(name)
        (root/'next').rename(root/'test-action')
        time.sleep(1)
        label = 'setup ' + name
        if label in checks: label += ' #' + str(len(checks))
        check(label, 'WING_ACTION ' + name in serverlog.read_bytes()[offset:].decode(errors='replace'))
    try:
        runtime.wait(serverlog,'For help, type "help"',timeout=150,process=server)
        if activities:
            from activities import exercise
            time.sleep(9)
            if server.poll() is not None or 'Encountered an unexpected exception' in serverlog.read_text():
                raise RuntimeError('Dedicated activity module failed during startup')
            if bingo:
                from bingo import round_trip
                return round_trip(root, Client, mouse, cmd, action, state, check, serverlog, shop, checks)
            return exercise(root, Client, mouse, cmd, action, state, check, serverlog, with_gyms)
        if paid:
            from paid import exercise, legacy
            if sys.argv[-1] == '--paid-legacy':
                return legacy(root, Client, mouse, cmd, state, check, serverlog, shop)
            return exercise(root, Client, mouse, cmd, action, state, check, serverlog, shop)
        if movement:
            from movement import exercise
            return exercise(root, Client, mouse, cmd, action, state, check, serverlog, movement_warnings)
        for n in ['balance','history']:
            cmd('lp group default permission set bigbangessentials.gems.'+n+' true')
        cmd('gamerule doDaylightCycle false')
        cmd('time set noon')
        cmd('gamerule doImmediateRespawn true')
        a=Client(root,'AsaSol')
        cmd('fill -5 129 -5 5 129 9 minecraft:stone')
        cmd('tp AsaSol 0.5 130 0.5 0 0')
        cmd('gems admin give AsaSol 50 lab')
        a.cmd('/gemas asas')
        a.snap('store')
        for slot,name in [(11,'check'),(32,'paid'),(49,'menu')]:
            shop.click(a.display,slot)
            a.snap(name)
        mouse(a.display,145,195)
        a.snap('preview')
        mouse(a.display,650,482)
        a.snap('equipped')
        state('AsaSol','skin=1 authorized=false','actual purchase and equip via menu')
        a.key('Escape')
        cmd('gems admin balance AsaSol')
        cmd('gems admin history AsaSol')
        log=serverlog.read_text(errors='replace')
        check('one debit and zero remaining',log.count('DEBIT (✦ 50)')==1 and 'wing_01' in log and 'Total: §f✦ 0' in log)
        cmd('gamerule bigWingFlight true')
        state('AsaSol','skin=1 authorized=false','paid appearance cannot skip iron')
        cmd('advancement grant AsaSol only minecraft:story/smelt_iron')
        state('AsaSol','skin=1 authorized=true','common flight')
        b=Client(root,'AsaLua')
        b.view(1,'null')
        cmd('tp AsaLua 0.5 130 5.5 180 0')
        b.cmd('/asas equipar wing_01')
        state('AsaLua','skin=-1 authorized=false','unowned visual denied')
        b.key('Escape')
        b.cmd('/asas')
        b.snap('free')
        mouse(b.display,640,483)
        b.snap('equip')
        b.key('Escape')
        cmd('advancement grant AsaLua only minecraft:story/smelt_iron')
        cmd('tp AsaSol 0.5 130 0.5 0 0')
        cmd('tp AsaLua 0.5 130 5.5 180 0')
        a.view(1,0)
        b.view(1,0)
        a.snap('sees-lua')
        b.snap('sees-sol')
        cmd('tp AsaSol 0.5 130 0.5 180 0')
        b.snap('monarch-back')
        time.sleep(5.4)
        state('AsaLua','skin=0 authorized=true','free flight')
        cmd('tp AsaSol 0.5 130 0.5 0 0')
        cmd('tp AsaLua 0.5 130 2.7 180 0')
        time.sleep(5.4)
        state('AsaSol','authorized=true','attacker ready')
        state('AsaLua','authorized=true','target ready')
        hit_offset=serverlog.stat().st_size
        mouse(a.display,None,None,1,.1)
        state('AsaSol','authorized=false','pvp attacker blocked')
        state('AsaLua','authorized=false','pvp target blocked')
        check('pvp hit',b'WING_PVP AsaSol -> AsaLua applied=true' in serverlog.read_bytes()[hit_offset:])
        time.sleep(5.3)
        state('AsaSol','authorized=true','attacker recovered')
        state('AsaLua','authorized=true','target recovered')
        if sys.argv[-1]=='--pvp':
            b.leave()
            a.leave()
            return
        a.cmd('/gemas asas')
        state('AsaSol','authorized=false','chest menu blocks')
        a.key('Escape')
        state('AsaSol','authorized=true','closing menu restores')
        for name in ['region','instance','event']:
            action(name)
            time.sleep(5.4)  # Longer than the teleport cooldown.
            state('AsaSol','skin=1 authorized=false','block '+name)
            if name=='instance':
                a.view(1,'null')
                b.view('null',0)
                b.snap('isolated')
            action('un'+name)
            time.sleep(5.3)
            state('AsaSol','skin=1 authorized=true','restore '+name)
            b.view(1,0)
        cmd('tp AsaLua 0.5 130 5.5 0 0')
        cmd('item replace entity AsaLua weapon.mainhand with minecraft:firework_rocket 3')
        b.key('F5')
        time.sleep(5.4)
        state('AsaLua','skin=0 authorized=true','free takeoff ready')
        begin=serverlog.stat().st_size
        cmd('fill -5 129 4 5 129 9 minecraft:air',.48)
        mouse(b.display,None,None,0,.18)
        mouse(b.display,None,None,3,.1)
        state('AsaLua','skin=0 authorized=true flying=true','free powered flight')
        b.snap('free-rocket')
        cmd('data get entity AsaLua SelectedItem')
        log=serverlog.read_bytes()[begin:].decode()
        check('free rocket consumed','{count: 2, id: "minecraft:firework_rocket"}' in log)
        check('free flight clean',not any(x in log.lower() for x in movement_warnings))
        cmd('tp AsaLua 0.5 130 2.7 180 0')
        state('AsaLua','flying=false','teleport interrupts free glide')
        b.cmd('/asas desativar')
        a.view(1,'null')
        b.key('Escape')
        b.leave()
        cmd('execute in minecraft:the_nether run tp AsaSol 0.5 130 0.5',7)
        state('AsaSol','skin=1 authorized=false','nether blocked')
        cmd('execute as AsaSol at @s if dimension minecraft:the_nether run say wingtest_nether')
        check('nether entered','[AsaSol] wingtest_nether' in serverlog.read_text())
        cmd('execute in minecraft:overworld run tp AsaSol 0.5 130 0.5',6)
        state('AsaSol','skin=1 authorized=true','overworld recovered')
        cmd('kill AsaSol',1.5)
        check('kill executed','Killed AsaSol' in serverlog.read_text())
        state('AsaSol','skin=1 authorized=false','death cooldown')
        state('AsaSol','health=20.0','respawn alive')
        a.view(1,'null')
        action('invalid_ground')
        check('ground displacement rejected','WING_INVALID invalid_ground flying=false rejected=true' in serverlog.read_text())
        cmd('item replace entity AsaSol armor.chest with minecraft:elytra')
        time.sleep(5.5)
        state('AsaSol','skin=1 authorized=false','physical priority')
        cmd('item replace entity AsaSol armor.chest with minecraft:diamond_chestplate')
        a.key('F5')
        cmd('tp AsaSol 0.5 130 0.5 0 0')
        cmd('item replace entity AsaSol weapon.mainhand with minecraft:firework_rocket 3')
        time.sleep(5.5)
        state('AsaSol','authorized=true','armored takeoff ready')
        cmd('fill -3 97 -3 3 101 3 minecraft:stone')
        cmd('fill -2 98 -2 2 101 2 minecraft:water')
        action('mark')
        state('AsaSol','authorized=false','competition restriction')
        cmd('fill -5 129 -5 5 129 9 minecraft:air',.45)
        mouse(a.display,None,None,0,.15)
        action('forbidden')
        check('unauthorized start refused','WING_FORBIDDEN falling=true started=false flying=false' in serverlog.read_text())
        action('unmark')
        cmd('fill -5 129 -5 5 129 9 minecraft:stone')
        cmd('tp AsaSol 0.5 130 0.5 0 0',6)
        state('AsaSol','authorized=true','takeoff after competition')
        start_glide=serverlog.stat().st_size
        cmd('fill -5 129 -5 5 129 9 minecraft:air',.48)
        mouse(a.display,None,None,0,.18)
        mouse(a.display,None,None,3,.1)
        state('AsaSol','authorized=true flying=true','powered flight')
        a.snap('rocket')
        cmd('data get entity AsaSol SelectedItem')
        line=state('AsaSol','flying=true','sustained flight')
        check('rocket consumed','{count: 2, id: "minecraft:firework_rocket"}' in serverlog.read_text())
        check('armor intact',bool(re.search(r'chest=1 (?:minecraft:)?diamond_chestplate damage=0',line)))
        check('distance over 15 blocks',bool(line) and float(line.split('xyz=')[1].split()[0].split(',')[2])>15.5)
        glide=serverlog.read_bytes()[start_glide:].decode(errors='replace').lower()
        check('no glide warnings','flying=true' in glide and not any(x in glide for x in movement_warnings))
        action('invalid_glide')
        check('flight displacement rejected','WING_INVALID invalid_glide flying=true rejected=true' in serverlog.read_text())
        state('AsaSol','flying=false','correction interrupts flight')
        cmd('tp AsaSol 0.5 100.5 0.5 0 0',1.25)
        cmd('fill -5 129 -5 5 129 9 minecraft:stone')
        cmd('tp AsaSol 0.5 130 0.5 0 0')
        state('AsaSol','flying=false','teleport stops glide')
        a.leave()
        runtime.stop(server,'stop')
        offset=runtime.nlines(serverlog)
        server=launch()
        runtime.wait(serverlog,'For help, type "help"',offset,150,server)
        a=Client(root,'AsaSol')
        state('AsaSol','skin=1 authorized=true','paid after server restart')
        cmd('gems admin balance AsaSol')
        cmd('gems admin history AsaSol')
        log='\n'.join(serverlog.read_text().splitlines()[offset:])
        check('persist debit once',log.count('DEBIT (✦ 50)')==1 and 'wing_01' in log and 'Total: §f✦ 0' in log)
        a.cmd('/asas')
        a.snap('persisted')
        a.key('Escape')
        a.view(1,'null')
        a.leave()
        c=Client(root,'AsaOld',True)
        cmd('advancement grant AsaOld only minecraft:story/smelt_iron')
        c.cmd('/asas')
        c.snap('upgrade')
        state('AsaOld','skin=-1 authorized=false','old client denied')
        check('old update prompt','Atualize o Big Minecraft Addons' in c.log.read_text(errors='replace'))
        c.cmd('/asas equipar basic')
        state('AsaOld','skin=-1 authorized=false','old direct equip denied')
        cmd('gems admin give AsaOld 50 lab')
        before=runtime.nlines(c.log)
        c.cmd('/gemas asas')
        c.snap('store')
        check('legacy denied by store','Atualize o Big Minecraft Addons' in '\n'.join(c.log.read_text().splitlines()[before:]))
        cmd('gems admin balance AsaOld')
        cmd('gems admin history AsaOld')
        legacy=serverlog.read_text().split('AsaOld[/127.0.0.1')[-1]
        check('legacy keeps credit','Total: §f✦ 50§e | Available: §f✦ 50§e | Reserved: §f✦ 0' in legacy and 'DEBIT' not in legacy)
        c.leave()
        log=serverlog.read_text(errors='replace')
        alerts=[]
        lines=log.splitlines()
        for i,line in enumerate(lines):
            if any(x in line.lower() for x in movement_warnings):
                player=re.search(r'(AsaSol|AsaLua|AsaOld) moved too quickly',line)
                tp=bool(player and any(x[:10]==line[:10] and 'Teleported '+player[1]+' to ' in x
                                      for x in lines[max(0,i-10):i]))
                negative='AsaSol moved too quickly! 256.0,0.0,0.0' in line and any(
                    'WING_INVALID' in x and 'rejected=true' in x for x in lines[i+1:i+4])
                alerts.append(dict(line=line,console_tp_same_second=tp,negative_test=negative))
        (evidence/'alerts.json').write_text(json.dumps(alerts,indent=2))
        check('no unexplained movement warnings',all(a['console_tp_same_second'] or a['negative_test'] for a in alerts))
        check('two movement corrections',sum(a['negative_test'] for a in alerts)==2)
        check('no probe errors','WING_ERROR' not in log and 'Wing flight blocked' not in log)
        check('no crash',server.poll() is None)
    finally:
        for process in reversed(processes[1:]):
            if process is not server: runtime.stop(process)
        runtime.stop(server,'stop')

if __name__=='__main__':
    if socket.if_nameindex()!=[(1,'lo')]: raise RuntimeError('private loopback namespace required')
    subprocess.run(['ip','link','set','lo','up'],check=True)
    evidence.mkdir(parents=True,exist_ok=False)
    with tempfile.TemporaryDirectory(prefix='wingtest-') as tmp:
        run(Path(tmp))
    if not all(checks.values()): raise SystemExit(1)
