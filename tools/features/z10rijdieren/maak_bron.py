"""
One-off (only when a model changes): the six zone-10 mount models from the approved concepts (renders-holleberg/_bron/wezens/modellen,
made by g_rij10.py there) -> packed sources in this folder (geo.json + png + glowmasks), read by tools/features/vadsrijk_zone10_rijden.py.
  * every turn in the geometry is converted ONCE from the concept renderer's order (X * Y * Z) to GeckoLib's (Z * Y * X): figuren9.rond;
  * A and B of one mount get the same bone names (one animation file per mount): a bone only one of them has becomes an empty bone in the other;
  * Mijnlorre B: the steam clouds above the chimney go (they are particles in the game: client.Z10RijdierenClient);
  * Glimrups: 8 pixels back, so its head pokes less far out of the hitbox (it climbs walls head first);
  * glowmasks (drawn full bright): the lanterns (Mijnlorre A, Rotsbok A), the crystals (Rotsbok B), the glow spots, antenna lamps and
    crystals (Glimrups A and B). One mask per model: A = <mount>_glowmask, B = <mount>_<b>_glowmask.
usage (project root, next to renders-holleberg): python tools/features/z10rijdieren/maak_bron.py
"""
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

F.BRON = os.path.join(ROOT, "..", "renders-holleberg", "_bron", "wezens", "modellen")
D = F.D
#: mount -> its B model (a coat with its own model, Java: Z10Rijdieren.B)
MOUNTS = {"mijnlorre": "stoomlorre", "rotsbok": "kristalbok", "glimrups": "lila_glimrups"}
RUPS_TERUG = 8.0   # the caterpillar: so many pixels back


def verschuif(c, dx=0.0, dy=0.0, dz=0.0):
    for k in ("origin", "pivot"):
        if k in c:
            c[k] = [c[k][0] + dx, c[k][1] + dy, c[k][2] + dz]


def kleur(c, img):
    """The mean colour of a cube's first face (the concept textures colour a cube all over)."""
    f = next(iter(c["uv"].values()))
    return np.asarray(F.uitsnede(f, img).convert("RGB")).reshape(-1, 3).mean(0)


def lamp(k):
    return k[0] > 235 and k[1] > 195 and 110 < k[2] < 180


def gloeit(naam, b, c, k):
    """Which cubes glow (read before packing: bone name, cube, mean colour)."""
    x, y, z = F.midden(c)
    if naam in ("mijnlorre", "rotsbok"):
        return lamp(k)
    if naam == "kristalbok":
        return ("rotation" in c and k[2] > 225 and max(k[0], k[1]) > 130) or (b == "body" and min(c["size"]) <= 0.61)
    if naam in ("glimrups", "lila_glimrups"):
        if b.startswith("seg"):
            return min(c["size"]) <= 0.61 or (naam == "lila_glimrups" and y > 16.5)
        return b == "hoofd" and abs(abs(x) - 6.6) < 0.3 and abs(y - 33.8) < 0.3
    return False


def gelijke_botten(a, b):
    """Every bone of one model also in the other (empty, same pivot and parent): one animation file for both."""
    for van, naar in ((a, b), (b, a)):
        namen = {x["name"] for x in naar["bones"]}
        for x in van["bones"]:
            if x["name"] not in namen:
                nieuw = {"name": x["name"], "pivot": list(x["pivot"])}
                if "parent" in x:
                    nieuw["parent"] = x["parent"]
                if "rotation" in x:
                    nieuw["rotation"] = list(x["rotation"])
                naar["bones"].append(nieuw)


def masker(geo, tex, kies):
    """The glowmask: the packed pixels of the chosen faces, the rest transparent."""
    uit = Image.new("RGBA", tex.size, (0, 0, 0, 0))
    a = np.asarray(tex)
    n = 0
    for f in kies:
        u, v, w, h = (int(round(t * D)) for t in f["uv"] + f["uv_size"])
        x0, x1, y0, y1 = min(u, u + w), max(u, u + w), min(v, v + h), max(v, v + h)
        uit.paste(Image.fromarray(a[y0:y1, x0:x1].copy()), (x0, y0))
        n += 1
    return uit, n


def png(naam, img):
    buf = io.BytesIO()
    img.quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(buf, "PNG", optimize=True)
    with open(os.path.join(HIER, naam + ".png"), "wb") as f:
        f.write(buf.getvalue())
    return len(buf.getvalue())


def kader(geo, b, h):
    geo["description"].update({"visible_bounds_width": b, "visible_bounds_height": h, "visible_bounds_offset": [0, 1, 0]})


def lees_bron(naam, bron):
    geo, img = F.lees("rijdier_" + bron)
    if naam == "stoomlorre":
        sch = F.bone(geo, "schoorsteen")
        voor = len(sch["cubes"])
        sch["cubes"] = [c for c in sch["cubes"] if F.midden(c)[1] < 34]   # (the three clouds)
        assert voor - len(sch["cubes"]) >= 3, voor
    if naam in ("glimrups", "lila_glimrups"):
        for b in geo["bones"]:
            if b["name"] != "root":
                b["pivot"][2] += RUPS_TERUG
            for c in b.get("cubes", []):
                verschuif(c, dz=RUPS_TERUG)
    return geo, img


def maak():
    for mount, bvorm in MOUNTS.items():
        paar = {}
        for naam, bron in ((mount, mount + "_a"), (bvorm, mount + "_b")):
            geo, img = lees_bron(naam, bron)
            # glow: mark the faces now (the UVs change when packing; the face dicts stay the same objects)
            gloed = [f for b in geo["bones"] for c in b.get("cubes", []) if gloeit(naam, b["name"], c, kleur(c, img)) for f in c["uv"].values()]
            paar[naam] = (geo, img, gloed)
        gelijke_botten(paar[mount][0], paar[bvorm][0])
        for naam, (geo, img, gloed) in paar.items():
            F.binnen(geo)
            levend = {id(f) for b in geo["bones"] for c in b.get("cubes", []) for f in c["uv"].values()}
            gloed = [f for f in gloed if id(f) in levend]
            tex = F.pak_een(geo, img)
            F.rond(geo)   # (zyx, once)
            uit = mount if naam == mount else f"{mount}_{naam}"
            geo["description"]["identifier"] = "geometry.vr_eco_" + uit
            kader(geo, 8 if mount == "glimrups" else 5, 5)
            with open(os.path.join(HIER, uit + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump({"format_version": "1.12.0", "minecraft:geometry": [geo]}, f, separators=(",", ":"))
                f.write("\n")
            k = png(uit, tex)
            gl = ""
            if gloed:
                m, n = masker(geo, tex, gloed)
                png(uit + "_glowmask", m)
                gl = f", glow {n} faces"
            elif os.path.exists(os.path.join(HIER, uit + "_glowmask.png")):
                os.remove(os.path.join(HIER, uit + "_glowmask.png"))
            print(uit, sorted(b["name"] for b in geo["bones"]), sum(len(b.get("cubes", [])) for b in geo["bones"]), "cubes", tex.size, k // 1024, "kB" + gl)


if __name__ == "__main__":
    maak()
