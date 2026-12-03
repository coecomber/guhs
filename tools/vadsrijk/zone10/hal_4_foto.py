"""Zone 10 hall 4: pictures of the WRITTEN tiles of Het Vergeten Rijk with the land's foto10 (the approved renders' ray tracer and
hall light), the same camera spots as the approved renders (renders-holleberg/hal4_*_a.png) plus a few of the new parts.

    python tools/vadsrijk/zone10/hal_4_foto.py <out map> [--klad] [name ...]
names: hal4_breed, hal4_ooghoogte, hal4_eerste_koning, hal4_hiel, hal4_schaal
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import foto10 as FO  # noqa: E402
import vorm10 as V  # noqa: E402

F = V.FR["vergeten"]


def p(a, y, b):
    x, z = F.w(a, b)
    return (x, y, z)


# glowing blocks of this hall (soul fire light is a cold blue in the game's colours; hidden light blocks a soft white)
FO.GLOED.update({
    "minecraft:soul_fire": ((.55, 1.35, 1.9), 22),
    "minecraft:soul_lantern": ((.55, 1.35, 1.9), 20),
    "minecraft:soul_campfire": ((.55, 1.35, 1.9), 24),
    "minecraft:lantern": ((2.4, 1.6, .7), 18),
    "minecraft:light": ((.55, .7, .9), 22),
})
BOX = (4736, -3072, 5056, -2688, 4, 215)
FO.SHOTS.update({
    "hal4_breed": (BOX, 1, "vergeten", [(p(-168, 72, 0), p(60, 62, 0), 80)]),
    "hal4_ooghoogte": (BOX, 1, "vergeten", [(p(-117, 15.6, 7), p(-20, 64, -4), 80)]),
    "hal4_eerste_koning": (BOX, 1, "vergeten", [(p(10, 26, 6), p(90, 120, 0), 78)]),
    "hal4_hiel": (BOX, 1, "vergeten", [(p(-4, 40, -22), p(-21.5, 30.5, -44), 60)]),
    "hal4_stele": (BOX, 1, "vergeten", [(p(-104, 17, 8), p(-104, 18, 24), 60)]),
    "hal4_keukentje": (BOX, 1, "vergeten", [(p(137, 17.6, 3), p(160, 16, -2), 75)]),
    "hal4_poort": (BOX, 1, "vergeten", [(p(84, 25, 44), p(70, 26, 62), 70)]),
    "hal4_ek_zij": (BOX, 1, "vergeten", [(p(60, 90, -78), p(90, 100, 0), 70)]),
    "hal4_koning_vi": (BOX, 1, "vergeten", [(p(-104, 30, -12), p(-104, 80, 55), 70)]),
    "hal4_schaal": (BOX, 1, "vergeten", [(p(59.5, 180.2, 0), p(-110, 70, 0), 84)]),
    "hal4_koningen": (BOX, 1, "vergeten", [(p(-30, 40, 0), p(-104, 90, 60), 76)]),
})

BELICHT = 1.9          # the approved renders' exposure for this hall (renders-holleberg/_bron/binnen.py BELICHT)


def foto(naam, uit, klad):
    """foto10.foto with the approved renders' exposure (na=belicht) and the hall's own shots."""
    import json
    import subprocess
    import tempfile
    import numpy as np
    box, S, licht, shots = FO.SHOTS[naam]
    v, pal, lampen = FO.laad(box, S)
    x1, z1, x2, z2, y1, y2 = box
    o = np.array([x1, y1, z1], float)

    def sc(q):
        return tuple(float(t) for t in (o + (np.array(q, float) - o) / S))
    sh = [dict(naam=naam, pos=sc(a), kijk=sc(k), fov=f, na=dict(belicht=BELICHT)) for (a, k, f) in shots]
    lp = [(*sc(l[:3]), l[3], l[4], l[5], l[6] / S) for l in lampen]
    f = tempfile.NamedTemporaryFile(suffix=".npz", delete=False)
    f.close()
    np.savez(f.name, v=v, pal=np.array(pal), o=o, lampen=np.array(lp, float).reshape(-1, 7),
             meta=json.dumps(dict(shots=sh, uit=uit, klad=klad, licht=licht)))
    env = dict(os.environ, RIDTHREADS="6", RIDTMP=os.environ.get("RIDTMP") or os.path.join(tempfile.gettempdir(), "z10foto"))
    os.makedirs(env["RIDTMP"], exist_ok=True)
    print("hal_4_foto %s: volume %s, %d lamps" % (naam, v.shape, len(lampen)), flush=True)
    try:
        subprocess.run([sys.executable, FO.__file__, "--kind", f.name], check=True, env=env, cwd=FO.BRON)
    finally:
        os.remove(f.name)


if __name__ == "__main__":
    a = [q for q in sys.argv[1:] if not q.startswith("--")]
    os.makedirs(a[0], exist_ok=True)
    for n in a[1:] or [k for k in FO.SHOTS if k.startswith("hal4")]:
        foto(n, os.path.abspath(a[0]), "--klad" in sys.argv)
