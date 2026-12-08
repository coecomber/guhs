"""
Zone 11 Het Keizerrijk, slice wezens: the ASSETS (a helper module, not a feature; the texts are in vadsrijk_zone11_wezens.py).

  * The models are the APPROVED concept models (renders-keizerrijk/_bron/wezens/modellen, round 13), read from the saved files (geo.json + png),
    with the round-13 notes done here: REAL transparency for the hollow ones (the concept's sieve of holes is filled back and the whole skin
    gets a soft alpha: the game draws them translucent), De Grote Pomp more cheerful when it stands still (warm pastel colours instead of rust
    brown), the skinny mouse clearer (grey and bony, drawn much narrower by the client).
  * Creatures: <naam>_hol / <naam>_vol for the seven Uitgeholden (one animation file per kind), the five Mika kinds (mika11_*); grey looks get an
    _elite texture.
  * The field bosses and their objects (simple box models for the bell, taps, drops, leaks, ink pads and desks), the five Vinger statues in
    stone (the mod's own models of Piepvel, Ringeling, Brie, Wijsneus and Drukduim, scaled to their height), the plinths.
  * The five pets; the NPC figures of the cast (vr_zone11_npc_<rol>) + Z11FigurenMaten.java; the non-enemies (holle guh, caged guh, skinny
    Blub and mouse: the Blub and mouse on the mod's own models); gear icons and worn looks.
  * Rotation order: concept X*Y*Z, GeckoLib Z*Y*X: converted exactly once (z9.pak for bones/boxes, z9.anims_om for keyframes).

Standalone (from the worktree root): PYTHONPATH="tools;tools/features" python -B tools/features/zone11_modellen.py [alleen=<deel>]
(deel: wezens, bazen, pets, npc, figuren, iconen)
"""
import copy
import json
import math
import os
import shutil
import sys

import numpy as np
from PIL import Image

try:
    from features import zone10_modellen as z10
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_z9wezens as z9
    from features.vadsrijk_economie import zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kruisboog
    from features.vadsrijk_z3_systemen import knots
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import zone10_modellen as z10
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_z9wezens as z9
    from features.vadsrijk_economie import zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kruisboog
    from features.vadsrijk_z3_systemen import knots

anim, anim_bestand, kf = vw.anim, vw.anim_bestand, vw.kf
R, P, S, RP, RS, zwaai, op, eens, _heen = z9.R, z9.P, z9.S, z9.RP, z9.RS, z9.zwaai, z9.op, z9.eens, z9._heen
N0, E1 = z9.N0, z9.E1
D = z9.D
bot, kubussen, gelijk = z9.bot, z9.kubussen, z9.gelijk
kubus, nieuw, bovenkant, alleen_bestaand = z10.kubus, z10.nieuw, z10.bovenkant, z10.alleen_bestaand
WSUB = "vadsrijk/zone11/wezens"
BSUB = "vadsrijk/zone11/bazen"
FSUB = "vadsrijk/zone11/figuren"
_PROJ = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", ".."))
CONCEPT = os.environ.get("GUHS_Z11_MODELLEN") or os.path.join(_PROJ, "renders-keizerrijk", "_bron", "wezens", "modellen")
JAVA_MATEN = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone11", "wezens", "figuren", "Z11FigurenMaten.java")

# ---- the gear lists (the same as Java's Z11Loot) --------------------------------------------------------------------------------------
KLASSEN = ["r", "j", "m"]
VERZET = ["muts", "trui", "broek", "laarzen", "wanten", "sjaal"]
BEVRIJDER = ["hoed", "jas", "broek", "laarzen", "handschoenen", "cape"]
WELGENOEG = ["kroon", "mantel", "wanten", "laarzen"]
VELDBAZEN = ["veldbazenset_wolcape", "veldbazenset_buiswanten", "veldbazenset_inktring", "veldbazenset_steenlaarzen"]
SIERADEN = ["krijtring", "pluisring", "sleutelketting", "kleurpotoorbel", "feestlintje"]
WAPENS = ["kelderzwaard", "pompsleutel", "formulierboog", "stempelkruisboog", "kleurkwast", "liedjesstaf"]
SOORT = {"muts": "hoofd", "hoed": "hoofd", "kroon": "hoofd", "trui": "borst", "jas": "borst", "mantel": "borst", "broek": "benen", "laarzen": "voeten",
         "wanten": "handschoenen", "handschoenen": "handschoenen", "sjaal": "cape", "cape": "cape"}


def alle_stukken():
    l = []
    for k in KLASSEN:
        l += [f"verzetsset_{d}_{k}" for d in VERZET]
    for k in KLASSEN:
        l += [f"bevrijdersset_{d}_{k}" for d in BEVRIJDER]
    return l + VELDBAZEN + SIERADEN + WAPENS


def item_pad(basis):
    return "vr_" + basis if basis.startswith("zone11_") else "vr_zone11_" + basis


# =====================================================================================================================
# reading and writing
# =====================================================================================================================
def lees(bron, uit):
    with open(os.path.join(CONCEPT, bron + ".geo.json"), encoding="utf-8") as f:
        geo = json.load(f)
    m = z9.lees(bron, geo, Image.open(os.path.join(CONCEPT, bron + ".png")))
    m["uit"] = uit
    return m


def vlakken(m):
    for b in m["bones"]:
        for c in b["cubes"]:
            for f, a in c["vlak"].items():
                yield c, f, a


def echt_doorzichtig(m, alpha=150):
    """Round 13: the concept's sieve of holes becomes real transparency. Every hole gets the face's own pale colour back, the whole skin a soft
    alpha (eyes and dark lines stay solid, or the face disappears)."""
    for c, face, a in list(vlakken(m)):
        a = a.copy()
        vol = a[..., 3] > 0
        if vol.any():
            gem = a[vol][:, :3].mean(0)
        else:
            gem = np.array([200, 200, 206])
        gat = ~vol
        a[gat, :3] = gem.astype(np.uint8)
        donker = (a[..., :3].max(2) < 90) & vol
        a[..., 3] = np.where(donker, 255, alpha)
        c["vlak"][face] = a


def kleur_om(m, f):
    for c, face, a in list(vlakken(m)):
        rgb = a[..., :3].astype(float)
        c["vlak"][face] = np.dstack([np.clip(f(rgb), 0, 255), a[..., 3:4].astype(float)]).astype(np.uint8)


def vrolijker(m):
    """Round 13: De Grote Pomp more cheerful when it stands still: rust brown becomes warm pastel (pink-orange body, butter-yellow trim)."""
    def f(rgb):
        g = rgb.mean(2, keepdims=True)
        warm = np.array([255, 176, 150]) * (0.45 + 0.75 * g / 255)
        geel = np.array([255, 226, 140]) * (0.5 + 0.6 * g / 255)
        roestig = (rgb[..., 0:1] > rgb[..., 2:3] + 18)
        return np.where(roestig, warm * 0.8 + rgb * 0.2, rgb * 0.55 + geel * 0.45)
    kleur_om(m, f)


def steen(m, k=(150, 148, 146), seed=1):
    rng = np.random.default_rng(seed)

    def f(rgb):
        g = rgb.mean(2, keepdims=True) / 255
        return np.array(k) * (.55 + .6 * g) + rng.normal(0, 5, rgb.shape[:2] + (1,))
    kleur_om(m, f)


def grauw(m, sterk=0.8):
    def f(rgb):
        g = rgb.mean(2, keepdims=True)
        return rgb * (1 - sterk) + (g * .7 + 46) * sterk
    kleur_om(m, f)


def schaal_model(m, s):
    for b in m["bones"]:
        b["pivot"] = [v * s for v in b["pivot"]]
        for c in b["cubes"]:
            c["origin"] = [v * s for v in c["origin"]]
            c["size"] = [v * s for v in c["size"]]
            if "pivot" in c:
                c["pivot"] = [v * s for v in c["pivot"]]


GEGLOEID = []


def schrijf(a, sub, m, elite=False, n=250, entity_root=False, gloed=None):
    g, img = z10.pak(m)
    g["minecraft:geometry"][0]["description"]["identifier"] = "geometry.guhs_zone11_" + m["uit"]
    if entity_root:
        gpad = os.path.join(a, "geckolib", "models", "entity", m["uit"] + ".geo.json")
        tpad = os.path.join(a, "textures", "entity", m["uit"] + ".png")
    else:
        gpad = os.path.join(a, "geckolib", "models", "entity", *sub.split("/"), m["uit"] + ".geo.json")
        tpad = os.path.join(a, "textures", *sub.split("/"), m["uit"] + ".png")
    z10._json(gpad, g)
    rgba = np.asarray(img.convert("RGBA"))
    if set(np.unique(rgba[..., 3]).tolist()) - {0, 255}:   # (soft alpha: kept exactly, no palette)
        os.makedirs(os.path.dirname(tpad), exist_ok=True)
        img.save(tpad, optimize=True)
    else:
        z9._png(tpad, img, n)
    if elite:
        z9._png(tpad[:-4] + "_elite.png", vw.elite_gloed(img), 32)
    gm = None
    if gloed is not None:
        px = rgba.astype(float)
        msk = gloed(px) & (rgba[..., 3] > 0)
        if msk.any():
            gm = np.zeros_like(rgba)
            gm[msk] = rgba[msk]
            gm[msk, 3] = 255
    if gm is None and os.path.exists(tpad[:-4] + "_glowmask.png"):
        os.remove(tpad[:-4] + "_glowmask.png")
    if gm is not None:
        Image.fromarray(gm).save(tpad[:-4] + "_glowmask.png", optimize=True)
        GEGLOEID.append(m["uit"])
    return img.size


def anims_schrijf(a, sub, naam, anims, entity_root=False):
    pad = os.path.join(a, "geckolib", "animations", "entity", naam + ".animation.json") if entity_root else \
        os.path.join(a, "geckolib", "animations", "entity", *sub.split("/"), naam + ".animation.json")
    z10._json(pad, anim_bestand(anims))


# =====================================================================================================================
# generic animations (whatever bones the model has; rotations ADD to the rest pose; +x = front down; front = -z)
# =====================================================================================================================
def _bones(m):
    return {b["name"] for b in m["bones"]}


def a_algemeen(m, vlieg=False, zweef=False):
    """idle, loop, blij and the triggered actions for a creature with the bones it has."""
    b = _bones(m)
    poten4 = {"leg_fl", "leg_fr", "leg_bl", "leg_br"} <= b
    benen2 = {"leg_l", "leg_r"} <= b
    idle, loop, blij = {}, {}, {}
    if "body" in b:
        idle["body"] = S((0, E1), (1.4, (1.02, 1.03, 1.02)), (2.8, E1)) if not zweef else P((0, N0), (1.4, (0, 1.2, 0)), (2.8, N0))
        loop["body"] = P((0, N0), (0.2, (0, .5, 0)), (0.4, N0), (0.6, (0, .5, 0)), (0.8, N0)) if not zweef else P((0, N0), (0.4, (0, 1.6, 0)), (0.8, N0))
        blij["root"] = P((0, N0), (0.2, (0, 2.6, 0)), (0.4, N0), (0.6, (0, 2.6, 0)), (0.8, N0))
    if "hoofd" in b:
        idle["hoofd"] = R((0, N0), (0.9, (0, 12, 0)), (1.8, (4, -10, 0)), (2.8, N0))
        loop["hoofd"] = zwaai(5, 0.8)
        blij["hoofd"] = R((0, (-6, 0, 8)), (0.4, (-6, 0, -8)), (0.8, (-6, 0, 8)))
    if poten4:
        loop.update(z9.poten(26, 0.8))
        blij.update(z9.poten(20, 0.8))
    if benen2:
        loop.update({"leg_l": zwaai(30, 0.8), "leg_r": zwaai(-30, 0.8)})
        blij.update({"leg_l": zwaai(40, 0.4), "leg_r": zwaai(-40, 0.4)})
    if {"arm_l", "arm_r"} <= b:
        idle.update({"arm_l": zwaai(3, 2.8), "arm_r": zwaai(-3, 2.8)})
        loop.update({"arm_l": zwaai(-20, 0.8), "arm_r": zwaai(20, 0.8)})
        blij.update({"arm_r": R((0, (0, 0, 120)), (0.2, (0, 0, 150)), (0.4, (0, 0, 120)), (0.6, (0, 0, 150)), (0.8, (0, 0, 120)))})
    if {"vleugel_l", "vleugel_r"} <= b:
        idle.update(z10.fladder(14 if vlieg else 6, 1.2 if not vlieg else 0.6, 4))
        loop.update(z10.fladder(36, 0.4, 4))
        blij.update(z10.fladder(40, 0.4, 4))
    if "tail" in b:
        idle["tail"] = zwaai(10, 1.4, 1)
        loop["tail"] = zwaai(16, 0.8, 1)
        blij["tail"] = zwaai(30, 0.2, 1)
    an = {"idle": anim(2.8, idle), "loop": anim(0.8, loop), "blij": anim(0.8, blij)}
    lijf = "body" if "body" in b else "root"
    an["aanval"] = eens(0.6, {lijf: RP([(0, N0), (0.2, (-10, 0, 0)), (0.35, (18, 0, 0)), (0.6, N0)], [(0, N0), (0.2, (0, 0, 1.5)), (0.35, (0, 0, -3)), (0.6, N0)])})
    an["speciaal"] = eens(1.0, {lijf: RS([(0, N0), (0.3, (-18, 0, 0)), (0.8, (-18, 0, 0)), (1.0, N0)], [(0, E1), (0.3, (1.08, 1.08, 1.08)), (0.8, (1.08, 1.08, 1.08)), (1.0, E1)])})
    an["ram"] = eens(0.8, {lijf: RP([(0, N0), (0.15, (-8, 0, 0)), (0.3, (24, 0, 0)), (0.65, (20, 0, 0)), (0.8, N0)], [(0, N0), (0.3, (0, 0, -5)), (0.8, N0)])})
    an["puf"] = eens(0.8, {lijf: S((0, E1), (0.25, (1.18, .88, 1.18)), (0.5, (.92, 1.12, .92)), (0.8, E1))})
    an["klap"] = copy.deepcopy(an["aanval"])
    an["buig"] = anim(2.0, {lijf: R((0, (40, 0, 0)), (2.0, (40, 0, 0))), **({"hoofd": R((0, (20, 0, 0)), (2.0, (20, 0, 0)))} if "hoofd" in b else {})})
    if {"arm_l", "arm_r"} <= b:
        an["afgifte"] = anim(1.0, {"arm_l": R((0, (-150, 0, 0)), (1.0, (-150, 0, 0))), "arm_r": R((0, (-150, 0, 0)), (1.0, (-150, 0, 0)))})
        an["zakt"] = anim(1.6, {"arm_l": R((0, (-20, 0, 0)), (1.6, (-20, 0, 0))), "arm_r": R((0, (-20, 0, 0)), (1.6, (-20, 0, 0))),
                                lijf: R((0, (12, 0, 0)), (0.8, (14, 0, 0)), (1.6, (12, 0, 0)))})
    return an


# =====================================================================================================================
# A) the creatures
# =====================================================================================================================
UITGEHOLDEN = ["holschaap", "leegkraai", "pijpslang", "pluisspook", "posterschim", "holhond", "holle_wachter"]
MIKAS = ["dorpsteller", "pompknecht", "klerk", "stempelaar", "grijper"]


def wezens(a):
    om = 0
    for naam in UITGEHOLDEN:
        hol, vol = lees(naam + "_hol", naam + "_hol"), lees(naam + "_vol", naam + "_vol")
        echt_doorzichtig(hol)
        gelijk(hol, vol)
        an = a_algemeen(hol, vlieg=naam == "leegkraai", zweef=naam == "pluisspook")
        om += z9.anims_om(an, lambda x, g=hol, v=vol: v if x == "blij" else g)
        for m in (hol, vol):
            print("  ", m["uit"], kubussen(m), schrijf(a, WSUB, m, elite=m is hol))
        anims_schrijf(a, WSUB, naam, an)
    for naam in MIKAS:
        m = lees("mika11_" + naam, naam)
        an = alleen_bestaand(z10.a_persknecht("persknecht"), m)
        extra = a_algemeen(m)
        for k in ("puf", "ram", "buig", "klap"):
            an[k] = extra[k]
        om += z9.anims_om(an, lambda x, g=m: g)
        print("   mika", naam, kubussen(m), schrijf(a, WSUB, m, elite=True))
        anims_schrijf(a, WSUB, naam, an)
    return om


# =====================================================================================================================
# B) the field bosses and their objects
# =====================================================================================================================
def _voorwerp(naam):
    m = nieuw(naam)
    return m, z10.kind(m, "body", "root", (0, 0, 0))


def _herdersbel():
    m, b = _voorwerp("herdersbel")
    kubus(b, (-1, 0, -1), (2, 22, 2), (150, 104, 64))
    kubus(b, (-5, 20, -1), (10, 2, 2), (150, 104, 64))
    kubus(b, (-4, 12, -3), (6, 7, 6), (236, 196, 90), glans=(255, 232, 150))
    kubus(b, (-2, 10, -1), (2, 2, 2), (110, 80, 40))
    return m


def _kraan(dicht):
    m, b = _voorwerp("kraan_dicht" if dicht else "kraan")
    kubus(b, (-3, 0, -3), (6, 10, 6), (110, 112, 120))
    kubus(b, (-1, 10, -1), (2, 4, 2), (84, 86, 96))
    k = (120, 200, 110) if dicht else (200, 60, 60)
    kubus(b, (-6, 14, -1), (12, 2, 2), k, glans=(170, 240, 160) if dicht else (240, 110, 110))
    kubus(b, (-1, 14, -6), (2, 2, 12), k)
    return m


def _druppel():
    m, b = _voorwerp("druppel")
    kubus(b, (-4, 0, -4), (8, 6, 8), (150, 148, 156), glans=(186, 184, 190))
    kubus(b, (-2.5, 6, -2.5), (5, 3, 5), (150, 148, 156))
    kubus(b, (-1, 9, -1), (2, 2, 2), (150, 148, 156))
    for q in (-1, 1):
        kubus(b, (q * 1.6 - .6, 4, -4.2), (1.2, 1.4, .4), (40, 40, 48))
    return m


def _lek(bloem):
    m, b = _voorwerp("lek_bloem" if bloem else "lek")
    kubus(b, (-4, 0, -4), (8, 4, 8), (96, 98, 108))
    kubus(b, (-2, 4, -2), (4, 3, 4), (255, 140, 60) if not bloem else (120, 200, 110), glans=(255, 210, 120) if not bloem else (170, 240, 160))
    if bloem:
        for i, k in enumerate(((255, 170, 200), (250, 220, 110), (255, 255, 255))):
            kubus(b, (-2 + i * 1.6, 8, -1), (1.4, 1.4, 1.4), k)
        kubus(b, (-.4, 7, -.4), (.8, 2, .8), (96, 160, 84))
    return m


def _inktkussen():
    m, b = _voorwerp("inktkussen")
    kubus(b, (-7, 0, -5), (14, 4, 10), (60, 54, 70))
    kubus(b, (-6, 4, -4), (12, 1.4, 8), (255, 110, 180), glans=(255, 170, 210))
    return m


def _lessenaar(koekje):
    m, b = _voorwerp("lessenaar_koekje" if koekje else "lessenaar")
    kubus(b, (-1.5, 0, -1.5), (3, 14, 3), (120, 82, 54))
    kubus(b, (-7, 14, -5), (14, 2, 10), (150, 104, 64), glans=(176, 128, 86))
    kubus(b, (-5, 16, -3), (10, .6, 6), (240, 236, 224))
    if koekje:
        kubus(b, (-2, 16.6, -2), (4, 1.2, 4), (220, 170, 100), glans=(246, 210, 150))
    return m


VOORWERPEN = {"herdersbel": _herdersbel, "kraan": lambda: _kraan(False), "kraan_dicht": lambda: _kraan(True), "druppel": _druppel,
              "lek": lambda: _lek(False), "lek_bloem": lambda: _lek(True), "inktkussen": _inktkussen, "lessenaar": lambda: _lessenaar(False),
              "lessenaar_koekje": lambda: _lessenaar(True)}
# object entity -> (its animation file name, the looks it uses)
DOEL_ANIMS = ["kudde_herdersbel", "grote_pomp_kraan", "grote_pomp_druppel", "grote_pomp_lek", "stempelkolos_inktkussen", "stempelkolos_lessenaar",
              "vingerwacht_beeld", "vingerwacht_sokkel", "kudde_schaap"]
VINGERS = [("vr_z3_baas_piepvel", "vadsrijk/z3bazen/piepvel.png", 3.0), ("vr_z6raid_baas_ringeling", "vadsrijk/z6raid/ringeling.png", 4.0),
           ("vr_z8raid_brie", "vadsrijk/z8raid/brie.png", 4.4), ("vr_z7_baas_wijsneus", "vadsrijk/z7raid/wijsneus.png", 4.4),
           ("vr_zone10_npc_drukduim", "entity/vr_zone10_npc_drukduim.png", 7.0)]


def _steen_kopie(a, geo_naam, tex_pad, uit, hoog, seed):
    """A model of the mod itself (already in GeckoLib's order: copied, not turned), scaled to its height, its texture turned to grey stone."""
    with open(os.path.join(a, "geckolib", "models", "entity", geo_naam + ".geo.json"), encoding="utf-8") as f:
        geo = json.load(f)
    g = geo["minecraft:geometry"][0]
    top = max([c["origin"][1] + c["size"][1] for b in g["bones"] for c in b.get("cubes", [])] + [1e-3])
    s = hoog * 16 / top
    for b in g["bones"]:
        b["pivot"] = [v * s for v in b["pivot"]]
        for c in b.get("cubes", []):
            c["origin"] = [v * s for v in c["origin"]]
            c["size"] = [v * s for v in c["size"]]
            if "pivot" in c:
                c["pivot"] = [v * s for v in c["pivot"]]
            if "inflate" in c:
                c["inflate"] = c["inflate"] * s
    d = g["description"]
    d["identifier"] = "geometry.guhs_zone11_" + uit
    d["visible_bounds_width"] = max(d.get("visible_bounds_width", 2), int(hoog * 1.5) + 2)
    d["visible_bounds_height"] = max(d.get("visible_bounds_height", 2), int(hoog) + 2)
    z10._json(os.path.join(a, "geckolib", "models", "entity", *BSUB.split("/"), uit + ".geo.json"), geo)
    px = np.asarray(Image.open(os.path.join(a, "textures", tex_pad)).convert("RGBA")).astype(float)
    rng = np.random.default_rng(seed)
    gr = px[..., :3].mean(2, keepdims=True) / 255
    px[..., :3] = np.array((150, 148, 146)) * (.55 + .6 * gr) + rng.normal(0, 5, px.shape[:2] + (1,))
    tpad = os.path.join(a, "textures", *BSUB.split("/"), uit + ".png")
    os.makedirs(os.path.dirname(tpad), exist_ok=True)
    Image.fromarray(np.clip(px, 0, 255).astype(np.uint8)).save(tpad, optimize=True)
    return len([c for b in g["bones"] for c in b.get("cubes", [])])


def bazen(a):
    om = 0
    # Leegwol
    hol, vol = lees("leegwol_hol", "leegwol_hol"), lees("leegwol_vol", "leegwol_vol")
    echt_doorzichtig(hol)
    gelijk(hol, vol)
    an = a_algemeen(hol)
    an["walk"] = an.pop("loop")
    an["blaat"] = eens(1.0, {"hoofd": R((0, N0), (0.3, (-30, 0, 0)), (0.7, (-30, 0, 0)), (1.0, N0))})
    an["storm"] = eens(2.0, {"body": R((0, N0), (0.3, (14, 0, 0)), (1.8, (14, 0, 0)), (2.0, N0)), **z9.poten(40, 0.5)})
    om += z9.anims_om(an, lambda x, g=hol, v=vol: v if x == "blij" else g)
    for m in (hol, vol):
        print("   baas", m["uit"], kubussen(m), schrijf(a, BSUB, m))
    anims_schrijf(a, BSUB, "kudde", an)
    # the sheep of the flock (the creature's own looks, in this folder)
    sh, sv = lees("holschaap_hol", "schaap_hol"), lees("holschaap_vol", "schaap_vol")
    echt_doorzichtig(sh)
    gelijk(sh, sv)
    an = a_algemeen(sh)
    om += z9.anims_om(an, lambda x, g=sh: g)
    for m in (sh, sv):
        schrijf(a, BSUB, m)
    anims_schrijf(a, BSUB, "kudde_schaap", {"idle": an["loop"]})
    # De Grote Pomp: the beam nods
    pv, ps = lees("grote_pomp_vadst", "grote_pomp_vadst"), lees("grote_pomp_stil", "grote_pomp_stil")
    vrolijker(ps)
    gelijk(pv, ps)
    an = {"idle": anim(2.4, {"balk": R((0, (8, 0, 0)), (1.2, (-8, 0, 0)), (2.4, (8, 0, 0)))}),
          "walk": anim(2.4, {"balk": R((0, (8, 0, 0)), (1.2, (-8, 0, 0)), (2.4, (8, 0, 0)))}),
          "klap": eens(0.9, {"balk": R((0, N0), (0.4, (-20, 0, 0)), (0.6, (24, 0, 0)), (0.9, N0))}),
          "zuig": anim(0.6, {"balk": R((0, (16, 0, 0)), (0.3, (18, 0, 0)), (0.6, (16, 0, 0)))}),
          "stoom": eens(0.8, {"root": S((0, E1), (0.3, (1.03, .98, 1.03)), (0.8, E1))}),
          "stil": anim(2.0, {"balk": R((0, (-6, 0, 0)), (2.0, (-6, 0, 0)))}),
          "blij": anim(3.0, {"balk": R((0, (-14, 0, 0)), (2.6, (-14, 0, 0)), (2.8, (-10, 0, 0)), (3.0, (-14, 0, 0)))})}
    om += z9.anims_om(an, lambda x, g=pv: g)
    for m in (pv, ps):
        print("   baas", m["uit"], kubussen(m), schrijf(a, BSUB, m))
    anims_schrijf(a, BSUB, "grote_pomp", an)
    # De Stempelkolos: the arm
    kv, kh = lees("stempelkolos_vadst", "stempelkolos_vadst"), lees("stempelkolos_hart", "stempelkolos_hart")
    gelijk(kv, kh)
    an = {"idle": anim(3.0, {"arm": R((0, (0, 0, 3)), (1.5, (0, 0, -3)), (3.0, (0, 0, 3)))}), "walk": anim(3.0, {"arm": R((0, N0), (3.0, N0))}),
          "stempel": eens(0.5, {"arm": S((0, E1), (0.15, (1.05, .9, 1.05)), (0.5, E1))}), "inkt": eens(1.0, {"arm": R((0, N0), (0.5, (0, 30, 0)), (1.0, N0))}),
          "vast": anim(1.0, {"arm": R((0, (0, 0, 4)), (0.5, (0, 0, -4)), (1.0, (0, 0, 4)))}),
          "aarzel": anim(2.0, {"arm": R((0, (0, 0, 6)), (1.0, (0, 0, -6)), (2.0, (0, 0, 6)))}),
          "blij": anim(1.6, {"arm": R((0, (0, 0, 8)), (0.8, (0, 0, -8)), (1.6, (0, 0, 8)))})}
    om += z9.anims_om(an, lambda x, g=kv: g)
    for m in (kv, kh):
        print("   baas", m["uit"], kubussen(m), schrijf(a, BSUB, m))
    anims_schrijf(a, BSUB, "stempelkolos", an)
    # De Vingerwacht: the five statues in stone (the mod's own models, scaled to their height) and the plinths
    for i, (geo, tex, hoog) in enumerate(VINGERS):
        try:
            print("   vinger", i, _steen_kopie(a, geo, tex, f"vinger{i}", hoog, i))
        except FileNotFoundError as e:
            print("zone11_modellen: no model for vinger", i, e)
    stil = {"idle": anim(4.0, {}), "walk": anim(4.0, {}), "blij": anim(4.0, {}), "beweeg": eens(0.6, {})}
    anims_schrijf(a, BSUB, "vingerwacht", stil)
    anims_schrijf(a, BSUB, "vingerwacht_beeld", {"idle": anim(4.0, {})})
    for i in range(5):
        for bloei in (False, True):
            m = lees(f"vingersokkel{i}" + ("_bloei" if bloei else ""), f"vingersokkel{i}" + ("_bloei" if bloei else ""))
            schrijf(a, BSUB, m)
    anims_schrijf(a, BSUB, "vingerwacht_sokkel", {"idle": anim(4.0, {})})
    # the objects
    for naam, f in VOORWERPEN.items():
        m = f()
        print("   ding", naam, kubussen(m), schrijf(a, BSUB, m, gloed=(lambda px: (px[..., 0] > 230) & (px[..., 1] < 160)) if naam == "lek" else None))
    for naam in ("kudde_herdersbel", "grote_pomp_kraan", "grote_pomp_druppel", "grote_pomp_lek", "stempelkolos_inktkussen", "stempelkolos_lessenaar"):
        i = anim(2.0, {"body": S((0, E1), (1.0, (1.03, 1.03, 1.03)), (2.0, E1))})
        anims_schrijf(a, BSUB, naam, {"idle": i, "klop": eens(0.4, {"body": S((0, E1), (0.1, (1.15, .85, 1.15)), (0.4, E1))})})
    return om


# =====================================================================================================================
# C) the pets
# =====================================================================================================================
PETS = ["bloeilammetje", "pompmuisje", "stempelpootje", "kleurvlekje", "roze_maantje"]


def pets(a):
    om = 0
    for pet in PETS:
        m = lees("pet_" + pet, "huisdier_" + pet)
        g = a_algemeen(m, zweef=pet in ("roze_maantje", "kleurvlekje"))
        an = {"idle": g["idle"], "hop": g["loop"], "sprong": eens(0.7, {"root": P((0, N0), (0.35, (0, 4, 0)), (0.7, N0))})}
        om += z9.anims_om(an, lambda x, gg=m: gg)
        roze = (lambda px: (px[..., 0] > 200) & (px[..., 1] < 200) & (px[..., 2] > 150)) if pet == "roze_maantje" else None
        print("   pet", pet, kubussen(m), schrijf(a, WSUB, m, gloed=roze))
        anims_schrijf(a, WSUB, "huisdier_" + pet, an)
    return om


# =====================================================================================================================
# D) the NPC figures of the cast (vr_zone11_npc_<rol>)
# =====================================================================================================================
ROLLEN = {
    "kaarsvet": ("npc11_kaarsvet", None), "ploeter": ("npc11_ploeter", 0.72), "opa_zucht": ("npc11_opa_zucht", None), "tuitje": ("npc11_tuitje", 0.72),
    "pikhouweel": ("npc11_pikhouweel", None), "moeder_kwast": ("npc11_moeder_kwast", None), "nogsteeds": ("npc11_nogsteeds", 1.15),
    "krabbel": ("npc11_krabbel", 0.72), "leerdammer": ("npc11_leerdammer", None), "edammer": ("npc11_edammer", None),
    "mevrouw_volgende": ("npc11_mevrouw_volgende", None), "kind_verrekijker": ("npc11_kind_verrekijker", 0.72),
    "bezette_guh": ("npc11_bezette_guh", None), "bezette_guh_bevrijd": ("npc11_bezette_guh_bevrijd", None),
    "mika_pompknecht": ("mika11_pompknecht", 0.7), "mika_klerk": ("mika11_klerk", 0.9), "mika_stempelaar": ("mika11_stempelaar", 0.85),
    "mika_grijper": ("mika11_grijper", 0.6), "mika_dorpsteller": ("mika11_dorpsteller", 0.9),
}
MATEN = []


def npcs(a):
    om = 0
    MATEN.clear()
    modellen_ = {rol: lees(bron, "vr_zone11_npc_" + rol) for rol, (bron, _s) in ROLLEN.items()}
    gelijk(modellen_["bezette_guh"], modellen_["bezette_guh_bevrijd"])
    for rol, m in modellen_.items():
        an = alleen_bestaand(z10.npc_anims(rol), m)
        om += z9.anims_om(an, lambda x, g=m: g)
        top = bovenkant(m) / 16
        s = ROLLEN[rol][1] if ROLLEN[rol][1] is not None else round(min(0.95, 2.25 / top), 2)
        print("   npc", rol, kubussen(m), schrijf(a, None, m, entity_root=True), "top %.2f x %.2f" % (top, s))
        anims_schrijf(a, None, "vr_zone11_npc_" + rol, an, entity_root=True)
        breedte = max(max(abs(c["origin"][0]), abs(c["origin"][0] + c["size"][0])) for b in m["bones"] for c in b["cubes"]) * 2 / 16 * s
        hoog = top * s
        MATEN.append((rol, s, round(min(max(0.8, breedte * .7), 3.4), 1), round(min(hoog, 1.95) if hoog < 2.8 else hoog * .92, 2), round(top * s, 2)))
    os.makedirs(os.path.dirname(JAVA_MATEN), exist_ok=True)
    with open(JAVA_MATEN, "w", encoding="utf-8", newline="\n") as f:
        f.write("package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren;\n\n")
        f.write("/** GENERATED by tools/features/zone11_modellen.py: scale, hitbox width and height, top of the model per figure (the role, model vr_zone11_npc_<rol>). */\n")
        f.write("final class Z11FigurenMaten {\n    private Z11FigurenMaten() {\n    }\n\n    static void vul() {\n")
        for rol, s, b, h, t in MATEN:
            f.write(f'        Z11Figuren.soort("{rol}", {s:g}f, {b:g}f, {h:g}f, {t:.2f}f);\n')
        f.write("    }\n}\n")
    return om


# =====================================================================================================================
# E) the non-enemies (the client draws <soort>_mager or <soort>_rond; animations figuur_<soort>)
# =====================================================================================================================
def _grijs_bot(img, sterk=0.85, donker=0.8):
    a = np.asarray(img.convert("RGBA")).astype(float)
    g = a[..., :3].mean(2, keepdims=True)
    a[..., :3] = (a[..., :3] * (1 - sterk) + (g * .75 + 40) * sterk) * donker
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))


def _ribbels(img):
    """The skinny mouse clearer (round 13): darker grey with thin rib lines across its fur."""
    a = np.asarray(img.convert("RGBA")).copy()
    h = a.shape[0]
    for y in range(2, h, 4):
        rij = a[y]
        vol = rij[..., 3] > 0
        rij[vol, :3] = (rij[vol, :3] * 0.6).astype(np.uint8)
    return Image.fromarray(a)


def figuren(a):
    om = 0
    # the guhs: the concept's occupied guh (hollow: see-through) and the freed one
    for soort, hol in (("holle_guh", True), ("gegrepen_guh", False)):
        mager, rond = lees("npc11_bezette_guh", soort + "_mager"), lees("npc11_bezette_guh_bevrijd", soort + "_rond")
        if hol:
            echt_doorzichtig(mager, 140)
        else:
            grauw(mager, 0.5)
        gelijk(mager, rond)
        an = alleen_bestaand(z10.npc_anims("x"), mager)
        om += z9.anims_om(an, lambda x, g=mager: g)
        for m in (mager, rond):
            schrijf(a, FSUB, m)
        anims_schrijf(a, FSUB, "figuur_" + soort, an)
    # the Blub and the mouse: the mod's own models, grey and skinny (the client draws them narrow) or round
    for soort, geo, tex, anims in (("magere_blub", "pp_npc_blub", "pp_npc_blub_normal.png", "pp_npc_blub"),
                                   ("mager_muisje", "pieppiepmuisje", "pieppiepmuisje.png", "pieppiepmuisje")):
        for vorm in ("mager", "rond"):
            doel = os.path.join(a, "geckolib", "models", "entity", *FSUB.split("/"), f"{soort}_{vorm}.geo.json")
            os.makedirs(os.path.dirname(doel), exist_ok=True)
            shutil.copyfile(os.path.join(a, "geckolib", "models", "entity", geo + ".geo.json"), doel)
            img = Image.open(os.path.join(a, "textures", "entity", tex)).convert("RGBA")
            if vorm == "mager":
                img = _grijs_bot(img)
                if soort == "mager_muisje":
                    img = _ribbels(img)
            tpad = os.path.join(a, "textures", *FSUB.split("/"), f"{soort}_{vorm}.png")
            os.makedirs(os.path.dirname(tpad), exist_ok=True)
            img.save(tpad, optimize=True)
        bron = os.path.join(a, "geckolib", "animations", "entity", anims + ".animation.json")
        doel = os.path.join(a, "geckolib", "animations", "entity", *FSUB.split("/"), f"figuur_{soort}.animation.json")
        os.makedirs(os.path.dirname(doel), exist_ok=True)
        shutil.copyfile(bron, doel)
    return om


# =====================================================================================================================
# F) gear: icons and worn looks
# =====================================================================================================================
GEBREID = {"r": ((168, 64, 70), (255, 214, 120)), "j": ((70, 96, 140), (255, 214, 120)), "m": ((140, 100, 160), (255, 214, 120))}
VERF = {"r": ((236, 120, 80), (255, 90, 90)), "j": ((90, 190, 140), (255, 90, 90)), "m": ((240, 150, 200), (255, 90, 90))}
GOUD = {"r": ((236, 196, 90), (255, 140, 190)), "j": ((236, 196, 90), (140, 200, 255)), "m": ((236, 196, 90), (206, 150, 255))}
LOS = {"veldbazenset_wolcape": ("cape", (250, 236, 240), (255, 150, 196)), "veldbazenset_buiswanten": ("handschoenen", (110, 112, 120), (255, 150, 196)),
       "veldbazenset_inktring": ("ring", (60, 54, 70), (255, 110, 180)), "veldbazenset_steenlaarzen": ("voeten", (150, 148, 146), (96, 160, 84)),
       "krijtring": ("ring", (236, 232, 226), (255, 150, 196)), "pluisring": ("ring", (240, 240, 244), (200, 200, 210)),
       "sleutelketting": ("ketting", (196, 116, 74), (255, 214, 120)), "kleurpotoorbel": ("oorbel", (200, 230, 240), (255, 120, 170)),
       "feestlintje": ("armband", (255, 140, 190), (250, 220, 110))}
STOF = {"verzetsset": "leather", "bevrijdersset": "iron", "zone11_raid_welgenoeg": "gold", "veldbazenset": "iron"}


def _stuk_info(basis):
    for s, kleuren in (("verzetsset", GEBREID), ("bevrijdersset", VERF)):
        if basis.startswith(s + "_"):
            deel, k = basis[len(s) + 1:].rsplit("_", 1)
            return SOORT[deel], kleuren[k][0], kleuren[k][1], s
    if basis in LOS:
        return LOS[basis][0], LOS[basis][1], LOS[basis][2], "veldbazenset" if basis.startswith("veldbazenset") else None
    return None


def _kwasttop(d):
    d.rect(10, 1, 13, 6, (150, 104, 64))
    d.rect(9, 0, 14, 2, (255, 120, 170))


def _notentop(d):
    d.rect(10, 2, 12, 7, (255, 214, 120))
    d.px(13, 1, (255, 214, 120))
    d.px(9, 6, (60, 54, 58))


WAPEN_ICOON = {"kelderzwaard": lambda: zwaard((200, 204, 214), (255, 214, 120)), "pompsleutel": lambda: knots((110, 112, 120), (200, 60, 60)),
               "formulierboog": lambda: boog((150, 104, 64), (255, 150, 196)), "stempelkruisboog": lambda: kruisboog((120, 82, 54), (255, 110, 180)),
               "kleurkwast": lambda: staf(_kwasttop), "liedjesstaf": lambda: staf(_notentop)}
BAAS_ICOON = {
    "zone11_baas_wolplukje": lambda: z4.nieuw_icoon("cape", (250, 236, 240), (255, 150, 196), 11301),
    "zone11_baas_herdersstaf": lambda: staf(_notentop), "zone11_baas_jaknikker": lambda: knots((96, 98, 108), (255, 176, 150)),
    "zone11_baas_knikmoer": lambda: z2.sieraad_icoon("ring", (150, 154, 168), (255, 176, 150), 11302),
    "zone11_baas_stempelkussen": lambda: z2.sieraad_icoon("ketting", (60, 54, 70), (255, 110, 180), 11303),
    "zone11_baas_goedzokruisboog": lambda: kruisboog((120, 82, 54), (255, 110, 180)), "zone11_baas_wijsvingerzwaard": lambda: zwaard((150, 148, 146), (96, 160, 84)),
    "zone11_baas_vingersteentje": lambda: z2.sieraad_icoon("oorbel", (150, 148, 146), (255, 170, 200), 11304),
}
TROFEEEN = {"kudde": (250, 236, 240), "grote_pomp": (255, 176, 150), "stempelkolos": (255, 110, 180), "vingerwacht": (150, 148, 146)}


def iconen(a, w=vw._schrijf_json):
    n = 0
    for i, basis in enumerate(alle_stukken()):
        if basis in WAPEN_ICOON:
            z9._item(a, w, item_pad(basis), f"{WSUB}/{basis}", WAPEN_ICOON[basis](), handheld=True)
            n += 1
            continue
        info = _stuk_info(basis)
        if info is None:
            continue
        soort, kl, acc, _s = info
        if soort in ("hoofd", "borst", "benen", "voeten"):
            ic = vw.icoon(soort, kl, acc, None, 11200 + i)
        elif soort in ("ring", "ketting", "oorbel"):
            ic = z2.sieraad_icoon(soort, kl, acc, 11200 + i)
        else:
            ic = z4.nieuw_icoon(soort, kl, acc, 11200 + i)
        z9._item(a, w, item_pad(basis), f"{WSUB}/{basis}", ic)
        n += 1
    for t, maker in BAAS_ICOON.items():
        z9._item(a, w, "vr_" + t, f"{BSUB}/{t}", maker(), handheld=t.endswith(("staf", "nikker", "boog", "zwaard")))
        n += 1
    for i, (b, kl) in enumerate(TROFEEEN.items()):
        z9._item(a, w, f"vr_zone11_baas_trofee_{b}", f"{BSUB}/trofee_{b}", z3.trofee_icoon(kl, 11310 + i))
        n += 1
    z9._item(a, w, "vr_zone11_geefmandje", f"{WSUB}/geefmandje", z4.nieuw_icoon("armband", (200, 150, 90), (255, 150, 196), 11320))
    return n + 1


def uiterlijken(a, w=vw._schrijf_json):
    """The worn looks of the armour pieces: zone 9's tinted vanilla shapes in this set's colours (zone10_modellen._vorm)."""
    n = 0
    for basis in alle_stukken():
        info = _stuk_info(basis)
        if info is None or info[0] not in ("hoofd", "borst", "benen", "voeten"):
            continue
        soort, kl, acc, s = info
        stof = STOF.get(s or "", "iron")
        uid = item_pad(basis)
        w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}], "humanoid_leggings": [{"texture": "guhs:" + uid}]}})
        for laag in ("humanoid", "humanoid_leggings"):
            v = z10._vorm(a, laag, stof, soort)
            if v is None:
                continue
            l, alpha = v
            rgb = np.array(kl, float) * l
            if soort == "hoofd" and laag == "humanoid" and s == "verzetsset":   # (a little candle on the cap)
                rgb[0:2, 11:13] = (255, 214, 120)
            doel = os.path.join(a, "textures", "entity", "equipment", laag, uid + ".png")
            os.makedirs(os.path.dirname(doel), exist_ok=True)
            Image.fromarray(np.dstack([np.clip(rgb, 0, 255), alpha]).astype(np.uint8)).save(doel)
            n += 1
    return n


# =====================================================================================================================
def modellen(a, delen=None):
    """Every model, texture and animation (only with the concept folder)."""
    if not os.path.isdir(CONCEPT):
        print("zone11_modellen: no concept folder, models stay as they are:", CONCEPT)
        return
    om = 0
    for deel, f in (("wezens", wezens), ("bazen", bazen), ("pets", pets), ("npc", npcs), ("figuren", figuren)):
        if not delen or deel in delen:
            om += f(a) or 0
    print("   ", om, "keyframes in GeckoLib's order;", z9.OMGEREKEND[0], "rotations about two or more axes converted; glowmasks", GEGLOEID)


if __name__ == "__main__":
    A = os.path.join("src", "main", "resources", "assets", "guhs")
    delen = [x.split("=")[1] for x in sys.argv if x.startswith("alleen=")]
    modellen(A, delen)
    if not delen or "iconen" in delen:
        print("icons:", iconen(A), "worn looks:", uiterlijken(A))
