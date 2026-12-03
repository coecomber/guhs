"""Zone 10, hall 3 Dieptal: the walking routes in half steps (BOUWPLAN10 7: per terrace ramps of slabs and full blocks, slope 0.5).

The land left the south shelf (82), the north shelf (58) and two rough ramps on the east side (82 -> 70 in the south, 70 -> 58 in the north).
Added here, each a ramp of 24 blocks (12 up) plus a landing of 4 on the LOWER terrace against the riser of the upper one, 4 wide:
  west: De Put -> 46 -> 58 -> 70 -> 82 -> 94 (the Lichtschacht), east: De Put -> 46 -> 58 and 82 -> 94.
Their place along the hall is searched so that they never touch the rails of the Lorrierace (rails, bed and head room).
"""
import hal_3_kit as K

LENGTE, LANDING, BREED = 24, 4, 4.0


def helling_cellen(B, s, R, a_start, a_eind):
    """the cells (x, z) of a ramp on the lower side of riser |b| = R on wall s (+1 west, -1 east), from a_start to a_eind (+ landing)."""
    r = 1 if a_eind > a_start else -1
    a0, a1 = a_start - r * 1, a_eind + r * LANDING
    b_in, b_uit = R - BREED - .5, R - .5
    return K.cellen(a0, a1, s * b_in, s * b_uit)


def h_fun(L, a_start, a_eind):
    def h(a):
        f = (a - a_start) / (a_eind - a_start)
        return L + 12 * min(1.0, max(0.0, f))
    return h


def botst(B, s, R, L, a_start, a_eind):
    """number of problems: a cell not on the lower floor, a rail/bed in the ramp's space, no upper floor beside the landing."""
    fout = 0
    h = h_fun(L, a_start, a_eind)
    cel = helling_cellen(B, s, R, a_start, a_eind)
    if len(cel) < LENGTE * 3:
        return 999
    naast = 0
    for (x, z) in cel:
        if B.vloer(x, z) != L:
            naast += 1
            continue
        a, b = K.ab(x, z)
        top = int(h(a)) + 4
        for y in range(L, top + 1):
            if (x, y, z) in B.baan_bezet or (x, y, z) in B.route or B.W.gebouwd[x - K.HW.X1, y - K.HW.Y1, z - K.HW.Z1]:
                fout += 1
                break
    # the landing must touch the upper terrace
    r = 1 if a_eind > a_start else -1
    ok = 0
    for a in range(int(a_eind), int(a_eind + r * LANDING), r):
        x, z = K.xz(a, s * (R + 1.5))
        if B.vloer(x, z) == L + 12:
            ok += 1
    if ok < 2:
        fout += 50
    if naast > len(cel) * .12:
        fout += naast
    return fout


def zoek(B, s, R, L, pref, richting, bereik):
    """the a_start (nearest to pref within bereik) of a ramp without problems; richting +1 = rising toward north."""
    best = None
    for a in range(bereik[0], bereik[1] + 1):
        f = botst(B, s, R, L, a, a + richting * LENGTE)
        if f == 0 and (best is None or abs(a - pref) < abs(best - pref)):
            best = a
    return best


# (wall s, riser R, lower level L, preferred start a, rising direction, search range of a_start, name)
PLAN = [
    (1, 26, 34, -40, 1, (-70, -20), "put_w"),
    (1, 36, 46, -66, -1, (-70, -20), "w46_58"),
    (1, 46, 58, -40, 1, (-80, 10), "w58_70"),
    (1, 56, 70, -12, 1, (-40, 20), "w70_82"),
    (1, 66, 82, 26, -1, (-10, 34), "w82_94"),
    (-1, 26, 34, -40, 1, (-80, -10), "put_o"),
    (-1, 36, 46, -20, 1, (-60, 30), "o46_58"),
    (-1, 56, 70, -2, 1, (-12, 12), "o70_82"),
    (-1, 66, 82, -40, 1, (-46, -30), "o82_94"),
]


def hellingen(B, maak=True):
    W = B.W
    gebouwd = {}
    for (s, R, L, pref, r, ber, naam) in PLAN:
        a = zoek(B, s, R, L, pref, r, ber)
        if a is None:
            B.notities.append(f"ramp {naam}: NO place found in {ber}")
            continue
        a_eind = a + r * LENGTE
        cel = [c for c in helling_cellen(B, s, R, a, a_eind) if B.vloer(*c) == L]
        if maak:
            K.helling(B, cel, h_fun(L, a, a_eind))
            # lantern posts at the foot and the top
            for (aa, bb) in ((a - r * 2, s * (R - BREED - 1.5)), (a_eind + r * LANDING, s * (R - BREED - 1.5))):
                x, z = K.xz(aa, bb)
                y = B.hoogte_nu(x, z, L + 14, L - 2)
                if y is not None and (x, y, z) not in B.route:
                    W.zet(x, y, z, "spruce_fence")
                    W.zet(x, y + 1, z, K.lantaarn())
        gebouwd[naam] = (s, R, L, a, a_eind)
        B.notities.append(f"ramp {naam}: wall {'W' if s > 0 else 'E'} {L}->{L + 12}, a {a}..{a_eind}")
    B.hellingen = gebouwd
    return gebouwd
