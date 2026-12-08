"""Zone 11 Het Keizerrijk: the layout of the land (places, plots, roads, Vadsleidingen), world coordinates.

Sources: BOUWPLAN11 1.2/1.3/2/3.1/3.2, RENDERS_KEIZERRIJK.md (kaart_keizerrijk.png: places and pipe routes from
renders-keizerrijk/_bron/zl.py). Sizes from the renders; where a spot had to move, the reason is written next to it.
Pure data + tiny helpers: plan11 (heights), bouw11 (structures), plekken11 (land.json) and bereik11 (checks) read it.
"""
import math

import vorm11 as V

# ------------------------------------------------------------------------------------------------ land I: villages (BOUWPLAN 2.1)
# id, name, x, z, houses, plot radius (the flat village floor), extra
DORPEN = [
    ("zuchtdorp", "Zuchtdorp", 5935, -3010, 16, 48, {}),
    ("grauwbroek", "Grauwbroek", 6060, -2760, 14, 44, {"polder": 112}),          # the ditches (slootjes) round the village
    ("stilleveen", "Stilleveen", 6330, -2840, 18, 54, {"plein": 18}),           # big square for the Deelfeest + water tower
    ("mageroord", "Mageroord", 6610, -2900, 12, 40, {}),                         # on the east coast (upturned boats)
    ("holle_hoeve", "Holle Hoeve", 5805, -3300, 10, 40, {}),                     # farmyard, barn, field
    ("kruimelkuil", "Kruimelkuil", 6240, -2620, 12, 40, {"kuil": 88, "diep": 7}),  # in a pit by the river
]

# the fields (akkers): (village id, distance from the centre, direction (deg, 0 = east, 90 = north), length, width, turn)
AKKERS = [
    ("holle_hoeve", 78, 150, 56, 34, 12), ("holle_hoeve", 74, 250, 48, 30, -20), ("holle_hoeve", 80, 30, 44, 28, 35),
    ("zuchtdorp", 80, 120, 46, 30, 25), ("zuchtdorp", 84, 300, 44, 26, -10),
    ("stilleveen", 92, 30, 50, 32, 5), ("stilleveen", 96, 200, 46, 28, -30), ("stilleveen", 90, 300, 40, 30, 15),
    ("mageroord", 70, 120, 36, 24, 40),
    ("kruimelkuil", 96, 60, 40, 26, 10),
]

KUDDE = (6150, -2930, 70)          # De Uitgeholde Kudde's meadow (veldbaas land I): open, no trees
BOOMGAARD = (6293, -2632, 20, 16)  # the orchard of Kruimelkuil (imkeren after hq04): rows of pale trees inside the pit
RIETKOP = (5712, -2676, 9, 104)    # the rock head above De Uitmond (uitkijkpunt zone11_rietkop): x, z, radius, top y
KAARSKELDER = dict(x=5752, z=-2712, y=81, bx=7, bz=5, hoog=5, trap_x=5752, trap_z0=-2706, trap_z1=-2698, rook=(5757, -2715))
UITMOND_BANK = (5737, -2648, 65)   # where the sunken road from De Uitmond's bank starts (next to zone 10's anchor zone10_uitmond)
POORTVUUR = (5653, -2926, 70)      # the square outside De Grenspoort (built by zone 10's hall 7: protected columns)

# ------------------------------------------------------------------------------------------------ land II (BOUWPLAN 2.2)
# id, name, x, z, plot radius
GORDEL = [
    ("grote_pomp", "De Grote Pomp", 5985, -3335, 44),
    ("pomp_zuid", "Pompstation Zuid", 6255, -3135, 40),
    ("pomp_noord", "Pompstation Noord", 5905, -3650, 40),
    ("pomp_oost", "Pompstation Oost", 6705, -3215, 38),
    ("stempelfabriek", "De Stempelfabriek", 6080, -3180, 36),
    ("pluismolen", "De Pluismolen", 6470, -3105, 28),
    ("kaasgasketels", "De Kaasgasketels", 5925, -3480, 36),
    ("lekke_buis", "Kamp Lekke Buis", 5880, -3570, 20),
]

# ------------------------------------------------------------------------------------------------ land III (BOUWPLAN 2.3)
# id, name, x, z, radius (the special plots flatten one round floor at the terrace level of their centre)
STAD = [
    ("grote_loket", "Het Grote Loket", 6175, -3330, 26),
    ("stempelpaleis", "Het Stempelpaleis", 6015, -3640, 36),
    ("wachtrijplein", "Plein van de Wachtrij", 6390, -3265, 32),
    ("omroeptoren", "De Omroeptoren", 6105, -3480, 16),
]
KLEURKELDER = ("kleurkelder", "De Kleurkelder (onder de bakkerij)", 6640, -3420)
OUDE_KLEUR = [("bakkerij", "De bakkerij"), ("school", "De school"), ("pommel", "Het huis van mevrouw Pommel")]   # city plots near the plaza

# ------------------------------------------------------------------------------------------------ land IV (BOUWPLAN 2.4)
TRAP_BREED = 20                   # the great stair, 20 wide, from De Lange-Vingerpoort (128) to De Duimpoort (150)
LAATSTE_TREE = ("laatste_tree", "Kamp Laatste Tree", 6235, -3765, 14)
VINGERWACHT = ("vingerwacht", "De Vingerwacht", 6215, -3455, 24, 2)    # its own terrace, 2 above the tread round it
RINGPAD_R = 191                   # the path round the castle from the stair to Kamp Laatste Tree (at the camp's radius)
KAZERNE = dict(r=(166, 184), th=(204, 218))      # De Grijpkazerne: a long strip against the castle ring, left of the stair top
DUIMTOREN = (168, 242, 9)                        # (r, th, radius): the tower next to De Duimpoort (right of the gate towers)


def poort_xz(n):
    (x, z), th = V.poort(n)
    return x, z, th


def poort_buiten(n, extra=0.0):
    """a point just outside gate n (on the way in)."""
    th = V.RINGEN[n - 1][2]
    r = (float(V.muur_r(th, n)) if n < 4 else V.R_BURCHT) + (V.MUUR[n]["d"] / 2 if n < 4 else 16) + 6 + extra
    return V.P(r, th)


def poort_binnen(n, extra=0.0):
    th = V.RINGEN[n - 1][2]
    r = (float(V.muur_r(th, n)) if n < 4 else V.R_BURCHT) - (V.MUUR[n]["d"] / 2 if n < 4 else 0) - 6 - extra
    return V.P(r, th)


def trap_as():
    """the great stair's axis (polyline): straight in from De Lange-Vingerpoort, across the treads, and straight up into
    De Duimpoort (the render drew one straight line; the gates face the centre, so both ends are radial)."""
    th3, th4 = V.RINGEN[2][2], V.RINGEN[3][2]
    r3 = float(V.muur_r(th3, 3)) - V.MUUR[3]["d"] / 2 - 1
    return [V.P(r3, th3), V.P(r3 - 30, th3 + 2), V.P(V.R_BURCHT + 50, th4 - 2), V.P(V.R_BURCHT + 20, th4)]


TRAP_ONDER, TRAP_BOVEN = 6, 8      # flat 128 at the foot (De Eerste Kom under it), flat 150 before De Duimpoort
TRAP_TREDEN = 11                   # 11 treads of 2, each 4 half steps over 4 blocks; the 10 flats between them are the landings


def trap_lengte():
    t = trap_as()
    return sum(math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in zip(t[:-1], t[1:]))


def trap_periode():
    return (trap_lengte() - TRAP_ONDER - TRAP_BOVEN) / TRAP_TREDEN


def trap_hoogte(s):
    """the stair's floor (first air, half blocks) at running length s along the axis (0 = just inside De Lange-Vingerpoort)."""
    import numpy as np
    s = np.asarray(s, float)
    P = trap_periode()
    h = np.full(s.shape, 128.0)
    for k in range(TRAP_TREDEN):
        h += np.clip(np.floor((s - (TRAP_ONDER + k * P)) * 1.0) * .5 + .5, 0, 2)
    return h


def trap_landingen():
    """the 10 landings (overlopen): running length of their middle (the offering bowl stands at their side)."""
    P = trap_periode()
    return [TRAP_ONDER + k * P + 4 + (P - 4) / 2 for k in range(TRAP_TREDEN - 1)]


def dorp(id_):
    for d in DORPEN:
        if d[0] == id_:
            return d
    raise KeyError(id_)


def _p(id_):
    for d in DORPEN:
        if d[0] == id_:
            return (d[2], d[3])
    for d in GORDEL + STAD:
        if d[0] == id_:
            return (d[2], d[3])
    raise KeyError(id_)


# ------------------------------------------------------------------------------------------------ roads (width, points)
def wegen():
    """[(id, half width, [(x, z) ...], explicit heights or None)]: the roads between gates, villages and camps (land I) and the
    paved lanes of land II. Land III's street grid and land IV's stair are made from the ring forms in plan11."""
    g1o, g1i = poort_buiten(1), poort_binnen(1)
    g2o = poort_buiten(2)
    kk = KAARSKELDER
    W = [
        ("grenspoort_zuchtdorp", 2.5, [(5708, -2960), (5820, -2990), _p("zuchtdorp")]),
        ("zuchtdorp_ringvinger", 2.5, [_p("zuchtdorp"), (5928, -3120), g1o]),
        ("grenspoort_grauwbroek", 2.5, [(5712, -2904), (5850, -2850), (5960, -2790), _p("grauwbroek")]),
        ("grauwbroek_kruimelkuil", 2.5, [_p("grauwbroek"), (6150, -2680), _p("kruimelkuil")]),
        ("kaarskelder_grauwbroek", 2.5, [(kk["trap_x"], kk["trap_z1"] + 4), (5860, -2720), _p("grauwbroek")]),
        ("kaarskelder_grenspoort", 2.5, [(kk["trap_x"], kk["trap_z1"] + 4), (5735, -2800), (5705, -2890)]),
        ("grauwbroek_stilleveen", 2.5, [_p("grauwbroek"), (6200, -2800), _p("stilleveen")]),
        ("stilleveen_mageroord", 2.5, [_p("stilleveen"), (6470, -2880), _p("mageroord")]),
        ("zuchtdorp_hollehoeve", 2.5, [_p("zuchtdorp"), (5850, -3160), _p("holle_hoeve")]),
        ("stilleveen_kruimelkuil", 2.5, [_p("stilleveen"), (6290, -2720), _p("kruimelkuil")]),
        ("zuchtdorp_kudde_stilleveen", 2.5, [_p("zuchtdorp"), (6060, -2960), (KUDDE[0], KUDDE[1]), (6250, -2890), _p("stilleveen")]),
        ("mageroord_noord", 2.5, [_p("mageroord"), (6620, -3000)]),
        # land II: paved lanes (all of land II is flat y 100; these only change the paving)
        ("gordel_west", 3, [g1i, _p("grote_pomp"), _p("kaasgasketels"), _p("lekke_buis"), _p("pomp_noord")]),
        ("gordel_zuid", 3, [g1i, _p("stempelfabriek"), _p("pomp_zuid"), g2o]),
        ("gordel_oost", 3, [g2o, _p("pluismolen"), _p("pomp_oost")]),
    ]
    return W


# ------------------------------------------------------------------------------------------------ the six Vadsleidingen
def leidingen():
    """[(id, name, [(x, z) ...], start kind)]: from outside to the Schaal rim (the spout), through a village pump and a pump
    station (zl.leidingen of the render; the start points moved to where the pipe can really come from: out of the mountain
    face next to zone 10's square, an intake on the river's north bank, an intake on the east coast, out of De Grauwe Kammen).
    start kind: 'berg' / 'kam' = extended back into the rock until it is buried, 'inlaat' = bends down into the water."""
    sp = lambda hoek: V.P(V.R_SCHAAL - 6, hoek)      # the spout end over the bowl (r 114)
    return [
        ("pers_1", "uit De Holle Berg (De Grote Pers)", [(5712, -3030), (5800, -3045), _p("zuchtdorp"), (5935, -3240), _p("grote_pomp"),
                                                         (6110, -3440), sp(214)], "berg"),
        ("pers_2", "uit De Holle Berg (tweede buis)", [(5712, -3000), (5840, -2985), (5990, -3040), (6150, -3070), _p("pomp_zuid"),
                                                        (6300, -3300), sp(250)], "berg"),
        ("rivier_zw", "van over de rivier (zuidwest)", [(5985, -2600), _p("grauwbroek"), (6150, -2960), _p("pomp_zuid")], "inlaat"),
        ("rivier_z", "van over de rivier (zuid)", [(6262, -2556), _p("kruimelkuil"), _p("stilleveen"), (6390, -3040), _p("pluismolen"), (6430, -3350),
                                                   sp(275)], "inlaat"),
        ("oostkust", "van de oostkust", [(6700, -2905), _p("mageroord"), _p("pomp_oost"), (6620, -3430), sp(320)], "inlaat"),
        ("noordwest", "uit het noordwesten", [(5740, -3420), _p("holle_hoeve"), _p("kaasgasketels"), _p("pomp_noord"), (6100, -3700),
                                              sp(172)], "kam"),
    ]


LEIDING_R = 2.6          # 5-6 thick
LEIDING_VRIJ = 3         # free cells under the pipe (on trestles 3-4 above the ground)
SCHRAAG_STAP = 8         # a trestle every 8 blocks
OVERSTEEK_STAP = 60      # a crossing stair every ~60 blocks
