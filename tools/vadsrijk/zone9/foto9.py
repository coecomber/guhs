"""Pictures of zone 9 with the render kit's ray tracer, with the REAL textures of this worktree (own process: module names clash).
python foto9.py <out map> [--tegels] [--klad] name ...      (from _cache/z9_wereld.npz, or the written tiles)"""
import json
import os
import subprocess
import sys
import tempfile

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
BRON = os.path.abspath(os.path.join(ROOT, "..", "renders-ridders", "_bron"))
ALLES = (5568, -1664, 6336, -832)
# name: (pos, look, fov, box x1 z1 x2 z2 or None); a y below 40 = that many blocks over the ground there
S = {
    "vogelvlucht": ((6180, 470, -700), (5950, 72, -1215), 52, None),
    "boven": ((5952, 700, -1247.9), (5952, 60, -1248), -2.0, None),
    "oog_lint": ((5958, 1.9, -1052), (5950, 72, -1150), 78, (5860, -1300, 6060, -1030)),
    "oog_weide_links": ((5858, 1.9, -1292), (5800, 108, -1262), 78, (5700, -1400, 5930, -1160)),
    "oog_weide_rechts": ((6030, 1.9, -1318), (6090, 112, -1362), 78, (5980, -1460, 6226, -1230)),
    "oog_klif": ((5646, 1.9, -1216), (5668, 84, -1262), 80, (5600, -1340, 5740, -1140)),
    "oog_inktpot": ((6044, 1.9, -1086), (6082, 122, -1110), 82, (5980, -1180, 6190, -1030)),
    "oog_legger": ((5960, 1.9, -1006), (5996, 73, -984), 80, (5900, -1060, 6060, -930)),
    "oog_ezelsoor": ((6216, 2.5, -1046), (6190, 87, -1072), 85, (6120, -1150, 6260, -1000)),
    "oog_pad": ((6150, 1.9, -1190), (6100, 100, -1180), 80, (6020, -1290, 6226, -1100)),
    "oog_vouw": ((5926, 2, -1200), (5945, 70, -1280), 80, (5860, -1400, 6020, -1140)),
    "oog_e": ((5752, 2.2, -1398), (5700, 98, -1416), 80, (5640, -1480, 5800, -1340)),
    "inktpot": ((6040, 24, -1040), (6082, 130, -1110), 70, (5960, -1220, 6220, -1000)),
    "oog_waaier": ((5924, 1.9, -1140), (5880, 76, -1142), 85, (5840, -1210, 5960, -1070)),
    "rand0307": ((5760, 8, -1270), (5722, 97, -1300), 75, (5660, -1380, 5850, -1200)),
    "lelijk": ((5990, 120, -1140), (5895, 66, -1140), 60, (5780, -1250, 6020, -1020)),
    "ingang": ((5800, 20, -850), (5940, 80, -1050), 70, (5568, -1120, 6336, -832)),
    "dichtbij": ((5859.5, 1.7, -1284), (5850, 2, -1302), 80, (5780, -1380, 5920, -1250)),
    "toren": ((5830, 24, -1300), (5782, 118, -1362), 70, (5680, -1470, 5900, -1250)),
    "noord": ((5990, 24, -1540), (5950, 66, -1460), 75, (5860, -1580, 6060, -1380)),
    "bovenklein": ((6075, 330, -1249.9), (6075, 60, -1250), 70, (5960, -1466, 6240, -1034)),
    "bovenlinks": ((5795, 330, -1249.9), (5795, 60, -1250), 70, (5650, -1466, 5940, -1034)),
}


def hoog(W, p):
    if p[1] >= 40:
        return p
    i, k = min(max(int(np.floor(p[0] - W.o[0])), 0), W.s[0] - 1), min(max(int(np.floor(p[2] - W.o[2])), 0), W.s[2] - 1)
    for j in range(W.s[1] - 1, 0, -1):
        n = W.pal[W.v[i, j, k]]
        if not any(q in n for q in ("air", "leaves", "bladeren", "grass[", "short_grass", "spriet[", "papiertje", "fern", "_wood", "_log", "lantern", "fence")):
            return (p[0], j + W.o[1] + 1 + p[1], p[2])
    return p


def foto(W, shots, uit, doos, klad, ydoos=(40, 250), b=1600, h=900, spp=14, threads=3):
    x1, z1, x2, z2 = doos
    sl = (slice(x1 - W.o[0], x2 - W.o[0]), slice(ydoos[0] - W.o[1], ydoos[1] - W.o[1]), slice(z1 - W.o[2], z2 - W.o[2]))
    os.makedirs(uit, exist_ok=True)
    f = tempfile.NamedTemporaryFile(suffix=".npz", delete=False)
    f.close()
    np.savez(f.name, v=W.v[sl], pal=np.array(W.pal), o=np.array([x1, ydoos[0], z1]), meta=json.dumps(dict(shots=shots, uit=uit, klad=klad, b=b, h=h, spp=spp)))
    env = dict(os.environ, RIDTHREADS=str(threads), RIDTMP=os.environ.get("RIDTMP") or os.path.join(tempfile.gettempdir(), "z9foto"))
    try:
        subprocess.run([sys.executable, os.path.abspath(__file__), "--kind", f.name], check=True, env=env, cwd=BRON)
    finally:
        os.remove(f.name)


def kind(pad):
    sys.path[:] = [BRON] + [p for p in sys.path if os.path.abspath(p or ".") != HIER]
    import rkit as K

    class Map:                                                            # this worktree's assets, in front of the zip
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
    W.o, W.v = tuple(int(q) for q in d["o"]), d["v"].copy()
    W.s = W.v.shape
    W.pal = [str(s) for s in d["pal"]]

    def st(s):
        n = s.split("[")[0]
        if n.endswith("_bed") and "guhs" not in n:
            return "minecraft:%s_slab[type=bottom,waterlogged=false]" % {"red": "crimson", "white": "smooth_quartz", "yellow": "bamboo"}.get(n.split(":")[1][:-4], "red_sandstone")
        if n.endswith("wall_sign"):
            return "minecraft:oak_trapdoor[facing=%s,half=bottom,open=true,powered=false,waterlogged=false]" % s.split("facing=")[1].split(",")[0].rstrip("]")
        if n.endswith("_sign"):
            return "minecraft:oak_fence"
        if n.endswith("chest"):
            return "minecraft:barrel[facing=up,open=false]"
        if n.endswith(":decorated_pot"):
            return "minecraft:flower_pot"
        return s
    W.pal = [st(s) for s in W.pal]
    W.idx = {s: i for i, s in enumerate(W.pal)}
    for s in m["shots"]:
        for k in ("pos", "kijk"):
            s[k] = tuple(s[k])
    L = dict(K.LICHT, nevel=.12, neveld=2600, zonkl=(.88, .82, .72), amb=(.44, .47, .54))
    for s in m["shots"]:                                                  # the sun stands behind the camera, to the right
        dx, dz = s["kijk"][0] - s["pos"][0], s["kijk"][2] - s["pos"][2]
        n = (dx * dx + dz * dz) ** .5 or 1
        a = np.arctan2(-dz / n, -dx / n) + .75
        s["licht"] = dict(zon=(.62 * float(np.cos(a)), .68, .62 * float(np.sin(a))))
        if s.get("ortho"):
            s["licht"] = dict(zon=(-.24, .93, .26), nevel=0, wolk=0)
    K.opname(W, "z9_%d" % os.getpid(), m["shots"], b=m["b"], h=m["h"], spp=m["spp"], licht=L, klad=m["klad"], uitmap=m["uit"])


def main():
    a = [q for q in sys.argv[1:] if not q.startswith("--")]
    sys.path.insert(0, HIER)
    import tegelwereld9 as TW
    W = TW.Tegels(y1=0, y2=250) if "--tegels" in sys.argv else TW.Npz()
    klad = "--klad" in sys.argv
    for n in a[1:] or list(S):
        pos, kijk, fov, doos = S[n]
        foto(W, [dict(naam=n, pos=hoog(W, pos), kijk=hoog(W, kijk), fov=abs(fov), **(dict(ortho=-fov, b=1500, h=1620) if fov < 0 else {}))], a[0], doos or ALLES, klad)


if __name__ == "__main__":
    if sys.argv[1] == "--kind":
        kind(sys.argv[2])
    else:
        main()
