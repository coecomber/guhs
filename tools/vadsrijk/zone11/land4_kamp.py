"""Zone 11 slice land4: Kamp Laatste Tree, De Grijpkazerne, De Duimtoren and the gate house of De Lange-Vingerpoort (BOUWPLAN11 2.4,
3.1, 3.2, 3.4; VERHAAL11 4.4, 6.4, 9.4; SPELEN11 10.3).
"""
import math

import numpy as np

import land4_kit as K
import lay11 as L
import vorm11 as V

ROTS = K.mix(("tuff", 3), ("cobbled_deepslate", 3), ("andesite", 2), ("stone", 2), ("deepslate", 1), seed=411)
KAZ = K.mix(("deepslate_bricks", 5), ("cracked_deepslate_bricks", 1), ("cobbled_deepslate", 2), ("polished_deepslate", 1), seed=412)
TOREN = K.mix(("polished_blackstone_bricks", 4), ("deepslate_tiles", 2), ("cracked_polished_blackstone_bricks", 1), ("deepslate_bricks", 2),
              seed=413)


def cel(x, z):
    return int(math.floor(x)), int(math.floor(z))


# ================================================================================================ Kamp Laatste Tree
def laatste_tree(W):
    _, _, cx, cz, R = L.LAATSTE_TREE
    y = K.stand(W, cx, cz, 130, 160)
    ux, uz = V.C[0] - cx, V.C[1] - cz
    n = math.hypot(ux, uz)
    ux, uz = ux / n, uz / n                       # towards the Burcht (the rock side)
    vx, vz = uz, -ux                              # sideways (north-east)
    # the rock: a pile of boulders on the inner edge, the tent leans on it
    rx, rz = cx + ux * 14.5, cz + uz * 14.5
    for (dx, dz, dy, r) in ((0, 0, 3, 6.5), (3.5 * vx, 3.5 * vz, 1, 5.0), (-4 * vx, -4 * vz, 0, 4.6), (2 * ux, 2 * uz, 7, 4.2),
                            (-2 * vx + 3 * ux, -2 * vz + 3 * uz, 9, 3.0)):
        W.bol(rx + dx, y + dy, rz + dz, r, ROTS, ry=r * .85, ruis=.18, seed=int(r * 7), ymin=y - 3)
    # the tent: a ridge tent of grey wool between the fire and the rock, open to the fire
    tx, tz = cx + ux * 7.0, cz + uz * 7.0
    th = math.degrees(math.atan2(-uz, ux))
    F = K.Frame(tx, tz, th)
    for (x, z, a, b) in F.cellen(-3.0, 3.0, -3.5, 3.5):
        h = 4 - abs(b)
        for yy in range(y, y + 5):
            dy = yy - y
            dak = dy <= h and dy >= h - 1.2
            if dak:
                W.zet(x, yy, z, "light_gray_wool" if int(b + 3.5) % 2 else "gray_wool")
            elif dy < h - 1.2 and a > 2.0:
                W.zet(x, yy, z, "gray_wool")                 # back wall against the rock
            elif dy < h - 1.2:
                W.zet(x, yy, z, None)
        W.zet(x, y - 1, z, "spruce_planks")
    bx, bz = cel(*F.w(1.0, 1.5))
    f_bed = F.kant("a")
    W.zet(bx, y, bz, f"gray_bed[facing={f_bed},occupied=false,part=head]")
    hx, hz = bx - K.RICHT[f_bed][0], bz - K.RICHT[f_bed][1]
    W.zet(hx, y, hz, f"gray_bed[facing={f_bed},occupied=false,part=foot]")
    kx, kz = cel(*F.w(1.5, -1.8))
    W.zet(kx, y, kz, "barrel[facing=up,open=false]")
    qx, qz = cel(*F.w(-1.5, 1.5))
    W.anker("zone11_bed_laatste_tree", qx, y, qz, 0, "bed in de tent (rustplek)")
    # the campfire with log seats round it
    vx_, vz_ = cel(cx + 6, cz - 1)          # (x >= 6240: the land's own test looks for 'fire' in the camp's chunk)
    W.zet(vx_, y, vz_, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    W.zet(vx_, y - 1, vz_, "cobbled_deepslate")
    for i in range(8):
        a = i * math.pi / 4
        sx, sz = cel(vx_ + .5 + 2.6 * math.cos(a), vz_ + .5 + 2.6 * math.sin(a))
        if (sx, sz) != (vx_, vz_):
            W.zet(sx, y - 1, sz, "cobblestone")
    for (dx, dz, ax) in ((0, -4, "x"), (-4, 0, "z"), (4, 0, "z")):
        for q in (-1, 0, 1):
            x_, z_ = (vx_ + q, vz_ + dz) if ax == "x" else (vx_ + dx, vz_ + q)
            if K.pas(W.get(x_, y, z_)):
                W.zet(x_, y, z_, K.plaat("spruce"))
    W.anker("zone11_kampvuur_laatste_tree", vx_, y, vz_, 0, "kampvuur Kamp Laatste Tree (hq13 doel 3)")
    # the soup kettle of the Aangever (r4_5) next to the fire
    W.zet(vx_ + 2, y, vz_ - 2, "cauldron")
    W.anker("zone11_aangever_4", vx_ + 3, y, vz_ - 2, 0, "Kamp Laatste Tree: de Aangever aan de soepketel")
    # the little shop: a stall with barrels and crates
    sx, sz = cel(cx + vx * 11.0, cz + vz * 11.0)
    f = K.kardinaal(cx - sx, cz - sz)
    dx, dz = K.RICHT[f]
    zx, zz = -dz, dx
    for q in (-2, -1, 0, 1, 2):
        W.zet(sx + zx * q, y, sz + zz * q, "barrel[facing=up,open=false]" if q % 2 == 0 else K.plaat("spruce", "top"))
        W.zet(sx + zx * q - dx * 2, y + 3, sz + zz * q - dz * 2, "brown_wool")
        W.zet(sx + zx * q - dx, y + 3, sz + zz * q - dz, "light_gray_wool")
        W.zet(sx + zx * q, y + 3, sz + zz * q, "brown_wool")
    for q in (-2, 2):
        W.vul(sx + zx * q - dx * 2, y, sz + zz * q - dz * 2, sx + zx * q - dx * 2, y + 2, sz + zz * q - dz * 2, "spruce_fence")
    W.anker("zone11_winkel_laatste_tree", sx + dx, y, sz + dz, 0, "het winkeltje van Kamp Laatste Tree (voor de toonbank)")
    # the Blubbadje (r4_3): a round tub sunk in the floor, still water
    bx, bz = cel(cx - 1.0, cz + 9.5)
    for dx_ in range(-2, 3):
        for dz_ in range(-2, 3):
            d = math.hypot(dx_, dz_)
            x_, z_ = bx + dx_, bz + dz_
            if d <= 1.2:
                W.zet(x_, y - 1, z_, "water[level=0]")
                W.zet(x_, y - 2, z_, "smooth_stone")
            elif d <= 2.3:
                W.zet(x_, y - 1, z_, "smooth_stone")
                W.zet(x_, y, z_, K.plaat("smooth_stone"))
    W.anker("zone11_badje", bx + 3, y, bz, 0, "het Blubbadje van Kamp Laatste Tree (r4_3)")
    W.anker("zone11_briefje_22", bx - 3, y, bz, 0, "briefje 22: bij het badje van Kamp Laatste Tree")
    W.anker("zone11_bolle", bx, y, bz + 3, 0, "Blub-oppas Bolle, bij het badje")
    W.anker("zone11_nogsteeds", vx_ - 3, y, vz_, 0, "Wachter Nogsteeds, bij het kampvuur, kijkt naar de trap")
    qx, qz = cel(*F.w(-4.5, -3.0))
    W.anker("zone11_piepvel", qx, y, qz, 0, "Graaf Piepvel (na de raid), voor de tent")
    W.anker("zone11_laatste_tree", cx, y, cz, 0, "Kamp Laatste Tree")
    return y


# ================================================================================================ De Grijpkazerne
def pijp_vrij_b(W, F, a0, a1, y0, y1):
    """the smallest b (in frame F, b > 0 side) of a Vadsleiding cell (body, bands, deck, rails, trestles) in the a range."""
    namen = [i for i, s in enumerate(W.pal) if any(q in s for q in ("leiding", "gray_concrete", "rail[", "smooth_stone_slab[type=top", "iron_bars"))
             or s == "minecraft:polished_andesite"]
    best = 99.0
    for (x, z, a, b) in F.cellen(a0, a1, 0, 40):
        i, k = x - W.o[0], z - W.o[2]
        if not (0 <= i < W.s[0] and 0 <= k < W.s[2]):
            continue
        col = W.v[i, y0 - W.o[1]:y1 - W.o[1], k]
        if np.isin(col, namen).any():
            best = min(best, b)
    return best


def kazerne(W):
    """A long stone shed against the castle ring: hanging cages on chains, hook racks, an open gate in the long wall, the great doors at the
    end towards the stair (shut: the story opens them per player), a gallery above the doors with a Grijperhaak holding the treasure."""
    thm = 206.0
    F = K.Frame(*V.P(175.0, thm), thm)
    vrij = pijp_vrij_b(W, F, -12, 13, 140, 168)
    B1 = min(19.0, vrij - 5.0)
    B0 = -21.0
    A0, A1 = -10.0, 10.0
    y = 146
    TOP = y + 12
    K.log(f"kazerne: pipe at b {vrij:.1f}, shed b {B0}..{B1}")
    # the mass between the back wall and the castle ring, up to the roof
    for (x, z, a, b) in F.cellen(-22.0, A0, B0, B1):
        r = math.hypot(x + .5 - V.C[0], z + .5 - V.C[1])
        if r < V.R_BURCHT - .5:
            continue
        dak = TOP + 1 + (A0 - a) * .3
        W.vul(x, y - 1, z, x, int(dak), z, KAZ)
    # shell: walls, floor, inside air
    for (x, z, a, b) in F.cellen(A0, A1, B0, B1):
        rand = a < A0 + 1 or a >= A1 - 1 or b < B0 + 1 or b >= B1 - 1
        dak = TOP + (A1 - a) * .25
        W.vul(x, y - 3, z, x, y - 1, z, KAZ)
        if rand:
            W.vul(x, y, z, x, int(dak), z, KAZ)
        else:
            W.vul(x, y, z, x, int(dak), z, None)
            W.zet(x, y - 1, z, "polished_deepslate" if int(a + b) % 5 else "cracked_deepslate_tiles")
            W.zet(x, int(dak) + 1, z, KAZ)
        # the roof: deepslate tile slabs/blocks (a brown roof once freed)
        W.zet(x, int(dak) + 2, z, "deepslate_tiles" if (dak % 1) < .5 else K.plaat("deepslate_tile"))
    # windows high in the long walls: slits with bars
    for bb in np.arange(B0 + 3, B1 - 2, 5.0):
        for (x, z, a, b) in F.cellen(A1 - 1, A1, bb, bb + 1):
            W.vul(x, y + 7, z, x, y + 9, z, "iron_bars")
    # the open gate in the long outer wall (no lock: nobody ever went in by himself), with half steps down to the tread outside
    gb0, gb1 = -9.0, -3.0
    for (x, z, a, b) in F.cellen(A1 - 1.2, A1 + .2, gb0, gb1):
        W.vul(x, y, z, x, y + 5, z, None)
        W.zet(x, y - 1, z, "polished_deepslate")
    for (x, z, a, b) in F.cellen(A1 - 1.2, A1 + .2, gb0 - 1, gb1 + 1):
        if b < gb0 or b >= gb1:
            W.vul(x, y, z, x, y + 6, z, "polished_deepslate")
    for (x, z, a, b) in F.cellen(A1 - 1.2, A1 + .2, gb0, gb1):
        W.zet(x, y + 6, z, "polished_blackstone_bricks")
    # outside the gate: a landing at 146 and stairs down to whatever the tread is (half steps, axis aligned, done below)
    gx, gz = cel(*F.w(A1 + 1.5, (gb0 + gb1) / 2))
    _trap_naar(W, gx, gz, y, F.kant("a"), breed=5)
    # inside: three rows of hanging cages (12), on chains from beams under the roof
    kooien = []
    for ia, aa in enumerate((-5.0, 0.0, 5.0)):
        for ib, bb in enumerate((-15.0, -8.0, -1.0, 6.0)):
            if bb + 3 > B1 - 2:
                continue
            cx_, cz_ = cel(*F.w(aa, bb))
            kooien.append((cx_, cz_))
    for i, (x, z) in enumerate(kooien, start=1):
        b0 = y + 1
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                W.zet(x + dx, b0, z + dz, K.plaat("dark_oak", "top"))
                W.zet(x + dx, b0 + 3, z + dz, K.plaat("dark_oak"))
                if dx or dz:
                    W.vul(x + dx, b0 + 1, z + dz, x + dx, b0 + 2, z + dz, "iron_bars")
                else:
                    W.vul(x, b0 + 1, z, x, b0 + 2, z, None)
        top = y + 1
        while top < TOP + 6 and K.pas(W.get(x, top + 4, z)):
            top += 1
        W.zet(x, b0 + 4, z, "iron_bars")              # (the shackle: the chain does not stand on the cage's walkable top)
        W.vul(x, b0 + 5, z, x, top + 3, z, "iron_chain[axis=y,waterlogged=false]")
        W.anker(f"zone11_kooi_{i}", x, b0 + 1, z, 0, f"hangkooi {i} van De Grijpkazerne (een gegrepen guh: hier staat hij)")
    # beams across under the roof
    for bb in (-15.0, -8.0, -1.0, 6.0):
        for (x, z, a, b) in F.cellen(A0 + 1, A1 - 1, bb - .5, bb + .5):
            yy = int(TOP + (A1 - a) * .25)
            W.zet(x, yy, z, "dark_oak_planks")
    # hook racks along the back wall: a rail of fence with hooks and chains (the Grijperhaken)
    for (x, z, a, b) in F.cellen(A0 + 1, A0 + 2, B0 + 2, B1 - 2):
        W.zet(x, y + 4, z, "stripped_dark_oak_log[axis=%s]" % ("x" if F.kant("b") in ("east", "west") else "z"))
        if int(b) % 3 == 0:
            W.zet(x, y + 3, z, "iron_chain[axis=y,waterlogged=false]")
            W.zet(x, y + 2, z, "lightning_rod[facing=down,powered=false,waterlogged=false]")
    hx, hz = cel(*F.w(A0 + 2.5, -12.0))
    W.anker("zone11_briefje_24", hx, y, hz, 0, "briefje 24: in een Grijperhaak bij De Grijpkazerne (het haakrek)")
    # a long table with benches, a weapon rack of hooks
    for (x, z, a, b) in F.cellen(-1.0, 1.0, 9.5, 15.5) if B1 > 16 else []:
        W.zet(x, y, z, K.plaat("dark_oak", "top"))
    # the great doors at the +b end, towards the stair (shut), with a gallery above them and the Grijperhaak
    for (x, z, a, b) in F.cellen(-4.5, 4.5, B1 - 1.2, B1 + .2):
        for yy in range(y, y + 9):
            band = yy in (y + 2, y + 6)
            W.zet(x, yy, z, "iron_block" if band else ("dark_oak_planks" if abs(a) > .6 else "polished_blackstone"))
    ex, ez = cel(*F.w(0.0, B1 + 1.0))
    W.anker("zone11_kazernedeur", ex, y, ez, 0, "de grote kazernedeuren (dicht; de quest opent ze per speler)")
    # the forecourt between the doors and the pipe: paved
    for (x, z, a, b) in F.cellen(-6.0, 6.0, B1 + .2, vrij - 2.5):
        if K.vloer(W, x, z, y - 3, y + 3) is not None:
            W.zet(x, y - 1, z, "polished_deepslate")
    # the Grijperhaak: a huge hook hanging from the wall top beside the doors; its curl comes down to the forecourt and holds the treasure
    hb = F.kant("b")
    sx_, sz_ = cel(*F.w(7.6, B1 + 1.2))
    W.vul(sx_, y + 6, sz_, sx_, TOP + 1, sz_, "iron_chain[axis=y,waterlogged=false]")
    W.vul(sx_, y, sz_, sx_, y + 5, sz_, "iron_block")
    kx_, kz_ = cel(*F.w(6.5, B1 + 1.2))
    if (kx_, kz_) == (sx_, sz_):
        kx_, kz_ = sx_ - K.RICHT[F.kant("a")][0], sz_ - K.RICHT[F.kant("a")][1]
    W.zet(kx_, y, kz_, "iron_block")
    W.zet(kx_, y + 1, kz_, None)
    tx_, tz_ = 2 * kx_ - sx_, 2 * kz_ - sz_
    W.zet(tx_, y + 1, tz_, "iron_bars")
    W.zet(tx_, y + 2, tz_, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    W.anker("zone11_schat_grijphaak", kx_, y + 1, kz_, 0, "schat: in de krul van de Grijperhaak naast de kazernedeur (na hq15)")
    mx, mz = cel(*F.w(0.0, -4.0))
    W.anker("zone11_kazerne", mx, y, mz, 0, "De Grijpkazerne, binnen (het midden van de loods)")
    qx, qz = cel(*F.w(3.0, -12.0))
    W.anker("zone11_manchego", qx, y, qz, 0, "Grijpsergeant Manchego, bij de kooien")
    return F, (B0, B1, A0, A1), y


def _trap_naar(W, x, z, y, f, breed=5):
    """outside a door at floor y facing f: a landing, then half steps down (or up) in direction f to the ground."""
    dx, dz = K.RICHT[f]
    zx, zz = -dz, dx
    h = breed // 2
    for q in range(-h, h + 1):
        W.vul(x + zx * q, y, z + zz * q, x + zx * q, y + 3, z + zz * q, None)
        W.zet(x + zx * q, y - 1, z + zz * q, "polished_deepslate")
        K.vul_onder(W, x + zx * q, z + zz * q, y - 2, "deepslate_bricks", 10)
    # going on: each next cell half a block towards the ground there
    cx_, cz_, lv = x, z, float(y)
    for k in range(1, 9):
        cx_, cz_ = cx_ + dx, cz_ + dz
        g = K.vloer(W, cx_, cz_, y - 8, y + 6)
        if g is None or abs(g - lv) <= .5:
            break
        lv += .5 if g > lv else -.5
        for q in range(-h, h + 1):
            xx, zz_ = cx_ + zx * q, cz_ + zz * q
            v = int(math.floor(lv))
            W.vul(xx, v, zz_, xx, v + 3, zz_, None)
            if lv % 1:
                W.zet(xx, v, zz_, K.plaat("polished_deepslate"))
            K.vul_onder(W, xx, zz_, v - 1 + (1 if lv % 1 else 0) - (0 if lv % 1 else 0), "deepslate_bricks", 10)


def _trap_op(W, x, z, y0, y1, F, B1):
    """a straight stair (axis aligned) from floor y0 to y1 beside the kazerne's end wall, then a landing onto the gallery."""
    f = F.kant("-a")             # climb along the end wall
    dx, dz = K.RICHT[f]
    zx, zz = -dz, dx
    # make sure the side is free: build from (x, z) going in direction f
    cx_, cz_ = x, z
    for k in range(y1 - y0):
        yy = y0 + k
        for q in (0, 1):
            xx, zz_ = cx_ + zx * q, cz_ + zz * q
            W.vul(xx, yy + 1, zz_, xx, yy + 3, zz_, None)
            W.zet(xx, yy, zz_, K.trap("polished_blackstone_brick", f))
            K.vul_onder(W, xx, zz_, yy - 1, "polished_blackstone_bricks", 14)
        cx_, cz_ = cx_ + dx, cz_ + dz
    for q in (0, 1):
        for e in (0, 1):
            xx, zz_ = cx_ + zx * q + dx * e, cz_ + zz * q + dz * e
            W.vul(xx, y1, zz_, xx, y1 + 3, zz_, None)
            W.zet(xx, y1 - 1, zz_, "polished_blackstone_bricks")
            K.vul_onder(W, xx, zz_, y1 - 2, "polished_blackstone_bricks", 14)
    return cx_, cz_


# ================================================================================================ De Duimtoren
def duimtoren(W):
    """a round tower next to De Duimpoort: a door at the foot, a round stair of half steps inside, an open top with merlons (lookout after
    hq16: the Burcht, the Keizer's back)."""
    r_, th_, R = L.DUIMTOREN
    cx, cz = V.P(r_, th_)
    y = K.stand(W, cx, cz, 140, 160)
    RT, TOP = 6.5, y + 34
    W.cil(cx, cz, RT, y - 4, TOP - 1, TOREN)
    W.cil(cx, cz, RT + .8, TOP - 1, TOP - 1, "polished_blackstone_bricks")
    # merlons
    for i in range(16):
        a = 2 * math.pi * i / 16
        if i % 2 == 0:
            W.zet(cx + (RT + .3) * math.cos(a), TOP, cz + (RT + .3) * math.sin(a), "polished_blackstone_bricks")
            W.zet(cx + (RT + .3) * math.cos(a), TOP + 1, cz + (RT + .3) * math.sin(a), "polished_blackstone_brick_slab[type=bottom,waterlogged=false]")
        else:
            W.zet(cx + (RT + .3) * math.cos(a), TOP, cz + (RT + .3) * math.sin(a), "polished_blackstone_brick_wall")
    # the top floor (stand TOP), air above it
    W.cil(cx, cz, RT - .4, TOP, TOP + 4, None)
    # the door: towards De Duimpoort side (the stair top)
    gx, gz = V.poort(4)[0]
    da = math.atan2(gz - cz, gx - cx)
    hoek_in = math.degrees(da)
    for q in np.arange(RT - 1.6, RT + .6, .5):
        for w_ in (-1, 0, 1):
            x_ = cx + q * math.cos(da) - w_ * math.sin(da)
            z_ = cz + q * math.sin(da) + w_ * math.cos(da)
            W.vul(x_, y, z_, x_, y + 2, z_, None)
            W.zet(x_, y - 1, z_, "polished_blackstone_bricks")
    # the stair inside: from y to TOP, ending under the open top
    eind = K.helix(W, cx, cz, y, TOP, hoek_in, "polished_blackstone_bricks", K.plaat("polished_blackstone_brick"), r0=2.3, r1=5.4, per=6.0)
    # slits
    for yy in range(y + 6, TOP - 2, 7):
        for i in range(4):
            a = da + math.pi / 4 + i * math.pi / 2
            W.zet(cx + (RT - .4) * math.cos(a), yy, cz + (RT - .4) * math.sin(a), "iron_bars")
            W.zet(cx + (RT - .4) * math.cos(a), yy + 1, cz + (RT - .4) * math.sin(a), "iron_bars")
    # lookout anchor on the top, on the side of the Burcht
    ka = math.atan2(V.C[1] - cz, V.C[0] - cx)
    W.anker("zone11_duimtoren", int(math.floor(cx + 3.5 * math.cos(ka))), TOP, int(math.floor(cz + 3.5 * math.sin(ka))), 0,
            "De Duimtoren: uitkijkpunt na hq16 (de Burcht, de rug van de Keizer)")
    W.anker("anker_duimtoren_deur", int(math.floor(cx + (RT + 1.5) * math.cos(da))), y, int(math.floor(cz + (RT + 1.5) * math.sin(da))), 0,
            "voor de deur van De Duimtoren")
    return TOP


# ================================================================================================ De Lange-Vingerpoort (Muur 3)
LETTERS = {"I": ["XXX", ".X.", ".X.", ".X.", "XXX"], "V": ["X...X", "X...X", ".X.X.", ".X.X.", "..X.."]}


def emblemen_poort(W, n, F, a_voor, yc, r_kern, stijl, tekst, cijfer):
    """the emblem relief in the ring setting's middle (r < r_kern on the front layer a_voor-1..a_voor), the Roman numeral under the
    panel, and the decor ring setting (vatting_n) floating just in front."""
    for (x, z, a, b) in F.cellen(a_voor - 1.0, a_voor, -r_kern - 1, r_kern + 1):
        for yy in range(int(yc - r_kern - 1), int(yc + r_kern + 2)):
            d = math.hypot(yy + .5 - yc, b)
            if d > r_kern - .3:
                continue
            if stijl == "kaas":          # a wedge of cheese with holes
                top = yc + 3.0 - (b + 4.5) * .55
                wig = (-4.5 <= b <= 4.5) and (yc - 3.0 <= yy + .5 <= top)
                gat = wig and ((round(b) in (-2, 1) and int(yy - yc) in (-1, 0)) or (round(b) == 3 and int(yy - yc) == -2))
                W.zet(x, yy, z, "polished_blackstone" if not wig else ("cobbled_deepslate" if gat else "smooth_stone"))
            else:                        # a thumbprint: whorls of light and dark stone
                e = math.hypot(b / .78, yy + .5 - yc + .6)
                W.zet(x, yy, z, "smooth_stone" if int(e + .5) % 2 == 0 else "polished_blackstone")
    # the numeral: light stone, one proud of the face, 5 high, under the ring (bitmaps per face column: the face may be diagonal)
    y0 = int(yc - r_kern - 9)
    for i, (letter, bc) in enumerate(cijfer):
        kaart = LETTERS[letter]
        w = len(kaart[0])
        for (x, z, a, b) in F.cellen(a_voor, a_voor + 1.0, bc - w / 2 - .5, bc + w / 2 + .5):
            c = int(math.floor(b - bc + w / 2))          # column 0 = the viewer's left (he faces -a: his left is -b)
            if not 0 <= c < w:
                continue
            for k in range(5):
                if kaart[4 - k][c] == "X":
                    W.zet(x, y0 + k, z, "polished_andesite")
    vx, vz = cel(*F.w(a_voor + 1.5, 0))
    W.zet(vx, int(yc) - 4, vz, K.decor(f"vatting_{n}", n, F.kant("a")))


def lange_vingerpoort(W):
    n = 3
    (px, pz), th = V.poort(n)
    F = K.Frame(px, pz, th)
    M = V.MUUR[n]
    top = V.muur_top(n)
    yc = top + 7
    emblemen_poort(W, n, F, M["d"] / 2 + 4, yc, 6.4, "kaas", "DE LANGE-VINGERPOORT", [("I", 3.0), ("I", 0.0), ("I", -3.0)])
    vx_, vz_ = cel(*F.w(M["d"] / 2 + 8.5, 0.0))
    W.anker("zone11_vatting_3", vx_, K.stand(W, vx_, vz_, 118, 135) or 125, vz_, 0, "onder de ringvatting van De Lange-Vingerpoort (buiten)")
    deur = (6104, 125, -3517)
    W.zet(deur[0], deur[1], deur[2], K.decor(f"poortdeur_{n}", n, F.kant("a")))
    # the bands on the gate towers (grey / the ring's colour once the gate is open)
    for s_ in (-1, 1):
        bx, bz = cel(*F.w(M["d"] / 2 + 6.5, s_ * 15.5))
        W.zet(bx, top + 3, bz, K.decor("torenbaan", n, F.kant("a")))
    # name plates at eye level on the gate towers, both sides of the wall
    vloer = 125
    for s_, regels in ((1, ["DE LANGE-", "VINGERPOORT", "III", "(Muur 3)"]), (-1, ["Keizersring van", "de Lange Vinger", "(Brie van Bluf)", ""])):
        bx, bz = cel(*F.w(M["d"] / 2 + 6.5, s_ * 11.0))
        if K.pas(W.get(bx, vloer + 1, bz)):
            W.bord(bx, vloer + 1, bz, regels, hout="dark_oak", muur=F.kant("a"))
    for s_ in (1, -1):
        bx, bz = cel(*F.w(-M["d"] / 2 - 4.5, s_ * 11.0))
        if K.pas(W.get(bx, 129, bz)):
            W.bord(bx, 129, bz, ["DE LANGE-", "VINGERPOORT", "", "omhoog: de trap"] if s_ > 0 else ["De Hongertrappen", "", "duizend treden", ""],
                   hout="dark_oak", muur=F.kant("-a"))


# ================================================================================================ the draisine stop of ring IV
HALTE = (6185, 153, -3679)          # the platform cell next to the noordwest pipe's track (rail y 153 at x 6184..6186, z -3678)


def draisine_halte(W):
    """(rijden's request) a stop on the noordwest Vadsleiding where the path from Kamp Laatste Tree passes under it (r ~191, th 169):
    a platform at track height on the pipe's north shoulder (x 6184..6186) and a straight stair of half steps down to the tread to the
    north (axis aligned, west of the path, so the path under the pipe stays free)."""
    hx, hy, hz = HALTE
    for x in range(hx - 1, hx + 2):
        for z in range(hz - 3, hz + 1):
            W.vul(x, hy, z, x, hy + 3, z, None)
            W.zet(x, hy - 1, z, "polished_andesite")
            K.vul_onder(W, x, z, hy - 2, "polished_andesite", 16)
    # the stair: from the platform's north edge down to y 142, going north
    z0 = hz - 4
    for k in range(hy - 142):
        z = z0 - k
        y = hy - 1 - k
        for x in range(hx - 1, hx + 2):
            W.vul(x, y + 1, z, x, y + 3, z, None)
            W.zet(x, y, z, K.trap("polished_andesite", "south"))
            K.vul_onder(W, x, z, y - 1, "polished_andesite", 16)
    W.anker("zone11_draisine_laatste_tree", hx, hy, hz - 1, 0, "de halte van ring IV op de noordwestbuis (de gratis draisine van Kamp Laatste Tree)")
    return [["trap", hx, hy, hz]]


def bouw(W):
    laatste_tree(W)
    W.halte4 = draisine_halte(W)
    kazerne(W)
    duimtoren(W)
    lange_vingerpoort(W)
