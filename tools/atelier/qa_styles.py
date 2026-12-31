from pathlib import Path
from collections import defaultdict, Counter
from PIL import Image
import hashlib,csv,json
from catalog import BASE
g=BASE/'BigMonCraft/skins/galeria-09'
rows=json.loads((g/'catalogo.json').read_text())
groups=defaultdict(set)
shapes=defaultdict(list)
with (g/'revisao/formas.csv').open('w') as f:
 w=csv.writer(f)
 w.writerow(['id','forma_sem_paleta','rosto','tema','corte','acessorio','motivo'])
 for r in rows:
  if not r.get('layers'):continue
  t=Image.open(g/'pack'/r['path'])
  inv={}
  k=hashlib.sha256(bytes(inv.setdefault(c,len(inv))for c in t.getdata())).hexdigest()
  shapes[k].append(r['id'])
  style=r['style']
  if r.get('portrait'):groups[r['portrait']].add(tuple(style[a]for a in ['skin','hair','eyes','fringe']))
  w.writerow([r['id'],k,r.get('portrait'),r.get('theme'),style['cut'],style['hat'],style['prop']])
assert all(len(v)==1 for v in groups.values())
assert len([r for r in rows if r['kind']=='Farol'])==12
assert len({r['portrait']for r in rows if r['kind']=='Farol'})==3
a=Counter(r['role']for r in rows if r['kind']=='RCT')
print(len(shapes),len(groups),len(a),[v for v in shapes.values() if len(v)>1][:5])
assert len(shapes)==1810
