from pathlib import Path
from hashlib import sha256
import json,zipfile,sys,csv,collections
from xml.etree import ElementTree as ET
from catalog import BASE
root=BASE/'BigMonCraft/skins'
version=Path(__file__).with_name('client-version.txt').read_text().strip()
jar='bigminecraftaddons-'+version.replace('+','-')+'-client.jar'
lab=root/'full-10'
g=root/'galeria-08'
donor,=(BASE/'candidatos/gemas47').glob('*vitrine.5-client.jar')
digest=lambda file:sha256(file.read_bytes()).hexdigest()
assert digest(donor)=='3423f6e234a691f14c39849ec96f50ad0dcdfb77becd6127081f2a577a3dbf8d'
assert digest(lab/'mods'/jar)==digest(root/jar)
assert len(version)<=64
with zipfile.ZipFile(donor) as d, zipfile.ZipFile(root/jar) as z, zipfile.ZipFile(g/'Trajes-BigBangCraft.zip') as pack:
 assert not z.testzip() and not any('AtelierLab' in k for k in z.namelist())
 assert all(z.read('resourcepacks/trajes/'+p)==pack.read(p) for p in pack.namelist())
 changes=sorted(k for k in d.namelist() if z.read(k)!=d.read(k))
 assert changes==['bigminecraftaddons.client.mixins.json','fabric.mod.json']
 original,updated=[json.loads(j.read('fabric.mod.json')) for j in (d,z)]
 original['version']=version
 original['entrypoints']['client'].append('com.pedrodalben.bigminecraftaddons.client.wardrobe.AtelierPack')
 assert original==updated
 before,after=[json.loads(j.read(changes[0])) for j in (d,z)]
 before['client'].extend(['PortoWardrobe','NarrativeWardrobe','DefenderLabel','TowerWardrobe'])
 assert before==after
 assert sum(k.endswith('.class') for k in set(z.namelist())-set(d.namelist()))==6
 rows=json.loads((g/'catalogo.json').read_text())
 for r in rows:
  if r.get('path'):
   assert sha256(pack.read(r['path'])).hexdigest()==r['sha256']
   assert (g/'views'/(r['id']+'.png')).is_file()
   assert (g/'revisao'/('%02d.png'%r['sheet'])).is_file()
tests=[ET.parse(f).getroot() for f in Path('build/test-results/test').glob('TEST-*.xml')]
counts={k:sum(int(t.get(k))for t in tests)for k in ['tests','errors','failures','skipped']}
assert any(t.get('name').endswith('WardrobeVersionTest')for t in tests)
assert counts['tests']>0 and not any(counts[k] for k in ('errors','failures','skipped'))
results=dict(base=digest(donor),client=jar,version=version,sha256=digest(root/jar),changed=changes,pack=digest(g/'Trajes-BigBangCraft.zip'),checks=counts,
 models=collections.Counter(r['model'] for r in rows),sources=collections.Counter(r['kind'] for r in rows if r.get('path')),status='laboratório')
(g/'provas/compilacao.json').write_text(json.dumps(results,ensure_ascii=False,indent=2))
print(results)
