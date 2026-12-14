"""Original Farol pixel art. No input images. Run with Python 3 from any folder."""
from pathlib import Path
from random import Random
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1] / "src/client/resources/assets/bigminecraftaddons/textures"


def png(path, pixels):
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    path.parent.mkdir(parents=True, exist_ok=True)
    header = struct.pack(">IIBBBBB", len(pixels[0]), len(pixels), 8, 6, 0, 0, 0)
    image = b"".join(b"\0" + bytes(c for pixel in row for c in pixel) for row in pixels)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
                     + chunk(b"IDAT", zlib.compress(image, 9)) + chunk(b"IEND", b""))


CLEAR = (0, 0, 0, 0)


def rgb(value):
    return (*bytes.fromhex(value), 255)


def shade(color, amount):
    return tuple(max(0, min(255, c + amount)) for c in color[:3]) + (255,)


def stamp(canvas, x, y, rows, palette):
    for j, row in enumerate(rows):
        for i, pixel in enumerate(row):
            if pixel != ".":
                canvas[y + j][x + i] = palette[pixel]


def icons():
    canvas = [[CLEAR] * 64 for _ in range(32)]
    colors = dict(zip("Xwmagbr", map(rgb, ["112336", "fff1c9", "8cf5df", "df9955", "ffc85f", "269caa", "b04f45"])))
    stamp(canvas, 0, 0, [
        "..........g...........", ".........XwX..........", "........XrrrX.........",
        ".......XraaarX........", "......XgggggggX.......", "..g....XgwwwgX....g...",
        "....g..XgwwwgX..g.....", ".wwgg..XgwwwgX..ggww..", "......XaaaaaaaX.......",
        ".......XwwwwaX........", ".......XwwwraX........", ".......XwrrraX........",
        "......XrrrraaX........", "......XrrrawwaX.......", "......XrawwwwaX.......",
        "......XwwwXXwaX.......", ".....XwwwXbbXwaX......", "....XaaaaarraaaaX.....",
        "..mmmbbbbbbbbbbbmmm...", ".bbbbbmmmmbbbmmmbbbbm.", ".....bbbbmmmmmbbbb....",
        ".........bbbb........."], colors)
    stamp(canvas, 24, 0, [
        "..m....m..", ".mwm..mwm.", "mmwmmmmwmm", ".mmwwwwmm.", "..mbwwbm..",
        "...mbbm...", "..g.mm.g..", ".gag..gag.", "..agggaa..", "....aa...."], colors)
    stamp(canvas, 36, 0, [
        "...gggg...", "..gwwwwg..", ".gwwwwwwg.", ".gwXXwXXg.", ".gaXXwXXa.",
        "..aaaga...", "..agXgXa..", "...gggg...", "...a.aa..."], colors)
    stamp(canvas, 48, 0, [
        "....gg....", "..ggwwgg..", ".gaamwaag.", ".gabbwbag.", ".gabbwbag.",
        ".gabbwbag.", "..gabbag..", "...gaag...", "....gg...."], colors)
    png(ROOT / "gui/expedition.png", canvas)


def lighthouse_key():
    # Enamel lighthouse set into a brass key. The two notches face the lower right.
    p = [[CLEAR] * 32 for _ in range(32)]
    colors = dict(zip("XbagywntTmcrR", map(rgb, (
        "221b31", "77392b", "c56d2e", "f6ae43", "ffdc79", "fff9cd", "10203b",
        "135073", "1b99a4", "55e3d1", "daffff", "d73933", "ff7351"))))
    stamp(p, 0, 16, [
        "...........XwygabX",
        "..........XwygabX.",
        ".........XwygabX..",
        "........XwygabX...",
        ".......XwygabX....",
        "......XwygabX.....",
        ".....XwyyggaX.....",
        "....XwygagyygX....",
        "...XwygabaagyX....",
        "..XwygabXXabX.....",
        ".XwyygbX..XX......",
        "XwygagygX.........",
        "XygbaagygX........",
        ".XbXXaagbX........",
        "..X..XbbX.........",
        "......XX.........."], colors)
    stamp(p, 10, 12, [
        "....XXX....",
        "...XwygXX..",
        "..XgXmmggX.",
        ".XwXmcmXagX",
        "XyXcmTTtXbX",
        "XggXmTtXgX.",
        ".XagXtXybX.",
        "..XbgygbX..",
        "...XXbbX...",
        ".....XX...."], colors)
    stamp(p, 13, 0, [
        "......XXXXXX.......",
        "....XXwwyyggXX.....",
        "...XwwygggggggX....",
        "..XwygaabXXbaagX...",
        ".XwyabnttnttnbagX..",
        ".XygbntttrtttnbgX..",
        "XwyantttRrRtttnagX.",
        "XygbnttRrrrRttnbgX.",
        "XygbnttnywynntnbgX.",
        "XyabncyywwyyycnbaX.",
        "XyabnttnnnnnttnbaX.",
        "XgabntttccwtttnbaX.",
        ".XganntcRrrttnabX..",
        ".XgaantRrrwnnagX...",
        "..XggbmTmmTmabX....",
        "...XggyaaaagbX.....",
        "....XbagyyabX......",
        ".....XXbbbXX.......",
        ".......XXX........."], colors)
    png(ROOT / "item/chave_do_farol.png", p)


# Uniform, lit inlay, chest emblem. The emblems also identify roles without color.
ROLES = {
    "normal": ("1b7475", "76f9df", ("..XX..", ".X..X.", "X.XX.X", ".X..X.", "..XX..")),
    "sentinel": ("ad5c35", "ffb84d", ("..XX..", ".XXXX.", "X.XX.X", "..XX..", ".X..X.")),
    "healer": ("328b6b", "bcffb4", ("..XX..", "..XX..", "XXXXXX", "..XX..", "..XX..")),
    "guard": ("345495", "90caff", ("XXXXXX", "X.XX.X", "X.XX.X", ".XXXX.", "..XX..")),
    "summoner": ("764992", "ed9cff", (".X..X.", "X....X", "X.XX.X", ".X..X.", "..XX..")),
    "elite": ("ac383a", "ffe777", ("X....X", "X.XX.X", "XXXXXX", ".XXXX.", ".X..X.")),
    "cursed": ("683e66", "ff568e", ("XX..XX", ".XXXX.", "..XX..", ".XXXX.", "XX..XX")),
    "vigia": ("274263", "fff6af", ("..XX..", "X.XX.X", ".XXXX.", "..XX..", "XXXXXX")),
}

# Salt-encrusted diver, torn sailor hood and gilded tide mask.
MASKS = [
    ("..gggg..", ".gcccca.", "gcXXXXcg", "cXllXllc", "cXllXllc", "agXXXXga", ".agggaa.", "..XggX.."),
    ("rrrrrrra", "aaraarrg", "XrrrrrrX", ".XXXXXX.", ".llXXll.", "....X...", ".X.....X", ".XX...X."),
    (".g.aa.g.", ".agllga.", "gaXaagag", "aXXggXXa", "XllXXllX", "gXXggXXg", "agXggXga", ".agXXga."),
]
SKULLS = [
    (".aaaaaa.", "agggggga", "gwwwwwsg", "wXXwwXXs", "wllwwlls", "swwXXwws", ".sXwwXs.", ".wXwwXw."),
    ("rrraaarr", "arrrrrra", "XXggggXX", "sXXXXXXs", "wllwwllw", "swXwwXws", ".wwXXww.", ".sXssXs."),
    ("a.gggg.a", "agXllXga", "wgwggwgs", "sXXwwXXs", "XllXXllX", "gXwXXwXg", ".agssga.", "..XwwX.."),
]


def uniform(species, role, variant):
    skeleton = species == "skeleton"
    cloth, light, emblem = ROLES[role]
    base = rgb(cloth)
    main = shade(base, [0, 14, -17][variant])
    bone = rgb(["cfc3a5", "d3dfc9", "a9c7cb"][variant])
    flesh = bone if skeleton else rgb(["45777d", "3b8581", "636f86"][variant])
    gold = rgb(["f2af5e", "deb374", "f9d375"][variant])
    bronze = rgb(["945231", "85653d", "b27538"][variant])
    ink, deep = rgb("101524"), rgb(["1d303d","242b39","262541"][variant])
    glow = rgb(light)
    palette = dict(zip("Xlcgawrs", [ink, glow, main, gold, bronze, bone, shade(base, -12), shade(bone, -53)]))
    p = [[CLEAR] * 64 for _ in range(32 if skeleton else 64)]
    rand = Random(species + role + str(variant))

    # Mojang's box unwrap, including the underside and mirrored left limbs.
    def box(u, v, w, h, depth, pixel):
        for start, top, width, height, normal in (
                (depth, 0, w, depth, 13), (depth + w, 0, w, depth, -20),
                (0, depth, depth, h, -11), (depth, depth, w, h, 0),
                (depth + w, depth, depth, h, -16), (depth * 2 + w, depth, w, h, -7)):
            for y in range(height):
                for x in range(width):
                    color = pixel(x, y, top == 0)
                    if color == CLEAR:
                        continue
                    edge = -7 if x in (0, width - 1) or y == height - 1 else 0
                    p[v + top + y][u + start + x] = shade(color, normal + edge + rand.choice([-8, -3, 1, 1, 6, 9]))

    def head(x, y, cap):
        if cap:
            return main if variant == 1 else bronze if variant == 0 else deep
        if y == 0 or variant == 1 and y < 3:
            return main
        if y == 1 or y == 6 and variant != 1:
            return gold if x in (1, 6) else bronze
        if variant == 0 and x in (3, 4) and y in (3, 4):
            return glow
        return flesh if variant == 1 or skeleton else deep

    def torso(x, y, cap):
        if cap:
            return deep
        if y == 0 or y == 9:
            return bronze
        if y in (1, 8):
            return main
        if y == 10:
            return ink if x not in (3, 4) else gold
        if y == 11:
            return shade(main, -21)
        if x in (0, 7):
            return main
        if skeleton:
            return bone if x in (3, 4) or y % 2 == 0 else deep
        if variant == 0:
            return shade(main, -29) if x in (1, 6) else deep
        if variant == 1:
            return bronze if x in (y - 1, y) else shade(main, -27)
        return bronze if x == 2 or x == 5 else deep

    def arm(x, y, cap):
        if cap:
            return main
        if y < 3:
            return gold if y == 2 else main
        if y == 8 or y == 10 and variant == 2:
            return bronze
        if y == 9:
            return glow if x == 1 else gold
        return flesh if skeleton or y > 9 or variant == 1 else shade(main, -26) if y != 6 else deep

    def leg(x, y, cap):
        if cap:
            return deep
        if y in (0, 1):
            return main if x != 0 else bronze
        if y == 7 or (y == 5 and variant == 2):
            return gold if x == 1 else bronze
        if y > 7:
            return ink if y == 11 else deep
        return bone if skeleton else shade(flesh, -20) if variant == 1 else deep

    box(0, 0, 8, 8, 8, head)
    box(16, 16, 8, 12, 4, torso)
    limb = 2 if skeleton else 4
    box(0, 16, limb, 12, limb, leg)
    box(40, 16, limb, 12, limb, arm)
    if not skeleton:
        box(16, 48, 4, 12, 4, leg)
        box(32, 48, 4, 12, 4, arm)
    stamp(p, 8, 8, (SKULLS if skeleton else MASKS)[variant], palette)
    stamp(p, 21, 23, emblem, {"X": glow})
    stamp(p, 33, 23, emblem, {"X": gold})
    stamp(p, 22, 29, ["aggg", "gllg"], palette)
    # Raised brow, side bolts and insignia on the outer head cuboid.
    stamp(p, 40, 8, ("..agga..", "...ll...", "........", "........",
                     "........", "........", "........", "........") if role != "vigia" else
          ("g..gg..g", "gggggggg", "..gllg.."), palette)
    for x in (35, 51):
        stamp(p, x, 11, ("ga", "al", "aa"), palette)
    png(ROOT / f"entity/expedition/{species}/{role}_{variant+1}.png", p)


if __name__ == "__main__":
    icons()
    lighthouse_key()
    for kind in ("drowned", "skeleton"):
        for job in ROLES:
            for i in range(3):
                uniform(kind, job, i)
