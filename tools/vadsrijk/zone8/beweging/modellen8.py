"""Zone 8, slice beweging: makes the client voxel models (assets/guhs/vadsrijk/z8/*.vox) and the track data
(data/guhs/vadsrijk/z8/banen.json) of feature/vadsrijk/zone8/beweging. Run once by hand when a source changes (NOT from make_resources:
the sources live outside this repo):

    python modellen8.py <MineScapeStory map> [burchtz-worktree] [burchtn-worktree]

Sources: renders-ridders/_bron/das.py burcht_b(rijdend=True) (the driving castle), burchtz tools/vadsrijk/zone8/burcht_das.py (the castle
as it stands on the map), burchtn burcht_zwaan.tuinzwaan (the garden swans), guhs_vw_tools/z8_burchtn_beelden/lijsten_{zwaan,hert}.json.

.vox = gzip of big-endian: int version 1, int n palette, n x utf (block state string, "~" = filler that is never drawn: the inside),
int m, m x (short x, short y, short z, short palette). Only blocks that touch the outside are kept, plus the filler behind them.
"""
import gzip
import io
import json
import math
import os
import struct
import subprocess
import sys

import numpy as np

sys.dont_write_bytecode = True
HIER = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HIER, "..", "..", "..", ".."))
MSS = os.path.abspath(sys.argv[1] if len(sys.argv) > 1 else os.path.join(REPO, ".."))
BZ = os.path.abspath(sys.argv[2] if len(sys.argv) > 2 else os.path.join(MSS, "guhs_vw_z8_burchtz"))
BN = os.path.abspath(sys.argv[3] if len(sys.argv) > 3 else os.path.join(MSS, "guhs_vw_z8_burchtn"))
UIT = os.path.join(REPO, "src/main/resources/assets/guhs/vadsrijk/z8")
DATA = os.path.join(REPO, "src/main/resources/data/guhs/vadsrijk/z8")


def buiten(vol):
    """Air reachable from outside (6-neighbour flood by numpy dilation)."""
    b = np.zeros_like(vol)
    b[0], b[-1], b[:, 0], b[:, -1], b[:, :, 0], b[:, :, -1] = (True,) * 6
    b &= ~vol
    while True:
        n = b.copy()
        for ax in range(3):
            for s in (1, -1):
                q = np.roll(b, s, axis=ax)
                sl = [slice(None)] * 3
                sl[ax] = 0 if s == 1 else -1
                q[tuple(sl)] = False
                n |= q
        n &= ~vol
        if (n == b).all():
            return b
        b = n


def buur(m):
    n = np.zeros_like(m)
    for ax in range(3):
        for s in (1, -1):
            q = np.roll(m, s, axis=ax)
            sl = [slice(None)] * 3
            sl[ax] = 0 if s == 1 else -1
            q[tuple(sl)] = False
            n |= q
    return n


def schrijf(naam, v, pal, o, masker=None):
    """v = ids (0 air), o = world coordinate of cell 0 relative to the model's own origin."""
    v = np.pad(v, 1)
    o = tuple(k - 1 for k in o)
    vol = v > 0
    b = buiten(vol)
    rand = vol & buur(b)
    if masker is not None:
        rand &= np.pad(masker, 1)
    # every cell next to a kept block that is not outside air and not kept itself is filler (so no inner faces are drawn)
    vul = buur(rand) & ~b & ~rand
    ids = sorted(set(v[rand].tolist()))
    strs = [pal[i] for i in ids] + ["~"]
    idx = {k: n for n, k in enumerate(ids)}
    cel = [(p, idx[v[tuple(p)]]) for p in np.argwhere(rand)] + [(p, len(ids)) for p in np.argwhere(vul)]
    f = io.BytesIO()
    f.write(struct.pack(">ii", 1, len(strs)))
    for s in strs:
        e = s.encode()
        f.write(struct.pack(">H", len(e)) + e)
    f.write(struct.pack(">i", len(cel)))
    for p, i in cel:
        f.write(struct.pack(">hhhh", int(p[0] + o[0]), int(p[1] + o[1]), int(p[2] + o[2]), i))
    os.makedirs(UIT, exist_ok=True)
    with open(os.path.join(UIT, naam + ".vox"), "wb") as g:
        g.write(gzip.compress(f.getvalue(), 9, mtime=0))
    w = np.argwhere(rand) + np.array(o)
    print(naam, "blocks", int(rand.sum()), "filler", int(vul.sum()), "palette", len(strs), "box", w.min(0).tolist(), w.max(0).tolist(),
          os.path.getsize(os.path.join(UIT, naam + ".vox")) // 1024, "KB", flush=True)


def rijdend():
    """The driving castle (origin = centre of the footprint, y 0 = the ground), the wheels apart."""
    sys.path.insert(0, os.path.join(MSS, "renders-ridders", "_bron"))
    import rkit as K
    import das as D
    W = K.Wereld(-80, -60, 80, 60, -6, 150)
    echt = D.wiel
    D.wiel = D.B.wolk = lambda *a, **k: None          # (the smoke is particles)
    D.burcht_b(W, 0, 0, 0, True)
    D.wiel = echt
    schrijf("das_rijdt", W.v, W.pal, W.o)
    W = K.Wereld(-16, -16, 16, 16, -16, 16)
    echt(W, 0, 0, 0, 9, "z", 3)
    schrijf("das_wiel", W.v, W.pal, W.o)


def staand():
    """The castle as it stands on the map (origin = (5650, 76, -270)), skirt and the rest in two files."""
    sys.path[:0] = [os.path.join(BZ, "tools/vadsrijk/zone8/kit"), os.path.join(BZ, "tools/vadsrijk/zone8")]
    import adapter as A  # noqa: F401  (kit of burchtz)
    import burcht_das as D
    W = A.Venster(5560, -340, 5740, -200, 70, 190)
    D.buitenkant(W)
    D.gevel(W)
    D.binnen(W)
    D.dakterrassen(W)
    D.achterkant(W)
    x = np.arange(W.s[0])[:, None, None] + W.o[0] - D.CX
    y = np.arange(W.s[1])[None, :, None] + W.o[1] - D.G
    z = np.arange(W.s[2])[None, None, :] + W.o[2] - D.CZ
    v = W.v.copy()
    v[np.broadcast_to((y < 0) | (np.abs(z) > 46) | (x < -60) | (x > 46), v.shape)] = 0
    o = (W.o[0] - D.CX, W.o[1] - D.G, W.o[2] - D.CZ)
    rok = np.broadcast_to((y >= 0) & (y < D.HROK) & (x > -38), v.shape)
    schrijf("das_staat", v, W.pal, o, ~rok)
    schrijf("das_rok", v, W.pal, o, rok)


def zwanen():
    sys.path[:0] = [os.path.join(BN, "tools/vadsrijk/zone8/kit"), os.path.join(BN, "tools/vadsrijk/zone8")]
    import adapter as A
    import burcht_zwaan as Z
    for naam, L, wat, kroon in (("zwaan_toren", 19, "toren", False), ("zwaan_tuin", 19, "tuin", False), ("zwaan_prieel", 19, "prieel", False), ("zwaan_rit", 12, None, True)):
        W = A.Venster(-40, -40, 40, 40, 40, 110)
        if wat is None:
            Z.F.reuzenzwaan(W, 0, 0, 62, L, 0, kroon=kroon)
        else:
            Z.tuinzwaan(W, 0, 0, 0, L, wat, kroon=kroon)
        # origin = the middle of the swan on the water line (62.9); forward = +x
        schrijf(naam, W.v, W.pal, (W.o[0], W.o[1] - 63, W.o[2]))


def banen():
    zw = json.load(open(os.path.join(MSS, "guhs_vw_tools/z8_burchtn_beelden/lijsten_zwaan.json")))
    he = json.load(open(os.path.join(MSS, "guhs_vw_tools/z8_burchtn_beelden/lijsten_hert.json")))
    r = lambda pts: [[round(c, 2) for c in p] for p in pts]
    uit = {"banen": {}, "plekken": {}}
    B = uit["banen"]
    rond = [b for b in zw["beweging"] if b["wat"] == "rondvaart"][0]["punten"]
    B["rondvaart"] = dict(soort="zwaan", punten=r(rond), uit="z8_steiger")
    for b in he["beweging"]:
        if b["wat"] == "glijbaan":
            B[b["naam"][3:]] = dict(soort="glij", punten=r(b["punten"]), uit=b["naam"] + "_uit")
        elif b["wat"] == "kabelbaan" and "van" in b:
            a, c, n = b["van"], b["naar"], 24
            pts = [[a[i] + (c[i] - a[i]) * k / n for i in range(3)] for k in range(n + 1)]
            for k in range(n + 1):
                t = k / n
                pts[k][1] = b["kabel_y"] - b["zak"] * 4 * t * (1 - t)
            B[b["naam"][3:]] = dict(soort="kabel", punten=r(pts), uit=b["naam"] + "_uit")
        elif b["wat"] == "kabelbaan":
            P, pts = b["punten"], []
            for i in range(len(P) - 1):
                n = max(6, int(math.dist(P[i], P[i + 1]) / 5))
                zak = math.dist(P[i], P[i + 1]) * .035
                for k in range(n):
                    t = k / n
                    q = [P[i][j] + (P[i + 1][j] - P[i][j]) * t for j in range(3)]
                    q[1] -= zak * 4 * t * (1 - t)
                    pts.append(q)
            pts.append(P[-1])
            B[b["naam"][3:]] = dict(soort="kabel", punten=r(pts), masten=r(P[1:]), uit="z8_lange_baan_eind")
    for d in (zw, he):
        for k in ("z8_steiger", "z8_puzzel_zwaan", "z8_puzzel_hert", "z8_vliegbaan_1", "z8_vliegbaan_1_uit", "z8_vliegbaan_2", "z8_vliegbaan_2_uit",
                  "z8_vliegbaan_3", "z8_vliegbaan_3_uit", "z8_lange_baan", "z8_tuin_1", "z8_tuin_2", "z8_tuin_3", "z8_tuin_4", "z8_zwaan_rond"):
            if k in d["ankers"]:
                a = d["ankers"][k]
                uit["plekken"][k] = list(a["p"]) + [a["yaw"]]
    uit["plekken"]["z8_lange_baan_eind"] = [5056, 70, -440, 247]   # wereld's flat 9 x 9 (poi8), facing the field
    os.makedirs(DATA, exist_ok=True)
    with open(os.path.join(DATA, "banen.json"), "w", encoding="utf-8", newline="") as f:
        json.dump(uit, f, separators=(",", ":"))
    print("banen", {k: len(v["punten"]) for k, v in B.items()}, len(uit["plekken"]), "plekken")


if __name__ == "__main__":
    wat = os.environ.get("Z8DEEL")
    if wat:
        globals()[wat]()
    else:                                # (the kits share module names: every part in its own process)
        for d in ("rijdend", "staand", "zwanen", "banen"):
            subprocess.run([sys.executable, "-B", os.path.abspath(__file__), MSS, BZ, BN], env=dict(os.environ, Z8DEEL=d), check=True)
