"""
Z9-leven: the ambience of zone 9, Het Opengeslagen Boek (pure numpy, like ridderrijk_sfeer.py; no SoundFont needed). No strong wind.

    assets/guhs/sounds/vadsrijk/sfeer/bed_<papier|papiernacht|inkt|dut>.ogg      22 s seamless loops (mono 32 kHz)
      papier        the pages by day: sheets that breathe and rustle a little, a corner that lifts and falls back, far birds
      papiernacht   the pages by night: hardly a rustle, crickets, far away a pen that writes a line
      inkt          the ink: thick slow drops, a soft low glug
      dut           round the thorn hedge: a cosy far snore (in, and out), leaves
    assets/guhs/sounds/vadsrijk/sfeer/<ritsel|omslaan|krabbel|inktdrup|snurk|pers>_<n>.ogg   one-shots

Run from the project root:  python tools/vadsrijk/geluid/boek_sfeer.py [names]
"""
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from maak_sfeer import LUS, OUT, SR, Bed, bladeren, circ_galm, env, filt, galm, krekel, naadloos, niveau, plak, ruis, vogels  # noqa: E402
from render import bewaar_ogg  # noqa: E402


def kreuk(r, sec, dichtheid, laag=900, hoog=6000):
    """Paper that moves: many tiny crackles whose number follows a swell."""
    n = int(sec * SR)
    uit = np.zeros(n + SR // 4)
    k = int(sec * dichtheid)
    t = np.sort(r.beta(1.6, 2.2, k)) * sec
    for a in t:
        m = int(r.uniform(0.004, 0.022) * SR)
        f = r.uniform(laag, hoog)
        x = filt(ruis(r, m + 64), (f * 0.6, min(f * 1.5, 14000)))[:m] * np.exp(-np.arange(m) / (m * 0.3))
        plak(uit, x, a, r.uniform(0.2, 1.0) ** 2, lus=False)
    zucht = filt(ruis(r, n, "roze"), (500, 3800)) * np.sin(np.pi * np.linspace(0, 1, n)) ** 2 * 0.25
    uit[:n] += zucht
    return uit


def ritsel(r):
    """A sheet that lifts and lies down again."""
    return filt(kreuk(r, r.uniform(0.6, 1.1), r.uniform(60, 110)), 7500)


def omslaan(r):
    """Somebody turns a page (a big one): a swish that rises, the crack of the fold, a soft flop."""
    uit = np.zeros(int(2.0 * SR))
    n = int(0.75 * SR)
    t = np.arange(n) / n
    zwiep = np.zeros(n)
    for i in range(8):
        f = 500 + 420 * i
        zwiep += filt(ruis(r, n), (f, f * 1.5)) * np.exp(-((t - (0.15 + 0.09 * i)) / 0.16) ** 2)
    plak(uit, zwiep * 0.8, 0.0, 1.0, lus=False)
    plak(uit, kreuk(r, 0.7, 130), 0.1, 0.55, lus=False)
    m = int(0.22 * SR)
    plop = filt(ruis(r, m, "roze"), (80, 700)) * env(m, 0.006, 0.05)
    plak(uit, plop, 0.78, 1.5, lus=False)
    plak(uit, kreuk(r, 0.35, 60), 0.8, 0.3, lus=False)
    return filt(uit, 7000)


def krabbel(r):
    """A pen that writes a word or two and dots an i."""
    uit = np.zeros(int(2.2 * SR))
    t0 = 0.0
    for _ in range(int(r.integers(5, 9))):
        d = r.uniform(0.07, 0.2)
        n = int(d * SR)
        t = np.arange(n) / SR
        f = r.uniform(2200, 3600)
        x = filt(ruis(r, n + 64), (f * 0.7, f * 1.4))[:n] * np.sin(np.pi * t / d) * (0.6 + 0.4 * np.sin(2 * np.pi * r.uniform(30, 60) * t))
        plak(uit, x, t0, r.uniform(0.5, 1.0), lus=False)
        t0 += d + r.uniform(0.01, 0.07)
        if t0 > 1.7:
            break
    m = int(0.03 * SR)
    plak(uit, filt(ruis(r, m + 64), (900, 4000))[:m] * env(m, 0.002, 0.006), t0 + 0.12, 1.3, lus=False)
    return uit


def inktdrup(r):
    """A thick drop: low and round, with a little echo under it."""
    uit = np.zeros(int(0.9 * SR))
    for i in range(int(r.integers(1, 3))):
        d = r.uniform(0.12, 0.22)
        n = int(d * SR)
        t = np.arange(n) / SR
        f = r.uniform(240, 420) * (1 + r.uniform(0.6, 1.1) * (t / d) ** 0.5)
        x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / (d * 0.4))
        x[:128] *= np.linspace(0, 1, 128)
        plak(uit, x, i * r.uniform(0.2, 0.4), 1.0 - 0.35 * i, lus=False)
    return filt(uit, 1600)


def snurk(r, sec=3.2):
    """A cosy snore, behind a thick hedge: in (a soft purr), a wait, out (a little puff)."""
    n = int(sec * SR)
    t = np.arange(n) / SR
    uit = np.zeros(n)
    a = int(sec * 0.42 * SR)
    ta = t[:a]
    puls = np.maximum(0, np.sin(2 * np.pi * np.cumsum(np.linspace(19, 25, a)) / SR)) ** 3
    toon = np.sin(2 * np.pi * np.cumsum(np.linspace(95, 120, a)) / SR) + 0.5 * np.sin(2 * np.pi * np.cumsum(np.linspace(190, 240, a)) / SR)
    uit[:a] += (toon * 0.6 + filt(ruis(r, a, "roze"), (150, 900)) * 1.2) * puls * np.clip(np.sin(np.pi * ta / ta[-1]), 0, None) ** 0.8
    b0, b = int(sec * 0.58 * SR), int(sec * 0.34 * SR)
    tb = np.arange(b) / SR
    uit[b0:b0 + b] += filt(ruis(r, b, "roze"), (300, 1500)) * np.clip(np.sin(np.pi * tb / tb[-1]), 0, None) ** 1.4 * 0.8
    return filt(uit, 1500)


def pers(r):
    """The printing press of Zetfout: a lever, a soft thump, a sheet that comes out."""
    uit = np.zeros(int(1.8 * SR))
    for i in range(3):
        m = int(0.05 * SR)
        plak(uit, filt(ruis(r, m + 64), (400, 2200))[:m] * env(m, 0.002, 0.012), 0.12 * i, 0.5, lus=False)
    n = int(0.3 * SR)
    t = np.arange(n) / SR
    x = np.sin(2 * np.pi * 85 * t * (1 - 0.6 * t)) * np.exp(-t / 0.07) + filt(ruis(r, n, "roze"), (100, 900)) * np.exp(-t / 0.03)
    plak(uit, x, 0.5, 1.2, lus=False)
    plak(uit, kreuk(r, 0.5, 70), 0.85, 0.5, lus=False)
    return filt(uit, 5000)


def bed(naam, r):
    b = Bed()
    n = b.n
    t = np.arange(n) / SR
    if naam == "papier":
        adem = 0.6 + 0.4 * np.sin(2 * np.pi * t / (LUS / 3)) * np.sin(2 * np.pi * t / (LUS / 2) + 1)
        b += filt(ruis(r, n, "roze"), (350, 2600)) * adem * 0.035
        for _ in range(11):
            plak(b.ev, ritsel(r) * r.uniform(0.08, 0.2), r.uniform(0, LUS), 1.0)
        for _ in range(2):
            plak(b.ev, galm(omslaan(r), 1.6, 0.5) * 0.07, r.uniform(0, LUS), 1.0)
        vogels(r, b.ev, 5, 0.12)
        b.ev = circ_galm(b.ev, 1.4, 0.3)
        db = -36
    elif naam == "papiernacht":
        b += filt(ruis(r, n, "roze"), (250, 1600)) * 0.02
        for _ in range(4):
            plak(b.ev, ritsel(r) * r.uniform(0.06, 0.12), r.uniform(0, LUS), 1.0)
        for _ in range(3):
            plak(b.ev, galm(krabbel(r), 1.4, 0.5) * 0.10, r.uniform(0, LUS), 1.0)
        for _ in range(9):
            plak(b.ev, krekel(r) * r.uniform(0.02, 0.05), r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 1.8, 0.4)
        db = -38
    elif naam == "inkt":
        golf = 0.6 + 0.4 * np.sin(2 * np.pi * t / (LUS / 4))
        b += filt(ruis(r, n, "bruin"), 260) * golf * 0.10
        for _ in range(14):
            plak(b.ev, inktdrup(r) * r.uniform(0.15, 0.4), r.uniform(0, LUS), 1.0)
        for _ in range(3):
            plak(b.ev, ritsel(r) * 0.06, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 2.2, 0.5)
        db = -37
    elif naam == "dut":
        b += bladeren(r, n, 0.05)
        for i in range(5):   # one sleeper, very regular
            plak(b.ev, galm(snurk(r, 3.1), 1.6, 0.5) * 0.22, i * LUS / 5, 1.0)
        for _ in range(3):
            plak(b.ev, ritsel(r) * 0.06, r.uniform(0, LUS), 1.0)
        b.ev = circ_galm(b.ev, 1.4, 0.3)
        db = -39
    else:
        raise ValueError(naam)
    return niveau(naadloos(b.cont) + b.ev, db)


BEDDEN = ["papier", "papiernacht", "inkt", "dut"]
LOS = {
    "ritsel": lambda r: galm(ritsel(r), 0.9, 0.2),
    "omslaan": lambda r: galm(omslaan(r), 1.4, 0.35),
    "krabbel": lambda r: galm(krabbel(r), 0.9, 0.2),
    "inktdrup": lambda r: galm(inktdrup(r), 1.8, 0.5),
    "snurk": lambda r: galm(snurk(r, float(r.uniform(2.8, 3.6))), 1.6, 0.45),
    "pers": lambda r: galm(pers(r), 1.0, 0.3),
}
AANTAL = {"ritsel": 4, "omslaan": 3, "krabbel": 3, "inktdrup": 3, "snurk": 3, "pers": 2}


def main(alleen=()):
    os.makedirs(OUT, exist_ok=True)
    totaal = 0
    for i, b in enumerate(BEDDEN):
        if not alleen or b in alleen:
            totaal += bewaar_ogg(os.path.join(OUT, f"bed_{b}.ogg"), bed(b, np.random.default_rng(9700 + i)), SR, 0.55)
    for j, (soort, maak) in enumerate(LOS.items()):
        if alleen and soort not in alleen:
            continue
        for k in range(1, AANTAL[soort] + 1):
            x = maak(np.random.default_rng(9900 + j * 10 + k))
            x = x[: int(np.nonzero(np.abs(x) > 1e-4)[0][-1]) + 400]
            x = np.tanh(x / (np.max(np.abs(x)) + 1e-9) * 0.7 / 0.9) * 0.9
            m = int(0.004 * SR)
            x[:m] *= np.linspace(0, 1, m)
            x[-m:] *= np.linspace(1, 0, m)
            totaal += bewaar_ogg(os.path.join(OUT, f"{soort}_{k}.ogg"), x, SR, 0.5)
    print(f"boek ambience: {len(BEDDEN)} beds + {sum(AANTAL.values())} one-shots, {totaal // 1024} kB")


if __name__ == "__main__":
    main(tuple(sys.argv[1:]))
