import csv, hashlib, json,zipfile
from catalog import BASE
root=BASE/'BigMonCraft/skins'
out=root/'galeria-09'
mods={'bigminecraftaddons','cobblemon','cobblemon_battle_tower','cobblemonraiddens','cobbledollars','rctapi','rctmod','legendarymonuments','supplementaries'}
with (out/'provas/fontes.csv').open('w',encoding='utf-8-sig') as f:
 w=csv.writer(f)
 w.writerow(['mod','versão','declaração em fabric.mod.json','sha256 do JAR lido','uso'])
 for p in sorted((root/'full-15/mods').glob('*.jar')):
  with zipfile.ZipFile(p)as z:
   if 'fabric.mod.json' not in z.namelist():continue
   try:m=json.loads(z.read('fabric.mod.json'),strict=False)
   except ValueError:continue
  key=m['id']
  if key not in mods:continue
  mods.remove(key)
  use='Base do cliente BigBangCraft e alterações próprias' if key=='bigminecraftaddons' else 'Referência técnica de modelo ou caminho. Sem importar pixels ou incluir o JAR.'
  w.writerow([key,m['version'],m.get('license','sem declaração'),hashlib.sha256(p.read_bytes()).hexdigest(),use])
 assert not mods,mods
 w.writerow(['BigBangCraft','Além das Ruínas','Identidade visual do projeto','','Redução desenhada em código a partir de headerlogo.png e da paleta de IDENTIDADE_VISUAL.md'])
