"""Bake vanilla 1.21.1 item elements for the Farol trainer. Run generate_equipment.py."""
import json
from math import cos, pi
from generate_expedition import ROOT, png, rgb, shade

MODELS = ROOT.parent / "models/item/expedition"
ITEMS = ROOT / "item/expedition"
BASE = "bigminecraftaddons:item/expedition/"
MATERIALS = {
    "ink": "142039", "wrap": "26536a", "copper": "c14a1c", "amber": "ff9627",
    "gold": "ffcf64", "ivory": "fff2ce", "edge": "c5fff2", "teal": "007984",
    "jade": "10c4b4", "aqua": "52fbe0", "steel": "53627c", "bronze": "915328"
}


def palette():
    # Sixteen-pixel swatches retain their separation through mip level four.
    colors = list(MATERIALS.values())
    pixels = []
    for y in range(64):
        row = []
        for x in range(64):
            color = rgb(colors[(y//16*4+x//16) % len(colors)])
            row.append(shade(color, 14-y%16*2 + ((x*3+y)%5)))
        pixels.append(row)
    png(ITEMS / "draco.png", pixels)
    frames = []
    for step in range(8):
        light = round(27*cos(step*pi/4))
        frames.extend([[shade(rgb("51eedc"), light+36-5*abs(x-7)-4*abs(y-7))
                        for x in range(16)] for y in range(16)])
    png(ITEMS / "pulso.png", frames)
    (ITEMS / "pulso.png.mcmeta").write_text('{"animation":{"frametime":3,"interpolate":true}}\n')


def element(center, size, material, angle=0, face_uv=None):
    lo = [round(c-s/2, 4) for c,s in zip(center, size)]
    hi = [round(c+s/2, 4) for c,s in zip(center, size)]
    faces = {}
    for face in ("north", "south", "west", "east", "up", "down"):
        if face_uv and face in ("north", "south"):
            faces[face] = dict(texture="#layer0", uv=face_uv)
        elif material == "pulse":
            faces[face] = dict(texture="#pulse", uv=[0,0,16,16])
        else:
            tile = list(MATERIALS).index(material)
            u, v = tile%4*4, tile//4*4
            faces[face] = dict(texture="#draco", uv=[u+.25,v+.25,u+3.75,v+3.75])
    box = {"from":lo, "to":hi, "faces":faces}
    if angle:
        box["rotation"] = dict(axis="z", angle=angle, origin=list(center))
    return box


def sword():
    # The longitudinal axis passes through (8,1,8), the pivot inside the hand.
    parts = []
    def add(x, y, width, height, depth, material, angle=0):
        parts.append(element((8+x,y,8), (width,height,depth), material, angle))
    add(0,1,1.2,4.6,1.2,"ink")
    for y in (-.65,.15,.95,1.75,2.55):
        add(0,y,1.34,.46,1.34,"wrap")
    add(0,-1.4,1.75,.7,1.75,"amber")
    add(0,-2,1.12,1.12,1.12,"teal",45)
    add(0,3.7,5.2,.9,1.6,"copper")
    add(0,4.1,4.6,.65,1.8,"gold")
    for side in (-1,1):
        add(2.65*side,4.53,.86,2.2,1.35,"amber",-side*45)
        add(3.35*side,5.55,.63,1.4,1.1,"ivory",-side*22.5)
    # The central ridge protrudes beyond the two narrower cutting edges.
    add(0,9.75,2.1,11.5,1.05,"teal")
    add(0,10.4,1.2,11.8,1.26,"jade")
    add(0,10.8,.43,11.4,1.36,"pulse")
    for side in (-1,1):
        add(1.17*side,9.4,.35,10.4,.62,"edge")
        add(.9*side,15.25,.34,1.65,.67,"aqua",side*22.5)
    add(0,16.6,.78,1.35,.86,"aqua")
    add(0,17.27,.56,.56,.56,"edge",45)
    add(0,4.15,2.04,2.04,2,"ink",45)
    add(0,4.15,1.62,1.62,2.12,"amber",45)
    add(0,4.15,1.04,1.04,2.28,"pulse",45)
    return parts


def shield():
    parts = []
    # Map each cross-section to the same continuous illustration on both sides.
    for dy, width in enumerate((15,15,15,14,13,11,9,5)):
        for y in ({8} if not dy else (8-dy,8+dy)):
            uv = [8-width/2,15.5-y,8+width/2,16.5-y]
            # Keep the enamel continuous. Only the central lens rises above it.
            parts.append(element((8,y,8),(width,1,1.66),"ink",face_uv=uv))
            parts.append(element((8,y,8),(width+.12,1,.55),"gold"))
    for size, thickness, material, angle in (
            (4.6,2.16,"ink",0), (4.15,2.3,"ink",45), (3.35,2.5,"gold",45),
            (2.79,2.72,"teal",45), (1.93,3.1,"pulse",45), (.86,3.22,"edge",45)):
        parts.append(element((8,8,8),(size,size,thickness),material,angle))
    return parts


def pose(rotation, translation, scale):
    return dict(rotation=rotation,translation=translation,scale=[scale]*3)


def views(first, third, gui):
    # Minecraft mirrors X translation and yaw/roll for the left hand.
    return dict(firstperson_righthand=first, firstperson_lefthand=first,
                thirdperson_righthand=third, thirdperson_lefthand=third,
                gui=gui, fixed=gui, ground=pose([0,0,0],[0,3,0],.42))


def bake_models():
    palette()
    for name, elements, display in (
            ("espada", sword(), views(pose([0,-66,-21],[-.95,3.5,-1.25],.59),
                                     pose([0,-43,-50],[3.14,3.60,2.93],.8),
                                     pose([0,0,-45],[0,0,0],.94))),
            ("escudo", shield(), views(pose([0,-63,9],[.1,1.95,.1],.41),
                                      pose([90,-25,0],[2.4,2,1],.68),
                                      pose([0,0,0],[0,0,0],1)))):
        textures = dict(layer0=BASE+name, particle=BASE+name, draco=BASE+"draco", pulse=BASE+"pulso")
        model = dict(textures=textures, display=display, elements=elements)
        (MODELS / (name+".json")).write_text(json.dumps(model, separators=(',',':')).replace(
            '},{"from"', '},\n{"from"')+'\n')
    raised = dict(parent=BASE+"escudo",
                  display=views(pose([0,-63,0],[-2.3,4,-2.3],.48),
                                pose([72,-12,0],[1.4,3.2,1],.68),
                                pose([0,0,0],[0,0,0],1)))
    (MODELS / "escudo_erguido.json").write_text(json.dumps(raised,indent=2)+'\n')
