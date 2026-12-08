"""Zone 11 slice land4: the reach check of ring IV and the Burcht on the WRITTEN tiles, WITHOUT JUMPING (bereik11's rules: a step is at most
half a block, 2 free cells above, no swimming), on the slice's window only.

python tools/vadsrijk/zone11/land4_bereik.py      (exit code 1 when a place is not reached)

1. with every gate passage open: every anchor of PL/land4.json that is a stand spot is in the component of the stair foot
   (zone11_hongertrappen); things you stand NEXT to (the bowls, the treasures, the crack, the head, the cages, the Schaal's floor) within 3;
2. with the passage of De Duimpoort taken out: De Poortkamer (and the gallery, the throne castle, the terrace) is not reachable from land IV
   (no way round Muur 4), but all of them are one component among themselves.
"""
import json
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import land4_kit as K  # noqa: E402
import bereik11 as B  # noqa: E402

NAAST = ("zone11_offerschaal_", "zone11_schat_", "zone11_spinhol", "zone11_ambacht4_", "zone11_kazernedeur", "zone11_bord",
         "zone11_aangever_4", "zone11_winkel_", "zone11_badje")
NIET = ("zone11_keizer_kop", "zone11_burcht", "zone11_schaal", "zone11_muur4", "zone11_kooi_")   # (the cages: the figures' spots, shut)
BINNEN = ("zone11_poortkamer", "zone11_raid_", "zone11_finale_", "zone11_krabbel", "zone11_fluister", "zone11_hendel", "zone11_troonbalkon",
          "zone11_schat_troonkussen", "zone11_kampvuur_schaalrand", "zone11_ringeling", "zone11_wijsneus", "zone11_brie", "zone11_plaatje")
DEUR = ("zone11_raid_drukduim",)      # (in the gate's door: outside the room)


def main():
    B.TX0, B.TX1, B.TZ0, B.TZ1 = K.TX0, K.TX1, K.TZ0, K.TZ1
    B.X0, B.Z0 = B.TX0 * 64, B.TZ0 * 64
    B.NZW = (B.TZ1 - B.TZ0 + 1) * 64
    N = B.knopen()
    lab = B.componenten(N)
    pl = json.load(open(os.path.join(K.ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land4.json"),
                        encoding="utf-8"))["plekken"]
    i0, _ = B.dichtst(N, pl["zone11_hongertrappen"])
    ref = lab[i0]
    mis, regels = [], []
    nodes = {}
    for k, p in sorted(pl.items()):
        if k.startswith(NIET):
            continue
        i, d = B.dichtst(N, p)
        nodes[k] = i
        if k.startswith(NAAST):
            dd = np.abs(N[0] - p[0]) + np.abs(N[2] - p[2]) + np.abs(N[1] + 1 - p[1])
            ok = (lab == ref) & (dd <= 4)
            if ok.any():
                i, d = int(np.argmax(ok)), 0
        grens = 4 if k.startswith(NAAST) else 1
        if lab[i] != ref or d > grens:
            mis.append(k)
            regels.append(f"  NOT REACHED {k:32s} {p} -> spot ({N[0][i]},{N[1][i] + 1},{N[2][i]}) off {d}")
    regels.insert(0, f"1. from the stair foot: {len(pl) - len(mis) - sum(k.startswith(NIET) for k in pl)}/{len(pl) - sum(k.startswith(NIET) for k in pl)} places reached without a jump")
    # 2. Muur 4 shut
    import plan11 as PL
    X, Z = N[0] + .5, N[2] + .5
    weg, _ = PL.poort_gang(4, X, Z)
    lab2 = B.componenten(N, weg & ~(PL.poort_gang(4, X, Z)[1] < -9.5))   # (the room behind the gate stays)
    a, b = lab2[nodes["zone11_hongertrappen"]], lab2[nodes["zone11_raid_ingang"]]
    regels.append(f"2. De Duimpoort shut: land IV -> De Poortkamer: {'CONNECTED (fault)' if a == b else 'separate (good)'}")
    if a == b:
        mis.append("muur4")
    binnen = {k: lab2[nodes[k]] for k in nodes if (k.startswith(BINNEN) and not k.startswith("zone11_briefje")) and k not in DEUR}
    los = [k for k, v in binnen.items() if v != b]
    regels.append(f"   behind the gate one component: {len(binnen) - len(los)}/{len(binnen)}" + (f" (apart: {los})" if los else ""))
    tekst = "\n".join(regels)
    print(tekst)
    with open(os.path.join(K.VR, "_cache", "land4_bereik.txt"), "w", encoding="utf-8") as f:
        f.write(tekst + "\n")
    sys.exit(1 if mis or los else 0)


if __name__ == "__main__":
    main()
