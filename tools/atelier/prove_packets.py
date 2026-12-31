"""Verify the dedicated packet probe against the unchanged release, with no personal data."""
import csv,json,sys,hashlib,shutil
from pathlib import Path
from catalog import BASE
root=BASE/'BigMonCraft/skins'
lab=root/('full-'+str(int(sys.argv[1])))
out=root/'validacao-conectada'
out.mkdir(exist_ok=True)
catalog=json.loads((root/'galeria-08/catalogo.json').read_text())
client,=(lab/'mods').glob('bigminecraftaddons-*.trajes.8-client.jar')
digest=hashlib.sha256(client.read_bytes()).hexdigest()
assert digest=='759b26241733ff5b06c6701e4a6d86f91c97993ee80218430c2a08f269915ae9'
logs=(root/(lab.name+'.log')).read_text(errors='replace').splitlines()
expected={r['id']:r['path'][7:].replace('/',':',1) for r in catalog if r['kind']=='Porto' or r['id'] in ('bma_rota_04','luzes_bmc_01')}
with (lab/'evidence/recebidos.tsv').open() as stream:
 rows=list(csv.DictReader(stream,delimiter='\t'))
assert len(rows)==90
assert {r['id']:r['texture'] for r in rows if r['status']=='ok'}==expected
for condition in ['Registered 1679 trainers','ATELIER RECEIVED 88 Essentials + 2 RCT, sem OP','ATELIER COROA','ATELIER FRAMES END','ATELIER RESOURCE total=1823 rct=1679 failed=0','ATELIER CHECKED 1807','ATELIER SERVER INTERACTION bma_rota_04 OK','ATELIER SERVER INTERACTION luzes_bmc_01 OK']:
 assert any(condition in l for l in logs),condition
for name in ['recebidos.tsv','recebidos.png','apos_interacao.png']:
 shutil.copyfile(lab/'evidence'/name,out/name)
(out/'resultado.txt').write_text('SHA-256 '+digest+'\n'+'\n'.join(l for l in logs if ('ATELIER 'in l and 'ATELIER RENDER' not in l)or 'Registered 1679 trainers'in l)+'\n')
print((out/'resultado.txt').read_text())
