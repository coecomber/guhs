"""Zone 11 land: pictures of the WRITTEN tiles with the approved renders' ray tracer (via zone10/foto10.py: its own process).

python tools/vadsrijk/zone11/foto11.py <out map> [--klad] name ...      names: see SHOTS
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(os.path.dirname(HIER), "zone10"))
import foto10 as F  # noqa: E402

# name: (box x1 z1 x2 z2 y1 y2, scale, light, shots [(pos, look, fov)])
SHOTS = {
    "z11_overzicht": ((5440, -4060, 6880, -2440, 40, 320), 2, "buiten", [((5600, 300, -2700), (6300, 110, -3480), 64)]),
    "z11_ring1": ((5600, -3200, 6200, -2600, 50, 200), 1, "buiten", [((5760, 150, -2700), (5990, 90, -3000), 62)]),
    "z11_poort1": ((5820, -3320, 6020, -3120, 70, 200), 1, "buiten", [((5880, 112, -3160), (5925, 108, -3240), 70)]),
    "z11_stad": ((5960, -3760, 6560, -3160, 80, 260), 1, "buiten", [((6150, 190, -3170), (6330, 120, -3520), 66)]),
    "z11_trappen": ((6040, -3700, 6440, -3380, 100, 320), 1, "buiten", [((6128, 146, -3538), (6262, 156, -3509), 66)]),
    "z11_burcht": ((6180, -3840, 6600, -3420, 60, 320), 1, "buiten", [((6215, 200, -3445), (6400, 170, -3650), 70)]),
    "z11_uitmond": ((5640, -2760, 5840, -2600, 50, 160), 1, "buiten", [((5800, 108, -2630), (5740, 80, -2690), 66)]),
    "z11_leiding": ((5700, -3120, 6020, -2900, 60, 160), 1, "buiten", [((5860, 104, -2955), (5900, 100, -3010), 70)]),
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
