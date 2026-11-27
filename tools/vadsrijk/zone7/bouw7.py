"""Zone 7 "Vadswatt": the world build (land, organic city, wall, landmarks, countryside, contraption bases, interiors).

All in LOCAL coordinates (De Grote Vadscentrale = 0, 0; plan7.DX/DZ shift to the world). Reuses the approved concept generator
(kit/v*.py = renders-vadswatt/_bron) and the approved organic city plan (kit/stadlayout.py = renders-vadswatt/_bron/outlines):
  land  -> streets + squares -> landmarks -> houses (on the plan's footprints, kit/huis7.py) -> wall + gates + bridge ->
  vadsnet + tram -> haven/canal -> countryside -> contraption bases -> Wijstoren + kerker spaces -> campfires.
Every builder records its real spots with plek(W, id, x, y, z) (poi7 snaps + exports them).
"""
import math
import time

import numpy as np
from matplotlib.path import Path

import plan7 as PL
import schemerkit as SK
import vpalet as VP
from vpalet import b, trap, plaat, staaf, ketting
import vbouw as VB
from vbouw import doos, zet, Y0
import vhuis as VH  # noqa: F401
import vtech as VT
import vmuur as VM
import vland as VL
import vplat as VPL
import vsilhouet as VS
import vwereld as VW
import stadlayout as SL
import huis7 as H7
import zeenaad as ZN

WATER_Y = VW.WATER_Y


def plek(W, pid, x, y, z):
    if not hasattr(W, "plekken"):
        W.plekken = {}
    W.plekken[pid] = [int(math.floor(x)), None if y is None else int(y), int(math.floor(z))]


def weg_profiel(W, naam, pts):
    if not hasattr(W, "wegen"):
        W.wegen = {}
    W.wegen[naam] = [(float(x), float(z), 0) for (x, z) in pts]


def sub(W, x1, z1, x2, z2):
    """A view of W limited to the box x1..x2, z1..z2 (shares voxels + palette): makes the full-window array builders
    (muur_lijn, akker, ...) cheap."""
    X, _, Z = W.v.shape
    i0, i1 = max(0, W.vx(x1)), min(X, W.vx(x2) + 1)
    j0, j1 = max(0, W.vz(z1)), min(Z, W.vz(z2) + 1)
    if i0 >= i1 or j0 >= j1:
        return None
    S = object.__new__(SK.Wereld)
    S.v = W.v[i0:i1, :, j0:j1]
    S.pal, S.idx, S.roof, S.guhs = W.pal, W.idx, W.roof, W.guhs
    S.k = 1.0
    S.xs, S.ys, S.zs = W.xs[i0:i1], W.ys, W.zs[j0:j1]
    S.b = (float(S.xs[0] - 0.5), W.b[1], float(S.zs[0] - 0.5), float(S.xs[-1] + 0.5), W.b[4], float(S.zs[-1] + 0.5))
    S.XX, S.ZZ = W.XX[i0:i1, j0:j1], W.ZZ[i0:i1, j0:j1]
    S.RR, S.TH = W.RR[i0:i1, j0:j1], W.TH[i0:i1, j0:j1]
    S.labels, S.extra, S.deeltjes = W.labels, W.extra, W.deeltjes
    for a in ("H", "oever_nat"):
        if hasattr(W, a):
            setattr(S, a, getattr(W, a)[i0:i1, j0:j1])
    return S


def _poly_masker(W, poly, marge=0.0):
    p = Path(np.asarray(poly, float))
    m = p.contains_points(np.c_[W.XX.ravel(), W.ZZ.ravel()], radius=marge).reshape(W.XX.shape)
    return m


def haven_masker(X, Z):
    hv = Path(SL.haven_vorm()).contains_points(np.c_[np.ravel(X), np.ravel(Z)]).reshape(np.shape(X))
    gat = (X >= VW.HAVENGAT[0]) & (X <= VW.HAVENGAT[1]) & (Z >= 190) & (Z <= VW.kanaal_zc(X))
    return hv | gat


def water_fn(X, Z):
    w = VW.water_masker(X, Z)[0]
    return w | haven_masker(X, Z)


# ===================================================================================================== land
def land(W):
    X, Z = W.XX, W.ZZ
    binnen = SL.binnen(X.ravel(), Z.ravel()).reshape(X.shape)
    dmuur = SL.afstand_muur(X.ravel(), Z.ravel()).reshape(X.shape)
    W.binnen_muur = binnen
    water, zijde, d_kan, eiland = VW.water_masker(X, Z)
    haven = haven_masker(X, Z)
    water = water | haven
    zijde = np.zeros_like(zijde)        # continent layout: no Zijdeland bank any more, the land round the moat is meadow
    stad = (binnen | (dmuur <= 6)) & ~water
    n1 = SK.vnoise(X, Z, cell=70, seed=7, oct=3)
    n2 = SK.vnoise(X, Z, cell=24, seed=9, oct=2)
    H = np.full(X.shape, float(Y0 - 1))
    duin = np.clip((d_kan - 20) / 90.0, 0, 1) * np.clip((PL.LZ1 - Z) / 40.0, 0, 1)
    H = np.where(zijde, Y0 - 1 + duin * np.clip(n1 * 14 + n2 * 3, 0, None) + np.clip(d_kan - 6, 0, 3) * 0.3, H)
    landm = ~stad & ~zijde & ~water
    uit = np.where(binnen, 0, dmuur)
    H = np.where(landm, Y0 - 1 + np.clip(n1, 0, None) * 3.0 * np.clip((uit - 10) / 30, 0, 1), H)
    H = np.where(landm, H + VT.relief(X, Z), H)
    H = np.where(eiland, Y0, H)
    # the outer coast (north, east, west; the south only east of zone 6's tiles): the land sinks into the open sea
    # west / south / east: the terrain eases to the continent's blend height at the tile edge (ZONE7_PLEKKEN.md)
    eL = np.minimum(np.minimum(X - PL.LX0, PL.LX1 - X), PL.LZ1 - Z)
    wL = np.clip(eL / PL.RAND_LAND, 0, 1)
    wL = wL * wL * (3 - 2 * wL)
    tgt = PL.RAND_Y + (ZN.ruis2(X + PL.DX, Z + PL.DZ, 30, 5) - 0.5) * 4.0
    H = np.where(landm, tgt + (H - tgt) * wL, H)
    e = Z - PL.LZ0                      # only the north coast sinks into the sea
    kust = np.clip(e / PL.RAND, 0, 1)
    kust = kust * kust * (3 - 2 * kust)
    WX, WZ = X + PL.DX, Z + PL.DZ
    zv = ZN.vloer(WX, WZ).astype(float)
    H = np.where(water, H, zv + (H - zv) * kust)
    H = np.floor(H)
    zee = (H < WATER_Y) & ~water & (kust < 0.999)          # (inland dips: the proefveld craters stay dry)
    bodem = np.full(H.shape, float(W.b[1]))
    ids = dict(steen=W.id(b("steen")), steen2=W.id(b("steen2")), kassei=W.id(b("kassei")), gras=W.id(b("gras")),
               aarde=W.id(b("aarde")), zand=W.id(b("zand")), zand2=W.id(b("zand2")), modder=W.id("minecraft:mud"),
               grind=W.id("minecraft:gravel"), mos=W.id("minecraft:mossy_cobblestone"), zeezand=W.id("minecraft:sand"))
    zmat = W.ids([s for s in ZN.MATERIAAL])
    hz = SK.hash3(X, 0, Z, 4)
    zandig = zijde & (SK.vnoise(X, Z, cell=16, seed=21, oct=2) < duin * 1.25 + 0.28)
    from scipy.ndimage import binary_dilation
    oever = binary_dilation(water, iterations=2) & ~water
    kade = oever & (VW.recht(X) > 0.3) & (np.abs(Z - 250) < 20)
    oever_nat = oever & ~kade & ~stad
    strand = (H < WATER_Y + 2) & ~stad & ~water & (kust < 0.999)
    zmi = ZN.materiaal(WX, WZ)

    def laag(y, m):
        diep = H - math.floor(y)
        top = diep < 1
        out = np.full(H.shape, ids["steen"], np.uint16)
        straat = np.where(hz < 0.45, ids["steen"], np.where(hz < 0.75, ids["steen2"], ids["kassei"]))
        out = np.where(stad & top, straat, out)
        out = np.where(landm & top, ids["gras"], out)
        out = np.where(landm & ~top & (diep < 4), ids["aarde"], out)
        out = np.where(zijde & top, np.where(zandig, ids["zand"], ids["gras"]), out)
        out = np.where(zijde & ~top & (diep < 4), np.where(zandig, ids["zand2"], ids["aarde"]), out)
        oe = np.where(hz < 0.35, ids["mos"], np.where(hz < 0.55, ids["grind"], np.where(hz < 0.7, ids["modder"], ids["gras"])))
        out = np.where(oever_nat & top & ~strand, oe, out)
        out = np.where(strand & (diep < 3), ids["zeezand"], out)
        out = np.where(zee & top, zmat[zmi], out)
        out = np.where(eiland & top, ids["gras"], out)
        return out
    W.kolom(bodem, np.where(water, WATER_Y - 6, H), None, laagfn=laag)
    W.kolom(np.full(H.shape, WATER_Y - 6.0), np.full(H.shape, WATER_Y - 6.0), b("steen"), mask=water)
    W.kolom(np.full(H.shape, WATER_Y - 5.0), np.full(H.shape, float(WATER_Y)), "minecraft:water[level=0]", mask=water)
    W.kolom(H + 1, np.full(H.shape, float(WATER_Y)), "minecraft:water[level=0]", mask=zee)
    W.kolom(np.full(H.shape, WATER_Y - 6.0), np.full(H.shape, Y0 - 1.0), b("steen"), mask=kade)
    W.H = np.where(water | zee, WATER_Y, H)
    W.oever_nat = oever_nat
    W.stad_masker = stad
    W.water_masker = water


# ===================================================================================================== streets + squares
PAVE = {
    "laan": (["minecraft:polished_andesite", "minecraft:stone_bricks", "minecraft:andesite"], [0.5, 0.35, 0.15]),
    "ring": (["minecraft:andesite", "minecraft:cobblestone", "minecraft:stone_bricks", "minecraft:polished_andesite"], [0.35, 0.2, 0.3, 0.15]),
    "singel": (["minecraft:bricks", "minecraft:mud_bricks", "minecraft:stone_bricks"], [0.6, 0.25, 0.15]),
    "straat": (["minecraft:bricks", "minecraft:stone_bricks", "minecraft:mud_bricks", "minecraft:andesite"], [0.45, 0.25, 0.15, 0.15]),
    "steeg": (["minecraft:cobblestone", "minecraft:mossy_cobblestone", "minecraft:andesite", "minecraft:stone_bricks"], [0.45, 0.15, 0.2, 0.2]),
}


def _lijn_afstand(X, Z, pts):
    d = np.full(X.shape, 1e9)
    for (p0, p1) in zip(pts[:-1], pts[1:]):
        dx, dz = p1[0] - p0[0], p1[1] - p0[1]
        L2 = dx * dx + dz * dz or 1e-9
        t = np.clip(((X - p0[0]) * dx + (Z - p0[1]) * dz) / L2, 0, 1)
        d = np.minimum(d, np.hypot(X - (p0[0] + t * dx), Z - (p0[1] + t * dz)))
    return d


def straten(W):
    j = W.vy(Y0 - 1)
    lag = W.v[:, j, :]
    n = 0
    for s in sorted(SL.straten(), key=lambda s: -s.w):
        pts = s.pts
        x1, z1 = pts.min(0) - s.w
        x2, z2 = pts.max(0) + s.w
        S = sub(W, x1, z1, x2, z2)
        if S is None:
            continue
        d = _lijn_afstand(S.XX, S.ZZ, pts)
        m = d <= s.w / 2.0
        mats, gew = PAVE[s.soort]
        mix = S.kies([m_ for m_ in mats], gew, S.XX, 0, S.ZZ, seed=11 + n)
        if s.soort in ("laan", "ring"):
            rand = m & (d > s.w / 2.0 - 1.0)
            mix = np.where(rand, S.id("minecraft:smooth_stone"), mix)
        sl = S.v[:, j, :]
        sl[m] = mix[m]
        n += 1
        # lanterns on the edges of lanes, singels and the ring
        if s.soort in ("laan", "singel", "ring") and s.w >= 5:
            cum = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(pts, axis=0).T))])
            for t in np.arange(6, cum[-1] - 4, 16 if s.soort != "ring" else 22):
                p = np.array([np.interp(t, cum, pts[:, 0]), np.interp(t, cum, pts[:, 1])])
                k = min(len(pts) - 2, int(np.searchsorted(cum, t)))
                tg = pts[k + 1] - pts[k]
                tg = tg / (np.hypot(*tg) + 1e-9)
                for sd in (-1, 1):
                    q = p + np.array([-tg[1], tg[0]]) * sd * (s.w / 2.0 - 0.6)
                    if W.wget(math.floor(q[0]), Y0, math.floor(q[1])) == "minecraft:air" and SL.binnen(q[0], q[1], 4)[0]:
                        VB.lantaarnpaal(W, math.floor(q[0]), Y0, math.floor(q[1]), 4 if s.soort != "laan" else 5)
    W.log(f"straten: {n}")
    # the Zuidlaan's tree rows (28 wide, z 62..229)
    for z in range(76, 214, 9):
        if 84 <= z <= 112:
            continue
        for x in (-10, 10):
            VB.doos(W, x - 1, Y0 - 1, z - 1, x + 1, Y0 - 1, z + 1, "minecraft:moss_block")
            VL.boom(W, x, z, "kers" if (z // 9) % 2 else "azalea", h=6, r=2.6, seed=z + x, y=Y0)


def pleinen(W):
    j = W.vy(Y0 - 1)
    for i, (p, r, nm) in enumerate(SL.PLEINEN):
        vorm = SL.plein_vorm(p, r, SL._h(nm))
        S = sub(W, p[0] - r * 1.6, p[1] - r * 1.6, p[0] + r * 1.6, p[1] + r * 1.6)
        if S is None:
            continue
        m = _poly_masker(S, vorm)
        rr = np.hypot(S.XX - p[0], S.ZZ - p[1])
        ring = (np.floor(rr / 2.0) % 3).astype(int)
        mats = S.ids(["minecraft:smooth_stone", "minecraft:polished_andesite", "minecraft:bricks"])
        S.v[:, j, :][m] = mats[ring][m]
        S.v[:, j + 1:j + 6, :][np.broadcast_to(m[:, None, :], S.v[:, j + 1:j + 6, :].shape)] = 0
        plek(W, "plein_" + nm.lower().replace(" ", "_"), p[0], Y0, p[1] + 2)
        cx, cz = math.floor(p[0]), math.floor(p[1])
        if VP.DECO:
            a_ = 0.7 + i
            kx, kz = math.floor(p[0] + math.cos(a_) * (r - 1.5)), math.floor(p[1] + math.sin(a_) * (r - 1.5))
            zet(W, kx, Y0, kz, f"guhs:vw_knabbelautomaat[aan={VP.aan()},facing={VP.richting(-math.cos(a_), -math.sin(a_))}]")
        if nm in ("Spiraalplein", "Dokplein", "Klokplein", "Poortplein"):
            continue
        soort = i % 3
        if soort == 0:
            VB.doos(W, cx - 1, Y0 - 1, cz - 1, cx + 1, Y0 - 1, cz + 1, "minecraft:moss_block")
            VL.boom(W, cx, cz, "kers", h=7, r=3.2, seed=i, y=Y0)
        elif soort == 1:
            VM.guhbeeld(W, cx, cz, Y0, kant=(0, 1), s=0.8)
        else:
            W.cilinder(cx + 0.5, cz + 0.5, 3.0, Y0, Y0, b("steen"))
            W.cilinder(cx + 0.5, cz + 0.5, 2.0, Y0, Y0, "minecraft:water[level=0]")
            zet(W, cx, Y0, cz, "kkoper2")
            zet(W, cx, Y0 + 1, cz, staaf("y"))
            zet(W, cx, Y0 + 2, cz, "lamp")
        for a in range(4):
            t = a * math.pi / 2 + 0.6
            VB.lantaarnpaal(W, math.floor(p[0] + math.cos(t) * (r - 2)), Y0, math.floor(p[1] + math.sin(t) * (r - 2)), 4)


# ===================================================================================================== generic hall
def hal(W, poly, h, onder="baksteen_donker", mat="baksteen", band="kkoper2", dak="kkoper3", raam=4, glasdak=False,
        terras=False, seed=0, open_=None):
    """A big organic building on any footprint polygon: walls (solid, the tile writer hollows them), tall arched windows,
    string courses, a roof that follows the outline (copper or glass with copper ribs). open_(X, Z) -> mask of ground cells
    kept open (a road through the hall)."""
    poly = np.asarray(poly, float)
    x0, z0 = int(math.floor(poly[:, 0].min())) - 3, int(math.floor(poly[:, 1].min())) - 3
    nx, nz = int(math.ceil(poly[:, 0].max())) + 4 - x0, int(math.ceil(poly[:, 1].max())) + 4 - z0
    Bw = H7.Bouw(W, x0, z0, nx, nz)
    if not Bw.ok:
        return None
    M = H7._raster(poly, x0, z0, nx, nz)
    r = VB.rng_van(seed, 5)
    Bw.kol(M, Y0, Y0 + 3, onder)
    Bw.kol(M, Y0 + 4, Y0 + h - 1, mat)
    rand, dirs = H7._rand(M)
    for y in range(Y0 + 4, Y0 + h, 7):
        Bw.kol(rand, y, y, band)
    for (dx, dz), m in dirs.items():
        u_as = (-dz, dx)
        for (i, j) in np.argwhere(m):
            u = (x0 + i) * u_as[0] + (z0 + j) * u_as[1]
            if u % raam == 1:
                for y in range(Y0 + 5, Y0 + h - 2):
                    if (y - Y0) % 7 in (0, 6):
                        continue
                    Bw.zet(i, y, j, "glas")
                    Bw.zet(i - dx, y, j - dz, "raamlicht")
            elif u % raam == 3 and r.rand() < 0.5:
                Bw.zet(i, Y0 + 2, j, "lamp")
    top = Y0 + h
    if glasdak:
        D = H7.ndimage.distance_transform_cdt(np.pad(M, 1), metric="chessboard")[1:-1, 1:-1]
        DT = np.minimum(D, 8)
        for (i, j) in np.argwhere(M):
            d = int(DT[i, j])
            y = top + d - 1
            u = (x0 + i) + (z0 + j)
            Bw.zet(i, y, j, "kkoper2" if (d == 1 or u % 7 == 0) else ("glas_helder" if (i + j) % 5 else "glas"))
    elif terras:
        H7._terras(Bw, M, top, r)
    else:
        H7._dak(Bw, M, top, r)
    if open_ is not None:
        xs = x0 + np.arange(nx) + 0.5
        zs = z0 + np.arange(nz) + 0.5
        XX, ZZ = np.meshgrid(xs, zs, indexing="ij")
        o = open_(XX, ZZ) & M
        Bw.kol(o, Y0, Y0 + 8, "minecraft:air")
        Bw.kol(o & ~H7._rand(o)[0], Y0 + 9, Y0 + 9, "kkoper")
    return M, (x0, z0), top


# ===================================================================================================== landmarks
def wijstoren(W, cx=-92, cz=-70):
    """De Wijstoren: grey stepped octagon 31/24/19/12 (gebouw_wijstoren.png), floors at +2 Posterzaal, +32 Omroep,
    +56 Archief van de Stilte, +76 Wijsplatform (diameter 30, cantilevered on consoles); a square spiral stair; the
    pointing hand on top. Rooms are spaces only (the raid mechanics come later)."""
    LAGEN = [(15.5, 2, 32), (12.0, 32, 56), (9.5, 56, 76), (6.0, 76, 90)]
    S = sub(W, cx - 22, cz - 22, cx + 22, cz + 22)
    X, Z = S.XX - (cx + 0.5), S.ZZ - (cz + 0.5)

    def acht(hw):
        return (np.abs(X) <= hw) & (np.abs(Z) <= hw) & ((np.abs(X) + np.abs(Z)) <= hw * 1.4142)
    nul = np.zeros(X.shape)
    voet = acht(LAGEN[0][0] + 2.5)
    S.kolom(nul + Y0 - 4, nul + Y0 + 1, b("grauw_steen"), mask=voet)
    S.kolom(nul + Y0 + 2, nul + Y0 + 120, "minecraft:air", mask=voet)
    for k, (hw, y1, y2) in enumerate(LAGEN):
        buiten = acht(hw)
        hol = acht(hw - 2)
        S.kolom(nul + Y0 + y1, nul + Y0 + y2 - 1, b("grauw"), mask=buiten)
        S.kolom(nul + Y0 + y1 + 1, nul + Y0 + y2 - 2, "minecraft:air", mask=hol)
        # pilasters on the 8 corners and a cornice
        hoek = buiten & ~acht(hw - 1) & ((np.abs(np.abs(X) - np.abs(Z)) < 1.2) | (np.abs(X) < 0.6) | (np.abs(Z) < 0.6))
        S.kolom(nul + Y0 + y1, nul + Y0 + y2 - 1, b("grauw2"), mask=hoek)
        S.kolom(nul + Y0 + y2 - 1, nul + Y0 + y2 - 1, b("grauw_steen"), mask=acht(hw + 1) & ~acht(hw - 1))
        # narrow dark windows
        for t in range(16):
            a = t * math.pi / 8 + math.pi / 16
            px, pz = cx + 0.5 + math.cos(a) * (hw - 0.4), cz + 0.5 + math.sin(a) * (hw - 0.4)
            for y in range(Y0 + y1 + 4, Y0 + y2 - 4):
                if (y - Y0 - y1) % 8 < 4:
                    zet(W, math.floor(px), y, math.floor(pz), "minecraft:gray_stained_glass")
        # the horns (omroeptoeters) on every layer's cornice
        for a in range(8):
            t = a * math.pi / 4
            ux, uz = round(math.cos(t)), round(math.sin(t))
            if ux and uz:
                continue
            VB.toeter(W, math.floor(cx + 0.5 + ux * (hw + 1)), Y0 + y2 - 4, math.floor(cz + 0.5 + uz * (hw + 1)), (ux, uz),
                      L=3 + (hw > 8))
    # floor slabs between the layers (with the stairwell open)
    trap_x, trap_z = cx - 6, cz - 2
    for (hw, y1, y2) in LAGEN[1:]:
        S.kolom(nul + Y0 + y1, nul + Y0 + y1, b("grauw_steen"), mask=acht(hw - 2))
    # the Wijsplatform at +76 (diameter 30) on consoles
    rr = np.hypot(X, Z)
    plat_m = (rr <= 15.0) & ~acht(6.0)
    S.kolom(nul + Y0 + 76, nul + Y0 + 76, b("grauw_steen"), mask=plat_m)
    sector = ((np.degrees(np.arctan2(Z, X)) + 360) % 360 // 45).astype(int) % 2 == 0
    S.kolom(nul + Y0 + 76, nul + Y0 + 76, "minecraft:light_gray_concrete", mask=plat_m & sector & (rr > 7.5))
    S.kolom(nul + Y0 + 77, nul + Y0 + 77, "minecraft:iron_bars", mask=(rr <= 15.0) & (rr > 14.0))
    for kk in range(3):
        S.kolom(nul + Y0 + 75 - kk, nul + Y0 + 75 - kk, b("grauw_steen"), mask=(rr <= 14.5 - kk * 2.2) & (rr > 13.0 - kk * 2.2) & ~acht(9.5))
    # the stairwell: a square spiral (5x5 ring around a 3x3 core) from the ground floor to the platform
    # door in the south face + a little silence lock (vestibule)
    zf = cz + 15
    for x in range(cx - 2, cx + 3):
        for y in range(Y0 + 2, Y0 + 6):
            for z in range(zf - 2, zf + 2):
                zet(W, x, y, z, "minecraft:air")
    for x in range(cx - 2, cx + 3):
        zet(W, x, Y0 + 1, zf + 2, trap("grauw_steen", "north"))
        zet(W, x, Y0 + 1, zf + 3, "minecraft:air")
        zet(W, x, Y0, zf + 3, trap("grauw_steen", "north"))
        zet(W, x, Y0 + 1, zf + 4, "minecraft:air")
    # Posterzaal: 16 posters on the inner walls (+2) and 4 light columns
    for k in range(8):
        a = k * math.pi / 4
        for off in (-3, 3):
            hx = cx + 0.5 + math.cos(a) * 13.2 - math.sin(a) * off
            hz = cz + 0.5 + math.sin(a) * 13.2 + math.cos(a) * off
            for dy in (5, 6, 7):
                zet(W, math.floor(hx), Y0 + dy, math.floor(hz), "papier")
            zet(W, math.floor(hx), Y0 + 6, math.floor(hz), "grauw2")
    for k in range(4):
        a = math.radians(45 + k * 90)
        px, pz = cx + 0.5 + math.cos(a) * 7.5, cz + 0.5 + math.sin(a) * 7.5
        W.cilinder(px, pz, 1.2, Y0 + 3, Y0 + 30, b("grauw2"))
        for y in range(Y0 + 8, Y0 + 30, 6):
            W.cilinder(px, pz, 1.3, y, y, "minecraft:sea_lantern")
    # Archief van de Stilte (+56): bookshelves along the walls
    S.kolom(nul + Y0 + 57, nul + Y0 + 60, "minecraft:bookshelf", mask=acht(7.5) & ~acht(6.5))
    # the pointing hand on top (from the concept)
    hy = Y0 + 90
    doos(W, cx - 2, hy, cz - 2, cx + 2, hy + 6, cz + 2, "grauw")
    doos(W, cx - 2, hy + 7, cz - 2, cx + 2, hy + 8, cz + 1, "grauw")
    doos(W, cx - 1, hy + 7, cz + 2, cx + 1, hy + 8, cz + 10, "grauw")
    doos(W, cx - 1, hy + 9, cz + 9, cx + 1, hy + 9, cz + 10, "grauw2")
    _spiraaltrap(W, trap_x, trap_z, Y0 + 2, Y0 + 77, "grauw_steen", start=3)   # (last step on the west side: the platform)
    plek(W, "wijstoren", cx, Y0, zf + 3)
    plek(W, "wijstoren_posterzaal", cx, Y0 + 3, cz + 6)
    plek(W, "wijstoren_omroep", cx + 4, Y0 + 33, cz)
    plek(W, "wijstoren_archief", cx + 3, Y0 + 57, cz)
    plek(W, "wijstoren_wijsplatform", cx + 10, Y0 + 77, cz)
    plek(W, "wijstoren_top", cx, hy + 9, cz)


def _spiraaltrap(W, cx, cz, y1, y2, mat, start=0):
    """Square spiral stair: 16 cells around a 3x3 core (cx..cx+2, cz..cz+2), one step up per cell, stairs facing the climb,
    air above (the floors get a hole). y2 - 1 = the floor block of the arrival level (the last step lies there);
    start = the ring cell of the first step (so the last one lands beside the arrival floor)."""
    ring = []
    for x in range(cx - 1, cx + 4):
        ring.append((x, cz - 1))
    for z in range(cz, cz + 4):
        ring.append((cx + 3, z))
    for x in range(cx + 2, cx - 2, -1):
        ring.append((x, cz + 3))
    for z in range(cz + 2, cz - 1, -1):
        ring.append((cx - 1, z))
    doos(W, cx, y1, cz, cx + 2, y2, cz + 2, mat)
    for (x, z) in ring:
        for y in range(y1, y2 + 4):
            zet(W, x, y, z, "minecraft:air")
    y = y1
    i = start
    while y < y2:
        x, z = ring[i % len(ring)]
        px_, pz_ = ring[(i - 1) % len(ring)]     # face the way you arrive: you always step onto a stair's low side
        f = H7.DIRN.get((int(np.sign(x - px_)), int(np.sign(z - pz_))), "north")
        zet(W, x, y, z, trap(mat, f))
        if y - 1 >= y1:
            zet(W, x, y - 1, z, mat)
        y += 1
        i += 1


def raderstation(W):
    """Het Raderstation: a curved glass hall along the tram ring (the Raderring passes under it) + the Radertoren straddling
    the ring road at 45 degrees, with the tram platform at +44 (where the cable runs) and an onion dome."""
    poly = SL.station_vorm()
    open_ = lambda X, Z: (np.hypot(X, Z) >= SL.RING[0] - 0.5) & (np.hypot(X, Z) <= SL.RING[1] + 0.5)
    hal(W, poly, 12, onder="baksteen_donker", mat="kkoper1", band="messing", glasdak=True, raam=3, seed=3, open_=open_)
    a = math.radians(45)
    tx, tz = math.cos(a) * VW.TRAM_R, math.sin(a) * VW.TRAM_R
    cx, cz = math.floor(tx), math.floor(tz)
    # four legs (3x3) and the arched body from +10
    for sx in (-1, 1):
        for sz in (-1, 1):
            doos(W, cx + sx * 6 - 1, Y0 - 2, cz + sz * 6 - 1, cx + sx * 6 + 1, Y0 + 9, cz + sz * 6 + 1, "baksteen")
    doos(W, cx - 7, Y0 + 10, cz - 7, cx + 7, Y0 + 40, cz + 7, "baksteen")
    doos(W, cx - 6, Y0 + 11, cz - 6, cx + 6, Y0 + 39, cz + 6, "minecraft:air")
    for y in range(Y0 + 16, Y0 + 40, 7):
        doos(W, cx - 7, y, cz - 7, cx + 7, y, cz + 7, "kkoper2")
        for k in range(-5, 6, 3):
            for (x, z) in ((cx + k, cz - 7), (cx + k, cz + 7), (cx - 7, cz + k), (cx + 7, cz + k)):
                zet(W, x, y + 2, z, "glas")
                zet(W, x, y + 3, z, "glas")
    # glass lift shafts on two legs
    for (x, z) in ((cx - 6, cz - 6), (cx + 6, cz + 6)):
        for y in range(Y0, Y0 + 44):
            for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
                zet(W, x + dx, y, z + dz, "kkoper2" if (y - Y0) % 8 == 0 else "glas_helder")
    # the platform (+44) around the cable, with railing and a canopy, the clock and the dome
    yp = Y0 + 44
    doos(W, cx - 9, yp - 1, cz - 9, cx + 9, yp - 1, cz + 9, "kkoper")
    doos(W, cx - 9, yp - 2, cz - 9, cx + 9, yp - 2, cz + 9, trap("kkoper", "north", "top"))
    doos(W, cx - 7, yp - 4, cz - 7, cx + 7, yp - 2, cz + 7, "baksteen")
    for x in range(cx - 9, cx + 10):
        for z in (cz - 9, cz + 9):
            zet(W, x, yp, z, "minecraft:waxed_copper_bars")
    for z in range(cz - 9, cz + 10):
        for x in (cx - 9, cx + 9):
            zet(W, x, yp, z, "minecraft:waxed_copper_bars")
    for (x, z) in ((cx - 8, cz - 8), (cx + 8, cz - 8), (cx - 8, cz + 8), (cx + 8, cz + 8)):
        for y in range(yp, yp + 6):
            zet(W, x, y, z, "kkoper2")
    doos(W, cx - 9, yp + 6, cz - 9, cx + 9, yp + 6, cz + 9, plaat("kkoper3", "bottom"))
    VM.koepel(W, cx + 0.5, cz + 0.5, yp + 7, 5.5, "ui")
    VB.tandwiel(W, (cx + 0.5, Y0 + 30, cz + 8.5), 4.5, "z", 1, "messing", "koper", spaken=6)
    doos(W, 94, Y0, 94, 97, Y0 + 3, 97, "minecraft:air")
    _spiraaltrap(W, 98, 98, Y0, yp, "baksteen", start=7)   # (the last step on the north side: the platform)
    plek(W, "raderstation", math.cos(math.radians(38)) * 150, Y0, math.sin(math.radians(38)) * 150)
    plek(W, "raderstation_perron", cx + 3, yp, cz)
    plek(W, "anker_tram_perron", cx, yp, cz)


def gieterij(W):
    """De Messinggieterij: a horseshoe hall around the Gietershof, four tall chimneys, glowing furnace windows."""
    poly = SL.gieterij_vorm()
    hal(W, poly, 14, onder="baksteen_donker", mat="baksteen", band="kkoper2", raam=4, seed=9)
    cx, cz = SL.GIETERIJ_C
    for k, a in enumerate((35, 60, 85, 110)):
        t = math.radians(a)
        x, z = cx + math.cos(t) * 44, cz + math.sin(t) * 44
        W.cilinder(x, z, 1.8, Y0, Y0 + 38 + (k % 2) * 6, b("baksteen"))
        W.cilinder(x, z, 2.2, Y0 + 30, Y0 + 30, b("kkoper2"))
        W.cilinder(x, z, 0.8, Y0 + 39 + (k % 2) * 6, Y0 + 39 + (k % 2) * 6, b("vuur"))
    for a in range(30, 115, 9):
        t = math.radians(a)
        x, z = cx + math.cos(t) * 25.5, cz + math.sin(t) * 25.5
        for y in (Y0 + 1, Y0 + 2):
            zet(W, math.floor(x), y, math.floor(z), "vuur")
    W.cilinder(cx, cz, 22, Y0 - 1, Y0 - 1, b("steen2"))
    W.cilinder(cx + 10, cz + 12, 2.5, Y0, Y0 + 4, b("messing"))
    plek(W, "gieterij", cx + math.cos(math.radians(70)) * 18, Y0, cz + math.sin(math.radians(70)) * 18)


def academie(W):
    """De Uitvindersacademie: a half moon (3 storeys of 7) around the proeftuin (the coil path), the aula rotonde with its
    roof for the Hemelorrery, a telescope dome and three vads coils on the roof."""
    poly = SL.academie_vorm()
    hal(W, poly, 21, onder="steen", mat="baksteen_mokka", band="kkoper1", raam=3, terras=True, seed=13)
    cx, cz = SL.ACADEMIE_C
    # aula rotonde (the roof is the Hemelorrery's stage)
    rx, rz = 120, -147
    W.cilinder(rx + 0.5, rz + 0.5, 8.5, Y0, Y0 + 21, b("baksteen_mokka"))
    W.cilinder(rx + 0.5, rz + 0.5, 9.0, Y0 + 7, Y0 + 7, b("kkoper1"))
    W.cilinder(rx + 0.5, rz + 0.5, 9.0, Y0 + 14, Y0 + 14, b("kkoper1"))
    for k in range(12):
        t = k * math.pi / 6
        for y in range(Y0 + 2, Y0 + 20):
            if (y - Y0) % 7 in (0, 6):
                continue
            zet(W, math.floor(rx + 0.5 + math.cos(t) * 8.3), y, math.floor(rz + 0.5 + math.sin(t) * 8.3), "glas")
    W.cilinder(rx + 0.5, rz + 0.5, 9.5, Y0 + 22, Y0 + 22, b("kkoper"))
    W.cilinder(rx + 0.5, rz + 0.5, 9.5, Y0 + 23, Y0 + 23, "minecraft:waxed_copper_bars", hollow=1.0)
    plek(W, "anker_hemelorrery", rx, Y0 + 23, rz)
    # telescope dome
    t = math.radians(120)
    dx, dz = cx + math.cos(t) * 36, cz + math.sin(t) * 36
    W.cilinder(dx, dz, 6.5, Y0 + 21, Y0 + 25, b("baksteen_mokka"))
    W.bol((dx, Y0 + 26, dz), 6.5, b("kkoper3"), ymin=Y0 + 26)
    doos(W, math.floor(dx) - 1, Y0 + 27, math.floor(dz) - 6, math.floor(dx), Y0 + 32, math.floor(dz) - 4, "minecraft:air")
    zet(W, math.floor(dx), Y0 + 30, math.floor(dz) - 3, "guhs:guh_telescoop")
    # three coils on the roof
    for a in (150, 175, 200):
        t = math.radians(a)
        x, z = cx + math.cos(t) * 30, cz + math.sin(t) * 30
        for y in range(Y0 + 22, Y0 + 32):
            zet(W, math.floor(x), y, math.floor(z), "kkoper" if y % 3 else "messing")
        for y in (Y0 + 25, Y0 + 28, Y0 + 31):
            if VP.DECO:
                zet(W, math.floor(x), y, math.floor(z), f"guhs:vw_spoelring[aan={VP.aan()}]")
            else:
                VB.ring(W, (math.floor(x) + 0.5, y, math.floor(z) + 0.5), 2.2, "y", 1, "kkoper1", 1.0)
        zet(W, math.floor(x), Y0 + 32, math.floor(z), f"guhs:vw_teslabol[aan={VP.aan()}]" if VP.DECO else "gloed")
    # the proeftuin + the coil path (side chain U)
    W.cilinder(cx, cz, 20, Y0 - 1, Y0 - 1, b("gras"))
    for k in range(6):
        t = math.radians(100 + k * 22)
        x, z = cx + math.cos(t) * 12, cz + math.sin(t) * 12
        for y in range(Y0, Y0 + 4):
            zet(W, math.floor(x), y, math.floor(z), "kkoper2" if y < Y0 + 3 else "lamp")
    plek(W, "academie", rx + 12, Y0, rz + 6)
    plek(W, "academie_proeftuin", cx, Y0, cz)


def markt(W):
    """De Overdekte Markt: a ring arcade (copper columns, glass-and-brass roof) with stalls round the open Marktplein, where
    the Stoomcarrousel stands."""
    vorm = SL.markt_vorm()
    cx, cz = (SL.MARKT[0] + SL.MARKT[2]) / 2, (SL.MARKT[1] + SL.MARKT[3]) / 2
    S = sub(W, cx - 30, cz - 26, cx + 30, cz + 26)
    m = _poly_masker(S, vorm)
    rel = np.hypot((S.XX - cx) / 25.0, (S.ZZ - cz) / 20.0)
    nul = np.zeros(S.XX.shape)
    ring = m & (rel > 0.62)
    S.kolom(nul + Y0, nul + Y0 + 12, "minecraft:air", mask=m)
    S.kolom(nul + Y0 - 1, nul + Y0 - 1, b("glad"), mask=m)
    S.kolom(nul + Y0 - 1, nul + Y0 - 1, "minecraft:bricks", mask=m & (rel <= 0.62) & ((np.floor(rel * 12) % 2) == 0))
    S.kolom(nul + Y0 + 6, nul + Y0 + 6, b("kkoper2"), mask=ring & (rel > 0.95))
    S.kolom(nul + Y0 + 7, nul + Y0 + 7, b("glas"), mask=ring & (rel <= 0.95) & (rel > 0.66))
    S.kolom(nul + Y0 + 7, nul + Y0 + 7, b("messing"), mask=ring & (np.abs(rel - 0.80) < 0.03))
    S.kolom(nul + Y0 + 6, nul + Y0 + 6, b("kkoper2"), mask=ring & (rel <= 0.66))
    S.kolom(nul + Y0 + 8, nul + Y0 + 8, plaat("kkoper3", "bottom"), mask=ring & (np.abs(rel - 0.8) < 0.1))
    th = np.degrees(np.arctan2(S.ZZ - cz, S.XX - cx)) % 360
    kol = ring & ((np.abs(rel - 0.97) < 0.035) | (np.abs(rel - 0.64) < 0.035)) & ((th % 15) < 2.5)
    S.kolom(nul + Y0, nul + Y0 + 5, b("kkoper"), mask=kol)
    r = VB.rng_van(17)
    for a in range(0, 360, 20):
        if a in (80, 100, 260, 280, 0, 180):
            continue
        t = math.radians(a + 7)
        x, z = cx + math.cos(t) * 25 * 0.8, cz + math.sin(t) * 20 * 0.8
        x, z = math.floor(x), math.floor(z)
        zet(W, x, Y0, z, r.choice(["minecraft:barrel[facing=up,open=false]", "hout", "minecraft:composter[level=7]"]))
        zet(W, x, Y0 + 3, z, f"minecraft:{r.choice(['pink', 'magenta', 'orange', 'light_blue'])}_wool")
        zet(W, x + 1, Y0, z, r.choice(["minecraft:cake[bites=0]", "minecraft:potted_pink_tulip", "lamp", "minecraft:flower_pot"]))
    plek(W, "markt", cx, Y0, cz + 14)


def blob_gebouw(W, pid, c, r, h, seed, **kw):
    import ostijl as O
    vorm = O.blob(c[0], c[1], r, n=8, var=0.15, seed=seed)
    res = hal(W, vorm, h, seed=seed, **kw)
    plek(W, pid, c[0], Y0, c[1] + r + 2)
    return res


def stadsgebouwen(W):
    blob_gebouw(W, "stadhuis", SL.STADHUIS, 11, 22, 31, onder="steen", mat="baksteen_mokka", band="messing", dak="kkoper3")
    x, z = SL.STADHUIS
    W.cilinder(x + 0.5, z + 0.5, 3.0, Y0 + 22, Y0 + 34, b("baksteen_mokka"))
    top = VM.koepel(W, x + 0.5, z + 0.5, Y0 + 35, 3.6, "ui", spits=not VP.DECO)
    if VP.DECO:
        zet(W, x, top, z, f"guhs:vw_windwijzer[aan={VP.aan()}]")
    blob_gebouw(W, "buispostkantoor", SL.BUISPOST, 8, 14, 32, onder="baksteen_donker", mat="kkoper1", band="messing", glasdak=True)
    blob_gebouw(W, "koekjesbakkerij", SL.BAKKERIJ, 9, 13, 33, onder="baksteen", mat="baksteen_roze", band="hout")
    x, z = SL.BAKKERIJ
    for k in range(3):
        W.cilinder(x - 4 + k * 4, z - 2, 1.0, Y0 + 13, Y0 + 26 + k * 2, b("baksteen_roze"))
    blob_gebouw(W, "ertsstation", SL.ERTSSTATION, 7, 10, 34, onder="baksteen_donker", mat="hout", band="kkoper2")


# ===================================================================================================== houses
def huizen(W):
    t0 = time.time()
    hz = SL.huizen(seed=1)
    for idx, (poly, kl, extra, w, rij) in enumerate(hz):
        c = np.asarray(poly).mean(0)
        r = math.hypot(*c)
        rng = VB.rng_van(idx, 3)
        h = int(34 - 0.085 * r + rng.randint(-5, 8))
        if rng.rand() < 0.08:
            h += 10
        h = max(10, min(44, h))
        wk = int(SL.wijk_van(np.array([c[0]]), np.array([c[1]]))[0])
        H7.huis(W, poly, h, seed=idx + 1, extra=extra, straatw=float(w), wijk=wk, soort="steeg" if w <= 3.5 else "straat")
    W.log(f"huizen: {H7.STATS} ({time.time() - t0:.0f} s)")
    if VP.DECO:
        waslijnen(W)


def waslijnen(W):
    """[zone 7 kaart] washing lines with a motor pulley across the alleys (steegjes 3 wide), every ~16 blocks, 7-10 up."""
    n = 0
    for s in SL.straten():
        if s.soort != "steeg":
            continue
        pts = s.pts
        cum = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(pts, axis=0).T))])
        for t in np.arange(5, cum[-1] - 3, 16):
            k = min(len(pts) - 2, int(np.searchsorted(cum, t)))
            p = pts[k]
            tg = pts[k + 1] - pts[k]
            nx_, nz_ = (0, 1) if abs(tg[0]) >= abs(tg[1]) else (1, 0)     # the line runs across the alley (axis-aligned)
            y = Y0 + 7 + int(t) % 4
            x0_, z0_ = math.floor(p[0]), math.floor(p[1])
            if W.wget(x0_, y, z0_) != "minecraft:air":
                continue
            kanten = []
            for sd in (-1, 1):
                for d in range(1, 6):
                    xx, zz = x0_ + nx_ * sd * d, z0_ + nz_ * sd * d
                    if W.wget(xx, y, zz) != "minecraft:air":
                        kanten.append(d)
                        break
                else:
                    kanten.append(None)
            if None in kanten:
                continue
            as_ = "x" if nx_ else "z"
            cellen = [(x0_ + nx_ * d, z0_ + nz_ * d) for d in range(-kanten[0] + 1, kanten[1])]
            for (xx, zz) in cellen:
                zet(W, xx, y, zz, f"guhs:vw_waslijn[axis={as_}]")
            for sd, (xx, zz) in ((-1, cellen[0]), (1, cellen[-1])):
                zet(W, xx, y, zz, f"guhs:vw_waslijnkatrol[aan={VP.aan()},facing={VP.richting(-nx_ * sd, -nz_ * sd)}]")
            n += 1
    W.log(f"waslijnen: {n}")


# ===================================================================================================== wall + gates
def muur(W):
    m = SL.muur()
    n = len(m)
    stap = 8
    for i in range(0, n, stap):
        p0, p1 = m[i], m[(i + stap) % n]
        S = sub(W, min(p0[0], p1[0]) - 18, min(p0[1], p1[1]) - 18, max(p0[0], p1[0]) + 18, max(p0[1], p1[1]) + 18)
        if S is None:
            continue
        VM.muur_lijn(S, tuple(p0), tuple(p1), h=16, boog=0.0, nat=water_fn, seed=i, dak=True)
    # banners on the outer face of the wall, alternately pink and magenta (every ~30 blocks, not over the water arcades)
    for k in range(0, n, 18):
        q, tg, nv, _ = SL.op_muur(*m[k])
        bx, bz = q[0] + nv[0] * 3.0, q[1] + nv[1] * 3.0
        if water_fn(np.array([bx + nv[0] * 2]), np.array([bz + nv[1] * 2]))[0] and k % 36:
            continue
        VM.vaandel(W, bx, Y0 + 11, bz, tg[0], tg[1], L=8, w=3, kleur="roze_wol" if (k // 18) % 2 else "minecraft:magenta_wool")
    f = SL.muur_features()
    for k, (q, nv, st, nm) in enumerate(f["torens"]):
        VM.toren(W, q[0], q[1], h=28 + (k % 3) * 3, r=5.5, stijl=st, seed=k, buiten=(nv[0], nv[1]))
        plek(W, "toren_" + nm.lower(), q[0] - nv[0] * 8, Y0, q[1] - nv[1] * 8)
    for k, (q, nv, nm) in enumerate(f["bastions"]):
        if nm == "Havenbastion":
            VM.bastion(W, q[0], q[1], h=17, r=6.0, seed=k)
        else:
            VM.bastion(W, q[0], q[1], seed=k)
    for (q, tg, nv, nm, soort) in f["poorten"]:
        if soort in ("groot", "water"):
            continue
        poortje(W, q, tg, nv, {"middel": 8, "klein": 5}[soort], nm)
    VM.zuidpoort(W, 0, 228)
    plek(W, "zuidpoort", 0, Y0, 226)
    plek(W, "zuidpoort_klok", 0, Y0 + 22, 238)
    # the mine railway goes through the wall west of the Mijnpoort: a low arch
    q, tg, nv, _ = SL.op_muur(-25, -250)
    for s in np.arange(-9, 9.5, 0.5):
        for wdt in (-1, 0, 1):
            x, z = q[0] + nv[0] * s + tg[0] * wdt, q[1] + nv[1] * s + tg[1] * wdt
            for y in range(Y0, Y0 + 4):
                zet(W, math.floor(x), y, math.floor(z), "minecraft:air")


def poortje(W, q, tg, nv, bw, nm):
    """A gate through the wall: the passage (bw wide, 6 high, through the wall's thickness), a stone arch and two small
    flanking towers."""
    for s in np.arange(-10, 10.5, 0.5):
        for w in np.arange(-bw / 2, bw / 2 + 0.01, 0.5):
            x, z = q[0] + nv[0] * s + tg[0] * w, q[1] + nv[1] * s + tg[1] * w
            for y in range(Y0, Y0 + 6):
                zet(W, math.floor(x), y, math.floor(z), "minecraft:air")
            zet(W, math.floor(x), Y0 - 1, math.floor(z), "steen2")
            boog = Y0 + 6 + int(round(1.5 * (1 - (2 * w / bw) ** 2)))
            if abs(s) < 3.5:
                zet(W, math.floor(x), boog, math.floor(z), "steen")
    for sd in (-1, 1):
        x, z = q[0] + tg[0] * sd * (bw / 2 + 3.5) + nv[0] * 2, q[1] + tg[1] * sd * (bw / 2 + 3.5) + nv[1] * 2
        VM.toren(W, x, z, h=20, r=3.2, stijl="spits" if bw < 8 else "ui", seed=int(abs(x)) + sd)
    VM.vaandel(W, q[0] + nv[0] * 4.2, Y0 + 14, q[1] + nv[1] * 4.2, tg[0], tg[1], L=6, w=3, kleur="roze_wol", embleem="messing")
    sleutel = nm.lower().split(" ")[0]
    plek(W, sleutel, q[0] + nv[0] * 12, None, q[1] + nv[1] * 12)
    plek(W, sleutel + "_binnen", q[0] - nv[0] * 12, Y0, q[1] - nv[1] * 12)


# ===================================================================================================== canal, haven, tram, vadsnet
def kanaal(W):
    VB.sluis(W, VW.SLUIS[0], VW.SLUIS[1], VW.KANAAL_Z[0] + 1, VW.KANAAL_Z[1] - 1, WATER_Y)
    VB.raderboot(W, -60, int(VW.kanaal_zc(-60)) - 3, WATER_Y, 14, "x", seed=6)
    VB.raderboot(W, -205, int(VW.kanaal_zc(-205)) + 1, WATER_Y, 12, "x", seed=7)
    VB.raderboot(W, 215, int(VW.kanaal_zc(215)) - 2, WATER_Y, 14, "x", seed=8)
    for zz in (VW.KANAAL_Z[0] - 1, VW.KANAAL_Z[0], VW.KANAAL_Z[1], VW.KANAAL_Z[1] + 1):
        doos(W, VW.SLUIS[0] - 3, WATER_Y + 2, zz, VW.SLUIS[1] + 3, WATER_Y + 2, zz, "minecraft:air")
    VM.ophaalbrug(W, 0, VW.KANAAL_Z[0] - 1, VW.KANAAL_Z[1] + 1, WATER_Y)
    plek(W, "ophaalbrug", 0, Y0 + 2, 250)
    plek(W, "brughoofd", 0, Y0 + 1, 272)
    for z in range(VW.KANAAL_Z[1] + 16, PL.LZ1 + 1):
        y = W.boven(0, z) or Y0
        if y > Y0 + 6:
            y = Y0
        VB.doos(W, -3, y - 1, z, 3, y - 1, z, "minecraft:dirt_path")
        VB.doos(W, -3, y, z, 3, y + 3, z, "minecraft:air")
    weg_profiel(W, "zuidweg", [(0, z) for z in range(VW.KANAAL_Z[1] + 2, PL.LZ1 + 1, 4)])
    plek(W, "zuidweg_zuidrand", 0, None, 314)


def haven(W):
    cx, cz = -164, 178
    VB.kraan(W, -190, 148, Y0, 28, 14, (0, 1))
    VB.kraan(W, -140, 150, Y0, 24, 12, (0, 1))
    VB.kraan(W, -124, 178, Y0, 26, 14, (-1, 0))
    VB.raderboot(W, -180, 170, WATER_Y, 16, "x", seed=1)
    VB.raderboot(W, -152, 192, WATER_Y, 12, "x", seed=2)
    vorm = SL.haven_vorm()
    for k in range(0, len(vorm), 4):
        x, z = vorm[k]
        nx_, nz_ = (x - cx), (z - cz)
        L = math.hypot(nx_, nz_) or 1
        px, pz = x + nx_ / L * 2.0, z + nz_ / L * 2.0
        if W.wget(math.floor(px), Y0, math.floor(pz)) == "minecraft:air" and not water_fn(np.array([px]), np.array([pz]))[0]:
            if k % 8 == 0:
                VB.lantaarnpaal(W, math.floor(px), Y0, math.floor(pz), 4)
            else:
                zet(W, math.floor(px), Y0, math.floor(pz), "minecraft:dark_oak_fence")
    plek(W, "binnenhaven", cx + 14, Y0, cz - 30)


def tram(W):
    ym = Y0 + 46
    n = 32
    pts = [(round(math.cos(i * 2 * math.pi / n) * VW.TRAM_R), round(math.sin(i * 2 * math.pi / n) * VW.TRAM_R)) for i in range(n)]
    for i, (x, z) in enumerate(pts):
        if abs(x - 93) < 12 and abs(z - 93) < 12:
            continue
        VB.mast(W, x, z, Y0, ym - Y0, 2, "x" if abs(z) > abs(x) else "z", k="koper2")
        x2, z2 = pts[(i + 1) % n]
        VB.kabel(W, (x, ym + 0.5, z), (x2, ym + 0.5, z2), doorzak=2.0)
    x, z = pts[3]
    VB.kabel(W, (x, ym + 0.5, z), (93, ym + 0.5, 93), doorzak=1.0)
    x, z = pts[5]
    VB.kabel(W, (93, ym + 0.5, 93), (x, ym + 0.5, z), doorzak=1.0)


def vadsnet(W):
    VT.SPAKEN.append((25, 196, "Luchtschiphaven"))   # round 14-15: the 6th spoke (Stationswijk + Luchtschiphaven)
    VT.vadsnet(W)
    VT.zweefplatforms(W)
    VT.vadsspiraal(W, *VT.SPIRAAL)
    VT.tweelingtorens(W)
    VT.passage(W)
    VT.hoogkas(W, *VT.HOOGKAS)
    VT.stoomorgel(W, *SL.ORGEL)
    VT.vadsfontein(W, *SL.FONTEIN)
    VT.meermast(W, *VT.MEERMAST)


def stadstorens(W):
    for (x, z, soort) in VS.STADSTORENS:
        if soort == "klokspits":
            VS.klokspits(W, x, z)
            plek(W, "klokspits", x, Y0, z + 14)
            plek(W, "anker_klokspits_parade", x, Y0 + 16, z + 6)
        elif soort == "taart":
            VS.taarttoren(W, x, z, n=6 if x > 0 else 5, seed=x)
            plek(W, f"taarttoren_{'oost' if x > 0 else 'west'}", x, Y0, z + 11)
        elif soort == "luchthaven":
            VS.luchthaven(W, x, z)
            plek(W, "luchtschiphaven", x, Y0, z + 16)
        else:
            VS.bloementoren(W, x, z)
            plek(W, "bloementoren", x, Y0, z + 12)


# ===================================================================================================== centrale + kerker
def centrale(W):
    VB.centrale(W, 0, 0)
    plek(W, "centrale_plein", 0, Y0, 54)
    for (z0, sd, xs) in ((46, 1, range(-8, 9)), (-34, -1, range(24, 39)), (-34, -1, range(-38, -23))):
        f = "north" if sd > 0 else "south"
        for x in xs:
            zet(W, x, Y0 + 2, z0, trap("steen", f))
            zet(W, x, Y0 + 1, z0 + sd, "steen")
            zet(W, x, Y0 + 2, z0 + sd, "minecraft:air")
            zet(W, x, Y0 + 1, z0 + sd, trap("steen", f))
            zet(W, x, Y0, z0 + 2 * sd, trap("steen", f))
            zet(W, x, Y0 + 1, z0 + 2 * sd, "minecraft:air")
    # a way in: the south door (between the Guhrad's legs) to the Asput with the hatch of the kerker
    doos(W, -2, Y0 + 3, -4, 2, Y0 + 7, 23, "minecraft:air")
    doos(W, -2, Y0 + 2, -4, 2, Y0 + 2, 23, "glad")
    doos(W, -6, Y0 + 3, -10, 6, Y0 + 9, 2, "minecraft:air")
    doos(W, -6, Y0 + 2, -10, 6, Y0 + 2, 2, "glad")
    for (x, z) in ((-5, -9), (5, -9), (-5, 1), (5, 1)):
        zet(W, x, Y0 + 3, z, "lantaarn")
    plek(W, "centrale_asput", 0, Y0 + 3, -1)
    kerker(W)


def _schil(W, S, m, y1, y2, wand):
    """Re-skin the rock round a room/corridor: only solid voxels become wall (carved spaces stay open at every height)."""
    lucht = W.id("minecraft:cave_air")
    w = W.id(b(wand))
    for y in range(int(y1), int(y2) + 1):
        sl = S.v[:, W.vy(y), :]
        sl[m & (sl != 0) & (sl != lucht)] = w


def _vrij(W, S, y):
    """Columns already carved at height y (air or cave air): never walled again."""
    v = S.v[:, W.vy(y), :]
    return (v == 0) | (v == W.id("minecraft:cave_air"))


def _kamer(W, cx, cz, r, y1, y2, rz=None, wand="baksteen_donker", vloer="tuf"):
    rz = rz or r
    S = sub(W, cx - r - 3, cz - rz - 3, cx + r + 3, cz + rz + 3)
    q = ((S.XX - cx) / r) ** 2 + ((S.ZZ - cz) / rz) ** 2
    nul = np.zeros(S.XX.shape)
    rr_ = ((S.XX - cx) / (r + 1.5)) ** 2 + ((S.ZZ - cz) / (rz + 1.5)) ** 2
    _schil(W, S, rr_ <= 1, y1 - 1, y2 + 1, wand)
    S.kolom(nul + y1, nul + y2, "minecraft:cave_air", mask=q <= 1)
    S.kolom(nul + y1 - 1, nul + y1 - 1, b(vloer), mask=q <= 1)


def _gang(W, pts, w, y1, y2, wand="baksteen_donker", vloer="tuf"):
    pts = np.asarray(pts, float)
    x1, z1 = pts.min(0) - w - 2
    x2, z2 = pts.max(0) + w + 2
    S = sub(W, x1, z1, x2, z2)
    d = _lijn_afstand(S.XX, S.ZZ, pts)
    nul = np.zeros(S.XX.shape)
    _schil(W, S, d <= w / 2 + 1.2, y1 - 1, y2 + 1, wand)
    S.kolom(nul + y1, nul + y2, "minecraft:cave_air", mask=d <= w / 2)
    S.kolom(nul + y1 - 1, nul + y1 - 1, b(vloer), mask=d <= w / 2)


def kerker(W):
    """Het Hart van de Centrale (kerker_hart_centrale.png), spaces only: layer A ketelzalen (-2..-10), B tandwielgangen
    (-10..-20), C the silent core hall (-20..-37); the rooms, corridors and spiral stairs between the layers."""
    A1, A2 = Y0 - 9, Y0 - 3
    B1, B2 = Y0 - 19, Y0 - 12
    C1, C2 = Y0 - 36, Y0 - 22
    # the hatch from the Asput (Centrale floor +3) down to layer A
    _kamer(W, 0.5, -3.5, 5, A1, A2)
    _kamer(W, -30, -4, 18, A1, A2, rz=12)
    _kamer(W, 24, -6, 9, A1, A2)
    _gang(W, [(0, -4), (-12, -4)], 4, A1, A1 + 4)
    _gang(W, [(4, -4), (16, -6)], 4, A1, A1 + 4)
    _gang(W, [(30, -2), (38, 6), (40, 14)], 4, A1, A1 + 4)
    for (x, z) in ((-42, -10), (-30, -12), (-18, -10), (-42, 4), (-30, 6), (-18, 4)):
        W.cilinder(x + 0.5, z + 0.5, 2.2, A1, A1 + 4, b("kkoper2"))
        W.bol((x + 0.5, A1 + 5, z + 0.5), 2.2, b("kkoper3"), ymin=A1 + 5)
    for k, x in enumerate((19, 24, 29)):
        zet(W, x, A1 + 1, -12, "lamp")
    _spiraaltrap(W, -1, -5, A1, Y0 + 3, "baksteen_donker")
    # stairs to layer B at (40, 14)
    _kamer(W, 40.5, 14.5, 4, B1, A1 + 3)
    _gang(W, [(40, 14), (36, 28), (20, 38), (0, 42), (-20, 38), (-36, 26), (-42, 10)], 5, B1, B1 + 5)
    _kamer(W, -42, 2, 9, B1, B2)
    _gang(W, [(-42, -6), (-36, -16), (-24, -22)], 4, B1, B1 + 4)
    _kamer(W, -14, -26, 13, B1, B2)
    W.cilinder(-13.5, -25.5, 6.0, B1, B2, b("kkoper1"))
    VB.tandwiel(W, (-13.5, B2 - 1, -25.5), 5.5, "y", 1, "messing", "koper", spaken=6)
    _gang(W, [(-1, -24), (14, -22), (22, -18)], 3, B1, B1 + 4)
    _kamer(W, 26, -16, 6, B1, B1 + 5)
    zet(W, 30, B1, -19, "minecraft:campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]")
    # down to layer C: a spiral in the reuzenrad room's core ring + the Voorkamer
    _kamer(W, -28, -30, 9, C2 - 6, C2)
    _gang(W, [(-22, -22), (-16, -14), (-12, -10)], 5, C2 - 6, C2 - 1)
    _kamer(W, 0.5, -3.5, 18, C1, C2, wand="grauw", vloer="grauw_steen")
    _gang(W, [(-12, -10), (-6, -6)], 5, C1, C2 - 1)
    for k in range(4):
        a = math.radians(45 + k * 90)
        W.cilinder(0.5 + math.cos(a) * 12, -3.5 + math.sin(a) * 12, 1.5, C1, C1 + 7, b("kkoper"))
    W.cilinder(0.5, -3.5, 4.0, C1, C1 + 3, b("grauw"))
    W.cilinder(0.5, -3.5, 3.0, C1 + 4, C1 + 4, b("gloed"))
    _gang(W, [(18, -4), (30, -4)], 4, C1, C1 + 4)
    _kamer(W, 34, -4, 4, C1, C1 + 6)
    # a ramp from the Voorkamer down to the core hall floor (C2-6 -> C1)
    ytop = C2 - 7                       # the Voorkamer corridor's floor block
    for x in range(-16, -10):            # a landing where the corridor meets the ramp (the hall gang cut its floor away)
        for z in range(-12, -6):
            if W.wget(x, ytop, z) in ("minecraft:air", "minecraft:cave_air"):
                zet(W, x, ytop, z, "tuf")
    for i in range(1, ytop - (C1 - 1) + 1):
        x = -11 + i
        y = ytop + 1 - i
        if y <= C1 - 1:
            break
        doos(W, x, C1 - 1, -10, x, y - 1, -8, "tuf")
        doos(W, x, y, -10, x, y, -8, trap("steen", "west"))
        doos(W, x, y + 1, -10, x, y + 4, -8, "minecraft:cave_air")
    # the spirals last: every room/corridor carve above would cut into them
    _spiraaltrap(W, 39, 13, B1, A1, "baksteen_donker")
    for x in range(37, 44):                # a square landing round the spiral at layer A's floor
        for z in range(11, 18):
            if not (38 <= x <= 42 and 12 <= z <= 16):
                zet(W, x, A1 - 1, z, "tuf")
                for yy in range(A1, A1 + 4):
                    zet(W, x, yy, z, "minecraft:cave_air")
    _spiraaltrap(W, -24, -24, C2 - 6, B1, "baksteen_donker")
    plek(W, "kerker_ingang", 0, Y0 + 3, -1)
    plek(W, "kerker_ketelzaal", -30, A1, -4)
    plek(W, "kerker_drukkamer", 24, A1, -6)
    plek(W, "kerker_raderkamer", -42, B1, 2)
    plek(W, "kerker_werkhoek", 26, B1, -16)
    plek(W, "kerker_voorkamer", -28, C2 - 6, -30)
    plek(W, "kerker_kernhal", 0, C1, 8)
    plek(W, "kerker_kernlift", 34, C1, -4)


# ===================================================================================================== countryside
def platteland(W):
    VT.stuwdam = lambda *a, **k: None   # (continent layout: no river to the south-west, so no dam)
    VT.platteland(W)
    for (x, z) in VW.MOLENS:
        g = VL.grond(W, x, z)
        if g is not None and VL.grond(W, x, z) < Y0 + 30:
            VB.windmolen(W, x, z, g)
    for (x, z) in VW.SCHUREN:
        g = VL.grond(W, x, z)
        if g is not None:
            VB.schuur(W, x, z, g, seed=x)
    wegen = {
        "noordweg": [(0, -266), (4, -300), (30, -380), (58, -470), (60, -540), (62, -600)],
        "oostweg": [(262, 0), (300, 30), (400, 52), (480, 64), (560, 44), (639, 40)],
        "hoeveweg": [(240, -146), (244, -150)],
        "kadepad": [(-238, -30), (-240, -90), (-228, -150), (-205, -210), (-214, -300), (-210, -380), (-150, -440)],
        "mijnpad": [(-150, -440), (-100, -420), (-60, -440), (30, -380)],
        "proefveldweg": [(400, 52), (420, -60), (430, -150)],
    }
    for naam, pts in wegen.items():
        VL.pad(W, pts, breed=4 if naam in ("noordweg", "oostweg") else 3, lantaarns=9)
        weg_profiel(W, naam, pts)
    for i, p in enumerate(VPL.PADEN):
        weg_profiel(W, f"karrenpad_{i}", p)
    # the four older vads farms (oogsters, scheerstal, kaaskassen, plantagebakken): a farmyard each
    for (x, z, soort) in VW.BOERDERIJEN:
        VPL.hoeve(W, x, z, None)
        plek(W, "boerderij_" + soort, x, None, z + 4)
    dicht_water(W, 260, -320, 580, -110)
    # the Stoomwals track: the field boss rolls its rounds over the eastern fields (a rolled, flattened dirt loop)
    VL.pad(W, VW.STOOMWALS, breed=5, k="minecraft:coarse_dirt", lantaarns=0)
    weg_profiel(W, "stoomwals", VW.STOOMWALS)
    for i, (x, z) in enumerate(VW.STOOMWALS[:-1]):
        plek(W, f"stoomwals_{i + 1}", x, None, z)
    # woods, orchards and flowers in the east and south-east (the concept only planted the north)
    import vplat as _VP
    rng = VB.rng_van(9, 9, 9)
    for i in range(360):
        x = int(rng.uniform(262, 600))
        z = int(rng.uniform(-150, 262))
        if _VP.VW_in_zone(x, z) or min(abs(z - 50), 9e9) < 8 or _lijn_afstand(np.array([float(x)]), np.array([float(z)]),
                                                                           np.array(VW.STOOMWALS, float))[0] < 6:
            continue
        g = VL.grond(W, x, z)
        if g is None or g < WATER_Y + 1:
            continue
        v = rng.rand()
        if v < 0.5:
            soort = rng.choice(["eik", "berk", "kers", "azalea", "eik"])
            for j in range(int(rng.randint(2, 6))):
                VL.boom(W, x + int(rng.randint(-6, 7)), z + int(rng.randint(-6, 7)), soort, seed=i * 7 + j)
        elif v < 0.7:
            VL.struik(W, x, z, rng.choice(["eik", "azalea"]))
        else:
            for j in range(7):
                xx, zz = x + int(rng.randint(-4, 5)), z + int(rng.randint(-4, 5))
                gg = VL.grond(W, xx, zz)
                if gg is not None and gg > WATER_Y + 1:
                    zet(W, xx, gg, zz, rng.choice(["minecraft:pink_tulip", "minecraft:allium", "minecraft:oxeye_daisy",
                                                   "minecraft:cornflower", "minecraft:short_grass"]))
    for i in range(160):                # the meadows south of the moat (was the Zijdeland bank)
        x = int(rng.uniform(-310, 630))
        z = int(rng.uniform(272, 314))
        if abs(x) < 14 or abs(x - 372) < 14:
            continue
        v = rng.rand()
        if v < 0.35:
            VL.boom(W, x, z, rng.choice(["eik", "kers", "berk"]), seed=900 + i)
        elif v < 0.55:
            VL.struik(W, x, z, rng.choice(["eik", "azalea"]))
        else:
            for j in range(6):
                xx, zz = x + int(rng.randint(-4, 5)), z + int(rng.randint(-4, 5))
                gg = VL.grond(W, xx, zz)
                if gg is not None and gg > WATER_Y + 1 and "grass_block" in W.wget(xx, gg - 1, zz):
                    zet(W, xx, gg, zz, rng.choice(["minecraft:pink_tulip", "minecraft:oxeye_daisy", "minecraft:cornflower",
                                                   "minecraft:short_grass"]))
    VL.boomgaard(W, 300, 120, 340, 150, "appel", stap=6, seed=300)
    VL.boomgaard(W, 440, -120, 480, -96, "kers", stap=6, seed=440)
    # Kopermijn entrance: an arch in a little hill + a tunnel down to a first chamber (spaces only; the mine comes later)
    kx, kz = VW.KOPERMIJN
    g = VL.grond(W, kx, kz) or Y0
    W.bol((kx + 0.5, g - 2, kz - 8.5), 14, b("steen"), ry=9, ymin=g - 2)
    W.bol((kx + 0.5, g + 3, kz - 8.5), 13.5, b("gras"), ry=8.5, ymin=g + 6, keep=False)
    for i in range(-9, 26):
        y = g - max(0, i) // 2
        doos(W, kx - 2, y, kz - i, kx + 2, y + 4, kz - i, "minecraft:cave_air")
        doos(W, kx - 2, y - 1, kz - i, kx + 2, y - 1, kz - i, "minecraft:rail[shape=north_south,waterlogged=false]" if False else "tuf")
        if i % 5 == 0:
            for sx in (-3, 3):
                doos(W, kx + sx, y, kz - i, kx + sx, y + 4, kz - i, "balk")
            doos(W, kx - 3, y + 5, kz - i, kx + 3, y + 5, kz - i, "balk")
    _kamer(W, kx + 0.5, kz - 32, 7, g - 13, g - 8, wand="steen", vloer="tuf")
    for k in range(5):
        a = k * 1.25
        zet(W, math.floor(kx + math.cos(a) * 6), g - 11, math.floor(kz - 32 + math.sin(a) * 5), "minecraft:waxed_oxidized_copper")
    for sx in (-3, 3):
        doos(W, kx + sx, g, kz + 1, kx + sx, g + 5, kz + 1, "balk")
    doos(W, kx - 3, g + 6, kz + 1, kx + 3, g + 6, kz + 1, "balk")
    zet(W, kx - 2, g + 5, kz + 2, "lantaarn_h")
    plek(W, "kopermijn_ingang", kx, g, kz + 4)
    plek(W, "kopermijn_kamer", kx, g - 13, kz - 32)


def dicht_water(W, x1, z1, x2, z2, y1=Y0 - 4, y2=Y0 + 40):
    """Seal open water sides in a box (the brook on the hills): every air cell beside or under a water cell becomes gravel /
    mossy cobble, so nothing can leak once a block update reaches it."""
    S = sub(W, x1, z1, x2, z2)
    w = W.id("minecraft:water[level=0]")
    a, c = W.vy(y1), W.vy(y2)
    for _ in range(3):
        v = S.v[:, a:c, :]
        wat = v == w
        lucht = v == 0
        buur = np.zeros_like(wat)
        buur[1:] |= wat[:-1]
        buur[:-1] |= wat[1:]
        buur[:, :, 1:] |= wat[:, :, :-1]
        buur[:, :, :-1] |= wat[:, :, 1:]
        buur[:, :-1, :] |= wat[:, 1:, :]
        dicht = lucht & buur
        if not dicht.any():
            break
        hz = (np.arange(v.shape[0])[:, None, None] + np.arange(v.shape[2])[None, None, :]) % 3 == 0
        v[dicht & hz] = W.id("minecraft:mossy_cobblestone")
        v[dicht & ~hz] = W.id("minecraft:gravel")


# ===================================================================================================== contraption bases
CONTRA = __import__("os").environ.get("GUHS_Z7_CONTRA") == "1"


def contraptie(W, pid, soort, x, y, z, facing):
    """Records the anchor of a moving contraption (guhs_vw_tools/CONTRA_IDS.md: the block builds its own frame and draws the
    moving parts). GUHS_Z7_CONTRA=1 (only after branch 111-vw-contra is merged) also writes the anchor block into the tile."""
    plek(W, "anker_" + pid, x, y, z)
    if not hasattr(W, "ankers"):
        W.ankers = {}
    W.ankers[pid] = (soort, facing)
    if CONTRA:
        zet(W, x, y, z, f"guhs:vw_contraptie[facing={facing},soort={soort}]")


def _vlak(W, cx, cz, r, y, blok="steen2", hoog=40, rand=None):
    """A flat round floor (top block at y - 1) with air above, r blocks round (cx, cz)."""
    S = sub(W, cx - r - 2, cz - r - 2, cx + r + 2, cz + r + 2)
    rr = np.hypot(S.XX - cx - 0.5, S.ZZ - cz - 0.5)
    nul = np.zeros(rr.shape)
    S.kolom(nul + y, nul + y + hoog, "minecraft:air", mask=rr <= r)
    S.kolom(nul + y - 4, nul + y - 1, b("aarde"), mask=rr <= r)
    S.kolom(nul + y - 1, nul + y - 1, b(blok), mask=rr <= r)
    if rand:
        S.kolom(nul + y - 1, nul + y - 1, b(rand), mask=(rr <= r) & (rr > r - 1.2))


def ankers(W):
    """The ground, water and space round every moving contraption, laid out per CONTRA_IDS.md (the contraption slice's anchor
    block writes the frame itself and draws the moving parts)."""
    # 07 Raderkade: four niches (15 wide, 3 deep, y-7..y+7) in the quay in front of the south wall, canal water in them
    for i, x in enumerate((72, 99, 126, 153)):
        zc = float(VW.kanaal_zc(np.array([float(x)]))[0])
        hw = float(VW.kanaal_hw(np.array([float(x)]))[0])
        zb = int(math.ceil(zc - hw))            # first water row
        az, ay = zb - 4, WATER_Y + 4
        doos(W, x - 7, ay - 7, az + 1, x + 7, ay + 7, az + 3, "minecraft:air")
        doos(W, x - 7, ay - 8, az + 1, x + 7, ay - 8, az + 3, "steen")
        doos(W, x - 7, ay - 7, az + 1, x + 7, WATER_Y, az + 3, "minecraft:water[level=0]")
        doos(W, x - 8, ay - 8, az + 1, x - 8, ay + 8, az + 3, "steen")
        doos(W, x + 8, ay - 8, az + 1, x + 8, ay + 8, az + 3, "steen")
        doos(W, x - 8, ay + 8, az + 1, x + 8, ay + 15, az + 3, "minecraft:air")   # the wheel reaches y+14: open sky
        for sd in (-1, 1):
            zet(W, x + sd * 9, Y0, az + 2, "lantaarn")
        contraptie(W, f"raderkade_{i + 1}", "raderkade", x, ay, az, "south")
    # 13 Poortwachter: knee-deep in the canal west of the bridge, looking south at the arrivals; his right hand turns the crank
    # of the bridge winch on a pier west of him (x-8, y+10)
    px, pz = -19, 250
    doos(W, px - 11, WATER_Y + 1, pz - 4, px + 9, WATER_Y + 24, pz + 5, "minecraft:air")
    doos(W, px - 11, WATER_Y - 5, pz - 4, px + 9, WATER_Y, pz + 5, "minecraft:water[level=0]")
    doos(W, px - 16, WATER_Y - 6, pz - 2, px - 13, WATER_Y + 1, pz + 2, "steen")
    doos(W, px - 16, WATER_Y + 2, pz - 2, px - 13, WATER_Y + 12, pz + 2, "hout")
    doos(W, px - 17, WATER_Y + 13, pz - 3, px - 12, WATER_Y + 13, pz + 3, plaat("kkoper2", "bottom"))
    VB.tandwiel(W, (px - 12.5, WATER_Y + 10.5, pz + 0.5), 2.4, "x", 1, "messing", "koper", tanden=8, spaken=4)
    contraptie(W, "poortwachter", "poortwachter", px, WATER_Y, pz, "south")
    plek(W, "anker_ophaalbrug_deel", 0, Y0 + 1, 244)
    # 10 Raderlift at the lock: the lower basin (canal water) + the upper aqueduct (water surface y+14) to the east
    lx, lz = -97, 250
    doos(W, lx - 6, WATER_Y + 1, lz - 9, lx + 12, WATER_Y + 17, lz + 9, "minecraft:air")
    doos(W, lx - 6, WATER_Y - 4, lz - 9, lx + 12, WATER_Y, lz + 9, "minecraft:water[level=0]")
    ty = WATER_Y + 15                 # (the contraption slice's upper tub: water surface y 77)
    for x in range(lx + 6, lx + 30):
        doos(W, x, ty - 1, lz - 2, x, ty - 1, lz + 2, "kkoper2")
        doos(W, x, ty, lz - 2, x, ty + 1, lz - 2, "kkoper2")
        doos(W, x, ty, lz + 2, x, ty + 1, lz + 2, "kkoper2")
        doos(W, x, ty, lz - 1, x, ty, lz + 1, "minecraft:water[level=0]")
        if (x - lx) % 6 == 0:
            for sd in (-2, 2):
                doos(W, x, WATER_Y - 6, lz + sd, x, ty - 2, lz + sd, "steen")
    doos(W, lx + 30, ty - 1, lz - 4, lx + 36, ty + 1, lz + 4, "kkoper2")
    doos(W, lx + 31, ty, lz - 3, lx + 35, ty, lz + 3, "minecraft:water[level=0]")
    doos(W, lx + 31, ty + 1, lz - 3, lx + 35, ty + 1, lz + 3, "minecraft:air")
    contraptie(W, "raderlift", "raderlift", lx, WATER_Y, lz, "south")
    # 14 Stoomgeisers: the free round plaza (the old klokkentoren spot) by the Klokspits; the frame writes basins, floor lamps
    # and the steam organ at the back (north)
    gx, gz = SL.KLOKTOREN
    S = sub(W, gx - 16, gz - 16, gx + 16, gz + 16)
    rr = np.hypot(S.XX - gx - 0.5, S.ZZ - gz - 0.5)
    nul = np.zeros(rr.shape)
    S.kolom(nul + Y0, nul + Y0 + 40, "minecraft:air", mask=rr <= 13.5)
    S.kolom(nul + Y0 - 1, nul + Y0 - 1, b("glad"), mask=rr <= 13.5)
    S.kolom(nul + Y0 - 1, nul + Y0 - 1, "minecraft:bricks", mask=(rr <= 13.5) & (rr > 12.3))
    for a in range(0, 360, 45):
        if 225 < (a + 22) < 315:
            continue
        t = math.radians(a + 22)
        VB.lantaarnpaal(W, math.floor(gx + 0.5 + math.cos(t) * 12.8), Y0, math.floor(gz + 0.5 + math.sin(t) * 12.8), 4)
    contraptie(W, "stoomgeisers", "stoomgeisers", gx, Y0, gz, "south")
    plek(W, "plein_geiserplein", gx, Y0, gz + 4)
    # 15 Bubbelbatterijen: on the Centrale's terrace (north of the nave, east of the transept), flat 19 x 14, gauges north
    bx, by, bz = 31, Y0 + 3, -25
    doos(W, bx - 9, by, bz - 7, bx + 9, by + 24, bz + 6, "minecraft:air")
    doos(W, bx - 9, by - 1, bz - 7, bx + 9, by - 1, bz + 6, "glad")
    contraptie(W, "bubbelbatterijen", "bubbelbatterijen", bx, by, bz, "north")
    # 16 Vadsschroef: from the west canal (intake at the anchor) up east to a terrace tank outside the wall (water y+11), a culvert
    # through the wall and a raised city reservoir beyond the Walstraat (facing west: the screw climbs east)
    sx, sz = -252, 150
    ry = WATER_Y + 11
    doos(W, sx + 1, WATER_Y + 1, sz - 3, sx + 22, ry + 10, sz + 3, "minecraft:air")
    doos(W, sx + 14, WATER_Y - 1, sz + 2, sx + 22, ry + 1, sz + 9, "steen")
    doos(W, sx + 15, ry, sz + 3, sx + 21, ry, sz + 8, "minecraft:water[level=0]")
    doos(W, sx + 15, ry + 1, sz + 3, sx + 21, ry + 1, sz + 8, "minecraft:air")
    for x in range(sx + 22, sx + 46):
        doos(W, x, ry - 1, sz + 4, x, ry + 2, sz + 7, "minecraft:air")
        doos(W, x, ry - 1, sz + 4, x, ry - 1, sz + 7, "kkoper2")
        doos(W, x, ry, sz + 4, x, ry, sz + 4, "kkoper2")
        doos(W, x, ry, sz + 7, x, ry, sz + 7, "kkoper2")
        doos(W, x, ry, sz + 5, x, ry, sz + 6, "minecraft:water[level=0]")
    rx, rz = sx + 47, sz + 5
    W.cilinder(rx + 0.5, rz + 0.5, 6.5, Y0, ry + 6, "minecraft:air")
    W.cilinder(rx + 0.5, rz + 0.5, 6.0, Y0, ry, b("steen"))
    W.cilinder(rx + 0.5, rz + 0.5, 5.0, ry, ry, "minecraft:water[level=0]")
    W.cilinder(rx + 0.5, rz + 0.5, 6.3, ry + 1, ry + 1, "minecraft:waxed_copper_bars", hollow=1.0)
    contraptie(W, "vadsschroef", "vadsschroef", sx, WATER_Y, sz, "west")
    plek(W, "vadsschroef_reservoir", rx, Y0, rz + 8)
    # 17 Stoomcarrousel: the centre of the Marktplein (a free round 21 wide, floor y-1)
    mx, mz = (SL.MARKT[0] + SL.MARKT[2]) // 2, (SL.MARKT[1] + SL.MARKT[3]) // 2
    _vlak(W, mx, mz, 10.5, Y0, "glad", hoog=18, rand="minecraft:bricks")
    contraptie(W, "stoomcarrousel", "stoomcarrousel", mx, Y0, mz, "south")
    # 11 Hemelorrery: the Academie's aula rotonde roof (built by academie(), spot recorded there)
    p = W.plekken.get("anker_hemelorrery")
    if p:
        contraptie(W, "hemelorrery", "hemelorrery", p[0], p[1], p[2], "south")
    # 08 Zonnekroon: a level meadow (45 x 45 needed; r 48) in the north-east countryside
    zx, zz = 545, -470
    S = sub(W, zx - 54, zz - 54, zx + 54, zz + 54)
    rr = np.hypot(S.XX - zx, S.ZZ - zz)
    hg = S.H[rr <= 48]
    yv = int(np.median(hg)) if hg.size else Y0 - 1
    _vlak(W, zx, zz, 48, yv + 1, "gras", hoog=40)
    _vlak(W, zx, zz, 3, yv + 1, "steen2", hoog=40)
    contraptie(W, "zonnekroon", "zonnekroon", zx, yv + 1, zz, "south")
    # 09 Stormvanger: the flattened top of the weerheuvel (11 x 11 + the globe at x+5..+10), nothing above
    wx, wz = VT.WEERHEUVEL[0], VT.WEERHEUVEL[1]
    gtop = int(round(float(np.max(W.H[W.vx(wx) - 3:W.vx(wx) + 4, W.vz(wz) - 3:W.vz(wz) + 4])))) + 1
    _vlak(W, wx + 3, wz, 11, gtop, "steen2", hoog=70, rand="steen")
    contraptie(W, "stormvanger", "stormvanger", wx, gtop, wz, "south")
    # 12 Windvliegers: three level 5x5 spots on the windpark ridge (the frame writes the winch house), kites fly downwind (+z)
    for i, (x, z) in enumerate(((385, -239), (437, -211), (489, -183))):
        gy = VL.grond(W, x, z) or Y0
        _vlak(W, x, z, 3.5, gy, "hout_licht", hoog=55)
        contraptie(W, f"windvlieger_{i + 1}", "windvlieger", x, gy, z, "south")
    plek(W, "anker_guhrad", 0, Y0 + 32, 30)
    plek(W, "anker_tram_ring", 0, Y0 + 46, 0)


# ===================================================================================================== the Noordhaven (test client 1)
def noordhaven(W):
    """De Noordhaven at the end of the Noordweg (world ~3900, -2040): a stone quay with bollards, two timber piers round the berth
    of the big vadskracht steamship (anker_vadsschip, the contraption slice's entity), a mole with a striped lighthouse, the
    harbour master's house, a warehouse, two cranes, cargo, lanterns and a glowing vads conduit to the tanks on the quay."""
    X1, X2, ZQ, ZL = -12, 132, -546, -512           # the harbour box: quay line ZQ, land up to ZL
    S = sub(W, X1, PL.LZ0, X2, ZL)
    X, Z = S.XX, S.ZZ
    kern = (X >= 0) & (X <= 120) & (Z >= ZQ + 1) & (Z <= -530)
    d = np.maximum(np.maximum(0 - X, X - 120), np.maximum(ZQ + 1 - Z, Z - (-530))).clip(0, None)
    t = np.clip(d / 18.0, 0, 1)
    t = t * t * (3 - 2 * t)
    land = Z > ZQ
    Hold = S.H
    Hn = np.floor(Y0 - 1 + (np.maximum(Hold, WATER_Y) - (Y0 - 1)) * t)
    nul = np.zeros(X.shape)
    S.kolom(Hn + 1, nul + Y0 + 45, "minecraft:air", mask=land)
    S.kolom(nul + 40, Hn - 1, b("steen"), mask=land)
    S.kolom(Hn, Hn, b("gras"), mask=land)
    S.kolom(Hn - 3, Hn - 1, b("aarde"), mask=land & (t > 0))
    pave = S.kies(["minecraft:stone_bricks", "minecraft:polished_andesite", "minecraft:cobblestone"], [0.55, 0.3, 0.15], X, 0, Z, seed=91)
    S.kolom(nul + Y0 - 1, nul + Y0 - 1, None, mask=kern, laagfn=lambda y, m: pave)
    # the basin: water to y 62 over a dredged floor (52; the berth 55)
    zee = (Z <= ZQ) & (X >= X1) & (X <= X2)
    S.kolom(nul + 40, nul + 52, b("steen"), mask=zee)
    S.kolom(nul + 52, nul + 52, "minecraft:sand", mask=zee)
    S.kolom(nul + 53, nul + WATER_Y, "minecraft:water[level=0]", mask=zee)
    S.kolom(nul + WATER_Y + 1, nul + Y0 + 60, "minecraft:air", mask=zee)
    # quay wall + bollards
    doos(W, 0, 50, ZQ, 120, Y0 - 1, ZQ, "steen")
    doos(W, 0, Y0 - 1, ZQ, 120, Y0 - 1, ZQ, "minecraft:polished_andesite")
    for x in range(3, 120, 6):
        if 44 <= x <= 76:
            continue
        zet(W, x, Y0, ZQ + 1, "minecraft:stone_brick_wall")
    # two timber piers round the berth (x 54..66), and a stone mole with the lighthouse in the west
    for (pa, pb) in ((46, 49), (71, 74)):
        for z in range(PL.LZ0, ZQ):
            doos(W, pa, Y0 - 1, z, pb, Y0 - 1, z, "minecraft:spruce_planks")
            if z % 4 == 0:
                for x in (pa, pb):
                    doos(W, x, 52, z, x, Y0 - 2, z, "minecraft:spruce_log[axis=y]")
        for z in range(PL.LZ0 + 2, ZQ, 8):
            VB.lantaarnpaal(W, pa if pa < 60 else pb, Y0, z, 3)
        for z in range(PL.LZ0 + 4, ZQ - 2, 8):
            zet(W, pb if pa < 60 else pa, Y0, z, "minecraft:spruce_fence")
    doos(W, 0, 50, PL.LZ0, 9, Y0 - 1, ZQ, "steen")
    doos(W, 0, Y0 - 1, PL.LZ0, 9, Y0 - 1, ZQ, "minecraft:stone_bricks")
    lx, lz = 4, PL.LZ0 + 9
    W.cilinder(lx + 0.5, lz + 0.5, 5.0, Y0, Y0 + 1, b("steen"))
    for y in range(Y0 + 2, Y0 + 32):
        W.cilinder(lx + 0.5, lz + 0.5, 3.6, y, y, b("baksteen_roze") if (y // 4) % 2 else "minecraft:white_terracotta")
    for y in range(Y0 + 6, Y0 + 30, 6):
        zet(W, lx, y, lz + 3, "glas")
    zet(W, lx, Y0 + 1, lz + 5, trap("steen", "north"))      # run-over rule: two steps up the plinth to the door
    zet(W, lx, Y0 + 2, lz + 5, "minecraft:air")
    zet(W, lx, Y0, lz + 6, trap("steen", "north"))
    zet(W, lx, Y0 + 1, lz + 6, "minecraft:air")
    zet(W, lx, Y0 + 2, lz + 4, "minecraft:iron_door[facing=north,half=lower,hinge=left,open=false,powered=false]")
    zet(W, lx, Y0 + 3, lz + 4, "minecraft:iron_door[facing=north,half=upper,hinge=left,open=false,powered=false]")
    yg = Y0 + 32
    W.cilinder(lx + 0.5, lz + 0.5, 5.4, yg, yg, plaat("kkoper2", "top"))
    W.cilinder(lx + 0.5, lz + 0.5, 5.4, yg + 1, yg + 1, "minecraft:waxed_copper_bars", hollow=0.9)
    W.cilinder(lx + 0.5, lz + 0.5, 3.0, yg + 1, yg + 4, b("glas"), hollow=1.0)
    W.cilinder(lx + 0.5, lz + 0.5, 1.8, yg + 1, yg + 4, b("gloed"))
    top = VM.koepel(W, lx + 0.5, lz + 0.5, yg + 5, 3.6, "ui", spits=not VP.DECO)
    if VP.DECO:
        zet(W, lx, top, lz, f"guhs:vw_windwijzer[aan={VP.aan()}]")
    plek(W, "noordhaven_vuurtoren", lx + 1, Y0, lz + 6)
    # harbour master's house + warehouse on the quay
    import ostijl as O
    hal(W, O.blob(104, -526, 7, n=8, var=0.15, seed=81), 12, onder="baksteen_donker", mat="baksteen_mokka", band="kkoper1",
        terras=True, seed=81)
    if VP.DECO:
        zet(W, 104, Y0 + 13, -526, f"guhs:vw_dakwindroos[aan={VP.aan()},facing=west]")
    plek(W, "noordhaven_havenmeester", 104, Y0, -517)
    hal(W, [(10, -532), (34, -532), (36, -520), (8, -520)], 10, onder="baksteen", mat="hout", band="balk", raam=4, seed=82)
    plek(W, "noordhaven_pakhuis", 22, Y0, -534)
    # cranes on the quay edge, reaching over the water
    VB.kraan(W, 38, ZQ + 2, Y0, 24, 12, (0, -1))
    VB.kraan(W, 82, ZQ + 2, Y0, 22, 12, (0, -1))
    VB.raderboot(W, 26, -561, WATER_Y, 14, "z", seed=11)      # paddle steamers moored beside the piers
    VB.raderboot(W, 100, -562, WATER_Y, 16, "z", seed=12)
    # cargo: crates, barrels, hay, vads tanks
    r = VB.rng_van(4, 7, 1)
    for (cx, cz) in ((18, -541), (24, -540), (90, -541), (96, -540), (112, -541)):
        for dx in range(2):
            for dz in range(2):
                for dy in range(int(r.randint(1, 3))):
                    zet(W, cx + dx, Y0 + dy, cz + dz, r.choice(["minecraft:barrel[facing=up,open=false]", "minecraft:spruce_planks",
                                                                  "minecraft:hay_block[axis=y]", "minecraft:barrel[facing=north,open=false]"]))
    for i, x in enumerate((60, 64, 68)):
        VT.vadsvat(W, x + 30, -536, Y0, 1.6, 3)
    # the glowing vads conduit from the harbour house along the back of the quay to the tanks (on aquaduct pillars)
    VT.gloeibuis(W, [(96, Y0 + 6, -532), (60, Y0 + 6, -532)])
    for x in range(60, 97, 6):
        if VP.DECO:
            doos(W, x, Y0, -532, x, Y0 + 4, -532, "guhs:vw_aquaductpijler")
            zet(W, x, Y0 + 5, -532, f"guhs:vw_aquaductpijler_kop[aan={VP.aan()}]")
        else:
            doos(W, x, Y0, -532, x, Y0 + 5, -532, "kkoper2")
    VT.klephuisje(W, 58, -532, Y0 + 6)
    for x in range(4, 121, 10):
        if not (44 <= x <= 76):
            VB.lantaarnpaal(W, x, Y0, ZQ + 3, 4)
    plek(W, "noordhaven", 60, Y0, -538)
    contraptie(W, "vadsschip", "vadsschip", 60, WATER_Y, -562, "north")


# ===================================================================================================== supports (test client 1)
_LIJN = ("chain", "vadstouw", "vw_gloeibuis", "vw_buizenpost", "vw_waslijn")
_ZACHT = ("air", "water", "leaves", "short_grass", "tall_grass", "fern", "flower", "tulip", "allium", "daisy", "bluet", "poppy",
          "lantern", "lampion", "torch", "carpet", "vine", "chain", "sign", "bush", "sugar_cane", "lily", "petals", "sapling",
          "button", "cave_vines", "gloeiranken", "vadstouw", "gloeibuis", "buizenpost", "ontladingsboog", "vw_waslijn")


def _vast_lijst(W):
    uit = []
    for s in W.pal:
        n = s.split("[")[0]
        zacht = any(w in n for w in _ZACHT) and not n.endswith(("katrol", "postzuil", "klephuisje", "buizenverdeler"))
        uit.append(not zacht)
    v = np.array(uit, bool)
    v[0] = False
    return v


def steun_lijnen(W, y1=46, y2=240):
    """Every cable/chain/conduit run (face to face) must be held by something solid at both ends: an unsupported end gets a
    post down to the ground (a lattice mast under a cable, an aquaduct pillar under a gloeibuis); runs with no hold at all and
    a short length go. Returns (runs, posts, removed)."""
    vast = _vast_lijst(W)
    lijn = np.array([any(w in s.split("[")[0] for w in _LIJN) and "katrol" not in s for s in W.pal], bool)
    a, c = W.vy(y1), W.vy(y2)
    m = lijn[W.v[:, a:c, :]]
    cel = set(zip(*[t.tolist() for t in np.nonzero(m)]))
    cel = {(i, j + a, k) for (i, j, k) in cel}
    gezien, runs = set(), []
    for c0 in cel:
        if c0 in gezien:
            continue
        stapel, run = [c0], []
        gezien.add(c0)
        while stapel:
            p = stapel.pop()
            run.append(p)
            for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                q = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
                if q in cel and q not in gezien:
                    gezien.add(q)
                    stapel.append(q)
        runs.append(run)
    X, Y, Zs = W.v.shape
    lucht = (W.id("minecraft:air"), W.id("minecraft:cave_air"))

    def gesteund(p, run_set):
        for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            q = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
            if q in run_set or not (0 <= q[0] < X and 0 <= q[1] < Y and 0 <= q[2] < Zs):
                continue
            if vast[W.v[q]]:
                return True
        return False

    def paal(p, buis):
        i, j, k = p
        y = j - 1
        while y > 0 and (W.v[i, y, k] in lucht or W.pal[W.v[i, y, k]].startswith("minecraft:water")) and j - y < 60:
            y -= 1
        if j - y >= 60 or y <= 0:
            return False
        for yy in range(y + 1, j):
            W.v[i, yy, k] = W.id("guhs:vw_aquaductpijler" if buis else "guhs:vw_vakwerkmast")
        if buis and j - 1 > y + 1:
            W.v[i, j - 1, k] = W.id(f"guhs:vw_aquaductpijler_kop[aan={VP.aan()}]")
        return True
    palen = weg = 0
    for run in runs:
        rs = set(run)
        uiteinden = [p for p in run if sum((p[0] + d[0], p[1] + d[1], p[2] + d[2]) in rs for d in
                                           ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))) <= 1] or run[:1]
        if len({(p[0], p[2]) for p in run}) == 1:      # a vertical hanging chain: held at the top is enough
            top = max(run, key=lambda p: p[1])
            if gesteund(top, rs) or any(gesteund(p, rs) for p in run):
                continue
        los = [p for p in uiteinden if not gesteund(p, rs)]
        if not los:
            continue
        if len(los) == len(uiteinden) and not any(gesteund(p, rs) for p in run) and len(run) < 8:
            for p in run:
                W.v[p] = 0
            weg += 1
            continue
        buis = "gloeibuis" in W.pal[W.v[los[0]]] or "buizenpost" in W.pal[W.v[los[0]]]
        for p in los:
            palen += paal(p, buis)
    W.log(f"steun: {len(runs)} lijnen, {palen} palen gezet, {weg} losse stukjes weg")
    return len(runs), palen, weg


def bomen_opruimen(W, y1=56, y2=160):
    """No floating tree parts: a group of logs + leaves (26-connected) must have a log standing on real ground (or, without
    logs, a leaf touching something solid); the rest (crowns cut by a later flattening, a tree on a cable) goes."""
    from scipy import ndimage
    vast = _vast_lijst(W)
    naam = [s.split("[")[0] for s in W.pal]
    is_log = np.array([n.endswith(("_log", "_wood")) and "stripped" not in n for n in naam])
    is_blad = np.array([n.endswith("_leaves") for n in naam])
    a, c = W.vy(y1), W.vy(y2)
    V = W.v[:, a:c, :]
    B = is_log[V] | is_blad[V]
    lab, n = ndimage.label(B, structure=np.ones((3, 3, 3), bool))
    if n == 0:
        return 0
    logs = is_log[V]
    Sv = vast[V] & ~B
    grond = np.zeros_like(B)
    grond[:, 1:, :] = logs[:, 1:, :] & Sv[:, :-1, :]
    raak = np.zeros_like(B)
    for ax in range(3):
        for s in (1, -1):
            raak |= np.roll(Sv, s, axis=ax)
    raak &= B
    idx = np.arange(1, n + 1)
    ng = ndimage.sum(grond, lab, idx)
    nl = ndimage.sum(logs, lab, idx)
    nr = ndimage.sum(raak, lab, idx)
    weg = idx[((nl > 0) & (ng == 0)) | ((nl == 0) & (nr == 0))]
    if len(weg):
        V[np.isin(lab, weg)] = 0
    W.log(f"bomen: {n} groepen, {len(weg)} zwevende weg")
    return len(weg)


# ===================================================================================================== campfires + spots
def kampvuren(W):
    for k, (x, y, z) in PL.KAMPVUREN.items():
        g = y if y is not None else int(W.H[W.vx(x), W.vz(z)]) + 1
        doos(W, x - 3, g - 1, z - 3, x + 3, g - 1, z + 3, "minecraft:coarse_dirt" if y is None else "steen2")
        doos(W, x - 3, g, z - 3, x + 3, g + 3, z + 3, "minecraft:air")
        zet(W, x, g, z, "minecraft:campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]")
        for (dx, dz, f) in ((0, -2, "south"), (0, 2, "north")):
            zet(W, x + dx - 1, g, z + dz, f"minecraft:stripped_spruce_log[axis=x]")
            zet(W, x + dx + 1, g, z + dz, f"minecraft:stripped_spruce_log[axis=x]")
        plek(W, k, x, g, z)


def terugportaal(W):
    """1.11: Vadswatt's central return portal (like every safe town) on the Centrale plein, at the spot written in
    data/guhs/vadsrijk/terugportalen.txt by tools/vadsrijk/stadsleven/terugportalen.py (same look, same blocks as its live patch
    portaal_vadswatt.json); stamped here too so a zone-7 regeneration keeps it."""
    import os
    import sys
    vr = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
    data = os.path.join(vr, "..", "..", "src", "main", "resources", "data", "guhs", "vadsrijk", "terugportalen.txt")
    plek_ = None
    for r in open(data, encoding="utf-8"):
        d = r.split()
        if len(d) >= 10 and d[0] == "terugportaal" and d[1] == "vadswatt":
            plek_ = (int(d[2]) - PL.DX, int(d[3]), int(d[4]) - PL.DZ, d[5], (int(d[7]) - PL.DX, int(d[8]), int(d[9]) - PL.DZ))
    if plek_ is None:
        W.log("terugportaal vadswatt: niet in terugportalen.txt (run stadsleven/terugportalen.py --stad vadswatt --droog)")
        return
    sys.path.insert(0, os.path.join(vr, "stadsleven"))
    import terugportalen as TP
    cx, y, cz, as_, poi = plek_
    for u in range(-5, 6):                          # clear above the floor + its walking ring
        for w in range(-3, 4):
            x, _, z = TP.wereld(cx, 0, cz, as_, u, 0, w)
            doos(W, x, y, z, x, y + TP.VRIJ, z, "minecraft:air")
    for (u, v, w, st) in TP.ontwerp(as_):
        x, yy, z = TP.wereld(cx, y, cz, as_, u, v, w)
        zet(W, x, yy, z, st)
    plek(W, "terugportaal_vadswatt", *poi)


def plan_plekken(W):
    """Plan spots that no builder recorded (poi7 snaps them onto the ground)."""
    for k, v in PL.P.items():
        if k not in getattr(W, "plekken", {}):
            plek(W, k, *v)
    for k, v in PL.ANKERS.items():
        if "anker_" + k not in W.plekken:
            plek(W, "anker_" + k, v[0], v[1], v[2])


# ===================================================================================================== all
def bouw(W, log=print):
    W.log = log
    t0 = time.time()
    land(W)
    log(f"land ({time.time() - t0:.0f} s)")
    straten(W)
    pleinen(W)
    log(f"straten + pleinen ({time.time() - t0:.0f} s)")
    import fundering7                                   # X-KAART: the ground heights (land + streets) for the foundation pass
    W.terrein = fundering7.terrein_top(W)
    centrale(W)
    wijstoren(W)
    raderstation(W)
    gieterij(W)
    academie(W)
    markt(W)
    stadsgebouwen(W)
    log(f"landmarks ({time.time() - t0:.0f} s)")
    huizen(W)
    log(f"huizen ({time.time() - t0:.0f} s)")
    stadstorens(W)
    vadsnet(W)
    tram(W)
    log(f"vadsnet + torens ({time.time() - t0:.0f} s)")
    haven(W)
    muur(W)
    kanaal(W)
    log(f"muur + kanaal ({time.time() - t0:.0f} s)")
    VW.oevergroen(W)
    platteland(W)
    noordhaven(W)
    log(f"platteland + Noordhaven ({time.time() - t0:.0f} s)")
    ankers(W)
    kampvuren(W)
    terugportaal(W)
    import putjes7
    putjes7.vul_putjes(W, log=log)
    steun_lijnen(W)
    bomen_opruimen(W)
    plan_plekken(W)
    log(f"ankers + kampvuren ({time.time() - t0:.0f} s)")
