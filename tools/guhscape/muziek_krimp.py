"""Guhscape-muziek krimpen (golf 3, wereldbeeld).

Leest de bron-OGG's uit MineScapeStory/guhscape/muziek/ (die blijven staan) en schrijft kleinere versies naar
src/main/resources/assets/guhs/sounds/guhscape/muziek/. Stereo 44,1 kHz blijft (de mix heeft panning en galm), alleen de
Vorbis-kwaliteit gaat omlaag naar ~q0 (libsndfile compression_level KWALITEIT). Samen ~3,5 MB i.p.v. ~8,5 MB.

Draaien vanuit de projectroot (guhs-worktree):  python tools/guhscape/muziek_krimp.py [--niveau 0.97]
Vereist: numpy + soundfile (zoals guhscape/muziek/_bron/maak_muziek.py; die zoekt ook in _bron/_pakketten).
Let op: libsndfile crasht bij één grote write naar OGG; daarom in blokjes van 4096 frames.
"""
import argparse
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.normpath(os.path.join(HIER, '..', '..'))
BRON = os.path.normpath(os.path.join(PROJECT, '..', 'guhscape', 'muziek'))
UIT = os.path.join(PROJECT, 'src', 'main', 'resources', 'assets', 'guhs', 'sounds', 'guhscape', 'muziek')
sys.path.insert(0, os.path.join(BRON, '_bron', '_pakketten'))

import numpy as np  # noqa: E402
import soundfile as sf  # noqa: E402

NAMEN = ['inloggen', 'guhschool', 'knabbelstede', 'de_hoofdstad', 'bos_en_mijnberg', 'de_kust', 'het_woestijnrandje']
KWALITEIT = 0.97   # libsndfile: 0 = beste, 1 = kleinste (Vorbis q0)


def schrijf(pad, x, sr, niveau):
    with sf.SoundFile(pad, 'w', samplerate=sr, channels=x.shape[1], format='OGG', subtype='VORBIS',
                      compression_level=niveau) as f:
        for i in range(0, len(x), 4096):
            f.write(x[i:i + 4096].astype(np.float32))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--niveau', type=float, default=KWALITEIT)
    a = ap.parse_args()
    voor = na = 0
    fout = 0
    for n in NAMEN:
        bron = os.path.join(BRON, n + '.ogg')
        doel = os.path.join(UIT, n + '.ogg')
        x, sr = sf.read(bron, always_2d=True)
        piek = np.max(np.abs(x))
        if piek > 10 ** (-1.0 / 20):
            x = x * (10 ** (-1.05 / 20) / piek)
        for _ in range(3):
            schrijf(doel, x, sr, a.niveau)
            y, sr2 = sf.read(doel, always_2d=True)
            p2 = 20 * np.log10(np.max(np.abs(y)) + 1e-12)
            if p2 < -1.0:
                break
            # (de codering laat de piek iets stijgen: iets zachter opnieuw, net als maak_muziek.py)
            x = x * 10 ** (-(p2 + 1.1) / 20)
        ok = len(y) == len(x) and sr2 == sr and y.shape[1] == x.shape[1]
        if not ok:
            fout += 1
        voor += os.path.getsize(bron)
        na += os.path.getsize(doel)
        print('%-20s %7.0f kB -> %6.0f kB  %d Hz %dch  %.1f s  piek %.2f dBFS  %s' % (
            n, os.path.getsize(bron) / 1e3, os.path.getsize(doel) / 1e3, sr2, y.shape[1], len(y) / sr2, p2,
            'ok' if ok else 'LENGTE/FORMAAT ANDERS'))
    print('samen: %.2f MB -> %.2f MB' % (voor / 1e6, na / 1e6))
    sys.exit(1 if fout else 0)


if __name__ == '__main__':
    main()
