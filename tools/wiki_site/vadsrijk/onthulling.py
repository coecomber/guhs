"""
120-wiki: the story reveals of zone 8 (Het Ridderrijk) and zone 9 (Het Opengeslagen Boek) on guhs.nl/vadsrijk.

Rules (guhs_vw_tools/Z8_ADDENDUM.md, Z9_ADDENDUM.md, Z8_CONTRACT ch. 8, zone8/BOUWPLAN 2.4 + 6.1 "broncheck Brie", zone9/BOUWPLAN9 10.12):
  zone 8  who the Das really is (Generaal Brie van Bluf, the Lange Vinger of the Keizer, the knights are Mika's on a castle on wheels)
          only behind the reveal: on the site that is ONE spoiler card (the zone hub and the bosses page) with the raid De Rijdende
          Burcht, its bosses and its loot. The data (vadsrijk.json, vertaal.js, the item database, quest dialogue, the NPC pages, the
          Verkenningsboek mirror) never says it: a line that would is replaced by a neutral one. The VINGERS table in verhaal.py keeps
          "De Lange Vinger | ? | ?" (no Brie). The title Nerd: "nog niet te verdienen". Drawn coats of arms never go to the site.
  zone 9  Doornguhsje (the hidden fairy tale) is "???" wherever the site shows something without a click (NPC list, areas, guide,
          finds, clothes); her quests are secret quests (behind a click, like every hidden quest). The culprits who cut off the
          endings (the two weavers and their letters) are nowhere, nor is the word under the dog-ear, nor the page text of the map.

  zone 10 (125-z10-wiki; VERHAAL10 4.4-5, 9, 11) Het Vergeten Rijk (the hall under Dieptal you only find in 'Schacht Dertien': its areas,
          its people and its five side quests), the kingdom Nogdieper with King Wiewil and the six Kings Ikwil, the kitchen kitten that
          took the last king's crown (who the Keizer was), the Duim who knows that Brie bluffs (De Grote Meter, his letter "Brie. Liegt.",
          he sits on it after the raid) and the fate of the Bergeshart: never in the data or readable without a click. The site tells them
          on the zone hub, each behind its own spoiler named after the quest it belongs to (kaartje10, HTML only), and on that quest's
          own page: its walkthrough and dialogue spoilers show the real text (data["onthulling"]["z10quests"], HTML only); the lead,
          the lists and the JSON carry the scrubbed one. The hall's areas and people are "???", its quests are secret quests. Maarschalk
          Drukduim himself is no secret any more once zone 10 is open: the zone-8 rule "never Drukduim" only holds while it is closed.
          The raid De Grote Pers has a normal card (raid10_kaartje).

  zone 11 (126-z11-wiki; BOUWPLAN11 10, VERHAAL11 7 + 4.4-4.7, SPELEN11 5-6) the spoiler rule: NOTHING of hq14+ on the site, not even behind
          a spoiler (the site cannot know who already had hq17): the Keizer as a kitten (the memory 'de eerste kom', what is curled round
          the Schaal), the 28 Kinderbriefjes, the raid Het Hof van Nooitgenoeg, the finale, the thuiskomst and what comes after. The site
          shows Het Keizerrijk up to De Duimpoort: hq01..hq13 and the side quests of ring I-III (and r4_3); the quests, people, places,
          bosses, finds, pets and mounts that only exist from hq14 on are gone from the data (Z11_*_WEG), a line that tells is replaced by a
          neutral one (Z11_WEG), and the map hides the burcht's middle (nevel.SCHAAL_VERBORGEN). A zone-11 quest page may show its own real
          text behind its spoilers only where that text names a zone-8 reveal (OVERAL), never where it names something of hq14+.

pas_toe(bron, data) runs at the end of Bron.build(), so the gate (poort.py), the pages and the JSON only ever see the scrubbed data.
controle(tekst) is the grep of zone1check.py / the build report: the words that must never be visible.
"""
import re

# ---- zone 8 --------------------------------------------------------------------------------------------------------------------
# words that give the reveal away (as text anywhere in zone-8 things; "Ridder Brie von Bluf" is his own disguise and stays)
Z8_WEG = re.compile(r"Brie van Bluf|Lange Vinger|Generaal|Drukduim|Maarschalk|De Duim\b|\bMika|Rijdende Burcht|onder de gestreepte rok|op wielen|"
                    r"Keizersring|Nooitgenoeg|Keizer", re.I)
Z8_RAID = ("z8raid_",)                      # item / loot / NPC ids of the raid
Z8_NA_NPC = {"z8_brie_na"}                  # NPCs that only stand there after the raid (Brie at his polishing table)
Z8_WIELEN = re.compile(r"\b(de|die|acht) wielen\b", re.I)   # the castle on wheels (the soapbox's wheels stay)
Z8_GIDS_WEG = {"z8_burcht"}                 # guide topic that explains the reveal
# ---- zone 9 --------------------------------------------------------------------------------------------------------------------
DOORN_NPC = {"z9_doornguhsje", "z9_geeuw", "z9_wekker"}       # the sleeping castle: "???" until you find it
DOORN_QUEST = {"z9_do1_zzz", "z9_do2_ontbijt"}
DOORN_GEBIED = {"z9_doorn", "z9_doorn_kamer"}
DOORN = re.compile(r"Doornguhsje|Doornslot|Kamerheer Geeuw|De Wekker\b", re.I)
WEVERS_NPC = {"z9_niks", "z9_noppes"}
WEVERS = re.compile(r"\bNiks\b(?! aan)|\bNoppes\b|geknipt|knippen voor iemand|Knip het", re.U)
Z9_WEG = re.compile(r"\bvadsig\b|Sla zachtjes om|Toen viel de inkt om|nog lang en vadsig", re.I)   # the dog-ear's word, the page text
Z9_GIDS_WEG = {"z9_doornguhsje"}
# ---- zone 10 --------------------------------------------------------------------------------------------------------------------
# what gives the hidden hall, the old kingdom, the kitten or the Duim's letter away (as text anywhere in zone-10 things)
Z10_WEG = re.compile(r"Vergeten Rijk|Nogdieper|Wiewil|Ikwil|[Kk]eukenkat|\b[Kk]atje\b|Keukentje|Koningslaan|Eerste Koning|Koningsvuur|[Zz]evende [Kk]oning|"
                     r"zes (?:zittende )?koningen|Mika-koningen|Nogsteeds|Stoffer\b|Galmvijf|\bBrie\b|\bbluft?\b|[Ee]enenveertig|\bLIEGT\b")
Z10_RIJK_NPC = {"zone10_stoffer", "zone10_nogsteeds", "zone10_galmvijf", "zone10_poortbeeld_1", "zone10_poortbeeld_2", "zone10_poortbeeld_3",
                "zone10_bikkel_rijk"}                       # the people of the hidden hall: "???" until you find it
Z10_NA_NPC = {"zone10_drukduim_poort"}                      # the Duim holding the door open (after the last quest)
Z10_RIJK_QUEST = {"zone10_vr1_scherven", "zone10_vr2_poorten", "zone10_vr3_aflossing", "zone10_vr4_vaandels", "zone10_vr5_echolied"}
Z10_RIJK_GEBIED = {"zone10_vergeten_rijk", "zone10_koningslaan", "zone10_keukentje", "zone10_wachthuisje", "zone10_vergeten_trap"}
Z10_GIDS_WEG = {"zone10_vergeten_rijk", "zone10_nogdieper"}  # (their text is on the reveal card)
RIJK_HINT = "Een plek die je eerst moet vinden."
# in ANY zone's text: the names that are the reveals themselves
OVERAL = re.compile(r"Brie van Bluf|Lange Vinger|Generaal Brie|Rijdende Burcht|Doornguhsje|Doornslot|nog lang en vadsig|"
                    r"Nogdieper|Wiewil|Ikwil|[Kk]eukenkatje|Vergeten Rijk|Brie\W{1,3}(?:[Ll]iegt|LIEGT|bluft)")

# ---- zone 11 --------------------------------------------------------------------------------------------------------------------
# what only exists from hq14 on (the kitten, the Kinderbriefjes, the raid, the finale, what comes after): as text anywhere in zone-11 things
Z11_WEG = re.compile(r"\b[Kk]atje|\b[Kk]ater\b|[Kk]itten|[Pp]oesje|Kinderbriefj|[Bb]riefjes? aan de Keizer|Lieve Keizer|Bloeiweg|[Aa]ftiteling|"
                     r"[Pp]luiskoek|Wie wil er nog|Avondroze|Roze Maantje|Hof van Nooitgenoeg|[Ww]elgenoeg|WELGENOEG|Camembert|Mascarpone|"
                     r"Pecorino|Manchego|Opper-Grijper|Kale Kerker|[Tt]roondeur|[Tt]roonzaal|[Tt]roonbalkon|[Tt]roonburcht|Poortkamer|Eerste Kom|"
                     r"eerste kom|kam ademt|berg ademt|Duimtoren|Grijpkazerne|[Kk]eukenkat|Precies Passend|[Vv]leugels? van Vahoegje|Vahoegje groot|De Lege Schaal in|in de Schaal|[Ss]chaal vol|volle Schaal|"
                     r"Keizer verslagen|keizer_verslagen|Vol Schaaltje|[Gg]egrepen guh|Grijphaakje|zone11_(?:kroontje|grijphaakje|sokjes)")
# quests of hq14+ (with the side quests that come after them, the letters "Uit Nooitgenoeg" whose last ones lie in the kazerne and on
# the throne balcony, and the Kinderbriefjes' own quest)
Z11_QUEST_WEG = {"zone11_hq14_hongertrappen", "zone11_hq15_grijpkazerne", "zone11_hq16_duimpoort", "zone11_hq17_lege_schaal", "zone11_hq18_thuis",
                 "zone11_r4_1_vingerwacht", "zone11_r4_2_schalen", "zone11_r4_4_piepvel", "zone11_r4_5_grijpers", "zone11_r4_6_eerste_kom",
                 "zone11_r3_10_brievenbus", "zone11_na_1_briefjes", "zone11_na_2_welgenoeg", "zone11_na_3_hand", "zone11_na_4_brieven"}
# people who only stand there from hq14 on (the hof, the raid's helpers, the Keizer, the kitten, the Grijpers' sergeant)
Z11_NPC_WEG = {"zone11_keizer", "zone11_katje", "zone11_fluister", "zone11_hendel", "zone11_drukduim", "zone11_manchego", "zone11_camembert",
               "zone11_pecorino", "zone11_piepvel", "zone11_ringeling", "zone11_wijsneus", "zone11_brie", "zone11_grijper"}
# places of hq14+: the burcht and what is inside, the kazerne, the last step, De Vingerwacht (r4_1)
Z11_GEBIED_WEG = {"zone11_burcht", "zone11_schaal", "zone11_poortkamer", "zone11_kazerne", "zone11_laatste_trede", "zone11_vingerwacht"}
# the big rings and walls (no outline of their own on the map: their box is the whole land)
Z11_RINGGEBIED = {"zone11_land1", "zone11_land2", "zone11_stad", "zone11_trappen", "zone11_muur1", "zone11_muur2", "zone11_muur3", "zone11_grauwhoven",
                  "zone11_hongertrappen", "zone11_keizerrijk", "zone11_kammen"}
# map points / book rows / finds of hq14+ (ids)
Z11_PLEK_WEG = re.compile(r"zone11_(briefje_\d+|duimtoren|troonbalkon|kampvuur_schaalrand|schaalrand|schat_grijphaak|schat_troonkussen|"
                          r"geheim_eerste_kom|geheim_kam_ademt|geheim_spinhol|spinhol|raid_\w+|finale_\w+|poortkamer|keizer\w*|katje|brief_(grijp|verlanglijstje)|"
                          r"offerschaal_\d+|laatste_trede|kazerne\w*|vingerwacht\w*|kooi_\d+|bord|welgenoeg\w*)$")
# item / loot ids of hq14+: the raid, the finale, De Vingerwacht's loot, the letters and the pluiskoek
Z11_ITEM_WEG = re.compile(r"^(?:vr_)?zone11_(raid_|finale_|baas_wijsvingerzwaard|baas_vingersteentje|npc_(grauwe_brief|stapeltje_briefjes|kleurpotloodje|"
                          r"brievenbusje|precies_kroontje|bloeischaaltje)|vd_briefje|pluiskoek)")
Z11_GIDS_WEG = {"zone11_burcht", "zone11_lege_schaal", "zone11_vleugels", "zone11_schaal"}
Z11_HUISDIER_WEG = {"roze_maantje"}
# the Kledingkast things of hq14+: the finale's Precies Passend Kroontje, the raid's Grijphaakje and Sokjes (afwerking)
Z11_KLEDING_WEG = {"zone11_kroontje", "zone11_grijphaakje", "zone11_sokjes"}
Z11_RIJDIER_WEG = {"avondroze_vahoegje", "avondroze"}

VERKLAPT_NL = "(Dit stukje verklapt het verhaal: speel het zelf!)"
VERKLAPT_EN = "(This bit gives the story away: play it yourself!)"
DOORN_HINT = "Een sprookje dat je eerst moet vinden."


def _zone(x):
    return str((x or {}).get("zone") or "")


def _id(x):
    return str((x or {}).get("id") or "")


def verboden(zone, tekst):
    """Does this text of a thing of `zone` say something that must stay behind the reveal / hidden? (Any zone: the names that
    belong to the reveals themselves; zone 8 / 9 things: also the words that only give it away there, like "Mika" or "vadsig".)"""
    if not tekst:
        return False
    t = str(tekst)
    if OVERAL.search(t):
        return True
    if zone == "zone8":
        return bool(Z8_WEG.search(t) or Z8_WIELEN.search(t))
    if zone == "zone9":
        return bool(Z9_WEG.search(t) or WEVERS.search(t))
    if zone == "zone10":
        return bool(Z10_WEG.search(t))
    if zone == "zone11":
        return bool(Z11_WEG.search(t))
    return False


def z11_weg(x):
    """126-z11-wiki: is this thing (any kind, by id) one of hq14+ (never on the site)?"""
    i = _id(x)
    return i in Z11_QUEST_WEG or i in Z11_NPC_WEG or i in Z11_GEBIED_WEG or i in Z11_GIDS_WEG or bool(Z11_PLEK_WEG.search(i) or Z11_ITEM_WEG.search(i))


def knip(zone, tekst):
    """125-z10-wiki: a text without the bits that tell too much: per sentence, first the comma part that says it ("..., bij de Eerste
    Koning (het Koningsvuur), ..."), else the whole sentence. "" when nothing is left."""
    if not verboden(zone, tekst):
        return tekst
    uit = []
    for zin in re.split(r"(?<=[.!?])\s+", str(tekst)):
        if not verboden(zone, zin):
            uit.append(zin)
            continue
        delen = re.split(r",\s+", zin)
        rest = [d for d in delen if not verboden(zone, d)]
        if rest and len(rest) < len(delen):
            z = ", ".join(rest)
            uit.append(z if z.endswith((".", "!", "?")) else z.rstrip(",;: ") + ".")
    return " ".join(uit)


def zone_van(x):
    """The zone of a thing; things without one (pets, mounts, clothes) by their id: z8_/vr_z8_ = zone 8, z9_ = zone 9."""
    z = _zone(x)
    if z:
        return z
    m = re.match(r"(?:vr_)?z([89])", _id(x)) or re.match(r"(?:vr_)?zone(1[01])_", _id(x))
    return f"zone{m[1]}" if m else ""


def _schoon_regels(zone, regels, test=None):
    """Dialogue lines [[who, name, text], ...]: a line that tells too much becomes one neutral line (once)."""
    test = test or (lambda x: verboden(zone, x))
    uit, weg = [], False
    for r in regels or []:
        if test(r[2]) or test(r[1]):
            if not weg:
                uit.append(["verteller", "Verteller", VERKLAPT_NL])
            weg = True
            continue
        uit.append(r)
    return uit


def _schoon_quest(q, test):
    """One quest's texts: a line for which test(text) says it tells too much becomes the neutral one (in place)."""
    for k in ("tekst", "bezig"):
        if test(q.get(k)):
            q[k] = VERKLAPT_NL
    if test(q.get("titel")):
        q["titel"] = "???"
    for d in q.get("doelen", []):
        if test(d.get("tekst")):
            d["tekst"] = VERKLAPT_NL
        if test(d.get("waar")) or test(d.get("waar_en")):
            d["waar"] = d["waar_en"] = ""
        for p in d.get("plekken") or []:
            if test(p.get("label")) or test(p.get("label_en")):
                p["label"] = p["label_en"] = None
    for k in ("aanbod", "klaar", "onderweg"):
        if q.get(k):
            q[k] = _schoon_regels("", q[k], test)
    b = q.get("beloning") or {}
    b["items"] = [x for x in b.get("items", []) if not test(x[0])]


def _in_schaal(pos):
    """126-z11-wiki: a spot inside the burcht ring the map hides (nevel.SCHAAL_VERBORGEN): the Schaalrand campfire, the balcony, ..."""
    from . import nevel
    if not (isinstance(pos, list) and len(pos) >= 2 and all(isinstance(c, (int, float)) for c in pos)):
        return False
    return ((pos[0] - nevel.SCHAAL_X) ** 2 + (pos[-1] - nevel.SCHAAL_Z) ** 2) ** 0.5 < nevel.SCHAAL_VERBORGEN


def _z11_weg(data):
    """126-z11-wiki: takes everything of hq14+ out of the data (every --open-zones: it is never on the site). Returns the counts."""
    tel = {}

    def houd(k, f):
        voor = len(data.get(k) or [])
        data[k] = [x for x in data.get(k) or [] if f(x)]
        tel[k] = voor - len(data[k])
    houd("quests", lambda q: q["id"] not in Z11_QUEST_WEG)
    weg_q = Z11_QUEST_WEG
    houd("npcs", lambda n: _id(n) not in Z11_NPC_WEG and not (_zone(n) == "zone11" and n.get("quests") and all(q in weg_q for q in n["quests"])))
    for n in data.get("npcs", []):
        if n.get("quests"):
            n["quests"] = [q for q in n["quests"] if q not in weg_q]
    houd("gebieden", lambda g: g["id"] not in Z11_GEBIED_WEG)
    for z in data.get("zones", []):
        if isinstance(z.get("gebieden"), list):
            z["gebieden"] = [g for g in z["gebieden"] if g not in Z11_GEBIED_WEG]
    houd("punten", lambda x: not Z11_PLEK_WEG.search(_id(x).split(":")[-1]) and x.get("gebied") not in Z11_GEBIED_WEG and not _in_schaal(x.get("pos")))
    houd("items", lambda i: not Z11_ITEM_WEG.search(i["id"]))
    items = {i["id"] for i in data.get("items", [])}
    data["sets"] = [x for x in data.get("sets", []) if not any(Z11_ITEM_WEG.search(i) for i in x.get("stukken", []))]
    for b in data.get("bazen", []):
        b["buit"] = [x for x in b.get("buit", []) if not Z11_ITEM_WEG.search(str(x))]
    houd("bazen", lambda b: not re.search(r"vr_zone11_(raid|finale)_|vr_zone11_baas_vingerwacht", str(b.get("entity") or "")))
    houd("huisdieren", lambda h: _id(h) not in Z11_HUISDIER_WEG)
    houd("rijdieren", lambda r: _id(r) not in Z11_RIJDIER_WEG)
    ru = data.get("rij_uiterlijk") or {}
    for k in ("vacht", "patroon", "tuig"):
        if isinstance(ru.get(k), dict):
            for r, v in list(ru[k].items()):
                if isinstance(v, dict):
                    ru[k][r] = {a: b for a, b in v.items() if a not in Z11_RIJDIER_WEG and not Z11_WEG.search(str(b))}
                elif isinstance(v, list):
                    ru[k][r] = [a for a in v if not Z11_WEG.search(str(a)) and not any(w in str(a) for w in Z11_RIJDIER_WEG)]
    houd("gids", lambda g: g["id"] not in Z11_GIDS_WEG)
    kl = data.get("kleding") or {}
    if isinstance(kl.get("dingen"), list):
        voor = len(kl["dingen"])
        kl["dingen"] = [x for x in kl["dingen"] if _id(x) not in Z11_KLEDING_WEG]
        tel["kleding"] = voor - len(kl["dingen"])
    houd("geheimen_lijst", lambda g: not Z11_PLEK_WEG.search(_id(g).split(":")[-1]) and g.get("gebied") not in Z11_GEBIED_WEG and not _in_schaal(g.get("pos")))
    data["geheimen"] = {k: v for k, v in data.get("geheimen", {}).items() if k not in Z11_GEBIED_WEG}
    for v in data.get("vindplekken") or []:
        v["dingen"] = [x for x in v.get("dingen", []) if not Z11_PLEK_WEG.search(_id(x)) and x.get("gebied") not in Z11_GEBIED_WEG
                       and not _in_schaal(x.get("pos"))]
        v["quests"] = [q for q in v.get("quests", []) if q not in weg_q]
    for z in data.get("boek", []):
        for c in z.get("categorieen", []):
            c["dingen"] = [e for e in c.get("dingen", []) if not (Z11_PLEK_WEG.search(_id(e)) or e.get("gebied") in Z11_GEBIED_WEG
                                                                   or _id(e) in Z11_QUEST_WEG or _id(e) in Z11_GEBIED_WEG
                                                                   or _in_schaal(e.get("pos")) and _id(e) not in Z11_RINGGEBIED
                                                                   or (z["zone"].startswith("zone11") or "zone11" in _id(e)) and
                                                                   (Z11_WEG.search(str(e.get("naam") or "")) or Z11_WEG.search(str(e.get("hint") or ""))))]
        z["categorieen"] = [c for c in z.get("categorieen", []) if c.get("dingen")]
        for c in z.get("categorieen", []):   # (a ring's row points at the Schaal's middle: no map link)
            for e in c["dingen"]:
                if _in_schaal(e.get("pos")):
                    e["pos"] = None
    for w in data.get("wezens", []):
        if _zone(w) == "zone11":
            w["gebieden"] = [g for g in w.get("gebieden", []) if g not in Z11_GEBIED_WEG]
    for q in data.get("quests", []):   # (a goal's places inside the burcht)
        for d in q.get("doelen", []):
            d["gebieden"] = [g for g in d.get("gebieden") or [] if g not in Z11_GEBIED_WEG]
    return tel


def pas_toe(bron, data):
    """Scrubs `data` (Bron.build's result) in place; returns the notes for the build report."""
    notes = []
    tel11 = _z11_weg(data)   # 126-z11-wiki: first, so nothing below ever sees a thing of hq14+
    # -- zone 8: the raid's loot -> only the spoiler card (data["onthulling"] never reaches a JSON file: pages.data_js drops it)
    raid_items = [i for i in data.get("items", []) if i["id"].startswith(Z8_RAID)]
    data["items"] = [i for i in data.get("items", []) if not i["id"].startswith(Z8_RAID)]
    weg_items = {i["id"] for i in raid_items}
    data["sets"] = [s for s in data.get("sets", []) if not (set(s.get("stukken", [])) & weg_items)]
    for b in data.get("bazen", []):
        b["buit"] = [x for x in b.get("buit", []) if x not in weg_items]
    data["onthulling"] = dict(z8raid=_raid(bron, raid_items))
    # -- NPCs
    npcs = []
    for n in data.get("npcs", []):
        z, nid = _zone(n), _id(n)
        if nid in WEVERS_NPC or nid in Z8_NA_NPC or nid.startswith(Z8_RAID) or nid in Z10_NA_NPC:
            continue
        if nid in DOORN_NPC or nid in Z10_RIJK_NPC:
            n.update(naam="???", waar="", praat=[], pos=None, verborgen=True)
        elif verboden(z, n.get("naam")):
            continue
        else:
            n["praat"] = [r for r in n.get("praat") or [] if not verboden(z, r)]
            if verboden(z, n.get("waar")):
                n["waar"] = ""
        npcs.append(n)
    data["npcs"] = npcs
    # -- quests: Doornguhsje's are secret quests; any line that tells too much becomes a neutral one
    import copy
    z10q = {}
    for q in data.get("quests", []):
        z = _zone(q)
        if z == "zone10":   # (the quest page shows the real walkthrough and dialogue behind its spoilers: HTML only)
            z10q[q["id"]] = copy.deepcopy(q)
        elif z == "zone11":   # (126-z11-wiki: the same, but never what belongs to hq14+: only a zone-8 reveal may sit behind a click)
            z10q[q["id"]] = copy.deepcopy(q)
            _schoon_quest(z10q[q["id"]], lambda x: bool(x) and bool(Z11_WEG.search(str(x))))
        if q["id"] in DOORN_QUEST or q["id"] in Z10_RIJK_QUEST:
            q["soort"] = "geheim"
        _schoon_quest(q, lambda x, z=z: verboden(z, x))
    data["onthulling"]["z10quests"] = {k: v for k, v in z10q.items() if v != next(q for q in data["quests"] if q["id"] == k)}
    # -- areas: the sleeping castle has no name until you find it
    for g in data.get("gebieden", []):
        if g["id"] in DOORN_GEBIED or g["id"] in Z10_RIJK_GEBIED:
            g["naam"] = g["naam_en"] = "???"
    # -- guide topics, lore
    data["onthulling"]["z10gids"] = {g["id"]: (g["titel"], g["tekst"]) for g in data.get("gids", []) if g["id"] in Z10_GIDS_WEG}
    for g in data.get("gids", []):   # (125-z10-wiki: a zone-10 topic loses the sentence that tells, not the whole topic)
        if _gids_zone(g) in ("zone10", "zone11") and g["id"] not in Z10_GIDS_WEG:   # (126-z11-wiki: + zone 11)
            g["tekst"] = knip(_gids_zone(g), g.get("tekst"))
    data["gids"] = [g for g in data.get("gids", []) if g["id"] not in Z8_GIDS_WEG | Z9_GIDS_WEG | Z10_GIDS_WEG
                    and not verboden(_gids_zone(g), g.get("titel")) and not verboden(_gids_zone(g), g.get("tekst"))]
    data["lore"] = [x for x in data.get("lore", []) if not verboden(_zone(x), x.get("titel")) and not verboden(_zone(x), x.get("tekst"))]
    # -- the book mirror: a row that names it becomes ??? with a neutral hint
    for z in data.get("boek", []):
        zz = "zone8" if z["zone"].startswith("zone8") else "zone9" if z["zone"].startswith("zone9") else "zone10" if z["zone"].startswith("zone10") else "zone11" if z["zone"].startswith("zone11") else ""
        for c in z.get("categorieen", []):
            for e in c.get("dingen", []):
                if verboden(zz, e.get("naam")) or verboden(zz, e.get("en")) or (zz == "zone9" and DOORN.search(e.get("hint") or "")) \
                        or (zz == "zone10" and e.get("id") in Z10_RIJK_GEBIED):
                    e.update(naam="???", en="???", geheim=True, hint=DOORN_HINT if zz == "zone9" else RIJK_HINT if zz == "zone10" else "", hint_en="",
                             tekst="", beloning="", pos=None)
                    for k in ("gebied_naam", "gebied", "lijst"):   # (125-z10-wiki: no area name, no map link either)
                        e.pop(k, None)
                elif verboden(zz, e.get("hint")) or verboden(zz, e.get("tekst")):
                    e.update(hint="", hint_en="", tekst="")
    # -- secrets list, finds
    data["geheimen_lijst"] = [g for g in data.get("geheimen_lijst", []) if not (verboden(_zone(g), g.get("naam")) or verboden(_zone(g), g.get("tekst"))
                                                                              or verboden(_zone(g), g.get("gebied_naam")) or g.get("gebied") in Z10_RIJK_GEBIED)]
    for s in data.get("vindplekken") or []:
        s["dingen"] = [x for x in s.get("dingen", []) if not (verboden(_zone(s), x.get("naam")) or verboden(_zone(s), x.get("tekst"))
                                                              or x.get("gebied") in Z10_RIJK_GEBIED)]
        for i, x in enumerate(s["dingen"], 1):
            x["nr"] = i
        s["quests"] = [q for q in s.get("quests", []) if q not in Z10_RIJK_QUEST]
    data["vindplekken"] = [s for s in data.get("vindplekken") or [] if s.get("dingen")]
    sets = {s["id"] for s in data["vindplekken"]}
    for q in data.get("quests", []) + list(data["onthulling"]["z10quests"].values()):   # (no link to a list that is gone)
        for d in q.get("doelen", []):
            if d.get("vind") and d["vind"] not in sets:
                d["vind"] = None
    # -- items, creatures, bosses, pets, mounts, clothes, recipes: by name and text (any zone may name a zone-8/9 thing)
    for i in data.get("items", []):
        z = _zone(i)
        i["flavour"] = [f for f in i.get("flavour", []) if not verboden(z, f)]
    data["items"] = [i for i in data.get("items", []) if not verboden(_zone(i), i.get("naam"))]
    for w in data.get("wezens", []):
        if verboden(_zone(w), w.get("tip")):
            w["tip"] = ""
        if _zone(w) == "zone10":   # (no hidden area in a creature's list of places)
            w["gebieden"] = [g for g in w.get("gebieden", []) if g not in Z10_RIJK_GEBIED]
    data["geheimen"] = {k: v for k, v in data.get("geheimen", {}).items() if k not in Z10_RIJK_GEBIED}
    for b in data.get("bazen", []):
        for k in ("tip", "tip2"):
            if verboden(_zone(b), b.get(k)):
                b[k] = ""
    pz = {h["id"]: f"zone{m[1]}" for h in (bron.rt or {}).get("huisdieren", []) for m in [re.search(r"vr_z([89])_", str(h.get("baas") or ""))] if m}
    pz.update({h: "zone10" for h in bron.Z10_HUISDIER})
    pz.update({h: "zone11" for h in bron.Z11_HUISDIER})
    rz = {"ridderpaard": "zone8", "reuzenzwaan": "zone8", "zeepkist": "zone8", "pompoenkoets": "zone9", "voorleesboek": "zone9",
          "mijnlorre": "zone10", "rotsbok": "zone10", "glimrups": "zone10",
          "ploegos": "zone11", "pompdraisine": "zone11", "formulierenvlieger": "zone11", "bloesemos": "zone11", "bloeidraisine": "zone11",
          "kindertekeningvlieger": "zone11"}
    for k, zones in (("huisdieren", pz), ("rijdieren", rz), ("krachten", {})):
        data[k] = [x for x in data.get(k, []) if not any(verboden(zones.get(_id(x), ""), x.get(v)) for v in ("naam", "tekst", "bron"))]
    kl = data.get("kleding") or {}
    if isinstance(kl.get("dingen"), list):
        kl["dingen"] = [x for x in kl["dingen"] if not any(verboden(zone_van(x), x.get(v)) for v in ("naam", "bron"))]
    am = data.get("ambachten") or {}
    am["recepten"] = [r for r in am.get("recepten", []) if not verboden(zone_van(r), r.get("naam"))]
    pu = data.get("puzzels") or {}
    pu["lijst"] = [x for x in pu.get("lijst", []) if not (verboden(_zone(x), x.get("naam")) or verboden(_zone(x), x.get("uitleg")))]
    data["punten"] = [x for x in data.get("punten", []) if not verboden(_zone(x), x.get("naam"))]
    # -- the browser's lang keys (vertaal.js): nothing of the raid or the reveal
    vt = data.get("vertaal") or {}
    data["vertaal"] = {k: v for k, v in vt.items() if not re.search(r"z8raid|raid8|z8verhaal\.(na|onthuld)|z9verhaal\.(brief|scene)|zone10verhaal\.(scene|brief|tablet|na)|"
                                                                  r"zone11(raid|finale)|zone11verhaal\.(scene|brief|na|spinhol)|zone11_(raid|finale|keizer|katje)|raid11|"
                                                                  r"zone11\w*\.(\w+\.)*\w*(vingerwacht|spinhol|eerste_kom|kam_ademt|offerschaal)", k)
                       and not NOOIT_11.search(k) and not NOOIT_11.search(str(v))
                       and not (re.search(r"zone11", k) and (Z11_WEG.search(str(v)) or Z11_PLEK_WEG.search(k.rsplit(".", 1)[-1].split(":")[-1])))
                       and not (k.startswith("loot:") and k[5:] in weg_items)
                       and not verboden("zone11" if "zone11" in k else "zone10" if "zone10" in k else "zone8" if "z8" in k else "zone9" if "z9" in k else "", v)}
    # -- the title Nerd: kept, but "nog niet te verdienen" (BOUWPLAN 2.4)
    notes.append("onthulling: zone 11 hq14+ taken out (" + ", ".join(f"{k} {v}" for k, v in tel11.items() if v) + ")")
    notes.append(f"onthulling: zone-8 raid behind the reveal ({len(raid_items)} raid items on the spoiler card only); Doornguhsje ???; "
                 f"zone 10: Het Vergeten Rijk ??? ({len(Z10_RIJK_QUEST)} secret quests), {len(data['onthulling']['z10quests'])} quest pages with their own spoilers")
    return notes


def _gids_zone(g):
    m = re.match(r"z(\d)_", g.get("id") or "") or re.match(r"zone(1[01])_", g.get("id") or "")
    return f"zone{m[1]}" if m else ""


def _raid(bron, items):
    """The spoiler card's content: the raid's name, its four parts, its three bosses with their tip, its loot (names)."""
    t = bron.t
    bazen = [dict(id=k, naam=t(f"entity.guhs.vr_z8raid_baas_{k}", k), tip=bron.schoon(t(f"vadsrijk.z8raid.tip.{k}", "")).replace("Raid-tip: ", ""))
             for k in ("stempel", "streng", "brie")]
    delen = [(t(f"vadsrijk.z8raid.deel.{i}", ""), t(f"vadsrijk.z8raid.deel.{i}.onder", "")) for i in range(1, 5) if t(f"vadsrijk.z8raid.deel.{i}")]
    return dict(naam=t("vadsrijk.z8raid.titel", "De Rijdende Burcht"), bazen=bazen, delen=delen,
                items=[dict(id=i["id"], naam=i["naam"], slot=i.get("slot"), flavour=(i.get("flavour") or [""])[0]) for i in items])


def kaartje(b, P):
    """The zone-8 reveal card (zone hub, bosses page): everything about the raid De Rijdende Burcht, behind ONE spoiler click.
    HTML only (pages.data_js keeps data["onthulling"] out of every JSON file). Empty when zone 8 is not in the data."""
    from .pages import ESC, t, p, spoiler
    R = (b.d.get("onthulling") or {}).get("z8raid")
    if not R or not any(z["id"] == "zone8" for z in b.d["zones"]):
        return ""
    slot = {"wapen": "wapen", "hoofd": "hoofd", "borst": "borst", "benen": "benen", "voeten": "voeten", "ring": "ring", "ketting": "ketting", "oorbel": "oorbel"}
    binnen = (f'<h3>{ESC(R["naam"])} <small class="muted">raid</small></h3>'
              + p("After the final and the Round Table the castle of the Das is a raid for 1 to 10 players (recommended lv 80). It starts at De Opstelplaats, by the Dassenburcht.",
                  "Na de finale en De Ronde Tafel is de burcht van de Das een raid voor 1 tot 10 spelers (aanbevolen lv 80). Hij begint bij De Opstelplaats, bij de Dassenburcht.")
              + "<ol>" + "".join(f"<li><b>{ESC(a)}</b>{(': ' + ESC(o)) if o else ''}</li>" for a, o in R["delen"]) + "</ol>"
              + f'<h4>{t("The bosses", "De bazen")}</h4><ul>' + "".join(f'<li><b>{ESC(x["naam"])}</b>{(": " + ESC(x["tip"])) if x["tip"] else ""}</li>' for x in R["bazen"]) + "</ul>"
              + (f'<h4>{t("Loot", "Buit")}</h4><ul>' + "".join(f'<li>{ESC(i["naam"])}{(" <small class=muted>(" + slot.get(i["slot"], i["slot"]) + ")</small>") if i.get("slot") else ""}'
                                                               f'{(" <i>" + ESC(i["flavour"]) + "</i>") if i.get("flavour") else ""}</li>' for i in R["items"]) + "</ul>" if R["items"] else ""))
    inner = (f'<h3>{t("And after the final...", "En na de finale...")}</h3>'
             + spoiler(binnen, "Big story spoiler: only open this once you have played the final", "Grote verhaalspoiler: klik pas als je de finale hebt gespeeld"))
    return f'<div class="kaartje" data-zone="8">{inner}</div>'


# ---- zone 10 ------------------------------------------------------------------------------------------------------------------------
def raid10_kaartje(b, P):
    """125-z10-wiki: the raid De Grote Pers (zone hub + bosses page): no reveal, a normal card (its four parts, the bosses with their raid
    tip, the Persvilt set). Empty when zone 10 is not in the data."""
    from .pages import ESC, t, p
    if not any(z["id"] == "zone10" for z in b.d["zones"]):
        return ""
    nl = b.bron_tx
    delen = [(nl(f"vadsrijk.zone10raid.deel.{i}")[0], nl(f"vadsrijk.zone10raid.deel.{i}.onder")[0]) for i in range(1, 5) if b.heeft(f"vadsrijk.zone10raid.deel.{i}")]
    bazen = [(nl(f"entity.guhs.vr_zone10_raid_baas_{k}")[0], re.sub(r"^Raid-tip: ", "", nl(f"vadsrijk.zone10raid.tip.{k}")[0]) if b.heeft(f"vadsrijk.zone10raid.tip.{k}") else "")
             for k in ("knarsbeen", "kwark", "drukduim") if b.heeft(f"entity.guhs.vr_zone10_raid_baas_{k}")]
    items = [i for i in b.d["items"] if i["id"].startswith("zone10_raid_")]
    naam = nl("vadsrijk.zone10raid.titel")[0]
    li = "".join(f'<li><b>{ESC(a)}</b>{(": " + ESC(o)) if o and not verboden("zone10", o) else ""}</li>' for a, o in delen)
    bz = "".join(f'<li><b>{ESC(a)}</b>{(": " + ESC(tip)) if tip and not verboden("zone10", tip) else ""}</li>' for a, tip in bazen)
    it = "".join(f"<li>{b.l_item(i['id'], P)}</li>" for i in items)
    inner = (f'<h3>{ESC(naam)} <small class="muted">raid</small></h3>'
             + p("After the main quest 'Onder de duim' the fortress of Maarschalk Drukduim is a raid for 1 to 10 players (recommended lv 90). "
                 "Verzetsheraut Fluister waits on the quay of De Grote Pers: stand on the cushion for 3 seconds. Alone is fine too.",
                 "Na de hoofdquest 'Onder de duim' is de vesting van Maarschalk Drukduim een raid voor 1 tot 10 spelers (aanbevolen lv 90). "
                 "Verzetsheraut Fluister wacht op de kade van De Grote Pers: ga 3 tellen op het kussen staan. Alleen mag ook.")
             + (f"<ol>{li}</ol>" if li else "") + (f'<h4>{t("The bosses", "De bazen")}</h4><ul>{bz}</ul>' if bz else "")
             + (f'<h4>{t("Loot", "Buit")}</h4><ul>{it}</ul>' if it else ""))
    return f'<div class="kaartje" data-zone="10">{inner}</div>'


def kaartje10(b, P):
    """125-z10-wiki: the reveals of De Holle Berg on the zone hub, each behind its own spoiler named after the quest where you learn it.
    HTML only. Empty when zone 10 is not in the data."""
    from .pages import ESC, t, p, spoiler, slug
    if not any(z["id"] == "zone10" for z in b.d["zones"]):
        return ""
    O = b.d.get("onthulling") or {}
    gids = O.get("z10gids") or {}
    rijk = [g for g in b.alle["gebieden"] if g["id"] in Z10_RIJK_GEBIED]
    nl_, en_ = b.bron_tx("vadsrijk.npc.q.zone10_hq04_schacht13.titel"), b.bron_tx("vadsrijk.npc.q.zone10_hq05_wiewil.titel")
    namen = [b.bron_tx("vadsrijk.npc.naam." + n)[0] for n in sorted(Z10_RIJK_NPC) if b.heeft("vadsrijk.npc.naam." + n)]
    qs = [x for x in sorted(Z10_RIJK_QUEST) if x in b.q]
    deel1 = (f'<h4>{ESC(gids.get("zone10_vergeten_rijk", ("Het Vergeten Rijk", ""))[0])}</h4>'
             + (f'<p>{ESC(gids["zone10_vergeten_rijk"][1])}</p>' if "zone10_vergeten_rijk" in gids else "")
             + (f'<p><b>{t("Places", "Plekken")}:</b> ' + ", ".join(ESC(b.bron_tx("vadsrijk.kern.gebied." + g["id"])[0]) + f' <small class="muted">lv {g["lv"][0]}-{g["lv"][1]}</small>'
                                                                  for g in rijk) + "</p>" if rijk else "")
             + (f'<p><b>{t("Who lives there", "Wie er woont")}:</b> {ESC(", ".join(namen))}</p>' if namen else "")
             + (f'<p><b>{t("Its quests", "De quests daar")}:</b> ' + ", ".join(f'<a href="{b.r(P)}quests/{slug(x)}.html">{ESC(b.bron_tx("vadsrijk.npc.q." + x + ".titel")[0])}</a>' for x in qs) + "</p>" if qs else ""))
    deel2 = (f'<h4>{ESC(gids.get("zone10_nogdieper", ("Nogdieper", ""))[0])}</h4>'
             + (f'<p>{ESC(gids["zone10_nogdieper"][1])}</p>' if "zone10_nogdieper" in gids else "")
             + p("On the wall of the old royal kitchen someone drew a kitten with a crown that slides over its ears. Wachter Nogsteeds saw it happen: "
                 "a grey kitchen kitten, always hungry, took the crown of the last king and walked out of the kingdom, east. It never looked back. "
                 "Refugees say the Keizer wears a crown that is much too small.",
                 "Op de muur van de oude koninklijke keuken heeft iemand een katje getekend met een kroon die over zijn oren zakt. Wachter Nogsteeds zag "
                 "het gebeuren: een grijs keukenkatje, altijd honger, pakte de kroon van de laatste koning en liep het rijk uit, naar het oosten. Het keek "
                 "nooit om. Vluchtelingen zeggen dat de Keizer een kroon draagt die veel te klein is."))
    deel3 = p("When the heart has been cheered up it is empty: grey with one pink spot. Then the whole mountain comes over the bridge with real crystals, "
              "soup, light and scarves, and sings the old lullaby to the tune of the miners' work song. The heart hums back and beats again, and for the "
              "first time the Vadsleidingen falter. From deep in the rock, one boom: the Duim has noticed.",
              "Als het hart is opgevrolijkt, is het leeg: grijs met één roze vlekje. Dan komt de hele berg over de hartbrug, met echte kristallen, soep, "
              "licht en sjaals, en zingt het oude slaapliedje op de wijs van het werklied van de mijnwerkers. Het hart zoemt terug en klopt weer, en "
              "voor het eerst haperen de Vadsleidingen. Van heel diep door de rots: één boem. De Duim heeft het gemerkt.")
    deel4 = p("Maarschalk Drukduim knows that Brie bluffs. On De Grote Meter the pointer of Het Ridderrijk stands at zero, every day, and he counted "
              "Brie's army on his thumb: forty-one. Klerk Kwark wrote his letter to the Keizer for him: 'Brie. Liegt.' After the raid he cannot tear it "
              "up (he cannot pick anything up), so he sits on it. Then he holds a door open, for the first time, by choice.",
              "Maarschalk Drukduim weet dat Brie bluft. Op De Grote Meter staat de wijzer van Het Ridderrijk op nul, elke dag, en hij telde het leger "
              "van Brie op zijn duim: eenenveertig. Klerk Kwark schreef zijn brief aan de Keizer voor hem op: 'Brie. Liegt.' Na de raid kan hij hem niet "
              "verscheuren (hij kan niks oppakken), dus gaat hij erop zitten. Daarna houdt hij een deur open, voor het eerst, omdat hij dat zelf wil.")
    q6, q7 = b.bron_tx("vadsrijk.npc.q.zone10_hq06_bergeshart.titel")[0], b.bron_tx("vadsrijk.npc.q.zone10_hq07_pers.titel")[0]
    inner = (f'<h3>{t("The secrets of the mountain", "De geheimen van de berg")}</h3>'
             + p("Every part tells what one quest of the main story reveals. Only open it once you have played that quest.",
                 "Elk stukje vertelt wat één quest van het hoofdverhaal onthult. Klik pas als je die quest hebt gespeeld.")
             + spoiler(deel1, f"After '{nl_[1]}' (the hidden hall)", f"Na '{nl_[0]}' (de verborgen hal)")
             + spoiler(deel2, f"After '{en_[1]}' (the old kingdom)", f"Na '{en_[0]}' (het oude rijk)")
             + spoiler(deel3, f"After '{q6}' (the heart of the mountain)", f"Na '{q6}' (het hart van de berg)")
             + spoiler(deel4, f"After '{q7}' and the raid (what the Duim knows)", f"Na '{q7}' en de raid (wat de Duim weet)"))
    return f'<div class="kaartje" data-zone="10">{inner}</div>'


# ---- the release check -----------------------------------------------------------------------------------------------------------
# words that must never be readable without a click on the published site (zone1check --release greps them per page)
NOOIT_10 = re.compile(r"Drukduim|Maarschalk")   # (zone 8's rule: only while zone 10 is closed; from --open-zones 10 he is that zone's raid boss)
NOOIT = re.compile(r"Brie van Bluf|Lange Vinger|\bNiks\b(?= en Noppes)|\bNoppes\b|"
                   r"nog lang en vadsig|In goud\. .?vadsig|Sla zachtjes om|Toen viel de inkt om")
ACHTER_KLIK = re.compile(r"Doornguhsje|Doornslot|Rijdende Burcht|Generaal Brie|Grote Stempel|"
                         r"Nogdieper|Wiewil|Ikwil|[Kk]eukenkatje|Vergeten Rijk|Brie\W{1,3}(?:[Ll]iegt|LIEGT|bluft)")   # (125-z10-wiki)


# 126-z11-wiki: words of hq14+ of zone 11 that are NOWHERE on the site, not even behind a click (checked on the raw files)
NOOIT_11 = re.compile(r"Kinderbriefj|Lieve Keizer|Bloeiweg|Hof van Nooitgenoeg|[Ww]elgenoeg|WELGENOEG|Camembert|Mascarpone|Pecorino|Manchego|"
                      r"Opper-Grijper|Kale Kerker|[Tt]roondeur|Poortkamer|Eerste Kom|kam ademt|Duimtoren|Grijpkazerne|Avondroze|Roze Maantje|"
                      r"Precies Passend|Keizer-Mika verslagen|Vol Schaaltje|[Gg]egrepen guh|Grijphaakje|zone11_(?:kroontje|grijphaakje|sokjes)|zone11_(?:hq1[4-8]|r4_[124-6]|na_\d|r3_10)|vr_zone11_(?:raid|finale)")


def controle(tekst, n=99):
    """The forbidden words in a text that is readable without a click: [(word, 'nooit'|'klik')]. n = the open zones (Drukduim may be
    named from zone 10 on)."""
    uit = [(m, "nooit") for m in sorted(set(NOOIT.findall(tekst)))]
    if n < 10:
        uit += [(m, "nooit") for m in sorted(set(NOOIT_10.findall(tekst)))]
    uit += [(m, "klik") for m in sorted(set(ACHTER_KLIK.findall(tekst)))]
    return uit


def lek(site, n=99):
    """zone1check --release: every published file. js/json/xml/txt: none of the words at all (the reveal card is HTML only). A page:
    none of them outside a spoiler (<details>; its <summary> counts as visible), titles and alt texts included, both languages.
    Returns [(file, [(word, kind)])]."""
    import html as _h
    import os
    from html.parser import HTMLParser

    class Zonder(HTMLParser):
        def __init__(self):
            super().__init__(convert_charrefs=True)
            self.stack, self.tekst = [], []

        def dicht(self):
            d = 0
            for x in self.stack:
                if x == "details":
                    d += 1
                elif x == "summary" and d:
                    d -= 1
            return d > 0

        def handle_starttag(self, tag, attrs):
            a = dict(attrs)
            if not self.dicht():
                self.tekst += [a[k] for k in ("title", "alt", "placeholder", "aria-label", "content", "data-naam") if a.get(k)]
            if tag not in ("br", "img", "input", "meta", "link", "hr", "source", "wbr", "area", "col", "embed", "param", "track"):
                self.stack.append(tag)

        def handle_endtag(self, tag):
            while self.stack:
                if self.stack.pop() == tag:
                    break

        def handle_data(self, data):
            if not self.dicht() and not (self.stack and self.stack[-1] in ("script", "style")):
                self.tekst.append(data)
    uit = []
    for dp, _, fs in os.walk(site):
        for f in fs:
            if not f.endswith((".html", ".js", ".json", ".xml", ".txt")):
                continue
            pth = os.path.join(dp, f)
            ruw = _h.unescape(open(pth, encoding="utf-8", errors="replace").read())
            if f.endswith(".html"):
                z = Zonder()
                z.feed(ruw)
                g = controle(" ".join(z.tekst), n)
            else:
                g = controle(ruw, n)
            g += [(m, "nooit (zone 11, hq14+)") for m in sorted(set(NOOIT_11.findall(ruw)))]   # (126-z11-wiki: also inside a spoiler)
            if g:
                uit.append((os.path.relpath(pth, site).replace("\\", "/"), g))
    return uit


def wiki_weg(site, n=99):
    """The main wiki (/wiki/, tools/make_wiki_site.py) builds a page for every vr_ item, block and creature: the ones that would give a
    reveal away go (poort.filter_wiki, at every --open-zones): the raid's things and trophy, the post-raid and sleeping-castle NPCs, the
    weavers, and any page whose title or text says one of the reveal names."""
    weg = []
    for pid, pg in site.pages.items():
        low = pid.lower()
        if re.search(r"z8raid|trofee_raid8|z8_brie_na|z9_npc_(doornguhsje|geeuw|wekker|niks|noppes)|z9_slaapmuts", low):
            weg.append(pid)
            continue
        if re.search(r"zone10_npc_(stoffer|nogsteeds|galmvijf|poortbeeld|bikkel_rijk|drukduim_poort)", low):
            weg.append(pid)
            continue
        # 126-z11-wiki: zone 11's things of hq14+ (the raid, the finale, the Keizer, the letters, the trophy of the raid, De Vingerwacht)
        if re.search(r"vr_zone11_(raid|finale)|trofee_raid11|trofee_zone11|vr_zone11_figuur_gegrepen_guh|vr_zone11_baas_(trofee_)?vingerwacht|vr_zone11_npc_(keizer|katje|fluister|hendel|drukduim|manchego|"
                     r"camembert|pecorino|piepvel|ringeling|wijsneus|brie|grauwe_brief|stapeltje_briefjes|kleurpotloodje|brievenbusje|precies_kroontje|"
                     r"bloeischaaltje)|vr_zone11_vd_briefje|vr_zone11_pluiskoek", low) or (("zone11" in low or "vr_zone11" in low)
                                                                                         and Z11_ITEM_WEG.search(low.split("/")[-1])):
            weg.append(pid)
            continue
        if "vr_z8" in low or "vr_z9" in low or "vr_zone10" in low or "vr_zone11" in low or "vadsrijk" in low:
            tekst = " ".join([pg.title or "", pg.title_en or "", pg.lead_nl or "", pg.lead_en or ""] + [str(v) for _, _, v in pg.infobox]
                             + [x[3] for x in pg.sections])
            if NOOIT.search(tekst) or OVERAL.search(tekst) or (n < 10 and NOOIT_10.search(tekst)) or ("zone10" in low and Z10_WEG.search(tekst))                     or NOOIT_11.search(tekst) or ("zone11" in low and Z11_WEG.search(tekst)):
                weg.append(pid)
    return weg
