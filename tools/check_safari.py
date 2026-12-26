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
        assets = "assets/bigminecraftaddons/"
        balls = assets + "bedrock/poke_balls/"
        assert assets + "models/item/safari/sphere.json" not in pack.namelist()
        assert balls + "models/safari_regional.geo.json" not in pack.namelist()
        variants = json.loads(pack.read(balls + "variations/1_safari_regional.json"))
        assert variants["pokeball"] == "cobblemon:safari_ball"
        assert len(variants["variations"]) == 6
        if archive.suffix == ".jar":
            assert "com/pedrodalben/bigminecraftaddons/client/SafariBallModel.class" in pack.namelist()
        icons = set()
        seen = set()
        for number, name in enumerate(REGIONS, 731201):
            target = f"bigminecraftaddons:item/safari/{name}"
            variant = variants["variations"][number - 731201]
            assert variant["aspects"] == ["safari-" + name]
            assert variant["texture"] == f"bigminecraftaddons:textures/poke_balls/{name}.png"
            atlas = Image.open(BytesIO(pack.read(assets + f"textures/poke_balls/{name}.png")))
            assert variant["model"] == "cobblemon:poke_ball.geo"
            assert variant["poser"] == "cobblemon:poke_ball"
            assert atlas.mode == "RGBA" and atlas.size == (256, 128)
            # Lid, base, clasp, and transparent corners on the outer shell.
            assert atlas.getpixel((1, 3))[:3] == (255, 218, 88)
            assert atlas.getpixel((32, 112))[3] == 0
            assert atlas.getpixel((48, 114))[3] == 255
            assert atlas.getpixel((176, 126))[3] == 255
            active = [p["model"] for p in overrides if p["predicate"]["custom_model_data"] <= number]
            assert active[-1] == target
            info = json.loads(pack.read(f"assets/bigminecraftaddons/models/item/safari/{name}.json"))
            assert info["parent"] == "cobblemon:item/poke_ball_model"
            assert info["textures"] == {"layer0": target, "particle": target}
            assert set(info["display"]) == {"gui"}
            assert "elements" not in info
            assert pack.read(assets + f"textures/item/safari/{name}.png") == pack.read(
                assets + f"textures/poke_balls/{name}.png")
            gui = f"item/safari/icons/{name}"
            icon = json.loads(pack.read(assets + f"models/{gui}.json"))
            assert icon["textures"]["layer0"] == "bigminecraftaddons:" + gui
            sprite = Image.open(BytesIO(pack.read(assets + f"textures/{gui}.png")))
            assert sprite.size == (32, 32) and sprite.getbbox() == (4, 4, 28, 28)
            # Two texels per GUI pixel. Verify the native footprint and the B on the clasp.
            alpha = sprite.getchannel("A")
            for y, width in enumerate((4, 8, 10, 10, 12, 12, 12, 12, 10, 10, 8, 4)):
                for row in (4 + 2*y, 5 + 2*y):
                    assert alpha.crop((0, row, 32, row+1)).getbbox() == (16-width, 0, 16+width, 1)
            assert sprite.getpixel((9, 16)) == atlas.getpixel((1, 3))
            assert sprite.getpixel((11, 16))[:3] == (19, 29, 51)
            icons.add(sprite.tobytes())
            seen.add(atlas.tobytes())
        assert len(seen) == len(icons) == 6
        expected = [*range(731201, 731208), *range(731301, 731317)]
        assert [p["predicate"]["custom_model_data"] for p in overrides] == expected
        for reset in (6, -1):
            assert overrides[reset]["model"] == "bigminecraftaddons:item/safari/clay"
        # GUI textures outside textures/item need an explicit atlas source.
        sources = json.loads(pack.read("assets/minecraft/atlases/blocks.json"))["sources"]
        for index, entry in enumerate(overrides[7:-1], 1):
            wing = f"wing_{index:02}"
            assert entry["model"] == "bigminecraftaddons:item/shop/" + wing
            model_path = assets + f"models/item/shop/{wing}.json"
            sprite = json.loads(pack.read(model_path))["textures"]["layer0"]
            assert sprite == f"bigminecraftaddons:wings/{wing}_icon"
            assert {"type": "minecraft:single", "resource": sprite} in sources, sprite
            assert pack.read(assets + f"textures/wings/{wing}_icon.png").startswith(b"\x89PNG")
        fallback = json.loads(pack.read("assets/bigminecraftaddons/models/item/safari/clay.json"))
        assert fallback == {k: model[k] for k in ("parent", "textures")}
        print(archive.name, "OK")


if __name__ == "__main__":
    validate(PACK)
    for jar in sys.argv[1:]:
        validate(Path(jar))
