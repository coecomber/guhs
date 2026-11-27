"""[zone 7 kaart] Organic Vadswatt town houses on the footprints of the approved city plan (outlines/stadlayout.huizen).

Every footprint is a quad that follows the bend of its street (front = the street side). The house is voxelised from that
polygon, so rows of houses bend with the streets instead of standing in a grid: user rule "niets te rechthoekig".
Per house: storeys of 4 (ground floor 5) in a style of vhuis.STIJLEN (materials per storey, string courses, corner posts),
jettied upper storeys (the front kraagt 1 uit, sometimes 2), windows with lit panes (raamlicht behind the glass, dark when
VP.STIL), shutters and sills, an iron door (fake door rule), shop fronts with copper awnings, and a roof: hipped copper
(distance-transform roof that follows any footprint, chimneys) or a flat roof terrace (railing, water tank, pigeon loft,
greenhouse, planters, steam whistle). The plan's extras become an erker (bay window on consoles) or a corbelled corner
turret with a dome.
Houses are filled solid; the tile writer hollows enclosed blocks.
"""
import math

import numpy as np
from matplotlib.path import Path
from scipy import ndimage

import vpalet as VP
from vpalet import b, trap, plaat, staaf
import vbouw as VB
from vbouw import Y0

STIJLEN = [  # (ground floor, storeys, string course, corner post, top storey or None), weight
    (("baksteen_donker", "baksteen", "steen", "baksteen", None), 3),
    (("baksteen", "hout", "balk", "balk", None), 2),
    (("baksteen_donker", "kkoper1", "messing", "beitel", "kkoper2"), 2),
    (("steen", "baksteen_mokka", "hout", "balk", "hout"), 2),
    (("baksteen", "baksteen", "kkoper2", "baksteen_donker", None), 2),
    (("baksteen", "kkoper3", "messing", "beitel3", None), 1),
    (("steen", "baksteen", "kkoper", "baksteen_donker", "kkoper"), 2),
    (("tuf", "baksteen_bruin", "steen", "tuf", None), 1),
    (("baksteen_donker", "baksteen_roze", "steen", "baksteen", None), 1),
]
_SW = np.array([w for _, w in STIJLEN], float)
_SW /= _SW.sum()
DAK = ["kkoper", "kkoper1", "kkoper2", "kkoper3", "kkoper3", "kkoper2", "baksteen", "baksteen_donker", "kkoper3"]
LUIK = ["dark_oak", "spruce", "waxed_copper", "waxed_weathered_copper", "mangrove", "cherry"]
DIRN = {(0, -1): "north", (0, 1): "south", (-1, 0): "west", (1, 0): "east"}
TEGEN = {"north": "south", "south": "north", "west": "east", "east": "west"}
BLOEM = ["minecraft:potted_red_tulip", "minecraft:potted_azure_bluet", "minecraft:potted_pink_tulip", "minecraft:potted_fern",
         "minecraft:potted_allium", "minecraft:potted_cornflower"]

STATS = {"huizen": 0, "terras": 0, "erker": 0, "torentje": 0, "winkel": 0, "deco": 0}
# [zone 7 kaart] the district of the house being built (stadlayout.WIJKEN index: 0 Ambacht, 1 Uitvinders, 2 Station, 3 Haven,
# 4 Hoeden, 5 Markt) and its street kind: chooses the small vadskracht contraptions (wow_01..06) on roofs and facades
WIJK = [-1]
SOORT = ["straat"]
NOK = [0, 0]          # per house: ridge contraptions left, clockwork birds left


def _deco(s):
    STATS["deco"] += 1
    return s


def _nok(Bw, i, y, j, r, front):
    """Something on a ridge cell: per district a turbine / sunflower, sometimes a clockwork bird."""
    if not VP.DECO:
        if r.rand() < 0.08:
            Bw.zet(i, y, j, staaf("y"))
        return
    w = WIJK[0]
    v = r.rand()
    if NOK[0] > 0 and w in (0, 3) and v < 0.2:
        NOK[0] -= 1
        Bw.zet(i, y, j, _deco(f"guhs:vw_dakwindroos[aan={VP.aan()},facing=west]"))
    elif NOK[0] > 0 and w == 1 and v < 0.2:
        NOK[0] -= 1
        Bw.zet(i, y, j, _deco(f"guhs:vw_zonnebloempaneel[aan={VP.aan()}]"))
    elif NOK[1] > 0 and v > 0.9:
        NOK[1] -= 1
        Bw.zet(i, y, j, _deco(f"guhs:vw_automaatvogeltje[aan={VP.aan()},facing={front}]"))


def _raster(poly, x0, z0, nx, nz):
    xs = x0 + np.arange(nx) + 0.5
    zs = z0 + np.arange(nz) + 0.5
    X, Z = np.meshgrid(xs, zs, indexing="ij")
    return Path(poly).contains_points(np.c_[X.ravel(), Z.ravel()]).reshape(nx, nz)


def _rand(M):
    """Boundary cells of M (a 4-neighbour outside) and their outward axis direction (dx, dz) (0, 0 at corners)."""
    P = np.pad(M, 1)
    out = {}
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        nb = P[1 + dx:P.shape[0] - 1 + dx, 1 + dz:P.shape[1] - 1 + dz]
        out[(dx, dz)] = M & ~nb
    rand = np.zeros(M.shape, bool)
    for v in out.values():
        rand |= v
    return rand, out


class Bouw:
    """Writes into a local sub-box of the world (fast numpy slices)."""

    def __init__(self, W, x0, z0, nx, nz):
        self.W = W
        self.x0, self.z0 = x0, z0
        self.i0, self.j0 = W.vx(x0), W.vz(z0)
        self.nx, self.nz = nx, nz
        X, _, Z = W.v.shape
        self.ok = 0 <= self.i0 and 0 <= self.j0 and self.i0 + nx <= X and self.j0 + nz <= Z

    def kol(self, M, y1, y2, s):
        if y2 < y1:
            return
        a, c = self.W.vy(y1), self.W.vy(y2) + 1
        sub = self.W.v[self.i0:self.i0 + self.nx, a:c, self.j0:self.j0 + self.nz]
        sub[np.broadcast_to(M[:, None, :], sub.shape)] = self.W.id(b(s))

    def zet(self, i, y, j, s):
        if 0 <= i < self.nx and 0 <= j < self.nz:
            VB.zet(self.W, self.x0 + i, y, self.z0 + j, s)

    def leeg_op(self, i, y, j):
        if not (0 <= i < self.nx and 0 <= j < self.nz):
            return False
        return self.W.wget(self.x0 + i, y, self.z0 + j) in ("minecraft:air", "minecraft:cave_air")


def huis(W, poly, h, seed, extra=None, straatw=5.0, terras=None, wijk=-1, soort="straat"):
    poly = np.asarray(poly, float)
    F, B = poly[:4], poly[4:][::-1]
    r = VB.rng_van(seed, 77)
    n = (B - F).mean(0)
    n /= (np.hypot(*n) + 1e-9)
    x0, z0 = int(math.floor(poly[:, 0].min())) - 4, int(math.floor(poly[:, 1].min())) - 4
    nx, nz = int(math.ceil(poly[:, 0].max())) + 5 - x0, int(math.ceil(poly[:, 1].max())) + 5 - z0
    Bw = Bouw(W, x0, z0, nx, nz)
    if not Bw.ok:
        return
    M0 = _raster(poly, x0, z0, nx, nz)
    if M0.sum() < 10:
        return
    STATS["huizen"] += 1
    WIJK[0], SOORT[0] = wijk, soort
    NOK[0] = (1 + (r.rand() < 0.3)) if r.rand() < 0.45 else 0
    NOK[1] = 1 if r.rand() < 0.07 else 0
    voor = DIRN.get((int(round(-n[0])), int(round(-n[1]))), "south") if abs(n[0]) != abs(n[1]) else "south"
    stijl = STIJLEN[int(np.searchsorted(np.cumsum(_SW), r.rand()))][0]
    if VP.STIL:
        pass
    kraag = r.rand() < 0.6 and straatw >= 3.5
    Fj = F - n * 1.0
    Mj = _raster(np.vstack([Fj, B[::-1]]), x0, z0, nx, nz) | M0 if kraag else M0
    kraag2 = kraag and r.rand() < 0.3 and straatw >= 4.5
    Mj2 = _raster(np.vstack([F - n * 2.0, B[::-1]]), x0, z0, nx, nz) | M0 if kraag2 else Mj
    nf = max(2, int(round((h - 5) / 4.0)) + 1)
    hoogten = [5] + [4] * (nf - 1)
    hoek_pts = [F[0], F[-1], B[0], B[-1]]
    xs = x0 + np.arange(nx) + 0.5
    zs = z0 + np.arange(nz) + 0.5
    X, Z = np.meshgrid(xs, zs, indexing="ij")
    hoekm = np.zeros(M0.shape, bool)
    for p in hoek_pts:
        hoekm |= np.hypot(X - p[0], Z - p[1]) < 1.25
    gl, mat, band, hoekk, topm = stijl
    luik = LUIK[r.randint(len(LUIK))]
    raamsoort = r.choice(["smal", "smal", "breed", "hoog", "rond"])
    stap = 3 if raamsoort != "breed" else 4
    winkel = r.rand() < 0.35 and straatw >= 4
    if winkel:
        STATS["winkel"] += 1
    y = Y0
    Mtop = M0
    for f, hf in enumerate(hoogten):
        M = M0 if f == 0 else (Mj if f < 3 or not kraag2 else Mj2)
        m_mat = gl if f == 0 else (topm if (topm and f == nf - 1) else mat)
        Bw.kol(M, y, y + hf - 1, m_mat)
        rand, dirs = _rand(M)
        Bw.kol(rand & hoekm, y, y + hf - 1, hoekk)
        if f > 0:
            Bw.kol(rand, y, y, band)
            onder = M & ~(M0 if f == 1 else Mtop)
            if onder.any():   # the jetty's underside: upside-down stairs (consoles)
                for (dx, dz), m in dirs.items():
                    for (i, j) in np.argwhere(m & onder):
                        Bw.zet(i, y, j, (f"guhs:vw_gevelconsole{'_hout' if band in ('hout', 'balk') else ''}[facing={DIRN[(dx, dz)]}]"
                                         if VP.DECO else trap(band if band in ("steen", "baksteen", "hout") else "steen", TEGEN[DIRN[(dx, dz)]], "top")))
        # windows / door / shop front on the facades
        for (dx, dz), m in dirs.items():
            u_as = (-dz, dx)
            fac = DIRN[(dx, dz)]
            cel = np.argwhere(m & ~hoekm)
            for (i, j) in cel:
                u = (x0 + i) * u_as[0] + (z0 + j) * u_as[1]
                if f == 0:
                    if winkel and (dx * n[0] + dz * n[1]) < -0.5:
                        if u % 4 != 0:
                            for yy in (y + 1, y + 2):
                                Bw.zet(i, yy, j, "glas")
                                Bw.zet(i - dx, yy, j - dz, "raamlicht")
                        if Bw.leeg_op(i + dx, y + 3, j + dz):
                            Bw.zet(i + dx, y + 3, j + dz, plaat("kkoper" if u % 2 else "kkoper2", "top"))
                        if VP.DECO and u % 11 == 5 and Bw.leeg_op(i + dx, y + 4, j + dz):
                            Bw.zet(i + dx, y + 4, j + dz, _deco(f"guhs:vw_lichtreclame[aan={VP.aan()},facing={fac}]"))
                    elif u % stap == 1:
                        for yy in (y + 2, y + 3):
                            Bw.zet(i, yy, j, "glas")
                            Bw.zet(i - dx, yy, j - dz, "raamlicht")
                    continue
                if u % stap == 1 or (raamsoort == "breed" and u % stap == 2):
                    hoog = 3 if raamsoort == "hoog" else 2
                    uurwerk = VP.DECO and r.rand() < 0.012
                    for k in range(hoog):
                        Bw.zet(i, y + 1 + k, j, _deco(f"guhs:vw_uurwerkraam[aan={VP.aan()},facing={fac}]") if uurwerk and k == 0 else "glas")
                        Bw.zet(i - dx, y + 1 + k, j - dz, "raamlicht")
                    if raamsoort == "rond":
                        Bw.zet(i, y + 3, j, "rooster")
                    if Bw.leeg_op(i + dx, y, j + dz):
                        Bw.zet(i + dx, y, j + dz, plaat("steen" if r.rand() < 0.7 else "kkoper", "top"))
                        if VP.DECO and r.rand() < 0.015:
                            Bw.zet(i + dx, y, j + dz, _deco(f"guhs:vw_sproeibloembak[aan={VP.aan()},facing={fac}]"))
                        elif r.rand() < 0.18:
                            Bw.zet(i + dx, y + 1, j + dz, BLOEM[r.randint(len(BLOEM))])
                    if raamsoort in ("smal", "hoog") and r.rand() < 0.45:
                        for (ii, jj) in ((i + dz, j - dx), (i - dz, j + dx)):
                            if Bw.leeg_op(ii + dx, y + 1, jj + dz) and M[ii, jj] if 0 <= ii < nx and 0 <= jj < nz else False:
                                for k in range(hoog):
                                    Bw.zet(ii + dx, y + 1 + k, jj + dz, f"minecraft:{luik}_trapdoor[facing={fac},half=bottom,"
                                                                       "open=true,powered=false,waterlogged=false]")
        y += hf
        Mtop = M
    top = y
    # front door (iron: a fake door) + a copper lamp beside it
    deur = _deur(Bw, M0, F, n, x0, z0, r)
    if VP.DECO and deur is not None:
        _gevel_deco(Bw, M0, Mtop, deur, top, r, straatw)
    # extras of the plan
    if extra is not None:
        if extra[0] == "erker" and nf >= 3:
            _erker(Bw, np.asarray(extra[1], float), M0, x0, z0, nx, nz, mat)
        elif extra[0] == "torentje":
            _torentje(W, extra[1], extra[2], top, r)
        elif extra[0] == "terras":
            terras = True
    if terras is None:
        terras = r.rand() < 0.25
    if terras:
        _terras(Bw, Mtop, top, r)
    else:
        _dak(Bw, Mtop, top, r, voor)
    # a rain pipe down one front corner (from the eaves to above the door height)
    if r.rand() < 0.5:
        rand, dirs = _rand(M0)
        for (dx, dz), m in dirs.items():
            if (dx * n[0] + dz * n[1]) > -0.5:
                continue
            c = np.argwhere(m & hoekm)
            if len(c):
                i, j = c[0]
                if Bw.leeg_op(i + dx, Y0 + 4, j + dz):
                    turbine = VP.DECO and (SOORT[0] == "steeg" or r.rand() < 0.15)
                    for yy in range(Y0 + 3, top):
                        if Bw.leeg_op(i + dx, yy, j + dz):
                            Bw.zet(i + dx, yy, j + dz, _deco(f"guhs:vw_regenpijpturbine[aan={VP.aan()}]") if turbine and yy == Y0 + 5
                                   else f"guhs:regenpijp[facing={TEGEN[DIRN[(dx, dz)]]}]")
                    if turbine and r.rand() < 0.5 and Bw.leeg_op(i + dx, Y0, j + dz):
                        Bw.zet(i + dx, Y0, j + dz, _deco(f"guhs:vw_regenton[aan={VP.aan()},facing={DIRN[(dz, -dx)]}]"))
            break
    return top


def _deur(Bw, M0, F, n, x0, z0, r):
    rand, dirs = _rand(M0)
    mid = (F[1] + F[2]) / 2
    beste, bd = None, 1e9
    for (dx, dz), m in dirs.items():
        if (dx * n[0] + dz * n[1]) > -0.5:
            continue
        for (i, j) in np.argwhere(m):
            d = math.hypot(x0 + i + 0.5 - mid[0], z0 + j + 0.5 - mid[1])
            if d < bd:
                beste, bd = (i, j, dx, dz), d
    if beste is None:
        return None
    i, j, dx, dz = beste
    fac = TEGEN[DIRN[(dx, dz)]]
    Bw.zet(i, Y0, j, f"minecraft:iron_door[facing={fac},half=lower,hinge=left,open=false,powered=false]")
    Bw.zet(i, Y0 + 1, j, f"minecraft:iron_door[facing={fac},half=upper,hinge=left,open=false,powered=false]")
    Bw.zet(i, Y0 + 2, j, "messing")
    for (ii, jj) in ((i + dz, j - dx), (i - dz, j + dx)):
        if 0 <= ii < M0.shape[0] and 0 <= jj < M0.shape[1] and M0[ii, jj]:
            Bw.zet(ii, Y0 + 2, jj, "lamp")
            break
    return beste


def _gevel_deco(Bw, M0, Mtop, deur, top, r, straatw):
    """[zone 7 kaart] small things at the front: house number, a cornice, a post pillar with its glass tube (Stationswijk),
    a steam boiler (workshops on wide streets)."""
    i, j, dx, dz = deur
    fac = DIRN[(dx, dz)]
    zij = [(i + dz, j - dx), (i - dz, j + dx)]
    if r.rand() < 0.30:
        a, c = zij[1]
        if Bw.leeg_op(a + dx, Y0 + 2, c + dz):
            Bw.zet(a + dx, Y0 + 2, c + dz, _deco(f"guhs:vw_huisnummer[aan={VP.aan()},cijfer={1 + r.randint(9)},facing={fac}]"))
    if r.rand() < 0.4:   # a cornice along the front at the eaves
        rand, dirs = _rand(Mtop)
        for (i2, j2) in np.argwhere(dirs.get((dx, dz), np.zeros(Mtop.shape, bool))):
            if Bw.leeg_op(i2 + dx, top - 1, j2 + dz):
                Bw.zet(i2 + dx, top - 1, j2 + dz, f"guhs:vw_kroonlijst[facing={fac}]")
    a, c = zij[0]
    if WIJK[0] == 2 and r.rand() < 0.22 and Bw.leeg_op(a + dx, Y0, c + dz):
        Bw.zet(a + dx, Y0, c + dz, _deco(f"guhs:vw_postzuil[aan={VP.aan()},facing={fac}]"))
        y = Y0 + 1
        while y < top - 1 and Bw.leeg_op(a + dx, y, c + dz):
            Bw.zet(a + dx, y, c + dz, f"guhs:vw_buizenpost[aan={VP.aan()},down=false,east=false,north=false,south=false,up=false,west=false]")
            y += 1
        Bw.zet(a + dx, y, c + dz, f"guhs:vw_buizenverdeler[facing={fac}]")
    elif WIJK[0] in (0, 3) and straatw >= 5 and r.rand() < 0.06 and Bw.leeg_op(a + dx, Y0, c + dz):
        Bw.zet(a + dx, Y0, c + dz, _deco(f"guhs:vw_gevelketel[aan={VP.aan()},facing={fac}]"))


def _erker(Bw, q, M0, x0, z0, nx, nz, mat):
    E = _raster(q, x0, z0, nx, nz) & ~M0
    if E.sum() < 2:
        return
    STATS["erker"] += 1
    rand, _ = _rand(E | M0)
    Bw.kol(E, Y0 + 4, Y0 + 4, plaat("steen", "top"))
    Bw.kol(E, Y0 + 5, Y0 + 10, "glas")
    Bw.kol(E & rand, Y0 + 5, Y0 + 5, "kkoper")
    Bw.kol(E & rand, Y0 + 8, Y0 + 8, "kkoper")
    Bw.kol(E, Y0 + 11, Y0 + 11, plaat("kkoper2", "bottom"))


def _torentje(W, c, rr, top, r):
    STATS["torentje"] += 1
    cx, cz = float(c[0]), float(c[1])
    rr = max(1.6, min(2.6, float(rr)))
    W.cilinder(cx, cz, rr - 0.6, Y0 + 4, Y0 + 4, b("steen"))
    W.cilinder(cx, cz, rr, Y0 + 5, top + 3, b(r.choice(["baksteen", "kkoper1", "baksteen_mokka"])))
    for yy in range(Y0 + 7, top + 2, 4):
        for a in range(4):
            t = a * math.pi / 2 + (yy % 8) * 0.4
            VB.zet(W, math.floor(cx + math.cos(t) * (rr - 0.2)), yy, math.floor(cz + math.sin(t) * (rr - 0.2)), "glas")
    import vmuur as VM
    VM.koepel(W, cx, cz, top + 4, rr + 0.5, r.choice(["ui", "spits", "ui"]), spits=r.rand() < 0.5)


def _dak(Bw, M, top, r, voor="south"):
    """Hipped roof that follows the footprint: stairs climb towards the inside, ridge of full blocks, chimneys."""
    D = ndimage.distance_transform_cdt(np.pad(M, 1), metric="chessboard")[1:-1, 1:-1]
    k = DAK[r.randint(len(DAK))]
    hmax = int(D.max())
    plat_top = hmax > 6
    DT = np.minimum(D, 6)
    for l in range(5):
        lm = M & (DT - 2 >= l)
        if lm.any():
            Bw.kol(lm, top + l, top + l, k)
    for (i, j) in np.argwhere(M):
        d = int(D[i, j])
        dt = min(d, 6)
        # the stair on this cell's own level faces the higher neighbour
        beste, bv = None, d
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            ii, jj = i + dx, j + dz
            if 0 <= ii < M.shape[0] and 0 <= jj < M.shape[1] and D[ii, jj] > bv:
                beste, bv = (dx, dz), D[ii, jj]
        y = top + dt - 1
        if beste is not None and d <= 6:
            Bw.zet(i, y, j, trap(k, DIRN[beste]))
        elif plat_top and d > 6:
            Bw.zet(i, y, j, plaat(k, "bottom") if (i + j) % 7 else b(k))
        else:
            Bw.zet(i, y, j, b(k))
            if d >= 2:
                _nok(Bw, i, y + 1, j, r, voor)
    # chimneys
    cel = np.argwhere(M & (D >= 2))
    for _ in range(min(len(cel), 1 + int(r.rand() < 0.6))):
        i, j = cel[r.randint(len(cel))]
        dt = min(int(D[i, j]), 6)
        hh = top + dt + 2 + r.randint(3)
        for yy in range(top, hh):
            Bw.zet(i, yy, j, "baksteen")
        if VP.DECO and r.rand() < 0.4:
            Bw.zet(i, hh, j, _deco(f"guhs:vw_schoorsteenkap[aan={VP.aan()}]"))
            continue
        Bw.zet(i, hh, j, plaat("steen", "bottom"))
        if r.rand() < 0.6:
            Bw.zet(i, hh + 1, j, "schoorsteenpot")


def _een(shape, i, j):
    m = np.zeros(shape, bool)
    m[i, j] = True
    return m


def _terras(Bw, M, top, r):
    """Flat roof terrace: parapet + railing, and a mix of water tank, pigeon loft, little greenhouse, planters, vents."""
    STATS["terras"] += 1
    rand, _ = _rand(M)
    Bw.kol(M, top, top, plaat("glad", "bottom") if r.rand() < 0.5 else "hout")
    Bw.kol(rand, top, top, "baksteen")
    Bw.kol(rand, top + 1, top + 1, "minecraft:dark_oak_fence")
    binnen = M & ~rand
    cel = [tuple(c) for c in np.argwhere(binnen)]
    if not cel:
        return
    r.shuffle(cel)
    bezet = set()

    def vrij(i, j, w=1):
        for a in range(-w, w + 1):
            for c in range(-w, w + 1):
                if (i + a, j + c) in bezet or not (0 <= i + a < M.shape[0] and 0 <= j + c < M.shape[1]) or not binnen[i + a, j + c]:
                    return False
        return True

    def neem(i, j, w=1):
        for a in range(-w, w + 1):
            for c in range(-w, w + 1):
                bezet.add((i + a, j + c))
    _keus = [["tank", "duif", "bak", "vent"], ["kas", "bak", "bak", "fluit"], ["tank", "bak", "vent", "fluit"],
             ["duif", "kas", "vent"], ["bak", "bak", "tank"]]
    dingen = list(_keus[r.randint(len(_keus))])
    if VP.DECO:
        if WIJK[0] == 1:
            dingen += ["zon", "zon"] if r.rand() < 0.5 else ["zon"]
        elif WIJK[0] in (0, 3) and r.rand() < 0.5:
            dingen += ["propeller"]
        elif r.rand() < 0.15:
            dingen += ["ventilator"]
    for ding in dingen:
        for (i, j) in cel:
            if not vrij(i, j, 1):
                continue
            neem(i, j, 1)
            y = top + 1
            if ding == "tank":
                for (a, c) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
                    Bw.zet(i + a, y, j + c, "minecraft:dark_oak_fence")
                for a in (-1, 0, 1):
                    for c in (-1, 0, 1):
                        for yy in (y + 1, y + 2, y + 3):
                            Bw.zet(i + a, yy, j + c, "watertank" if abs(a) + abs(c) < 2 else "kkoper3")
                Bw.zet(i, y + 4, j, plaat("kkoper3", "bottom"))
            elif ding == "duif":
                for a in (-1, 0, 1):
                    for c in (-1, 0, 1):
                        Bw.zet(i + a, y, j + c, "hout")
                        Bw.zet(i + a, y + 1, j + c, "hout" if (a, c) != (0, 1) else "minecraft:air")
                        Bw.zet(i + a, y + 2, j + c, plaat("kkoper2", "bottom"))
                Bw.zet(i, y + 1, j + 1, "minecraft:dark_oak_fence")
            elif ding == "kas":
                for a in (-1, 0, 1):
                    for c in (-1, 0, 1):
                        Bw.zet(i + a, y, j + c, "kasglas" if (a, c) != (0, 0) else "minecraft:moss_block")
                        Bw.zet(i + a, y + 1, j + c, "kasglas")
                Bw.zet(i, y + 2, j, "minecraft:waxed_copper_grate")
            elif ding == "bak":
                for a in (-1, 0, 1):
                    Bw.zet(i + a, y, j, "minecraft:dirt" if a == 0 else "hout")
                Bw.zet(i, y + 1, j, r.choice(["minecraft:flowering_azalea", "minecraft:pink_tulip", "minecraft:azalea",
                                              "minecraft:allium"]))
            elif ding == "vent":
                Bw.zet(i, y, j, "rooster")
                Bw.zet(i, y + 1, j, "ventkap")
            elif ding == "zon":
                Bw.zet(i, y, j, _deco(f"guhs:vw_zonnebloempaneel[aan={VP.aan()}]"))
            elif ding == "propeller":
                Bw.zet(i, y, j, _deco(f"guhs:vw_propellerbloem[aan={VP.aan()},facing=west]"))
            elif ding == "ventilator":
                Bw.zet(i, y, j, _deco(f"guhs:vw_dakventilator[aan={VP.aan()}]"))
            elif ding == "fluit":
                Bw.zet(i, y, j, "kkoper")
                Bw.zet(i, y + 1, j, staaf("y"))
                Bw.zet(i, y + 2, j, "minecraft:bell[attachment=floor,facing=north,powered=false]")
            break
