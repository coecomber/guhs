"""Checks on a Venster (no tiles needed): walk without jumping, floating parts, deco without support, doors, anchors.

    import keuring
    R = keuring.keur(W, start=(x, y, z), doos=None, log=print)     # prints a report, returns a dict of findings
Walking = a survival player who only runs: every move changes the height by at most half a block (both ways, so there AND back);
2 free cells (3 where he steps up); doors/gates open, iron doors shut; chains, standing lanterns, rods and furniture block.
"""
import numpy as np
from scipy import ndimage
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import breadth_first_order, connected_components

PASS, SOLID, HALF, FENCE, STAIR, OBST, WATER = 0, 1, 2, 3, 4, 5, 6
PLANT = ("short_grass", "tall_grass", "fern", "tulip", "allium", "oxeye_daisy", "cornflower", "bluet", "petals", "poppy", "dandelion", "lily_of", "orchid",
         "wheat", "carrots", "potatoes", "beetroots", "vine", "glow_lichen", "dead_bush", "seagrass", "kelp", "lilac", "peony", "rose_bush", "sunflower",
         "bush", "wildflowers", "leaf_litter", "hanging_moss", "guhbloem", "sapling")


def klasse(s):
    n = s.split("[")[0].split(":")[1]
    if n in ("air", "cave_air", "light", "structure_void"):
        return PASS
    if n == "water":
        return WATER
    if n.endswith("_carpet") or n.endswith("tapijt") or "pressure_plate" in n or n.endswith("button") or "sign" in n or "banner" in n or n.endswith("rail"):
        return PASS
    if "wall_torch" in n or n in ("torch", "tripwire", "lever", "redstone_wire", "deurmat_welkom") or "vlaggetjes" in n or "slinger" in n or n == "ladder":
        return PASS
    if n.endswith("trapdoor") or n.endswith("_luik"):
        return PASS if "open=true" in s or "half=bottom" in s else SOLID
    if n == "iron_door":
        return OBST
    if n.endswith("_door") or n.endswith("_deur") or n.endswith("fence_gate") or n.endswith("_poortje"):
        return PASS
    if any(k in n for k in PLANT) and "block" not in n and "potted" not in n:
        return PASS
    if n.endswith("_slab") or n.endswith("_plaat"):
        return HALF if "type=bottom" in s else SOLID
    if n.endswith("_bed") or n.endswith("_kussen"):
        return HALF
    if n.endswith("_stairs") or n.endswith("_trap"):
        return STAIR if "half=bottom" in s else SOLID
    if n.endswith("_fence") or n.endswith("_wall") or n.endswith("_muur") or n.endswith("_hek"):
        return FENCE
    if "chain" in n or "lantern" in n or n.endswith("rod") or n.endswith("candle") or "pane" in n or n.endswith("bars") or "vadstouw" in n or "potted" in n \
            or n in ("bell", "anvil", "brewing_stand", "lectern", "campfire", "flower_pot", "cake", "grindstone", "stonecutter", "chest", "decorated_pot"):
        return OBST
    return SOLID


RI = ((1, 0), (-1, 0), (0, 1), (0, -1))
FC = {"east": 0, "west": 1, "south": 2, "north": 3}


class Lopen:
    """Stand places of the window and the graph of moves."""

    def __init__(self, W):
        self.W = W
        kl = np.array([klasse(s) for s in W.pal], np.uint8)
        fc = np.array([FC.get(s.split("facing=")[1].split(",")[0].rstrip("]"), 9) if "facing=" in s and klasse(s) == STAIR else 9 for s in W.pal], np.uint8)
        v = W.v
        k = kl[v]
        NX, NY, NZ = k.shape
        P = k == PASS
        Pu1, Pu2 = np.zeros_like(P), np.zeros_like(P)
        Pu1[:, :-1] = P[:, 1:]
        Pu2[:, :-2] = P[:, 2:]
        on = np.zeros_like(P)
        on[:, 1:] = (k == SOLID)[:, :-1]
        vol = on & P & Pu1
        half = ((k == HALF) | (k == STAIR)) & Pu1 & Pu2
        node = vol | half
        self.k, self.P = k, P
        self.n = np.argwhere(node)
        N = len(self.n)
        ids = np.full(k.shape, -1, np.int32)
        ids[self.n[:, 0], self.n[:, 1], self.n[:, 2]] = np.arange(N)
        self.ids = ids
        x, y, z = self.n.T
        L = 2 * y + half[x, y, z]
        self.L = L
        self.half = half
        f = np.where(k[x, y, z] == STAIR, fc[v[x, y, z]], 9)
        sa, sb, ja, jb = [], [], [], []
        for r, (dx, dz) in enumerate(RI):
            bx, bz = x + dx, z + dz
            ok = (bx >= 0) & (bx < NX) & (bz >= 0) & (bz < NZ)
            s0 = np.nonzero(ok)[0]
            for dc in (-1, 0, 1):
                yc = y[s0] + dc
                m = (yc >= 0) & (yc < NY)
                s = s0[m]
                t = ids[bx[s], yc[m], bz[s]]
                q = t >= 0
                s, t = s[q], t[q]
                # a stair has two levels: 2y + 1 at its front, 2y + 2 at its back (its sides have both)
                st_s, st_t = f[s] != 9, f[t] != 9
                ls_lo = L[s] + (st_s & (f[s] == r))
                ls_hi = L[s] + (st_s & (f[s] != (r ^ 1)))
                lt_lo = L[t] + (st_t & (f[t] == (r ^ 1)))
                lt_hi = L[t] + (st_t & (f[t] != r))
                # head room while stepping: the higher level + 1.8 in both columns
                hi = np.maximum(ls_lo, lt_lo)
                c = np.minimum((hi * 5 + 17) // 10, NY - 1)                  # floor(hi / 2 + 1.8 - eps)
                head = P[x[s], c, z[s]] & P[x[t], c, z[t]]
                good = (lt_lo - ls_hi <= 1) & (ls_lo - lt_hi <= 1) & head
                d = L[t] - L[s]
                j = (d <= 2) & (d >= -6) & ~good & P[x[s], np.minimum(L[t] // 2 + 1, NY - 1), z[s]]
                sa.append(s[good])
                sb.append(t[good])
                ja.append(s[j])
                jb.append(t[j])
        self.a, self.b = np.concatenate(sa), np.concatenate(sb)
        self.ja, self.jb = np.concatenate(ja), np.concatenate(jb)
        G = coo_matrix((np.ones(len(self.a), np.int8), (self.a, self.b)), shape=(N, N)).tocsr()
        self.G = G
        self.nc, self.lab = connected_components(G, directed=False)

    def node(self, p, zoek=1):
        i, j, kk = (int(p[q]) - self.W.o[q] for q in range(3))
        NX, NY, NZ = self.k.shape
        for dy in (0, 1, -1):
            if 0 <= i < NX and 0 <= j + dy < NY and 0 <= kk < NZ and self.ids[i, j + dy, kk] >= 0:
                return int(self.ids[i, j + dy, kk])
        if zoek:
            for dx in range(-zoek, zoek + 1):
                for dz in range(-zoek, zoek + 1):
                    for dy in (0, 1, -1):
                        a, b, c = i + dx, j + dy, kk + dz
                        if 0 <= a < NX and 0 <= b < NY and 0 <= c < NZ and self.ids[a, b, c] >= 0:
                            return int(self.ids[a, b, c])
        return -1

    def wereld(self, n):
        return tuple(int(q) + o for q, o in zip(self.n[n], self.W.o))


STEUN_ONDER = ("lantern[hanging=false", "_tulip", "poppy", "dandelion", "allium", "oxeye_daisy", "azure_bluet", "cornflower", "short_grass", "fern", "_carpet",
               "candle", "flower_pot", "potted_", "campfire", "_bed[", "cake", "torch[", "minecraft:torch", "_door[", "pressure_plate", "lily_of_the_valley", "sign[rotation",
               "red_mushroom", "brown_mushroom", "orchid", "rail[", "_petals", "decorated_pot", "anvil", "cauldron", "chest[", "lectern", "brewing_stand")


def keur(W, start, ankers=None, doos=None, log=print, kamers=12, los_min=1):
    """start = stand cell(s) of the entrance(s). Returns dict(los=.., steun=.., deuren=.., ankers=.., kamers=..)."""
    uit = {}
    L = Lopen(W)
    uit["lopen"] = L
    starts = [start] if not isinstance(start[0], (tuple, list)) else start
    s0 = [L.node(p) for p in starts]
    if min(s0) < 0:
        log("GEEN STAPLEK bij start", [p for p, n in zip(starts, s0) if n < 0])
    comp = {int(L.lab[n]) for n in s0 if n >= 0}
    if len(comp) > 1:
        log("ingangen niet met elkaar verbonden zonder springen:", len(comp))
    hoofd = np.isin(L.lab, list(comp))
    # jump reach for the diagnosis
    N = len(L.n)
    Gj = coo_matrix((np.ones(len(L.a) + len(L.ja), np.int8), (np.r_[L.a, L.ja], np.r_[L.b, L.jb])), shape=(N, N)).tocsr()
    spr = np.zeros(N, bool)
    for n in s0:
        if n >= 0:
            spr[breadth_first_order(Gj, n, return_predecessors=False)] = True
    log("staplekken %d, rennend bereikt %d, met springen %d" % (N, hoofd.sum(), spr.sum()))
    # ---- anchors
    mis = []
    for k, a in (ankers if ankers is not None else W.ankers).items():
        if k.startswith(("anker_", "z8_anker_", "z8_vaandel_")):
            continue
        n = L.node(a["p"], 0)
        if n < 0:
            mis.append((k, a["p"], "geen vloer/ruimte"))
        elif not hoofd[n]:
            mis.append((k, a["p"], "alleen met springen" if spr[n] else "onbereikbaar"))
    uit["ankers"] = mis
    log("ankers %d, fout %d" % (len(ankers if ankers is not None else W.ankers), len(mis)))
    for m in mis:
        log("   ANKER", *m)
    # ---- rooms that are not reached: covered, enclosed, >= 6 cells
    x, y, z = L.n.T
    lucht = W.v == 0
    dak = np.zeros(N, bool)
    NY = W.s[1]
    boven = np.maximum.accumulate((~lucht)[:, ::-1], axis=1)[:, ::-1]        # something at or above y
    dak = boven[x, np.minimum(y + 3, NY - 1), z]
    rest = ~hoofd & dak
    tel = np.bincount(L.lab[rest], minlength=L.nc)
    lijst = []
    for c in np.argsort(-tel)[:400]:
        if tel[c] < 6:
            break
        m = rest & (L.lab == c)
        lo, hi = L.n[m].min(0) + W.o, L.n[m].max(0) + W.o
        if doos and not (doos[0] <= lo[0] and hi[0] <= doos[2] and doos[1] <= lo[2] and hi[2] <= doos[3]):
            continue
        lijst.append((int(tel[c]), tuple(int(q) for q in lo), tuple(int(q) for q in hi), bool(spr[m].any())))
    uit["kamers"] = lijst
    log("overdekte vloeren niet rennend bereikt: %d" % len(lijst))
    for q in lijst[:kamers]:
        log("   VLOER %d cellen %s .. %s %s" % (q[0], q[1], q[2], "(met springen wel)" if q[3] else ""))
    # ---- floating parts
    vast = W.v != 0
    for i, s in enumerate(W.pal):
        if s.split("[")[0] == "minecraft:water":
            vast &= W.v != i
    lb, nl = ndimage.label(vast, np.ones((3, 3, 3), bool))
    grond = np.unique(lb[:, 0, :])
    tel = np.bincount(lb.ravel())
    tel[0] = 0
    tel[grond] = 0
    los = []
    obj = ndimage.find_objects(lb)
    for c in np.nonzero(tel >= los_min)[0]:
        sl = obj[c - 1]
        p = tuple(int(sl[q].start) + W.o[q] for q in range(3))
        if doos and not (doos[0] <= p[0] <= doos[2] and doos[1] <= p[2] <= doos[3]):
            continue
        ii = np.unique(W.v[sl][lb[sl] == c])
        los.append((int(tel[c]), p, [W.pal[i].split("[")[0].split(":")[1] for i in ii][:4]))
    los.sort(reverse=True)
    uit["los"] = los
    log("zwevende delen: %d" % len(los))
    for q in los[:15]:
        log("   ZWEEFT", *q)
    # ---- deco without support
    steun = []
    for i, s in enumerate(W.pal):
        hang = "hanging=true" in s
        onder = any(k in s for k in STEUN_ONDER) and "wall_" not in s and not hang and "potted" not in s.split("[")[0][:4]
        if not (hang or onder):
            continue
        q = np.argwhere(W.v == i)
        if not len(q):
            continue
        if hang:
            b = W.v[q[:, 0], np.minimum(q[:, 1] + 1, W.s[1] - 1), q[:, 2]]
        else:
            b = W.v[q[:, 0], np.maximum(q[:, 1] - 1, 0), q[:, 2]]
        for p, bb in zip(q, b):
            bs = W.pal[bb]
            fout = bb == 0 or bs.split("[")[0] == "minecraft:water" or (not hang and ("_carpet" in bs or "lantern" in bs or "_tulip" in bs))
            if not hang and "half=upper" in s:
                fout = "half=lower" not in bs
            if fout:
                steun.append((s.split("[")[0].split(":")[1], tuple(int(t) + o for t, o in zip(p, W.o)), bs.split("[")[0]))
    uit["steun"] = steun
    log("deco zonder steun: %d" % len(steun))
    for q in steun[:15]:
        log("   STEUN", *q)
    # ---- doors
    deur = []
    nd = 0
    D = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
    for i, s in enumerate(W.pal):
        n = s.split("[")[0]
        if not (n.endswith("_door") or n.endswith("_deur")) or "half=lower" not in s or n.endswith("iron_door") or n.endswith("trapdoor"):
            continue
        fx, fz = D[s.split("facing=")[1].split(",")[0].rstrip("]")]
        for p in np.argwhere(W.v == i):
            nd += 1
            zij = []
            for q in (1, -1):
                a, b = p[0] + fx * q, p[2] + fz * q
                if not (0 <= a < W.s[0] and 0 <= b < W.s[2]):
                    continue
                t = [L.ids[a, p[1] + dy, b] for dy in (0, -1, 1) if 0 <= p[1] + dy < W.s[1]]
                t = [c for c in t if c >= 0]
                zij.append(bool(t) and any(hoofd[c] for c in t))
            if not all(zij):
                deur.append((tuple(int(t) + o for t, o in zip(p, W.o)), n.split(":")[1], zij))
    uit["deuren"] = deur
    log("houten deuren %d, niet aan beide kanten rennend bereikt: %d" % (nd, len(deur)))
    for q in deur[:20]:
        log("   DEUR", *q)
    # ---- a step up of a full block inside the reached area (places where you must jump)
    h = hoofd[L.ja] & hoofd[L.jb] & (L.L[L.jb] - L.L[L.ja] == 2)
    uit["springen"] = int(h.sum())
    return uit


def water_open(W, log=print, maxn=10):
    """Water cells with air beside them (it would pour out when it updates)."""
    wi = [i for i, s in enumerate(W.pal) if s.split("[")[0] == "minecraft:water"]
    w = np.isin(W.v, wi)
    a = W.v == 0
    o = np.zeros_like(w)
    o[:-1] |= w[:-1] & a[1:]
    o[1:] |= w[1:] & a[:-1]
    o[:, :, :-1] |= w[:, :, :-1] & a[:, :, 1:]
    o[:, :, 1:] |= w[:, :, 1:] & a[:, :, :-1]
    o[:, 1:] |= w[:, 1:] & a[:, :-1]
    q = np.argwhere(o)
    log("water met open kant: %d" % len(q))
    for p in q[:maxn]:
        log("   WATER", tuple(int(t) + c for t, c in zip(p, W.o)))
    return len(q)
