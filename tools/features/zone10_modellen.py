"""
Zone 10 De Holle Berg, slices wezens + bazen: the ASSETS (a helper module, not a feature; the texts are in vadsrijk_zone10_wezens.py /
vadsrijk_zone10_bazen.py, which import the name tables of this module).

  * The models are the APPROVED concept models (renders-holleberg/_bron/wezens/modellen). The concept's own code (g_wezen10, g_baas10,
    g_dier10, g_npc10) is run again in memory with its particle helpers (dust, hearts, steam) switched off: the game draws those as
    particles. Without that folder the saved models are read; without either, the files in src/main/resources stay as they are.
  * Creatures: two looks per kind (<naam> grey, <naam>_blij) on the same bones and one animation file; the four Persknecht kinds are one
    mika with another thing in the hand. Grey looks get an _elite texture, glowing parts a _glowmask texture.
  * Bosses (De Grote Boorworm, De Kristalreus, Het Bergeshart) + their objects; the five pets; the NPC figures of the cast
    (vr_zone10_npc_<rol>) + Z10FigurenMaten.java; gear icons and worn looks.
  * Rotation order: concept X*Y*Z, GeckoLib Z*Y*X: converted exactly once (z9.pak for bones/boxes, z9.anims_om for keyframes).

Standalone (from the worktree root): PYTHONPATH="tools;tools/features" python tools/features/zone10_modellen.py [alleen=<deel>]
(deel: wezens, bazen, pets, npc, iconen, uiterlijken)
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
    from features import vadsrijk_z3_wezens as z3
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_vfx as tvfx
    from features import vadsrijk_z9wezens as z9
    from features.vadsrijk_economie import zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kruisboog
    from features.vadsrijk_z3_systemen import knots
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_vfx as tvfx
    from features import vadsrijk_z9wezens as z9
    from features.vadsrijk_economie import zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kruisboog
    from features.vadsrijk_z3_systemen import knots

kf, anim, anim_bestand = vw.kf, vw.anim, vw.anim_bestand
R, P, S, RP, RS, zwaai, op, eens, _heen = z9.R, z9.P, z9.S, z9.RP, z9.RS, z9.zwaai, z9.op, z9.eens, z9._heen
N0, E1 = z9.N0, z9.E1
D = z9.D
WSUB = "vadsrijk/zone10/wezens"
BSUB = "vadsrijk/zone10/bazen"
_PROJ = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", ".."))
CODE = os.environ.get("GUHS_Z10_MODELLEN") or os.path.join(_PROJ, "renders-holleberg", "_bron", "wezens")
CONCEPT = os.path.join(CODE, "modellen")
JAVA_MATEN = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone10", "wezens", "figuren", "Z10FigurenMaten.java")


# =====================================================================================================================
# the concept: its own code in memory (particles off), else the saved files
# =====================================================================================================================
_code = {}


def code():
    """The concept modules (g_wezen10, g_baas10, g_dier10, g_npc10) with dust, hearts and steam switched off; None when unavailable."""
    if "mods" in _code:
        return _code["mods"]
    mods = None
    try:
        if CODE not in sys.path:
            sys.path.insert(0, CODE)
        sys.dont_write_bytecode = True
        import hkit
        import g_wezen10
        import g_baas10
        import g_dier10
        import g_npc10
        niks = lambda *a, **k: None
        for mod in (hkit, g_wezen10, g_baas10, g_dier10, g_npc10):
            mod.hartje = niks                                   # (hearts: particles in the game)
        g_wezen10.stof = niks                                   # (dust clouds)
        g_wezen10.hartjes = niks
        mods = {"W": g_wezen10, "B": g_baas10, "D": g_dier10, "N": g_npc10, "hkit": hkit}
    except Exception as e:                                      # (no concept code: the saved models)
        print("zone10_modellen: concept code not usable, saved models instead:", e)
    _code["mods"] = mods
    return mods


class _ZonderWalm:
    """While the Boorworm is built: the grey puffs of steam from his exhausts are not boxes (particles in the game)."""
    WALM = {(126, 124, 130), (140, 138, 144)}

    def __init__(self, model_klasse):
        self.k = model_klasse

    def __enter__(self):
        self.oud = self.k.blob
        oud, walm = self.oud, self.WALM

        def blob(m, bone, c, s, kleur, *a, **kw):
            if tuple(int(v) for v in kleur) in walm:
                return None
            return oud(m, bone, c, s, kleur, *a, **kw)
        self.k.blob = blob

    def __exit__(self, *a):
        self.k.blob = self.oud


def uit_code(k, uit):
    m = z9.lees(k.naam, k.geo(), Image.fromarray(np.clip(k.textuur(), 0, 255).astype(np.uint8)).convert("RGBA"))
    m["uit"] = uit
    return m


def uit_bestand(bron, uit):
    with open(os.path.join(CONCEPT, bron + ".geo.json"), encoding="utf-8") as f:
        geo = json.load(f)
    m = z9.lees(bron, geo, Image.open(os.path.join(CONCEPT, bron + ".png")))
    m["uit"] = uit
    return m


def concept(bron, uit, maker=None):
    """bron = the saved model's name; maker(mods) builds it with the concept code (preferred)."""
    mods = code()
    if mods is not None and maker is not None:
        return uit_code(maker(mods), uit)
    return uit_bestand(bron, uit)


def boorworm_maker(blij):
    def f(mods):
        import mountkit
        with _ZonderWalm(mountkit.Model):
            return mods["B"].boorworm(blij)
    return f


# =====================================================================================================================
# model helpers
# =====================================================================================================================
bot, doos, kubussen, gelijk = z9.bot, z9.doos, z9.kubussen, z9.gelijk


def kind(m, naam, ouder, pivot, rotation=None):
    return z9._kind(m, naam, ouder, pivot, rotation)


def vlakken(m):
    for b in m["bones"]:
        for c in b["cubes"]:
            for f, a in c["vlak"].items():
                yield c, f, a


def kleur_om(m, f):
    """Every face's pixels through f(rgb float array HxWx3) -> rgb."""
    for c, face, a in list(vlakken(m)):
        rgb = a[..., :3].astype(float)
        c["vlak"][face] = np.dstack([np.clip(f(rgb), 0, 255), a[..., 3:4].astype(float)]).astype(np.uint8)


def grauw(m, sterk=0.72, seed=7):
    """Like the concept's grauw: the colour out, a little darker, some dust spots."""
    rng = np.random.default_rng(seed)

    def f(rgb):
        g = rgb.mean(2, keepdims=True)
        return rgb * (1 - sterk) + (g * .70 + 40) * sterk
    kleur_om(m, f)
    for c, face, a in list(vlakken(m)):
        h, w = a.shape[:2]
        if h * w > 150:
            for _ in range(max(1, h * w // 1800)):
                cx, cy, rx, ry = rng.uniform(0, w), rng.uniform(0, h), rng.uniform(3, 8), rng.uniform(2, 5)
                yy, xx = np.mgrid[0:h, 0:w]
                msk = ((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2 < 1
                a = a.copy()
                a[msk, :3] = (a[msk, :3] * .65 + np.array([96, 94, 100]) * .35).astype(np.uint8)
                c["vlak"][face] = a


def tint(m, doel, licht=1.0):
    """Recolour towards one colour, keeping light and dark."""
    d = np.array(doel, float)

    def f(rgb):
        l = rgb.mean(2, keepdims=True) / 150.0
        return d * l * licht
    kleur_om(m, f)


def bones_zonder(m, *namen):
    for n in namen:
        b = bot(m, n)
        if b is not None:
            b["cubes"] = []


def kubus(bone, o, s, k, glans=None):
    """A plain box (z9.doos) with an optional highlight on top."""
    z9.doos(bone, [round(v, 3) for v in o], [round(v, 3) for v in s], k)
    if glans is not None:
        bone["cubes"][-1]["vlak"]["up"][..., :3] = np.array(glans, np.uint8)
    return bone["cubes"][-1]


def nieuw(naam):
    m = {"naam": naam, "uit": naam, "bones": [{"name": "root", "pivot": [0, 0, 0], "cubes": []}]}
    return m


def ogen(bone, x, y, z, w=1.2, h=1.4, k=(30, 24, 36), glans=True):
    for q in (-1, 1):
        c = kubus(bone, (x + q * w * 1.3 - w / 2, y, z), (w, h, 0.4), k)
        if glans:
            c["vlak"]["north"][:max(1, int(h * D * .35)), :max(1, int(w * D * .4)), :3] = 250


def bovenkant(m):
    return max(c["origin"][1] + c["size"][1] for b in m["bones"] for c in b["cubes"])


# =====================================================================================================================
# glowmasks: only the glowing pixels opaque (rules on hue / saturation / brightness of the packed texture)
# =====================================================================================================================
def _hsv(img):
    a = np.asarray(img.convert("RGBA")).astype(float)
    rgb = a[..., :3] / 255
    mx, mn = rgb.max(2), rgb.min(2)
    v, s = mx, np.where(mx > 0, (mx - mn) / np.maximum(mx, 1e-6), 0)
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    d = np.maximum(mx - mn, 1e-6)
    h = np.where(mx == r, ((g - b) / d) % 6, np.where(mx == g, (b - r) / d + 2, (r - g) / d + 4)) * 60
    return h, s, v, a[..., 3]


def gloed_regel(*regels):
    """regels: (hue from, hue to, min saturation, min brightness); a pixel glows when one rule holds."""
    def f(img):
        h, s, v, al = _hsv(img)
        m = np.zeros(h.shape, bool)
        for h0, h1, s0, v0 in regels:
            inh = (h >= h0) & (h <= h1) if h0 <= h1 else (h >= h0) | (h <= h1)
            m |= inh & (s >= s0) & (v >= v0)
        return m & (al > 0)
    return f


KRISTAL = gloed_regel((270, 340, .25, .78), (180, 270, .3, .8), (120, 180, .35, .8))
LAVA = gloed_regel((5, 50, .45, .8))
LAVA_GRAUW = gloed_regel((5, 40, .25, .55))
LAMP = gloed_regel((35, 55, .3, .97))
OGEN = gloed_regel((0, 360, 0, .93))
ROZE_KRISTAL = gloed_regel((290, 350, .2, .75))
GLOED = {
    # look: rule (None = no glowmask)
    "kristalkruiper": gloed_regel((180, 340, .12, .74)), "kristalkruiper_blij": KRISTAL,
    "lavasalamander": LAVA_GRAUW, "lavasalamander_blij": gloed_regel((25, 55, .45, .97)),
    "echootje": OGEN, "echootje_blij": gloed_regel((0, 360, 0, .97)),
    "boorkever": LAMP, "boorkever_blij": LAMP,
    "stofmot_blij": gloed_regel((30, 70, .3, .9), (250, 300, .3, .85)),
    "lichtmotje": gloed_regel((30, 70, .15, .8)), "lichtmotje_blij": gloed_regel((30, 70, .1, .7)),
    "persknecht_stoker": LAVA, "persknecht_stoker_blij": LAVA,
    "boorworm": LAMP, "boorworm_blij": LAMP,
    "kristalreus_blij": gloed_regel((290, 350, .25, .6)), "kristalreus": gloed_regel((290, 350, .15, .75)),
    "bergeshart_blij": ROZE_KRISTAL,
    "koppeling": LAVA, "zingkristal": ROZE_KRISTAL, "warm_glimvis": gloed_regel((150, 220, .3, .75)), "warm_lantaarn": LAMP,
    "huisdier_lichtpitje": gloed_regel((60, 125, .2, .85)), "huisdier_kristalslakje": ROZE_KRISTAL,
}
GEGLOEID = []


def gloedmasker(uit, img):
    regel = GLOED.get(uit)
    if regel is None:
        return None
    m = regel(img)
    if m.mean() < 0.0005:
        return None
    a = np.asarray(img.convert("RGBA")).copy()
    a[~m] = 0
    return Image.fromarray(a)


# =====================================================================================================================
# writing
# =====================================================================================================================
def _maak_pak():
    """z9.pak with wider sheets too (the Kristalreus and Drukduim do not fit 768 wide)."""
    import inspect
    bron = inspect.getsource(z9.pak).replace("(64, 128, 192, 256, 320, 384, 512, 640, 768)", "(64, 128, 192, 256, 320, 384, 512, 640, 768, 1024, 1280, 1536, 2048)")
    assert "2048" in bron, "z9.pak changed: widths not found"
    ns = dict(vars(z9))
    exec(compile(bron, "z9.pak (zone10)", "exec"), ns)
    return ns["pak"]


_breed_pak = _maak_pak()


def pak(m):
    """z9's sheet widths first (up to 768), only wider when a model does not fit."""
    try:
        return z9.pak(m)
    except TypeError:
        return _breed_pak(m)


def _json(pad, obj):
    z9._json(pad, obj)


def schrijf(a, sub, m, elite=False, n=250, entity_root=False):
    """Packs and writes one look: model, texture, elite and glowmask textures."""
    g, img = pak(m)
    g["minecraft:geometry"][0]["description"]["identifier"] = "geometry.guhs_zone10_" + m["uit"]
    if entity_root:
        gpad = os.path.join(a, "geckolib", "models", "entity", m["uit"] + ".geo.json")
        tpad = os.path.join(a, "textures", "entity", m["uit"] + ".png")
    else:
        gpad = os.path.join(a, "geckolib", "models", "entity", *sub.split("/"), m["uit"] + ".geo.json")
        tpad = os.path.join(a, "textures", *sub.split("/"), m["uit"] + ".png")
    _json(gpad, g)
    z9._png(tpad, img, n)
    if elite:
        z9._png(tpad[:-4] + "_elite.png", vw.elite_gloed(img), 32)
    gm = gloedmasker(m["uit"], img)
    if gm is None and os.path.exists(tpad[:-4] + "_glowmask.png"):
        os.remove(tpad[:-4] + "_glowmask.png")   # (an older mask of this look)
    if gm is not None:
        z9._png(tpad[:-4] + "_glowmask.png", gm, 64)
        GEGLOEID.append("%s %.1f%%" % (m["uit"], 100 * (np.asarray(gm)[..., 3] > 0).mean() / max(1e-6, (np.asarray(img.convert("RGBA"))[..., 3] > 0).mean())))
    return img.size


def anims_schrijf(a, sub, naam, anims, entity_root=False):
    pad = os.path.join(a, "geckolib", "animations", "entity", naam + ".animation.json") if entity_root else \
        os.path.join(a, "geckolib", "animations", "entity", *sub.split("/"), naam + ".animation.json")
    _json(pad, anim_bestand(anims))


def alleen_bestaand(anims, m):
    """Drops tracks of bones this model does not have (generic animation sets)."""
    namen = {b["name"] for b in m["bones"]}
    for a in anims.values():
        a["bones"] = {k: v for k, v in a["bones"].items() if k in namen}
    return anims


def controleer(naam, m, anims):
    z9.controleer(naam, m, anims)


# =====================================================================================================================
# animation helpers
# =====================================================================================================================
def spin(as_, t, n=4, richting=1):
    """A full turn about one axis in t seconds (n+1 keys)."""
    v = lambda d: tuple(d if j == as_ else 0 for j in range(3))
    return R(*[(round(i * t / n, 3), v(richting * 360 * i / n)) for i in range(n + 1)])


def hou(*p):
    """A held rotation: the same value over the whole time."""
    return R((0, p), (1, p))


def fladder(a, t, n=4, rust=0.4, as_=2):
    """Both wings flapping, mirrored (vleugel_l negative first)."""
    v = lambda s: tuple(s if j == as_ else 0 for j in range(3))
    return {"vleugel_l": R(*[(round(i * t / n, 3), v(-a if i % 2 else a * rust)) for i in range(n + 1)]),
            "vleugel_r": R(*[(round(i * t / n, 3), v(a if i % 2 else -a * rust)) for i in range(n + 1)])}


def zes_poten(a, t):
    """Six legs, tripod gait: 0l, 1r, 2l against 0r, 1l, 2r (turning about y, lifting about z)."""
    uit = {}
    for i in range(3):
        for zij, q in (("l", 1), ("r", -1)):
            fase = (i % 2 == 0) == (zij == "l")
            s = 1 if fase else -1
            uit[f"leg_{i}{zij}"] = R((0, (0, s * a, 0)), (t / 4, (0, 0, -q * 18 if fase else 0)), (t / 2, (0, -s * a, 0)),
                                     (t * .75, (0, 0, 0 if fase else -q * 18)), (t, (0, s * a, 0)))
    return uit


def vier_poten(a, t):
    return z9.poten(a, t)


def mens_loop(t=1.0, been=30, arm=22):
    return {"leg_l": zwaai(been, t), "leg_r": zwaai(-been, t), "arm_l": zwaai(-arm, t), "arm_r": zwaai(arm, t),
            "body": P((0, N0), (t / 4, (0, .6, 0)), (t / 2, N0), (t * .75, (0, .6, 0)), (t, N0))}


# =====================================================================================================================
# A) the creatures
# =====================================================================================================================
def _w(bron, func, blij):
    return lambda: concept(bron, None, (lambda mods: getattr(mods["W"], func)(blij)))


def _persknecht(blij, soort):
    """One mika, another thing in the right hand."""
    m = concept("persknecht_" + ("blij" if blij else "vadst"), None, lambda mods: mods["W"].persknecht(blij))
    if soort == "persknecht":
        return m
    hand = bot(m, "hand_r")
    steel = next((c for c in hand["cubes"] if abs(c["size"][0] - 1.6) < .05 and abs(c["size"][1] - 12) < .05), None)
    if steel is None:
        steel = max(hand["cubes"], key=lambda c: c["size"][1])
    x, y, z = steel["origin"][0] + .8, steel["origin"][1], steel["origin"][2] + .8   # (bottom middle of the stick)
    top = y + steel["size"][1]
    # the stamp and the flower go; the stick stays (not for the drill)
    hand["cubes"] = [c for c in hand["cubes"] if c is steel] if soort != "boorknecht" else []
    if soort == "persknecht_stoker":       # a coal shovel with a glowing briquette
        kubus(hand, (x - 3, top - 1, z - 3.5), (6, .8, 6), (70, 70, 78))
        kubus(hand, (x - 3, top - .6, z + 2.2), (6, 2.4, .6), (70, 70, 78))
        kubus(hand, (x - 1.6, top - .2, z - 2), (3.2, 2.4, 3.2), (250, 120, 40), glans=(255, 210, 90))
        kubus(hand, (x + .2, top - .2, z - 3), (2, 1.6, 2), (60, 50, 50))
    elif soort == "persknecht_stempelaar":  # a big rubber stamp with a red ink pad
        kubus(hand, (x - 1.2, top - 2, z - 1.2), (2.4, 3, 2.4), (150, 100, 64))
        kubus(hand, (x - 4.5, top + .8, z - 4), (9, 3.4, 8), (176, 120, 80))
        kubus(hand, (x - 4.2, top + 4.2, z - 3.7), (8.4, 1.2, 7.4), (200, 40, 56))
        kubus(hand, (x - 2, top + 5.4, z - 2), (4, 1, 4), (240, 230, 220))
    elif soort == "boorknecht":            # a hand drill: grip + a turning bit on bone "boor"
        kubus(hand, (x - 1.4, y + 1, z - 1.4), (2.8, 6, 2.8), (236, 184, 60))
        kubus(hand, (x - 2.4, y + 6.6, z - 2.4), (4.8, 4, 4.8), (90, 92, 104))
        b = kind(m, "boor", "hand_r", [x, y + 10.6, z])
        for i, (w, h) in enumerate(((3.6, 2.4), (2.8, 2.4), (2.0, 2.4), (1.2, 2.4), (.6, 1.6))):
            kubus(b, (x - w / 2, y + 10.6 + i * 2.4, z - w / 2), (w, h, w), (170 - i * 8, 174 - i * 8, 186 - i * 8))
    return m


def _lichtmotje(blij):
    m = concept("stofmot_" + ("blij" if blij else "vadst"), None, lambda mods: mods["W"].stofmot(blij))
    geel = (255, 236, 170) if blij else (250, 224, 150)
    tint(m, geel, 1.1)
    for c, f, a in list(vlakken(m)):                       # the wings: brighter (they glow)
        pass
    return m


def _druppel(blij):
    m = nieuw("grauwe_druppel")
    k = (255, 150, 196) if blij else (124, 122, 132)
    l = tuple(min(255, int(v * 1.15)) for v in k)
    b = kind(m, "body", "root", (0, 0, 0))
    kubus(b, (-4, 0, -4), (8, 5, 8), k, glans=l)
    kubus(b, (-3, 5, -3), (6, 3, 6), k, glans=l)
    kubus(b, (-2, 8, -2), (4, 2, 4), l)
    kubus(b, (-1, 10, -1), (2, 1.6, 2), l)
    kubus(b, (-4.6, 0, -2.6), (1, 3, 5), k)
    kubus(b, (3.6, 0, -2.6), (1, 3, 5), k)
    ogen(b, 0, 4.6, -4.25, 1.1, 1.4)
    if blij:
        kubus(b, (-1.2, 2.6, -4.25), (2.4, .7, .4), (150, 40, 80))
        kubus(b, (-3.4, 3.4, -4.25), (1.2, .7, .3), (255, 110, 160))
        kubus(b, (2.2, 3.4, -4.25), (1.2, .7, .3), (255, 110, 160))
    else:
        kubus(b, (-1.2, 2.8, -4.25), (2.4, .5, .4), (60, 56, 70))
    return m


def _gruisje(blij):
    m = concept("rotsrol_" + ("blij" if blij else "vadst"), None, lambda mods: mods["W"].rotsrol(blij))
    if not blij:
        kleur_om(m, lambda rgb: rgb * .72)
    return m


def _oude_bok(blij):
    m = uit_bestand("rijdier_rotsbok_a", None)
    bones_zonder(m, "zadel")
    hoofd = bot(m, "hoofd")
    hoofd["cubes"] = [c for c in hoofd["cubes"] if not (z9.kleur(c)[0] > 200 and z9.kleur(c)[1] > 170 and z9.kleur(c)[2] < 150)]   # (lantern light)
    if not blij:
        grauw(m)
    return m


# naam: [(look, maker)], grey first
WEZENS = {
    "grotvleermuis": [("grotvleermuis", _w("grotvleermuis_vadst", "grotvleermuis", False)), ("grotvleermuis_blij", _w("grotvleermuis_blij", "grotvleermuis", True))],
    "kristalkruiper": [("kristalkruiper", _w("kristalkruiper_vadst", "kristalkruiper", False)), ("kristalkruiper_blij", _w("kristalkruiper_blij", "kristalkruiper", True))],
    "stofmot": [("stofmot", _w("stofmot_vadst", "stofmot", False)), ("stofmot_blij", _w("stofmot_blij", "stofmot", True))],
    "boorkever": [("boorkever", _w("boorkever_vadst", "boorkever", False)), ("boorkever_blij", _w("boorkever_blij", "boorkever", True))],
    "echootje": [("echootje", _w("echootje_vadst", "echootje", False)), ("echootje_blij", _w("echootje_blij", "echootje", True))],
    "rotsrol": [("rotsrol", _w("rotsrol_vadst", "rotsrol", False)), ("rotsrol_blij", _w("rotsrol_blij", "rotsrol", True))],
    "lavasalamander": [("lavasalamander", _w("lavasalamander_vadst", "lavasalamander", False)), ("lavasalamander_blij", _w("lavasalamander_blij", "lavasalamander", True))],
    **{s: [(s, lambda s=s: _persknecht(False, s)), (s + "_blij", lambda s=s: _persknecht(True, s))]
       for s in ("persknecht", "persknecht_stoker", "persknecht_stempelaar", "boorknecht")},
    "lichtmotje": [("lichtmotje", lambda: _lichtmotje(False)), ("lichtmotje_blij", lambda: _lichtmotje(True))],
    "grauwe_druppel": [("grauwe_druppel", lambda: _druppel(False)), ("grauwe_druppel_blij", lambda: _druppel(True))],
    "grauw_gruisje": [("grauw_gruisje", lambda: _gruisje(False)), ("grauw_gruisje_blij", lambda: _gruisje(True))],
    "oude_bok": [("oude_bok", lambda: _oude_bok(False)), ("oude_bok_blij", lambda: _oude_bok(True))],
}


# ---- creature animations (rotations ADD to the bone's rest pose; +x = front down / a hanging limb backwards; front = -z) -------
def a_grotvleermuis():
    return {
        "idle": anim(1.2, {"body": op(1.6, 1.2), **fladder(26, 0.6, 4), "hoofd": R((0, N0), (0.4, (0, 12, 0)), (0.9, (0, -12, 0)), (1.2, N0))}),
        "loop": anim(0.8, {"body": RP([(0, (14, 0, 0)), (0.8, (14, 0, 0))], [(0, (0, 2, 0)), (0.4, (0, 4, 0)), (0.8, (0, 2, 0))]), **fladder(40, 0.4, 4)}),
        "aanval": eens(0.45, {"hoofd": _heen(0.45, 24, 0.4), "body": RP([(0, N0), (0.18, (20, 0, 0)), (0.45, N0)], [(0, N0), (0.18, (0, -1, -3)), (0.45, N0)])}),
        "ram": eens(0.9, {"body": RP([(0, N0), (0.2, (-20, 0, 0)), (0.45, (50, 0, 0)), (0.7, (40, 0, 0)), (0.9, N0)], [(0, N0), (0.2, (0, 4, 2)), (0.45, (0, -6, -8)), (0.9, N0)]),
                          "vleugel_l": R((0, N0), (0.2, (0, 0, -30)), (0.45, (0, 0, 40)), (0.7, (0, 0, 40)), (0.9, N0)),
                          "vleugel_r": R((0, N0), (0.2, (0, 0, 30)), (0.45, (0, 0, -40)), (0.7, (0, 0, -40)), (0.9, N0))}),
        "speciaal": eens(1.0, {"hoofd": RS([(0, N0), (0.25, (-34, 0, 0)), (0.8, (-34, 0, 0)), (1.0, N0)], [(0, E1), (0.25, (1.15, 1.15, 1.15)), (0.8, (1.15, 1.15, 1.15)), (1.0, E1)]),
                               "vleugel_l": R((0, N0), (0.25, (0, 0, -50)), (0.8, (0, 0, -50)), (1.0, N0)), "vleugel_r": R((0, N0), (0.25, (0, 0, 50)), (0.8, (0, 0, 50)), (1.0, N0))}),
        "blij": anim(1.6, {"root": RP([(0, (0, 0, 174)), (0.8, (0, 0, 186)), (1.6, (0, 0, 174))], [(0, (0, 40, 0)), (1.6, (0, 40, 0))]),
                           "vleugel_l": R((0, (0, 0, 40)), (0.8, (0, 0, 46)), (1.6, (0, 0, 40))), "vleugel_r": R((0, (0, 0, -40)), (0.8, (0, 0, -46)), (1.6, (0, 0, -40))),
                           "hoofd": R((0, (0, 0, 8)), (0.2, (0, 0, -8)), (0.4, (0, 0, 8)), (0.6, (0, 0, -8)), (0.8, N0), (1.6, N0))}),
    }


def _krab_basis(boor=False):
    an = {
        "idle": anim(2.4, {"body": op(0.3, 2.4), "hoofd": R((0, N0), (0.8, (0, 10, 0)), (1.6, (0, -10, 0)), (2.4, N0))}),
        "loop": anim(0.5, {**zes_poten(16, 0.5), "body": R((0, (0, 0, 2)), (0.25, (0, 0, -2)), (0.5, (0, 0, 2)))}),
        "aanval": eens(0.5, {"hoofd": R((0, N0), (0.15, (-16, 0, 0)), (0.28, (14, 0, 0)), (0.5, N0)), "body": RP([(0, N0), (0.28, (4, 0, 0)), (0.5, N0)],
                                                                                                              [(0, N0), (0.15, (0, 0, 1.5)), (0.28, (0, 0, -2.5)), (0.5, N0)])}),
        "blij": anim(0.8, {"root": P((0, N0), (0.2, (0, 2.4, 0)), (0.4, N0), (0.6, (0, 2.4, 0)), (0.8, N0)), **zes_poten(20, 0.4),
                           "hoofd": R((0, (-8, 10, 0)), (0.4, (-8, -10, 0)), (0.8, (-8, 10, 0)))}),
    }
    if boor:
        an["aanval"]["bones"]["boor"] = spin(1, 0.5)
    return an


def a_kristalkruiper():
    an = _krab_basis()
    an["speciaal"] = eens(1.0, {"body": RP([(0, N0), (0.35, (-30, 0, 0)), (0.7, (-30, 0, 0)), (1.0, N0)], [(0, N0), (0.35, (0, 2, 0)), (0.7, (0, 2, 0)), (1.0, N0)]),
                                "hoofd": R((0, N0), (0.35, (-10, 0, 0)), (0.6, (12, 0, 0)), (1.0, N0))})
    ingetrokken = {f"leg_{i}{z}": R((0, (0, 0, (-70 if z == "l" else 70))), (1.0, (0, 0, (-70 if z == "l" else 70)))) for i in range(3) for z in "lr"}
    an["opgerold"] = anim(1.0, {**ingetrokken, "body": RS([(0, (6, 0, 0)), (1.0, (6, 0, 0))], [(0, (1.04, .9, 1.04)), (0.5, (1.06, .88, 1.06)), (1.0, (1.04, .9, 1.04))]),
                                "root": P((0, (0, -3, 0)), (1.0, (0, -3, 0))), "hoofd": {"position": kf([(0, (0, -1, 3)), (1.0, (0, -1, 3))]), "scale": kf([(0, (.8, .8, .8)), (1.0, (.8, .8, .8))])}})
    return an


def a_stofmot():
    return {
        "idle": anim(1.2, {"body": op(1.2, 1.2), **fladder(18, 0.4, 4, as_=2), "hoofd": R((0, N0), (0.6, (0, 8, 0)), (1.2, N0))}),
        "loop": anim(0.6, {"body": RP([(0, (8, 0, -4)), (0.3, (8, 0, 4)), (0.6, (8, 0, -4))], [(0, (0, 2, 0)), (0.3, (0, 4, 0)), (0.6, (0, 2, 0))]), **fladder(30, 0.3, 4)}),
        "aanval": eens(0.5, {"body": RP([(0, N0), (0.15, (-10, 0, 0)), (0.28, (22, 0, 0)), (0.5, N0)], [(0, N0), (0.28, (0, -1, -3)), (0.5, N0)])}),
        "puf": eens(0.8, {"vleugel_l": R((0, N0), (0.25, (0, 30, 20)), (0.4, (0, -60, -10)), (0.8, N0)), "vleugel_r": R((0, N0), (0.25, (0, -30, -20)), (0.4, (0, 60, 10)), (0.8, N0)),
                          "body": R((0, N0), (0.25, (-8, 0, 0)), (0.4, (10, 0, 0)), (0.8, N0))}),
        "blij": anim(1.6, {"root": P((0, N0), (0.4, (0, 2.4, 0)), (0.8, N0), (1.2, (0, 2.4, 0)), (1.6, N0)), **fladder(14, 0.8, 4),
                           "body": R((0, (0, 0, 6)), (0.8, (0, 0, -6)), (1.6, (0, 0, 6)))}),
    }


def a_boorkever():
    an = _krab_basis(boor=True)
    an["ram"] = eens(1.0, {"body": RP([(0, N0), (0.25, (-10, 0, 0)), (0.45, (12, 0, 0)), (0.85, (12, 0, 0)), (1.0, N0)],
                                      [(0, N0), (0.25, (0, 0, 2)), (0.45, (0, 0, -5)), (0.85, (0, 0, -5)), (1.0, N0)]),
                           "boor": spin(1, 0.25, 4), **zes_poten(24, 0.5)})
    an["boor"] = anim(0.5, {"body": R((0, (26, 0, 0)), (0.25, (28, 0, 2)), (0.5, (26, 0, 0))), "root": P((0, (0, -10, 0)), (0.5, (0, -10, 0))), "boor": spin(1, 0.25, 4)})
    return an


def a_echootje():
    return {
        "idle": anim(2.0, {"root": P((0, N0), (1.0, (0, 1.6, 0)), (2.0, N0)), "arm_l": zwaai(6, 2.0, 2), "arm_r": zwaai(-6, 2.0, 2)}),
        "loop": anim(1.0, {"root": P((0, (0, .6, 0)), (0.5, (0, 1.8, 0)), (1.0, (0, .6, 0))), "body": hou(10, 0, 0), "arm_l": zwaai(14, 1.0), "arm_r": zwaai(-14, 1.0)}),
        "aanval": eens(0.6, {"arm_r": R((0, N0), (0.2, (-130, 0, 0)), (0.35, (30, 0, -10)), (0.6, N0)), "body": R((0, N0), (0.2, (0, 16, 0)), (0.35, (6, -16, 0)), (0.6, N0))}),
        "ontwijk": eens(1.0, {"root": P((0, N0), (0.35, (0, 5, 10)), (0.7, (0, 5, 10)), (1.0, N0)), "body": R((0, N0), (0.35, (-14, 0, 0)), (1.0, N0))}),
        "blij": anim(0.8, {"root": P((0, N0), (0.4, (0, 2, 0)), (0.8, N0)), "arm_l": R((0, (0, 0, -100)), (0.2, (0, 0, -130)), (0.4, (0, 0, -100)), (0.6, (0, 0, -130)), (0.8, (0, 0, -100))),
                           "hoofd": R((0, (0, 0, 6)), (0.4, (0, 0, -6)), (0.8, (0, 0, 6)))}),
    }


def a_rotsrol(gruis=False):
    weg = {b: S((0, (.2, .2, .2)), (1.0, (.2, .2, .2))) for b in ("leg_l", "leg_r", "arm_l", "arm_r")}
    an = {
        "idle": anim(2.6, {"body": op(0.3, 2.6), "arm_l": zwaai(5, 2.6, 2), "arm_r": zwaai(-5, 2.6, 2)}),
        "loop": anim(0.6, {"leg_l": zwaai(30, 0.6), "leg_r": zwaai(-30, 0.6), "arm_l": zwaai(-20, 0.6), "arm_r": zwaai(20, 0.6),
                           "body": R((0, (0, 0, -5)), (0.3, (0, 0, 5)), (0.6, (0, 0, -5)))}),
        "blij": anim(1.2, {"body": R((0, (-80, 0, 0)), (1.2, (-80, 0, 0))), "root": P((0, (0, -2, 0)), (1.2, (0, -2, 0))),
                           "arm_l": R((0, (-60, 0, -20)), (0.3, (-60, 0, 20)), (0.6, (-60, 0, -20)), (0.9, (-60, 0, 20)), (1.2, (-60, 0, -20))),
                           "arm_r": R((0, (-60, 0, 20)), (0.3, (-60, 0, -20)), (0.6, (-60, 0, 20)), (0.9, (-60, 0, -20)), (1.2, (-60, 0, 20))),
                           "leg_l": zwaai(20, 0.6), "leg_r": zwaai(-20, 0.6)}),
    }
    if gruis:
        an["loop"] = anim(0.6, {"body": spin(0, 0.6, 4), **{k: v for k, v in weg.items()}})
        an["blij"] = anim(0.8, {"root": P((0, N0), (0.2, (0, 2.4, 0)), (0.4, N0), (0.6, (0, 2.4, 0)), (0.8, N0)), "arm_l": zwaai(20, 0.4, 2), "arm_r": zwaai(-20, 0.4, 2)})
        return an
    an["rol"] = anim(0.5, {"body": spin(0, 0.5, 4), **weg})
    an["duizel"] = anim(1.2, {"body": R((0, (0, 0, 12)), (0.3, (8, 0, 0)), (0.6, (0, 0, -12)), (0.9, (-8, 0, 0)), (1.2, (0, 0, 12))),
                              "arm_l": zwaai(18, 0.6, 2), "arm_r": zwaai(-18, 0.6, 2)})
    an["aanval"] = eens(0.5, {"body": RP([(0, N0), (0.15, (-12, 0, 0)), (0.28, (16, 0, 0)), (0.5, N0)], [(0, N0), (0.28, (0, 0, -3)), (0.5, N0)]),
                              "arm_l": _heen(0.5, -60, 0.5), "arm_r": _heen(0.5, -60, 0.5)})
    return an


def a_lavasalamander():
    return {
        "idle": anim(2.8, {"body": S((0, E1), (1.4, (1.03, 1.05, 1.03)), (2.8, E1)), "hoofd": R((0, N0), (0.9, (-6, 10, 0)), (1.8, (-6, -10, 0)), (2.8, N0)),
                           "tail": R((0, (0, 8, 0)), (1.4, (0, -8, 0)), (2.8, (0, 8, 0)))}),
        "loop": anim(0.7, {**vier_poten(26, 0.7), "body": R((0, (0, 8, 0)), (0.35, (0, -8, 0)), (0.7, (0, 8, 0))), "tail": R((0, (0, -14, 0)), (0.35, (0, 14, 0)), (0.7, (0, -14, 0)))}),
        "aanval": eens(0.5, {"hoofd": R((0, N0), (0.15, (-24, 0, 0)), (0.28, (14, 0, 0)), (0.5, N0)), "body": P((0, N0), (0.28, (0, 0, -2)), (0.5, N0))}),
        "spuug": eens(0.9, {"hoofd": RS([(0, N0), (0.35, (-30, 0, 0)), (0.5, (16, 0, 0)), (0.9, N0)], [(0, E1), (0.35, (1.12, 1.12, 1.12)), (0.5, E1), (0.9, E1)]),
                            "body": S((0, E1), (0.35, (1.08, 1.1, 1.06)), (0.5, (.96, .96, .98)), (0.9, E1))}),
        "blij": anim(2.4, {"root": P((0, (0, -1.4, 0)), (2.4, (0, -1.4, 0))), "leg_fl": hou(0, 0, -50), "leg_fr": hou(0, 0, 50), "leg_bl": hou(0, 0, -50), "leg_br": hou(0, 0, 50),
                           "tail": R((0, (0, 40, 0)), (1.2, (0, 50, 0)), (2.4, (0, 40, 0))), "body": S((0, E1), (1.2, (1.03, 1.06, 1.03)), (2.4, E1)),
                           "hoofd": R((0, (10, 0, 6)), (1.2, (12, 0, 6)), (2.4, (10, 0, 6)))}),
    }


def a_persknecht(soort):
    armen_op = lambda t, *p: {"arm_l": R(*[(q[0], (q[1], 0, 0)) for q in p]), "arm_r": R(*[(q[0], (q[1], 0, 0)) for q in p])}
    an = {
        "idle": anim(2.6, {"body": S((0, E1), (1.3, (1.02, 1.03, 1.02)), (2.6, E1)), "hoofd": R((0, N0), (0.8, (0, 12, 0)), (1.6, (0, -12, 0)), (2.6, N0)),
                           "tail": zwaai(12, 1.3, 1), "arm_l": zwaai(4, 2.6)}),
        "loop": anim(0.8, {**mens_loop(0.8, 32, 20), "tail": zwaai(16, 0.8, 1)}),
        "aanval": eens(0.8, {**armen_op(0.8, (0, 0), (0.3, -150), (0.45, 20), (0.8, 0)), "body": R((0, N0), (0.3, (-8, 0, 0)), (0.45, (16, 0, 0)), (0.8, N0))}),
        "blij": anim(0.4, {"leg_l": zwaai(50, 0.4), "leg_r": zwaai(-50, 0.4), "body": RP([(0, (14, 0, -4)), (0.2, (14, 0, 4)), (0.4, (14, 0, -4))],
                                                                                       [(0, N0), (0.1, (0, 1, 0)), (0.2, N0), (0.3, (0, 1, 0)), (0.4, N0)]),
                           "arm_r": R((0, (-150, 0, 10)), (0.2, (-160, 0, -10)), (0.4, (-150, 0, 10))), "arm_l": R((0, (0, 0, -10)), (0.2, (0, 0, 10)), (0.4, (0, 0, -10))),
                           "hoofd": R((0, (-10, 0, 8)), (0.2, (-10, 0, -8)), (0.4, (-10, 0, 8))), "tail": zwaai(30, 0.2, 1)}),
    }
    if soort == "persknecht_stoker":
        sp = {"arm_r": R((0, N0), (0.35, (50, 0, 0)), (0.55, (-110, 0, 0)), (1.0, N0)), "body": R((0, N0), (0.35, (-6, 14, 0)), (0.55, (8, -14, 0)), (1.0, N0))}
    elif soort == "persknecht_stempelaar":
        sp = {"arm_r": R((0, N0), (0.35, (-100, 0, 0)), (0.5, (30, 0, 0)), (1.0, N0)), "body": R((0, N0), (0.35, (-10, 0, 0)), (0.5, (20, 0, 0)), (1.0, N0)),
              "hoofd": R((0, N0), (0.5, (14, 0, 0)), (1.0, N0))}
    elif soort == "boorknecht":
        sp = {"arm_r": R((0, N0), (0.25, (-70, 0, 0)), (1.25, (-70, 0, 0)), (1.5, N0)), "boor": spin(1, 0.25, 4), "body": R((0, N0), (0.25, (8, 0, 0)), (1.25, (8, 0, 0)), (1.5, N0))}
    else:
        sp = {"arm_r": R((0, N0), (0.3, (-140, 0, 0)), (0.45, (25, 0, 0)), (0.9, N0)), "body": R((0, N0), (0.3, (-6, 0, 0)), (0.45, (14, 0, 0)), (0.9, N0))}
    an["speciaal"] = eens(1.5 if soort == "boorknecht" else 1.0 if soort != "persknecht" else 0.9, sp)
    if soort == "boorknecht":
        an["idle"]["bones"]["boor"] = spin(1, 1.3, 4)
    return an


def a_druppel():
    return {
        "idle": anim(1.6, {"body": S((0, E1), (0.4, (1.06, .94, 1.06)), (0.8, E1), (1.2, (.96, 1.05, .96)), (1.6, E1))}),
        "loop": anim(0.6, {"body": {"scale": kf([(0, E1), (0.15, (.9, 1.1, 1.14)), (0.3, E1), (0.45, (1.12, .9, .92)), (0.6, E1)]),
                                    "rotation": kf([(0, N0), (0.15, (8, 0, 0)), (0.45, (-6, 0, 0)), (0.6, N0)])}}),
        "aanval": eens(0.4, {"body": S((0, E1), (0.15, (1.2, .8, 1.2)), (0.28, (.86, 1.25, .86)), (0.4, E1))}),
        "blij": anim(0.6, {"root": P((0, N0), (0.15, (0, 3, 0)), (0.3, N0), (0.6, N0)), "body": S((0, (1.1, .9, 1.1)), (0.15, (.92, 1.1, .92)), (0.3, (1.1, .9, 1.1)), (0.6, E1))}),
    }


def a_oude_bok():
    return {
        "idle": anim(3.0, {"body": op(0.3, 3.0), "hoofd": R((0, N0), (1.0, (14, 8, 0)), (1.4, (16, 8, 0)), (2.2, (0, -8, 0)), (3.0, N0)), "tail": zwaai(10, 1.5, 1)}),
        "loop": anim(0.8, {**vier_poten(24, 0.8), "body": P((0, N0), (0.2, (0, .6, 0)), (0.4, N0), (0.6, (0, .6, 0)), (0.8, N0)), "hoofd": zwaai(4, 0.8)}),
        "aanval": eens(0.8, {"hoofd": R((0, N0), (0.3, (-20, 0, 0)), (0.45, (34, 0, 0)), (0.8, N0)), "body": RP([(0, N0), (0.3, (-6, 0, 0)), (0.45, (6, 0, 0)), (0.8, N0)],
                                                                                                              [(0, N0), (0.3, (0, 0, 2)), (0.45, (0, 0, -5)), (0.8, N0)])}),
        "blij": anim(0.7, {"root": P((0, N0), (0.17, (0, 3, 0)), (0.35, N0), (0.52, (0, 3, 0)), (0.7, N0)), **vier_poten(20, 0.7),
                           "tail": R(*[(round(i * 0.0875, 4), (0, 30 if i % 2 else -30, 0)) for i in range(9)]), "hoofd": R((0, (-8, 8, 0)), (0.35, (-8, -8, 0)), (0.7, (-8, 8, 0)))}),
    }


ANIMS = {"grotvleermuis": a_grotvleermuis, "kristalkruiper": a_kristalkruiper, "stofmot": a_stofmot, "boorkever": a_boorkever, "echootje": a_echootje,
         "rotsrol": a_rotsrol, "lavasalamander": a_lavasalamander, "lichtmotje": a_stofmot, "grauwe_druppel": a_druppel,
         "grauw_gruisje": lambda: a_rotsrol(True), "oude_bok": a_oude_bok,
         **{s: (lambda s=s: a_persknecht(s)) for s in ("persknecht", "persknecht_stoker", "persknecht_stempelaar", "boorknecht")}}
NODIG = {"grotvleermuis": ["aanval", "ram", "speciaal"], "kristalkruiper": ["aanval", "speciaal", "opgerold"], "stofmot": ["aanval", "puf"],
         "boorkever": ["aanval", "ram", "boor"], "echootje": ["aanval", "ontwijk"], "rotsrol": ["aanval", "rol", "duizel"], "lavasalamander": ["aanval", "spuug"],
         "persknecht": ["aanval", "speciaal"], "persknecht_stoker": ["aanval", "speciaal"], "persknecht_stempelaar": ["aanval", "speciaal"],
         "boorknecht": ["aanval", "speciaal"], "lichtmotje": ["puf"], "grauwe_druppel": [], "grauw_gruisje": [], "oude_bok": ["aanval"]}


def wezens(a):
    om = 0
    uit = {}
    for naam, looks in WEZENS.items():
        ms = []
        for look, f in looks:
            m = f()
            m["uit"] = look
            ms.append(m)
        gelijk(*ms)
        anims = ANIMS[naam]()
        for q in ["idle", "loop", "blij"] + NODIG[naam]:
            assert q in anims, f"{naam}: missing anim {q}"
        blij_m = ms[1]
        om += z9.anims_om(anims, lambda an, g=ms[0], b=blij_m: b if an == "blij" else g)
        for m in ms:
            controleer(m["uit"], m, anims)
            n = kubussen(m)
            print("  ", m["uit"], n, "TE VEEL" if n >= 100 else "", schrijf(a, WSUB, m, elite="_blij" not in m["uit"]))
        anims_schrijf(a, WSUB, naam, anims)
        uit[naam] = (sorted(anims), sorted(b["name"] for b in ms[0]["bones"]))
    return om, uit


# =====================================================================================================================
# B) the bosses and their objects
# =====================================================================================================================
def a_boorworm():
    segs = ["seg0", "seg1", "seg2", "seg3"]

    def golf(a, t, as_=1, fase=0.25, y=False):
        uit = {}
        for i, s in enumerate(segs):
            d = i * fase * t
            v = lambda q: tuple(q if j == as_ else 0 for j in range(3))
            uit[s] = R((0, v(a * math.sin(2 * math.pi * (-d / t)))), (t / 4, v(a * math.sin(2 * math.pi * (.25 - d / t)))), (t / 2, v(a * math.sin(2 * math.pi * (.5 - d / t)))),
                       (t * .75, v(a * math.sin(2 * math.pi * (.75 - d / t)))), (t, v(a * math.sin(2 * math.pi * (1 - d / t)))))
        return uit
    return {
        "idle": anim(3.0, {**golf(3, 3.0), "boor": spin(2, 3.0, 4), "body": S((0, E1), (1.5, (1.01, 1.02, 1.01)), (3.0, E1))}),
        "walk": anim(1.2, {**golf(8, 1.2), "boor": spin(2, 0.6, 4), "body": P((0, N0), (0.3, (0, 1, 0)), (0.6, N0), (0.9, (0, 1, 0)), (1.2, N0))}),
        "aanval": eens(0.8, {"body": P((0, N0), (0.25, (0, 0, 3)), (0.4, (0, 0, -8)), (0.8, N0)), "boor": spin(2, 0.4, 4)}),
        "duik": anim(1.2, {"root": RP([(0, N0), (0.4, (24, 0, 0)), (1.0, (40, 0, 0)), (1.2, (40, 0, 0))], [(0, N0), (0.4, (0, -10, -6)), (1.0, (0, -70, -10)), (1.2, (0, -70, -10))]),
                           "boor": spin(2, 0.3, 4)}, loop="hold"),
        "boven": eens(1.2, {"root": RP([(0, (-30, 0, 0)), (0.5, (-20, 0, 0)), (0.9, (6, 0, 0)), (1.2, N0)], [(0, (0, -70, 0)), (0.5, (0, 6, 0)), (0.9, (0, 2, 0)), (1.2, N0)]),
                            "boor": spin(2, 0.3, 4)}),
        "boor": anim(0.4, {"boor": spin(2, 0.2, 4), "body": P((0, N0), (0.2, (0, 0, -2.5)), (0.4, N0)), **golf(2, 0.4)}),
        "vast": anim(0.3, {"root": R((0, (0, 0, -3)), (0.075, (2, 0, 3)), (0.15, (0, 0, -3)), (0.225, (-2, 0, 3)), (0.3, (0, 0, -3))), "boor": R((0, (0, 0, 10)), (0.15, (0, 0, -10)), (0.3, (0, 0, 10)))}),
        "open": anim(0.6, {"body": RP([(0, (0, 0, 1)), (0.3, (0, 0, -1)), (0.6, (0, 0, 1))], [(0, N0), (0.15, (0, .6, 0)), (0.3, N0), (0.45, (0, .6, 0)), (0.6, N0)])}),
        "sputter": eens(1.4, {"body": P((0, N0), (0.15, (0, 3, 0)), (0.3, N0), (0.55, (0, 4, 0)), (0.7, N0), (1.0, (0, 2, 0)), (1.15, N0), (1.4, N0)),
                              "boor": R((0, N0), (0.15, (0, 0, 40)), (0.55, (0, 0, -30)), (1.0, (0, 0, 20)), (1.4, N0))}),
        "blij": anim(3.0, {**{s: hou(4 + i * 2, 0, 0) for i, s in enumerate(segs)}, "body": RS([(0, (6, 0, 0)), (3.0, (6, 0, 0))], [(0, E1), (1.5, (1.01, .98, 1.01)), (3.0, E1)]),
                           "root": P((0, (0, -2, 0)), (3.0, (0, -2, 0))), "boor": hou(0, 0, 0)}),
    }


def a_kristalreus():
    lig_rot, lig_pos = (0, 0, 90), (0, 16, 0)
    return {
        "idle": anim(3.0, {"body": S((0, E1), (1.5, (1.015, 1.02, 1.015)), (3.0, E1)), "arm_l": zwaai(3, 3.0), "arm_r": zwaai(-3, 3.0), "hoofd": R((0, N0), (1.5, (4, 6, 0)), (3.0, N0))}),
        "walk": anim(1.6, {"leg_l": zwaai(22, 1.6), "leg_r": zwaai(-22, 1.6), "arm_l": zwaai(-14, 1.6), "arm_r": zwaai(14, 1.6),
                           "body": RP([(0, (0, 0, -2)), (0.8, (0, 0, 2)), (1.6, (0, 0, -2))], [(0, N0), (0.4, (0, 1.5, 0)), (0.8, N0), (1.2, (0, 1.5, 0)), (1.6, N0)])}),
        "lig": anim(4.0, {"root": RP([(0, lig_rot), (4.0, lig_rot)], [(0, lig_pos), (4.0, lig_pos)]), "body": S((0, E1), (2.0, (1.02, 1.03, 1.02)), (4.0, E1)),
                          "hoofd": hou(10, 0, 0), "arm_r": hou(-20, 0, 20)}),
        "op": eens(2.0, {"root": RP([(0, lig_rot), (0.8, (0, 0, 50)), (1.5, (0, 0, 6)), (2.0, N0)], [(0, lig_pos), (0.8, (0, 12, 0)), (1.5, (0, 2, 0)), (2.0, N0)]),
                         "arm_r": R((0, (-20, 0, 20)), (0.8, (-40, 0, 40)), (2.0, N0)), "hoofd": R((0, (10, 0, 0)), (1.5, (-14, 0, 0)), (2.0, N0))}),
        "aanval": eens(0.9, {"arm_r": R((0, N0), (0.35, (-120, 0, 20)), (0.55, (20, 0, -10)), (0.9, N0)), "body": R((0, N0), (0.35, (-6, 16, 0)), (0.55, (8, -16, 0)), (0.9, N0))}),
        "stamp": eens(1.5, {"arm_l": R((0, N0), (0.6, (-160, 0, 0)), (0.85, (20, 0, 0)), (1.5, N0)), "arm_r": R((0, N0), (0.6, (-160, 0, 0)), (0.85, (20, 0, 0)), (1.5, N0)),
                            "body": R((0, N0), (0.6, (-12, 0, 0)), (0.85, (22, 0, 0)), (1.5, N0)), "root": P((0, N0), (0.6, (0, 4, 0)), (0.85, (0, -2, 0)), (1.5, N0))}),
        "gooi": eens(1.1, {"arm_r": R((0, N0), (0.4, (50, 0, 10)), (0.6, (-120, 0, 0)), (1.1, N0)), "body": R((0, N0), (0.4, (-8, 24, 0)), (0.6, (10, -24, 0)), (1.1, N0))}),
        "kniel": anim(2.0, {"root": P((0, (0, -12, 0)), (2.0, (0, -12, 0))), "leg_l": hou(-80, 0, 0), "leg_r": hou(70, 0, 0), "body": hou(16, 0, 0),
                            "hoofd": R((0, (20, 0, 0)), (1.0, (24, 0, 0)), (2.0, (20, 0, 0))), "arm_l": hou(30, 0, 0), "arm_r": hou(30, 0, 0)}),
        "neurie": anim(2.4, {"body": R((0, (0, 0, -5)), (1.2, (0, 0, 5)), (2.4, (0, 0, -5))), "hoofd": R((0, (-6, 0, 10)), (1.2, (-6, 0, -10)), (2.4, (-6, 0, 10))),
                             "arm_l": zwaai(8, 2.4, 2), "arm_r": zwaai(-8, 2.4, 2)}),
        "zit": anim(3.0, {"root": P((0, (0, -22, 0)), (3.0, (0, -22, 0))), "leg_l": hou(-85, 0, -8), "leg_r": hou(-85, 0, 8), "body": hou(-8, 0, 0),
                          "hoofd": R((0, (10, 0, 0)), (1.5, (14, 0, 4)), (3.0, (10, 0, 0))), "arm_l": hou(-30, 0, 0), "arm_r": hou(-30, 0, 0)}),
        "blij": anim(4.0, {"root": RP([(0, lig_rot), (4.0, lig_rot)], [(0, lig_pos), (4.0, lig_pos)]), "body": S((0, E1), (2.0, (1.03, 1.05, 1.03)), (4.0, E1)),
                           "arm_r": hou(-160, 0, 10), "hoofd": R((0, (4, 0, -16)), (2.0, (6, 0, -16)), (4.0, (4, 0, -16)))}),
    }


def a_bergeshart():
    return {
        "idle": anim(2.4, {"hart": S((0, E1), (0.3, (1.03, 1.03, 1.03)), (0.6, E1), (0.8, (1.015, 1.015, 1.015)), (1.0, E1), (2.4, E1))}),
        "kraak": eens(0.8, {"root": R((0, N0), (0.1, (0, 0, 2)), (0.2, (0, 0, -2)), (0.3, (2, 0, 1)), (0.4, (-2, 0, -1)), (0.55, (0, 0, 1)), (0.8, N0)),
                            "hart": S((0, E1), (0.2, (.98, .98, .98)), (0.8, E1))}),
        "zoem": eens(0.5, {"hart": S((0, E1), (0.15, (1.12, 1.12, 1.12)), (0.5, E1))}),
        "blij": anim(1.2, {"hart": S((0, E1), (0.2, (1.06, 1.06, 1.06)), (0.45, E1), (0.65, (1.03, 1.03, 1.03)), (0.85, E1), (1.2, E1))}),
    }


def _voorwerp(naam):
    m = nieuw(naam)
    return m, kind(m, "body", "root", (0, 0, 0))


def _koppeling():
    m, b = _voorwerp("koppeling")
    for x, z, w, d in ((-6, -6, 12, 2.4), (-6, 3.6, 12, 2.4), (-6, -6, 2.4, 12), (3.6, -6, 2.4, 12)):
        kubus(b, (x, 4, z), (w, 5, d), (250, 140, 50), glans=(255, 210, 120))
    kubus(b, (-3, 3, -3), (6, 7, 6), (80, 76, 86))
    for x in (-7, 6):
        kubus(b, (x, 5.5, -1), (1, 2, 2), (60, 58, 66))
    return m


def _steunbalk():
    m, b = _voorwerp("steunbalk")
    kubus(b, (-4, 0, -4), (8, 64, 8), (150, 104, 64), glans=(176, 128, 86))
    for y in (10, 52):
        kubus(b, (-4.4, y, -4.4), (8.8, 2.4, 8.8), (96, 98, 108))
    kubus(b, (-9, 60, -4), (18, 4, 8), (138, 94, 58))
    return m


def _kandijkist():
    m, b = _voorwerp("kandijkist")
    kubus(b, (-6, 0, -5), (12, 8, 10), (150, 104, 64))
    for x in (-6.2, 5.2):
        kubus(b, (x, 0, -5.2), (1, 8, 10.4), (110, 74, 46))
    for i, (x, z, h, k) in enumerate(((-3, -2, 5, (255, 170, 210)), (1, -1, 6, (250, 246, 250)), (3, 2, 4, (255, 140, 190)), (-2, 2, 4, (250, 246, 250)), (0, -3, 3, (255, 200, 225)))):
        kubus(b, (x - 1, 8, z - 1), (2, h, 2), k)
    return m


def _uitlaat():
    m, b = _voorwerp("uitlaat")
    kubus(b, (-3, 0, -3), (6, 12, 6), (70, 68, 76))
    kubus(b, (-4, 12, -4), (8, 3, 8), (50, 48, 54), glans=(24, 22, 26))
    kubus(b, (-4, 3, -4), (8, 2, 8), (96, 98, 108))
    return m


def _boorbitje():
    m, b = _voorwerp("boorbitje")
    kubus(b, (-4, 0, -4), (8, 5, 8), (236, 140, 190), glans=(255, 190, 225))
    for i, w in enumerate((3, 2.4, 1.8, 1.2)):
        kubus(b, (-w / 2, 5 + i * 2.5, -w / 2), (w, 2.5, w), (130 + i * 6, 132 + i * 6, 144 + i * 6))
    return m


def _zingkristal():
    m, b = _voorwerp("zingkristal")
    for x, z, h, w in ((0, 0, 24, 6), (-5, 2, 15, 4), (5, -1, 18, 4), (1, 5, 11, 3), (-3, -4, 9, 3)):
        kubus(b, (x - w / 2, 0, z - w / 2), (w, h, w), (240, 150, 200), glans=(255, 210, 235))
        kubus(b, (x - w / 4, h, z - w / 4), (w / 2, 2.4, w / 2), (255, 190, 225))
    return m


def _korst():
    m, b = _voorwerp("korst")
    kubus(b, (-9, 0, -2), (18, 16, 4), (128, 126, 134), glans=(150, 148, 156))
    for x, y, w, h in ((-7, 15, 6, 4), (2, 14, 6, 5), (-3, 2, 8, 3)):
        kubus(b, (x, y, -2.6), (w, h, 4.4), (104, 102, 110))
    kubus(b, (-.5, 2, -2.3), (1, 12, .4), (60, 58, 66))
    return m


def _persleiding():
    m, b = _voorwerp("persleiding")
    kubus(b, (-4, 0, -4), (8, 22, 8), (110, 112, 120))
    kubus(b, (-5, 8, -5), (10, 2, 10), (84, 86, 96))
    kubus(b, (-1, 14, -9), (2, 2, 5), (84, 86, 96))
    kubus(b, (-4, 13, -10), (8, 4, 1), (200, 60, 60))
    kubus(b, (-5, 22, -5), (10, 2, 10), (84, 86, 96))
    return m


def _warm(soort):
    m, b = _voorwerp("warm_" + soort)
    if soort == "lantaarn":
        kubus(b, (-3, 0, -3), (6, 1.4, 6), (60, 54, 58))
        kubus(b, (-2.4, 1.4, -2.4), (4.8, 6, 4.8), (255, 214, 120), glans=(255, 240, 190))
        kubus(b, (-3, 7.4, -3), (6, 1.6, 6), (60, 54, 58))
        kubus(b, (-.6, 9, -.6), (1.2, 2.4, 1.2), (60, 54, 58))
    elif soort == "soep":
        kubus(b, (-4, 0, -4), (8, 3, 8), (236, 232, 226))
        kubus(b, (-3.4, 3, -3.4), (6.8, .6, 6.8), (220, 140, 70), glans=(240, 170, 90))
        kubus(b, (1, 3, -1), (1, 7, 1), (150, 104, 64))
    elif soort == "sjaal":
        for i, k in enumerate(((206, 60, 70), (240, 230, 220), (206, 60, 70))):
            kubus(b, (-7, i * 1.4, -3), (14, 1.4, 6), k)
        kubus(b, (5, 0, -3), (2, .8, 9), (206, 60, 70))
    else:   # glimvis in a jar
        kubus(b, (-3.4, 0, -3.4), (6.8, 8, 6.8), (200, 230, 240))
        kubus(b, (-2, 2.6, -.8), (4, 2.4, 1.6), (120, 240, 210), glans=(200, 255, 240))
        kubus(b, (2, 3, -.4), (1, 1.6, .8), (120, 240, 210))
        kubus(b, (-3.6, 8, -3.6), (7.2, 1.4, 7.2), (150, 104, 64))
    return m


VOORWERPEN = {"koppeling": _koppeling, "steunbalk": _steunbalk, "kandijkist": _kandijkist, "uitlaat": _uitlaat, "boorbitje": _boorbitje, "zingkristal": _zingkristal,
              "korst": _korst, "persleiding": _persleiding, **{"warm_" + s: (lambda s=s: _warm(s)) for s in ("lantaarn", "soep", "sjaal", "glimvis")}}


def a_voorwerp(naam):
    if naam in ("koppeling", "zingkristal", "warm_lantaarn", "warm_glimvis"):
        i = anim(2.0, {"body": S((0, E1), (1.0, (1.04, 1.04, 1.04)), (2.0, E1))})
    elif naam == "korst":
        i = anim(3.0, {"body": R((0, N0), (1.5, (0, 0, 1)), (3.0, N0))})
    else:
        i = anim(3.0, {"body": S((0, E1), (1.5, (1.01, 1.0, 1.01)), (3.0, E1))})
    return {"idle": i, "open": copy.deepcopy(i), "klop": eens(0.4, {"body": S((0, E1), (0.1, (1.15, .85, 1.15)), (0.4, E1))})}


BAZEN = {
    "boorworm": ([("boorworm", lambda: concept("boorworm_vadst", None, boorworm_maker(False))), ("boorworm_blij", lambda: concept("boorworm_blij", None, boorworm_maker(True)))],
                 a_boorworm, {}),
    "kristalreus": ([("kristalreus", lambda: concept("kristalreus_vadst", None, lambda mods: mods["B"].kristalreus(False))),
                     ("kristalreus_blij", lambda: concept("kristalreus_blij", None, lambda mods: mods["B"].kristalreus(True)))], a_kristalreus, {}),
    "bergeshart": ([("bergeshart", lambda: concept("bergeshart_grauw", None, lambda mods: mods["B"].bergeshart(False))),
                    ("bergeshart_blij", lambda: concept("bergeshart_blij", None, lambda mods: mods["B"].bergeshart(True)))], a_bergeshart, {}),
}
B_NODIG = {"boorworm": ["idle", "walk", "aanval", "duik", "boven", "boor", "vast", "open", "sputter", "blij"],
           "kristalreus": ["idle", "walk", "lig", "op", "aanval", "stamp", "gooi", "kniel", "neurie", "zit", "blij"],
           "bergeshart": ["idle", "kraak", "zoem", "blij"]}


def bazen(a):
    om = 0
    uit = {}
    for naam, (looks, af, _x) in BAZEN.items():
        ms = []
        for look, f in looks:
            m = f()
            m["uit"] = look
            ms.append(m)
        gelijk(*ms)
        anims = af()
        for q in B_NODIG[naam]:
            assert q in anims, f"{naam}: missing anim {q}"
        om += z9.anims_om(anims, lambda an, g=ms[0], b=ms[1]: b if an == "blij" else g)
        for m in ms:
            controleer(m["uit"], m, anims)
            print("  ", m["uit"], kubussen(m), schrijf(a, BSUB, m))
        anims.update(tvfx.generiek({b["name"] for b in ms[0]["bones"]}))
        anims_schrijf(a, BSUB, naam, anims)
        uit[naam] = (sorted(anims), sorted(b["name"] for b in ms[0]["bones"]))
    for naam, f in VOORWERPEN.items():
        m = f()
        an = a_voorwerp(naam)
        controleer(naam, m, an)
        print("  ", naam, kubussen(m), schrijf(a, BSUB, m))
        anims_schrijf(a, BSUB, naam, an)
    return om, uit


# =====================================================================================================================
# C) the pets
# =====================================================================================================================
PETS = {"mijnkanarie": "mijnkanarie", "lichtpitje": "glimwormpje", "kristalslakje": "kristalslakje", "grotvleermuisje": "grotvleermuisje", "salamandertje": "salamandertje"}


def pet_anims(pet):
    if pet == "mijnkanarie":
        idle = {"body": op(0.3, 2.4), "hoofd": R((0, N0), (0.6, (0, 0, 14)), (0.9, N0), (1.6, (0, 16, 0)), (2.4, N0)), "tail": zwaai(8, 1.2)}
        hop = {"root": P((0, N0), (0.15, (0, 2.4, 0)), (0.3, N0), (0.6, N0)), **fladder(30, 0.3, 2), "leg_l": zwaai(20, 0.3), "leg_r": zwaai(-20, 0.3)}
        sprong = {"root": P((0, N0), (0.15, (0, -0.4, 0)), (0.35, (0, 6, 0)), (0.7, N0)), **fladder(50, 0.7, 6)}
        extra = {"zing": eens(1.2, {"hoofd": R((0, N0), (0.2, (-30, 0, 0)), (0.5, (-26, 0, 6)), (0.8, (-30, 0, -6)), (1.2, N0)), **fladder(24, 1.2, 8),
                                    "body": S((0, E1), (0.2, (1.06, 1.06, 1.06)), (1.0, (1.06, 1.06, 1.06)), (1.2, E1))})}
        t = 0.6
    elif pet == "lichtpitje":
        idle = {"body": S((0, E1), (1.2, (1.03, 1.05, 1.03)), (2.4, E1)), "hoofd": R((0, N0), (0.6, (0, 14, 0)), (1.4, (0, -14, 0)), (2.4, N0))}
        hop = {"body": S((0, E1), (0.2, (.9, 1.12, .9)), (0.4, (1.05, .92, 1.16)), (0.6, E1)), "hoofd": zwaai(6, 0.6)}
        sprong = {"root": P((0, N0), (0.15, (0, -0.4, 0)), (0.35, (0, 5, 0)), (0.7, N0)), "hoofd": _heen(0.7, -20, 0.5)}
        extra, t = {}, 0.6
    elif pet == "kristalslakje":
        idle = {"body": S((0, E1), (1.4, (1.02, 1.03, 1.02)), (2.8, E1)), "hoofd": R((0, N0), (0.8, (0, 10, 0)), (1.8, (0, -10, 0)), (2.8, N0)),
                "huis": R((0, N0), (1.4, (0, 0, 3)), (2.8, N0))}
        hop = {"body": S((0, E1), (0.4, (.96, 1, 1.1)), (0.8, E1)), "huis": P((0, N0), (0.4, (0, .4, 0)), (0.8, N0))}
        sprong = {"root": P((0, N0), (0.35, (0, 4, 0)), (0.7, N0)), "huis": _heen(0.7, 10, 0.5)}
        extra, t = {}, 0.8
    elif pet == "grotvleermuisje":
        idle = {"root": RP([(0, (0, 0, 176)), (1.2, (0, 0, 184)), (2.4, (0, 0, 176))], [(0, (0, 18, 0)), (2.4, (0, 18, 0))]),
                "hoofd": R((0, N0), (0.6, (0, 0, 10)), (1.2, N0), (2.4, N0))}
        hop = {"body": RP([(0, (10, 0, 0)), (0.4, (10, 0, 0))], [(0, (0, 2, 0)), (0.2, (0, 4, 0)), (0.4, (0, 2, 0))]), "hoofd": zwaai(6, 0.4)}
        sprong = {"root": P((0, N0), (0.35, (0, 6, 0)), (0.7, N0)), "body": spin(1, 0.7, 4)}
        extra, t = {}, 0.4
    else:   # salamandertje
        idle = {"body": S((0, E1), (1.4, (1.02, 1.04, 1.02)), (2.8, E1)), "hoofd": R((0, N0), (0.8, (-6, 12, 0)), (1.8, (-6, -12, 0)), (2.8, N0))}
        hop = {"body": R((0, (0, 10, 0)), (0.25, (0, -10, 0)), (0.5, (0, 10, 0))), "hoofd": zwaai(6, 0.5, 1)}
        sprong = {"root": P((0, N0), (0.35, (0, 4, 0)), (0.7, N0)), "body": _heen(0.7, -16, 0.5)}
        extra = {"zucht": eens(1.6, {"body": S((0, E1), (0.4, (1.06, 1.08, 1.02)), (0.9, (1.08, .78, 1.04)), (1.6, E1)),
                                     "hoofd": R((0, N0), (0.4, (-14, 0, 0)), (0.9, (16, 0, 0)), (1.6, N0))})}
        t = 0.5
    an = {"idle": anim(2.8 if pet != "lichtpitje" else 2.4, idle), "hop": anim(t, hop), "sprong": eens(0.7, sprong)}
    an.update(extra)
    return an


def pets(a):
    om = 0
    uit = {}
    for pet, func in PETS.items():
        m = concept("pet_" + func, "huisdier_" + pet, lambda mods, func=func: getattr(mods["D"], func)())
        anims = alleen_bestaand(pet_anims(pet), m)
        om += z9.anims_om(anims, lambda an, g=m: g)
        controleer(pet, m, anims)
        print("   pet", pet, kubussen(m), schrijf(a, WSUB, m))
        anims_schrijf(a, WSUB, "huisdier_" + pet, anims)
        uit[pet] = sorted(anims)
    return om, uit


# =====================================================================================================================
# D) the NPC figures of the cast (vr_zone10_npc_<rol>)
# =====================================================================================================================
def _n(func, *args):
    return lambda mods: getattr(mods["N"], func)(*args)


def _vriendelijk(m):
    """Opzichter Zachtpoot: the mika eye a bit friendlier: the dark pupil pixels a little lighter and bluer."""
    hoofd = bot(m, "hoofd")
    for c in hoofd["cubes"]:
        a = c["vlak"].get("north")
        if a is None:
            continue
        rgb = a[..., :3].astype(float)
        donker = (rgb.max(2) < 70) & (a[..., 3] > 0)
        rgb[donker] = rgb[donker] * .4 + np.array([70, 96, 150]) * .6
        c["vlak"]["north"] = np.dstack([rgb, a[..., 3:4]]).astype(np.uint8)
    return m


# rol: (concept file, maker, target scale)
ROLLEN = {
    "verzetsleider": ("npc10_verzetsleider", _n("verzetsleider"), 0.88),
    "smokkelaar": ("npc10_smokkelaar", _n("smokkelaar"), None),
    "opa_gruis": ("npc10_opa_gruis", _n("oudste_mijnwerker"), None),
    "smid": ("npc10_smid", _n("smid"), None),
    "mika_opzichter": ("npc10_mika_opzichter", _n("mika_opzichter"), None),
    "mika_boorploeg": ("npc10_mika_boorploeg", _n("boorploeg"), None),
    "vluchteling": ("npc10_vluchteling", _n("vluchteling"), None),
    "vluchtelingkind": ("npc10_vluchtelingkind", _n("vluchtelingkind"), 0.72),
    "steenwacht": ("npc10_steenwacht", _n("steenwacht"), 1.15),
    "mijnwerker0": ("npc10_mijnwerker0", _n("mijnwerker", 0), None),
    "mijnwerker1": ("npc10_mijnwerker1", _n("mijnwerker", 1), None),
    "verzetslid0": ("npc10_verzetslid0", _n("verzetslid", 0), None),
    "verzetslid1": ("npc10_verzetslid1", _n("verzetslid", 1), None),
    "glimvisser0": ("npc10_glimvisser0", _n("visser", 0), 0.92),
    "glimvisser1": ("npc10_glimvisser1", _n("visser", 1), None),
    "drukduim": ("drukduim_c", lambda mods: mods["B"].drukduim_c(False), 1.0),
    "drukduim_blij": ("drukduim_c_blij", lambda mods: mods["B"].drukduim_c(True), 1.0),
    "persknecht": ("persknecht_vadst", lambda mods: mods["W"].persknecht(False), 0.68),
    "galmvijf": ("echootje_blij", lambda mods: mods["W"].echootje(True), 0.8),
    "kristalreus": ("kristalreus_blij", lambda mods: mods["B"].kristalreus(True), 1.0),
    "vlerk": ("grotvleermuis_blij", lambda mods: mods["W"].grotvleermuis(True), 2.0),
}


def npc_anims(rol):
    stil = rol in ("drukduim_blij", "kristalreus", "vlerk")
    if rol == "kristalreus":
        k = a_kristalreus()
        basis = {"idle": k["blij"], "walk": copy.deepcopy(k["blij"])}
        basis["blij"] = copy.deepcopy(k["blij"])
        basis["praat"] = eens(1.0, {"hoofd": R((0, (4, 0, -16)), (0.3, (-6, 0, -16)), (0.6, (8, 0, -16)), (1.0, (4, 0, -16)))})
        return basis
    if rol == "vlerk":
        g = a_grotvleermuis()
        return {"idle": g["blij"], "walk": copy.deepcopy(g["blij"]), "blij": copy.deepcopy(g["blij"]),
                "praat": eens(1.0, {"hoofd": R((0, N0), (0.3, (0, 0, 14)), (0.6, (0, 0, -14)), (1.0, N0))})}
    if rol == "galmvijf":
        e = a_echootje()
        return {"idle": e["idle"], "walk": e["loop"], "blij": e["blij"], "praat": eens(1.0, {"hoofd": R((0, N0), (0.3, (14, 0, 0)), (0.6, (-6, 0, 0)), (1.0, N0)),
                                                                                             "arm_r": _heen(1.0, -50, 0.5)})}
    idle = {"body": S((0, E1), (1.5, (1.015, 1.025, 1.015)), (3.0, E1)), "hoofd": R((0, N0), (0.9, (0, 10, 0)), (1.6, (4, -8, 0)), (3.0, N0)),
            "arm_l": zwaai(3, 3.0), "arm_r": zwaai(-3, 3.0), "tail": zwaai(10, 1.5, 1)}
    if rol == "drukduim":
        idle["duim_l"] = R((0, N0), (1.0, N0), (1.2, (0, 0, -10)), (1.4, N0), (3.0, N0))       # (he taps his thumb: counting)
    walk = {**mens_loop(1.0, 28, 20), "tail": zwaai(14, 1.0, 1)}
    if stil:
        walk = copy.deepcopy(idle)
    blij = {"root": P((0, N0), (0.2, (0, 2.4, 0)), (0.4, N0), (0.6, (0, 2.4, 0)), (0.8, N0)),
            "arm_r": R((0, (0, 0, 120)), (0.2, (0, 0, 150)), (0.4, (0, 0, 120)), (0.6, (0, 0, 150)), (0.8, (0, 0, 120))),
            "hoofd": R((0, (-6, 0, 6)), (0.4, (-6, 0, -6)), (0.8, (-6, 0, 6))), "tail": zwaai(24, 0.4, 1)}
    if stil:
        blij = {"hoofd": R((0, N0), (0.4, (-6, 0, 8)), (0.8, (-6, 0, -8)), (1.2, N0)), "body": S((0, E1), (0.4, (1.03, 1.03, 1.03)), (0.8, E1))}
    praat = {"hoofd": R((0, N0), (0.2, (10, 0, 0)), (0.4, (-4, 0, 0)), (0.6, (8, 0, 0)), (1.0, N0)), "arm_r": _heen(1.0, -40, 0.45), "arm_l": _heen(1.0, -14, 0.6)}
    return {"idle": anim(3.0, idle), "walk": anim(1.0, walk) if not stil else anim(3.0, walk), "blij": anim(0.8 if not stil else 1.2, blij), "praat": eens(1.0, praat)}


MATEN = []


def npcs(a):
    om = 0
    modellen_ = {}
    for rol, (bron, maker, _s) in ROLLEN.items():
        m = concept(bron, "vr_zone10_npc_" + rol, maker)
        if rol == "mika_opzichter":
            _vriendelijk(m)
        modellen_[rol] = m
    gelijk(modellen_["drukduim"], modellen_["drukduim_blij"])
    MATEN.clear()
    for rol, m in modellen_.items():
        anims = alleen_bestaand(npc_anims(rol), m)
        om += z9.anims_om(anims, lambda an, g=m: g)
        controleer(rol, m, anims)
        top = bovenkant(m) / 16
        s = ROLLEN[rol][2] if ROLLEN[rol][2] is not None else round(min(0.95, 2.25 / top), 2)
        print("   npc", rol, kubussen(m), "TE VEEL" if kubussen(m) > 190 else "", schrijf(a, None, m, entity_root=True), "top %.2f x %.2f" % (top, s))
        anims_schrijf(a, None, "vr_zone10_npc_" + rol, anims, entity_root=True)
        breedte = max(max(abs(c["origin"][0]), abs(c["origin"][0] + c["size"][0])) for b in m["bones"] for c in b["cubes"]) * 2 / 16 * s
        hoog = top * s
        if rol in ("kristalreus",):        # (lying down)
            hoog, breedte = 2.2, 3.0
        if rol == "vlerk":
            hoog = 2.0
        MATEN.append((rol, s, round(min(max(0.8, breedte * .7), 3.4), 1), round(min(hoog, 1.95) if hoog < 2.8 else hoog * .92, 2), round(top * s, 2)))
    os.makedirs(os.path.dirname(JAVA_MATEN), exist_ok=True)
    with open(JAVA_MATEN, "w", encoding="utf-8", newline="\n") as f:
        f.write("package nl.juiced.guhs.feature.vadsrijk.zone10.wezens.figuren;\n\n")
        f.write("/** GENERATED by tools/features/zone10_modellen.py: scale, hitbox width and height, top of the model per figure (the role, model vr_zone10_npc_<rol>). */\n")
        f.write("final class Z10FigurenMaten {\n    private Z10FigurenMaten() {\n    }\n\n    static void vul() {\n")
        for rol, s, b, h, t in MATEN:
            f.write(f'        Z10Figuren.soort("{rol}", {s:g}f, {b:g}f, {h:g}f, {t:.2f}f);\n')
        f.write("    }\n}\n")
    return om


# =====================================================================================================================
# E) gear: icons and worn looks
# =====================================================================================================================
HOUT, GEEL = (150, 96, 58), (236, 184, 60)
NACHTB, LAMPJE = (52, 64, 104), (255, 214, 120)
ROZE, LILA = (232, 140, 190), (206, 150, 255)
KOPER, KRISTALROZE = (196, 116, 74), (240, 150, 200)
VILT_R, VILT_J, VILT_M, IJZER = (120, 116, 128), (96, 110, 140), (150, 110, 150), (78, 80, 90)
# id: (slot kind, Dutch name, colour, accent); item id = "vr_zone10_mob_" + id
GEAR = {
    "stuthelm": ("hoofd", "Stuthelm", GEEL, HOUT), "stutschort": ("borst", "Stutschort", HOUT, GEEL), "stutbroek": ("benen", "Stutbroek", (120, 82, 54), GEEL),
    "stutlaarzen": ("voeten", "Stutlaarzen", (104, 70, 48), GEEL), "stutwanten": ("handschoenen", "Stutwanten", HOUT, (206, 60, 70)), "stutsjaal": ("cape", "Stutsjaal", (206, 60, 70), GEEL),
    "smokkelpet": ("hoofd", "Smokkelpet", NACHTB, LAMPJE), "smokkelvest": ("borst", "Smokkelvest", NACHTB, LAMPJE), "smokkelbroek": ("benen", "Smokkelbroek", (44, 52, 86), LAMPJE),
    "smokkellaarzen": ("voeten", "Smokkellaarzen", (40, 44, 64), LAMPJE), "smokkelwanten": ("handschoenen", "Smokkelwanten", NACHTB, (110, 200, 255)),
    "smokkelsjaal": ("cape", "Smokkelsjaal", (70, 86, 140), LAMPJE),
    "zoemhelm": ("hoofd", "Zoemhelm", ROZE, LILA), "zoemschort": ("borst", "Zoemschort", ROZE, LILA), "zoemrok": ("benen", "Zoemrok", (206, 120, 170), LILA),
    "zoemlaarzen": ("voeten", "Zoemlaarzen", LILA, ROZE), "zoemwanten": ("handschoenen", "Zoemwanten", ROZE, LILA), "zoemsjaal": ("cape", "Zoemsjaal", LILA, ROZE),
    "kiezelring": ("ring", "Kiezelring", (150, 146, 140), KOPER), "kandijring": ("ring", "Kandijring", (240, 236, 240), (255, 150, 196)),
    "lampketting": ("ketting", "Lampjesketting", KOPER, LAMPJE), "kristaloorbel": ("oorbel", "Kristaloorbel", KOPER, KRISTALROZE),
    "touwarmband": ("armband", "Touwarmband", (190, 160, 110), (206, 60, 70)),
    "bergwerkwanten": ("handschoenen", "Bergwerkwanten", KOPER, KRISTALROZE), "bergwerkcape": ("cape", "Bergwerkcape", KOPER, KRISTALROZE),
    "bergwerkarmband": ("armband", "Bergwerkarmband", KOPER, KRISTALROZE), "bergwerklaarzen": ("voeten", "Bergwerklaarzen", KOPER, KRISTALROZE),
    "mijnkoninghelm": ("hoofd", "Mijnkoningshelm", KOPER, (150, 220, 255)), "mijnkoningschort": ("borst", "Mijnkoningsschort", (140, 92, 60), (150, 146, 140)),
    "mijnkoningwanten": ("handschoenen", "Mijnkoningswanten", (140, 92, 60), KOPER), "mijnkoninglaarzen": ("voeten", "Mijnkoningslaarzen", (120, 80, 52), KOPER),
}
for _k, (_vilt, _klas) in {"r": (VILT_R, "ridder"), "j": (VILT_J, "jager"), "m": (VILT_M, "magier")}.items():
    GEAR[f"persvilthelm_{_k}"] = ("hoofd", "Persvilthelm", _vilt, IJZER)
    GEAR[f"persviltjas_{_k}"] = ("borst", "Persvilten jas", _vilt, IJZER)
    GEAR[f"persviltwanten_{_k}"] = ("handschoenen", "Persviltwanten", _vilt, IJZER)
    GEAR[f"persviltlaarzen_{_k}"] = ("voeten", "Persviltlaarzen", _vilt, IJZER)
#: which vanilla armour shape a worn piece is tinted from
STOF = {"stut": "iron", "bergwerk": "iron", "mijnkoning": "iron", "smokkel": "leather", "persvilt": "leather", "zoem": "gold"}


def _vorktop(d):
    d.lijn(9, 7, 11, 5, (200, 204, 214))
    d.lijn(10, 4, 10, 0, (220, 224, 236), dik=1)
    d.lijn(13, 4, 13, 0, (220, 224, 236), dik=1)
    d.rect(10, 4, 13, 5, (200, 204, 214))
    d.px(11, 1, (255, 190, 225))


def _lantaarntop(d):
    d.rect(9, 1, 14, 2, (60, 54, 58))
    d.rect(10, 3, 13, 7, (255, 214, 120))
    d.px(11, 4, (255, 246, 210))
    d.rect(9, 8, 14, 8, (60, 54, 58))


def _scherftop(d):
    d.poly([(9, 7), (12, 0), (15, 5), (12, 9)], (240, 150, 200))
    d.px(12, 3, (255, 220, 240))


#: weapons: id: (Dutch name, icon maker); item id = "vr_zone10_" + id
WAPENS = {
    "pikzwaard": ("Pikzwaard", lambda: zwaard((200, 204, 214), GEEL)),
    "mijnhamer": ("Mijnhamer", lambda: knots(HOUT, (120, 124, 134))),
    "lorrieboog": ("Lorrieboog", lambda: boog(HOUT, (96, 98, 108))),
    "spijkerkruisboog": ("Spijkerkruisboog", lambda: kruisboog((104, 70, 48), (150, 154, 168))),
    "zoemvork": ("Zoemvork", lambda: staf(_vorktop)),
    "kaarsvetstaf": ("Kaarsvetstaf", lambda: staf(_lantaarntop)),
}
#: the field bosses' named items: type: (item id, Dutch name, icon maker, handheld)
BAAS_ITEMS = {
    "zone10_baas_boorkopknots": ("vr_zone10_baas_boorkopknots", "Boorkop van de Huurworm", lambda: knots((96, 98, 108), (200, 204, 214)), True),
    "zone10_baas_koppelingboog": ("vr_zone10_baas_koppelingboog", "Koppelingboog", lambda: boog((70, 68, 76), (250, 140, 50)), True),
    "zone10_baas_moertje": ("vr_zone10_baas_moertje", "Moertje", lambda: z2.sieraad_icoon("ring", (150, 154, 168), (236, 184, 60), 10301), False),
    "zone10_baas_neuriestaf": ("vr_zone10_baas_neuriestaf", "Neuriescherf", lambda: staf(_scherftop), True),
    "zone10_baas_reuzenpleister": ("vr_zone10_baas_reuzenpleister", "Reuzenpleister", lambda: z4.nieuw_icoon("cape", (240, 200, 170), KRISTALROZE, 10302), False),
    "zone10_baas_snurkkristal": ("vr_zone10_baas_snurkkristal", "Reuzensnurk", lambda: z2.sieraad_icoon("ketting", KOPER, KRISTALROZE, 10303), False),
}
#: trophies: boss: (item id, Dutch name, colour)
TROFEEEN = {"boorworm": ("vr_zone10_baas_trofee_boorworm", "Trofee: De Grote Boorworm", (196, 116, 74)),
            "kristalreus": ("vr_zone10_baas_trofee_kristalreus", "Trofee: De Kristalreus", (240, 150, 200))}


def iconen(a, w=vw._schrijf_json):
    for i, (k, (soort, _nl, kl, acc)) in enumerate(GEAR.items()):
        if soort in ("hoofd", "borst", "benen", "voeten"):
            ic = vw.icoon(soort, kl, acc, None, 10200 + i)
        elif soort in ("ring", "ketting", "oorbel"):
            ic = z2.sieraad_icoon(soort, kl, acc, 10200 + i)
        else:
            ic = z4.nieuw_icoon(soort, kl, acc, 10200 + i)
        z9._item(a, w, "vr_zone10_mob_" + k, f"{WSUB}/{k}", ic)
    for k, (_nl, icoon) in WAPENS.items():
        z9._item(a, w, "vr_zone10_" + k, f"{WSUB}/{k}", icoon(), handheld=True)
    for t, (iid, _n, icoon, hand) in BAAS_ITEMS.items():
        z9._item(a, w, iid, f"{BSUB}/{t}", icoon(), hand)
    for i, (baas, (iid, _n, kl)) in enumerate(TROFEEEN.items()):
        z9._item(a, w, iid, f"{BSUB}/trofee_{baas}", z3.trofee_icoon(kl, 10310 + i))
    return len(GEAR) + len(WAPENS) + len(BAAS_ITEMS) + len(TROFEEEN)


# the shapes: zone 9's tinted vanilla looks (iron = Kaft, leather = Vouw, gold = Inkt) in this worktree, the light taken back out
_Z9_BRON = {("iron", "hoofd"): "kafthelm", ("iron", "borst"): "kaftkuras", ("iron", "benen"): "kaftbroek", ("iron", "voeten"): "kaftlaarzen",
            ("leather", "hoofd"): "vouwhoed", ("leather", "borst"): "vouwvest", ("leather", "benen"): "vouwbroek", ("leather", "voeten"): "vouwlaarzen",
            ("gold", "hoofd"): "inkthoed", ("gold", "borst"): "inktgewaad", ("gold", "benen"): "inktrok", ("gold", "voeten"): "inktlaarzen"}


def _vorm(a, laag, stof, soort):
    """The light (0..1) and alpha of a vanilla armour layer, from zone 9's tinted copy (its colour divided out again)."""
    bron = _Z9_BRON[stof, soort]
    pad = os.path.join(a, "textures", "entity", "equipment", laag, "vr_z9_mob_" + bron + ".png")
    if not os.path.exists(pad):
        return None
    px = np.asarray(Image.open(pad).convert("RGBA")).astype(float)
    kl = np.array(z9.GEAR[bron][2], float)
    c = int(np.argmax(kl))
    l = np.clip(px[..., c] / kl[c], 0, 1)[..., None]
    return l, px[..., 3]


def uiterlijken(a, w=vw._schrijf_json):
    n = 0
    for hid, (soort, _nl, kl, acc) in GEAR.items():
        if soort not in ("hoofd", "borst", "benen", "voeten"):
            continue
        stof = next(v for k, v in STOF.items() if hid.startswith(k))
        uid = "vr_zone10_mob_" + hid
        w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}], "humanoid_leggings": [{"texture": "guhs:" + uid}]}})
        for laag in ("humanoid", "humanoid_leggings"):
            v = _vorm(a, laag, stof, soort)
            doel = os.path.join(a, "textures", "entity", "equipment", laag, uid + ".png")
            if v is None:
                print("zone10_modellen: no shape for", doel)
                continue
            l, alpha = v
            rgb = np.array(kl, float) * l
            if hid.startswith(("stuthelm", "mijnkoninghelm")) and laag == "humanoid":   # (a lamp on the front of the helmet)
                rgb[2:4, 11:13] = LAMPJE
            out = np.dstack([np.clip(rgb, 0, 255), alpha]).astype(np.uint8)
            os.makedirs(os.path.dirname(doel), exist_ok=True)
            Image.fromarray(out).save(doel)
            n += 1
    return n


# =====================================================================================================================
def modellen(a, delen=None):
    """Every model, texture and animation (only with the concept folder)."""
    if not os.path.isdir(CONCEPT):
        print("zone10_modellen: no concept folder, models stay as they are:", CONCEPT)
        return {}
    uit = {}
    om = 0
    if not delen or "wezens" in delen:
        o, uit["wezens"] = wezens(a)
        om += o
    if not delen or "bazen" in delen:
        o, uit["bazen"] = bazen(a)
        om += o
    if not delen or "pets" in delen:
        o, uit["pets"] = pets(a)
        om += o
    if not delen or "npc" in delen:
        om += npcs(a)
    print("   ", om, "keyframes in GeckoLib's order;", z9.OMGEREKEND[0], "rotations about two or more axes converted")
    return uit


if __name__ == "__main__":
    A = os.path.join("src", "main", "resources", "assets", "guhs")
    delen = [x.split("=")[1] for x in sys.argv if x.startswith("alleen=")]
    info = modellen(A, delen)
    if not delen or "iconen" in delen:
        print("icons:", iconen(A))
    if not delen or "uiterlijken" in delen:
        print("worn looks:", uiterlijken(A))
    for deel, d in info.items():
        for naam, v in d.items():
            print(deel, naam, v)
    print("glowmasks:", GEGLOEID)
