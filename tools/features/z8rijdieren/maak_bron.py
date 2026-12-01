"""
One-off (only when the models change): the three zone-8 mounts from renders-ridders/wezens/_bron/g_rij.py -> packed sources in this
folder (geo.json + one png per coat), read by tools/features/vadsrijk_z8rijdieren.py.
  * the coat-of-arms faces (bones wapen_l / wapen_r / wapen_vlag_l / wapen_vlag_r) are EMPTY (a plain shield-coloured square with a gold
    rim) and packed first, so nothing else uses their pixels: wapenvlakken.json here = their UV (for slice wapen);
  * A and B of one mount get the same bone names (one animation file per mount);
  * the atlas is packed tight and the png quantised to 256 colours.
usage: python tools/features/z8rijdieren/maak_bron.py <renders-ridders/wezens/_bron>
"""
import inspect
import json
import os
import sys

import numpy as np
from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
BRON = os.path.abspath(sys.argv[1])
sys.path.insert(0, os.path.join(HIER, "..", "..", "vadsrijk"))
import geckodraai  # noqa: E402

os.chdir(BRON)
sys.path.insert(0, BRON)
import g_rij as G  # noqa: E402

D = 4
BREED = 640


def leeg(arr, face=None):
    """The empty shield face: soft white, a thin gold rim (the wapen slice draws the player's own arms over it)."""
    arr[..., :3] = (250, 246, 240)
    G.rand(G.GOUD, 2)(arr)


G.wapen = leeg

PAARD = 'V, VL, MN, HF = (236, 222, 204), (252, 246, 236), (150, 92, 70), (92, 70, 66)'
ZWAAN = 'V, VS, SN, BL = (250, 250, 254), (222, 230, 246), (250, 150, 66), (84, 126, 214)'
KIST = 'H1 = (214, 164, 104)'
# model -> (function, {coat: [(old text, new text)]}); the first coat is the model itself
MODELLEN = {
    "ridderpaard": ("paard_a", {
        "moorkop": [(PAARD, 'V, VL, MN, HF = (92, 84, 92), (150, 138, 144), (44, 38, 46), (52, 44, 50)')],
        "goudvos": [(PAARD, 'V, VL, MN, HF = (222, 164, 100), (252, 236, 206), (255, 240, 208), (110, 78, 62)')],
        "ridderzadel": [('zadel(m, "zadel", 30.7, 1.5)', 'zadel(m, "zadel", 30.7, 1.5, k=(196, 52, 82), kd=(140, 34, 62))')]}),
    "ridderpaard_dikke_pony": ("paard_b", {}),
    "reuzenzwaan": ("zwaan_a", {
        "zwart": [(ZWAAN, 'V, VS, SN, BL = (78, 76, 92), (108, 104, 124), (220, 76, 66), (196, 160, 74)')],
        "roze": [(ZWAAN, 'V, VS, SN, BL = (255, 214, 230), (248, 190, 214), (250, 150, 66), (150, 110, 200)')]}),
    "reuzenzwaan_guhzwaan": ("zwaan_b", {}),
    "zeepkist": ("zeepkist_a", {"zuurstok": [(KIST, 'H1 = (255, 178, 204)')]}),
    "zeepkist_badkuip": ("zeepkist_b", {}),
    "lans": ("lans", {}),
    "steekschild": ("armschild", {}),
}
HERNOEM = {"poot_l": "voet_l", "poot_r": "voet_r"}


def maak(functie, vervang):
    src = inspect.getsource(getattr(G, functie))
    for oud, nieuw in vervang:
        assert oud in src, (functie, oud)
        src = src.replace(oud, nieuw)
    ns = dict(vars(G))
    exec(src, ns)
    m = ns[functie]()
    return m if functie in ("lans", "armschild") else m[0]


def pak(m):
    """The packed geometry and the packing plan of a model."""
    geo = json.loads(json.dumps(m.geo()))
    g = geo["minecraft:geometry"][0]
    vlakken = []
    for b in g["bones"]:
        b["name"] = HERNOEM.get(b["name"], b["name"])
        for c in b.get("cubes", []):
            for f, uv in c["uv"].items():
                x, y = (int(round(v * D)) for v in uv["uv"])
                w, h = (int(round(v * D)) for v in uv["uv_size"])
                vlakken.append((b["name"].startswith("wapen"), w, h, x, y, uv))
    vlakken.sort(key=lambda v: (not v[0], -v[2], -v[1]))
    breed = BREED if len(vlakken) > 120 else 256
    plan, px, py, rij, wap = [], 0, 0, 0, True
    for wapen, w, h, x, y, uv in vlakken:
        if px + w > breed or (wap and not wapen):
            px, py, rij = 0, py + rij, 0
        wap = wapen
        plan.append((x, y, w, h, px, py))
        uv["uv"] = [px / D, py / D]
        px += w
        rij = max(rij, h)
    hoog = (py + rij + 15) // 16 * 16
    g["description"]["texture_width"], g["description"]["texture_height"] = breed // D, hoog // D
    return geo, plan, breed, hoog


def textuur(m, plan, breed, hoog):
    t = np.clip(m.textuur(), 0, 255).astype(np.uint8)
    uit = np.zeros((hoog, breed, 4), np.uint8)
    for x, y, w, h, px, py in plan:
        uit[py:py + h, px:px + w] = t[y:y + h, x:x + w]
    uit[uit[..., 3] == 0] = 0
    return Image.fromarray(uit).quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)


def bones_gelijk(naam, geo):
    g = geo["minecraft:geometry"][0]
    namen = [b["name"] for b in g["bones"]]
    if naam.startswith("ridderpaard") and "nek" not in namen:     # the pony has no neck: an empty one on the head's pivot
        i = namen.index("hoofd")
        hoofd = g["bones"][i]
        g["bones"].insert(i, {"name": "nek", "pivot": list(hoofd["pivot"]), "parent": hoofd["parent"], "cubes": []})
        hoofd["parent"] = "nek"
    g["description"]["identifier"] = "geometry.vr_eco_" + naam if naam not in ("lans", "steekschild") else "geometry." + naam
    g["description"]["visible_bounds_width"] = 6
    for b in g["bones"]:
        if b.get("rotation") == [0.0, 0.0, 0.0]:
            del b["rotation"]
        if not b.get("cubes"):
            b.pop("cubes", None)


wapens = {}
for naam, (functie, vachten) in MODELLEN.items():
    m = maak(functie, [])
    geo, plan, breed, hoog = pak(m)
    bones_gelijk(naam, geo)
    geckodraai.geo(geo)   # (the kit turns X*Y*Z, GeckoLib Z*Y*X: once, here; the files in this folder are in GeckoLib's order)
    with open(os.path.join(HIER, naam + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(geo, f, separators=(",", ":"))
        f.write("\n")
    textuur(m, plan, breed, hoog).save(os.path.join(HIER, naam + ".png"), optimize=True)
    for vacht, vervang in vachten.items():
        v = maak(functie, vervang)
        assert len(v.regions) == len(m.regions), (naam, vacht)
        textuur(v, plan, breed, hoog).save(os.path.join(HIER, f"{naam}_{vacht}.png"), optimize=True)
    lijst = []
    for b in geo["minecraft:geometry"][0]["bones"]:
        if b["name"].startswith("wapen"):
            for f_, uv in b["cubes"][0]["uv"].items():
                lijst.append({"bone": b["name"], "vlak": f_, "uv": uv["uv"], "uv_size": uv["uv_size"], "textuur": [breed // D, hoog // D]})
    if lijst:
        wapens[naam] = lijst
    print(naam, sum(len(b.get("cubes", [])) for b in geo["minecraft:geometry"][0]["bones"]), "cubes", breed, "x", hoog,
          os.path.getsize(os.path.join(HIER, naam + ".png")) // 1024, "kB")
with open(os.path.join(HIER, "wapenvlakken.json"), "w", encoding="utf-8", newline="\n") as f:
    json.dump(wapens, f, indent=1)
    f.write("\n")
