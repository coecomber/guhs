"""Zone 10 hall 2 De Glimgrot (slice hal2): pictures of the WRITTEN tiles with the land's ray tracer (foto10.py, the renderer of
the approved renders), my glowing blocks as point lights. Output: renders-holleberg/bouw/hal2_<shot>.png (next to the approved
renders-holleberg/hal2_glimgrot.png).

python tools/vadsrijk/zone10/hal_2_foto.py [--klad] [shot ...]      shots: wijd, woud, waterval, steiger
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import foto10 as F  # noqa: E402

UIT = os.path.abspath(os.path.join(HIER, "..", "..", "..", "..", "renders-holleberg", "bouw"))
F.GLOED.update({
    "guhs:geestpaddenstoel_hoed": ((.9, 2.3, 2.4), 22), "guhs:guhpaddenstoel_hoed": ((2.2, 1.0, 1.8), 12),
    "guhs:gloeibladeren_cyaan": ((.9, 2.3, 2.4), 22), "guhs:glimmos": ((1.2, 2.0, 1.0), 12), "guhs:glimpaddenstoel": ((.8, 2.0, 2.2), 14),
    "minecraft:ochre_froglight": ((2.6, 2.0, .9), 28), "minecraft:lantern": ((2.6, 1.7, .8), 26), "minecraft:campfire": ((3.0, 1.6, .6), 30),
    "minecraft:soul_lantern": ((.7, 1.6, 2.2), 16), "minecraft:sea_pickle": ((1.0, 2.2, 1.6), 14),
    "minecraft:light": ((.7, .7, .65), 12), "guhs:pp_waterval": ((.5, .9, 1.2), 6),
})
BOX = (5090, -2840, 5400, -2490, 40, 186)
SHOTS = {
    "wijd": [((5246, 74, -2512), (5232, 72, -2690), 82)],
    "woud": [((5180, 64, -2702), (5197, 70, -2760), 80)],
    "waterval": [((5184, 64, -2670), (5138, 78, -2660), 74)],
    "steiger": [((5262, 64, -2528), (5268, 59, -2580), 80)],
}


def main():
    klad = "--klad" in sys.argv
    namen = [a for a in sys.argv[1:] if not a.startswith("--")] or list(SHOTS)
    for n in namen:
        F.SHOTS["hal2_" + n] = (BOX, 1, "glimgrot", SHOTS[n])
        F.foto("hal2_" + n, UIT, klad)


if __name__ == "__main__":
    main()
