"""Read only the technical NPC data. Never copy third-party skins."""
import json, re, zipfile, hashlib, collections
from pathlib import Path
from argparse import ArgumentParser

BASE = Path.home() / 'Documentos/ChatGPT/bigbangcraft'
MODS = Path.home() / 'Documents/curseforge/minecraft/Instances/BigMonCraft - O inicio/mods'
CIR = BASE / 'BigMonCraft/CincoLuzes/oficial'
R = 'assets/rctmod/textures/trainers/single/'
def load(path):
    return json.loads(path.read_text())
def archive(prefix):
    path, = MODS.glob(prefix+'*.jar')
    return zipfile.ZipFile(path)
def index(z,folder):
    return {Path(n).stem:json.loads(z.read(n)) for n in sorted(z.namelist())
            if n.startswith(folder+'/') and n.endswith('.json') and '/' not in n[len(folder)+1:]}
def catalog():
    rows=[]
    def add(id,name,kind,role,path,condition,model='classic',**kwargs):
        rows.append(dict(id=id,name=name,kind=kind,role=role,path=path,
                         condition=condition,model=model,**kwargs))
    z=archive('rctmod-')
    assert hashlib.sha256(Path(z.filename).read_bytes()).hexdigest().startswith('2e3d2c610129')
    groups=index(z,'data/rctmod/mobs/trainers/groups')
    rules=index(z,'data/rctmod/mobs/trainers/single')
    defs=index(z,'data/rctmod/trainers')
    assert len(defs)==1559
    with archive('Cobblemon-fabric-') as dex:
        species={Path(n).stem:json.loads(dex.read(n)) for n in dex.namelist() if n.startswith('data/cobblemon/species/generation') and n.endswith('.json')}
    for k,v in defs.items():
        counts=collections.Counter()
        for member in v.get('team',[]):
            mon=species.get(member['species'].split(':')[-1].split()[0],{})
            counts.update(t for t in (mon.get('primaryType'),mon.get('secondaryType')) if t)
        theme=counts.most_common(1)[0][0] if counts else ''
        g=max((t for t in groups if k==t or k.startswith(t+'_')),key=len,default='')
        rule=rules[k] if k in rules else groups[g]
        series=rule['series']
        add(k,v['name'],'RCT',g or rule['type'],R+k+'.png',
            'série '+','.join(series) if series else 'sem restrição de série',
            theme=theme,source='single/'+k if k in rules else 'groups/'+g,
            weight=rule['spawnWeightFactor'],biomes=rule.get('biomeTagWhitelist',[]),
            excluded=rule.get('biomeTagBlacklist',[]),prior=rule.get('requiredDefeats',[]),
            optional=rule['optional'],ace=v['team'][-1]['species'] if v.get('team') else '')
    add('trainer_association','Associação RCT','RCT serviço','associação',
        'assets/rctmod/textures/entity/trainer_association.png','spawnTrainerAssociation','villager')
    for pack,folder,kind in [('rotas',CIR/'base/datapacks/rotas','Jornada'),
                             ('cinco_luzes',CIR/'payload/datapacks/cinco_luzes','Cinco Luzes'),
                             ('vigia',BASE/'cobblemon/servidor-teste/world/datapacks/vigia','Farol')]:
        route=load(CIR/'base/datapacks/rotas/data/bigminecraftaddons/journey/route.json')
        circuit=load(CIR/'payload/config/bmccircuito/roteiro.json')
        loc={i['id']:i['place'] for i in route}
        loc.update({i['id']:circuit['regions'][i['region']] for i in circuit['steps']})
        for f in sorted((folder/'data/rctmod/trainers').glob('*.json')):
            k=f.stem
            v=load(f)
            mob=folder/'data/rctmod/mobs/trainers/single'/f.name
            w=load(mob).get('spawnWeightFactor',0) if mob.exists() else 0
            add(k,v['name'],kind,loc.get(k,'Ruínas do Farol'),R+k+'.png',
                'bioma e progressão' if w else ('ator de expedição a validar' if kind=='Farol' else 'posto de campanha'),
                weight=w,ace=v['team'][-1]['species'],source=pack)
    guias=load(CIR/'base/config/bigmonnpcs/guias.json')
    labels=load(BASE/'cobblemon/campanha54/config/bigmonnpcs/rotulos.json')
    assert len(guias)==87 and not any(x['id']=='v08' for x in guias)
    for v in sorted(guias,key=lambda v:v['id']):
        k='bmc_ruinas_'+v['id']
        label=re.sub('§.','',labels[k]['hologram']['lines'][0]).split(' • ',1)[-1]
        add(k,label,'Porto',v['nome'],'assets/bigminecraftaddons/textures/guias/'+k+'.png','Essentials habilitado')
    add('pescador_porto','Pescador do Porto','Porto','Pesca','assets/bigminecraftaddons/textures/guias/pescador_porto.png','Essentials habilitado')
    for i in range(1,10):
        add('tower_'+str(i),'Battle Tower '+str(i),'Torre','competidor',
            f'assets/cobblemon_battle_tower/textures/entity/trainer/trainer_{i}.png','sorteio')
    z=archive('cobblemonraiddens-')
    for k,v in index(z,'assets/cobblemonraiddens/bedrock/npcs/variations/trainers').items():
        var,=v['variations']
        assert var['model']=='cobblemon:alex.geo'
        path='assets/'+var['texture'].replace(':','/')
        add('raid_'+k,k,'Raid',Path(path).stem,path,'aliado por tipo','slim',missingBase=path not in z.namelist())
    add('raid_artist','Artist','Raid','artist','assets/cobblemonraiddens/textures/npcs/trainers/artist.png',
        'recurso sem vínculo no cliente 0.14.7','slim')
    for k,v in index(archive('legendarymonuments-'),'data/cobblemon/npcs').items():
        resource=v.get('resourceIdentifier')
        if resource=='cobblemon:calyrex':
            add(k,k,'Monumentos',resource,None,'criatura sem uniforme','externo')
        else:
            add(k,k,'Monumentos',resource,'assets/bigminecraftaddons/textures/monumentos/'+k+'.png',
                'classe de dojo compartilhada' if 'dojo_student' in resource else 'variação Bedrock do mod')
    for k,n in [('nacar','Nácar'),('guardiao_coroa','Guardião da Coroa')]:
        add(k,n,'Narrativa',n,'assets/bigminecraftaddons/textures/atores/'+k+'.png','ator Cobblemon, vínculo pendente')
    for k in ['bmc_ruinas_v08','mirror_clone','conquest','sacchi','standard','ai_test','kitchen_sink']:
        add(k,k,'Especial',k,None,{'bmc_ruinas_v08':'ausente em produção','mirror_clone':'dinâmico',
            'conquest':'guardião ou dinâmico','nacar':'revelação do Vigia','sacchi':'verificar uso','standard':'classe base'}.get(k,'teste'),'externo')
    for mod,role in [('cobblemon','nurse'),('cobblemon','nurse_joy'),('cobbledollars','cobble_merchant'),('legendarymonuments','entrepreneur')]:
        for shape in ['villager','zombie_villager']:
            add(shape+'_'+role,role,'Profissão',role,f'assets/{mod}/textures/entity/{shape}/profession/{role}.png','por profissão',shape)
    add('villager_traditional','Vila tradicional','Profissão','traditional','assets/legendarymonuments/textures/entity/villager/type/traditional.png','traje regional sob a profissão','villager')
    for variant,title,condition in [('red','Rubro','normal'),('orange','Âmbar','nome especial morshu'),('christmas','Solstício','Natal')]:
        role=variant+'_merchant'
        add(role,'Mercador • '+title,'Mercador',role,f'assets/supplementaries/textures/entity/misc/{role}.png',condition,'villager')
    assert len({i['id'] for i in rows})==len(rows)
    paths=[i['path'] for i in rows if i['path']]
    assert len(set(paths))==len(paths)
    generic={'Team Rocket Grunt','Team Galactic Grunt','Team Rocket Admin','Shadow Grunt','Bug Catcher','Burglar','Channeler','Friendly Thug','Science Society Scientist','Silly Jojo Fan'}
    same=collections.Counter(r['name'] for r in rows if r['kind']=='RCT')
    for r in rows:
        name=r['name']
        if r['kind']=='Farol':r['portrait']=name
        if r['kind']=='RCT' and same[name]>1 and name not in generic:
            r['portrait']=name.removeprefix('Title Defense ').removeprefix('Elite Four ').replace('Champion Terry','Rival Terry')
    return rows

if __name__=='__main__':
    rows=catalog()
    print(collections.Counter(y['kind'] for y in rows))
    print(collections.Counter(y['condition'] for y in rows if y['kind']=='RCT'))
