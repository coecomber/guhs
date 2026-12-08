"""Zone 11 land3: the special places of Grauwhoven (BOUWPLAN11 2.3, 3, VERHAAL11 4.3/6.3/7/9, SPELEN11 2.3/8.3/8.4).

bouw(B, HZ)      before the houses: De Lange-Vingerpoort's decor, Het Grote Loket, Het Stempelpaleis (rotunda = De Stempelkolos' hall,
                 the archive 30 high, the roof), Plein van de Wachtrij (zigzag queue, the Keizer's statue), De Omroeptoren (100 high,
                 landings every 20, Halloumi's button room, the big toeter), the bakery + De Kleurkelder, the school, Mrs Pommel's
                 house, three poster squares (regraded flat discs, r 14), the draisine stop by De Kleurkelder; every one reserves its
                 columns (B.vrij) so no city house stands there
na_huizen(B, HZ) after the houses: the bakery's shop and cellar stair, Krabbel's roof route, the anchors of the story (exact or
                 snapped to the nearest reachable stand cell), the Kinderbriefjes 15-21
schrijf_json     plekken/land3.json (anchors, areas)
"""
import json
import math
import os

import numpy as np

import land3_basis as LB
from land3_basis import NX, NZ, X0, Z0, Y0, KL, log, DIR, TEGEN, facing_van
import land3_stad as ST

import binnen as N   # zone 8 kit (trap_recht, kroon, ...)

POORT3 = None
TROEP = {}           # things the later steps need (positions)

# 3 x 5 letters for the floor of the stamp hall
FONT = {
    "A": ["010", "101", "111", "101", "101"], "F": ["111", "100", "110", "100", "100"], "G": ["011", "100", "101", "101", "011"],
    "E": ["111", "100", "110", "100", "111"], "W": ["101", "101", "101", "111", "101"], "Z": ["111", "001", "010", "100", "111"],
    "N": ["101", "111", "111", "111", "101"],
}


def lj():
    return json.load(open(os.path.join(LB.ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land.json"),
                          encoding="utf-8"))


def hoek_naar(x0, z0, x1, z1):
    """direction angle (0 = east, 90 = north) from (x0, z0) to (x1, z1)."""
    return math.degrees(math.atan2(-(z1 - z0), x1 - x0)) % 360


def pol(cx, cz, d, psi):
    t = math.radians(psi)
    return cx + d * math.cos(t), cz - d * math.sin(t)


def hdiff(a, b):
    return (a - b + 180) % 360 - 180


def doos_masker(B, x1, z1, x2, z2):
    return (B.X >= x1) & (B.X < x2 + 1) & (B.Z >= z1) & (B.Z < z2 + 1)


def ring_masker(B, cx, cz, d0, d1, psi0=None, half=None):
    d = np.hypot(B.X - cx, B.Z - cz)
    m = (d >= d0) & (d <= d1)
    if psi0 is not None:
        psi = np.degrees(np.arctan2(-(B.Z - cz), B.X - cx)) % 360
        m &= np.abs((psi - psi0 + 180) % 360 - 180) <= half
    return m


def eerste_lucht(B, x, y, z, ux, uz, max_=14):
    """step from (x, z) along (ux, uz) until the cell at y is air: -> (cx, cz) of the first air cell, or None."""
    for s in np.arange(0, max_, .5):
        cx, cz = math.floor(x + ux * s), math.floor(z + uz * s)
        if B.W.get(cx, y, cz) == "minecraft:air":
            return cx, cz
    return None


# ================================================================================================== De Lange-Vingerpoort (gate 3)
def poort3(B):
    """the gate's per-viewer parts (kleur's decor): the ring setting (vatting_3), the doors (poortdeur_3), the tower bands; the Roman
    numeral III in stone under the setting and the name on signs at eye level."""
    W = B.W
    p = lj()["poorten"]["zone11_poort3"]
    th = p["hoek"]
    ux, uz = LB.richting(th)
    f = facing_van(ux, uz)
    F = LB.Frame(p["deur"][0] + .5, p["deur"][2] + .5, th)
    vx, vy, vz = p["vatting"]
    c = eerste_lucht(B, vx + .5, vy, vz + .5, ux, uz)
    if c:
        B.decor(c[0], vy - 4, c[1], "vatting_3", f, ring=3)
        TROEP["vatting"] = (c[0], vy, c[1])
    dx, dy, dz = p["deur"]
    B.decor(dx, dy, dz, "poortdeur_3", f, ring=3)
    # the Roman numeral: three bars with a top and a bottom bar, 1 block proud of the panel, under the setting
    yb = vy - 9 - 7
    for b in range(-3, 4):
        for y in range(yb, yb + 7):
            bar = b in (-2, 0, 2) or y in (yb, yb + 6)
            if not bar:
                continue
            x, z = F.w(0, b)
            q = eerste_lucht(B, x, y, z, ux, uz)
            if q:
                W.zet(q[0], y, q[1], "minecraft:polished_blackstone")
    # the tower bands (torenbaan) on the two gate towers and the name signs beside the passage
    br = p["breed"] / 2
    for s in (-1, 1):
        x, z = F.w(-4, s * (br + 6.5))
        q = eerste_lucht(B, x, 162, z, ux, uz, 20)
        if q:
            B.decor(q[0], 162, q[1], "torenbaan", f, ring=3)
        x, z = F.w(-4, s * (br + 2))
        q = eerste_lucht(B, x, dy + 2, z, ux, uz, 20)
        if q:
            W.bord(q[0], dy + 2, q[1], ["De Lange-", "Vingerpoort", "III", ""], hout="dark_oak", muur=f)
    bx, bz = LB.L.poort_buiten(3)
    B.anker("zone11_vatting_3", bx, LB.V.MUUR_VOET[3] - 3, bz)


# ================================================================================================== Het Grote Loket
LOKET = (6175, -3330)


def loket(B):
    W = B.W
    cx, cz = LOKET
    y = 116
    up = hoek_naar(cx, cz, *LB.V.C)                 # the uphill side (towards the Schaal): the building stands there
    D0, D1 = 21, 27.5
    bouw = ring_masker(B, cx, cz, D0 - .5, D1, up, 104) & B.M
    B.vrij |= ring_masker(B, cx, cz, 0, D1 + 1.5)
    B.kolom(bouw, Y0 + 2, y - 1, "minecraft:stone_bricks")
    B.kolom(bouw, y, y + 3, "minecraft:polished_andesite")
    B.kolom(bouw, y + 4, y + 11, "minecraft:white_concrete")
    B.kolom(bouw, y + 4, y + 4, "minecraft:stone_bricks")
    B.kolom(bouw, y + 11, y + 12, "minecraft:polished_andesite")
    rand = bouw & ~ring_masker(B, cx, cz, D0 + .6, D1 - 1.1, up, 102)
    B.kolom(rand, y + 13, y + 13, "minecraft:stone_brick_wall")
    # upper windows on the plaza side
    for psi in np.arange(up - 100, up + 101, 4.0):
        x, z = pol(cx, cz, D0 - .2, psi)
        for yy in (y + 6, y + 7, y + 10):
            if yy == y + 10:
                continue
            W.zet(x, yy, z, ST.RAAM)
            x2, z2 = pol(cx, cz, D0 + .9, psi)
            W.zet(x2, yy, z2, ST.ACHTER_RAAM)
    # 20 hatches on 22 slots (the two next to the main one stay blank: the counter and the staff door)
    slots = [up + (k - 10.5) * 8.6 for k in range(22)]
    hoofd = 10
    nummer = 0
    for k, psi in enumerate(slots):
        if k in (hoofd - 1, hoofd + 1):
            continue
        nummer += 1
        x, z = pol(cx, cz, D0 + .2, psi)
        fx, fz = math.floor(x), math.floor(z)
        f = facing_van(cx - x, cz - z)
        ddx, ddz = DIR[f]
        if k == hoofd:
            TROEP["loket_hoofd"] = (fx, fz, f, nummer)
            continue
        W.zet(fx, y + 1, fz, ST.RAAM)
        W.zet(fx, y + 2, fz, ST.RAAM)
        W.zet(fx - ddx, y + 1, fz - ddz, ST.ACHTER_RAAM)
        W.zet(fx - ddx, y + 2, fz - ddz, ST.ACHTER_RAAM)
        W.zet(fx + ddx, y, fz + ddz, "minecraft:smooth_stone_slab[type=top,waterlogged=false]")
        W.bord(fx + ddx, y + 3, fz + ddz, [f"LOKET {nummer}", "GESLOTEN", "", ""], hout="spruce", muur=f)
    # the main hatch: the open booth behind it, the counter (5 wide), the staff door, the bell of the Stempelspel
    fx, fz, f, nr = TROEP["loket_hoofd"]
    ddx, ddz = DIR[f]
    sx, sz = DIR[N.LOOP[f]]                           # along the face (to the right when you look in direction f)
    booth = ring_masker(B, cx, cz, D0 + .6, D1 - 2.2, slots[hoofd], 13)
    B.kolom(booth, y, y + 3, None)
    W.zet(fx, y + 1, fz, None)
    W.zet(fx, y + 2, fz, None)
    W.zet(fx, y, fz, "minecraft:polished_andesite")
    for q in range(-2, 3):
        W.zet(fx + ddx + sx * q, y, fz + ddz + sz * q, "minecraft:polished_andesite")
        W.zet(fx + ddx + sx * q, y + 1, fz + ddz + sz * q, None)
    for q in (-1, 1):
        W.zet(fx + sx * q, y + 1, fz + sz * q, None)        # a wide hatch: three cells open over the counter
    # staff door: 4 cells to the left along the face, into the booth
    dfx, dfz = fx - sx * 4, fz - sz * 4
    for yy in (y, y + 1):
        W.zet(dfx, yy, dfz, None)
        W.zet(dfx - ddx, yy, dfz - ddz, None)
    W.zet(dfx + ddx, y - 1, dfz + ddz, "minecraft:polished_andesite", keep=True)
    W.bord(dfx + ddx, y + 2, dfz + ddz, ["Personeel", "", "", ""], hout="spruce", muur=f)
    W.bord(fx + ddx, y + 3, fz + ddz, [f"LOKET {nr}", "OPEN", "Volgende!", ""], hout="spruce", muur=f)
    W.zet(fx + ddx - sx * 2, y + 1, fz + ddz - sz * 2, f"guhs:vr_zone11_spel_loketbel[facing={f}]")
    W.zet(fx - ddx * 2, y + 3, fz - ddz * 2, "minecraft:light[level=13,waterlogged=false]")
    stand = (fx + 2 * ddx, y, fz + 2 * ddz)
    B.anker("zone11_stempelspel", *stand)
    B.anker("zone11_loketraam", *stand)
    B.anker("zone11_leerdammer", fx - 2 * ddx, y, fz - 2 * ddz)
    B.anker("zone11_loketbel", fx + ddx - sx * 2, y + 1, fz + ddz - sz * 2)
    # benches: a row of spruce stairs on an arc in front of the hatches (sit facing the hatches), gaps every fourth
    for j, psi in enumerate(np.arange(up - 60, up + 61, 3.0)):
        if j % 5 == 4:
            continue
        x, z = pol(cx, cz, 10.5, psi)
        g = facing_van(cx - x, cz - z)
        if W.get(x, y, z) == "minecraft:air":
            W.zet(x, y, z, f"minecraft:spruce_stairs[facing={g},half=bottom,shape=straight,waterlogged=false]")
    B.anker("zone11_loket", cx, y, cz)
    bx, bz = pol(cx, cz, 9.2, up + 64)
    B.anker("zone11_briefje_16", bx, y, bz)
    sx_, sz_ = pol(cx, cz, D0 - .8, up)
    W.bord(sx_, y + 9, sz_, ["HET GROTE", "LOKET", "", ""], hout="spruce", muur=facing_van(cx - sx_, cz - sz_))
    TROEP["loket_up"] = up


# ================================================================================================== Het Stempelpaleis
PALEIS = (6015, -3640)
ARCH = (5992, -3618, 6038, -3564)       # the archive's outer box (x1, z1, x2, z2)


def tekst_vloer(B, woord, cx, cz, y, mat):
    """letters of 3 x 5 on the floor (row y = the floor block), reading from the south (x grows to the east)."""
    w = len(woord) * 4 - 1
    x0 = cx - w // 2
    for n, ch in enumerate(woord):
        g = FONT[ch]
        for r_, rij in enumerate(g):
            for c_, v in enumerate(rij):
                if v == "1":
                    B.W.zet(x0 + n * 4 + c_, y, cz - 2 + r_, mat)


def paleis(B):
    W = B.W
    cx, cz = PALEIS
    F = 113
    B.vrij |= B.schijf(cx, cz, 38) | doos_masker(B, ARCH[0] - 2, ARCH[1], ARCH[2] + 2, ARCH[3] + 2)
    # the rotunda (the stamp hall): interior r 18, walls to 20.5, air 113..128
    d = np.hypot(B.X - cx, B.Z - cz)
    rot = (d <= 20.5) & B.M
    B.kolom(rot, Y0 + 2, F - 1, "minecraft:stone_bricks")
    B.kolom(rot, F, F + 4, "minecraft:stone_bricks")
    B.kolom(rot, F + 5, F + 15, "minecraft:white_concrete")
    B.kolom(rot, F + 16, F + 17, "minecraft:polished_andesite")
    for (yy, rr) in ((F + 18, 19.5), (F + 19, 16.5), (F + 20, 13), (F + 21, 9), (F + 22, 4.5)):
        B.kolom((d <= rr) & B.M, yy, yy, "minecraft:deepslate_tiles")
    binnen = (d <= 18.4) & B.M
    B.kolom(binnen, F, F + 15, None)
    B.kolom(binnen, F - 1, F - 1, "minecraft:polished_andesite")
    tekst_vloer(B, "AFGEWEZEN", cx, cz, F - 1, "minecraft:polished_blackstone")
    # pilasters and high windows
    for psi in range(0, 360, 12):
        x, z = pol(cx, cz, 20.2, psi + 6)
        W.vul(x, F + 5, z, x, F + 15, z, "minecraft:polished_andesite")
        for yy in range(F + 9, F + 14):
            x1, z1 = pol(cx, cz, 20.2, psi)
            x2, z2 = pol(cx, cz, 19.1, psi)
            W.zet(x1, yy, z1, "minecraft:gray_stained_glass_pane[east=false,north=false,south=false,waterlogged=false,west=false]")
            W.zet(x2, yy, z2, None)
    # the iron arm of the stamp: a cross of iron under the ceiling, a hub and a chain
    for t in range(-17, 18):
        W.zet(cx + t, F + 15, cz, "minecraft:iron_block")
        W.zet(cx, F + 15, cz + t, "minecraft:iron_block")
    W.vul(cx - 1, F + 14, cz - 1, cx + 1, F + 15, cz + 1, "minecraft:iron_block")
    for yy in range(F + 10, F + 14):
        W.zet(cx, yy, cz, "minecraft:iron_chain[axis=y,waterlogged=false]")
    # the gallery round the hall (Stilton watches from it; decoration on the wall, with a railing)
    gal = ring_masker(B, cx, cz, 16.6, 18.4) & B.M
    B.kolom(gal, F + 6, F + 6, "minecraft:dark_oak_slab[type=top,waterlogged=false]")
    B.kolom(ring_masker(B, cx, cz, 16.0, 16.9) & B.M, F + 7, F + 7, "minecraft:dark_oak_fence")
    # light (the hall is wild: the boss fight needs to see)
    for psi in range(0, 360, 45):
        for rr in (6, 13):
            x, z = pol(cx, cz, rr, psi + (22 if rr == 6 else 0))
            W.zet(x, F + 3, z, "minecraft:light[level=12,waterlogged=false]")
    W.zet(cx, F + 4, cz, "minecraft:light[level=14,waterlogged=false]")
    # the entrance on the plaza side (east): a doorway 5 x 7 and a portico
    for x in range(cx + 17, cx + 22):
        W.vul(x, F, cz - 2, x, F + 6, cz + 2, None)
        W.vul(x, F - 1, cz - 2, x, F - 1, cz + 2, "minecraft:polished_andesite")
    for zz in (-7, -3, 3, 7):
        W.vul(cx + 24, F, cz + zz, cx + 24, F + 7, cz + zz, "minecraft:polished_andesite")
        W.zet(cx + 24, F - 1, cz + zz, "minecraft:stone_bricks")
    W.vul(cx + 21, F + 8, cz - 9, cx + 25, F + 8, cz + 9, "minecraft:polished_andesite")
    W.vul(cx + 21, F + 9, cz - 9, cx + 25, F + 9, cz + 9, "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]")
    W.bord(cx + 25, F + 7, cz, ["HET", "STEMPELPALEIS", "", ""], hout="dark_oak", muur="east")
    B.anker("zone11_stempelpaleis", cx + 30, F, cz)
    B.anker("zone11_stempelkolos", cx, F, cz)
    # ---------------------------------------------------------------- the archive (30 high), joined to the hall by a door
    x1, z1, x2, z2 = ARCH
    W.vul(x1, Y0 + 2, z1, x2, F - 1, z2, "minecraft:stone_bricks", keep=False)
    W.vul(x1, F, z1, x2, F + 4, z2, "minecraft:stone_bricks")
    W.vul(x1, F + 5, z1, x2, F + 29, z2, "minecraft:white_concrete")
    W.vul(x1, F + 30, z1, x2, F + 31, z2, "minecraft:polished_andesite")
    for x in range(x1, x2 + 1, 6):                       # pilasters on the long faces
        W.vul(x, F + 5, z1, x, F + 29, z1, "minecraft:polished_andesite")
        W.vul(x, F + 5, z2, x, F + 29, z2, "minecraft:polished_andesite")
    for z in range(z1, z2 + 1, 6):
        W.vul(x1, F + 5, z, x1, F + 29, z, "minecraft:polished_andesite")
        W.vul(x2, F + 5, z, x2, F + 29, z, "minecraft:polished_andesite")
    # the inner layer: cabinets up to the ceiling
    W.vul(x1 + 1, F, z1 + 1, x2 - 1, F + 29, z2 - 1, "minecraft:bookshelf")
    W.vul(x1 + 2, F, z1 + 2, x2 - 2, F + 29, z2 - 2, None)
    W.vul(x1 + 2, F - 1, z1 + 2, x2 - 2, F - 1, z2 - 2, "minecraft:dark_oak_planks")
    for x in range(x1 + 3, x2 - 2, 3):                  # chiseled shelves and barrels in the wall cabinets
        for y in range(F, F + 29, 4):
            W.zet(x, y + 2, z1 + 1, "minecraft:chiseled_bookshelf[facing=south,slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=false,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=true]")
            W.zet(x, y, z2 - 1, "minecraft:barrel[facing=north,open=false]")
    # high windows (through both layers)
    for x in range(x1 + 4, x2 - 3, 6):
        for z, f_ in ((z1, "north"), (z2, "south")):
            for yy in range(F + 21, F + 27):
                W.zet(x, yy, z, "minecraft:gray_stained_glass_pane[east=false,north=false,south=false,waterlogged=false,west=false]")
                W.zet(x, yy, z + (1 if z == z1 else -1), None)
    # the door to the hall (through the hall's wall and the archive's north wall)
    W.vul(cx - 2, F, z1 - 4, cx + 2, F + 5, z1 + 2, None)
    W.vul(cx - 2, F - 1, z1 - 4, cx + 2, F - 1, z1 + 2, "minecraft:polished_andesite")
    # freestanding cabinet rows (2 thick, 14 high) with aisles of 4; the east aisle (9) and the south end stay free
    rijen = []
    for j, z in enumerate(range(z1 + 6, z2 - 12, 6)):
        xa, xb = x1 + 6, x2 - 12
        W.vul(xa, F, z, xb, F + 13, z + 1, "minecraft:bookshelf")
        for x in range(xa, xb + 1, 3):
            W.zet(x, F + 1 + (x + j) % 4, z, "minecraft:chiseled_bookshelf[facing=north,slot_0_occupied=true,slot_1_occupied=false,slot_2_occupied=true,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=false]")
            W.zet(x + 1, F + 5 + (x + j) % 5, z + 1, "minecraft:barrel[facing=south,open=false]")
        W.vul(xa, F + 14, z, xb, F + 14, z + 1, "minecraft:dark_oak_slab[type=bottom,waterlogged=false]")
        for x in (xa + 4 + 2 * j, xb - 6):                # ladders on the aisle faces (decoration, not a route)
            W.vul(x, F, z - 1, x, F + 13, z - 1, "minecraft:ladder[facing=north,waterlogged=false]")
        rijen.append((xa, xb, z))
        for x in range(xa, xb + 1, 4):                         # light in the aisle beside every row
            W.zet(x, F + 3, z - 2, "minecraft:light[level=12,waterlogged=false]")
    TROEP["rijen"] = rijen
    # the ladder of thirty metres against the west wall, Stoffer's desk at its foot
    W.vul(x1 + 2, F, z1 + 20, x1 + 2, F + 28, z1 + 20, "minecraft:ladder[facing=east,waterlogged=false]")
    W.zet(x1 + 4, F, z1 + 22, "minecraft:lectern[facing=west,has_book=true,powered=false]")
    W.vul(x1 + 3, F, z1 + 23, x1 + 5, F, z1 + 23, "minecraft:dark_oak_slab[type=top,waterlogged=false]")
    W.zet(x1 + 3, F + 1, z1 + 23, "minecraft:candle[candles=3,lit=true,waterlogged=false]")
    W.zet(x1 + 5, F, z1 + 21, "minecraft:spruce_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]")
    B.anker("zone11_stoffer", x1 + 5, F, z1 + 19)
    for (lx, lz) in ((x1 + 4, z1 + 19), (x1 + 6, z1 + 25), (x1 + 6, z1 + 14)):
        W.zet(lx, F + 3, lz, "minecraft:light[level=13,waterlogged=false]")
    B.anker("zone11_stilton", cx + 6, F, z1 + 3)
    # Dossier SCHAT (VERBODEN): a niche in the west wall cabinets, the treasure chest appears on its floor (SchatKistjes)
    W.vul(x1 + 1, F, z1 + 31, x1 + 1, F + 2, z1 + 33, None)
    W.vul(x1 + 1, F - 1, z1 + 31, x1 + 1, F - 1, z1 + 33, "minecraft:dark_oak_planks")
    W.bord(x1 + 2, F + 3, z1 + 32, ["DOSSIER SCHAT", "(VERBODEN)", "AFGEWEZEN", ""], hout="dark_oak", muur="east")
    B.anker("zone11_schat_dossier", x1 + 1, F, z1 + 32)
    # Aanvraag Nummer Een: at the bottom of the last row
    B.anker("zone11_aanvraag_een", rijen[-1][0] + 2, F, rijen[-1][2] + 3)
    # chandeliers
    for x in range(x1 + 8, x2 - 6, 12):
        for z in range(z1 + 8, z2 - 6, 12):
            N.kroon(W, x, F + 28, z, n=6)
    for x in range(x1 + 3, x2 - 1, 5):
        for z in range(z1 + 3, z2 - 1, 5):
            if W.get(x, F + 2, z) == "minecraft:air":
                W.zet(x, F + 2, z, "minecraft:light[level=12,waterlogged=false]")
    # the stairs to the roof: two flights along the south wall (switchback), the opening in the roof
    zA, zB = z2 - 3, z2 - 5                               # lane A (2 wide: zA, zA + 1), lane B (zB - 1, zB)
    xe = x2 - 3
    N.trap_recht(W, xe, zA + 1, F, "west", 15, breed=2, hout="stone_brick", onder="minecraft:stone_bricks", zij="rechts")
    xl = xe - 15
    W.vul(xl - 1, F, zB - 1, xl, F + 14, zA + 1, "minecraft:stone_bricks")
    W.vul(xl - 1, F + 15, zB - 1, xl, F + 18, zA + 1, None)
    N.trap_recht(W, xl + 1, zB - 1, F + 15, "east", 15, breed=2, hout="stone_brick", onder=None, zij="rechts")
    # (flight B ends on floor F + 30 at x = xl + 16: the roof's top is F + 31 -> one more step through the roof)
    for kk in range(0, 17):                                # head room over flight B through the roof (the steps stay)
        W.vul(xl + 1 + kk, F + 16 + kk, zB - 1, xl + 1 + kk, F + 19 + kk, zB, None)
    W.zet(xl + 16, F + 30, zB - 1, "minecraft:stone_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]")
    W.zet(xl + 16, F + 30, zB, "minecraft:stone_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]")
    W.zet(xl + 17, F + 31, zB - 1, "minecraft:stone_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]")
    W.zet(xl + 17, F + 31, zB, "minecraft:stone_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]")
    W.vul(xl + 17, F + 30, zB - 1, xl + 17, F + 30, zB, "minecraft:polished_andesite")
    W.vul(xl + 17, F + 32, zB - 1, xl + 17, F + 34, zB, None)
    for x in range(xl + 10, xl + 17):
        W.zet(x, F + 32, zB - 2, "minecraft:stone_brick_wall")
        W.zet(x, F + 32, zB + 1, "minecraft:stone_brick_wall")
    # the roof: parapet; the lookout (a telescope on a post) on the Burcht side; Knipsel's corner
    W.vul(x1, F + 32, z1, x2, F + 32, z1, "minecraft:stone_brick_wall")
    W.vul(x1, F + 32, z2, x2, F + 32, z2, "minecraft:stone_brick_wall")
    W.vul(x1, F + 32, z1, x1, F + 32, z2, "minecraft:stone_brick_wall")
    W.vul(x2, F + 32, z1, x2, F + 32, z2, "minecraft:stone_brick_wall")
    W.zet(x2 - 2, F + 32, z1 + 4, "minecraft:dark_oak_fence")
    W.zet(x2 - 2, F + 33, z1 + 4, "minecraft:lightning_rod[facing=east,powered=false,waterlogged=false]")
    B.anker("zone11_paleisdak", x2 - 3, F + 32, z1 + 4)
    B.anker("zone11_knipsel", x2 - 8, F + 32, z1 + 10)
    for (x, z) in ((x1 + 10, z1 + 10), (x2 - 10, z1 + 10), (x1 + 10, z2 - 10), (x2 - 10, z2 - 10), ((x1 + x2) // 2, (z1 + z2) // 2)):
        W.zet(x, F + 33, z, "minecraft:light[level=11,waterlogged=false]")
    B.anker("zone11_briefje_17", x2 - 6, F, z2 - 12)
    TROEP["arch"] = ARCH


# ================================================================================================== Plein van de Wachtrij
WACHT = (6390, -3265)
PORTAAL_W = (6374, -3279, 6386, -3271)        # the return portal's footprint + 2 (stays free)


def wachtrij(B):
    W = B.W
    cx, cz = WACHT
    y = 113
    B.vrij |= B.schijf(cx, cz, 34)
    px1, pz1, px2, pz2 = PORTAAL_W
    # the Keizer's statue on its plinth (north part of the plaza): grey, a crown that is far too small
    sx, sz = 6403, -3284
    W.vul(sx - 5, y - 1, sz - 5, sx + 5, y + 2, sz + 5, "minecraft:polished_andesite")
    W.vul(sx - 4, y + 3, sz - 4, sx + 4, y + 3, sz + 4, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]")
    for xx in (sx - 5, sx + 5):
        W.vul(xx, y, sz - 5, xx, y + 2, sz + 5, "minecraft:stone_bricks")
    st = "minecraft:andesite"
    W.cil(sx - 2, sz, 1.6, y + 3, y + 8, st)                     # legs
    W.cil(sx + 2, sz, 1.6, y + 3, y + 8, st)
    W.bol(sx, y + 14, sz, 4.2, "minecraft:polished_andesite", ry=6.5, rz=3.2)    # body (a big cape)
    W.bol(sx, y + 23, sz, 3.6, "minecraft:polished_andesite")    # head
    for e in (-2.5, 2.5):                                        # cat ears
        W.vul(sx + e - .5, y + 26, sz, sx + e + .5, y + 27, sz + 1, "minecraft:polished_andesite")
        W.zet(sx + e, y + 28, sz, "minecraft:polished_andesite")
    W.zet(sx - 1, y + 23, sz + 3, "minecraft:polished_blackstone")   # eyes (half closed)
    W.zet(sx + 1, y + 23, sz + 3, "minecraft:polished_blackstone")
    for t in range(-6, 7):                                       # arms crossed over the belly
        W.zet(sx + t * .5, y + 15 + abs(t) * .3, sz + 3, "minecraft:andesite")
    W.zet(sx, y + 27, sz, "minecraft:gold_block")                # the crown: one block on a head of seven
    W.bord(sx, y + 1, sz + 6, ["DE KEIZER", "Wie wil er nog?", "Niemand.", ""], hout="dark_oak", muur="south")
    B.anker("zone11_beeld_keizer", sx, y, sz + 8)
    W.zet(sx - 4, y, sz + 7, "minecraft:barrel[facing=up,open=false]")       # Krabbel's crate
    # the zigzag queue (south half): fence lines along x with the openings at alternating ends, to one small hatch
    xa, xb = cx - 15, cx + 17
    lijnen = [cz + 2, cz + 6, cz + 10, cz + 14, cz + 18]
    for j, zl in enumerate(lijnen):
        for x in range(xa, xb + 1):
            open_ = (j % 2 == 0 and x > xb - 3) or (j % 2 == 1 and x < xa + 3)
            if j in (0, len(lijnen) - 1):
                open_ = (j == 0 and x < xa + 3)
            if not open_:
                W.zet(x, y, zl, "minecraft:dark_oak_fence")
    for zz in range(lijnen[0], lijnen[-1] + 1):
        if zz not in range(lijnen[-2], lijnen[-1]):
            W.zet(xb, y, zz, "minecraft:dark_oak_fence")
    # the little hatch at the end of the queue (lane between the last two lines, east end)
    hz = lijnen[-2] + 2
    W.vul(xb + 1, y, hz - 2, xb + 4, y + 4, hz + 2, "minecraft:stone_bricks")
    W.vul(xb + 1, y + 5, hz - 2, xb + 4, y + 5, hz + 2, "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]")
    W.zet(xb + 1, y + 1, hz, ST.RAAM)
    W.zet(xb + 2, y + 1, hz, ST.ACHTER_RAAM)
    W.zet(xb, y, hz, "minecraft:smooth_stone_slab[type=top,waterlogged=false]")
    W.zet(xb, y, hz, None)
    W.bord(xb, y + 2, hz, ["LOKETJE", "Wacht op", "uw beurt", ""], hout="spruce", muur="west")
    lanes = [(lijnen[i] + lijnen[i + 1]) // 2 for i in range(len(lijnen) - 1)]
    TROEP["rij"] = (xa, xb, lanes)
    for n, (dx, l) in enumerate(((6, 1), (12, 1), (-4, 2), (2, 2), (8, 0), (-8, 0)), start=1):
        B.anker(f"zone11_wachtende_{n}", cx + dx, y, lanes[l])
    B.anker("zone11_volgende", cx + 10, y, lanes[2])
    B.anker("zone11_volgende_na", cx - 18, y, cz - 4)
    B.anker("zone11_kluif", cx - 20, y, cz + 8)
    B.anker("zone11_wachtrijplein", cx, y, cz - 4)
    # toeters round the plaza (per-viewer decor), each with a letter box on its pole (the toeterbussen)
    for psi in range(15, 360, 50):
        x, z = pol(cx, cz, 29, psi)
        if px1 - 2 <= x <= px2 + 2 and pz1 - 2 <= z <= pz2 + 2:
            continue
        f = facing_van(cx - x, cz - z)
        B.decor(x, y, z, "toeter", f)
    bx, bz = pol(cx, cz, 27.5, 65)
    B.anker("zone11_briefje_15", bx, y, bz)
    B.anker("zone11_brievenbus_1", *(lambda q: (q[0], y, q[1]))(pol(cx, cz, 27.5, 115)))
    TROEP["wacht"] = (cx, cz, y)


# ================================================================================================== De Omroeptoren
OMROEP = (6105, -3480)


def omroep(B):
    W = B.W
    cx, cz = OMROEP
    y = 122
    top = 222
    B.vrij |= B.schijf(cx, cz, 18)
    d = np.hypot(B.X - (cx + .5), B.Z - (cz + .5))
    # the shaft: round, r 7.5 (walls 2 thick), stone bricks with bands; the button room as a ring round the shaft at 202..208
    sch = (d <= 7.5) & B.M
    B.kolom(sch, Y0 + 2, top - 1, "minecraft:stone_bricks")
    for yy in range(y + 8, top - 1, 10):
        B.kolom(sch & (d > 6.4), yy, yy, "minecraft:polished_andesite")
    kamer = (d <= 11.5) & B.M
    B.kolom(kamer, 200, 210, "minecraft:white_concrete")
    B.kolom(kamer & (d > 10.4), 200, 200, "minecraft:polished_andesite")
    B.kolom(kamer, 210, 211, "minecraft:polished_andesite")
    B.kolom((d <= 10.4) & (d > 5.4) & B.M, 202, 207, None)              # the room (floor 201)
    for psi in range(0, 360, 20):                                        # its window band
        x, z = pol(cx + .5, cz + .5, 11.0, psi)
        for yy in (204, 205):
            W.zet(x, yy, z, "minecraft:gray_stained_glass_pane[east=false,north=false,south=false,waterlogged=false,west=false]")
    # the spiral (square, round a 3 x 3 pillar), landings every 20 (142, 162, 182, 202), to the top (222)
    B.kolom((d <= 5.4) & B.M, y, top - 1, None)
    B.kolom((d <= 7.5) & B.M, top - 1, top - 1, "minecraft:polished_andesite")      # the platform's floor (the spiral cuts through it)
    pad = spiraal(B, cx, cz, y, top, rin=1, breed=2, per=8, overloop=20, plat=.35)
    TROEP["omroep_pad"] = pad
    # the door at the start of the spiral (outside -> the first step)
    sx_, sz_, sh = pad[0]
    ux, uz = np.sign(sx_ - cx) if abs(sx_ - cx) >= abs(sz_ - cz) else 0, np.sign(sz_ - cz) if abs(sz_ - cz) > abs(sx_ - cx) else 0
    for s in range(1, 9):
        x, z = sx_ + ux * s, sz_ + uz * s
        for q in (-1, 0, 1):
            xx, zz = x + (q if uz else 0), z + (q if ux else 0)
            if np.hypot(xx + .5 - cx - .5, zz + .5 - cz - .5) <= 8:
                W.vul(xx, y, zz, xx, y + 3, zz, None)
                W.zet(xx, y - 1, zz, "minecraft:polished_andesite")
    TROEP["omroep_deur"] = (sx_ + ux * 8, y, sz_ + uz * 8)
    # landings: a window in the shaft wall at every landing and a light; the button room opens off the landing at 202
    for (lx, lz, lh) in [p for p in pad if p[2] in (142, 162, 182, 202)]:
        ux, uz = np.sign(lx - cx), np.sign(lz - cz)
        if abs(lx - cx) >= abs(lz - cz):
            uz = 0
        else:
            ux = 0
        for s in range(1, 4):
            W.vul(lx + ux * s, lh, lz + uz * s, lx + ux * s, lh + 2, lz + uz * s, None)
        wx, wz = lx + ux * 3, lz + uz * 3
        if lh < 202:
            W.vul(wx, lh, wz, wx, lh + 2, wz, "minecraft:gray_stained_glass_pane[east=false,north=false,south=false,waterlogged=false,west=false]")
            W.zet(lx + ux, lh - 1, lz + uz, "minecraft:stone_bricks")
            W.zet(lx + ux * 2, lh - 1, lz + uz * 2, "minecraft:stone_bricks")
            W.zet(lx + ux * 2, lh, lz + uz * 2, f"minecraft:spruce_stairs[facing={facing_van(ux, uz)},half=bottom,shape=straight,waterlogged=false]")
        W.zet(lx, lh + 2, lz, "minecraft:light[level=13,waterlogged=false]")
        B.anker(f"zone11_omroep_overloop_{int(lh - y) // 20}", lx, lh, lz)
    for (lx, lz, lh) in pad[::10]:
        W.zet(lx, math.floor(lh) + 2, lz, "minecraft:light[level=12,waterlogged=false]")
    # Halloumi's button room: consoles round the window band, a desk with buttons, the big headphones on a hook
    for psi in range(0, 360, 30):
        x, z = pol(cx + .5, cz + .5, 9.6, psi)
        if W.get(x, 202, z) == "minecraft:air":
            W.zet(x, 202, z, "minecraft:smooth_stone")
            W.zet(x, 203, z, "minecraft:polished_blackstone_button[face=floor,facing=north,powered=false]")
    for psi in range(10, 360, 60):
        x, z = pol(cx + .5, cz + .5, 8, psi)
        W.zet(x, 205, z, "minecraft:light[level=13,waterlogged=false]")
    hx, hz = pol(cx + .5, cz + .5, 8.4, 200)
    B.anker("zone11_halloumi", hx, 202, hz)
    # the top: platform with parapet, the big toeter on a mast, the lookout
    ex, ez, eh = pad[-1]
    B.kolom((d <= 7.5) & (d > 6.5) & B.M, top, top, "minecraft:stone_brick_wall")
    ux, uz = LB.richting(LB.V.polair(cx, cz)[1] + 180)          # the horn looks over the city towards the Burcht
    W.vul(cx, top, cz, cx, top + 6, cz, "minecraft:iron_block")
    for s in range(0, 7):
        rr = .6 + s * .32
        hx_, hz_ = cx + .5 + ux * (s + 1), cz + .5 + uz * (s + 1)
        for a_ in range(-3, 4):
            for b_ in range(-3, 4):
                if math.hypot(a_, b_) <= rr and not (s == 6 and math.hypot(a_, b_) < rr - .9):
                    W.zet(hx_ - uz * a_, top + 6 + b_ * .99, hz_ + ux * a_, "minecraft:iron_block")
    gx, gz = cx + .5 - ux * 3, cz + .5 - uz * 3
    B.anker("zone11_grote_toeter", gx, top, gz)
    B.anker("zone11_omroeptop", cx + .5 - uz * 4, top, cz + .5 + ux * 4)
    B.anker("zone11_omroeptoren", *TROEP["omroep_deur"])
    W.zet(cx + 1, top + 2, cz + 1, "minecraft:light[level=12,waterlogged=false]")
    W.zet(cx - 2, top + 1, cz - 2, "minecraft:light[level=12,waterlogged=false]")
    bx, bz = pol(cx, cz, 10, 30)
    B.anker("zone11_briefje_18", bx, y, bz)


def spiraal(B, cx, cz, y0, y1, rin=1, breed=2, per=8, overloop=20, plat=.35):
    """a square spiral of half steps round a (2 rin + 1)^2 pillar, from floor y0 to y1, with a flat landing (plat turns) after every
    `overloop` of rise. Returns the path [(x, z, h)] (h = stand height, half blocks) in walking order."""
    W = B.W
    R = rin + breed
    W.vul(cx - rin, y0 - 1, cz - rin, cx + rin, y1 - 1, cz + rin, "minecraft:polished_andesite")
    cel = []
    for dx in range(-R, R + 1):
        for dz in range(-R, R + 1):
            c = max(abs(dx), abs(dz))
            if c <= rin:
                continue
            fr = N._vierkant(dx, dz, c)
            cel.append((dx, dz, c, fr))
    seg = overloop / per                       # turns per climbing segment
    periode = seg + plat

    def h_van(u):
        k = math.floor(u / periode)
        q = u - k * periode
        return k * overloop + min(per * q, overloop)

    pad = []
    u_eind = (y1 - y0) / overloop * periode
    t = 0
    while t <= u_eind + 1:
        for (dx, dz, c, fr) in cel:
            u = t + fr
            if u > u_eind + .02:
                continue
            h = math.floor(h_van(u) * 2 + 1e-6) / 2
            if h > y1 - y0:
                continue
            yy = y0 + h
            v = math.floor(yy)
            x, z = cx + dx, cz + dz
            if yy - v > .25:
                W.zet(x, v, z, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]")
                W.zet(x, v - 1, z, "minecraft:stone_bricks")
            else:
                W.zet(x, v - 1, z, "minecraft:stone_bricks")
            lo = v + 1 if yy - v > .25 else v
            W.vul(x, lo, z, x, lo + 2, z, None)
            if c == R - 1 or breed == 1:
                pad.append((x, z, yy, u))
        t += 1
    pad.sort(key=lambda q: q[3])
    return [(x, z, h) for (x, z, h, u) in pad]


# ================================================================================================== the bakery + De Kleurkelder
def kleurkelder(B, HZ, perc):
    """the bakery (red, the old colour) over De Kleurkelder: a hall under the plot, floor 106, 11 high, walls of glowing jars."""
    W = B.W
    p = [q for q in perc if q.get("rol") == "kleurkelder"][0]
    I, K, y = p["I"], p["K"], p["y"]
    TROEP["bakkerij"] = HZ.huis(I, K, y, seed=4242, stijl=dict(kleur="red", dak="brick", verd=3, onder="bricks"))
    B.vrij[I, K] = True
    # the cellar: an axis-aligned hall under the bakery, floor 101, 13 high (air 101..113), only where the ground above is at least
    # 116 (two blocks of cover over its ceiling: under the bakery's terrace and the one below it), 1 in from that edge
    from scipy.ndimage import binary_erosion
    mi, mk = int(np.mean(I)) + X0, int(np.mean(K)) + Z0
    m = doos_masker(B, mi - 13, mk - 12, mi + 13, mk + 12) & B.M & (B.Hn >= 116 - .1)
    m = binary_erosion(m, iterations=1)
    vloer = 101
    plafond = 113
    wand = m & ~binary_erosion(m, iterations=1)
    zaal = m & ~wand
    B.vrij |= m
    B.kolom(m, vloer - 1, plafond + 1, "minecraft:stone_bricks")
    B.kolom(zaal, vloer, plafond, None)
    B.kolom(zaal, vloer - 1, vloer - 1, "minecraft:dark_oak_planks")
    rand = zaal & ~binary_erosion(zaal, iterations=1)
    TROEP["kelder"] = dict(m=m, zaal=zaal, rand=rand, vloer=vloer, plafond=plafond, y=y)
    ci, ck = np.nonzero(zaal)
    cx, cz = int(ci.mean()) + X0, int(ck.mean()) + Z0
    TROEP["kelder"]["c"] = (cx, cz)
    B.anker("zone11_kleurkelder", cx, vloer, cz)


def kleurkelder_inrichten(B, HZ):
    """after the houses (the bakery is drawn): the shop with its door, the return portal (placed first), the stair down through the
    shop's floor along a wall of the hall, the jars on every other wall cell, the camp (campfire, bed, counter, Moeder Kwast)."""
    W = B.W
    k = TROEP["kelder"]
    y, vloer, plafond = k["y"], k["vloer"], k["plafond"]
    zaal, rand = k["zaal"], k["rand"]
    cx, cz = k["c"]
    H = TROEP["bakkerij"]
    I, K = H["I"], H["K"]
    from scipy.ndimage import binary_erosion, binary_dilation
    m = np.zeros((NX, NZ), bool)
    m[I, K] = True
    binnen = binary_erosion(m, iterations=1)
    B.kolom(binnen, y, y + 3, None)
    B.kolom(binnen, y - 1, y - 1, "minecraft:spruce_planks")
    deurvrij = np.zeros((NX, NZ), bool)
    if "deur" in H:
        dx, dy, dz, f = H["deur"]
        W.zet(dx, dy, dz, None)
        W.zet(dx, dy + 1, dz, None)
        W.bord(dx + DIR[f][0], dy + 2, dz + DIR[f][1], ["BAKKERIJ", "Brood: 1", "formulier", ""], hout="spruce", muur=f)
        TROEP["bakkerij_deur"] = (dx, dy, dz, f)
        i, kk = B.ij(dx, dz)
        deurvrij[max(0, i - 3):i + 4, max(0, kk - 3):kk + 4] = True
    # the portal first: 9 x 5 on the hall floor, 10 clear, against nothing in particular, away from the shop's door side
    plek = portaal_plek(B, zaal, rand, vloer, cx, cz, binnen)
    bezet = np.zeros((NX, NZ), bool)
    if plek:
        TROEP["kelder"]["portaal"] = plek
        import sys
        sys.path.insert(0, os.path.join(LB.VR, "stadsleven"))
        import terugportalen as TP
        px, py, pz, as_ = plek
        for (u, v, w, s_) in TP.ontwerp(as_):
            W.zet(*TP.wereld(px, py, pz, as_, u, v, w), s_)
        for u in range(-5, 6):
            for w in range(-3, 4):
                a_, c_ = TP.wereld(px, py, pz, as_, u, 0, w)[0], TP.wereld(px, py, pz, as_, u, 0, w)[2]
                bezet[a_ - X0, c_ - Z0] = True
    else:
        log("KLEURKELDER: no spot for the portal")
    # the stair: 2 wide, 13 steps down; the first 5 (and the landing) under the shop, the rest in the hall beside a wall
    zi, zk = np.nonzero(binnen & ~deurvrij)
    best = None
    for f in ("east", "west", "south", "north"):
        ddx, ddz = DIR[f]
        sx, sz = DIR[N.LOOP[f]]
        for (i, k_) in zip(zi, zk):
            ok = True
            wand = 0
            for s in range(-2, y - vloer + 2):
                for b_ in (0, 1):
                    a_, c_ = i + ddx * s + sx * b_, k_ + ddz * s + sz * b_
                    if not (0 <= a_ < NX and 0 <= c_ < NZ):
                        ok = False
                    elif s < 5 and (not binnen[a_, c_] or deurvrij[a_, c_]):
                        ok = False
                    elif s >= 0 and not (zaal[a_, c_] and not bezet[a_, c_]):
                        ok = False
                    elif (y - 1 - s) + 3 > plafond and not binnen[a_, c_] and B.Hn[a_, c_] < (y - 1 - s) + 6:
                        ok = False
                    if not ok:
                        break
                    if s >= 5 and b_ == 1 and 0 <= a_ + sx < NX and 0 <= c_ + sz < NZ and (rand[a_ + sx, c_ + sz] or not zaal[a_ + sx, c_ + sz]):
                        wand += 1
                if not ok:
                    break
            if ok and (best is None or wand > best[0]):
                best = (wand, i, k_, f)
    trapcel = set()
    if best is None:
        log("KLEURKELDER: no room for the stair")
    else:
        _, i, k_, f = best
        ddx, ddz = DIR[f]
        sx, sz = DIR[N.LOOP[f]]
        x0, z0 = i + X0, k_ + Z0
        for s in range(0, y - vloer):
            for b_ in (0, 1):
                x, z = x0 + ddx * s + sx * b_, z0 + ddz * s + sz * b_
                fy = y - 1 - s                                # the stair block (you stand on it at fy + 1)
                W.vul(x, fy + 1, z, x, (fy + 3) if not binnen[x - X0, z - Z0] else y + 3, z, None)
                W.zet(x, fy, z, f"minecraft:stone_brick_stairs[facing={TEGEN[f]},half=bottom,shape=straight,waterlogged=false]")
                W.vul(x, vloer - 1, z, x, fy - 1, z, "minecraft:stone_bricks")
                trapcel.add((x, z))
        # the hatch (an open iron trapdoor beside the opening) and the paint splash
        W.zet(x0 - ddx, y, z0 - ddz, f"minecraft:iron_trapdoor[facing={f},half=bottom,open=true,powered=false,waterlogged=false]")
        W.zet(x0 - ddx - sx, y, z0 - ddz - sz, "minecraft:pink_carpet")
        W.zet(x0 - ddx + sx * 2, y, z0 - ddz + sz * 2, "minecraft:magenta_carpet")
        B.anker("zone11_kelderluik", x0 - ddx + sx, y, z0 - ddz + sz)
        # the bottom of the stair stays free
        xe, ze = x0 + ddx * (y - vloer), z0 + ddz * (y - vloer)
        for b_ in (0, 1):
            for q in range(0, 3):
                trapcel.add((xe + ddx * q + sx * b_, ze + ddz * q + sz * b_))
    TROEP["kelder"]["trap"] = trapcel
    # shop furniture: barrels with bread (hay) along the shop's walls, never by the door or the stair
    for (i, k_) in zip(*np.nonzero(binnen & ~binary_erosion(binnen, iterations=1))):
        x, z = i + X0, k_ + Z0
        if (i + k_) % 3 == 0 and not deurvrij[i, k_] and all((x + a_, z + c_) not in trapcel for a_ in (-1, 0, 1) for c_ in (-1, 0, 1)):
            if W.get(x, y, z) == "minecraft:air":
                B.zetv([i], [y], [k_], "minecraft:barrel[facing=up,open=false]")
                B.zetv([i], [y + 1], [k_], "minecraft:hay_block[axis=y]")
    lx, _, lz = B.ankers.get("zone11_kelderluik") or [cx, y, cz]
    W.zet(lx, y + 3, lz, "minecraft:light[level=11,waterlogged=false]")
    # the jars on every wall cell of the hall that is not the stair or the portal, floor to ceiling; dark oak shelves every third row
    binnen_zaal = zaal & ~rand
    for (i2, k2) in zip(*np.nonzero(rand)):
        if (i2 + X0, k2 + Z0) in trapcel or bezet[i2, k2]:
            continue
        f = None
        for ff, (dx, dz) in DIR.items():
            a_, c_ = i2 + dx, k2 + dz
            if 0 <= a_ < NX and 0 <= c_ < NZ and binnen_zaal[a_, c_]:
                f = ff
                break
        if f is None:
            f = "north"
        for yy in range(vloer, plafond + 1):
            if W.get(i2 + X0, yy, k2 + Z0) == "minecraft:air":
                B.zetv([i2], [yy], [k2], f"guhs:vr_zone11_potjes[facing={f}]" if (yy - vloer) % 4 else "minecraft:dark_oak_slab[type=top,waterlogged=false]")
    # the camp: a campfire near the middle (free of the portal and the stair), a bed, a counter, Moeder Kwast by the jars
    vrij = [(a_ + X0, c_ + Z0) for (a_, c_) in zip(*np.nonzero(binnen_zaal & ~bezet))
            if (a_ + X0, c_ + Z0) not in trapcel and W.get(a_ + X0, vloer, c_ + Z0) == "minecraft:air"]
    if not vrij:
        return

    def vrij_bij(x, z, r=2):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                a_, c_ = x + dx - X0, z + dz - Z0
                if not binnen_zaal[a_, c_] or bezet[a_, c_] or (x + dx, z + dz) in trapcel:
                    return False
                if W.get(x + dx, vloer, z + dz).split("[")[0] not in ("minecraft:air", "minecraft:light"):
                    return False
        return True

    mx, mz = np.mean([q[0] for q in vrij]), np.mean([q[1] for q in vrij])
    vrij.sort(key=lambda q: math.hypot(q[0] - mx, q[1] - mz))
    vx, vz = next(((x, z) for (x, z) in vrij if vrij_bij(x, z, 2)), vrij[0])
    W.zet(vx, vloer, vz, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    B.anker("zone11_kampvuur_kleurkelder", vx, vloer, vz)
    W.zet(vx + 2, vloer, vz, "minecraft:spruce_slab[type=bottom,waterlogged=false]")
    W.zet(vx - 2, vloer, vz, "minecraft:spruce_slab[type=bottom,waterlogged=false]")
    W.zet(vx, plafond - 1, vz, "minecraft:light[level=12,waterlogged=false]")
    TROEP["kelder"]["vuur"] = (vx, vz)
    gezet = {}
    for (x, z) in sorted(vrij, key=lambda q: -math.hypot(q[0] - vx, q[1] - vz)):
        if "bed" not in gezet and vrij_bij(x, z, 1) and vrij_bij(x + 1, z, 1):
            W.zet(x, vloer, z, "minecraft:red_bed[facing=east,occupied=false,part=foot]")
            W.zet(x + 1, vloer, z, "minecraft:red_bed[facing=east,occupied=false,part=head]")
            gezet["bed"] = (x, z)
        elif "toog" not in gezet and vrij_bij(x, z, 1) and math.hypot(x - vx, z - vz) > 4:
            W.zet(x, vloer, z, "minecraft:dark_oak_planks")
            W.zet(x, vloer + 1, z, "guhs:vr_zone11_potjes[facing=south]")
            gezet["toog"] = (x, z)
            B.anker("zone11_kleurkelder_winkel", x, vloer, z + 1)
        if len(gezet) == 2:
            break
    rx, rz = rand_punt(B, rand & ~bezet, vloer, vx, vz)
    B.anker("zone11_kwast", *naast(B, rx, vloer, rz))
    B.anker("zone11_potjes", *naast(B, rx, vloer, rz, 2))
    B.anker("zone11_briefje_19", *naast(B, rx, vloer, rz, 4))


def rand_punt(B, rand, vloer, vx, vz):
    ri, rk = np.nonzero(rand)
    j = int(np.argmax(np.hypot(ri + X0 - vx, rk + Z0 - vz)))
    return ri[j] + X0, rk[j] + Z0


def naast(B, x, y, z, r0=1):
    """the nearest stand cell to (x, y, z) at floor y, at least r0 away."""
    best, bd = (x, y, z), 1e9
    for dx in range(-6, 7):
        for dz in range(-6, 7):
            d = math.hypot(dx, dz)
            if d < r0 or d >= bd:
                continue
            if B.stand(x + dx, y, z + dz):
                best, bd = (x + dx, y, z + dz), d
    return best


def portaal_plek(B, zaal, rand, vloer, cx, cz, binnen):
    """a spot for the 9 x 5 portal footprint (u along the frame) inside the hall (not under the shop, where the stair comes down),
    as far from the hall's middle as it fits (against a wall)."""
    W = B.W
    best = None
    ri, rk = np.nonzero(zaal & ~rand & ~binnen)
    for (i, k) in zip(ri, rk):
        x, z = i + X0, k + Z0
        for as_ in ("x", "z"):
            ok = True
            for u in range(-5, 6):
                for w in range(-3, 4):
                    a, c = (x + u, z + w) if as_ == "x" else (x + w, z + u)
                    ai, ck = a - X0, c - Z0
                    hard = abs(u) <= 4 and abs(w) <= 2
                    if hard and (not zaal[ai, ck] or rand[ai, ck] or binnen[ai, ck]):
                        ok = False
                        break
                if not ok:
                    break
            if not ok:
                continue
            d = math.hypot(x - cx, z - cz)
            if best is None or d > best[0]:
                best = (d, x, vloer, z, as_)
    return best[1:] if best else None


# ================================================================================================== school, Mrs Pommel, other plots
def oude_kleur(B, HZ, perc):
    for p in perc:
        if p.get("rol") == "school":
            H = HZ.huis(p["I"], p["K"], p["y"], seed=777, stijl=dict(kleur="yellow", dak="brick", verd=3))
            TROEP["school"] = H
            B.vrij[p["I"], p["K"]] = True
        elif p.get("rol") == "pommel":
            H = HZ.huis(p["I"], p["K"], p["y"], seed=888, stijl=dict(kleur="blue", dak="deepslate_tile", verd=3))
            TROEP["pommel"] = H
            B.vrij[p["I"], p["K"]] = True


# ================================================================================================== the poster squares
def zoek_plein(B, doel, buis, R=14, straal=70, vrij=None):
    """the best centre near `doel` for a flat disc of radius R (+ a ramp ring of up to 12): not on a wall, pipe, special place,
    the coast or outside ring III; preferring a centre in the middle of a terrace."""
    best = None
    tx, tz = doel
    for x in range(int(tx - straal), int(tx + straal) + 1, 3):
        for z in range(int(tz - straal), int(tz + straal) + 1, 3):
            if math.hypot(x - tx, z - tz) > straal:
                continue
            i, k = x - X0, z - Z0
            if not (30 <= i < NX - 30 and 30 <= k < NZ - 30):
                continue
            sl = (slice(i - R - 13, i + R + 14), slice(k - R - 13, k + R + 14))
            d = np.hypot(B.X[sl] - x - .5, B.Z[sl] - z - .5)
            ring = d <= R + 13
            if not B.M[sl][ring].all():
                continue
            if ((B.vrij_ver if vrij is None else vrij)[sl][ring] | buis[sl][ring]).any():
                continue
            if (B.kl[sl][ring] == KL["muur"]).any() or (B.kl[sl][ring] == KL["kust"]).any() or (B.kl[sl][ring] == KL["plein"]).any():
                continue
            r, th = LB.V.polair(x + .5, z + .5)
            k_, L_, rnd = LB.V.stad_niveau(r, th)
            bw = LB.V.stad_q(r, th)[1]
            schijf = d <= R + .5
            snij = np.abs(B.Hn[sl][schijf] - float(L_)).sum()
            score = math.hypot(x - tx, z - tz) * 2 + snij * .05
            if best is None or score < best[0]:
                best = (score, x, z, int(L_))
    return best


def regrade(B, x, z, L, R=14, mat="polished_andesite"):
    """flat disc at L within R; a cone of half steps round it (each block further may differ half a block more), never steeper."""
    i, k = x - X0, z - Z0
    sl = (slice(i - R - 14, i + R + 15), slice(k - R - 14, k + R + 15))
    d = np.hypot(B.X[sl] - x - .5, B.Z[sl] - z - .5)
    stap = np.maximum(0, np.ceil(d - R - .5))
    Hn = B.Hn[sl]
    nieuw = np.clip(Hn, L - .5 * stap, L + .5 * stap)
    nieuw = np.where(d <= R + .5, float(L), nieuw)
    wijzig = (np.abs(nieuw - Hn) > .01) | (d <= R + .5)
    ii, kk = np.nonzero(wijzig)
    for a, c in zip(ii, kk):
        wx, wz = a + sl[0].start + X0, c + sl[1].start + Z0
        h = float(nieuw[a, c])
        B.grond(wx, wz, h, opp=mat if d[a, c] <= R + .5 else "stone_bricks", onder="stone_bricks")
    B.vrij[sl] |= wijzig | (d <= R + 2)
    # the paving pattern: a ring of andesite and a cross
    for a, c in zip(*np.nonzero(d <= R + .5)):
        wx, wz = a + sl[0].start + X0, c + sl[1].start + Z0
        dd = d[a, c]
        if abs(dd - 9) < .6 or abs(dd - R) < .5:
            B.W.zet(wx, L - 1, wz, "minecraft:stone_bricks")
        elif abs(wx - x) < 1 or abs(wz - z) < 1:
            B.W.zet(wx, L - 1, wz, "minecraft:andesite")


PLEINEN = [("zone11_posterplein_1", "Bakkersplein", "kleurkelder"), ("zone11_posterplein_2", "Schoolplein", "school"),
           ("zone11_posterplein_3", "Torenplein", "toren")]


def posterpleinen(B, perc, buis):
    from scipy.ndimage import binary_dilation
    B.vrij_ver = binary_dilation(B.vrij, iterations=8)
    doelen = {}
    for p in perc:
        if p.get("rol") in ("kleurkelder", "school"):
            doelen[p["rol"]] = (int(np.mean(p["I"])) + X0, int(np.mean(p["K"])) + Z0)
    (g2x, g2z), _ = LB.V.poort(2)
    doelen["toren"] = ((g2x + OMROEP[0]) / 2, (g2z + OMROEP[1]) / 2)
    for (pid, naam, rol) in PLEINEN:
        b = zoek_plein(B, doelen[rol], buis)
        if b is None:
            b = zoek_plein(B, doelen[rol], buis, straal=120, vrij=binary_dilation(B.vrij, iterations=3))
        if b is None:
            log("POSTERPLEIN niet gevonden", pid)
            continue
        _, x, z, L_ = b
        regrade(B, x, z, L_)
        B.anker(pid, x, L_, z)
        # the glue bucket at the rim, facing the centre (where the player stands while he plays)
        bx, bz = x + 12, z
        best = None
        for psi in range(0, 360, 15):
            qx, qz = pol(x + .5, z + .5, 12.5, psi)
            sc = math.hypot(qx - doelen[rol][0], qz - doelen[rol][1])
            if best is None or sc < best[0]:
                best = (sc, qx, qz)
        _, bx, bz = best
        f = facing_van(x + .5 - bx, z + .5 - bz)
        B.W.zet(bx, L_, bz, f"guhs:vr_zone11_spel_plakemmer[facing={f}]")
        B.anker(pid.replace("posterplein", "plakemmer"), bx, L_, bz)
        TROEP[pid] = (x, L_, z)
        log("posterplein", pid, naam, (x, L_, z))


# ================================================================================================== the draisine stop by De Kleurkelder
def draisine_halte(B, buis):
    """a platform on the oostkust pipe next to the bakery and a stair (3 wide, stone brick) down to the street, away from the bakery."""
    W = B.W
    d = json.load(open(os.path.join(LB.VR, "_cache", "z11_leidingen.json")))
    rail = d["oostkust"]["rail"]
    k = TROEP["kelder"]
    cx, cz = k["c"]
    best = None
    for j in range(4, len(rail) - 4):
        x, yy, z = rail[j]
        if not B.eigen_op(x, z):
            continue
        dd = math.hypot(x - cx, z - cz)
        if 12 < dd < 45 and (best is None or dd < best[0]):
            best = (dd, j)
    if best is None:
        log("HALTE: no rail cell near the cellar")
        return
    j = best[1]
    x, Lp, z = rail[j]
    a, b = rail[j - 3], rail[j + 3]
    if abs(b[0] - a[0]) >= abs(b[2] - a[2]):
        u, v = (0, 1), (1, 0)
    else:
        u, v = (1, 0), (0, 1)
    # stairs on the side away from the bakery
    s = -1 if ((cx - x) * u[0] + (cz - z) * u[1]) > 0 else 1
    ux, uz = u[0] * s, u[1] * s
    R = int(LB.L.LEIDING_R)
    fac = facing_van(-ux, -uz)
    cellen = []
    for kk in range(1, 40):
        h = Lp - (kk - 1)
        rij = []
        for w in (-1, 0, 1):
            xx, zz = x + ux * (R + 1 + kk) + v[0] * w, z + uz * (R + 1 + kk) + v[1] * w
            rij.append((xx, zz, B.hoogte(xx, zz)))
        cellen.append((kk, h, rij))
        if h <= min(q[2] for q in rij) + .01:
            break
    for w in (-1, 0, 1):
        for kk in range(-R - 1, R + 2):
            xx, zz = x + ux * kk + v[0] * w, z + uz * kk + v[1] * w
            W.zet(xx, Lp - 1, zz, "minecraft:smooth_stone_slab[type=top,waterlogged=false]") if W.get(xx, Lp, zz).find("rail") < 0 else None
    for (kk, h, rij) in cellen:
        for (xx, zz, g) in rij:
            top = int(h) - 1
            if top < g:
                continue
            W.zet(xx, top, zz, f"minecraft:stone_brick_stairs[facing={fac},half=bottom,shape=straight,waterlogged=false]")
            W.vul(xx, int(math.floor(g)) - 1, zz, xx, top - 1, zz, "minecraft:stone_bricks")
            W.vul(xx, top + 1, zz, xx, top + 3, zz, None)
            i, k_ = B.ij(xx, zz)
            B.vrij[max(0, i - 1):i + 2, max(0, k_ - 1):k_ + 2] = True
    B.anker("zone11_draisine_kleurkelder", x + ux * (R + 1), Lp, z + uz * (R + 1))
    TROEP["halte"] = (x, Lp, z)


# ================================================================================================== Krabbel's roof route
def dakroute(B, HZ, perc):
    """three plots on the Wachtrijplein's terrace east of it: flat-roofed two-storey houses, joined by plank bridges over the radial
    streets, a stair from the plaza's street up to the first roof (the chase over the roofs, the bag on a toeter)."""
    cx, cz, y = 6390, -3265, 113
    rw, thw = LB.V.polair(cx + .5, cz + .5)
    kand = []
    for p in perc:
        if p["y"] != y or B.vrij[p["I"], p["K"]].any():
            continue
        mi, mk = float(np.mean(p["I"])) + X0, float(np.mean(p["K"])) + Z0
        r, th = LB.V.polair(mi, mk)
        dth = hdiff(th, thw)
        if 4 < dth < 40:
            kand.append((dth, p))
    kand.sort(key=lambda q: q[0])
    route = [p for _, p in kand[:3]]
    TROEP["route"] = []
    for n, p in enumerate(route):
        H = HZ.huis(p["I"], p["K"], y, seed=3000 + n, stijl=dict(plat=True, verd=2, kleur=["white", "light_blue", "yellow"][n]))
        B.vrij[p["I"], p["K"]] = True
        TROEP["route"].append(H)


def dakroute_af(B, HZ):
    """after drawing: bridges, the stair, the toeter with the bag, the anchors on the roofs."""
    W = B.W
    hs = TROEP.get("route") or []
    if not hs:
        return
    top = hs[0]["top"]                       # stand height on the roofs
    # bridges: between consecutive roofs, the cells of the radial street between them at the roofs' mid radius
    for a, b in zip(hs[:-1], hs[1:]):
        ra = np.hypot(B.X[a["I"], a["K"]] - LB.V.C[0], B.Z[a["I"], a["K"]] - LB.V.C[1])
        rm = float(np.median(ra))
        _, tha = LB.V.polair(B.X[a["I"], a["K"]], B.Z[a["I"], a["K"]])
        _, thb = LB.V.polair(B.X[b["I"], b["K"]], B.Z[b["I"], b["K"]])
        t0, t1 = sorted([float(np.max(tha)), float(np.min(thb))]) if hdiff(float(np.mean(thb)), float(np.mean(tha))) > 0 else \
            sorted([float(np.min(tha)), float(np.max(thb))])
        loop, leuning = set(), set()
        for th in np.arange(t0 - .6, t1 + .6, .04):
            for dr in (-2, -1, 0, 1, 2):
                x, z = LB.V.P(rm + dr, th)
                c = (int(math.floor(x)), int(math.floor(z)))
                (loop if abs(dr) <= 1 else leuning).add(c)
        leuning -= loop
        for (x, z) in loop | leuning:
            i, k = B.ij(x, z)
            if HZ.lab[i, k] == 0:
                W.zet(x, top - 1, z, "minecraft:spruce_planks")
                W.zet(x, top, z, "minecraft:spruce_fence" if (x, z) in leuning else None)
            elif (x, z) in loop and "stone_brick_wall" in W.get(x, top, z):
                W.zet(x, top, z, None)
    # the stair from the street to the first roof: along the front of the first house, outside it
    h0 = hs[0]
    voor = HZ.voorkant(h0, set(zip(h0["I"].tolist(), h0["K"].tolist())), HZ.lab)
    if voor:
        voor.sort(key=lambda q: LB.V.polair(q[0] + X0 + .5, q[1] + Z0 + .5)[1])
        i, k, f = voor[0]
        ddx, ddz = DIR[f]
        x0, z0 = i + X0 + ddx, k + Z0 + ddz                # the street cell in front of the first front cell
        # run along the face: direction = from voor[0] towards voor[-1]
        i1, k1, _ = voor[-1]
        g = facing_van(i1 - i, k1 - k)
        gx, gz = DIR[g]
        y = h0["y0"]
        n = top - y
        for s in range(n):
            x, z = x0 + gx * s, z0 + gz * s
            W.vul(x, y + s + 1, z, x, y + s + 3, z, None)
            W.zet(x, y + s, z, f"minecraft:stone_brick_stairs[facing={g},half=bottom,shape=straight,waterlogged=false]")
            W.vul(x, y - 1, z, x, y + s - 1, z, "minecraft:stone_bricks")
        # the top step lands on a small walk at roof height that leads onto the nearest roof cell of the first house
        x, z = x0 + gx * n, z0 + gz * n
        I0, K0 = h0["I"] + X0, h0["K"] + Z0
        j = int(np.argmin(np.abs(I0 - x) + np.abs(K0 - z)))
        hx, hz = int(I0[j]), int(K0[j])
        pad = [(x, z)]
        while pad[-1] != (hx, hz):
            px, pz = pad[-1]
            if px != hx:
                px += 1 if hx > px else -1
            else:
                pz += 1 if hz > pz else -1
            pad.append((px, pz))
        for (px, pz) in pad:
            i, k = B.ij(px, pz)
            if HZ.lab[i, k] == 0:
                W.zet(px, top - 1, pz, "minecraft:smooth_stone")
            W.vul(px, top, pz, px, top + 2, pz, None)
        TROEP["route_trap"] = (x0, y, z0)
    # anchors on the roofs; a toeter with the bag on the last roof
    for n, H in enumerate(hs):
        I, K = H["I"], H["K"]
        j = len(I) // 2
        x, z = I[j] + X0, K[j] + Z0
        if n == 0:
            B.anker("zone11_dak_krabbel", x, top, z)
        if n == len(hs) - 1:
            B.decor(x, top, z, "toeter", "south")
            B.anker("zone11_toeter_tas", x + 1, top, z)
            B.anker("zone11_brievenbus_3", x - 1, top, z)


# ================================================================================================== bouw / na_huizen
def bouw(B, HZ):
    perc, _ = ST.percelen(B)
    TROEP["perc"] = perc
    loket(B)                               # (De Lange-Vingerpoort's gatehouse and decor: land4)
    paleis(B)
    wachtrij(B)
    omroep(B)
    kleurkelder(B, HZ, perc)
    oude_kleur(B, HZ, perc)
    buis = ST.buis_masker(B)
    TROEP["buis"] = buis
    draisine_halte(B, buis)
    posterpleinen(B, perc, buis)
    dakroute(B, HZ, perc)
    # De Lange-Vingerpoort's street and the plaza of the gate: no houses within 12 of the passage
    (g3x, g3z), _ = LB.V.poort(3)
    B.vrij |= B.schijf(g3x, g3z, 14)


def na_huizen(B, HZ):
    kleurkelder_inrichten(B, HZ)
    dakroute_af(B, HZ)
    school_af(B, HZ)


def school_af(B, HZ):
    H = TROEP.get("school")
    if H and "deur" in H:
        dx, dy, dz, f = H["deur"]
        B.W.bord(dx + DIR[f][0], dy + 2, dz + DIR[f][1], ["SCHOOL", "juf Pommel", "", ""], hout="spruce", muur=f)
        I, K = H["I"], H["K"]
        j = len(I) // 2
        B.W.zet(I[j] + X0, H["top"] + 2, K[j] + Z0, "minecraft:bell[attachment=floor,facing=north,powered=false]")
    H = TROEP.get("pommel")
    if H and "deur" in H:
        dx, dy, dz, f = H["deur"]
        B.W.bord(dx + DIR[f][0], dy + 2, dz + DIR[f][1], ["Mevr. Pommel", "", "", ""], hout="spruce", muur=f)


# ================================================================================================== the json
GEBIEDEN = {   # contract areas moved onto the build (same id, soort, lv, ring: contract's)
    "zone11_kleurkelder": ("rust", [96, 96]),
    "zone11_loket": ("rust", [97, 97]),
    "zone11_stempelkolos": ("baas", [97, 97]),
    "zone11_stempelpaleis": ("wild", [97, 97]),
    "zone11_omroeptoren": ("rust", [98, 98]),
}


def schrijf_json(B, pad):
    plek = TROEP.get("kelder", {}).get("portaal")
    if plek:
        import sys
        sys.path.insert(0, os.path.join(LB.VR, "stadsleven"))
        import terugportalen as TP
        B.ankers["zone11_terugportaal_kleurkelder"] = list(TP.poi_van("zone11_kleurkelder", *plek))
    pl = {k: v for k, v in sorted(B.ankers.items())}
    geb = []
    k = TROEP.get("kelder", {})
    if "c" in k:
        geb.append(dict(id="zone11_kleurkelder", vorm="rond", soort="rust", lv=[96, 96], ring=3, biome="keizerrijk", keizer=False,
                        cx=k["c"][0], cz=k["c"][1], straal=16))
    cx, cz = LOKET
    geb.append(dict(id="zone11_loket", vorm="rond", soort="rust", lv=[97, 97], ring=3, biome="keizerrijk", keizer=False, cx=cx, cz=cz, straal=28))
    cx, cz = PALEIS
    geb.append(dict(id="zone11_stempelkolos", vorm="rond", soort="baas", lv=[97, 97], ring=3, biome="keizerrijk", keizer=False, cx=cx, cz=cz,
                    straal=19, minY=110, maxY=135))
    x1, z1, x2, z2 = ARCH
    geb.append(dict(id="zone11_stempelpaleis", vorm="doos", soort="wild", lv=[97, 97], ring=3, biome="keizerrijk", keizer=False,
                    x1=x1 - 6, z1=PALEIS[1] - 26, x2=x2 + 30, z2=z2 + 2, minY=108, maxY=150))
    cx, cz = OMROEP
    geb.append(dict(id="zone11_omroeptoren", vorm="rond", soort="rust", lv=[98, 98], ring=3, biome="keizerrijk", keizer=False, cx=cx, cz=cz,
                    straal=16))
    uit = {"_": "GENERATED by tools/vadsrijk/zone11/land3.py (slice land3, Grauwhoven): the exact anchors of ring III (they win over "
                "contract/land; the story's relative spots with the same id too) and the areas moved onto the build.",
           "gebouwd": True, "plekken": pl, "gebieden": geb,
           "leidingen": ({"oostkust": {"spoor": [], "stops": [], "trappen": [],
                                       "hellingen": [["helling_kleurkelder", *[int(q) for q in TROEP["halte"]]]]}} if TROEP.get("halte") else {}),
           "land3": {"decor": B.tellers, "posterpleinen": {k: TROEP.get(k) for k, _, _ in PLEINEN},
                     "halte_kleurkelder": TROEP.get("halte"), "portaal_kleurkelder": TROEP.get("kelder", {}).get("portaal")}}
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(uit, f, ensure_ascii=False, indent=1, default=lambda q: q.item() if hasattr(q, "item") else str(q))
    log("plekken", len(pl), "->", pad)
