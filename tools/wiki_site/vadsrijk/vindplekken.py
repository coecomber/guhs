"""
1.10.20 (wiki-gids): every quest step WITH its place, and the findables page (vindplekken/index.html), spoilers allowed (user decision
2026-11-25).

  data side:  Gids (used by Bron._quests) gives each quest goal its points: the same rules as the in-game tracker (npc/QuestStap.doel +
              QuestPlek: an explicit "npc:/poi:/gebied:/baas:" target wins, else per goal kind), plus what the tracker cannot show:
              ALL spots of a counted find ("teller:z4_parels" -> the four pearls), both ends of an escort, the series behind a counted
              event (the 7 lantern rings, the refugees of the soup), and for kill/cheer-up goals the middle of the creatures' spawners
              in that area. data() lists every findable per zone and kind (data["vindplekken"]).
  page side:  pagina(b) writes vindplekken/index.html (per zone a closed .zonevak with data-zone, so the zone gate strips later
              zones; per kind a table with name, area, coordinates + map link, the game's own hint text and the quest).

Truth = the Java of this branch, evaluated by javaplek.py (NpcPlekken, Z2NpcPlekken, Z3NpcPlekken, Z4/Z5/Z6VerhaalPlekken + the
generated Z?WereldPlekken maps): that gives exactly what the game uses (checked against the runtime dump: all NPCs/POIs equal).
The runtime dump's NPC spots fill in NPCs these classes do not own (teachers, recruit boards, ...).
"""
import collections
import re

from . import javaplek, paradijs
from .pages import ESC, t, p, slug, zl, ztok, is_nl, nlbadge, filterbalk, zbadge, ZONE_NR

KLASSE = {"zone1": "NpcPlekken", "zone2": "Z2NpcPlekken", "zone3": "Z3NpcPlekken", "zone4": "Z4VerhaalPlekken", "zone5": "Z5VerhaalPlekken",
          "zone6": "Z6VerhaalPlekken", "zone8": "Z8VerhaalPlekken", "zone9": "Z9VerhaalPlekken",   # 120-wiki: + zones 8, 9
          "zone10": "Z10VerhaalPlekken",   # 125-z10-wiki (its table is data + anchors: _z10_statics, not javaplek)
          "zone11": "Z11VerhaalPlekken"}   # 126-z11-wiki (all data: PL/verhaal.json, _z11_statics)
NS = {"zone1": "vadsrijk.npc", "zone2": "vadsrijk.z2npc", "zone3": "vadsrijk.z3npc", "zone4": "vadsrijk.z4verhaal", "zone5": "vadsrijk.z5verhaal",
      "zone6": "vadsrijk.z6verhaal", "zone8": "vadsrijk.z8verhaal", "zone9": "vadsrijk.z9verhaal", "zone10": "vadsrijk.zone10verhaal",
      "zone11": "vadsrijk.zone11verhaal", paradijs.ZONE: "vadsrijk.pp_leven"}

# (zone, kind id, Java map ("VONDST:<soort>" = Z6VerhaalPlekken.VONDST[soort]; "POI:<prefix>" = a numbered POI series), the quest counter
#  ("teller:<x>" / zone 1's bare "knuffel"/"aanwijzing"), lang sub-namespace for names/texts, also on the Geheimen page?, en, nl)
SOORTEN = [
    ("zone1", "knuffels", "KNUFFEL", "knuffel", "knuffel", True, "Hidden knuffels", "Verborgen knuffels"),
    ("zone1", "aanwijzingen", "AANWIJZING", "aanwijzing", "aanwijzing", True, "Clues to the Mika spy", "Aanwijzingen naar de Mika-spion"),
    ("zone1", "schatten", "SCHAT", None, "schat", True, "Treasure chests", "Schatkisten"),
    ("zone2", "knuffels", "KNUFFEL", "teller:z2_knuffels", "knuffel", True, "Knuffels under the ice", "Knuffels onder het ijs"),
    ("zone2", "aanwijzingen", "AANWIJZING", "teller:z2_aanwijzingen", "aanwijzing", True, "Clues to the Mika driller", "Aanwijzingen naar de Mika-boormeester"),
    ("zone2", "schatten", "SCHAT", "teller:z2_schatten", "schat", True, "Treasure chests", "Schatkisten"),
    ("zone3", "knuffels", "KNUFFEL", "teller:z3_knuffels", "knuffel", True, "Hidden knuffels", "Verborgen knuffels"),
    ("zone3", "aanwijzingen", "AANWIJZING", "teller:z3_aanwijzingen", "aanwijzing", True, "Clues to the Mika beekeeper", "Aanwijzingen naar de Mika-imker"),
    ("zone3", "schatten", "SCHAT", "teller:z3_schatten", "schat", True, "Treasure chests", "Schatkisten"),
    ("zone3", "reliefs", "RELIEF", "teller:z3_reliefs", "relief", True, "Reliefs (Het Muurverhaal)", "Reliëfs (Het Muurverhaal)"),
    ("zone3", "kuikens", "KUIKEN", "teller:z3_kuikens", "kuiken", False, "Lost plume chicks", "Verdwaalde Pluimkuikens"),
    ("zone3", "lichtjes", "LICHTJE", "teller:z3_lichtjes", "lichtje", False, "Sleeping tree-folk lights", "Slapende boomvolk-lichtjes"),
    ("zone3", "lantaarnringen", "POI:z3_ring_", "z3_lantaarn:ring", None, False, "Lantern rings in the trunk", "Lantaarnringen in de stam"),
    ("zone3", "grotlantaarns", "POI:z3_grotlantaarn_", "z3_grotlantaarn:aan", None, False, "Cave lanterns of the Hart", "Grotlantaarns van het Hart"),
    ("zone4", "tijknuffels", "TIJKNUFFEL", "teller:z4_tijknuffels", "tijknuffel", False, "Tide knuffels (Knuffeltij beach)", "Tijknuffels (Knuffeltij-strand)"),
    ("zone4", "grote_knuffels", "GROTE_KNUFFEL", "poi:z4_grote_knuffel_", None, False, "Big knuffels on the islands", "Grote knuffels op de eilanden"),
    ("zone4", "wrakknuffels", "WRAKKNUFFEL", "teller:z4_wrakknuffels", None, False, "Knuffels in the wreck", "Knuffels in het wrak"),
    ("zone4", "knuffels", "KNUFFEL", "teller:z4_knuffels", "knuffel", True, "Hidden knuffels", "Verborgen knuffels"),
    ("zone4", "schatten", "SCHAT", "teller:z4_schatten", "schat", True, "Treasure chests", "Schatkisten"),
    ("zone4", "flessenpost", "FLESSENPOST", "teller:z4_flessenpost", "fles", True, "Messages in a bottle", "Flessenpost"),
    ("zone4", "mistbrieven", "MISTBRIEVEN", "teller:z4_mistbrieven", "mistbrief", True, "Letters in the mist", "Mistbrieven"),
    ("zone4", "uitzichten", "UITZICHT", "teller:z4_uitzichten", "uitzicht", True, "Views", "Uitzichten"),
    ("zone4", "lampionhaken", "LAMPIONHAKEN", "teller:z4_lampionhaken", None, False, "Lantern hooks", "Lampionhaken"),
    ("zone4", "vliegerspul", "VLIEGERSPUL", "teller:z4_vliegerspul", None, False, "Kite parts", "Vliegerspul"),
    ("zone4", "parels", "PARELS", "teller:z4_parels", None, False, "Pearls", "Parels"),
    ("zone4", "schelpen", "SCHELPEN", "teller:z4_schelpen", None, False, "Shells", "Schelpjes"),
    ("zone4", "bijtjes", "BIJTJES", "teller:z4_bijtjes", None, False, "Bees", "Bijtjes"),
    ("zone4", "bloemen", "BLOEMEN", "teller:z4_bloemen", None, False, "Flowers for the wreaths", "Bloemen voor de kransen"),
    ("zone5", "knuffels", "KNUFFEL", "teller:z5_knuffels", "knuffel", True, "Hidden knuffels", "Verborgen knuffels"),
    ("zone5", "schatten", "SCHAT", "teller:z5_schatten", "schat", True, "Treasure chests", "Schatkisten"),
    ("zone5", "bessen", "BES", "teller:z5_bessen", None, False, "Cloud berries", "Wolkbessen"),
    ("zone5", "bollen", "BOL", "teller:z5_bollen", None, False, "Balls of pink wool", "Bolletjes roze wol"),
    ("zone6", "knuffels", "KNUFFEL", "teller:z6_knuffels", "knuffel", True, "Hidden knuffels", "Verborgen knuffels"),
    ("zone6", "schatten", "SCHAT", "teller:z6_schatten", "schat", True, "Treasure chests", "Schatkisten"),
    ("zone6", "taart", "VONDST:z6_taart", "teller:z6_taart", None, False, "Cake things", "Taartspulletjes"),
    ("zone6", "post", "VONDST:z6_post", "teller:z6_post", None, False, "Letters to deliver", "Brieven bezorgen"),
    ("zone6", "kwastjes", "VONDST:z6_kwastjes", "teller:z6_kwastjes", None, False, "Carpet tassels", "Tapijtkwastjes"),
    ("zone6", "eendjes", "VONDST:z6_eendjes", "teller:z6_eendjes", None, False, "Rubber ducks", "Badeendjes"),
    ("zone6", "dadels", "VONDST:z6_dadels", "teller:z6_dadels", None, False, "Date baskets", "Dadelmandjes"),
    ("zone6", "zoutkreeft", "VONDST:z6_zoutkreeft", "teller:z6_zoutkreeft", None, False, "Salt crayfish", "Zoutkreeftjes"),
    ("zone6", "tabletten", "VONDST:z6_tabletten", "teller:z6_tabletten", "tablet", True, "Stone tablets", "Stenen tabletten"),
    ("zone6", "cocons", "VONDST:z6_cocons", "teller:z6_cocons", None, False, "Silk cocoons", "Zijdecocons"),
] + [(z, k[3:], "VONDST:" + k, "teller:" + k, None, False, en, nl) for z, k, en, nl in (   # 120-wiki: the counted finds of zones 8 and 9
    ("zone8", "z8_haver", "Oats for the horse", "Haver voor het paard"), ("zone8", "z8_dichtregels", "Lines of the poem", "Dichtregels"),
    ("zone8", "z8_theebloem", "Tea flowers", "Theebloemen"), ("zone8", "z8_eikelknabbel", "Acorn snacks", "Eikelknabbels"),
    ("zone8", "z8_zwanenveer", "Swan feathers", "Zwanenveren"), ("zone8", "z8_das_raar", "Odd things in the Das garden", "Rare dingen in de Dassentuin"),
    ("zone8", "z8_onderdelen", "Soapbox parts", "Zeepkistonderdelen"), ("zone8", "z8_gasten", "Guests of room three", "Gasten van kamer drie"),
    ("zone8", "z8_schaapjes", "Little sheep", "Schaapjes"), ("zone8", "z8_molvlag", "Mole flags", "Mollenvlaggetjes"),
    ("zone8", "z8_sporen", "Tracks", "Sporen"),
    # (zone 9 without Doornguhsje's pancakes: the hidden fairy tale stays ??? on the site, see onthulling.py)
    ("zone9", "z9_klit", "Tangles", "Klitten"), ("zone9", "z9_bouwkoek", "Building biscuits", "Bouwkoeken"),
    ("zone9", "z9_pompoen", "Pumpkins", "Pompoenen"), ("zone9", "z9_kruimel", "Crumbs", "Kruimels"), ("zone9", "z9_appel", "Apples", "Appels"),
    ("zone9", "z9_pion_spoor", "Pawn tracks", "Pionsporen"), ("zone9", "z9_bordje", "Signs", "Bordjes"))] + [
    # 125-z10-wiki: zone 10 (De Holle Berg): the Gelukssteentjes and the treasures (also in the Verkenningsboek), the counted finds of its
    # quests and the spots of its collect goals (Z10VerhaalPlekken's vondst rows); the seven tablets lie in the hidden hall (onthulling.py)
    ("zone10", "steentjes", "STEENTJE", "teller:zone10_steentje", "steentje", True, "Lucky stones", "Gelukssteentjes"),
    ("zone10", "schatten", "SCHAT", None, "schat", True, "Treasure chests", "Schatkisten")] + [
    ("zone10", k, "VONDST:" + k, ("teller:zone10_" + k) if tel else None, k if tel else None, False, en, nl) for k, tel, en, nl in (
        ("spoor", True, "Tufts of wool (Flapoor)", "Plukjes wol (Flapoor)"), ("opateken", True, "Grandpa Bikkel's signs", "De tekens van opa Bikkel"),
        ("tablet", True, "The seven tablets", "De zeven tabletten"), ("boorgat", True, "Drill holes", "Boorgaten"),
        ("nest", True, "Dragons' nests", "Drakennesten"), ("glimzwam", False, "Glow mushrooms", "Glimzwammen"),
        ("glimvis", False, "Glow fish", "Glimvissen"), ("steenwortel", False, "Stone roots", "Steenwortels"), ("erts", False, "Singing ore", "Zingend erts"))] + [
    # 126-z11-wiki: zone 11 (Het Keizerrijk): the treasures and the finds of its quests; the 28 Kinderbriefjes are NOT here (the spoiler
    # rule: nothing of hq14+ on the site, onthulling.py)
    ("zone11", "schatten", "SCHAT", None, "schat", True, "Treasure chests", "Schatkisten")] + [
    ("zone11", k, "VONDST:" + k, ("teller:zone11_" + k) if tel else None, None, False, en, nl) for k, tel, en, nl in (
        ("feestgoed", False, "Things for the Deelfeest", "Feestgoed"), ("rapportblad", False, "Report pages", "Rapportbladen"),
        ("roze_krijt", True, "Pink chalk", "Roze krijt"))] + [(paradijs.ZONE, k, "VONDST:" + k, "teller:" + k, "herinnering" if k == "pp_herinnering" else None, False, en, nl) for k, en, nl in paradijs.SETS]
# a counted event that happens at a series of places: event -> ("poi"|"npc", id prefix)
MELD_REEKS = {"z3_lantaarn:ring": ("poi", "z3_ring_"), "z3_grotlantaarn:aan": ("poi", "z3_grotlantaarn_"),
              "z5_soep:kom": ("npc", "z5_vluchteling_"), "z6_soep:kom": ("npc", "z6_vluchteling_")}
GEEN_EN = {"level": "Just level up: anywhere.", "overal": "Anywhere in the zone.", "onbekend": "No fixed spot."}
GEEN_NL = {"level": "Gewoon levelen: dat kan overal.", "overal": "Overal in de zone.", "onbekend": "Geen vaste plek."}


def _lijst(p):
    return [int(p[0]), int(p[1]), int(p[2])] if p else None


def _z89_statics(root, z, st):
    """120-wiki: Z8VerhaalPlekken / Z9VerhaalPlekken's static block (a switch over ALLE's "kind:id" keys, the GEBIED_DOEL switch and the
    campfire pairs) done in Python on the evaluated ALLE + the generated Z?WereldPlekken (javaplek has no switch statement)."""
    import os
    nr = z[-1]
    base = os.path.join(root, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", f"zone{nr}")
    try:
        bron = open(os.path.join(base, "verhaal", f"Z{nr}VerhaalPlekken.java"), encoding="utf-8").read()
        wereld_j = open(os.path.join(base, "wereld", f"Z{nr}WereldPlekken.java"), encoding="utf-8").read()
    except OSError:
        return st
    wereld = {m[1]: (int(m[2]), int(m[3]), int(m[4])) for m in re.finditer(r'Map\.entry\("([\w.]+)", new BlockPos\((-?\d+), (-?\d+), (-?\d+)\)\)', wereld_j)}
    uit = dict(st)
    NPC, POI, VONDST = {}, {}, {}
    los = {k: {} for k in ("KNUFFEL", "SCHAT", "BRIEF", "STROOK")}
    m = re.search(r"WERELD_POI = List\.of\(([^)]*)\)", bron)
    for pid in re.findall(r'"(\w+)"', m[1] if m else ""):
        if pid in wereld:
            POI[pid] = wereld[pid]
    alle = st.get("ALLE") or {}
    for k in sorted(alle):
        b, d = alle[k], k.split(":")
        if not isinstance(b, tuple):
            continue
        if d[0] == "npc":
            NPC[d[1]] = b
        elif d[0] == "poi":
            POI[d[1]] = b
        elif d[0] == "vondst" and len(d) > 2:
            VONDST.setdefault(d[1], {})[d[1][3:] + "_" + d[2]] = b
        elif d[0].upper() in los:
            los[d[0].upper()][d[1]] = b

    def poi(pid):
        return POI.get(pid) or wereld.get(pid)
    uit.update(NPC=NPC, POI=dict(wereld, **POI), VONDST=VONDST, **{k: v for k, v in los.items() if v})
    gebieden = re.findall(r'"(\w+)"', (re.search(r"List<String> GEBIEDEN = List\.of\(([^)]*)\)", bron) or [None, ""])[1])
    hub = wereld.get(f"z{nr}_driesprong") if nr == "8" else wereld.get("z9_boekenlegger")
    doel = {}
    if nr == "8":
        sw = re.search(r"String p = switch \(g\) \{(.*?)\};", bron, re.S)
        kaart = {}
        for c in re.finditer(r'case ((?:"\w+"(?:, )?)+) -> "(\w+)";', sw[1] if sw else ""):
            for g in re.findall(r'"(\w+)"', c[1]):
                kaart[g] = c[2]
        for g in gebieden:
            doel[g] = poi(kaart.get(g, g)) or hub
    else:
        for g in gebieden:
            doel[g] = poi(g if g == "z9_boekenlegger" else "z9_jacht_" + g[3:]) or hub
    vuur = {}
    for a, b in re.findall(r'\{"(z\d_\w+)", "(z\d_\w+)"\}', bron):
        if poi(b):
            vuur[a] = poi(b)
    uit.update(GEBIED_DOEL=doel, KAMPVUUR=vuur)
    return uit


def _z11_statics(root):
    """126-z11-wiki: Z11VerhaalPlekken in Python: every spot is DATA, relative to an anchor of the world ({id: [anchor, dx, dy, dz]} in
    PL/verhaal.json, key "verhaal"); the very same id in a world file (contract, land, land1..4) wins, like the Java does."""
    import json
    import os
    from .bron import z11_plekken
    w = z11_plekken(root)
    try:
        v = json.load(open(os.path.join(root, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "verhaal.json"),
                           encoding="utf-8")).get("verhaal") or {}
        ids = open(os.path.join(root, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone11", "Z11Ids.java"), encoding="utf-8").read()
    except (OSError, ValueError):
        return {}

    def waar(pid, r):
        if pid in w:
            return w[pid]
        if isinstance(r, list) and len(r) == 4 and r[0] in w:
            a = w[r[0]]
            return (a[0] + int(r[1]), a[1] + int(r[2]), a[2] + int(r[3]))
        return None
    NPC = {k: b for k, r in (v.get("npc") or {}).items() for b in [waar(k, r)] if b}
    POI = dict(w)
    POI.update({k: b for k, r in (v.get("poi") or {}).items() for b in [waar(k, r)] if b})
    VONDST = {}
    for soort, x in (v.get("vondst") or {}).items():
        for k, r in (x.get("plekken") or {}).items():
            b = waar(k, r)
            if b:
                VONDST.setdefault(soort, {})[k] = b
                POI.setdefault(k, b)

    def lijst(naam):
        m = re.search(naam + r"\s*=\s*List\.of\(([^)]*)\)", ids)
        return re.findall(r'"(\w+)"', m[1]) if m else []
    SCHAT = {k: w[k] for k in lijst("SCHATTEN") if k in w}
    VUUR = {k: w["zone11_kampvuur_" + k[7:]] for k in lijst("KAMPVUREN") if "zone11_kampvuur_" + k[7:] in w}
    hub = w.get("zone11_zuchtdorp")
    DOEL = {g: POI.get(g) or hub for g in [k for k in w if k.startswith("zone11_")]}
    MELD = {}
    for m in v.get("meld") or []:   # (a meld goal points at its places: the first one is where the tracker goes)
        pts = [POI.get(x) or NPC.get(x) for x in m.get("plekken") or []]
        MELD.setdefault((m["quest"], m["meld"]), [b for b in pts if b])
    VQ = {}
    try:   # (the quest whose goal is the find: "verzamel guhs:vr_zone11_npc_<x>" or "teller:zone11_<x>")
        qs = json.load(open(os.path.join(root, "src", "main", "resources", "data", "guhs", "vadsrijk", "npc", "quests_zone11.json"), encoding="utf-8"))["quests"]
        for soort, x in (v.get("vondst") or {}).items():
            for q in qs:
                if any(str(d.get("doel")) == x.get("doel") for d in q.get("doelen", [])):
                    VQ.setdefault(soort, q["id"])
    except (OSError, ValueError, KeyError):
        pass
    return dict(NPC=NPC, POI=POI, VONDST=VONDST, SCHAT=SCHAT, GEBIED_DOEL=DOEL, KAMPVUUR=VUUR, MELD=MELD, VONDST_QUEST=VQ)


def _z10_statics(root):
    """125-z10-wiki: Z10VerhaalPlekken's static block in Python: its places are DATA (Z10WereldPlekken: the plekken jsons, a later source
    wins) plus its own rows {kind:id, anchor, dx, dy, dz} (an exact hall spot with the same id wins), like the Java does."""
    import os
    from .bron import z10_plekken
    base = os.path.join(root, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone10")
    try:
        bron = open(os.path.join(base, "verhaal", "Z10VerhaalPlekken.java"), encoding="utf-8").read()
        ids = open(os.path.join(base, "Z10Ids.java"), encoding="utf-8").read()
    except OSError:
        return {}
    w = z10_plekken(root)
    hub = w.get("zone10_onderdak")
    NPC, POI, BRIEF, VONDST, SCHAT, STEENTJE, DOEL, VUUR = {}, {}, {}, {}, {}, {}, {}, {}

    def lijst(naam, tekst):
        m = re.search(naam + r"\s*=\s*List\.of\(([^)]*)\)", tekst)
        return re.findall(r'"(\w+)"', m[1]) if m else []
    for pid in lijst("WERELD_POI", bron):
        if pid in w:
            POI[pid] = w[pid]
    for kind, anker, dx, dy, dz in re.findall(r'\{"([a-z]+:[\w:]+)", "(\w+)", "(-?\d+)", "(-?\d+)", "(-?\d+)"\}', bron):
        d = kind.split(":")
        fid = d[-1]
        eigen = "zone10_" + d[1] + "_" + d[2] if d[0] == "vondst" else "zone10_brief_" + fid if d[0] == "brief" else fid
        if eigen in w and eigen != anker:
            b = w[eigen]
        elif anker in w:
            b = (w[anker][0] + int(dx), w[anker][1] + int(dy), w[anker][2] + int(dz))
        else:
            continue
        if d[0] == "npc":
            NPC[fid] = b
        elif d[0] == "poi":
            POI[fid] = b
        elif d[0] == "brief":
            BRIEF[fid] = b
        elif d[0] == "vondst":
            VONDST.setdefault(d[1], {})[d[1] + "_" + d[2]] = b
            POI["zone10_" + d[1] + "_" + d[2]] = b
    for i in (1, 2, 3):
        if f"zone10_drakennest_{i}" in w:
            VONDST.setdefault("nest", {})[f"nest_{i}"] = w[f"zone10_drakennest_{i}"]
    for sid in lijst("SCHATTEN", ids):
        if sid in w:
            SCHAT[sid] = w[sid]
    for n in range(1, 22):
        if f"zone10_steentje_{n}" in w:
            STEENTJE[f"steentje_{n}"] = w[f"zone10_steentje_{n}"]
    m = re.search(r"for \(String g : List\.of\(([^)]*)\)\)", bron)
    for g in lijst("GEBIEDEN", bron) + (re.findall(r'"(\w+)"', m[1]) if m else []):
        DOEL[g] = POI.get(g) or w.get(g) or hub
    for k in lijst("KAMPVUREN", ids):
        b = w.get("zone10_kampvuur_" + k[7:])
        if b:
            VUUR[k] = b
    return dict(NPC=NPC, POI=dict(w, **POI), BRIEF=BRIEF, VONDST=VONDST, SCHAT=SCHAT, STEENTJE=STEENTJE, GEBIED_DOEL=DOEL, KAMPVUUR=VUUR)


class Gids:
    """The places of the game (evaluated Java) + the goal -> points rules. One per Bron (bron._gids())."""

    def __init__(self, bron):
        self.bron = bron
        self.j = javaplek.Wereld(bron.root)
        self.k = {}
        for z, naam in KLASSE.items():
            if z == "zone10":   # 125-z10-wiki
                self.k[z] = _z10_statics(bron.root)
                continue
            if z == "zone11":   # 126-z11-wiki
                self.k[z] = _z11_statics(bron.root)
                continue
            kl = self.j.klasse(naam)
            if kl:
                kl.init()
                self.k[z] = kl.statics
                if z in ("zone8", "zone9"):   # 120-wiki: javaplek has no switch; their static block is rebuilt here from ALLE
                    self.k[z] = _z89_statics(bron.root, z, kl.statics)
                    continue
                if len(kl.fouten) > 12:
                    bron.notes.append(f"vindplekken: {naam}: {len(kl.fouten)} static members not evaluated (first: {kl.fouten[0]})")
            else:
                self.k[z] = {}
                bron.notes.append(f"vindplekken: {naam}.java missing")
        if bron.paradijs:
            self.k[paradijs.ZONE] = bron.paradijs.statics()
        rt = bron.rt or {}
        self.npc, self.poi, self.gebied, self.vuur, self.baas = {}, {}, {}, {}, {}
        for z in self.k:
            st = self.k[z]
            for naam, doel in (("NPC", self.npc), ("POI", self.poi), ("GEBIED_DOEL", self.gebied), ("KAMPVUUR", self.vuur), ("BAAS", self.baas)):
                for a, b in (st.get(naam) or {}).items():
                    if isinstance(b, tuple):
                        doel.setdefault(a, _lijst(b))
        verschil = []
        for a, b in ((rt.get("npcs") or {}).get("plek") or {}).items():   # NPCs these classes do not own (teachers, boards, ...)
            if a not in self.npc:
                self.npc[a] = list(b)
            elif self.npc[a] != list(b):
                verschil.append(a)
        for a, b in ((rt.get("npcs") or {}).get("poi") or {}).items():
            if a not in self.poi:
                self.poi[a] = list(b)
            elif self.poi[a] != list(b):
                verschil.append(a)
        if verschil:
            bron.notes.append(f"vindplekken: {len(verschil)} NPC/POI spots differ between the Java and the runtime dump (Java wins): {verschil[:8]}")
        st = self.k["zone1"]
        self.training = _lijst(st.get("TRAINING")) if isinstance(st.get("TRAINING"), tuple) else None
        self.mika_kraam = _lijst(st.get("MIKA_KRAAM")) if isinstance(st.get("MIKA_KRAAM"), tuple) else None
        self._spawners = rt.get("spawners", [])
        # 1.11.4: Vadswatt's silent streets (Z7VerhaalPlekken.GEBIED_KEUZE): the groups the quests point at, read from the street spawners
        self.keuze = {"z7_dempers": [], "z7_automaten": [], "z7_poetsers": [], "z7_bezorgers": []}
        for s in self._spawners:
            m = re.match(r"z7wezens:z7w_straat_([a-z_]+)#(.+)", s["id"])
            if not m:
                continue
            g = "z7_stil_" + m[1]
            self.gebied.setdefault(g, list(s["centrum"]))
            soort = m[2]
            for groep in (["z7_dempers"] if soort.startswith("demper") else ["z7_automaten", "z7_poetsers" if soort.endswith("poetser") else "z7_bezorgers"]):
                if g not in self.keuze[groep]:
                    self.keuze[groep].append(g)
        self._gebieden = None

    # ---- the finds -------------------------------------------------------------------------------------------------------------
    def vind_map(self, zone, mapnaam):
        st = self.k.get(zone, {})
        if mapnaam.startswith("VONDST:"):
            m = (st.get("VONDST") or {}).get(mapnaam[7:]) or {}
        elif mapnaam.startswith("POI:"):
            pre = mapnaam[4:]
            m = {k: v for k, v in (st.get("POI") or {}).items() if k.startswith(pre) and k[len(pre):].isdigit()}
        else:
            m = st.get(mapnaam) or {}
        return [(k, _lijst(v)) for k, v in m.items() if isinstance(v, tuple)]

    def soort_van_teller(self, doel):
        for s in SOORTEN:
            if s[3] and (doel == s[3] or (s[3].endswith("_") and doel.startswith(s[3]))):
                return s
        return None

    # ---- areas: the middle of the creatures that live there ---------------------------------------------------------------------
    def wezens_midden(self, gid):
        if self._gebieden is None:
            self._gebieden = {g["id"]: g for g in self.bron.gebieden()}
        g = self._gebieden.get(gid)
        if not g:
            return None
        # (1.11.4: not the trash of the locked dungeon under the town: "the middle of the creatures" pointed behind its closed hatch)
        pts = [s["centrum"] for s in self._spawners if not s["id"].startswith(("z7kerker:", "z8kerker:", "z8raid:")) and self.bron.in_gebied(g, s["centrum"][0], s["centrum"][1] if s.get("grot") else None, s["centrum"][2])
               and not s["type"].endswith(("proefklodder", "proefkloddertje"))]
        if not pts:
            return None
        x, z = sum(q[0] for q in pts) / len(pts), sum(q[2] for q in pts) / len(pts)
        best = min(pts, key=lambda q: (q[0] - x) ** 2 + (q[2] - z) ** 2)   # a real spawner spot (with a real y), the one nearest the middle
        return [int(best[0]), int(best[1]), int(best[2])], len(pts)

    # ---- one goal ------------------------------------------------------------------------------------------------------------------
    def tekst(self, *keys):
        for k in keys:
            if k and k in self.bron.nl:
                return self.bron.schoon(self.bron.nl[k]), self.bron.schoon(self.bron.en.get(k, self.bron.nl[k]))
        return "", ""

    def doel(self, qd, d):
        """{plekken: [{pos, label, label_en}], waar, waar_en, gebieden, vind, geen} for one goal (the tracker's rules + all spots)."""
        P = "vadsrijk.npc.plek."
        punten, gebieden, keys, vind, geen = [], [], [], None, None

        def zet(pos, nl=None, en=None):
            if not pos:
                return
            for x in punten:
                if x["pos"] == pos:
                    if x["label"] is None and nl:
                        x["label"], x["label_en"] = nl, en or nl
                    return
            punten.append(dict(pos=pos, label=nl, label_en=en or nl))

        soort, doel, bron_ = d["soort"], str(d["doel"]), str(d.get("bron") or "")
        plek = d.get("plek") or ""
        if plek and ":" in plek:
            k, _, v = plek.partition(":")
            pos = {"npc": self.npc, "poi": self.poi, "gebied": self.gebied, "baas": self.baas}.get(k, {}).get(v)
            if pos:
                keys.append(P + k + "." + v)
                zet(pos)
            if k == "gebied" and v in self.keuze:   # (1.11.4: several streets: the tracker picks the nearest one)
                punten.clear()
                for g in self.keuze[v]:
                    nl, en = self.tekst("vadsrijk.kern.gebied." + g)
                    zet(self.gebied.get(g), nl, en)
                    gebieden.append(g)
            elif k == "gebied":
                gebieden.append(v)
        # per goal kind (QuestStap.doel), always: it adds what an explicit target leaves out
        if soort == "praat":
            keys.append(P + "npc." + doel)
            zet(self.npc.get(doel))
        elif soort == "escorte":
            dest = bron_[4:] if bron_.startswith("poi:") else bron_
            keys += [P + "npc." + doel, P + "poi." + dest]
            zet(self.npc.get(doel), "ophalen", "pick up")
            zet(self.poi.get(dest), "brengen naar", "bring to")
        elif soort in ("gebied", "geheim"):
            if doel.startswith("poi:"):
                keys.append(P + "poi." + doel[4:])
                zet(self.poi.get(doel[4:]))
            elif soort == "gebied":
                for g in doel.split("|"):
                    gebieden.append(g)
                keys.append(P + "gebied." + doel.split("|")[0])
                zet(self.gebied.get(doel.split("|")[0]))
            if soort == "geheim" and not doel.startswith("poi:"):
                s = self.soort_van_teller(doel)
                keys.append(P + "overal." + doel)
                if s:
                    vind = f"{s[0]}-{s[1]}"
                    for i, (fid, pos) in enumerate(self.vind_map(s[0], s[2]), 1):
                        zet(pos, self.vind_naam(s, fid, i)[0], self.vind_naam(s, fid, i)[1])
        elif soort == "kampvuur":
            keys.append(P + "kampvuur." + doel)
            zet(self.vuur.get(doel))
        elif soort in ("opvrolijk", "elite", "verzamel"):
            bron_g = bron_ if soort == "verzamel" else doel
            gs = [g for g in bron_g.replace("gebied:", "").split("|") if g and g != "*"] if bron_g.startswith("gebied:") else []
            for g in gs:
                if g not in gebieden:
                    gebieden.append(g)
            if gs:
                keys.append(P + "gebied." + gs[0])
                zet(self.gebied.get(gs[0]), "hier wijst de questpijl", "the quest arrow points here")
            if len(gs) == 1:
                m = self.wezens_midden(gs[0])
                if m:
                    zet(m[0], "midden van de wezens", "middle of the creatures")
            if not gs and not punten:
                geen = "overal"
        elif soort == "baas":
            b = doel[7:] if doel.startswith("gebied:") else doel[doel.find(":") + 1:]
            keys.append(P + "baas." + b)
            zet(self.baas.get(b))
            if doel.startswith("gebied:"):
                gebieden.append(b)
        elif soort == "klasse":
            keys.append(P + "npc.priesteres")
            zet(self.npc.get("priesteres"))
        elif soort == "pop":
            keys.append(P + "training")
            zet(self.training)
        elif soort == "level":
            geen = "level"
        elif soort == "meld":
            if doel == "spion:ontmaskerd":
                keys.append(P + "npc.akim_kaasguh")
                zet(self.npc.get("akim_kaasguh"))
            elif doel.startswith("opruimen:"):
                wie = "kok" if doel == "opruimen:verkocht" else "rekruteerder"
                keys.append(P + "npc." + wie)
                zet(self.npc.get(wie))
            elif doel.startswith("quiz:"):
                keys.append(P + "npc." + qd["gever"])
                zet(self.npc.get(qd["gever"]))
            elif doel == "zwamtempel:deur":
                keys.append(P + "poi.tempelpoort")
                zet(self.poi.get("tempelpoort"))
            elif doel == "spion:gevangen":
                keys.append(P + "daken")
                zet(self.mika_kraam)
            elif doel.startswith("zone11:"):   # 126-z11-wiki: the places of a zone-11 meld (PL/verhaal.json "meld")
                for i, pos in enumerate((self.k.get("zone11", {}).get("MELD") or {}).get((qd.get("id"), doel[7:])) or []):
                    zet(_lijst(pos), None if i == 0 else f"#{i + 1}")
            if doel in MELD_REEKS:
                bak, pre = MELD_REEKS[doel]
                m = self.poi if bak == "poi" else self.npc
                ids = sorted((k for k in m if k.startswith(pre) and k[len(pre):].isdigit()), key=lambda k: int(k[len(pre):]))
                for i, k in enumerate(ids, 1):
                    zet(m[k], f"#{i}")
                s = self.soort_van_teller(doel)
                if s:
                    vind = f"{s[0]}-{s[1]}"
        if soort == "gebied" and doel.startswith("poi:"):
            s = self.soort_van_teller(doel)
            if s:
                vind = f"{s[0]}-{s[1]}"
        if len(punten) > 1 and punten[0]["label"] is None:   # the tracker's own target among several spots
            punten[0]["label"], punten[0]["label_en"] = "hier wijst de questpijl", "the quest arrow points here"
        if not punten and not geen:
            geen = "onbekend"
        waar, waar_en = self.tekst(*keys)
        return dict(plekken=punten, waar=waar, waar_en=waar_en, gebieden=gebieden, vind=vind, geen=geen if not punten else None)

    def vind_naam(self, s, fid, i):
        """(nl, en) name of one find."""
        zone, _, mapnaam, _, sub, *_ = s
        ns = NS[zone]
        if sub == "tijknuffel":
            return self.tekst(f"{ns}.tijknuffel.{fid}.naam") if f"{ns}.tijknuffel.{fid}.naam" in self.bron.nl else (f"#{i}", f"#{i}")
        if zone == "zone10" and sub == "steentje":   # 125-z10-wiki: a lucky stone is its little face
            nl, en = self.tekst(f"{ns}.steentje.{fid.rsplit('_', 1)[-1]}.gezicht")
            return (nl, en) if nl else (f"#{i}", f"#{i}")
        if sub:
            nl, en = self.tekst(f"{ns}.{sub}.naam.{fid}", f"{ns}.{sub}.titel.{fid}", f"{ns}.{sub}.{fid}" if sub == "knuffel" else None)
            if nl:
                return nl, en
        return f"#{i}", f"#{i}"

    def vind_tekst(self, s, fid):
        zone, _, mapnaam, _, sub, *_ = s
        ns = NS[zone]
        if sub == "tijknuffel":
            return self.tekst(f"{ns}.tijknuffel.{fid}.verhaal")
        if sub == "mistbrief":
            return self.tekst(f"{ns}.mistbrief.mistbrief_{fid.rsplit('_', 1)[-1]}")
        if zone == "zone10" and sub and sub != "schat":   # 125-z10-wiki: "steentje.<n>.waar", "opateken.<n>", "tablet.<n>", or one text per kind
            n = fid.rsplit("_", 1)[-1]
            return tuple(re.sub(r"\s*\(?%s.*$", "", x).strip() for x in self.tekst(f"{ns}.{sub}.{n}.waar", f"{ns}.{sub}.{n}", f"{ns}.{sub}"))
        if sub and sub != "knuffel":
            return self.tekst(f"{ns}.{sub}.{fid}")
        return "", ""


def gids(bron):
    if not hasattr(bron, "_vind_gids"):
        bron._vind_gids = Gids(bron)
    return bron._vind_gids


# ---- the findables list ---------------------------------------------------------------------------------------------------------
def data(bron, quests, gebieden):
    """[{zone, soort, id, naam, naam_en, en, nl, geheimen, hint, hint_en, quests, dingen: [{nr, id, naam, naam_en, tekst, tekst_en, pos, gebied, gebied_naam}]}]"""
    G = gids(bron)
    per_teller = collections.defaultdict(list)
    for q in quests:
        for d in q["doelen"]:
            s = G.soort_van_teller(d.get("ref", ""))
            if s and q["id"] not in per_teller[(s[0], s[1])]:
                per_teller[(s[0], s[1])].append(q["id"])

    def gebied(pos):
        g = bron.gebied_op(gebieden, pos[0], pos[1], pos[2])
        return (g["id"], g["naam"]) if g else (None, "")

    out = []
    for s in SOORTEN:
        zone, sid, mapnaam, teller, sub, geh, en, nl = s
        if zone == paradijs.ZONE and not bron.paradijs:
            continue
        lijst = G.vind_map(zone, mapnaam)
        if not lijst:
            bron.notes.append(f"vindplekken: {zone} {sid}: no spots found ({mapnaam})")
            continue
        qs = list(per_teller.get((zone, sid), []))
        if mapnaam.startswith("VONDST:"):
            vq = (G.k[zone].get("VONDST_QUEST") or {}).get(mapnaam[7:])
            if vq and vq not in qs:
                qs.append(vq)
        hint, hint_en = G.tekst(f"vadsrijk.npc.plek.overal.{teller}" if teller and teller.startswith("teller:") else None,
                                f"vadsrijk.npc.plek.overal.{teller}" if zone == "zone1" and teller else None,
                                "vadsrijk.npc.plek.overal.schat" if zone == "zone1" and sid == "schatten" else None)
        dingen = []
        for i, (fid, pos) in enumerate(lijst, 1):
            naam, naam_en = G.vind_naam(s, fid, i)
            if naam.startswith("#"):   # no own name: the table's number column says it already
                naam = naam_en = ""
            tekst, tekst_en = G.vind_tekst(s, fid)
            gid, gnaam = gebied(pos)
            if zone == paradijs.ZONE:   # (one big area: the nearest quarter says more)
                gid, gnaam = None, bron.paradijs.plek(bron.paradijs.dichtst(pos))[0]
            dingen.append(dict(nr=i, id=fid, naam=naam, naam_en=naam_en, tekst=tekst, tekst_en=tekst_en, pos=pos, gebied=gid, gebied_naam=gnaam))
        out.append(dict(zone=zone, soort=sid, id=f"{zone}-{sid}", en=en, nl=nl, geheimen=geh, hint=hint, hint_en=hint_en, quests=qs, dingen=dingen))
    # the secret quest steps that are one spot each (the scars, Dobber's hat, the tuba, ...): per zone one list
    for z in KLASSE:
        dingen = []
        for q in quests:
            if q["zone"] != z:
                continue
            for d in q["doelen"]:
                if d["geheim"] and str(d.get("ref", "")).startswith("poi:") and d.get("plekken"):
                    pos = d["plekken"][0]["pos"]
                    gid, gnaam = gebied(pos)
                    dingen.append(dict(nr=len(dingen) + 1, id=d["ref"][4:], naam=d["tekst"], naam_en=d["tekst"], tekst=d.get("waar") or "",
                                       tekst_en=d.get("waar_en") or "", pos=pos, gebied=gid, gebied_naam=gnaam, quest=q["id"]))
        if dingen:
            out.append(dict(zone=z, soort="questgeheim", id=f"{z}-questgeheim", en="Secret quest spots", nl="Geheime questplekjes", geheimen=False,
                            hint="", hint_en="", quests=sorted({x["quest"] for x in dingen}, key=[q["id"] for q in quests].index), dingen=dingen))
    volg = {z: i for i, z in enumerate([*KLASSE, paradijs.ZONE])}
    out.sort(key=lambda s: volg[s["zone"]])
    return out


# ---- the page ---------------------------------------------------------------------------------------------------------------------
def _kaart(b, pos, van, label=""):
    x, y, z = pos
    return f'<a href="{b.r(van)}kaart.html?x={x}&amp;z={z}&amp;geheim=1">{label}<span class="tagref">{x}, {y}, {z}</span></a>'


def _quest_link(b, qid, van):
    q = b.q.get(qid)
    if not q:
        return ESC(qid)
    if q["soort"] == "geheim":
        return zl(f'<a href="{b.r(van)}quests/{slug(qid)}.html">{t("a secret quest", "een geheime quest")}</a>', q.get("zone"))
    return b.l_quest(qid, van)


def tabel(b, sets, tid, P, met_zone=True, per=25):
    """113-wiki: every findable of `sets` in one sortable, filterable, paged table (the page and the zone hubs)."""
    rijen = []
    for s in sets:
        n = ZONE_NR.get(s["zone"], 1)
        dz = f' data-zone="{n}"' if n > 1 else ""
        doel = t(s["en"], s["nl"])
        if s["quests"]:
            doel += '<br><small class="muted">' + ", ".join(_quest_link(b, q, P) for q in s["quests"]) + "</small>"
        for d in s["dingen"]:
            nl = is_nl(d.get("gebied")) or is_nl(d.get("quest"))
            naam = t(d["naam_en"], d["naam"]) if d["naam"] else ""
            if d.get("quest"):
                naam += f' <small class="muted">({_quest_link(b, d["quest"], P)})</small>'
            tekst = "" if s["geheimen"] else (f'<div class="game-text vp-tekst">{t(d["tekst_en"], d["tekst"])}</div>' if d["tekst"] else "")
            gebied = b.l_gebied(d["gebied"], P) if d.get("gebied") else ESC(d.get("gebied_naam") or "")
            zc = (f'<td data-s="{n}">{zbadge(s["zone"], b.zone_naam(s["zone"]))}{" " + nlbadge() if nl else ""}</td>' if met_zone else "")
            rijen.append(f'<tr{dz} data-z="{ztok(n, nl)}" data-doel="{s["id"]}" data-soort="{s["soort"]}"><td class="num">{d["nr"]}</td><td>{naam}{tekst}</td>'
                         f'<td data-s="{ESC(s["nl"])}">{doel}</td>{zc}<td>{gebied}</td><td class="vp-xyz">{_kaart(b, d["pos"], P)}</td></tr>')
    return (f'<div class="tscroll"><table class="data sort" id="{tid}" data-pagina="{per}"><thead><tr><th class="num">#</th><th>' + t("What", "Wat")
            + "</th><th>" + t("Goal", "Doel") + "</th>" + ("<th>Zone</th>" if met_zone else "") + "<th>" + t("Area", "Gebied")
            + "</th><th>x, y, z</th></tr></thead><tbody>" + "".join(rijen) + "</tbody></table></div>")


def doel_select(sets, tid):
    """The goal filter (one option per findable set, grouped per zone)."""
    opties = ""
    for z in sorted({s["zone"] for s in sets}, key=lambda z: ZONE_NR.get(z, 1)):
        n = ZONE_NR.get(z, 1)
        dz = f' data-zone="{n}"' if n > 1 else ""
        opties += f'<optgroup label="{"Zone ?" if z == paradijs.ZONE else f"Zone {n}"}"{dz}>' + "".join(f'<option value="{s["id"]}"{dz}>{ESC(s["nl"])} ({len(s["dingen"])})</option>'
                                                             for s in sets if s["zone"] == z) + "</optgroup>"
    return (f'<select data-filter="#{tid}" data-filter-attr="doel" aria-label="Doel" id="{tid}-doel"><option value="">Elk doel</option>'
            + opties + "</select>")


def pagina(b):
    P = "vindplekken/index.html"
    V = b.d.get("vindplekken") or []
    info = ""
    for s in V:   # the goal's quest + hint, shown when that goal is picked
        n = ZONE_NR.get(s["zone"], 1)
        dz = f' data-zone="{n}"' if n > 1 else ""
        x = ""
        if s["quests"]:
            x += f'<p><b>Quest:</b> ' + ", ".join(_quest_link(b, q, P) for q in s["quests"]) + "</p>"
        if s["hint"]:
            x += f'<p class="game-text">{t(s["hint_en"], s["hint"])}</p>'
        if s["geheimen"]:
            x += (f'<p class="muted">{t("These are in the Verkenningsboek too: the story text and the reward are on the", "Deze staan ook in het Verkenningsboek: het verhaaltje en de beloning staan op de")} '
                  f'<a href="../geheimen/index.html#{s["zone"]}">{t("Secrets page", "Geheimen-pagina")}</a>.</p>')
        if x:
            info += f'<div class="kaartje vp-info" id="{s["id"]}" data-doel="{s["id"]}"{dz} hidden><h3>{t(s["en"], s["nl"])}</h3>{x}</div>'
    met_nl = any(is_nl(d.get("gebied")) or is_nl(d.get("quest")) for s in V for d in s["dingen"])
    uitleg_en = ("Everything the quests send you looking for, with coordinates: knuffels, chests, clues, chicks, lights, pearls, shells, "
                 "letters and all the other little things. Pick a goal, a zone or search; click the coordinates to see the spot on the map. "
                 "Watch out: this page spoils everything.")
    uitleg_nl = ("Alles waar de quests je naar laten zoeken, met coördinaten: knuffels, kisten, aanwijzingen, kuikens, lichtjes, parels, "
                 "schelpjes, briefjes en al die andere kleine dingetjes. Kies een doel, een zone of zoek; klik op de coördinaten en je ziet de plek op de kaart. "
                 "Let op: deze pagina verklapt alles.")
    sub_en = "Coordinates are x, y, z (y = height). The quest pages list the places of every step too (Walkthrough). Some things only show up while their quest runs."
    sub_nl = "Coördinaten zijn x, y, z (y = de hoogte). Op de questpagina's staan de plekken van elke stap ook (Walkthrough). Sommige dingen zie je pas als hun quest loopt."
    main = (f'<h1>{t("Findables", "Vindplekken")}</h1>' + p(uitleg_en, uitleg_nl) + f'<p class="muted">{t(sub_en, sub_nl)}</p>'
            + filterbalk("#vp", b.d["zones"], extra=doel_select(V, "vp"), met_nl=met_nl, teller=t("spots", "plekken")) + info + tabel(b, V, "vp", P))
    # 113-wiki: a link to #<zone>-<kind> (the quest pages) picks that goal; the picked goal shows its quest + hint
    script = ("<script>(function(){var s=document.getElementById('vp-doel');if(!s)return;"
              "function info(){document.querySelectorAll('.vp-info').forEach(function(d){d.hidden=d.getAttribute('data-doel')!==s.value;});}"
              "function kies(){var h=decodeURIComponent(location.hash.slice(1));if(h&&[].some.call(s.options,function(o){return o.value===h;})){s.value=h;VR.filter('#vp');info();"
              "var tb=document.getElementById('vp');if(tb)setTimeout(function(){(document.getElementById(h)||tb).scrollIntoView();},0);}}"
              "s.addEventListener('change',info);window.addEventListener('hashchange',kies);kies();info();})();</script>")
    head = "<style>.vp-xyz{white-space:nowrap}.vp-tekst{font-size:13px;margin-top:3px}.vp-info{margin:0 0 12px}</style>"
    b.schrijf(P, "Vindplekken", "Findables", main, P, head=head, script=script,
              beschrijving="Alle vindplekken van Het Vadsrijk met coördinaten: knuffels, kisten, aanwijzingen en alles waar quests je naar laten zoeken.")
