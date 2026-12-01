"""
Zone 9, slice spelen: where the little games are, and the clickable game blocks (guhs:vr_z9_spel_<soort>) the world has to contain.

  python tools/vadsrijk/zone9/spelplek9.py verzamel <dir>   read anker_<nn>.json of every tale (world coordinates) -> spelankers.json
  python tools/vadsrijk/zone9/spelplek9.py java             spelankers.json -> Java zone9/spelen/kern/Z9Ankers.java (the fallback spots)
  import spelplek9; spelplek9.plaats(W, ankers)             (wereld9, after all tales are drawn) puts the blocks in the tiles

The game asks Z9WereldPlekken first (poi9's real anchors, ids z9_<nn>_<plek>) once GEBOUWD is true, and only then Z9Ankers.
W needs get(x, y, z) -> block state string or None and zet(x, y, z, state). ankers: {id: dict(p=(x, y, z), yaw=...)}, any spelling
of Z9_IDS chapter 8 (they are renamed here). Nothing is ever put in an anchor cell (except the flat cross) or in front of a door.
"""
import json
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
LIJST = os.path.join(HIER, "spelankers.json")
JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone9", "spelen", "kern", "Z9Ankers.java")

# old prefixes of the building scripts (Z9_IDS 8)
OUD = {"z9_toren_": "01", "z9_doorn_": "02", "z9_bigguhs_": "03", "z9_guhbin_": "04", "z9_balzaal_": "05", "z9_oma_": "06", "z9_blubs_": "07", "z9_kikker_": "08",
       "z9_lelijk_": "09", "z9_kast_": "10", "z9_hol_": "11", "z9_theetafel_": "11", "z9_schaak_": "11", "z9_laars_": "12", "z9_repel_": "13"}

# the spots the games use
NODIG = (["z9_01_roetsj_op", "z9_01_roetsj_af", "z9_02_voeteneind", "z9_02_uitgang"]
         + ["z9_02_heg_%d%s" % (k, s) for k in (1, 2, 3) for s in ("", "_binnen")]
         + ["z9_03_kruis", "z9_03_hooi_top", "z9_04_kabel_oost", "z9_04_kabel_west", "z9_04_geefmand", "z9_05_katapult", "z9_05_bordes", "z9_05_wijzer",
            "anker_z9_05_wijzer", "z9_06_soep"]
         + ["anker_z9_07_bed_%d" % k for k in range(1, 8)]
         + ["z9_08_vangplek", "z9_08_loket", "z9_08_kus", "z9_09_broeden", "z9_09_spiegel_plank"]
         + ["z9_10_spiegel_%d" % k for k in range(1, 8)]
         + ["z9_10_klim_start", "z9_10_klim_doos", "z9_10_klim_top", "z9_10_klim_eind", "z9_11_landing", "z9_11_flesje", "z9_11_sleutel", "z9_11_kamer",
            "z9_11_a1", "z9_schaak", "z9_theetafel"]
         + ["z9_11_stoel_%d" % k for k in range(1, 19)]
         + ["z9_12_testrondje", "z9_13_muur"]
         # part B
         + ["z9_09_toon_%d" % k for k in range(1, 9)] + ["z9_09_koor_spel", "z9_05_balzaal"] + ["z9_05_tegel_%d" % k for k in range(1, 13)]
         + ["z9_13_spin", "z9_vuur", "z9_04_appelschot", "z9_04_tukje"] + ["z9_04_schijf_%d" % k for k in range(1, 5)] + ["z9_03_bord", "z9_07_blubs"])

# (block kind, anchor, mode): "naast" = a free cell beside it, "cel" = the cell itself, "heg" = on the hedge beside the anchor
BLOKKEN = ([("koord", a, "naast") for a in ("z9_01_roetsj_op", "z9_01_roetsj_af", "z9_04_kabel_oost", "z9_05_katapult", "z9_05_wijzer", "z9_10_klim_top")]
           + [("kietel", "z9_02_heg_%d%s" % (k, s), "heg") for k in (1, 2, 3) for s in ("", "_binnen")]
           + [("kietel", "z9_02_uitgang", "naast"), ("dutkussen", "z9_02_voeteneind", "naast"), ("nieskruis", "z9_03_kruis", "cel"),
              ("geefmand", "z9_04_geefmand", "naast"), ("soeplepel", "z9_06_soep", "naast"), ("schepnet", "z9_08_vangplek", "naast"),
              ("kusbel", "z9_08_loket", "naast"), ("broedei", "z9_09_broeden", "naast")]
           + [("paskaart", "z9_10_spiegel_%d" % k, "naast") for k in range(1, 8)]
           + [("klimvlag", "z9_10_klim_start", "naast"), ("drankje", "z9_11_flesje", "naast"), ("sleutel", "z9_11_sleutel", "naast"),
              ("theebel", "z9_theetafel", "naast"), ("schaakbord", "z9_schaak", "naast"), ("naammuur", "z9_13_muur", "naast"),
              ("laarzenkist", "z9_12_testrondje", "naast"),
              ("muziek", "z9_09_koor_spel", "naast"), ("muziek", "z9_05_balzaal", "naast"), ("muziek", "z9_13_spin", "naast"), ("muziek", "z9_vuur", "naast"),
              ("boogrek", "z9_04_appelschot", "naast"), ("bord", "z9_03_bord", "naast"), ("bord", "z9_12_testrondje", "naast"), ("bord", "z9_07_blubs", "naast"),
              ("bord", "z9_10_klim_start", "naast")])
FACING = {0: "south", 1: "west", 2: "north", 3: "east"}
DICHT_NIET = ("door", "torch", "carpet", "sign", "button", "lever", "rail", "flower", "banner", "fence", "pane", "chain", "lantern", "leaves", "azalea", "water",
              "lily", "grass[", "fern", "candle", "pressure", "trapdoor", "stairs", "_trap", "slab", "_plaat")


def canon(k):
    """The final id of an anchor (Z9_IDS 8)."""
    kop = ""
    if k.startswith("anker_"):
        kop, k = "anker_", k[6:]
    if len(k) > 5 and k[:3] == "z9_" and k[3:5].isdigit():
        pass
    else:
        for o, nn in OUD.items():
            if k.startswith(o):
                k = "z9_%s_%s" % (nn, k[len(o):])
                break
    for a, b in (("_ingang", "_pad"), ("_bordje", "_slotbord")):
        if k.endswith(a):
            k = k[:-len(a)] + b
    return kop + k


def lees():
    with open(LIJST, encoding="utf-8") as f:
        return json.load(f)


def verzamel(map_):
    uit, baan = {}, []
    for nn in range(1, 14):
        with open(os.path.join(map_, "anker_%02d.json" % nn), encoding="utf-8") as f:
            d = json.load(f)
        for k, a in d["ankers"].items():
            p = [int(q) if float(q).is_integer() else q for q in a["p"]]
            uit[canon(k)] = dict(p=p, yaw=a["yaw"])
        if nn == 1:
            baan = [b["baan"] for b in d["beweging"] if b["wat"] == "roetsj"][0]
        if nn == 3:      # the soft middle of the haystack (its note: landing at -38, 16, top = feet + 6)
            h = uit["z9_03_hooiberg"]["p"]
            uit["z9_03_hooi_top"] = dict(p=[h[0] - 7, h[1] + 6, h[2] - 1], yaw=90)
    mist = [k for k in NODIG if k not in uit]
    if mist:
        raise SystemExit("missing anchors: %s" % mist)
    o = uit["z9_01_roetsj_op"]["p"]
    lijn = [[round(q[i] - o[i], 2) for i in range(3)] for q in baan[::2] + ([baan[-1]] if len(baan) % 2 == 0 else [])]
    with open(LIJST, "w", encoding="utf-8", newline="\n") as f:
        f.write('{\n"ankers": {\n' + ",\n".join("  %s: %s" % (json.dumps(k), json.dumps(uit[k])) for k in NODIG) + "\n},\n")
        f.write('"roetsj": ' + json.dumps(lijn) + "\n}\n")
    print("spelankers.json:", len(NODIG), "spots,", len(lijn), "points of the braid")


def java():
    d = lees()
    r = ["package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;", "", "import java.util.HashMap;", "import java.util.Map;", "", "/**",
         " * GENERATED by tools/vadsrijk/zone9/spelplek9.py java (from the anchors of the building scripts): where the games of zone 9 are, world",
         " * coordinates of the feet {x, y, z, yaw}. Only used while the world's own list (Z9WereldPlekken) does not know the spot: ask {@link Z9Plek}.",
         " */", "final class Z9Ankers {", "    static final Map<String, double[]> ALLE = new HashMap<>();",
         "    /** The slide along the braid, from the top, relative to z9_01_roetsj_op: x, y, z, x, y, z, ... */", "    static final double[] ROETSJ = {"]
    pl = [", ".join("%g" % v for v in q) for q in d["roetsj"]]
    for i in range(0, len(pl), 5):
        r.append("            " + ", ".join(pl[i:i + 5]) + ("," if i + 5 < len(pl) else ""))
    r += ["    };", "", "    private Z9Ankers() {", "    }", "", "    private static void a(String id, double x, double y, double z, double yaw) {",
          "        ALLE.put(id, new double[] {x, y, z, yaw});", "    }", "", "    static {"]
    for k, a in d["ankers"].items():
        p = a["p"]
        r.append('        a("%s", %g, %g, %g, %g);' % (k, p[0], p[1], p[2], a["yaw"]))
    r += ["    }", "}", ""]
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(r))
    print("Z9Ankers.java written")


def vrij(s):
    return s in (None, "air", "minecraft:air", "minecraft:cave_air", "None")


def vol(s):
    return not vrij(s) and not any(q in s for q in DICHT_NIET)


def kies(W, a, bezet):
    """A free cell beside the anchor: solid floor, two high, as much against a wall as possible, never the spot in front of the player."""
    x, y, z = (int(q) for q in a["p"])
    beste = None
    for r in (1, 2, 3, 4, 5, 6):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if max(abs(dx), abs(dz)) != r:
                    continue
                c = (x + dx, y, z + dz)
                if c in bezet or not vrij(W.get(*c)) or not vrij(W.get(c[0], y + 1, c[2])):
                    continue
                v = W.get(c[0], y - 1, c[2])
                if vrij(v) or any(q in v for q in ("water", "leaves", "fence", "pane")):
                    continue
                muren = sum(vol(W.get(c[0] + i, y, c[2] + j)) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                gaten = sum(vrij(W.get(c[0] + i, y, c[2] + j)) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                score = (muren * 2 - r * 1.5 + (1 if vol(v) else 0) - (3 if gaten == 0 else 0) - (.1 if dx and dz else 0), -abs(dx) - abs(dz), dx, dz)
                if beste is None or score > beste[0]:
                    beste = (score, c)
        if beste and r >= 2:
            break
    return beste and beste[1]


def plaats(W, ankers=None, log=print):
    """Puts every game block; returns [(state, x, y, z)] and raises when one has no place."""
    ank = {canon(k): v for k, v in (ankers or {}).items()}
    for k, v in lees()["ankers"].items():
        ank.setdefault(k, v)
    bezet = {tuple(int(q) for q in v["p"]) for v in ank.values()}
    sx, sy, sz = (int(q) for q in ank["z9_13_spin"]["p"])              # (the six treadles, the sound tiles, the way round the fire)
    bezet |= {(sx + dx, sy, sz + dz) for dx in range(-6, 6) for dz in (-2, -1)}
    for k in range(1, 9):
        x, y, z = (int(q) for q in ank["z9_09_toon_%d" % k]["p"])
        bezet |= {(x + dx, y, z + dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1)}
    vx, vy, vz = (int(q) for q in ank["z9_vuur"]["p"])
    bezet |= {(vx + dx, vy, vz - 2 + dz) for dx in range(-5, 6) for dz in range(-5, 6) if dx * dx + dz * dz <= 25}
    uit, mist = [], []
    for soort, id_, wijze in BLOKKEN:
        a = ank[id_]
        x, y, z = (int(q) for q in a["p"])
        if wijze == "cel":
            c, f = (x, y, z), "north"
        elif wijze == "heg":
            binnen = id_.endswith("_binnen")
            c, f = (x + 1, y + 1, z), "north" if binnen else "south"
            if not vrij(W.get(*c)):
                c = None
        else:
            c = kies(W, a, bezet)
            f = None
        if c is None:
            mist.append((soort, id_))
            continue
        if f is None:                                 # it looks at the spot where the player stands
            dx, dz = x - c[0], z - c[2]
            f = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
        st = "guhs:vr_z9_spel_%s[facing=%s]" % (soort, f)
        W.zet(c[0], c[1], c[2], st)
        bezet.add(c)
        uit.append((st, c[0], c[1], c[2]))
    if mist:
        raise SystemExit("spelplek9: no place for %s" % mist)
    log("spelplek9: %d game blocks" % len(uit))
    return uit


if __name__ == "__main__":
    if sys.argv[1:2] == ["verzamel"]:
        verzamel(sys.argv[2])
    elif sys.argv[1:2] == ["java"]:
        java()
    else:
        print(__doc__)
