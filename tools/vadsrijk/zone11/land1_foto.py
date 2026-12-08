"""Zone 11 land1: pictures of ring I's written tiles (the renders' ray tracer via zone10/foto10.py).

python tools/vadsrijk/zone11/land1_foto.py <out map> [--klad] name ...      names: see SHOTS
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(os.path.dirname(HIER), "zone10"))
import foto10 as F  # noqa: E402

# name: (box x1 z1 x2 z2 y1 y2, scale, light, shots [(pos, look, fov)])
SHOTS = {
    "land1_zuchtdorp": ((5860, -3260, 6000, -2950, 60, 160), 1, "buiten", [((5925, 93, -2972), (5935, 96, -3060), 70)]),
    "land1_zuchtdorp_hoog": ((5860, -3070, 6010, -2940, 60, 150), 1, "buiten", [((5900, 125, -2945), (5940, 90, -3010), 66)]),
    "land1_stilleveen": ((6250, -2920, 6420, -2760, 60, 160), 1, "buiten", [((6280, 120, -2780), (6335, 92, -2845), 66)]),
    "land1_ring1": ((5600, -3300, 6700, -2550, 40, 200), 2, "buiten", [((5760, 170, -2700), (6100, 90, -2950), 62)]),
    "land1_mageroord": ((6540, -2980, 6700, -2820, 60, 160), 1, "buiten", [((6585, 118, -2950), (6620, 90, -2895), 66)]),
    "land1_holle_hoeve": ((5720, -3380, 5900, -3220, 60, 170), 1, "buiten", [((5770, 125, -3250), (5815, 94, -3305), 66)]),
    "land1_kruimelkuil": ((6170, -2700, 6320, -2550, 50, 160), 1, "buiten", [((6200, 115, -2580), (6245, 85, -2625), 66)]),
    "land1_kaarskelder": ((5735, -2730, 5770, -2690, 70, 100), 1, "buiten", [((5746, 84, -2708), (5758, 82, -2715), 80)]),
    "land1_poort1": ((5860, -3260, 5970, -3150, 80, 160), 1, "buiten", [((5880, 106, -3180), (5913, 118, -3219), 70)]),
}

if __name__ == "__main__":
    F.SHOTS.update(SHOTS)
    if sys.argv[1] == "--kind":
        F.kind(sys.argv[2])
    else:
        sys.argv[0] = F.__file__
        a = [q for q in sys.argv[1:] if not q.startswith("--")]
        klad = "--klad" in sys.argv
        os.makedirs(a[0], exist_ok=True)
        for n in a[1:] or list(SHOTS):
            F.foto(n, os.path.abspath(a[0]), klad)
