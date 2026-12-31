from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import json,csv,collections
s=Path.home()/'Documentos/ChatGPT/bigbangcraft/BigMonCraft/skins'
g=s/'galeria-08'
out=g/'revisao'
out.mkdir(exist_ok=True)
data=[i for i in json.loads((g/'catalogo.json').read_text())if i.get('path')]
a={r['id']:r.get('sha256')for r in json.loads((s/'galeria-07/catalogo.json').read_text())}
import sys
if '--changes' in sys.argv:
 data=[r for r in data if r['sha256']!=a[r['id']]]
 out=g/'alterados'
 out.mkdir(exist_ok=True)
order=['Porto','Jornada','Cinco Luzes','Farol','Narrativa','Profissão','Mercador','RCT serviço','Torre','Raid','Monumentos','RCT']
data.sort(key=lambda r:(order.index(r['kind']),r['role'] if r['kind']=='RCT' else '',r.get('portrait',''),r['id']))
font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',10)
with (out/'indice.csv').open('w') as f:
 w=csv.writer(f)
 w.writerow(['folha','posição','id','nome','família','função','mudou'])
 for offset in range(0,len(data),100):
  batch=data[offset:offset+100]
  im=Image.new('RGB',(1100,104*((len(batch)+9)//10)),'#142331')
  d=ImageDraw.Draw(im)
  for j,r in enumerate(batch):
   pic=Image.open(g/'views'/(r['id']+'.png')).resize((105,84),Image.Resampling.NEAREST)
   x,y=(j%10)*110,(j//10)*104
   d.rectangle((x,y,x+107,y+101),fill='#263e4a' if j%2 else '#304853')
   im.paste(pic,(x+1,y),pic)
   changed=a[r['id']]!=r['sha256']
   d.text((x+3,y+85),f'{j+1:02} '+r['role'][:14],font=font,fill='#fabb54' if changed else '#edf4ee')
   w.writerow([offset//100+1,j+1,r['id'],r['name'],r['kind'],r['role'],changed])
  im.save(out/f'{offset//100+1:02}.png')
print(collections.Counter(i['kind'] for i in data if i['sha256']!=a[i['id']]))
