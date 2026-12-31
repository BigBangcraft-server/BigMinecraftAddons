#!/usr/bin/env python3
"""Merge the benefits UI into the tested NPC skin client without replacing its other classes."""
import argparse
from hashlib import sha256
from io import BytesIO
import json
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED, ZipInfo

BASE = "5a2447d2a3420bf190ff9b84655d6445709f69e088f2fee469e936ad8c5c102a"
VERSION = "0.8.23+porto.p4.g1.a1.gin1.luzes1.vitrine.6.trajes.9"
ROOT = "com/pedrodalben/bigminecraftaddons/"
SOURCES = {ROOT + path for path in (
    "client/screen/BenefitsScreen", "client/screen/BenefitFrame", "client/screen/PhoneScreen",
    "client/screen/GemGalleryScreen", "client/wardrobe/FittingClient", "menu/BenefitDisplay")}
META = "fabric.mod.json"


MANIFEST = "META-INF/MANIFEST.MF"
HEADER = b"Fabric-Loom-Client-Only-Entries: "
NEW_CLIENT = {ROOT + "client/screen/" + name + ".class" for name in (
    "BenefitFrame", "BenefitFrame$Boost", "BenefitsScreen", "BenefitsScreen$Card", "GemGalleryScreen$2")}


def client_entries(raw):
    main = raw.split(b"\r\n\r\n", 1)[0]
    lines = main.split(b"\r\n")
    starts = [i for i, line in enumerate(lines) if line.startswith(HEADER)]
    if len(starts) != 1:
        raise ValueError("Cabeçalho de cliente ausente ou duplicado")
    start, = starts
    end = start + 1
    while end < len(lines) and lines[end].startswith(b" "):
        end += 1
    value = lines[start][len(HEADER):] + b"".join(line[1:] for line in lines[start+1:end])
    return set(value.decode().split(";")), len(b"\r\n".join(lines[:end]))


def extend_manifest(base, donor, updates):
    original, offset = client_entries(base)
    source, _ = client_entries(donor)
    client = {name for name in updates if name.startswith(ROOT + "client/")}
    if client - original != NEW_CLIENT or not client <= source:
        raise ValueError("Lista de classes exclusivas do cliente divergente")
    # Keep all base bytes, including existing folds. CRLF + space continues the header.
    suffix = (";" + ";".join(sorted(NEW_CLIENT))).encode("ascii")
    folded = b"".join(b"\r\n " + suffix[i:i+69] for i in range(0, len(suffix), 69))
    return base[:offset] + folded + base[offset:]


def ui(name):
    return name.endswith(".class") and name[:-6].split("$")[0] in SOURCES


def entries(data):
    with ZipFile(BytesIO(data)) as archive:
        files = archive.namelist()
        if len(files) != len(set(files)) or archive.testzip() is not None:
            raise ValueError("ZIP inválido ou com duplicatas")
        return {k: archive.read(k) for k in files}


def compose(skins, donor, expected):
    if sha256(skins).hexdigest() != BASE or sha256(donor).hexdigest() != expected:
        raise ValueError("Base de skins ou compilação divergente")
    before, compiled = entries(skins), entries(donor)
    meta = json.loads(before[META])
    if meta["id"] != "bigminecraftaddons" or meta["version"] != VERSION:
        raise ValueError("Cliente de skins incorreto")
    if json.loads(compiled[META])["id"] != meta["id"]:
        raise ValueError("Compilação incorreta")
    updates = {k: v for k, v in compiled.items() if ui(k)}
    if not all(name+".class" in updates for name in SOURCES):
        raise ValueError("Classes de benefícios incompletas")
    if any(ui(k) and k not in updates for k in before):
        raise ValueError("Classe interna removida, revisar composição")
    updates[MANIFEST] = extend_manifest(before[MANIFEST], compiled[MANIFEST], updates)
    meta["version"] += ".hud.1"
    if len(meta["version"]) > 64:
        raise ValueError("Versão incompatível com o limite do cliente")
    output = BytesIO()
    with ZipFile(output, "w") as out:
        for k, v in (before | updates).items():
            if k == META:
                v = json.dumps(meta, ensure_ascii=False, indent=2).encode()
            out.writestr(ZipInfo(k), v, compress_type=ZIP_DEFLATED)
    final = output.getvalue()
    after = entries(final)
    if any(after.get(k) != v for k, v in before.items() if k not in (META, MANIFEST) and not ui(k)):
        raise ValueError("Alteração fora do escopo de benefícios")
    return final


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("skins", type=Path)
    parser.add_argument("donor", type=Path)
    parser.add_argument("donor_sha256")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    jar = compose(args.skins.read_bytes(), args.donor.read_bytes(), args.donor_sha256)
    with args.output.open("xb") as target:
        target.write(jar)
    print(sha256(jar).hexdigest(), args.output.name)
