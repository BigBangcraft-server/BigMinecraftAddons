"""Two real clients. Measure vanilla and virtual gliding separately from command teleports."""
import json
import time


def exercise(root, Client, mouse, cmd, action, state, check, log, warnings):
    phases = []
    offset = log.stat().st_size
    phases_file = log.parent / 'phases.json'

    def end(name, expect=None):
        nonlocal offset
        data = log.read_bytes()
        segment = data[offset:].decode(errors='replace')
        alerts = [line for line in segment.splitlines()
                  if any(w in line.lower() for w in warnings)]
        phases.append(dict(name=name, start=offset, end=len(data), alerts=alerts))
        offset = len(data)
        phases_file.write_text(json.dumps(phases, indent=2))
        print('PHASE', name, len(alerts), flush=True)
        if expect is not None:
            check(name + ' warning count', len(alerts) == expect)
        return segment

    def place(name):
        # A server correction can leave real fall damage pending. Land in water first.
        if name in ('virtual', 'physical'):
            cmd('tp AsaSol 0.5 100.5 0.5 0 0', 1.1)
        cmd('fill -5 129 -5 5 129 9 minecraft:stone')
        cmd('tp AsaSol 0.5 130 0.5 0 0', 1.3)
        end('tp ' + name)
        time.sleep(5.5)

    def invalid(phase, flying):
        action(phase)
        text = end(phase, 1)
        check(phase + ' position rejected', 'WING_INVALID ' + phase +
              ' flying=' + str(flying).lower() + ' rejected=true' in text and
              'AsaSol moved too quickly!' in text)

    def launch(label, physical=False):
        cmd('item replace entity AsaSol weapon.mainhand with minecraft:firework_rocket 3')
        state('AsaSol', 'authorized=' + str(not physical).lower(), label + ' authority')
        b.view(0, 'null')  # Assert inside the two-chunk observer's tracking distance.
        end('before ' + label, 0)
        cmd('fill -5 129 -5 5 129 9 minecraft:air', .48)
        mouse(a.display, None, None, 0, .18)
        mouse(a.display, None, None, 3, .1)
        line = state('AsaSol', 'flying=true', label + ' glide')
        check(label + ' consumes one', 'hand=2 minecraft:firework_rocket' in line)
        if not physical:
            check(label + ' chest intact', 'chest=1 minecraft:diamond_chestplate damage=0' in line)
        a.snap(label)
        state('AsaSol', 'flying=true', label + ' sustained')
        end('flight ' + label, 0)

    cmd('gamerule doDaylightCycle false')
    cmd('time set noon')
    cmd('gamerule disableElytraMovementCheck')
    text = end('initialization')
    check('vanilla elytra movement checks active', any(
        'disableElytraMovementCheck' in line and 'false' in line for line in text.splitlines()))
    a = Client(root, 'AsaSol')
    b = Client(root, 'AsaLua')
    end('join', 0)
    cmd('fill -5 129 -5 5 129 9 minecraft:stone')
    cmd('fill 6 129 -1 8 129 2 minecraft:stone')
    cmd('fill -3 97 -3 3 101 3 minecraft:stone')
    cmd('fill -2 98 -2 2 101 2 minecraft:water')
    cmd('tp AsaLua 6.5 130 0.5 90 0')
    place('no wings')
    a.cmd('/asas equipar basic')
    a.snap('basic')
    a.key('Escape')
    b.view(0, 'null')
    state('AsaSol', 'skin=0 authorized=false', 'default off')
    cmd('gamerule bigWingFlight true')
    state('AsaSol', 'authorized=false', 'no progress')
    cmd('advancement grant AsaSol only minecraft:story/smelt_iron')
    cmd('item replace entity AsaSol armor.chest with minecraft:diamond_chestplate')
    state('AsaSol', 'authorized=true', 'eligible')
    end('progression', 0)
    invalid('invalid_ground', False)

    def marked():
        action('inspect')
        return log.read_text().split('WING_MARK ')[-1].startswith('true')

    for command in ('execute as AsaSol run tag @s add bma_no_wing_flight',
                    'minecraft:tag AsaSol add bma_no_wing_flight'):
        cmd(command)
        if marked():
            print('MARK via',command,flush=True)
            break
    else:
        print('MARK via entity API',flush=True)
        action('mark')
    check('competition tag applied',marked())
    time.sleep(5.5)
    state('AsaSol', 'skin=0 authorized=false', 'competition lock')
    cmd('fill -5 129 -5 5 129 9 minecraft:air', .45)
    mouse(a.display, None, None, 0, .15)
    action('forbidden')
    state('AsaSol', 'authorized=false flying=false', 'competition fall')
    check('direct unauthorized start denied',
          'WING_FORBIDDEN falling=true started=false flying=false' in end('forbidden', 0))
    action('unmark')
    check('competition tag removed',not marked())
    place('virtual')
    a.key('F5')
    launch('virtual')
    place('return')
    state('AsaSol', 'flying=false', 'command teleport stops glide')
    launch('protected')
    invalid('invalid_glide', True)
    state('AsaSol', 'flying=false', 'correction stops glide')
    place('physical')
    cmd('item replace entity AsaSol armor.chest with minecraft:elytra')
    launch('physical', physical=True)
    cmd('tp AsaSol 0.5 100.5 0.5 0 0', 1.5)
    # Water can retain the vanilla fall-flying flag. Test landing on the solid ledge.
    state('AsaSol', 'authorized=false', 'no virtual authority in water')
    cmd('tp AsaSol 7.5 130 1.5 0 0', 2)
    end('tp final')
    landed = state('AsaSol', 'flying=false', 'physical landing')
    check('solid ledge', 'xyz=7.5,130.0,1.5' in landed and 'health=20.0' in landed)
    b.view(0, 'null')
    check('pilot alive', 'AsaSol fell from a high place' not in log.read_text())
    check('clients connected', a.proc.poll() is None and b.proc.poll() is None)
    check('probe clean', 'WING_ERROR' not in log.read_text())
    b.leave()
    a.leave()
    end('shutdown', 0)
