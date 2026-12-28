"""Compose only the Skills renderer on the reviewed Porto ranking client."""
from pathlib import Path
import hashlib
import json
import sys
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

def read(path):
    with ZipFile(path) as archive:
        if len(set(archive.namelist())) != len(archive.namelist()) or archive.testzip():
            raise ValueError(path)
        return {key: archive.read(key) for key in archive.namelist() if not key.endswith("/")}

def compose(base, build, target):
    if hashlib.sha256(base.read_bytes()).hexdigest() != "017c84a4155d655e4ca7bab92f1d146ba79e60d6eab5107d128f32041d462d4b":
        raise ValueError("Expected Porto ranking.2 client")
    original, candidate = read(base), read(build)
    root = "com/pedrodalben/bigminecraftaddons/"
    screen = root + "client/screen/"
    for key in (screen + "PodiumScreen.class", screen + "GemGalleryScreen.class"):
        if original[key] != candidate[key]:
            raise ValueError("Concurrent change in " + key)
    entries = {key: candidate[key] for key in (root + "menu/SkillProgress.class",
               root + "menu/ServiceMenu.class", root + "client/BigMinecraftAddonsClient.class", root + "client/mixin/TrainerToastMixin.class", screen + "SkillsScreen.class",
               screen + "SkillsScreen$RunnableCard.class", screen + "ServiceScreen.class")}
    for key in original:
        if key.startswith(screen + "ServiceScreen$"):
            entries[key] = candidate[key]
    meta = json.loads(original["fabric.mod.json"])
    meta["version"] = "0.8.23+porto.ranking.2.skills.3"
    entries["fabric.mod.json"] = (json.dumps(meta, indent=2) + "\n").encode()
    output = {**original, **entries}
    with ZipFile(target, "x") as archive:
        for key, value in sorted(output.items()):
            archive.writestr(ZipInfo(key), value, ZIP_DEFLATED, 6)
    if read(target) != output:
        raise ValueError("Client verification failed")
    print(hashlib.sha256(target.read_bytes()).hexdigest(), target)

if __name__ == "__main__":
    compose(*map(Path, sys.argv[1:]))
