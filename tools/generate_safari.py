"""Build the six regional BigBangCraft balls and package their 1.21.1 item models."""
from io import BytesIO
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


def inventory_sprite(base, light, jewel, glyph):
    """Draw a 12-unit shell in a 16-unit slot. Reserve half pixels for the insignia."""
    rows = [
        "    dddd    ",
        "  dsmmmmmd  ",
        " dhwmmmmmms ",
        " swmmmmmmbd ",
        "dmmmmmmmbbbd",
        "kmmmmmmbbbbd",
        "gkmmmbbbbssk",
        "gakkkbbsskkg",
        " gaapkkkkag ",
        " gaaappppag ",
        "  ggaaaagg  ",
        "    gggg    ",
    ]
    palette = {
        "d": tint(base, .53), "s": tint(base, .71), "b": tint(base, .87),
        "m": tint(base, 1.16), "h": tint(light), "w": tint("#f8faff"),
        "k": tint("#212334"), "g": tint("#575560"), "a": tint("#a09fa9"),
        "p": tint("#c5c4cc"),
    }
    shell = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows, 2):
        for x, shade in enumerate(row, 2):
            if shade != " ":
                shell.putpixel((x, y), palette[shade])
    icon = shell.resize((32, 32), Image.Resampling.NEAREST)
    draw = ImageDraw.Draw(icon)
    for y, row in enumerate(glyph, 9):
        for x, mark in enumerate(row, 16):
            if mark == "#":
                draw.point((x, y), jewel)
    # Compact orbital clasp, offset toward the viewer like the angled shell.
    draw.ellipse((7, 14, 16, 23), "#131d33")
    draw.line([(8, 17), (6, 18), (6, 19), (8, 20)], "#58deff")
    draw.line([(15, 17), (17, 18), (17, 19), (15, 20)], "#ffb432")
    for y, row in enumerate(("#### ", "##  #", "##  #", "#### ", "##  #", "##  #", "#### "), 15):
        for x, mark in enumerate(row, 9):
            if mark == "#":
                draw.point((x, y), "#ffda58" if y < 19 else "#ffad21")
    draw.line((16, 14, 16, 16), "#fff7b3")
    draw.line((15, 15, 17, 15), "#fff7b3")
    return icon


def shell_detail(base, light, jewel, glyph):
    """Regional enamel, porcelain and the BigBangCraft orbital clasp."""
    icon = Image.new("RGBA", (32, 32))
    ink = "#101526"
    for y in range(32):
        for x in range(32):
            u, v = x - 15.5, y - 15.5
            radius = math.hypot(u, v)
            if radius > 15.95:
                continue
            seam = 17 - int((u/8)**2)
            lit = (u + v) / 20
            if radius > 14.8:
                color = ink
            elif seam-1 <= y <= seam+1:
                color = "#29324b" if y == seam-1 else ink
            elif y > seam:
                color = ("#667394" if radius > 14 else "#97a6c1" if radius > 13 or lit > .91
                         else "#c3d0e1" if lit > .57 else "#edf5fa" if lit > .16 else "#ffffff")
            elif radius > 13.8:
                color = light if lit < -.35 else tint(base, .52)
            elif lit > .42 or y == seam-2:
                color = tint(base, .72)
            else:
                color = light if lit < -.65 and x < 11 else base
            icon.putpixel((x, y), tint(color) if isinstance(color, str) else color)

    draw = ImageDraw.Draw(icon)
    for offset, color in [(1, tint(base, .55)), (0, jewel)]:
        for dy, row in enumerate(glyph):
            for dx, pixel in enumerate(row):
                if pixel == '#':
                    draw.point((11+dx, 4+dy+offset), color)
    draw.rectangle((6, 8, 8, 9), "#ffffff")
    draw.point((9, 7), "#ffffff")
    draw.ellipse((9, 10, 22, 23), ink)
    draw.ellipse((10, 11, 21, 22), "#53627c")
    draw.ellipse((11, 12, 20, 21), "#152138")
    # Twin orbits cross behind the letter. Keep the gold B bold at hotbar size.
    for color, points in [("#58deff", [(11, 14), (9, 14), (7, 15), (7, 16), (9, 18), (12, 19)]),
                          ("#ffb432", [(19, 19), (22, 18), (24, 16), (24, 15), (22, 14), (20, 14)])]:
        draw.line(points, fill=ink, width=3)
        draw.line(points, fill=color, width=1)
    for dy, row in enumerate(("##### ", "##  ##", "##  ##", "##### ", "##  ##", "##  ##", "##### ")):
        for dx, pixel in enumerate(row):
            if pixel == '#':
                draw.point((13+dx, 13+dy), ("#fff6bd", "#ffda58", "#ffad21")[min(2, dy//2)])
    draw.line((21, 10, 21, 14), "#fff7b3")
    draw.line((19, 12, 23, 12), "#fff7b3")
    draw.point((21, 12), "white")
    return icon


def atlas(icon, base, light):
    """Paint our emblem on the box UV layout shared by the Cobblemon item and entity."""
    result = Image.new("RGBA", (256, 128))
    draw = ImageDraw.Draw(result)
    for bottom, offset in enumerate((0, 128)):
        color = "#eef4fc" if bottom else base
        # Inside the open lid and base.
        draw.rectangle((offset+32, 0, offset+95, 31), "#262939")
        draw.rectangle((offset+32+32*bottom, 0, offset+63+32*bottom, 31), tint(color, .82))
        for outer, row in enumerate((32, 112)):
            for face in range(4):
                left = offset + 32*face
                for y in range(16):
                    for x in range(32):
                        edge = min(x, 31-x)
                        height = 15-y if bottom else y
                        if outer and ((height < 4 and edge < 4) or
                                      (height >= 12 and face == 1 and 8 <= x < 24)):
                            continue
                        tone = (.78 if not outer else .89 if height < 4 or edge < 4 else 1)
                        pixel = tint(color, tone)
                        if height >= 12:
                            pixel = tint("#121624")
                        elif not bottom and face == 1 and 4 <= x < 12 and 4 <= y < 8:
                            pixel = tint(light)
                        if face == 1:
                            sy = y + bottom*16 + 1
                            if (7 <= x <= 24 and 11 <= sy <= 23) or (10 <= x <= 23 and 4 <= sy <= 10):
                                pixel = icon.getpixel((x, sy))
                        result.putpixel((left+x, row+y), pixel)
        for y in range(32):
            for x in range(32):
                edge = min(x, y, 31-x, 31-y)
                if min(x, 31-x) < 4 and min(y, 31-y) < 4:
                    continue
                # Top of lid, underside of base.
                result.putpixel((offset+32+32*bottom+x, 80+y), tint(color, .89 if edge < 4 else 1))
    # The native clasp is a separate, double-sided plane.
    for x in (0, 8):
        result.paste(icon.crop((12, 13, 20, 21)), (x, 0))
    return result


def generate():
    OUT.mkdir(parents=True, exist_ok=True)
    files = {}
    preview = Image.new("RGBA", (6 * 36, 36), "#253446")
    vanilla = {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/clay_ball"}}
    overrides = []

    def resource(name, data):
        files[name] = (json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode()

    def png(image):
        stream = BytesIO()
        image.save(stream, format="PNG")
        return stream.getvalue()

    variants = []
    for index, (region, (model_id, *style)) in enumerate(REGIONS.items()):
        item = "item/safari/" + region
        texture = "bigminecraftaddons:" + item
        overrides.append({"predicate": {"custom_model_data": model_id}, "model": texture})
        resource(f"{NS}/models/{item}.json", {
            "parent": "cobblemon:item/poke_ball_model",
            "textures": {"layer0": texture, "particle": texture},
            "display": {"gui": {"rotation": [0, 180, 0], "translation": [-13.6, 6.8, -13.6],
                                "scale": [1.7, 1.7, 1.7]}}})
        variants.append(dict(aspects=['safari-' + region], model='cobblemon:poke_ball.geo',
                             poser='cobblemon:poke_ball', texture='bigminecraftaddons:textures/poke_balls/' + region + '.png',
                             layers=[]))
        icon = inventory_sprite(*style)
        flight = f"{NS}/textures/poke_balls/{region}.png"
        gui = "item/safari/icons/" + region
        resource(f"{NS}/models/{gui}.json", {"parent": "minecraft:item/generated",
                                           "textures": {"layer0": "bigminecraftaddons:" + gui}})
        files[f"{NS}/textures/{gui}.png"] = png(icon)
        files[flight] = png(atlas(shell_detail(*style), style[0], style[1]))
        preview.alpha_composite(icon, (index * 36 + 2, 2))
        files[f"{NS}/textures/{item}.png"] = files[flight]

    resource(f"{NS}/bedrock/poke_balls/variations/1_safari_regional.json",
             dict(order=1, pokeball='cobblemon:safari_ball', variations=variants))
    # 1.21.1 uses >= for its model predicate. Reset at the first unused value.
    resource(f"{NS}/models/item/safari/clay.json", vanilla)
    overrides.append({"predicate": {"custom_model_data": max(v[0] for v in REGIONS.values()) + 1},
                      "model": "bigminecraftaddons:item/safari/clay"})
    # The shop and regional balls share clay_ball. Keep both ranges in the
    # generated model so an external Safari pack cannot hide the wing icons.
    for index in range(1, 16):
        overrides.append({"predicate": {"custom_model_data": 731300 + index},
                          "model": f"bigminecraftaddons:item/shop/wing_{index:02}"})
    overrides.append({"predicate": {"custom_model_data": 731316},
                      "model": "bigminecraftaddons:item/safari/clay"})
    resource(BASE, {**vanilla, "overrides": overrides})
    for name, data in files.items():
        path = CLIENT / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)

    preview.resize((1296, 216), Image.Resampling.NEAREST).save(OUT / "safari.png")
    resource("pack.mcmeta", {"pack": {"pack_format": 34, "description": "BigMonCraft • Bolas do Safári"}})
    atlas_path = "assets/minecraft/atlases/blocks.json"
    files[atlas_path] = (CLIENT / atlas_path).read_bytes()
    for index in range(1, 16):
        for resource_path in (f"{NS}/models/item/shop/wing_{index:02}.json",
                              f"{NS}/textures/wings/wing_{index:02}_icon.png"):
            files[resource_path] = (CLIENT / resource_path).read_bytes()
    with ZipFile(OUT / "BigMonCraft-Safari-1.21.1.zip", "w") as pack:
        for path, data in sorted(files.items()):
            pack.writestr(ZipInfo(path), data, compress_type=ZIP_DEFLATED)


if __name__ == "__main__":
    generate()
