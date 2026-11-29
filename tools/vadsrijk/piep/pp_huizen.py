"""Het Piep Paradijs: the houses and quarters (drawn into pp_vol.Vol; shapes from the approved renders, made walkable)."""
import math

import numpy as np

import pp_indeling as I
import pp_plan as PP
from pp_vol import rng

M, G = "minecraft:", "guhs:"
FACE = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}
TEGEN = {"east": "west", "west": "east", "north": "south", "south": "north"}
BLAD_KERS = M + "cherry_leaves"
BLAD_BLOESEM = G + "guhbloesem_leaves"
BLAD_AZ = M + "flowering_azalea_leaves"
BLAD_AZ0 = M + "azalea_leaves"
BLAD_EIK = M + "oak_leaves"
LAMP = [G + "lampion_roze[hanging=true]", G + "lampion_geel[hanging=true]", G + "lampion_mint[hanging=true]"]
DEURKL = ["roze", "blauw", "geel", "groen", "paars", "oranje"]
LUCHT = M + "air"
WATER = M + "water[level=0]"


def pl(k):
    return G + "pleister_" + k


def pb(k):
    return G + "pastelbaksteen_" + k


def plaat(blok, typ="bottom"):
    if blok.startswith(G):
        return f"{blok}_plaat[type={typ},waterlogged=false]"
    return f"{blok}[type={typ},waterlogged=false]"


def trap(blok, facing, half="bottom", shape="straight"):
    n = blok + "_trap" if blok.startswith(G) else blok
    return f"{n}[facing={facing},half={half},shape={shape},waterlogged=false]"


def richting(h):
    return round(math.cos(h["ang"])), round(math.sin(h["ang"]))


def muisdeur(V, x, y, z, nx, nz, kleur):
    """The round mouse door (a real two-high door in the middle cell); nx, nz = outwards."""
    f = TEGEN[FACE[(nx, nz)]]
    for half, dy in (("lower", 0), ("upper", 1)):
        V.zet(x, y + dy, z, f"{G}pp_{kleur}_muizen_deur[facing={f},half={half},hinge=left,open=false,powered=false]")


def portaal(V, x, z, N, nx, nz, dist, inn, kleur, blok, vloer=None, hoog=4):
    """A round-topped little porch with a round door at distance dist; the corridor runs inwards to distance inn."""
    tx, tz = -nz, nx
    for d in range(inn, dist + 1):
        for u in range(-2, 3):
            for v in range(-1, hoog):
                if abs(u) == 2 and v == hoog - 1:
                    continue
                st = (vloer or pb("vanille")) if v == -1 else blok
                px, pz = x + nx * d + tx * u, z + nz * d + tz * u
                if u == 0 and 0 <= v <= 1:
                    st = LUCHT
                elif d < dist and v >= 0 and V.get(px, N + v, pz) == "minecraft:air" and d <= inn:
                    continue
                V.zet(px, N + v, pz, st)
    muisdeur(V, x + nx * dist, N, z + nz * dist, nx, nz, kleur)
    # nothing of the plan in the doorway
    for d in (1, 2):
        for u in (-1, 0, 1):
            for v in (0, 1, 2):
                px, pz = x + nx * (dist + d) + tx * u, z + nz * (dist + d) + tz * u
                if V.get(px, N + v, pz) not in ("terrein", "minecraft:air"):
                    V.zet(px, N + v, pz, LUCHT)
    V.vrijmaak(x + nx * (dist + 1), z + nz * (dist + 1), 2.2)


def raam(V, x, z, y, dx, dz, rmax, bak=True):
    """A round window on the outside of a wall: scans from outside to the wall along the direction."""
    for d in range(rmax, 0, -1):
        if not V.leeg(x + dx * d, y, z + dz * d) and V.get(x + dx * d, y, z + dz * d) != "terrein":
            V.zet(x + dx * (d + 1), y, z + dz * (d + 1), f"{G}pp_rondraam[bak={'true' if bak else 'false'},facing={FACE[(dx, dz)]}]")
            return True
    return False


def bloempot(V, x, y, z, seed=0):
    r = rng(x, z, seed)
    V.zet(x, y, z, M + ["potted_pink_tulip", "potted_allium", "potted_cornflower", "potted_azure_bluet", "potted_oxeye_daisy",
                        "potted_lily_of_the_valley"][r.randint(6)], keep=True)


def lantaarnpaal(V, x, z, y=None, h=3, lamp=None):
    y = PP.grond(x, z) if y is None else y
    if not V.leeg(x, y, z):
        return
    for i in range(h):
        V.zet(x, y + i, z, M + "cherry_fence")
    V.zet(x, y + h, z, lamp or (G + "park_lantaarn"))


def bankje(V, x, z, y, facing):
    """Three cherry stairs as a bench (facing = the back's side); along the other axis."""
    dx, dz = (0, 1) if facing in ("east", "west") else (1, 0)
    for u in (-1, 0, 1):
        V.zet(x + dx * u, y, z + dz * u, trap(M + "cherry_stairs", facing), keep=True)


def bloemen_om(V, x, z, r0, r1, n, seed, soorten=None):
    R = rng(x, z, seed)
    soorten = soorten or BLOEMEN
    for _ in range(n):
        a, d = R.rand() * 6.283, R.uniform(r0, r1)
        bx, bz = int(round(x + math.cos(a) * d)), int(round(z + math.sin(a) * d))
        i, k = bx - PP.X0, bz - PP.Z0
        if V.D["pad2"][i, k] >= 0 or V.D["wl"][i, k] >= 0:
            continue
        y = PP.grond(bx, bz)
        if V.get(bx, y - 1, bz) == "terrein":
            V.zet(bx, y, bz, soorten[R.randint(len(soorten))], keep=True)


BLOEMEN = [M + "pink_tulip", M + "allium", M + "cornflower", M + "oxeye_daisy", M + "azure_bluet", M + "lily_of_the_valley",
           M + "white_tulip", G + "roze_guhbloem", G + "zingbloemetje_roze", G + "zingbloemetje_blauw", G + "zingbloemetje_geel"]


def waslijn(V, x, y, z, lang, as_="x", h=2):
    """A washing line (vw_waslijn pieces between two cherry posts)."""
    dx, dz = (1, 0) if as_ == "x" else (0, 1)
    for e in (0, lang):
        for i in range(h + 1):
            V.zet(x + dx * e, y + i, z + dz * e, M + "cherry_fence")
    for t in range(1, lang):
        V.zet(x + dx * t, y + h, z + dz * t, f"{G}vw_waslijn[axis={as_}]", keep=True)


# =============================================================================================================== mice
def theepot(V, naam, seed):
    """Teapot house: a round pot with lid and knob, spout (a little chimney) and handle, a round door you can walk through."""
    h = I.HUIZEN[naam]
    x, z = I.P(h["dx"], h["dz"])
    N, r, (nx, nz) = PP.niveau(naam), h["r"], richting(h)
    tx, tz = -nz, nx
    lijf, stip = pl(h["kleur"]), pl("wolkje")
    R = rng(x, z, seed)
    V.vrijmaak(x, z, r + 4)
    cy, ry = N + r * 0.5, r * 0.84
    stippen = [(R.rand() * 6.283, R.uniform(-0.2, 0.75)) for _ in range(9)]

    def kl(dx, dy, dz):
        a, e = math.atan2(dz, dx), dy / ry
        for sa, se in stippen:
            da = abs((a - sa + math.pi) % (2 * math.pi) - math.pi)
            if math.hypot(da * r * 0.8, (e - se) * ry) < 1.15:
                return stip
        return lijf
    V.cil(x, z, r * 0.86, N - 2, N - 1, pl("vanille"))
    V.bol((x, cy, z), r + 0.5, kl, ry=ry + 0.15, ymin=N)
    band = math.floor(cy)
    V.cil(x, z, r + 0.75, band, band, pl("vanille"), hol=1.2)
    # lid + knob
    ytop = math.floor(cy + ry)
    V.bol((x, ytop - 1, z), r * 0.66, pl("vanille"), ry=2.4, ymin=ytop - 1)
    V.cil(x, z, r * 0.72, ytop - 2, ytop - 2, pl("vanille"), hol=1.6)
    V.bol((x, ytop + 2, z), 1.2, lijf, ry=1.2)
    # inside
    V.bol((x, cy, z), r - 1.2, LUCHT, ry=ry - 1.3, ymin=N)
    V.cil(x, z, r - 0.6, N - 1, N - 1, lambda dx, y, dz: pb("perzik") if (dx + dz) % 2 else pb("vanille"))
    V.cil(x, z, r * 0.66, ytop - 2, ytop - 2, LUCHT, hol=None)
    V.cil(x, z, r * 0.45, ytop - 1, ytop - 1, pl("vanille"))
    # spout (to one side) and handle (to the other)
    sx, sz = tx, tz
    p = [(x + sx * (r - 0.5), cy - 1.2, z + sz * (r - 0.5)), (x + sx * (r + 2), cy + 0.4, z + sz * (r + 2)),
         (x + sx * (r + 3.4), cy + 2.8, z + sz * (r + 3.4)), (x + sx * (r + 4.2), cy + 3.6, z + sz * (r + 4.2))]
    V.buis(p, [1.5, 1.1, 0.8, 0.8], lijf)
    V.zet(x + sx * (r + 4), cy + 4.6, z + sz * (r + 4), LUCHT)
    b = [(x - sx * (r - 0.5), cy + 2.2, z - sz * (r - 0.5)), (x - sx * (r + 2.4), cy + 2.0, z - sz * (r + 2.4)),
         (x - sx * (r + 2.8), cy - 0.4, z - sz * (r + 2.8)), (x - sx * (r + 1.2), cy - 2.0, z - sz * (r + 1.2)),
         (x - sx * (r - 0.8), cy - 2.0, z - sz * (r - 0.8))]
    V.buis(b, [0.6] * 5, lijf)
    portaal(V, x, z, N, nx, nz, r, r - 3, DEURKL[seed % 6], pl("vanille"))
    for dx, dz in ((tx, tz), (-tx, -tz), (-nx, -nz)):
        pass
    raam(V, x, z, math.floor(cy) + 1, -nx, -nz, r + 2)
    for u in (-2, 2):
        # front windows left and right of the porch, on the slope above it
        raam(V, x + tx * u * 2, z + tz * u * 2, math.floor(cy) + 1, nx, nz, r + 2, bak=False)
    # furniture
    V.zet(x - nx * 2, N, z - nz * 2, G + "theetafel[gedekt=true]")
    V.zet(x - nx * 2 + tx, N, z - nz * 2 + tz, f"{G}paddenstoelkrukje[facing={FACE[(-tx, -tz)]}]")
    V.zet(x - nx * 2 - tx, N, z - nz * 2 - tz, f"{G}paddenstoelkrukje[facing={FACE[(tx, tz)]}]")
    if r >= 6:
        V.zet(x + tx * 3, N, z + tz * 3, G + "pluiskussen")
        V.zet(x - tx * 3, N, z - tz * 3, f"{G}huisje_bedje[facing={FACE[(tx, tz)]}]")
    V.zet(x, ytop - 2, z, LAMP[seed % 3])
    # outside: flower pots beside the door, steam is particles of the client
    for u in (-2, 2):
        bloempot(V, x + nx * (r + 1) + tx * u, N, z + nz * (r + 1) + tz * u, seed)
    bloemen_om(V, x, z, r + 1.5, r + 4, 16, seed)


def kopje(V, x, z, N, r, kleur, nx, nz, seed, deur=True, terras=True):
    """An upside-down teacup: a saucer, tapering walls, a little roof terrace on its foot, an ear on the side."""
    tx, tz = -nz, nx
    V.vrijmaak(x, z, r + 3.5)
    H = int(r * 1.5) + 1
    V.cil(x, z, r + 2.4, N - 1, N - 1, pl("wolkje"))
    V.cil(x, z, r + 2.4, N - 1, N - 1, pl(kleur), hol=0.9)
    for i in range(H):
        rr = r + 0.4 - (i / H) * r * 0.32
        V.cil(x, z, rr, N + i, N + i, pl(kleur if i not in (1, H - 2) else "vanille"))
        if i < H - 1:
            V.cil(x, z, rr - 1.1, N + i, N + i, LUCHT)
    rt = r * 0.72
    V.cil(x, z, rt, N + H, N + H, pl(kleur))
    V.cil(x, z, rt, N + H + 1, N + H + 1, plaat(pl("vanille")), hol=1.1)
    if terras:
        for i in (1, 2):
            V.zet(x, N + H + i, z, M + "cherry_fence")
        V.bol((x, N + H + 3, z), 2.4, M + ("pink_wool" if seed % 2 else "white_wool"), ry=0.8, ymin=N + H + 3)
        V.zet(x, N + H + 4, z, M + ("white_wool" if seed % 2 else "pink_wool"))
    c = (x + tx * (r + 0.2), z + tz * (r + 0.2))
    pts = [(c[0], N + H * 0.72, c[1]), (c[0] + tx * 2.2, N + H * 0.62, c[1] + tz * 2.2), (c[0] + tx * 2.2, N + H * 0.24, c[1] + tz * 2.2),
           (c[0], N + 1.2, c[1])]
    V.buis(pts, [0.5] * 4, pl(kleur))
    if deur:
        portaal(V, x, z, N, nx, nz, r, r - 2, DEURKL[(seed + 2) % 6], pl("vanille"))
    raam(V, x, z, N + 3, -nx, -nz, r + 2)
    raam(V, x, z, N + 3, -tx, -tz, r + 2)
    V.cil(x, z, r - 0.7, N - 1, N - 1, pb("wolkje"))
    V.zet(x - nx, N, z - nz, G + "theetafel[gedekt=false]")
    V.zet(x - nx + tx, N, z - nz + tz, G + "pluiskussen")
    V.zet(x, N + H - 1, z, LAMP[(seed + 1) % 3])
    bloempot(V, x + nx * (r + 1) + tx * 2, N, z + nz * (r + 1) + tz * 2, seed + 3)
    bloempot(V, x + nx * (r + 1) - tx * 2, N, z + nz * (r + 1) - tz * 2, seed + 4)


def wortelhol(V, naam, seed):
    """A mouse hole: a round (decorative) door in a grassy bump under a blossom tree with big roots."""
    h = I.HUIZEN[naam]
    x, z = I.P(h["dx"], h["dz"])
    N, (nx, nz) = PP.niveau(naam), richting(h)
    tx, tz = -nz, nx
    R = rng(x, z, seed)
    cx, cz = x - nx * 2, z - nz * 2
    V.bol((cx, N - 1, cz), 5.4, M + "dirt", ry=4.8, ymin=N, keep=True)
    V.bol((cx, N - 1, cz), 5.6, M + "grass_block[snowy=false]", ry=5.0, hol=0.9, ymin=N, keep=False)
    V.vrijmaak(x + nx * 4, z + nz * 4, 1.6)
    # a flat front at distance 2, planks round the door
    for u in range(-3, 4):
        for v in range(0, 5):
            rnd = math.hypot(u, v - 1)
            px, pz = x + nx * 2 + tx * u, z + nz * 2 + tz * u
            for d in (3, 4):
                V.zet(x + nx * d + tx * u, N + v, z + nz * d + tz * u, LUCHT)
            if rnd <= 3.4:
                if rnd <= 1.5:
                    st = M + "spruce_planks"
                elif rnd <= 2.3:
                    st = M + "stripped_oak_wood[axis=y]"
                else:
                    st = M + ("dirt" if v < 3 and abs(u) < 3 else "grass_block[snowy=false]")
                V.zet(px, N + v, pz, st)
                for d in (1, 0):
                    if V.leeg(x + nx * d + tx * u, N + v, z + nz * d + tz * u):
                        V.zet(x + nx * d + tx * u, N + v, z + nz * d + tz * u, M + "grass_block[snowy=false]")
    V.zet(x + nx * 3, N, z + nz * 3, f"{G}pp_muizendeurtje[facing={FACE[(nx, nz)]},kleur={R.randint(6)}]")
    V.zet(x + nx * 3 + tx * 2, N + 1, z + nz * 3 + tz * 2, f"{G}pp_rondraam[bak=true,facing={FACE[(nx, nz)]}]") if R.rand() < 0.7 else None
    # lamp post, letter box, flowers
    V.zet(x + nx * 4 + tx * 3, N, z + nz * 4 + tz * 3, M + "cherry_fence")
    V.zet(x + nx * 4 + tx * 3, N + 1, z + nz * 4 + tz * 3, G + "lampion_geel[hanging=false]")
    bloempot(V, x + nx * 3 - tx * 2, N, z + nz * 3 - tz * 2, seed)
    bloemen_om(V, x + nx * 3, z + nz * 3, 2.5, 6, 14, seed)
    # the tree on top with roots
    bx, bz = cx - nx, cz - nz
    yb = N + 3
    kers = seed % 3 != 1
    stam = M + "cherry_log[axis=y]" if kers else G + "guhbloesem_log[axis=y]"
    for i in range(6):
        V.zet(bx, yb + i, bz, stam)
    for k in range(5):
        a = k * 2 * math.pi / 5 + R.rand()
        if math.cos(a) * nx + math.sin(a) * nz > 0.75:
            continue
        V.buis([(bx, yb + 1, bz), (bx + math.cos(a) * 3, yb - 0.4, bz + math.sin(a) * 3), (bx + math.cos(a) * 5, yb - 3.2, bz + math.sin(a) * 5)],
               [0.6, 0.45, 0.4], M + "cherry_wood[axis=y]")
    V.bol((bx, yb + 7, bz), 4.0, BLAD_KERS if kers else BLAD_BLOESEM, ry=3.0, keep=True)
    for k in range(3):
        a = R.rand() * 6.28
        V.bol((bx + math.cos(a) * 2.6, yb + 6 + R.rand() * 2, bz + math.sin(a) * 2.6), 2.4, BLAD_KERS if kers else BLAD_BLOESEM, ry=1.9, keep=True)


def muisjesmolen(V):
    """De Muisjesmolen (cheese dairy): round tower, cap with turning sails (one molenwieken), water wheel in the Paradijsbeek,
    cheeses outside; inside the cheese vat."""
    h = I.HUIZEN["molen"]
    x, z = I.P(h["dx"], h["dz"])
    N, (nx, nz) = PP.niveau("molen"), richting(h)
    V.vrijmaak(x, z, 15)
    r = 5.6
    V.cil(x, z, r + 0.9, N - 5, N - 1, pb("muisgrijs"))
    for i in range(16):
        rr = r - i * 0.13
        V.cil(x, z, rr, N + i, N + i, pb("vanille") if i < 5 else pl("vanille"))
        V.cil(x, z, rr - 1.2, N + i, N + i, LUCHT)
    for i in (2, 10):
        V.cil(x, z, r + 0.1 - i * 0.13, N + i, N + i, pb("roze"), hol=1.0)
    # the gallery
    V.cil(x, z, r + 1.9, N + 5, N + 5, plaat(M + "cherry_slab", "top"), hol=2.4)
    for a in np.arange(0, 2 * math.pi, 0.02):
        V.zet(round(x + math.cos(a) * (r + 1.6)), N + 6, round(z + math.sin(a) * (r + 1.6)), M + "cherry_fence")
    # floor + a first floor inside
    V.cil(x, z, r - 0.8, N - 1, N - 1, lambda dx, y, dz: pb("boter") if (dx + dz) % 2 else pb("vanille"))
    V.cil(x, z, r - 1.6, N + 5, N + 5, M + "cherry_planks", hol=None)
    # the cap
    for i in range(8):
        rr = r + 0.9 - i * 0.8
        V.cil(x, z, rr, N + 16 + i, N + 16 + i, G + "dakpan_roze")
        if i < 6:
            V.cil(x, z, rr - 1.3, N + 16 + i, N + 16 + i, LUCHT)
    V.cil(x, z, r - 2.2, N + 15, N + 15, M + "cherry_planks")
    V.zet(x, N + 24, z, M + "lightning_rod[facing=up,powered=false,waterlogged=false]")
    # sails: facing the square (north), clear of the gallery
    for d in range(3, 8):
        V.zet(x, N + 17, z - d, M + "stripped_spruce_log[axis=z]")
    V.zet(x, N + 17, z - 8, G + "molenwieken[draait=true,facing=north]")
    # round windows
    for yy, rr in ((N + 8, 6), (N + 12, 6)):
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            raam(V, x, z, yy, dx, dz, rr + 2, bak=yy == N + 8)
    portaal(V, x, z, N, nx, nz, 6, 4, "geel", pb("vanille"))
    # the water wheel: plane along the brook (east-west), axle from the tower's south wall, in a widened pool of the brook
    wz = z + 9
    for dx in range(-6, 7):
        for dz in range(7, 13):
            xx, zz = x + dx, z + dz
            i, k = xx - PP.X0, zz - PP.Z0
            if abs(dx) <= 5:
                for yy in range(59, 63):
                    V.zet(xx, yy, zz, WATER)
                for yy in range(63, 70):
                    if V.get(xx, yy, zz) == "terrein" or not V.leeg(xx, yy, zz):
                        V.zet(xx, yy, zz, LUCHT)
                V.zet(xx, 58, zz, M + "gravel")
            elif V.D["wl"][i, k] < 0:
                for yy in range(58, 63):
                    V.zet(xx, yy, zz, pb("muisgrijs"))
    for dx in range(-6, 7):                                  # the pool's stone rim on the mill's side
        for yy in range(58, 64):
            V.zet(x + dx, yy, z + 6, pb("muisgrijs"))
        V.zet(x + dx, 63, z + 6, plaat(pb("muisgrijs")) if abs(dx) > 5 else pb("muisgrijs"))
    hy = 65
    for t in np.arange(0, 2 * math.pi, 0.03):
        for zz in (wz, wz + 2):
            V.zet(round(x + math.cos(t) * 4.5), round(hy + math.sin(t) * 4.5), zz, M + "stripped_spruce_log[axis=z]")
    for k in range(12):
        a = k * math.pi / 6
        for t in np.arange(0.8, 4.9, 0.4):
            V.zet(round(x + math.cos(a) * t), round(hy + math.sin(a) * t), wz + 1, M + ("spruce_planks" if t > 3 else "stripped_spruce_wood[axis=y]"))
    for zz in range(z + 5, wz + 4):
        V.zet(x, hy, zz, M + "stripped_spruce_log[axis=z]")
    for yy in range(58, hy):
        V.zet(x, yy, wz + 3, M + "stripped_spruce_log[axis=y]")
    # inside: the cheese vat, cheeses, shelves
    V.zet(x, N, z + 2, M + "cauldron")
    for dx in (-1, 0, 1):
        for dz in (2, 3):
            V.zet(x + dx, N, z + dz, pb("wolkje"))
    V.zet(x, N, z + 2, G + "borrelende_kaassaus")
    V.zet(x - 3, N, z + 1, G + "gatenkaas")
    V.zet(x - 3, N, z, G + "belegen_kaas_stenen")
    V.zet(x - 3, N + 1, z + 1, G + "gatenkaas")
    V.zet(x + 3, N, z + 1, G + "belegen_kaas_stenen")
    V.zet(x + 3, N, z, M + "barrel[facing=up,open=false]")
    V.zet(x, N + 4, z, LAMP[1])
    V.zet(x - 2, N + 4, z - 2, LAMP[0])
    # outside by the door: stacked cheeses + a little cheese cart
    for u, v, w in ((3, 8, 0), (4, 8, 0), (3, 9, 0), (4, 9, 0), (3, 8, 1)):
        V.zet(x + u, N + w, z - v, G + ("gatenkaas" if (u + v + w) % 2 else "belegen_kaas_stenen"))
    for dx in (-9, -8, -7):
        for dz in (-10, -9):
            V.zet(x + dx, N, z + dz, plaat(M + "spruce_slab", "top"))
            if dx < -7:
                V.zet(x + dx, N + 1, z + dz, G + "gatenkaas")
    V.zet(x - 6, N, z - 9, M + "spruce_fence")
    lantaarnpaal(V, x + 3, z - 11, N, 3)


def raadhuisje(V):
    """Het Piep-raadhuisje: pink plaster, stepped gable with a clock, BIG grey mouse ears, steps with half treads, a real hall."""
    h = I.HUIZEN["raadhuisje"]
    x, z = I.P(h["dx"], h["dz"])
    F = PP.niveau("raadhuisje")                # the pad
    y = F + 1                                  # the hall's floor is one higher (two half steps)
    V.vrijmaak(x, z, 16)
    x0, x1, z0, z1 = x - 7, x + 7, z - 5, z + 5
    V.fill(x0 - 1, F - 2, z0 - 1, x1 + 1, F - 1, z1 + 1, pb("muisgrijs"))
    V.fill(x0, F, z0, x1, F, z1, pb("muisgrijs"))
    V.fill(x0, y, z0, x1, y + 8, z1, pl("roze"))
    V.fill(x0 + 1, y, z0 + 1, x1 - 1, y + 8, z1 - 1, LUCHT)
    for xx in range(x0 + 1, x1):
        for zz in range(z0 + 1, z1):
            V.zet(xx, F, zz, pb("roze") if (xx + zz) % 2 else pb("wolkje"))
    for xx in (x0, x1):
        for zz in (z0, z1):
            V.fill(xx, y, zz, xx, y + 8, zz, pl("vanille"))
    V.fill(x0, y + 4, z0, x1, y + 4, z1, pl("vanille"))
    V.fill(x0 + 1, y + 4, z0 + 1, x1 - 1, y + 4, z1 - 1, LUCHT)
    # the roof: pink tiles, ridge east-west
    for i in range(7):
        for xx in range(x0 - 1, x1 + 2):
            V.zet(xx, y + 8 + i, z0 - 1 + i, trap(G + "dakpan_roze", "south"))
            V.zet(xx, y + 8 + i, z1 + 1 - i, trap(G + "dakpan_roze", "north"))
            if i:
                V.zet(xx, y + 7 + i, z0 - 1 + i, G + "dakpan_roze")
                V.zet(xx, y + 7 + i, z1 + 1 - i, G + "dakpan_roze")
    V.fill(x0 - 1, y + 14, z, x1 + 1, y + 14, z, G + "dakpan_roze")
    V.fill(x0 - 1, y + 15, z, x1 + 1, y + 15, z, plaat(G + "dakpan_roze"))
    for i in range(6):
        for xx in (x0, x1):
            V.fill(xx, y + 8 + i, z0 + i + 1, xx, y + 8 + i, z1 - i - 1, pl("roze"))
    V.fill(x0 + 1, y + 8, z0 + 1, x1 - 1, y + 8, z1 - 1, M + "cherry_planks")        # ceiling
    # the front gable (south) with the clock
    for i in range(4):
        V.fill(x - 5 + i, y + 8 + i * 2, z1 + 1, x + 5 - i, y + 9 + i * 2, z1 + 1, pl("vanille" if i % 2 else "roze"))
        for s in (-1, 1):
            V.zet(x + s * (5 - i), y + 10 + i * 2, z1 + 1, plaat(pl("vanille")))
    V.fill(x - 5, y + 7, z1 + 1, x + 5, y + 7, z1 + 1, plaat(pl("vanille"), "top"))
    kx, ky, kz = x, y + 11, z1 + 2
    for u in range(-2, 3):
        for v in range(-2, 3):
            if u * u + v * v <= 5:
                V.zet(kx + u, ky + v, z1 + 1, pl("boter") if u * u + v * v > 2 else pl("wolkje"))
    V.zet(kx, ky, kz, G + "vw_vadsklok[aan=true,facing=south,maat=3]")
    # the BIG grey mouse ears on the ridge
    for dx in (-5, 5):
        for u in range(-4, 5):
            for v in range(-4, 5):
                d = math.hypot(u, v)
                if d <= 4.2:
                    for q in (0, 1):
                        V.zet(x + dx + u, y + 18 + v, z + q, pl("muisgrijs"))
                if d <= 2.5:
                    V.zet(x + dx + u, y + 18 + v, z + 1, pl("framboos"))
                    V.zet(x + dx + u, y + 18 + v, z, pl("muisgrijs"))
    # windows
    glas = M + "pink_stained_glass"
    for xx in (x0 + 2, x0 + 4, x1 - 4, x1 - 2):
        V.fill(xx, y + 1, z1, xx, y + 2, z1, glas)
        V.fill(xx, y + 5, z1, xx, y + 6, z1, glas)
        V.zet(xx, y + 3, z1, trap(pl("vanille"), "south", "top"))
        V.fill(xx, y + 1, z0, xx, y + 2, z0, glas)
        V.fill(xx, y + 5, z0, xx, y + 6, z0, glas)
    for xx in (x0 + 2, x1 - 2):
        V.zet(xx, y, z1 + 1, G + "seizoensbloembak[seizoen=lente]")
    for zz in (z0 + 2, z1 - 2):
        for xx in (x0, x1):
            V.fill(xx, y + 1, zz, xx, y + 2, zz, glas)
            V.fill(xx, y + 5, zz, xx, y + 6, zz, glas)
    # the double door + the steps (half treads)
    for s, hinge in ((-1, "left"), (0, "right")):
        V.fill(x + s, y, z1, x + s, y + 1, z1, LUCHT)
        for half, dy in (("lower", 0), ("upper", 1)):
            V.zet(x + s, y + dy, z1, f"{M}cherry_door[facing=north,half={half},hinge={'right' if s == -1 else 'left'},open=false,powered=false]")
    for s in (-2, 1):
        V.fill(x + s, y, z1, x + s, y + 2, z1, pl("vanille"))
    V.fill(x - 1, y + 2, z1, x, y + 2, z1, pl("vanille"))
    V.fill(x - 4, F, z1 + 1, x + 3, F, z1 + 2, pb("vanille"))
    for xx in range(x - 4, x + 4):
        V.zet(xx, F, z1 + 3, plaat(pb("vanille")))
        V.zet(xx, F - 1, z1 + 3, pb("vanille"))
    for zz in (z1 + 1, z1 + 2):
        V.zet(x - 5, F, zz, plaat(pb("vanille")))
        V.zet(x + 4, F, zz, plaat(pb("vanille")))
    # balcony + flags
    V.fill(x - 3, y + 4, z1 + 1, x + 2, y + 4, z1 + 2, plaat(M + "cherry_slab", "top"))
    for xx in range(x - 3, x + 3):
        V.zet(xx, y + 5, z1 + 2, M + "cherry_fence")
    for xx in (x - 3, x + 2):
        V.zet(xx, y + 5, z1 + 1, M + "cherry_fence")
    for xx in range(x0, x - 4):
        V.zet(xx, y + 4, z1 + 1, G + "vlaggetjes[axis=x]", keep=True)
    for xx in range(x + 4, x1 + 1):
        V.zet(xx, y + 4, z1 + 1, G + "vlaggetjes[axis=x]", keep=True)
    # flag pole with a cheese flag
    fx = x1 + 3
    for i in range(11):
        V.zet(fx, F + i, z1 + 2, M + "cherry_fence")
    for i in range(3):
        for j in range(2):
            V.zet(fx + 1 + i, F + 8 + j, z1 + 2, M + ("yellow_wool" if (i, j) != (1, 1) else "orange_wool"))
    lantaarnpaal(V, x - 6, z1 + 4, F, 3)
    lantaarnpaal(V, x + 5, z1 + 4, F, 3)
    # the hall: desk, carpet, benches, cheese portrait shelf
    for zz in range(z0 + 2, z1):
        V.zet(x - 1, y, zz, M + "pink_carpet")
        V.zet(x, y, zz, M + "pink_carpet")
    for dx in (-2, -1, 0, 1):
        V.zet(x + dx, y, z0 + 3, M + "cherry_slab[type=top,waterlogged=false]")
    V.zet(x - 2, y + 1, z0 + 3, G + "gouden_kaasje[facing=south]")
    V.zet(x + 1, y + 1, z0 + 3, M + "potted_pink_tulip")
    for s in (-5, 4):
        for zz in range(z0 + 3, z1 - 1, 2):
            V.zet(x + s, y, zz, trap(M + "cherry_stairs", "west" if s < 0 else "east"))
    for dx in (-4, 3):
        V.zet(x + dx, y + 7, z, G + "lampion_roze[hanging=true]")
        V.zet(x + dx, y, z0 + 1, M + "bookshelf")
        V.zet(x + dx, y + 1, z0 + 1, M + "bookshelf")
    V.zet(x, y, z0 + 1, G + "knuffel_pluisguh[facing=south]")
    # the stand spots
    V.zet(x, y, z + 1, M + "pink_carpet")


def kaaskraam(V, dx, dz, seed):
    """A cheese stall: striped awning, a counter with cheeses; open to the square."""
    x, z = I.P(dx, dz)
    y = PP.niveau("raadhuisje")
    nx = 1 if dx < I.PLEIN[0] else -1                  # the counter looks at the square (east-west)
    kl = M + ["pink_wool", "yellow_wool", "light_blue_wool", "lime_wool"][seed % 4]
    V.vrijmaak(x, z, 5)
    V.fill(x - nx * 3, y - 1, z - 3, x + nx, y - 1, z + 3, pb("vanille"))
    for u in (-2, 2):
        for v in (0, 3):
            for h in range(3):
                V.zet(x - nx * v, y + h, z + u, M + "spruce_fence")
    kazen = [G + "gatenkaas", G + "belegen_kaas_stenen", G + "block_of_kaasknabbels", G + "kristalkaas_blok", G + "schimmelkaas"]
    for u in range(-2, 3):
        if abs(u) < 2:
            V.zet(x, y, z + u, M + "spruce_planks")
            V.zet(x, y + 1, z + u, kazen[(u + 2 + seed) % 5])
        for v in range(-1, 4):
            V.zet(x - nx * v, y + 3, z + u, kl if (u % 2 == 0) else M + "white_wool")
    for u in (-2, 2):
        V.zet(x - nx, y, z + u, M + "barrel[facing=up,open=false]") if u == 2 else V.zet(x - nx, y, z + u, G + "gatenkaas")
    V.zet(x - nx * 2, y + 2, z, G + "lampion_geel[hanging=true]")


def plein(V):
    px, pz = I.P(*I.PLEIN)
    y = PP.niveau("raadhuisje")
    V.vrijmaak(px, pz, 27)
    # the cheese fountain
    V.cil(px, pz, 3.6, y - 2, y - 2, pb("roze"))
    V.cil(px, pz, 3.6, y - 1, y - 1, pb("roze"))
    V.cil(px, pz, 2.6, y - 1, y - 1, WATER)
    V.cil(px, pz, 1.2, y - 1, y + 1, G + "gatenkaas")
    V.zet(px, y + 2, pz, G + "belegen_kaas_stenen")
    V.zet(px, y + 3, pz, G + "gouden_kaasje[facing=south]")
    for a, b, f in ((7, 0, "east"), (-7, 0, "west"), (0, 7, "south")):
        bankje(V, px + a, pz + b, y, f)
    # blossom trees in round planters
    for k in (0.8, 2.35, 3.95, 5.5):
        bx, bz = round(px + math.cos(k) * 10.5), round(pz + math.sin(k) * 10.5)
        V.cil(bx, bz, 1.6, y - 1, y - 1, M + "grass_block[snowy=false]")
        V.cil(bx, bz, 2.4, y, y, plaat(pb("roze")), hol=1.0)
        for q in range(6):
            V.zet(round(bx + math.cos(q * 1.05) * 1.2), y, round(bz + math.sin(q * 1.05) * 1.2), BLOEMEN[q], keep=True)
        for i in range(5):
            V.zet(bx, y + i, bz, M + "cherry_log[axis=y]")
        V.bol((bx, y + 6, bz), 3.1, BLAD_KERS, ry=2.3, keep=True)
        V.bol((bx + 1, y + 7, bz - 1), 2.2, BLAD_BLOESEM, ry=1.8, keep=True)
    for k in range(6):
        a = k * 2 * math.pi / 6 + 0.26
        lx, lz = round(px + math.cos(a) * 17), round(pz + math.sin(a) * 17)
        if V.D["pad2"][lx - PP.X0, lz - PP.Z0] < 0:
            lantaarnpaal(V, lx, lz, None, 3)
    for i, (dx, dz) in enumerate(I.KAASMARKT):
        kaaskraam(V, dx, dz, i)


def theewijkje(V):
    tx, tz = I.P(*I.WIJKEN["theewijkje"][:2])
    for i in range(len(I.THEEPOTTEN)):
        theepot(V, f"theepot_{i + 1}", i)
    for i in range(len(I.KOPJES)):
        h = I.HUIZEN[f"kopje_{i + 1}"]
        x, z = I.P(h["dx"], h["dz"])
        kopje(V, x, z, PP.niveau(f"kopje_{i + 1}"), h["r"], h["kleur"], *richting(h), seed=i)
    y = PP.loop(tx, tz)
    V.vrijmaak(tx, tz, 14)
    for k in range(-2, 3):
        V.zet(tx + k, y, tz - 1, G + "theetafel[gedekt=true]")
        V.zet(tx + k, y, tz - 3, G + "paddenstoelkrukje[facing=south]")
        V.zet(tx + k, y, tz + 1, G + "paddenstoelkrukje[facing=north]")
    V.zet(tx - 1, y + 1, tz - 1, G + "theepotje[facing=south]")
    V.zet(tx + 2, y + 1, tz - 1, G + "theeset[facing=south]")
    for k in range(6):
        a = k * math.pi / 3 + 0.35
        lx, lz = round(tx + math.cos(a) * 8), round(tz + math.sin(a) * 8)
        if V.D["pad2"][lx - PP.X0, lz - PP.Z0] < 0:
            lantaarnpaal(V, lx, lz, None, 3)
        fx, fz = round(tx + math.cos(a + 0.35) * 7.6), round(tz + math.sin(a + 0.35) * 7.6)
        if V.D["pad2"][fx - PP.X0, fz - PP.Z0] < 0:
            bloempot(V, fx, PP.grond(fx, fz), fz, k)
    for dx, dz, lang, as_ in ((-200, -118, 8, "x"), (-118, -156, 7, "z"), (-206, -176, 7, "x")):
        x, z = I.P(dx, dz)
        waslijn(V, x, max(PP.grond(x, z), PP.grond(x + (lang if as_ == "x" else 0), z + (lang if as_ == "z" else 0))), z, lang, as_)
    for i in range(len(I.WORTELHOLEN)):
        wortelhol(V, f"wortel_{i + 1}", i)


def theetuin(V):
    """SECRET: the tea garden at the foot of the wall, inside a blossoming hedge; the gap is on the far (wall) side."""
    x, z = I.P(*I.THEETUIN)
    V.vrijmaak(x, z, 8)
    y0 = PP.grond(x, z)
    for t in np.arange(0, 2 * math.pi, 0.03):
        if 2.75 < t < 3.25:                                           # the gap: west (between the hedge and the cliff)
            continue
        for rr in (9.0, 9.8):
            hx, hz = round(x + math.cos(t) * rr), round(z + math.sin(t) * rr)
            y = PP.grond(hx, hz)
            for i in range(3):
                V.zet(hx, y + i, hz, BLAD_AZ if (hx * 3 + hz * 5 + i) % 3 else BLAD_AZ0)
    for dx in (-1, 0, 1):
        V.zet(x + dx, y0, z, G + "theetafel[gedekt=true]")
    V.zet(x, y0 + 1, z, G + "japan_theeservies[facing=south]")
    for dx in (-1, 1):
        V.zet(x + dx, y0, z - 2, G + "paddenstoelkrukje[facing=south]")
        V.zet(x + dx, y0, z + 2, G + "paddenstoelkrukje[facing=north]")
    for a in range(5):
        t = a * 2 * math.pi / 5 + 0.5
        V.zet(round(x + math.cos(t) * 5.5), PP.grond(x + math.cos(t) * 5.5, z + math.sin(t) * 5.5), round(z + math.sin(t) * 5.5),
              G + "theepotje[facing=south]", keep=True)
        lx, lz = round(x + math.cos(t + 0.6) * 6.8), round(z + math.sin(t + 0.6) * 6.8)
        lantaarnpaal(V, lx, lz, PP.grond(lx, lz), 2, LAMP[a % 3].replace("true", "false"))
    bx, bz = x + 5, z - 5
    boom(V, bx, bz, "kers", PP.grond(bx, bz), 6, 3.4, 3)
    bloemen_om(V, x, z, 3, 8, 60, 7)


# =============================================================================================================== Blubs
def bubbelkoepel(V, naam, seed):
    h = I.HUIZEN[naam]
    x, z = I.P(h["dx"], h["dz"])
    N, r, (nx, nz) = PP.niveau(naam), h["r"], richting(h)
    tx, tz = -nz, nx
    V.vrijmaak(x, z, r + 1.5)
    V.cil(x, z, r + 1.3, N - 1, N - 1, G + "parelmoer_tegels")
    V.bol((x, N - 0.5, z), r + 0.3, G + "zeepbelglas", ry=r * 0.95, hol=1.0, ymin=N)
    V.cil(x, z, r + 0.45, N, N, G + "parelmoer", hol=1.1)
    V.cil(x, z, r - 0.7, N, N + 1, LUCHT)
    # the doorway: 3 wide (2 high + a round top), framed in mother-of-pearl
    for d in range(r - 2, r + 2):
        for u in range(-2, 3):
            for v in range(0, 4):
                px, pz = x + nx * d + tx * u, z + nz * d + tz * u
                if abs(u) <= 1 and v <= 2 and not (abs(u) == 1 and v == 2):
                    V.zet(px, N + v, pz, LUCHT)
                elif d == r and v <= 3 and not (abs(u) == 2 and v == 3):
                    V.zet(px, N + v, pz, G + "parelmoer")
    # inside: no grass, a shell bed, a giant shell, lampion, cushions
    V.zet(x - nx * 2, N, z - nz * 2, f"{G}schelpbedje[facing={FACE[(nx, nz)]}]")
    V.zet(x + tx * (r - 3), N, z + tz * (r - 3), f"{G}reuzenschelp[facing={FACE[(-tx, -tz)]},parel=true]")
    V.zet(x - tx * (r - 3), N, z - tz * (r - 3), G + "pluiskussen")
    V.zet(x - tx * (r - 3) - nx, N, z - tz * (r - 3) - nz, G + "schelpje")
    V.zet(x, N + int(r * 0.95) - 1, z, LAMP[2 if seed % 2 else 0])
    V.zet(x + nx * (r + 1) + tx * 3, N, z + nz * (r + 1) + tz * 3, G + "schelpje", keep=True)


def waterleliehuisje(V, i, dx, dz):
    """A water-lily house: a big floating pad with a bud of pink petals; you can walk in."""
    x, z = I.P(dx, dz)
    y = 62
    R = rng(x, z, i)
    rp = 4.6 + R.rand() * 0.5
    a0 = [math.pi, -math.pi / 2, math.pi / 2, 0, -math.pi / 2][i]          # (the notch)
    deur_a = [math.pi, math.pi / 2, math.pi, math.pi / 2, math.pi][i]
    nx, nz = round(math.cos(deur_a)), round(math.sin(deur_a))
    for ddx in range(-6, 7):
        for ddz in range(-6, 7):
            d = math.hypot(ddx, ddz)
            a = math.atan2(ddz, ddx)
            if d <= rp and not (d > 2.5 and abs(((a - a0 - 0.9 + math.pi) % (2 * math.pi)) - math.pi) < 0.22):
                V.zet(x + ddx, y, z + ddz, M + "moss_block" if (ddx * 3 + ddz) % 5 else M + "lime_terracotta")
    for k in range(5):
        rr = [2.5, 2.9, 2.7, 2.1, 1.2][k]
        V.cil(x, z, rr, y + 1 + k, y + 1 + k, pl("roze" if k < 3 else "framboos"), hol=1.0 if k < 4 else None)
        if k < 4:
            V.cil(x, z, rr - 1.0, y + 1 + k, y + 1 + k, LUCHT)
    V.zet(x, y + 6, z, pl("framboos"))
    for k in range(6):
        a = k * math.pi / 3 + 0.3
        if math.cos(a) * nx + math.sin(a) * nz > 0.6:
            continue
        V.buis([(x + math.cos(a) * 2.6, y + 1, z + math.sin(a) * 2.6), (x + math.cos(a) * 3.8, y + 3.4, z + math.sin(a) * 3.8)], [0.5, 0.4],
               pl("orchidee" if k % 2 else "roze"))
    for d in (2, 3):
        for v in (1, 2):
            V.zet(x + nx * d, y + v, z + nz * d, LUCHT)
    V.zet(x, y + 5, z, LAMP[0])
    V.zet(x - nx, y + 1, z - nz, G + "schelpbedje[facing=" + FACE[(nx, nz)] + "]")
    for k in range(4):
        a = R.rand() * 6.28
        V.zet(round(x + math.cos(a) * 3.8), y + 1, round(z + math.sin(a) * 3.8), M + ["pink_petals[facing=north,flower_amount=4]", "moss_carpet"][k % 2], keep=True)


def schelphuisje(V, naam, seed):
    h = I.HUIZEN[naam]
    x, z = I.P(h["dx"], h["dz"])
    N, (nx, nz) = PP.niveau(naam), richting(h)
    tx, tz = -nz, nx
    r = h["r"] + 1.0
    V.vrijmaak(x, z, r + 2)
    kl = [("roze", "wolkje"), ("perzik", "vanille"), ("lavendel", "wolkje")][seed % 3]
    V.cil(x, z, r + 1.2, N - 1, N - 1, G + "parelmoer_tegels")
    n = int(r) + 2
    for dx in range(-n, n + 1):
        for dz in range(-n, n + 1):
            voor, zij = dx * nx + dz * nz, dx * tx + dz * tz
            for dy in range(0, n + 2):
                d = math.sqrt((voor / 1.05) ** 2 + zij ** 2 + (dy / 1.1) ** 2)
                if d > r:
                    continue
                if d <= r - 1.2 or (voor > r * 0.25 and abs(zij) < r * 0.6 and dy < r * 0.62):
                    V.zet(x + dx, N + dy, z + dz, LUCHT)
                    continue
                a = math.atan2(math.copysign(math.hypot(zij, dy * 0.55), zij), voor + r * 1.05)
                V.zet(x + dx, N + dy, z + dz, pl(kl[int((a + 4) * 5.5) % 2]))
    V.bol((x - nx * r, N, z - nz * r), 1.6, pl(kl[0]), ry=1.2, ymin=N)
    V.zet(x - nx * 2, N, z - nz * 2, f"{G}schelpbedje[facing={FACE[(nx, nz)]}]")
    V.zet(x - nx, N + int(r * 0.9) - 1, z - nz, LAMP[seed % 3])
    V.zet(x + tx * 2, N, z + tz * 2, f"{G}reuzenschelp[facing={FACE[(nx, nz)]},parel=true]")
    V.zet(x + nx * (r + 1) + tx * 3, N, z + nz * (r + 1) + tz * 3, G + "schelpje", keep=True)


def badhuis(V):
    """The one shared bubble bathhouse: a round pool with pearl tiles, half under a soap-bubble dome; sunbeds and parasols."""
    h = I.HUIZEN["badhuis"]
    x, z = I.P(h["dx"], h["dz"])
    y = PP.niveau("badhuis")
    V.vrijmaak(x, z, 13)
    V.cil(x, z, 11.4, y - 1, y - 1, G + "bloesemmeertje_meertegels")
    V.cil(x, z, 7.6, y - 4, y - 1, G + "parelmoer_tegels")
    V.cil(x, z, 6.6, y - 3, y - 1, WATER)
    # an inner step all round (you walk into the bath: a half step down)
    V.cil(x, z, 6.6, y - 2, y - 2, G + "parelmoer_tegels", hol=1.4)
    # mosaic ring
    V.cil(x, z, 9.4, y - 1, y - 1, pb("roze"), hol=1.0)
    for k in range(7):
        a = k * math.pi / 6
        for i in range(6):
            V.zet(round(x + math.cos(a) * 9), y + i, round(z + math.sin(a) * 9), pl("wolkje") if i < 5 else pl("aqua"))
    for dx in range(-10, 11):
        for dz in range(0, 11):
            d = math.hypot(dx, dz)
            if d <= 9.7:
                hh = y + 5 + round(math.sqrt(max(0, 1 - (d / 9.7) ** 2)) * 5)
                V.zet(x + dx, hh, z + dz, G + "zeepbelglas")
                if d > 8.4 and hh > y + 6:
                    V.zet(x + dx, hh - 1, z + dz, G + "zeepbelglas")
    for dx, dz in ((0, 4), (-4, 3), (4, 3)):
        yy = y + 5 + round(math.sqrt(max(0, 1 - (math.hypot(dx, dz) / 9.7) ** 2)) * 5) - 1
        V.zet(x + dx, yy, z + dz, LAMP[2 if dx else 0])
    for a in (0.5, 1.2, 1.9, 2.6):
        V.zet(round(x + math.cos(a) * 8), y, round(z + math.sin(a) * 8), G + "reuzenschelp[facing=north,parel=true]")
    # sunbeds + parasols on the lake side (north-west)
    for k, u in enumerate((-8, -5, 5, 8)):
        zz = z - 9 + (1 if abs(u) > 6 else 0)
        V.zet(x + u, y, zz, M + ("white_carpet" if k % 2 else "pink_carpet"))
        V.zet(x + u, y, zz + 1, M + ("white_carpet" if k % 2 else "pink_carpet"))
    for u in (-7, 7):
        for i in (0, 1):
            V.zet(x + u, y + i, z - 9, M + "cherry_fence")
        V.bol((x + u, y + 2, z - 9), 2.3, M + ("pink_wool" if u < 0 else "light_blue_wool"), ry=0.7, ymin=y + 2)
        V.zet(x + u, y + 3, z - 9, M + "white_wool")


def zangkom(V):
    """De Zangkom: a real singing bowl: a striped pearl bowl round a floor at y 66 (lake surface 63), half rings of seats in half
    steps, an open aisle to the west (the lake), and behind the stage a big ribbed shell."""
    x, z = I.P(*I.ZANGKOM)
    y = 66                                          # walk y of the floor
    V.vrijmaak(x, z, 25)
    for dx in range(-24, 25):
        for dz in range(-24, 25):
            d = math.hypot(dx, dz)
            xx, zz = x + dx, z + dz
            if d <= 10:
                ringen = int(d) % 3 == 0
                V.zet(xx, y - 1, zz, pb("roze") if ringen else (pb("wolkje") if (dx + dz) % 2 else pb("vanille")))
                continue
            gang = dx < 0 and abs(dz) <= 2
            if gang and d <= 24:
                V.zet(xx, y - 1, zz, pb("vanille"))
                continue
            a = math.atan2(dz, -dx)                  # 0 = west (the lake side)
            if abs(a) <= 1.75 and d < 20.5:
                i = int(d - 10)                       # seat row 0..9: half a block higher each
                hoog = (i + 1) * 0.5
                vol = int(hoog)
                for yy in range(y - 1, y + vol):
                    V.zet(xx, yy, zz, pb("vanille") if yy < y + vol - 1 else (pl("roze") if i % 4 == 3 else pb("wolkje")))
                if hoog > vol:
                    V.zet(xx, y + vol, zz, plaat(pb("perzik" if i % 4 == 0 else "wolkje")))
                if vol == 0:
                    V.zet(xx, y - 1, zz, pb("vanille"))
                # aisle walls: none (the seats end at the aisle)
            elif abs(a) <= 1.85 and 20.5 <= d < 22.2:
                # the bowl's rim: striped, rounding outwards
                k = int((a + 4) * 9) % 2
                top = y + 5
                for yy in range(y - 2, top + 1):
                    V.zet(xx, yy, zz, pl("wolkje") if k else G + "parelmoer")
                V.zet(xx, top + 1, zz, plaat(pl("roze")))
    # grass slope outside the rim is the plan's; the stage (one half step + one = a block high) at the east half
    for dx in range(-1, 9):
        for dz in range(-7, 8):
            d = math.hypot(dx, dz)
            if d <= 7.2 and dx >= 1:
                V.zet(x + dx, y, z + dz, pl("wolkje") if d < 6 else pl("roze"))
            elif dx == 0 and abs(dz) <= 7:
                V.zet(x + dx, y, z + dz, plaat(pb("roze")))
    for dz in range(-7, 8):
        V.zet(x + 1, y, z + dz, pl("roze"))
    # the ribbed shell behind the stage (quarter ball, opening west), with a pearly scalloped rim
    for dx in range(0, 11):
        for dz in range(-11, 12):
            for dy in range(0, 12):
                d = math.sqrt(dx * dx + dz * dz + (dy * 1.02) ** 2)
                if 8.6 <= d <= 9.8:
                    a = math.atan2(dz, 1.0 + dx * 0.0 + abs(dy) * 0.9 + 0.001)
                    rib = (abs(dz) + 1) // 3 % 2                                # upright fan ribs, 3 wide, mirrored
                    V.zet(x + dx, y + dy, z + dz, pl("roze" if rib else "wolkje"))
                elif dx == 0 and 9.8 < d <= 10.6:
                    V.zet(x + dx, y + dy, z + dz, G + "parelmoer")
    V.bol((x + 10, y + 1, z), 2.4, pl("roze"), ry=2.0, ymin=y - 1)
    # lampions in the shell, lamps along the aisle, notes = the client's particles
    for k in range(-3, 4):
        a = k * 0.36
        V.zet(round(x + 2 + 0.0), y + round(math.cos(a) * 8.0), round(z + math.sin(a) * 8.0), LAMP[abs(k) % 3])
    for dx in (-11, -15, -19, -23):
        for dz in (-3, 3):
            if math.hypot(dx, dz) >= 22:
                lantaarnpaal(V, x + dx, z + dz, y, 2, G + "lampion_roze[hanging=false]")


# =============================================================================================================== the rest
def kraamkamer(V):
    """De Kraamkamer: a soft sage house with a lavender roof and a big bow, a play meadow with a fence, baby clothes on the line."""
    h = I.HUIZEN["kraamkamer"]
    x, z = I.P(h["dx"], h["dz"])
    y = PP.niveau("kraamkamer")
    V.vrijmaak(x, z, 11)
    V.vrijmaak(x, z + 14, 10)
    x0, x1, z0, z1 = x - 7, x + 7, z - 5, z + 5
    V.fill(x0, y - 2, z0, x1, y - 1, z1, pb("vanille"))
    V.fill(x0, y, z0, x1, y + 5, z1, pl("salie"))
    V.fill(x0 + 1, y, z0 + 1, x1 - 1, y + 5, z1 - 1, LUCHT)
    for xx in range(x0 + 1, x1):
        for zz in range(z0 + 1, z1):
            V.zet(xx, y - 1, zz, G + "knuffelblok_perzik" if (xx + zz) % 2 else G + "knuffelblok_wolkje")
    V.fill(x0, y + 3, z0, x1, y + 3, z1, pl("vanille"))
    V.fill(x0 + 1, y + 3, z0 + 1, x1 - 1, y + 3, z1 - 1, LUCHT)
    for xx in (x0, x1):
        for zz in (z0, z1):
            V.fill(xx, y, zz, xx, y + 5, zz, pl("vanille"))
    for i in range(7):
        for xx in range(x0 - 1, x1 + 2):
            V.zet(xx, y + 6 + i, z0 - 1 + i, trap(G + "dakpan_lavendel", "south"))
            V.zet(xx, y + 6 + i, z1 + 1 - i, trap(G + "dakpan_lavendel", "north"))
            if i:
                V.zet(xx, y + 5 + i, z0 - 1 + i, G + "dakpan_lavendel")
                V.zet(xx, y + 5 + i, z1 + 1 - i, G + "dakpan_lavendel")
        if i < 6:
            for xx in (x0, x1):
                V.fill(xx, y + 6 + i, z0 + i, xx, y + 6 + i, z1 - i, pl("vanille"))
    V.fill(x0 - 1, y + 12, z, x1 + 1, y + 12, z, G + "dakpan_lavendel")
    V.fill(x0 - 1, y + 13, z, x1 + 1, y + 13, z, plaat(G + "dakpan_lavendel"))
    for xx in (x0 + 3, x1 - 3):
        raam(V, xx, z, y + 1, 0, 1, 8)
        raam(V, xx, z, y + 1, 0, -1, 8)
    for xx, dx in ((x0, -1), (x1, 1)):
        raam(V, x, z - 2, y + 1, dx, 0, 9)
        raam(V, x, z + 2, y + 1, dx, 0, 9)
    portaal(V, x, z, y, 0, 1, 6, 5, "roze", pl("vanille"))
    # the bow over the door (south gable side)
    for s in (-1, 1):
        for u, lo, hi in ((1, 0, 0), (2, -1, 1), (3, -1, 2), (4, -1, 2), (5, 0, 1)):
            for v in range(lo, hi + 1):
                V.zet(x + s * u, y + 7 + v, z1 + 2, pl("roze") if u in (3, 4) and v in (0, 1) else pl("framboos"))
        V.zet(x + s * 5, y + 9, z1 + 2, plaat(pl("framboos")))
        V.zet(x + s * 5, y + 6, z1 + 2, plaat(pl("framboos"), "top"))
        V.zet(x + s * 2, y + 9, z1 + 2, plaat(pl("framboos")))
        V.zet(x + s * 2, y + 5, z1 + 2, pl("framboos"))
    V.zet(x, y + 7, z1 + 2, pl("roze"))
    V.zet(x - 1, y + 6, z1 + 2, pl("framboos"))
    V.zet(x + 1, y + 6, z1 + 2, pl("framboos"))
    V.fill(x - 3, y + 5, z1 + 1, x + 3, y + 8, z1 + 1, G + "dakpan_lavendel", keep=True)
    # inside: cribs, play rug, soft toys
    for dx in (-5, -3, 3, 5):
        V.zet(x + dx, y, z0 + 1, G + "huisje_bedje[facing=south]")
        V.zet(x + dx, y, z0 + 3, G + "huisje_bedje[facing=south]")
    for dx in (-5, -4):
        for dz in (1, 2, 3):
            V.zet(x + dx, y, z + dz, G + "speelkleed")
    V.zet(x - 5, y, z + 4, G + "knuffel_pluisguh[facing=north]")
    V.zet(x + 5, y, z + 3, G + "speelgoed_deel") if False else V.zet(x + 5, y, z + 3, G + "pluiskussen")
    V.zet(x + 4, y, z + 4, G + "pluiskussen")
    for dx in (-4, 4):
        V.zet(x + dx, y + 5, z, M + "cherry_planks")
        V.zet(x + dx, y + 4, z, LAMP[0 if dx < 0 else 1])
    # the play meadow
    px0, px1, pz0, pz1 = x - 10, x + 10, z1 + 5, z1 + 16

    def hek(xx, zz):
        if V.D["pad2"][xx - PP.X0, zz - PP.Z0] >= 0 or V.D["wl"][xx - PP.X0, zz - PP.Z0] >= 0:
            return
        V.zet(xx, PP.grond(xx, zz), zz, M + "birch_fence", keep=True)
    for xx in range(px0, px1 + 1):
        for zz in (pz0, pz1):
            if not (zz == pz0 and abs(xx - x) < 3):
                hek(xx, zz)
    for zz in range(pz0, pz1 + 1):
        for xx in (px0, px1):
            hek(xx, zz)
    zb = (x + 5, z1 + 11)
    g = PP.grond(*zb)
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            V.zet(zb[0] + dx, g - 1, zb[1] + dz, M + ("sand" if max(abs(dx), abs(dz)) < 2 else "birch_planks"))
    V.zet(zb[0] + 1, g, zb[1], G + "speelkleed") if False else None
    for dx, dz, st in ((-6, 9, "speelkleed"), (-5, 9, "speelkleed"), (-6, 10, "speelkleed"), (-5, 10, "pluiskussen"),
                       (-7, 12, "stuiterkussen_roze"), (-4, 13, "stuiterkussen_boter"), (0, 13, "stuiterkussen_hemelsblauw")):
        xx, zz = x + dx, z1 + dz
        V.zet(xx, PP.grond(xx, zz), zz, G + st, keep=True)
    V.zet(x - 8, PP.grond(x - 8, z1 + 7), z1 + 7, G + "park_schommel[facing=south,stand=3]", keep=True)
    waslijn(V, x - 8, y, z0 - 4, 16, "x")


def hangmatten(V):
    """The holiday corner: two hammocks between blossom trees, parasols with beach mats, flowers."""
    vx, vz = I.P(*I.VAKANTIE)
    V.vrijmaak(vx, vz, 6)
    for nr, (cx, cz, kl) in enumerate(((115, 122, 0), (143, 128, 1))):
        x, z = I.P(cx, cz)
        y = PP.grond(x, z)
        for s in (-3, 3):
            for i in range(6):
                V.zet(x + s, y + i, z, M + "cherry_log[axis=y]")
            V.bol((x + s, y + 7, z), 3.2, BLAD_KERS if s < 0 else BLAD_BLOESEM, ry=2.4, keep=True)
            V.vrijmaak(x + s, z, 3)
        for s, deel in ((-2, "eind"), (-1, "midden"), (0, "midden"), (1, "midden"), (2, "eind")):
            f = "east" if s <= 0 else "west"
            V.zet(x + s, y + 1, z, f"{G}pp_hangmat[deel={deel},facing={f},kleur={kl}]")
        V.vrijmaak(x, z, 4)
    for k in range(7):
        a = k * 2 * math.pi / 7 + 0.75
        x, z = round(vx + math.cos(a) * 12), round(vz + math.sin(a) * 13)
        if V.D["pad2"][x - PP.X0 - 1:x - PP.X0 + 3, z - PP.Z0 - 1:z - PP.Z0 + 2].max() >= 0:
            continue
        if any(math.hypot(x - I.P(a, b)[0], z - I.P(a, b)[1]) < 8 for a, b in ((115, 122), (143, 128))):
            continue
        y = PP.grond(x, z)
        V.vrijmaak(x, z, 3)
        for i in (0, 1):
            V.zet(x, y + i, z, M + "cherry_fence")
        kl = M + ["pink_wool", "white_wool", "light_blue_wool", "yellow_wool", "magenta_wool", "lime_wool", "pink_wool"][k]
        V.bol((x, y + 2, z), 2.4, lambda dx, dy, dz, kl=kl: kl if (int(dx) + int(dz)) % 2 == 0 else M + "white_wool", ry=0.7, ymin=y + 2)
        V.zet(x, y + 3, z, M + "white_wool")
        for dx, dz in ((1, 0), (1, 1), (-1, 0), (-1, 1)):
            yy = PP.grond(x + dx, z + dz)
            V.zet(x + dx, yy, z + dz, M + ("white_carpet" if dx > 0 else "pink_carpet"), keep=True)
    lantaarnpaal(V, vx - 4, vz + 6, None, 3)
    lantaarnpaal(V, vx + 5, vz - 7, None, 3)


def picknick(V, pid, dx, dz):
    x, z = I.P(dx, dz)
    y = PP.grond(x, z)
    V.vrijmaak(x, z, 3.2)
    for xx in (-1, 0, 1):
        for zz in (-1, 0):
            V.zet(x + xx, y, z + zz, G + "park_picknickkleed")
    V.zet(x + 2, y, z, G + "picknickeilandje_mand[facing=west,versierd=true]")
    V.zet(x - 2, y, z, G + "pluiskussen")
    V.zet(x - 2, y, z - 1, G + "theepotje[facing=south]")
    lantaarnpaal(V, x + 2, z - 2, y, 2, G + "lampion_geel[hanging=false]")
    for i in range(3):
        V.zet(x, y + i, z + 2, LUCHT) if not V.leeg(x, y + i, z + 2) and V.get(x, y + i, z + 2) != "terrein" else None


def wensboom(V):
    x, z = I.P(*I.WENSBOOM)
    y = PP.grond(x, z)
    R = rng(x, z, 11)
    HOUT = M + "stripped_cherry_wood[axis=y]"
    V.buis([(x, y - 1, z), (x, y + 8, z), (x + 0.5, y + 14, z)], [3.0, 2.4, 1.8], HOUT)
    for k in range(7):
        a = k * 2 * math.pi / 7 + 0.3
        V.buis([(x, y + 2, z), (x + math.cos(a) * 3.4, y + 0.3, z + math.sin(a) * 3.4)], [1.3, 0.8], HOUT)
    kruin = []
    for k in range(15):
        a = k * 2 * math.pi / 15 * 4 + R.uniform(-0.2, 0.2)
        laag = k % 3
        h = y + 9 + laag * 4.2 + R.uniform(-0.8, 0.8)
        L = [14.0, 10.5, 6.5][laag] + R.uniform(-1, 1)
        p1 = (x + math.cos(a) * L * 0.45, h + 1.0, z + math.sin(a) * L * 0.45)
        p2 = (x + math.cos(a) * L, h + R.uniform(2.5, 4.5), z + math.sin(a) * L)
        V.buis([(x + .1, y + 6 + laag * 2.6, z), p1, p2], [1.2, 0.8, 0.5], HOUT)
        kruin.append((p2, R.uniform(4.0, 5.2)))
        kruin.append(((p1[0] + math.cos(a) * 2, p1[1] + 3.0, p1[2] + math.sin(a) * 2), R.uniform(2.8, 3.6)))
    kruin += [((x + 0.6, y + 23, z + 0.4), 5.6), ((x + 2.6, y + 20, z - 2.4), 4.4), ((x - 2.4, y + 19.5, z + 2.6), 4.4)]
    import zeenaad as ZN
    for i, (p, rr) in enumerate(kruin):
        n = ZN.hash01(np.array([float(i)]), np.array([3.0]), 77)[0]
        V.bol(p, rr, lambda dx, dy, dz, n=n: BLAD_BLOESEM if math.sin(dx * 1.1 + dz * 0.9 + dy * 1.7 + n * 9) > 0.35 else BLAD_KERS,
              ry=rr * 0.74, keep=True)
        for k in range(7):
            a, d = R.rand() * 6.28, rr * R.uniform(0.35, 0.95)
            for q in range(R.randint(1, 4)):
                V.zet(round(p[0] + math.cos(a) * d), round(p[1] - rr * 0.55 - q), round(p[2] + math.sin(a) * d), BLAD_KERS, keep=True)
    # ribbons and lampions hanging from the crown (never lower than 3.5 above the ground)
    for k in range(150):
        a, d = R.rand() * 6.28, R.uniform(4, 17)
        px, pz = round(x + math.cos(a) * d), round(z + math.sin(a) * d)
        i, j = px - PP.X0, pz - PP.Z0
        bodem = max(PP.grond(px, pz), int(V.D["pad2"][i, j] // 2 + 1) if V.D["pad2"][i, j] >= 0 else 0)
        top = bodem + 4
        while top < y + 26 and V.leeg(px, top, pz):
            top += 1
        if top >= y + 26 or top < bodem + 6 or "leaves" not in V.get(px, top, pz):
            continue
        if k % 3 == 0:
            V.zet(px, top - 1, pz, LAMP[(k // 3) % 3], keep=True)
        else:
            L = min(R.randint(2, 6), top - bodem - 4)
            for q in range(L):
                V.zet(px, top - 1 - q, pz, f"{G}pp_lint[eind={'true' if q == L - 1 else 'false'},kleur={k % 5}]", keep=True)
    # a round bench (open to the south: the stand spot)
    for t in np.arange(0, 2 * math.pi, 0.05):
        if abs(((t - math.pi / 2 + math.pi) % (2 * math.pi)) - math.pi) < 0.35:
            continue
        bx, bz = round(x + math.cos(t) * 5), round(z + math.sin(t) * 5)
        V.zet(bx, PP.grond(bx, bz), bz, plaat(M + "cherry_slab"), keep=True)


def theekopjeseiland(V):
    x, z = I.P(*I.EILANDEN["Theekopjeseiland"][:2])
    kopje(V, x, z - 1, PP.grond(x, z), 4, "roze", 0, 1, seed=1, terras=True)


def reuzenpaddenstoel(V, x, z, h, r, kleur, seed, y):
    """Giant mushroom: cream stem, round spotted cap, little lamps under it."""
    R = rng(x, z, seed)
    V.buis([(x, y - 1, z), (x, y + h * 0.5, z), (x + 0.6, y + h, z)], [1.5, 1.2, 1.2], M + "stripped_birch_wood[axis=y]")
    hoed, stip = {"roze": (pl("framboos"), pl("wolkje")), "lichtroze": (pl("roze"), pl("wolkje")), "lila": (pl("orchidee"), pl("wolkje")),
                  "blauw": (pl("hemelsblauw"), pl("wolkje"))}[kleur]
    stippen = [(R.rand() * 6.283, R.uniform(0.15, 0.9) * r) for _ in range(int(3 + r))]

    def kl(dx, dy, dz):
        for a, d in stippen:
            if math.hypot(dx - math.cos(a) * d, dz - math.sin(a) * d) < 0.95:
                return stip
        return hoed
    cx, cz = x + 0.4, z
    V.bol((cx, y + h, cz), r, kl, ry=r * 0.58, ymin=y + h, keep=True)
    V.cil(x, z, r - 0.7, y + h, y + h, M + "white_terracotta")
    for k in (seed % 4,):                                    # (one lampion each: the grove stays dark and cosy)
        a = k * math.pi / 2 + 0.5
        V.zet(round(x + math.cos(a) * (r - 1.6)), y + h - 1, round(z + math.sin(a) * (r - 1.6)), LAMP[k % 3], keep=True)


BOOMSOORT = {
    "kers": (M + "cherry_log[axis=y]", BLAD_KERS, None), "bloesem": (G + "guhbloesem_log[axis=y]", BLAD_BLOESEM, None),
    "azalea": (M + "oak_log[axis=y]", BLAD_AZ, None), "eik": (M + "oak_log[axis=y]", BLAD_EIK, None),
    "berk": (M + "birch_log[axis=y]", M + "birch_leaves", None),
    "appel": (M + "cherry_log[axis=y]", BLAD_AZ0, (M + "red_concrete", M + "pink_concrete")),
}


def boom(V, x, z, soort, y, h, r, seed):
    """A round little tree: a trunk, one big leaf ball and two smaller ones."""
    R = rng(x, z, seed, 17)
    stam, blad, fruit = BOOMSOORT[soort]
    V.stammen.append((x, z, y, h))
    for i in range(h):
        V.zet(x, y + i, z, stam)
    V.bol((x, y + h + r * 0.25, z), r, blad, ry=r * 0.8, keep=True)
    for _ in range(3 if r > 2.8 else 2):
        a = R.rand() * 6.28
        V.bol((x + math.cos(a) * r * 0.75, y + h - 0.3 + R.rand() * 1.6, z + math.sin(a) * r * 0.75), r * 0.62, blad, ry=r * 0.5, keep=True)
    if fruit:
        for _ in range(26):
            a = R.rand() * 6.28
            q = r * R.uniform(0.3, 1.0)
            fx, fz, fy = round(x + math.cos(a) * q), round(z + math.sin(a) * q), y + h - 2 + R.randint(0, 4)
            if "leaves" in V.get(fx, fy, fz) and V.leeg(fx, fy - 1, fz):      # (an apple in the bottom of the crown)
                V.zet(fx, fy, fz, fruit[R.randint(2)])


def molentje(V, i, dx, dz):
    """A little pastel mill at a brook, its sails turn (one molenwieken each)."""
    x, z = I.P(dx, dz)
    y = PP.grond(x, z)
    kl, dak = [("aqua", "mint"), ("roze", "kersrood"), ("boter", "perzik"), ("hemelsblauw", "lavendel")][i]
    V.vrijmaak(x, z, 5)
    V.cil(x, z, 3.4, y - 3, y - 1, pb("muisgrijs"))
    for k in range(11):
        rr = 3.2 - k * 0.09
        V.cil(x, z, rr, y + k, y + k, pl("vanille") if k not in (0, 5) else pl(kl))
    for k in range(4):
        V.cil(x, z, 3.1 - k * 0.85, y + 11 + k, y + 11 + k, G + "dakpan_" + dak)
    V.zet(x, y + 12, z + 3, M + "stripped_spruce_log[axis=z]")
    V.zet(x, y + 12, z + 4, M + "stripped_spruce_log[axis=z]")
    V.zet(x, y + 12, z + 5, G + "molenwieken[draait=true,facing=south]")
    raam(V, x, z, y + 7, 1, 0, 5, bak=False)
    raam(V, x, z, y + 7, -1, 0, 5, bak=False)
    V.zet(x, y, z - 4, f"{G}pp_muizendeurtje[facing=north,kleur={i}]")
    bloemen_om(V, x, z, 4, 7, 14, i + 40)


def stapstenen(V, pts):
    """Flat round stones at the water level; lily pads in the gaps (you run over them)."""
    L = I.lijn(pts, 0.4)
    d = 0.0
    vorige = None
    for q, (px, pz) in enumerate(L):
        if vorige is not None:
            d += math.hypot(px - vorige[0], pz - vorige[1])
        vorige = (px, pz)
        if q == 0 or d >= 4.0 or q == len(L) - 1:
            d = 0.0
            cx, cz = round(px), round(pz)
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    i, k = cx + dx - PP.X0, cz + dz - PP.Z0
                    if V.D["wl"][i, k] == 62 and V.get(cx + dx, 62, cz + dz) == "water":
                        for yy in range(58, 63):
                            if V.get(cx + dx, yy, cz + dz) == "water":
                                V.zet(cx + dx, yy, cz + dz, G + "parelmoer" if yy == 62 else M + "smooth_stone")
    for px, pz in L:
        for dx, dz in ((0, 0), (1, 0), (0, 1)):
            x, z = round(px) + dx, round(pz) + dz
            if V.get(x, 62, z) == "water" and V.leeg(x, 63, z):
                V.zet(x, 63, z, G + "guh_waterlelie" if (x + z) % 4 == 0 else M + "lily_pad")


def kaasnest(V):
    """SECRET: the bellendraak nest: a heap of kaasknabbels in a hollow of hay under the mushrooms."""
    x, z = I.P(*I.NEST)
    y = PP.grond(x, z)
    V.vrijmaak(x, z, 6)
    V.cil(x, z, 4.2, y, y, G + "roze_hooibaal[axis=y]", hol=1.2)
    V.cil(x, z, 3.0, y - 1, y - 1, G + "block_of_kaasknabbels")
    V.bol((x, y - 0.4, z - 1), 2.3, G + "block_of_kaasknabbels", ry=1.9, ymin=y)
    for dx in (-1, 0, 1):                                   # the way in (south): half steps
        V.zet(x + dx, y, z + 4, plaat(G + "roze_lakhout") if False else LUCHT)
        V.zet(x + dx, y, z + 3, LUCHT)
    V.zet(x + 2, y, z + 1, G + "gouden_kaasje[facing=south]")
    V.zet(x - 2, y, z + 1, M + "pink_candle[candles=3,lit=true,waterlogged=false]")
    V.zet(x - 3, y + 1, z - 2, G + "lampion_geel[hanging=false]")
    V.zet(x + 3, y + 1, z - 2, G + "lampion_mint[hanging=false]")


def sluierval_grot(V):
    """SECRET: the cave in the rock buttress behind De Sluierval (stand y 74), lined, with glowing pools of light and petals."""
    fx, fz, ux, uz, bw = PP._waterval_geo("sluierval")
    tx, tz = -uz, ux
    y = 74
    cellen = set()
    for a in np.arange(-3, 13.01, 0.5):
        for b in np.arange(-6, 6.01, 0.5):
            for dy in range(0, 6):
                kamer = a >= 2 and ((a - 7) / 5.0) ** 2 + (b / 5.0) ** 2 + (max(dy - 1, 0) / 4.2) ** 2 <= 1
                gang = -3 <= a <= 3 and abs(b) <= 1.6 and dy <= 2
                if kamer or gang:
                    cellen.add((round(fx + ux * a + tx * b), y + dy, round(fz + uz * a + tz * b)))
    rots = [M + "calcite", M + "diorite", M + "moss_block", M + "calcite", M + "stone"]
    for (x, yy, z) in list(cellen):
        for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            q = (x + dx, yy + dy, z + dz)
            if q not in cellen and V.get(*q) == "terrein":
                st = rots[rng(q[0], q[1] // 2, q[2], 5).randint(5)]
                if dy == -1:
                    st = M + "moss_block" if (q[0] + q[2]) % 3 else G + "parelmoer_tegels"
                V.zet(*q, st)
    for (x, yy, z) in cellen:
        V.zet(x, yy, z, LUCHT)
        if yy == y and V.get(x, y - 1, z) in ("water", "minecraft:air"):
            V.zet(x, y - 1, z, M + "mossy_cobblestone")
    cx, cz = round(fx + ux * 7), round(fz + uz * 7)
    for (dx, dz, st) in ((3, 0, G + "belletjeskristal"), (-3, 1, G + "belletjeskristal"), (2, 3, G + "glimpaddenstoel"), (-2, -3, G + "glimpaddenstoel"),
                         (3, -2, M + "pink_petals[facing=north,flower_amount=4]"), (-1, 3, M + "pink_petals[facing=east,flower_amount=4]"),
                         (-3, -1, M + "pink_petals[facing=south,flower_amount=3]"), (1, -3, G + "theepotje[facing=south]")):
        x, z = cx + dx, cz + dz
        if (x, y, z) in cellen and V.get(x, y - 1, z) not in ("water", "minecraft:air"):
            V.zet(x, y, z, st, keep=True)
    V.zet(cx, y + 4, cz, LAMP[2]) if (cx, y + 5, cz) not in cellen else V.zet(cx, y + 5, cz, LAMP[2])
    V.zet(cx, y, cz, LUCHT)
