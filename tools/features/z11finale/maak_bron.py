"""
One-off (only when a model changes): the zone-11 finale models from the approved concepts (renders-keizerrijk/_bron/wezens, ronde 13:
Keizer A "de hongerige kater", Vahoegje volgroeid A + B Avondroze) -> packed sources in this folder, read by
tools/features/vadsrijk_zone11_finale.py (which adds the animations and puts them in the assets).
  * keizer / keizer_open: the head, the front paws and the crown (A; drawn at 5x: the head ~17,5 blocks wide in the game at scale 5). Same bones
    (root, body, arm_l, arm_r, hoofd): one animation file. keizer_open has the left paw open, palm up (fase 4);
  * keizer_ogen / keizer_oog: glowmasks of the red Mika eyes (both / one), drawn full bright only when he telegraphs (the fight) or opens one
    eye (the head in the world, once a minute);
  * katje: the kitten he becomes, with the crown that fits and half a pluiskoek; grauw with the mika-pink undertone of A and red Mika eyes
    ("rode Mika-oogjes die voor het eerst niet hongerig kijken", VERHAAL11 4.6): the concept's eye colour is swapped to red here;
  * vahoegje / vahoegje_avondroze: the grown Vahoegje (A, the mount) and its earned look (B), same bones;
  * every turn converted ONCE from the concept renderer's order to GeckoLib's (figuren9.rond); faces nobody sees dropped; textures packed.
usage (project root, next to renders-keizerrijk): python tools/features/z11finale/maak_bron.py
"""
import io
import json
import os
import sys

import numpy as np
from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
KIT = os.path.abspath(os.path.join(ROOT, "..", "renders-keizerrijk", "_bron", "wezens"))
sys.path.insert(0, os.path.join(ROOT, "tools", "vadsrijk", "zone9"))
import figuren9 as F   # noqa: E402

F.BRON = os.path.join(KIT, "modellen")
D = F.D


def uit_kit(maak):
    """A model straight from the concept kit (geo dict + texture at D pixels per model pixel)."""
    sys.path.insert(0, KIT)
    import g_keizer as G  # noqa: E402
    m = maak(G)
    geo = m.geo()["minecraft:geometry"][0]
    img = Image.fromarray(np.clip(m.textuur(), 0, 255).astype(np.uint8)).convert("RGBA")
    tw, th = geo["description"]["texture_width"], geo["description"]["texture_height"]
    if img.size != (tw * D, th * D):
        img = img.resize((tw * D, th * D), Image.NEAREST)
    return geo, img


def kop(open_):
    return uit_kit(lambda G: G.keizer_kop("a", open_))


def katje():
    def maak(G):
        echt = G.gezicht

        def rood(*a, **k):   # the kitten keeps the Keizer's red Mika eyes (A)
            k["kleur"] = (206, 44, 58)
            return echt(*a, **k)
        G.gezicht = rood
        try:
            return G.katje("a")
        finally:
            G.gezicht = echt
    return uit_kit(maak)


def rood(k):
    return k[0] > 140 and k[1] < 90 and k[2] < 100 and k[0] - k[1] > 70


def ogen_masker(geo, tex, een):
    """The red eye pixels of the head's faces (een: only the left half of each face = one eye)."""
    a = np.asarray(tex)
    uit = np.zeros_like(a)
    n = 0
    for b in geo["bones"]:
        if b["name"] != "hoofd":
            continue
        for c in b.get("cubes", []):
            for f in c["uv"].values():
                u, v, w, h = (int(round(t * D)) for t in f["uv"] + f["uv_size"])
                x0, x1, y0, y1 = min(u, u + w), max(u, u + w), min(v, v + h), max(v, v + h)
                if x1 - x0 < 8:
                    continue
                stuk = a[y0:y1, x0:x1]
                masker = (stuk[..., 0] > 140) & (stuk[..., 1] < 90) & (stuk[..., 2] < 100) & (stuk[..., 0].astype(int) - stuk[..., 1] > 70) & (stuk[..., 3] > 0)
                if masker.sum() < 6:
                    continue
                if een:
                    masker[:, (x1 - x0) // 2:] = False
                uit[y0:y1, x0:x1][masker] = stuk[masker]
                n += int(masker.sum())
    return Image.fromarray(uit).convert("RGBA"), n


def png(naam, img):
    buf = io.BytesIO()
    img.quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(buf, "PNG", optimize=True)
    with open(os.path.join(HIER, naam + ".png"), "wb") as f:
        f.write(buf.getvalue())
    return len(buf.getvalue())


_LEG = F.legvakken


def schrijf(naam, geo, img, kader=(5, 5), breed=512):
    F.binnen(geo)
    F.legvakken = lambda maten, maxbreed=512: _LEG(maten, breed)   # (the big head packs wider: not 3600 tall)
    try:
        tex = F.pak_een(geo, img)
    finally:
        F.legvakken = _LEG
    F.rond(geo)
    geo["description"]["identifier"] = "geometry." + naam
    geo["description"].update({"visible_bounds_width": kader[0], "visible_bounds_height": kader[1], "visible_bounds_offset": [0, kader[1] / 2, 0]})
    with open(os.path.join(HIER, naam + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"format_version": "1.12.0", "minecraft:geometry": [geo]}, f, separators=(",", ":"))
        f.write("\n")
    k = png(naam, tex)
    print(naam, sorted(b["name"] for b in geo["bones"]), sum(len(b.get("cubes", [])) for b in geo["bones"]), "cubes", tex.size, k // 1024, "kB")
    return geo, tex


def maak():
    for naam, open_ in (("keizer", False), ("keizer_open", True)):
        geo, tex = schrijf(naam, *kop(open_), kader=(8, 7), breed=1024)
        if naam == "keizer":
            for mnaam, een in (("keizer_ogen", False), ("keizer_oog", True)):
                m, n = ogen_masker(geo, tex, een)
                png(mnaam, m)
                print(" ", mnaam, n, "pixels")
    schrijf("katje", *katje(), kader=(1, 1.5))
    schrijf("vahoegje", *F.lees("rijdier_vahoegje"), kader=(6, 4))
    schrijf("vahoegje_avondroze", *F.lees("rijdier_vahoegje_avondroze"), kader=(6, 4))


if __name__ == "__main__":
    maak()
