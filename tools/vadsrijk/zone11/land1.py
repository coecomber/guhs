"""Zone 11 land1: ring I De Bezette Dorpen on the land's ground (BOUWPLAN11 2.1, 2.6, 3; VERHAAL11 4.1, 6.1, 7, 9; SPELEN11 2.1, 8.1, 10.1).

python tools/vadsrijk/zone11/land1.py [--droog] [--alleen site,site] [--geen-pass] [--geen-tint]

Sites (each its own window and its own column REGION; the regions never overlap, so every site is rerun-safe on its own):
  six villages (+ their fields): houses, pump, cellars, specials (Zuchtdorp: hedge, Opa Zucht's bench, Moos's house; Grauwbroek: jetties
  by the ditches; Stilleveen: the square, the Deelfeest tables/stalls + feestbel, the water tower; Mageroord: upturned boats, the shed;
  Holle Hoeve: farmyard, barn; Kruimelkuil: haystack, hives' spots in the orchard), crops on every field (tint gewas), scarecrows;
  kaarskelder (+ De Rietkop), poortvuur, kudde (De Uitgeholde Kudde's meadow), poort1 (De Ringvingerpoort: emblem, numeral, name, decor
  doors and ring setting), wegen (invisible light along the roads of ring I).
Then: verbind + vrijpad on the written tiles, tint11 on them (the LAST step), PL/land1.json.
"""
import argparse
import json
import math
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
for p in (HIER, VR, os.path.join(VR, "zone10"), os.path.join(VR, "audit"), os.path.join(VR, "wereld")):
    if p not in sys.path:
        sys.path.insert(0, p)
import land1_kit as K  # noqa: E402
import land1_bouw as B  # noqa: E402
from land1_bouw import Huis, VEC, TEGEN, LINKS, naar, trap, plaat, decor, h01  # noqa: E402
import vorm11 as V  # noqa: E402
import lay11 as L  # noqa: E402
import plan11 as PL  # noqa: E402

PLD = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken")
LAND = json.load(open(os.path.join(PLD, "land.json"), encoding="utf-8"))
P = PL.laad()
PX0, PZ0 = int(P["x0"]), int(P["z0"])
IDN = list(P["idnamen"])
ANK = {}            # id -> [x, y, z]
WAT = {}            # id -> what it is
GEB = []            # area overrides
EXTRA = {"huizen": {}, "kelders": {}, "sites": {}}


def anker(id_, x, y, z, wat=""):
    ANK[id_] = [int(x), int(math.floor(y)), int(z)]
    WAT[id_] = wat


def plan(naam, X, Z):
    a = P[naam]
    i = np.clip(np.asarray(X, int) - PX0, 0, a.shape[0] - 1)
    j = np.clip(np.asarray(Z, int) - PZ0, 0, a.shape[1] - 1)
    return a[i, j]


def id_mask(X, Z, prefix):
    k = plan("idkaart", X, Z)
    ids = [i + 1 for i, n in enumerate(IDN) if n.startswith(prefix)]
    return np.isin(k, ids)


def ring1(X, Z):
    return (plan("ring", X, Z) == 1) & plan("mine", X, Z)


def grond(X, Z):
    return plan("H", X, Z)


def perceel(id_):
    for e in LAND["percelen"]["land1"]:
        if e["id"] == id_:
            return e
    raise KeyError(id_)


def spoor_bij(x, z):
    """(axis x, z, tangent) of the nearest Vadsleiding track point."""
    best = None
    for k, l in LAND["leidingen"].items():
        s = np.array(l["spoor"], float)
        d = np.hypot(s[:, 0] - x, s[:, 2] - z)
        i = int(np.argmin(d))
        if best is None or d[i] < best[0]:
            a, b = s[max(0, i - 2)], s[min(len(s) - 1, i + 2)]
            t = np.array([b[0] - a[0], b[2] - a[2]])
            t /= np.linalg.norm(t) or 1
            best = (d[i], s[i][0] + .5, s[i][2] + .5, t, k)
    return best


# ================================================================================================== obstacles
PLANT = ("air", "light", "short_grass", "tall_grass", "fern", "vr_zone11_bloem", "vr_zone11_gewas", "dead_bush", "z11_grond_mark")


def obstakels(W, y, hoog=14):
    """2D mask over the window: something stands in y .. y+hoog (pipe, trestle, tree, portal, stair, ...)."""
    plant = np.array([any(q in s for q in PLANT) for s in W.pal], bool)
    j0, j1 = y - W.o[1], y + hoog - W.o[1]
    band = W.orig_mark[:, j0:j1, :]
    return (~plant[band]).any(axis=1)


class Dorp:
    def __init__(self, W, id_, cx, cz, y, R, n):
        self.W, self.id, self.cx, self.cz, self.y, self.R, self.n = W, id_, cx, cz, y, R, n
        X, Z = np.meshgrid(np.arange(W.s[0]) + W.o[0], np.arange(W.s[2]) + W.o[2], indexing="ij")
        self.X, self.Z = X, Z
        ob = obstakels(W, y)
        vlak = np.floor(grond(X + .5, Z + .5)) != y
        weg = id_mask(X, Z, "weg_")
        from scipy.ndimage import binary_dilation
        self.bezet = ob | vlak | binary_dilation(weg, iterations=1) | ~ring1(X, Z)
        self.huizen = []

    def vrij(self, x, z, r):
        i0, k0 = int(math.floor(x - r)) - self.W.o[0], int(math.floor(z - r)) - self.W.o[2]
        i1, k1 = int(math.ceil(x + r)) - self.W.o[0], int(math.ceil(z + r)) - self.W.o[2]
        if i0 < 0 or k0 < 0 or i1 >= self.W.s[0] or k1 >= self.W.s[2]:
            return False
        X, Z = self.X[i0:i1 + 1, k0:k1 + 1], self.Z[i0:i1 + 1, k0:k1 + 1]
        m = np.hypot(X + .5 - x, Z + .5 - z) <= r
        return not self.bezet[i0:i1 + 1, k0:k1 + 1][m].any()

    def reserveer(self, x, z, r):
        m = np.hypot(self.X + .5 - x, self.Z + .5 - z) <= r
        self.bezet |= m

    def reserveer_doos(self, x1, z1, x2, z2):
        m = (self.X >= min(x1, x2)) & (self.X <= max(x1, x2)) & (self.Z >= min(z1, z2)) & (self.Z <= max(z1, z2))
        self.bezet |= m

    def plaats_huizen(self, n, r_min=3.5, r_max=4.5, rmax_rel=0.92, seed=0):
        """n round houses on free spots of the floor (deterministic), doors on the axis facing the pump."""
        geplaatst = []
        kand = []
        for x in range(int(self.cx - self.R), int(self.cx + self.R) + 1, 2):
            for z in range(int(self.cz - self.R), int(self.cz + self.R) + 1, 2):
                rr = math.hypot(x - self.cx, z - self.cz)
                if 9 <= rr <= self.R - 5:
                    kand.append((h01(x, z, seed + 11) + .35 * rr / self.R, x, z))
        kand.sort()
        for (_k, x, z) in kand:
            if len(geplaatst) >= n:
                break
            r = [3.5, 4.0, 4.5, 4.0][len(geplaatst) % 4]
            r = min(max(r, r_min), r_max)
            if math.hypot(x - self.cx, z - self.cz) + r + 2 > self.R:
                continue
            if not self.vrij(x, z, r + 1.6):
                continue
            if any(math.hypot(x - h.cx, z - h.cz) < r + h.r + 3.5 for h in geplaatst):
                continue
            # the door looks at the village middle (axis)
            deur = naar(self.cx - x, self.cz - z)
            kleur = B.MUURKLEUR[int(h01(x, z, 3) * len(B.MUURKLEUR)) % len(B.MUURKLEUR)]
            dak = B.DAKKLEUR[int(h01(x, z, 5) * len(B.DAKKLEUR)) % len(B.DAKKLEUR)]
            H = Huis(x, z, self.y, r, deur, kleur, dak, len(geplaatst) + 1)
            vx, vz = H.voor(2)
            if not self.vrij(vx + .5, vz + .5, .8):
                continue
            geplaatst.append(H)
            self.reserveer(x, z, r + 1.6)
            self.reserveer(vx + .5, vz + .5, 1.5)
        self.huizen = geplaatst
        return geplaatst

    def bouw_huizen(self):
        for i, H in enumerate(self.huizen):
            B.huis(self.W, H, schoorsteen=(i % 3 != 2), poster=(i % 2 == 0))
        K.log(f"   {self.id}: {len(self.huizen)}/{self.n} huisjes")
        EXTRA["huizen"][self.id] = [dict(x=H.cx, z=H.cz, r=H.r, deur=H.deur, kleur=H.kleur, dak=H.dak) for H in self.huizen]

    def vrije_plek(self, x, z, r=1.0, max_r=14, stap=1):
        """the nearest free cell centre to (x, z) (spiral search), or None."""
        for rr in np.arange(0, max_r + .01, stap):
            m = max(1, int(2 * math.pi * rr / 1.0))
            for j in range(m):
                a = j / m * 2 * math.pi
                px, pz = round(x + rr * math.cos(a)), round(z + rr * math.sin(a))
                if self.vrij(px + .5, pz + .5, r):
                    return px, pz
        return None


def licht_dorp(W, D, extra_r=6):
    return B.lichtraster(W, stap=6, maskfn= lambda x, z: math.hypot(x - D.cx, z - D.cz) <= D.R + extra_r and bool(ring1(np.array([x]), np.array([z]))[0])
                         and abs(float(grond(np.array([x + .5]), np.array([z + .5]))[0]) - D.y) < 1.5,
                         y_stand=lambda x, z: float(grond(np.array([x + .5]), np.array([z + .5]))[0]))


def pomp_van(D, groot=False):
    e = perceel("zone11_" + D.id)
    px, _, pz = e["pomp"]
    d, ax, az, t, buis = spoor_bij(px + .5, pz + .5)
    n1 = np.array([-t[1], t[0]])
    best = None
    for n in (n1, -n1):
        bx, bz = ax + n[0] * 8, az + n[1] * 8
        vrij = D.vrij(bx, bz, 4.5 if groot else 3.6)
        score = (0 if vrij else 1, math.hypot(bx - D.cx, bz - D.cz))
        if best is None or score < best[0]:
            best = (score, n)
    n = best[1]
    sp = B.pomp(D.W, ax, az, D.y, float(n[0]), float(n[1]), groot)
    D.reserveer(ax + n[0] * 7, az + n[1] * 7, 7 if groot else 6)
    D.reserveer(ax, az, 4)
    px, pz = sp["pomp"]
    anker(f"zone11_dorpspomp_{D.id}", px, D.y, pz, f"de dorpspomp van {D.id} (aan de Vadsleiding {buis})")
    sp["buis"] = buis
    sp["as"] = (ax, az)
    return sp


def kelder_bij(D, H, naam, wat):
    """a hidden hatch behind house H (the side away from its door), with its cellar."""
    dx, dz = VEC[H.deur]
    lx, lz = VEC[LINKS[H.deur]]
    for (a, b) in ((H.r + 1.5, 0), (H.r + 1.5, 2), (H.r + 1.5, -2), (H.r + 2.5, 0)):
        x = int(math.floor(H.cx - dx * a + lx * b))
        z = int(math.floor(H.cz - dz * a + lz * b))
        if D.vrij(x + .5, z + .5, .8) and D.vrij(x + .5, z + 2, 1.6):
            hx, hy, hz = B.kelder(D.W, x, z, D.y)
            D.reserveer(x + .5, z + .5, 1.5)
            anker(naam, hx, hy, hz, wat)
            EXTRA["kelders"][naam] = [hx, hy - 1, hz]
            return hx, hz
    # fallback: anywhere free near the house
    p = D.vrije_plek(H.cx, H.cz + H.r + 3, 1.6)
    hx, hy, hz = B.kelder(D.W, p[0], p[1], D.y)
    D.reserveer(p[0] + .5, p[1] + .5, 1.5)
    anker(naam, hx, hy, hz, wat)
    EXTRA["kelders"][naam] = [hx, hy - 1, hz]
    return hx, hz


def akkers(W, dorp_id, stand_vrij):
    """crops on every field of the village (tint gewas: grey stems, ears once freed) on the dirt furrows; returns [(field, cx, cz, angle)]."""
    uit = []
    gewas = {"holle_hoeve": "carrots[age=7]", "zuchtdorp": "wheat[age=7]", "stilleveen": "wheat[age=7]", "mageroord": "potatoes[age=7]",
             "kruimelkuil": "beetroots[age=3]"}[dorp_id]
    for i, (vid, *_r) in enumerate(L.AKKERS):
        if vid != dorp_id:
            continue
        naam = f"akker_{vid}_{i}"
        if naam not in IDN:
            continue
        e = perceel(naam)
        k = IDN.index(naam) + 1
        hoek = L.AKKERS[i][2] + L.AKKERS[i][5]
        t = math.radians(hoek)
        X, Z = np.meshgrid(np.arange(W.s[0]) + W.o[0], np.arange(W.s[2]) + W.o[2], indexing="ij")
        m = (plan("idkaart", X, Z) == k) & (plan("kl", X, Z) == PL.KL["akker"]) & ring1(X, Z)
        n = 0
        for (i_, k_) in zip(*np.nonzero(m)):
            x, z = int(X[i_, k_]), int(Z[i_, k_])
            bb = -(x + .5) * math.sin(t) + -(z + .5) * math.cos(t)
            if math.floor(bb / 2) % 2 != 0:
                continue
            y = K.stand(W, x, z, y_hi=130)
            if y is None or y != int(y):
                continue
            y = int(y)
            if W.leeg(x, y, z) and "aarde" in W.get(x, y - 1, z):
                W.zet(x, y, z, gewas)
                n += 1
        uit.append((naam, e["cx"], e["cz"], e["richting"], e["lengte"], e["breedte"], n))
    return uit


def plek_op_akker(W, cx, cz, a, b, hoek):
    """(x, stand y, z) of a point a along / b across a field: in a furrow (the lowest stand next to it; the ridges are a block up)."""
    t = math.radians(hoek)
    x0 = int(math.floor(cx + a * math.cos(t) - b * math.sin(t)))
    z0 = int(math.floor(cz - a * math.sin(t) - b * math.cos(t)))
    best = None
    for dx in (0, 1, -1):
        for dz in (0, 1, -1):
            y = K.stand(W, x0 + dx, z0 + dz, y_hi=130)
            if y is not None and (best is None or y < best[0] - .01):
                best = (y, x0 + dx, z0 + dz)
    y, x, z = best if best else (90, x0, z0)
    return x, int(math.ceil(y)), z


def vogel(W, cx, cz, hoek, nr, a=6.0, b=0.0):
    x, y, z = plek_op_akker(W, cx, cz, a, b, hoek)
    W.vul(x - 1, y, z - 1, x + 1, y + 4, z + 1, None)
    B.vogelverschrikker(W, x, y, z, "south")
    anker(f"zone11_vogelverschrikker_{nr}", x, y, z + 1, "de Keizerlijke Vogelverschrikker (r1_9), ervoor")
    return x, y, z


# ================================================================================================== the villages
def dorp_basis(W, did, groot=False):
    e = perceel("zone11_" + did)
    D = Dorp(W, did, e["cx"], e["cz"], e["y"], e["straal"], e["huisjes"])
    # keep the return portal and its stand spot free
    for k, v in ANK_LAND.items():
        if k == f"zone11_terugportaal_{did}":
            D.reserveer(v[0] + .5, v[2] - 1.5, 7.5)
    anker(f"zone11_{did}", e["cx"], e["y"], e["cz"], f"het midden van {did}")
    return D


def lichten(W, D):
    n = licht_dorp(W, D)
    EXTRA["sites"].setdefault(D.id, {})["licht"] = n


def zuchtdorp(W):
    D = dorp_basis(W, "zuchtdorp")
    sp = pomp_van(D)
    nx, nz = sp["richting"]
    tx, tz = -nz, nx
    px, pz = sp["pomp"]
    # Opa Zucht's bench next to the pump (he spares his sighs: sits facing away from the pump)
    bx, bz = int(math.floor(px + tx * 2 + nx * 1)), int(math.floor(pz + tz * 2 + nz * 1))
    B.bank(W, bx, D.y, bz, naar(nx, nz), 2, naar(tx, tz))
    D.reserveer(bx + .5, bz + .5, 2.5)
    anker("zone11_opa_zucht", bx + int(nx * 1.5), D.y, bz + int(nz * 1.5), "Opa Zucht op het bankje bij de pomp")
    anker("zone11_opa_zucht_na", bx, D.y, bz, "Opa Zucht (bevrijd) op het bankje")
    anker("zone11_edammer", px - int(round(tx * 3)), D.y, pz - int(round(tz * 3)), "Dorpsteller Edammer bij de pomp")
    anker("zone11_tuitje", px + int(round(nx * 2)), D.y, pz + int(round(nz * 2)), "Tuitje bij de pomp")
    anker("zone11_rij_zuchtdorp", int(sp["bekken"][0] + nx * 4), D.y, int(sp["bekken"][1] + nz * 4), "de rij guhs bij de pomp")
    fx, fz = sp["voet"]
    anker("zone11_schat_pomp", fx, D.y, fz, "schat: onder de pomp van Zuchtdorp (na hq04)")
    nx_, nz_ = sp["naast"]
    anker("zone11_briefje_1", nx_, D.y, nz_, "Kinderbriefje 1: in de pomp van Zuchtdorp (Tuitje)")
    # the hedge (heg) with a view on the pump: pale moss with pale-oak leaves on top (the leaves appear when freed)
    hx, hz = sp["bekken"][0] + nx * 10 + tx * 4, sp["bekken"][1] + nz * 10 + tz * 4
    p = D.vrije_plek(hx, hz, 3.0, 12)
    if p:
        hx, hz = p
        for i in range(-3, 4):
            x, z = int(math.floor(hx + tx * i)), int(math.floor(hz + tz * i))
            W.zet(x, D.y, z, "pale_moss_block")
            W.zet(x, D.y + 1, z, "pale_oak_leaves[distance=1,persistent=true,waterlogged=false]" if i % 3 else "pale_moss_block")
        D.reserveer(hx, hz, 4.5)
        anker("zone11_heg", int(math.floor(hx + nx * 2)), D.y, int(math.floor(hz + nz * 2)), "achter de heg: zicht op de pomp en de rij (hq01)")
    # the village fire on the square (kampvuur zone11_zuchtdorp, seen after hq02), out of the middle chunk
    q = D.vrije_plek(5947, -2998, 2.5, 12)
    if q:
        fx_, fz_ = q
        W.vul(fx_ - 1, D.y - 1, fz_ - 1, fx_ + 1, D.y - 1, fz_ + 1, "stone_bricks")
        W.zet(fx_, D.y, fz_, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]")
        D.reserveer(fx_ + .5, fz_ + .5, 3)
        anker("zone11_kampvuur_zuchtdorp", fx_, D.y, fz_, "kampvuur Zuchtdorp (dorpsplein, na hq02)")
    D.plaats_huizen(D.n)
    D.bouw_huizen()
    # Moos's house: the third little house (the door with the dent)
    H = sorted(D.huizen, key=lambda h: math.hypot(h.cx - 5900, h.cz - 3000 * -1))[0] if False else D.huizen[2 % len(D.huizen)]
    dx, dz = H.deurcel()
    vx, vz = H.voor(2)
    anker("zone11_huisje_moos", vx, D.y, vz, "het derde huisje, de deur met de deuk (huis van Moos en Pikkie)")
    anker("zone11_deur_moos", dx, D.y, dz, "de deur met de deuk (de poster MAGER IS MOOI)")
    W.zet(dx + VEC[H.deur][0], D.y + 1, dz + VEC[H.deur][1], decor("poster", H.deur))
    lx, lz = VEC[LINKS[H.deur]]
    anker("zone11_moos", vx + lx, D.y, vz + lz, "Mager Moos thuis (na grauw_weg_1)")
    anker("zone11_pikkie", vx - lx, D.y, vz - lz, "Pikkie thuis (na grauw_weg_1)")
    GEB.append(dict(id="zone11_huisje_moos", vorm="rond", soort="stad", lv=[92, 92], ring=1, biome="keizerrijk", keizer=False,
                    cx=int(H.cx), cz=int(H.cz), straal=int(H.r + 3), minY=D.y - 3, maxY=D.y + 10))
    # Bertolt sleeps in the doorway of another house (a sleeping bag)
    H2 = D.huizen[5 % len(D.huizen)]
    bx2, bz2 = H2.voor(1)
    W.zet(bx2, D.y, bz2, "light_gray_carpet")
    anker("zone11_bertrand2", bx2, D.y, bz2, "Bertolt slaapt in de deuropening (buiten)")
    kelder_bij(D, D.huizen[0], "zone11_kelder_zuchtdorp", "verstopt kelderluik met krijtvlammetje (hq01)")
    kelder_bij(D, D.huizen[8 % len(D.huizen)], "zone11_kelder2_zuchtdorp", "de tweede kelder van Zuchtdorp (r1_1)")
    hx_, hy_, hz_ = ANK["zone11_kelder_zuchtdorp"]
    anker("zone11_feest_lampjes", hx_ + 1, D.y, hz_ + 1, "de lampjes in de kelder van Zuchtdorp (feestgoed hq04)")
    # the sighs (r1_3): little grey clouds drifting to the pump, on free spots round it
    for i in range(10):
        a = i / 10 * 2 * math.pi + .3
        rr = 6 + (i % 3) * 3
        q = D.vrije_plek(sp["bekken"][0] + rr * math.cos(a), sp["bekken"][1] + rr * math.sin(a), .6, 5)
        if q:
            anker(f"zone11_zuchtje_{i + 1}", q[0], D.y + 1, q[1], "een zuchtje (grauw wolkje) bij de pomp")
    H3 = D.huizen[1 % len(D.huizen)]
    vx3, vz3 = H3.voor(1)
    anker("zone11_liedje_1", vx3, D.y + 2, vz3, "een gestolen liedje boven een deur in Zuchtdorp (r1_8)")
    boom_plek(W, D, "zone11_hout_bleek", "houthakken: kale bomen (bleekhout) in land I (ambacht, 64)")
    akk = akkers(W, "zuchtdorp", None)
    lichten(W, D)
    return D, akk


def grauwbroek(W):
    D = dorp_basis(W, "grauwbroek")
    sp = pomp_van(D)
    px, pz = sp["pomp"]
    nx, nz = sp["richting"]
    anker("zone11_oma_plooi", px + int(round(-nz * 3)), D.y, pz + int(round(nx * 3)), "Oma Plooi bij de pomp")
    anker("zone11_muizenkoning", sp["voet"][0], D.y, sp["voet"][1], "de muizenkoning onder de pomp van Grauwbroek (r1_2)")
    D.plaats_huizen(D.n)
    D.bouw_huizen()
    kelder_bij(D, D.huizen[0], "zone11_kelder_grauwbroek", "verstopt kelderluik met krijtvlammetje (hq01)")
    kelder_bij(D, D.huizen[6 % len(D.huizen)], "zone11_kelder2_grauwbroek", "de tweede kelder van Grauwbroek (r1_1)")
    vx, vz = D.huizen[3 % len(D.huizen)].voor(1)
    anker("zone11_liedje_2", vx, D.y + 2, vz, "een gestolen liedje boven een deur in Grauwbroek (r1_8)")
    # jetties at the ditches round the village (the bathtubs of r1_6, Vrouw Vlot, fishing)
    steigers = sloot_steigers(W, D, 4)
    for i, (x, y, z, f) in enumerate(steigers[:3]):
        anker(f"zone11_badkuip_{i + 1}", x, y, z, "een sloot rond Grauwbroek: het badkuipje terug in het water (r1_6)")
    if steigers:
        x, y, z, f = steigers[0]
        dx, dz = VEC[f]
        anker("zone11_vlot", x - dx * 2, y, z - dz * 2, "Vrouw Vlot bij de sloot")
        anker("zone11_briefje_2", x - dx, y, z - dz, "Kinderbriefje 2: op het steigertje aan de sloot van Grauwbroek")
    if len(steigers) > 3:
        x, y, z, f = steigers[3]
        anker("zone11_vis_sloot", x, y, z, "vissen in de slootjes van Grauwbroek (ambacht, 72)")
    lichten(W, D)
    return D, []


def sloot_steigers(W, D, n):
    """small plank jetties (spruce slabs, flush with the bank) out over the ditches round the village: [(x, y, z, facing to the water)]."""
    uit = []
    vind = []
    for a_i in range(48):
        a = a_i / 48 * 2 * math.pi
        for rr in range(D.R + 2, D.R + 50):
            x, z = int(math.floor(D.cx + rr * math.cos(a))), int(math.floor(D.cz + rr * math.sin(a)))
            if not ring1(np.array([x]), np.array([z]))[0]:
                break
            s = W.get(x, D.y - 2, z)
            if "water" in s:
                bx, bz = int(math.floor(D.cx + (rr - 1) * math.cos(a))), int(math.floor(D.cz + (rr - 1) * math.sin(a)))
                if "water" not in W.get(bx, D.y - 2, bz) and W.leeg(bx, D.y, bz) and K.stand(W, bx, bz, y_hi=D.y + 3) == D.y:
                    vind.append((a_i, x, z, bx, bz, naar(x - bx, z - bz)))
                break
    gekozen = []
    for v in vind:
        if all(min(abs(v[0] - g[0]), 48 - abs(v[0] - g[0])) >= 48 // (n + 1) for g in gekozen):
            gekozen.append(v)
        if len(gekozen) >= n:
            break
    for (a_i, x, z, bx, bz, f) in gekozen:
        dx, dz = VEC[f]
        for i in range(0, 2):
            if "water" in W.get(x + dx * i, D.y - 2, z + dz * i) and W.leeg(x + dx * i, D.y - 1, z + dz * i):
                W.zet(x + dx * i, D.y - 1, z + dz * i, "spruce_slab[type=top,waterlogged=false]")
        W.zet(bx - dz, D.y, bz + dx, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
        uit.append((x, D.y, z, f))
    return uit


def stilleveen(W):
    D = dorp_basis(W, "stilleveen")
    e = perceel("zone11_stilleveen")
    sp = pomp_van(D, groot=True)
    nx, nz = sp["richting"]
    tx, tz = -nz, nx
    ax, az = sp["as"]
    # the square: paved round the pump (r 18) and the feast field on the other side of the pipe
    plein = e.get("plein", 18)
    X, Z = D.X, D.Z
    fx = fz = None
    for afst in range(13, 34, 2):
        for zij in (-1, 1):
            for sch in (0, 4, -4, 8, -8, 12, -12, 16, -16):
                cx_, cz_ = ax + zij * nx * afst + tx * sch, az + zij * nz * afst + tz * sch
                if math.hypot(cx_ - D.cx, cz_ - D.cz) + 14 <= D.R and D.vrij(cx_, cz_, 13.5):
                    fx, fz, zk = cx_, cz_, zij
                    break
            if fx is not None:
                break
        if fx is not None:
            break
    if fx is None:
        fx, fz, zk = ax - nx * 13, az - nz * 13, -1
    nx, nz = zk * sp["richting"][0], zk * sp["richting"][1]
    tx, tz = -nz, nx
    m = ((np.hypot(X + .5 - D.cx, Z + .5 - D.cz) <= plein) | (np.hypot(X + .5 - fx, Z + .5 - fz) <= 14)) & ~D.bezet
    for (i, k) in zip(*np.nonzero(m)):
        x, z = int(X[i, k]), int(Z[i, k])
        W.zet(x, D.y - 1, z, "polished_andesite" if (x + z) % 5 else "stone_bricks")
    # tables (6, one per village) in two rows of three, benches along both sides; stalls (4) at the far side
    tafels = []
    for rij, b in enumerate((-3, 3)):
        for kol, a in enumerate((-7, 0, 7)):
            cx_, cz_ = fx + tx * a - nx * b, fz + tz * a - nz * b
            cel = []
            for s in range(-2, 3):
                x, z = int(math.floor(cx_ + tx * s)), int(math.floor(cz_ + tz * s))
                W.vul(x, D.y, z, x, D.y + 2, z, None)
                W.zet(x, D.y, z, "spruce_slab[type=top,waterlogged=false]")
                for kant in (1, -1):
                    bx, bz = int(math.floor(cx_ + tx * s + nx * kant * 1.2)), int(math.floor(cz_ + tz * s + nz * kant * 1.2))
                    if (bx, bz) != (x, z):
                        W.zet(bx, D.y, bz, trap("spruce", naar(nx * kant, nz * kant)))
                cel.append((x, z))
            tafels.append(cel[2])
    for i, (x, z) in enumerate(tafels):
        anker(f"zone11_geeftafel_{i + 1}", x, D.y, z, "Geefronde: midden van het tafelblad (" + ["Zuchtdorp", "Grauwbroek", "Stilleveen", "Mageroord",
                                                                                         "Holle Hoeve", "Kruimelkuil"][i] + ")")
    kramen = [("soep", "cauldron", "orange"), ("sokken", "barrel[facing=up,open=false]", "pink"), ("lampjes", "white_candle[candles=3,lit=false,waterlogged=false]", "yellow"),
              ("koekjes", "cake[bites=0]", "light_blue")]
    for i, (wat, ding, kleur) in enumerate(kramen):
        a = (-6, -2, 2, 6)[i]
        cx_, cz_ = fx + tx * a + nx * 9, fz + tz * a + nz * 9
        x, z = int(math.floor(cx_)), int(math.floor(cz_))
        W.vul(x - 1, D.y, z - 1, x + 1, D.y + 4, z + 1, None)
        for (ox, oz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            W.vul(x + ox, D.y, z + oz, x + ox, D.y + 2, z + oz, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
        W.vul(x - 1, D.y + 3, z - 1, x + 1, D.y + 3, z + 1, f"{kleur}_concrete")
        W.zet(x, D.y, z, ding)
        # the counter on the square side
        vx, vz = int(math.floor(cx_ - nx * 1.6)), int(math.floor(cz_ - nz * 1.6))
        W.zet(vx, D.y, vz, "spruce_slab[type=top,waterlogged=false]")
        sx, sz = int(math.floor(cx_ - nx * 2.8)), int(math.floor(cz_ - nz * 2.8))
        anker(f"zone11_geefkraam_{i + 1}", sx, D.y, sz, f"Geefronde: de kraam met {wat} (vloer ervoor)")
    anker("zone11_geefronde", int(math.floor(fx + nx * 6)), D.y, int(math.floor(fz + nz * 6)), "De Geefronde: midden van het feestplein van Stilleveen")
    bx, bz = int(math.floor(fx + tx * 12 + nx * 4)), int(math.floor(fz + tz * 12 + nz * 4))
    W.vul(bx, D.y, bz, bx, D.y + 2, bz, None)
    W.zet(bx, D.y - 1, bz, "polished_andesite")
    W.zet(bx, D.y, bz, f"guhs:vr_zone11_spel_feestbel[facing={naar(-tx, -tz)}]")
    anker("zone11_feestbel", bx - int(round(tx)), D.y, bz - int(round(tz)), "de feestbel van de Geefronde (rand van het feestplein)")
    D.reserveer(fx, fz, 15)
    D.reserveer(D.cx, D.cz, plein + 1)
    kx, kz = sp["bekken"]
    anker("zone11_rij_stilleveen", int(kx + nx * 5), D.y, int(kz + nz * 5), "de rij bij de Grote Dorpspomp")
    anker("zone11_zuchten_vrij", int(math.floor(fx)), D.y, int(math.floor(fz)), "de weckpot opendraaien op het plein (r1_3)")
    anker("zone11_kampvuur_stilleveen", int(math.floor(fx - nx * 4)), D.y, int(math.floor(fz - nz * 4)), "kampvuur Stilleveen (het Deelfeestvuur, na hq04)")
    cx_, cy_, cz_ = ANK["zone11_kampvuur_stilleveen"]
    W.vul(cx_ - 1, D.y - 1, cz_ - 1, cx_ + 1, D.y - 1, cz_ + 1, "stone_bricks")
    W.zet(cx_, D.y, cz_, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]")
    # the water tower (lookout zone11_watertoren): square stone shaft with a half-step spiral, a gallery and the tank on posts
    w = watertoren(W, D, sp)
    D.plaats_huizen(D.n)
    D.bouw_huizen()
    kelder_bij(D, D.huizen[1 % len(D.huizen)], "zone11_kelder_stilleveen", "verstopt kelderluik met krijtvlammetje (r1_1)")
    vx, vz = D.huizen[0].voor(1)
    anker("zone11_strijk", vx, D.y, vz, "Muzikant Strijk (viool zonder snaren)")
    vx, vz = D.huizen[4 % len(D.huizen)].voor(1)
    anker("zone11_liedje_3", vx, D.y + 2, vz, "een gestolen liedje boven een deur in Stilleveen (r1_8)")
    akk = akkers(W, "stilleveen", None)
    for (naam, cx, cz, hoek, lang, br, n) in akk[:1]:
        vogel(W, cx, cz, hoek, 3)
    lichten(W, D)
    return D, akk


def wentel(W, cx, cz, y, top, pilaar="stone_bricks", vol="stone_bricks", plaat_="stone_brick_slab", deur=True):
    """the half-step spiral round a 1 x 1 pillar inside a 5 x 5 shaft: 8 cells a turn, +1/2 a cell (4 a turn: head room 3); the door east
    (3 high, so you can step up onto the first half step)."""
    W.vul(cx - 1, y, cz - 1, cx + 1, top + 3, cz + 1, None)
    W.vul(cx, y, cz, cx, top - 1, cz, pilaar)
    ring = [(1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1)]
    k = 0
    while True:
        h = y + .5 * (k + 1)
        dx, dz = ring[k % 8]
        v = int(math.floor(h))
        if h - v > .25:
            W.zet(cx + dx, v, cz + dz, f"{plaat_}[type=bottom,waterlogged=false]")
        else:
            W.zet(cx + dx, v - 1, cz + dz, vol)
        if k % 8 == 4 and h + 1 < top:
            W.zet(cx + dx, v + 1, cz + dz, "light[level=13,waterlogged=false]")
        if h >= top:
            break
        k += 1
    if deur:
        W.vul(cx + 2, y, cz, cx + 2, y + 2, cz, None)
        W.zet(cx + 3, y - 1, cz, "polished_andesite")


def watertoren(W, D, sp):
    wx, wy, wz = ANK_LAND["zone11_watertoren"]
    p = D.vrije_plek(wx, wz, 6.5, 30) or (wx, wz)
    cx, cz = p
    y = D.y
    top = y + 16
    W.vul(cx - 5, y, cz - 5, cx + 5, top + 12, cz + 5, None)
    W.vul(cx - 2, y - 1, cz - 2, cx + 2, top - 1, cz + 2, "stone_bricks")
    wentel(W, cx, cz, y, top)
    # the gallery (9 x 9) and its railing; the stairwell stays open
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            if max(abs(dx), abs(dz)) >= 2:
                W.zet(cx + dx, top - 1, cz + dz, "spruce_planks")
    ux, uz = None, None
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            if max(abs(dx), abs(dz)) == 4:
                W.zet(cx + dx, top, cz + dz, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
    # the tank on four posts (3 free above the gallery), spruce staves with iron hoops
    for (dx, dz) in ((-3, -3), (3, -3), (-3, 3), (3, 3)):
        W.vul(cx + dx, top, cz + dz, cx + dx, top + 2, cz + dz, "stripped_spruce_log[axis=y]")
    W.cil(cx + .5, cz + .5, 3.6, top + 3, top + 8, "spruce_planks")
    W.cil(cx + .5, cz + .5, 3.6, top + 4, top + 4, "iron_block", hol=1.0)
    W.cil(cx + .5, cz + .5, 3.6, top + 7, top + 7, "iron_block", hol=1.0)
    W.cil(cx + .5, cz + .5, 3.0, top + 9, top + 9, plaat("spruce"))
    # the hole round the stairwell's top step: a rail on three sides
    W.zet(cx + 3, top, cz - 3, "light[level=15,waterlogged=false]")
    anker("zone11_watertoren", cx + 3, top, cz + 2, "uitkijkpunt: de watertoren van Stilleveen (alle zes dorpen, Muur 1)")
    anker("zone11_briefje_3", cx + 4, y, cz + 2, "Kinderbriefje 3: aan de voet van de watertoren van Stilleveen")
    D.reserveer(cx + .5, cz + .5, 7)
    return (cx, cz)


def mageroord(W):
    D = dorp_basis(W, "mageroord")
    sp = pomp_van(D)
    # upturned boats on the coast side (east), one propped up: the cellar lies under it (r1_1)
    boten = []
    for i in range(6):
        a = math.radians(-50 + i * 22)
        rr = D.R - 6
        x, z = round(D.cx + rr * math.cos(a)), round(D.cz + rr * math.sin(a))
        langs = "north" if i % 2 else "east"
        q = D.vrije_plek(x, z, 4.6, 8)
        if not q:
            continue
        x, z = q
        gestut = len(boten) == 0
        W.vul(x - 4, D.y, z - 4, x + 4, D.y + 4, z + 4, None)
        B.boot(W, x, z, D.y, langs, gestut)
        D.reserveer(x + .5, z + .5, 5)
        boten.append((x, z, langs, gestut))
        if gestut:
            hx, hy, hz = B.kelder(W, x, z, D.y)
            anker("zone11_kelder_mageroord", hx, hy, hz, "de kelder onder de omgekeerde boot (r1_1)")
            EXTRA["kelders"]["zone11_kelder_mageroord"] = [hx, hy - 1, hz]
    if boten:
        x, z, langs, g = boten[-1]
        lx, lz = VEC[LINKS[langs]]
        anker("zone11_briefje_4", x + lx * 3, D.y, z + lz * 3, "Kinderbriefje 4: naast een omgekeerde boot in Mageroord")
    # the shed (schuur) with the yoke (rq_ploegos)
    q = D.vrije_plek(D.cx - 16, D.cz + 10, 4.5, 20)
    if q:
        sx, sz = q
        schuurtje(W, sx, sz, D.y)
        D.reserveer(sx + .5, sz + .5, 5)
        anker("zone11_juk", sx, D.y, sz, "het juk in de schuur van Mageroord (rq_ploegos)")
    D.plaats_huizen(D.n)
    D.bouw_huizen()
    vx, vz = D.huizen[2 % len(D.huizen)].voor(1)
    anker("zone11_liedje_4", vx, D.y + 2, vz, "een gestolen liedje boven een deur in Mageroord (r1_8)")
    akk = akkers(W, "mageroord", None)
    for (naam, cx, cz, hoek, lang, br, n) in akk:
        vogel(W, cx, cz, hoek, 2)
    lichten(W, D)
    return D, akk


def kam_plek(W, D):
    """mijnen: the grey crystal in the rocks of De Grauwe Kammen, only the edge (a stand spot at the foot of the Kammen wall)."""
    X, Z = D.X, D.Z
    kam = plan("kam", X, Z)
    from scipy.ndimage import binary_dilation
    rand = binary_dilation(kam, iterations=2) & ~kam & ring1(X, Z)
    d = np.hypot(X + .5 - D.cx, Z + .5 - D.cz)
    m = rand & (d > D.R + 12)
    if not m.any():
        return
    i, k = np.unravel_index(np.argmin(np.where(m, d, 1e9)), d.shape)
    x, z = int(X[i, k]), int(Z[i, k])
    y = K.stand(W, x, z, y_hi=120)
    if y is not None:
        anker("zone11_mijn_kammen", x, int(math.ceil(y)), z, "mijnen: grauw kristal aan de voet van De Grauwe Kammen (ambacht, 74; niet klimmen)")


def boom_plek(W, D, id_, wat):
    """a stand spot next to a bare pale tree outside the village (the land's trees)."""
    from scipy.ndimage import binary_dilation
    stam = np.zeros(D.X.shape, bool)
    j0, j1 = D.y - W.o[1], D.y + 6 - W.o[1]
    ids = [i for i, s_ in enumerate(W.pal) if "pale_oak_log" in s_]
    if not ids:
        return
    stam = np.isin(W.orig[:, j0:j1, :], ids).any(axis=1)
    d = np.hypot(D.X + .5 - D.cx, D.Z + .5 - D.cz)
    m = binary_dilation(stam, iterations=1) & ~stam & (d > D.R + 14) & ring1(D.X, D.Z) & ~id_mask(D.X, D.Z, "weg_")
    if not m.any():
        return
    i, k = np.unravel_index(np.argmin(np.where(m, d, 1e9)), d.shape)
    x, z = int(D.X[i, k]), int(D.Z[i, k])
    y = K.stand(W, x, z, y_hi=120)
    if y is not None:
        anker(id_, x, int(math.ceil(y)), z, wat)


def schuurtje(W, x, z, y):
    """a small open shed 5 x 5 (front open to the south), plank walls, a slab roof; the yoke leans inside."""
    W.vul(x - 2, y, z - 2, x + 2, y + 4, z + 2, None)
    W.vul(x - 2, y, z - 2, x + 2, y + 2, z - 2, "spruce_planks")
    W.vul(x - 2, y, z - 2, x - 2, y + 2, z + 2, "spruce_planks")
    W.vul(x + 2, y, z - 2, x + 2, y + 2, z + 2, "spruce_planks")
    W.vul(x - 3, y + 3, z - 3, x + 3, y + 3, z + 3, plaat("spruce"))
    W.vul(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, "spruce_planks")
    W.zet(x + 1, y, z - 1, "oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
    W.zet(x - 1, y, z - 1, "barrel[facing=up,open=false]")
    W.zet(x, y + 2, z, "light[level=10,waterlogged=false]")


def holle_hoeve(W):
    D = dorp_basis(W, "holle_hoeve")
    sp = pomp_van(D)
    # the barn (schuur van Holle Hoeve): 9 x 13, red plaster (tint), dark gambrel roof, open doors to the yard
    q = D.vrije_plek(D.cx + 14, D.cz - 8, 9.0, 24)
    bx, bz = q if q else (D.cx + 14, D.cz - 8)
    schuur(W, bx, bz, D.y)
    D.reserveer(bx + .5, bz + .5, 10)
    anker("zone11_feest_accordeon", bx, D.y, bz + 3, "de accordeon in de schuur van Holle Hoeve (feestgoed hq04)")
    anker("zone11_briefje_5", bx - 2, D.y, bz - 3, "Kinderbriefje 5: op het hooi in de schuur van Holle Hoeve")
    anker("zone11_voor", bx + 1, D.y, bz + 8, "Boer Voor voor de schuur")
    anker("zone11_bel", D.cx - 4, D.y, D.cz + 6, "Herderin Bel op het erf")
    # the farmyard: a fence round the yard (gaps at the roads and the barn door)
    erf(W, D)
    D.plaats_huizen(D.n)
    D.bouw_huizen()
    kam_plek(W, D)
    kelder_bij(D, D.huizen[0], "zone11_kelder_holle_hoeve", "verstopt kelderluik met krijtvlammetje (r1_1)")
    akk = akkers(W, "holle_hoeve", None)
    for j, (naam, cx, cz, hoek, lang, br, n) in enumerate(akk):
        if j == 0:
            vogel(W, cx, cz, hoek, 1)
            for i in range(3):
                x, y, z = plek_op_akker(W, cx, cz, -6 - i * 5, 4, hoek)
                anker(f"zone11_voor_{i + 1}", x, y, z, "een voor ploegen in de akker van Holle Hoeve (rq_ploegos)")
            x, y, z = plek_op_akker(W, cx, cz, -12, 6, hoek)
            anker("zone11_pluk_wortels", x, y, z, "plukken: grauwe wortels op de akker van Holle Hoeve (ambacht, 62)")
    lichten(W, D)
    return D, akk


def schuur(W, x, z, y):
    hx, hz = 4, 6
    W.vul(x - hx - 1, y, z - hz - 1, x + hx + 1, y + 10, z + hz + 1, None)
    W.vul(x - hx, y - 1, z - hz, x + hx, y - 1, z + hz, "spruce_planks")
    W.vul(x - hx, y, z - hz, x + hx, y + 4, z + hz, "red_concrete")
    W.vul(x - hx + 1, y, z - hz + 1, x + hx - 1, y + 4, z + hz - 1, None)
    W.vul(x - hx, y, z - hz, x + hx, y, z + hz, "stone_bricks")
    W.vul(x - hx + 1, y, z - hz + 1, x + hx - 1, y, z + hz - 1, None)
    for zz in (z - hz, z + hz):
        for xx in (x - hx, x + hx):
            W.vul(xx, y, zz, xx, y + 4, zz, "stripped_spruce_log[axis=y]")
    # the big doors (south): open
    W.vul(x - 1, y, z + hz, x + 1, y + 3, z + hz, None)
    W.zet(x - 2, y + 4, z + hz, "stripped_spruce_log[axis=x]")
    # gambrel roof of deepslate tile stairs (tint: brown) along z
    for i, (dx, yy) in enumerate(((hx + 1, y + 5), (hx, y + 6), (hx - 1, y + 7), (hx - 3, y + 8), (hx - 4, y + 9))):
        for zz in range(z - hz - 1, z + hz + 2):
            W.zet(x - dx, yy, zz, trap("deepslate_tile", "east"))
            W.zet(x + dx, yy, zz, trap("deepslate_tile", "west"))
            if dx > 1:
                for xx in range(x - dx + 1, x + dx):
                    if W.leeg(xx, yy, zz) and zz in (z - hz, z + hz):
                        W.zet(xx, yy, zz, "red_concrete")
    for zz in range(z - hz - 1, z + hz + 2):
        W.zet(x, y + 9, zz, plaat("deepslate_tile"))
    # hay inside, a loft light
    for (dx, dz) in ((-3, -5), (-3, -4), (-2, -5), (-3, -3)):
        W.zet(x + dx, y, z + dz, "hay_block[axis=y]")
    W.zet(x - 3, y + 1, z - 5, "hay_block[axis=y]")
    W.zet(x, y + 3, z, "light[level=12,waterlogged=false]")
    W.zet(x + 3, y, z - 5, "barrel[facing=up,open=false]")


def erf(W, D):
    import numpy as np
    n = 0
    for a_i in range(0, 120):
        a = a_i / 120 * 2 * math.pi
        x, z = int(math.floor(D.cx + (D.R - 2) * math.cos(a))), int(math.floor(D.cz + (D.R - 2) * math.sin(a)))
        i, k = x - W.o[0], z - W.o[2]
        if D.bezet[i, k] or a_i % 15 in (0, 1):
            continue
        if W.leeg(x, D.y, z) and K.stand(W, x, z, y_hi=D.y + 2) == D.y:
            W.zet(x, D.y, z, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
            n += 1
    return n


def kruimelkuil(W):
    D = dorp_basis(W, "kruimelkuil")
    sp = pomp_van(D)
    D.plaats_huizen(D.n)
    D.bouw_huizen()
    kelder_bij(D, D.huizen[0], "zone11_kelder_kruimelkuil", "verstopt kelderluik met krijtvlammetje (hq01)")
    kelder_bij(D, D.huizen[5 % len(D.huizen)], "zone11_kelder2_kruimelkuil", "de tweede kelder van Kruimelkuil (r1_1)")
    anker("zone11_tuitje_na", D.cx, D.y, D.cz, "") if False else None
    # Kinderbriefje 5 of VERHAAL11 7: the windowsill (a slab under a boarded window)
    H = D.huizen[3 % len(D.huizen)]
    for kant in ("north", "east", "south", "west"):
        if kant != H.deur:
            H2 = Huis(H.cx, H.cz, H.y, H.r, kant, H.kleur, H.dak, 0)
            wx, wz = H2.deurcel()
            dx, dz = VEC[kant]
            anker("zone11_briefje_6", wx + dx * 2, D.y, wz + dz * 2, "Kinderbriefje 6: op een vensterbank in Kruimelkuil (het steentje met een gezicht)")
            break
    vx, vz = D.huizen[2 % len(D.huizen)].voor(1)
    anker("zone11_liedje_5", vx, D.y + 2, vz, "een gestolen liedje boven een deur in Kruimelkuil (r1_8)")
    # the haystack (hay for the ox, rq_ploegos) on the pit floor
    q = D.vrije_plek(D.cx + 18, D.cz + 9, 3.2, 16)
    if q:
        hx, hz = q
        B.hooiberg(W, hx, hz, D.y)
        D.reserveer(hx + .5, hz + .5, 3.5)
        for i, (dx, dz) in enumerate(((2, 0), (0, 2), (-2, 0))):
            anker(f"zone11_hooi_{i + 1}", hx + dx, D.y, hz + dz, "een bos hooi in de kuil van Kruimelkuil (rq_ploegos)")
    # the orchard: spots for the hives (imkeren after hq04)
    ox, oz, olx, olz = L.BOOMGAARD
    korven = []
    for i, (dx, dz) in enumerate(((-6, -2), (0, 3), (6, -1))):
        x, z = ox + dx, oz + dz
        y = K.stand(W, x, z, y_hi=110)
        if y is not None:
            korven.append((x, int(math.ceil(y)), z))
            anker(f"zone11_korf_{i + 1}", x, int(math.ceil(y)), z, "plek voor een bijenkorf in de boomgaard van Kruimelkuil (na hq04)")
    if korven:
        x, y, z = korven[0]
        anker("zone11_imkerplek", x + 2, y, z + 2, "imkeren in de boomgaard van Kruimelkuil (ambacht, 68, na hq04)")
    akk = akkers(W, "kruimelkuil", None)
    for (naam, cx, cz, hoek, lang, br, n) in akk:
        vogel(W, cx, cz, hoek, 4)
    lichten(W, D)
    return D, akk


# ================================================================================================== Kaarskelder, Rietkop, Poortvuur, Kudde, gate
def kelderplek(id_, x, y, z, wat):
    """a spot inside De Kaarskelder: the cellar lies on zone 10's side of the line (Z11Ids.RAND), so only the RAND ids may be anchors in
    land1.json; the story's people and things there stand at verhaal's spots relative to zone11_kaarskelder, and the furniture is built
    round exactly those spots (kept in land1.json "land1.kelderplekken" for reference)."""
    EXTRA.setdefault("kelderplekken", {})[id_] = [int(x), int(y), int(z), wat]


def kaarskelder(W):
    k = L.KAARSKELDER
    y = k["y"]
    x0, x1, z0, z1 = k["x"] - k["bx"], k["x"] + k["bx"], k["z"] - k["bz"], k["z"] + k["bz"]
    rx, rz = k["rook"]
    ax, az = k["x"], k["z"] + 2                       # zone11_kaarskelder (verhaal's spots are relative to it)
    anker("zone11_kaarskelder", ax, y, az, "De Kaarskelder (verzetskamp van ring I)")
    # campfire under the smoke hole, a stone ring and benches round it
    W.vul(rx - 1, y - 1, rz - 1, rx + 1, y - 1, rz + 1, "stone_bricks")
    W.zet(rx, y, rz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    anker("zone11_kampvuur_kaarskelder", rx, y, rz, "kampvuur De Kaarskelder (onder het rookgat; hq01)")
    B.bank(W, rx + 2, y, rz - 1, "west", 3, "south")
    B.bank(W, rx - 1, y, rz - 2, "south", 3, "east")
    # the table (the Afgifteboek lies on the floor beside it, at verhaal's spot ax-1, az-2), stools
    tx_, tz_ = ax - 3, az - 3
    W.vul(tx_, y, tz_, tx_ + 2, y, tz_, "spruce_slab[type=top,waterlogged=false]")
    W.zet(tx_, y, tz_ - 1, trap("spruce", "north"))
    W.zet(tx_ + 2, y, tz_ - 1, trap("spruce", "north"))
    W.zet(tx_ + 1, y + 1, tz_, decor("lampje", "south"))
    kelderplek("zone11_kelder_tafel", ax - 1, y, az - 2, "naast de tafel in De Kaarskelder (het Afgifteboek, hq03)")
    # the soup pans (feestgoed) by the fire, Kookmoeder Walm's corner next to them
    W.zet(ax + 3, y, az - 3, "cauldron")
    W.zet(ax + 4, y, az - 3, "cauldron")
    kelderplek("zone11_feest_soeppan", ax + 3, y, az - 2, "de soeppannen in De Kaarskelder (feestgoed hq04)")
    W.zet(ax + 5, y, az - 2, "smoker[facing=west,lit=false]")
    W.zet(ax + 5, y, az - 1, "barrel[facing=up,open=false]")
    W.zet(ax + 5, y + 1, az - 1, "flower_pot")
    kelderplek("zone11_leermeester_koken", ax + 4, y, az - 2, "Kookmoeder Walm bij het fornuis (Koken)")
    # Kelderkramer Lontje's counter (shop): he stands behind it at ax-4, az+2
    for zz in range(az, az + 4):
        W.zet(ax - 3, y, zz, "barrel[facing=up,open=false]" if zz % 2 else "spruce_slab[type=top,waterlogged=false]")
    W.vul(x0, y, az, x0, y + 2, az + 3, "spruce_planks")
    for zz in range(az, az + 4):
        if zz % 2:
            W.zet(x0, y + 1, zz, "bookshelf")
    kelderplek("zone11_kramer", ax - 4, y, az + 2, "Kelderkramer Lontje achter de toonbank (winkeltje)")
    kelderplek("zone11_kaarsvet", ax + 2, y, az + 1, "Kelderguh Kaarsvet")
    # the bed (rest spot) in the north-west corner, the mailbox by the stair
    W.zet(x0 + 1, y, z0, "gray_bed[facing=north,occupied=false,part=head]")
    W.zet(x0 + 1, y, z0 + 1, "gray_bed[facing=north,occupied=false,part=foot]")
    kelderplek("zone11_kaarskelder_bed", x0 + 2, y, z0 + 1, "het bed in De Kaarskelder (rustplek)")
    W.zet(k["trap_x"] + 2, y, z1, "barrel[facing=up,open=false]")
    W.bord(k["trap_x"] + 2, y + 1, z1, ["POST", "voor het verzet", "(kattenluik)", ""], hout="spruce", rot=8)
    kelderplek("zone11_postbus_kaarskelder", k["trap_x"] + 2, y, z1 - 1, "de postbus van het verzet")
    W.zet(x0 + 8, y + 3, z1 - 2, "light[level=10,waterlogged=false]")
    # a rug by the fire, crates along the east wall, a shelf with unlit candles over the table (one lamp a cellar: more shows)
    for dx in range(-3, 0):
        for dz in range(0, 3):
            if W.leeg(rx + dx, y, rz + dz):
                W.zet(rx + dx, y, rz + dz, "gray_carpet")
    for zz in range(z1 - 3, z1 + 1):
        W.zet(x1, y, zz, "barrel[facing=up,open=false]" if zz % 2 else "chest[facing=west,type=single,waterlogged=false]")
        if zz % 2:
            W.zet(x1, y + 1, zz, "white_wool")
    for xx in range(tx_, tx_ + 3):
        W.zet(xx, y + 2, z0, "spruce_trapdoor[facing=south,half=top,open=false,powered=false,waterlogged=false]")
        W.zet(xx, y + 3, z0, "white_candle[candles=2,lit=false,waterlogged=false]" if xx % 2 else "flower_pot")
    # the land's check: the cellar anchor of land.json (5752, 81, -2712) stays free air with its floor
    W.zet(k["x"], y, k["z"], None)
    W.zet(k["x"], y + 1, k["z"], None)


def rietkop(W):
    """De Rietkop: the rock head itself is zone 10's (the mountain foot); on ring I's edge of it stands a timber lookout (5 x 5 shaft, a
    half-step spiral, a deck 7 x 7 at the height of the rock head's top with a railing): land I, the river, the Burcht with the Oog."""
    rx, rz, rR, ry = L.RIETKOP
    best = None
    for x in range(rx - rR - 4, rx + rR + 14):
        for z in range(rz - rR - 4, rz + rR + 8):
            X_, Z_ = np.arange(x - 4, x + 5)[:, None] + 0 * np.arange(9)[None, :], np.arange(z - 4, z + 5)[None, :] + 0 * np.arange(9)[:, None]
            if not ring1(X_, Z_).all() or id_mask(X_, Z_, "weg_").any() or math.hypot(x - 5754, z + 2712) < 18 or math.hypot(x - 5762, z + 2722) < 10:
                continue
            ys = [K.stand(W, x + dx, z + dz, y_hi=120) for dx in (-3, 0, 3) for dz in (-3, 0, 3)]
            if any(q is None for q in ys) or max(ys) - min(ys) > 1.5:
                continue
            score = math.hypot(x - rx, z - rz)
            if best is None or score < best[0]:
                best = (score, x, z, int(math.ceil(min(ys))))
    _, x, z, y = best
    top = max(ry, y + 9)
    W.vul(x - 4, y, z - 4, x + 4, top + 4, z + 4, None)
    W.vul(x - 2, y - 1, z - 2, x + 2, top - 1, z + 2, "spruce_planks")
    for (dx, dz) in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
        W.vul(x + dx, y - 1, z + dz, x + dx, top + 1, z + dz, "stripped_spruce_log[axis=y]")
    for yy in range(y + 3, top - 2, 4):
        for (dx, dz) in ((0, -2), (-2, 0), (0, 2)):
            W.zet(x + dx, yy, z + dz, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
    wentel(W, x, z, y, top, pilaar="stripped_spruce_log[axis=y]", vol="spruce_planks", plaat_="spruce_slab")
    W.vul(x + 3, y, z - 1, x + 4, y + 3, z + 1, None)          # the way in: level with the ground east of the door
    W.vul(x + 3, y - 1, z - 1, x + 4, y - 1, z + 1, "spruce_planks")
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            if max(abs(dx), abs(dz)) >= 2:
                W.zet(x + dx, top - 1, z + dz, "spruce_planks")
            if max(abs(dx), abs(dz)) == 3:
                W.zet(x + dx, top, z + dz, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
    W.vul(x - 3, top + 3, z - 3, x + 3, top + 3, z + 3, plaat("spruce"))
    for (dx, dz) in ((-3, -3), (3, -3), (-3, 3), (3, 3)):
        W.vul(x + dx, top, z + dz, x + dx, top + 2, z + dz, "stripped_spruce_log[axis=y]")
    anker("zone11_rietkop", x - 2, top, z + 2, "uitkijkpunt De Rietkop: de uitkijk aan de voet van de rotskop (land I, de rivier, de Burcht met het Oog)")
    W.zet(x - 2, top + 1, z - 2, "light[level=12,waterlogged=false]")
    EXTRA["sites"]["rietkop"] = dict(voet=[x, y, z], top=top)


def poortvuur(W):
    ax, ay, az = ANK_LAND["zone11_kampvuur_poortvuur"]
    y = ay
    W.vul(ax - 4, y, az - 4, ax + 4, y + 3, az + 4, None)
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            if dx * dx + dz * dz <= 17 and ring1(np.array([ax + dx]), np.array([az + dz]))[0]:
                W.zet(ax + dx, y - 1, az + dz, "polished_andesite" if (dx + dz) % 3 else "stone_bricks")
    W.zet(ax, y, az, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    W.vul(ax - 1, y - 1, az - 1, ax + 1, y - 1, az + 1, "stone_bricks")
    for (f, ox, oz) in (("east", -3, 0), ("west", 3, 0), ("south", 0, -3), ("north", 0, 3)):
        lx, lz = VEC[LINKS[f]]
        for s in (-1, 0, 1):
            if s == 0 and f in ("east",):
                continue
            W.zet(ax + ox + lx * s, y, az + oz + lz * s, trap("spruce", TEGEN[f]))
    B.wegwijzer(W, ax + 5, y, az - 3, [("east", ["Zuchtdorp >", "Grauwbroek >", "", ""]), ("south", ["De Kaarskelder", "langs de rivier v", "", ""]),
                                       ("north", ["^ Holle Hoeve", "", "", ""])])
    anker("zone11_kampvuur_poortvuur", ax, y, az, "Het Poortvuur (grauw tot zone10_klaar)")
    anker("zone11_poortvuur", ax - 5, y, az + 1, "Het Poortvuur: het plein buiten De Grenspoort")
    W.zet(ax + 3, y + 2, az + 3, "light[level=12,waterlogged=false]")


def kudde(W):
    kx, kz, kR = L.KUDDE
    ky = ANK_LAND["zone11_kudde"][1]
    # a broken dry-stone wall / fence round the meadow (gaps at roads; the herd charges through anyway)
    n = 0
    hek = None
    for a_i in range(0, 360):
        a = math.radians(a_i)
        x, z = int(math.floor(kx + (kR + 2) * math.cos(a))), int(math.floor(kz + (kR + 2) * math.sin(a)))
        if not ring1(np.array([x]), np.array([z]))[0] or id_mask(np.array([x]), np.array([z]), "weg_")[0]:
            continue
        if (a_i // 9) % 4 == 3:
            continue
        y = K.stand(W, x, z, y_hi=110)
        if y is None or y != int(y):
            continue
        y = int(y)
        if not W.leeg(x, y, z):
            continue
        W.zet(x, y, z, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]" if a_i % 7 else "cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]")
        n += 1
        if a_i == 210 and hek is None:
            hek = (x, y, z)
    if hek is None:
        x, z = int(kx - kR - 2), int(kz)
        hek = (x, int(math.ceil(K.stand(W, x, z, y_hi=110) or ky)), z)
    x, y, z = hek
    # Herderin Bel's bell under a little beam at the gate (wezens: the herdersbel LeenItem hangs here)
    W.vul(x, y, z, x + 2, y + 3, z, None)
    for xx in (x, x + 2):
        W.vul(xx, y, z, xx, y + 2, z, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
    W.vul(x, y + 3, z, x + 2, y + 3, z, "stripped_spruce_log[axis=x]")
    W.zet(x + 1, y + 2, z, "bell[attachment=ceiling,facing=north,powered=false]")
    anker("zone11_kudde_hek", x + 1, y, z + 1, "het hek van de weide: de herdersbel van Herderin Bel (SPELEN11 2.1)")
    anker("zone11_briefje_7", x, y, z + 2, "Kinderbriefje 7: bij het hek van de weide van De Uitgeholde Kudde")
    EXTRA["sites"]["kudde"] = dict(hek=n)


def poort1(W):
    """De Ringvingerpoort: the decor doors at the door plane (per viewer), the ring setting decor, a light-blue star inlaid in the panel's
    middle, the numeral I below it, a name board on the ground outside."""
    g = LAND["poorten"]["zone11_poort1"]
    th = math.radians(g["hoek"])
    ux, uz = math.cos(th), -math.sin(th)              # outward
    tx, tz = -uz, ux
    buiten = naar(ux, uz)
    dx_, dy_, dz_ = g["deur"]
    W.zet(dx_, dy_, dz_, decor("poortdeur_1", buiten, 1))
    vx, vy, vz = g["vatting"]
    W.zet(vx, vy - 4, vz, decor("vatting_1", buiten, 1))
    # the panel face: march inward from the setting point
    def vlak(b, c):
        for a in np.arange(0, -10, -.5):
            x, z = vx + .5 + ux * a + tx * b, vz + .5 + uz * a + tz * b
            y = vy + c
            s = W.get(math.floor(x), y, math.floor(z))
            if s != "minecraft:air":
                return math.floor(x), y, math.floor(z)
        return None
    ster = 0
    for b in np.arange(-6, 6.01, .5):
        for c in range(-6, 7):
            r = math.hypot(b, c)
            hoek = math.atan2(c, b)
            rs = 2.2 + 2.8 * abs(math.cos(2.5 * (hoek - math.pi / 2)))      # five points
            if r <= rs * .95 and r <= 5.2:
                q = vlak(b, c)
                if q:
                    W.zet(*q, "light_blue_terracotta")
                    ster += 1
    for c in (-11, -10, -9, -8, -7):                       # the numeral I under the ring (serifs top and bottom)
        for b in ((-1, -.5, 0, .5, 1) if c in (-11, -7) else (0,)):
            q = vlak(b, c)
            if q:
                W.zet(*q, "smooth_quartz")
    # the name board outside, beside the road
    bx, bz = int(math.floor(dx_ + ux * 10 + tx * 11)), int(math.floor(dz_ + uz * 10 + tz * 11))
    by = int(math.ceil(K.stand(W, bx, bz, y_hi=115) or dy_))
    W.vul(bx, by, bz, bx, by + 1, bz, "stone_bricks")
    W.zet(bx, by + 2, bz, "polished_andesite_slab[type=bottom,waterlogged=false]")
    W.bord(bx + VEC[buiten][0], by + 1, bz + VEC[buiten][1], ["I", "DE", "RINGVINGERPOORT", "(ster)"], hout="dark_oak", muur=buiten)
    anker("zone11_poort1_bord", bx + VEC[buiten][0] * 2, by, bz + VEC[buiten][1] * 2, "het naambord van De Ringvingerpoort")
    EXTRA["sites"]["poort1"] = dict(ster=ster, deur=[dx_, dy_, dz_], vatting=[vx, vy - 4, vz], facing=buiten)


def wegen(W):
    """invisible light along the roads of land I (every 12 on the centre band)."""
    X, Z = np.meshgrid(np.arange(W.s[0]) + W.o[0], np.arange(W.s[2]) + W.o[2], indexing="ij")
    m = id_mask(X, Z, "weg_") & ring1(X, Z)
    n = 0
    for (i, k) in zip(*np.nonzero(m & (X % 6 == 0) & (Z % 6 == 0) & (((X // 6) + (Z // 6)) % 2 == 0))):
        x, z = int(X[i, k]), int(Z[i, k])
        y = K.stand(W, x, z, y_hi=125)
        if y is None:
            continue
        y = int(math.ceil(y))
        if W.leeg(x, y, z) and W.leeg(x, y + 1, z):
            W.zet(x, y + 1, z, B.LICHT)
            n += 1
    return n


# ================================================================================================== sites
def rond(cx, cz, r):
    return lambda X, Z: (np.hypot(X + .5 - cx, Z + .5 - cz) <= r) & ring1(X, Z)


def met_akkers(cx, cz, r, did):
    vs = [(e["cx"], e["cz"], e["lengte"] / 2 + 4) for e in LAND["percelen"]["land1"] if e["id"].startswith(f"akker_{did}_")]
    def f(X, Z):
        m = np.hypot(X + .5 - cx, Z + .5 - cz) <= r
        for (ax, az, ar) in vs:
            m |= np.hypot(X + .5 - ax, Z + .5 - az) <= ar
        return m & ring1(X, Z)
    xs = [cx - r, cx + r] + [a - b for a, _, b in vs] + [a + b for a, _, b in vs]
    zs = [cz - r, cz + r] + [a - b for _, a, b in vs] + [a + b for _, a, b in vs]
    return f, (int(min(xs)) - 2, int(min(zs)) - 2, int(max(xs)) + 2, int(max(zs)) + 2)


def site_dorp(did, fn):
    e = perceel("zone11_" + did)
    r = e["straal"] + 30
    reg, box = met_akkers(e["cx"], e["cz"], r, did)
    return (did, box, reg, fn)


ANK_LAND = LAND["plekken"]


def sites():
    g = LAND["poorten"]["zone11_poort1"]
    gx, gy, gz = ANK_LAND["zone11_poort1"]
    th = g["hoek"]

    def poortreg(X, Z):
        r, t = V.polair(X + .5, Z + .5)
        mu = V.muur_r(t, 1)
        return (np.hypot(X + .5 - gx, Z + .5 - gz) <= 40) & (r >= mu - V.MUUR[1]["d"] / 2 - .5) & (plan("ring", X, Z) >= 1) & plan("mine", X, Z)
    k = L.KAARSKELDER
    rx, rz, rR, ry = L.RIETKOP
    kk = lambda X, Z: ((np.hypot(X + .5 - k["x"], Z + .5 - k["z"]) <= 16) | (np.hypot(X + .5 - rx, Z + .5 - rz) <= rR + 28)) & ring1(X, Z)
    pv = ANK_LAND["zone11_kampvuur_poortvuur"]
    S = [site_dorp(d, f) for d, f in (("zuchtdorp", zuchtdorp), ("grauwbroek", grauwbroek), ("stilleveen", stilleveen),
                                       ("mageroord", mageroord), ("holle_hoeve", holle_hoeve), ("kruimelkuil", kruimelkuil))]
    S += [
        ("kaarskelder", (min(k["x"], rx) - 40, min(k["z"], rz) - 40, max(k["x"], rx) + 40, max(k["z"], rz) + 40), kk,
         lambda W: (kaarskelder(W), rietkop(W))),
        ("poortvuur", (pv[0] - 32, pv[2] - 32, pv[0] + 32, pv[2] + 32), rond(pv[0], pv[2], 12), poortvuur),
        ("kudde", (L.KUDDE[0] - 80, L.KUDDE[1] - 80, L.KUDDE[0] + 80, L.KUDDE[1] + 80), rond(L.KUDDE[0], L.KUDDE[1], L.KUDDE[2] + 5), kudde),
        ("poort1", (gx - 45, gz - 45, gx + 45, gz + 45), poortreg, poort1),
    ]
    return S


def wegen_sites(andere):
    """the road light, tile by tile, outside every other site's region."""
    X, Z = np.meshgrid(np.arange(P["ring"].shape[0]) + PX0, np.arange(P["ring"].shape[1]) + PZ0, indexing="ij")
    m = (P["ring"] == 1) & P["mine"] & np.isin(P["idkaart"], [i + 1 for i, n in enumerate(IDN) if n.startswith("weg_")])
    xs, zs = X[m], Z[m]
    tiles = sorted(set(zip((xs // 64).tolist(), (zs // 64).tolist())))
    uit = []
    for (tx, tz) in tiles:
        def reg(X_, Z_, tx=tx, tz=tz):
            r = id_mask(X_, Z_, "weg_") & ring1(X_, Z_) & (X_ // 64 == tx) & (Z_ // 64 == tz)
            for (_, _, rg, _) in andere:
                r &= ~rg(X_, Z_)
            return r
        uit.append((f"weg_{tx}_{tz}", (tx * 64, tz * 64, tx * 64 + 63, tz * 64 + 63), reg, wegen))
    return uit


# ================================================================================================== json
def schrijf_json():
    pad = os.path.join(PLD, "land1.json")
    d = {"_": "GENERATED by tools/vadsrijk/zone11/land1.py (z11 land1): ring I De Bezette Dorpen, real anchors (same ids as Z11_IDS; new ids "
              "in NOTITIES_Z11_LAND1.md), the area of Moos's house; 'land1' = what was built (houses, cellars) and what each anchor is",
         "gebouwd": True,
         "plekken": {k: ANK[k] for k in sorted(ANK)},
         "gebieden": GEB,
         "land1": dict(wat={k: WAT[k] for k in sorted(WAT)}, **EXTRA)}
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(d, f, ensure_ascii=False, indent=1)
    K.log(f"{pad}: {len(ANK)} plekken")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--alleen", default=None)
    ap.add_argument("--geen-pass", action="store_true")
    ap.add_argument("--geen-tint", action="store_true")
    ap.add_argument("--geen-wegen", action="store_true")
    a = ap.parse_args()
    t0 = time.time()
    S = sites()
    alle = S + ([] if a.geen_wegen else wegen_sites(S))
    if a.alleen:
        keep = a.alleen.split(",")
        alle = [s for s in alle if s[0] in keep or any(s[0].startswith(q) for q in keep)]
    geschreven = set()
    for (naam, box, reg, fn) in alle:
        K.log(f"== {naam} {box}")
        W = K.laad(*box)
        K.vul_leegte(W)
        na = len(ANK)
        fn(W)
        K.log(f"   getekend: {int(W.raak.sum())} cellen, {len(ANK) - na} ankers")
        geschreven |= set(K.schrijf(W, reg, grond, droog=a.droog))
        del W
    if not a.droog:
        if not a.alleen:
            schrijf_json()
        foto = K.momentopname(sorted(geschreven))
        if not a.geen_pass:
            K.passes(sorted(geschreven))
        if not a.geen_tint:
            import tint11
            tint11.tint(tegels=sorted(geschreven))

        poortreg = [s_ for s_ in S if s_[0] == "poort1"][0][2]

        def unie(X, Z):
            return ring1(X, Z) | poortreg(X, Z)        # all of ring I is ours (tint11 also tints the land's untinted grass in it)
        K.herstel_buiten(foto, unie)
    with open(os.path.join(ROOT, "..", "guhs_vw_tools", "z11land1", "land1.log"), "a", encoding="utf-8") as f:
        f.write("\n".join(K.LOG) + "\n")
    K.log(f"klaar in {time.time() - t0:.0f} s, tegels {sorted(geschreven)}")


if __name__ == "__main__":
    main()
