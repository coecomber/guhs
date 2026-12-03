"""Zone 10 hall slice 1: pictures of Onderdak, the gate mouth and gallery 1-2 with the ray tracer of the approved renders
(renders-holleberg/_bron, own process, like foto10.py of the land slice). Reads the WRITTEN tiles, or a window saved by
hal_1.py --npz. Lanterns, campfires, shroomlights and the hidden light blocks become point lights.

python tools/vadsrijk/zone10/hal_1_foto.py <out map> [--klad] [--npz file] [name ...]
names: breed (= the approved hal1_onderdak camera), oog (= hal1_ooghoogte), poortmond, galerij, terras
"""
import json
import os
import subprocess
import sys
import tempfile

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import hal_1_kit as K  # noqa: E402
import foto10 as F10  # noqa: E402

GLOED = {"minecraft:lantern": ((2.6, 1.6, .55), 15), "minecraft:campfire": ((3.0, 1.5, .4), 16), "minecraft:shroomlight": ((2.6, 1.55, .62), 15),
         "minecraft:light": ((1.6, 1.2, .7), 9), "minecraft:end_rod": ((1.6, 1.6, 1.6), 10), "minecraft:candle": ((1.4, .9, .4), 5),
         "minecraft:smoker": ((2.0, 1.0, .3), 8), "minecraft:blast_furnace": ((2.0, 1.0, .3), 8)}
BOX = (5096, -2524, 5344, -2226, 60, 172)


def cam_h(a, y, b):
    x, z = K.hw(a, b)
    return (x, y, z)


def cam_g(a, y, b):
    x, z = K.gw(a, b)
    return (x, y, z)


SHOTS = {
    # the approved render cameras (renders-holleberg/_bron/binnen.py), hall frame (a, y, b)
    "breed": (cam_h(-64, 114, -8), cam_h(50, 84, 8), 84),
    "oog": (cam_h(-60, 77.6, -12), cam_h(40, 88, 6), 76),
    "poortmond": (cam_g(-36, 82, 4), cam_g(30, 84, 0), 70),
    "galerij": ((5246, 72, -2500), (5243, 78, -2440), 72),
    "galerij_noord": ((5247, 80, -2448), (5240, 66, -2500), 74),
    "terras": (cam_h(-20, 92, -40), cam_h(10, 86, 44), 78),
}


def laad(npz):
    x1, z1, x2, z2, y1, y2 = BOX
    if npz:
        d = np.load(npz)
        o = d["o"]
        v = d["v"][x1 - o[0]:x2 - o[0], y1 - o[1]:y2 - o[1], z1 - o[2]:z2 - o[2]]
        pal = [str(s) for s in d["pal"]]
    else:
        v, pal, _ = F10.laad(BOX, 1)
    lampen = []
    for i, s in enumerate(pal):
        n = s.split("[")[0]
        if n not in GLOED or ("lit=false" in s):
            continue
        q = np.argwhere(v == i)
        for (a, b, c) in q:
            lampen.append((a + x1 + .5, b + y1 + .5, c + z1 + .5, n))
    uit = []
    if lampen:
        P = np.array([l[:3] for l in lampen])
        soort = np.array([l[3] for l in lampen])
        for n in np.unique(soort):
            q = P[soort == n]
            key = np.floor(q / 6).astype(int)
            _, inv = np.unique(key, axis=0, return_inverse=True)
            inv = inv.ravel()
            kl, R = GLOED[n]
            for g in range(inv.max() + 1):
                w = q[inv == g]
                c = w.mean(0)
                f = 1.6 * min(len(w), 6) ** .5
                uit.append((float(c[0]), float(c[1]), float(c[2]), kl[0] * f, kl[1] * f, kl[2] * f, R))
    # the renderer does not draw invisible light blocks: make them air
    for i, s in enumerate(pal):
        if s.split("[")[0] == "minecraft:light":
            v = np.where(v == i, 0, v)
    return v.astype(np.uint16), pal, uit


def foto(namen, uit, klad, npz):
    v, pal, lampen = laad(npz)
    x1, z1, x2, z2, y1, y2 = BOX
    o = np.array([x1, y1, z1], float)
    sh = [dict(naam="hal1_" + n, pos=tuple(float(q) for q in SHOTS[n][0]), kijk=tuple(float(q) for q in SHOTS[n][1]), fov=SHOTS[n][2]) for n in namen]
    f = tempfile.NamedTemporaryFile(suffix=".npz", delete=False)
    f.close()
    np.savez(f.name, v=v, pal=np.array(pal), o=o, lampen=np.array(lampen, float).reshape(-1, 7),
             meta=json.dumps(dict(shots=sh, uit=uit, klad=klad, licht="onderdak")))
    env = dict(os.environ, RIDTHREADS="4", RIDTMP=os.environ.get("RIDTMP") or os.path.join(tempfile.gettempdir(), "z10hal1foto"))
    os.makedirs(env["RIDTMP"], exist_ok=True)
    print(f"hal1 foto: volume {v.shape}, {len(lampen)} lamps, {namen}", flush=True)
    try:
        subprocess.run([sys.executable, F10.__file__, "--kind", f.name], check=True, env=env, cwd=F10.BRON)
    finally:
        os.remove(f.name)


def main():
    args = sys.argv[1:]
    klad = "--klad" in args
    npz = ""
    if "--npz" in args:
        npz = args[args.index("--npz") + 1]
        args.remove("--npz")
        args.remove(npz)
    a = [q for q in args if not q.startswith("--")]
    os.makedirs(a[0], exist_ok=True)
    foto(a[1:] or list(SHOTS), os.path.abspath(a[0]), klad, npz)


if __name__ == "__main__":
    main()
