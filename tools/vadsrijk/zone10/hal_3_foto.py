"""Zone 10, hall 3 Dieptal: pictures of the WRITTEN tiles with foto10 (the land's ray tracer of the approved renders), lanterns, campfires and the
hidden light blocks as point lights too.

python tools/vadsrijk/zone10/hal_3_foto.py [--klad] [name ...]   -> renders-holleberg/bouw/hal3_<name>.png
names: breed (wide, from the south shelf like the approved render), ooghoogte (eye level at the ploeghuis), put (De Put, the tower, Schacht
Nul), gelukswand (inside the ploeghuis), top (De Platte Top with the shaft house and the thumbprint)
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import foto10 as F  # noqa: E402

UIT = os.path.abspath(os.path.join(F.ROOT, "..", "renders-holleberg", "bouw"))
HAL = (5016, -3140, 5272, -2776, 20, 200)
F.GLOED.update({
    "minecraft:lantern": ((2.4, 1.45, .55), 16),
    "minecraft:campfire": ((2.8, 1.4, .45), 18),
    "minecraft:light": ((1.1, .95, .75), 15),
    "minecraft:blast_furnace": ((2.0, 1.0, .4), 10),
})
F.SHOTS.update({
    "hal3_breed": (HAL, 1, "dieptal", [((5176, 126, -2846), (5122, 46, -2990), 78)]),
    "hal3_ooghoogte": (HAL, 1, "dieptal", [((5192, 84.6, -2925), (5120, 74, -2958), 76)]),
    "hal3_put": (HAL, 1, "dieptal", [((5150, 37, -2950), (5110, 56, -3010), 80)]),
    "hal3_gelukswand": ((5190, -2975, 5230, -2935, 76, 100), 1, "dieptal", [((5206.5, 84.2, -2950.5), (5215, 84, -2957), 74)]),
    "hal3_top": ((5020, -2960, 5140, -2840, 200, 300), 1, "buiten", [((5122, 284, -2868), (5078, 259, -2912), 72)]),
})


def main():
    klad = "--klad" in sys.argv
    namen = [q for q in sys.argv[1:] if not q.startswith("--")] or ["breed", "ooghoogte", "put", "gelukswand", "top"]
    os.makedirs(UIT, exist_ok=True)
    for n in namen:
        F.foto("hal3_" + n, UIT, klad)


if __name__ == "__main__":
    main()
