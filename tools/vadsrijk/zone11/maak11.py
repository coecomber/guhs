"""Zone 11 Het Keizerrijk: writes the map tiles of the land (ground, walls, gates, the Burcht and the Schaal as rough shapes, the
Vadsleidingen, roads, trees). No village/city buildings: land1..land4 build those on the plots afterwards.

python tools/vadsrijk/zone11/maak11.py [--alleen tx,tz;...] [--droog] [--uit map]

RERUN-SAFE AND ZONE-10-SAFE: per tile the committed tile is read (with a 1-block halo), only the columns plan11 marks `mine`
(+ sea columns right next to the coast, where a wall runs into the water) are rebuilt; every other column is put back exactly as
it was, so zone 10's mountain, hall 7's square, the river and the sea never change. Hollowed like every tile (only blocks with an
air/fluid neighbour stay). Leak check: no fluid next to air. Writes only tiles with a mine column.
"""
import argparse
import math
import os
import sys
import time

import numpy as np
from scipy.ndimage import distance_transform_edt as edt

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
for p in (HIER, VR, os.path.join(VR, "zone10"), os.path.join(VR, "wereld"), os.path.join(VR, "audit")):
    if p not in sys.path:
        sys.path.insert(0, p)
import basis10 as BA  # noqa: E402
import plan10 as PL10  # noqa: E402
import plan11 as PL  # noqa: E402
import vorm11 as V  # noqa: E402
import lay11 as L  # noqa: E402
import bouw11 as B  # noqa: E402
from ruis10 import hash3  # noqa: E402

T, HOOG, HALO = 64, 320, 1
TEGELS = BA.TEGELS
LOG = os.path.join(VR, "_cache", "z11_maak.log")
KL = PL.KL


class Palet:
    def __init__(self):
        self.lijst = ["minecraft:air"]
        self.idx = {"minecraft:air": 0}

    def id(self, s):
        if ":" not in s.split("[")[0]:
            s = "minecraft:" + s
        i = self.idx.get(s)
        if i is None:
            i = self.idx[s] = len(self.lijst)
            self.lijst.append(s)
        return i


P = Palet()
AIR = 0
WATER = P.id("water[level=0]")
ROTS = P.id("guhs:__rots__")
PLAAT = P.id("guhs:__plaat_slab__")   # (the word "slab": not opaque for the hollowing, like a real slab)          # a half floor: becomes the slab of the column's surface block

# ------------------------------------------------------------------ materials (grey, nothing that ticks or falls)
OPP = {   # surface block per class (top), (name, weight)
    KL["gras"]: [("grass_block[snowy=false]", 1)],
    KL["dorp"]: [("grass_block[snowy=false]", 1)],
    KL["akker"]: None,                                            # stripes, see kleur()
    KL["weg"]: [("andesite", 3), ("tuff", 2), ("cobblestone", 1), ("coarse_dirt", 1)],
    KL["gordel"]: [("polished_andesite", 4), ("andesite", 2), ("stone", 1), ("cobblestone", .5)],
    KL["laan"]: [("stone_bricks", 3), ("cracked_stone_bricks", 1)],
    KL["straat"]: [("stone_bricks", 3), ("polished_andesite", 2), ("cracked_stone_bricks", .5)],
    KL["perceel"]: [("smooth_stone", 2), ("stone", 2), ("andesite", 1)],
    KL["plein"]: [("polished_andesite", 3), ("stone_bricks", 2)],
    KL["trede"]: [("polished_deepslate", 3), ("deepslate_tiles", 2), ("cobbled_deepslate", 1)],
    KL["trap"]: [("polished_deepslate", 3), ("deepslate_tiles", 1)],
    KL["kom"]: None,                                              # bands, see kleur()
    KL["rand"]: [("deepslate_tiles", 2), ("polished_deepslate", 2)],
    KL["kam"]: [("tuff", 3), ("andesite", 2), ("cobbled_deepslate", 1), ("stone", 2)],
    KL["kust"]: [("stone", 2), ("andesite", 2), ("tuff", 1)],
    KL["rots"]: [("stone", 3), ("andesite", 2), ("cobblestone", 1)],
    KL["sloot"]: [("mud", 1)],
    KL["poort"]: None,                                            # the wall's own stone
}
ONDER = {  # below the top (exposed only on cliffs, terrace faces, ditch sides): per ring
    1: [("stone", 3), ("andesite", 3), ("tuff", 2)],
    2: [("stone", 3), ("andesite", 2), ("cobblestone", 1)],
    3: [("stone_bricks", 4), ("cracked_stone_bricks", 1), ("polished_andesite", 2)],
    4: [("deepslate_bricks", 3), ("polished_deepslate", 2), ("cracked_deepslate_bricks", 1)],
    5: [("smooth_stone", 3), ("polished_andesite", 2)],
}
SLAB = {"stone": "stone_slab", "andesite": "andesite_slab", "cobblestone": "cobblestone_slab", "tuff": "tuff_slab",
        "coarse_dirt": "tuff_slab", "polished_andesite": "polished_andesite_slab", "stone_bricks": "stone_brick_slab",
        "cracked_stone_bricks": "stone_brick_slab", "smooth_stone": "smooth_stone_slab", "polished_deepslate": "polished_deepslate_slab",
        "deepslate_tiles": "deepslate_tile_slab", "cobbled_deepslate": "cobbled_deepslate_slab", "deepslate_bricks": "deepslate_brick_slab",
        "cracked_deepslate_bricks": "deepslate_brick_slab", "polished_blackstone_bricks": "polished_blackstone_brick_slab",
        "cracked_polished_blackstone_bricks": "polished_blackstone_brick_slab", "light_gray_concrete": "smooth_stone_slab",
        "gray_concrete": "smooth_stone_slab", "grass_block": "tuff_slab", "calcite": "smooth_stone_slab", "mud": "mud_brick_slab",
        "dirt": "tuff_slab"}
OPAAK_NIET = ("slab", "stairs", "bars", "water", "lava", "air", "glass", "leaves", "fence", "wall", "torch", "lantern", "chain", "sign",
              "door", "carpet", "flower", "grass[", "short_grass", "tall_grass", "fern", "snow[", "rail", "campfire", "button", "plate")


def hash3c(x, y, z, seed=0):
    return hash3(np.floor(np.asarray(x) / 3), np.floor(np.asarray(y) / 2), np.floor(np.asarray(z) / 3), seed)


def kies(pal, h):
    w = np.cumsum([p[1] for p in pal], dtype=float)
    w /= w[-1]
    ids = np.array([P.id(p[0]) for p in pal], np.uint16)
    return ids[np.searchsorted(w, h, side="right").clip(0, len(pal) - 1)]


_SL = {}


def slab_van(i):
    if i not in _SL:
        naam = P.lijst[i].split("[")[0].split(":")[1]
        _SL[i] = P.id(SLAB.get(naam, "stone_slab") + "[type=bottom,waterlogged=false]")
    return _SL[i]


def opaak_lut():
    lut = np.zeros(len(P.lijst), bool)
    for i, s in enumerate(P.lijst):
        n = s.split(":")[1]
        lut[i] = not any(q in n for q in OPAAK_NIET) and not n.startswith(("air", "cave_air"))
        if "leaves" in n or "log" in n:
            lut[i] = "log" in n
    return lut


def hol(vol):
    occ = opaak_lut()[vol]
    occ[:, 0, :] = True
    inn = occ.copy()
    inn[0, :, :] = inn[-1, :, :] = False
    inn[:, 0, :] = inn[:, -1, :] = False
    inn[:, :, 0] = inn[:, :, -1] = False
    inn[1:-1, 1:-1, 1:-1] &= occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & \
        occ[1:-1, 2:, 1:-1] & occ[1:-1, 1:-1, :-2] & occ[1:-1, 1:-1, 2:]
    vol[inn] = 0
    return vol


def muur_r_dd(X, Z):
    r, th = V.polair(X, Z)
    return r, th, [r - V.muur_r(th, n) for n in (1, 2, 3)]


class Maak:
    def __init__(self):
        import verbind as VB
        self.VB = VB
        self.TG = VB._Tegels(TEGELS)
        self.plan = PL.laad()
        p = self.plan
        self.X0, self.Z0 = int(p["x0"]), int(p["z0"])
        from scipy.ndimage import maximum_filter
        p["Gmax"] = maximum_filter(p["H"], 7)
        # sea columns right next to our coast: a wall may run on into the water there (not mine otherwise)
        zee = PL10.laad()["zee"]
        self.zeemuur = zee & (edt(~p["mine"]) <= 24)
        self.akker_hoek = {}
        names = list(p["idnamen"])
        for k, nm in enumerate(names):
            if nm.startswith("akker_"):
                i = int(nm.split("_")[-1])
                self.akker_hoek[k + 1] = L.AKKERS[i][2] + L.AKKERS[i][5]
        self.poort_id = {k + 1: int(nm.split("_")[1]) for k, nm in enumerate(names) if nm.startswith("poort_")}
        self.weg_ids = {k + 1 for k, nm in enumerate(names) if nm.startswith(("weg_", "dorp_", "stad_", "trap", "pad_", "poort_", "gordel_"))}
        t0 = time.time()
        self.leidingen, blokken = B.leidingen(p, self.wanden, self.mag, self.plekken_kamp())
        self.schikken(blokken, "lb")
        print(f"maak11: Vadsleidingen {len(blokken)} blocks ({time.time() - t0:.0f} s)", flush=True)
        schil, lucht, trap = B.kelder()
        self.schikken([(x, y, z, b, "schil") for (x, y, z, b) in schil] + [(x, y, z, "air", "lucht") for (x, y, z) in lucht] +
                      [(x, y, z, b, "trap") for (x, y, z, b) in trap], "kel")
        self.lek = []

    # -------------------------------------------------------------- helpers
    def bij(self, naam, x, z):
        a = self.plan[naam]
        i = np.clip(np.asarray(x, int) - self.X0, 0, a.shape[0] - 1)
        j = np.clip(np.asarray(z, int) - self.Z0, 0, a.shape[1] - 1)
        return a[i, j]

    def wanden(self, x, z):
        r, th = V.polair(x + .5, z + .5)
        for n in (1, 2, 3):
            if abs(float(r - V.muur_r(th, n))) <= V.MUUR[n]["d"] / 2:
                return True
        return bool(V.BURCHT["r0"] <= r <= V.BURCHT["r1"]) or bool(V.in_troon(x + .5, z + .5))

    def mag(self, x, z):
        if not self.bij("mine", x, z) or int(self.bij("ring", x, z)) not in (1, 2):
            return False
        k = int(self.bij("kl", x, z))
        if k not in (KL["gras"], KL["gordel"], KL["kust"]):
            return False
        if int(self.bij("idkaart", x, z)) in self.weg_ids:
            return False
        r, th = V.polair(x + .5, z + .5)
        for n in (1, 2, 3):
            if abs(float(r - V.muur_r(th, n))) <= V.MUUR[n]["d"] / 2 + 4:
                return False
        return True

    def plekken_kamp(self):
        return [(x, z, R, gid) for (gid, naam, x, z, R) in L.GORDEL]

    def schikken(self, blokken, naam):
        """sparse blocks grouped per tile: {(tx, tz): (x, y, z, id, laag)} arrays."""
        per = {}
        for (x, y, z, b, laag) in blokken:
            per.setdefault((int(x) // T, int(z) // T), []).append((int(x), int(y), int(z), P.id(b), laag))
        uit = {}
        for k, v in per.items():
            a = np.array([(q[0], q[1], q[2], q[3]) for q in v], np.int64)
            uit[k] = (a, np.array([q[4] for q in v]))
        setattr(self, naam, uit)

    def sparse(self, naam, tx, tz):
        bron = getattr(self, naam)
        delen = [bron[(tx + ex, tz + ez)] for ex in (-1, 0, 1) for ez in (-1, 0, 1) if (tx + ex, tz + ez) in bron]
        if not delen:
            return np.zeros((0, 4), np.int64), np.zeros(0, str)
        a = np.concatenate([d[0] for d in delen])
        l_ = np.concatenate([d[1] for d in delen])
        x0, z0 = tx * T - HALO, tz * T - HALO
        W = T + 2 * HALO
        ok = (a[:, 0] >= x0) & (a[:, 0] < x0 + W) & (a[:, 2] >= z0) & (a[:, 2] < z0 + W) & (a[:, 1] >= 0) & (a[:, 1] < HOOG)
        a = a[ok].copy()
        a[:, 0] -= x0
        a[:, 2] -= z0
        return a, l_[ok]

    def kol(self, naam, tx, tz):
        a = self.plan[naam] if naam in self.plan else None
        if naam == "zeemuur":
            a = self.zeemuur
        i0, j0 = tx * T - self.X0 - HALO, tz * T - self.Z0 - HALO
        ii = np.clip(np.arange(i0, i0 + T + 2 * HALO), 0, a.shape[0] - 1)
        jj = np.clip(np.arange(j0, j0 + T + 2 * HALO), 0, a.shape[1] - 1)
        uit = a[np.ix_(ii, jj)]
        if a.dtype == bool:
            buiten = ((np.arange(i0, i0 + T + 2 * HALO) < 0) | (np.arange(i0, i0 + T + 2 * HALO) >= a.shape[0]))[:, None] | \
                     ((np.arange(j0, j0 + T + 2 * HALO) < 0) | (np.arange(j0, j0 + T + 2 * HALO) >= a.shape[1]))[None, :]
            uit = uit & ~buiten
        return uit

    # -------------------------------------------------------------- one tile
    def tegel(self, tx, tz):
        mine = self.kol("mine", tx, tz)
        zm = self.kol("zeemuur", tx, tz)
        eigen = mine | zm
        if not mine[HALO:-HALO, HALO:-HALO].any():
            return None
        TGd = self.VB.venster(self.TG, (tx, tz), HALO)
        lut = np.array([P.id(s) for s in self.TG.pal], np.uint16)
        vol = lut[TGd]
        orig = vol.copy()
        W = T + 2 * HALO
        x0, z0 = tx * T - HALO, tz * T - HALO
        X, Z = np.meshgrid(np.arange(W) + x0 + .5, np.arange(W) + z0 + .5, indexing="ij")
        Y = np.arange(HOOG)[None, :, None]
        H = self.kol("H", tx, tz).astype(float)
        Hf = np.floor(H).astype(int)
        half = (H - Hf) > .25
        kl = self.kol("kl", tx, tz)
        ring = self.kol("ring", tx, tz)
        # ---- 1. ground
        vol[np.broadcast_to(mine[:, None, :], vol.shape)] = AIR
        vol[mine[:, None, :] & (Y < Hf[:, None, :]) & (Y >= 1)] = ROTS
        pl = mine & half
        ii, kk = np.nonzero(pl)
        vol[ii, Hf[ii, kk], kk] = PLAAT
        nat = mine & (H <= 62)
        if nat.any():
            vol[nat[:, None, :] & (Y >= np.ceil(H)[:, None, :]) & (Y <= 62)] = WATER
        sloot = mine & (kl == KL["sloot"])
        if sloot.any():
            # a ditch only where every neighbour holds the water (else it stays a dry dip)
            hn = np.minimum.reduce([np.roll(Hf, s, a) for s in (1, -1) for a in (0, 1)])
            ok = sloot & (hn >= Hf - 1)
            ii, kk = np.nonzero(ok)
            vol[ii, Hf[ii, kk] - 2, kk] = WATER
            vol[ii, Hf[ii, kk] - 1, kk] = AIR
        # ---- 2. Kaarsvet's cellar
        self.sparse_zet(vol, "kel", tx, tz, ("schil",))
        a, l_ = self.sparse("kel", tx, tz)
        m = l_ == "lucht"
        vol[a[m, 0], a[m, 1], a[m, 2]] = AIR
        self.sparse_zet(vol, "kel", tx, tz, ("trap",))
        # ---- 3. trees
        for (x, y, z, b) in B.bomen(self.plan, tx, tz):
            i, k = x - x0, z - z0
            if 0 <= i < W and 0 <= k < W and 0 < y < HOOG and mine[i, k] and vol[i, y, k] == AIR:
                vol[i, y, k] = P.id(b)
        # ---- 4. pipes (body, trestles) before the walls
        self.sparse_zet(vol, "lb", tx, tz, ("buis", "schraag"), alleen_lucht_of_rots=True)
        # ---- 5. walls 1..3, towers, gate towers, the ring-setting panels
        r, th, dds = muur_r_dd(X, Z)
        self.muren(vol, X, Z, r, th, dds, Hf, eigen, mine)
        # ---- 6. the castle ring, its towers, the throne castle, De Duimpoort
        self.burcht(vol, X, Z, r, th, Hf, mine)
        # ---- 7. pipes where they enter a wall face, the grilles
        a, l_ = self.sparse("lb", tx, tz)
        if len(a):
            ax, ay, az = a[:, 0], a[:, 1], a[:, 2]
            rr, tt = r[ax, az], th[ax, az]
            face = np.zeros(len(a), bool)
            inwand = np.zeros(len(a), bool)
            for n in (1, 2, 3):
                dd = np.abs(rr - V.muur_r(tt, n))
                inwand |= dd <= V.MUUR[n]["d"] / 2
                face |= (dd <= V.MUUR[n]["d"] / 2) & (dd > V.MUUR[n]["d"] / 2 - 1)
            br = (rr >= V.BURCHT["r0"]) & (rr <= V.BURCHT["r1"])
            inwand |= br
            face |= br & ((rr > V.BURCHT["r1"] - 1) | (rr < V.BURCHT["r0"] + 1))
            m = ((l_ == "buis") & face) | ((l_ == "kraag") & face)
            vol[ax[m], ay[m], az[m]] = a[m, 3]
        # ---- 8. gate passages (air), De Poortkamer
        self.poorten(vol, X, Z, Hf, half, mine)
        # ---- 9. deck, rails, crossing stairs, ramps
        self.sparse_zet(vol, "lb", tx, tz, ("dek", "rail", "trap"))
        # ---- 10. put every column that is not ours back exactly
        terug = ~eigen
        vol[np.broadcast_to(terug[:, None, :], vol.shape)] = orig[np.broadcast_to(terug[:, None, :], vol.shape)]
        self.lekcheck(vol, tx, tz)
        self.ctx = dict(X=X, Z=Z, H=H, Hf=Hf, kl=kl, ring=ring, mine=mine, tx=tx, tz=tz, idk=self.kol("idkaart", tx, tz))
        return vol, orig, eigen

    def sparse_zet(self, vol, naam, tx, tz, lagen, alleen_lucht_of_rots=False):
        a, l_ = self.sparse(naam, tx, tz)
        if not len(a):
            return
        m = np.isin(l_, lagen)
        a = a[m]
        if alleen_lucht_of_rots and len(a):
            cur = vol[a[:, 0], a[:, 1], a[:, 2]]
            a = a[(cur == AIR) | (cur == ROTS) | (cur == PLAAT) | (l_[m] == "buis")]
        vol[a[:, 0], a[:, 1], a[:, 2]] = a[:, 3]

    def muren(self, vol, X, Z, r, th, dds, Hf, eigen, mine):
        for n in (1, 2, 3):
            M = V.MUUR[n]
            dd = dds[n - 1]
            kol = (np.abs(dd) <= M["d"] / 2) & eigen
            th_p = V.RINGEN[n - 1][2]
            rm = V.muur_r(th, n)
            dth = (th - th_p + 180) % 360 - 180
            boog = dth * np.pi / 180 * rm
            top = V.muur_top(n)
            o = (np.abs(boog) % V.TOREN_AFSTAND) - V.TOREN_AFSTAND / 2
            toren = (np.hypot(o, dd) <= V.TOREN_R) & (np.abs(boog) > 34) & eigen
            if not (kol.any() or toren.any()):
                continue
            mats = kies(V.MUUR_MAT[n], hash3c(X, X * 0 + 5 * n, Z, 30 + n))
            onder = np.where(mine, Hf - 3, 40)
            for i, k in zip(*np.nonzero(kol | toren)):
                col = vol[:, :, :][i, :, k]
                b0 = max(int(onder[i, k]), 1)
                t_ = top
                if toren[i, k]:
                    t_ = top + V.TOREN_BOVEN
                    rand = np.hypot(o[i, k], dd[i, k]) > V.TOREN_R - 1.6
                    if rand and (int(math.floor(math.degrees(math.atan2(dd[i, k], o[i, k])) / 20)) % 2 == 0):
                        t_ += 2
                elif dd[i, k] > M["d"] / 2 - 2 and (abs(boog[i, k]) % 6) < 3:
                    t_ += 2                                              # merlons on the outer edge
                col[b0:t_] = np.where(col[b0:t_] == WATER, mats[i, k], mats[i, k])
            # the gate: towers either side and the panel with the empty ring setting (the passage is carved in poorten())
            (px, pz), _ = V.poort(n)
            a, b = PL.lokaal(X, Z, px, pz, th_p)
            br = V.RINGEN[n - 1][3] / 2
            tor = (a >= -M["d"] / 2 - 4) & (a <= M["d"] / 2 + 6) & (np.abs(b) > br + .5) & (np.abs(b) <= br + 12.5) & eigen
            for i, k in zip(*np.nonzero(tor)):
                t_ = top + 16 + (2 if (a[i, k] > M["d"] / 2 + 4 or abs(b[i, k]) > br + 11) and (int(abs(b[i, k]) + a[i, k]) % 4 < 2) else 0)
                vol[i, max(int(Hf[i, k]) - 3, 1):t_, k] = mats[i, k]
            yc = top + 7
            pan = (a > M["d"] / 2) & (a <= M["d"] / 2 + 4) & (np.abs(b) <= br + .5) & eigen
            ph = V.RINGEN[n - 1][4]
            for i, k in zip(*np.nonzero(pan)):
                vloer = V.MUUR_VOET[n] if n < 3 else 125
                for y in range(vloer + ph, top + 17):
                    dr = math.hypot(y + .5 - yc, b[i, k])
                    if y <= top + 4 or dr <= 9.5:
                        vol[i, y, k] = mats[i, k]
                        if a[i, k] > M["d"] / 2 + 3 and 6.6 < dr <= 8.6:
                            vol[i, y, k] = AIR                           # the empty ring setting: a round groove

    def burcht(self, vol, X, Z, r, th, Hf, mine):
        zone = mine & ((r <= V.BURCHT["r1"] + 30) | V.in_troon(X, Z, 12))
        if not zone.any():
            return
        mats = kies(V.MUUR_MAT[4], hash3c(X, X * 0 + 20, Z, 34))
        dak = P.id("deepslate_tiles")
        Y = np.arange(HOOG)
        for i, k in zip(*np.nonzero(zone)):
            col = vol[i, :, k]
            ri, ti = r[i, k], th[i, k]
            ring = V.burcht_ring(ri, ti, Y)
            if ring.any():
                b0 = min(int(Hf[i, k]) - 3, V.BURCHT["yb"])
                ring[:max(b0, 1)] = False
                ring[b0:V.BURCHT["yb"]] = True
                col[ring] = mats[i, k]
        # the 8 towers (round, roof cones)
        for (cx, cz, rt, yt, yd) in V.burcht_torens():
            d = np.hypot(X - cx, Z - cz)
            m = (d <= rt + 1.5) & mine
            for i, k in zip(*np.nonzero(m)):
                col = vol[i, :, k]
                if d[i, k] <= rt:
                    col[max(int(Hf[i, k]) - 3, 1):yt] = mats[i, k]
                for y in range(yt, yd):
                    if d[i, k] <= (rt + 1.2) * (1 - (y - yt + 1) / (yd - yt + 1)) + .6:
                        col[y] = dak
        # the throne castle: a block from the ground to 250, two side towers to 272 (+ roof), the high tower to 292 (+ roof to 302),
        # the too-small gold crown up to 306, the balcony over the Schaal (176)
        a, b = V.troon_lokaal(X, Z)
        A0, A1 = V.TROON["a"]
        B0, B1 = V.TROON["b"]
        romp = (a >= A0) & (a <= A1) & (b >= B0) & (b <= B1) & mine
        for i, k in zip(*np.nonzero(romp)):
            col = vol[i, :, k]
            t_ = V.TROON["top"] + (2 if (a[i, k] > A1 - 1.5 or a[i, k] < A0 + 1.5 or abs(b[i, k]) > B1 - 1.5)
                                   and int(a[i, k] + b[i, k]) % 4 < 2 else 0)
            col[max(int(Hf[i, k]) - 3, 1):t_] = mats[i, k]
        torens = [((0, B0 + 4), 12, 272, 282), ((0, B1 - 4), 12, 272, 282), ((4, 0), 20, 292, 303)]
        for (ta, tb), rt, yt, yd in torens:
            d = np.hypot(a - ta, b - tb)
            m = (d <= rt + 2) & mine
            for i, k in zip(*np.nonzero(m)):
                col = vol[i, :, k]
                if d[i, k] <= rt:
                    col[max(int(Hf[i, k]) - 3, 1):yt] = mats[i, k]
                for y in range(yt, yd):
                    if d[i, k] <= (rt + 2) * (1 - (y - yt + 1) / (yd - yt + 1)) + .6:
                        col[y] = dak
        goud = P.id("gold_block")
        for q in range(5):
            ga, gb = 4 + 3.4 * math.cos(q * 2 * math.pi / 5), 3.4 * math.sin(q * 2 * math.pi / 5)
            m = (np.abs(a - ga) < .5) & (np.abs(b - gb) < .5) & mine
            for i, k in zip(*np.nonzero(m)):
                vol[i, 302:306, k] = goud
        bal = (a >= A0 - 7) & (a < A0) & (np.abs(b) <= 16) & mine
        for i, k in zip(*np.nonzero(bal)):
            vol[i, 175, k] = P.id("polished_blackstone_bricks")
            if a[i, k] < A0 - 6 or abs(b[i, k]) > 15:
                vol[i, 176, k] = P.id("polished_blackstone_bricks")
        deur = (a >= A0) & (a <= A0 + 4) & (np.abs(b) <= 3) & mine
        for i, k in zip(*np.nonzero(deur)):
            vol[i, 176:183, k] = AIR
        # De Duimpoort: gate towers, the arch, the panel with the empty ring setting (the passage is carved in poorten())
        (px, pz), th4 = V.poort(4)
        a, b = PL.lokaal(X, Z, px, pz, th4)
        tor = (a >= 8) & (a <= 22) & (np.abs(b) >= 10) & (np.abs(b) <= 22) & mine
        for i, k in zip(*np.nonzero(tor)):
            vol[i, max(int(Hf[i, k]) - 3, 1):230 + (2 if int(abs(b[i, k]) + a[i, k]) % 4 < 2 and (a[i, k] > 20 or abs(b[i, k]) > 20) else 0), k] = mats[i, k]
        boog = (a >= 8) & (a <= 22) & (np.abs(b) < 10) & mine
        for i, k in zip(*np.nonzero(boog)):
            vol[i, 176:197, k] = mats[i, k]
            if a[i, k] >= 19:
                for y in range(197, 227):
                    dr = math.hypot(y + .5 - 214, b[i, k])
                    if dr <= 10.5:
                        vol[i, y, k] = mats[i, k]
                        if a[i, k] > 21 and 7.0 < dr <= 9.2:
                            vol[i, y, k] = AIR

    def poorten(self, vol, X, Z, Hf, half, mine):
        for n in (1, 2, 3, 4):
            m, a = PL.poort_gang(n, X, Z)
            m &= mine
            if not m.any():
                continue
            hoog = V.RINGEN[n - 1][4]
            for i, k in zip(*np.nonzero(m)):
                f = int(Hf[i, k]) + (1 if half[i, k] else 0)
                top = (int(Hf[i, k]) if n < 4 else 150) + hoog
                vol[i, f:top, k] = AIR

    def lekcheck(self, vol, tx, tz):
        vl = vol == WATER
        if not vl.any():
            return
        lucht = vol == AIR
        lucht[:, 0, :] = False
        bur = np.zeros(vol.shape, bool)
        bur[1:] |= lucht[:-1]
        bur[:-1] |= lucht[1:]
        bur[:, :, 1:] |= lucht[:, :, :-1]
        bur[:, :, :-1] |= lucht[:, :, 1:]
        bur[:, 1:] |= lucht[:, :-1]
        lek = vl & bur
        lek[:HALO], lek[-HALO:], lek[:, :, :HALO], lek[:, :, -HALO:] = False, False, False, False
        if lek.any():
            xs, ys, zs = np.nonzero(lek)
            self.lek.append((tx, tz, int(lek.sum()), int(xs[0] + tx * T - HALO), int(ys[0]), int(zs[0] + tz * T - HALO)))

    # -------------------------------------------------------------- materials after hollowing
    def kleur(self, vol):
        c = self.ctx
        X, Z, Hf, kl, ring, mine, idk = c["X"], c["Z"], c["Hf"], c["kl"], c["ring"], c["mine"], c["idk"]
        mk = (vol == ROTS) | (vol == PLAAT)
        xs, ys, zs = np.nonzero(mk)
        if not len(xs):
            return vol
        gx, gz = np.floor(X[xs, zs]).astype(np.int64), np.floor(Z[xs, zs]).astype(np.int64)
        k_ = kl[xs, zs]
        rg = np.clip(ring[xs, zs], 1, 5)
        hf = Hf[xs, zs]
        diep = np.where(k_ == KL["sloot"], hf - 3 - ys, hf - 1 - ys)
        is_plaat = vol[xs, ys, zs] == PLAAT
        h = hash3c(gx, ys, gz, 71)
        hc = hash3(gx, gx * 0, gz, 72)               # one pick per column for the top
        uit = np.zeros(len(xs), np.uint16)
        # deep: the ring's rock
        for n in range(1, 6):
            m = rg == n
            if m.any():
                uit[m] = kies(ONDER[n], h[m])
        # the dirt under grass / fields / village floors / ditches
        aarde = np.isin(k_, [KL["gras"], KL["dorp"], KL["akker"], KL["sloot"]]) & (diep >= 1) & (diep <= 3)
        uit[aarde] = P.id("dirt")
        top = (diep <= 0) | is_plaat
        for kk, pal in OPP.items():
            m = top & (k_ == kk)
            if not m.any() or pal is None:
                continue
            uit[m] = kies(pal, hc[m])
        # cliffs of the Kammen / the coast / the rock head: their own rock all the way down
        for kk in (KL["kam"], KL["kust"], KL["rots"]):
            m = (k_ == kk) & ~top
            if m.any():
                uit[m] = kies(OPP[kk], h[m])
        # fields: furrow stripes along the field
        m = top & (k_ == KL["akker"])
        if m.any():
            hoek = np.array([self.akker_hoek.get(int(q), 0) for q in idk[xs[m], zs[m]]], float)
            t = np.radians(hoek)
            bb = -(gx[m] + .5) * np.sin(t) + -(gz[m] + .5) * np.cos(t)
            uit[m] = np.where(np.floor(bb / 2) % 2 == 0, P.id("dirt"), P.id("coarse_dirt"))
        # the bowl: bands of smooth stone and polished andesite, the thin grey layer on the bottom
        m = top & (k_ == KL["kom"])
        if m.any():
            yy = ys[m]
            uit[m] = np.where(yy < 74, np.where(hc[m] < .7, P.id("light_gray_concrete"), P.id("gray_concrete")),
                              np.where((yy // 5) % 2 == 0, P.id("smooth_stone"), P.id("polished_andesite")))
        # gate floors: the wall's stone
        m = top & (k_ == KL["poort"])
        if m.any():
            pn = np.array([self.poort_id.get(int(q), 1) for q in idk[xs, zs]])
            for n in (1, 2, 3, 4):
                mm = m & (pn == n)
                if mm.any():
                    uit[mm] = kies(V.MUUR_MAT[n], hc[mm])
        uit[is_plaat] = np.array([slab_van(int(i)) for i in uit[is_plaat]], np.uint16) if is_plaat.any() else uit[is_plaat]
        vol[xs, ys, zs] = uit
        return vol


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--alleen", default="")
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--uit", default=TEGELS)
    a = ap.parse_args()
    t0 = time.time()
    M = Maak()
    p = M.plan
    lijst = []
    for tx in range(BA.TX0, BA.TX1 + 1):
        for tz in range(BA.TZ0, BA.TZ1 + 1):
            i0, j0 = tx * T - M.X0, tz * T - M.Z0
            if p["mine"][max(i0, 0):i0 + T, max(j0, 0):j0 + T].any():
                lijst.append((tx, tz))
    if a.alleen:
        want = {tuple(int(v) for v in q.split(",")) for q in a.alleen.split(";") if q}
        lijst = [t for t in lijst if t in want]
    print(f"maak11: {len(lijst)} tiles", flush=True)
    import nbtsnel
    import verbind as VB
    geschreven = []
    for n, (tx, tz) in enumerate(lijst):
        res = M.tegel(tx, tz)
        if res is None:
            continue
        vol, orig, eigen = res
        vol = hol(vol)
        vol = M.kleur(vol)
        # columns that are not ours: exactly the committed blocks (hollowing must not change them either)
        terug = ~eigen
        vol[np.broadcast_to(terug[:, None, :], vol.shape)] = orig[np.broadcast_to(terug[:, None, :], vol.shape)]
        vol = np.ascontiguousarray(vol[HALO:HALO + T, :, HALO:HALO + T])
        if not a.droog:
            extra = {}
            pad = os.path.join(a.uit, f"t_{tx}_{tz}.nbt")
            if os.path.exists(M.TG.pad((tx, tz))):
                oud = M.TG.dicht((tx, tz))
                for k, raw in M.TG.nbt((tx, tz)).items():
                    if vol[k] != 0 and P.lijst[vol[k]] == M.TG.pal[oud[k]]:
                        extra[k] = raw
            xs, ys, zs = np.nonzero(vol)
            ids = vol[xs, ys, zs]
            gebruikt, inv = np.unique(ids, return_inverse=True)
            palette = [VB.splits(P.lijst[i]) for i in gebruikt]
            nbtsnel.schrijf(pad, (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32),
                            inv.astype(np.int32), extra or None)
            M.TG.cache.pop((tx, tz), None)
        geschreven.append((tx, tz))
        if n % 25 == 0:
            print(f"  {n}/{len(lijst)} t_{tx}_{tz} ({time.time() - t0:.0f} s)", flush=True)
    print(f"maak11: {len(geschreven)} tiles in {time.time() - t0:.0f} s; leaks: {len(M.lek)}", flush=True)
    for l_ in M.lek[:30]:
        print("  lek", l_)
    if a.alleen and os.path.exists(LOG):
        geschreven = sorted(set(geschreven) | {tuple(int(v) for v in q.split(",")) for q in open(LOG).read().split(";") if q})
    with open(LOG, "w", encoding="utf-8") as f:
        f.write(";".join(f"{x},{z}" for x, z in geschreven))
    # the pipes' track data for plekken11 (draisine net)
    import json
    info = {lg.id: dict(naam=lg.naam, rail=lg.railcellen[::4] + lg.railcellen[-1:], stops=lg.stops, info=lg.info) for lg in M.leidingen}
    with open(os.path.join(VR, "_cache", "z11_leidingen.json"), "w", encoding="utf-8") as f:
        json.dump(info, f)


if __name__ == "__main__":
    main()
