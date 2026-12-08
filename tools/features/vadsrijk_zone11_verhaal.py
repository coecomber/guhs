"""
Zone 11 Het Keizerrijk, slice verhaal "Wie wil er nog?" (126-z11-verhaal; Java: feature/vadsrijk/zone11/verhaal; design:
guhs1100-avontuur/zone11/VERHAAL11.md). Same quest system as zones 1-10:
  - the people: tools/features/zone11_verhaal/npcs11.py (names, idle lines, where; lines after each ring, the raid, the finale);
  - the 18 main quests: zone11_verhaal/quests11.py, the 41 side quests: zone11_verhaal/quests11_zij.py -> data/guhs/vadsrijk/npc/quests_zone11.json;
  - where everything is (relative to the world's anchors), the melds at places and the finds: zone11_verhaal/plekken11.py (+ plekken11_zij.py)
    -> PL/verhaal.json, key "verhaal" (the world's reader takes only "plekken": we never override a land slice's id);
  - the rest (scenes, choices, Kinderbriefjes, letters, treasures, secrets, Gids, titles, book rows, short lines): zone11_verhaal/teksten11.py (+ _zij);
  - here: checks and writing (quests json, verhaal.json, vondsten/zone11.json, lang, advancements, item models).
Own texts "vadsrijk.zone11verhaal.*"; NPCs and quests follow zone 7 ("vadsrijk.npc.*"). Dutch; en_us gets the same Dutch; no long dashes.
Standalone (from the project root): python tools/features/vadsrijk_zone11_verhaal.py
"""
import json
import os
import re
import sys

_HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(_HIER, "zone11_verhaal"))
from npcs11 import NA_KLAAR, NA_RAID, NA_RING, NPCS  # noqa: E402
import plekken11 as PL  # noqa: E402
import quests11 as Q  # noqa: E402
import teksten11 as T  # noqa: E402

try:   # the side quests (their own module, written alongside)
    import quests11_zij as QZ  # noqa: E402
    import plekken11_zij as PZ  # noqa: E402
    import teksten11_zij as TZ  # noqa: E402
except ImportError:   # (not there yet)
    QZ = PZ = TZ = None

P = "vadsrijk.npc."
Z = "vadsrijk.zone11verhaal."
V = "vadsrijk.vondst."
ROOT = os.path.abspath(os.path.join(_HIER, "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
CONTRACT = os.path.join(RES, "data", "guhs", "vadsrijk", "zone11", "plekken", "contract.json")
IDS_JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone11", "Z11Ids.java")
ITEM_VD = "guhs:vr_zone11_vd_"
# the melds the Java side plays itself (not a place of the data): the ring settings, the raid and finale stand-ins, hq18's scenes
JAVA_MELD = {"ring1", "ring2", "ring3", "ring4", "raid_klaar", "finale_klaar", "vahoegje", "vleugels", "rit", "bloeiwegen", "geefronde", "leidingpuzzel",
             "loket", "posters", "kudde_vol", "pomp_vol", "kolos_vol", "vingerwacht_vol"}
# the melds other slices send (wezens: feeding and filling; the field bosses' "<x>_vol"; the hook of a Grijper)
ANDER_MELD = {"voer_holle_guh", "voer_muisje", "voer_blub", "voer_gegrepen_guh", "volle_haak"}


# ---------------------------------------------------------------------------------------------------------------------------------
# the data, merged (main + side)
# ---------------------------------------------------------------------------------------------------------------------------------
def alle_quests():
    return Q.QUESTS + (QZ.QUESTS if QZ else [])


def alle_npc():
    return dict(PL.NPC)


def alle_poi():
    d = dict(PL.POI)
    if PZ:
        for k, v in PZ.POI.items():
            assert k not in d, f"poi twice: {k}"
            d[k] = v
    return d


def alle_meld():
    return PL.MELD + (PZ.MELD if PZ else [])


def alle_vondst():
    d = dict(PL.VONDST)
    if PZ:
        for k, v in PZ.VONDST.items():
            assert k not in d, f"find kind twice: {k}"
            d[k] = v
    return d


def _samen(a, b):
    d = dict(a)
    if b:
        for k, v in b.items():
            assert k not in d, f"twice: {k}"
            d[k] = v
    return d


def items():
    return _samen(T.QUEST_ITEMS, TZ.QUEST_ITEMS if TZ else None)


def keuzes():
    return _samen(T.KEUZE, getattr(TZ, "KEUZE", None) if TZ else None)


def keuze_uit():
    return _samen(T.KEUZE_UIT, getattr(TZ, "KEUZE_UIT", None) if TZ else None)


def plek_poi():
    return _samen(T.PLEK_POI, TZ.PLEK_POI if TZ else None)


def plek_gebied():
    return _samen(T.PLEK_GEBIED, getattr(TZ, "PLEK_GEBIED", None) if TZ else None)


def zeg():
    return _samen(T.ZEG, getattr(TZ, "ZEG", None) if TZ else None)


def _contract():
    with open(CONTRACT, encoding="utf-8") as f:
        c = json.load(f)
    return set(c["plekken"]), {g["id"]: g for g in c["gebieden"]}


def _java_ids():
    with open(IDS_JAVA, encoding="utf-8") as f:
        src = f.read()
    meld = set(re.findall(r'"([a-z0-9_]+)"', re.search(r"MELDINGEN = List\.of\((.*?)\);", src, re.S)[1]))
    spel = set(re.findall(r'"([a-z0-9_:]+)"', re.search(r"SPELMELDINGEN = List\.of\((.*?)\);", src, re.S)[1]))
    npcs = set(re.findall(r'"(zone11_[a-z0-9_]+)"', re.search(r"NPCS = List\.of\((.*?)\);", src, re.S)[1]))
    quests = re.findall(r'"(zone11_[a-z0-9_]+)"', re.search(r"HOOFD = List\.of\((.*?)\);", src, re.S)[1]) \
        + re.findall(r'"(zone11_[a-z0-9_]+)"', re.search(r"ZIJ = List\.of\((.*?)\);", src, re.S)[1])
    return meld, spel, npcs, quests


def _dash(k, v):
    assert "—" not in v and "–" not in v, f"long dash in {k}"


def mkey(m, i):
    """The lang key of line i of a meld at places."""
    return f"m.{m['quest'][7:]}.{m['meld']}.{i}"


def vkey(soort, i):
    return f"v.{soort}.{i}"


# ---------------------------------------------------------------------------------------------------------------------------------
# texts
# ---------------------------------------------------------------------------------------------------------------------------------
def teksten():
    t = {}
    for id, (naam, regels, waar) in NPCS.items():
        assert len(regels) == 3, id
        t[P + "naam." + id] = naam
        t[P + "plek.npc." + id] = waar
        for i, r in enumerate(regels, 1):
            t[P + f"praat.{id}.{i}"] = r
    for n, bron in NA_RING.items():
        for id, l in bron.items():
            assert id in NPCS, id
            for i, x in enumerate(l):
                t[Z + f"na.ring{n}.{id}.{i}"] = x
    for fase, bron in (("raid", NA_RAID), ("klaar", NA_KLAAR)):
        for id, l in bron.items():
            assert id in NPCS, id
            for i, x in enumerate(l):
                t[Z + f"na.{fase}.{id}.{i}"] = x
    for id, x in plek_poi().items():
        t[P + "plek.poi." + id] = x
    for id, x in plek_gebied().items():
        t[P + "plek.gebied." + id] = x
    for id, (naam, tex, lore) in items().items():
        t[f"item.guhs.vr_zone11_npc_{id}"] = naam
        if lore:
            t[f"item.guhs.vr_zone11_npc_{id}.lore"] = lore
    t["item.guhs.vr_zone11_pluiskoek"] = "Pluiskoek van Kok Knapperkorst"
    t["item.guhs.vr_zone11_pluiskoek.lore"] = "Een beetje zwart aan de onderkant. Hij is de hele reis mee geweest."
    t["item.guhs.vr_zone11_vd_briefje"] = "Kinderbriefje"
    for q in alle_quests():
        s = P + "q." + q["id"]
        t[s + ".titel"], t[s + ".tekst"], t[s + ".bezig"] = q["titel"], q["tekst"], q["bezig"]
        for i, d in enumerate(q["doelen"]):
            t[s + f".doel.{i}"] = d["tekst"]
        for deel in ("aanbod", "klaar"):
            for i, (_w, x) in enumerate(q[deel]):
                t[s + f".{deel}.{i}"] = x
        for npc, regels in q["praat"].items():
            for i, (_w, x) in enumerate(regels):
                t[s + f".praat.{npc}.{i}"] = x
    for m in alle_meld():
        for i, x in enumerate(m["zin"]):
            t[Z + mkey(m, i)] = x
    for soort, v in alle_vondst().items():
        for i, x in enumerate(v["zin"]):
            t[Z + vkey(soort, i)] = x
    for id, (titel, onder, regels) in T.SCENES.items():
        t[Z + f"scene.{id}.titel"], t[Z + f"scene.{id}.onder"] = titel, onder
        for i, r in enumerate(regels):
            t[Z + f"scene.{id}.{i}"] = r
    for id, x in T.SCENE_EXTRA.items():
        t[Z + "scene." + id] = x
    for k, x in T.STAND.items():
        t[Z + "stand." + k] = x
    for id, (regels, opties, _goed, fout) in keuzes().items():
        for i, r in enumerate(regels):
            t[Z + f"keuze.{id}.{i}"] = r
        for i, o in enumerate(opties):
            t[Z + f"keuze.{id}.optie.{i}"] = o
        if fout:
            t[Z + f"keuze.{id}.fout"] = fout
    for id, l in keuze_uit().items():
        for i, x in enumerate(l):
            t[Z + f"keuze.{id}.uit.{i}"] = x
    for n, x in T.RING_GEEN.items():
        t[Z + f"ring.geen.{n}"] = x
    for n, (tekst, waar) in T.BRIEFJES.items():
        t[Z + f"briefje.{n}"], t[Z + f"briefje.waar.{n}"] = tekst, waar
    for id, (naam, regels, waar) in T.BRIEVEN.items():
        t[Z + "brief.naam." + id], t[Z + "brief.waar." + id] = naam, waar
        for i, x in enumerate(regels):
            t[Z + f"brief.{id}.{i}"] = x
    for id, (naam, tekst) in T.SCHATTEN.items():
        t[Z + "schat.naam." + id], t[Z + "schat." + id] = naam, tekst
    for id, (naam, hint, tekst) in T.GEHEIMEN.items():
        t[Z + "geheim." + id], t[Z + "geheim.hint." + id], t[Z + "geheim.tekst." + id] = naam, hint, tekst
    t[Z + "geheim.verborgen"] = T.GEHEIM_VERBORGEN
    for id, x in T.GEHEIM_NA.items():
        t[Z + "geheim.na." + id] = x
    for id, (titel, tekst) in T.GIDS.items():
        t[P + f"gids.{id}.titel"], t[P + f"gids.{id}.tekst"] = titel, tekst
    for id, (titel, tekst) in T.TIPS.items():
        t[P + f"tip.{id}.titel"], t[P + f"tip.{id}"] = titel, tekst
    for k, (n, h) in T.TITELS.items():
        t["gui.guhs.titels.naam." + k], t["gui.guhs.titels.hint." + k] = n, h
    t["gui.guhs.titels.naam.vr_bevrijder_van_het_keizerrijk"] = "Bevrijder van het Keizerrijk"
    t["gui.guhs.titels.hint.vr_bevrijder_van_het_keizerrijk"] = "Het Verkenningsboek van Het Keizerrijk helemaal vol"
    for k, v in T.UITKIJKEN.items():
        t["vadsrijk.wereld.uitkijk." + k] = v
    for k, v in T.KAMPVUUR_NAAM.items():
        t[Z + "kampvuur." + k] = v
        t[P + "plek.kampvuur." + k] = "bij het kampvuur van " + v
    for k, v in T.BOEK.items():
        t[Z + k] = v
    for k, v in zeg().items():
        t[Z + k] = v
    if TZ:
        for k, v in getattr(TZ, "EXTRA", {}).items():   # (side quests: their own extra keys, already with the prefix)
            assert k.startswith(Z) or k.startswith(P) or k.startswith("item.guhs.vr_zone11_") or k.startswith("gui.guhs.titels."), k
            t[k] = v
    t.update(vindbaar_teksten())
    for k, v in t.items():
        assert "%" not in v.replace("%s", "").replace("%%", ""), f"stray % in {k}"
        _dash(k, v)
        assert "z11_" not in k, f"z11_ in a key: {k}"
    return t


# ---------------------------------------------------------------------------------------------------------------------------------
# the quests
# ---------------------------------------------------------------------------------------------------------------------------------
def quests_json():
    meld, spel, npc_ids, quest_ids = _java_ids()
    ankers, gebieden = _contract()
    qs = alle_quests()
    ids = [q["id"] for q in qs]
    assert len(ids) == len(set(ids)), "a quest twice"
    if QZ:
        assert sorted(ids) == sorted(quest_ids), f"quests differ from Z11Ids: {set(ids) ^ set(quest_ids)}"
    assert [q["id"] for q in qs if q["soort"] == "hoofd"] == Q.HQ == quest_ids[:18], "main quests in story order"
    pois = set(alle_poi()) | ankers | {s for v in alle_vondst().values() for s in v["plekken"]}
    gebied_ok = set(gebieden) | {"zone10_onderdak"}
    npcs_ok = set(NPCS) | {"kok", "zone11_fluister", "zone11_hendel", "zone11_drukduim"}   # (the last three: the raid slice places them)
    melds_hier = {(m["quest"], m["meld"]) for m in alle_meld()}
    uit = []
    for q in qs:
        for wie in (q["gever"], q["inleveren"]):
            assert wie in npcs_ok, f"{q['id']}: unknown NPC {wie}"
        for na in q["na"]:
            assert na in ids or na.startswith("zone10_") or na.startswith("@"), f"{q['id']}: {na}"
        for d in q["doelen"]:
            soort, _, x = d["plek"].partition(":")
            assert soort in ("npc", "poi", "gebied"), f"{q['id']}: objective without a plek: {d['tekst']}"
            assert x in {"npc": npcs_ok, "poi": pois, "gebied": gebied_ok}[soort], f"{q['id']}: unknown plek {d['plek']}"
            if soort == "poi":
                assert x in plek_poi(), f"{q['id']}: no where text for {x}"
            if soort == "gebied" and x != "zone10_onderdak":
                assert x in plek_gebied(), f"{q['id']}: no where text for gebied {x}"
            if d["soort"] == "praat":
                assert d["doel"] in npcs_ok, f"{q['id']}: unknown NPC {d['doel']}"
            if d["soort"] in ("gebied", "kampvuur"):
                assert d["doel"] in gebied_ok, f"{q['id']}: unknown area {d['doel']}"
            if d["soort"] == "meld":
                m = d["doel"]
                assert m.startswith("zone11:") and m[7:] in meld or m.startswith("zone11spel:") and m[11:] in spel, f"{q['id']}: meld {m}"
                if m.startswith("zone11:") and m[7:] not in JAVA_MELD | ANDER_MELD and not m[7:].startswith("voer_"):
                    assert (q["id"], m[7:]) in melds_hier, f"{q['id']}: meld {m} has no place (plekken11.MELD)"
            if d["soort"] == "verzamel":
                assert d["doel"].startswith("guhs:vr_zone11_npc_") and d["doel"][19:] in items(), f"{q['id']}: {d['doel']}"
            if d["soort"] == "opvrolijk":
                for g in [d["plek"][7:]] if d["plek"].startswith("gebied:") else []:
                    assert gebieden.get(g, {}).get("soort") == "wild", f"{q['id']}: hunting ground {g} is not wild"
            assert d["soort"] != "level"
        for groep in (q["aanbod"], q["klaar"], *q["praat"].values()):
            for wie, _x in groep:
                assert wie in ("npc", "jij", "verteller") or wie in npcs_ok, f"{q['id']}: unknown speaker {wie}"
        for i, _n in q["start_items"] + q["beloning"]["items"]:
            assert i.startswith("guhs:vr_zone11_npc_") and i[19:] in items() or i.startswith("guhs:vr_zone11_"), f"{q['id']}: unknown item {i}"
        uit.append(dict(id=q["id"], soort=q["soort"], gever=q["gever"], inleveren=q["inleveren"], lv=q["lv"], na=q["na"],
                        doelen=[dict(soort=d["soort"], doel=d["doel"], n=d["n"], bron=d["bron"], kans=d["kans"], plek=d["plek"]) for d in q["doelen"]],
                        beloning=q["beloning"], aanbod=[w for w, _x in q["aanbod"]], klaar=[w for w, _x in q["klaar"]],
                        praat={npc: [w for w, _x in r] for npc, r in q["praat"].items()}, actie_aanname=q["actie_aanname"], actie_klaar=q["actie_klaar"],
                        start_items=q["start_items"], auto=q["auto"]))
    for m in alle_meld():
        assert m["quest"] in ids and any(d["doel"] == "zone11:" + m["meld"] for q in qs if q["id"] == m["quest"] for d in q["doelen"]), \
            f"meld {m['meld']} of {m['quest']}: no such objective"
        assert m["soort"] in ("loop", "klik", "npc"), m
        for s in m["plekken"]:
            assert (s in npcs_ok) if m["soort"] == "npc" else (s in pois), f"{m['quest']} {m['meld']}: unknown spot {s}"
        assert m["zin"] or m["scene"] or m["keuze"], f"{m['quest']} {m['meld']}: nothing is said"
        assert not m["keuze"] or m["keuze"] in keuzes(), m["keuze"]
        assert not m["scene"] or m["scene"] in T.SCENES, m["scene"]
        assert not m["geef"] or m["geef"] in items(), m["geef"]
    return {"_": "generated by tools/features/vadsrijk_zone11_verhaal.py; do not edit", "quests": uit}


# ---------------------------------------------------------------------------------------------------------------------------------
# PL/verhaal.json and the looks
# ---------------------------------------------------------------------------------------------------------------------------------
def verhaal_json():
    ankers, _g = _contract()
    def spot(t):
        a, dx, dy, dz = t
        return [a, dx, dy, dz]
    npc = {k: spot(v) for k, v in alle_npc().items()}
    poi = {k: spot(v) for k, v in alle_poi().items()}
    for v in list(npc.values()) + list(poi.values()):
        assert v[0] in ankers or v[0] in poi, f"unknown anchor {v[0]}"
    meld = []
    for m in alle_meld():
        e = {k: m[k] for k in ("quest", "meld", "soort", "plekken", "n", "spreker", "schakelaar", "map", "na", "scene", "keuze", "open", "straal", "geef", "liever")}
        e["zin"] = [Z + mkey(m, i) for i in range(len(m["zin"]))]
        meld.append(e)
    vondst = {}
    for soort, v in alle_vondst().items():
        for s, t in v["plekken"].items():
            assert t[0] in ankers or t[0] in poi, f"find {s}: unknown anchor {t[0]}"
        vondst[soort] = {"doel": v["doel"], "plekken": {s: spot(t) for s, t in v["plekken"].items()}, "geef": v["geef"], "open": v["open"],
                         "zin": [Z + vkey(soort, i) for i in range(len(v["zin"]))]}
    for u in PL.UITKIJK:
        assert u in ankers, u
    return {"_": "GENERATED by tools/features/vadsrijk_zone11_verhaal.py (slice verhaal). The world's reader (Z11WereldPlekken) takes only \"plekken\" "
                 "(empty: the story never overrides a land slice's id); Z11VerhaalPlekken reads \"verhaal\": every spot relative to an anchor "
                 "[anchor, dx, dy, dz] (an exact spot with the same id in a land json wins).",
            "gebouwd": False, "plekken": {},
            "verhaal": {"npc": npc, "poi": poi, "meld": meld, "vondst": vondst, "uitkijk": PL.UITKIJK,
                        "keuze": {k: v[2] for k, v in keuzes().items()}, "items": sorted(items())}}


def vondsten_json():
    """data/guhs/vadsrijk/vondsten/zone11.json (vondst.VondstLook): every objective with places, every find, the briefjes and letters."""
    o = {}
    for m in alle_meld():
        doel = "zone11:" + m["meld"]
        if doel in o:
            continue
        if m["soort"] == "klik":
            o[doel] = {"item": m["item"], "stand": m["stand"], "kleur": "FFE08A", "schaal": 1.0}
            if m["hoog"]:
                o[doel]["hoog"] = m["hoog"]
        elif m["soort"] == "npc":
            o[doel] = {"item": "", "kleur": "FFD84A", "hoog": 1.0, "vanzelf": True}
        else:
            o[doel] = {"item": "", "kleur": "FFD84A", "vanzelf": True}
    for n in range(1, 5):   # the four ring settings (Z11Haken: a click with the ring in your bag plays ringpoort<n>)
        o[f"zone11:ring{n}"] = {"item": "guhs:vr_z7raid_keizersring", "stand": "zweef", "kleur": ["9AD5FF", "C8A0FF", "FFD24A", "FF9A3A"][n - 1], "hoog": 1.6,
                                "schaal": 1.4}
    for doel in ("zone11:raid_klaar", "zone11:finale_klaar", "zone11:rit", "zone11:vahoegje", "zone11:vleugels", "zone11:bloeiwegen", "zone11:geefronde",
                 "zone11:leidingpuzzel", "zone11:loket", "zone11:posters"):
        o.setdefault(doel, {"item": "", "kleur": "FFD84A", "vanzelf": True})
    for soort, v in alle_vondst().items():
        o[v["doel"]] = {"item": v["item"], "stand": v["stand"], "kleur": v["kleur"], "schaal": v["schaal"]}
        if v["hoog"]:
            o[v["doel"]]["hoog"] = v["hoog"]
    o["zone11:briefje"] = {"item": ITEM_VD + "briefje", "stand": "ligt", "kleur": "FFB0D8", "schaal": 1.2}
    o["teller:zone11_briefje"] = dict(o["zone11:briefje"])
    o["teller:zone11_brieven"] = {"item": "guhs:vr_zone10_vd_brief", "stand": "ligt", "kleur": "B0B0C0", "schaal": 1.1}
    o["teller:zone11_offerschaal"] = {"item": "minecraft:bowl", "stand": "grond", "kleur": "FFE08A", "schaal": 1.0}
    return o


def vindbaar_teksten():
    t = {}
    for m in alle_meld():
        d = ("zone11:" + m["meld"]).replace(":", ".")
        if m["tip"]:
            t[f"{V}tip.{d}"] = m["tip"]
        for s, naam in m["namen"].items():
            t[f"{V}plek.{d}.{s}"] = naam
    for soort, v in alle_vondst().items():
        d = v["doel"].replace(":", ".")
        t[f"{V}tip.{d}"] = v["tip"]
        for s, naam in v["namen"].items():
            t[f"{V}plek.{d}.{s}"] = naam
    for n in range(1, 5):
        t[f"{V}tip.zone11.ring{n}"] = "de Keizersring omhoog houden, naar de vatting"
    for doel, tip in (("raid_klaar", "met je vrienden het hof in (op het kussen bij Fluister)"), ("finale_klaar", "alleen naar beneden, de Schaal in"),
                      ("rit", "op Vahoegje de trap af rijden"), ("vahoegje", "naar het troonbalkon"), ("vleugels", "luisteren naar Vahoegnir"),
                      ("bloeiwegen", "met Vahoegnir mee naar het westen"), ("geefronde", "de Geefronde spelen"), ("leidingpuzzel", "de Leidingpuzzel spelen"),
                      ("loket", "het Stempelspel spelen aan het loket"), ("posters", "posters plakken")):
        t.setdefault(f"{V}tip.zone11.{doel}", tip)
    t[f"{V}tip.zone11.briefje"] = "Kinderbriefje oprapen"
    t[f"{V}tip.teller.zone11_briefje"] = "Kinderbriefje oprapen"
    t[f"{V}tip.teller.zone11_brieven"] = "grauwe brief oprapen"
    t[f"{V}tip.teller.zone11_offerschaal"] = "iets in de schaal leggen"
    for n, (_x, waar) in T.BRIEFJES.items():
        t[f"{V}plek.zone11.briefje.zone11_briefje_{n}"] = waar
        t[f"{V}plek.teller.zone11_briefje.zone11_briefje_{n}"] = waar
    for id, (_n, _r, waar) in T.BRIEVEN.items():
        t[f"{V}plek.teller.zone11_brieven.{id}"] = waar
    return t


# ---------------------------------------------------------------------------------------------------------------------------------
# advancements, items
# ---------------------------------------------------------------------------------------------------------------------------------
def advancements():
    namen = ([f"vr_{q['id']}" for q in alle_quests()] + ["vr_zone11_briefjes_alle", "vr_zone11_uitkijken_alle", "vr_zone11_klaar", "vr_zone11_raid"]
             + [f"vr_zone11_bevrijd_{n}" for n in range(1, 5)] + [f"vr_{s}" for s in T.SCHATTEN] + [f"vr_zone11_brief_{b}" for b in T.BRIEVEN]
             + [f"vr_{g}" for g in T.GEHEIMEN])
    return {f"advancement/quest/{n}.json": {"criteria": {"done": {"trigger": "minecraft:impossible"}}} for n in namen}


def _briefje_png(pad):
    from PIL import Image
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    papier, vouw, rood, blauw, geel = (0xF4, 0xF0, 0xE6, 255), (0xD8, 0xD2, 0xC4, 255), (0xE0, 0x50, 0x70, 255), (0x5A, 0x8A, 0xE0, 255), (0xF0, 0xC8, 0x40, 255)
    for x in range(3, 13):
        for y in range(4, 12):
            img.putpixel((x, y), papier)
    for y in range(4, 12):
        img.putpixel((8, y), vouw)
    for x, y in ((4, 6), (5, 5), (6, 6), (6, 7), (5, 8), (4, 7)):   # a crayon heart, half
        img.putpixel((x, y), rood)
    for x in range(9, 12):   # a crayon line and a little sun
        img.putpixel((x, 9), blauw)
    for x, y in ((10, 6), (11, 6), (10, 5), (11, 5)):
        img.putpixel((x, y), geel)
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    img.save(pad)


def _assets(w, a):
    for id, (_naam, tex, _lore) in items().items():
        w(os.path.join(a, "items", f"vr_zone11_npc_{id}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_zone11_npc_{id}"}})
        w(os.path.join(a, "models", "item", f"vr_zone11_npc_{id}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})
    w(os.path.join(a, "items", "vr_zone11_pluiskoek.json"), {"model": {"type": "minecraft:model", "model": "guhs:item/vr_zone11_pluiskoek"}})
    w(os.path.join(a, "models", "item", "vr_zone11_pluiskoek.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/cookie"}})
    w(os.path.join(a, "items", "vr_zone11_vd_briefje.json"), {"model": {"type": "minecraft:model", "model": "guhs:item/vr_zone11_vd_briefje"}})
    w(os.path.join(a, "models", "item", "vr_zone11_vd_briefje.json"),
      {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/vadsrijk/vondst/zone11_briefje"}})
    _briefje_png(os.path.join(a, "textures", "item", "vadsrijk", "vondst", "zone11_briefje.png"))


def build(h):
    h.w(f"{h.D}/vadsrijk/npc/quests_zone11.json", quests_json())
    h.w(f"{h.D}/vadsrijk/vondsten/zone11.json", vondsten_json())
    h.w(f"{h.D}/vadsrijk/zone11/plekken/verhaal.json", verhaal_json())
    for pad, obj in advancements().items():
        h.w(f"{h.D}/{pad}", obj)
    _assets(h.w, h.A)
    for k, nl in teksten().items():
        h.lang(k, nl, nl)


def _schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _mijn(k, eigen):
    """The lang keys this generator owns (a standalone run drops the ones it no longer writes)."""
    if k.startswith(Z) or k.startswith("item.guhs.vr_zone11_npc_") or k.startswith("item.guhs.vr_zone11_vd_") or k.startswith("item.guhs.vr_zone11_pluiskoek"):
        return True
    if k.startswith(V) and ".zone11" in k:
        return True
    m = re.search(r"\.(zone11_[a-z0-9_]+?)(?:\.|$)", k) if k.startswith(P) else None
    return m is not None and m[1] in eigen and not k.startswith(P + "reis")


def _direct():
    d = os.path.join(RES, "data", "guhs")
    _schrijf(os.path.join(d, "vadsrijk", "npc", "quests_zone11.json"), quests_json())
    _schrijf(os.path.join(d, "vadsrijk", "vondsten", "zone11.json"), vondsten_json())
    _schrijf(os.path.join(d, "vadsrijk", "zone11", "plekken", "verhaal.json"), verhaal_json())
    for pad, obj in advancements().items():
        _schrijf(os.path.join(d, *pad.split("/")), obj)
    _assets(_schrijf, os.path.join(RES, "assets", "guhs"))
    t = teksten()
    eigen = set(NPCS) | {q["id"] for q in alle_quests()} | set(plek_poi()) | set(plek_gebied()) | set(T.GIDS) | set(T.TIPS)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(RES, "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        for k in [k for k in data if _mijn(k, eigen) and k not in t]:
            del data[k]
        for k, v in t.items():
            data[k] = v
        _schrijf(p, data)
    qs = alle_quests()
    print(f"vadsrijk_zone11_verhaal: {len(qs)} quests ({sum(q['soort'] == 'hoofd' for q in qs)} main), {len(NPCS)} NPCs, {len(t)} texts, "
          f"side xp {sum(q['beloning']['xp'] for q in qs if q['soort'] != 'hoofd')}, main xp {sum(q['beloning']['xp'] for q in qs if q['soort'] == 'hoofd')}")


if __name__ == "__main__":
    _direct()
