"""Reconcile static art, renderer lookup and the exact installed client's resource hashes."""
from pathlib import Path
from catalog import BASE,load
import csv,sys,hashlib,shutil,json
root=BASE/'BigMonCraft/skins'
out=root/'galeria-09'
lab=root/sys.argv[1]
proof=out/'provas'
proof.mkdir(exist_ok=True)
def table(name):
    f=lab/'evidence'/name
    text=f.read_text().replace(chr(92)+"t",chr(9)).replace(chr(92)+"n",chr(10))
    rows=list(csv.DictReader(text.splitlines(),delimiter='\t'))
    assert rows and all(r['status']=='ok' and r['expected']==r['resolved'] for r in rows)
    assert len({r['id'] for r in rows})==len(rows)
    (proof/name).write_text(text)
    return {r['id']:r for r in rows}
resources=table('resources.tsv')
resolved=table('renderers.tsv')
assert len(resources)==1823 and len(resolved)==1807
assert sum('/single/' in r['expected'] for r in resolved.values())==1679
assert all(r['source']=='bigminecraftaddons:trajes' for r in resources.values())
log=(root/(lab.name+'.log')).read_text(errors='replace')
assert 'Registered 1679 trainers' in log
assert 'ATELIER FRAMES END' in log and 'ATELIER COROA' in log
assert all((lab/'evidence'/(name+'.png')).is_file() for name in ['frente','costas','farol','defensor','comercio','servicos','vila'])
scenes={l.rsplit(' ',1)[-1] for l in log.splitlines() if 'ATELIER RENDER ' in l}
(proof/'resultado.txt').write_text('\n'.join(l for l in log.splitlines() if 'ATELIER ' in l or 'Registered 1679 trainers' in l)+'\n')
for p in (lab/'evidence').glob('*.png'):shutil.copyfile(p,proof/p.name)
rows=load(out/'catalogo.json')
for row in rows:
    k=row['id']
    row['production']='pendente'
    if not row['path']:continue
    found=resources[k]
    assert found['sha256']==row['sha256']
    row['runtime']='Recurso e SHA-256 confirmados'
    if k in resolved:
        assert resolved[k]['expected']==found['expected']
        row['runtime']+=' • caminho exato no '+('carregador' if row['kind']=='Torre' else 'renderizador')
    if k in ['nacar','guardiao_coroa','trainer_association','orange_merchant']:
        assert found['expected'] in scenes,k
    if found['expected'] in scenes:
        row['runtime']+=' • textura em cena de laboratório'
    row['pack']=found['source']
    row['review']='UV e marca automáticas • revisão individual pendente'
    if row.get('binding','').startswith('classe de dojo') and k in resolved:
        row['binding']='variação por classe confirmada no laboratório'
    if row['kind']=='Profissão':
        row['binding']='camada de aldeão • conferir combinação de tipo e profissão'
        if row['role']=='nurse_joy':row['condition']='reserva • registro atual cobblemon:nurse'
        else:row['review']='cena por profissão • validação visual da camada'
    if found['expected'] in scenes:
        row['review']='captura no laboratório'
    if k=='nacar':row['condition']='ator narrativo • laboratório'
    if k=='guardiao_coroa':row['condition']='cena simulada e gatilho de posição testados no laboratório'
for row in rows:
    if row['id']=='sacchi':row['condition']='classe do Farol, traje vinculado a Nácar'
    if row['id']=='mirror_clone':row['runtime']='simulação de clone, placa e textura sintética'
    if row['id']=='conquest':row['runtime']='posto confirmado • teste sintético de líder e limite da zona'
with (out/'revisao/indice.csv').open() as idx:
    spots={r['id']:r for r in csv.DictReader(idx)}
assert len(spots)==1823
for row in rows:
    if row['id'] in spots:
        pos=spots[row['id']]
        row['sheet']=int(pos['folha'])
        row['slot']=pos['posição']
        row['review']=row['review'].replace('revisão individual pendente','inspeção por prancha')
fields=['sheet','slot','theme','portrait','id','name','kind','role','condition','model','path','sha256','uv','contrast','badge','review','runtime','binding','sourceArt','production','pack']
with (out/'mapa.csv').open('w',encoding='utf-8-sig',newline='') as f:
    w=csv.DictWriter(f,fieldnames=fields,extrasaction='ignore')
    w.writeheader()
    w.writerows(rows)
(out/'catalogo.json').write_text(json.dumps(rows,ensure_ascii=False,indent=2))
template=Path(__file__).with_name('gallery.html').read_text()
template=template.replace('<main id="grid">','<p>Laboratório · <a href="provas/frente.png">Frente</a> · <a href="provas/costas.png">Costas</a> · <a href="provas/farol.png">Farol</a> · <a href="provas/defensor.png">Defensor</a> · <a href="provas/comercio.png">Comércio</a> · <a href="provas/servicos.png">Serviços</a> · <a href="provas/vila.png">Vila</a> · <a href="provas/recebidos.png">Porto</a> · <a href="provas/apos_interacao.png">Interação</a> · <a href="provas/vitoria.png">Vitória</a> · <a href="provas/renderers.tsv">Resolução</a></p><main id="grid">')
(out/'index.html').write_text(template.replace('CATALOG_DATA',json.dumps(rows,ensure_ascii=False).replace('<','\\u003c')))
print(len(rows),len(resources),len(resolved))
