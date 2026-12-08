"""Zone 11 land3: the city of Grauwhoven on the 288 plots (BOUWPLAN11 2.3, RENDERS ring3_hoofdstad).

Grey houses of 3-5 storeys in a row along every ring street (the fronts look outward onto their own ring street, the backs rise over
the street of the next terrace), each in its FREED colour (coloured concrete: tint11 makes it grey until the viewer frees ring III),
stone ground floors, dark windows (a black pane in front of grey concrete), iron doors (fake doors are iron: the houses are closed),
two-tier mansard roofs of roof stairs (tint11: dak), a chimney now and then, an alley here and there (the grey alleys of the
Kinderbriefjes and the hoekjes). FPS (BOUWPLAN11 9.1): plain boxes, the detail only on the street faces at eye level; nothing on
the roofs but the roof.
"""
import math

import numpy as np
from scipy.ndimage import label, distance_transform_edt as edt, binary_dilation

import land3_basis as LB
from land3_basis import NX, NZ, X0, Z0, Y0, KL, log

# the freed colours of the city (VERHAAL11 4.3: "de oude kleuren van de stad: rood, geel, blauw, groen")
VERF = [("red", 5), ("yellow", 5), ("blue", 4), ("lime", 3), ("white", 3), ("orange", 2), ("light_blue", 2), ("pink", 1),
        ("cyan", 1), ("green", 2), ("brown", 1)]
DAK = [("deepslate_tile", 6), ("brick", 4), ("nether_brick", 1), ("prismarine", 1), ("mossy_cobblestone", 1), ("acacia", 1),
       ("cherry", 1)]
ONDER = ["stone_bricks", "polished_andesite", "stone_bricks", "andesite"]
RAAM = "minecraft:black_stained_glass_pane[east=false,north=false,south=false,waterlogged=false,west=false]"
ACHTER_RAAM = "minecraft:gray_concrete"


def kies(lijst, h):
    w = np.cumsum([q[1] for q in lijst], dtype=float)
    return lijst[int(np.searchsorted(w / w[-1], h, side="right").clip(0, len(lijst) - 1))][0]


def hsh(*a):
    v = 2166136261
    for q in a:
        v = ((v ^ (int(q) & 0xFFFFFFFF)) * 16777619) & 0xFFFFFFFF
    return v / 4294967296.0


def buis_masker(B):
    """the columns of the Vadsleidingen (pipe, collar, trestles, deck, rail) + 3 around: no house there."""
    W = B.W
    pij = np.array([any(q in s for q in ("leiding", "gray_concrete", "rail[", "iron_bars", "type=top")) for s in W.pal], bool)
    m = np.zeros((NX, NZ), bool)
    for i0 in range(0, NX, 64):
        m[i0:i0 + 64] = pij[W.v[i0:i0 + 64]].any(axis=1)
    m &= B.kl != KL["muur"]
    for (lid, naam, pts, soort) in LB.L.leidingen():
        import plan11 as PL
        d, _ = PL.lijn_afstand(B.X, B.Z, pts)
        m |= d < LB.L.LEIDING_R + 1.5
    return binary_dilation(m, iterations=3)


def percelen(B):
    """[(cells I, K (window), terrace floor y, id)] of the city plots of ring III (connected plot cells)."""
    m = (B.kl == KL["perceel"]) & B.M
    lab, n = label(m)
    uit = []
    import json
    import os
    lj = json.load(open(os.path.join(LB.ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land.json"),
                        encoding="utf-8"))
    rollen = {}
    for e in lj["percelen"]["land3"]:
        if e.get("vorm") == "cellen":
            i, k = e["cx"] - X0, e["cz"] - Z0
            if 0 <= i < NX and 0 <= k < NZ and lab[i, k]:
                rollen[int(lab[i, k])] = e
    idx = np.argsort(lab.ravel(), kind="stable")
    st = np.searchsorted(lab.ravel()[idx], np.arange(n + 2))
    for q in range(1, n + 1):
        cel = idx[st[q]:st[q + 1]]
        I, K = np.unravel_index(cel, lab.shape)
        if len(I) < 20:
            continue
        y = int(np.median(np.floor(B.Hn[I, K])))
        e = rollen.get(q, {})
        uit.append(dict(I=I, K=K, y=y, id=e.get("id", f"stad_{q}"), rol=e.get("rol"), lab=q))
    return uit, lab


class Huizen:
    def __init__(self, B):
        self.B = B
        self.lab = np.zeros((NX, NZ), np.int32)       # house id per column
        self.huizen = []                              # dicts
        W = B.W
        self.ids = {}

    def id(self, s):
        i = self.ids.get(s)
        if i is None:
            i = self.ids[s] = self.B.W.id(s)
        return i

    def zetv(self, I, Y, K, s):
        """vectorised set (window indices I, K; world Y)."""
        W = self.B.W
        I, Y, K = np.asarray(I), np.asarray(Y), np.asarray(K)
        j = Y - Y0
        ok = (j >= 0) & (j < W.s[1])
        W.v[I[ok], j[ok], K[ok]] = self.id(s) if isinstance(s, str) else s
        W._raak[0][I[ok], j[ok], K[ok]] = True

    # ---------------------------------------------------------------- splitting the plots
    def verdeel(self, perceel, vrij):
        """split a plot into houses along the arc: widths 8-12 (sometimes a 2-wide alley). -> [(I, K)]"""
        B = self.B
        I, K = perceel["I"], perceel["K"]
        ok = ~vrij[I, K] & (np.abs(B.Hn[I, K] - perceel["y"]) < .3)
        I, K = I[ok], K[ok]
        if len(I) < 24:
            return []
        r = B.r[I, K]
        th = np.radians(B.th[I, K])
        rm = float(np.median(r))
        # arc coordinate (handle the 0/360 wrap)
        t0 = float(np.radians(np.median(B.th[I, K])))
        dth = (th - t0 + np.pi) % (2 * np.pi) - np.pi
        s = dth * rm
        s0, s1 = s.min(), s.max()
        uit = []
        a = s0
        q = 0
        while a < s1 - 4:
            h = hsh(perceel["lab"], q, 7)
            w = 8 + int(h * 5)
            b = min(a + w, s1 + 1)
            if s1 - b < 6:
                b = s1 + 1
            sel = (s >= a) & (s < b)
            if sel.sum() >= 24:
                uit.append((I[sel], K[sel]))
            gap = 2 if hsh(perceel["lab"], q, 11) < .16 and b < s1 - 10 else 0
            a = b + gap
            q += 1
        return uit

    # ---------------------------------------------------------------- one house
    def huis(self, I, K, y0, seed, stijl=None):
        B = self.B
        n = len(self.huizen) + 1
        self.lab[I, K] = n
        h = hsh(seed, 1)
        verd = stijl.get("verd") if stijl and stijl.get("verd") else 3 + int(h * 3)          # 3..5 storeys
        kleur = stijl.get("kleur") if stijl and stijl.get("kleur") else kies(VERF, hsh(seed, 2))
        dak = stijl.get("dak") if stijl and stijl.get("dak") else kies(DAK, hsh(seed, 3))
        plat = bool(stijl and stijl.get("plat"))
        top = y0 + 4 * verd + (stijl.get("extra", 0) if stijl else 0)
        self.huizen.append(dict(n=n, I=I, K=K, y0=y0, top=top, kleur=kleur, dak=dak, plat=plat, seed=seed, stijl=stijl or {}))
        return self.huizen[-1]

    def teken(self, hs):
        """draw every house (after all houses are known: the faces depend on the neighbours)."""
        B = self.B
        lab = self.lab
        for H in hs:
            self.teken_huis(H, lab)

    def teken_huis(self, H, lab):
        B = self.B
        I, K, y0, top, n = H["I"], H["K"], H["y0"], H["top"], H["n"]
        seed = H["seed"]
        stijl = H["stijl"]
        muur = f"minecraft:{H['kleur']}_concrete"
        onder = stijl.get("onder") or ONDER[int(hsh(seed, 4) * len(ONDER))]
        # body: everything solid from below the floor to the top (the hollowing makes it a skin)
        ys = np.arange(y0 - 1, top)
        for y in ys:
            self.zetv(I, np.full(len(I), y), K, onder if y < y0 + 4 else muur)
        # the band over the ground floor and the cornice
        self.zetv(I, np.full(len(I), y0 + 4), K, "minecraft:stone_bricks")
        self.zetv(I, np.full(len(I), top - 1), K, "minecraft:polished_andesite")
        eigen = set(zip(I.tolist(), K.tolist()))
        # faces: exposed sides (the neighbour is no house of the row)
        for (i, k) in eigen:
            bloot = []
            for f, (dx, dz) in LB.DIR.items():
                a, c = i + dx, k + dz
                if not (0 <= a < NX and 0 <= c < NZ) or lab[a, c] == 0:
                    bloot.append(f)
            if not bloot or len(bloot) > 1:
                continue
            f = bloot[0]
            dx, dz = LB.DIR[f]
            x, z = i + X0, k + Z0
            langs = z if f in ("east", "west") else x
            straat = B.Hn[i + dx, k + dz] if (0 <= i + dx < NX and 0 <= k + dz < NZ) else y0
            vrij_y = math.floor(straat) + 1                     # windows only above the ground outside (+1)
            for y in range(y0, top - 1):
                s = (y - y0) // 4
                yy = (y - y0) % 4
                if y < vrij_y:
                    continue
                raam = (langs % 3 == 1) and yy in (1, 2) and s < (top - y0) // 4
                if s == 0 and f == H.get("voor"):
                    pass
                if raam:
                    self.zetv([i], [y], [k], RAAM)
                    a, c = i - dx, k - dz
                    if (a, c) in eigen:
                        self.zetv([a], [y], [c], ACHTER_RAAM)
        # the front door(s): on the outward face, ground floor, one per house in the middle of the front
        self.deur(H, eigen, lab)
        # the roof
        if H["plat"]:
            self.plat_dak(H, eigen)
        else:
            self.mansarde(H, eigen)

    def voorkant(self, H, eigen, lab, buiten=True):
        """cells of the house's outward face that look onto a street at the house's own floor level: [(i, k, facing)]."""
        B = self.B
        uit = []
        for (i, k) in eigen:
            for f, (dx, dz) in LB.DIR.items():
                a, c = i + dx, k + dz
                if not (0 <= a < NX and 0 <= c < NZ) or lab[a, c] != 0:
                    continue
                if abs(B.Hn[a, c] - H["y0"]) > .6:
                    continue
                # outward = away from the Schaal
                rx, rz = B.X[i, k] - LB.V.C[0], B.Z[i, k] - LB.V.C[1]
                if buiten and dx * rx + dz * rz <= 0:
                    continue
                uit.append((i, k, f))
        return uit

    def deur(self, H, eigen, lab):
        voor = self.voorkant(H, eigen, lab)
        if not voor:
            voor = self.voorkant(H, eigen, lab, buiten=False)
        if not voor:
            return
        voor.sort(key=lambda q: (q[0], q[1]))
        i, k, f = voor[len(voor) // 2]
        y0 = H["y0"]
        H["deur"] = (i + X0, y0, k + Z0, f)
        self.zetv([i], [y0], [k], f"minecraft:iron_door[facing={f},half=lower,hinge=left,open=false,powered=false]")
        self.zetv([i], [y0 + 1], [k], f"minecraft:iron_door[facing={f},half=upper,hinge=left,open=false,powered=false]")
        self.zetv([i], [y0 + 2], [k], "minecraft:stone_bricks")
        # shop window next to the door on some houses
        if hsh(H["seed"], 9) < .5:
            for (a, c, g) in voor:
                if g == f and abs(a - i) + abs(c - k) in (2, 3):
                    self.zetv([a], [y0 + 1], [c], RAAM)
                    dx, dz = LB.DIR[g]
                    if (a - dx, c - dz) in eigen:
                        self.zetv([a - dx], [y0 + 1], [c - dz], ACHTER_RAAM)

    def mansarde(self, H, eigen):
        I, K, top = H["I"], H["K"], H["top"]
        mat = H["dak"]
        i0, k0 = I.min() - 1, K.min() - 1
        g = np.zeros((I.max() - i0 + 2, K.max() - k0 + 2), bool)
        g[I - i0, K - k0] = True
        d = edt(g)
        dd = d[I - i0, K - k0]

        def trap(i, k, y):
            # facing: toward the inside (the high side), = the neighbour with the larger distance
            best, f = -1, "north"
            for ff, (dx, dz) in LB.DIR.items():
                a, c = i - i0 + dx, k - k0 + dz
                v = d[a, c] if 0 <= a < d.shape[0] and 0 <= c < d.shape[1] else 0
                if v > best:
                    best, f = v, ff
            self.zetv([i], [y], [k], f"minecraft:{mat}_stairs[facing={f},half=bottom,shape=straight,waterlogged=false]")

        for (i, k, q) in zip(I, K, dd):
            if q < 1.5:
                trap(i, k, top)
            else:
                self.zetv([i], [top], [k], f"minecraft:{mat}_slab[type=double,waterlogged=false]")
                if q < 2.5:
                    trap(i, k, top + 1)
                else:
                    self.zetv([i], [top + 1], [k], f"minecraft:{mat}_slab[type=bottom,waterlogged=false]")
        # a chimney
        if hsh(H["seed"], 12) < .6:
            j = int(np.argmax(dd + hsh(H["seed"], 13)))
            i, k = I[j], K[j]
            for y in range(top, top + 4):
                self.zetv([i], [y], [k], "minecraft:stone_bricks")
            self.zetv([i], [top + 4], [k], "minecraft:stone_brick_slab[type=bottom,waterlogged=false]")

    def plat_dak(self, H, eigen):
        """a flat walkable roof (smooth stone) with a low parapet wall round its exposed edge (the roof route of Krabbel)."""
        I, K, top = H["I"], H["K"], H["top"]
        self.zetv(I, np.full(len(I), top - 1), K, "minecraft:smooth_stone")
        rand = H["stijl"].get("rand", True)
        if not rand:
            return
        for (i, k) in eigen:
            for f, (dx, dz) in LB.DIR.items():
                a, c = i + dx, k + dz
                if (a, c) in eigen:
                    continue
                if 0 <= a < NX and 0 <= c < NZ and self.lab[a, c] and self.huizen[self.lab[a, c] - 1]["plat"]:
                    continue
                self.zetv([i], [top], [k], "minecraft:stone_brick_wall")
                break
