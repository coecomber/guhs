"""Smoothness numbers of the Guhscape walking (1.14 loop fix).

Reads run/gs_loopmeting.csv (client: per frame the camera and the guh as drawn, against game time) and
run/gs_loopmeting_server.csv (server: per server tick the position other players are sent), per label.

Run from the project root:  python tools/guhscape/loopmeting.py [run-dir]

Per label (only the stretch where the guh moves, minus the first and last 0.6 s of speeding up / stopping):
  speed     median horizontal speed in blocks per game tick (walk 1/12 = 0.083, run 0.167; diagonal x1.41)
  cv        spread of the per-frame speed (std / mean): 0 = perfectly even
  schok     mean |change of speed| between two frames, relative to the median speed (the "jerk")
  p99       99th percentile of that
  haper     frames slower than 25 % of the median (stops in the middle of a walk)
  terug     frames in which the camera moved BACKWARDS (shaking)
  yschok    the same jerk for the height (stairs, slabs)
  zet       server corrections the client got (teleports back)
"""
import csv
import math
import os
import statistics
import sys
from collections import OrderedDict


def lees(pad):
    rijen = OrderedDict()
    if not os.path.exists(pad):
        return rijen
    with open(pad, newline='') as f:
        for r in csv.DictReader(f):
            rijen.setdefault(r['label'], []).append(r)
    return rijen


def maat(ts, xs, ys, zs, rand=12.0):
    """Per-frame speed numbers for one position stream (ts: game time in ticks)."""
    v, vy, stap = [], [], []
    for i in range(1, len(ts)):
        dt = ts[i] - ts[i - 1]
        if dt <= 1e-4:
            continue
        dx, dz, dy = xs[i] - xs[i - 1], zs[i] - zs[i - 1], ys[i] - ys[i - 1]
        v.append((ts[i], math.hypot(dx, dz) / dt, dx, dz))
        vy.append((ts[i], dy / dt))
    beweegt = [t for t, s, _, _ in v if s > 0.01]
    if len(beweegt) < 10:
        return None
    t0, t1 = beweegt[0] + rand, beweegt[-1] - rand
    kern = [x for x in v if t0 <= x[0] <= t1]
    kerny = [x for x in vy if t0 <= x[0] <= t1]
    if len(kern) < 10:
        return None
    s = [x[1] for x in kern]
    med = statistics.median(s)
    if med <= 1e-6:
        med = statistics.mean(s) or 1e-6
    gem = statistics.mean(s)
    sd = statistics.pstdev(s)
    d = [abs(s[i] - s[i - 1]) / med for i in range(1, len(s))]
    dy = [abs(kerny[i][1] - kerny[i - 1][1]) / med for i in range(1, len(kerny))]
    terug = 0
    for i in range(1, len(kern)):
        a, b = kern[i - 1], kern[i]
        if a[2] * b[2] + a[3] * b[3] < -1e-9 and min(a[1], b[1]) > 0.1 * med:
            terug += 1
    d_sorted = sorted(d)
    return {
        'n': len(kern), 'speed': med, 'cv': sd / gem if gem else 0, 'schok': statistics.mean(d), 'p99': d_sorted[int(0.99 * (len(d_sorted) - 1))],
        'max': d_sorted[-1], 'haper': sum(1 for x in s if x < 0.25 * med), 'terug': terug,
        'yschok': statistics.mean(dy) if dy else 0, 'ymax': max(dy) if dy else 0,
    }


def main():
    run = sys.argv[1] if len(sys.argv) > 1 else 'run'
    client = lees(os.path.join(run, 'gs_loopmeting.csv'))
    server = lees(os.path.join(run, 'gs_loopmeting_server.csv'))
    print('CLIENT (per frame, game time)')
    print(f"{'label':<24}{'wat':<7}{'fps':>5}{'n':>6}{'speed':>8}{'cv':>7}{'schok':>7}{'p99':>7}{'max':>7}{'haper':>6}{'terug':>6}{'yschok':>8}{'ymax':>7}{'zet':>5}")
    for label, rs in client.items():
        ts = [float(r['spel']) for r in rs]
        fps = statistics.median(int(r['fps']) for r in rs)
        zet = int(rs[-1]['terug']) - int(rs[0]['terug'])
        for wat, k in (('guh', 'p'), ('camera', 'cam')):
            m = maat(ts, [float(r[k + 'x']) for r in rs], [float(r[k + 'y']) for r in rs], [float(r[k + 'z']) for r in rs])
            if m is None:
                print(f'{label:<24}{wat:<7} (moves too little)')
                continue
            print(f"{label:<24}{wat:<7}{fps:>5.0f}{m['n']:>6}{m['speed']:>8.4f}{m['cv']:>7.3f}{m['schok']:>7.3f}{m['p99']:>7.3f}{m['max']:>7.2f}"
                  f"{m['haper']:>6}{m['terug']:>6}{m['yschok']:>8.3f}{m['ymax']:>7.2f}{zet:>5}")
    print()
    print('SERVER (per server tick: what other players are sent)')
    print(f"{'label':<24}{'n':>6}{'speed':>8}{'cv':>7}{'schok':>7}{'p99':>7}{'max':>7}{'haper':>6}{'terug':>6}")
    for label, rs in server.items():
        ts = [float(r['tick']) for r in rs]
        m = maat(ts, [float(r['x']) for r in rs], [float(r['y']) for r in rs], [float(r['z']) for r in rs])
        if m is None:
            print(f'{label:<24} (moves too little)')
            continue
        print(f"{label:<24}{m['n']:>6}{m['speed']:>8.4f}{m['cv']:>7.3f}{m['schok']:>7.3f}{m['p99']:>7.3f}{m['max']:>7.2f}{m['haper']:>6}{m['terug']:>6}")


if __name__ == '__main__':
    main()
