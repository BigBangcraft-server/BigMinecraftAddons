"""Reconstrói a malha a partir da vistoria do mapa e das correções de piso."""
from collections import deque
from pathlib import Path

ROOT = Path(__file__).parent
ORIGINAL = Path.home() / "Documentos/ChatGPT/bigbangcraft/cobblemon/implantacao/vistoria/altura.resultado"
SPAWN = (2176, -2473)
DIRECTIONS = ((0, -1), (0, 1), (1, 0), (-1, 0))


def flood(grid, start):
    queue = deque([start])
    parent = {start: None}
    while queue:
        x, z = queue.popleft()
        for dx, dz in DIRECTIONS:
            point = x + dx, z + dz
            if point in grid and point not in parent and abs(grid[point] - grid[x, z]) <= 1:
                parent[point] = x, z
                queue.append(point)
    return parent


def read_grid():
    columns = {}
    for line in ORIGINAL.read_text().splitlines():
        if not line.startswith('read '):
            continue
        _, x, y, z, block = line.split()
        col = columns.setdefault((int(x), int(z)), (int(y), []))
        col[1].append(block.split('}')[0].split(':')[-1])
    grid = {}
    for key, (y, blocks) in columns.items():
        i = 1 if blocks[1] == 'air' else 2
        if (blocks[i-1] not in ('air', 'water')
                and (blocks[i] == 'air' or blocks[i].endswith('stairs'))
                and blocks[i+1:i+3] == ['air', 'air']):
            grid[key] = y + i + int(blocks[i].endswith("stairs"))
    # Posições X/Z da vistoria antiga podem ter um novo piso em outra altura.
    for line in (ROOT/'bloqueios.tsv').read_text().splitlines():
        grid.pop(tuple(map(int, line.split())), None)
    for file in ('ponte.tsv', 'serra.tsv', 'interiores.tsv', 'escadas.tsv'):
        for line in (ROOT/file).read_text().splitlines():
            x, y, z = map(int, line.split())
            grid[x, z] = y
    return {point: grid[point] for point in flood(grid, SPAWN)}


def destinations():
    targets = {}
    for line in (ROOT/'destinos.tsv').read_text().splitlines():
        key, *fields = line.split()
        assert key not in targets and len(fields) == 5, key
        targets[key] = tuple(map(int, fields))
    targets['licenca_porto'] = targets['porto_p02']
    targets['porto_dungeon'] = targets['farol_facil']
    targets['porto_safari'] = targets['safari']
    targets['mercado'] = targets['porto_p09']
    targets['cambio'] = targets['porto_p04']
    targets['farol_primeira_chave'] = targets['insignia_agua']
    for suffix in 'medio dificil impossivel contrato_concluido fragmentos raid_drop bau parceiro'.split():
        targets['farol_'+suffix] = targets['farol_facil']
    return targets


if __name__ == '__main__':
    grid = read_grid()
    targets = destinations()
    assert all(t[:2] in grid for t in targets.values())
    with (ROOT/'porto.tsv').open('w') as out:
        for x, z in sorted(grid):
            print(x, grid[x, z], z, file=out)
        for key, coords in targets.items():
            print(key, *coords, file=out)
    print(len(grid), 'pontos conectados e', len(targets), 'destinos')
