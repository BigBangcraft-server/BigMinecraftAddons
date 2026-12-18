"""Valida os destinos da malha atual usando as mesmas regras de caminhada do jogo."""
import json
from pathlib import Path

from mapa import flood

ROOT = Path(__file__).parent
route = json.loads((ROOT/'route.json').read_text())
missions = json.loads((ROOT/'missions.json').read_text())
all_missions = missions['fixed'] + missions['daily']
entries = {m['id']: m for m in all_missions}
assert len(entries) == len(all_missions) == 192
intro = 'visita_inicial boas_vindas porto_p01 porto_p02 parceiro porto_p03'.split()
assert [m['id'] for m in missions['fixed'][:len(intro)]] == intro
auto = {s['mission'] for s in route}|{'licenca_porto'}|{f'porto_p0{i}' for i in range(4,10)}
discoveries = {key for key in entries if key.startswith('descoberta_')}
assert len(discoveries)==20
auto.update(discoveries)
for m in entries.values():
    assert 0 < len(m['hint']) <= 240 and 0 < len(m['title']) <= 120, m['id']
    if m['objective']['type'] != 'read' and m['id'] not in intro and m['id'] not in auto:
        assert 'Resgat' in m['hint'], m['id']

roads, targets = {}, {}
for line in (ROOT/'porto.tsv').read_text().splitlines():
    a = line.split()
    if len(a) == 3:
        x, y, z = map(int, a)
        assert (x, z) not in roads and not targets
        roads[x, z] = y
    else:
        key, *v = a
        assert key in entries and key not in targets and len(v) == 5
        targets[key] = tuple(map(int, v))
assert discoveries <= targets.keys()
assert len(route) == 54
assert set(intro) - set(targets) == {'parceiro', 'boas_vindas'}
spawn = targets['visita_inicial'][:2]
assert spawn in roads
reachable = flood(roads, spawn)
for m, (ax, az, *_finish) in targets.items():
    assert (ax, az) in reachable, f'Entrada sem caminho desde o Porto: {m}'
for r in route:
    if not r['y']:
        assert r['mission'] not in targets
        continue
    assert targets[r['mission']][2:] == tuple(r[k] for k in 'xyz')

# Nenhuma rota é calculada a partir da praça após a conversa inicial.
steps = [m for m in intro if m in targets] + ['primeira_captura','treino_lago','insignia_agua',
    'porto_dungeon','porto_safari','insignia_planta','licenca_porto']
start = spawn
for key in steps + [k for k in targets if k not in steps]:
    destination = targets[key][:2]
    parents = flood(roads, destination)
    path = [start]
    while path[-1] != destination:
        path.append(parents[path[-1]])
    length = len(path) - 1
    assert length <= 1100, (key, length)
    print(f'{key:22} {length:4} blocos')
    start = destination if key in steps else spawn
print(len(entries), 'missões,', len(reachable), 'de', len(roads), 'pontos alcançáveis,', len(targets), 'destinos conectados')
