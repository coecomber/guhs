"""Tale 13 Repelguhtje: De Klos (a spool of gold thread you live in, with a giant needle through it), the giant spinning wheel next to it
and the secret campfire ("dagelijks, 20:00, met zang"). Fixed local coordinates round the middle of the field, ground Y = 64.

Places: spool (5, -10) radius 11, floors 64 / 71 / 78, terrace 87 (round the thatched attic), eye of the needle on the terrace;
wheel (-16, -7) with the rhythm floor; campfire glade (13, 16). See g3hulp.py for the contract.
"""
import sys

from g3hulp import *  # noqa: F401,F403
import g3hulp as G

MIDDEN = (6090, 100, -1181)
STRAAL = 30
DOOS = (-31, -31, 32, 32, -3, 40)
ankers, beweging = {}, []
KX, KZ = 5.5, -9.5
VX, VZ = 13, 16
HOUT = Mix(("spruce_planks", 5), ("stripped_spruce_log[axis=x]", 2), ("oak_planks", 1), seed=3)
VLOER = Mix(("spruce_planks", 4), ("dark_oak_planks", 1), seed=2)
STRO = Mix(("hay_block[axis=y]", 3), ("hay_block[axis=x]", 2), ("hay_block[axis=z]", 2), seed=3)
F1, F2, F3 = 71, 78, 87


def terrein(X, Z, h, water, x, y, z, straal=STRAAL):
    return G.vlak(X, Z, h, water, x, y, z, straal)


def garen(V):
    """The wound thread: clean bands, a little aslant, every other band sticks out."""
    b = V.box(KX - 12, Y + 3, KZ - 12, KX + 12, Y + 20, KZ + 12)
    sl, x, y, z = b
    dx, dz = x + .5 - KX, z + .5 - KZ
    a, d = np.arctan2(dz, dx), np.hypot(dx, dz)
    k = np.floor(y + np.sin(a + .6) * .9).astype(int)
    r = 8.95 + .55 * ((k % 2) == 0)
    m = (d <= r) & (d > 7.5)
    ids = np.array([V.id(s) for s in ("gold_block", "yellow_wool", "yellow_wool", "yellow_terracotta", "yellow_wool", "gold_block")], np.uint16)
    kies = ids[k % 6]
    V.put(sl, m, lambda X, Q, Z: kies[m], x, y, z)


def klos(V):
    V.omw(KX, KZ, Y - 3, [11, 11.4, 11.6], "mossy_cobblestone")
    V.omw(KX, KZ, Y - 1, [10], VLOER)
    V.omw(KX, KZ, Y, [11.5, 11.6, 11.2, 10.4], HOUT)
    V.omw(KX, KZ, Y, [8.2] * 6, None)
    V.omw(KX, KZ, Y + 4, [9.2] * 2, HOUT, hol=1.6)
    garen(V)
    V.omw(KX, KZ, Y + 4, [7.5] * 16, None)
    V.omw(KX, KZ, F1 - 1, [7.9], VLOER)
    V.omw(KX, KZ, F2 - 1, [7.9], VLOER)
    V.omw(KX, KZ, F3 - 4, [9.4, 10.6, 11.6, 11.6], HOUT)
    V.omw(KX, KZ, F3 - 4, [7.4], "dark_oak_planks")
    V.omw(KX, KZ, F3 - 1, [10.8], VLOER)
    V.omw(KX, KZ, F2, [7.4] * 5, None)
    # edge of the flanges: stairs underneath would be lost in the bands; a rim of dark wood instead
    V.omw(KX, KZ, F3 - 2, [11.7], "stripped_dark_oak_log[axis=x]", hol=1.0)
    V.omw(KX, KZ, Y + 1, [11.7], "stripped_dark_oak_log[axis=x]", hol=1.0)
    # beams in the rooms
    for (yy, r) in ((F1 - 2, 7.4), (F2 - 2, 7.4)):
        for c in (-3, 3):
            V.vorm(KX - 8, yy, KZ + c - 1, KX + 8, yy, KZ + c + 1, lambda X, Q, Z, c=c: (np.abs(Z - KZ - c) < .6) & (np.hypot(X - KX, Z - KZ) < r), "stripped_dark_oak_log[axis=x]", keep=True)


def deur(V):
    x = int(KX)
    V.vul(x - 2, Y, -2, x + 2, Y + 4, 3, None)
    V.vul(x - 3, Y, 0, x - 3, Y + 4, 2, "stripped_dark_oak_log[axis=y]")
    V.vul(x + 3, Y, 0, x + 3, Y + 4, 2, "stripped_dark_oak_log[axis=y]")
    V.vul(x - 3, Y + 5, -1, x + 3, Y + 5, 3, "dark_oak_planks")
    V.vul(x - 4, Y + 5, 3, x + 4, Y + 5, 3, plaat("dark_oak"))
    V.vul(x - 3, Y + 6, 0, x + 3, Y + 6, 2, plaat("dark_oak"))
    V.vul(x - 2, Y, 0, x + 2, Y + 4, 0, HOUT)
    N.deur(V, x, Y, 0, "north", "spruce")
    V.vul(x - 1, Y + 2, 0, x + 1, Y + 2, 0, "stripped_dark_oak_log[axis=x]")
    for q in (-2, 2):
        V.vul(x + q, Y + 1, 0, x + q, Y + 2, 0, "yellow_stained_glass")
    V.vul(x - 2, Y - 1, -3, x + 2, Y - 1, 3, VLOER)
    V.zet(x - 2, Y + 4, 2, HANG)
    V.zet(x + 2, Y + 4, 2, HANG)
    V.zet(x, Y, 3, "guhs:deurmat_welkom[facing=north]" if A.bestaat("guhs:deurmat_welkom") else "brown_carpet")
    V.zet(x + 4, Y, 6, "spruce_fence")
    V.zet(x + 4, Y + 1, 6, "barrel[facing=south,open=false]")
    V.bord(x + 4, Y + 1, 7, ["REPELGUHTJE", "", "(niet lezen)"], muur="south")
    V.bord(x + 7, Y, 6, ["HIER WOONT", "NIEMAND", "met groet,", "R. Guhtje"], rot=0)
    V.bord(x - 1, Y + 3, 1, ["WELKOM", "NIEMAND"], muur="south")
    V.bord(x + 1, Y + 3, 1, ["Niet kloppen", "ik ben", "Repelguh", "eh, weg"], muur="south")


def ramen(V):
    for (g, yy) in ((0, F1 + 1), (180, F1 + 1), (90, F1 + 1), (270, F2 + 1), (90, F2 + 1), (180, F2 + 1)):
        G.raam(V, KX, KZ, 9.0, g, yy, 3, 3)


def trappen(V):
    mt, pl = "spruce_planks", plaat("spruce")
    N.ring_trap(V, KX, KZ, 5.0, 7.4, Y, F1, 215, 387, mt, pl, leuning="spruce_fence", buiten=None)
    N.ring_trap(V, KX, KZ, 5.0, 7.4, F1, F2, 45, 217, mt, pl, leuning="spruce_fence")
    N.ring_trap(V, KX, KZ, 5.0, 7.4, F2, F3, 233, 453, mt, pl, leuning="spruce_fence")
    N.gat_rand(V, KX, KZ, 5.0, F1, 313, 375, "spruce_fence")
    N.gat_rand(V, KX, KZ, 5.0, F2, 143, 205, "spruce_fence")
    N.gat_rand(V, KX, KZ, 5.0, F3, 20, 80, "spruce_fence")


def binnen(V):
    x, z = int(KX), int(math.floor(KZ))
    # ---- 64: spinning parlour. West wall: panel with the wrong names
    V.vul(x - 7, Y, z - 3, x - 7, Y + 4, z + 3, "spruce_planks")
    V.vul(x - 7, Y + 4, z - 3, x - 7, Y + 4, z + 3, "stripped_dark_oak_log[axis=z]")
    namen = [["Jan", "Kees", "Guhrard"], ["Mika?", "Truus", "Klaas Vads"], ["Knabbel", "Pietje", "Balthaguh"], ["Schoenveter", "Heinz", "Bob (2x)"], ["Een stoel", "Dinsdag", "Opa"], ["Mevrouw", "De Wit", "De Wind"]]
    V.bord(x - 6, Y + 3, z, ["WIE RAADT", "HET?", "nog over:", "10 519 187"], muur="east")
    for k, r in enumerate(namen):
        V.bord(x - 6, Y + 1 + (k % 2), z - 3 + k + (k > 2), ["FOUT:"] + r, muur="east")
    V.bord(x - 6, Y + 3, z - 3, ["IK VERKLAP", "NIKS", "- Repel", "guhtje"], muur="east")
    V.bord(x - 6, Y + 3, z + 3, ["Home sweet", "Repelguhtje", "(borduurwerk)"], muur="east")
    # straw on the left, gold on the right
    for (a, c, h) in ((-6, 4, 2), (-5, 5, 3), (-5, 4, 1), (-4, 6, 2), (-5, 6, 1), (-4, 5, 1), (-3, 6, 1)):
        V.vul(x + a, Y, z + a * 0 + c, x + a, Y + h - 1, z + c, STRO)
    for (a, c, s) in ((6, 4, "gold_block"), (5, 5, "gold_block"), (6, 5, "gold_block"), (4, 6, "yellow_wool")):
        V.zet(x + a, Y, z + c, s)
    V.zet(x + 6, Y + 1, z + 5, "guhs:gouden_kandelaar")
    for (a, c, sp, f) in ((3, 6, "guhs:naaitafel[facing=north]", "north"), (6, 3, "lantern+barrel", "west")):
        N.zet_meubel(V, x + a, Y, z + c, sp, f)
    V.zet(x - 3, Y, z - 3, "loom[facing=south]")
    # rhythm floor for the small wheel
    for k in range(5):
        V.zet(x - 2 + k, Y - 1, z + 2, "guhs:lampjestegel" if k % 2 else "yellow_wool")
    lamp_hang(V, x - 3, F1 - 3, z + 1)
    lamp_hang(V, x + 2, F1 - 3, z + 1)
    lamp_hang(V, x, F1 - 3, z - 3)
    lamp_hang(V, x, F1 - 3, z + 5)
    anker(V, "repel_vlasje", x - 1, Y, z - 1, 0, "Vlasje aan haar spinnewiel (model, 2 x 2 vrij)")
    anker(V, "repel_nogmeer", x + 2, Y, z - 2, 45, "Koning Nog-Meer in de spinkamer")
    anker(V, "repel_muur", x - 5, Y, z, 90, "muur met foute namen")
    anker(V, "repel_strook_binnen", x - 5, Y, z + 2, 90, "strookje: op de muur met foute namen")
    # ---- 71: his living room
    yy = F1
    N.tafel(V, x - 1, yy, z - 2, 3, "x", "spruce", dek=("guhs:theepotje[facing=south]", "guhs:guh_taart[bites=0]", KANDEL))
    V.vul(x - 2, yy, z - 7, x + 2, yy + 2, z - 7, "bookshelf")
    V.zet(x, yy + 1, z - 7, "barrel[facing=south,open=false]")
    V.vul(x - 2, yy, z - 6, x + 2, yy + 2, z - 6, None)
    N.haard(V, x - 3, yy, z - 5, "south", "bricks", 4, 3) if False else None
    for (a, c, sp, f) in ((-6, -2, "furnace[facing=south,lit=true]", "east"), (-6, -1, VAT, "east"), (-6, 0, "cake[bites=2]+barrel", "east"), (-2, -6, "lantern+barrel", "south"), (2, -6, "potted_dandelion+spruce_planks", "south")):
        N.zet_meubel(V, x + a, yy, z + c, sp, f)
    V.vul(x - 2, yy, z + 1, x + 2, yy, z + 3, "yellow_carpet", keep=True)
    for (a, c, f) in ((-4, -4, "south"), (4, -4, "south")):
        V.zet(x + a, yy, z + c, gf("yellow_kussen", f))
    V.bord(x - 1, yy + 1, z - 6, ["Mijn geheim", "staat nergens", "(alleen overal)"], muur="south")
    lamp_hang(V, x, F2 - 3, z)
    anker(V, "repel_kamer", x, yy, z + 2, 0, "woonkamer van Repelguhtje")
    # ---- 78: the bedroom
    yy = F2
    N.bed(V, x - 1, yy, z - 5, "north", "yellow")
    N.bed(V, x + 1, yy, z - 5, "north", "red")
    V.zet(x, yy, z - 6, "guhs:nachtkastje[facing=south,lit=true]")
    V.bord(x, yy + 1, z - 6, ["HALLO, IK BEN", "(zeg ik niet)"], muur="south") if not V.leeg(x, yy + 1, z - 7) else None
    for (a, c, sp, f) in ((-4, -5, "bookshelf", "south"), (4, -5, VAT, "south"), (5, -3, "lantern+barrel", "west"), (-5, -3, "guhs:knuffel_golden[facing=east]+spruce_planks", "east")):
        N.zet_meubel(V, x + a, yy, z + c, sp, f)
    V.vul(x - 2, yy, z - 1, x + 2, yy, z + 2, "red_carpet", keep=True)
    V.vul(x - 1, yy, z, x + 1, yy, z + 1, "yellow_carpet")
    lamp_hang(V, x, F3 - 6, z)


def zolder(V):
    """Thatched attic on the top flange, terrace round it, the eye of the needle."""
    x, z = int(KX), int(math.floor(KZ))
    prof = [8.5, 8.5, 8.3, 7.7, 7.0, 6.2, 5.2, 4.0, 2.6, 1.2]
    V.omw(KX, KZ, F3, prof, Mix(("guhs:rieten_dak", 4), ("hay_block[axis=y]", 1), seed=3), hol=1.35)
    G.rond_dak(V, KX, KZ, F3 + 2, prof[2:], "guhs:rieten_dak", "guhs:rieten_dak_trap", hol=1.35)
    V.omw(KX, KZ, F3 + 1, [9.2], "guhs:rieten_dak_plaat[type=top,waterlogged=false]", hol=1.0, keep=True)
    V.omw(KX, KZ, F3 + 3, [7.0] * 2, None)
    V.omw(KX, KZ, F3 + 9, [1.6], "guhs:rieten_dak", keep=True)
    # doors to the terrace: south and east
    V.vul(x - 1, F3, z + 7, x + 1, F3 + 2, z + 9, None)
    V.vul(x - 2, F3, z + 8, x - 2, F3 + 3, z + 8, "stripped_dark_oak_log[axis=y]")
    V.vul(x + 2, F3, z + 8, x + 2, F3 + 3, z + 8, "stripped_dark_oak_log[axis=y]")
    V.vul(x - 2, F3 + 3, z + 8, x + 2, F3 + 3, z + 8, "stripped_dark_oak_log[axis=x]")
    V.vul(x + 7, F3, z - 1, x + 9, F3 + 2, z + 1, None)
    V.vul(x + 8, F3 + 3, z - 1, x + 8, F3 + 3, z + 1, "stripped_dark_oak_log[axis=z]")
    G.hek_ring(V, KX, KZ, 11.6, F3, "spruce_fence", vrij=[(8, 44)])
    for g in (100, 160, 220, 280, 340):
        a = math.radians(g)
        V.zet(KX + 11.0 * math.cos(a), F3 + 1, KZ + 11.0 * math.sin(a), lantaarn())
    # chimney
    V.vul(x - 5, F3, z - 4, x - 4, F3 + 9, z - 3, "cobblestone")
    V.vul(x - 5, F3 + 10, z - 4, x - 4, F3 + 10, z - 3, "cobblestone_wall")
    beweeg(V, "rook", x - 4, F3 + 11, z - 3, kleur="goudgeel")
    for (a, c, sp, f) in ((-4, 2, VAT, "east"), (-5, 1, "lantern+barrel", "east"), (3, -5, STRO, None), (2, -5, STRO, None), (-2, -5, "hay_block[axis=y]", None), (4, 4, VAT, "west")):
        V.zet(x + a, F3, z + c, sp) if f is None else N.zet_meubel(V, x + a, F3, z + c, sp, f)
    # the eye of the needle: a ring in the x-y plane on a small balcony
    ex, ey, ez = x + 13, F3 + 2, z + 4
    V.vul(x + 9, F3 - 1, z + 1, ex + 3, F3 - 1, ez + 2, HOUT)
    V.vul(x + 9, F3 - 2, z + 1, ex + 3, F3 - 2, ez + 2, plaat("spruce", "top"), keep=True)
    for a in range(x + 9, ex + 4):
        V.zet(a, F3, z + 0, "spruce_fence", keep=True) if math.hypot(a + .5 - KX, z + .5 - KZ) > 11.4 else None
    V.vul(x + 11, F3 - 1, z + 0, ex + 3, F3 - 1, z + 0, HOUT)
    V.vul(ex + 4, F3 - 1, z + 0, ex + 4, F3 - 1, ez + 3, HOUT)
    V.vul(x + 10, F3 - 1, ez + 3, ex + 4, F3 - 1, ez + 3, HOUT)
    for c in range(z + 0, ez + 4):
        V.zet(ex + 4, F3, c, "spruce_fence")
    for a in range(x + 10, ex + 5):
        V.zet(a, F3, ez + 3, "spruce_fence", keep=True) if math.hypot(a + .5 - KX, ez + 3.5 - KZ) > 10.6 else None
    V.vorm(ex - 5, F3, ez, ex + 5, F3 + 8, ez, lambda X, Q, Z: np.abs(np.hypot((X - ex - .5) / .85, Q - ey - .9) - 3.2) < .62, "iron_block")
    V.vul(ex - 1, F3, ez, ex + 1, F3 + 3, ez, None)
    V.vul(ex - 2, F3 + 1, ez, ex + 2, F3 + 2, ez, None)
    # body of the needle, through the flange, down along the front
    V.buis([(ex - 2.6, F3 + 1.4, ez + .5), (x + 5.5, F3 - 4, ez + 4.2), (x - 4, Y + 12, z + 12.4), (x - 13.5, Y + 5.5, z + 14.5)], [1.25, 1.35, 1.1, .5], "iron_block", keep=False)
    V.omw(KX, KZ, F2, [7.2] * 5, None) if False else None
    anker(V, "repel_naald", ex, F3, ez, 180, "in het oog van de naald")
    anker(V, "repel_strook_buiten", ex, F3, ez, 0, "strookje: in het oog van de naald")
    anker(V, "repel_dak", x, F3, z + 9, 0, "terras van De Klos")
    # the thread out of the eye, down to the grass
    dx_, dz_ = ex, ez
    pts = [(dx_ + .5, F3 + 3.5, dz_ + .5), (dx_ + 5.5, F3 + 2.5, dz_ + 2.5), (dx_ + 7.5, F3 - 6, dz_ + 5), (dx_ + 7.0, Y + 8, dz_ + 7), (dx_ + 5.6, Y + .5, dz_ + 8.5)]
    for p, q in zip(pts[:-1], pts[1:]):
        for (a, b, c, _) in V.lijn(p, q):
            V.zet(a, b, c, "yellow_wool", keep=True)
    return (dx_ + 5, dz_ + 8)


def draad(V, pts):
    """Golden thread over the ground: carpet, so you can follow it without a step."""
    for p, q in zip(pts[:-1], pts[1:]):
        for (a, _, c, _2) in V.lijn((p[0] + .5, Y, p[1] + .5), (q[0] + .5, Y, q[1] + .5)):
            V.zet(a, Y, c, "yellow_carpet", keep=True)


def wiel(V):
    """The giant spinning wheel with its rhythm floor."""
    cx, cy, cz = -15.5, Y + 9.5, -6
    for zz in (cz - 1, cz):
        V.vorm(cx - 10, cy - 10, zz, cx + 10, cy + 10, zz, lambda X, Q, Z: np.abs(np.hypot(X - cx, Q - cy) - 8.2) < .75, Mix(("stripped_spruce_wood[axis=y]", 4), ("stripped_oak_wood[axis=y]", 1), seed=2))
        V.vorm(cx - 10, cy - 10, zz, cx + 10, cy + 10, zz, lambda X, Q, Z: np.abs(np.hypot(X - cx, Q - cy) - 7.05) < .5, Mix(("gold_block", 3), ("yellow_wool", 2), seed=3))
    for k in range(4):
        a = k * PI / 4
        V.vorm(cx - 7, cy - 7, cz - (k % 2), cx + 7, cy + 7, cz - (k % 2), lambda X, Q, Z: (np.abs(-(X - cx) * math.sin(a) + (Q - cy) * math.cos(a)) < (.5 if k % 2 == 0 else .72)) & (np.hypot(X - cx, Q - cy) < 7.0), "stripped_oak_wood[axis=y]", keep=True)
    V.vorm(cx - 2, cy - 2, cz - 1, cx + 2, cy + 2, cz, lambda X, Q, Z: np.hypot(X - cx, Q - cy) < 1.6, "gold_block")
    V.vul(cx - .5, cy, cz - 4, cx - .5, cy, cz + 3, "stripped_dark_oak_log[axis=z]")
    V.vul(cx - .5, cy, cz - 1, cx - .5, cy, cz, "gold_block")
    for zz in (cz - 4, cz + 3):
        for q in (-1, 1):
            V.buis([(cx, cy, zz + .5), (cx + q * 5.2, Y - .5, zz + .5)], .55, "stripped_dark_oak_log[axis=y]")
    # floor with eight beat tiles in front
    V.vul(-22, Y - 1, 0, -9, Y - 1, 6, VLOER)
    V.vul(-23, Y - 1, -1, -8, Y - 1, 7, "stripped_dark_oak_log[axis=x]", keep=False)
    V.vul(-22, Y - 1, 0, -9, Y - 1, 6, VLOER)
    for k in range(6):
        V.vul(-21 + k * 2, Y - 1, 2, -20 + k * 2, Y - 1, 3, "guhs:lampjestegel" if k % 2 == 0 else "yellow_wool")
    # treadle (stairs up to it), straw in, spool out
    V.vul(-18, Y, 0, -13, Y, 0, plaat("stripped_oak" if A.bestaat("stripped_oak_slab") else "oak"))
    for (a, c, h) in ((-25, -7, 3), (-26, -6, 2), (-25, -5, 2), (-24, -8, 2), (-26, -8, 1), (-24, -6, 1), (-25, -4, 1), (-27, -7, 1)):
        V.vul(a, Y, c, a, Y + h - 1, c, STRO)
    for yy, r in ((0, 1.6), (1, 1.1), (2, 1.1), (3, 1.1), (4, 1.6)):
        V.omw(-7.5, 3.5, Y + yy, [r], "spruce_planks" if yy in (0, 4) else Mix(("gold_block", 2), ("yellow_wool", 2), seed=yy)) if False else None
    for yy in range(5):
        V.omw(-24.5, 4.5, Y + yy, [1.8 if yy in (0, 4) else 1.2], "spruce_planks" if yy in (0, 4) else Mix(("gold_block", 2), ("yellow_wool", 3), seed=yy))
    V.bord(-19, Y, 7, ["SPINNEN", "op de maat", "stro erin", "goud eruit"], rot=0)
    for (a, c) in ((-23, 7), (-8, 7), (-23, -1)):
        G.lantaarnpaal(V, a, c, 2, "dark_oak")
    beweeg(V, "spinnewiel", cx, cy, cz, straal=8.5, as_="z", noot="draait rond deze naaf in het x-y-vlak; nu blokken, mag als model")
    anker(V, "repel_spin", -15, Y, 4, 180, "op de ritmevloer voor het grote wiel (zes tegels op z 2-3, x -21..-10)")
    anker(V, "repel_spinwiel", -14, Y, 5, 180, "kijkplek wiel")


def kampvuur(V):
    x, z = VX, VZ
    V.vorm(x - 9, Y - 1, z - 9, x + 9, Y - 1, z + 9, lambda X, Q, Z: np.hypot(X - x - .5, Z - z - .5) < 7.6 + .9 * vnoise(X, Z, 5, 3), Mix(("coarse_dirt", 3), ("packed_mud", 2), ("rooted_dirt", 1), seed=3))
    V.vul(x - 2, Y - 1, z - 2, x + 2, Y - 1, z + 2, Mix(("cobblestone", 2), ("mossy_cobblestone", 2), seed=2))
    V.zet(x, Y, z, N.KAMPV)
    for (a, c) in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        V.zet(x + a, Y, z + c, plaat("cobblestone"))
    # a golden ring of thread
    V.vorm(x - 6, Y, z - 6, x + 6, Y, z + 6, lambda X, Q, Z: np.abs(np.hypot(X - x - .5, Z - z - .5) - 4.5) < .52, "yellow_carpet", keep=True)
    # benches and the stump
    for (a, c, as_) in ((-6, 0, "z"), (0, 6, "x"), (4, 5, "x"), (-5, 4, "z")):
        for q in (-1, 0, 1):
            V.zet(x + a + (q if as_ == "x" else 0), Y, z + c + (q if as_ == "z" else 0), plaat("spruce"))
    V.vul(x + 4, Y, z - 5, x + 5, Y, z - 4, "stripped_spruce_log[axis=y]")
    V.zet(x + 3, Y, z - 4, trap("spruce", "east"))
    V.zet(x + 3, Y, z - 5, trap("spruce", "east"))
    V.bord(x - 6, Y, z - 4, ["GEHEIM", "KAMPVUUR", "dagelijks 20:00", "met zang"], rot=14)
    V.bord(x + 6, Y, z + 2, ["Verboden te", "luisteren", "(zitplaatsen", "genoeg)"], rot=4)
    for (a, c, s, h, r) in ((-9, -4, "dark_oak", 7, 3.4), (9, -5, "spruce", 8, 3.2), (10, 2, "dark_oak", 7, 3.2), (8, 8, "spruce", 8, 3), (-9, 7, "oak", 7, 3.4), (1, 11, "dark_oak", 7, 3.2), (4, -11, "oak", 6, 3)):
        if math.hypot(x + a, z + c) < STRAAL - 5:
            G.boom(V, x + a, z + c, s, h, r)
    for (a, c) in ((-8, 1), (9, -1), (-6, 8), (5, 8), (-7, -6), (7, 5)):
        if math.hypot(x + a, z + c) < STRAAL - 2:
            F.struik(V, x + a, Y, z + c, 1.4, "azalea")
    # garland of lamps between two posts
    for (a, c) in ((-8, -7), (8, -8)):
        V.vul(x + a, Y, z + c, x + a, Y + 5, z + c, "spruce_fence")
    for k in range(-7, 8):
        V.zet(x + k, Y + 5 - (1 if abs(k) < 5 else 0), z - 7 - (k > 0), "guhs:feestslingers[axis=x]", keep=True) if False else None
    anker(V, "vuur", x, Y, z + 2, 180, "het geheime kampvuur (kampvuurblok 2 noord hiervan)")
    anker(V, "repel_vuurblok", x + 2, Y, z, 90, "naast het kampvuurblok (%d, %d)" % (x, z))
    anker(V, "repel_stronk", x + 4, Y + 1, z - 4, 45, "Repelguhtje danst en zingt op de stronk")
    anker(V, "repel_publiek_1", x - 5, Y, z + 1, 270, "publiek")
    anker(V, "repel_publiek_2", x + 1, Y, z + 5, 180, "publiek")
    anker(V, "repel_publiek_3", x + 5, Y, z + 4, 135, "publiek")
    beweeg(V, "dansring", x, Y, z, straal=4.4, noot="dansen om 20:00; muzieknoten boven het vuur")


def bouw(W, x, y, z):
    V = G.start(sys.modules[__name__], W, x, y, z)
    G.pad(V, [(5, 4), (4, 12), (0, 20), (-4, 29)], 3)
    G.pad(V, [(3, 8), (-6, 8), (-12, 8)], 2)
    klos(V)
    deur(V)
    ramen(V)
    trappen(V)
    binnen(V)
    d = zolder(V)
    wiel(V)
    kampvuur(V)
    draad(V, [d, (24, 2), (21, 8), (16, 8), (15, 11), (14, 12)])
    anker(V, "klos", 5, Y, 8, 180, "voor De Klos")
    anker(V, "repel_repelguhtje", 3, Y, 5, 0, "Repelguhtje op zijn deurmat")
    anker(V, "repel_brievenbus", 9, Y, 8, 180, "brievenbus")
    anker(V, "repel_nogmeer_tuin", -4, Y, 12, 180, "Koning Nog-Meer later in de tuin")
    anker(V, "repel_vlasje_tuin", -2, Y, 12, 180, "Vlasje later in de tuin")
    G.decor(V, "13", STRAAL, [("maan", 11, 30, 10), ("ster links", -12, 30, 7), ("ster midden", -4, 36, 7), ("ster rechts", 2, 28, 7)], (-3, 22))
    for (a, c, s, h, r) in ((-21, -14, "oak", 8, 3.4), (-9, -23, "dark_oak", 8, 3.6), (18, -20, "spruce", 8, 3), (-23, 12, "birch", 8, 3.0)):
        G.boom(V, a, c, s, h, r)
    # kitchen garden of the king's later visit
    V.vul(-8, Y - 1, 14, -2, Y - 1, 18, "farmland[moisture=7]")
    for a in range(-8, -1):
        for c in range(14, 19):
            V.zet(a, Y, c, ("wheat[age=7]", "carrots[age=7]", "beetroots[age=3]")[(a + 8) // 3 % 3])
    V.vul(-5, Y - 1, 14, -5, Y - 1, 18, "packed_mud")
    V.vul(-5, Y, 14, -5, Y, 18, None)
    V.vul(4, Y, -18, 6, Y + 1, -18, "cobblestone", keep=True)
    G.bloemen(V, 90, 8, 28, ("dandelion", "oxeye_daisy", "orange_tulip", "fern", "brown_mushroom"), vrij=[(VX, VZ, 9), (-15, 3, 8)])


if __name__ == "__main__":
    G.hoofd(sys.modules[__name__], [(-4, 64, 29)], [
        ("13_buiten", (-20, 92, 46), (1, 75, -4), 60),
        ("13_noord", (34, 96, -40), (3, 75, -6), 58),
        ("13_spinkamer", (9.5, 66.6, -5.2), (-2, 65.2, -9), 88, dict(binnen=True)),
        ("13_woonkamer", (9.6, 73.4, -6.0), (3, 72.2, -12), 88, dict(binnen=True)),
        ("13_terras", (4, 89.6, 1.5), (14, 89, -6), 80),
        ("13_wiel", (-14, 67, 12), (-16, 72, -6), 76),
        ("13_kampvuur", (6, 67.5, 24), (14, 66, 14), 72)])
