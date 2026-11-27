"""Vadswatt (zone 7): de indeling en de wereldgenerator. Coördinaten relatief aan De Grote Vadscentrale (0, 0),
x = oost, z = zuid. Het Zijdeland ligt in het zuidwesten, over het kanaal.

Indeling (ook gebruikt door kaart.py):
  stad binnen de muur: |x|, |z| <= 225 met afgeschuinde hoeken (|x| + |z| <= 330)
  kanaal: zuid z 238..262, west x -262..-238 (de rivier van Saffraanpoort, komt in de zuidwesthoek binnen)
  ringen: plein r < 62 (Centrale), ringweg + zweeftram r 126..136, wijken daartussen en daarbuiten
  wijken: Ambachtswijk NW, Uitvinderswijk NO, Stationswijk ZO, Havenwijk ZW
  platteland: noord en oost (zone ~900 x 900: x -280..620, z -620..280)
"""
import math
import numpy as np
import schemerkit as SK
import vpalet as VP
import vbouw as VB
import vhuis as VH
import vtech as VT
import vmuur as VM
import vland as VL
import vsilhouet as VS
from vpalet import b

Y0 = VB.Y0
A = 225          # halve stadsbreedte (muur)
SCHUIN = 330     # afgeschuinde hoeken: |x| + |z| <= SCHUIN
KANAAL_Z = (238, 262)
KANAAL_X = (-262, -238)
WATER_Y = Y0 - 2   # [zone 7 kaart] = the Vadsrijk sea level 62 (the canals run into the open sea)
PLEIN_R = 62
RING = (126, 136)
TRAM_R = 131

WIJSTOREN = (-92, -70)
STATION = (66, 84, 126, 110)       # x1, z1, x2, z2
MARKT = (14, 72, 62, 112)
KLOKTOREN = (-30, 74)
GIETERIJ = (-125, -150)
ACADEMIE = (125, -140)
HAVEN = (-200, 150, -128, 206)     # binnenhaven (water)
HAVENGAT = (-176, -160)            # doorgang in de zuidmuur naar het kanaal
STEEG = (18, 136, 46, 222)         # het pijpensteegje (eigen bouw)
SLUIS = (-112, -82)

GERESERVEERD = [
    (WIJSTOREN[0] - 15, WIJSTOREN[1] - 15, WIJSTOREN[0] + 15, WIJSTOREN[1] + 15),
    (STATION[0] - 3, STATION[1] - 3, STATION[2] + 3, STATION[3] + 3),
    (MARKT[0] - 3, MARKT[1] - 3, MARKT[2] + 3, MARKT[3] + 3),
    (KLOKTOREN[0] - 8, KLOKTOREN[1] - 8, KLOKTOREN[0] + 8, KLOKTOREN[1] + 8),
    (GIETERIJ[0] - 30, GIETERIJ[1] - 18, GIETERIJ[0] + 30, GIETERIJ[1] + 18),
    (ACADEMIE[0] - 30, ACADEMIE[1] - 20, ACADEMIE[0] + 30, ACADEMIE[1] + 20),
    (HAVEN[0] - 4, HAVEN[1] - 4, HAVEN[2] + 4, A),
    (STEEG[0] - 1, STEEG[1] - 1, STEEG[2] + 1, STEEG[3] + 1),
    (-14, 62, 14, A),           # brede laan naar de Zuidpoort
    (VT.SPIRAAL[0] - 13, VT.SPIRAAL[1] - 13, VT.SPIRAAL[0] + 13, VT.SPIRAAL[1] + 13),
    (VT.HOOGKAS[0] - 9, VT.HOOGKAS[1] - 9, VT.HOOGKAS[0] + 22, VT.HOOGKAS[1] + 13),
    (VT.MEERMAST[0] - 5, VT.MEERMAST[1] - 5, VT.MEERMAST[0] + 5, VT.MEERMAST[1] + 5),
    (-174, -31, -156, 73),      # Tweelingtorens + skybrug
    (-36, 178, -8, 200),        # onderstation Zuid
]

# platteland (voor de kaart en de renders)
MOLENS = [(-60, -300), (40, -330), (300, -40), (330, 90), (420, -200)]
SCHUREN = [(120, -300), (330, 20), (450, -330)]
BOERDERIJEN = [(-160, -330, "oogsters"), (380, 160, "scheerstal"), (500, -60, "kaaskassen"),
               (-20, -420, "plantagebakken")]
PROEFVELD = (300, -470, 470, -300)
KOPERMIJN = (-150, -470)
KAMPVUREN = [(-60, 300), (260, -190), (480, 60), (60, -500)]
STOOMWALS = [(280, -120), (420, -120), (520, -10), (520, 180), (380, 230), (270, 160), (290, 30), (280, -120)]   # [zone 7 kaart] (250, 30) was on the wall


def in_stad(x, z, marge=0):
    return (np.maximum(np.abs(x), np.abs(z)) <= A - marge) & (np.abs(x) + np.abs(z) <= SCHUIN - marge)


def vrij(x, z):
    """Mag hier een gewoon stadshuis staan?"""
    r = math.hypot(x, z)
    if r < PLEIN_R + 4 or RING[0] - 2 <= r <= RING[1] + 2:
        return False
    if abs(x) <= 7 or abs(z) <= 7:
        return False
    if not in_stad(x, z, 10):
        return False
    for (a, c, d, e) in GERESERVEERD:
        if a <= x <= d and c <= z <= e:
            return False
    return True


# ===================================================================================================== land
def _bult(x, c, r, f):
    return np.clip(1 - (np.abs(x - c) - r) / f, 0, 1)


def recht(x):
    """1 = recht, bebouwd stuk (bij de ophaalbrug en de sluis), 0 = vrij kronkelend."""
    return np.maximum(np.maximum(_bult(x, 0, 30, 30), _bult(x, (SLUIS[0] + SLUIS[1]) / 2, 26, 25)),
                      _bult(x, 112, 56, 20))   # [zone 7 kaart] the Raderkade (4 water wheels x 60..165): a straight quay


def kanaal_zc(x):
    w = recht(x)
    m = 255 + 5 * np.sin(x / 53.0 + 0.4) + 2.5 * np.sin(x / 23.0 + 1.3)
    return 250 * w + m * (1 - w)


def kanaal_hw(x):
    w = recht(x)
    m = 10.5 + 3.5 * np.sin(x / 41.0 + 2) + 1.5 * np.sin(x / 17.0) + 8 * np.exp(-((x - EILAND[0]) / 22.0) ** 2)
    return 12 * w + m * (1 - w)


def kanaal_xc(z):
    return -255 - 5 * np.sin(z / 47.0 + 1) - 2.5 * np.sin(z / 19.0 + 2)


def kanaal_hwx(z):
    return 10.5 + 3.5 * np.sin(z / 37.0) + 1.5 * np.sin(z / 13.0 + 1)


EILAND = (232, 5.5)  # x, straal (z volgt het kanaal)


def water_masker(X, Z):
    """(water, zijde, afstand-tot-kanaal) voor arrays X, Z. Zijde = de Zijdeland-kant van het water."""
    zc, hw = kanaal_zc(X), kanaal_hw(X)
    xc, hwx = kanaal_xc(Z), kanaal_hwx(Z)
    zuid = (np.abs(Z - zc) <= hw) & (X >= xc - hwx)
    west = (np.abs(X - xc) <= hwx) & (Z <= zc + hw)
    # [zone 7 kaart] continent layout: the canal is the city's moat. It ends east of the city at x ~360 and drains SOUTH out
    # of the tiles (a stream the continent's Vadswatt stream continues); no river to the south-west any more
    zuid = zuid & ((X <= 360) | ((X - 360) ** 2 + (Z - zc) ** 2 <= hw ** 2))
    sx = 370 + 6 * np.sin(Z / 17.0) + 3 * np.sin(Z / 7.0)
    beek = (np.abs(X - sx) <= 4.5) & (Z >= zc) & (Z <= 330)
    zuid = zuid | beek
    rivier = np.zeros(np.shape(X), bool)
    ez = float(kanaal_zc(EILAND[0]))
    eiland = (X - EILAND[0]) ** 2 + (Z - ez) ** 2 <= EILAND[1] ** 2
    water = (zuid | west | rivier) & ~eiland
    zijde = ((Z > zc + hw) | (X < xc - hwx)) & ~water
    d = np.minimum(np.where(Z > zc + hw, Z - (zc + hw), 999), np.where(X < xc - hwx, (xc - hwx) - X, 999))
    return water, zijde, d, eiland


def bouw_land(W):
    X, Z = W.XX, W.ZZ
    stad = in_stad(X, Z, -6)
    water, zijde, d_kan, eiland = water_masker(X, Z)
    haven = (X >= HAVEN[0]) & (X <= HAVEN[2]) & (Z >= HAVEN[1]) & (Z <= HAVEN[3])
    havengat = (X >= HAVENGAT[0]) & (X <= HAVENGAT[1]) & (Z >= HAVEN[3]) & (Z <= kanaal_zc(X))
    water = water | haven | havengat
    zijde = zijde & ~water
    n1 = SK.vnoise(X, Z, cell=70, seed=7, oct=3)
    n2 = SK.vnoise(X, Z, cell=24, seed=9, oct=2)
    H = np.full(X.shape, float(Y0 - 1))
    duin = np.clip((d_kan - 20) / 90.0, 0, 1)
    H = np.where(zijde, Y0 - 1 + duin * (n1 * 14 + n2 * 3) + np.clip(d_kan - 6, 0, 3) * 0.3, H)
    land = ~stad & ~zijde & ~water
    H = np.where(land, Y0 - 1 + n1 * 3.0 * np.clip((np.maximum(np.abs(X), np.abs(Z)) - 240) / 30, 0, 1), H)
    H = np.where(land, H + VT.relief(X, Z), H)
    H = np.where(eiland, Y0, H)
    H = np.floor(H)
    bodem = np.full(H.shape, float(W.b[1]))
    ids = dict(steen=W.id(b("steen")), steen2=W.id(b("steen2")), kassei=W.id(b("kassei")), gras=W.id(b("gras")),
               aarde=W.id(b("aarde")), zand=W.id(b("zand")), zand2=W.id(b("zand2")), tuf=W.id(b("tuf")),
               modder=W.id("minecraft:mud"), grind=W.id("minecraft:gravel"), mos=W.id("minecraft:mossy_cobblestone"),
               pad=W.id("minecraft:coarse_dirt"))
    hz = SK.hash3(X, 0, Z, 4)
    zandig = zijde & (SK.vnoise(X, Z, cell=16, seed=21, oct=2) < duin * 1.25 + 0.08)
    # oevers: rand van 2 blokken langs het water (niet bij de bebouwde kades)
    from scipy.ndimage import binary_dilation
    oever = binary_dilation(water, iterations=2) & ~water
    kade = oever & (recht(X) > 0.3) & (np.abs(Z - 250) < 20)
    oever_nat = oever & ~kade & ~stad

    def laag(y, m):
        diep = H - math.floor(y)
        top = diep < 1
        out = np.full(H.shape, ids["steen"], np.uint16)
        straat = np.where(hz < 0.45, ids["steen"], np.where(hz < 0.75, ids["steen2"], ids["kassei"]))
        out = np.where(stad & top, straat, out)
        out = np.where(land & top, ids["gras"], out)
        out = np.where(land & ~top & (diep < 4), ids["aarde"], out)
        out = np.where(zijde & top, np.where(zandig, ids["zand"], ids["gras"]), out)
        out = np.where(zijde & ~top & (diep < 4), np.where(zandig, ids["zand2"], ids["aarde"]), out)
        oe = np.where(hz < 0.35, ids["mos"], np.where(hz < 0.55, ids["grind"], np.where(hz < 0.7, ids["modder"], ids["gras"])))
        out = np.where(oever_nat & top, oe, out)
        out = np.where(eiland & top, ids["gras"], out)
        return out
    W.kolom(bodem, np.where(water, WATER_Y - 6, H), None, laagfn=laag)
    # bedding: ondieper aan de randen
    W.kolom(np.full(H.shape, WATER_Y - 6.0), np.full(H.shape, WATER_Y - 6.0), b("steen"), mask=water)
    W.kolom(np.full(H.shape, WATER_Y - 5.0), np.full(H.shape, float(WATER_Y)), "minecraft:water[level=0]", mask=water)
    W.kolom(np.full(H.shape, WATER_Y - 6.0), np.full(H.shape, Y0 - 1.0), b("steen"), mask=kade)
    W.H = H
    W.oever_nat = oever_nat


def oevergroen(W):
    """Riet, gras, waterlelies, steigertjes en het eilandje langs het kronkelende kanaal."""
    if not hasattr(W, "oever_nat"):
        return
    r = VB.rng_van(3, 9)
    idx = np.argwhere(W.oever_nat)
    for (i, j) in idx[::1]:
        if r.rand() > 0.42:
            continue
        x, z = W.xs[i], W.zs[j]
        y = int(W.H[i, j]) + 1
        v = r.rand()
        if v < 0.4:
            h = 1 + r.randint(3)
            for k in range(h):
                VB.zet(W, x, y + k, z, "minecraft:sugar_cane[age=0]")
        elif v < 0.8:
            VB.zet(W, x, y, z, r.choice(["minecraft:short_grass", "minecraft:fern", "minecraft:short_grass"]))
        else:
            VB.zet(W, x, y, z, "minecraft:tall_grass[half=lower]")
            VB.zet(W, x, y + 1, z, "minecraft:tall_grass[half=upper]")
    # waterlelies in de luwte
    for x in range(int(W.b[0]), int(W.b[3]), 3):
        zc, hw = float(kanaal_zc(x)), float(kanaal_hw(x))
        if recht(x) > 0.2 or r.rand() > 0.35:
            continue
        for zz in (zc - hw + 1.5, zc + hw - 1.5):
            VB.zet(W, x + r.randint(2), WATER_Y + 1, int(zz), "minecraft:lily_pad")
    # steigertjes
    for sx in STEIGERS:
        zc, hw = float(kanaal_zc(sx)), float(kanaal_hw(sx))
        for kant in (-1, 1):
            if (sx + kant) % 3:
                continue
            ze = zc + kant * hw
            for i in range(-1, 6):
                zz = int(ze - kant * i)
                VB.doos(W, sx, WATER_Y + 1, zz, sx + 1, WATER_Y + 1, zz, "hout_licht")
                if i % 3 == 0:
                    VB.zet(W, sx - 1, WATER_Y + 2, zz, "minecraft:spruce_fence")
                    VB.zet(W, sx + 2, WATER_Y + 2, zz, "minecraft:spruce_fence")
                    for yy in range(WATER_Y - 4, WATER_Y + 1):
                        VB.zet(W, sx - 1, yy, zz, "minecraft:spruce_log[axis=y]")
            VB.zet(W, sx + 2, WATER_Y + 3, int(ze - kant * 5), "lantaarn")
            W.wguh(sx + 0.5, WATER_Y + 2, ze - kant * 4 + 0.5, 0 if kant > 0 else 180, skin="guh_mint", sitting=True)
    # eilandje met boompje en bankje
    ex, er = EILAND
    ez = int(kanaal_zc(ex))
    if W.binnen(ex, Y0, ez, 12):
        VB.zet(W, ex, Y0 + 1, ez, "minecraft:cherry_log[axis=y]")
        for k in range(2, 6):
            VB.zet(W, ex, Y0 + k, ez, "minecraft:cherry_log[axis=y]")
        W.bol((ex + 0.5, Y0 + 7, ez + 0.5), 3.5, "minecraft:cherry_leaves[persistent=true,distance=1,waterlogged=false]", ry=2.5, keep=True)
        VB.zet(W, ex + 2, Y0 + 1, ez + 1, "lantaarn")
        VB.zet(W, ex - 2, Y0 + 1, ez, VB.trap("hout", "east"))


STEIGERS = [-210, -150, -40, 70, 140, 300, 380]


# ===================================================================================================== stad
def stadshuizen(W):
    """Dichte rijtjes: cellen van 24 x 20 met steegjes van 4 ertussen. Per cel twee rijen met wisselende diepte
    (binnenplaatsje ertussen), huizen van 5-11 breed; de koppen van een rij krijgen hoekdetails."""
    for gx in range(-A, A, 24):
        for gz in range(-A, A, 20):
            if not W.raakt(gx - 6, Y0, gz - 6, gx + 30, Y0 + 70, gz + 26):
                continue
            r = VB.rng_van(gx, gz, 11)
            xs = [gx + 2]
            while xs[-1] < gx + 20:
                xs.append(min(gx + 22, xs[-1] + int(r.choice([6, 7, 8, 9, 10, 11, 12]))))
            d0, d1 = int(r.choice([6, 7, 8])), int(r.choice([6, 7, 8]))
            for rij, (za, zb) in enumerate(((gz + 2, gz + 1 + d0), (gz + 18 - d1, gz + 17))):
                paren = list(zip(xs[:-1], xs[1:]))
                for i, (xa, xb) in enumerate(paren):
                    xb -= 1
                    if xb - xa < 4:
                        continue
                    pts = [(xa, za), (xb, za), (xa, zb), (xb, zb), ((xa + xb) / 2, (za + zb) / 2)]
                    if not all(vrij(px, pz) for (px, pz) in pts):
                        continue
                    rr = math.hypot((xa + xb) / 2, (za + zb) / 2)
                    h = int(41 - 0.115 * rr + r.randint(-6, 9))
                    if r.rand() < 0.08:
                        h += 16
                    h = max(9, h)
                    straat = ["n" if rij == 0 else "s"]
                    hoek = False
                    if i == 0:
                        straat.append("w")
                        hoek = True
                    if i == len(paren) - 1:
                        straat.append("o")
                        hoek = True
                    VH.huis(W, xa, za, xb, zb, Y0, h, seed=int(gx * 31 + gz * 7 + xa), straat=tuple(straat), hoek=hoek)
            # kabels, lampjes en af en toe een loopbruggetje over de steeg tussen deze en de volgende cel
            zs = gz + 18
            for k in range(2):
                x = gx + 4 + int(r.randint(0, 16))
                if not (vrij(x, zs - 1) and vrij(x, zs + 4)):
                    continue
                y = Y0 + 9 + int(r.randint(0, 9))
                VB.kabel(W, (x, y, zs - 1), (x + int(r.randint(-3, 4)), y, zs + 4), doorzak=1.2)
                VB.zet(W, x, y - 2, zs + 1, "lantaarn_h")
            if r.rand() < 0.15:
                x = gx + 6 + int(r.randint(0, 10))
                if vrij(x, zs) and vrij(x, zs + 3):
                    y = Y0 + 10 + int(r.randint(0, 6))
                    for zz in range(zs - 1, zs + 5):
                        VB.doos(W, x, y, zz, x + 1, y, zz, VB.plaat("hout", "top"))
                        VB.zet(W, x - 1, y + 1, zz, "minecraft:dark_oak_fence")
                        VB.zet(W, x + 2, y + 1, zz, "minecraft:dark_oak_fence")


def straten(W):
    """Lantaarns langs de lanen, buizen en loopbruggetjes over de steegjes."""
    for z in range(-A + 10, A - 8, 12):
        if abs(z) < PLEIN_R + 2:
            continue
        for s in (-1, 1):
            if W.binnen(s * 6, Y0, z, 4):
                VB.lantaarnpaal(W, s * 6, Y0, z)
    for x in range(-A + 10, A - 8, 12):
        if abs(x) < PLEIN_R + 2:
            continue
        for s in (-1, 1):
            if W.binnen(x, Y0, s * 6, 4):
                VB.lantaarnpaal(W, x, Y0, s * 6)
    # brede laan naar de Zuidpoort: dubbele lantaarns en vaandeltjes
    for z in range(70, A - 6, 10):
        for s in (-1, 1):
            VB.lantaarnpaal(W, s * 12, Y0, z, 5)


def plein(W):
    for i in range(16):
        t = i * 2 * math.pi / 16
        x, z = math.cos(t) * (PLEIN_R - 4), math.sin(t) * (PLEIN_R - 4)
        if W.binnen(x, Y0, z, 2) and not (abs(x) < 10 and z > 0):
            VB.lantaarnpaal(W, math.floor(x), Y0, math.floor(z), 5)
    W.cilinder(0, 0, PLEIN_R, Y0 - 1, Y0 - 1, b("glad"))
    W.cilinder(0, 0, PLEIN_R - 1, Y0 - 1, Y0 - 1, b("steen2"), hollow=2)


def tram(W, cabines=True):
    """Zweeftram: masten in de ringweg, kabel op Y0+46, hangende cabines."""
    ym = Y0 + 46
    n = 32
    pts = []
    for i in range(n):
        t = i * 2 * math.pi / n
        pts.append((round(math.cos(t) * TRAM_R), round(math.sin(t) * TRAM_R)))
    for i, (x, z) in enumerate(pts):
        if W.raakt(x - 4, Y0, z - 4, x + 4, ym + 4, z + 4):
            VB.mast(W, x, z, Y0, ym - Y0, 2, "x" if abs(z) > abs(x) else "z", k="koper2")
        x2, z2 = pts[(i + 1) % n]
        if W.raakt(min(x, x2) - 2, ym - 6, min(z, z2) - 2, max(x, x2) + 2, ym + 2, max(z, z2) + 2):
            VB.kabel(W, (x, ym + 0.5, z), (x2, ym + 0.5, z2), doorzak=2.0)
    if cabines:
        for t in (0.82, 2.3, 3.9, 5.2):
            x, z = math.cos(t) * TRAM_R, math.sin(t) * TRAM_R
            if W.raakt(x - 5, ym - 10, z - 5, x + 5, ym + 2, z + 5):
                VB.tramcabine(W, math.floor(x), ym - 1, math.floor(z), "z" if abs(x) > abs(z) else "x")
    # spoor naar het station
    W.label(TRAM_R * 0.707, ym + 4, TRAM_R * 0.707, "zweeftram over de daken")


def muur(W):
    """Stadsmuur (ronde fantasy): acht licht naar buiten bollende stukken langs de afgeschuinde rechthoek, met
    getrapte hoektorens, bastions, overdekte weergang, vaandels en erkertorentjes; over de binnenhaven een arcade;
    de Zuidpoort als monumentaal poortgebouw."""
    c = SCHUIN - A  # 105
    def havennat(X, Z):
        return (X >= HAVEN[0] - 1) & (X <= HAVEN[2] + 1) & (Z >= HAVEN[1] - 1) & (Z <= HAVEN[3] + 1)
    segs = [((-c, A), (-16, A), 2.0, None), ((16, A), (c, A), 2.0, None), ((c, A), (A, c), 4.0, None),
            ((A, c), (A, -c), 5.0, None), ((A, -c), (c, -A), 4.0, None), ((c, -A), (-c, -A), 5.0, None),
            ((-c, -A), (-A, -c), 4.0, None), ((-A, -c), (-A, c), 5.0, None), ((-A, c), (-c, A), 1.5, havennat)]
    for i, (p0, p1, bg, nat) in enumerate(segs):
        VM.muur_lijn(W, p0, p1, h=16, boog=bg, nat=nat, seed=i)
    stijlen = ["ui", "spits", "lantaarn", "ui", "spits", "ui", "lantaarn", "spits"]
    hoeken = [(c, A), (A, c), (A, -c), (c, -A), (-c, -A), (-A, -c), (-A, c), (-c, A)]
    for i, (x, z) in enumerate(hoeken):
        if (x, z) == (-c, A) or (x, z) == (-A, c):
            VM.toren(W, x, z, h=30, r=5.5, stijl=stijlen[i], seed=i)
        else:
            VM.toren(W, x, z, h=28 + (i % 3) * 3, r=5.5, stijl=stijlen[i], seed=i)
    # bastions en middentorens op het gebogen tracé
    def op(p0, p1, bg, t, uit=0.0):
        p0, p1 = np.array(p0, float), np.array(p1, float)
        d = p1 - p0
        L = float(np.hypot(*d))
        nx, nz = d[1] / L, -d[0] / L
        m = (p0 + p1) / 2
        if nx * m[0] + nz * m[1] < 0:
            nx, nz = -nx, -nz
        bw = bg * math.sin(math.pi * t) + uit
        return p0[0] + d[0] * t + nx * bw, p0[1] + d[1] * t + nz * bw
    for i, (p0, p1, bg, nat) in enumerate(segs):
        if nat is not None:
            continue
        L = math.hypot(p1[0] - p0[0], p1[1] - p0[1])
        if L > 200:
            x, z = op(p0, p1, bg, 0.5, 1.0)
            VM.toren(W, x, z, h=24, r=4.5, stijl="spits", seed=20 + i)
            for t in (0.24, 0.76):
                x, z = op(p0, p1, bg, t, 4.0)
                VM.bastion(W, x, z, seed=i * 3 + int(t * 10))
        elif L > 120:
            x, z = op(p0, p1, bg, 0.5, 4.0)
            VM.bastion(W, x, z, seed=i * 3)
        else:
            x, z = op(p0, p1, bg, 0.62 if p0[0] < 0 else 0.38, 4.0)
            VM.bastion(W, x, z, h=17, r=6.0, seed=i)
    VM.zuidpoort(W, 0, A)


def haven(W):
    x1, z1, x2, z2 = HAVEN
    if not W.raakt(x1 - 20, Y0, z1 - 20, x2 + 20, Y0 + 50, z2 + 20):
        return
    VB.kraan(W, x1 + 6, z1 - 4, Y0, 28, 14, (0, 1))
    VB.kraan(W, x2 - 6, z1 - 4, Y0, 24, 12, (0, 1))
    VB.kraan(W, x2 + 4, (z1 + z2) // 2, Y0, 26, 14, (-1, 0))
    VB.raderboot(W, x1 + 10, z1 + 18, WATER_Y, 18, "x", seed=1)
    VB.raderboot(W, x1 + 30, z1 + 36, WATER_Y, 14, "x", seed=2)
    for x in range(x1, x2 + 1, 8):
        VB.lantaarnpaal(W, x, Y0, z1 - 2)
    W.label((x1 + x2) / 2, Y0 + 34, (z1 + z2) / 2, "Havenwijk (binnenhaven)")


def kanaal_dingen(W):
    VB.sluis(W, SLUIS[0], SLUIS[1], KANAAL_Z[0] + 1, KANAAL_Z[1] - 1, WATER_Y)
    VB.raderboot(W, SLUIS[0] + 8, (KANAAL_Z[0] + KANAAL_Z[1]) // 2 - 2, WATER_Y, 14, "x", seed=5)
    VB.raderboot(W, -50, int(kanaal_zc(-50)) - 5, WATER_Y, 16, "x", seed=6)
    VB.raderboot(W, -200, int(kanaal_zc(-200)) + 1, WATER_Y, 12, "x", seed=7)
    VB.raderboot(W, 150, int(kanaal_zc(150)) - 2, WATER_Y, 14, "x", seed=8)
    VM.ophaalbrug(W, 0, KANAAL_Z[0] - 1, KANAAL_Z[1] + 1, WATER_Y)
    # de weg naar het zuiden (Zijdeland)
    for z in range(KANAAL_Z[1] + 16, 460):
        if W.binnen(0, Y0, z, 6):
            y = W.boven(0, z) if W.boven(0, z) else Y0
            VB.doos(W, -3, y - 1, z, 3, y - 1, z, "minecraft:dirt_path")
    W.label(-140, Y0 + 8, 300, "naar het Zijdeland (zuidwest)")
    W.label(0, Y0 + 4, 250, "het kanaal (rivier van Saffraanpoort)")


def steegje(W):
    """Het pijpensteegje: steeg van 4 breed (x 30..33) van z 150 naar 202, hoge huizen links en rechts, buizen,
    kabels en wasgoed boven je hoofd, trapjes, een loopbruggetje en een dakterras met tuintje en duivenhok."""
    x1, z1, x2, z2 = STEEG
    if not W.raakt(x1 - 2, Y0, z1 - 2, x2 + 2, Y0 + 50, z2 + 2):
        return
    r = VB.rng_van(5, 5)
    z1, z2 = 150, 203
    sa, sb = 30, 34
    links = [(150, 159, 22), (160, 167, 26), (168, 176, 19), (177, 186, 24), (187, 194, 17), (195, 203, 11)]
    rechts = [(150, 157, 25), (158, 166, 20), (167, 175, 28), (176, 183, 21), (184, 193, 26), (194, 203, 18)]
    for (za, zb, h) in links:
        VH.huis(W, x1, za, sa - 1, zb, Y0, h, seed=za, terras=(za in (168, 195)), pijpen=True, schoorsteen=True, straat=("o",))
    for (za, zb, h) in rechts:
        VH.huis(W, sb + 1, za, x2, zb, Y0, h, seed=za + 1, terras=(za == 158), pijpen=True, schoorsteen=True, straat=("w",))
    # winkelpuien en deurtjes langs de steeg
    for (za, zb, h) in links:
        VB.doos(W, sa - 1, Y0, za + 2, sa - 1, Y0 + 2, za + 3, "hout")
        VB.zet(W, sa, Y0 + 2, (za + zb) // 2, "lantaarn_h")
    for (za, zb, h) in rechts:
        VB.doos(W, sb + 1, Y0, za + 3, sb + 1, Y0 + 2, za + 4, "hout")
        VB.zet(W, sb + 1, Y0 + 1, za + 6, "glas")
    # buizen langs beide gevels en dwars over de steeg
    VB.pijp(W, [(sa, Y0 + 5, z1), (sa, Y0 + 5, z2)], k="koper1", elke=6)
    VB.pijp(W, [(sb, Y0 + 9, z1), (sb, Y0 + 9, z2)], k="koper2", elke=8)
    VB.pijp(W, [(sa, Y0 + 12, z1), (sa, Y0 + 12, z2)], k="koper", elke=5)
    for zz in range(z1 + 4, z2, 9):
        yy = Y0 + 7 + (zz % 3) * 2
        VB.pijp(W, [(sa, yy, zz), (sb, yy, zz)], k="koper1", elke=3)
        VB.zet(W, (sa + sb) // 2, yy - 1, zz, "lantaarn_h")
    for zz in range(z1 + 2, z2, 13):
        VB.pijp(W, [(sa, Y0 + 15, zz), (sa, Y0 + 17, zz), (sb, Y0 + 17, zz)], k="koper2", elke=4)
    # drukmeters (benaderd: koperen lamp met messing rand) en kleppen
    for zz in range(z1 + 3, z2, 7):
        VB.zet(W, sa, Y0 + 6, zz, "lamp")
        VB.zet(W, sb, Y0 + 10, zz + 3, "messing")
    # wasgoed: kettingen met luikjes als lakens
    for (zz, yy) in ((z1 + 9, Y0 + 14), (z1 + 22, Y0 + 11), (z1 + 37, Y0 + 15), (z1 + 48, Y0 + 12)):
        for x in range(sa, sb + 1):
            VB.zet(W, x, yy, zz, VB.ketting("x"))
        for i, x in enumerate(range(sa, sb + 1)):
            kl = ["birch", "cherry", "pale_oak", "mangrove"][(i + zz) % 4]
            if (i + zz) % 3:
                VB.zet(W, x, yy - 1, zz, f"minecraft:{kl}_trapdoor[facing=south,half=top,open=true,powered=false,waterlogged=false]")
    # trapje + loopbruggetje tussen de daken (links 168 terras, rechts 158 terras)
    yb = Y0 + 19
    for x in range(sa, sb + 1):
        VB.zet(W, x, yb, 170, VB.plaat("hout", "top"))
        VB.zet(W, x, yb + 1, 169, "minecraft:dark_oak_fence")
        VB.zet(W, x, yb + 1, 171, "minecraft:dark_oak_fence")
    for i in range(6):
        VB.zet(W, sb + 1 + 0, Y0 + 1 + i * 3, 196 - i, VB.trap("hout", "north"))
    # kabels over de steeg (vadskabels met lampjes)
    for zz in (z1 + 15, z1 + 30, z1 + 44):
        VB.kabel(W, (sa - 1, Y0 + 18, zz), (sb + 1, Y0 + 18, zz + 2), doorzak=2.5)
    # guhs in de steeg
    for (x, zz, yaw, s) in ((31.5, 196.5, 180, "guh"), (32.5, 183.5, 0, "guh_mint"), (30.6, 170.5, 160, "guh_wolk"),
                            (32.4, 160.5, 200, "guh_golden"), (31.2, 190.0, 20, "guh_snow")):
        W.wguh(x, Y0, zz, yaw, skin=s)
    VB.stoom(W, 31, Y0 + 3, 178, n=6, h=4, dik=0.8)
    # pleintje aan het begin van de steeg (camera) en aan het eind (zicht op de Centrale)
    VB.doos(W, x1 - 4, Y0, 205, x2 + 4, Y0 + 40, 222, "minecraft:air")
    VB.lantaarnpaal(W, sa - 2, Y0, 206)
    VB.lantaarnpaal(W, sb + 2, Y0, 206)
    VB.doos(W, x1, Y0, 137, x2, Y0 + 40, 149, "minecraft:air")
    for x in (sa - 3, sb + 3):
        VB.lantaarnpaal(W, x, Y0, 146)
    W.label(31.5, Y0 + 24, 176, "pijpensteegje")


def bouw(W, delen=("land", "stad", "plat")):
    if "land" in delen:
        bouw_land(W)
    if "stad" in delen:
        plein(W)
        stadshuizen(W)
        straten(W)
        steegje(W)
        VB.centrale(W, 0, 0)
        VB.wijstoren(W, *WIJSTOREN)
        VB.station(W, *STATION)
        VB.markt(W, *MARKT)
        VB.klokkentoren(W, *KLOKTOREN)
        VB.gieterij(W, *GIETERIJ)
        VB.academie(W, *ACADEMIE)
        tram(W)
        haven(W)
        muur(W)
        kanaal_dingen(W)
        VT.stad(W)
        VS.bouw(W)
        oevergroen(W)
        VL.zijdeland_rand(W)
    if "plat" in delen:
        for (x, z) in MOLENS:
            VB.windmolen(W, x, z, Y0)
        for (x, z) in SCHUREN:
            VB.schuur(W, x, z, Y0)
        VT.platteland(W)
