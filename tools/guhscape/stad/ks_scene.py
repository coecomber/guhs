"""Knabbelstede (Guhscape, Guhs 1.14): the starter town, 150x150 blocks. GENERATOR COPY of the approved concept scene
guhscape/renders/_bron/knabbelstede.py; the changes are marked "GEN:" (doors on the floor, the Hertogsbrug deck, open gates,
Het Terugvindhuisje of Oma Opraap, the NPC spots of the mod). maak_knabbelstede.py turns it into the mod's structure.

(original docstring:) conceptscene van de beginstad, 150x150 blokken.

Eigen indeling (geen OSRS-stad): de rivier de Knabbel loopt diagonaal van noordoost naar zuidwest.
Het kasteeltje ligt op een omgracht eilandje in de bocht (noordoost), het plein in het midden,
de kerk in het zuidwesten, de watermolen met graanvelden in het westen, de weides (koeien, schapen)
op de overkant (noordwest), het kippenerf achter het kookhuis.

    S, POI = bouw()      # Scene + lijst bezienswaardigheden (naam, x, z, kort)
Coordinaten: scene-x oost, scene-z zuid, maaiveld y = G (6). Kaartcoordinaten in RENDERS.md = scene-coords.
"""
import math, random
import numpy as np
import ks_vol as V
import ks_bouw as B
from ks_bouw import P, M, st, sl

N = 150
Y = 44
G = 6            # bovenkant gras
WAT = 5          # wateroppervlak
R = random.Random(11)
B.R.seed(5)

RIVIER = [(130, -6), (123, 9), (111, 19), (95, 25), (80, 32), (66, 42), (52, 53), (38, 62), (26, 71), (14, 82),
          (2, 92), (-6, 98)]
HALF = 5.4       # halve rivierbreedte
# slotgracht rond het kasteeleiland (binnenrand) en kasteelmuren
GRACHT = (98, 30, 131, 61)    # buitenrand x1 z1 x2 z2 van de gracht (4 breed)
MUUR = (104, 34, 124, 54)     # buitenmaten van de ringmuur

POI = []


def poi(naam, x, z, kort=""):
    POI.append((naam, x, z, kort))


# ---------------------------------------------------------------- terrein
def seg_dist(px, pz, pts):
    px = np.asarray(px, float)
    pz = np.asarray(pz, float)
    best = np.full(px.shape, 1e9)
    t_best = np.zeros(px.shape)
    acc = 0.0
    for (ax, az), (bx, bz) in zip(pts[:-1], pts[1:]):
        dx, dz = bx - ax, bz - az
        L2 = dx * dx + dz * dz
        t = np.clip(((px - ax) * dx + (pz - az) * dz) / L2, 0, 1)
        d = np.hypot(px - (ax + t * dx), pz - (az + t * dz))
        m = d < best
        best[m] = d[m]
        t_best[m] = acc + t[m] * math.sqrt(L2)
        acc += math.sqrt(L2)
    return best, t_best


XX, ZZ = np.meshgrid(np.arange(N), np.arange(N), indexing="ij")
DRIV, TRIV = seg_dist(XX, ZZ, RIVIER)
BREED = HALF + 0.8 * np.sin(TRIV / 13.0) + 0.5 * np.sin(TRIV / 5.3)
RIV = DRIV <= BREED


def in_gracht(x, z):
    x1, z1, x2, z2 = GRACHT
    if not (x1 <= x <= x2 and z1 - 30 <= z <= z2):
        return False
    binnen = (x1 + 4 <= x <= x2 - 4) and (z <= z2 - 4)
    return not binnen and z >= 0


GRACHTM = np.zeros((N, N), bool)
for x in range(GRACHT[0], GRACHT[2] + 1):
    for z in range(0, GRACHT[3] + 1):
        if in_gracht(x, z) and (z >= 18 if x < 115 else z >= 4):
            GRACHTM[x, z] = True
# molen-inham (water bij het rad)
INHAM = np.zeros((N, N), bool)
INHAM[33:39, 62:72] = True
WATERM = RIV | GRACHTM | INHAM


def hoogte(x, z):
    """Maaiveld: vlak dorp, zachte heuveltjes op de noordoever, eiland iets hoger."""
    h = G
    noord = (z + x * 0.75) < 95   # globale noordwestoever
    if noord:
        h += int(round(0.9 * math.sin(x / 9.0) * math.cos(z / 11.0) + 0.4 * math.sin((x + z) / 6.0)))
        h = max(G, h)
    if MUUR[0] - 1 <= x <= MUUR[2] + 1 and MUUR[1] - 1 <= z <= MUUR[3] + 1:
        h = G + 1
    elif GRACHT[0] + 4 <= x <= GRACHT[2] - 4 and z <= GRACHT[3] - 4 and z > 20:
        h = G + 1 if (MUUR[0] - 3 <= x <= MUUR[2] + 3 and MUUR[1] - 3 <= z <= MUUR[3] + 3) else G
    if x > 132 and z < 40:
        h += 1 + int(math.sin(z / 5.0) > 0.3)
    return h


HGT = np.zeros((N, N), int)


def terrein(S):
    for x in range(N):
        for z in range(N):
            if WATERM[x, z]:
                d = DRIV[x, z] if RIV[x, z] else 2.0
                rand = BREED[x, z] - DRIV[x, z] if RIV[x, z] else 1.5
                diep = 1 if rand < 1.5 else (2 if rand < 3 else 3)
                bed = WAT - diep
                bodem = P["zand"] if rand < 1.5 else R.choice([P["grind"], P["zand"], P["modder"], P["grind"]])
                S.fill(x, 0, z, x, bed - 3, z, P["steen"])
                S.fill(x, bed - 2, z, x, bed - 1, z, P["aarde"])
                S.set(x, bed, z, bodem)
                S.fill(x, bed + 1, z, x, WAT, z, M + "water")
                HGT[x, z] = WAT - 1
            else:
                h = hoogte(x, z)
                HGT[x, z] = h
                S.fill(x, 0, z, x, h - 4, z, P["steen"])
                S.fill(x, h - 3, z, x, h - 1, z, P["aarde"])
                # oevers: zandrandje
                naast_water = WATERM[max(0, x - 1):x + 2, max(0, z - 1):z + 2].any()
                S.set(x, h, z, P["zand"] if (naast_water and R.random() < 0.55 and RIV[max(0, x - 1):x + 2, max(0, z - 1):z + 2].any())
                      else P["gras"])


def top(x, z):
    return HGT[x, z]


# ---------------------------------------------------------------- paden en pleinen
def pad(S, pts, w=3.0, blok=None, rand=True):
    """Pad langs een polyline: bovenste blok wordt padblok (dirt_path), randjes grof/grind."""
    xs = np.arange(N)
    d, _ = seg_dist(XX, ZZ, pts)
    m = (d <= w / 2) & ~WATERM
    for x, z in zip(*np.nonzero(m)):
        y = HGT[x, z]
        cur = S.get(x, y, z)
        if cur not in (P["gras"], P["zand"]):
            continue
        b = blok or P["pad"]
        if rand and d[x, z] > w / 2 - 0.8 and R.random() < 0.45:
            b = R.choice([P["grof"], P["grind"], P["pad"]])
        S.set(x, y, z, b)
        S.set(x, y + 1, z, "minecraft:air")


def plein(S, x1, z1, x2, z2):
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            r = R.random()
            b = P["plein"] if r < 0.5 else P["plein3"] if r < 0.7 else P["kassei"] if r < 0.9 else P["mosplein"]
            # rand van het plein: gladde band
            if x in (x1, x2) or z in (z1, z2):
                b = P["plein2"]
            S.set(x, HGT[x, z], z, b)


def strooi(S, x1, z1, x2, z2, kans, blokken, alleen_gras=True):
    for x in range(max(0, x1), min(N - 1, x2) + 1):
        for z in range(max(0, z1), min(N - 1, z2) + 1):
            if WATERM[x, z] or R.random() > kans:
                continue
            y = HGT[x, z]
            if alleen_gras and S.get(x, y, z) != P["gras"]:
                continue
            if S.is_air(x, y + 1, z):
                b = R.choice(blokken)
                if b.endswith("tall_grass"):
                    S.set(x, y + 1, z, b + "[half=lower]")
                    S.set(x, y + 2, z, b + "[half=upper]")
                else:
                    S.set(x, y + 1, z, b)


# ---------------------------------------------------------------- gebouwen
def huisje(S, x1, z1, x2, z2, voor, dak="dak_bruin", h=5, leem=None, naam=None, kort="", deur_op=None):
    """Vakwerkhuisje; voor = kant met deur/gezicht (north/south/east/west)."""
    y = G + 1
    for x in range(x1 - 1, x2 + 2):
        for z in range(z1 - 1, z2 + 2):
            S.fill(x, y, z, x, y + 14, z, "minecraft:air")
    S.fill(x1, G, z1, x2, G, z2, P["sokkel"])
    B.vakwerk_muren(S, x1, z1, x2, z2, y, h, leem=leem)
    nok = "z" if voor in ("north", "south") else "x"
    if (x2 - x1) < (z2 - z1) and voor in ("east", "west"):
        nok = "x"
    B.zadeldak(S, x1, z1, x2, z2, y + h, dak, nok, voor=voor)
    mx, mz = (x1 + x2) // 2, (z1 + z2) // 2
    if deur_op is not None:
        mx, mz = deur_op
    if voor == "south":
        B.deur(S, mx, y, z2, "south"); dpos = (mx, z2 + 1)   # GEN: y (on the floor), not y + 1
        for x in (x1 + 2, x2 - 2):
            if x != mx: B.raam(S, x, y + 2, z2, "south")
        B.raam(S, x1, y + 2, mz, "west"); B.raam(S, x2, y + 2, mz, "east")
    elif voor == "north":
        B.deur(S, mx, y, z1, "north"); dpos = (mx, z1 - 1)
        for x in (x1 + 2, x2 - 2):
            if x != mx: B.raam(S, x, y + 2, z1, "north")
        B.raam(S, x1, y + 2, mz, "west"); B.raam(S, x2, y + 2, mz, "east")
    elif voor == "east":
        B.deur(S, x2, y, mz, "east"); dpos = (x2 + 1, mz)
        for z in (z1 + 2, z2 - 2):
            if z != mz: B.raam(S, x2, y + 2, z, "east")
        B.raam(S, mx, y + 2, z1, "north"); B.raam(S, mx, y + 2, z2, "south")
    else:
        B.deur(S, x1, y, mz, "west"); dpos = (x1 - 1, mz)
        for z in (z1 + 2, z2 - 2):
            if z != mz: B.raam(S, x1, y + 2, z, "west")
        B.raam(S, mx, y + 2, z1, "north"); B.raam(S, mx, y + 2, z2, "south")
    # stoepje voor de deur
    S.set(dpos[0], G, dpos[1], P["kassei"])
    # roze bloemetjes langs de voorgevel
    for k in range(-3, 4):
        if voor in ("north", "south"):
            bx, bz = mx + k, (z2 + 1 if voor == "south" else z1 - 1)
        else:
            bx, bz = (x2 + 1 if voor == "east" else x1 - 1), mz + k
        if abs(k) >= 2 and S.is_air(bx, G + 1, bz) and S.get(bx, G, bz) == P["gras"]:
            S.set(bx, G + 1, bz, P["roze_bloem"])
    if naam:
        poi(naam, (x1 + x2) / 2, (z1 + z2) / 2, kort)
    return dpos


def schoorsteen(S, x, z, y1, y2):
    S.fill(x, y1, z, x, y2, z, M + "bricks")
    S.set(x, y2 + 1, z, M + "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")


# ---- kasteeltje van de hertog
def kasteel(S):
    x1, z1, x2, z2 = MUUR
    y = G + 2            # eiland ligt op G+1
    hm = 6               # muurhoogte
    S.fill(x1 - 1, G + 1, z1 - 1, x2 + 1, G + 1, z2 + 1, P["gras"])
    # binnenplaats: kasseien en gras
    for x in range(x1 + 1, x2):
        for z in range(z1 + 1, z2):
            S.set(x, G + 1, z, R.choice([P["kassei"], P["plein"], P["grof"], P["plein"]]))

    def steen():
        r = R.random()
        return P["burcht"] if r < 0.62 else P["burcht_mos"] if r < 0.82 else P["burcht_barst"] if r < 0.92 else P["sokkel"]
    # ringmuur
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if x in (x1, x2) or z in (z1, z2):
                for yy in range(G + 1, y + hm):
                    S.set(x, yy, z, steen())
                # kantelen
                if (x + z) % 2 == 0:
                    S.set(x, y + hm, z, P["burcht"])
                else:
                    S.set(x, y + hm, z, sl(M + "stone_brick_slab"))
    # weergang aan de binnenkant
    for x in range(x1 + 1, x2):
        for z in range(z1 + 1, z2):
            if x in (x1 + 1, x2 - 1) or z in (z1 + 1, z2 - 1):
                S.set(x, y + hm - 1, z, sl(M + "spruce_slab", "top"))
    # hoektorens (vierkant 5x5, spits leien dak met oortjes)
    for (cx, cz, f) in ((x1, z1, "north"), (x2, z1, "north"), (x1, z2, "south"), (x2, z2, "south")):
        for x in range(cx - 2, cx + 3):
            for z in range(cz - 2, cz + 3):
                for yy in range(G + 1, y + hm + 4):
                    edge = abs(x - cx) == 2 or abs(z - cz) == 2
                    S.set(x, yy, z, steen() if edge else "minecraft:air")
        # schietgaten
        for yy in (y + 2, y + hm + 1):
            for (dx, dz) in ((0, -2), (0, 2), (-2, 0), (2, 0)):
                S.set(cx + dx, yy, cz + dz, M + "iron_bars")
        S.fill(cx - 2, y + hm + 4, cz - 2, cx + 2, y + hm + 4, cz + 2, P["burcht_rand"])
        B.kegeldak(S, cx, cz, 3, y + hm + 5, "dak_lei", rond=False, steil=1, facing=f)
    # poortgebouw in het zuiden
    gx = (x1 + x2) // 2
    for x in range(gx - 3, gx + 4):
        for z in range(z2 - 2, z2 + 3):
            for yy in range(G + 1, y + hm + 3):
                edge = abs(x - gx) == 3 or z in (z2 - 2, z2 + 2)
                S.set(x, yy, z, steen() if edge else "minecraft:air")
    for x in range(gx - 3, gx + 4):
        for z in range(z2 - 2, z2 + 3):
            S.set(x, y + hm + 3, z, P["burcht"] if (x + z) % 2 == 0 and (abs(x - gx) == 3 or z in (z2 - 2, z2 + 2))
                  else (sl(M + "stone_brick_slab") if (abs(x - gx) == 3 or z in (z2 - 2, z2 + 2)) else P["burcht_rand"]))
            S.set(x, y + hm + 2, z, P["burcht"] if not (abs(x - gx) == 3 or z in (z2 - 2, z2 + 2)) else S.get(x, y + hm + 2, z))
    # doorgang (3 breed, 4 hoog) met valhek-tralies boven en gezicht als sluitsteen
    for z in range(z2 - 2, z2 + 3):
        S.fill(gx - 1, G + 1, z, gx + 1, G + 1, z, P["kassei"])
        S.fill(gx - 1, G + 2, z, gx + 1, G + 5, z, "minecraft:air")
    S.fill(gx - 1, G + 5, z2 + 2, gx + 1, G + 5, z2 + 2, M + "iron_bars")
    S.set(gx, G + 7, z2 + 2, P["gezicht_steen"] + "[facing=south,stemming=0]")
    S.set(gx, G + 7, z2 - 2, P["gezicht_steen"] + "[facing=north,stemming=0]")
    for dx in (-2, 2):
        S.set(gx + dx, G + 6, z2 + 3, P["vaandel_o"] + "[facing=south]")
        S.set(gx + dx, G + 7, z2 + 3, P["vaandel_b"] + "[facing=south]")
        S.set(gx + dx, G + 8, z2 + 3, P["burcht"])
    # ophaalbrug over de gracht
    for z in range(z2 + 3, GRACHT[3] + 2):
        S.fill(gx - 1, G, z, gx + 1, G, z, M + "spruce_planks")
        S.set(gx - 2, G + 1, z, M + "spruce_fence"); S.set(gx + 2, G + 1, z, M + "spruce_fence")
        for x in range(gx - 2, gx + 3):
            S.fill(x, G - 2, z, x, G - 1, z, "minecraft:air") if False else None
    S.set(gx - 2, G + 2, GRACHT[3] + 1, M + "lantern[hanging=false,waterlogged=false]")
    S.set(gx + 2, G + 2, GRACHT[3] + 1, M + "lantern[hanging=false,waterlogged=false]")
    poi("Ophaalbrug", gx, GRACHT[3] - 1, "enige ingang van het eiland")

    # donjon / hertogshal: 13x9, drie lagen, voorgevel met gezicht naar het zuiden
    hx1, hz1, hx2, hz2 = x1 + 4, z1 + 3, x2 - 4, z1 + 11
    for x in range(hx1, hx2 + 1):
        for z in range(hz1, hz2 + 1):
            edge = x in (hx1, hx2) or z in (hz1, hz2)
            for yy in range(G + 2, G + 13):
                S.set(x, yy, z, steen() if edge else "minecraft:air")
    S.fill(hx1 + 1, G + 1, hz1 + 1, hx2 - 1, G + 1, hz2 - 1, M + "spruce_planks")
    # hoge ramen met roze guh-glas
    for x in range(hx1 + 2, hx2 - 1, 3):
        for yy in (G + 4, G + 5, G + 9, G + 10):
            S.set(x, yy, hz2, P["guhraam"])
            S.set(x, yy, hz1, P["guhraam"])
    for z in range(hz1 + 2, hz2 - 1, 3):
        for yy in (G + 9, G + 10):
            S.set(hx1, yy, z, P["guhraam"]); S.set(hx2, yy, z, P["guhraam"])
    hm2 = (hx1 + hx2) // 2
    B.deur(S, hm2, G + 2, hz2, "south", roze=True)
    S.fill(hm2 - 1, G + 1, hz2 + 1, hm2 + 1, G + 1, hz2 + 2, M + "polished_andesite")
    S.set(hm2, G + 1, hz2 + 1, st(M + "stone_brick_stairs", "north"))
    B.zadeldak(S, hx1, hz1, hx2, hz2, G + 13, "dak_lei", "z", voor="south", gevel=P["burcht"])
    # gezicht van steen ipv hout in de voorgevel (zadeldak zet hout; vervang)
    for yy in range(G + 13, G + 20):
        if "vadshout_gezicht" in S.get(hm2, yy, hz2):
            S.set(hm2, yy, hz2, P["gezicht_steen"] + "[facing=south,stemming=0]", roof=True)
    # grote vaandels naast de deur
    for dx in (-3, 3):
        S.set(hm2 + dx, G + 5, hz2 + 1, P["vaandel_o"] + "[facing=south]")
        S.set(hm2 + dx, G + 6, hz2 + 1, P["vaandel_b"] + "[facing=south]")
    schoorsteen(S, hx2 - 1, hz1 + 1, G + 13, G + 18)
    # binnenplaats: put, stal, oefenpop, bankjes
    S.set(x1 + 4, G + 2, z2 - 4, M + "cauldron")
    for (bx, bz) in ((x2 - 4, z2 - 4), (x2 - 5, z2 - 6)):
        S.set(bx, G + 2, bz, M + "hay_block[axis=y]")
    S.fill(x1 + 2, G + 2, z1 + 13, x1 + 3, G + 2, z1 + 15, M + "spruce_planks")  # stalletje
    S.set(x2 - 3, G + 2, z1 + 14, M + "spruce_fence"); S.set(x2 - 3, G + 3, z1 + 14, M + "hay_block[axis=y]")
    S.set(x2 - 3, G + 4, z1 + 14, M + "carved_pumpkin[facing=south]")
    # fakkels/lantaarns op de muur
    for x in range(x1 + 3, x2 - 2, 5):
        S.set(x, y + hm + 1, z2, M + "lantern[hanging=false,waterlogged=false]") if S.get(x, y + hm, z2) == P["burcht"] else None
    poi("Kasteeltje van hertog Knabbelaar", (x1 + x2) / 2, (z1 + z2) / 2, "ringmuur, 4 torens, hertogshal")
    poi("Slotgracht", GRACHT[2] - 2, 40, "gevoed door de rivier")
    # figuren
    # de hertog zwaait vanaf het poortgebouw (dak van de poort = y + hm + 3)
    S.fig += [("npc", gx + 0.5, y + hm + 4, z2 + 0.5, 180, {"rol": "hertog"}), ("kroon", gx + 0.5, y + hm + 4, z2 + 0.5, 0, {}),
              ("npc", gx - 1.2, G + 1, z2 + 4.5, 180, {"rol": "wachter"}),
              ("npc", gx + 2.2, G + 1, z2 + 4.5, 180, {"rol": "wachter"}),
              ("npc", x1 + 3.5, G + 2, z2 - 2.5, 140, {"rol": "guh"})]


# ---- kerkje
def kerk(S, x1, z1, x2, z2):
    """Schip x1..x2 (oost-west), toren aan de westkant; ingang in de noordgevel (naar het plein)."""
    y = G + 1
    S.fill(x1 - 6, G, z1 - 1, x2 + 1, G, z2 + 1, P["kassei"])
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            edge = x in (x1, x2) or z in (z1, z2)
            for yy in range(y, y + 6):
                S.set(x, yy, z, (P["kerksteen"] if R.random() < 0.75 else P["kerksteen2"]) if edge else "minecraft:air")
    # steunberen
    for x in range(x1 + 2, x2, 3):
        for zz in (z1 - 1, z2 + 1):
            S.fill(x, y, zz, x, y + 3, zz, P["kerksteen"])
            S.set(x, y + 4, zz, st(M + "tuff_brick_stairs", "south" if zz == z1 - 1 else "north"))
    # spitsboogramen met guh-glas-in-lood
    for x in range(x1 + 3, x2 - 1, 3):
        for zz in (z1, z2):
            S.fill(x, y + 2, zz, x, y + 4, zz, P["guhraam"])
    # oostgevel: rond roosvenster
    for (dz, dy) in ((0, 0), (-1, 0), (1, 0), (0, 1), (0, -1)):
        S.set(x2, y + 4 + dy, (z1 + z2) // 2 + dz, M + "pink_stained_glass")
    B.zadeldak(S, x1, z1, x2, z2, y + 6, "dak_lei", "x", voor="east", gevel=P["kerksteen"], oren=True)
    # toren
    tx1, tx2 = x1 - 5, x1
    tz1, tz2 = (z1 + z2) // 2 - 2, (z1 + z2) // 2 + 2
    for x in range(tx1, tx2 + 1):
        for z in range(tz1, tz2 + 1):
            edge = x in (tx1, tx2) or z in (tz1, tz2)
            for yy in range(y, y + 14):
                S.set(x, yy, z, P["kerksteen"] if edge else "minecraft:air")
    tcx, tcz = (tx1 + tx2) // 2, (tz1 + tz2) // 2
    # galmgaten + klok
    for (dx, dz) in ((0, -2), (0, 2), (-2, 0)):
        S.fill(tcx + dx, y + 11, tcz + dz, tcx + dx, y + 12, tcz + dz, "minecraft:air")
    S.set(tcx, y + 12, tcz, M + "bell[attachment=ceiling,facing=north,powered=false]")
    S.set(tcx, y + 13, tcz, P["kerksteen"])
    S.fill(tx1, y + 14, tz1, tx2, y + 14, tz2, P["kerksteen2"])
    B.kegeldak(S, tcx, tcz, 2, y + 15, "dak_lei", rond=False, steil=3, facing="north",
               spits=None)
    # ingang: noordkant van de toren
    B.deur(S, tcx, y, tz1, "north", roze=False)
    S.set(tcx, y + 3, tz1, P["gezicht_steen"] + "[facing=north,stemming=0]")
    poi("Kerkje (priester-guh, Gebed)", (x1 + x2) / 2, (z1 + z2) / 2, "altaar voor Gebed, guh-glas-in-lood")
    # kerkhofje ten zuiden
    gz1, gz2 = z2 + 3, z2 + 11
    B.hek(S, x1 - 4, gz1, x2, gz2, G + 1, M + "cobblestone_wall", poort=None)
    for x in range(x1 - 2, x2 - 1, 3):
        for z in range(gz1 + 2, gz2 - 1, 3):
            S.set(x, G + 1, z, M + "mossy_cobblestone_wall" if R.random() < 0.5 else M + "stone_brick_wall")
            S.set(x, G, z + 1, P["grof"])
    poi("Kerkhofje", (x1 + x2) / 2 - 2, (gz1 + gz2) / 2, "hier staat ook de terugkoop-NPC (grafsteentjes)")
    S.fig += [("npc", tcx + 0.5, G + 1, tz1 - 1.5, 180, {"rol": "priester"})]
    return (tcx, tz1 - 1)


# ---- watermolen
def molen(S, x1, z1, x2, z2):
    """Watermolen; het rad zit aan de westgevel in de molen-inham."""
    y = G + 1
    S.fill(x1, G, z1, x2, G, z2, P["sokkel"])
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            edge = x in (x1, x2) or z in (z1, z2)
            for yy in range(y, y + 4):
                S.set(x, yy, z, (P["sokkel"] if R.random() < 0.7 else P["sokkel2"]) if edge else "minecraft:air")
    B.vakwerk_muren(S, x1, z1, x2, z2, y + 4, 4, leem=P["plank"], frame=M + "stripped_dark_oak_log", sokkel=P["sokkel"])
    B.zadeldak(S, x1, z1, x2, z2, y + 8, "dak_donker", "z", voor="south")
    B.deur(S, (x1 + x2) // 2, y, z2, "south", roze=True)
    B.raam(S, x1 + 2, y + 5, z2, "south"); B.raam(S, x2 - 2, y + 5, z2, "south")
    # waterrad: verticaal vlak x = x1-2, as door de muur
    cx, cy, cz = x1 - 2, WAT + 1, (z1 + z2) // 2
    r = 4
    for z in range(cz - r - 1, cz + r + 2):
        for yy in range(cy - r - 1, cy + r + 2):
            d = math.hypot(z - cz, yy - cy)
            if r - 0.7 <= d <= r + 0.3:
                S.set(cx, yy, z, M + "stripped_spruce_log[axis=x]")
            elif d < r - 0.7 and (z == cz or yy == cy or abs(z - cz) == abs(yy - cy)):
                S.set(cx, yy, z, M + "spruce_fence")
            # schoepen
            if r - 0.7 <= d <= r + 0.3 and (z + yy) % 2 == 0:
                S.set(cx - 1, yy, z, M + "spruce_slab[type=double,waterlogged=false]") if False else None
    S.fill(cx, cy, cz, x1 - 1, cy, cz, M + "stripped_dark_oak_log[axis=x]")
    S.set(cx, cy, cz, M + "dark_oak_log[axis=x]")
    # meelzakken en hooi bij de deur
    S.set(x2 + 1, G + 1, z2 - 1, M + "barrel[facing=up,open=false]")
    S.set(x2 + 1, G + 1, z2 - 2, M + "hay_block[axis=y]")
    S.set(x2 + 1, G + 2, z2 - 2, M + "hay_block[axis=x]")
    poi("Watermolen (graan malen)", (x1 + x2) / 2, (z1 + z2) / 2, "rad in de molen-inham, maalsteen binnen")
    S.fig += [("npc", (x1 + x2) / 2 + 2.5, G + 1, z2 + 1.8, 200, {"rol": "boerin"})]


# ---- algemene winkel met luifel
def winkel(S, x1, z1, x2, z2):
    dpos = huisje(S, x1, z1, x2, z2, "west", "dak_mud", h=5, leem=P["leem2"],
                  naam="Algemene winkel 'De Volle Knapzak'", kort="emmers, potten, scharen, spinrokken")
    # luifel met roze/witte banen voor de westgevel
    lx = x1 - 1
    for z in range(z1 + 1, z2):
        for k, x in enumerate(range(lx - 2, lx + 1)):
            S.set(x, G + 4, z, M + ("pink_wool" if z % 2 == 0 else "white_wool"), roof=True)
    for z in (z1 + 1, z2 - 1):
        S.fill(lx - 2, G + 1, z, lx - 2, G + 3, z, M + "spruce_fence")
    # kraamtafel + waren
    for z in range(z1 + 2, z2 - 1):
        if abs(z - (z1 + z2) // 2) <= 1:
            continue
        S.set(lx - 1, G + 1, z, M + "barrel[facing=up,open=false]" if z % 3 else M + "spruce_slab[type=top,waterlogged=false]")
    S.set(lx - 1, G + 1, z1 + 2, M + "cauldron")
    S.fig += [("npc", lx - 0.5, G + 1, (z1 + z2) / 2 + 1.5, 270, {"rol": "guh"})]


# ---- kookhuis
def kookhuis(S, x1, z1, x2, z2):
    huisje(S, x1, z1, x2, z2, "south", "dak_bruin", h=5, leem=P["leem"],
           naam="Kookhuis van Kok Smikkel", kort="keuken + oven; start kok-quest")
    schoorsteen(S, x2 - 2, z1 + 1, G + 3, G + 12)
    S.fill(x2 - 2, G + 1, z1 + 1, x2 - 2, G + 2, z1 + 1, M + "smoker[facing=south,lit=true]")
    # buitenkeuken: tafeltje met ketel
    S.set(x1 - 2, G + 1, z2, M + "cauldron")
    S.set(x1 - 2, G + 1, z2 - 1, M + "barrel[facing=up,open=false]")
    S.fig += [("npc", (x1 + x2) / 2 + 2.5, G + 1, z2 + 1.6, 190, {"rol": "kok"})]


def put(S, cx, cz):
    """Plein-put met guh-gezichtjes; dit is het respawnpunt."""
    y = HGT[cx, cz]
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            if (dx, dz) == (0, 0):
                S.set(cx, y, cz, M + "water")
                S.set(cx, y - 1, cz, M + "water")
            else:
                S.set(cx + dx, y + 1, cz + dz, M + "stone_bricks" if abs(dx) + abs(dz) == 2 else M + "stone_brick_slab[type=bottom,waterlogged=false]")
    for (dx, dz) in ((-1, -1), (1, 1), (-1, 1), (1, -1)):
        S.set(cx + dx, y + 2, cz + dz, M + "spruce_fence")
        S.set(cx + dx, y + 3, cz + dz, M + "spruce_fence")
    for dx in range(-2, 3):
        S.set(cx + dx, y + 4, cz - 1, B.stair_s("dak_bruin", "south"), roof=True)
        S.set(cx + dx, y + 4, cz + 1, B.stair_s("dak_bruin", "north"), roof=True)
        S.set(cx + dx, y + 5, cz, B.sl(M + "spruce_slab", "bottom"), roof=True)
        S.set(cx + dx, y + 4, cz, M + "spruce_planks", roof=True)
    S.set(cx, y + 3, cz, M + "lantern[hanging=true,waterlogged=false]")
    B.oortjes(S, cx + 0.5, y + 5.5, cz + 0.5, "south", afstand=1.3, langs="x", sc=0.9)
    poi("Plein met put (respawn)", cx, cz, "hier kom je terug na doodgaan")


# ---- weides
def weide(S, x1, z1, x2, z2, poort, dieren, n, stal=None, open_poort=False):
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if (x in (x1, x2) or z in (z1, z2)) and not WATERM[x, z]:
                S.set(x, HGT[x, z] + 1, z, M + "spruce_fence")
    px, pz, f = poort
    # GEN: open = True for the chicken yard (an open gate has no collision: the click-to-walk can pass); meadows stay shut
    S.set(px, HGT[px, pz] + 1, pz, f"{M}spruce_fence_gate[facing={f},in_wall=false,open={'true' if open_poort else 'false'},powered=false]")
    k = 0
    while k < n:
        x = R.uniform(x1 + 2, x2 - 2)
        z = R.uniform(z1 + 2, z2 - 2)
        xi, zi = int(x), int(z)
        if WATERM[xi, zi] or not S.is_air(xi, HGT[xi, zi] + 1, zi) and "grass" not in S.get(xi, HGT[xi, zi] + 1, zi):
            continue
        S.fig.append((dieren(k), x, HGT[xi, zi] + 1, z, R.uniform(0, 360), {"roze": True} if dieren(k) == "schaap" and k == 3 else {}))
        k += 1


def bouw():
    S = V.Scene(N, Y, N)
    S.fig = []
    S.oren = []
    POI.clear()
    terrein(S)

    # ------------------------------------------------ paden (eerst, gebouwen overschrijven)
    PLEIN = (74, 70, 94, 86)
    PUT = (84, 78)
    pad(S, [(114, 62), (108, 66), (100, 70), (94, 74)], 3.6)                 # kasteelweg
    pad(S, [(74, 78), (67, 72), (61, 64), (59, 57)], 3.4)                     # westweg naar de brug
    pad(S, [(59, 39), (58, 33), (60, 24), (66, 18)], 2.6)                     # noordoever: naar de koeien
    pad(S, [(58, 34), (50, 36), (46, 38)], 2.4)                               # noordoever: naar de schapen
    pad(S, [(84, 86), (84, 100), (85, 118), (84, 135), (86, 150)], 3.6)       # zuidweg (naar de hoofdstad)
    pad(S, [(104, 68), (118, 70), (134, 69), (150, 71)], 3.2)                 # oostweg (naar bos en mijnberg)
    pad(S, [(74, 84), (68, 86), (62, 87)], 2.6)                               # pleintje -> kerk
    pad(S, [(71, 46), (72, 58), (74, 70)], 2.4)                               # steiger -> plein
    pad(S, [(61, 64), (52, 70), (46, 75)], 2.4)                               # westweg -> molen
    pad(S, [(46, 78), (46, 104)], 2.0)                                        # tussen de graanvelden
    pad(S, [(94, 82), (100, 88), (104, 94)], 2.2)                             # plein -> moestuin
    plein(S, *PLEIN)

    # ------------------------------------------------ brug over de rivier (stenen boogbrug, noord-zuid)
    bx = 59
    for z in range(38, 58):
        dek = G + 1 if 40 <= z <= 55 else G   # GEN: 40..55 (was 41..54: a dip behind each stair)
        for x in range(bx - 2, bx + 3):
            if x in (bx - 2, bx + 2):
                S.set(x, dek, z, M + "stone_bricks")
                if 40 <= z <= 55:
                    S.set(x, dek + 1, z, M + "stone_brick_wall")
            else:
                S.set(x, dek, z, M + "stone_bricks" if R.random() < 0.7 else M + "polished_andesite")
                S.set(x, dek + 1, z, "minecraft:air")
        # boogpijlers
        if z in (44, 51):
            S.fill(bx - 2, 1, z, bx + 2, dek - 1, z, M + "stone_bricks")
        if 41 <= z <= 54 and z not in (44, 51):
            for x in range(bx - 2, bx + 3):
                S.set(x, dek - 1, z, M + "stone_brick_slab[type=top,waterlogged=false]")
    for z in (40, 55):
        S.set(bx - 2, G + 3, z, M + "lantern[hanging=false,waterlogged=false]")
        S.set(bx + 2, G + 3, z, M + "lantern[hanging=false,waterlogged=false]")
    for z in (39, 56):
        for x in range(bx - 1, bx + 2):
            S.set(x, G + 1, z, st(M + "stone_brick_stairs", "south" if z == 39 else "north"))
    poi("Knabbelbrug", bx, 47, "stenen brug naar de weides")

    # ------------------------------------------------ aanlegsteiger (bootje van het Guhschool-eilandje)
    for z in range(34, 46):
        for x in (70, 71, 72):
            S.set(x, WAT + 1, z, M + "spruce_planks" if z % 4 else M + "stripped_spruce_log[axis=x]")
        if z % 4 == 0:
            S.fill(70, 1, z, 70, WAT, z, M + "spruce_log[axis=y]")
            S.fill(72, 1, z, 72, WAT, z, M + "spruce_log[axis=y]")
    S.set(70, WAT + 2, 34, M + "lantern[hanging=false,waterlogged=false]")
    # bootje: romp van sparrenhout
    bxo, bzo = 66, 36
    for z in range(bzo, bzo + 7):
        w = 1 if z in (bzo, bzo + 6) else 2
        for x in range(bxo - w + 1, bxo + w):
            S.set(x, WAT, z, M + "spruce_planks")
        S.set(bxo - w, WAT + 1, z, M + "spruce_slab[type=bottom,waterlogged=false]")
        S.set(bxo + w, WAT + 1, z, M + "spruce_slab[type=bottom,waterlogged=false]")
    S.fill(bxo, WAT + 1, bzo + 3, bxo, WAT + 5, bzo + 3, M + "spruce_fence")
    S.fill(bxo - 1, WAT + 3, bzo + 3, bxo + 1, WAT + 5, bzo + 3, M + "pink_wool")
    S.set(bxo, WAT + 6, bzo + 3, M + "white_wool")
    poi("Steiger + bootje", 69, 39, "aankomst vanaf het Guhschool-eilandje")
    S.fig += [("npc", 71.5, WAT + 2, 40.5, 270, {"rol": "guh"})]

    # ------------------------------------------------ kasteel
    kasteel(S)

    # ------------------------------------------------ plein en omgeving
    put(S, *PUT)
    kookhuis(S, 76, 60, 88, 67)
    winkel(S, 96, 72, 104, 82)
    # marktkraampjes op het plein
    for (kx, kz, kl) in ((78, 73, "white_wool"), (89, 73, "pink_wool")):
        for x in range(kx - 1, kx + 2):
            S.set(x, G + 3, kz, M + kl, roof=True)
            S.set(x, G + 3, kz + 1, M + ("pink_wool" if kl == "white_wool" else "white_wool"), roof=True)
        S.set(kx - 1, G + 1, kz, M + "spruce_fence"); S.set(kx + 1, G + 1, kz, M + "spruce_fence")
        S.set(kx - 1, G + 2, kz, M + "spruce_fence"); S.set(kx + 1, G + 2, kz, M + "spruce_fence")
        S.set(kx, G + 1, kz + 1, M + "barrel[facing=up,open=false]")
        S.set(kx - 1, G + 1, kz + 1, M + "hay_block[axis=y]" if kl == "white_wool" else M + "melon")
    for (lx, lz) in ((75, 71), (93, 71), (75, 85), (93, 85)):
        B.lantaarnpaal(S, lx, G + 1, lz)
    # bankjes
    for (bx2, bz2, f) in ((80, 82, "north"), (88, 82, "north")):
        S.set(bx2, G + 1, bz2, st(M + "spruce_stairs", f)); S.set(bx2 + 1, G + 1, bz2, st(M + "spruce_stairs", f))
    S.fig += [("npc", 82.5, G + 1, 80.5, 30, {"rol": "guh"}), ("npc", 86.5, G + 1, 76.2, 230, {"rol": "boerin"}),
              ("npc", 80.5, G + 1, 74.8, 160, {"rol": "smid"}), ("guh_speler", 84.5, G + 1, 81.0, 180, {})]

    # ------------------------------------------------ kippenerf achter het kookhuis
    weide(S, 76, 48, 90, 57, (82, 57, "south"), lambda k: "kip", 12, open_poort=True)
    S.fill(86, G + 1, 50, 89, G + 1, 53, M + "spruce_planks")
    S.fill(86, G + 2, 50, 89, G + 2, 50, M + "spruce_planks"); S.fill(86, G + 2, 53, 89, G + 2, 53, M + "spruce_planks")
    S.fill(85, G + 3, 50, 90, G + 3, 53, M + "hay_block[axis=x]", roof=True)
    S.set(87, G + 2, 51, M + "hay_block[axis=y]")
    B.oortjes(S, 87.5, G + 4, 51.5, "south", afstand=1.2, sc=0.9)
    poi("Kippenerf + hok", 83, 52, "eieren rapen (kok-quest)")

    # ------------------------------------------------ kerk + huizen in het zuiden
    kerk(S, 57, 89, 70, 97)
    huisje(S, 74, 94, 80, 101, "east", "dak_bruin", naam="Huisje", kort="")
    huisje(S, 89, 95, 96, 103, "west", "dak_grijs", leem=P["leem2"], naam="Herberg 'Het Dikke Vadsje'", kort="eten, roddels")
    huisje(S, 73, 109, 80, 116, "east", "dak_donker", naam="Huisje", kort="")
    huisje(S, 89, 112, 95, 119, "west", "dak_bruin", naam="Huisje", kort="")
    huisje(S, 97, 88, 103, 93, "north", "dak_bruin", leem=P["leem2"], naam="Huisje", kort="")
    huisje(S, 116, 73, 123, 79, "north", "dak_donker", naam="Smidse", kort="aambeeld + oven (Smeden)")
    S.set(119, G + 1, 72, M + "anvil[facing=east]"); S.set(121, G + 1, 71, M + "blast_furnace[facing=north,lit=true]")
    huisje(S, 132, 73, 139, 79, "north", "dak_bruin", naam="Huisje", kort="")
    huisje(S, 135, 57, 141, 63, "south", "dak_grijs", naam="Huisje", kort="")
    huisje(S, 110, 86, 116, 92, "west", "dak_bruin", leem=P["leem2"], naam="Moestuinhuisje", kort="")
    huisje(S, 74, 124, 80, 130, "east", "dak_grijs", leem=P["leem2"], naam="Huisje", kort="")
    huisje(S, 90, 127, 96, 133, "west", "dak_donker", naam="Huisje", kort="")
    # GEN: Het Terugvindhuisje of Oma Opraap (NAMEN/KAART: behind the church), with a path from the south road around the
    # churchyard wall (the path never comes within 1 block of that wall: pad() clears the block above grass)
    huisje(S, 58, 111, 64, 116, "north", "dak_bruin", leem=P["leem2"], naam="Het Terugvindhuisje", kort="Oma Opraap")
    pad(S, [(84, 104), (72, 104), (71.5, 110.5), (61, 110.5)], 2.0)
    # oefenveldje van de wacht: strooien poppen (geen guhs!) en een wapenrek
    B.hek(S, 99, 112, 113, 122, G + 1, poort=(99, 117, "west"))
    for x in range(100, 113):
        for z in range(113, 122):
            S.set(x, G, z, R.choice([P["grof"], P["pad"], P["grind"], P["grof"]]))
    for (px, pz) in ((103, 115), (107, 115), (111, 115), (103, 119), (107, 119)):
        S.set(px, G + 1, pz, M + "spruce_fence")
        S.set(px, G + 2, pz, M + "hay_block[axis=y]")
        S.set(px, G + 3, pz, M + "target")
    S.fill(111, G + 1, 120, 112, G + 1, 120, M + "spruce_slab[type=top,waterlogged=false]")
    S.set(100, G + 1, 113, M + "barrel[facing=up,open=false]")
    pad(S, [(86, 117), (99, 117)], 2.0)
    poi("Oefenveldje van de wacht", 106, 117, "strooien oefenpoppen (eerste combat)")
    S.fig += [("npc", 105.5, G + 1, 117.5, 90, {"rol": "wachter"})]
    # moestuin (Landbouw)
    for x in range(100, 108):
        for z in range(97, 106):
            if x == 104:
                S.set(x, G, z, M + "water")
                continue
            S.set(x, G, z, M + "farmland[moisture=7]")
            S.set(x, G + 1, z, R.choice([M + "carrots[age=7]", M + "potatoes[age=7]", M + "beetroots[age=3]",
                                         "guhs:roze_graan_plant[age=3]"]))
    B.hek(S, 99, 96, 108, 106, G + 1, poort=(103, 96, "north"))
    poi("Moestuin (Landbouw)", 104, 101, "eerste kweekbakjes")

    # ------------------------------------------------ watermolen + graanvelden
    molen(S, 39, 64, 47, 73)
    for (fx1, fz1, fx2, fz2) in ((27, 84, 44, 94), (27, 96, 44, 104)):
        for x in range(fx1, fx2 + 1):
            for z in range(fz1, fz2 + 1):
                if WATERM[x, z]:
                    continue
                if (z - fz1) % 5 == 2 and x not in (fx1, fx2):
                    S.set(x, G, z, M + "water")
                    continue
                S.set(x, G, z, M + "farmland[moisture=7]")
                S.set(x, G + 1, z, M + "wheat[age=7]" if R.random() < 0.93 else M + "wheat[age=5]")
    for (hx, hz) in ((45, 96), (25, 92), (49, 84)):
        S.set(hx, G + 1, hz, M + "hay_block[axis=y]")
    poi("Graanvelden", 36, 94, "graan plukken (kok-quest)")

    # ------------------------------------------------ overkant: koeienweide en schapenweide
    weide(S, 62, 3, 88, 18, (66, 18, "south"), lambda k: "koe", 9)
    S.set(64, HGT[64, 5] + 1, 5, "guhs:guh_voerbak[facing=south,voer=2]")
    S.set(86, HGT[86, 16] + 1, 16, M + "water_cauldron[level=3]")
    poi("Koeienweide", 75, 10, "koe melken (kok-quest)")
    weide(S, 12, 22, 42, 46, (42, 38, "east"), lambda k: "schaap", 12)
    poi("Schapenweide", 26, 34, "schapen scheren (wol-quest)")
    # spinhuisje + scheerstal naast de schapen
    huisje(S, 45, 26, 51, 32, "south", "dak_donker", leem=P["leem2"], naam="Spinhuisje van Oma Pluis", kort="wol spinnen (wol-quest)")
    S.set(44, HGT[44, 35] + 1, 35, "guhs:scheerstal[facing=east,snoet=slaapt]")
    S.fig += [("npc", 44.5, HGT[44, 37] + 1, 37.5, 270, {"rol": "boerin"}),
              ("npc", 64.5, HGT[64, 20] + 1, 20.5, 0, {"rol": "boerin"})]

    # ------------------------------------------------ bomen
    def vrij(x, z, r=2):
        if not (2 <= x < N - 2 and 2 <= z < N - 2):
            return False
        y = HGT[x, z]
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                xx, zz = x + dx, z + dz
                if not (0 <= xx < N and 0 <= zz < N) or WATERM[xx, zz]:
                    return False
                if S.get(xx, HGT[xx, zz], zz) != P["gras"] or not S.is_air(xx, HGT[xx, zz] + 1, zz):
                    return False
        return True
    # wilgen langs de rivier
    for t in range(0, 230, 11):
        for kant in (-1, 1):
            # punt op afstand BREED+3 van de rivier
            pass
    cand = np.argwhere((DRIV > BREED + 1.5) & (DRIV < BREED + 4.5) & ~GRACHTM)
    R.shuffle(cand := [tuple(c) for c in cand])
    geplant = []
    for (x, z) in cand:
        if len(geplant) >= 16:
            break
        # GEN: spacing 8 and a free 5x5 (was 11 / 7x7: only 3 willows came up instead of the 16 of RENDERS.md)
        if all(math.hypot(x - a, z - b) > 8 for (a, b) in geplant) and vrij(x, z, 2):
            B.wilg(S, x, HGT[x, z] + 1, z, h=R.randint(3, 4), r=R.uniform(2.6, 3.4))
            geplant.append((x, z))
    # eiken en dennen aan de randen
    zones = [(130, 84, 149, 149, 0.012), (0, 105, 70, 149, 0.01), (96, 120, 149, 149, 0.012), (88, 0, 125, 14, 0.02),
             (0, 0, 60, 20, 0.012), (134, 20, 149, 56, 0.02), (100, 108, 128, 120, 0.01), (0, 50, 22, 70, 0.02)]
    for (zx1, zz1, zx2, zz2, kans) in zones:
        for x in range(zx1, zx2 + 1):
            for z in range(zz1, zz2 + 1):
                if R.random() < kans and vrij(x, z, 2) and all(math.hypot(x - a, z - b) > 5 for (a, b) in geplant):
                    if R.random() < 0.7:
                        B.boom(S, x, HGT[x, z] + 1, z, h=R.randint(4, 6), r=R.uniform(2.2, 3.0))
                    else:
                        B.den(S, x, HGT[x, z] + 1, z, h=R.randint(6, 9))
                    geplant.append((x, z))
    # bloemen en gras
    strooi(S, 0, 0, N - 1, N - 1, 0.07, [M + "short_grass", M + "short_grass", M + "short_grass", M + "tall_grass",
                                         M + "dandelion", M + "poppy", M + "cornflower", P["roze_bloem"]])
    # waterleliën en riet
    for x in range(N):
        for z in range(N):
            if RIV[x, z] and R.random() < 0.015:
                S.set(x, WAT + 1, z, M + "lily_pad")
            elif not WATERM[x, z] and RIV[max(0, x - 1):x + 2, max(0, z - 1):z + 2].any() and R.random() < 0.06 \
                    and S.is_air(x, HGT[x, z] + 1, z) and S.get(x, HGT[x, z], z) in (P["gras"], P["zand"]):
                S.fill(x, HGT[x, z] + 1, z, x, HGT[x, z] + 2, z, M + "sugar_cane")
    poi("Wilgen langs de Knabbel", 30, 60, "Houthakken (wilg), vissen bij de brug")
    poi("Rivier de Knabbel", 100, 21, "")
    poi("Oostweg -> Bos met mijnberg", 146, 68, "")
    poi("Zuidweg -> Hoofdstad", 86, 146, "")
    return S, POI


if __name__ == "__main__":
    import time
    t = time.time()
    S, pois = bouw()
    print("gebouwd in %.1fs" % (time.time() - t), len(S.pal), "blokken", len(S.fig), "figuren", len(S.oren), "oren")
    for p in pois:
        print(p)
