"""Zone 10 land slice: the tile diff proof. Every changed/new tile (git, against HEAD of the branch base) must be a tile that
maak10 wrote, and none may belong to zones 1-9 or Het Piep Paradijs.
python tools/vadsrijk/zone10/diff10.py [base]   (default base origin/main)"""
import os
import re
import subprocess
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
TOOLS = os.path.join(os.path.dirname(ROOT), "guhs_vw_tools")
# tile boxes of the existing zones (tx0, tz0, tx1, tz1), from maak_kaart.py / the contracts
ZONES = {"z2": (6, -23, 15, -13), "z3": (29, -7, 42, 6), "z4": (27, -12, 39, -5), "z5": (38, -12, 48, -5), "z6": (51, -18, 66, -7),
         "z7": (55, -39, 69, -26), "z8": (71, -13, 90, 1), "z9": (87, -26, 98, -14), "z1": (-20, -6, 12, 6)}


def main():
    base = sys.argv[1] if len(sys.argv) > 1 else "origin/main"
    out = subprocess.run(["git", "diff", "--name-only", base, "--", "src/main/resources/data/guhs/structure/vadsrijk/tegels"],
                         cwd=ROOT, capture_output=True, text=True).stdout.split()
    out += subprocess.run(["git", "ls-files", "--others", "--exclude-standard", "src/main/resources/data/guhs/structure/vadsrijk/tegels"],
                          cwd=ROOT, capture_output=True, text=True).stdout.split()
    t = set()
    for p in out:
        m = re.search(r"t_(-?\d+)_(-?\d+)\.nbt$", p)
        if m:
            t.add((int(m.group(1)), int(m.group(2))))
    geschreven = set()
    log = os.path.join(VR, "_cache", "z10_maak.log")
    if os.path.exists(log):
        for q in open(log).read().split(";"):
            if q:
                a, b = q.split(",")
                geschreven.add((int(a), int(b)))
    piep = set()
    pp = os.path.join(TOOLS, "tegels_piep.txt")
    if os.path.exists(pp):
        for q in open(pp).read().strip().split(";"):
            if q:
                a, b = q.split(",")
                piep.add((int(a), int(b)))
    fout = []
    for (x, z) in sorted(t):
        for n, (a, b, c, d) in ZONES.items():
            if a <= x <= c and b <= z <= d:
                fout.append(f"t_{x}_{z} in {n}")
        if (x, z) in piep:
            fout.append(f"t_{x}_{z} in Piep Paradijs")
        if not (70 <= x <= 108 and -65 <= z <= -33):
            fout.append(f"t_{x}_{z} outside the zone 10/11 window")
        if geschreven and (x, z) not in geschreven:
            fout.append(f"t_{x}_{z} changed but not written by maak10")
    print(f"diff10: {len(t)} changed tiles against {base}; tx {min(q[0] for q in t) if t else '-'}..{max(q[0] for q in t) if t else '-'}, "
          f"tz {min(q[1] for q in t) if t else '-'}..{max(q[1] for q in t) if t else '-'}")
    print("diff10: " + ("OK: zones 1-9 and Het Piep Paradijs untouched" if not fout else "FAULTS:\n  " + "\n  ".join(fout)))
    return 1 if fout else 0


if __name__ == "__main__":
    sys.exit(main())
