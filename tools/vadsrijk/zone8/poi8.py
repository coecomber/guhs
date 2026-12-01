"""Zone 8 POIs: every spot of Z8_IDS (guhs_vw_tools) and every anchor of the builders -> Z8WereldPlekken.java, POI_Z8.md and
guhs_vw_tools/ZONE8_PLEKKEN.md.

    python poi8.py            # after maak8.py: spots snapped onto the real tiles (GEBOUWD = true)
    python poi8.py --plan     # before the tiles exist: ankers8.json + the plan's own numbers (GEBOUWD = false)

ankers8.json = the builders' anchors (written by maak8.py; id -> [[x, y, z], yaw, what]). They win over the provisional numbers; the
world's own spots are EIGEN. Ids are final (Z8_IDS.md): an id of the table that a builder names differently is an ALIAS.
"""
import json
import os
import re
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone8", "wereld", "Z8WereldPlekken.java")
MD = os.path.join(ROOT, "POI_Z8.md")
TOOLS_MD = os.path.abspath(os.path.join(ROOT, "..", "guhs_vw_tools", "ZONE8_PLEKKEN.md"))
ANKERS = os.path.join(HIER, "ankers8.json")
TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
X1, X2, Z1, Z2 = 4544, 5823, -832, 127

# (id, x1, z1, x2, z2, biome, min level, max level, town): first match wins, the last one is the zone
GEBIEDEN = [
    ("z8_hertenburcht", 4650, -690, 4830, -510, "ridderrijk_hert", 74, 76, True),
    ("z8_zwanenburcht", 5470, -765, 5655, -560, "ridderrijk_zwaan", 74, 76, True),
    ("z8_berenburcht", 4745, -172, 4955, 62, "ridderrijk_beer", 74, 76, True),
    ("z8_dassenburcht", 5555, -345, 5735, -195, "ridderrijk_das", 74, 76, True),
    ("z8_kroonheuvel", 5286, -334, 5400, -255, "ridderrijk_kroonheuvel", 78, 80, False),
    ("z8_toernooiveld", 4996, -498, 5370, -286, "ridderrijk_veld", 74, 76, True),
    ("z8_driesprong", 5135, -285, 5250, -205, "ridderrijk_veld", 74, 76, True),
    ("z8_jachtbos", 5255, -145, 5430, -60, "ridderrijk_jachtbos", 78, 80, False),
    ("z8_hertenbos", 4544, -832, 4990, -420, "ridderrijk_hertenbos", 74, 76, False),
    ("z8_dassenland", 5440, -558, 5823, -60, "ridderrijk_dassenland", 80, 82, False),
    ("z8_kust", 4544, -59, 5823, 127, "ridderrijk_kust", 76, 78, False),
    ("z8_velden", 4830, -419, 5460, -60, "ridderrijk_velden", 76, 78, False),
    ("z8_rijk", 4544, -832, 5823, 127, "ridderrijk", 74, 82, False)]

ALIAS = {"z8_bakker": "z8_bakkerij", "z8_brie_tafel": "z8_brie_n", "z8_hert_top": "z8_lange_baan", "z8_mol_gang": "z8_molgang",
         "z8_mol_kalender": "z8_kluit", "z8_mol_kijkbuis": "z8_donker", "z8_pension_kamer3": "z8_kamer_3",
         "z8_post_boomhut_top": "z8_post_boomhut_uitkijk", "z8_raam_babbel": "z8_babbel_raam", "z8_schrijftafel": "z8_rijm",
         "z8_terugportaal": "z8_anker_terugportaal", "z8_vijfde_vaandel": "z8_anker_vaandel_mol", "z8_zwaard_rij": "z8_rij_3",
         "z8_kampvuur_driesprong": "z8_anker_kampvuur_driesprong"}

# the world's own spots: id -> (x, y guess, z, what)
EIGEN = {
    "z8_nl_tapijtrust": (4420, 68, -695, "Karavaanhof De Blikken Bultguh, in front of the gate"),
    "z8_nl_schildknaap": (4490, 67, -670, "the Zwervende Schildknaap (Snurkema 3 blocks behind him)"),
    "z8_poortboog": (4575, 70, -642, "the gate arch"), "z8_weegschaal": (4578, 70, -638, "the scales of the vadskeuring"),
    "z8_akkers": (4960, 70, -268, "middle of the farmland"),
    "z8_akker_1": (5047, 70, -277, "field"), "z8_akker_2": (4958, 70, -298, "field"), "z8_akker_3": (5089, 70, -176, "field"),
    "z8_akker_4": (5018, 70, -176, "field"), "z8_akker_5": (5295, 70, -216, "field"), "z8_akker_6": (5286, 70, -160, "field"),
    "z8_akker_7": (4923, 70, -344, "field"), "z8_akker_8": (5434, 70, -480, "field"),
    "z8_strand": (5180, 64, 40, "the beach"), "z8_valkenklif": (5424, 92, -780, "viewpoint on all four castles"),
    "z8_jachtbos": (5325, 70, -128, "middle of Het Jachtbos"), "z8_jachtbos_mand": (5352, 70, -104, "the picnic basket"),
    "z8_reus": (5140, 84, -770, "De Roestige Reus"), "z8_tolbrug": (5438, 70, -342, "the toll bridge"),
    "z8_riviermond": (5374, 63, -66, "mouth of the Zijdebeek"), "z8_grensheuvel": (5722, 92, -556, "De Grensheuvel, viewpoint"),
    "z8_kampvuur_grensheuvel": (5716, 90, -550, "campfire"), "z8_mol_heuvel": (5040, 72, -492, "in front of the Vijfde Burcht"),
    "z8_mol_stamp_1": (5058, 72, -492, "stamp spot 1"), "z8_mol_stamp_2": (5066, 72, -478, "stamp spot 2"),
    "z8_mol_stamp_3": (5072, 72, -462, "stamp spot 3"), "z8_modder_1": (5452, 66, -352, "mud pool by the toll bridge"),
    "z8_modder_2": (5310, 70, -140, "mud pool in Het Jachtbos"), "z8_zwaan_oever": (5508, 66, -532, "south bank, start of the bridge"),
    "z8_zwaan_bad": (5566, 70, -664, "the duchess's rooms"), "z8_ronde_tafel": (5330, 30, -300, "the Round Table (kerker owns it)"),
    "z8_lange_baan_eind": (5060, 72, -440, "landing of the Lange Baan"),
    "z8_tent_beer": (5032, 68, -388, "tent of the Beer"), "z8_tent_hert": (5040, 68, -423, "tent of the Hert"),
    "z8_tent_zwaan": (5306, 68, -481, "tent of the Zwaan"), "z8_tent_das": (5292, 68, -397, "tent of the Das"),
    "z8_vaandel_hert_1": (4796, 84, -562, "own banner 1"), "z8_vaandel_hert_2": (4753, 98, -597, "own banner 2"),
    "z8_vaandel_hert_3": (4740, 98, -586, "own banner 3"), "z8_vaandel_hert_4": (4663, 90, -604, "own banner 4"),
    "z8_vaandel_zwaan_1": (5532, 69, -632, "own banner 1"), "z8_vaandel_zwaan_2": (5542, 69, -629, "own banner 2"),
    "z8_vaandel_zwaan_3": (5572, 75, -623, "own banner 3"), "z8_vaandel_zwaan_4": (5555, 75, -627, "own banner 4"),
}
GEEN_SNAP = ("z8_anker_", "z8_vaandel_", "z8_tuin_", "z8_zwaan_rond", "z8_ronde_tafel", "z8_riviermond", "z8_terugportaal", "z8_vijfde_vaandel",
             "z8_kampvuur_driesprong", "z8_post_boot_instap", "z8_mol_boven", "z8_lange_baan_eind")


def norm(k):
    if k.startswith("anker_z8_"):
        return "z8_anker_" + k[9:]
    if k.startswith("kampvuur_z8_"):
        return "z8_kampvuur_" + k[12:]
    return k


def verzamel():
    with open(ANKERS, encoding="utf-8") as f:
        A = json.load(f)
    alle = {}
    for k, v in A.items():
        if norm(k).startswith("z8_"):
            alle[norm(k)] = (tuple(int(q) for q in v[0]), v[2])
    for k, (x, y, z, w) in EIGEN.items():
        alle.setdefault(k, ((x, y, z), w))
    for k, q in ALIAS.items():
        alle[k] = alle[q]
    uit = [k for k, (p, _) in alle.items() if (X1 <= p[0] <= X2 and Z1 <= p[2] <= Z2) == k.startswith("z8_nl_")]
    assert not uit, uit
    return alle


def snap(alle):
    """Onto the real tiles: the nearest cell with a floor and two free cells (own spots, up to 8 away); reports builders' spots that miss."""
    sys.path.insert(0, HIER)
    import tegelwereld as TW
    K = TW.Tegels(TEGELS)
    mis, schuif = [], []
    for k, (p, w) in sorted(alle.items()):
        if k.startswith(GEEN_SNAP):
            continue
        r, dy = (8, 24) if k in EIGEN else (2, 2)
        q = K.snap(p, r, dy)
        if q is None:
            mis.append(k)
        elif q != tuple(p):
            schuif.append((k, p, q))
            alle[k] = (q, w)
    return mis, schuif


def schrijf(alle, gebouwd):
    nl = chr(10)
    src = open(JAVA, encoding="utf-8").read()
    g = ("," + nl).join('            new Gebied("%s", %d, %d, %d, %d, "%s", %d, %d, %s)' % (q[:8] + (str(q[8]).lower(),)) for q in GEBIEDEN)
    e = ("," + nl).join('            Map.entry("%s", new BlockPos(%d, %d, %d))' % ((k,) + tuple(alle[k][0])) for k in sorted(alle))
    src = re.sub(r"(GEBIEDEN = List\.of\(\n).*?\);", lambda m: m.group(1) + g + ");", src, count=1, flags=re.S)
    src = re.sub(r"(ALLE = Map\.ofEntries\(\n).*?\)\)\);", lambda m: m.group(1) + e + ");", src, count=1, flags=re.S)
    src = re.sub(r"GEBOUWD = \w+;", "GEBOUWD = %s;" % str(gebouwd).lower(), src)
    open(JAVA, "w", encoding="utf-8", newline="").write(src)
    L = ["# POI_Z8 - coordinates of zone 8 \"Het Ridderrijk\" (world slice)", "",
         "**GENERATED** by `tools/vadsrijk/zone8/poi8.py` (%s). Local = world. Java: `zone8.wereld.Z8WereldPlekken`; "
         "`/guhs vadsrijk z8wereld plek <id>` teleports there." % ("from the real tiles" if gebouwd else "PROVISIONAL: before the tiles"), "",
         "## Areas (first match wins)", "", "| id | x1, z1 .. x2, z2 | biome | lv | town |", "|---|---|---|---|---|"]
    L += ["| `%s` | %d, %d .. %d, %d | %s | %d-%d | %s |" % (q[:8] + ("yes" if q[8] else "no",)) for q in GEBIEDEN]
    L += ["", "## All spots", "", "| id | x, y, z | what |", "|---|---|---|"]
    L += ["| `%s` | %d, %d, %d | %s |" % ((k,) + tuple(alle[k][0]) + (alle[k][1],)) for k in sorted(alle)]
    for p in (MD, TOOLS_MD):
        if os.path.isdir(os.path.dirname(p)):
            open(p, "w", encoding="utf-8", newline="").write(nl.join(L) + nl)


if __name__ == "__main__":
    a = verzamel()
    if "--plan" not in sys.argv:
        m, s = snap(a)
        print("niet gesnapt:", m)
        for q in s:
            print("verschoven:", *q)
    schrijf(a, "--plan" not in sys.argv)
    print(len(a), "plekken")
