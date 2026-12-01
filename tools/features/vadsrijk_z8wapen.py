"""
Zone 8 Het Ridderrijk, slice wapen (Java: feature/vadsrijk/zone8/wapen): the self-drawn coat of arms.

  - textures/vadsrijk/kleding/kaap_wapen.png: the cloak before its picture has arrived (and for anyone far away): plain, with a blank shield;
  - textures/entity/vr_z8_wapenvaandel.png: the banner's white cloth (tinted by the arms' colours), dark wood and gold;
  - the item model vr_z8_armschild (no item: worn by the player layer), from renders-ridders/wezens armschild.geo.json (BRON below holds its
    five boxes; the sixth, the face for the arms, is drawn by the client);
  - block vr_z8_wapenvaandel: blockstate + particle-only model (the client draws it), an item model;
  - all texts (Dutch; en_us the same Dutch).

Standalone (from the project root): python tools/features/vadsrijk_z8wapen.py
"""
import json
import os

import numpy as np
from PIL import Image

ID = "vr_z8_wapenvaandel"
K = "vadsrijk.z8wapen."

ROEPEN = [
    "Een... aardappel met ambitie!",
    "Twee sokken in gesprek!",
    "Uw tante!",
    "Een deur, maar dan blij!",
    "Een koe die haar sleutels zoekt!",
    "Soep! Nee. Boze soep!",
    "Een hoed op een hoed, onder een hoed!",
    "Het achterwerk van een zeer dapper schaap!",
    "Een emmer met heimwee!",
    "Drie erwten en hun advocaat!",
    "Een dinsdag!",
    "De zon! Of een pannenkoek. De zonnenkoek!",
    "Een regenworm op vakantie!",
    "Een ladder die niet meer weet waarheen!",
    "Een kussen dat terugkijkt!",
    "Iemand die net zijn teen heeft gestoten!",
    "Een komkommer in functie!",
    "De letter R, maar moe!",
    "Een heel klein kasteel, of een heel grote kies!",
    "Niets! Prachtig getroffen!",
]

TEKSTEN = {
    f"block.guhs.{ID}": "Wapenvaandel",
    "vadsrijk.kleding.ding.kaap.wapen": "Wapenmantel",
    "vadsrijk.kleding.ding.kaap.wapen.bron": "Teken je eigen wapenschild bij Schilderes Verfje op De Driesprong",
    K + "scherm.titel": "Het Schildenatelier: jouw wapen",
    K + "vorm.schild": "Schild",
    K + "vorm.rond": "Rond",
    K + "vorm.hart": "Hart",
    K + "vorm.kaas": "Kaas",
    K + "vorm.spits": "Spits",
    K + "fout.leeg": "Er staat nog niets op. Zelfs een boterham is meer.",
    K + "gemaakt": "Je wapen is klaar! Je ziet het op je armschild, het kleed van je Ridderpaard, je wimpel en je vaandels. De Wapenmantel hangt in je Garderobe (O).",
    K + "veranderd": "Je nieuwe wapen is klaar. Overal waar het hing, hangt nu dit.",
    K + "kast.teken": "Je wapenschild",
    K + "kast.teken.knop": "Teken",
    K + "kast.armschild": "Schildje aan je arm",
    K + "kast.aan": "Aan",
    K + "kast.uit": "Uit",
    K + "vaandel.geen_wapen": "Hier kan jouw vaandel hangen. Teken eerst een wapen bij Schilderes Verfje op De Driesprong.",
    K + "vaandel.geen_ridder": "Hier hangt je vaandel pas als %s je tot ridder heeft geslagen.",
    K + "vaandel.hangt": "Je vaandel hangt in de zaal van %s!",
    K + "vaandel.hangt_al": "Je vaandel hangt al in de zaal van %s. Kaarsrecht. Bijna.",
    K + "poort.jij": "Jouw vaandel, bij de poort. Iedereen ziet hier het zijne.",
    K + "poort.leeg": "Een lege stang. Voor het vaandel van een ridder van deze burcht, met een eigen wapen.",
    K + "eer.van": "Het wapen van %s",
    K + "eer.leeg": "Nog vrij. Voor de volgende ridder.",
    K + "mol.jij": "Jouw vaandel, op enkelhoogte. De Orde van de Mol heeft het zelf opgehangen.",
    K + "mol.leeg": "Een heel klein stangetje. Voor wie?",
    K + "groet": "Er klinken trompetten. Drie ordes, en ze spelen alle drie iets anders.",
    K + "trompetje": "Heraut Trompetje: \"%s\"",
    K + "roep": "TETTERETET! Op het wapen van deze ridder ziet u... %s",
}
TEKSTEN.update({K + f"roep.{i + 1}": t for i, t in enumerate(ROEPEN)})

# armschild.geo.json (renders-ridders/wezens/_bron/modellen): [origin, size, uv per side]; texture 128 x 12 (drawn at four times that)
ARM_W, ARM_H = 128, 12
BRON = [
    ([-4.5, -4.5, -0.6], [9, 9, 1.2], {"north": (8, 0, 9, 9), "south": (17, 0, 9, 9), "east": (26, 0, 1.25, 9), "west": (27.25, 0, 1.25, 9),
                                       "up": (28.5, 0, 9, 1.25), "down": (37.5, 0, 9, 1.25)}),
    ([-3.5, -5.6, -0.55], [7, 1.2, 1.1], {"north": (46.5, 0, 7, 1.25), "south": (53.5, 0, 7, 1.25), "east": (60.5, 0, 1, 1.25),
                                          "west": (61.5, 0, 1, 1.25), "up": (62.5, 0, 7, 1), "down": (69.5, 0, 7, 1)}),
    ([-2.2, -6.6, -0.55], [4.4, 1.2, 1.1], {"north": (76.5, 0, 4.5, 1.25), "south": (81, 0, 4.5, 1.25), "east": (85.5, 0, 1, 1.25),
                                            "west": (86.5, 0, 1, 1.25), "up": (87.5, 0, 4.5, 1), "down": (92, 0, 4.5, 1)}),
    ([-1, -7.5, -0.55], [2, 1.2, 1.1], {"north": (96.5, 0, 2, 1.25), "south": (98.5, 0, 2, 1.25), "east": (100.5, 0, 1, 1.25),
                                        "west": (101.5, 0, 1, 1.25), "up": (102.5, 0, 2, 1), "down": (104.5, 0, 2, 1)}),
    ([-1, -3, 0.5], [2, 6, 1.4], {"north": (106.5, 0, 2, 6), "south": (108.5, 0, 2, 6), "east": (110.5, 0, 1.5, 6), "west": (112, 0, 1.5, 6),
                                  "up": (113.5, 0, 2, 1.5), "down": (115.5, 0, 2, 1.5)}),
]
ARM_PNG = os.path.join("tools", "features", "vadsrijk_z8wapen_armschild.png")


def _rng(seed):
    return np.random.default_rng(seed)


def kaap():
    """Plain cloth with a blank shield, 64 x 32 (the outside of the cape: 1..11 x 1..17)."""
    a = np.zeros((32, 64, 4), np.float32)
    a[..., :3] = (150, 64, 92)
    a[..., 3] = 255
    a[1:17, 1:11, :3] = (178, 78, 110)
    a[1:17, 1, :3] = a[1:17, 10, :3] = a[16, 1:11, :3] = (232, 190, 92)
    for y, b in ((5, 3), (6, 3), (7, 3), (8, 3), (9, 2), (10, 2), (11, 1)):
        a[y, 6 - b:6 + b, :3] = (250, 240, 220)
    a[..., :3] += _rng(8132).normal(0, 4, (32, 64, 1))
    return a


def vaandel():
    """White cloth (0..40), dark wood (40..52), gold (52..64, upper part)."""
    a = np.zeros((64, 64, 4), np.float32)
    a[..., 3] = 255
    yy, xx = np.mgrid[0:64, 0:64]
    a[..., :3] = 238 + ((xx + yy * 2) % 4 == 0)[..., None] * 12 - ((xx % 10) == 0)[..., None] * 14
    a[:3, :40, :3] -= 36
    a[:, 40:52, :3] = np.array((92, 60, 40)) + (((xx[:, 40:52] * 5 + yy[:, 40:52] // 3) % 5) == 0)[..., None] * -18
    a[:, 52:, :3] = np.array((228, 178, 76)) + ((yy[:, 52:] < 4)[..., None]) * 24 - ((yy[:, 52:] > 8)[..., None]) * 30
    a[..., :3] += _rng(8133).normal(0, 3, (64, 64, 1))
    return a


def icoon():
    """The banner's item picture: a rod, a pink cloth, a little shield."""
    a = np.zeros((16, 16, 4), np.float32)
    a[1, 2:14] = (92, 60, 40, 255)
    a[1, 1] = a[1, 14] = (228, 178, 76, 255)
    a[2:13, 3:13] = (214, 96, 146, 255)
    a[13, 4:12] = a[14, 6:10] = (182, 72, 120, 255)
    for y, b in ((4, 3), (5, 3), (6, 3), (7, 3), (8, 2), (9, 2), (10, 1)):
        a[y, 8 - b:8 + b] = (250, 240, 220, 255)
    return a


def armschild():
    el = []
    for o, s, uv in BRON:
        faces = {}
        for kant, (u, v, w, h) in uv.items():
            faces[kant] = {"texture": "#0", "uv": [round(u * 16 / ARM_W, 4), round(v * 16 / ARM_H, 4), round((u + w) * 16 / ARM_W, 4), round((v + h) * 16 / ARM_H, 4)]}
        el.append({"from": [round(8 + c, 3) for c in o], "to": [round(8 + c + d, 3) for c, d in zip(o, s)], "faces": faces})
    return {"textures": {"0": "guhs:item/vadsrijk/z8wapen/armschild", "particle": "guhs:item/vadsrijk/z8wapen/armschild"}, "elements": el}


def _schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _png(pad, a):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA").save(pad)


def assets(A, w=_schrijf):
    _png(os.path.join(A, "textures", "vadsrijk", "kleding", "kaap_wapen.png"), kaap())
    _png(os.path.join(A, "textures", "entity", f"{ID}.png"), vaandel())
    _png(os.path.join(A, "textures", "item", "vadsrijk", "z8wapen", "vaandel.png"), icoon())
    arm = os.path.join(A, "textures", "item", "vadsrijk", "z8wapen", "armschild.png")
    _png(arm, np.array(Image.open(ARM_PNG).convert("RGBA")))
    w(os.path.join(A, "models", "item", "vr_z8wapen", "armschild.json"), armschild())
    w(os.path.join(A, "items", "vr_z8_armschild.json"), {"model": {"type": "minecraft:model", "model": "guhs:item/vr_z8wapen/armschild"}})
    w(os.path.join(A, "blockstates", f"{ID}.json"), {"variants": {"": {"model": f"guhs:block/{ID}"}}})
    w(os.path.join(A, "models", "block", f"{ID}.json"), {"textures": {"particle": "minecraft:block/pink_wool"}})
    w(os.path.join(A, "models", "item", f"{ID}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/vadsrijk/z8wapen/vaandel"}})
    w(os.path.join(A, "items", f"{ID}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/{ID}"}})


def build(h):
    assets(h.A, h.w)
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    assets(a)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        _schrijf(p, data)
    print(f"vadsrijk_z8wapen: {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
