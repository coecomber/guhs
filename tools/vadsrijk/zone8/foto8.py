"""Pictures of the zone with the render kit's ray tracer.  python foto8.py <uit map> [--tegels] [--klad] name ...
From _cache/z8_wereld.npz (maak8 --npz) or, with --tegels, from the written tiles (+ the strip)."""
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
for _p in (os.path.join(HIER, "kit"), HIER):
    sys.path.insert(0, _p)
import opname  # noqa: E402

TEGELS = os.environ.get("Z8_TEGELS") or os.path.join(HIER, "..", "..", "..", "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
# name: (pos, look, fov, box x1 z1 x2 z2 or None)
S = {     # a y below 40 = that many blocks over the ground there
    "boven": ((5184, 1180, -351), (5184, 60, -352), 46, None),
    "overzicht": ((5000, 560, 620), (5160, 60, -380), 50, None),
    "noordwest": ((4480, 300, -900), (4960, 70, -480), 60, None),
    "zee": ((5050, 190, 420), (4960, 80, -120), 60, None),
    "boog": ((4546, 3, -637), (4580, 10, -642), 70, (4480, -760, 4720, -520)),
    "gewei_poort": ((4826, 3, -544), (4784, 26, -572), 80, (4600, -760, 5000, -420)),
    "laan": ((4905, 2, -495), (4960, 2, -426), 75, (4700, -700, 5200, -300)),
    "boomhut": ((4806, 4, -380), (4770, 14, -404), 65, (4650, -520, 4900, -280)),
    "honing": ((4930, 8, -224), (4968, 4, -262), 75, (4820, -400, 5100, -120)),
    "beerweg": ((4866, 2, -202), (4852, 14, -150), 80, (4700, -300, 5000, 127)),
    "beer_zee": ((4930, 84, 120), (4850, 90, -60), 75, (4600, -260, 5060, 127)),
    "kustlijn": ((5310, 26, 10), (5140, 2, 0), 65, (4900, -260, 5420, 127)),
    "wacht": ((5090, 8, -20), (5046, 100, -62), 70, (4900, -260, 5300, 127)),
    "driesprong": ((5140, 22, -200), (5192, 4, -250), 70, (5050, -400, 5300, -120)),
    "driesprong_in": ((5190, 2, -224), (5194, 3, -256), 90, (5050, -400, 5300, -120)),
    "veld": ((5060, 60, -560), (5180, 66, -405), 70, (4950, -640, 5400, -200)),
    "ruine": ((5306, 6, -246), (5330, 4, -300), 75, (5200, -400, 5460, -150)),
    "jachtbos": ((5334, 3, -176), (5328, 4, -128), 85, (5200, -260, 5460, 0)),
    "tolbrug": ((5408, 10, -372), (5440, 2, -340), 75, (5300, -480, 5600, -200)),
    "das": ((5548, 8, -292), (5650, 112, -270), 85, (5400, -420, 5800, -100)),
    "schild": ((5634, 5, -440), (5604, 3, -462), 75, (5500, -560, 5740, -340)),
    "grens": ((5754, 12, -520), (5712, 6, -570), 75, (5480, -800, 5823, -380)),
    "grens_uit": ((5722, 2, -556), (5560, 100, -660), 80, None),
    "zwaan": ((5490, 6, -520), (5540, 90, -640), 80, (5330, -832, 5800, -440)),
    "zwaan_boven": ((5430, 130, -480), (5560, 80, -660), 70, (5330, -832, 5800, -440)),
    "valk": ((5460, 96, -740), (5412, 84, -788), 70, (5240, -832, 5600, -620)),
    "valk_uit": ((5412, 2, -786), (5540, 84, -670), 85, None),
    "pension": ((5330, 5, -716), (5330, 6, -780), 80, (5200, -832, 5460, -620)),
    "boot": ((5800, 8, -640), (5755, 66, -670), 75, (5600, -800, 5823, -540)),
    "thee": ((5336, 6, -650), (5376, 68, -678), 75, (5240, -780, 5460, -560)),
    "brug_n": ((5730, 78, -790), (5672, 66, -818), 75, (5520, -832, 5823, -700)),
    "reus": ((5180, 8, -730), (5140, 2, -770), 70, (5000, -832, 5300, -600)),
    "zwaard": ((5092, 8, -616), (5060, 80, -650), 75, (4960, -760, 5200, -540)),
    "kapel": ((4908, 3, -652), (4896, 78, -676), 75, (4800, -780, 5020, -560)),
    "mol": ((5060, 5, -474), (5035, 3, -510), 75, (4960, -600, 5140, -400)),
    "strand": ((5150, 4, 10), (5200, 1, 10), 75, (5000, -160, 5380, 127)),
    "akker": ((5056, 3, -150), (5050, 1, -200), 80, (4940, -300, 5200, -60)),
    "west": ((4552, 110, -540), (4660, 80, -620), 75, (4480, -832, 4860, -380)),
    "bos": ((4862, 2, -596), (4880, 5, -640), 85, (4700, -800, 5000, -420)),
    "strook": ((4322, 34, -642), (4470, 82, -674), 62, (4288, -832, 4760, -420)),
    "hof": ((4396, 18, -672), (4420, 74, -718), 65, (4330, -800, 4540, -600)),
    "hof_in": ((4420, 2, -710), (4420, 73, -724), 95, (4330, -800, 4540, -600)),
    "knaap": ((4494, 4, -656), (4488, 3, -678), 70, (4400, -760, 4600, -560)),
    "naad_noord": ((4990, 150, -740), (5020, 70, -850), 80, None),
    "naad_oost": ((5740, 140, -440), (5830, 66, -440), 80, None),
    "naad_west": ((4450, 150, -420), (4580, 66, -460), 85, None),
}


def hoog(W, p):
    if p[1] >= 40:
        return p
    i, k = min(max(int(p[0] - W.o[0]), 0), W.s[0] - 1), min(max(int(p[2] - W.o[2]), 0), W.s[2] - 1)
    for j in range(W.s[1] - 1, 0, -1):
        n = W.pal[W.v[i, j, k]]
        if not any(q in n for q in ("air", "leaves", "bladeren", "grass[", "short_grass", "fern", "_wood", "_log")):
            return (p[0], j + W.o[1] + 1 + p[1], p[2])
    return p


def main():
    a = [q for q in sys.argv[1:] if not q.startswith("--")]
    uit, namen = a[0], a[1:] or list(S)
    if "--tegels" in sys.argv:
        import tegelwereld as TW
        W = TW.Tegels(TEGELS, 4288, -1024 if any(n.startswith("naad") for n in namen) else -832, 5888 if any(n.startswith("naad") for n in namen) else 5824, 128, 0, 250)
    else:
        class W:
            pass
        d = np.load(os.path.join(HIER, "..", "_cache", "z8_wereld.npz"))
        W.v, W.pal, W.o = d["v"], [str(q) for q in d["pal"]], tuple(int(q) for q in d["o"])
        W.s = W.v.shape
    klad = "--klad" in sys.argv
    for n in namen:
        pos, kijk, fov, doos = S[n]
        pos, kijk = hoog(W, pos), hoog(W, kijk)
        if doos is None:
            doos = (W.o[0], W.o[2], W.o[0] + W.s[0], W.o[2] + W.s[2])
        doos = (max(doos[0], W.o[0]), max(doos[1], W.o[2]), min(doos[2], W.o[0] + W.s[0]), min(doos[3], W.o[2] + W.s[2]))
        opname.foto(W, [dict(naam=n, pos=pos, kijk=kijk, fov=fov, licht=dict(nevel=.15, neveld=2600))], uit=uit, doos=doos, ydoos=(44, 250), klad=klad, b=1280 if klad else 1600, h=720 if klad else 900, spp=6 if klad else 14, threads=5)


if __name__ == "__main__":
    main()
