"""Generate the mod's original 16px field item artwork and use models."""
from pathlib import Path
import json
from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/bigminecraftaddons"
TEXTURES = ASSETS / "textures/item"
MODELS = ASSETS / "models/item"


def icon(item, active):
    picture = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(picture)
    if item == "energetico":
        draw.polygon([(5, 0), (10, 0), (10, 2), (12, 4), (12, 14),
                      (11, 15), (5, 15), (3, 13), (3, 5), (5, 3)], fill="#382869")
        draw.rectangle((5, 4, 10, 13), fill="#ba5dcb")
        draw.rectangle((5, 1, 9, 2), fill="#d6c5fa")
        draw.line([(4, 6), (4, 11)], fill="#8b55ac")
        draw.line([(10, 4), (11, 12)], fill="#6335a1")
        draw.polygon([(8, 5), (6, 9), (8, 9), (7, 12), (10, 8), (8, 8)],
                     fill="#fff1ac" if not active else "#fffdf1")
    elif item == "globo_de_neve":
        draw.ellipse((2, 1, 13, 12), fill="#304968")
        draw.ellipse((3, 2, 12, 11), fill="#6399b0" if not active else "#82c6ce")
        draw.ellipse((4, 3, 7, 5), fill="#dafffa")
        draw.polygon([(4, 10), (7, 5), (10, 10)], fill="#386a5d")
        draw.line((7, 8, 8, 8), fill="#effdff")
        draw.line((4, 10, 11, 10), fill="#e1f4f8")
        draw.rectangle((4, 12, 11, 14), fill="#663b48")
        draw.line((4, 12, 11, 12), fill="#dcab74")
        if active:
            for point in [(5, 7), (9, 4), (11, 8), (8, 6)]:
                draw.point(point, fill="#fffdf8")
    elif item == "caixa_misteriosa":
        draw.polygon([(1, 5), (8, 2), (14, 5), (14, 11), (7, 15), (1, 11)], fill="#46263a")
        draw.polygon([(2, 6), (7, 9), (7, 14), (2, 11)], fill="#a84a4b")
        draw.polygon([(8, 9), (13, 6), (13, 11), (8, 14)], fill="#723341")
        draw.polygon([(2, 5), (8, 3), (13, 5), (7, 8)], fill="#ca6861")
        draw.line([(5, 4), (10, 7), (10, 12)], fill="#fbd480", width=2)
        draw.line([(10, 4), (5, 7), (5, 12)], fill="#ecb869")
        draw.point((8, 4), fill="#fff7d8")
        if active:
            draw.line((2, 6, 7, 8), fill="#fff7d8")
            draw.line((7, 8, 13, 6), fill="#fff7d8")
    elif item == "caixa_misteriosa_aberta":
        draw.polygon([(1, 8), (7, 10), (14, 8), (14, 12), (7, 15), (1, 12)], fill="#46263a")
        draw.polygon([(2, 9), (7, 11), (7, 14), (2, 12)], fill="#a84a4b")
        draw.polygon([(8, 11), (13, 9), (13, 12), (8, 14)], fill="#723341")
        draw.polygon([(2, 8), (7, 5), (13, 8), (7, 10)], fill="#ffdf91")
        draw.polygon([(1, 3), (7, 0), (14, 3), (14, 5), (7, 7), (1, 5)], fill="#46263a")
        draw.polygon([(2, 3), (7, 1), (13, 3), (7, 6)], fill="#ca6861")
        draw.line((5, 2, 10, 5), fill="#fbd480", width=2)
        draw.line((9, 2, 5, 5), fill="#ecb869")
        draw.point((7, 8), fill="#fff7d8")
        draw.point((15, 7), fill="#fff7d8")
    elif item == "incenso_pokemon":
        draw.rectangle((4, 11, 12, 14), fill="#4c3049")
        draw.line((4, 11, 12, 11), fill="#e3b967")
        draw.line([(6, 11), (10, 5)], fill="#543f33", width=2)
        draw.point((10, 4), fill="#ffcc75")
        draw.line([(11, 3), (12, 2), (11, 1), (9, 1)], fill="#b7cdac" if not active else "#fff5c9")
        draw.point((7, 2), fill="#89aa91")
    elif item == "amuleto_da_sorte":
        draw.arc((5, 0, 10, 8), 180, 0, fill="#c78f43", width=2)
        draw.polygon([(7, 5), (13, 8), (12, 13), (8, 15), (3, 12), (2, 8)], fill="#51432d")
        draw.polygon([(7, 6), (12, 8), (11, 12), (8, 14), (4, 12), (3, 8)], fill="#e7b651")
        for center in [(7, 8), (9, 8), (6, 10), (9, 10)]:
            draw.point(center, fill="#74dfa0" if active else "#408965")
        draw.line((7, 9, 8, 12), fill="#305a45")
    elif item == "radar_pokemon":
        draw.polygon([(4, 2), (11, 2), (13, 4), (13, 13), (11, 15), (4, 15), (2, 13), (2, 4)], fill="#243442")
        draw.rectangle((4, 4, 11, 10), fill="#39696d")
        draw.ellipse((5, 5, 10, 10), outline="#76bc9b")
        draw.line((7, 7, 10, 4 if active else 9), fill="#a8ffe5")
        draw.point((5, 12), fill="#efc376")
        draw.line((8, 12, 10, 12), fill="#778d96")
        draw.line((10, 2, 12, 0), fill="#667c94")
    elif item == "bussola_de_raids":
        draw.ellipse((1, 1, 14, 14), fill="#473060")
        draw.ellipse((2, 2, 13, 13), fill="#a992b9")
        draw.ellipse((3, 3, 12, 12), fill="#3a3673")
        draw.polygon([(8, 3), (10, 8), (7, 12), (5, 8)], fill="#edb386" if not active else "#fff6d1")
        draw.polygon([(8, 3), (8, 8), (5, 8)], fill="#f1a093")
        draw.point((8, 8), fill="#252544")
    elif item == "extrator_de_iv":
        draw.line([(3, 13), (11, 5)], fill="#485066", width=4)
        draw.line([(3, 13), (11, 5)], fill="#9ebbbb", width=2)
        draw.polygon([(9, 2), (13, 0), (15, 2), (13, 6), (10, 6)], fill="#6d5392")
        draw.line((11, 4, 13, 2), fill="#bba2ff" if not active else "#fcf0ff")
        draw.line((2, 12, 5, 15), fill="#405976", width=2)
    elif item == "ticket_de_expedicao":
        draw.polygon([(1, 6), (10, 1), (14, 4), (13, 5), (15, 7), (5, 14), (1, 11), (2, 10), (0, 8)], fill="#774e46")
        draw.polygon([(2, 6), (10, 2), (13, 5), (14, 7), (5, 13), (2, 11), (3, 10), (1, 8)],
                     fill="#f1bf7a" if not active else "#fff2bf")
        draw.line([(4, 8), (10, 5)], fill="#77534a")
        draw.line([(5, 10), (10, 7)], fill="#ac8066")
        draw.point((11, 5), fill="#70b6af")
    elif item == "passe_de_pesca":
        draw.rounded_rectangle((2, 1, 13, 14), radius=2, fill="#265b67")
        draw.rounded_rectangle((3, 2, 12, 13), radius=1, fill="#7dc1bd" if not active else "#a7f2e0")
        draw.ellipse((5, 5, 10, 9), fill="#f7ecd2")
        draw.polygon([(5, 7), (3, 5), (3, 9)], fill="#f7ecd2")
        draw.point((9, 7), fill="#235263")
        draw.line((5, 11, 10, 11), fill="#32707e")
    return picture


def write_json(file, data):
    file.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def generate(item):
    for active in (False, True):
        suffix = "_uso" if active else ""
        resource = f"bigminecraftaddons:item/{item}{suffix}"
        icon(item, active).save(TEXTURES / f"{item}{suffix}.png")
        model = {"parent": "minecraft:item/generated", "textures": {"layer0": resource}}
        if active:
            model["display"] = {
                "firstperson_righthand": {"rotation": [8, -24, 19], "translation": [1.25, 3.2, 0], "scale": [.82, .82, .82]},
                "firstperson_lefthand": {"rotation": [8, 24, -19], "translation": [1.25, 3.2, 0], "scale": [.82, .82, .82]}
            }
        else:
            model["overrides"] = [{"predicate": {"bigminecraftaddons:using": .48},
                                   "model": f"bigminecraftaddons:item/{item}_uso"}]
            if item == "caixa_misteriosa":
                model["overrides"].append({"predicate": {"bigminecraftaddons:using": .8},
                                           "model": "bigminecraftaddons:item/caixa_misteriosa_aberta"})
        write_json(MODELS / f"{item}{suffix}.json", model)
    if item == "caixa_misteriosa":
        opened = "caixa_misteriosa_aberta"
        icon(opened, True).save(TEXTURES / f"{opened}.png")
        model = json.loads((MODELS / f"{item}_uso.json").read_text())
        model["textures"]["layer0"] = f"bigminecraftaddons:item/{opened}"
        write_json(MODELS / f"{opened}.json", model)


if __name__ == "__main__":
    for name in ("energetico", "globo_de_neve", "caixa_misteriosa", "incenso_pokemon", "amuleto_da_sorte",
                 "radar_pokemon", "bussola_de_raids", "extrator_de_iv", "ticket_de_expedicao", "passe_de_pesca"):
        generate(name)
