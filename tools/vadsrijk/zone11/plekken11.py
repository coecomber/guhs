"""Zone 11 land slice: the real anchors, area shapes, walls and plots of the land -> data/guhs/vadsrijk/zone11/plekken/land.json
(read by Z11WereldPlekken after contract.json; a later source wins per id). python tools/vadsrijk/zone11/plekken11.py

Written from what the land really laid down (plan11 + the pipes' track from maak11's last run, _cache/z11_leidingen.json):
  plekken   the ids of Z11_IDS / contract.json the land knows (gates, walls, camps, villages, stations, city plots, stair, castle)
  gebieden  the areas of BOUWPLAN 1.3 the land shaped (soort / lv / ring / biome taken over from the contract's file when it is in the
            tree, else the contract's values of 2026-12-08)
  muren     the walls in the contract's format (+ "lijn": the real wall line every 8 blocks), koppen = where each wall ends in the water
  kammen    De Grauwe Kammen's outline + the height from which nobody may be there
  extra (not read by Z11WereldPlekken, for the builders and the other slices): percelen (plots of land1..land4), leidingen (the
  draisine track per pipe, the crossing stairs and ramps), poorten (the per-player door planes and the empty ring settings), ringvorm
"""
import json
import math
import os
import sys

import numpy as np
from scipy.ndimage import label, binary_dilation, binary_erosion

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "zone10"))
import plan10 as PL10  # noqa: E402
import plan11 as PL  # noqa: E402
import vorm11 as V  # noqa: E402
import lay11 as L  # noqa: E402

PLD = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken")
# the contract's soort / lv / ring of the areas (2026-12-08), used when contract.json is not in this tree
STANDAARD = {
    "zone11_kaarskelder": ("rust", [92, 92], 1), "zone11_uitmond": ("rust", [92, 92], 1), "zone11_poortvuur": ("rust", [92, 92], 1),
    "zone11_zuchtdorp": ("stad", [92, 92], 1), "zone11_grauwbroek": ("stad", [92, 92], 1), "zone11_stilleveen": ("stad", [92, 92], 1),
    "zone11_mageroord": ("stad", [92, 92], 1), "zone11_holle_hoeve": ("stad", [92, 92], 1), "zone11_kruimelkuil": ("stad", [92, 92], 1),
    "zone11_kudde": ("baas", [93, 93], 1), "zone11_kammen": ("leeg", [92, 94], 1), "zone11_lekke_buis": ("rust", [94, 94], 2),
    "zone11_grote_pomp": ("baas", [95, 95], 2), "zone11_pluismolen": ("wild", [94, 96], 2), "zone11_stempelfabriek": ("wild", [94, 96], 2),
    "zone11_kaasgasketels": ("wild", [95, 95], 2), "zone11_kleurkelder": ("rust", [96, 96], 3), "zone11_loket": ("rust", [97, 97], 3),
    "zone11_stempelkolos": ("baas", [97, 97], 3), "zone11_stempelpaleis": ("wild", [97, 97], 3), "zone11_wachtrijplein": ("stad", [96, 98], 3),
    "zone11_omroeptoren": ("rust", [98, 98], 3), "zone11_laatste_tree": ("rust", [98, 98], 4), "zone11_vingerwacht": ("baas", [98, 98], 4),
    "zone11_kazerne": ("wild", [99, 99], 4), "zone11_laatste_trede": ("rust", [99, 99], 4), "zone11_poortkamer": ("rust", [99, 99], 5),
    "zone11_poort1": ("rust", [94, 94], 2), "zone11_poort2": ("rust", [96, 96], 3), "zone11_poort3": ("rust", [98, 98], 4),
    "zone11_poort4": ("rust", [99, 99], 5), "zone11_schaal": ("leeg", [100, 100], 5),
}


def main():
    p = PL.laad()
    X0, Z0 = int(p["x0"]), int(p["z0"])
    H, mine, ring, kl = p["H"].astype(float), p["mine"], p["ring"], p["kl"]
    contract = {}
    cp = os.path.join(PLD, "contract.json")
    if os.path.exists(cp):
        contract = {g["id"]: g for g in json.load(open(cp, encoding="utf-8")).get("gebieden", [])}

    def hy(x, z):
        return int(math.floor(float(H[int(math.floor(x)) - X0, int(math.floor(z)) - Z0])))

    def pt(x, z, y=None):
        return [int(math.floor(x)), hy(x, z) if y is None else int(y), int(math.floor(z))]

    pl = {}
    geb = []

    def gebied(id_, **vorm):
        g = dict(contract.get(id_, {}))
        if not g:
            s, lv, rg = STANDAARD[id_]
            g = dict(id=id_, soort=s, lv=lv, ring=rg, biome="keizerrijk_schaal" if rg == 5 else "keizerrijk")
        for k in ("cx", "cz", "richting", "lengte", "breedte", "straal", "punten", "half", "x1", "z1", "x2", "z2", "binnen", "buiten",
                  "minY", "maxY"):
            g.pop(k, None)
        g.update(vorm)
        geb.append(g)

    # ---------------------------------------------------------------- land I
    k = L.KAARSKELDER
    pl["zone11_kaarskelder"] = [k["x"], k["y"], k["z"]]
    pl["zone11_kampvuur_kaarskelder"] = [k["rook"][0], k["y"], k["rook"][1]]
    gebied("zone11_kaarskelder", vorm="rond", cx=k["x"], cz=k["z"], straal=14, minY=k["y"] - 4, maxY=k["y"] + 16)
    bx, bz, by = L.UITMOND_BANK
    pl["zone11_uitmond"] = pt(bx, bz)
    gebied("zone11_uitmond", vorm="rond", cx=bx - 4, cz=bz + 2, straal=22)
    rx, rz, rR, ry = L.RIETKOP
    i0, j0 = rx - X0, rz - Z0
    blok = H[i0 - rR:i0 + rR, j0 - rR:j0 + rR]
    a, b = np.unravel_index(np.argmax(blok), blok.shape)
    pl["zone11_rietkop"] = [rx - rR + int(a), int(blok.max()), rz - rR + int(b)]
    pl["zone11_poortvuur"] = pt(5690, -2925)
    pl["zone11_kampvuur_poortvuur"] = pt(5697, -2915)
    gebied("zone11_poortvuur", vorm="rond", cx=5685, cz=-2926, straal=52, minY=84, maxY=140)
    lgs = {}
    lp = os.path.join(VR, "_cache", "z11_leidingen.json")
    if os.path.exists(lp):
        lgs = json.load(open(lp, encoding="utf-8"))
    for (id_, naam, cx, cz, huizen, R, extra) in L.DORPEN:
        pl["zone11_" + id_] = pt(cx, cz)
        gebied("zone11_" + id_, vorm="rond", cx=cx, cz=cz, straal=R + 4)
        # the village pump: the pipe's track point nearest the village centre (on the ground under it)
        best = None
        for lid, q in lgs.items():
            for (x, y, z) in q["rail"]:
                d = math.hypot(x - cx, z - cz)
                if d < R and (best is None or d < best[0]):
                    best = (d, x, z)
        if best:
            pl["zone11_dorpspomp_" + id_] = pt(best[1], best[2])
    _, _, sx, sz, _, _, ex = L.dorp("zuchtdorp")
    pl["zone11_kampvuur_zuchtdorp"] = pt(sx + 6, sz + 6)
    _, _, sx, sz, _, _, ex = L.dorp("stilleveen")
    pl["zone11_kampvuur_stilleveen"] = pt(sx, sz)
    pl["zone11_watertoren"] = pt(sx + ex["plein"] + 8, sz - 4)
    kx, kz, kR = L.KUDDE
    pl["zone11_kudde"] = pt(kx, kz)
    gebied("zone11_kudde", vorm="rond", cx=kx, cz=kz, straal=kR)
    gebied("zone11_kammen", vorm="doos", x1=5440, z1=-4032, x2=5735, z2=-3380, keizer=True)

    # ---------------------------------------------------------------- land II
    straal = {}
    for (gid, naam, cx, cz, R) in L.GORDEL:
        pl["zone11_" + gid] = pt(cx, cz)
        straal[gid] = R
    for gid in ("lekke_buis", "grote_pomp", "pluismolen", "stempelfabriek", "kaasgasketels"):
        x, y, z = pl["zone11_" + gid]
        gebied("zone11_" + gid, vorm="rond", cx=x, cz=z, straal=straal[gid])
    pl["zone11_kampvuur_lekke_buis"] = list(pl["zone11_lekke_buis"])
    x, y, z = pl["zone11_pomp_oost"]
    pl["zone11_kampvuur_pomp_oost"] = pt(x + 10, z)
    x, y, z = pl["zone11_pomp_noord"]
    pl["zone11_schoorsteen"] = [x + 14, y + 64, z]

    # ---------------------------------------------------------------- land III
    for (sid, naam, cx, cz, R) in L.STAD:
        key = {"grote_loket": "zone11_loket"}.get(sid, "zone11_" + sid)
        pl[key] = pt(cx, cz)
        gebied(key, vorm="rond", cx=cx, cz=cz, straal=R)
    x, y, z = pl["zone11_stempelpaleis"]
    pl["zone11_stempelkolos"] = [x, y, z]
    pl["zone11_paleisdak"] = [x, y + 32, z]
    gebied("zone11_stempelkolos", vorm="rond", cx=x, cz=z, straal=22)
    x, y, z = pl["zone11_omroeptoren"]
    pl["zone11_omroeptop"] = [x, y + 100, z]
    kid, knaam, kkx, kkz = L.KLEURKELDER
    pl["zone11_kleurkelder"] = pt(kkx, kkz)
    pl["zone11_kampvuur_kleurkelder"] = pt(kkx, kkz)
    pl["zone11_grauwhoven"] = pt(*L.poort_binnen(2, 10))

    # ---------------------------------------------------------------- land IV: the stair, landings, the plots round the castle
    tas = L.trap_as()
    seg = np.cumsum([0] + [math.hypot(b_[0] - a_[0], b_[1] - a_[1]) for a_, b_ in zip(tas[:-1], tas[1:])])
    ss = np.arange(0, seg[-1], 1.0)
    axx = np.interp(ss, seg, [q[0] for q in tas])
    azz = np.interp(ss, seg, [q[1] for q in tas])
    landingen = []
    for sm_ in L.trap_landingen():
        x, z = float(np.interp(sm_, seg, [q[0] for q in tas])), float(np.interp(sm_, seg, [q[1] for q in tas]))
        x2, z2 = float(np.interp(sm_ + 2, seg, [q[0] for q in tas])), float(np.interp(sm_ + 2, seg, [q[1] for q in tas]))
        ln = math.hypot(x2 - x, z2 - z) or 1
        landingen.append((x, z, float(L.trap_hoogte(sm_)), -(z2 - z) / ln, (x2 - x) / ln))
    pl["zone11_hongertrappen"] = pt(axx[3], azz[3])
    pl["zone11_laatste_trede"] = pt(axx[-2], azz[-2])
    offer = []
    for n, (x, z, y, ux, uz) in enumerate(landingen[:10]):
        pl[f"zone11_offerschaal_{n + 1}"] = [int(math.floor(x + ux * 7)), int(math.floor(y)), int(math.floor(z + uz * 7))]
        offer.append([int(math.floor(x)), int(math.floor(y)), int(math.floor(z))])
    if len(landingen) >= 8:
        x, z, y, ux, uz = landingen[7]
        pl["zone11_trede900"] = [int(math.floor(x - ux * 6)), int(math.floor(y)), int(math.floor(z - uz * 6))]
    lt = L.LAATSTE_TREE
    pl["zone11_laatste_tree"] = pt(lt[2], lt[3])
    pl["zone11_kampvuur_laatste_tree"] = pt(lt[2] + 4, lt[3])
    gebied("zone11_laatste_tree", vorm="rond", cx=lt[2], cz=lt[3], straal=lt[4] + 4)
    vw = L.VINGERWACHT
    pl["zone11_vingerwacht"] = pt(vw[2], vw[3])
    gebied("zone11_vingerwacht", vorm="rond", cx=vw[2], cz=vw[3], straal=vw[4] + 6)
    kz_ = L.KAZERNE
    rk = sum(kz_["r"]) / 2
    kp = [V.P(rk, t) for t in np.linspace(kz_["th"][0] + 1, kz_["th"][1] - 1, 5)]
    pl["zone11_kazerne"] = pt(*V.P(rk, sum(kz_["th"]) / 2))
    gebied("zone11_kazerne", vorm="strook", punten=[[round(x), round(z)] for x, z in kp], half=(kz_["r"][1] - kz_["r"][0]) / 2 + 2)
    dtr, dth, dR = L.DUIMTOREN
    x, z = V.P(dtr, dth)
    pl["zone11_duimtoren"] = [int(x), hy(x, z) + 34, int(z)]
    x, y, z = pl["zone11_laatste_trede"]
    gebied("zone11_laatste_trede", vorm="rond", cx=x, cz=z, straal=8)

    # ---------------------------------------------------------------- gates, walls, De Poortkamer, the castle
    poorten = {}
    muren = []
    zeem = PL10.laad()["zee"]
    from scipy.ndimage import distance_transform_edt as edt
    eigen = mine | (zeem & (edt(~mine) <= 24))
    X, Z = PL10.raster()
    r_all, th_all = p_r = V.polair(X, Z)
    for n in (1, 2, 3, 4):
        (gx, gz), th = V.poort(n)
        br, ph = V.RINGEN[n - 1][3], V.RINGEN[n - 1][4]
        if n < 4:
            d = V.MUUR[n]["d"]
            vloer = hy(gx, gz)
            pl[f"zone11_poort{n}"] = [int(gx), vloer, int(gz)]
            bu = L.poort_buiten(n, 4)
            pl[f"zone11_poort{n}_buiten"] = pt(*bu)
            ox, oz = V.P(float(V.muur_r(th, n)) + d / 2 + 1, th)
            vx, vz = V.P(float(V.muur_r(th, n)) + d / 2 + 4, th)
            top = V.muur_top(n)
            pl[f"zone11_muur{n}"] = [int(gx), top, int(gz)]
            poorten[f"zone11_poort{n}"] = dict(deur=[int(ox), hy(ox, oz), int(oz)], breed=br, hoog=ph, hoek=th,
                                               vatting=[int(vx), top + 7, int(vz)], vatting_straal=8.6, vatting_kern=6.6)
            # the wall: its real line, wobble, ends in the water
            dd = np.abs(r_all - V.muur_r(th_all, n))
            voet = (dd <= d / 2) & eigen
            ths = th_all[voet]
            rel = (ths - th + 180) % 360 - 180
            lo, hi = rel.min(), rel.max()
            koppen = []
            for t0_, t1_ in ((lo, hi), (hi, lo)):        # the last point of the wall still in zone 11's box (the barrier rows live there)
                stap_ = .05 if t1_ > t0_ else -.05
                t = t0_
                while True:
                    tt = th + t
                    x, z = V.P(float(V.muur_r(tt, n)), tt)
                    if 5442 <= x <= 6845 and -4030 <= z <= -2499 or abs(t - t1_) < .1:
                        break
                    t += stap_
                koppen.append([int(round(x)), int(round(z))])
            lijn = []
            stap = 8 / (V.R_MUUR[n - 1] * math.pi / 180)
            t = lo
            while t <= hi:
                tt = th + t
                x, z = V.P(float(V.muur_r(tt, n)), tt)
                lijn.append([int(round(x)), int(round(z))])
                t += stap
            wb = float(np.max(np.abs(V.wiebel(th + np.linspace(lo, hi, 400), n))))
            muren.append(dict(id=f"zone11_muur{n}", n=n, straal=V.R_MUUR[n - 1], dik=d, wiebel=int(math.ceil(wb)),
                              bodem=V.MUUR_VOET[n] if n < 3 else 125, top=top, poort=f"zone11_poort{n}", breed=br, hoog=ph, koppen=koppen,
                              lijn=lijn, torens=[]))
            pl[f"zone11_poort{n}"][1] = muren[-1]["bodem"] if n != 2 else vloer
        else:
            gx4, gz4 = V.P(V.R_BURCHT + 2, th)
            pl["zone11_poort4"] = [int(gx4), 150, int(gz4)]
            pl["zone11_poort4_buiten"] = pt(*V.P(V.R_BURCHT + 26, th))
            pl["zone11_muur4"] = [int(gx4), V.BURCHT["yt"], int(gz4)]
            ox, oz = V.P(V.R_BURCHT + 22, th)
            poorten["zone11_poort4"] = dict(deur=[int(ox), 150, int(oz)], breed=br, hoog=ph, hoek=th,
                                            vatting=[int(ox), 214, int(oz)], vatting_straal=9.2, vatting_kern=7.0, duimzegel=True)
            muren.append(dict(id="zone11_muur4", n=4, straal=V.R_BURCHT, dik=8, wiebel=0, bodem=150, top=V.BURCHT["yt"], poort="zone11_poort4",
                              breed=br, hoog=ph, koppen=[]))
    for n in (1, 2, 3, 4):
        x, y, z = pl[f"zone11_poort{n}"]
        gebied(f"zone11_poort{n}", vorm="rond", cx=x, cz=z, straal=14)
    px, pz = V.P(136, V.RINGEN[3][2])
    pl["zone11_poortkamer"] = [int(px), 150, int(pz)]
    pl["zone11_raid_ingang"] = [int(V.P(128, V.RINGEN[3][2])[0]), 150, int(V.P(128, V.RINGEN[3][2])[1])]
    pl["zone11_finale_ingang"] = [int(V.P(126, V.RINGEN[3][2] + 3)[0]), 150, int(V.P(126, V.RINGEN[3][2] + 3)[1])]
    gebied("zone11_poortkamer", vorm="rond", cx=int(px), cz=int(pz), straal=16, minY=146, maxY=180)
    pl["zone11_schaal"] = [V.C[0], 70, V.C[1]]
    gebied("zone11_schaal", vorm="rond", cx=V.C[0], cz=V.C[1], straal=V.BURCHT["r0"])
    ta = V.TROON["a"][0]
    bx_, bz_ = V.P(V.TROON["r"] + ta - 4, V.TROON["hoek"])
    pl["zone11_troonbalkon"] = [int(bx_), 176, int(bz_)]
    sx_, sz_ = V.P(104, V.TROON["hoek"])
    pl["zone11_kampvuur_schaalrand"] = [int(sx_), int(math.floor(float(V.kom(104)))), int(sz_)]
    tx_, tz_ = V.P(V.TROON["r"] + 4, V.TROON["hoek"])
    pl["zone11_burcht"] = [int(tx_), 306, int(tz_)]

    # the return portals of the camps (stadsleven/terugportalen.py stamped them), treasure spots the land knows, zone 10's square
    tp = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "terugportalen.txt")
    for regel in open(tp, encoding="utf-8"):
        d = regel.split()
        if len(d) > 9 and d[1].startswith("zone11_"):
            pl[d[6]] = [int(d[7]), int(d[8]), int(d[9])]
    if "zone11_dorpspomp_zuchtdorp" in pl:
        x, y, z = pl["zone11_dorpspomp_zuchtdorp"]
        pl["zone11_schat_pomp"] = [x, y, z]
    x, y, z = pl["zone11_schoorsteen"]
    pl["zone11_schat_schoorsteen"] = [x, y - 2, z]
    x, y, z = pl["zone11_troonbalkon"]
    pl["zone11_schat_troonkussen"] = [x, y, z]
    z10 = json.load(open(os.path.join(os.path.dirname(PLD), "..", "zone10", "plekken", "land.json"), encoding="utf-8"))["plekken"]
    pl["zone11_grenspoort_buiten"] = list(z10["zone10_poortplein_buiten"])

    # ---------------------------------------------------------------- De Grauwe Kammen: outline + height
    km = p["kam"].copy()
    XX, ZZ = PL10.raster()
    km &= (XX >= 5444) & (ZZ >= -4028)          # only zone 11's box (the strip west of x 5440 lies in zone 10's tiles)
    km = binary_erosion(binary_dilation(km, iterations=6), iterations=4)
    lb, nlab = label(km)
    kammen = None
    if nlab:
        cnt = np.bincount(lb.ravel())
        cnt[0] = 0
        km = lb == cnt.argmax()
        from skimage import measure
        S = 4
        c = measure.find_contours(np.pad(km[::S, ::S].astype(float), 1), .5)
        c = max(c, key=len)
        c = measure.approximate_polygon(c, tolerance=1.5)
        punten = [[int((q[0] - 1) * S + X0), int((q[1] - 1) * S + Z0)] for q in c[:-1]]
        # start the outline at its north-west corner, heading east (the contract's test probes (p0 + p1) / 2 + (20, 120))
        k0 = min(range(len(punten)), key=lambda i: punten[i][0] + (punten[i][1] + 4032) * 1.0)
        punten = punten[k0:] + punten[:k0]
        if punten[1][0] < punten[0][0]:
            punten = [punten[0]] + punten[1:][::-1]
        hoogste_land = float(H[mine & (ring == 1) & ~p["kam"] & (kl != PL.KL["rots"])].max())
        kammen = dict(punten=punten, vanafY=max(112, int(hoogste_land) + 6))

    # ---------------------------------------------------------------- plots for the four builders
    idn = list(p["idnamen"])

    def masker(nm):
        return p["idkaart"] == idn.index(nm) + 1 if nm in idn else np.zeros(H.shape, bool)

    percelen = {"land1": [], "land2": [], "land3": [], "land4": []}
    for (id_, naam, cx, cz, huizen, R, extra) in L.DORPEN:
        e = dict(id="zone11_" + id_, naam=naam, vorm="rond", cx=cx, cz=cz, straal=R, y=hy(cx, cz), huisjes=huizen)
        e.update({k_: v for k_, v in extra.items()})
        if "zone11_dorpspomp_" + id_ in pl:
            e["pomp"] = pl["zone11_dorpspomp_" + id_]
        percelen["land1"].append(e)
    for i, (did, afst, rich, lang, breed, draai) in enumerate(L.AKKERS):
        _, _, cx, cz, _, R, _ = L.dorp(did)
        fx, fz = cx + afst * math.cos(math.radians(rich)), cz - afst * math.sin(math.radians(rich))
        percelen["land1"].append(dict(id=f"akker_{did}_{i}", naam=f"akker bij {did}", vorm="ovaal", cx=int(fx), cz=int(fz),
                                      richting=rich + draai, lengte=lang, breedte=breed, y=hy(fx, fz)))
    percelen["land1"] += [dict(id="zone11_kaarskelder", naam="De Kaarskelder (kamer 15 x 11 x 5, trap, rookgat)", vorm="doos",
                               x1=k["x"] - k["bx"], z1=k["z"] - k["bz"], x2=k["x"] + k["bx"], z2=k["z"] + k["bz"], y=k["y"]),
                          dict(id="zone11_poortvuur", naam="Het Poortvuur (plein)", vorm="rond", cx=5685, cz=-2926, straal=50, y=90),
                          dict(id="zone11_kudde", naam="weide van De Uitgeholde Kudde", vorm="rond", cx=kx, cz=kz, straal=kR, y=hy(kx, kz)),
                          dict(id="boomgaard_kruimelkuil", naam="boomgaard van Kruimelkuil (rijen kale bomen)", vorm="doos",
                               x1=L.BOOMGAARD[0] - L.BOOMGAARD[2] // 2, z1=L.BOOMGAARD[1] - L.BOOMGAARD[3] // 2,
                               x2=L.BOOMGAARD[0] + L.BOOMGAARD[2] // 2, z2=L.BOOMGAARD[1] + L.BOOMGAARD[3] // 2),
                          dict(id="zone11_rietkop", naam="De Rietkop (rotskop; trapje langs de overhang: land1)", vorm="rond", cx=rx, cz=rz,
                               straal=rR, y=pl["zone11_rietkop"][1])]
    for (gid, naam, cx, cz, R) in L.GORDEL:
        percelen["land2"].append(dict(id="zone11_" + gid, naam=naam, vorm="rond", cx=cx, cz=cz, straal=R, y=100))
    for (sid, naam, cx, cz, R) in L.STAD:
        percelen["land3"].append(dict(id={"grote_loket": "zone11_loket"}.get(sid, "zone11_" + sid), naam=naam, vorm="rond", cx=cx, cz=cz,
                                      straal=R, y=hy(cx, cz), plein=True))
    # the generic city plots: the blocks between the streets, per terrace
    perc = (kl == PL.KL["perceel"]) & (ring == 3) & mine
    lab, nl = label(perc)
    cnt = np.bincount(lab.ravel(), minlength=nl + 1)
    rr, tt = r_all, th_all
    stad_plots = []
    # centroid, bbox and level per plot
    idx = np.nonzero(perc)
    labs = lab[idx]
    sx = np.bincount(labs, weights=idx[0], minlength=nl + 1)
    sz = np.bincount(labs, weights=idx[1], minlength=nl + 1)
    hm = np.bincount(labs, weights=H[idx], minlength=nl + 1)
    xmin = np.full(nl + 1, 1e9)
    xmax = np.full(nl + 1, -1e9)
    zmin = np.full(nl + 1, 1e9)
    zmax = np.full(nl + 1, -1e9)
    np.minimum.at(xmin, labs, idx[0])
    np.maximum.at(xmax, labs, idx[0])
    np.minimum.at(zmin, labs, idx[1])
    np.maximum.at(zmax, labs, idx[1])
    straat = np.isin(kl, [PL.KL["straat"], PL.KL["plein"], PL.KL["poort"]]) & mine
    raakt = np.zeros(nl + 1, bool)
    for ax_ in (0, 1):
        for sh in (1, -1):
            nb_s = np.roll(straat, sh, ax_)
            nb_h = np.roll(H, sh, ax_)
            m = perc & nb_s & (np.abs(nb_h - H) <= .5)
            raakt[np.unique(lab[m])] = True
    orde = np.argsort(labs, kind="stable")
    ix_s, iz_s = idx[0][orde], idx[1][orde]
    starts = np.concatenate([[0], np.cumsum(np.bincount(labs, minlength=nl + 1))])
    for q in range(1, nl + 1):
        if cnt[q] < 40 or not raakt[q]:
            continue
        cx, cz = sx[q] / cnt[q] + X0, sz[q] / cnt[q] + Z0
        cel = slice(starts[q], starts[q] + cnt[q])                   # a real cell of the plot nearest its middle
        k_ = int(np.argmin(np.hypot(ix_s[cel] + X0 - cx, iz_s[cel] + Z0 - cz)))
        cx, cz = float(ix_s[cel][k_] + X0), float(iz_s[cel][k_] + Z0)
        rc, tc = V.polair(cx, cz)
        k_, y_, _ = V.stad_niveau(rc, tc)
        stad_plots.append(dict(id=f"stad_{int(k_)}_{int(round(float(tc) * 10))}", vorm="cellen", cx=int(cx), cz=int(cz), y=int(round(hm[q] / cnt[q])),
                               terras=int(k_), opp=int(cnt[q]), x1=int(xmin[q] + X0), z1=int(zmin[q] + Z0), x2=int(xmax[q] + X0),
                               z2=int(zmax[q] + Z0), hoek=round(float(tc), 1)))
    # the three buildings with an "old colour" and the Kleurkelder's bakery: the plots nearest the Plein van de Wachtrij / the Kleurkelder
    wx, wz = L.STAD[2][2], L.STAD[2][3]
    vrij = sorted(stad_plots, key=lambda e: math.hypot(e["cx"] - wx, e["cz"] - wz))
    for (oid, onaam), e in zip(L.OUDE_KLEUR, [q for q in vrij if math.hypot(q["cx"] - wx, q["cz"] - wz) > 40][:3]):
        e["rol"] = oid
        e["naam"] = onaam
    kk = min(stad_plots, key=lambda e: math.hypot(e["cx"] - kkx, e["cz"] - kkz))
    kk["rol"] = "kleurkelder"
    kk["naam"] = "De bakkerij met De Kleurkelder eronder"
    pl["zone11_kleurkelder"] = [kk["cx"], kk["y"] - 6, kk["cz"]]
    pl["zone11_kampvuur_kleurkelder"] = [kk["cx"] + 2, kk["y"] - 6, kk["cz"]]
    gebied("zone11_kleurkelder", vorm="rond", cx=kk["cx"], cz=kk["cz"], straal=16)
    percelen["land3"] += stad_plots
    percelen["land4"] += [
        dict(id="zone11_laatste_tree", naam=lt[1], vorm="rond", cx=lt[2], cz=lt[3], straal=lt[4], y=hy(lt[2], lt[3])),
        dict(id="zone11_vingerwacht", naam=vw[1] + " (eigen terras, 2 hoger)", vorm="rond", cx=vw[2], cz=vw[3], straal=vw[4], y=hy(vw[2], vw[3])),
        dict(id="zone11_kazerne", naam="De Grijpkazerne (strook tegen de burchtring)", vorm="ringstuk", r=list(kz_["r"]), th=list(kz_["th"]),
             y=pl["zone11_kazerne"][1]),
        dict(id="zone11_duimtoren", naam="De Duimtoren", vorm="rond", cx=int(V.P(dtr, dth)[0]), cz=int(V.P(dtr, dth)[1]), straal=dR,
             y=hy(*V.P(dtr, dth))),
        dict(id="zone11_trap", naam="De Hongertrappen (20 breed)", vorm="strook", punten=[[round(x), round(z)] for x, z in tas], half=L.TRAP_BREED / 2,
             overlopen=offer),
        dict(id="zone11_poortkamer", naam="De Poortkamer (achter De Duimpoort, ruw uitgehakt)", vorm="rond", cx=int(px), cz=int(pz), straal=14, y=150),
        dict(id="zone11_burcht", naam="Burcht Nooitgenoeg: ring r 118-156 y 146-212 (+ kantelen), 8 torens tot 240 (+ dak tot 250), troonburcht tot 306",
             vorm="ring", binnen=V.BURCHT["r0"], buiten=V.BURCHT["r1"]),
    ]
    # ---------------------------------------------------------------- write
    uit = {"_": "GENERATED by tools/vadsrijk/zone11/plekken11.py (z11 land): the land's real anchors, area shapes, walls and plots",
           "gebouwd": True, "plekken": dict(sorted(pl.items())), "gebieden": geb, "muren": muren}
    if kammen:
        uit["kammen"] = kammen
    uit["ringvorm"] = dict(midden=list(V.C), muren=V.R_MUUR, wiebel="r(th, n) = R[n] + 9 sin(3t + n) + 6 sin(5t + 2n) + 4 sin(9t + n/2), "
                           "t = th in radians, th 0 = east, 90 = north (z -), walls 1-3; Muur 4 = the castle ring r 118-156",
                           ringfunctie="tools/vadsrijk/zone11/vorm11.py ring_van(x, z) (1..4 land, 5 Burcht + Schaal)", burcht=V.BURCHT,
                           troon=V.TROON)
    uit["poorten"] = poorten
    uit["leidingen"] = {lid: dict(naam=q["naam"], spoor=q["rail"], stops=q["stops"], trappen=[i for i in q["info"] if i[0] == "trap"],
                                  hellingen=[i for i in q["info"] if i[0].startswith("helling")]) for lid, q in lgs.items()}
    uit["percelen"] = percelen
    os.makedirs(PLD, exist_ok=True)
    with open(os.path.join(PLD, "land.json"), "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(uit, indent=1) + "\n")
    print(f"plekken11: {len(pl)} places, {len(geb)} areas, {len(muren)} walls, kammen {len(kammen['punten']) if kammen else 0} points; "
          f"plots: " + ", ".join(f"{k_} {len(v)}" for k_, v in percelen.items()) + f"; landings {len(landingen)}")
    return uit


if __name__ == "__main__":
    main()
