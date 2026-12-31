"""Check for overlap only. Never combine or publish concurrent releases."""
from pathlib import Path
from hashlib import sha256
from zipfile import ZipFile
import argparse,json
args=argparse.ArgumentParser()
for k in ('old','new','wardrobe'):args.add_argument(k,type=Path)
ns=args.parse_args()
def diff(a,b):
    names=set(a.namelist()) | set(b.namelist())
    return {i for i in names if i not in a.namelist() or i not in b.namelist() or a.read(i)!=b.read(i)}
sha={p.name:sha256(p.read_bytes()).hexdigest()for p in vars(ns).values()}
with ZipFile(ns.old)as old,ZipFile(ns.new)as new,ZipFile(ns.wardrobe)as wardrobe:
    changed=diff(old,new)
    overlap=changed & diff(old,wardrobe)
    a,b=[json.loads(z.read('fabric.mod.json'))for z in (old,new)]
    fields=sorted(k for k in a.keys()|b.keys()if a.get(k)!=b.get(k))
assert all(sha[p.name]==sha256(p.read_bytes()).hexdigest()for p in vars(ns).values())
print(json.dumps(dict(sha256=sha,changes=sorted(changed),common=sorted(overlap),changed_manifest_keys=fields,integrated_on_new_base=False),indent=2))
