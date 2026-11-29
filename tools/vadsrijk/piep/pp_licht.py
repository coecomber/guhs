"""Het Piep Paradijs: sweet light along the paths at night (test client 5, 118).

  plaats(V)    (called by pp_bouw after the trees, before the plants): light strings over the mouse square and the tea quarter and
               between blossom trees, then small lights beside every path: farthest-point sampling over the path cells, so every path
               cell ends up at most AFSTAND path-steps from a light (a light every ~16 blocks), the kind by quarter and never the same
               as its neighbours; lily lights on the lake, the bridges' railings, the stepping stones, the Wensboom, the secrets.
  main         the check on the real tiles: block light on every path cell at night (a real flood of the block light through the
               blocks), dark stretches, how much is bright. Part of pp_check.py (section 6).
"""
import collections
import glob
import math
import os
import re
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
import pp_huizen as H  # noqa: E402
import pp_indeling as I  # noqa: E402
import pp_plan as PP  # noqa: E402
from pp_vol import Y0, rng  # noqa: E402

M, G = "minecraft:", "guhs:"
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
AFSTAND = 8                # path steps to the nearest light
DONKER = 4                 # block light below this = dark
MAX_DONKER = 25            # no dark stretch longer than this

# emission of every lit block in the Paradise (by name; {prop}: level)
LICHT = {"lampion_roze": 15, "lampion_geel": 15, "lampion_mint": 15, "park_lantaarn": 15, "paddenstoellampje": 13, "glimpaddenstoel": 10,
         "sterrenlantaarn": 15, "tiki_schelpjeslampion": 13, "pp_lantaarntje": 13, "pp_lampjessnoer": 10, "pp_lelielampje": 9,
         "gloeibladeren_roze": 13, "pp_rondraam": 5, "sea_lantern": 15, "shroomlight": 15, "lantern": 15, "glimplant": 5,
         "block_of_kaasknabbels": 0, "pearlescent_froglight": 15, "campfire": 15, "vw_vadsklok": 0}


def emissie(st):
    n, _, p = st.partition("[")
    n = n.split(":")[-1]
    if n == "glimpotje":
        return [1, 5, 9, 12, 15][int(re.search(r"licht=(\d)", p).group(1))]
    if n.endswith("candle"):
        return 3 * int(re.search(r"candles=(\d)", p).group(1)) if "lit=true" in p else 0
    if n.startswith("maanlampje_"):
        return 12 if "lit=true" in p else 0
    if n == "klusjes_guhlampje":
        return 15 if "lit=true" in p else 0
    return LICHT.get(n, 0)


def vrije_plekken():
    """Every named / hard-coded spot of the other slices in the basin (keep 2 blocks free): PpPlekken + every BlockPos in the Java."""
    import pp_poi
    uit = {(x, y, z) for x, y, z, t, s in pp_poi.wereld().values() if s != "anker"}
    pat = re.compile(r"BlockPos\((4[5-9]\d\d|5[0-3]\d\d), ?(\d+), ?(-1[0-7]\d\d)\)")
    for map_ in ("piep", "ambacht"):
        for f in glob.glob(os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", map_, "**", "*.java"), recursive=True):
            for m in pat.finditer(open(f, encoding="utf-8", errors="replace").read()):
                uit.add(tuple(int(v) for v in m.groups()))
    return uit


# ------------------------------------------------------------------------------------------------ the kinds
def stronk(V, x, y, z, hoog=1, soort="cherry"):
    for i in range(hoog):
        V.zet(x, y + i, z, M + f"stripped_{soort}_log[axis=y]")


def paal(V, x, y, z, hoog):
    for i in range(hoog):
        V.zet(x, y + i, z, M + "cherry_fence")


def _los(V, x, z, y, blokken):
    """A few little things on the ground beside it (only on free natural ground at the same height)."""
    for (dx, dz), st in blokken:
        a, b = x + dx, z + dz
        if PP.grond(a, b) == y and V.D["pad2"][a - PP.X0, b - PP.Z0] < 0 and V.D["wl"][a - PP.X0, b - PP.Z0] < 0 and V.leeg(a, y, b):
            V.zet(a, y, b, st)


def soort_bouw(V, soort, x, y, z, k):
    BUUR = [(1, 0), (0, 1), (-1, 0), (0, -1)]
    b0, b1 = BUUR[k % 4], BUUR[(k + 1) % 4]
    bloem = H.BLOEMEN[k % len(H.BLOEMEN)]
    lamp = ["roze", "geel", "mint"][k % 3]
    if soort == "muis":                                  # a mouse-ear lantern on a little post
        paal(V, x, y, z, 1 + k % 2)
        V.zet(x, y + 1 + k % 2, z, G + "pp_lantaarntje[vorm=0]")
    elif soort == "thee":                                # a glowing teapot on a stump, a cup beside it
        stronk(V, x, y, z)
        V.zet(x, y + 1, z, G + "pp_lantaarntje[vorm=1]")
        _los(V, x, z, y, [(b0, bloem)])
    elif soort == "bloem":                               # a glowing flower on a stalk
        paal(V, x, y, z, 1 + (k // 2) % 2)
        V.zet(x, y + 1 + (k // 2) % 2, z, G + "pp_lantaarntje[vorm=2]")
    elif soort == "schelp":                              # a shell bowl with a light on mother-of-pearl
        V.zet(x, y, z, G + "parelmoer")
        V.zet(x, y + 1, z, G + "pp_lantaarntje[vorm=3]")
        _los(V, x, z, y, [(b0, G + "schelpje")])
    elif soort == "lampionpaal":                         # a post with two lampions hanging from its arms
        paal(V, x, y, z, 4)
        as_ = BUUR[k % 4]
        for s in (1, -1):
            a, b = x + as_[0] * s, z + as_[1] * s
            if V.leeg(a, y + 3, b) and V.leeg(a, y + 2, b) and V.D["pad2"][a - PP.X0, b - PP.Z0] < 0:
                V.zet(a, y + 3, b, M + "cherry_fence")
                V.zet(a, y + 2, b, G + f"lampion_{['roze', 'geel', 'mint'][(k + s) % 3]}[hanging=true]")
    elif soort == "lampion":                             # a lampion on a low post
        paal(V, x, y, z, 1)
        V.zet(x, y + 1, z, G + f"lampion_{lamp}[hanging=false]")
    elif soort == "paddenstoel":                         # a cluster of glowing mushrooms
        V.zet(x, y, z, G + "paddenstoellampje")
        _los(V, x, z, y, [(b0, G + "glimpaddenstoel"), (b1, G + "glimpaddenstoel")])
    elif soort == "potje":                               # a jar of little lights on a tree stump
        stronk(V, x, y, z, 1, ["cherry", "birch", "oak"][k % 3])
        V.zet(x, y + 1, z, G + "glimpotje[licht=3]")
        _los(V, x, z, y, [(b1, bloem)])
    elif soort == "kaarsjes":                            # candles on a tree stump
        stronk(V, x, y, z, 1, ["cherry", "oak"][k % 2])
        V.zet(x, y + 1, z, M + f"{['pink', 'white', 'yellow', 'magenta'][k % 4]}_candle[candles=4,lit=true,waterlogged=false]")
        _los(V, x, z, y, [(b0, M + "pink_petals[facing=north,flower_amount=4]")])
    elif soort == "bloesembol":                          # a ball of glowing blossom on a stalk
        paal(V, x, y, z, 2)
        V.zet(x, y + 2, z, G + "gloeibladeren_roze")
    elif soort == "ster":
        paal(V, x, y, z, 2)
        V.zet(x, y + 2, z, G + "sterrenlantaarn")
    elif soort == "maan":                                # a moon lamp on a bit of cloud
        V.zet(x, y, z, G + ["wolkenblok_wit", "wolkenblok_roze"][k % 2])
        V.zet(x, y + 1, z, G + f"maanlampje_{['wolkje', 'ster', 'maan'][k % 3]}[facing={['north', 'east', 'south', 'west'][k % 4]},lit=true]")
    elif soort == "lantaarn":                            # the park lantern (already used in the quarters)
        paal(V, x, y, z, 3)
        V.zet(x, y + 3, z, G + "park_lantaarn")


HOOGTE = {"muis": 3, "thee": 2, "bloem": 3, "schelp": 2, "lampionpaal": 4, "lampion": 2, "paddenstoel": 1, "potje": 2, "kaarsjes": 2,
          "bloesembol": 3, "ster": 3, "maan": 2, "lantaarn": 4}
KWARTIER = {
    "thee": ["thee", "lampion", "kaarsjes", "thee", "bloem", "potje", "lampionpaal"],
    "muis": ["muis", "lampionpaal", "potje", "muis", "kaarsjes", "lampion"],
    "blub": ["schelp", "lampion", "schelp", "potje", "bloesembol"],
    "padden": ["paddenstoel", "potje", "paddenstoel", "kaarsjes"],
    "gaard": ["bloesembol", "bloem", "potje", "lampionpaal", "kaarsjes", "bloem"],
    "weide": ["maan", "ster", "bloem", "maan", "potje"],
    "veld": ["bloem", "ster", "kaarsjes", "bloem", "muis", "potje"],
    "meer": ["muis", "bloem", "lampionpaal", "potje", "bloesembol", "kaarsjes", "thee", "lampion", "schelp"],
    "bos": ["paddenstoel", "potje", "kaarsjes", "bloesembol", "lampion", "muis"],
}


def kwartier(dx, dz):
    def bij(n, f):
        a, b, r = I.WIJKEN[n]
        return math.hypot(dx - a, dz - b) < r * f
    if bij("theewijkje", 1.45) or bij("theetuin", 1.5):
        return "thee"
    if bij("paddenstoelen", 1.25):
        return "padden"
    if bij("muisjesplein", 2.0) or bij("muisjesheuvels", 0.9):
        return "muis"
    if bij("zangkom", 1.3) or bij("blub_oever", 1.1) or bij("bubbelstrandje", 1.2):
        return "blub"
    if bij("boomgaard", 1.1):
        return "gaard"
    if bij("wolkenweide", 1.1):
        return "weide"
    if bij("bloemenvelden", 1.1) or bij("kraamkamer", 1.8) or bij("vakantiehoekje", 1.1):
        return "veld"
    if math.hypot(dx, dz) < 108:
        return "meer"
    return "bos"


# ------------------------------------------------------------------------------------------------ strings of lights
def snoer(V, x0, z0, x1, z1, y, as_):
    """A straight string of lights (only through free cells). Returns the number of pieces."""
    n = 0
    dx, dz = (1, 0) if as_ == "x" else (0, 1)
    lang = (x1 - x0) if as_ == "x" else (z1 - z0)
    for t in range(lang + 1):
        if V.leeg(x0 + dx * t, y, z0 + dz * t):
            V.zet(x0 + dx * t, y, z0 + dz * t, f"{G}pp_lampjessnoer[axis={as_}]")
            n += 1
    return n


def snoeren(V):
    n = 0
    # over the mouse square: from planter tree to planter tree, just under the crowns
    px, pz = I.P(*I.PLEIN)
    y = PP.niveau("raadhuisje") + 4
    b = [(round(px + math.cos(k) * 10.5), round(pz + math.sin(k) * 10.5)) for k in (0.8, 2.35, 3.95, 5.5)]       # SE SW NW NE
    for (ax, az), (bx, bz), as_ in ((b[1], b[0], "x"), (b[2], b[3], "x"), (b[3], b[0], "z"), (b[2], b[1], "z")):
        if as_ == "x":
            n += snoer(V, min(ax, bx) + 1, az, max(ax, bx) - 1, az, y, "x")
        else:
            n += snoer(V, ax, min(az, bz) + 1, ax, max(az, bz) - 1, y, "z")
    # over the tea table: four posts, two rows
    tx, tz = I.P(*I.WIJKEN["theewijkje"][:2])
    yy = PP.loop(tx, tz)
    def vrij_paal(x, z):
        return V.D["pad2"][x - PP.X0, z - PP.Z0] < 0 and all(V.leeg(x + a, PP.grond(x, z), z + c) and V.leeg(x + a, PP.grond(x, z) + 1, z + c)
                                                            for a in (-1, 0, 1) for c in (-1, 0, 1))
    rijen = [dz for dz in (-4, -5, -3, -6, 2, 3, 4, 1, 5) if vrij_paal(tx - 8, tz + dz) and vrij_paal(tx + 8, tz + dz)]
    for dz in [q for q in rijen if q < 0][:1] + [q for q in rijen if q > 0][:1]:
        for s in (-1, 1):
            x = tx + s * 8
            for yq in range(PP.grond(x, tz + dz), yy + 5):
                V.zet(x, yq, tz + dz, M + "cherry_fence", keep=True)
        n += snoer(V, tx - 7, tz + dz, tx + 7, tz + dz, yy + 4, "x")
    # between blossom trees along the paths
    from scipy import ndimage
    pad = V.D["pad2"] >= 0
    afst = ndimage.distance_transform_edt(~pad)
    stam = [s for s in V.stammen if afst[s[0] - PP.X0, s[1] - PP.Z0] < 7 and not V.D["wand"][s[0] - PP.X0, s[1] - PP.Z0]]
    kand = []
    for a in range(len(stam)):
        for c in range(len(stam)):
            xa, za, ya, ha = stam[a]
            xc, zc, yc, hc = stam[c]
            for as_ in ("x", "z"):
                d, e = (xc - xa, abs(zc - za)) if as_ == "x" else (zc - za, abs(xc - xa))
                if 5 <= d <= 13 and e <= 1 and abs(ya - yc) <= 2 and min(ha, hc) >= 4:
                    kand.append((e, d, xa, za, xc, zc, max(ya, yc) + 3, as_))
    kand.sort()
    gehad = []
    for e, d, xa, za, xc, zc, y, as_ in kand:
        mx, mz = (xa + xc) / 2, (za + zc) / 2
        if any(math.hypot(mx - u, mz - v) < 22 for u, v in gehad) or len(gehad) >= 45:
            continue
        cel = [(xa + t, za) for t in range(1, d)] if as_ == "x" else [(xa, za + t) for t in range(1, d)]
        if sum(not V.leeg(cx, y, cz) for cx, cz in cel[1:-1]) > 2:
            continue
        # 3.5 blocks over a path, never in the ground
        if any(V.D["pad2"][cx - PP.X0, cz - PP.Z0] >= 0 and y < V.D["pad2"][cx - PP.X0, cz - PP.Z0] / 2 + 3.4 for cx, cz in cel) \
                or any(PP.grond(cx, cz) > y - 2 for cx, cz in cel):
            continue
        n += snoer(V, cel[0][0], cel[0][1], cel[-1][0], cel[-1][1], y, as_)
        gehad.append((mx, mz))
    return n, len(gehad)


# ------------------------------------------------------------------------------------------------ the lights beside the paths
def plaats(V):
    D = V.D
    pad2 = D["pad2"].astype(np.int32)
    pad = pad2 >= 0
    tel = collections.Counter()
    tel["snoerstukken"], tel["snoeren"] = snoeren(V)
    houd = np.zeros(pad.shape, bool)                       # keep free (NPC / quest / gathering spots, door fronts)
    for x, y, z in vrije_plekken():
        i, k = x - PP.X0, z - PP.Z0
        if 3 <= i < PP.NX - 3 and 3 <= k < PP.NZ - 3:
            houd[i - 2:i + 3, k - 2:k + 3] = True
    for hu in I.HUIZEN.values():
        for e in (0, 1, 2, 3):
            x, z = I.P(*I.deur(hu, e))
            i, k = int(round(x)) - PP.X0, int(round(z)) - PP.Z0
            houd[i - 1:i + 2, k - 1:k + 2] = True
    # what already shines near a path
    em = np.array([emissie(s) for s in V.pal])
    bron = []
    li, ly, lk = np.nonzero(em[V.V] >= 9)
    afst = np.full(pad.shape, 999, np.int32)
    cellen = list(zip(*np.nonzero(pad)))

    def verspreid(start):
        q = collections.deque()
        for (i, k, d) in start:
            if d < afst[i, k]:
                afst[i, k] = d
                q.append((i, k))
        while q:
            i, k = q.popleft()
            d = afst[i, k] + 1
            for di in (-1, 0, 1):
                for dk in (-1, 0, 1):
                    a, b = i + di, k + dk
                    if 0 <= a < PP.NX and 0 <= b < PP.NZ and pad[a, b] and d < afst[a, b]:
                        afst[a, b] = d
                        q.append((a, b))

    def bij_pad(i, k, y, r=5):
        uit = []
        for a in range(i - r, i + r + 1):
            for b in range(k - r, k + r + 1):
                if 0 <= a < PP.NX and 0 <= b < PP.NZ and pad[a, b]:
                    d = abs(a - i) + abs(b - k) + abs(y - pad2[a, b] / 2)
                    if d <= r + 1:
                        uit.append((a, b, max(0, int(d) - 2)))
        return uit
    start = []
    for i, y, k in zip(li, ly, lk):
        start += bij_pad(int(i), int(k), int(y) + Y0)
    verspreid(start)

    def plek(i, k):
        """The best free natural cell beside path cell (i, k)."""
        best = None
        for r in (2, 3, 4):
            for di in range(-r, r + 1):
                for dk in range(-r, r + 1):
                    a, b = i + di, k + dk
                    if max(abs(di), abs(dk)) != r - 1 + (r > 2) * 0 and r > 2 and max(abs(di), abs(dk)) != r - 1:
                        continue
                    if not (4 < a < PP.NX - 5 and 4 < b < PP.NZ - 5) or pad[a, b] or houd[a, b] or D["wl"][a, b] >= 0 or D["houd"][a, b]:
                        continue
                    if D["wand"][a, b] or not D["mag"][a, b]:
                        continue
                    x, z = a + PP.X0, b + PP.Z0
                    y = PP.grond(x, z)
                    if abs(y - pad2[i, k] / 2) > 2.1 or V.get(x, y - 1, z) != "terrein":
                        continue
                    if any(not V.leeg(x, y + q, z) for q in range(4)):
                        continue
                    nabij = pad[a - 1:a + 2, b - 1:b + 2].any()
                    veld = D["veld"][a, b] >= 0
                    score = (0 if nabij else 1) + 2 * veld + math.hypot(di, dk) * 0.2
                    if best is None or score < best[0]:
                        best = (score, x, y, z)
            if best is not None:
                return best[1:]
        return None
    gezet = []
    overgeslagen = set()
    while True:
        w = [(afst[i, k], i, k) for (i, k) in cellen if (i, k) not in overgeslagen and afst[i, k] > AFSTAND]
        if not w:
            break
        top = max(w)[0]
        # start from the farthest; among the very dark ones the one closest to a light + 2 * AFSTAND (even spacing along a path)
        if top >= 900:
            _, i, k = w[len(w) // 2]
        else:
            _, i, k = max(w)
        dx, dz = i + PP.X0 - I.CX, k + PP.Z0 - I.CZ
        q = None
        if D["brug"][i, k] and D["wl"][i, k] >= 0:           # a bridge: a light on the railing
            for r in (1, 2, 3):
                for di in range(-r, r + 1):
                    for dk in range(-r, r + 1):
                        x, z = i + di + PP.X0, k + dk + PP.Z0
                        for y in range(int(pad2[i, k] // 2) - 1, int(pad2[i, k] // 2) + 3):
                            if q is None and V.get(x, y, z).startswith(M + "cherry_fence") and V.leeg(x, y + 1, z):
                                q = (x, y + 1, z)
            if q is not None:
                V.zet(*q, [G + "lampion_roze[hanging=false]", G + "pp_lantaarntje[vorm=2]", G + "lampion_geel[hanging=false]",
                           G + "pp_lantaarntje[vorm=0]"][len(gezet) % 4])
                gezet.append((q[0], q[2], "brug"))
                tel["brug"] += 1
        if q is None:
            q = plek(i, k)
            if q is not None:
                x, y, z = q
                lijst = KWARTIER[kwartier(dx, dz)]
                buren = [s for _, s in sorted((math.hypot(x - a, z - b), s) for a, b, s in gezet)[:2]]
                r = rng(x, z, 118)
                keus = [s for s in lijst if s not in buren] or lijst
                soort = keus[r.randint(len(keus))]
                soort_bouw(V, soort, x, y, z, r.randint(1 << 16))
                gezet.append((x, z, soort))
                tel[soort] += 1
        if q is None:
            overgeslagen.add((i, k))
            for a in range(i - 1, i + 2):
                for b in range(k - 1, k + 2):
                    overgeslagen.add((a, b))
            continue
        verspreid(bij_pad(q[0] - PP.X0, q[2] - PP.Z0, q[1]) or [(i, k, 2)])
        if afst[i, k] > 4:
            verspreid([(i, k, 3)])
    tel["geen plek"] = len(overgeslagen)
    extra(V, tel)
    return tel


def extra(V, tel):
    """The lake, the islands, the Zangkom and (lightly) the secrets."""
    D = V.D
    XX, ZZ = V.XX, V.ZZ

    def lelie(x, z):
        i, k = x - PP.X0, z - PP.Z0
        if D["wl"][i, k] == 62 and V.get(x, 62, z) == "water" and V.leeg(x, 63, z) and D["pad2"][i, k] < 0 and D["beekd"][i, k] > 4:
            V.zet(x, 63, z, G + "pp_lelielampje")
            tel["lelie"] += 1
            return True
        return False
    # beside the stepping stones
    for reeks in I.STAPSTENEN:
        L = I.lijn(reeks, 1.0)
        for q in range(2, len(L) - 1, 7):
            px, pz = L[q]
            for dx, dz in ((3, 1), (-3, 1), (1, -3), (-1, 3), (2, 2)):
                if lelie(round(px) + dx, round(pz) + dz):
                    break
    # scattered over the still lake: denser by the shore and the Wensboom's island
    R = rng(118, 63, 7)
    gehad = []
    for _ in range(4000):
        a, d = R.rand() * 6.283, math.sqrt(R.rand()) * 70
        x, z = round(I.CX + math.cos(a) * d), round(I.CZ + math.sin(a) * d)
        if any(math.hypot(x - u, z - v) < 15 for u, v in gehad) or len(gehad) >= 34:
            continue
        if lelie(x, z):
            gehad.append((x, z))
    # the Wensboom: a few more lampions high in the crown, flowers of light round the island
    wx, wz = I.P(*I.WENSBOOM)
    n = 0
    for _ in range(400):
        a, d = R.rand() * 6.283, R.uniform(3, 15)
        x, z = round(wx + math.cos(a) * d), round(wz + math.sin(a) * d)
        g = PP.grond(x, z)
        for y in range(g + 6, g + 20):
            if "leaves" in V.get(x, y + 1, z) and V.leeg(x, y, z) and V.leeg(x, y - 1, z):
                V.zet(x, y, z, H.LAMP[n % 3])
                n += 1
                break
        if n >= 8:
            break
    for q in range(5):
        a = q * 2 * math.pi / 5 + 0.9
        x, z = round(wx + math.cos(a) * 9), round(wz + math.sin(a) * 9)
        y = PP.grond(x, z)
        if V.leeg(x, y, z) and V.leeg(x, y + 1, z) and D["pad2"][x - PP.X0, z - PP.Z0] < 0:
            V.zet(x, y, z, M + "cherry_fence")
            V.zet(x, y + 1, z, G + "pp_lantaarntje[vorm=2]")
    tel["wensboom"] = n
    # the Zangkom: shells on the rim beside the aisle, candles on the stage's corners and up the aisle
    x, z = I.P(*I.ZANGKOM)
    for dx, dz in ((-21, 4), (-21, -4), (-14, 15), (-14, -15), (0, 21), (0, -21)):
        for y in range(80, 64, -1):
            if not V.leeg(x + dx, y, z + dz):
                if V.leeg(x + dx, y + 1, z + dz):
                    if "_plaat" in V.get(x + dx, y, z + dz):
                        V.zet(x + dx, y, z + dz, G + "parelmoer")
                    V.zet(x + dx, y + 1, z + dz, G + "pp_lantaarntje[vorm=3]")
                break
    for dx, dz in ((1, 7), (1, -7), (3, 6), (3, -6)):
        if V.leeg(x + dx, 67, z + dz) and not V.leeg(x + dx, 66, z + dz):
            V.zet(x + dx, 67, z + dz, M + "pink_candle[candles=4,lit=true,waterlogged=false]")
    for dx in (-12, -16):
        for dz in (-3, 3):
            for y in range(72, 65, -1):
                b = V.get(x + dx, y, z + dz)
                if b not in ("minecraft:air",):
                    if "_plaat" not in b and V.leeg(x + dx, y + 1, z + dz):
                        V.zet(x + dx, y + 1, z + dz, M + "white_candle[candles=3,lit=true,waterlogged=false]")
                    break
    # the secrets: one shy light each
    for pid, dx, dz, st in (("nest", I.NEST[0] + 5, I.NEST[1] + 3, G + "paddenstoellampje"), ("tuin", I.THEETUIN[0] - 13, I.THEETUIN[1] + 2, G + "glimpaddenstoel"),
                            ("val", -36, -262, G + "paddenstoellampje"), ("val2", -33, -270, G + "glimpaddenstoel")):
        gx, gz = I.P(dx, dz)
        y = PP.grond(gx, gz)
        if V.leeg(gx, y, gz) and D["wl"][gx - PP.X0, gz - PP.Z0] < 0 and V.get(gx, y - 1, gz) == "terrein":
            V.zet(gx, y, gz, st)


# ------------------------------------------------------------------------------------------------ the check (real tiles)
DOORLATEND = ("air", "_fence", "lampion", "lantaarn", "petals", "grass", "flower", "tulip", "allium", "daisy", "bluet", "cornflower", "lily", "lelie",
              "orchid", "dandelion", "torchflower", "wildflowers", "zingbloem", "guhbloem", "candle", "carpet", "kleed", "snoer", "lint", "raam", "waterval",
              "deur", "door", "glas", "kussen", "krukje", "tafel", "theepot", "theeset", "theeservies", "potted", "riet", "peony", "lilac", "bars", "sign",
              "wieken", "schelp", "bloesemblaadjes", "vlaggetjes", "waslijn", "hangmat", "knuffel_", "speelkleed", "schommel", "kaasje", "bed", "lampje",
              "potje", "kaasmolentje", "mand", "bloembak", "rod", "klok", "vine", "gouden", "bellenblaas", "glimpaddenstoel", "fern", "bush")


def opaciteit(st):
    n = st.split("[")[0].split(":")[-1]
    if n in ("grass_block", "podzol"):
        return 15
    if n in ("water",) or n.endswith("leaves"):
        return 1
    if "gloeibladeren" in n:
        return 15
    if any(w in n for w in DOORLATEND):
        return 0
    if n.endswith(("_plaat", "_slab", "_trap", "_stairs")) or n == "dirt_path":
        return 0 if "type=double" not in st else 15
    return 15


def lichtveld(map_, y0=58, y1=110):
    """Block light (0..15) over the domain [x, y, z] from the real tiles."""
    sys.path.insert(0, os.path.join(VR, "audit"))
    import pp_bouw
    import tegellezer as TL
    op = np.zeros((PP.NX, y1 - y0, PP.NZ), np.uint8)
    licht = np.zeros_like(op)
    D = PP.plan()
    # (the tiles are hollow: inside the ground everything is closed)
    ys = np.arange(y0, y1)[None, :, None]
    op[np.broadcast_to(ys < D["top"][:, None, :], op.shape)] = 15
    for tx, tz in pp_bouw.tegels():
        pad = os.path.join(map_, f"t_{tx}_{tz}.nbt")
        if not os.path.exists(pad):
            continue
        pal, (xs, yy, zs, st) = TL.lees(pad)
        o = np.array([opaciteit(s) for s in pal], np.uint8)
        e = np.array([emissie(s) for s in pal], np.uint8)
        i, j, k = xs + tx * 64 - PP.X0, yy - y0, zs + tz * 64 - PP.Z0
        m = (i >= 0) & (i < PP.NX) & (k >= 0) & (k < PP.NZ) & (j >= 0) & (j < y1 - y0)
        op[i[m], j[m], k[m]] = o[st[m]]
        licht[i[m], j[m], k[m]] = e[st[m]]
    cost = np.maximum(op, 1)
    for _ in range(15):
        n = np.zeros_like(licht)
        n[1:] = np.maximum(n[1:], licht[:-1])
        n[:-1] = np.maximum(n[:-1], licht[1:])
        n[:, 1:] = np.maximum(n[:, 1:], licht[:, :-1])
        n[:, :-1] = np.maximum(n[:, :-1], licht[:, 1:])
        n[:, :, 1:] = np.maximum(n[:, :, 1:], licht[:, :, :-1])
        n[:, :, :-1] = np.maximum(n[:, :, :-1], licht[:, :, 1:])
        licht = np.maximum(licht, np.where(n > cost, n - cost, 0).astype(np.uint8))
    return licht, y0


def controle(map_):
    """(report lines, errors): block light on the path cells + the dark stretches."""
    L, y0 = lichtveld(map_)
    D = PP.plan()
    pad2 = D["pad2"].astype(np.int32)
    i, k = np.nonzero(pad2 >= 0)
    y = pad2[i, k] // 2 + (pad2[i, k] % 2) - y0
    v = np.maximum(L[i, y, k], L[i, y + 1, k])
    veld = np.full(pad2.shape, -1, np.int32)
    veld[i, k] = v
    donker = (veld >= 0) & (veld < DONKER)
    seen = np.zeros(donker.shape, bool)
    lang = []
    for a, b in zip(*np.nonzero(donker)):
        if seen[a, b]:
            continue

        def bfs(s):
            q, d = collections.deque([s]), {s: 0}
            while q:
                c = q.popleft()
                for da in (-1, 0, 1):
                    for db in (-1, 0, 1):
                        n = (c[0] + da, c[1] + db)
                        if n not in d and 0 <= n[0] < PP.NX and 0 <= n[1] < PP.NZ and donker[n]:
                            d[n] = d[c] + 1
                            q.append(n)
            return d
        d1 = bfs((a, b))
        for c in d1:
            seen[c] = True
        ver = max(d1, key=d1.get)
        d2 = bfs(ver)
        lang.append((max(d2.values()) + 1, ver[0] + PP.X0, ver[1] + PP.Z0, len(d1)))
    lang.sort(reverse=True)
    fout = [q for q in lang if q[0] > MAX_DONKER]
    R = ["", "## 6. Light on the paths at night (block light, flooded through the real blocks)", "",
         f"- path cells: {len(v)}; mean block light {v.mean():.1f}; dark (< {DONKER}): {(v < DONKER).mean() * 100:.1f} %; "
         f"cosy (4..11): {((v >= 4) & (v < 12)).mean() * 100:.1f} %; bright (>= 12): {(v >= 12).mean() * 100:.1f} %",
         f"- dark stretches longer than {MAX_DONKER} blocks: **{len(fout)}**; the longest: " + ", ".join(f"{q[0]} at ({q[1]}, {q[2]})" for q in lang[:6])]
    return R, len(fout), veld


if __name__ == "__main__":
    import bereikcheck as BC
    R, n, _ = controle(sys.argv[1] if len(sys.argv) > 1 else BC.TEGELS)
    print("\n".join(R))
