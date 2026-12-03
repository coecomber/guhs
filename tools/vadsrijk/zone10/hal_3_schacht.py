"""Zone 10, hall 3 Dieptal: De Lichtschacht (from terrace 94 up to De Platte Top, BESLOTEN B2) and De Platte Top (the flattened peak with the
thumbprint, three cold empty dragon nests, the treasure under a loose stone), VERHAAL10 9.1/9.4, BOUWPLAN10 7 (spiral stair with half steps +
liftkooi).

The land carved a round shaft (r 3.2) at (5075.5, -2903). Here it becomes a square well, 9 x 9 inside (x 5072..5080, z -2907..-2899): a stair
of 2 wide along the four walls (5 stair blocks per side, a 2 x 2 landing in every corner = 20 up per turn), a railing on the inner edge, and in the
middle (5 x 5) the liftkooi: a cage of iron bars at the bottom (stand 94) and at the top (stand 262), a chain and a winch wheel. At the top a
small shaft house closes the hole; its door looks at the thumbprint.
"""
import math

import vorm10 as V
import hal_3_kit as K

HW = K.HW
CX, CZ = 5076, -2903
Y0, YT = 94, V.PLATTE_TOP_Y          # stand at the bottom, stand on the plateau (262)
# the thumbprint: ~26 x 18 with ridges, 15 east-north-east of the shaft, long axis across the radius
DUIM = V.Frame(5089, -2912, -53.13)


def ring():
    """the stair ring in walking order (counter-clockwise seen from above), as (dx, dz, facing or None) for the OUTER lane; the inner lane is
    the same cell one step toward the middle."""
    r = []
    # corners at (+-4, +-4) (2 x 2 with the inner lane), sides from -2..2
    r.append(((-4, 4), None))
    for z in (2, 1, 0, -1, -2):
        r.append(((-4, z), "north"))
    r.append(((-4, -4), None))
    for x in (-2, -1, 0, 1, 2):
        r.append(((x, -4), "east"))
    r.append(((4, -4), None))
    for z in (-2, -1, 0, 1, 2):
        r.append(((4, z), "south"))
    r.append(((4, 4), None))
    for x in (2, 1, 0, -1, -2):
        r.append(((x, 4), "west"))
    return r


def binnen(dx, dz):
    """the inner-lane partner of an outer ring cell."""
    return (dx - (1 if dx == 4 else -1 if dx == -4 else 0), dz - (1 if dz == 4 else -1 if dz == -4 else 0))


def lichtschacht(B):
    W = B.W
    # the well: air inside 9 x 9 from 94 up to the plateau + 6 (the house), the rock skin closes it later
    W.vul(CX - 4, Y0, CZ - 4, CX + 4, YT + 4, CZ + 4, "air")
    # lift well floor at the bottom (the terrace rock) stays; the top hole is the house floor's hole
    r = ring()
    h = Y0
    t = 0
    stop = False
    trede = 0
    while not stop:
        for k, ((dx, dz), f) in enumerate(r):
            cellen = [(dx, dz)]
            hoek = f is None
            if hoek:
                # the 2 x 2 corner
                ix, iz = binnen(dx, dz)
                cellen = [(dx, dz), (ix, dz), (dx, iz), (ix, iz)]
            else:
                cellen = [(dx, dz), binnen(dx, dz)]
            if f is not None:
                h += 1
                trede += 1
            for (cx, cz) in cellen:
                x, z = CX + cx, CZ + cz
                if f is not None:
                    W.zet(x, h - 1, z, K.trap("spruce", f))
                elif h > Y0:
                    W.zet(x, h - 1, z, "spruce_planks")
                B.route.add((x, h, z))
            # the railing on the inner edge (next to the inner lane, toward the well)
            for (cx, cz) in cellen:
                for (ex, ez) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    qx, qz = cx + ex, cz + ez
                    if max(abs(qx), abs(qz)) == 2 and h > Y0 + 1:
                        W.zet(CX + qx, h, CZ + qz, "spruce_fence")
            if h >= YT:
                stop = True
                break
        t += 1
    B.notities.append(f"lichtschacht: {t} turns, {trede} stair blocks, top stand {h}")
    # the deck at the top: plank floor (y YT-1) over the ring cells of the last turn that lie low enough, and round the cage
    laatst = {}
    for (x, yy, z) in B.route:
        if abs(x - CX) <= 4 and abs(z - CZ) <= 4 and max(abs(x - CX), abs(z - CZ)) >= 3 and YT - 24 <= yy <= YT:
            laatst[(x, z)] = max(laatst.get((x, z), 0), yy)
    for (x, z), yy in laatst.items():
        if yy <= YT - 3:
            W.zet(x, YT - 1, z, "spruce_planks")
            B.route.add((x, YT, z))
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if max(abs(dx), abs(dz)) == 2:
                W.zet(CX + dx, YT - 1, CZ + dz, "spruce_planks")
                W.zet(CX + dx, YT, CZ + dz, "air")
    # lanterns on the shaft walls every 10 (on brackets in the wall: the skin is at |d| = 5)
    for y in range(Y0 + 8, YT, 10):
        for (cx, cz) in ((-5, 0), (5, 0), (0, -5), (0, 5)):
            W.zet(CX + cx, y, CZ + cz, "shroomlight")
    # the cage at the bottom (bars round the 3 x 3, open toward the terrace side east) and the top, chain and wheel
    for yb in (Y0, YT):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if max(abs(dx), abs(dz)) == 2 and not (dx == 2 and abs(dz) <= 1) and not (dx == -2 and abs(dz) <= 1 and yb == YT):
                    for y in (yb, yb + 1, yb + 2):
                        W.zet(CX + dx, y, CZ + dz, "iron_bars")
        W.vul(CX - 1, yb - 1, CZ - 1, CX + 1, yb - 1, CZ + 1, "iron_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]")
        W.vul(CX - 2, yb + 3, CZ - 2, CX + 2, yb + 3, CZ + 2, "spruce_slab[type=bottom,waterlogged=false]")
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                B.route.add((CX + dx, yb, CZ + dz))
    for y in range(Y0 + 4, YT - 1):
        W.zet(CX, y, CZ, "iron_chain[axis=y,waterlogged=false]")
    # fill under the bottom cage (the terrace rock) where the old round shaft dipped
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if W.lucht(CX + dx, Y0 - 1, CZ + dz):
                W.zet(CX + dx, Y0 - 1, CZ + dz, "stone")
    B.plek("zone10_lichtschacht", 5082, Y0, -2906)          # (the land's spot: the passage from terrace 94 into the shaft, inside the hall's oval)
    return h


def schachthuis(B):
    """the little house over the hole on De Platte Top (walls at |d| = 5..6? one ring at |d| = 5), roof, door toward the thumbprint."""
    W = B.W
    y0 = YT
    for dx in range(-5, 6):
        for dz in range(-5, 6):
            rand = max(abs(dx), abs(dz)) == 5
            if rand:
                for y in range(y0, y0 + 4):
                    hoek = abs(dx) == 5 and abs(dz) == 5
                    W.zet(CX + dx, y, CZ + dz, "stripped_spruce_log[axis=y]" if hoek else "cobblestone" if y == y0 else "spruce_planks")
                W.zet(CX + dx, y0 - 1, CZ + dz, "cobblestone")
    # roof: a low pyramid of spruce slabs/planks
    for k in range(0, 4):
        r = 6 - k
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if max(abs(dx), abs(dz)) == r:
                    W.zet(CX + dx, y0 + 4 + k, CZ + dz, "spruce_planks" if k < 3 else "spruce_slab[type=bottom,waterlogged=false]")
    W.vul(CX - 2, y0 + 7, CZ - 2, CX + 2, y0 + 7, CZ + 2, "spruce_planks")
    # windows
    for (dx, dz) in ((-5, 0), (0, -5), (0, 5)):
        W.zet(CX + dx, y0 + 2, CZ + dz, "glass_pane")
    # the door on the east side (toward the thumbprint), 3 wide opening at dx = 5
    for dz in (-1, 0, 1):
        W.zet(CX + 5, y0, CZ + dz, "air")
        W.zet(CX + 5, y0 + 1, CZ + dz, "air")
        W.zet(CX + 5, y0 - 1, CZ + dz, "stone_bricks")
        B.route.add((CX + 5, y0, CZ + dz))
    W.zet(CX + 4, y0 + 3, CZ + 0, K.lantaarn(True))
    # the winch wheel over the cage
    for k in range(20):
        a = k / 20 * 2 * math.pi
        W.zet(CX, round(y0 + 5 + 2.4 * math.sin(a)), round(CZ + 2.4 * math.cos(a)), "dark_oak_planks")
    W.zet(CX, y0 + 5, CZ, "dark_oak_log[axis=x]")
    for y in range(y0 + 3, y0 + 5):
        W.zet(CX, y, CZ, "iron_chain[axis=y,waterlogged=false]")


def duim_diepte(x, z):
    a, b = DUIM.l(x + .5, z + .5)
    e = (a / 13.0) ** 2 + (b / 9.0) ** 2
    if e >= 1:
        return 0
    if e > .80:
        return 1
    ring = math.sin(math.sqrt(e) * 9.0 * math.pi / 2) > .3
    return 1 + int(ring)


def platte_top(B):
    W = B.W
    pressed = []
    for x in range(int(DUIM.x) - 16, int(DUIM.x) + 17):
        for z in range(int(DUIM.z) - 16, int(DUIM.z) + 17):
            d = duim_diepte(x, z)
            if not d:
                continue
            top = None
            for y in range(YT + 3, YT - 6, -1):
                if not W.lucht(x, y, z):
                    top = y
                    break
            if top is None or top < YT - 3:
                continue
            # depth in HALF blocks (1 = a slab where the surface was, 2 = one block lower): walkable without a jump
            W.zet(x, top, z, "smooth_stone_slab[type=bottom,waterlogged=false]" if d == 1 else "air")
            if d == 2:
                W.zet(x, top - 1, z, "smooth_stone")
            pressed.append((x, top + (1 if d == 1 else 0), z))
    # the loose stone (treasure) and steentje 21 in the print, the lookout at its rim
    tx, tz = (round(v) for v in DUIM.w(-4, 2))
    ty = B.hoogte_nu(tx, tz, YT + 2, YT - 6)
    W.zet(tx, ty - 1, tz, "cobblestone")
    B.plek("zone10_schat_platte_top", tx, ty, tz)
    sx, sz = (round(v) for v in DUIM.w(5, -3))
    sy = B.hoogte_nu(sx, sz, YT + 2, YT - 6)
    B.plek("zone10_steentje_21", sx, sy, sz)
    ux, uz = (round(v) for v in DUIM.w(0, 11.5))
    uy = B.hoogte_nu(ux, uz, YT + 3, YT - 6)
    B.plek("zone10_platte_top", ux, uy, uz)
    # three cold empty dragon nests on the rim of the plateau: rings of bone, dark logs, a few "scales" (copper trapdoors)
    nesten = []
    for i, hoek in enumerate((200, 250, 305)):
        r = 22
        nx = round(CX + r * math.cos(math.radians(hoek)))
        nz = round(CZ - r * math.sin(math.radians(hoek)))
        ny = B.hoogte_nu(nx, nz, YT + 12, YT - 6)
        if ny is None:
            continue
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                d = math.hypot(dx, dz)
                gat = math.degrees(math.atan2(dz, dx)) % 360
                if 2.2 <= d <= 3.4 and not (hoek - 220 <= gat <= hoek - 160 or hoek + 140 <= gat <= hoek + 200):
                    q = (dx * 7 + dz * 3 + i) % 4
                    y = B.hoogte_nu(nx + dx, nz + dz, ny + 3, ny - 3) or ny
                    W.zet(nx + dx, y, nz + dz, ("bone_block[axis=y]", "stripped_dark_oak_log[axis=x]", "bone_block[axis=x]",
                                                "stripped_dark_oak_log[axis=z]")[q])
                elif d < 2.2:
                    y = B.hoogte_nu(nx + dx, nz + dz, ny + 3, ny - 3) or ny
                    W.zet(nx + dx, y - 1, nz + dz, "coarse_dirt")
        W.zet(nx + 1, ny, nz, "oxidized_copper_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]")
        W.zet(nx - 1, ny, nz + 1, "weathered_copper_trapdoor[facing=east,half=bottom,open=false,powered=false,waterlogged=false]")
        B.plek(f"zone10_drakennest_{i + 1}", nx, ny, nz)
        nesten.append((nx, ny, nz))
    B.notities.append(f"platte top: thumbprint {len(pressed)} cells at {DUIM.x:.0f},{DUIM.z:.0f}; nests {nesten}")
