"""Knabbelstede (golf 3 wereldbeeld): wat wordt onbereikbaar als volle stappen (1 blok zonder trap) verboden zijn? (analyse, golf 3 wereldbeeld)
Draai vanuit de projectroot: python tools/guhscape/halve_stapjes_ks.py [kaart.png]"""
import os
import re
import sys
from collections import deque

ROOT = os.getcwd()
sys.path.insert(0, os.path.join(ROOT, 'tools', 'guhscape', 'stad'))
import maak_knabbelstede as MK  # noqa: E402
K = MK.K

S, pois = K.bouw()
MK.suikerriet(S)
MK.dakoortjes(S)
L = MK.Loop(S)
MK.stapjes(S, L)
MK.bezink(S)
L = MK.Loop(S)

TRAP = re.compile(r'_(stairs|trap)\[.*facing=(\w+)')
RICHT = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}


def trap_ok(hoog, dx, dz):
    """Java GsPad.Raster.trapOk (nieuw): een vol blok op/af alleen over de lage voorkant van een (onderste) trap."""
    x, y, z = hoog
    b = S.get(x, y - 1, z)
    m = TRAP.search(b)
    if not m or 'half=top' in b:
        return False
    return RICHT[m.group(2)] == (dx, dz)


def stap(t, dx, dz, nieuw):
    x, y, z = t
    if dx and dz:
        a, b = stap(t, dx, 0, nieuw), stap(t, 0, dz, nieuw)
        if a is None or b is None:
            return None
        q = stap(a, 0, dz, nieuw)
        if q is None or q != stap(b, dx, 0, nieuw):
            return None
        h = L.standY(*t)
        if max(abs(L.standY(*a) - h), abs(L.standY(*b) - h), abs(L.standY(*q) - h)) > 0.51:
            return None
        return q
    hier = L.standY(x, y, z)
    for dy in (0, 1, -1):
        q = (x + dx, y + dy, z + dz)
        if not L.staanbaar(*q):
            continue
        daar = L.standY(*q)
        if abs(daar - hier) > 1.01:
            continue
        if dy == 1 and not L.vrij(x, y + 2, z):
            continue
        if dy == -1 and not L.vrij(q[0], q[1] + 2, q[2]):
            continue
        if abs(daar - hier) > 0.75:
            if daar > hier:
                if not trap_ok(q, dx, dz) and (nieuw or isTrap(q)):
                    continue
            else:
                if not trap_ok(t, -dx, -dz) and (nieuw or isTrap(t)):
                    continue
        return q
    return None


def isTrap(t):
    b = S.get(t[0], t[1] - 1, t[2])
    return bool(TRAP.search(b)) and 'half=top' not in b


def bereik(start, nieuw):
    gezien = {start}
    rij = deque([start])
    while rij:
        t = rij.popleft()
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if dx or dz:
                    q = stap(t, dx, dz, nieuw)
                    if q is not None and q not in gezien:
                        gezien.add(q)
                        rij.append(q)
    return gezien


start = L.grond(*MK.RESPAWN)
oud = bereik(start, False)
nieuw = bereik(start, True)
weg = oud - nieuw
print('oud (volle stap mag, trap alleen voorkant):', len(oud), 'tegels; nieuw (halve stapjes):', len(nieuw), '; kwijt:', len(weg))
for (nid, x, z, yaw, waar) in MK.NPCS:
    t = L.grond(x, z)
    print('  %-4s %-18s %s' % ('ok' if t in nieuw else 'NIET', nid, waar))
for naam, (x, z) in MK.UITGANGEN.items():
    t = L.grond(x, z)
    print('  %-4s uitgang %s' % ('ok' if t in nieuw else 'NIET', naam))
hx, hz, _, _ = MK.HOK
print('  %-4s kippenhof' % ('ok' if L.grond(hx, hz) in nieuw else 'NIET'))

# clusters of lost tiles (8-connected in x/z)
over = {(x, z) for (x, y, z) in weg}
clusters = []
while over:
    s = over.pop()
    c = [s]
    rij = [s]
    while rij:
        x, z = rij.pop()
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                n = (x + dx, z + dz)
                if n in over:
                    over.remove(n)
                    c.append(n)
                    rij.append(n)
    clusters.append(c)
clusters.sort(key=len, reverse=True)


def waar(cx, cz):
    beste = None
    for (naam, px, pz, kort) in pois:
        d = (px - cx) ** 2 + (pz - cz) ** 2
        if beste is None or d < beste[0]:
            beste = (d, naam)
    return beste[1]


print('kwijtgeraakte stukken (scene x,z -> wereld x,z = +615,+490):')
for c in clusters:
    xs = [p[0] for p in c]
    zs = [p[1] for p in c]
    cx, cz = sum(xs) / len(c), sum(zs) / len(c)
    print('  %5d tegels  x %d-%d z %d-%d (wereld x %d-%d z %d-%d)  bij: %s' % (
        len(c), min(xs), max(xs), min(zs), max(zs), min(xs) + 615, max(xs) + 615, min(zs) + 490, max(zs) + 490, waar(cx, cz)))

# plain full steps on the new reachable border (where a stair/slab would reconnect)
if len(sys.argv) > 1:
    from PIL import Image
    N = K.N
    img = Image.new('RGB', (N, N), (30, 30, 30))
    px = img.load()
    for (x, y, z) in oud:
        px[x, z] = (90, 90, 90)
    for (x, y, z) in nieuw:
        px[x, z] = (80, 170, 80)
    for (x, y, z) in weg:
        px[x, z] = (220, 60, 60)
    img = img.resize((N * 4, N * 4), Image.NEAREST)
    img.save(sys.argv[1])
    print('kaart:', sys.argv[1])

# trees: can you still stand next to each one (8 tiles round the trunk)?
nxz = {(x, z) for (x, y, z) in nieuw}
oxz = {(x, z) for (x, y, z) in oud}
for (soort, x, y, z) in S.bomen:
    rond = [(x + dx, z + dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1) if dx or dz]
    o = any(p in oxz for p in rond)
    n = any(p in nxz for p in rond)
    if o and not n:
        print('  boom NIET meer bereikbaar: %s scene (%d,%d) wereld (%d,%d)' % (soort, x, z, x + 615, z + 490))
print('bomen gecontroleerd:', len(S.bomen))
