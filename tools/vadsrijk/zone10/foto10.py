"""Zone 10 + 11 land slice: pictures of the WRITTEN tiles with the ray tracer of the approved renders (renders-holleberg/_bron,
own process: its module names clash), the worktree's own textures first. Glowing blocks and lava get point lights.

python tools/vadsrijk/zone10/foto10.py <out map> [--klad] name ...
names: berg_west, hal1, hal5, keizerrijk, grenspoort, hal2
"""
import json
import os
import subprocess
import sys
import tempfile

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
BRON = os.path.abspath(os.path.join(ROOT, "..", "renders-holleberg", "_bron"))
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "audit"))

GLOED = {"minecraft:shroomlight": ((2.6, 1.55, .62), 30), "minecraft:pearlescent_froglight": ((2.4, 1.2, 2.2), 60),
         "minecraft:sea_lantern": ((1.3, 1.8, 2.3), 30), "minecraft:verdant_froglight": ((1.4, 2.2, 1.2), 28),
         "minecraft:lava": ((4.0, 1.35, .25), 110)}
# name: (box x1 z1 x2 z2 y1 y2, scale, light, shots [(pos, look, fov)])
SHOTS = {
    "berg_west": ((4560, -3760, 5880, -2080, 40, 320), 2, "buiten", [((4310, 300, -2350), (5150, 170, -2900), 58)]),
    "keizerrijk": ((5440, -4040, 6880, -2440, 40, 320), 2, "buiten", [((5560, 330, -2760), (6300, 110, -3500), 62)]),
    "hal1": ((5100, -2480, 5400, -2240, 60, 180), 1, "onderdak", [((5195, 82, -2300), (5300, 95, -2400), 80)]),
    "hal5": ((4820, -3480, 5360, -3060, 0, 270), 1, "kathedraal", [((5105, 74, -3118), (5085, 60, -3300), 82)]),
    "hal2": ((5080, -2800, 5400, -2480, 40, 190), 1, "glimgrot", [((5235, 66, -2512), (5245, 58, -2690), 80)]),
    "grenspoort": ((5440, -3060, 5820, -2780, 60, 200), 1, "buiten", [((5760, 120, -2860), (5600, 110, -2950), 70)]),
}


def laad(box, S):
    import tegellezer as TL
    x1, z1, x2, z2, y1, y2 = box
    pal, idx = ["minecraft:air"], {"minecraft:air": 0}
    nx, ny, nz = (x2 - x1) // S, (y2 - y1) // S, (z2 - z1) // S
    v = np.zeros((nx, ny, nz), np.uint16)
    lampen = []
    for tx in range(x1 // 64, (x2 - 1) // 64 + 1):
        for tz in range(z1 // 64, (z2 - 1) // 64 + 1):
            p = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels", f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                continue
            tp, (xs, ys, zs, st) = TL.lees(p)
            ids = np.array([idx.setdefault(s, len(idx)) for s in tp], np.uint16)
            for s in tp:
                if s not in pal:
                    pal.append(s)
            wx, wz = xs + tx * 64, zs + tz * 64
            ok = (wx >= x1) & (wx < x2) & (wz >= z1) & (wz < z2) & (ys >= y1) & (ys < y2)
            wx, wy, wz, st = wx[ok], ys[ok], wz[ok], st[ok]
            # glowing blocks -> lamps (merged per 12 blocks later)
            for i, s in enumerate(tp):
                n = s.split("[")[0]
                if n in GLOED:
                    m = st == i
                    if m.any():
                        sel = np.nonzero(m)[0][:: (6 if n == "minecraft:lava" else 1)]
                        for j in sel:
                            lampen.append((float(wx[j]) + .5, float(wy[j]) + (1.2 if n == "minecraft:lava" else .5), float(wz[j]) + .5, n))
            # downsample: the highest non-air of each S x S x S cell wins (a 1-block skin stays closed)
            i, j, k = (wx - x1) // S, (wy - y1) // S, (wz - z1) // S
            ok = (i < nx) & (j < ny) & (k < nz)
            orde = np.argsort(wy[ok], kind="stable")
            v[i[ok][orde], j[ok][orde], k[ok][orde]] = ids[st[ok]][orde]
    pal = [None] * len(idx)
    for s, q in idx.items():
        pal[q] = s
    # merge lamps
    uit = []
    if lampen:
        P = np.array([l[:3] for l in lampen])
        soort = np.array([l[3] for l in lampen])
        for n in np.unique(soort):
            q = P[soort == n]
            key = np.floor(q / 12).astype(int)
            _, inv = np.unique(key, axis=0, return_inverse=True)
            inv = inv.ravel()
            kl, R = GLOED[n]
            for g in range(inv.max() + 1):
                w = q[inv == g]
                c = w.mean(0)
                f = 2.2 * min(len(w), 9) ** .5
                uit.append((float(c[0]), float(c[1]), float(c[2]), kl[0] * f, kl[1] * f, kl[2] * f, R))
    return v, pal, uit


def foto(naam, uit, klad):
    box, S, licht, shots = SHOTS[naam]
    v, pal, lampen = laad(box, S)
    x1, z1, x2, z2, y1, y2 = box
    o = np.array([x1, y1, z1], float)

    def sc(p):
        return tuple(float(q) for q in (o + (np.array(p, float) - o) / S))
    sh = [dict(naam=naam, pos=sc(p), kijk=sc(k), fov=f) for (p, k, f) in shots]
    if naam == "hal5":                 # the Bergeshart placeholder on the pillar: the main light of the hall (render: pink heart)
        lampen.append((5091.5, 80.0, -3267.5, 9.0, 4.0, 8.0, 320))
    lp = [(*sc(l[:3]), l[3], l[4], l[5], l[6] / S) for l in lampen]
    f = tempfile.NamedTemporaryFile(suffix=".npz", delete=False)
    f.close()
    np.savez(f.name, v=v, pal=np.array(pal), o=o, lampen=np.array(lp, float).reshape(-1, 7),
             meta=json.dumps(dict(shots=sh, uit=uit, klad=klad, licht=licht)))
    env = dict(os.environ, RIDTHREADS="4", RIDTMP=os.environ.get("RIDTMP") or os.path.join(tempfile.gettempdir(), "z10foto"))
    os.makedirs(env["RIDTMP"], exist_ok=True)
    print(f"foto10 {naam}: volume {v.shape}, {len(lampen)} lamps", flush=True)
    try:
        subprocess.run([sys.executable, os.path.abspath(__file__), "--kind", f.name], check=True, env=env, cwd=BRON)
    finally:
        os.remove(f.name)


def kind(pad):
    sys.path[:] = [BRON] + [p for p in sys.path if os.path.abspath(p or ".") != HIER]
    import rkit as K
    import hkit as H

    class Map:
        def read(self, p):
            return open(os.path.join(ROOT, "src", "main", "resources", p), "rb").read()
    R_ = K.V.res()[0]
    namen = set()
    for m in ("assets/guhs/blockstates", "assets/guhs/models", "assets/guhs/textures/block"):
        for d, _, ff in os.walk(os.path.join(ROOT, "src", "main", "resources", m)):
            r = os.path.relpath(d, os.path.join(ROOT, "src", "main", "resources")).replace(os.sep, "/")
            namen |= {r + "/" + q for q in ff}
    R_.zips.insert(0, Map())
    R_.names.insert(0, namen)
    d = np.load(pad)
    m = json.loads(str(d["meta"]))
    W = K.Wereld(0, 0, 1, 1, 0, 1)
    W.o, W.v = tuple(float(q) for q in d["o"]), d["v"].copy()
    W.s = W.v.shape
    W.pal = [str(s) for s in d["pal"]]
    W.idx = {s: i for i, s in enumerate(W.pal)}
    for s in m["shots"]:
        for k in ("pos", "kijk"):
            s[k] = tuple(s[k])
    if m["licht"] == "buiten":
        L = dict(K.LICHT, nevel=.10, neveld=3000, zonkl=(.92, .86, .76), amb=(.46, .48, .54))
    else:
        import binnen as BI
        L = dict(BI.hal_licht(m["licht"]))
    lp = os.path.join(K.TMP, "z10_%d_lampen.txt" % os.getpid())
    with open(lp, "w") as f:
        for q in d["lampen"]:
            f.write("%.2f %.2f %.2f %.4f %.4f %.4f %.1f\n" % tuple(q))
    if len(d["lampen"]):
        L["lampen"] = lp
    for s in m["shots"]:
        s["licht"] = dict(L)
    K.opname(W, "z10_%d" % os.getpid(), m["shots"], b=1600, h=900, spp=(6 if m["klad"] else 14), licht=L, klad=m["klad"], uitmap=m["uit"])


def main():
    a = [q for q in sys.argv[1:] if not q.startswith("--")]
    klad = "--klad" in sys.argv
    os.makedirs(a[0], exist_ok=True)
    for n in a[1:] or list(SHOTS):
        foto(n, os.path.abspath(a[0]), klad)


if __name__ == "__main__":
    if sys.argv[1] == "--kind":
        kind(sys.argv[2])
    else:
        main()
