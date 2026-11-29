"""Het Piep Paradijs: everything that stands on the ground plan (path slabs, bridges, houses, waterfalls, trees, plants), drawn once
per run into pp_vol.Vol and pasted per tile by maak_vl (plak). Run via maak_vl.py; `python pp_bouw.py` only builds + counts.
"""
import math
import os
import sys
import time

import numpy as np
from scipy import ndimage

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import pp_huizen as H  # noqa: E402
import pp_indeling as I  # noqa: E402
import pp_licht as LI  # noqa: E402
import pp_plan as PP  # noqa: E402
from pp_plan import B, KIND  # noqa: E402
from pp_vol import Vol, Y0, rng  # noqa: E402
import zeenaad as ZN  # noqa: E402

M, G = "minecraft:", "guhs:"
PETAL = M + "pink_petals[facing=north,flower_amount=4]"
WILD = M + "wildflowers[facing=north,flower_amount=4]"
VELD_BLOEM = {"roze": [PETAL, G + "roze_guhbloem", PETAL, M + "pink_tulip"],
              "wit": [M + "oxeye_daisy", M + "white_tulip", M + "azure_bluet", M + "lily_of_the_valley"],
              "blauw": [M + "cornflower", M + "blue_orchid", G + "zingbloemetje_blauw", M + "cornflower"],
              "geel": [WILD, M + "dandelion", WILD, G + "zingbloemetje_geel"], "lila": [M + "allium", M + "lilac", M + "allium", M + "allium"],
              "oranje": [M + "orange_tulip", M + "torchflower", M + "orange_tulip", M + "orange_tulip"]}


# ------------------------------------------------------------------------------------------------ paths: slabs + bridges
def paden(V):
    D = V.D
    pad2, soortp, brug, top = D["pad2"], D["soortp"], D["brug"], D["top"]
    bov = D["bov"]
    pl_ = {B["p1"]: H.pb("vanille"), B["p2"]: H.pb("perzik"), B["p3"]: H.pb("wolkje"), B["pr"]: H.pb("roze"), B["pg"]: H.pb("vanille")}
    I_, K_ = np.nonzero((pad2 >= 0) & ~brug)
    for i, k in zip(I_, K_):
        p = int(pad2[i, k])
        if not p % 2:
            continue
        x, z, y = i + PP.X0, k + PP.Z0, p // 2
        st = H.plaat(pl_[int(bov[i, k])]) if int(bov[i, k]) in pl_ else H.plaat(M + "mud_brick_slab")
        V.zet(x, y, z, st)
        if bov[i, k] == B["pad"]:
            V.zet(x, y - 1, z, M + "coarse_dirt")
    PL_ = M + "cherry_planks"
    I_, K_ = np.nonzero(brug)
    for i, k in zip(I_, K_):
        p = int(pad2[i, k])
        x, z = i + PP.X0, k + PP.Z0
        land = D["wl"][i, k] < 0
        if p % 2:
            V.zet(x, p // 2, z, H.plaat(M + "cherry_slab"))
            if land and top[i, k] < p // 2 - 1:
                V.zet(x, p // 2 - 1, z, PL_)
            elif land:
                V.zet(x, p // 2 - 1, z, PL_)
        else:
            V.zet(x, p // 2 - 1, z, PL_ if land else H.plaat(M + "cherry_slab", "top"))
    # railings: cells next to a bridge cell, over water, not path
    rand = ndimage.binary_dilation(brug, np.ones((3, 3))) & (pad2 < 0) & (D["wl"] >= 0)
    I_, K_ = np.nonzero(rand)
    for i, k in zip(I_, K_):
        ps = [int(pad2[i + a, k + b]) for a in (-1, 0, 1) for b in (-1, 0, 1) if brug[i + a, k + b]]
        p = max(ps)
        y = (p + 1) // 2 - 1
        x, z = i + PP.X0, k + PP.Z0
        V.zet(x, y, z, PL_)
        V.zet(x, y + 1, z, M + "cherry_fence")
        if (x * 3 + z * 5) % 17 == 0:
            V.zet(x, y + 2, z, G + "lampion_roze[hanging=false]")
    # piers under the long bridges
    hout = (soortp == KIND["hout"]) & brug & (D["wl"] >= 0)
    I_, K_ = np.nonzero(rand)
    for i, k in zip(I_, K_):
        x, z = i + PP.X0, k + PP.Z0
        if hout[max(i - 1, 0):i + 2, max(k - 1, 0):k + 2].any() and ((x - 3) % 7 == 0 if abs(z - (I.CZ + 18)) < 14 else (z + 2) % 7 == 0):
            for y in range(int(top[i, k]) + 1, 70):
                if V.get(x, y, z) in ("water", "minecraft:air"):
                    V.zet(x, y, z, M + "stripped_cherry_log[axis=y]")
                else:
                    break


# ------------------------------------------------------------------------------------------------ waterfalls + cascades
def watervallen(V):
    D = V.D
    for naam, *_ in I.WATERVALLEN:
        fx, fz, ux, uz, bw = PP._waterval_geo(naam)
        tx, tz = -uz, ux
        R = rng(fx, fz, 4)
        lijnen = {}
        for b in np.arange(-bw, bw + 0.01, 0.5):
            vorig = None
            rij = []
            for a in np.arange(-1.5, 48.0, 0.5):
                q = (round(fx + ux * a + tx * b), round(fz + uz * a + tz * b))
                if q != vorig:
                    rij.append(q)
                    vorig = q
            lijnen[b] = rij
        cellen = {}
        for b, rij in lijnen.items():
            rafel = abs(b) / bw > 0.75
            for j in range(len(rij) - 1):
                (x0, z0), (x1, z1) = rij[j], rij[j + 1]
                h0 = int(max(D["top"][x0 - PP.X0, z0 - PP.Z0], D["wl"][x0 - PP.X0, z0 - PP.Z0]))
                h1 = int(max(D["top"][x1 - PP.X0, z1 - PP.Z0], D["wl"][x1 - PP.X0, z1 - PP.Z0]))
                if h0 > 196 or (j > 8 and abs(h1 - h0) < 0 and h0 > 190):
                    break
                if h1 - h0 < 2 and h0 < 75:
                    continue
                if rafel and R.rand() < 0.3 and h1 - h0 < 4:
                    continue
                hi = max(h0 + 1, h1 + (1 if h1 - h0 > 3 else 0))
                for y in range(h0 + 1, hi + 1):
                    cellen[(x0, y, z0)] = True
        for (x, y, z) in cellen:
            voet = y <= 75
            V.zet(x, y, z, f"{G}pp_waterval[voet={'true' if voet else 'false'}]")
        # foam stones + moss round the foot
        for k in range(int(bw * 3)):
            a = R.rand() * 6.28
            x, z = round(fx - ux * 2 + math.cos(a) * (bw + 4)), round(fz - uz * 2 + math.sin(a) * (bw + 4))
            if D["wl"][x - PP.X0, z - PP.Z0] >= 0 and not D["wand"][x - PP.X0, z - PP.Z0]:
                V.zet(x, int(D["wl"][x - PP.X0, z - PP.Z0]), z, M + ["mossy_cobblestone", "moss_block", "calcite"][k % 3])
    wl = D["wl"].astype(np.int32)
    buur = ndimage.maximum_filter(wl, footprint=np.array([[0, 1, 0], [1, 1, 1], [0, 1, 0]]))
    I_, K_ = np.nonzero((wl >= 0) & (buur > wl))
    for i, k in zip(I_, K_):
        for y in range(int(wl[i, k]) + 1, int(buur[i, k]) + 1):
            V.zet(i + PP.X0, y, k + PP.Z0, M + "water[level=8]", keep=True)


# ------------------------------------------------------------------------------------------------ trees
def bomen(V):
    D = V.D
    stap = 7
    n = [0, 0, 0]
    top, wl, pad2, bov, wand, rr, ri = (D[q] for q in ("top", "wl", "pad2", "bov", "wand", "rr", "ri"))
    padnabij = ndimage.binary_dilation(pad2 >= 0, iterations=2)
    nat = ndimage.binary_dilation(wl >= 0, iterations=2)
    veld = ndimage.binary_dilation(D["veld"] >= 0, iterations=3)

    def bij(dx, dz, naam, f=1.0):
        wx, wz, wr = I.WIJKEN[naam]
        return math.hypot(dx - wx, dz - wz) < wr * f
    for gx in range(PP.X0 + 6, PP.X1 - 8, stap):
        for gz in range(PP.Z0 + 6, PP.Z1 - 8, stap):
            R = rng(gx, gz, 77)
            x, z = gx + R.randint(0, stap), gz + R.randint(0, stap)
            k1, k2, k3 = R.rand(), R.rand(), R.rand()
            i, k = x - PP.X0, z - PP.Z0
            if not (5 < i < PP.NX - 6 and 5 < k < PP.NZ - 6) or not D["mag"][i, k] or wl[i, k] >= 0:
                continue
            dx, dz = x - I.CX, z - I.CZ
            din = float(rr[i, k] - ri[i, k])
            y = int(top[i, k]) + 1
            if wand[i, k]:
                if din > 118 or k1 < 0.22 + max(din - 45, 0) * 0.0095 or D["bijpas"][i, k] < 9:
                    continue
                buurt = top[i - 1:i + 2, k - 1:k + 2]
                if buurt.max() - buurt.min() > 1 or bov[i, k] == B["plan"]:
                    continue
                s = "kers" if k2 < 0.45 else "bloesem" if k2 < 0.65 else "azalea" if k2 < 0.78 else "eik" if k2 < 0.92 else "berk"
                H.boom(V, x, z, s, y, 3 + R.randint(0, 3), 2.2 + k3 * 1.3, n[0])
                n[0] += 1
                continue
            if bov[i, k] not in (B["gras"], B["mos"]) or padnabij[i, k] or nat[i, k] or veld[i, k] or V.vrij[i, k]:
                continue
            if V.V[i - 1:i + 2, y - Y0:y - Y0 + 4, k - 1:k + 2].any():
                continue
            if rr[i, k] < 84 or din > -9:
                if din > -9 and din <= 0 and k1 < 0.25 and D["bijpas"][i, k] > 8:
                    H.boom(V, x, z, "azalea" if k2 < 0.5 else "kers", y, 5 + R.randint(0, 2), 2.0 + k3, n[1])     # (crowns above head height: no nook to get stuck in)
                continue
            if bij(dx, dz, "boomgaard"):
                if k1 < 0.85:
                    s = "kers" if k2 < 0.42 else "bloesem" if k2 < 0.72 else "appel"
                    H.boom(V, x, z, s, y, 4 + int(k3 * 2), 2.6 + k3 * 0.9, n[1])
                    n[1] += 1
                continue
            if bij(dx, dz, "paddenstoelen"):
                if k1 < 0.55:
                    r = 3.2 + k2 * 4
                    H.reuzenpaddenstoel(V, x, z, 5 + int(k2 * 9), r, ["roze", "lichtroze", "lila", "blauw"][int(k3 * 4) % 4], n[2], y)
                    n[2] += 1
                elif k1 < 0.8:
                    H.boom(V, x, z, "kers" if k2 < 0.6 else "berk", y, 4 + int(k3 * 3), 2.4 + k3, n[1])
                continue
            if bij(dx, dz, "bloemenvelden", 1.0) or bij(dx, dz, "wolkenweide", 0.75) or bij(dx, dz, "bubbelstrandje", 1.3):
                if k1 > 0.03:
                    continue
            rand_ = din > -42
            kans = 0.72 if rand_ else 0.20 if (bij(dx, dz, "muisjesheuvels") or bij(dx, dz, "theewijkje", 1.2)) else 0.25
            if k1 >= kans:
                continue
            if rand_:
                s = "kers" if k2 < 0.42 else "bloesem" if k2 < 0.62 else "azalea" if k2 < 0.76 else "eik" if k2 < 0.92 else "berk"
            else:
                s = "kers" if k2 < 0.50 else "bloesem" if k2 < 0.78 else "azalea" if k2 < 0.92 else "eik"
            groot = k3 > 0.8
            H.boom(V, x, z, s, y, (6 if groot else 4) + R.randint(0, 2), (3.5 if groot else 2.4) + k3 * 0.9, n[1])
            n[1] += 1
    return n


# ------------------------------------------------------------------------------------------------ flowers, grass, petals, water plants
def planten(V):
    D = V.D
    top, wl, pad2, bov, wand = (D[q].astype(np.int32) for q in ("top", "wl", "pad2", "bov", "wand"))
    XX, ZZ = V.XX.astype(np.float64), V.ZZ.astype(np.float64)
    h, h2 = ZN.hash01(XX, ZZ, 931), ZN.hash01(XX, ZZ, 932)
    h3 = ZN.hash01(XX, ZZ, 933)
    I_, K_ = np.meshgrid(np.arange(PP.NX), np.arange(PP.NZ), indexing="ij")
    yi = np.clip(top + 1 - Y0, 0, V.V.shape[1] - 3)
    op_plan = (V.V[I_, yi - 1, K_] == 0) | (V.V[I_, yi - 1, K_] == V.id(M + "grass_block[snowy=false]"))
    vrij = (V.V[I_, yi, K_] == 0)
    vrij2 = vrij & (V.V[I_, yi + 1, K_] == 0)
    grond = D["mag"] & (wl < 0) & (pad2 < 0) & op_plan & vrij & np.isin(bov, [B["gras"], B["mos"], B["veld"]])
    ri_, rr = D["ri"], D["rr"]
    grond &= rr < ri_ + 128

    def zet(m, s, dy=0):
        V.V[I_[m], yi[m] + dy, K_[m]] = V.id(s)
    # the flower fields
    veld = D["veld"]
    for vi, v in enumerate(I.VELDEN):
        sb = VELD_BLOEM[v[5]]
        k3 = (h2 * 4).astype(int).clip(0, 3)
        for q in range(4):
            m = grond & (veld == vi) & (h < 0.97) & (k3 == q) & (wand == 0)
            if sb[q] in (M + "peony", M + "lilac"):
                m &= vrij2
                zet(m, sb[q] + "[half=lower]")
                zet(m, sb[q] + "[half=upper]", 1)
            else:
                zet(m, sb[q])
    grond &= veld < 0
    binnen = grond & (wand == 0)
    # under / near blossom trees: pink petals on the ground (where there is a leaf above)
    blad_ids = [i for i, s in enumerate(V.pal) if "cherry_leaves" in s or "guhbloesem_leaves" in s]
    blad = np.isin(V.V, blad_ids).any(axis=1)
    rond = ndimage.binary_dilation(blad, iterations=2)
    weide = np.hypot(XX - I.P(*I.WEIDE)[0], ZZ - I.P(*I.WEIDE)[1]) < 50
    vlek = ZN.ruis2(XX, ZZ, 13, 934)
    kl4 = ["north", "east", "south", "west"]
    bloem = [M + "pink_tulip", M + "allium", M + "cornflower", M + "oxeye_daisy", M + "azure_bluet", M + "lily_of_the_valley",
             M + "white_tulip", G + "roze_guhbloem", G + "zingbloemetje_roze", G + "zingbloemetje_blauw"]
    for q in range(4):
        for amt in (2, 3, 4):
            m = binnen & rond & (h < 0.62) & ((h2 * 4).astype(int) == q) & ((h3 * 3).astype(int) + 2 == amt)
            zet(m, f"{M}pink_petals[facing={kl4[q]},flower_amount={amt}]")
    rest = binnen & ~(rond & (h < 0.62))
    m = rest & ~rond & (vlek > 0.66) & (h < 0.5)                       # petal drifts in the open
    for q in range(4):
        zet(m & ((h2 * 4).astype(int) == q), f"{M}pink_petals[facing={kl4[q]},flower_amount={2 + q % 3}]")
    rest &= ~m
    m = rest & (h >= 0.50) & (h < 0.56 + 0.05 * weide)
    for q in range(10):
        zet(m & ((h2 * 10).astype(int) == q), bloem[q])
    zet(rest & (h >= 0.62) & (h < 0.68), M + "short_grass")
    zet(rest & (h >= 0.68) & (h < 0.70), G + "weide_roze_gras" if False else M + "short_grass")
    m = rest & (h >= 0.70) & (h < 0.703) & vrij2
    zet(m, M + "tall_grass[half=lower]")
    zet(m, M + "tall_grass[half=upper]", 1)
    m = rest & weide & (h >= 0.71) & (h < 0.80)
    zet(m, G + "zingbloemetje_geel")
    m = rest & (h >= 0.703) & (h < 0.706) & vrij2
    zet(m, M + "peony[half=lower]")
    zet(m, M + "peony[half=upper]", 1)
    # the ledges
    rg = grond & (wand == 1)
    zet(rg & (h < 0.22), M + "short_grass")
    m = rg & (h >= 0.22) & (h < 0.30)
    for q in range(10):
        zet(m & ((h2 * 10).astype(int) == q), bloem[q])
    for q in range(4):
        zet(rg & rond & (h >= 0.30) & (h < 0.55) & ((h2 * 4).astype(int) == q), f"{M}pink_petals[facing={kl4[q]},flower_amount=3]")
    # the lake: lily pads, floating petals, water lilies
    wy = np.clip(wl + 1 - Y0, 0, V.V.shape[1] - 1)
    nat = (wl == 62) & (V.V[I_, np.clip(62 - Y0, 0, None), K_] == 0) & (V.V[I_, wy, K_] == 0) & (rr < 92)
    stil = nat & (D["beekd"] > 4)
    nabij = ndimage.binary_dilation(wl < 0, iterations=9)
    f = np.where(nabij, 2.2, 0.6)

    def zetw(m, s):
        V.V[I_[m], wy[m], K_[m]] = V.id(s)
    zetw(stil & (h < 0.014 * f), M + "lily_pad")
    zetw(stil & (h >= 0.034) & (h < 0.034 + 0.012 * f), G + "drijvende_bloesemblaadjes[dichtheid=2]")
    zetw(stil & (h >= 0.07) & (h < 0.07 + 0.004 * f), G + "guh_waterlelie")
    zetw(stil & (h >= 0.09) & (h < 0.09 + 0.002 * f), G + "hartjeslelie")
    # reeds on the banks
    n4 = ndimage.binary_dilation(wl >= 0)
    m = binnen & n4 & vrij2 & (V.V[I_, yi, K_] < 2) & (h3 < 0.30) & (bov == B["gras"])
    strand = np.hypot(XX - I.P(*I.WIJKEN["bubbelstrandje"][:2])[0], ZZ - I.P(*I.WIJKEN["bubbelstrandje"][:2])[1]) < 36
    m &= ~strand
    zet(m, G + "bloesemmeertje_riet[half=lower]")
    zet(m, G + "bloesemmeertje_riet[half=upper]", 1)
    # shells on the beach
    m = D["mag"] & (wl < 0) & (pad2 < 0) & vrij & op_plan & np.isin(bov, [B["zand"], B["rzand"]]) & strand & (h < 0.018)
    zet(m, G + "schelpje")


_V = None


def volume(praat=True):
    global _V
    if _V is not None:
        return _V
    t0 = time.time()
    V = Vol()
    paden(V)
    H.plein(V)
    H.raadhuisje(V)
    H.muisjesmolen(V)
    H.theewijkje(V)
    H.theetuin(V)
    for i, (dx, dz, _) in enumerate(I.MOLENTJES):
        H.molentje(V, i, dx, dz)
    for reeks in I.STAPSTENEN:
        H.stapstenen(V, reeks)
    for i, (dx, dz) in enumerate(I.WATERLELIEHUISJES):
        H.waterleliehuisje(V, i, dx, dz)
    H.theekopjeseiland(V)
    for i in range(len(I.BUBBELKOEPELS)):
        H.bubbelkoepel(V, f"bubbelkoepel_{i + 1}", i)
    for i in range(len(I.SCHELPHUISJES)):
        H.schelphuisje(V, f"schelp_{i + 1}", i)
    H.badhuis(V)
    H.zangkom(V)
    H.kraamkamer(V)
    H.hangmatten(V)
    for pid, dx, dz in I.PICKNICK:
        H.picknick(V, pid, dx, dz)
    H.kaasnest(V)
    vaste_plekken(V)
    H.sluierval_grot(V)
    watervallen(V)
    H.wensboom(V)
    n = bomen(V)
    leven(V)
    licht = LI.plaats(V)
    planten(V)
    poi_vrij(V)
    bekleed(V)
    _V = V
    if praat:
        print(f"piep: gebouwd in {time.time() - t0:.0f} s, {int((V.V > 0).sum())} cellen, {len(V.pal)} blokken, bomen {n}, licht {dict(licht)}", flush=True)
    return V


def leven(V):
    """118: a little more on the Wolkenweide and the holiday corner: stones, stumps, cloud tufts, flower beds, a sand rim, balls."""
    D = V.D

    def vrij(x, z, r=1):
        i, k = x - PP.X0, z - PP.Z0
        if D["pad2"][i - r:i + r + 1, k - r:k + r + 1].max() >= 0 or D["wl"][i - r:i + r + 1, k - r:k + r + 1].max() >= 0:
            return False
        t = D["top"][i - r:i + r + 1, k - r:k + r + 1]
        y = PP.grond(x, z)
        return t.max() - t.min() <= 1 and V.leeg(x, y, z) and V.leeg(x, y + 1, z) and V.get(x, y - 1, z) == "terrein"
    poi = {(a[0], a[2]) for a in LI.vrije_plekken()}

    def ver(x, z):
        return all(max(abs(x - a), abs(z - b)) > 2 for a, b in poi)
    R = rng(118, 1, 1)
    wx, wz = I.P(*I.WEIDE)
    for _ in range(170):
        a, d = R.rand() * 6.283, math.sqrt(R.rand()) * 50
        x, z = round(wx + math.cos(a) * d), round(wz + math.sin(a) * d)
        if not vrij(x, z) or not ver(x, z):
            continue
        y, q = PP.grond(x, z), R.randint(6)
        if q == 0:                                        # a fluffy cloud tuft
            V.bol((x, y, z), 1.6 + R.rand() * 0.8, G + ("wolkenblok_wit" if R.rand() < 0.6 else "wolkenblok_roze"), ry=1.1, ymin=y, keep=True)
        elif q == 1:                                      # a mossy stone with petals
            V.zet(x, y, z, M + "mossy_cobblestone")
            V.zet(x + 1, PP.grond(x + 1, z), z, M + "moss_carpet", keep=True)
            if R.rand() < 0.5:
                V.zet(x, y, z + 1, M + "calcite", keep=True)
        elif q in (2, 3):                                 # a round bed of one flower
            st = [M + "oxeye_daisy", M + "azure_bluet", G + "zingbloemetje_geel", G + "zingbloemetje_blauw", M + "allium", M + "white_tulip"][R.randint(6)]
            for dx in range(-2, 3):
                for dz in range(-2, 3):
                    if math.hypot(dx, dz) < 2.4 and R.rand() < 0.75 and vrij(x + dx, z + dz, 0):
                        V.zet(x + dx, PP.grond(x + dx, z + dz), z + dz, st, keep=True)
        elif q == 4:                                      # a stump to sit on
            V.zet(x, y, z, M + "stripped_birch_log[axis=y]")
        else:                                             # tall pink grass
            V.zet(x, y, z, M + "peony[half=lower]")
            V.zet(x, y + 1, z, M + "peony[half=upper]")
    vx, vz = I.P(*I.VAKANTIE)
    for _ in range(90):
        a, d = R.rand() * 6.283, math.sqrt(R.rand()) * 22
        x, z = round(vx + math.cos(a) * d), round(vz + math.sin(a) * d)
        if not vrij(x, z) or not ver(x, z):
            continue
        y, q = PP.grond(x, z), R.randint(7)
        if q == 0:
            V.zet(x, y, z, M + "mossy_cobblestone")
            V.zet(x, y, z + 1, M + "calcite", keep=True)
        elif q == 1:                                      # a beach towel with a cushion
            if vrij(x, z + 1, 0) and PP.grond(x, z + 1) == y:
                kl = ["pink", "light_blue", "yellow", "white"][R.randint(4)]
                V.zet(x, y, z, M + f"{kl}_carpet")
                V.zet(x, y, z + 1, M + f"{kl}_carpet")
                V.zet(x, y, z - 1, G + "pluiskussen", keep=True) if PP.grond(x, z - 1) == y else None
        elif q in (2, 3):
            st = [M + "orange_tulip", G + "roze_guhbloem", M + "pink_tulip", M + "dandelion", G + "roze_hibiscus"][R.randint(5)]
            for dx in range(-1, 2):
                for dz in range(-1, 2):
                    if R.rand() < 0.8 and vrij(x + dx, z + dz, 0):
                        V.zet(x + dx, PP.grond(x + dx, z + dz), z + dz, st, keep=True)
        elif q == 4:
            V.zet(x, y, z, G + "schelpje")
        elif q == 5:
            V.zet(x, y, z, M + ["potted_pink_tulip", "potted_cornflower"][R.randint(2)])
        else:
            V.zet(x, y, z, G + "theepotje[facing=south]") if R.rand() < 0.3 else V.zet(x, y, z, M + "pink_petals[facing=north,flower_amount=4]")


def vaste_plekken(V):
    """The hives, the named fruit trees, the Plonsjesrots, welcome signs' lamps."""
    import pp_poi
    alle = pp_poi.wereld()
    for pid, (x, y, z, *_r) in alle.items():
        if pid.startswith("pp_bijenkorf_"):
            g = PP.grond(x, z - 1)
            V.zet(x, g, z - 1, M + "cherry_fence")
            V.zet(x, g + 1, z - 1, M + "bee_nest[facing=south,honey_level=5]")
            V.vrijmaak(x, z - 1, 2)
            H.bloemen_om(V, x, z - 1, 1.5, 4, 14, 60)
        elif pid.startswith("pp_fruit_"):
            g = PP.grond(x - 1, z)
            H.boom(V, x - 2, z, "appel", PP.grond(x - 2, z), 5, 3.2, 80)
            V.vrijmaak(x, z, 2)
            del g
    x, z = I.P(*I.EILANDEN["Plonsjesrots"][:2])
    for a in range(9):
        t = a * 0.7
        rx, rz = round(x + math.cos(t) * 3.4), round(z + math.sin(t) * 3.4)
        if V.D["wl"][rx - PP.X0, rz - PP.Z0] < 0:
            V.zet(rx, PP.grond(rx, rz) - 1, rz, M + ["mossy_cobblestone", "calcite", "moss_block"][a % 3])


def poi_vrij(V):
    """Keep the stand spots free: nothing with a collision in the two blocks above them."""
    import pp_poi
    for pid, (x, y, z, t, s) in pp_poi.wereld().items():
        if s == "anker":
            continue
        for dy in (0, 1):
            b = V.get(x, y + dy, z)
            if b not in ("terrein", "water", "minecraft:air") and not any(q in b for q in ("_plaat", "slab", "carpet", "petals", "picknickkleed")):
                V.zet(x, y + dy, z, "minecraft:air")


def bekleed(V):
    """The tiles are hollow inside: wherever something see-through was cut INTO the plan's ground, its solid neighbours get a real block."""
    open_ = np.array([s == "minecraft:air" or any(q in s for q in ("water", "slab", "_plaat", "stairs", "_trap", "leaves", "glas", "fence", "deur",
                                                                  "door", "carpet", "lampion", "petals", "pp_")) for s in V.pal])
    open_[0] = False
    top = V.D["top"].astype(np.int32)
    ys = np.arange(Y0, Y0 + V.V.shape[1])[None, :, None]
    onder = ys <= top[:, None, :]
    a = open_[V.V] & onder
    buur = np.zeros_like(a)
    buur[1:] |= a[:-1]
    buur[:-1] |= a[1:]
    buur[:, 1:] |= a[:, :-1]
    buur[:, :-1] |= a[:, 1:]
    buur[:, :, 1:] |= a[:, :, :-1]
    buur[:, :, :-1] |= a[:, :, 1:]
    vul = buur & onder & (V.V == 0) & (ys < top[:, None, :])
    diep = top[:, None, :] - ys
    wand = V.D["wand"][:, None, :]
    V.V[vul] = np.where((diep < 4) & ~wand, V.id(M + "dirt"), np.where(wand, V.id(M + "calcite"), V.id(M + "stone")))[vul]


VERBIND = ("_fence", "_wall", "bars", "pane", "vw_waslijn", "vlaggetjes")


def plak(tx, tz, v, extra, P):
    """Paste the Paradise into tile (tx, tz) (v [64, 320, 64] in maak_vl's palette). True when it holds connecting blocks."""
    T = 64
    x0, z0 = tx * T, tz * T
    if x0 >= PP.X1 or x0 + T <= PP.X0 or z0 >= PP.Z1 or z0 + T <= PP.Z0:
        return False
    V = volume()
    a0, a1 = max(x0, PP.X0), min(x0 + T, PP.X1)
    b0, b1 = max(z0, PP.Z0), min(z0 + T, PP.Z1)
    st = V.V[a0 - PP.X0:a1 - PP.X0, :, b0 - PP.Z0:b1 - PP.Z0]
    if not st.any():
        return False
    gebruikt = np.unique(st)
    lut = np.zeros(len(V.pal), np.uint16)
    verbindt = False
    for g in gebruikt:
        if g == 0:
            continue
        s = V.pal[g]
        lut[g] = 0 if s == "minecraft:air" else P(s)
        verbindt |= any(w in s for w in VERBIND)
    doel = v[a0 - x0:a1 - x0, Y0:Y0 + st.shape[1], b0 - z0:b1 - z0]
    m = st > 0
    doel[m] = lut[st[m]]
    return verbindt


def tegels():
    """Every tile the Paradise can change."""
    D = PP.plan()
    uit = []
    for tx in range(PP.X0 // 64, (PP.X1 - 1) // 64 + 1):
        for tz in range(PP.Z0 // 64, (PP.Z1 - 1) // 64 + 1):
            i0, i1 = max(tx * 64 - PP.X0, 0), max(min(tx * 64 + 64 - PP.X0, PP.NX), 0)
            k0, k1 = max(tz * 64 - PP.Z0, 0), max(min(tz * 64 + 64 - PP.Z0, PP.NZ), 0)
            if D["mag"][i0:i1, k0:k1].any():
                uit.append((tx, tz))
    return uit


if __name__ == "__main__":
    volume()
    print(len(tegels()), "tegels")
