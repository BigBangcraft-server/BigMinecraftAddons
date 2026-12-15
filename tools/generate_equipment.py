"""Bake the Farol garment UVs from parametric cloth, brass and leather panels.

Run python3 -B tools/generate_equipment.py. For the inventory atlas use java tools/FarolAtlas.java.
Coordinates in box() match CubeListBuilder.texOffs in ExpeditionOutfit and vanilla armor.
"""
from math import cos, hypot, sin
from dragon_kit import bake_models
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


navy = ramp("0c1220 152031 1b2d43 243c54 30516a 43657d 597c90")
linen = ramp("847159 b69c74 e7ca93 ffe4af fff5d7")
sun = ramp("51212a 883021 ae401c d95c17 f38020 ff9c2b fdbd52 ffd685 ffeaaf")
red = ramp("43162a 81202d ba2431 e73432 ff5940 ff9165")


def cap(face, x, y, w, h):
    if face == "bottom" or (face != "top" and y > 9):
        return None
    if face == "front":
        dx = abs(x - 15.5)
        if dx + abs(y-4) < 5:
            return garnet(5) if dx + abs(y-4) < 2 else linen(4)
        if dx < 9 and y < 8:
            return sun(5.5 - y*.18)
    if face != "top" and y >= 8:
        return navy(1)
    return sea(4.3 + .4*fold(x, y, w))


def jacket(face, x, y, w, h):
    d = abs(x - 15.5)
    if face == "top":
        return sun(5)
    if face == "bottom" or y >= 43:
        return navy(1.8)
    if face == "front":
        if y < 9 - d*.64:
            return sea(4.7 + .6*sin(y))
        if d < 1:
            return gold(7) if 9 <= y < 14 else navy(1)
        if d < 7 + min(3, y//9):
            return linen(3.6 - .026*y + .21*fold(x,y,w))
        if 25 <= y < 28 and abs(d-13+(y-25)) < 2:
            return hide(2)
    if face == "back":
        if y < 6:
            return sea(5-y*.35)
        if d + abs(y-17) < 6:
            return garnet(5) if d + abs(y-17) < 3 else linen(4)
    return sun(5.4 + .4*fold(x, y, w) - .044*y - .18*max(0, 4-edge(x,w)))


def sleeve(face, x, y, w, h):
    if face == "bottom" or (face != "top" and y >= 38):
        return None
    if face == "top" or y < 18:
        return sun(5.5 - .1*y + .4*fold(x,y,w))
    if y < 21 or y == 34:
        return linen(3)
    if y >= 32:
        return navy(1.6)
    return sea(5.6 + .45*fold(x,y,w) - .06*y)


def leg(face, x, y, w, h):
    if face in ("left", "right") and abs(x-7.5) < 2:
        return sun(4)
    return navy(2.1 + .38*fold(x,y,w) - .09*max(0,4-edge(x,w)))


def shoe(face, x, y, w, h):
    if face == "top" or (face != "bottom" and y < 33):
        return None
    if face == "bottom" or y >= 47:
        return navy(1)
    if y >= 44 or (face == "front" and abs(x-7.5) < 4 and y in (37,40)):
        return linen(4)
    if y < 36 or (face in ("left","right") and 40 <= y+x//4 < 43):
        return sea(4)
    return sun(5 + .4*fold(x,y,w) - .13*(y-36))


def capsule(face, x, y, w, h):
    if face == "top":
        return red(4)
    if face == "bottom":
        return linen(1)
    if face == "front" and hypot(x-3.5,y-3.5) <= 2.5:
        return garnet(8) if hypot(x-3.5,y-3.5) < 1 else navy(1)
    return red(4-y*.5) if y < 3 else navy(1) if y < 5 else linen(3)


def membrane(face, x, y, w, h):
    if face in ("top", "bottom", "right", "left") or y < 4:
        return sun(5.6 - .09*y)
    if edge(x,w) < 2:
        return sun(4)
    return garnet(5.5 - .095*y - .23*abs(x-w*.5))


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


def buckler(x, y):
    # A lighthouse lens with two wing stripes inside a red and ivory dome.
    r = hypot(x,y)
    light = -(x+y)/38 + .3*sin(.18*x-.16*y)
    if r > 66:
        return CLEAR
    if r > 60 or 52 < r <= 55:
        return navy(1)
    if r > 55:
        return gold(6 + light + (1 if r > 58 else -1))
    if r < 23:
        if r > 19:
            return navy(1)
        if r > 15:
            return gold(6 + light*2)
        return garnet(7.8 + light*3) if abs(x)+abs(y) < 12 else sea(2)
    if abs(y) <= 5:
        return navy(1.6 + .5*light)
    if y < 0:
        if 21 < abs(x) < 45 and 0 <= y+abs(x)*.53 < 5:
            return linen(4)
        return red(4.4 - .03*r + light)
    return linen(4 - .026*r + light*.75)


def blade(x, y):
    # Diagonal blade. Grip centred at (-40,40), aligned to the hand transform.
    t, s = (x-y)*.707, (x+y)*.707
    d = abs(s)
    if abs(t+36) + d < 12:
        return jewel(s, t+36, 10) or navy(.5)
    if d < 25 and abs(t+36-.016*d*d) < 5:
        return gold(6.5-.67*(t+36-.016*d*d)) if d < 23 else navy(.6)
    if hypot(t+73, s) < 8:
        return gold(5.8 - .38*(s+t+73))
    if -71 < t < -34 and d < 6:
        return hide(2 + (t+s*.55)%7*.42) if d < 5 else navy(.4)
    width = min(11, (80-t)*.43, 9+.025*(t+30))
    if t > -35 and d < width:
        if d > width-2:
            return navy(.6)
        if d > width-4:
            return linen(3) if s < 0 else garnet(7)
        return garnet((7 if s < 0 else 3.8) + .8*cos(t*.15) - d*.14)
    return CLEAR


# Compact silhouettes for the vanilla inventory, sampled from the worn fabrics.
def cap_icon(x, y):
    d = abs(x)
    if hypot(d-40,y+50) < 7:
        return linen(4) if hypot(d-40,y+50) < 5 else navy(1)
    if -46 < y < -14 and abs(d-22+y*.39) < 4:
        return sun(6-y*.025)
    if 16 < y < 43 and d < 51-(y-27)**2*.07:
        return sea(6-y*.06+.5*cos(x*.09)) if y < 38 else navy(1)
    if y < 17 and (x/43)**2 + ((y-13)/45)**2 <= 1:
        return cap("front",15.5+x*.35, (y+32)*.18,32,32)
    return CLEAR


def jacket_icon(x, y):
    d = abs(x)
    if -48 < y < 51 and d <= 33:
        if y > 23 and y < 38 and hypot(d-22,y-30) < 8:
            return capsule("front",3.5+(d-22)*.5,3.5+(y-30)*.5,8,8)
        if 26 < y < 34:
            return belt("front",19.5+x*.5,(y-26)*.5,40,4)
        return jacket("front",15.5+x*.46,(y+48)*.47,32,48)
    if -41 < y < 29 and 33 < d < 54+y*.12:
        return sleeve("front",(d-33)*.78,(y+41)*.53,16,48)
    return CLEAR


def pants_icon(x, y):
    d = abs(x)
    if d >= 42 or abs(y) >= 51 or (y > -14 and d < 6):
        return CLEAR
    if y < -39:
        return belt("front",19.5+x*.45,(y+51)/3,40,4)
    if d > 34:
        return sun(5-y*.022)
    return leg("front",d*.4,(y+40)*.48,16,48)


def shoes_icon(x, y):
    d = abs(x)
    if d < 5 or d > 58 or abs(y) > 37 or (d > 37 and y < 8):
        return CLEAR
    return shoe("front" if d <= 37 else "right",(d-5)*.5,33+(y+37)*.2,16,48)


def item(name, paint):
    pixels = [[paint(x-63.5, y-63.5) for x in range(128)] for y in range(128)]
    for y, row in enumerate(pixels):
        for x, color in enumerate(row):
            if color != CLEAR:
                row[x] = shade(color, (x*3+y*5)%9-4)
    png(ROOT / "item/expedition" / (name + ".png"), pixels)


def bake(name, panels):
    tex = [[CLEAR]*(64*SCALE) for _ in range(32*SCALE)]
    for panel in panels:
        box(tex, *panel)
    png(DEST / (name + ".png"), tex)


if __name__ == "__main__":
    bake("farol_1", [(0, 0, 8, 8, 8, cap), (16, 16, 8, 12, 4, jacket),
                     (40, 16, 4, 12, 4, sleeve), (0, 16, 4, 12, 4, shoe)])
    bake("farol_2", [(0, 16, 4, 12, 4, leg),
                     (16, 16, 8, 12, 4, lambda _, x, y, w, h: wool(2) if y >= 35 else None)])
    bake("farol_3", [(0, 11, 10, 1, 6, belt),
                     (0, 0, 8, 1, 3, lambda *args: sea(4)),
                     (24, 0, 1, 3, 1, lambda *args: sun(6)),
                     (30, 0, 2, 2, 2, capsule),
                     (40, 0, 2, 6, 1, membrane),
                     (48, 0, 2, 5, 1, membrane),
                     (56, 0, 2, 3, 1, membrane),
                     (24, 6, 1, 1, 1, lambda *args: linen(4))])
    bake("vigia", [(0, 0, 8, 8, 8, crown)])
    item("espada", blade)
    item("escudo", buckler)
    item("elmo", cap_icon)
    item("peitoral", jacket_icon)
    item("calcas", pants_icon)
    item("botas", shoes_icon)
    bake_models()
