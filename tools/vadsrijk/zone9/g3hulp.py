"""Helper of slice geb3 (zone 9, tales 02 03 04 11 12 13): local window, terrain, furniture, trees, checks and pictures.

Every sprookje_<nn>.py has:
  bouw(W, x, y, z)   draws the tale; (x, z) = middle of the round field, y = the cell the feet stand in on the page
  terrein(X, Z, h, water, x, y, z, straal=STRAAL)   flat field for the world builder (before bouw): (h, water, rots); RAND blocks of blend
  STRAAL             radius of the field (the buildings stay inside; a smaller straal only trims the open lawn)
  DOOS               local box (x1, z1, x2, z2, y1, y2) that bouw() may touch (y2 and x2/z2 excluded; y relative to the feet)
  ankers, beweging   module lists filled by bouw (local coordinates); the window gets the world ones (W.ankers, W.beweging)
  MIDDEN             the place in the book (RENDERS_SPROOKJES.md versie 2)
Inside the files the ground level is written as Y = 64 (the numbers of the renders); start() shifts the window.
Where a plant is put down, the block under it becomes real grass (paper grass would let it pop off on an update).
"""
import ctypes
import json
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
KIT = os.path.abspath(os.path.join(HIER, "..", "zone8", "kit"))
for _p in (KIT, HIER):
    if _p not in sys.path:
        sys.path.insert(0, _p)
import adapter as A  # noqa: E402
import rvorm as F  # noqa: E402
import rbouw as B  # noqa: E402
import binnen as N  # noqa: E402
from adapter import Mix, hash3, vnoise, vnoise3, glad  # noqa: E402,F401
from rvorm import trap, plaat, stam, luik, lantaarn, PI, BLAD, RICHT, TEGEN  # noqa: E402,F401

Y = 64
RAND = 16
GRAS = "grass_block[snowy=false]"
VAT = N.VAT
KANDEL = N.KANDEL
HANG = N.HANG
LUCHT = None
BEELDEN = os.path.abspath(os.path.join(A.ROOT, "..", "guhs_vw_tools", "z9_geb_beelden"))


def gf(b, f):
    """guhs block with only a facing."""
    return "guhs:%s[facing=%s]" % (b, f)


# ------------------------------------------------------------------------------------------------ window, anchors, terrain
class Klok:
    """The shifted window plus the local lists of the module."""


def start(mod, W, x, y, z):
    V = W.verschoven(x, y - Y, z)
    mod.ankers.clear()
    mod.beweging.clear()
    V._mod = mod
    return V


def anker(V, id_, x, y, z, yaw=0, wat=""):
    """Anchor; id without prefix z9_; (x, y, z) local cell of the feet with ground = 64; yaw 0 south, 90 west, 180 north, 270 east."""
    V.anker("z9_" + id_, x, y, z, yaw, wat)
    V._mod.ankers["z9_" + id_] = dict(p=(math.floor(x), math.floor(y) - Y, math.floor(z)), yaw=yaw, wat=wat)
    k = id_.split("_")[-1]
    if "_" in id_ and k in NPCS and id_.count("_") == 1:
        V.anker("z9_" + k, x, y, z, yaw, wat)
        V._mod.ankers["z9_" + k] = dict(p=(math.floor(x), math.floor(y) - Y, math.floor(z)), yaw=yaw, wat=wat)


# NPC ids of VERHAAL9 chapter 11: their stand spot is also registered under the plain id
NPCS = ("geeuw", "wekker", "doornguhsje", "wafel", "peperkoek", "kaas", "wolf", "guhbin", "kleinejan", "tukje", "alice", "haas", "hoedenguh", "grijnsguh", "hartenguhgin",
        "remise", "pietje", "gelaarsd", "markies", "grootspraak", "links", "repelguhtje", "vlasje", "nogmeer")


def decor(V, nn, r, delen, bord, yaw=180):
    """Mandatory anchors of a tale: z9_<nn>_slotbord (the empty board), z9_<nn>_decor (anchor block behind the house) and what opens per
    player: delen = [(what, dx, height, size)], hinge line along x on the ground behind the fixed scenery (arc of radius r - 1, drawn by
    wereld9). Nothing of it is a block here."""
    V.anker("z9_%s_slotbord" % nn, bord[0], Y, bord[1], yaw, "bordblok vr_z9_slotbord (cel ervoor: %d, %d)" % (bord[0], bord[1] + 1))
    V._mod.ankers["z9_%s_slotbord" % nn] = dict(p=(bord[0], 0, bord[1]), yaw=0, wat="slotbord")
    z = -(r - 4)
    V.anker("anker_z9_%s_decor" % nn, 0, Y, z, 0, "ankerblok vr_z9_decor, midden van het decor")
    V.anker("z9_%s_decor" % nn, 0, Y, z, 0, "ankerblok vr_z9_decor, midden van het decor (achter het huis)")
    V._mod.ankers["z9_%s_decor" % nn] = dict(p=(0, 0, z), yaw=0, wat="decoranker")
    for (wat, dx, h, maat) in delen:
        beweeg(V, "decor", dx, Y, -(r - 3), deel=wat, hoogte=h, maat=maat, scharnier=[(dx - maat // 2, 0, -(r - 3)), (dx + maat // 2, 0, -(r - 3))],
               noot="klapt per speler op achter het vaste decor; scharnierlijn langs x op de grond")


def opruimen(V, r, y1=Y - 2, y2=Y + 60, maxn=60):
    """Loose bits of leaves that hang free."""
    from scipy import ndimage
    b = V.box(-r - 6, y1, -r - 6, r + 6, y2, r + 6)
    vv = V.v[b[0]]
    vv[(np.hypot(b[1] + .5, b[3] + .5) > r + 1) & np.isin(vv, [i for i, s in enumerate(V.pal) if 'leaves' in s])] = 0
    lb, n = ndimage.label(vv != 0, np.ones((3, 3, 3), bool))
    tel = np.bincount(lb.ravel())
    vast = np.unique(lb[:, 0, :])
    for c in range(1, n + 1):
        if tel[c] <= maxn and c not in vast:
            m = lb == c
            if all("leaves" in V.pal[i] for i in np.unique(vv[m])):
                vv[m] = 0


def beweeg(V, wat, x, y, z, **k):
    """Something that should move or be a model: anchor plus a note for slice spelen9."""
    V.beweeg(wat, x, y, z, **k)
    V._mod.beweging.append(dict(wat=wat, p=(math.floor(x), math.floor(y) - Y, math.floor(z)), **k))


def vlak(X, Z, h, water, x, y, z, straal, rand=RAND):
    """Terrain of a tale: a flat round field on y, blending to the page's own height. h = stand height (float)."""
    h, water = np.array(h, float), np.array(water, bool)
    d = np.hypot(X - x, Z - z)
    f = 1 - glad(straal, straal + rand, d)
    h = np.where(f > 0, h + (y - h) * f, h)
    h = np.where(d <= straal, y, h)
    water = water & (d > straal)
    return h, water, np.zeros(h.shape, bool)


# ------------------------------------------------------------------------------------------------ ground and plants
def grond(V, x, z, s, y=Y):
    V.zet(x, y - 1, z, s)


def pad(V, pts, br=3, mat=None, y=Y):
    """Path in the ground (no step)."""
    mat = mat or Mix(("packed_mud", 3), ("smooth_sandstone", 2), ("mud_bricks", 2), seed=3)
    p = [np.array(q, float) for q in pts]
    for a, b in zip(p[:-1], p[1:]):
        n = max(2, int(np.linalg.norm(b - a) * 2))
        for i in range(n + 1):
            q = a + (b - a) * i / n
            V.vorm(q[0] - br, y - 1, q[1] - br, q[0] + br, y - 1, q[1] + br,
                   lambda X, Q, Z: np.hypot(X - q[0], Z - q[1]) < br / 2 + .6 * vnoise(X, Z, 5, 4), mat, alleen=_grondids(V))


def _grondids(V):
    return [i for i, s in enumerate(V.pal) if any(k in s for k in ("grass_block", "papier", "white_terracotta", "smooth_sandstone", "birch_planks", "dirt", "packed_mud", "mud_bricks"))]


def plant(V, x, z, s, y=Y, onder=GRAS):
    """Flower or sprig on real grass, only on free ground."""
    x, z = math.floor(x), math.floor(z)
    g = V.get(x, y - 1, z)
    if V.leeg(x, y, z) and ("grass_block" in g or "papier" in g or "moss" in g):
        if "grass_block" not in g and "moss" not in g:
            V.zet(x, y - 1, z, onder)
        V.zet(x, y, z, s)


BLOEM = ("poppy", "dandelion", "oxeye_daisy", "cornflower", "orange_tulip", "pink_tulip", "allium", "azure_bluet", "white_tulip")


def bloemen(V, n, r0, r1, soorten=BLOEM, seed=3, vrij=()):
    """Patches of flowers between two radii; vrij = [(x, z, r)] that stay open."""
    for k in range(n):
        a, r = k * 2.39996 + seed, r0 + (r1 - r0) * math.sqrt((k + .5) / n)
        x, z = int(r * math.cos(a)), int(r * math.sin(a))
        if any(math.hypot(x - q, z - w) < s for (q, w, s) in vrij):
            continue
        for (dx, dz) in ((0, 0), (1, 0), (0, 1), (-1, 1))[:1 + int(hash3(x, 0, z, seed) * 3.9)]:
            plant(V, x + dx, z + dz, soorten[int(a * .7 + r * .2) % len(soorten)] if hash3(x + dx, 1, z + dz, seed) > .3 else "short_grass")


def boom(V, x, z, soort="oak", h=7, r=3.6, y=Y, seed=0):
    for a in range(-1, 2):
        for c in range(-1, 2):
            g = V.get(x + a, y - 1, z + c)
            if "papier" in g:
                V.zet(x + a, y - 1, z + c, GRAS)
    F.boom(V, x, y, z, soort, h, r, seed)


def bloeiboom(V, x, z, h=6, r=3.4, y=Y):
    boom(V, x, z, "azalea", h, r, y)


def paddenstoel(V, x, z, h=5, r=3.2, hoed="red_mushroom_block", y=Y, stip=True):
    """Giant mushroom with a solid stem (1 thick or a plus)."""
    al = "[down=true,east=true,north=true,south=true,up=true,west=true]"
    V.omw(x + .5, z + .5, y, [1.2 if r > 3 else .6] * h, "mushroom_stem" + al)
    n = int(math.ceil(r * .75))
    V.omw(x + .5, z + .5, y + h - 1, [r + .3], hoed + al, hol=1.3)
    V.omw(x + .5, z + .5, y + h, [r * math.sqrt(max(.06, 1 - (k / (r * .75)) ** 2)) + .3 for k in range(n)], hoed + al)
    if stip:
        for k in range(7):
            a = k * 2.4
            q = r * (.3 + .6 * (k % 2))
            xx, zz = math.floor(x + .5 + math.cos(a) * q), math.floor(z + .5 + math.sin(a) * q)
            for yy in range(y + h + n, y + h - 2, -1):
                if "mushroom_block" in V.get(xx, yy, zz):
                    V.zet(xx, yy, zz, "mushroom_stem" + al)
                    break


# ------------------------------------------------------------------------------------------------ furniture and small things
def raam(V, cx, cz, r, hoek, y, b=3, h=3, kader="stripped_dark_oak_log[axis=y]", glas="yellow_stained_glass_pane", diep=3, uit=0):
    """Flat window in a round wall: hoek 0 east, 90 south, 180 west, 270 north; b x h glass, frame one thick on radius r."""
    c, s = round(math.cos(math.radians(hoek))), round(math.sin(math.radians(hoek)))
    n = b // 2
    R = int(math.floor(r))
    ox, oz = math.floor(cx), math.floor(cz)
    for k in range(-n - 1, n + 2):
        for d in range(-diep, 3):
            x, z = ox + c * (R + d) - s * k, oz + s * (R + d) + c * k
            for q in range(-1, h + 1):
                rand = abs(k) == n + 1 or q in (-1, h)
                if d == uit:
                    V.zet(x, y + q, z, kader if rand else glas)
                elif not rand or d > uit:
                    if d > uit and rand:
                        continue
                    V.zet(x, y + q, z, None)


def stoel(V, x, y, z, rug, hout="spruce"):
    V.zet(x, y, z, trap(hout, rug))


def tafel(V, x1, z1, x2, z2, y, hout="spruce", kleed=None):
    V.vul(x1, y, z1, x2, y, z2, plaat(hout, "top"))
    if kleed:
        V.vul(x1, y + 1, z1, x2, y + 1, z2, kleed)


def lamp_hang(V, x, y, z, blok=HANG):
    """Hanging lamp at (x, y, z) with a chain up to the ceiling."""
    V.zet(x, y, z, blok)
    for k in range(1, 20):
        if not V.leeg(x, y + k, z):
            return
        V.zet(x, y + k, z, N.KETTING)


def lantaarnpaal(V, x, z, h=3, hout="spruce", y=Y):
    V.vul(x, y, z, x, y + h - 1, z, hout + "_fence")
    V.zet(x, y + h, z, lantaarn())


def wandbord(V, x, y, z, f, regels, hout="spruce"):
    V.bord(x, y, z, regels, hout=hout, muur=f)


def bord(V, x, z, regels, rot=0, hout="spruce", y=Y):
    V.bord(x, y, z, regels, hout=hout, rot=rot)


def bordpaneel(V, x, y, z, w, h, f, regels, hout="spruce", achter=None):
    """Panel of planks (w x h, left bottom (x, y, z)), facing north or south, signs in the middle row; regels = list of sign texts."""
    s = 1 if f == "south" else -1
    V.vul(x, y, z, x + w - 1, y + h - 1, z, achter or (hout + "_planks"))
    n = len(regels)
    x0 = x + (w - n) // 2
    for k, r in enumerate(regels):
        kk = k if f == "south" else n - 1 - k
        V.bord(x0 + kk, y + h // 2, z + s, r, hout=hout, muur=f)


def huisraad(V, rij, y, f="south"):
    """[(x, z, spec[, facing])] furniture specs of the kit ('top+under' allowed)."""
    for q in rij:
        N.zet_meubel(V, q[0], y, q[1], q[2], q[3] if len(q) > 3 else f)


def gat(V, x1, y1, z1, x2, y2, z2):
    V.vul(x1, y1, z1, x2, y2, z2, None)


def hek_ring(V, cx, cz, r, y, hek, vrij=()):
    """4-connected fence ring on radius r; vrij = [(a0, a1)] degrees without fence."""
    b = V.box(cx - r - 1, y, cz - r - 1, cx + r + 1, y, cz + r + 1)
    sl, x, yy, z = b
    d = np.hypot(x + .5 - cx, z + .5 - cz)
    g = np.degrees(np.arctan2(z + .5 - cz, x + .5 - cx)) % 360
    m = (d <= r) & (d > r - 1.05)
    for (a, c) in vrij:
        m &= ~(((g - a) % 360) <= ((c - a) % 360))
    V.put(sl, m, hek, x, yy, z, keep=True)


def rond_dak(V, cx, cz, y, prof, vol, tr, hol=1.4):
    """Round roof of full blocks with stair blocks on the step edges (softer than plain rings). tr = stair name or None."""
    V.omw(cx, cz, y, prof, vol, hol=hol)
    if not tr:
        return
    R = max(prof) + 2
    for k in range(len(prof)):
        r1 = prof[k]
        r0 = prof[k + 1] if k + 1 < len(prof) else 0
        b = V.box(cx - R, y + k + 1, cz - R, cx + R, y + k + 1, cz + R)
        if not b:
            continue
        sl, x, yy, z = b
        dx, dz = x + .5 - cx, z + .5 - cz
        d = np.hypot(dx, dz)
        m = (d <= min(r1, r0 + 1.15)) & (d > r0)
        kl = np.abs(dx) > np.abs(dz)
        for f, mm in (("west", kl & (dx > 0)), ("east", kl & (dx <= 0)), ("north", ~kl & (dz > 0)), ("south", ~kl & (dz <= 0))):
            V.put(sl, m & mm, trap(tr, f), x, yy, z, keep=True)


# ------------------------------------------------------------------------------------------------ test window, checks, pictures
def rustig():
    try:
        ctypes.windll.kernel32.SetPriorityClass(ctypes.windll.kernel32.GetCurrentProcess(), 0x4000)
    except Exception:
        pass


def proef(mod, diep=48, hoog=70):
    mx, my, mz = mod.MIDDEN
    n = mod.STRAAL + 14
    W = A.Venster(mx - n, mz - n, mx + n + 1, mz + n + 1, my - diep, my + hoog)
    h = np.full((W.s[0], W.s[2]), my, int)
    W.vul_kolommen(h)
    W.spoor()
    mod.bouw(W, mx, my, mz)
    return W


def keur(mod, W, start, log=print):
    """start = local stand cells (ground 64) of the entrances, connected outside."""
    import keuring
    mx, my, mz = mod.MIDDEN
    s = [(p[0] + mx, p[1] - Y + my, p[2] + mz) for p in start]
    keuring.STEUN_ONDER = tuple(t for t in keuring.STEUN_ONDER if t not in ('red_mushroom', 'brown_mushroom')) + ('red_mushroom[', 'brown_mushroom[')
    R = keuring.keur(W, s, log=log)
    log("springen binnen het bereikte gebied:", R["springen"])
    keuring.water_open(W, log=log)
    # reach of the drawing
    r = W._raak[0]
    q = np.argwhere(r)
    lo, hi = q.min(0), q.max(0)
    d = np.hypot(q[:, 0] + W.o[0] + .5 - mx - .5, q[:, 2] + W.o[2] + .5 - mz - .5)
    log("doos lokaal x %d..%d z %d..%d y %d..%d, verste blok %.1f van het midden (STRAAL %d)" % (
        lo[0] + W.o[0] - mx, hi[0] + W.o[0] - mx, lo[2] + W.o[2] - mz, hi[2] + W.o[2] - mz, lo[1] + W.o[1] - my, hi[1] + W.o[1] - my, d.max(), mod.STRAAL))
    v = q[np.argmax(d)] + W.o
    log('verste blok lokaal', v[0] - mx, v[1] - my, v[2] - mz, W.get(*v))
    onb = A.Omzet(W)
    fout = onb.B.controleer(onb.pal)
    log("onbekende blokken:", fout)
    return R


LICHTBRON = ("lantern", "campfire", "candle", "lampion", "sea_lantern", "glowstone", "shroomlight", "jack_o", "lampjestegel", "froglight", "end_rod", "lampje", "kandelaar", "torch")


def lampen(W):
    out = []
    for i, s in enumerate(W.pal):
        n = s.split("[")[0]
        if any(k in n for k in LICHTBRON) and "lit=false" not in s:
            for p in np.argwhere(W.v == i):
                out.append(tuple(int(q) + o + .5 for q, o in zip(p, W.o)))
    return np.array(out or [(0, -999, 0)])


def foto(mod, W, shots, klad=True, spp=14, threads=4, b=1600, h=900, licht=None):
    """shots = [(name, pos, kijk, fov[, dict(binnen=True)])] local (ground 64). Lamps light the inside (tracer of renders-sprookjes groep3)."""
    bron = os.path.abspath(os.path.join(A.ROOT, "..", "renders-sprookjes", "_bron", "groep3"))
    if os.path.isdir(bron):
        os.environ["GUHS_RIDDERS_BRON"] = bron
    import opname
    mx, my, mz = mod.MIDDEN
    L = lambda p: (p[0] + mx + .13, p[1] - Y + my + .17, p[2] + mz + .19)
    lp = lampen(W)
    sh = []
    for s in shots:
        k = dict(s[4]) if len(s) > 4 else {}
        pos, kijk = L(s[1]), L(s[2])
        if k.pop("binnen", False):
            d = np.linalg.norm(lp - np.array(pos), axis=1)
            q = lp[np.argsort(d)[:14]]
            q = q[np.linalg.norm(q - np.array(pos), axis=1) < 26]
            k["licht"] = dict(amb=(.62, .58, .54), nevel=0, lampen=[float(w) for p in q for w in (p[0], p[1], p[2], .95, .74, .46, 16)])
            k.setdefault("spp", 40 if not klad else 14)
        sh.append(dict(naam=s[0], pos=pos, kijk=kijk, fov=s[3], **k))
    uit = os.path.join(BEELDEN, "klad") if klad else BEELDEN
    opname.foto(W, sh, uit, klad=klad, spp=spp, threads=threads, b=b, h=h, licht=licht or dict(nevel=.25))


def hoofd(mod, start, shots, bewerk=None):
    """python sprookje_nn.py [keur] [foto [names]] [eind] [lijst] [tegels]"""
    rustig()
    W = proef(mod)
    A.log(mod.__name__, "palet", len(W.pal), "aangeraakt", int(W._raak[0].sum()), "ankers", len(W.ankers))
    arg = sys.argv[1:]
    if "keur" in arg or not arg:
        keur(mod, W, start)
    if "lijst" in arg:
        os.makedirs(BEELDEN, exist_ok=True)
        A.schrijf_lijsten(W, os.path.join(BEELDEN, os.path.basename(sys.argv[0])[:-3] + ".json"))
    if "tegels" in arg:
        d = os.path.join(os.environ["Z9UIT"], os.path.basename(sys.argv[0])[:-3])
        A.maak_tegels(W, d)
    if "foto" in arg:
        namen = [a for a in arg if a not in ("foto", "keur", "eind", "lijst", "tegels")]
        sh = [s for s in shots if not namen or any(n in s[0] for n in namen)]
        foto(mod, W, sh, klad="eind" not in arg)
    return W
