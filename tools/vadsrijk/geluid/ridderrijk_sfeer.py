"""
Z8-leven: the ambience of zone 8, Het Ridderrijk (pure numpy, like vadswatt_sfeer.py; no SoundFont needed). No strong wind (user wish).

    assets/guhs/sounds/vadsrijk/sfeer/bed_<toernooi|burcht>.ogg          22 s seamless loops (mono 32 kHz)
      toernooi   the tournament field: a far crowd, banners that flap a little, now and then a few hooves
      burcht     inside the driving castle: wheels that rumble softly, gears, a creak, far marching feet (exactly in step)
    assets/guhs/sounds/vadsrijk/sfeer/<vaandel|hoefjes|verhoorn|klink|juich|meeuw>_<n>.ogg   one-shots

Run from the project root:  python tools/vadsrijk/geluid/ridderrijk_sfeer.py [names]
"""
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from maak_sfeer import LUS, OUT, SR, Bed, circ_galm, env, filt, galm, kraak, naadloos, niveau, plak, ruis, stem_murmel  # noqa: E402
from render import bewaar_ogg  # noqa: E402
from vadswatt_sfeer import tandwiel  # noqa: E402


def vaandel(r):
    """A banner that flaps once or twice: soft cloth thumps."""
    uit = np.zeros(int(1.2 * SR))
    t = 0.0
    for _ in range(int(r.integers(2, 5))):
        n = int(r.uniform(0.08, 0.16) * SR)
        x = filt(ruis(r, n, "roze"), (120, 900)) * env(n, 0.012, 0.04)
        plak(uit, x, t, r.uniform(0.5, 1.0), lus=False)
        t += r.uniform(0.09, 0.22)
    return uit


def hoef(r, f):
    n = int(0.09 * SR)
    t = np.arange(n) / SR
    x = np.sin(2 * np.pi * f * t * (1 - 2 * t)) * np.exp(-t / 0.014)
    return x + filt(ruis(r, n), (300, 1600)) * np.exp(-t / 0.01) * 0.6


def hoefjes(r):
    """A few hoof beats (a trot that stops to eat)."""
    uit = np.zeros(int(2.2 * SR))
    t, stap, f = 0.0, r.uniform(0.15, 0.21), r.uniform(260, 420)
    for i in range(int(r.integers(5, 10))):
        plak(uit, hoef(r, f * (1.0 if i % 2 == 0 else 0.86)), t, 1.0 - i * 0.07, lus=False)
        t += stap * (1.0 if i % 2 == 0 else 1.15)
        if t > 1.9:
            break
    return uit


def verhoorn(r):
    """A hunting horn far away that nearly gets there: two or three notes, the last one a bit flat."""
    noten = [(0, 0.45), (7, 0.4), (12, 0.9)] if r.random() < 0.6 else [(12, 0.4), (7, 1.0)]
    f0 = r.uniform(170, 220)
    uit = np.zeros(int(2.6 * SR))
    t0 = 0.0
    for i, (st, d) in enumerate(noten):
        n = int(d * SR)
        t = np.arange(n) / SR
        f = f0 * 2 ** (st / 12) * (0.985 if i == len(noten) - 1 else 1.0)
        x = sum(g * np.sin(2 * np.pi * f * m * t) for m, g in ((1, 1.0), (2, 0.55), (3, 0.3), (4, 0.16)))
        x = x * np.minimum(1, t / 0.05) * np.minimum(1, (d - t) / 0.08) * (1 + 0.04 * np.sin(2 * np.pi * 5.2 * t))
        plak(uit, x, t0, 1.0, lus=False)
        t0 += d * 0.95
    return filt(uit, 1500)


def klink(r):
    """Armour that shifts: two or three small metal clinks."""
    uit = np.zeros(int(0.9 * SR))
    t0 = 0.0
    for _ in range(int(r.integers(2, 4))):
        n = int(0.4 * SR)
        t = np.arange(n) / SR
        f0 = r.uniform(1500, 2600)
        x = sum(g * np.sin(2 * np.pi * f0 * m * t + r.uniform(0, 6)) * np.exp(-t / (0.09 / m ** 0.5)) for m, g in ((1, 1.0), (1.52, 0.6), (2.31, 0.4)))
        plak(uit, x, t0, r.uniform(0.5, 1.0), lus=False)
        t0 += r.uniform(0.06, 0.2)
    return uit


def juich(r):
    """A far crowd that cheers: a swell of murmur voices through a vowel."""
    sec = r.uniform(1.8, 2.8)
    n = int(sec * SR)
    t = np.arange(n) / SR
    x = sum(stem_murmel(r, n) * r.uniform(0.5, 1.0) for _ in range(10))
    x += filt(ruis(r, n, "roze"), (600, 1800)) * 1.2
    return filt(x, 2600) * np.sin(np.pi * np.minimum(1, t / sec)) ** 0.8


def meeuw(r):
    """A gull that wants your sandwich (two or three falling cries)."""
    uit = np.zeros(int(1.8 * SR))
    t0 = 0.0
    for i in range(int(r.integers(2, 4))):
        d = r.uniform(0.28, 0.42)
        n = int(d * SR)
        t = np.arange(n) / SR
        f = r.uniform(1150, 1350) * (1 + 0.25 * np.sin(np.pi * t / d)) * (1 - 0.25 * t / d)
        ph = 2 * np.pi * np.cumsum(f) / SR
        x = (np.sin(ph) + 0.5 * np.sin(2 * ph) + 0.25 * np.sin(3 * ph)) * np.sin(np.pi * t / d) ** 0.7
        plak(uit, x, t0, 1.0 - 0.2 * i, lus=False)
        t0 += d * r.uniform(1.1, 1.4)
    return filt(uit, 4200)


def bed(naam, r):
    b = Bed()
    n = b.n
    t = np.arange(n) / SR
    if naam == "toernooi":
        stemmen = sum(stem_murmel(r, n) * r.uniform(0.4, 1.0) for _ in range(9))
        b += galm(filt(stemmen, 1700) * 0.05, 1.8, 0.6, staart=False)
        for _ in range(7):
            plak(b.ev, vaandel(r) * r.uniform(0.15, 0.3), r.uniform(0, LUS), 1.0)
        for _ in range(2):
            plak(b.ev, galm(hoefjes(r), 1.2, 0.4) * 0.14, r.uniform(0, LUS), 1.0)
        plak(b.ev, galm(juich(r), 2.0, 0.6) * 0.10, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 1.6, 0.35)
        db = -36
    elif naam == "burcht":
        rol = filt(ruis(r, n, "bruin"), 160) * (0.75 + 0.25 * np.sin(2 * np.pi * t / (LUS / 10)))
        b += rol * 0.16
        b += sum(np.sin(2 * np.pi * 41 * m * t) * g for m, g in ((1, 1.0), (2, 0.4))) * 0.02
        for i in range(int(LUS / 1.1)):   # the feet of the Dassen, exactly in step
            x = filt(ruis(r, int(0.07 * SR), "roze"), (90, 420)) * env(int(0.07 * SR), 0.004, 0.02)
            plak(b.ev, x * 0.22, i * 1.1, 1.0)
        for _ in range(4):
            plak(b.ev, galm(tandwiel(r), 1.0, 0.35) * 0.2, r.uniform(0, LUS), 1.0)
        for _ in range(4):
            plak(b.ev, galm(kraak(r), 1.2, 0.4) * 0.3, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 1.8, 0.4)
        db = -34
    else:
        raise ValueError(naam)
    return niveau(naadloos(b.cont) + b.ev, db)


BEDDEN = ["toernooi", "burcht"]
LOS = {
    "vaandel": lambda r: galm(vaandel(r), 0.8, 0.25),
    "hoefjes": lambda r: galm(hoefjes(r), 1.0, 0.3),
    "verhoorn": lambda r: galm(verhoorn(r), 2.4, 0.7),
    "klink": lambda r: galm(klink(r), 0.8, 0.25),
    "juich": lambda r: galm(juich(r), 2.0, 0.55),
    "meeuw": lambda r: galm(meeuw(r), 1.6, 0.4),
}
AANTAL = {"vaandel": 3, "hoefjes": 3, "verhoorn": 3, "klink": 3, "juich": 3, "meeuw": 3}


def main(alleen=()):
    os.makedirs(OUT, exist_ok=True)
    totaal = 0
    for i, b in enumerate(BEDDEN):
        if not alleen or b in alleen:
            totaal += bewaar_ogg(os.path.join(OUT, f"bed_{b}.ogg"), bed(b, np.random.default_rng(8700 + i)), SR, 0.55)
    for j, (soort, maak) in enumerate(LOS.items()):
        if alleen and soort not in alleen:
            continue
        for k in range(1, AANTAL[soort] + 1):
            x = maak(np.random.default_rng(8900 + j * 10 + k))
            x = x[: int(np.nonzero(np.abs(x) > 1e-4)[0][-1]) + 400]
            x = np.tanh(x / (np.max(np.abs(x)) + 1e-9) * 0.7 / 0.9) * 0.9
            m = int(0.004 * SR)
            x[:m] *= np.linspace(0, 1, m)
            x[-m:] *= np.linspace(1, 0, m)
            totaal += bewaar_ogg(os.path.join(OUT, f"{soort}_{k}.ogg"), x, SR, 0.5)
    print(f"ridderrijk ambience: {len(BEDDEN)} beds + {sum(AANTAL.values())} one-shots, {totaal // 1024} kB")


if __name__ == "__main__":
    main(tuple(sys.argv[1:]))
