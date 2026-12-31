"""Audit resource hashes, per-ID resolvers and the actual render layer requests."""
from pathlib import Path
from hashlib import sha256
import csv,sys,json
from catalog import BASE

root=BASE/'BigMonCraft/skins'
run=root/('full-'+str(int(sys.argv[1])))
out=root/('camadas-'+run.name)
proof=run/'evidence'
client,=(run/'mods').glob('bigminecraftaddons-*.jar')
build=json.loads((root/'galeria-09/provas/compilacao.json').read_text())
assert sha256(client.read_bytes()).hexdigest()==build['sha256']
log=(root/(run.name+'.log')).read_text(errors='replace')
assert 'ATELIER FRAMES END' in log and 'ATELIER WIN bma_vigia' in log
def read(name):
    with (proof/name).open() as f:
        return list(csv.DictReader(f,delimiter='\t'))
seen={}
for file in sorted(proof.glob('layers-*.tsv')):
    for row in read(file.name):
        seen.setdefault(row['texture'],[]).append(file.stem[7:]+'#'+row['slot'])
catalog={r['id']:r for r in json.loads((root/'galeria-09/catalogo.json').read_text())}
entries=read('resources.tsv')
paths=read('renderers.tsv')
assert len(entries)==len({r['id'] for r in entries})==1823
assert len(paths)==len({r['id'] for r in paths})==1807
assert all(r['expected']==r['resolved'] and r['status']=='ok' for r in entries+paths)
assert all(r['source']=='bigminecraftaddons:trajes' and catalog[r['id']]['sha256']==r['sha256'] for r in entries)
resolver={r['id']:r['resolved'] for r in paths}
events=[]
for r in entries:
    key=r['id']
    path=r['expected']
    assert path==catalog[key]['path'][7:].replace('/',':',1)
    if key in resolver:assert path==resolver[key]
    scenes=seen.get(path,[])
    source='resolução individual' if key in resolver else 'camada solicitada' if scenes else 'somente recurso'
    events.append((key,path,source,','.join(scenes),r['sha256']))
missing={e[0] for e in events if e[2]=='somente recurso'}
print('Somente recurso',sorted(missing))
assert missing<={'raid_artist','villager_nurse_joy','zombie_villager_nurse_joy','red_merchant','christmas_merchant'}
assert not {'red_merchant','christmas_merchant'}<=missing
if (proof/'layers-mercador_NONE.tsv').exists():
    assert 'ATELIER CALENDAR restored' in log
    assert missing=={'raid_artist','villager_nurse_joy','zombie_villager_nurse_joy'}
    byid={e[0]:e[3].split(',') for e in events}
    for mode,name in [('NONE','red_merchant'),('CHRISTMAS','christmas_merchant')]:
        assert 'mercador_'+mode+'#1' in byid[name]
        assert 'mercador_'+mode+'#2' in byid['orange_merchant']
    assert {'farol#0','farol#1'}<=set(byid['nacar'])
    assert 'defensor#3' in byid['guardiao_coroa']
    assert 'comercio#3' in byid['villager_cobble_merchant']
    assert 'vila#2' in byid['villager_entrepreneur'] and 'vila#2' in byid['villager_traditional']
assert len([k for k,v in resolver.items() if '/single/' in v])==1679
out.mkdir(exist_ok=True)
with (out/'cobertura.tsv').open('w') as f:
    w=csv.writer(f,delimiter='\t')
    w.writerow(['id','caminho','prova','cena#posição','sha256'])
    w.writerows(events)
print('Exatos',len(resolver),'adicionais',len(events)-len(resolver)-len(missing),'recursos',len(entries))
