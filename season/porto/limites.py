"""Verifica se a trilha de entrada cabe na fronteira antes da licença."""
import argparse
import json
from pathlib import Path

from mapa import flood

root = Path(__file__).parent
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--fronteira', type=Path, default=root / 'porto.json')
args = parser.parse_args()
border = json.loads(args.fronteira.read_text())['border']
edges = list(zip(border, border[1:] + border[:1]))


def inside(x, z):
    x, z = x + .5, z + .5  # centro do bloco, como nas partículas
    return sum((a[1] > z) != (b[1] > z) and
               x < a[0] + (z - a[1]) * (b[0] - a[0]) / (b[1] - a[1])
               for a, b in edges) % 2


roads, goals = {}, {}
for line in (root / 'porto.tsv').read_text().splitlines():
    fields = line.split()
    if len(fields) == 3:
        x, y, z = map(int, fields)
        if inside(x, z):
            roads[x, z] = y
    elif len(fields) == 6:
        goals[fields[0]] = tuple(map(int, fields[1:3]))

start = goals['visita_inicial']
assert start in roads, 'A entrada do Porto precisa estar dentro da fronteira'
seen = flood(roads, start)
opening = ('porto', 'insignia_agua', 'insignia_planta', 'treino_lago',
           'primeira_captura', 'farol_facil', 'licenca', 'visita_inicial')
restricted = {name: point for name, point in goals.items() if name.startswith(opening)}
for name, point in restricted.items():
    assert point in seen, f'Destino sem caminho dentro da fronteira: {name}'
print(f'{len(restricted)} destinos conectados dentro da fronteira inicial')
