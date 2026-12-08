"""Zone 11 land3: Grauwhoven (ring III) on the land's ground. Rerunnable, idempotent (always from the land's tiles at BASIS).

python tools/vadsrijk/zone11/land3.py [--droog] [--geen-tint] [--geen-check]

Order: read the land (land3_basis) -> the special places (land3_plekken: Het Grote Loket, Het Stempelpaleis with the archive and the
Stempelkolos hall, Plein van de Wachtrij, De Omroeptoren, De Kleurkelder under the bakery, the school, Mrs Pommel's house, three
poster squares, De Lange-Vingerpoort) -> the houses on every other plot (land3_stad) -> posters, toeters, lampjes near the routes
and the hidden street light (land3_licht) -> write the ring-III columns -> verbind + vrijpad on the written tiles -> the Kleurkelder's
return portal (terugportalen.py) -> plekken/land3.json -> tint11 on the tiles -> checks (land3_check: reach without jumping, light).
"""
import argparse
import json
import os
import subprocess
import sys
import time

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import land3_basis as LB  # noqa: E402
from land3_basis import log  # noqa: E402

PLEKKEN = os.path.join(LB.ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land3.json")


def run(*a):
    log(">>", " ".join(os.path.basename(q) for q in a))
    r = subprocess.run([sys.executable] + list(a), cwd=LB.ROOT)
    return r.returncode


def portaal_regel(plek):
    """De Kleurkelder's return portal: our spot in terugportalen.txt (the script keeps a written spot; it stamps the same blocks
    and writes the live patch)."""
    if not plek:
        return
    sys.path.insert(0, os.path.join(LB.VR, "stadsleven"))
    import terugportalen as TP
    d = TP.lees_data()
    d["zone11_kleurkelder"] = tuple(q if isinstance(q, str) else int(q) for q in plek)
    TP.schrijf_data(d)


def portaal_patch(plek):
    """the live patch json of De Kleurkelder's portal (terugportalen.py writes it only when it stamps the portal itself; ours is
    stamped by the build): same format as the other towns'."""
    if not plek:
        return
    import verbind as VB
    import terugportalen as TP
    TG = VB._Tegels(LB.TEGELS)
    st = TP.STEDEN["zone11_kleurkelder"]
    Bl = TP.Blok(TG, *st[3])
    pad = os.path.join(TP.PATCHES, "portaal_zone11_kleurkelder.json")
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(TP.patch_json(Bl, "zone11_kleurkelder", tuple(q if isinstance(q, str) else int(q) for q in plek)), indent=2, ensure_ascii=False) + "\n")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--geen-tint", action="store_true")
    ap.add_argument("--geen-check", action="store_true")
    a = ap.parse_args()
    t0 = time.time()
    import land3_plekken as PK
    import land3_stad as ST
    import land3_licht as LI
    LB.snapshot()
    B = LB.Bouw()
    log("window ready", f"{time.time() - t0:.0f} s")
    HZ = ST.Huizen(B)
    PK.bouw(B, HZ)                                   # special places (reserve B.vrij, anchors, areas)
    log("places", f"{time.time() - t0:.0f} s")
    buis = ST.buis_masker(B)
    vrij = B.vrij | buis
    perc, _ = ST.percelen(B)
    nieuw = []
    for p in perc:
        for (I, K) in HZ.verdeel(p, vrij):
            nieuw.append(HZ.huis(I, K, p["y"], seed=int(I[0]) * 7919 + int(K[0])))
    HZ.teken(HZ.huizen)
    log("houses", len(HZ.huizen), f"{time.time() - t0:.0f} s")
    PK.na_huizen(B, HZ)                              # things that sit on houses (roof route, posters on chosen walls)
    LI.decor(B, HZ)
    LI.licht(B)
    log("decor + light", B.tellers, f"{time.time() - t0:.0f} s")
    import land3_anker as AN
    AN.zet_alle(B, HZ)
    log("anchors", len(B.ankers), f"{time.time() - t0:.0f} s")
    geschreven = LB.schrijf(B, droog=a.droog)
    PK.schrijf_json(B, PLEKKEN)
    if a.droog:
        return
    alleen = ";".join(f"{tx},{tz}" for tx, tz in geschreven)
    if geschreven:
        run(os.path.join(LB.VR, "verbind.py"), "--alleen", alleen)
        run(os.path.join(LB.VR, "vrijpad.py"), "--alleen", alleen)
    portaal_regel(PK.TROEP.get("kelder", {}).get("portaal"))
    run(os.path.join(LB.VR, "stadsleven", "terugportalen.py"), "--stad", "zone11_kleurkelder")
    portaal_patch(PK.TROEP.get("kelder", {}).get("portaal"))
    if not a.geen_tint:
        run(os.path.join(HIER, "tint11.py"), "--tegels", *[f"{tx}_{tz}" for tx, tz in geschreven])
    LB.herstel(LB.alle_tegels())            # (verbind may touch a neighbour tile too)
    log("klaar", f"{time.time() - t0:.0f} s")
    if not a.geen_check:
        run(os.path.join(HIER, "land3_check.py"))


if __name__ == "__main__":
    main()
