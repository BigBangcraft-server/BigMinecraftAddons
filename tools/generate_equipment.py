"""Farol equipment sprites, display poses and wearable armor. Run with python3 -B."""
import json
from generate_expedition import CLEAR, ROOT, png, rgb, shade

MODELS = ROOT.parent / "models/item/expedition"
ICONS = ROOT / "item/expedition"
ARMOR = ROOT / "models/armor"
# Midnight enamel, verdigris, brass, canvas, coral and amethyst.
PAL = {k: rgb(v) for k, v in {
    "X": "151424", "n": "16233b", "b": "284865", "s": "537890", "l": "9cc5ce",
    "d": "0c414e", "t": "10686f", "u": "15a1a0", "m": "46e6ce", "c": "b2fff1",
    "B": "613129", "a": "a85328", "g": "df8a32", "y": "ffc85b", "w": "fff0a1",
    "W": "fffced", "i": "f4dcbc", "p": "c2997b", "h": "855043",
    "R": "8d233d", "r": "d63644", "f": "ff7452",
    "v": "58298b", "V": "a052d8", "P": "ef9bff"
}.items()}


def tile(rows):
    lines = rows.strip().split()
    assert len(lines) == 16 and all(len(row) == 16 for row in lines), lines
    return [[PAL[ch] if ch != "." else CLEAR for ch in row] for row in lines]


# Broad silhouettes and a dark keyline keep each object distinct at GUI scale 1.
ART = {
    "espada": """
        .............XXX
        ...........XXWcX
        ..........XWcmmX
        .........XWcmtX.
        ........XWcmttX.
        ...XX..XWcmtuX..
        ...XyXXWcmtuX...
        ...XgyXcmtuX....
        ....XggXtuX.....
        ...XXydagXXXX...
        ...XagmygggyX...
        ..XtbXByXXXX....
        .XmtX.XX........
        XygX............
        XwaX............
        .XX.............
    """,
    "escudo": """
        ......XXXX......
        ...XXXwyygXXX...
        .XXwyggggagggXX.
        .XyndttwyttdnBX.
        .XgnutfrRftdnBX.
        .XynmgwwwygtnBX.
        .XgnucWwWwcuXBX.
        .XydttaaaattnBX.
        ..XgntWirptnBX..
        ..XyntirrptnBX..
        ...XgnrrWpnBX...
        ...XyuncWnuBX...
        ....XgmmtugX....
        .....XyyagX.....
        ......XgaX......
        .......XX.......
    """,
    "curativo": """
        ................
        .......XXXXX....
        .....XXWWiiwX...
        ...XXWiipppihX..
        ..XWWiipWWiiphX.
        .XWiipWiirriihX.
        .XipWWiifrRiipX.
        .XWWiiirrRrRpiX.
        .XiipWffrrrRppX.
        .XpiiWiirRppihX.
        ..XpiiirrRpihX..
        ..XhhpiippiihX..
        ...XyhhhpphhX...
        ....XXygghXX....
        ......XXXX......
        ................
    """,
    "bussola": """
        ......XXXX......
        .....XyXXgX.....
        ....XXwyygXX....
        ...XygannagyX...
        ..XyanntmmnaBX..
        .XyanuucrrrnnBX.
        .XgnbucfrRudnbX.
        .XgnuufrRtdunBX.
        .XwwunwyantmwBX.
        .XgnudlcnttunBX.
        .XanbWlcdtudnBX.
        ..XanllntdnngX..
        ...XgnnutnngX...
        ....XyyagggX....
        .....XXXXXX.....
        ................
    """,
    "pluma": """
        ............XXX.
        ..........XXcmX.
        ........XXcmmuX.
        .......XccmuuX..
        ......XcmtmWtX..
        ......XumtWmuX..
        ....XXdmWmttX...
        ...XccmWmuXX....
        ...XmuWmuuX.....
        ...XuWuttX......
        ....XyttX.......
        ...XggXX........
        ..XwyX..........
        .XygX...........
        .XgX............
        ..X.............
    """,
    "diario": """
        ................
        ......XXXXX.....
        ...XXXyuutgXX...
        .XXwyutddttggX..
        .XgtddtmytdnaX..
        .XatdtymwydnBX..
        .XgtutwywutayX..
        .XatdutygtgwaX..
        .XgtddttaynnBX..
        .XagttagnniipX..
        .XgaagniiiiwhX..
        .XaBBXWiprrpaX..
        ..XgXiiiXrRXX...
        ...XgaXX.RX.....
        ....XX...R......
        ................
    """,
    "elmo": """
        ................
        .....XXXXXX.....
        ...XXmmuuutXX...
        ..XcumtgygttdX..
        ..XumtuywyutdX..
        .XmmututgttdndX.
        .XuygyyygyyygaX.
        .XyabnnnnnnbaaX.
        .XgtnXXXXXXntaX.
        .XutX......XtdX.
        .XmdX......XbdX.
        .XygX......XgaX.
        ..XaX......XBX..
        ...X........X...
        ................
        ................
    """,
    "peitoral": """
        ................
        ..XXX......XXX..
        .XwygXX..XXygbX.
        XgmmtgyXXygtutdX
        XmutttywygtttdnX
        XgyXdtgmgutdXagX
        .XXXumcWcmudXXX.
        ...XtmwwyutdX...
        ...XdufrRtddX...
        ...XduWiyttdX...
        ...XbmmummsnX...
        ...XaaaygaaaX...
        ...XuygwygtdX...
        ...XutdnnnddX...
        ....XXXXXXXX....
        ................
    """,
    "calcas": """
        ................
        ..XXXXXXXXXXXX..
        ..XygagwwgagaX..
        ..XabbbggbbbaX..
        ..XumuttuuttdX..
        ..XutddddttdnX..
        ..XmtddXXutdnX..
        ..XbtbbXXbtbnX..
        ..XyggaXXyggaX..
        ..XummtXXummtX..
        ..XuttdXXuttdX..
        ..XdttnXXdttnX..
        ..XgagaXXgagaX..
        ..XXXXXXXXXXXX..
        ................
        ................
    """,
    "botas": """
        ................
        ................
        ................
        ..XXXXX..XXXXX..
        ..XywgX..XywgX..
        ..XmutX..XmutX..
        ..XutdX..XutdX..
        ..XganX..XganX..
        ..XbtdX..XbtdX..
        .XsttdX.XsttdX..
        XumttdXXumttdX..
        XyggaaXXyggaaX..
        XbnnnnXXbnnnnX..
        .XXXXX..XXXXX...
        ................
        ................
    """,
    "medalha": """
        ..XXXXX..XXXXX..
        ..XfrRX..XfrRX..
        ..XfrRX..XfrRX..
        ...XfrRXXrrRX...
        ...XgrrXrrygX...
        ....XyggggyX....
        ....XXwyygXX....
        ...XwygtuggaX...
        ..XygutwymtgaX..
        ..XygmwWWymgaX..
        ..XyguywwytgaX..
        ..XagtyuuytgaX..
        ...XagyttygaX...
        ....XaggggaX....
        .....XXXXXX.....
        ................
    """,
    "reliquia": """
        ........X.......
        .......XyX......
        .....XXgwyXX....
        ...XXwycmmuyXX..
        ..XyggmcmuutgaX.
        ..XgtcWccmuttgX.
        ..XgmcccccmtngX.
        .XgycmcWWmmdnygX
        ..XgccmWmmudnaX.
        ..XgummmmutdnaX.
        ..XgtuuuutddnaX.
        ...XgaudttddaX..
        ....XagyttgaX...
        .....XXgygXX....
        .......XaX......
        ........X.......
    """,
    "chave_caixa": """
        .........XXXXX..
        ........XwygagX.
        .......XygnVpagX
        .......XgVPWVVgX
        .......XgvVPVvgX
        ........XgVVvgX.
        .......XyagagX..
        ......XVPXXXX...
        .....XyVX.......
        ....XyVX........
        ...XyVgX........
        ..XyVXagX.......
        .XyVgX.X........
        .XgyygX.........
        ..XXagX.........
        ....XX..........
    """,
    "lente": """
        ................
        .....XXXXXX.....
        ...XXwyygggXX...
        ..XwygmmuutgaX..
        ..XygcWccmutaX..
        .XygmWcmttutagX.
        .XgtccmgyytuugX.
        .XgtmugWwyttuaX.
        .XgtmugyygtduaX.
        .XgtutgagtutdgX.
        .XagtuttuutdnaX.
        ..XgattttttdaX..
        ...XaggggggaX...
        ....XXyyagXX....
        ......XXXX......
        ................
    """,
    "tonico": """
        ......XXXX......
        .....XwygaX.....
        .....XagaaX.....
        ....XwyygagX....
        .....XWbnsX.....
        .....XcnbtX.....
        ....XcWbbtlX....
        ...XccmuuumlX...
        ..XcWmwwyutdlX..
        ..XcmuywyttdbX..
        ..XlmwWWWytdbX..
        ..XlmutyyttdbX..
        ...XtumtttnbX...
        ....XggyggaX....
        .....XXXXXX.....
        ................
    """,
    "provisoes": """
        ................
        ....XXXXXXXX....
        ...XwygBBaygX...
        ...XgnX..XgaX...
        ..XXaXXXXXXaXX..
        .XymmmuuuutugBX.
        .XguttuygttdaBX.
        .XgyggywyggagBX.
        .XatrriWirrRBhX.
        .XadrrWWWrrRBhX.
        .XgdrrrWrrrRagX.
        .XgnutttttddaBX.
        .XgyggggggggaBX.
        ..XXXXXXXXXXXX..
        ................
        ................
    """,
    "coroa": """
        ................
        .......XX.......
        ..XX..XwyX..XX..
        .XwyX.XygX.XygX.
        .XgygXXygXXggaX.
        .XagyygwyyggaaX.
        ..XygagmugaggX..
        ..XygamccmggaX..
        ..XyggmcmuggaX..
        ..XygagutaagaX..
        ..XwggaaaagggX..
        ..XggyywwyygaX..
        ...XaaaggggaX...
        ....XXXXXXXX....
        ................
        ................
    """
}

def bow(draw):
    img = [[CLEAR] * 16 for _ in range(16)]

    def line(a, b, ink):
        n = max(abs(a[0] - b[0]), abs(a[1] - b[1]), 1)
        for i in range(n + 1):
            x, y = [round(u + (v - u) * i / n) for u, v in zip(a, b)]
            img[y][x] = PAL[ink]

    limb = [(3, 1), (6, 2), (10, 3), (12, 5), (13, 9), (14, 12)]
    center = 7 - draw * 2
    for tip in (limb[0], limb[-1]):
        line(tip, (center, 15 - center), "l")
    if draw:
        line((center, 15 - center), (14, 1), "i")
        line((12, 1), (14, 1), "m")
        line((14, 1), (14, 3), "c")
    for size, tone in ((1, "X"), (0, "m")):
        for i, (start, end) in enumerate(zip(limb, limb[1:])):
            for off in range(-size, size + 1):
                line((start[0] - off, start[1] + off), (end[0] - off, end[1] + off),
                     tone if size else "ygumy"[i])
    return img


def pose(rotation, translation, scale):
    return dict(rotation=rotation, translation=translation, scale=[scale] * 3)


def display(name):
    if name.startswith("escudo"):
        up = name == "escudo_erguido"
        offset = [-2.2, 4.2, -2.2] if up else [0.28, 1.4, 0.28]
        return {
            "firstperson_righthand": pose([0, -63, 0 if up else 9], offset, 0.57 if up else 0.49),
            "firstperson_lefthand": pose([0, 117, 0 if up else 9], offset, 0.57 if up else 0.49),
            "thirdperson_righthand": pose([90, -25, 0], [2.8, 3, 1], 0.91),
            "thirdperson_lefthand": pose([90, -25, 0], [2.8, 3, 1], 0.91)
        }
    if name == "espada":
        return {
            "firstperson_righthand": pose([0, -82, 22], [-1.1, 4, -1.1], 0.68),
            "firstperson_lefthand": pose([0, 98, -22], [-1.1, 4, -1.1], 0.68),
            "thirdperson_righthand": pose([0, -63, 55], [1, 4, 0.5], 0.85),
            "thirdperson_lefthand": pose([0, 117, -55], [1, 4, 0.5], 0.85)
        }
    if name.startswith("arco"):
        return {
            "thirdperson_righthand": pose([-80, 260, -40], [-1, -2, 2], 0.9),
            "thirdperson_lefthand": pose([-80, -280, 40], [-1, -2, 2], 0.9)
        }
    return {
        "firstperson_righthand": pose([0, -70, 6], [-0.74, 4.5, -0.74], 0.42),
        "firstperson_lefthand": pose([0, 110, -6], [-0.74, 4.5, -0.74], 0.42)
    }


def sprite(name, art=None):
    if art is not None:
        # Give large hand-held sprites a bevel without blurring the 16px silhouettes.
        edges = [[shade(pixel, (6, 0, 0, -8)[x % 2 + 2 * (y % 2)]) if pixel != CLEAR else CLEAR
                  for x, pixel in enumerate([p for p in row for _ in range(2)])]
                 for y, row in enumerate([r for r in art for _ in range(2)])]
        png(ICONS / f"{name}.png", edges)
    resource = "bigminecraftaddons:item/expedition/" + ("escudo" if art is None else name)
    # Leather dyes affect only layer zero. Keep the brass on a separate, untinted layer.
    if name in ("botas", "calcas", "peitoral", "elmo"):
        textures = {"layer0": "bigminecraftaddons:item/expedition/transparente", "layer1": resource,
                    "particle": resource}
    else:
        textures = {"layer0": resource}
    parent = "handheld" if name == "espada" else "generated"
    model = dict(parent="minecraft:item/" + parent, textures=textures, display=display(name))
    (MODELS / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n")


def armor():
    # Vanilla humanoid UV coordinates, upper layer for helmet, torso, arms and boots.
    outer = [[CLEAR] * 64 for _ in range(32)]
    inner = [[CLEAR] * 64 for _ in range(32)]
    crown = [[CLEAR] * 64 for _ in range(32)]

    def box(canvas, u, v, width, height, depth, color):
        for side, x, y, w, h, light in (
            ("top", depth, 0, width, depth, 13), ("bottom", depth + width, 0, width, depth, -19),
            ("right", 0, depth, depth, height, -11), ("front", depth, depth, width, height, 3),
            ("left", depth + width, depth, depth, height, -5),
            ("back", depth * 2 + width, depth, width, height, -8)):
            for i in range(w):
                for j in range(h):
                    tone = color(side, i, j)
                    if tone != ".":
                        delta = light - (11 if i == w - 1 else 0) + (7 if i == 0 else 0)
                        canvas[v+y+j][u+x+i] = shade(PAL[tone], delta)

    def helm(side, x, y):
        if side == "bottom":
            return "."
        if side == "top":
            return "u" if x in (2, 5) else "tdduuddt"[x]
        if side == "front":
            return ("tuuttuut", "duygyyud", "gyymmyyg", "b......b", "t......t",
                    "u......u", "g......g", "n......n")[y][x]
        if side in ("left", "right") and x in (3, 4) and y in (4, 5):
            return "y" if y == 4 else "a"
        return "tugndtgn"[y]

    def body(side, x, y):
        if side in ("top", "bottom"):
            return "d"
        if side == "front":
            return ("ygtnntgy", "tygddgyt", "ttgyygtt", "dutwwtud", "dtmffmtd", "dtcWWctd",
                    "dtfrWttd", "bmmuummb", "nnnddnnn", "haagyaah",
                    "BBywwyBB", "bdtyytdb")[y][x]
        if side == "back" and 2 <= x <= 5 and 2 <= y <= 7:
            return ("tggt", "dwwd", "drid", "dird", "tiit", "ummu")[y-2][x-2]
        return "gttdtddbnaBd"[y]

    def arm(side, x, y):
        if side == "top":
            return "g"
        if side == "bottom":
            return "n"
        return "uygndttngybn"[y]

    def leg(side, x, y):
        if side in ("top", "bottom"):
            return "n"
        if side == "front" and y in (4, 5):
            return ("agya", "bmtb")[y-4][x]
        return "ntdbsbbndtdn"[y]

    def boot(side, x, y):
        if side in ("top", "bottom"):
            return "n" if side == "bottom" else "."
        return ".......gatgn"[y]

    def king(side, x, y):
        if side in ("top", "bottom"):
            return "."
        if side == "front":
            return ("y..yy..y", "ggyyyygg", "gyammayg", "gaaccaag", "a......a",
                    "........", "........", "........")[y][x]
        return ("y" if x in (0, 3, 7) else ".") if y == 0 else "ygga...."[y]

    box(outer, 0, 0, 8, 8, 8, helm)
    box(outer, 16, 16, 8, 12, 4, body)
    box(outer, 40, 16, 4, 12, 4, arm)
    box(outer, 0, 16, 4, 12, 4, boot)
    box(inner, 0, 16, 4, 12, 4, leg)
    box(inner, 16, 16, 8, 12, 4, lambda s, x, y: "n" if s == "bottom" or y >= 9 else ".")
    box(crown, 0, 0, 8, 8, 8, king)
    for name, image in [("farol_1", outer), ("farol_2", inner), ("vigia", crown)]:
        png(ARMOR / f"{name}.png", image)


if __name__ == "__main__":
    MODELS.mkdir(parents=True, exist_ok=True)
    for key, rows in ART.items():
        sprite(key, tile(rows))
    for step in range(4):
        sprite("arco" + (f"_{step}" if step else ""), bow(step))
    sprite("escudo_erguido")
    png(ICONS / "transparente.png", [[CLEAR] * 16 for _ in range(16)])
    armor()
