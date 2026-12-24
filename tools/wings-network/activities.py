"""Actual mods in a disposable dedicated world. No credentials or persistent play data."""
import time

def exercise(root, Client, mouse, cmd, action, state, check, log, with_gyms):
    cmd('gamerule doDaylightCycle false')
    cmd('time set noon')
    a=Client(root,'AsaSol')
    cmd('fill -5 129 -5 48 129 8 minecraft:stone')
    cmd('tp AsaSol 0.5 130 0.5 0 0')
    cmd('advancement grant AsaSol only minecraft:story/smelt_iron')
    a.cmd('/asas equipar basic')
    a.snap('free')
    a.key('Escape')
    state('AsaSol','skin=0 authorized=false','default disabled')
    cmd('gamerule bigWingFlight true',5.6)
    state('AsaSol','skin=0 authorized=true','baseline')
    for name in ('dungeon','safari','safariArea','arena','gym','league','ranked','tournament','roster','raid','tower'):
        if name=='gym' and not with_gyms: continue
        offset=log.stat().st_size
        action('gate_'+name)
        part=log.read_bytes()[offset:].decode(errors='replace')
        if name in ('roster','raid','tower'):
            prefix='WING_'+name.upper()
            ok=prefix+' blocked=4' in part and prefix+' restored=0' in part
        else:
            ok='WING_GATE '+name+' blocked=4 restored=0' in part
        check('deny and restore '+name,ok)
    cmd('cobbleeventos iniciar enxame-lab',2)
    state('AsaSol','skin=0 authorized=false','open event perimeter')
    a.cmd('/cobbleeventos entrar')
    a.snap('world-event')
    cmd('tp AsaSol -50.5 -60 0.5 0 0',6)
    state('AsaSol','skin=0 authorized=false','open event member away')
    cmd('cobbleeventos cancelar',2)
    state('AsaSol','skin=0 authorized=true','open event ended')
    cmd('tp AsaSol 40.5 130 0.5 0 0',6)
    line=state('AsaSol','skin=0','safari ejection observed')
    check('safari expels outsider','xyz=40.5,130.0,0.5' not in line)
    cmd('tp AsaSol 0.5 130 0.5 0 0',6)
    state('AsaSol','skin=0 authorized=true','outside safari')
    check('no integration faults', not any(x in log.read_text() for x in ('Wing flight blocked','WING_ERROR')))
    a.leave()
