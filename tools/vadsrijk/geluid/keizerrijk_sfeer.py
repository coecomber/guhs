"""
z11-leven: the ambience of zone 11, Het Keizerrijk (pure numpy, like holleberg_sfeer.py; no SoundFont needed). Grey land has NO music:
this is its sound (SPELEN11 9, BOUWPLAN11 4.1 "malen, wind, pomp"); freed land gets birds back (the shared "weide" bed) and, in land IV,
the purr that falters. The wind is soft everywhere (user wish: no strong wind).

    assets/guhs/sounds/vadsrijk/sfeer/bed_<b>.ogg      22 s seamless loops (mono 32 kHz)
      keizer_grauw    land I grey: soft wind, sighs far away, the slurp of the pumps, a far grinding (the Keizer's mill)
      keizer_pompen   land II grey: the machine rhythm of the pumps, tsjoek ... tsjoek, a hum under it
      keizer_omroep   land III grey: wind between the walls, the Omroep's slow low voice far away on a loop, papers, a far horn
      keizer_spinnen  land IV grey (and the Burcht): the purr, a grinding bass that never stops, and wind
      keizer_hapert   land IV freed: birds and leaves, and the purr that stops, starts again, and stops
      keizer_kelder   the cellars (De Kaarskelder, De Kleurkelder): warm, quiet voices, a soft little lamp bell
    assets/guhs/sounds/vadsrijk/sfeer/<s>_<n>.ogg      one-shots: zucht, slurp, malen, tsjoek, toeter, omroep, spin, stempel, lampbel, luik

Run from the project root:  python tools/vadsrijk/geluid/keizerrijk_sfeer.py [names]
"""
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from holleberg_sfeer import klok  # noqa: E402
from maak_sfeer import LUS, OUT, SR, Bed, bladeren, circ_galm, env, filt, galm, kraak, naadloos, niveau, plak, ruis, stem_murmel, vogels  # noqa: E402
from render import bewaar_ogg  # noqa: E402


def _t(n):
    return np.arange(n) / SR


def wind(r, n, sterkte=0.05):
    """Soft wind: low pink noise in slow swells (never a roar)."""
    t = _t(n)
    x = filt(ruis(r, n, "roze"), (140, 700))
    m = 0.45 + 0.55 * (0.5 + 0.5 * np.sin(2 * np.pi * t / r.uniform(6, 10) + r.uniform(0, 6))) ** 2
    return x * m * sterkte


def zucht(r):
    """A sigh far away: a breathy fall (noise through a sinking vowel) with a little voice in it."""
    sec = r.uniform(1.2, 1.9)
    n = int(sec * SR)
    t = _t(n)
    vorm = np.sin(np.pi * np.minimum(1, t / sec)) ** 1.4 * np.exp(-t / (sec * 0.9))
    adem = filt(ruis(r, n, "roze"), (350, 1800)) * vorm
    f = r.uniform(160, 220) * (1 - 0.3 * t / sec)
    ph = 2 * np.pi * np.cumsum(f) / SR
    stem = filt(sum(np.sin(k * ph) / k for k in range(1, 8)), (250, 1100), order=1) * vorm * 0.25
    return adem + stem


def slurp(r):
    """A pump that slurps: a gurgle of low bubbles under a sucking hiss."""
    sec = r.uniform(1.0, 1.6)
    uit = np.zeros(int((sec + 0.3) * SR))
    for a in np.sort(r.uniform(0, sec, int(r.integers(6, 12)))):
        d = r.uniform(0.05, 0.12)
        m = int(d * SR)
        t = _t(m)
        f = r.uniform(160, 420) * (1 + r.uniform(0.5, 1.2) * (t / d) ** 0.6)
        plak(uit, np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / (d * 0.4)), a, r.uniform(0.4, 0.9), lus=False)
    n = int(sec * SR)
    plak(uit, filt(ruis(r, n), (600, 2500)) * np.sin(np.pi * _t(n) / sec) ** 2 * 0.15, 0, 1.0, lus=False)
    return filt(uit, 2600)


def malen(r):
    """The Keizer's mill, far away: a low rough rumble that turns (rough amplitude, a slow groan)."""
    sec = r.uniform(2.4, 3.4)
    n = int(sec * SR)
    t = _t(n)
    ruw = 0.6 + 0.4 * (np.sin(2 * np.pi * r.uniform(6, 9) * t) > 0)
    x = filt(ruis(r, n, "bruin"), (40, 220)) * ruw * 1.3
    x += np.sin(2 * np.pi * r.uniform(48, 60) * t) * 0.25
    return x * np.sin(np.pi * t / sec) ** 1.2


def tsjoek(r):
    """A pump stroke: tsjoek (a hiss that bursts out and a low thud under it)."""
    n = int(0.9 * SR)
    t = _t(n)
    sis = filt(ruis(r, n), (1800, 7000)) * np.minimum(1, t / 0.01) * np.exp(-t / 0.12) * 0.5
    f = r.uniform(55, 70) * (1 - 0.3 * np.minimum(1, t / 0.25))
    dof = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / 0.18)
    klik = filt(ruis(r, n), (300, 1500)) * np.exp(-t / 0.02) * 0.4
    return sis + dof + klik


def toeter(r):
    """A far horn of the Omroep: a honk (a reedy tone, a little out of tune) with a slow decay."""
    sec = r.uniform(0.6, 1.1)
    n = int(sec * SR)
    t = _t(n)
    f = r.uniform(180, 260) * (1 + 0.01 * np.sin(2 * np.pi * 5 * t))
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = sum(np.sin(k * ph) * (1.0 / k if k % 2 else 0.6 / k) for k in range(1, 12))
    return filt(x, (300, 2500), order=1) * np.minimum(1, t / 0.04) * np.exp(-np.maximum(0, t - sec * 0.6) / 0.12)


def omroep(r, sec=None):
    """The Omroep: a slow, low voice through a horn (a megaphone band), far away; words without words."""
    sec = sec or r.uniform(3.5, 5.0)
    n = int(sec * SR)
    x = stem_murmel(r, n)
    x = np.interp(np.arange(n) * 0.62, np.arange(n), x)   # slower and lower
    return filt(x, (300, 2600), order=2) * 1.6


def spin(r, sec=None, f=None):
    """The purr: low pulses (~24 per second) of brown noise over a 50 Hz grinding tone."""
    sec = sec or r.uniform(2.0, 3.0)
    n = int(sec * SR)
    t = _t(n)
    puls = (0.5 + 0.5 * np.sin(2 * np.pi * (f or r.uniform(21, 26)) * t)) ** 3
    x = filt(ruis(r, n, "bruin"), (30, 300)) * puls * 1.4 + np.sin(2 * np.pi * 50 * t) * 0.18 * puls
    adem = 0.6 + 0.4 * np.sin(2 * np.pi * t / 1.6)
    return x * adem


def stempel(r):
    """A stamp on paper: a thick wooden thud and a dry slap."""
    n = int(0.5 * SR)
    t = _t(n)
    dof = np.sin(2 * np.pi * r.uniform(90, 130) * t) * np.exp(-t / 0.05)
    klap = filt(ruis(r, n), (500, 4000)) * np.exp(-t / 0.015) * 0.6
    return dof + klap


def lampbel(r):
    """A little lamp bell in a cellar: high, small, warm."""
    return klok(r, r.uniform(1300, 1900), r.uniform(0.9, 1.3), ((1.0, 1.0), (2.4, 0.35), (4.1, 0.12)), demp=1.2) * 0.8


def luik(r):
    """A shutter that opens: a wooden creak and a knock against the wall."""
    uit = np.zeros(int(1.4 * SR))
    plak(uit, kraak(r), 0.0, 0.8, lus=False)
    n = int(0.12 * SR)
    t = _t(n)
    plak(uit, np.sin(2 * np.pi * r.uniform(180, 260) * t) * np.exp(-t / 0.03) + filt(ruis(r, n), (400, 2000)) * np.exp(-t / 0.01) * 0.5,
         r.uniform(0.6, 0.9), 0.9, lus=False)
    return uit


def bed(naam, r):
    b = Bed()
    n = b.n
    t = _t(n)
    if naam == "keizer_grauw":
        b += wind(r, n, 0.05)
        for _ in range(3):
            plak(b.ev, galm(zucht(r), 2.0, 0.5) * r.uniform(0.08, 0.16), r.uniform(0, LUS), 1.0)
        for _ in range(2):
            plak(b.ev, slurp(r) * r.uniform(0.06, 0.12), r.uniform(0, LUS), 1.0)
            plak(b.ev, malen(r) * 0.16, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 2.6, 0.55)
        db = -40
    elif naam == "keizer_pompen":
        b += wind(r, n, 0.03) + np.sin(2 * np.pi * 55 * t) * 0.012 + filt(ruis(r, n, "bruin"), 160) * 0.05
        for i in range(8):   # tsjoek ... tsjoek: as regular as a pump
            plak(b.ev, tsjoek(r) * 0.4, i * LUS / 8, 1.0)
        plak(b.ev, slurp(r) * 0.1, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 2.2, 0.5)
        db = -38
    elif naam == "keizer_omroep":
        b += wind(r, n, 0.04)
        plak(b.ev, galm(omroep(r, 7.0), 3.0, 0.7) * 0.3, r.uniform(0, LUS), 1.0)
        plak(b.ev, galm(toeter(r), 3.0, 0.6) * 0.12, r.uniform(0, LUS), 1.0)
        for _ in range(4):
            k = int(0.4 * SR)
            plak(b.ev, filt(ruis(r, k), (2500, 7000)) * np.sin(np.pi * _t(k) / 0.4) * 0.05, r.uniform(0, LUS), 1.0)
        for _ in range(2):
            plak(b.ev, stempel(r) * 0.12, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 3.0, 0.6)
        db = -39
    elif naam == "keizer_spinnen":
        b += spin(r, LUS + 2.5, 23.0) * 0.5 + wind(r, n, 0.04)
        plak(b.ev, malen(r) * 0.12, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 2.6, 0.5)
        db = -38
    elif naam == "keizer_hapert":
        b += bladeren(r, n, 0.08)
        vogels(r, b.ev, 9, 0.4)
        for a in (2.0, 9.0, 15.5):   # the purr stops, starts again, and stops
            plak(b.ev, spin(r, r.uniform(1.5, 2.6), 23.0) * 0.25, a, 1.0)
        b.ev = circ_galm(b.ev, 1.8, 0.35)
        db = -38
    elif naam == "keizer_kelder":
        b += filt(ruis(r, n, "bruin"), 200) * 0.06
        for _ in range(2):
            plak(b.ev, galm(stem_murmel(r, int(4 * SR)), 1.2, 0.4) * 0.05, r.uniform(0, LUS), 1.0)
        for _ in range(3):
            plak(b.ev, lampbel(r) * r.uniform(0.05, 0.1), r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 1.4, 0.4)
        db = -41
    else:
        raise ValueError(naam)
    return niveau(naadloos(b.cont) + b.ev, db)


BEDDEN = ["keizer_grauw", "keizer_pompen", "keizer_omroep", "keizer_spinnen", "keizer_hapert", "keizer_kelder"]
LOS = {
    "zucht": lambda r: galm(zucht(r), 2.0, 0.45),
    "slurp": lambda r: galm(slurp(r), 1.2, 0.3),
    "malen": lambda r: galm(malen(r), 2.4, 0.5),
    "tsjoek": lambda r: galm(tsjoek(r), 1.6, 0.4),
    "toeter": lambda r: galm(toeter(r), 3.0, 0.6),
    "omroep": lambda r: galm(omroep(r), 3.0, 0.65),
    "spin": lambda r: galm(spin(r), 1.6, 0.35),
    "stempel": lambda r: galm(stempel(r), 1.0, 0.3),
    "lampbel": lambda r: galm(lampbel(r), 1.4, 0.35),
    "luik": lambda r: galm(luik(r), 1.0, 0.3),
}
AANTAL = {"zucht": 3, "slurp": 2, "malen": 2, "tsjoek": 2, "toeter": 2, "omroep": 3, "spin": 2, "stempel": 2, "lampbel": 2, "luik": 2}


def main(alleen=()):
    os.makedirs(OUT, exist_ok=True)
    totaal = 0
    for i, b in enumerate(BEDDEN):
        if not alleen or b in alleen:
            totaal += bewaar_ogg(os.path.join(OUT, f"bed_{b}.ogg"), bed(b, np.random.default_rng(11700 + i)), SR, 0.55)
    for j, (soort, maak) in enumerate(LOS.items()):
        if alleen and soort not in alleen:
            continue
        for k in range(1, AANTAL[soort] + 1):
            x = maak(np.random.default_rng(11900 + j * 10 + k))
            x = x[: int(np.nonzero(np.abs(x) > 1e-4)[0][-1]) + 400]
            x = np.tanh(x / (np.max(np.abs(x)) + 1e-9) * 0.7 / 0.9) * 0.9
            m = int(0.004 * SR)
            x[:m] *= np.linspace(0, 1, m)
            x[-m:] *= np.linspace(1, 0, m)
            totaal += bewaar_ogg(os.path.join(OUT, f"{soort}_{k}.ogg"), x, SR, 0.5)
    print(f"keizerrijk ambience: {len(BEDDEN)} beds + {sum(AANTAL.values())} one-shots, {totaal // 1024} kB")


if __name__ == "__main__":
    main(tuple(sys.argv[1:]))
