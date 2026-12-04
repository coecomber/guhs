"""Zone 10, hall 3 Dieptal: the miners' town on the terraces (BOUWPLAN10 2.4, VERHAAL10 4.3/4.4/6.3/7.1/13.3).

Every building is a facade on a terrace with its room cut into the rock of the riser behind it (cave houses): the ploeghuis with De Gelukswand
(east, terrace 82), the smidse of Hamerteen (east, 70), miners' houses, twelve numbered shafts and the rubble of Schacht 13 (west, 58), the
Spaarschacht (west, 46). Buildings stand square to the world grid; the walls of the hall run diagonally, so a facade stands one block in
front of the riser at its middle and the rock is cut away or filled where the riser wanders.
"""
import math

import hal_3_kit as K

HW = K.HW


def sign_be(regels, kleur="black", glow=False):
    r = (list(regels) + ["", "", "", ""])[:4]
    kant = {"messages": [{"text": t} for t in r], "color": kleur, "has_glowing_text": bool(glow)}
    leeg = {"messages": [{"text": ""} for _ in range(4)], "color": "black", "has_glowing_text": False}
    return {"id": "minecraft:sign", "is_waxed": True, "front_text": kant, "back_text": leeg}


def bord(B, x, y, z, facing, regels, hout="spruce", kleur="black", glow=False):
    B.zet(x, y, z, f"{hout}_wall_sign[facing={facing},waterlogged=false]", sign_be(regels, kleur, glow))


class Gevel:
    """a world-aligned building on wall s: local (u, w, y): u = depth into the rock (0 = facade), w = along the wall (-half..half), y up."""

    def __init__(self, B, a_c, s, R, L):
        self.B, self.W = B, B.W
        self.s, self.R, self.L = s, R, L
        self.kijk = K.naar_hal(s)                 # the facade looks into the hall
        self.wand = K.OMG[self.kijk]
        dx, dz = K.RICHT[self.wand]               # u = into the rock
        self.ux, self.uz = dx, dz
        self.wx, self.wz = (-dz, dx)              # w along the wall
        xr, zr = K.xz(a_c, s * R)
        # the riser at the middle: walk from the terrace side until rock (base floor above L)
        x0, z0 = xr - 3 * dx, zr - 3 * dz
        for k in range(8):
            x1, z1 = x0 + dx, z0 + dz
            if B.vloer(x1, z1) > L + 2 or B.vloer(x1, z1) < 0:
                break
            x0, z0 = x1, z1
        self.x0, self.z0 = x0, z0                  # facade cell (u = 0) at w = 0: the last terrace cell before the rock

    def p(self, u, w):
        return self.x0 + u * self.ux + w * self.wx, self.z0 + u * self.uz + w * self.wz

    def zet(self, u, w, y, s, be=None):
        x, z = self.p(u, w)
        self.B.zet(x, self.L + y, z, s, be)

    def get(self, u, w, y):
        x, z = self.p(u, w)
        return self.W.get(x, self.L + y, z)

    def kamer(self, u0, u1, w0, w1, y0, y1, vloer="spruce_planks", plafond=None):
        for u in range(u0, u1 + 1):
            for w in range(w0, w1 + 1):
                for y in range(y0, y1 + 1):
                    self.zet(u, w, y, "air")
                if vloer:
                    self.zet(u, w, y0 - 1, vloer)
                if plafond:
                    self.zet(u, w, y1 + 1, plafond)

    def wereld(self, u, w, y):
        x, z = self.p(u, w)
        return x, self.L + y, z

    def trap(self, mat, naar, half="bottom"):
        """stairs whose high side is toward naar ('wand' = into the rock, 'hal' = out)."""
        return K.trap(mat, self.wand if naar == "wand" else self.kijk, half)

    def opzij(self, teken):
        """compass name of +w (teken 1) or -w (teken -1)."""
        return K.kijk_naar(teken * self.wx, teken * self.wz)

    def voorplein_vrij(self, w0, w1, diep=3):
        """the terrace cells in front of the facade stay free (rails, posts): reserve them."""
        for u in range(-diep, 0):
            for w in range(w0, w1 + 1):
                x, y, z = self.wereld(u, w, 0)
                self.B.vrij.add((x, y, z))


def gevel_basis(G, half, hoog=4, mat="spruce_planks", paal="stripped_spruce_log[axis=y]", balk=None, deur=True, ramen=True):
    """a timber facade at u = 0 from w -half..half, y 0..hoog-1, a beam and an awning on top, a door in the middle."""
    balk = balk or ("stripped_spruce_log[axis=%s]" % ("z" if G.wx == 0 else "x"))
    for w in range(-half, half + 1):
        for y in range(0, hoog):
            G.zet(0, w, y, paal if abs(w) == half else mat)
        G.zet(0, w, hoog, balk)
        G.zet(-1, w, hoog, G.trap("spruce", "wand"))
        G.zet(0, w, -1, "cobblestone")
    if ramen:
        for w in (-half + 2, half - 2):
            if abs(w) >= 2:
                G.zet(0, w, 1, "glass_pane")
                G.zet(0, w, 2, "glass_pane")
    if deur:
        d = G.kijk
        G.zet(0, 0, 0, f"spruce_door[facing={d},half=lower,hinge=left,open=false,powered=false]")
        G.zet(0, 0, 1, f"spruce_door[facing={d},half=upper,hinge=left,open=false,powered=false]")
        G.zet(-1, 0, hoog - 1, K.lantaarn(True))
    # the rock face left and right of the facade stays closed: fill the gap between facade and riser
    for w in (-half - 1, half + 1):
        for y in range(0, hoog + 1):
            for u in range(0, 3):
                x, yy, z = G.wereld(u, w, y)
                if G.W.lucht(x, yy, z) and not G.B.W.gebouwd[x - HW.X1, yy - HW.Y1, z - HW.Z1]:
                    G.zet(u, w, y, "stone")


# ------------------------------------------------------------------ a miner's house
def huis(B, a_c, s, R, L, nr):
    G = Gevel(B, a_c, s, R, L)
    G.kamer(1, 5, -2, 2, 0, 3, "spruce_planks", None)
    for w in (-2, 2):
        for u in (1, 5):
            G.zet(u, w, 3, "stripped_spruce_log[axis=y]")
    gevel_basis(G, 3)
    bed = G.wand
    kleur = ["red", "blue", "green", "yellow", "orange", "cyan"][nr % 6]
    G.zet(5, -2, 0, f"{kleur}_bed[facing={bed},occupied=false,part=head]")
    G.zet(4, -2, 0, f"{kleur}_bed[facing={bed},occupied=false,part=foot]")
    G.zet(5, 2, 0, "barrel[facing=up,open=false]")
    G.zet(4, 2, 0, "crafting_table")
    G.zet(5, 0, 0, "composter[level=0]")
    G.zet(3, 0, 3, K.lantaarn(True))
    G.zet(2, 1, 0, "brown_carpet")
    G.zet(3, 1, 0, "brown_carpet")
    G.voorplein_vrij(-3, 3)
    return G


# ------------------------------------------------------------------ the ploeghuis with De Gelukswand
def ploeghuis(B, a_c=0):
    s, R, L = -1, 66, 82
    G = Gevel(B, a_c, s, R, L)
    half = 7
    G.kamer(1, 9, -6, 6, 0, 4, "spruce_planks", None)
    # beams in the ceiling and posts
    for u in (1, 5):
        for w in range(-6, 7):
            G.zet(u, w, 5, "stripped_spruce_log[axis=%s]" % ("z" if G.wx == 0 else "x"))
    for (u, w) in ((5, -6), (5, 6), (1, -6), (1, 6)):
        for y in range(0, 5):
            G.zet(u, w, y, "stripped_spruce_log[axis=y]")
    # facade: stone base, timber above, wide door (3)
    for w in range(-half, half + 1):
        for y in range(0, 6):
            m = "stripped_spruce_log[axis=y]" if abs(w) in (half, 2) else ("stone_bricks" if y <= 1 else "spruce_planks")
            G.zet(0, w, y, m)
        G.zet(0, w, 6, "stripped_spruce_log[axis=%s]" % ("z" if G.wx == 0 else "x"))
        G.zet(-1, w, 6, G.trap("spruce", "wand"))
        G.zet(0, w, -1, "polished_andesite")
    for w in (-1, 0, 1):
        G.zet(0, w, 0, "air")
        G.zet(0, w, 1, "air")
        G.zet(0, w, 2, "air")
    G.zet(0, 0, 3, "chiseled_stone_bricks")
    for w in (-5, -4, 4, 5):
        G.zet(0, w, 2, "glass_pane")
        G.zet(0, w, 3, "glass_pane")
    G.zet(-1, -3, 5, K.lantaarn(True))
    G.zet(-1, 3, 5, K.lantaarn(True))
    bord(B, *G.wereld(-1, 0, 4), G.kijk, ["PLOEGHUIS", "Dieptal", "ploegwissel", "om de 2 uur"])
    for w in (-half - 1, half + 1):
        for y in range(0, 7):
            for u in range(0, 3):
                x, yy, z = G.wereld(u, w, y)
                if G.W.lucht(x, yy, z) and not B.W.gebouwd[x - HW.X1, yy - HW.Y1, z - HW.Z1]:
                    G.zet(u, w, y, "stone")
    # De Gelukswand: the back wall (u = 10) of polished stone in a raised alcove (u 8..9 up to y 7), 21 niches (3 rows of 7, one block apart)
    # under VOOR WAT KWIJT IS
    for u in (8, 9):
        for w in range(-6, 7):
            for y in range(5, 8):
                G.zet(u, w, y, "air")
    for w in range(-6, 7):
        for y in range(0, 9):
            G.zet(10, w, y, "polished_andesite" if (w + y) % 2 else "polished_tuff")
    nissen = []
    n = 0
    for y in (5, 3, 1):
        for w in range(-6, 7, 2):
            n += 1
            G.zet(10, w, y, "air")
            G.zet(11, w, y, "polished_tuff")
            G.zet(10, w, y - 1, "polished_deepslate_slab[type=top,waterlogged=false]")
            nissen.append((n, G.wereld(10, w, y)))
    bord(B, *G.wereld(9, -1, 7), G.kijk, ["", "VOOR WAT", "", ""], kleur="brown")
    bord(B, *G.wereld(9, 1, 7), G.kijk, ["", "KWIJT IS", "", ""], kleur="brown")
    G.zet(10, 0, 7, "chiseled_tuff")
    G.zet(8, -5, 7, K.lantaarn(True))
    G.zet(8, 5, 7, K.lantaarn(True))
    # inside: long table, benches, the boorkop-to-be spot (empty corner), hooks with helmets (lanterns)
    for u in range(3, 8):
        G.zet(u, 0, 0, "spruce_fence")
        G.zet(u, 0, 1, "spruce_pressure_plate")
        G.zet(u, -2, 0, K.trap("spruce", G.opzij(-1)))
        G.zet(u, 2, 0, K.trap("spruce", G.opzij(1)))
    G.zet(2, -5, 0, "barrel[facing=up,open=false]")
    G.zet(2, -6, 0, "barrel[facing=up,open=false]")
    G.zet(3, -6, 0, "chest[facing=%s,type=single,waterlogged=false]" % G.opzij(1))
    G.zet(8, 6, 0, "cauldron")               # (the boorkop soup kettle comes after di5: this corner stays free)
    G.zet(2, 5, 0, "lectern[facing=%s,has_book=false,powered=false]" % G.kijk)
    G.voorplein_vrij(-4, 4, 5)
    B.plek("zone10_ploeghuis", *G.wereld(4, 3, 0))
    B.plek("zone10_gelukswand", *G.wereld(9, 0, 0))
    B.plek("zone10_pikhouweel", *G.wereld(2, 3, 0))
    B.plek("zone10_kiezelbaard", *G.wereld(8, -4, 0))
    B.plek("zone10_brief_meetlat", *G.wereld(7, 4, 0))
    B.gelukswand = nissen
    for n, (x, y, z) in nissen:   # z10-afwerking: the niche cells as anchors (zone10_wand_<n> = the flag's string; decor draws the stone there)
        B.plek(f"zone10_wand_{n}", x, y, z)
    # the bell frame over the door (the bell itself comes per player after di2), steentje 7 in the wall beside it
    for w in (-3, 3):
        for y in range(7, 11):
            G.zet(-1, w, y, "stripped_dark_oak_log[axis=y]")
    for w in range(-3, 4):
        G.zet(-1, w, 11, "stripped_dark_oak_log[axis=%s]" % ("z" if G.wx == 0 else "x"))
    G.zet(-1, 0, 10, "iron_chain[axis=y,waterlogged=false]")
    B.plek("zone10_mijnbel", *G.wereld(-2, 0, 0))
    # steentje 7: in a little crack of the facade foot, left of the door, on the terrace floor
    G.zet(0, -6, 0, "air")
    G.zet(1, -6, 0, "stone_bricks")
    B.plek("zone10_steentje_7", *G.wereld(0, -6, 0))
    B.ploeg = G
    return G


def kampvuur_en_koor(B, G):
    """the campfire of the zone in front of the ploeghuis (terrace 82) with log benches; the choir's benches north of it."""
    W = B.W
    # campfire 5 in front of the facade, 6 to the south side (w -)
    cx, cy, cz = G.wereld(-5, -9, 0)
    W.zet(cx, cy, cz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    for (dx, dz) in ((2, 0), (-2, 0), (0, 2), (0, -2)):
        if W.lucht(cx + dx, cy, cz + dz):
            W.zet(cx + dx, cy, cz + dz, "stripped_spruce_log[axis=%s]" % ("z" if dx else "x"))
    B.plek("zone10_kampvuur_dieptal", cx, cy, cz)
    B.plek("zone10_staking", *G.wereld(-4, 0, 0))
    # choir: three rows of benches (stairs looking into the hall) north of the ploeghuis, + the conductor's spot
    for r, u in enumerate((-2, -3)):
        for w in range(10, 19):
            x, y, z = G.wereld(u, w, 0)
            if B.vloer(x, z) == 82 and W.lucht(x, y, z):
                W.zet(x, y, z, K.trap("spruce", G.wand))
    B.plek("zone10_koor", *G.wereld(-3, 14, 0))
    B.plek("zone10_koor_plek", 5204, 82, -2942)   # z10 integrator: on the terrace, not over its edge (Vindbaar audit; was G.wereld(-6, 14, 0))
    B.plek("zone10_emmentaler", *G.wereld(-6, -14, 0))


# ------------------------------------------------------------------ the smidse of Hamerteen (east, terrace 70)
def smidse(B, a_c=-28):
    s, R, L = -1, 56, 70
    G = Gevel(B, a_c, s, R, L)
    G.kamer(0, 6, -5, 5, 0, 4, "polished_andesite", None)
    for w in (-5, 5):
        for y in range(0, 5):
            G.zet(0, w, y, "stripped_dark_oak_log[axis=y]")
    for w in range(-5, 6):
        G.zet(0, w, 5, "stripped_dark_oak_log[axis=%s]" % ("z" if G.wx == 0 else "x"))
        G.zet(-1, w, 5, G.trap("dark_oak", "wand"))
    # hearth with chimney into the rock
    for w in (-1, 0, 1):
        G.zet(6, w, 0, "bricks")
        G.zet(6, w, 1, "bricks")
        G.zet(5, w, 0, "bricks")
    G.zet(5, 0, 1, "campfire[facing=%s,lit=true,signal_fire=false,waterlogged=false]" % G.kijk)
    G.zet(5, 0, 0, "bricks")
    G.zet(5, -1, 1, "bricks")
    G.zet(5, 1, 1, "bricks")
    for y in range(2, 5):
        G.zet(5, -1, y, "bricks")
        G.zet(5, 1, y, "bricks")
        G.zet(5, 0, y, "air")
    G.zet(3, 0, 0, "anvil[facing=%s]" % G.opzij(1))
    G.zet(4, -3, 0, "blast_furnace[facing=%s,lit=true]" % G.kijk)
    G.zet(4, 3, 0, "smithing_table")
    G.zet(2, 3, 0, "grindstone[face=floor,facing=%s]" % G.kijk)
    G.zet(2, -3, 0, "water_cauldron[level=3]")
    G.zet(6, -3, 0, "barrel[facing=up,open=false]")
    G.zet(6, 3, 0, "chest[facing=%s,type=single,waterlogged=false]" % G.kijk)
    G.zet(6, 4, 0, "stonecutter[facing=%s]" % G.kijk)
    G.zet(3, -4, 0, "amethyst_cluster[facing=up,waterlogged=false]")
    G.zet(3, 4, 4, K.lantaarn(True))
    G.zet(3, -4, 4, K.lantaarn(True))
    bord(B, *G.wereld(-1, 0, 4), G.kijk, ["SMIDSE", "Hamerteen", "", "kristalmallen"])
    G.voorplein_vrij(-5, 5, 3)
    B.plek("zone10_smidse", *G.wereld(1, 0, 0))
    B.plek("zone10_hamerteen", *G.wereld(2, 1, 0))
    # Mozzarel stands at the wall south of the smidse and looks at it
    B.plek("zone10_mozzarel", *G.wereld(-1, -8, 0))
    B.smid = G
    return G


# ------------------------------------------------------------------ numbered shafts and Schacht 13
def schacht(B, a_c, s, R, L, nr):
    G = Gevel(B, a_c, s, R, L)
    G.kamer(0, 6, -1, 1, 0, 3, None, None)
    for u in (0, 3, 6):
        for w in (-2, 2):
            for y in range(0, 4):
                G.zet(u, w, y, "stripped_spruce_log[axis=y]")
        for w in range(-2, 3):
            G.zet(u, w, 4, "stripped_spruce_log[axis=%s]" % ("z" if G.wx == 0 else "x"))
    # dark back: the shaft turns away (a wall of black at the end)
    for w in (-1, 0, 1):
        for y in range(0, 4):
            G.zet(7, w, y, "black_concrete")
    if nr % 3 == 0:
        G.zet(1, 1, 3, K.lantaarn(True))
    bord(B, *G.wereld(-1, 0, 4), G.kijk, ["", f"SCHACHT {nr}", "", ""], hout="dark_oak", kleur="white", glow=True)
    G.voorplein_vrij(-2, 2, 2)
    return G


def schacht13(B):
    """the rubble and the frame round the land's mouth (terrace 58, west); the 7 x 7 x 6 door box stays FREE air (per-player rubble)."""
    W = B.W
    sx, sy, sz = 5091, 58, -2941
    box = (sx - 5, sx + 1, sz - 3, sz + 3, sy, sy + 5)
    # frame on the terrace side of the box (x = sx + 2), posts at z sz-4 and sz+4
    for z in (sz - 4, sz + 4):
        for y in range(sy, sy + 7):
            if not W.lucht(sx + 2, y, z) or W.open[sx + 2 - HW.X1, y - HW.Y1, z - HW.Z1]:
                W.zet(sx + 2, y, z, "stripped_spruce_log[axis=y]")
    for z in range(sz - 4, sz + 5):
        W.zet(sx + 2, sy + 7, z, "stripped_spruce_log[axis=z]")
    bord(B, sx + 3, sy + 6, sz - 1, "east", ["SCHACHT 13", "", "GESLOTEN", "op last van"], hout="spruce")
    bord(B, sx + 3, sy + 6, sz + 1, "east", ["de Mika's", "", "GEVAARLIJK", ""], hout="spruce")
    # rubble heaps left and right in front of the mouth (outside the box, not on the way out sx+4)
    for (dz, hoog) in ((-5, 2), (-6, 1), (5, 2), (6, 1), (-5, 1), (5, 1)):
        for k in range(hoog):
            x, z = sx + 3 - k, sz + dz
            if W.lucht(x, sy + k, z):
                W.zet(x, sy + k, z, "cobblestone" if (dz + k) % 2 else "tuff")
    W.zet(sx + 4, sy, sz - 6, "cobblestone_slab[type=bottom,waterlogged=false]")
    W.zet(sx + 4, sy, sz + 6, "tuff_slab[type=bottom,waterlogged=false]")
    for x in range(box[0], box[1] + 1):
        for z in range(box[2], box[3] + 1):
            for y in range(box[4], box[5] + 1):
                B.vrij.add((x, y, z))
    B.plek("zone10_steentje_9", sx + 2, sy, sz - 2)
    B.plek("zone10_piekeltje", sx + 7, sy, sz + 3)
    B.plek("zone10_kar_2", sx + 8, sy, sz - 5)
    B.plek("zone10_lunch_2", sx + 9, sy, sz + 6)
    B.plek("zone10_opateken_2", sx + 4, sy + 1, sz + 5)


# ------------------------------------------------------------------ De Spaarschacht (west, terrace 46)
def spaarschacht(B, a_c=44):
    s, R, L = 1, 36, 46
    G = Gevel(B, a_c, s, R, L)
    # a timber-lined gallery 3 wide, 4 high, 16 deep, a chamber 7 x 7 at the end with a side niche for Knarretje
    G.kamer(0, 15, -1, 1, 0, 3, None, None)
    G.kamer(16, 22, -3, 3, 0, 3, None, None)
    G.kamer(18, 21, 4, 7, 0, 2, None, None)
    for u in range(0, 16, 3):
        for w in (-2, 2):
            for y in range(0, 4):
                G.zet(u, w, y, "stripped_spruce_log[axis=y]")
        for w in range(-2, 3):
            G.zet(u, w, 4, "stripped_spruce_log[axis=%s]" % ("z" if G.wx == 0 else "x"))
    for u in range(0, 16, 6):
        G.zet(u + 1, 1, 3, K.lantaarn(True))
    rails = set()
    for u in range(-1, 21):
        rails.add((u, 0))
    for w in range(1, 7):
        rails.add((20, w))
    cel = {(*G.wereld(u, w, 0)[:1], G.L, G.wereld(u, w, 0)[2]) for (u, w) in rails}
    for k, v in K.rails_vorm(cel).items():
        B.zet(*k, f"rail[shape={v},waterlogged=false]")
    # Knarretje: an old wooden lorrie (composter on the rails) in the niche, a buffer
    B.zet(*G.wereld(20, 6, 0), "composter[level=3]")
    B.zet(*G.wereld(20, 7, 0), "spruce_planks")
    # the chests (per the story: four to hide), crystals in the walls
    for (u, w) in ((17, -3), (19, -3), (21, -3), (22, 0)):
        G.zet(u, w, 0, "chest[facing=%s,type=single,waterlogged=false]" % (G.opzij(1) if w < 0 else G.kijk))
    for (u, w, y) in ((18, -3, 2), (20, -3, 2), (22, -2, 1), (22, 2, 2), (17, 3, 1), (21, 3, 2)):
        G.zet(u, w, y, "amethyst_block")
    G.zet(19, 0, 3, K.lantaarn(True))
    G.zet(16, 2, 3, K.lantaarn(True))
    bord(B, *G.wereld(-1, 0, 3), G.kijk, ["SPAARSCHACHT", "", "leeg", "(echt waar)"], hout="spruce")
    G.voorplein_vrij(-2, 2, 3)
    B.plek("zone10_spaarschacht", *G.wereld(3, 0, 0))
    for i, (u, w) in enumerate(((17, -2), (19, -2), (21, -2), (21, 0)), 1):
        B.plek(f"zone10_kist_{i}", *G.wereld(u, w, 0))
    B.plek("zone10_knarretje", *G.wereld(20, 5, 0))
    B.plek("zone10_inspectie", *G.wereld(-3, 2, 0))
    B.plek("zone10_bikkel", *G.wereld(-3, -3, 0))
    B.plek("zone10_lunch_3", *G.wereld(-4, 6, 0))
    B.plek("zone10_opateken_1", *G.wereld(-2, -6, 1))
    B.plek("zone10_steenwortel_1", *G.wereld(18, 1, 0))
    B.plek("zone10_steenwortel_2", *G.wereld(10, 0, 0))
    B.spaar = G
    return G
