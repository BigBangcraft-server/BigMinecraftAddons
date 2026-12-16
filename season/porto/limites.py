import json,collections
from pathlib import Path
root=Path(__file__).parent
config=json.loads((root/'porto.json').read_text())
P=config['border']
def inside(x,z):
 return sum((a[1]>z)!=(b[1]>z) and x<a[0]+(z-a[1])*(b[0]-a[0])/(b[1]-a[1]) for a,b in zip(P,P[1:]+P[:1]))%2
roads=set()
for l in (root/'porto.tsv').open():
 v=l.split()
 if len(v)==3:
  x,y,z=map(int,v)
  if inside(x,z):roads.add((x,z))
seen={(2176,-2473)}; queue=collections.deque(seen)
while queue:
 x,z=queue.popleft()
 for n in [(x+1,z),(x-1,z),(x,z+1),(x,z-1)]:
  if n in roads and n not in seen:seen.add(n);queue.append(n)
print(len(roads),len(seen))
for l in (root/'porto.tsv').open():
 a=l.split()
 if len(a)==6 and a[0].startswith(('porto','insignia_agua','insignia_planta','treino_lago','primeira_captura','farol_facil','licenca','visita_inicial')):
  assert tuple(map(int,a[1:3])) in seen, a[0]
