"""Validate the model dispatch against the packaged resources, including fallbacks."""
from io import BytesIO
import json
from pathlib import Path
import sys
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / "build/safari/BigMonCraft-Safari-1.21.1.zip"
REGIONS = ("floresta", "deserto", "oceano", "vale", "ruinas", "draconico")
BASE = "assets/minecraft/models/item/clay_ball.json"


def validate(archive):
    with ZipFile(archive) as pack:
        assert pack.testzip() is None
        if archive.suffix == ".zip":
            assert json.loads(pack.read("pack.mcmeta"))["pack"]["pack_format"] == 34
        model = json.loads(pack.read(BASE))
        assert model["textures"]["layer0"] == "minecraft:item/clay_ball"
        overrides = model["overrides"]
        seen = set()
        for number, name in enumerate(REGIONS, 731201):
            target = f"bigminecraftaddons:item/safari/{name}"
            active = [p["model"] for p in overrides if p["predicate"]["custom_model_data"] <= number]
            assert active[-1] == target
            info = json.loads(pack.read(f"assets/bigminecraftaddons/models/item/safari/{name}.json"))
            assert info == {"parent": "minecraft:item/generated", "textures": {"layer0": target}}
            img = Image.open(BytesIO(pack.read(f"assets/bigminecraftaddons/textures/item/safari/{name}.png")))
            assert img.mode == "RGBA" and img.size == (32, 32)
            assert img.getpixel((0, 0))[3] == 0 and img.getpixel((16, 16))[3] == 255
            seen.add(img.tobytes())
        assert len(seen) == 6
        assert [p["predicate"]["custom_model_data"] for p in overrides] == list(range(731201, 731208))
        assert overrides[-1]["model"] == "bigminecraftaddons:item/safari/clay"
        fallback = json.loads(pack.read("assets/bigminecraftaddons/models/item/safari/clay.json"))
        assert fallback == {k: model[k] for k in ("parent", "textures")}
        print(archive.name, "OK")


if __name__ == "__main__":
    validate(PACK)
    for jar in sys.argv[1:]:
        validate(Path(jar))
