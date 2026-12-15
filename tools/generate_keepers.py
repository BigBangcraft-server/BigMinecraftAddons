"""Build the two lighthouse characters as 1.21.1 cuboids. No copied texture files."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[1] / "src/client/resources/assets/bigminecraftaddons/models/item/expedition"
parts = []
materials = {}


def box(block, x, y, z, w, h, d):
    # Feet at -10, central axis X=8, looking towards negative Z.
    lo = [8+x-w/2, y, 8+z-d/2]
    hi = [8+x+w/2, y+h, 8+z+d/2]
    assert all(-16 <= v <= 32 for v in lo + hi)
    materials[block] = "minecraft:block/" + block
    faces = {}
    for face in ("north", "south", "east", "west", "up", "down"):
        u, v = (w, d) if face in ("up", "down") else (d if face in ("east", "west") else w, h)
        faces[face] = dict(uv=[0, 0, min(16, u*2), min(16, v*2)], texture="#" + block)
    parts.append({"from": lo, "to": hi, "faces": faces})


def write(name, obj):
    (ROOT / (name + ".json")).write_text(json.dumps(obj, separators=(',', ':')) + "\n")


def model(name, scale, offset):
    materials["particle"] = "minecraft:block/prismarine"
    write(name, dict(textures=materials, elements=parts, display=dict(
        head=dict(translation=[0, offset, 0], scale=[scale]*3))))
    materials.clear()
    parts.clear()


def nacar():
    brass, gold, shell, deep = "cut_copper", "gold_block", "weathered_copper", "oxidized_copper"
    leg, claw, shadow = "red_nether_bricks", "red_terracotta", "nether_bricks"
    box(shadow, 0, -6, 0, 17, 4, 14)
    box(leg, 0, -5, -6, 13, 3, 6)
    # Flared bell, old hammer marks, four replaceable lenses and a hollow handle.
    for y, w, d, h, block in [
        (-2, 24, 19, 1, brass), (-1, 23, 18, 1, gold), (0, 22, 17, 2, deep),
        (2, 20, 16, 6, shell), (8, 19, 15, 1, brass), (9, 17, 14, 2, deep),
        (11, 14, 12, 1, shell), (12, 9, 9, 1, brass), (13, 6, 6, 1, gold)]:
        box(block, 0, y, 0, w, h, d)
    box(brass, 0, 17, 0, 6, 1, 2)
    for side in (-1, 1):
        box(brass, 2.5*side, 14, 0, 1, 3, 2)
        box("exposed_copper", 9.75*side, 3, 0, 1, 4, 11)
        box(brass, 10.25*side, 4, 0, 1, 2, 9)
        for z in (-3, 0, 3):
            box(gold, 10.8*side, 4.5, z, .5, 1, 1)
        # Three jointed legs on each side. Front claw is deliberately asymmetric.
        for i, z in enumerate((-5, 1, 7)):
            span = 19 - abs(i-1)*2
            box(leg, 10*side, -5.5, z, 7, 3, 3)
            box(claw, (span-4)*side, -4.5, z, 7, 3, 3.5)
            box(leg, span*side, -7, z, 2.5, 5, 2.5)
            box(shadow, (span+.5)*side, -10, z, 1.5, 3, 1.5)
            box("orange_terracotta", span*side, -4, z, 2.75, 1, 2.75)
        size = 7 if side == -1 else 5
        box(shadow, 8*side, -7, -8, 4, 3, 6)
        box(leg, 10*side, -8, -11, size, 5, 6)
        box(claw, 10*side, -5, -12, size+.5, 2.5, 5)
        for y, dz in ((-8, 0), (-4.5, 1)):
            box(claw, 9*side, y, -15, size-1, 1.5, 5)
            box("orange_terracotta", 7*side, y, -17+dz, 2.5, 1, 2.5)
        # Stepped crooks and pale barnacles on the two gripping surfaces.
        box("orange_terracotta", 9*side, -3.5, -14, size-2, 1, 3)
        box(leg, 9*side, -5.5, -16, size-3, 1, 2)
        box("orange_terracotta", 8*side, -6, -17, 2, 1.5, 1.5)
        box(claw, 8*side, -7, -17, 2, 1, 1)
        for tx, tz, r in [(11, -11, 1), (10, -12, .75), (10.5, -13.5, .5)]:
            box("bone_block_side", tx*side, -2.5, tz, r, r*.6, r)
        box("red_nether_bricks", 10*side, -2.5, -9, size-1, .5, 1)
        # Eye stalk, amber iris, pupil, catchlight.
        box(brass, 3*side, -5, -9, 1, 2, 4)
        box(leg, 3*side, -4.75, -11, 3, 2.75, 2)
        box("glowstone", 3*side, -4.5, -12, 2, 2, 1)
        box("black_concrete", 3*side, -4.25, -12.6, 1, 1.5, .4)
        box("quartz_block_side", 3*side-.4, -3.25, -12.9, .5, .5, .25)
    for i, x in enumerate((-7.5, -2.5, 2.5, 7.5)):
        y = 4 if abs(x) > 5 else 5
        box(brass, x, y-2.5, -8.25, 4.5, 5, 1)
        box(gold, x, y-2, -9, 4, 4, .75)
        box(shadow, x, y-1.75, -9.5, 3.5, 3.5, .5)
        box("lens"+str(i), x, y-1.5, -9.85, 3, 3, .5)
        box("bone_block_side", x-.75, y+.5, -10.15, 1, .5, .25)
        materials["lens"+str(i)] = "minecraft:block/gray_stained_glass"
    for x, y, z, length in [(-8, 10, -7, 4), (-9, 9, -7, 7), (7, 2, -9, 4), (9, 3, -9, 6)]:
        box("moss_block", x, y-length, z, 1, length, 1)
    model("nacar", 2.4, 0)
    for lit in range(5):
        write("nacar_"+str(lit), dict(parent="bigminecraftaddons:item/expedition/nacar",
              textures={"lens"+str(i): "minecraft:block/" + ("glowstone" if i < lit else "deepslate")
                        for i in range(4)}))


def pavio():
    sea, blue, light = "prismarine", "cyan_concrete", "diamond_block"
    box(blue, 0, 3, 0, 9, 8, 10)
    box(sea, 0, 5, 2, 10, 6, 8)
    box(light, 0, 11, 1, 7, 1, 7)
    box(blue, 0, 12, 2, 5, 1, 5)
    box(light, 0, 13, 3, 3, .5, 3)
    box("dark_prismarine", 0, 4, -6.2, 1, .5, .5)
    box("sea_lantern", 0, 3.5, -5, 8, 6, 2)
    box(light, 0, 2, -2, 7, 2, 7)
    for side in (-1, 1):
        box(blue, 5.5*side, 6, 4, 2, 4, 5)
        box(light, 7*side, 7, 6, 2, 3, 3)
        box("dark_prismarine", 2.5*side, 4.5, -6, 3.5, 4.5, 1)
        box("black_concrete", 2.5*side, 5.5, -6.6, 3, 3, .5)
        box("white_concrete", 2.5*side-.5, 7, -7, 1, 1, .5)
        box("light_blue_concrete", 3*side, 4.75, -6.6, 1.5, .75, .5)
        box(light, 3.5*side, 9.5, -4.5, 2, 1, 2)
        for n in range(3):
            x = side*(1.5+n)
            z = -4+n*3
            y = -3+n
            box(sea, x, y, z, 1.5, 6, 1.5)
            box(light, x+side, y-1, z, 3, 1.5, 1.5)
            box(blue, x+side*2, y-.5, z, 1.25, 1.5, 1.25)
            box(light, x+side*2.75, y+.5, z, 1.5, 1.25, 1.5)
    for x, y, w, h in [(-5,-3,1,4), (-2,-3,1,4), (-3.5,-3,2,1), (-3.5,0,2,1),
                       (2,-1.5,7,1), (5,-3,1,2), (3,-2.5,1,1)]:
        box("gold_block", x, y, -5.5, w, h, 1)
    model("pavio", 1.9, -8)


if __name__ == "__main__":
    nacar()
    pavio()
