"""Zone 9 story spots (slice verhaal): every NPC / find / letter / strip / treasure / own poi of Het Opengeslagen Boek, planned RELATIVE to an
anchor and written into the GENERATED block of src/main/java/nl/juiced/guhs/feature/vadsrijk/zone9/verhaal/Z9VerhaalPlekken.java.

Anchors (later wins): the numbers in Z9WereldPlekken.java; verhaal9_ankers.json (the builders' spots of geb1..geb4, names z9_<nn>_<place>,
taken from their branches on 2026-12-01); --ankers <file> (the world slice's own alias table, same names). A spec is
"<anchor>[+dx,dz[,dy]]" with alternatives after '|': the first anchor that exists wins.
Wave 2 (the real map): --tegels (or --cache: maak9's _cache/z9_wereld.npz) snaps every spot onto a place you can walk to and reports who
stands in something or cannot be reached. "!" at the end: keep the place (water, a prop, a roof edge).
From the project root:   python tools/vadsrijk/zone9/verhaalplek9.py [--droog] [--ankers f] [--tegels | --cache]
"""
import json
import os
import re
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
VR = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone9")
JAVA = os.path.join(VR, "verhaal", "Z9VerhaalPlekken.java")
WERELD = os.path.join(VR, "wereld", "Z9WereldPlekken.java")

# npc -> number of its tale (its anchor is z9_<nn>_<npc>); De Boekenlegger has none
TALE = {1: "vlechtje optijd huurder", 2: "wekker doornguhsje", 3: "wafel peperkoek kaas wolf", 4: "kleinejan tukje",
        5: "guhcinderella schoenlepel poef truffel", 6: "roodguhpje wolfbed stamppot kiek",
        7: "sneeuwguhtje nat natter natst plons spetter drup handdoek spiegel kijkmij", 8: "kikkerblub stuiter hein", 9: "lelijk kwaak reiger",
        10: "guheizer sleep slip niks noppes zegthet", 11: "alice haas hoedenguh grijnsguh hartenguhgin remise pietje",
        12: "gelaarsd markies grootspraak", 13: "repelguhtje vlasje nogmeer nogmeer_tuin"}
NPC = {"z9_" + n: "z9_" + n for n in "kantlijn voetnoot zetfout garen leeslamp kolom hoofdletter".split()}
for _nn, _l in TALE.items():
    for _n in _l.split():
        NPC["z9_" + _n] = f"z9_{_nn:02d}_{_n}"
NPC.update({
    "z9_geeuw": "z9_02_geeuw_buiten|z9_02_geeuw", "z9_guhbin": "z9_guhbin_guhbin|z9_04_guhbin_npc|z9_04_guhbin+3,9", "z9_koor": "z9_09_koor_3|z9_09_koor",
    "z9_links": "z9_12_laarzenmaker", "z9_nogmeer_bezoek": "z9_12_nogmeer",
    "z9_wolf": "z9_03_wolf+-1,0", "z9_guheizer": "z9_10_guheizer+0,1",   # (head clear of the lantern; off the throne)
})

POI = {   # quest places (the builders' spots; the world's own spots are looked up by id in Z9WereldPlekken)
    "z9_toren_kamer": "z9_01_toren_kamer|z9_toren_kamer", "z9_klit": "z9_01_klit_1", "z9_vlecht_spel": "z9_01_vlecht_spel", "z9_roetsj_op": "z9_01_roetsj_op",
    "z9_roetsj_af": "z9_01_roetsj_af",
    "z9_heg_1": "z9_02_heg_1", "z9_heg_2": "z9_02_heg_2", "z9_heg_3": "z9_02_heg_3", "z9_heg_1_binnen": "z9_02_heg_1_binnen", "z9_heg_2_binnen": "z9_02_heg_2_binnen",
    "z9_heg_3_binnen": "z9_02_heg_3_binnen", "z9_doorn_uitgang": "z9_02_uitgang", "z9_doorn_kamer": "z9_02_doorn_kamer|z9_02_kamer|z9_doorn_kamer",
    "z9_nachtkastje": "z9_02_wekker", "z9_voeteneind": "z9_02_voeteneind", "z9_doorn_keuken": "z9_02_keuken", "z9_melkflessen": "z9_02_melk",
    "z9_bouwkoek": "z9_bouwkoek_1|z9_03_bigguhs+-54,-23", "z9_wolfveld": "z9_03_veldbaas", "z9_wolf_soep": "z9_03_soep", "z9_bouw_1": "z9_03_bouw_1",
    "z9_bouw_2": "z9_03_bouw_2", "z9_bouw_3": "z9_03_bouw_3",
    "z9_guhbin_plateau": "z9_04_plateau", "z9_appelschot": "z9_04_appelschot", "z9_mandje_1": "z9_10_winkel_deur", "z9_mandje_2": "z9_10_winkel_deur+3,1",
    "z9_mandje_3": "z9_10_winkel_deur+-3,1",
    "z9_muiltje": "z9_05_muiltje", "z9_pompoen": "z9_05_pompoen_1", "z9_klok": "z9_05_klok|z9_klok", "z9_wijzer": "z9_05_wijzer",
    "z9_kruimel": "z9_06_kruimel_1|z9_kantlijnbos", "z9_soep": "z9_06_soep",
    "z9_bedjes": "z9_07_handdoek_4", "z9_appelboom": "z9_07_appel_1", "z9_oven": "z9_07_oven", "z9_spiegelvraag": "z9_07_spiegelvraag",
    "z9_ballenkelder": "z9_08_ballenkelder|z9_ballenkelder", "z9_vangplek": "z9_08_vangplek", "z9_kus": "z9_08_kus",
    "z9_koor_spel": "z9_09_koor_spel", "z9_oversteken": "z9_09_oversteek_van", "z9_spiegelwater": "z9_09_spiegel_plank|z9_spiegelwater",
    "z9_winkel": "z9_10_winkel|z9_winkel", "z9_pakje_1": "z9_10_pakje_1", "z9_pakje_2": "z9_10_pakje_2", "z9_pakje_3": "z9_10_pakje_3", "z9_pakje_af": "z9_10_pakje_af",
    "z9_sleep_start": "z9_10_sleep_start", "z9_sleep_eind": "z9_10_sleep_eind",
    "z9_hol_landing": "z9_11_landing", "z9_flesje": "z9_11_flesje", "z9_theetafel": "z9_11_theetafel|z9_theetafel", "z9_pion_spoor": "z9_11_spoor_1",
    "z9_schaak": "z9_11_schaak|z9_schaak",
    "z9_testrondje": "z9_12_testrondje", "z9_bordje": "z9_bordje_1|z9_rechts_1|z9_brug_2+71,-58,36", "z9_touw_1": "z9_12_touw_1", "z9_touw_2": "z9_12_touw_2",
    "z9_touw_3": "z9_12_touw_3",
    "z9_spin": "z9_13_spin", "z9_vuur": "z9_13_vuur|z9_vuur", "z9_raad": "z9_13_repelguhtje",
    "z9_toren_top": "z9_01_uitkijk|z9_toren_top", "z9_laars_hoed": "z9_12_hoed|z9_laars_hoed",
    "z9_cam_1": "anker_z9_10_cam_1!", "z9_cam_2": "anker_z9_10_cam_2!",
    "z9_vuurblok": "z9_kampvuur_vuur|z9_13_vuur+0,-2!", "z9_noordvuur": "z9_kampvuur_noordlint|z9_noordlint!",
    # where the tracker points for a hunt (outside every circle + 8; a game test checks it)
    "z9_jacht_haag": "z9_doorn+0,47", "z9_jacht_inkt": "z9_inktpot+-40,0", "z9_jacht_vouw": "z9_brug_2+21,-58", "z9_jacht_links": "z9_guhbin+44,-69",
    "z9_jacht_rechts": "z9_kast+-52,-70", "z9_jacht_linkerrand": "z9_blubs+-56,-55,-8", "z9_jacht_rechterrand": "z9_theetafel+75,-90,-10",
}
VONDST = {   # find kind -> spots (only while their quest runs: Z9VerhaalPlekken.VONDST_QUEST)
    "z9_klit": ["z9_01_klit_1", "z9_01_klit_2", "z9_01_klit_3"],
    "z9_pannenkoek": ["z9_02_pannenkoek_1", "z9_02_pannenkoek_2", "z9_02_pannenkoek_3"],
    "z9_bouwkoek": ["z9_bouwkoek_1|z9_03_bigguhs+-54,-23", "z9_bouwkoek_2|z9_03_bigguhs+51,-68", "z9_bouwkoek_3|z9_03_bigguhs+71,-18", "z9_bouwkoek_4|z9_03_bigguhs+6,32"],
    "z9_pompoen": ["z9_05_pompoen_1", "z9_05_pompoen_2", "z9_05_pompoen_3", "z9_05_pompoen_4"],
    "z9_kruimel": [f"z9_06_kruimel_{i + 1}|z9_kantlijnbos+{(0, 3, -2, 2, -1, 3)[i]},{-60 + 18 * i}" for i in range(6)],
    "z9_appel": ["z9_07_appel_1", "z9_07_appel_2", "z9_07_appel_3", "z9_07_appel_4"],
    "z9_pion_spoor": ["z9_11_spoor_1", "z9_11_spoor_2", "z9_11_spoor_3"],
    "z9_bordje": ["z9_bordje_1|z9_brug_2+71,-58,36", "z9_bordje_2|z9_brug_2+181,-118,32", "z9_bordje_3|z9_brug_2+191,-8,32", "z9_bordje_4|z9_brug_2+91,12,36",
                  "z9_bordje_5|z9_brug_2+191,-158,32"],
}
# the 32 strips, place -> the number of its sentence (not in order); per tale outside and inside, then the six others
STROOK_PLEK = [s for nn in range(1, 14) for s in (f"z9_{nn:02d}_strook_1", f"z9_{nn:02d}_strook_2")] + [
    "z9_inktpot_top", "z9_ezelsoor_onder+2,-2", "z9_letter_e", "z9_brug_2+0,0,-3!", "z9_duim+5,-4", "z9_legger_strook"]
STROOK_NR = [14, 3, 27, 9, 6, 21, 1, 30, 18, 11, 25, 5, 16, 32, 8, 23, 12, 29, 2, 19, 26, 7, 31, 15, 4, 22, 10, 28, 17, 24, 13, 20]
assert sorted(STROOK_NR) == list(range(1, 33)) and len(STROOK_PLEK) == 32
SCHAT = {"ezelsoor": "z9_ezelsoor_onder", "lint": "z9_lint", "rug": "z9_rug"}
BRIEF = {"knip": "z9_10_winkel+2,2", "strook": "z9_ezelsoor_onder+-3,2"}


def ankers(extra):
    """id -> (x, y, z)"""
    uit = {}
    with open(WERELD, encoding="utf-8") as f:
        for m in re.finditer(r'Map\.entry\("(z9_[a-z0-9_]+)", new BlockPos\((-?\d+), (-?\d+), (-?\d+)\)\)', f.read()):
            uit[m[1]] = (int(m[2]), int(m[3]), int(m[4]))
    for pad in (os.path.join(HIER, "verhaal9_ankers.json"), extra):
        if pad and os.path.exists(pad):
            with open(pad, encoding="utf-8") as f:
                for k, v in json.load(f).items():
                    p = v.get("p", v) if isinstance(v, dict) else v
                    p = p[0] if isinstance(p[0], list) else p
                    uit[k] = tuple(int(c) for c in p[:3])
    return uit


class Wereld:
    """Wave 2: the real tiles (or, --cache, maak9's npz): who can stand where, and what you can walk to."""
    # where you come in: the ribbon, and the places only a moment brings you to (the hedge of Doornguhsje, the fall in Guhland)
    START = [(5956, 65, -1400)]
    BINNEN = ("z9_02_heg_1_binnen", "z9_02_heg_2_binnen", "z9_02_heg_3_binnen", "z9_11_landing")
    Y1, Y2 = 52, 180

    def __init__(self, npz, A):
        import ctypes
        import numpy as np
        from scipy.sparse import coo_matrix
        from scipy.sparse.csgraph import breadth_first_order
        ctypes.windll.kernel32.SetPriorityClass(ctypes.windll.kernel32.GetCurrentProcess(), 0x4000)
        sys.path.insert(0, HIER)
        import tegelwereld9 as TW
        W = TW.Npz(self.Y1, self.Y2) if npz else TW.Tegels(y1=self.Y1, y2=self.Y2)
        W.v = np.ascontiguousarray(W.v)
        self.W, self.KE = W, TW.KE
        L = self.L = TW.KE.Lopen(W)
        N = len(L.n)
        Gj = coo_matrix((np.ones(len(L.a) + len(L.ja), np.int8), (np.r_[L.a, L.ja], np.r_[L.b, L.jb])), shape=(N, N)).tocsr()
        self.ren, self.spr = np.zeros(N, bool), np.zeros(N, bool)
        for p in self.START + [A[k] for k in self.BINNEN]:
            n = L.node(p, 3)
            if n < 0:
                print("no start at", p)
                continue
            self.ren |= L.lab == L.lab[n]
            self.spr[breadth_first_order(Gj, n, return_predecessors=False)] = True
        self.spr |= self.ren
        lucht = np.array([x in ("minecraft:air", "minecraft:cave_air") or x.startswith("minecraft:light[") or "_carpet" in x for x in W.pal], bool)
        nat = np.array(["water" in x and "waterlogged=false" not in x for x in W.pal], bool)
        i, j, k = L.n.T
        hier, op = W.v[i, j, k], W.v[i, np.minimum(j + 1, W.s[1] - 1), k]
        half = L.half[i, j, k]
        self.vrij = (lucht[hier] | half) & lucht[op] & ~nat[hier]   # nothing grows or lies where you stand
        ding = np.array(["vr_z9_ding_" in x for x in W.pal], bool)   # (figuren's loose models belong to who stands there: Vlechtje's hair)
        self.vrij |= ding[hier] & lucht[op] & ~nat[hier]
        self.kist = self.vrij & lucht[hier] & ~half & self.ren   # (an empty cell: SchatKistjes puts a chest there)

    def naast(self, p, r, dy, masker):
        """The nearest node of masker within r / dy (None = none)."""
        import numpy as np
        L, o = self.L, self.W.o
        i, j, k = (int(p[q]) - o[q] for q in range(3))
        NX, NY, NZ = L.k.shape
        a, b, c = max(0, i - r), max(0, j - dy), max(0, k - r)
        box = L.ids[a:min(NX, i + r + 1), b:min(NY, j + dy + 1), c:min(NZ, k + r + 1)]
        ii = np.argwhere(box >= 0)
        if not len(ii):
            return None
        n = box[ii[:, 0], ii[:, 1], ii[:, 2]]
        m = masker[n]
        if not m.any():
            return None
        ii, n = ii[m], n[m]
        d = (ii[:, 0] + a - i) ** 2 + (ii[:, 2] + c - k) ** 2 + 1.5 * (ii[:, 1] + b - j) ** 2
        q = ii[int(d.argmin())]
        return (int(q[0] + a + o[0]), int(q[1] + b + o[1]), int(q[2] + c + o[2]))

    def blok(self, x, y, z):
        return self.W.get(x, y, z)


def main():
    def optie(naam):
        return sys.argv[sys.argv.index(naam) + 1] if naam in sys.argv else None

    A = ankers(optie("--ankers"))
    W = Wereld("--cache" in sys.argv, A) if "--cache" in sys.argv or "--tegels" in sys.argv else None
    uit, mis, terugval, rapport = {}, [], [], {}

    def zet(pid, p):
        """An NPC: a free place to stand at most 2 away (its own high chair, bed or branch is left alone), a reachable place next to it to
        talk from. Anything else: the nearest place you can walk to (rather running than jumping)."""
        soort = pid.split(":")[0]
        if soort == "npc":
            bereik = W.naast(p, 4, 4, W.ren) or W.naast(p, 4, 4, W.spr)
            q = W.naast(p, 2, 2, W.vrij & W.spr) or W.naast(p, 1, 1, W.vrij)
            if not bereik:
                rapport.setdefault("npc without a place to talk from", []).append((pid, p))
            if q is None:
                rapport.setdefault("npc without a free place to stand", []).append((pid, p, W.blok(*p), W.blok(p[0], p[1] - 1, p[2])))
                return p
            if max(abs(q[i] - p[i]) for i in range(3)) > 0:
                rapport.setdefault("npc moved", []).append((pid, p, q, W.blok(*p)))
            return q
        if soort == "schat":
            q = W.naast(p, 8, 4, W.kist)
            if q:
                return q
        for r, dy in ((2, 2), (4, 4), (8, 6)) + (((30, 20),) if "jacht" in pid else ()):
            q = W.naast(p, r, dy, W.ren) or W.naast(p, r, dy, W.spr)
            if q:
                n = W.L.node(q, 0)
                if not W.ren[n]:
                    rapport.setdefault("only by jumping", []).append((pid, q))
                if r > 2:
                    rapport.setdefault("moved more than 2", []).append((pid, p, q))
                return q
        rapport.setdefault("UNREACHABLE", []).append((pid, p))
        mis.append(pid)
        return p

    def plaats(pid, spec):
        vast = spec.endswith("!")
        for nr, alt in enumerate(spec.rstrip("!").split("|")):
            a, _, d = alt.partition("+")
            if a not in A:
                continue
            dd = [int(v) for v in d.split(",")] if d else [0, 0]
            x, y, z = A[a][0] + dd[0], A[a][1] + (dd[2] if len(dd) > 2 else 0), A[a][2] + dd[1]
            if W and not vast and not a.startswith("anker_"):
                x, y, z = zet(pid, (x, y, z))
            if nr or not a.startswith(("z9_", "anker_")) or d:
                terugval.append(pid)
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
    for s, nr in zip(STROOK_PLEK, STROOK_NR):
        plaats(f"strook:{nr}", s)
    for k, s in SCHAT.items():
        plaats("schat:" + k, s)
    for k, s in BRIEF.items():
        plaats("brief:" + k, s)
    regels = [f'            Map.entry("{k}", new BlockPos({v[0]}, {v[1]}, {v[2]})),' for k, v in uit.items()]
    regels[-1] = regels[-1].rstrip(",")
    for k, l in rapport.items():
        print(f"{k}: {len(l)}")
        for x in l:
            print("   ", *x)
    npc = [(k, v) for k, v in uit.items() if k.startswith("npc:")]
    for i, (k, v) in enumerate(npc):
        for k2, v2 in npc[:i]:
            if max(abs(v[0] - v2[0]), abs(v[2] - v2[2])) < 2 and abs(v[1] - v2[1]) < 3:
                print("NPCs in each other:", k, v, k2, v2)
    print(f"{len(uit)} spots, {len(mis)} not snapped, {len(A)} anchors, {'snapped' if W else 'NOT snapped (no --tegels)'}; by offset or fallback: {terugval}")
    if "--droog" in sys.argv:
        print("\n".join(regels))
        return
    with open(JAVA, encoding="utf-8", newline="") as f:
        src = f.read()
    nieuw, n = re.subn(r"(// GENERATED-BEGIN[^\n]*\n).*?(\n\s*// GENERATED-END)", lambda m: m.group(1) + "\n".join(regels) + m.group(2), src, flags=re.S)
    assert n == 1, "markers missing in Z9VerhaalPlekken.java"
    with open(JAVA, "w", encoding="utf-8", newline="") as f:
        f.write(nieuw)


if __name__ == "__main__":
    main()
