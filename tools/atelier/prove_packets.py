"""Verify the dedicated packet probe against the unchanged release, with no personal data."""
import csv,json,sys,hashlib,shutil
from pathlib import Path
from catalog import BASE
root=BASE/'BigMonCraft/skins'
lab=root/('full-'+str(int(sys.argv[1])))
out=root/('camadas-'+lab.name) if '--layers' in sys.argv else root/'validacao-09'
out.mkdir(exist_ok=True)
catalog=json.loads((root/'galeria-09/catalogo.json').read_text())
client,=(lab/'mods').glob('bigminecraftaddons-*.trajes.9-client.jar')
digest=hashlib.sha256(client.read_bytes()).hexdigest()
assert digest=='5a2447d2a3420bf190ff9b84655d6445709f69e088f2fee469e936ad8c5c102a'
logs=(root/(lab.name+'.log')).read_text(errors='replace').splitlines()
expected={r['id']:r['path'][7:].replace('/',':',1) for r in catalog if r['kind']=='Porto' or r['id'] in ('bma_rota_04','luzes_bmc_01')}
with (lab/'evidence/recebidos.tsv').open() as stream:
 rows=list(csv.DictReader(stream,delimiter='\t'))
assert len(rows)==90
assert {r['id']:r['texture'] for r in rows if r['status']=='ok'}==expected
for condition in ['Registered 1679 trainers','ATELIER RECEIVED 88 Essentials + 2 RCT, sem OP','ATELIER COROA','ATELIER FRAMES END','ATELIER RESOURCE total=1823 rct=1679 failed=0','ATELIER CHECKED 1807','ATELIER SERVER INTERACTION bma_rota_04 OK','ATELIER SERVER INTERACTION luzes_bmc_01 OK']:
 assert any(condition in l for l in logs),condition
import re
battle=['ATELIER SERIES bigmoncraft','ATELIER TRIAL rctmod:textures/trainers/single/bma_vigia.png SUCCESS','ATELIER BATTLE started','ATELIER MOVE ','ATELIER WIN bma_vigia']
events=[next(i for i,line in enumerate(logs) if key in line)for key in battle]
assert events==sorted(events)
won=re.search(r'xp (\d+) -> (\d+)',logs[events[-1]])
assert won and int(won[2])>int(won[1])
assert not any('ClassCastException' in l or 'Encountered an unexpected exception' in l for l in logs)
for name in ['recebidos.tsv','recebidos.png','apos_interacao.png','vigia.png','vitoria.png']:
 shutil.copyfile(lab/'evidence'/name,out/name)
(out/'resultado.txt').write_text('SHA-256 '+digest+'\n'+'\n'.join(l for l in logs if ('ATELIER 'in l and 'ATELIER RENDER' not in l)or 'Registered 1679 trainers'in l)+'\n')
print((out/'resultado.txt').read_text())
