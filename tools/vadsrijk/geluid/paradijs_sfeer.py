"""
piep-ambacht: the ambience of Het Piep Paradijs (pure numpy, like vadswatt_sfeer.py; no SoundFont, no recordings of others).

The basin has NO music (user's choice): birds and a little brook by day, crickets and fairy chimes at night, and the sounds of its
places: a babbling brook, a small water mill, clinking tea cups, a mill crank, the Blubs' evening choir.
The choir is made from the mod's own Blub song (blubguh/liedje/slaapliedje.ogg), sung by four far-away voices.

    assets/guhs/sounds/vadsrijk/sfeer/bed_<paradijs|feetjes>.ogg              22 s seamless loops (mono 32 kHz)
    assets/guhs/sounds/vadsrijk/paradijs/lus_<beek|molentje|blubkoor>.ogg     seamless loops of places
    assets/guhs/sounds/vadsrijk/paradijs/<kopje|feetje|maal>_<n>.ogg          one-shots

Run from the project root:  python tools/vadsrijk/geluid/paradijs_sfeer.py [names]
"""
import os
import sys

import numpy as np
import soundfile
from scipy.signal import resample_poly

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from maak_sfeer import (LUS, OUT, SR, Bed, bladeren, circ_galm, druppel, filt, galm, krekel, naadloos, niveau, plak, ruis,  # noqa: E402
                        vogels)
from render import bewaar_ogg  # noqa: E402

SND = os.path.join("src", "main", "resources", "assets", "guhs", "sounds")
OUT2 = os.path.join(SND, "vadsrijk", "paradijs")


# ---------------------------------------------------------------- sound atoms

def kopje(r):
    """A porcelain clink: a few high, quickly dying inharmonic partials, struck once or twice (a cup set on its saucer)."""
    uit = np.zeros(int(1.1 * SR))
    f0 = r.uniform(2300, 3400)
    slagen = int(r.integers(1, 4))
    t0 = 0.0
    for s in range(slagen):
        n = int(0.5 * SR)
        t = np.arange(n) / SR
        x = sum(g * np.sin(2 * np.pi * f0 * m * t + r.uniform(0, 6)) * np.exp(-t / d)
                for m, g, d in ((1, 1.0, 0.11), (1.52, 0.55, 0.08), (2.41, 0.35, 0.05), (3.63, 0.15, 0.03)))
        x[: int(0.001 * SR)] *= np.linspace(0, 1, int(0.001 * SR))
        plak(uit, x * (1.0 if s == 0 else r.uniform(0.35, 0.7)), t0, 1.0, lus=False)
        t0 += r.uniform(0.07, 0.2)
        f0 *= r.uniform(0.94, 1.07)
    return uit


def feetje(r):
    """A fairy chime: 3-5 tiny glass bells climbing or falling through a pentatonic scale."""
    schaal = [1046.5, 1174.7, 1318.5, 1568.0, 1760.0, 2093.0, 2349.3, 2637.0]
    k = int(r.integers(3, 6))
    i = int(r.integers(0, len(schaal) - k + 1))
    noten = schaal[i:i + k]
    if r.random() < 0.4:
        noten = noten[::-1]
    uit = np.zeros(int(2.6 * SR))
    t0 = 0.0
    for f in noten:
        n = int(1.3 * SR)
        t = np.arange(n) / SR
        x = (np.sin(2 * np.pi * f * t) + 0.35 * np.sin(2 * np.pi * f * 2.76 * t) * np.exp(-t / 0.12)
             + 0.15 * np.sin(2 * np.pi * f * 5.4 * t) * np.exp(-t / 0.05)) * np.exp(-t / r.uniform(0.28, 0.45))
        x[: int(0.002 * SR)] *= np.linspace(0, 1, int(0.002 * SR))
        plak(uit, x * r.uniform(0.6, 1.0), t0, 1.0, lus=False)
        t0 += r.uniform(0.09, 0.17)
    return uit


def klak(r, f=None):
    """A wooden clack (a mill tooth on its peg): a short resonant knock."""
    f = f or r.uniform(320, 620)
    n = int(0.16 * SR)
    t = np.arange(n) / SR
    x = np.sin(2 * np.pi * f * t) * np.exp(-t / 0.022) + 0.6 * np.sin(2 * np.pi * f * 2.3 * t) * np.exp(-t / 0.012)
    return x + filt(ruis(r, n), (800, 3000)) * np.exp(-t / 0.008) * 0.5


def maal(r):
    """One turn of the cheese mill's crank: a soft creak under three or four clacks."""
    uit = np.zeros(int(0.9 * SR))
    for k in range(int(r.integers(3, 5))):
        plak(uit, klak(r) * r.uniform(0.7, 1.0), 0.02 + k * r.uniform(0.13, 0.17), 0.8, lus=False)
    n = int(0.6 * SR)
    t = np.arange(n) / SR
    f = r.uniform(170, 240) * (1 + 0.3 * t / t[-1])
    p = (np.sin(2 * np.pi * np.cumsum(f) / SR) > 0.75).astype(float)
    plak(uit, filt(p - p.mean(), (300, 2000)) * np.sin(np.pi * t / t[-1]), 0.05, 0.25, lus=False)
    return uit


def gekabbel(r, n, dichtheid, buf):
    """A babbling brook: a soft mid hiss (returned) + lots of tiny water drops (into the circular event buffer)."""
    x = filt(ruis(r, n, "roze"), (350, 2600))
    t = np.arange(n) / SR
    m = 0.7 + 0.3 * np.sin(2 * np.pi * t / 1.7 + r.uniform(0, 6)) * np.sin(2 * np.pi * t / 2.9)
    for _ in range(int(dichtheid * LUS)):
        plak(buf, druppel(r) * r.uniform(0.2, 1.0), r.uniform(0, LUS), 0.10)
    return x * m * 0.16


# ---------------------------------------------------------------- beds and loops

def bed(naam, r):
    b = Bed()
    n = b.n
    if naam == "paradijs":   # birds, soft leaves, a hint of water, a fairy chime now and then
        b += bladeren(r, n, 0.05)
        b += filt(ruis(r, n, "roze"), (400, 1500)) * 0.012
        vogels(r, b.ev, 19, 0.42)
        for _ in range(2):
            plak(b.ev, galm(feetje(r), 1.8, 0.5) * 0.5, r.uniform(0, LUS), 0.16)
        db = -32
    else:   # feetjes: crickets (softer than the usual night bed) and fairy chimes
        for f in (4250, 4600, 4950):
            g = r.uniform(0.16, 0.34)
            t0 = r.uniform(0, 2)
            while t0 < LUS + 1:
                x = krekel(r, f * r.uniform(0.99, 1.01), r.integers(3, 7))
                plak(b.ev, x, t0, g)
                t0 += len(x) / SR + r.uniform(0.8, 3.6)
        for _ in range(7):
            plak(b.ev, galm(feetje(r), 2.2, 0.6), r.uniform(0, LUS), r.uniform(0.10, 0.22))
        b.ev = circ_galm(b.ev, 1.6, 0.3)
        db = -36
    return niveau(naadloos(b.cont) + b.ev, db)


def beek(r):
    b = Bed()
    b += gekabbel(r, b.n, 9, b.ev)
    return niveau(naadloos(b.cont) + b.ev, -27)


def molentje(r):
    """A little water mill: the wheel's paddles splash, the wood clacks round and round (a whole number of turns in the loop)."""
    b = Bed()
    b += gekabbel(r, b.n, 5, b.ev) * 0.7
    slagen = int(round(LUS / 0.55))
    for i in range(slagen):
        t = i * LUS / slagen
        plak(b.ev, klak(r, 300 + 40 * (i % 4)) * r.uniform(0.75, 1.0), t, 0.11 if i % 4 else 0.16)
        n = int(0.22 * SR)
        tt = np.arange(n) / SR
        plak(b.ev, filt(ruis(r, n, "roze"), (500, 3200)) * np.sin(np.pi * tt / tt[-1]) ** 1.5, t + 0.12, 0.12)
    for i in range(int(LUS / 4.4)):
        n = int(0.8 * SR)
        tt = np.arange(n) / SR
        f = 150 * (1 + 0.2 * tt / tt[-1])
        p = (np.sin(2 * np.pi * np.cumsum(f) / SR) > 0.8).astype(float)
        plak(b.ev, filt(p - p.mean(), (250, 1600)) * np.sin(np.pi * tt / tt[-1]), i * 4.4 + 0.3, 0.05)
    return niveau(naadloos(b.cont) + b.ev, -28)


def blubkoor(r):
    """The Blubs' evening choir: the mod's own Blub song by four voices (slightly later, a little detuned by a slow chorus), softened
    and with the echo of the bowl; circular, so it loops on the song's own length."""
    x, sr = soundfile.read(os.path.join(SND, "blubguh", "liedje", "slaapliedje.ogg"))
    if x.ndim > 1:
        x = x.mean(axis=1)
    x = resample_poly(x, SR // 100, sr // 100)
    n = len(x)
    i = np.arange(n)
    uit = np.zeros(n)
    for k, (vertraging, gain) in enumerate(((0.0, 1.0), (0.11, 0.7), (0.19, 0.55), (0.31, 0.45))):
        wiebel = 0.0022 * np.sin(2 * np.pi * i / SR * (0.35 + 0.11 * k) + r.uniform(0, 6))
        pos = (i - (vertraging + wiebel) * SR) % n
        a = np.floor(pos).astype(int)
        f = pos - a
        uit += gain * ((1 - f) * x[a % n] + f * x[(a + 1) % n])
    uit = filt(np.concatenate([uit, uit]), 3800)[n:]   # (softened; filtered twice round, so the seam stays clean)
    return niveau(circ_galm(uit, 2.2, 0.55), -25)


BEDDEN = ["paradijs", "feetjes"]
LUSSEN = {"beek": beek, "molentje": molentje, "blubkoor": blubkoor}
LOS = {"kopje": lambda r: galm(kopje(r), 0.7, 0.25), "feetje": lambda r: galm(feetje(r), 2.0, 0.5), "maal": lambda r: galm(maal(r), 0.6, 0.2)}
AANTAL = {"kopje": 5, "feetje": 5, "maal": 3}


def main(alleen=()):
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(OUT2, exist_ok=True)
    totaal = 0
    for i, b in enumerate(BEDDEN):
        if not alleen or b in alleen:
            totaal += bewaar_ogg(os.path.join(OUT, f"bed_{b}.ogg"), bed(b, np.random.default_rng(8800 + i)), SR, 0.55)
    for i, (naam, maak) in enumerate(LUSSEN.items()):
        if not alleen or naam in alleen:
            totaal += bewaar_ogg(os.path.join(OUT2, f"lus_{naam}.ogg"), maak(np.random.default_rng(8850 + i)), SR, 0.5)
    for j, (soort, maak) in enumerate(LOS.items()):
        if alleen and soort not in alleen:
            continue
        for k in range(1, AANTAL[soort] + 1):
            x = maak(np.random.default_rng(8900 + j * 10 + k))
            x = x[: int(np.nonzero(np.abs(x) > 1e-4)[0][-1]) + 400]
            x = np.tanh(x / (np.max(np.abs(x)) + 1e-9) * 0.7 / 0.9) * 0.9
            m = int(0.003 * SR)
            x[:m] *= np.linspace(0, 1, m)
            x[-m:] *= np.linspace(1, 0, m)
            totaal += bewaar_ogg(os.path.join(OUT2, f"{soort}_{k}.ogg"), x, SR, 0.5)
    print(f"paradijs ambience: {len(BEDDEN)} beds + {len(LUSSEN)} loops + {sum(AANTAL.values())} one-shots, {totaal // 1024} kB")


if __name__ == "__main__":
    main(tuple(sys.argv[1:]))
