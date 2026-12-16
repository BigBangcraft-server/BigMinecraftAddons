"""Valida o mesmo grafo e a mesma ordem de vizinhos do MissionTrail.java."""
import json
from pathlib import Path

from mapa import SPAWN, destinations, flood

ROOT = Path(__file__).parent
route = json.loads((ROOT/'route.json').read_text())
missions = json.loads((ROOT/'missions.json').read_text())
all_missions = missions['fixed'] + missions['daily']
entries = {m['id']: m for m in all_missions}
assert len(entries) == len(all_missions) == 138
intro = 'visita_inicial boas_vindas porto_p01 porto_p02 parceiro porto_p06 porto_p08 porto_p07 porto_p03 porto_p09 porto_p05 porto_p04'.split()
assert [m['id'] for m in missions['fixed'][:len(intro)]] == intro
for m in entries.values():
    assert 0 < len(m['hint']) <= 240 and 0 < len(m['title']) <= 120, m['id']
    if m['objective']['type'] != 'read' and m['id'] not in intro:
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
assert targets == destinations()
assert len(targets) == 42
assert set(intro) - set(targets) == {'parceiro', 'boas_vindas'}
assert len(flood(roads, SPAWN)) == len(roads)
for m, (ax, az, x, y, z) in targets.items():
    assert abs(ax-x) + abs(az-z) + abs(roads[ax, az]-y) <= 1, m
for r in route:
    assert targets[r['mission']][2:] == tuple(r[k] for k in 'xyz')
assert targets['treino_lago'][2:] == (2176, 116, -2522)
for z in range(-2522, -2472):
    assert abs(roads[2176, z] - roads[2176, z+1]) <= 1

# Nenhuma rota é calculada a partir da praça após a conversa inicial.
steps = [m for m in intro if m in targets] + ['primeira_captura'] + [r['mission'] for r in route]
limits = [5, 25, 80, 110, 75, 75, 115, 105, 70, 140, 80, 15, 180, 250, 260, 250,
          300, 275, 620, 490, 15, 320, 740, 265, 250, 445, 460]
assert len(steps) == len(limits)
start = SPAWN
for key, limit in zip(steps, limits):
    destination = targets[key][:2]
    parents = flood(roads, destination)
    path = [start]
    while path[-1] != destination:
        path.append(parents[path[-1]])
    length = len(path) - 1
    assert 0 < length <= limit, (key, length)
    if key.startswith('insignia_'):
        assert SPAWN not in path, key
    print(f'{key:22} {length:4} blocos')
    start = destination
print(len(entries), 'missões,', len(roads), 'pontos conectados,', len(targets), 'destinos')
