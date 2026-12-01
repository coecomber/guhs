"""
Zone 8 Het Ridderrijk, slice wezens (Java: feature/vadsrijk/zone8/wezens): 10 creatures, gear, 5 pets and the models of the leaders
and the Orde van de Mol.

  * The creature models are the APPROVED concept models (renders-ridders/wezens/_bron/modellen, sheets blad5/6/7/8/9/12/13/14): read,
    cleaned (no invisible faces), packed (every face once, plain faces as one small patch) and written as GeckoLib models under
    geckolib/models/entity/vadsrijk/zone8/{wezens,npc}. The concept folder lies OUTSIDE the repo: without it the models and
    textures in src/main/resources stay as they are (only animations, icons and texts are made again).
  * Das-knechten: the armour is on its own bones (p_*); in the happy model (the flight) it falls off and shows striped long
    underwear, the closed helmet stays on (nobody may see a Mika before the finale). Animals and the Harnasje: two models with the same bones (<naam> grey, <naam>_blij), switched at the plof.
  * Own animations per creature; NPC looks use the guh's bone and animation names (animation.guh.*), so everything an NPC guh does
    has an animation.
  * Gear icons, worn looks, texts (Dutch, en_us the same Dutch).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z8wezens.py
"""
import copy
import json
import math
import os
import sys

import numpy as np
from PIL import Image

try:
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_t_z4wezens as z4
    from features.vadsrijk_economie import Doek, zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kruisboog
    from features.vadsrijk_z3_systemen import knots
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_t_z4wezens as z4
    from features.vadsrijk_economie import Doek, zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kruisboog
    from features.vadsrijk_z3_systemen import knots

from vadsrijk import geckodraai   # concept models turn X*Y*Z, GeckoLib Z*Y*X: once, in pak()

kf, anim, anim_bestand = vw.kf, vw.anim, vw.anim_bestand
SUB = "vadsrijk/zone8/wezens"
NSUB = "vadsrijk/zone8/npc"
D = 4   # texture pixels per model pixel
CONCEPT = os.environ.get("GUHS_Z8_MODELLEN") or os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..",
                                                                             "renders-ridders", "wezens", "_bron", "modellen"))


# =====================================================================================================================
# concept model -> packed GeckoLib model
# =====================================================================================================================
def lees(naam):
    with open(os.path.join(CONCEPT, naam + ".geo.json"), encoding="utf-8") as f:
        g = json.load(f)["minecraft:geometry"][0]
    tex = np.asarray(Image.open(os.path.join(CONCEPT, naam + ".png")).convert("RGBA")).copy()
    bones = []
    for b in g["bones"]:
        nb = {"name": b["name"], "pivot": [round(float(v), 3) for v in b["pivot"]]}
        if b.get("parent"):
            nb["parent"] = b["parent"]
        if b.get("rotation"):
            nb["rotation"] = [round(float(v), 3) for v in b["rotation"]]
        nb["cubes"] = []
        for c in b.get("cubes", []):
            o, s = list(c["origin"]), list(c["size"])
            for i in range(3):                        # (a negative size turns the box inside out)
                if s[i] < 0:
                    o[i], s[i] = o[i] + s[i], -s[i]
            vl = {}
            for face, u in c["uv"].items():
                x, y = u["uv"][0] * D, u["uv"][1] * D
                w, h = u["uv_size"][0] * D, u["uv_size"][1] * D
                x0, x1 = sorted((int(round(x)), int(round(x + w))))
                y0, y1 = sorted((int(round(y)), int(round(y + h))))
                crop = tex[y0:max(y0 + 1, y1), x0:max(x0 + 1, x1)].copy()
                if not crop.size or crop[..., 3].max() == 0:
                    continue
                if w < 0:
                    crop = crop[:, ::-1]
                if h < 0:
                    crop = crop[::-1]
                vl[face] = crop
            nc = {"origin": [round(v, 3) for v in o], "size": [round(v, 3) for v in s], "vlak": vl}
            if c.get("inflate"):
                nc["inflate"] = c["inflate"]
            if c.get("rotation") and any(abs(v) > 1e-6 for v in c["rotation"]):
                nc["rotation"] = [round(v, 3) for v in c["rotation"]]
                nc["pivot"] = [round(v, 3) for v in c["pivot"]]
            nb["cubes"].append(nc)
        bones.append(nb)
    return {"naam": naam, "bones": bones}


def bot(m, naam):
    for b in m["bones"]:
        if b["name"] == naam:
            return b
    return None


def kubussen(m):
    return sum(len(b["cubes"]) for b in m["bones"])


def kleur(c):
    """The mean colour of a cube."""
    p = np.concatenate([v.reshape(-1, 4) for v in c["vlak"].values()])
    p = p[p[:, 3] > 0]
    return p[:, :3].mean(0) if len(p) else np.zeros(3)


def roze(c):
    """Mika pink (body, hands, tail tip), not the grey plates, the black gloves, the wood or the red eyes."""
    r, g, b = kleur(c)
    return r > 120 and r - g > 35 and b - g > 14


def doos(bone, o, s, k):
    """A plain box with a little grain."""
    rng = np.random.default_rng(int(sum(abs(v) for v in o) * 10) + 3)
    dims = {"north": (s[0], s[1]), "south": (s[0], s[1]), "east": (s[2], s[1]), "west": (s[2], s[1]), "up": (s[0], s[2]), "down": (s[0], s[2])}
    vl = {}
    for f, (w, h) in dims.items():
        a = np.zeros((max(1, round(h * D)), max(1, round(w * D)), 4), np.uint8)
        a[..., :3] = np.clip(np.array(k) * {"up": 1.06, "down": .82}.get(f, 1) + rng.normal(0, 4, a.shape[:2] + (1,)), 0, 255)
        a[..., 3] = 255
        vl[f] = a
    bone["cubes"].append({"origin": list(o), "size": list(s), "vlak": vl})


def pak(m):
    """Packs every face into one texture: same picture once, an even face as a 4x4 patch. Returns (geo json, image)."""
    stukken, sleutels = [], {}
    for b in m["bones"]:
        for c in b["cubes"]:
            for face, a in c["vlak"].items():
                k = (a.shape, a.tobytes())
                if k not in sleutels:
                    sleutels[k] = len(stukken)
                    stukken.append(a)
                c.setdefault("stuk", {})[face] = sleutels[k]
    orde = sorted(range(len(stukken)), key=lambda i: (-stukken[i].shape[0], -stukken[i].shape[1]))
    opp = sum(a.shape[0] * a.shape[1] for a in stukken)
    beste = None
    breedst = max(a.shape[1] for a in stukken)
    for W in (64, 128, 192, 256, 320, 384, 512, 640, 768):
        if W < breedst or W * W < opp * .5:
            continue
        # skyline packing
        hoogte = np.zeros(W, int)
        plek = {}
        for i in orde:
            h, w = stukken[i].shape[:2]
            bx, by = 0, 10 ** 9
            kol = np.lib.stride_tricks.sliding_window_view(hoogte, w).max(1)
            bx = int(np.argmin(kol))
            by = int(kol[bx])
            plek[i] = (bx, by)
            hoogte[bx:bx + w] = by + h
        H = int(math.ceil(hoogte.max() / 8) * 8)
        score = W * H + abs(W - H) * 4
        if beste is None or score < beste[0]:
            beste = (score, W, H, plek)
    _, W, H, plek = beste
    img = np.zeros((H, W, 4), np.uint8)
    for i, (x, y) in plek.items():
        a = stukken[i]
        img[y:y + a.shape[0], x:x + a.shape[1]] = a
    bones = []
    laag, hoog, breed = 0, 16, 16
    for b in m["bones"]:
        nb = {"name": b["name"], "pivot": b["pivot"]}
        for k in ("parent", "rotation"):
            if b.get(k):
                nb[k] = b[k]
        cs = []
        for c in b["cubes"]:
            uv = {}
            for face, i in c["stuk"].items():
                x, y = plek[i]
                h, w = stukken[i].shape[:2]
                uv[face] = {"uv": [x / D, y / D], "uv_size": [w / D, h / D]}
            nc = {"origin": c["origin"], "size": c["size"], "uv": uv}
            for k in ("inflate", "rotation", "pivot"):
                if k in c:
                    nc[k] = c[k]
            cs.append(nc)
            hoog = max(hoog, c["origin"][1] + c["size"][1])
            breed = max(breed, abs(c["origin"][0]) * 2, abs(c["origin"][2]) * 2)
        if cs:
            nb["cubes"] = cs
        bones.append(nb)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.guhs_z8_" + m["uit"], "texture_width": W // D, "texture_height": H // D,
                        "visible_bounds_width": int(breed / 16 + 2), "visible_bounds_height": int(hoog / 16 + 2), "visible_bounds_offset": [0, 1, 0]},
        "bones": bones}]}
    geckodraai.geo(geo)
    return geo, Image.fromarray(img)


def _json(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")


def zuinig(img, n=250):
    """The same picture with a palette (the concept's fur grain does not compress): a quarter of the size, no visible difference."""
    a = np.asarray(img.convert("RGBA"))
    rgb = a[..., :3][a[..., 3] > 0]
    uniek, aantal = np.unique(rgb >> 2, axis=0, return_counts=True)   # (rare colours count too: the eyes are a few pixels)
    lijst = np.repeat((uniek << 2) + 2, np.ceil(aantal ** 0.4).astype(int), axis=0).astype(np.uint8)
    pal_img = Image.fromarray(lijst[None]).quantize(n, method=Image.MEDIANCUT, kmeans=2)
    q = img.convert("RGB").quantize(palette=pal_img, dither=Image.NONE)
    if a[..., 3].min() == 255:
        return q
    uit = np.dstack([np.asarray(q.convert("RGB")), a[..., 3]])
    uit[a[..., 3] == 0] = 0
    im = Image.fromarray(uit)
    if set(np.unique(a[..., 3]).tolist()) <= {0, 255}:         # one fully see-through palette entry
        idx = np.asarray(q).copy()
        pal = q.getpalette()[:n * 3]
        idx[a[..., 3] == 0] = n
        p = Image.fromarray(idx)
        p.putpalette(pal + [0] * (n * 3 - len(pal)) + [0, 0, 0])
        p.info["transparency"] = n
        return p
    return im


def _png(pad, img, n=250):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    p = zuinig(img, n)
    if "transparency" in p.info:
        p.save(pad, optimize=True, transparency=p.info["transparency"])
    else:
        p.save(pad, optimize=True)


def gloed_van(img, wie):
    """The glowing pixels of a texture (the rest black): red eyes of the knechten, the lilac eyes of the Harnasje, the little lantern."""
    a = np.asarray(img).astype(int)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    if wie == "knecht":
        m = (r > 225) & (g < 110) & (b < 100)
    elif wie == "harnas":
        m = (b > 190) & (r > 150) & (g < 190) & (r - g > 24) & (b - g > 24)
    else:
        m = (r > 240) & (g > 190) & (r - b > 36) & (b < 225)
    uit = np.zeros(a.shape, np.uint8)
    uit[..., 3] = 255
    uit[m] = np.asarray(img)[m]
    return Image.fromarray(uit)


# =====================================================================================================================
# the creatures
# =====================================================================================================================
def _kind(m, naam, ouder, pivot, rotation=None):
    b = {"name": naam, "parent": ouder, "pivot": list(pivot), "cubes": []}
    if rotation:
        b["rotation"] = rotation
    m["bones"].append(b)
    return b


ROOM, STREEP = (240, 232, 216), (186, 60, 66)


def streepjes(a, horizontaal=True):
    """Paints a face as striped long underwear (over whatever was there)."""
    h, w = a.shape[:2]
    rng = np.random.default_rng(h * 31 + w)
    as_ = np.arange(h)[:, None].repeat(w, 1) if horizontaal else np.arange(w)[None].repeat(h, 0)
    k = np.where(((as_ // 4) % 2 == 0)[..., None], np.array(ROOM), np.array(STREEP)).astype(float)
    a[..., :3] = np.clip(k + rng.normal(0, 4, (h, w, 1)), 0, 255)
    a[..., 3] = 255


def ondergoed(m):
    """Nothing pink is left in this model: every pink box becomes striped underwear (no reveal before the finale)."""
    for b in m["bones"]:
        for c in b["cubes"]:
            if roze(c):
                for a in c["vlak"].values():
                    streepjes(a)


def m_knecht(bron, uit, blij=False):
    """
    A Das-knecht: every grey/black/wooden box sits on a p_<bone> bone. Nothing pink, no bare face and no tail, also in armour (the
    reveal is the finale): a closed helmet, striped sleeves and leggings. The happy model (the flight) has the same bones: the plates
    fall off, under them he wears the rest of his striped underwear, and the far too big helmet stays on.
    """
    m = lees(bron)
    m["uit"] = uit + ("_blij" if blij else "")
    for b in list(m["bones"]):
        if not b["cubes"] or b["name"] in ("helm", "schild", "boog", "trom") or b["name"].startswith("leg_"):
            continue                                   # (he runs off in his boots)
        hard = [c for c in b["cubes"] if not roze(c)]
        if hard:
            mid = np.mean([[c["origin"][i] + c["size"][i] / 2 for i in range(3)] for c in hard], 0)
            pb = _kind(m, "p_" + b["name"], b["name"], [round(float(v), 2) for v in mid])
            pb["cubes"] = hard
            b["cubes"] = [c for c in b["cubes"] if roze(c)]
    if bron == "das_knecht_piekenier":                 # the pike on its own bone, turning in his hand
        pr = bot(m, "p_arm_r")
        pk = _kind(m, "p_piek", "arm_r", (-9.6, 9.6, -4))
        pk["cubes"] = [c for c in pr["cubes"] if c["origin"][2] < -4 and c["size"][0] < 2]
        pr["cubes"] = [c for c in pr["cubes"] if not (c["origin"][2] < -4 and c["size"][0] < 2)]
    lijf = bot(m, "body")                              # (the thin bare tail goes)
    lijf["cubes"] = [c for c in lijf["cubes"] if not (c["size"][0] <= 2.4 and c["origin"][2] > 2)]
    if bron == "das_knecht_schilddrager":              # (his helmet is part of the head: a bone of its own in both models)
        _kind(m, "helm", "hoofd", (0, 9, -4))
    roos = (222, 156, 179)
    if not blij:
        pass
    elif bron == "das_knecht_schilddrager":
        doos(bot(m, "body"), (-4.6, 2.4, 2.2), (9.2, 6.6, 11.2), roos)
    else:
        doos(bot(m, "body"), (-3.4, 14.8, -2.6), (6.8, 6.4, 5.2), roos)
        for q in ("l", "r"):
            x = 8.2 if q == "l" else -11
            doos(bot(m, "arm_" + q), (x, 17, -1.4), (2.8, 3, 2.8), roos)
            doos(bot(m, "arm_" + q), (x + .1, 9.4, -1.3), (2.6, 2.4, 2.6), roos)
    dicht = [c for c in bot(lees("das_knecht_piekenier"), "helm")["cubes"]]
    if bron in ("das_knecht_plopboog", "das_knecht_schilddrager"):
        laag = -18.4 if bron == "das_knecht_schilddrager" else 0
        bot(m, "hoofd")["cubes"] = [c for c in bot(m, "hoofd")["cubes"] if c["size"][0] < 5]   # (the bare face goes)
        if bot(m, "p_hoofd"):
            bot(m, "p_hoofd")["cubes"] = []
        h = bot(m, "helm")                             # (the Plopboogschutter keeps wearing his back to front)
        h["pivot"] = [0, 30 + laag, 0]
        h["cubes"] = []
        for c in dicht:
            c = copy.deepcopy(c)
            for k in ("origin", "pivot"):
                if k in c:
                    c[k] = [c[k][0], round(c[k][1] + laag, 3), c[k][2] + (-3 if laag else 0)]
            h["cubes"].append(c)
    ondergoed(m)
    return m


def m_gewoon(bron, uit):
    m = lees(bron)
    m["uit"] = uit
    return m


def m_stekelvark(bron, uit, blij):
    """The concept has 100-107 boxes; every fourth quill goes (rows stay full), so it stays well under 100."""
    m = m_gewoon(bron, uit)
    b = bot(m, "body")
    cs = b["cubes"]
    houd, i, n = cs[:8], 8, 0
    for r in range(5):
        k = 5 if r % 2 == 0 else 6
        for j in range(k):
            groep = cs[i:i + 2]
            i += 2
            if blij and (j + r * 2) % 3 == 0:
                groep = groep + cs[i:i + 1]
                i += 1
            if not (n % 4 == 2):
                houd += groep
            n += 1
    houd += cs[i:]
    b["cubes"] = houd
    return m


WEZENS = {
    # name: (normal model, happy model or None)
    "piekenier": (lambda: m_knecht("das_knecht_piekenier", "piekenier"), lambda: m_knecht("das_knecht_piekenier", "piekenier", True)),
    "schilddrager": (lambda: m_knecht("das_knecht_schilddrager", "schilddrager"), lambda: m_knecht("das_knecht_schilddrager", "schilddrager", True)),
    "plopschutter": (lambda: m_knecht("das_knecht_plopboog", "plopschutter"), lambda: m_knecht("das_knecht_plopboog", "plopschutter", True)),
    "trommelaar": (lambda: m_knecht("das_knecht_trommelaar", "trommelaar"), lambda: m_knecht("das_knecht_trommelaar", "trommelaar", True)),
    "bokje": (lambda: m_gewoon("bokkig_bokje_ontvadst", "bokje"), lambda: m_gewoon("bokkig_bokje_blij", "bokje_blij")),
    "stekelvark": (lambda: m_stekelvark("nurks_stekelvark_ontvadst", "stekelvark", False),
                   lambda: m_stekelvark("nurks_stekelvark_blij", "stekelvark_blij", True)),
    "everzwijn": (lambda: m_gewoon("knorrig_everzwijn_ontvadst", "everzwijn"), lambda: m_gewoon("knorrig_everzwijn_blij", "everzwijn_blij")),
    "meeuw": (lambda: m_gewoon("boze_meeuw_ontvadst", "meeuw"), lambda: m_gewoon("boze_meeuw_blij", "meeuw_blij")),
    "mol": (lambda: m_gewoon("mokkende_mol_ontvadst", "mol"), lambda: m_gewoon("mokkende_mol_blij", "mol_blij")),
    "harnasje": (lambda: m_gewoon("betoverd_harnasje_ontvadst", "harnasje"), lambda: m_gewoon("betoverd_harnasje_blij", "harnasje_blij")),
}
KNECHTEN = ("piekenier", "schilddrager", "plopschutter", "trommelaar")
PETS = {"schildknaapje": "pet_schildknaapje", "zwaankuiken": "pet_zwaankuiken", "berenwelpje": "pet_berenwelpje",
        "hertenkalfje": "pet_hertenkalfje", "dassenjong": "pet_dassenjong"}
NPCS = {"bram": "hertog_bolle_bram", "odette": "hertogin_odette", "loof": "heer_loof", "graafgraaf": "orde_mol_grootmeester",
        "rechtdoor": "orde_mol_heer_tast", "kluit": "orde_mol_vrouwe_bots", "donker": "orde_mol_hofnar",
        "brie": "brie_masker_a", "brie_na": "brie_ontmaskerd_a", "streng": "sergeant_streng_b", "streng_na": "sergeant_streng_b", "elf": "das_knecht_piekenier"}


# =====================================================================================================================
# animations (rotations are added to the bone's own pose; +x = front down / a hanging limb backwards)
# =====================================================================================================================
def R(*p):
    return {"rotation": kf(p)}


def P(*p):
    return {"position": kf(p)}


def S(*p):
    return {"scale": kf(p)}


def RP(r, p):
    return {"rotation": kf(r), "position": kf(p)}


def zwaai(a, t, as_=0, f=1):
    v = lambda s: tuple(s if j == as_ else 0 for j in range(3))
    return R((0, v(a * f)), (t / 2, v(-a * f)), (t, v(a * f)))


def op(h, t):
    return P((0, (0, 0, 0)), (t / 2, (0, h, 0)), (t, (0, 0, 0)))


def eens(t, bones):
    return anim(t, bones, False)


def _heen(t, a, piek, as_=0):
    v = lambda s: tuple(s if j == as_ else 0 for j in range(3))
    return R((0, v(0)), (t * piek, v(a)), (t, v(0)))


def poten(a, t):
    return {"leg_fl": zwaai(a, t), "leg_br": zwaai(a, t), "leg_fr": zwaai(-a, t), "leg_bl": zwaai(-a, t)}


def a_vier(t_loop=0.7, staart=True, hoofd="hoofd"):
    """A four-legged animal: idle / loop / aanval / ram / uithaal / speciaal / blij."""
    st = {"tail": R((0, (0, 18, 0)), (0.3, (0, -18, 0)), (0.6, (0, 18, 0)))} if staart else {}
    stil = {"tail": R((0, (0, 5, 0)), (1.3, (0, -5, 0)), (2.6, (0, 5, 0)))} if staart else {}
    return {
        "idle": anim(2.6, {"body": op(0.25, 2.6), hoofd: R((0, (0, 0, 0)), (0.9, (4, 5, 0)), (1.7, (2, -6, 0)), (2.6, (0, 0, 0))), **stil}),
        "loop": anim(t_loop, {**poten(26, t_loop), "body": RP([(0, (0, 0, -1.5)), (t_loop / 2, (0, 0, 1.5)), (t_loop, (0, 0, -1.5))],
                                                          [(0, (0, 0, 0)), (t_loop / 4, (0, 0.7, 0)), (t_loop / 2, (0, 0, 0)), (t_loop * .75, (0, 0.7, 0)), (t_loop, (0, 0, 0))]),
                              hoofd: zwaai(3, t_loop)}),
        "aanval": eens(0.5, {"body": RP([(0, (0, 0, 0)), (0.15, (-8, 0, 0)), (0.28, (10, 0, 0)), (0.5, (0, 0, 0))],
                                        [(0, (0, 0, 0)), (0.15, (0, 0, 2)), (0.28, (0, 0, -4)), (0.5, (0, 0, 0))]),
                             hoofd: R((0, (0, 0, 0)), (0.15, (-18, 0, 0)), (0.28, (30, 0, 0)), (0.5, (0, 0, 0)))}),
        "ram": eens(0.9, {"body": RP([(0, (0, 0, 0)), (0.2, (6, 0, 0)), (0.7, (6, 0, 0)), (0.9, (0, 0, 0))], [(0, (0, 0, 0)), (0.2, (0, 0, -3)), (0.7, (0, 0, -3)), (0.9, (0, 0, 0))]),
                          hoofd: R((0, (0, 0, 0)), (0.2, (32, 0, 0)), (0.7, (32, 0, 0)), (0.9, (0, 0, 0))),
                          **{k: R((0, (0, 0, 0)), (0.15, (f * 34, 0, 0)), (0.3, (-f * 34, 0, 0)), (0.45, (f * 34, 0, 0)), (0.6, (-f * 34, 0, 0)), (0.9, (0, 0, 0)))
                             for k, f in (("leg_fl", 1), ("leg_br", 1), ("leg_fr", -1), ("leg_bl", -1))}}),
        "speciaal": eens(0.8, {"root": P((0, (0, 0, 0)), (0.2, (0, -0.6, 0)), (0.4, (0, 3, 0)), (0.6, (0, 0, 0)), (0.8, (0, 0, 0))),
                               "body": {"rotation": kf([(0, (0, 0, 0)), (0.4, (0, 0, 0)), (0.5, (0, 10, 0)), (0.6, (0, -10, 0)), (0.8, (0, 0, 0))]),
                                        "scale": kf([(0, (1, 1, 1)), (0.2, (0.94, 0.94, 0.94)), (0.45, (1.12, 1.12, 1.12)), (0.8, (1, 1, 1))])}}),
        "spuug": eens(0.6, {hoofd: R((0, (0, 0, 0)), (0.2, (28, 0, 0)), (0.32, (-24, 0, 0)), (0.6, (0, 0, 0))),
                            "body": R((0, (0, 0, 0)), (0.2, (5, 0, 0)), (0.32, (-7, 0, 0)), (0.6, (0, 0, 0)))}),
        "blij": anim(0.6, {"root": P((0, (0, 0, 0)), (0.15, (0, 2.4, 0)), (0.3, (0, 0, 0)), (0.45, (0, 2.4, 0)), (0.6, (0, 0, 0))),
                           hoofd: R((0, (-6, 8, 6)), (0.3, (-6, -8, -6)), (0.6, (-6, 8, 6))), **poten(22, 0.6), **st}),
    }


def a_meeuw():
    vl = lambda a, t, n: {"vleugel_l": R(*[(i * t / n, (0, 0, -a if i % 2 else 0)) for i in range(n + 1)]),
                          "vleugel_r": R(*[(i * t / n, (0, 0, a if i % 2 else 0)) for i in range(n + 1)])}
    return {
        "idle": anim(2.8, {"body": op(0.3, 2.8), "hoofd": R((0, (0, 0, 0)), (0.5, (0, 24, 4)), (1.2, (0, 24, 4)), (1.5, (8, -20, -4)), (2.2, (8, -20, -4)), (2.8, (0, 0, 0))),
                           "tail": zwaai(4, 2.8)}),
        "loop": anim(0.5, {"poot_l": zwaai(34, 0.5), "poot_r": zwaai(-34, 0.5), "body": RP([(0, (0, 0, -5)), (0.25, (0, 0, 5)), (0.5, (0, 0, -5))],
                                                                                          [(0, (0, 0, 0)), (0.125, (0, 0.8, 0)), (0.25, (0, 0, 0)), (0.375, (0, 0.8, 0)), (0.5, (0, 0, 0))]),
                           "hoofd": P((0, (0, 0, 0)), (0.125, (0, 0, -1.2)), (0.25, (0, 0, 0)), (0.375, (0, 0, -1.2)), (0.5, (0, 0, 0)))}),
        "aanval": eens(0.45, {"hoofd": R((0, (0, 0, 0)), (0.12, (-20, 0, 0)), (0.22, (36, 0, 0)), (0.45, (0, 0, 0))), "body": _heen(0.45, 10, 0.5)}),
        "stuiter": eens(0.8, {"root": RP([(0, (0, 0, 0)), (0.2, (-16, 0, 0)), (0.45, (28, 0, 0)), (0.8, (0, 0, 0))],
                                         [(0, (0, 0, 0)), (0.2, (0, 8, 0)), (0.45, (0, 4, 0)), (0.8, (0, 0, 0))]), **vl(70, 0.8, 8)}),
        "puf": eens(0.8, {"hoofd": R((0, (0, 0, 0)), (0.15, (-30, 0, 0)), (0.3, (-26, 8, 0)), (0.45, (-30, -8, 0)), (0.65, (-26, 0, 0)), (0.8, (0, 0, 0))), **vl(46, 0.8, 8)}),
        "blij": anim(0.8, {"root": P((0, (0, 0, 0)), (0.2, (0, 3, 0)), (0.4, (0, 0, 0)), (0.6, (0, 3, 0)), (0.8, (0, 0, 0))), **vl(60, 0.8, 8),
                           "hoofd": R((0, (0, 0, 8)), (0.4, (0, 0, -8)), (0.8, (0, 0, 8)))}),
    }


def a_mol():
    return {
        "idle": anim(3.0, {"body": op(0.3, 3.0), "hoofd": R((0, (0, 0, 0)), (0.7, (4, -9, 0)), (1.3, (4, -9, 0)), (1.6, (0, 6, 3)), (2.3, (0, 6, 3)), (3.0, (0, 0, 0)))}),
        "loop": anim(0.6, {"root": RP([(0, (0, 0, -3)), (0.3, (0, 0, 3)), (0.6, (0, 0, -3))], [(0, (0, 0, 0)), (0.15, (0, 0.8, 0)), (0.3, (0, 0, 0)), (0.45, (0, 0.8, 0)), (0.6, (0, 0, 0))]),
                           "arm_l": zwaai(30, 0.6), "arm_r": zwaai(-30, 0.6)}),
        "aanval": eens(0.5, {"body": R((0, (0, 0, 0)), (0.15, (-10, 0, 0)), (0.28, (16, 0, 0)), (0.5, (0, 0, 0))),
                             "arm_l": R((0, (0, 0, 0)), (0.15, (-70, 0, 0)), (0.28, (20, 0, 0)), (0.5, (0, 0, 0))),
                             "arm_r": R((0, (0, 0, 0)), (0.15, (-70, 0, 0)), (0.28, (20, 0, 0)), (0.5, (0, 0, 0)))}),
        "onder": anim(0.6, {"body": P((0, (0, -27, 0)), (0.6, (0, -27, 0))), "root": RP([(0, (0, 0, -3)), (0.3, (0, 0, 3)), (0.6, (0, 0, -3))],
                                                                                    [(0, (0, -2, 0)), (0.3, (0, -1, 0)), (0.6, (0, -2, 0))])}),
        "speciaal": eens(0.6, {"body": P((0, (0, -27, 0)), (0.18, (0, 5, 0)), (0.36, (0, 0, 0)), (0.6, (0, 0, 0))),
                               "arm_l": R((0, (-60, 0, 0)), (0.3, (-60, 0, 0)), (0.6, (0, 0, 0))), "arm_r": R((0, (-60, 0, 0)), (0.3, (-60, 0, 0)), (0.6, (0, 0, 0)))}),
        "blij": anim(0.8, {"body": RP([(0, (0, 0, 6)), (0.4, (0, 0, -6)), (0.8, (0, 0, 6))], [(0, (0, 0, 0)), (0.2, (0, 2.5, 0)), (0.4, (0, 0, 0)), (0.6, (0, 2.5, 0)), (0.8, (0, 0, 0))]),
                           "arm_l": zwaai(16, 0.4, 2), "arm_r": zwaai(-16, 0.4, 2), "hoofd": zwaai(6, 0.8, 1)}),
    }


def a_harnas():
    return {
        "idle": anim(2.4, {"body": op(0.8, 2.4), "helm": RP([(0, (0, 0, 0)), (1.2, (0, 8, 0)), (2.4, (0, 0, 0))], [(0, (0, 0, 0)), (0.8, (0, 0.8, 0)), (1.6, (0, -0.3, 0)), (2.4, (0, 0, 0))]),
                           "hand_l": op(-0.9, 2.4), "hand_r": op(0.9, 2.4)}),
        "loop": anim(0.7, {"laars_l": RP([(0, (20, 0, 0)), (0.35, (-20, 0, 0)), (0.7, (20, 0, 0))], [(0, (0, 0, 2)), (0.35, (0, 0, -3)), (0.52, (0, 1.6, 0)), (0.7, (0, 0, 2))]),
                           "laars_r": RP([(0, (-20, 0, 0)), (0.35, (20, 0, 0)), (0.7, (-20, 0, 0))], [(0, (0, 0, -3)), (0.17, (0, 1.6, 0)), (0.35, (0, 0, 2)), (0.7, (0, 0, -3))]),
                           "body": RP([(0, (0, -4, 0)), (0.35, (0, 4, 0)), (0.7, (0, -4, 0))], [(0, (0, 0, 0)), (0.17, (0, 0.8, 0)), (0.35, (0, 0, 0)), (0.52, (0, 0.8, 0)), (0.7, (0, 0, 0))]),
                           "helm": zwaai(5, 0.7, 2), "hand_l": zwaai(-18, 0.7), "hand_r": zwaai(18, 0.7)}),
        "aanval": eens(0.5, {"hand_r": RP([(0, (0, 0, 0)), (0.16, (-60, 0, 0)), (0.28, (20, 0, 0)), (0.5, (0, 0, 0))], [(0, (0, 0, 0)), (0.16, (0, 8, 2)), (0.28, (0, 1, -9)), (0.5, (0, 0, 0))]),
                             "body": R((0, (0, 0, 0)), (0.16, (0, 14, 0)), (0.28, (6, -12, 0)), (0.5, (0, 0, 0)))}),
        "uithaal": eens(0.7, {"body": R((0, (0, 0, 0)), (0.2, (0, 60, 0)), (0.42, (0, -70, 0)), (0.7, (0, 0, 0))),
                              "hand_r": P((0, (0, 0, 0)), (0.2, (-3, 4, 0)), (0.42, (-4, 2, -8)), (0.7, (0, 0, 0))),
                              "hand_l": P((0, (0, 0, 0)), (0.2, (3, 4, 0)), (0.42, (4, 2, -8)), (0.7, (0, 0, 0)))}),
        "speciaal": eens(1.4, {"body": R((0, (0, 0, 0)), (0.3, (36, 0, 0)), (1.0, (36, 0, 0)), (1.4, (0, 0, 0))),      # "na u": a bow
                               "helm": R((0, (0, 0, 0)), (0.3, (24, 0, 0)), (1.0, (24, 0, 0)), (1.4, (0, 0, 0))),
                               "hand_r": P((0, (0, 0, 0)), (0.3, (6, 2, -5)), (1.0, (6, 2, -5)), (1.4, (0, 0, 0)))}),
        "blij": anim(1.0, {"body": RP([(0, (0, 0, 5)), (0.5, (0, 0, -5)), (1.0, (0, 0, 5))], [(0, (0, 0, 0)), (0.25, (0, 3, 0)), (0.5, (0, 0, 0)), (0.75, (0, 3, 0)), (1.0, (0, 0, 0))]),
                           "helm": P((0, (0, 0, 0)), (0.25, (0, 3, 0)), (0.5, (0, 0, 0)), (0.75, (0, 3, 0)), (1.0, (0, 0, 0))),
                           "hand_l": zwaai(12, 0.5), "hand_r": zwaai(-12, 0.5)}),
    }


def _af(naar, draai, t=0.75):
    """A piece of armour that pops off, tumbles down and is gone."""
    return {"position": kf([(0, (0, 0, 0)), (0.15, (naar[0] * .3, 5, naar[2] * .3)), (t, naar), (4.5, naar)]),
            "rotation": kf([(0, (0, 0, 0)), (t, draai), (4.5, draai)]),
            "scale": kf([(0, (1, 1, 1)), (t, (1, 1, 1)), (t + .15, (0, 0, 0)), (4.5, (0, 0, 0))])}


def _ren(t0, t1, a, per, f=1):
    uit, t, i = [(0, (0, 0, 0)), (t0, (0, 0, 0))], t0 + per / 2, 0
    while t < t1:
        uit.append((round(t, 3), (a * f * (1 if i % 2 == 0 else -1), 0, 0)))
        t += per / 2
        i += 1
    return R(*uit)


def blinde_helm():
    """The far too big helmet stays on: it jumps up, sinks over his shoulders, wobbles and turns (he runs blind)."""
    rot, pos, t, i = [(0, (0, 0, 0)), (0.2, (-14, 0, 0)), (0.45, (10, 0, 8))], [(0, (0, 0, 0)), (0.2, (0, 5, 0)), (0.45, (0, -2, 0))], 0.7, 0
    draai = [70, 20, -80, -150, -60, 40, 130, 60, -30, 20]
    while t < 4.4:
        rot.append((round(t, 3), (-6 if i % 2 else 6, draai[i % len(draai)], 9 if i % 2 else -9)))
        pos.append((round(t, 3), (0, -2 + (0.9 if i % 2 else 0), 0)))
        t += 0.3
        i += 1
    rot.append((4.5, (0, 0, 0)))
    pos.append((4.5, (0, -2, 0)))
    return {"rotation": kf(rot), "position": kf(pos)}


def a_mens(m, soort):
    """A knecht on two legs. "blij" is the flight: the plates pop off (not the helmet), then he runs blind with his arms in the air."""
    bones = {b["name"] for b in m["bones"]}
    vast = {"hoofd": R((0, (0, 0, 0)), (1.0, (2, 10, 0)), (1.8, (0, -10, 0)), (2.6, (0, 0, 0)))}
    if soort == "piekenier":     # the helmet sinks over his eyes; he pushes it up
        vast["helm"] = RP([(0, (0, 0, 0)), (1.2, (10, 0, 0)), (1.6, (10, 0, 0)), (1.8, (0, 0, 0)), (2.6, (0, 0, 0))],
                          [(0, (0, 0, 0)), (1.2, (0, -2, 0)), (1.6, (0, -2, 0)), (1.8, (0, 0.6, 0)), (2.6, (0, 0, 0))])
    arm = soort in ("piekenier",)
    loop = {"leg_l": zwaai(30, 0.6), "leg_r": zwaai(-30, 0.6), "body": RP([(0, (3, 0, -3)), (0.3, (3, 0, 3)), (0.6, (3, 0, -3))],
                                                                       [(0, (0, 0, 0)), (0.15, (0, 0.9, 0)), (0.3, (0, 0, 0)), (0.45, (0, 0.9, 0)), (0.6, (0, 0, 0))]),
            "helm": R((0, (0, 0, 4)), (0.3, (0, 0, -4)), (0.6, (0, 0, 4)))}
    if soort == "plopschutter":
        loop["arm_l"], loop["arm_r"] = zwaai(-8, 0.6), zwaai(8, 0.6)
    else:
        loop["arm_l"] = zwaai(-26, 0.6)
        if not arm:
            loop["arm_r"] = zwaai(26, 0.6)
    idle = {"body": op(0.3, 2.6), **vast}
    if soort == "plopschutter":   # the crossbow floats in front of him: his arms reach for it
        hou = {"arm_l": R((0, (-62, 0, 22)), (2.6, (-62, 0, 22))), "arm_r": R((0, (-62, 0, -22)), (2.6, (-62, 0, -22)))}
        idle.update(hou)
        loop["arm_l"] = R((0, (-60, 0, 22)), (0.3, (-66, 0, 22)), (0.6, (-60, 0, 22)))
        loop["arm_r"] = R((0, (-66, 0, -22)), (0.3, (-60, 0, -22)), (0.6, (-66, 0, -22)))
    if soort == "trommelaar":
        sl = lambda f: R(*[(i * 0.2, (-46 if (i + f) % 2 else -62, 0, 0)) for i in range(14)])
        idle["arm_l"], idle["arm_r"] = sl(0), sl(1)
        idle = {k: v for k, v in idle.items()}
    an = {"idle": anim(2.6, idle), "loop": anim(0.6, loop)}
    if soort == "piekenier":
        an["aanval"] = eens(0.6, {"arm_r": R((0, (0, 0, 0)), (0.2, (34, 0, 0)), (0.32, (-26, 0, 0)), (0.6, (0, 0, 0))),
                                  "p_piek": RP([(0, (0, 0, 0)), (0.12, (70, 0, 0)), (0.2, (54, 0, 0)), (0.32, (112, 0, 0)), (0.6, (0, 0, 0))],
                                               [(0, (0, 0, 0)), (0.2, (0, 0, 3)), (0.32, (0, 0, -8)), (0.6, (0, 0, 0))]),
                                  "body": R((0, (0, 0, 0)), (0.2, (-6, -14, 0)), (0.32, (10, 12, 0)), (0.6, (0, 0, 0)))})
        an["uithaal"] = eens(0.9, {"arm_r": R((0, (0, 0, 0)), (0.12, (-30, 0, 0)), (0.6, (-30, 0, 0)), (0.9, (0, 0, 0))),
                                   "p_piek": RP([(0, (0, 0, 0)), (0.12, (106, 0, 0)), (0.6, (106, 0, 0)), (0.9, (0, 0, 0))], [(0, (0, 0, 0)), (0.12, (0, 0, -14)), (0.6, (0, 0, -14)), (0.9, (0, 0, 0))]),
                                   "body": R((0, (0, 0, 0)), (0.12, (14, 10, 0)), (0.6, (14, 10, 0)), (0.9, (0, 0, 0))),
                                   "helm": R((0, (0, 0, 0)), (0.15, (24, 0, 0)), (0.6, (24, 0, 0)), (0.9, (0, 0, 0)))})
    elif soort == "plopschutter":
        an["aanval"] = eens(0.5, {"boog": RP([(0, (0, 0, 0)), (0.2, (0, 24, 0)), (0.32, (0, -24, 0)), (0.5, (0, 0, 0))], [(0, (0, 0, 0)), (0.3, (0, 0, -4)), (0.5, (0, 0, 0))]),
                                  "body": _heen(0.5, 10, 0.5)})
        an["spuug"] = eens(0.7, {"boog": P((0, (0, 0, 0)), (0.08, (0, 0.6, 6)), (0.3, (0, 0, 3)), (0.7, (0, 0, 0))), "body": R((0, (0, 0, 0)), (0.08, (-12, 0, 0)), (0.4, (0, 0, 0)), (0.7, (0, 0, 0))),
                                 "helm": R((0, (0, 0, 0)), (0.1, (0, 80, 0)), (0.5, (0, 320, 0)), (0.7, (0, 360, 0)))})
    else:
        sla = lambda f: R((0, (-50, 0, 0)), (0.1 + f, (-100, 0, 0)), (0.2 + f, (-40, 0, 0)), (0.5, (0, 0, 0)))
        an["aanval"] = eens(0.5, {"arm_l": sla(0.0), "arm_r": sla(0.1), "body": _heen(0.5, 8, 0.5)})
        rof = lambda f: R(*([(0, (-60, 0, 0))] + [(0.1 + i * 0.1, (-90 if (i + f) % 2 else -42, 0, 0)) for i in range(9)] + [(1.1, (0, 0, 0))]))
        an["speciaal"] = eens(1.1, {"arm_l": rof(0), "arm_r": rof(1), "trom": S((0, (1, 1, 1)), (0.2, (1.1, 0.92, 1.1)), (0.4, (1, 1, 1)), (0.6, (1.1, 0.92, 1.1)), (1.1, (1, 1, 1))),
                                    "helm": R((0, (0, 0, 0)), (0.25, (-12, 0, 0)), (0.5, (8, 0, 0)), (0.75, (-12, 0, 0)), (1.1, (0, 0, 0)))})
    vlucht = {"leg_l": _ren(0.7, 4.5, 48, 0.36), "leg_r": _ren(0.7, 4.5, 48, 0.36, -1),
              "body": R((0, (0, 0, 0)), (0.3, (-8, 0, 0)), (0.7, (0, 0, 0)), (0.9, (14, 0, 0)), (4.5, (14, 0, 0))),
              "hoofd": R((0, (0, 0, 0)), (0.3, (-14, 0, 0)), (0.9, (-8, 0, 0)), (4.5, (-8, 0, 0)))}
    for q, s in (("l", 1), ("r", -1)):        # the arms slide in to the thin body and go up in the air
        hoog = [(0, (0, 0, 0)), (0.5, (0, 0, 0)), (0.8, (0, 0, -s * 150))]
        t = 0.95
        while t < 4.4:
            hoog.append((round(t, 3), (0, 0, -s * (165 if int(t / 0.15) % 2 else 135))))
            t += 0.15
        hoog.append((4.5, (0, 0, -s * 150)))
        vlucht["arm_" + q] = {"rotation": kf(hoog), "position": kf([(0, (0, 0, 0)), (0.5, (0, 0, 0)), (0.75, (-s * 4.4, 0, 0)), (4.5, (-s * 4.4, 0, 0))])}
    vlucht["helm"] = blinde_helm()
    vlucht["p_body"] = _af((0, -8, 8), (70, 0, 0))
    vlucht["p_arm_l"] = _af((8, -14, 2), (0, 0, 120))
    vlucht["p_arm_r"] = _af((-8, -14, 2), (0, 0, -120))
    vlucht["p_piek"] = _af((-6, -6, -8), (96, 0, 30))
    vlucht["p_hoofd"] = _af((0, 6, 10), (-140, 0, 0))
    vlucht["boog"] = _af((6, -10, -6), (60, 120, 0))
    vlucht["trom"] = _af((0, -8, -12), (-100, 0, 0))
    an["blij"] = anim(4.5, {k: v for k, v in vlucht.items() if k in bones})
    for a in an.values():
        a["bones"] = {k: v for k, v in a["bones"].items() if k in bones}
    return an


def a_schild(m):
    an = a_vier(0.6, False)
    bones = {b["name"] for b in m["bones"]}
    an["idle"] = anim(2.6, {"body": op(0.2, 2.6), "schild": R((0, (0, 0, 0)), (1.3, (3, 0, 2)), (2.6, (0, 0, 0))), "hoofd": R((0, (0, 0, 0)), (0.8, (6, 0, 0)), (1.4, (-4, 8, 0)), (2.6, (0, 0, 0)))})
    an["loop"]["bones"]["schild"] = zwaai(4, 0.6, 2)
    an["aanval"] = eens(0.5, {"schild": RP([(0, (0, 0, 0)), (0.15, (10, 0, 0)), (0.28, (-14, 0, 0)), (0.5, (0, 0, 0))], [(0, (0, 0, 0)), (0.15, (0, 0, 2)), (0.28, (0, 1, -6)), (0.5, (0, 0, 0))]),
                              "body": P((0, (0, 0, 0)), (0.15, (0, 0, 1)), (0.28, (0, 0, -3)), (0.5, (0, 0, 0)))})
    an["ram"] = eens(0.8, {"schild": RP([(0, (0, 0, 0)), (0.15, (16, 0, 0)), (0.3, (-10, 0, 0)), (0.8, (0, 0, 0))], [(0, (0, 0, 0)), (0.15, (0, 2, 3)), (0.3, (0, 2, -9)), (0.8, (0, 0, 0))]),
                           "body": RP([(0, (0, 0, 0)), (0.3, (8, 0, 0)), (0.8, (0, 0, 0))], [(0, (0, 0, 0)), (0.3, (0, 0, -4)), (0.8, (0, 0, 0))])})
    vl = {"leg_fl": _ren(0.6, 4.5, 46, 0.3), "leg_br": _ren(0.6, 4.5, 46, 0.3), "leg_fr": _ren(0.6, 4.5, 46, 0.3, -1), "leg_bl": _ren(0.6, 4.5, 46, 0.3, -1),
          "schild": _af((0, 2, -10), (80, 0, 0)), "p_body": _af((0, 4, 10), (-90, 0, 40)), "p_hoofd": _af((3, 10, 8), (-160, 0, 30)), "helm": blinde_helm(),
          "body": R((0, (0, 0, 0)), (0.3, (-8, 0, 0)), (0.8, (0, 0, 0)), (4.5, (0, 0, 0)))}
    an["blij"] = anim(4.5, {k: v for k, v in vl.items() if k in bones})
    for k in ("speciaal", "spuug"):
        an.pop(k)
    return an


def animaties(naam, m):
    if naam in ("bokje", "everzwijn"):
        return a_vier(0.7 if naam == "bokje" else 0.6)
    if naam == "stekelvark":
        return a_vier(0.55, False)
    if naam == "meeuw":
        return a_meeuw()
    if naam == "mol":
        return a_mol()
    if naam == "harnasje":
        return a_harnas()
    if naam == "schilddrager":
        return a_schild(m)
    return a_mens(m, naam)


NODIG = {"piekenier": ["uithaal"], "schilddrager": ["ram"], "plopschutter": ["spuug"], "trommelaar": ["speciaal"], "bokje": ["ram"], "stekelvark": ["speciaal"],
         "everzwijn": ["ram", "spuug"], "meeuw": ["stuiter", "puf"], "mol": ["onder", "speciaal"], "harnasje": ["uithaal", "speciaal"]}


def pet_anims(pet, m):
    bones = {b["name"] for b in m["bones"]}
    t = 0.5
    hop = {**poten(30, t), "leg_l": zwaai(34, t), "leg_r": zwaai(-34, t), "root": op(1.6, t), "hoofd": zwaai(5, t, 2)}
    idle = {"body": op(0.35, 2.4), "hoofd": R((0, (0, 0, 0)), (0.7, (-4, 12, 4)), (1.5, (2, -12, -4)), (2.4, (0, 0, 0))), "tail": zwaai(16, 0.8, 1)}
    if pet == "zwaankuiken":
        hop["body"] = R((0, (0, 0, 9)), (t / 2, (0, 0, -9)), (t, (0, 0, 9)))
        hop["vleugel_l"], hop["vleugel_r"] = zwaai(-24, t, 2), zwaai(24, t, 2)
    if pet == "berenwelpje":
        hop["body"] = R((0, (0, 0, 6)), (t / 2, (0, 0, -6)), (t, (0, 0, 6)))
        hop["arm_l"], hop["arm_r"] = zwaai(-20, t), zwaai(20, t)
    if pet == "schildknaapje":      # the helmet is too big: it turns and drops over his eyes
        idle["helm"] = RP([(0, (0, 0, 0)), (1.0, (12, 14, 0)), (1.6, (12, 14, 0)), (1.8, (0, 0, 0)), (2.4, (0, 0, 0))],
                          [(0, (0, 0, 0)), (1.0, (0, -1.4, 0)), (1.6, (0, -1.4, 0)), (1.8, (0, 0.8, 0)), (2.4, (0, 0, 0))])
        hop["helm"] = zwaai(8, t, 2)
    if pet == "hertenkalfje":
        idle["leg_fl"] = zwaai(5, 1.2, 2)
        idle["leg_br"] = zwaai(-5, 1.2, 2)
    if pet == "dassenjong":         # he waves; jumping = splashing (the puddle stays on the ground)
        hop["body"] = hop.pop("root")
        idle["arm_zwaai"] = R((0, (0, 0, 0)), (0.4, (0, 0, -26)), (0.8, (0, 0, 20)), (1.2, (0, 0, -26)), (1.6, (0, 0, 0)), (2.4, (0, 0, 0)))
        hop["arm_zwaai"] = zwaai(24, t, 2)
    sprong = {"root": RP([(0, (0, 0, 0)), (0.35, (0, 0 if pet == "hertenkalfje" else 180, 0)), (0.7, (0, 0 if pet == "hertenkalfje" else 360, 0))],
                         [(0, (0, 0, 0)), (0.15, (0, -0.5, 0)), (0.35, (0, 7, 0)), (0.7, (0, 0, 0))]),
              "vleugel_l": R((0, (0, 0, 0)), (0.2, (0, 0, -80)), (0.35, (0, 0, 0)), (0.5, (0, 0, -80)), (0.7, (0, 0, 0))),
              "vleugel_r": R((0, (0, 0, 0)), (0.2, (0, 0, 80)), (0.35, (0, 0, 0)), (0.5, (0, 0, 80)), (0.7, (0, 0, 0))),
              "helm": P((0, (0, 0, 0)), (0.35, (0, 5, 0)), (0.6, (0, 0, 0)), (0.7, (0, 0, 0)))}
    f = lambda b: {k: v for k, v in b.items() if k in bones}
    return {"idle": anim(2.4, f(idle)), "hop": anim(t, f(hop)), "sprong": eens(0.7, f(sprong))}


# ---- NPC looks: the guh's bone names and the guh's animation names ------------------------------------------------------------
NPC_BOTEN = {"hoofd": "head", "leg_l": "leg_back_left", "leg_r": "leg_back_right", "arm_l": "leg_front_left", "arm_r": "leg_front_right",
             "vleugel_l": "leg_front_left", "vleugel_r": "leg_front_right", "leg_fl": "leg_front_left", "leg_fr": "leg_front_right",
             "leg_bl": "leg_back_left", "leg_br": "leg_back_right"}
GUH_KERN = [("body", "root"), ("tail", "body"), ("leg_back_left", "body"), ("leg_back_right", "body"), ("head", "root"), ("ear_left", "head"),
            ("ear_right", "head"), ("leg_front_left", "root"), ("leg_front_right", "root")]
GUH_ANIMS = ["idle", "walk", "sit", "happy", "suck", "fly", "ender_flap", "ender_rest", "emote_zwaaien", "emote_dansen", "emote_slapen", "emote_vahoeg", "emote_rollen",
             "emote_smakken", "emote_verlegen", "zeemeer_swim", "emote_gapen", "emote_zingen", "emote_knuffelen", "emote_hartjes", "emote_knuffeldansje",
             "emote_bff_knuffel", "emote_verdrietje", "emote_ukelele", "emote_aaien", "emote_schrikken", "emote_rechtop"]


def masker(a, gezicht):
    """Paints a face in badger colours; the big front face gets two stripes and two dark eye slits with a red glint."""
    h, w = a.shape[:2]
    rng = np.random.default_rng(h * 7 + w)
    a[..., :3] = np.clip(np.array((226, 224, 224)) + rng.normal(0, 4, (h, w, 1)), 0, 255)
    a[..., 3] = 255
    if gezicht:
        for q in (.26, .74):
            x = int(w * q)
            a[:, max(0, x - w // 11):x + w // 11, :3] = (34, 32, 40)
            y = int(h * .42)
            a[y:y + 4, max(0, x - 5):x + 5, :3] = (12, 10, 16)
            a[y + 1:y + 3, max(0, x - 2):x + 2, :3] = (250, 70, 60)


def m_npc(look, bron):
    if look == "elf":                                  # Nummer Elf: a knecht without the pike (his helmet stays on: no reveal here)
        m = m_knecht(bron, look)
        m["bones"] = [b for b in m["bones"] if b["name"] != "p_piek"]
    elif look == "streng":                             # before the reveal: a badger mask where his bare face is
        m = lees(bron)
        m["uit"] = look
        for b in m["bones"]:
            for c in b["cubes"]:
                if roze(c):
                    for f, a in c["vlak"].items():
                        masker(a, b["name"] == "hoofd" and f == "north" and a.shape[1] > 36)
    else:
        m = lees(bron)
        m["uit"] = look
    for b in m["bones"]:
        b["name"] = NPC_BOTEN.get(b["name"], b["name"])
        if b.get("parent"):
            b["parent"] = NPC_BOTEN.get(b["parent"], b["parent"])
    namen = {b["name"] for b in m["bones"]}
    for n, ouder in GUH_KERN:
        if n not in namen:
            _kind(m, n, ouder if ouder in namen or ouder == "root" else "body", (0, 8, 0))
            namen.add(n)
    return m


def npc_anims(look, m):
    heeft = {b["name"] for b in m["bones"] if b["cubes"]}
    twee = "leg_back_left" in heeft and look not in ("graafgraaf",)
    L, RR = "leg_front_left", "leg_front_right"
    ben = {"leg_back_left": zwaai(24, 0.8), "leg_back_right": zwaai(-24, 0.8)} if twee else {}
    armp = 10 if look in ("bram", "odette", "brie", "brie_na") else 16
    idle = {"body": op(0.3, 3.2), "head": R((0, (0, 0, 0)), (1.0, (2, 0, 3)), (2.2, (-2, 0, -3)), (3.2, (0, 0, 0))), L: zwaai(2.5, 3.2), RR: zwaai(-2.5, 3.2),
            "tail": zwaai(6, 1.6, 1), "cape": zwaai(2, 3.2), "body_cape": zwaai(2, 3.2)}
    if look == "loof":
        idle["head"] = R((0, (4, 0, 4)), (1.2, (12, 0, 6)), (2.2, (4, 0, 2)), (3.2, (4, 0, 4)))
    if look == "kluit":          # she looks for you, on the wrong side
        idle["head"] = R((0, (0, 0, 0)), (0.8, (0, 26, 0)), (1.5, (0, 26, 0)), (1.9, (6, -20, 0)), (2.7, (6, -20, 0)), (3.2, (0, 0, 0)))
    if look == "donker":
        idle["head"] = R((0, (0, 0, 8)), (0.8, (0, 0, -10)), (1.6, (0, 0, 10)), (2.4, (0, 0, -8)), (3.2, (0, 0, 8)))
        idle[L] = R((0, (0, 0, 0)), (0.8, (-12, 0, 10)), (1.6, (0, 0, 0)), (2.4, (-12, 0, -10)), (3.2, (0, 0, 0)))
    walk = {**ben, "body": RP([(0, (0, 0, -3)), (0.4, (0, 0, 3)), (0.8, (0, 0, -3))], [(0, (0, 0, 0)), (0.2, (0, 0.8, 0)), (0.4, (0, 0, 0)), (0.6, (0, 0.8, 0)), (0.8, (0, 0, 0))]),
            L: zwaai(-armp, 0.8), RR: zwaai(armp, 0.8), "tail": zwaai(10, 0.8, 1)}
    if not twee and look != "graafgraaf" and look != "odette":
        walk.update({"leg_front_left": zwaai(22, 0.8), "leg_front_right": zwaai(-22, 0.8), "leg_back_left": zwaai(-22, 0.8), "leg_back_right": zwaai(22, 0.8)})
    hup = lambda h, t: P((0, (0, 0, 0)), (t / 4, (0, h, 0)), (t / 2, (0, 0, 0)), (t * .75, (0, h, 0)), (t, (0, 0, 0)))
    blij = {"root": hup(2.2, 0.8), "head": R((0, (-6, 0, 8)), (0.4, (-6, 0, -8)), (0.8, (-6, 0, 8))), L: R((0, (0, 0, 0)), (0.2, (-40, 0, 0)), (0.6, (-40, 0, 0)), (0.8, (0, 0, 0))),
            RR: R((0, (0, 0, 0)), (0.2, (-40, 0, 0)), (0.6, (-40, 0, 0)), (0.8, (0, 0, 0)))}
    wa = {"bram": -110, "loof": -90, "elf": -130, "streng": -40, "brie": -60, "brie_na": -60, "odette": -22, "graafgraaf": -20}.get(look, -46)
    wuif = {**idle, RR: R((0, (0, 0, 0)), (0.4, (wa, 0, 10)), (0.8, (wa, 0, -18)), (1.2, (wa, 0, 10)), (1.6, (wa, 0, -18)), (2.2, (0, 0, 0)), (3.2, (0, 0, 0)))}
    dans = {"root": hup(1.4, 1.0), "body": R((0, (0, 0, 8)), (0.5, (0, 0, -8)), (1.0, (0, 0, 8))), "head": R((0, (0, 0, -8)), (0.5, (0, 0, 8)), (1.0, (0, 0, -8))),
            L: R((0, (-60, 0, 0)), (0.5, (-10, 0, 0)), (1.0, (-60, 0, 0))), RR: R((0, (-10, 0, 0)), (0.5, (-60, 0, 0)), (1.0, (-10, 0, 0)))}
    zing = {**idle, "head": R((0, (-12, 0, 5)), (0.8, (-16, 0, -5)), (1.6, (-12, 0, 5)), (2.4, (-16, 0, -5)), (3.2, (-12, 0, 5)))}
    gaap = {**idle, "head": R((0, (0, 0, 0)), (0.8, (-22, 0, 0)), (1.6, (-22, 0, 0)), (2.2, (6, 0, 0)), (3.2, (0, 0, 0)))}
    slaap = {"body": op(0.4, 3.2), "head": R((0, (22, 0, 10)), (1.6, (26, 0, 10)), (3.2, (22, 0, 10)))}
    schrik = {"root": P((0, (0, 0, 0)), (0.1, (0, 4, 0)), (0.3, (0, 0, 0)), (1.0, (0, 0, 0))), "head": R((0, (0, 0, 0)), (0.1, (-16, 0, 0)), (1.0, (0, 0, 0)))}
    zit = {**idle, "root": P((0, (0, -2 if twee else 0, 0)), (3.2, (0, -2 if twee else 0, 0)))}
    if twee:
        zit["leg_back_left"] = R((0, (-78, 10, 0)), (3.2, (-78, 10, 0)))
        zit["leg_back_right"] = R((0, (-78, -10, 0)), (3.2, (-78, -10, 0)))
    keus = {"idle": (3.2, idle), "walk": (0.8, walk), "sit": (3.2, zit), "happy": (0.8, blij), "emote_zwaaien": (3.2, wuif), "emote_dansen": (1.0, dans),
            "emote_knuffeldansje": (1.0, dans), "emote_vahoeg": (0.8, blij), "emote_zingen": (3.2, zing), "emote_gapen": (3.2, gaap), "emote_slapen": (3.2, slaap),
            "emote_hartjes": (0.8, blij), "emote_schrikken": (1.0, schrik), "emote_smakken": (3.2, zing)}
    bones = {b["name"] for b in m["bones"]}
    uit = {}
    for n in GUH_ANIMS:
        t, b = keus.get(n, (3.2, idle))
        uit["animation.guh." + n] = anim(t, {k: v for k, v in b.items() if k in bones}, n not in ("happy", "emote_schrikken"))
    return uit


# =====================================================================================================================
# gear + texts
# =====================================================================================================================
ROOD, GOUD, BRUIN = (176, 52, 50), (232, 190, 84), (122, 78, 52)
GROEN, KOPER, BLAD = (70, 120, 74), (206, 132, 80), (150, 196, 104)
WIT, BLAUW, ZILVER = (238, 240, 246), (72, 118, 190), (190, 198, 212)
STAAL, PAARS, ROEST = (170, 178, 192), (122, 84, 140), (168, 104, 70)
# id: (slot kind, name, colour, accent)
GEAR = {
    "beerhelm": ("hoofd", "Berenhelm", ROOD, GOUD), "beerkuras": ("borst", "Berenkuras", ROOD, GOUD), "beerbroek": ("benen", "Berenbeenplaten", (150, 46, 44), GOUD),
    "beerlaarzen": ("voeten", "Berenlaarzen", BRUIN, GOUD), "beerwanten": ("handschoenen", "Berenwanten", BRUIN, ROOD), "beermantel": ("cape", "Berenmantel", ROOD, GOUD),
    "herthelm": ("hoofd", "Hertenhelm", GROEN, KOPER), "hertkuras": ("borst", "Hertenkuras", GROEN, KOPER), "hertbroek": ("benen", "Hertenbeenplaten", (60, 102, 64), KOPER),
    "hertlaarzen": ("voeten", "Hertenlaarzen", (110, 80, 56), BLAD), "hertwanten": ("handschoenen", "Hertenwanten", (110, 80, 56), GROEN),
    "hertmantel": ("cape", "Bladermantel", (84, 140, 78), BLAD),
    "zwaanhelm": ("hoofd", "Zwanenhelm", WIT, BLAUW), "zwaankuras": ("borst", "Zwanenkuras", WIT, BLAUW), "zwaanbroek": ("benen", "Zwanenbeenplaten", (216, 222, 236), BLAUW),
    "zwaanlaarzen": ("voeten", "Zwanenlaarzen", BLAUW, ZILVER), "zwaanwanten": ("handschoenen", "Zwanenwanten", WIT, BLAUW), "zwaanmantel": ("cape", "Donsmantel", WIT, BLAUW),
    "toernooiwanten": ("handschoenen", "Toernooiwanten", ROEST, GOUD), "toernooicape": ("cape", "Toernooicape", (206, 70, 80), WIT),
    "toernooiarmband": ("armband", "Toernooilint", (206, 70, 80), GOUD), "toernooilaarzen": ("voeten", "Toernooilaarzen", ROEST, GOUD),
    "kroonhelm": ("hoofd", "Kroonhelm", STAAL, PAARS), "kroonharnas": ("borst", "Kroonharnas", STAAL, PAARS), "kroonbroek": ("benen", "Kroonbeenplaten", (150, 156, 172), PAARS),
    "kroonlaarzen": ("voeten", "Kroonlaarzen", (140, 146, 160), GOUD), "kroonhandschoenen": ("handschoenen", "Kroonhandschoenen", STAAL, PAARS),
    "krooncape": ("cape", "Kroonmantel", PAARS, GOUD),
    "ridderring": ("ring", "Ridderring", ZILVER, ROOD), "zegelring": ("ring", "Zegelring", GOUD, BLAUW), "wapenketting": ("ketting", "Wapenketting", GOUD, ROOD),
    "zwaanoorbel": ("oorbel", "Zwanenoorbel", WIT, BLAUW), "lintarmband": ("armband", "Lintjesarmband", (228, 92, 140), WIT),
}
SETNAAM = {"beer": "Harnas van de Beer", "hert": "Harnas van het Hert", "zwaan": "Harnas van de Zwaan", "toernooi": "Toernooiset", "kroonwacht": "Kroonwachtset"}
FLAVOUR = {
    "beerhelm": ["Met twee ronde oortjes. Dat moet van de Beer.", "Er zit een haakje in voor een koekje."], "beerkuras": ["Extra ruim om de buik. Dat heet beleid.", "Ruikt naar honing."],
    "beerbroek": ["Vijf gaatjes in de riem. Voor na het eten.", "Rammelt gezellig."], "beerlaarzen": ["Je voeten blijven warm, ook in de haven.", "Stevig genoeg voor een omhelzing."],
    "beerwanten": ["Zacht van binnen, stevig van buiten. Net als Bram.", "Je kunt er geen deur mee dichtslaan. Alleen knuffelen."],
    "beermantel": ["Groot genoeg voor twee.", "Geweven op een heel laag weefgetouw, van onderen."],
    "herthelm": ["Met een klein gewei. Pas op bij deuren.", "Er groeit een bloemetje op. Laat maar."], "hertkuras": ["Koper, gehamerd als boomschors.", "Ritselt als je stilstaat."],
    "hertbroek": ["Glijdt goed van een lange baan.", "Met blaadjes op de knie."], "hertlaarzen": ["Zo stil dat je jezelf kwijtraakt.", "Van zachte bast."],
    "hertwanten": ["Voor wie graag een tak vasthoudt.", "Met mos gevoerd."], "hertmantel": ["Elk blad is een beetje verlegen.", "Kleurt mee met de herfst."],
    "zwaanhelm": ["Een helm die rijmt? Ja! Dat kan. Let op maar, dan.", "Met een veertje dat nooit zakt."], "zwaankuras": ["Zo wit dat je er niet mee durft te eten.", "Veren van metaal, warm als een kraal."],
    "zwaanbroek": ["Om mee te buigen. Heel diep.", "Plooit vanzelf terug."], "zwaanlaarzen": ["Ze drijven. Jij niet.", "Klik, klak, op het marmer. Rijmt op charmer."],
    "zwaanwanten": ["Voor deftig wuiven.", "Er zit een inktvlekje op. Dat hoort."], "zwaanmantel": ["Duizend donsveertjes, allemaal geteld.", "Je zweeft bijna. Bijna."],
    "toernooiwanten": ["Geroest van driehonderd jaar wachten.", "Gesmeerd met het oliekannetje van Meetlint."], "toernooicape": ["Er stond ooit een nummer op: 1.", "Wappert in de wind van de tribune."],
    "toernooiarmband": ["Het lint van een ridder die nog moest.", "Wie het draagt is aan de beurt."], "toernooilaarzen": ["Piep. Piep. Piep.", "Voor wie eindelijk mag gaan."],
    "kroonhelm": ["De kroon past altijd. Het hoofd niet altijd.", "Binnenin hoor je: 'Na u.'"], "kroonharnas": ["Heel lang door niemand gedragen. Het vond dat niet erg.", "Een hartje op de borst, heel klein."],
    "kroonbroek": ["Voor lange avonden aan de Ronde Tafel.", "Zit beter dan het eruitziet."], "kroonlaarzen": ["Ze lopen soms vast vooruit.", "Beleefd: links eerst. Nee, rechts."],
    "kroonhandschoenen": ["Ze geven vanzelf een hand.", "Wuiven mag."], "krooncape": ["Uit de tijd dat niemand eerste wilde zijn.", "Met een inktvlek van Uilke."],
    "ridderring": ["Een helmpje als steen. Het vizier kan open.", "Hoort bij een klap op de schouder. Een zachte."], "zegelring": ["Druk hem in de was en het is officieel.", "Er zit nog kaarsvet in."],
    "wapenketting": ["Met een leeg schildje. Teken er zelf iets op.", "Rammelt als een klein toernooi."], "zwaanoorbel": ["Wiebelt deftig.", "Een veertje van een heel rustige zwaan."],
    "lintarmband": ["Gewonnen? Verloren? Het lint weet het niet meer.", "Madam Lint knoopte hem zelf."],
}
SPEC = {"toernooizwaard": "schildridder", "goedendag": "reuzenkussen", "geweiboog": "scherpschutter", "plopkruisboog": "strikkenzetter",
        "zwanenstaf": "sterrenwever", "minnestaf": "zegenzanger"}


def _zwaantop(d):
    d.disc(11.5, 5, 2.6, WIT)
    d.rect(11, 1, 12, 5, WIT)
    d.px(13, 1, (240, 150, 60))
    d.px(12, 2, (30, 30, 40))


def _luittop(d):
    d.disc(11.5, 4.5, 3.2, (214, 150, 90))
    d.disc(11.5, 4.5, 1.1, (90, 56, 40))
    d.rect(11, 0, 12, 1, (240, 220, 160))


WAPENS = {
    "toernooizwaard": ("Toernooizwaard", lambda: zwaard(STAAL, ROOD), ["Bot geslepen. Dat staat in het reglement.", "Voor de ridder met een schild en goede manieren."]),
    "goedendag": ("Goedendag", lambda: knots(BRUIN, STAAL), ["Je zegt eerst 'goedendag'. Dan BONK.", "Zo heet hij echt."]),
    "geweiboog": ("Geweiboog", lambda: boog((206, 170, 130), GROEN), ["Van een gewei dat toch al los zat.", "Schiet van top tot top."]),
    "plopkruisboog": ("Plopkruisboog", lambda: kruisboog(BRUIN, (200, 60, 60)), ["Plop.", "Ook handig bij een verstopte gootsteen."]),
    "zwanenstaf": ("Zwanenstaf", lambda: staf(_zwaantop), ["Een staf met een hals, die wijst naar wie er straalt als.", "De rest van het vers is zoek."]),
    "minnestaf": ("Minnestaf", lambda: staf(_luittop), ["Een luitje op een stok. Het troost iedereen.", "Minnestreel heeft er ook zo een, maar dan vals."]),
}
ENTITEITEN = {
    "piekenier": "Piekenier van de Das", "schilddrager": "Schilddrager van de Das", "plopschutter": "Plopboogschutter", "trommelaar": "Trommelaar van de Das",
    "bokje": "Bokkig Bokje", "stekelvark": "Nurks Stekelvark", "everzwijn": "Knorrig Everzwijn", "meeuw": "Boze Meeuw", "mol": "Mokkende Mol", "harnasje": "Betoverd Harnasje",
}
TIPS = {
    "piekenier": "Zijn helm zakt over zijn ogen. Rode streep = hij prikt er net naast. Blijf staan, of stap van de streep af.",
    "schilddrager": "Van voren raak je vooral schild (veel minder schade). Loop om hem heen! Rode kegel = schildstoot.",
    "plopschutter": "Rode cirkel = plop! Even een ontstopper op je hoofd: je plakt. Kom dichtbij, daar schiet hij slecht.",
    "trommelaar": "Zolang hij trommelt lopen de andere knechten sneller. Vrolijk hem als eerste op! Rode cirkel = een harde roffel.",
    "bokje": "Rode streep = hij neemt een aanloop. Stap opzij, dan staat hij even te duizelen.",
    "stekelvark": "Rode cirkel om hem heen = stekels op! Doe een stapje naar achteren.",
    "everzwijn": "Rode cirkel = modder: je loopt even langzaam. Rode streep = hij draaft door.",
    "meeuw": "Rode cirkel = hij duikt op je boterham. Krijst hij? Dan komen zijn vrienden ook.",
    "mol": "Verdwijnt zijn kop in de grond? Let op de bewegende aarde: rode cirkel = daar komt hij boven.",
    "harnasje": "Rode kegel = een zwaai met zijn handschoen. Buigt hij ('Na u')? Dan doet hij even niets: nu jij!",
}
# what it says when it is cheered up (VERHAAL 13b + a few of the same kind); every line = {n: [parts shown one after the other]}
AFLOOP = {
    "piekenier": [["Ik geef me over.", "Is er soep?"], ["Au.", "...Is er soep?"], ["Ik prikte ernaast.", "Dat was mijn beste kant."]],
    "schilddrager": [["Ik geef me over.", "Is er soep?"], ["Het schild is ook maar geleend!"], ["Van achteren telt niet!"]],
    "plopschutter": [["*plop*", "Dat was mijn laatste plop."], ["Mijn ontstopper!", "Die moet terug naar de keuken."]],
    "trommelaar": [["Ik geef me over.", "Is er soep?"], ["Rataplan...", "...plan B."], ["Ik ken maar één maat.", "Wegwezen."]],
    "bokje": [["Ik wilde helemaal niet de eerste zijn.", "Ik wilde gewoon gras."], ["Een medaille?", "Ik dacht dat het een koekje was."]],
    "stekelvark": [["Kom niet te dichtbij.", "Jawel.", "Ik bedoelde: voorzichtig."], ["Mijn stekels staan weer!", "Aai maar. Met de vacht mee."]],
    "everzwijn": [["Vroeger was de modder beter.", "*(hij proeft)*", "...Nee. Hij is nog steeds goed."], ["Knor.", "Dat betekent dank je wel."]],
    "meeuw": [["Dat was JOUW boterham?", "Met kaas? Alweer kaas?", "...Hier. Ik had alleen trek in ruzie."], ["KRAAA!", "Pardon. Dat was blijdschap."]],
    "mol": [["Ik kwam boven en er was niemand.", "Ik kwam weer boven en er was sla.", "Wat moet ik met sla?"],
            ["Zeg tegen de Graaf dat ik de weg kwijt ben.", "Nee, zeg het niet.", "Dat weet hij."], ["Is dit een wortel?", "Dan zit ik goed."]],
    "harnasje": [["*(uit het lege vizier)*", "Dank u. Na u."], ["Eindelijk stilstaan.", "Na u."]],
}
LEIDERS = {"bokkenbaas": "Bokkenbaas Bles", "oude_stekel": "Ouwe Stekel", "mopperbeer": "Mopperzwijn Morrel", "kapitein_kraai": "Kapitein Kraaaa",
           "mol_modder": "Mokkende Molbert", "korporaal_kom": "Korporaal Kommetje", "tamboer": "Tamboer Bonk", "leeg_blik": "Het Beleefde Blik"}
HUISDIEREN = {
    "schildknaapje": ("Schildknaapje", "Het neefje van Zoek, met een helm van zijn oom en jouw schild op zijn rug. Hij wijst altijd de verkeerde kant op. Heel zeker.",
                      "Een quest op de Saffraanweg."),
    "zwaankuiken": ("Zwaankuiken", "Een grijs pluisje met een eierschaal als hoedje. Het kan nog niet rijmen. Het piept op de maat.", "Een quest in De Zwanenburcht."),
    "berenwelpje": ("Berenwelpje", "Lag in de soepketel te slapen. Is nu heel schoon en ruikt naar prei.", "Een quest in De Berenkuil."),
    "hertenkalfje": ("Hertenkalfje", "Op wiebelpootjes, met een lantaarntje om. Het schijnt je bij, ook als je dat niet vroeg.", "Een quest in Het Gewei."),
    "dassenjong": ("Dassenjong", "Een jaar lang gewassen, gekamd en gestreken. Nu mag hij eindelijk vies worden. Plas!", "Een quest bij De Dassenburcht."),
}
ALTIJD = {
    "schildknaapje": "Verdediging +6 (hij draagt je schild)", "zwaankuiken": "je zwemt een beetje sneller", "berenwelpje": "Vads +50 (lekker stevig)",
    "hertenkalfje": "een beetje nachtzicht in grotten (zijn lantaarntje)", "dassenjong": "3%% kans op extra buit (hij graaft wat op)",
}
Z = "vadsrijk.z8wezens."
TEKSTEN = {
    Z + "medaille": "De grauwe medaille valt eraf!",
    Z + "betovering": "De betovering is eraf!",
    Z + "zucht.0": "Pfffff...", Z + "zucht.1": "Hèhè. Wat was dat warm.", Z + "zucht.2": "Eindelijk lucht!",
    Z + "schild": "Schild!",
    Z + "mis": "Nét mis!",
    Z + "plop": "PLOP!",
    Z + "maat": "De trommel slaat de maat: de knechten lopen sneller!",
    Z + "na_u": "Na u.",
    Z + "duizel": "Bonk. Sterretjes.",
    Z + "kraa": "KRAAA!",
    Z + "huisdier.gevonden": "✦ Een nieuw huisdier wil met je mee: %s! (druk P)",
    Z + "set.stukken": "Set: %s (%s/%s gedragen)",
    Z + "set.beer.2": "(2) Dikke buik: Verdediging +16 en Vads +94",
    Z + "set.beer.4": "(4) Stevige omhelzing: Kracht +14",
    Z + "set.beer.6": "(6) Tweede portie: Schade tegen bazen +9%%",
    Z + "set.hert.2": "(2) Stille pootjes: Behendigheid +12",
    Z + "set.hert.4": "(4) Van top tot top: Aanvalssnelheid +6%%",
    Z + "set.hert.6": "(6) Scherp oog: Kritiek +4%%",
    Z + "set.zwaan.2": "(2) Deftige hals: Wijsheid +12",
    Z + "set.zwaan.4": "(4) Dons: Heal-kracht +14",
    Z + "set.zwaan.6": "(6) Slotvers: Elementschade +8%%",
    Z + "set.toernooi.2": "(2) Aan de beurt: Vads +140",
    Z + "set.toernooi.4": "(4) Driehonderd jaar geduld: Schade tegen bazen +11%%",
    Z + "set.kroonwacht.2": "(2) Ronde Tafel: Verdediging +18",
    Z + "set.kroonwacht.4": "(4) Beleefd: Cooldownreductie +6%%",
    Z + "set.kroonwacht.6": "(6) \"Na u\": je eerste klap na 20 s doet +42%% schade",
    Z + "set.na_u": "Na u!",
}


def teksten():
    t = dict(TEKSTEN)
    for k, nl in ENTITEITEN.items():
        t[f"entity.guhs.vr_z8_mob_{k}"] = nl
    for k, tip in TIPS.items():
        t[Z + f"tip.{k}.titel"] = ENTITEITEN[k]
        t[Z + f"tip.{k}"] = tip
    for k, regels in AFLOOP.items():
        for i, delen in enumerate(regels):
            for j, d in enumerate(delen):
                t[Z + f"afloop.{k}.{i}.{j}"] = d
    for k, nl in LEIDERS.items():
        t[Z + f"leider.{k}"] = nl
    for s, nl in SETNAAM.items():
        t[Z + f"set.{s}"] = nl
    for k, (soort, nl, _k, _a) in GEAR.items():
        t[f"item.guhs.vr_z8_mob_{k}"] = nl
        t[f"vadsrijk.loot.{k}"] = nl
    for k, regels in FLAVOUR.items():
        for i, r in enumerate(regels):
            t[f"vadsrijk.loot.{k}.flavour.{i}"] = "\"" + r + "\""
    for k, (nl, _i, fl) in WAPENS.items():
        t[f"item.guhs.vr_z8_{k}"] = nl
        t[f"vadsrijk.loot.{k}"] = nl
        for i, r in enumerate(fl):
            t[f"vadsrijk.loot.{k}.flavour.{i}"] = "\"" + r + "\""
    for h, (naam, tekst, bron) in HUISDIEREN.items():
        t[f"vadsrijk.huisdier.{h}.naam"] = naam
        t[f"vadsrijk.huisdier.{h}.tekst"] = tekst
        t[f"vadsrijk.huisdier.{h}.bron"] = bron
        t[f"vadsrijk.huisdier.{h}.altijd"] = ALTIJD[h]
    return t


# =====================================================================================================================
# writing
# =====================================================================================================================
def controleer(naam, m, anims):
    bones = {b["name"] for b in m["bones"]}
    for an, a in anims.items():
        for b in a["bones"]:
            assert b in bones, f"{naam}: anim {an} moves unknown bone {b}"


def modellen(a):
    """Models, textures and animations from the concept models (only when that folder is there)."""
    if not os.path.isdir(CONCEPT):
        print("vadsrijk_z8wezens: no concept folder, models stay as they are:", CONCEPT)
        return 0
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    tex = os.path.join(a, "textures", *SUB.split("/"))
    ntex = os.path.join(a, "textures", *NSUB.split("/"))
    n = 0
    for naam, (maak, maak_blij) in WEZENS.items():
        m = maak()
        anims = animaties(naam, m)
        controleer(naam, m, anims)
        for q in ["idle", "loop", "aanval", "blij"] + NODIG[naam]:
            assert q in anims, f"{naam}: missing anim {q}"
        assert kubussen(m) < 100, f"{naam}: {kubussen(m)} boxes"
        g, img = pak(m)
        _json(os.path.join(geo, *SUB.split("/"), naam + ".geo.json"), g)
        _png(os.path.join(tex, naam + ".png"), img)
        _png(os.path.join(tex, naam + "_elite.png"), vw.elite_gloed(img), 32)
        ook = pak(maak_blij())[0]["minecraft:geometry"][0]["bones"] if maak_blij else None
        _json(os.path.join(ani, *SUB.split("/"), naam + ".animation.json"), anim_bestand(geckodraai.anims(anims, g["minecraft:geometry"][0]["bones"], ook=ook)))
        if naam in KNECHTEN or naam == "harnasje":
            _png(os.path.join(tex, naam + "_gloed.png"), gloed_van(img, "knecht" if naam in KNECHTEN else "harnas"))
        regel = f"{naam}: {kubussen(m)} boxes, {img.size}"
        if maak_blij:
            mb = maak_blij()
            assert {b["name"] for b in mb["bones"]} == {b["name"] for b in m["bones"]}, naam + ": other bones when happy"
            assert kubussen(mb) < 100, f"{naam}_blij: {kubussen(mb)} boxes"
            g, img = pak(mb)
            _json(os.path.join(geo, *SUB.split("/"), naam + "_blij.geo.json"), g)
            _png(os.path.join(tex, naam + "_blij.png"), img)
            regel += f" / blij {kubussen(mb)}, {img.size}"
        print("  ", regel)
        n += 1
    for pet, bron in PETS.items():
        m = m_gewoon(bron, "huisdier_" + pet)
        anims = pet_anims(pet, m)
        controleer(pet, m, anims)
        g, img = pak(m)
        _json(os.path.join(geo, *SUB.split("/"), "huisdier_" + pet + ".geo.json"), g)
        _png(os.path.join(tex, "huisdier_" + pet + ".png"), img)
        _json(os.path.join(ani, *SUB.split("/"), "huisdier_" + pet + ".animation.json"), anim_bestand(geckodraai.anims(anims, g["minecraft:geometry"][0]["bones"])))
        if pet == "hertenkalfje":
            gl = gloed_van(img, "lantaarn")
            ga = np.asarray(gl).copy()
            ga[..., 3] = np.where(ga[..., :3].sum(-1) > 0, 255, 0)
            _png(os.path.join(tex, "huisdier_" + pet + "_glowmask.png"), Image.fromarray(ga))
        print("   pet", pet, kubussen(m), img.size)
    for look, bron in NPCS.items():
        m = m_npc(look, bron)
        anims = npc_anims(look, m)
        controleer(look, m, anims)
        g, img = pak(m)
        _json(os.path.join(geo, *NSUB.split("/"), look + ".geo.json"), g)
        _png(os.path.join(ntex, look + ".png"), img)
        _json(os.path.join(ani, *NSUB.split("/"), look + ".animation.json"), anim_bestand(geckodraai.anims(anims, g["minecraft:geometry"][0]["bones"])))
        print("   npc", look, kubussen(m), img.size)
    return n


def _item(a, w, item, tex, icoon, handheld=False):
    pad = os.path.join(a, "textures", "item", *tex.split("/")) + ".png"
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    if isinstance(icoon, Image.Image):
        vw._png(pad, icoon)
    elif hasattr(icoon, "png"):
        icoon.png(pad)
    else:
        vw._png(pad, Image.fromarray(np.asarray(icoon).astype(np.uint8)))
    w(os.path.join(a, "items", item + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + item}})
    w(os.path.join(a, "models", "item", item + ".json"), {"parent": "minecraft:item/handheld" if handheld else "minecraft:item/generated",
                                                          "textures": {"layer0": "guhs:item/" + tex}})


def iconen(a, w=vw._schrijf_json):
    for i, (k, (soort, _nl, kl, acc)) in enumerate(GEAR.items()):
        if soort in ("hoofd", "borst", "benen", "voeten"):
            ic = vw.icoon(soort, kl, acc, None, 8800 + i)
        elif soort in ("ring", "ketting", "oorbel"):
            ic = z2.sieraad_icoon(soort, kl, acc, 8800 + i)
        else:
            ic = z4.nieuw_icoon(soort, kl, acc, 8800 + i)
        _item(a, w, "vr_z8_mob_" + k, f"{SUB}/{k}", ic)
    for k, (_nl, icoon, _fl) in WAPENS.items():
        _item(a, w, "vr_z8_" + k, f"{SUB}/{k}", icoon(), handheld=True)


def uiterlijken(a, w=vw._schrijf_json):
    """The worn look of every armour piece: vanilla iron (a knight's plate) tinted, the trim line in the accent colour."""
    import glob
    import zipfile
    from io import BytesIO
    jars = sorted(j for p in (".", os.path.join("..", "guhs_vw_client")) for j in
                  glob.glob(os.path.join(p, "build", "moddev", "artifacts", "minecraft-patched-26.1.2*.jar")) if "sources" not in j)
    bron = {}
    if jars:
        with zipfile.ZipFile(jars[0]) as zf:
            for laag in ("humanoid", "humanoid_leggings"):
                try:
                    bron[laag] = Image.open(BytesIO(zf.read(f"assets/minecraft/textures/entity/equipment/{laag}/iron.png"))).convert("RGBA")
                except KeyError:
                    pass
    for hid, (soort, _nl, kl, _acc) in GEAR.items():
        if soort not in ("hoofd", "borst", "benen", "voeten"):
            continue
        uid = "vr_z8_mob_" + hid
        w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}], "humanoid_leggings": [{"texture": "guhs:" + uid}]}})
        for laag in ("humanoid", "humanoid_leggings"):
            doel = os.path.join(a, "textures", "entity", "equipment", laag, uid + ".png")
            if laag not in bron:
                if not os.path.exists(doel):
                    print("vadsrijk_z8wezens: no minecraft jar (run a gradle build first) for", doel)
                continue
            px = np.asarray(bron[laag]).astype(float).copy()
            l = np.clip((px[..., :3] @ np.array([.3, .59, .11])) / 255 * 1.15, 0, 1)[..., None]
            px[..., :3] = np.array(kl) * l
            os.makedirs(os.path.dirname(doel), exist_ok=True)
            Image.fromarray(px.astype(np.uint8)).save(doel)


def build(h):
    modellen(h.A)
    iconen(h.A, h.w)
    uiterlijken(h.A, h.w)
    for k, v in teksten().items():
        h.lang(k, v, v)   # (en_us gets the same Dutch)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    n = modellen(a)
    iconen(a)
    uiterlijken(a)
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        vw._schrijf_json(p, data)
    print(f"vadsrijk_z8wezens: {n} creatures, {len(PETS)} pets, {len(NPCS)} npc looks, {len(GEAR) + len(WAPENS)} gear items, {len(t)} texts")


if __name__ == "__main__":
    _direct()
