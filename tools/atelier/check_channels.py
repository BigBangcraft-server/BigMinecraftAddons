"""Check only the wardrobe portion of a release. No downloads, credentials or uploads."""
from pathlib import Path
from argparse import ArgumentParser
from zipfile import ZipFile
import hashlib,json
import sys

def main():
    p=ArgumentParser()
    p.add_argument("release",type=Path)
    p.add_argument("client",type=Path)
    p.add_argument("--cf-file",type=int,help="ID aprovado para o JAR novo, confirmado pela sessão de distribuição")
    args=p.parse_args()
    root=args.release
    data=args.client.read_bytes()
    expected=hashlib.sha256(data).hexdigest()
    if expected!="5a2447d2a3420bf190ff9b84655d6445709f69e088f2fee469e936ad8c5c102a":
        sys.exit("JAR de referência divergente")
    with ZipFile(args.client)as jar:version=json.loads(jar.read("fabric.mod.json"))["version"]
    problems=[]
    def check(label,ok,detail):
        print(label,"OK" if ok else "PENDENTE",detail)
        if not ok:problems.append(label)
    def addon(path):
        f=Path(path)
        return f.parent.name=="mods" and f.name.lower().startswith(("bigminecraftaddons-","big-minecraft-addons-")) and f.suffix==".jar"
    def load(path):return json.loads(path.read_text()) if path.is_file() else {}
    rules=load(root/"modpack-servidor.json")
    required=rules.get("required_mods",{}).get("bigminecraftaddons")
    check("Regra de conexão",required==version and len(version)<=64,required)
    hel=load(root/"launcher/distribution.json")
    hits=[m["artifact"]for s in hel.get("servers",[])for m in s.get("modules",[])if addon(m.get("artifact",{}).get("path",""))]
    check("Launcher",len(hits)==1 and hits[0].get("sha256")==expected and hits[0].get("size")==len(data) and hits[0].get("MD5","").lower()==hashlib.md5(data).hexdigest(),[h.get("path")for h in hits])
    for key in ("Technic.zip","Modrinth.mrpack","CurseForge.zip"):
        files=list(root.glob("*-"+key))
        if len(files)!=1:
            check(key,False,"arquivo ausente ou ambíguo")
            continue
        with ZipFile(files[0])as archive:
            names=[n for n in archive.namelist()if addon(n)]
            if key=="CurseForge.zip":
                manifest=json.loads(archive.read("manifest.json"))
                refs=[i.get("fileID")for i in manifest.get("files",[])if i.get("projectID")==1910658 and i.get("required",True)]
                check(key,not names and args.cf_file is not None and args.cf_file>0 and args.cf_file not in (10758661,10773754,10776396) and refs==[args.cf_file],refs)
            else:
                check(key,len(names)==1 and archive.read(names[0])==data,names)
    if problems:sys.exit(1)
if __name__=="__main__":main()
