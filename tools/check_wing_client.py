"""Read-only Fabric 1.21.1 preflight for the two independent wing UI paths."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import subprocess
import sys
from zipfile import BadZipFile, ZipFile

BASE = "assets/minecraft/models/item/clay_ball.json"
ROOT = "assets/bigminecraftaddons/"
ATLAS = "assets/minecraft/atlases/blocks.json"
CLASS = "com.pedrodalben.bigminecraftaddons."


def bytecode(jar, name):
    return subprocess.run(
        ["javap", "-classpath", str(jar.resolve()), "-c", "-p", CLASS + name],
        check=True, text=True, capture_output=True, timeout=20,
    ).stdout


def opens_empty(jar):
    # Structural markers for the current v1 implementation. Never execute the client.
    consumer = bytecode(jar, "client.wings.WingClient")
    frame = bytecode(jar, "wings.WingFrame")
    method = frame.partition("public boolean opensCollection();")[2].split("\n\n")[0]
    return ("WingFrame.opensCollection:()Z" in consumer and "WingScreen" in consumer
            and "bipush 64" in " ".join(method.split()) and "iand" in method)


def resolved(overrides, value):
    # This pack has exactly one numeric predicate per override. Last match wins.
    model = "minecraft:item/clay_ball"
    for entry in overrides:
        if set(entry["predicate"]) != {"custom_model_data"}:
            raise ValueError("predicado fora do contrato do catálogo")
        if value >= entry["predicate"]["custom_model_data"]:
            model = entry["model"]
    return model


def inspect(jar):
    with ZipFile(jar) as z:
        files = set(z.namelist())
        meta = json.loads(z.read("fabric.mod.json"))
        if meta["id"] != "bigminecraftaddons":
            raise ValueError("JAR de outro mod")
        overrides = json.loads(z.read(BASE))["overrides"] if BASE in files else []
        atlas = json.loads(z.read(ATLAS))["sources"] if ATLAS in files else []
        sprites = set()
        bad = []
        for n in range(1, 16):
            key = f"wing_{n:02d}"
            icon = ROOT + f"textures/wings/{key}_icon.png"
            model = ROOT + f"models/item/shop/{key}.json"
            texture = f"bigminecraftaddons:wings/{key}_icon"
            target = resolved(overrides, 731300 + n)
            if icon in files:
                data = z.read(icon)
                if data.startswith(b"\x89PNG\r\n\x1a\n"):
                    sprites.add(sha256(data).digest())
            if (target != f"bigminecraftaddons:item/shop/{key}" or model not in files
                    or json.loads(z.read(model))["textures"]["layer0"] != texture
                    or {"type": "minecraft:single", "resource": texture} not in atlas):
                bad.append(f"{key} → {target}")
        empty = opens_empty(jar)
        print(f"{jar.name} | {meta['version']} | SHA256 {sha256(jar.read_bytes()).hexdigest()}")
        print(f"PNG distintos {len(sprites)}/15 | modelo e atlas {15-len(bad)}/15"
              f" | sinal v1 da coleção vazia {'detectado' if empty else 'não confirmado'}")
        if bad:
            print(", ".join(bad))
        return len(sprites) == 15 and not bad and empty


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jars", type=Path, nargs="+")
    ok = True
    for jar in parser.parse_args().jars:
        try:
            if not inspect(jar):
                ok = False
        except (BadZipFile, KeyError, ValueError, TypeError, OSError, subprocess.SubprocessError) as error:
            print(f"{jar.name} | verificação incompleta | {error}", file=sys.stderr)
            ok = False
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
