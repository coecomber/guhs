"""
z10-leven: the ambience of zone 10, De Holle Berg (pure numpy, like boek_sfeer.py; no SoundFont needed). Inside a mountain: no birds, no
crickets, no wind; from warm in the west (a working mine) to grey in the east (the Pers, the border gate).

    assets/guhs/sounds/vadsrijk/sfeer/bed_<b>.ogg      22 s seamless loops (mono 32 kHz)
      glimgrot   De Glimgrot: drips, the waterfall far away, the glassy little bells of the glowing mushrooms
      mijn       Dieptal and the galleries: a working mine far away (pickaxes, a cart on the rails, drips)
      rijk       Het Vergeten Rijk: cold and old, slow drips with a long echo, stone that settles; almost silent
      kristal    De Kristalkathedraal: the heart's hum on an A, crystals that tinkle, lava bubbling far below
      pers       De Grote Pers: far machine thumps, steam, a chain
      grauw      De Grenspoort: grey stillness, soft air, a far creak
    assets/guhs/sounds/vadsrijk/sfeer/<s>_<n>.ogg      one-shots: glasbel, houweel, lorrie, steen, zoem, stoom, boem, ketting,
                                                      brei (knitting needles), soepbel (the soup bell of Onderdak), mijnbel (Dieptal);
                                                      the drips are the shared druppel_1..4 of maak_sfeer.py (NOT rewritten here)

Run from the project root:  python tools/vadsrijk/geluid/holleberg_sfeer.py [names]
"""
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from maak_sfeer import LUS, OUT, SR, Bed, circ_galm, druppel, env, filt, galm, kraak, naadloos, niveau, plak, ruis  # noqa: E402
from render import bewaar_ogg  # noqa: E402


def _t(n):
    return np.arange(n) / SR


def klok(r, f0, sec, partialen=((0.5, 0.35), (1.0, 1.0), (1.19, 0.55), (1.5, 0.4), (2.0, 0.45), (2.52, 0.25), (3.0, 0.2)), demp=1.0):
    """A bell: inharmonic partials, the high ones die first, a soft clang at the start."""
    n = int(sec * SR)
    t = _t(n)
    x = np.zeros(n)
    for m, g in partialen:
        f = f0 * m * (1 + r.uniform(-0.003, 0.003))
        x += g * np.sin(2 * np.pi * f * t + r.uniform(0, 6)) * np.exp(-t * demp * (0.6 + 1.4 * m) / sec * 2.2)
    k = int(0.01 * SR)
    x[:k] *= np.linspace(0, 1, k)
    x[: int(0.03 * SR)] += filt(ruis(r, int(0.03 * SR)), (1500, 6000)) * np.exp(-_t(int(0.03 * SR)) / 0.006) * 0.3
    return x


def glasbel(r):
    """A glass mushroom bell: tiny, high, a little out of tune, with a short shimmer."""
    f0 = r.uniform(1500, 2600)
    x = klok(r, f0, r.uniform(0.8, 1.4), ((1.0, 1.0), (2.76, 0.45), (5.4, 0.2), (8.9, 0.08)), demp=1.3)
    return x * 0.8


def houweel(r):
    """A pickaxe on rock, far away: a hard metallic tick, a dry crack, a few crumbs that fall."""
    uit = np.zeros(int(0.9 * SR))
    m = int(0.18 * SR)
    t = _t(m)
    f = r.uniform(2200, 3400)
    tik = (np.sin(2 * np.pi * f * t) + 0.5 * np.sin(2 * np.pi * f * 1.48 * t)) * np.exp(-t / 0.03)
    plak(uit, tik, 0.0, 0.9, lus=False)
    k = int(0.06 * SR)
    plak(uit, filt(ruis(r, k + 64), (400, 2500))[:k] * env(k, 0.001, 0.015), 0.0, 1.2, lus=False)
    for _ in range(int(r.integers(3, 7))):
        c = int(0.01 * SR)
        plak(uit, filt(ruis(r, c + 64), (1500, 5000))[:c] * env(c, 0.001, 0.003), r.uniform(0.08, 0.5), r.uniform(0.1, 0.3), lus=False)
    return filt(uit, 3800)


def lorrie(r):
    """A mine cart rolling by on the rails: a low rumble that swells and fades, the clack of the rail joints."""
    sec = r.uniform(2.6, 3.6)
    n = int(sec * SR)
    t = _t(n)
    zwel = np.sin(np.pi * t / sec) ** 2
    x = filt(ruis(r, n, "bruin"), 260) * 1.2 + filt(ruis(r, n, "roze"), (300, 1400)) * 0.25
    x *= zwel
    tempo = r.uniform(3.5, 5.0)
    for a in np.arange(0.1, sec - 0.2, 1 / tempo):
        for d in (0.0, 0.11):
            k = int(0.03 * SR)
            plak(x, filt(ruis(r, k + 64), (300, 1800))[:k] * env(k, 0.001, 0.01), a + d, 0.9 * np.sin(np.pi * (a + d) / sec) ** 2, lus=False)
    return filt(x, 2200)


def steen(r):
    """Stone that settles: a low groan in the rock and a trickle of gravel."""
    sec = r.uniform(1.6, 2.4)
    n = int(sec * SR)
    t = _t(n)
    x = filt(ruis(r, n, "bruin"), (40, 260)) * np.sin(np.pi * np.minimum(1, t / sec)) ** 1.5 * 1.4
    for _ in range(int(r.integers(8, 16))):
        c = int(r.uniform(0.004, 0.012) * SR)
        plak(x, filt(ruis(r, c + 64), (800, 4000))[:c] * env(c, 0.001, 0.004), r.uniform(0.3, sec - 0.1), r.uniform(0.05, 0.2), lus=False)
    return x


def zoem(r, f=220.0):
    """The crystal hum: an A that swells and goes (two voices beating slowly, an octave and a fifth above)."""
    sec = r.uniform(3.0, 4.2)
    n = int(sec * SR)
    t = _t(n)
    x = (np.sin(2 * np.pi * f * t) + 0.8 * np.sin(2 * np.pi * (f + r.uniform(0.4, 0.9)) * t) + 0.3 * np.sin(2 * np.pi * 2 * f * t)
         + 0.15 * np.sin(2 * np.pi * 3 * f * t))
    return x * np.sin(np.pi * t / sec) ** 2


def stoom(r):
    """Steam that escapes: a hiss with a fast start that slowly sinks."""
    sec = r.uniform(1.2, 2.0)
    n = int(sec * SR)
    t = _t(n)
    x = filt(ruis(r, n), (2000, 9000)) * np.minimum(1, t / 0.04) * np.exp(-t / (sec * 0.45))
    return x + filt(ruis(r, n, "roze"), (500, 2000)) * np.exp(-t / 0.2) * 0.3


def boem(r):
    """A press far away: BOEM (a low thump that sinks in pitch), the floor that rings after it."""
    sec = 1.6
    n = int(sec * SR)
    t = _t(n)
    f = r.uniform(48, 62) * (1 - 0.35 * np.minimum(1, t / 0.4))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / 0.35) + filt(ruis(r, n, "bruin"), 300) * np.exp(-t / 0.12) * 0.6
    x += np.sin(2 * np.pi * r.uniform(310, 380) * t) * np.exp(-t / 0.5) * 0.06
    return x


def ketting(r):
    """A chain that rattles (the lamp chains of Onderdak, the hoists of the Pers): many little metal clinks."""
    sec = r.uniform(1.0, 1.6)
    uit = np.zeros(int((sec + 0.3) * SR))
    for a in np.sort(r.uniform(0, sec, int(r.integers(14, 26)))):
        m = int(0.05 * SR)
        t = _t(m)
        f = r.uniform(2400, 4800)
        x = (np.sin(2 * np.pi * f * t) + 0.6 * np.sin(2 * np.pi * f * 1.6 * t)) * np.exp(-t / 0.012)
        plak(uit, x, a, r.uniform(0.2, 0.7), lus=False)
    return filt(uit, 7000)


def brei(r):
    """Knitting needles: tik-tik, tik-tik (two bamboo needles), a little pause, and on."""
    uit = np.zeros(int(2.0 * SR))
    t0 = 0.0
    for i in range(int(r.integers(6, 10))):
        m = int(0.03 * SR)
        t = _t(m)
        f = r.uniform(2600, 3400) if i % 2 == 0 else r.uniform(2000, 2600)
        x = np.sin(2 * np.pi * f * t) * np.exp(-t / 0.006) + filt(ruis(r, m + 64), (1500, 6000))[:m] * np.exp(-t / 0.003) * 0.5
        plak(uit, x, t0, r.uniform(0.6, 1.0), lus=False)
        t0 += r.uniform(0.11, 0.16) if i % 2 == 0 else r.uniform(0.2, 0.3)
    return uit


def soepbel(r):
    """The big soup bell of De Soepketel: three rings."""
    uit = np.zeros(int(5.0 * SR))
    for i in range(3):
        plak(uit, klok(r, 392.0, 2.6), i * 0.85, 1.0 - 0.1 * i, lus=False)
    return uit


def mijnbel(r):
    """The mine bell of Dieptal (the shift change): deeper, two rings."""
    uit = np.zeros(int(5.5 * SR))
    for i in range(2):
        plak(uit, klok(r, 196.0, 3.4, demp=0.8), i * 1.3, 1.0, lus=False)
    return uit


def lavablub(r):
    """Lava far below: a thick bubble that pops (low, round)."""
    d = r.uniform(0.18, 0.35)
    n = int(d * SR)
    t = _t(n)
    f = r.uniform(70, 140) * (1 + 0.8 * (t / d) ** 0.7)
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / (d * 0.5))
    x[:64] *= np.linspace(0, 1, 64)
    return filt(x, 700)


def bed(naam, r):
    b = Bed()
    n = b.n
    t = _t(n)
    if naam == "glimgrot":
        zwel = 0.8 + 0.2 * np.sin(2 * np.pi * t / (LUS / 2))
        b += filt(ruis(r, n, "roze"), (180, 1400)) * zwel * 0.09   # the waterfall, far away
        for _ in range(18):
            plak(b.ev, galm(druppel(r), 1.8, 0.5) * r.uniform(0.08, 0.25), r.uniform(0, LUS), 1.0)
        for _ in range(7):
            plak(b.ev, glasbel(r) * r.uniform(0.04, 0.1), r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 2.4, 0.5)
        db = -36
    elif naam == "mijn":
        b += filt(ruis(r, n, "bruin"), 180) * 0.12
        for i in range(9):   # two miners far away, not quite in time
            plak(b.ev, houweel(r) * r.uniform(0.12, 0.25), (i * LUS / 9 + r.uniform(-0.3, 0.3)) % LUS, 1.0)
        plak(b.ev, lorrie(r) * 0.18, r.uniform(0, LUS), 1.0)
        for _ in range(6):
            plak(b.ev, druppel(r) * r.uniform(0.05, 0.12), r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 2.2, 0.55)
        db = -37
    elif naam == "rijk":
        b += filt(ruis(r, n, "bruin"), 120) * 0.08
        for _ in range(6):
            plak(b.ev, druppel(r) * r.uniform(0.1, 0.22), r.uniform(0, LUS), 1.0)
        for _ in range(2):
            plak(b.ev, steen(r) * 0.25, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 3.6, 0.7)
        db = -40
    elif naam == "kristal":
        x = np.sin(2 * np.pi * 110 * t) * 0.5 + np.sin(2 * np.pi * 220 * t) + 0.7 * np.sin(2 * np.pi * 220.5 * t) + 0.2 * np.sin(2 * np.pi * 330 * t)
        b += x * (0.7 + 0.3 * np.sin(2 * np.pi * t / (LUS / 2))) * 0.05   # the heart's A (whole beats of the loop: seamless)
        for _ in range(10):
            plak(b.ev, lavablub(r) * r.uniform(0.1, 0.3), r.uniform(0, LUS), 1.0)
        for _ in range(6):
            plak(b.ev, glasbel(r) * r.uniform(0.04, 0.09), r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 2.8, 0.55)
        db = -37
    elif naam == "pers":
        b += filt(ruis(r, n, "bruin"), 160) * 0.1 + filt(ruis(r, n), (2500, 8000)) * 0.008
        for i in range(5):   # the press, regular as a clock
            plak(b.ev, boem(r) * 0.45, i * LUS / 5, 1.0)
        for _ in range(2):
            plak(b.ev, stoom(r) * 0.08, r.uniform(0, LUS), 1.0)
            plak(b.ev, ketting(r) * 0.08, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 2.6, 0.55)
        db = -37
    elif naam == "grauw":
        lucht = filt(ruis(r, n, "roze"), (200, 1100)) * (0.7 + 0.3 * np.sin(2 * np.pi * t / (LUS / 3) + 1)) * 0.04   # soft air, no wind
        b += lucht
        for _ in range(2):
            plak(b.ev, kraak(r) * 0.08, r.uniform(0, LUS), 1.0)
        plak(b.ev, steen(r) * 0.12, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 3.0, 0.6)
        db = -41
    else:
        raise ValueError(naam)
    return niveau(naadloos(b.cont) + b.ev, db)


BEDDEN = ["glimgrot", "mijn", "rijk", "kristal", "pers", "grauw"]
LOS = {
    "glasbel": lambda r: galm(glasbel(r), 1.6, 0.4),
    "houweel": lambda r: galm(houweel(r), 1.8, 0.5),
    "lorrie": lambda r: galm(lorrie(r), 1.4, 0.35),
    "steen": lambda r: galm(steen(r), 2.0, 0.5),
    "zoem": lambda r: galm(zoem(r), 1.8, 0.4),
    "stoom": lambda r: galm(stoom(r), 1.2, 0.3),
    "boem": lambda r: galm(boem(r), 2.4, 0.5),
    "ketting": lambda r: galm(ketting(r), 1.0, 0.25),
    "brei": lambda r: galm(brei(r), 0.6, 0.15),
    "soepbel": lambda r: galm(soepbel(r), 1.6, 0.35),
    "mijnbel": lambda r: galm(mijnbel(r), 2.4, 0.45),
}
AANTAL = {"glasbel": 3, "houweel": 3, "lorrie": 2, "steen": 2, "zoem": 2, "stoom": 2, "boem": 2, "ketting": 2, "brei": 3,
          "soepbel": 1, "mijnbel": 1}


def main(alleen=()):
    os.makedirs(OUT, exist_ok=True)
    totaal = 0
    for i, b in enumerate(BEDDEN):
        if not alleen or b in alleen:
            totaal += bewaar_ogg(os.path.join(OUT, f"bed_{b}.ogg"), bed(b, np.random.default_rng(10700 + i)), SR, 0.55)
    for j, (soort, maak) in enumerate(LOS.items()):
        if alleen and soort not in alleen:
            continue
        for k in range(1, AANTAL[soort] + 1):
            x = maak(np.random.default_rng(10900 + j * 10 + k))
            x = x[: int(np.nonzero(np.abs(x) > 1e-4)[0][-1]) + 400]
            x = np.tanh(x / (np.max(np.abs(x)) + 1e-9) * 0.7 / 0.9) * 0.9
            m = int(0.004 * SR)
            x[:m] *= np.linspace(0, 1, m)
            x[-m:] *= np.linspace(1, 0, m)
            totaal += bewaar_ogg(os.path.join(OUT, f"{soort}_{k}.ogg"), x, SR, 0.5)
    print(f"holleberg ambience: {len(BEDDEN)} beds + {sum(AANTAL.values())} one-shots, {totaal // 1024} kB")


if __name__ == "__main__":
    main(tuple(sys.argv[1:]))
