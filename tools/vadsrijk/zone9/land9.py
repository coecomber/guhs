"""Zone 9, the world's own buildings on the land of plan9: bridges, the inkpot with the quill you can climb, the golden E, the page edges of
the cliffs, the crevice in the spine, the dog-ear's crawl space, pencil lamps, campfires, signs, the loose spots of VERHAAL9 (bouwkoek,
bordje, strookjes) and trees, blades, flowers and small paper things."""
import math

import numpy as np
from scipy import ndimage

import plan9 as P9
import rvorm as F
import legger_hulp as LH
import sprookje_hulp1 as H1
from adapter import Mix, hash3, vnoise
from rvorm import BLAD, plaat, lantaarn

VUUR = "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"
PAPIER = "guhs:vr_z9_papier[as=y]"
PAPIER_P = "guhs:vr_z9_papier_plaat[type=bottom,waterlogged=false]"
GOUD = Mix(("gold_block", 5), ("yellow_concrete", 2), ("guhs:gouden_dakpan", 1), seed=5)
GOUD_P = "guhs:gouden_dakpan_plaat[type=bottom,waterlogged=false]"
WATER = "minecraft:water[level=0]"
BLOEM = ("poppy", "dandelion", "oxeye_daisy", "cornflower", "azure_bluet", "allium", "white_tulip", "pink_tulip", "orange_tulip", "lily_of_the_valley")
VOOR = {"lila": ("allium", "azure_bluet", "oxeye_daisy"), "perzik": ("orange_tulip", "dandelion", "white_tulip"), "geel": ("dandelion", "oxeye_daisy", "orange_tulip"),
        "blauw": ("cornflower", "azure_bluet", "white_tulip"), "mint": ("lily_of_the_valley", "oxeye_daisy", "azure_bluet"), "roze": ("pink_tulip", "poppy", "allium"),
        "creme": ("oxeye_daisy", "white_tulip", "pink_tulip"), "creme2": ("dandelion", "azure_bluet", "poppy")}
PAPIERBLOEM = {"lila": ("lila", "wit"), "perzik": ("geel", "roze"), "geel": ("geel", "wit"), "blauw": ("blauw", "wit"), "mint": ("wit", "blauw"), "roze": ("roze", "lila"),
               "creme": ("roze", "geel", "blauw", "lila", "wit"), "creme2": ("geel", "blauw", "wit")}
R4 = ("north", "east", "south", "west")


def top(P, x, z):
    return int(P.top[math.floor(x) - P9.X1, math.floor(z) - P9.Z1])


def spriet(k):
    return "guhs:vr_z9_papierspriet[kleur=%s]" % k


def papiertje(s, r, laag):
    return "guhs:vr_z9_papiertje[facing=%s,laag=%s,soort=%s]" % (R4[r % 4], "true" if laag else "false", s)


# ------------------------------------------------------------------------------------------------ bridges
def brug(W, P, pts, breed, y0, y1, boog, hout="cherry", om_de=8):
    """Arched bridge along a polyline in half steps; its ends meet the ground. Returns the highest feet height."""
    p = P9.spline(pts, .5)
    n = len(p)
    X, Z = P.X, P.Z
    D, I = P9.lijn_afstand(X, Z, p, breed / 2 + 2)
    d0, d1 = p[1] - p[0], p[-1] - p[-2]
    na = ((X - p[0][0]) * d0[0] + (Z - p[0][1]) * d0[1] < -.2) | ((X - p[-1][0]) * d1[0] + (Z - p[-1][1]) * d1[1] > .2)
    t = I / (n - 1)
    hh = y0 + (y1 - y0) * t + boog * (1 - (2 * t - 1) ** 2)
    hf = np.floor(hh * 2 + 1e-6) / 2
    dek = (D <= breed / 2) & ~na
    rand = (D > breed / 2) & (D <= breed / 2 + 1.35) & ~na
    goud = {}
    for (i, k) in np.argwhere(dek | rand):
        x, z, v = i + P9.X1, k + P9.Z1, int(hf[i, k])
        half = hf[i, k] - v > .25
        for q in range(0, 4):
            if not W.get(x, v + q, z).startswith(("minecraft:water", "guhs:vr_z9_lint")):
                W.zet(x, v + q, z, None)
        W.zet(x, v - 1, z, hout + "_planks" if dek[i, k] else "stripped_%s_log[axis=x]" % hout)
        if dek[i, k]:
            if half:
                W.zet(x, v, z, plaat(hout))
        else:
            s = int(I[i, k] / 2)
            if half:
                W.zet(x, v, z, hout + "_planks")
            y = v + (1 if half else 0)
            paal = s % om_de == 0
            W.zet(x, y, z, hout + "_fence")
            if paal and all(math.hypot(x - a, z - b) > 4 for (a, b) in goud):
                goud[(x, z)] = y
                W.zet(x, v - 1, z, "gold_block")
                W.zet(x, y + 1, z, lantaarn())
                for q in range(2, 12):
                    if not W.get(x, v - q, z).startswith(("minecraft:air", "minecraft:water")):
                        break
                    W.zet(x, v - q, z, "stripped_%s_log[axis=y]" % hout)
    return float(hf[dek].max())


def bruggen(W, P):
    for id_, z in P9.BRUGGEN.items():
        brug(W, P, [(P9.CX - 17, z + .5), (P9.CX + 16.5, z + .5)], 5, 65, 65, 2.6)
        W.anker(id_, P9.CX - 1, 67, z, 90, "bridge over the fold")
    brug(W, P, [(5689, -889.5), (5742, -884)], 4, 67, 67, 2.0, "spruce")
    W.anker("z9_brug_zuid", 5715, 69, -887, 90, "bridge of the Kantlijnweg")
    brug(W, P, [(5950, -1509), (5951, -1500), (5953, -1488), (5956.5, -1468)], 7, 67, 65, 1.6, "cherry")
    W.anker("z9_brug_noord", 5952, 67, -1490, 180, "bridge where the ribbon crosses the brook")


# ------------------------------------------------------------------------------------------------ inkpot and quill
def inktpot(W, P):
    x, z = P9.POT
    y = P.poty
    cx, cz = x + .5, z + .5
    GL = Mix(("blue_stained_glass", 3), ("light_blue_stained_glass", 1), seed=2, vlek=3)
    prof = [9, 10, 10.6, 10.8, 10.8, 10.6, 10, 9, 7.4, 5.8, 5.2, 5.2, 6.6]
    W.omw(cx, cz, y - 1, [9.4], "black_concrete")
    W.omw(cx, cz, y, prof[:12], GL, hol=1.5)
    W.omw(cx, cz, y, [8.2, 9, 9.4, 9.5, 9.4], WATER)
    W.omw(cx, cz, y, [8.2], "black_concrete")
    W.omw(cx, cz, y + 7, [9.6], "gold_block", hol=1.3)
    # the neck: a gold rim you can walk round (feet y + 13)
    W.omw(cx, cz, y + 12, [8.2], GOUD, hol=4.8)
    W.omw(cx, cz, y + 11, [7.4], "gold_block", hol=2.2)
    W.omw(cx, cz, y + 10, [6.4], "gold_block", hol=1.2)
    # ink that ran over the rim (dry: blue terracotta and ink blocks, no water)
    for a in (2.9, 3.5, .5):
        pts = [(cx + 7.6 * math.cos(a), y + 12.4, cz + 7.6 * math.sin(a)), (cx + 8.6 * math.cos(a), y + 9, cz + 8.6 * math.sin(a)), (cx + 11 * math.cos(a), y + 5, cz + 11 * math.sin(a)),
               (cx + 11.4 * math.cos(a), y, cz + 11.4 * math.sin(a))]
        W.buis(pts, 1.0, Mix(("blue_terracotta", 3), ("guhs:vr_z9_inktletter[licht=false]", 2), seed=3), keep=True)
    # stair of paper round the pot: 26 half steps
    cel = H1.klimpad(W, cx, cz, y, y + 13, 170, 170 - 188, lambda q: 11.6, 2.4, PAPIER, PAPIER_P, vrij=4, onder=lambda h: True)
    for (a, c, k), h in cel.items():                                      # solid paper under it
        for q in range(y - 3, int(h) - 1):
            W.zet(a, q, c, PAPIER, keep=True)
    e = math.radians(-18)
    for r in np.arange(6.6, 14.2, .5):                                    # landing from the stair's end to the rim
        for s in np.arange(-1.6, 1.7, .4):
            q = e - .15
            a, c = cx + r * math.cos(q) - s * math.sin(q), cz + r * math.sin(q) + s * math.cos(q)
            W.zet(a, y + 12, c, GOUD)
            for j in range(13, 17):
                W.zet(a, y + j, c, None)
    for r in (9.2, 12.6):
        a, c = math.floor(cx + r * math.cos(e - .15)), math.floor(cz + r * math.sin(e - .15))
        for q in range(y, y + 12):
            W.zet(a, q, c, "gold_block", keep=True)
    # the quill: shaft, vanes, and the spiral of barbs
    yt = y + 62
    as_ = lambda t: (cx + 1.2 * math.sin(2.2 * t), y + 1 + t * 61, cz - 1.0 * math.sin(2.0 * t))
    W.omw(cx, cz, y + 5, [3.0] * 8, None)
    W.buis([as_(t) for t in np.linspace(0, 1, 30)], np.linspace(1.7, 1.2, 30), Mix(("smooth_sandstone", 3), ("bone_block[axis=y]", 2), ("white_terracotta", 1), seed=1))
    rng = np.random.RandomState(4)
    b = W.box(cx - 16, y + 19, cz - 16, cx + 16, y + 77, cz + 16)
    sl, xx, yy, zz = b
    t = (yy + .5 - y - 19) / 57.0
    u = ((xx + .5 - cx) + (zz + .5 - cz)) / 1.4142                        # along the vane (north-west to south-east)
    w = ((xx + .5 - cx) - (zz + .5 - cz)) / 1.4142                        # across it: the broad side looks south-west
    br = np.where(u > 0, 17.5, 14.5) * np.sin(np.pi * np.clip(t * .90 + .10, 0, 1)) ** .70
    kr = 1.5 * np.sin(u / 6.0) * np.clip(np.abs(u) / 9, 0, 1.3)            # the vane curls a little
    lijn = yy - np.abs(u) * .75                                           # the barbs slant upwards
    spleet = hash3(np.floor(lijn / 7), np.sign(u), 0 * u, 5) < .34
    m = (np.abs(u) < br + 1.2 * (hash3(np.floor(lijn / 2), np.sign(u), 0 * u, 6) - .5)) & (np.abs(w - kr) < .95) & (t < 1) & ~((np.mod(lijn, 7) < 1.4) & spleet & (np.abs(u) > br * .5))
    grijs = np.mod(lijn, 5) < 1.1
    LG, WC, WW, BL = W.id("light_gray_wool"), W.id("white_concrete"), W.id("white_wool"), W.id("light_blue_wool")
    kl = np.where(grijs, LG, np.where(u > 0, WC, WW))
    kl = np.where((t < .12) & (hash3(xx, yy, zz, 7) < .5 - t * 3), BL, kl).astype(np.uint16)
    W.put(sl, m, lambda a, c, d: kl[m], xx, yy, zz)
    W.buis([(cx + 1.0, yt - 2, cz - .9), (cx + .6, yt + 6, cz - .9), (cx - 1.0, yt + 13, cz - .4)], [1.2, .9, .6], "smooth_sandstone")
    cel = H1.klimpad(W, cx, cz, y + 13, yt, 100, 100 - 360 * 4.85, lambda q: 3.6, 2.6, "white_wool", plaat("smooth_quartz"), vrij=4)
    hoogten = {}
    for (a, c, k), h in cel.items():
        hoogten.setdefault((a, c), []).append(h)
    for (a, c, k), h in cel.items():                                      # railing on the outside (never on a tread, also not of the next turn)
        d = math.hypot(a + .5 - cx, c + .5 - cz)
        for (i, j) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (a + i, c + j)
            if math.hypot(q[0] + .5 - cx, q[1] + .5 - cz) < max(d, 5.2) or any(abs(h2 - h) < 3.5 for h2 in hoogten.get(q, ())):
                continue
            v = math.ceil(h - .01)
            if W.leeg(q[0], v, q[1]):
                W.zet(q[0], v - 1, q[1], "white_wool", keep=True)
                W.zet(q[0], v, q[1], "pale_oak_fence", keep=True)
    for (a, c, k), h in cel.items():                                      # barbs carry the treads: spokes to the shaft
        g = math.degrees(math.atan2(c + .5 - cz, a + .5 - cx)) % 30
        if g < 9:
            r = math.hypot(a + .5 - cx, c + .5 - cz)
            for q in np.arange(1.0, r, .5):
                W.zet(cx + (a + .5 - cx) * q / r, int(h) - 2, cz + (c + .5 - cz) * q / r, "smooth_sandstone", keep=True)
    eind = (100 - 360 * 4.85) % 360                                       # the top: a platform that goes on where the spiral ends
    hk = lambda xx, zz: np.degrees(np.arctan2(zz - cz, xx - cx)) % 360
    vak = lambda xx, yy, zz: (np.hypot(xx - cx, zz - cz) < 6.6) & (np.hypot(xx - cx, zz - cz) > 2.2) & (((eind - hk(xx, zz)) % 360) < 105)
    W.vorm(cx - 8, yt - 1, cz - 8, cx + 8, yt - 1, cz + 8, vak, "white_wool")
    W.vorm(cx - 8, yt, cz - 8, cx + 8, yt + 3, cz + 8, vak, None)
    b = W.box(cx - 9, yt, cz - 9, cx + 9, yt, cz + 9)
    xx, zz = b[1][:, 0, :], b[3][:, 0, :]
    m = vak(xx + .5, 0, zz + .5)
    rand = ndimage.binary_dilation(m) & ~m & (np.hypot(xx + .5 - cx, zz + .5 - cz) > 3)
    for (i, k) in np.argwhere(rand):
        q = (int(xx[i, k]), int(zz[i, k]))
        if (q[0], q[1], 4) in cel or (q[0], q[1], 3) in cel and cel[(q[0], q[1], 3)] > yt - 4 or ((hk(q[0] + .5, q[1] + .5) - eind) % 360) < 40:
            continue
        W.zet(q[0], yt - 1, q[1], "white_wool", keep=True)
        W.zet(q[0], yt, q[1], "pale_oak_fence", keep=True)
    g = math.radians(eind - 60)
    ank = (math.floor(cx + 4.6 * math.cos(g)), yt, math.floor(cz + 4.6 * math.sin(g)))
    W.anker("z9_inktpot_top", *ank, 180, "the quill: lookout, strip, reading spot 1")
    g = math.radians(eind - 85)
    W.anker("z9_veer_strook", math.floor(cx + 4.8 * math.cos(g)), yt, math.floor(cz + 4.8 * math.sin(g)), 180, "strip at the top of the quill")
    W.anker("z9_inktpot", x - 17, y, z + 2, 270, "foot of the inkpot's paper stair")


# ------------------------------------------------------------------------------------------------ the E, the cliffs, the spine, the ear
def letter_e(W, P):
    from PIL import Image, ImageDraw, ImageFont
    x0, z0, b, d = P9.E_VAK
    pad = P9.os.path.join(P9.HIER, "letter_e.json")
    if P9.os.path.exists(pad):
        E = [tuple(q) for q in P9.json.load(open(pad))]
    else:
        im = Image.new("L", (70, 80), 0)
        ImageDraw.Draw(im).text((36, 37), "E", font=ImageFont.truetype("C:/Windows/Fonts/georgiab.ttf", 78), fill=255, anchor="mm")
        E = [(int(i), int(j)) for (j, i) in np.argwhere(np.asarray(im) > 110)]
        P9.json.dump(E, open(pad, "w", newline=""))
    y = P.ey
    S = set(E)
    for (i, j) in E:
        for q in range(5):
            W.zet(x0 + i, y + q, z0 + j, GOUD)
        rand = sum((i + a, j + c) in S for (a, c) in ((1, 0), (-1, 0), (0, 1), (0, -1))) < 4
        if rand and hash3(i, 0, j, 3) < .25:
            W.zet(x0 + i, y + 4, z0 + j, "raw_gold_block")
    # a golden stair up the west side of the stem, 10 half steps
    xs = min(i for i, j in E if 34 <= j <= 40)
    for k in range(11):
        hh = y + min(5, .5 * (k + 1))
        v = int(hh)
        for c in (0, 1, 2):
            xx, zz = x0 + xs - 1 - c, z0 + 48 - k
            if (xs - 1 - c, 48 - k) in S:
                continue
            for q in range(y, v):
                W.zet(xx, q, zz, "gold_block")
            if hh - v > .25:
                W.zet(xx, v, zz, GOUD_P)
    for c in (0, 1, 2):
        for k in (11, 12):
            for q in range(5):
                W.zet(x0 + xs - 1 - c, y + q, z0 + 48 - k, "gold_block")
    W.anker("z9_letter_e", x0 + xs + 2, y + 5, z0 + 36, 270, "on the golden E: the small letters, a strip")
    W.anker("z9_e_strook", x0 + xs + 2, y + 5, z0 + 30, 270, "strip on the golden E")
    W.anker("z9_e_voet", x0 + xs - 2, y, z0 + 50, 180, "foot of the golden stair")


def kliffen(W, P):
    """Leaves that stick out of the cliffs, coloured strips in the page edges, dry ink under the stream's end."""
    blad = P.blad
    zoom = ndimage.binary_dilation(blad, iterations=1) & ~blad & P.kaft & (P.mat != P9.TAB)
    t = P.top
    hoog = np.maximum.reduce([np.roll(np.where(blad, t, 0), 1, 0), np.roll(np.where(blad, t, 0), -1, 0), np.roll(np.where(blad, t, 0), 1, 1), np.roll(np.where(blad, t, 0), -1, 1)])
    kops = (np.abs(P.V) - P9.PH) > (np.abs(P.U) - P9.PB)
    lang = np.where(kops, P.X, P.Z)
    for y in range(P9.KAFT + 2, 106):
        q = zoom & (hoog > y + 1) & (t <= y - 1) & (hash3(np.floor((lang + y * 7) / 17), y, kops * 1.0, 131) < .30)
        for (i, k) in np.argwhere(q):
            W.zet(i + P9.X1, y, k + P9.Z1, PAPIER if y % 3 else "guhs:vr_z9_papier_plaat[type=top,waterlogged=false]", keep=True)
    for (i, k) in np.argwhere(zoom & (np.abs(P.Z + 1096) < 40) & (P.X > 6225)):
        x, z = i + P9.X1, k + P9.Z1
        if P.mat[i - 2, k] == P9.INKT:
            for y in range(P9.KAFT, int(hoog[i, k])):
                W.zet(x - 1, y, z, "guhs:vr_z9_inktletter[licht=false]")
                if y < P9.KAFT + 1:
                    W.zet(x, y - 1, z, "guhs:vr_z9_inktletter[licht=false]")


def rug(W, P):
    """The crevice in the spine by bridge 2 (treasure): a low passage into the foot of the left page."""
    for x in range(5891, 5920):
        kamer = x < 5898
        for z in range(-1203 if kamer else -1201, -1196 if kamer else -1199):
            t = top(P, x, z)
            if t <= 65:
                continue
            for y in (65, 66):
                W.zet(x, y, z, None)
            W.zet(x, 64, z, PAPIER)
            if t >= 69:
                for y in (67,):
                    if W.leeg(x, y, z):
                        W.zet(x, y, z, PAPIER)
            else:
                for y in range(67, t + 3):
                    W.zet(x, y, z, None)
    W.zet(5890, 66, -1200, "shroomlight")
    W.zet(5894, 64, -1204, "shroomlight")
    W.zet(5905, 64, -1202, "shroomlight")
    for (x, z) in ((5892, -1203), (5897, -1203)):
        W.zet(x, 65, z, "chiseled_bookshelf[facing=south,slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=false,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=true]")
    W.anker("z9_rug", 5894, 65, -1200, 270, "crevice in the spine by bridge 2: treasure (the bookbinder's thread)")
    W.anker("z9_brug2_strook", 5924, 65, -1188, 90, "strip under / beside bridge 2 (west bank)")


def ezelsoor(W, P):
    """The dog-ear is a mesh per viewer (slice decor9): here only an empty square of 58, its corner half a block lower."""
    W.anker("z9_ezelsoor", 6196, 88, -1064, 135, "the middle of the fold line (block vr_z9_ezelsoor)")
    W.anker("z9_ezelsoor_onder", 6188, 88, -1072, 315, "under the fold: strip, letter, treasure")
    W.anker("z9_ezelsoor_hoek", 6210, 87, -1050, 315, "the corner (the word and the 13 are meshes)")


def oplichten(W, P):
    """Pencil lamps along the ribbon and the paths, at the ascents and the crossings."""
    n = 0
    kl = ("rood", "blauw", "geel", "groen")
    p = P.wegen["lint"][0]

    def paal(x, z, k):
        x, z = math.floor(x), math.floor(z)
        i, j = x - P9.X1, z - P9.Z1
        if not (4 < i < P.X.shape[0] - 4 and 4 < j < P.X.shape[1] - 4):
            return 0
        if P.water[i, j] > 0 or P.ink[i, j] or P.letterd[i, j] < 2 or P.half[i, j] or P.veld[i, j] or P.mat[i, j] in (P9.LINTM, P9.LINTR, P9.PADM, P9.WEG, P9.TAB):
            return 0
        y = int(P.top[i, j])
        if not all(W.leeg(x, y + q, z) for q in range(7)) or W.leeg(x, y - 1, z):
            return 0
        LH.potlood_paal(W, x, y, z, kl[k % 4])
        P.vrij[i - 1:i + 2, j - 1:j + 2] = True
        return 1
    for s in range(10, len(p) - 6, 26):
        d = p[s + 1] - p[s - 1]
        d = d / np.linalg.norm(d)
        for q in (-1, 1):
            for r in (5.6, 6.4, 7.2):
                if paal(p[s][0] - d[1] * q * r, p[s][1] + d[0] * q * r, n):
                    n += 1
                    break
    for naam, q in P.paden.items():
        for s in range(20, len(q) - 8, 34):
            d = q[min(s + 2, len(q) - 1)] - q[s - 2]
            d = d / (np.linalg.norm(d) or 1)
            gelukt = False
            for kant in (1, -1) if (s // 34) % 2 else (-1, 1):
                for r in (3.2, 4.0, 4.8):
                    for ds in (0, 2, -2, 4):
                        if not gelukt and paal(q[s][0] - d[1] * kant * r + d[0] * ds, q[s][1] + d[0] * kant * r + d[1] * ds, n):
                            n, gelukt = n + 1, True
    for naam in P9.WEGEN:
        q = P.wegen[naam][0]
        for s in range(12, len(q) - 6, 30):
            d = q[s + 1] - q[s - 1]
            d = d / np.linalg.norm(d)
            x, z = q[s][0] - d[1] * 3.6, q[s][1] + d[0] * 3.6
            if min(x - P9.X1, P9.X2 - x, z - P9.Z1, P9.Z2 - z) > 42:
                n += paal(x, z, n)
    return n


def kampvuur(W, P, x, z, id_, wat):
    y = top(P, x, z)
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if dx * dx + dz * dz <= 5 and W.leeg(x + dx, y, z + dz):
                W.zet(x + dx, y - 1, z + dz, "packed_mud" if (dx * 3 + dz * 5) % 3 else "coarse_dirt")
    W.zet(x, y, z, VUUR)
    LH.potlood_bank(W, x - 3, y, z + 3, "east", "geel", 6)
    LH.potlood_bank(W, x - 4, y, z - 3, "south", "rood", 5)
    W.anker(id_, x, y, z, 0, wat)


def vlakje(P, x, z, r, uit):
    """(before the columns are filled) a level pad."""


def borden(W, P):
    x, z = 6231, -1467
    y = top(P, x, z)
    W.bord(x, y, z, ["(1) Iemand heeft", "hier ooit willen", "omslaan. Met een", "natte duim."], hout="birch", rot=0)
    W.anker("z9_duim", 6232, y, -1464, 180, "the thumb print on the cover (secret, strip)")
    W.anker("z9_duim_strook", 6238, top(P, 6238, -1477), -1477, 0, "strip on the cover's edge north-east")
    y = top(P, 5816, -864)
    for (x, z, b) in ((5816, -862, [("west", ["Het Opengeslagen", "Boek", "noordoost", ""]), ("south", ["Ridderrijk", "zuid", "", ""]), ("east", ["Kantlijnweg", "west", "", ""])]),
                      (5927, -934, [("west", ["Volg het lint.", "Niet aan trekken.", "", ""]), ("east", ["De Boekenlegger", "rechtdoor", "", ""])])):
        y = top(P, x, z)
        for q in range(3):
            W.zet(x, y + q, z, "stripped_birch_log[axis=y]")
        W.zet(x, y + 3, z, lantaarn())
        for (f, t) in b:
            dx, dz = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}[f]
            W.bord(x + dx, y + 1, z + dz, t, hout="birch", muur=f)
    W.anker("z9_aankomst", 5812, top(P, 5812, -870), -870, 0, "the edge of the book: arrival text")
    W.anker("z9_lint", 5919, top(P, 5919, -937), -937, 0, "start of the ribbon (swallow tail); treasure")
    W.anker("z9_noordlint", 5958, top(P, 5958, -1459), -1459, 180, "campfire and travel spot at the head of the ribbon")
    W.anker("z9_grens_west", 5577, top(P, 5577, -833), -833, 0, "where the Kantlijnweg comes in")
    W.anker("z9_grens_noord", 5865, top(P, 5865, -1664), -1664, 0, "where the Noordweg comes in")
    W.anker("z9_grens_zuid", 5796, top(P, 5796, -834), -834, 0, "where zone 8's road arrives")


def vrij_plek(P, x, z, r=14, veld=False):
    """Nearest open page cell (grass or paper, no letter within 2, outside every circle + 6) round (x, z)."""
    i, k = math.floor(x) - P9.X1, math.floor(z) - P9.Z1
    sl = (slice(i - r, i + r + 1), slice(k - r, k + r + 1))
    ok = np.isin(P.mat[sl], (P9.GRAS, P9.PAPIER)) & ~P.oor[sl] & (P.letterd[sl] > 2.2) & (P.dplek[sl] > 6) & P.blad[sl] & ~P.vrij[sl] & ~P.half[sl] & (P.ink[sl] == 0)
    q = np.argwhere(ok)
    if not len(q):
        return None
    b = q[np.argmin(np.hypot(q[:, 0] - r, q[:, 1] - r))]
    return int(b[0] + i - r + P9.X1), int(b[1] + k - r + P9.Z1)


def losse_plekken(W, P):
    """Spots of VERHAAL9 no builder has: blown-away pieces of house, the signs of nobody, fishing and bee spots."""
    for n, q in enumerate(((5845, -1298), (5858, -1253), (5847, -1212), (5748, -1305)), 1):      # (found once with vrij_plek; fixed: the story uses them)
        W.anker("z9_bouwkoek_%d" % n, q[0], top(P, *q), q[1], 0, "teller z9_bouwkoek: a blown-away piece of house between the letters")
        P.vrij[q[0] - P9.X1 - 1:q[0] - P9.X1 + 2, q[1] - P9.Z1 - 1:q[1] - P9.Z1 + 2] = True
    teksten = (["DEZE BOOM:", "VAN NIEMAND", "", ""], ["DEZE PLAS:", "VAN NIEMAND", "", ""], ["DEZE KOE:", "VAN NIEMAND", "(zij weet het)", ""], ["DEZE WOLK:", "VAN NIEMAND", "", ""],
               ["DIT BORDJE:", "VAN NIEMAND", "", ""])
    for n, (pad, f) in enumerate((("guheizer", .55), ("laars", .45), ("repel", .6), ("kikker", .5), ("balzaal", .5))):
        p = P.paden[pad]
        s = int(len(p) * f)
        q = vrij_plek(P, p[s][0], p[s][1], 12)
        y = top(P, *q)
        dx, dz = p[s][0] - q[0] - .5, p[s][1] - q[1] - .5
        rot = int(round(math.atan2(-dx, dz) / (math.pi / 8))) % 16
        W.bord(q[0], y, q[1], teksten[n], hout="birch", rot=rot)
        sx, sz = (int(math.copysign(1, dx)), 0) if abs(dx) > abs(dz) else (0, int(math.copysign(1, dz)))
        W.anker("z9_bordje_%d" % (n + 1), q[0] + sx, top(P, q[0] + sx, q[1] + sz), q[1] + sz, 0, "teller z9_bordje: before the sign of nobody (sign at %d, %d, %d)" % (q[0], y, q[1]))
        P.vrij[q[0] - P9.X1 - 1:q[0] - P9.X1 + 2, q[1] - P9.Z1 - 1:q[1] - P9.Z1 + 2] = True
    W.anker("z9_vis_brug3", 5928, top(P, 5928, -1087), -1087, 270, "fishing 60: the brook by bridge 3")
    W.anker("z9_vis_beek", 5954, top(P, 5954, -1226), -1226, 90, "fishing: the brook by the ribbon")
    q = P.stroom["rand"][len(P.stroom["rand"]) // 2]
    q = vrij_plek(P, q[0], q[1] - 4, 8) or (int(q[0]), int(q[1]) - 6)
    W.anker("z9_vis_inkt", q[0], top(P, *q), q[1], 0, "fishing 76: the ink stream")
    x, z = 5646, -1120
    y = top(P, x, z)
    W.zet(x, y, z, "spruce_planks")
    W.zet(x, y + 1, z, "beehive[facing=east,honey_level=5]")
    W.anker("z9_korf_kaft", x + 1, y, z, 90, "bees 74: hive on the edge of the cover (block west of it)")
    for n, (x, z) in enumerate(((5648, -1474), (5646, -1026), (6234, -1026)), 1):
        W.anker("z9_bladgoud_%d" % n, x, top(P, x, z), z, 0, "gathering 80: gold leaf on a golden corner")


# ------------------------------------------------------------------------------------------------ green
def boompje(W, x, y, z, tn, rng):
    q = rng.rand()
    h, r = int(rng.uniform(5, 8)), rng.uniform(2.3, 3.4)
    if tn in ("roze", "lila"):
        s = "cherry" if q < .75 else "birch"
    elif tn in ("geel", "perzik"):
        s = "birch" if q < .5 else "bloei" if q < .8 else "oak"
    elif tn in ("creme", "creme2"):
        s = "birch" if q < .4 else "cherry" if q < .65 else "bloei" if q < .85 else "oak"
    else:
        s = "oak" if q < .45 else "birch" if q < .75 else "cherry"
    if s == "bloei":
        W.vul(x, y, z, x, y + h - 2, z, "oak_log[axis=y]")
        W.bol(x + .5, y + h - 1, z + .5, r, Mix((BLAD("flowering_azalea"), 2), (BLAD("azalea"), 1), seed=3), ry=r * .8, keep=True, ruis=.22, seed=x & 15)
        return
    F.boom(W, x, y, z, s, h, r, 3)


def bomen(W, P, bezet):
    rng = np.random.RandomState(3)
    bos = vnoise(P.X, P.Z, 46, 111)
    n = 0
    for _ in range(3200):
        i, k = rng.randint(P9.CX - P9.PB - P9.X1, P9.CX + P9.PB - P9.X1), rng.randint(P9.CZ - P9.PH - P9.Z1, P9.CZ + P9.PH - P9.Z1)
        x, z = i + P9.X1, k + P9.Z1
        if P.vrij[i, k] or P.mat[i, k] != P9.GRAS or P.half[i, k] or P.dplek[i, k] < 5 or P.oor[i, k]:
            continue
        if 5652 < x < 5676 and -1296 < z < -1146:                          # Roodguhpje's forest is there
            continue
        if bezet[i - 3:i + 4, k - 3:k + 4].any() or P.lels[i, k] < 14:
            continue
        rand = -P.buiten[i, k] < 22
        p = .55 if rand else .30 if P.dplek[i, k] < 14 else .05 if bos[i, k] > 0 else .02
        if rng.rand() > p or P.letterd[i, k] < (4.6 if rand else 5.2):
            continue
        y = int(P.top[i, k])
        if not W.leeg(x, y, z) or not W.leeg(x, y + 6, z):
            continue
        boompje(W, x, y, z, P9.TINTEN[P.tint[i, k]], rng)
        P.vrij[i - 3:i + 4, k - 3:k + 4] = True
        n += 1
    return n


def sprieten(W, P, log=print):
    """Blades, flowers and small paper things on every page cell nobody built on."""
    X, Z = P.X, P.Z
    waaiergroen(W, P)
    ok0 = P.blad & np.isin(P.mat, (P9.GRAS, P9.PAPIER)) & (P.ink == 0) & ~P.oor
    xi, zi = np.floor(X).astype(int), np.floor(Z).astype(int)
    h = [hash3(xi, n, zi, 71 + n) for n in range(5)]
    veld = vnoise(X, Z, 17, 33) * .5 + .5
    bl = vnoise(X, Z, 11, 35)
    pal = W.pal
    tel = dict(spriet=0, sprietplaat=0, bloem=0, papier=0, kaal=0, totaal=0)
    gras = np.array([s.startswith("guhs:vr_z9_papiergras[") for s in pal])
    plaatg = np.array([s.startswith("guhs:vr_z9_papiergras_plaat[") for s in pal])
    pap = np.array([s.startswith("guhs:vr_z9_papier[") for s in pal])
    papp = np.array([s.startswith("guhs:vr_z9_papier_plaat[") for s in pal])
    grond = np.array([s.startswith(("minecraft:grass_block", "minecraft:moss_block")) for s in pal])
    for (i, k) in np.argwhere(ok0):
        t, half = int(P.top[i, k]), bool(P.half[i, k])
        j = t - W.o[1]
        ond = W.v[i, j - 1, k]
        hier = W.v[i, j, k]
        if P.letterd[i, k] < 1.2 or P.inkrand[i, k]:
            continue
        kl = P9.TINTEN[P.tint[i, k]]
        dicht = .30 + .5 * veld[i, k]
        tel["totaal"] += 1
        a = h[0][i, k]
        if half:
            if hier < len(plaatg) and plaatg[hier] and W.v[i, j + 1, k] == 0:
                if a < dicht:
                    W.v[i, j, k] = W.id("guhs:vr_z9_papiergras_sprietplaat[kleur=%s,waterlogged=false]" % kl)
                    tel["sprietplaat"] += 1
                elif a < dicht + .035 + .06 * (bl[i, k] > .15):
                    kz = PAPIERBLOEM[kl]
                    W.v[i, j + 1, k] = W.id(papiertje("bloem_" + kz[int(h[1][i, k] * len(kz))], int(h[2][i, k] * 4), True))
                    tel["papier"] += 1
                elif a < dicht + .105:
                    W.v[i, j + 1, k] = W.id(papiertje(losding(h[1][i, k]), int(h[2][i, k] * 4), True))
                    tel["papier"] += 1
                else:
                    tel["kaal"] += 1
            elif hier < len(papp) and papp[hier] and W.v[i, j + 1, k] == 0 and a < .05:
                W.v[i, j + 1, k] = W.id(papiertje(losding(h[1][i, k]), int(h[2][i, k] * 4), True))
                tel["papier"] += 1
            continue
        if hier != 0 or ond >= len(gras):
            continue
        if gras[ond]:
            if a < dicht * .86:
                W.v[i, j, k] = W.id(spriet(kl))
                tel["spriet"] += 1
            elif a < dicht * .86 + .05 + .12 * (bl[i, k] > .12):
                W.v[i, j, k] = W.id("minecraft:" + VOOR[kl][int((vnoise_i(i, k) + h[1][i, k]) * 3) % 3])
                tel["bloem"] += 1
            elif a < dicht * .86 + .17 + .06 * (bl[i, k] < -.15):
                kz = PAPIERBLOEM[kl]
                s = "bloem_" + kz[int(h[3][i, k] * len(kz))] if h[1][i, k] < .5 else losding(h[3][i, k])
                W.v[i, j, k] = W.id(papiertje(s, int(h[2][i, k] * 4), False))
                tel["papier"] += 1
            else:
                tel["kaal"] += 1
        elif pap[ond] and a < .06 and (P.veld[i, k] == 0):
            W.v[i, j, k] = W.id(papiertje(losding(h[1][i, k]), int(h[2][i, k] * 4), False))
            tel["papier"] += 1
        elif grond[ond] and a < .4:
            W.v[i, j, k] = W.id("minecraft:short_grass" if a < .3 else "minecraft:" + BLOEM[int(h[1][i, k] * 10)])
    log("groen:", tel)


def waaiergroen(W, P):
    """The fanned-out leaves behind the egg: bushes and hanging leaves on the treads."""
    xi, zi = np.floor(P.X).astype(int), np.floor(P.Z).astype(int)
    h = hash3(xi, 9, zi, 61)
    n = vnoise(P.X, P.Z, 6, 62)
    d = ndimage.distance_transform_edt(~P.lintval)
    for (i, k) in np.argwhere(P.klif & (h < .20) & (n > -.12) & (d > 2) & ~P.half):
        x, z, y = i + P9.X1, k + P9.Z1, int(P.top[i, k])
        if not W.leeg(x, y, z) or P.letterd[i, k] < 3:
            continue
        s = ("flowering_azalea", "azalea", "cherry", "azalea")[int(h[i, k] * 1000) % 4]
        W.zet(x, y, z, BLAD(s))
        for (a, b) in ((1, 0), (0, 1), (0, -1)):                          # over the edge, hanging down
            if int(P.top[i + a, k + b]) < y - 1 and W.leeg(x + a, y, z + b):
                for q in range(0, 1 + int(h[i, k] * 15)):
                    if y - q < P.top[i + a, k + b] or not W.leeg(x + a, y - q, z + b):
                        break
                    W.zet(x + a, y - q, z + b, BLAD(s))


def vnoise_i(i, k):
    return (i // 7 * 31 + k // 7 * 17) % 3 / 3.0


def losding(q):
    for g, s in ((.34, "vel"), (.56, "vel_tekst"), (.67, "prop"), (.76, "vliegtuigje"), (.83, "paperclip"), (.885, "punaise_rood"), (.94, "punaise_blauw"), (.97, "potlood_rood"), (1.1, "potlood_blauw")):
        if q < g:
            return s


def beekgroen(W, P):
    """Reeds and grass on the banks, paper boats on the water."""
    d = ndimage.distance_transform_edt(~P.beekbed)
    xi, zi = np.floor(P.X).astype(int), np.floor(P.Z).astype(int)
    h = hash3(xi, 3, zi, 5)
    zand = (P.mat == P9.ZAND) & (d > 0) & (d < 4) & ~P.zee
    n = 0
    for (i, k) in np.argwhere(zand & (h < .16)):
        t = int(P.top[i, k])
        j = t - W.o[1]
        if W.v[i, j, k] or P.half[i, k] or W.v[i, j + 1, k]:
            continue
        nat = P.water[max(0, i - 1):i + 2, max(0, k - 1):k + 2].max() > 0 and t == 63
        if nat and h[i, k] < .09 and any(W.pal[W.v[i + a, j - 1, k + b]].startswith("minecraft:water") for (a, b) in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            for q in range(1 + int(h[i, k] * 33)):
                W.v[i, j + q, k] = W.id("sugar_cane[age=0]")
            n += 1
    for s, z in enumerate(range(-1456, -1040, 27)):
        k = z - P9.Z1
        if any(abs(z - b) < 7 for b in P9.BRUGGEN.values()):
            continue
        i = int(np.argmin(P.Db[:, k]))
        i += (s % 5) - 2
        if P.water[i, k] > 0 and W.leeg(i + P9.X1, 63, z):
            W.zet(i + P9.X1, 63, z, papiertje("bootje", s, False))
    return n


def buitenland(W, P, bezet):
    """Grass, flowers and trees of the mainland outside the book (the rules of vasteland/maak_vl.planten, so nothing changes at the edge)."""
    import zeenaad as ZN
    X, Z = np.floor(P.X), np.floor(P.Z)
    hs, hs2 = ZN.hash01(X, Z, 61), ZN.hash01(X, Z, 62)
    ok = ~P.blad & ~P.kaft & (P.mat == P9.NATUUR) & (P.water < 0) & ~P.zee
    gx, gz = np.floor_divide(X.astype(np.int64), 9), np.floor_divide(Z.astype(np.int64), 9)
    kies = (np.mod(X.astype(np.int64), 9) == (ZN.hash01(gx, gz, 63) * 9).astype(np.int64)) & (np.mod(Z.astype(np.int64), 9) == (ZN.hash01(gx, gz, 64) * 9).astype(np.int64))
    bos = ZN.ruis2(X, Z, 70, 84) > 0.62
    kans = np.where(bos, .45, .05) + .10 * (P.rf > 8) * (P.randd > 20)
    n = 0
    for (i, k) in np.argwhere(kies & ok & (ZN.hash01(gx, gz, 65) < kans) & ~P.vrij):
        x, z = i + P9.X1, k + P9.Z1
        if not (4 <= i < P.X.shape[0] - 4 and 4 <= k < P.X.shape[1] - 4) or P.half[i, k] or P.rf[i, k] < 8 or bezet[i - 4:i + 5, k - 4:k + 5].any():
            continue
        if np.isin(P.mat[i - 5:i + 6, k - 5:k + 6], (P9.WEG, P9.LINTM, P9.LINTR)).any() or P.water[i - 3:i + 4, k - 3:k + 4].max() > 0:
            continue
        t = P.top[i - 1:i + 2, k - 1:k + 2]
        y = int(P.top[i, k])
        if t.max() - t.min() > 1 or not W.leeg(x, y, z) or not W.get(x, y - 1, z).startswith(("minecraft:grass", "minecraft:podzol", "minecraft:moss")):
            continue
        s = "birch" if hs2[i, k] < .35 else "cherry" if hs2[i, k] > .86 and P.randd[i, k] > 30 else "oak"
        F.boom(W, x, y, z, s, 5 + int(hs[i, k] * 2) + (s == "birch"), 2.6 + hs2[i, k], 3)
        n += 1
    pal = W.pal
    plant = np.array([s.startswith(("minecraft:grass_block", "minecraft:podzol", "minecraft:moss_block")) for s in pal])
    for (i, k) in np.argwhere(ok & (hs < .22) & ~P.half):
        j = int(P.top[i, k]) - W.o[1]
        if W.v[i, j, k] or W.v[i, j - 1, k] >= len(plant) or not plant[W.v[i, j - 1, k]]:
            continue
        nabij = .22 if P.rf[i, k] < 60 and P.randd[i, k] > 24 else .09
        if hs[i, k] < .07 or hs[i, k] < nabij - .05:
            W.v[i, j, k] = W.id("minecraft:short_grass")
        elif hs[i, k] < nabij + .02:
            W.v[i, j, k] = W.id("minecraft:" + ("oxeye_daisy", "white_tulip", "oxeye_daisy", "pink_tulip")[int(hs2[i, k] * (3 if nabij < .1 else 4))])
    return n


def nl_lampen(W, P):
    """The mainland's own lamp posts and milestones that still stand along a road here (block by block, as niemandsland_vl makes them)."""
    import niemandsland_vl as NL
    n = 0
    for (tx, tz), (bl, be) in NL.bouwsels().items():
        if not (P9.TX0 <= tx <= P9.TX1 and P9.TZ0 <= tz <= P9.TZ1):
            continue
        for i, y, k, st in bl:
            x, z = tx * 64 + i, tz * 64 + k
            if P.randd[x - P9.X1, z - P9.Z1] < 40:
                W.zet(x, y, z, None if st == "minecraft:air" else st)
                n += 1
        for q, v in (be.items() if isinstance(be, dict) else be):
            x, z = tx * 64 + q[0], tz * 64 + q[2]
            if P.randd[x - P9.X1, z - P9.Z1] < 40 and "sign" in W.get(x, q[1], z):
                W.be[(x, q[1], z)] = v
    return n
