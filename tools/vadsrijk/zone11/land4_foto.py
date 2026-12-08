"""Zone 11 slice land4: pictures of the WRITTEN tiles of ring IV and the Burcht with the approved renders' ray tracer (zone10/foto10.py,
its own process). Next to the approved renders in renders-keizerrijk/bouw/land4_*.png.

python tools/vadsrijk/zone11/land4_foto.py <out map> [--klad] [name ...]      names: see SHOTS
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(os.path.dirname(HIER), "zone10"))
import foto10 as F  # noqa: E402

# name: (box x1 z1 x2 z2 y1 y2, scale, light, shots [(pos, look, fov)])
SHOTS = {
    "land4_trappen": ((6060, -3720, 6460, -3400, 100, 320), 1, "buiten", [((6131, 133.6, -3524), (6262, 158, -3509), 66)]),
    "land4_burcht": ((6100, -3920, 6700, -3360, 60, 320), 1, "buiten", [((6185, 205, -3430), (6390, 160, -3660), 66)]),
    "land4_duimpoort": ((6180, -3600, 6360, -3440, 120, 260), 1, "buiten", [((6236, 152.6, -3470), (6275, 175, -3524), 70)]),
    "land4_kamp": ((6150, -3840, 6330, -3680, 110, 220), 1, "buiten", [((6231, 146.6, -3787), (6243, 144, -3760), 70)]),
    "land4_kazerne": ((6140, -3640, 6320, -3460, 120, 220), 1, "buiten", [((6239.3, 148.6, -3524.7), (6228.0, 151, -3557.0), 74)]),
    "land4_vingerwacht": ((6150, -3520, 6290, -3400, 110, 200), 1, "buiten", [((6212, 139.6, -3430), (6215, 145, -3482), 74)]),
}

def _standin(s):
    """what the tracer cannot draw (per-viewer decor, own blocks without a texture in the render kit) as a vanilla stand-in."""
    if "vr_zone11_decor" in s:
        return "minecraft:lantern[hanging=true,waterlogged=false]" if "soort=lampje" in s else "minecraft:air"
    if "vr_zone11_offerschaal" in s:
        return "minecraft:cauldron"
    return s


_laad = F.laad


def laad(box, S):
    v, pal, lampen = _laad(box, S)
    return v, [_standin(q) for q in pal], lampen


F.laad = laad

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
