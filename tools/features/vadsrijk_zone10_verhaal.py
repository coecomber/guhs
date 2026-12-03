"""
Zone 10 De Holle Berg, slice verhaal "De Laatste Deur" (125-z10-verhaal; Java: feature/vadsrijk/zone10/verhaal; design:
guhs1100-avontuur/zone10/VERHAAL10.md). Same quest system as zones 1-9:
  - the people: tools/features/zone10_verhaal/npcs10.py (names, idle lines, where; lines for after the heart, the raid, the end);
  - the 43 quests: tools/features/zone10_verhaal/quests10.py -> data/guhs/vadsrijk/npc/quests_zone10.json (Quests.BESTAND_Z10);
  - the rest (where texts, items, scenes, Gelukssteentjes, letters, treasures, secrets, Gids, titles): zone10_verhaal/teksten10.py;
  - here: checks and writing (quests json, lang, advancements, item models, data/guhs/vadsrijk/vondsten/zone10.json).
Own texts "vadsrijk.zone10verhaal.*"; NPCs and quests follow zone 7 ("vadsrijk.npc.*"). Dutch; en_us gets the same Dutch; no long dashes.
Standalone (from the project root): python tools/features/vadsrijk_zone10_verhaal.py
"""
import json
import os
import re
import sys

_HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(_HIER, "zone10_verhaal"))
from npcs10 import NA_HART, NA_KLAAR, NA_RAID, NPCS  # noqa: E402
from quests10 import HQ, QUESTS  # noqa: E402
import teksten10 as T  # noqa: E402

P = "vadsrijk.npc."
Z = "vadsrijk.zone10verhaal."
ROOT = os.path.abspath(os.path.join(_HIER, "..", ".."))
JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone10", "verhaal")
CONTRACT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken", "contract.json")
MELDINGEN_JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone10", "Z10Ids.java")
# the find kinds: kind -> (objective, item for a collect objective or "", colour, look item)
VONDST = {
    "spoor": ("teller:zone10_spoor", "", "E8E0D0", "minecraft:white_wool"),
    "opateken": ("teller:zone10_opateken", "", "FFFFFF", "minecraft:chiseled_stone_bricks"),
    "tablet": ("teller:zone10_tablet", "", "C8A070", "minecraft:brick"),
    "boorgat": ("teller:zone10_boorgat", "", "7ADC5A", "minecraft:moss_block"),
    "nest": ("teller:zone10_nest", "", "C07040", "minecraft:hay_block"),
    "glimzwam": ("guhs:vr_zone10_npc_glimzwam", "glimzwam", "9AF0FF", "minecraft:glow_lichen"),
    "steenwortel": ("guhs:vr_zone10_npc_steenwortel", "steenwortel", "C8A070", "minecraft:carrot"),
    "glimvis": ("guhs:vr_zone10_npc_glimvis", "glimvis", "7AE0FF", "minecraft:tropical_fish"),
    "erts": ("guhs:vr_zone10_npc_zingend_erts", "zingend_erts", "C89AFF", "minecraft:amethyst_cluster"),
}
VONDST_TIP = {"spoor": "plukje wol oppakken", "opateken": "teken bekijken", "tablet": "tablet oppakken", "boorgat": "gat dichtmaken",
              "nest": "nest bekijken", "glimzwam": "glimzwam plukken", "steenwortel": "steenwortel opgraven", "glimvis": "glimvis vangen",
              "erts": "zingend erts hakken"}
VONDST_PLEK = {"spoor": "in de galerij", "opateken": "in de rots", "tablet": "op de zijvloer", "boorgat": "in de wand", "nest": "op de flank",
               "glimzwam": "in het Zwammenwoud", "steenwortel": "bij de Spaarschacht", "glimvis": "langs de oever", "erts": "in de wand"}
# the melds done at several spots (Z10Haken.PLEKKEN; its tracker marks): meld -> tip
PLEK_MELD = {"zone10:dekens": "deken neerleggen", "zone10:wissel": "kristallen wisselen", "zone10:sokkel": "opschrift lezen", "zone10:boor": "boor stilleggen",
             "zone10:sporenpotje": "sporenpotje neerzetten", "zone10:kiezels": "kiezel oprapen", "zone10:lunch": "lunchtrommel neerzetten",
             "zone10:kisten": "kist verstoppen", "zone10:bok": "bok zoeken", "zone10:smeer": "smeren", "zone10:koekjes": "koekjes neerzetten"}


# ---------------------------------------------------------------------------------------------------------------------------
# what the Java side has
# ---------------------------------------------------------------------------------------------------------------------------
def _java_ids():
    with open(os.path.join(JAVA, "Z10VerhaalPlekken.java"), encoding="utf-8") as f:
        src = f.read()
    uit = {"npc": set(), "poi": set(), "brief": set(), "vondst": {}}
    for soort, id in re.findall(r'\{"(npc|poi|brief|vondst):([a-z0-9_:]+)", "zone10_', src):
        if soort == "vondst":
            k, n = id.split(":")
            uit["vondst"].setdefault(k, []).append(n)
        else:
            uit[soort].add(id)
    uit["wereld"] = set(re.findall(r'"(zone10_[a-z0-9_]+)"', re.search(r"WERELD_POI = List\.of\((.*?)\);", src, re.S)[1]))
    with open(CONTRACT, encoding="utf-8") as f:
        uit["anker"] = set(json.load(f)["plekken"])
    uit["vondst"]["nest"] = ["1", "2", "3"]
    for k, l in uit["vondst"].items():   # (the find spots are pois of the tracker too)
        uit["poi"] |= {f"zone10_{k}_{n}" for n in l}
    uit["poi"] |= {"zone10_drakennest_1"}
    with open(MELDINGEN_JAVA, encoding="utf-8") as f:
        ids = f.read()
    blok = re.search(r"MELDINGEN = List\.of\((.*?)\);", ids, re.S)[1]
    uit["meld"] = set(re.findall(r'"([a-z_]+)"', blok))
    blok = re.search(r"SPELMELDINGEN = List\.of\((.*?)\);", ids, re.S)[1]
    uit["spel"] = set(re.findall(r'"([a-z_:]+)"', blok))
    return uit


def _dash(k, v):
    assert "—" not in v and "–" not in v, f"long dash in {k}"


# ---------------------------------------------------------------------------------------------------------------------------
# texts
# ---------------------------------------------------------------------------------------------------------------------------
def teksten():
    t = {}
    j = _java_ids()
    assert set(NPCS) == j["npc"], f"NPC ids differ from Z10VerhaalPlekken: {set(NPCS) ^ j['npc']}"
    for id, (naam, regels, waar) in NPCS.items():
        assert len(regels) == 3, id
        t[P + "naam." + id] = naam
        t[P + "plek.npc." + id] = waar
        for i, r in enumerate(regels, 1):
            t[P + f"praat.{id}.{i}"] = r
    for fase, bron in (("hart", NA_HART), ("raid", NA_RAID), ("klaar", NA_KLAAR)):
        for id, l in bron.items():
            assert id in NPCS, id
            for i, x in enumerate(l):
                t[Z + f"na.{fase}.{id}.{i}"] = x
    for soort, d in (("poi", T.PLEK_POI), ("gebied", T.PLEK_GEBIED), ("kampvuur", T.PLEK_KAMPVUUR)):
        for id, x in d.items():
            t[P + f"plek.{soort}.{id}"] = x
    for id, (naam, _tex, lore) in T.QUEST_ITEMS.items():
        t[f"item.guhs.vr_zone10_npc_{id}"] = naam
        if lore:
            t[f"item.guhs.vr_zone10_npc_{id}.lore"] = lore
    for q in QUESTS:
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
    for id, (titel, onder, regels) in T.SCENES.items():
        t[Z + f"scene.{id}.titel"], t[Z + f"scene.{id}.onder"] = titel, onder
        for i, r in enumerate(regels):
            t[Z + f"scene.{id}.{i}"] = r
    for id, x in T.SCENE_EXTRA.items():
        t[Z + "scene." + id] = x
    for n, (gezicht, achter, waar) in T.STEENTJES.items():
        t[Z + f"steentje.{n}.gezicht"], t[Z + f"steentje.{n}.achter"], t[Z + f"steentje.{n}.waar"] = gezicht, achter or T.STEENTJE_17, waar
    for id, (naam, regels) in T.BRIEVEN.items():
        t[Z + "brief.naam." + id] = naam
        for i, x in enumerate(regels):
            t[Z + f"brief.{id}.{i}"] = x
    for id, (naam, tekst) in T.SCHATTEN.items():
        t[Z + "schat.naam." + id], t[Z + "schat." + id] = naam, tekst
    for id, (naam, hint, tekst) in T.GEHEIMEN.items():
        t[Z + "geheim." + id], t[Z + "geheim.hint." + id], t[Z + "geheim.tekst." + id] = naam, hint, tekst
    t[Z + "geheim.tekst.zone10_geheim_platte_top.na"] = T.GEHEIM_PLATTE_TOP_NA
    for i, x in enumerate(T.SOKKELS):
        t[Z + f"sokkel.{i}"] = x
    for i, x in enumerate(T.TABLETTEN, 1):
        t[Z + f"tablet.{i}"] = x
    t[Z + "tablet.achter"] = T.TABLET_ACHTERKANT
    for i, (vraag, antw, goed) in enumerate(T.POORTEN):
        t[Z + f"poort.{i}"], t[Z + f"poort.{i}.goed"], t[Z + f"poort.{i}.fout"] = vraag, goed, T.POORT_FOUT[i]
        for k, a in enumerate(antw):
            t[Z + f"poort.{i}.{k}"] = a
    for i, (vraag, antw, _g) in enumerate(T.RAADSELS):
        t[Z + f"raadsel.{i}"] = vraag
        for k, a in enumerate(antw):
            t[Z + f"raadsel.{i}.{k}"] = a
    for i, (keus, uitkomst) in enumerate(T.HIEL):
        t[Z + f"hiel.{i}"], t[Z + f"hiel.{i}.uit"] = keus, uitkomst
    for k, v in T.MELD.items():
        t[Z + k] = v
    t.update(T.BAAN)
    t.update(T.BAAN_HINT)
    for id, (titel, tekst) in T.GIDS.items():
        t[P + f"gids.{id}.titel"], t[P + f"gids.{id}.tekst"] = titel, tekst
    for id, (titel, tekst) in T.TIPS.items():
        t[P + f"tip.{id}.titel"], t[P + f"tip.{id}"] = titel, tekst
    for k, (n, h) in T.TITELS.items():
        t["gui.guhs.titels.naam." + k], t["gui.guhs.titels.hint." + k] = n, h
    for k, v in T.UITKIJKEN.items():
        t["vadsrijk.wereld.uitkijk." + k] = v
    for k, v in T.KAMPVUUR_NAAM.items():
        t[Z + "kampvuur." + k] = v
    # Vindbaar: tips and place names of the finds and the multi-spot melds (vadsrijk.vondst.tip.<doel with '.'>)
    for k, (doel, _item, _kleur, _look) in VONDST.items():
        d = doel.replace(":", ".")
        t[f"vadsrijk.vondst.tip.{d}"] = VONDST_TIP[k]
        for n in j["vondst"][k]:
            t[f"vadsrijk.vondst.plek.{d}.{k}_{n}"] = VONDST_PLEK[k]
    for doel, tip in PLEK_MELD.items():
        t["vadsrijk.vondst.tip." + doel.replace(":", ".")] = tip
    for k, v in t.items():
        assert "%" not in v.replace("%s", ""), f"stray % in {k}"
        _dash(k, v)
        assert "z10_" not in k, f"z10_ in a key: {k}"
    return t


# ---------------------------------------------------------------------------------------------------------------------------
# the quests
# ---------------------------------------------------------------------------------------------------------------------------
def quests_json():
    j = _java_ids()
    ids = [q["id"] for q in QUESTS]
    assert len(ids) == len(set(ids)) == 43 and all(i.startswith("zone10_") for i in ids), len(ids)
    pois = j["poi"] | j["wereld"] | j["anker"]
    uit = []
    for q in QUESTS:
        for wie in (q["gever"], q["inleveren"]):
            assert wie in NPCS, f"{q['id']}: unknown NPC {wie}"
        for na in q["na"]:
            assert na in ids or na == "z5_hq10_stormrand", f"{q['id']}: {na}"
        for d in q["doelen"]:
            soort, _, x = d["plek"].partition(":")
            assert soort in ("npc", "poi", "gebied"), f"{q['id']}: objective without a plek: {d['tekst']}"
            assert x in {"npc": set(NPCS), "poi": pois, "gebied": set(T.PLEK_GEBIED)}[soort], f"{q['id']}: unknown plek {d['plek']}"
            if soort == "poi":
                assert x in T.PLEK_POI, f"{q['id']}: no where text for {x}"
            if d["doel"].startswith("poi:"):
                assert d["doel"][4:] in pois and d["doel"][4:] in T.PLEK_POI, f"{q['id']}: unknown poi {d['doel']}"
            if d["soort"] == "praat":
                assert d["doel"] in NPCS, f"{q['id']}: unknown NPC {d['doel']}"
            if d["soort"] == "meld":
                m = d["doel"]
                assert m.startswith("zone10:") and m[7:] in j["meld"] or m.startswith("zone10spel:") and m[11:] in j["spel"], f"{q['id']}: meld {m}"
            if d["doel"].startswith("teller:"):
                k = d["doel"][7:]
                assert k.startswith("zone10_") and d["n"] <= len(j["vondst"].get(k[7:], [])), f"{q['id']}: {k}"
            if d["soort"] == "verzamel":
                assert d["doel"].startswith("guhs:vr_zone10_npc_") and d["doel"][19:] in T.QUEST_ITEMS, f"{q['id']}: {d['doel']}"
            assert d["soort"] != "level"
        for groep in (q["aanbod"], q["klaar"], *q["praat"].values()):
            for wie, _x in groep:
                assert wie in ("npc", "jij", "verteller") or wie in NPCS, f"{q['id']}: unknown speaker {wie}"
        for i, _n in q["start_items"] + q["beloning"]["items"]:
            assert i.startswith("guhs:vr_zone10_npc_") and i[19:] in T.QUEST_ITEMS, f"{q['id']}: unknown item {i}"
        uit.append(dict(id=q["id"], soort=q["soort"], gever=q["gever"], inleveren=q["inleveren"], lv=q["lv"], na=q["na"],
                        doelen=[dict(soort=d["soort"], doel=d["doel"], n=d["n"], bron=d["bron"], kans=d["kans"], plek=d["plek"]) for d in q["doelen"]],
                        beloning=q["beloning"], aanbod=[w for w, _x in q["aanbod"]], klaar=[w for w, _x in q["klaar"]],
                        praat={npc: [w for w, _x in r] for npc, r in q["praat"].items()}, actie_aanname=q["actie_aanname"], actie_klaar=q["actie_klaar"],
                        start_items=q["start_items"], auto=q["auto"]))
    assert [q["id"] for q in QUESTS if q["soort"] == "hoofd"] == HQ, "main quests in story order"
    return {"_": "generated by tools/features/vadsrijk_zone10_verhaal.py; do not edit", "quests": uit}


def advancements():
    namen = ([f"vr_{q['id']}" for q in QUESTS] + ["vr_zone10_steentjes_alle", "vr_zone10_uitkijken_alle", "vr_zone10_wand_vol", "vr_zone10_klaar", "vr_zone10_hart",
                                                   "vr_zone10_duim_om"]
             + [f"vr_{s}" for s in T.SCHATTEN] + [f"vr_zone10_brief_{b}" for b in T.BRIEVEN] + [f"vr_{g}" for g in T.GEHEIMEN])
    return {f"advancement/quest/{n}.json": {"criteria": {"done": {"trigger": "minecraft:impossible"}}} for n in namen}


def vondsten_json():
    """data/guhs/vadsrijk/vondsten/zone10.json: how the finds and the spots of the multi-spot melds look (VondstLook)."""
    o = {}
    for _k, (doel, _item, kleur, look) in VONDST.items():
        o[doel] = {"item": look, "kleur": kleur, "schaal": 0.6, "vanzelf": True}
    for doel in PLEK_MELD:
        o[doel] = {"item": "", "kleur": "FFD84A", "vanzelf": True}
    return o


def _assets(w, a):
    for id, (_naam, tex, _lore) in T.QUEST_ITEMS.items():
        w(os.path.join(a, "items", f"vr_zone10_npc_{id}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_zone10_npc_{id}"}})
        w(os.path.join(a, "models", "item", f"vr_zone10_npc_{id}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})


def build(h):
    h.w(f"{h.D}/vadsrijk/npc/quests_zone10.json", quests_json())
    h.w(f"{h.D}/vadsrijk/vondsten/zone10.json", vondsten_json())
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


_EIGEN = set(NPCS) | {q["id"] for q in QUESTS} | set(T.PLEK_POI) | set(T.PLEK_GEBIED) | set(T.GIDS) | set(T.TIPS) | set(T.PLEK_KAMPVUUR)


def _mijn(k):
    """The lang keys this generator owns (a standalone run drops the ones it no longer writes)."""
    if k.startswith(Z) or k.startswith("item.guhs.vr_zone10_npc_"):
        return True
    if k in T.BAAN_HINT or (k.startswith("vadsrijk.vondst.") or k.startswith("vadsrijk.z8beweging.")) and "zone10" in k:
        return True
    m = re.search(r"\.(zone10_[a-z0-9_]+?)(?:\.|$)", k) if k.startswith(P) else None
    return m is not None and m[1] in _EIGEN and not k.startswith(P + "reis")


def _direct():
    a = os.path.join(ROOT, "src", "main", "resources")
    d = os.path.join(a, "data", "guhs")
    _schrijf(os.path.join(d, "vadsrijk", "npc", "quests_zone10.json"), quests_json())
    _schrijf(os.path.join(d, "vadsrijk", "vondsten", "zone10.json"), vondsten_json())
    for pad, obj in advancements().items():
        _schrijf(os.path.join(d, *pad.split("/")), obj)
    _assets(_schrijf, os.path.join(a, "assets", "guhs"))
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        for k in [k for k in data if _mijn(k) and k not in t]:
            del data[k]
        for k, v in t.items():
            data[k] = v
        _schrijf(p, data)
    print(f"vadsrijk_zone10_verhaal: {len(QUESTS)} quests ({sum(q['soort'] == 'hoofd' for q in QUESTS)} main), {len(NPCS)} NPCs, {len(t)} texts, side xp "
          f"{sum(q['beloning']['xp'] for q in QUESTS if q['soort'] != 'hoofd')}, main xp {sum(q['beloning']['xp'] for q in QUESTS if q['soort'] == 'hoofd')}")


if __name__ == "__main__":
    _direct()
