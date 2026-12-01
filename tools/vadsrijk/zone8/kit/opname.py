"""Pictures of a Venster with the render kit's ray tracer (renders-ridders/_bron, read only). Runs in a SEPARATE process, because the
kit there has modules with the same names (rkit, rvorm).

    import opname
    opname.foto(W, [dict(naam="x", pos=(x, y, z), kijk=(x, y, z), fov=60)], uit="C:/.../map", doos=(x1, z1, x2, z2), klad=False)
The picture shows the real blocks only (no drawn extras); beds and signs are block entities in the game, so here they are stand-ins.
"""
import json
import os
import subprocess
import sys
import tempfile

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
MSS = os.path.abspath(os.path.join(HERE, "..", "..", "..", "..", ".."))
BRON = os.environ.get("GUHS_RIDDERS_BRON") or os.path.join(MSS, "renders-ridders", "_bron")


def foto(W, shots, uit, doos=None, ydoos=None, klad=False, b=1600, h=900, spp=16, threads=6, licht=None, gras=True):
    x1, z1, x2, z2 = doos or (W.o[0], W.o[2], W.o[0] + W.s[0], W.o[2] + W.s[2])
    y1, y2 = ydoos or (W.o[1], W.o[1] + W.s[1])
    sl = (slice(max(0, x1 - W.o[0]), x2 - W.o[0]), slice(max(0, y1 - W.o[1]), y2 - W.o[1]), slice(max(0, z1 - W.o[2]), z2 - W.o[2]))
    o = [W.o[0] + sl[0].start, W.o[1] + sl[1].start, W.o[2] + sl[2].start]
    os.makedirs(uit, exist_ok=True)
    f = tempfile.NamedTemporaryFile(suffix=".npz", delete=False)
    f.close()
    np.savez(f.name, v=W.v[sl], pal=np.array(W.pal), o=np.array(o), meta=json.dumps(dict(shots=shots, uit=uit, klad=klad, b=b, h=h, spp=spp, licht=licht)))
    env = dict(os.environ, RIDTHREADS=str(threads), RIDTMP=os.environ.get("RIDTMP") or os.path.join(tempfile.gettempdir(), "z8foto"))
    try:
        subprocess.run([sys.executable, os.path.abspath(__file__), f.name], check=True, env=env, cwd=BRON)
    finally:
        os.remove(f.name)


def _kind(pad):
    sys.path[:] = [BRON] + [p for p in sys.path if os.path.abspath(p or ".") != HERE]
    import rkit as K
    d = np.load(pad)
    m = json.loads(str(d["meta"]))
    v, o = d["v"], d["o"]
    W = K.Wereld(0, 0, 1, 1, 0, 1)
    W.o, W.s, W.v = tuple(int(q) for q in o), v.shape, v.copy()
    W.pal = [str(s) for s in d["pal"]]

    def st(s):
        n = s.split("[")[0]
        if n.endswith("_bed") and "guhs" not in n:
            kl = n.split(":")[1][:-4]
            return {"red": "minecraft:crimson_slab[type=bottom,waterlogged=false]", "black": "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]",
                    "white": "minecraft:smooth_quartz_slab[type=bottom,waterlogged=false]", "yellow": "minecraft:bamboo_slab[type=bottom,waterlogged=false]",
                    }.get(kl, "minecraft:red_sandstone_slab[type=bottom,waterlogged=false]")
        if n.endswith("wall_sign"):
            fc = s.split("facing=")[1].split(",")[0].rstrip("]")
            return "minecraft:oak_trapdoor[facing=%s,half=bottom,open=true,powered=false,waterlogged=false]" % fc
        if n.endswith("_sign"):
            return "minecraft:oak_fence"
        if n.endswith(":chest") or n.endswith("trapped_chest"):
            return "minecraft:barrel[facing=up,open=false]"
        if n.endswith(":decorated_pot"):
            return "minecraft:flower_pot"
        return s
    W.pal = [st(s) for s in W.pal]
    W.idx = {s: i for i, s in enumerate(W.pal)}
    L = dict(K.LICHT, **(m["licht"] or {}))
    for s in m["shots"]:
        for k in ("pos", "kijk"):
            s[k] = tuple(s[k])
        if "licht" in s:
            s["licht"] = {k: tuple(q) if isinstance(q, list) else q for k, q in s["licht"].items()}
    L = {k: tuple(q) if isinstance(q, list) else q for k, q in L.items()}
    K.opname(W, "z8_%d" % os.getpid(), m["shots"], b=m["b"], h=m["h"], spp=m["spp"], licht=L, klad=m["klad"], uitmap=m["uit"])


if __name__ == "__main__":
    _kind(sys.argv[1])
