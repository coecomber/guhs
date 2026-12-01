"""Zone 8 story spots (slice verhaal): every NPC / find / letter / knuffel / own poi of the Ridderrijk, planned RELATIVE to an anchor and
written into the GENERATED block of src/main/java/nl/juiced/guhs/feature/vadsrijk/zone8/verhaal/Z8VerhaalPlekken.java. The places of the
world itself (z8_driesprong, z8_tolbrug, ...) are NOT here: Z8VerhaalPlekken looks those up in Z8WereldPlekken.

Anchors: tools/vadsrijk/zone8/ankers8.json (written by the world slice: all builders' spots; --ankers <file> for another one), else the
numbers in Z8WereldPlekken.java. A spec is "<anchor>[+dx,dz[,dy]]" with alternatives after '|': the first anchor that exists wins.
Wave 2 (the real map): also snaps every spot onto a stand block when a world cache (v, pal, b as in zone 7) is given with --cache <npz>:
--cache tools/vadsrijk/_cache/z8/wereld.npz. Spots in water / props keep their place ("!" at the end of a spec).
From the project root:   python tools/vadsrijk/zone8/verhaalplek8.py [--droog] [--ankers f] [--cache f]
"""
import json
import os
import re
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
VR = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone8")
JAVA = os.path.join(VR, "verhaal", "Z8VerhaalPlekken.java")
WERELD = os.path.join(VR, "wereld", "Z8WereldPlekken.java")

NPC = {
    # the field and De Driesprong
    "z8_trompetje": "z8_trompetje_lijst|z8_lijst+3,-2", "z8_trompetje_poort": "z8_poortboog+3,2", "z8_dubbelkin": "z8_weegschaal+-2,2",
    "z8_uilke": "z8_uilke|z8_scorebord+2,-2", "z8_minnestreel": "z8_minnestreel|z8_tribune_beer+2,1", "z8_verfje": "z8_verfje|z8_atelier+2,0",
    "z8_haverbuik": "z8_haverbuik|z8_stal+-2,0", "z8_dapper": "z8_paard_gerust|z8_stal+3,0", "z8_deukje": "z8_deukje|z8_smidse",
    "z8_schuimkraag": "z8_schuimkraag|z8_herberg", "z8_hinkepoot": "z8_hinkepoot|z8_post", "z8_babbel": "z8_babbel|z8_raam_babbel",
    "z8_meetlint": "z8_tolbrug+-6,2", "z8_juich": "z8_juich|z8_zwaard_rij", "z8_juich_veld": "z8_tribune_hert+2,0",
    "z8_bavarois": "z8_bavarois|z8_taart_midden+3,-22", "z8_mispoes": "z8_mispoes|z8_schietbaan+3,4", "z8_handschoen": "z8_valkenklif+2,1",
    "z8_badkuip": "z8_badkuip|z8_zeephelling+3,0", "z8_schubje": "z8_schubje|z8_pension", "z8_stokbrood": "z8_stokbrood|z8_bakker",
    "z8_kantelaar": "z8_kantelaar|z8_driesprong+8,-10", "z8_schatkist": "z8_schatkist|z8_bank", "z8_vaandelkramer": "z8_vaandelkramer|z8_markt",
    "z8_lint": "anker_z8_lint|z8_lintjeskraam",
    # Hert
    "z8_loof": "z8_loof|z8_hert_zaal+3,0", "z8_twijg": "z8_twijg|z8_hert_poort+-3,-3", "z8_mikpunt": "z8_mikpunt|z8_hert_schietvloer",
    "z8_suizebol": "z8_suizebol|z8_hert_top+2,0", "z8_nootje": "z8_nootje|z8_hert_poort+-8,-2", "z8_hertwacht": "z8_hertwacht_1|z8_hert_poort+4,0",
    "z8_hertwacht_2": "z8_hertwacht_2|z8_hert_poort+2,4", "z8_hertwacht_3": "z8_hertwacht_3|z8_hert_poort+-4,2",
    # Zwaan
    "z8_odette": "z8_odette|z8_zwaan_zaal", "z8_satijn": "z8_satijn|z8_zwaan_brug+3,-3", "z8_pirouet": "z8_pirouet|z8_zwaan_oever+4,2",
    "z8_komma": "z8_komma|z8_zwaan+4,-4", "z8_veerman": "z8_veerman|z8_steiger+3,0", "z8_waterlelie": "z8_steiger+4,2",
    # Beer
    "z8_bram": "z8_bram_plek|z8_beer_zaal+0,-3", "z8_omhelm": "z8_omhelm_plek|z8_beer_poort+3,6", "z8_bouillon": "z8_bouillon_plek|z8_keuken+-2,-2",
    "z8_ketting": "z8_ketting_plek|z8_bastion_w+4,2", "z8_zoutbaard": "z8_zoutbaard_plek|z8_haven+-6,-4", "z8_branding": "z8_branding_plek|z8_vuurtoren+0,6",
    "z8_bertus": "z8_bertus_plek|z8_beer_zaal+3,0",
    # Das
    "z8_brie": "z8_das_arena+3,0", "z8_brie_na": "z8_brie_n|z8_brie_tafel", "z8_streng": "z8_streng_plek|z8_das_poort+2,-3",
    "z8_streng_na": "z8_tribune_das+3,0", "z8_keurig": "z8_keurig_plek|z8_das_poort+2,2", "z8_keurig_veld": "z8_das_arena+-8,4",
    "z8_recht": "z8_recht_plek|z8_das_thee+3,0", "z8_recht_veld": "z8_das_arena+-8,-4", "z8_stijf": "z8_das_arena+-5,8",
    "z8_grasmat": "z8_grasmat_plek|z8_das_tuin+3,0", "z8_elf": "z8_elf_plek|z8_das_achter+0,-6", "z8_elf_na": "z8_das_arena+4,4",
    "z8_knecht_1": "z8_tent_das+2,-3", "z8_knecht_2": "z8_tolbrug+3,6", "z8_knecht_3": "z8_das_was+2,0",
    # the sword, the pension, the outposts, the Jachtbos, the strip
    "z8_korstje": "z8_korstje|z8_zwaard+6,-2", "z8_gloei": "z8_gloei|z8_pension_kamer3",
    "z8_plakpoot": "z8_post_honing_bewoner|z8_post_honing+2,0", "z8_nietsaandehand": "z8_post_wacht_bewoner|z8_post_wacht+3,0",
    "z8_porselein": "z8_post_thee_bewoner|z8_post_thee+3,0", "z8_plonsveer": "z8_post_boot_bewoner|z8_post_boot+2,0",
    "z8_blaadje": "z8_post_boomhut_bewoner|z8_post_boomhut_top", "z8_vonkstil": "z8_post_kapel_bewoner|z8_post_kapel+2,0",
    "z8_gepast": "z8_post_tol_bewoner|z8_post_tol+2,0", "z8_stram": "z8_post_schildwacht_bewoner|z8_post_schildwacht+-3,0",
    "z8_zoek": "z8_nl_schildknaap", "z8_snurkema": "z8_nl_schildknaap+0,3", "z8_ruiltje": "z8_nl_tapijtrust+-2,2",
    "z8_spoorzoek": "z8_jachtbos+2,2", "z8_nergens": "z8_grensheuvel+2,0", "z8_harnas": "z8_ronde_tafel+3,0",
    "z8_graafgraaf": "z8_graafgraaf|z8_mol_zaal", "z8_kluit": "z8_kluit|z8_mol_kalender", "z8_rechtdoor": "z8_rechtdoor|z8_mol_gang",
    "z8_donker": "z8_donker|z8_mol_kijkbuis",
    "z8_graafgraaf_na": "z8_mol_boven+2,1",
    # teachers (De Driesprong)
    "z8_leermeester_smeden": "z8_smidse+3,3", "z8_leermeester_naaien": "z8_leermeester_naai|z8_smidse+-3,3",
    "z8_leermeester_brouwen": "z8_leermeester_kok|z8_smidse+0,5", "z8_leermeester_imkeren": "z8_leermeesters+4,0|z8_markt+4,4",
}
for _i, _t in enumerate(["z8_katrol_1+4,0", "z8_katrol_1+-4,3", "z8_katrol_2+4,0", "z8_katrol_2+-3,3", "z8_katrol_3+4,0", "z8_katrol_3+-3,3"], 1):
    NPC[f"z8_knuffelbeer_{_i}"] = f"z8_beer_knuffel_{_i if _i < 3 else _i + 1}|" + _t   # (two per terrace: 1, 2 / 4, 5 / 6.. -> y 66, 80, 92)
NPC["z8_knuffelbeer_5"] = "z8_beer_knuffel_7|z8_katrol_3+4,0"
NPC["z8_knuffelbeer_6"] = "z8_beer_knuffel_8|z8_katrol_3+-3,3"

POI = {   # own spots (the world's spots are looked up by id in Z8WereldPlekken)
    "z8_paard_gerust": "z8_paard_gerust|z8_stal+2,0", "z8_brood_proef": "z8_brood_proef|z8_zwaard+0,3", "z8_zwaard_trek": "z8_zwaard_trek|z8_zwaard",
    "z8_thee_schenk": "z8_thee_schenk|z8_zwaard+-4,2", "z8_kom_1": "z8_tent_das+2,-2", "z8_kom_2": "z8_tolbrug+3,5", "z8_kom_3": "z8_das_was+1,1",
    "z8_tak_1": "z8_valkenklif+-9,6", "z8_tak_2": "z8_valkenklif+-16,12", "z8_tak_3": "z8_valkenklif+-6,16",
    "z8_streep": "z8_post_schildwacht_streep|z8_post_schildwacht", "z8_nl_vuur": "z8_nl_tapijtrust+3,3",
    "z8_draak": "z8_draak|z8_pension+-94,34", "z8_lepel": "z8_post_honing_lepel|z8_post_honing", "z8_jacht_bos": "z8_post_kapel+-34,110", "z8_jacht_helling": "z8_beer_poort_buiten+0,-34|z8_beer_poort+0,-42",
    "z8_jacht_das": "z8_tolbrug+46,40",
}
VONDST = {   # find kind -> spots (only while their quest runs: Z8VerhaalPlekken.VONDST_QUEST)
    "z8_dichtregels": ["z8_tuin_1!", "z8_tuin_2!", "z8_tuin_3!", "z8_tuin_4!"],
    "z8_theebloem": ["z8_theebloem_1|z8_zwaard+-12,4", "z8_theebloem_2|z8_zwaard+8,-14", "z8_theebloem_3|z8_zwaard+14,6", "z8_zwaard+-28,10"],
    "z8_eikelknabbel": [f"z8_eikelknabbel_{i}|z8_hert_top+{i * 2 - 6},{3 - i}" for i in range(1, 6)],
    "z8_zwanenveer": ["z8_zwaan_oever+-6,3", "z8_zwaan_oever+10,4", "z8_zwaan_oever+-18,8", "z8_zwaan_oever+24,9", "z8_zwaan_oever+2,-6"],
    "z8_das_raar": [f"z8_das_raar_{i}|{a}" for i, a in enumerate(("z8_das_tuin+2,2", "z8_das_poort+-2,12", "z8_das_tuin+6,10", "z8_das_achter+0,2",
                                                                    "z8_das_achter+4,18"), 1)],
    "z8_molvlag": ["z8_akker_7+6,4", "z8_molvlag_tribune|z8_tribune_das", "z8_zwaan_bad"],
    "z8_haver": ["z8_akker_1+-8,5", "z8_akker_1+10,-6", "z8_akker_2+-7,6", "z8_akker_2+9,-4"],
    "z8_sporen": ["z8_nl_schildknaap+-14,6", "z8_nl_schildknaap+-23,-8", "z8_nl_schildknaap+-32,3"],
    "z8_onderdelen": ["z8_zeephelling+-9,5", "z8_zeephelling+11,7", "z8_zeephelling+-4,-8", "z8_finish+-4,6"],
    "z8_gasten": ["z8_kamer_1|z8_pension+-11,-16", "z8_nest_1|z8_pension+-14,10", "z8_badkuip_draak|z8_pension+11,4"],
    "z8_schaapjes": ["z8_pension+-24,18", "z8_pension+20,24", "z8_pension+-8,34", "z8_pension+34,10", "z8_pension+4,48"],
}
KNUFFEL = {"knuffel_1": "z8_lijst+-14,-8", "knuffel_2": "z8_zwaard+-9,9", "knuffel_3": "z8_reus+10,8", "knuffel_4": "z8_weergang_z|z8_zwaan+8,6",
           "knuffel_5": "z8_tribune_hert+-5,3", "knuffel_6": "z8_das_achter+6,10", "knuffel_7": "z8_pension+-14,12", "knuffel_8": "z8_das_slaapzaal|z8_opstelplaats+6,6"}
SCHAT = {"vuurtoren": "z8_vuurtoren_top+1,1", "tribune": "z8_schat_tribune|z8_tribune_beer+0,3", "zwaan": "z8_zwaan_staart+2,0"}
BRIEF = {"hobby": "z8_das_vogelhuisje|z8_das_tuin+-4,3", "verslag": "z8_jachtbos+-12,9", "bestelling": "z8_tolbrug+0,5", "duim": "z8_grensheuvel+-8,6",
         "bluf": "z8_brie_tafel+1,2"}


def ankers(pad):
    """id -> (x, y, z)"""
    uit = {}
    with open(WERELD, encoding="utf-8") as f:
        for m in re.finditer(r'Map\.entry\("(z8_[a-z0-9_]+)", new BlockPos\((-?\d+), (-?\d+), (-?\d+)\)\)', f.read()):
            uit[m[1]] = (int(m[2]), int(m[3]), int(m[4]))
    if pad and os.path.exists(pad):
        with open(pad, encoding="utf-8") as f:
            for k, v in json.load(f).items():
                p = v[0] if isinstance(v[0], list) else v
                uit[k] = tuple(int(c) for c in p[:3])
    return uit


class Wereld:
    """Wave 2: the stand blocks of the real map (npz with v, pal, b like zone 7's cache)."""
    def __init__(self, pad):
        import numpy as np
        sys.path.insert(0, os.path.join(HIER, ".."))
        sys.path.insert(0, os.path.join(HIER, "..", "zone7"))
        import loopcheck as LC
        self.LC = LC
        d = np.load(pad)
        self.v, pal, self.b = d["v"], [str(s) for s in d["pal"]], d["b"]
        k = []
        for s in pal:
            naam, _, rest = s.partition("[")
            props = dict(kv.split("=", 1) for kv in rest.rstrip("]").split(",") if "=" in kv) if rest else {}
            k.append(LC.PASS if naam in ("minecraft:air", "minecraft:cave_air") else LC.klasse(naam, props))
        self.k = np.array(k, np.int8)
        self.nat = np.array([s.startswith("minecraft:water") or "_door[" in s for s in pal], bool)
        self.geen = np.array([any(w in s for w in ("leaves", "chain", "lantern")) for s in pal], bool)

    def staan(self, x, y, z):
        i, j, k = int(x - self.b[0]), int(y - self.b[1]), int(z - self.b[2])
        X, Y, Z = self.v.shape
        if not (0 <= i < X and 2 <= j < Y - 2 and 0 <= k < Z):
            return False
        c = self.v[i, j - 1:j + 2, k]
        kl, LC = self.k[c], self.LC
        return (kl[0] in (LC.SOLID, LC.HALF, LC.STAIR, LC.DIRT_PATH) and kl[1] == LC.PASS and kl[2] == LC.PASS and not self.nat[c].any()
                and not self.geen[c[0]])

    def snap(self, x, y, z, r=6, dy=5):
        offs = sorted(((a, b, c) for a in range(-r, r + 1) for c in range(-r, r + 1) for b in range(-dy, dy + 1)),
                      key=lambda t: (max(abs(t[0]), abs(t[2])) + 1.5 * abs(t[1]), abs(t[0]) + abs(t[2])))
        for a, b, c in offs:
            if self.staan(x + a, y + b, z + c):
                return (x + a, y + b, z + c)
        return None


def main():
    def optie(naam, anders=None):
        return sys.argv[sys.argv.index(naam) + 1] if naam in sys.argv else anders

    A = ankers(optie("--ankers", os.path.join(HIER, "ankers8.json")))
    cache = optie("--cache")
    W = Wereld(cache) if cache else None
    uit, mis, los = {}, [], 0

    def plaats(pid, spec):
        nonlocal los
        vast = spec.endswith("!")
        for alt in spec.rstrip("!").split("|"):
            a, _, d = alt.partition("+")
            if a not in A:
                continue
            dd = [int(v) for v in d.split(",")] if d else [0, 0]
            x, y, z = A[a][0] + dd[0], A[a][1] + (dd[2] if len(dd) > 2 else 0), A[a][2] + dd[1]
            if W and not vast:
                q = W.snap(x, y, z) or W.snap(x, y, z, 14, 14)
                if q is None:
                    mis.append(pid)
                else:
                    x, y, z = q
            uit[pid] = (x, y, z)
            return
        raise SystemExit(f"{pid}: no anchor of {spec}")

    for k, s in NPC.items():
        plaats("npc:" + k, s)
    for k, s in POI.items():
        plaats("poi:" + k, s)
    for soort, l in VONDST.items():
        for i, s in enumerate(l, 1):
            plaats(f"vondst:{soort}:{i}", s)
    for k, s in KNUFFEL.items():
        plaats("knuffel:" + k, s)
    for k, s in SCHAT.items():
        plaats("schat:" + k, s)
    for k, s in BRIEF.items():
        plaats("brief:" + k, s)
    regels = [f'            Map.entry("{k}", new BlockPos({v[0]}, {v[1]}, {v[2]})),' for k, v in uit.items()]
    regels[-1] = regels[-1].rstrip(",")
    for k in mis:
        print("not snapped:", k, uit[k])
    print(f"{len(uit)} spots, {len(mis)} not snapped, {len(A)} anchors, {'snapped' if W else 'NOT snapped (no --cache)'}")
    if "--droog" in sys.argv:
        print("\n".join(regels))
        return
    with open(JAVA, encoding="utf-8", newline="") as f:
        src = f.read()
    nieuw, n = re.subn(r"(// GENERATED-BEGIN[^\n]*\n).*?(\n\s*// GENERATED-END)", lambda m: m.group(1) + "\n".join(regels) + m.group(2), src, flags=re.S)
    assert n == 1, "markers missing in Z8VerhaalPlekken.java"
    with open(JAVA, "w", encoding="utf-8", newline="") as f:
        f.write(nieuw)


if __name__ == "__main__":
    main()
