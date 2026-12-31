"""Compare the isolated client input to the read-only server inventory of 31 Dec 2026."""
import sys,hashlib,json,zipfile
from catalog import BASE
root=BASE/'BigMonCraft/skins'
run=root/('full-'+str(int(sys.argv[1])))
out=root/('camadas-'+run.name)
sha=lambda b:hashlib.sha256(b).hexdigest()
jar,=(run/'mods').glob('rctmod-*.jar')
rct=sha(jar.read_bytes())
assert rct=='2e3d2c61012900fcf5a957e29676269958facca593debc7a9e095138546acb0a'
groups={
 'rotas':('4837bff69921ed2c316073450e08dabb322b25ae44412ca6cb258b7bc91aec02','0b0f4ac327e84fc2f7b6a70874c420ffe07bb4a9874c17f4d719e0687f981652','42aacd6ab7e2aabf3b4439d90c5991de0ab0e92917ff810c140901ed964a1a37'),
 'cinco_luzes':('d1cba5c04ef2da6120f4eba0f264084e20576a0fb7a0c4c748940815379f3fcb','7d614cde2f051afc123708803cde159b6f40fd8b3d78fd2286d4581d2ea4a9c8'),
 'vigia':('24cc1942c30189369c658165fed956b78bdd5277615862c9ed31a02446b8b63d',)
}
c=BASE/'BigMonCraft/CincoLuzes/oficial'
result={'rctmod':rct}
with zipfile.ZipFile(run/'mods/atelier-test.jar') as z:
    for key,checks in groups.items():
        folder={'rotas':c/'base/datapacks/rotas','cinco_luzes':c/'payload/datapacks/cinco_luzes','vigia':BASE/'cobblemon/servidor-teste/world/datapacks/vigia'}[key]
        for name,expected in zip(('trainers','mobs/trainers/single','series'),checks):
            d=(c/'payload/datapacks/rotas' if name=='series' else folder)/'data/rctmod'
            lines=[]
            for file in sorted((d/name).glob('*.json')):
                path=file.relative_to(d).as_posix()
                data=z.read('data/rctmod/'+path)
                assert data==file.read_bytes(),path
                lines.append(sha(data)+'  '+path+'\n')
            assert sha(''.join(sorted(lines)).encode())==expected,(key,name)
            result[key+'/'+name]=[len(lines),expected]
    compat='data/cobblemon/callbacks/battle_victory/'
    lines=[sha(z.read(k))+'  datapacks/compat/'+k+'\n' for k in z.namelist() if k.startswith(compat)]
    assert len(lines)==12
    result['compat']=sha(''.join(sorted(lines)).encode())
    assert result['compat']=='deb36288207c4e436375d69a4412ffa59d8b839eb1c328357979e33b983de58b'
out.mkdir(exist_ok=True)
(out/'servidor.json').write_text(json.dumps(result,indent=2)+'\n')
print({k:v[0] for k,v in result.items() if type(v)==list})
