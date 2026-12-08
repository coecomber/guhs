"""Zone 11 Het Keizerrijk: the structures of the land (no village/city buildings): the six Vadsleidingen (pipe, trestles, the
draisine track on top, crossing stairs, ramps at the camps and stations, grilles where they pass a wall, intakes and spouts), the
bare pale trees of land I, Kaarsvet's cellar shell. The walls, gates and the Burcht are formulas evaluated per tile in maak11.

Everything is deterministic (hash noise, no random state), so a rerun writes the same blocks.
"""
import math
import os
import sys

import numpy as np
from scipy.ndimage import maximum_filter, uniform_filter1d
from scipy.spatial import cKDTree

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "zone10"))
import vorm11 as V  # noqa: E402
import lay11 as L  # noqa: E402
from ruis10 import hash3  # noqa: E402

RICHT = {(1, 0): "east", (-1, 0): "west", (0, -1): "north", (0, 1): "south"}


def rail_staat(vorm):
    return f"rail[shape={vorm},waterlogged=false]"


def trap_staat(mat, facing):
    return f"{mat}[facing={facing},half=bottom,shape=straight,waterlogged=false]"


class Leiding:
    """one Vadsleiding: the 4-connected track path, its levels, and its blocks."""

    def __init__(self, lid, naam, pts, soort, plan):
        self.id, self.naam, self.soort = lid, naam, soort
        self.plan = plan
        self.X0, self.Z0 = int(plan["x0"]), int(plan["z0"])
        self.pts = self.verleng(list(pts), soort)
        self.pad()
        self.niveaus()

    # -------------------------------------------------------------- helpers on the plan
    def bij(self, naam, x, z):
        a = self.plan[naam]
        i = np.clip(np.asarray(x, int) - self.X0, 0, a.shape[0] - 1)
        j = np.clip(np.asarray(z, int) - self.Z0, 0, a.shape[1] - 1)
        return a[i, j]

    def verleng(self, pts, soort):
        """start: back into the rock (mountain / Kammen) until buried, or back to the water's edge (intake)."""
        (ax, az), (bx, bz) = pts[0], pts[1]
        L_ = math.hypot(bx - ax, bz - az)
        ux, uz = (ax - bx) / L_, (az - bz) / L_
        g0 = float(self.bij("H", ax, az))
        self.inlaat = None
        if soort in ("berg", "kam"):
            nodig = g0 + L.LEIDING_VRIJ + 2 * L.LEIDING_R + 4
            for k in range(1, 160):
                x, z = ax + ux * k, az + uz * k
                hoog = float(self.bij("t0", x, z)) if not self.bij("mine", x, z) else float(self.bij("H", x, z))
                if hoog >= nodig + 2:
                    return [(x + ux * 3, z + uz * 3)] + pts
            return pts
        # intake: walk back until the next column is water / not ours, stop on the last dry column of ours
        last = (ax, az)
        for k in range(1, 200):
            x, z = ax + ux * k, az + uz * k
            if not self.bij("mine", x, z) or float(self.bij("H", x, z)) <= 64:
                break
            last = (x, z)
        self.inlaat = last
        return [last] + pts

    def pad(self):
        """the polyline as a 4-connected chain of cells (no diagonal moves)."""
        cel = []
        for (ax, az), (bx, bz) in zip(self.pts[:-1], self.pts[1:]):
            n = int(math.hypot(bx - ax, bz - az) * 4) + 1
            for k in range(n + 1):
                x, z = ax + (bx - ax) * k / n, az + (bz - az) * k / n
                c = (int(math.floor(x)), int(math.floor(z)))
                if not cel or c != cel[-1]:
                    if cel and abs(c[0] - cel[-1][0]) + abs(c[1] - cel[-1][1]) == 2:
                        cel.append((c[0], cel[-1][1]))
                    elif cel and abs(c[0] - cel[-1][0]) + abs(c[1] - cel[-1][1]) > 2:
                        continue
                    cel.append(c)
        self.zetten = [(b[0] - a[0], b[1] - a[1]) for a, b in zip(cel[:-1], cel[1:])]
        self.start = cel[0]

    def cellen(self):
        x, z = self.start
        out = [(x, z)]
        for dx, dz in self.zetten:
            x, z = x + dx, z + dz
            out.append((x, z))
        return out

    def niveaus(self):
        """rail level per cell: ground (7x7 max) + 3 free + the pipe + the deck; smoothed; on a level stretch inside the castle; the
        changes only on straight cells (so a vanilla ascending rail fits), swapping two moves where needed."""
        G = self.plan["Gmax"]
        c = self.cellen()
        xs = np.array([q[0] for q in c])
        zs = np.array([q[1] for q in c])
        g = G[np.clip(xs - self.X0, 0, G.shape[0] - 1), np.clip(zs - self.Z0, 0, G.shape[1] - 1)].astype(float)
        D = int(round(2 * L.LEIDING_R))
        T = g + L.LEIDING_VRIJ + D + 1
        from scipy.ndimage import maximum_filter1d
        T = uniform_filter1d(maximum_filter1d(T, 17), 13) + .5
        r, th = V.polair(xs + .5, zs + .5)
        binnen = r < V.R_BURCHT + 6
        if binnen.any():
            i0 = int(np.argmax(binnen))
            T[i0:] = max(T[i0 - 1] if i0 > 0 else T[0], V.BURCHT["yb"] + 4 + L.LEIDING_VRIJ + D + 1)
        doel = np.ceil(T).astype(int)
        m = self.zetten
        n = len(c)
        Lv = [int(doel[0])]
        gebruikt = [False] * n
        for k in range(n - 1):
            want = int(doel[k + 1])
            cur = Lv[-1]
            nxt = cur
            if want > cur:
                if k >= 1 and not gebruikt[k] and m[k - 1] == m[k]:
                    nxt = cur + 1
                elif k >= 1 and k + 1 < len(m) and not gebruikt[k] and m[k + 1] == m[k - 1] and m[k] != m[k - 1]:
                    m[k], m[k + 1] = m[k + 1], m[k]
                    nxt = cur + 1
                if nxt != cur:
                    gebruikt[k] = True
            elif want < cur:
                if k + 1 < len(m) and not gebruikt[k + 1] and m[k] == m[k + 1]:
                    nxt = cur - 1
                elif k + 2 < len(m) and not gebruikt[k + 1] and m[k + 2] == m[k] and m[k + 1] != m[k]:
                    m[k + 1], m[k + 2] = m[k + 2], m[k + 1]
                    nxt = cur - 1
                if nxt != cur:
                    gebruikt[k + 1] = True
            Lv.append(nxt)
        self.L = np.array(Lv)
        self.D = D

    # -------------------------------------------------------------- the blocks
    def blokken(self, wanden):
        """-> list of (x, y, z, block, laag). wanden(x, z) -> True if (x, z) is in a wall / castle-ring footprint."""
        c = self.cellen()
        n = len(c)
        xs = np.array([q[0] for q in c], float)
        zs = np.array([q[1] for q in c], float)
        Lv = self.L
        R = L.LEIDING_R
        D = self.D
        # the pipe axis: x/z smoothed (straight look), y per cell (the deck must sit on the pipe's top)
        sx = uniform_filter1d(xs, 7, mode="nearest") + .5
        sz = uniform_filter1d(zs, 7, mode="nearest") + .5
        yb = Lv - 1 - D                       # lowest pipe cell
        sy = yb + D / 2.0
        uit = []
        boom = cKDTree(np.stack([sx, sy, sz], 1))
        rr = int(math.ceil(R + 1.6))
        off = np.array([(dx, dy, dz) for dx in range(-rr, rr + 1) for dy in range(-rr, rr + 1) for dz in range(-rr, rr + 1)])
        cand = (np.stack([np.floor(sx), np.floor(sy), np.floor(sz)], 1)[:, None, :] + off[None]).reshape(-1, 3)
        cand = np.unique(cand.astype(np.int64), axis=0)
        d, idx = boom.query(cand + .5)
        body = d <= R
        kraag = (d > R) & (d <= R + 1.5)
        band = (np.arange(n) % 9 == 0)
        for (x, y, z), i in zip(cand[body], idx[body]):
            uit.append((x, y, z, "gray_concrete" if band[i] else "light_gray_concrete", "buis"))
        for (x, y, z), i in zip(cand[kraag], idx[kraag]):
            if wanden(x, z):
                uit.append((x, y, z, "iron_bars[east=true,north=true,south=true,waterlogged=false,west=true]", "kraag"))
        # trestles every 8 cells: two posts + a beam under the pipe (perpendicular to the local direction)
        for i in range(3, n - 3, L.SCHRAAG_STAP):
            dx, dz = sx[min(i + 3, n - 1)] - sx[max(i - 3, 0)], sz[min(i + 3, n - 1)] - sz[max(i - 3, 0)]
            ln = math.hypot(dx, dz) or 1
            ux, uz = -dz / ln, dx / ln
            yb_i = int(yb[i])
            for s in (-1, 1):
                px, pz = int(math.floor(sx[i] + s * ux * (R - .6))), int(math.floor(sz[i] + s * uz * (R - .6)))
                if wanden(px, pz):
                    continue
                g = int(round(float(self.plan_H(px, pz))))
                for y in range(g - 1, yb_i):
                    uit.append((px, y, pz, "polished_andesite", "schraag"))
            for k in np.linspace(-R + .5, R - .5, 6):
                px, pz = int(math.floor(sx[i] + ux * k)), int(math.floor(sz[i] + uz * k))
                uit.append((px, yb_i - 1, pz, "polished_andesite", "schraag"))
        # the deck + rail (not in a wall, not inside the castle)
        r_, _ = V.polair(xs + .5, zs + .5)
        rail = np.array([not wanden(int(xs[i]), int(zs[i])) and r_[i] > V.R_BURCHT + 4 for i in range(n)])
        # stop a few cells before every wall face
        rail2 = rail.copy()
        for i in range(n):
            if not rail[max(0, i - 3):i + 4].all():
                rail2[i] = False
        stops = []
        for i in range(n):
            x, z, y = int(xs[i]), int(zs[i]), int(Lv[i])
            if not rail2[i]:
                continue
            uit.append((x, y - 1, z, "smooth_stone_slab[type=top,waterlogged=false]", "dek"))
            vorm = self.railvorm(i)
            uit.append((x, y, z, rail_staat(vorm), "rail"))
            if (i + 1 < n and not rail2[i + 1]) or (i > 0 and not rail2[i - 1]):
                stops.append((x, y, z))
        self.stops = stops
        self.railcellen = [(int(xs[i]), int(Lv[i]), int(zs[i])) for i in range(n) if rail2[i]]
        # intake (vertical into the bank) and spout (down over the bowl)
        if self.inlaat is not None:
            i = 0
            for y in range(int(round(float(self.plan_H(xs[0], zs[0])))) - 1, int(yb[0])):
                for ox in range(-2, 3):
                    for oz in range(-2, 3):
                        if ox * ox + oz * oz <= 5:
                            uit.append((int(xs[0]) + ox, y, int(zs[0]) + oz, "light_gray_concrete", "buis"))
        ex, ez, ey = int(xs[-1]), int(zs[-1]), int(yb[-1])
        for y in range(ey - 12, ey + 1):
            for ox in range(-1, 2):
                for oz in range(-1, 2):
                    uit.append((ex + ox, y, ez + oz, "light_gray_concrete", "buis"))
        return uit

    def plan_H(self, x, z):
        return self.bij("H", x, z)

    def railvorm(self, i):
        c = self.cellen()
        m = self.zetten
        n = len(c)
        din = m[i - 1] if i > 0 else m[0]
        dout = m[i] if i < len(m) else m[-1]
        if i + 1 < n and self.L[i + 1] == self.L[i] + 1 and din == dout:
            return "ascending_" + RICHT[dout]
        if i > 0 and self.L[i - 1] == self.L[i] + 1 and din == dout:
            return "ascending_" + RICHT[(-din[0], -din[1])]
        if din == dout:
            return "north_south" if dout[0] == 0 else "east_west"
        a = RICHT[(-din[0], -din[1])]
        b = RICHT[dout]
        ns = a if a in ("north", "south") else b
        ew = b if ns == a else a
        return f"{ns}_{ew}"

    # -------------------------------------------------------------- stairs over the pipe and ramps up to the track
    def oversteken(self, mag, plekken):
        """crossing stairs every ~60 cells (both sides, 3 wide) and slab ramps at the camps/stations. mag(x, z, y) -> True if a
        stair/ramp cell may go there (land I/II ground, not a road/plot). plekken: [(x, z, radius, id)] camps/stations."""
        c = self.cellen()
        n = len(c)
        xs = np.array([q[0] for q in c])
        zs = np.array([q[1] for q in c])
        uit, info = [], []
        R = L.LEIDING_R

        def as_van(i):
            dx, dz = xs[min(i + 4, n - 1)] - xs[max(i - 4, 0)], zs[min(i + 4, n - 1)] - zs[max(i - 4, 0)]
            if abs(dx) >= abs(dz):
                return (0, 1), (1 if dx >= 0 else -1, 0)     # u (across) = z, v (along) = x
            return (1, 0), (0, 1 if dz >= 0 else -1)

        def bouw_kant(i, s, helling, nood=False):
            (ux, uz), (vx, vz) = as_van(i)
            ux, uz = ux * s, uz * s
            Lp = int(self.L[i])
            cellen = []
            k = 1
            while k < 60:
                h = Lp - (k - 1 if helling == 1 else .5 * k)
                ok = True
                rij = []
                for w in (-1, 0, 1):
                    x = xs[i] + ux * (int(R) + 1 + k) + vx * w
                    z = zs[i] + uz * (int(R) + 1 + k) + vz * w
                    g = float(self.plan_H(x, z))
                    if not mag(x, z):
                        ok = False
                    rij.append((x, z, g))
                if not ok:
                    return None
                cellen.append((k, h, rij))
                if h <= min(q[2] for q in rij):
                    break
                k += 1
            if k >= 60:
                return None
            fac = {(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}[(ux, uz)]
            blok = []
            for (k, h, rij) in cellen:
                for (x, z, g) in rij:
                    if helling == 1:
                        top = int(h) - 1            # the stair block; its high half is at h
                        blok.append((x, top, z, trap_staat("stone_brick_stairs", fac), "trap"))
                        for yy in range(int(g) - 1, top):
                            blok.append((x, yy, z, "stone_bricks", "trap"))
                    else:
                        fl = math.floor(h)
                        if h - fl > .25:
                            blok.append((x, fl, z, "smooth_stone_slab[type=bottom,waterlogged=false]", "trap"))
                        for yy in range(int(g) - 1, fl):
                            blok.append((x, yy, z, "smooth_stone", "trap"))
            return blok

        def platform(i):
            (ux, uz), (vx, vz) = as_van(i)
            Lp = int(self.L[i])
            b = []
            for w in (-1, 0, 1):
                for k in range(-int(R) - 1, int(R) + 2):
                    x, z = xs[i] + ux * k + vx * w, zs[i] + uz * k + vz * w
                    b.append((x, Lp - 1, z, "smooth_stone_slab[type=top,waterlogged=false]", "trap"))
            return b

        rail = set((x, z) for (x, y, z) in getattr(self, "railcellen", []))
        laatst = -999
        for i in range(30, n - 30):
            if i - laatst < L.OVERSTEEK_STAP or (xs[i], zs[i]) not in rail:
                continue
            a = bouw_kant(i, 1, 1)
            b = bouw_kant(i, -1, 1)
            if a is None or b is None:
                continue
            uit += platform(i) + a + b
            info.append(("trap", int(xs[i]), int(self.L[i]), int(zs[i])))
            laatst = i
        # ramps at camps / stations: the rail cell nearest to the place, outside its plot
        for (px, pz, pr, pid) in plekken:
            d = np.hypot(xs - px, zs - pz)
            if d.min() > pr + 60:
                continue
            kand = [i for i in np.argsort(d) if d[i] >= pr + 4 and (xs[i], zs[i]) in rail and 20 < i < n - 20][:40]
            for i in kand:
                (ux, uz), _ = as_van(i)
                s = -1 if ((px - xs[i]) * ux + (pz - zs[i]) * uz) > 0 else 1
                rmp = bouw_kant(i, s, .5)
                if rmp is None:
                    rmp = bouw_kant(i, -s, .5)
                if rmp is None:
                    continue
                uit += platform(i) + rmp
                info.append(("helling_" + pid, int(xs[i]), int(self.L[i]), int(zs[i])))
                break
        self.info = info
        return uit


def leidingen(plan, wanden, mag, plekken):
    """all six pipes: (list of Leiding, all blocks)."""
    plan = dict(plan)
    if "Gmax" not in plan:
        plan["Gmax"] = maximum_filter(plan["H"], 7)
    uit, alle = [], []
    for (lid, naam, pts, soort) in L.leidingen():
        lg = Leiding(lid, naam, pts, soort, plan)
        alle.append(lg)
        uit += lg.blokken(wanden)
    for lg in alle:
        uit += lg.oversteken(mag, plekken)
    return alle, uit


# ------------------------------------------------------------------------------------------------ bare pale trees (land I)
def bomen(plan, tx, tz, T=64, HALO=1):
    """the trees whose blocks fall in tile (tx, tz) (+ halo): [(x, y, z, block)]. One candidate per 9x9 cell, ~30 % of them, on
    open land I ground (plan 'vrij' false), not too steep; plus the orchard rows of Kruimelkuil."""
    X0, Z0 = int(plan["x0"]), int(plan["z0"])
    H, vrij = plan["H"], plan["vrij"]
    uit = []
    S = 9
    gx0, gz0 = (tx * T - 8) // S, (tz * T - 8) // S
    gx1, gz1 = (tx * T + T + 8) // S, (tz * T + T + 8) // S
    plekken = []
    for gx in range(gx0, gx1 + 1):
        for gz in range(gz0, gz1 + 1):
            h = float(hash3(gx, 0, gz, 401))
            if h > .20:
                continue
            x = gx * S + int(float(hash3(gx, 1, gz, 402)) * (S - 2)) + 1
            z = gz * S + int(float(hash3(gx, 2, gz, 403)) * (S - 2)) + 1
            plekken.append((x, z, gx * 7 + gz * 13))
    bx, bz, bw, bh = L.BOOMGAARD
    for x in range(bx - bw // 2, bx + bw // 2 + 1, 6):
        for z in range(bz - bh // 2, bz + bh // 2 + 1, 6):
            plekken.append((x, z, -1))
    for (x, z, seed) in plekken:
        if not (tx * T - 8 <= x < tx * T + T + 8 and tz * T - 8 <= z < tz * T + T + 8):
            continue
        i, j = x - X0, z - Z0
        if i < 2 or j < 2 or i >= H.shape[0] - 2 or j >= H.shape[1] - 2:
            continue
        if seed >= 0 and (vrij[i - 2:i + 3, j - 2:j + 3].any() or plan["ring"][i, j] != 1):
            continue
        if seed < 0 and (plan["ring"][i, j] != 1 or not plan["mine"][i, j]):
            continue
        hh = H[i - 1:i + 2, j - 1:j + 2]
        if hh.max() - hh.min() > 1 or H[i, j] % 1:
            continue
        y0 = int(H[i, j])
        uit += boom(x, y0, z, seed if seed >= 0 else x * 31 + z)
    return uit


def boom(x, y0, z, seed):
    """a bare pale tree: trunk 4-7, 2-4 crooked branches, a few pale leaves at the tips (persistent: no decay; kleur's tint
    makes them invisible-grey until the ring is freed)."""
    LOG = "stripped_pale_oak_log[axis={}]"
    BLAD = "pale_oak_leaves[distance=7,persistent=true,waterlogged=false]"
    h = lambda k: float(hash3(x, k, z, 500 + seed % 97))
    stam = 4 + int(h(1) * 4)
    uit = [(x, y0 + k, z, LOG.format("y")) for k in range(stam)]
    takken = 2 + int(h(2) * 3)
    for t in range(takken):
        a = h(10 + t) * 2 * math.pi
        dx, dz = math.cos(a), math.sin(a)
        ys = y0 + stam - 1 - int(h(20 + t) * 2)
        lang = 2 + int(h(30 + t) * 2)
        px, pz, py = float(x), float(z), ys
        for k in range(lang):
            px += dx
            pz += dz
            if k % 2 == 1:
                py += 1
            ax = "x" if abs(dx) > abs(dz) else "z"
            uit.append((int(math.floor(px + .5)), py, int(math.floor(pz + .5)), LOG.format(ax)))
        tx_, tz_ = int(math.floor(px + .5)), int(math.floor(pz + .5))
        uit.append((tx_, py + 1, tz_, LOG.format("y")))
        for (ox, oy, oz) in ((0, 2, 0), (1, 1, 0), (-1, 1, 0), (0, 1, 1), (0, 1, -1)):
            if h(40 + t * 5 + ox * 2 + oz) < .55 or (ox, oy, oz) == (0, 2, 0):
                uit.append((tx_ + ox, py + oy, tz_ + oz, BLAD))
    uit.append((x, y0 + stam, z, LOG.format("y")))
    return uit


# ------------------------------------------------------------------------------------------------ Kaarsvet's cellar (shell)
def kelder():
    """(shell cells, air cells, stair cells) [(x, y, z, block)]: the room, the open stairwell up to the plain, the smoke hole."""
    k = L.KAARSKELDER
    lucht, schil, trap = [], [], []
    x0, x1 = k["x"] - k["bx"], k["x"] + k["bx"]
    z0, z1 = k["z"] - k["bz"], k["z"] + k["bz"]
    y0, y1 = k["y"], k["y"] + k["hoog"]
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            for y in range(y0 - 1, y1 + 1):
                binnen = x0 <= x <= x1 and z0 <= z <= z1 and y0 <= y < y1
                if binnen:
                    lucht.append((x, y, z))
                else:
                    schil.append((x, y, z, "stone_bricks" if y == y0 - 1 else ("cobblestone" if (x + y + z) % 3 else "stone_bricks")))
    # the stair: from the room's south wall up to the plain (y0 .. y0 + 8), 3 wide, open to the sky
    for kk, z in enumerate(range(k["trap_z0"], k["trap_z1"])):
        y = y0 + kk
        for x in (k["trap_x"] - 1, k["trap_x"], k["trap_x"] + 1):
            trap.append((x, y, z, "stone_brick_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]"))
            trap.append((x, y - 1, z, "stone_bricks"))
            lucht += [(x, yy, z) for yy in range(y + 1, y + 14)]
        for x in (k["trap_x"] - 2, k["trap_x"] + 2):
            for yy in range(y - 1, k["y"] + 9):
                schil.append((x, yy, z, "stone_bricks"))
    rx, rz = k["rook"]
    for x in (rx, rx + 1):
        for z in (rz, rz + 1):
            lucht += [(x, yy, z) for yy in range(y1, y1 + 12)]
    return schil, lucht, trap
