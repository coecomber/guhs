"""Zone 11 land II (slice land2): pictures of the WRITTEN tiles with the approved renders' ray tracer (zone10/foto10.py, own process).

python tools/vadsrijk/zone11/land2_foto.py <out map> [--klad] name ...      names: see SHOTS
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(os.path.dirname(HIER), "zone10"))
import foto10 as F  # noqa: E402

# name: (box x1 z1 x2 z2 y1 y2, scale, light, shots [(pos, look, fov)])
SHOTS = {
    "land2_gordel": ((5780, -3720, 6420, -3080, 84, 240), 2, "buiten", [((5800, 190, -3160), (5990, 100, -3420), 66)]),
    "land2_grote_pomp": ((5880, -3430, 6060, -3250, 90, 200), 1, "buiten", [((5956, 132, -3296), (5956, 100, -3346), 72)]),
    "land2_noord": ((5830, -3720, 5990, -3580, 90, 200), 1, "buiten", [((5872, 146, -3622), (5911, 136, -3669), 72)]),
    "land2_lekke_buis": ((5820, -3620, 5930, -3520, 90, 150), 1, "buiten", [((5893, 103, -3557), (5862, 102, -3567), 72)]),
    "land2_zuid": ((6180, -3200, 6320, -3070, 90, 190), 1, "buiten", [((6300, 106, -3095), (6255, 106, -3140), 74)]),
    "land2_poort2": ((6130, -3290, 6260, -3160, 90, 190), 1, "buiten", [((6178, 103, -3180), (6194, 120, -3226), 72)]),
    "land2_oost": ((6640, -3280, 6760, -3150, 90, 190), 1, "buiten", [((6720, 104, -3170), (6690, 106, -3220), 74)]),
    "land2_molen": ((6420, -3150, 6530, -3050, 90, 190), 1, "buiten", [((6500, 104, -3070), (6475, 110, -3105), 72)]),
    "land2_ketels": ((5870, -3530, 5980, -3420, 90, 170), 1, "buiten", [((5950, 104, -3455), (5920, 104, -3485), 74)]),
    "land2_fabriek": ((6020, -3230, 6140, -3120, 84, 170), 1, "buiten", [((6110, 104, -3140), (6080, 104, -3170), 74)]),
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
