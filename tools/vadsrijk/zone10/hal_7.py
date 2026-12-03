"""Zone 10 hall 7 De Grenspoort (BOUWPLAN10 2.8) and the gallery 6-7 (2.9), world-axis build on the land's hall (floor y 90).

  - De Grenspoort: the great gate in the passage (48 x 64), 3 thick (x 5644..5646), dark leaves with iron bands, an iron-bar
    transom above (grey daylight and the view to the Keizerrijk), the four ring locks (one big as a guh, three small) and the cat flap
    3 x 3 at the bottom: FREE AIR in the tiles (Z10Barrieres shuts it per player: box zone10_kattenluik +-1, y 90..92);
  - the castle shape of silhouette B, small: two round gate towers with cone roofs inside the passage, a crenellated lintel between;
    De Poorttoren (north tower): spiral stair to y 122, a corridor through the rock to a lookout with slits on the outer face
    (the Keizerrijk, the Burcht, the Oog);
  - the square inside: campfire (grey until hq08: the client), benches for the farewell, three refugee stalls, cold lamp posts;
  - the square outside (Keizer side, land made the ground y 90, radius 70): paving, the Vadsleidingen out of the mountain;
  - gallery 6-7: something every ~20 blocks (cold lamp posts, benches, chalk arrows, a little shrine with a sock), greyer.
"""
import math

import numpy as np

import adapter as A
from rvorm import trap, plaat
import binnen as N

Y = 90
LUIK = (5645, -2929)             # cat flap middle (anchor zone10_kattenluik, land)
DEUR = A.Mix(("polished_deepslate", 45), ("deepslate_tiles", 30), ("polished_blackstone_bricks", 25), seed=81)
TOREN = A.Mix(("stone_bricks", 40), ("andesite", 20), ("polished_andesite", 20), ("cobbled_deepslate", 10), ("tuff", 10), seed=82)
LICHT = "light[level=12,waterlogged=false]"


def vloer(W, x, z, y0, y1):
    """stand height at (x, z): the first non-air from y1 down to y0 with air above (a slab counts half: stand = its y)."""
    for y in range(y1, y0 - 1, -1):
        s = W.get(x, y, z)
        if s != "minecraft:air" and W.leeg(x, y + 1, z):
            return y + 1 if "type=bottom" not in s else y + .5
    return None


GF = None


def gf():
    global GF
    if GF is None:
        import vorm10 as V
        GF = V.Frame(V.UITGANG["x"], V.UITGANG["z"], V.UITGANG["kop"])
    return GF


def cellen(a0, a1, b0, b1):
    """world columns (x, z, a, b) whose middle lies in the gate frame box a0 <= a < a1, b0 <= b < b1 (a: into the hall, b: + = south)."""
    F = gf()
    pts = [F.w(a, b) for a in (a0, a1) for b in (b0, b1)]
    xs, zs = [p[0] for p in pts], [p[1] for p in pts]
    for x in range(int(min(xs)) - 1, int(max(xs)) + 2):
        for z in range(int(min(zs)) - 1, int(max(zs)) + 2):
            a, b = F.l(x + .5, z + .5)
            if a0 <= a < a1 and b0 <= b < b1:
                yield x, z, a, b


DA0, DA1 = 6.5, 9.5              # the door slab in the gate frame (the mountain face is at a = 4)


def poort(W, poortgang):
    # the door: every passage air cell of the slab, from the floor up (rotated with the passage, parallel to the face)
    for x, z, a, b in cellen(DA0, DA1, -25, 25):
        for y in range(Y, 160):
            if not W.leeg(x, y, z):
                continue
            if y >= 127:
                W.zet(x, y, z, "iron_bars" if 7.5 <= a < 8.5 else None)        # the transom: bars in the middle layer
            elif y == 126:
                W.zet(x, y, z, "polished_deepslate")
            elif (y - Y) % 8 == 7:
                W.zet(x, y, z, "iron_block")
            elif abs(b) < .55 or (abs(b) % 9) < .7:
                W.zet(x, y, z, "polished_blackstone")
            else:
                W.zet(x, y, z, DEUR)
    # the cat flap: free air (the contract shuts it per player; box = anchor +-1, y 90..92), approach cells free
    lx, lz = LUIK
    W.vul(lx - 1, Y, lz - 1, lx + 1, Y + 2, lz + 1, None)
    W.vul(lx - 2, Y, lz - 1, lx - 2, Y + 2, lz + 1, None)
    W.vul(lx + 2, Y, lz - 1, lx + 2, Y + 2, lz + 1, None)
    for x, z, a, b in cellen(DA1, DA1 + 1.1, -3.2, 3.2):
        if abs(b) >= 2.1:
            W.vul(x, Y, z, x, Y + 3, z, "polished_basalt[axis=y]")
        elif not (lx - 2 <= x <= lx + 2 and lz - 1 <= z <= lz + 1):
            W.zet(x, Y + 3, z, "polished_basalt[axis=y]")
    W.anker("zone10_kattenluik", lx, Y, lz, 90, "het kattenluik (vrije lucht; per speler dicht tot zone10_luik_open)")
    W.anker("zone10_steentje_19", 5643, Y, -2929, 90, "in het kattenluik, aan de binnenkant (gluurt)")
    W.anker("zone10_brief_krabbel", 5643, Y, -2930, 90, "brief krabbel in het kattenluik")

    # the four ring locks on the hall face: one big (as big as a guh) above the flap, three small round it
    def slot(cy, cb, r, ring="iron_block"):
        for x, z, a, b in cellen(DA1, DA1 + 1.05, cb - r - 1, cb + r + 1):
            for y in range(int(cy - r - 1), int(cy + r + 2)):
                d = math.hypot(y + .5 - cy, b - cb)
                if d <= r + .3:
                    W.zet(x, y, z, ring if d > r - 1.1 else ("black_concrete" if abs(b - cb) < .6 and y + .5 < cy + .6 else "polished_blackstone"))
    slot(Y + 8.5, 0, 3.4)
    slot(Y + 8.5, -9, 1.7, "gold_block")
    slot(Y + 8.5, 9, 1.7, "polished_andesite")
    slot(Y + 16.5, 0, 1.7, "light_gray_concrete")
    W.anker("zone10_ringslot", 5642, Y, -2930, 90, "voor de vier ringsloten")


def torens(W):
    """two round gate towers in front of the door (inside the passage), cone roofs, a crenellated lintel between them;
    the north one is De Poorttoren (spiral stair, then a corridor through the rock to a lookout with slits in the outer face)."""
    F = gf()
    for (bt, trap_) in ((-19.5, True), (19.5, False)):
        cx, cz = F.w(14.5, bt)
        r = 5.5
        W.cil(cx, cz, r, Y, 129, TOREN)
        W.cil(cx, cz, r + .7, 130, 131, "stone_bricks")
        for k in range(10):
            W.cil(cx, cz, max(.6, r + .5 - k * .62), 131 + k, 131 + k, "deepslate_tiles")
        ix, iz = int(math.floor(cx)), int(math.floor(cz))
        for y in (100, 112):
            for (dx, dz) in ((-5, 0), (0, -5), (0, 5)):
                W.zet(ix + dx, y, iz + dz, "light_gray_stained_glass_pane")
                W.zet(ix + dx, y + 1, iz + dz, "light_gray_stained_glass_pane")
        if trap_:
            W.cil(cx, cz, 3.9, Y, 127, None)
            N.wentel(W, ix, iz, Y, 123, rin=0, breed=3, mat="stone_bricks", pl=plaat("stone_brick"), hoek0=2)
            for y in range(Y + 3, 122, 4):
                W.zet(ix, y, iz, "sea_lantern")                                     # lamps in the newel
            W.vul(ix - 6, Y, iz - 1, ix - 3, Y + 2, iz + 1, None)                 # doorway on the hall side (west)
            W.vul(ix - 6, Y - 1, iz - 1, ix - 3, Y - 1, iz + 1, "polished_andesite")
            W.cil(cx, cz, 3.9, 123, 127, None)
            W.zet(ix, 125, iz, "sea_lantern")
            TOP = (ix, iz)
    # the lintel between the towers (in front of the door top), crenellated
    for x, z, a, b in cellen(DA1, DA1 + 2.6, -15, 15):
        W.vul(x, 124, z, x, 129, z, TOREN)
        W.zet(x, 126, z, "polished_andesite")
        if a > DA1 + 1.5 and (x + z) % 2 == 0:
            W.zet(x, 130, z, "stone_bricks")
    # the lookout: out of the tower top (north), through the rock along the face, a little room, slits in the outer face
    for x, z, a, b in cellen(12.0, 17.0, -29.5, -22.6):
        W.vul(x, 123, z, x, 126, z, None)
        W.zet(x, 122, z, "stone_bricks")
    for x, z, a, b in cellen(5.2, 17.0, -31.5, -26.5):
        W.vul(x, 123, z, x, 126, z, None)
        W.zet(x, 122, z, "polished_andesite")
    for x, z, a, b in cellen(3.0, 5.2, -31.5, -26.5):
        for y in (124, 125):
            if not W.leeg(x, y, z):
                W.zet(x, y, z, "iron_bars" if (x + z) % 2 else None)
    rx, rz = F.w(6.2, -29)
    W.anker("zone10_poorttoren", int(math.floor(rx)), 123, int(math.floor(rz)), 270, "De Poorttoren: door het schietgat het Keizerrijk")
    sx, sz = F.w(6.2, -30.8)
    W.anker("zone10_steentje_20", int(math.floor(sx)), 123, int(math.floor(sz)), 270, "boven in de poorttoren, kijkt naar het oosten")
    lx, lz = F.w(10, -31.2)
    W.zet(int(math.floor(lx)), 126, int(math.floor(lz)), LICHT)
    bx, bz = F.w(14, -26.8)
    W.zet(int(math.floor(bx)), 125, int(math.floor(bz)), LICHT)


def plein_binnen(W):
    """campfire, benches for the farewell, refugee stalls, lamp posts, the road from gallery 6-7."""
    kx, kz = 5592, -2945
    W.zet(kx, Y, kz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    W.vul(kx - 1, Y - 1, kz - 1, kx + 1, Y - 1, kz + 1, "polished_andesite")
    W.anker("zone10_kampvuur_grenspoort", kx, Y, kz, 90, "kampvuur De Grenspoort (grauw tot hq08)")
    # benches in a ring (stairs facing the fire), gaps on the axis
    for i in range(16):
        a = i / 16 * 2 * math.pi
        x, z = kx + round(5 * math.cos(a)), kz + round(5 * math.sin(a))
        if abs(math.cos(a)) > .92:
            continue
        f = "west" if math.cos(a) > .4 else "east" if math.cos(a) < -.4 else ("north" if math.sin(a) > 0 else "south")
        W.zet(x, Y, z, trap("polished_andesite", f))
    W.anker("zone10_afscheid", kx + 7, Y, kz, 90, "afscheid van het verzet, bij het kampvuur")
    W.anker("zone10_grenspoort", 5575, Y, -2950, 90, "De Grenspoort (hal)")
    W.anker("zone10_drukduim_poort", 5637, Y, -2921, 90, "Drukduim houdt de poort open (na hq08)")
    W.anker("zone10_klepje", 5641, Y, -2925, 90, "Luikwachter Klepje")
    W.anker("zone10_mand", 5641, Y, -2934, 90, "de mand met dekens bij het kattenluik (gs1)")
    W.zet(5640, Y, -2926, "spruce_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]")     # Klepje's little stool
    W.bord(kx - 7, Y, kz + 3, ["TOT ZIENS.", "TOT GAUW.", "TOT SOEP.", "- het verzet"], hout="spruce", rot=12)
    # three refugee stalls on the south side (empty until hq08)
    for i, (x, z) in enumerate(((5570, -2925), (5584, -2921), (5598, -2917))):
        kl = (("gray", "light_gray"), ("brown", "white"), ("light_gray", "cyan"))[i]
        for (dx, dz) in ((0, 0), (3, 0), (0, 2), (3, 2)):
            W.vul(x + dx, Y, z + dz, x + dx, Y + 2, z + dz, "spruce_fence")
        for dx in range(-1, 5):
            for dz in range(-1, 4):
                W.zet(x + dx, Y + 3, z + dz, f"{kl[(dx + 10) % 2]}_wool")
        W.vul(x, Y, z, x + 3, Y, z, "spruce_slab[type=top,waterlogged=false]")
        W.vul(x + 1, Y, z, x + 2, Y, z, "barrel[facing=up,open=false]")
    # cold lamp posts (grey light), and invisible light over the floor
    for (x, z) in ((5530, -2985), (5560, -2970), (5560, -2935), (5600, -2960), (5615, -2930), (5620, -2950)):
        W.vul(x, Y, z, x, Y + 2, z, "andesite_wall")
        W.zet(x, Y + 3, z, "sea_lantern")
        W.zet(x, Y + 4, z, "polished_andesite_slab[type=bottom,waterlogged=false]")


def weg(W, inhal):
    """paved road from gallery 6-7's mouth to the fire and the gate (7 wide), flush."""
    pts = [(5508, -3004), (5540, -2975), (5592, -2952), (5640, -2932)]
    for (ax, az), (bx, bz) in zip(pts[:-1], pts[1:]):
        L = int(math.hypot(bx - ax, bz - az)) + 1
        for i in range(L + 1):
            t = i / L
            x, z = ax + (bx - ax) * t, az + (bz - az) * t
            for dx in range(-3, 4):
                for dz in range(-3, 4):
                    d = dx * dx + dz * dz
                    if d > 11:
                        continue
                    X, Z = int(round(x + dx)), int(round(z + dz))
                    if gf().l(X + .5, Z + .5)[0] < DA1 + 3:
                        continue
                    if W.leeg(X, Y, Z) and W.get(X, Y - 1, Z) != "minecraft:air":
                        W.zet(X, Y - 1, Z, "stone_bricks" if d > 6 else "polished_andesite")


def galerij(W, G):
    """gallery 6-7: a lamp post pair, a bench, a chalk arrow or the sock shrine every ~20 blocks along the axis."""
    ax, az = G["A"]
    bx, bz = G["B"]
    L = math.hypot(bx - ax, bz - az)
    ux, uz = (bx - ax) / L, (bz - az) / L
    nx, nz = -uz, ux
    for k, s in enumerate(range(6, int(L) - 2, 18)):
        for kant in (-1, 1):
            x, z = round(ax + ux * s + nx * 11 * kant), round(az + uz * s + nz * 11 * kant)
            v = vloer(W, x, z, 70, 100)
            if v is None:
                continue
            y = math.ceil(v)
            W.vul(x, y, z, x, y + 2, z, "andesite_wall")
            W.zet(x, y + 3, z, "sea_lantern")
        x, z = round(ax + ux * (s + 9) + nx * 12), round(az + uz * (s + 9) + nz * 12)
        v = vloer(W, x, z, 70, 100)
        if v is not None:
            y = math.ceil(v)
            if k == 1:
                # the little shrine with a sock (a niche of stone, a candle, a white sock with a red heel)
                W.vul(x, y, z, x + 1, y + 2, z + 1, "stone_bricks")
                W.zet(x, y + 1, z, "white_wool")
                W.zet(x, y, z, "red_wool")
                W.zet(x + 1, y + 3, z + 1, "candle[candles=1,lit=true,waterlogged=false]")
            else:
                W.zet(x, y, z, trap("polished_andesite", "west" if nx > 0 else "east"))
                W.zet(x, y, z + 1, trap("polished_andesite", "west" if nx > 0 else "east"))
        x, z = round(ax + ux * (s + 4) - nx * 13), round(az + uz * (s + 4) - nz * 13)
        v = vloer(W, x, z, 70, 100)
        if v is not None:
            W.bord(x, math.ceil(v), z, ["GRENSPOORT >", "", "SOEP <", "(achter je)"] if k % 2 == 0 else ["NOG EVEN.", "Echt.", "", "- Knus"],
                   hout="spruce", rot=6)
    for s in range(-20, int(L) + 20, 6):
        for d in (-7, 0, 7):
            x, z = round(ax + ux * s + nx * d), round(az + uz * s + nz * d)
            v = vloer(W, x, z, 70, 100)
            if v is not None and W.leeg(x, math.ceil(v) + 1, z):
                W.zet(x, math.ceil(v) + 1, z, "light[level=15,waterlogged=false]")
    W.anker("zone10_gal_67", round((ax + bx) / 2), math.ceil(vloer(W, round((ax + bx) / 2), round((az + bz) / 2), 70, 100) or 84),
            round((az + bz) / 2), 45, "galerij 6-7")


def plein_buiten(W, plein):
    """the square on the Keizer side: paving rings, the Vadsleidingen out of the mountain, two lamp posts."""
    cx, cz = 5653, -2926
    for x in range(cx - 4, cx + 72):
        for z in range(cz - 72, cz + 72):
            if not plein(x, z, 68) or gf().l(x + .5, z + .5)[0] > 3.5:
                continue
            if W.get(x, Y - 1, z) == "minecraft:air" or not W.leeg(x, Y, z):
                continue
            d = math.hypot(x - cx, z - cz)
            if d < 30 or (d < 60 and int(d) % 6 == 0):
                W.zet(x, Y - 1, z, "polished_andesite" if int(d) % 6 else "stone_bricks")
    # the Vadsleidingen: three grey pipes out of the face, along the ground to the edge of the square
    for (z0, r) in ((cz - 34, 2.4), (cz - 27, 1.7), (cz + 30, 2.4)):
        yc = Y + r + .1
        pts = [(cx - 8.0, yc, z0 + .5), (cx + 58.0, yc, z0 + .5 + (z0 - cz) * .15), (cx + 63.0, Y - 3.0, z0 + .5 + (z0 - cz) * .16)]
        W.buis(pts, r, "light_gray_concrete")
        for s_ in range(-4, 58, 8):
            zz = z0 + .5 + (z0 - cz) * .15 * max(s_, 0) / 58
            W.buis([(cx + s_ + .2, yc, zz), (cx + s_ + .8, yc, zz)], r + .5, "polished_andesite")
            W.vul(cx + s_, Y - 1, int(zz) - 1, cx + s_, Y - 1, int(zz) + 1, "polished_andesite")
    for (x, z) in ((5662, -2940), (5662, -2912)):
        W.vul(x, Y, z, x, Y + 3, z, "andesite_wall")
        W.zet(x, Y + 4, z, "sea_lantern")


def licht(W, inhal):
    """route light (block light >= 7 everywhere on the floor, BOUWPLAN10 4.2): level 15 one above the floor every 7 blocks."""
    for x in range(5470, 5644, 7):
        for z in range(-3020, -2880, 7):
            if (inhal(x, z) or gf().l(x + .5, z + .5)[0] > DA1 + 1.5 and abs(gf().l(x + .5, z + .5)[1]) < 23)                     and W.leeg(x, Y + 1, z) and W.leeg(x, Y, z) and not W.leeg(x, Y - 1, z):
                W.zet(x, Y + 1, z, "light[level=15,waterlogged=false]")


def bouw(W, inhal, gal67, plein):
    import hal_6_maak as M
    import vorm10 as V
    G = [g for g in V.GAL if g["van"] == "pers"][0]
    poort(W, lambda x, z: bool(M.poortgang(x, z)))
    torens(W)
    plein_binnen(W)
    weg(W, inhal)
    galerij(W, G)
    plein_buiten(W, lambda x, z, r: bool(plein(x, z, r)))
    licht(W, inhal)
