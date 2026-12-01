"""Zone 8: De Kroonruine above the ground: a round ruin in the shape of a crown, an old table ring under the open sky, the hatch with the
stairs to the kerker (y 10-60 below stays free for slice bazen) and the king's plank. Interface: see veld.py."""
import math

import numpy as np

import veld as V
from veld import F, Mix, hash3, trap, plaat, stam, lantaarn, PI, wentel

PLEK = (5330, 68, -300)
N = 10
H = [13, 5, 10, 3, 12, 8, 2, 11, 6, 9]
SCHACHT = 60                                             # walk height at the foot of the hatch stairs (the kerker starts here)


def grond(G):
    x, y, z = PLEK
    if not ((np.abs(G.X - x) < 90) & (np.abs(G.Z - z) < 90)).any():
        return
    G.vlak(x, z, 26, y, 40, ruis=1.0)
    G.mat[np.hypot(G.X - x, G.Z - z) < 20] = 9
    G.pad([(x, z + 18, y), (x, z + 30, y)], 4, 4)


def bouw(W, x=PLEK[0], y=PLEK[1], z=PLEK[2], log=None):
    W.omw(x, z, y - 3, [20.5, 20.2], F.STEEN)
    W.omw(x, z, y - 1, [20], F.STEEN)
    W.omw(x, z, y, [20.4] * 22, None)
    W.omw(x, z, y, [17.6] * 5, F.STEEN, hol=1.4)
    for k in range(N):
        a = k / N * 2 * PI
        W.omw(x + 17 * math.cos(a), z + 17 * math.sin(a), y - 2, [3.4] * (H[k] + 2), F.STEEN, hol=1.4)
        W.omw(x + 17 * math.cos(a), z + 17 * math.sin(a), y - 1, [3.2], F.STEEN)
    for k in (0, 2, 4, 7):                                # the gold points of the crown
        a = k / N * 2 * PI
        W.omw(x + 17 * math.cos(a), z + 17 * math.sin(a), y + H[k] - 1, [2.8], F.STEEN)
        W.omw(x + 17 * math.cos(a), z + 17 * math.sin(a), y + H[k], [2.6, 1.8, 1.0], Mix(("gold_block", 3), ("weathered_cut_copper", 1), seed=2))
    # opening to the south, cobbled threshold
    F.poort(W, x, z + 17, y, 90, 5, 6, 8)
    W.vul(x - 2, y - 1, z + 13, x + 2, y - 1, z + 30, Mix(("mossy_cobblestone", 2), ("cobblestone", 2), seed=2))
    # floor: ring of planks (the old table top lies in the ground), gold heart
    W.omw(x, z, y - 1, [13.6], Mix(("stone_bricks", 5), ("mossy_stone_bricks", 3), ("cracked_stone_bricks", 1), seed=5, vlek=4))
    W.omw(x, z, y - 1, [9.2], "spruce_planks")
    W.omw(x, z, y - 1, [9.2], "stripped_dark_oak_log[axis=y]", hol=1.0)
    # twelve seats around the hatch: most broken, all facing the middle
    for k in range(12):
        a = k / 12 * 2 * PI + .26
        px, pz = x + 11.3 * math.cos(a), z + 11.3 * math.sin(a)
        if math.sin(a) > .9 and abs(math.cos(a)) < .3:
            continue
        f = ("west" if math.cos(a) < 0 else "east") if abs(math.cos(a)) > abs(math.sin(a)) else ("north" if math.sin(a) < 0 else "south")
        W.zet(px, y, pz, trap("stone_brick", f) if k % 3 else plaat("stone_brick"))
        dx, dz = F.RICHT[f]
        if k % 4 != 2:
            W.zet(math.floor(px) + dx, y, math.floor(pz) + dz, "stone_bricks")
            if k % 3 == 1:
                W.zet(math.floor(px) + dx, y + 1, math.floor(pz) + dz, "mossy_stone_brick_wall")
    # the hatch: a round shaft with stairs in half steps, spiralling once around; closed ring wall low around it, open in the south
    r0, r1 = 1.4, 4.2
    W.omw(x, z, SCHACHT - 1, [5.4] * (y - SCHACHT), F.STEEN)
    W.omw(x, z, SCHACHT, [r1] * (y - SCHACHT), None)
    W.omw(x, z, y - 1, [5.2], "stripped_dark_oak_log[axis=y]", hol=1.0)
    wentel(W, x, z, r0, r1 + .1, SCHACHT, y, math.radians(90) + math.radians(560), -math.radians(560), F.STEEN, plaat("stone_brick"), dik=2, vrij=4)
    W.omw(x, z, SCHACHT, [r0] * (y - SCHACHT + 2), "chiseled_stone_bricks")
    W.zet(x, y + 2, z, lantaarn())
    b = W.box(x - 6, y, z - 6, x + 6, y, z + 6)
    if b:
        sl, X, Y_, Z = b
        d, a = np.hypot(X + .5 - x, Z + .5 - z), np.degrees(np.arctan2(Z + .5 - z, X + .5 - x))
        W.put(sl, (d > 4.3) & (d <= 5.35) & ~((a > 62) & (a < 152)), "stone_brick_wall", X, Y_, Z)
    W.omw(x, z, SCHACHT - 1, [5.4], "polished_andesite")
    for q in (0, 2, 4):
        a = q * PI / 3
        W.zet(x + 3.6 * math.cos(a), SCHACHT + 3, z + 3.6 * math.sin(a), "wall_torch[facing=%s]" % ("west" if q == 0 else "east")) if q != 2 else None
    # five shields on the inside of the north wall; the fifth hangs at ankle height
    for k, o in enumerate(("beer", "zwaan", "hert", "das")):
        a = math.radians(-129 + 26 * k)
        px, pz = x + 15.6 * math.cos(a), z + 15.6 * math.sin(a)
        n = 3
        wx, wz = int(math.floor(px)), int(math.floor(pz))
        W.vul(wx, y, wz, wx, y + 3, wz, F.STEEN)
        blok = "chiseled_stone_bricks" if o == "das" else {"beer": "red_terracotta", "zwaan": "blue_terracotta", "hert": "green_terracotta"}[o]
        W.zet(wx, y + n, wz, blok)
        W.zet(wx, y + n - 1, wz, blok)
        if o != "das":
            V.banier(W, wx, y + n, wz + 1, "south", o)
    W.zet(x + 3, y, z - 15, "purple_terracotta")
    W.vul(x + 3, y + 1, z - 15, x + 3, y + 3, z - 15, F.STEEN)
    W.bord(x, y + 1, z - 15, ["NA U.", "NEE, NA U.", "NEE...", "(de rest zit"], muur="south")
    W.bord(x + 1, y + 1, z - 15, ["onder de vloer)", "", "", ""], muur="south")
    W.vul(x - 1, y, z - 16, x + 2, y + 3, z - 16, F.STEEN)
    # the king's plank: a shelf with the plate where the last knabbel used to lie
    W.vul(x - 9, y + 1, z - 12, x - 7, y + 1, z - 12, "dark_oak_slab[type=top,waterlogged=false]")
    W.vul(x - 9, y, z - 13, x - 7, y + 3, z - 13, F.STEEN)
    W.zet(x - 8, y + 2, z - 12, "flower_pot")
    W.zet(x - 9, y, z - 12, "spruce_fence")
    W.zet(x - 7, y, z - 12, "spruce_fence")
    W.bord(x - 8, y + 3, z - 12, ["De plank van", "Koning Guhrthur", "NIET AANKOMEN", "(Guhrthur ook niet)"], muur="south")
    # moss, rubble and ferns; never on the way from the gate to the hatch
    for k in range(70):
        a, r = float(hash3(k, 0, 1, 2)) * 6.28, 12 + float(hash3(k, 1, 1, 2)) * 11
        px, pz = math.floor(x + r * math.cos(a)), math.floor(z + r * math.sin(a))
        if abs(px - x) < 4 and pz > z:
            continue
        if W.leeg(px, y, pz) and not W.leeg(px, y - 1, pz):
            W.zet(px, y, pz, "moss_carpet" if k % 3 else "mossy_cobblestone_slab[type=bottom,waterlogged=false]" if k % 2 else "fern" if "grass" in W.get(px, y - 1, pz) else "moss_carpet")
    for q in (-5, 5):
        W.vul(x + q, y, z + 24, x + q, y + 1, z + 24, "mossy_stone_brick_wall")
        W.zet(x + q, y + 2, z + 24, lantaarn())
    V.zet_ankers(W, ankers(x, y, z))


def ankers(x=PLEK[0], y=PLEK[1], z=PLEK[2]):
    return {"z8_kroonruine": (x, y, z + 22), "z8_kroonruine_luik": (x - 1, y, z + 6), "z8_kerker_ingang": (x, y, z + 8), "z8_kerker_schacht": (x + 1, SCHACHT, z - 3),
            "z8_schilden": (x, y, z - 12), "z8_koningsplank": (x - 8, y, z - 10), "anker_z8_vijfde_schild": (x + 3, y, z - 14)}
