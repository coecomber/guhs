"""Zone 10 halls 6 + 7 (slice hal67): pictures of the WRITTEN tiles with the land's ray tracer (foto10), our own shots.

python tools/vadsrijk/zone10/hal_6_foto.py <out map> [--klad] [name ...]
names: hal6_breed, hal6_kade, hal6_meterzaal, hal6_duimtuintje, hal7_breed, hal7_poort, hal7_plein
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import foto10 as F  # noqa: E402

B6 = (5268, -3292, 5492, -2992, 18, 200)
B7 = (5440, -3080, 5760, -2840, 80, 200)
F.GLOED["minecraft:light"] = ((1.25, 1.25, 1.35), 16)      # the invisible route light (level 9..13) as a soft lamp
F.GLOED["minecraft:campfire"] = ((2.6, 1.4, .5), 20)
F.SHOTS.update({
    "hal6_breed": (B6, 1, "pers", [((5326, 138, -3074), (5383, 122, -3156), 84)]),
    "hal6_gevel": (B6, 1, "pers", [((5297, 100, -3150), (5381, 136, -3146), 86)]),
    "hal6_kade": (B6, 1, "pers", [((5300, 81, -3128), (5340, 86, -3150), 78)]),
    "hal6_meterzaal": (B6, 1, "pers", [((5411, 98, -3149), (5389, 108, -3155), 80)]),
    "hal6_buitenwerken": (B6, 1, "pers", [((5430, 108, -3236), (5392, 98, -3196), 80)]),
    "hal6_duimtuintje": (B6, 1, "pers", [((5434, 97.6, -3193), (5443, 95.5, -3197), 80)]),
    "hal6_gracht": (B6, 1, "pers", [((5324, 35, -3140), (5330, 31, -3190), 80)]),
    "hal7_breed": (B7, 1, "poort", [((5500, 104, -3000), (5640, 100, -2930), 74)]),
    "hal7_poort": (B7, 1, "poort", [((5600, 92, -2935), (5645, 100, -2929), 76)]),
    "hal7_plein": (B7, 1, "buiten", [((5740, 104, -2880), (5650, 100, -2930), 72)]),
})


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "--kind":
        F.kind(sys.argv[2])
    else:
        a = [q for q in sys.argv[1:] if not q.startswith("--")]
        klad = "--klad" in sys.argv
        os.makedirs(a[0], exist_ok=True)
        for n in a[1:]:
            F.foto(n, os.path.abspath(a[0]), klad)
