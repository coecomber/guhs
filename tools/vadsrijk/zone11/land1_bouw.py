"""Zone 11 land1: the pieces of ring I (De Bezette Dorpen) drawn into a land1_kit window.

Round guh houses with flattened roofs and boarded windows (built in their FREED colours: coloured concrete, brick/cherry/acacia/bamboo
roof stairs; tint11 turns them grey until the viewer frees ring I), the village pump on its Vadsleiding (decor pomp + fontein), hidden
cellar hatches with a chalk flame over a 3 x 3 cellar, posters (decor), scarecrows, upturned boats, the barn, the water tower, the feast
tables and stalls, cellar furniture, benches, signposts, invisible light. Everything is plain vanilla/guhs blocks; nothing ticks.
"""
import math

import numpy as np

import land1_kit as K

R1 = 1                      # the ring of every tint/decor block here


def naar(dx, dz):
    """the horizontal facing name of a direction vector (dominant axis)."""
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


VEC = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
TEGEN = {"east": "west", "west": "east", "south": "north", "north": "south"}
LINKS = {"north": "west", "west": "south", "south": "east", "east": "north"}


def trap(n, f, half="bottom", vorm="straight"):
    return f"{n}_stairs[facing={f},half={half},shape={vorm},waterlogged=false]"


def plaat(n, t="bottom"):
    return f"{n}_slab[type={t},waterlogged=false]"


def decor(soort, facing="south", ring=R1):
    return f"guhs:vr_zone11_decor[facing={facing},ring={ring},soort={soort}]"


LICHT = "light[level=15,waterlogged=false]"
LICHT_BINNEN = "light[level=11,waterlogged=false]"
ROOF = {"brick": "brick", "cherry": "cherry", "acacia": "acacia", "bamboo": "bamboo", "red_nether_brick": "red_nether_brick"}
MUURKLEUR = ["white", "pink", "yellow", "light_blue", "lime", "orange", "cyan", "magenta", "white", "pink", "yellow", "light_blue"]
DAKKLEUR = ["brick", "cherry", "acacia", "bamboo", "brick", "cherry", "red_nether_brick"]


def h01(*a):
    """deterministic 0..1 from integers."""
    v = 0
    for q in a:
        v = (v * 1103515245 + int(q) * 2654435761 + 12345) & 0xFFFFFFFF
    v ^= v >> 13
    v = (v * 0x5bd1e995) & 0xFFFFFFFF
    v ^= v >> 15
    return (v & 0xFFFFFF) / float(0x1000000)


# ================================================================================================== the round guh house
class Huis:
    def __init__(self, cx, cz, y, r, deur, kleur, dak, nr):
        self.cx, self.cz, self.y, self.r, self.deur, self.kleur, self.dak, self.nr = cx, cz, y, r, deur, kleur, dak, nr

    def deurcel(self):
        """the door's lower cell (x, z): on the wall on the axis of the door side (house centre on a block corner)."""
        dx, dz = VEC[self.deur]
        k = int(math.floor(self.r - .5))     # axis cells sit at .5, 1.5, ... from the corner centre
        if dx > 0:
            return self.cx + k, self.cz
        if dx < 0:
            return self.cx - k - 1, self.cz
        if dz > 0:
            return self.cx, self.cz + k
        return self.cx, self.cz - k - 1

    def voor(self, n=1):
        """the stand cell n in front of the door (outside)."""
        x, z = self.deurcel()
        dx, dz = VEC[self.deur]
        return x + dx * n, z + dz * n

    def achter(self, n=1.5):
        dx, dz = VEC[self.deur]
        return int(math.floor(self.cx - dx * (self.r + n))), int(math.floor(self.cz - dz * (self.r + n)))


def huis(W, H, schoorsteen=True, poster=True, ramen=3, binnen=True):
    cx, cz, y, r = H.cx, H.cz, H.y, H.r
    dak = H.dak
    W.cil(cx, cz, r + 1.2, y, y + 6, None)                                    # clear the volume (grass tufts, flowers)
    W.cil(cx, cz, r - .2, y - 1, y - 1, "spruce_planks")                         # wooden floor inside
    W.cil(cx, cz, r, y, y, "stone_bricks", hol=1.45)                             # plinth
    W.cil(cx, cz, r, y + 1, y + 3, f"{H.kleur}_concrete", hol=1.45)              # plaster in its freed colour (tint: grey)
    # the flattened roof: two shallow rings of stairs (backs to the middle) and a flat slab cap
    for (rr, ri, yy, kap) in ((r + 1.0, r - .55, y + 4, f"{dak}_slab[type=top,waterlogged=false]"),
                              (r - .55, r - 2.2, y + 5, plaat(dak))):
        b = W.box(cx - rr - 1, yy, cz - rr - 1, cx + rr + 1, yy, cz + rr + 1)
        sl, X, Y, Z = b
        dx, dz = X + .5 - cx, Z + .5 - cz
        d = np.hypot(dx, dz)
        for (i, j, k) in zip(*np.nonzero(d <= rr)):
            ddx, ddz, dd = float(dx[i, j, k]), float(dz[i, j, k]), float(d[i, j, k])
            x, z = int(X[i, j, k]), int(Z[i, j, k])
            if dd > ri:
                W.zet(x, yy, z, trap(dak, naar(-ddx, -ddz)))
            else:
                W.zet(x, yy, z, kap)
    if r >= 3.9:
        W.cil(cx, cz, r - 2.2, y + 6, y + 6, plaat(dak))
    # the door (on an axis: the wall is one block thick there)
    x, z = H.deurcel()
    f = TEGEN[H.deur]                                                             # faces inward (you walk in)
    W.zet(x, y, z, f"spruce_door[facing={f},half=lower,hinge=left,open=false,powered=false]")
    W.zet(x, y + 1, z, f"spruce_door[facing={f},half=upper,hinge=left,open=false,powered=false]")
    W.zet(x, y + 2, z, f"{H.kleur}_concrete")
    vx, vz = H.voor()
    W.zet(vx, y - 1, vz, "polished_andesite")                                    # a doorstep flush with the floor
    # boarded windows: a grey pane in the wall, two boards (open trapdoors) nailed on outside
    kanten = [k for k in ("north", "east", "south", "west") if k != H.deur]
    for i, kant in enumerate(kanten[:ramen]):
        ox, oz = H.deur, kant
        H2 = Huis(cx, cz, y, r, kant, H.kleur, dak, H.nr)
        wx, wz = H2.deurcel()
        dx, dz = VEC[kant]
        for yy in (y + 1, y + 2):
            W.zet(wx, yy, wz, "gray_stained_glass_pane[east=false,north=false,south=false,west=false,waterlogged=false]")
            W.zet(wx + dx, yy, wz + dz, f"spruce_trapdoor[facing={kant},half={'bottom' if yy == y + 1 else 'top'},open=true,powered=false,waterlogged=false]")
        if poster and i == 1:
            # a poster next to the boarded window (per viewer: MAGER IS MOOI -> a child's drawing)
            lx, lz = VEC[LINKS[kant]]
            if not W.leeg(wx + lx, y + 2, wz + lz) and W.leeg(wx + lx + dx, y + 2, wz + lz + dz):
                W.zet(wx + lx + dx, y + 2, wz + lz + dz, decor("poster", kant))
    if schoorsteen:
        a = h01(H.nr, 7) * 2 * math.pi
        sx, sz = int(math.floor(cx + (r - 1.6) * math.cos(a))), int(math.floor(cz + (r - 1.6) * math.sin(a)))
        W.vul(sx, y + 4, sz, sx, y + 7, sz, "cobblestone")
        W.zet(sx, y + 8, sz, "cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]")
    if binnen:
        W.zet(int(math.floor(cx)), y + 3, int(math.floor(cz)), LICHT_BINNEN)
        ix, iz = int(math.floor(cx - .5 * VEC[H.deur][0])), int(math.floor(cz - .5 * VEC[H.deur][1]))
        bx, bz = int(math.floor(cx)) - VEC[H.deur][0] * 2, int(math.floor(cz)) - VEC[H.deur][1] * 2
        W.zet(bx, y, bz, "barrel[facing=up,open=false]")
        lx, lz = VEC[LINKS[H.deur]]
        W.zet(bx + lx, y, bz + lz, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
        W.zet(bx + lx, y + 1, bz + lz, "spruce_pressure_plate[powered=false]")


# ================================================================================================== small things
def bank(W, x, y, z, kijkt, lang=3, langs=None):
    """a bench of stairs (seat faces `kijkt`: you sit looking that way), lang long, along the other axis."""
    langs = langs or LINKS[kijkt]
    dx, dz = VEC[langs]
    for i in range(lang):
        W.zet(x + dx * i, y, z + dz * i, trap("spruce", TEGEN[kijkt]))


def kelder(W, hx, hz, y, kamer=True):
    """a hidden cellar hatch (spruce trapdoor in the ground, a chalk flame = an unlit white candle next to it) over a ladder down into a
    3 x 3 cellar (x hx-1..hx+1, z hz..hz+2, 3 high). Returns the hatch's cell (the anchor: you knock on it)."""
    if kamer:
        W.vul(hx - 2, y - 7, hz - 1, hx + 2, y - 2, hz + 3, "cobblestone")
        W.vul(hx - 1, y - 6, hz, hx + 1, y - 6, hz + 2, "spruce_planks")
        W.vul(hx - 1, y - 5, hz, hx + 1, y - 3, hz + 2, None)
        W.vul(hx - 1, y - 2, hz, hx + 1, y - 2, hz + 2, "spruce_planks")
        W.vul(hx - 1, y - 3, hz - 1, hx + 1, y - 3, hz - 1, "stripped_spruce_log[axis=x]")
        for yy in range(y - 5, y - 1):
            W.zet(hx, yy, hz, "ladder[facing=south,waterlogged=false]")
        W.zet(hx + 1, y - 5, hz + 2, "barrel[facing=up,open=false]")
        W.zet(hx - 1, y - 5, hz + 2, "gray_carpet")
        W.zet(hx - 1, y - 5, hz + 1, "gray_carpet")
        W.zet(hx + 1, y - 5, hz + 1, decor("lampje", "north"))
        W.zet(hx + 1, y - 3, hz + 2, "light[level=9,waterlogged=false]")
    W.zet(hx, y - 1, hz, "spruce_trapdoor[facing=south,half=top,open=false,powered=false,waterlogged=false]")
    W.zet(hx + 1, y, hz - 1, "white_candle[candles=1,lit=false,waterlogged=false]")
    return hx, y, hz


def pomp(W, ax, az, y, nx, nz, groot=False):
    """the village pump on its Vadsleiding: a riser of pipe (light grey concrete: tint leiding) from the pipe down to the pump body,
    the decor pump (pumps while grey, flowers when freed) and a dry stone basin with the decor fountain. (ax, az) = the pipe's axis
    at the pump, (nx, nz) = the unit normal to the side where the pump stands. Returns dict of spots."""
    def p(a, b=0.0):
        tx, tz = -nz, nx
        return int(math.floor(ax + nx * a + tx * b)), int(math.floor(az + nz * a + tz * b))
    # pipe bottom/centre at the axis
    yb = None
    for yy in range(y + 1, y + 14):
        if "leiding" in W.get(int(math.floor(ax)), yy, int(math.floor(az))) or "gray_concrete" in W.get(int(math.floor(ax)), yy, int(math.floor(az))):
            yb = yy
            break
    yb = yb or y + 4
    yc = yb + 2
    # the basin first (its clearing must not eat the pump)
    br = 3.6 if groot else 2.6
    bx, bz = ax + nx * (5.2 + br), az + nz * (5.2 + br)
    W.cil(bx, bz, br + .6, y, y + 3, None)
    W.cil(bx, bz, br, y - 1, y - 1, "polished_andesite")
    W.cil(bx, bz, br, y, y, "stone_bricks", hol=1.0)
    W.zet(int(math.floor(bx)), y, int(math.floor(bz)), decor("fontein", naar(-nx, -nz)))
    rx, rz = p(3.2)
    W.vul(rx, y + 1, rz, rx, yc, rz, "light_gray_concrete")
    sx, sz = p(2.2)
    W.zet(sx, yc, sz, "light_gray_concrete")
    W.zet(rx, y, rz, "polished_andesite")
    W.zet(rx, y + 1, rz, "iron_block")
    kx, kz = p(4.2)
    W.zet(kx, y, kz, decor("pomp", naar(nx, nz)))
    vx, vz = p(5.2)
    W.zet(vx, y + 1, vz, "light_gray_concrete")
    return dict(pomp=p(4.2, 2.0), voet=p(4.2, -1.0), bekken=(int(math.floor(bx)), int(math.floor(bz))), naast=p(4.2, 1.0), richting=(nx, nz))


def bord(W, x, y, z, regels, muur=None, rot=0):
    W.bord(x, y, z, regels, hout="spruce", rot=rot, muur=muur)


def wegwijzer(W, x, y, z, borden):
    """a post with signs [(facing, lines)]: each sign on the post's side it faces."""
    W.vul(x, y, z, x, y + 3, z, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
    for i, (f, regels) in enumerate(borden):
        dx, dz = VEC[f]
        W.zet(x, y + 2 - (i // 4), z, "stripped_spruce_wood[axis=y]") if False else None
        W.bord(x + dx, y + 2 - (i // 4), z + dz, regels, hout="spruce", muur=f)
    W.zet(x, y + 2, z, "stripped_spruce_log[axis=y]")
    W.zet(x, y + 1, z, "stripped_spruce_log[axis=y]")


def vogelverschrikker(W, x, y, z, kijkt):
    """the Imperial scarecrow: a post, a purple coat (tint: grey), a white head, a too small golden crown."""
    W.vul(x, y, z, x, y + 1, z, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
    W.zet(x, y + 2, z, "purple_concrete")
    lx, lz = VEC[LINKS[kijkt]]
    W.zet(x + lx, y + 2, z + lz, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
    W.zet(x - lx, y + 2, z - lz, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
    W.zet(x, y + 3, z, "white_concrete")
    W.zet(x, y + 4, z, "light_weighted_pressure_plate[power=0]")


def boot(W, x, z, y, langs, gestut=False):
    """an upturned boat (7 long along `langs`, 3 wide): keel planks on top, the sides as upside-down stairs. gestut = propped up on two
    stumps so you can stand underneath (the cellar of Mageroord lies under one)."""
    dx, dz = VEC[langs]
    lx, lz = VEC[LINKS[langs]]
    y0 = y + 2 if gestut else y
    for i in range(-3, 4):
        bx, bz = x + dx * i, z + dz * i
        breed = 1 if abs(i) < 3 else 0
        for s in range(-breed, breed + 1):
            cx_, cz_ = bx + lx * s, bz + lz * s
            if s == 0:
                W.zet(cx_, y0 + 1, cz_, "spruce_planks" if abs(i) < 3 else trap("spruce", langs if i > 0 else TEGEN[langs], "top"))
            else:
                W.zet(cx_, y0, cz_, trap("spruce", LINKS[langs] if s < 0 else TEGEN[LINKS[langs]], "top"))
                W.zet(cx_, y0 + 1, cz_, plaat("spruce"))
        if abs(i) == 3 and breed == 0:
            W.zet(bx, y0, bz, trap("spruce", langs if i > 0 else TEGEN[langs], "top"))
    if gestut:
        for i in (-2, 2):
            W.vul(x + dx * i + lx * 1, y, z + dz * i + lz * 1, x + dx * i + lx * 1, y + 1, z + dz * i + lz * 1, "stripped_spruce_log[axis=y]")


def hooiberg(W, x, z, y):
    W.vul(x - 1, y, z - 1, x + 1, y, z + 1, "hay_block[axis=y]")
    W.vul(x, y + 1, z - 1, x, y + 1, z + 1, "hay_block[axis=z]")
    W.zet(x - 1, y + 1, z, "hay_block[axis=y]")


def lichtraster(W, maskfn, y_stand, stap=8):
    """invisible light (15) one block above the floor on a staggered grid (paths at light level 7 at night: grey is colour, not dark)."""
    n = 0
    x0, z0 = W.o[0], W.o[2]
    for i in range(0, W.s[0]):
        for k in range(0, W.s[2]):
            x, z = x0 + i, z0 + k
            if (x % stap) != 0 or ((z + (x // stap % 2) * (stap // 2)) % stap) != 0:
                continue
            if not maskfn(x, z):
                continue
            y = y_stand(x, z) if callable(y_stand) else y_stand
            if y is None:
                continue
            y = int(math.ceil(y))
            if W.leeg(x, y, z) and W.leeg(x, y + 1, z):
                W.zet(x, y + 1, z, LICHT)
                n += 1
    return n
