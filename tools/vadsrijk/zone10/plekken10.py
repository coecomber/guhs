"""Zone 10 land slice: the real anchors and area shapes of the land -> data/guhs/vadsrijk/zone10/plekken/land.json
(read by Z10WereldPlekken after contract.json; a later source wins per id). python tools/vadsrijk/zone10/plekken10.py

Only what the land knows: the gates, the secret ways, the river tunnels and their landings, the shaft and De Platte Top, the outer
surface spots (y on the real ground), and the areas whose shape the land fixed (the stair, the gully, De Uitmond, the plaza, the two
gate passages). Spots inside the halls stay the contract's until the hall slices write theirs."""
import json
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
sys.path.insert(0, HIER)
import basis10 as BA  # noqa: E402
import plan10 as PL  # noqa: E402
import vorm10 as V  # noqa: E402
import maak10 as M  # noqa: E402

PLD = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken")


def main():
    plan = PL.laad()
    basis = BA.laad()
    contract = json.load(open(os.path.join(PLD, "contract.json"), encoding="utf-8"))

    def top(x, z):
        return int(round(float(plan["top"][int(math.floor(x)) - BA.X0, int(math.floor(z)) - BA.Z0])))

    def p(x, y, z):
        return [int(math.floor(x)), int(y), int(math.floor(z))]

    tun = M.tunnels(plan, basis)
    geul = tun[1]
    meer, ro, po = geul["punten"]
    Fi = V.Frame(V.INGANG["x"], V.INGANG["z"], V.INGANG["kop"])
    Fu = V.Frame(V.UITGANG["x"], V.UITGANG["z"], V.UITGANG["kop"])
    Fd, Fv, Fg = V.FR["dieptal"], V.FR["vergeten"], V.FR["glimgrot"]
    lx, lz = V.lichtschacht()
    stair = V.schacht13_pad()
    # De Uitmond: on the north bank next to the mouth of the gully (first dry ground north of the water)
    ux = po[0] + 6
    uz = po[1]
    for k in range(1, 40):
        z = po[1] - k
        if basis["water"][int(ux) - BA.X0, int(z) - BA.Z0] == 0 and plan["soort"][int(ux) - BA.X0, int(z) - BA.Z0] != 1:
            uz = z - 2
            break
    pl = {
        "zone10_poortmond": p(V.INGANG["x"], 76, V.INGANG["z"]),
        "zone10_voet": p(*Fi.w(-22, 0)[:1], 76, Fi.w(-22, 0)[1]),
        "zone10_poort": p(V.UITGANG["x"], 90, V.UITGANG["z"]),
        "zone10_kattenluik": p(*Fu.w(8, 0)[:1], 90, Fu.w(8, 0)[1]),
        "zone10_luik_buiten": p(*Fu.w(-6, 0)[:1], 90, Fu.w(-6, 0)[1]),
        "zone10_poortplein_buiten": p(*Fu.w(-40, 0)[:1], 90, Fu.w(-40, 0)[1]),
        "zone10_schacht13": p(V.GEHEIM["x"], 58, V.GEHEIM["z"]),
        "zone10_vergeten_trap": p(V.TRAPMUUR["x"], 31, V.TRAPMUUR["z"]),
        "zone10_trap_onder": p(stair[-1][0], 20, stair[-1][1]),
        "zone10_hiel": p(V.VOET["x"], V.VOET["y"], V.VOET["z"]),
        "zone10_schacht_nul": p(*V.SCHACHT_NUL[:1], 34, V.SCHACHT_NUL[1]),
        "zone10_lichtschacht": p(*Fd.w(0, 67)[:1], 94, Fd.w(0, 67)[1]),
        "zone10_platte_top": p(lx + 12, V.PLATTE_TOP_Y, lz),
        "zone10_schat_platte_top": p(lx + 14, V.PLATTE_TOP_Y, lz + 4),
        "zone10_steentje_21": p(lx - 6, V.PLATTE_TOP_Y, lz - 14),
        "zone10_rooster": p(ro[0], 57, ro[1]),
        "zone10_smokkelboot_rooster": p(*Fg.w(0, -72)[:1], 57, Fg.w(0, -72)[1]),
        "zone10_uitmond": p(ux, top(ux, uz), uz),
        "zone10_smokkelboot_uitmond": p(po[0] + 4, 63, po[1]),
        "zone10_waterval": p(*tun[0]["punten"][1][:1], 63, tun[0]["punten"][1][1]),
    }
    # the return portal of Onderdak (stadsleven/terugportalen.py found and stamped it): its stand spot
    for regel in open(os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "terugportalen.txt"), encoding="utf-8"):
        d = regel.split()
        if len(d) > 9 and d[1] == "zone10_onderdak":
            pl["zone10_terugportaal"] = [int(d[7]), int(d[8]), int(d[9])]
    # surface spots of the contract: on the real ground
    for k in ("zone10_imkerplek", "zone10_flank_oost", "zone10_kaarsvet_kelder", "zone10_drakennest_1", "zone10_drakennest_2", "zone10_drakennest_3"):
        x, y, z = contract["plekken"][k]
        pl[k] = [x, top(x, z), z]
    # areas the land fixed (same ids as the contract; soort / lv / hal / biome kept)
    cg = {g["id"]: g for g in contract["gebieden"]}

    def gebied(id_, **vorm):
        g = dict(cg[id_])
        for k in ("cx", "cz", "richting", "lengte", "breedte", "straal", "punten", "half", "x1", "z1", "x2", "z2"):
            g.pop(k, None)
        g.update(vorm)
        return g

    a0, a1 = Fi.w(-34, 0), V.FR["onderdak"].w(-75, 0)
    u0, u1 = Fu.w(-6, 0), V.FR["poort"].w(70, 0)
    geb = [
        gebied("zone10_poortmond", vorm="strook", punten=[[round(a0[0]), round(a0[1])], [round(a1[0]), round(a1[1])]], half=16, minY=70, maxY=114),
        gebied("zone10_voet", vorm="rond", cx=pl["zone10_voet"][0], cz=pl["zone10_voet"][2], straal=40),
        gebied("zone10_vergeten_trap", vorm="strook", punten=[[round(q[0]), round(q[1])] for q in stair[1:]], half=4, minY=16, maxY=66),
        gebied("zone10_smokkelgeul", vorm="strook", punten=[[round(ro[0]) + 4, round(ro[1])], [round(po[0]), round(po[1])]], half=6, minY=46, maxY=74),
        gebied("zone10_uitmond", vorm="rond", cx=pl["zone10_uitmond"][0], cz=pl["zone10_uitmond"][2], straal=22),
        gebied("zone10_poort", vorm="strook", punten=[[round(u0[0]), round(u0[1])], [round(u1[0]), round(u1[1])]], half=26, minY=84, maxY=160),
    ]
    uit = {"_": "GENERATED by tools/vadsrijk/zone10/plekken10.py (z10 land): the land's real anchors and area shapes",
           "gebouwd": True, "plekken": dict(sorted(pl.items())), "gebieden": geb}
    with open(os.path.join(PLD, "land.json"), "w", encoding="utf-8", newline="") as f:
        f.write(json.dumps(uit, indent=1) + "\n")
    for k, v in sorted(pl.items()):
        print(f"{k:30s} {v}")
    # sanity: every spot in the zone-10 box
    for k, (x, y, z) in pl.items():
        if not (4672 <= x <= 5823 and -3712 <= z <= -2113):
            print("  OUTSIDE THE BOX:", k)


if __name__ == "__main__":
    main()
