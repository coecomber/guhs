"""Zone 11 land: the whole land build in the right order (one process after the other; ~6 min).

python tools/vadsrijk/zone11/alles11.py [--zonder-tint]

  plan11 -> maak11 (rebuilds every zone-11 column: so everything stamped into those columns afterwards must come after it) ->
  terugportalen (the camps' return portals) -> grenspoort11 (De Grenspoort's door slab: air) -> plekken11 (land.json) ->
  tint11 (kleur: vanilla grass/dirt/leaves/pipes -> the per-player tint blocks) -> diff11 --herstel (columns that are not
  zone 11's back as the base has them) -> bereik11 + diff11 (checks)
"""
import os
import subprocess
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)


def run(*a, env=None):
    print(">>", " ".join(a), flush=True)
    r = subprocess.run([sys.executable] + list(a), cwd=os.path.dirname(os.path.dirname(VR)), env=env)
    if r.returncode:
        print(f"!! {a[0]} exit {r.returncode}", flush=True)
    return r.returncode


def main():
    z = lambda n: os.path.join(VR, "zone11", n)
    run(z("plan11.py"))
    run(z("maak11.py"))
    env = dict(os.environ, GUHS_VERBIND_LATER="1")
    sys.path.insert(0, os.path.join(VR, "stadsleven"))
    sys.path.insert(0, VR)
    import terugportalen as TP
    for kamp in [k for k in TP.STEDEN if k.startswith("zone11_")]:     # the camps and the safe towns of zone 11
        run(os.path.join(VR, "stadsleven", "terugportalen.py"), "--stad", kamp, env=env)
    run(z("grenspoort11.py"))
    run(z("plekken11.py"))
    if "--zonder-tint" not in sys.argv and os.path.exists(z("tint11.py")):
        run(z("tint11.py"))
    run(z("diff11.py"), "--herstel")      # tint11 also turns grass outside our columns (inside the Keizer outline): put those back
    run(z("bereik11.py"))
    run(z("diff11.py"))


if __name__ == "__main__":
    main()
