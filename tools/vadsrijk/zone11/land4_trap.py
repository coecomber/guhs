"""Zone 11 slice land4: land IV De Hongertrappen (BOUWPLAN11 2.4, VERHAAL11 4.4, 6.4, 9.1-9.2, SPELEN11 2.4).

- the great stair's details: 10 landings, each with an empty offering bowl (`guhs:vr_zone11_offerschaal[nr]`, a real right-click block), a
  planter (flowers + grass: tint blocks, grey until ring IV is freed = the flower boxes of the freed palette), a stone bench, lantern posts
  whose lanterns are dark (decor `lampje`, ring 4: a glow after hq15);
- the lookout `zone11_trede900` (a bay on the outer side of landing 8);
- De Eerste Kom: behind a loose stone in the riser of the lowest tread, beside the stair foot; a little tunnel, the hollow with the dip;
- Het Spinhol: a crack (1.5 high: crouch) in a tread riser beside the stair between landings 5 and 6;
- De Vingerwacht: five grey statues of the Fingers (8-14 high, the Thumb biggest) behind the boss's own plinths, facing the arena;
- the ring-IV Kinderbriefje spots on the stair and at De Vingerwacht, a flower to pick, mining spots on tread risers.
All anchors go into W.ankers (stand cells).
"""
import math

import numpy as np

import land4_kit as K
import lay11 as L
import vorm11 as V

V_DS = K.mix(("polished_deepslate", 5), ("deepslate_bricks", 3), ("cracked_deepslate_bricks", 1), seed=401)
BEELD = K.mix(("stone", 5), ("andesite", 4), ("cobblestone", 1), ("tuff", 2), ("polished_andesite", 1), seed=402)
SOKKEL = K.mix(("polished_deepslate", 4), ("deepslate_bricks", 3), ("deepslate_tiles", 1), seed=403)
ROTS = K.mix(("tuff", 3), ("cobbled_deepslate", 3), ("andesite", 2), ("stone", 2), ("deepslate", 1), seed=404)
BLOEMEN = ["poppy", "pink_tulip", "dandelion", "oxeye_daisy", "allium", "cornflower", "red_tulip", "azure_bluet", "lily_of_the_valley"]


# ------------------------------------------------------------------------------------------------ the axis
class As:
    def __init__(self):
        self.p = L.trap_as()
        self.seg = np.cumsum([0] + [math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in zip(self.p[:-1], self.p[1:])])

    def punt(self, s):
        """(x, z, dx, dz): point and unit direction (uphill) at running length s."""
        i = int(np.clip(np.searchsorted(self.seg, s, side="right") - 1, 0, len(self.p) - 2))
        a, b = self.p[i], self.p[i + 1]
        L_ = self.seg[i + 1] - self.seg[i]
        t = (s - self.seg[i]) / L_
        dx, dz = (b[0] - a[0]) / L_, (b[1] - a[1]) / L_
        return a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, dx, dz

    def zij(self, s, bb):
        """the point at running length s, bb blocks to the LEFT of the uphill direction (+) or right (-)."""
        x, z, dx, dz = self.punt(s)
        return x + dz * bb, z - dx * bb          # left of (dx, dz) in x-east / z-south: (dz, -dx)

    def hoogte(self, s):
        return float(L.trap_hoogte(np.array([float(s)]))[0])


def cel(x, z):
    return int(math.floor(x)), int(math.floor(z))


def buitenkant(A_, s):
    """+1 if the left side of the stair at s lies further from the Schaal (the lower treads), else -1."""
    xl, zl = A_.zij(s, 14)
    xr, zr = A_.zij(s, -14)
    return 1 if math.hypot(xl - V.C[0], zl - V.C[1]) > math.hypot(xr - V.C[0], zr - V.C[1]) else -1


# ------------------------------------------------------------------------------------------------ landings
def overlopen(W):
    A_ = As()
    P_ = L.trap_periode()
    for k, s in enumerate(L.trap_landingen(), start=1):
        y = int(A_.hoogte(s))
        x, z, dx, dz = A_.punt(s)
        bk = buitenkant(A_, s)
        f_op = K.kardinaal(dx, dz)
        # the offering bowl: on the inner side (towards the Burcht), 7 from the axis, in the middle of the landing
        bx, bz = cel(*A_.zij(s, -7 * bk))
        f_naar_as = K.kardinaal(x - bx - .5, z - bz - .5)
        W.zet(bx, y, bz, f"guhs:vr_zone11_offerschaal[facing={f_naar_as},nr={k}]")
        W.zet(bx, y - 1, bz, "polished_deepslate")
        W.anker(f"zone11_offerschaal_{k}", bx, y, bz, 0, f"de lege offerschaal van overloop {k} (AFGIFTE)")
        # a ring of tiles round the bowl
        for ddx in (-1, 0, 1):
            for ddz in (-1, 0, 1):
                if (ddx or ddz) and K.pas(W.get(bx + ddx, y, bz + ddz)):
                    W.zet(bx + ddx, y - 1, bz + ddz, "chiseled_polished_blackstone" if ddx and ddz else "polished_blackstone_bricks")
        # the planter on the inner edge: a row of grass with flowers (tint: grey until freed), rims of deepslate
        for i, t in enumerate(np.arange(-3, 3.5, 1.0)):
            px, pz = cel(*A_.zij(s + t, -9.4 * bk))
            if not K.pas(W.get(px, y, pz)):
                continue
            rand = i in (0, 6)
            W.zet(px, y - 1, pz, "dirt")
            W.zet(px, y, pz, "polished_deepslate" if rand else "grass_block[snowy=false]")
            if not rand:
                bl = BLOEMEN[(k * 3 + i) % len(BLOEMEN)]
                W.zet(px, y + 1, pz, bl)
        # a stone bench on the outer edge, facing the stair
        for t in (-1.5, -.5, .5, 1.5):
            px, pz = cel(*A_.zij(s + t, 9.0 * bk))
            if K.pas(W.get(px, y, pz)) and not K.pas(W.get(px, y - 1, pz)):
                W.zet(px, y, pz, K.trap("polished_deepslate", K.kardinaal(px + .5 - x, pz + .5 - z)))
        # lantern posts at both ends of the landing, on both edges: dark lanterns (lampje, ring 4)
        for t in (-(P_ - 4) / 2 + .5, (P_ - 4) / 2 - .5):
            for kant in (-1, 1):
                px, pz = cel(*A_.zij(s + t, 9.6 * kant))
                if not K.pas(W.get(px, y, pz)):
                    continue
                naar = K.kardinaal(x - px, z - pz)
                K.lantaarnpaal(W, px, y, pz, 4, naar)
    return A_


def trede900(W, A_):
    """the lookout on landing 8 (the 900th tread): a bay on the outer side with a parapet, a bench and a marker."""
    s = L.trap_landingen()[7]
    y = int(A_.hoogte(s))
    bk = buitenkant(A_, s)
    vloer = set()
    for t in np.arange(-3.0, 3.01, .5):
        for b in np.arange(10.0, 15.01, .5):
            vloer.add(cel(*A_.zij(s + t, b * bk)))
    for (x, z) in vloer:
        W.vul(x, y, z, x, y + 3, z, None)
        W.zet(x, y - 1, z, "polished_deepslate")
        K.vul_onder(W, x, z, y - 2, "deepslate_bricks", 20)
    rand = set()
    for t in np.arange(-3.5, 3.51, .5):
        rand.add(cel(*A_.zij(s + t, 15.5 * bk)))
    for b in np.arange(10.0, 16.01, .5):
        rand.add(cel(*A_.zij(s - 3.5, b * bk)))
        rand.add(cel(*A_.zij(s + 3.5, b * bk)))
    for (x, z) in rand - vloer:
        K.vul_onder(W, x, z, y - 1, "deepslate_bricks", 20)
        W.zet(x, y, z, "deepslate_brick_wall")
    # (the side walls only where they are not the way in)
    mx, mz = cel(*A_.zij(s, 14.5 * bk))
    W.zet(mx, y, mz, "polished_deepslate")
    W.zet(mx, y + 1, mz, "chiseled_deepslate")
    xs, zs = cel(*A_.zij(s, 13.0 * bk))
    W.bord(xs, y, zs, ["TREDE 900", "", "Nog honderd.", "Kijk even om."], hout="dark_oak",
           rot=int(round(((math.degrees(math.atan2(*(lambda p: (p[0] - xs, -(p[1] - zs)))(A_.punt(s)[:2]))) + 180) % 360) / 22.5)) % 16)
    ax, az = cel(*A_.zij(s, 12.0 * bk))
    W.anker("zone11_trede900", ax, y, az, 0, "uitkijkpunt: de overloop van de 900ste trede (de vier ringen achter je)")
    bx, bz = cel(*A_.zij(s + 2.0, 11.0 * bk))
    W.anker("zone11_bloem_4", bx, y, bz, 0, "een bloem uit een tree (r4_2)")
    W.zet(bx, y - 1, bz, "moss_block")
    return ax, y, az


# ------------------------------------------------------------------------------------------------ De Eerste Kom
def eerste_kom(W):
    """Under the lowest tread (128 -> 130 riser), beside the stair foot: a pit of two half steps in front of the riser face, an opening
    with the loose stone rolled aside, a tunnel of 4 under the tread, the hollow (3 x 3) with the dip in the middle (MIJN)."""
    th = V.RINGEN[2][2] - 3.4
    F = K.radiaal(th)
    # the riser face: walk inwards from the wall until the stand height reaches 130
    a_vlak = None
    for a10 in range(2950, 2450, -5):
        a = a10 / 10
        x, z = F.w(a, 0)
        v = K.vloer(W, x, z, 120, 140)
        if v is not None and v >= 130:
            a_vlak = a
            break
    if a_vlak is None:
        K.log("eerste_kom: riser not found")
        return
    cellen = lambda a0, a1, b0, b1: list(F.cellen(a0, a1, b0, b1))
    # the pit in front of the face: stand 127.5 then 127 (floor block 126 / slab 127)
    for (x, z, a, b) in cellen(a_vlak + .6, a_vlak + 3.0, -1.0, 1.0):
        lv = 127 if a < a_vlak + 1.8 else 127.5
        W.vul(x, 127, z, x, 129, z, None)
        if lv == 127:
            W.zet(x, 126, z, "cobbled_deepslate")
        else:
            W.zet(x, 127, z, K.plaat("cobbled_deepslate"))
            W.zet(x, 126, z, "cobbled_deepslate")
    # the opening and the tunnel (2 high: 127..128; the tread's floor stays above)
    for (x, z, a, b) in cellen(a_vlak - 5.0, a_vlak + .6, -1.0, 1.0):
        W.vul(x, 127, z, x, 128, z, None)
        W.zet(x, 126, z, "cobbled_deepslate")
        W.zet(x, 129, z, "deepslate_bricks", keep=True)
    # the hollow
    hol = cellen(a_vlak - 8.6, a_vlak - 4.4, -1.6, 1.6)
    for (x, z, a, b) in hol:
        W.vul(x, 127, z, x, 128, z, None)
        W.zet(x, 126, z, "tuff")
        W.zet(x, 129, z, "deepslate_bricks")
    mx, mz = cel(*F.w(a_vlak - 6.5, 0))
    W.zet(mx, 126, mz, K.plaat("tuff"))         # the dip: half a block deeper
    W.zet(mx, 125, mz, "tuff")
    # the loose stone, rolled aside onto the pit's edge, and a scratch of claws on the face
    lx, lz = cel(*F.w(a_vlak + 1.2, 1.9))
    W.zet(lx, 128, lz, K.trap("cobbled_deepslate", F.kant("b")))
    W.anker("zone11_eerste_kom", mx, 127, mz, 0, "De Eerste Kom: het kuiltje (MIJN) onder de onderste trede, achter de losse steen")
    ix, iz = cel(*F.w(a_vlak + 2.2, 0))
    W.anker("anker_eerste_kom_ingang", ix, 128, iz, 0, "voor de losse steen")
    return mx, mz


# ------------------------------------------------------------------------------------------------ Het Spinhol
def spinhol(W, A_):
    """a crack in a tread riser beside the stair between landings 5 and 6: 1.5 high (crouch), 4 deep, a little chamber."""
    ls = L.trap_landingen()
    s = (ls[4] + ls[5]) / 2
    bk = buitenkant(A_, s)
    x0, z0 = A_.zij(s, -16 * bk)        # inner side: the treads rise towards the Burcht
    r, th = V.polair(x0, z0)
    th = float(th)
    if abs(((th + 6) % 12) - 6) < 3:      # not in an aisle
        th += 4
    F = K.radiaal(th)
    a0 = float(r)
    # the next riser inwards from here
    v0 = K.vloer(W, *F.w(a0, 0), 120, 160)
    face = None
    for a10 in range(int(a0 * 10), int(a0 * 10) - 250, -5):
        a = a10 / 10
        v = K.vloer(W, *F.w(a, 0), 120, 160)
        if v is not None and v0 is not None and v >= v0 + 1.5:
            face = a
            break
    if face is None or v0 is None:
        K.log("spinhol: riser not found")
        return
    y = int(v0)
    for (x, z, a, b) in F.cellen(face - 4.0, face + .6, -.5, .5):
        W.zet(x, y, z, None)
        W.zet(x, y + 1, z, K.plaat("cobbled_deepslate", "top"))
        W.zet(x, y - 1, z, "cobbled_deepslate")
    for (x, z, a, b) in F.cellen(face - 6.5, face - 4.0, -1.5, 1.5):
        W.zet(x, y, z, None)
        W.zet(x, y + 1, z, K.plaat("cobbled_deepslate", "top"))
        W.zet(x, y - 1, z, "tuff")
        W.zet(x, y + 2, z, "tuff")
    ex, ez = cel(*F.w(face + 1.0, 0))
    W.anker("zone11_spinhol", ex, y, ez, 0, "Het Spinhol: de spleet in de tree (bukken), tussen overloop 5 en 6")
    ix, iz = cel(*F.w(face - 5.2, 0))
    W.anker("anker_spinhol_binnen", ix, y, iz, 0, "binnen in het spinhol")
    return ex, y, ez


# ------------------------------------------------------------------------------------------------ De Vingerwacht
VINGERS = [  # (wezens' plinth angle (rond: x = cos, z = sin), name, height, kind)
    (200, "DE PINK", 8, "pink"), (235, "DE RINGVINGER", 10, "ring"), (270, "DE LANGE VINGER", 12, "lang"),
    (305, "DE WIJSVINGER", 11, "wijs"), (340, "DE DUIM", 14, "duim")]


def beeld(W, cx, cz, y, h, kijk, soort):
    """A grey Mika statue of stone in the boxy Mika shape (like the Keizer's model): a round plinth, a body box, a wide head box with two
    pointed ears, dull dark eyes, paws; each Finger its own sign (cape, ring, horn, pointing arm, thumbs). h = height above the plinth.
    The boxes face the cardinal direction closest to kijk (clean shapes)."""
    f = K.kardinaal(*kijk)
    kx, kz = K.RICHT[f]
    zx, zz = -kz, kx
    ix, iz = int(math.floor(cx)), int(math.floor(cz))
    W.cil(cx, cz, 3.4, y - 8, y + 1, SOKKEL)
    W.cil(cx, cz, 3.9, y + 1, y + 1, "polished_deepslate_slab[type=bottom,waterlogged=false]", keep=True)
    y0 = y + 2

    def doos(f0, f1, s0, s1, ya, yb, mat=BEELD):
        """a box in the statue's frame: forward f0..f1, sideways s0..s1 (cells), y ya..yb."""
        for u in range(int(f0), int(f1) + 1):
            for v in range(int(s0), int(s1) + 1):
                W.vul(ix + kx * u + zx * v, ya, iz + kz * u + zz * v, ix + kx * u + zx * v, yb, iz + kz * u + zz * v, mat)

    bw = max(1, int(round(h * .22)))            # half width of the body
    bd = max(1, int(round(h * .17)))
    bh = int(round(h * .42))
    hw = max(2, int(round(h * .3)))             # half width of the head
    hd = max(1, int(round(h * .2)))
    hh = max(3, int(round(h * .36)))
    yb1 = y0 + bh - 1
    doos(-bd, bd, -bw, bw, y0, yb1)
    yk0, yk1 = yb1 + 1, yb1 + hh
    doos(-hd + 1, hd + 1, -hw, hw, yk0, yk1)
    # ears: stepped, on the outer corners
    oh = max(2, int(round(h * .16)))
    for s_ in (-1, 1):
        for q in range(oh):
            breed = max(0, 1 - q // 2)
            doos(0, 1 if q < oh - 1 else 0, s_ * (hw - breed) if s_ > 0 else -hw, hw if s_ > 0 else -hw + breed, yk1 + 1 + q, yk1 + 1 + q)
    # eyes (dull dark stone, half shut: one row) and a snout
    ey = yk0 + max(1, hh // 2)
    for s_ in (-1, 1):
        for v in range(1, max(2, hw // 2) + 1):
            p = (ix + kx * (hd + 2) + zx * s_ * v, ey, iz + kz * (hd + 2) + zz * s_ * v)
            W.zet(*p, "polished_blackstone")
    W.zet(ix + kx * (hd + 2), ey - 1, iz + kz * (hd + 2), "polished_andesite")
    # paws in front
    for s_ in (-1, 1):
        doos(bd + 1, bd + 2, s_ * bw - (1 if s_ > 0 else 0), s_ * bw + (0 if s_ > 0 else 1), y0, y0)
    top = yk1 + oh
    if soort == "pink":        # small, a stone cape on the back down to the plinth
        doos(-bd - 1, -bd - 1, -bw - 1, bw + 1, y0, yb1 + 1, "andesite")
        for s_ in (-1, 1):
            doos(-bd, bd - 1, s_ * (bw + 1), s_ * (bw + 1), y0, yb1, "andesite")
    elif soort == "ring":      # a raised paw holding a ring; a tiara
        doos(0, 0, bw + 1, bw + 1, y0 + 2, yk1 + 2)
        for q in range(8):
            a = 2 * math.pi * q / 8
            W.zet(ix + zx * (bw + 1) + kx * round(1.6 * math.cos(a)), yk1 + 4 + round(1.6 * math.sin(a)),
                  iz + zz * (bw + 1) + kz * round(1.6 * math.cos(a)), "polished_andesite")
        for v in range(-hw + 1, hw, 2):
            W.zet(ix + zx * v + kx, yk1 + 1, iz + zz * v + kz, "andesite_wall")
    elif soort == "lang":      # a flat helmet, a cheese horn under the arm, two medals
        doos(-hd, hd + 2, -hw - 1, hw + 1, yk1 + 1, yk1 + 1, "polished_andesite")
        for q in range(5):
            doos(bd + 1 + q, bd + 1 + q, -bw - 1 - (q // 2), -bw - 1, y0 + bh // 2, y0 + bh // 2 + (q // 2), "smooth_stone")
        for v in (-1, 1):
            W.zet(ix + kx * (bd + 1) + zx * v, y0 + bh - 2, iz + kz * (bd + 1) + zz * v, "smooth_stone")
    elif soort == "wijs":      # a long arm pointing down (STIL), a tall hat
        for q in range(6):
            yy = y0 + bh - 1 - q // 2
            doos(bd + 1 + q, bd + 1 + q, bw, bw, yy, yy)
        doos(-hd + 2, hd, -hw + 2, hw - 2, yk1 + 1, yk1 + 4, "polished_andesite")
        top = max(top, yk1 + 4)
    elif soort == "duim":      # two fists up, thumbs on top
        for s_ in (-1, 1):
            v = s_ * (bw + 2)
            doos(0, 1, v - (1 if s_ > 0 else 0), v + (0 if s_ > 0 else 1), y0 + 1, yb1 + 2)
            doos(0, 2, v - 1, v + 1, yb1 + 3, yb1 + 5)
            doos(1, 1, v, v, yb1 + 6, yb1 + 8, "polished_andesite")
    return top


def vingerwacht(W):
    """the arena terrace: a ring in the floor, the five statues on a crescent behind the boss's plinths, their names, a briefje."""
    _, _, cx, cz, R, _ = L.VINGERWACHT
    y = K.stand(W, cx, cz, 120, 160)
    # floor: a ring of tiles at r 21..22 and a hand in the middle (five tiles and a palm)
    for x in range(cx - R, cx + R + 1):
        for z in range(cz - R, cz + R + 1):
            d = math.hypot(x + .5 - cx, z + .5 - cz)
            if 20.5 <= d < 22.0 and K.vloer(W, x, z, y - 2, y + 1) == y:
                W.zet(x, y - 1, z, "polished_blackstone_bricks")
            if d < 3.2 and K.vloer(W, x, z, y - 2, y + 1) == y:
                W.zet(x, y - 1, z, "chiseled_polished_blackstone" if d < 1.2 else "polished_blackstone")
    for (hoek, naam, h, soort) in VINGERS:
        a = math.radians(hoek)
        bx, bz = cx + .5 + math.cos(a) * 27.5, cz + .5 + math.sin(a) * 27.5
        kijk = (-math.cos(a), -math.sin(a))
        # the crescent under the plinth: tread up to the terrace level
        for x in range(int(bx) - 5, int(bx) + 6):
            for z in range(int(bz) - 5, int(bz) + 6):
                if math.hypot(x + .5 - bx, z + .5 - bz) <= 4.6:
                    W.vul(x, y, z, x, y + 3, z, None)
                    W.zet(x, y - 1, z, "polished_deepslate")
                    K.vul_onder(W, x, z, y - 2, "deepslate_bricks", 14)
        beeld(W, bx, bz, y, h, kijk, soort)
        sx, sz = int(math.floor(bx + kijk[0] * 4.4)), int(math.floor(bz + kijk[1] * 4.4))
        W.zet(sx, y, sz, "polished_deepslate")
        W.bord(sx, y + 1, sz, [naam, "", "(van steen,", "niet zacht)"], hout="dark_oak", rot=_rot(kijk))
    W.anker("zone11_vingerwacht", cx, y, cz, 0, "De Vingerwacht: het midden van het terras (veldbaas IV)")
    a = math.radians(200)
    W.anker("zone11_briefje_23", int(cx + math.cos(a) * 21.5), y, int(cz + math.sin(a) * 21.5), 0, "briefje 23: bij De Vingerwacht")
    return y


def _rot(kijk):
    """sign rotation (0 = text faces south) for a sign whose text faces kijk (dx, dz)."""
    hoek = math.degrees(math.atan2(-kijk[0], kijk[1]))      # 0 = south, 90 = west
    return int(round((hoek % 360) / 22.5)) % 16


# ------------------------------------------------------------------------------------------------ briefjes, a grey corner, mining spots
def briefjes_trap(W, A_):
    ls = L.trap_landingen()
    P_ = L.trap_periode()
    # 25: on a tread of the stair (the half step between landing 2 and 3, near the edge)
    s = ls[1] + (P_ - 4) / 2 + 1.5
    x, z = cel(*A_.zij(s, 8.0))
    W.anker("zone11_briefje_25", x, K.stand(W, x, z, 120, 160), z, 0, "briefje 25: op een trede van De Hongertrappen")
    # 27: on landing 7, by the planter
    s = ls[6] + 2.0
    bk = buitenkant(A_, s)
    x, z = cel(*A_.zij(s, -8.0 * bk))
    W.anker("zone11_briefje_27", x, K.stand(W, x, z, 120, 160), z, 0, "briefje 27: op een overloop van De Hongertrappen")
    # 28: at the top of the stair, before De Duimpoort
    x, z = cel(*A_.zij(L.trap_lengte() - 3.0, 7.0))
    W.anker("zone11_briefje_28", x, K.stand(W, x, z, 140, 160), z, 0, "briefje 28: boven aan De Hongertrappen")
    # the last tread (before De Duimpoort) and the foot
    x, z = cel(*A_.punt(L.trap_lengte() - 4.0)[:2])
    W.anker("zone11_laatste_trede", x, K.stand(W, x, z, 140, 160), z, 0, "de laatste trede, voor De Duimpoort")
    x, z = cel(*A_.punt(3.0)[:2])
    W.anker("zone11_hongertrappen", x, K.stand(W, x, z, 120, 140), z, 0, "de voet van De Hongertrappen, net binnen De Lange-Vingerpoort")


def grijs_hoekje(W):
    """briefje 26: a grey corner of De Hongertrappen (the restgrauw nest): a broken bench against a riser, ash, a dead lantern."""
    x0, z0 = 6150, -3700
    y = K.stand(W, x0, z0, 120, 160)
    if y is None:
        return
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            if dx * dx + dz * dz <= 10 and K.vloer(W, x0 + dx, z0 + dz, y - 1, y + 1) == y:
                W.zet(x0 + dx, y - 1, z0 + dz, "cobbled_deepslate" if (dx + dz) % 3 else "tuff")
    W.zet(x0 + 2, y, z0 - 2, K.trap("cobbled_deepslate", "south"))
    W.zet(x0 + 3, y, z0 - 2, K.plaat("cobbled_deepslate"))
    W.zet(x0 - 2, y, z0 + 2, "deepslate_brick_wall")
    W.zet(x0 - 2, y + 1, z0 + 2, "deepslate_brick_wall")
    W.zet(x0 - 2, y + 2, z0 + 2, "polished_deepslate")
    W.zet(x0 - 2, y + 2, z0 + 3, K.decor("lampje", 4, "south"))
    W.anker("zone11_briefje_26", x0, y, z0, 0, "briefje 26: in een grijs hoekje van De Hongertrappen")


def mijnplekken(W):
    """three mining spots (BOUWPLAN11 3.3: 'oude stoeptegels'): a patch of loose tread stones on a riser face, away from the routes."""
    uit = []
    for i, th in enumerate((150.0, 184.0, 262.0), start=1):
        F = K.radiaal(th)
        for a10 in range(2700, 1700, -5):
            a = a10 / 10
            v1 = K.vloer(W, *F.w(a, 0), 120, 160)
            v2 = K.vloer(W, *F.w(a - 1, 0), 120, 160)
            if v1 is not None and v2 is not None and v2 - v1 >= 2:
                x, z = cel(*F.w(a, 0))
                fx, fz = cel(*F.w(a - 1, 0))
                y = int(v1)
                for (xx, zz, aa, bb) in F.cellen(a - 1.5, a - .5, -1.5, 1.5):
                    for yy in (y, y + 1):
                        if not K.pas(W.get(xx, yy, zz)):
                            W.zet(xx, yy, zz, "cracked_deepslate_tiles" if (xx + yy + zz) % 2 else "tuff")
                W.anker(f"zone11_ambacht4_{i}", x, y, z, 0, "mijnplek: losse treestenen (oude stoeptegels) in de tree")
                uit.append((x, y, z))
                break
    return uit


def bouw(W):
    A_ = overlopen(W)
    trede900(W, A_)
    eerste_kom(W)
    spinhol(W, A_)
    vingerwacht(W)
    briefjes_trap(W, A_)
    grijs_hoekje(W)
    mijnplekken(W)
    return A_
