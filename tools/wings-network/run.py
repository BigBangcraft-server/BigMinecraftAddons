"""Offline-only dedicated acceptance for the compiled Addons/Essentials pair.
codex-minecraft -- unshare -Urn python3 -B tools/wings-network/run.py ADDONS ESSENTIALS OLD RESULTS
"""
import ctypes, hashlib, json, os, re, select, shutil, socket, subprocess, sys, tempfile, time, zipfile
from pathlib import Path
from PIL import ImageGrab

HERE = Path(__file__).resolve().parent
JAVA = HERE.parents[2]
sys.path.insert(0,str(JAVA/'BigBangEssentials/tools/bigmoncraft'))
import ensaio_vip_local as runtime
import ensaio_gemas_local as shop

source = Path.home()/'Documentos/ChatGPT/bigbangcraft/cobblemon/servidor-teste/mods'
movement = sys.argv[-1] == '--movement'
addons, essentials, old, evidence = [Path(arg).resolve() for arg in sys.argv[1:5]]
serverlog = evidence/'server.log'
shared = [next(source.glob('fabric-api-*.jar')),source/'Cobblemon-fabric-1.8.4+1.21.1.jar',
          source/'owo-lib-0.12.15.4+1.21.jar']
extra = [essentials, next(source.glob('LuckPerms-Fabric-*.jar')),
         JAVA/'BigBangRegions/build/libs/bigbang-regions-1.2.0.jar',
         JAVA/'BigBangInstances/build/libs/bigbang-instances-1.0.0.jar',
         source/'bigbangeventos-0.4.0-SNAPSHOT.jar']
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
                    '-d',str(out),*HERE.glob('Lab*.java')],check=True)
    for side,entrypoint in [('Server','main'),('Client','client')]:
        meta = dict(schemaVersion=1,id='wingtest',version='1',environment=side.lower(),
                    entrypoints={entrypoint:['wingtest.Lab'+side]})
        with zipfile.ZipFile(root/(side+'.jar'),'w') as jar:
            jar.writestr('fabric.mod.json',json.dumps(meta))
            name = 'wingtest/Lab'+side+'.class'
            jar.write(out/name,name)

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
        copy(shared+([old] if legacy else [addons,root/'Client.jar']),self.path/'mods')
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
        args[2:4]=['-Xmx2650m','-XX:ActiveProcessorCount=2','-XX:+UseSerialGC']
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
        runtime.client_input(self.display,text=text)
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
        for p in [addons]+([] if movement else [old])+shared+server_mods))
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
    args=runtime.client_command(root)
    cp=args[args.index('-cp')+1].split(':')
    fixture(root,cp)
    copy([root/'Server.jar'],root/'mods')
    cp=cp[:next(i for i,p in enumerate(cp) if 'fabric-loader-' in p)+1]
    with zipfile.ZipFile(Path.home()/'.gradle/caches/fabric-loom/1.21.1/minecraft-server.jar') as z:
        for name in z.namelist():
            if name.startswith(('META-INF/versions/','META-INF/libraries/')) and name.endswith('.jar'):
                cp.append(z.extract(name,root))
    server=start(['java','-Xmx2700m','-XX:ActiveProcessorCount=2','-XX:+UseSerialGC','-Duser.home='+str(root),
                  '-cp',':'.join(cp),'net.fabricmc.loader.impl.launch.knot.KnotServer','nogui'],
                 root,serverlog,stdin=subprocess.PIPE,text=True)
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
        mouse(a.display,None,None,1,.1)
        state('AsaSol','authorized=false','pvp attacker blocked')
        state('AsaLua','authorized=false','pvp target blocked')
        check('pvp hit',bool(re.search(r'WING_STATE AsaLua .*health=1[0-9]\.',serverlog.read_text())))
        time.sleep(5.3)
        state('AsaSol','authorized=true','attacker recovered')
        state('AsaLua','authorized=true','target recovered')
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
        cmd('item replace entity AsaSol armor.chest with minecraft:elytra')
        time.sleep(5.5)
        state('AsaSol','skin=1 authorized=false','physical priority')
        cmd('item replace entity AsaSol armor.chest with minecraft:diamond_chestplate')
        a.key('F5')
        cmd('tp AsaSol 0.5 130 0.5 0 0')
        cmd('item replace entity AsaSol weapon.mainhand with minecraft:firework_rocket 3')
        time.sleep(5.5)
        state('AsaSol','authorized=true','armored takeoff ready')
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
        cmd('tp AsaSol 0.5 -60 0.5 0 0')
        state('AsaSol','flying=false','teleport stops glide')
        a.leave()
        a=Client(root,'AsaSol')
        state('AsaSol','skin=1','paid rejoin')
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
        c.cmd('/gemas asas')
        c.snap('store')
        shop.click(c.display,11)
        time.sleep(1)
        mouse(c.display,516,260,None)
        c.snap('requirement')
        c.key('Escape')
        cmd('gems admin balance AsaOld')
        check('legacy keeps credit','Total: §f✦ 50' in serverlog.read_text().split('AsaOld[/127.0.0.1')[-1])
        c.leave()
        log=serverlog.read_text(errors='replace')
        check('no movement warnings',not any(x in log.lower() for x in movement_warnings))
        check('no probe errors','WING_ERROR' not in log)
        check('no crash',server.poll() is None)
    finally:
        for process in reversed(processes[1:]): runtime.stop(process)
        runtime.stop(server,'stop')

if __name__=='__main__':
    if socket.if_nameindex()!=[(1,'lo')]: raise RuntimeError('private loopback namespace required')
    subprocess.run(['ip','link','set','lo','up'],check=True)
    evidence.mkdir(parents=True,exist_ok=False)
    with tempfile.TemporaryDirectory(prefix='wingtest-') as tmp:
        run(Path(tmp))
    if not all(checks.values()): raise SystemExit(1)
