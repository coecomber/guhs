"""Zone 7 story spots (slice verhaal, 112-z7-verhaal): every NPC / quest poi / find of the Vadswatt story, planned RELATIVE to a
spot of Z7WereldPlekken (anchor + dx, dz) and snapped onto a real stand block of the local world (_cache/z7/wereld.npz, written
by maak7 -- read only, no tiles are touched). Rewrites the block between the GENERATED markers of
src/main/java/nl/juiced/guhs/feature/vadsrijk/zone7/verhaal/Z7VerhaalPlekken.java with the snapped WORLD positions.
Light: no lock needed (it only reads the cache). From the project root:
    python tools/vadsrijk/zone7/verhaalplek7.py [--droog]
"""
import math
import os
import re
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(HIER, ".."))
JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone7", "verhaal", "Z7VerhaalPlekken.java")

import loopcheck as LC  # noqa: E402
import plan7 as PL  # noqa: E402
import z7plekken  # noqa: E402

# id -> (anchor, dx, dz[, mode]); mode "grond" (default) = stand spot near the anchor's height, "top" = highest stand block
# (roofs, hill tops), "vast" = the anchor's own height, never snapped
NPC = {
    "z7_klinkhamer": ("brughoofd", 3, 3), "z7_tandje": ("centrale_plein", -5, 1), "z7_rap": ("centrale_deur", -4, 3),
    "z7_ren": ("centrale_deur", 4, 3), "z7_hoogehoed": ("stadhuis", 0, 3), "z7_fluisterpoot": ("plein_hoedenplein", 3, 0),
    "z7_mo": ("plein_klokplein", 4, 3),
    "z7_gietmeester": ("gieterij", 2, 2), "z7_peddel": ("binnenhaven", 3, 0), "z7_sluiswachter": ("sluis", 0, -3),
    "z7_kraanmeester": ("plein_kraanplein", 3, 0), "z7_piepklep": ("academie", 0, 3), "z7_spoeltje": ("academie_proeftuin", 2, 0),
    "z7_buisje": ("buispostkantoor", 0, 3), "z7_bougie": ("raderhoeve", 3, 0), "z7_veertje": ("knabbelhoeve", 3, 0),
    "z7_wiekje": ("windpark", 4, 4),
    "z7_moer": ("ertsstation", 3, 0), "z7_bout": ("plein_ertsplein", -3, 2),
    "z7_bankier": ("stadhuis", -5, 3), "z7_schroefje": ("markt", 4, 0), "z7_veerkracht": ("markt", -4, 0), "z7_tandsteen": ("markt", 0, 4),
    "z7_klinknagel": ("plein_gietersplein", 4, 0), "z7_zuiger": ("plein_poortplein", 7, 2),
    "z7_kruimelwiel": ("koekjesbakkerij", 2, 2), "z7_hoge_pet": ("plein_hoedenplein", -4, 2), "z7_roetje": ("pijpensteeg", 0, 2),
    "z7_kopergraaf": ("kopermijn_ingang", 3, 2), "z7_bliksem": ("weerheuvel", 3, 0), "z7_propeller": ("luchtschiphaven", 2, 3),
    "z7_boegbeeld": ("noordhaven_havenmeester", 0, 0), "z7_mastwachter": ("knabbelhoeve", 14, 10),
    "z7_leermeester_smeden": ("plein_gietersplein", -4, 0), "z7_leermeester_naaien": ("plein_hoedenplein", 0, -4),
    "z7_leermeester_koken": ("koekjesbakkerij", -3, 2), "z7_leermeester_brouwen": ("academie", -4, 3),
    "z7_leermeester_imkeren": ("plein_bloemenhof", 3, 0),
    "kk_poort_vadswatt": ("centrale_plein", 7, 3), "bond_bord_vadswatt": ("plein_poortplein", -5, 0),
}
BURGERS = [("plein_geiserplein", 3, 3), ("plein_spiraalplein", 0, 3), ("plein_tweelinghof", 3, 0), ("plein_dokplein", -3, 0),
           ("plein_spoelplein", -3, 2), ("plein_buispostplein", 3, 2), ("glazen_passage", 0, 4), ("plein_bloemenhof", -3, 0),
           ("plein_kraanplein", -3, 3), ("hoogkas", 3, 0)]
for _i, _a in enumerate(BURGERS, 1):
    NPC[f"z7_burger_{_i}"] = _a
for _i, _k in enumerate(["kampvuur_poortplein", "kampvuur_zuidoever", "kampvuur_hoevepoort", "kampvuur_oostweg", "kampvuur_noordweg"], 1):
    NPC[f"z7_wacht_{_i}"] = (_k, 2, 1)

POI = {
    # main line
    "z7_brughoofd": ("brughoofd", 0, 0), "z7_zuidpoort": ("zuidpoort", 0, 0), "z7_poortplein": ("poortplein", 0, 0),
    "z7_centrale_plein": ("centrale_plein", 0, 0), "z7_bevelposter": ("wijstoren", 0, 5), "z7_stadhuis": ("stadhuis", 0, 0),
    "z7_raderstation": ("raderstation", 0, 0), "z7_kerker": ("kerker_ingang", 0, 0, "vast"), "z7_wijstoren": ("wijstoren", 0, 0),
    "z7_klokspits": ("klokspits", 0, 0), "z7_luchtschiphaven": ("luchtschiphaven", 0, 0),
    # ward chains
    "z7_oven": ("gieterij", 4, -2), "z7_gieterij": ("gieterij", 0, 0), "z7_gietersplein": ("plein_gietersplein", 0, 0),
    "z7_sluis": ("sluis", 0, 0), # (1.11.6: at the feet of the three real cranes of the harbour)
    "z7_kraan_1": ("@", 3700, -1766, 64), "z7_kraan_2": ("@", 3718, -1743, 64),
    "z7_kraan_3": ("@", 3647, -1771, 64), "z7_binnenhaven": ("binnenhaven", 0, 0),
    "z7_proeftuin": ("academie_proeftuin", 0, 0), "z7_zeppelinwrak": ("zeppelinwrak", 0, 0), "z7_wrak_brief": ("zeppelinwrak", 5, 4),
    "z7_prototype": ("academie", -3, -2), "z7_academie": ("academie", 0, 0),
    "z7_buispostkantoor": ("buispostkantoor", 0, 0), "z7_stationswijk": ("plein_buispostplein", 0, 0),
    "z7_molen_1": ("anker_windvlieger_1", 3, 3), "z7_molen_2": ("anker_windvlieger_2", 3, 3), "z7_molen_3": ("anker_windvlieger_3", 3, 3),
    "z7_schuur": ("raderhoeve", 0, 0), "z7_hoeves": ("knabbelhoeve", 0, 0), "z7_windpark": ("windpark", 0, 0),
    # side quests
    "z7_bakkerij": ("koekjesbakkerij", 0, 0), "z7_koek_1": ("klokspits", 3, 4), "z7_koek_2": ("raderstation", -4, 4),
    "z7_koek_3": ("academie", 3, 4), "z7_hoedenplein": ("plein_hoedenplein", 0, 0),
    # the dakterras route (1.11.6: the old roofs had NO way up: no ladder, no stairs): the alley under the roof terrace, then the glass
    # roof of the Raderstation (the stairs in the Radertoren) and the platform on top
    "z7_dak_1": ("@", 3882, -1741, 64), "z7_dak_2": ("@", 3911, -1809, 78), "z7_dak_3": ("@", 3950, -1851, 78),
    "z7_kopermijn": ("kopermijn_ingang", 0, 0), "z7_eerste_guhrad": ("kopermijn_kamer", 0, 0, "vast"), "z7_stoomwals": ("stoomwals_1", 0, 0),
    "z7_teslatoren": ("teslatoren", 0, 0), "z7_noordhaven": ("noordhaven", 0, 0), "z7_vadsschip": ("noordhaven", 4, 6),
    "z7_vuurtoren": ("noordhaven_vuurtoren", 0, 0), "z7_markt": ("markt", 0, 0),
    # lookouts
    "z7_uitkijk_centrale": ("@", 3925, -1828, 108), "z7_uitkijk_zuidoever": ("uitkijk_zuidoever", 0, 0),
    "z7_uitkijk_weerheuvel": ("@", 4043, -2307, 108), "z7_uitkijk_vuurtoren": ("@", 3845, -2487, 108),
}
VONDST = {   # find kind -> (anchor, dx, dz) per find
    "z7_schroot": [("plein_gietersplein", 6, 5), ("gieterij", -6, 4), ("toren_gieterstoren", 5, 3), ("plein_gietersplein", -7, -4),
                   ("taarttoren_west", 4, 4), ("hoogkas", -5, 3)],
    "z7_brieven": [("plein_buispostplein", 7, -3), ("raderstation", 6, 5), ("pijpensteeg", 0, 8), ("luchtschiphaven", -6, 4),
                   ("meermast", 4, -4), ("toren_zuidoosttoren", -5, 2)],
    "z7_wrakdelen": [("zeppelinwrak", 8, -4), ("zeppelinwrak", -7, 5), ("zeppelinwrak", 3, 10), ("zeppelinwrak", -4, -9)],
    "z7_hoeden": [("plein_hoedenplein", 8, 6), ("glazen_passage", -5, 6), ("stadhuis", 7, -3), ("plein_spiraalplein", -6, 4),
                  ("bloementoren", 5, 5)],
    "z7_posters": [("plein_poortplein", 6, -4), ("markt", 7, 6), ("plein_klokplein", -5, -3), ("plein_geiserplein", -6, 2),
                   ("plein_kraanplein", 5, -5), ("plein_ertsplein", 5, 4), ("plein_spoelplein", 5, -4), ("plein_tweelinghof", -5, 4)],
    "z7_noten": [("klokspits", -4, 4), ("markt", -7, -5), ("plein_geiserplein", 0, -5), ("plein_hoedenplein", -6, -5)],
}
KNUFFEL = [("pijpensteeg", -3, -6), ("toren_sluistoren", 4, 3), ("academie_proeftuin", -6, 5), ("knabbelhoeve", -6, 6),
           ("zeppelinwrak", 10, 8), ("kopermijn_ingang", -5, 4), ("noordhaven_pakhuis", 3, 3), ("plein_tweelinghof", 6, -5)]
SCHAT = {"tweelingtorens": ("tweelingtorens", 3, 3), "taarttoren": ("taarttoren_oost", 3, -3), "vuurtoren": ("noordhaven_vuurtoren", -4, 3)}


class Klassen:
    def __init__(self, v, pal, b):
        self.v, self.b = v, b
        k = []
        for s in pal:
            naam, _, rest = s.partition("[")
            props = dict(kv.split("=", 1) for kv in rest.rstrip("]").split(",") if "=" in kv) if rest else {}
            k.append(LC.PASS if naam in ("minecraft:air", "minecraft:cave_air") else LC.klasse(naam, props))
        self.k = np.array(k, np.int8)
        self.water = np.array([s.startswith("minecraft:water") or "_door[" in s for s in pal], bool)
        self.geen = np.array([any(w in s for w in ("leaves", "_log", "wool", "luifel", "glass", "chain", "lantern")) for s in pal], bool)

    def idx(self, x, y, z):
        lx, ly, lz = PL.lokaal(x, y, z)
        return int(math.floor(lx - self.b[0])), int(math.floor(ly - self.b[1])), int(math.floor(lz - self.b[2]))

    def staan(self, x, y, z):
        i, j, k = self.idx(x, y, z)
        X, Y, Z = self.v.shape
        if not (0 <= i < X and 2 <= j < Y - 2 and 0 <= k < Z):
            return False
        c = self.v[i, j - 1:j + 2, k]
        kl = self.k[c]
        return (kl[0] in (LC.SOLID, LC.HALF, LC.STAIR, LC.DIRT_PATH) and kl[1] == LC.PASS and kl[2] == LC.PASS and not self.water[c[0]]
                and not self.water[c[1]] and not self.geen[c[0]])

    def top(self, x, z):
        i, _, k = self.idx(x, 0, z)
        X, Y, Z = self.v.shape
        if not (0 <= i < X and 0 <= k < Z):
            return None
        for j in range(Y - 3, 2, -1):
            y = int(self.b[1]) + j
            if self.staan(x, y, z):
                return y
        return None


def snap(K, x, y, z, r=6, dy=4):
    offs = sorted(((dx, ddy, dz) for dx in range(-r, r + 1) for dz in range(-r, r + 1) for ddy in range(-dy, dy + 1)),
                  key=lambda t: (max(abs(t[0]), abs(t[2])) + 1.5 * abs(t[1]), abs(t[0]) + abs(t[2])))
    for dx, ddy, dz in offs:
        if K.staan(x + dx, y + ddy, z + dz):
            return (x + dx, y + ddy, z + dz)
    return None


def main():
    droog = "--droog" in sys.argv
    alle = z7plekken.lees()
    d = np.load(os.path.join(HIER, "..", "_cache", "z7", "wereld.npz"))
    K = Klassen(d["v"], [str(s) for s in d["pal"]], d["b"])
    uit, mis = {}, []

    def plaats(pid, spec):
        a, dx, dz = spec[0], spec[1], spec[2]
        modus = spec[3] if len(spec) > 3 else "grond"
        if a == "@":   # (absolute x, z, y: snapped close)
            q = snap(K, dx, modus, dz, 2, 2)
            if q is None:
                mis.append(pid)
            uit[pid] = q or (dx, modus, dz)
            return
        ax, ay, az = alle[a]
        x, z = ax + dx, az + dz
        if modus == "vast":
            uit[pid] = (x, ay, z)
            return
        if modus == "top":
            t = K.top(x, z)
            q = (x, t, z) if t is not None else snap(K, x, ay, z, 8, 8)
        else:
            q = snap(K, x, ay, z) or snap(K, x, ay, z, 14, 10)
        if q is None:
            mis.append(pid)
            q = (x, ay, z)
        uit[pid] = q

    for pid, s in NPC.items():
        plaats("npc:" + pid, s)
    for pid, s in POI.items():
        plaats("poi:" + pid, s)
    for soort, l in VONDST.items():
        for i, s in enumerate(l, 1):
            plaats(f"vondst:{soort}:{i}", s)
    for i, s in enumerate(KNUFFEL, 1):
        plaats(f"knuffel:knuffel_{i}", s)
    for k, s in SCHAT.items():
        plaats(f"schat:{k}", s)
    regels = [f'            Map.entry("{k}", new BlockPos({v[0]}, {v[1]}, {v[2]})),' for k, v in uit.items()]
    regels[-1] = regels[-1].rstrip(",")
    blok = "\n".join(regels)
    for k in mis:
        print("niet gesnapt:", k, uit[k])
    print(f"{len(uit)} plekken, {len(mis)} niet gesnapt")
    if droog:
        print(blok)
        return
    with open(JAVA, encoding="utf-8") as f:
        src = f.read()
    nieuw, n = re.subn(r"(// GENERATED-BEGIN[^\n]*\n).*?(\n\s*// GENERATED-END)", lambda m: m.group(1) + blok + m.group(2), src, flags=re.S)
    assert n == 1, "markers missing in Z7VerhaalPlekken.java"
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write(nieuw)


if __name__ == "__main__":
    main()
