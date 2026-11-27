"""Zone 7 walkability audit (copy of zone7/audit6.py): runs tools/vadsrijk/audit/audit.py (the zone-1 survival audit) over ONLY the zone-7 tiles,
with the zone-7 campfires + the Zuidweg arrival as seeds, the zone-7 areas for grouping, and its own outputs (the shared safe-spot
json of the unstuck key is NOT touched):
    AUDIT_Z7.md (project root, generated: do not commit), tools/vadsrijk/_cache/veilige_plekken_z7.json (the integrator can merge).
Run from the project root after maak6:  python tools/vadsrijk/zone7/audit6.py
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HIER, "..", "audit"))
sys.path.insert(0, HIER)
import audit as A  # noqa: E402
import tegellezer as TL  # noqa: E402
import plan7 as PL  # noqa: E402

_tegels = TL.tegels
TL.tegels = lambda d: [t for t in _tegels(d) if PL.TX0 <= t[0] <= PL.TX1 and PL.TZ0 <= t[1] <= PL.TZ1]
A.TL = TL
A.TEGEL_FILTER = lambda t: True
A.PLEKKEN_JAVA = os.path.join(A.ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone7", "wereld",
                              "Z7WereldPlekken.java")
A.RAPPORT = os.path.join(A.ROOT, "AUDIT_Z7.md")
A.PLEKKEN_JSON = os.path.join(A.CACHE, "veilige_plekken_z7.json")
A.GEBIEDEN = [(g[0][3:], g[1] + PL.DX, g[2] + PL.DZ, g[3] + PL.DX, g[4] + PL.DZ) for g in PL.GEBIEDEN]   # (plan7 is local)
A.GEBIED_VOLG = [g[0] for g in A.GEBIEDEN] + ["buiten zone 1"]
_lees = A.lees_plekken


def lees_plekken():
    alle, kampvuren, deuren, vast = _lees()
    kampvuren = kampvuren or [v for k, v in sorted(alle.items()) if k.startswith("kampvuur_")]   # (zone 7 lists campfire ids)
    alle["aankomst"] = alle.get("zuidweg_zijdeland", alle.get("poortplein"))
    alle["respawn"] = alle["aankomst"]
    return alle, kampvuren, deuren, vast


A.lees_plekken = lees_plekken

if __name__ == "__main__":
    A.main()
