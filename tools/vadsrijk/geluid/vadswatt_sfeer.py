"""
Z7-ambacht: the ambience of zone 7, Vadswatt (pure numpy, like maak_sfeer.py; no SoundFont needed).

The town is SILENT first (Wijsneus' Stiltebevel): a muffled hum, a ticking clock somewhere, a far steam hiss, whispers behind the
walls. Once the wards are lit it is a LIVELY steam town: puffs and chuffs, gears clicking, little steam whistles, a hammer on an
anvil, the murmur of guhs. Plus the Kopermijn (drips, a creaking cart, a far pick) and the test field (electric hum + crackles).
No strong wind anywhere (user wish).

    assets/guhs/sounds/vadsrijk/sfeer/bed_<stoomstil|stoomstad|kopermijn|proefveld>.ogg   22 s seamless loops (mono 32 kHz)
    assets/guhs/sounds/vadsrijk/sfeer/<tik|sis|puf|fluitje|klonk|tandwiel|fluister|vonk>_<n>.ogg   one-shots

Run from the project root:  python tools/vadsrijk/geluid/vadswatt_sfeer.py [names]
"""
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from maak_sfeer import (LUS, OUT, SR, Bed, circ_galm, druppel, env, filt, galm, kraak, naadloos, niveau, plak, ruis,  # noqa: E402
                        stem_murmel)
from render import bewaar_ogg  # noqa: E402


# ---------------------------------------------------------------- sound atoms

def tik(r, f=None):
    """A clock tick: a short woody click (band-passed noise burst + a tiny resonance)."""
    n = int(0.06 * SR)
    t = np.arange(n) / SR
    f = f or r.uniform(1800, 2600)
    x = filt(ruis(r, n), (f * 0.7, f * 1.6)) * np.exp(-t / 0.006)
    x += np.sin(2 * np.pi * f * 1.3 * t) * np.exp(-t / 0.01) * 0.4
    return x


def klok(r, sec, tempo=1.0, gain=1.0):
    """A ticking clock: tick-tock (two pitches) once a second for {sec} seconds."""
    uit = np.zeros(int(sec * SR))
    f1, f2 = r.uniform(2000, 2400), r.uniform(1500, 1800)
    t = 0.0
    i = 0
    while t < sec - 0.1:
        plak(uit, tik(r, f1 if i % 2 == 0 else f2) * (1.0 if i % 2 == 0 else 0.8), t, gain, lus=False)
        t += tempo
        i += 1
    return uit


def sis(r, sec=None):
    """Steam hissing out of a valve: high noise swelling in and out (soft)."""
    sec = sec or r.uniform(0.8, 2.0)
    n = int(sec * SR)
    x = filt(ruis(r, n, "wit"), (2500, 9000))
    tt = np.arange(n) / SR
    return x * np.sin(np.pi * tt / sec) ** 1.5


def puf(r):
    """One steam chuff: a short breathy noise thump (low-mid) with a hiss tail."""
    n = int(0.35 * SR)
    t = np.arange(n) / SR
    x = filt(ruis(r, n, "roze"), (180, 1400)) * env(n, 0.01, 0.08)
    x += filt(ruis(r, n), (3000, 8000)) * env(n, 0.02, 0.12) * 0.35
    return x


def fluitje(r):
    """A little steam whistle far away: two close tones (a sweet chord) with a breathy attack and a pitch droop."""
    sec = r.uniform(0.5, 1.0)
    n = int(sec * SR)
    t = np.arange(n) / SR
    f = r.uniform(900, 1500)
    droop = 1 - 0.03 * (t / sec) ** 2
    x = sum(g * np.sin(2 * np.pi * f * m * t * droop) for m, g in ((1, 1.0), (1.26, 0.6), (1.5, 0.4)))
    x = x * np.minimum(1, t / 0.06) * np.minimum(1, (sec - t) / 0.15)
    x += filt(ruis(r, n), (f, f * 3)) * 0.25 * np.minimum(1, t / 0.03) * np.exp(-t / 0.3)
    return x


def klonk(r):
    """A soft hammer on copper / an anvil far away: inharmonic metal partials, fast decay."""
    n = int(1.2 * SR)
    t = np.arange(n) / SR
    f0 = r.uniform(380, 620)
    x = sum(g * np.sin(2 * np.pi * f0 * m * t + r.uniform(0, 6)) * np.exp(-t / (0.35 / m ** 0.5))
            for m, g in ((1, 1.0), (2.76, 0.6), (5.4, 0.35), (8.9, 0.2)))
    x[: int(0.002 * SR)] *= np.linspace(0, 1, int(0.002 * SR))
    return x


def tandwiel(r):
    """Gears clicking round: a run of quick ratchet clicks, slowing down at the end."""
    k = int(r.integers(6, 14))
    uit = np.zeros(int(1.6 * SR))
    t = 0.0
    stap = r.uniform(0.04, 0.07)
    f = r.uniform(2600, 3600)
    for i in range(k):
        plak(uit, tik(r, f) * (0.9 - 0.4 * i / k), t, 1.0, lus=False)
        t += stap * (1 + 0.08 * i)
    return uit


def fluister(r):
    """A whisper behind a wall: a breathy noise babble through vowel filters (no pitch), very soft."""
    sec = r.uniform(1.2, 2.4)
    n = int(sec * SR)
    uit = np.zeros(n)
    t = 0.0
    while t < sec - 0.2:
        d = r.uniform(0.08, 0.2)
        m = int(d * SR)
        tt = np.arange(m) / SR
        lo = [500, 900, 1400, 2200][int(r.integers(0, 4))]
        x = filt(ruis(r, m), (lo, lo * r.uniform(2.0, 3.0)), order=1) * np.sin(np.pi * tt / d) ** 1.5
        plak(uit, x, t, 1.0, lus=False)
        t += d * r.uniform(0.9, 1.3) + (r.uniform(0.15, 0.4) if r.random() < 0.2 else 0)
    return filt(uit, 4500)


def vonk(r):
    """An electric crackle: a cluster of tiny sharp pops + a short buzzing hum."""
    n = int(0.7 * SR)
    uit = np.zeros(n)
    for _ in range(int(r.integers(5, 14))):
        m = int(0.004 * SR)
        x = r.standard_normal(m) * np.exp(-np.arange(m) / (0.0008 * SR))
        plak(uit, filt(x, 1500, "high"), r.uniform(0, 0.4), r.uniform(0.4, 1.0), lus=False)
    t = np.arange(n) / SR
    zoem = np.sign(np.sin(2 * np.pi * 120 * t)) * 0.15 * np.exp(-t / 0.15)
    return uit + filt(zoem, 2000)


def brom(t, f=55.0, g=0.03):
    """A low machine hum (a hint of the stopped/running Centrale)."""
    return sum(np.sin(2 * np.pi * f * m * t) * gg for m, gg in ((1, 1.0), (2, 0.45), (3, 0.2))) * g


# ---------------------------------------------------------------- the beds

def bed(naam, r):
    b = Bed()
    n = b.n
    t = np.arange(n) / SR
    if naam == "stoomstil":
        # the silent town: a muffled hum (the Centrale holding its breath), a slow far clock, a faint hiss, whispers
        b += filt(brom(t, 49.0, 0.035) * (0.7 + 0.3 * np.sin(2 * np.pi * t / 9.0)), 300)
        b += filt(ruis(r, n, "bruin"), 220) * 0.05
        plak(b.ev, filt(klok(r, LUS, 1.0, 0.25), 2400), 0.0, 1.0)
        for _ in range(2):
            plak(b.ev, galm(sis(r, r.uniform(1.5, 2.5)), 1.4, 0.4) * 0.12, r.uniform(0, LUS), 1.0)
        for _ in range(3):
            plak(b.ev, galm(fluister(r), 1.6, 0.5) * 0.18, r.uniform(0, LUS), 1.0)
        b.cont = galm(b.cont, 2.4, 0.4, staart=False)
        b.ev = circ_galm(filt(b.ev, 3000), 2.0, 0.45)
        db = -37
    elif naam == "stoomstad":
        # the lit town: a warm running hum, steam chuffs in a loose rhythm, gears, little whistles, a hammer, guh murmur
        b += brom(t, 55.0, 0.025) * (0.85 + 0.15 * np.sin(2 * np.pi * t / 4.4))
        stemmen = sum(stem_murmel(r, n) * r.uniform(0.4, 1.0) for _ in range(8))
        b += galm(filt(stemmen, 2400) * 0.08, 1.2, 0.5, staart=False)
        tt = 0.0
        while tt < LUS:
            plak(b.ev, puf(r) * r.uniform(0.25, 0.5), tt, 1.0)
            tt += r.uniform(0.9, 2.6)
        for _ in range(4):
            plak(b.ev, galm(tandwiel(r), 0.8, 0.25) * 0.25, r.uniform(0, LUS), 1.0)
        for _ in range(2):
            plak(b.ev, galm(fluitje(r), 1.8, 0.5) * 0.18, r.uniform(0, LUS), 1.0)
        for _ in range(3):
            plak(b.ev, galm(klonk(r), 1.4, 0.4) * 0.15, r.uniform(0, LUS), 1.0)
        for _ in range(3):
            plak(b.ev, galm(sis(r), 1.2, 0.35) * 0.12, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 1.4, 0.3)
        db = -34
    elif naam == "kopermijn":
        b += filt(ruis(r, n, "bruin"), 180) * 0.05
        for _ in range(14):
            plak(b.ev, druppel(r) * 0.5, r.uniform(0, LUS), r.uniform(0.15, 0.3))
        for _ in range(2):
            plak(b.ev, galm(kraak(r), 1.2, 0.4) * 0.3, r.uniform(0, LUS), 1.0)   # a creaking mine cart
        for _ in range(3):
            plak(b.ev, filt(klonk(r), 1500) * 0.12, r.uniform(0, LUS), 1.0)   # a far pick on copper
        b.cont = galm(b.cont, 2.4, 0.4, staart=False)
        b.ev = circ_galm(b.ev, 2.6, 0.5)
        db = -35
    elif naam == "proefveld":
        # the test field: the Teslatoren's soft electric hum (breathing), crackles, a launch-pad puff now and then
        zoem = (np.sin(2 * np.pi * 60 * t) + 0.5 * np.sin(2 * np.pi * 120 * t) + 0.2 * np.sin(2 * np.pi * 180 * t)) * 0.02
        b += zoem * (0.6 + 0.4 * np.sin(2 * np.pi * t / 6.0) ** 2)
        b += filt(ruis(r, n, "roze"), (3000, 7000)) * 0.01
        for _ in range(7):
            plak(b.ev, vonk(r) * r.uniform(0.15, 0.35), r.uniform(0, LUS), 1.0)
        for _ in range(2):
            plak(b.ev, galm(puf(r), 1.0, 0.3) * 0.3, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 1.6, 0.35)
        db = -36
    else:
        raise ValueError(naam)
    return niveau(naadloos(b.cont) + b.ev, db)


BEDDEN = ["stoomstil", "stoomstad", "kopermijn", "proefveld"]
LOS = {
    "tik": lambda r: galm(klok(r, 2.2, 1.0), 0.8, 0.3),
    "sis": lambda r: galm(sis(r), 1.2, 0.35),
    "puf": lambda r: galm(np.concatenate([puf(r), np.zeros(int(0.1 * SR)), puf(r) * 0.7]), 1.0, 0.3),
    "fluitje": lambda r: galm(fluitje(r), 1.8, 0.5),
    "klonk": lambda r: galm(klonk(r), 1.4, 0.4),
    "tandwiel": lambda r: galm(tandwiel(r), 0.8, 0.25),
    "fluister": lambda r: galm(fluister(r), 1.6, 0.5),
    "vonk": lambda r: galm(vonk(r), 0.8, 0.3),
}
AANTAL = {"tik": 2, "sis": 3, "puf": 3, "fluitje": 3, "klonk": 3, "tandwiel": 3, "fluister": 4, "vonk": 3}


def main(alleen=()):
    os.makedirs(OUT, exist_ok=True)
    totaal = 0
    for i, b in enumerate(BEDDEN):
        if alleen and b not in alleen:
            continue
        x = bed(b, np.random.default_rng(7700 + i))
        totaal += bewaar_ogg(os.path.join(OUT, f"bed_{b}.ogg"), x, SR, 0.55)
    for j, (soort, maak) in enumerate(LOS.items()):
        if alleen and soort not in alleen:
            continue
        for k in range(1, AANTAL[soort] + 1):
            r = np.random.default_rng(7900 + j * 10 + k)
            x = maak(r)
            x = x[: int(np.nonzero(np.abs(x) > 1e-4)[0][-1]) + 400]
            x = np.tanh(x / (np.max(np.abs(x)) + 1e-9) * 0.7 / 0.9) * 0.9
            m = int(0.004 * SR)
            x[:m] *= np.linspace(0, 1, m)
            x[-m:] *= np.linspace(1, 0, m)
            totaal += bewaar_ogg(os.path.join(OUT, f"{soort}_{k}.ogg"), x, SR, 0.5)
    print(f"vadswatt ambience: {len(BEDDEN)} beds + {sum(AANTAL.values())} one-shots, {totaal // 1024} kB")


if __name__ == "__main__":
    main(tuple(sys.argv[1:]))
