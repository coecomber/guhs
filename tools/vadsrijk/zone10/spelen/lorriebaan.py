"""
Zone 10, slice spelen: the track of De Lorrierace in Dieptal (SPELEN10 8.1), from the lorrietoren on terrace 94 down round De Put to its
floor (y 35). One spiral of ~1.3 turns round the pit (the terraces 94, 82, 70, 58, 46 are rings of the oval amphitheatre), with three
switches (wissels): two chords over the narrow ends of the oval and one cut through the chicane on the far side. The chord is shorter but
has a gap of three blocks you must hop over (space); the round way is safe.

Writes src/main/resources/data/guhs/vadsrijk/zone10/spelen/lorriebaan.json (read by zone10/spelen/lorrie/Lorriebaan.java; the game shifts
the whole track with the anchor zone10_lorrietoren, so a hall slice that moves the tower moves the track). Every number is in the frame of
the Dieptal oval of contract.json (centre 5145, -2931, direction 112, length 240, width 140).

For the hall slice (hal3) that builds Dieptal: rails() gives every block of rail (x, y, z, shape) of the spine and the three chords (the
gaps left empty); lay them on a bed of slabs or planks, three rails side by side are not needed (the lanes of the other racers are 1.3
blocks to either side and only cosmetic). Run standalone from the project root: python tools/vadsrijk/zone10/spelen/lorriebaan.py
"""
import json
import math
import os

# the Dieptal oval (contract.json) and the tower (Z10_IDS: zone10_lorrietoren)
CX, CZ, RICHTING, LENGTE, BREEDTE = 5145, -2931, 112, 240, 140
TOREN = (5110, 94, -3000)
Y_START, Y_FINISH = 94, 35
K_START, K_FINISH = None, 0.40
DRAAI = 470.0           # degrees of the spiral
STAP = 2.0              # blocks between the points of the line
GAT = 3.0               # gap length on a chord
CHICANE = 284.0         # where the S-bend lies (degrees after the start, in the oval's own angle)
UIT = os.path.join("src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "spelen", "lorriebaan.json")

A = (math.cos(math.radians(RICHTING)), -math.sin(math.radians(RICHTING)))   # along the length (x, z); 90 = north = -z
B = (-A[1], A[0])                                                           # along the width


def wereld(u, w):
    return (CX + u * A[0] + w * B[0], CZ + u * A[1] + w * B[1])


def lokaal(x, z):
    dx, dz = x - CX, z - CZ
    return (dx * A[0] + dz * A[1], dx * B[0] + dz * B[1])


def _start():
    u, w = lokaal(TOREN[0], TOREN[2])
    th = math.degrees(math.atan2(w / (BREEDTE / 2), u / (LENGTE / 2)))
    k = math.hypot(u / (LENGTE / 2), w / (BREEDTE / 2))
    return th, k


def _y(f):
    """Height along the spiral (f 0..1): flat at the start (the station) and at the finish, between them down in five ramps (the terraces)."""
    if f < 0.03:
        return Y_START
    if f > 0.96:
        return Y_FINISH
    g = (f - 0.03) / 0.93
    trap = Y_START - (Y_START - Y_FINISH) * g
    # (a little steeper half-way each terrace, a little flatter on it: the rails follow the terraces)
    golf = 2.2 * math.sin(g * 5 * 2 * math.pi)
    return trap + golf * min(1, g * 8, (1 - g) * 8)


def punt(f):
    th0, k0 = _start()
    th = th0 + DRAAI * f
    k = k0 + (K_FINISH - k0) * f
    # the chicane: an S in the width over 52 degrees
    d = th - th0 - CHICANE
    if -26 < d < 26:
        k += 0.10 * math.sin(d / 26 * math.pi) * (1 - (d / 26) ** 2) ** 2
    u = k * LENGTE / 2 * math.cos(math.radians(th))
    w = k * BREEDTE / 2 * math.sin(math.radians(th))
    x, z = wereld(u, w)
    return (x, _y(f), z)


def spine():
    """The safe way: points every ~STAP blocks."""
    fijn = [punt(i / 4000) for i in range(4001)]
    l = [fijn[0]]
    weg = 0
    for a, b in zip(fijn, fijn[1:]):
        weg += math.dist(a, b)
        if weg >= STAP:
            l.append(b)
            weg = 0
    if math.dist(l[-1], fijn[-1]) > 0.5:
        l.append(fijn[-1])
    return l


def _index_bij_hoek(sp, hoek):
    """The spine index where the oval angle (after the start) is nearest to hoek."""
    th0, _ = _start()
    best, bi = 1e9, 0
    for i in range(len(sp)):
        f = i / (len(sp) - 1)
        d = abs(DRAAI * f - hoek)
        if d < best:
            best, bi = d, i
    return bi


HAAK = 0.30            # how far the chord's ends follow the rails before they cut across (part of the chord)


def _richting(sp, i):
    a, b = sp[max(0, i - 1)], sp[min(len(sp) - 1, i + 1)]
    d = math.dist(a[::2], b[::2]) or 1
    return ((b[0] - a[0]) / d, 0.0, (b[2] - a[2]) / d)


def _bezier(a, b, c, d, t):
    u = 1 - t
    return tuple(u ** 3 * a[j] + 3 * u * u * t * b[j] + 3 * u * t * t * c[j] + t ** 3 * d[j] for j in range(3))


def wissels(sp):
    """Three chords: (from index, to index, chord points without the ends, gap start, gap end along the chord)."""
    th0, _ = _start()
    l = []
    for midden, half in ((180 - th0, 54), (CHICANE, 27), (360 - th0, 55)):
        a, b = _index_bij_hoek(sp, midden - half), _index_bij_hoek(sp, midden + half)
        pa, pb = sp[a], sp[b]
        ta, tb = _richting(sp, a), _richting(sp, b)
        lengte = math.dist(pa, pb)
        c = lengte * HAAK
        p1 = tuple(pa[j] + ta[j] * c for j in range(3))
        p2 = tuple(pb[j] - tb[j] * c for j in range(3))
        fijn = [_bezier(pa, p1, p2, pb, i / 400) for i in range(401)]
        kort, weg, lengte = [], 0, 0
        for x, y in zip(fijn, fijn[1:]):
            weg += math.dist(x, y)
            lengte += math.dist(x, y)
            if weg >= STAP and math.dist(y, pb) > STAP * 0.7:
                kort.append(y)
                weg = 0
        g0 = lengte / 2 - GAT / 2
        l.append({"van": a, "tot": b, "kort": [[round(c, 2) for c in p] for p in kort], "gat": [round(g0, 2), round(g0 + GAT, 2)]})
    return l


def straal_min(pts):
    """The tightest bend (blocks) over points 3 apart."""
    m = 1e9
    for i in range(3, len(pts) - 3):
        a, b, c = pts[i - 3], pts[i], pts[i + 3]
        ab, bc, ca = math.dist(a[::2], b[::2]), math.dist(b[::2], c[::2]), math.dist(c[::2], a[::2])
        kruis = abs((b[0] - a[0]) * (c[2] - a[2]) - (b[2] - a[2]) * (c[0] - a[0]))
        if kruis > 1e-6:
            m = min(m, ab * bc * ca / (2 * kruis))
    return m


def lengte(pts):
    return sum(math.dist(a, b) for a, b in zip(pts, pts[1:]))


def data():
    sp = spine()
    w = wissels(sp)
    return {"_": "zone10 spelen: De Lorrierace (tools/vadsrijk/zone10/spelen/lorriebaan.py); spine = the safe way, wissels = chords with a gap",
            "anker": "zone10_lorrietoren", "ankerPos": list(TOREN), "midden": [CX, round((Y_START + Y_FINISH) / 2), CZ],
            "spoor": [[round(c, 2) for c in p] for p in sp], "wissels": w}


def rails(d=None):
    """Every rail block of the track: (x, y, z, shape), the gaps left out. Shapes are the four flat ones and the four ascending ones."""
    d = d or data()
    lijnen = [[tuple(p) for p in d["spoor"]]]
    gaten = [None]
    for w in d["wissels"]:
        lijnen.append([tuple(d["spoor"][w["van"]])] + [tuple(p) for p in w["kort"]] + [tuple(d["spoor"][w["tot"]])])
        gaten.append(w["gat"])
    blokken = {}
    for lijn, gat in zip(lijnen, gaten):
        weg = 0
        for a, b in zip(lijn, lijn[1:]):
            n = max(1, int(math.dist(a, b) * 2))
            for i in range(n):
                t = i / n
                s = weg + math.dist(a, b) * t
                if gat and gat[0] <= s <= gat[1]:
                    continue
                p = tuple(a[j] + (b[j] - a[j]) * t for j in range(3))
                k = (math.floor(p[0]), math.floor(p[1]), math.floor(p[2]))
                dx, dz, dy = b[0] - a[0], b[2] - a[2], b[1] - a[1]
                langs = "east_west" if abs(dx) > abs(dz) else "north_south"
                if abs(dy) > 0.6 * math.hypot(dx, dz):
                    kant = ("east" if dx > 0 else "west") if langs == "east_west" else ("south" if dz > 0 else "north")
                    if dy < 0:
                        kant = {"east": "west", "west": "east", "north": "south", "south": "north"}[kant]
                    vorm = "ascending_" + kant
                else:
                    vorm = langs
                blokken.setdefault(k, vorm)
            weg += math.dist(a, b)
    return [(x, y, z, v) for (x, y, z), v in sorted(blokken.items())]


def main():
    d = data()
    sp = [tuple(p) for p in d["spoor"]]
    os.makedirs(os.path.dirname(UIT), exist_ok=True)
    with open(UIT, "w", encoding="utf-8", newline="\n") as f:
        json.dump(d, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")
    print(f"lorriebaan: spine {lengte(sp):.0f} blocks, {len(sp)} points, tightest bend {straal_min(sp):.1f}, y {sp[0][1]:.0f} > {sp[-1][1]:.0f}")
    for w in d["wissels"]:
        kort = [sp[w['van']]] + [tuple(p) for p in w["kort"]] + [sp[w['tot']]]
        rond = sp[w["van"]:w["tot"] + 1]
        print(f"  wissel {w['van']}-{w['tot']}: round {lengte(rond):.0f}, chord {lengte(kort):.0f}, tightest {straal_min(kort):.1f}, gap {w['gat']}")
    print(f"  {len(rails(d))} rail blocks")


if __name__ == "__main__":
    main()
