"""Zone 11 land II De Pompgordel (slice land2, BOUWPLAN11 2.2, 2.6, 3; VERHAAL11 4.2, 6.2, 7; SPELEN11 2.2, 4, 8.2, 10.3).

python tools/vadsrijk/zone11/land2.py [--droog] [--geen-pass] [--geen-tint] [--alleen site,...]

On the land's ground (126-z11, BASIS in land2_kit): the four pump stations (Zuid, Noord with the 64-high chimney + inner stair,
lookout and treasure, Oost with the campfire in an empty tank, De Grote Pomp = the field boss arena), De Stempelfabriek (cellar with
the writing table), De Pluismolen (sails = decor), De Kaasgasketels (three boilers, Raclette's office), Kamp Lekke Buis (a sawn-open
pipe 8 wide: doormat, hammocks, soup pot, campfire under a chimney pipe, shop, bed, return portal kept, the vegetable garden), sheds,
cranes, rails, scrap heaps, lamp posts and light, the Leidingpuzzel wall panels (spelen's start block), De Wijsvingerpoort's outer
face (the empty ring setting as decor with emblem, II and the name, the stone finger STIL, the doors and tower bands as decor,
posters), the 7 Kinderbriefjes of ring II, the ambacht spots, the anchors the story asks for -> plekken/land2.json.
Then the shared passes (verbind, vrijpad) and tint11 on our tiles. Rerunnable: always from BASIS in our columns.
"""
import argparse
import json
import math
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import land2_kit as K  # noqa: E402
import land2_plan as Q  # noqa: E402
import land2_stuk as S  # noqa: E402
import vorm11 as V  # noqa: E402
import plan11 as PL  # noqa: E402
from rvorm import trap, plaat  # noqa: E402

ROOT = K.ROOT
PLD = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken")
Y = S.Y
LOG = []


def log(*a):
    K.log(*a)
    LOG.append(" ".join(str(q) for q in a))


# ------------------------------------------------------------------ helpers
def midden(r):
    x0, z0, x1, z1 = r
    return (x0 + x1) // 2, (z0 + z1) // 2


def naar(van, doel):
    """the compass side of `doel` seen from `van` (dominant axis)."""
    dx, dz = doel[0] - van[0], doel[1] - van[1]
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


def zoek(cx, cz, w, d, hoek=None, afstand=0, rmax=60, marge=1, naam="?"):
    r = Q.zoek(cx, cz, w, d, hoek, afstand, rmax, marge)
    if r is None:
        log(f"  GEEN PLEK voor {naam} ({w}x{d}) bij {cx},{cz}")
    return r


class Plek:
    """one site: its pieces (callables drawing into a window) and its window box."""

    def __init__(self, naam, cx, cz):
        self.naam, self.cx, self.cz = naam, cx, cz
        self.stukken = []
        self.box = [cx, cz, cx, cz]
        self.ankers = {}

    def neem(self, r, fn, marge=14):
        if r is None:
            return
        self.stukken.append(fn)
        x0, z0, x1, z1 = r
        self.box = [min(self.box[0], x0 - marge), min(self.box[1], z0 - marge), max(self.box[2], x1 + marge), max(self.box[3], z1 + marge)]

    def anker(self, id_, x, y, z):
        self.ankers[id_] = [int(x), int(y), int(z)]
        self.box = [min(self.box[0], x - 4), min(self.box[1], z - 4), max(self.box[2], x + 4), max(self.box[3], z + 4)]


PLEKKEN = []
ANKERS = {}


def vloer_anker(pl, id_, x, z, rmax=12):
    """an anchor on the nearest free floor cell (stand y 100) to (x, z)."""
    v = Q.vrije_vloer(int(x), int(z), rmax)
    if v is None:
        log(f"  geen vloer voor {id_} bij {x},{z}")
        v = (int(x), int(z))
    pl.anker(id_, v[0], Y, v[1])
    return v


# ------------------------------------------------------------------ the pipe connections
def pijp_punt(x, z):
    """the nearest pipe axis point (x, y, z) in ring II to (x, z)."""
    best = None
    for k, pts in Q.PIJP.items():
        d = np.hypot(pts[:, 0] - x, pts[:, 2] - z)
        i = int(d.argmin())
        if best is None or d[i] < best[0]:
            best = (float(d[i]), pts[i])
    return best[1]


def duct(W, van, naar_, r=1.25):
    W.buis([van, naar_], r, S.LEIDING)


# ------------------------------------------------------------------ the pump house (hall + Leidingpuzzel panel + tap)
def pomphuis(pl, st, w, d, hoek, afstand, paneel=None, kraan_id=None, wiel_id=None, h=8):
    r = zoek(pl.cx, pl.cz, w, d, hoek, afstand, naam=f"pomphuis {st}")
    if r is None:
        return None
    x0, z0, x1, z1 = r
    mx, mz = midden(r)
    deur = naar((mx, mz), (pl.cx, pl.cz))
    achter = S.TEGEN[deur]
    p = pijp_punt(mx, mz)
    # the panel: on the inside of the back wall, in the middle, facing the door
    dx, dz = S.KANT[achter]
    if achter in ("north", "south"):
        bx, bz = mx, (z0 + 1 if achter == "north" else z1 - 1)
    else:
        bx, bz = (x0 + 1 if achter == "west" else x1 - 1), mz
    # the valve box (tap) outside, on the side towards the pipe, with the duct from the pipe
    zij = naar((mx, mz), (p[0], p[2]))
    if zij == deur:
        zij = S.RECHTS[deur]
    if zij == achter:
        zij = S.RECHTS[achter]
    sx, sz = S.KANT[zij]
    if zij in ("east", "west"):
        kx, kz = (x1 + 2 if zij == "east" else x0 - 3), mz - 1
    else:
        kx, kz = mx - 1, (z1 + 2 if zij == "south" else z0 - 3)
    Q.bezet(kx - 1, kz - 1, kx + 3, kz + 3, 0)
    wf = deur                                # the wheel looks the way the door looks
    wx, wz = kx + 1 + S.KANT[wf][0] * 2, kz + 1 + S.KANT[wf][1] * 2

    def teken(W):
        S.hal(W, x0, z0, x1, z1, h, deur=deur, deur_breed=3, dak="plat")
        # the back wall stays blind (the panel hangs there)
        for t in range(-3, 4):
            ax, az = (bx + t, bz + dz) if achter in ("north", "south") else (bx + dx, bz + t)
            for k in range(0, h - 1):
                W.zet(ax, Y + k, az, "polished_andesite" if k in (0, h - 2) else "smooth_stone")
        if paneel:
            W.zet(bx, Y, bz, f"guhs:vr_zone11_spel_paneel[facing={deur}]")
            W.zet(bx + S.KANT[deur][0] * 3, Y + 4, bz + S.KANT[deur][1] * 3, S.LICHT)
        # pump inside: two iron pump bodies with a pipe to the roof
        for s in (-1, 1):
            if achter in ("north", "south"):
                px_, pz_ = mx + s * (w // 2 - 3), mz
            else:
                px_, pz_ = mx, mz + s * (d // 2 - 3)
            W.vul(px_, Y, pz_, px_, Y + 1, pz_, "iron_block")
            W.zet(px_, Y + 2, pz_, "grindstone[face=floor,facing=north]")
            W.vul(px_, Y + 3, pz_, px_, Y + h - 2, pz_, "iron_bars")
        # the valve box, its wheel and the duct up to the pipe
        W.vul(kx, Y, kz, kx + 2, Y + 2, kz + 2, S.IJZER)
        W.vul(kx, Y - 1, kz, kx + 2, Y - 1, kz + 2, "polished_andesite")
        fx, fz = S.KANT[wf]
        S.wiel(W, kx + 1 + fx * 2, Y + 2, kz + 1 + fz * 2, "x" if wf in ("east", "west") else "z", r=1)
        duct(W, (kx + 1.5, Y + 2.5, kz + 1.5), (kx + 1.5, Y + 5.5, kz + 1.5))
        duct(W, (kx + 1.5, Y + 5.5, kz + 1.5), (p[0] + .5, Y + 5.5, p[2] + .5))
    pl.neem((min(x0, kx - 1), min(z0, kz - 1), max(x1, kx + 3), max(z1, kz + 3)), teken)
    # the door's outside cell + the panel
    dxo, dzo = S.KANT[deur]
    if deur in ("north", "south"):
        ox, oz = mx, (z0 - 2 if deur == "north" else z1 + 2)
    else:
        ox, oz = (x0 - 2 if deur == "west" else x1 + 2), mz
    if paneel:
        pl.anker(paneel, bx, Y, bz)
    if kraan_id:
        pl.anker(kraan_id, wx + S.KANT[wf][0], Y, wz + S.KANT[wf][1])
    if wiel_id:
        pl.anker(wiel_id, wx + S.KANT[wf][0] + S.KANT[S.RECHTS[wf]][0] * 2, Y, wz + S.KANT[wf][1] + S.KANT[S.RECHTS[wf]][1] * 2)
    return dict(r=r, deur=deur, buiten=(ox, oz), binnen=(mx, mz))


def tanks(pl, lijst):
    """lijst: (r, h, hoek, afstand, kwargs)."""
    uit = []
    for q, (r_, h_, hoek, af, kw) in enumerate(lijst):
        n = int(2 * r_ + 3)
        rr = zoek(pl.cx, pl.cz, n, n, hoek, af, naam=f"tank {pl.naam} {q}")
        if rr is None:
            continue
        mx, mz = midden(rr)
        cx, cz = mx + .5, mz + .5
        kw = dict(kw)

        p = pijp_punt(mx, mz)
        dp = math.hypot(p[0] - mx, p[2] - mz)

        def teken(W, cx=cx, cz=cz, r_=r_, h_=h_, kw=kw, p=p, dp=dp):
            S.tank(W, cx, cz, r_, h_, **kw)
            if r_ + 6 < dp < 34 and not kw.get("deur"):
                # a duct from the tank to the Vadsleiding (above head height)
                yy = Y + min(h_ - 3, 6) + .5
                ux, uz = (p[0] - cx) / dp, (p[2] - cz) / dp
                duct(W, (cx + ux * (r_ - .5), yy, cz + uz * (r_ - .5)), (p[0] + .5 - ux * 2.2, Y + 5.5, p[2] + .5 - uz * 2.2), r=1.0)
        pl.neem(rr, teken)
        uit.append((mx, mz, r_, h_, kw))
    return uit


def jaknikkers(pl, lijst):
    uit = []
    for q, (hoek, af) in enumerate(lijst):
        rr = zoek(pl.cx, pl.cz, 5, 9, hoek, af, naam=f"jaknikker {pl.naam} {q}")
        if rr is None:
            continue
        mx, mz = midden(rr)
        f = "south" if (q % 2 == 0) else "north"

        def teken(W, mx=mx, mz=mz, f=f):
            S.decor(W, mx, Y, mz, "jaknikker", f)
            for (a, b) in ((-2, -4), (2, -4), (-2, 4), (2, 4)):
                W.zet(mx + a, Y, mz + b, "andesite_wall")
            W.zet(mx, Y - 1, mz, "polished_deepslate")
        pl.neem(rr, teken)
        uit.append((mx, mz))
    return uit


def klein(pl, w, d, hoek, af, fn, naam, marge=1, rmax=60):
    rr = zoek(pl.cx, pl.cz, w, d, hoek, af, rmax=rmax, marge=marge, naam=f"{naam} {pl.naam}")
    if rr is None:
        return None
    pl.neem(rr, lambda W, rr=rr: fn(W, rr))
    return rr


def lampen(pl, n, af, start=0):
    for q in range(n):
        klein(pl, 1, 1, start + q * 360 / n, af, lambda W, r: S.lamppaal(W, r[0], r[1]), "lamp", marge=2)


# ===================================================================================================== the sites
def pomp_zuid():
    pl = Plek("pomp_zuid", 6255, -3135)
    ph = pomphuis(pl, "zuid", 15, 11, 10, 20, paneel="zone11_leidingpaneel_zuid", kraan_id="zone11_hoofdkraan", wiel_id="zone11_wiel_zuid", h=9)
    if ph:
        bx, bz = ph["buiten"]
        vloer_anker(pl, "zone11_gruyere", bx + 2, bz + 1)
        klein(pl, 6, 3, None, 0, lambda W, r: S.plantenbak(W, *r, seed=11), "bak", rmax=24)
    tanks(pl, [(7, 22, 120, 24, dict(klimop=True)), (5, 16, 200, 22, {}), (4, 12, 60, 28, dict(dak="plat"))])
    jaknikkers(pl, [(250, 22), (290, 26), (330, 30)])
    klein(pl, 7, 7, 30, 16, lambda W, r: S.schoorsteen(W, r[0] + 3.5, r[1] + 3.5, 2.6, 30), "schoorsteen")
    ld = klein(pl, 12, 8, 160, 32, lambda W, r: S.loods(W, *r, h=5, open_="south"), "loods")
    if ld:
        pl.anker("zone11_briefje_9", ld[0] + 2, Y, ld[3] - 1)
    klein(pl, 4, 4, 95, 32, lambda W, r: S.kraan(W, r[0], r[1], hoek_x=False, h=15, arm=10), "kraan", marge=2)
    klein(pl, 3, 2, 140, 18, lambda W, r: S.kratten(W, r[0], r[1], 3, 21), "kratten")
    klein(pl, 2, 14, 180, 30, lambda W, r: S.rails(W, r[0], r[1], r[0], r[3]), "rails", marge=0)
    lampen(pl, 5, 16, 20)
    return pl


def pomp_noord():
    pl = Plek("pomp_noord", 5905, -3650)
    ph = pomphuis(pl, "noord", 13, 11, 200, 18, paneel="zone11_leidingpaneel_noord", wiel_id="zone11_wiel_noord", h=8)
    # the 64-high chimney with its inner stair, the lookout and the treasure (r2_9)
    rr = zoek(pl.cx, pl.cz, 11, 14, 20, 16, naam="schoorsteen noord")
    if rr:
        x0, z0 = rr[0], rr[1]
        pl.neem(rr, lambda W, x0=x0, z0=z0: hoge_schoorsteen(W, pl, x0, z0))
        hoge_schoorsteen_ankers(pl, x0, z0)
    tanks(pl, [(6, 20, 250, 22, dict(klimop=True)), (4, 14, 300, 26, {}), (5, 18, 140, 24, {})])
    jaknikkers(pl, [(90, 20), (60, 26)])
    ld = klein(pl, 10, 7, 180, 28, lambda W, r: S.loods(W, *r, h=5, open_="east"), "loods")
    klein(pl, 3, 2, 160, 14, lambda W, r: S.kratten(W, r[0], r[1], 3, 31), "kratten")
    if ld:
        pl.anker("zone11_briefje_10", ld[0] + 1, Y, ld[1] + 2)
    vloer_anker(pl, "zone11_ploeg_noord", pl.cx - 8, pl.cz + 10)
    mt = klein(pl, 11, 7, 230, 14, lambda W, r: moestuin(W, r, 3), "moestuin 3", rmax=40)
    if mt:
        pl.anker("zone11_moestuin_3", (mt[0] + mt[2]) // 2, Y, (mt[1] + mt[3]) // 2)
    lampen(pl, 5, 15, 40)
    return pl


SCH = 11          # the chimney: outer 11 x 11, inside 9 x 9 (a 2-wide stair round a 5 x 5 core), door on the south side
SCH_TOP = 164     # stand height of the lookout platform (64 above the paving)


def _sch_pad():
    """the stair path inside the chimney: list of (u, v, stand_y, kind, facing) per 2 x 2 cell group, u, v = inner coords 0..8."""
    cells = []
    s = Y
    zijden = [((2, 7), (1, 0), "east"), ((7, 6), (0, -1), "north"), ((6, 0), (-1, 0), "west"), ((0, 2), (0, 1), "south")]
    hoeken = [(7, 7), (7, 0), (0, 0), (0, 7)]
    cells.append(((0, 7), s, "vloer"))
    zijde = 0
    while s < SCH_TOP:
        (u0, v0), (du, dv), f = zijden[zijde % 4]
        stappen = min(5, SCH_TOP - s)
        for k in range(stappen):
            cells.append(((u0 + du * k, v0 + dv * k), s + k, ("trap", f)))
        s += stappen
        cells.append((hoeken[zijde % 4], s, "vloer"))
        if stappen < 5:
            cells[-1] = ((u0 + du * stappen, v0 + dv * stappen), s, "vloer")
        zijde += 1
    return cells


def hoge_schoorsteen(W, pl, x0, z0):
    """outer box x0..x0+10, z0..z0+10; door at the south (z0+10) wall cells x0+1..x0+2; the stair 2 wide round a solid core."""
    ix, iz = x0 + 1, z0 + 1
    W.vul(x0 - 1, Y - 1, z0 - 1, x0 + SCH, Y - 1, z0 + SCH, S.VOET)
    for y in range(Y, SCH_TOP + 3):
        for a in range(SCH):
            for b in range(SCH):
                rand = a in (0, SCH - 1) or b in (0, SCH - 1)
                if rand:
                    mat = S.DONKER if (y - Y) % 16 in (0, 1) else S.STEEN
                    W.zet(x0 + a, y, z0 + b, mat)
                elif 3 <= a <= 7 and 3 <= b <= 7 and y < SCH_TOP:
                    W.zet(x0 + a, y, z0 + b, "stone")
                else:
                    W.zet(x0 + a, y, z0 + b, None)
    # a cap band and crenels at the top (parapet 2 high above the platform)
    for a in range(-1, SCH + 1):
        for b in range(-1, SCH + 1):
            if a in (-1, SCH) or b in (-1, SCH):
                W.zet(x0 + a, SCH_TOP - 2, z0 + b, "polished_deepslate")
                W.zet(x0 + a, SCH_TOP - 1, z0 + b, "polished_deepslate")
    for a in range(SCH):
        for b in range(SCH):
            if (a in (0, SCH - 1) or b in (0, SCH - 1)) and (a + b) % 2 == 1:
                W.zet(x0 + a, SCH_TOP + 2, z0 + b, None)
    # the stair
    pad = _sch_pad()
    for (u, v), s, kind in pad:
        for du in (0, 1) if u in (0, 7) or kind == "vloer" else (0, 1):
            pass
        cellen = []
        if kind == "vloer":
            cellen = [(u, v), (u + 1, v), (u, v + 1), (u + 1, v + 1)]
            cellen = [(a, b) for a, b in cellen if 0 <= a <= 8 and 0 <= b <= 8]
        else:
            f = kind[1]
            if f in ("east", "west"):
                cellen = [(u, v), (u, v + 1)]
            else:
                cellen = [(u, v), (u + 1, v)]
        for (a, b) in cellen:
            if kind == "vloer":
                W.zet(ix + a, s - 1, iz + b, "polished_andesite")
            else:
                W.zet(ix + a, s, iz + b, trap("stone_brick", kind[1]))
                W.zet(ix + a, s - 1, iz + b, trap("stone_brick", S.TEGEN[kind[1]], "top"))
    # the platform at the top (the whole inside, with the hole of the last flight open)
    laatste = [c for c in pad if c[2] != "vloer"][-5:]
    gat = set()
    for (u, v), s, kind in laatste:
        f = kind[1]
        for (a, b) in ([(u, v), (u, v + 1)] if f in ("east", "west") else [(u, v), (u + 1, v)]):
            gat.add((a, b))
    for a in range(9):
        for b in range(9):
            if (a, b) not in gat and W.leeg(ix + a, SCH_TOP, iz + b):
                W.zet(ix + a, SCH_TOP - 1, iz + b, "polished_andesite")
    # railing round the hole
    for (a, b) in gat:
        for (da, db) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (a + da, b + db)
            if q not in gat and 0 <= q[0] <= 8 and 0 <= q[1] <= 8 and not any(q == c[0] for c in laatste[-1:]):
                pass
    # slit windows at the corners every 16, the door
    for k in range(Y + 6, SCH_TOP - 3, 8):
        for (a, b) in ((0, 5), (SCH - 1, 5), (5, 0), (5, SCH - 1)):
            W.zet(x0 + a, k, z0 + b, "iron_bars")
            W.zet(x0 + a, k + 1, z0 + b, "iron_bars")
    for a in (1, 2):
        W.vul(x0 + a, Y, z0 + SCH - 1, x0 + a, Y + 2, z0 + SCH - 1, None)
    W.zet(x0 + 3, Y + 2, z0 + SCH, "lantern[hanging=false,waterlogged=false]")
    # light inside: one light block per landing
    for (u, v), s, kind in pad:
        if kind == "vloer" and W.leeg(ix + u, s + 1, iz + v):
            W.zet(ix + u, s + 1, iz + v, S.LICHT)
    # a stork's nest and the treasure corner on the platform, signs every 16
    W.zet(x0 + 8, SCH_TOP, z0 + 2, "composter[level=8]")
    W.zet(x0 + 7, SCH_TOP, z0 + 2, "spruce_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]")
    W.zet(x0 + 5, SCH_TOP + 2, z0 + 5, S.LICHT)
    S.bord(W, x0 + 3, Y + 1, z0 + SCH, ["De Hoogste", "Schoorsteen", "64 hoog", "binnentrap"], muur="south")


def hoge_schoorsteen_ankers(pl, x0, z0):
    pl.anker("zone11_schoorsteen", x0 + 5, SCH_TOP, z0 + 4)
    pl.anker("zone11_schat_schoorsteen", x0 + 7, SCH_TOP, z0 + 3)
    pl.anker("zone11_schoorsteen_voet", x0 + 1, Y, z0 + SCH + 1)


def pomp_oost():
    pl = Plek("pomp_oost", 6705, -3215)
    pomphuis(pl, "oost", 13, 11, 160, 18, paneel="zone11_leidingpaneel_oost", wiel_id="zone11_wiel_oost", h=8)
    # the empty tank with the campfire (hq08 travel) and a Kinderbriefje
    rr = zoek(pl.cx, pl.cz, 17, 17, 20, 18, naam="lege tank oost")
    if rr:
        mx, mz = midden(rr)
        deur = naar((mx, mz), (pl.cx, pl.cz))

        def teken(W, mx=mx, mz=mz, deur=deur):
            S.tank(W, mx + .5, mz + .5, 7, 16, deur=deur, gras=True, dak="koepel")
            W.zet(mx, Y, mz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
            W.zet(mx, Y + 14, mz, None)
            for (a, b) in ((2, 0), (-2, 0), (0, 2), (0, -2)):
                if (a, b) != tuple(2 * q for q in S.KANT[deur]):
                    W.zet(mx + a, Y, mz + b, trap("spruce", S.TEGEN[naar((0, 0), (a, b))]) if False else "stripped_spruce_log[axis=x]" if a else
                          "stripped_spruce_log[axis=z]")
            W.zet(mx + 4, Y, mz - 3, "barrel[facing=up,open=false]")
            W.zet(mx - 4, Y, mz + 3, "red_bed[facing=north,occupied=false,part=foot]")
            W.zet(mx - 4, Y, mz + 2, "red_bed[facing=north,occupied=false,part=head]")
            W.zet(mx, Y + 5, mz + 3, S.LICHT)
        pl.neem(rr, teken)
        pl.anker("zone11_kampvuur_pomp_oost", mx, Y, mz)
        bx_, bz_ = mx - 4 * S.KANT[deur][0] + 3 * S.KANT[S.RECHTS[deur]][0], mz - 4 * S.KANT[deur][1] + 3 * S.KANT[S.RECHTS[deur]][1]
        pl.anker("zone11_briefje_11", bx_, Y, bz_)
    tanks(pl, [(7, 24, 200, 24, dict(klimop=True)), (4, 12, 250, 22, dict(dak="plat"))])
    # the treadmill of the mice (r2_6) with its little pump, and the spot for the windmill
    tm = klein(pl, 7, 5, 300, 18, lambda W, r: tredmolen(W, r), "tredmolen")
    if tm:
        pl.anker("zone11_tredmolen", tm[0] + 3, Y, tm[3] + 1)
        pl.anker("zone11_windmolentje", tm[0] + 6, Y, tm[3] + 1)
    jaknikkers(pl, [(100, 22), (130, 26)])
    klein(pl, 4, 4, 60, 28, lambda W, r: S.kraan(W, r[0], r[1], hoek_x=True, h=14, arm=9), "kraan", marge=2)
    klein(pl, 3, 2, 340, 14, lambda W, r: S.kratten(W, r[0], r[1], 3, 41), "kratten")
    vloer_anker(pl, "zone11_ploeg_oost", pl.cx - 10, pl.cz + 6)
    mt = klein(pl, 11, 7, 180, 14, lambda W, r: moestuin(W, r, 2), "moestuin 2", rmax=40)
    if mt:
        pl.anker("zone11_moestuin_2", (mt[0] + mt[2]) // 2, Y, (mt[1] + mt[3]) // 2)
    lampen(pl, 5, 15, 10)
    return pl


def tredmolen(W, r):
    """a treadmill wheel (spruce ring, r 2, axle along x) beside a small iron help pump."""
    x0, z0, x1, z1 = r
    cx, cz, cy = x0 + 3, z0 + 2, Y + 2
    for a in range(-3, 4):
        for b in range(-3, 4):
            d = math.hypot(a, b)
            if abs(d - 2.6) < .55:
                W.zet(cx, cy + b, cz + a, "stripped_spruce_log[axis=x]")
                W.zet(cx + 1, cy + b, cz + a, "spruce_fence")
    W.zet(cx - 1, cy, cz, "oak_fence")
    W.zet(cx + 2, cy, cz, "oak_fence")
    W.vul(cx - 2, Y, cz, cx - 2, Y + 1, cz, "iron_block")
    W.zet(cx - 2, Y + 2, cz, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    S.bord(W, cx + 3, Y, cz + 2, ["Hulppomp", "(muizenkracht)"], rot=8)


def grote_pomp():
    pl = Plek("grote_pomp", 5985, -3335)
    # the arena: a free disc r 21 off the pipe (the pipe crosses the plot's centre)
    best = None
    for rr in range(0, 50):
        for a in range(0, 360, 15):
            cx, cz = int(5985 + rr * math.cos(math.radians(a))), int(-3335 - rr * math.sin(math.radians(a)))
            ok = True
            for q in range(0, 360, 10):
                for d in (0, 7, 14, 21):
                    x, z = cx + d * math.cos(math.radians(q)), cz + d * math.sin(math.radians(q))
                    if not Q.vlak(x, z) or Q.pijp_d(x, z) < 6 or Q.laan_d(x, z) < 1:
                        ok = False
                        break
                if not ok:
                    break
            if ok:
                best = (cx, cz)
                break
        if best:
            break
    if not best:
        log("GEEN ARENA voor De Grote Pomp")
        best = (5985, -3335)
    cx, cz = best
    pl.cx, pl.cz = cx, cz
    Q.bezet(cx - 23, cz - 23, cx + 23, cz + 23, 0)
    for x in range(cx - 23, cx + 24):
        for z in range(cz - 23, cz + 24):
            if math.hypot(x - cx, z - cz) > 23.5:
                Q.BEZET[x - Q._vx0, z - Q._vz0] = False

    def arena(W):
        for x in range(cx - 22, cx + 23):
            for z in range(cz - 22, cz + 23):
                d = math.hypot(x + .5 - cx - .5, z + .5 - cz - .5)
                if d > 21.5 or not Q.eigen(x, z) or not Q.vlak(x, z):
                    continue
                if d < 4.5:
                    m = "polished_deepslate"
                elif d < 5.5 or abs(d - 12) < .5 or abs(d - 20.5) < .6:
                    m = "polished_blackstone_bricks"
                else:
                    m = "smooth_stone" if int(d) % 3 else "polished_andesite"
                W.zet(x, Y - 1, z, m)
        # the four tap stubs on the pad (the boss's taps are its own figures; these are the pipes they sit on)
        for q in range(4):
            a = math.radians(45 + q * 90)
            x, z = math.floor(cx + .5 + math.cos(a) * 6.5), math.floor(cz + .5 + math.sin(a) * 6.5)
            W.zet(x, Y - 1, z, "iron_block")
        S.bord(W, cx, Y, cz + 23, ["DE GROTE POMP", "", "niet aanraken", "- Gruyere"], rot=0) if Q.vlak(cx, cz + 23) else None
    pl.neem((cx - 22, cz - 22, cx + 22, cz + 22), arena)
    pl.anker("zone11_grote_pomp", cx, Y, cz)
    pl.anker("zone11_ploeg_pomp", cx, Y, cz + 5)
    # round the arena: tanks, three chimneys (the render), a crane, valve box with the wheel (rq_draisine), a planter
    tanks(pl, [(7, 26, 135, 32, dict(klimop=True)), (6, 20, 45, 32, {}), (5, 16, 225, 32, {}), (4, 12, 315, 31, dict(dak="plat"))])
    for q, (hk, hh) in enumerate(((100, 44), (80, 38), (60, 48))):
        klein(pl, 7, 7, hk, 34, lambda W, r, hh=hh: S.schoorsteen(W, r[0] + 3.5, r[1] + 3.5, 2.6, hh), "schoorsteen")
    kb = klein(pl, 3, 3, 180, 27, lambda W, r: klep(W, r), "klep")
    if kb:
        pl.anker("zone11_wiel_pomp", kb[0] + 1, Y, kb[3] + 2)
    bk = klein(pl, 6, 3, 200, 27, lambda W, r: S.plantenbak(W, *r, seed=12), "bak")
    if bk:
        pl.anker("zone11_bloem_2", bk[0] + 2, Y, bk[3] + 1)
    klein(pl, 4, 4, 270, 34, lambda W, r: S.kraan(W, r[0], r[1], hoek_x=True, h=16, arm=11), "kraan", marge=2)
    klein(pl, 3, 2, 250, 26, lambda W, r: S.kratten(W, r[0], r[1], 3, 51), "kratten")
    lampen(pl, 8, 25, 22)
    return pl


def klep(W, r):
    x0, z0, x1, z1 = r
    W.vul(x0, Y, z0, x1, Y + 1, z1, S.IJZER)
    S.wiel(W, x0 + 1, Y + 2, z1 + 1, "z", r=1)
    W.vul(x0 + 1, Y + 2, z0 + 1, x0 + 1, Y + 4, z0 + 1, "iron_bars")


def stempelfabriek():
    pl = Plek("stempelfabriek", 6080, -3180)
    rr = zoek(pl.cx, pl.cz, 25, 17, None, 0, naam="fabriekshal")
    if rr:
        x0, z0, x1, z1 = rr
        deur = naar(midden(rr), (6196, -3227))           # towards the road to De Wijsvingerpoort

        def teken(W):
            S.hal(W, x0, z0, x1, z1, 9, deur=deur, deuren=[deur, S.TEGEN[deur]], dak="zaag")
            # stamp presses: iron frames with a piston pointing down on a smooth stone table, in a row
            for q in range(4):
                px = x0 + 4 + q * 5
                pz = z0 + 4
                W.vul(px - 1, Y, pz, px + 1, Y, pz, "smooth_stone")
                W.zet(px, Y + 1, pz, "smooth_stone_slab[type=bottom,waterlogged=false]")
                W.vul(px - 1, Y + 1, pz - 1, px - 1, Y + 4, pz - 1, "iron_bars")
                W.vul(px + 1, Y + 1, pz - 1, px + 1, Y + 4, pz - 1, "iron_bars")
                W.vul(px - 1, Y + 5, pz - 1, px + 1, Y + 5, pz - 1, "iron_block")
                W.zet(px, Y + 4, pz, "piston[extended=false,facing=down]")
                W.zet(px, Y + 5, pz, "iron_block")
            # the conveyor: a line of rails along the presses
            S.rails(W, x0 + 2, z0 + 6, x1 - 2, z0 + 6)
            # the stamp cabinet (stempelkast) on the east inner wall: barrels and trapdoors
            for q in range(5):
                for k in range(3):
                    W.zet(x1 - 1, Y + k, z1 - 3 - q, "barrel[facing=west,open=false]" if (q + k) % 2 else "chiseled_stone_bricks")
            S.bord(W, x1 - 2, Y + 3, z1 - 5, ["STEMPELKAST", "AFGEKEURD", "AFGEWEZEN", "LANGE VINGER"], muur="west")
            # Comte's desk with the stamp for stamps (an anvil)
            W.vul(x0 + 3, Y, z1 - 4, x0 + 5, Y, z1 - 4, "spruce_slab[type=top,waterlogged=false]")
            W.zet(x0 + 4, Y + 1, z1 - 4, "anvil[facing=north]")
            W.zet(x0 + 4, Y, z1 - 3, trap("spruce", "north"))
            # the cellar room: stand y 94, x sx-12..sx-6, z z1-6..z1-1 (first; the stair cuts into its east wall)
            sx = x1 - 7
            cx0, cx1, cz0, cz1 = sx - 12, sx - 6, z1 - 6, z1 - 1
            W.vul(cx0 - 1, 93, cz0 - 1, cx1 + 1, 98, cz1 + 1, "stone_bricks")
            W.vul(cx0, 94, cz0, cx1, 97, cz1, None)
            W.vul(cx0, 93, cz0, cx1, 93, cz1, "polished_andesite")
            W.vul(sx - 6, 94, z1 - 2, sx - 5, 97, z1 - 1, None)
            # the stair down to the cellar (2 wide, 6 steps, going west from x1-6)
            sx = x1 - 7
            for k in range(6):
                for b in (z1 - 2, z1 - 1):
                    W.vul(sx - k, Y - 1 - k, b, sx - k, Y + 1, b, None)
                    W.zet(sx - k, Y - 1 - k, b, trap("stone_brick", "east"))
                    W.zet(sx - k, Y - 2 - k, b, "stone_bricks")
            W.zet(cx0 + 1, 94, cz0 + 1, "cartography_table")
            W.zet(cx0 + 2, 94, cz0 + 1, trap("spruce", "north"))
            W.zet(cx0 + 1, 95, cz0 + 1, "lantern[hanging=false,waterlogged=false]")
            W.zet(cx0 + 4, 96, cz0 + 3, S.LICHT)
            W.zet(sx - 3, 97, z1 - 2, S.LICHT)
            for q in range(3):
                W.zet(cx1, 94, cz0 + q, "barrel[facing=up,open=false]")
            # a rack of long tools by the door (the fork, r2_5)
            fx, fz = (x0 + 1, z0 + 1)
            for q in range(3):
                W.zet(fx + q, Y, fz, "spruce_fence")
                W.zet(fx + q, Y + 1, fz, "lightning_rod[facing=up,powered=false,waterlogged=false]")
            pl_ = None
        pl.neem(rr, teken)
        sx = x1 - 7
        pl.anker("zone11_schrijftafel", sx - 10, 94, z1 - 4)
        pl.anker("zone11_stempelkast", x1 - 2, Y, z1 - 5)
        pl.anker("zone11_comte", x0 + 4, Y, z1 - 2)
        pl.anker("zone11_vork", x0 + 2, Y, z0 + 2)
        pl.anker("zone11_stempelfabriek_kelder", sx - 9, 94, z1 - 3)
    klein(pl, 7, 7, 300, 22, lambda W, r: S.schoorsteen(W, r[0] + 3.5, r[1] + 3.5, 2.6, 34), "schoorsteen")
    ps = klein(pl, 7, 5, 120, 24, lambda W, r: S.pijp_stuk(W, r[0], r[1] + 2, 7, 2.1, "x"), "pijpstuk")
    if ps:
        pl.anker("zone11_briefje_12", ps[0] + 3, Y, ps[1] + 2)
    klein(pl, 10, 7, 220, 26, lambda W, r: S.loods(W, *r, h=5, open_="north"), "loods")
    klein(pl, 3, 2, 60, 20, lambda W, r: S.kratten(W, r[0], r[1], 3, 61), "kratten")
    klein(pl, 3, 2, 30, 24, lambda W, r: S.kratten(W, r[0], r[1], 3, 62), "kratten")
    tanks(pl, [(5, 16, 330, 26, {}), (4, 12, 160, 28, dict(klimop=True))])
    lampen(pl, 6, 18, 0)
    return pl


def pluismolen():
    pl = Plek("pluismolen", 6470, -3105)
    rr = zoek(pl.cx, pl.cz, 13, 13, 0, 12, naam="molen")
    if rr:
        mx, mz = midden(rr)
        kijk = naar((mx, mz), (pl.cx, pl.cz))
        deur = S.RECHTS[kijk]
        fx, fz = S.KANT[kijk]
        dx, dz = S.KANT[deur]

        def teken(W):
            prof = [5.4 - 1.4 * k / 15 for k in range(16)]
            W.cil(mx + .5, mz + .5, 6.2, Y - 1, Y - 1, S.VOET)
            W.omw(mx + .5, mz + .5, Y, prof, S.A.Mix(("stone_bricks", 50), ("andesite", 25), ("cracked_stone_bricks", 25), seed=301), n=8,
                  hoek=math.pi / 8)
            W.omw(mx + .5, mz + .5, Y, [p - 1.3 for p in prof[:-1]], None, n=8, hoek=math.pi / 8)
            W.vul(mx - 3, Y - 1, mz - 3, mx + 3, Y - 1, mz + 3, "spruce_planks")
            # the cap: a dark wooden cone
            W.omw(mx + .5, mz + .5, Y + 16, [4.6, 4.2, 3.6, 3.0, 2.3, 1.6, .9], S.A.Mix(("dark_oak_planks", 60), ("spruce_planks", 40), seed=302))
            # the sails (decor: turning while grey, still with pink sails when freed) on the front
            hx, hz = mx + fx * 5, mz + fz * 5
            W.zet(hx - fx, Y + 14, hz - fz, "spruce_planks")
            S.decor(W, hx, Y + 14, hz, "wiek", kijk)
            # the door and inside: sacks of pluis, a millstone, light
            for s in (-1, 0, 1):
                px, pz = mx + dx * 5 + S.KANT[kijk][0] * s, mz + dz * 5 + S.KANT[kijk][1] * s
                for k in range(3):
                    W.zet(px, Y + k, pz, None)
                    W.zet(px - dx, Y + k, pz - dz, None)
                W.zet(px, Y - 1, pz, "spruce_planks")
            W.zet(mx, Y, mz, "grindstone[face=floor,facing=north]")
            for (a, b) in ((2, 2), (-2, 2), (2, -2), (-2, -1), (-1, -2)):
                W.zet(mx + a, Y, mz + b, "white_wool" if (a + b) % 2 else "light_gray_wool")
            W.zet(mx + 2, Y + 1, mz + 2, "white_wool")
            W.zet(mx, Y + 4, mz + 1, S.LICHT)
        pl.neem((rr[0] - 3, rr[1] - 3, rr[2] + 3, rr[3] + 3), teken)
        ux, uz = mx + dx * 7, mz + dz * 7
        pl.anker("zone11_pluiszak", ux, Y, uz)
        vloer_anker(pl, "zone11_wiekje", ux + S.KANT[kijk][0] * 3, uz + S.KANT[kijk][1] * 3)
    zb = klein(pl, 4, 3, 200, 16, lambda W, r: zakken(W, r), "zakken")
    if zb:
        pl.anker("zone11_pluisbaal", zb[0] + 1, Y, zb[3] + 1)
        pl.anker("zone11_briefje_13", zb[2] + 1, Y, zb[1])
    am = klein(pl, 9, 7, 300, 20, lambda W, r: pluisveld(W, r), "pluisveld")
    if am:
        pl.anker("zone11_amb_pluis", am[0] + 4, Y, am[1] + 3)
    klein(pl, 10, 7, 120, 20, lambda W, r: S.loods(W, *r, h=5, open_="south"), "loods")
    lampen(pl, 4, 13, 45)
    return pl


def zakken(W, r):
    x0, z0, x1, z1 = r
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            W.zet(x, Y, z, "light_gray_wool" if (x + z) % 3 else "white_wool")
            if (x * 3 + z) % 4 == 0:
                W.zet(x, Y + 1, z, "light_gray_wool")


def pluisveld(W, r):
    """the fluff patch of De Pluismolen (ambacht plukken): grass with white tufts (the pluis), a low fence round it."""
    x0, z0, x1, z1 = r
    rng = np.random.default_rng(int(x0))
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                if not (z == z1 and x in ((x0 + x1) // 2, (x0 + x1) // 2 + 1)):
                    W.zet(x, Y, z, "spruce_fence")
                continue
            W.zet(x, Y - 1, z, "grass_block[snowy=false]")
            if rng.random() < .5:
                W.zet(x, Y, z, "white_carpet")


def kaasgasketels():
    pl = Plek("kaasgasketels", 5925, -3480)
    namen = {1: (195, "west"), 2: (125, "north"), 3: (35, "east")}
    for n, (hk, _) in namen.items():
        rr = zoek(pl.cx, pl.cz, 13, 13, hk, 17, naam=f"ketel {n}")
        if rr is None:
            continue
        mx, mz = midden(rr)
        open_ = naar((mx, mz), (pl.cx, pl.cz))
        fx, fz = S.KANT[open_]
        p = pijp_punt(mx, mz)

        def teken(W, mx=mx, mz=mz, fx=fx, fz=fz, open_=open_, p=p, n=n):
            S.tank(W, mx + .5, mz + .5, 5, 12, mat=S.TANK2, dak="koepel", licht=False)
            # the fire box: a stone front with orange glass and shroomlight behind (no fire)
            bx, bz = mx + fx * 5, mz + fz * 5
            rx, rz = S.KANT[S.RECHTS[open_]]
            for s in (-1, 0, 1):
                W.zet(bx + rx * s, Y, bz + rz * s, "orange_stained_glass_pane" if s == 0 else "polished_blackstone_bricks")
                W.zet(bx + rx * s - fx, Y, bz + rz * s - fz, "shroomlight" if s == 0 else "polished_blackstone_bricks")
                W.zet(bx + rx * s, Y + 1, bz + rz * s, "polished_blackstone_brick_slab[type=bottom,waterlogged=false]")
            # the wheel beside the fire box (ketel_n: turn it shut)
            wx_, wz_ = bx + rx * 2, bz + rz * 2
            W.zet(wx_ - fx, Y + 1, wz_ - fz, "iron_block")
            S.wiel(W, wx_ + fx, Y + 2, wz_ + fz, "x" if open_ in ("east", "west") else "z", r=1)
            # the gas duct from the dome to the pipe
            duct(W, (mx + .5, Y + 12, mz + .5), (p[0] + .5, Y + 6, p[2] + .5), r=1.1)
        pl.neem(rr, teken)
        rx, rz = S.KANT[S.RECHTS[open_]]
        pl.anker(f"zone11_ketel_{n}", mx + fx * 7 + rx * 2, Y, mz + fz * 7 + rz * 2)
        if n == 1:
            vloer_anker(pl, "zone11_briefje_14", mx - fx * 8, mz - fz * 8)
    # Raclette's office
    rr = zoek(pl.cx, pl.cz, 7, 7, 270, 16, naam="bureau raclette")
    if rr:
        x0, z0, x1, z1 = rr
        deur = naar(midden(rr), (pl.cx, pl.cz))

        def teken(W):
            S.hal(W, x0, z0, x1, z1, 5, deur=deur, deur_breed=1, dak="plat")
            W.vul(x0 + 2, Y, z0 + 2, x0 + 3, Y, z0 + 2, "spruce_slab[type=top,waterlogged=false]")
            W.zet(x0 + 2, Y, z0 + 3, trap("spruce", "north"))
            W.zet(x0 + 3, Y + 1, z0 + 2, "lantern[hanging=false,waterlogged=false]")
            W.zet(x1 - 1, Y, z1 - 1, "barrel[facing=up,open=false]")
            W.zet(x1 - 1, Y, z0 + 1, "cauldron")
        pl.neem(rr, teken)
        mx, mz = midden(rr)
        ox, oz = mx + S.KANT[deur][0] * 5, mz + S.KANT[deur][1] * 5
        vloer_anker(pl, "zone11_raclette", ox, oz)
        pl.ankers["zone11_raclette_na"] = list(pl.ankers["zone11_raclette"])
        bord_plek = (mx + S.KANT[deur][0] * 4 + S.KANT[S.RECHTS[deur]][0] * 2, mz + S.KANT[deur][1] * 4 + S.KANT[S.RECHTS[deur]][1] * 2)
        pl.stukken.append(lambda W, b=bord_plek, d=deur: S.bord(W, b[0], Y, b[1], ["KETELMEESTER", "Raclette", "", "stoken tot nader order"],
                                                                 rot={"south": 0, "west": 4, "north": 8, "east": 12}[d]))
    klein(pl, 10, 7, 210, 26, lambda W, r: S.loods(W, *r, h=5, open_="east"), "loods")
    klein(pl, 3, 2, 330, 20, lambda W, r: S.kratten(W, r[0], r[1], 3, 71), "kratten")
    lampen(pl, 5, 18, 30)
    return pl


def lekke_buis():
    """Kamp Lekke Buis: a piece of Vadsleiding 10 across (8 inside), axis along x, lying on the paving, sawn open at the east end."""
    pl = Plek("lekke_buis", 5880, -3570)
    # search a box for the pipe 24 x 11 near the camp's centre, away from the return portal (5866..5874, -3582..-3578)
    Q.bezet(5864, -3584, 5876, -3575, 1)
    rr = zoek(5861, -3569, 25, 11, None, 0, rmax=14, marge=1, naam="lekke buis")
    if rr is None:
        return pl
    x0, z0, x1, z1 = rr
    cz = (z0 + z1) / 2 + .5
    yc = 102.5
    deur_x = x1                              # the sawn-open end (east)

    def teken(W):
        for x in range(x0, x1 + 1):
            for z in range(z0 - 1, z1 + 2):
                for y in range(Y - 4, Y + 9):
                    dd = math.hypot(z + .5 - cz, y + .5 - yc)
                    if dd <= 5.1:
                        W.zet(x, y, z, S.LEIDING if (dd > 4.15 or x == x0) else None)
        # the floor (planks) and the bottom of the pipe filled up to it
        for x in range(x0 + 1, x1 + 1):
            for z in range(z0, z1 + 1):
                if abs(z + .5 - cz) <= 4.0:
                    W.zet(x, Y - 1, z, S.PLANK)
                    for y in range(Y - 3, Y - 1):
                        W.zet(x, y, z, "stone")
        # the closed west end: the pipe's cap with a round window
        for z in range(z0, z1 + 1):
            for y in range(Y - 1, Y + 8):
                d = math.hypot(z + .5 - cz, y + .5 - yc)
                if d <= 5.1:
                    W.zet(x0, y, z, "gray_stained_glass" if d < 1.6 else S.LEIDING)
        # a sawn edge: iron bars along the cut at the east end, the doormat
        for z in range(z0, z1 + 1):
            for y in range(Y, Y + 8):
                d = math.hypot(z + .5 - cz, y + .5 - yc)
                if 4.15 < d <= 5.1:
                    W.zet(x1, y, z, "polished_andesite")
        mz = math.floor(cz)
        W.zet(x1 + 1, Y - 1, mz, "polished_andesite")
        W.zet(x1 + 1, Y, mz, "brown_carpet")
        W.zet(x1 + 1, Y, mz - 1, "brown_carpet")
        W.zet(x1, Y, mz, "brown_carpet")
        W.zet(x1, Y, mz - 1, "brown_carpet")
        # the campfire under the chimney pipe (through the roof), the soup pot beside it
        fx = x0 + 11
        W.zet(fx, Y, mz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
        for y in range(Y + 5, Y + 12):
            for (a, b) in ((-1, -1), (-1, 0), (-1, 1), (0, -1), (0, 1), (1, -1), (1, 0), (1, 1)):
                if W.leeg(fx + a, y, mz + b) or y >= Y + 7:
                    W.zet(fx + a, y, mz + b, "polished_andesite" if y < Y + 11 else "andesite_wall")
            W.zet(fx, y, mz, None)
        W.zet(fx + 1, Y, mz + 1, "water_cauldron[level=3]")
        W.zet(fx + 1, Y + 1, mz + 1, None)
        for (a, b) in ((-2, 0), (0, 2), (0, -2)):
            W.zet(fx + a, Y, mz + b, "stripped_spruce_log[axis=x]" if a else "stripped_spruce_log[axis=z]")
        # hammocks (r2_1): birch trapdoors under white carpet, hung on chains, along the north side
        for hx in (x0 + 2, x0 + 6, x0 + 16):
            for q in range(3):
                W.zet(hx + q, Y + 1, mz - 3, "birch_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]")
                W.zet(hx + q, Y + 2, mz - 3, "white_carpet")
            W.zet(hx - 1, Y + 1, mz - 3, "spruce_fence")
            W.zet(hx + 3, Y + 1, mz - 3, "spruce_fence")
        # the shop (winkeltje): a counter with barrels on the south side, a bed, a table
        for q in range(4):
            W.zet(x0 + 15 + q, Y, mz + 3, "barrel[facing=up,open=false]" if q % 2 else "stripped_spruce_log[axis=x]")
        W.zet(x0 + 15, Y + 1, mz + 3, "lantern[hanging=false,waterlogged=false]")
        W.zet(x0 + 2, Y, mz + 3, "red_bed[facing=west,occupied=false,part=foot]")
        W.zet(x0 + 1, Y, mz + 3, "red_bed[facing=west,occupied=false,part=head]")
        W.zet(x0 + 6, Y, mz + 2, "spruce_slab[type=top,waterlogged=false]")
        W.zet(x0 + 6, Y + 1, mz + 2, "flower_pot")
        # the little lamp of Kaarsvet (decor: dark while grey, lit when freed) and real light
        S.decor(W, x0 + 9, Y + 5, mz, "lampje", "south")
        for xx in (x0 + 4, x0 + 13, x0 + 20):
            W.zet(xx, Y + 4, mz, S.LICHT)
        S.bord(W, x1 + 1, Y, mz + 2, ["KAMP", "LEKKE BUIS", "", "veeg je voeten"], rot=12)
    pl.neem(rr, teken)
    mz = math.floor(cz)
    pl.anker("zone11_lekke_buis", x0 + 12, Y, mz + 1)
    pl.anker("zone11_kampvuur_lekke_buis", x0 + 11, Y, mz)
    pl.anker("zone11_pikhouweel", x0 + 13, Y, mz - 1)
    pl.anker("zone11_lekje", x0 + 8, Y, mz + 1)
    pl.anker("zone11_spaak", x1 + 3, Y, mz - 3)
    pl.anker("zone11_leermeester_smeden", x0 + 17, Y, mz + 2)
    pl.anker("zone11_sokken_pakje", x0 + 4, Y, mz + 2)
    pl.anker("zone11_briefje_8", x0 + 3, Y, mz - 2)
    pl.anker("zone11_aangever_2", x0 + 19, Y, mz - 1)
    pl.anker("zone11_lekke_buis_winkel", x0 + 16, Y, mz + 2)
    # outside: the free draisine's parking spot with a spare wheel, the vegetable garden (moestuin 1), crates, lamps
    dr = zoek(x1 + 6, mz, 4, 3, None, 0, rmax=12, naam="draisineplek")
    if dr:
        pl.neem(dr, lambda W, r=dr: (W.zet(r[0], Y, r[1], "grindstone[face=wall,facing=south]"), S.kratten(W, r[0] + 1, r[1], 2, 81)))
        pl.anker("zone11_rubber", dr[0], Y, dr[1] + 1)
        pl.anker("zone11_draisine_start", dr[0] + 2, Y, dr[3] + 1)
    mt = zoek(x0 + 12, z1 + 8, 11, 7, None, 0, rmax=16, naam="moestuin 1")
    if mt:
        pl.neem(mt, lambda W, r=mt: moestuin(W, r, 1))
        pl.anker("zone11_moestuin_1", (mt[0] + mt[2]) // 2, Y, (mt[1] + mt[3]) // 2)
    lp = 0
    for (a, b) in ((x1 + 3, mz + 5), (x0 - 2, mz + 7), (x0 + 12, z0 - 3)):
        v = Q.vrije_vloer(a, b, 6)
        if v:
            pl.stukken.append(lambda W, v=v: S.lamppaal(W, v[0], v[1]))
            lp += 1
    return pl


def moestuin(W, r, n):
    """an empty vegetable garden (moestuin n): beds of bare earth (tint) between plank paths, a fence, a water butt, a sign. What
    grows in it and the water from the station are per viewer: kleur's decor soort moestuin (ring = n) on the garden's middle."""
    x0, z0, x1, z1 = r
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                if not (z == z0 and x in ((x0 + x1) // 2,)):
                    W.zet(x, Y, z, "spruce_fence")
                continue
            if (x - x0) % 3 == 0:
                W.zet(x, Y - 1, z, "spruce_planks")
            else:
                W.zet(x, Y - 1, z, "coarse_dirt")
    # kleur's per-viewer decor (switch zone11_moestuin_<n>): crops on the bare beds within 7 and water in the plank paths
    W.zet((x0 + x1) // 2, Y, (z0 + z1) // 2, f"guhs:vr_zone11_decor[facing=south,ring={n},soort=moestuin]")
    W.zet(x1 - 1, Y, z1 - 1, "water_cauldron[level=3]")
    W.zet(x0 + 1, Y, z1 - 1, "composter[level=3]")
    S.bord(W, (x0 + x1) // 2 + 1, Y, z0, ["MOESTUIN", "", "(nog niks)", ""], rot=8)


# ------------------------------------------------------------------ De Wijsvingerpoort (Muur 2): the outer face
def wijsvingerpoort():
    (px, pz), th = V.poort(2)
    t = math.radians(th)

    def w(a, b):
        """world (x, z) of a point in the gate frame (a outward, b to the left)."""
        return px + a * math.cos(t) - b * math.sin(t), pz - (a * math.sin(t) + b * math.cos(t))

    pl = Plek("wijsvingerpoort", int(px), int(pz))
    d = V.MUUR[2]["d"]
    top = V.muur_top(2)
    yc = top + 7

    def teken(W):
        def voor(a, b, y, mat, max_=8):
            """put mat on the first air cell in front of the face at (b, y), stepping out from a."""
            for q in range(max_ * 2):
                x, z = w(a + q * .5, b)
                if W.leeg(x, y, z):
                    W.zet(x, y, z, mat)
                    return math.floor(x), math.floor(z)
            return None
        # the empty ring setting: kleur's decor (stone ring, the purple finger emblem, glowing softly; golden after ringpoort2)
        x, z = w(d / 2 + 4.6, 0)
        S.decor(W, x, yc - 4, z, "vatting_2", "south", ring=2)
        # II under the emblem, on the core of the setting
        for b in (-1, 1):
            for y in range(yc - 6, yc - 3):
                voor(d / 2 + 3.6, b, y, "amethyst_block", 3)
        # the name plate across the two gate towers: WIJSVINGER / POORT in the 3 x 5 font, amethyst on dark stone
        for (woord, y0) in (("WIJSVINGER", top - 3), ("POORT", top - 9)):
            cel, breed = S.tekst_cellen(woord)
            for b in range(-(breed // 2) - 2, breed - breed // 2 + 2):
                for y in range(y0 - 6, y0 + 1):
                    x, z = w(d / 2 + 6.7, b)
                    W.zet(x, y, z, "polished_blackstone_bricks")
            for (u, v) in cel:
                x, z = w(d / 2 + 7.4, u - breed // 2)
                W.zet(x, y0 - 1 - v, z, "amethyst_block")
        # the stone finger above the setting, pointing down (STIL): a fist on the panel's top with the finger hanging in front
        for a in (d / 2 + 4.6, d / 2 + 5.6, d / 2 + 6.6):
            for b in range(-2, 3):
                for y in range(top + 17, top + 21):
                    x, z = w(a, b)
                    W.zet(x, y, z, "smooth_stone" if (b + y) % 3 else "polished_diorite")
        for y in range(top + 13, top + 17):
            x, z = w(d / 2 + 6.6, 0)
            W.zet(x, y, z, "diorite_wall" if y > top + 13 else "smooth_stone_slab[type=top,waterlogged=false]")
        x, z = w(d / 2 + 7.6, 2)
        W.zet(x, top + 19, z, "smooth_stone")
        cel, breed = S.tekst_cellen("STIL")
        for b in range(-(breed // 2) - 1, breed - breed // 2 + 1):
            for y in range(top + 21, top + 28):
                x, z = w(d / 2 + 4.6, b)
                W.zet(x, y, z, "polished_blackstone_bricks")
        for (u, v) in cel:
            x, z = w(d / 2 + 5.6, u - breed // 2)
            W.zet(x, top + 26 - v, z, "polished_diorite")
        # the doors (decor: shut, swing open with zone11_poort2) and the tower bands (grey, purple once open)
        dx_, _, dz_ = Q.LAND["poorten"]["zone11_poort2"]["deur"]          # the land's door plane (outer face, bottom middle)
        S.decor(W, dx_, Y, dz_, "poortdeur_2", "south", ring=2)
        for b in (-15, 15):
            voor(d / 2 + 6, b, top + 4, S.DECOR.format(f="south", r=2, s="torenbaan"), 6)
        # posters on the wall and the gate towers (decor: MAGER IS MOOI, children's drawings once ring II is freed)
        for b in list(range(-40, -22, 4)) + list(range(24, 41, 4)) + [-19, -13, 13, 19]:
            for y in ((Y + 1, Y + 5) if b % 8 else (Y + 2,)) if abs(b) > 22 else (Y + 1, Y + 4, Y + 8):
                vorig_vast = False
                for q in range(36):
                    a = q * .5 - 2
                    x, z = w(a, b)
                    if vorig_vast and W.leeg(x, y, z) and Q.eigen(x, z):
                        S.decor(W, x, y, z, "poster", "south")
                        break
                    vorig_vast = not W.leeg(x, y, z)
        # light on the approach: lamp posts both sides, light over the gate floor
        for b in (-11, 11):
            x, z = w(d / 2 + 9, b)
            S.lamppaal(W, math.floor(x), math.floor(z), h=5)
        for a in (d / 2 + 2, d / 2 + 10):
            x, z = w(a, 0)
            W.zet(x, Y + 3, z, S.LICHT)
    x, z = w(d / 2 + 6, 0)
    pl.box = [int(px) - 60, int(pz) - 60, int(px) + 60, int(pz) + 60]
    pl.stukken.append(teken)
    bx, bz = w(d / 2 + 10, 0)
    pl.anker("zone11_poort2_buiten", math.floor(bx), Y, math.floor(bz))
    sx, sz = w(d / 2 + 11, 5)
    pl.anker("zone11_poster_stuk", math.floor(sx), Y, math.floor(sz))
    for (a, b, f) in ((d / 2 + 2, -25, 0), (d / 2 + 2, 25, 0)):
        pass
    return pl


# ------------------------------------------------------------------ the gordel between the sites: sheds, scrap, cranes, rails, lamps
def gordel():
    pl = Plek("gordel", 6200, -3300)
    pl.box = None
    stukken = []
    rng = np.random.default_rng(1100)
    gekozen = []
    vrij = np.argwhere(Q.VRIJ)
    for i, k in vrij[rng.permutation(len(vrij))]:
        x, z = int(i) + Q._vx0, int(k) + Q._vz0
        if any(abs(x - a) < 44 and abs(z - b) < 44 for a, b in gekozen):
            continue
        if any(math.hypot(x - p.cx, z - p.cz) < 52 for p in PLEKKEN):
            continue
        gekozen.append((x, z))
    log(f"  gordel: {len(gekozen)} plekken")
    sub = []
    for n, (x, z) in enumerate(gekozen):
        g = Plek(f"gordel_{n}", x, z)
        soort = [0, 0, 4, 4, 2, 3, 1, 5][n % 8]
        if soort == 0:
            r = klein(g, 12, 8, rng.random() * 360, 12, lambda W, r: S.loods(W, *r, h=5, open_=["south", "north", "east", "west"][n % 4]),
                      "loods", rmax=20)
            klein(g, 3, 2, None, 0, lambda W, r: S.kratten(W, r[0], r[1], 3, n), "kratten", rmax=20)
        elif soort == 1:
            r = klein(g, 7, 6, rng.random() * 360, 10, lambda W, r: schroot(W, r), "schroot", rmax=20)
            if r and len([q for q in ANKERS if q.startswith("zone11_amb_schroot")]) < 3:
                ANKERS[f"zone11_amb_schroot_{len([q for q in ANKERS if q.startswith('zone11_amb_schroot')]) + 1}"] = [r[0] + 3, Y, r[1] + 3]
        elif soort == 2:
            klein(g, 4, 4, rng.random() * 360, 9, lambda W, r: S.kraan(W, r[0], r[1], hoek_x=bool(n % 2), h=14, arm=9), "kraan", marge=2,
                  rmax=20)
            klein(g, 2, 16, rng.random() * 360, 8, lambda W, r: S.rails(W, r[0], r[1], r[0], r[3]), "rails", marge=0, rmax=20)
        elif soort == 5:
            for q in range(3):
                klein(g, 7, 5, rng.random() * 360, 6 + q * 6, lambda W, r: S.pijp_stuk(W, r[0], r[1] + 2, 7, 2.1, "x"), "pijpstuk", rmax=20)
        elif soort == 4:
            tanks(g, [(5, 14 + n % 3 * 4, rng.random() * 360, 12, dict(dak="koepel" if n % 2 else "plat", klimop=bool(n % 3 == 0))),
                      (3, 10, rng.random() * 360, 14, {})])
        else:
            klein(g, 3, 2, None, 0, lambda W, r: S.kratten(W, r[0], r[1], 3, n + 100), "kratten", rmax=20)
            jaknikkers(g, [(rng.random() * 360, 10)])
            klein(g, 10, 2, rng.random() * 360, 6, lambda W, r: S.rails(W, r[0], r[1], r[2], r[1]), "rails", marge=0, rmax=20)
        sub.append(g)
    return sub


def schroot(W, r):
    """a scrap heap by the sheds (ambacht mijnen: old paving and scrap): broken slabs, iron, cobble."""
    x0, z0, x1, z1 = r
    rng = np.random.default_rng(int(x0 * 3 + z0))
    cx, cz = (x0 + x1) / 2, (z0 + z1) / 2
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            d = math.hypot((x - cx) / ((x1 - x0) / 2 + .5), (z - cz) / ((z1 - z0) / 2 + .5))
            if d > 1:
                continue
            h = int((1 - d) * 3)
            for k in range(h):
                c = rng.random()
                W.zet(x, Y + k, z, "cobblestone" if c < .35 else "iron_block" if c < .45 else "polished_andesite" if c < .7 else "andesite")
            if rng.random() < .5:
                W.zet(x, Y + h, z, plaat("cobblestone") if rng.random() < .5 else "iron_bars")


# ------------------------------------------------------------------ the light pass (routes: lanes, the sites, the gate approach)
def licht(B, tegels):
    """invisible light 15 one above the floor so every open floor cell of a lane, a site or the gate approach in ring II has block
    light >= 7 (BOUWPLAN11 4.5): greedy cover per tile on the final blocks (our edits on BASIS); columns under something we built
    (halls, tanks) light themselves."""
    n = 0
    sh = Q.VLAK.shape
    route = Q.LAAN.copy()
    I, Kk = np.meshgrid(np.arange(sh[0]) + Q._vx0, np.arange(sh[1]) + Q._vz0, indexing="ij")
    for p in PLEKKEN:
        if p.naam.startswith("gordel"):
            continue
        route |= np.hypot(I - p.cx, Kk - p.cz) < 50
    route &= Q.VLAK & ~Q.STAAND
    bezet = np.zeros(sh, bool)
    for (x, y, z), st in B.blok.items():
        if y >= Y and not st.split("[")[0].endswith(("air", "light")):
            i, k = x - Q._vx0, z - Q._vz0
            if 0 <= i < sh[0] and 0 <= k < sh[1]:
                bezet[i, k] = True
    route &= ~bezet
    dek = np.zeros(sh, bool)
    ii, kk = np.nonzero(route)
    volg = np.lexsort((kk, ii))
    for q in volg:
        i, k = int(ii[q]), int(kk[q])
        if dek[i, k]:
            continue
        x, z = i + Q._vx0, k + Q._vz0
        B.blok[(x, Y + 1, z)] = "minecraft:" + S.LICHT
        n += 1
        for a in range(-6, 7):
            b = 6 - abs(a)
            if 0 <= i + a < sh[0]:
                dek[i + a, max(k - b, 0):k + b + 1] = True
    log(f"licht: {n} lichtblokken")


# ------------------------------------------------------------------ the anchors file
def schrijf_json(pl_ankers):
    gebieden = []
    gp = pl_ankers.get("zone11_grote_pomp")
    if gp:
        gebieden.append(dict(id="zone11_grote_pomp", vorm="rond", soort="baas", lv=[95, 95], ring=2, biome="keizerrijk", keizer=False,
                             cx=gp[0], cz=gp[2], straal=26))
    lb = pl_ankers.get("zone11_lekke_buis")
    if lb:
        gebieden.append(dict(id="zone11_lekke_buis", vorm="rond", soort="rust", lv=[94, 94], ring=2, biome="keizerrijk", keizer=False,
                             cx=lb[0], cz=lb[2], straal=22))
    data = {"_": "GENERATED by tools/vadsrijk/zone11/land2.py (z11 land2): the real anchors of land II De Pompgordel (stations, factories, "
                 "Kamp Lekke Buis, De Wijsvingerpoort's outside, briefjes 8-14, the story's spots, ambacht spots) and the shapes of the arena "
                 "and the camp",
            "gebouwd": True, "plekken": dict(sorted(pl_ankers.items())), "gebieden": gebieden}
    with open(os.path.join(PLD, "land2.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
    log(f"land2.json: {len(pl_ankers)} plekken, {len(gebieden)} gebieden")


def rots(W, gx, gy, gz):
    """rock for marker cells laid bare: a wall column gets Muur 2's stone, the ground ring II's rock."""
    out = np.zeros(len(gx), np.uint16)
    h = A_hash(gx, gy, gz)
    for q in range(len(gx)):
        i, k = int(gx[q]) - Q.X0, int(gz[q]) - Q.Z0
        muur = Q.KL[i, k] == PL.KL["muur"]
        pal = V.MUUR_MAT[2] if muur else [("stone", 3), ("andesite", 2), ("cobblestone", 1)]
        tot = sum(p[1] for p in pal)
        acc, pick = 0, pal[0][0]
        for nm, wgt in pal:
            acc += wgt / tot
            if h[q] < acc:
                pick = nm
                break
        out[q] = W.id("minecraft:" + pick)
    return out


def A_hash(x, y, z):
    import adapter as A
    return A.hash3(np.floor(np.asarray(x) / 3), np.floor(np.asarray(y) / 2), np.floor(np.asarray(z) / 3), 77)


# ===================================================================================================== main
def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--geen-pass", action="store_true")
    ap.add_argument("--geen-tint", action="store_true")
    a = ap.parse_args()
    t0 = time.time()
    # 1. plan every site (the packer reserves as it goes; order = priority)
    for fn in (lekke_buis, grote_pomp, pomp_noord, pomp_zuid, pomp_oost, kaasgasketels, stempelfabriek, pluismolen, wijsvingerpoort):
        pl = fn()
        PLEKKEN.append(pl)
        log(f"plan {pl.naam}: {len(pl.stukken)} stukken, {len(pl.ankers)} ankers, box {pl.box}")
    PLEKKEN.extend(gordel())
    # 2. draw: one window per site
    B = K.Bewerking()
    for pl in PLEKKEN:
        if not pl.stukken:
            continue
        x0, z0, x1, z1 = pl.box
        hoog = 236 if pl.naam in ("pomp_noord", "grote_pomp", "wijsvingerpoort") else 160
        W = K.venster(x0, z0, x1, z1, 84, hoog)
        for f in pl.stukken:
            f(W)
        n = B.neem(W, rots)
        ANKERS.update(pl.ankers)
        log(f"teken {pl.naam}: {n} cellen ({time.time() - t0:.0f} s)")
        del W
    tegels = Q.tegels()
    licht(B, tegels)
    # 3. anchors
    schrijf_json(ANKERS)
    # 4. write our columns into the tiles, then the passes and the tint
    snap = K.momentopname(tegels) if not a.droog else None
    geschreven, onb = K.schrijf(B, Q.kol_tegel, droog=a.droog)
    if not a.droog and not a.geen_pass:
        K.passes(geschreven)
    if not a.droog and not a.geen_tint and geschreven:
        import tint11
        tint11.tint(tegels=geschreven)
    if snap:
        K.herstel(snap, tegels, Q.kol_tegel)
    with open(os.path.join(K.VR, "_cache", "z11_land2.log"), "w", encoding="utf-8") as f:
        f.write("\n".join(LOG) + "\n" + ";".join(f"{x},{z}" for x, z in geschreven) + "\n")
    log(f"klaar in {time.time() - t0:.0f} s: {len(geschreven)} tegels")


if __name__ == "__main__":
    main()
