"""Bake the Farol garment UVs from parametric cloth, brass and leather panels.

Run python3 -B tools/generate_equipment.py. For the inventory atlas use java tools/FarolAtlas.java.
Coordinates in box() match CubeListBuilder.texOffs in ExpeditionOutfit and vanilla armor.
"""
from math import cos, hypot, sin
from generate_expedition import CLEAR, ROOT, png, rgb, shade

DEST = ROOT / 'models/armor'
SCALE = 4


def ramp(hexes):
    colors = [rgb(code) for code in hexes.split()]

    def sample(n):
        n = max(0, min(n, len(colors) - 1.001))
        i = int(n)
        return tuple(round(c + (b - c) * (n - i)) for c, b in zip(colors[i], colors[i+1]))

    return sample


sea = ramp("080e1b 0c1a25 0d2831 10353e 13454c 19565a 22686a 347f7c 539b91 81b9a8 b2dbbb")
hide = ramp("100d18 211621 311e22 472824 603429 80462d 9d5933 b67448 d9955b eab477 f8d29a")
gold = ramp("271319 4e261c 6e391f 915326 b16d30 d18e3f eca748 ffc65f ffd981 ffe9a3 fffbd7")
garnet = ramp("051622 062e3e 054254 046572 018491 13b8b4 2ae3cb 86f6db cdffed e2fffa ffffff")
wool = ramp("0b0b17 171420 211e28 2c2830 39323a 483f42 584a49 695650 876d5c a58973 cab090")


def box(image, u, v, w, h, d, material):
    for face, s, t, width, height, light in (
            ("top", d, 0, w, d, 4), ("bottom", d+w, 0, w, d, -10),
            ("right", 0, d, d, h, -2), ("front", d, d, w, h, 1),
            ("left", d+w, d, d, h, -3), ("back", d*2+w, d, w, h, 0)):
        for y in range(height * SCALE):
            for x in range(width * SCALE):
                color = material(face, x, y, width * SCALE, height * SCALE)
                if color is None:
                    continue
                row, col = (v+t)*SCALE+y, (u+s)*SCALE+x
                assert image[row][col] == CLEAR, (material.__name__, face, row, col)
                # Only a little weave. Broad highlights must survive the distant camera.
                grain = ((13*x + 31*y + x*y*7) % 7) - 3
                image[row][col] = shade(color, light + grain)


def fold(x, y, width):
    return (0.95 * sin(x*.46 + y*.09) + .45 * sin(x*.87 - y*.19)
            + sin(x*.25 - y*.14)*.57 + .75*cos((x-width*.36)*.15) + .32*sin(y*.4))


def edge(x, w):
    return min(x, w-1-x)


def glint(x, y):
    return (1.5*sin(x*.32+y*.12) + .8*cos(x*.7-y*.43) + .9*sin(x*.14))


def stud(x, y, radius):
    r = hypot(x, y)
    if r > radius + 1:
        return None
    if r > radius:
        return hide(.55)
    if r > radius - .9:
        return gold(6 - y * 1.8)
    return gold(7.5 - (x+y)*2)


def jewel(x, y, radius):
    dist = radius - abs(x) - abs(y)
    if dist < -1:
        return None
    if dist < 0:
        return hide(1)
    if dist < 2:
        return gold(6.4 - y*.6 + x*.45)
    if dist < 3:
        return sea(.4)
    return garnet(8 - (x+y)*.67 if x < -y else 3.5 + .9*y)


BEACON = (
    ".......++.......", "......++++......", ".....++++++.....", ".....+****+.....",
    ".+++.+****+.+++.", "....++++++++....", "......++++......", "......++++......",
    "......+..+......", ".....++..++.....", ".....++++++.....", ".....++++++.....",
    "....+++..+++....", "...++++..++++...", "................", ".+++..++++..+++.",
    "....++....++....",
)


# A sailor's coat. Only the narrow belt projects beyond the vanilla silhouette.
navy = ramp("0c1220 152031 1b2d43 243c54 30516a 43657d 597c90")
linen = ramp("847b6e b8ae94 ddd0ad f9edca")


def hood(face, x, y, w, h):
    d = abs(x - 15.5)
    if face == "bottom":
        return None
    if face == "front":
        brim = 5 + int(max(0, d - 8) * .76)
        if y > brim and d < 13:
            return None
        if y == brim or (d == 13.5 and y > brim):
            return sea(7)
    if face == "back" and 11 <= y < 28 and 8 <= x < 24:
        stitch = BEACON[y-11][x-8]
        if stitch != ".":
            return gold(6) if stitch == "*" else linen(2)
    return navy(3.4 + .36*fold(x, y, w) - .045*y)


def tunic(face, x, y, w, h):
    d = abs(x - 15.5)
    if face in ("top", "bottom"):
        return navy(2)
    if y >= 45:
        return sea(5)
    if face == "front":
        if y < 14 - d:
            return linen(2 - y*.09) if y < 11 - d else sea(6)
        if d < 1:
            return navy(1)
        if y == 15 or y == 16:
            if d < 2:
                return gold(7)
    return navy(3.6 + .43*fold(x, y, w) - .033*y - .14*max(0, 5-edge(x, w)))


def sleeve(face, x, y, w, h):
    if face == "bottom" or (face != "top" and y >= 39):
        return None
    if face != "top" and y >= 32:
        return linen(2) if y in (33, 34) else sea(4.8)
    return navy(3.3 + .42*fold(x, y, w) - .036*y)


def leg(face, x, y, w, h):
    return navy(1.7 + .34*fold(x, y, w) - .08*max(0, 4-edge(x, w)))


def boot(face, x, y, w, h):
    if face == "top" or (face != "bottom" and y < 29):
        return None
    if face == "bottom" or y >= 45:
        return hide(1)
    if y <= 32:
        return hide(4.4 if y == 30 else 2)
    return hide(2.8 + .34*fold(x, y, w) + .8*cos(y*.38))


def crown(face, x, y, w, h):
    if face in ("top", "bottom") or y > 12:
        return None
    dist = min(edge(x, w), abs(x-15.5))
    cut = min(7, int(dist*1.75))
    if y < cut:
        return None
    if y == cut or y == 12:
        return hide(1)
    if y in (10, 11):
        return gold(7.7 + glint(x, y))
    return jewel(x-15.5, y-6, 5.5) or stud(edge(x, w)-6, y-8, 1.3) or gold(
        4.8 + glint(x, y) + (2.4 if y == cut+1 else 0))


def belt(face, x, y, w, h):
    if face in ("top", "bottom"):
        return hide(2)
    if face == "front" and abs(x - 19.5) < 4:
        return gold(7 - y*.6) if y in (0, 3) or abs(x - 19.5) > 2 else hide(2)
    return hide(3.8 - y*.5 + .25*sin(x*.46))


def bake(name, panels):
    tex = [[CLEAR]*(64*SCALE) for _ in range(32*SCALE)]
    for panel in panels:
        box(tex, *panel)
    png(DEST / (name + ".png"), tex)


if __name__ == "__main__":
    bake("farol_1", [(0, 0, 8, 8, 8, hood), (16, 16, 8, 12, 4, tunic),
                     (40, 16, 4, 12, 4, sleeve), (0, 16, 4, 12, 4, boot)])
    bake("farol_2", [(0, 16, 4, 12, 4, leg),
                     (16, 16, 8, 12, 4, lambda _, x, y, w, h: wool(2) if y >= 35 else None)])
    bake("farol_3", [(0, 11, 10, 1, 6, belt)])
    bake("vigia", [(0, 0, 8, 8, 8, crown)])
