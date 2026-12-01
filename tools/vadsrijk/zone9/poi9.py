"""Zone 9 POIs: every anchor of the builders (ankers9.json, written by maak9) under ONE name -> Z9WereldPlekken.java, Z9Aliassen.java (npc-id
and poi-id -> spot), Z9Wegen.java, POI_Z9.md, guhs_vw_tools/ZONE9_PLEKKEN.md and Z9_ALIAS.json.

    python poi9.py            # after maak9.py: spots snapped onto the real tiles (GEBOUWD = true)
    python poi9.py --npz      # the same on _cache/z9_wereld.npz (before the tiles)

Names (Z9_IDS.md 8): an anchor of tale nn is z9_<nn>_<spot>; a poi keeps its VERHAAL9 id; an npc stands on the anchor NPC says.
"""
import json
import os
import re
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import plan9 as P9  # noqa: E402

ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
JMAP = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone9", "wereld")
JAVA = os.path.join(JMAP, "Z9WereldPlekken.java")
MD = os.path.join(ROOT, "POI_Z9.md")
TOOLS = os.path.abspath(os.path.join(ROOT, "..", "guhs_vw_tools"))
ANKERS = os.path.join(HIER, "ankers9.json")

VOOR = [("z9_toren_", 1), ("z9_doorn_", 2), ("z9_bigguhs_", 3), ("z9_guhbin_", 4), ("z9_balzaal_", 5), ("z9_oma_", 6), ("z9_blubs_", 7), ("z9_kikker_", 8), ("z9_lelijk_", 9), ("z9_kast_", 10),
        ("z9_hol_", 11), ("z9_theetafel_", 11), ("z9_schaak_", 11), ("z9_laars_", 12), ("z9_repel_", 13)]
ACHTER = {"bordje": "slotbord", "ingang": "pad", "strook_buiten": "strook_1", "strook_wiel": "strook_1", "strook_tuin": "strook_1", "strook_stapsteen": "strook_1",
          "strook_binnen": "strook_2", "strook_klok": "strook_2", "strook_bed": "strook_2", "strook_spiegel": "strook_2"}
# poi id -> anchor (after normalising); a poi that is not here is its own anchor
POI = {"z9_toren": "z9_01_toren", "z9_toren_kamer": "z9_01_toren_kamer", "z9_toren_top": "z9_01_uitkijk", "z9_doorn_kamer": "z9_02_kamer", "z9_balzaal": "z9_05_balzaal", "z9_klok": "z9_05_klok",
       "z9_oma": "z9_06_oma", "z9_blubs": "z9_07_blubs", "z9_kikker": "z9_08_kikker", "z9_ballenkelder": "z9_08_ballenkelder", "z9_schelp": "z9_09_schelp", "z9_spiegelwater": "z9_09_spiegelwater",
       "z9_kast": "z9_10_kast", "z9_winkel": "z9_10_winkel", "z9_laars_hoed": "z9_12_hoed"}
NPC = {1: "vlechtje optijd huurder", 2: "geeuw wekker doornguhsje", 3: "wafel peperkoek kaas wolf", 4: "guhbin kleinejan tukje", 5: "guhcinderella schoenlepel poef truffel",
       6: "roodguhpje wolfbed stamppot kiek", 7: "sneeuwguhtje nat natter natst plons spetter drup handdoek spiegel kijkmij", 8: "kikkerblub stuiter hein", 9: "lelijk kwaak koor reiger",
       10: "guheizer sleep niks noppes zegthet", 11: "alice haas hoedenguh grijnsguh hartenguhgin remise pietje", 12: "gelaarsd markies grootspraak links", 13: "repelguhtje vlasje nogmeer",
       0: "kantlijn voetnoot zetfout garen leeslamp kolom hoofdletter"}
NPC_ANDERS = {"z9_links": "z9_12_laarzenmaker", "z9_koor": "z9_09_koor_5"}
# extra spots of an npc (other quest states, a second figure)
NPC_EXTRA = {"z9_nogmeer@12": "z9_12_nogmeer", "z9_nogmeer@tuin": "z9_13_nogmeer_tuin", "z9_vlasje@tuin": "z9_13_vlasje_tuin", "z9_sleep@slip": "z9_10_slip", "z9_geeuw@buiten": "z9_02_geeuw_buiten"}
HERNOEM = {"z9_12_links": "z9_12_laarzenmaker"}
# counters: their spots also as z9_<teller>_<n>
TELLERS = {"klit": (1, "klit", 3), "pannenkoek": (2, "pannenkoek", 3), "pompoen": (5, "pompoen", 4), "kruimel": (6, "kruimel", 6), "pion_spoor": (11, "spoor", 3)}
EIGEN = {"z9_02_pad": (5699, 91, -1051, "before the outer hedge wall (no path)"), "z9_03_pad": (5791, 102, -1213, "end of the path"), "z9_04_pad": (5810, 103, -1106, "end of the path"),
         "z9_11_pad": (6162, 95, -1196, "end of the path"), "z9_12_pad": (6088, 99, -1332, "end of the path"), "z9_13_pad": (6086, 100, -1151, "end of the path")}
GEEN_STAND = ("z9_kampvuur_", "z9_ezelsoor", "z9_13_vuurblok", "z9_03_hooi_top")
GEEN_STAND_EIND = ("_decor", "_slotbord")
VERPLICHT = ("slotbord", "decor", "pad", "strook_1", "strook_2")
# areas: id, shape, numbers, biome, min level, max level, town, safe
R, D = "rond", "doos"
GEBIEDEN = [
    ("z9_boekenlegger", R, (5994, -984, 0, 26, None, None), "boek_legger", 79, 86, True, True),
    ("z9_toren_kamer", R, (5782, -1360, 0, 10, 133, 150), "boek", 79, 80, False, True),
    ("z9_doorn_kamer", R, (5714, -1097, 0, 8, 115, 126), "boek_doorn", 82, 83, False, True),
    ("z9_klok", R, (6167, -1374, 0, 10, 116, 132), "boek", 83, 84, False, True),
    ("z9_ballenkelder", R, (6170, -1149, 0, 16, 69, 86), "boek", 82, 83, False, True),
    ("z9_spiegelwater", R, (5906, -1117, 0, 11, 56, 72), "boek_vouw", 81, 82, False, True),
    ("z9_winkel", R, (6092, -1251, 0, 7, 101, 110), "boek", 83, 84, False, True),
    ("z9_hol", R, (6175, -1252, 0, 29, 60, 92), "boek", 84, 85, False, True),
    ("z9_vuur", R, (6104, -1165, 0, 8, 96, 112), "boek", 84, 85, False, True),
    ("z9_schaak", R, (6184, -1234, 0, 23, 93, 112), "boek", 84, 85, False, True),
    ("z9_toren", R, (5782, -1364, 0, 30, None, None), "boek", 79, 80, False, True),
    ("z9_doorn", R, (5702, -1086, 0, 36, None, None), "boek_doorn", 82, 83, False, True),
    ("z9_bigguhs", R, (5787, -1258, 0, 47, None, None), "boek", 80, 82, False, True),
    ("z9_guhbin", R, (5806, -1143, 0, 38, None, None), "boek", 80, 81, False, True),
    ("z9_balzaal", R, (6171, -1384, 0, 36, None, None), "boek", 83, 84, False, True),
    ("z9_oma", R, (5708, -1212, 0, 30, None, None), "boek", 81, 82, False, True),
    ("z9_blubs", R, (5711, -1313, 0, 31, None, None), "boek", 81, 82, False, True),
    ("z9_kikker", R, (6174, -1131, 0, 34, None, None), "boek", 82, 83, False, True),
    ("z9_lelijk", D, (5881, -1175, 5931, -1105), "boek_vouw", 81, 82, False, True),
    ("z9_kast", R, (6072, -1262, 0, 33, None, None), "boek", 83, 84, False, True),
    ("z9_alice", R, (6166, -1241, 0, 46, None, None), "boek", 84, 85, False, True),
    ("z9_laars", R, (6084, -1365, 0, 34, None, None), "boek", 82, 83, False, True),
    ("z9_klos", R, (6090, -1181, 0, 30, None, None), "boek", 84, 85, False, True),
    ("z9_haag", R, (5702, -1086, 42, 62, None, None), "boek_doorn", 82, 83, False, False),
    ("z9_inkt", R, (6080, -1108, 22, 64, None, None), "boek_inkt", 83, 85, False, False),
    ("z9_vouw", D, (5905, -1465, 5975, -1035), "boek_vouw", 81, 82, False, False),
    ("z9_links", D, (5687, -1433, 5904, -1067), "boek", 79, 81, False, False),
    ("z9_rechts", D, (5976, -1433, 6193, -1067), "boek", 82, 84, False, False),
    ("z9_linkerrand", D, (5637, -1483, 5904, -1017), "boek_kaft", 80, 82, False, False),
    ("z9_rechterrand", D, (5976, -1483, 6243, -1017), "boek_kaft", 83, 86, False, False),
    ("z9_boek", D, (5568, -1664, 6335, -891), "boek", 79, 86, False, False)]


def norm(k):
    """The one name of an anchor (None: it has another, better one)."""
    kaal = k[6:] if k.startswith("anker_") else k
    for v, nn in VOOR:
        if kaal.startswith(v):
            kaal = "z9_%02d_%s" % (nn, kaal[len(v):])
            break
    m = re.match(r"z9_(\d\d)_(.*)$", kaal)
    if m and m.group(2) in ACHTER:
        kaal = "z9_%s_%s" % (m.group(1), ACHTER[m.group(2)])
    kaal = HERNOEM.get(kaal, kaal)
    return ("z9_anker_" + kaal[3:]) if k.startswith("anker_") else kaal


def verzamel():
    A = json.load(open(ANKERS, encoding="utf-8"))
    npcs = {n for l in NPC.values() for n in l.split()}
    alle, tabel = {}, {}
    for k, (p, yaw, wat) in A.items():
        n = norm(k)
        if n == k and k[3:] in npcs and k not in ("z9_guhbin", "z9_doorn") and k[3:] not in NPC[0].split():
            tabel[k] = None                                               # a bare npc name: the same spot as z9_<nn>_<npc>
            continue
        assert n not in alle or alle[n][0] == tuple(p), (n, alle[n], p, k)
        alle[n] = (tuple(int(q) for q in p), int(yaw), wat)
        tabel[k] = n
    for k, (x, y, z, w) in EIGEN.items():
        alle.setdefault(k, ((x, y, z), 180, w))
    poi = {}
    for k, n in POI.items():
        assert n in alle, (k, n)
        alle[k] = alle[n]
        poi[k] = n
    npc = {}
    for nn, l in NPC.items():
        for q in l.split():
            n = NPC_ANDERS.get("z9_" + q, "z9_%02d_%s" % (nn, q) if nn else "z9_" + q)
            assert n in alle, ("npc zonder anker", q, n)
            npc["z9_" + q] = n
    for k, n in NPC_EXTRA.items():
        assert n in alle, (k, n)
        npc[k] = n
    for t, (nn, s, aantal) in TELLERS.items():
        for q in range(1, aantal + 1):
            alle["z9_%s_%d" % (t, q)] = alle["z9_%02d_%s_%d" % (nn, s, q)]
    alle["z9_terugportaal"] = alle["z9_anker_terugportaal"]
    x, y, z = alle["z9_vuur"][0]                                          # the secret fire: exactly 2 north of its spot
    alle["z9_kampvuur_vuur"] = ((x, y, z - 2), 0, "campfire block of the secret fire")
    alle["z9_13_vuur"] = alle["z9_vuur"]
    alle["z9_guhbin_guhbin"] = alle["z9_04_guhbin"]
    h = alle["z9_03_hooiberg"][0]
    alle["z9_03_hooi_top"] = ((h[0] - 7, h[1] + 6, h[2] - 1), 90, "landing on the haystack (spelen9)")
    for nn in range(1, 14):
        for s in VERPLICHT:
            assert "z9_%02d_%s" % (nn, s) in alle, ("ontbreekt", nn, s)
    uit = [k for k, v in alle.items() if not (P9.X1 <= v[0][0] < P9.X2 and P9.Z1 <= v[0][2] < P9.Z2)]
    assert not uit, uit
    return alle, tabel, poi, npc


def stand(k):
    if k == "z9_ezelsoor_onder":
        return True
    return not (k.startswith(GEEN_STAND + ("z9_anker_", "z9_terugportaal")) or k.endswith(GEEN_STAND_EIND))


def snap(alle, npz):
    import tegelwereld9 as TW
    K = TW.Npz() if npz else TW.Tegels()
    mis, schuif = [], []
    for k, (p, yaw, w) in sorted(alle.items()):
        if not stand(k):
            continue
        q = K.snap(p, 2, 2) or K.snap(p, 6, 6)
        if q is None:
            mis.append((k, p))
        elif q != tuple(p):
            schuif.append((k, p, q))
            alle[k] = (q, yaw, w)
    return mis, schuif


def schrijf_wegen():
    import maak9
    P = maak9.plan()
    W = {n: (p, br) for n, (p, ph, br) in P.wegen.items()}
    W.update({"pad_" + n: (p, 3) for n, p in P.paden.items()})
    import margebos as MB
    W["bospad"] = (np.array(MB.PAD), 3)
    W["boekenlegger"] = (np.array([(5961, -1003), (5967, -999), (5973, -994), (5981, -989)]), 4)
    rijen = []
    for n, (p, br) in sorted(W.items()):
        q = [tuple(int(round(v)) for v in r) for r in (p if len(p) < 12 else np.vstack([p[::8], p[-1:]]))]
        rijen.append('        m.put("%s", new Weg(%s, new int[][] {%s}));' % (n, round(br / 2, 1), ", ".join("{%d, %d}" % r for r in q)))
    st = {n: [tuple(int(round(v)) for v in r) for r in np.vstack([p[::6], p[-1:]])] for n, p in P.stroom.items()}
    src = """package nl.juiced.guhs.feature.vadsrijk.zone9.wereld;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * GENERATED by tools/vadsrijk/zone9/poi9.py: the ribbon, the roads and the paths of Het Opengeslagen Boek (name -> half width, polyline x/z),
 * for Spawners.registreerPad; and the two ink streams (for the biome).
 */
public final class Z9Wegen {
    public record Weg(double breedte, int[][] punten) {
    }

    public static final Map<String, Weg> ALLE;
    public static final int[][][] INKTSTROMEN = {%s};

    static {
        Map<String, Weg> m = new LinkedHashMap<>();
%s
        ALLE = Collections.unmodifiableMap(m);
    }

    private Z9Wegen() {
    }
}
""" % (", ".join("{%s}" % ", ".join("{%d, %d}" % r for r in q) for q in st.values()), "\n".join(rijen))
    open(os.path.join(JMAP, "Z9Wegen.java"), "w", encoding="utf-8", newline="").write(src)


def schrijf_alias(alle, poi, npc):
    def m(d):
        return ",\n".join('            Map.entry("%s", "%s")' % q for q in sorted(d.items()))
    src = """package nl.juiced.guhs.feature.vadsrijk.zone9.wereld;

import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;

/**
 * GENERATED by tools/vadsrijk/zone9/poi9.py: the ONE table from the ids of VERHAAL9 to the builders' anchors (every anchor is in
 * {@link Z9WereldPlekken#ALLE} as z9_&lt;nn&gt;_&lt;spot&gt;). NPC: npc id -> anchor ("id@x" = another spot of the same npc: @12 on a visit,
 * @tuin later in the garden, @slip the second page, @buiten outside the hedge). POI: poi id -> anchor (a poi that is not here is its own spot).
 */
public final class Z9Aliassen {
    public static final Map<String, String> NPC = Map.ofEntries(
%s);

    public static final Map<String, String> POI = Map.ofEntries(
%s);

    /** The direction a figure on an anchor looks in (yaw; 0 south, 90 west, 180 north, 270 east). */
    public static final Map<String, Integer> KIJK = Map.ofEntries(
%s);

    private Z9Aliassen() {
    }

    /** Where npc {@code id} stands (also "id@x"), or null. */
    @Nullable
    public static BlockPos npc(String id) {
        return Z9WereldPlekken.plek(NPC.get(id));
    }

    /** Which way npc {@code id} looks. */
    public static int kijk(String id) {
        return KIJK.getOrDefault(id, 0);
    }
}
""" % (m(npc), m(poi), ",\n".join('            Map.entry("%s", %d)' % (k, alle[n][1] % 360) for k, n in sorted(npc.items())))
    open(os.path.join(JMAP, "Z9Aliassen.java"), "w", encoding="utf-8", newline="").write(src)
    if os.path.isdir(TOOLS):
        json.dump({k: dict(p=list(v[0]), yaw=v[1] % 360) for k, v in sorted(alle.items())}, open(os.path.join(TOOLS, "Z9_ANKERS.json"), "w", encoding="utf-8", newline=""), indent=0)
        json.dump({"npc": {k: dict(anker=n, p=list(alle[n][0]), yaw=alle[n][1] % 360) for k, n in sorted(npc.items())},
                   "poi": {k: dict(anker=n, p=list(alle[n][0])) for k, n in sorted(poi.items())}}, open(os.path.join(TOOLS, "Z9_ALIAS.json"), "w", encoding="utf-8", newline=""), indent=1)


def schrijf(alle, poi, npc):
    nl = chr(10)
    g = []
    for (id_, vorm, q, bio, l1, l2, stad, veilig) in GEBIEDEN:
        b = {True: "true", False: "false"}
        if vorm == R:
            y = tuple("Laag.GEEN_MIN" if v is None and i == 4 else "Laag.GEEN_MAX" if v is None else str(v) for i, v in enumerate(q))
            g.append('            rond("%s", %s, "%s", %d, %d, %s, %s)' % (id_, ", ".join(y), bio, l1, l2, b[stad], b[veilig]))
        else:
            g.append('            doos("%s", %d, %d, %d, %d, "%s", %d, %d, %s)' % ((id_,) + q + (bio, l1, l2, b[veilig])))
    e = ("," + nl).join('            Map.entry("%s", new BlockPos(%d, %d, %d))' % ((k,) + tuple(alle[k][0])) for k in sorted(alle))
    src = open(JAVA, encoding="utf-8").read()
    src = re.sub(r"(GEBIEDEN = List\.of\(\n).*?\);\n\n", lambda m: m.group(1) + ("," + nl).join(g) + ");" + nl + nl, src, count=1, flags=re.S)
    src = re.sub(r"(ALLE = Map\.ofEntries\(\n).*?\)\)\);", lambda m: m.group(1) + e + ");", src, count=1, flags=re.S)
    src = re.sub(r"GEBOUWD = \w+;", "GEBOUWD = true;", src)
    src = re.sub(r"the spots\n \* INSIDE a tale are PROVISIONAL.*?nobody else edits it\.", "every spot\n * comes from the real map (tools/vadsrijk/zone9/poi9.py writes GEBIEDEN and ALLE; nobody else edits them).", src, flags=re.S)
    open(JAVA, "w", encoding="utf-8", newline="").write(src)
    L = ["# POI_Z9 - coordinates of zone 9 \"Het Opengeslagen Boek\" (slice wereld)", "",
         "**GENERATED** by `tools/vadsrijk/zone9/poi9.py` (from the real tiles). Local = world. Java: `zone9.wereld.Z9WereldPlekken` (spots, areas), `Z9Aliassen` (npc id / poi id -> anchor, "
         "yaw), `Z9Wegen`. `/guhs vadsrijk z9wereld plek <id>` teleports there.", "", "## Alias: npc -> anchor", "", "| npc | anchor | x, y, z | yaw |", "|---|---|---|---|"]
    L += ["| `%s` | `%s` | %d, %d, %d | %d |" % ((k, n) + tuple(alle[n][0]) + (alle[n][1] % 360,)) for k, n in sorted(npc.items())]
    L += ["", "## Alias: poi -> anchor (all other pois are their own spot)", "", "| poi | anchor |", "|---|---|"] + ["| `%s` | `%s` |" % q for q in sorted(poi.items())]
    L += ["", "## Areas (first match wins)", "", "| id | shape | biome | lv | town | safe |", "|---|---|---|---|---|---|"]
    L += ["| `%s` | %s %s | %s | %d-%d | %s | %s |" % (q[0], q[1], q[2], q[3], q[4], q[5], q[6], q[7]) for q in GEBIEDEN]
    L += ["", "## All spots", "", "| id | x, y, z | what |", "|---|---|---|"]
    L += ["| `%s` | %d, %d, %d | %s |" % ((k,) + tuple(alle[k][0]) + (alle[k][2],)) for k in sorted(alle)]
    for p in (MD, os.path.join(TOOLS, "ZONE9_PLEKKEN.md")):
        if os.path.isdir(os.path.dirname(p)):
            open(p, "w", encoding="utf-8", newline="").write(nl.join(L) + nl)


if __name__ == "__main__":
    alle, tabel, poi, npc = verzamel()
    mis, schuif = snap(alle, "--npz" in sys.argv)
    print("niet gesnapt:", mis)
    for q in schuif:
        print("verschoven:", *q)
    schrijf(alle, poi, npc)
    schrijf_alias(alle, poi, npc)
    schrijf_wegen()
    print(len(alle), "plekken,", len(npc), "npc-plekken,", len(poi), "poi-aliassen; ankers", len(tabel))
