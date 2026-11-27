"""[zone 7 kaart] copy of renders-vadswatt/_bron/outlines/stadlayout.py (the approved organic city plan); changes marked.
Gedeelde stadsindeling voor de outlines (zonekaart, stadsplan, vadsnet).
Posities van landmarks komen uit de generator (vwereld/vtech/vplat/vsilhouet); het organische muurtracé,
de straten, pleinen en huizen zijn voorstellen die zo dicht mogelijk bij de renders blijven.
"""
import math
import numpy as np
from PIL import Image, ImageDraw
from matplotlib.path import Path
from scipy.spatial import cKDTree
import ostijl as O
import vwereld as VW
import vtech as VT
import vplat as VPL
import vsilhouet as VS

PLEIN_R = VW.PLEIN_R          # 62
RING = VW.RING                # (126, 136)
TRAM_R = VW.TRAM_R            # 131


# ============================================================================================ muur
def _zuidrand(x):
    return float(VW.kanaal_zc(np.array(x, float)) - VW.kanaal_hw(np.array(x, float)))


def _westrand(z):
    return float(VW.kanaal_xc(np.array(z, float)) + VW.kanaal_hwx(np.array(z, float)))


def muur_cp():
    cp = []
    # zuidkant: kademuur die het kanaal volgt (8-9 blokken van het water)
    for x in (188, 150, 110, 70, 34, 0, -34, -70, -110, -146):
        cp.append((x, min(229.0, _zuidrand(x) - 9)))
    # zuidwesthoek om de binnenhaven heen
    cp += [(-176, min(236.0, _zuidrand(-176) - 8)), (-204, 222), (-222, 190)]
    # westkant: kademuur langs het westkanaal
    for z in (150, 110, 70, 30, -10, -50, -90):
        cp.append((max(-229.0, min(-220.0, _westrand(z) + 9)), z))
    # noordwest, noord, noordoost, oost: vrij, volgt de heuvelvoet met bastions
    cp += [(-214, -140), (-194, -180), (-156, -216), (-110, -238), (-56, -251), (0, -257), (56, -252), (112, -240),
           (166, -214), (205, -178), (229, -138), (241, -100), (249, -50), (251, 0), (247, 50), (237, 100),
           (216, 150)]
    return cp


_MUUR = None


def muur():
    """Gesloten, gladde muurlijn (n x 2)."""
    global _MUUR
    if _MUUR is None:
        _MUUR = O.glad(muur_cp(), n=900, gesloten=True, s=40)
    return _MUUR


def op_muur(x, z):
    m = muur()
    i = int(np.argmin(np.hypot(m[:, 0] - x, m[:, 1] - z)))
    p = m[i]
    t = m[(i + 3) % len(m)] - m[(i - 3) % len(m)]
    t = t / (np.hypot(*t) + 1e-9)
    n = np.array([t[1], -t[0]])
    # buiten = weg van het midden
    if np.dot(n, p) < 0:
        n = -n
    return p, t, n, i


TORENS = [((104, 229), "ui", "Kanaaltoren"), ((222, 125), "spits", "Zuidoosttoren"), ((240, -104), "lantaarn", "Hoevetoren"),
          ((110, -240), "ui", "Academietoren"), ((-110, -238), "spits", "Mijntoren"), ((-219, -120), "ui", "Gieterstoren"),
          ((-226, 100), "lantaarn", "Kadetoren"), ((-105, 230), "spits", "Sluistoren")]
BASTIONS = [((52, 230), "Vaandelbastion"), ((166, 205), "Eilandbastion"), ((250, -50), "Oostbastion"), ((166, -214), "Spoelbastion"),
            ((-56, -251), "Ertsbastion"), ((-194, -180), "Molenbastion"), ((-228, 30), "Westbastion"), ((-204, 222), "Havenbastion")]
POORTEN = [((0, 229), "De Zuidpoort", "groot"), ((0, -257), "Mijnpoort", "klein"), ((251, 0), "Oostpoort", "middel"),
           ((229, -138), "Hoevepoort", "klein"), ((-176, 233), "Waterpoort (haven)", "water"), ((-224, -30), "Kadepoortje", "klein")]


def muur_features():
    out = {"torens": [], "bastions": [], "poorten": []}
    for (p, st, nm) in TORENS:
        q, t, n, i = op_muur(*p)
        out["torens"].append((q, n, st, nm))
    for (p, nm) in BASTIONS:
        q, t, n, i = op_muur(*p)
        out["bastions"].append((q + n * 4, n, nm))
    for (p, nm, soort) in POORTEN:
        q, t, n, i = op_muur(*p)
        out["poorten"].append((q, t, n, nm, soort))
    return out


_PAD = None
_KD = None


def binnen(x, z, marge=0.0):
    """Ligt (x, z) binnen de muur, met marge blokken afstand tot de muur?"""
    global _PAD, _KD
    if _PAD is None:
        _PAD = Path(muur())
        _KD = cKDTree(muur())
    pts = np.c_[np.atleast_1d(x), np.atleast_1d(z)]
    ins = _PAD.contains_points(pts)
    if marge:
        d, _ = _KD.query(pts)
        ins &= d >= marge
    return ins


def afstand_muur(x, z):
    binnen(0, 0)
    d, _ = _KD.query(np.c_[np.atleast_1d(x), np.atleast_1d(z)])
    return d


# ============================================================================================ wijken
WIJKEN = ["Ambachtswijk", "Uitvinderswijk", "Stationswijk", "Havenwijk", "Hoedenkwartier", "Marktkwartier"]


def wijk_van(X, Z):
    """Wijk-index per punt (-1 = buiten / plein / ringweg)."""
    r = np.hypot(X, Z)
    a = (np.degrees(np.arctan2(Z, X)) + 360) % 360
    a = a + 7 * np.sin(r / 21.0 + 1.3) + 4 * np.sin(r / 9.0)
    rb = RING[0] + 5 * np.sin(np.radians(a) * 5 + 0.7)
    out = np.full(X.shape, -1)
    inner = (r >= PLEIN_R + 2) & (r < rb)
    noord = (a % 360 > 180)
    out = np.where(inner & noord, 4, out)
    out = np.where(inner & ~noord, 5, out)
    buiten = r >= RING[1] + 2
    aa = a % 360
    out = np.where(buiten & (aa >= 270), 1, out)
    out = np.where(buiten & (aa < 90), 2, out)
    out = np.where(buiten & (aa >= 90) & (aa < 180), 3, out)
    out = np.where(buiten & (aa >= 180) & (aa < 270), 0, out)
    ins = binnen(X.ravel(), Z.ravel()).reshape(X.shape)
    out = np.where(ins, out, -1)
    return out


WIJK_LABEL = {"Ambachtswijk": (-150, -60), "Uitvinderswijk": (175, -110), "Stationswijk": (165, 120),
              "Havenwijk": (-120, 172), "Hoedenkwartier": (-40, -100), "Marktkwartier": (-75, 50)}


# ============================================================================================ landmarks (posities uit de generator)
CENTRALE = (0, 0)
WIJSTOREN = VW.WIJSTOREN               # (-92, -70)
STATION = VW.STATION                   # x1 z1 x2 z2
MARKT = VW.MARKT
KLOKTOREN = VW.KLOKTOREN               # automatenparade
GIETERIJ = VW.GIETERIJ
ACADEMIE = VW.ACADEMIE
HAVEN = VW.HAVEN
STEEG = VW.STEEG
SLUIS = VW.SLUIS
SPIRAAL = VT.SPIRAAL
HOOGKAS = VT.HOOGKAS
MEERMAST = VT.MEERMAST
FONTEIN = (-38, 42)
ORGEL = (-9, 98)
ONDERSTATION_ZUID = (-22, 190)
TWEELING = ((-165, -22), (-165, 64))
STADSTORENS = VS.STADSTORENS
STADHUIS = (52, -96)          # bedacht: Burgemeester Hoogehoed
BUISPOST = (78, 168)          # bedacht: De Laatste Buispost
BAKKERIJ = (-72, 150)         # bedacht: automatische koekjesbakkerij
ERTSSTATION = (-24, -222)     # bedacht: eindpunt mijnspoor binnen de muur

TRAMHALTES = [(45, "Raderstation"), (100, "Markthalte"), (160, "Havenhalte"), (220, "Wijstorenhalte"),
              (280, "Passagehalte"), (340, "Spiraalhalte")]


def boog_pts(cx, cz, r1, r2, a0, a1, n=60):
    return O.boogvlak(cx, cz, r1, r2, a0, a1, n)


def _rond(pts, r=3.0):
    from shapely.geometry import Polygon as _SP
    g = _SP(pts).buffer(-r).buffer(r, quad_segs=8)
    return np.asarray(g.exterior.coords)


def station_vorm():
    """Voorstel: het Raderstation buigt mee met de tramring (zelfde plek en oppervlak als de render)."""
    return _rond(boog_pts(0, 0, 120, 146, 31, 58), 4)


GIETERIJ_C = (-148, -178)   # middelpunt van de gebogen gieterijhal (hoefijzer om het gietersplein)
ACADEMIE_C = (152, -162)


def gieterij_vorm():
    """Gebogen hal (hoefijzer) om een eigen gietershof, oppervlak ~ de 52 x 28 uit de render."""
    return _rond(boog_pts(GIETERIJ_C[0], GIETERIJ_C[1], 26, 50, 20, 120, 60), 4)


def academie_vorm():
    """Halve maan rond de proeftuin, open naar het noordoosten (naar het proefveld)."""
    return _rond(boog_pts(ACADEMIE_C[0], ACADEMIE_C[1], 22, 48, 95, 215, 60), 4)


def haven_vorm():
    return O.blob(-164, 178, 38, n=10, var=0.12, seed=5, rz=27)


def markt_vorm():
    cx, cz = (MARKT[0] + MARKT[2]) / 2, (MARKT[1] + MARKT[3]) / 2
    t = np.linspace(0, 2 * math.pi, 120)
    # 'stadion'-ellips: lange zijden licht bol, kopse kanten rond
    rx, rz = 25, 20
    return np.c_[cx + np.sign(np.cos(t)) * np.abs(np.cos(t)) ** 0.7 * rx, cz + np.sign(np.sin(t)) * np.abs(np.sin(t)) ** 0.85 * rz]


def landmark_occupancy():
    """Polygonen/cirkels die huizen en straten niet mogen raken (voor de huizenplaatsing)."""
    poly = [station_vorm(), gieterij_vorm(), academie_vorm(), haven_vorm(), markt_vorm()]
    circ = [(0, 0, PLEIN_R + 1), (WIJSTOREN[0], WIJSTOREN[1], 21), (KLOKTOREN[0], KLOKTOREN[1], 15),   # [zone 7 kaart] Wijstoren 31 + talud, geiser square (SPIRAAL[0], SPIRAAL[1], 18),
            (HOOGKAS[0], HOOGKAS[1], 14), (MEERMAST[0] + 14, MEERMAST[1], 18), (ONDERSTATION_ZUID[0], ONDERSTATION_ZUID[1], 14),
            (STADHUIS[0], STADHUIS[1], 14), (BUISPOST[0], BUISPOST[1], 11), (BAKKERIJ[0], BAKKERIJ[1], 12),
            (ERTSSTATION[0], ERTSSTATION[1], 10)]
    circ += [(-206, 150, 13), (93, 93, 9), (120, -147, 10)]   # [zone 7 kaart] Vadsschroef reservoir, Radertoren, Academie rotonde
    for (x, z) in TWEELING:
        circ.append((x, z, 12))
    for (x, z, s) in STADSTORENS:
        circ.append((x, z, 13 if s != "luchthaven" else 18))
    poly.append(np.array([(-9, -126), (9, -126), (9, -68), (-9, -68)]))   # Glazen Passage
    poly.append(np.array([(-170, -15), (-160, -15), (-160, 57), (-170, 57)]))  # skybrug-voet (vrijhouden)
    return poly, circ


# ============================================================================================ straten
class Straat:
    def __init__(self, pts, w, soort="straat", naam=None):
        self.pts = np.asarray(pts, float)
        self.w = w
        self.soort = soort
        self.naam = naam


def _knip(pts, marge=7.0, rmin=None):
    """Knip een lijn op in stukken die binnen de muur (met marge) en buiten het plein liggen."""
    pts = np.asarray(pts, float)
    ok = binnen(pts[:, 0], pts[:, 1], marge)
    if rmin is not None:
        ok &= np.hypot(pts[:, 0], pts[:, 1]) >= rmin
    stukken, cur = [], []
    for p, k in zip(pts, ok):
        if k:
            cur.append(p)
        else:
            if len(cur) > 3:
                stukken.append(np.array(cur))
            cur = []
    if len(cur) > 3:
        stukken.append(np.array(cur))
    return stukken


def radiaal(a0, r0, r1, amp=6.0, seed=0, n=80):
    rng = np.random.RandomState(seed)
    ph, f = rng.rand() * 6.28, 0.6 + rng.rand() * 0.8
    r = np.linspace(r0, r1, n)
    da = amp * np.sin(r / 28.0 * f + ph) / np.maximum(r, 30) * 57.3 * 0.5
    a = np.radians(a0 + da)
    return np.c_[np.cos(a) * r, np.sin(a) * r]


def ringstraat(r0, a0, a1, amp=4.0, seed=0, n=None):
    rng = np.random.RandomState(seed)
    ph, k = rng.rand() * 6.28, rng.choice([3, 4, 5, 6])
    n = n or int(abs(a1 - a0) * 1.2) + 4
    a = np.radians(np.linspace(a0, a1, n))
    r = r0 + amp * np.sin(a * k + ph) + amp * 0.4 * np.sin(a * 11 + ph * 2)
    return np.c_[np.cos(a) * r, np.sin(a) * r]


_STRATEN = None


def straten():
    global _STRATEN
    if _STRATEN is not None:
        return _STRATEN
    S = []
    # hoofdlanen
    S.append(Straat([(0, PLEIN_R), (0, 229)], 28, "laan", "Zuidlaan"))
    S.append(Straat(O.glad([(0, -62), (0, -96), (0, -124), (5, -150), (10, -182), (5, -218), (0, -258)], 200, False), 10, "laan", "Noordlaan"))
    S.append(Straat(O.glad([(62, 0), (100, 5), (140, -4), (182, 7), (218, 2), (252, 0)], 200, False), 10, "laan", "Oostlaan"))
    S.append(Straat(O.glad([(-62, 0), (-100, -5), (-140, 6), (-182, -4), (-210, -16), (-226, -30)], 200, False), 10, "laan", "Westlaan"))
    S.append(Straat(O.glad([(97, -97), (128, -112), (160, -116), (196, -124), (230, -138)], 200, False), 7, "straat", "Hoeveweg"))
    # ringweg (onder de zweeftram)
    S.append(Straat(ringstraat((RING[0] + RING[1]) / 2, 0, 360, 1.0, 1, 400), RING[1] - RING[0], "ring", "Raderring"))
    # binnen- en buitensingel
    for (r, a0, a1, w, nm, sd) in ((96, -170, 185, 5, "Hoedensingel", 2), (178, 0, 360, 6, "Koperen Singel", 3)):
        for st in _knip(ringstraat(r, a0, a1, 5.0, sd), 9):
            S.append(Straat(st, w, "singel", nm))
    # walstraat langs de binnenkant van de muur
    m = muur()
    c = m.mean(axis=0)
    wal = []
    for p in m[::3]:
        v = p - c
        d = np.hypot(*v)
        wal.append(p - v / d * 13)
    for st in _knip(np.array(wal), 8):
        S.append(Straat(st, 5, "straat", "Walstraat"))
    # radialen buiten de ring
    rng = np.random.RandomState(11)
    for i, a in enumerate(np.arange(7.5, 360, 15)):
        if min(abs((a - q + 180) % 360 - 180) for q in (0, 90, 180, 270)) < 6:
            continue
        r0 = RING[1] if i % 3 else 140
        for st in _knip(radiaal(a + rng.uniform(-3, 3), r0, 262, 9, seed=i), 8):
            S.append(Straat(st, 5 if i % 2 else 4, "straat"))
    # radialen binnen de ring
    for i, a in enumerate(np.arange(15, 360, 30)):
        for st in _knip(radiaal(a + rng.uniform(-4, 4), PLEIN_R, RING[0], 6, seed=50 + i), 4, rmin=PLEIN_R - 1):
            S.append(Straat(st, 4, "straat"))
    # steegjes: korte kronkelende bogen tussen de radialen
    for i, a in enumerate(np.arange(0, 360, 15)):
        for k in range(2):
            r = rng.uniform(142, 222) if k == 0 else rng.uniform(186, 230)
            st = ringstraat(r, a + 7.5 + rng.uniform(-2, 2), a + 22.5 + rng.uniform(-2, 2), 3.5, seed=100 + i * 3 + k, n=40)
            for s_ in _knip(st, 9, rmin=RING[1] + 3):
                S.append(Straat(s_, 3, "steeg"))
    for i, a in enumerate(np.arange(0, 360, 30)):
        r = rng.uniform(72, 118)
        st = ringstraat(r, a + 15 + rng.uniform(-3, 3), a + 45 + rng.uniform(-3, 3), 3, seed=300 + i, n=40)
        for s_ in _knip(st, 6, rmin=PLEIN_R + 4):
            if np.all(np.hypot(s_[:, 0], s_[:, 1]) < RING[0] - 2):
                S.append(Straat(s_, 3, "steeg"))
    # het pijpensteegje uit de render
    S.append(Straat(O.wiebel([(32, 136), (32, 150), (32, 175), (32, 203), (31, 222)], 1.2, seed=4), 4, "steeg", "Pijpensteeg"))
    _STRATEN = S
    return S


PLEINEN = [((-90, -116), 10, "Gietersplein"), ((90, -128), 9, "Spoelplein"), ((-150, 128), 11, "Kraanplein"),
           ((78, 150), 9, "Buispostplein"), ((40, -78), 9, "Hoedenplein"), ((0, 206), 15, "Poortplein"),
           ((-70, 92), 12, "Klokplein"), ((160, -40), 22, "Spiraalplein"), ((45, -172), 14, "Bloemenhof"),
           ((185, 88), 14, "Dokplein"), ((-165, 20), 10, "Tweelinghof"), ((-24, -222), 9, "Ertsplein")]


def _h(t):
    return sum(ord(c) * (i + 1) for i, c in enumerate(t)) % 97


def plein_vorm(p, r, seed):
    return O.blob(p[0], p[1], r, n=8, var=0.28, seed=seed)


# ============================================================================================ bezettingsraster + huizen
G0X, G0Z, GS = -270, -275, 2   # raster: 2 cellen per blok


def _g(x, z):
    return ((np.asarray(x) - G0X) * GS, (np.asarray(z) - G0Z) * GS)


def bezetting():
    W, H = 540 * GS, 540 * GS
    img = Image.new("L", (W, H), 255)
    d = ImageDraw.Draw(img)
    # binnen de muur vrij (0), marge 6 blokken langs de muur bezet
    m = muur()
    d.polygon([tuple(map(float, _g(x, z))) for x, z in m], fill=0)
    for p in m[::2]:
        gx, gz = _g(*p)
        rr = 7 * GS
        d.ellipse([gx - rr, gz - rr, gx + rr, gz + rr], fill=255)
    for s in straten():
        pts = [tuple(map(float, _g(x, z))) for x, z in s.pts]
        d.line(pts, fill=200, width=max(1, int(round((s.w + 1.2) * GS))), joint="curve")
        for q in (pts[0], pts[-1]):
            rr = (s.w + 1.2) * GS / 2
            d.ellipse([q[0] - rr, q[1] - rr, q[0] + rr, q[1] + rr], fill=200)
    for (p, r, nm) in PLEINEN:
        d.polygon([tuple(map(float, _g(x, z))) for x, z in plein_vorm(p, r, _h(nm))], fill=200)
    poly, circ = landmark_occupancy()
    for pg in poly:
        d.polygon([tuple(map(float, _g(x, z))) for x, z in pg], fill=150)
        for p in pg[::3]:
            gx, gz = _g(*p)
            d.ellipse([gx - 3 * GS, gz - 3 * GS, gx + 3 * GS, gz + 3 * GS], fill=150)
    for (x, z, r) in circ:
        gx, gz = _g(x, z)
        d.ellipse([gx - r * GS, gz - r * GS, gx + r * GS, gz + r * GS], fill=150)
    return np.array(img)


DAKKLEUREN = ["#7fae9c", "#6f9f8d", "#b0674c", "#9c5a44", "#c08a5a", "#a77b5e", "#8db3a3", "#b8735a", "#94a088"]


def huizen(seed=1, rijen=(0, 1, 2)):
    """Plaats huizen langs de straten: de voorgevel volgt de bocht van de straat, rijen sluiten aan,
    achter de eerste rij een tweede/derde rij met binnenplaatsjes ertussen."""
    occ = bezetting().copy()
    img = Image.fromarray(occ)
    drw = ImageDraw.Draw(img)
    rng = np.random.RandomState(seed)
    out = []

    def vrij(front, back):
        for v in np.linspace(0, 1, 5):
            for pf, pb in zip(front, back):
                p = pf + (pb - pf) * v
                gx, gz = _g(*p)
                gx, gz = int(gx), int(gz)
                if gx < 0 or gz < 0 or gx >= occ.shape[1] or gz >= occ.shape[0] or occ[gz, gx] != 0:
                    return False
        return True

    def markeer(poly):
        pts = [tuple(map(float, _g(*p))) for p in poly]
        drw.polygon(pts, fill=100)
        xs = [q[0] for q in pts]
        zs = [q[1] for q in pts]
        x0, x1 = max(int(min(xs)) - 1, 0), min(int(max(xs)) + 2, occ.shape[1])
        z0, z1 = max(int(min(zs)) - 1, 0), min(int(max(zs)) + 2, occ.shape[0])
        occ[z0:z1, x0:x1] = np.asarray(img.crop((x0, z0, x1, z1)))

    lijst = sorted(straten(), key=lambda s: {"laan": 0, "ring": 1, "singel": 2, "straat": 3, "steeg": 4}[s.soort])
    for rij in rijen:
        for s in lijst:
            p = s.pts
            d = np.hypot(*np.diff(p, axis=0).T)
            cum = np.concatenate([[0], np.cumsum(d)])
            L = cum[-1]
            for kant in (1, -1):
                t = rng.uniform(0, 2)
                while t < L - 3:
                    geplaatst = False
                    for poging in range(3):
                        bw = float(rng.choice([5, 6, 6, 7, 8, 9, 10, 12])) if poging == 0 else (5.0 if poging == 1 else 4.0)
                        diep = float(rng.choice([6, 7, 7, 8, 9])) if poging == 0 else 5.0
                        t1 = min(t + bw, L)
                        if t1 - t < 3.5:
                            break
                        ts = np.linspace(t, t1, 4)
                        P = np.c_[np.interp(ts, cum, p[:, 0]), np.interp(ts, cum, p[:, 1])]
                        tg = np.gradient(P, axis=0)
                        tg /= (np.hypot(tg[:, 0], tg[:, 1])[:, None] + 1e-9)
                        n = np.c_[-tg[:, 1], tg[:, 0]] * kant
                        o0 = s.w / 2 + 0.7 + (0 if rij == 0 else (rij * 8.5 + rng.uniform(2.5, 5)))
                        front = P + n * o0
                        back = P + n * (o0 + diep)
                        tsc = np.linspace(t + 0.7, t1 - 0.7, 4)
                        Pc = np.c_[np.interp(tsc, cum, p[:, 0]), np.interp(tsc, cum, p[:, 1])]
                        if vrij(Pc + n * (o0 + 0.5), Pc + n * (o0 + diep - 0.5)):
                            poly = np.vstack([front, back[::-1]])
                            markeer(poly)
                            extra = None
                            r_ = rng.rand()
                            m_, tm, nm_ = P[1:3].mean(0), tg[1:3].mean(0), n[1:3].mean(0)
                            if r_ < 0.2 and rij == 0:
                                extra = ("erker", [m_ + tm * -1.5 + nm_ * (o0 - 1.2), m_ + tm * 1.5 + nm_ * (o0 - 1.2),
                                                   m_ + tm * 1.5 + nm_ * o0, m_ + tm * -1.5 + nm_ * o0])
                            elif r_ < 0.29:
                                extra = ("torentje", front[0] if rng.rand() < 0.5 else front[-1], 1.6 + rng.rand() * 0.8)
                            elif r_ < 0.4:
                                extra = ("terras", poly)
                            out.append((poly, DAKKLEUREN[rng.randint(len(DAKKLEUREN))], extra, s.w, rij))   # [zone 7 kaart] + street width, row
                            t = t1 + (0.0 if rng.rand() < 0.85 else 1.0)
                            geplaatst = True
                            break
                    if not geplaatst:
                        t += 1.5
    return out


# ============================================================================================ tekenen
def lw_blok(ax, blokken):
    """Lijndikte (pt) die overeenkomt met een breedte in blokken."""
    fig = ax.figure
    bb = ax.get_window_extent()
    x1, x2 = ax.get_xlim()
    px_per_blok = bb.width / abs(x2 - x1)
    return blokken * px_per_blok * 72.0 / fig.dpi


def teken_kanaal(ax, x1=-330, x2=650, z1=-650, z2=340, res=1.0, kl=O.WATER, rand=O.WATER_D, zo=3):
    xs = np.arange(x1, x2, res)
    zs = np.arange(z1, z2, res)
    X, Z = np.meshgrid(xs, zs)
    water, zijde, d, eiland = VW.water_masker(X, Z)
    hv = Path(haven_vorm())
    hav = hv.contains_points(np.c_[X.ravel(), Z.ravel()]).reshape(X.shape)
    gat = (X >= VW.HAVENGAT[0]) & (X <= VW.HAVENGAT[1]) & (Z >= 190) & (Z <= VW.kanaal_zc(X))
    w = water | hav | gat
    ax.contourf(X, Z, w.astype(float), levels=[0.5, 1.5], colors=[kl], zorder=zo)
    ax.contour(X, Z, w.astype(float), levels=[0.5], colors=[rand], linewidths=0.9, zorder=zo + 0.1)
    return w, eiland


def teken_wijken(ax, alpha=0.22, zo=2.2, res=2.0):
    xs = np.arange(-260, 262, res)
    zs = np.arange(-270, 245, res)
    X, Z = np.meshgrid(xs, zs)
    wk = wijk_van(X, Z)
    rgba = np.zeros(X.shape + (4,))
    from matplotlib.colors import to_rgb
    for i, nm in enumerate(WIJKEN):
        r, g, b_ = to_rgb(O.WIJKKLEUR[nm])
        rgba[wk == i] = (r, g, b_, alpha)
    ax.imshow(rgba, extent=(xs[0] - res / 2, xs[-1] + res / 2, zs[-1] + res / 2, zs[0] - res / 2), origin="upper",
              zorder=zo, interpolation="bilinear")
    return X, Z, wk


def teken_wijkgrenzen(ax, X, Z, wk, zo=12, kl="#7a4a5a"):
    for i in range(len(WIJKEN)):
        ax.contour(X, Z, (wk == i).astype(float), levels=[0.5], colors=[kl], linewidths=0.9, linestyles=[(0, (5, 3, 1, 3))],
                   zorder=zo)


def teken_muur(ax, schaal=1.0, zo=14, details=True):
    m = muur()
    ax.plot(np.r_[m[:, 0], m[:1, 0]], np.r_[m[:, 1], m[:1, 1]], color="#4a2a22", lw=lw_blok(ax, 4.0), zorder=zo,
            solid_joinstyle="round")
    ax.plot(np.r_[m[:, 0], m[:1, 0]], np.r_[m[:, 1], m[:1, 1]], color=O.BAKSTEEN_L, lw=lw_blok(ax, 1.4), zorder=zo + 0.1,
            solid_joinstyle="round")
    # talud buitenkant: korte streepjes
    if details:
        for i in range(0, len(m), 4):
            p, t, n, _ = op_muur(*m[i])
            a = p + n * 2.0
            b_ = p + n * 4.2
            ax.plot([a[0], b_[0]], [a[1], b_[1]], color="#4a2a22", lw=0.4 * schaal, zorder=zo - 0.1)
    f = muur_features()
    for (q, n, st, nm) in f["torens"]:
        O.cirkel(ax, q[0], q[1], 7.5, O.BAKSTEEN, "#4a2a22", 0.9 * schaal, zo + 1)
        O.cirkel(ax, q[0], q[1], 4.0, O.GROENKOPER_L if st != "lantaarn" else O.VADS_L, "#4a2a22", 0.6 * schaal, zo + 1.1)
    for (q, n, nm) in f["bastions"]:
        O.cirkel(ax, q[0], q[1], 9.0, O.BAKSTEEN, "#4a2a22", 0.9 * schaal, zo + 1)
        O.cirkel(ax, q[0], q[1], 2.6, O.VADS_L, "#4a2a22", 0.6 * schaal, zo + 1.1)
    for (q, t, n, nm, soort) in f["poorten"]:
        b_ = {"groot": 13, "middel": 8, "klein": 5, "water": 9}[soort]
        a = q - t * b_ / 2
        c = q + t * b_ / 2
        ax.plot([a[0], c[0]], [a[1], c[1]], color=O.STRAAT if soort != "water" else O.WATER, lw=lw_blok(ax, 4.6),
                zorder=zo + 0.5, solid_capstyle="butt")
        for e in (a, c):
            O.cirkel(ax, e[0], e[1], 3.2 if soort != "groot" else 6.5, O.BAKSTEEN, "#4a2a22", 0.8 * schaal, zo + 1)
    return f


def teken_huizen(ax, hz, lw=0.35, zo=8):
    for (q, kl, extra) in hz:
        ax.add_patch(O.Polygon(q, closed=True, fc=kl, ec=O.INKT, lw=lw, zorder=zo))
        if extra is None:
            continue
        if extra[0] == "erker":
            ax.add_patch(O.Polygon(np.array(extra[1]), closed=True, fc=kl, ec=O.INKT, lw=lw, zorder=zo + 0.1))
        elif extra[0] == "torentje":
            O.cirkel(ax, extra[1][0], extra[1][1], extra[2], "#6f9f8d", O.INKT, lw, zo + 0.2)
        elif extra[0] == "terras":
            c = np.mean(extra[1], axis=0)
            ax.plot([c[0]], [c[1]], marker="s", ms=1.6, mfc="#9cc27a", mec="none", zorder=zo + 0.2)


def teken_straten(ax, zo=6, kl=O.STRAAT, rand=True):
    S = straten()
    for s in sorted(S, key=lambda s: -s.w):
        if rand:
            ax.plot(s.pts[:, 0], s.pts[:, 1], color=O.BEBOUWD_D, lw=lw_blok(ax, s.w + 0.7), zorder=zo,
                    solid_capstyle="round", solid_joinstyle="round")
    for s in sorted(S, key=lambda s: -s.w):
        ax.plot(s.pts[:, 0], s.pts[:, 1], color=kl if s.soort != "steeg" else "#efe2c8", lw=lw_blok(ax, s.w), zorder=zo + 0.1,
                solid_capstyle="round", solid_joinstyle="round")
    for (p, r, nm) in PLEINEN:
        ax.add_patch(O.Polygon(plein_vorm(p, r, _h(nm)), closed=True, fc=O.STRAAT, ec=O.BEBOUWD_D, lw=0.5, zorder=zo + 0.2))
