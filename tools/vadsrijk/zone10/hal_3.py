"""Zone 10, slice hal3: Dieptal, the old miners' town (BOUWPLAN10 2.4), built on the land's tiles.

python tools/vadsrijk/zone10/hal_3.py [--droog] [--geen-pass] [--geen-licht]

Starts every run from the LAND's tiles (git BASIS, see hal_3_wereld), so it is rerunnable and idempotent, and writes only the tiles of the
hall-3 box that differ from the land; then verbind + vrijpad on them. Also writes data/guhs/vadsrijk/zone10/plekken/hal3.json and runs the
checks (hal_3_check: walking without a jump from both galleries to every anchor, light >= 7 on every reached floor cell) into
tools/vadsrijk/_cache/hal3_rapport.txt.

Parts: hal_3_baan (De Lorrietoren + the Lorrierace rails on trestles), hal_3_paden (ramps in half steps), hal_3_dorp (ploeghuis + De
Gelukswand, smidse, houses, shafts, Schacht 13, Spaarschacht), hal_3_put (De Put, Schacht Nul, station, gallery 3-5, terrace dressing),
hal_3_schacht (De Lichtschacht, De Platte Top).
"""
import argparse
import json
import os
import subprocess
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import hal_3_wereld as HW  # noqa: E402
import hal_3_kit as K  # noqa: E402
import hal_3_baan as BA  # noqa: E402
import hal_3_paden as PA  # noqa: E402
import hal_3_dorp as D  # noqa: E402
import hal_3_put as PU  # noqa: E402
import hal_3_schacht as S  # noqa: E402
import hal_3_check as C  # noqa: E402
import vorm10 as V  # noqa: E402

VR = os.path.dirname(HIER)
PLEKKEN = os.path.join(HW.ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken", "hal3.json")
RAPPORT = os.path.join(VR, "_cache", "hal3_rapport.txt")
ZADEN = [(5145, 60, -2931), (5110, 40, -2990), (5180, 90, -2850)]
# boxes of other slices inside our tiles: the kerker's Schacht Nul passage (diepemijn.poort: De Mijnpoort + the door + the cage box). Stamped as is;
# our skin, hollowing and hidden lights stay out of them.
VREEMD = [(5100, 5114, 18, 41, -3046, -3018)]
BRONNEN = [(5182, 82, -2822), (5114, 70, -3122)]      # the gallery 2-3 and 3-5 ends (Z10 GAL)

# (wall s, riser R, level L, a, number) of the numbered shafts; houses (s, R, L, a)
SCHACHTEN = [(1, 36, 46, -40, 1), (1, 36, 46, 10, 2), (1, 46, 58, -60, 3), (1, 46, 58, 52, 4), (1, 56, 70, -40, 5), (1, 66, 82, -36, 6),
             (-1, 36, 46, -60, 7), (-1, 36, 46, 30, 8), (-1, 46, 58, -30, 9), (-1, 46, 58, 20, 10), (-1, 56, 70, -46, 11), (-1, 66, 82, 40, 12)]
HUIZEN = [(-1, 66, 82, 28), (-1, 56, 70, -12), (-1, 56, 70, 6), (-1, 56, 70, 22), (-1, 46, 58, -50), (-1, 46, 58, 0),
          (1, 56, 70, -28), (1, 56, 70, 28), (1, 66, 82, -22), (1, 46, 58, 0)]


def vrij_voor(B, s, R, a, half):
    """no ramp on this riser around a, and the riser face is not yet built over."""
    for (hs, hR, hL, a0, a1) in B.hellingen.values():
        if hs == s and hR == R and min(a0, a1) - 4 - half <= a <= max(a0, a1) + 4 + half:
            return False
    for da in range(-half, half + 1):
        for dd in range(-1, 4):
            x, z = K.xz(a + da, s * (R + dd))
            for y in range(K.niveau(s * (R - 1)), K.niveau(s * (R - 1)) + 5):
                if B.W.gebouwd[x - HW.X1, y - HW.Y1, z - HW.Z1]:
                    return False
    return True


def bouw(args):
    t0 = time.time()
    W = HW.Vol()
    W.open_lucht(ZADEN)
    v0 = W.v.copy()
    B = K.Bouw(W)
    BA.sporen(B)
    PU.schacht_nul(B)
    BA.toren(B)
    PA.hellingen(B)
    D.ploeghuis(B)
    D.kampvuur_en_koor(B, B.ploeg)
    D.smidse(B)
    D.spaarschacht(B)
    D.schacht13(B)
    for (s, R, L, a, nr) in SCHACHTEN:
        if vrij_voor(B, s, R, a, 4):
            D.schacht(B, a, s, R, L, nr)
        else:
            B.notities.append(f"shaft {nr}: no room at a {a} (ramp or building)")
    for i, (s, R, L, a) in enumerate(HUIZEN):
        if vrij_voor(B, s, R, a, 5):
            D.huis(B, a, s, R, L, i)
        else:
            B.notities.append(f"house {i}: no room at a {a}")
    PU.put(B)
    PU.station(B)
    PU.galerij35(B)
    S.lichtschacht(B)
    S.schachthuis(B)
    S.platte_top(B)
    BA.lorriebaan(B)
    PU.terras_rails(B)
    verhaalplekken(B)
    PU.karren(B)
    PU.kristallen(B)
    ertsplekken(B)
    PU.persleiding(B)
    uitkijk(B)
    PU.lantaarns(B)
    huid(W, v0)
    print(f"hal3: built in {time.time() - t0:.0f} s", flush=True)
    return W, B, v0


def verhaalplekken(B):
    """the story's spots of hall 3 that are not set by a building (VERHAAL10; verhaal slice EIGEN ids, exact here)."""
    G = B.smid
    B.plek("zone10_kar_1", *G.wereld(-3, 7, 0))
    B.plek("zone10_lunch_1", *G.wereld(-2, -5, 0))
    B.plek("zone10_opateken_3", *G.wereld(-1, 6, 1))
    P = B.ploeg
    B.plek("zone10_kar_3", *P.wereld(-3, -12, 0))


def ertsplekken(B):
    """the five 'zingend erts' finds on crystal veins of terraces 70..94 (di2), at the stand spot in front of the vein."""
    kp = B.kristalplekken
    keuze = []
    for (L, kant) in ((70, "E"), (82, "E"), (82, "W"), (94, "W"), (70, "W")):
        for q in kp:
            if q[1] == L and q[3] == kant and q not in keuze:
                keuze.append(q)
                break
    for i, q in enumerate(keuze, 1):
        B.plek(f"zone10_erts_{i}", q[0], q[1], q[2])
    B.erts_reserve = [q for q in kp if q not in keuze]


def uitkijk(B):
    """De Bovenste Trede: a balcony on the west terrace 94 looking over the terraces, De Put and the carts."""
    W = B.W
    s = 1
    pts = []
    for a in range(-22, -17):
        for b in (65.5, 64.5, 63.5):
            pts.append(K.xz(a, s * b))
    for (x, z) in set(pts):
        W.zet(x, 93, z, "spruce_planks")
        W.vul(x, 94, z, x, 96, z, "air")
        B.route.add((x, 94, z))
    for (x, z) in set(pts):
        a, b = K.ab(x, z)
        if b < 63.9 or a < -21.6 or a > -18.4:
            W.zet(x, 94, z, "spruce_fence")
    # struts under it into the riser
    for a in (-21, -19):
        x, z = K.xz(a, 63.5)
        for y in (91, 92):
            W.zet(x, y, z, "stripped_spruce_log[axis=y]")
    x, z = K.xz(-20, 65.5)
    B.plek("zone10_bovenste_trede", x, 94, z)


def vreemd_masker(W):
    m = np.zeros(W.v.shape, bool)
    for (x1, x2, y1, y2, z1, z2) in VREEMD:
        m[x1 - HW.X1:x2 - HW.X1 + 1, y1 - HW.Y1:y2 - HW.Y1 + 1, z1 - HW.Z1:z2 - HW.Z1 + 1] = True
    return m


def in_vreemd(x, y, z):
    return any(x1 <= x <= x2 and y1 <= y <= y2 and z1 <= z <= z2 for (x1, x2, y1, y2, z1, z2) in VREEMD)


def opaak_lut(pal):
    op, _, _, _, _ = C.soorten(pal)
    return op


def huid(W, v0):
    """close every cut into the rock: untouched void cells next to visible space become rock (the material of the nearest old skin block);
    then hollow again where something changed (only blocks with a see-through neighbour stay)."""
    from scipy.ndimage import binary_dilation
    op = opaak_lut(W.pal)
    U = W.leegte & ~W.gebouwd
    T = ~op[W.v]
    zicht = T & ~U
    buur = binary_dilation(zicht, structure=np.array([[[0, 0, 0], [0, 1, 0], [0, 0, 0]], [[0, 1, 0], [1, 1, 1], [0, 1, 0]],
                                                      [[0, 0, 0], [0, 1, 0], [0, 0, 0]]], bool))
    # only next to what we built or cut (the land's own shell is never touched, also not where our box cuts through another hall)
    bij_ons = binary_dilation(W.gebouwd, iterations=2)
    vul = U & buur & bij_ons & ~vreemd_masker(W)
    op0 = op[v0]
    offs = sorted(((dx, dy, dz) for dx in range(-3, 4) for dy in range(-3, 4) for dz in range(-3, 4) if (dx, dy, dz) != (0, 0, 0)),
                  key=lambda q: q[0] * q[0] + q[1] * q[1] + q[2] * q[2])
    gekozen = np.zeros(W.v.shape, np.uint16)
    steen = W.id("stone")
    nx, ny, nz = W.v.shape
    for (i, j, k) in zip(*np.nonzero(vul)):
        g = steen
        for (dx, dy, dz) in offs:
            p, q, r = i + dx, j + dy, k + dz
            if 0 <= p < nx and 0 <= q < ny and 0 <= r < nz and op0[p, q, r]:
                g = v0[p, q, r]
                break
        gekozen[i, j, k] = g
    W.v[vul] = gekozen[vul]
    print(f"hal3: skin {int(vul.sum())} cells", flush=True)
    # hollow where changed
    veranderd = (W.v != v0)
    zone = binary_dilation(veranderd, iterations=1)
    op = opaak_lut(W.pal)
    occ = op[W.v]
    inn = occ.copy()
    inn[0, :, :] = inn[-1, :, :] = False
    inn[:, 0, :] = inn[:, -1, :] = False
    inn[:, :, 0] = inn[:, :, -1] = False
    inn[1:-1, 1:-1, 1:-1] &= occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & occ[1:-1, 2:, 1:-1] & occ[1:-1, 1:-1, :-2] & \
        occ[1:-1, 1:-1, 2:]
    weg = inn & zone & ~vreemd_masker(W)
    W.v[weg] = 0
    print(f"hal3: hollowed {int(weg.sum())} hidden blocks", flush=True)


DEURDOZEN = [(5086, 5092, 58, 63, -2944, -2938), (5109, 5113, 34, 37, -3017, -3015)]   # puin, Schacht Nul (Z10Barrieres): no hidden lights


def hal_masker(x, y, z):
    if in_vreemd(x, y, z) or any(x1 <= x <= x2 and y1 <= y <= y2 and z1 <= z <= z2 for (x1, x2, y1, y2, z1, z2) in DEURDOZEN):
        return False
    if abs(x - S.CX) <= 5 and abs(z - S.CZ) <= 5:
        return True
    a, b = K.ab(x, z)
    return (a / 125.0) ** 2 + (b / 75.0) ** 2 <= 1 or (V.GAL[2]["A"][0] - 20 <= x <= V.GAL[2]["A"][0] + 20 and V.GAL[2]["B"][1] + 6 <= z <= V.GAL[2]["A"][1] + 6)


def schrijf_tegels(W, v0, droog):
    import verbind as VB
    import nbtsnel
    TG = VB._Tegels(HW.CACHE)
    uit = []
    for t in HW.tegels():
        p = HW.basis_pad(t)
        d = TG.dicht(t)
        if d is None:
            continue
        x0, z0 = t[0] * 64, t[1] * 64
        a0, a1 = max(x0, HW.X1), min(x0 + 64, HW.X2)
        c0, c1 = max(z0, HW.Z1), min(z0 + 64, HW.Z2)
        nieuw = W.v[a0 - HW.X1:a1 - HW.X1, :, c0 - HW.Z1:c1 - HW.Z1]
        oud = v0[a0 - HW.X1:a1 - HW.X1, :, c0 - HW.Z1:c1 - HW.Z1]
        mijn_be = {k: v for k, v in W.be.items() if x0 <= k[0] < x0 + 64 and z0 <= k[2] < z0 + 64}
        if np.array_equal(nieuw, oud) and not mijn_be:
            # unchanged from the land: make sure the land's tile is back (an earlier run may have written it)
            doel = os.path.join(HW.TEGELS, f"t_{t[0]}_{t[1]}.nbt")
            if not droog and (not os.path.exists(doel) or open(doel, "rb").read() != open(p, "rb").read()):
                import shutil
                shutil.copyfile(p, doel)
            continue
        # the tile in OUR palette: the base tile (global palette of TG) mapped to W ids, the box part replaced
        kaart = np.array([W.id(s) for s in TG.pal], np.uint16)
        vol = kaart[d]
        vol[a0 - x0:a1 - x0, :, c0 - z0:c1 - z0] = nieuw
        extra = {}
        for k, raw in TG.nbt(t).items():
            if W.pal[vol[k]] == TG.pal[d[k]]:
                extra[k] = raw
        for (x, y, z), be in mijn_be.items():
            if vol[x - x0, y, z - z0] != 0:
                extra[(x - x0, y, z - z0)] = be
        uit.append(t)
        if droog:
            continue
        xs, ys, zs = np.nonzero(vol)
        ids = vol[xs, ys, zs]
        gebruikt, inv = np.unique(ids, return_inverse=True)
        palette = [VB.splits(W.pal[i]) for i in gebruikt]
        nbtsnel.schrijf(os.path.join(HW.TEGELS, f"t_{t[0]}_{t[1]}.nbt"), (64, 320, 64), palette, xs.astype(np.int32), ys.astype(np.int32),
                        zs.astype(np.int32), inv.astype(np.int32), extra or None)
    return uit


def schrijf_plekken(B):
    plekken = {k: list(v) for k, v in sorted(B.plekken.items())}
    dorp = [B.plekken[k] for k in ("zone10_ploeghuis", "zone10_gelukswand", "zone10_smidse", "zone10_koor_plek", "zone10_kampvuur_dieptal",
                                    "zone10_emmentaler", "zone10_kar_3", "zone10_mijnbel", "zone10_hamerteen", "zone10_mozzarel")]
    cx = round(sum(q[0] for q in dorp) / len(dorp))
    cz = round(sum(q[2] for q in dorp) / len(dorp))
    r = int(max(np.hypot(q[0] - cx, q[2] - cz) for q in dorp)) + 6
    gebieden = [{"id": "zone10_dorp_dieptal", "vorm": "rond", "cx": cx, "cz": cz, "straal": r, "minY": 66, "maxY": 112, "soort": "stad", "lv": [86, 86],
                 "hal": 3, "biome": "holleberg"}]
    d = {"_": "GENERATED by tools/vadsrijk/zone10/hal_3.py (z10 hal3): the real anchors of Dieptal, De Lichtschacht and De Platte Top",
         "gebouwd": True, "plekken": plekken, "gebieden": gebieden}
    with open(PLEKKEN, "w", encoding="utf-8", newline="\n") as f:
        json.dump(d, f, ensure_ascii=False, indent=1)
        f.write("\n")
    return d


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--geen-pass", action="store_true")
    ap.add_argument("--geen-licht", action="store_true")
    a = ap.parse_args()
    W, B, v0 = bouw(a)
    rap = list(B.notities)
    regels, bereikt, kn, idx, y0, fout = C.loop(W, B.plekken, BRONNEN)
    # a crystal-vein find that is not reached gets the next vein that is
    los = [k for k in B.plekken if k.startswith("zone10_erts_") and any(("NOT REACHED " + k + " ") in r or ("AT " + k + " ") in r for r in regels)]
    for k in los:
        for q in list(B.erts_reserve):
            n = C.knoop_bij(idx, y0, q[0], q[1], q[2], r=2, dy=2)
            if n >= 0 and bereikt[n]:
                B.plek(k, q[0], q[1], q[2])
                B.erts_reserve.remove(q)
                break
    if los:
        regels, bereikt, kn, idx, y0, fout = C.loop(W, B.plekken, BRONNEN)
    if not a.geen_licht:
        n, rest = C.verlicht(W, B, kn, bereikt, hal_masker)
        rap.append(f"light: {n} hidden light blocks; still darker than 7: {len(rest)} cells {rest[:8]}")
    rap += regels
    # the per-player door boxes stay free air (Z10Barrieres: puin 5086..5092 x -2944..-2938 x 58..63, Schacht Nul 5109..5113 x -3017..-3015 x 34..37)
    for (naam, x1, x2, y1, y2, z1, z2) in (("zone10_puin", 5086, 5092, 58, 63, -2944, -2938), ("zone10_schacht_nul", 5109, 5113, 34, 37, -3017, -3015)):
        vol = [(x, y, z, W.get(x, y, z)) for x in range(x1, x2 + 1) for y in range(y1, y2 + 1) for z in range(z1, z2 + 1)
               if W.v[x - HW.X1, y - HW.Y1, z - HW.Z1] != v0[x - HW.X1, y - HW.Y1, z - HW.Z1]]
        rap.append(f"door box {naam}: {len(vol)} cells changed by us {vol[:4]}")
    geschreven = schrijf_tegels(W, v0, a.droog)
    rap.append(f"tiles written: {len(geschreven)} {geschreven}")
    if not a.droog:
        schrijf_plekken(B)
        rap.append(f"plekken: {len(B.plekken)} anchors -> {os.path.relpath(PLEKKEN, HW.ROOT)}")
        rap.append("gelukswand niches (n: x,y,z): " + "; ".join(f"{n}: {x},{y},{z}" for n, (x, y, z) in B.gelukswand))
    os.makedirs(os.path.dirname(RAPPORT), exist_ok=True)
    with open(RAPPORT, "w", encoding="utf-8") as f:
        f.write("\n".join(rap) + "\n")
    print("\n".join(rap))
    if not a.droog and not a.geen_pass and geschreven:
        alleen = ";".join(f"{x},{z}" for x, z in geschreven)
        for script in ("verbind.py", "vrijpad.py"):
            print("pass", script, flush=True)
            subprocess.run([sys.executable, os.path.join(VR, script), "--alleen", alleen], check=False)


if __name__ == "__main__":
    main()
