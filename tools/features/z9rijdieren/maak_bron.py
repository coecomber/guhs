"""
One-off (only when a model changes): the two zone-9 mounts from the approved concepts (renders-sprookjes/_bron/npc/modellen) -> packed sources
in this folder (geo.json + png + the coach's glowmask), read by tools/features/vadsrijk_z9rijdieren.py.
  * every turn in the geometry is converted ONCE from the concept renderer's order (X * Y * Z) to GeckoLib's (Z * Y * X): figuren9.zyx;
  * Pompoenkoets: + two loose mice (bones muis_l / muis_r, the team mouse of dingen9, 0.8 block high): KoetsRenderer puts them in the world;
  * Voorleesboek: 12 pixels lower (the cover is the bottom: the carpet's physics does the hovering), the saddle at the back of the cover
    (the rider stays visible between the pages), the falling letters each a bone.
usage (project root, next to renders-sprookjes): python tools/features/z9rijdieren/maak_bron.py
"""
import copy
import io
import json
import os
import sys

import numpy as np
from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "tools", "vadsrijk", "zone9"))
import figuren9 as F   # noqa: E402
import dingen9 as DI   # noqa: E402

D = F.D
ZAK, ZADEL, BLAD = 12.0, 11.0, 3.0   # the book: so many pixels down; the saddle so many to the back, the loose pages so many to the front
MUIS = .4                       # of dingen9.muis (two blocks high)


def verschuif(c, dx=0.0, dy=0.0, dz=0.0):
    for k in ("origin", "pivot"):
        if k in c:
            c[k] = [c[k][0] + dx, c[k][1] + dy, c[k][2] + dz]


def voeg_muizen(geo, img):
    (g, i), _, _ = DI.muis()
    F.schaal(g, MUIS)
    i = i.resize((i.width // 2, i.height // 2), Image.BOX)        # (a small mouse: half the texture)
    for f in F.vlakken(g):
        f["uv"] = [v / 2 for v in f["uv"]]
        f["uv_size"] = [v / 2 for v in f["uv_size"]]
    F.binnen(g)
    uit = Image.new("RGBA", (max(img.width, i.width), img.height + i.height), (0, 0, 0, 0))
    uit.paste(img, (0, 0))
    uit.paste(i, (0, img.height))
    for f in F.vlakken(g):
        f["uv"][1] += img.height / D
    for q in ("l", "r"):
        for b in copy.deepcopy(g["bones"]):
            b["name"] = "muis_" + q if b["name"] == "root" else f"m{q}_{b['name']}"
            if "parent" in b:
                b["parent"] = "muis_" + q if b["parent"] == "root" else f"m{q}_{b['parent']}"
            geo["bones"].append(b)
    return uit


def koets():
    geo, img = F.lees("rijdier_pompoenkoets")
    F.binnen(geo)
    return geo, voeg_muizen(geo, img)


def boek():
    geo, img = F.lees("rijdier_voorleesboek")
    body = F.bone(geo, "body")
    n = 0
    for c in body["cubes"]:
        x, y, z = F.midden(c)
        # the saddle: everything on the spine above the pages (cushion, back, the four gold knobs)
        if y > 17.2 and abs(x) < 9:
            verschuif(c, dz=ZADEL)
            n += 1
    assert 8 <= n <= 20, n
    for q in "lr":
        for i in range(3):
            b = F.bone(geo, f"blad_{q}{i}")
            b["pivot"][2] -= BLAD
            for c in b["cubes"]:
                verschuif(c, dz=-BLAD)
    letters = F.bone(geo, "root")["cubes"]
    assert len(letters) == 4
    F.bone(geo, "root")["cubes"] = []
    for k, c in enumerate(letters):
        F.nieuw(geo, f"letter_{k}", "body", F.midden(c))
        F.bone(geo, f"letter_{k}")["cubes"].append(c)
    for b in geo["bones"]:
        b["pivot"][1] -= ZAK
        for c in b.get("cubes", []):
            verschuif(c, dy=-ZAK)
    F.bone(geo, "root")["pivot"] = [0, 0, 0]
    F.binnen(geo)
    return geo, img


def png(naam, img):
    buf = io.BytesIO()
    img.quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(buf, "PNG", optimize=True)
    with open(os.path.join(HIER, naam + ".png"), "wb") as f:
        f.write(buf.getvalue())
    return len(buf.getvalue())


def lantaarns(geo, img):
    """The coach's glowmask: the warm pixels of the two lanterns (the boxes at x +-15, y 14..21, z -16..-12)."""
    uit = Image.new("RGBA", img.size, (0, 0, 0, 0))
    a = np.asarray(img)
    for c in F.bone(geo, "body")["cubes"]:
        x, y, z = F.midden(c)
        if abs(abs(x) - 15) < .6 and abs(y - 17.6) < 1 and abs(z + 14) < .6:
            for f in c["uv"].values():
                u, v, w, h = (int(round(t * D)) for t in f["uv"] + f["uv_size"])
                x0, x1, y0, y1 = min(u, u + w), max(u, u + w), min(v, v + h), max(v, v + h)
                deel = a[y0:y1, x0:x1].copy()
                deel[deel[..., 0] < 180] = 0
                uit.paste(Image.fromarray(deel), (x0, y0))
    assert uit.getbbox()
    return uit


def kader(geo, b, h):
    geo["description"].update({"visible_bounds_width": b, "visible_bounds_height": h, "visible_bounds_offset": [0, 1, 0]})


for naam, maak in (("pompoenkoets", koets), ("voorleesboek", boek)):
    geo, img = maak()
    tex = F.pak_een(geo, img)
    F.rond(geo)                                                   # (zyx, once)
    geo["description"]["identifier"] = "geometry.vr_eco_" + naam
    kader(geo, 7, 5)
    with open(os.path.join(HIER, naam + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"format_version": "1.12.0", "minecraft:geometry": [geo]}, f, separators=(",", ":"))
        f.write("\n")
    k = png(naam, tex)
    if naam == "pompoenkoets":
        png(naam + "_glowmask", lantaarns(geo, tex))
    print(naam, [b["name"] for b in geo["bones"]], sum(len(b.get("cubes", [])) for b in geo["bones"]), "cubes", tex.size, k // 1024, "kB")
