"""Offline packaging against the two pinned, divergent Addons installations.
Usage: python3 package.py WINGS_JAR SERVER_BASE CLIENT_BASE ESSENTIALS_1613 NEW_DIR
"""
import hashlib
import json
import re
import shutil
import sys
import zipfile
from pathlib import Path

VERSION = "0.8.16+asas.1"
BASE = "com/pedrodalben/bigminecraftaddons/"
META = "fabric.mod.json"
MIXIN = "bigminecraftaddons.wings.mixins.json"
PINS = {
    "server": "5ef69b550b20dec568a3e57f4e939f63fad05666eb7acc419f4852b88096648a",
    "client": "742c8cff08a8965bb13aac21b9b7738ebb5e4a4b1a4eacab15565f58ce449435",
    "essentials": "b33c623fb832b0aa777c673480af6c08c9f162b06b04f4fb875130bc0e74a28f",
}

def sha(file):
    return hashlib.sha256(file.read_bytes()).hexdigest()

def overlay(name):
    return (name == MIXIN or
            re.fullmatch(BASE + r"(?:(?:client|mixin)/)?wings/[\w$]+\.class", name) or
            re.fullmatch(r"assets/bigminecraftaddons/textures/wings/[\w./-]+\.png", name))

def build(src, original, out):
    with zipfile.ZipFile(src) as source, zipfile.ZipFile(original) as base:
        entries = {n:source.read(n) for n in source.namelist() if overlay(n)}
        old = set(base.namelist())
        if (old.intersection(entries) or len(old) != len(base.namelist()) or
            any(re.match(r"META-INF/.*\.(SF|RSA|DSA|EC)$", n, re.I) for n in old) or
            sum(n.endswith(".png") for n in entries) != 32 or MIXIN not in entries):
            raise ValueError("Unexpected resources, duplicate classes or signed base")
        for name in ("wings/WingServer", "wings/ActivityGates", "client/wings/WingClient"):
            if BASE + name + ".class" not in entries:
                raise ValueError(name)
        meta = json.loads(base.read(META))
        meta["version"] = VERSION
        meta["mixins"].insert(0, MIXIN)
        for side, entry in (("main","wings.WingServer"),("client","client.wings.WingClient")):
            meta["entrypoints"][side].insert(0, BASE.replace("/", ".") + entry)
        entries[META] = (json.dumps(meta, ensure_ascii=False, indent=2) + "\n").encode()
        with zipfile.ZipFile(out, "x") as dest:
            for name in sorted(old.union(entries)):
                data = entries[name] if name in entries else base.read(name)
                dest.writestr(zipfile.ZipInfo(name), data, zipfile.ZIP_DEFLATED, 9)
        with zipfile.ZipFile(out) as verify:
            if verify.testzip() or set(verify.namelist()) != old.union(entries):
                raise ValueError("Invalid archive")
            for name in old - {META}:
                if base.read(name) != verify.read(name):
                    raise ValueError(name)
        return len(old) - 1, len(entries) - 1

def main(src, server, client, essentials, out):
    inputs = dict(server=server, client=client, essentials=essentials)
    if {k:sha(p) for k,p in inputs.items()} != PINS:
        raise ValueError("Wrong input")
    out.mkdir(parents=True, exist_ok=False)
    manifest = dict(version=VERSION, loader="Fabric 1.21.1", status="local", inputs=PINS,
                    source=src.name, source_sha256=sha(src), overlays={})
    for side in ("server", "client"):
        (out/side).mkdir()
        filename = out/side/f"big-minecraft-addons-{VERSION}-{side}.jar"
        preserved, added = build(src, inputs[side], filename)
        manifest["overlays"][side] = dict(unchanged=preserved, added=added, modified=[META])
    shutil.copyfile(essentials, out/"server"/essentials.name)
    (out/"manifest.json").write_text(json.dumps(manifest, indent=2) + "\n")
    (out/"SHA256SUMS").write_text("".join(f"{sha(f)}  {f.relative_to(out)}\n"
        for f in sorted(out.glob("*/*.jar")) + [out/"manifest.json"]))
    print(manifest["overlays"], (out/"SHA256SUMS").read_text())

if __name__ == "__main__":
    main(*map(Path, sys.argv[1:]))
