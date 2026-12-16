"""Draw six original 32px Safari tokens and package their 1.21.1 item models."""
import json
import math
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
CLIENT = ROOT / "src/client/resources"
OUT = ROOT / "build/safari"
BASE = "assets/minecraft/models/item/clay_ball.json"
NS = "assets/bigminecraftaddons"
REGIONS = {
    # Model number, shell, reflections, seal, silhouette above the clasp
    "floresta": (731201, "#12945d", "#8bec6e", "#e5ff9c",
                 ["    #    ", " #  #  # ", " ## # ## ", "  #####  ", "   ###   ", "    #    "]),
    "deserto": (731202, "#df6422", "#ffc353", "#ffed91",
                ["    #    ", "   ###   ", "  ## ##  ", " ##   ## ", "##  #  ##", "   ###   "]),
    "oceano": (731203, "#2065cc", "#12d9da", "#9cfaff",
               ["    #### ", "  ###  ##", " ### #   ", " ###  ## ", "  ###### ", "##  ##  #"]),
    "vale": (731204, "#7299cb", "#b2f2ff", "#faffff",
             ["    #    ", " #  #  # ", "  #####  ", "#########", "  #####  ", " #  #  # "]),
    "ruinas": (731205, "#147b84", "#62d3b7", "#ffb368",
               [" ####### ", " #     # ", " # ### # ", " # # # # ", " # ### # ", " #     # "]),
    "draconico": (731206, "#741daa", "#df58c5", "#ffd66b",
                  ["#       #", "##     ##", "### # ###", " ####### ", " ## # ## ", "  #####  "]),
}


def tint(hex_color, factor=1):
    return tuple(min(255, round(value * factor)) for value in bytes.fromhex(hex_color[1:]))


def sprite(base, light, jewel, glyph):
    image = Image.new("RGBA", (32, 32))
    edge = "#14182b"
    for y in range(32):
        for x in range(32):
            u, v = x - 15.5, y - 15.5
            radius = math.hypot(u, v)
            if radius > 15.4:
                continue
            seam = 18 - int((u / 7) ** 2)
            if radius > 14:
                color = edge
            elif seam - 1 <= y <= seam + 1:
                color = "#34314c" if y == seam and x < 16 else edge
            else:
                lower = y > seam
                if radius > 13.3 and u + v < 0:
                    color = "#ffffff" if lower else light
                elif radius > 12.8 or u + v > 13:
                    color = "#68718f" if lower else tint(base, .54)
                elif u + v > 7:
                    color = "#b0bed2" if lower else tint(base, .76)
                elif lower:
                    color = "#fff6de" if x < 11 else "#e1edf2"
                elif u + v < -10:
                    color = light
                else:
                    color = base
                if y == seam - 2 and 5 <= abs(u) <= 11:
                    color = jewel
            image.putpixel((x, y), tint(color) if isinstance(color, str) else color)
    draw = ImageDraw.Draw(image)
    for dy, row in enumerate(glyph):
        for dx, mark in enumerate(row):
            if mark == "#":
                draw.point((12 + dx, 6 + dy), tint(base, .45))
    for dy, row in enumerate(glyph):
        for dx, mark in enumerate(row):
            if mark == "#":
                draw.point((12 + dx, 5 + dy), jewel)
    draw.rectangle((6, 8, 8, 9), "#ffffff")
    draw.point((9, 7), "#ffffff")
    draw.point((6, 10), light)
    draw.ellipse((10, 13, 21, 24), edge)
    draw.ellipse((12, 15, 19, 22), jewel)
    draw.ellipse((13, 16, 18, 21), tint(base, .64))
    draw.ellipse((14, 17, 17, 20), light)
    draw.rectangle((14, 17, 15, 18), "#ffffff")
    return image


def generate():
    OUT.mkdir(parents=True, exist_ok=True)
    files = {}
    preview = Image.new("RGBA", (6 * 36, 36), "#253446")
    vanilla = {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/clay_ball"}}
    overrides = []

    def resource(name, data):
        files[name] = (json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode()

    for index, (region, (model_id, *style)) in enumerate(REGIONS.items()):
        item = "item/safari/" + region
        texture = "bigminecraftaddons:" + item
        overrides.append({"predicate": {"custom_model_data": model_id}, "model": texture})
        resource(f"{NS}/models/{item}.json", {"parent": vanilla["parent"], "textures": {"layer0": texture}})
        icon = sprite(*style)
        preview.alpha_composite(icon, (index * 36 + 2, 2))
        path = f"{NS}/textures/{item}.png"
        target = CLIENT / path
        target.parent.mkdir(parents=True, exist_ok=True)
        icon.save(target)
        files[path] = target.read_bytes()

    # 1.21.1 uses >= for its model predicate. Reset at the first unused value.
    resource(f"{NS}/models/item/safari/clay.json", vanilla)
    overrides.append({"predicate": {"custom_model_data": max(v[0] for v in REGIONS.values()) + 1},
                      "model": "bigminecraftaddons:item/safari/clay"})
    resource(BASE, {**vanilla, "overrides": overrides})
    for name, data in files.items():
        path = CLIENT / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)

    preview.resize((1296, 216), Image.Resampling.NEAREST).save(OUT / "safari.png")
    resource("pack.mcmeta", {"pack": {"pack_format": 34, "description": "BigMonCraft • Bolas do Safári"}})
    with ZipFile(OUT / "BigMonCraft-Safari-1.21.1.zip", "w") as pack:
        for path, data in sorted(files.items()):
            pack.writestr(ZipInfo(path), data, compress_type=ZIP_DEFLATED)


if __name__ == "__main__":
    generate()
