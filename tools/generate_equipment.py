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


def buckle(x, y, width, height, under):
    x, y = abs(x), abs(y)
    dist = min(width-x, height-y, width+height-x-y-1)
    if dist < -1:
        return under
    if dist < 0 or dist == 2:
        return hide(.8)
    if dist < 2:
        return gold(6.7 + 2.1*cos(.68*x+.45*y) - .28*y + dist)
    return gold(8-x) if y < 1 else hide(3.5 + .3*x - y*.4)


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


def hood(face, x, y, w, h):
    if face == "bottom":
        return None
    d = abs(x - 15.5)
    if face == "top":
        seam = min(d, abs(d - 11 + y*.10))
        return sea(5.6 + fold(x, y, w) - (1.8 if seam < 1 else 0) - y*.033)
    val = 5.7 + fold(x, y, w) - .107*y
    if face == "front":
        # Cut the opening around the eyes. Both skin layers show through.
        brim = int(8 + d*.26 + max(0, d-6)*.73 + max(0, d-10)*1.62)
        band = brim-y
        if y >= 26 - int(d*.32):
            return sea(4.7 + fold(x, y, w) + 1.6*cos(y*1.42+x*.34))
        if band < 0:
            return sea(2.7 + fold(x, y, w)) if edge(x, w) < 3 else None
        if band == 0 or band == 4:
            return hide(1.2)
        if band < 4:
            return gold(3.5 + band*1.35 + glint(x, y))
        return sea(val + (1.7 if band == 5 else 0) + 1.4*cos(.89*band))
    if face == "back":
        # A small embroidered lighthouse follows the seam on the rear hood.
        if 11 <= y < 28 and 8 <= x < 24:
            stitch = BEACON[y-11][x-8]
            if stitch == "+":
                return gold(6.6 + cos(x*.36) + sin(y*.34))
            if stitch == "*":
                return garnet(7.5)
        seam = abs(d - (y*.46-2))
        if seam < 1 and y > 5:
            return sea(1.5)
        return sea(val + 1.2*cos(y*.51 - d*.47) + (1 if seam < 2 else 0))
    u = x if face == "left" else w-1-x
    if u < 7 and y > 15:
        return sea(3.2 + cos(y*.77 + u*.61) + 1.6*sin(u))
    if y > 21 - u*.16:
        val += 1.3*cos(y*.74-u*.31)
    return sea(val + .87*cos(u*.62-y*.36))


def tunic(face, x, y, w, h):
    if face in ("top", "bottom"):
        return sea(2.5)
    shade_at = 4.8 + fold(x, y, w) - max(0, 11-y)*.28
    if face not in ("front", "back"):
        return sea(shade_at-1)
    front = face == "front"
    u = x if front else w-1-x
    dx = abs(x-15.5)
    # Piping on the double-breasted coat. Buttons and shadows are below the strap.
    seam = abs(dx - (6.5 + max(0, y-37)*.23))
    under = sea(shade_at + (1 if seam < 3 else 0))
    if front:
        if seam < 1:
            under = gold(4.6 + glint(x, y))
        if seam < 2 and seam >= 1:
            under = sea(1.2)
        if 11 <= y < 32:
            under = stud(dx-3.5, (y-11) % 8-3, 1.5) or under
    dist = u - .91*y + 2
    if y < 39:
        if abs(dist) < 6.5:
            under = sea(1.1)
        if abs(dist) < 5:
            under = hide(5.8 + .66*sin(y*.4) - abs(dist)*.65)
        if 3.1 < abs(dist) < 4.5:
            under = hide(7.2 if (x+y) % 7 < 3 else 4.6)
        if front:
            under = buckle(round(dist*.71), round((u-11+y-14)*.71), 4, 4, under)
    if y > 39 and not 5 < dx < 8:
        under = sea(shade_at + sin(1.3*x) - max(0, y-45))
    if y == 46:
        return gold(5 + glint(x, y))
    return under


def sleeve(face, x, y, w, h):
    if face == "top":
        return sea(4)
    if face == "bottom":
        return None
    if 42 <= y:
        return None
    if y < 25:
        return sea(4.9 + .71*fold(x, y, w) + sin(y*.69-x*.23) - max(0, 17-y)*.28)
    if y in (25, 27, 38, 41):
        return hide(2)
    if y in (26, 39, 40):
        return hide(6.7 + glint(x, y)*.62)
    if face in ("front", "back") and 3 <= x <= 12:
        return stud(x-7.5, y-33, 2.4) or hide(3.7 + sin(x*.51) + (1 if x in (3, 12) else 0))
    return hide(4.2 + cos(y*.65) - edge(x, w)*.17)


def leg(face, x, y, w, h):
    base = wool(3.8 + fold(x, y, w) + .6*cos(y*.8 - x*.34))
    if face in ("top", "bottom"):
        return wool(1)
    if 15 <= y <= 21:
        base = hide(3.7 + fold(x, y, w)*.55 - (1 if y in (15, 21) else 0))
    if face == "front":
        plate = max(abs(x-7.5), abs(y-19)*.9, (abs(x-7.5)+abs(y-19))*.71)
        if plate < 6:
            if plate > 5:
                return hide(1)
            crest = abs(x-7.5) + abs(y-19)
            if crest < 3:
                return gold(8.2 if x < 8 else 4.9)
            if crest < 4:
                return gold(2.8)
            return gold(5.6 - .58*(y-19) + cos(x*.61) + (1.9 if plate > 4 else 0))
    return shade(base, -min(21, max(0, x-11)*7))


def boot(face, x, y, w, h):
    color = leather_boot(face, x, y, w, h)
    if color is None or face not in ("front", "back"):
        return color
    inward = x if face == "front" else w-1-x
    return shade(color, -min(40, max(0, inward-10)*12) - max(0, 2-inward)*8)


def leather_boot(face, x, y, w, h):
    if face == "top" or (face != "bottom" and y < 25):
        return None
    if face == "bottom" or y > 45:
        return hide(1.45 + sin(x))
    val = 4 + .67*fold(x, y, w) + 1.26*cos(y*.41-x*.16)
    if y == 45:
        return hide(5.9)
    if y <= 30:
        return hide(2.1)
    if 32 <= y < 39:
        base = hide(4 + .8*cos(x*.21) - (1 if y in (32, 38) else 0))
        if face == "front":
            return buckle(x-5, y-35, 4, 3, base)
        return base
    if face == "front":
        val += 1.6*cos(x*.29-1.2) + (1.6 if y == 41 else 0)
    return hide(val)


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


def scarf(face, x, y, w, h):
    if face in ("top", "bottom"):
        return sea(4.2+fold(x, y, w))
    d = abs(x-(w-1)*.5)
    dy = y + int(d*.34)
    fabric = sea(4.8 + 1.74*sin(dy*1.02) + .68*fold(x, y, w) - .13*y)
    if face == "front":
        clasp = jewel(x-19.5, y-6, 5.7)
        if clasp:
            return clasp
    if y == 11:
        return sea(1.4)
    if face in ("front", "back") and dy in (6, 7) and d >= 5:
        return gold(5.6 + glint(x, y) + (1 if dy == 6 else 0))
    return fabric


def shoulder(face, x, y, w, h):
    if face in ("top", "bottom"):
        return sea((4.4 if face == "top" else 1.4) + fold(x, y, w))
    # Mantle with a scalloped brass hem and small corner rivets.
    dist = min(edge(x, w), 6)
    fold_y = y - int(dist*.44)
    if fold_y >= 10:
        if fold_y == 10 or fold_y >= 13:
            return sea(1.2)
        return gold(7.6 + glint(x, y) - (fold_y-11)*1.5)
    if edge(x, w) < 2:
        return sea(2.8 + .8*sin(y*.38))
    if face == "right":
        gem = jewel(x-11.5, y-7, 5.5)
        if gem:
            return gem
    return stud(edge(x, w)-4, y-8, 1.1) or sea(5.75 + fold(x, y, w) - .115*y)


def belt(face, x, y, w, h):
    if face in ("top", "bottom"):
        return hide(2.1)
    base = hide((2.4 if y in (0, 7) else 4.8) + .75*sin(x*.46) - .21*y)
    if face == "front":
        if abs(x-19.5) <= 6:
            return buckle(x-19, y-4, 6, 4, base)
        if edge(x, w) in (5, 6, 7):
            return hide(6.5 - edge(x, w)%5)
    return stud(x%9-3, y-3, 1.1) or base


def satchel(face, x, y, w, h):
    side = min(edge(x, w), edge(y, h))
    if side == 0:
        return hide(1)
    if side == 1:
        return hide(6.7 if (x+y)%4 < 3 else 4)
    return hide(4.52 + .78*fold(x, y, w) - y*.073)


def clasp(face, x, y, w, h):
    if face == "back" and y in (3, 4) and x in (1, 2):
        return hide(1)
    return gold(7.6 - y*.51 + glint(x, y))


def cuff(face, x, y, w, h):
    if face in ("top", "bottom"):
        return hide(2.5)
    if y == 7:
        return hide(1)
    if y == 0:
        return hide(7.22 + glint(x, y)*.53)
    if (face == "front" and x > 16) or (face == "back" and x < 3):
        return hide(1.4)
    return stud(x%7-3, y-4, 1.4) or hide(4.95 - y*.16 + .73*fold(x, y, w))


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
    bake("farol_3", [(15, 0, 10, 3, 7, scarf), (0, 11, 10, 2, 6, belt),
                     (0, 0, 5, 4, 2, satchel), (0, 7, 1, 2, 1, clasp), (25, 21, 5, 2, 1, satchel),
                     (33, 11, 6, 4, 6, shoulder), (0, 21, 5, 2, 6, cuff)])
    bake("vigia", [(0, 0, 8, 8, 8, crown)])
