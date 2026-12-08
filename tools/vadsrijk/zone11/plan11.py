"""Zone 11 Het Keizerrijk: the land plan as columns (pure numpy) over plan10's window (x 4480..6975, z -4160..-2049).

python tools/vadsrijk/zone11/plan11.py [--beeld]   -> tools/vadsrijk/_cache/z11_plan.npz (+ _cache/z11_plan.png)

Starts from zone 10's land plan (z10_plan.npz: soort 2 = the Keizerrijk ground outline, its heights) and finishes it:
  * mine   = the columns zone 11 writes: plan10 soort 2 minus the columns zone 10's slices built on later (bescherm11: hall 7's square)
  * ring   = 0 (not mine) / 1..4 land I..IV / 5 Burcht + Schaal (vorm11.ring_van)
  * H      = the floor height (first air, in half blocks: x.5 = a bottom slab on top)
  * kl     = surface class (KL below), net = walkable network (roads, streets, plazas, plots, stair, gate passages): every
             4-neighbour step on it is at most half a block (halve stapjes), made by raising the lower side (ramps)
  * vrij   = no trees here (roads, plots, walls, pipes, fields, ditches, coast)
Land I keeps zone 10's hills (88-98) and gets villages (flat floors), fields, Grauwbroek's ditches, Kruimelkuil's pit, the meadow,
De Rietkop, the sunken road from De Uitmond; land II flat 100; land III 8 terraces of 3 with ring streets and radial streets every
6 degrees; land IV 11 treads of 2 with the great stair; the bowl. Near columns that are not mine the height stays zone 10's.
"""
import math
import os
import sys
import time

import numpy as np
from scipy.ndimage import distance_transform_edt as edt, gaussian_filter, grey_dilation, binary_dilation

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "zone10"))
import basis10 as BA  # noqa: E402
import plan10 as PL  # noqa: E402
import vorm11 as V  # noqa: E402
import lay11 as L  # noqa: E402
import bescherm11 as BS  # noqa: E402
from ruis10 import ruis, sm, vnoise  # noqa: E402

CACHE = os.path.join(VR, "_cache", "z11_plan.npz")
X0, Z0, NX, NZ = BA.X0, BA.Z0, BA.NX, BA.NZ
KL = dict(geen=0, gras=1, akker=2, weg=3, dorp=4, gordel=5, laan=6, straat=7, perceel=8, trede=9, trap=10, kom=11, kam=12, kust=13,
          rots=14, sloot=15, rand=16, plein=17, poort=18, muur=19)


def lokaal(x, z, cx, cz, th):
    """(a, b) in a frame at (cx, cz) facing th (a forward, b to the left); world z grows to the south."""
    t = math.radians(th)
    dx, dn = np.asarray(x, float) - cx, cz - np.asarray(z, float)
    return dx * math.cos(t) + dn * math.sin(t), -dx * math.sin(t) + dn * math.cos(t)


def lijn_afstand(X, Z, pts):
    """distance to a polyline and the running length along it (t in blocks) of the nearest point."""
    best = np.full(X.shape, 1e9)
    tt = np.zeros(X.shape)
    acc = 0.0
    for (ax, az), (bx, bz) in zip(pts[:-1], pts[1:]):
        vx, vz = bx - ax, bz - az
        l2 = vx * vx + vz * vz
        t = np.clip(((X - ax) * vx + (Z - az) * vz) / max(l2, 1e-9), 0, 1)
        d = np.hypot(X - ax - t * vx, Z - az - t * vz)
        b = d < best
        best = np.where(b, d, best)
        tt = np.where(b, acc + t * math.sqrt(l2), tt)
        acc += math.sqrt(l2)
    return best, tt


def poort_gang(n, X, Z):
    """(mask of the gate passage incl. the gate towers' depth, a) for gate n."""
    (px, pz), th = V.poort(n)
    a, b = lokaal(X, Z, px, pz, th)
    if n < 4:
        d = V.MUUR[n]["d"]
        return (a >= -d / 2 - 5) & (a <= d / 2 + 7) & (np.abs(b) <= V.RINGEN[n - 1][3] / 2), a
    gang = (a >= -24) & (a <= 23) & (np.abs(b) <= 9)
    kamer = (a >= -30) & (a <= -10) & (np.abs(b) <= 14)
    return gang | kamer, a


def bouw():
    t0_ = time.time()
    p = PL.laad()
    besch = BS.laad()
    X, Z = PL.raster()
    soort = p["soort"]
    mine = (soort == 2) & ~besch
    zone = p["zone"]
    t0 = p["top"].astype(np.float64)
    r = p["r11"].astype(np.float64)
    th = p["th11"].astype(np.float64)
    rm = [V.muur_r(th, n) for n in (1, 2, 3)]
    ring = np.where(mine, V.ring_van(X, Z), 0).astype(np.uint8)
    kam = mine & p["kam"] & (r > rm[0]) & (t0 > 118)
    print(f"plan11: {int(mine.sum())} columns mine, rings {np.bincount(ring.ravel(), minlength=6).tolist()} ({time.time() - t0_:.0f} s)", flush=True)

    # ---------------------------------------------------------------- rings 2..5: the new designs, in place of zone 10's outline
    land = ~p["zee"]
    kust = edt(land)
    n2 = ruis(X, Z, 40, 9, 3)
    cap = np.maximum(63 + kust * (.55 + 1.6 * sm(500, 260, r)) + 2 * n2, 63.5)
    d_oud = V.ontwerp(X, Z)[0]
    k3, y3, rand3 = V.stad_niveau(r, th)
    y4 = V.trap_niveau(r, th)
    d_nieuw = np.where(ring == 2, 100.0, np.where(ring == 3, y3.astype(float), np.where(ring == 4, y4,
                       np.where(r < V.R_SCHAAL, V.kom(r), 150.0))))
    zd = edt(zone)
    w = np.where(zone & (zd > 20) & (r < rm[0] - 8), 1.0, sm(0, 18, zd))
    H = t0.copy()
    binnen = mine & (ring >= 2)
    H[binnen] = (t0 + w * (np.minimum(d_nieuw, cap) - np.minimum(d_oud, cap)))[binnen]
    kl = np.zeros(X.shape, np.uint8)
    kl[ring == 1] = KL["gras"]
    kl[ring == 2] = KL["gordel"]
    kl[ring == 3] = KL["perceel"]
    kl[ring == 4] = KL["trede"]
    kl[(ring == 5) & (r < V.R_SCHAAL)] = KL["kom"]
    kl[(ring == 5) & (r >= V.R_SCHAAL)] = KL["rand"]
    kl[kam] = KL["kam"]
    net = np.zeros(X.shape, bool)
    doel = np.full(X.shape, -1e9)          # target heights on the network (raised later)
    vrij = np.zeros(X.shape, bool)         # no trees
    ids = {}                               # plot id -> mask (for plekken / bereik)

    # ---------------------------------------------------------------- land I: villages, the pit, the polder, fields, meadow, rock head
    # first: knock down the odd steep knobs the old ground left in land I (gentle hills only; De Rietkop comes later)
    land1 = mine & (ring == 1) & ~kam
    Hg = gaussian_filter(H, 14)
    knop = land1 & (H > Hg + 5)
    H[knop] = (Hg + 5)[knop]

    def schijf(cx, cz, R):
        return np.hypot(X - cx, Z - cz)

    for (id_, naam, cx, cz, huizen, R, extra) in L.DORPEN:
        d = schijf(cx, cz, R)
        sel = (d < R) & mine
        if "kuil" in extra:
            Rk = extra["kuil"]
            rondom = (d > Rk) & (d < Rk + 12) & mine
            Lf = round(float(np.median(H[rondom]))) - extra["diep"]
            m = (d < Rk) & mine
            H[m] = np.minimum(H, Lf + (H - Lf) * sm(R + 24, Rk, d))[m]          # (only lowers: the river bank stays)
            lvl = Lf
        else:
            lvl = round(float(np.median(H[sel])))
        if "polder" in extra:
            Rp = extra["polder"]
            mp = (d < Rp + 24) & mine & (ring == 1) & ~kam
            Lp = round(float(np.median(H[(d < Rp) & mine])))
            wp = 1 - sm(Rp, Rp + 24, d)
            H[mp] = (H + (Lp - H) * wp)[mp]
            lvl = Lp
            ids["polder_" + id_] = (d < Rp - 8) & mine
        wv = 1 - sm(R, R + 16, d)
        m = (d < R + 16) & mine & ~kam & (np.full(d.shape, "kuil" not in extra))
        H[m] = (H + (lvl - H) * wv)[m]
        H[sel] = lvl
        net |= sel
        doel = np.where(sel, lvl, doel)
        kl[sel] = KL["dorp"]
        vrij |= (d < R + 6) & mine
        ids["dorp_" + id_] = sel
    # fields
    for i, (did, afst, rich, lang, breed, draai) in enumerate(L.AKKERS):
        _, _, cx, cz, _, R, _ = L.dorp(did)
        ax, az = V.P(0, 0)
        fx = cx + afst * math.cos(math.radians(rich))
        fz = cz - afst * math.sin(math.radians(rich))
        a, b = lokaal(X, Z, fx, fz, rich + draai)
        m = (np.abs(a) <= lang / 2) & (np.abs(b) <= breed / 2) & mine & (ring == 1) & ~kam & (kl != KL["dorp"])
        if not m.any():
            continue
        lvl = round(float(np.median(H[m])))
        rand = (np.abs(a) <= lang / 2 + 10) & (np.abs(b) <= breed / 2 + 10) & mine & (ring == 1) & ~kam & (kl != KL["dorp"])
        da = np.maximum(np.abs(a) - lang / 2, 0)
        db = np.maximum(np.abs(b) - breed / 2, 0)
        wf = 1 - sm(0, 10, np.hypot(da, db))
        H[rand] = (H + (lvl - H) * wf)[rand]
        H[m] = lvl
        kl[m] = KL["akker"]
        vrij |= rand
        ids[f"akker_{did}_{i}"] = m
    # the ditches of Grauwbroek (still water one block below the polder floor; roads cross them later and cut them)
    _, _, gx, gz, _, gR, gex = L.dorp("grauwbroek")
    d = schijf(gx, gz, 0)
    u, v = lokaal(X, Z, gx, gz, 18)
    sloot = ((np.abs((u + 8) % 17 - 8.5) > 7.5) | (np.abs((v + 11) % 23 - 11.5) > 10.5)) & (d > gR + 6) & (d < gex["polder"] - 10)
    sloot &= mine & (kl == KL["gras"]) | (sloot & mine & (kl == KL["akker"]))
    kl[sloot] = KL["sloot"]
    vrij |= sloot
    # the meadow of De Uitgeholde Kudde: softened, open
    kx, kz, kR = L.KUDDE
    d = schijf(kx, kz, kR)
    m = (d < kR + 20) & mine & (ring == 1) & ~kam
    Hs = gaussian_filter(H, 6)
    H[m] = (H + (Hs - H) * (1 - sm(kR, kR + 20, d)))[m]
    vrij |= (d < kR) & mine
    ids["kudde"] = (d < kR) & mine
    # De Rietkop: a rock head above De Uitmond
    rx, rz, rR, ry = L.RIETKOP
    d = schijf(rx, rz, rR)
    m = (d < rR * 1.6) & mine
    kop = ry - (ry - H) * np.clip(d / (rR * 1.6), 0, 1) ** 1.6 + 2 * vnoise(X, Z, 5, 91)
    H[m] = np.maximum(H, kop)[m]
    kl[m & (H > t0 + 2)] = KL["rots"]
    vrij |= m

    # ---------------------------------------------------------------- roads (land I) and the lanes of land II
    Hs = gaussian_filter(H, 5)
    weg = np.zeros(X.shape, bool)
    for (wid, half, pts) in L.wegen():
        lo = np.array(pts).min(0) - half - 4
        hi = np.array(pts).max(0) + half + 4
        i0, i1 = int(max(0, lo[0] - X0)), int(min(NX, hi[0] - X0))
        j0, j1 = int(max(0, lo[1] - Z0)), int(min(NZ, hi[1] - Z0))
        dd, _ = lijn_afstand(X[i0:i1, j0:j1], Z[i0:i1, j0:j1], pts)
        m = np.zeros(X.shape, bool)
        m[i0:i1, j0:j1] = dd <= half
        m &= mine & ~kam & (ring <= 2)
        ids["weg_" + wid] = m
        weg |= m
    lanen = weg & (ring == 2)
    weg1 = weg & (ring == 1)
    kl[weg1] = np.where(kl[weg1] == KL["dorp"], KL["dorp"], KL["weg"])
    kl[lanen] = KL["laan"]
    nieuw = weg1 & (kl == KL["weg"])
    doel = np.where(nieuw, Hs, doel)
    net |= weg
    vrij |= binary_dilation(weg, iterations=3)
    # the sunken road from De Uitmond's bank up to Kaarsvet's cellar stair: explicit heights
    kk = L.KAARSKELDER
    bx, bz, by = L.UITMOND_BANK
    top_y = float(H[kk["trap_x"] - X0, kk["trap_z1"] + 4 - Z0])
    pts = [(bx, bz), (kk["trap_x"] - 2, -2680), (kk["trap_x"], kk["trap_z1"] + 4)]
    i0, i1, j0, j1 = bx - 20 - X0, bx + 30 - X0, kk["trap_z1"] - Z0, bz + 6 - Z0
    dd, tt = lijn_afstand(X[i0:i1, j0:j1], Z[i0:i1, j0:j1], pts)
    Ltot = sum(math.hypot(b_[0] - a_[0], b_[1] - a_[1]) for a_, b_ in zip(pts[:-1], pts[1:]))
    m = np.zeros(X.shape, bool)
    m[i0:i1, j0:j1] = (dd <= 2.5)
    m &= mine
    hgt = np.zeros(X.shape)
    hgt[i0:i1, j0:j1] = by + (top_y - by) * np.clip(tt / Ltot, 0, 1)
    H[m] = hgt[m]
    doel = np.where(m, np.round(hgt * 2) / 2, doel)
    net |= m
    kl[m] = KL["weg"]
    vrij |= binary_dilation(m, iterations=3)
    ids["weg_uitmond_kaarskelder"] = m

    # ---------------------------------------------------------------- land II: all of it is walkable (flat 100)
    gordel = (ring == 2) & mine
    for (gid, naam, cx, cz, R) in L.GORDEL:
        d = schijf(cx, cz, R)
        ids["gordel_" + gid] = (d < R) & gordel
    net |= gordel
    doel = np.where(gordel, H, doel)

    # ---------------------------------------------------------------- land III: ring streets, radial streets, the special plots
    stad = (ring == 3) & mine
    ringstraat = stad & (rand3 < V.STAD_RINGSTRAAT)
    radiaal = stad & (V.stad_radiaal(r, th) < V.STAD_STRAAT_BREED / 2)
    straat = ringstraat | radiaal
    kl[straat] = KL["straat"]
    net |= straat
    doel = np.where(straat, H, doel)
    for (sid, naam, cx, cz, R) in L.STAD:
        d = schijf(cx, cz, R)
        m = (d < R) & stad
        rc, tc = V.polair(cx, cz)
        lvl = float(V.stad_niveau(rc, tc)[1])
        H[m] = np.minimum(lvl, cap[m])
        kl[m] = KL["plein"]
        net |= m
        doel = np.where(m, H, doel)
        ids["stad_" + sid] = m
    ids["stad_straten"] = straat

    # ---------------------------------------------------------------- land IV: the great stair, the path round, the spurs, the plots
    trap4 = (ring == 4) & mine
    tas = L.trap_as()
    dd, tt = lijn_afstand(X, Z, tas)
    seg = np.cumsum([0] + [math.hypot(b_[0] - a_[0], b_[1] - a_[1]) for a_, b_ in zip(tas[:-1], tas[1:])])
    trap = (dd <= L.TRAP_BREED / 2) & mine & (ring >= 3)
    sx = np.interp(tt, seg, [q[0] for q in tas])
    sz = np.interp(tt, seg, [q[1] for q in tas])
    lv = L.trap_hoogte(tt)
    H[trap] = lv[trap]
    doel = np.where(trap, lv, doel)
    net |= trap
    kl[trap] = KL["trap"]
    ids["trap"] = trap
    # aisles: a radial strip (5 wide) every 12 degrees over all the treads, so every tread is walkable (4 half steps per tread)
    gang = trap4 & ((np.abs((th + 6) % 12 - 6) * np.pi / 180 * r) < 2.5)
    doel = np.where(gang, H, doel)
    net |= gang
    kl[gang] = KL["trap"]
    ids["trap_gangen"] = gang
    # the path round the castle to Kamp Laatste Tree (flat, at the camp's tread)
    lt = L.LAATSTE_TREE
    rlt, tlt = V.polair(lt[2], lt[3])
    pad_lvl = float(V.trap_niveau(L.RINGPAD_R, tlt))
    pad = trap4 & (np.abs(r - L.RINGPAD_R) <= 3) & (th <= 229) & (th >= float(tlt) - 2)
    d = schijf(lt[2], lt[3], lt[4])
    kamp = (d < lt[4]) & trap4
    for m in (pad, kamp):
        H[m] = pad_lvl
        doel = np.where(m, pad_lvl, doel)
        net |= m
        kl[m] = KL["trap"]
    ids["pad_laatste_tree"] = pad
    ids["trap_laatste_tree"] = kamp
    # De Vingerwacht: its own terrace (2 above) and a spur from the stair
    vw = L.VINGERWACHT
    rv, tv = V.polair(vw[2], vw[3])
    vlvl = float(V.trap_niveau(rv, tv)) + vw[5]
    d = schijf(vw[2], vw[3], vw[4])
    m = (d < vw[4]) & trap4
    H[m] = vlvl
    doel = np.where(m, vlvl, doel)
    net |= m
    kl[m] = KL["trap"]
    ids["trap_vingerwacht"] = m
    i_, k_ = int(vw[2]) - X0, int(vw[3]) - Z0
    dmin = np.where(trap, np.hypot(X - vw[2], Z - vw[3]), 1e9)
    j = np.unravel_index(np.argmin(dmin), dmin.shape)
    spts = [(vw[2], vw[3]), (float(X[j]), float(Z[j]))]
    dd, _ = lijn_afstand(X, Z, spts)
    m = (dd <= 3) & trap4 & ~trap
    doel = np.where(m, H, doel)
    net |= m
    kl[m] = KL["trap"]
    # De Grijpkazerne (strip against the castle ring) and the Duimtoren plot
    kz_ = L.KAZERNE
    m = trap4 & (r >= kz_["r"][0]) & (r <= kz_["r"][1]) & (th >= kz_["th"][0]) & (th <= kz_["th"][1])
    klvl = float(V.trap_niveau(np.mean(kz_["r"]), np.mean(kz_["th"])))
    H[m] = klvl
    doel = np.where(m, klvl, doel)
    net |= m
    kl[m] = KL["trap"]
    ids["trap_kazerne"] = m
    # its forecourt to the stair ("de grote kazernedeuren naar de trap")
    m = trap4 & ~trap & (r >= kz_["r"][0] + 4) & (r <= kz_["r"][1] - 4) & (th > kz_["th"][1]) & (th <= kz_["th"][1] + 14)
    H[m] = klvl
    doel = np.where(m, klvl, doel)
    net |= m
    kl[m] = KL["trap"]
    dtr, dth, dR = L.DUIMTOREN
    dx_, dz_ = V.P(dtr, dth)
    d = schijf(dx_, dz_, dR)
    m = (d < dR) & trap4
    H[m] = float(V.trap_niveau(dtr, dth))
    doel = np.where(m, H, doel)
    net |= m
    ids["trap_duimtoren"] = m

    # ---------------------------------------------------------------- gate passages (and De Poortkamer behind De Duimpoort)
    for n in (1, 2, 3, 4):
        m, a_ = poort_gang(n, X, Z)
        m &= mine
        if n < 4:
            buiten = {1: 100.0, 2: 100.0, 3: 125.0}[n]
            H[m] = buiten
        else:
            H[m] = 150.0
        kl[m] = KL["poort"]
        doel = np.where(m, H, doel)
        net |= m
        ids[f"poort_{n}"] = m

    # ---------------------------------------------------------------- the edge: next to columns that are not mine, zone 10's height
    vreemd = ~mine & ~p["zee"] & (soort != 0) | besch
    dv = edt(~vreemd)
    lock = mine & (dv <= 3)
    H[lock] = np.round(t0[lock])
    zacht = mine & (dv > 3) & (dv < 12) & ~net
    doel = np.where(net & lock, np.maximum(doel, H), doel)
    H[zacht] = (np.round(t0) + (H - np.round(t0)) * sm(3, 12, dv))[zacht]

    muurvoet = V.muur_voet(X, Z, .5) & mine
    muurvoet |= (ring == 5)
    gangen = np.zeros(X.shape, bool)
    for n in (1, 2, 3, 4):
        gangen |= ids[f"poort_{n}"]
    net &= ~muurvoet | gangen
    kl[muurvoet & (ring <= 4) & ~gangen] = KL["muur"]

    # ---------------------------------------------------------------- the network: raise the lower side until every step is <= 1/2
    doel = np.where(net, np.round(np.maximum(doel, -1e8) * 2) / 2, -1e9)
    Hn = doel.copy()
    for it in range(400):
        nb = np.full(Hn.shape, -1e9)
        nb[1:] = np.maximum(nb[1:], Hn[:-1])
        nb[:-1] = np.maximum(nb[:-1], Hn[1:])
        nb[:, 1:] = np.maximum(nb[:, 1:], Hn[:, :-1])
        nb[:, :-1] = np.maximum(nb[:, :-1], Hn[:, 1:])
        new = np.where(net, np.maximum(Hn, nb - .5), -1e9)
        if (new == Hn).all():
            break
        Hn = new
    print(f"plan11: network {int(net.sum())} columns, raised in {it} rounds ({time.time() - t0_:.0f} s)", flush=True)
    H = np.where(net, Hn, H)
    # road shoulders (land I): the ground next to a road leans to it (slope 1)
    dw, (ii, jj) = edt(~(net & (ring == 1)), return_indices=True)
    sch = (dw > 0) & (dw <= 4) & mine & (ring == 1) & ~kam & (kl == KL["gras"])
    hw = H[ii, jj]
    H[sch] = np.clip(H, hw - dw, hw + dw)[sch]

    # ---------------------------------------------------------------- coast class, quantising
    kl[mine & (H < 66) & (kl == KL["gras"])] = KL["kust"]
    steil = mine & (cap < np.where(ring >= 2, d_nieuw, t0) - 1.5) & ~net & (ring >= 2)
    kl[steil] = KL["kust"]
    halfjes = net | (kl == KL["kom"])
    H = np.where(halfjes, np.round(H * 2) / 2, np.round(H))
    H = np.where(mine, H, t0)
    vrij |= ~mine | (ring != 1) | kam | (kl == KL["kust"]) | (kl == KL["rots"]) | (kl == KL["sloot"]) | net
    # walls and pipes: no trees within reach of them
    for n in (1, 2, 3):
        vrij |= np.abs(r - rm[n - 1]) < V.MUUR[n]["d"] / 2 + 10
    for (lid, naam, pts, soort_) in L.leidingen():
        lo = np.array(pts).min(0) - 12
        hi = np.array(pts).max(0) + 12
        i0, i1 = int(max(0, lo[0] - X0)), int(min(NX, hi[0] - X0))
        j0, j1 = int(max(0, lo[1] - Z0)), int(min(NZ, hi[1] - Z0))
        dd, _ = lijn_afstand(X[i0:i1, j0:j1], Z[i0:i1, j0:j1], pts)
        vrij[i0:i1, j0:j1] |= dd < 9
    # check: steps on the network
    dx = np.abs(np.diff(H, axis=0)) * (net[1:] & net[:-1])
    dz = np.abs(np.diff(H, axis=1)) * (net[:, 1:] & net[:, :-1])
    print(f"plan11: network steps > 1/2: {int((dx > .5).sum() + (dz > .5).sum())}", flush=True)
    idn = sorted(ids)
    idkaart = np.zeros(X.shape, np.int16)
    for k, nm in enumerate(idn):
        idkaart[ids[nm] & (idkaart == 0)] = k + 1
    np.savez_compressed(CACHE, mine=mine, ring=ring, H=H.astype(np.float32), kl=kl, net=net, vrij=vrij, t0=t0.astype(np.float32),
                        kam=kam, idkaart=idkaart, idnamen=np.array(idn), x0=X0, z0=Z0)
    print(f"plan11: klaar in {time.time() - t0_:.0f} s -> {CACHE}", flush=True)


def laad():
    if not os.path.exists(CACHE):
        bouw()
    q = np.load(CACHE)
    return {k: q[k] for k in q.files}


def masker(p, naam):
    """the mask of a plot/road id from the plan (first id wins where they overlap)."""
    k = list(p["idnamen"]).index(naam) + 1
    return p["idkaart"] == k


def beeld(pad, box=(5400, -4100, 6900, -2420)):
    from PIL import Image
    p = laad()
    H = p["H"].astype(float)
    gz, gx = np.gradient(H)
    l = np.clip(1 + (-gx * .5 - gz * .7) * .12, .45, 1.6)
    KLEUR = {0: (60, 60, 70), 1: (150, 152, 140), 2: (130, 115, 95), 3: (185, 175, 150), 4: (205, 195, 170), 5: (140, 140, 145),
             6: (175, 175, 180), 7: (200, 200, 205), 8: (120, 120, 128), 9: (90, 90, 100), 10: (160, 150, 170), 11: (200, 200, 205),
             12: (110, 105, 100), 13: (125, 125, 120), 14: (100, 100, 100), 15: (60, 90, 140), 16: (70, 70, 80), 17: (220, 210, 180),
             18: (240, 200, 120)}
    im = np.zeros(H.shape + (3,))
    for k, c in KLEUR.items():
        im[p["kl"] == k] = c
    c = np.clip((H - 60) / 120, .3, 1.15)
    im *= (l * c)[..., None]
    im[~p["mine"]] *= .45
    X0_, Z0_ = int(p["x0"]), int(p["z0"])
    I = Image.fromarray(np.clip(im, 0, 255).astype(np.uint8).transpose(1, 0, 2))
    I = I.crop((box[0] - X0_, box[1] - Z0_, box[2] - X0_, box[3] - Z0_))
    I.save(pad)
    print("beeld", pad, I.size)


if __name__ == "__main__":
    bouw()
    if "--beeld" in sys.argv:
        beeld(os.path.join(VR, "_cache", "z11_plan.png"))
