"""Zone 10 hal 5: pictures of the WRITTEN tiles of De Kristalkathedraal with the land's render pipeline (foto10: the ray tracer of the
approved renders, renders-holleberg/_bron), next to the approved hal5_kristalkathedraal.png / hal5_ooghoogte.png.

python tools/vadsrijk/zone10/hal_5_foto.py [--klad] [name ...]      -> renders-holleberg/bouw/hal5_<name>.png
names: breed (wide, from above the south rim), ooghoogte (on the heart bridge, 1.6 above the deck), balkon (from Het Hartbalkon),
       nis (De Kristalreus' bed and the Kristalstemmen stage), vuur (Het Laatste Kampvuur in gallery 5-6)
One heavy process at a time (the volume is ~60 M cells).
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import foto10 as F  # noqa: E402

UIT = os.path.abspath(os.path.join(F.ROOT, "..", "renders-holleberg", "bouw"))
BOX = (4840, -3460, 5320, -3090, 0, 262)
SHOTS = {
    "breed": [((5070.5, 150, -3168), (5091.5, 104, -3300), 80)],
    "ooghoogte": [((5091.5, 71.6, -3196), (5091.5, 92, -3282), 74)],
    "balkon": [((4996.5, 157.2, -3266.5), (5091.5, 118, -3281), 72)],
    "nis": [((4975, 84, -3168), (4925, 72, -3215), 72)],
    "vuur": [((5255.1, 77.4, -3195.1), (5269.2, 75, -3199.7), 70)],
}
EXTRA_GLOED = {"minecraft:lantern": ((2.6, 1.7, .7), 14), "minecraft:campfire": ((3.0, 1.6, .5), 16),
               "minecraft:glow_lichen": ((.9, 1.4, 1.0), 6)}


def main():
    klad = "--klad" in sys.argv
    namen = [q for q in sys.argv[1:] if not q.startswith("--")] or list(SHOTS)
    F.GLOED.update(EXTRA_GLOED)
    os.makedirs(UIT, exist_ok=True)
    for n in namen:
        F.SHOTS["hal5_" + n] = (BOX, 1, "kathedraal", SHOTS[n])
        F.foto("hal5_" + n, UIT, klad)


if __name__ == "__main__":
    main()
