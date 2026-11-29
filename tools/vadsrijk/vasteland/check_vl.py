"""Het Grote Vasteland: sanity check of the REAL tiles (after maak_vl + meng_vl). Writes tools/vadsrijk/vasteland/CHECK_VASTELAND.md.

  1. holes: mainland columns without any block (a hole into the void);
  2. seams: height steps across the zone-6 / zone-7 box edges and across every tile edge (land columns);
  3. routes: every road / bridge / tunnel / pass sample is standable, has 2 blocks of headroom, and every rise between two
     samples is at most a half step (slab) (user rule: run over it, never jump);
  4. rivers: every river sample is water at y 62 and connected to the open sea (4-connected at y 62; tiles that do not exist
     are the open sea of ZeeVulling); other closed water bodies are listed;
  5. the paradise ring: every column between its cliffs (outside the tunnels/pass) is high rock (>= 112); the Keizer wall:
     closed all round on land (>= 25 above the ground just inside the outline);
  6. the barrier shapes (Python mirror of VastelandVorm): the test spots of VastelandGameTests.
  2b. [113-land] exposed hollows ("you look into the abyss", test client 3 at 3776,-1152): across every tile edge, where one
     column's ground is higher than its neighbour's, the higher column must be solid from just above the neighbour's ground up
     to its own top (the tiles are hollowed inside: a missing side face shows the void); plus columns without any ground along
     the zone-box edges. Split by kind of edge: zone box <-> mainland, mainland <-> mainland, inside a zone.

Run from the project root:  python tools/vadsrijk/vasteland/check_vl.py   (~2-3 min, ~1.5 GB)
"""
import os
import sys
import time

import numpy as np
from scipy import ndimage

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "audit"))
import plan_vl as PL  # noqa: E402
import tegellezer as L  # noqa: E402

T = 64
MAP = os.path.join(VR, "..", "..", "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
X0, Z0, X1, Z1 = 3136, -4352, 7232, 320
NEGEER = {"air", "cave_air", "void_air", "barrier", "light", "structure_void"}
ZACHT = ("grass", "fern", "flower", "bush", "tulip", "daisy", "poppy", "dandelion", "orchid", "allium", "bluet", "petals", "lily",
         "sign", "torch", "seagrass", "kelp", "carpet", "vine", "rose", "sapling", "button", "dry_grass")


def zacht(n):
    k = n.split(":")[-1]
    return any(t in k for t in ZACHT) and k not in ("grass_block",)


GROND_NIET = ("leaves", "_log", "_wood", "fence", "_wall", "planks", "lantern", "sign", "bars", "pane", "door",
              "torch", "carpet", "rail", "chain", "campfire", "barrel", "wool", "lamp", "lantaarn", "hek", "vine", "_bed", "cake",
              "pot", "cauldron", "nest", "trapdoor", "button", "plate", "rod", "glass")


def grondachtig(n):
    k = n.split(":")[-1]
    return not any(t in k for t in GROND_NIET)


GAT = {}     # [113-land] (top ground y, bottom of the solid run under it) per column, filled by toplaag()


def toplaag():
    """Top solid y + id, whether y 62 is water, per column over the check box; missing tile = -9999."""
    W, H = X1 - X0, Z1 - Z0
    top = np.full((W, H), -9999, np.int16)
    w62 = np.zeros((W, H), bool)
    tegel_er = np.zeros((W // T, H // T), bool)
    gtop = np.full((W, H), -9999, np.int16)
    vanaf = np.full((W, H), -9999, np.int16)
    yy = np.arange(320, dtype=np.int16)[None, :, None]
    for tx in range(X0 // T, X1 // T):
        for tz in range(Z0 // T, Z1 // T):
            pad = os.path.join(MAP, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(pad):
                continue
            tegel_er[tx - X0 // T, tz - Z0 // T] = True
            pal, (xs, ys, zs, st) = L.lees(pad)
            naam = [p.split("[")[0] for p in pal]
            vast = np.array([n.split(":")[-1] not in NEGEER and not zacht(n) and "water" not in n for n in naam] + [False])
            water = np.array(["water" in n for n in naam] + [False])
            m = vast[st]
            t = np.full((T, T), -1, np.int16)
            np.maximum.at(t, (xs[m], zs[m]), ys[m].astype(np.int16))
            wm = water[st] & (ys == 62)
            wl = np.zeros((T, T), bool)
            wl[xs[wm], zs[wm]] = True
            sx, sz = tx * T - X0, tz * T - Z0
            top[sx:sx + T, sz:sz + T] = t
            w62[sx:sx + T, sz:sz + T] = wl
            # [113-land] the ground column: its top and the bottom of the unbroken solid run under it
            gr = np.array([v and grondachtig(n) for v, n in zip(vast[:-1], naam)] + [False])
            g = gr[st]
            vol = np.zeros((T, 320, T), bool)
            vol[xs[g], ys[g], zs[g]] = True
            heeft = vol.any(axis=1)
            gt = np.where(heeft, 319 - np.argmax(vol[:, ::-1, :], axis=1), -1).astype(np.int16)
            az = np.array(["flowering_azalea_leaves" in n for n in naam] + [False])[st]    # [116-piep] green patches IN the ledge wall's face
            vol[xs[az], ys[az], zs[az]] = True
            leeg = ~vol & (yy < gt[:, None, :])
            va = (np.where(leeg, yy, -1).max(axis=1) + 1).astype(np.int16)
            gtop[sx:sx + T, sz:sz + T] = gt
            vanaf[sx:sx + T, sz:sz + T] = np.where(heeft, va, -1)
            del vol, leeg
    GAT["top"], GAT["vanaf"] = gtop, vanaf
    return top, w62, tegel_er


def holle_naden(w62):
    """[113-land] Exposed hollows across tile edges (see 2b in the doc string): list of rows for the report."""
    gt, va = GAT["top"], GAT["vanaf"]
    W, H = gt.shape
    uit = {"zone": [], "vasteland": [], "binnen": []}
    leeg_rand = 0
    for as_ in (0, 1):
        if as_ == 0:
            idx = [i for i in range(1, W) if (i + X0) % T == 0]
            A = (gt[[i - 1 for i in idx]], va[[i - 1 for i in idx]], w62[[i - 1 for i in idx]])
            B = (gt[idx], va[idx], w62[idx])
            xa = np.array([i - 1 + X0 for i in idx])[:, None] + np.zeros((1, H), int)
            za = Z0 + np.arange(H)[None, :] + np.zeros((len(idx), 1), int)
            xb, zb = xa + 1, za
        else:
            idx = [k for k in range(1, H) if (k + Z0) % T == 0]
            A = (gt[:, [k - 1 for k in idx]], va[:, [k - 1 for k in idx]], w62[:, [k - 1 for k in idx]])
            B = (gt[:, idx], va[:, idx], w62[:, idx])
            xa = X0 + np.arange(W)[:, None] + np.zeros((1, len(idx)), int)
            za = np.array([k - 1 + Z0 for k in idx])[None, :] + np.zeros((W, 1), int)
            xb, zb = xa, za + 1
        ha, vaa, wa = A
        hb, vab, wb = B
        er = (ha > -9999) & (hb > -9999) & (ha >= 0) & (hb >= 0)
        # (a bridge over water: its deck/piers are no ground; skip a water column next to a high one = a bridge or a sea cliff
        # far above the water)
        er &= ~((wa & (hb > 70)) | (wb & (ha > 70)))
        gat_a = np.where(er & (ha > hb + 1), vaa - (hb.astype(np.int32) + 1), 0)
        gat_b = np.where(er & (hb > ha + 1), vab - (ha.astype(np.int32) + 1), 0)
        gat = np.maximum(np.maximum(gat_a, gat_b), 0)
        za_in = PL.in_zonedoos(xa, za)
        zb_in = PL.in_zonedoos(xb, zb)
        soort = np.where(za_in != zb_in, 0, np.where(za_in, 2, 1))
        leeg_rand += int((er & (za_in != zb_in) & (((ha < 0) & ~wa) | ((hb < 0) & ~wb))).sum())
        for g, s_, x, z, h1, h2 in zip(gat[gat >= 2], soort[gat >= 2], xa[gat >= 2], za[gat >= 2], ha[gat >= 2], hb[gat >= 2]):
            uit[("zone", "vasteland", "binnen")[int(s_)]].append((int(g), int(x), int(z), int(h1), int(h2)))
    return uit, leeg_rand


def kolom_blokken(cache, x, z):
    tx, tz = x // T, z // T
    k = (tx, tz)
    if k not in cache:
        pad = os.path.join(MAP, f"t_{tx}_{tz}.nbt")
        if not os.path.exists(pad):
            cache[k] = None
        else:
            pal, (xs, ys, zs, st) = L.lees(pad)
            kol = {}
            o = np.lexsort((ys, zs, xs))
            for a, b, y, s in zip(xs[o], zs[o], ys[o], st[o]):
                kol.setdefault((int(a), int(b)), {})[int(y)] = pal[s].split("[")[0] + ("|slab_bottom" if "type=bottom" in pal[s] else "")
            cache[k] = kol
        if len(cache) > 24:
            cache.pop(next(iter(cache)))
    kol = cache[k]
    if kol is None:
        return None
    return kol.get((x % T, z % T), {})


def sta(kol, hp):
    """Stand height near the road floor hp (floor block y + its height), or None."""
    for y in range(hp + 2, hp - 3, -1):
        b = kol.get(y)
        if b is None or zacht(b.split("|")[0]):
            continue
        n = b.split("|")[0].split(":")[-1]
        if n in NEGEER or "water" in n:
            continue
        boven = [kol.get(y + 1), kol.get(y + 2)]
        boven = [q for q in boven if q is None or "water" not in q]      # ([113-land] the waterfall curtain: you walk through)
        if any(q is not None and not zacht(q.split("|")[0]) and q.split("|")[0].split(":")[-1] not in NEGEER for q in boven):
            return None
        if "slab" in n or "stairs" in n:
            return y + 0.5
        if n == "dirt_path":
            return y + 0.9375
        if n.endswith("_wall") or n.endswith("fence"):
            return None
        return y + 1.0
    return None


def main():
    t0 = time.time()
    r = ["# CHECK_VASTELAND (generated by tools/vadsrijk/vasteland/check_vl.py)", ""]
    top, w62, tegel_er = toplaag()
    print(f"toplaag ({time.time() - t0:.0f} s)", flush=True)
    W, H = top.shape
    xs = X0 + np.arange(W)
    zs = Z0 + np.arange(H)
    # 1. holes
    lijst = PL.tegels()
    gaten = 0
    waar = []
    for tx, tz in lijst:
        sx, sz = tx * T - X0, tz * T - Z0
        if 0 <= sx < W and 0 <= sz < H:
            blok = top[sx:sx + T, sz:sz + T]
            m = (blok < 0) & ~w62[sx:sx + T, sz:sz + T]
            gaten += int(m.sum())
            waar += [(int(a) + tx * T, int(b) + tz * T) for a, b in zip(*np.nonzero(m))][:3]
    r += ["## 1. Holes", "", f"- mainland tiles: {len(lijst)}; columns without any block (and no water): **{gaten}**"
          + (f" at {waar[:8]}" if waar else ""), ""]
    # 2. seams
    r += ["## 2. Seams (land columns, |top step| across an edge)", ""]
    for naam, (bx0, bz0, bx1, bz1) in (("zone 6", PL.Z6), ("zone 7", PL.Z7)):
        stappen = []
        for kant, (a, b) in {"noord": ((bx0, bz0 - 1), (bx0, bz0)), "zuid": ((bx0, bz1), (bx0, bz1 + 1)),
                             "west": ((bx0 - 1, bz0), (bx0, bz0)), "oost": ((bx1, bz0), (bx1 + 1, bz0))}.items():
            if kant in ("noord", "zuid"):
                xr = np.arange(bx0, bx1 + 1)
                i = xr - X0
                h1, h2 = top[i, a[1] - Z0], top[i, b[1] - Z0]
                wa, wb = w62[i, a[1] - Z0], w62[i, b[1] - Z0]
            else:
                zr = np.arange(bz0, bz1 + 1)
                j = zr - Z0
                h1, h2 = top[a[0] - X0, j], top[b[0] - X0, j]
                wa, wb = w62[a[0] - X0, j], w62[b[0] - X0, j]
            land = (h1 >= 62) & (h2 >= 62) & ~wa & ~wb
            d = np.abs(h1.astype(int) - h2.astype(int))[land]
            if len(d):
                stappen.append(f"{kant}: {len(d)} land, max {d.max()}, >2: {(d > 2).sum()}, mean {d.mean():.2f}")
            else:
                stappen.append(f"{kant}: no land")
        r.append(f"- {naam}: " + "; ".join(stappen))
    # every tile edge inside the mainland (my own tiles)
    hz = top.astype(np.int32)
    land = (hz >= 62) & ~w62
    gx = np.abs(np.diff(hz, axis=0))
    gz = np.abs(np.diff(hz, axis=1))
    rx = (np.arange(1, W) + X0) % T == 0
    rz = (np.arange(1, H) + Z0) % T == 0
    lx = land[:-1] & land[1:]
    lz = land[:, :-1] & land[:, 1:]
    rand_x = gx[rx][lx[rx]]
    rand_z = gz[:, rz][lz[:, rz]]
    binnen_x = gx[~rx][lx[~rx]]
    r.append(f"- every tile edge (land): steps > 2: {(rand_x > 2).sum() + (rand_z > 2).sum()} of {len(rand_x) + len(rand_z)} "
             f"(inside tiles: {(binnen_x > 2).sum() / max(len(binnen_x), 1) * 100:.2f} % of the x-steps are > 2)")
    r.append("")
    holen, leeg_rand = holle_naden(w62)
    r += ["## 2b. Exposed hollows across tile edges (a hollow column side facing open air: the 'look into the abyss' seam)", "",
          f"- columns without any ground (and no water) along the zone-box edges: **{leeg_rand}**"]
    for k, naam in (("zone", "zone box <-> mainland"), ("vasteland", "mainland <-> mainland"), ("binnen", "inside a zone (its own tiles)")):
        lijst = sorted(holen[k], reverse=True)
        r.append(f"- {naam}: **{len(lijst)}** edge cells with a hole of >= 2 blocks" + (
            "; worst: " + ", ".join(f"{g} at ({x}, {z}) tops {a}/{b}" for g, x, z, a, b in lijst[:12]) if lijst else ""))
    r.append("")
    print(f"naden ({time.time() - t0:.0f} s)", flush=True)
    # 3. routes
    Wg = PL.wegen()
    cache = {}
    r += ["## 3. Routes (roads, bridges, tunnels, pass)", "", "| route | samples | standable | headroom/stand fails | rises > half step | worst |",
          "|---|---|---|---|---|---|"]
    fouten_tot = 0
    for wi, (naam, soort, hw, pts, _h) in enumerate(PL.WEGEN):
        m = np.nonzero(Wg["wid"] == wi)[0]
        prev = None
        vorige_trap = False
        n = ok = mis = stijg = 0
        ergst = (0, None)
        for j in m:
            x, z = int(np.floor(Wg["xz"][j][0])), int(np.floor(Wg["xz"][j][1]))
            if PL.in_zonevak(x // T, z // T) or in_paradijs(x, z):      # [116-piep] inside the basin: pp_check.py checks the paths
                prev = None
                continue
            kol = kolom_blokken(cache, x, z)
            n += 1
            s = sta(kol, int(Wg["hp"][j])) if kol is not None else None
            if s is None:
                mis += 1
                prev = None
                continue
            ok += 1
            trap = kol is not None and any("stairs" in (kol.get(q) or "") for q in range(int(Wg["hp"][j]) - 1, int(Wg["hp"][j]) + 3))
            if prev is not None and s - prev > (1.05 if (trap and vorige_trap) else 0.6):
                stijg += 1
                if s - prev > ergst[0]:
                    ergst = (s - prev, (x, z))
            prev = s
            vorige_trap = trap
        fouten_tot += mis + stijg
        r.append(f"| {naam} ({soort}) | {n} | {ok} | {mis} | {stijg} | {ergst[0]:.2f} at {ergst[1]} |")
    r.append("")
    print(f"routes ({time.time() - t0:.0f} s)", flush=True)
    # 4. rivers
    zee = w62 | (top == -9999)
    lab, nlab = ndimage.label(zee)
    rand = set(np.unique(np.r_[lab[0], lab[-1], lab[:, 0], lab[:, -1]]).tolist())
    rand |= set(np.unique(lab[top == -9999]).tolist())
    rand.discard(0)
    open_zee = np.isin(lab, list(rand))
    P, HW, RID, _ = PL.rivieren()
    r += ["## 4. Rivers (water at y 62, connected to the open sea)", "", "| river | samples (outside zone boxes) | water | connected |",
          "|---|---|---|---|"]
    for ri_, (naam, _b, _p) in enumerate(PL.RIVIEREN):
        p = P[RID == ri_]
        i = np.floor(p[:, 0]).astype(int) - X0
        k = np.floor(p[:, 1]).astype(int) - Z0
        binnen = (i >= 0) & (i < W) & (k >= 0) & (k < H)
        i, k = i[binnen], k[binnen]
        vrij = np.array([not PL.in_zonevak((a + X0) // T, (b + Z0) // T) and not in_paradijs(a + X0, b + Z0) for a, b in zip(i, k)], bool)
        i, k = i[vrij], k[vrij]
        r.append(f"| {naam} | {len(i)} | {w62[i, k].sum()} | {open_zee[i, k].sum()} |")
    dicht = [(int((lab == q).sum()), q) for q in range(1, nlab + 1) if q not in rand]
    dicht = sorted([d for d in dicht if d[0] >= 300], reverse=True)[:12]
    r.append("")
    r.append("- closed water bodies >= 300 columns (lakes/ponds, not rivers): " + (", ".join(
        f"{n} at ~({int(np.mean(np.nonzero(lab == q)[0])) + X0}, {int(np.mean(np.nonzero(lab == q)[1])) + Z0})" for n, q in dicht)
        or "none"))
    # straight water edges (artificial coasts / channels): a run of > 40 land cells along x or z that all have water on the same side
    nat = (top >= 0) & ~w62 & (top < 100)              # (not under the ring: the tunnel culvert)
    # not the cities' own canals deep inside zone 6/7 (more than 120 blocks from their box edge)
    GX, GZ = np.meshgrid(xs, zs, indexing="ij")
    for b in (PL.Z6, PL.Z7):
        nat &= ~((GX > b[0] + 120) & (GX < b[2] - 120) & (GZ > b[1] + 120) & (GZ < b[3] - 120))
    del GX, GZ
    water_ = w62 | (top == -9999)
    lijnen = []
    for naam, buur, as_ in (("noord", np.roll(water_, 1, axis=1), 0), ("zuid", np.roll(water_, -1, axis=1), 0),
                            ("west", np.roll(water_, 1, axis=0), 1), ("oost", np.roll(water_, -1, axis=0), 1)):
        m = nat & buur
        arr = m if as_ == 0 else m.T
        for j in range(arr.shape[1]):
            kol = arr[:, j]
            if kol.sum() < 41:
                continue
            d = np.diff(np.r_[0, kol.astype(np.int8), 0])
            st, en = np.nonzero(d == 1)[0], np.nonzero(d == -1)[0]
            for a0, a1 in zip(st, en):
                if a1 - a0 > 40:
                    if as_ == 0:
                        lijnen.append((a1 - a0, naam, (int(a0 + X0), int(j + Z0)), (int(a1 + X0), int(j + Z0))))
                    else:
                        lijnen.append((a1 - a0, naam, (int(j + X0), int(a0 + Z0)), (int(j + X0), int(a1 + Z0))))
    lijnen.sort(reverse=True)
    r.append(f"- straight water edges > 40 blocks (coast/river/canal, land side + water side): **{len(lijnen)}**"
             + "".join(chr(10) + f"  - {n} blocks, water {k}, {a_} .. {b_}" for n, k, a_, b_ in lijnen[:25]))
    r.append("")
    print(f"rivieren ({time.time() - t0:.0f} s)", flush=True)
    # 5. ring + Keizer wall
    XX, ZZ = np.meshgrid(xs[::2], zs[::2], indexing="ij")
    sel = (np.abs(XX - PL.RING_CX) < 560) & (np.abs(ZZ - PL.RING_CZ) < 560)
    rr, ri, ro = PL.ring_maat(XX[sel], ZZ[sel])
    band = (rr > ri + PL.RING_MARGE) & (rr < ro - PL.RING_MARGE)
    hx = top[::2, ::2][sel][band]
    gang = gangen_python()
    px, pz = XX[sel][band], ZZ[sel][band]
    in_gang = np.array([any(g(x, 0, z) for g in gang) for x, z in zip(px, pz)], bool)
    # [116-piep] the inside of the ring is stepped with ledges: the first face ends at y >= 88, every next ledge is higher (the whole
    # wall and the barrier: tools/vadsrijk/piep/pp_check.py)
    richel = (rr - ri)[band] < 16
    laag = (hx < np.where(richel, 88, 112)) & ~in_gang
    r += ["## 5. The paradise ring + the Keizer wall", "",
          f"- ring columns between the cliffs (every 2nd block): {band.sum()}, in a tunnel/pass corridor: {in_gang.sum()}, "
          f"LOW (< 112, ledges < 88) outside the corridors: **{laag.sum()}**" + (f" e.g. {list(zip(px[laag][:5].astype(int), pz[laag][:5].astype(int)))}"
                                                                    if laag.any() else ""),
          f"- ring lowest top outside corridors: {hx[~in_gang].min() if (~in_gang).any() else '-'}"]
    dichtp, pad, boom, poly = PL.keizer()
    cx, cz = 6250, -3150
    fout = 0
    n = 0
    G = PL.grof()
    for x, z in dichtp[::2]:
        l = np.hypot(cx - x, cz - z)
        ix, iz = x + (cx - x) / l * 3, z + (cz - z) / l * 3
        if PL.monster(G["C"], np.array([[ix]]), np.array([[iz]]))[0, 0] < 0:
            continue
        a, b = int(ix) - X0, int(iz) - Z0
        grond = PL.kolom(np.array([[ix + (x - cx) / l * 12]]), np.array([[iz + (z - cz) / l * 12]]))["h"][0, 0]
        n += 1
        if top[a, b] < grond + 20:
            fout += 1
    r.append(f"- Keizer wall: {n} outline points on land, wall lower than the ground 12 blocks outside + 20: **{fout}**")
    r.append("")
    # 6. barrier mirror
    r += ["## 6. Barrier shapes (Python mirror of VastelandVorm)", ""]
    for naam, (x, y, z), verwacht in (("bridge", (3880, 67, -1390), False), ("basin", (4950, 66, -1250), False),
                                      ("ring crest", (4950, 224, -1774), True), ("west tunnel", (4550, 66, -1399), False),
                                      ("above west tunnel", (4550, 217, -1399), True), ("south tunnel", (4950, 77, -1000), False),
                                      ("pass", (5170, 115, -1730), False), ("Keizer centre", (6250, 146, -3150), True)):
        v = verboden(x, y, z, gang)
        r.append(f"- {naam} ({x}, {y}, {z}): {'verboden' if v else 'vrij'} {'OK' if v == verwacht else '**FOUT**'}")
    r.append("")
    with open(os.path.join(HIER, "CHECK_VASTELAND.md"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(r))
    print("\n".join(r))
    print(f"check_vl klaar ({time.time() - t0:.0f} s)")


def in_paradijs(x, z):
    """[116-piep] Inside the basin (its own path network replaces the plan's roads and the old Paradijsbeek line)."""
    rr, ri, _ = PL.ring_maat(np.array([float(x)]), np.array([float(z)]))
    return bool(rr[0] < ri[0] - 15)


def gangen_python():
    """The corridors exactly like java_vl writes them (VastelandVorm.GANGEN)."""
    sys.path.insert(0, HIER)
    import java_vl
    uit = []
    for naam, gx, gz, half, top in java_vl.gangen():
        def f(x, y, z, gx=gx, gz=gz, half=half, top=top):
            if y > top:
                return False
            for i in range(len(gx) - 1):
                ax, az, bx, bz = gx[i], gz[i], gx[i + 1], gz[i + 1]
                vx, vz = bx - ax, bz - az
                l2 = vx * vx + vz * vz
                t = 0 if l2 <= 0 else max(0, min(1, ((x - ax) * vx + (z - az) * vz) / l2))
                if (ax + t * vx - x) ** 2 + (az + t * vz - z) ** 2 <= half * half:
                    return True
            return False
        uit.append(f)
    return uit


def verboden(x, y, z, gang):
    if PL.keizer()[1].contains_point((x, z)):
        return True
    rr, ri, ro = PL.ring_maat(np.array([x], float), np.array([z], float))
    if ri[0] + PL.RING_MARGE < rr[0] < ro[0] - PL.RING_MARGE:
        return not any(g(x, y, z) for g in gang)
    return False


if __name__ == "__main__":
    main()
