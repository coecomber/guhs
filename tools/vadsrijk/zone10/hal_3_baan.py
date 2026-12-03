"""Zone 10, hall 3 Dieptal: De Lorrietoren (the hoist tower in the north of De Put, its top = the start of De Lorrierace, stand y 94) and the
rails of the race on their trestles (schragen), from the spelen slice's track (tools/vadsrijk/zone10/spelen/lorriebaan.py, read only).

The track: `lorriebaan.data()` (spine = the safe way, three chords with a gap). Every rail lies on a plank bed; every 4th cell a trestle bent of
two dark-oak posts down to the ground with ties every 7; where the track runs inside the rock (the last stretch along the foot of terrace 46)
a groove is cut (the rock skin closes it again). Posts never stand on a built walking route.
"""
import json
import math
import os
import sys

import hal_3_kit as K

HIER = os.path.dirname(os.path.abspath(__file__))
SNAPSHOT = os.path.join(HIER, "hal_3_lorriebaan.json")
TOREN = (5110, 94, -3000)          # = zone10_lorrietoren (the track follows this anchor; keep it here)


def baan_data():
    """the spelen slice's track; from its module when present (own tree after the merge, else its worktree), else the snapshot."""
    for p in (os.path.join(HIER, "spelen"), os.path.abspath(os.path.join(HIER, "..", "..", "..", "..", "guhs_vw_z10_spelen", "tools", "vadsrijk",
                                                                          "zone10", "spelen"))):
        if os.path.exists(os.path.join(p, "lorriebaan.py")):
            sys.path.insert(0, p)
            try:
                import lorriebaan as LB
                d = LB.data()
                with open(SNAPSHOT, "w", encoding="utf-8", newline="\n") as f:
                    json.dump(d, f, separators=(",", ":"))
                    f.write("\n")
                return d, p
            finally:
                sys.path.remove(p)
    with open(SNAPSHOT, encoding="utf-8") as f:
        return json.load(f), SNAPSHOT


def lijnen(d):
    """[(points, gap or None)]: the spine and the three chords (each chord with its two spine ends)."""
    sp = [tuple(p) for p in d["spoor"]]
    uit = [(sp, None)]
    for w in d["wissels"]:
        uit.append(([sp[w["van"]]] + [tuple(p) for p in w["kort"]] + [sp[w["tot"]]], tuple(w["gat"])))
    return uit


# ------------------------------------------------------------------ the tower
def toren(B):
    W = B.W
    cx, ty, cz = TOREN
    vl = 34
    top = ty - 1                     # platform block
    hout, paal, plank = "spruce_planks", "stripped_dark_oak_log[axis=y]", "dark_oak_planks"
    # walls 7 x 7 (x cx-3..cx+3), hollow 5 x 5, core 3 x 3 solid
    for y in range(vl, top):
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                rand = max(abs(dx), abs(dz)) == 3
                hoek = abs(dx) == 3 and abs(dz) == 3
                if hoek:
                    W.zet(cx + dx, y, cz + dz, paal)
                elif rand:
                    raam = (y - vl) % 6 in (2, 3) and abs(dx + dz) % 3 == 1
                    if (y - vl) % 6 == 0:
                        W.zet(cx + dx, y, cz + dz, "stripped_spruce_log[axis=%s]" % ("x" if abs(dz) == 3 else "z"))
                    else:
                        W.zet(cx + dx, y, cz + dz, "spruce_fence" if raam else hout)
                elif max(abs(dx), abs(dz)) <= 1:
                    W.zet(cx + dx, y, cz + dz, plank)
                else:
                    W.zet(cx + dx, y, cz + dz, "air")
    # the square spiral: corners (-2,-2) (2,-2) (2,2) (-2,2); north side east, east side south, south side west, west side north
    ring = [(-2, -2, None)]
    for x in (-1, 0, 1):
        ring.append((x, -2, "east"))
    ring.append((2, -2, None))
    for z in (-1, 0, 1):
        ring.append((2, z, "south"))
    ring.append((2, 2, None))
    for x in (1, 0, -1):
        ring.append((x, 2, "west"))
    ring.append((-2, 2, None))
    for z in (1, 0, -1):
        ring.append((-2, z, "north"))
    h = vl
    gaten = []
    for t in range(5):
        for k, (dx, dz, f) in enumerate(ring):
            if f is not None:
                h += 1
                W.zet(cx + dx, h - 1, cz + dz, K.trap("spruce", f))
                if t == 4 and k >= 13:
                    gaten.append((cx + dx, cz + dz, h, f))
            elif h > vl:
                W.zet(cx + dx, h - 1, cz + dz, hout)
            B.route.add((cx + dx, h, cz + dz))
    # doors (north wall at the first corner): stand 34 and 58 (corner after 2 turns)
    for y in (vl, vl + 24):
        W.vul(cx - 2, y, cz - 3, cx - 2, y + 1, cz - 3, "air")
        W.zet(cx - 2, y + 2, cz - 3, "stripped_spruce_log[axis=x]")
    # platform 11 x 11, railing, hole over the last flight
    W.vul(cx - 5, top, cz - 5, cx + 5, top, cz + 5, hout)
    for (x, z, hh, f) in gaten:
        if hh < ty:
            W.zet(x, top, z, "air")
        else:
            W.zet(x, top, z, K.trap("spruce", f))
    for dx in range(-5, 6):
        for dz in range(-5, 6):
            if max(abs(dx), abs(dz)) == 5:
                W.zet(cx + dx, ty, cz + dz, "spruce_fence")
            B.route.add((cx + dx, ty, cz + dz))
    for (x, z, hh, f) in gaten:
        if hh < ty:
            W.zet(x + 1, ty, z, "spruce_fence")
    W.zet(cx - 1, ty, cz + 2, "spruce_fence")
    for dx, dz in ((-5, -5), (5, -5), (-5, 5), (5, 5)):
        W.zet(cx + dx, ty + 1, cz + dz, K.lantaarn())
    # the head frame (hijsbok): two A-legs and a wheel over the west half (decor, above walking height)
    for dz in (-4, 4):
        for k in range(15):
            W.zet(round(cx - 4 + 3 * k / 14), ty + k, cz + dz, "stripped_dark_oak_log[axis=y]")
            W.zet(round(cx + 2 - 3 * k / 14), ty + k, cz + dz, "stripped_dark_oak_log[axis=y]")
    W.vul(cx - 1, ty + 14, cz - 4, cx - 1, ty + 14, cz + 4, "stripped_dark_oak_log[axis=z]")
    for k in range(24):
        a = k / 24 * 2 * math.pi
        W.zet(cx - 1, round(ty + 11 + 3 * math.sin(a)), round(cz + 3 * math.cos(a)), "dark_oak_planks")
    W.zet(cx - 1, ty + 11, cz, "dark_oak_log[axis=x]")
    for y in range(ty + 3, ty + 11):
        W.zet(cx - 1, y, cz + 3, "iron_chain[axis=y,waterlogged=false]")
    # bridge at 58 from the north door to the north shelf
    brug_y = vl + 23
    z = cz - 4
    while z > cz - 40:
        if 57 <= B.vloer_onder(cx - 2, z, brug_y + 2) <= 60:
            break
        for x in (cx - 3, cx - 2, cx - 1):
            W.zet(x, brug_y, z, hout)
            W.vul(x, brug_y + 1, z, x, brug_y + 3, z, "air")
            B.route.add((x, brug_y + 1, z))
        W.zet(cx - 4, brug_y + 1, z, "spruce_fence")
        W.zet(cx, brug_y + 1, z, "spruce_fence")
        W.zet(cx - 4, brug_y, z, "stripped_spruce_log[axis=z]")
        W.zet(cx, brug_y, z, "stripped_spruce_log[axis=z]")
        z -= 1
    W.zet(cx - 4, brug_y + 2, cz - 6, K.lantaarn())
    B.brug_eind = (cx - 2, brug_y + 1, z)
    B.plek("zone10_lorrietoren", cx, ty, cz)
    B.plek("zone10_remmeloos", cx - 2, ty, cz + 2)
    return gaten


# ------------------------------------------------------------------ the rails on trestles
def sporen(B):
    """(rail shapes {(x, y, z): shape}, the lines as ordered cell lists): computed only, nothing built."""
    d, bron = baan_data()
    B.notities.append(f"lorriebaan: track from {bron}")
    lijst_lijnen = [K.rasterlijn(punten, gat=gat) for punten, gat in lijnen(d)]
    vormen = {}
    for cel in lijst_lijnen:
        vormen.update({k: v for k, v in K.rails_vorm(set(cel)).items() if k not in vormen})
    B.baan = vormen
    B.baan_lijnen = lijst_lijnen
    B.baan_bezet = set()
    for (x, y, z) in vormen:
        for dy in (-1, 0, 1, 2):
            B.baan_bezet.add((x, y + dy, z))
    return vormen, lijst_lijnen


def lorriebaan(B):
    W = B.W
    vormen, lijst_lijnen = B.baan, B.baan_lijnen
    groef = 0
    for (x, y, z), vorm in vormen.items():
        bed = W.get(x, y - 1, z)
        in_rots = not W.open[x - K.HW.X1, y - K.HW.Y1, z - K.HW.Z1] and not B.W.gebouwd[x - K.HW.X1, y - K.HW.Y1, z - K.HW.Z1]
        if in_rots:
            groef += 1
            for dy in range(0, 4):
                W.zet(x, y + dy, z, "air")
        if bed in ("minecraft:air", "minecraft:cave_air") or bed.startswith("minecraft:spruce_fence"):
            W.zet(x, y - 1, z, "spruce_planks")
        W.zet(x, y, z, f"rail[shape={vorm},waterlogged=false]")
    # trestle bents every 4th cell along each line
    palen = 0
    for cel in lijst_lijnen:
        laatste = -99
        for i in range(len(cel)):
            x, y, z = cel[i]
            # a bent every 6 cells; over the floor of De Put (the Boorworm's arena) only every 12, so the fight keeps its room
            in_put = B.vloer(x, z) <= 35
            arena = in_put and math.hypot(x - 5148, z + 2930) < 44
            if i - laatste < (16 if arena else 11 if in_put else 6):
                continue
            laatste = i
            v = cel[min(len(cel) - 1, i + 1)]
            u = cel[max(0, i - 1)]
            dx, dz = v[0] - u[0], v[2] - u[2]
            px, pz = (0, 1) if abs(dx) >= abs(dz) else (1, 0)
            vl = B.vloer(x, z)
            if vl < 0 or y - 1 - vl < 3:
                continue
            kant = []
            for s in (-1, 1):
                qx, qz = x + s * px, z + s * pz
                if B.is_route(qx, qz):
                    continue
                kant.append((qx, qz))
                W.zet(qx, y - 1, qz, "spruce_planks")
                yy = y - 2
                while yy >= 20 and W.lucht(qx, yy, qz) and W.open[qx - K.HW.X1, yy - K.HW.Y1, qz - K.HW.Z1]:
                    W.zet(qx, yy, qz, "stripped_dark_oak_log[axis=y]")
                    yy -= 1
                palen += 1
            if len(kant) == 2:
                for yy in range(y - 8, 20, -7):
                    if W.lucht(x, yy, z) and W.open[x - K.HW.X1, yy - K.HW.Y1, z - K.HW.Z1] and not B.is_route(x, z, yy):
                        if W.get(kant[0][0], yy, kant[0][1]).startswith("minecraft:stripped_dark_oak_log") and \
                                W.get(kant[1][0], yy, kant[1][1]).startswith("minecraft:stripped_dark_oak_log"):
                            W.zet(x, yy, z, "dark_oak_planks")
    # buffer at the finish
    x, y, z = lijst_lijnen[0][-1]
    B.notities.append(f"lorriebaan: {len(vormen)} rail blocks, {palen} posts (bents every 6, over De Put 11, in the arena 16), groove cells {groef}, finish {x},{y},{z}")
    B.baan = vormen
    return vormen
