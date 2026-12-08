"""Zone 11 land3: pictures of the written tiles of Grauwhoven (zone10/foto10.py's ray tracer, own process).

python tools/vadsrijk/zone11/land3_foto.py <out map> [--klad] name ...      names: see SHOTS
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(os.path.dirname(HIER), "zone10"))
import foto10 as F  # noqa: E402

# name: (box x1 z1 x2 z2 y1 y2, scale, light, shots [(pos, look, fov)])
SHOTS = {
    "land3_stad": ((5940, -3780, 6560, -3180, 90, 260), 1, "buiten", [((6150, 190, -3170), (6330, 120, -3520), 66)]),
    "land3_wachtrij": ((6300, -3360, 6480, -3180, 95, 200), 1, "buiten", [((6392, 116, -3238), (6400, 122, -3290), 72)]),
    "land3_paleis": ((5940, -3720, 6120, -3540, 95, 200), 1, "buiten", [((6049, 115.6, -3652), (6015, 121, -3636), 74)]),
    "land3_omroep": ((6040, -3560, 6220, -3360, 95, 250), 1, "buiten", [((6131, 117.6, -3388), (6105, 170, -3480), 72)]),
    "land3_straat": ((6060, -3440, 6220, -3300, 95, 200), 1, "buiten", [((6131, 119, -3375), (6100, 125, -3470), 72)]),
    "land3_dak": ((5990, -3700, 6060, -3540, 100, 200), 1, "buiten", [((6034, 146.6, -3612), (6200, 150, -3640), 74)]),
    "land3_top": ((5960, -3760, 6480, -3240, 95, 260), 1, "buiten", [((6104, 223.6, -3482), (6330, 120, -3420), 70)]),
    "land3_poort3": ((6040, -3560, 6160, -3470, 110, 200), 1, "buiten", [((6088, 126.6, -3509), (6104, 152, -3517), 76)]),
    "land3_loket": ((6110, -3400, 6240, -3270, 95, 180), 1, "buiten", [((6160, 120, -3318), (6190, 119, -3348), 74)]),
    "land3_kelder": ((6610, -3460, 6690, -3380, 95, 140), 1, "onderdak", [((6657, 102.6, -3414), (6640, 104, -3430), 84)]),
}

if __name__ == "__main__":
    F.SHOTS.update(SHOTS)
    F.GLOED["guhs:vr_zone11_potjes"] = ((2.2, 1.6, 1.9), 6)
    F.GLOED["minecraft:campfire"] = ((2.6, 1.4, .5), 30)
    sys.argv[0] = F.__file__
    a = [q for q in sys.argv[1:] if not q.startswith("--")]
    klad = "--klad" in sys.argv
    os.makedirs(a[0], exist_ok=True)
    for n in a[1:] or list(SHOTS):
        F.foto(n, os.path.abspath(a[0]), klad)
