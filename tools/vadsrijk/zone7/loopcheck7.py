"""Zone 7 walkability proof: the shared loopcheck (tools/vadsrijk/loopcheck.py) over ALL zone-7 tiles (+ zone 6's seam row
tz -18 under it), y 20..262, seeds = the Zijdeland end of the Zuidweg (zuidweg_zijdeland), the Poortplein and the Centrale square.
Reports VAL (reachable, no way back), TRAP (stairs to nowhere) and POI (a published spot not reachable from the seeds).
Run from the project root after maak7:  python tools/vadsrijk/zone7/loopcheck7.py [--box x0,z0,x1,z1]
"""
import json
import os
import shutil
import subprocess
import sys
import tempfile

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
sys.path.insert(0, HIER)
TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")

import plan7 as PL  # noqa: E402

# reserved anchors / props (no stand spot by design): the machines stand there later
SLA = ("anker_", "zuidpoort_klok", "centrale_guhrad", "centrale_koepel", "uitkijk_centrale_dak", "wijstoren_top")


def main():
    import z7plekken
    alle = z7plekken.lees()
    print(f"loopcheck7: {len(alle)} plekken uit {z7plekken.bron_naam()}")
    pois = {k: v for k, v in alle.items() if not k.startswith(SLA)}
    zaden = {"seeds": [alle[k] for k in ("zuidweg_zijdeland", "poortplein", "centrale_plein") if k in alle], "links": [], "pois": pois}
    os.makedirs(os.path.join(HIER, "..", "_cache"), exist_ok=True)
    tmp = tempfile.mkdtemp()
    zp = os.path.join(tmp, "zaden.json")
    with open(zp, "w", encoding="utf-8") as f:
        json.dump(zaden, f)
    tdir = os.path.join(tmp, "tegels")
    os.makedirs(tdir)
    for tx in range(PL.TX0, PL.TX1 + 1):
        for tz in range(PL.TZ0, PL.TZ1 + 2):
            p = os.path.join(TEGELS, f"t_{tx}_{tz}.nbt")
            if os.path.exists(p):
                shutil.copy(p, tdir)
    cmd = [sys.executable, os.path.join(HIER, "..", "loopcheck.py"), "--tegels", tdir, "--venster", "16", "--y0", "20",
           "--y1", str(PL.Y_MAX), "--zaden", zp, "--json", os.path.join(HIER, "..", "_cache", "loopcheck_z7.json")]
    cmd += sys.argv[1:]
    subprocess.run(cmd, cwd=ROOT, check=True)
    shutil.rmtree(tmp, ignore_errors=True)


if __name__ == "__main__":
    main()
