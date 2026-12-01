"""07 Sneeuwguhtje en de zeven Blubs: Het Zevengeveltje, seven stepped gables in a half moon round a pond, a bed afloat in every gate.

  bouw(W, x, y, z), terrein(X, Z, h, water, x, y, z); standalone: python sprookje_07.py [foto [names]] [klad]
All gables look south and step back towards the middle (so every bed is seen from the front and roofs and walls are straight).
Local: y 0 = page. Pond water fills y -3..-1 (surface level with the page); floors of the houses are level with the page: no step anywhere.
"""
import math

import numpy as np

import sprookje_hulp1 as H
from sprookje_hulp1 import A, F, N, Mix, hash3, vnoise, trap, plaat, stam, lantaarn, PI, BLAD, RICHT, TEGEN

STRAAL = 31
DOOS = (-31, -31, 31, 31)
HOOG = 16
#        name        width front  eaves plaster    brick        roof                          wool / wood
HUIZEN = [("Nat", 7, -3, 6, "framboos", "kersrood", "red"), ("Natter", 7, -6, 6, "perzik", "perzik", "orange"), ("Natst", 7, -8, 5, "boter", "gouden", "yellow"),
          ("Plons", 7, -9, 5, "pistache", "mint", "lime"), ("Spetter", 5, -8, 4, "hemelsblauw", "hemelsblauw", "light_blue"), ("Drup", 5, -6, 4, "lavendel", "lavendel", "purple"),
          ("Handdoek", 5, -3, 4, "roze", "roze", "pink")]
STEEN = Mix(("stone_bricks", 3), ("mossy_stone_bricks", 2), ("cobblestone", 1), seed=2)
VLOER = Mix(("spruce_planks", 4), ("stripped_spruce_log[axis=x]", 1), seed=3)
EX, EZ = 0, 2                                           # middle of the mirror island
WAT = "water[level=0]"


def terrein(X, Z, h, water, x=0, y=84, z=0):
    d = np.hypot(X - x - .5, Z - z - .5)
    f = 1 - A.glad(STRAAL, STRAAL + 8, d)
    return h + (y - h) * f, water & ~(d < STRAAL)


def links(k):
    return -21 + sum(q[1] for q in HUIZEN[:k])


def diep(k):
    return 10 if k in (0, 6) else 9                     # rows behind the front row


def vijver(X, Z):
    """Pond mask (block middles): an oval, closed in the north by the gables."""
    t = np.arctan2(Z - 1.5, X - .5)
    q = 1 + .035 * np.sin(3 * t + 1) + .025 * np.sin(5 * t + 2)
    m = ((X - .5) / 20.2) ** 2 + ((Z - 1.5) / 13.2) ** 2 < q ** 2
    vr = np.full(np.shape(X), 99.0)
    for k, (nm, w, zf, *_) in enumerate(HUIZEN):
        a = links(k)
        vr = np.where((X > a) & (X < a + w), zf + 1, vr)
    return m & (Z > vr)


def graaf(W):
    b = W.box(-24, -4, -14, 24, 0, 17)
    sl, x, y, z = b
    m = vijver(x + .5, z + .5)
    rnd = np.hypot((x) / 20.2, (z - 1) / 13.2)
    bodem = np.where(rnd > .93, -2, np.where(rnd > .80, -3, -4))           # y of the bed block
    W.put(sl, m & (y == bodem), Mix(("sand", 4), ("gravel", 2), ("clay", 2), ("smooth_sandstone", 1), seed=3, vlek=4), x, y, z)
    W.put(sl, m & (y > bodem) & (y < 0), WAT, x, y, z)
    W.put(sl, m & (y < bodem), "dirt", x, y, z)
    # rim: flat stones, level with the page
    r = np.zeros_like(m)
    mm = m
    for (dx, dz) in RICHT.values():
        r |= vijver(x + .5 + dx, z + .5 + dz)
    r &= ~mm & (y == -1)
    huis = np.zeros_like(m)
    for k, (nm, w, zf, *_) in enumerate(HUIZEN):
        huis |= (x >= links(k)) & (x < links(k) + w) & (z <= zf)
    W.put(sl, r & ~huis, Mix(("mossy_cobblestone", 3), ("stone_bricks", 2), ("smooth_sandstone", 2), ("mossy_stone_bricks", 2), seed=5), x, y, z)


def gevel(W, k):
    nm, w, zf, h, past, dak, wol = HUIZEN[k]
    x1 = links(k)
    x2, zb, cx, hw = x1 + w - 1, zf - diep(k), x1 + w // 2, w // 2
    muur, steen = "guhs:pleister_" + past, "guhs:pastelbaksteen_" + past
    W.vul(x1, 0, zb, x2, h + hw + 2, zf, None)
    W.vul(x1, -4, zb, x2, -1, zf, STEEN)                                     # foundation
    W.vul(x1 + 1, -1, zb + 1, x2 - 1, -1, zf - 5, VLOER)                     # floor at the back
    W.vul(x1 + 1, -3, zf - 4, x2 - 1, -1, zf, None)
    W.vul(x1 + 1, -3, zf - 4, x2 - 1, -1, zf, WAT)                           # water under the gate and in the front half
    for (a, b) in ((x1, x1), (x2, x2)):                                      # side walls
        W.vul(a, 0, zb, b, 0, zf, steen)
        W.vul(a, 1, zb, b, h - 1, zf, muur)
    W.vul(x1, 0, zb, x2, 0, zb, steen)
    W.vul(x1, 1, zb, x2, h - 1, zb, muur)
    for q in range(0, hw + 1):                                               # back gable
        W.vul(x1 + q, h + q - 1, zb, x2 - q, h + q - 1, zb, muur)
    # roof: ridge along z, stairs + slab, closed inside
    tr, pl = ("guhs:gouden_dakpan_trap", "guhs:gouden_dakpan_plaat") if dak == "gouden" else ("guhs:dakpan_%s_trap" % dak, "guhs:dakpan_%s_plaat" % dak)
    for q in range(hw):
        W.vul(x1 + q, h + q, zb - 1, x1 + q, h + q, zf, trap(tr, "east"))
        W.vul(x2 - q, h + q, zb - 1, x2 - q, h + q, zf, trap(tr, "west"))
    W.vul(cx, h + hw, zb - 1, cx, h + hw, zf, plaat(pl))
    W.vul(cx, h + hw - 1, zb - 1, cx, h + hw - 1, zf, tr[:-5])               # ridge beam under the slab
    for q in range(1, hw):                                                   # ceiling boards under the tiles
        W.vul(x1 + q, h + q - 1, zb + 1, x1 + q, h + q - 1, zf - 1, plaat("spruce", "top"))
        W.vul(x2 - q, h + q - 1, zb + 1, x2 - q, h + q - 1, zf - 1, plaat("spruce", "top"))
    # stepped gable in front with quartz caps
    for q in range(hw + 1):
        yy = h + q + 1
        W.vul(x1 + q, 0 if q == 0 else 1, zf, x1 + q, yy - 1, zf, muur)
        W.vul(x2 - q, 0 if q == 0 else 1, zf, x2 - q, yy - 1, zf, muur)
        for a in (x1 + q, x2 - q):
            W.zet(a, yy, zf, plaat("smooth_quartz"))
    W.vul(x1, 0, zf, x1, 0, zf, steen)
    W.vul(x2, 0, zf, x2, 0, zf, steen)
    W.zet(cx, h + hw + 1, zf, "chiseled_quartz_block")
    W.zet(cx, h + hw + 2, zf, lantaarn())
    # gate: arch over the water
    op = hw - 1
    top = h - 2
    for a in range(-op, op + 1):
        W.vul(cx + a, 0, zf, cx + a, top, zf, None)
        W.zet(cx + a, -1, zf, WAT)
    for q in (-1, 1):
        W.zet(cx + q * op, top, zf, trap("guhs:pastelbaksteen_%s_trap" % past, "east" if q > 0 else "west", "top"))
    W.vul(cx - op - 0, top + 1, zf, cx + op, top + 1, zf, steen)
    W.vul(cx, h + 1 if w == 7 else h, zf, cx, h + 2 if w == 7 else h, zf, "yellow_stained_glass")          # attic window
    W.bord(cx, top + 1, zf + 1, ["", nm, "", ""], "cherry", muur="south")
    # back window + shutters
    for a in ((-1, 1) if w == 7 else (0,)):
        W.vul(cx + a, 1, zb, cx + a, 2, zb, "light_blue_stained_glass_pane")
    # raft with bed
    br = 1 if w == 7 else 0
    W.vul(cx - br, -1, zf - 4, cx + br, -1, zf - 2, "spruce_slab[type=top,waterlogged=true]")
    W.zet(cx, 0, zf - 3, "%s_bed[facing=north,occupied=false,part=foot]" % wol)
    W.zet(cx, 0, zf - 4, "%s_bed[facing=north,occupied=false,part=head]" % wol)
    if br:
        W.zet(cx - 1, 0, zf - 4, "barrel[facing=up,open=false]")
        W.zet(cx - 1, 1, zf - 4, "candle[candles=2,lit=true,waterlogged=false]")
    W.anker("z9_%s" % nm.lower(), cx, 0, zf - 2, 0, "Blub %s op zijn drijvende bedje" % nm)
    W.anker("z9_blubs_handdoek_%d" % (k + 1), cx + br, 0, zf - 5, 180, "plek om %s zijn handdoek te geven (%s)" % (nm, wol))
    return dict(x1=x1, x2=x2, zf=zf, zb=zb, cx=cx, h=h, w=w, wol=wol, hw=hw, past=past)


def binnen(W, k, g):
    """The dry back half of each house, furnished after its Blub."""
    x1, x2, zf, zb, cx, h, wol = g["x1"], g["x2"], g["zf"], g["zb"], g["cx"], g["h"], g["wol"]
    z0, z1 = zb + 1, zf - 5
    W.zet(cx, h - 1 if g["w"] == 5 else h, z0 + 1, H.HANG)
    for yy in range((h - 1 if g["w"] == 5 else h) + 1, h + g["hw"]):
        if W.leeg(cx, yy, z0 + 1):
            W.zet(cx, yy, z0 + 1, H.KETTING)
    W.zet(x1 + 1, 0, z0, "cherry_planks")                                   # towel shelf in the house colour
    W.zet(x1 + 1, 1, z0, wol + "_wool")
    W.zet(x1 + 1, 2, z0, wol + "_carpet")
    W.zet(x2 - 1, 0, z0, ("water_cauldron[level=3]", "barrel[facing=up,open=false]", "water_cauldron[level=3]", "composter[level=0]", "barrel[facing=up,open=false]", "water_cauldron[level=2]", "smoker[facing=south,lit=true]")[k])
    W.zet(cx, 0, z1, wol + "_carpet")
    if g["w"] == 7:
        W.zet(cx, 0, z0, ("bookshelf", "loom[facing=south]", "jukebox[has_record=false]", "barrel[facing=south,open=false]")[k % 4])
        W.zet(cx, 1, z0, ("potted_blue_orchid", "potted_lily_of_the_valley", "candle[candles=3,lit=true,waterlogged=false]", "potted_red_tulip")[k % 4])
        W.zet(cx + 1, 0, z0, trap("cherry", "north"))
        W.zet(cx - 1, 0, z0, "cherry_planks") if k != 3 else None
        if k != 3:
            W.zet(cx - 1, 1, z0, ("cake[bites=0]", "sponge", "wet_sponge")[k % 3])
    # side walls: a banner in the house colour, a wall lamp, a shelf with a pot; a rug
    for (x, f, q) in ((x1 + 1, "east", -1), (x2 - 1, "west", 1)):
        for z in range(z0 + 1, zf):
            if W.leeg(x, 2, z) and not W.leeg(x + q, 2, z) and not W.leeg(x + q, 1, z):
                if z in (z0 + 2, zf - 2):
                    W.zet(x, 2, z, "%s_wall_banner[facing=%s]" % (wol, f))
                elif z == z1 + 1:
                    W.zet(x, 2, z, "guhs:gouden_wandluchter[facing=%s]" % f)
    if g["w"] == 7:
        W.vul(cx - 1, 0, z0 + 2, cx + 1, 0, z0 + 2, wol + "_carpet", keep=True)
        for x in (x1 + 1, x2 - 1):
            if W.leeg(x, 2, z0) and W.leeg(x, 3, z0):
                W.zet(x, 2, z0, plaat("cherry", "top"))
                W.zet(x, 3, z0, "potted_fern")
    if k == 0:
        W.zet(x1 + 1, 0, z0 + 1, "wet_sponge")
    if k == 3:                                                                # Sneeuwguhtje sleeps in the washing basket
        W.vul(cx - 1, 0, z0, cx - 1, 0, z0, "barrel[facing=up,open=false]")
        W.vul(x2 - 1, 0, z0, x2 - 1, 0, z0, "composter[level=0]")
        W.zet(cx - 1, 1, z0, "white_carpet")
        W.anker("z9_blubs_wasmand", cx, 0, z0 + 1, 90, "wasmand waarin Sneeuwguhtje slaapt")
    if k == 6:                                                                # Handdoek: the bakery
        W.zet(cx, 0, z0, "furnace[facing=south,lit=true]")
        W.zet(cx, 1, z0, "flower_pot")
        W.zet(x1 + 1, 0, z0 + 1, "cherry_planks")
        W.zet(x1 + 1, 1, z0 + 1, "cake[bites=0]")
        W.anker("z9_blubs_oven", cx, 0, z0 + 1, 180, "oven van het Zevengeveltje (z9:appeltaart)")


def gang(W, gg):
    """Doorways through the shared side walls (2 wide where the floors overlap, 3 high), land doors in the end gables."""
    for k in range(6):
        a, b = gg[k], gg[k + 1]
        z0, z1 = max(a["zb"], b["zb"]) + 1, min(a["zf"], b["zf"]) - 5
        z0 = max(z0, z1 - 1)
        for z in range(z0, z1 + 1):
            for x in (a["x2"], b["x1"]):
                W.vul(x, 0, z, x, 2, z, None)
                W.zet(x, -1, z, "spruce_planks")
            for x in (a["x2"] - 1, b["x1"] + 1):                             # keep the passage free
                W.vul(x, 0, z, x, 3, z, None)
    for g, q in ((gg[0], -1), (gg[6], 1)):
        x = g["x1"] if q < 0 else g["x2"]
        z = g["zf"] - 7
        for zz in (z, z + 1):
            W.vul(x, 0, zz, x, 2, zz, None)
            W.zet(x, -1, zz, "spruce_planks")
            W.zet(x - q, 0, zz, None)
            W.zet(x - q, 1, zz, None)
        W.zet(x, 3, z, "stripped_spruce_log[axis=z]")
        W.zet(x, 3, z + 1, "stripped_spruce_log[axis=z]")
        W.zet(x + q, 3, z, trap("spruce", "west" if q > 0 else "east", "top"))
        W.zet(x + q, 3, z + 1, trap("spruce", "west" if q > 0 else "east", "top"))
        W.deurregel("z9_blubs_deur_%s" % ("west" if q < 0 else "oost"), x, 0, z, "landdeur (open) van het Zevengeveltje")
        for yy in (2, 3):                                                     # a side window over the water
            W.zet(x, yy, g["zf"] - 3, "light_blue_stained_glass_pane")


def eiland(W):
    W.omw(EX + .5, EZ + .5, -4, [4.4, 4.2, 4.0, 3.8], STEEN)
    W.omw(EX + .5, EZ + .5, -1, [3.8], Mix(("polished_diorite", 3), ("smooth_quartz", 2), ("stone_bricks", 1), seed=3))
    W.omw(EX + .5, EZ + .5, -1, [2.3], "guhs:pastelbaksteen_vanille")
    # portal round the mirror (the mirror itself is the npc model)
    for q in (-2, 2):
        W.vul(EX + q, 0, EZ - 2, EX + q, 3, EZ - 2, "quartz_pillar[axis=y]")
        W.zet(EX + q, 4, EZ - 2, "chiseled_quartz_block")
    H.vorm(W, EX - 4, 4, EZ - 2, EX + 4, 8, EZ - 2, lambda X, Y, Z: (np.hypot(X - EX - .5, (Y - 4) * 1.05) < 3.0) & (np.hypot(X - EX - .5, (Y - 4) * 1.05) > 1.7), H.Fam("guhs:vw_messing"))
    W.vul(EX - 1, 4, EZ - 2, EX + 1, 4, EZ - 2, None)
    for q in (-1, 1):
        W.zet(EX + q * 2, 5, EZ - 2, "guhs:vw_messing")
        W.zet(EX + q * 3, 0, EZ, "potted_pink_tulip")
    W.anker("z9_spiegel", EX, 0, EZ - 1, 0, "De Te Eerlijke Spiegel (model) onder het boogje")
    W.anker("z9_blubs_strook_spiegel", EX, 0, EZ - 3, 0, "strookje achter de spiegel")
    W.anker("z9_blubs_spiegelvraag", EX, 0, EZ + 1, 180, "vraag de spiegel iets (z9:complimenten)")
    # causeway: a continuous path that looks like stepping stones
    for z in range(EZ + 3, 17):
        dx = round(1.2 * math.sin((z - EZ) * .55))
        for x in (EX + dx, EX + dx + 1, EX + dx - 1):
            if vijver(np.float64(x + .5), np.float64(z + .5)):
                groot = (z % 3) != 0
                W.zet(x, -1, z, ("mossy_stone_bricks" if hash3(x, 0, z, 4) > .5 else "stone_bricks") if groot else "stone_brick_slab[type=top,waterlogged=true]")
                for yy in range(-4, -1):
                    if groot or x == EX + dx:
                        W.zet(x, yy, z, "mossy_cobblestone")
    W.anker("z9_blubs_strook_stapsteen", EX - 1, 0, EZ + 8, 0, "strookje op een stapsteen")
    # jumping beds: models on the water in front of the gates
    for k, (nm, w, zf, *_) in enumerate(HUIZEN):
        cx = links(k) + w // 2
        zz = zf + 3 if abs(cx) > 4 else zf + 4
        W.anker("anker_z9_blubs_bed_%d" % (k + 1), cx, -1, zz, 180, "springbedje van %s (model op het water)" % nm)
        W.beweeg("bedje %s: drijft wiegend voor het poortje, zakt weg als je blijft staan (spelen9)" % nm, cx, -1, zz, kleur=HUIZEN[k][6])


def tuin(W):
    PADM = Mix(("packed_mud", 3), ("mud_bricks", 2), ("cobblestone", 2), ("gravel", 1), ("mossy_cobblestone", 1), seed=10)
    H.pad(W, [(.5, 15), (.5, 22), (2, 31)], 4, PADM)
    H.pad(W, [(.5, 19), (-16, 16), (-25, 6), (-25.5, -9)], 2.6, PADM)
    H.pad(W, [(.5, 19), (16, 16), (25, 6), (25.5, -9)], 2.6, PADM)
    W.vul(-24, -1, -10, -22, -1, -9, PADM)
    W.vul(22, -1, -10, 25, -1, -9, PADM)
    # gate of Kijk-Mij
    for q in (-3, 3):
        W.vul(q, 0, 23, q, 4, 23, "quartz_pillar[axis=y]")
        W.zet(q, 0, 23, "chiseled_quartz_block")
        W.zet(q, 5, 23, "chiseled_quartz_block")
        W.zet(q, 6, 23, lantaarn())
        s = 1 if q > 0 else -1
        for k in range(1, 6):
            W.zet(q + s * k, 0, 23, BLAD("flowering_azalea"))
            W.zet(q + s * k, 1, 23, BLAD("azalea")) if k < 5 else None
    H.vorm(W, -4, 5, 23, 4, 9, 23, lambda X, Y, Z: (np.hypot(X - .5, (Y - 4.6) * 1.2) < 3.9) & (np.hypot(X - .5, (Y - 4.6) * 1.2) > 2.7), H.past("pastelbaksteen_vanille"), keep=True)
    W.anker("z9_kijkmij", 2, 0, 20, 180, "Koningin Kijk-Mij bij het poortje (2,8 hoog)")
    W.anker("z9_blubs", 0, 0, 18, 180, "Het Zevengeveltje (plek)")
    W.anker("z9_sneeuwguhtje", -5, 0, 17, 180, "Sneeuwguhtje aan de vijver")
    W.anker("z9_blubs_ingang", 2, 0, 29, 180, "begin van het pad")
    # apple trees
    for k, (x, z) in enumerate(((-21, 20), (-27, 11), (20, 20), (27, 12))):
        F.boom(W, x, 0, z, "oak", 6, 3.2, k)
        n = 0
        for (dx, dz) in ((3, 0), (-3, 1), (0, 3), (1, -3), (2, 2), (-2, -2)):
            for yy in (5, 4):
                if "leaves" in W.get(x + dx, yy, z + dz):
                    W.zet(x + dx, yy, z + dz, "red_wool")
                    n += 1
                    break
        W.zet(x, -1, z, "dirt")
        s = 1 if x < 0 else -1
        W.anker("z9_appel_%d" % (k + 1), x + 2 * s, 0, z, 90 if s > 0 else 270, "appels plukken (z9_appel)")
        W.zet(x - 2 * s, 0, z + 1, "barrel[facing=up,open=false]") if k % 2 == 0 else None
    # benches, lamps, washing line, flowers, reeds
    for (x, z, f) in ((-8, 18, "south"), (9, 18, "south")):
        W.zet(x, 0, z, trap("cherry", f))
        W.zet(x + 1, 0, z, trap("cherry", f))
    for (x, z) in ((-3, 18), (4, 17), (-14, 19), (15, 19), (-24, -2), (25, -2), (-2, 27), (5, 27)):
        if W.leeg(x, 0, z) and not vijver(np.float64(x + .5), np.float64(z + .5)):
            H.lichtpaal(W, x, z, h=2, hout="cherry")
    for (x0, x1, z) in ((-19, -13, 23), (13, 19, 24)):                     # washing lines with towels
        for x in (x0, x1):
            W.vul(x, 0, z, x, 2, z, "cherry_fence")
        W.vul(x0 + 1, 2, z, x1 - 1, 2, z, "guhs:vw_waslijn[axis=x]")
    W.anker("z9_blubs_slotbord", -5, 0, 26, 0, "hier komt het slotbord (vr_z9_slotbord), kijkt naar het zuiden")
    H.decoranker(W, 0, -29, 23, ["zon achter de bergen", "twee wolken", "zes extra besneeuwde toppen"])
    rng = np.random.RandomState(3)
    vrij = [a["p"] for a in W.ankers.values()]
    bl = ["pink_tulip", "white_tulip", "azure_bluet", "oxeye_daisy", "lily_of_the_valley", "cornflower", "allium", "poppy"]
    for k in range(260):                                                     # reeds and big dripleaf in the shallow, flowers on grass
        a = rng.uniform(0, PI)
        r = rng.uniform(.86, 1.0)
        x, z = math.floor(20.2 * r * math.cos(a)), math.floor(1 + 13.2 * r * math.sin(a))
        if abs(x) < 5 or W.get(x, -1, z) != "minecraft:water[level=0]" or not W.leeg(x, 0, z):
            continue
        if rng.rand() < .10 and W.get(x, -2, z) != "minecraft:water[level=0]":
            W.zet(x, -1, z, "big_dripleaf_stem[facing=south,waterlogged=true]")
            W.zet(x, 0, z, "big_dripleaf[facing=south,tilt=none,waterlogged=false]")
        elif W.get(x, -2, z) != "minecraft:water[level=0]" and rng.rand() < .5:
            W.zet(x, -1, z, "seagrass")
    for _ in range(700):
        a, r = rng.uniform(0, 2 * PI), rng.uniform(13, 30)
        x, z = math.floor(r * math.cos(a)), math.floor(r * math.sin(a))
        if z < -22 or not W.leeg(x, 0, z) or any(abs(x + W.d[0] - p[0]) < 2 and abs(z + W.d[2] - p[2]) < 2 for p in vrij):
            continue
        if W.get(x, -1, z).split("[")[0] == "minecraft:grass_block":
            W.zet(x, 0, z, bl[int((vnoise(x, z, 14, 5) * .5 + .5) * 7.99)] if rng.rand() < .55 else "short_grass")
    for (x, z, b) in ((-17, 18, "azalea"), (18, 18, "flowering_azalea"), (-10, 21, "flowering_azalea"), (10, 22, "azalea"), (-27, -10, "azalea"), (28, -11, "flowering_azalea"), (-24, -15, "flowering_azalea"), (24, -15, "azalea")):
        F.struik(W, x, 0, z, 1.3, b)


def bouw(W, x=0, y=84, z=0):
    W = W.verschoven(x, y, z)
    voor = set(W.ankers)
    graaf(W)
    gg = [gevel(W, k) for k in range(7)]
    for k in range(7):
        binnen(W, k, gg[k])
    gang(W, gg)
    eiland(W)
    tuin(W)
    H.hernoem(W, voor, "07", "blubs")
    return W


BINNEN = dict(amb=(1.0, .95, .9))
FOTO = dict(buiten=dict(pos=(-9, 18, 44), kijk=(0, 2, -4), fov=58), oog=dict(pos=(3, 2.0, 12), kijk=(0, 3, -8), fov=78), boven=dict(pos=(0, 34, 22), kijk=(0, 0, -4), fov=60),
            binnen=dict(pos=(links(0) + 3.5, 2.6, -5.0), kijk=(links(0) + 3.7, .6, -13), fov=88, licht=BINNEN), kamer=dict(pos=(links(3) + 3.5, 2.6, -10.6), kijk=(links(3) + 3.3, .6, -17), fov=88, licht=BINNEN),
            zij=dict(pos=(-40, 10, 16), kijk=(-10, 3, -8), fov=50))

if __name__ == "__main__":
    H.hoofd("07", bouw, FOTO, DOOS, HOOG, [(2, 0, 29)])
